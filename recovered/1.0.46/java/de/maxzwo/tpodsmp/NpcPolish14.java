package de.maxzwo.tpodsmp;

import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

final class NpcPolish14 {
   static final String WORKER = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYjYzNTE4YTJmYWNjNTBkYmYxNGRmMTgwMjlmYzFkZDczNmI0ZTgyN2U1YjU3ZjVlYTFhOTNkNmQzZGIwZjA2ZSJ9fX0=";
   static final String DISCORD = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzYyYTFiNDczYmEzYzI1ZTZlYjE0NThkZmM5NTM5MjFmNWQ5MTQ3OGFmOWQ2ZGRhMDdjMDMyZjkyOGMifX19";

   static void apply(YamlConfiguration var0, Path var1) throws Exception {
      if (var0.getInt("npc-polish-version", 0) < 15) {
         ConfigurationSection var2 = var0.getConfigurationSection("npcs");
         if (var2 != null && !var2.getKeys(false).isEmpty()) {
            YamlConfiguration var3 = new YamlConfiguration();
            var3.loadFromString(var0.saveToString());
            ConfigurationSection var4 = var3.getConfigurationSection("npcs");

            for (String var6 : var4.getKeys(false)) {
               ConfigurationSection var7 = var4.getConfigurationSection(var6);
               if (var7 != null) {
                  String var8 = var7.getString("name", var6);
                  if (var0.getInt("npc-polish-version", 0) < 14 && var8.equalsIgnoreCase("Coming_Soon")) {
                     var7.set("location.yaw", 180.0);
                     var7.set("location.pitch", 0.0);
                  }

                  String var9 = var8.equalsIgnoreCase("Bau-Server")
                     ? "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYjYzNTE4YTJmYWNjNTBkYmYxNGRmMTgwMjlmYzFkZDczNmI0ZTgyN2U1YjU3ZjVlYTFhOTNkNmQzZGIwZjA2ZSJ9fX0="
                     : null;
                  if (var8.equalsIgnoreCase("Discord")
                     && !NpcMannequins654.mirror(var7)
                     && (
                        NpcMannequins654.skinData(var7) == null
                           || "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzYyYTFiNDczYmEzYzI1ZTZlYjE0NThkZmM5NTM5MjFmNWQ5MTQ3OGFmOWQ2ZGRhMDdjMDMyZjkyOGMifX19"
                              .equals(var7.getString("skin.value", ""))
                     )) {
                     var7.set("skin.value", null);
                     var7.set("skin.signature", null);
                     var7.set("skin.identifier", null);
                     var7.set("skin.uuid", null);
                  }

                  if (var9 != null && !NpcMannequins654.mirror(var7) && NpcMannequins654.skinData(var7) == null) {
                     var7.set("skin.value", var9);
                     var7.set("skin.signature", "");
                     var7.set("skin.identifier", "");
                     var7.set("skin.uuid", null);
                  }
               }
            }

            var3.set("npc-polish-version", 15);
            Path var10 = var1.resolveSibling("mannequins.yml.before-1.0.15.bak");
            if (Files.isRegularFile(var1) && !Files.exists(var10)) {
               Files.copy(var1, var10);
            }

            Store.save(var3, var1);
            var0.loadFromString(var3.saveToString());
         }
      }
   }
}
