package de.maxzwo.tpodsmp;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.config.ConfigurationManager;
import com.sk89q.worldguard.config.WorldConfiguration;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mannequin;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;

final class NpcWorldGuard657 {
   static final Map<RegisteredListener, RegisteredListener> delegates = new IdentityHashMap<>();
   static final String LISTENER = "com.sk89q.worldguard.bukkit.listener.WorldGuardEntityListener";

   static void replace(Map<RegisteredListener, RegisteredListener> var0) {
      HandlerList var1 = CreatureSpawnEvent.getHandlerList();

      for (EventPriority var5 : EventPriority.values()) {
         List var6 = Arrays.stream(var1.getRegisteredListeners()).filter(var1x -> var1x.getPriority() == var5).toList();
         if (!var6.stream().noneMatch(var0::containsKey)) {
            var6.forEach(var1::unregister);

            for (RegisteredListener var8 : var6) {
               var1.register(var0.getOrDefault(var8, var8));
            }
         }
      }
   }

   static void install() {
      Plugin var0 = Bukkit.getPluginManager().getPlugin("WorldGuard");
      if (var0 != null && var0.isEnabled() && var0.getDescription().getVersion().startsWith("7.0.17")) {
         IdentityHashMap var1 = new IdentityHashMap();

         for (RegisteredListener var5 : CreatureSpawnEvent.getHandlerList().getRegisteredListeners()) {
            if (var5.getPlugin() == var0
               && var5.getListener().getClass().getName().equals("com.sk89q.worldguard.bukkit.listener.WorldGuardEntityListener")
               && var5.getPriority() == EventPriority.HIGH
               && !delegates.containsKey(var5)
               && !delegates.containsValue(var5)) {
               RegisteredListener var6 = new RegisteredListener(var5.getListener(), (var1x, var2) -> {
                  boolean var3 = var2 instanceof Cancellable var4 && var4.isCancelled();
                  var5.callEvent(var2);
                  if (!var3 && var2 instanceof CreatureSpawnEvent var7 && var7.isCancelled() && NpcMannequins654.requested(var7.getEntity())) {
                     try {
                        if (genericMobVetoOnly(var7)) {
                           var7.setCancelled(false);
                        }
                     } catch (RuntimeException | LinkageError var6x) {
                     }
                  }
               }, var5.getPriority(), var5.getPlugin(), var5.isIgnoringCancelled());
               var1.put(var5, var6);
               delegates.put(var6, var5);
            }
         }

         replace(var1);
      }
   }

   static boolean genericMobVetoOnly(CreatureSpawnEvent var0) {
      if (var0.getEntity() instanceof Mannequin && var0.getEntityType() == EntityType.MANNEQUIN && var0.getSpawnReason() == SpawnReason.CUSTOM) {
         WorldGuard var1 = WorldGuard.getInstance();
         ConfigurationManager var2 = var1.getPlatform().getGlobalStateManager();
         WorldConfiguration var3 = var2.get(BukkitAdapter.adapt(var0.getEntity().getWorld()));
         if (!var2.activityHaltToggle && var2.useRegionsCreatureSpawnEvent && var3.useRegions && var3.blockPluginSpawning) {
            com.sk89q.worldedit.world.entity.EntityType var4 = BukkitAdapter.adapt(EntityType.MANNEQUIN);
            if (var4 != null && !var3.blockCreatureSpawn.contains(var4)) {
               ApplicableRegionSet var5 = var1.getPlatform().getRegionContainer().createQuery().getApplicableRegions(BukkitAdapter.adapt(var0.getLocation()));
               if (!var5.isVirtual() && !var5.testState(null, new StateFlag[]{Flags.MOB_SPAWNING})) {
                  Set var6 = (Set)var5.queryValue(null, Flags.DENY_SPAWN);
                  return var6 == null || !var6.contains(var4);
               } else {
                  return false;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   static void close() {
      replace(delegates);
      delegates.clear();
   }
}
