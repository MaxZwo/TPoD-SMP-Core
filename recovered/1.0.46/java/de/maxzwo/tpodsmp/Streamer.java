package de.maxzwo.tpodsmp;

import java.awt.Color;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerQuitEvent;

final class Streamer implements Listener {
   static final Set<String> COMMANDS = Set.of("streamermode", "streamermodus", "werbung");
   final SmpCore core;
   final Path file;
   final YamlConfiguration data;
   final Set<UUID> active = ConcurrentHashMap.newKeySet();
   final Map<UUID, TextDisplay> labels = new HashMap<>();

   Streamer(SmpCore var1) {
      this.core = var1;
      this.file = var1.dir().resolve("streamers.yml");
      this.data = Store.load(this.file);
   }

   static boolean allowedRank(int var0) {
      return var0 >= 2;
   }

   boolean allowed(CommandSender var1) {
      return allowedRank(this.core.ranks.rank(var1));
   }

   boolean active(Player var1) {
      return var1 != null && this.active.contains(var1.getUniqueId());
   }

   String indicator(Player var1) {
      return SmpPolish33.indicator(this, var1);
   }

   String suffix(Player var1) {
      return this.active(var1) ? " &r" + this.indicator(var1) + "&r" : "";
   }

   void start() {
      Bukkit.getPluginManager().registerEvents(this, this.core);
      Bukkit.getScheduler().runTaskTimer(this.core, this::refresh, 5L, 5L);
      this.core.getLogger().info("Streamermode und Twitch-Werbung ab Streamer aktiv.");
   }

   boolean command(CommandSender var1, String var2, String[] var3) {
      if (!(var1 instanceof Player var4 && this.allowed(var1))) {
         SmpCore.msg(var1, "&cDu benötigst mindestens den Rang &sStreamer&c.");
         return true;
      } else if (var2.equals("werbung")) {
         return this.advert(var4, var3);
      } else if (var3.length != 0) {
         SmpCore.msg(var1, "&cNutze: &7/streamermode");
         return true;
      } else {
         this.set(var4, !this.active(var4), true);
         return true;
      }
   }

   void set(Player var1, boolean var2, boolean var3) {
      if ((!var2 || this.allowed(var1)) && var2 != this.active(var1)) {
         if (var2) {
            if (this.core.vanish.active(var1)) {
               this.core.vanish.set(var1, false, false);
            }

            this.active.add(var1.getUniqueId());
         } else {
            this.active.remove(var1.getUniqueId());
            this.removeLabel(var1.getUniqueId());
         }

         this.core.ranks.refresh(var1);
         if (var3) {
            var1.showTitle(
               Title.title(
                  Style.text("&sStreamermode"),
                  Style.text("&8► " + (var2 ? "&a&oAktiviert" : "&c&oDeaktiviert")),
                  Times.times(Duration.ofMillis(500L), Duration.ofMillis(2250L), Duration.ofMillis(750L))
               )
            );
         }
      }
   }

   void removeLabel(UUID var1) {
      TextDisplay var2 = this.labels.remove(var1);
      if (var2 != null) {
         var2.remove();
      }
   }

   void refresh() {
      SmpModeLabels34.streamRefresh(this);
   }

   @EventHandler
   public void quit(PlayerQuitEvent var1) {
      UUID var2 = var1.getPlayer().getUniqueId();
      this.active.remove(var2);
      this.removeLabel(var2);
   }

   @EventHandler
   public void commands(PlayerCommandSendEvent var1) {
      if (!this.allowed(var1.getPlayer())) {
         var1.getCommands().removeIf(var0 -> COMMANDS.contains(var0.substring(var0.lastIndexOf(58) + 1)));
      }
   }

   void close() {
      this.active.clear();

      for (UUID var2 : List.copyOf(this.labels.keySet())) {
         this.removeLabel(var2);
      }

      HandlerList.unregisterAll(this);
   }

   static String link(String var0) {
      try {
         var0 = var0.trim();
         if (var0.startsWith("//")) {
            var0 = "https:" + var0;
         }

         if (var0.matches("[A-Za-z0-9_]{1,25}")) {
            var0 = "https://twitch.tv/" + var0;
         } else if (var0.matches("(?i)(www\\.)?twitch\\.tv/.*")) {
            var0 = "https://" + var0;
         }

         URI var1 = new URI(var0);
         String var2 = var1.getHost();
         if ("https".equalsIgnoreCase(var1.getScheme())
            && var2 != null
            && Set.of("twitch.tv", "www.twitch.tv").contains(var2.toLowerCase(Locale.ROOT))
            && var1.getUserInfo() == null
            && var1.getPort() == -1
            && var1.getQuery() == null
            && var1.getFragment() == null) {
            String var3 = var1.getPath().replaceFirst("^/", "").replaceFirst("/$", "");
            return var3.matches("[A-Za-z0-9_]{1,25}") ? "https://twitch.tv/" + var3 : null;
         } else {
            return null;
         }
      } catch (Exception var4) {
         return null;
      }
   }

   static boolean rainbowSelector(String var0) {
      return var0.equalsIgnoreCase("rainbow") || var0.equalsIgnoreCase("<rainbow>");
   }

   static String rainbow(String var0) {
      int[] var1 = Style.plain(var0).codePoints().toArray();
      long var2 = Arrays.stream(var1).filter(var0x -> !Character.isWhitespace(var0x)).count();
      int var4 = 0;
      StringBuilder var5 = new StringBuilder();

      for (int var9 : var1) {
         if (!Character.isWhitespace(var9)) {
            var5.append(Style.rgb(String.format("%06x", Color.HSBtoRGB(var4++ / (float)Math.max(1L, var2), 0.72F, 1.0F) & 16777215)));
         }

         var5.appendCodePoint(var9);
      }

      return var5.toString();
   }

   boolean advert(Player var1, String[] var2) {
      String var3 = "players." + var1.getUniqueId() + ".";
      if (var2.length > 0) {
         switch (var2[0].toLowerCase(Locale.ROOT)) {
            case "link":
               if (var2.length == 1) {
                  String var13 = this.data.getString(var3 + "link", "");
                  SmpCore.msg(var1, var13.isBlank() ? "&cDu hast noch keinen Twitch-Link gespeichert." : "&cDein aktueller Link: &e&o" + var13);
                  return true;
               }

               String var12 = var2.length == 2 ? link(var2[1]) : null;
               if (var12 == null) {
                  SmpCore.msg(var1, "&cBitte gib einen gültigen Twitch-Link ein: &ehttps://twitch.tv/DeinName");
                  return true;
               }

               this.data.set(var3 + "link", var12);
               Store.save(this.data, this.file);
               SmpCore.msg(var1, "&aNeuer Twitch-Link gespeichert.");
               return true;
            case "description":
               if (var2.length >= 3 && rainbowSelector(var2[1])) {
                  String var11 = String.join(" ", Arrays.copyOfRange(var2, 2, var2.length)).trim();
                  if (!Style.plain(var11).isBlank() && var11.codePointCount(0, var11.length()) <= 200) {
                     this.data.set(var3 + "description", var11);
                     Store.save(this.data, this.file);
                     SmpCore.msg(var1, "&8► &eRundruf Beschreibung:\n" + rainbow(var11));
                     return true;
                  }

                  SmpCore.msg(var1, "&cBitte gib eine Beschreibung mit 1 bis 200 Zeichen ein.");
                  return true;
               }

               SmpCore.msg(var1, "&cNutze: &7/werbung description <Rainbow> <Nachricht>");
               return true;
            case "broadcast":
               if (var2.length == 1) {
                  if (!this.active(var1)) {
                     SmpCore.msg(var1, "&cBitte aktiviere den Streamermode.");
                     return true;
                  }

                  if (this.core.punish.active(var1.getUniqueId(), "mute") != null) {
                     SmpCore.msg(var1, "&cDu bist stummgeschaltet.");
                     return true;
                  }

                  String var6 = link(this.data.getString(var3 + "link", ""));
                  String var7 = this.data.getString(var3 + "description", "");
                  if (var6 == null) {
                     SmpCore.msg(var1, "&cDu hast noch keinen gültigen Twitch-Link gespeichert. &7/werbung link <Link>");
                     return true;
                  }

                  if (Style.plain(var7).isBlank()) {
                     SmpCore.msg(var1, "&cDu hast noch keine Beschreibung gespeichert. &7/werbung description <Rainbow> <Nachricht>");
                     return true;
                  }

                  Component var8 = Style.text(
                        "\n&s&lTWITCH WERBUNG\n &8► "
                           + this.core.ranks.badge(var1)
                           + " &f"
                           + var1.getName()
                           + " &b&oist live!\n\n&8[&b&lⓘ&8] "
                           + rainbow(var7)
                           + "\n\n&8▪ &7Schau mir doch zu! "
                     )
                     .append(Style.text("&8[&s&lZUSCHAUEN&8]").hoverEvent(Style.text("&bKlicke, um den Stream zu öffnen")).clickEvent(ClickEvent.openUrl(var6)))
                     .append(Component.newline());

                  for (Player var10 : Bukkit.getOnlinePlayers()) {
                     var10.sendMessage(var8);
                  }

                  return true;
               }
         }
      }

      CommandMessages106.usage(var1, "/werbung link [https://twitch.tv/DeinName]\n/werbung description <Rainbow> <Nachricht>\n/werbung broadcast");
      return true;
   }

   List<String> tabs(CommandSender var1, String var2, String[] var3) {
      if (this.allowed(var1) && var2.equals("werbung")) {
         List var4 = var3.length == 1
            ? List.of("broadcast", "link", "description")
            : (
               var3.length == 2 && var3[0].equalsIgnoreCase("link")
                  ? List.of("https://twitch.tv/")
                  : (var3.length == 2 && var3[0].equalsIgnoreCase("description") ? List.of("<Rainbow>") : List.of())
            );
         String var5 = var3.length == 0 ? "" : var3[var3.length - 1].toLowerCase(Locale.ROOT);
         return var4.stream().filter(var1x -> var1x.toLowerCase(Locale.ROOT).startsWith(var5)).toList();
      } else {
         return List.of();
      }
   }
}
