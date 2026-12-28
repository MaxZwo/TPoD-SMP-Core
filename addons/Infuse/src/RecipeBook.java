package integration;

import java.nio.file.*;
import java.util.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import dev.duckiee2.Managers.Effects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.*;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;

public final class RecipeBook implements Listener, CommandExecutor {
    static final Set<String> ICONS=Set.of("amethyst_shard","beacon","bell","blue_ice","cake","conduit","creeper_head","crying_obsidian","diamond_block","dragon_breath","dragon_egg","dragon_head","dune_armor_trim_smithing_template","elytra","emerald_block","enchanted_golden_apple","end_crystal","ender_eye","feather","fire_charge","goat_horn","gold_block","golden_apple","heart_of_the_sea","honey_bottle","lightning_rod","lodestone","magma_cream","nether_wart","netherite_pickaxe","netherite_sword","powder_snow_bucket","prismarine_shard","rabbit_foot","recovery_compass","sculk_shrieker","sea_lantern","silence_armor_trim_smithing_template","sugar","suspicious_stew","tide_armor_trim_smithing_template","totem_of_undying","trident","vex_armor_trim_smithing_template","wither_skeleton_skull");
    static Path mark(String key) {
        return Scope.plugin.getDataFolder().toPath().resolve("crafted").resolve(NamespacedKey.minecraft(key).getKey()+".lock");
    }
    static boolean claim(Player player,String key) {
        try {
            Path file=mark(key);
            Files.createDirectories(file.getParent());
            Files.writeString(file,UUID.randomUUID().toString(),StandardOpenOption.CREATE_NEW);
            return true;
        } catch(FileAlreadyExistsException ex) {
            player.sendMessage("Dieser Infuse-Effekt wurde bereits hergestellt.");
        } catch(java.io.IOException ex) {
            Scope.plugin.getLogger().log(java.util.logging.Level.SEVERE,"Herstellung konnte nicht gespeichert werden",ex);
            player.sendMessage("Herstellung momentan nicht möglich.");
        }
        return false;
    }
    private static NamespacedKey deathKey(){return new NamespacedKey(Scope.plugin,"death-craft");}
    private static final org.bukkit.persistence.PersistentDataType<String,String> STRING=org.bukkit.persistence.PersistentDataType.STRING;

    private static String effect(ItemStack stack){
        if(stack==null || !stack.hasItemMeta())return null;
        var model=stack.getItemMeta().getItemModel();
        return model!=null && model.getNamespace().equals("infuse") && Effects.isEffect(stack)?model.getKey():null;
    }
    private static String generation(String id)throws java.io.IOException{
        Path file=mark(id);
        if(!Files.exists(file))return null;
        String token=Files.readString(file);
        return token.isEmpty()?"legacy":token;
    }
    static void recordDeathDrop(ItemStack stack){
        String id=effect(stack);
        if(id==null)return;
        try{
            String token=generation(id);
            if(token!=null)stack.editMeta(m->m.getPersistentDataContainer().set(deathKey(),STRING,token));
        }catch(java.io.IOException ex){Scope.plugin.getLogger().log(java.util.logging.Level.WARNING,"Todesdrop erfassen",ex);}
    }
    public static org.bukkit.entity.Item drop(World world,Location at,ItemStack stack){
        recordDeathDrop(stack);
        return world.dropItemNaturally(at,stack);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void death(org.bukkit.event.entity.PlayerDeathEvent e){
        if(Scope.world(e.getEntity().getWorld())&&!e.getKeepInventory())e.getDrops().forEach(RecipeBook::recordDeathDrop);
    }
    @EventHandler public void lost(org.bukkit.event.entity.EntityRemoveEvent e){
        if(!(e.getEntity() instanceof org.bukkit.entity.Item item))return;
        switch(e.getCause()){
            case DEATH,DESPAWN,EXPLODE,OUT_OF_WORLD,DISCARD -> {}
            default -> {return;}
        }
        var stack=item.getItemStack();
        String id=effect(stack);
        if(id==null)return;
        String token=stack.getItemMeta().getPersistentDataContainer().get(deathKey(),STRING);
        try{
            if(token!=null && token.equals(generation(id)))Files.deleteIfExists(mark(id));
        }catch(java.io.IOException ex){Scope.plugin.getLogger().log(java.util.logging.Level.SEVERE,"Rezeptfreigabe für "+id,ex);}
    }
    public static boolean brew(boolean matches,Player p,String key) {
        if(!matches)return false;
        if(p.getInventory().firstEmpty()<0){p.sendMessage("Du brauchst einen freien Inventarplatz.");return false;}
        return claim(p,key);
    }
    private static String key(Recipe recipe) {
        if(recipe instanceof Keyed k && k.getKey().getNamespace().equals(new NamespacedKey(Scope.plugin,"recipe").getNamespace()))return k.getKey().getKey();
        return null;
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void table(CraftItemEvent e) {
        String id=key(e.getRecipe());
        if(id==null)return;
        if(!(e.getWhoClicked() instanceof Player p) || !Scope.active(p) ||
           (e.getClick()!=ClickType.LEFT && e.getClick()!=ClickType.RIGHT) || e.getAction()!=InventoryAction.PICKUP_ALL || !claim(p,id))e.setCancelled(true);
    }
    @EventHandler public void preview(PrepareItemCraftEvent e) {
        String id=key(e.getRecipe());
        if(id!=null && Files.exists(mark(id)))e.getInventory().setResult(null);
    }
    @EventHandler(ignoreCancelled=true) public void auto(org.bukkit.event.block.CrafterCraftEvent e) {
        if(key(e.getRecipe())!=null)e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void shortcut(org.bukkit.event.player.PlayerCommandPreprocessEvent e) {
        if(e.getMessage().equalsIgnoreCase("/recipe") && Scope.active(e.getPlayer()))
            e.setMessage("/tpod-infuse:recipe");
    }
    public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        if(!(sender instanceof Player p) || !Scope.command(p))return true;
        var recipes=YamlConfiguration.loadConfiguration(new java.io.File(Scope.plugin.getDataFolder(),"recipes.yml")).getConfigurationSection("recipes");
        if(recipes==null){p.sendMessage("Keine Infuse-Rezepte geladen.");return true;}
        List<DialogBody> body=new ArrayList<>();
        for(String id:recipes.getKeys(false)) {
            var node=recipes.getConfigurationSection(id);
            ItemStack result=Effects.createByKey(id);
            if(result==null || node==null || node.getConfigurationSection("ingredients")==null)continue;
            boolean crafted=Files.exists(mark(id));
            var itemMeta=result.getItemMeta();
            var color=itemMeta instanceof org.bukkit.inventory.meta.PotionMeta potion && potion.getColor()!=null
                ? net.kyori.adventure.text.format.TextColor.color(potion.getColor().asRGB())
                : net.kyori.adventure.text.format.NamedTextColor.WHITE;
            Component status=Component.text("herstellbar",crafted?net.kyori.adventure.text.format.NamedTextColor.RED:net.kyori.adventure.text.format.NamedTextColor.GREEN)
                .decoration(net.kyori.adventure.text.format.TextDecoration.STRIKETHROUGH,crafted);
            Component grid=Component.text(id.substring(0,1).toUpperCase(Locale.ROOT)+id.substring(1),color)
                .append(Component.text(" · ",net.kyori.adventure.text.format.NamedTextColor.GRAY)).append(status)
                .append(Component.text("\nWerkbank",net.kyori.adventure.text.format.NamedTextColor.WHITE));
            for(String row:node.getStringList("shape")){
                grid=grid.append(Component.newline());
                for(char slot:row.toCharArray()){
                    Material mat=Material.matchMaterial(node.getString("ingredients."+slot,""));
                    if(mat==null){grid=grid.append(Component.text("    "));continue;}
                    Component name=Component.translatable(mat.translationKey());
                    String sprite=mat.getKey().getKey();
                    Component cell=Scope.hasPack(p) && ICONS.contains(sprite)
                        ? Component.object(net.kyori.adventure.text.object.ObjectContents.sprite(
                            net.kyori.adventure.key.Key.key("minecraft:gui"),
                            net.kyori.adventure.key.Key.key("infuse:recipe/"+sprite))).hoverEvent(new ItemStack(mat))
                        : name;
                    grid=grid.append(Component.text("  ")).append(cell);
                }
            }
            if(!Scope.hasPack(p)) result.editMeta(meta->meta.setItemModel(null));
            body.add(DialogBody.item(result,DialogBody.plainMessage(grid,260),true,true,48,48));
        }
        var base=DialogBase.create(Component.text("Infuse-Rezepte"),null,true,false,DialogBase.DialogAfterAction.CLOSE,body,List.of());
        p.showDialog(Dialog.create(f->f.empty().base(base).type(DialogType.notice(ActionButton.create(Component.text("Schließen"),null,140,null)))));
        return true;
    }
}


