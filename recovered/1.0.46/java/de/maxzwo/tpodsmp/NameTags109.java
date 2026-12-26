package de.maxzwo.tpodsmp;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

final class NameTags109 {
   final SmpCore core;
   final Set<Scoreboard> boards = Collections.newSetFromMap(new WeakHashMap<>());
   boolean warned;

   NameTags109(SmpCore var1) {
      this.core = var1;
   }

   String prefix(String var1) {
      return Style.color(var1 + " &f");
   }

   boolean tab(Player var1, String var2) {
      Plugin var3 = Bukkit.getPluginManager().getPlugin("TAB");
      if (var3 != null && var3.isEnabled() && !this.core.getConfig().getBoolean("tab.native", false)) {
         try {
            ClassLoader var4 = var3.getClass().getClassLoader();
            Class var5 = Class.forName("me.neznamy.tab.api.TabAPI", true, var4);
            Class var6 = Class.forName("me.neznamy.tab.api.TabPlayer", true, var4);
            Object var7 = var5.getMethod("getInstance").invoke(null);
            Object var8 = var5.getMethod("getPlayer", UUID.class).invoke(var7, var1.getUniqueId());
            Object var9 = var5.getMethod("getNameTagManager").invoke(var7);
            if (var8 != null && var9 != null) {
               Class var10 = var5.getMethod("getNameTagManager").getReturnType();
               var10.getMethod("setPrefix", var6, String.class).invoke(var9, var8, this.prefix(var2));
               return true;
            } else {
               return false;
            }
         } catch (Exception | LinkageError var11) {
            if (!this.warned) {
               this.warned = true;
               this.core.getLogger().warning("TAB-Namensschild nicht verfügbar, native Anzeige wird versucht: " + var11);
            }

            return false;
         }
      } else {
         return false;
      }
   }

   static String teamName(Player var0) {
      UUID var1 = var0.getUniqueId();
      long var2 = UUID.nameUUIDFromBytes(var1.toString().getBytes(StandardCharsets.UTF_8)).getLeastSignificantBits();
      return "smpnt_" + Base64.getUrlEncoder().withoutPadding().encodeToString(ByteBuffer.allocate(8).putLong(var2).array()).substring(0, 10);
   }

   void update(Player var1, String var2) {
      if (this.tab(var1, var2)) {
         this.remove(var1);
      } else {
         Set var3 = Collections.newSetFromMap(new IdentityHashMap());
         var3.add(Bukkit.getScoreboardManager().getMainScoreboard());

         for (Player var5 : Bukkit.getOnlinePlayers()) {
            var3.add(var5.getScoreboard());
         }

         for (Scoreboard var11 : var3) {
            this.boards.add(var11);
            Team var6 = var11.getEntryTeam(var1.getName());
            if (var6 == null || var6.getName().startsWith("smpnt_")) {
               String var7 = teamName(var1);
               Team var8 = var11.getTeam(var7);
               if (var8 == null) {
                  var8 = var11.registerNewTeam(var7);
                  var8.color(NamedTextColor.WHITE);
               }

               Component var9 = Style.text(var2 + " &f");
               if (!var9.equals(var8.prefix())) {
                  var8.prefix(var9);
               }

               if (var8.getColor() != ChatColor.WHITE) {
                  var8.color(NamedTextColor.WHITE);
               }

               if (!var8.hasEntry(var1.getName())) {
                  var8.addEntry(var1.getName());
               }
            } else if (!this.warned) {
               this.warned = true;
               this.core.getLogger().warning("Namensschild: vorhandenes fremdes Scoreboard-Team wird nicht überschrieben.");
            }
         }
      }
   }

   void remove(Player var1) {
      for (Scoreboard var3 : List.copyOf(this.boards)) {
         Team var4 = var3.getTeam(teamName(var1));
         if (var4 != null) {
            var4.unregister();
         }
      }
   }

   void close() {
      for (Scoreboard var2 : List.copyOf(this.boards)) {
         for (Team var4 : List.copyOf(var2.getTeams())) {
            if (var4.getName().startsWith("smpnt_")) {
               var4.unregister();
            }
         }
      }

      this.boards.clear();
   }
}
