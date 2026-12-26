package de.maxzwo.tpodsmp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.PermissionAttachment;

final class Ranks implements Listener {
   static final int SPIELER = 0;
   static final int PLATIN = 1;
   static final int STREAMER = 2;
   static final int YOUTUBER = 3;
   static final int BUILDER = 4;
   static final int SUPPORTER = 5;
   static final int MODERATOR = 6;
   static final int DEVELOPER = 7;
   static final int ADMIN_RANK = 8;
   static final int INHABER = 9;
   static final List<String> IDS = List.of("spieler", "platin", "streamer", "youtuber", "builder", "supporter", "moderator", "developer", "admin", "inhaber");
   static final List<String> NAMES = List.of("Spieler", "Platin", "Streamer", "YouTuber", "Builder", "Supporter", "Moderator", "Developer", "Admin", "Inhaber");
   static final Set<String> REMOVED = Set.of("hero", "legend", "supporter+", "moderator+", "jrsupporter");
   static final String[] COLORS = new String[]{"&9", "&b", "&s", "&4", "&h", "&e", "&5", "&4", "&c", "&3"};
   static final int[] GLYPHS = new int[]{57856, 57859, 57860, 57861, 57862, 57864, 57866, 57868, 57869, 57870};
   static final int[] HOME_SLOTS = new int[]{1, 5, 5, 5, 5, 8, 8, 8, 10, 10};
   static final Set<String> ADMIN = SmpLaunch28.adminCommands(
      Set.of(
         "gm",
         "speed",
         "enchant",
         "sun",
         "clear",
         "storm",
         "night",
         "day",
         "invsee",
         "ec",
         "enderchest",
         "tpod",
         "adminrang",
         "modify",
         "adminnpc",
         "adminmotd",
         "adminserverneustart",
         "adminwhitelist",
         "wartungsarbeiten",
         "smpmigration"
      )
   );
   final SmpCore core;
   final Path file;
   final YamlConfiguration data;
   final Map<UUID, Integer> ranks = new ConcurrentHashMap<>();
   final Map<UUID, PermissionAttachment> attachments = new HashMap<>();
   final Set<UUID> modify = new HashSet<>();
   boolean lp;
   boolean ready;

   Ranks(SmpCore var1) {
      this.core = var1;
      this.file = var1.dir().resolve("ranks.yml");
      this.data = Store.load(this.file);
      int var2 = 0;
      ConfigurationSection var3 = this.data.getConfigurationSection("players");
      if (var3 != null) {
         for (String var5 : var3.getKeys(false)) {
            try {
               UUID var6 = UUID.fromString(var5);
               String var7 = "players." + var5 + ".rank";
               String var8 = this.data.getString(var7, "spieler");
               String var9 = migrationRank(var8);
               int var10 = IDS.indexOf(var9);
               this.ranks.put(var6, Math.max(0, var10));
               if (REMOVED.contains(normal(var8))) {
                  if (var2 == 0 && Files.exists(this.file)) {
                     Path var11 = this.file.resolveSibling("ranks-before-1.0.4.yml");
                     if (!Files.exists(var11)) {
                        Files.copy(this.file, var11);
                     }
                  }

                  this.data.set("players." + var5 + ".previous-rank-1.0.4", var8);
                  this.data.set(var7, var9);
                  var2++;
               }
            } catch (IllegalArgumentException var12) {
            } catch (IOException var13) {
               throw new IllegalStateException("Rang-Sicherung fehlgeschlagen", var13);
            }
         }
      }

      if (var2 > 0) {
         Store.save(this.data, this.file);
         this.core.getLogger().info(var2 + " alte Rangzuweisungen angepasst; Sicherung erhalten.");
      }

      this.lp = Bukkit.getPluginManager().isPluginEnabled("LuckPerms");
      this.ready = this.data.getBoolean("migration.lp-reviewed", !this.lp);
   }

   int rank(UUID var1) {
      return this.ranks.getOrDefault(var1, 0);
   }

   int rank(CommandSender var1) {
      return var1 instanceof Player var2
         ? this.rank(var2.getUniqueId())
         : (!(var1 instanceof ConsoleCommandSender) && !(var1 instanceof RemoteConsoleCommandSender) ? 0 : 9);
   }

   static boolean adminRank(int var0) {
      return var0 >= 8;
   }

   boolean admin(CommandSender var1) {
      return adminRank(this.rank(var1));
   }

   int slots(Player var1) {
      int var2 = this.rank(var1);
      return Math.max(
         1,
         Math.min(
            200,
            this.core
               .getConfig()
               .getInt("homes.rank-slots." + IDS.get(var2), var2 == 0 ? this.core.getConfig().getInt("homes.max-homes", 1) : HOME_SLOTS[var2])
         )
      );
   }

   static String normal(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT).replace("_", "-");

      return switch (var1) {
         case "default" -> "spieler";
         case "jr-supporter", "jr-sup" -> "jrsupporter";
         case "owner", "op" -> "inhaber";
         case "platinum" -> "platin";
         case "supporter-plus", "supporterplus" -> "supporter+";
         case "moderator-plus", "moderatorplus" -> "moderator+";
         case "mod" -> "moderator";
         default -> var1;
      };
   }

   static String migrationRank(String var0) {
      return switch (normal(var0)) {
         case "hero", "legend", "jrsupporter" -> "spieler";
         case "supporter+" -> "supporter";
         case "moderator+" -> "moderator";
         default -> normal(var0);
      };
   }

   static int glyph(int var0) {
      return GLYPHS[var0];
   }

   String label(int var1) {
      return COLORS[var1] + NAMES.get(var1);
   }

   boolean customGlyph(Player var1) {
      return this.core.bedrock(var1.getUniqueId()) ? this.core.getConfig().getBoolean("bedrock.custom-font", false) : this.core.javaPack(var1);
   }

   boolean sharedGlyphs() {
      return SmpPresentation35.stablePack(this);
   }

   String badge(Player var1) {
      return this.badge(var1, this.customGlyph(var1));
   }

   String badge(Player var1, boolean var2) {
      int var3 = this.rank(var1);
      return !var2 ? this.label(var3) : "&f" + (char)glyph(var3);
   }

   void apply(Player var1) {
      UUID var2 = var1.getUniqueId();
      if (this.lp && !this.data.contains("players." + var2 + ".rank")) {
         try {
            String var3 = LpMigration.primary(var2);
            if (var3 != null) {
               int var4 = IDS.indexOf(migrationRank(var3));
               if (var4 >= 0) {
                  this.ranks.put(var2, var4);
                  this.data.set("players." + var2 + ".rank", IDS.get(var4));
                  this.data.set("players." + var2 + ".name", var1.getName());
                  Store.save(this.data, this.file);
               }
            }
         } catch (Exception var9) {
            this.core.getLogger().warning("LP-Rang konnte nicht gelesen werden: " + var1.getName());
         }
      }

      PermissionAttachment var10 = this.attachments.remove(var2);
      if (var10 != null) {
         var1.removeAttachment(var10);
      }

      PermissionAttachment var11 = var1.addAttachment(this.core);
      this.attachments.put(var2, var11);
      int var5 = this.rank(var1);
      ConfigurationSection var6 = this.data.getConfigurationSection("permissions." + IDS.get(var5));
      if (var6 != null) {
         for (String var8 : var6.getKeys(false)) {
            var11.setPermission(var8, var6.getBoolean(var8));
         }
      }

      for (String var18 : this.data.getStringList("grants." + var2)) {
         if (!var18.startsWith("group.") && !var18.startsWith("tpodsmp.rank.") && !var18.startsWith("worldguard.region.bypass.")) {
            var11.setPermission(var18, true);
         }
      }

      for (String var19 : this.data.getStringList("denials." + var2)) {
         var11.setPermission(var19, false);
      }

      for (int var14 = 0; var14 < IDS.size(); var14++) {
         var11.setPermission("tpodsmp.rank." + IDS.get(var14), var14 == var5);
         var11.setPermission("group." + IDS.get(var14), var14 == var5);
      }

      for (String var20 : REMOVED) {
         var11.setPermission("tpodsmp.rank." + var20, false);
         var11.setPermission("group." + var20, false);
      }

      for (String var21 : List.of(
         "tpod.gamemode",
         "tpod.gamemode.others",
         "tpod.speed",
         "tpod.invsee",
         "tpod.enderchest",
         "tpod.enderchest.others",
         "tpod.enchant",
         "tpod.sun",
         "tpod.clear",
         "tpod.storm",
         "tpod.night",
         "tpod.day",
         "tpod.reload",
         "tpodsmp.admin",
         "tpodsmp.visualizer"
      )) {
         var11.setPermission(var21, adminRank(var5));
      }

      for (World var22 : Bukkit.getWorlds()) {
         var11.setPermission("worldguard.region.bypass." + var22.getName().toLowerCase(Locale.ROOT), adminRank(var5) && this.modify.contains(var2));
      }

      var1.recalculatePermissions();
      var1.updateCommands();
      this.refresh(var1);
   }

   void refresh(Player var1) {
      SmpPresentation35.refresh(this, var1);
   }

   void assign(CommandSender var1, String var2, String var3) {
      OfflinePlayer var4 = this.core.known(var2);
      int var5 = IDS.indexOf(normal(var3));
      if (var4 != null && var5 >= 0) {
         int var6 = this.rank(var1);
         int var7 = this.rank(var4.getUniqueId());
         if (!(var1 instanceof Player) || var7 < var6 && var5 < var6) {
            this.data.set("players." + var4.getUniqueId() + ".rank", IDS.get(var5));
            this.data.set("players." + var4.getUniqueId() + ".name", var4.getName());
            Store.save(this.data, this.file);
            this.ranks.put(var4.getUniqueId(), var5);
            if (var4.isOnline()) {
               this.modify.remove(var4.getUniqueId());
               this.core.wg(var4.getPlayer(), false);
               if (this.core.vanish != null && this.core.vanish.active(var4.getPlayer()) && !Vanish.staffRank(var5)) {
                  this.core.vanish.set(var4.getPlayer(), false, false);
               }

               if (this.core.stream != null && this.core.stream.active(var4.getPlayer()) && !Streamer.allowedRank(var5)) {
                  this.core.stream.set(var4.getPlayer(), false, false);
               }

               this.apply(var4.getPlayer());
               if (var7 >= 8 && var5 < 8) {
                  this.core.mode(var4.getPlayer());
               }

               var4.getPlayer().sendMessage(Style.text("&aDein Rang wurde auf " + this.label(var5) + " &ageändert."));
            }

            var1.sendMessage(Style.text("&aRang gespeichert: &f" + var4.getName() + " &8» " + this.label(var5)));
         } else {
            throw new IllegalArgumentException("Diesen Rang darfst du nicht ändern.");
         }
      } else {
         throw new IllegalArgumentException("Unbekannter Spieler oder Rang.");
      }
   }

   void importLp(CommandSender var1) {
      if (!this.lp) {
         throw new IllegalArgumentException("LuckPerms ist nicht aktiv.");
      }

      LpMigration.importLp(this, var1);
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void join(PlayerJoinEvent var1) {
      this.apply(var1.getPlayer());
   }

   @EventHandler
   public void quit(PlayerQuitEvent var1) {
      UUID var2 = var1.getPlayer().getUniqueId();
      this.modify.remove(var2);
      if (this.core.nameTags != null) {
         this.core.nameTags.remove(var1.getPlayer());
      }

      PermissionAttachment var3 = this.attachments.remove(var2);
      if (var3 != null) {
         var1.getPlayer().removeAttachment(var3);
      }
   }

   @EventHandler
   public void world(PlayerChangedWorldEvent var1) {
      this.apply(var1.getPlayer());
   }

   static int minimum(String var0) {
      if ("invsee".equals(var0)) {
         return CommandBookSupplement30.minimum(var0, 8);
      } else if ("vanish".equals(var0)) {
         return CommandBookSupplement30.minimum(var0, 8);
      } else if ("adminworlds".equals(var0)) {
         return CommandBookSupplement30.minimum(var0, 8);
      } else if (var0.equals("adminrest")) {
         return CommandBookSupplement30.minimum(var0, 9);
      } else if (ADMIN.contains(var0)) {
         return CommandBookSupplement30.minimum(var0, 8);
      } else if (var0.equals("vanish")) {
         return CommandBookSupplement30.minimum(var0, 6);
      } else if (Set.of("streamermode", "werbung").contains(var0)) {
         return CommandBookSupplement30.minimum(var0, 2);
      } else {
         return Set.of("reports", "history", "ban", "tempban", "unban", "mute", "tempmute", "unmute", "kick", "warn", "chatclear").contains(var0)
            ? CommandBookSupplement30.minimum(var0, 5)
            : CommandBookSupplement30.minimum(var0, 0);
      }
   }

   boolean commandAllowed(CommandSender var1, String var2) {
      if (this.rank(var1) < minimum(var2)) {
         return SmpWorldTools35.gate(false, var1, var2);
      }

      String var3 = switch (var2) {
         case "spawn", "lobby" -> "lobby";
         case "bau-welt" -> "build-world";
         case "homerename" -> "home";
         case "discord", "survival", "sethome", "home", "delhome" -> var2;
         default -> "";
      };
      if (!var3.isEmpty()) {
         String var6 = this.core.getConfig().getString("permissions." + var3, "");
         if (var6 != null && !var6.isBlank() && !var1.hasPermission(var6)) {
            return SmpWorldTools35.gate(false, var1, var2);
         }
      }

      return Set.of("sit", "playsit").contains(var2) && !this.core.getConfig().getBoolean("sit.enabled", true)
         ? SmpWorldTools35.gate(false, var1, var2)
         : SmpWorldTools35.gate(true, var1, var2);
   }

   @EventHandler
   public void commands(PlayerCommandSendEvent var1) {
      var1.getCommands().removeIf(var2 -> {
         String var3 = var2.substring(var2.lastIndexOf(58) + 1);
         PluginCommand var4 = this.core.getCommand(var3);
         return var4 != null && !this.commandAllowed(var1.getPlayer(), var4.getName());
      });
   }

   void close() {
      for (Player var2 : Bukkit.getOnlinePlayers()) {
         PermissionAttachment var3 = this.attachments.get(var2.getUniqueId());
         if (var3 != null) {
            var2.removeAttachment(var3);
         }
      }

      this.attachments.clear();
      this.modify.clear();
   }
}
