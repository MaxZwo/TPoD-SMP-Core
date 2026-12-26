package de.maxzwo.tpodsmp;

import java.nio.file.*;
import java.util.*;
import java.io.*;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import de.maxzwo.tpodcore.WorldSnapshotStore458;
import de.maxzwo.tpodcore.WorldPaths574;

/** Uses the same checked, transactional snapshot store as the main Core, but only SMP's two arena/lobby dimensions. */
final class SmpSnapshots29 {
 final SmpCore core;final Path root,settings,store;
 final Properties config;
 SmpSnapshots29(SmpCore c)throws IOException{
  core=c;root=Bukkit.getWorldContainer().toPath().toRealPath();
  store=c.dir().toAbsolutePath().normalize().resolve("world-reset");settings=store.resolve("settings.properties");
  config=WorldSnapshotStore458.properties(settings);
 }
 String name(String key){return core.getConfig().getString("worlds."+key,key.equals("lobby")?"Lobby":"pvp");}
 Path resolve(String key)throws IOException{return WorldPaths574.resolve(root,name(key));}
 Path snapshot(String key,Path world){return store.resolve("snapshots").resolve(key+(WorldPaths574.dimension(world)?".paper26":""));}
 boolean enabled(String k){return Boolean.parseBoolean(config.getProperty(k+".enabled","true"));}
 boolean capture(String k){return Boolean.parseBoolean(config.getProperty(k+".save","false"));}
 void beforeWorlds()throws IOException {
  Properties server=WorldSnapshotStore458.properties(root.resolve("server.properties"));
  Path base=root.resolve(server.getProperty("level-name","world")).normalize();
  for(String key:List.of("lobby","pvp")){
   Path w=resolve(key);if(w==null){core.getLogger().info("Weltvorlage "+name(key)+": Welt fehlt noch; wird beim nächsten vollständigen Start geprüft.");continue;}
   // Never snapshot the shared primary save or its own player storage.
   if(w.equals(base)||w.equals(base.resolve("dimensions/minecraft/overworld"))||w.equals(base.resolve("dimensions/minecraft/the_nether"))||w.equals(base.resolve("dimensions/minecraft/the_end"))){core.getLogger().warning("Weltvorlage "+name(key)+" übersprungen (Hauptwelt / Survival-Speicher).");continue;}
   if(Bukkit.getWorlds().stream().anyMatch(x->x.getWorldFolder().toPath().toAbsolutePath().normalize().equals(w)))throw new IOException("Welt bereits geladen: "+w);
   WorldSnapshotStore458.recoverIfNeeded(w);
   Path s=snapshot(key,w);WorldSnapshotStore458.recoverSnapshot(s);
   if(!enabled(key)&&!capture(key))continue;
   if(Files.exists(s)&&!WorldSnapshotStore458.exists(s))throw new IOException("Unvollständige Weltvorlage: "+s);
   if(capture(key)||!WorldSnapshotStore458.exists(s)){
    WorldSnapshotStore458.capture(w,s);config.setProperty(key+".save","false");config.setProperty(key+".saved-at",java.time.Instant.now().toString());WorldSnapshotStore458.properties(settings,config);core.getLogger().info("Weltvorlage "+name(key)+" gespeichert: "+s);
   }else{WorldSnapshotStore458.restore(w,s);core.getLogger().info("Weltvorlage "+name(key)+" wiederhergestellt.");}
  }
 }
 boolean command(CommandSender s,String[] a)throws IOException{
  if(!core.ranks.admin(s))return SmpCore.no(s);
  if(a.length==0||(a.length==1&&a[0].equalsIgnoreCase("status"))){
   for(String k:List.of("lobby","pvp"))SmpCore.msg(s,"&e"+name(k)+" &8» "+(enabled(k)?"&aAktiv":"&cDeaktiviert")+" &7| "+(capture(k)?"Speicherung vorgemerkt":config.getProperty(k+".saved-at","noch keine Vorlage")));
   SmpCore.msg(s,"&7/adminweltreset speichern|aktivieren|deaktivieren|abbrechen Lobby|pvp|alle");return true;
  }
  if(a.length!=2||!Set.of("speichern","aktivieren","deaktivieren","abbrechen").contains(a[0].toLowerCase(Locale.ROOT))){SmpCore.msg(s,"&c/adminweltreset status|speichern|aktivieren|deaktivieren|abbrechen Lobby|pvp|alle");return true;}
  List<String> keys=new ArrayList<>();for(String k:List.of("lobby","pvp"))if(a[1].equalsIgnoreCase("alle")||a[1].equalsIgnoreCase(k)||a[1].equalsIgnoreCase(name(k))||k.equals("lobby")&&a[1].equalsIgnoreCase("spawn"))keys.add(k);
  if(keys.isEmpty()){SmpCore.msg(s,"&cNur Spawn und PvP können gespeichert werden.");return true;}
  for(String k:keys)switch(a[0].toLowerCase(Locale.ROOT)){case "speichern"->config.setProperty(k+".save","true");case "abbrechen"->config.setProperty(k+".save","false");case "aktivieren"->config.setProperty(k+".enabled","true");case "deaktivieren"->config.setProperty(k+".enabled","false");}
  WorldSnapshotStore458.properties(settings,config);SmpCore.msg(s,"&aWeltvorlagen-Einstellung gespeichert. Wirksam beim nächsten vollständigen Neustart.");return true;
 }
 List<String> tabs(String[] a){return a.length==1?List.of("status","speichern","aktivieren","deaktivieren","abbrechen"):a.length==2?List.of("Lobby","pvp","alle"):List.of();}
}
