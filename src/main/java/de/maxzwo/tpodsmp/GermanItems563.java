package de.maxzwo.tpodsmp;
import java.util.*;import java.io.*;import java.nio.charset.StandardCharsets;import org.bukkit.inventory.*;import org.bukkit.inventory.meta.ItemMeta;import net.kyori.adventure.text.Component;import net.kyori.adventure.text.format.TextDecoration;import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
/** Vanilla names from Mojang's German 1.21.11 language table; custom names remain untouched. */
public final class GermanItems563 {
 static final Map<String,String> NAMES=load();
 static Map<String,String> load(){try(var in=GermanItems563.class.getResourceAsStream("/tpod-de-items.json")){var object=com.google.gson.JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(in),StandardCharsets.UTF_8)).getAsJsonObject();Map<String,String> names=new HashMap<>();object.entrySet().forEach(e->names.put(e.getKey(),e.getValue().getAsString()));return Map.copyOf(names);}catch(Exception e){throw new ExceptionInInitializerError(e);}}
 public static String name(ItemStack item){ItemMeta m=item.getItemMeta();if(m!=null&&m.displayName()!=null)return LegacyComponentSerializer.legacyAmpersand().serialize(m.displayName());return NAMES.getOrDefault(item.getType().translationKey(),item.getType().name());}
 public static ItemStack display(ItemStack item){ItemStack copy=item.clone();ItemMeta meta=copy.getItemMeta();if(meta!=null&&meta.displayName()==null){meta.displayName(Component.text(name(item)).decoration(TextDecoration.ITALIC,false));copy.setItemMeta(meta);}return copy;}
}
