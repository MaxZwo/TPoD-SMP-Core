package de.maxzwo.tpodsmp;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.BoundingBox;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import net.minecraft.core.BlockPos;

final class CreativeAxe39 implements Listener {
 static SmpCore core;
 static final Map<UUID,Location[]> selections=new HashMap<>();
 static final Set<UUID> busy=new HashSet<>();
 static final Set<Material> forbidden=Set.of(Material.BARRIER,Material.LIGHT,Material.BEDROCK,Material.DRAGON_EGG,Material.TNT,Material.RESPAWN_ANCHOR,Material.STRUCTURE_VOID,Material.MOVING_PISTON,Material.PISTON_HEAD,Material.NETHER_PORTAL,Material.END_PORTAL,Material.END_PORTAL_FRAME,Material.END_GATEWAY,Material.WATER,Material.LAVA,Material.FIRE,Material.SOUL_FIRE);
 static void install(SmpCore p){
  core=p;Bukkit.getPluginManager().registerEvents(new CreativeAxe39(),p);
  var c=p.getCommand("chatcolors");if(c!=null){c.setExecutor((sender,cmd,label,args)->{if(sender instanceof Player player)colors(player);return true;});c.setTabCompleter((sender,cmd,label,args)->List.of());}
 }
 static void colors(Player p){ChatColors40.open(p);}
 static final Map<UUID,BuildTools121.Selection> visuals=new HashMap<>();
 static void clearVisual(UUID id){var old=visuals.remove(id);if(old!=null)old.labels.forEach(Entity::remove);}
 static void clear(UUID id){clearVisual(id);selections.remove(id);}
 static void draw(Player p){
  UUID id=p.getUniqueId();if(!allowed(p)){clear(id);return;}var sel=visuals.get(id);if(sel==null)return;
  if(sel.until<System.currentTimeMillis()){clear(id);return;}
  if(busy.contains(id))return;
  if(!BuildTools121.held(p).equals("creative_axe")){sel.labels.forEach(Entity::remove);sel.labels.clear();return;}
  if(sel.a!=null&&sel.b!=null)BuildTools121.drawSelection(p,sel);
  else {Location at=sel.a!=null?sel.a:sel.b;if(at!=null)p.spawnParticle(Particle.DUST,at.clone().add(.5,.5,.5),1,new Particle.DustOptions(Color.RED,1.3f));}
 }
 static boolean allowed(Player p){return BuildTools121.allowed(p);}
 static boolean valid(Material m){String n=m.name();return m.isBlock()&&m.isItem()&&m.isSolid()&&!m.hasGravity()&&!forbidden.contains(m)&&!SmpWorldTools35.UNSAFE.contains(m)&&!n.contains("COMMAND")&&!n.contains("SHULKER")&&!n.contains("CHEST")&&!n.contains("SPAWNER")&&!n.contains("BANNER")&&!n.contains("SKULL")&&!n.contains("HEAD")&&!n.contains("CORAL")&&!n.contains("SCULK")&&!n.contains("FURNACE")&&!n.contains("PISTON")&&!n.contains("INFESTED")&&!n.contains("COPPER_GOLEM")&&!n.contains("VAULT")&&!n.contains("SHELF")&&!n.contains("CRAFTING")&&!n.contains("DISPENSER")&&!n.contains("DROPPER")&&!n.contains("BARREL")&&!n.contains("JUKEBOX")&&!n.contains("BEACON")&&!n.contains("BEE")&&!n.contains("CONDUIT")&&!n.contains("SIGN")&&!n.contains("BED")&&!n.contains("CAMPFIRE")&&!n.contains("BELL")&&!n.contains("LECTERN")&&!n.contains("DECORATED_POT")&&!n.contains("HOPPER")&&!n.contains("CAULDRON")&&!n.contains("BREWING")&&!n.contains("ENCHANTING")&&!n.contains("COMPARATOR")&&!n.contains("DAYLIGHT")&&!n.contains("CAKE")&&!n.contains("TRIAL")&&!n.contains("CANDLE")&&!n.contains("DOOR")&&!n.contains("FENCE_GATE")&&!n.contains("END_ROD");}
 static boolean ordinary(ItemStack i){return i!=null&&i.getAmount()>0&&BuildTools121.kind(i).isEmpty();}
 static java.util.Map<Material,Integer> stock(Player p){
  Map<Material,Integer> out=new LinkedHashMap<>();
  for(ItemStack item:p.getInventory().getStorageContents())if(ordinary(item)){
   if(valid(item.getType()))out.merge(item.getType(),item.getAmount(),Integer::sum);
   if(item.getAmount()==1&&item.getItemMeta() instanceof org.bukkit.inventory.meta.BlockStateMeta meta&&meta.getBlockState() instanceof ShulkerBox box)
    for(ItemStack inner:box.getInventory().getStorageContents())if(ordinary(inner)&&valid(inner.getType()))out.merge(inner.getType(),inner.getAmount(),Integer::sum);
  }return out;
 }
 static void use(PlayerInteractEvent e){
  e.setCancelled(true);e.setUseInteractedBlock(Event.Result.DENY);e.setUseItemInHand(Event.Result.DENY);
  Player p=e.getPlayer();if(!allowed(p)||!e.getAction().isLeftClick()&&!e.getAction().isRightClick())return;
  if(busy.contains(p.getUniqueId()))return;
  if(p.isSneaking()){if(e.getAction().isLeftClick())tutorial(p);else materials(p,0);return;}
  Block block=e.getClickedBlock();if(block==null)block=p.getTargetBlockExact(80,FluidCollisionMode.NEVER);if(block==null)return;
  Location[] sel=selections.computeIfAbsent(p.getUniqueId(),id->new Location[2]);int index=e.getAction().isLeftClick()?0:1;sel[index]=block.getLocation();
  clearVisual(p.getUniqueId());var v=new BuildTools121.Selection();v.a=sel[0];v.b=sel[1];v.until=System.currentTimeMillis()+180000;visuals.put(p.getUniqueId(),v);draw(p);
 }
 static void tutorial(Player p){UUID id=UUID.randomUUID();BuildTools121.sessions.put(p.getUniqueId(),id);
  BuildTools121.show(p,BuildTools121.gradient("Kreative Axt",0xBB40F0,0x3784CB,0x56DB88),List.of(
   DialogBody.plainMessage(Style.text("&fDiese Axt kann dir unglaublich viel Zeit und Arbeit ersparen, jedoch muss &cvorsichtig &fdamit umgegangen werden! Hier ein kleines Tutorial:"),340),
   DialogBody.plainMessage(Style.text("&61) &fMarkiere mit Linksklick eine Stelle und mit Rechtsklick eine andere Stelle.\n&bⓘ &fMit der Auswahl &eLuft &fkannst du Blöcke entfernen.\n\n&62) &fNutze &e'Sneak-Rechtsklick' &f, wenn du mit der Markierung zufrieden bist.\n\n&63) &fWähle einen Block aus. Ein Block des Materials im Inventar oder in einer Shulkerkiste reicht aus.\n\n&64) &fBestätige die Auswahl und die Region wird gefüllt oder geleert! Maximal 10.000 Blöcke."),340),
   DialogBody.plainMessage(Style.text("&c&lACHTUNG: &fDu kannst diese Aktion &cnicht &frückgängig machen. Gehe also &cvorsichtig &fmit dieser Axt um!"),340)),List.of(),List.of(BuildTools121.button("&aVerstanden",BuildTools121.cb(p,id,v->BuildTools121.sessions.remove(p.getUniqueId())))));
 }
 record Area(World w,int x,int y,int z,int dx,int dy,int dz){
  long volume(){return (long)dx*dy*dz;}
  Block at(int i){return w.getBlockAt(x+i%dx,y+i/dx%dy,z+i/dx/dy);}
  BoundingBox box(){return new BoundingBox(x,y,z,x+dx,y+dy,z+dz);}
 }
 static Area area(Player p){Location[] s=selections.get(p.getUniqueId());if(s==null||s[0]==null||s[1]==null||!p.getWorld().equals(s[0].getWorld())||!p.getWorld().equals(s[1].getWorld()))return null;Location a=s[0],b=s[1];return new Area(p.getWorld(),Math.min(a.getBlockX(),b.getBlockX()),Math.min(a.getBlockY(),b.getBlockY()),Math.min(a.getBlockZ(),b.getBlockZ()),Math.abs(a.getBlockX()-b.getBlockX())+1,Math.abs(a.getBlockY()-b.getBlockY())+1,Math.abs(a.getBlockZ()-b.getBlockZ())+1);}
 static Area checked(Player p){Area a=area(p);if(a==null||a.volume()<3){SmpCore.msg(p,"&cWähle mindestens 3 Blöcke aus");return null;}if(a.volume()>10000){SmpCore.msg(p,"&cDu kannst maximal 10.000 Blöcke auswählen.");return null;}return a;}
 static class Menu implements InventoryHolder {Inventory inv;final Area a;final List<Material> mats;final int page;final Material chosen;Menu(Area a,List<Material> mats,int page,Material chosen){this.a=a;this.mats=mats;this.page=page;this.chosen=chosen;}public Inventory getInventory(){return inv;}}
 static ItemStack item(Material m,String name,String... lines){ItemStack i=new ItemStack(m);var meta=i.getItemMeta();if(name!=null)meta.displayName(Style.text(name).decoration(TextDecoration.ITALIC,false));meta.lore(Arrays.stream(lines).map(Style::text).map(c->c.decoration(TextDecoration.ITALIC,false)).toList());i.setItemMeta(meta);return i;}
 static ItemStack model(Material mat,String name,String path,String... lore){ItemStack i=item(mat,name,lore);var m=i.getItemMeta();m.setItemModel(NamespacedKey.minecraft(path));i.setItemMeta(m);return i;}
 static ItemStack filler(){return confirmFiller();}
 static net.kyori.adventure.text.Component holoTitle(SmpCore core,Player p,String title){
  var label=net.kyori.adventure.text.Component.text("       ").append(Style.text("&8"+title));
  if(!core.javaPack(p))return label;
  var font=NamespacedKey.fromString("tpod:menus");
  return net.kyori.adventure.text.Component.empty().append(net.kyori.adventure.text.Component.text("\ue1f8\uf020\ue157",net.kyori.adventure.text.format.NamedTextColor.WHITE).font(font)).append(label);
 }
 static ItemStack confirmFiller(){return model(Material.PAPER," ","tpod/gui/confirm_slot");}
 static ItemStack airIcon(){return item(Material.BARRIER,"&cLuft","&8▸ &fEntfernt die Blöcke im","  &fausgewählten Bereich.");}
 static void materials(Player p,int page){Area a=checked(p);if(a==null)return;
  Map<Material,Integer> amounts=stock(p);List<Material> mats=new ArrayList<>(amounts.keySet());
  page=Math.max(0,Math.min(page,Math.max(0,mats.size()-1)/51));Menu m=new Menu(a,mats,page,null);int size=Math.min(54,9*((Math.min(51,mats.size()-page*51)+(page>0?1:0))/9+1));m.inv=Bukkit.createInventory(m,size,Style.text("&8Set Axt Material Auswahl"));
  for(int i=0;i<size;i++)m.inv.setItem(i,filler());
  for(int i=0;i<51&&page*51+i<mats.size();i++){Material mat=mats.get(page*51+i);m.inv.setItem(i,mat==Material.AIR?airIcon():item(mat,null,"&8▸ &7Wähle dieses Material aus, um","  &7deine Auswahl damit zu ersetzen!","","&8▸ &7Ein Block im Inventar oder in einer","  &7Shulkerkiste reicht aus.","  &7Er wird nicht verbraucht!","","&8• &7Benötigt: &e1 &7Block"));}
  m.inv.setItem(size-1,airIcon());if(page>0)m.inv.setItem(size-2,model(Material.PAPER,"&eZurück","tpod/gui/crate_arrow_left"));if((page+1)*51<mats.size())m.inv.setItem(size-3,model(Material.PAPER,"&eWeiter","tpod/gui/crate_arrow_right"));p.openInventory(m.inv);
 }
 static ItemStack choice(boolean yes,Material mat){return model(Material.PAPER,yes?(mat==Material.AIR?"&aRegion leeren":"&aRegion ersetzen"):"&cAbbrechen",yes?"tpod/gui/confirm_flat":"tpod/gui/decline_flat",yes?"&8▸ &7Ersetzt die ausgewählte Region":"&8▸ &7Bricht die Auswahl ab.",yes?(mat==Material.AIR?"  &7mit &cLuft&7!":"  &7mit &a"+GermanItems563.name(new ItemStack(mat))+"&7!"):"");}
 static void confirm(Player p,Area a,Material mat){Menu m=new Menu(a,List.of(),0,mat);m.inv=Bukkit.createInventory(m,InventoryType.HOPPER,MenuSurface107.confirmTitle(core,p,"Set Auswahl bestätigen"));for(int i=0;i<5;i++)m.inv.setItem(i,confirmFiller());m.inv.setItem(0,choice(false,mat));m.inv.setItem(2,mat==Material.AIR?airIcon():item(mat,null,"&7Blöcke: &e"+a.volume()));m.inv.setItem(4,choice(true,mat));p.openInventory(m.inv);}
 @EventHandler(priority=EventPriority.HIGHEST) public void click(InventoryClickEvent e){if(e.getView().getTopInventory().getHolder() instanceof ChatColors40.Holder){e.setCancelled(true);return;}if(!(e.getView().getTopInventory().getHolder() instanceof Menu m))return;e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player p))return;int slot=e.getRawSlot();if(slot<0||slot>=m.inv.getSize())return;Bukkit.getScheduler().runTask(core,()->{if(!p.isOnline()||!allowed(p)||p.getOpenInventory().getTopInventory().getHolder()!=m)return;if(m.chosen!=null){if(slot==0)p.closeInventory();if(slot==4){p.closeInventory();start(p,m.a,m.chosen);}}else if(slot==m.inv.getSize()-1)confirm(p,m.a,Material.AIR);else if(slot==m.inv.getSize()-2&&m.page>0)materials(p,m.page-1);else if(slot==m.inv.getSize()-3&&(m.page+1)*51<m.mats.size())materials(p,m.page+1);else if(slot>=0&&slot<51&&m.page*51+slot<m.mats.size())confirm(p,m.a,m.mats.get(m.page*51+slot));});}
 @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu||e.getView().getTopInventory().getHolder() instanceof ChatColors40.Holder)e.setCancelled(true);}
 static String safe(Player p,Area a,Block b,Material mat){if(!a.w.isChunkLoaded(b.getX()>>4,b.getZ()>>4))return "&cDer gesamte Bereich muss geladen sein.";if(b.getState() instanceof TileState||SmpWorldTools35.UNSAFE.contains(b.getType())||forbidden.contains(b.getType()))return "&cDer Bereich enthält geschützte Blöcke.";BlockPos pos=new BlockPos(b.getX(),b.getY(),b.getZ());return core.worldTools35.guardFill(p,pos,pos,mat,false);}
 static void start(Player p,Area a,Material mat){
  UUID id=p.getUniqueId();if(!allowed(p)||!a.equals(area(p))||(mat!=Material.AIR&&(!valid(mat)||stock(p).getOrDefault(mat,0)<1))||!busy.add(id))return;
  if(a.y<a.w.getMinHeight()||a.y+a.dy>501||a.y+a.dy>a.w.getMaxHeight()||a.volume()<3||a.volume()>10000){busy.remove(id);return;}
  clearVisual(id);
  new BukkitRunnable(){int index=0,placed=0;boolean apply=false;void stop(String msg){busy.remove(id);clear(id);cancel();SmpCore.msg(p,msg+(placed>0&&placed<a.volume()?" &7("+placed+" bereits ersetzt)":""));}
   public void run(){try{if(!p.isOnline()||!allowed(p)||!p.getWorld().equals(a.w)){stop("&cAuswahl abgebrochen.");return;}
    long until=System.nanoTime()+2_000_000L;int count=0;
    while(index<a.volume()&&count++<128&&System.nanoTime()<until){
     int x=a.x+index%a.dx,z=a.z+index/a.dx/a.dy;if(!a.w.isChunkLoaded(x>>4,z>>4)){stop("&cDer gesamte Bereich muss geladen sein.");return;}
     Block b=a.at(index);String err=safe(p,a,b,mat);if(err!=null){stop(err);return;}
     if(!a.w.getNearbyEntities(BoundingBox.of(b)).isEmpty()){stop("&cIm Bereich befindet sich ein Spieler oder eine Entity.");return;}
     if(apply){b.setType(mat,false);placed++;}index++;
    }
    if(index>=a.volume()){if(!apply){apply=true;index=0;}else stop(mat==Material.AIR?"&aDeine Auswahl wurde erfolgreich geleert!":"&aDeine Auswahl wurde erfolgreich ersetzt!");}
   }catch(Exception ex){stop("&cDie Auswahl konnte nicht vollständig ersetzt werden.");}}
  }.runTaskTimer(core,1,1);
 }
 @EventHandler public void quit(PlayerQuitEvent e){clear(e.getPlayer().getUniqueId());}
 @EventHandler public void world(PlayerChangedWorldEvent e){clear(e.getPlayer().getUniqueId());}
}
