package de.maxzwo.tpodsmp;

import com.sk89q.worldguard.bukkit.event.DelegateEvent;
import com.sk89q.worldguard.bukkit.event.block.BreakBlockEvent;
import com.sk89q.worldguard.bukkit.event.block.PlaceBlockEvent;
import com.sk89q.worldguard.bukkit.event.block.UseBlockEvent;
import com.sk89q.worldguard.bukkit.event.entity.DamageEntityEvent;
import com.sk89q.worldguard.bukkit.event.entity.DestroyEntityEvent;
import com.sk89q.worldguard.bukkit.event.entity.SpawnEntityEvent;
import com.sk89q.worldguard.bukkit.event.entity.UseEntityEvent;
import com.sk89q.worldguard.bukkit.event.inventory.UseItemEvent;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

final class QuietWorldGuard663 implements Listener {
   static void install(JavaPlugin var0) {
      if (Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) {
         try {
            register(var0);
         } catch (RuntimeException | LinkageError var2) {
            var0.getLogger().warning("WorldGuard-Stummschaltung nicht verfügbar: " + var2);
         }
      }
   }

   static void register(JavaPlugin var0) {
      PluginManager var1 = Bukkit.getPluginManager();
      QuietWorldGuard663 var2 = new QuietWorldGuard663();
      int var3 = 0;

      for (Class var5 : List.of(
         BreakBlockEvent.class,
         PlaceBlockEvent.class,
         UseBlockEvent.class,
         UseItemEvent.class,
         SpawnEntityEvent.class,
         DestroyEntityEvent.class,
         UseEntityEvent.class,
         DamageEntityEvent.class
      )) {
         var1.registerEvent(var5, var2, EventPriority.LOWEST, (var0x, var1x) -> {
            if (var1x instanceof DelegateEvent var2x) {
               var2x.setSilent(true);
            }
         }, var0, false);
         var3++;
      }

      var1.registerEvents(var2, var0);
      var0.getLogger().info("TPoD: WorldGuard-Ablehnungsmeldungen in allen Welten deaktiviert (" + var3 + " Ereignistypen; Schutz unverändert).");
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void breakReset(BlockBreakEvent var1) {
      if (var1.isCancelled()) {
         Player var2 = var1.getPlayer();
         Block var3 = var1.getBlock();
         var2.sendBlockChange(var3.getLocation(), var3.getBlockData());
         var2.sendBlockDamage(var3.getLocation(), 0.0F);
      }
   }
}
