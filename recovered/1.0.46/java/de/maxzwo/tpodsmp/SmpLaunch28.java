package de.maxzwo.tpodsmp;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.logging.Level;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import org.bukkit.BanEntry;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.BanList.Type;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

final class SmpLaunch28 implements Listener {
   final SmpCore core;
   final Path journal;
   final Path done;
   final Path pendingFile;
   final Set<UUID> pending = new LinkedHashSet<>();
   final Set<UUID> force = new HashSet<>();
   boolean locked;
   boolean ready;

   SmpLaunch28(SmpCore core) throws Exception {
      this.core = core;
      this.journal = core.dir().resolve("launch-reset-29-backup");
      this.done = this.journal.resolve("completed.txt");
      this.pendingFile = this.journal.resolve("pending.txt");
      this.locked = core.getConfig().getBoolean("launch.worlds-locked", true);
      if (!Files.exists(this.done)) {
         this.prepare();
         this.clearVanillaBans();
      }

      if (Files.exists(this.pendingFile)) {
         for (String s : Files.readAllLines(this.pendingFile)) {
            if (!s.isBlank()) {
               this.pending.add(UUID.fromString(s));
            }
         }
      }

      this.ready = true;
      Bukkit.getPluginManager().registerEvents(this, core);
   }

   static Set<String> adminCommands(Set<String> old) {
      HashSet<String> result = new HashSet<>(old);
      result.remove("ec");
      result.remove("enderchest");
      result.add("vanish");
      result.add("adminworlds");
      return Set.copyOf(result);
   }

   static void atomic(Path p, byte[] content) throws IOException {
      Files.createDirectories(p.getParent());
      Path t = Files.createTempFile(p.getParent(), ".smp28-", ".tmp");

      try {
         Files.write(t, content);

         try {
            Files.move(t, p, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(t, p, StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(t);
      }
   }

   static void replace(Path from, Path to) throws IOException {
      atomic(to, Files.readAllBytes(from));
   }

   static UUID uuidFile(Path p) {
      try {
         return UUID.fromString(p.getFileName().toString().split("\\.", 2)[0]);
      } catch (Exception e) {
         return null;
      }
   }

   static List<Path> files(Path dir) throws IOException {
      if (!Files.exists(dir)) {
         return List.of();
      }

      if (Files.isSymbolicLink(dir)) {
         throw new IOException("Symlink: " + dir);
      }

      try (Stream<Path> stream = Files.walk(dir)) {
         List<Path> all = stream.toList();

         for (Path p : all) {
            if (Files.isSymbolicLink(p)) {
               throw new IOException("Symlink: " + p);
            }
         }

         return all.stream().filter(x$0 -> Files.isRegularFile(x$0)).toList();
      }
   }

   static ListTag doubles(double... a) {
      ListTag list = new ListTag();

      for (double n : a) {
         list.add(DoubleTag.valueOf(n));
      }

      return list;
   }

   static ListTag floats(float... a) {
      ListTag list = new ListTag();

      for (float n : a) {
         list.add(FloatTag.valueOf(n));
      }

      return list;
   }

   Location lobby() {
      return this.core.getMultiverseSpawn(this.core.getConfig().getString("worlds.lobby", "Lobby"));
   }

   static void wipeTag(CompoundTag n, Location at) {
      SmpReset14.Plan.clearPlayer(n);

      for (String key : List.of(
         "inventory",
         "ender_items",
         "equipment",
         "ArmorItems",
         "HandItems",
         "active_effects",
         "ActiveEffects",
         "SelectedItem",
         "selected_item",
         "respawn",
         "RootVehicle",
         "root_vehicle"
      )) {
         n.remove(key);
      }

      n.put("Inventory", new ListTag());
      n.put("EnderItems", new ListTag());
      n.putInt("XpLevel", 0);
      n.putInt("XpTotal", 0);
      n.putFloat("XpP", 0.0F);
      n.putInt("playerGameType", 0);
      n.putInt("previousPlayerGameType", 0);
      n.put("Pos", doubles(at.getX(), at.getY(), at.getZ()));
      n.put("Rotation", floats(at.getYaw(), at.getPitch()));
      n.put("Motion", doubles(0.0, 0.0, 0.0));
      n.putFloat("Health", 20.0F);
      n.putInt("foodLevel", 20);
      n.putString("Dimension", at.getWorld().getKey().toString());
      n.putLong("WorldUUIDMost", at.getWorld().getUID().getMostSignificantBits());
      n.putLong("WorldUUIDLeast", at.getWorld().getUID().getLeastSignificantBits());
   }

   static void wipeProfile(JsonObject profile) {
      for (Entry<String, JsonElement> entry : profile.entrySet()) {
         if (!entry.getValue().isJsonObject()) {
            throw new IllegalArgumentException("Unbekanntes Multiverse-Profilformat");
         }

         JsonObject data = entry.getValue().getAsJsonObject();

         for (String field : List.of(
            "inventoryContents",
            "armorContents",
            "enderChestContents",
            "offHandItem",
            "lastLocation",
            "bedSpawnLocation",
            "experience",
            "exp",
            "level",
            "totalExperience",
            "potionEffects"
         )) {
            data.remove(field);
         }
      }
   }

   void prepare() throws Exception {
      if (!Bukkit.getOnlinePlayers().isEmpty()) {
         throw new IOException("Einmalreset erfordert einen vollständigen Neustart ohne eingeloggte Spieler.");
      }

      Location at = this.lobby();
      if (at != null && at.getWorld() != null) {
         Path staged = this.journal.resolve("staged");
         Path originals = this.journal.resolve("originals");
         Path manifest = this.journal.resolve("manifest.txt");
         Path root = Path.of("").toAbsolutePath().normalize();
         if (!Files.exists(manifest)) {
            Set<Path> playerDirs = new LinkedHashSet<>();
            Properties server = new Properties();

            try (InputStream in = Files.newInputStream(root.resolve("server.properties"))) {
               server.load(in);
            }

            Path base = root.resolve(server.getProperty("level-name", "world")).normalize();
            playerDirs.add(base.resolve("players/data"));
            playerDirs.add(base.resolve("playerdata"));

            for (World w : Bukkit.getWorlds()) {
               Path f = w.getWorldFolder().toPath().toAbsolutePath().normalize();
               playerDirs.add(f.resolve("players/data"));
               playerDirs.add(f.resolve("playerdata"));
            }

            Set<Path> dats = new LinkedHashSet<>();
            Set<Path> profiles = new LinkedHashSet<>();
            Set<UUID> ids = new LinkedHashSet<>();

            for (Path dir : playerDirs) {
               for (Path p : files(dir)) {
                  if (uuidFile(p) != null && p.getFileName().toString().matches("[0-9a-fA-F-]{36}\\.dat(_old)?")) {
                     dats.add(p);
                     ids.add(uuidFile(p));
                  }
               }
            }

            Path mvi = this.core.dir().toAbsolutePath().getParent().resolve("Multiverse-Inventories");

            for (String group : List.of("groups", "worlds")) {
               for (Path p : files(mvi.resolve(group))) {
                  if (uuidFile(p) != null && p.getFileName().toString().endsWith(".json")) {
                     profiles.add(p);
                     ids.add(uuidFile(p));
                  }
               }
            }

            for (OfflinePlayer p : Bukkit.getOfflinePlayers()) {
               if (p.hasPlayedBefore()) {
                  ids.add(p.getUniqueId());
               }
            }

            List<Path> modified = new ArrayList<>();

            for (Path p : dats) {
               Path rel = root.relativize(p.toAbsolutePath().normalize());
               if (rel.startsWith("..")) {
                  throw new IOException("Datei außerhalb Serverordner: " + p);
               }

               CompoundTag n = SmpReset14.read(p);
               wipeTag(n, at);
               Path t = staged.resolve(rel);
               Files.createDirectories(t.getParent());
               SmpReset14.write(n, t);
               modified.add(rel);
            }

            for (Path p : profiles) {
               Path rel = root.relativize(p.toAbsolutePath().normalize());
               if (rel.startsWith("..")) {
                  throw new IOException("Datei außerhalb Serverordner: " + p);
               }

               JsonObject profile = SmpReset14.Plan.profile(p);
               wipeProfile(profile);
               atomic(staged.resolve(rel), SmpReset14.GSON.toJson(profile).getBytes(StandardCharsets.UTF_8));
               modified.add(rel);
            }

            for (Path p : List.of(
               this.core.dir().resolve("enderchests.properties"),
               this.core.dir().resolveSibling("TPoD-Plugin").resolve("enderchests.properties"),
               this.core.dir().resolve("homes.properties"),
               this.core.dir().resolveSibling("TPoD-Plugin").resolve("homes.properties"),
               this.core.dir().resolve("punishments.yml"),
               this.core.dir().resolve("reports.yml"),
               this.core.dir().resolve("pvp-stats.yml")
            )) {
               if (Files.isRegularFile(p)) {
                  Path rel = root.relativize(p.toAbsolutePath().normalize());
                  atomic(staged.resolve(rel), new byte[0]);
                  modified.add(rel);
               }
            }

            Set<Path> statDirs = new LinkedHashSet<>();

            for (Path dir : playerDirs) {
               Path parent = dir.getParent();
               if (parent != null) {
                  for (String n : List.of("stats", "advancements")) {
                     statDirs.add(parent.resolve(n));
                     statDirs.add(parent.resolve("players").resolve(n));
                  }
               }
            }

            for (Path dir : statDirs) {
               for (Path p : files(dir)) {
                  if (uuidFile(p) != null && p.getFileName().toString().endsWith(".json")) {
                     Path rel = root.relativize(p.toAbsolutePath().normalize());
                     if (rel.startsWith("..")) {
                        throw new IOException("Datei außerhalb Serverordner: " + p);
                     }

                     if (!modified.contains(rel)) {
                        atomic(staged.resolve(rel), "{}".getBytes(StandardCharsets.UTF_8));
                        modified.add(rel);
                     }
                  }
               }
            }

            for (String n : List.of("banned-players.json", "banned-ips.json")) {
               Path p = root.resolve(n);
               if (Files.isRegularFile(p)) {
                  Path rel = Path.of(n);
                  atomic(staged.resolve(rel), "[]".getBytes(StandardCharsets.UTF_8));
                  modified.add(rel);
               }
            }

            for (Path rel : modified) {
               Path src = root.resolve(rel);
               Path backup = originals.resolve(rel);
               Files.createDirectories(backup.getParent());
               if (!Files.exists(backup)) {
                  Files.copy(src, backup);
               }
            }

            atomic(this.pendingFile, String.join("\n", ids.stream().map(UUID::toString).toList()).getBytes(StandardCharsets.UTF_8));
            atomic(manifest, String.join("\n", modified.stream().map(Path::toString).toList()).getBytes(StandardCharsets.UTF_8));
         }

         for (String line : Files.readAllLines(manifest)) {
            if (!line.isBlank()) {
               Path rel = Path.of(line).normalize();
               if (rel.isAbsolute() || rel.startsWith("..")) {
                  throw new IOException("Ungültiges Reset-Manifest");
               }

               if (!Files.isRegularFile(originals.resolve(rel))) {
                  throw new IOException("Original fehlt: " + rel);
               }

               replace(staged.resolve(rel), root.resolve(rel));
            }
         }

         atomic(this.done, ("Einmaliger Reset erfolgreich: " + Instant.now() + "\n").getBytes(StandardCharsets.UTF_8));
         this.core.getLogger().info("Einmalreset 1.0.29 abgeschlossen; Originaldaten: " + originals);
      } else {
         throw new IOException("Spawn-Welt fehlt: Reset noch nicht ausgeführt.");
      }
   }

   void clearVanillaBans() {
      for (Type type : List.of(Type.PROFILE, Type.IP)) {
         BanList list = Bukkit.getBanList(type);

         for (Object entry : new ArrayList(list.getBanEntries())) {
            BanEntry ban = (BanEntry)entry;
            list.pardon(ban.getBanTarget());
         }
      }
   }

   boolean survival(World w) {
      if (w == null) {
         return false;
      }

      String s = this.core.getConfig().getString("worlds.survival", "world");
      String n = w.getName();
      return n.equalsIgnoreCase(s) || n.equalsIgnoreCase(s + "_nether") || n.equalsIgnoreCase(s + "_the_end");
   }

   boolean bypass(Player p) {
      return this.core.ranks.rank(p) == 9
         || this.core.getConfig().getBoolean("launch.admin-modify-bypass", false)
            && this.core.ranks.admin(p)
            && this.core.ranks.modify.contains(p.getUniqueId());
   }

   boolean allowed(Player p, World to) {
      return this.force.contains(p.getUniqueId()) || !this.locked || this.bypass(p) || p.getWorld().equals(to);
   }

   void deny(Player p) {
      SmpCore.msg(p, "&cDie Welten sind momentan geschlossen.");
   }

   void clear(Player p) {
      p.closeInventory();
      p.setItemOnCursor(null);
      p.getInventory().clear();
      p.getInventory().setArmorContents(new ItemStack[4]);
      p.getInventory().setItemInOffHand(null);
      p.getEnderChest().clear();
      p.setExp(0.0F);
      p.setLevel(0);
      p.setTotalExperience(0);
      p.setRespawnLocation(null, true);

      for (PotionEffect effect : p.getActivePotionEffects()) {
         p.removePotionEffect(effect.getType());
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void join(PlayerJoinEvent e) {
      Player p = e.getPlayer();
      boolean reset = this.pending.contains(p.getUniqueId());
      if (reset || this.locked && !this.bypass(p) && !p.getWorld().getName().equalsIgnoreCase(this.core.getConfig().getString("worlds.lobby", "Lobby"))) {
         if (reset) {
            this.force.add(p.getUniqueId());
         }

         Bukkit.getScheduler().runTask(this.core, () -> {
            if (!p.isOnline()) {
               this.force.remove(p.getUniqueId());
            } else {
               try {
                  Location at = this.lobby();
                  if (at == null) {
                     throw new IllegalStateException("Spawn fehlt");
                  }

                  this.force.add(p.getUniqueId());
                  if (reset) {
                     this.clear(p);
                  }

                  if (!p.teleport(at, TeleportCause.PLUGIN)) {
                     throw new IllegalStateException("Spawn-Teleport blockiert");
                  }

                  if (reset) {
                     this.clear(p);
                     p.saveData();
                     this.pending.remove(p.getUniqueId());

                     try {
                        atomic(this.pendingFile, String.join("\n", this.pending.stream().map(UUID::toString).toList()).getBytes(StandardCharsets.UTF_8));
                     } catch (Exception ex) {
                        this.pending.add(p.getUniqueId());
                        throw ex;
                     }
                  }
               } catch (Exception ex) {
                  this.core.getLogger().log(Level.SEVERE, "Spawn/Reset für " + p.getName() + " fehlgeschlagen", ex);
                  p.kick(Style.text("&cDer einmalige Spieler-Reset konnte nicht abgeschlossen werden."));
               } finally {
                  this.force.remove(p.getUniqueId());
               }
            }
         });
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void teleport(PlayerTeleportEvent e) {
      if (e.getTo() != null) {
         if (!this.allowed(e.getPlayer(), e.getTo().getWorld())) {
            e.setCancelled(true);
            this.deny(e.getPlayer());
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void portal(PlayerPortalEvent e) {
      if (!this.survival(e.getFrom().getWorld())
         || e.getTo() == null
         || !this.survival(e.getTo().getWorld())
         || !this.allowed(e.getPlayer(), e.getTo().getWorld())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void entityPortal(EntityPortalEvent e) {
      if (!this.survival(e.getFrom().getWorld()) || e.getTo() == null || !this.survival(e.getTo().getWorld())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void ignite(PortalCreateEvent e) {
      if (!this.survival(e.getWorld())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void respawn(PlayerRespawnEvent e) {
      if (this.locked && !this.bypass(e.getPlayer()) && this.lobby() != null) {
         e.setRespawnLocation(this.lobby());
      }
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void pendingCommand(PlayerCommandPreprocessEvent e) {
      if (this.pending.contains(e.getPlayer().getUniqueId())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void ecBlock(PlayerInteractEvent e) {
      if (!this.survival(e.getPlayer().getWorld()) && e.getClickedBlock() != null && e.getClickedBlock().getType() == Material.ENDER_CHEST) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void commands(PlayerCommandSendEvent e) {
      if (!this.survival(e.getPlayer().getWorld())) {
         e.getCommands().removeIf(x -> Set.of("ec", "enderchest").contains(x.substring(x.lastIndexOf(58) + 1)));
      }

      e.getCommands().removeIf(x -> x.substring(x.lastIndexOf(58) + 1).equals("pvpkits"));
      if (!this.core.ranks.admin(e.getPlayer())) {
         e.getCommands().removeIf(x -> Set.of("invsee", "adminworlds", "adminweltreset").contains(x.substring(x.lastIndexOf(58) + 1)));
      }
   }

   boolean command(CommandSender s, String[] a) {
      if (!this.core.ranks.admin(s)) {
         return SmpCore.no(s);
      }

      if (a.length == 1 && Set.of("open", "close").contains(a[0].toLowerCase(Locale.ROOT))) {
         this.locked = a[0].equalsIgnoreCase("close");
         this.core.getConfig().set("launch.worlds-locked", this.locked);
         this.core.saveConfig();
         if (this.locked && this.lobby() != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
               if (!this.bypass(p) && !p.getWorld().equals(this.lobby().getWorld())) {
                  this.force.add(p.getUniqueId());

                  try {
                     p.teleport(this.lobby(), TeleportCause.PLUGIN);
                  } finally {
                     this.force.remove(p.getUniqueId());
                  }
               }
            }
         }

         for (Player p : Bukkit.getOnlinePlayers()) {
            p.updateCommands();
         }
      }

      SmpCore.msg(
         s,
         "&eWelten: "
            + (this.locked ? "&cgeschlossen" : "&aoffen")
            + "&7 | Reset ausstehend: "
            + this.pending.size()
            + " Spieler. /adminworlds open|close|status"
      );
      return true;
   }
}
