package de.maxzwo.tpodsmp;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogBase.DialogAfterAction;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry.Builder;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.body.ItemDialogBody;
import io.papermc.paper.registry.data.dialog.input.BooleanDialogInput;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput.MultilineOptions;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.ItemDisplay.ItemDisplayTransform;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class BuildShowcase121 implements Listener {
   static SmpCore core;
   static BuildShowcase121 listener;
   static Path path;
   static boolean ready;
   static BukkitTask animation;
   static final NamespacedKey ID = new NamespacedKey("tpodsmp", "bauvitrine");
   static final Map<String, BuildShowcase121.Case> cases = new LinkedHashMap<>();
   static final Map<String, List<Entity>> entities = new HashMap<>();
   static final Map<String, ItemDisplay> exhibited = new HashMap<>();
   static final Map<String, Long> interactions = new HashMap<>();

   static void install(SmpCore p) {
      core = p;
      path = p.getDataFolder().toPath().resolve("bau-vitrinen.yml");
      listener = new BuildShowcase121();

      try {
         YamlConfiguration cfg = new YamlConfiguration();
         if (Files.exists(path)) {
            cfg.load(path.toFile());
         }

         ConfigurationSection all = cfg.getConfigurationSection("cases");
         if (all != null) {
            for (String key : all.getKeys(false)) {
               ConfigurationSection n = all.getConfigurationSection(key);
               BuildShowcase121.Case c = new BuildShowcase121.Case();
               c.owner = UUID.fromString(n.getString("owner"));
               c.world = UUID.fromString(n.getString("world"));
               c.x = n.getInt("x");
               c.y = n.getInt("y");
               c.z = n.getInt("z");
               c.yaw = (float)n.getDouble("yaw");
               c.description = n.getString("description", "");
               c.label = n.getBoolean("label", true);
               c.item = n.getItemStack("item");
               cases.put(c.key(), c);
            }
         }

         ready = true;
         Bukkit.getPluginManager().registerEvents(listener, p);

         for (BuildShowcase121.Case c : cases.values()) {
            safeSpawn(c);
         }
      } catch (Exception ex) {
         ready = false;
         p.getLogger().warning("Bau-Vitrinen: Datendatei konnte nicht vollständig geladen werden. Keine Änderungen: " + ex.getClass().getSimpleName());
      }
   }

   static void save() throws Exception {
      if (!ready) {
         throw new IllegalStateException("Vitrinen nicht geladen");
      }

      YamlConfiguration cfg = new YamlConfiguration();

      for (BuildShowcase121.Case c : cases.values()) {
         String k = "cases." + c.key() + ".";
         cfg.set(k + "owner", c.owner.toString());
         cfg.set(k + "world", c.world.toString());
         cfg.set(k + "x", c.x);
         cfg.set(k + "y", c.y);
         cfg.set(k + "z", c.z);
         cfg.set(k + "yaw", c.yaw);
         cfg.set(k + "description", c.description);
         cfg.set(k + "label", c.label);
         cfg.set(k + "item", c.item);
      }

      Store.save(cfg, path);
   }

   static BuildShowcase121.Case at(Block b) {
      BuildShowcase121.Case c = cases.get(b.getWorld().getUID() + ":" + b.getX() + ":" + b.getY() + ":" + b.getZ());
      return c == null ? cases.get(b.getWorld().getUID() + ":" + b.getX() + ":" + (b.getY() - 1) + ":" + b.getZ()) : c;
   }

   static boolean permitted(Player p, BuildShowcase121.Case c) {
      return BuildTools121.allowed(p)
         && p.getWorld().getUID().equals(c.world)
         && c.location() != null
         && p.getLocation().distanceSquared(c.location().add(0.5, 1.0, 0.5)) <= 64.0
         && BuildTools121.mayRemove(p, c.location().getBlock())
         && BuildTools121.mayRemove(p, c.location().getBlock().getRelative(BlockFace.UP));
   }

   static void place(Player p, Block target, Block against) {
      if (ready
         && BuildTools121.allowed(p)
         && BuildTools121.held(p).equals("display_case")
         && at(target) == null
         && at(target.getRelative(BlockFace.UP)) == null
         && target.getType().isAir()
         && target.getRelative(BlockFace.UP).getType().isAir()
         && target.getY() + 1 < target.getWorld().getMaxHeight()) {
         Block upper = target.getRelative(BlockFace.UP);
         BlockState old = target.getState();
         BlockState up = upper.getState();
         if (BuildTools121.mayPlace(p, target, Material.BARRIER, against)) {
            if (!BuildTools121.mayPlace(p, upper, Material.BARRIER, target)) {
               old.update(true, false);
            } else {
               old.update(true, false);
               up.update(true, false);
               ItemStack token = p.getInventory().getItemInMainHand().clone();
               BuildShowcase121.Case c = new BuildShowcase121.Case();
               c.owner = p.getUniqueId();
               c.world = target.getWorld().getUID();
               c.x = target.getX();
               c.y = target.getY();
               c.z = target.getZ();
               c.yaw = p.getLocation().getYaw() + 180.0F;
               cases.put(c.key(), c);
               boolean consumed = false;

               try {
                  save();
                  BuildTools121.consume(p);
                  consumed = true;
                  p.saveData();
                  spawn(c);
                  p.playSound(target.getLocation(), Sound.BLOCK_GLASS_PLACE, 1.0F, 1.0F);
               } catch (Exception ex) {
                  cases.remove(c.key());
                  despawn(c);
                  if (consumed) {
                     p.getInventory().setItemInMainHand(token);
                     p.saveData();
                  }

                  try {
                     save();
                  } catch (Exception var11) {
                  }

                  core.getLogger().warning("Vitrine konnte nicht erstellt werden: " + ex.getClass().getSimpleName());
               }
            }
         }
      }
   }

   static void spawn(BuildShowcase121.Case c) {
      Location at = c.location();
      if (at != null && BuildToolNpc120.build(at.getWorld()) && at.getWorld().isChunkLoaded(c.x >> 4, c.z >> 4) && !entities.containsKey(c.key())) {
         World w = at.getWorld();
         List<Entity> out = new ArrayList<>();
         entities.put(c.key(), out);

         try {
            ItemStack model = BuildToolNpc120.byKind("display_case");
            out.add(w.spawn(at.clone().add(0.5, 0.5, 0.5), ItemDisplay.class, e -> {
               e.setPersistent(false);
               e.setInvulnerable(true);
               e.setItemStack(model);
               e.setItemDisplayTransform(ItemDisplayTransform.NONE);
               e.setRotation(c.yaw, 0.0F);
            }));
            out.add(w.spawn(at.clone().add(0.5, 0.0, 0.5), Interaction.class, e -> {
               e.setPersistent(false);
               e.setResponsive(true);
               e.setInteractionWidth(1.0F);
               e.setInteractionHeight(2.0F);
               e.getPersistentDataContainer().set(ID, PersistentDataType.STRING, c.key());
            }));
            if (c.item != null) {
               ItemDisplay display = (ItemDisplay)w.spawn(at.clone().add(0.5, 1.35, 0.5), ItemDisplay.class, e -> {
                  e.setPersistent(false);
                  e.setInvulnerable(true);
                  e.setItemStack(c.item);
                  e.setItemDisplayTransform(ItemDisplayTransform.FIXED);
                  e.setBillboard(itemBillboard());
                  e.setRotation(0.0F, 0.0F);
                  e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.55F), new Quaternionf()));
               });
               out.add(display);
               exhibited.put(c.key(), display);
            }

            if (c.label && c.item != null) {
               out.add(
                  w.spawn(
                     at.clone().add(0.5, 3.15, 0.5),
                     TextDisplay.class,
                     e -> {
                        e.setPersistent(false);
                        e.setInvulnerable(true);
                        e.text(
                           (Component)(c.item == null
                              ? BuildTools121.t("&fVitrine")
                              : (
                                 c.item.getItemMeta().displayName() != null
                                    ? c.item.getItemMeta().displayName()
                                    : Component.text(GermanItems563.name(c.item), NamedTextColor.WHITE)
                              ))
                        );
                        e.setBillboard(Billboard.CENTER);
                        e.setDefaultBackground(false);
                        e.setBackgroundColor(Color.fromARGB(0));
                        e.setShadowed(true);
                        e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.7F), new Quaternionf()));
                     }
                  )
               );
            }
         } catch (Exception ex) {
            despawn(c);
            throw new IllegalStateException("Vitrinenmodell konnte nicht geladen werden", ex);
         }
      }
   }

   static Billboard itemBillboard() {
      return Billboard.VERTICAL;
   }

   static void despawn(BuildShowcase121.Case c) {
      exhibited.remove(c.key());
      List<Entity> old = entities.remove(c.key());
      if (old != null) {
         old.forEach(Entity::remove);
      }
   }

   static void safeSpawn(BuildShowcase121.Case c) {
      try {
         spawn(c);
      } catch (Exception ex) {
         core.getLogger().warning("Vitrinenmodell konnte nicht geladen werden: " + ex.getClass().getSimpleName());
      }
   }

   static void refresh(BuildShowcase121.Case c) {
      despawn(c);
      safeSpawn(c);
   }

   static BuildShowcase121.Case from(Entity e) {
      return cases.get(e.getPersistentDataContainer().get(ID, PersistentDataType.STRING));
   }

   static void interactOnce(Player p, BuildShowcase121.Case c, boolean left) {
      if (p.isOnline()
         && BuildToolNpc120.build(p.getWorld())
         && cases.get(c.key()) == c
         && c.location() != null
         && p.getWorld().getUID().equals(c.world)
         && !(p.getLocation().distanceSquared(c.location().add(0.5, 1.0, 0.5)) > 64.0)) {
         String key = p.getUniqueId() + ":" + c.key() + ":" + left;
         long now = System.currentTimeMillis();
         if (now - interactions.getOrDefault(key, 0L) >= 150L) {
            interactions.put(key, now);
            if (interactions.size() > 512) {
               interactions.entrySet().removeIf(x -> now - x.getValue() > 1000L);
            }

            if (left) {
               if (p.isSneaking()) {
                  if (permitted(p, c)) {
                     replace(p, c);
                  } else {
                     SmpCore.msg(p, "&cDu hast hier keine Baurechte.");
                  }
               }
            } else {
               if (p.isSneaking() && permitted(p, c)) {
                  settings(p, c);
               } else if (c.item != null) {
                  view(p, c);
               }
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void interact(PlayerInteractEntityEvent e) {
      if (e.getHand() == EquipmentSlot.HAND) {
         BuildShowcase121.Case c = from(e.getRightClicked());
         if (c != null) {
            e.setCancelled(true);
            Player p = e.getPlayer();
            Bukkit.getScheduler().runTask(core, () -> interactOnce(p, c, false));
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void interactAt(PlayerInteractAtEntityEvent e) {
      this.interact(e);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void hit(PrePlayerAttackEntityEvent e) {
      BuildShowcase121.Case c = from(e.getAttacked());
      if (c != null) {
         e.setCancelled(true);
         Player p = e.getPlayer();
         Bukkit.getScheduler().runTask(core, () -> interactOnce(p, c, true));
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void damage(EntityDamageByEntityEvent e) {
      BuildShowcase121.Case c = from(e.getEntity());
      if (c != null) {
         e.setCancelled(true);
         if (e.getDamager() instanceof Player p) {
            Bukkit.getScheduler().runTask(core, () -> interactOnce(p, c, true));
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void block(BlockPlaceEvent e) {
      if (!BuildTools121.validating && at(e.getBlockPlaced()) != null) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void load(ChunkLoadEvent e) {
      if (ready) {
         for (BuildShowcase121.Case c : cases.values()) {
            if (c.world.equals(e.getWorld().getUID()) && c.x >> 4 == e.getChunk().getX() && c.z >> 4 == e.getChunk().getZ()) {
               safeSpawn(c);
            }
         }
      }
   }

   @EventHandler
   public void unload(ChunkUnloadEvent e) {
      for (BuildShowcase121.Case c : cases.values()) {
         if (c.world.equals(e.getWorld().getUID()) && c.x >> 4 == e.getChunk().getX() && c.z >> 4 == e.getChunk().getZ()) {
            despawn(c);
         }
      }
   }

   static void view(Player p, BuildShowcase121.Case c) {
      if (c.item != null) {
         ItemStack item = c.item.clone();
         Component title = item.getItemMeta().displayName() != null ? item.getItemMeta().displayName() : BuildTools121.t("&6" + GermanItems563.name(item));
         ItemDialogBody body = DialogBody.item(
            item, DialogBody.plainMessage(BuildTools121.t(c.description.isBlank() ? " " : c.description), 300), true, true, 22, 22
         );
         DialogBase base = DialogBase.create(title, null, true, false, DialogAfterAction.CLOSE, List.of(body), List.of());
         p.showDialog(
            Dialog.create(b -> ((Builder)b.empty()).base(base).type(DialogType.notice(ActionButton.create(BuildTools121.t("&7Schließen"), null, 220, null))))
         );
      }
   }

   static void settings(Player p, BuildShowcase121.Case c) {
      if (permitted(p, c)) {
         UUID token = UUID.randomUUID();
         BuildTools121.sessions.put(p.getUniqueId(), token);
         BooleanDialogInput check = DialogInput.bool("label", BuildTools121.t("&fHologramm anzeigen"), c.label, "true", "false");
         MultilineOptions multi = MultilineOptions.create(null, 200);
         TextDialogInput input = DialogInput.text("description", 300, BuildTools121.t("&fVitrine Beschreibung"), true, c.description, 600, multi);
         ActionButton saveButton = BuildTools121.button("&aSpeichern", BuildTools121.cb(p, token, v -> {
            if (permitted(p, c) && cases.get(c.key()) == c) {
               BuildTools121.sessions.remove(p.getUniqueId());
               String old = c.description;
               boolean ol = c.label;
               c.description = Optional.ofNullable(v.getText("description")).orElse("");
               if (c.description.length() > 600) {
                  c.description = c.description.substring(0, 600);
               }

               c.label = Boolean.TRUE.equals(v.getBoolean("label"));

               try {
                  save();
               } catch (Exception ex) {
                  c.description = old;
                  c.label = ol;
                  return;
               }

               refresh(c);
               p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 1.0F, 1.0F);
            }
         }));
         ActionButton removeButton = BuildTools121.button("&cVitrine aufheben", BuildTools121.cb(p, token, v -> {
            BuildTools121.sessions.remove(p.getUniqueId());
            remove(p, c);
         }));
         DialogBase base = DialogBase.create(
            BuildTools121.t("&eVitrine Einstellungen"), null, true, false, DialogAfterAction.CLOSE, List.of(), List.of(check, input)
         );
         p.showDialog(Dialog.create(b -> ((Builder)b.empty()).base(base).type(DialogType.multiAction(List.of(saveButton, removeButton), null, 2))));
      }
   }

   static boolean room(Player p, List<ItemStack> items) {
      ItemStack[] contents = p.getInventory().getStorageContents();

      for (ItemStack in : items) {
         if (in != null) {
            int left = in.getAmount();

            for (int i = 0; i < contents.length && left > 0; i++) {
               ItemStack cur = contents[i];
               if (cur != null && cur.isSimilar(in)) {
                  int n = Math.min(left, cur.getMaxStackSize() - cur.getAmount());
                  if (n > 0) {
                     cur = cur.clone();
                     cur.setAmount(cur.getAmount() + n);
                     contents[i] = cur;
                     left -= n;
                  }
               }
            }

            for (int i = 0; i < contents.length && left > 0; i++) {
               if (contents[i] == null || contents[i].getType().isAir()) {
                  int n = Math.min(left, in.getMaxStackSize());
                  contents[i] = in.asQuantity(n);
                  left -= n;
               }
            }

            if (left > 0) {
               return false;
            }
         }
      }

      return true;
   }

   static void replace(Player p, BuildShowcase121.Case c) {
      if (permitted(p, c) && cases.get(c.key()) == c) {
         ItemStack in = p.getInventory().getItemInMainHand();
         ItemStack previous = c.item;
         if (previous != null && !room(p, List.of(previous))) {
            p.sendMessage(Component.text("Dein Inventar ist voll.", NamedTextColor.RED));
         } else if (!in.getType().isAir() || previous != null) {
            c.item = in.getType().isAir() ? null : in.asOne();

            try {
               save();
            } catch (Exception ex) {
               c.item = previous;
               return;
            }

            if (!in.getType().isAir()) {
               BuildTools121.consume(p);
            }

            if (previous != null) {
               p.getInventory().addItem(new ItemStack[]{previous});
            }

            p.saveData();
            refresh(c);
            p.playSound(p.getLocation(), c.item == null ? Sound.ENTITY_ITEM_FRAME_REMOVE_ITEM : Sound.ENTITY_ITEM_FRAME_ADD_ITEM, 1.0F, 1.0F);
         }
      }
   }

   static void remove(Player p, BuildShowcase121.Case c) {
      if (permitted(p, c) && cases.get(c.key()) == c) {
         List<ItemStack> give = new ArrayList<>();
         give.add(BuildToolNpc120.byKind("display_case"));
         if (c.item != null) {
            give.add(c.item);
         }

         if (!room(p, give)) {
            p.sendMessage(Component.text("Dein Inventar ist voll.", NamedTextColor.RED));
         } else {
            Location at = c.location();
            if (BuildTools121.mayRemove(p, at.getBlock()) && BuildTools121.mayRemove(p, at.getBlock().getRelative(BlockFace.UP))) {
               cases.remove(c.key());

               try {
                  save();
               } catch (Exception ex) {
                  cases.put(c.key(), c);
                  return;
               }

               despawn(c);
               p.getInventory().addItem(give.toArray(ItemStack[]::new));
               p.saveData();
               p.closeInventory();
               p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0F, 1.0F);
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void breakBlock(BlockBreakEvent e) {
      if (!BuildTools121.validating && at(e.getBlock()) != null) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void explode(EntityExplodeEvent e) {
      e.blockList().removeIf(b -> at(b) != null);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void explode(BlockExplodeEvent e) {
      e.blockList().removeIf(b -> at(b) != null);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void piston(BlockPistonExtendEvent e) {
      if (e.getBlocks().stream().anyMatch(b -> at(b) != null || at(b.getRelative(e.getDirection())) != null)) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void piston(BlockPistonRetractEvent e) {
      if (e.getBlocks().stream().anyMatch(b -> at(b) != null || at(b.getRelative(e.getDirection().getOppositeFace())) != null)) {
         e.setCancelled(true);
      }
   }

   static void close() {
      if (animation != null) {
         animation.cancel();
         animation = null;
      }

      interactions.clear();
      ready = false;

      for (BuildShowcase121.Case c : cases.values()) {
         despawn(c);
      }

      cases.clear();
      exhibited.clear();
      if (listener != null) {
         HandlerList.unregisterAll(listener);
      }

      core = null;
   }

   static class Case {
      UUID owner;
      UUID world;
      int x;
      int y;
      int z;
      float yaw;
      ItemStack item;
      String description = "";
      boolean label = true;

      String key() {
         return this.world + ":" + this.x + ":" + this.y + ":" + this.z;
      }

      Location location() {
         World w = Bukkit.getWorld(this.world);
         return w == null ? null : new Location(w, this.x, this.y, this.z);
      }
   }
}
