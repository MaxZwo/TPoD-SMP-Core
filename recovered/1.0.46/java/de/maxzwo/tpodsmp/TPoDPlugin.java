package de.maxzwo.tpodsmp;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.EnderChest;
import org.bukkit.block.ShulkerBox;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Bisected.Half;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.type.Slab.Type;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.Event.Result;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

public class TPoDPlugin extends JavaPlugin implements Listener {
   protected final Properties homes = new Properties();
   private final Map<UUID, TPoDPlugin.ShulkerSession> shulkerSessions = new HashMap<>();
   private final Map<UUID, ArmorStand> sitSeats = new HashMap<>();
   private final Map<UUID, UUID> headRiders = new HashMap<>();
   private final Map<UUID, ArmorStand> headSeats = new HashMap<>();
   private final Map<UUID, TPoDPlugin.EnderChestSession> enderChestSessions = new HashMap<>();
   private final Map<UUID, Inventory> activeEnderChests = new HashMap<>();
   private final Properties enderChestData = new Properties();
   private File homesFile;
   private File enderChestFile;
   private static final Pattern HEX = Pattern.compile("(?i)(?:&#|#)([0-9A-F]{6})");

   public void onEnable() {
      this.saveDefaultConfig();
      this.getConfig().options().copyDefaults(true);
      this.saveConfig();
      this.homesFile = new File(this.getDataFolder(), "homes.properties");
      this.enderChestFile = new File(this.getDataFolder(), "enderchests.properties");
      this.loadHomes();
      this.loadEnderChestData();
      Bukkit.getPluginManager().registerEvents(this, this);
      this.migrateSitConfig();
      this.getLogger().info("SMP-Basissystem geladen.");

      for (Player var2 : Bukkit.getOnlinePlayers()) {
         this.refreshBuildReach(var2);
      }
   }

   public void onDisable() {
      for (UUID var3 : new ArrayList<>(this.shulkerSessions.keySet())) {
         Player var1 = Bukkit.getPlayer(var3);
         if (var1 != null) {
            this.restoreOpenShulker(var1, true);
         }
      }

      for (UUID var8 : new ArrayList<>(this.sitSeats.keySet())) {
         Player var4 = Bukkit.getPlayer(var8);
         if (var4 != null) {
            this.stopSitting(var4);
         } else {
            this.removeSeat(var8);
         }
      }

      for (ArmorStand var9 : new ArrayList<>(this.headSeats.values())) {
         if (var9 != null) {
            var9.remove();
         }
      }

      this.headSeats.clear();
      this.headRiders.clear();

      for (TPoDPlugin.EnderChestSession var10 : new ArrayList<>(this.enderChestSessions.values())) {
         this.saveCustomEnderChest(var10.targetUuid, var10.inventory);
      }

      this.enderChestSessions.clear();
      this.activeEnderChests.clear();
      this.saveHomes();
      this.saveEnderChestData();
   }

   public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
      String var5 = var2.getName().toLowerCase(Locale.ROOT);
      if (var5.equals("tpod")) {
         if (var4.length != 1 || !var4[0].equalsIgnoreCase("reload")) {
            var1.sendMessage(this.color("&cNutze: &7/tpod reload"));
            return true;
         }

         if (!this.hasPermission(var1, "permissions.reload", "tpod.reload")) {
            return this.noPermission(var1);
         }

         this.reloadConfig();
         this.getConfig().options().copyDefaults(true);
         this.saveConfig();
         var1.sendMessage(this.msg("messages.reload", "&8[&bTPoD&8] &aConfig wurde neu geladen."));
         return true;
      } else if (!(var1 instanceof Player var6)) {
         var1.sendMessage(this.msg("messages.only-player", "&cDieser Befehl kann nur von einem Spieler benutzt werden."));
         return true;
      } else {
         switch (var5) {
            case "spawn":
            case "lobby":
               if (!this.hasPermission(var6, "permissions.lobby", "")) {
                  return this.noPermission(var6);
               }

               this.teleportToConfiguredWorld(var6, "worlds.lobby", "Lobby");
               return true;
            case "discord":
               if (!this.hasPermission(var6, "permissions.discord", "")) {
                  return this.noPermission(var6);
               }

               var6.sendMessage(" ");
               var6.sendMessage(this.color(this.getConfig().getString("discord.message", "&8► &bDiscord &8» &bhttps://discord.gg/BYWewmdskT")));
               var6.sendMessage(" ");
               return true;
            case "survival":
               if (!this.hasPermission(var6, "permissions.survival", "")) {
                  return this.noPermission(var6);
               }

               this.teleportToMultiverseSpawn(var6, "worlds.survival", "world");
               return true;
            case "bau-welt":
               if (!this.hasPermission(var6, "permissions.build-world", "")) {
                  return this.noPermission(var6);
               }

               this.teleportToMultiverseSpawn(var6, "worlds.build", "Bau-Welt");
               return true;
            case "sit":
               if (!this.getConfig().getBoolean("sit.enabled", true)) {
                  return true;
               }

               if (!this.stopSitting(var6)) {
                  this.startGroundSit(var6);
               }

               return true;
            case "playsit":
               if (!this.getConfig().getBoolean("sit.enabled", true)) {
                  return true;
               } else if (var4.length != 1) {
                  var6.sendMessage(this.color("&cNutze: &7/playsit <Spieler>"));
                  return true;
               } else {
                  Player var9 = Bukkit.getPlayer(var4[0]);
                  if (var9 != null && var9.isOnline() && var6.canSee(var9)) {
                     if (var9.equals(var6)) {
                        var6.sendMessage(this.color("&cDu kannst dich nicht auf dich selbst setzen."));
                        return true;
                     }

                     this.startPlayerSit(var6, var9);
                     return true;
                  }

                  var6.sendMessage(this.msg("messages.player-not-found", "&cDieser Spieler wurde nicht gefunden."));
                  return true;
               }
            case "invsee":
               return this.handleInvsee(var6, var4);
            case "ec":
            case "enderchest":
               return this.handleEnderChest(var6, var4);
            case "sethome":
               return this.handleSetHome(var6, var4);
            case "home":
               return this.handleHome(var6, var4);
            case "delhome":
               return this.handleDelHome(var6, var4);
            case "gm":
               return this.handleGamemode(var6, var4);
            case "speed":
               return this.handleSpeed(var6, var4);
            case "enchant":
               return this.handleEnchant(var6, var4);
            case "sun":
            case "clear":
               if (!this.hasPermission(var6, "permissions." + var5, "tpod." + var5)) {
                  return this.noPermission(var6);
               }

               var6.getWorld().setStorm(false);
               var6.getWorld().setThundering(false);
               var6.sendMessage(this.msg("messages.weather-clear", "&8[&bTPoD&8] &7Das Wetter wurde auf &eSonne &7gesetzt."));
               return true;
            case "storm":
               if (!this.hasPermission(var6, "permissions.storm", "tpod.storm")) {
                  return this.noPermission(var6);
               }

               var6.getWorld().setStorm(true);
               var6.getWorld().setThundering(true);
               var6.sendMessage(this.msg("messages.weather-storm", "&8[&bTPoD&8] &7Das Wetter wurde auf &9Sturm &7gesetzt."));
               return true;
            case "night":
               if (!this.hasPermission(var6, "permissions.night", "tpod.night")) {
                  return this.noPermission(var6);
               }

               var6.getWorld().setTime(13000L);
               var6.sendMessage(this.msg("messages.time-night", "&8[&bTPoD&8] &7Die Zeit wurde auf &9Nacht &7gesetzt."));
               return true;
            case "day":
               if (!this.hasPermission(var6, "permissions.day", "tpod.day")) {
                  return this.noPermission(var6);
               }

               var6.getWorld().setTime(1000L);
               var6.sendMessage(this.msg("messages.time-day", "&8[&bTPoD&8] &7Die Zeit wurde auf &eTag &7gesetzt."));
               return true;
            default:
               return false;
         }
      }
   }

   private boolean handleInvsee(Player var1, String[] var2) {
      if (!this.hasPermission(var1, "permissions.invsee", "tpod.invsee")) {
         return this.noPermission(var1);
      } else if (var2.length != 1) {
         var1.sendMessage(this.msg("messages.invsee-usage", "&cNutze: &7/invsee <Spieler>"));
         return true;
      } else {
         Player var3 = Bukkit.getPlayer(var2[0]);
         if (var3 != null && var3.isOnline()) {
            var1.openInventory(var3.getInventory());
            return true;
         } else {
            var1.sendMessage(this.msg("messages.player-not-found", "&cDieser Spieler wurde nicht gefunden."));
            return true;
         }
      }
   }

   private boolean handleEnderChest(Player var1, String[] var2) {
      if (!this.hasPermission(var1, "permissions.enderchest", "tpod.enderchest")) {
         return this.noPermission(var1);
      }

      Player var3 = var1;
      if (var2.length > 1) {
         var1.sendMessage(this.msg("messages.enderchest-usage", "&cNutze: &7/ec [Spieler]"));
         return true;
      }

      if (var2.length == 1) {
         if (!this.hasPermission(var1, "permissions.enderchest-others", "tpod.enderchest.others")) {
            return this.noPermission(var1);
         }

         var3 = Bukkit.getPlayer(var2[0]);
         if (var3 == null || !var3.isOnline()) {
            var1.sendMessage(this.msg("messages.player-not-found", "&cDieser Spieler wurde nicht gefunden."));
            return true;
         }
      }

      this.openCustomEnderChest(var1, var3.getUniqueId(), var3.getName());
      return true;
   }

   private boolean handleGamemode(Player var1, String[] var2) {
      if (!this.hasPermission(var1, "permissions.gamemode", "tpod.gamemode")) {
         return this.noPermission(var1);
      }

      if (var2.length >= 1 && var2.length <= 2) {
         GameMode var3 = this.parseGameMode(var2[0]);
         if (var3 == null) {
            var1.sendMessage(this.msg("messages.invalid-gamemode", "&cUnbekannter Gamemode."));
            return true;
         }

         Player var4 = var1;
         if (var2.length == 2) {
            if (!this.hasPermission(var1, "permissions.gamemode-others", "tpod.gamemode.others")) {
               return this.noPermission(var1);
            }

            var4 = Bukkit.getPlayer(var2[1]);
            if (var4 == null) {
               var1.sendMessage(this.msg("messages.player-not-found", "&cDieser Spieler wurde nicht gefunden."));
               return true;
            }
         }

         var4.setGameMode(var3);
         if (var4.equals(var1)) {
            var1.sendMessage(
               this.replace(this.msg("messages.gamemode-set", "&8[&bTPoD&8] &7Dein Spielmodus wurde auf &b%mode% &7gesetzt."), "%mode%", this.prettyMode(var3))
            );
         } else {
            var1.sendMessage(
               this.replace(
                  this.replace(
                     this.msg("messages.gamemode-set-other", "&8[&bTPoD&8] &7Spielmodus von &b%player% &7auf &b%mode% &7gesetzt."), "%player%", var4.getName()
                  ),
                  "%mode%",
                  this.prettyMode(var3)
               )
            );
         }

         this.refreshDoubleJump(var4);
         return true;
      } else {
         var1.sendMessage(this.msg("messages.gamemode-usage", "&cNutze: &7/gm <0|1|2|3|survival|creative|adventure|spectator> [Spieler]"));
         return true;
      }
   }

   private boolean handleSpeed(Player var1, String[] var2) {
      if (!this.hasPermission(var1, "permissions.speed", "tpod.speed")) {
         return this.noPermission(var1);
      }

      if (var2.length != 1) {
         var1.sendMessage(this.msg("messages.speed-usage", "&cNutze: &7/speed <0.1-10>"));
         return true;
      }

      double var3;
      try {
         var3 = Double.parseDouble(var2[0].replace(',', '.'));
      } catch (NumberFormatException var9) {
         var3 = -1.0;
      }

      if (!(var3 < 0.1) && !(var3 > 10.0)) {
         boolean var5 = false;

         try {
            Object var6 = var1.getClass().getMethod("isFlying").invoke(var1);
            if (var6 instanceof Boolean) {
               var5 = (Boolean)var6;
            }
         } catch (Throwable var8) {
         }

         try {
            if (var5) {
               float var10 = (float)(var3 / 10.0);
               var1.getClass().getMethod("setFlySpeed", float.class).invoke(var1, var10);
               var1.sendMessage(
                  this.replace(
                     this.msg("messages.speed-set-fly", "&8[&bTPoD&8] &7Deine Fluggeschwindigkeit wurde auf &b%speed% &7gesetzt."),
                     "%speed%",
                     this.formatSpeed(var3)
                  )
               );
            } else {
               float var11 = var3 <= 1.0 ? (float)(0.2 * var3) : (float)(0.2 + (var3 - 1.0) * 0.08888888888888889);
               var1.getClass().getMethod("setWalkSpeed", float.class).invoke(var1, var11);
               var1.sendMessage(
                  this.replace(
                     this.msg("messages.speed-set-walk", "&8[&bTPoD&8] &7Deine Laufgeschwindigkeit wurde auf &b%speed% &7gesetzt."),
                     "%speed%",
                     this.formatSpeed(var3)
                  )
               );
            }
         } catch (Throwable var7) {
            var1.sendMessage(this.color("&cDie Geschwindigkeit konnte nicht gesetzt werden."));
         }

         return true;
      } else {
         var1.sendMessage(this.msg("messages.speed-range", "&cDie Geschwindigkeit muss zwischen 0.1 und 10 liegen."));
         return true;
      }
   }

   private String formatSpeed(double var1) {
      return Math.abs(var1 - Math.rint(var1)) < 1.0E-6 ? String.valueOf((int)Math.rint(var1)) : String.valueOf(var1);
   }

   private boolean handleEnchant(Player var1, String[] var2) {
      if (!this.hasPermission(var1, "permissions.enchant", "tpod.enchant")) {
         return this.noPermission(var1);
      }

      if (var2.length != 2) {
         var1.sendMessage(this.msg("messages.enchant-usage", "&cNutze: &7/enchant <Verzauberung> <Level 1-255>"));
         return true;
      }

      int var3;
      try {
         var3 = Integer.parseInt(var2[1]);
      } catch (NumberFormatException var11) {
         var3 = -1;
      }

      if (var3 >= 1 && var3 <= 255) {
         ItemStack var4 = var1.getInventory().getItemInMainHand();
         if (var4 != null && var4.getType() != Material.AIR) {
            Object var5 = this.findEnchantment(var2[0]);
            if (var5 == null) {
               var1.sendMessage(this.msg("messages.enchant-not-found", "&cDiese Verzauberung wurde nicht gefunden."));
               return true;
            }

            try {
               Method var6 = null;

               for (Method var10 : ItemStack.class.getMethods()) {
                  if (var10.getName().equals("addUnsafeEnchantment") && var10.getParameterCount() == 2) {
                     var6 = var10;
                     break;
                  }
               }

               if (var6 == null) {
                  throw new IllegalStateException("addUnsafeEnchantment nicht gefunden");
               }

               var6.invoke(var4, var5, var3);
               var1.sendMessage(
                  this.replace(
                     this.replace(
                        this.msg("messages.enchant-success", "&8[&bTPoD&8] &aVerzauberung &f%enchant% &aLevel &f%level% &ahinzugefügt."), "%enchant%", var2[0]
                     ),
                     "%level%",
                     String.valueOf(var3)
                  )
               );
            } catch (Exception var12) {
               var1.sendMessage(this.msg("messages.enchant-not-found", "&cDiese Verzauberung wurde nicht gefunden."));
            }

            return true;
         } else {
            var1.sendMessage(this.msg("messages.enchant-no-item", "&cDu musst ein Item in der Hand halten."));
            return true;
         }
      } else {
         var1.sendMessage(this.msg("messages.enchant-level", "&cDas Level muss zwischen 1 und 255 liegen."));
         return true;
      }
   }

   private Object findEnchantment(String var1) {
      String var2 = var1.toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');

      try {
         Class var3 = Class.forName("org.bukkit.enchantments.Enchantment");

         try {
            return var3.getMethod("getByName", String.class).invoke(null, var2);
         } catch (Exception var9) {
            Class var5 = Class.forName("org.bukkit.NamespacedKey");
            Object var6 = var5.getMethod("minecraft", String.class).invoke(null, var1.toLowerCase(Locale.ROOT).replace(' ', '_'));
            Class var7 = Class.forName("org.bukkit.Registry");
            Object var8 = var7.getField("ENCHANTMENT").get(null);
            return var8.getClass().getMethod("get", var5).invoke(var8, var6);
         }
      } catch (Exception var10) {
         return null;
      }
   }

   protected boolean handleSetHome(Player var1, String[] var2) {
      if (!this.hasPermission(var1, "permissions.sethome", "")) {
         return this.noPermission(var1);
      } else {
         String var3 = var2.length > 0 ? var2[0] : "home";
         if (!this.validHomeName(var3)) {
            var1.sendMessage(this.msg("messages.home-invalid-name", "&cDer Home-Name darf nur Buchstaben, Zahlen, _ und - enthalten."));
            return true;
         } else {
            this.migrateLegacyHome(var1.getUniqueId());
            Set var5 = this.getHomeNames(var1.getUniqueId());
            int var6 = ((SmpCore)this).ranks.slots(var1);
            String var7 = this.encode(var3.toLowerCase(Locale.ROOT));
            if (!var5.contains(var7) && var5.size() >= var6) {
               var1.sendMessage(this.replace(this.msg("messages.home-limit", "&cDu kannst maximal %max% Home setzen."), "%max%", String.valueOf(var6)));
               return true;
            } else {
               Location var8 = var1.getLocation();
               String var9 = this.homeBase(var1.getUniqueId(), var7);
               this.homes.setProperty(var9 + ".name", var3);
               this.homes.setProperty(var9 + ".world", var8.getWorld().getName());
               this.homes.setProperty(var9 + ".x", String.valueOf(var8.getX()));
               this.homes.setProperty(var9 + ".y", String.valueOf(var8.getY()));
               this.homes.setProperty(var9 + ".z", String.valueOf(var8.getZ()));
               this.homes.setProperty(var9 + ".yaw", String.valueOf(var8.getYaw()));
               this.homes.setProperty(var9 + ".pitch", String.valueOf(var8.getPitch()));
               this.saveHomes();
               var1.sendMessage(Style.text(" &8► &aErfolgreich ein neues Home gesetzt &8» &e" + var3));
               return true;
            }
         }
      }
   }

   protected boolean handleHome(Player var1, String[] var2) {
      if (!this.hasPermission(var1, "permissions.home", "")) {
         return this.noPermission(var1);
      }

      this.migrateLegacyHome(var1.getUniqueId());
      String var3 = this.resolveHomeName(var1.getUniqueId(), var2);
      if (var3 == null) {
         var1.sendMessage(this.msg("messages.home-not-found", "&cDieses Home wurde nicht gefunden."));
         return true;
      }

      String var4 = this.homeBase(var1.getUniqueId(), var3);

      try {
         String var5 = this.homes.getProperty(var4 + ".world");
         World var6 = Bukkit.getWorld(var5);
         if (var6 == null) {
            var1.sendMessage(this.replace(this.msg("messages.world-not-found", "&cDie Welt '%world%' wurde nicht gefunden."), "%world%", var5));
            return true;
         }

         Location var7 = new Location(
            var6,
            Double.parseDouble(this.homes.getProperty(var4 + ".x")),
            Double.parseDouble(this.homes.getProperty(var4 + ".y")),
            Double.parseDouble(this.homes.getProperty(var4 + ".z")),
            Float.parseFloat(this.homes.getProperty(var4 + ".yaw", "0")),
            Float.parseFloat(this.homes.getProperty(var4 + ".pitch", "0"))
         );
         String var8 = this.homes.getProperty(var4 + ".name", this.decode(var3));
         Presentation105.teleport((SmpCore)this, var1, var7, "&eHome", "&8► " + this.homes.getProperty(var4 + ".color", "&e") + var8, 1.0F);
      } catch (Exception var9) {
         var1.sendMessage(this.msg("messages.home-error", "&cDein Home konnte nicht geladen werden."));
      }

      return true;
   }

   protected boolean handleDelHome(Player var1, String[] var2) {
      if (!this.hasPermission(var1, "permissions.delhome", "")) {
         return this.noPermission(var1);
      }

      this.migrateLegacyHome(var1.getUniqueId());
      String var3 = this.resolveHomeName(var1.getUniqueId(), var2);
      if (var3 == null) {
         var1.sendMessage(this.msg("messages.home-not-found", "&cDieses Home wurde nicht gefunden."));
         return true;
      }

      String var4 = this.homeBase(var1.getUniqueId(), var3);
      String var5 = this.homes.getProperty(var4 + ".name", this.decode(var3));
      ArrayList var6 = new ArrayList();

      for (String var8 : this.homes.stringPropertyNames()) {
         if (var8.startsWith(var4 + ".")) {
            var6.add(var8);
         }
      }

      for (String var10 : var6) {
         this.homes.remove(var10);
      }

      this.saveHomes();
      var1.sendMessage(this.replace(this.msg("messages.home-deleted", "&aDein Home '%home%' wurde gelöscht."), "%home%", var5));
      return true;
   }

   private void teleportToConfiguredWorld(Player var1, String var2, String var3) {
      String var4 = this.getConfig().getString(var2, var3);
      World var5 = Bukkit.getWorld(var4);
      if (var5 == null) {
         var1.sendMessage(this.replace(this.msg("messages.world-not-found", "&cDie Welt '%world%' wurde nicht gefunden."), "%world%", var4));
      } else {
         var1.teleport(this.getMultiverseSpawn(var5.getName()));
         this.refreshDoubleJump(var1);
      }
   }

   private void teleportToMultiverseSpawn(Player var1, String var2, String var3) {
      String var4 = this.getConfig().getString(var2, var3);
      World var5 = Bukkit.getWorld(var4);
      if (var5 == null) {
         var1.sendMessage(this.replace(this.msg("messages.world-not-found", "&cDie Welt '%world%' wurde nicht gefunden."), "%world%", var4));
      } else if (Bukkit.getPluginManager().getPlugin("Multiverse-Core") != null) {
         String var6 = "mvtp " + var1.getName() + " " + var4;
         Bukkit.dispatchCommand(Bukkit.getConsoleSender(), var6);
         this.refreshDoubleJump(var1);
      } else {
         var1.teleport(this.getMultiverseSpawn(var5.getName()));
         this.refreshDoubleJump(var1);
      }
   }

   protected Location getMultiverseSpawn(String var1) {
      try {
         Class var2 = Class.forName("org.mvplugins.multiverse.core.MultiverseCoreApi");
         Object var3 = var2.getMethod("get").invoke(null);
         Object var4 = var3.getClass().getMethod("getWorldManager").invoke(var3);
         Object var5 = var4.getClass().getMethod("getWorld", String.class).invoke(var4, var1);
         Object var6 = var5.getClass().getMethod("getOrNull").invoke(var5);
         if (var6 != null) {
            return (Location)var6.getClass().getMethod("getSpawnLocation").invoke(var6);
         }
      } catch (Exception var7) {
      }

      World var8 = Bukkit.getWorld(var1);
      return var8 == null ? null : var8.getSpawnLocation();
   }

   @EventHandler
   public void onJoin(PlayerJoinEvent var1) {
      this.refreshDoubleJump(var1.getPlayer());
      this.refreshBuildReach(var1.getPlayer());
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent var1) {
      Player var3 = var1.getPlayer();
      if (this.shulkerSessions.containsKey(var3.getUniqueId())) {
         this.restoreOpenShulker(var3, true);
      }

      TPoDPlugin.EnderChestSession var2;
      if ((var2 = this.enderChestSessions.remove(var3.getUniqueId())) != null) {
         this.closePhysicalEnderChest(var2, var3);
         this.saveCustomEnderChest(var2.targetUuid, var2.inventory);
         boolean var4 = false;

         for (TPoDPlugin.EnderChestSession var6 : this.enderChestSessions.values()) {
            if (var6.targetUuid.equals(var2.targetUuid) && var6.inventory == var2.inventory) {
               var4 = true;
               break;
            }
         }

         if (!var4) {
            this.activeEnderChests.remove(var2.targetUuid);
         }
      }

      this.stopSitting(var3);
      ArrayList var8 = new ArrayList();

      for (Entry var11 : this.headRiders.entrySet()) {
         if (((UUID)var11.getValue()).equals(var3.getUniqueId())) {
            var8.add((UUID)var11.getKey());
         }
      }

      for (UUID var12 : var8) {
         Player var7 = Bukkit.getPlayer(var12);
         if (var7 != null) {
            var7.leaveVehicle();
         }

         this.removeHeadSeat(var12);
      }
   }

   @EventHandler
   public void onWorldChange(PlayerChangedWorldEvent var1) {
      this.refreshDoubleJump(var1.getPlayer());
      this.refreshBuildReach(var1.getPlayer());
   }

   @EventHandler
   public void onGameModeChange(PlayerGameModeChangeEvent var1) {
      Player var2 = var1.getPlayer();
      if (this.isLobby(var2) && var1.getNewGameMode() == GameMode.SURVIVAL && this.getConfig().getBoolean("lobby.double-jump.enabled", true)) {
         var2.setAllowFlight(true);
      } else if (var2.getGameMode() == GameMode.SURVIVAL) {
         var2.setAllowFlight(false);
      }
   }

   @EventHandler
   public void onMove(PlayerMoveEvent var1) {
      Player var2 = var1.getPlayer();
      UUID var3 = var2.getUniqueId();
      if (this.sitSeats.containsKey(var3) && var2.getVehicle() == null) {
         this.removeSeat(var3);
      }

      if (this.headRiders.containsKey(var3) && var2.getVehicle() == null) {
         this.removeHeadSeat(var3);
      }

      this.updateHeadSeatsForTarget(var2);
      if (this.isLobby(var2)
         && this.getConfig().getBoolean("lobby.void-teleport.enabled", true)
         && var2.getLocation().getY() <= this.getConfig().getDouble("lobby.void-teleport.y", 0.0)) {
         World var4 = Bukkit.getWorld(this.getConfig().getString("worlds.lobby", "Lobby"));
         if (var4 != null) {
            Location var5 = this.getMultiverseSpawn(var4.getName());
            if (var5 != null && var2.teleport(var5)) {
               var2.setFallDistance(0.0F);
               SmpCore.msg(var2, "&cDu wurdest von einem Team-Mitglied gerettet ❤");
            }
         }
      } else {
         if (this.doubleJumpActive(var2) && var2.isOnGround() && !var2.getAllowFlight()) {
            var2.setAllowFlight(true);
         }
      }
   }

   @EventHandler
   public void onToggleFlight(PlayerToggleFlightEvent var1) {
      Player var2 = var1.getPlayer();
      if (this.doubleJumpActive(var2)) {
         var1.setCancelled(true);
         var2.setAllowFlight(false);
         var2.setFlying(false);
         Vector var3 = var2.getLocation().getDirection().multiply(this.getConfig().getDouble("lobby.double-jump.forward-power", 1.1));
         var3.setY(this.getConfig().getDouble("lobby.double-jump.up-power", 0.85));
         var2.setVelocity(var3);
         if (this.getConfig().getBoolean("lobby.double-jump.sound.enabled", true)) {
            var2.playSound(
               var2.getLocation(),
               Sound.ENTITY_ENDER_DRAGON_FLAP,
               (float)this.getConfig().getDouble("lobby.double-jump.sound.volume", 0.7),
               (float)this.getConfig().getDouble("lobby.double-jump.sound.pitch", 1.5)
            );
         }
      }
   }

   static String chatSpacing(String var0, boolean var1) {
      return var0.replace("%prefix%&7| &f%player%", var1 ? "%prefix% &f%player%" : "%prefix% &7| &f%player%")
         .replace("%prefix% &7| &f%player%", var1 ? "%prefix% &f%player%" : "%prefix% &7| &f%player%");
   }

   @EventHandler
   public void onChat(AsyncPlayerChatEvent var1) {
      if (this.getConfig().getBoolean("chat.enabled", true)) {
         SmpCore var2 = (SmpCore)this;
         boolean var3 = var2.ranks.customGlyph(var1.getPlayer()) && var1.getRecipients().stream().allMatch(var2.ranks::customGlyph);
         String var4 = var2.ranks.badge(var1.getPlayer(), var3);
         String var5 = this.getConfig().getString("chat.format", "%prefix%&7| &f%player% &8» &f%message%");
         var5 = chatSpacing(var5, var3);
         var5 = var5.replace("%prefix%", var4)
            .replace(
               "%player%", var2.stream != null && var2.stream.active(var1.getPlayer()) ? "&f" + var1.getPlayer().getName() + "&r" : var1.getPlayer().getName()
            )
            .replace("%message%", "%2$s");
         var5 = this.color(var5).replace("%", "%%").replace("%%1$s", "%1$s").replace("%%2$s", "%2$s");
         var1.setFormat(var5);
      }
   }

   @EventHandler
   public void onPlayerRightClick(PlayerInteractEntityEvent var1) {
      if (!"pvp".equalsIgnoreCase(var1.getPlayer().getWorld().getName())) {
         if (this.getConfig().getBoolean("sit.enabled", true) && this.getConfig().getBoolean("sit.player-head-right-click", true)) {
            if (var1.getHand() == EquipmentSlot.HAND) {
               if (var1.getRightClicked() instanceof Player) {
                  Player var3 = var1.getPlayer();
                  Player var2;
                  if (!var3.equals(var2 = (Player)var1.getRightClicked())) {
                     var1.setCancelled(true);
                     this.startPlayerSit(var3, var2);
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void onSneak(PlayerToggleSneakEvent var1) {
      if (var1.isSneaking()) {
         Player var2 = var1.getPlayer();
         UUID var3 = var2.getUniqueId();
         if (this.sitSeats.containsKey(var3) || this.headRiders.containsKey(var3)) {
            this.stopSitting(var2);
         }

         ArrayList var4 = new ArrayList();

         for (Entry var6 : this.headRiders.entrySet()) {
            if (((UUID)var6.getValue()).equals(var3)) {
               var4.add((UUID)var6.getKey());
            }
         }

         for (UUID var10 : var4) {
            Player var7 = Bukkit.getPlayer(var10);
            if (var7 == null) {
               this.removeHeadSeat(var10);
            } else {
               this.stopSitting(var7);
               Vector var8 = var2.getLocation().getDirection().multiply(-0.35);
               var8.setY(0.35);
               var7.setVelocity(var8);
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void onSitBlockRightClick(PlayerInteractEvent var1) {
      if (!"pvp".equalsIgnoreCase(var1.getPlayer().getWorld().getName())) {
         if (this.getConfig().getBoolean("sit.enabled", true) && var1.getHand() == EquipmentSlot.HAND && var1.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Player var2 = var1.getPlayer();
            Block var3 = var1.getClickedBlock();
            if (var3 != null
               && !var2.isSneaking()
               && !var2.isInsideVehicle()
               && !var2.isSwimming()
               && !var2.isGliding()
               && var3.getRelative(BlockFace.UP).isPassable()) {
               ItemStack var4 = var2.getInventory().getItemInMainHand();
               if (var4 == null
                  || var4.getType().isAir()
                  || !var1.isCancelled()
                     && !this.isBlockMaterial(var4.getType())
                     && var4.getType() != Material.REDSTONE
                     && var4.getType() != Material.ARMOR_STAND) {
                  if (this.startBlockSit(var2, var3)) {
                     var1.setCancelled(true);
                  }
               }
            }
         }
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onEnderChestUse(PlayerInteractEvent var1) {
      if (var1.useInteractedBlock() != Result.DENY) {
         if (var1.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (var1.getHand() == EquipmentSlot.HAND) {
               Block var2 = var1.getClickedBlock();
               if (var2 != null && "ENDER_CHEST".equals(var2.getType().name())) {
                  Player var3 = var1.getPlayer();
                  var1.setCancelled(true);
                  if (!this.isEnderChestWorldAllowed(var3.getWorld().getName())) {
                     var3.sendMessage(this.msg("messages.enderchest-disabled-world", "&cDie Enderchest ist in dieser Welt deaktiviert."));
                  } else {
                     EnderChest var4 = null;

                     try {
                        BlockState var5 = var2.getState();
                        if (var5 instanceof EnderChest) {
                           var4 = (EnderChest)var5;
                           var4.open();
                        }
                     } catch (Throwable var7) {
                     }

                     try {
                        var3.getWorld().playSound(var2.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 1.0F, 1.0F);
                     } catch (Throwable var6) {
                     }

                     this.openCustomEnderChest(var3, var3.getUniqueId(), var3.getName(), var4);
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void onShulkerUse(PlayerInteractEvent var1) {
      if (this.getConfig().getBoolean("shulker-air.enabled", true)) {
         if (var1.getAction() == Action.RIGHT_CLICK_AIR) {
            if (var1.getHand() != null) {
               Player var3 = var1.getPlayer();
               if (this.hasPermission(var3, "permissions.shulker-air", "")) {
                  if (!this.shulkerSessions.containsKey(var3.getUniqueId())) {
                     ItemStack var2 = var1.getHand() == EquipmentSlot.OFF_HAND
                        ? var3.getInventory().getItemInOffHand()
                        : var3.getInventory().getItemInMainHand();
                     if (var2 != null && var2.getAmount() == 1 && this.isShulker(var2)) {
                        ItemMeta var5 = var2.getItemMeta();
                        if (var5 instanceof BlockStateMeta) {
                           BlockState var6 = ((BlockStateMeta)var5).getBlockState();
                           if (var6 instanceof ShulkerBox) {
                              var1.setCancelled(true);
                              ItemStack var7 = var2.clone();
                              var7.setAmount(1);
                              if (var1.getHand() == EquipmentSlot.OFF_HAND) {
                                 var3.getInventory().setItemInOffHand(new ItemStack(Material.AIR));
                              } else {
                                 var3.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
                              }

                              ShulkerBox var8 = (ShulkerBox)var6;
                              Inventory var9 = Bukkit.createInventory(null, 27, this.color(this.getConfig().getString("shulker-air.title", "&8Shulkerbox")));
                              ItemStack[] var10 = var8.getInventory().getContents();
                              var9.setContents(var10);
                              this.shulkerSessions.put(var3.getUniqueId(), new TPoDPlugin.ShulkerSession(var7, var9, var1.getHand()));
                              var3.openInventory(var9);
                              if (this.getConfig().getBoolean("shulker-air.sounds.enabled", true)) {
                                 var3.playSound(
                                    var3.getLocation(),
                                    Sound.BLOCK_SHULKER_BOX_OPEN,
                                    (float)this.getConfig().getDouble("shulker-air.sounds.volume", 1.0),
                                    (float)this.getConfig().getDouble("shulker-air.sounds.pitch", 1.0)
                                 );
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void onInventoryClose(InventoryCloseEvent var1) {
      if (var1.getPlayer() instanceof Player) {
         Player var2 = (Player)var1.getPlayer();
         TPoDPlugin.ShulkerSession var3 = this.shulkerSessions.get(var2.getUniqueId());
         if (var3 != null && var1.getInventory() == var3.inventory) {
            this.restoreOpenShulker(var2, false);
         } else {
            TPoDPlugin.EnderChestSession var4 = this.enderChestSessions.get(var2.getUniqueId());
            if (var4 != null && var1.getInventory() == var4.inventory) {
               this.enderChestSessions.remove(var2.getUniqueId());
               this.closePhysicalEnderChest(var4, var2);
               this.saveCustomEnderChest(var4.targetUuid, var4.inventory);
               boolean var5 = false;

               for (TPoDPlugin.EnderChestSession var7 : this.enderChestSessions.values()) {
                  if (var7.targetUuid.equals(var4.targetUuid) && var7.inventory == var4.inventory) {
                     var5 = true;
                     break;
                  }
               }

               if (!var5) {
                  this.activeEnderChests.remove(var4.targetUuid);
               }
            }
         }
      }
   }

   private void restoreOpenShulker(Player var1, boolean var2) {
      TPoDPlugin.ShulkerSession var4 = this.shulkerSessions.remove(var1.getUniqueId());
      if (var4 != null) {
         ItemStack var5 = var4.item.clone();
         ItemMeta var6 = var5.getItemMeta();
         BlockState var3;
         if (var6 instanceof BlockStateMeta && (var3 = ((BlockStateMeta)var6).getBlockState()) instanceof ShulkerBox) {
            ((ShulkerBox)var3).getInventory().setContents(var4.inventory.getContents());
            ((BlockStateMeta)var6).setBlockState(var3);
            var5.setItemMeta(var6);
         }

         this.returnShulkerToPlayer(var1, var5, var4.hand);
         if (!var2 && this.getConfig().getBoolean("shulker-air.sounds.enabled", true)) {
            var1.playSound(
               var1.getLocation(),
               Sound.BLOCK_SHULKER_BOX_CLOSE,
               (float)this.getConfig().getDouble("shulker-air.sounds.volume", 1.0),
               (float)this.getConfig().getDouble("shulker-air.sounds.pitch", 1.0)
            );
         }
      }
   }

   private void returnShulkerToPlayer(Player var1, ItemStack var2, EquipmentSlot var3) {
      ItemStack var4 = var3 == EquipmentSlot.OFF_HAND ? var1.getInventory().getItemInOffHand() : var1.getInventory().getItemInMainHand();
      if (var4 != null && var4.getType() != Material.AIR) {
         HashMap var6 = var1.getInventory().addItem(new ItemStack[]{var2});
         if (!var6.isEmpty()) {
            var1.getWorld().dropItemNaturally(var1.getLocation(), var4.clone());
            if (var3 == EquipmentSlot.OFF_HAND) {
               var1.getInventory().setItemInOffHand(var2);
            } else {
               var1.getInventory().setItemInMainHand(var2);
            }
         }
      } else {
         if (var3 == EquipmentSlot.OFF_HAND) {
            var1.getInventory().setItemInOffHand(var2);
         } else {
            var1.getInventory().setItemInMainHand(var2);
         }
      }
   }

   private void startGroundSit(Player var1) {
      this.stopSitting(var1);
      Location var2 = var1.getLocation();
      if (!this.hasSitSupportBelow(var1)) {
         var1.sendMessage(this.color(this.getConfig().getString("sit.no-ground-message", "&cDu kannst dich nicht in der Luft hinsetzen.")));
      } else if (!var1.isInsideVehicle() && !var1.isSwimming() && !var1.isGliding()) {
         this.mountTemporarySeat(var1, var2.clone().add(0.0, 0.05, 0.0));
      }
   }

   private boolean hasSitSupportBelow(Player var1) {
      Location var2 = var1.getLocation();
      int var3 = (int)Math.floor(var2.getY() - 0.05);
      int var4 = (int)Math.floor(var2.getX());
      int var5 = (int)Math.floor(var2.getZ());
      Block var6 = var1.getWorld().getBlockAt(var4, var3, var5);
      if (var6 != null && var6.getType() != null) {
         Material var7 = var6.getType();
         String var8 = var7.name();
         if (var8.equals("AIR") || var8.equals("CAVE_AIR") || var8.equals("VOID_AIR") || var8.equals("WATER") || var8.equals("LAVA") || var8.endsWith("_FIRE")) {
            return false;
         } else {
            return !var8.endsWith("_STAIRS") && !var8.endsWith("_SLAB") ? var7.isSolid() : true;
         }
      } else {
         return false;
      }
   }

   private void migrateSitConfig() {
      double var1 = this.getConfig().getDouble("sit.ground-seat-offset-y", 1.9625);
      if (Math.abs(var1 - 1.65) < 1.0E-4
         || Math.abs(var1 - 1.82) < 1.0E-4
         || Math.abs(var1 - 1.86) < 1.0E-4
         || Math.abs(var1 - 1.9) < 1.0E-4
         || Math.abs(var1 - 2.0875) < 1.0E-4) {
         this.getConfig().set("sit.ground-seat-offset-y", 1.9625);
         this.saveConfig();
      }
   }

   static Location blockSeat(Block var0, Location var1, double var2) {
      BlockData var4 = var0.getBlockData();
      Location var5 = var0.getLocation().add(0.5, 1.05, 0.5);
      var5.setYaw(var1.getYaw());
      if (var4 instanceof Slab var7) {
         if (var7.getType() == Type.BOTTOM) {
            var5.subtract(0.0, 0.5, 0.0);
         }
      } else {
         if (!(var4 instanceof Stairs var6)) {
            return null;
         }

         if (var6.getHalf() == Half.BOTTOM) {
            double var8 = Math.max(0.08, Math.min(0.38, var2));
            BlockFace var10 = var6.getFacing().getOppositeFace();
            var5.add(var10.getModX() * var8, -0.5, var10.getModZ() * var8);

            var5.setYaw(switch (var10) {
               case NORTH -> 180.0F;
               case SOUTH -> 0.0F;
               case EAST -> -90.0F;
               default -> 90.0F;
            });
            if (seatObstructed(var0, var5)) {
               Location var11 = var5.clone().add(var10.getModZ() * 0.3, 0.0, -var10.getModX() * 0.3);
               Location var12 = var5.clone().add(-var10.getModZ() * 0.3, 0.0, var10.getModX() * 0.3);
               if (!seatObstructed(var0, var11)) {
                  var5 = var11;
               } else if (!seatObstructed(var0, var12)) {
                  var5 = var12;
               } else {
                  var5 = var0.getLocation().add(0.5, 1.05, 0.5);
                  var5.setYaw(var1.getYaw());
               }
            }
         }
      }

      var5.setPitch(0.0F);
      return var5;
   }

   private static boolean seatObstructed(Block var0, Location var1) {
      double var2 = var1.getX() - var0.getX();
      double var4 = var1.getY() - var0.getY();
      double var6 = var1.getZ() - var0.getZ();
      return var0.getCollisionShape().getBoundingBoxes().stream().anyMatch(var6x -> var6x.contains(var2, var4, var6));
   }

   private boolean startBlockSit(Player var1, Block var2) {
      Location var3 = blockSeat(var2, var1.getLocation(), this.getConfig().getDouble("sit.stair-forward-offset", 0.18));
      if (var3 != null && !(var1.getLocation().distanceSquared(var3) > 16.0)) {
         for (ArmorStand var5 : this.sitSeats.values()) {
            if (var5.isValid() && var5.getWorld().equals(var3.getWorld()) && var5.getLocation().distanceSquared(var3) < 0.36) {
               return false;
            }
         }

         return this.mountTemporarySeat(var1, var3);
      } else {
         return false;
      }
   }

   private boolean mountTemporarySeat(Player var1, Location var2) {
      this.stopSitting(var1);
      if (var1.isFlying()) {
         var1.setFlying(false);
      }

      ArmorStand var3 = (ArmorStand)var2.getWorld().spawn(var2, ArmorStand.class, var1x -> {
         this.configureSeat(var1x);
         var1x.setSmall(true);
         var1x.setMarker(true);
      });
      if (!var3.isValid()) {
         var3.remove();
         return false;
      } else {
         this.sitSeats.put(var1.getUniqueId(), var3);
         if (!BlockSeatMount.mount(var3, var1)) {
            this.sitSeats.remove(var1.getUniqueId());
            var3.remove();
            var1.sendMessage(this.color("&cDu konntest dich gerade nicht hinsetzen."));
            this.getLogger()
               .warning(
                  "Sitz konnte nicht bestiegen werden: " + var1.getName() + " in " + var2.getWorld().getName() + " (Mount durch Server/Plugin abgelehnt)."
               );
            return false;
         } else {
            var1.setRotation(var2.getYaw(), var1.getLocation().getPitch());
            return true;
         }
      }
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void onBlockSeatDismount(EntityDismountEvent var1) {
      if (var1.getEntity() instanceof Player var2
         && var1.getDismounted() instanceof ArmorStand var3
         && var3.isMarker()
         && this.sitSeats.get(var2.getUniqueId()) == var3) {
         Bukkit.getScheduler().runTask(this, () -> {
            if (this.sitSeats.get(var2.getUniqueId()) == var3 && var2.getVehicle() != var3) {
               this.removeSeat(var2.getUniqueId());
            }
         });
      }
   }

   private void startPlayerSit(Player var1, Player var2) {
      if (var1.getWorld() == var2.getWorld() && !(var1.getLocation().distanceSquared(var2.getLocation()) > 100.0) && var1.canSee(var2)) {
         this.stopSitting(var1);
         this.headRiders.put(var1.getUniqueId(), var2.getUniqueId());
         if (!var2.addPassenger(var1)) {
            this.headRiders.remove(var1.getUniqueId());
            var1.sendMessage(this.color("&cDu konntest dich gerade nicht auf den Spieler setzen."));
         }
      } else {
         var1.sendMessage("§cDieser Spieler ist zu weit entfernt.");
      }
   }

   private void configureSeat(ArmorStand var1) {
      var1.setPersistent(false);
      var1.setInvisible(true);
      var1.setGravity(false);
      var1.setMarker(false);
      var1.setSmall(false);
      var1.setBasePlate(false);
      var1.setInvulnerable(true);
      var1.setSilent(true);
      var1.setCollidable(false);
   }

   private void updateHeadSeatsForTarget(Player var1) {
      UUID var2 = var1.getUniqueId();
      ArrayList var3 = new ArrayList();

      for (Entry var5 : this.headRiders.entrySet()) {
         UUID var6;
         Player var7;
         if (((UUID)var5.getValue()).equals(var2)
            && ((var7 = Bukkit.getPlayer(var6 = (UUID)var5.getKey())) == null || !var7.isOnline() || var7.getVehicle() != var1)) {
            var3.add(var6);
         }
      }

      for (UUID var9 : var3) {
         this.removeHeadSeat(var9);
      }
   }

   private boolean stopSitting(Player var1) {
      UUID var2 = var1.getUniqueId();
      boolean var3 = false;
      ArmorStand var4 = this.sitSeats.remove(var2);
      if (var4 != null) {
         var3 = true;
         var1.leaveVehicle();
         var4.remove();
      }

      if (this.headRiders.containsKey(var2) || this.headSeats.containsKey(var2)) {
         var3 = true;
         var1.leaveVehicle();
         this.removeHeadSeat(var2);
      }

      return var3;
   }

   private void removeSeat(UUID var1) {
      ArmorStand var2 = this.sitSeats.remove(var1);
      if (var2 != null) {
         var2.remove();
      }
   }

   private void removeHeadSeat(UUID var1) {
      this.headRiders.remove(var1);
      ArmorStand var2 = this.headSeats.remove(var1);
      if (var2 != null) {
         var2.remove();
      }
   }

   private boolean isBlockMaterial(Material var1) {
      try {
         Object var2 = Material.class.getMethod("isBlock").invoke(var1);
         return var2 instanceof Boolean && (Boolean)var2;
      } catch (Throwable var3) {
         return false;
      }
   }

   private boolean isEnderChestWorldAllowed(String var1) {
      List var2 = this.getConfig().getStringList("enderchest.allowed-worlds");
      if (var2 == null || var2.isEmpty()) {
         var2 = Arrays.asList("world", "world_nether", "world_the_end");
      }

      for (String var4 : var2) {
         if (var4.equalsIgnoreCase(var1)) {
            return true;
         }
      }

      return false;
   }

   private void openCustomEnderChest(Player var1, UUID var2, String var3) {
      this.openCustomEnderChest(var1, var2, var3, null);
   }

   private void openCustomEnderChest(Player var1, UUID var2, String var3, EnderChest var4) {
      var1.closeInventory();
      TPoDPlugin.EnderChestSession var6 = this.enderChestSessions.remove(var1.getUniqueId());
      if (var6 != null) {
         this.closePhysicalEnderChest(var6, var1);
         this.saveCustomEnderChest(var6.targetUuid, var6.inventory);
      }

      Inventory var5;
      if ((var5 = this.activeEnderChests.get(var2)) == null) {
         String var7 = this.color(this.getConfig().getString("enderchest.title", "&8Enderchest"));
         var5 = Bukkit.createInventory(null, 54, var7);
         var5.setContents(this.loadCustomEnderChest(var2));
         this.activeEnderChests.put(var2, var5);
      }

      this.enderChestSessions.put(var1.getUniqueId(), new TPoDPlugin.EnderChestSession(var2, var5, var4));
      var1.openInventory(var5);
   }

   private void closePhysicalEnderChest(TPoDPlugin.EnderChestSession var1, Player var2) {
      if (var1 != null && var1.physicalChest != null) {
         try {
            var1.physicalChest.close();
         } catch (Throwable var5) {
         }

         try {
            var2.getWorld().playSound(var1.physicalChest.getLocation(), Sound.BLOCK_ENDER_CHEST_CLOSE, 1.0F, 1.0F);
         } catch (Throwable var4) {
         }
      }
   }

   private ItemStack[] loadCustomEnderChest(UUID var1) {
      ItemStack[] var2 = new ItemStack[54];
      String var3 = var1.toString() + ".slot.";

      for (int var4 = 0; var4 < 54; var4++) {
         String var5 = this.enderChestData.getProperty(var3 + var4);
         if (var5 != null && !var5.isEmpty()) {
            try {
               byte[] var6 = Base64.getDecoder().decode(var5);
               Method var7 = ItemStack.class.getMethod("deserializeBytes", byte[].class);
               Object var8 = var7.invoke(null, var6);
               if (var8 instanceof ItemStack) {
                  var2[var4] = (ItemStack)var8;
               }
            } catch (Throwable var9) {
               throw new IllegalStateException("Enderchest-Slot " + var4 + " konnte nicht geladen werden; Original bleibt erhalten.", var9);
            }
         }
      }

      return var2;
   }

   private void saveCustomEnderChest(UUID var1, Inventory var2) {
      String var3 = var1 + ".slot.";
      Properties var4 = new Properties();
      var4.putAll(this.enderChestData);

      for (int var5 = 0; var5 < 54; var5++) {
         var4.remove(var3 + var5);
      }

      ItemStack[] var8 = var2.getContents();

      for (int var6 = 0; var6 < var8.length && var6 < 54; var6++) {
         ItemStack var7 = var8[var6];
         if (var7 != null && !var7.getType().isAir()) {
            var4.setProperty(var3 + var6, Base64.getEncoder().encodeToString(var7.serializeAsBytes()));
         }
      }

      this.saveProperties(var4, this.enderChestFile, "TPoD 54-Slot Enderchests");
      this.enderChestData.clear();
      this.enderChestData.putAll(var4);
   }

   private void loadEnderChestData() {
      if (this.enderChestFile != null && this.enderChestFile.exists()) {
         try (FileInputStream var1 = new FileInputStream(this.enderChestFile)) {
            this.enderChestData.load(var1);
         } catch (IOException var6) {
            throw new IllegalStateException("Enderchests konnten nicht geladen werden.", var6);
         }
      }
   }

   private void saveEnderChestData() {
      if (this.enderChestFile != null) {
         this.saveProperties(this.enderChestData, this.enderChestFile, "TPoD 54-Slot Enderchests");
      }
   }

   private void saveProperties(Properties var1, File var2, String var3) {
      try {
         Path var4 = var2.toPath();
         Files.createDirectories(var4.getParent());
         Path var5 = Files.createTempFile(var4.getParent(), ".save-", ".tmp");

         try {
            try (OutputStream var6 = Files.newOutputStream(var5)) {
               var1.store(var6, var3);
            }

            try {
               Files.move(var5, var4, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException var16) {
               Files.move(var5, var4, StandardCopyOption.REPLACE_EXISTING);
            }
         } finally {
            Files.deleteIfExists(var5);
         }
      } catch (IOException var19) {
         throw new IllegalStateException("Speichern fehlgeschlagen: " + var2, var19);
      }
   }

   private boolean isShulker(ItemStack var1) {
      return var1 != null && var1.getType() != Material.AIR && var1.getType().name().endsWith("SHULKER_BOX");
   }

   private String getLuckPermsPrefix(Player var1) {
      try {
         Class var2 = Class.forName("net.luckperms.api.LuckPermsProvider");
         Object var3 = var2.getMethod("get").invoke(null);
         Object var4 = var3.getClass().getMethod("getUserManager").invoke(var3);
         Object var5 = var4.getClass().getMethod("getUser", UUID.class).invoke(var4, var1.getUniqueId());
         if (var5 == null) {
            return "";
         }

         Object var6 = var5.getClass().getMethod("getCachedData").invoke(var5);
         Object var7 = var6.getClass().getMethod("getMetaData").invoke(var6);
         Object var8 = var7.getClass().getMethod("getPrefix").invoke(var7);
         return var8 == null ? "" : String.valueOf(var8);
      } catch (Throwable var9) {
         return "";
      }
   }

   private void refreshBuildReach(Player var1) {
      String var2 = this.getConfig().getString("worlds.build", "Bau-Welt");
      double var3 = var1.getWorld().getName().equalsIgnoreCase(var2)
         ? this.getConfig().getDouble("build-world.block-interaction-range", 6.5)
         : this.getConfig().getDouble("build-world.default-block-interaction-range", 4.5);
      AttributeInstance var5 = var1.getAttribute(Attribute.BLOCK_INTERACTION_RANGE);
      if (var5 != null) {
         var5.setBaseValue(var3);
      }
   }

   private boolean doubleJumpActive(Player var1) {
      return this.getConfig().getBoolean("lobby.double-jump.enabled", true) && this.isLobby(var1) && var1.getGameMode() == GameMode.SURVIVAL;
   }

   private void refreshDoubleJump(Player var1) {
      if (this.doubleJumpActive(var1)) {
         var1.setAllowFlight(true);
      } else if (var1.getGameMode() == GameMode.SURVIVAL) {
         var1.setAllowFlight(false);
      }
   }

   private boolean isLobby(Player var1) {
      return var1.getWorld().getName().equalsIgnoreCase(this.getConfig().getString("worlds.lobby", "Lobby"));
   }

   private GameMode parseGameMode(String var1) {
      switch (var1.toLowerCase(Locale.ROOT)) {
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

   private String prettyMode(GameMode var1) {
      switch (var1) {
         case SURVIVAL:
            return "Survival";
         case CREATIVE:
            return "Creative";
         case ADVENTURE:
            return "Adventure";
         case SPECTATOR:
            return "Spectator";
         default:
            return var1.name();
      }
   }

   private boolean hasPermission(CommandSender var1, String var2, String var3) {
      String var4 = this.getConfig().getString(var2, var3);
      return var2.startsWith("permissions.") && Ranks.ADMIN.contains(var2.substring(12))
         ? ((SmpCore)this).ranks.admin(var1)
         : var4 == null || var4.trim().isEmpty() || var1.hasPermission(var4);
   }

   private boolean noPermission(CommandSender var1) {
      var1.sendMessage(this.msg("messages.no-permission", "&cDazu hast du keine Berechtigung."));
      return true;
   }

   private String msg(String var1, String var2) {
      String var3 = this.getConfig().getString(var1, var2);
      if (var1.endsWith("-usage")) {
         var3 = var3.replaceFirst("(?i)^&c(?:Benutzung|Verwendung|Benutze): (?:&7)?", "&cNutze: &7");
      }

      return this.color(var3);
   }

   private String replace(String var1, String var2, String var3) {
      return var1.replace(var2, var3);
   }

   private String color(String var1) {
      return Style.color(var1);
   }

   private boolean validHomeName(String var1) {
      return var1 != null && var1.matches("[A-Za-z0-9_-]{1,32}");
   }

   protected String homeBase(UUID var1, String var2) {
      return var1 + ".homes." + var2;
   }

   protected String encode(String var1) {
      return Base64.getUrlEncoder().withoutPadding().encodeToString(var1.getBytes(StandardCharsets.UTF_8));
   }

   protected String decode(String var1) {
      try {
         return new String(Base64.getUrlDecoder().decode(var1), StandardCharsets.UTF_8);
      } catch (Exception var3) {
         return var1;
      }
   }

   protected Set<String> getHomeNames(UUID var1) {
      String var2 = var1 + ".homes.";
      HashSet var3 = new HashSet();

      for (String var5 : this.homes.stringPropertyNames()) {
         String var6;
         int var7;
         if (var5.startsWith(var2) && (var7 = (var6 = var5.substring(var2.length())).indexOf(46)) > 0) {
            var3.add(var6.substring(0, var7));
         }
      }

      return var3;
   }

   private String resolveHomeName(UUID var1, String[] var2) {
      Set var3 = this.getHomeNames(var1);
      if (var2.length > 0) {
         String var5 = this.encode(var2[0].toLowerCase(Locale.ROOT));
         return var3.contains(var5) ? var5 : null;
      }

      if (var3.size() == 1) {
         return (String)var3.iterator().next();
      }

      String var4 = this.encode("home");
      return var3.contains(var4) ? var4 : null;
   }

   protected void migrateLegacyHome(UUID var1) {
      String var2 = var1 + ".world";
      if (this.homes.containsKey(var2)) {
         String var3 = this.encode("home");
         String var4 = this.homeBase(var1, var3);
         this.homes.setProperty(var4 + ".name", "home");

         for (String var6 : Arrays.asList("world", "x", "y", "z", "yaw", "pitch")) {
            String var7 = this.homes.getProperty(var1 + "." + var6);
            if (var7 != null) {
               this.homes.setProperty(var4 + "." + var6, var7);
            }

            this.homes.remove(var1 + "." + var6);
         }

         this.saveHomes();
      }
   }

   private void loadHomes() {
      if (this.homesFile != null && this.homesFile.exists()) {
         try (FileInputStream var1 = new FileInputStream(this.homesFile)) {
            this.homes.load(var1);
         } catch (IOException var6) {
            throw new IllegalStateException("Homes konnten nicht geladen werden.", var6);
         }
      }
   }

   protected void saveHomes() {
      if (this.homesFile != null) {
         this.saveProperties(this.homes, this.homesFile, "TPoD Homes");
      }
   }

   public List<String> onTabComplete(CommandSender var1, Command var2, String var3, String[] var4) {
      String var5 = var2.getName().toLowerCase(Locale.ROOT);
      if (var5.equals("gm") && var4.length == 1) {
         return this.filter(var4[0], Arrays.asList("0", "1", "2", "3", "survival", "creative", "adventure", "spectator"));
      }

      if ((var5.equals("playsit") || var5.equals("invsee") || var5.equals("ec") || var5.equals("enderchest")) && var4.length == 1) {
         ArrayList var10 = new ArrayList();

         for (Player var12 : Bukkit.getOnlinePlayers()) {
            var10.add(var12.getName());
         }

         return this.filter(var4[0], var10);
      } else if ((var5.equals("home") || var5.equals("delhome")) && var1 instanceof Player && var4.length == 1) {
         Player var6 = (Player)var1;
         this.migrateLegacyHome(var6.getUniqueId());
         ArrayList var7 = new ArrayList();

         for (String var9 : this.getHomeNames(var6.getUniqueId())) {
            var7.add(this.homes.getProperty(this.homeBase(var6.getUniqueId(), var9) + ".name", this.decode(var9)));
         }

         return this.filter(var4[0], var7);
      } else {
         return var5.equals("tpod") && var4.length == 1 ? this.filter(var4[0], Collections.singletonList("reload")) : Collections.emptyList();
      }
   }

   private List<String> filter(String var1, List<String> var2) {
      String var3 = var1.toLowerCase(Locale.ROOT);
      ArrayList var4 = new ArrayList();

      for (String var6 : var2) {
         if (var6.toLowerCase(Locale.ROOT).startsWith(var3)) {
            var4.add(var6);
         }
      }

      return var4;
   }

   private static final class EnderChestSession {
      final UUID targetUuid;
      final Inventory inventory;
      final EnderChest physicalChest;

      EnderChestSession(UUID var1, Inventory var2, EnderChest var3) {
         this.targetUuid = var1;
         this.inventory = var2;
         this.physicalChest = var3;
      }
   }

   private static final class ShulkerSession {
      final ItemStack item;
      final Inventory inventory;
      final EquipmentSlot hand;

      ShulkerSession(ItemStack var1, Inventory var2, EquipmentSlot var3) {
         this.item = var1;
         this.inventory = var2;
         this.hand = var3;
      }
   }
}
