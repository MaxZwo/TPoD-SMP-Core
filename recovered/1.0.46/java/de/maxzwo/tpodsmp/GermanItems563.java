package de.maxzwo.tpodsmp;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class GermanItems563 {
   static final Map<String, String> NAMES = load();

   static Map<String, String> load() {
      try (InputStream in = GermanItems563.class.getResourceAsStream("/tpod-de-items.json")) {
         JsonObject object = JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(in), StandardCharsets.UTF_8)).getAsJsonObject();
         Map<String, String> names = new HashMap<>();
         object.entrySet().forEach(ex -> names.put((String)ex.getKey(), ((JsonElement)ex.getValue()).getAsString()));
         return Map.copyOf(names);
      } catch (Exception e) {
         throw new ExceptionInInitializerError(e);
      }
   }

   public static String name(ItemStack item) {
      ItemMeta m = item.getItemMeta();
      return m != null && m.displayName() != null
         ? LegacyComponentSerializer.legacyAmpersand().serialize(m.displayName())
         : NAMES.getOrDefault(item.getType().translationKey(), item.getType().name());
   }

   public static ItemStack display(ItemStack item) {
      ItemStack copy = item.clone();
      ItemMeta meta = copy.getItemMeta();
      if (meta != null && meta.displayName() == null) {
         meta.displayName(Component.text(name(item)).decoration(TextDecoration.ITALIC, false));
         copy.setItemMeta(meta);
      }

      return copy;
   }
}
