package de.maxzwo.tpodsmp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

final class NpcMenus658 {
   static Component name(ConfigurationSection var0, String var1, long var2) {
      return NpcMannequins654.text(var0.getString("displayName", var0.getString("name", var1)), null);
   }

   static Component hint() {
      return Style.text("&7&o*RECHTSKLICK*").decoration(TextDecoration.BOLD, false).decoration(TextDecoration.ITALIC, true);
   }

   static void playerCommand(Player var0, String var1) {
      String var2 = var1.replaceFirst("^/", "");
      PlayerCommandPreprocessEvent var3 = new PlayerCommandPreprocessEvent(var0, "/" + var2);
      Bukkit.getPluginManager().callEvent(var3);
      if (!var3.isCancelled()) {
         Bukkit.dispatchCommand(var0, var3.getMessage().substring(1));
      }
   }

   static void open(Player var0, String var1) {
      switch (var1) {
         case "spawn":
         case "lobby":
         case "survival":
         case "bau-welt":
         case "discord":
            playerCommand(var0, var1);
            return;
         default:
            throw new IllegalArgumentException("Unbekanntes SMP-Menü: " + var1);
      }
   }
}
