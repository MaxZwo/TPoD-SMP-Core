package de.maxzwo.tpodsmp;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.world.*;
import io.papermc.paper.event.entity.EntityPortalReadyEvent;

/** Hard world protection, independent of WorldGuard bypass or existing portal frames. */
final class SmpSafety32 implements Listener {
 final SmpCore core;
 final Map<UUID,Long> arrows=new HashMap<>();
 SmpSafety32(SmpCore core){this.core=core;Bukkit.getPluginManager().registerEvents(this,core);
  Bukkit.getScheduler().runTaskTimer(core,this::expire,20,20);
 }
 boolean build(World w){return w!=null&&w.getName().equalsIgnoreCase(core.getConfig().getString("worlds.build","Bau-Welt"));}
 boolean protectedWorld(World w){return build(w)||core.pvp.pvp(w);}
 boolean portalAllowed(World from,World to){return !build(from)&&!build(to)&&core.launch.survival(from)&&core.launch.survival(to);}
 static boolean portalCause(PlayerTeleportEvent.TeleportCause cause){return switch(cause){case NETHER_PORTAL,END_PORTAL,END_GATEWAY->true;default->false;};}
 @EventHandler(priority=EventPriority.HIGHEST) public void portal(PlayerPortalEvent e){if(!portalAllowed(e.getFrom().getWorld(),e.getTo()==null?null:e.getTo().getWorld()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void teleport(PlayerTeleportEvent e){if(portalCause(e.getCause())&&!portalAllowed(e.getFrom().getWorld(),e.getTo()==null?null:e.getTo().getWorld()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void entityPortal(EntityPortalEvent e){if(!portalAllowed(e.getFrom().getWorld(),e.getTo()==null?null:e.getTo().getWorld()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void ready(EntityPortalReadyEvent e){if(protectedWorld(e.getEntity().getWorld()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void create(PortalCreateEvent e){if(protectedWorld(e.getWorld()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void mount(EntityMountEvent e){if(e.getEntity() instanceof Player&&e.getMount() instanceof Player)e.setCancelled(true);}
 static boolean explosive(Entity e){return e instanceof TNTPrimed||e instanceof ExplosiveMinecart;}
 @EventHandler(priority=EventPriority.HIGHEST) public void prime(TNTPrimeEvent e){if(protectedWorld(e.getBlock().getWorld()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void primeEntity(ExplosionPrimeEvent e){if(protectedWorld(e.getEntity().getWorld())&&explosive(e.getEntity())){e.setCancelled(true);e.getEntity().remove();}}
 @EventHandler(priority=EventPriority.HIGHEST) public void explode(EntityExplodeEvent e){if(protectedWorld(e.getEntity().getWorld())&&explosive(e.getEntity())){e.setCancelled(true);e.blockList().clear();e.getEntity().remove();}}
 @EventHandler(priority=EventPriority.HIGHEST) public void spawn(EntitySpawnEvent e){if(protectedWorld(e.getEntity().getWorld())&&e.getEntity() instanceof TNTPrimed)e.setCancelled(true);}
 static boolean disposable(Entity e){return e instanceof AbstractArrow&&!(e instanceof Trident);}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void shot(ProjectileLaunchEvent e){
  if(protectedWorld(e.getEntity().getWorld())&&disposable(e.getEntity())){((AbstractArrow)e.getEntity()).setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);arrows.put(e.getEntity().getUniqueId(),System.currentTimeMillis()+15000);}
 }
 @EventHandler(priority=EventPriority.MONITOR) public void land(ProjectileHitEvent e){
  if(protectedWorld(e.getEntity().getWorld())&&disposable(e.getEntity())){UUID id=e.getEntity().getUniqueId();arrows.remove(id);Bukkit.getScheduler().runTask(core,()->{Entity a=Bukkit.getEntity(id);if(a!=null&&disposable(a)&&protectedWorld(a.getWorld()))a.remove();});}
 }
 @EventHandler public void loaded(EntitiesLoadEvent e){if(protectedWorld(e.getWorld()))for(Entity entity:e.getEntities())if(disposable(entity)||entity instanceof TNTPrimed)entity.remove();}
 void expire(){long now=System.currentTimeMillis();for(var i=arrows.entrySet().iterator();i.hasNext();){var entry=i.next();Entity e=Bukkit.getEntity(entry.getKey());if(e==null||!e.isValid()){i.remove();continue;}if(entry.getValue()<=now){if(protectedWorld(e.getWorld())&&disposable(e))e.remove();i.remove();}}}
}
