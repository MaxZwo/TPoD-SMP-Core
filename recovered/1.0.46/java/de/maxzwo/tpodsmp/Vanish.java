package de.maxzwo.tpodsmp;

import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;
import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.TabCompleteEvent;
import org.bukkit.metadata.FixedMetadataValue;

final class Vanish implements Listener {
   final SmpCore core;
   final Map<UUID, String> active = new ConcurrentHashMap<>();
   final Map<UUID, Boolean> glow = new HashMap<>();
   final Map<UUID, TextDisplay> labels = new HashMap<>();
   static final Set<String> COMMANDS = Set.of("vanish", "v");
   static final Set<String> TARGET_COMMANDS = Set.of("tpa", "tpahere", "msg", "tell", "w", "minecraft:msg", "playsit", "report", "profile", "profil");

   Vanish(SmpCore var1) {
      this.core = var1;
   }

   static boolean staffRank(int var0) {
      return SmpPolish33.staffRank(var0);
   }

   static boolean seeRank(int var0) {
      return var0 >= 6;
   }

   boolean canSeeVanish(CommandSender var1) {
      return SmpPolish33.seeVanish(this, var1);
   }

   boolean staff(CommandSender var1) {
      return staffRank(this.core.ranks.rank(var1));
   }

   boolean active(Player var1) {
      return var1 != null && this.active.containsKey(var1.getUniqueId());
   }

   boolean hidden(CommandSender var1, Player var2) {
      return var2 != null && this.active(var2) && var1 instanceof Player var3 && !var3.getUniqueId().equals(var2.getUniqueId()) && !this.canSeeVanish(var3);
   }

   boolean conflict() {
      return Bukkit.getPluginManager().isPluginEnabled("Vanishpp");
   }

   String indicator(Player var1) {
      return SmpPolish33.indicator(this, var1);
   }

   String suffix(Player var1) {
      return this.active(var1) ? " &r" + this.indicator(var1) + "&r" : "";
   }

   int visibleCount(CommandSender var1) {
      return (int)Bukkit.getOnlinePlayers().stream().filter(var2 -> !this.hidden(var1, var2)).count();
   }

   void start() {
      Bukkit.getPluginManager().registerEvents(this, this.core);
      Bukkit.getScheduler().runTaskTimer(this.core, this::reconcile, 5L, 5L);
      if (this.conflict()) {
         this.core.getLogger().warning("Vanish++ ist noch aktiv. Alte Vanishpp-JAR herausnehmen, damit /vanish vom SMP-Core gesteuert wird.");
      } else {
         this.core.getLogger().info("Integrierter Vanish: Benutzung und Sichtbarkeit ab Moderator.");
      }
   }

   boolean command(CommandSender var1, String[] var2) {
      if (!(var1 instanceof Player var3 && this.staff(var1))) {
         return SmpCore.no(var1);
      } else if (var2.length != 0) {
         SmpCore.msg(var1, "&cNutze: &7/vanish");
         return true;
      } else if (this.core.stream != null && this.core.stream.active(var3)) {
         SmpCore.msg(var1, "&cDu bist aktuell im &sStreamermode &cdu kannst den &9Vanish &cnicht aktivieren.");
         return true;
      } else if (this.conflict()) {
         SmpCore.msg(var1, "&cVanish++ ist noch aktiv. Bitte zuerst die alte JAR herausnehmen.");
         return true;
      } else {
         this.set(var3, !this.active(var3), true);
         return true;
      }
   }

   void set(Player var1, boolean var2, boolean var3) {
      if (!var2 || this.staff(var1) && !this.conflict() && (this.core.stream == null || !this.core.stream.active(var1))) {
         if (var2 != this.active(var1)) {
            UUID var4 = var1.getUniqueId();
            if (var2) {
               this.active.put(var4, var1.getName());
               this.glow.put(var4, var1.isGlowing());
               var1.setMetadata("vanished", new FixedMetadataValue(this.core, true));
               var1.setGlowing(false);

               for (Entity var6 : var1.getNearbyEntities(64.0, 64.0, 64.0)) {
                  if (var6 instanceof Mob var7 && var1.equals(var7.getTarget())) {
                     var7.setTarget(null);
                  }
               }

               if (this.core.travel != null) {
                  this.core.travel.requests.values().removeIf(var1x -> var1x.from().equals(var4) || var1x.to().equals(var4));
               }
            } else {
               this.active.remove(var4);
               var1.removeMetadata("vanished", this.core);
               if (Boolean.TRUE.equals(this.glow.remove(var4))) {
                  var1.setGlowing(true);
               }

               this.removeLabel(var4);

               for (Player var9 : Bukkit.getOnlinePlayers()) {
                  if (!var9.equals(var1)) {
                     var9.showPlayer(this.core, var1);
                  }
               }
            }

            this.reconcile();
            this.core.ranks.refresh(var1);
            if (var3) {
               var1.showTitle(
                  Title.title(
                     Style.text("&9Vanish"),
                     Style.text("&8► " + (var2 ? "&a&oAktiviert" : "&c&oDeaktiviert")),
                     Times.times(Duration.ofMillis(500L), Duration.ofMillis(2250L), Duration.ofMillis(750L))
                  )
               );
            }
         }
      }
   }

   void removeLabel(UUID var1) {
      TextDisplay var2 = this.labels.remove(var1);
      if (var2 != null) {
         var2.remove();
      }
   }

   void reconcile() {
      for (UUID var2 : List.copyOf(this.active.keySet())) {
         Player var3 = Bukkit.getPlayer(var2);
         if (var3 == null) {
            this.active.remove(var2);
            this.glow.remove(var2);
            this.removeLabel(var2);
         } else if (this.staff(var3) && !this.conflict()) {
            if (var3.isGlowing()) {
               var3.setGlowing(false);
            }

            for (Player var5 : Bukkit.getOnlinePlayers()) {
               if (!var5.equals(var3)) {
                  if (this.hidden(var5, var3)) {
                     var5.hidePlayer(this.core, var3);
                  } else {
                     var5.showPlayer(this.core, var3);
                  }
               }
            }

            this.updateLabel(var3);
         } else {
            this.set(var3, false, false);
         }
      }
   }

   void updateLabel(Player var1) {
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void join(PlayerJoinEvent var1) {
      Player var2 = var1.getPlayer();

      for (UUID var4 : this.active.keySet()) {
         Player var5 = Bukkit.getPlayer(var4);
         if (this.hidden(var2, var5)) {
            var2.hidePlayer(this.core, var5);
         }
      }

      this.reconcile();
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void quit(PlayerQuitEvent var1) {
      Player var2 = var1.getPlayer();
      if (this.active(var2)) {
         var1.quitMessage(null);
         this.active.remove(var2.getUniqueId());
         this.removeLabel(var2.getUniqueId());
         var2.removeMetadata("vanished", this.core);
         if (Boolean.TRUE.equals(this.glow.remove(var2.getUniqueId()))) {
            var2.setGlowing(true);
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void world(PlayerChangedWorldEvent var1) {
      this.reconcile();
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void target(EntityTargetLivingEntityEvent var1) {
      if (var1.getTarget() instanceof Player var2 && this.active(var2)) {
         var1.setCancelled(true);
         var1.setTarget(null);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void targetCommand(PlayerCommandPreprocessEvent var1) {
      String[] var2 = var1.getMessage().substring(1).trim().split("\\s+");
      if (var2.length >= 2) {
         String var3 = var2[0].toLowerCase(Locale.ROOT);
         var3 = var3.substring(var3.lastIndexOf(58) + 1);
         if (TARGET_COMMANDS.contains(var3)) {
            if (this.hidden(var1.getPlayer(), Bukkit.getPlayerExact(var2[1]))) {
               var1.setCancelled(true);
               SmpCore.msg(var1.getPlayer(), "&cDieser Spieler ist nicht online.");
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void chat(AsyncPlayerChatEvent var1) {
      if (this.active(var1.getPlayer())) {
         var1.getRecipients().removeIf(var2 -> this.hidden(var2, var1.getPlayer()));
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void paperChat(AsyncChatEvent var1) {
      if (this.active(var1.getPlayer())) {
         var1.viewers().removeIf(var2 -> var2 instanceof Player var3 && this.hidden(var3, var1.getPlayer()));
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void commands(PlayerCommandSendEvent var1) {
      if (!this.staff(var1.getPlayer())) {
         var1.getCommands().removeIf(var0 -> COMMANDS.contains(var0.substring(var0.lastIndexOf(58) + 1).toLowerCase(Locale.ROOT)));
      }
   }

   boolean hiddenName(CommandSender var1, String var2) {
      return var1 instanceof Player var3 && !this.canSeeVanish(var3)
         ? this.active.values().stream().anyMatch(var2x -> var2x.equalsIgnoreCase(var2) && !var3.getName().equalsIgnoreCase(var2x))
         : false;
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void tab(TabCompleteEvent var1) {
      var1.getCompletions().removeIf(var2 -> this.hiddenName(var1.getSender(), var2));
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void asyncTab(AsyncTabCompleteEvent var1) {
      if (var1.getSender() instanceof Player && !this.canSeeVanish(var1.getSender())) {
         var1.completions(var1.completions().stream().filter(var2 -> !this.hiddenName(var1.getSender(), var2.suggestion())).toList());
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void ping(PaperServerListPingEvent var1) {
      Set var2 = Set.copyOf(this.active.keySet());
      if (!var2.isEmpty()) {
         var1.getListedPlayers().removeIf(var1x -> var2.contains(var1x.id()));
         var1.setNumPlayers(Math.max(0, var1.getNumPlayers() - var2.size()));
      }
   }

   void close() {
      for (UUID var2 : List.copyOf(this.active.keySet())) {
         Player var3 = Bukkit.getPlayer(var2);
         if (var3 != null) {
            this.active.remove(var2);
            var3.removeMetadata("vanished", this.core);
            if (Boolean.TRUE.equals(this.glow.remove(var2))) {
               var3.setGlowing(true);
            }

            for (Player var5 : Bukkit.getOnlinePlayers()) {
               if (!var5.equals(var3)) {
                  var5.showPlayer(this.core, var3);
               }
            }
         }
      }

      for (UUID var7 : List.copyOf(this.labels.keySet())) {
         this.removeLabel(var7);
      }

      this.active.clear();
      this.glow.clear();
      HandlerList.unregisterAll(this);
   }
}
