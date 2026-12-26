package de.maxzwo.tpodsmp;

import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;

public class TPoDPluginV254 extends TPoDPluginV253 {
   @EventHandler
   public void onBuildWorldTntPrime(ExplosionPrimeEvent var1) {
      Entity var4 = var1.getEntity();
      String var2;
      String var3;
      if (var4 != null
         && (var3 = this.getConfig().getString("worlds.build", "Bau-Welt")) != null
         && var4.getWorld().getName().equalsIgnoreCase(var3)
         && this.getConfig().getBoolean("build-world.block-tnt-explosions", true)
         && ((var2 = var4.getType().name()).equals("TNT") || var2.equals("PRIMED_TNT"))) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void onBuildWorldTntExplode(EntityExplodeEvent var1) {
      Entity var4 = var1.getEntity();
      String var2;
      String var3;
      if (var4 != null
         && (var3 = this.getConfig().getString("worlds.build", "Bau-Welt")) != null
         && var4.getWorld().getName().equalsIgnoreCase(var3)
         && this.getConfig().getBoolean("build-world.block-tnt-explosions", true)
         && ((var2 = var4.getType().name()).equals("TNT") || var2.equals("PRIMED_TNT"))) {
         var1.setCancelled(true);
      }
   }
}
