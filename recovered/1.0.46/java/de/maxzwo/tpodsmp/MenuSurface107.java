package de.maxzwo.tpodsmp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

final class MenuSurface107 {
   static final NamespacedKey FONT = NamespacedKey.fromString("tpod:menus");

   static Component space(int var0) {
      if (var0 >= -512 && var0 <= 512) {
         return ((TextComponent)Component.text(Character.toString((char)(57856 + var0))).font(FONT)).color(NamedTextColor.WHITE);
      } else {
         throw new IllegalArgumentException("Menu offset");
      }
   }

   static int width(String var0) {
      byte var1 = 0;

      for (char var5 : var0.toCharArray()) {
         var1 += var5 == ' '
            ? 4
            : ("il!.,:;'|".indexOf(var5) >= 0 ? 2 : (var5 == 'I' ? 4 : ("[]t".indexOf(var5) >= 0 ? 4 : ("fk".indexOf(var5) >= 0 ? 5 : 6))));
      }

      return Math.max(0, var1 - 1);
   }

   static Component confirmTitle(SmpCore var0, Player var1, String var2) {
      Component var3 = Style.text("&8" + var2).font(NamespacedKey.minecraft("default"));
      return !var0.javaPack(var1)
         ? Component.text("      ").append(var3)
         : ((TextComponent)((TextComponent)((TextComponent)((TextComponent)((TextComponent)Component.empty().font(NamespacedKey.minecraft("default")))
                        .append(space(-8)))
                     .append(Component.text("\uf020", NamedTextColor.WHITE).font(FONT)))
                  .append(space(-177)))
               .append(space(Math.max(6, 88 - width(var2) / 2))))
            .append(var3);
   }
}
