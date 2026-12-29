package integration;

import java.nio.file.Files;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.*;
import static net.kyori.adventure.text.format.NamedTextColor.*;

final class Stones implements Listener {
    record Info(String passive,String ability){}
    static final Map<String,Info> info=Map.ofEntries(
        Map.entry("ender",new Info("Spieler im Umkreis von 64 Blöcken leuchten.\nNach einer Enderperle erhältst du Resistenz I.\nDu kannst Drachenatem trinken.","Deine Drachenaura verletzt Spieler in der Nähe.")),
        Map.entry("feather",new Info("Du erleidest keinen Fallschaden.","Schwebekraft XXX katapultiert dich nach oben.")),
        Map.entry("frost",new Info("Schnelligkeit X auf Eis, III auf Schnee.\nTreffer frieren Gegner mit 10 % Chance ein.\n+1 Schaden gegen gefrorene Gegner.","Jeder Treffer friert ein.\n+2,5 Schaden gegen gefrorene Gegner.")),
        Map.entry("haste",new Info("Du erhältst Eile II und Glück IV.","Du baust Blöcke sofort ab.")),
        Map.entry("heart",new Info("Du hast insgesamt 15 Herzen.","Du hast vorübergehend 20 Herzen.")),
        Map.entry("invis",new Info("Du bist unsichtbar.","Du blendest Spieler im Umkreis von 16 Blöcken\nund blockierst dort Enderperlen.")),
        Map.entry("regen",new Info("Angriffe gewähren dir Regeneration II.","Heilt dich und Verbündete im Umkreis von 16 Blöcken.")),
        Map.entry("strength",new Info("Du verursachst 2 zusätzliche Schadenspunkte.","Dein Schadensbonus steigt auf 3,5.")),
        Map.entry("thunder",new Info("Blitze treffen angegriffene Spieler.","Blitze treffen Gegner im Umkreis von 16 Blöcken.")),
        Map.entry("emerald",new Info("Held des Dorfes III und 50 % mehr Erfahrung.","Maximaler Dorfrabatt und dreifache Erfahrung.")),
        Map.entry("fire",new Info("Du hast Feuerresistenz und verursachst\nbeim Brennen 1 zusätzlichen Schadenspunkt.","Du heilst dich beim Brennen und\nsetzt andere Spieler in Brand.")),
        Map.entry("ocean",new Info("Du erhältst Gunst des Delfins und Meereskraft.","Im Wasser regenerierst du Leben und\nverursachst 2 zusätzliche Schadenspunkte.")),
        Map.entry("speed",new Info("Du erhältst Schnelligkeit I.","Du schnellst in Blickrichtung nach vorn."))
    );
    static void describe(ItemMeta meta,String id){
        Info entry=info.get(id);
        if(entry==null)return;
        var lines=new ArrayList<Component>();
        boolean support=Set.of("fire","ocean","emerald","speed").contains(id);
        lines.add(Component.text(support?"Unterstützungsstein · Passiv":"Hauptstein · Passiv",AQUA));
        entry.passive().lines().forEach(line->lines.add(Component.text(line,GRAY)));
        lines.add(Component.empty());
        lines.add(Component.text("Aktive Fähigkeit",LIGHT_PURPLE));
        entry.ability().lines().forEach(line->lines.add(Component.text(line,GRAY)));
        if(Scope.plugin!=null){
            var cfg=Scope.plugin.getConfig();
            int duration=cfg.getInt(id+".duration");
            int cooldown=cfg.getInt(id+".cooldown")-duration;
            if(duration>0 && cooldown>=0)lines.add(Component.text("Dauer "+duration+" s · Abklingzeit "+cooldown+" s",DARK_AQUA));
        }
        meta.lore(lines.stream().map(line->line.decoration(TextDecoration.ITALIC,false)).toList());
    }
    static void install(JavaPlugin owner){
        var listener=new Stones();
        Bukkit.getPluginManager().registerEvents(listener,owner);
        var command=owner.getCommand("steinfreigabe");
        command.setTabCompleter((s,c,l,a)->a.length==1?info.keySet().stream().sorted().toList():List.of());
        command.setExecutor((s,c,l,a)->{
            String id=a.length==0?"":a[0].toLowerCase(Locale.ROOT);
            if(!info.containsKey(id)){s.sendMessage("/steinfreigabe <Stein> bestätigen");return true;}
            if(a.length!=2 || !a[1].equalsIgnoreCase("bestätigen")){
                s.sendMessage("Nur bei endgültigem Verlust: /steinfreigabe "+id+" bestätigen");return true;
            }
            try{s.sendMessage(Files.deleteIfExists(RecipeBook.mark(id))?"Rezept freigegeben: "+id:"Rezept ist bereits frei.");}
            catch(java.io.IOException ex){s.sendMessage("Freigabe fehlgeschlagen: "+ex.getMessage());}
            return true;
        });
        Bukkit.getScheduler().runTask(owner,()->{
            for(World world:Bukkit.getWorlds())if(Scope.world(world))world.getEntitiesByClass(Item.class).forEach(Stones::show);
            Scope.players().forEach(Stones::refresh);
        });
    }
    static void refresh(Player p){
        if(!Scope.active(p))return;
        var inv=p.getInventory();
        for(int slot=0;slot<inv.getSize();slot++){
            var stack=inv.getItem(slot);
            String id=RecipeBook.effect(stack);
            if(id!=null){stack.editMeta(m->describe(m,id));inv.setItem(slot,stack);}
        }
    }
    static void show(Item item){
        if(!Scope.world(item.getWorld()))return;
        var stack=item.getItemStack();
        String id=RecipeBook.effect(stack);
        if(id==null)return;
        stack.editMeta(m->describe(m,id));
        item.setItemStack(stack);
        item.customName(stack.getItemMeta().displayName());
        item.setCustomNameVisible(true);
        item.setGlowing(true);
    }
    @EventHandler(ignoreCancelled=true) public void spawn(ItemSpawnEvent e){show(e.getEntity());}
    @EventHandler public void load(EntitiesLoadEvent e){
        for(Entity entity:e.getEntities())if(entity instanceof Item item)show(item);
    }
    @EventHandler public void join(PlayerJoinEvent e){later(e.getPlayer());}
    @EventHandler public void change(PlayerChangedWorldEvent e){later(e.getPlayer());}
    void later(Player p){Bukkit.getScheduler().runTask(Scope.plugin,()->refresh(p));}

    private final Map<UUID,Map<String,String>> pending=new HashMap<>();
    @EventHandler public void close(InventoryCloseEvent e){
        if(!(e.getPlayer() instanceof Player p))return;
        var removed=pending.remove(p.getUniqueId());
        if(removed!=null)Bukkit.getScheduler().runTask(Scope.plugin,()->removed.forEach((id,token)->checkRemoval(p,id,token)));
    }
    @EventHandler public void quit(PlayerQuitEvent e){pending.remove(e.getPlayer().getUniqueId());}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void creative(InventoryCreativeEvent e){
        if(!(e.getWhoClicked() instanceof Player p)||!Scope.active(p)||e.getRawSlot()<0)return;
        String id=RecipeBook.effect(e.getCurrentItem());
        if(id==null || id.equals(RecipeBook.effect(e.getCursor())))return;
        try{
            String token=RecipeBook.generation(id);
            if(token==null)return;
            pending.computeIfAbsent(p.getUniqueId(),key->new HashMap<>()).put(id,token);
        }catch(java.io.IOException ex){Scope.plugin.getLogger().warning(ex.toString());}
    }
    static void checkRemoval(Player p,String id,String token){
        if(!Scope.active(p)||p.getGameMode()!=GameMode.CREATIVE)return;
        for(Player other:Scope.players()){
            for(var stack:other.getInventory().getContents())if(id.equals(RecipeBook.effect(stack)))return;
            if(id.equals(RecipeBook.effect(other.getItemOnCursor())))return;
            var manager=dev.duckiee2.Managers.ControlsManager.infuseManager;
            if(id.equals(manager.getInfuse(other.getUniqueId()))||id.equals(manager.getSecondInfuse(other.getUniqueId())))return;
        }
        for(World world:Bukkit.getWorlds())if(Scope.world(world))
            for(Item drop:world.getEntitiesByClass(Item.class))if(id.equals(RecipeBook.effect(drop.getItemStack())))return;
        try{
            if(token.equals(RecipeBook.generation(id)) && Files.deleteIfExists(RecipeBook.mark(id)))
                p.sendMessage("Rezept wieder verfügbar: "+id);
        }catch(java.io.IOException ex){Scope.plugin.getLogger().warning(ex.toString());}
    }
}

