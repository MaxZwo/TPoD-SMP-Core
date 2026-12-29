package integration;

import dev.duckiee2.Infuse;
import dev.duckiee2.Managers.Effects;
import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.*;

public final class Scope implements Listener {
    public static Infuse plugin;
    static Plugin core;
    static final UUID pack = UUID.fromString("6e12efc1-08a4-4cce-b9e6-927f954b3893");
    static final Map<UUID,Map<Attribute,Double>> bases = new HashMap<>();
    static final Map<UUID,Map<PotionEffectType,PotionEffect>> applied = new HashMap<>();

    public static void model(org.bukkit.inventory.meta.ItemMeta meta,String key) {
        meta.setItemModel(new NamespacedKey("infuse",key));
        Stones.describe(meta,key);
    }
    public static boolean world(World w) {
        String base = core.getConfig().getString("worlds.survival","world");
        String name = w.getName();
        return name.equalsIgnoreCase(base) || name.equalsIgnoreCase(base+"_nether") || name.equalsIgnoreCase(base+"_the_end");
    }
    public static boolean active(Player p) { return p.isOnline() && world(p.getWorld()); }
    public static boolean command(CommandSender s) {
        if (s instanceof Player p && active(p)) return true;
        s.sendMessage("Infuse-Fähigkeiten gibt es nur im Survival-SMP.");
        return false;
    }
    public static Collection<? extends Player> players() {
        return Bukkit.getOnlinePlayers().stream().filter(Scope::active).toList();
    }
    public static Player lookup(String name) {
        Player p = Bukkit.getPlayer(name);
        return p != null && active(p) ? p : null;
    }
    public static Player exact(String name) {
        Player p = Bukkit.getPlayerExact(name);
        return p != null && active(p) ? p : null;
    }
    public static void announce(Server server, net.kyori.adventure.text.Component text) {
        players().forEach(p -> p.sendMessage(text));
    }
    public static double distance(Location left, Location right) {
        return Objects.equals(left.getWorld(),right.getWorld()) ? left.distance(right) : Double.POSITIVE_INFINITY;
    }
    public static boolean sameWorld(Player p, Location start) {
        return active(p) && p.getWorld().equals(start.getWorld());
    }
    @EventHandler public void commands(PlayerCommandSendEvent e) {
        Set<String> local=Set.of("lspark","rspark","ldrain","rdrain","trust","untrust","recipes","recipe","infuseadmin");
        e.getCommands().removeIf(label -> {
            String name=label.substring(label.lastIndexOf(':')+1);
            if(name.equals("survival") || name.equals("survivalsmp"))return true;
            return !active(e.getPlayer()) && local.contains(name)
                && Bukkit.getPluginCommand(label)!=null && Bukkit.getPluginCommand(label).getPlugin()==plugin;
        });
    }
    public static boolean event(Event e) {
        if (e instanceof PlayerEvent p) return active(p.getPlayer());
        if (e instanceof EntityEvent ent) return world(ent.getEntity().getWorld());
        if (e instanceof BlockEvent block) return world(block.getBlock().getWorld());
        if (e instanceof InventoryEvent inventory) return world(inventory.getView().getPlayer().getWorld());
        return false;
    }
    public static AttributeInstance attribute(Player p, Attribute attr) {
        var value = p.getAttribute(attr);
        if (value != null) bases.computeIfAbsent(p.getUniqueId(), id -> new HashMap<>()).putIfAbsent(attr,value.getBaseValue());
        return value;
    }
    public static boolean potion(LivingEntity who, PotionEffect effect) {
        if (!world(who.getWorld())) return false;
        boolean added = who.addPotionEffect(effect);
        if (added && who instanceof Player p) applied.computeIfAbsent(p.getUniqueId(),id -> new HashMap<>()).put(effect.getType(),effect);
        return added;
    }
    private static final Set<UUID> packLoaded = new HashSet<>();
    static boolean hasPack(Player p) {return packLoaded.contains(p.getUniqueId());}
    @EventHandler public void packStatus(PlayerResourcePackStatusEvent e) {
        if(!pack.equals(e.getID()))return;
        if(e.getStatus()==PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) {
            if(active(e.getPlayer()))packLoaded.add(e.getPlayer().getUniqueId());
        } else if(!Set.of("ACCEPTED","DOWNLOADED").contains(e.getStatus().name())) {
            packLoaded.remove(e.getPlayer().getUniqueId());
            if(active(e.getPlayer()))plugin.getLogger().info("Infuse-Pack für "+e.getPlayer().getName()+": "+e.getStatus());
        }
    }
    static void leave(Player p) {
        packLoaded.remove(p.getUniqueId());
        var attributes = bases.remove(p.getUniqueId());
        if (attributes != null) attributes.forEach((key,val) -> {var attr=p.getAttribute(key); if(attr!=null)attr.setBaseValue(val);});
        var effects=applied.remove(p.getUniqueId());
        if(effects!=null) effects.forEach((type,owned)->{
            var live=p.getPotionEffect(type);
            if(live!=null && live.getAmplifier()==owned.getAmplifier() && (owned.isInfinite() || live.getDuration()<=owned.getDuration())) p.removePotionEffect(type);
        });
        for(Player viewer:Bukkit.getOnlinePlayers()) {viewer.showPlayer(plugin,p);p.showPlayer(plugin,viewer);}
        p.removeResourcePack(pack);
    }
    static void enter(Player p) {
        if (!active(p)) return;
        String url=plugin.getConfig().getString("tpod-pack-url","");
        if(url.isBlank())url=Pack.URL;
        if(!url.isBlank()) p.addResourcePack(pack,url,HexFormat.of().parseHex(url.equals(Pack.URL)?Pack.SHA1:plugin.getConfig().getString("tpod-pack-sha1")), "Infuse",false);
    }
    @EventHandler public void changed(PlayerChangedWorldEvent e) {
        if(world(e.getFrom()) && !active(e.getPlayer())) leave(e.getPlayer());
        else if(!world(e.getFrom()) && active(e.getPlayer())) enter(e.getPlayer());
        e.getPlayer().updateCommands();
    }
    @EventHandler public void join(PlayerJoinEvent e) {Bukkit.getScheduler().runTaskLater(plugin,()->enter(e.getPlayer()),3);}
    @EventHandler public void quit(PlayerQuitEvent e) {if(world(e.getPlayer().getWorld()))leave(e.getPlayer());}
    @EventHandler public void craft(PrepareItemCraftEvent e) {
        if(!event(e) && Effects.isEffect(e.getInventory().getResult())) e.getInventory().setResult(null);
    }
    @EventHandler public void craft(CrafterCraftEvent e) {
        if(!event(e) && Effects.isEffect(e.getResult())) e.setCancelled(true);
    }
    public static void resetEquippedOnce(Infuse owner){
        var dir=owner.getDataFolder().toPath();
        var file=dir.resolve("player_effects.yml");
        String marker="_tpod_migrations.clear-equipped-1-0-53";
        try{
            java.nio.file.Files.createDirectories(dir);
            var data=new org.bukkit.configuration.file.YamlConfiguration();
            if(java.nio.file.Files.exists(file))data.load(file.toFile());
            if(data.getBoolean(marker))return;
            int cleared=0;
            for(String key:List.copyOf(data.getKeys(false))){
                try{UUID.fromString(key);}catch(IllegalArgumentException ex){continue;}
                for(String slot:List.of(".Primary",".Support"))if(data.contains(key+slot)){
                    data.set(key+slot,null);cleared++;
                }
            }
            data.set(marker,true);
            var staged=java.nio.file.Files.createTempFile(dir,"equipped-reset-",".yml");
            try{
                data.save(staged.toFile());
                java.nio.file.Files.move(staged,file,java.nio.file.StandardCopyOption.ATOMIC_MOVE,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }finally{java.nio.file.Files.deleteIfExists(staged);}
            owner.getLogger().info("Einmaliger Infuse-Reset: "+cleared+" ausgerüstete Effekte entfernt.");
        }catch(Exception ex){throw new IllegalStateException("Einmaliger Effekt-Reset fehlgeschlagen",ex);}
    }
    public static void start(Infuse owner) {
        plugin=owner;
        core=Bukkit.getPluginManager().getPlugin("TPoD-SMP-Core");
        Bukkit.getPluginManager().registerEvents(new Scope(),owner);
        Stones.install(owner);
        var book=new RecipeBook();
        Bukkit.getPluginManager().registerEvents(book,owner);
        owner.getCommand("recipes").setExecutor(book);
        owner.getCommand("recipe").setExecutor(book);
        owner.getCommand("infuse").setExecutor((s,c,l,a)->{
            if(s instanceof Player p) p.performCommand("tpod-smp-core:survival");
            return true;
        });
        Bukkit.getScheduler().runTask(owner,()->{NpcLabel.apply(); players().forEach(Scope::enter);});
    }
    public static void stop() {
        if(plugin==null)return;
        players().forEach(Scope::leave);
        NpcLabel.restore();
    }
}











