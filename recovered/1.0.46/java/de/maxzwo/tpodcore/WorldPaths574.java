package de.maxzwo.tpodcore;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

public final class WorldPaths574 {
   public static void safe(Path var0) throws IOException {
      for (Path var1 = var0.toAbsolutePath(); var1 != null; var1 = var1.getParent()) {
         if (Files.isSymbolicLink(var1)) {
            throw new IOException("Symbolischer Weltpfad nicht erlaubt: " + var1);
         }
      }
   }

   public static Path resolve(Path var0, String var1) throws IOException {
      Properties var2 = new Properties();
      Path var3 = var0.resolve("server.properties");
      if (Files.isRegularFile(var3)) {
         try (InputStream var4 = Files.newInputStream(var3)) {
            var2.load(var4);
         }
      }

      Path var9 = var0.resolve(var2.getProperty("level-name", "world")).normalize();
      safe(var9);
      ArrayList var5 = new ArrayList();
      find(var0, var1, var5);
      find(var9.resolve("dimensions/minecraft"), var1, var5);
      if (var5.size() > 1) {
         throw new IOException("Mehrere Weltordner passen zu " + var1 + ": " + var5);
      } else {
         return var5.isEmpty() ? null : (Path)var5.get(0);
      }
   }

   static void find(Path var0, String var1, List<Path> var2) throws IOException {
      if (Files.isDirectory(var0)) {
         safe(var0);

         try (Stream var3 = Files.list(var0)) {
            for (Path var5 : var3.filter(var1x -> var1x.getFileName().toString().equalsIgnoreCase(var1)).toList()) {
               safe(var5);
               if (!Files.isDirectory(var5)) {
                  throw new IOException("Ungültiger Weltordner: " + var5);
               }

               if (!var2.contains(var5)) {
                  var2.add(var5);
               }
            }
         }
      }
   }

   public static boolean dimension(Path var0) {
      Path var1 = var0.toAbsolutePath().normalize().getParent();
      return var1 != null && var1.getParent() != null && var1.getParent().getFileName().toString().equals("dimensions");
   }

   public static boolean valid(Path var0) {
      return Files.isRegularFile(var0.resolve("level.dat"))
         || Files.isRegularFile(var0.resolve("data/paper/metadata.dat"))
         || Files.isRegularFile(var0.resolve("data/minecraft/world_gen_settings.dat"));
   }

   public static void validate(Path var0) throws IOException {
      safe(var0);
      if (!valid(var0)) {
         throw new IOException("Weltmetadaten fehlen: " + var0);
      }
   }

   public static boolean exists(Path var0) {
      return Files.isRegularFile(var0.resolve("manifest.properties")) && valid(var0.resolve("content"));
   }
}
