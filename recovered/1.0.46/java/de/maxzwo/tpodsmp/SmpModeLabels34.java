package de.maxzwo.tpodsmp;

import io.netty.buffer.Unpooled;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

final class SmpModeLabels34 {
   static final String OBJECTIVE = "tpod_mode35";
   final SmpCore core;
   final BukkitTask task;
   final Map<Scoreboard, Set<String>> boards = new WeakHashMap<>();
   final Map<Scoreboard, Map<String, Component>> cache = new WeakHashMap<>();

   SmpModeLabels34(SmpCore c) {
      this.core = c;
      this.task = Bukkit.getScheduler().runTaskTimer(c, this::tick, 2L, 10L);
   }

   static void streamRefresh(Streamer s) {
      for (UUID id : List.copyOf(s.active)) {
         Player p = Bukkit.getPlayer(id);
         if (p == null) {
            s.active.remove(id);
            s.removeLabel(id);
         } else if (!s.allowed(p) || s.core.vanish.active(p)) {
            s.set(p, false, false);
         }
      }
   }

   static ClientboundSetPassengersPacket virtualPacket(int vehicle, int[] passengers) {
      FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());

      try {
         b.writeVarInt(vehicle);
         b.writeVarIntArray(passengers);
         return (ClientboundSetPassengersPacket)ClientboundSetPassengersPacket.STREAM_CODEC.decode(b);
      } finally {
         b.release();
      }
   }

   static String labelText(SmpCore c, Player p) {
      boolean pack = c.ranks.sharedGlyphs();
      return c.ranks.badge(p, pack) + " &f" + p.getName() + "\n" + SmpPresentation35.mode(c, p, pack).trim();
   }

   static Component status(SmpCore c, Player p, boolean pack) {
      return SmpPresentation35.straight(Style.text(SmpPresentation35.mode(c, p, pack).trim()));
   }

   void tick() {
      Set<Scoreboard> live = Collections.newSetFromMap(new IdentityHashMap<>());
      ScoreboardManager mgr = Bukkit.getScoreboardManager();
      if (mgr != null) {
         live.add(mgr.getMainScoreboard());
      }

      for (Player v : Bukkit.getOnlinePlayers()) {
         live.add(v.getScoreboard());
      }

      Map<String, Component> modes = new HashMap<>();
      boolean pack = this.core.ranks.sharedGlyphs();

      for (Player p : Bukkit.getOnlinePlayers()) {
         if (this.core.vanish.active(p) || this.core.stream.active(p)) {
            modes.put(p.getName(), status(this.core, p, pack));
         }
      }

      for (Scoreboard board : List.copyOf(this.boards.keySet())) {
         if (!live.contains(board) || modes.isEmpty()) {
            this.clear(board);
         }
      }

      if (!modes.isEmpty()) {
         for (Scoreboard board : live) {
            Objective existing = board.getObjective(DisplaySlot.BELOW_NAME);
            if (existing == null || "tpod_mode35".equals(existing.getName())) {
               Objective o = board.getObjective("tpod_mode35");
               if (o == null) {
                  o = board.registerNewObjective("tpod_mode35", Criteria.DUMMY, Component.empty());
                  o.numberFormat(NumberFormat.blank());
               }

               if (o.getDisplaySlot() != DisplaySlot.BELOW_NAME) {
                  o.setDisplaySlot(DisplaySlot.BELOW_NAME);
               }

               Set<String> known = this.boards.computeIfAbsent(board, b -> new HashSet<>());
               Map<String, Component> previous = this.cache.computeIfAbsent(board, b -> new HashMap<>());

               for (String n : List.copyOf(known)) {
                  if (!modes.containsKey(n)) {
                     o.getScore(n).resetScore();
                     known.remove(n);
                     previous.remove(n);
                  }
               }

               for (Entry<String, Component> e : modes.entrySet()) {
                  if (!Objects.equals(previous.get(e.getKey()), e.getValue())) {
                     Score score = o.getScore(e.getKey());
                     score.setScore(0);
                     score.numberFormat(NumberFormat.fixed((ComponentLike)e.getValue()));
                     known.add(e.getKey());
                     previous.put(e.getKey(), e.getValue());
                  }
               }
            }
         }
      }
   }

   void clear(Scoreboard board) {
      Objective o = board.getObjective("tpod_mode35");
      if (o != null) {
         o.unregister();
      }

      this.boards.remove(board);
      this.cache.remove(board);
   }

   void remove(UUID id) {
      Player p = Bukkit.getPlayer(id);
      if (p != null) {
         for (Scoreboard board : List.copyOf(this.boards.keySet())) {
            Objective o = board.getObjective("tpod_mode35");
            if (o != null) {
               o.getScore(p.getName()).resetScore();
            }

            this.boards.get(board).remove(p.getName());
            this.cache.get(board).remove(p.getName());
         }
      }
   }

   void close() {
      this.task.cancel();

      for (Scoreboard board : List.copyOf(this.boards.keySet())) {
         this.clear(board);
      }
   }
}
