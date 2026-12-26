package de.maxzwo.tpodsmp;

import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitRunnable;

final class OwnerInventory43 implements Listener {
   private final SmpCore core;

   OwnerInventory43(SmpCore core) {
      this.core = core;
   }

   static boolean open(final SmpCore core, final Player owner, String name) {
      if (core.ranks.rank(owner) != 9) {
         return SmpCore.no(owner);
      } else {
         final Player target = Bukkit.getPlayerExact(name);
         if (target == null || !owner.canSee(target)) {
            SmpCore.msg(owner, "&cDieser Spieler ist nicht online.");
            return true;
         } else if (target.equals(owner)) {
            SmpCore.msg(owner, "&cÖffne dein eigenes Inventar mit der Inventartaste.");
            return true;
         } else {
            final OwnerInventory43.View view = new OwnerInventory43.View(target);
            owner.openInventory(view.inv);
            (new BukkitRunnable() {
               public void run() {
                  if (!owner.isOnline() || owner.getOpenInventory().getTopInventory().getHolder() != view) {
                     this.cancel();
                  } else if (target.isOnline() && core.ranks.rank(owner) == 9) {
                     view.refresh();
                  } else {
                     owner.closeInventory();
                     this.cancel();
                  }
               }
            }).runTaskTimer(core, 1L, 3L);
            return true;
         }
      }
   }

   static boolean empty(ItemStack i) {
      return i == null || i.getType().isAir() || i.getAmount() < 1;
   }

   static ItemStack copy(ItemStack i) {
      return empty(i) ? null : i.clone();
   }

   static ItemStack amount(ItemStack i, int n) {
      if (n < 1) {
         return null;
      }

      ItemStack result = i.clone();
      result.setAmount(n);
      return result;
   }

   static ItemStack transfer(ItemStack stack, Player dest) {
      return (ItemStack)dest.getInventory().addItem(new ItemStack[]{stack.clone()}).get(0);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void click(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof OwnerInventory43.View v && e.getWhoClicked() instanceof Player p) {
         if (!v.target.isOnline() || this.core.ranks.rank(p) != 9) {
            e.setCancelled(true);
         } else if (e.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            e.setCancelled(true);
         } else if (e.getClickedInventory() != null) {
            if (e.getRawSlot() >= 45) {
               if (e.getAction() != InventoryAction.MOVE_TO_OTHER_INVENTORY) {
                  return;
               }

               e.setCancelled(true);
               if (!empty(e.getCurrentItem())) {
                  e.setCurrentItem(transfer(e.getCurrentItem(), v.target));
               }
            } else {
               e.setCancelled(true);
               int i = e.getRawSlot();
               if (i < 0 || i >= 41) {
                  return;
               }

               PlayerInventory inv = v.target.getInventory();
               ItemStack live = copy(inv.getItem(i));
               ItemStack hand = copy(p.getItemOnCursor());
               if (!Objects.equals(live, copy(e.getCurrentItem()))) {
                  v.refresh();
                  return;
               }

               if (e.isShiftClick()) {
                  if (live != null) {
                     inv.setItem(i, transfer(live, p));
                  }
               } else if (e.getClick() == ClickType.LEFT || e.getClick() == ClickType.RIGHT) {
                  boolean right = e.getClick() == ClickType.RIGHT;
                  if (hand == null) {
                     if (live == null) {
                        return;
                     }

                     int count = right ? (live.getAmount() + 1) / 2 : live.getAmount();
                     inv.setItem(i, amount(live, live.getAmount() - count));
                     p.setItemOnCursor(amount(live, count));
                  } else if (live != null && !live.isSimilar(hand)) {
                     inv.setItem(i, hand);
                     p.setItemOnCursor(live);
                  } else {
                     int have = live == null ? 0 : live.getAmount();
                     int count = Math.min(right ? 1 : hand.getAmount(), hand.getMaxStackSize() - have);
                     if (count <= 0) {
                        return;
                     }

                     inv.setItem(i, amount(hand, have + count));
                     p.setItemOnCursor(amount(hand, hand.getAmount() - count));
                  }
               }
            }

            v.refresh();
            v.target.updateInventory();
         }
      }
   }

   @EventHandler
   public void drag(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof OwnerInventory43.View && e.getRawSlots().stream().anyMatch(i -> i < 45)) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void change(PlayerChangedWorldEvent e) {
      this.closeViews(e.getPlayer());
   }

   @EventHandler
   public void quit(PlayerQuitEvent e) {
      this.closeViews(e.getPlayer());
   }

   void closeViews(Player who) {
      for (Player p : Bukkit.getOnlinePlayers()) {
         if (p.getOpenInventory().getTopInventory().getHolder() instanceof OwnerInventory43.View v && (who == p || v.target == who)) {
            p.closeInventory();
         }
      }
   }

   private static final class View implements InventoryHolder {
      final Player target;
      final Inventory inv;

      View(Player target) {
         this.target = target;
         this.inv = Bukkit.createInventory(this, 45, Style.text("&8Inventar von " + target.getName()));

         for (int i = 41; i < 45; i++) {
            this.inv.setItem(i, CreativeAxe39.filler());
         }

         this.refresh();
      }

      public Inventory getInventory() {
         return this.inv;
      }

      void refresh() {
         for (int i = 0; i < 41; i++) {
            ItemStack live = this.target.getInventory().getItem(i);
            if (!Objects.equals(live, this.inv.getItem(i))) {
               this.inv.setItem(i, OwnerInventory43.copy(live));
            }
         }
      }
   }
}
