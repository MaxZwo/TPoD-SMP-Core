package de.maxzwo.tpodsmp;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.data.Levelled;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.*;
import org.bukkit.persistence.PersistentDataType;

/** Native build-world tool NPC. No commands, permissions or game-mode changes are granted by the GUI. */
final class BuildToolNpc120 implements Listener {
    static final String ID="9584c951-026c-493e-a49c-f1757ec5b120";
    static final String NAME="Bauhelfer", MARKER="bauwerkzeuge120-installed";
    static final NamespacedKey ITEM_KEY=new NamespacedKey("tpodsmp","bauwerkzeug120");
    static final double X=.5,Y=67.0,Z=8.5;
    static final float YAW=-179.1f,PITCH=-.3f;
    static SmpCore core;
    static BuildToolNpc120 instance;
    record Tool(int slot,Material material,int level,String label,String id,String description) {}
    static final List<Tool> TOOLS=List.of(
        new Tool(11,Material.PAPER,-1,"Kreative Axt","creative_axe","Markiere zwei Stellen und fülle den Bereich mit Blöcken aus deinem Inventar oder Shulkerkisten."),
        new Tool(0,Material.PAPER,-1,"Maßband","measure","Links- und Rechtsklick markieren zwei Positionen. Zeigt Länge, Breite, Höhe und Mittelpunkt. Sneak-Rechtsklick setzt zurück."),
        new Tool(1,Material.BLUE_STAINED_GLASS,-1,"Aetherplattform","aether_platform","Rechtsklick: Höhe bis Y=500 eingeben. 15 Sekunden Abklingzeit."),
        new Tool(2,Material.PAPER,-1,"Vitrine","display_case","Sneak-Linksklick: Item einsetzen. Rechtsklick: ansehen. Sneak-Rechtsklick: Einstellungen."),
        new Tool(10,Material.ARMOR_STAND,-1,"Eigenes Hologramm","own_hologram","Mit diesem Item kannst du ein eigenes Hologramm auf einem Block platzieren."),
        new Tool(3,Material.SPONGE,-1,"XXL Lava Schwamm","lava_sponge","Entfernt zusammenhängende Lava im Radius von 6 Blöcken und verschwindet kurz danach."),
        new Tool(4,Material.SPONGE,-1,"XXL Schwamm","water_sponge","Entfernt zusammenhängendes Wasser im Radius von 6 Blöcken und verschwindet kurz danach."),
        new Tool(5,Material.MILK_BUCKET,-1,"Baby-Milch","baby_milk","Rechtsklick auf ein Tier: hält es dauerhaft in seiner Babyform."),
        new Tool(6,Material.BARRIER,-1,"Barriere","barrier","Unsichtbarer Vanilla-Block, der Bewegungen blockiert."),
        new Tool(7,Material.LIGHT,15,"Lichtblock (Stufe 15)","light","Unsichtbarer Vanilla-Lichtblock mit maximaler Helligkeit."),
        new Tool(8,Material.ITEM_FRAME,-1,"Unsichtbarer Itemrahmen","invisible_frame","Der Rahmen wird beim Platzieren unsichtbar, sein ausgestelltes Item bleibt sichtbar."),
        new Tool(9,Material.DEBUG_STICK,-1,"Debug-Stick","debug_stick","Linksklick wählt Blockeigenschaft, Rechtsklick verändert sie; Sneaken kehrt die Richtung um.")
    );
    static final class Holder implements InventoryHolder {
        Inventory inventory;
        public Inventory getInventory(){return inventory;}
    }
    static boolean build(World w){return core!=null&&w!=null&&(w.getKey().equals(NamespacedKey.minecraft("bau-welt"))||w.getName().equalsIgnoreCase(core.getConfig().getString("worlds.build","Bau-Welt")));}
    static boolean allowed(Player p){return build(p.getWorld())&&p.getGameMode()==GameMode.CREATIVE;}
    static boolean tagged(ItemStack item){return item!=null&&!item.getType().isAir()&&item.hasItemMeta()&&item.getItemMeta().getPersistentDataContainer().has(ITEM_KEY,PersistentDataType.BYTE);}
    static final NamespacedKey KIND=new NamespacedKey("tpodsmp","bauwerkzeug_kind");
    static String kind(ItemStack i){return tagged(i)?i.getItemMeta().getPersistentDataContainer().getOrDefault(KIND,PersistentDataType.STRING,""):"";}
    static ItemStack tool(Tool t,int count,boolean display){
        ItemStack item=BuildTools121.original(t);item.setAmount(count);ItemMeta meta=item.getItemMeta();
        if(t.level()>=0&&meta instanceof BlockDataMeta b){
            var data=Bukkit.createBlockData(Material.LIGHT);if(data instanceof Levelled level){level.setLevel(t.level());b.setBlockData(data);}
        }
        meta.getPersistentDataContainer().set(ITEM_KEY,PersistentDataType.BYTE,(byte)1);
        meta.getPersistentDataContainer().set(KIND,PersistentDataType.STRING,t.id());
        item.setItemMeta(meta);return item;
    }
    static ItemStack byKind(String id){return tool(TOOLS.stream().filter(t->t.id().equals(id)).findFirst().orElseThrow(),1,false);}
    static boolean nearNpc(Player p){
        if(!allowed(p)||NpcMannequins654.config==null)return false;
        ConfigurationSection d=NpcMannequins654.node(ID);if(d==null||!d.getBoolean("spawnEntity",true))return false;
        Location at=NpcMannequins654.location(d);return at!=null&&at.getWorld()==p.getWorld()&&p.getLocation().distanceSquared(at)<=36;
    }
    @EventHandler public void commandVisibility(PlayerCommandSendEvent e){e.getCommands().removeIf(x->x.equalsIgnoreCase("bauwerkzeuge")||x.toLowerCase(Locale.ROOT).endsWith(":bauwerkzeuge"));}
    static void open(Player p){if(!allowed(p)||!nearNpc(p)){p.sendMessage(Style.text("&cBenutze den Bauhelfer in der Bau-Welt."));return;}BuildTools121.open(p,0);}
    static ItemStack compass(){ItemStack stack=new ItemStack(Material.COMPASS);var m=stack.getItemMeta();m.setEnchantmentGlintOverride(true);stack.setItemMeta(m);return stack;}
    static void install(SmpCore p){
        core=p;instance=new BuildToolNpc120();Bukkit.getPluginManager().registerEvents(instance,p);BuildTools121.install(p);
        var command=p.getCommand("bauwerkzeuge");
        if(command==null){p.getLogger().warning("Bauhelfer: interner Menübefehl fehlt.");return;}
        command.setExecutor((sender,cmd,label,args)->{
            if(sender instanceof Player player&&args.length==0&&nearNpc(player))open(player);
            else sender.sendMessage(Style.text("&cBenutze den Bauhelfer in der Bau-Welt."));
            return true;
        });command.setTabCompleter((sender,cmd,label,args)->List.of());
        if(NpcMannequins654.config==null){p.getLogger().warning("Bauhelfer: NPC-System nicht bereit; bitte Grundkonfiguration prüfen.");return;}
        try{
            var next=NpcMannequins654.copy();
            if(next.getBoolean("bauwerkzeuge121-installed"))return;
            var existing=next.getConfigurationSection("npcs."+ID);
            if(existing!=null){
                // Only migrate this plugin's own NPC, retaining the existing skin/actions.
                if(!"TPoD-SMP".equals(existing.getString("source")))return;
                existing.set("location.x",.5);existing.set("location.y",67.0);existing.set("location.z",8.5);
                existing.set("turnToPlayer",true);existing.set("turnToPlayerDistance",10.0);
                existing.set("equipment.MAINHAND",compass());
                next.set("bauwerkzeuge121-installed",true);NpcMannequins654.save(next);return;
            }
            if(next.getBoolean(MARKER))return;
            // Do not overwrite an existing NPC named Bauhelfer or a manually edited one.
            if(NpcMannequins654.find(NAME)!=null||next.contains("npcs."+ID)){next.set(MARKER,true);NpcMannequins654.save(next);return;}
            var d=next.createSection("npcs."+ID);
            d.set("name",NAME);d.set("displayName","&6&lBauhelfer");d.set("type","MANNEQUIN");d.set("source","TPoD-SMP");
            d.set("spawnEntity",true);d.set("attributes.pose","STANDING");d.set("visibility","ALL");d.set("visibility_distance",64);
            d.set("scale",1.0);d.set("turnToPlayer",true);d.set("turnToPlayerDistance",10.0);d.set("location.world",p.getConfig().getString("worlds.build","Bau-Welt"));
            d.set("location.x",X);d.set("location.y",Y);d.set("location.z",Z);d.set("location.yaw",(double)YAW);d.set("location.pitch",(double)PITCH);
            d.set("skin.mirrorSkin",false);boolean builderSkin=false;
            String source=NpcMannequins654.find("Bau-Server");
            if(source!=null){
                var builder=next.getConfigurationSection("npcs."+source);
                if(builder!=null){
                    String value=builder.getString("skin.value",""),signature=builder.getString("skin.signature",""),identity=builder.getString("skin.identifier","");
                    if(value.isBlank()&&!identity.isBlank()){
                        String[] cached=Npcs.cached(p.getDataFolder().toPath().getParent().resolve("FancyNpcs"),identity);
                        if(cached!=null){value=cached[0];signature=cached[1];}
                    }
                    if(!value.isBlank()&&NpcImport654.texture(value)){d.set("skin.value",value);if(!signature.isBlank())d.set("skin.signature",signature);builderSkin=true;}
                    else if(NpcImport654.identity(identity)){d.set("skin.identifier",identity);builderSkin=true;}
                }
            }
            // Existing authorized builder skin if available; otherwise native player
            // model with visually distinct work clothes, no external skin service.
            if(!builderSkin){
                d.set("equipment.HEAD",new ItemStack(Material.GOLDEN_HELMET));
                ItemStack coat=new ItemStack(Material.LEATHER_CHESTPLATE);LeatherArmorMeta coatMeta=(LeatherArmorMeta)coat.getItemMeta();
                coatMeta.setColor(Color.fromRGB(0xD29A38));coat.setItemMeta(coatMeta);d.set("equipment.CHEST",coat);
                ItemStack pants=new ItemStack(Material.LEATHER_LEGGINGS);LeatherArmorMeta pantMeta=(LeatherArmorMeta)pants.getItemMeta();
                pantMeta.setColor(Color.fromRGB(0x405777));pants.setItemMeta(pantMeta);d.set("equipment.LEGS",pants);
                d.set("equipment.FEET",new ItemStack(Material.LEATHER_BOOTS));
            }
            d.set("equipment.MAINHAND",compass());
            d.set("actions.RIGHT_CLICK.1.action","player_command");d.set("actions.RIGHT_CLICK.1.value","bauwerkzeuge");
            next.set(MARKER,true);next.set("bauwerkzeuge121-installed",true);
            NpcMannequins654.save(next);
            p.getLogger().info("Bauhelfer in "+d.getString("location.world")+" bei 0.5 / 67 / 8.5 eingerichtet.");
        }catch(Exception e){p.getLogger().warning("Bauhelfer konnte nicht eingerichtet werden: "+e.getClass().getSimpleName());}
    }
    static void close(){BuildTools121.close();if(instance!=null)HandlerList.unregisterAll(instance);instance=null;core=null;}
    static void purge(Player p){
        if(allowed(p))return;
        if(p.getOpenInventory().getTopInventory().getHolder() instanceof Holder)p.closeInventory();
        var inv=p.getInventory();for(int i=0;i<inv.getSize();i++)if(tagged(inv.getItem(i)))inv.setItem(i,null);
        if(tagged(p.getItemOnCursor()))p.setItemOnCursor(null);
    }
    static boolean touches(InventoryClickEvent e,Player p){
        if(tagged(e.getCurrentItem())||tagged(e.getCursor()))return true;
        int button=e.getHotbarButton();if(button>=0&&button<9&&tagged(p.getInventory().getItem(button)))return true;
        return e.getClick()==ClickType.SWAP_OFFHAND&&tagged(p.getInventory().getItemInOffHand());
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void click(InventoryClickEvent e){
        if(!(e.getWhoClicked() instanceof Player p))return;
        if(e.getView().getTopInventory().getHolder() instanceof Holder){
            e.setCancelled(true);if(!allowed(p)){delayed(p);return;}
            return;
        }
        if(!touches(e,p))return;
        if(!allowed(p)){e.setCancelled(true);delayed(p);return;}
        // NPC items may stay in the player's build inventory, not be put into
        // shulkers, containers or crafting slots that can cross worlds.
        boolean ownMenu=e.getView().getTopInventory().getType()==InventoryType.CRAFTING||e.getView().getTopInventory().getType()==InventoryType.CREATIVE;
        boolean dropAction=e.getClick()==ClickType.DROP||e.getClick()==ClickType.CONTROL_DROP||e.getAction()==InventoryAction.DROP_ALL_CURSOR||e.getAction()==InventoryAction.DROP_ONE_CURSOR||e.getAction()==InventoryAction.DROP_ALL_SLOT||e.getAction()==InventoryAction.DROP_ONE_SLOT;
        if(ownMenu&&dropAction&&(e.getClickedInventory()==null||e.getClickedInventory()==p.getInventory()||e.getView().getTopInventory().getType()==InventoryType.CREATIVE))return;
        if(e.getView().getTopInventory().getType()!=InventoryType.CRAFTING&&e.getView().getTopInventory().getType()!=InventoryType.CREATIVE||
            e.getClickedInventory()==e.getView().getTopInventory()||e.isShiftClick())
            e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void drag(InventoryDragEvent e){
        if(e.getView().getTopInventory().getHolder() instanceof Holder||tagged(e.getOldCursor()))e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void drop(PlayerDropItemEvent e){if(tagged(e.getItemDrop().getItemStack())&&!allowed(e.getPlayer()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void move(InventoryMoveItemEvent e){if(tagged(e.getItem()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void pickup(EntityPickupItemEvent e){if(tagged(e.getItem().getItemStack())&&(!(e.getEntity() instanceof Player p)||!allowed(p)))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void hopper(InventoryPickupItemEvent e){if(tagged(e.getItem().getItemStack()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void portal(org.bukkit.event.entity.EntityPortalEvent e){if(e.getEntity() instanceof Item item&&tagged(item.getItemStack())&&(e.getTo()==null||!build(e.getTo().getWorld())))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void spawn(org.bukkit.event.entity.ItemSpawnEvent e){Item drop=e.getEntity();if(tagged(drop.getItemStack())&&build(drop.getWorld()))floatingName(drop);}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void merge(org.bukkit.event.entity.ItemMergeEvent e){if(tagged(e.getTarget().getItemStack())&&build(e.getTarget().getWorld()))floatingName(e.getTarget());}
    static void floatingName(Item drop){
        ItemStack stack=drop.getItemStack();var meta=stack.getItemMeta();
        if(meta==null||!meta.hasDisplayName()){drop.customName(null);drop.setCustomNameVisible(false);return;}
        drop.customName(meta.displayName());drop.setCustomNameVisible(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void place(BlockPlaceEvent e){if(tagged(e.getItemInHand())&&!allowed(e.getPlayer())){e.setCancelled(true);purge(e.getPlayer());}}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void interact(PlayerInteractEvent e){if(tagged(e.getItem())&&!allowed(e.getPlayer())){e.setCancelled(true);purge(e.getPlayer());}}
    void delayed(Player p){if(core!=null)Bukkit.getScheduler().runTask(core,()->{if(p.isOnline())purge(p);});}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void teleport(PlayerTeleportEvent e){
        if(build(e.getFrom().getWorld())&&e.getTo()!=null&&!build(e.getTo().getWorld()))delayed(e.getPlayer());
    }
    @EventHandler(priority=EventPriority.MONITOR) public void world(PlayerChangedWorldEvent e){purge(e.getPlayer());delayed(e.getPlayer());}
    @EventHandler(priority=EventPriority.MONITOR) public void join(PlayerJoinEvent e){delayed(e.getPlayer());}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void mode(PlayerGameModeChangeEvent e){if(e.getNewGameMode()!=GameMode.CREATIVE)delayed(e.getPlayer());}
}
