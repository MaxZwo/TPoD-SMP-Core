package de.maxzwo.tpodsmp;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class TPoDPluginV253 extends TPoDPluginV252 {
   private boolean isBuildWorld(String var1) {
      String var2 = this.getConfig().getString("worlds.build", "Bau-Welt");
      return var2 != null && var1 != null && var1.equalsIgnoreCase(var2);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onProtectedBlockPlace(BlockPlaceEvent var1) {
      if (this.isBuildWorld(var1.getPlayer().getWorld().getName())) {
         Material var2 = var1.getBlockPlaced().getType();
         if (var2 == Material.RESPAWN_ANCHOR && this.getConfig().getBoolean("build-world.block-respawn-anchors", true)) {
            var1.setCancelled(true);
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onProtectedInteract(PlayerInteractEvent var1) {
      if (this.isBuildWorld(var1.getPlayer().getWorld().getName())) {
         ItemStack var2 = var1.getItem();
         if (var2 != null && var2.getType() == Material.END_CRYSTAL && this.getConfig().getBoolean("build-world.block-end-crystals", true)) {
            var1.setCancelled(true);
         } else {
            Block var3 = var1.getClickedBlock();
            if (var3 != null && var3.getType() == Material.RESPAWN_ANCHOR && this.getConfig().getBoolean("build-world.block-respawn-anchors", true)) {
               var1.setCancelled(true);
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onBuildWorldExplosionPrime(ExplosionPrimeEvent var1) {
      Entity var2 = var1.getEntity();
      if (var2 != null && this.isBuildWorld(var2.getWorld().getName())) {
         EntityType var3 = var2.getType();
         if (var3 == EntityType.CREEPER && this.getConfig().getBoolean("build-world.block-creeper-explosions", true)) {
            var1.setCancelled(true);
         } else if (var3 == EntityType.END_CRYSTAL && this.getConfig().getBoolean("build-world.block-end-crystal-explosions", true)) {
            var1.setCancelled(true);
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onBuildWorldEntityExplosion(EntityExplodeEvent var1) {
      Entity var2 = var1.getEntity();
      if (var2 != null && this.isBuildWorld(var2.getWorld().getName())) {
         EntityType var3 = var2.getType();
         if (var3 == EntityType.CREEPER && this.getConfig().getBoolean("build-world.block-creeper-explosions", true)) {
            var1.setCancelled(true);
         } else if (var3 == EntityType.END_CRYSTAL && this.getConfig().getBoolean("build-world.block-end-crystal-explosions", true)) {
            var1.setCancelled(true);
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onBuildWorldBlockExplosion(BlockExplodeEvent var1) {
      Block var2 = var1.getBlock();
      if (var2 != null && this.isBuildWorld(var2.getWorld().getName())) {
         if (var2.getType() == Material.RESPAWN_ANCHOR && this.getConfig().getBoolean("build-world.block-respawn-anchor-explosions", true)) {
            var1.setCancelled(true);
         }
      }
   }
}
