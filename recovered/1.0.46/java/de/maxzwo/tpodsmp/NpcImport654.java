package de.maxzwo.tpodsmp;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

final class NpcImport654 {
   static final Set<String> callbacks = new HashSet<>();

   static Map<String, String[]> liveSkins() {
      HashMap var0 = new HashMap();
      callbacks.clear();
      Plugin var1 = Bukkit.getPluginManager().getPlugin("FancyNpcs");
      if (var1 != null && var1.isEnabled()) {
         try {
            Object var2 = Npcs.call(var1, "getNpcManager");

            for (Object var4 : (Collection)Npcs.call(var2, "getAllNpcs")) {
               Object var5 = Npcs.call(var4, "getData");
               String var6 = Npcs.call(var5, "getId").toString();
               if (Npcs.call(var5, "getOnClick") != null) {
                  callbacks.add(var6);
               }

               Object var7 = Npcs.call(var5, "getSkinData");
               if (var7 != null) {
                  Object var8 = Npcs.call(var7, "getTextureValue");
                  Object var9 = Npcs.call(var7, "getTextureSignature");
                  if (var8 != null && !var8.toString().isBlank()) {
                     var0.put(var6, new String[]{var8.toString(), var9 == null ? "" : var9.toString()});
                  }
               }
            }
         } catch (Exception var10) {
            if (NpcMannequins654.plugin != null) {
               NpcMannequins654.plugin.getLogger().warning("FancyNpcs-Skinwerte noch nicht vollständig verfügbar; gespeicherte Werte werden geprüft.");
            }
         }

         return var0;
      } else {
         return var0;
      }
   }

   static boolean identity(String var0) {
      return var0.matches("[A-Za-z0-9_]{1,16}") || var0.matches("(?i)[a-f0-9]{32}") || var0.matches("(?i)[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}");
   }

   static boolean texture(String var0) {
      try {
         JsonElement var1 = JsonParser.parseString(new String(Base64.getDecoder().decode(var0), StandardCharsets.UTF_8));
         URI var2 = new URI(var1.getAsJsonObject().getAsJsonObject("textures").getAsJsonObject("SKIN").get("url").getAsString());
         return ("http".equalsIgnoreCase(var2.getScheme()) || "https".equalsIgnoreCase(var2.getScheme()))
            && "textures.minecraft.net".equalsIgnoreCase(var2.getHost())
            && var2.getUserInfo() == null
            && var2.getPort() == -1
            && var2.getQuery() == null
            && var2.getFragment() == null
            && var2.getRawPath() != null
            && var2.getRawPath().startsWith("/texture/")
            && var2.getRawPath().length() > 9;
      } catch (Exception var3) {
         return false;
      }
   }

   static void copy(ConfigurationSection var0, ConfigurationSection var1) {
      for (String var3 : var0.getKeys(false)) {
         Object var4 = var0.get(var3);
         if (var4 instanceof ConfigurationSection var5) {
            copy(var5, var1.createSection(var3));
         } else {
            var1.set(var3, var4 instanceof ItemStack var6 ? var6.clone() : var4);
         }
      }
   }

   static NpcImport654.Plan plan(YamlConfiguration var0, Path var1, Map<String, String[]> var2) throws Exception {
      return plan(var0, var1, var2, true);
   }

   static NpcImport654.Plan plan(YamlConfiguration var0, Path var1, Map<String, String[]> var2, boolean var3) throws Exception {
      return plan(var0, var1, var2, var3, false);
   }

   static NpcImport654.Plan plan(YamlConfiguration var0, Path var1, Map<String, String[]> var2, boolean var3, boolean var4) throws Exception {
      YamlConfiguration var5 = new YamlConfiguration();
      var5.set("enabled", true);
      var5.set("format", 654);
      ArrayList var6 = new ArrayList();
      ConfigurationSection var7 = var0.getConfigurationSection("npcs");
      if (var7 == null) {
         return new NpcImport654.Plan(var5, List.of("Keine NPCs in der Quelldatei gefunden."), 0);
      }

      int var8 = 0;
      HashSet var9 = new HashSet();
      YamlConfiguration var10 = YamlConfiguration.loadConfiguration(var1.resolve("config.yml").toFile());

      for (String var12 : var7.getKeys(false)) {
         ConfigurationSection var13 = var7.getConfigurationSection(var12);
         if (var13 != null) {
            var8++;
            String var14 = var13.getString("name", var12);
            ConfigurationSection var15 = var5.createSection("npcs." + var12);
            copy(var13, var15);
            if (!var9.add(var14.toLowerCase(Locale.ROOT))) {
               var6.add(var14 + ": doppelter Name");
            }

            if (!Set.of("PLAYER", "MANNEQUIN").contains(var13.getString("type", "PLAYER").toUpperCase(Locale.ROOT))) {
               var6.add(var14 + ": nur Spieler-NPCs können übernommen werden");
            }

            if (var13.getBoolean("showInTab")) {
               var6.add(var14 + ": Tablisteneintrag wird von Mannequins nicht unterstützt");
            }

            boolean var16 = var13.getBoolean("skin.mirrorSkin") || var13.getBoolean("mirrorSkin");
            var15.set("skin.mirrorSkin", var16);
            String var17 = var13.getString("visibility", "ALL");
            if (!Set.of("ALL", "PERMISSION_REQUIRED").contains(var17)) {
               var6.add(var14 + ": Sichtbarkeit wird nicht unterstützt: " + var17);
            }

            String var18 = var13.getString("displayName", var14);
            if (var18.contains("{player}") || var18.matches(".*%[^%]+%.*")) {
               var6.add(var14 + ": spielerabhängiger Anzeigename muss zuerst aufgelöst werden");
            }

            String var19 = var13.getString("location.world", "");
            if (var19.isBlank() || var3 && NpcMannequins654.resolveWorld(var19) == null) {
               var6.add(var14 + ": Welt ist nicht geladen: " + var19);
            }

            for (String var21 : List.of("x", "y", "z", "yaw", "pitch")) {
               if (!Double.isFinite(var13.getDouble("location." + var21, 0.0))) {
                  var6.add(var14 + ": ungültige Koordinate " + var21);
               }
            }

            double var48 = var13.getDouble("scale", 1.0);
            double var22 = var13.getDouble("interactionCooldown", 0.0);
            double var24 = var13.getDouble("turnToPlayerDistance", -1.0);
            double var26 = var13.getDouble("visibility_distance", -1.0);
            if (var24 == -1.0) {
               var24 = var10.getDouble("turn_to_player_distance", 5.0);
            }

            if (var26 == -1.0) {
               var26 = var10.getDouble("visibility_distance", 20.0);
            }

            if (!Double.isFinite(var48)
               || var48 < 0.0625
               || var48 > 16.0
               || !Double.isFinite(var22)
               || var22 < 0.0
               || !Double.isFinite(var24)
               || var24 < 0.0
               || !Double.isFinite(var26)
               || var26 < 0.0) {
               var6.add(var14 + ": ungültige Größen-/Abstandseinstellung");
            }

            String var28 = var13.getString("attributes.pose", "STANDING").toUpperCase(Locale.ROOT);

            try {
               if (!Mannequin.validPoses().contains(Pose.valueOf(var28))) {
                  throw new IllegalArgumentException();
               }
            } catch (Exception var46) {
               var6.add(var14 + ": Pose wird nicht unterstützt: " + var28);
            }

            ConfigurationSection var29 = var13.getConfigurationSection("attributes");
            if (var29 != null) {
               for (String var31 : var29.getKeys(false)) {
                  if (!Set.of("pose", "invisible", "on_fire", "silent").contains(var31) && !Set.of("false", "").contains(String.valueOf(var29.get(var31)))) {
                     var6.add(var14 + ": unbekannte Eigenschaft: " + var31);
                  }
               }
            }

            String var49 = var13.getString("skin.value", "");
            String var50 = var13.getString("skin.signature", "");
            if (var2.containsKey(var12)) {
               var49 = ((String[])var2.get(var12))[0];
               var50 = ((String[])var2.get(var12))[1];
            }

            String var32 = var13.getString("skin.identifier", "");
            if (!var16 && var49.isBlank()) {
               String[] var33 = Npcs.cached(var1, var32);
               if (var33 != null) {
                  var49 = var33[0];
                  var50 = var33[1];
               }
            }

            if (!var16 && !var49.isBlank() && texture(var49)) {
               var15.set("skin.value", var49);
               var15.set("skin.signature", var50);
            } else if (!var16 && (!var49.isBlank() || !var32.isBlank() && !identity(var32))) {
               if (!var4) {
                  var6.add(var14 + ": benutzerdefinierter Skin ist noch nicht gespeichert oder ungültig");
               } else {
                  var15.set("skin.value", null);
                  var15.set("skin.signature", null);
               }
            }

            if (callbacks.contains(var12)) {
               var6.add(var14 + ": externe API-Klickaktion kann nicht übernommen werden");
            }

            ConfigurationSection var51 = var13.getConfigurationSection("equipment");
            if (var51 != null) {
               for (String var35 : var51.getKeys(false)) {
                  if (!Set.of("HEAD", "CHEST", "LEGS", "FEET", "MAINHAND", "OFFHAND").contains(var35)) {
                     var6.add(var14 + ": unbekannter Ausrüstungsslot: " + var35);
                  }
               }
            }

            if (var13.contains("onClick") || var13.contains("playerCommands") || var13.contains("serverCommands")) {
               var6.add(var14 + ": alte/API-Aktionen müssen zuerst umgestellt werden");
            }

            ConfigurationSection var52 = var13.getConfigurationSection("actions");
            if (var52 != null) {
               for (String var36 : var52.getKeys(false)) {
                  if (Set.of("LEFT_CLICK", "RIGHT_CLICK", "ANY_CLICK").contains(var36)) {
                     ConfigurationSection var37 = var52.getConfigurationSection(var36);
                     if (var37 != null) {
                        for (String var39 : var37.getKeys(false)) {
                           ConfigurationSection var40 = var37.getConfigurationSection(var39);
                           if (var40 != null) {
                              try {
                                 Integer.parseInt(var39);
                              } catch (Exception var45) {
                                 var6.add(var14 + ": ungültige Aktionsreihenfolge");
                              }

                              String var41 = var40.getString("action", "");
                              String var42 = var40.getString("value", "");
                              if (!Set.of(
                                    "player_command", "console_command", "message", "play_sound", "need_permission", "wait", "block_until_done", "open_menu"
                                 )
                                 .contains(var41)) {
                                 var6.add(var14 + ": Aktion wird nicht unterstützt: " + var41);
                              }

                              if (var41.equals("open_menu") && !Set.of("spawn", "lobby", "survival", "bau-welt", "discord").contains(var42)) {
                                 var6.add(var14 + ": unbekanntes NPC-Menü");
                              }

                              if (var42.indexOf(10) >= 0 || var42.indexOf(13) >= 0 || var42.indexOf(0) >= 0) {
                                 var6.add(var14 + ": mehrzeilige Aktion ist nicht erlaubt");
                              }

                              if (var41.equals("wait")) {
                                 try {
                                    long var43 = Long.parseLong(var42);
                                    if (var43 < 0L || var43 > 3600L) {
                                       throw new IllegalArgumentException();
                                    }
                                 } catch (Exception var47) {
                                    var6.add(var14 + ": ungültige Wartezeit");
                                 }
                              }
                           } else {
                              var6.add(var14 + ": ungültige Aktion");
                           }
                        }
                     } else {
                        var6.add(var14 + ": ungültige Aktionsliste");
                     }
                  } else {
                     var6.add(var14 + ": unbekannter Klicktyp: " + var36);
                  }
               }
            }

            var15.set("source", "FancyNpcs");
            var15.set("type", "MANNEQUIN");
            var15.set("attributes.pose", var28);
            var15.set("turnToPlayerDistance", var24);
            var15.set("visibility_distance", var26);
            var15.set("visibility", var17);
            NpcPresentation105.prepare(var15);
         } else {
            var6.add(var12 + ": ungültiger NPC-Eintrag");
         }
      }

      if (var8 == 0) {
         var6.add("Keine NPCs gefunden.");
      }

      return new NpcImport654.Plan(var5, var6, var8);
   }

   record Plan(YamlConfiguration config, List<String> problems, int count) {
   }
}
