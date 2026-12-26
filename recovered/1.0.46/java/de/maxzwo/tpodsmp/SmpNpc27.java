package de.maxzwo.tpodsmp;

import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.profile.PlayerTextures.SkinModel;

final class SmpNpc27 {
   static final String DISCORD_ID = "0a6ff9a6-720e-4fac-a611-b270de3d0f60";
   static final String PVP_ID = "d0f2581f-6afc-4873-9f36-c0b8547dfac5";
   static final String BODY = "tpod:entity/player/discord";
   static final String SKIN_KEY = "skin.resource-body27";
   static final String MARKER = "npc-polish27";

   static ResolvableProfile customProfile(ConfigurationSection d) {
      if (d == null) {
         return null;
      }

      String texture = d.getString("skin.resource-body27", "");
      return !Set.of("tpod:entity/player/discord", "tpod:entity/player/survival", "tpod:entity/player/pvp", "tpod:entity/player/bauwelt").contains(texture)
         ? null
         : (ResolvableProfile)ResolvableProfile.resolvableProfile()
            .skinPatch(
               patch -> patch.body(Key.key(texture)).model("SLIM".equalsIgnoreCase(d.getString("skin.variant", "SLIM")) ? SkinModel.SLIM : SkinModel.CLASSIC)
            )
            .build();
   }

   static ItemStack sword() {
      ItemStack item = new ItemStack(Material.DIAMOND_SWORD);
      item.addEnchantment(Enchantment.SHARPNESS, 1);
      ItemMeta meta = item.getItemMeta();
      meta.setEnchantmentGlintOverride(true);
      item.setItemMeta(meta);
      return item;
   }

   static ConfigurationSection target(YamlConfiguration config, String id, String name) {
      ConfigurationSection all = config.getConfigurationSection("npcs");
      if (all == null) {
         return null;
      }

      ConfigurationSection exact = all.getConfigurationSection(id);
      if (exact != null && name.equalsIgnoreCase(exact.getString("name", ""))) {
         return exact;
      }

      ConfigurationSection match = null;

      for (String key : all.getKeys(false)) {
         ConfigurationSection node = all.getConfigurationSection(key);
         if (node != null && name.equalsIgnoreCase(node.getString("name", ""))) {
            if (match != null) {
               return null;
            }

            match = node;
         }
      }

      return match;
   }

   static boolean migrate(YamlConfiguration cfg) {
      boolean changed = false;
      if (!cfg.getBoolean("npc-polish27.discord")) {
         ConfigurationSection discord = target(cfg, "0a6ff9a6-720e-4fac-a611-b270de3d0f60", "Discord");
         if (discord != null) {
            discord.set("skin.mirrorSkin", false);
            discord.set("mirrorSkin", null);
            discord.set("skin.variant", "SLIM");
            discord.set("skin.resource-body27", "tpod:entity/player/discord");
            cfg.set("npc-polish27.discord", true);
            changed = true;
         }
      }

      if (!cfg.getBoolean("npc-polish27.pvp")) {
         ConfigurationSection coming = target(cfg, "d0f2581f-6afc-4873-9f36-c0b8547dfac5", "Coming_Soon");
         if (coming != null && target(cfg, "d0f2581f-6afc-4873-9f36-c0b8547dfac5", "PvP") == null) {
            coming.set("name", "PvP");
            coming.set("displayName", "&4&lPvP");
            coming.set("equipment.MAINHAND", sword());
            cfg.set("npc-polish27.pvp", true);
            changed = true;
         }
      }

      return changed;
   }

   static void install(SmpCore core) {
      if (NpcMannequins654.config == null) {
         core.getLogger().warning("NPC-Update 1.0.27: NPC-Konfiguration nicht bereit.");
      } else {
         try {
            YamlConfiguration cfg = NpcMannequins654.copy();
            if (migrate(cfg)) {
               Path backup = NpcMannequins654.path.resolveSibling("mannequins.yml.before-1.0.27.bak");
               if (Files.exists(NpcMannequins654.path) && !Files.exists(backup)) {
                  Files.copy(NpcMannequins654.path, backup);
               }

               NpcMannequins654.save(cfg);
               core.getLogger().info("SMP-NPCs 1.0.27: Discord-Skin (Ressourcenpaket 1.7) und PvP-Ausrüstung übernommen.");
            }

            if (!cfg.getBoolean("npc-polish27.discord") || !cfg.getBoolean("npc-polish27.pvp")) {
               core.getLogger().warning("NPC-Update 1.0.27: Discord oder Coming_Soon nicht eindeutig gefunden. Bestehende NPCs bleiben erhalten.");
            }
         } catch (Exception e) {
            core.getLogger().log(Level.WARNING, "SMP-NPC-Update konnte nicht übernommen werden.", e);
         }
      }
   }

   static void install33(SmpCore core) {
      try {
         YamlConfiguration cfg = NpcMannequins654.copy();
         ConfigurationSection all = cfg.getConfigurationSection("npcs");
         if (all == null) {
            return;
         }

         boolean changed = false;

         for (String key : all.getKeys(false)) {
            ConfigurationSection n = all.getConfigurationSection(key);
            if (n != null) {
               String name = n.getString("name", "").toLowerCase(Locale.ROOT);

               String body = switch (name) {
                  case "survival", "survival smp" -> "survival";
                  case "pvp" -> "pvp";
                  case "bau-server", "bauwelt", "bauhelfer" -> "bauwelt";
                  default -> null;
               };
               if (body != null && !cfg.getBoolean("npc-polish33." + key)) {
                  n.set("skin.variant", body.equals("pvp") ? "SLIM" : "CLASSIC");
                  n.set("skin.resource-body27", "tpod:entity/player/" + body);
                  n.set("skin.mirrorSkin", body.equals("survival"));
                  n.set("mirrorSkin", null);
                  cfg.set("npc-polish33." + key, true);
                  changed = true;
               }
            }
         }

         if (changed) {
            Path original = NpcMannequins654.path;
            Path backup = original.resolveSibling("mannequins.yml.before-1.0.33.bak");
            if (Files.isRegularFile(original) && !Files.exists(backup)) {
               Files.copy(original, backup);
            }

            NpcMannequins654.save(cfg);
         }
      } catch (Exception e) {
         core.getLogger().log(Level.WARNING, "SMP NPC-Skins konnten nicht aktualisiert werden.", e);
      }
   }
}
