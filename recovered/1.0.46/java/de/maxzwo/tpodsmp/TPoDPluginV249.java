package de.maxzwo.tpodsmp;

import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TPoDPluginV249 extends TPoDPluginV247 {
   @Override
   public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
      if (!var2.getName().equalsIgnoreCase("gm")) {
         return super.onCommand(var1, var2, var3, var4);
      } else if (!(var1 instanceof Player var5)) {
         var1.sendMessage("§cDieser Befehl kann nur von einem Spieler benutzt werden.");
         return true;
      } else {
         if (!this.hasNode(var5, "tpod.gamemode")) {
            var5.sendMessage("§cDazu hast du keine Berechtigung.");
            return true;
         }

         if (var4.length >= 1 && var4.length <= 2) {
            GameMode var6 = parse(var4[0]);
            if (var6 == null) {
               var5.sendMessage("§cUnbekannter Gamemode.");
               return true;
            }

            Player var7 = var5;
            if (var4.length == 2) {
               if (!this.hasNode(var5, "tpod.gamemode.others")) {
                  var5.sendMessage("§cDazu hast du keine Berechtigung.");
                  return true;
               }

               var7 = Bukkit.getPlayer(var4[1]);
               if (var7 == null) {
                  var5.sendMessage("§cDieser Spieler wurde nicht gefunden.");
                  return true;
               }
            }

            var7.setGameMode(var6);
            String var8 = pretty(var6);
            if (var7 == var5) {
               var5.sendMessage("§8[§bTPoD§8] §7Dein Spielmodus wurde auf §b" + var8 + " §7gesetzt.");
            } else {
               var5.sendMessage("§8[§bTPoD§8] §7Spielmodus von §b" + var7.getName() + " §7auf §b" + var8 + " §7gesetzt.");
            }

            return true;
         } else {
            var5.sendMessage("§cNutze: §7/gm <0|1|2|3|survival|creative|adventure|spectator> [Spieler]");
            return true;
         }
      }
   }

   private boolean hasNode(Player var1, String var2) {
      return ((SmpCore)this).ranks.admin(var1);
   }

   private static GameMode parse(String var0) {
      switch (var0.toLowerCase(Locale.ROOT)) {
         case "0":
         case "s":
         case "survival":
            return GameMode.SURVIVAL;
         case "1":
         case "c":
         case "creative":
            return GameMode.CREATIVE;
         case "2":
         case "a":
         case "adventure":
            return GameMode.ADVENTURE;
         case "3":
         case "sp":
         case "spectator":
            return GameMode.SPECTATOR;
         default:
            return null;
      }
   }

   private static String pretty(GameMode var0) {
      switch (var0) {
         case SURVIVAL:
            return "Survival";
         case CREATIVE:
            return "Creative";
         case ADVENTURE:
            return "Adventure";
         case SPECTATOR:
            return "Spectator";
         default:
            return var0.name();
      }
   }
}
