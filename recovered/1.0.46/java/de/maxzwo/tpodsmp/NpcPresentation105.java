package de.maxzwo.tpodsmp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.TextDisplay.TextAlignment;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

final class NpcPresentation105 {
   static final int RANGE = 64;
   static final NamespacedKey KEY = new NamespacedKey("tpodsmp", "fancy-label105");
   static final Map<String, NpcPresentation105.FancyLabel> fancyLabels = new HashMap<>();
   static boolean warned;

   static String name(String var0, String var1) {
      return switch (var0.toLowerCase(Locale.ROOT)) {
         case "survival" -> "&2&lSurvival SMP";
         case "bau-server" -> "&9&lBauwelt";
         case "discord" -> "&b&lDiscord";
         case "coming_soon" -> "&7&lComing Soon";
         default -> var1;
      };
   }

   static boolean original(String var0) {
      return Set.of("survival", "bau-server", "discord", "coming_soon").contains(var0.toLowerCase(Locale.ROOT));
   }

   static boolean clickable(ConfigurationSection var0) {
      ConfigurationSection var1 = var0.getConfigurationSection("actions");
      if (var1 == null) {
         return false;
      }

      for (String var3 : List.of("RIGHT_CLICK", "ANY_CLICK")) {
         ConfigurationSection var4 = var1.getConfigurationSection(var3);
         if (var4 != null && !var4.getKeys(false).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   static void prepare(ConfigurationSection var0) {
      String var1 = var0.getString("name", "");
      if (original(var1)) {
         var0.set("displayName", name(var1, var0.getString("displayName", var1)));
         double var2 = var0.getDouble("visibility_distance", -1.0);
         if (var2 != 0.0) {
            var0.set("visibility_distance", Math.max(var2, 64.0));
         }
      }
   }

   static boolean apply(YamlConfiguration var0) {
      if (var0.getInt("npc-presentation-version", 0) >= 105) {
         return false;
      }

      ConfigurationSection var1 = var0.getConfigurationSection("npcs");
      if (var1 != null) {
         for (String var3 : var1.getKeys(false)) {
            ConfigurationSection var4 = var1.getConfigurationSection(var3);
            if (var4 != null) {
               prepare(var4);
            }
         }
      }

      var0.set("npc-presentation-version", 105);
      return true;
   }

   static void tick(SmpCore var0) {
      Plugin var1 = Bukkit.getPluginManager().getPlugin("FancyNpcs");
      if (var1 != null && var1.isEnabled()) {
         if (!var0.getConfig().getBoolean("npcs.fancy-presentation", true)) {
            clear(true);
         } else {
            HashSet var2 = new HashSet();

            try {
               Object var3 = Npcs.call(var1, "getNpcManager");

               for (Object var5 : (Collection)Npcs.call(var3, "getAllNpcs")) {
                  Object var6 = Npcs.call(var5, "getData");
                  String var7 = String.valueOf(Npcs.call(var6, "getName"));
                  if (original(var7) && Boolean.TRUE.equals(Npcs.call(var6, "isSpawnEntity"))) {
                     int var8 = ((Number)Npcs.call(var6, "getVisibilityDistance")).intValue();
                     if (var8 != 0) {
                        if (var8 < 64) {
                           Npcs.call(var6, "setVisibilityDistance", 64);
                        }

                        String var9 = String.valueOf(Npcs.call(var6, "getId"));
                        var2.add(var9);
                        Location var10 = (Location)Npcs.call(var6, "getLocation");
                        if (var10 != null && var10.getWorld() != null && var10.getWorld().isChunkLoaded(var10.getBlockX() >> 4, var10.getBlockZ() >> 4)) {
                           ArrayList var11 = new ArrayList();

                           for (Player var13 : var10.getWorld().getPlayers()) {
                              if (var13.getLocation().distanceSquared(var10) <= Math.pow(Math.max(var8, 64), 2.0)
                                 && Boolean.TRUE.equals(Npcs.call(var5, "isShownFor", var13))) {
                                 var11.add(var13);
                              }
                           }

                           if (var11.isEmpty()) {
                              remove(var9, true);
                           } else {
                              NpcPresentation105.FancyLabel var22 = fancyLabels.get(var9);
                              if (var22 != null && (!var22.label.isValid() || var22.npc != var5)) {
                                 remove(var9, true);
                                 var22 = null;
                              }

                              if (var22 == null) {
                                 Path var23 = var1.getDataFolder().toPath().resolve("npcs.yml");
                                 Path var14 = var0.dir().resolve("fancynpcs-before-presentation105.yml");
                                 if (Files.isRegularFile(var23) && !Files.exists(var14)) {
                                    Files.copy(var23, var14);
                                 }

                                 String var15 = String.valueOf(Npcs.call(var6, "getDisplayName"));
                                 if (var15.equals("<empty>")) {
                                    var15 = name(var7, var7);
                                 }

                                 float var16 = ((Number)Npcs.call(var6, "getScale")).floatValue();
                                 Location var17 = var10.clone().add(0.0, 1.8 * var16 + 0.28, 0.0);
                                 TextDisplay var18 = (TextDisplay)var10.getWorld().spawn(var17, TextDisplay.class, var1x -> {
                                    var1x.setPersistent(false);
                                    var1x.setVisibleByDefault(false);
                                    var1x.setInvulnerable(true);
                                    var1x.setGravity(false);
                                    var1x.setBillboard(Billboard.CENTER);
                                    var1x.setAlignment(TextAlignment.CENTER);
                                    var1x.setLineWidth(2048);
                                    var1x.setShadowed(true);
                                    var1x.setDefaultBackground(false);
                                    var1x.setBackgroundColor(Color.fromARGB(0));
                                    var1x.setViewRange(4.0F);
                                    var1x.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, var9);
                                 });
                                 if (!var18.isValid()) {
                                    var18.remove();
                                    continue;
                                 }

                                 var22 = new NpcPresentation105.FancyLabel(var5, var6, var15, var18);
                                 fancyLabels.put(var9, var22);
                                 Npcs.call(var6, "setDisplayName", "<empty>");
                                 Npcs.call(var5, "updateForAll");
                              }

                              Component var24 = Style.text(name(var7, var7));
                              if (Npcs.call(var6, "getActions") instanceof Map var26
                                 && var26.entrySet()
                                    .stream()
                                    .anyMatch(
                                       var0x -> Set.of("RIGHT_CLICK", "ANY_CLICK").contains(String.valueOf(var0x.getKey()))
                                          && var0x.getValue() instanceof Collection var1x
                                          && !var1x.isEmpty()
                                    )) {
                                 var24 = var24.append(Component.newline()).append(NpcMenus658.hint());
                              }

                              if (!var24.equals(var22.label.text())) {
                                 var22.label.text(var24);
                              }

                              Location var27 = var10.clone().add(0.0, 1.8 * ((Number)Npcs.call(var6, "getScale")).floatValue() + 0.28, 0.0);
                              if (!var22.label.getWorld().equals(var27.getWorld()) || var22.label.getLocation().distanceSquared(var27) > 1.0E-4) {
                                 var22.label.teleport(var27);
                              }

                              for (Player var29 : Bukkit.getOnlinePlayers()) {
                                 if (var11.contains(var29)) {
                                    if (!var29.canSee(var22.label)) {
                                       var29.showEntity(var0, var22.label);
                                    }
                                 } else if (var29.canSee(var22.label)) {
                                    var29.hideEntity(var0, var22.label);
                                 }
                              }
                           }
                        }
                     }
                  }
               }

               for (String var21 : new ArrayList<>(fancyLabels.keySet())) {
                  if (!var2.contains(var21)) {
                     remove(var21, true);
                  }
               }
            } catch (Exception | LinkageError var19) {
               clear(true);
               if (!warned) {
                  warned = true;
                  var0.getLogger().warning("FancyNpcs-Beschriftung konnte nicht eingerichtet werden: " + var19);
               }
            }
         }
      } else {
         clear(false);
      }
   }

   static void remove(String var0, boolean var1) {
      NpcPresentation105.FancyLabel var2 = fancyLabels.remove(var0);
      if (var2 != null) {
         try {
            if (var1 && "<empty>".equals(Npcs.call(var2.data, "getDisplayName"))) {
               Npcs.call(var2.data, "setDisplayName", var2.originalName);
               Npcs.call(var2.npc, "updateForAll");
            }
         } catch (Exception var4) {
         }

         var2.label.remove();
      }
   }

   static void clear(boolean var0) {
      for (String var2 : new ArrayList<>(fancyLabels.keySet())) {
         remove(var2, var0);
      }
   }

   record FancyLabel(Object npc, Object data, String originalName, TextDisplay label) {
   }
}
