package integration;

import java.nio.file.*;
import java.util.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import dev.duckiee2.Managers.Effects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.*;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;

public final class RecipeBook implements Listener, CommandExecutor {
    static Path mark(String key) {
        return Scope.plugin.getDataFolder().toPath().resolve("crafted").resolve(NamespacedKey.minecraft(key).getKey()+".lock");
    }
    static boolean claim(Player player,String key) {
        try {
            Path file=mark(key);
            Files.createDirectories(file.getParent());
            Files.createFile(file);
            return true;
        } catch(FileAlreadyExistsException ex) {
            player.sendMessage("Dieser Infuse-Effekt wurde bereits hergestellt.");
        } catch(java.io.IOException ex) {
            Scope.plugin.getLogger().log(java.util.logging.Level.SEVERE,"Herstellung konnte nicht gespeichert werden",ex);
            player.sendMessage("Herstellung momentan nicht möglich.");
        }
        return false;
    }
    public static boolean brew(boolean matches,Player p,String key) {
        if(!matches)return false;
        if(p.getInventory().firstEmpty()<0){p.sendMessage("Du brauchst einen freien Inventarplatz.");return false;}
        return claim(p,key);
    }
    private static String key(Recipe recipe) {
        if(recipe instanceof Keyed k && k.getKey().getNamespace().equals(new NamespacedKey(Scope.plugin,"recipe").getNamespace()))return k.getKey().getKey();
        return null;
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void table(CraftItemEvent e) {
        String id=key(e.getRecipe());
        if(id==null)return;
        if(!(e.getWhoClicked() instanceof Player p) || !Scope.active(p) ||
           (e.getClick()!=ClickType.LEFT && e.getClick()!=ClickType.RIGHT) || e.getAction()!=InventoryAction.PICKUP_ALL || !claim(p,id))e.setCancelled(true);
    }
    @EventHandler public void preview(PrepareItemCraftEvent e) {
        String id=key(e.getRecipe());
        if(id!=null && Files.exists(mark(id)))e.getInventory().setResult(null);
    }
    @EventHandler(ignoreCancelled=true) public void auto(org.bukkit.event.block.CrafterCraftEvent e) {
        if(key(e.getRecipe())!=null)e.setCancelled(true);
    }
    public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        if(!(sender instanceof Player p) || !Scope.command(p))return true;
        var recipes=YamlConfiguration.loadConfiguration(new java.io.File(Scope.plugin.getDataFolder(),"recipes.yml")).getConfigurationSection("recipes");
        if(recipes==null){p.sendMessage("Keine Infuse-Rezepte geladen.");return true;}
        List<ActionButton> buttons=new ArrayList<>();
        List<DialogBody> body=new ArrayList<>();
        String title="Infuse-Rezepte";
        String id=args.length==1?args[0]:"";
        if(recipes.getKeys(false).contains(id)){
            var node=recipes.getConfigurationSection(id);
            ItemStack result=Effects.createByKey(id);
            if(result==null)return true;
            Component grid=Component.text("Werkbank\n");
            for(String row:node.getStringList("shape"))grid=grid.append(Component.text("│ "+String.join(" │ ",row.split(""))+" │\n"));
            for(String symbol:node.getConfigurationSection("ingredients").getKeys(false)){
                Material mat=Material.matchMaterial(node.getString("ingredients."+symbol,""));
                if(mat!=null)grid=grid.append(Component.text("\n"+symbol+"  ")).append(Component.translatable(mat.translationKey()));
            }
            body.add(DialogBody.item(result,DialogBody.plainMessage(grid,260),true,true,48,48));
            body.add(DialogBody.plainMessage(Component.text(Files.exists(mark(id))?"Bereits hergestellt":"Einmal auf dem SMP herstellbar")));
            buttons.add(button("Alle Rezepte","/recepi"));
            title="Infuse · "+id;
        }else for(String entry:recipes.getKeys(false))buttons.add(button(entry,"/recepi "+entry));
        var base=DialogBase.create(Component.text(title),null,true,false,DialogBase.DialogAfterAction.CLOSE,body,List.of());
        p.showDialog(Dialog.create(f->f.empty().base(base).type(DialogType.multiAction(buttons,ActionButton.create(Component.text("Schließen"),null,120,null),2))));
        return true;
    }
    static ActionButton button(String label,String cmd){
        return ActionButton.create(Component.text(label),null,120,DialogAction.staticAction(ClickEvent.runCommand(cmd)));
    }
}
