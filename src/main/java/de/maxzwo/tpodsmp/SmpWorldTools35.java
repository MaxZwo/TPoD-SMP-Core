package de.maxzwo.tpodsmp;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.block.*;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.event.entity.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import com.mojang.brigadier.StringReader;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
final class SmpWorldTools35 implements Listener {
 static final Set<String> BUILD=Set.of("bauhelfer","bauwerkzeuge","head","kopf","skull","fill","weather","weater","wetter","daytime","time");
 static final Set<String> SETTINGS=Set.of("weather","weater","wetter","daytime","time","sun","clear","storm","day","night");
 static final Set<String> WEATHER=Set.of("weather","weater","wetter","sun","clear","storm");
 static final Set<String> BUILD_PLAYER=Set.of("gm","gamemode","gm3","daytime","time","day","night");
 static final Set<String> HIDDEN=Set.of("bauwerkzeuge","gm3","gamemode");
 static final Set<Material> UNSAFE=Set.of(Material.COMMAND_BLOCK,Material.CHAIN_COMMAND_BLOCK,Material.REPEATING_COMMAND_BLOCK,Material.STRUCTURE_BLOCK,Material.JIGSAW,Material.STRUCTURE_VOID,Material.SPAWNER,Material.TRIAL_SPAWNER,Material.TNT,Material.END_PORTAL,Material.END_PORTAL_FRAME,Material.NETHER_PORTAL,Material.END_GATEWAY);
 final SmpCore core;final Map<UUID,PermissionAttachment> fillPerm=new HashMap<>();final Set<UUID> heads=new HashSet<>();
 SmpWorldTools35(SmpCore c){core=c;Bukkit.getPluginManager().registerEvents(this,c);for(Player p:Bukkit.getOnlinePlayers())update(p);for(World w:Bukkit.getWorlds())initWeather(w);}
 final Map<UUID,org.bukkit.scheduler.BukkitTask> weatherTasks=new HashMap<>();
 static void clearWeather(World w){w.setStorm(false);w.setThundering(false);w.setClearWeatherDuration(0);}
 void initWeather(World w){if(!BuildToolNpc120.build(w))return;if(w.getMaxHeight()<=500)core.getLogger().warning("Bauwelt "+w.getName()+": Die Dimension endet bei Y="+(w.getMaxHeight()-1)+". Für Blöcke auf Y=500 muss die Dimension höher sein.");w.setGameRule(GameRules.ADVANCE_WEATHER,false);clearWeather(w);}
 @EventHandler public void weatherWorldLoad(org.bukkit.event.world.WorldLoadEvent e){initWeather(e.getWorld());}
 void timedWeather(World w,String kind,int ticks){
  UUID id=w.getUID();var old=weatherTasks.remove(id);if(old!=null)old.cancel();
  w.setGameRule(GameRules.ADVANCE_WEATHER,false);w.setStorm(!kind.equals("clear"));w.setThundering(kind.equals("thunder"));w.setWeatherDuration(ticks);w.setThunderDuration(ticks);w.setClearWeatherDuration(kind.equals("clear")?ticks:0);
  if(!kind.equals("clear"))weatherTasks.put(id,Bukkit.getScheduler().runTaskLater(core,()->{weatherTasks.remove(id);World loaded=Bukkit.getWorld(id);if(loaded!=null&&BuildToolNpc120.build(loaded))clearWeather(loaded);},ticks));
 }
 static boolean build(Player p){return BuildToolNpc120.build(p.getWorld());}
 static boolean gate(boolean old,CommandSender s,String n){return s instanceof Player p&&build(p)&&BUILD_PLAYER.contains(n)||old&&allowedCommand(s,n);}
 static boolean allowedCommand(CommandSender s,String n){if(WEATHER.contains(n))return s instanceof Player p&&build(p)&&BuildToolNpc120.core.ranks.admin(p);return !n.equals("fill")&&(!BUILD.contains(n)||s instanceof Player p&&build(p));}
 static boolean buildMode(Player p){return build(p)&&p.getGameMode()==GameMode.CREATIVE;}
 static String canonical(String text){int colon=text.lastIndexOf(':');return text.substring(colon+1).toLowerCase(Locale.ROOT);}
 static List<CommandBook.Entry> entries(List<CommandBook.Entry> entries,CommandBook b,Player p){
  var out=new ArrayList<>(entries);out.removeIf(e->HIDDEN.contains(e.command())||!allowedCommand(p,e.command()));
  if(build(p))out.replaceAll(e->BUILD_PLAYER.contains(e.command())?new CommandBook.Entry(e.command(),e.aliases(),0,e.command().equals("gm")?"Wechselt zwischen allen vier Spielmodi in der Bauwelt.":e.description(),e.usage(),e.direct()):e);
  out.sort(Comparator.comparingInt(CommandBook.Entry::rank).thenComparing(CommandBook.Entry::command,String.CASE_INSENSITIVE_ORDER));return List.copyOf(out);
 }
 void update(Player p){
  UUID id=p.getUniqueId();if(!fillPerm.containsKey(id)){PermissionAttachment a=p.addAttachment(core,"minecraft.command.fill",false);if(a!=null){fillPerm.put(id,a);p.updateCommands();}}

 }
 @EventHandler(priority=EventPriority.MONITOR) public void join(PlayerJoinEvent e){Bukkit.getScheduler().runTask(core,()->{if(e.getPlayer().isOnline())update(e.getPlayer());});}
 @EventHandler(priority=EventPriority.MONITOR) public void world(PlayerChangedWorldEvent e){update(e.getPlayer());e.getPlayer().updateCommands();}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void gamemode(PlayerGameModeChangeEvent e){Player p=e.getPlayer();GameMode gm=e.getNewGameMode();Bukkit.getScheduler().runTask(core,()->{if(p.isOnline()){update(p);if(p.getGameMode()==gm)modeBar(p,gm);p.updateCommands();}});}
 @EventHandler(priority=EventPriority.MONITOR) public void quit(PlayerQuitEvent e){Player p=e.getPlayer();PermissionAttachment a=fillPerm.remove(p.getUniqueId());if(a!=null)p.removeAttachment(a);heads.remove(p.getUniqueId());}
 @EventHandler(priority=EventPriority.HIGHEST) public void commands(PlayerCommandSendEvent e){e.getCommands().removeIf(x->!allowedCommand(e.getPlayer(),canonical(x)));}
 void close(){for(Player p:Bukkit.getOnlinePlayers()){PermissionAttachment a=fillPerm.remove(p.getUniqueId());if(a!=null)p.removeAttachment(a);}heads.clear();}
 static void modeBar(Player p,GameMode mode){p.sendActionBar(Style.text("&eSpielmodus &8» &a"+switch(mode){case CREATIVE->"Kreativ";case SURVIVAL->"Überleben";case ADVENTURE->"Abenteuer";case SPECTATOR->"Zuschauer";}));}
 static GameMode parseMode(String s){return switch(s.toLowerCase(Locale.ROOT)){case "0","survival","s"->GameMode.SURVIVAL;case "1","creative","c"->GameMode.CREATIVE;case "2","adventure","a"->GameMode.ADVENTURE;case "3","spectator","sp"->GameMode.SPECTATOR;default->null;};}
 boolean gm(CommandSender s,String n,String[] args){
  if(core.ranks.rank(s)<Ranks.MODERATOR&&!(s instanceof Player p&&build(p)))return SmpCore.no(s);
  boolean admin=core.ranks.admin(s);Player target=s instanceof Player p?p:null;
  if(n.equals("gm3")){if(target==null||args.length!=0)return SmpCore.no(s);if(core.pvp!=null&&core.pvp.blocked(target))return true;GameMode next=target.getGameMode()==GameMode.SPECTATOR?(build(target)?GameMode.CREATIVE:GameMode.SURVIVAL):GameMode.SPECTATOR;if(target.getGameMode()==next)modeBar(target,next);else target.setGameMode(next);return true;}
  if(args.length<1||args.length>2){SmpCore.msg(s,"&cNutze: &7/gm <0|1|2|3|survival|creative|adventure|spectator>"+(admin?" [Spieler]":""));return true;}
  GameMode next=parseMode(args[0]);if(next==null){SmpCore.msg(s,"&cUnbekannter Spielmodus.");return true;}
  if(args.length==2){if(!admin)return SmpCore.no(s);target=Bukkit.getPlayerExact(args[1]);if(target==null){SmpCore.msg(s,"&cDieser Spieler ist nicht online.");return true;}}
  if(target==null)return SmpCore.no(s);
  if(!admin&&!build(target)&&next!=GameMode.SPECTATOR&&next!=GameMode.SURVIVAL)return SmpCore.no(s);
  if(core.pvp!=null&&core.pvp.blocked(target))return true;
  if(target.getGameMode()==next)modeBar(target,next);else target.setGameMode(next);
  if(target.getGameMode()==next&&s instanceof Player sender&&!sender.equals(target))modeBar(sender,next);
  return true;
 }
 List<String> gmTabs(CommandSender s,String[] a){if(core.ranks.rank(s)<Ranks.MODERATOR&&!(s instanceof Player p&&build(p)))return List.of();boolean admin=core.ranks.admin(s);if(a.length==1){List<String> modes=admin||s instanceof Player p&&build(p)?List.of("0","1","2","3","survival","creative","adventure","spectator"):List.of("0","3","survival","spectator");return modes.stream().filter(x->x.startsWith(a[0].toLowerCase(Locale.ROOT))).toList();}return admin&&a.length==2?Bukkit.getOnlinePlayers().stream().filter(p->!core.vanish.hidden(s,p)).map(Player::getName).filter(x->x.toLowerCase(Locale.ROOT).startsWith(a[1].toLowerCase(Locale.ROOT))).toList():List.of();}
 static String parseWeather(String name){return switch(name.toLowerCase(Locale.ROOT)){case "clear","clean","sun","sonne"->"clear";case "rain","regen"->"rain";case "thunder","storm","gewitter"->"thunder";default->null;};}
 static Long parseTime(String value){String v=value.toLowerCase(Locale.ROOT);return switch(v){case "day","tag","sunrise"->1000L;case "noon","mittag"->6000L;case "night","nacht","sunset"->13000L;case "midnight","mitternacht"->18000L;default->{try{long t=Long.parseLong(v);yield t>=0&&t<24000?t:null;}catch(NumberFormatException ex){yield null;}}};}
 boolean worldSetting(CommandSender s,String name,String[] args){
  if(!(s instanceof Player p)||!build(p))return SmpCore.no(s);
  World w=p.getWorld();String n=name.toLowerCase(Locale.ROOT);
  boolean weather=Set.of("weather","weater","wetter","sun","clear","storm").contains(n);
  if(weather){
   if(!core.ranks.admin(p))return SmpCore.no(s);
   boolean shortcut=Set.of("sun","clear","storm").contains(n);
   if(shortcut&&args.length!=0||!shortcut&&(args.length==0||args.length>2)){SmpCore.msg(p,"&cNutze: &7/weather <clear|rain|thunder> [Sekunden]");return true;}
   String kind=parseWeather(shortcut?n:args[0]);int ticks=6000;
   if(args.length==2){try{int seconds=Integer.parseInt(args[1]);if(seconds<1||seconds>3600)throw new NumberFormatException();ticks=seconds*20;}catch(NumberFormatException ex){SmpCore.msg(p,"&cDie Dauer muss zwischen 1 und 3600 Sekunden liegen.");return true;}}
   if(kind==null){SmpCore.msg(p,"&cNutze: &7/weather <clear|rain|thunder> [Sekunden]");return true;}
   timedWeather(w,kind,ticks);
   p.sendActionBar(Style.text("&eWetter &8» &a"+switch(kind){case "clear"->"Klar";case "rain"->"Regen";default->"Gewitter";}));return true;
  }
  boolean shortcut=Set.of("day","night").contains(n);
  String value=shortcut?n:args.length==0?"day":args.length==1?args[0]:args.length==2&&args[0].equalsIgnoreCase("set")?args[1]:null;
  Long time=value==null?null:parseTime(value);
  if(shortcut&&args.length!=0||time==null){SmpCore.msg(p,"&cNutze: &7/daytime [day|noon|night|midnight|0-23999]");return true;}
  w.setTime(time);p.sendActionBar(Style.text("&eTageszeit &8» &a"+switch(time.intValue()){case 1000->"Tag";case 6000->"Mittag";case 13000->"Nacht";case 18000->"Mitternacht";default->String.valueOf(time);}));return true;
 }
 List<String> worldTabs(CommandSender s,String n,String[] args){
  if(!(s instanceof Player p)||!build(p)||args.length==0||WEATHER.contains(n)&&!core.ranks.admin(p))return List.of();
  List<String> options=Set.of("weather","weater","wetter").contains(n)?(args.length==1?List.of("clear","rain","thunder"):List.of()):Set.of("daytime","time").contains(n)?(args.length==1?List.of("day","noon","night","midnight","set"):args.length==2&&args[0].equalsIgnoreCase("set")?List.of("day","noon","night","midnight"):List.of()):List.of();
  return options.stream().filter(x->x.startsWith(args[args.length-1].toLowerCase(Locale.ROOT))).toList();
 }
 // Route vanilla-name collisions to the world-restricted handlers without granting operator permissions.
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void worldCommand(PlayerCommandPreprocessEvent e){
  Player p=e.getPlayer();if(!build(p))return;
  String[] words=e.getMessage().substring(1).trim().split("\\s+");String root=words[0].toLowerCase(Locale.ROOT);
  if(root.contains(":")&&!root.startsWith("minecraft:")&&!root.startsWith("tpod-smp-core:"))return;
  String n=canonical(root);if(!SETTINGS.contains(n))return;
  e.setCancelled(true);worldSetting(p,n,Arrays.copyOfRange(words,1,words.length));
 }
 boolean head(CommandSender s,String[] a){
  if(!(s instanceof Player p)||!buildMode(p))return SmpCore.no(s);
  if(a.length!=1||!a[0].matches("[A-Za-z0-9_]{3,16}")){SmpCore.msg(p,"&cNutze: &7/head <Spielername>");return true;}
  UUID id=p.getUniqueId();if(!heads.add(id)){SmpCore.msg(p,"&7Dein letzter Kopf wird noch geladen.");return true;}
  Player online=Bukkit.getPlayerExact(a[0]);if(online!=null){heads.remove(id);giveHead(p,online.getPlayerProfile(),online.getName());return true;}
  String requested=a[0];Bukkit.createPlayerProfile(requested).update().orTimeout(12,java.util.concurrent.TimeUnit.SECONDS).whenComplete((profile,error)->{
   if(!core.isEnabled())return;Bukkit.getScheduler().runTask(core,()->{if(!heads.remove(id)||!p.isOnline()||!buildMode(p))return;if(error!=null||profile==null||profile.getUniqueId()==null||profile.getTextures().isEmpty()){SmpCore.msg(p,"&cDieser Spielerkopf konnte nicht geladen werden.");return;}giveHead(p,profile,profile.getName()==null?requested:profile.getName());});
  });return true;
 }
 static ItemStack headItem(org.bukkit.profile.PlayerProfile profile,String name){ItemStack i=new ItemStack(Material.PLAYER_HEAD);SkullMeta m=(SkullMeta)i.getItemMeta();m.setOwnerProfile(profile);m.displayName(Style.text("&e"+name+"'s Kopf").decoration(TextDecoration.ITALIC,false));i.setItemMeta(m);return i;}
 void giveHead(Player p,org.bukkit.profile.PlayerProfile profile,String name){if(!buildMode(p))return;var leftovers=p.getInventory().addItem(headItem(profile,name));if(!leftovers.isEmpty())SmpCore.msg(p,"&cDein Inventar ist voll.");else{p.playSound(p.getLocation(),Sound.BLOCK_STONE_BREAK,1,1);p.showTitle(net.kyori.adventure.title.Title.title(Style.text("&a✔"),Style.text("&7&oKopf erhalten: &e"+name),net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(250),java.time.Duration.ofMillis(1750),java.time.Duration.ofMillis(500))));}}
 static long volume(BlockPos a,BlockPos b){try{return Math.multiplyExact(Math.multiplyExact(Math.abs((long)a.getX()-b.getX())+1,Math.abs((long)a.getY()-b.getY())+1),Math.abs((long)a.getZ()-b.getZ())+1);}catch(ArithmeticException ex){return Long.MAX_VALUE;}}
 String guardFill(Player p,BlockPos a,BlockPos b,Material material,boolean nbt){
  if(!buildMode(p))return "&cDiese Aktion ist nur im Kreativmodus der Bauwelt verfügbar.";
  if(material==null||(!material.isBlock()&&material!=Material.AIR)||UNSAFE.contains(material)||nbt&&!core.ranks.admin(p))return "&cDieser Block oder Block-NBT ist hier nicht erlaubt.";
  World w=p.getWorld();int x0=Math.min(a.getX(),b.getX()),x1=Math.max(a.getX(),b.getX()),y0=Math.min(a.getY(),b.getY()),y1=Math.max(a.getY(),b.getY()),z0=Math.min(a.getZ(),b.getZ()),z1=Math.max(a.getZ(),b.getZ());
  int limit=Math.min(32768,Optional.ofNullable(w.getGameRuleValue(GameRules.MAX_BLOCK_MODIFICATIONS)).orElse(32768));if(volume(a,b)>limit)return "&cDer Bereich ist zu groß (maximal "+limit+" Blöcke).";
  if(y0<w.getMinHeight()||y1>500||y1>=w.getMaxHeight()||!w.getWorldBorder().isInside(new Location(w,x0+.5,y0,z0+.5))||!w.getWorldBorder().isInside(new Location(w,x1+.5,y1,z1+.5)))return "&cDer Bereich liegt außerhalb der Weltgrenze.";
  for(int x=x0>>4;x<=x1>>4;x++)for(int z=z0>>4;z<=z1>>4;z++)if(!w.isChunkLoaded(x,z))return "&cDer ganze Bereich muss geladen sein.";
  if(BuildShowcase121.cases.values().stream().anyMatch(c->c.world.equals(w.getUID())&&c.x>=x0&&c.x<=x1&&c.z>=z0&&c.z<=z1&&c.y<=y1&&c.y+1>=y0))return "&cIm Bereich befindet sich eine Vitrine.";
  if(BuildHolograms35.intersects(w,x0,y0,z0,x1,y1,z1))return "&cIm Bereich befindet sich ein eigenes Hologramm.";
  if(Bukkit.getPluginManager().isPluginEnabled("WorldGuard")&&!(core.ranks.admin(p)&&core.ranks.modify.contains(p.getUniqueId()))){
   var query=WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();var local=WorldGuardPlugin.inst().wrapPlayer(p);
   for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)for(int y=y0;y<=y1;y++){
    var at=BukkitAdapter.adapt(new Location(w,x,y,z));if(!query.testBuild(at,local,Flags.BLOCK_PLACE)||!query.testBuild(at,local,Flags.BLOCK_BREAK))return "&cDu hast nicht im gesamten Bereich Baurechte.";
   }
  }
  return null;
 }
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void fill(PlayerCommandPreprocessEvent e){
  String raw=e.getMessage().substring(1).trim();String[] words=raw.split("\\s+");if(words.length==0)return;
  boolean blocked=canonical(words[0]).equals("fill");if(canonical(words[0]).equals("execute"))for(int i=1;i+1<words.length;i++)if(words[i].equalsIgnoreCase("run")&&canonical(words[i+1]).equals("fill"))blocked=true;
  if(blocked){e.setCancelled(true);SmpCore.msg(e.getPlayer(),"&cDieser Befehl ist deaktiviert.");}
 }
 static boolean above(Block b){return b.getY()>500&&BuildToolNpc120.build(b.getWorld());}
 @EventHandler(priority=EventPriority.HIGHEST)
 public void ceilingUse(PlayerInteractEvent e){
  if(e.getAction()!=Action.RIGHT_CLICK_BLOCK||e.getClickedBlock()==null||e.getItem()==null)return;
  Block b=e.getClickedBlock();
  if(b.getY()<500||!BuildToolNpc120.build(b.getWorld()))return;
  Material m=e.getItem().getType();
  if(!m.isBlock()&&!m.name().endsWith("_BUCKET")&&m!=Material.ARMOR_STAND&&m!=Material.ITEM_FRAME&&m!=Material.GLOW_ITEM_FRAME)return;
  if(b.getY()+e.getBlockFace().getModY()>500&&!b.isReplaceable()){
   e.setUseItemInHand(Event.Result.DENY);
   e.getPlayer().sendActionBar(Style.text("&cDie maximale Bauhöhe beträgt Y=500."));
  }
 }
 @EventHandler(priority=EventPriority.HIGHEST)
 public void multiCeiling(BlockMultiPlaceEvent e){
  if(e.getReplacedBlockStates().stream().anyMatch(s->s.getY()>500&&BuildToolNpc120.build(s.getWorld()))){
   e.setBuild(false);e.setCancelled(true);
  }
 }
 @EventHandler(priority=EventPriority.HIGHEST)
 public void pistonCeiling(BlockPistonExtendEvent e){
  if(e.getDirection()==org.bukkit.block.BlockFace.UP&&BuildToolNpc120.build(e.getBlock().getWorld())
     &&(e.getBlock().getY()>=500||e.getBlocks().stream().anyMatch(b->b.getY()>=500)))e.setCancelled(true);
 }
 @EventHandler(priority=EventPriority.HIGHEST)
 public void spreadCeiling(BlockFromToEvent e){if(above(e.getToBlock()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST)
 public void growthCeiling(StructureGrowEvent e){
  if(BuildToolNpc120.build(e.getWorld())&&e.getBlocks().stream().anyMatch(s->s.getY()>500))e.setCancelled(true);
 }
 @EventHandler(priority=EventPriority.HIGHEST)
 public void growCeiling(BlockGrowEvent e){if(above(e.getBlock()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST)
 public void entityCeiling(EntityChangeBlockEvent e){if(above(e.getBlock())&&!e.getTo().isAir())e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void buildHeight(org.bukkit.event.block.BlockPlaceEvent e){
  if(!BuildToolNpc120.build(e.getBlockPlaced().getWorld()))return;
  if(e.getBlockPlaced().getY()>500||(e instanceof org.bukkit.event.block.BlockMultiPlaceEvent m&&m.getReplacedBlockStates().stream().anyMatch(b->b.getY()>500))){e.setBuild(false);e.setCancelled(true);SmpCore.msg(e.getPlayer(),"&cDie maximale Bauhöhe beträgt Y=500.");}
 }
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void canBuildHeight(org.bukkit.event.block.BlockCanBuildEvent e){
  if(BuildToolNpc120.build(e.getBlock().getWorld())&&e.getBlock().getY()>500)e.setBuildable(false);
 }
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void bucketHeight(org.bukkit.event.player.PlayerBucketEmptyEvent e){
  if(BuildToolNpc120.build(e.getBlock().getWorld())&&e.getBlock().getY()>500)e.setCancelled(true);
 }
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void itemName(ItemSpawnEvent e){if(BuildToolNpc120.build(e.getEntity().getWorld()))BuildToolNpc120.floatingName(e.getEntity());}
}
