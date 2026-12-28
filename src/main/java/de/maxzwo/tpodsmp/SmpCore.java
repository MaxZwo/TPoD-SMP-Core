package de.maxzwo.tpodsmp;
import java.nio.file.*;import java.io.*;import java.util.*;import java.util.concurrent.*;import org.bukkit.*;import org.bukkit.command.*;import org.bukkit.entity.*;import org.bukkit.event.*;import org.bukkit.event.player.*;import org.bukkit.event.entity.*;import org.bukkit.event.block.*;import org.bukkit.plugin.*;import org.bukkit.configuration.file.YamlConfiguration;import net.kyori.adventure.text.Component;import org.bukkit.util.Vector;
import com.sk89q.worldguard.WorldGuard;import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
public final class SmpCore extends TPoDPluginV254 implements Listener {
 static final String DISCORD="https://discord.gg/BYWewmdskT"; NameTags109 nameTags; SmpPresentation35 presentation35; SmpWorldTools35 worldTools35; BuildHolograms35 holograms35; SmpUtilities34 utilities; SmpModeLabels34 modeLabels; Ranks ranks;HomeMenus home;Travel travel;Punishments punish;Reports reports;Maintenance maintenance;Visualizer visualizer;Vanish vanish;Streamer stream;CommandBook book;SmpReset14 reset;AdminDialogs106 dialogs;SmpLaunch28 launch; SmpPvp28 pvp; SmpSnapshots29 snapshots; boolean baseEnabled; boolean snapshotFailed;final Map<UUID,Long> jumps=new HashMap<>();
 Path dir(){return getDataFolder().toPath();}
 static void msg(CommandSender s,String m){s.sendMessage(Style.text(m));}
 static boolean no(CommandSender s){msg(s,s instanceof Player?CommandMessages106.UNKNOWN:"&cDafür hast du keine Berechtigung.");return true;}
 OfflinePlayer known(String name){Player p=Bukkit.getPlayerExact(name);if(p!=null)return p;try{UUID id=UUID.fromString(name);var o=Bukkit.getOfflinePlayer(id);if(o.hasPlayedBefore()||ranks.ranks.containsKey(id))return o;}catch(Exception ignored){}for(OfflinePlayer o:Bukkit.getOfflinePlayers())if(o.getName()!=null&&o.getName().equalsIgnoreCase(name))return o;return null;}
 boolean bedrock(UUID id){for(String[] a:new String[][]{{"floodgate","org.geysermc.floodgate.api.FloodgateApi","getInstance","isFloodgatePlayer"},{"Geyser-Spigot","org.geysermc.geyser.api.GeyserApi","api","isBedrockPlayer"}}){var p=Bukkit.getPluginManager().getPlugin(a[0]);if(p==null||!p.isEnabled())continue;try{Class<?> c=Class.forName(a[1],true,p.getClass().getClassLoader());if(Boolean.TRUE.equals(c.getMethod(a[3],UUID.class).invoke(c.getMethod(a[2]).invoke(null),id)))return true;}catch(Exception|LinkageError ignored){}}return false;}
 void migrateOld() throws IOException {Path old=dir().resolveSibling("TPoD-Plugin");Files.createDirectories(dir());for(String n:List.of("config.yml","homes.properties","enderchests.properties")){Path from=old.resolve(n),to=dir().resolve(n);if(Files.isRegularFile(from)&&!Files.exists(to))Files.copy(from,to);} }
 static String inviteText(String text){return text.replaceAll("(?i)(?:https?://)?(?:www\\.)?(?:discord\\.gg/|discord(?:app)?\\.com/invite/)[a-z0-9_-]+",java.util.regex.Matcher.quoteReplacement(DISCORD));}
 void migrateDiscordInvite(){
  for(var entry:new LinkedHashMap<>(getConfig().getValues(true)).entrySet()){
   Object value=entry.getValue();
   if(value instanceof String text){String next=inviteText(text);if(!text.equals(next))getConfig().set(entry.getKey(),next);}
   else if(value instanceof List<?> list){var updated=new ArrayList<Object>(list);boolean changed=false;
    for(int i=0;i<updated.size();i++)if(updated.get(i) instanceof String text){String next=inviteText(text);if(!text.equals(next)){updated.set(i,next);changed=true;}}
    if(changed)getConfig().set(entry.getKey(),updated);
   }
  }
 }
 @Override public void onLoad(){try{super.onLoad();if(Bukkit.getPluginManager().getPlugin("TPoD-Core")!=null||Bukkit.getPluginManager().getPlugin("TPoD-Plugin")!=null){getLogger().severe("SMP-Weltvorlagen nicht ausgeführt: anderer TPoD-Core vorhanden.");snapshotFailed=true;return;}snapshots=new SmpSnapshots29(this);snapshots.beforeWorlds();BuildHeight44.prepare(this);}catch(Exception|LinkageError ex){snapshotFailed=true;getLogger().log(java.util.logging.Level.SEVERE,"Weltvorlage konnte nicht sicher verarbeitet werden.",ex);}}
 @Override public void onEnable(){try{if(snapshotFailed){Bukkit.shutdown();throw new IllegalStateException("Start zum Schutz der Weltvorlage gestoppt.");}if(Bukkit.getPluginManager().isPluginEnabled("TPoD-Core"))throw new IllegalStateException("TPoD-SMP-Core darf nicht mit dem Hauptserver-Core laufen.");if(Bukkit.getPluginManager().isPluginEnabled("TPoD-Plugin"))throw new IllegalStateException("Alte TPoD-Plugin-JAR zuerst herausnehmen; Ordner behalten.");migrateOld();ranks=new Ranks(this);try{launch=new SmpLaunch28(this);}catch(Exception e){getLogger().log(java.util.logging.Level.SEVERE,"SMP-Start zum Schutz der Reset-Daten gestoppt.",e);Bukkit.shutdown();throw e;}super.onEnable();baseEnabled=true;var defaults=YamlConfiguration.loadConfiguration(new InputStreamReader(Objects.requireNonNull(getResource("moderation511-defaults.yml")),java.nio.charset.StandardCharsets.UTF_8));for(String key:defaults.getKeys(true))if(!defaults.isConfigurationSection(key))getConfig().addDefault(key,defaults.get(key));getConfig().options().copyDefaults(true);migrateDiscordInvite();getConfig().addDefault("worlds.pvp","pvp");getConfig().addDefault("launch.worlds-locked",true);getConfig().addDefault("launch.admin-modify-bypass",false);getConfig().set("permissions.enderchest","");getConfig().set("sit.player-head-right-click",false);String sv=getConfig().getString("worlds.survival","world");getConfig().set("enderchest.allowed-worlds",List.of(sv,sv+"_nether",sv+"_the_end"));String dm=getConfig().getString("discord.message","&8► &bDiscord &8» &b"+DISCORD);dm=dm.replaceAll("(?i)https?://(?:www\\.)?(?:discord\\.gg/|discord(?:app)?\\.com/invite/)[a-z0-9_-]+",DISCORD);if(!dm.contains(DISCORD))dm="&8► &bDiscord &8» &b"+DISCORD;getConfig().set("discord.message",dm);getConfig().set("features.discord-url",DISCORD);saveConfig();nameTags=new NameTags109(this);home=new HomeMenus(this);travel=new Travel(this);punish=new Punishments(this);reports=new Reports(this);maintenance=new Maintenance(this);dialogs=new AdminDialogs106(this,maintenance);for(Listener l:List.of(ranks,home,travel,punish,reports,maintenance,new CommandMessages106(this)))Bukkit.getPluginManager().registerEvents(l,this);
 QuietWorldGuard663.install(this);Npcs.install(this);SmpNpc27.install(this);BuildToolNpc120.install(this);holograms35=new BuildHolograms35(this);SmpNpc27.install33(this);pvp=new SmpPvp28(this);new SmpSafety32(this);ProtocolGate.install(this);installVisualizer();vanish=new Vanish(this);vanish.start();stream=new Streamer(this);stream.start();utilities=new SmpUtilities34(this);modeLabels=new SmpModeLabels34(this);presentation35=new SmpPresentation35(this);worldTools35=new SmpWorldTools35(this);BuildHeight44.listen(this);Bukkit.getPluginManager().registerEvents(new OwnerInventory43(this),this);new SmpPolish33(this);book=new CommandBook(this);reset=new SmpReset14(this);getServer().getScheduler().runTaskTimer(this,()->{for(Player p:Bukkit.getOnlinePlayers())ranks.refresh(p);},20,20);
 for(Player p:Bukkit.getOnlinePlayers())ranks.apply(p);
 if(!Files.exists(dir().resolve("migration-notes.txt")))saveResource("migration-notes.txt",false);
 AmpSystemChat119.install(this);
 getLogger().info("TPoD-SMP-Core "+getPluginMeta().getVersion()+" aktiv. Datenordner: "+dir());
 }catch(Exception|LinkageError e){getLogger().log(java.util.logging.Level.SEVERE,"SMP-Start abgebrochen, keine Datenverzeichnisse gelöscht.",e);Bukkit.getPluginManager().disablePlugin(this);}}
 @Override public void onDisable(){HeightWarnings46.close(this);AmpSystemChat119.uninstall();if(!baseEnabled)return;if(worldTools35!=null){worldTools35.close();worldTools35=null;}if(holograms35!=null){holograms35.close();holograms35=null;}if(presentation35!=null){presentation35.close();presentation35=null;}if(utilities!=null){utilities.close();utilities=null;}if(modeLabels!=null){modeLabels.close();modeLabels=null;}if(pvp!=null){pvp.close();pvp=null;}if(stream!=null){stream.close();stream=null;}if(vanish!=null){vanish.close();vanish=null;}if(visualizer!=null){visualizer.close();visualizer=null;}for(Player p:Bukkit.getOnlinePlayers())p.closeInventory();BuildToolNpc120.close();Npcs.close();if(nameTags!=null)nameTags.close();if(ranks!=null){for(Player p:Bukkit.getOnlinePlayers())if(ranks.modify.contains(p.getUniqueId()))wg(p,false);ranks.close();}super.onDisable();baseEnabled=false;}
 @Override @org.bukkit.event.EventHandler(priority=org.bukkit.event.EventPriority.NORMAL,ignoreCancelled=true)
 public void onChat(org.bukkit.event.player.AsyncPlayerChatEvent e){
  super.onChat(e);
  if(getConfig().getBoolean("chat.enabled",true))e.setMessage(Style.color(e.getMessage()));
 }
 void installVisualizer(){
 if(Bukkit.getPluginManager().getPlugin("TPoD-SMP-Visualizer")!=null){getLogger().warning("Alte separate Visualizer-JAR entfernen. Die integrierte Auswahlvisualisierung bleibt bis dahin aus.");return;}
 if(!Bukkit.getPluginManager().isPluginEnabled("FastAsyncWorldEdit")&&!Bukkit.getPluginManager().isPluginEnabled("WorldEdit")){getLogger().info("WorldEdit/FAWE fehlt; nur Auswahlvisualisierung deaktiviert.");return;}
 try{visualizer=new Visualizer(this);visualizer.start();}catch(Exception|LinkageError e){if(visualizer!=null){visualizer.close();visualizer=null;}getLogger().warning("Auswahlvisualisierung nicht verfügbar: "+e);}
 }
 static void showModifyTitle(Player p,boolean on){
  p.showTitle(net.kyori.adventure.title.Title.title(Style.text("&aModify"),
    Style.text("&8► "+(on?"&a&oAktiviert":"&c&oDeaktiviert")),
    net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(500),java.time.Duration.ofMillis(2250),java.time.Duration.ofMillis(750))));
 }
 void wg(Player p,boolean on){if(!Bukkit.getPluginManager().isPluginEnabled("WorldGuard"))return;try{var manager=WorldGuard.getInstance().getPlatform().getSessionManager();var local=WorldGuardPlugin.inst().wrapPlayer(p);manager.get(local).setBypassDisabled(!on);try{var f=com.sk89q.worldguard.session.AbstractSessionManager.class.getDeclaredField("bypassCache");f.setAccessible(true);Object cache=f.get(manager);if(cache instanceof com.google.common.cache.Cache<?,?> c)c.invalidateAll();}catch(ReflectiveOperationException|RuntimeException ignored){}manager.resetState(local);manager.get(local).setBypassDisabled(!on);}catch(Exception|LinkageError e){getLogger().warning("WorldGuard-Modify: "+e);}}
 String modeSuffix(Player p){return (vanish==null?"":vanish.suffix(p))+(stream==null?"":stream.suffix(p));}
 boolean tab(Player p,String badge){try{Plugin t=Bukkit.getPluginManager().getPlugin("TAB");Class<?> api=Class.forName("me.neznamy.tab.api.TabAPI",true,t.getClass().getClassLoader());Object instance=api.getMethod("getInstance").invoke(null);Object player=api.getMethod("getPlayer",UUID.class).invoke(instance,p.getUniqueId());if(player==null)return false;Object format=api.getMethod("getTabListFormatManager").invoke(instance);Class<?> tabPlayer=Class.forName("me.neznamy.tab.api.TabPlayer",true,t.getClass().getClassLoader());if(format==null)return false;if(format!=null){var f=Class.forName("me.neznamy.tab.api.tablist.TabListFormatManager",true,t.getClass().getClassLoader());f.getMethod("setPrefix",tabPlayer,String.class).invoke(format,player,Style.color(badge+" "));f.getMethod("setName",tabPlayer,String.class).invoke(format,player,"§f"+p.getName());f.getMethod("setSuffix",tabPlayer,String.class).invoke(format,player,Style.color(modeSuffix(p)));}
 Object sorting=api.getMethod("getSortingManager").invoke(instance);if(sorting!=null){var f=Class.forName("me.neznamy.tab.api.tablist.SortingManager",true,t.getClass().getClassLoader());String team=String.format(Locale.ROOT,"%02d%08x",Ranks.INHABER-ranks.rank(p),p.getEntityId());String current=(String)f.getMethod("getForcedTeamName",tabPlayer).invoke(sorting,player);if(!team.equals(current))f.getMethod("forceTeamName",tabPlayer,String.class).invoke(sorting,player,team);}
 Object header=api.getMethod("getHeaderFooterManager").invoke(instance);if(header!=null){var f=Class.forName("me.neznamy.tab.api.tablist.HeaderFooterManager",true,t.getClass().getClassLoader());f.getMethod("setHeaderAndFooter",tabPlayer,String.class,String.class).invoke(header,player,Style.color(Presentation105.header(this,p)),Style.color(Presentation105.footer(this,p)));}

 return true;}catch(Exception|LinkageError e){return false;}}
 static String tabWorldColor(String name){return "Infuse".equals(name)?"&d":Presentation105.worldColor(name);}
 static String survivalLabel(){return Bukkit.getPluginManager().isPluginEnabled("TPoD-Infuse")?"Infuse":"Survival";}
 @Override public boolean onCommand(CommandSender s,Command cmd,String label,String[] a){String n=cmd.getName().toLowerCase(Locale.ROOT);if(ranks==null)return true;if(n.equals("playsit")||!ranks.commandAllowed(s,n)||Set.of("adminweltreset","adminkits").contains(n)&&!ranks.admin(s))return no(s);try{
 if(n.equals("invsee")&&s instanceof Player owner&&ranks.rank(owner)==Ranks.INHABER&&a.length==1)return OwnerInventory43.open(this,owner,a[0]);
 if(SmpWorldTools35.SETTINGS.contains(n)&&s instanceof Player p&&SmpWorldTools35.build(p))return worldTools35.worldSetting(s,n,a);
 if(Set.of("spawn","lobby","survival","bau-welt","rang","discord","sit","sun","clear","storm","night","day").contains(n)&&a.length!=0){CommandMessages106.usage(s,"/"+n);return true;}
 if(n.equals("chatclear"))return SmpChat36.clear(this,s,a);
 if(SmpUtilities34.COMMANDS.contains(n))return utilities.command(s,n,a);
 if(n.equals("discord")){s.sendMessage(Style.text("&8► &bDiscord &8» &b"+DISCORD).clickEvent(net.kyori.adventure.text.event.ClickEvent.openUrl(DISCORD)));return true;}
 if(n.equals("adminworlds"))return launch.command(s,a);
 if(n.equals("adminweltreset"))return snapshots.command(s,a);
 if(n.equals("adminkits"))return pvp.resetCommand(s,a);
 if(n.equals("pvp"))return s instanceof Player player&&a.length==0?pvp.join(player):true;
 if(n.equals("pvpkits")){if(s instanceof Player player&&a.length==0)pvp.menu(player);return true;}
 if(n.equals("ec")&&s instanceof Player player){if(!launch.survival(player.getWorld())){msg(s,"&cDie Enderchest ist nur in der Survival-Welt verfügbar.");return true;}if(a.length>0&&!ranks.admin(s))return no(s);}
 if(n.equals("befehle"))return book.command(s,a);
 if(n.equals("adminrest"))return reset.command(s,a);
 if(n.equals("vanish")){boolean result=vanish.command(s,a);if(modeLabels!=null)modeLabels.tick();return result;}
 if(Set.of("gm3","gm","gamemode").contains(n))return worldTools35.gm(s,n,a);
 if(n.equals("bauhelfer")){if(s instanceof Player p&&BuildToolNpc120.allowed(p)&&a.length==0){BuildTools121.open(p,0);return true;}return no(s);}
 if(n.equals("head"))return worldTools35.head(s,a);
 if(Streamer.COMMANDS.contains(n)){boolean result=stream.command(s,n,a);if(vanish!=null)vanish.reconcile();if(modeLabels!=null)modeLabels.tick();return result;}
 if(n.equals("rang")){msg(s,"&bDein Rang &8» "+ranks.label(ranks.rank(s)));return true;}
 if(n.equals("adminrang")){if(a.length==2)ranks.assign(s,a[0],a[1]);else if(a.length==1&&s instanceof Player p){OfflinePlayer target=known(a[0]);if(target==null)throw new IllegalArgumentException("Unbekannter Spieler.");dialogs.rank(p,target);}else CommandMessages106.usage(s,"/adminrang <Spieler> [Rang]");return true;}
 if(n.equals("smpmigration")){if(a.length==1&&a[0].equalsIgnoreCase("luckperms"))ranks.importLp(s);else if(a.length>=1&&a[0].equalsIgnoreCase("advancedban"))punish.importAdvancedBan(s,a.length==2&&a[1].equalsIgnoreCase("confirm"));else msg(s,"&e/smpmigration luckperms | advancedban [confirm]");return true;}
 if(n.equals("adminnpc")){Npcs.command(s,a);return true;}
 if(maintenance.commands.contains(n)){maintenance.command(s,n,a);return true;}
 if(reports.commands.contains(n))return reports.command(s,n,a);
 if(punish.commands.contains(n)){punish.command(s,n,a);return true;}
 if(s instanceof Player p){
 if(Set.of("spawn","lobby","survival","bau-welt").contains(n)){String key=switch(n){case "survival"->"survival";case "bau-welt"->"build";default->"lobby";};String w=getConfig().getString("worlds."+key,switch(key){case "build"->"Bau-Welt";case "survival"->"world";default->"Lobby";});Presentation105.teleport(this,p,n.equals("survival")&&reset!=null&&reset.useFreshSurvivalSpawn()&&Bukkit.getWorld(w)!=null?Bukkit.getWorld(w).getSpawnLocation():getMultiverseSpawn(w),"&e&l►","&7&oZu "+(n.equals("survival")&&Bukkit.getPluginManager().isPluginEnabled("TPoD-Infuse")?"Infuse":Presentation105.worldName(this,w))+" teleportiert...",.7f);return true;}
 if(n.equals("modify")){if(a.length!=0){msg(p,"&cNutze: &7/modify");return true;}boolean on=!ranks.modify.remove(p.getUniqueId());if(on){ranks.modify.add(p.getUniqueId());if(this.pvp!=null)this.pvp.clearCombat(p.getUniqueId());}ranks.apply(p);wg(p,on);if(!on)mode(p);showModifyTitle(p,on);return true;}
 if(home.commands.contains(n))return home.command(p,n,a);
 if(travel.commands.contains(n))return travel.command(p,n,a);
 }
 return super.onCommand(s,cmd,label,a);
 }catch(Exception e){String m=e.getMessage();if(e instanceof NumberFormatException)CommandMessages106.usage(s,cmd.getUsage().isBlank()?"/"+n:cmd.getUsage());else if(m!=null&&m.startsWith("/"))CommandMessages106.usage(s,m);else msg(s,"&c"+(m==null?"Aktion fehlgeschlagen.":m));if(!(e instanceof IllegalArgumentException)&&!(e instanceof IllegalStateException)&&(n.equals("adminmotd")||n.equals("adminrang")||punish.commands.contains(n)||reports.commands.contains(n)))getLogger().log(java.util.logging.Level.WARNING,n+": "+e.getMessage(),e);else getLogger().fine(n+": "+e);return true;}}
 @Override public List<String> onTabComplete(CommandSender s,Command c,String l,String[] a){String n=c.getName();if(SmpWorldTools35.SETTINGS.contains(n)&&s instanceof Player p&&SmpWorldTools35.build(p))return worldTools35.worldTabs(s,n,a);if(SmpUtilities34.COMMANDS.contains(n))return List.of();if(n.equals("gm3"))return List.of();if(Set.of("gm","gamemode").contains(n))return worldTools35.gmTabs(s,a);if(n.equals("bauhelfer"))return List.of();if(n.equals("head"))return s instanceof Player p&&SmpWorldTools35.build(p)&&a.length==1?Bukkit.getOnlinePlayers().stream().filter(x->!vanish.hidden(s,x)).map(Player::getName).filter(x->x.toLowerCase(Locale.ROOT).startsWith(a[0].toLowerCase(Locale.ROOT))).toList():List.of();if(n.equals("vanish")||n.equals("befehle")||n.equals("pvp")||n.equals("pvpkits"))return List.of();if(n.equals("adminweltreset"))return ranks!=null&&ranks.admin(s)?snapshots.tabs(a):List.of();if(n.equals("adminkits"))return ranks!=null&&ranks.admin(s)?pvp.resetTabs(s,a):List.of();if(n.equals("adminworlds"))return ranks!=null&&ranks.admin(s)?launch.worldTabs(a):List.of();if(Streamer.COMMANDS.contains(n))return stream==null?List.of():stream.tabs(s,n,a);if(ranks==null||!ranks.commandAllowed(s,n))return List.of();List<String> v=null;if(n.equals("adminrest"))return a.length==1?List.of("confirm","cancel").stream().filter(x->x.startsWith(a[0].toLowerCase(Locale.ROOT))).toList():List.of();if(n.equals("adminrang"))v=a.length==2?Ranks.NAMES:Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();if(n.equals("adminnpc"))v=Npcs.complete(a);if(n.equals("smpmigration"))v=a.length==1?List.of("luckperms","advancedban"):List.of("confirm");if(n.equals("adminmotd"))v=List.of("1","2");if(Set.of("wartungsarbeiten","adminserverneustart").contains(n))v=List.of("open","close","status");if(n.equals("adminwhitelist"))v=a.length==1?List.of("add","remove","list"):Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();if(travel.commands.contains(n)&&(!Set.of("tpa","tpahere").contains(n)||a.length!=1))return List.of();if(punish.commands.contains(n)||travel.commands.contains(n)||reports.commands.contains(n))v=Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();if(s instanceof Player p&&home.commands.contains(n))v=a.length==2?List.of("confirm"):home.names(p);if(v==null)return super.onTabComplete(s,c,l,a);String prefix=a.length==0?"":a[a.length-1].toLowerCase(Locale.ROOT);return v.stream().filter(x->(vanish==null||!vanish.hiddenName(s,x))&&x.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();}
 // The inherited right-click shoulder-sit handler is deliberately disabled in SMP.
 @Override public void onPlayerRightClick(PlayerInteractEntityEvent e){}
 @EventHandler(priority=EventPriority.HIGHEST) public void first(PlayerJoinEvent e){Player p=e.getPlayer();wg(p,false);if(!p.hasPlayedBefore())Bukkit.getScheduler().runTaskLater(this,()->{if(p.isOnline())p.performCommand("spawn");},1);Bukkit.getScheduler().runTask(this,()->{if(p.isOnline()){mode(p);sendPack(p);p.updateCommands();}});}
 @EventHandler(priority=EventPriority.MONITOR) public void worldMode(PlayerChangedWorldEvent e){mode(e.getPlayer());wg(e.getPlayer(),ranks.modify.contains(e.getPlayer().getUniqueId()));}
 void mode(Player p){if(p.getGameMode()==GameMode.SPECTATOR&&ranks.rank(p)>=Ranks.MODERATOR)return;if(p.getWorld().getName().equalsIgnoreCase(getConfig().getString("worlds.build","Bau-Welt")))p.setGameMode(GameMode.CREATIVE);else if(!ranks.admin(p)||!ranks.modify.contains(p.getUniqueId()))p.setGameMode(GameMode.SURVIVAL);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void gameMode(PlayerGameModeChangeEvent e){Player p=e.getPlayer();if(ranks.admin(p)||SmpWorldTools35.build(p))return;if(e.getNewGameMode()==GameMode.SPECTATOR){if(ranks.rank(p)<Ranks.MODERATOR||pvp!=null&&pvp.fighting(p.getUniqueId()))e.setCancelled(true);return;}if(e.getNewGameMode()!=(SmpPolish33.build(this,p)?GameMode.CREATIVE:GameMode.SURVIVAL))e.setCancelled(true);}
 @EventHandler public void leave(PlayerQuitEvent e){wg(e.getPlayer(),false);jumps.remove(e.getPlayer().getUniqueId());packFallback.remove(e.getPlayer().getUniqueId());packRequests.remove(e.getPlayer().getUniqueId());packLoaded.remove(e.getPlayer().getUniqueId());if(dialogs!=null)dialogs.pending.remove(e.getPlayer().getUniqueId());}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void pad(PlayerMoveEvent e){Player p=e.getPlayer();if(e.getTo()==null||!p.getWorld().getName().equalsIgnoreCase(getConfig().getString("worlds.lobby","Lobby")))return;var b=e.getTo().getBlock();if(b.getType()!=Material.LIGHT_WEIGHTED_PRESSURE_PLATE||b.getRelative(0,-1,0).getType()!=Material.GOLD_BLOCK)return;long now=System.currentTimeMillis();if(jumps.getOrDefault(p.getUniqueId(),0L)>now)return;jumps.put(p.getUniqueId(),now+1800);Vector v=p.getLocation().getDirection().setY(0).normalize().multiply(1.7).setY(1.0);p.setFallDistance(0);p.setVelocity(v);p.playSound(p.getLocation(),Sound.ENTITY_ENDER_DRAGON_FLAP,1,1.3f);}
 @EventHandler(ignoreCancelled=true) public void fall(EntityDamageEvent e){if(e.getEntity() instanceof Player p&&e.getCause()==EntityDamageEvent.DamageCause.FALL&&p.getWorld().getName().equalsIgnoreCase(getConfig().getString("worlds.lobby","Lobby")))e.setCancelled(true);}
 // Fixed pack identity avoids duplicate requests and identifies failures for this exact ZIP.
 static final UUID PACK_ID=UUID.nameUUIDFromBytes(("TPoD-SMP:"+PackVersion.SHA1).getBytes(java.nio.charset.StandardCharsets.UTF_8));
 final Set<UUID> packRequests=ConcurrentHashMap.newKeySet(),packLoaded=ConcurrentHashMap.newKeySet();
 boolean javaPack(Player p){return !bedrock(p.getUniqueId())&&(packLoaded.contains(p.getUniqueId())||getConfig().getBoolean("resource-pack.assume-installed",false));}
 static final String PACK_URL="https://raw.githubusercontent.com/MaxZwo/TPoD-SMP-Core/40f994e8f626973d27652924cb38ae7c1efab8c5/resourcepack/TPoD-SMP-Ressourcenpaket-1.14.zip";
 final Set<UUID> packFallback=ConcurrentHashMap.newKeySet();
 void sendPack(Player p){
  if(!p.isOnline()||bedrock(p.getUniqueId()))return;
  var server=Bukkit.getServerResourcePack();
  if(server!=null&&!server.getUrl().isBlank()){
   if(PackVersion.SHA1.equalsIgnoreCase(server.getHash()))return;
   if(!server.getUrl().toLowerCase(Locale.ROOT).contains("tpod-smp-ressourcenpaket")&&!"644d18d5e1156547e651792cca36e3a8edcaaf1a".equalsIgnoreCase(server.getHash())){
    getLogger().warning("Abweichendes Serverpaket: resource-pack und resource-pack-sha1 in server.properties prüfen.");
    return;
   }
   fallback(p);return;
  }
  String url=getConfig().getString("resource-pack.url","").trim();
  String sha=getConfig().getString("resource-pack.sha1","").trim();
  if(url.isBlank()||url.equals(PACK_URL)||!PackVersion.SHA1.equalsIgnoreCase(sha)){fallback(p);return;}
  if(packRequests.add(p.getUniqueId()))offer(p,url);
 }
 void fallback(Player p){
  if(!p.isOnline()||bedrock(p.getUniqueId())||packLoaded.contains(p.getUniqueId())||!packFallback.add(p.getUniqueId()))return;
  offer(p,PACK_URL);
 }
 void offer(Player p,String url){
  try{
   var uri=java.net.URI.create(url);
   if(uri.getHost()==null||!Set.of("http","https").contains(uri.getScheme()))throw new IllegalArgumentException("Direkte ZIP-URL erforderlich");
   p.addResourcePack(PACK_ID,url,java.util.HexFormat.of().parseHex(PackVersion.SHA1),"TPoD SMP Ressourcenpaket",getConfig().getBoolean("resource-pack.required",false));
  }catch(Exception ex){
   if(!url.equals(PACK_URL))fallback(p);
   else getLogger().warning("Ressourcenpaket konnte nicht angeboten werden: "+ex.getMessage());
  }
 }
 @EventHandler public void pack(PlayerResourcePackStatusEvent e){var serverPack=Bukkit.getServerResourcePack();boolean fromServer=serverPack!=null&&serverPack.getId().equals(e.getID());if(!PACK_ID.equals(e.getID())&&!fromServer)return;if(fromServer&&!PackVersion.SHA1.equalsIgnoreCase(serverPack.getHash())){if(e.getStatus()!=PlayerResourcePackStatusEvent.Status.ACCEPTED)getLogger().warning("Server-Ressourcenpaket: "+e.getStatus()+"; SHA1 entspricht nicht SMP-Pack "+PackVersion.VERSION+".");return;}switch(e.getStatus()){
 case SUCCESSFULLY_LOADED->{packLoaded.add(e.getPlayer().getUniqueId());getLogger().info("SMP-Ressourcenpaket "+PackVersion.VERSION+" geladen: "+e.getPlayer().getName());}
 case ACCEPTED,DOWNLOADED->{}
 case FAILED_DOWNLOAD,INVALID_URL->{
  Player player=e.getPlayer();
  if(packLoaded.contains(player.getUniqueId()))return;
  if(!packFallback.contains(player.getUniqueId()))Bukkit.getScheduler().runTask(this,()->fallback(player));
  else if(!fromServer)getLogger().warning("SMP-Ressourcenpaket "+PackVersion.VERSION+": GitHub-Download fehlgeschlagen für "+player.getName());
 }
 default->{packLoaded.remove(e.getPlayer().getUniqueId());getLogger().warning("SMP-Ressourcenpaket "+PackVersion.VERSION+": "+e.getPlayer().getName()+" – "+e.getStatus()+" (direkte ZIP-URL und SHA1 prüfen)");}}
 if(presentation35!=null)presentation35.update(e.getPlayer());else ranks.refresh(e.getPlayer());}
}






