package de.maxzwo.tpodsmp;
import java.nio.file.*;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.world.*;
import org.bukkit.event.inventory.*;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.configuration.file.YamlConfiguration;
import io.papermc.paper.registry.data.dialog.*;
import io.papermc.paper.registry.data.dialog.body.*;
import io.papermc.paper.registry.data.dialog.input.*;
import net.kyori.adventure.text.format.TextDecoration;
final class BuildHolograms35 implements Listener {
 static final NamespacedKey ID=new NamespacedKey("tpodsmp","own_hologram35");
 static final Map<UUID,Holo> records=new LinkedHashMap<>();
 final Map<UUID,Pair> spawned=new HashMap<>();
 final SmpCore core;final Path file;boolean ready;
 record Holo(UUID id,UUID owner,UUID world,double x,double y,double z,String text){Location location(){World w=Bukkit.getWorld(world);return w==null?null:new Location(w,x,y,z);}}
 record Pair(TextDisplay text,Interaction hit){}
 BuildHolograms35(SmpCore core){
  this.core=core;file=core.dir().resolve("bau-hologramme.yml");
  try{YamlConfiguration cfg=new YamlConfiguration();if(Files.exists(file))cfg.load(file.toFile());var all=cfg.getConfigurationSection("holograms");
   if(all!=null)for(String key:all.getKeys(false)){var n=all.getConfigurationSection(key);Holo h=new Holo(UUID.fromString(key),UUID.fromString(n.getString("owner")),UUID.fromString(n.getString("world")),n.getDouble("x"),n.getDouble("y"),n.getDouble("z"),n.getString("text",""));if(!valid(h.text))throw new IllegalArgumentException("Invalid hologram "+key);records.put(h.id,h);}
   ready=true;Bukkit.getPluginManager().registerEvents(this,core);for(Holo h:records.values())spawn(h);
  }catch(Exception e){ready=false;records.clear();core.getLogger().warning("Eigene Hologramme: Datei konnte nicht sicher gelesen werden; unverändert.");}
 }
 static int visible(String s){String plain=s.replaceAll("(?i)(?:&|§)x(?:(?:&|§)[0-9a-f]){6}","").replaceAll("(?i)(?:&|§)#[0-9a-f]{6}","").replaceAll("(?i)(?:&|§)[0-9a-fk-orghijpqs]","");return plain.codePointCount(0,plain.length());}
 static boolean valid(String s){return s!=null&&s.length()<=512&&!s.isBlank()&&visible(s)>0&&visible(s)<=30&&s.codePoints().noneMatch(Character::isISOControl);}
 static boolean intersects(World w,int x0,int y0,int z0,int x1,int y1,int z1){return records.values().stream().anyMatch(h->h.world.equals(w.getUID())&&h.x>=x0&&h.x<x1+1&&h.z>=z0&&h.z<z1+1&&h.y>=y0&&h.y<y1+3);}
 void save()throws Exception{if(!ready)throw new IllegalStateException();YamlConfiguration cfg=new YamlConfiguration();for(Holo h:records.values()){String k="holograms."+h.id+".";cfg.set(k+"owner",h.owner.toString());cfg.set(k+"world",h.world.toString());cfg.set(k+"x",h.x);cfg.set(k+"y",h.y);cfg.set(k+"z",h.z);cfg.set(k+"text",h.text);}Store.save(cfg,file);}
 boolean permitted(Player p,Location at){return ready&&at!=null&&BuildToolNpc120.allowed(p)&&p.getWorld().equals(at.getWorld())&&p.getLocation().distanceSquared(at)<=100&&at.getWorld().isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4)&&BuildTools121.mayRemove(p,at.getBlock())&&BuildTools121.mayRemove(p,at.clone().subtract(0,1.5,0).getBlock());}
 boolean mayEdit(Player p,Holo h){return h!=null&&h.owner.equals(p.getUniqueId())&&records.get(h.id)==h&&permitted(p,h.location());}
 void spawn(Holo h){
  Location at=h.location();if(at==null||!BuildToolNpc120.build(at.getWorld())||!at.getWorld().isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4)||spawned.containsKey(h.id))return;
  TextDisplay d=at.getWorld().spawn(at,TextDisplay.class,t->{t.setPersistent(false);t.setInvulnerable(true);t.setGravity(false);t.setBillboard(Display.Billboard.CENTER);t.setDefaultBackground(false);t.setBackgroundColor(Color.fromARGB(0));t.setShadowed(true);t.setLineWidth(1024);t.text(Style.text(h.text).decoration(TextDecoration.ITALIC,false));t.getPersistentDataContainer().set(ID,PersistentDataType.STRING,h.id.toString());});
  try{Interaction hit=at.getWorld().spawn(at.clone().subtract(0,.1,0),Interaction.class,i->{i.setPersistent(false);i.setInvulnerable(true);i.setResponsive(true);i.setInteractionHeight(.5f);i.setInteractionWidth(Math.max(.65f,visible(h.text)*.12f));i.getPersistentDataContainer().set(ID,PersistentDataType.STRING,h.id.toString());});spawned.put(h.id,new Pair(d,hit));}
  catch(RuntimeException e){d.remove();throw e;}
 }
 void despawn(UUID id){Pair pair=spawned.remove(id);if(pair!=null){pair.text.remove();pair.hit.remove();}}
 void placeDialog(Player p,Block block){
  Location at=block.getLocation().add(.5,2.15,.5);if(!permitted(p,at)||!BuildTools121.held(p).equals("own_hologram")){SmpCore.msg(p,"&cHier kannst du kein Hologramm platzieren.");return;}
  if(records.values().stream().filter(h->h.owner.equals(p.getUniqueId())).count()>=128){SmpCore.msg(p,"&cDu hast das Limit von 128 eigenen Hologrammen erreicht.");return;}
  input(p,"",value->place(p,at,value));
 }
 void input(Player p,String initial,java.util.function.Consumer<String> action){
  UUID token=UUID.randomUUID();BuildTools121.sessions.put(p.getUniqueId(),token);
  p.showDialog(Dialog.create(factory->factory.empty()
   .base(DialogBase.create(Style.text("&eHologramm Text"),null,true,false,DialogBase.DialogAfterAction.CLOSE,List.of(),List.of(DialogInput.text("text",220,Style.text("&fEingabe"),true,initial,512,null))))
   .type(DialogType.notice(ActionButton.create(Style.text("&aBestätigen"),null,220,BuildTools121.cb(p,token,v->{BuildTools121.sessions.remove(p.getUniqueId());action.accept(v.getText("text"));}))))));
 }
 void success(Player p,String label){p.showTitle(net.kyori.adventure.title.Title.title(Style.text("&a✔"),Style.text("&e"+label)));}
 void place(Player p,Location at,String text){
  if(text==null||!valid(text.trim())){SmpCore.msg(p,"&cDer Text muss 1 bis 30 sichtbare Zeichen enthalten.");return;}
  if(!permitted(p,at)||!BuildTools121.held(p).equals("own_hologram")||records.values().stream().anyMatch(h->h.world.equals(at.getWorld().getUID())&&h.location()!=null&&h.location().distanceSquared(at)<.15))return;
  if(records.values().stream().filter(h->h.owner.equals(p.getUniqueId())).count()>=128)return;
  Holo h=new Holo(UUID.randomUUID(),p.getUniqueId(),at.getWorld().getUID(),at.getX(),at.getY(),at.getZ(),text.trim());records.put(h.id,h);
  try{spawn(h);save();BuildTools121.consume(p);p.saveData();success(p,"Hologramm gesetzt");}
  catch(Exception e){records.remove(h.id);despawn(h.id);try{save();}catch(Exception ignored){}SmpCore.msg(p,"&cHologramm konnte nicht gespeichert werden.");}
 }
 static final class Menu implements InventoryHolder {
  final Holo h;final boolean confirm;Inventory inv;
  Menu(Holo h,boolean confirm){this.h=h;this.confirm=confirm;}
  public Inventory getInventory(){return inv;}
 }
 static ItemStack menuItem(Material material,String name,String... lore){
  ItemStack i=new ItemStack(material);var meta=i.getItemMeta();
  meta.displayName(Style.text(name).decoration(TextDecoration.ITALIC,false));
  meta.lore(Arrays.stream(lore).map(Style::text).map(c->c.decoration(TextDecoration.ITALIC,false)).toList());
  i.setItemMeta(meta);return i;
 }
 static void fillSlots(Inventory inv){for(int i=0;i<inv.getSize();i++)inv.setItem(i,CreativeAxe39.filler());}
 static ItemStack choice(boolean yes){
  ItemStack i=menuItem(Material.PAPER,yes?"&aHologramm abbauen":"&cHologramm nicht abbauen");
  var meta=i.getItemMeta();meta.setItemModel(NamespacedKey.minecraft(yes?"tpod/gui/confirm_flat":"tpod/gui/decline_flat"));i.setItemMeta(meta);return i;
 }
 void edit(Player p,Holo h){
  if(!mayEdit(p,h)){SmpCore.msg(p,"&cDu kannst hier nur deine eigenen Hologramme bearbeiten.");return;}
  Menu m=new Menu(h,false);m.inv=Bukkit.createInventory(m,InventoryType.HOPPER,net.kyori.adventure.text.Component.text("        ").append(Style.text("&8Hologramm bearbeiten")));
  fillSlots(m.inv);m.inv.setItem(1,menuItem(Material.NAME_TAG,"&eHologramm umbenennen","&8► &fGib dem Hologramm einen","   &fneuen Anzeigetext."));
  m.inv.setItem(3,menuItem(Material.LAVA_BUCKET,"&cHologramm abbauen","&8► &fKlicke hier, um das &eHologramm","   &fin dein Inventar legen zu","   &flassen."));
  p.openInventory(m.inv);
 }
 @EventHandler(priority=EventPriority.HIGHEST) public void menuClick(InventoryClickEvent e){
  if(!(e.getView().getTopInventory().getHolder() instanceof Menu m))return;
  e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player p))return;
  int slot=e.getRawSlot();
  if(m.confirm?slot!=0&&slot!=4:slot!=1&&slot!=3)return;
  Bukkit.getScheduler().runTask(core,()->{
   if(!p.isOnline()||p.getOpenInventory().getTopInventory().getHolder()!=m)return;
   if(!mayEdit(p,m.h)){p.closeInventory();return;}
   if(m.confirm){p.closeInventory();if(slot==4)remove(p,m.h);}
   else if(slot==1){p.closeInventory();input(p,m.h.text,value->rename(p,m.h,value));}
   else confirm(p,m.h);
  });
 }
 @EventHandler(priority=EventPriority.HIGHEST) public void menuDrag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu)e.setCancelled(true);}
 void rename(Player p,Holo h,String value){
  if(!mayEdit(p,h)||value==null||!valid(value.trim())){SmpCore.msg(p,"&cDer Text muss 1 bis 30 sichtbare Zeichen enthalten.");return;}
  Holo next=new Holo(h.id,h.owner,h.world,h.x,h.y,h.z,value.trim());records.put(h.id,next);try{save();}catch(Exception e){records.put(h.id,h);return;}
  despawn(h.id);spawn(next);p.sendActionBar(Style.text("&a✔ &7&oText geändert"));
 }
 void confirm(Player p,Holo h){
  if(!mayEdit(p,h))return;
  Menu m=new Menu(h,true);m.inv=Bukkit.createInventory(m,InventoryType.HOPPER,net.kyori.adventure.text.Component.text("        ").append(Style.text("&8Hologramm abbauen?")));
  for(int i=0;i<m.inv.getSize();i++)m.inv.setItem(i,CreativeAxe39.confirmFiller());m.inv.setItem(0,choice(false));m.inv.setItem(2,menuItem(Material.ARMOR_STAND,"&eHologramm"));m.inv.setItem(4,choice(true));p.openInventory(m.inv);
 }
 void remove(Player p,Holo h){
  if(!mayEdit(p,h))return;ItemStack token=BuildToolNpc120.byKind("own_hologram");if(!BuildShowcase121.room(p,List.of(token))){SmpCore.msg(p,"&cDein Inventar ist voll.");return;}
  records.remove(h.id);try{save();}catch(Exception e){records.put(h.id,h);return;}despawn(h.id);p.getInventory().addItem(token);p.saveData();success(p,"Hologramm abgebaut");
 }
 Holo from(Entity entity){String id=entity.getPersistentDataContainer().get(ID,PersistentDataType.STRING);if(id==null)return null;try{return records.get(UUID.fromString(id));}catch(Exception e){return null;}}
 final Map<UUID,Long> clicks=new HashMap<>();
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void interact(PlayerInteractEntityEvent e){if(e.getHand()!=EquipmentSlot.HAND)return;Holo h=from(e.getRightClicked());if(h==null)return;e.setCancelled(true);Player p=e.getPlayer();long now=System.currentTimeMillis();if(now-clicks.getOrDefault(p.getUniqueId(),0L)<250)return;clicks.put(p.getUniqueId(),now);Bukkit.getScheduler().runTask(core,()->{if(p.isOnline())edit(p,h);});}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void interactAt(PlayerInteractAtEntityEvent e){interact(e);}
 @EventHandler(priority=EventPriority.HIGHEST) public void damage(EntityDamageEvent e){if(from(e.getEntity())!=null)e.setCancelled(true);}
 @EventHandler public void load(ChunkLoadEvent e){for(Holo h:records.values())if(h.world.equals(e.getWorld().getUID())&&((int)Math.floor(h.x)>>4)==e.getChunk().getX()&&((int)Math.floor(h.z)>>4)==e.getChunk().getZ())spawn(h);}
 @EventHandler public void unload(ChunkUnloadEvent e){for(Holo h:records.values())if(h.world.equals(e.getWorld().getUID())&&((int)Math.floor(h.x)>>4)==e.getChunk().getX()&&((int)Math.floor(h.z)>>4)==e.getChunk().getZ())despawn(h.id);}
 @EventHandler public void unloadWorld(WorldUnloadEvent e){for(Holo h:records.values())if(h.world.equals(e.getWorld().getUID()))despawn(h.id);}
 @EventHandler public void quit(PlayerQuitEvent e){clicks.remove(e.getPlayer().getUniqueId());}
 void close(){for(UUID id:List.copyOf(spawned.keySet()))despawn(id);records.clear();clicks.clear();ready=false;}
}
