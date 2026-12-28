package de.maxzwo.tpodsmp;

import java.nio.file.*;
import java.util.*;
import java.io.*;
import java.util.logging.Level;
import com.google.gson.*;
import net.minecraft.nbt.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.command.CommandSender;

/** One-time, journaled reset of player state; ranks, world structures, Discord and server setup remain untouched. */
final class SmpLaunch28 implements Listener {
 final SmpCore core;
 final Path journal,done,pendingFile;
 final Set<UUID> pending=new LinkedHashSet<>(), force=new HashSet<>();
 boolean locked, ready;
 SmpLaunch28(SmpCore core) throws Exception {
  this.core=core; journal=core.dir().resolve("launch-reset-29-backup"); done=journal.resolve("completed.txt"); pendingFile=journal.resolve("pending.txt");
  locked=core.getConfig().getBoolean("launch.worlds-locked",true);
  if(!Files.exists(done)){prepare(); clearVanillaBans();}
  if(Files.exists(pendingFile))for(String s:Files.readAllLines(pendingFile))if(!s.isBlank())pending.add(UUID.fromString(s));
  ready=true;
  Bukkit.getPluginManager().registerEvents(this,core);
 }
 static Set<String> adminCommands(Set<String> old){var result=new HashSet<>(old);result.remove("ec");result.remove("enderchest");result.add("vanish");result.add("adminworlds");return Set.copyOf(result);}
 static void atomic(Path p,byte[] content)throws IOException{
  Files.createDirectories(p.getParent());Path t=Files.createTempFile(p.getParent(),".smp28-",".tmp");
  try{Files.write(t,content);try{Files.move(t,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(t,p,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(t);}
 }
 static void replace(Path from,Path to)throws IOException{atomic(to,Files.readAllBytes(from));}
 static UUID uuidFile(Path p){try{return UUID.fromString(p.getFileName().toString().split("\\.",2)[0]);}catch(Exception e){return null;}}
 static List<Path> files(Path dir)throws IOException{
  if(!Files.exists(dir))return List.of();if(Files.isSymbolicLink(dir))throw new IOException("Symlink: "+dir);
  try(var stream=Files.walk(dir)){var all=stream.toList();for(Path p:all)if(Files.isSymbolicLink(p))throw new IOException("Symlink: "+p);return all.stream().filter(Files::isRegularFile).toList();}
 }
 static ListTag doubles(double... a){ListTag list=new ListTag();for(double n:a)list.add(DoubleTag.valueOf(n));return list;}
 static ListTag floats(float... a){ListTag list=new ListTag();for(float n:a)list.add(FloatTag.valueOf(n));return list;}
 Location lobby(){return core.getMultiverseSpawn(core.getConfig().getString("worlds.lobby","Lobby"));}
 static void wipeTag(CompoundTag n,Location at){
  SmpReset14.Plan.clearPlayer(n);
  for(String key:List.of("inventory","ender_items","equipment","ArmorItems","HandItems","active_effects","ActiveEffects","SelectedItem","selected_item","respawn","RootVehicle","root_vehicle"))n.remove(key);
  n.put("Inventory",new ListTag());n.put("EnderItems",new ListTag());n.putInt("XpLevel",0);n.putInt("XpTotal",0);n.putFloat("XpP",0);n.putInt("playerGameType",0);n.putInt("previousPlayerGameType",0);
  n.put("Pos",doubles(at.getX(),at.getY(),at.getZ()));n.put("Rotation",floats(at.getYaw(),at.getPitch()));n.put("Motion",doubles(0,0,0));n.putFloat("Health",20);n.putInt("foodLevel",20);
  n.putString("Dimension",at.getWorld().getKey().toString());n.putLong("WorldUUIDMost",at.getWorld().getUID().getMostSignificantBits());n.putLong("WorldUUIDLeast",at.getWorld().getUID().getLeastSignificantBits());
 }
 static void wipeProfile(JsonObject profile){
  for(var entry:profile.entrySet()){
   if(!entry.getValue().isJsonObject())throw new IllegalArgumentException("Unbekanntes Multiverse-Profilformat");
   var data=entry.getValue().getAsJsonObject();
   for(String field:List.of("inventoryContents","armorContents","enderChestContents","offHandItem","lastLocation","bedSpawnLocation","experience","exp","level","totalExperience","potionEffects"))data.remove(field);
  }
 }
 void prepare() throws Exception {
  if(!Bukkit.getOnlinePlayers().isEmpty())throw new IOException("Einmalreset erfordert einen vollständigen Neustart ohne eingeloggte Spieler.");
  Location at=lobby();if(at==null||at.getWorld()==null)throw new IOException("Spawn-Welt fehlt: Reset noch nicht ausgeführt.");
  // A prepared manifest and original copies are immutable after staging.
  Path staged=journal.resolve("staged"), originals=journal.resolve("originals"), manifest=journal.resolve("manifest.txt");
  Path root=Path.of("").toAbsolutePath().normalize();
  if(!Files.exists(manifest)){
   Set<Path> playerDirs=new LinkedHashSet<>();
   Properties server=new Properties();try(var in=Files.newInputStream(root.resolve("server.properties"))){server.load(in);}
   Path base=root.resolve(server.getProperty("level-name","world")).normalize();
   playerDirs.add(base.resolve("players/data"));playerDirs.add(base.resolve("playerdata"));
   for(World w:Bukkit.getWorlds()){Path f=w.getWorldFolder().toPath().toAbsolutePath().normalize();playerDirs.add(f.resolve("players/data"));playerDirs.add(f.resolve("playerdata"));}
   Set<Path> dats=new LinkedHashSet<>();Set<Path> profiles=new LinkedHashSet<>();Set<UUID> ids=new LinkedHashSet<>();
   for(Path dir:playerDirs)for(Path p:files(dir))if(uuidFile(p)!=null&&p.getFileName().toString().matches("[0-9a-fA-F-]{36}\\.dat(_old)?")){dats.add(p);ids.add(uuidFile(p));}
   Path mvi=core.dir().toAbsolutePath().getParent().resolve("Multiverse-Inventories");
   for(String group:List.of("groups","worlds"))for(Path p:files(mvi.resolve(group)))if(uuidFile(p)!=null&&p.getFileName().toString().endsWith(".json")){profiles.add(p);ids.add(uuidFile(p));}
   for(OfflinePlayer p:Bukkit.getOfflinePlayers())if(p.hasPlayedBefore())ids.add(p.getUniqueId());
   List<Path> modified=new ArrayList<>();
   for(Path p:dats){
    Path rel=root.relativize(p.toAbsolutePath().normalize());if(rel.startsWith(".."))throw new IOException("Datei außerhalb Serverordner: "+p);
    var n=SmpReset14.read(p);wipeTag(n,at);
    Path t=staged.resolve(rel);Files.createDirectories(t.getParent());SmpReset14.write(n,t);modified.add(rel);
   }
   for(Path p:profiles){
    Path rel=root.relativize(p.toAbsolutePath().normalize());if(rel.startsWith(".."))throw new IOException("Datei außerhalb Serverordner: "+p);
    var profile=SmpReset14.Plan.profile(p);wipeProfile(profile);atomic(staged.resolve(rel),SmpReset14.GSON.toJson(profile).getBytes(java.nio.charset.StandardCharsets.UTF_8));modified.add(rel);
   }
   for(Path p:List.of(core.dir().resolve("enderchests.properties"),core.dir().resolveSibling("TPoD-Plugin").resolve("enderchests.properties"),core.dir().resolve("homes.properties"),core.dir().resolveSibling("TPoD-Plugin").resolve("homes.properties"),core.dir().resolve("punishments.yml"),core.dir().resolve("reports.yml"),core.dir().resolve("pvp-stats.yml"))){
    if(!Files.isRegularFile(p))continue;Path rel=root.relativize(p.toAbsolutePath().normalize());atomic(staged.resolve(rel),new byte[0]);modified.add(rel);
   }
   // Reset vanilla statistics and advancements, preserving identities, ranks and world setup.
   Set<Path> statDirs=new LinkedHashSet<>();
   for(Path dir:playerDirs){Path parent=dir.getParent();if(parent==null)continue;for(String n:List.of("stats","advancements")){statDirs.add(parent.resolve(n));statDirs.add(parent.resolve("players").resolve(n));}}
   for(Path dir:statDirs)for(Path p:files(dir))if(uuidFile(p)!=null&&p.getFileName().toString().endsWith(".json")){
    Path rel=root.relativize(p.toAbsolutePath().normalize());if(rel.startsWith(".."))throw new IOException("Datei außerhalb Serverordner: "+p);
    if(modified.contains(rel))continue;atomic(staged.resolve(rel),"{}".getBytes(java.nio.charset.StandardCharsets.UTF_8));modified.add(rel);
   }
   for(String n:List.of("banned-players.json","banned-ips.json")){Path p=root.resolve(n);if(Files.isRegularFile(p)){Path rel=Path.of(n);atomic(staged.resolve(rel),"[]".getBytes(java.nio.charset.StandardCharsets.UTF_8));modified.add(rel);}}
   for(Path rel:modified){Path src=root.resolve(rel),backup=originals.resolve(rel);Files.createDirectories(backup.getParent());if(!Files.exists(backup))Files.copy(src,backup);}
   atomic(pendingFile,String.join("\n",ids.stream().map(UUID::toString).toList()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
   atomic(manifest,String.join("\n",modified.stream().map(Path::toString).toList()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }
  for(String line:Files.readAllLines(manifest)){
   if(line.isBlank())continue;Path rel=Path.of(line).normalize();if(rel.isAbsolute()||rel.startsWith(".."))throw new IOException("Ungültiges Reset-Manifest");
   if(!Files.isRegularFile(originals.resolve(rel)))throw new IOException("Original fehlt: "+rel);
   replace(staged.resolve(rel),root.resolve(rel));
  }
  atomic(done,("Einmaliger Reset erfolgreich: "+java.time.Instant.now()+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
  core.getLogger().info("Einmalreset 1.0.29 abgeschlossen; Originaldaten: "+originals);
 }
 @SuppressWarnings({"rawtypes","unchecked"}) void clearVanillaBans(){
  for(org.bukkit.BanList.Type type:List.of(org.bukkit.BanList.Type.PROFILE,org.bukkit.BanList.Type.IP)){
   org.bukkit.BanList list=Bukkit.getBanList(type);
   for(Object entry:new ArrayList<>(list.getBanEntries())){org.bukkit.BanEntry ban=(org.bukkit.BanEntry)entry;list.pardon(ban.getBanTarget());}
  }
 }
 boolean survival(World w){if(w==null)return false;String s=core.getConfig().getString("worlds.survival","world");String n=w.getName();return n.equalsIgnoreCase(s)||n.equalsIgnoreCase(s+"_nether")||n.equalsIgnoreCase(s+"_the_end");}
 boolean bypass(Player p){return core.ranks.rank(p)==Ranks.INHABER||core.getConfig().getBoolean("launch.admin-modify-bypass",false)&&core.ranks.admin(p)&&core.ranks.modify.contains(p.getUniqueId());}
 boolean allowed(Player p,World to){return force.contains(p.getUniqueId())||!closed(to)||bypass(p)||p.getWorld().equals(to);}
 void deny(Player p){SmpCore.msg(p,"&cDie Welten sind momentan geschlossen.");}
 void clear(Player p){p.closeInventory();p.setItemOnCursor(null);p.getInventory().clear();p.getInventory().setArmorContents(new org.bukkit.inventory.ItemStack[4]);p.getInventory().setItemInOffHand(null);p.getEnderChest().clear();p.setExp(0);p.setLevel(0);p.setTotalExperience(0);p.setRespawnLocation(null,true);for(var effect:p.getActivePotionEffects())p.removePotionEffect(effect.getType());}
 @EventHandler(priority=EventPriority.HIGHEST) public void join(PlayerJoinEvent e){
  Player p=e.getPlayer();boolean reset=pending.contains(p.getUniqueId());
  if(!reset&&(!closed(p.getWorld())||bypass(p)||p.getWorld().getName().equalsIgnoreCase(core.getConfig().getString("worlds.lobby","Lobby"))))return;
  // Run after inventory-profile joins; block commands/interactions until completion.
  if(reset)force.add(p.getUniqueId());
  Bukkit.getScheduler().runTask(core,()->{
   if(!p.isOnline()){force.remove(p.getUniqueId());return;}
   try{
    Location at=lobby();if(at==null)throw new IllegalStateException("Spawn fehlt");
    force.add(p.getUniqueId());if(reset)clear(p);
    if(!p.teleport(at,PlayerTeleportEvent.TeleportCause.PLUGIN))throw new IllegalStateException("Spawn-Teleport blockiert");
    if(reset){clear(p);p.saveData();pending.remove(p.getUniqueId());try{atomic(pendingFile,String.join("\n",pending.stream().map(UUID::toString).toList()).getBytes(java.nio.charset.StandardCharsets.UTF_8));}catch(Exception ex){pending.add(p.getUniqueId());throw ex;}}
   }catch(Exception ex){core.getLogger().log(Level.SEVERE,"Spawn/Reset für "+p.getName()+" fehlgeschlagen",ex);p.kick(Style.text("&cDer einmalige Spieler-Reset konnte nicht abgeschlossen werden."));}
   finally{force.remove(p.getUniqueId());}
  });
 }
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void teleport(PlayerTeleportEvent e){
  if(e.getTo()==null)return; if(!allowed(e.getPlayer(),e.getTo().getWorld())){e.setCancelled(true);deny(e.getPlayer());}
 }
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void portal(PlayerPortalEvent e){if(!survival(e.getFrom().getWorld())||e.getTo()==null||!survival(e.getTo().getWorld())||!allowed(e.getPlayer(),e.getTo().getWorld()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void entityPortal(EntityPortalEvent e){if(!survival(e.getFrom().getWorld())||e.getTo()==null||!survival(e.getTo().getWorld()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void ignite(org.bukkit.event.world.PortalCreateEvent e){if(!survival(e.getWorld()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void respawn(PlayerRespawnEvent e){if(closed(e.getRespawnLocation().getWorld())&&!bypass(e.getPlayer())&&lobby()!=null)e.setRespawnLocation(lobby());}
 @EventHandler(priority=EventPriority.LOWEST) public void pendingCommand(PlayerCommandPreprocessEvent e){if(pending.contains(e.getPlayer().getUniqueId()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void ecBlock(PlayerInteractEvent e){if(!survival(e.getPlayer().getWorld())&&e.getClickedBlock()!=null&&e.getClickedBlock().getType()==Material.ENDER_CHEST)e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void commands(PlayerCommandSendEvent e){if(!survival(e.getPlayer().getWorld()))e.getCommands().removeIf(x->Set.of("ec","enderchest").contains(x.substring(x.lastIndexOf(':')+1)));e.getCommands().removeIf(x->x.substring(x.lastIndexOf(':')+1).equals("pvpkits"));if(!core.ranks.admin(e.getPlayer()))e.getCommands().removeIf(x->Set.of("invsee","adminworld","adminworlds","adminweltreset").contains(x.substring(x.lastIndexOf(':')+1)));}
 boolean closed(World world) {
  if(world==null || world.getName().equalsIgnoreCase(core.getConfig().getString("worlds.lobby","Lobby")))return false;
  boolean exception=core.getConfig().getStringList("launch.world-exceptions").stream().anyMatch(world.getName()::equalsIgnoreCase);
  return locked != exception;
 }
 List<String> worldTabs(String[] args) {
  List<String> options=new ArrayList<>();
  if(args.length==1)options.addAll(List.of("open","close","status"));
  if(args.length==2){options.add("all");Bukkit.getWorlds().forEach(w->options.add(w.getName()));}
  return options.stream().filter(x->x.regionMatches(true,0,args[args.length-1],0,args[args.length-1].length())).toList();
 }
 boolean command(CommandSender sender,String[] args) {
  if(!core.ranks.admin(sender))return SmpCore.no(sender);
  String action=args.length==0?"status":args[0].toLowerCase(Locale.ROOT);
  String target=args.length<2?"all":String.join(" ",Arrays.copyOfRange(args,1,args.length));
  boolean all=target.equalsIgnoreCase("all");
  World world=all?null:Bukkit.getWorld(target);
  if(!all && world==null){SmpCore.msg(sender,"&cUnbekannte Welt: "+target);return true;}
  if(action.equals("status")){
   for(World w:all?Bukkit.getWorlds():List.of(world))SmpCore.msg(sender,"&e"+w.getName()+(closed(w)?" &cgeschlossen":" &aoffen"));
   return true;
  }
  if(!Set.of("open","close").contains(action)){SmpCore.msg(sender,"&e/adminworld open|close|status [all|Welt]");return true;}
  boolean close=action.equals("close");
  Location fallback=lobby();
  if(close && (fallback==null || (!all && world.equals(fallback.getWorld())))){SmpCore.msg(sender,"&cDie Lobby muss als Rückkehrziel verfügbar bleiben.");return true;}
  List<String> exceptions=new ArrayList<>(core.getConfig().getStringList("launch.world-exceptions"));
  if(all){locked=close;exceptions.clear();}
  else {exceptions.removeIf(world.getName()::equalsIgnoreCase);if(locked!=close)exceptions.add(world.getName());}
  core.getConfig().set("launch.worlds-locked",locked);
  core.getConfig().set("launch.world-exceptions",exceptions);
  core.saveConfig();
  for(Player p:Bukkit.getOnlinePlayers()){
   if(close && closed(p.getWorld()) && !bypass(p) && !p.teleport(fallback,PlayerTeleportEvent.TeleportCause.PLUGIN))p.kick(Style.text("&cDiese Welt ist geschlossen."));
   p.updateCommands();
  }
  SmpCore.msg(sender,"&e"+(all?"Alle Welten außer der Lobby":world.getName())+(close?" &cgeschlossen.":" &ageöffnet."));
  return true;
 }
}
