package de.maxzwo.tpodsmp;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.object.ObjectContents;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.scoreboard.Team.Option;
import org.bukkit.scoreboard.Team.OptionStatus;

final class SmpPolish33 implements Listener {
   final SmpCore core;

   SmpPolish33(SmpCore c) {
      this.core = c;
      Bukkit.getPluginManager().registerEvents(this, c);

      for (World w : Bukkit.getWorlds()) {
         this.world(w);
      }

      for (Player p : Bukkit.getOnlinePlayers()) {
         p.setCollidable(false);
      }

      Bukkit.getScheduler().runTaskTimer(c, this::collision, 1L, 20L);
   }

   static boolean mod(SmpCore c, CommandSender s) {
      return c.ranks.rank(s) >= 6;
   }

   static boolean build(SmpCore c, Player p) {
      return p.getWorld().getName().equalsIgnoreCase(c.getConfig().getString("worlds.build", "Bau-Welt"));
   }

   static boolean spectator(SmpCore c, CommandSender s, String name, String[] a) {
      if (s instanceof Player p && mod(c, s)) {
         GameMode normal = build(c, p) ? GameMode.CREATIVE : GameMode.SURVIVAL;
         GameMode next;
         if (name.equals("gm3") && a.length == 0) {
            next = p.getGameMode() == GameMode.SPECTATOR ? normal : GameMode.SPECTATOR;
         } else if (name.equals("gm") && a.length == 1 && Set.of("3", "spectator").contains(a[0].toLowerCase(Locale.ROOT))) {
            next = GameMode.SPECTATOR;
         } else {
            if (!name.equals("gm")
               || a.length != 1
               || !(normal == GameMode.CREATIVE ? Set.of("1", "creative") : Set.of("0", "survival")).contains(a[0].toLowerCase(Locale.ROOT))) {
               SmpCore.msg(s, "&cNutze: &7/gm3 &8| &7/gm 3 &8| &7/gm " + (normal == GameMode.CREATIVE ? "1" : "0"));
               return true;
            }

            next = normal;
         }

         if (c.pvp != null && c.pvp.blocked(p)) {
            return true;
         }

         p.setGameMode(next);
         if (p.getGameMode() == next) {
            p.sendActionBar(
               Style.text("&eSpielmodus &8» &a" + (next == GameMode.SPECTATOR ? "Zuschauer" : (next == GameMode.CREATIVE ? "Kreativ" : "Überleben")))
            );
         }

         return true;
      } else {
         return SmpCore.no(s);
      }
   }

   static boolean staffRank(int rank) {
      return rank >= 6;
   }

   static boolean seeVanish(Vanish v, CommandSender s) {
      return v.core.ranks.rank(s) >= 6 && !(s instanceof Player p && v.core.stream != null && v.core.stream.active(p));
   }

   static String indicator(Vanish v, Player p) {
      return v.core.javaPack(p) && v.core.getConfig().getBoolean("vanish.pack-icon", true) ? "&f\ue326" : "&8&lVANISH";
   }

   static String indicator(Streamer v, Player p) {
      return v.core.javaPack(p) ? "&f\ue327" : "&sSTREAMING";
   }

   static Component itemIcon(Material mat) {
      return ((ObjectComponent)((ObjectComponent)Component.object(
                  ObjectContents.sprite(Key.key("minecraft:items"), Key.key("minecraft:item/" + mat.getKey().getKey()))
               )
               .color(NamedTextColor.WHITE))
            .decoration(TextDecoration.BOLD, false))
         .decoration(TextDecoration.ITALIC, false);
   }

   void world(World w) {
      w.setGameRule(GameRules.SHOW_ADVANCEMENT_MESSAGES, false);
   }

   @EventHandler
   public void load(WorldLoadEvent e) {
      this.world(e.getWorld());
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void advancement(PlayerAdvancementDoneEvent e) {
      e.message(null);
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void joined(PlayerJoinEvent e) {
      e.getPlayer().setCollidable(false);
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void changed(PlayerChangedWorldEvent e) {
      e.getPlayer().setCollidable(false);
   }

   void collision() {
      Set<Scoreboard> boards = Collections.newSetFromMap(new IdentityHashMap<>());

      for (Player p : Bukkit.getOnlinePlayers()) {
         if (p.isCollidable()) {
            p.setCollidable(false);
         }

         boards.add(p.getScoreboard());
      }

      for (Scoreboard board : boards) {
         for (Team team : board.getTeams()) {
            if (team.getEntries().stream().anyMatch(x -> Bukkit.getPlayerExact(x) != null) && team.getOption(Option.COLLISION_RULE) != OptionStatus.NEVER) {
               team.setOption(Option.COLLISION_RULE, OptionStatus.NEVER);
            }
         }
      }
   }
}
