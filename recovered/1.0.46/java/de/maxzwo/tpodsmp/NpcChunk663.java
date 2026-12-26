package de.maxzwo.tpodsmp;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

final class NpcChunk663 {
   static final Set<NpcChunk663.Key> pending = new HashSet<>();
   static final Set<NpcChunk663.Key> wanted = new HashSet<>();
   static final Set<NpcChunk663.Key> tickets = new HashSet<>();
   static final Map<NpcChunk663.Key, Long> cooldown = new HashMap<>();

   static void begin() {
      wanted.clear();
   }

   static void request(JavaPlugin var0, Location var1, ConfigurationSection var2, Collection<? extends Player> var3) {
      World var4 = var1.getWorld();
      int var5 = var1.getBlockX() >> 4;
      int var6 = var1.getBlockZ() >> 4;
      if (!var3.stream().noneMatch(var2x -> NpcMannequins654.visible(var2x, var2, var1))) {
         NpcChunk663.Key var7 = new NpcChunk663.Key(var4.getUID(), var5, var6);
         wanted.add(var7);
         if (var4.isChunkLoaded(var5, var6)) {
            if (!tickets.contains(var7) && var4.addPluginChunkTicket(var5, var6, var0)) {
               tickets.add(var7);
            }
         } else {
            long var8 = System.currentTimeMillis();
            cooldown.entrySet().removeIf(var2x -> var2x.getValue() < var8);
            if (pending.size() < 8 && !pending.contains(var7) && !cooldown.containsKey(var7)) {
               pending.add(var7);
               cooldown.put(var7, var8 + 3000L);
               var4.getChunkAtAsync(var5, var6, false)
                  .whenComplete(
                     (var5x, var6x) -> {
                        if (var0.isEnabled()) {
                           Bukkit.getScheduler()
                              .runTask(
                                 var0,
                                 () -> {
                                    pending.remove(var7);
                                    if (var6x == null
                                       && var5x != null
                                       && wanted.contains(var7)
                                       && var4.isChunkLoaded(var5, var6)
                                       && !tickets.contains(var7)
                                       && var4.addPluginChunkTicket(var5, var6, var0)) {
                                       tickets.add(var7);
                                    }
                                 }
                              );
                        }
                     }
                  );
            }
         }
      }
   }

   static void finish(JavaPlugin var0) {
      for (NpcChunk663.Key var2 : new HashSet<>(tickets)) {
         if (!wanted.contains(var2)) {
            World var3 = Bukkit.getWorld(var2.world());
            if (var3 != null) {
               var3.removePluginChunkTicket(var2.x(), var2.z(), var0);
            }

            tickets.remove(var2);
         }
      }
   }

   static void clear(JavaPlugin var0) {
      wanted.clear();
      finish(var0);
      pending.clear();
      cooldown.clear();
   }

   record Key(UUID world, int x, int z) {
   }
}
