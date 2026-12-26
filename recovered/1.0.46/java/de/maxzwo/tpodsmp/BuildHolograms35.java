package de.maxzwo.tpodsmp;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogBase.DialogAfterAction;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry.Builder;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

final class BuildHolograms35 implements Listener {
   static final NamespacedKey ID = new NamespacedKey("tpodsmp", "own_hologram35");
   static final Map<UUID, BuildHolograms35.Holo> records = new LinkedHashMap<>();
   final Map<UUID, BuildHolograms35.Pair> spawned = new HashMap<>();
   final SmpCore core;
   final Path file;
   boolean ready;
   final Map<UUID, Long> clicks = new HashMap<>();

   BuildHolograms35(SmpCore core) {
      this.core = core;
      this.file = core.dir().resolve("bau-hologramme.yml");

      try {
         YamlConfiguration cfg = new YamlConfiguration();
         if (Files.exists(this.file)) {
            cfg.load(this.file.toFile());
         }

         ConfigurationSection all = cfg.getConfigurationSection("holograms");
         if (all != null) {
            for (String key : all.getKeys(false)) {
               ConfigurationSection n = all.getConfigurationSection(key);
               BuildHolograms35.Holo h = new BuildHolograms35.Holo(
                  UUID.fromString(key),
                  UUID.fromString(n.getString("owner")),
                  UUID.fromString(n.getString("world")),
                  n.getDouble("x"),
                  n.getDouble("y"),
                  n.getDouble("z"),
                  n.getString("text", "")
               );
               if (!valid(h.text)) {
                  throw new IllegalArgumentException("Invalid hologram " + key);
               }

               records.put(h.id, h);
            }
         }

         this.ready = true;
         Bukkit.getPluginManager().registerEvents(this, core);

         for (BuildHolograms35.Holo h : records.values()) {
            this.spawn(h);
         }
      } catch (Exception e) {
         this.ready = false;
         records.clear();
         core.getLogger().warning("Eigene Hologramme: Datei konnte nicht sicher gelesen werden; unverändert.");
      }
   }

   static int visible(String s) {
      String plain = s.replaceAll("(?i)(?:&|§)x(?:(?:&|§)[0-9a-f]){6}", "")
         .replaceAll("(?i)(?:&|§)#[0-9a-f]{6}", "")
         .replaceAll("(?i)(?:&|§)[0-9a-fk-orghijpqs]", "");
      return plain.codePointCount(0, plain.length());
   }

   static boolean valid(String s) {
      return s != null && s.length() <= 512 && !s.isBlank() && visible(s) > 0 && visible(s) <= 30 && s.codePoints().noneMatch(Character::isISOControl);
   }

   static boolean intersects(World w, int x0, int y0, int z0, int x1, int y1, int z1) {
      return records.values()
         .stream()
         .anyMatch(h -> h.world.equals(w.getUID()) && h.x >= x0 && h.x < x1 + 1 && h.z >= z0 && h.z < z1 + 1 && h.y >= y0 && h.y < y1 + 3);
   }

   void save() throws Exception {
      if (!this.ready) {
         throw new IllegalStateException();
      }

      YamlConfiguration cfg = new YamlConfiguration();

      for (BuildHolograms35.Holo h : records.values()) {
         String k = "holograms." + h.id + ".";
         cfg.set(k + "owner", h.owner.toString());
         cfg.set(k + "world", h.world.toString());
         cfg.set(k + "x", h.x);
         cfg.set(k + "y", h.y);
         cfg.set(k + "z", h.z);
         cfg.set(k + "text", h.text);
      }

      Store.save(cfg, this.file);
   }

   boolean permitted(Player p, Location at) {
      return this.ready
         && at != null
         && BuildToolNpc120.allowed(p)
         && p.getWorld().equals(at.getWorld())
         && p.getLocation().distanceSquared(at) <= 100.0
         && at.getWorld().isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)
         && BuildTools121.mayRemove(p, at.getBlock())
         && BuildTools121.mayRemove(p, at.clone().subtract(0.0, 1.5, 0.0).getBlock());
   }

   boolean mayEdit(Player p, BuildHolograms35.Holo h) {
      return h != null && h.owner.equals(p.getUniqueId()) && records.get(h.id) == h && this.permitted(p, h.location());
   }

   void spawn(BuildHolograms35.Holo h) {
      Location at = h.location();
      if (at != null
         && BuildToolNpc120.build(at.getWorld())
         && at.getWorld().isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)
         && !this.spawned.containsKey(h.id)) {
         TextDisplay d = (TextDisplay)at.getWorld().spawn(at, TextDisplay.class, t -> {
            t.setPersistent(false);
            t.setInvulnerable(true);
            t.setGravity(false);
            t.setBillboard(Billboard.CENTER);
            t.setDefaultBackground(false);
            t.setBackgroundColor(Color.fromARGB(0));
            t.setShadowed(true);
            t.setLineWidth(1024);
            t.text(Style.text(h.text).decoration(TextDecoration.ITALIC, false));
            t.getPersistentDataContainer().set(ID, PersistentDataType.STRING, h.id.toString());
         });

         try {
            Interaction hit = (Interaction)at.getWorld().spawn(at.clone().subtract(0.0, 0.1, 0.0), Interaction.class, i -> {
               i.setPersistent(false);
               i.setInvulnerable(true);
               i.setResponsive(true);
               i.setInteractionHeight(0.5F);
               i.setInteractionWidth(Math.max(0.65F, visible(h.text) * 0.12F));
               i.getPersistentDataContainer().set(ID, PersistentDataType.STRING, h.id.toString());
            });
            this.spawned.put(h.id, new BuildHolograms35.Pair(d, hit));
         } catch (RuntimeException e) {
            d.remove();
            throw e;
         }
      }
   }

   void despawn(UUID id) {
      BuildHolograms35.Pair pair = this.spawned.remove(id);
      if (pair != null) {
         pair.text.remove();
         pair.hit.remove();
      }
   }

   void placeDialog(Player p, Block block) {
      Location at = block.getLocation().add(0.5, 2.15, 0.5);
      if (!this.permitted(p, at) || !BuildTools121.held(p).equals("own_hologram")) {
         SmpCore.msg(p, "&cHier kannst du kein Hologramm platzieren.");
      } else if (records.values().stream().filter(h -> h.owner.equals(p.getUniqueId())).count() >= 128L) {
         SmpCore.msg(p, "&cDu hast das Limit von 128 eigenen Hologrammen erreicht.");
      } else {
         this.input(p, "", value -> this.place(p, at, value));
      }
   }

   void input(Player p, String initial, Consumer<String> action) {
      UUID token = UUID.randomUUID();
      BuildTools121.sessions.put(p.getUniqueId(), token);
      p.showDialog(
         Dialog.create(
            factory -> ((Builder)factory.empty())
               .base(
                  DialogBase.create(
                     Style.text("&eHologramm Text"),
                     null,
                     true,
                     false,
                     DialogAfterAction.CLOSE,
                     List.of(),
                     List.of(DialogInput.text("text", 220, Style.text("&fEingabe"), true, initial, 512, null))
                  )
               )
               .type(DialogType.notice(ActionButton.create(Style.text("&aBestätigen"), null, 220, BuildTools121.cb(p, token, v -> {
                  BuildTools121.sessions.remove(p.getUniqueId());
                  action.accept(v.getText("text"));
               }))))
         )
      );
   }

   void success(Player p, String label) {
      p.showTitle(Title.title(Style.text("&a✔"), Style.text("&e" + label)));
   }

   void place(Player p, Location at, String text) {
      if (text != null && valid(text.trim())) {
         if (this.permitted(p, at)
            && BuildTools121.held(p).equals("own_hologram")
            && !records.values()
               .stream()
               .anyMatch(hx -> hx.world.equals(at.getWorld().getUID()) && hx.location() != null && hx.location().distanceSquared(at) < 0.15)) {
            if (records.values().stream().filter(hx -> hx.owner.equals(p.getUniqueId())).count() < 128L) {
               BuildHolograms35.Holo h = new BuildHolograms35.Holo(
                  UUID.randomUUID(), p.getUniqueId(), at.getWorld().getUID(), at.getX(), at.getY(), at.getZ(), text.trim()
               );
               records.put(h.id, h);

               try {
                  this.spawn(h);
                  this.save();
                  BuildTools121.consume(p);
                  p.saveData();
                  this.success(p, "Hologramm gesetzt");
               } catch (Exception e) {
                  records.remove(h.id);
                  this.despawn(h.id);

                  try {
                     this.save();
                  } catch (Exception var7) {
                  }

                  SmpCore.msg(p, "&cHologramm konnte nicht gespeichert werden.");
               }
            }
         }
      } else {
         SmpCore.msg(p, "&cDer Text muss 1 bis 30 sichtbare Zeichen enthalten.");
      }
   }

   static ItemStack menuItem(Material material, String name, String... lore) {
      ItemStack i = new ItemStack(material);
      ItemMeta meta = i.getItemMeta();
      meta.displayName(Style.text(name).decoration(TextDecoration.ITALIC, false));
      meta.lore(Arrays.stream(lore).map(Style::text).map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
      i.setItemMeta(meta);
      return i;
   }

   static void fillSlots(Inventory inv) {
      for (int i = 0; i < inv.getSize(); i++) {
         inv.setItem(i, CreativeAxe39.filler());
      }
   }

   static ItemStack choice(boolean yes) {
      ItemStack i = menuItem(Material.PAPER, yes ? "&aHologramm abbauen" : "&cHologramm nicht abbauen");
      ItemMeta meta = i.getItemMeta();
      meta.setItemModel(NamespacedKey.minecraft(yes ? "tpod/gui/confirm_flat" : "tpod/gui/decline_flat"));
      i.setItemMeta(meta);
      return i;
   }

   void edit(Player p, BuildHolograms35.Holo h) {
      if (!this.mayEdit(p, h)) {
         SmpCore.msg(p, "&cDu kannst hier nur deine eigenen Hologramme bearbeiten.");
      } else {
         BuildHolograms35.Menu m = new BuildHolograms35.Menu(h, false);
         m.inv = Bukkit.createInventory(m, InventoryType.HOPPER, CreativeAxe39.holoTitle(this.core, p, "Hologramm bearbeiten"));
         fillSlots(m.inv);
         m.inv.setItem(1, menuItem(Material.NAME_TAG, "&eHologramm umbenennen", "&8► &fGib dem Hologramm einen", "  &fneuen Anzeigetext."));
         m.inv
            .setItem(
               3,
               menuItem(Material.LAVA_BUCKET, "&cHologramm abbauen", "&8► &fKlicke hier, um das &eHologramm", "  &fin dein Inventar legen zu", "  &flassen.")
            );
         p.openInventory(m.inv);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void menuClick(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof BuildHolograms35.Menu m) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player p) {
            int var6 = e.getRawSlot();
            if (m.confirm ? var6 == 0 || var6 == 4 : var6 == 1 || var6 == 3) {
               Bukkit.getScheduler().runTask(this.core, () -> {
                  if (p.isOnline() && p.getOpenInventory().getTopInventory().getHolder() == m) {
                     if (!this.mayEdit(p, m.h)) {
                        p.closeInventory();
                     } else {
                        if (m.confirm) {
                           p.closeInventory();
                           if (var6 == 4) {
                              this.remove(p, m.h);
                           }
                        } else if (var6 == 1) {
                           p.closeInventory();
                           this.input(p, m.h.text, value -> this.rename(p, m.h, value));
                        } else {
                           this.confirm(p, m.h);
                        }
                     }
                  }
               });
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void menuDrag(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof BuildHolograms35.Menu) {
         e.setCancelled(true);
      }
   }

   void rename(Player p, BuildHolograms35.Holo h, String value) {
      if (this.mayEdit(p, h) && value != null && valid(value.trim())) {
         BuildHolograms35.Holo next = new BuildHolograms35.Holo(h.id, h.owner, h.world, h.x, h.y, h.z, value.trim());
         records.put(h.id, next);

         try {
            this.save();
         } catch (Exception e) {
            records.put(h.id, h);
            return;
         }

         this.despawn(h.id);
         this.spawn(next);
         p.sendActionBar(Style.text("&a✔ &7&oText geändert"));
      } else {
         SmpCore.msg(p, "&cDer Text muss 1 bis 30 sichtbare Zeichen enthalten.");
      }
   }

   void confirm(Player p, BuildHolograms35.Holo h) {
      if (this.mayEdit(p, h)) {
         BuildHolograms35.Menu m = new BuildHolograms35.Menu(h, true);
         m.inv = Bukkit.createInventory(m, InventoryType.HOPPER, CreativeAxe39.holoTitle(this.core, p, "Hologramm abbauen?"));

         for (int i = 0; i < m.inv.getSize(); i++) {
            m.inv.setItem(i, CreativeAxe39.confirmFiller());
         }

         m.inv.setItem(0, choice(false));
         m.inv.setItem(2, BuildToolNpc120.byKind("own_hologram"));
         m.inv.setItem(4, choice(true));
         p.openInventory(m.inv);
      }
   }

   void remove(Player p, BuildHolograms35.Holo h) {
      if (this.mayEdit(p, h)) {
         ItemStack token = BuildToolNpc120.byKind("own_hologram");
         if (!BuildShowcase121.room(p, List.of(token))) {
            SmpCore.msg(p, "&cDein Inventar ist voll.");
         } else {
            records.remove(h.id);

            try {
               this.save();
            } catch (Exception e) {
               records.put(h.id, h);
               return;
            }

            this.despawn(h.id);
            p.getInventory().addItem(new ItemStack[]{token});
            p.saveData();
            this.success(p, "Hologramm abgebaut");
         }
      }
   }

   BuildHolograms35.Holo from(Entity entity) {
      String id = (String)entity.getPersistentDataContainer().get(ID, PersistentDataType.STRING);
      if (id == null) {
         return null;
      }

      try {
         return records.get(UUID.fromString(id));
      } catch (Exception e) {
         return null;
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void interact(PlayerInteractEntityEvent e) {
      if (e.getHand() == EquipmentSlot.HAND) {
         BuildHolograms35.Holo h = this.from(e.getRightClicked());
         if (h != null) {
            e.setCancelled(true);
            Player p = e.getPlayer();
            long now = System.currentTimeMillis();
            if (now - this.clicks.getOrDefault(p.getUniqueId(), 0L) >= 250L) {
               this.clicks.put(p.getUniqueId(), now);
               Bukkit.getScheduler().runTask(this.core, () -> {
                  if (p.isOnline()) {
                     this.edit(p, h);
                  }
               });
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void interactAt(PlayerInteractAtEntityEvent e) {
      this.interact(e);
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void damage(EntityDamageEvent e) {
      if (this.from(e.getEntity()) != null) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void load(ChunkLoadEvent e) {
      for (BuildHolograms35.Holo h : records.values()) {
         if (h.world.equals(e.getWorld().getUID()) && (int)Math.floor(h.x) >> 4 == e.getChunk().getX() && (int)Math.floor(h.z) >> 4 == e.getChunk().getZ()) {
            this.spawn(h);
         }
      }
   }

   @EventHandler
   public void unload(ChunkUnloadEvent e) {
      for (BuildHolograms35.Holo h : records.values()) {
         if (h.world.equals(e.getWorld().getUID()) && (int)Math.floor(h.x) >> 4 == e.getChunk().getX() && (int)Math.floor(h.z) >> 4 == e.getChunk().getZ()) {
            this.despawn(h.id);
         }
      }
   }

   @EventHandler
   public void unloadWorld(WorldUnloadEvent e) {
      for (BuildHolograms35.Holo h : records.values()) {
         if (h.world.equals(e.getWorld().getUID())) {
            this.despawn(h.id);
         }
      }
   }

   @EventHandler
   public void quit(PlayerQuitEvent e) {
      this.clicks.remove(e.getPlayer().getUniqueId());
   }

   void close() {
      for (UUID id : List.copyOf(this.spawned.keySet())) {
         this.despawn(id);
      }

      records.clear();
      this.clicks.clear();
      this.ready = false;
   }

   record Holo(UUID id, UUID owner, UUID world, double x, double y, double z, String text) {
      Location location() {
         World w = Bukkit.getWorld(this.world);
         return w == null ? null : new Location(w, this.x, this.y, this.z);
      }
   }

   static final class Menu implements InventoryHolder {
      final BuildHolograms35.Holo h;
      final boolean confirm;
      Inventory inv;

      Menu(BuildHolograms35.Holo h, boolean confirm) {
         this.h = h;
         this.confirm = confirm;
      }

      public Inventory getInventory() {
         return this.inv;
      }
   }

   record Pair(TextDisplay text, Interaction hit) {
   }
}
