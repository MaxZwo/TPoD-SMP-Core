package de.maxzwo.tpodsmp;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class TPoDPluginV250 extends TPoDPluginV249 {
   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   @Override
   public void onSitBlockRightClick(PlayerInteractEvent var1) {
      try {
         ItemStack var2 = var1.getPlayer().getInventory().getItemInMainHand();
         if (var2 != null && var2.getType() != null && "ARMOR_STAND".equals(var2.getType().name())) {
            return;
         }
      } catch (Throwable var3) {
      }

      super.onSitBlockRightClick(var1);
   }
}
