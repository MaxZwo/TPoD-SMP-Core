package de.maxzwo.tpodsmp;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerLoginEvent.Result;
import org.bukkit.event.server.ServerListPingEvent;

final class Maintenance implements Listener {
   final SmpCore core;
   final Path file;
   final YamlConfiguration data;
   final Set<String> commands = Set.of("wartungsarbeiten", "adminserverneustart", "adminwhitelist", "adminmotd");
   volatile boolean closed;
   volatile int seconds = -1;
   volatile Maintenance.Motd motd;
   static final String HEADER = "&e⭐ &e&lT&b&lP&e&lo&b&lD #FFD700&lNETZWERK &f&o[26.3-26.4.1] &e⭐";

   Maintenance(SmpCore var1) {
      this.core = var1;
      this.file = var1.dir().resolve("maintenance.yml");
      this.data = Store.load(this.file);
      this.closed = this.data.getBoolean("closed");
      this.updateMotd();
      Bukkit.getScheduler().runTaskTimer(var1, () -> {
         if (this.seconds > 0) {
            this.seconds--;
            if (this.seconds == 60) {
               this.closed = true;
               this.save();
            }

            if (this.seconds == 0) {
               this.closed = true;
               this.save();
               this.seconds = -1;

               for (Player var2 : Bukkit.getOnlinePlayers()) {
                  if (!this.allowed(var2)) {
                     var2.kick(Style.text("&cDas Netzwerk startet im Moment neu!\n\n&7&oIn Kürze sollte das Netzwerk wieder online sein."));
                  }
               }
            } else if (announced(this.seconds)) {
               this.announce();
            }
         }
      }, 20L, 20L);
   }

   void updateMotd() {
      this.motd = new Maintenance.Motd(
         ProtocolGate.range(this.data.getString("motd.1", "&e⭐ &e&lT&b&lP&e&lo&b&lD #FFD700&lNETZWERK &f&o[26.3-26.4.1] &e⭐")),
         this.data.getString("motd.2", "&eBauwelt &8» &a&lJetzt live!")
      );
   }

   void save() {
      this.data.set("closed", this.closed);
      Store.save(this.data, this.file);
      this.updateMotd();
   }

   boolean allowed(Player var1) {
      return this.core.ranks.rank(var1) >= 9 || this.data.getStringList("whitelist").contains(var1.getUniqueId().toString());
   }

   static boolean announced(int var0) {
      return var0 > 0 && (var0 % 60 == 0 || var0 == 30 || var0 <= 5);
   }

   static void deliver(int var0, Collection<? extends Player> var1, Consumer<Component> var2) {
      if (announced(var0)) {
         String var3 = var0 >= 60 ? var0 / 60 + " Minute" + (var0 == 60 ? "" : "n") : var0 + " Sekunde" + (var0 == 1 ? "" : "n");
         if (var0 == 30) {
            var2.accept(
               Style.text(
                  " \n \n&c&lDas Netzwerk startet gleich neu!\n&8• &7&oBeim Neustart werden alle Daten extra gesichert!\n \n&8• &7&oAlle Spieler werden der Reihe nach in Kürze &c&ogekickt&7&o!\n \n "
               )
            );
         } else {
            var2.accept(Style.text(" \n \n&c&lDas Netzwerk startet gleich neu!\n&cNeustart in: &e" + var3 + "\n \n "));
         }

         for (Player var5 : var1) {
            var5.showTitle(
               Title.title(
                  Style.text("&c&lSERVER NEUSTART"),
                  Style.text("&7&oin &e&o" + var3),
                  Times.times(Duration.ZERO, Duration.ofMillis(1500L), Duration.ofMillis(500L))
               )
            );
            byte var10001 = 30;
            var5.playSound(var5.getLocation(), "minecraft:block.note_block.pling", 1.0F, 1.0F);
         }
      }
   }

   void announce() {
      deliver(this.seconds, Bukkit.getOnlinePlayers(), var0 -> Bukkit.broadcast(var0));
   }

   void command(CommandSender var1, String var2, String[] var3) {
      if (!this.core.ranks.admin(var1)) {
         SmpCore.no(var1);
      } else if (var2.equals("adminmotd")) {
         if (var3.length == 0 && var1 instanceof Player var11) {
            this.core.dialogs.pending.remove(var11.getUniqueId());
            this.core.dialogs.motd(var11, 0);
         } else if (var3.length >= 2 && Set.of("1", "2").contains(var3[0])) {
            String var10 = String.join(" ", Arrays.copyOfRange(var3, 1, var3.length));
            AdminDialogs106.validateLine(var10);
            if (var3[0].equals("1")) {
               var10 = ProtocolGate.range(var10);
               if (!Style.plain(var10).contains("[26.3-26.4.1]")) {
                  throw new IllegalArgumentException("Die erste Zeile muss [26.3-26.4.1] enthalten.");
               }
            }

            this.data.set("motd." + var3[0], var10);
            this.save();
            SmpCore.msg(var1, "&aMOTD gespeichert.");
         } else {
            throw new IllegalArgumentException("/adminmotd 1|2 <Text>");
         }
      } else if (var2.equals("adminwhitelist")) {
         ArrayList var9 = new ArrayList(this.data.getStringList("whitelist"));
         if (var3.length == 1 && var3[0].equals("list")) {
            for (String var14 : var9) {
               OfflinePlayer var7 = Bukkit.getOfflinePlayer(UUID.fromString(var14));
               SmpCore.msg(var1, "&7" + (var7.getName() == null ? var14 : var7.getName()));
            }
         } else if (var3.length == 2 && Set.of("add", "remove").contains(var3[0])) {
            OfflinePlayer var12 = this.core.known(var3[1]);
            if (var12 == null) {
               throw new IllegalArgumentException("Unbekannter Spieler.");
            }

            String var6 = var12.getUniqueId().toString();
            var9.remove(var6);
            if (var3[0].equals("add")) {
               var9.add(var6);
            }

            this.data.set("whitelist", var9);
            this.save();
            SmpCore.msg(var1, "&aWhitelist gespeichert.");
         } else {
            throw new IllegalArgumentException("/adminwhitelist add|remove|list [Spieler]");
         }
      } else {
         if (var3.length == 1 && var3[0].equals("open")) {
            this.closed = false;
            this.seconds = -1;
            this.save();
            SmpCore.msg(var1, "&aWartungsmodus deaktiviert.");
         } else if (var3.length == 2 && var3[0].equals("close")) {
            int var8 = Integer.parseInt(var3[1]);
            if (var8 < 1 || var8 > 15) {
               throw new IllegalArgumentException("1–15 Minuten");
            }

            this.seconds = var8 * 60;
            if (this.seconds <= 60) {
               this.closed = true;
               this.save();
            }

            this.announce();
         } else if (var3.length == 1 && var3[0].equals("close")) {
            this.closed = true;
            this.seconds = -1;
            this.save();

            for (Player var5 : Bukkit.getOnlinePlayers()) {
               if (!this.allowed(var5)) {
                  var5.kick(Style.text(maintenanceScreen()));
               }
            }
         } else if (var3.length == 1 && var3[0].equals("status")) {
            SmpCore.msg(var1, "&7Aktuell: " + (this.closed ? "geschlossen" : "offen") + (this.seconds > 0 ? ", " + this.seconds + " Sekunden" : ""));
         } else {
            CommandMessages106.usage(var1, "/" + var2 + " open | close [1–15]");
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGH)
   public void ping(ServerListPingEvent var1) {
      Maintenance.Motd var2 = this.motd;
      boolean var3 = this.closed;
      String var4 = var3 ? "&4⚠ &c&lTPoD NETZWERK &4⚠" : var2.first;
      String var5 = var3 ? (this.seconds > 0 ? "&cDas Netzwerk startet gleich neu!" : "&cWir sind aktuell in Wartung!") : var2.second;
      var1.motd(Style.text(this.center(var4) + "\n" + this.center(var5)));
   }

   static String maintenanceScreen() {
      return "&cAktuell befindet sich TPoD in Wartungen!\n\n&7Für weitere Informationen im Bezug auf die Wartungsarbeiten\n&7kannst du dich in unserem &bDiscord &7informieren.\n\n&7Einladungslink zu unserem Discord:\n&bhttps://discord.gg/BYWewmdskT";
   }

   String center(String var1) {
      return Presentation105.center(var1);
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void login(PlayerLoginEvent var1) {
      if (this.closed && var1.getResult() == Result.ALLOWED && (this.seconds > 0 || !this.allowed(var1.getPlayer()))) {
         var1.disallow(
            Result.KICK_OTHER,
            Style.text(this.seconds > 0 ? "&cDas Netzwerk startet im Moment neu!\n\n&7&oIn Kürze sollte das Netzwerk wieder online sein." : maintenanceScreen())
         );
      }
   }

   record Motd(String first, String second) {
   }
}
