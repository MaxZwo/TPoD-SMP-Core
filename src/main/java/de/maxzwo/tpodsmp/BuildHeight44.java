package de.maxzwo.tpodsmp;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.storage.*;
import org.bukkit.*;
import org.bukkit.craftbukkit.util.CraftNamespacedKey;
import org.bukkit.event.*;
import org.bukkit.event.world.*;
import org.bukkit.persistence.PersistentDataType;

final class BuildHeight44 implements Listener {
    private static final NamespacedKey WORLD = NamespacedKey.minecraft("bau-welt");
    private static final NamespacedKey SAVED = new NamespacedKey("tpodsmp","heightmap_format");
    private static final String TYPE = "tpod:bauwelt_500";
    private static final String PACK = "TPoD-SMP-Hoehe44.zip";

    // Only the dimension type is supplied. No data/minecraft/dimension entry:
    // Multiverse must remain the sole creator of the existing Bukkit world.
    static void prepare(SmpCore core) throws IOException {
        try {
            setup(core);
        } catch (RestoreFailed fatal) {
            throw fatal;
        } catch (Exception | LinkageError error) {
            core.getLogger().log(java.util.logging.Level.SEVERE,
                "Bauhöhe nicht umgestellt. Vorhandene Bauwelt beibehalten.",error);
        }
    }

    private static void setup(SmpCore core) throws IOException {
        if (!"Bau-Welt".equalsIgnoreCase(core.getConfig().getString("worlds.build","Bau-Welt"))) return;
        var server = MinecraftServer.getServer();
        var storage = server.storageSource;
        var key = CraftNamespacedKey.toResourceKey(Registries.DIMENSION,WORLD);
        Path dir = storage.getDimensionPath(key).toAbsolutePath().normalize();
        Path packs = storage.getLevelPath(LevelResource.DATAPACK_DIR);
        if (!Files.isDirectory(dir.resolve("region")) || Bukkit.getWorld(WORLD)!=null) return;
        if (Files.exists(packs.resolve("TPoD-Bauhoehe.zip"))) {
            core.getLogger().warning("Altes Bauhöhen-Datapack vorhanden. Keine Umstellung.");
            return;
        }
        Path settings = WorldGenSettings.TYPE.id().withSuffix(".dat").resolveAgainst(dir.resolve(LevelResource.DATA.id()));
        if (!Files.isRegularFile(settings,LinkOption.NOFOLLOW_LINKS)) throw new IOException("Fehlende Dimensionsdaten: "+settings);
        var registry = server.registryAccess();
        var current = LevelStorageSource.readExistingSavedData(storage,key,registry,WorldGenSettings.TYPE)
            .getOrThrow().dimensions().get(LevelStem.OVERWORLD).orElseThrow().type();
        if (current.is(Identifier.parse(TYPE))) {HeightWarnings46.start(core);return;}
        if (!current.is(Identifier.parse("minecraft:overworld")) || current.value().minY()!=-64 || current.value().height()!=384)
            throw new IOException("Unerwarteter Dimensionstyp der Bauwelt.");
        Path pack = packs.resolve(PACK);
        if (Files.notExists(pack)) {
            Files.createDirectories(packs);
            Path tmp = Files.createTempFile(packs,"tpod-height-",".tmp");
            try {
                try (var out=new ZipOutputStream(Files.newOutputStream(tmp));
                     var json=Objects.requireNonNull(core.getResource("height44/bauwelt.json"))) {
                    out.putNextEntry(new ZipEntry("pack.mcmeta"));
                    out.write("{\"pack\":{\"description\":\"TPoD SMP Bauwelt 500\",\"min_format\":[121,0],\"max_format\":[121,0]}}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    out.closeEntry();
                    out.putNextEntry(new ZipEntry("data/tpod/dimension_type/bauwelt_500.json"));
                    json.transferTo(out);
                    out.closeEntry();
                }
                Files.move(tmp,pack);
            } finally {Files.deleteIfExists(tmp);}
            core.getLogger().info("Bauhöhe vorbereitet. Für Y500 den Server noch einmal vollständig neu starten.");
            return;
        }
        var target = registry.lookupOrThrow(Registries.DIMENSION_TYPE).getValue(Identifier.parse(TYPE));
        if (target==null || target.minY()!=-64 || target.height()!=576)
            throw new IOException("Dimensionstyp tpod:bauwelt_500 fehlt oder ist nicht aktiv.");
        if (registry.lookupOrThrow(Registries.LEVEL_STEM).getValue(Identifier.parse("minecraft:bau-welt"))!=null)
            throw new IOException("Die Bauwelt ist bereits als Startdimension registriert.");

        CompoundTag root = NbtIo.readCompressed(settings,NbtAccounter.unlimitedHeap());
        CompoundTag data = root.getCompound("data").orElseThrow();
        CompoundTag dimensions = data.getCompound("dimensions").orElseThrow();
        CompoundTag overworld = dimensions.getCompound("minecraft:overworld").orElseThrow();
        if (!"minecraft:overworld".equals(overworld.getString("type").orElse("")))
            throw new IOException("Unbekannte Weltdaten, Abbruch.");
        overworld.putString("type",TYPE);
        Path backups = core.getDataFolder().toPath().resolve("backups");
        Files.createDirectories(backups);
        Path backup = Files.createTempDirectory(backups,"bau-welt-vor-Y500-");
        try (var paths = Files.walk(dir)) {
            for (Path src : (Iterable<Path>)paths::iterator) {
                Path dst=backup.resolve(dir.relativize(src));
                if (Files.isSymbolicLink(src)) throw new IOException("Verknüpfung in der Bauwelt: "+src);
                if (Files.isDirectory(src)) Files.createDirectories(dst);
                else Files.copy(src,dst);
            }
        }
        core.getLogger().info("Bauwelt gesichert: "+backup.toAbsolutePath());
        Path tmp=Files.createTempFile(settings.getParent(),"tpod-height-",".tmp");
        Path original=backup.resolve(dir.relativize(settings));
        try {
            NbtIo.writeCompressed(root,tmp);
            if (!root.equals(NbtIo.readCompressed(tmp,NbtAccounter.unlimitedHeap())) || Files.mismatch(original,settings)!=-1)
                throw new IOException("Dimensionsdatei hat sich geändert.");
            Files.move(tmp,settings,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            try {
                var checked=LevelStorageSource.readExistingSavedData(storage,key,registry,WorldGenSettings.TYPE)
                    .getOrThrow().dimensions().get(LevelStem.OVERWORLD).orElseThrow().type();
                if (!checked.is(Identifier.parse(TYPE))) throw new IOException("Dimensionstyp wurde nicht übernommen.");
            } catch (Exception | LinkageError failure) {
                try {
                    Files.copy(original,tmp);
                    Files.move(tmp,settings,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException restore) {throw new RestoreFailed("Rücksicherung nötig: "+original,restore);}
                throw new IOException("Alte Dimensionsdatei wiederhergestellt.",failure);
            }
            HeightWarnings46.start(core);
            core.getLogger().info("Bau-Welt auf Y500 umgestellt. "+PACK+" dauerhaft installiert lassen.");
        } finally {Files.deleteIfExists(tmp);}
    }

    static final class RestoreFailed extends IOException {
        RestoreFailed(String msg,Throwable t){super(msg,t);}
    }

    static void listen(SmpCore core) {
        Bukkit.getPluginManager().registerEvents(new BuildHeight44(),core);
        HeightWarnings46.reportPeriodically(core);
        World w=Bukkit.getWorld(WORLD);
        if(w!=null){
            core.getLogger().info("Bau-Welt: technische Obergrenze Y="+(w.getMaxHeight()-1)+", Plugin-Grenze Y=500.");
            for(Chunk chunk:w.getLoadedChunks()) remember(chunk);
        }
    }
    @EventHandler(priority=EventPriority.MONITOR)
    public void loaded(ChunkLoadEvent e){
        if(!e.isNewChunk() && WORLD.equals(e.getWorld().getKey())) remember(e.getChunk());
    }
    // Vanilla rebuilds incompatible heightmaps while reading. Schedule the
    // corrected chunk for ordinary persistence without modifying any blocks.
    private static void remember(Chunk chunk){
        int height=chunk.getWorld().getMaxHeight()-chunk.getWorld().getMinHeight();
        var pdc=chunk.getPersistentDataContainer();
        if (pdc.getOrDefault(SAVED,PersistentDataType.INTEGER,0)==height) return;
        var handle=((org.bukkit.craftbukkit.CraftChunk)chunk).getHandle(net.minecraft.world.level.chunk.status.ChunkStatus.FULL);
        if(height==576){
            net.minecraft.world.level.levelgen.Heightmap.primeHeightmaps(handle,
                java.util.EnumSet.of(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
                    net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR,
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES));
        }
        pdc.set(SAVED,PersistentDataType.INTEGER,height);
        handle.markUnsaved();
    }
}
