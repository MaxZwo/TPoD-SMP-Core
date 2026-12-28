package de.maxzwo.tpodsmp;

import java.nio.file.*;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.profile.PlayerTextures;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;

/** One-time migration of the existing Discord and Coming_Soon mannequins. */
final class SmpNpc27 {
    static final String DISCORD_ID="0a6ff9a6-720e-4fac-a611-b270de3d0f60";
    static final String PVP_ID="d0f2581f-6afc-4873-9f36-c0b8547dfac5";
    static final String BODY="tpod:entity/player/discord";
    static final String SKIN_KEY="skin.resource-body27";
    static final String MARKER="npc-polish27";
    static ResolvableProfile customProfile(ConfigurationSection d){
        // Only the explicit, locally packaged texture is handled. Other profiles follow the original path.
        if(d==null)return null;String texture=d.getString(SKIN_KEY,"");if(!Set.of(BODY,"tpod:entity/player/survival","tpod:entity/player/pvp","tpod:entity/player/bauwelt").contains(texture))return null;
        return ResolvableProfile.resolvableProfile()
            .skinPatch(patch->patch.body(Key.key(texture)).model("SLIM".equalsIgnoreCase(d.getString("skin.variant","SLIM"))?PlayerTextures.SkinModel.SLIM:PlayerTextures.SkinModel.CLASSIC))
            .build();
    }
    static ItemStack sword(){
        ItemStack item=new ItemStack(Material.DIAMOND_SWORD);
        item.addEnchantment(Enchantment.SHARPNESS,1);
        var meta=item.getItemMeta();
        meta.setEnchantmentGlintOverride(true);item.setItemMeta(meta);
        return item;
    }
    static ConfigurationSection target(YamlConfiguration config,String id,String name){
        var all=config.getConfigurationSection("npcs");if(all==null)return null;
        var exact=all.getConfigurationSection(id);
        if(exact!=null&&name.equalsIgnoreCase(exact.getString("name","")))return exact;
        ConfigurationSection match=null;
        for(String key:all.getKeys(false)){
            var node=all.getConfigurationSection(key);
            if(node!=null&&name.equalsIgnoreCase(node.getString("name",""))){
                if(match!=null)return null;match=node;
            }
        }
        return match;
    }
    static boolean migrate(YamlConfiguration cfg){
        boolean changed=false;
        if(!cfg.getBoolean(MARKER+".discord")){
            var discord=target(cfg,DISCORD_ID,"Discord");
            if(discord!=null){
                // Keep all user-defined position, equipment, and click actions; disable mirroring for the custom body.
                discord.set("skin.mirrorSkin",false);discord.set("mirrorSkin",null);
                discord.set("skin.variant","SLIM");discord.set(SKIN_KEY,BODY);
                cfg.set(MARKER+".discord",true);changed=true;
            }
        }
        if(!cfg.getBoolean(MARKER+".pvp")){
            var coming=target(cfg,PVP_ID,"Coming_Soon");
            if(coming!=null&&target(cfg,PVP_ID,"PvP")==null){
                coming.set("name","PvP");coming.set("displayName","&4&lPvP");
                coming.set("equipment.MAINHAND",sword());
                cfg.set(MARKER+".pvp",true);changed=true;
            }
        }
        return changed;
    }
    static void install(SmpCore core){
        if(NpcMannequins654.config==null){core.getLogger().warning("NPC-Update 1.0.27: NPC-Konfiguration nicht bereit.");return;}
        try{
            var cfg=NpcMannequins654.copy();
            if(migrate(cfg)){
                Path backup=NpcMannequins654.path.resolveSibling("mannequins.yml.before-1.0.27.bak");
                if(Files.exists(NpcMannequins654.path)&&!Files.exists(backup))Files.copy(NpcMannequins654.path,backup);
                NpcMannequins654.save(cfg);
                core.getLogger().info("SMP-NPCs 1.0.27: Discord-Skin (Ressourcenpaket 1.7) und PvP-Ausrüstung übernommen.");
            }
            if(!cfg.getBoolean(MARKER+".discord")||!cfg.getBoolean(MARKER+".pvp"))
                core.getLogger().warning("NPC-Update 1.0.27: Discord oder Coming_Soon nicht eindeutig gefunden. Bestehende NPCs bleiben erhalten.");
        }catch(Exception e){core.getLogger().log(java.util.logging.Level.WARNING,"SMP-NPC-Update konnte nicht übernommen werden.",e);}
    }

    static void install33(SmpCore core){
        try{
            var cfg=NpcMannequins654.copy();var all=cfg.getConfigurationSection("npcs");if(all==null)return;
            boolean changed=false;
            for(String key:all.getKeys(false)){var n=all.getConfigurationSection(key);if(n==null)continue;
                String name=n.getString("name","").toLowerCase(Locale.ROOT),body=switch(name){
                    case "survival","survival smp"->"survival";
                    case "pvp"->"pvp";
                    case "bau-server","bauwelt","bauhelfer"->"bauwelt";
                    default->null;
                };
                String world=n.getString("location.world","");
                boolean lobby=world.equalsIgnoreCase(core.getConfig().getString("worlds.lobby","Lobby"));
                boolean builder=BuildToolNpc120.ID.equals(key)||name.replace("-","").replace(" ","").matches("bauwelt|bauserver|bauhelfer");
                if(builder && !cfg.getBoolean("npc-builder53."+key)){
                    n.set("skin.variant","CLASSIC");n.set(SKIN_KEY,"tpod:entity/player/bauwelt");
                    n.set("skin.mirrorSkin",false);n.set("mirrorSkin",null);
                    if(lobby){
                        var axe=BuildToolNpc120.TOOLS.stream().filter(t->t.id().equals("creative_axe")).findFirst().orElseThrow();
                        n.set("equipment.MAINHAND",BuildTools121.original(axe));
                    }
                    cfg.set("npc-builder53."+key,true);changed=true;
                }
                if(body==null||cfg.getBoolean("npc-polish33."+key))continue;
                n.set("skin.variant",body.equals("pvp")?"SLIM":"CLASSIC");n.set(SKIN_KEY,"tpod:entity/player/"+body);
                n.set("skin.mirrorSkin",body.equals("survival"));n.set("mirrorSkin",null);
                cfg.set("npc-polish33."+key,true);changed=true;
            }
            if(changed){Path original=NpcMannequins654.path,backup=original.resolveSibling("mannequins.yml.before-1.0.33.bak");
              if(Files.isRegularFile(original)&&!Files.exists(backup))Files.copy(original,backup);
              NpcMannequins654.save(cfg);}
        }catch(Exception e){core.getLogger().log(java.util.logging.Level.WARNING,"SMP NPC-Skins konnten nicht aktualisiert werden.",e);}
    }
}

