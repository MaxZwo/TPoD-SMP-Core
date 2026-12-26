package de.maxzwo.tpodsmp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent.Result;
import org.bukkit.plugin.Plugin;

final class SmpReset14 implements Listener {
   static final Map<String, String> DIMS = Map.of("world", "overworld", "world_nether", "the_nether", "world_the_end", "the_end");
   static final Set<String> DIMENSIONS = Set.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end");
   static final Set<String> MODES = Set.of("SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR");
   static final Set<String> ITEMS = Set.of("inventoryContents", "armorContents", "enderChestContents", "offHandItem");
   static final SecureRandom RANDOM = new SecureRandom();
   static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   final SmpCore core;
   final Map<String, SmpReset14.Challenge> codes = new HashMap<>();
   final Set<UUID> pending = new HashSet<>();
   final Path pendingFile;
   final Path marker;
   final Path completed;
   volatile boolean stopping;

   SmpReset14(SmpCore var1) throws IOException {
      this.core = var1;
      this.pendingFile = var1.dir().resolve("smp-reset-pending-spawn.txt");
      this.marker = var1.dir().resolve("smp-reset-IN-PROGRESS.txt");
      this.completed = var1.dir().resolve("smp-reset-complete.txt");
      if (Files.exists(this.marker)) {
         this.stopping = true;
         var1.getLogger().severe("Unvollständiger SMP-Reset! Keine Spieler zugelassen. Sicherung und " + this.marker + " prüfen.");
      }

      if (Files.exists(this.pendingFile)) {
         try {
            for (String var3 : Files.readAllLines(this.pendingFile)) {
               if (!var3.isBlank()) {
                  this.pending.add(UUID.fromString(var3.trim()));
               }
            }
         } catch (Exception var4) {
            this.stopping = true;
            var1.getLogger().severe("Reset-Spielerliste fehlerhaft; Zugang gesperrt: " + var4);
         }
      }

      Bukkit.getPluginManager().registerEvents(this, var1);
      if (Files.exists(this.completed) && !this.spawnAcknowledged()) {
         Bukkit.getScheduler().runTask(var1, this::newSpawns);
      }
   }

   static void require(boolean var0, String var1) throws IOException {
      if (!var0) {
         throw new IOException(var1);
      }
   }

   static void say(CommandSender var0, String var1) {
      SmpCore.msg(var0, var1);
   }

   static String actor(CommandSender var0) {
      return var0 instanceof Player var1 ? var1.getUniqueId().toString() : (var0 instanceof RemoteConsoleCommandSender ? "rcon" : "console");
   }

   boolean command(CommandSender var1, String[] var2) {
      if (this.core.ranks.rank(var1) != 9) {
         return SmpCore.no(var1);
      }

      if (this.stopping) {
         say(var1, "&cEin Reset läuft bereits oder muss überprüft werden.");
         return true;
      }

      String var3 = actor(var1);
      if (var2.length == 1 && var2[0].equalsIgnoreCase("cancel")) {
         this.codes.remove(var3);
         say(var1, "&aSMP-Reset abgebrochen.");
         return true;
      }

      try {
         if (var2.length == 0) {
            SmpReset14.Plan var11 = this.plan();
            String var12 = String.format(Locale.ROOT, "%05d", 10000 + RANDOM.nextInt(90000));
            this.codes.put(var3, new SmpReset14.Challenge(var12, System.nanoTime() + 30000000000L));
            say(var1, "&c&lACHTUNG: SURVIVAL-RESET");
            say(var1, "&7world, world_nether, world_the_end &cund alle dortigen Inventare, Enderchests und Homes werden zurückgesetzt.");
            say(var1, "&7Lobby, Bauwelt, Ränge und XP bleiben erhalten. Alte Welten werden gesichert.");
            say(var1, "&7Server wird danach heruntergefahren. Erst nach Erfolgsmeldung wieder starten.");
            say(var1, "&eBestätige innerhalb von 30 Sekunden: &f/adminrest confirm " + var12);
            return true;
         }

         if (var2.length == 2 && var2[0].equalsIgnoreCase("confirm")) {
            SmpReset14.Challenge var4 = this.codes.remove(var3);
            if (var4 != null && System.nanoTime() <= var4.expiry() && var4.code().equals(var2[1])) {
               SmpReset14.Plan var5 = this.plan();
               MinecraftServer var6 = MinecraftServer.getServer();
               Class.forName(SmpReset14.Plan.Change.class.getName(), true, SmpReset14.Plan.class.getClassLoader());
               Thread var7 = new Thread(() -> {
                  PrintStream var2x = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);

                  try {
                     if (!var6.hasFullyShutdown) {
                        var2x.println("[TPoD-SMP-Core] Reset abgebrochen: kein vollständig abgeschlossener Paper-Shutdown.");
                        return;
                     }

                     var5.execute();
                     var2x.println("[TPoD-SMP-Core] SMP-RESET ERFOLGREICH. Server kann wieder gestartet werden.");
                  } catch (Throwable var10x) {
                     Throwable var3x = var10x;
                     var2x.println("[TPoD-SMP-Core] SMP-Reset NICHT erfolgreich: " + var10x);
                     var10x.printStackTrace(var2x);

                     try (PrintWriter var4x = new PrintWriter(Files.newBufferedWriter(var5.base.resolve("smp-reset-last-error.txt")))) {
                        var3x.printStackTrace(var4x);
                     } catch (IOException var9x) {
                     }
                  }
               }, "TPoD-SMP-Reset");
               Runtime.getRuntime().addShutdownHook(var7);
               this.stopping = true;
               this.codes.clear();
               Bukkit.broadcast(Style.text("&cDer Survival-Server wird zurückgesetzt. &7Der Server fährt jetzt herunter."));

               for (Player var9 : new ArrayList(Bukkit.getOnlinePlayers())) {
                  var9.closeInventory();
                  var9.kick(Style.text("&cSurvival-Reset &8» &7Der Server wird neu vorbereitet."));
               }

               Bukkit.shutdown();
               return true;
            } else {
               say(var1, "&cCode falsch oder abgelaufen. Starte /adminrest erneut.");
               return true;
            }
         } else {
            say(var1, "&cNutze: &e/adminrest &7oder &e/adminrest cancel");
            return true;
         }
      } catch (Exception | LinkageError var10) {
         say(var1, "&cSMP-Reset nicht gestartet: &7" + var10.getMessage());
         this.core.getLogger().warning("Reset-Vorprüfung: " + var10);
         return true;
      }
   }

   SmpReset14.Plan plan() throws Exception {
      require(Bukkit.getMinecraftVersion().equals("26.3"), "Reset ist ausschließlich für Paper 26.3 freigegeben.");
      require(this.core.getConfig().getString("worlds.survival", "").equals("world"), "Survival-Welt heißt nicht world.");
      require(
         DIMS.keySet().containsAll(this.core.getConfig().getStringList("enderchest.allowed-worlds"))
            && !this.core.getConfig().getStringList("enderchest.allowed-worlds").isEmpty(),
         "SMP-Enderchests sind nicht eindeutig Survival zugeordnet."
      );
      World var1 = Bukkit.getWorld(this.core.getConfig().getString("worlds.lobby", "Lobby"));
      World var2 = Bukkit.getWorld(this.core.getConfig().getString("worlds.build", "Bau-Welt"));
      require(
         var1 != null && var2 != null && !DIMS.containsKey(var1.getName()) && !DIMS.containsKey(var2.getName()) && var1 != var2, "Lobby oder Bauwelt fehlen."
      );
      MinecraftServer var3 = MinecraftServer.getServer();
      Path var4 = var3.getWorldPath(LevelResource.ROOT).toRealPath();
      Path var5 = this.core.dir().toRealPath();
      require(var4.getFileName().toString().equals("world"), "Abweichender Paper-Weltordner.");
      HashMap var6 = new HashMap();

      for (Entry var8 : DIMS.entrySet()) {
         World var9 = Bukkit.getWorld((String)var8.getKey());
         require(var9 != null && var9.getKey().toString().equals("minecraft:" + (String)var8.getValue()), "Unerwartete Dimension: " + (String)var8.getKey());
         var6.put((String)var8.getValue(), var9.getUID());
      }

      Plugin var10 = Bukkit.getPluginManager().getPlugin("Multiverse-Inventories");
      require(
         var10 != null && var10.isEnabled() && var10.getPluginMeta().getVersion().equals("5.3.5"),
         "Multiverse-Inventories 5.3.5 wird für sichere Inventartrennung benötigt."
      );
      SmpReset14.Plan var11 = new SmpReset14.Plan(var4, var5, var10.getDataFolder().toPath().toRealPath(), var6);
      var11.validate();
      return var11;
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void prelogin(AsyncPlayerPreLoginEvent var1) {
      if (this.stopping) {
         var1.disallow(Result.KICK_OTHER, Style.text("&cSurvival-Reset läuft. Bitte später erneut verbinden."));
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void login(PlayerLoginEvent var1) {
      if (this.stopping) {
         var1.disallow(org.bukkit.event.player.PlayerLoginEvent.Result.KICK_OTHER, Style.text("&cSurvival-Reset läuft."));
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void join(PlayerJoinEvent var1) {
      Player var2 = var1.getPlayer();
      if (this.pending.contains(var2.getUniqueId())) {
         Bukkit.getScheduler().runTaskLater(this.core, () -> {
            if (var2.isOnline() && this.pending.contains(var2.getUniqueId())) {
               if (DIMS.containsKey(var2.getWorld().getName())) {
                  var2.getInventory().clear();
                  var2.getEnderChest().clear();
                  var2.setFallDistance(0.0F);
                  var2.performCommand("spawn");
               } else {
                  var2.performCommand("spawn");
               }

               Bukkit.getScheduler().runTaskLater(this.core, () -> {
                  if (var2.isOnline() && var2.getWorld().getName().equalsIgnoreCase(this.core.getConfig().getString("worlds.lobby", "Lobby"))) {
                     this.pending.remove(var2.getUniqueId());

                     try {
                        this.writePending();
                     } catch (IOException var3) {
                        this.pending.add(var2.getUniqueId());
                        this.core.getLogger().warning("Reset-Spawn konnte nicht gespeichert werden: " + var3);
                     }
                  }
               }, 40L);
            }
         }, 2L);
      }
   }

   void writePending() throws IOException {
      Path var1 = this.pendingFile.resolveSibling(this.pendingFile.getFileName() + ".tmp");
      Files.write(var1, this.pending.stream().map(UUID::toString).sorted().toList());
      Files.move(var1, this.pendingFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
   }

   void newSpawns() {
      try {
         Plugin var1 = Bukkit.getPluginManager().getPlugin("Multiverse-Core");
         if (var1 == null || !var1.isEnabled()) {
            return;
         }

         Class var2 = Class.forName("org.mvplugins.multiverse.core.MultiverseCoreApi", true, var1.getClass().getClassLoader());
         Object var3 = var2.getMethod("get").invoke(null);
         var3 = var3.getClass().getMethod("getWorldManager").invoke(var3);
         boolean var4 = true;

         for (String var6 : DIMS.keySet()) {
            World var7 = Bukkit.getWorld(var6);
            Object var8 = var3.getClass().getMethod("getWorld", String.class).invoke(var3, var6);
            Object var9 = var8.getClass().getMethod("getOrNull").invoke(var8);
            if (var7 != null && var9 != null) {
               try {
                  Object var10 = var9.getClass().getMethod("setSpawnLocation", Location.class).invoke(var9, var7.getSpawnLocation());
                  if (var10 != null && !Boolean.TRUE.equals(var10.getClass().getMethod("isSuccess").invoke(var10))) {
                     var4 = false;
                  }
               } catch (NoSuchMethodException var11) {
                  var4 = false;
                  this.core.getLogger().warning("Bitte Multiverse-Spawn in " + var6 + " prüfen; /survival nutzt den neuen Vanilla-Spawn.");
               }
            }
         }

         if (var4) {
            Files.writeString(this.core.dir().resolve("smp-reset-spawns-updated.txt"), Files.readString(this.completed));
         }
      } catch (Exception | LinkageError var12) {
         this.core.getLogger().warning("Multiverse-Spawn nach Reset bitte prüfen: " + var12.getMessage());
      }
   }

   boolean spawnAcknowledged() {
      try {
         return Files.readString(this.completed).equals(Files.readString(this.core.dir().resolve("smp-reset-spawns-updated.txt")));
      } catch (IOException var2) {
         return false;
      }
   }

   boolean useFreshSurvivalSpawn() {
      return Files.isRegularFile(this.completed) && !this.spawnAcknowledged();
   }

   static CompoundTag read(Path var0) throws IOException {
      return NbtIo.readCompressed(var0, NbtAccounter.create(134217728L));
   }

   static void write(CompoundTag var0, Path var1) throws IOException {
      Files.createDirectories(var1.getParent());
      NbtIo.writeCompressed(var0, var1);
   }

   static Path safe(Path var0, Path var1) throws IOException {
      Path var2 = var0.resolve(var1).normalize();
      require(var2.startsWith(var0), "Pfad außerhalb des Datenordners: " + var1);

      for (Path var3 = var2; !var3.equals(var0); var3 = var3.getParent()) {
         require(!Files.isSymbolicLink(var3), "Symbolischer Link nicht zulässig: " + var3);
      }

      return var2;
   }

   static void regular(Path var0) throws IOException {
      require(Files.isRegularFile(var0, LinkOption.NOFOLLOW_LINKS), "Datei fehlt: " + var0);
   }

   static YamlConfiguration yaml(Path var0) throws Exception {
      regular(var0);
      YamlConfiguration var1 = new YamlConfiguration();
      var1.load(var0.toFile());
      return var1;
   }

   static List<Path> list(Path var0) throws IOException {
      if (!Files.exists(var0)) {
         return List.of();
      }

      require(Files.isDirectory(var0, LinkOption.NOFOLLOW_LINKS), "Ordner erwartet: " + var0);

      try (Stream var1 = Files.list(var0)) {
         return var1.sorted().toList();
      }
   }

   record Challenge(String code, long expiry) {
   }

   static final class Plan {
      final Path root;
      final Path base;
      final Path mvi;
      final Map<String, UUID> worldIds;
      final Path dims;
      final Path playerData;
      final Path marker;

      Plan(Path var1, Path var2, Path var3, Map<String, UUID> var4) {
         this.root = var1;
         this.base = var2;
         this.mvi = var3;
         this.worldIds = Map.copyOf(var4);
         this.dims = var1.resolve("dimensions/minecraft");
         this.playerData = var1.resolve("players/data");
         this.marker = var2.resolve("smp-reset-IN-PROGRESS.txt");
      }

      Set<Path> profileDirs() throws Exception {
         YamlConfiguration var1 = SmpReset14.yaml(SmpReset14.safe(this.mvi, Path.of("config.yml")));
         SmpReset14.require(
            var1.isBoolean("share-handling.default-ungrouped-worlds") && !var1.getBoolean("share-handling.default-ungrouped-worlds"),
            "Multiverse: default-ungrouped-worlds muss false sein."
         );
         SmpReset14.require(
            var1.isBoolean("share-handling.enable-bypass-permissions") && !var1.getBoolean("share-handling.enable-bypass-permissions", false),
            "Multiverse: Inventar-Bypass muss ausgeschaltet sein."
         );
         YamlConfiguration var2 = SmpReset14.yaml(SmpReset14.safe(this.mvi, Path.of("groups.yml")));
         ConfigurationSection var3 = var2.getConfigurationSection("groups");
         SmpReset14.require(var3 != null, "Multiverse-Gruppen fehlen.");
         LinkedHashSet var4 = new LinkedHashSet();

         for (String var6 : var3.getKeys(false)) {
            SmpReset14.require(var6.matches("[a-zA-Z0-9_-]+"), "Unbekannter Gruppenname: " + var6);
            ConfigurationSection var7 = var3.getConfigurationSection(var6);
            SmpReset14.require(var7 != null && var7.isList("worlds") && !var7.getStringList("worlds").isEmpty(), "Unbekannte Gruppe: " + var6);
            List var8 = var7.getStringList("worlds").stream().map(var0 -> var0.toLowerCase(Locale.ROOT)).toList();
            boolean var9 = var8.stream().anyMatch(SmpReset14.DIMS::containsKey);
            if (var9) {
               SmpReset14.require(var8.stream().allMatch(SmpReset14.DIMS::containsKey), "Multiverse-Gruppe " + var6 + " enthält Survival UND andere Welten.");
               var4.add(SmpReset14.safe(this.mvi, Path.of("groups", var6)));
            }
         }

         for (String var12 : SmpReset14.DIMS.keySet()) {
            var4.add(SmpReset14.safe(this.mvi, Path.of("worlds", var12)));
         }

         SmpReset14.require(
            Files.isDirectory(SmpReset14.safe(this.mvi, Path.of("groups"))) || Files.isDirectory(SmpReset14.safe(this.mvi, Path.of("worlds"))),
            "Keine bekannte Multiverse-JSON-Datenstruktur gefunden."
         );
         SmpReset14.require(!Files.isDirectory(this.mvi.resolve("data")), "Zusätzlicher Multiverse-Datenordner: Prüfung erforderlich.");
         SmpReset14.require(!var1.getBoolean("sharables.use-byte-serialization-for-inventory-data", false), "Multiverse: unbekannte Inventarserialisierung.");

         for (Path var13 : var4) {
            for (Path var15 : SmpReset14.list(var13)) {
               SmpReset14.regular(var15);
               SmpReset14.require(var15.getFileName().toString().endsWith(".json"), "Unbekanntes Profilformat: " + var15);
               profile(var15);
            }
         }

         return var4;
      }

      static JsonObject profile(Path var0) throws IOException {
         try (BufferedReader var1 = Files.newBufferedReader(var0)) {
            JsonObject var2 = JsonParser.parseReader(var1).getAsJsonObject();
            SmpReset14.require(var2.keySet().stream().allMatch(SmpReset14.MODES::contains), "Unbekannte Multiverse-Profilstruktur: " + var0);

            for (Entry var4 : var2.entrySet()) {
               SmpReset14.require(((JsonElement)var4.getValue()).isJsonObject(), "Ungültiges Profil: " + var0);
            }

            return var2;
         } catch (RuntimeException var7) {
            throw new IOException("Unbekanntes Multiverse-Profil: " + var0, var7);
         }
      }

      void validate() throws Exception {
         SmpReset14.require(!Files.exists(this.marker), "Unvollständiger früherer Reset.");
         SmpReset14.require(
            Files.getFileStore(this.root).equals(Files.getFileStore(this.base)) && Files.getFileStore(this.mvi).equals(Files.getFileStore(this.base)),
            "Datenordner liegen auf unterschiedlichen Laufwerken."
         );
         SmpReset14.regular(SmpReset14.safe(this.root, Path.of("level.dat")));

         for (String var2 : SmpReset14.DIMS.values()) {
            Path var3 = SmpReset14.safe(this.root, Path.of("dimensions", "minecraft", var2));
            SmpReset14.require(Files.isDirectory(var3, LinkOption.NOFOLLOW_LINKS), "Dimension fehlt: " + var3);
            CompoundTag var4 = (CompoundTag)SmpReset14.read(SmpReset14.safe(var3, Path.of("data/minecraft/world_gen_settings.dat")))
               .getCompound("data")
               .orElseThrow(() -> new IOException("Worldgen-Daten fehlen: " + var3));
            SmpReset14.require(var4.getLong("seed").isPresent(), "Seed fehlt: " + var3);
            SmpReset14.require(Files.isRegularFile(SmpReset14.safe(var3, Path.of("data/paper/metadata.dat"))), "Welt-Metadaten fehlen: " + var3);
         }

         SmpReset14.require(Files.isDirectory(SmpReset14.safe(this.root, Path.of("players/data"))), "Unbekannter globaler Spielerordner.");
         this.profileDirs();
         Path var5 = SmpReset14.safe(this.base, Path.of("enderchests.properties"));
         if (Files.exists(var5)) {
            SmpReset14.regular(var5);
         }

         clearHomes(loadHomes(SmpReset14.safe(this.base, Path.of("homes.properties"))));
      }

      static void copyIf(Path var0, Path var1) throws IOException {
         if (Files.exists(var0)) {
            SmpReset14.regular(var0);
            Files.createDirectories(var1.getParent());
            Files.copy(var0, var1);
         }
      }

      static boolean target(CompoundTag var0, Map<String, UUID> var1) throws IOException {
         String var2 = var0.getStringOr("Dimension", "");
         boolean var3 = SmpReset14.DIMENSIONS.contains(var2);
         if (var0.getLong("WorldUUIDMost").isPresent() && var0.getLong("WorldUUIDLeast").isPresent()) {
            UUID var4 = new UUID(var0.getLongOr("WorldUUIDMost", 0L), var0.getLongOr("WorldUUIDLeast", 0L));
            SmpReset14.require(var3 == var1.containsValue(var4), "Welt-ID und Dimension widersprechen sich. Reset abgebrochen.");
         }

         SmpReset14.require(!var2.isBlank(), "Spielerdaten ohne Dimension.");
         return var3;
      }

      static void clearPlayer(CompoundTag var0) {
         var0.put("Inventory", new ListTag());
         var0.put("EnderItems", new ListTag());

         for (String var2 : List.of("equipment", "ArmorItems", "HandItems")) {
            var0.remove(var2);
         }

         var0.remove("respawn");
         var0.remove("RootVehicle");
         var0.remove("ender_pearls");
         var0.remove("LastDeathLocation");

         for (String var4 : List.of("SpawnX", "SpawnY", "SpawnZ", "SpawnAngle", "SpawnDimension", "SpawnForced")) {
            var0.remove(var4);
         }

         var0.putFloat("FallDistance", 0.0F);
         var0.putFloat("fall_distance", 0.0F);
      }

      static int clearHomes(Properties var0) throws IOException {
         HashSet var1 = new HashSet();

         for (String var3 : var0.stringPropertyNames()) {
            if (var3.endsWith(".world")) {
               String var4 = var0.getProperty(var3, "").trim().toLowerCase(Locale.ROOT);
               if (SmpReset14.DIMS.containsKey(var4)) {
                  String var5 = var3.substring(0, var3.length() - ".world".length());
                  SmpReset14.require(var5.matches("[0-9a-fA-F-]{36}(\\.homes\\.[A-Za-z0-9_-]+)?"), "Unbekannter Survival-Home-Schlüssel: " + var3);
                  var1.add(var5);
               }
            }
         }

         for (String var7 : var1) {
            if (var7.contains(".homes.")) {
               for (String var11 : new ArrayList<>(var0.stringPropertyNames())) {
                  if (var11.startsWith(var7 + ".")) {
                     var0.remove(var11);
                  }
               }
            } else {
               for (String var10 : List.of("world", "x", "y", "z", "yaw", "pitch", "name", "color", "icon")) {
                  var0.remove(var7 + "." + var10);
               }
            }
         }

         return var1.size();
      }

      static Properties loadHomes(Path var0) throws IOException {
         Properties var1 = new Properties();
         if (Files.exists(var0)) {
            SmpReset14.regular(var0);

            try (InputStream var2 = Files.newInputStream(var0)) {
               var1.load(var2);
            }
         }

         return var1;
      }

      void execute() throws Exception {
         try (
            FileChannel var1 = FileChannel.open(this.root.resolve("session.lock"), StandardOpenOption.WRITE);
            FileLock var2 = var1.tryLock();
         ) {
            SmpReset14.require(var2 != null, "Welt ist noch gesperrt; keine Änderungen.");
            this.validate();
            this.executeLocked();
         }
      }

      void executeLocked() throws Exception {
         Path var1 = SmpReset14.safe(
            this.base, Path.of("smp-reset-backups", Instant.now().toString().replace(':', '-') + "-" + UUID.randomUUID().toString().substring(0, 8))
         );
         Files.createDirectories(var1);
         Path var2 = var1.resolve("staged");
         Path var3 = var1.resolve("originals");
         Files.createDirectories(var2);
         Files.createDirectories(var3);
         ArrayList var4 = new ArrayList();
         TreeSet var5 = new TreeSet();
         long var6 = SmpReset14.RANDOM.nextLong();

         while (
            var6 == 0L
               || var6
                  == SmpReset14.read(this.dims.resolve("overworld/data/minecraft/world_gen_settings.dat")).getCompoundOrEmpty("data").getLongOr("seed", 0L)
         ) {
            var6 = SmpReset14.RANDOM.nextLong();
         }

         for (String var9 : SmpReset14.DIMS.values()) {
            Path var10 = this.dims.resolve(var9);
            Path var11 = var2.resolve("dimensions/" + var9);
            Files.createDirectories(var11);
            CompoundTag var12 = SmpReset14.read(SmpReset14.safe(var10, Path.of("data/minecraft/world_gen_settings.dat")));
            ((CompoundTag)var12.getCompound("data").orElseThrow()).putLong("seed", var6);
            SmpReset14.write(var12, var11.resolve("data/minecraft/world_gen_settings.dat"));
            copyIf(SmpReset14.safe(var10, Path.of("paper-world.yml")), var11.resolve("paper-world.yml"));
            copyIf(SmpReset14.safe(var10, Path.of("data/minecraft/game_rules.dat")), var11.resolve("data/minecraft/game_rules.dat"));
            copyIf(SmpReset14.safe(var10, Path.of("data/paper/metadata.dat")), var11.resolve("data/paper/metadata.dat"));
            Path var13 = SmpReset14.safe(var10, Path.of("data/paper/level_overrides.dat"));
            if (Files.exists(var13)) {
               CompoundTag var14 = SmpReset14.read(var13);
               CompoundTag var15 = (CompoundTag)var14.getCompound("data").orElseThrow();
               var15.putBoolean("initialized", false);
               var15.putLong("game_time", 0L);
               SmpReset14.write(var14, var11.resolve("data/paper/level_overrides.dat"));
            }

            var4.add(new SmpReset14.Plan.Change(var10, var11, var3.resolve("dimensions/" + var9)));
         }

         Path var31 = this.root.resolve("level.dat");
         CompoundTag var32 = SmpReset14.read(var31);
         CompoundTag var33 = (CompoundTag)var32.getCompound("Data").orElseThrow();
         String var34 = var33.getStringOr("paperSpawnDimension", var33.getCompoundOrEmpty("spawn").getStringOr("dimension", ""));
         if (SmpReset14.DIMENSIONS.contains(var34)) {
            var33.putBoolean("initialized", false);
            Path var35 = var2.resolve("level.dat");
            SmpReset14.write(var32, var35);
            var4.add(new SmpReset14.Plan.Change(var31, var35, var3.resolve("level.dat")));
         }

         for (Path var39 : SmpReset14.list(this.playerData)) {
            SmpReset14.regular(var39);
            String var42 = var39.getFileName().toString();
            if (!var42.matches("[0-9a-fA-F-]{36}\\.dat(_old)?")) {
               throw new IOException("Unbekannte Spielerdatei: " + var39);
            }

            UUID var45 = UUID.fromString(var42.substring(0, 36));
            CompoundTag var16 = SmpReset14.read(var39);
            if (target(var16, this.worldIds)) {
               if (var42.endsWith(".dat")) {
                  var5.add(var45);
               }

               clearPlayer(var16);
               Path var17 = var2.resolve("players/" + var42);
               SmpReset14.write(var16, var17);
               var4.add(new SmpReset14.Plan.Change(var39, var17, var3.resolve("players/" + var42)));
            }
         }

         for (Path var40 : this.profileDirs()) {
            for (Path var46 : SmpReset14.list(var40)) {
               JsonObject var48 = profile(var46);

               for (Entry var18 : var48.entrySet()) {
                  JsonObject var19 = ((JsonElement)var18.getValue()).getAsJsonObject();

                  for (String var21 : SmpReset14.ITEMS) {
                     if (var21.equals("offHandItem")) {
                        var19.remove(var21);
                     } else {
                        var19.add(var21, new JsonObject());
                     }
                  }

                  var19.remove("bedSpawnLocation");
                  var19.remove("lastLocation");
               }

               Path var51 = this.mvi.relativize(var46);
               Path var54 = var2.resolve("mvi").resolve(var51);
               Files.createDirectories(var54.getParent());
               Files.writeString(var54, SmpReset14.GSON.toJson(var48));
               var4.add(new SmpReset14.Plan.Change(var46, var54, var3.resolve("mvi").resolve(var51)));
            }
         }

         Path var38 = this.base.resolve("enderchests.properties");
         Path var41 = var2.resolve("enderchests.properties");
         Files.writeString(var41, "# Survival-Enderchests reset\n");
         var4.add(new SmpReset14.Plan.Change(var38, var41, var3.resolve("enderchests.properties")));
         Path var44 = SmpReset14.safe(this.base, Path.of("homes.properties"));
         Properties var47 = loadHomes(var44);
         int var49 = clearHomes(var47);
         if (var49 > 0) {
            Path var52 = var2.resolve("homes.properties");

            try (OutputStream var55 = Files.newOutputStream(var52)) {
               var47.store(var55, "TPoD Homes nach Survival-Reset");
            }

            var4.add(new SmpReset14.Plan.Change(var44, var52, var3.resolve("homes.properties")));
         }

         Path var53 = this.base.resolve("smp-reset-pending-spawn.txt");
         Path var56 = var2.resolve("pending.txt");
         if (Files.exists(var53)) {
            for (String var59 : Files.readAllLines(var53)) {
               if (!var59.isBlank()) {
                  var5.add(UUID.fromString(var59.trim()));
               }
            }
         }

         Files.write(var56, var5.stream().map(UUID::toString).toList());
         var4.add(new SmpReset14.Plan.Change(var53, var56, var3.resolve("pending.txt")));
         Path var58 = this.base.resolve("smp-reset-complete.txt");
         Path var60 = var2.resolve("complete.txt");
         Files.writeString(var60, "seed=" + var6 + "\nbackup=" + var1 + "\n");
         var4.add(new SmpReset14.Plan.Change(var58, var60, var3.resolve("complete.txt")));
         Comparable var61 = "Seed: " + var6 + "\n";

         for (SmpReset14.Plan.Change var23 : var4) {
            var61 = var61 + var23.destination + " => " + var23.old + "\n";
         }

         Files.writeString(var1.resolve("manifest.txt"), var61);
         Files.writeString(this.marker, var1.toString(), StandardOpenOption.CREATE_NEW);
         ArrayList var62 = new ArrayList();
         ArrayList var63 = new ArrayList();

         try {
            for (SmpReset14.Plan.Change var66 : var4) {
               if (Files.exists(var66.destination)) {
                  Files.createDirectories(var66.old.getParent());
                  Files.move(var66.destination, var66.old, StandardCopyOption.ATOMIC_MOVE);
                  var62.add(var66);
               }

               Files.createDirectories(var66.destination.getParent());
               Files.move(var66.staged, var66.destination, StandardCopyOption.ATOMIC_MOVE);
               var63.add(var66);
            }

            Files.writeString(
               var1.resolve("SUCCESS.txt"),
               "Seed " + var6 + "; " + var5.size() + " Spieler beim nächsten Start zum Spawn; " + var49 + " Survival-Homes gelöscht."
            );
            Files.delete(this.marker);
         } catch (Throwable var29) {
            Throwable var24 = var29;

            try {
               for (SmpReset14.Plan.Change var26 : var63.reversed()) {
                  Files.move(var26.destination, var26.staged, StandardCopyOption.ATOMIC_MOVE);
               }

               for (SmpReset14.Plan.Change var67 : var62.reversed()) {
                  Files.move(var67.old, var67.destination, StandardCopyOption.ATOMIC_MOVE);
               }

               Files.writeString(var1.resolve("ROLLED-BACK.txt"), var24.toString());
               Files.delete(this.marker);
            } catch (Throwable var28) {
               var29.addSuppressed(var28);
            }

            throw var29;
         }
      }

      record Change(Path destination, Path staged, Path old) {
      }
   }
}
