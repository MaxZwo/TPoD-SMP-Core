package de.maxzwo.tpodcore;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.logging.Logger;

public final class SnapshotCleanup563 {
   public static void retired(Path var0) {
      IOException var1 = null;

      for (int var2 = 0; var2 < 3; var2++) {
         try {
            delete(var0);
            return;
         } catch (IOException var4) {
            var1 = var4;
         }
      }

      Logger.getLogger("TPoD-Core")
         .warning(
            "Neue Welt-Sicherung ist gültig. Alte Sicherung konnte nicht vollständig aufgeräumt werden und bleibt erhalten: "
               + var0
               + " ("
               + var1.getClass().getSimpleName()
               + ")"
         );
   }

   static void delete(Path var0) throws IOException {
      if (Files.exists(var0, LinkOption.NOFOLLOW_LINKS)) {
         Files.walkFileTree(var0, new SimpleFileVisitor<Path>() {
            public FileVisitResult visitFile(Path var1, BasicFileAttributes var2) throws IOException {
               Files.deleteIfExists(var1);
               return FileVisitResult.CONTINUE;
            }

            public FileVisitResult visitFileFailed(Path var1, IOException var2) throws IOException {
               if (var2 instanceof NoSuchFileException) {
                  return FileVisitResult.CONTINUE;
               } else {
                  throw var2;
               }
            }

            public FileVisitResult postVisitDirectory(Path var1, IOException var2) throws IOException {
               if (var2 != null) {
                  throw var2;
               }

               Files.deleteIfExists(var1);
               return FileVisitResult.CONTINUE;
            }
         });
      }
   }
}
