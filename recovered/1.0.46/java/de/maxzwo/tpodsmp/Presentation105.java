package de.maxzwo.tpodsmp;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

final class Presentation105 {
   static int pixels(String var0) {
      String var1 = Style.color(var0.stripLeading());
      boolean var2 = false;
      int var3 = 0;

      for (int var4 = 0; var4 < var1.length(); var4++) {
         char var5 = var1.charAt(var4);
         if (var5 == 167 && var4 + 1 < var1.length()) {
            char var7 = Character.toLowerCase(var1.charAt(++var4));
            if (var7 == 'l') {
               var2 = true;
            } else if ("0123456789abcdefrx".indexOf(var7) >= 0) {
               var2 = false;
            }
         } else {
            int var6 = var5 == ' '
               ? 4
               : (
                  "il.,:;!|'".indexOf(var5) >= 0
                     ? 2
                     : ("I[]t".indexOf(var5) >= 0 ? 4 : ("fk".indexOf(var5) >= 0 ? 5 : (var5 != 11088 && var5 != 9888 ? 6 : 9)))
               );
            var3 += var6 + (var2 && var5 != ' ' ? 1 : 0);
         }
      }

      return var3;
   }

   static String center(String var0) {
      var0 = var0.stripLeading();
      return " ".repeat(Math.max(0, Math.round((260 - pixels(var0)) / 8.0F))) + var0;
   }

   static String worldName(SmpCore var0, String var1) {
      if ("pvp".equalsIgnoreCase(var1)) {
         return "PvP";
      } else if (var1.equalsIgnoreCase(var0.getConfig().getString("worlds.lobby", "Lobby"))) {
         return "Spawn";
      } else if (var1.equalsIgnoreCase(var0.getConfig().getString("worlds.build", "Bau-Welt"))) {
         return "Bauwelt";
      } else {
         String var2 = var0.getConfig().getString("worlds.survival", "world");
         if (var1.equalsIgnoreCase(var2)) {
            return "Survival";
         } else if (var1.equalsIgnoreCase(var2 + "_nether")) {
            return "Nether";
         } else {
            return var1.equalsIgnoreCase(var2 + "_the_end") ? "End" : var1;
         }
      }
   }

   static String worldColor(String var0) {
      if ("pvp".equalsIgnoreCase(var0)) {
         return "&4";
      }

      return switch (var0) {
         case "Spawn" -> "&9";
         case "Bauwelt" -> "&b";
         case "Survival" -> "&2";
         case "Nether" -> "&c";
         case "End" -> "&5";
         default -> "&7";
      };
   }

   static String header(SmpCore var0, Player var1) {
      List var2 = Bukkit.getOnlinePlayers().stream().filter(var2x -> var0.vanish == null || !var0.vanish.hidden(var1, var2x)).toList();
      String var3 = worldName(var0, var1.getWorld().getName());
      String var4 = worldColor(var3);
      long var5 = var2.stream().filter(var1x -> var1x.getWorld().equals(var1.getWorld())).count();
      String var7 = "\ud83d\udc64";
      return "\n\n\n"
         + (var0.ranks.customGlyph(var1) ? "&f\ue2f1\ue2f5\ue2f3" : "&e&lT&b&lP&e&lo&b&lD")
         + "\n\n"
         + gradient("SERVER GESAMT", true, 3505963, 3248678, 3055136, 2796058, 2604309)
         + " &8» #32D80E"
         + var2.size()
         + " "
         + var7
         + "\n"
         + var4
         + var3
         + " &8► "
         + var4
         + var5
         + " "
         + var7
         + "\n\n";
   }

   static String gradient(String var0, boolean var1, int... var2) {
      int[] var3 = var0.codePoints().toArray();
      StringBuilder var4 = new StringBuilder();

      for (int var5 = 0; var5 < var3.length; var5++) {
         double var6 = (double)var5 / Math.max(1, var3.length - 1) * (var2.length - 1);
         int var8 = Math.min(var2.length - 2, (int)var6);
         double var9 = var6 - var8;
         int var11 = var2[var8];
         int var12 = var2[var8 + 1];
         int var13 = 0;

         for (int var17 : new int[]{16, 8, 0}) {
            var13 |= (int)Math.round((var11 >> var17 & 0xFF) * (1.0 - var9) + (var12 >> var17 & 0xFF) * var9) << var17;
         }

         var4.append(String.format(Locale.ROOT, "#%06x", var13));
         if (var1) {
            var4.append("&l");
         }

         var4.appendCodePoint(var3[var5]);
      }

      return var4.append("&r").toString();
   }

   static String footer(SmpCore var0, Player var1) {
      return "\n"
         + gradient("Viel Spaß beim Spielen! ◕‿◕", false, 14080793, 13028370, 12107531, 14278418)
         + "\n"
         + gradient("⭐ SMP.TPoD-minecraft.de ⭐", true, 12873510, 11831064, 10918669, 12962048, 14738944);
   }

   static void teleport(SmpCore var0, Player var1, Location var2, String var3, String var4, float var5) {
      if (var2 != null && var2.getWorld() != null) {
         var1.leaveVehicle();
         var1.teleportAsync(var2, TeleportCause.COMMAND)
            .whenComplete(
               (var5x, var6) -> {
                  if (var0.isEnabled()) {
                     Bukkit.getScheduler()
                        .runTask(
                           var0,
                           () -> {
                              if (var1.isOnline()) {
                                 if (var6 == null && Boolean.TRUE.equals(var5x)) {
                                    var1.playSound(var1.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, var5, 1.0F);
                                    var1.showTitle(
                                       Title.title(
                                          Style.text(var3),
                                          Style.text(var4),
                                          Times.times(Duration.ofMillis(250L), Duration.ofMillis(1500L), Duration.ofMillis(500L))
                                       )
                                    );
                                 } else {
                                    SmpCore.msg(var1, "&cTeleportation wurde verhindert.");
                                 }
                              }
                           }
                        );
                  }
               }
            );
      } else {
         SmpCore.msg(var1, "&cDiese Welt ist momentan nicht erreichbar!");
      }
   }
}
