package de.maxzwo.tpodsmp;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess.Frozen;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftChunk;
import org.bukkit.craftbukkit.util.CraftNamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

final class BuildHeight44 implements Listener {
   private static final NamespacedKey WORLD = NamespacedKey.minecraft("bau-welt");
   private static final NamespacedKey SAVED = new NamespacedKey("tpodsmp", "heightmap_format");
   private static final String TYPE = "tpod:bauwelt_500";
   private static final String PACK = "TPoD-SMP-Hoehe44.zip";

   static void prepare(SmpCore core) throws IOException {
      try {
         setup(core);
      } catch (BuildHeight44.RestoreFailed fatal) {
         throw fatal;
      } catch (Exception | LinkageError error) {
         core.getLogger().log(java.util.logging.Level.SEVERE, "Bauhöhe nicht umgestellt. Vorhandene Bauwelt beibehalten.", error);
      }
   }

   private static void setup(SmpCore core) throws IOException {
      if ("Bau-Welt".equalsIgnoreCase(core.getConfig().getString("worlds.build", "Bau-Welt"))) {
         MinecraftServer server = MinecraftServer.getServer();
         LevelStorageAccess storage = server.storageSource;
         ResourceKey<Level> key = CraftNamespacedKey.toResourceKey(Registries.DIMENSION, WORLD);
         Path dir = storage.getDimensionPath(key).toAbsolutePath().normalize();
         Path packs = storage.getLevelPath(LevelResource.DATAPACK_DIR);
         if (Files.isDirectory(dir.resolve("region")) && Bukkit.getWorld(WORLD) == null) {
            if (Files.exists(packs.resolve("TPoD-Bauhoehe.zip"))) {
               core.getLogger().warning("Altes Bauhöhen-Datapack vorhanden. Keine Umstellung.");
            } else {
               Path settings = WorldGenSettings.TYPE.id().withSuffix(".dat").resolveAgainst(dir.resolve(LevelResource.DATA.id()));
               if (!Files.isRegularFile(settings, LinkOption.NOFOLLOW_LINKS)) {
                  throw new IOException("Fehlende Dimensionsdaten: " + settings);
               }

               Frozen registry = server.registryAccess();
               Holder<DimensionType> current = ((LevelStem)((WorldGenSettings)LevelStorageSource.readExistingSavedData(
                           storage, key, registry, WorldGenSettings.TYPE
                        )
                        .getOrThrow())
                     .dimensions()
                     .get(LevelStem.OVERWORLD)
                     .orElseThrow())
                  .type();
               if (current.is(Identifier.parse("tpod:bauwelt_500"))) {
                  HeightWarnings46.start(core);
               } else if (current.is(Identifier.parse("minecraft:overworld"))
                  && ((DimensionType)current.value()).minY() == -64
                  && ((DimensionType)current.value()).height() == 384) {
                  Path pack = packs.resolve("TPoD-SMP-Hoehe44.zip");
                  if (Files.notExists(pack)) {
                     Files.createDirectories(packs);
                     Path tmp = Files.createTempFile(packs, "tpod-height-", ".tmp");

                     try {
                        try (
                           ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(tmp));
                           InputStream json = Objects.requireNonNull(core.getResource("height44/bauwelt.json"));
                        ) {
                           out.putNextEntry(new ZipEntry("pack.mcmeta"));
                           out.write(
                              "{\"pack\":{\"description\":\"TPoD SMP Bauwelt 500\",\"min_format\":[121,0],\"max_format\":[121,0]}}"
                                 .getBytes(StandardCharsets.UTF_8)
                           );
                           out.closeEntry();
                           out.putNextEntry(new ZipEntry("data/tpod/dimension_type/bauwelt_500.json"));
                           json.transferTo(out);
                           out.closeEntry();
                        }

                        Files.move(tmp, pack);
                     } finally {
                        Files.deleteIfExists(tmp);
                     }

                     core.getLogger().info("Bauhöhe vorbereitet. Für Y500 den Server noch einmal vollständig neu starten.");
                  } else {
                     DimensionType target = (DimensionType)registry.lookupOrThrow(Registries.DIMENSION_TYPE).getValue(Identifier.parse("tpod:bauwelt_500"));
                     if (target == null || target.minY() != -64 || target.height() != 576) {
                        throw new IOException("Dimensionstyp tpod:bauwelt_500 fehlt oder ist nicht aktiv.");
                     }

                     if (registry.lookupOrThrow(Registries.LEVEL_STEM).getValue(Identifier.parse("minecraft:bau-welt")) != null) {
                        throw new IOException("Die Bauwelt ist bereits als Startdimension registriert.");
                     }

                     CompoundTag root = NbtIo.readCompressed(settings, NbtAccounter.unlimitedHeap());
                     CompoundTag data = (CompoundTag)root.getCompound("data").orElseThrow();
                     CompoundTag dimensions = (CompoundTag)data.getCompound("dimensions").orElseThrow();
                     CompoundTag overworld = (CompoundTag)dimensions.getCompound("minecraft:overworld").orElseThrow();
                     if (!"minecraft:overworld".equals(overworld.getString("type").orElse(""))) {
                        throw new IOException("Unbekannte Weltdaten, Abbruch.");
                     }

                     overworld.putString("type", "tpod:bauwelt_500");
                     Path backups = core.getDataFolder().toPath().resolve("backups");
                     Files.createDirectories(backups);
                     Path backup = Files.createTempDirectory(backups, "bau-welt-vor-Y500-");

                     try (Stream<Path> paths = Files.walk(dir)) {
                        for (Path src : paths::iterator) {
                           Path dst = backup.resolve(dir.relativize(src));
                           if (Files.isSymbolicLink(src)) {
                              throw new IOException("Verknüpfung in der Bauwelt: " + src);
                           }

                           if (Files.isDirectory(src)) {
                              Files.createDirectories(dst);
                           } else {
                              Files.copy(src, dst);
                           }
                        }
                     }

                     core.getLogger().info("Bauwelt gesichert: " + backup.toAbsolutePath());
                     Path tmp = Files.createTempFile(settings.getParent(), "tpod-height-", ".tmp");
                     Path original = backup.resolve(dir.relativize(settings));

                     try {
                        NbtIo.writeCompressed(root, tmp);
                        if (!root.equals(NbtIo.readCompressed(tmp, NbtAccounter.unlimitedHeap())) || Files.mismatch(original, settings) != -1L) {
                           throw new IOException("Dimensionsdatei hat sich geändert.");
                        }

                        Files.move(tmp, settings, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);

                        try {
                           Holder<DimensionType> checked = ((LevelStem)((WorldGenSettings)LevelStorageSource.readExistingSavedData(
                                       storage, key, registry, WorldGenSettings.TYPE
                                    )
                                    .getOrThrow())
                                 .dimensions()
                                 .get(LevelStem.OVERWORLD)
                                 .orElseThrow())
                              .type();
                           if (!checked.is(Identifier.parse("tpod:bauwelt_500"))) {
                              throw new IOException("Dimensionstyp wurde nicht übernommen.");
                           }
                        } catch (Exception | LinkageError failure) {
                           try {
                              Files.copy(original, tmp);
                              Files.move(tmp, settings, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                           } catch (IOException restore) {
                              throw new BuildHeight44.RestoreFailed("Rücksicherung nötig: " + original, restore);
                           }

                           throw new IOException("Alte Dimensionsdatei wiederhergestellt.", failure);
                        }

                        HeightWarnings46.start(core);
                        core.getLogger().info("Bau-Welt auf Y500 umgestellt. TPoD-SMP-Hoehe44.zip dauerhaft installiert lassen.");
                     } finally {
                        Files.deleteIfExists(tmp);
                     }
                  }
               } else {
                  throw new IOException("Unerwarteter Dimensionstyp der Bauwelt.");
               }
            }
         }
      }
   }

   static void listen(SmpCore core) {
      Bukkit.getPluginManager().registerEvents(new BuildHeight44(), core);
      HeightWarnings46.reportPeriodically(core);
      World w = Bukkit.getWorld(WORLD);
      if (w != null) {
         core.getLogger().info("Bau-Welt: technische Obergrenze Y=" + (w.getMaxHeight() - 1) + ", Plugin-Grenze Y=500.");

         for (Chunk chunk : w.getLoadedChunks()) {
            remember(chunk);
         }
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void loaded(ChunkLoadEvent e) {
      if (!e.isNewChunk() && WORLD.equals(e.getWorld().getKey())) {
         remember(e.getChunk());
      }
   }

   private static void remember(Chunk chunk) {
      int height = chunk.getWorld().getMaxHeight() - chunk.getWorld().getMinHeight();
      PersistentDataContainer pdc = chunk.getPersistentDataContainer();
      if ((Integer)pdc.getOrDefault(SAVED, PersistentDataType.INTEGER, 0) != height) {
         ChunkAccess handle = ((CraftChunk)chunk).getHandle(ChunkStatus.FULL);
         if (height == 576) {
            Heightmap.primeHeightmaps(handle, EnumSet.of(Types.WORLD_SURFACE, Types.OCEAN_FLOOR, Types.MOTION_BLOCKING, Types.MOTION_BLOCKING_NO_LEAVES));
         }

         pdc.set(SAVED, PersistentDataType.INTEGER, height);
         handle.markUnsaved();
      }
   }

   static final class RestoreFailed extends IOException {
      RestoreFailed(String msg, Throwable t) {
         super(msg, t);
      }
   }
}
