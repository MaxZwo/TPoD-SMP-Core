package integration;

import java.lang.reflect.*;
import org.bukkit.configuration.file.YamlConfiguration;

// The 1.0.47 mannequin renderer reads displayName from this configuration.
// Keep the original value across crashes; restore only fields we still own.
final class NpcLabel {
    static void apply() { update(true); }
    static void restore() { update(false); }
    static void update(boolean enable) {
        try {
            Class<?> type=Class.forName("de.maxzwo.tpodsmp.NpcMannequins654",false,Scope.core.getClass().getClassLoader());
            Method copy=type.getDeclaredMethod("copy");
            Method save=type.getDeclaredMethod("save",YamlConfiguration.class);
            copy.setAccessible(true); save.setAccessible(true);
            var cfg=(YamlConfiguration)copy.invoke(null);
            var all=cfg.getConfigurationSection("npcs");
            if(all==null)return;
            var state=Scope.plugin.getConfig();
            boolean changed=false;
            for(String id:all.getKeys(false)) {
                var node=all.getConfigurationSection(id);
                String name=node.getString("name","").replaceAll("(?i)[&§][0-9a-fklmnor]|[ _-]","").toLowerCase(java.util.Locale.ROOT);
                String key="tpod-npc."+id;
                if(enable && (name.equals("survival")||name.equals("survivalsmp"))) {
                    if(!state.contains(key)) {
                        state.set(key+".present",node.contains("displayName"));
                        state.set(key+".original",node.getString("displayName"));
                        Scope.plugin.saveConfig();
                    }
                    if(!state.contains(key+".handSaved")){
                        state.set(key+".handSaved",true);
                        state.set(key+".hand",node.get("equipment.MAINHAND"));
                        Scope.plugin.saveConfig();
                    }
                    var stone=dev.duckiee2.Managers.Effects.createEnder();
                    stone.editMeta(meta->meta.setItemModel(new org.bukkit.NamespacedKey("tpod","infuse_npc_ender")));
                    node.set("equipment.MAINHAND",stone);
                    node.set("displayName","&d&lInfuse"); changed=true;
                } else if(!enable && state.contains(key)) {
                    var held=node.getItemStack("equipment.MAINHAND");
                    if(state.getBoolean(key+".handSaved") && held!=null && held.hasItemMeta()
                        && new org.bukkit.NamespacedKey("tpod","infuse_npc_ender").equals(held.getItemMeta().getItemModel()))
                        node.set("equipment.MAINHAND",state.get(key+".hand"));
                    if("&d&lInfuse".equals(node.getString("displayName")))node.set("displayName",state.getString(key+".original"));
                    changed=true;
                }
            }
            if(changed)save.invoke(null,cfg);
            if(!enable){state.set("tpod-npc",null);Scope.plugin.saveConfig();}
        }catch(Exception e){Scope.plugin.getLogger().log(java.util.logging.Level.WARNING,"Infuse-NPC konnte nicht aktualisiert werden",e);}
    }
}

