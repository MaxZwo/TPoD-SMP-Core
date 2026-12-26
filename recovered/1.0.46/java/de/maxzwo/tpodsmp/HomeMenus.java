package de.maxzwo.tpodsmp;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry.Builder;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.format.TextDecoration.State;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerTextures;

final class HomeMenus implements Listener {
   final SmpCore core;
   final Set<String> commands = Set.of("home", "sethome", "delhome", "homerename");
   final Map<UUID, HomeMenus.Rename> pending = new HashMap<>();
   final Map<UUID, HomeMenus.Overwrite> overwrites = new HashMap<>();
   static final String INFO = "3327009cd471884115203860c1daf6d825c0845f8a528c6ef6bd24eb86b4b38b";
   static final String ALL = "cf40942f364f6cbceffcf1151796410286a48b1aeba77243e218026c09cd1";
   static final String OVER = "98daa1e3ed94ff3e33e1d4c6e43f024c47d78a57ba4d38e75e7c9264106";
   static final String NETHER = "bb508c779f312daff337d137f34dd365a3f9c132bd92eb0c5ffab7c5b4a55c5";
   static final String[] COLORS = new String[]{
      "&0", "&1", "&2", "&3", "&4", "&5", "&6", "&7", "&8", "&9", "&a", "&b", "&c", "&d", "&e", "&f", "&g", "&h", "&i", "&j", "&p", "&q", "&s"
   };
   static final Material[] WOOL = new Material[]{
      Material.BLACK_WOOL,
      Material.BLUE_WOOL,
      Material.GREEN_WOOL,
      Material.CYAN_WOOL,
      Material.RED_WOOL,
      Material.PURPLE_WOOL,
      Material.ORANGE_WOOL,
      Material.LIGHT_GRAY_WOOL,
      Material.GRAY_WOOL,
      Material.BLUE_WOOL,
      Material.LIME_WOOL,
      Material.LIGHT_BLUE_WOOL,
      Material.RED_WOOL,
      Material.MAGENTA_WOOL,
      Material.YELLOW_WOOL,
      Material.WHITE_WOOL,
      Material.LIGHT_BLUE_WOOL,
      Material.LIME_WOOL,
      Material.PURPLE_WOOL,
      Material.WHITE_WOOL,
      Material.BROWN_WOOL,
      Material.ORANGE_WOOL,
      Material.PURPLE_WOOL
   };

   HomeMenus(SmpCore var1) {
      this.core = var1;
   }

   String key(Player var1, String var2) {
      return this.core.homeBase(var1.getUniqueId(), this.core.encode(var2.toLowerCase(Locale.ROOT)));
   }

   List<String> names(Player var1) {
      this.core.migrateLegacyHome(var1.getUniqueId());
      return this.core
         .getHomeNames(var1.getUniqueId())
         .stream()
         .map(var2 -> this.core.homes.getProperty(this.core.homeBase(var1.getUniqueId(), var2) + ".name", this.core.decode(var2)))
         .sorted(String.CASE_INSENSITIVE_ORDER)
         .toList();
   }

   static ItemStack style(ItemStack var0, String var1, String... var2) {
      ItemMeta var3 = var0.getItemMeta();
      var3.displayName(Style.text(var1).decorationIfAbsent(TextDecoration.ITALIC, State.FALSE));
      var3.lore(Arrays.stream(var2).map(var0x -> Style.text(var0x).decorationIfAbsent(TextDecoration.ITALIC, State.FALSE)).toList());
      var3.setEnchantmentGlintOverride(false);
      var3.addItemFlags(new ItemFlag[]{ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ADDITIONAL_TOOLTIP});
      var0.setItemMeta(var3);
      return var0;
   }

   static ItemStack item(Material var0, String var1, String... var2) {
      return style(new ItemStack(var0), var1, var2);
   }

   static ItemStack head(String var0, String var1, String... var2) {
      ItemStack var3 = new ItemStack(Material.PLAYER_HEAD);
      SkullMeta var4 = (SkullMeta)var3.getItemMeta();

      try {
         PlayerProfile var5 = Bukkit.createProfile(UUID.nameUUIDFromBytes(var0.getBytes(StandardCharsets.UTF_8)));
         PlayerTextures var6 = var5.getTextures();
         var6.setSkin(URI.create("https://textures.minecraft.net/texture/" + var0).toURL());
         var5.setTextures(var6);
         var4.setPlayerProfile(var5);
         var3.setItemMeta(var4);
      } catch (Exception var7) {
      }

      return style(var3, var1, var2);
   }

   ItemStack model(Player var1, Material var2, String var3, String var4, String... var5) {
      ItemStack var6 = item(this.core.javaPack(var1) ? Material.PAPER : var2, var4, var5);
      if (this.core.javaPack(var1)) {
         ItemMeta var7 = var6.getItemMeta();
         var7.setItemModel(NamespacedKey.minecraft("tpod/" + var3));
         var6.setItemMeta(var7);
      }

      return var6;
   }

   void glass(HomeMenus.Menu var1, int var2, int var3) {
      for (int var4 = var2; var4 < var3; var4++) {
         ItemStack var5 = item(Material.YELLOW_STAINED_GLASS_PANE, " ");
         ItemMeta var6 = var5.getItemMeta();
         var6.setHideTooltip(true);
         var5.setItemMeta(var6);
         var1.inv.setItem(var4, var5);
      }
   }

   String world(Player var1, String var2) {
      return this.core.homes.getProperty(this.key(var1, var2) + ".world", "?");
   }

   String color(Player var1, String var2) {
      String var3 = this.core.homes.getProperty(this.key(var1, var2) + ".color", "&e");
      return List.of(COLORS).contains(var3) ? var3 : "&e";
   }

   String created(String var1) {
      String var2 = this.core.homes.getProperty(var1 + ".created", "");

      try {
         return Instant.parse(var2).atZone(ZoneId.of("Europe/Berlin")).format(DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'"));
      } catch (Exception var5) {
         try {
            return LocalDate.parse(var2).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
         } catch (Exception var4) {
            return "Unbekannt";
         }
      }
   }

   ItemStack icon(Player var1, String var2) {
      String var3 = this.key(var1, var2);
      String var4 = this.world(var1, var2);
      String var5 = this.color(var1, var2);
      ItemStack var6 = null;

      try {
         String var7 = this.core.homes.getProperty(var3 + ".item", "");
         if (!var7.isEmpty()) {
            var6 = ItemStack.deserializeBytes(Base64.getDecoder().decode(var7)).asOne();
         }
      } catch (Exception var9) {
      }

      if (var6 == null || var6.getType().isAir()) {
         Material var10 = Material.matchMaterial(this.core.homes.getProperty(var3 + ".icon", ""));
         if (var10 != null && var10.isItem() && !var10.isAir()) {
            var6 = new ItemStack(var10);
         } else {
            World var8 = Bukkit.getWorld(var4);
            if (!var4.endsWith("_the_end") && (var8 == null || var8.getEnvironment() != Environment.THE_END)) {
               var6 = head(
                  !var4.endsWith("_nether") && (var8 == null || var8.getEnvironment() != Environment.NETHER)
                     ? "98daa1e3ed94ff3e33e1d4c6e43f024c47d78a57ba4d38e75e7c9264106"
                     : "bb508c779f312daff337d137f34dd365a3f9c132bd92eb0c5ffab7c5b4a55c5",
                  " "
               );
            } else {
               var6 = new ItemStack(Material.END_PORTAL_FRAME);
            }
         }
      }

      return style(
         var6,
         var5 + var2,
         " &8• &fWelt: &e" + Presentation105.worldName(this.core, var4),
         " &8• &fErstellt: &7&o" + this.created(var3),
         "",
         " &8• &7&o*Linksklick* zum &eTeleportieren",
         " &8• &7&o*Rechtsklick* zum &6Bearbeiten"
      );
   }

   List<String> worlds(Player var1) {
      String var2 = this.core.getConfig().getString("worlds.survival", "world");
      LinkedHashSet var3 = new LinkedHashSet<>(List.of(this.core.getConfig().getString("worlds.build", "Bau-Welt"), var2, var2 + "_nether", var2 + "_the_end"));

      for (String var5 : this.names(var1)) {
         var3.add(this.world(var1, var5));
      }

      return new ArrayList<>(var3);
   }

   void open(Player var1, int var2, int var3) {
      List var4 = this.names(var1);
      List var5 = this.worlds(var1);
      var3 = Math.floorMod(var3, var5.size() + 1);
      String var6 = var3 == 0 ? "Alle Welten" : (String)var5.get(var3 - 1);
      List var7 = var4.stream().filter(var3x -> var6.equals("Alle Welten") || this.world(var1, var3x).equals(var6)).toList();
      var2 = Math.max(0, Math.min(var2, Math.max(0, (var7.size() - 1) / 36)));
      int var8 = this.core.ranks.slots(var1);
      HomeMenus.Menu var9 = new HomeMenus.Menu(
         var1,
         "main",
         "",
         6,
         var2,
         var3,
         "&eHomes &8| " + Presentation105.worldName(this.core, var6) + (var3 == 0 ? " &8<" + var4.size() + "/" + var8 + ">" : "")
      );

      for (int var10 = 0; var10 < 36 && var10 + var2 * 36 < var7.size(); var10++) {
         String var11 = (String)var7.get(var10 + var2 * 36);
         var9.inv.setItem(var10, this.icon(var1, var11));
         var9.actions.put(var10, var11);
      }

      if (var7.isEmpty()) {
         var9.inv.setItem(13, item(Material.BARRIER, "&cIn dieser Welt hast du kein Home."));
      }

      this.glass(var9, 36, 45);
      var9.inv
         .setItem(
            48,
            head(
               "3327009cd471884115203860c1daf6d825c0845f8a528c6ef6bd24eb86b4b38b",
               "&eHome Anzahl Information",
               " &8► &fHier siehst du, wie sich deine",
               "   &e" + var8 + " Home-Slots &fzusammensetzen.",
               "",
               " &8► &7&oHome-Slots durch..",
               "  &8• &dRang&f: &7" + var8
            )
         );
      ArrayList var14 = new ArrayList();
      var14.add(" " + (var3 == 0 ? "&7► &b" : "&8• &7") + "allen Welten");

      for (int var15 = 0; var15 < var5.size(); var15++) {
         var14.add(" " + (var3 == var15 + 1 ? "&7► &b" : "&8• &7") + Presentation105.worldName(this.core, (String)var5.get(var15)));
      }

      var9.inv.setItem(49, head("cf40942f364f6cbceffcf1151796410286a48b1aeba77243e218026c09cd1", "&eZeige nur Homes von..", var14.toArray(String[]::new)));
      if (var2 > 0) {
         var9.inv.setItem(45, this.model(var1, Material.ARROW, "gui/crate_arrow_left", "&eVorherige Seite"));
      }

      if ((var2 + 1) * 36 < var7.size()) {
         var9.inv.setItem(53, this.model(var1, Material.ARROW, "gui/crate_arrow_right", "&eNächste Seite"));
      }

      var1.openInventory(var9.inv);
   }

   ItemStack colorItem(Player var1, String var2, String var3, String... var4) {
      int var5 = Math.max(0, List.of(COLORS).indexOf(var2));
      return this.model(var1, WOOL[var5], "home_colors/" + var2.substring(1), var3, var4);
   }

   void edit(Player var1, String var2) {
      HomeMenus.Menu var3 = new HomeMenus.Menu(var1, "edit", var2, 3, 0, 0, this.color(var1, var2) + var2 + " &8bearbeiten");
      var3.inv.setItem(0, this.model(var1, Material.SPRUCE_DOOR, "gui/back_arrow", "&cZurück zur Übersicht"));
      var3.inv.setItem(4, this.icon(var1, var2));
      var3.inv.setItem(8, item(Material.LAVA_BUCKET, "&cHome löschen", " &8► &fKlicke hier, um das", "   &fHome zu löschen."));
      this.glass(var3, 9, 18);
      var3.inv.setItem(20, item(Material.NAME_TAG, "&6Namen ändern", " &8► &fKlicke hier, um den Namen", "   &fdes Homes anzupassen."));
      var3.inv
         .setItem(
            22,
            item(
               Material.PAINTING,
               "&6Anzeigeitem anpassen",
               " &8► &fKlicke hier, um das aktuelle",
               "   &6Anzeigeitem &fdes Homes zu ändern.",
               "",
               " &8• &7&o*Linksklick* um dein aktuelles",
               "        &eHanditem &7&ozu setzen."
            )
         );
      var3.inv
         .setItem(24, this.colorItem(var1, this.color(var1, var2), "&5Namen Farbe ändern", " &8► &fKlicke hier, um die Farbe", "   &fdes Namens zu ändern."));
      var1.openInventory(var3.inv);
   }

   void delete(Player var1, String var2) {
      HomeMenus.Menu var3 = new HomeMenus.Menu(var1, "delete", var2, 1, 0, 0, MenuSurface107.confirmTitle(this.core, var1, "Home löschen?"));

      for (int var4 = 0; var4 < 9; var4++) {
         if (var4 != 4) {
            boolean var5 = var4 > 4;
            var3.inv
               .setItem(
                  var4,
                  this.model(
                     var1,
                     var5 ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE,
                     var4 == 2 ? "gui/decline_flat" : (var4 == 6 ? "gui/confirm_flat" : "gui/transparent_slot"),
                     var5 ? "&aHome löschen" : "&cAbbrechen"
                  )
               );
         }
      }

      var3.snapshot = this.snapshot(var1, var2);
      var3.inv.setItem(4, this.icon(var1, var2));
      var1.openInventory(var3.inv);
   }

   void colors(Player var1, String var2) {
      HomeMenus.Menu var3 = new HomeMenus.Menu(var1, "color", var2, 5, 0, 0, this.color(var1, var2) + var2 + " &8Farbe");
      var3.inv.setItem(0, this.model(var1, Material.SPRUCE_DOOR, "gui/back_arrow", "&cZurück"));
      var3.inv.setItem(3, this.icon(var1, var2));
      var3.inv.setItem(5, this.colorItem(var1, this.color(var1, var2), "&5Namen Farbe ändern"));
      this.glass(var3, 9, 18);

      for (int var4 = 0; var4 < COLORS.length; var4++) {
         var3.inv.setItem(18 + var4, this.colorItem(var1, COLORS[var4], COLORS[var4] + "Farbe auswählen", " &8► &7Klicke, um diese Farbe zu verwenden."));
      }

      var1.openInventory(var3.inv);
   }

   String snapshot(Player var1, String var2) {
      String var3 = this.key(var1, var2);
      return this.core
         .homes
         .stringPropertyNames()
         .stream()
         .filter(var1x -> var1x.startsWith(var3 + "."))
         .sorted()
         .map(var1x -> var1x + "=" + this.core.homes.getProperty(var1x))
         .collect(Collectors.joining("\n"));
   }

   void prompt(Player var1, String var2) {
      this.pending.put(var1.getUniqueId(), new HomeMenus.Rename(var2, this.snapshot(var1, var2), System.currentTimeMillis() + 120000L));
      var1.closeInventory();
      if (!this.core.bedrock(var1.getUniqueId())) {
         try {
            TextDialogInput var3 = DialogInput.text("name", 300, Style.text("&eEingabe"), true, var2, 32, null);
            ActionButton var4 = ActionButton.create(Style.text("&aBestätigen"), null, 150, DialogAction.commandTemplate("/homerename $(name)"));
            var1.showDialog(
               Dialog.create(
                  var2x -> ((Builder)var2x.empty())
                     .base(DialogBase.builder(Style.text("&eNamen ändern")).inputs(List.of(var3)).build())
                     .type(DialogType.notice(var4))
               )
            );
            return;
         } catch (Exception | LinkageError var5) {
         }
      }

      var1.sendMessage(Style.text("&eKlicke, um den neuen Namen einzugeben: &7/homerename ").clickEvent(ClickEvent.suggestCommand("/homerename ")));
   }

   boolean command(Player var1, String var2, String[] var3) {
      String var4 = var3.length == 0 ? "home" : var3[0];
      List var5 = this.names(var1);
      boolean var6 = var5.stream().anyMatch(var1x -> var1x.equalsIgnoreCase(var4));
      switch (var2) {
         case "home":
            if (var3.length == 0) {
               this.open(var1, 0, 0);
            } else if (var3.length == 1) {
               this.core.handleHome(var1, var3);
            } else {
               SmpCore.msg(var1, "&cNutze: &7/home [Name]");
            }
            break;
         case "sethome":
            if (var3.length > 3 || var3.length >= 2 && !var3[1].equalsIgnoreCase("confirm")) {
               SmpCore.msg(var1, "&cNutze: &7/sethome <Name>");
               return true;
            }

            if (var1.getWorld().getName().equalsIgnoreCase(this.core.getConfig().getString("worlds.lobby", "Lobby"))) {
               SmpCore.msg(var1, "&cIn dieser Welt kannst du kein Home setzen!");
               return true;
            }

            if (var3.length >= 2) {
               HomeMenus.Overwrite var14 = this.overwrites.get(var1.getUniqueId());
               if (!var6
                  || var14 == null
                  || !var14.name.equalsIgnoreCase(var4)
                  || var14.expires < System.currentTimeMillis()
                  || !var14.snapshot.equals(this.snapshot(var1, var4))
                  || var3.length == 3 && !var14.token.toString().equals(var3[2])) {
                  SmpCore.msg(var1, "&cDiese Bestätigung ist nicht mehr gültig. Nutze /sethome " + var4 + " erneut.");
                  return true;
               }

               this.overwrites.remove(var1.getUniqueId(), var14);
            }

            if (var6 && var3.length < 2) {
               HomeMenus.Overwrite var15 = new HomeMenus.Overwrite(var4, this.snapshot(var1, var4), System.currentTimeMillis() + 120000L, UUID.randomUUID());
               this.overwrites.put(var1.getUniqueId(), var15);
               var1.sendMessage(
                  Style.text("\n &8► &aBestätige, um dein Home &e" + var4 + " &awirklich zu überschreiben.\n    &8[")
                     .append(
                        Style.text("&a&lBESTÄTIGEN")
                           .hoverEvent(HoverEvent.showText(Style.text("&b&oKlicke, um dein Home zu überschreiben")))
                           .clickEvent(ClickEvent.runCommand("/sethome " + var4 + " confirm " + var15.token))
                     )
                     .append(Style.text("&8]\n"))
               );
               return true;
            }

            this.core.handleSetHome(var1, var3);
            if (!var6 && this.names(var1).stream().anyMatch(var1x -> var1x.equalsIgnoreCase(var4))) {
               this.core.homes.setProperty(this.key(var1, var4) + ".created", Instant.now().toString());
               this.core.saveHomes();
            }
            break;
         case "delhome":
            if (var3.length != 1) {
               CommandMessages106.usage(var1, "/delhome <Name>");
               return true;
            }

            if (var6) {
               this.delete(var1, var5.stream().filter(var1x -> var1x.equalsIgnoreCase(var4)).findFirst().orElse(var4));
            } else {
               SmpCore.msg(var1, "&cDu hast kein Home mit diesem Namen!");
            }
            break;
         case "homerename":
            HomeMenus.Rename var9 = this.pending.get(var1.getUniqueId());
            if (var9 == null
               || var9.expires < System.currentTimeMillis()
               || !var5.contains(var9.name)
               || !this.snapshot(var1, var9.name).equals(var9.snapshot)
               || var3.length != 1
               || !var3[0].matches("[A-Za-z0-9_-]{1,32}")
               || var6 && !var9.name.equalsIgnoreCase(var4)) {
               SmpCore.msg(var1, "&cBitte wähle zuerst ein Home aus und verwende einen freien Namen.");
               return true;
            }

            this.pending.remove(var1.getUniqueId());
            String var10 = this.key(var1, var9.name);
            String var11 = this.key(var1, var4);
            if (!var10.equals(var11)) {
               for (String var13 : new ArrayList<>(this.core.homes.stringPropertyNames())) {
                  if (var13.startsWith(var10 + ".")) {
                     this.core.homes.setProperty(var11 + var13.substring(var10.length()), this.core.homes.getProperty(var13));
                     this.core.homes.remove(var13);
                  }
               }
            }

            this.core.homes.setProperty(var11 + ".name", var4);
            this.core.saveHomes();
            this.edit(var1, var4);
      }

      return true;
   }

   @EventHandler
   public void click(InventoryClickEvent var1) {
      if (var1.getView().getTopInventory().getHolder() instanceof HomeMenus.Menu var2) {
         var1.setCancelled(true);
         if (var1.getWhoClicked() instanceof Player var6
            && var2.owner.equals(var6.getUniqueId())
            && var1.getRawSlot() >= 0
            && var1.getRawSlot() < var2.inv.getSize()
            && Set.of(ClickType.LEFT, ClickType.RIGHT).contains(var1.getClick())) {
            int var7 = var1.getRawSlot();
            boolean var5 = var1.isRightClick();
            Bukkit.getScheduler().runTask(this.core, () -> {
               if (var6.isOnline() && var6.getOpenInventory().getTopInventory() == var2.inv) {
                  if (!this.core.ranks.commandAllowed(var6, "home")) {
                     var6.closeInventory();
                     SmpCore.no(var6);
                  } else if (!var2.mode.equals("main")) {
                     if (!this.names(var6).contains(var2.name)) {
                        this.open(var6, 0, 0);
                     } else {
                        String var9 = this.key(var6, var2.name);
                        switch (var2.mode) {
                           case "delete":
                              if (var7 > 4) {
                                 if (!this.core.ranks.commandAllowed(var6, "delhome")) {
                                    var6.closeInventory();
                                    SmpCore.no(var6);
                                    return;
                                 }

                                 if (!Objects.equals(var2.snapshot, this.snapshot(var6, var2.name))) {
                                    SmpCore.msg(var6, "&cDieses Home wurde inzwischen geändert. Bitte bestätige erneut.");
                                    this.delete(var6, var2.name);
                                    return;
                                 }

                                 this.core.handleDelHome(var6, new String[]{var2.name});
                                 this.open(var6, 0, 0);
                              } else if (var7 < 4) {
                                 this.open(var6, 0, 0);
                              }
                              break;
                           case "edit":
                              if (var7 == 0) {
                                 this.open(var6, 0, 0);
                              } else if (var7 == 8) {
                                 this.delete(var6, var2.name);
                              } else if (var7 == 20) {
                                 this.prompt(var6, var2.name);
                              } else if (var7 == 22) {
                                 ItemStack var10 = var6.getInventory().getItemInMainHand();
                                 if (!var10.getType().isAir()) {
                                    this.core.homes.setProperty(var9 + ".item", Base64.getEncoder().encodeToString(var10.asOne().serializeAsBytes()));
                                    this.core.saveHomes();
                                    this.edit(var6, var2.name);
                                 } else {
                                    SmpCore.msg(var6, "&cDu musst ein Item in der Hand halten!");
                                 }
                              } else if (var7 == 24) {
                                 this.colors(var6, var2.name);
                              }
                              break;
                           case "color":
                              if (var7 == 0) {
                                 this.edit(var6, var2.name);
                              } else if (var7 >= 18 && var7 < 18 + COLORS.length) {
                                 String var8 = COLORS[var7 - 18];
                                 this.core.homes.setProperty(var9 + ".color", var8);
                                 this.core.saveHomes();
                                 var6.closeInventory();
                                 var6.playSound(var6.getLocation(), Sound.BLOCK_ANVIL_USE, 1.0F, 1.0F);
                                 var6.showTitle(Title.title(Style.text(var8 + "✔"), Style.text("&7&oNamenfarbe angepasst!")));
                              }
                        }
                     }
                  } else {
                     if (var7 == 45 && var2.inv.getItem(45) != null) {
                        this.open(var6, var2.page - 1, var2.filter);
                     } else if (var7 == 53 && var2.inv.getItem(53) != null) {
                        this.open(var6, var2.page + 1, var2.filter);
                     } else if (var7 == 49) {
                        this.open(var6, 0, var2.filter + 1);
                     } else if (var2.actions.containsKey(var7)) {
                        String var5x = var2.actions.get(var7);
                        if (var5) {
                           this.edit(var6, var5x);
                        } else {
                           var6.closeInventory();
                           this.core.handleHome(var6, new String[]{var5x});
                        }
                     }
                  }
               }
            });
         }
      }
   }

   @EventHandler
   public void drag(InventoryDragEvent var1) {
      if (var1.getView().getTopInventory().getHolder() instanceof HomeMenus.Menu) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void quit(PlayerQuitEvent var1) {
      this.pending.remove(var1.getPlayer().getUniqueId());
      this.overwrites.remove(var1.getPlayer().getUniqueId());
   }

   static class Menu implements InventoryHolder {
      final UUID owner;
      final String mode;
      final String name;
      String snapshot;
      final int page;
      final int filter;
      final Map<Integer, String> actions = new HashMap<>();
      final Inventory inv;

      Menu(Player var1, String var2, String var3, int var4, int var5, int var6, String var7) {
         this(var1, var2, var3, var4, var5, var6, Style.text(var7));
      }

      Menu(Player var1, String var2, String var3, int var4, int var5, int var6, Component var7) {
         this.owner = var1.getUniqueId();
         this.mode = var2;
         this.name = var3;
         this.page = var5;
         this.filter = var6;
         this.inv = Bukkit.createInventory(this, var4 * 9, var7);
      }

      public Inventory getInventory() {
         return this.inv;
      }
   }

   record Overwrite(String name, String snapshot, long expires, UUID token) {
   }

   record Rename(String name, String snapshot, long expires) {
   }
}
