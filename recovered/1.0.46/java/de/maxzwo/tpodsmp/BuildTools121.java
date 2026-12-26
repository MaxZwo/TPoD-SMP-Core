package de.maxzwo.tpodsmp;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogBase.DialogAfterAction;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry.Builder;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.body.ItemDialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.event.ClickCallback.Options;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.Particle.DustOptions;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.Event.Result;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

final class BuildTools121 implements Listener {
   static SmpCore core;
   static BuildTools121 listener;
   static BukkitTask ticker;
   static final Map<UUID, PermissionAttachment> debug = new HashMap<>();
   static final Map<UUID, Long> cooldown = new HashMap<>();
   static final Map<UUID, Long> clickGate = new HashMap<>();
   static final Map<UUID, UUID> sessions = new HashMap<>();
   static final Map<UUID, BuildTools121.Selection> measures = new HashMap<>();
   static final Map<Location, UUID> sponges = new HashMap<>();
   static final Set<BlockDisplay> virtualPlatforms = new HashSet<>();
   static final NamespacedKey BABY = new NamespacedKey("tpodsmp", "permanent_baby");
   static boolean validating;
   static final Map<String, Component> toolNames = new HashMap<>();
   static final List<BlockFace> FACES = List.of(BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST);

   static Component t(String s) {
      return Style.text(s);
   }

   static boolean allowed(Player p) {
      return BuildToolNpc120.allowed(p);
   }

   static String kind(ItemStack item) {
      return BuildToolNpc120.kind(item);
   }

   static String held(Player p) {
      return kind(p.getInventory().getItemInMainHand());
   }

   static Component gradient(String word, int... colors) {
      Component c = Component.empty();

      for (int i = 0; i < word.length(); i++) {
         double x = (double)i / Math.max(1, word.length() - 1) * (colors.length - 1);
         int seg = Math.min(colors.length - 2, (int)x);
         double a = x - seg;
         int c1 = colors[seg];
         int c2 = colors[seg + 1];
         int r = (int)Math.round((c1 >> 16 & 0xFF) * (1.0 - a) + (c2 >> 16 & 0xFF) * a);
         int g = (int)Math.round((c1 >> 8 & 0xFF) * (1.0 - a) + (c2 >> 8 & 0xFF) * a);
         int b = (int)Math.round((c1 & 0xFF) * (1.0 - a) + (c2 & 0xFF) * a);
         c = c.append(Component.text(word.charAt(i), TextColor.color(r, g, b)));
      }

      return c.decoration(TextDecoration.ITALIC, false).decorate(TextDecoration.BOLD);
   }

   static ItemStack original(BuildToolNpc120.Tool tool) {
      ItemStack i = new ItemStack(tool.material());
      ItemMeta m = i.getItemMeta();
      Component name = null;
      String[] lore = new String[0];
      switch (tool.id()) {
         case "creative_axe":
            name = gradient("Kreative Axt", 12271856, 3638475, 5692296);
            lore = new String[]{
               "&8▸ &fDiese Axt erleichtert viele &aBauprojekte!",
               "  &fMan kann &ezwei Stellen &fmarkieren und",
               "  &fzwischen diesen Orten &eautomatisch",
               "  &9Blöcke &faufbauen lassen.",
               "",
               "&8▸ &fEin Block muss im &eInventar &foder",
               "  &feiner &eShulkerkiste &fvorhanden sein.",
               "",
               "&8▸ &bWeitere Infos: &e'Sneak-Linksklick'"
            };
            m.setItemModel(NamespacedKey.minecraft("tpod/special/creative_axe"));
            m.setMaxStackSize(1);
            m.setEnchantmentGlintOverride(true);
            break;
         case "measure":
            name = gradient("Maßband", 16711680, 16777215, 16777215);
            lore = new String[]{
               "",
               "&8▸ &fMit dem Maßband lassen sich",
               "  &fzwei &aPositionen &füber einen",
               "  &fLinks- und Rechtsklick markieren.",
               "",
               "&8▸ &fDanach zeigt das Item die &eMaße",
               "  &fan und markiert den &eMittelpunkt&f.",
               "",
               "&8• &bZurücksetzen: &e'Sneak-Rechtsklick'"
            };
            m.setItemModel(NamespacedKey.minecraft("compass"));
            m.setEnchantmentGlintOverride(true);
            break;
         case "aether_platform":
            name = gradient("Aetherplattform", 9164773, 11958076, 11813888);
            lore = new String[]{
               "&8▸ &fBei Nutzung lässt sich eine",
               "  &bZahl &fangeben. Danach wird",
               "  &fman um diese &bAnzahl &fBlöcke in",
               "  &fdie Luft auf einen einzelnen",
               "  &bGlasblock &fteleportiert!",
               "",
               "&8▸ &f15 Sekunden &fAbklingzeit.",
               "  &fNur in der &aBau-Welt&f."
            };
            break;
         case "lava_sponge":
         case "water_sponge":
            boolean lava = tool.id().equals("lava_sponge");
            name = gradient("XXL", 13701410, 10878976)
               .append(Component.space())
               .append((Component)(lava ? gradient("Lava", 16734976, 16747008).append(Component.space()) : Component.empty()))
               .append(gradient("Schwamm", lava ? 15262544 : 16251441, lava ? 9075762 : 8027429));
            lore = new String[]{
               "&8▸ &fKann platziert werden und",
               "  &fentfernt in einem &9großen",
               "  &9Umkreis &fsämtliche" + (lava ? " &6Lava&f." : "s &1Wasser&f."),
               "",
               "&8▸ &fKurz danach &edespawnt &fer."
            };
            m.setEnchantmentGlintOverride(true);
            break;
         case "baby_milk":
            name = gradient("Baby-Milch", 15655606, 12100459).decoration(TextDecoration.BOLD, false);
            m.setEnchantmentGlintOverride(true);
            lore = new String[]{"&8▸ &fBei Verwendung auf ein &aTier", "  &fwird dieses permanent in seine", "  &eBabyform &fverwandelt."};
            break;
         case "display_case":
            name = gradient("Vitrine", 11561784, 14077878);
            lore = new String[]{
               "&8▸ &fDiese Vitrine lässt sich",
               "  &aplatzieren&f. Danach kann ein",
               "  &fbeliebiges Item hineingelegt",
               "  &fwerden. Andere Spieler können",
               "  &fdas Item zusammen mit der",
               "  &fLore &einspezieren&f.",
               "",
               "&8▸ &bAngezeigtes Item ändern: &e'Sneak-Linksklick'"
            };
            m.setItemModel(NamespacedKey.minecraft("tpod/special/display_case"));
            break;
         case "own_hologram":
            name = t("&f&kG &r&e&lEigenes Hologramm &r&f&kG").decoration(TextDecoration.ITALIC, false);
            lore = new String[]{"&8▸ &fMit diesem Item kannst du ein", "  &eeigenes Hologramm &fauf einem", "  &2Block &fplatzieren."};
            m.setEnchantmentGlintOverride(true);
            break;
         case "invisible_frame":
            name = t("&dUnsichtbarer Itemrahmen").decoration(TextDecoration.ITALIC, false);
            break;
         default:
            name = t("&e" + tool.label()).decoration(TextDecoration.ITALIC, false);
      }

      if (name != null) {
         m.displayName(name);
         if (lore.length > 0) {
            m.lore(Arrays.stream(lore).map(BuildTools121::t).map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
         }
      }

      i.setItemMeta(m);
      return i;
   }

   static DialogAction cb(Player p, UUID token, Consumer<DialogResponseView> run) {
      return DialogAction.customClick((view, audience) -> {
         if (audience instanceof Player who && who.getUniqueId().equals(p.getUniqueId())) {
            Bukkit.getScheduler().runTask(core, () -> {
               if (p.isOnline() && allowed(p) && token.equals(sessions.get(p.getUniqueId()))) {
                  run.accept(view);
               }
            });
         }
      }, (Options)Options.builder().uses(1).lifetime(Duration.ofMinutes(5L)).build());
   }

   static ActionButton button(String label, DialogAction action) {
      return ActionButton.create(t(label), null, 150, action);
   }

   static void grantTool(Player p, UUID token, BuildToolNpc120.Tool tool, Audience audience) {
      if (audience instanceof Player who && who.getUniqueId().equals(p.getUniqueId())) {
         Bukkit.getScheduler().runTask(core, () -> {
            if (p.isOnline() && token.equals(sessions.get(p.getUniqueId())) && BuildToolNpc120.allowed(p)) {
               long now = System.currentTimeMillis();
               if (now - clickGate.getOrDefault(p.getUniqueId(), 0L) >= 120L) {
                  clickGate.put(p.getUniqueId(), now);
                  HashMap<Integer, ItemStack> leftovers = p.getInventory().addItem(new ItemStack[]{BuildToolNpc120.tool(tool, 1, false)});
                  if (!leftovers.isEmpty()) {
                     p.sendMessage(t("&cDein Inventar ist voll."));
                  } else {
                     p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.8F, 1.2F);
                  }

                  refreshDebug(p);
               }
            }
         });
      }
   }

   static Options repeatOptions() {
      return (Options)Options.builder().uses(-1).lifetime(Duration.ofMinutes(10L)).build();
   }

   static Component plainToolText(Component c) {
      return c.decoration(TextDecoration.BOLD, false)
         .children(c.children().stream().map(BuildTools121::plainToolText).toList())
         .replaceText(b -> b.match("[▸►»] *").replacement(""));
   }

   static ItemDialogBody toolBody(Player p, UUID token, BuildToolNpc120.Tool tool) {
      ItemStack icon = BuildToolNpc120.tool(tool, 1, true);
      ClickEvent<?> give = ClickEvent.callback(audience -> grantTool(p, token, tool, audience), repeatOptions());
      HoverEvent<Component> hint = HoverEvent.showText(t("&7Klicken, um ein Item zu erhalten."));
      ItemMeta meta = icon.getItemMeta();
      Component name = meta != null && meta.displayName() != null ? meta.displayName() : t("&e" + tool.label());
      Component description = Component.empty().append(name.clickEvent(give).hoverEvent(hint));
      List<Component> lore = meta == null ? null : meta.lore();
      if (lore != null) {
         boolean first = true;

         for (Component line : lore) {
            if (PlainTextComponentSerializer.plainText().serialize(line).isBlank()) {
               if (!first) {
                  break;
               }
            } else {
               if (first) {
                  description = description.append(Component.newline());
               }

               description = description.append(Component.newline()).append(plainToolText(line).clickEvent(give).hoverEvent(hint));
               first = false;
            }
         }
      }

      return DialogBody.item(icon, DialogBody.plainMessage(description, 265), true, true, 22, 22);
   }

   static Dialog menuDialog(Player p, UUID token) {
      List<DialogBody> body = BuildToolNpc120.TOOLS.stream().map(tool -> toolBody(p, token, tool)).toList();
      return Dialog.create(
         factory -> ((Builder)factory.empty())
            .base(DialogBase.create(t("&6&lBAUWERKZEUGE"), null, true, false, DialogAfterAction.NONE, body, List.of()))
            .type(DialogType.notice(ActionButton.create(t("&cSchließen"), null, 150, cb(p, token, v -> {
               sessions.remove(p.getUniqueId());
               p.closeDialog();
            }))))
      );
   }

   static void open(Player p, int ignored) {
      if (BuildToolNpc120.allowed(p)) {
         UUID token = UUID.randomUUID();
         sessions.put(p.getUniqueId(), token);
         p.showDialog(menuDialog(p, token));
      }
   }

   static void show(Player p, String title, List<DialogBody> body, List<DialogInput> inputs, List<ActionButton> buttons) {
      show(p, t(title), body, inputs, buttons);
   }

   static void show(Player p, Component title, List<DialogBody> body, List<DialogInput> inputs, List<ActionButton> buttons) {
      p.showDialog(
         Dialog.create(
            factory -> ((Builder)factory.empty())
               .base(DialogBase.create(title, null, true, false, DialogAfterAction.CLOSE, body, inputs))
               .type(DialogType.multiAction(buttons, ActionButton.create(t("&cSchließen"), null, 150, null), 2))
         )
      );
   }

   static void install(SmpCore p) {
      core = p;
      listener = new BuildTools121();
      Bukkit.getPluginManager().registerEvents(listener, p);
      BuildShowcase121.install(p);
      CreativeAxe39.install(p);
      ticker = Bukkit.getScheduler().runTaskTimer(p, () -> {
         for (Player player : Bukkit.getOnlinePlayers()) {
            refreshDebug(player);
            draw(player);
            CreativeAxe39.draw(player);
         }
      }, 5L, 5L);
   }

   static void refreshDebug(Player p) {
      if (allowed(p)) {
         for (int slot = 0; slot < p.getInventory().getSize(); slot++) {
            ItemStack stack = p.getInventory().getItem(slot);
            String k = kind(stack);
            if (k.equals("creative_axe")) {
               ItemStack updated = BuildToolNpc120.byKind(k);
               int count = stack.getAmount();
               if (!stack.isSimilar(updated)) {
                  if (count == 1) {
                     p.getInventory().setItem(slot, updated);
                  } else if (slot < 36) {
                     int free = 0;

                     for (ItemStack v : p.getInventory().getStorageContents()) {
                        if (v == null || v.getType().isAir()) {
                           free++;
                        }
                     }

                     if (free >= count - 1) {
                        p.getInventory().setItem(slot, updated);

                        for (int n = 1; n < count; n++) {
                           p.getInventory().addItem(new ItemStack[]{updated.clone()});
                        }
                     }
                  }
               }
            } else if (k.equals("baby_milk") || k.equals("invisible_frame")) {
               ItemMeta m = stack.getItemMeta();
               Component name = toolNames.computeIfAbsent(k, id -> BuildToolNpc120.byKind(id).getItemMeta().displayName());
               boolean baby = k.equals("baby_milk");
               boolean glint = baby && (!m.hasEnchantmentGlintOverride() || !m.getEnchantmentGlintOverride());
               if (!Objects.equals(m.displayName(), name) || glint) {
                  m.displayName(name);
                  if (baby) {
                     m.setEnchantmentGlintOverride(true);
                  }

                  stack.setItemMeta(m);
                  p.getInventory().setItem(slot, stack);
               }
            }
         }
      }

      boolean grant = allowed(p) && Arrays.stream(p.getInventory().getContents()).anyMatch(i -> kind(i).equals("debug_stick"));
      if (grant && !debug.containsKey(p.getUniqueId())) {
         PermissionAttachment a = p.addAttachment(core, "minecraft.debugstick", true);
         if (a != null) {
            debug.put(p.getUniqueId(), a);
         }
      }

      if (!grant) {
         removeDebug(p);
      }
   }

   static void removeDebug(Player p) {
      PermissionAttachment a = debug.remove(p.getUniqueId());
      if (a != null) {
         p.removeAttachment(a);
      }
   }

   static void close() {
      if (ticker != null) {
         ticker.cancel();
      }

      virtualPlatforms.forEach(Entity::remove);
      virtualPlatforms.clear();

      for (Player p : Bukkit.getOnlinePlayers()) {
         removeDebug(p);
         clear(p.getUniqueId());
         CreativeAxe39.clear(p.getUniqueId());
      }

      if (listener != null) {
         HandlerList.unregisterAll(listener);
      }

      for (Location l : sponges.keySet()) {
         if (l.getWorld() != null && l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4) && l.getBlock().getType() == Material.WET_SPONGE) {
            l.getBlock().setType(Material.AIR, false);
         }
      }

      sponges.clear();
      sessions.clear();
      cooldown.clear();
      clickGate.clear();
      BuildShowcase121.close();
      core = null;
   }

   @EventHandler
   public void quit(PlayerQuitEvent e) {
      Player p = e.getPlayer();
      removeDebug(p);
      clear(p.getUniqueId());
      sessions.remove(p.getUniqueId());
      clickGate.remove(p.getUniqueId());
      cooldown.remove(p.getUniqueId());
   }

   @EventHandler
   public void world(PlayerChangedWorldEvent e) {
      removeDebug(e.getPlayer());
      clear(e.getPlayer().getUniqueId());
      sessions.remove(e.getPlayer().getUniqueId());
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void gm(PlayerGameModeChangeEvent e) {
      if (e.getNewGameMode() != GameMode.CREATIVE) {
         removeDebug(e.getPlayer());
         clear(e.getPlayer().getUniqueId());
         sessions.remove(e.getPlayer().getUniqueId());
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void use(PlayerInteractEvent e) {
      if (e.getHand() == EquipmentSlot.HAND) {
         Player p = e.getPlayer();
         String k = held(p);
         if (!k.isEmpty() && allowed(p)) {
            if (k.equals("creative_axe")) {
               CreativeAxe39.use(e);
            } else if (!k.equals("measure") || !e.getAction().isLeftClick() && !e.getAction().isRightClick()) {
               if (e.getAction().isRightClick()) {
                  if (e.getClickedBlock() == null || e.useInteractedBlock() != Result.DENY) {
                     Block b = e.getClickedBlock();
                     switch (k) {
                        case "aether_platform":
                           e.setCancelled(true);
                           platformDialog(p);
                           break;
                        case "lava_sponge":
                        case "water_sponge":
                           if (b != null) {
                              e.setCancelled(true);
                              Block target = b.isLiquid() ? b : b.getRelative(e.getBlockFace());
                              sponge(p, target, b, k.equals("water_sponge"));
                           }
                           break;
                        case "display_case":
                           if (b != null) {
                              e.setCancelled(true);
                              BuildShowcase121.place(p, b.getRelative(e.getBlockFace()), b);
                           }
                           break;
                        case "own_hologram":
                           e.setCancelled(true);
                           e.setUseItemInHand(Result.DENY);
                           if (b != null && e.getBlockFace() == BlockFace.UP && core.holograms35 != null) {
                              core.holograms35.placeDialog(p, b);
                           }
                           break;
                        case "baby_milk":
                           e.setCancelled(true);
                     }
                  }
               }
            } else {
               e.setCancelled(true);
               e.setUseInteractedBlock(Result.DENY);
               e.setUseItemInHand(Result.DENY);
               if (p.isSneaking() && e.getAction().isRightClick()) {
                  clear(p.getUniqueId());
               } else {
                  Block b = e.getClickedBlock();
                  if (b == null) {
                     b = p.getTargetBlockExact(100, FluidCollisionMode.NEVER);
                  }

                  if (b != null) {
                     select(p, b.getLocation(), e.getAction().isLeftClick());
                  }
               }
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void damage(BlockDamageEvent e) {
      if (Set.of("measure", "creative_axe").contains(kind(e.getItemInHand()))) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void breakBlock(BlockBreakEvent e) {
      if (!validating && Set.of("measure", "creative_axe").contains(held(e.getPlayer()))) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
   public void place(BlockPlaceEvent e) {
      if (!validating
         && Set.of("creative_axe", "measure", "aether_platform", "lava_sponge", "water_sponge", "display_case", "own_hologram", "baby_milk")
            .contains(kind(e.getItemInHand()))) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void frame(HangingPlaceEvent e) {
      if (e.getPlayer() != null) {
         ItemStack item = e.getItemStack();
         if (item == null) {
            item = e.getPlayer().getInventory().getItem(e.getHand());
         }

         if (kind(item).equals("invisible_frame")) {
            if (!allowed(e.getPlayer())) {
               e.setCancelled(true);
            } else {
               if (e.getEntity() instanceof ItemFrame f) {
                  f.setVisible(false);
               }
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void baby(PlayerInteractEntityEvent e) {
      if (e.getHand() == EquipmentSlot.HAND && held(e.getPlayer()).equals("baby_milk")) {
         Player p = e.getPlayer();
         e.setCancelled(true);
         if (allowed(p)
            && e.getRightClicked() instanceof Ageable animal
            && !(animal instanceof Villager)
            && !(animal instanceof WanderingTrader)
            && !animal.getPersistentDataContainer().has(BABY, PersistentDataType.BYTE)) {
            animal.setBaby();
            animal.setAgeLock(true);
            animal.getPersistentDataContainer().set(BABY, PersistentDataType.BYTE, (byte)1);
            consume(p);
            p.playSound(p.getLocation(), Sound.ENTITY_GENERIC_DRINK, 1.0F, 1.0F);
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void drink(PlayerItemConsumeEvent e) {
      if (kind(e.getItem()).equals("baby_milk")) {
         e.setCancelled(true);
      }
   }

   static void consume(Player p) {
      ItemStack i = p.getInventory().getItemInMainHand();
      if (i.getAmount() <= 1) {
         p.getInventory().setItemInMainHand(null);
      } else {
         i.setAmount(i.getAmount() - 1);
      }
   }

   static boolean mayPlace(Player p, Block target, Material material, Block against) {
      if (allowed(p)
         && target.getWorld().equals(p.getWorld())
         && target.getY() >= p.getWorld().getMinHeight()
         && target.getY() <= 500
         && target.getY() < p.getWorld().getMaxHeight()
         && target.getWorld().isChunkLoaded(target.getX() >> 4, target.getZ() >> 4)) {
         BlockState before = target.getState();
         target.setType(material, false);
         boolean ok = false;
         validating = true;

         try {
            BlockPlaceEvent event = new BlockPlaceEvent(target, before, against, p.getInventory().getItemInMainHand(), p, true, EquipmentSlot.HAND);
            Bukkit.getPluginManager().callEvent(event);
            return !event.isCancelled() && event.canBuild();
         } finally {
            validating = false;
            if (!ok) {
               before.update(true, false);
            }
         }
      } else {
         return false;
      }
   }

   static boolean mayRemove(Player p, Block b) {
      if (allowed(p) && b.getWorld().equals(p.getWorld())) {
         validating = true;

         try {
            BlockBreakEvent e = new BlockBreakEvent(b, p);
            e.setDropItems(false);
            Bukkit.getPluginManager().callEvent(e);
            return !e.isCancelled();
         } finally {
            validating = false;
         }
      } else {
         return false;
      }
   }

   static void platformDialog(Player p) {
      long until = cooldown.getOrDefault(p.getUniqueId(), 0L);
      if (until > System.currentTimeMillis()) {
         p.sendMessage(t("&cNoch " + (until - System.currentTimeMillis() + 999L) / 1000L + " Sekunden Abklingzeit."));
      } else {
         int max = 500 - p.getLocation().getBlockY();
         if (max < 1) {
            p.sendMessage(t("&cDu hast die maximale Höhe von Y=500 erreicht!"));
         } else {
            UUID token = UUID.randomUUID();
            sessions.put(p.getUniqueId(), token);
            show(
               p,
               "&bAetherplattform",
               List.of(DialogBody.plainMessage(t("&7Wie viele Blöcke möchtest du nach oben? (1–" + max + ")"))),
               List.of(DialogInput.text("height", 180, t("&fHöhe"), true, Integer.toString(Math.min(10, max)), 4, null)),
               List.of(button("&aTeleportieren", cb(p, token, v -> {
                  try {
                     platform(p, Integer.parseInt(v.getText("height").trim()));
                  } catch (Exception ex) {
                     p.sendMessage(t("&cBitte gib eine gültige Höhe ein."));
                  }
               })))
            );
         }
      }
   }

   static void platform(Player p, int height) {
      if (allowed(p) && held(p).equals("aether_platform") && cooldown.getOrDefault(p.getUniqueId(), 0L) <= System.currentTimeMillis()) {
         Location l = p.getLocation();
         int y = l.getBlockY() + height - 1;
         if (height < 1 || height > 500 - l.getBlockY() || y < l.getWorld().getMinHeight()) {
            p.sendMessage(t("&cDiese Höhe ist nicht möglich!"));
         } else if (y <= 500 && y + 2 < l.getWorld().getMaxHeight()) {
            Block floor = l.getWorld().getBlockAt(l.getBlockX(), y, l.getBlockZ());
            if (floor.getType().isAir() && floor.getRelative(BlockFace.UP).getType().isAir() && floor.getRelative(BlockFace.UP, 2).getType().isAir()) {
               BlockState before = floor.getState();
               if (mayPlace(p, floor, Material.BLUE_STAINED_GLASS, l.getBlock().getRelative(BlockFace.DOWN))) {
                  Location at = floor.getLocation().add(0.5, 1.0, 0.5);
                  at.setYaw(l.getYaw());
                  at.setPitch(l.getPitch());
                  if (!p.teleport(at, TeleportCause.PLUGIN)) {
                     before.update(true, false);
                  } else {
                     cooldown.put(p.getUniqueId(), System.currentTimeMillis() + 15000L);
                     p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0F, 1.0F);
                  }
               }
            } else {
               p.sendMessage(t("&cDort ist nicht genügend Platz!"));
            }
         } else {
            Location at = new Location(l.getWorld(), l.getBlockX() + 0.5, y + 1, l.getBlockZ() + 0.5, l.getYaw(), l.getPitch());
            if (l.getWorld().getWorldBorder().isInside(at) && p.teleport(at, TeleportCause.PLUGIN)) {
               p.setFlying(true);

               try {
                  BlockDisplay glass = (BlockDisplay)l.getWorld().spawn(at.clone().add(-0.5, -1.0, -0.5), BlockDisplay.class, d -> {
                     d.setBlock(Material.BLUE_STAINED_GLASS.createBlockData());
                     d.setPersistent(false);
                  });
                  virtualPlatforms.add(glass);
                  Bukkit.getScheduler().runTaskLater(core, () -> {
                     glass.remove();
                     virtualPlatforms.remove(glass);
                  }, 300L);
               } catch (Exception var7) {
               }

               cooldown.put(p.getUniqueId(), System.currentTimeMillis() + 15000L);
               p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0F, 1.0F);
            }
         }
      }
   }

   static void sponge(Player p, Block origin, Block against, boolean water) {
      if ((origin.getType().isAir() || origin.isLiquid()) && mayPlace(p, origin, Material.WET_SPONGE, against)) {
         consume(p);
         Location at = origin.getLocation();
         UUID marker = UUID.randomUUID();
         sponges.put(at, marker);
         Material fluid = water ? Material.WATER : Material.LAVA;
         Set<Location> visited = new HashSet<>();
         ArrayDeque<Block> queue = new ArrayDeque<>();
         queue.add(origin);
         int removed = 0;

         while (!queue.isEmpty() && removed < 4096) {
            Block current = queue.removeFirst();

            for (BlockFace face : FACES) {
               Block next = current.getRelative(face);
               if (next.getY() >= next.getWorld().getMinHeight()
                  && next.getY() < next.getWorld().getMaxHeight()
                  && !(next.getLocation().distanceSquared(at) > 36.0)
                  && visited.add(next.getLocation())
                  && next.getWorld().isChunkLoaded(next.getX() >> 4, next.getZ() >> 4)
                  && next.getType() == fluid
                  && mayRemove(p, next)) {
                  next.setType(Material.AIR, true);
                  queue.add(next);
                  if (++removed >= 4096) {
                     break;
                  }
               }
            }
         }

         p.playSound(at, water ? Sound.ITEM_BUCKET_FILL : Sound.ITEM_BUCKET_FILL_LAVA, 1.0F, 1.0F);
         Bukkit.getScheduler().runTaskLater(core, () -> {
            if (marker.equals(sponges.remove(at)) && origin.getType() == Material.WET_SPONGE) {
               origin.setType(Material.AIR, true);
            }
         }, 12L);
      }
   }

   static void clear(UUID id) {
      BuildTools121.Selection s = measures.remove(id);
      if (s != null) {
         s.labels.forEach(Entity::remove);
      }
   }

   static void select(Player p, Location at, boolean first) {
      BuildTools121.Selection s = measures.computeIfAbsent(p.getUniqueId(), u -> new BuildTools121.Selection());
      s.labels.forEach(Entity::remove);
      s.labels.clear();
      if (first) {
         s.a = at;
      } else {
         s.b = at;
      }

      s.until = System.currentTimeMillis() + 120000L;
      draw(p);
   }

   static void draw(Player p) {
      BuildTools121.Selection s = measures.get(p.getUniqueId());
      if (s != null) {
         if (!allowed(p) || s.until < System.currentTimeMillis()) {
            clear(p.getUniqueId());
         } else if (s.a != null && s.b != null) {
            if (held(p).equals("creative_axe")) {
               s.labels.forEach(Entity::remove);
               s.labels.clear();
            } else if (s.a.getWorld().equals(p.getWorld()) && s.b.getWorld().equals(p.getWorld())) {
               drawSelection(p, s);
            } else {
               clear(p.getUniqueId());
            }
         }
      }
   }

   static void drawSelection(Player p, BuildTools121.Selection s) {
      if (s.a != null && s.b != null) {
         double x = Math.min(s.a.getBlockX(), s.b.getBlockX());
         double y = Math.min(s.a.getBlockY(), s.b.getBlockY());
         double z = Math.min(s.a.getBlockZ(), s.b.getBlockZ());
         double X = Math.max(s.a.getBlockX(), s.b.getBlockX()) + 1;
         double Y = Math.max(s.a.getBlockY(), s.b.getBlockY()) + 1;
         double Z = Math.max(s.a.getBlockZ(), s.b.getBlockZ()) + 1;
         DustOptions green = new DustOptions(Color.RED, 0.8F);
         DustOptions red = new DustOptions(Color.RED, 1.3F);
         World w = p.getWorld();

         for (double yy : new double[]{y, Y}) {
            for (double zz : new double[]{z, Z}) {
               line(p, w, x, yy, zz, X, yy, zz, green);
            }
         }

         for (double xx : new double[]{x, X}) {
            for (double zz : new double[]{z, Z}) {
               line(p, w, xx, y, zz, xx, Y, zz, green);
            }
         }

         for (double xx : new double[]{x, X}) {
            for (double yy : new double[]{y, Y}) {
               line(p, w, xx, yy, z, xx, yy, Z, green);
            }
         }

         p.spawnParticle(Particle.DUST, new Location(w, (x + X) / 2.0, (y + Y) / 2.0, (z + Z) / 2.0), 1, red);
         if (s.labels.isEmpty()) {
            label(p, s, new Location(w, (x + X) / 2.0, Y + 0.2, z), "Länge: " + (int)(X - x));
            label(p, s, new Location(w, x - 0.2, (y + Y) / 2.0, z), "Höhe: " + (int)(Y - y));
            label(p, s, new Location(w, x, Y + 0.2, (z + Z) / 2.0), "Breite: " + (int)(Z - z));
         }
      }
   }

   static void label(Player p, BuildTools121.Selection s, Location at, String text) {
      if (at.getWorld().isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
         TextDisplay d = (TextDisplay)at.getWorld().spawn(at, TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.text(Component.text(text, NamedTextColor.RED));
            e.setBillboard(Billboard.CENTER);
            e.setDefaultBackground(false);
            e.setBackgroundColor(Color.fromARGB(0));
            e.setShadowed(true);
         });
         p.showEntity(core, d);
         s.labels.add(d);
      }
   }

   static void line(Player p, World w, double x, double y, double z, double X, double Y, double Z, DustOptions dust) {
      int n = Math.max(1, Math.min(96, (int)Math.ceil(Math.sqrt((X - x) * (X - x) + (Y - y) * (Y - y) + (Z - z) * (Z - z)) * 2.0)));

      for (int i = 0; i <= n; i++) {
         double f = (double)i / n;
         p.spawnParticle(Particle.DUST, new Location(w, x + (X - x) * f, y + (Y - y) * f, z + (Z - z) * f), 1, dust);
      }
   }

   static final class Selection {
      Location a;
      Location b;
      long until;
      List<TextDisplay> labels = new ArrayList<>();
   }
}
