package de.maxzwo.tpodsmp;

import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.minecraft.core.BlockPos;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.Particle.DustOptions;
import org.bukkit.block.Block;
import org.bukkit.block.ShulkerBox;
import org.bukkit.block.TileState;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.Event.Result;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.BoundingBox;

final class CreativeAxe39 implements Listener {
   static SmpCore core;
   static final Map<UUID, Location[]> selections = new HashMap<>();
   static final Set<UUID> busy = new HashSet<>();
   static final Set<Material> forbidden = Set.of(
      Material.BARRIER,
      Material.LIGHT,
      Material.BEDROCK,
      Material.DRAGON_EGG,
      Material.TNT,
      Material.RESPAWN_ANCHOR,
      Material.STRUCTURE_VOID,
      Material.MOVING_PISTON,
      Material.PISTON_HEAD,
      Material.NETHER_PORTAL,
      Material.END_PORTAL,
      Material.END_PORTAL_FRAME,
      Material.END_GATEWAY,
      Material.WATER,
      Material.LAVA,
      Material.FIRE,
      Material.SOUL_FIRE
   );
   static final Map<UUID, BuildTools121.Selection> visuals = new HashMap<>();

   static void install(SmpCore p) {
      core = p;
      Bukkit.getPluginManager().registerEvents(new CreativeAxe39(), p);
      PluginCommand c = p.getCommand("chatcolors");
      if (c != null) {
         c.setExecutor((sender, cmd, label, args) -> {
            if (sender instanceof Player player) {
               colors(player);
            }

            return true;
         });
         c.setTabCompleter((sender, cmd, label, args) -> List.of());
      }
   }

   static void colors(Player p) {
      ChatColors40.open(p);
   }

   static void clearVisual(UUID id) {
      BuildTools121.Selection old = visuals.remove(id);
      if (old != null) {
         old.labels.forEach(Entity::remove);
      }
   }

   static void clear(UUID id) {
      clearVisual(id);
      selections.remove(id);
   }

   static void draw(Player p) {
      UUID id = p.getUniqueId();
      if (!allowed(p)) {
         clear(id);
      } else {
         BuildTools121.Selection sel = visuals.get(id);
         if (sel != null) {
            if (sel.until < System.currentTimeMillis()) {
               clear(id);
            } else if (!busy.contains(id)) {
               if (!BuildTools121.held(p).equals("creative_axe")) {
                  sel.labels.forEach(Entity::remove);
                  sel.labels.clear();
               } else {
                  if (sel.a != null && sel.b != null) {
                     BuildTools121.drawSelection(p, sel);
                  } else {
                     Location at = sel.a != null ? sel.a : sel.b;
                     if (at != null) {
                        p.spawnParticle(Particle.DUST, at.clone().add(0.5, 0.5, 0.5), 1, new DustOptions(Color.RED, 1.3F));
                     }
                  }
               }
            }
         }
      }
   }

   static boolean allowed(Player p) {
      return BuildTools121.allowed(p);
   }

   static boolean valid(Material m) {
      String n = m.name();
      return m.isBlock()
         && m.isItem()
         && m.isSolid()
         && !m.hasGravity()
         && !forbidden.contains(m)
         && !SmpWorldTools35.UNSAFE.contains(m)
         && !n.contains("COMMAND")
         && !n.contains("SHULKER")
         && !n.contains("CHEST")
         && !n.contains("SPAWNER")
         && !n.contains("BANNER")
         && !n.contains("SKULL")
         && !n.contains("HEAD")
         && !n.contains("CORAL")
         && !n.contains("SCULK")
         && !n.contains("FURNACE")
         && !n.contains("PISTON")
         && !n.contains("INFESTED")
         && !n.contains("COPPER_GOLEM")
         && !n.contains("VAULT")
         && !n.contains("SHELF")
         && !n.contains("CRAFTING")
         && !n.contains("DISPENSER")
         && !n.contains("DROPPER")
         && !n.contains("BARREL")
         && !n.contains("JUKEBOX")
         && !n.contains("BEACON")
         && !n.contains("BEE")
         && !n.contains("CONDUIT")
         && !n.contains("SIGN")
         && !n.contains("BED")
         && !n.contains("CAMPFIRE")
         && !n.contains("BELL")
         && !n.contains("LECTERN")
         && !n.contains("DECORATED_POT")
         && !n.contains("HOPPER")
         && !n.contains("CAULDRON")
         && !n.contains("BREWING")
         && !n.contains("ENCHANTING")
         && !n.contains("COMPARATOR")
         && !n.contains("DAYLIGHT")
         && !n.contains("CAKE")
         && !n.contains("TRIAL")
         && !n.contains("CANDLE")
         && !n.contains("DOOR")
         && !n.contains("FENCE_GATE")
         && !n.contains("END_ROD");
   }

   static boolean ordinary(ItemStack i) {
      return i != null && i.getAmount() > 0 && BuildTools121.kind(i).isEmpty();
   }

   static Map<Material, Integer> stock(Player p) {
      Map<Material, Integer> out = new LinkedHashMap<>();

      for (ItemStack item : p.getInventory().getStorageContents()) {
         if (ordinary(item)) {
            if (valid(item.getType())) {
               out.merge(item.getType(), item.getAmount(), Integer::sum);
            }

            if (item.getAmount() == 1 && item.getItemMeta() instanceof BlockStateMeta meta && meta.getBlockState() instanceof ShulkerBox box) {
               for (ItemStack inner : box.getInventory().getStorageContents()) {
                  if (ordinary(inner) && valid(inner.getType())) {
                     out.merge(inner.getType(), inner.getAmount(), Integer::sum);
                  }
               }
            }
         }
      }

      return out;
   }

   static void use(PlayerInteractEvent e) {
      e.setCancelled(true);
      e.setUseInteractedBlock(Result.DENY);
      e.setUseItemInHand(Result.DENY);
      Player p = e.getPlayer();
      if (allowed(p) && (e.getAction().isLeftClick() || e.getAction().isRightClick())) {
         if (!busy.contains(p.getUniqueId())) {
            if (p.isSneaking()) {
               if (e.getAction().isLeftClick()) {
                  tutorial(p);
               } else {
                  materials(p, 0);
               }
            } else {
               Block block = e.getClickedBlock();
               if (block == null) {
                  block = p.getTargetBlockExact(80, FluidCollisionMode.NEVER);
               }

               if (block != null) {
                  Location[] sel = selections.computeIfAbsent(p.getUniqueId(), id -> new Location[2]);
                  int index = e.getAction().isLeftClick() ? 0 : 1;
                  sel[index] = block.getLocation();
                  clearVisual(p.getUniqueId());
                  BuildTools121.Selection v = new BuildTools121.Selection();
                  v.a = sel[0];
                  v.b = sel[1];
                  v.until = System.currentTimeMillis() + 180000L;
                  visuals.put(p.getUniqueId(), v);
                  draw(p);
               }
            }
         }
      }
   }

   static void tutorial(Player p) {
      UUID id = UUID.randomUUID();
      BuildTools121.sessions.put(p.getUniqueId(), id);
      BuildTools121.show(
         p,
         BuildTools121.gradient("Kreative Axt", 12271856, 3638475, 5692296),
         List.of(
            DialogBody.plainMessage(
               Style.text(
                  "&fDiese Axt kann dir unglaublich viel Zeit und Arbeit ersparen, jedoch muss &cvorsichtig &fdamit umgegangen werden! Hier ein kleines Tutorial:"
               ),
               340
            ),
            DialogBody.plainMessage(
               Style.text(
                  "&61) &fMarkiere mit Linksklick eine Stelle und mit Rechtsklick eine andere Stelle.\n&bⓘ &fMit der Auswahl &eLuft &fkannst du Blöcke entfernen.\n\n&62) &fNutze &e'Sneak-Rechtsklick' &f, wenn du mit der Markierung zufrieden bist.\n\n&63) &fWähle einen Block aus. Ein Block des Materials im Inventar oder in einer Shulkerkiste reicht aus.\n\n&64) &fBestätige die Auswahl und die Region wird gefüllt oder geleert! Maximal 10.000 Blöcke."
               ),
               340
            ),
            DialogBody.plainMessage(
               Style.text("&c&lACHTUNG: &fDu kannst diese Aktion &cnicht &frückgängig machen. Gehe also &cvorsichtig &fmit dieser Axt um!"), 340
            )
         ),
         List.of(),
         List.of(BuildTools121.button("&aVerstanden", BuildTools121.cb(p, id, v -> BuildTools121.sessions.remove(p.getUniqueId()))))
      );
   }

   static CreativeAxe39.Area area(Player p) {
      Location[] s = selections.get(p.getUniqueId());
      if (s != null && s[0] != null && s[1] != null && p.getWorld().equals(s[0].getWorld()) && p.getWorld().equals(s[1].getWorld())) {
         Location a = s[0];
         Location b = s[1];
         return new CreativeAxe39.Area(
            p.getWorld(),
            Math.min(a.getBlockX(), b.getBlockX()),
            Math.min(a.getBlockY(), b.getBlockY()),
            Math.min(a.getBlockZ(), b.getBlockZ()),
            Math.abs(a.getBlockX() - b.getBlockX()) + 1,
            Math.abs(a.getBlockY() - b.getBlockY()) + 1,
            Math.abs(a.getBlockZ() - b.getBlockZ()) + 1
         );
      } else {
         return null;
      }
   }

   static CreativeAxe39.Area checked(Player p) {
      CreativeAxe39.Area a = area(p);
      if (a == null || a.volume() < 3L) {
         SmpCore.msg(p, "&cWähle mindestens 3 Blöcke aus");
         return null;
      } else if (a.volume() > 10000L) {
         SmpCore.msg(p, "&cDu kannst maximal 10.000 Blöcke auswählen.");
         return null;
      } else {
         return a;
      }
   }

   static ItemStack item(Material m, String name, String... lines) {
      ItemStack i = new ItemStack(m);
      ItemMeta meta = i.getItemMeta();
      if (name != null) {
         meta.displayName(Style.text(name).decoration(TextDecoration.ITALIC, false));
      }

      meta.lore(Arrays.stream(lines).map(Style::text).map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
      i.setItemMeta(meta);
      return i;
   }

   static ItemStack model(Material mat, String name, String path, String... lore) {
      ItemStack i = item(mat, name, lore);
      ItemMeta m = i.getItemMeta();
      m.setItemModel(NamespacedKey.minecraft(path));
      i.setItemMeta(m);
      return i;
   }

   static ItemStack filler() {
      return confirmFiller();
   }

   static Component holoTitle(SmpCore core, Player p, String title) {
      TextComponent label = (TextComponent)Component.text("       ").append(Style.text("&8" + title));
      if (!core.javaPack(p)) {
         return label;
      }

      NamespacedKey font = NamespacedKey.fromString("tpod:menus");
      return ((TextComponent)Component.empty().append(Component.text("\ue1f8\uf020\ue157", NamedTextColor.WHITE).font(font))).append(label);
   }

   static ItemStack confirmFiller() {
      return model(Material.PAPER, " ", "tpod/gui/confirm_slot");
   }

   static ItemStack airIcon() {
      return item(Material.BARRIER, "&cLuft", "&8▸ &fEntfernt die Blöcke im", "  &fausgewählten Bereich.");
   }

   static void materials(Player p, int page) {
      CreativeAxe39.Area a = checked(p);
      if (a != null) {
         Map<Material, Integer> amounts = stock(p);
         List<Material> mats = new ArrayList<>(amounts.keySet());
         page = Math.max(0, Math.min(page, Math.max(0, mats.size() - 1) / 51));
         CreativeAxe39.Menu m = new CreativeAxe39.Menu(a, mats, page, null);
         int size = Math.min(54, 9 * ((Math.min(51, mats.size() - page * 51) + (page > 0 ? 1 : 0)) / 9 + 1));
         m.inv = Bukkit.createInventory(m, size, Style.text("&8Set Axt Material Auswahl"));

         for (int i = 0; i < size; i++) {
            m.inv.setItem(i, filler());
         }

         for (int i = 0; i < 51 && page * 51 + i < mats.size(); i++) {
            Material mat = mats.get(page * 51 + i);
            m.inv
               .setItem(
                  i,
                  mat == Material.AIR
                     ? airIcon()
                     : item(
                        mat,
                        null,
                        "&8▸ &7Wähle dieses Material aus, um",
                        "  &7deine Auswahl damit zu ersetzen!",
                        "",
                        "&8▸ &7Ein Block im Inventar oder in einer",
                        "  &7Shulkerkiste reicht aus.",
                        "  &7Er wird nicht verbraucht!",
                        "",
                        "&8• &7Benötigt: &e1 &7Block"
                     )
               );
         }

         m.inv.setItem(size - 1, airIcon());
         if (page > 0) {
            m.inv.setItem(size - 2, model(Material.PAPER, "&eZurück", "tpod/gui/crate_arrow_left"));
         }

         if ((page + 1) * 51 < mats.size()) {
            m.inv.setItem(size - 3, model(Material.PAPER, "&eWeiter", "tpod/gui/crate_arrow_right"));
         }

         p.openInventory(m.inv);
      }
   }

   static ItemStack choice(boolean yes, Material mat) {
      return model(
         Material.PAPER,
         yes ? (mat == Material.AIR ? "&aRegion leeren" : "&aRegion ersetzen") : "&cAbbrechen",
         yes ? "tpod/gui/confirm_flat" : "tpod/gui/decline_flat",
         yes ? "&8▸ &7Ersetzt die ausgewählte Region" : "&8▸ &7Bricht die Auswahl ab.",
         yes ? (mat == Material.AIR ? "  &7mit &cLuft&7!" : "  &7mit &a" + GermanItems563.name(new ItemStack(mat)) + "&7!") : ""
      );
   }

   static void confirm(Player p, CreativeAxe39.Area a, Material mat) {
      CreativeAxe39.Menu m = new CreativeAxe39.Menu(a, List.of(), 0, mat);
      m.inv = Bukkit.createInventory(m, InventoryType.HOPPER, MenuSurface107.confirmTitle(core, p, "Set Auswahl bestätigen"));

      for (int i = 0; i < 5; i++) {
         m.inv.setItem(i, confirmFiller());
      }

      m.inv.setItem(0, choice(false, mat));
      m.inv.setItem(2, mat == Material.AIR ? airIcon() : item(mat, null, "&7Blöcke: &e" + a.volume()));
      m.inv.setItem(4, choice(true, mat));
      p.openInventory(m.inv);
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void click(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof ChatColors40.Holder) {
         e.setCancelled(true);
      } else if (e.getView().getTopInventory().getHolder() instanceof CreativeAxe39.Menu m) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player p) {
            int slot = e.getRawSlot();
            if (slot >= 0 && slot < m.inv.getSize()) {
               Bukkit.getScheduler().runTask(core, () -> {
                  if (p.isOnline() && allowed(p) && p.getOpenInventory().getTopInventory().getHolder() == m) {
                     if (m.chosen != null) {
                        if (slot == 0) {
                           p.closeInventory();
                        }

                        if (slot == 4) {
                           p.closeInventory();
                           start(p, m.a, m.chosen);
                        }
                     } else if (slot == m.inv.getSize() - 1) {
                        confirm(p, m.a, Material.AIR);
                     } else if (slot == m.inv.getSize() - 2 && m.page > 0) {
                        materials(p, m.page - 1);
                     } else if (slot == m.inv.getSize() - 3 && (m.page + 1) * 51 < m.mats.size()) {
                        materials(p, m.page + 1);
                     } else if (slot >= 0 && slot < 51 && m.page * 51 + slot < m.mats.size()) {
                        confirm(p, m.a, m.mats.get(m.page * 51 + slot));
                     }
                  }
               });
            }
         }
      }
   }

   @EventHandler
   public void drag(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof CreativeAxe39.Menu || e.getView().getTopInventory().getHolder() instanceof ChatColors40.Holder) {
         e.setCancelled(true);
      }
   }

   static String safe(Player p, CreativeAxe39.Area a, Block b, Material mat) {
      if (!a.w.isChunkLoaded(b.getX() >> 4, b.getZ() >> 4)) {
         return "&cDer gesamte Bereich muss geladen sein.";
      } else if (!(b.getState() instanceof TileState) && !SmpWorldTools35.UNSAFE.contains(b.getType()) && !forbidden.contains(b.getType())) {
         BlockPos pos = new BlockPos(b.getX(), b.getY(), b.getZ());
         return core.worldTools35.guardFill(p, pos, pos, mat, false);
      } else {
         return "&cDer Bereich enthält geschützte Blöcke.";
      }
   }

   static void start(final Player p, final CreativeAxe39.Area a, final Material mat) {
      final UUID id = p.getUniqueId();
      if (allowed(p) && a.equals(area(p)) && (mat == Material.AIR || valid(mat) && stock(p).getOrDefault(mat, 0) >= 1) && busy.add(id)) {
         if (a.y >= a.w.getMinHeight() && a.y + a.dy <= 501 && a.y + a.dy <= a.w.getMaxHeight() && a.volume() >= 3L && a.volume() <= 10000L) {
            clearVisual(id);
            (new BukkitRunnable() {
               int index = 0;
               int placed = 0;
               boolean apply = false;

               void stop(String msg) {
                  CreativeAxe39.busy.remove(id);
                  CreativeAxe39.clear(id);
                  this.cancel();
                  SmpCore.msg(p, msg + (this.placed > 0 && this.placed < a.volume() ? " &7(" + this.placed + " bereits ersetzt)" : ""));
               }

               public void run() {
                  try {
                     if (!p.isOnline() || !CreativeAxe39.allowed(p) || !p.getWorld().equals(a.w)) {
                        this.stop("&cAuswahl abgebrochen.");
                        return;
                     }

                     long until = System.nanoTime() + 2000000L;

                     for (int count = 0; this.index < a.volume() && count++ < 128 && System.nanoTime() < until; this.index++) {
                        int x = a.x + this.index % a.dx;
                        int z = a.z + this.index / a.dx / a.dy;
                        if (!a.w.isChunkLoaded(x >> 4, z >> 4)) {
                           this.stop("&cDer gesamte Bereich muss geladen sein.");
                           return;
                        }

                        Block b = a.at(this.index);
                        String err = CreativeAxe39.safe(p, a, b, mat);
                        if (err != null) {
                           this.stop(err);
                           return;
                        }

                        if (!a.w.getNearbyEntities(BoundingBox.of(b)).isEmpty()) {
                           this.stop("&cIm Bereich befindet sich ein Spieler oder eine Entity.");
                           return;
                        }

                        if (this.apply) {
                           b.setType(mat, false);
                           this.placed++;
                        }
                     }

                     if (this.index >= a.volume()) {
                        if (!this.apply) {
                           this.apply = true;
                           this.index = 0;
                        } else {
                           this.stop(mat == Material.AIR ? "&aDeine Auswahl wurde erfolgreich geleert!" : "&aDeine Auswahl wurde erfolgreich ersetzt!");
                        }
                     }
                  } catch (Exception ex) {
                     this.stop("&cDie Auswahl konnte nicht vollständig ersetzt werden.");
                  }
               }
            }).runTaskTimer(core, 1L, 1L);
         } else {
            busy.remove(id);
         }
      }
   }

   @EventHandler
   public void quit(PlayerQuitEvent e) {
      clear(e.getPlayer().getUniqueId());
   }

   @EventHandler
   public void world(PlayerChangedWorldEvent e) {
      clear(e.getPlayer().getUniqueId());
   }

   record Area(World w, int x, int y, int z, int dx, int dy, int dz) {
      long volume() {
         return (long)this.dx * this.dy * this.dz;
      }

      Block at(int i) {
         return this.w.getBlockAt(this.x + i % this.dx, this.y + i / this.dx % this.dy, this.z + i / this.dx / this.dy);
      }

      BoundingBox box() {
         return new BoundingBox(this.x, this.y, this.z, this.x + this.dx, this.y + this.dy, this.z + this.dz);
      }
   }

   static class Menu implements InventoryHolder {
      Inventory inv;
      final CreativeAxe39.Area a;
      final List<Material> mats;
      final int page;
      final Material chosen;

      Menu(CreativeAxe39.Area a, List<Material> mats, int page, Material chosen) {
         this.a = a;
         this.mats = mats;
         this.page = page;
         this.chosen = chosen;
      }

      public Inventory getInventory() {
         return this.inv;
      }
   }
}
