package de.maxzwo.tpodsmp;
import java.util.*;
import java.nio.file.*;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.world.*;
import org.bukkit.inventory.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import io.papermc.paper.registry.data.dialog.*;
import io.papermc.paper.registry.data.dialog.body.*;
import io.papermc.paper.registry.data.dialog.input.*;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.type.*;

/** Local durable Vitrinen; the existing main-pack model is rendered by an ItemDisplay. */
final class BuildShowcase121 implements Listener {
 static SmpCore core;static BuildShowcase121 listener;static Path path;static boolean ready;static org.bukkit.scheduler.BukkitTask animation;
 static final NamespacedKey ID=new NamespacedKey("tpodsmp","bauvitrine");
 static final Map<String,Case> cases=new LinkedHashMap<>();
 static final Map<String,List<Entity>> entities=new HashMap<>();
 static final Map<String,ItemDisplay> exhibited=new HashMap<>();
 static final Map<String,Long> interactions=new HashMap<>();
 static class Case {UUID owner,world;int x,y,z;float yaw;ItemStack item;String description="";boolean label=true;
  String key(){return world+":"+x+":"+y+":"+z;}
  Location location(){World w=Bukkit.getWorld(world);return w==null?null:new Location(w,x,y,z);}
 }
 static void install(SmpCore p){core=p;path=p.getDataFolder().toPath().resolve("bau-vitrinen.yml");listener=new BuildShowcase121();try{
  YamlConfiguration cfg=new YamlConfiguration();if(Files.exists(path))cfg.load(path.toFile());var all=cfg.getConfigurationSection("cases");
  if(all!=null)for(String key:all.getKeys(false)){var n=all.getConfigurationSection(key);Case c=new Case();c.owner=UUID.fromString(n.getString("owner"));c.world=UUID.fromString(n.getString("world"));c.x=n.getInt("x");c.y=n.getInt("y");c.z=n.getInt("z");c.yaw=(float)n.getDouble("yaw");c.description=n.getString("description","");c.label=n.getBoolean("label",true);c.item=n.getItemStack("item");cases.put(c.key(),c);}
  ready=true;Bukkit.getPluginManager().registerEvents(listener,p);for(Case c:cases.values())safeSpawn(c);
 }catch(Exception ex){ready=false;p.getLogger().warning("Bau-Vitrinen: Datendatei konnte nicht vollständig geladen werden. Keine Änderungen: "+ex.getClass().getSimpleName());}}
 static void save() throws Exception {if(!ready)throw new IllegalStateException("Vitrinen nicht geladen");YamlConfiguration cfg=new YamlConfiguration();for(Case c:cases.values()){String k="cases."+c.key()+".";cfg.set(k+"owner",c.owner.toString());cfg.set(k+"world",c.world.toString());cfg.set(k+"x",c.x);cfg.set(k+"y",c.y);cfg.set(k+"z",c.z);cfg.set(k+"yaw",c.yaw);cfg.set(k+"description",c.description);cfg.set(k+"label",c.label);cfg.set(k+"item",c.item);}Store.save(cfg,path);}
 static Case at(Block b){Case c=cases.get(b.getWorld().getUID()+":"+b.getX()+":"+b.getY()+":"+b.getZ());return c==null?cases.get(b.getWorld().getUID()+":"+b.getX()+":"+(b.getY()-1)+":"+b.getZ()):c;}
 static boolean permitted(Player p,Case c){return BuildTools121.allowed(p)&&p.getWorld().getUID().equals(c.world)&&c.location()!=null&&p.getLocation().distanceSquared(c.location().add(.5,1,.5))<=64&&BuildTools121.mayRemove(p,c.location().getBlock())&&BuildTools121.mayRemove(p,c.location().getBlock().getRelative(BlockFace.UP));}
 static void place(Player p,Block target,Block against){
  if(!ready||!BuildTools121.allowed(p)||!BuildTools121.held(p).equals("display_case")||at(target)!=null||at(target.getRelative(BlockFace.UP))!=null||!target.getType().isAir()||!target.getRelative(BlockFace.UP).getType().isAir()||target.getY()+1>=target.getWorld().getMaxHeight())return;
  Block upper=target.getRelative(BlockFace.UP);BlockState old=target.getState(),up=upper.getState();if(!BuildTools121.mayPlace(p,target,Material.BARRIER,against))return;
  if(!BuildTools121.mayPlace(p,upper,Material.BARRIER,target)){old.update(true,false);return;}old.update(true,false);up.update(true,false);
  ItemStack token=p.getInventory().getItemInMainHand().clone();
  Case c=new Case();c.owner=p.getUniqueId();c.world=target.getWorld().getUID();c.x=target.getX();c.y=target.getY();c.z=target.getZ();c.yaw=p.getLocation().getYaw()+180;cases.put(c.key(),c);
  boolean consumed=false;
  try{save();BuildTools121.consume(p);consumed=true;p.saveData();spawn(c);p.playSound(target.getLocation(),Sound.BLOCK_GLASS_PLACE,1,1);}catch(Exception ex){cases.remove(c.key());despawn(c);if(consumed){p.getInventory().setItemInMainHand(token);p.saveData();}try{save();}catch(Exception ignored){}core.getLogger().warning("Vitrine konnte nicht erstellt werden: "+ex.getClass().getSimpleName());}
 }
 static void spawn(Case c){
  Location at=c.location();if(at==null||!BuildToolNpc120.build(at.getWorld())||!at.getWorld().isChunkLoaded(c.x>>4,c.z>>4)||entities.containsKey(c.key()))return;
  World w=at.getWorld();List<Entity> out=new ArrayList<>();entities.put(c.key(),out);
  try{
   ItemStack model=BuildToolNpc120.byKind("display_case");out.add(w.spawn(at.clone().add(.5,.5,.5),ItemDisplay.class,e->{e.setPersistent(false);e.setInvulnerable(true);e.setItemStack(model);e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);e.setRotation(c.yaw,0);}));
   out.add(w.spawn(at.clone().add(.5,0,.5),Interaction.class,e->{e.setPersistent(false);e.setResponsive(true);e.setInteractionWidth(1f);e.setInteractionHeight(2f);e.getPersistentDataContainer().set(ID,PersistentDataType.STRING,c.key());}));
   if(c.item!=null){
    ItemDisplay display=w.spawn(at.clone().add(.5,1.35,.5),ItemDisplay.class,e->{
      e.setPersistent(false);e.setInvulnerable(true);e.setItemStack(c.item);
      e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);e.setBillboard(itemBillboard());
      e.setRotation(0,0);
      e.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(),new org.joml.Quaternionf(),new org.joml.Vector3f(.55f),new org.joml.Quaternionf()));
    });out.add(display);exhibited.put(c.key(),display);
   }
   if(c.label&&c.item!=null)out.add(w.spawn(at.clone().add(.5,3.15,.5),TextDisplay.class,e->{e.setPersistent(false);e.setInvulnerable(true);e.text(c.item==null?BuildTools121.t("&fVitrine"):c.item.getItemMeta().displayName()!=null?c.item.getItemMeta().displayName():Component.text(GermanItems563.name(c.item),NamedTextColor.WHITE));e.setBillboard(Display.Billboard.CENTER);e.setDefaultBackground(false);e.setBackgroundColor(Color.fromARGB(0));e.setShadowed(true);e.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(),new org.joml.Quaternionf(),new org.joml.Vector3f(.7f),new org.joml.Quaternionf()));}));
  }catch(Exception ex){despawn(c);throw new IllegalStateException("Vitrinenmodell konnte nicht geladen werden",ex);}
 }
 // Native client-side yaw tracking: the item faces each viewer horizontally, without pitching.
 static Display.Billboard itemBillboard(){return Display.Billboard.VERTICAL;}
 static void despawn(Case c){exhibited.remove(c.key());var old=entities.remove(c.key());if(old!=null)old.forEach(Entity::remove);}
 static void safeSpawn(Case c){try{spawn(c);}catch(Exception ex){core.getLogger().warning("Vitrinenmodell konnte nicht geladen werden: "+ex.getClass().getSimpleName());}}
 static void refresh(Case c){despawn(c);safeSpawn(c);}
 static Case from(Entity e){return cases.get(e.getPersistentDataContainer().get(ID,PersistentDataType.STRING));}
 static void interactOnce(Player p,Case c,boolean left){
  if(!p.isOnline()||!BuildToolNpc120.build(p.getWorld())||cases.get(c.key())!=c||c.location()==null||!p.getWorld().getUID().equals(c.world)||p.getLocation().distanceSquared(c.location().add(.5,1,.5))>64)return;
  String key=p.getUniqueId()+":"+c.key()+":"+left;long now=System.currentTimeMillis();if(now-interactions.getOrDefault(key,0L)<150)return;interactions.put(key,now);if(interactions.size()>512)interactions.entrySet().removeIf(x->now-x.getValue()>1000);
  if(left){if(p.isSneaking()){if(permitted(p,c))replace(p,c);else SmpCore.msg(p,"&cDu hast hier keine Baurechte.");}return;}
  if(p.isSneaking()&&permitted(p,c))settings(p,c);else if(c.item!=null)view(p,c);
 }
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void interact(PlayerInteractEntityEvent e){if(e.getHand()!=EquipmentSlot.HAND)return;Case c=from(e.getRightClicked());if(c==null)return;e.setCancelled(true);Player p=e.getPlayer();Bukkit.getScheduler().runTask(core,()->interactOnce(p,c,false));}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void interactAt(PlayerInteractAtEntityEvent e){interact(e);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void hit(io.papermc.paper.event.player.PrePlayerAttackEntityEvent e){Case c=from(e.getAttacked());if(c==null)return;e.setCancelled(true);Player p=e.getPlayer();Bukkit.getScheduler().runTask(core,()->interactOnce(p,c,true));}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void damage(EntityDamageByEntityEvent e){Case c=from(e.getEntity());if(c==null)return;e.setCancelled(true);if(e.getDamager() instanceof Player p)Bukkit.getScheduler().runTask(core,()->interactOnce(p,c,true));}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void block(BlockPlaceEvent e){if(!BuildTools121.validating&&at(e.getBlockPlaced())!=null)e.setCancelled(true);}
 @EventHandler public void load(ChunkLoadEvent e){if(!ready)return;for(Case c:cases.values())if(c.world.equals(e.getWorld().getUID())&&c.x>>4==e.getChunk().getX()&&c.z>>4==e.getChunk().getZ())safeSpawn(c);}
 @EventHandler public void unload(ChunkUnloadEvent e){for(Case c:cases.values())if(c.world.equals(e.getWorld().getUID())&&c.x>>4==e.getChunk().getX()&&c.z>>4==e.getChunk().getZ())despawn(c);}
 static void view(Player p,Case c){
  if(c.item==null)return;ItemStack item=c.item.clone();
  Component title=item.getItemMeta().displayName()!=null?item.getItemMeta().displayName():BuildTools121.t("&6"+GermanItems563.name(item));
  var body=DialogBody.item(item,DialogBody.plainMessage(BuildTools121.t(c.description.isBlank()?" ":c.description),300),true,true,22,22);
  var base=DialogBase.create(title,null,true,false,DialogBase.DialogAfterAction.CLOSE,List.of(body),List.of());
  p.showDialog(Dialog.create(b->b.empty().base(base).type(DialogType.notice(ActionButton.create(BuildTools121.t("&7Schließen"),null,220,null)))));
 }
 static void settings(Player p,Case c){
  if(!permitted(p,c))return;UUID token=UUID.randomUUID();BuildTools121.sessions.put(p.getUniqueId(),token);
  var check=DialogInput.bool("label",BuildTools121.t("&fHologramm anzeigen"),c.label,"true","false");
  var multi=TextDialogInput.MultilineOptions.create(null,200);
  var input=DialogInput.text("description",300,BuildTools121.t("&fVitrine Beschreibung"),true,c.description,600,multi);
  var saveButton=BuildTools121.button("&aSpeichern",BuildTools121.cb(p,token,v->{
   if(!permitted(p,c)||cases.get(c.key())!=c)return;BuildTools121.sessions.remove(p.getUniqueId());
   String old=c.description;boolean ol=c.label;c.description=Optional.ofNullable(v.getText("description")).orElse("");if(c.description.length()>600)c.description=c.description.substring(0,600);c.label=Boolean.TRUE.equals(v.getBoolean("label"));
   try{save();}catch(Exception ex){c.description=old;c.label=ol;return;}refresh(c);p.playSound(p.getLocation(),Sound.BLOCK_ANVIL_USE,1,1);
  }));
  var removeButton=BuildTools121.button("&cVitrine aufheben",BuildTools121.cb(p,token,v->{BuildTools121.sessions.remove(p.getUniqueId());remove(p,c);}));
  var base=DialogBase.create(BuildTools121.t("&eVitrine Einstellungen"),null,true,false,DialogBase.DialogAfterAction.CLOSE,List.of(),List.of(check,input));
  p.showDialog(Dialog.create(b->b.empty().base(base).type(DialogType.multiAction(List.of(saveButton,removeButton),null,2))));
 }
 static boolean room(Player p,List<ItemStack> items){ItemStack[] contents=p.getInventory().getStorageContents();for(ItemStack in:items){if(in==null)continue;int left=in.getAmount();for(int i=0;i<contents.length&&left>0;i++){var cur=contents[i];if(cur!=null&&cur.isSimilar(in)){int n=Math.min(left,cur.getMaxStackSize()-cur.getAmount());if(n>0){cur=cur.clone();cur.setAmount(cur.getAmount()+n);contents[i]=cur;left-=n;}}}for(int i=0;i<contents.length&&left>0;i++)if(contents[i]==null||contents[i].getType().isAir()){int n=Math.min(left,in.getMaxStackSize());contents[i]=in.asQuantity(n);left-=n;}if(left>0)return false;}return true;}
 static void replace(Player p,Case c){if(!permitted(p,c)||cases.get(c.key())!=c)return;ItemStack in=p.getInventory().getItemInMainHand();ItemStack previous=c.item;if(previous!=null&&!room(p,List.of(previous))){p.sendMessage(Component.text("Dein Inventar ist voll.",NamedTextColor.RED));return;}if(in.getType().isAir()&&previous==null)return;c.item=in.getType().isAir()?null:in.asOne();try{save();}catch(Exception ex){c.item=previous;return;}if(!in.getType().isAir())BuildTools121.consume(p);if(previous!=null)p.getInventory().addItem(previous);p.saveData();refresh(c);p.playSound(p.getLocation(),c.item==null?Sound.ENTITY_ITEM_FRAME_REMOVE_ITEM:Sound.ENTITY_ITEM_FRAME_ADD_ITEM,1,1);}
 static void remove(Player p,Case c){if(!permitted(p,c)||cases.get(c.key())!=c)return;List<ItemStack> give=new ArrayList<>();give.add(BuildToolNpc120.byKind("display_case"));if(c.item!=null)give.add(c.item);if(!room(p,give)){p.sendMessage(Component.text("Dein Inventar ist voll.",NamedTextColor.RED));return;}Location at=c.location();if(!BuildTools121.mayRemove(p,at.getBlock())||!BuildTools121.mayRemove(p,at.getBlock().getRelative(BlockFace.UP)))return;cases.remove(c.key());try{save();}catch(Exception ex){cases.put(c.key(),c);return;}despawn(c);p.getInventory().addItem(give.toArray(ItemStack[]::new));p.saveData();p.closeInventory();p.playSound(p.getLocation(),Sound.ENTITY_ITEM_PICKUP,1,1);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void breakBlock(BlockBreakEvent e){if(!BuildTools121.validating&&at(e.getBlock())!=null)e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void explode(EntityExplodeEvent e){e.blockList().removeIf(b->at(b)!=null);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void explode(BlockExplodeEvent e){e.blockList().removeIf(b->at(b)!=null);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void piston(BlockPistonExtendEvent e){if(e.getBlocks().stream().anyMatch(b->at(b)!=null||at(b.getRelative(e.getDirection()))!=null))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void piston(BlockPistonRetractEvent e){if(e.getBlocks().stream().anyMatch(b->at(b)!=null||at(b.getRelative(e.getDirection().getOppositeFace()))!=null))e.setCancelled(true);}
 static void close(){if(animation!=null){animation.cancel();animation=null;}interactions.clear();ready=false;for(Case c:cases.values())despawn(c);cases.clear();exhibited.clear();if(listener!=null)HandlerList.unregisterAll(listener);core=null;}
}
