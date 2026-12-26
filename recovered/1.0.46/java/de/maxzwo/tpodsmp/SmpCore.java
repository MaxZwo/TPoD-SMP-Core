package de.maxzwo.tpodsmp;

import com.google.common.cache.Cache;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.session.AbstractSessionManager;
import com.sk89q.worldguard.session.SessionManager;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.regex.Matcher;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent.Status;
import org.bukkit.packs.ResourcePack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

public final class SmpCore extends TPoDPluginV254 implements Listener {
   static final String DISCORD = "https://discord.gg/BYWewmdskT";
   NameTags109 nameTags;
   SmpPresentation35 presentation35;
   SmpWorldTools35 worldTools35;
   BuildHolograms35 holograms35;
   SmpUtilities34 utilities;
   SmpModeLabels34 modeLabels;
   Ranks ranks;
   HomeMenus home;
   Travel travel;
   Punishments punish;
   Reports reports;
   Maintenance maintenance;
   Visualizer visualizer;
   Vanish vanish;
   Streamer stream;
   CommandBook book;
   SmpReset14 reset;
   AdminDialogs106 dialogs;
   SmpLaunch28 launch;
   SmpPvp28 pvp;
   SmpSnapshots29 snapshots;
   boolean baseEnabled;
   boolean snapshotFailed;
   final Map<UUID, Long> jumps = new HashMap<>();
   static final UUID PACK_ID = UUID.nameUUIDFromBytes("TPoD-SMP:30643de23ecfd104726120e6767db0bb32d88bcd".getBytes(StandardCharsets.UTF_8));
   final Set<UUID> packRequests = ConcurrentHashMap.newKeySet();
   final Set<UUID> packLoaded = ConcurrentHashMap.newKeySet();
   static final String PACK_URL = "https://raw.githubusercontent.com/MaxZwo/TPoD-SMP-Core/40f994e8f626973d27652924cb38ae7c1efab8c5/resourcepack/TPoD-SMP-Ressourcenpaket-1.14.zip";
   final Set<UUID> packFallback = ConcurrentHashMap.newKeySet();

   Path dir() {
      return this.getDataFolder().toPath();
   }

   static void msg(CommandSender s, String m) {
      s.sendMessage(Style.text(m));
   }

   static boolean no(CommandSender s) {
      msg(
         s,
         s instanceof Player ? "&cDieser Befehl existiert nicht!\n&8• &7Alle für dich ausführbaren Befehle: &e/befehle" : "&cDafür hast du keine Berechtigung."
      );
      return true;
   }

   OfflinePlayer known(String name) {
      Player p = Bukkit.getPlayerExact(name);
      if (p != null) {
         return p;
      }

      try {
         UUID id = UUID.fromString(name);
         OfflinePlayer o = Bukkit.getOfflinePlayer(id);
         if (o.hasPlayedBefore() || this.ranks.ranks.containsKey(id)) {
            return o;
         }
      } catch (Exception var7) {
      }

      for (OfflinePlayer o : Bukkit.getOfflinePlayers()) {
         if (o.getName() != null && o.getName().equalsIgnoreCase(name)) {
            return o;
         }
      }

      return null;
   }

   boolean bedrock(UUID id) {
      for (String[] a : new String[][]{
         {"floodgate", "org.geysermc.floodgate.api.FloodgateApi", "getInstance", "isFloodgatePlayer"},
         {"Geyser-Spigot", "org.geysermc.geyser.api.GeyserApi", "api", "isBedrockPlayer"}
      }) {
         Plugin p = Bukkit.getPluginManager().getPlugin(a[0]);
         if (p != null && p.isEnabled()) {
            try {
               Class<?> c = Class.forName(a[1], true, p.getClass().getClassLoader());
               if (Boolean.TRUE.equals(c.getMethod(a[3], UUID.class).invoke(c.getMethod(a[2]).invoke(null), id))) {
                  return true;
               }
            } catch (Exception | LinkageError var8) {
            }
         }
      }

      return false;
   }

   void migrateOld() throws IOException {
      Path old = this.dir().resolveSibling("TPoD-Plugin");
      Files.createDirectories(this.dir());

      for (String n : List.of("config.yml", "homes.properties", "enderchests.properties")) {
         Path from = old.resolve(n);
         Path to = this.dir().resolve(n);
         if (Files.isRegularFile(from) && !Files.exists(to)) {
            Files.copy(from, to);
         }
      }
   }

   static String inviteText(String text) {
      return text.replaceAll(
         "(?i)(?:https?://)?(?:www\\.)?(?:discord\\.gg/|discord(?:app)?\\.com/invite/)[a-z0-9_-]+", Matcher.quoteReplacement("https://discord.gg/BYWewmdskT")
      );
   }

   void migrateDiscordInvite() {
      for (Entry<String, Object> entry : new LinkedHashMap(this.getConfig().getValues(true)).entrySet()) {
         Object value = entry.getValue();
         if (value instanceof String text) {
            String next = inviteText(text);
            if (!text.equals(next)) {
               this.getConfig().set(entry.getKey(), next);
            }
         } else if (value instanceof List<?> list) {
            ArrayList<Object> updated = new ArrayList<>((Collection<? extends Object>)list);
            boolean changed = false;

            for (int i = 0; i < updated.size(); i++) {
               if (updated.get(i) instanceof String text) {
                  String next = inviteText(text);
                  if (!text.equals(next)) {
                     updated.set(i, next);
                     changed = true;
                  }
               }
            }

            if (changed) {
               this.getConfig().set(entry.getKey(), updated);
            }
         }
      }
   }

   public void onLoad() {
      try {
         super.onLoad();
         if (Bukkit.getPluginManager().getPlugin("TPoD-Core") != null || Bukkit.getPluginManager().getPlugin("TPoD-Plugin") != null) {
            this.getLogger().severe("SMP-Weltvorlagen nicht ausgeführt: anderer TPoD-Core vorhanden.");
            this.snapshotFailed = true;
            return;
         }

         this.snapshots = new SmpSnapshots29(this);
         this.snapshots.beforeWorlds();
         BuildHeight44.prepare(this);
      } catch (Exception | LinkageError ex) {
         this.snapshotFailed = true;
         this.getLogger().log(Level.SEVERE, "Weltvorlage konnte nicht sicher verarbeitet werden.", ex);
      }
   }

   @Override
   public void onEnable() {
      try {
         if (this.snapshotFailed) {
            Bukkit.shutdown();
            throw new IllegalStateException("Start zum Schutz der Weltvorlage gestoppt.");
         }

         if (Bukkit.getPluginManager().isPluginEnabled("TPoD-Core")) {
            throw new IllegalStateException("TPoD-SMP-Core darf nicht mit dem Hauptserver-Core laufen.");
         }

         if (Bukkit.getPluginManager().isPluginEnabled("TPoD-Plugin")) {
            throw new IllegalStateException("Alte TPoD-Plugin-JAR zuerst herausnehmen; Ordner behalten.");
         }

         this.migrateOld();
         this.ranks = new Ranks(this);

         try {
            this.launch = new SmpLaunch28(this);
         } catch (Exception e) {
            this.getLogger().log(Level.SEVERE, "SMP-Start zum Schutz der Reset-Daten gestoppt.", e);
            Bukkit.shutdown();
            throw e;
         }

         super.onEnable();
         this.baseEnabled = true;
         YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
            new InputStreamReader(Objects.requireNonNull(this.getResource("moderation511-defaults.yml")), StandardCharsets.UTF_8)
         );

         for (String key : defaults.getKeys(true)) {
            if (!defaults.isConfigurationSection(key)) {
               this.getConfig().addDefault(key, defaults.get(key));
            }
         }

         this.getConfig().options().copyDefaults(true);
         this.migrateDiscordInvite();
         this.getConfig().addDefault("worlds.pvp", "pvp");
         this.getConfig().addDefault("launch.worlds-locked", true);
         this.getConfig().addDefault("launch.admin-modify-bypass", false);
         this.getConfig().set("permissions.enderchest", "");
         this.getConfig().set("sit.player-head-right-click", false);
         String sv = this.getConfig().getString("worlds.survival", "world");
         this.getConfig().set("enderchest.allowed-worlds", List.of(sv, sv + "_nether", sv + "_the_end"));
         String dm = this.getConfig().getString("discord.message", "&8► &bDiscord &8» &bhttps://discord.gg/BYWewmdskT");
         dm = dm.replaceAll("(?i)https?://(?:www\\.)?(?:discord\\.gg/|discord(?:app)?\\.com/invite/)[a-z0-9_-]+", "https://discord.gg/BYWewmdskT");
         if (!dm.contains("https://discord.gg/BYWewmdskT")) {
            dm = "&8► &bDiscord &8» &bhttps://discord.gg/BYWewmdskT";
         }

         this.getConfig().set("discord.message", dm);
         this.getConfig().set("features.discord-url", "https://discord.gg/BYWewmdskT");
         this.saveConfig();
         this.nameTags = new NameTags109(this);
         this.home = new HomeMenus(this);
         this.travel = new Travel(this);
         this.punish = new Punishments(this);
         this.reports = new Reports(this);
         this.maintenance = new Maintenance(this);
         this.dialogs = new AdminDialogs106(this, this.maintenance);

         for (Listener l : List.of(this.ranks, this.home, this.travel, this.punish, this.reports, this.maintenance, new CommandMessages106(this))) {
            Bukkit.getPluginManager().registerEvents(l, this);
         }

         QuietWorldGuard663.install(this);
         Npcs.install(this);
         SmpNpc27.install(this);
         BuildToolNpc120.install(this);
         this.holograms35 = new BuildHolograms35(this);
         SmpNpc27.install33(this);
         this.pvp = new SmpPvp28(this);
         new SmpSafety32(this);
         ProtocolGate.install(this);
         this.installVisualizer();
         this.vanish = new Vanish(this);
         this.vanish.start();
         this.stream = new Streamer(this);
         this.stream.start();
         this.utilities = new SmpUtilities34(this);
         this.modeLabels = new SmpModeLabels34(this);
         this.presentation35 = new SmpPresentation35(this);
         this.worldTools35 = new SmpWorldTools35(this);
         BuildHeight44.listen(this);
         Bukkit.getPluginManager().registerEvents(new OwnerInventory43(this), this);
         new SmpPolish33(this);
         this.book = new CommandBook(this);
         this.reset = new SmpReset14(this);
         this.getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player px : Bukkit.getOnlinePlayers()) {
               this.ranks.refresh(px);
            }
         }, 20L, 20L);

         for (Player p : Bukkit.getOnlinePlayers()) {
            this.ranks.apply(p);
         }

         if (!Files.exists(this.dir().resolve("migration-notes.txt"))) {
            this.saveResource("migration-notes.txt", false);
         }

         AmpSystemChat119.install(this);
         this.getLogger().info("TPoD-SMP-Core " + this.getPluginMeta().getVersion() + " aktiv. Datenordner: " + this.dir());
      } catch (Exception | LinkageError e) {
         this.getLogger().log(Level.SEVERE, "SMP-Start abgebrochen, keine Datenverzeichnisse gelöscht.", e);
         Bukkit.getPluginManager().disablePlugin(this);
      }
   }

   @Override
   public void onDisable() {
      HeightWarnings46.close(this);
      AmpSystemChat119.uninstall();
      if (this.baseEnabled) {
         if (this.worldTools35 != null) {
            this.worldTools35.close();
            this.worldTools35 = null;
         }

         if (this.holograms35 != null) {
            this.holograms35.close();
            this.holograms35 = null;
         }

         if (this.presentation35 != null) {
            this.presentation35.close();
            this.presentation35 = null;
         }

         if (this.utilities != null) {
            this.utilities.close();
            this.utilities = null;
         }

         if (this.modeLabels != null) {
            this.modeLabels.close();
            this.modeLabels = null;
         }

         if (this.pvp != null) {
            this.pvp.close();
            this.pvp = null;
         }

         if (this.stream != null) {
            this.stream.close();
            this.stream = null;
         }

         if (this.vanish != null) {
            this.vanish.close();
            this.vanish = null;
         }

         if (this.visualizer != null) {
            this.visualizer.close();
            this.visualizer = null;
         }

         for (Player p : Bukkit.getOnlinePlayers()) {
            p.closeInventory();
         }

         BuildToolNpc120.close();
         Npcs.close();
         if (this.nameTags != null) {
            this.nameTags.close();
         }

         if (this.ranks != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
               if (this.ranks.modify.contains(p.getUniqueId())) {
                  this.wg(p, false);
               }
            }

            this.ranks.close();
         }

         super.onDisable();
         this.baseEnabled = false;
      }
   }

   @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
   @Override
   public void onChat(AsyncPlayerChatEvent e) {
      super.onChat(e);
      if (this.getConfig().getBoolean("chat.enabled", true)) {
         e.setMessage(Style.color(e.getMessage()));
      }
   }

   void installVisualizer() {
      if (Bukkit.getPluginManager().getPlugin("TPoD-SMP-Visualizer") != null) {
         this.getLogger().warning("Alte separate Visualizer-JAR entfernen. Die integrierte Auswahlvisualisierung bleibt bis dahin aus.");
      } else if (!Bukkit.getPluginManager().isPluginEnabled("FastAsyncWorldEdit") && !Bukkit.getPluginManager().isPluginEnabled("WorldEdit")) {
         this.getLogger().info("WorldEdit/FAWE fehlt; nur Auswahlvisualisierung deaktiviert.");
      } else {
         try {
            this.visualizer = new Visualizer(this);
            this.visualizer.start();
         } catch (Exception | LinkageError e) {
            if (this.visualizer != null) {
               this.visualizer.close();
               this.visualizer = null;
            }

            this.getLogger().warning("Auswahlvisualisierung nicht verfügbar: " + e);
         }
      }
   }

   static void showModifyTitle(Player p, boolean on) {
      p.showTitle(
         Title.title(
            Style.text("&aModify"),
            Style.text("&8► " + (on ? "&a&oAktiviert" : "&c&oDeaktiviert")),
            Times.times(Duration.ofMillis(500L), Duration.ofMillis(2250L), Duration.ofMillis(750L))
         )
      );
   }

   void wg(Player p, boolean on) {
      if (Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) {
         try {
            SessionManager manager = WorldGuard.getInstance().getPlatform().getSessionManager();
            LocalPlayer local = WorldGuardPlugin.inst().wrapPlayer(p);
            manager.get(local).setBypassDisabled(!on);

            try {
               Field f = AbstractSessionManager.class.getDeclaredField("bypassCache");
               f.setAccessible(true);
               if (f.get(manager) instanceof Cache<?, ?> c) {
                  c.invalidateAll();
               }
            } catch (ReflectiveOperationException | RuntimeException var8) {
            }

            manager.resetState(local);
            manager.get(local).setBypassDisabled(!on);
         } catch (Exception | LinkageError e) {
            this.getLogger().warning("WorldGuard-Modify: " + e);
         }
      }
   }

   String modeSuffix(Player p) {
      return (this.vanish == null ? "" : this.vanish.suffix(p)) + (this.stream == null ? "" : this.stream.suffix(p));
   }

   boolean tab(Player p, String badge) {
      try {
         Plugin t = Bukkit.getPluginManager().getPlugin("TAB");
         Class<?> api = Class.forName("me.neznamy.tab.api.TabAPI", true, t.getClass().getClassLoader());
         Object instance = api.getMethod("getInstance").invoke(null);
         Object player = api.getMethod("getPlayer", UUID.class).invoke(instance, p.getUniqueId());
         if (player == null) {
            return false;
         }

         Object format = api.getMethod("getTabListFormatManager").invoke(instance);
         Class<?> tabPlayer = Class.forName("me.neznamy.tab.api.TabPlayer", true, t.getClass().getClassLoader());
         if (format == null) {
            return false;
         }

         if (format != null) {
            Class<?> f = Class.forName("me.neznamy.tab.api.tablist.TabListFormatManager", true, t.getClass().getClassLoader());
            f.getMethod("setPrefix", tabPlayer, String.class).invoke(format, player, Style.color(badge + " "));
            f.getMethod("setName", tabPlayer, String.class).invoke(format, player, "§f" + p.getName());
            f.getMethod("setSuffix", tabPlayer, String.class).invoke(format, player, Style.color(this.modeSuffix(p)));
         }

         Object sorting = api.getMethod("getSortingManager").invoke(instance);
         if (sorting != null) {
            Class<?> f = Class.forName("me.neznamy.tab.api.tablist.SortingManager", true, t.getClass().getClassLoader());
            String team = String.format(Locale.ROOT, "%02d%08x", 9 - this.ranks.rank(p), p.getEntityId());
            String current = (String)f.getMethod("getForcedTeamName", tabPlayer).invoke(sorting, player);
            if (!team.equals(current)) {
               f.getMethod("forceTeamName", tabPlayer, String.class).invoke(sorting, player, team);
            }
         }

         Object header = api.getMethod("getHeaderFooterManager").invoke(instance);
         if (header != null) {
            Class<?> f = Class.forName("me.neznamy.tab.api.tablist.HeaderFooterManager", true, t.getClass().getClassLoader());
            f.getMethod("setHeaderAndFooter", tabPlayer, String.class, String.class)
               .invoke(header, player, Style.color(Presentation105.header(this, p)), Style.color(Presentation105.footer(this, p)));
         }

         return true;
      } catch (Exception | LinkageError e) {
         return false;
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
      String n = cmd.getName().toLowerCase(Locale.ROOT);
      if (this.ranks == null) {
         return true;
      }

      if (!n.equals("playsit") && this.ranks.commandAllowed(s, n) && (!Set.of("adminweltreset", "adminkits").contains(n) || this.ranks.admin(s))) {
         try {
            if (n.equals("invsee") && s instanceof Player owner && this.ranks.rank(owner) == 9 && a.length == 1) {
               return OwnerInventory43.open(this, owner, a[0]);
            } else if (SmpWorldTools35.SETTINGS.contains(n) && s instanceof Player p && SmpWorldTools35.build(p)) {
               return this.worldTools35.worldSetting(s, n, a);
            } else {
               if (Set.of("spawn", "lobby", "survival", "bau-welt", "rang", "discord", "sit", "sun", "clear", "storm", "night", "day").contains(n)
                  && a.length != 0) {
                  CommandMessages106.usage(s, "/" + n);
                  return true;
               }

               if (n.equals("chatclear")) {
                  return SmpChat36.clear(this, s, a);
               }

               if (SmpUtilities34.COMMANDS.contains(n)) {
                  return this.utilities.command(s, n, a);
               }

               if (n.equals("discord")) {
                  s.sendMessage(Style.text("&8► &bDiscord &8» &bhttps://discord.gg/BYWewmdskT").clickEvent(ClickEvent.openUrl("https://discord.gg/BYWewmdskT")));
                  return true;
               }

               if (n.equals("adminworlds")) {
                  return this.launch.command(s, a);
               }

               if (n.equals("adminweltreset")) {
                  return this.snapshots.command(s, a);
               }

               if (n.equals("adminkits")) {
                  return this.pvp.resetCommand(s, a);
               }

               if (n.equals("pvp")) {
                  return s instanceof Player player && a.length == 0 ? this.pvp.join(player) : true;
               }

               if (n.equals("pvpkits")) {
                  if (s instanceof Player player && a.length == 0) {
                     this.pvp.menu(player);
                  }

                  return true;
               } else {
                  if (n.equals("ec") && s instanceof Player player) {
                     if (!this.launch.survival(player.getWorld())) {
                        msg(s, "&cDie Enderchest ist nur in der Survival-Welt verfügbar.");
                        return true;
                     }

                     if (a.length > 0 && !this.ranks.admin(s)) {
                        return no(s);
                     }
                  }

                  if (n.equals("befehle")) {
                     return this.book.command(s, a);
                  }

                  if (n.equals("adminrest")) {
                     return this.reset.command(s, a);
                  }

                  if (n.equals("vanish")) {
                     boolean result = this.vanish.command(s, a);
                     if (this.modeLabels != null) {
                        this.modeLabels.tick();
                     }

                     return result;
                  } else {
                     if (Set.of("gm3", "gm", "gamemode").contains(n)) {
                        return this.worldTools35.gm(s, n, a);
                     }

                     if (n.equals("bauhelfer")) {
                        if (s instanceof Player p && BuildToolNpc120.allowed(p) && a.length == 0) {
                           BuildTools121.open(p, 0);
                           return true;
                        } else {
                           return no(s);
                        }
                     } else {
                        if (n.equals("head")) {
                           return this.worldTools35.head(s, a);
                        }

                        if (Streamer.COMMANDS.contains(n)) {
                           boolean result = this.stream.command(s, n, a);
                           if (this.vanish != null) {
                              this.vanish.reconcile();
                           }

                           if (this.modeLabels != null) {
                              this.modeLabels.tick();
                           }

                           return result;
                        } else {
                           if (n.equals("rang")) {
                              msg(s, "&bDein Rang &8» " + this.ranks.label(this.ranks.rank(s)));
                              return true;
                           }

                           if (n.equals("adminrang")) {
                              if (a.length == 2) {
                                 this.ranks.assign(s, a[0], a[1]);
                              } else if (a.length == 1 && s instanceof Player p) {
                                 OfflinePlayer target = this.known(a[0]);
                                 if (target == null) {
                                    throw new IllegalArgumentException("Unbekannter Spieler.");
                                 }

                                 this.dialogs.rank(p, target);
                              } else {
                                 CommandMessages106.usage(s, "/adminrang <Spieler> [Rang]");
                              }

                              return true;
                           } else if (n.equals("smpmigration")) {
                              if (a.length == 1 && a[0].equalsIgnoreCase("luckperms")) {
                                 this.ranks.importLp(s);
                              } else if (a.length >= 1 && a[0].equalsIgnoreCase("advancedban")) {
                                 this.punish.importAdvancedBan(s, a.length == 2 && a[1].equalsIgnoreCase("confirm"));
                              } else {
                                 msg(s, "&e/smpmigration luckperms | advancedban [confirm]");
                              }

                              return true;
                           } else {
                              if (n.equals("adminnpc")) {
                                 Npcs.command(s, a);
                                 return true;
                              }

                              if (this.maintenance.commands.contains(n)) {
                                 this.maintenance.command(s, n, a);
                                 return true;
                              }

                              if (this.reports.commands.contains(n)) {
                                 return this.reports.command(s, n, a);
                              }

                              if (this.punish.commands.contains(n)) {
                                 this.punish.command(s, n, a);
                                 return true;
                              }

                              if (s instanceof Player p) {
                                 if (Set.of("spawn", "lobby", "survival", "bau-welt").contains(n)) {
                                    String key = switch (n) {
                                       case "survival" -> "survival";
                                       case "bau-welt" -> "build";
                                       default -> "lobby";
                                    };
                                    FileConfiguration var26 = this.getConfig();
                                    String var10001 = "worlds." + key;

                                    String w = var26.getString(var10001, switch (key) {
                                       case "build" -> "Bau-Welt";
                                       case "survival" -> "world";
                                       default -> "Lobby";
                                    });
                                    Presentation105.teleport(
                                       this,
                                       p,
                                       n.equals("survival") && this.reset != null && this.reset.useFreshSurvivalSpawn() && Bukkit.getWorld(w) != null
                                          ? Bukkit.getWorld(w).getSpawnLocation()
                                          : this.getMultiverseSpawn(w),
                                       "&e&l►",
                                       "&7&oZu " + Presentation105.worldName(this, w) + " teleportiert...",
                                       0.7F
                                    );
                                    return true;
                                 }

                                 if (n.equals("modify")) {
                                    if (a.length != 0) {
                                       msg(p, "&cNutze: &7/modify");
                                       return true;
                                    }

                                    boolean on = !this.ranks.modify.remove(p.getUniqueId());
                                    if (on) {
                                       this.ranks.modify.add(p.getUniqueId());
                                       if (this.pvp != null) {
                                          this.pvp.clearCombat(p.getUniqueId());
                                       }
                                    }

                                    this.ranks.apply(p);
                                    this.wg(p, on);
                                    if (!on) {
                                       this.mode(p);
                                    }

                                    showModifyTitle(p, on);
                                    return true;
                                 }

                                 if (this.home.commands.contains(n)) {
                                    return this.home.command(p, n, a);
                                 }

                                 if (this.travel.commands.contains(n)) {
                                    return this.travel.command(p, n, a);
                                 }
                              }

                              return super.onCommand(s, cmd, label, a);
                           }
                        }
                     }
                  }
               }
            }
         } catch (Exception e) {
            String m = e.getMessage();
            if (e instanceof NumberFormatException) {
               CommandMessages106.usage(s, cmd.getUsage().isBlank() ? "/" + n : cmd.getUsage());
            } else if (m != null && m.startsWith("/")) {
               CommandMessages106.usage(s, m);
            } else {
               msg(s, "&c" + (m == null ? "Aktion fehlgeschlagen." : m));
            }

            if (e instanceof IllegalArgumentException
               || e instanceof IllegalStateException
               || !n.equals("adminmotd") && !n.equals("adminrang") && !this.punish.commands.contains(n) && !this.reports.commands.contains(n)) {
               this.getLogger().fine(n + ": " + e);
            } else {
               this.getLogger().log(Level.WARNING, n + ": " + e.getMessage(), e);
            }

            return true;
         }
      } else {
         return no(s);
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
      String n = c.getName();
      if (SmpWorldTools35.SETTINGS.contains(n) && s instanceof Player p && SmpWorldTools35.build(p)) {
         return this.worldTools35.worldTabs(s, n, a);
      } else {
         if (SmpUtilities34.COMMANDS.contains(n)) {
            return List.of();
         }

         if (n.equals("gm3")) {
            return List.of();
         }

         if (Set.of("gm", "gamemode").contains(n)) {
            return this.worldTools35.gmTabs(s, a);
         }

         if (n.equals("bauhelfer")) {
            return List.of();
         }

         if (n.equals("head")) {
            return s instanceof Player p && SmpWorldTools35.build(p) && a.length == 1
               ? Bukkit.getOnlinePlayers()
                  .stream()
                  .filter(x -> !this.vanish.hidden(s, x))
                  .<String>map(Player::getName)
                  .filter(x -> x.toLowerCase(Locale.ROOT).startsWith(a[0].toLowerCase(Locale.ROOT)))
                  .toList()
               : List.of();
         }

         if (n.equals("vanish") || n.equals("befehle") || n.equals("pvp") || n.equals("pvpkits")) {
            return List.of();
         }

         if (n.equals("adminweltreset")) {
            return this.ranks != null && this.ranks.admin(s) ? this.snapshots.tabs(a) : List.of();
         }

         if (n.equals("adminkits")) {
            return this.ranks != null && this.ranks.admin(s) ? this.pvp.resetTabs(s, a) : List.of();
         }

         if (n.equals("adminworlds")) {
            return this.ranks != null && this.ranks.admin(s) && a.length == 1 ? List.of("open", "close", "status") : List.of();
         }

         if (Streamer.COMMANDS.contains(n)) {
            return this.stream == null ? List.of() : this.stream.tabs(s, n, a);
         }

         if (this.ranks != null && this.ranks.commandAllowed(s, n)) {
            List<String> v = null;
            if (n.equals("adminrest")) {
               return a.length == 1 ? List.of("confirm", "cancel").stream().filter(x -> x.startsWith(a[0].toLowerCase(Locale.ROOT))).toList() : List.of();
            }

            if (n.equals("adminrang")) {
               v = a.length == 2 ? Ranks.NAMES : Bukkit.getOnlinePlayers().stream().<String>map(Player::getName).toList();
            }

            if (n.equals("adminnpc")) {
               v = Npcs.complete(a);
            }

            if (n.equals("smpmigration")) {
               v = a.length == 1 ? List.of("luckperms", "advancedban") : List.of("confirm");
            }

            if (n.equals("adminmotd")) {
               v = List.of("1", "2");
            }

            if (Set.of("wartungsarbeiten", "adminserverneustart").contains(n)) {
               v = List.of("open", "close", "status");
            }

            if (n.equals("adminwhitelist")) {
               v = a.length == 1 ? List.of("add", "remove", "list") : Bukkit.getOnlinePlayers().stream().<String>map(Player::getName).toList();
            }

            if (!this.travel.commands.contains(n) || Set.of("tpa", "tpahere").contains(n) && a.length == 1) {
               if (this.punish.commands.contains(n) || this.travel.commands.contains(n) || this.reports.commands.contains(n)) {
                  v = Bukkit.getOnlinePlayers().stream().<String>map(Player::getName).toList();
               }

               if (s instanceof Player p && this.home.commands.contains(n)) {
                  v = a.length == 2 ? List.of("confirm") : this.home.names(p);
               }

               if (v == null) {
                  return super.onTabComplete(s, c, l, a);
               }

               String prefix = a.length == 0 ? "" : a[a.length - 1].toLowerCase(Locale.ROOT);
               return v.stream().filter(x -> (this.vanish == null || !this.vanish.hiddenName(s, x)) && x.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
            } else {
               return List.of();
            }
         } else {
            return List.of();
         }
      }
   }

   @Override
   public void onPlayerRightClick(PlayerInteractEntityEvent e) {
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void first(PlayerJoinEvent e) {
      Player p = e.getPlayer();
      this.wg(p, false);
      if (!p.hasPlayedBefore()) {
         Bukkit.getScheduler().runTaskLater(this, () -> {
            if (p.isOnline()) {
               p.performCommand("spawn");
            }
         }, 1L);
      }

      Bukkit.getScheduler().runTask(this, () -> {
         if (p.isOnline()) {
            this.mode(p);
            this.sendPack(p);
            p.updateCommands();
         }
      });
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void worldMode(PlayerChangedWorldEvent e) {
      this.mode(e.getPlayer());
      this.wg(e.getPlayer(), this.ranks.modify.contains(e.getPlayer().getUniqueId()));
   }

   void mode(Player p) {
      if (p.getGameMode() != GameMode.SPECTATOR || this.ranks.rank(p) < 6) {
         if (p.getWorld().getName().equalsIgnoreCase(this.getConfig().getString("worlds.build", "Bau-Welt"))) {
            p.setGameMode(GameMode.CREATIVE);
         } else if (!this.ranks.admin(p) || !this.ranks.modify.contains(p.getUniqueId())) {
            p.setGameMode(GameMode.SURVIVAL);
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void gameMode(PlayerGameModeChangeEvent e) {
      Player p = e.getPlayer();
      if (!this.ranks.admin(p) && !SmpWorldTools35.build(p)) {
         if (e.getNewGameMode() != GameMode.SPECTATOR) {
            if (e.getNewGameMode() != (SmpPolish33.build(this, p) ? GameMode.CREATIVE : GameMode.SURVIVAL)) {
               e.setCancelled(true);
            }
         } else {
            if (this.ranks.rank(p) < 6 || this.pvp != null && this.pvp.fighting(p.getUniqueId())) {
               e.setCancelled(true);
            }
         }
      }
   }

   @EventHandler
   public void leave(PlayerQuitEvent e) {
      this.wg(e.getPlayer(), false);
      this.jumps.remove(e.getPlayer().getUniqueId());
      this.packFallback.remove(e.getPlayer().getUniqueId());
      this.packRequests.remove(e.getPlayer().getUniqueId());
      this.packLoaded.remove(e.getPlayer().getUniqueId());
      if (this.dialogs != null) {
         this.dialogs.pending.remove(e.getPlayer().getUniqueId());
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void pad(PlayerMoveEvent e) {
      Player p = e.getPlayer();
      if (e.getTo() != null && p.getWorld().getName().equalsIgnoreCase(this.getConfig().getString("worlds.lobby", "Lobby"))) {
         Block b = e.getTo().getBlock();
         if (b.getType() == Material.LIGHT_WEIGHTED_PRESSURE_PLATE && b.getRelative(0, -1, 0).getType() == Material.GOLD_BLOCK) {
            long now = System.currentTimeMillis();
            if (this.jumps.getOrDefault(p.getUniqueId(), 0L) <= now) {
               this.jumps.put(p.getUniqueId(), now + 1800L);
               Vector v = p.getLocation().getDirection().setY(0).normalize().multiply(1.7).setY(1.0);
               p.setFallDistance(0.0F);
               p.setVelocity(v);
               p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1.0F, 1.3F);
            }
         }
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void fall(EntityDamageEvent e) {
      if (e.getEntity() instanceof Player p
         && e.getCause() == DamageCause.FALL
         && p.getWorld().getName().equalsIgnoreCase(this.getConfig().getString("worlds.lobby", "Lobby"))) {
         e.setCancelled(true);
      }
   }

   boolean javaPack(Player p) {
      return !this.bedrock(p.getUniqueId())
         && (this.packLoaded.contains(p.getUniqueId()) || this.getConfig().getBoolean("resource-pack.assume-installed", false));
   }

   void sendPack(Player p) {
      if (p.isOnline() && !this.bedrock(p.getUniqueId())) {
         ResourcePack server = Bukkit.getServerResourcePack();
         if (server == null || server.getUrl().isBlank()) {
            String url = this.getConfig().getString("resource-pack.url", "").trim();
            String sha = this.getConfig().getString("resource-pack.sha1", "").trim();
            if (!url.isBlank()
               && !url.equals(
                  "https://raw.githubusercontent.com/MaxZwo/TPoD-SMP-Core/40f994e8f626973d27652924cb38ae7c1efab8c5/resourcepack/TPoD-SMP-Ressourcenpaket-1.14.zip"
               )
               && "30643de23ecfd104726120e6767db0bb32d88bcd".equalsIgnoreCase(sha)) {
               if (this.packRequests.add(p.getUniqueId())) {
                  this.offer(p, url);
               }
            } else {
               this.fallback(p);
            }
         } else if (!"30643de23ecfd104726120e6767db0bb32d88bcd".equalsIgnoreCase(server.getHash())) {
            if (!server.getUrl().toLowerCase(Locale.ROOT).contains("tpod-smp-ressourcenpaket")
               && !"644d18d5e1156547e651792cca36e3a8edcaaf1a".equalsIgnoreCase(server.getHash())) {
               this.getLogger().warning("Abweichendes Serverpaket: resource-pack und resource-pack-sha1 in server.properties prüfen.");
            } else {
               this.fallback(p);
            }
         }
      }
   }

   void fallback(Player p) {
      if (p.isOnline() && !this.bedrock(p.getUniqueId()) && !this.packLoaded.contains(p.getUniqueId()) && this.packFallback.add(p.getUniqueId())) {
         this.offer(
            p, "https://raw.githubusercontent.com/MaxZwo/TPoD-SMP-Core/40f994e8f626973d27652924cb38ae7c1efab8c5/resourcepack/TPoD-SMP-Ressourcenpaket-1.14.zip"
         );
      }
   }

   void offer(Player p, String url) {
      try {
         URI uri = URI.create(url);
         if (uri.getHost() == null || !Set.of("http", "https").contains(uri.getScheme())) {
            throw new IllegalArgumentException("Direkte ZIP-URL erforderlich");
         }

         p.setResourcePack(
            PACK_ID,
            url,
            HexFormat.of().parseHex("30643de23ecfd104726120e6767db0bb32d88bcd"),
            Style.text("&eTPoD SMP Ressourcenpaket"),
            this.getConfig().getBoolean("resource-pack.required", false)
         );
      } catch (Exception ex) {
         if (!url.equals(
            "https://raw.githubusercontent.com/MaxZwo/TPoD-SMP-Core/40f994e8f626973d27652924cb38ae7c1efab8c5/resourcepack/TPoD-SMP-Ressourcenpaket-1.14.zip"
         )) {
            this.fallback(p);
         } else {
            this.getLogger().warning("Ressourcenpaket konnte nicht angeboten werden: " + ex.getMessage());
         }
      }
   }

   @EventHandler
   public void pack(PlayerResourcePackStatusEvent e) {
      ResourcePack serverPack = Bukkit.getServerResourcePack();
      boolean fromServer = serverPack != null && serverPack.getId().equals(e.getID());
      if (PACK_ID.equals(e.getID()) || fromServer) {
         if (fromServer && !"30643de23ecfd104726120e6767db0bb32d88bcd".equalsIgnoreCase(serverPack.getHash())) {
            if (e.getStatus() != Status.ACCEPTED) {
               this.getLogger().warning("Server-Ressourcenpaket: " + e.getStatus() + "; SHA1 entspricht nicht SMP-Pack 1.14.");
            }
         } else {
            switch (e.getStatus()) {
               case SUCCESSFULLY_LOADED:
                  this.packLoaded.add(e.getPlayer().getUniqueId());
                  this.getLogger().info("SMP-Ressourcenpaket 1.14 geladen: " + e.getPlayer().getName());
               case ACCEPTED:
               case DOWNLOADED:
                  break;
               case FAILED_DOWNLOAD:
               case INVALID_URL:
                  Player player = e.getPlayer();
                  if (this.packLoaded.contains(player.getUniqueId())) {
                     return;
                  }

                  if (!this.packFallback.contains(player.getUniqueId())) {
                     Bukkit.getScheduler().runTask(this, () -> this.fallback(player));
                  } else if (!fromServer) {
                     this.getLogger().warning("SMP-Ressourcenpaket 1.14: GitHub-Download fehlgeschlagen für " + player.getName());
                  }
                  break;
               default:
                  this.packLoaded.remove(e.getPlayer().getUniqueId());
                  this.getLogger()
                     .warning("SMP-Ressourcenpaket 1.14: " + e.getPlayer().getName() + " – " + e.getStatus() + " (direkte ZIP-URL und SHA1 prüfen)");
            }

            if (this.presentation35 != null) {
               this.presentation35.update(e.getPlayer());
            } else {
               this.ranks.refresh(e.getPlayer());
            }
         }
      }
   }
}
