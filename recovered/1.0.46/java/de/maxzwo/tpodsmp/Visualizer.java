package de.maxzwo.tpodsmp;

import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Region;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.Particle.DustOptions;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

final class Visualizer implements Listener {
   final SmpCore core;
   final Map<UUID, Visualizer.Visual> views = new HashMap<>();
   final DustOptions green = new DustOptions(Color.fromRGB(255, 0, 0), 1.2F);

   Visualizer(SmpCore var1) {
      this.core = var1;
   }

   void start() {
      Bukkit.getPluginManager().registerEvents(this, this.core);
      Bukkit.getScheduler().runTaskTimer(this.core, this::tick, 20L, 10L);
      this.core.getLogger().info("Integrierte SMP-Auswahlvisualisierung aktiv.");
   }

   void close() {
      HandlerList.unregisterAll(this);

      for (UUID var2 : new ArrayList<>(this.views.keySet())) {
         this.clear(var2);
      }
   }

   void clear(UUID var1) {
      Visualizer.Visual var2 = this.views.remove(var1);
      if (var2 != null) {
         var2.labels.forEach(Entity::remove);
      }
   }

   @EventHandler
   public void quit(PlayerQuitEvent var1) {
      this.clear(var1.getPlayer().getUniqueId());
   }

   @EventHandler
   public void world(PlayerChangedWorldEvent var1) {
      this.clear(var1.getPlayer().getUniqueId());
   }

   Visualizer.Bounds bounds(Player var1) {
      if (!this.core.ranks.admin(var1)) {
         return null;
      }

      try {
         LocalSession var2 = WorldEdit.getInstance().getSessionManager().get(BukkitAdapter.adapt(var1));
         Region var3 = var2.getSelection(BukkitAdapter.adapt(var1.getWorld()));
         if (!(var3 instanceof CuboidRegion)) {
            return null;
         }

         BlockVector3 var4 = var3.getMinimumPoint();
         BlockVector3 var5 = var3.getMaximumPoint();
         return new Visualizer.Bounds(var1.getWorld(), var4.x(), var4.y(), var4.z(), var5.x() + 1, var5.y() + 1, var5.z() + 1);
      } catch (Exception var6) {
         return null;
      }
   }

   void tick() {
      for (Player var2 : Bukkit.getOnlinePlayers()) {
         Visualizer.Bounds var3 = this.bounds(var2);
         UUID var4 = var2.getUniqueId();
         if (var3 == null) {
            this.clear(var4);
         } else {
            Visualizer.Visual var5 = this.views.get(var4);
            if (var5 == null || !var5.b.equals(var3)) {
               this.clear(var4);
               var5 = new Visualizer.Visual(var3, new ArrayList<>());
               this.views.put(var4, var5);
            }

            var5.labels.removeIf(var0 -> {
               if (var0.isValid()) {
                  return false;
               }

               var0.remove();
               return true;
            });
            if (var5.labels.size() < 3) {
               this.label(var2, var5.labels, (var3.x + var3.X) / 2.0, var3.Y + 0.38, var3.z - 0.55, "Breite: " + (var3.X - var3.x));
               this.label(var2, var5.labels, var3.x - 0.55, var3.Y + 0.38, (var3.z + var3.Z) / 2.0, "Länge: " + (var3.Z - var3.z));
               this.label(var2, var5.labels, var3.X + 0.55, (var3.y + var3.Y) / 2.0, var3.Z, "Höhe: " + (var3.Y - var3.y));
            }

            this.draw(var2, var3);
         }
      }
   }

   void label(Player var1, List<TextDisplay> var2, double var3, double var5, double var7, String var9) {
      Location var10 = new Location(var1.getWorld(), var3, var5, var7);
      if (!var2.stream().anyMatch(var1x -> var1x.getWorld() == var10.getWorld() && var1x.getLocation().distanceSquared(var10) < 0.001)) {
         if (var10.getWorld().isChunkLoaded(var10.getBlockX() >> 4, var10.getBlockZ() >> 4)) {
            TextDisplay var11 = (TextDisplay)var1.getWorld().spawn(var10, TextDisplay.class, var1x -> {
               var1x.setPersistent(false);
               var1x.setVisibleByDefault(false);
               var1x.setGravity(false);
               var1x.setInvulnerable(true);
               var1x.setBillboard(Billboard.CENTER);
               var1x.setSeeThrough(true);
               var1x.setShadowed(true);
               var1x.setDefaultBackground(false);
               var1x.setBackgroundColor(Color.fromARGB(0));
               var1x.text(Component.text(var9, NamedTextColor.RED));
               var1x.setViewRange(1.5F);
            });
            if (var11.isValid()) {
               var2.add(var11);
               var1.showEntity(this.core, var11);
            } else {
               var11.remove();
            }
         }
      }
   }

   void draw(Player var1, Visualizer.Bounds var2) {
      double[] var3 = new double[]{var2.x, var2.X};
      double[] var4 = new double[]{var2.y, var2.Y};
      double[] var5 = new double[]{var2.z, var2.Z};

      for (double var9 : var4) {
         for (double var14 : var5) {
            this.line(var1, var2.x, var9, var14, var2.X, var9, var14);
         }
      }

      for (double var22 : var3) {
         for (double var30 : var4) {
            this.line(var1, var22, var30, var2.z, var22, var30, var2.Z);
         }
      }

      for (double var23 : var3) {
         for (double var31 : var5) {
            this.line(var1, var23, var2.y, var31, var23, var2.Y, var31);
         }
      }

      var1.spawnParticle(Particle.DUST, (var2.x + var2.X) / 2.0, var2.y + 0.08, (var2.z + var2.Z) / 2.0, 3, 0.12, 0.02, 0.12, 0.0, this.green);
   }

   void line(Player var1, double var2, double var4, double var6, double var8, double var10, double var12) {
      double var14 = var8 - var2;
      double var16 = var10 - var4;
      double var18 = var12 - var6;
      int var20 = Math.min(48, Math.max(1, (int)Math.ceil(Math.sqrt(var14 * var14 + var16 * var16 + var18 * var18) / 0.65)));

      for (int var21 = 0; var21 <= var20; var21++) {
         double var22 = (double)var21 / var20;
         Location var24 = new Location(var1.getWorld(), var2 + var14 * var22, var4 + var16 * var22, var6 + var18 * var22);
         if (var24.distanceSquared(var1.getLocation()) <= 9216.0) {
            var1.spawnParticle(Particle.DUST, var24, 1, 0.0, 0.0, 0.0, 0.0, this.green);
         }
      }
   }

   record Bounds(World world, int x, int y, int z, int X, int Y, int Z) {
   }

   record Visual(Visualizer.Bounds b, List<TextDisplay> labels) {
   }
}
