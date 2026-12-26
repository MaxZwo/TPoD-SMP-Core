package de.maxzwo.tpodsmp;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;

final class BlockSeatMount {
   static boolean mount(ArmorStand var0, Player var1) {
      if (Bukkit.isPrimaryThread() && var0.isValid() && var0.isMarker() && var0.getPassengers().isEmpty()) {
         Plugin var2 = Bukkit.getPluginManager().getPlugin("WorldGuard");
         if (var2 != null && var2.isEnabled()) {
            HandlerList var3 = EntityMountEvent.getHandlerList();
            IdentityHashMap var4 = new IdentityHashMap();

            for (RegisteredListener var8 : var3.getRegisteredListeners()) {
               if (var8.getPlugin() == var2 && var8.getListener().getClass().getName().equals("com.sk89q.worldguard.bukkit.listener.RegionProtectionListener")) {
                  RegisteredListener var9 = new RegisteredListener(
                     var8.getListener(),
                     (var3x, var4x) -> {
                        if (!(
                           var4x instanceof EntityMountEvent var5
                              && var5.getEntity().getUniqueId().equals(var1.getUniqueId())
                              && var5.getMount().getUniqueId().equals(var0.getUniqueId())
                              && !var5.isCancelled()
                              && var0.isMarker()
                        )) {
                           var8.callEvent(var4x);
                        }
                     },
                     var8.getPriority(),
                     var8.getPlugin(),
                     var8.isIgnoringCancelled()
                  );
                  var4.put(var8, var9);
               }
            }

            replace(var3, var4);

            try {
               return var0.addPassenger(var1);
            } finally {
               IdentityHashMap var11 = new IdentityHashMap();
               var4.forEach((var1x, var2x) -> var11.put(var2x, var1x));
               replace(var3, var11);
            }
         } else {
            return var0.addPassenger(var1);
         }
      } else {
         return false;
      }
   }

   private static void replace(HandlerList var0, Map<RegisteredListener, RegisteredListener> var1) {
      for (EventPriority var5 : EventPriority.values()) {
         List var6 = Arrays.stream(var0.getRegisteredListeners()).filter(var1x -> var1x.getPriority() == var5).toList();
         if (!var6.stream().noneMatch(var1::containsKey)) {
            var6.forEach(var0::unregister);

            for (RegisteredListener var8 : var6) {
               var0.register(var1.getOrDefault(var8, var8));
            }
         }
      }
   }
}
