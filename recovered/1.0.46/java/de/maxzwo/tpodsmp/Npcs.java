package de.maxzwo.tpodsmp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.command.CommandSender;

final class Npcs {
   static void install(SmpCore var0) {
      NpcMannequins654.install(var0);
   }

   static void close() {
      if (NpcMannequins654.plugin != null) {
         NpcMannequins654.close();
      }
   }

   static void command(CommandSender var0, String[] var1) {
      NpcMannequins654.command(var0, var1);
   }

   static List<String> complete(String[] var0) {
      return List.of("list", "status", "importfancy", "reload", "create", "move", "name", "skin", "action", "delete");
   }

   static Object call(Object var0, String var1, Object... var2) throws Exception {
      for (Method var6 : var0.getClass().getMethods()) {
         if (var6.getName().equals(var1) && var6.getParameterCount() == var2.length) {
            try {
               return var6.invoke(var0, var2);
            } catch (IllegalArgumentException var8) {
            }
         }
      }

      throw new NoSuchMethodException(var1);
   }

   static String[] cached(Path var0, String var1) {
      Path var2 = var0.resolve(".data/skins");
      if (!Files.isDirectory(var2)) {
         return null;
      }

      try (Stream var3 = Files.walk(var2)) {
         for (Path var5 : var3.filter(var0x -> var0x.getFileName().toString().endsWith(".json")).toList()) {
            try {
               JsonObject var6 = JsonParser.parseString(Files.readString(var5)).getAsJsonObject().getAsJsonObject("skinData");
               if (var6 != null && var1.equals(var6.get("identifier").getAsString())) {
                  return new String[]{var6.get("textureValue").getAsString(), var6.get("textureSignature").getAsString()};
               }
            } catch (Exception var9) {
            }
         }
      } catch (Exception var11) {
      }

      return null;
   }
}
