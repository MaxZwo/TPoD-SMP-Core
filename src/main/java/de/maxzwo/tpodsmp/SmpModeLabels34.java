package de.maxzwo.tpodsmp;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;
import org.bukkit.scheduler.BukkitTask;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
final class SmpModeLabels34 {
 static final String OBJECTIVE="tpod_mode35";
 final SmpCore core;final BukkitTask task;
 final Map<Scoreboard,Set<String>> boards=new WeakHashMap<>();
 final Map<Scoreboard,Map<String,Component>> cache=new WeakHashMap<>();
 SmpModeLabels34(SmpCore c){core=c;task=Bukkit.getScheduler().runTaskTimer(c,this::tick,2,10);}
 static void streamRefresh(Streamer s){for(UUID id:List.copyOf(s.active)){Player p=Bukkit.getPlayer(id);if(p==null){s.active.remove(id);s.removeLabel(id);}else if(!s.allowed(p)||s.core.vanish.active(p))s.set(p,false,false);}}
 // Retained only as a binary compatibility method; no passenger packets are sent.
 static ClientboundSetPassengersPacket virtualPacket(int vehicle,int[] passengers){var b=new FriendlyByteBuf(Unpooled.buffer());try{b.writeVarInt(vehicle);b.writeVarIntArray(passengers);return ClientboundSetPassengersPacket.STREAM_CODEC.decode(b);}finally{b.release();}}
 static String labelText(SmpCore c,Player p){boolean pack=c.ranks.sharedGlyphs();return c.ranks.badge(p,pack)+" &f"+p.getName()+"\n"+SmpPresentation35.mode(c,p,pack).trim();}
 static Component status(SmpCore c,Player p,boolean pack){return SmpPresentation35.straight(Style.text(SmpPresentation35.mode(c,p,pack).trim()));}
 void tick(){
  Set<Scoreboard> live=Collections.newSetFromMap(new IdentityHashMap<>());var mgr=Bukkit.getScoreboardManager();if(mgr!=null)live.add(mgr.getMainScoreboard());for(Player v:Bukkit.getOnlinePlayers())live.add(v.getScoreboard());
  Map<String,Component> modes=new HashMap<>();boolean pack=core.ranks.sharedGlyphs();
  for(Player p:Bukkit.getOnlinePlayers())if(core.vanish.active(p)||core.stream.active(p))modes.put(p.getName(),status(core,p,pack));
  for(Scoreboard board:List.copyOf(boards.keySet()))if(!live.contains(board)||modes.isEmpty())clear(board);
  if(modes.isEmpty())return;
  for(Scoreboard board:live){
   Objective existing=board.getObjective(DisplaySlot.BELOW_NAME);
   if(existing!=null&&!OBJECTIVE.equals(existing.getName()))continue; // do not overwrite another plugin
   Objective o=board.getObjective(OBJECTIVE);if(o==null){o=board.registerNewObjective(OBJECTIVE,Criteria.DUMMY,Component.empty());o.numberFormat(NumberFormat.blank());}
   if(o.getDisplaySlot()!=DisplaySlot.BELOW_NAME)o.setDisplaySlot(DisplaySlot.BELOW_NAME);
   var known=boards.computeIfAbsent(board,b->new HashSet<>());var previous=cache.computeIfAbsent(board,b->new HashMap<>());
   for(String n:List.copyOf(known))if(!modes.containsKey(n)){o.getScore(n).resetScore();known.remove(n);previous.remove(n);}
   for(var e:modes.entrySet())if(!Objects.equals(previous.get(e.getKey()),e.getValue())){Score score=o.getScore(e.getKey());score.setScore(0);score.numberFormat(NumberFormat.fixed(e.getValue()));known.add(e.getKey());previous.put(e.getKey(),e.getValue());}
  }
 }
 void clear(Scoreboard board){Objective o=board.getObjective(OBJECTIVE);if(o!=null)o.unregister();boards.remove(board);cache.remove(board);}
 void remove(UUID id){Player p=Bukkit.getPlayer(id);if(p==null)return;for(Scoreboard board:List.copyOf(boards.keySet())){Objective o=board.getObjective(OBJECTIVE);if(o!=null)o.getScore(p.getName()).resetScore();boards.get(board).remove(p.getName());cache.get(board).remove(p.getName());}}
 void close(){task.cancel();for(Scoreboard board:List.copyOf(boards.keySet()))clear(board);}
}
