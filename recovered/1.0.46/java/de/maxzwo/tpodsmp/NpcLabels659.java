package de.maxzwo.tpodsmp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.TextDisplay.TextAlignment;
import org.bukkit.persistence.PersistentDataType;

final class NpcLabels659 {
   static final NamespacedKey KEY = new NamespacedKey("tpodsmp", "npc-label659");
   static final Map<UUID, TextDisplay> labels = new HashMap<>();
   static final Map<UUID, Long> retry = new HashMap<>();

   static Component content(Mannequin var0) {
      String var1 = NpcMannequins654.id(var0);
      ConfigurationSection var2 = NpcMannequins654.node(var1);
      Object var3 = var2 == null ? Component.empty() : NpcMenus658.name(var2, var1, NpcMannequins654.labelFrame);
      return (Component)(var2 != null && NpcPresentation105.clickable(var2) ? var3.append(Component.newline()).append(NpcMenus658.hint()) : var3);
   }

   static TextDisplay sync(Mannequin var0) {
      UUID var1 = var0.getUniqueId();
      TextDisplay var2 = labels.get(var1);
      if (!var0.isValid()) {
         remove(var1);
         return null;
      }

      if (var2 == null || !var2.isValid()) {
         if (System.currentTimeMillis() < retry.getOrDefault(var1, 0L)) {
            return null;
         }

         var2 = (TextDisplay)var0.getWorld().spawn(var0.getLocation().add(0.0, var0.getHeight() + 0.28, 0.0), TextDisplay.class, var2x -> {
            var2x.setPersistent(false);
            var2x.setVisibleByDefault(false);
            var2x.setInvulnerable(true);
            var2x.setGravity(false);
            var2x.setSilent(true);
            var2x.setBillboard(Billboard.CENTER);
            var2x.setAlignment(TextAlignment.CENTER);
            var2x.setLineWidth(2048);
            var2x.setShadowed(true);
            var2x.setSeeThrough(false);
            var2x.setDefaultBackground(false);
            var2x.setBackgroundColor(Color.fromARGB(0));
            var2x.setViewRange(4.0F);
            var2x.setDisplayWidth(0.0F);
            var2x.setDisplayHeight(0.0F);
            var2x.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, var1.toString());
            var2x.text(content(var0));
         });
         if (!var2.isValid()) {
            var2.remove();
            retry.put(var1, System.currentTimeMillis() + 10000L);
            NpcMannequins654.plugin.getLogger().warning("NPC-Beschriftung durch Spawn-Sperre verhindert: " + NpcMannequins654.id(var0));
            return null;
         }

         labels.put(var1, var2);
         retry.remove(var1);
      }

      Component var3 = content(var0);
      if (!var3.equals(var2.text())) {
         var2.text(var3);
      }

      Location var4 = var0.getLocation().add(0.0, var0.getHeight() + 0.28, 0.0);
      if (var2.getWorld() != var4.getWorld() || var2.getLocation().distanceSquared(var4) > 1.0E-4) {
         var2.teleport(var4);
      }

      var0.customName(null);
      var0.setCustomNameVisible(false);
      var0.setDescription(null);
      return var2;
   }

   static void visibility(Player var0, Mannequin var1, boolean var2) {
      TextDisplay var3 = labels.get(var1.getUniqueId());
      if (var2) {
         if (!var0.canSee(var1)) {
            var0.showEntity(NpcMannequins654.plugin, var1);
         }

         if (var3 != null && var3.isValid() && !var0.canSee(var3)) {
            var0.showEntity(NpcMannequins654.plugin, var3);
         }
      } else {
         if (var0.canSee(var1)) {
            var0.hideEntity(NpcMannequins654.plugin, var1);
         }

         if (var3 != null && var0.canSee(var3)) {
            var0.hideEntity(NpcMannequins654.plugin, var3);
         }
      }
   }

   static void remove(UUID var0) {
      TextDisplay var1 = labels.remove(var0);
      retry.remove(var0);
      if (var1 != null) {
         var1.remove();
      }
   }

   static void clear() {
      for (TextDisplay var1 : labels.values()) {
         var1.remove();
      }

      labels.clear();
      retry.clear();

      for (World var5 : Bukkit.getWorlds()) {
         for (Entity var3 : var5.getEntities()) {
            if (var3 instanceof TextDisplay && var3.getPersistentDataContainer().has(KEY, PersistentDataType.STRING)) {
               var3.remove();
            }
         }
      }
   }

   static void migrate(Path var0, YamlConfiguration var1) throws Exception {
      if (var1.getInt("npc-timing-version", 0) < 659) {
         YamlConfiguration var2 = new YamlConfiguration();
         var2.loadFromString(var1.saveToString());
         ConfigurationSection var3 = var2.getConfigurationSection("npcs");
         if (var3 != null) {
            for (String var5 : var3.getKeys(false)) {
               ConfigurationSection var6 = var3.getConfigurationSection(var5);
               var6.set("interactionCooldown", 0);
               ConfigurationSection var7 = var6.getConfigurationSection("actions");
               if (var7 != null) {
                  for (String var9 : var7.getKeys(false)) {
                     ConfigurationSection var10 = var7.getConfigurationSection(var9);
                     if (var10 != null) {
                        for (String var12 : var10.getKeys(false)) {
                           if (var10.getString(var12 + ".action", "").equals("wait")) {
                              var10.set(var12 + ".value", "0");
                           }
                        }
                     }
                  }
               }
            }
         }

         var2.set("npc-timing-version", 659);
         NpcMannequins654.validate(var2);
         Path var13 = var0.resolveSibling("mannequins.yml.tpod-before659.bak");
         if (Files.isRegularFile(var0) && !Files.exists(var13)) {
            Files.copy(var0, var13);
         }

         Store.save(var2, var0);
         var1.loadFromString(var2.saveToString());
      }
   }
}
