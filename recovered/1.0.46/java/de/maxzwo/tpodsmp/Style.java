package de.maxzwo.tpodsmp;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;

final class Style {
   static final Map<Character, String> CUSTOM = Map.of('g', "0088FF", 'h', "85D344", 'i', "5A0CEC", 'j', "E8CE9B", 'p', "712E36", 'q', "FC5E1F", 's', "6340A3");
   static final LegacyComponentSerializer SERIAL = LegacyComponentSerializer.builder()
      .character('§')
      .hexColors()
      .useUnusualXRepeatedCharacterHexFormat()
      .build();

   static String rgb(String var0) {
      return "§x" + var0.replaceAll("(.)", "§$1");
   }

   static String color(String var0) {
      var0 = SmpPresentation35.normalizeHex(var0);
      Matcher var1 = Pattern.compile("(?i)&?#([0-9a-f]{6})").matcher(var0);
      var0 = var1.replaceAll(var0x -> Matcher.quoteReplacement(rgb(var0x.group(1))));
      StringBuilder var2 = new StringBuilder();

      for (int var3 = 0; var3 < var0.length(); var3++) {
         char var4 = var0.charAt(var3);
         if (var4 == '&' && var3 + 1 < var0.length()) {
            char var5 = Character.toLowerCase(var0.charAt(var3 + 1));
            if (CUSTOM.containsKey(var5)) {
               var2.append(rgb(CUSTOM.get(var5)));
               var3++;
               continue;
            }

            if ("0123456789abcdefklmnor".indexOf(var5) >= 0) {
               var2.append('§').append(var5);
               var3++;
               continue;
            }
         }

         var2.append(var4);
      }

      return var2.toString();
   }

   static Component text(String var0) {
      return SERIAL.deserialize(color(var0));
   }

   static String plain(String var0) {
      return ChatColor.stripColor(color(var0));
   }
}
