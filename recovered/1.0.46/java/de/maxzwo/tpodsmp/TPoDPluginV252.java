package de.maxzwo.tpodsmp;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

public class TPoDPluginV252 extends TPoDPluginV250 implements Listener {
   @Override
   public void onEnable() {
      super.onEnable();
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onBuildWorldPortal(PlayerPortalEvent var1) {
      if (this.getConfig().getBoolean("build-world.block-portals", true)) {
         String var2 = this.getConfig().getString("worlds.build", "Bau-Welt");
         if (var2 != null && var1.getPlayer().getWorld().getName().equalsIgnoreCase(var2)) {
            TeleportCause var3 = var1.getCause();
            if (var3 == TeleportCause.NETHER_PORTAL || var3 == TeleportCause.END_PORTAL) {
               var1.setCancelled(true);
            }
         }
      }
   }
}
