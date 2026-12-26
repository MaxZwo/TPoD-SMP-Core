package de.maxzwo.tpodcore;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

public final class WorldSnapshotStore458 {
   private static final Set<String> KEEP = Set.of("session.lock", "uid.dat", "playerdata", "stats", "advancements");
   static WorldSnapshotStore458.MoveHook hook = (var0, var1) -> {};

   private static void move(Path var0, Path var1) throws IOException {
      hook.before(var0, var1);

      try {
         Files.move(var0, var1, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException var2) {
         Files.move(var0, var1);
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static void properties(Path var0, Properties var1) throws IOException {
      noLink(var0);
      Files.createDirectories(var0.getParent());
      Path var2 = var0.resolveSibling(var0.getFileName() + ".tmp");
      Throwable var3 = null;
      Object var4 = null;

      try {
         OutputStream var5 = Files.newOutputStream(var2);

         try {
            var1.store(var5, "TPoD world snapshots");
         } finally {
            if (var5 != null) {
               var5.close();
            }
         }
      } catch (Throwable var14) {
         if (var3 == null) {
            var3 = var14;
         } else if (var3 != var14) {
            var3.addSuppressed(var14);
         }

         throw var3;
      }

      try {
         Files.move(var2, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException var12) {
         Files.move(var2, var0, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static Properties properties(Path var0) throws IOException {
      Properties var1 = new Properties();
      if (Files.exists(var0)) {
         Throwable var2 = null;
         Object var3 = null;

         try {
            InputStream var4 = Files.newInputStream(var0);

            try {
               var1.load(var4);
            } finally {
               if (var4 != null) {
                  var4.close();
               }
            }
         } catch (Throwable var10) {
            if (var2 == null) {
               var2 = var10;
            } else if (var2 != var10) {
               var2.addSuppressed(var10);
            }

            throw var2;
         }
      }

      return var1;
   }

   private static void noLink(Path var0) throws IOException {
      for (Path var1 = var0.toAbsolutePath(); var1 != null; var1 = var1.getParent()) {
         if (Files.isSymbolicLink(var1)) {
            throw new IOException("Symbolischer Link nicht erlaubt: " + var1);
         }
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static List<Path> children(Path var0) throws IOException {
      Throwable var1 = null;
      Object var2 = null;

      try {
         Stream var3 = Files.list(var0);

         List var10000;
         try {
            var10000 = var3.sorted().toList();
         } finally {
            if (var3 != null) {
               var3.close();
            }
         }

         return var10000;
      } catch (Throwable var9) {
         if (var1 == null) {
            var1 = var9;
         } else if (var1 != var9) {
            var1.addSuppressed(var9);
         }

         throw var1;
      }
   }

   private static void validWorld(Path var0) throws IOException {
      WorldPaths574.validate(var0);
   }

   private static boolean kept(Path var0) {
      return var0.getNameCount() > 0 && KEEP.contains(var0.getName(0).toString());
   }

   private static String key(Path var0) {
      return var0.toString().replace(File.separatorChar, '/');
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static String copyHash(Path var0, Path var1) throws IOException {
      noLink(var0);
      Files.createDirectories(var1.getParent());

      try {
         MessageDigest var2 = MessageDigest.getInstance("SHA-256");
         Throwable var3 = null;
         Object var4 = null;

         try {
            InputStream var5 = Files.newInputStream(var0);

            try {
               OutputStream var6 = Files.newOutputStream(var1);

               try {
                  byte[] var7 = new byte[65536];

                  int var8;
                  while ((var8 = var5.read(var7)) != -1) {
                     var6.write(var7, 0, var8);
                     var2.update(var7, 0, var8);
                  }
               } finally {
                  if (var6 != null) {
                     var6.close();
                  }
               }
            } catch (Throwable var22) {
               if (var3 == null) {
                  var3 = var22;
               } else if (var3 != var22) {
                  var3.addSuppressed(var22);
               }

               if (var5 != null) {
                  var5.close();
               }

               throw var3;
            }

            if (var5 != null) {
               var5.close();
            }
         } catch (Throwable var23) {
            if (var3 == null) {
               var3 = var23;
            } else if (var3 != var23) {
               var3.addSuppressed(var23);
            }

            throw var3;
         }

         return HexFormat.of().formatHex(var2.digest());
      } catch (NoSuchAlgorithmException var24) {
         throw new IOException(var24);
      }
   }

   private static Properties copyTree(final Path var0, final Path var1, final Properties var2) throws IOException {
      final Properties var3 = new Properties();
      Files.createDirectories(var1);
      Files.walkFileTree(var0, new SimpleFileVisitor<Path>() {
         public FileVisitResult preVisitDirectory(Path var1x, BasicFileAttributes var2x) throws IOException {
            WorldSnapshotStore458.noLink(var1x);
            Path var3x = var0.relativize(var1x);
            if (!var3x.toString().isEmpty() && WorldSnapshotStore458.kept(var3x)) {
               return FileVisitResult.SKIP_SUBTREE;
            }

            Files.createDirectories(var1.resolve(var3x));
            return FileVisitResult.CONTINUE;
         }

         public FileVisitResult visitFile(Path var1x, BasicFileAttributes var2x) throws IOException {
            Path var3x = var0.relativize(var1x);
            if (WorldSnapshotStore458.kept(var3x)) {
               return FileVisitResult.CONTINUE;
            } else if (!var2x.isRegularFile()) {
               throw new IOException("Keine reguläre Weltdatei: " + var1x);
            } else {
               String var4 = WorldSnapshotStore458.key(var3x);
               String var5 = WorldSnapshotStore458.copyHash(var1x, var1.resolve(var3x));
               var3.setProperty(var4, var5);
               if (var2 != null && !var5.equals(var2.getProperty(var4))) {
                  throw new IOException("Snapshot-Prüfsumme falsch: " + var4);
               } else {
                  return FileVisitResult.CONTINUE;
               }
            }
         }
      });
      if (var2 != null && !var2.stringPropertyNames().equals(var3.stringPropertyNames())) {
         throw new IOException("Snapshot-Dateiliste stimmt nicht überein");
      } else {
         return var3;
      }
   }

   private static void deleteTree(Path var0) throws IOException {
      if (Files.exists(var0, LinkOption.NOFOLLOW_LINKS)) {
         Files.walkFileTree(var0, new SimpleFileVisitor<Path>() {
            public FileVisitResult visitFile(Path var1, BasicFileAttributes var2) throws IOException {
               Files.delete(var1);
               return FileVisitResult.CONTINUE;
            }

            public FileVisitResult postVisitDirectory(Path var1, IOException var2) throws IOException {
               if (var2 != null) {
                  throw var2;
               }

               Files.delete(var1);
               return FileVisitResult.CONTINUE;
            }
         });
      }
   }

   public static boolean exists(Path var0) {
      return WorldPaths574.exists(var0);
   }

   public static void capture(Path var0, Path var1) throws IOException {
      validWorld(var0);
      noLink(var1);
      if (var1.toAbsolutePath().normalize().startsWith(var0.toAbsolutePath().normalize())) {
         throw new IOException("Snapshot darf nicht innerhalb der Welt liegen");
      }

      Files.createDirectories(var1.getParent());
      recoverSnapshot(var1);
      Path var2 = var1.resolveSibling(var1.getFileName() + ".new-" + UUID.randomUUID());
      Path var3 = var1.resolveSibling(var1.getFileName() + ".previous-" + UUID.randomUUID());
      boolean var4 = false;
      Path var5 = var1.resolveSibling("." + var1.getFileName() + ".capture.properties");
      Properties var6 = new Properties();

      try {
         Properties var7 = copyTree(var0, var2.resolve("content"), null);
         properties(var2.resolve("manifest.properties"), var7);
         Properties var8 = new Properties();
         var8.setProperty("created", Instant.now().toString());
         properties(var2.resolve("snapshot.properties"), var8);
         var6.setProperty("state", "pending");
         var6.setProperty("previous", var3.getFileName().toString());
         var6.setProperty("staging", var2.getFileName().toString());
         properties(var5, var6);
         if (Files.exists(var1)) {
            move(var1, var3);
            var4 = true;
         }

         try {
            move(var2, var1);
         } catch (IOException var13) {
            if (var4) {
               move(var3, var1);
            }

            throw var13;
         }

         var6.setProperty("state", "committed");
         properties(var5, var6);
         if (var4) {
            SnapshotCleanup563.retired(var3);
         }
      } finally {
         deleteTree(var2);
      }
   }

   public static void recoverSnapshot(Path var0) throws IOException {
      Path var1 = var0.resolveSibling("." + var0.getFileName() + ".capture.properties");
      if (Files.exists(var1)) {
         Properties var2 = properties(var1);
         if ("pending".equals(var2.getProperty("state"))) {
            Path var3 = safeChild(var0.getParent(), var2.getProperty("previous", ""));
            Path var4 = safeChild(var0.getParent(), var2.getProperty("staging", ""));
            if (Files.exists(var3)) {
               deleteTree(var0);
               move(var3, var0);
            }

            deleteTree(var4);
            var2.setProperty("state", "recovered");
            properties(var1, var2);
         }
      }
   }

   private static Path transaction(Path var0) {
      return var0.getParent().resolve(".tpod-reset-backups").resolve(var0.getFileName()).resolve("transaction.properties");
   }

   private static Path safeChild(Path var0, String var1) throws IOException {
      if (!var1.isBlank() && !var1.equals(".") && !var1.equals("..") && !var1.contains("/") && !var1.contains("\\")) {
         Path var2 = var0.resolve(var1);
         noLink(var2);
         return var2;
      } else {
         throw new IOException("Ungültiger Dateiname im Reset-Journal");
      }
   }

   private static void recover(Path var0, Properties var1, Path var2) throws IOException {
      if ("pending".equals(var1.getProperty("state"))) {
         Path var3 = var2.getParent();
         noLink(var3);
         Path var4 = safeChild(var3, var1.getProperty("backup", ""));
         int var5 = Integer.parseInt(var1.getProperty("original.count"));
         int var6 = Integer.parseInt(var1.getProperty("incoming.count"));
         HashSet var7 = new HashSet();

         for (int var8 = 0; var8 < var5; var8++) {
            var7.add(var1.getProperty("original." + var8));
         }

         for (int var12 = 0; var12 < var6; var12++) {
            String var9 = var1.getProperty("incoming." + var12);
            if (!var7.contains(var9)) {
               deleteTree(safeChild(var0, var9));
            }
         }

         for (String var13 : var7) {
            Path var10 = safeChild(var4, var13);
            if (Files.exists(var10, LinkOption.NOFOLLOW_LINKS)) {
               Path var11 = safeChild(var0, var13);
               deleteTree(var11);
               move(var10, var11);
            }
         }

         var1.setProperty("state", "rolled-back");
         properties(var2, var1);
      }
   }

   public static boolean recoverIfNeeded(Path var0) throws IOException {
      Path var1 = transaction(var0);
      if (!Files.exists(var1)) {
         return false;
      }

      Properties var2 = properties(var1);
      if (!"pending".equals(var2.getProperty("state"))) {
         return false;
      }

      recover(var0, var2, var1);
      return true;
   }

   public static void restore(Path var0, Path var1) throws IOException {
      noLink(var0);
      noLink(var1);
      noLink(var1.resolve("content"));
      recoverIfNeeded(var0);
      validWorld(var0);
      if (!exists(var1)) {
         throw new IOException("Snapshot fehlt oder ist unvollständig: " + var1);
      }

      Path var2 = var0.resolveSibling(".tpod-reset-stage-" + var0.getFileName() + "-" + UUID.randomUUID());
      Path var3 = transaction(var0);
      noLink(var3.getParent());
      Files.createDirectories(var3.getParent());
      Properties var4 = properties(var3);
      Path var5 = var3.getParent().resolve("before-" + UUID.randomUUID());
      boolean var6 = false;

      try {
         Properties var7 = properties(var1.resolve("manifest.properties"));
         copyTree(var1.resolve("content"), var2, var7);
         validWorld(var2);
         ArrayList var8 = new ArrayList();
         List var9 = children(var2);

         for (Path var10 : children(var0)) {
            if (!KEEP.contains(var10.getFileName().toString())) {
               noLink(var10);
               var8.add(var10);
            }
         }

         Files.createDirectories(var5);
         Properties var20 = new Properties();
         var20.setProperty("state", "pending");
         var20.setProperty("backup", var5.getFileName().toString());
         var20.setProperty("original.count", String.valueOf(var8.size()));
         var20.setProperty("incoming.count", String.valueOf(var9.size()));

         for (int var21 = 0; var21 < var8.size(); var21++) {
            var20.setProperty("original." + var21, ((Path)var8.get(var21)).getFileName().toString());
         }

         for (int var22 = 0; var22 < var9.size(); var22++) {
            var20.setProperty("incoming." + var22, ((Path)var9.get(var22)).getFileName().toString());
         }

         properties(var3, var20);
         var6 = true;

         try {
            for (Path var23 : var8) {
               move(var23, var5.resolve(var23.getFileName()));
            }

            for (Path var24 : var9) {
               move(var24, var0.resolve(var24.getFileName()));
            }

            var20.setProperty("state", "committed");
            properties(var3, var20);
         } catch (IOException var18) {
            try {
               recover(var0, properties(var3), var3);
            } catch (IOException var17) {
               var18.addSuppressed(var17);
            }

            throw var18;
         }

         String var25 = var4.getProperty("backup");
         if (var25 != null && !var25.equals(var5.getFileName().toString())) {
            deleteTree(safeChild(var3.getParent(), var25));
         }
      } finally {
         deleteTree(var2);
         if (!var6) {
            deleteTree(var5);
         }
      }
   }

   interface MoveHook {
      void before(Path var1, Path var2) throws IOException;
   }
}
