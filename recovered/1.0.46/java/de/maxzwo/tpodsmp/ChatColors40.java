package de.maxzwo.tpodsmp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

final class ChatColors40 {
   static final YamlConfiguration CFG = load();
   static final String[] keys = new String[]{
      "black",
      "dark_blue",
      "dark_green",
      "dark_aqua",
      "dark_red",
      "dark_purple",
      "gold",
      "gray",
      "dark_gray",
      "blue",
      "green",
      "aqua",
      "red",
      "light_purple",
      "yellow",
      "white",
      "l",
      "m",
      "n",
      "o",
      "r",
      "g",
      "h",
      "i",
      "j",
      "p",
      "q"
   };
   static final String[] names = new String[]{
      "Schwarz",
      "Dunkelblau",
      "Dunkelgrün",
      "Türkis",
      "Dunkelrot",
      "Magenta",
      "Gold",
      "Hellgrau",
      "Grau",
      "Blau",
      "Grün",
      "Aqua",
      "Rot",
      "Pink",
      "Gelb",
      "Weiß",
      "Fett",
      "Durchgestrichen",
      "Unterstrichen",
      "Kursiv",
      "Reset",
      "Hellblau",
      "Hellgrün",
      "Violett",
      "Beige",
      "Braun",
      "Orange"
   };

   static YamlConfiguration load() {
      try (InputStream in = ChatColors40.class.getResourceAsStream("/chatcolors40.yml")) {
         return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
      } catch (Exception e) {
         return new YamlConfiguration();
      }
   }

   static void open(Player p) {
      ChatColors40.Holder h = new ChatColors40.Holder();
      h.inv = Bukkit.createInventory(
         h, 54, Component.text("     ").append(BuildTools121.gradient("Mögliche Chatfarben", 16722731, 16765952, 65434, 25343, 16711848))
      );

      for (int i = 0; i < 54; i++) {
         h.inv.setItem(i, CreativeAxe39.filler());
      }

      for (int i = 36; i <= 44; i++) {
         h.inv.setItem(i, CreativeAxe39.item(Material.PURPLE_STAINED_GLASS_PANE, " "));
      }

      h.inv.setItem(4, CreativeAxe39.item(Material.CREEPER_BANNER_PATTERN, "&2Minecraft Farben"));
      h.inv.setItem(40, CreativeAxe39.item(Material.NETHER_STAR, "&eTPoD Farben"));

      for (int i = 0; i < keys.length; i++) {
         char code = i < 16 ? Integer.toHexString(i).charAt(0) : keys[i].charAt(0);
         String base = "befehle-regeln.chatcolors.items." + keys[i] + ".";
         int slot = CFG.getInt(base + "slot", i < 16 ? 9 + i : (i < 21 ? 27 + i - 16 : 45 + i - 21));
         String fmt = "&" + code;
         ItemStack head = CreativeAxe39.item(Material.PLAYER_HEAD, null);
         SkullMeta m = (SkullMeta)head.getItemMeta();
         int[] colors = new int[]{
            0,
            170,
            43520,
            43690,
            11141120,
            11141290,
            16755200,
            11184810,
            5592405,
            5592575,
            5635925,
            5636095,
            16733525,
            16733695,
            16777045,
            16777215,
            16777215,
            16777215,
            16777215,
            16777215,
            16777215,
            35071,
            8770372,
            5901548,
            15257243,
            7417398,
            16539167
         };
         m.displayName(
            ((TextComponent)Component.text("Chatcode: ", NamedTextColor.GRAY).append(Component.text(fmt, TextColor.color(colors[i]))))
               .decoration(TextDecoration.ITALIC, false)
         );
         m.lore(List.of(Style.text("&8▸ &7Beispiel: " + fmt + "Einen wunderschönen Tag!").decoration(TextDecoration.ITALIC, false)));
         String encoded = CFG.getString(base + "head-value", "");

         try {
            if (encoded.isEmpty()) {
               throw new IllegalArgumentException();
            }

            JsonObject json = JsonParser.parseString(new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8)).getAsJsonObject();
            String url = json.getAsJsonObject("textures").getAsJsonObject("SKIN").get("url").getAsString();
            PlayerProfile profile = Bukkit.createPlayerProfile(UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8)));
            PlayerTextures textures = profile.getTextures();
            textures.setSkin(URI.create(url.replace("http://", "https://")).toURL());
            profile.setTextures(textures);
            m.setOwnerProfile(profile);
         } catch (Exception ex) {
            if (i < 16 || i >= 21) {
               m.setItemModel(NamespacedKey.minecraft("tpod/home_colors/" + code));
            }
         }

         head.setItemMeta(m);
         h.inv.setItem(slot, head);
      }

      p.openInventory(h.inv);
   }

   static final class Holder implements InventoryHolder {
      Inventory inv;

      public Inventory getInventory() {
         return this.inv;
      }
   }
}
