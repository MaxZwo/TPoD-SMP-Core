package de.maxzwo.tpodsmp;
import java.util.*;
import java.util.logging.Level;
import java.util.concurrent.*;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.nio.file.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.block.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.world.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scoreboard.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.*;
import net.kyori.adventure.text.format.NamedTextColor;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.*;
import io.papermc.paper.registry.data.dialog.body.*;
import io.papermc.paper.registry.data.dialog.action.*;
import io.papermc.paper.registry.data.dialog.type.*;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;

final class SmpPvp28 implements Listener {
 static final String KIT_ID="7b99e13a-1b69-4fdf-a77f-f679cab730f0";
 static final String MARK="pvp28-npcs";
 static final ZoneId ZONE=ZoneId.of("Europe/Berlin");
 static final NamespacedKey KIT=new NamespacedKey("tpodsmp","pvp_kit28");
 final SmpCore core;final Path file;final YamlConfiguration data;
 final Map<UUID,Integer> session=new HashMap<>(),streak=new HashMap<>();
 final Map<UUID,String> lastKill=new HashMap<>();
 final Map<UUID,Map<UUID,Long>> combat=new HashMap<>();
 final Map<UUID,Anchor> anchors=new HashMap<>();
 final Set<UUID> correcting=new HashSet<>();
 final Map<UUID,Long> pushTimes=new HashMap<>();
 final Set<UUID> checks=new HashSet<>();
 final Map<UUID,Long> notices=new HashMap<>();
 final Map<UUID,DialogSession> dialogs=new HashMap<>();
 static final class DialogSession {
  final long expires=System.currentTimeMillis()+600_000;
  final Kit kit;final boolean preview;
  final Map<String,ClickEvent<?>> callbacks=new HashMap<>();
  DialogSession(Kit kit,boolean preview){this.kit=kit;this.preview=preview;}
 }
 record Gear(ItemStack[] armor,ItemStack offhand,List<ItemStack> items){
  List<ItemStack> all(){List<ItemStack> out=new ArrayList<>(Arrays.asList(armor));if(offhand!=null)out.add(offhand);out.addAll(items);return out;}
 }
 final Map<UUID,Board> boards=new HashMap<>();
 final List<TextDisplay> holograms=new ArrayList<>(Arrays.asList(null,null));
 final Set<Integer> loadingHologramChunks=new HashSet<>();
 final Set<UUID> glow=new HashSet<>();
 int holoPage=0;long nextPage=System.currentTimeMillis()+12000,nextLeaderboardRefresh=0;
 Component[][] leaderboardCache;
 int displayedPage=-1;RegionQuery regionQuery;
 final ExecutorService statsWriter=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"TPoD-PvP-Stats");t.setDaemon(true);return t;});
 Future<?> pendingWrite;boolean dirty;volatile boolean statsOK=true;boolean warnedRegions=false;

 record Anchor(Set<String> ids,Location location){}
 record Board(Scoreboard previous,Scoreboard own,Objective objective){}
 record Kit(String id,String name,Material icon,String symbol,String description){}
 static final List<Kit> KITS=List.of(
  new Kit("sword","Schwert",Material.DIAMOND_SWORD,"⚔","Ausgewogener Nahkampf mit Diamantschwert, drei Schutzstufen und Heilung."),
  new Kit("axe","Axt",Material.DIAMOND_AXE,"✦","Axt, Schild und Schwert als schnelle Alternative."),
  new Kit("bow","Bogen",Material.BOW,"➶","Fernkampf mit starkem Bogen, Diamantrüstung und Nahkampfreserve."),
  new Kit("spear","Speer",Material.DIAMOND_SPEAR,"➤","Speer mit Ausfallschritt III, Schwert, Schild, Windladungen und Enderperlen."),
  new Kit("mace","Mace",Material.MACE,"✦","Zwei Streitkolben für Dichte und Durchbruch, dazu Windladungen und Enderperlen."),
  new Kit("trident","Dreizack",Material.TRIDENT,"✧","Sog-Dreizack, Windstoß-II-Streitkolben und Schwert."),
  new Kit("elytra","Elytra",Material.ELYTRA,"»","Luftkampf mit Elytra, Raketen, Brustplatte, Speer und Streitkolben."),
  new Kit("nethpot","Netherite Pot",Material.NETHERITE_SWORD,"✚","Netherit-Ausrüstung, Heilung, Stärke, Schnelligkeit und Totem."),
  new Kit("smp","SMP",Material.GOLDEN_APPLE,"◆","Survival-inspirierter Allrounder mit Armbrust, Schild und Totem.")
 );
 SmpPvp28(SmpCore core)throws Exception{
  this.core=core;file=core.dir().resolve("pvp-stats.yml");data=new YamlConfiguration();if(Files.exists(file))data.load(file.toFile());
  var users=data.getConfigurationSection("players");if(users!=null)for(String key:users.getKeys(false))if(data.contains("players."+key+".cooldowns")){data.set("players."+key+".cooldowns",null);dirty=true;}
  installNpcs();Bukkit.getPluginManager().registerEvents(this,core);
  Bukkit.getScheduler().runTaskTimer(core,this::tick,20,20);
  Bukkit.getScheduler().runTaskTimer(core,this::guardCombat,2,2);
  Bukkit.getScheduler().runTaskTimer(core,()->flushStats(false),100,100);
  Bukkit.getScheduler().runTaskTimer(core,this::updateHolograms,40,40);
  if(world()!=null)configure(world());
 }
 World world(){String n=core.getConfig().getString("worlds.pvp","pvp");for(World w:Bukkit.getWorlds())if(w.getName().equalsIgnoreCase(n))return w;return null;}
 boolean pvp(World w){return w!=null&&w.getName().equalsIgnoreCase(core.getConfig().getString("worlds.pvp","pvp"));}
 static boolean tagged(ItemStack item){return item!=null&&item.hasItemMeta()&&item.getItemMeta().getPersistentDataContainer().has(KIT,PersistentDataType.STRING);}
 static ItemStack tag(ItemStack i,String kit){var m=i.getItemMeta();m.getPersistentDataContainer().set(KIT,PersistentDataType.STRING,kit);i.setItemMeta(m);return i;}
 static ItemStack item(Material m,int count,String kit){return tag(new ItemStack(m,count),kit);}
 static ItemStack ench(Material m,String kit,Enchantment en,int level){ItemStack i=new ItemStack(m);i.addEnchantment(en,level);return tag(i,kit);}
 void configure(World w){w.setPVP(true);w.setGameRule(GameRules.SPAWN_MOBS,false);allowDrops(w);}
 void allowDrops(World w){
  if(!Bukkit.getPluginManager().isPluginEnabled("WorldGuard"))return;
  try{var manager=WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(w));if(manager==null)return;boolean changed=false;
   for(var region:manager.getRegions().values()){for(var flag:List.of(Flags.EXIT_DENY_MESSAGE,Flags.ENTRY_DENY_MESSAGE)){if(!"".equals(region.getFlag(flag))){region.setFlag(flag,"");changed=true;}}}
   for(var region:manager.getRegions().values())for(var flag:List.of(Flags.ITEM_DROP,Flags.ITEM_PICKUP))if(region.getFlag(flag)==com.sk89q.worldguard.protection.flags.StateFlag.State.DENY){region.setFlag(flag,com.sk89q.worldguard.protection.flags.StateFlag.State.ALLOW);changed=true;}
   for(var region:manager.getRegions().values())if(region.getFlag(Flags.PVP)==com.sk89q.worldguard.protection.flags.StateFlag.State.ALLOW&&region.getFlag(Flags.ENDERPEARL)!=com.sk89q.worldguard.protection.flags.StateFlag.State.ALLOW){region.setFlag(Flags.ENDERPEARL,com.sk89q.worldguard.protection.flags.StateFlag.State.ALLOW);changed=true;}
   if(changed){Path original=Bukkit.getPluginManager().getPlugin("WorldGuard").getDataFolder().toPath().resolve("worlds").resolve(w.getName()).resolve("regions.yml");Path backup=core.dir().resolve("pvp-regions-before-1.0.33.yml");if(Files.isRegularFile(original)&&!Files.exists(backup))Files.copy(original,backup);manager.saveChanges();core.getLogger().info("PvP: Item-Drop, Item-Pickup und Enderperlen in Kampfregionen aktualisiert.");}
  }catch(Exception|LinkageError e){core.getLogger().warning("PvP Drop-Flags nicht gespeichert: "+e);}
 }
 boolean modifying(Player p){return core.ranks.admin(p)&&core.ranks.modify.contains(p.getUniqueId());}
 @EventHandler public void load(WorldLoadEvent e){if(pvp(e.getWorld()))configure(e.getWorld());}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void mob(CreatureSpawnEvent e){if(pvp(e.getLocation().getWorld())&&!(e.getEntity() instanceof Mannequin))e.setCancelled(true);}
 Location lobby(){World w=world();if(w==null)return null;return new Location(w,core.getConfig().getDouble("pvp.spawn.x",-56.5),core.getConfig().getDouble("pvp.spawn.y",111),core.getConfig().getDouble("pvp.spawn.z",44.5),(float)core.getConfig().getDouble("pvp.spawn.yaw",0),0);}
 Location npc(){var n=NpcMannequins654.node(KIT_ID);return n==null?null:NpcMannequins654.location(n);}
 boolean near(Player p){Location n=npc();return n!=null&&pvp(p.getWorld())&&p.getWorld().equals(n.getWorld())&&p.getLocation().distanceSquared(n)<=36;}
 boolean fighting(UUID id){var m=combat.get(id);if(m==null)return false;long now=System.currentTimeMillis();m.values().removeIf(t->t<=now);if(m.isEmpty()){combat.remove(id);anchors.remove(id);return false;}return true;}
 boolean blocked(Player p){if(modifying(p)||!fighting(p.getUniqueId()))return false;long now=System.currentTimeMillis();if(now-notices.getOrDefault(p.getUniqueId(),0L)>1500){SmpCore.msg(p,"&cDu kannst das während eines Kampfes nicht tun!");notices.put(p.getUniqueId(),now);}return true;}
 void installNpcs()throws Exception{
  if(NpcMannequins654.config==null)throw new IllegalStateException("NPC-Konfiguration nicht geladen");
  var c=NpcMannequins654.copy();boolean changed=false;
  if(!c.getBoolean(MARK+".lobby")){
   var coming=SmpNpc27.target(c,SmpNpc27.PVP_ID,"PvP");
   if(coming!=null){coming.set("actions.RIGHT_CLICK.1.action","player_command");coming.set("actions.RIGHT_CLICK.1.value","pvp");c.set(MARK+".lobby",true);changed=true;}
  }
  if(!c.getBoolean(MARK+".kits")){
   if(!c.contains("npcs."+KIT_ID)&&NpcMannequins654.find("Kits")==null){
    try(var reader=new java.io.InputStreamReader(Objects.requireNonNull(core.getResource("kits-npc28.yml")),java.nio.charset.StandardCharsets.UTF_8)){
     var src=YamlConfiguration.loadConfiguration(reader).getConfigurationSection("npc");
     var dest=c.createSection("npcs."+KIT_ID);for(var e:src.getValues(true).entrySet())if(!src.isConfigurationSection(e.getKey()))dest.set(e.getKey(),e.getValue());
     dest.set("location.world",core.getConfig().getString("worlds.pvp","pvp"));c.set(MARK+".kits",true);changed=true;
    }
   }else if(c.contains("npcs."+KIT_ID)){c.set(MARK+".kits",true);changed=true;}
  }
  if(changed){Path backup=NpcMannequins654.path.resolveSibling("mannequins.yml.before-1.0.28.bak");if(!Files.exists(backup))Files.copy(NpcMannequins654.path,backup);NpcMannequins654.save(c);}
 }
 boolean join(Player p){
  if(pvp(p.getWorld())&&blocked(p))return true;
  Location at=lobby();if(at==null){SmpCore.msg(p,"&cDie PvP-Arena ist noch nicht verfügbar.");return true;}
  if(!core.launch.allowed(p,at.getWorld())){core.launch.deny(p);return true;}
  if(!at.getBlock().getRelative(0,-1,0).getType().isSolid()||!at.getBlock().isPassable()||!at.getBlock().getRelative(0,1,0).isPassable()){SmpCore.msg(p,"&cDer PvP-Spawn ist noch nicht sicher erreichbar.");return true;}
  Presentation105.teleport(core,p,at,"&4►","&7&oZu PvP teleportiert...",1f);return true;
 }
 String path(UUID id){return "players."+id;}
 String month(){return LocalDate.now(ZONE).withDayOfMonth(1).toString();}
 String week(){return LocalDate.now(ZONE).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString();}
 long total(UUID id,String key){return data.getLong(path(id)+"."+key);}
 void inc(UUID id,String stat){String root=path(id);for(String key:List.of(stat,"months."+month()+"."+stat,"weeks."+week()+"."+stat))data.set(root+"."+key,data.getLong(root+"."+key)+1);}
 void save(){dirty=true;}
 void awaitWrite(){if(pendingWrite!=null)try{pendingWrite.get();}catch(InterruptedException e){Thread.currentThread().interrupt();statsOK=false;}catch(ExecutionException e){statsOK=false;}}
 void flushStats(boolean wait){
  if(wait)awaitWrite();else if(pendingWrite!=null&&!pendingWrite.isDone())return;
  if(!dirty&&statsOK)return;
  byte[] snapshot=data.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8);dirty=false;
  pendingWrite=statsWriter.submit(()->{try{SmpLaunch28.atomic(file,snapshot);statsOK=true;}catch(Exception ex){statsOK=false;core.getLogger().log(Level.SEVERE,"PvP-Daten konnten nicht gesichert werden; erneuter Versuch folgt.",ex);}});
  if(wait)awaitWrite();
 }
 void identity(Player p){data.set(path(p.getUniqueId())+".name",p.getName());}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void died(PlayerDeathEvent e){
  Player p=e.getEntity();if(!pvp(p.getWorld()))return;
  e.setKeepInventory(false);e.getDrops().clear();e.setKeepLevel(false);e.setDroppedExp(0);e.setNewExp(0);e.setNewLevel(0);e.setNewTotalExp(0);e.deathMessage(null);
  UUID id=p.getUniqueId();Player killer=p.getKiller();boolean validKill=killer!=null&&!killer.equals(p)&&pvp(killer.getWorld())&&(arena(p.getLocation(),p)||combat.getOrDefault(id,Map.of()).getOrDefault(killer.getUniqueId(),0L)>System.currentTimeMillis());
  identity(p);inc(id,"deaths");streak.remove(id);dialogs.remove(id);clearCombat(id);removeGlow(p);
  if(validKill){
   UUID k=killer.getUniqueId();identity(killer);inc(k,"kills");session.merge(k,1,Integer::sum);
   int n=streak.merge(k,1,Integer::sum);lastKill.put(k,p.getName());data.set(path(k)+".best",Math.max(total(k,"best"),n));
  }
  save();
 }
 @EventHandler(priority=EventPriority.HIGHEST) public void respawn(PlayerRespawnEvent e){if(pvp(e.getPlayer().getWorld())&&lobby()!=null&&(!core.launch.locked||core.launch.bypass(e.getPlayer())))e.setRespawnLocation(lobby());}
 void clearCombat(UUID id){combat.remove(id);for(var m:combat.values())m.remove(id);anchors.remove(id);}
 ApplicableRegionSet applicable(Location at){
  if(at==null||!pvp(at.getWorld())||!Bukkit.getPluginManager().isPluginEnabled("WorldGuard"))throw new IllegalStateException("WorldGuard/PvP-Region fehlt");
  var manager=WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(at.getWorld()));
  if(manager==null)throw new IllegalStateException("WorldGuard-Regionen nicht geladen");return manager.getApplicableRegions(com.sk89q.worldedit.math.BlockVector3.at(at.getBlockX(),at.getBlockY(),at.getBlockZ()));
 }
 static boolean explicitArena(Iterable<ProtectedRegion> set){
  for(ProtectedRegion r:set)if(!r.getId().equals("__global__")){
   for(ProtectedRegion x=r;x!=null;x=x.getParent()){var flag=x.getFlag(Flags.PVP);if(flag!=null){if(flag==StateFlag.State.ALLOW)return true;break;}}
  }return false;
 }
 static boolean allows(ApplicableRegionSet set,RegionAssociable player){
  return !set.isVirtual()&&explicitArena(set)&&set.queryState(player,Flags.PVP)==StateFlag.State.ALLOW;
 }
 boolean arena(Location at,Player p){
  try{return allows(applicable(at),p==null?null:com.sk89q.worldguard.bukkit.WorldGuardPlugin.inst().wrapPlayer(p));}
  catch(Exception|LinkageError ex){if(!warnedRegions){warnedRegions=true;core.getLogger().warning("PvP-Regionsschutz: "+ex.getMessage());}return false;}
 }
 Set<String> regions(Location at){
  Set<String> ids=new TreeSet<>();for(var region:applicable(at))if(!region.getId().equals("__global__"))ids.add(region.getId());return ids;
 }
 void anchor(Player p){try{anchors.putIfAbsent(p.getUniqueId(),new Anchor(regions(p.getLocation()),p.getLocation().clone()));}catch(Exception|LinkageError ex){if(!warnedRegions){warnedRegions=true;core.getLogger().warning("PvP WorldGuard: "+ex);}}}
 static Player attacker(Entity e){if(e instanceof Player p)return p;if(e instanceof Projectile s&&s.getShooter() instanceof Player p)return p;if(e instanceof TNTPrimed t&&t.getSource() instanceof Player p)return p;return null;}
 static Player attacker(EntityDamageByEntityEvent e){Player p=attacker(e.getDamager());return p!=null?p:e.getDamageSource().getCausingEntity() instanceof Player a?a:null;}
 boolean legalHit(Player a,Player b){return a!=null&&a.isOnline()&&pvp(a.getWorld())&&a.getWorld().equals(b.getWorld())&&!modifying(a)&&!modifying(b)&&arena(a.getLocation(),a)&&arena(b.getLocation(),b);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void protect(EntityDamageByEntityEvent e){
  if(!(e.getEntity() instanceof Player p)||!pvp(p.getWorld()))return;Player a=attacker(e);
  if(a!=null&&!a.equals(p)&&!legalHit(a,p))e.setCancelled(true);
 }
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void knockback(io.papermc.paper.event.entity.EntityPushedByEntityAttackEvent e){
  if(e.getEntity() instanceof Player p&&pvp(p.getWorld())){Player a=attacker(e.getPushedBy());if(a!=null&&!a.equals(p)&&!legalHit(a,p))e.setCancelled(true);}
 }
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void splash(PotionSplashEvent e){
  if(!pvp(e.getEntity().getWorld())||!(e.getEntity().getShooter() instanceof Player a))return;
  for(var target:e.getAffectedEntities())if(target instanceof Player p&&!p.equals(a)&&!legalHit(a,p))e.setIntensity(p,0);
 }
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void hit(EntityDamageByEntityEvent e){
  if(!(e.getEntity() instanceof Player p)||!pvp(p.getWorld())||e.getDamage()<=0)return;Player a=attacker(e);if(a==null||a.equals(p)||!legalHit(a,p))return;
  long end=System.currentTimeMillis()+30000;combat.computeIfAbsent(p.getUniqueId(),k->new HashMap<>()).put(a.getUniqueId(),end);combat.computeIfAbsent(a.getUniqueId(),k->new HashMap<>()).put(p.getUniqueId(),end);anchor(a);anchor(p);
 }
 static boolean sameBlock(Location a,Location b){return a.getBlockX()==b.getBlockX()&&a.getBlockY()==b.getBlockY()&&a.getBlockZ()==b.getBlockZ();}
 static List<int[]> crossedBlocks(Location from,Location to){
  int[] cell={from.getBlockX(),from.getBlockY(),from.getBlockZ()},end={to.getBlockX(),to.getBlockY(),to.getBlockZ()};
  double[] start={from.getX(),from.getY(),from.getZ()},delta={to.getX()-from.getX(),to.getY()-from.getY(),to.getZ()-from.getZ()};
  int[] step=new int[3];double[] next=new double[3],increment=new double[3];List<int[]> out=new ArrayList<>();
  for(int axis=0;axis<3;axis++){step[axis]=Double.compare(delta[axis],0);if(step[axis]==0){next[axis]=increment[axis]=Double.POSITIVE_INFINITY;}else{next[axis]=((step[axis]>0?cell[axis]+1:cell[axis])-start[axis])/delta[axis];increment[axis]=Math.abs(1/delta[axis]);}}
  while(!Arrays.equals(cell,end)){
   double time=Double.POSITIVE_INFINITY;for(int axis=0;axis<3;axis++)if(cell[axis]!=end[axis])time=Math.min(time,next[axis]);
   if(!Double.isFinite(time)||out.size()>=256)throw new IllegalStateException("Ungültige PvP-Bewegung");
   for(int axis=0;axis<3;axis++)if(cell[axis]!=end[axis]&&next[axis]==time){cell[axis]+=step[axis];next[axis]+=increment[axis];}
   out.add(cell.clone());
  }return out;
 }
 boolean fits(Player p,Location at,Set<String> ids){return regions(at).equals(ids)&&arena(at,p);}
 boolean boundary(Player p,Location from,Location to){
  if(to==null||correcting.contains(p.getUniqueId())||modifying(p)||!pvp(from.getWorld())||!fighting(p.getUniqueId()))return false;if(!from.getWorld().equals(to.getWorld()))return true;
  if(sameBlock(from,to))return false;
  try{
   Anchor a=anchors.get(p.getUniqueId());Set<String> ids=a==null?regions(from):a.ids();
   if(ids.isEmpty()||!fits(p,to,ids))return true;
   // Exact voxel traversal for movements/pearls. Even a narrow intervening region cannot be skipped.
   double distance=from.distance(to);if(distance>64)return true;
   for(int[] block:crossedBlocks(from,to)){
    Location at=new Location(from.getWorld(),block[0]+.5,block[1]+.5,block[2]+.5);
    if(!sameBlock(at,to)&&!fits(p,at,ids))return true;
   }return false;
  }catch(Exception|LinkageError ex){return true;}
 }
 // The primary guard runs before WG, the final guard catches changes made by later listeners.
 Location rollback(Player p,Location from){Anchor a=anchors.get(p.getUniqueId());Location back=(a==null?from:a.location()).clone();back.setYaw(from.getYaw());back.setPitch(from.getPitch());return back;}
 void pushBack(Player p,Location back,Location attempted){
  if(attempted==null||!back.getWorld().equals(attempted.getWorld()))return;
  long now=System.currentTimeMillis();UUID id=p.getUniqueId();if(now-pushTimes.getOrDefault(id,0L)<150)return;pushTimes.put(id,now);
  var v=back.toVector().subtract(attempted.toVector()).setY(0);if(v.lengthSquared()<1e-6)return;v.normalize().multiply(.65).setY(.20);
  Bukkit.getScheduler().runTask(core,()->{if(p.isOnline()&&p.getWorld().equals(back.getWorld())&&p.getLocation().distanceSquared(back)<16&&fighting(id))p.setVelocity(v);});
 }
 void lockMove(PlayerMoveEvent e){if(e instanceof PlayerTeleportEvent)return;Player p=e.getPlayer();Location to=e.getTo();if(boundary(p,e.getFrom(),to)){Location back=rollback(p,e.getFrom());e.setTo(back);pushBack(p,back,to);blocked(p);}}
 @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true) public void earlyMove(PlayerMoveEvent e){lockMove(e);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void move(PlayerMoveEvent e){lockMove(e);}
 @EventHandler(priority=EventPriority.MONITOR) public void afterMove(PlayerMoveEvent e){
  Player p=e.getPlayer();UUID id=p.getUniqueId();if(!fighting(id)||correcting.contains(id)||!pvp(e.getFrom().getWorld()))return;
  if(!checks.add(id))return;Bukkit.getScheduler().runTask(core,()->{checks.remove(id);guard(p);});
 }
 boolean allowedPosition(Player p,Anchor a,Location at){
  if(!at.getWorld().equals(a.location().getWorld()))return false;
  try{return fits(p,at,a.ids());}catch(Exception|LinkageError ex){return false;}
 }
 void guard(Player p){
  UUID id=p.getUniqueId();if(!p.isOnline()||p.isDead()||!fighting(id)||modifying(p)||correcting.contains(id))return;
  Anchor a=anchors.get(id);if(a==null){if(pvp(p.getWorld()))anchor(p);return;}
  Location now=p.getLocation();
  if(allowedPosition(p,a,now)&&!boundary(p,a.location(),now)){anchors.put(id,new Anchor(a.ids(),now.clone()));return;}
  Location back=rollback(p,now);correcting.add(id);
  try{p.teleport(back,PlayerTeleportEvent.TeleportCause.PLUGIN);pushBack(p,back,now);blocked(p);}finally{correcting.remove(id);}
 }
 void guardCombat(){for(UUID id:new ArrayList<>(combat.keySet())){Player p=Bukkit.getPlayer(id);if(p!=null)guard(p);else fighting(id);}}
 void lockTeleport(PlayerTeleportEvent e){
  Player p=e.getPlayer();UUID id=p.getUniqueId();if(correcting.contains(id)||modifying(p)||core.launch.force.contains(id)||!fighting(id)||!pvp(e.getFrom().getWorld()))return;
  if(boundary(p,e.getFrom(),e.getTo())||Set.of("PLUGIN","COMMAND","CHORUS_FRUIT","CONSUMABLE_EFFECT").contains(e.getCause().name())){e.setCancelled(true);blocked(p);}
 }
 @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true) public void earlyTeleport(PlayerTeleportEvent e){lockTeleport(e);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void teleport(PlayerTeleportEvent e){lockTeleport(e);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void consume(PlayerItemConsumeEvent e){if(pvp(e.getPlayer().getWorld())&&e.getItem().getType()==Material.CHORUS_FRUIT&&blocked(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void quit(PlayerQuitEvent e){Player p=e.getPlayer();if(pvp(p.getWorld())&&!modifying(p)&&fighting(p.getUniqueId())&&!p.isDead())p.setHealth(0);cleanup(p);restore(p);}
 void cleanup(Player p){UUID id=p.getUniqueId();session.remove(id);streak.remove(id);lastKill.remove(id);clearCombat(id);dialogs.remove(id);removeGlow(p);}
 void colorGlow(Player p,boolean enabled){if(Bukkit.getPluginManager().isPluginEnabled("TAB"))return;for(Player viewer:Bukkit.getOnlinePlayers()){Team team=viewer.getScoreboard().getEntryTeam(p.getName());if(team!=null&&team.getName().startsWith("smpnt_"))team.color(enabled?NamedTextColor.RED:NamedTextColor.WHITE);}}
 void removeGlow(Player p){if(glow.remove(p.getUniqueId())){p.setGlowing(false);colorGlow(p,false);}}
 @EventHandler(priority=EventPriority.MONITOR) public void changed(PlayerChangedWorldEvent e){Player p=e.getPlayer();if(correcting.contains(p.getUniqueId()))return;if(fighting(p.getUniqueId())&&pvp(e.getFrom())&&!core.launch.force.contains(p.getUniqueId())&&!modifying(p)){Bukkit.getScheduler().runTask(core,()->guard(p));return;}cleanup(p);if(!pvp(p.getWorld())){restore(p);purge(p);Bukkit.getScheduler().runTask(core,()->{if(p.isOnline())purge(p);});}else {updateBoard(p);scheduleReset(p);}p.updateCommands();}
 @EventHandler(priority=EventPriority.MONITOR) public void onJoin(PlayerJoinEvent e){Bukkit.getScheduler().runTask(core,()->{Player p=e.getPlayer();if(p.isOnline()){purge(p);if(pvp(p.getWorld())){updateBoard(p);scheduleReset(p);}}});}
 static String kd(long k,long d){return String.format(Locale.GERMANY,"%.2f",(double)k/Math.max(1,d));}
 static Component boardTitle(boolean pack){return Style.text(pack?"&f":"&e&lT&b&lP&e&lo&b&lD");}
 void updateBoard(Player p){
  Board b=boards.get(p.getUniqueId());
  if(b==null){Scoreboard own=Bukkit.getScoreboardManager().getNewScoreboard();Objective o=own.registerNewObjective("smp_pvp",Criteria.DUMMY,boardTitle(core.javaPack(p)));o.setDisplaySlot(DisplaySlot.SIDEBAR);b=new Board(p.getScoreboard(),own,o);boards.put(p.getUniqueId(),b);p.setScoreboard(own);}
  if(p.getScoreboard()!=b.own())return;
  UUID id=p.getUniqueId();boolean pack=core.javaPack(p);Component title=boardTitle(pack);if(!title.equals(b.objective().displayName()))b.objective().displayName(title);
  line(b,"world",6,(pack?"&f ":"&7🌐 ")+"&7Welt: &4PvP");line(b,"blank",5," ");
  line(b,"kills",4,(pack?"&f ":"&a⚔ ")+"&aKills: "+total(id,"kills"));
  line(b,"deaths",3,(pack?"&f ":"&4☠ ")+"&4Tode: "+total(id,"deaths"));
  line(b,"kd",2,(pack?"&f ":"&6÷ ")+"&6K/D: "+kd(total(id,"kills"),total(id,"deaths")));
 }
 static void line(Board b,String key,int score,String value){
  String entry="§"+Integer.toHexString(score)+"§r";Team t=b.own().getTeam("smp_pvp_"+key);if(t==null){t=b.own().registerNewTeam("smp_pvp_"+key);t.addEntry(entry);}
  Component prefix=Style.text(value);if(!prefix.equals(t.prefix()))t.prefix(prefix);var s=b.objective().getScore(entry);if(!s.isScoreSet()){s.setScore(score);s.numberFormat(io.papermc.paper.scoreboard.numbers.NumberFormat.blank());}
 }
 void restore(Player p){Board b=boards.remove(p.getUniqueId());if(b!=null){if(p.getScoreboard()==b.own())p.setScoreboard(b.previous());if(core.nameTags!=null)core.nameTags.boards.remove(b.own());}}
 void tick(){
  for(Player p:Bukkit.getOnlinePlayers()){
   if(!pvp(p.getWorld()))continue;if(p.isDead())continue;UUID id=p.getUniqueId();updateBoard(p);DialogSession m=dialogs.get(id);
   if(m!=null){
    if(m.expires<System.currentTimeMillis()||!pvp(p.getWorld())){if(dialogs.remove(id,m))p.closeDialog();}
   }
   boolean active=fighting(id);boolean red=streak.getOrDefault(id,0)>=25&&!core.ranks.modify.contains(id);if(red){if(glow.add(id)){p.setGlowing(true);colorGlow(p,true);}}else removeGlow(p);
   if(!modifying(p))p.sendActionBar(Style.text("&7Kills: &b"+session.getOrDefault(id,0)+" &8| &7Streak: &b"+streak.getOrDefault(id,0)+" &8| &7Rekord: &b"+total(id,"best")+" &8| &7Letzter Kill: &b"+lastKill.getOrDefault(id,"/")+" &8| &7Im Kampf: "+(active?"&aJa":"&cNein")));
  }
 }
 void updateHolograms(){
  World w=world();if(w==null){removeHolograms();return;}
  long now=System.currentTimeMillis();if(now>=nextPage){holoPage=(holoPage+1)%3;nextPage=now+12000;}
  if(leaderboardCache==null||now>=nextLeaderboardRefresh){leaderboardCache=new Component[3][2];for(int page=0;page<3;page++){leaderboardCache[page][0]=leaderboard("kills",page);leaderboardCache[page][1]=leaderboard("deaths",page);}nextLeaderboardRefresh=now+60000;displayedPage=-1;}
  // Each display is independent: a missing chunk cannot prevent the other board from appearing.
  for(int i=0;i<2;i++){
   double z=i==0?48.56:43.56;Location at=new Location(w,-64.7,112.25,z);
   TextDisplay display=holograms.get(i);if(display==null||!display.isValid()){
    int cx=at.getBlockX()>>4,cz=at.getBlockZ()>>4;
    if(!w.isChunkLoaded(cx,cz)){
     final int index=i;
     if(w.getPlayers().stream().anyMatch(player->player.getLocation().distanceSquared(at)<4096)&&loadingHologramChunks.add(i)){
      w.getChunkAtAsync(cx,cz,false).whenComplete((chunk,error)->Bukkit.getScheduler().runTask(core,()->{loadingHologramChunks.remove(index);if(error==null&&chunk!=null)updateHolograms();}));
     }continue;
    }
    display=w.spawn(at,TextDisplay.class,e->{e.setPersistent(false);e.setInvulnerable(true);e.setBillboard(Display.Billboard.VERTICAL);e.setShadowed(true);e.setDefaultBackground(false);e.setBackgroundColor(Color.fromARGB(0));e.setLineWidth(1024);e.setViewRange(2);});
    holograms.set(i,display);
   }
   Component content=leaderboardCache[holoPage][i];if(!content.equals(display.text()))display.text(content);
  }
  displayedPage=holoPage;
 }
 Component leaderboard(String stat,int page){
  String period=switch(page){case 1->"months."+month()+".";case 2->"weeks."+week()+".";default->"";};
  String title="&b&lMeiste "+(stat.equals("kills")?"Kills":"Tode")+" ("+List.of("Insgesamt","Monatlich","Wöchentlich").get(page)+")";
  var users=data.getConfigurationSection("players");List<UUID> ids=new ArrayList<>();if(users!=null)for(String key:users.getKeys(false))try{UUID id=UUID.fromString(key);if((!core.getConfig().getBoolean("pvp.leaderboard.exclude-team",false)||core.ranks.rank(id)<Ranks.BUILDER)&&total(id,period+stat)>0)ids.add(id);}catch(IllegalArgumentException ignored){}
  ids.sort(Comparator.<UUID>comparingLong(id->total(id,period+stat)).reversed().thenComparing(UUID::toString));
  Component out=Style.text(title);
  for(int i=0;i<10;i++){
   out=out.append(Component.newline()).append(Style.text("&a"+(i+1)+" &6- "));
   if(i>=ids.size()){out=out.append(Style.text("&7— &6- &a—"));continue;}
   UUID id=ids.get(i);int rank=core.ranks.rank(id);
   Component badge=core.ranks.sharedGlyphs()
    ?Component.text(new String(Character.toChars(Ranks.glyph(rank))),NamedTextColor.WHITE)
      .decoration(net.kyori.adventure.text.format.TextDecoration.BOLD,false)
      .shadowColor(net.kyori.adventure.text.format.ShadowColor.none())
    :Style.text(core.ranks.label(rank));
   out=out.append(badge).append(Style.text(" &f"+data.getString(path(id)+".name","Unbekannt")+" &6- &a"+total(id,period+stat)));
  }
  return out;
 }
 void removeHolograms(){for(int i=0;i<holograms.size();i++){TextDisplay e=holograms.get(i);if(e!=null)e.remove();holograms.set(i,null);}displayedPage=-1;}
 @EventHandler public void unload(WorldUnloadEvent e){if(pvp(e.getWorld()))removeHolograms();}
 static Component regular(String text){return Component.empty().append(Style.text(text)).decoration(net.kyori.adventure.text.format.TextDecoration.BOLD,false).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC,false);}
 DialogSession sessionFor(Player p){return sessionFor(p,null,false);}
 DialogSession sessionFor(Player p,Kit kit,boolean preview){var session=new DialogSession(kit,preview);dialogs.put(p.getUniqueId(),session);return session;}
 ClickEvent<?> callback(Player p,DialogSession session,String key,java.util.function.Consumer<Player> action,boolean exit){
  UUID id=p.getUniqueId();
  return session.callbacks.computeIfAbsent(key,unused->ClickEvent.callback(a->{if(a instanceof Player who&&id.equals(who.getUniqueId()))Bukkit.getScheduler().runTask(core,()->{
   if(!who.isOnline()||session!=dialogs.get(id))return;
   if(exit){dialogs.remove(id,session);who.closeDialog();return;}
   if(session.expires>=System.currentTimeMillis()&&pvp(who.getWorld()))action.accept(who);
  });},ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).lifetime(Duration.ofMinutes(10)).build()));
 }
 ActionButton action(Player p,DialogSession session,String key,String label,Component tip,int width,java.util.function.Consumer<Player> action){
  return ActionButton.create(regular(label),tip,width,DialogAction.staticAction(callback(p,session,key,action,false)));
 }
 ActionButton exit(Player p,DialogSession session){
  return ActionButton.create(regular("&cSchließen"),null,150,DialogAction.staticAction(callback(p,session,"close",who->{},true)));
 }
 Dialog overview(Player p,DialogSession session){
  List<ActionButton> buttons=new ArrayList<>();
  for(Kit k:KITS){
   Component label=core.bedrock(p.getUniqueId())?regular("&f"+k.name()):SmpPolish33.itemIcon(k.icon()).append(regular(" &f"+k.name()));
   buttons.add(ActionButton.create(label,regular("&7"+k.description()),112,DialogAction.staticAction(callback(p,session,"kit-"+k.id(),who->details(who,k),false))));
  }
  List<DialogBody> body=List.of(DialogBody.plainMessage(regular("&7Wähle deine Kampfausrüstung."),330));
  return Dialog.create(f->f.empty().base(DialogBase.create(Style.text("&6&lPvP-Kits"),null,true,false,DialogBase.DialogAfterAction.CLOSE,body,List.of())).type(DialogType.multiAction(buttons,exit(p,session),3)));
 }
 Dialog detailDialog(Player p,Kit k,DialogSession session){
  List<DialogBody> body=new ArrayList<>();List<ActionButton> buttons=new ArrayList<>();
  body.add(DialogBody.plainMessage(regular("&7"+k.description()+"\n\n&6Ausrüstung"),285));
  Map<ItemStack,Integer> counts=new LinkedHashMap<>();
  for(ItemStack item:gear(k).all()) counts.merge(item.asOne(),item.getAmount(),Integer::sum);
  for(var entry:counts.entrySet()){
   ItemStack item=entry.getKey().clone();
   item.setAmount(Math.min(entry.getValue(),item.getMaxStackSize()));
   Component name=Component.translatable(item.translationKey()).color(NamedTextColor.WHITE);
   if(item.getItemMeta() instanceof PotionMeta potion){
    var type=potion.getBasePotionType();
    if(type==org.bukkit.potion.PotionType.STRONG_HEALING)name=regular("&fWurftrank der Heilung II");
    if(type==org.bukkit.potion.PotionType.STRONG_SWIFTNESS)name=regular("&fWurftrank der Schnelligkeit II");
    if(type==org.bukkit.potion.PotionType.STRONG_STRENGTH)name=regular("&fWurftrank der Stärke II");
   }
   Component text=Component.empty().append(name.decoration(net.kyori.adventure.text.format.TextDecoration.BOLD,false)).append(regular("&7 "+entry.getValue()+"x"));
   body.add(DialogBody.item(item,DialogBody.plainMessage(text,265),true,true,22,22));
  }
  buttons.add(action(p,session,"grant","&aKit erhalten",regular("&7Ersetzt deine bisherige Kit-Ausrüstung."),150,who->{if(grant(who,k)){dialogs.remove(who.getUniqueId());who.closeDialog();}else details(who,k);}));
  buttons.add(action(p,session,"back","&7Zurück",null,150,this::menu));
  return Dialog.create(f->f.empty().base(DialogBase.create(Style.text("&6&l"+k.name()),null,true,false,DialogBase.DialogAfterAction.CLOSE,body,List.of())).type(DialogType.multiAction(buttons,exit(p,session),2)));
 }
 void render(Player p,DialogSession session){
  if(dialogs.get(p.getUniqueId())!=session)return;
  p.showDialog(session.kit==null?overview(p,session):detailDialog(p,session.kit,session));
 }
 void menu(Player p){if(!pvp(p.getWorld()))return;render(p,sessionFor(p));}
 void details(Player p,Kit k){if(!pvp(p.getWorld()))return;render(p,sessionFor(p,k,false));}
 // Other GUI actions, moving away, teleporting and Escape invalidate the live dialog session.
 @EventHandler(priority=EventPriority.LOWEST) public void dialogCommand(PlayerCommandPreprocessEvent e){dialogs.remove(e.getPlayer().getUniqueId());}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void dialogInventory(InventoryOpenEvent e){dialogs.remove(e.getPlayer().getUniqueId());}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void dialogMove(PlayerMoveEvent e){
  Player p=e.getPlayer();if(!dialogs.containsKey(p.getUniqueId()))return;
  if(e instanceof PlayerTeleportEvent||!e.getFrom().getWorld().equals(e.getTo().getWorld())||e.getFrom().distanceSquared(e.getTo())>.0625){
   if(dialogs.remove(p.getUniqueId())!=null)p.closeDialog();
  }
 }
 boolean protectedSpawn(Player p){if(!Bukkit.getPluginManager().isPluginEnabled("WorldGuard"))return false;try{var q=WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();return !q.testState(BukkitAdapter.adapt(p.getLocation()),com.sk89q.worldguard.bukkit.WorldGuardPlugin.inst().wrapPlayer(p),Flags.PVP);}catch(Exception|LinkageError e){return false;}}
 boolean separateInventory(){
  var plugin=Bukkit.getPluginManager().getPlugin("Multiverse-Inventories");if(plugin==null||!plugin.isEnabled())return false;
  var c=YamlConfiguration.loadConfiguration(new java.io.File(plugin.getDataFolder(),"config.yml"));if(c.getBoolean("share-handling.default-ungrouped-worlds",true)||c.getBoolean("share-handling.enable-bypass-permissions",true))return false;
  var groups=YamlConfiguration.loadConfiguration(new java.io.File(plugin.getDataFolder(),"groups.yml")).getConfigurationSection("groups");if(groups==null)return false;
  for(String g:groups.getKeys(false)){var ws=groups.getStringList(g+".worlds");if(ws.stream().anyMatch(x->x.equalsIgnoreCase(world().getName()))&&ws.stream().anyMatch(x->!x.equalsIgnoreCase(world().getName())))return false;}
  return true;
 }
 static ItemStack enchanted(Material m,String kit,Map<Enchantment,Integer> enchantments){ItemStack i=new ItemStack(m);enchantments.forEach(i::addEnchantment);return tag(i,kit);}
 static ItemStack potion(String kit,org.bukkit.potion.PotionType type){ItemStack i=new ItemStack(Material.SPLASH_POTION);PotionMeta m=(PotionMeta)i.getItemMeta();m.setBasePotionType(type);i.setItemMeta(m);return tag(i,kit);}
 Gear gear(Kit k){
  String id=k.id();boolean nether=Set.of("mace","nethpot").contains(id);String tier=nether?"NETHERITE":"DIAMOND";int protection=nether?4:id.equals("bow")?2:3;
  ItemStack[] armor=new ItemStack[4];int i=0;for(String part:List.of("BOOTS","LEGGINGS","CHESTPLATE","HELMET")){
   var enchantments=new HashMap<Enchantment,Integer>();enchantments.put(Enchantment.PROTECTION,protection);enchantments.put(Enchantment.UNBREAKING,3);if(part.equals("BOOTS"))enchantments.put(Enchantment.FEATHER_FALLING,3);
   armor[i++]=enchanted(Material.valueOf(tier+"_"+part),id,enchantments);
  }
  ItemStack chest=armor[2];if(id.equals("elytra"))armor[2]=ench(Material.ELYTRA,id,Enchantment.UNBREAKING,3);
  ItemStack weapon=switch(id){
   case "axe"->ench(Material.DIAMOND_AXE,id,Enchantment.SHARPNESS,4);
   case "bow"->enchanted(Material.BOW,id,Map.of(Enchantment.POWER,4,Enchantment.UNBREAKING,3));
   case "trident"->enchanted(Material.TRIDENT,id,Map.of(Enchantment.RIPTIDE,3,Enchantment.UNBREAKING,3));
   case "spear"->enchanted(Material.DIAMOND_SPEAR,id,Map.of(Enchantment.LUNGE,3,Enchantment.SHARPNESS,5,Enchantment.UNBREAKING,3));
   case "elytra"->enchanted(Material.DIAMOND_SPEAR,id,Map.of(Enchantment.LUNGE,2,Enchantment.SHARPNESS,3));
   case "mace"->enchanted(Material.MACE,id,Map.of(Enchantment.DENSITY,5,Enchantment.WIND_BURST,2,Enchantment.UNBREAKING,3));
   case "nethpot"->enchanted(Material.NETHERITE_SWORD,id,Map.of(Enchantment.SHARPNESS,5,Enchantment.UNBREAKING,3,Enchantment.FIRE_ASPECT,2));
   default->ench(Material.DIAMOND_SWORD,id,Enchantment.SHARPNESS,4);
  };
  List<ItemStack> items=new ArrayList<>(List.of(weapon,item(Material.COOKED_BEEF,24,id),item(Material.GOLDEN_APPLE,nether?8:4,id),item(Material.ENDER_PEARL,nether||id.equals("spear")?8:4,id)));
  ItemStack offhand=Set.of("axe","spear","smp").contains(id)?item(Material.SHIELD,1,id):null;
  if(id.equals("spear"))items.add(ench(Material.DIAMOND_SWORD,id,Enchantment.SHARPNESS,4));
  if(id.equals("mace"))items.add(enchanted(Material.MACE,id,Map.of(Enchantment.BREACH,4,Enchantment.UNBREAKING,3)));
  if(Set.of("axe","bow","trident","mace").contains(id))items.add(ench(Material.DIAMOND_SWORD,id,Enchantment.SHARPNESS,2));
  if(id.equals("bow"))items.add(item(Material.ARROW,48,id));
  if(id.equals("trident"))items.add(enchanted(Material.MACE,id,Map.of(Enchantment.WIND_BURST,2,Enchantment.DENSITY,2)));
  if(Set.of("spear","mace","elytra","trident").contains(id))items.add(item(Material.WIND_CHARGE,id.equals("mace")?64:id.equals("spear")?32:16,id));
  if(id.equals("elytra")){
   var rocket=new ItemStack(Material.FIREWORK_ROCKET,16);var meta=(FireworkMeta)rocket.getItemMeta();meta.setPower(1);rocket.setItemMeta(meta);
   items.addAll(List.of(chest,enchanted(Material.MACE,id,Map.of(Enchantment.DENSITY,3,Enchantment.WIND_BURST,1)),tag(rocket,id)));
  }
  if(id.equals("nethpot")){offhand=item(Material.TOTEM_OF_UNDYING,1,id);for(int n=0;n<16;n++)items.add(potion(id,org.bukkit.potion.PotionType.STRONG_HEALING));for(int n=0;n<2;n++){items.add(potion(id,org.bukkit.potion.PotionType.STRONG_SWIFTNESS));items.add(potion(id,org.bukkit.potion.PotionType.STRONG_STRENGTH));}}
  if(id.equals("smp"))items.addAll(List.of(enchanted(Material.CROSSBOW,id,Map.of(Enchantment.QUICK_CHARGE,2,Enchantment.UNBREAKING,3)),item(Material.ARROW,24,id),item(Material.TOTEM_OF_UNDYING,1,id)));
  return new Gear(armor,offhand,items);
 }
 static boolean empty(ItemStack i){return i==null||i.getType().isAir();}
 boolean grant(Player p,Kit k){
  if(!near(p)||blocked(p)){SmpCore.msg(p,"&cKits erhältst du beim Kits-NPC außerhalb eines Kampfes.");return false;}
  if(!separateInventory()){SmpCore.msg(p,"&cPvP-Inventare sind noch nicht getrennt eingerichtet.");return false;}
  if(!empty(p.getItemOnCursor())){SmpCore.msg(p,"&cLeere zuerst den Mauszeiger.");return false;}
  applyPendingReset(p);
  Gear g=gear(k);PlayerInventory inv=p.getInventory();
  // Preserve all untagged player items. Replace old kit items only; equip free armor slots.
  ItemStack[] storage=inv.getStorageContents(),armor=inv.getArmorContents();ItemStack off=inv.getItemInOffHand();
  for(int i=0;i<storage.length;i++)if(tagged(storage[i]))storage[i]=null;
  List<ItemStack> add=new ArrayList<>(g.items());
  for(int n=0;n<4;n++){if(empty(armor[n])||tagged(armor[n]))armor[n]=g.armor()[n];else add.add(g.armor()[n]);}
  if(empty(off)||tagged(off))off=g.offhand();else if(g.offhand()!=null)add.add(g.offhand());
  for(ItemStack item:add){int slot=-1;for(int n=0;n<storage.length;n++)if(empty(storage[n])){slot=n;break;}if(slot<0){SmpCore.msg(p,"&cDein Inventar hat nicht genügend Platz für dieses Kit.");return false;}storage[slot]=item;}
  inv.setStorageContents(storage);inv.setArmorContents(armor);inv.setItemInOffHand(off);
  SmpCore.msg(p,"&aDu hast das Kit &e"+k.name()+" &aerhalten!");return true;
 }
 long resetRequired(UUID id){return Math.max(data.getLong("kit-reset.all"),data.getLong(path(id)+".kit-reset.requested"));}
 long nextReset(){long next=Math.max(System.currentTimeMillis(),data.getLong("kit-reset.sequence")+1);data.set("kit-reset.sequence",next);return next;}
 static int clearKit(Player p){int cleared=0;for(int i=0;i<p.getInventory().getSize();i++)if(tagged(p.getInventory().getItem(i))){p.getInventory().setItem(i,null);cleared++;}if(tagged(p.getItemOnCursor())){p.setItemOnCursor(null);cleared++;}return cleared;}
 void applyPendingReset(Player p){
  if(!pvp(p.getWorld()))return;UUID id=p.getUniqueId();long wanted=resetRequired(id);if(wanted<=data.getLong(path(id)+".kit-reset.applied"))return;
  clearKit(p);if(dialogs.remove(id)!=null)p.closeDialog();data.set(path(id)+".kit-reset.applied",wanted);save();
 }
 void scheduleReset(Player p){Bukkit.getScheduler().runTaskLater(core,()->{if(p.isOnline()&&pvp(p.getWorld()))applyPendingReset(p);},2);}
 boolean resetCommand(org.bukkit.command.CommandSender sender,String[] args){
  if(!core.ranks.admin(sender))return SmpCore.no(sender);
  if(args.length!=2||!args[0].equalsIgnoreCase("reset")){SmpCore.msg(sender,"&cNutze: &7/adminkits reset <Spieler|alle>");return true;}
  boolean all=Set.of("alle","all","*").contains(args[1].toLowerCase(Locale.ROOT));OfflinePlayer target=all?null:core.known(args[1]);
  if(!all&&target==null){SmpCore.msg(sender,"&cUnbekannter Spieler.");return true;}
  long next=nextReset();if(all)data.set("kit-reset.all",next);else data.set(path(target.getUniqueId())+".kit-reset.requested",next);save();flushStats(true);
  if(!statsOK){SmpCore.msg(sender,"&cKit-Reset konnte nicht sicher gespeichert werden. Bitte Konsole prüfen.");return true;}
  for(Player p:Bukkit.getOnlinePlayers())if(all||target.getUniqueId().equals(p.getUniqueId()))applyPendingReset(p);
  flushStats(true);
  SmpCore.msg(sender,"&aPvP-Kit-Ausrüstung "+(all?"aller Spieler": "von &e"+(target.getName()==null?args[1]:target.getName()))+" &azurückgesetzt. &7Offline beim nächsten PvP-Beitritt.");return true;
 }
 List<String> resetTabs(org.bukkit.command.CommandSender sender,String[] a){
  if(!core.ranks.admin(sender))return List.of();String prefix=a.length==0?"":a[a.length-1].toLowerCase(Locale.ROOT);
  if(a.length==1)return "reset".startsWith(prefix)?List.of("reset"):List.of();if(a.length!=2||!a[0].equalsIgnoreCase("reset"))return List.of();
  Set<String> names=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);names.add("alle");for(Player p:Bukkit.getOnlinePlayers())if(core.vanish==null||!core.vanish.hiddenName(sender,p.getName()))names.add(p.getName());return names.stream().filter(x->x.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
 }
 void purge(Player p){if(pvp(p.getWorld()))return;for(int i=0;i<p.getInventory().getSize();i++)if(tagged(p.getInventory().getItem(i)))p.getInventory().setItem(i,null);if(tagged(p.getItemOnCursor()))p.setItemOnCursor(null);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void drop(PlayerDropItemEvent e){if(!pvp(e.getPlayer().getWorld())&&tagged(e.getItemDrop().getItemStack()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void pick(EntityPickupItemEvent e){if(!pvp(e.getEntity().getWorld())&&tagged(e.getItem().getItemStack()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void hopper(InventoryPickupItemEvent e){if(tagged(e.getItem().getItemStack()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void inventory(InventoryOpenEvent e){if(e.getPlayer() instanceof Player p&&pvp(p.getWorld())&&e.getInventory().getType()!=InventoryType.CRAFTING&&e.getInventory().getType()!=InventoryType.PLAYER&&!core.ranks.modify.contains(p.getUniqueId()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void click(InventoryClickEvent e){
  if(!(e.getWhoClicked() instanceof Player p))return;var top=e.getView().getTopInventory();
  if(!pvp(p.getWorld())||modifying(p))return;
  if(top.getType()==InventoryType.CRAFTING||top.getType()==InventoryType.PLAYER)return;
  if(e.getClickedInventory()==top||e.isShiftClick())e.setCancelled(true);
 }
 @EventHandler(priority=EventPriority.HIGHEST) public void drag(InventoryDragEvent e){
  var top=e.getView().getTopInventory();
  if(e.getWhoClicked() instanceof Player p&&pvp(p.getWorld())&&!modifying(p)&&top.getType()!=InventoryType.CRAFTING&&top.getType()!=InventoryType.PLAYER&&e.getRawSlots().stream().anyMatch(i->i<top.getSize()))e.setCancelled(true);
 }
 @EventHandler(priority=EventPriority.HIGHEST) public void craft(PrepareItemCraftEvent e){if(Arrays.stream(e.getInventory().getMatrix()).anyMatch(SmpPvp28::tagged))e.getInventory().setResult(null);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void place(BlockPlaceEvent e){if(tagged(e.getItemInHand()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void armorstand(PlayerArmorStandManipulateEvent e){if(tagged(e.getPlayerItem())||tagged(e.getArmorStandItem()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void sit(PlayerCommandPreprocessEvent e){if(!pvp(e.getPlayer().getWorld()))return;String name=e.getMessage().substring(1).split("\\s+",2)[0].toLowerCase(Locale.ROOT);name=name.substring(name.lastIndexOf(':')+1);if(Set.of("sit","playsit").contains(name)){e.setCancelled(true);SmpCore.msg(e.getPlayer(),"&cDas ist in PvP nicht verfügbar.");}}
 void close(){dialogs.clear();removeHolograms();for(Player p:Bukkit.getOnlinePlayers()){removeGlow(p);restore(p);}save();flushStats(true);statsWriter.shutdown();}
}
