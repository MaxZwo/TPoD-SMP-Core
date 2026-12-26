package de.maxzwo.tpodsmp;

import io.papermc.paper.event.entity.EntityPortalReadyEvent;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Trident;
import org.bukkit.entity.AbstractArrow.PickupStatus;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.TNTPrimeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.PortalCreateEvent;

final class SmpSafety32 implements Listener {
   final SmpCore core;
   final Map<UUID, Long> arrows = new HashMap<>();

   SmpSafety32(SmpCore core) {
      this.core = core;
      Bukkit.getPluginManager().registerEvents(this, core);
      Bukkit.getScheduler().runTaskTimer(core, this::expire, 20L, 20L);
   }

   boolean build(World w) {
      return w != null && w.getName().equalsIgnoreCase(this.core.getConfig().getString("worlds.build", "Bau-Welt"));
   }

   boolean protectedWorld(World w) {
      return this.build(w) || this.core.pvp.pvp(w);
   }

   boolean portalAllowed(World from, World to) {
      return !this.build(from) && !this.build(to) && this.core.launch.survival(from) && this.core.launch.survival(to);
   }

   static boolean portalCause(TeleportCause cause) {
      return switch (cause) {
         case NETHER_PORTAL, END_PORTAL, END_GATEWAY -> true;
         default -> false;
      };
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void portal(PlayerPortalEvent e) {
      if (!this.portalAllowed(e.getFrom().getWorld(), e.getTo() == null ? null : e.getTo().getWorld())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void teleport(PlayerTeleportEvent e) {
      if (portalCause(e.getCause()) && !this.portalAllowed(e.getFrom().getWorld(), e.getTo() == null ? null : e.getTo().getWorld())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void entityPortal(EntityPortalEvent e) {
      if (!this.portalAllowed(e.getFrom().getWorld(), e.getTo() == null ? null : e.getTo().getWorld())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void ready(EntityPortalReadyEvent e) {
      if (this.protectedWorld(e.getEntity().getWorld())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void create(PortalCreateEvent e) {
      if (this.protectedWorld(e.getWorld())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void mount(EntityMountEvent e) {
      if (e.getEntity() instanceof Player && e.getMount() instanceof Player) {
         e.setCancelled(true);
      }
   }

   static boolean explosive(Entity e) {
      return e instanceof TNTPrimed || e instanceof ExplosiveMinecart;
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void prime(TNTPrimeEvent e) {
      if (this.protectedWorld(e.getBlock().getWorld())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void primeEntity(ExplosionPrimeEvent e) {
      if (this.protectedWorld(e.getEntity().getWorld()) && explosive(e.getEntity())) {
         e.setCancelled(true);
         e.getEntity().remove();
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void explode(EntityExplodeEvent e) {
      if (this.protectedWorld(e.getEntity().getWorld()) && explosive(e.getEntity())) {
         e.setCancelled(true);
         e.blockList().clear();
         e.getEntity().remove();
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void spawn(EntitySpawnEvent e) {
      if (this.protectedWorld(e.getEntity().getWorld()) && e.getEntity() instanceof TNTPrimed) {
         e.setCancelled(true);
      }
   }

   static boolean disposable(Entity e) {
      return e instanceof AbstractArrow && !(e instanceof Trident);
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void shot(ProjectileLaunchEvent e) {
      if (this.protectedWorld(e.getEntity().getWorld()) && disposable(e.getEntity())) {
         ((AbstractArrow)e.getEntity()).setPickupStatus(PickupStatus.DISALLOWED);
         this.arrows.put(e.getEntity().getUniqueId(), System.currentTimeMillis() + 15000L);
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void land(ProjectileHitEvent e) {
      if (this.protectedWorld(e.getEntity().getWorld()) && disposable(e.getEntity())) {
         UUID id = e.getEntity().getUniqueId();
         this.arrows.remove(id);
         Bukkit.getScheduler().runTask(this.core, () -> {
            Entity a = Bukkit.getEntity(id);
            if (a != null && disposable(a) && this.protectedWorld(a.getWorld())) {
               a.remove();
            }
         });
      }
   }

   @EventHandler
   public void loaded(EntitiesLoadEvent e) {
      if (this.protectedWorld(e.getWorld())) {
         for (Entity entity : e.getEntities()) {
            if (disposable(entity) || entity instanceof TNTPrimed) {
               entity.remove();
            }
         }
      }
   }

   void expire() {
      long now = System.currentTimeMillis();
      Iterator<Entry<UUID, Long>> i = this.arrows.entrySet().iterator();

      while (i.hasNext()) {
         Entry<UUID, Long> entry = i.next();
         Entity e = Bukkit.getEntity(entry.getKey());
         if (e != null && e.isValid()) {
            if (entry.getValue() <= now) {
               if (this.protectedWorld(e.getWorld()) && disposable(e)) {
                  e.remove();
               }

               i.remove();
            }
         } else {
            i.remove();
         }
      }
   }
}
