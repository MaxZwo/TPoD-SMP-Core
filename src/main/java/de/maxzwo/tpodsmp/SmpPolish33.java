package de.maxzwo.tpodsmp;
import java.util.*;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.scoreboard.Team;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

final class SmpPolish33 implements Listener {
 final SmpCore core;
 SmpPolish33(SmpCore c){core=c;Bukkit.getPluginManager().registerEvents(this,c);for(World w:Bukkit.getWorlds())world(w);
  for(Player p:Bukkit.getOnlinePlayers())p.setCollidable(false);
  Bukkit.getScheduler().runTaskTimer(c,this::collision,1,20);
 }
 static boolean mod(SmpCore c,CommandSender s){return c.ranks.rank(s)>=Ranks.MODERATOR;}
 static boolean build(SmpCore c,Player p){return p.getWorld().getName().equalsIgnoreCase(c.getConfig().getString("worlds.build","Bau-Welt"));}
 static boolean spectator(SmpCore c,CommandSender s,String name,String[] a){
  if(!(s instanceof Player p)||!mod(c,s))return SmpCore.no(s);
  GameMode normal=build(c,p)?GameMode.CREATIVE:GameMode.SURVIVAL;GameMode next;
  if(name.equals("gm3")&&a.length==0)next=p.getGameMode()==GameMode.SPECTATOR?normal:GameMode.SPECTATOR;
  else if(name.equals("gm")&&a.length==1&&Set.of("3","spectator").contains(a[0].toLowerCase(Locale.ROOT)))next=GameMode.SPECTATOR;
  else if(name.equals("gm")&&a.length==1&&(normal==GameMode.CREATIVE?Set.of("1","creative"):Set.of("0","survival")).contains(a[0].toLowerCase(Locale.ROOT)))next=normal;
  else{SmpCore.msg(s,"&cNutze: &7/gm3 &8| &7/gm 3 &8| &7/gm "+(normal==GameMode.CREATIVE?"1":"0"));return true;}
  if(c.pvp!=null&&c.pvp.blocked(p))return true;
  p.setGameMode(next);if(p.getGameMode()==next)p.sendActionBar(Style.text("&eSpielmodus &8» &a"+(next==GameMode.SPECTATOR?"Zuschauer":next==GameMode.CREATIVE?"Kreativ":"Überleben")));return true;
 }
 static boolean staffRank(int rank){return rank>=Ranks.MODERATOR;}
 static boolean seeVanish(Vanish v,CommandSender s){return v.core.ranks.rank(s)>=Ranks.MODERATOR&&(!(s instanceof Player p)||v.core.stream==null||!v.core.stream.active(p));}
 static String indicator(Vanish v,Player p){return v.core.javaPack(p)&&v.core.getConfig().getBoolean("vanish.pack-icon",true)?"&f\uE326":"&8&lVANISH";}
 static String indicator(Streamer v,Player p){return v.core.javaPack(p)?"&f\uE327":"&sSTREAMING";}
 static Component itemIcon(Material mat){return Component.object(ObjectContents.sprite(Key.key("minecraft:items"),Key.key("minecraft:item/"+mat.getKey().getKey()))).color(NamedTextColor.WHITE).decoration(TextDecoration.BOLD,false).decoration(TextDecoration.ITALIC,false);}
 void world(World w){w.setGameRule(GameRules.SHOW_ADVANCEMENT_MESSAGES,false);}
 @EventHandler public void load(WorldLoadEvent e){world(e.getWorld());}
 @EventHandler(priority=EventPriority.HIGHEST) public void advancement(PlayerAdvancementDoneEvent e){e.message(null);}
 @EventHandler(priority=EventPriority.MONITOR) public void joined(PlayerJoinEvent e){e.getPlayer().setCollidable(false);}
 @EventHandler(priority=EventPriority.MONITOR) public void changed(PlayerChangedWorldEvent e){e.getPlayer().setCollidable(false);}
 void collision(){
  Set<org.bukkit.scoreboard.Scoreboard> boards=Collections.newSetFromMap(new IdentityHashMap<>());
  for(Player p:Bukkit.getOnlinePlayers()){if(p.isCollidable())p.setCollidable(false);boards.add(p.getScoreboard());}
  // Keep the rank teams intact; only their player-collision option is adjusted.
  for(var board:boards)for(Team team:board.getTeams())if(team.getEntries().stream().anyMatch(x->Bukkit.getPlayerExact(x)!=null)&&team.getOption(Team.Option.COLLISION_RULE)!=Team.OptionStatus.NEVER)team.setOption(Team.Option.COLLISION_RULE,Team.OptionStatus.NEVER);
 }
}
