package de.maxzwo.tpodsmp;

import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class TPoDPluginV247 extends TPoDPlugin {
   private final Map<UUID, UUID> invSeeSessions = new HashMap<>();
   private TPoDPluginV247.InvSeeListener invSeeListener;

   @Override
   public void onEnable() {
      super.onEnable();
      this.invSeeListener = new TPoDPluginV247.InvSeeListener();
      this.getServer().getPluginManager().registerEvents(this.invSeeListener, this);
   }

   @Override
   public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
      return var2.getName().equalsIgnoreCase("invsee") ? this.handleInvSee(var1, var4) : super.onCommand(var1, var2, var3, var4);
   }

   private boolean handleInvSee(CommandSender var1, String[] var2) {
      if (!(var1 instanceof Player var4)) {
         var1.sendMessage("§cDieser Befehl kann nur von einem Spieler benutzt werden.");
         return true;
      } else {
         if (!((SmpCore)this).ranks.admin(var4)) {
            var4.sendMessage("§cDazu hast du keine Berechtigung.");
            return true;
         }

         if (var2.length != 1) {
            var4.sendMessage("§cNutze: §7/invsee <Spieler>");
            return true;
         }

         Player var5 = this.getServer().getPlayer(var2[0]);
         if (var5 == null) {
            var4.sendMessage("§cDieser Spieler ist nicht online.");
            return true;
         }

         Inventory var6 = this.getServer().createInventory(null, 45, "§8Inventar von §f" + var5.getName());
         PlayerInventory var7 = var5.getInventory();

         for (int var3 = 0; var3 < 36; var3++) {
            var6.setItem(var3, cloneOrNull(var7.getItem(var3)));
         }

         var6.setItem(36, cloneOrNull(var7.getBoots()));
         var6.setItem(37, cloneOrNull(var7.getLeggings()));
         var6.setItem(38, cloneOrNull(var7.getChestplate()));
         var6.setItem(39, cloneOrNull(var7.getHelmet()));
         var6.setItem(40, cloneOrNull(var7.getItemInOffHand()));

         for (int var8 = 41; var8 < 45; var8++) {
            var6.setItem(var8, null);
         }

         this.invSeeSessions.put(var4.getUniqueId(), var5.getUniqueId());
         var4.openInventory(var6);
         return true;
      }
   }

   private static ItemStack cloneOrNull(ItemStack var0) {
      return var0 == null ? null : var0.clone();
   }

   private void saveInvSee(Player var1, Inventory var2) {
      UUID var3 = this.invSeeSessions.remove(var1.getUniqueId());
      if (var3 != null) {
         Player var4 = this.getServer().getPlayer(var3);
         if (var4 == null) {
            var1.sendMessage("§cDer Spieler ist nicht mehr online. Änderungen konnten nicht gespeichert werden.");
         } else {
            PlayerInventory var5 = var4.getInventory();

            for (int var6 = 0; var6 < 36; var6++) {
               var5.setItem(var6, cloneOrNull(var2.getItem(var6)));
            }

            var5.setBoots(cloneOrNull(var2.getItem(36)));
            var5.setLeggings(cloneOrNull(var2.getItem(37)));
            var5.setChestplate(cloneOrNull(var2.getItem(38)));
            var5.setHelmet(cloneOrNull(var2.getItem(39)));
            var5.setItemInOffHand(cloneOrNull(var2.getItem(40)));
         }
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender var1, Command var2, String var3, String[] var4) {
      String var5 = var2.getName().toLowerCase(Locale.ROOT);
      if (var5.equals("enchant") && var4.length == 1) {
         return filter(this.enchantmentNames(), var4[0]);
      }

      if ((var5.equals("invsee") || var5.equals("playsit") || var5.equals("ec") || var5.equals("enderchest")) && var4.length == 1) {
         return filter(this.onlinePlayerNames(), var4[0]);
      }

      if (var5.equals("gm") && var4.length == 2) {
         return filter(this.onlinePlayerNames(), var4[1]);
      }

      List var6 = super.onTabComplete(var1, var2, var3, var4);
      return var6 == null ? Collections.emptyList() : var6;
   }

   private List<String> onlinePlayerNames() {
      ArrayList var1 = new ArrayList();

      for (Player var3 : this.getServer().getOnlinePlayers()) {
         var1.add(var3.getName());
      }

      var1.sort(String.CASE_INSENSITIVE_ORDER);
      return var1;
   }

   private List<String> enchantmentNames() {
      TreeSet var1 = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

      try {
         Class var2 = Class.forName("org.bukkit.Registry");
         Field var3 = var2.getField("ENCHANTMENT");
         Object var4 = var3.get(null);
         if (var4 instanceof Iterable) {
            for (Object var7 : (Iterable)var4) {
               Object var9;
               String var11;
               if (var7 != null
                  && !(var11 = String.valueOf((var9 = var7.getClass().getMethod("getKey").invoke(var7)).getClass().getMethod("getKey").invoke(var9))).isBlank()
                  )
                {
                  var1.add(var11);
               }
            }
         }
      } catch (Throwable var12) {
         Collections.addAll(
            var1,
            "aqua_affinity",
            "bane_of_arthropods",
            "binding_curse",
            "blast_protection",
            "breach",
            "channeling",
            "density",
            "depth_strider",
            "efficiency",
            "feather_falling",
            "fire_aspect",
            "fire_protection",
            "flame",
            "fortune",
            "frost_walker",
            "impaling",
            "infinity",
            "knockback",
            "looting",
            "loyalty",
            "luck_of_the_sea",
            "lure",
            "mending",
            "multishot",
            "piercing",
            "power",
            "projectile_protection",
            "protection",
            "punch",
            "quick_charge",
            "respiration",
            "riptide",
            "sharpness",
            "silk_touch",
            "smite",
            "soul_speed",
            "sweeping_edge",
            "swift_sneak",
            "thorns",
            "unbreaking",
            "vanishing_curse",
            "wind_burst"
         );
      }

      return new ArrayList<>(var1);
   }

   private static List<String> filter(Collection<String> var0, String var1) {
      String var2 = var1 == null ? "" : var1.toLowerCase(Locale.ROOT);
      ArrayList var3 = new ArrayList();

      for (String var5 : var0) {
         if (var5.toLowerCase(Locale.ROOT).startsWith(var2)) {
            var3.add(var5);
         }
      }

      return var3;
   }

   private final class InvSeeListener implements Listener {
      @EventHandler
      public void onAsyncChatTab(AsyncTabCompleteEvent var1) {
         if (!var1.isCommand()) {
            if (var1.getSender() instanceof Player) {
               String var2 = var1.getBuffer();
               if (var2 == null) {
                  var2 = "";
               }

               int var3 = Math.max(var2.lastIndexOf(32), var2.lastIndexOf(9));
               String var4 = var2.substring(var3 + 1);
               List var5 = TPoDPluginV247.filter(TPoDPluginV247.this.onlinePlayerNames(), var4);
               if (!var5.isEmpty()) {
                  var1.setCompletions(var5);
               }
            }
         }
      }

      @EventHandler
      public void onClose(InventoryCloseEvent var1) {
         HumanEntity var3 = var1.getPlayer();
         Player var2;
         if (var3 instanceof Player && TPoDPluginV247.this.invSeeSessions.containsKey((var2 = (Player)var3).getUniqueId())) {
            TPoDPluginV247.this.invSeeSessions.remove(var2.getUniqueId());
         }
      }

      @EventHandler
      public void onClick(InventoryClickEvent var1) {
         if (var1.getWhoClicked() instanceof Player var3) {
            if (TPoDPluginV247.this.invSeeSessions.containsKey(var3.getUniqueId())) {
               int var4 = var1.getRawSlot();
               var1.setCancelled(true);
            }
         }
      }

      @EventHandler
      public void onDrag(InventoryDragEvent var1) {
         if (var1.getWhoClicked() instanceof Player var3) {
            if (TPoDPluginV247.this.invSeeSessions.containsKey(var3.getUniqueId())) {
               var1.setCancelled(true);

               for (int var5 : var1.getRawSlots()) {
                  if (var5 >= 41 && var5 <= 44) {
                     var1.setCancelled(true);
                     return;
                  }
               }
            }
         }
      }
   }
}
