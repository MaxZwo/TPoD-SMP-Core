package de.maxzwo.tpodsmp;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import net.minecraft.core.BlockPos;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.Event.Result;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockCanBuildEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.scheduler.BukkitTask;

final class SmpWorldTools35 implements Listener {
   static final Set<String> BUILD = Set.of("bauhelfer", "bauwerkzeuge", "head", "kopf", "skull", "fill", "weather", "weater", "wetter", "daytime", "time");
   static final Set<String> SETTINGS = Set.of("weather", "weater", "wetter", "daytime", "time", "sun", "clear", "storm", "day", "night");
   static final Set<String> WEATHER = Set.of("weather", "weater", "wetter", "sun", "clear", "storm");
   static final Set<String> BUILD_PLAYER = Set.of("gm", "gamemode", "gm3", "daytime", "time", "day", "night");
   static final Set<String> HIDDEN = Set.of("bauwerkzeuge", "gm3", "gamemode");
   static final Set<Material> UNSAFE = Set.of(
      Material.COMMAND_BLOCK,
      Material.CHAIN_COMMAND_BLOCK,
      Material.REPEATING_COMMAND_BLOCK,
      Material.STRUCTURE_BLOCK,
      Material.JIGSAW,
      Material.STRUCTURE_VOID,
      Material.SPAWNER,
      Material.TRIAL_SPAWNER,
      Material.TNT,
      Material.END_PORTAL,
      Material.END_PORTAL_FRAME,
      Material.NETHER_PORTAL,
      Material.END_GATEWAY
   );
   final SmpCore core;
   final Map<UUID, PermissionAttachment> fillPerm = new HashMap<>();
   final Set<UUID> heads = new HashSet<>();
   final Map<UUID, BukkitTask> weatherTasks = new HashMap<>();

   SmpWorldTools35(SmpCore c) {
      this.core = c;
      Bukkit.getPluginManager().registerEvents(this, c);

      for (Player p : Bukkit.getOnlinePlayers()) {
         this.update(p);
      }

      for (World w : Bukkit.getWorlds()) {
         this.initWeather(w);
      }
   }

   static void clearWeather(World w) {
      w.setStorm(false);
      w.setThundering(false);
      w.setClearWeatherDuration(0);
   }

   void initWeather(World w) {
      if (BuildToolNpc120.build(w)) {
         if (w.getMaxHeight() <= 500) {
            this.core
               .getLogger()
               .warning(
                  "Bauwelt " + w.getName() + ": Die Dimension endet bei Y=" + (w.getMaxHeight() - 1) + ". Für Blöcke auf Y=500 muss die Dimension höher sein."
               );
         }

         w.setGameRule(GameRules.ADVANCE_WEATHER, false);
         clearWeather(w);
      }
   }

   @EventHandler
   public void weatherWorldLoad(WorldLoadEvent e) {
      this.initWeather(e.getWorld());
   }

   void timedWeather(World w, String kind, int ticks) {
      UUID id = w.getUID();
      BukkitTask old = this.weatherTasks.remove(id);
      if (old != null) {
         old.cancel();
      }

      w.setGameRule(GameRules.ADVANCE_WEATHER, false);
      w.setStorm(!kind.equals("clear"));
      w.setThundering(kind.equals("thunder"));
      w.setWeatherDuration(ticks);
      w.setThunderDuration(ticks);
      w.setClearWeatherDuration(kind.equals("clear") ? ticks : 0);
      if (!kind.equals("clear")) {
         this.weatherTasks.put(id, Bukkit.getScheduler().runTaskLater(this.core, () -> {
            this.weatherTasks.remove(id);
            World loaded = Bukkit.getWorld(id);
            if (loaded != null && BuildToolNpc120.build(loaded)) {
               clearWeather(loaded);
            }
         }, ticks));
      }
   }

   static boolean build(Player p) {
      return BuildToolNpc120.build(p.getWorld());
   }

   static boolean gate(boolean old, CommandSender s, String n) {
      return s instanceof Player p && build(p) && BUILD_PLAYER.contains(n) || old && allowedCommand(s, n);
   }

   static boolean allowedCommand(CommandSender s, String n) {
      return WEATHER.contains(n)
         ? s instanceof Player p && build(p) && BuildToolNpc120.core.ranks.admin(p)
         : !n.equals("fill") && (!BUILD.contains(n) || s instanceof Player p && build(p));
   }

   static boolean buildMode(Player p) {
      return build(p) && p.getGameMode() == GameMode.CREATIVE;
   }

   static String canonical(String text) {
      int colon = text.lastIndexOf(58);
      return text.substring(colon + 1).toLowerCase(Locale.ROOT);
   }

   static List<CommandBook.Entry> entries(List<CommandBook.Entry> entries, CommandBook b, Player p) {
      ArrayList<CommandBook.Entry> out = new ArrayList<>(entries);
      out.removeIf(e -> HIDDEN.contains(e.command()) || !allowedCommand(p, e.command()));
      if (build(p)) {
         out.replaceAll(
            e -> BUILD_PLAYER.contains(e.command())
               ? new CommandBook.Entry(
                  e.command(),
                  e.aliases(),
                  0,
                  e.command().equals("gm") ? "Wechselt zwischen allen vier Spielmodi in der Bauwelt." : e.description(),
                  e.usage(),
                  e.direct()
               )
               : e
         );
      }

      out.sort(Comparator.comparingInt(CommandBook.Entry::rank).thenComparing(CommandBook.Entry::command, String.CASE_INSENSITIVE_ORDER));
      return List.copyOf(out);
   }

   void update(Player p) {
      UUID id = p.getUniqueId();
      if (!this.fillPerm.containsKey(id)) {
         PermissionAttachment a = p.addAttachment(this.core, "minecraft.command.fill", false);
         if (a != null) {
            this.fillPerm.put(id, a);
            p.updateCommands();
         }
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void join(PlayerJoinEvent e) {
      Bukkit.getScheduler().runTask(this.core, () -> {
         if (e.getPlayer().isOnline()) {
            this.update(e.getPlayer());
         }
      });
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void world(PlayerChangedWorldEvent e) {
      this.update(e.getPlayer());
      e.getPlayer().updateCommands();
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void gamemode(PlayerGameModeChangeEvent e) {
      Player p = e.getPlayer();
      GameMode gm = e.getNewGameMode();
      Bukkit.getScheduler().runTask(this.core, () -> {
         if (p.isOnline()) {
            this.update(p);
            if (p.getGameMode() == gm) {
               modeBar(p, gm);
            }

            p.updateCommands();
         }
      });
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void quit(PlayerQuitEvent e) {
      Player p = e.getPlayer();
      PermissionAttachment a = this.fillPerm.remove(p.getUniqueId());
      if (a != null) {
         p.removeAttachment(a);
      }

      this.heads.remove(p.getUniqueId());
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void commands(PlayerCommandSendEvent e) {
      e.getCommands().removeIf(x -> !allowedCommand(e.getPlayer(), canonical(x)));
   }

   void close() {
      for (Player p : Bukkit.getOnlinePlayers()) {
         PermissionAttachment a = this.fillPerm.remove(p.getUniqueId());
         if (a != null) {
            p.removeAttachment(a);
         }
      }

      this.heads.clear();
   }

   static void modeBar(Player p, GameMode mode) {
      p.sendActionBar(Style.text("&eSpielmodus &8» &a" + switch (mode) {
         case CREATIVE -> "Kreativ";
         case SURVIVAL -> "Überleben";
         case ADVENTURE -> "Abenteuer";
         case SPECTATOR -> "Zuschauer";
         default -> throw new MatchException(null, null);
      }));
   }

   static GameMode parseMode(String s) {
      return switch (s.toLowerCase(Locale.ROOT)) {
         case "0", "survival", "s" -> GameMode.SURVIVAL;
         case "1", "creative", "c" -> GameMode.CREATIVE;
         case "2", "adventure", "a" -> GameMode.ADVENTURE;
         case "3", "spectator", "sp" -> GameMode.SPECTATOR;
         default -> null;
      };
   }

   boolean gm(CommandSender s, String n, String[] args) {
      if (this.core.ranks.rank(s) >= 6 || s instanceof Player p && build(p)) {
         boolean admin = this.core.ranks.admin(s);
         Player target = s instanceof Player p ? p : null;
         if (n.equals("gm3")) {
            if (target == null || args.length != 0) {
               return SmpCore.no(s);
            }

            if (this.core.pvp != null && this.core.pvp.blocked(target)) {
               return true;
            }

            GameMode next = target.getGameMode() == GameMode.SPECTATOR ? (build(target) ? GameMode.CREATIVE : GameMode.SURVIVAL) : GameMode.SPECTATOR;
            if (target.getGameMode() == next) {
               modeBar(target, next);
            } else {
               target.setGameMode(next);
            }

            return true;
         } else if (args.length >= 1 && args.length <= 2) {
            GameMode next = parseMode(args[0]);
            if (next == null) {
               SmpCore.msg(s, "&cUnbekannter Spielmodus.");
               return true;
            }

            if (args.length == 2) {
               if (!admin) {
                  return SmpCore.no(s);
               }

               target = Bukkit.getPlayerExact(args[1]);
               if (target == null) {
                  SmpCore.msg(s, "&cDieser Spieler ist nicht online.");
                  return true;
               }
            }

            if (target == null) {
               return SmpCore.no(s);
            }

            if (!admin && !build(target) && next != GameMode.SPECTATOR && next != GameMode.SURVIVAL) {
               return SmpCore.no(s);
            }

            if (this.core.pvp != null && this.core.pvp.blocked(target)) {
               return true;
            }

            if (target.getGameMode() == next) {
               modeBar(target, next);
            } else {
               target.setGameMode(next);
            }

            if (target.getGameMode() == next && s instanceof Player sender && !sender.equals(target)) {
               modeBar(sender, next);
            }

            return true;
         } else {
            SmpCore.msg(s, "&cNutze: &7/gm <0|1|2|3|survival|creative|adventure|spectator>" + (admin ? " [Spieler]" : ""));
            return true;
         }
      } else {
         return SmpCore.no(s);
      }
   }

   List<String> gmTabs(CommandSender s, String[] a) {
      if (this.core.ranks.rank(s) >= 6 || s instanceof Player p && build(p)) {
         boolean admin = this.core.ranks.admin(s);
         if (a.length == 1) {
            List<String> modes = !admin && !(s instanceof Player p && build(p))
               ? List.of("0", "3", "survival", "spectator")
               : List.of("0", "1", "2", "3", "survival", "creative", "adventure", "spectator");
            return modes.stream().filter(x -> x.startsWith(a[0].toLowerCase(Locale.ROOT))).toList();
         } else {
            return admin && a.length == 2
               ? Bukkit.getOnlinePlayers()
                  .stream()
                  .filter(px -> !this.core.vanish.hidden(s, px))
                  .<String>map(Player::getName)
                  .filter(x -> x.toLowerCase(Locale.ROOT).startsWith(a[1].toLowerCase(Locale.ROOT)))
                  .toList()
               : List.of();
         }
      } else {
         return List.of();
      }
   }

   static String parseWeather(String name) {
      return switch (name.toLowerCase(Locale.ROOT)) {
         case "clear", "clean", "sun", "sonne" -> "clear";
         case "rain", "regen" -> "rain";
         case "thunder", "storm", "gewitter" -> "thunder";
         default -> null;
      };
   }

   static Long parseTime(String value) {
      String v = value.toLowerCase(Locale.ROOT);

      return switch (v) {
         case "day", "tag", "sunrise" -> {
            Long var12 = 1000L;
            yield var12;
         }
         case "noon", "mittag" -> {
            Long var11 = 6000L;
            yield var11;
         }
         case "night", "nacht", "sunset" -> {
            Long var10 = 13000L;
            yield var10;
         }
         case "midnight", "mitternacht" -> {
            Long var9 = 18000L;
            yield var9;
         }
         default -> {
            label59: {
               Long var8;
               try {
                  long t = Long.parseLong(v);
                  var8 = t >= 0L && t < 24000L ? t : null;
               } catch (NumberFormatException ex) {
                  Object var4 = null;
                  yield var4;
                  break label59;
               }

               yield var8;
            }
         }
      };
   }

   boolean worldSetting(CommandSender s, String name, String[] args) {
      if (s instanceof Player p && build(p)) {
         World w = p.getWorld();
         String n = name.toLowerCase(Locale.ROOT);
         boolean weather = Set.of("weather", "weater", "wetter", "sun", "clear", "storm").contains(n);
         if (!weather) {
            boolean shortcut = Set.of("day", "night").contains(n);
            String value = shortcut
               ? n
               : (args.length == 0 ? "day" : (args.length == 1 ? args[0] : (args.length == 2 && args[0].equalsIgnoreCase("set") ? args[1] : null)));
            Long time = value == null ? null : parseTime(value);
            if ((!shortcut || args.length == 0) && time != null) {
               w.setTime(time);

               p.sendActionBar(Style.text("&eTageszeit &8» &a" + switch (time.intValue()) {
                  case 1000 -> "Tag";
                  case 6000 -> "Mittag";
                  case 13000 -> "Nacht";
                  case 18000 -> "Mitternacht";
                  default -> String.valueOf(time);
               }));
               return true;
            } else {
               SmpCore.msg(p, "&cNutze: &7/daytime [day|noon|night|midnight|0-23999]");
               return true;
            }
         } else {
            if (!this.core.ranks.admin(p)) {
               return SmpCore.no(s);
            }

            boolean shortcut = Set.of("sun", "clear", "storm").contains(n);
            if ((!shortcut || args.length == 0) && (shortcut || args.length != 0 && args.length <= 2)) {
               String kind = parseWeather(shortcut ? n : args[0]);
               int ticks = 6000;
               if (args.length == 2) {
                  try {
                     int seconds = Integer.parseInt(args[1]);
                     if (seconds < 1 || seconds > 3600) {
                        throw new NumberFormatException();
                     }

                     ticks = seconds * 20;
                  } catch (NumberFormatException ex) {
                     SmpCore.msg(p, "&cDie Dauer muss zwischen 1 und 3600 Sekunden liegen.");
                     return true;
                  }
               }

               if (kind == null) {
                  SmpCore.msg(p, "&cNutze: &7/weather <clear|rain|thunder> [Sekunden]");
                  return true;
               }

               this.timedWeather(w, kind, ticks);

               p.sendActionBar(Style.text("&eWetter &8» &a" + switch (kind) {
                  case "clear" -> "Klar";
                  case "rain" -> "Regen";
                  default -> "Gewitter";
               }));
               return true;
            } else {
               SmpCore.msg(p, "&cNutze: &7/weather <clear|rain|thunder> [Sekunden]");
               return true;
            }
         }
      } else {
         return SmpCore.no(s);
      }
   }

   List<String> worldTabs(CommandSender s, String n, String[] args) {
      if (s instanceof Player p && build(p) && args.length != 0 && (!WEATHER.contains(n) || this.core.ranks.admin(p))) {
         List<String> options = Set.of("weather", "weater", "wetter").contains(n)
            ? (args.length == 1 ? List.of("clear", "rain", "thunder") : List.of())
            : (
               Set.of("daytime", "time").contains(n)
                  ? (
                     args.length == 1
                        ? List.of("day", "noon", "night", "midnight", "set")
                        : (args.length == 2 && args[0].equalsIgnoreCase("set") ? List.of("day", "noon", "night", "midnight") : List.of())
                  )
                  : List.of()
            );
         return options.stream().filter(x -> x.startsWith(args[args.length - 1].toLowerCase(Locale.ROOT))).toList();
      } else {
         return List.of();
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void worldCommand(PlayerCommandPreprocessEvent e) {
      Player p = e.getPlayer();
      if (build(p)) {
         String[] words = e.getMessage().substring(1).trim().split("\\s+");
         String root = words[0].toLowerCase(Locale.ROOT);
         if (!root.contains(":") || root.startsWith("minecraft:") || root.startsWith("tpod-smp-core:")) {
            String n = canonical(root);
            if (SETTINGS.contains(n)) {
               e.setCancelled(true);
               this.worldSetting(p, n, Arrays.copyOfRange(words, 1, words.length));
            }
         }
      }
   }

   boolean head(CommandSender s, String[] a) {
      if (!(s instanceof Player p && buildMode(p))) {
         return SmpCore.no(s);
      } else if (a.length == 1 && a[0].matches("[A-Za-z0-9_]{3,16}")) {
         UUID id = p.getUniqueId();
         if (!this.heads.add(id)) {
            SmpCore.msg(p, "&7Dein letzter Kopf wird noch geladen.");
            return true;
         } else {
            Player online = Bukkit.getPlayerExact(a[0]);
            if (online != null) {
               this.heads.remove(id);
               this.giveHead(p, online.getPlayerProfile(), online.getName());
               return true;
            } else {
               String requested = a[0];
               Bukkit.createPlayerProfile(requested).update().orTimeout(12L, TimeUnit.SECONDS).whenComplete((profile, error) -> {
                  if (this.core.isEnabled()) {
                     Bukkit.getScheduler().runTask(this.core, () -> {
                        if (this.heads.remove(id) && p.isOnline() && buildMode(p)) {
                           if (error == null && profile != null && profile.getUniqueId() != null && !profile.getTextures().isEmpty()) {
                              this.giveHead(p, profile, profile.getName() == null ? requested : profile.getName());
                           } else {
                              SmpCore.msg(p, "&cDieser Spielerkopf konnte nicht geladen werden.");
                           }
                        }
                     });
                  }
               });
               return true;
            }
         }
      } else {
         SmpCore.msg(p, "&cNutze: &7/head <Spielername>");
         return true;
      }
   }

   static ItemStack headItem(PlayerProfile profile, String name) {
      ItemStack i = new ItemStack(Material.PLAYER_HEAD);
      SkullMeta m = (SkullMeta)i.getItemMeta();
      m.setOwnerProfile(profile);
      m.displayName(Style.text("&e" + name + "'s Kopf").decoration(TextDecoration.ITALIC, false));
      i.setItemMeta(m);
      return i;
   }

   void giveHead(Player p, PlayerProfile profile, String name) {
      if (buildMode(p)) {
         HashMap<Integer, ItemStack> leftovers = p.getInventory().addItem(new ItemStack[]{headItem(profile, name)});
         if (!leftovers.isEmpty()) {
            SmpCore.msg(p, "&cDein Inventar ist voll.");
         } else {
            p.playSound(p.getLocation(), Sound.BLOCK_STONE_BREAK, 1.0F, 1.0F);
            p.showTitle(
               Title.title(
                  Style.text("&a✔"),
                  Style.text("&7&oKopf erhalten: &e" + name),
                  Times.times(Duration.ofMillis(250L), Duration.ofMillis(1750L), Duration.ofMillis(500L))
               )
            );
         }
      }
   }

   static long volume(BlockPos a, BlockPos b) {
      try {
         return Math.multiplyExact(
            Math.multiplyExact(Math.abs((long)a.getX() - b.getX()) + 1L, Math.abs((long)a.getY() - b.getY()) + 1L), Math.abs((long)a.getZ() - b.getZ()) + 1L
         );
      } catch (ArithmeticException ex) {
         return Long.MAX_VALUE;
      }
   }

   String guardFill(Player p, BlockPos a, BlockPos b, Material material, boolean nbt) {
      if (!buildMode(p)) {
         return "&cDiese Aktion ist nur im Kreativmodus der Bauwelt verfügbar.";
      }

      if (material != null && (material.isBlock() || material == Material.AIR) && !UNSAFE.contains(material) && (!nbt || this.core.ranks.admin(p))) {
         World w = p.getWorld();
         int x0 = Math.min(a.getX(), b.getX());
         int x1 = Math.max(a.getX(), b.getX());
         int y0 = Math.min(a.getY(), b.getY());
         int y1 = Math.max(a.getY(), b.getY());
         int z0 = Math.min(a.getZ(), b.getZ());
         int z1 = Math.max(a.getZ(), b.getZ());
         int limit = Math.min(32768, (Integer)Optional.ofNullable((Integer)w.getGameRuleValue(GameRules.MAX_BLOCK_MODIFICATIONS)).orElse(32768));
         if (volume(a, b) > limit) {
            return "&cDer Bereich ist zu groß (maximal " + limit + " Blöcke).";
         }

         if (y0 >= w.getMinHeight()
            && y1 <= 500
            && y1 < w.getMaxHeight()
            && w.getWorldBorder().isInside(new Location(w, x0 + 0.5, y0, z0 + 0.5))
            && w.getWorldBorder().isInside(new Location(w, x1 + 0.5, y1, z1 + 0.5))) {
            for (int x = x0 >> 4; x <= x1 >> 4; x++) {
               for (int z = z0 >> 4; z <= z1 >> 4; z++) {
                  if (!w.isChunkLoaded(x, z)) {
                     return "&cDer ganze Bereich muss geladen sein.";
                  }
               }
            }

            if (BuildShowcase121.cases
               .values()
               .stream()
               .anyMatch(c -> c.world.equals(w.getUID()) && c.x >= x0 && c.x <= x1 && c.z >= z0 && c.z <= z1 && c.y <= y1 && c.y + 1 >= y0)) {
               return "&cIm Bereich befindet sich eine Vitrine.";
            }

            if (BuildHolograms35.intersects(w, x0, y0, z0, x1, y1, z1)) {
               return "&cIm Bereich befindet sich ein eigenes Hologramm.";
            }

            if (Bukkit.getPluginManager().isPluginEnabled("WorldGuard") && (!this.core.ranks.admin(p) || !this.core.ranks.modify.contains(p.getUniqueId()))) {
               RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
               LocalPlayer local = WorldGuardPlugin.inst().wrapPlayer(p);

               for (int x = x0; x <= x1; x++) {
                  for (int z = z0; z <= z1; z++) {
                     for (int y = y0; y <= y1; y++) {
                        com.sk89q.worldedit.util.Location at = BukkitAdapter.adapt(new Location(w, x, y, z));
                        if (!query.testBuild(at, local, new StateFlag[]{Flags.BLOCK_PLACE}) || !query.testBuild(at, local, new StateFlag[]{Flags.BLOCK_BREAK})) {
                           return "&cDu hast nicht im gesamten Bereich Baurechte.";
                        }
                     }
                  }
               }
            }

            return null;
         } else {
            return "&cDer Bereich liegt außerhalb der Weltgrenze.";
         }
      } else {
         return "&cDieser Block oder Block-NBT ist hier nicht erlaubt.";
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void fill(PlayerCommandPreprocessEvent e) {
      String raw = e.getMessage().substring(1).trim();
      String[] words = raw.split("\\s+");
      if (words.length != 0) {
         boolean blocked = canonical(words[0]).equals("fill");
         if (canonical(words[0]).equals("execute")) {
            for (int i = 1; i + 1 < words.length; i++) {
               if (words[i].equalsIgnoreCase("run") && canonical(words[i + 1]).equals("fill")) {
                  blocked = true;
               }
            }
         }

         if (blocked) {
            e.setCancelled(true);
            SmpCore.msg(e.getPlayer(), "&cDieser Befehl ist deaktiviert.");
         }
      }
   }

   static boolean above(Block b) {
      return b.getY() > 500 && BuildToolNpc120.build(b.getWorld());
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void ceilingUse(PlayerInteractEvent e) {
      if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null && e.getItem() != null) {
         Block b = e.getClickedBlock();
         if (b.getY() >= 500 && BuildToolNpc120.build(b.getWorld())) {
            Material m = e.getItem().getType();
            if (m.isBlock() || m.name().endsWith("_BUCKET") || m == Material.ARMOR_STAND || m == Material.ITEM_FRAME || m == Material.GLOW_ITEM_FRAME) {
               if (b.getY() + e.getBlockFace().getModY() > 500 && !b.isReplaceable()) {
                  e.setUseItemInHand(Result.DENY);
                  e.getPlayer().sendActionBar(Style.text("&cDie maximale Bauhöhe beträgt Y=500."));
               }
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void multiCeiling(BlockMultiPlaceEvent e) {
      if (e.getReplacedBlockStates().stream().anyMatch(s -> s.getY() > 500 && BuildToolNpc120.build(s.getWorld()))) {
         e.setBuild(false);
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void pistonCeiling(BlockPistonExtendEvent e) {
      if (e.getDirection() == BlockFace.UP
         && BuildToolNpc120.build(e.getBlock().getWorld())
         && (e.getBlock().getY() >= 500 || e.getBlocks().stream().anyMatch(b -> b.getY() >= 500))) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void spreadCeiling(BlockFromToEvent e) {
      if (above(e.getToBlock())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void growthCeiling(StructureGrowEvent e) {
      if (BuildToolNpc120.build(e.getWorld()) && e.getBlocks().stream().anyMatch(s -> s.getY() > 500)) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void growCeiling(BlockGrowEvent e) {
      if (above(e.getBlock())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void entityCeiling(EntityChangeBlockEvent e) {
      if (above(e.getBlock()) && !e.getTo().isAir()) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void buildHeight(BlockPlaceEvent e) {
      if (BuildToolNpc120.build(e.getBlockPlaced().getWorld())) {
         if (e.getBlockPlaced().getY() > 500 || e instanceof BlockMultiPlaceEvent m && m.getReplacedBlockStates().stream().anyMatch(b -> b.getY() > 500)) {
            e.setBuild(false);
            e.setCancelled(true);
            SmpCore.msg(e.getPlayer(), "&cDie maximale Bauhöhe beträgt Y=500.");
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void canBuildHeight(BlockCanBuildEvent e) {
      if (BuildToolNpc120.build(e.getBlock().getWorld()) && e.getBlock().getY() > 500) {
         e.setBuildable(false);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void bucketHeight(PlayerBucketEmptyEvent e) {
      if (BuildToolNpc120.build(e.getBlock().getWorld()) && e.getBlock().getY() > 500) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void itemName(ItemSpawnEvent e) {
      if (BuildToolNpc120.build(e.getEntity().getWorld())) {
         BuildToolNpc120.floatingName(e.getEntity());
      }
   }
}
