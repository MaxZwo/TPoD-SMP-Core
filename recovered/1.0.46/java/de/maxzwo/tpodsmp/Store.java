package de.maxzwo.tpodsmp;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

final class Store {
   static long nextId(YamlConfiguration var0, String var1, String var2) {
      long var3 = Math.max(1L, var0.getLong(var1, 1L));
      ConfigurationSection var5 = var0.getConfigurationSection(var2);
      if (var5 != null) {
         for (String var7 : var5.getKeys(false)) {
            try {
               long var8 = Long.parseLong(var7);
               if (var8 >= var3) {
                  var3 = Math.addExact(var8, 1L);
               }
            } catch (NumberFormatException var10) {
            }
         }
      }

      var0.set(var1, Math.addExact(var3, 1L));
      return var3;
   }

   static void save(YamlConfiguration var0, Path var1) {
      try {
         Files.createDirectories(var1.getParent());
         Path var2 = Files.createTempFile(var1.getParent(), ".smp-", ".tmp");

         try {
            var0.save(var2.toFile());

            try {
               Files.move(var2, var1, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException var8) {
               Files.move(var2, var1, StandardCopyOption.REPLACE_EXISTING);
            }
         } finally {
            Files.deleteIfExists(var2);
         }
      } catch (IOException var10) {
         throw new IllegalStateException("Datei konnte nicht gespeichert werden: " + var1.getFileName(), var10);
      }
   }

   static YamlConfiguration load(Path var0) {
      YamlConfiguration var1 = new YamlConfiguration();
      if (Files.exists(var0)) {
         try {
            var1.load(var0.toFile());
         } catch (Exception var3) {
            throw new IllegalStateException("Ungültige Datei " + var0, var3);
         }
      }

      return var1;
   }
}
