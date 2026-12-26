package de.maxzwo.tpodsmp;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.StringFlag;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.event.entity.EntityPushedByEntityAttackEvent;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogBase.DialogAfterAction;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry.Builder;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.ClickCallback.Options;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionType;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Vector;

final class SmpPvp28 implements Listener {
   static final String KIT_ID = "7b99e13a-1b69-4fdf-a77f-f679cab730f0";
   static final String MARK = "pvp28-npcs";
   static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
   static final NamespacedKey KIT = new NamespacedKey("tpodsmp", "pvp_kit28");
   final SmpCore core;
   final Path file;
   final YamlConfiguration data;
   final Map<UUID, Integer> session = new HashMap<>();
   final Map<UUID, Integer> streak = new HashMap<>();
   final Map<UUID, String> lastKill = new HashMap<>();
   final Map<UUID, Map<UUID, Long>> combat = new HashMap<>();
   final Map<UUID, SmpPvp28.Anchor> anchors = new HashMap<>();
   final Set<UUID> correcting = new HashSet<>();
   final Map<UUID, Long> pushTimes = new HashMap<>();
   final Set<UUID> checks = new HashSet<>();
   final Map<UUID, Long> notices = new HashMap<>();
   final Map<UUID, SmpPvp28.DialogSession> dialogs = new HashMap<>();
   final Map<UUID, SmpPvp28.Board> boards = new HashMap<>();
   final List<TextDisplay> holograms = new ArrayList<>(Arrays.asList(null, null));
   final Set<Integer> loadingHologramChunks = new HashSet<>();
   final Set<UUID> glow = new HashSet<>();
   int holoPage = 0;
   long nextPage = System.currentTimeMillis() + 12000L;
   long nextLeaderboardRefresh = 0L;
   Component[][] leaderboardCache;
   int displayedPage = -1;
   RegionQuery regionQuery;
   final ExecutorService statsWriter = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "TPoD-PvP-Stats");
      t.setDaemon(true);
      return t;
   });
   Future<?> pendingWrite;
   boolean dirty;
   volatile boolean statsOK = true;
   boolean warnedRegions = false;
   static final List<SmpPvp28.Kit> KITS = List.of(
      new SmpPvp28.Kit("sword", "Schwert", Material.DIAMOND_SWORD, "⚔", "Ausgewogener Nahkampf mit Diamantschwert, drei Schutzstufen und Heilung."),
      new SmpPvp28.Kit("axe", "Axt", Material.DIAMOND_AXE, "✦", "Axt, Schild und Schwert als schnelle Alternative."),
      new SmpPvp28.Kit("bow", "Bogen", Material.BOW, "➶", "Fernkampf mit starkem Bogen, Diamantrüstung und Nahkampfreserve."),
      new SmpPvp28.Kit("spear", "Speer", Material.DIAMOND_SPEAR, "➤", "Reichweite und Mobilität mit Rückstoß, Windladungen und Enderperlen."),
      new SmpPvp28.Kit("mace", "Mace", Material.MACE, "✦", "Streitkolben mit Dichte und Windstoß, Windladungen und Enderperlen."),
      new SmpPvp28.Kit("trident", "Dreizack", Material.TRIDENT, "✧", "Sog-Dreizack, Windstoß-II-Streitkolben und Schwert."),
      new SmpPvp28.Kit("elytra", "Elytra", Material.ELYTRA, "»", "Luftkampf mit Elytra, Raketen, Brustplatte, Speer und Streitkolben."),
      new SmpPvp28.Kit("nethpot", "Netherite", Material.NETHERITE_SWORD, "✚", "Netherit-Ausrüstung, Heilung, Stärke, Schnelligkeit und Totem."),
      new SmpPvp28.Kit("smp", "SMP", Material.GOLDEN_APPLE, "◆", "Survival-inspirierter Allrounder mit Armbrust, Schild und Totem.")
   );

   SmpPvp28(SmpCore core) throws Exception {
      this.core = core;
      this.file = core.dir().resolve("pvp-stats.yml");
      this.data = new YamlConfiguration();
      if (Files.exists(this.file)) {
         this.data.load(this.file.toFile());
      }

      ConfigurationSection users = this.data.getConfigurationSection("players");
      if (users != null) {
         for (String key : users.getKeys(false)) {
            if (this.data.contains("players." + key + ".cooldowns")) {
               this.data.set("players." + key + ".cooldowns", null);
               this.dirty = true;
            }
         }
      }

      this.installNpcs();
      Bukkit.getPluginManager().registerEvents(this, core);
      Bukkit.getScheduler().runTaskTimer(core, this::tick, 20L, 20L);
      Bukkit.getScheduler().runTaskTimer(core, this::guardCombat, 2L, 2L);
      Bukkit.getScheduler().runTaskTimer(core, () -> this.flushStats(false), 100L, 100L);
      Bukkit.getScheduler().runTaskTimer(core, this::updateHolograms, 40L, 40L);
      if (this.world() != null) {
         this.configure(this.world());
      }
   }

   World world() {
      String n = this.core.getConfig().getString("worlds.pvp", "pvp");

      for (World w : Bukkit.getWorlds()) {
         if (w.getName().equalsIgnoreCase(n)) {
            return w;
         }
      }

      return null;
   }

   boolean pvp(World w) {
      return w != null && w.getName().equalsIgnoreCase(this.core.getConfig().getString("worlds.pvp", "pvp"));
   }

   static boolean tagged(ItemStack item) {
      return item != null && item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(KIT, PersistentDataType.STRING);
   }

   static ItemStack tag(ItemStack i, String kit) {
      ItemMeta m = i.getItemMeta();
      m.getPersistentDataContainer().set(KIT, PersistentDataType.STRING, kit);
      i.setItemMeta(m);
      return i;
   }

   static ItemStack item(Material m, int count, String kit) {
      return tag(new ItemStack(m, count), kit);
   }

   static ItemStack ench(Material m, String kit, Enchantment en, int level) {
      ItemStack i = new ItemStack(m);
      i.addEnchantment(en, level);
      return tag(i, kit);
   }

   void configure(World w) {
      w.setPVP(true);
      w.setGameRule(GameRules.SPAWN_MOBS, false);
      this.allowDrops(w);
   }

   void allowDrops(World w) {
      if (Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) {
         try {
            RegionManager manager = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(w));
            if (manager == null) {
               return;
            }

            boolean changed = false;

            for (ProtectedRegion region : manager.getRegions().values()) {
               for (StringFlag flag : List.of(Flags.EXIT_DENY_MESSAGE, Flags.ENTRY_DENY_MESSAGE)) {
                  if (!"".equals(region.getFlag(flag))) {
                     region.setFlag(flag, "");
                     changed = true;
                  }
               }
            }

            for (ProtectedRegion region : manager.getRegions().values()) {
               for (StateFlag flag : List.of(Flags.ITEM_DROP, Flags.ITEM_PICKUP)) {
                  if (region.getFlag(flag) == State.DENY) {
                     region.setFlag(flag, State.ALLOW);
                     changed = true;
                  }
               }
            }

            for (ProtectedRegion region : manager.getRegions().values()) {
               if (region.getFlag(Flags.PVP) == State.ALLOW && region.getFlag(Flags.ENDERPEARL) != State.ALLOW) {
                  region.setFlag(Flags.ENDERPEARL, State.ALLOW);
                  changed = true;
               }
            }

            if (changed) {
               Path original = Bukkit.getPluginManager()
                  .getPlugin("WorldGuard")
                  .getDataFolder()
                  .toPath()
                  .resolve("worlds")
                  .resolve(w.getName())
                  .resolve("regions.yml");
               Path backup = this.core.dir().resolve("pvp-regions-before-1.0.33.yml");
               if (Files.isRegularFile(original) && !Files.exists(backup)) {
                  Files.copy(original, backup);
               }

               manager.saveChanges();
               this.core.getLogger().info("PvP: Item-Drop, Item-Pickup und Enderperlen in Kampfregionen aktualisiert.");
            }
         } catch (Exception | LinkageError e) {
            this.core.getLogger().warning("PvP Drop-Flags nicht gespeichert: " + e);
         }
      }
   }

   boolean modifying(Player p) {
      return this.core.ranks.admin(p) && this.core.ranks.modify.contains(p.getUniqueId());
   }

   @EventHandler
   public void load(WorldLoadEvent e) {
      if (this.pvp(e.getWorld())) {
         this.configure(e.getWorld());
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void mob(CreatureSpawnEvent e) {
      if (this.pvp(e.getLocation().getWorld()) && !(e.getEntity() instanceof Mannequin)) {
         e.setCancelled(true);
      }
   }

   Location lobby() {
      World w = this.world();
      return w == null
         ? null
         : new Location(
            w,
            this.core.getConfig().getDouble("pvp.spawn.x", -56.5),
            this.core.getConfig().getDouble("pvp.spawn.y", 111.0),
            this.core.getConfig().getDouble("pvp.spawn.z", 44.5),
            (float)this.core.getConfig().getDouble("pvp.spawn.yaw", 0.0),
            0.0F
         );
   }

   Location npc() {
      ConfigurationSection n = NpcMannequins654.node("7b99e13a-1b69-4fdf-a77f-f679cab730f0");
      return n == null ? null : NpcMannequins654.location(n);
   }

   boolean near(Player p) {
      Location n = this.npc();
      return n != null && this.pvp(p.getWorld()) && p.getWorld().equals(n.getWorld()) && p.getLocation().distanceSquared(n) <= 36.0;
   }

   boolean fighting(UUID id) {
      Map<UUID, Long> m = this.combat.get(id);
      if (m == null) {
         return false;
      } else {
         long now = System.currentTimeMillis();
         m.values().removeIf(t -> t <= now);
         if (m.isEmpty()) {
            this.combat.remove(id);
            this.anchors.remove(id);
            return false;
         } else {
            return true;
         }
      }
   }

   boolean blocked(Player p) {
      if (!this.modifying(p) && this.fighting(p.getUniqueId())) {
         long now = System.currentTimeMillis();
         if (now - this.notices.getOrDefault(p.getUniqueId(), 0L) > 1500L) {
            SmpCore.msg(p, "&cDu kannst das während eines Kampfes nicht tun!");
            this.notices.put(p.getUniqueId(), now);
         }

         return true;
      } else {
         return false;
      }
   }

   void installNpcs() throws Exception {
      if (NpcMannequins654.config == null) {
         throw new IllegalStateException("NPC-Konfiguration nicht geladen");
      }

      YamlConfiguration c = NpcMannequins654.copy();
      boolean changed = false;
      if (!c.getBoolean("pvp28-npcs.lobby")) {
         ConfigurationSection coming = SmpNpc27.target(c, "d0f2581f-6afc-4873-9f36-c0b8547dfac5", "PvP");
         if (coming != null) {
            coming.set("actions.RIGHT_CLICK.1.action", "player_command");
            coming.set("actions.RIGHT_CLICK.1.value", "pvp");
            c.set("pvp28-npcs.lobby", true);
            changed = true;
         }
      }

      if (!c.getBoolean("pvp28-npcs.kits")) {
         if (!c.contains("npcs.7b99e13a-1b69-4fdf-a77f-f679cab730f0") && NpcMannequins654.find("Kits") == null) {
            try (InputStreamReader reader = new InputStreamReader(Objects.requireNonNull(this.core.getResource("kits-npc28.yml")), StandardCharsets.UTF_8)) {
               ConfigurationSection src = YamlConfiguration.loadConfiguration(reader).getConfigurationSection("npc");
               ConfigurationSection dest = c.createSection("npcs.7b99e13a-1b69-4fdf-a77f-f679cab730f0");

               for (Entry<String, Object> e : src.getValues(true).entrySet()) {
                  if (!src.isConfigurationSection(e.getKey())) {
                     dest.set(e.getKey(), e.getValue());
                  }
               }

               dest.set("location.world", this.core.getConfig().getString("worlds.pvp", "pvp"));
               c.set("pvp28-npcs.kits", true);
               changed = true;
            }
         } else if (c.contains("npcs.7b99e13a-1b69-4fdf-a77f-f679cab730f0")) {
            c.set("pvp28-npcs.kits", true);
            changed = true;
         }
      }

      if (changed) {
         Path backup = NpcMannequins654.path.resolveSibling("mannequins.yml.before-1.0.28.bak");
         if (!Files.exists(backup)) {
            Files.copy(NpcMannequins654.path, backup);
         }

         NpcMannequins654.save(c);
      }
   }

   boolean join(Player p) {
      if (this.pvp(p.getWorld()) && this.blocked(p)) {
         return true;
      } else {
         Location at = this.lobby();
         if (at == null) {
            SmpCore.msg(p, "&cDie PvP-Arena ist noch nicht verfügbar.");
            return true;
         } else if (!this.core.launch.allowed(p, at.getWorld())) {
            this.core.launch.deny(p);
            return true;
         } else if (at.getBlock().getRelative(0, -1, 0).getType().isSolid() && at.getBlock().isPassable() && at.getBlock().getRelative(0, 1, 0).isPassable()) {
            Presentation105.teleport(this.core, p, at, "&4►", "&7&oZu PvP teleportiert...", 1.0F);
            return true;
         } else {
            SmpCore.msg(p, "&cDer PvP-Spawn ist noch nicht sicher erreichbar.");
            return true;
         }
      }
   }

   String path(UUID id) {
      return "players." + id;
   }

   String month() {
      return LocalDate.now(ZONE).withDayOfMonth(1).toString();
   }

   String week() {
      return LocalDate.now(ZONE).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString();
   }

   long total(UUID id, String key) {
      return this.data.getLong(this.path(id) + "." + key);
   }

   void inc(UUID id, String stat) {
      String root = this.path(id);

      for (String key : List.of(stat, "months." + this.month() + "." + stat, "weeks." + this.week() + "." + stat)) {
         this.data.set(root + "." + key, this.data.getLong(root + "." + key) + 1L);
      }
   }

   void save() {
      this.dirty = true;
   }

   void awaitWrite() {
      if (this.pendingWrite != null) {
         try {
            this.pendingWrite.get();
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            this.statsOK = false;
         } catch (ExecutionException e) {
            this.statsOK = false;
         }
      }
   }

   void flushStats(boolean wait) {
      if (wait) {
         this.awaitWrite();
      } else if (this.pendingWrite != null && !this.pendingWrite.isDone()) {
         return;
      }

      if (this.dirty || !this.statsOK) {
         byte[] snapshot = this.data.saveToString().getBytes(StandardCharsets.UTF_8);
         this.dirty = false;
         this.pendingWrite = this.statsWriter.submit(() -> {
            try {
               SmpLaunch28.atomic(this.file, snapshot);
               this.statsOK = true;
            } catch (Exception ex) {
               this.statsOK = false;
               this.core.getLogger().log(Level.SEVERE, "PvP-Daten konnten nicht gesichert werden; erneuter Versuch folgt.", ex);
            }
         });
         if (wait) {
            this.awaitWrite();
         }
      }
   }

   void identity(Player p) {
      this.data.set(this.path(p.getUniqueId()) + ".name", p.getName());
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void died(PlayerDeathEvent e) {
      Player p = e.getEntity();
      if (this.pvp(p.getWorld())) {
         e.setKeepInventory(false);
         e.getDrops().clear();
         e.setKeepLevel(false);
         e.setDroppedExp(0);
         e.setNewExp(0);
         e.setNewLevel(0);
         e.setNewTotalExp(0);
         e.deathMessage(null);
         UUID id = p.getUniqueId();
         Player killer = p.getKiller();
         boolean validKill = killer != null
            && !killer.equals(p)
            && this.pvp(killer.getWorld())
            && (this.arena(p.getLocation(), p) || this.combat.getOrDefault(id, Map.of()).getOrDefault(killer.getUniqueId(), 0L) > System.currentTimeMillis());
         this.identity(p);
         this.inc(id, "deaths");
         this.streak.remove(id);
         this.dialogs.remove(id);
         this.clearCombat(id);
         this.removeGlow(p);
         if (validKill) {
            UUID k = killer.getUniqueId();
            this.identity(killer);
            this.inc(k, "kills");
            this.session.merge(k, 1, Integer::sum);
            int n = this.streak.merge(k, 1, Integer::sum);
            this.lastKill.put(k, p.getName());
            this.data.set(this.path(k) + ".best", Math.max(this.total(k, "best"), n));
         }

         this.save();
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void respawn(PlayerRespawnEvent e) {
      if (this.pvp(e.getPlayer().getWorld()) && this.lobby() != null && (!this.core.launch.locked || this.core.launch.bypass(e.getPlayer()))) {
         e.setRespawnLocation(this.lobby());
      }
   }

   void clearCombat(UUID id) {
      this.combat.remove(id);

      for (Map<UUID, Long> m : this.combat.values()) {
         m.remove(id);
      }

      this.anchors.remove(id);
   }

   ApplicableRegionSet applicable(Location at) {
      if (at != null && this.pvp(at.getWorld()) && Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) {
         RegionManager manager = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(at.getWorld()));
         if (manager == null) {
            throw new IllegalStateException("WorldGuard-Regionen nicht geladen");
         } else {
            return manager.getApplicableRegions(BlockVector3.at(at.getBlockX(), at.getBlockY(), at.getBlockZ()));
         }
      } else {
         throw new IllegalStateException("WorldGuard/PvP-Region fehlt");
      }
   }

   static boolean explicitArena(Iterable<ProtectedRegion> set) {
      for (ProtectedRegion r : set) {
         if (!r.getId().equals("__global__")) {
            for (ProtectedRegion x = r; x != null; x = x.getParent()) {
               State flag = (State)x.getFlag(Flags.PVP);
               if (flag != null) {
                  if (flag == State.ALLOW) {
                     return true;
                  }
                  break;
               }
            }
         }
      }

      return false;
   }

   static boolean allows(ApplicableRegionSet set, RegionAssociable player) {
      return !set.isVirtual() && explicitArena(set) && set.queryState(player, new StateFlag[]{Flags.PVP}) == State.ALLOW;
   }

   boolean arena(Location at, Player p) {
      try {
         return allows(this.applicable(at), p == null ? null : WorldGuardPlugin.inst().wrapPlayer(p));
      } catch (Exception | LinkageError ex) {
         if (!this.warnedRegions) {
            this.warnedRegions = true;
            this.core.getLogger().warning("PvP-Regionsschutz: " + ex.getMessage());
         }

         return false;
      }
   }

   Set<String> regions(Location at) {
      Set<String> ids = new TreeSet<>();

      for (ProtectedRegion region : this.applicable(at)) {
         if (!region.getId().equals("__global__")) {
            ids.add(region.getId());
         }
      }

      return ids;
   }

   void anchor(Player p) {
      try {
         this.anchors.putIfAbsent(p.getUniqueId(), new SmpPvp28.Anchor(this.regions(p.getLocation()), p.getLocation().clone()));
      } catch (Exception | LinkageError ex) {
         if (!this.warnedRegions) {
            this.warnedRegions = true;
            this.core.getLogger().warning("PvP WorldGuard: " + ex);
         }
      }
   }

   static Player attacker(Entity e) {
      if (e instanceof Player p) {
         return p;
      } else if (e instanceof Projectile s && s.getShooter() instanceof Player p) {
         return p;
      } else {
         return e instanceof TNTPrimed t && t.getSource() instanceof Player p ? p : null;
      }
   }

   static Player attacker(EntityDamageByEntityEvent e) {
      Player p = attacker(e.getDamager());
      return p != null ? p : (e.getDamageSource().getCausingEntity() instanceof Player a ? a : null);
   }

   boolean legalHit(Player a, Player b) {
      return a != null
         && a.isOnline()
         && this.pvp(a.getWorld())
         && a.getWorld().equals(b.getWorld())
         && !this.modifying(a)
         && !this.modifying(b)
         && this.arena(a.getLocation(), a)
         && this.arena(b.getLocation(), b);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void protect(EntityDamageByEntityEvent e) {
      if (e.getEntity() instanceof Player p && this.pvp(p.getWorld())) {
         Player a = attacker(e);
         if (a != null && !a.equals(p) && !this.legalHit(a, p)) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void knockback(EntityPushedByEntityAttackEvent e) {
      if (e.getEntity() instanceof Player p && this.pvp(p.getWorld())) {
         Player a = attacker(e.getPushedBy());
         if (a != null && !a.equals(p) && !this.legalHit(a, p)) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void splash(PotionSplashEvent e) {
      if (this.pvp(e.getEntity().getWorld()) && e.getEntity().getShooter() instanceof Player a) {
         for (LivingEntity target : e.getAffectedEntities()) {
            if (target instanceof Player p && !p.equals(a) && !this.legalHit(a, p)) {
               e.setIntensity(p, 0.0);
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void hit(EntityDamageByEntityEvent e) {
      if (e.getEntity() instanceof Player p && this.pvp(p.getWorld()) && !(e.getDamage() <= 0.0)) {
         Player a = attacker(e);
         if (a != null && !a.equals(p) && this.legalHit(a, p)) {
            long end = System.currentTimeMillis() + 30000L;
            this.combat.computeIfAbsent(p.getUniqueId(), k -> new HashMap<>()).put(a.getUniqueId(), end);
            this.combat.computeIfAbsent(a.getUniqueId(), k -> new HashMap<>()).put(p.getUniqueId(), end);
            this.anchor(a);
            this.anchor(p);
         }
      }
   }

   static boolean sameBlock(Location a, Location b) {
      return a.getBlockX() == b.getBlockX() && a.getBlockY() == b.getBlockY() && a.getBlockZ() == b.getBlockZ();
   }

   static List<int[]> crossedBlocks(Location from, Location to) {
      int[] cell = new int[]{from.getBlockX(), from.getBlockY(), from.getBlockZ()};
      int[] end = new int[]{to.getBlockX(), to.getBlockY(), to.getBlockZ()};
      double[] start = new double[]{from.getX(), from.getY(), from.getZ()};
      double[] delta = new double[]{to.getX() - from.getX(), to.getY() - from.getY(), to.getZ() - from.getZ()};
      int[] step = new int[3];
      double[] next = new double[3];
      double[] increment = new double[3];
      List<int[]> out = new ArrayList<>();

      for (int axis = 0; axis < 3; axis++) {
         step[axis] = Double.compare(delta[axis], 0.0);
         if (step[axis] == 0) {
            next[axis] = increment[axis] = Double.POSITIVE_INFINITY;
         } else {
            next[axis] = ((step[axis] > 0 ? cell[axis] + 1 : cell[axis]) - start[axis]) / delta[axis];
            increment[axis] = Math.abs(1.0 / delta[axis]);
         }
      }

      while (!Arrays.equals(cell, end)) {
         double time = Double.POSITIVE_INFINITY;

         for (int axis = 0; axis < 3; axis++) {
            if (cell[axis] != end[axis]) {
               time = Math.min(time, next[axis]);
            }
         }

         if (!Double.isFinite(time) || out.size() >= 256) {
            throw new IllegalStateException("Ungültige PvP-Bewegung");
         }

         for (int axis = 0; axis < 3; axis++) {
            if (cell[axis] != end[axis] && next[axis] == time) {
               cell[axis] += step[axis];
               next[axis] += increment[axis];
            }
         }

         out.add((int[])cell.clone());
      }

      return out;
   }

   boolean fits(Player p, Location at, Set<String> ids) {
      return this.regions(at).equals(ids) && this.arena(at, p);
   }

   boolean boundary(Player p, Location from, Location to) {
      if (to == null || this.correcting.contains(p.getUniqueId()) || this.modifying(p) || !this.pvp(from.getWorld()) || !this.fighting(p.getUniqueId())) {
         return false;
      }

      if (!from.getWorld().equals(to.getWorld())) {
         return true;
      }

      if (sameBlock(from, to)) {
         return false;
      }

      try {
         SmpPvp28.Anchor a = this.anchors.get(p.getUniqueId());
         Set<String> ids = a == null ? this.regions(from) : a.ids();
         if (!ids.isEmpty() && this.fits(p, to, ids)) {
            double distance = from.distance(to);
            if (distance > 64.0) {
               return true;
            }

            for (int[] block : crossedBlocks(from, to)) {
               Location at = new Location(from.getWorld(), block[0] + 0.5, block[1] + 0.5, block[2] + 0.5);
               if (!sameBlock(at, to) && !this.fits(p, at, ids)) {
                  return true;
               }
            }

            return false;
         } else {
            return true;
         }
      } catch (Exception | LinkageError ex) {
         return true;
      }
   }

   Location rollback(Player p, Location from) {
      SmpPvp28.Anchor a = this.anchors.get(p.getUniqueId());
      Location back = (a == null ? from : a.location()).clone();
      back.setYaw(from.getYaw());
      back.setPitch(from.getPitch());
      return back;
   }

   void pushBack(Player p, Location back, Location attempted) {
      if (attempted != null && back.getWorld().equals(attempted.getWorld())) {
         long now = System.currentTimeMillis();
         UUID id = p.getUniqueId();
         if (now - this.pushTimes.getOrDefault(id, 0L) >= 150L) {
            this.pushTimes.put(id, now);
            Vector v = back.toVector().subtract(attempted.toVector()).setY(0);
            if (!(v.lengthSquared() < 1.0E-6)) {
               v.normalize().multiply(0.65).setY(0.2);
               Bukkit.getScheduler().runTask(this.core, () -> {
                  if (p.isOnline() && p.getWorld().equals(back.getWorld()) && p.getLocation().distanceSquared(back) < 16.0 && this.fighting(id)) {
                     p.setVelocity(v);
                  }
               });
            }
         }
      }
   }

   void lockMove(PlayerMoveEvent e) {
      if (!(e instanceof PlayerTeleportEvent)) {
         Player p = e.getPlayer();
         Location to = e.getTo();
         if (this.boundary(p, e.getFrom(), to)) {
            Location back = this.rollback(p, e.getFrom());
            e.setTo(back);
            this.pushBack(p, back, to);
            this.blocked(p);
         }
      }
   }

   @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
   public void earlyMove(PlayerMoveEvent e) {
      this.lockMove(e);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void move(PlayerMoveEvent e) {
      this.lockMove(e);
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void afterMove(PlayerMoveEvent e) {
      Player p = e.getPlayer();
      UUID id = p.getUniqueId();
      if (this.fighting(id) && !this.correcting.contains(id) && this.pvp(e.getFrom().getWorld())) {
         if (this.checks.add(id)) {
            Bukkit.getScheduler().runTask(this.core, () -> {
               this.checks.remove(id);
               this.guard(p);
            });
         }
      }
   }

   boolean allowedPosition(Player p, SmpPvp28.Anchor a, Location at) {
      if (!at.getWorld().equals(a.location().getWorld())) {
         return false;
      }

      try {
         return this.fits(p, at, a.ids());
      } catch (Exception | LinkageError ex) {
         return false;
      }
   }

   void guard(Player p) {
      UUID id = p.getUniqueId();
      if (p.isOnline() && !p.isDead() && this.fighting(id) && !this.modifying(p) && !this.correcting.contains(id)) {
         SmpPvp28.Anchor a = this.anchors.get(id);
         if (a == null) {
            if (this.pvp(p.getWorld())) {
               this.anchor(p);
            }
         } else {
            Location now = p.getLocation();
            if (this.allowedPosition(p, a, now) && !this.boundary(p, a.location(), now)) {
               this.anchors.put(id, new SmpPvp28.Anchor(a.ids(), now.clone()));
            } else {
               Location back = this.rollback(p, now);
               this.correcting.add(id);

               try {
                  p.teleport(back, TeleportCause.PLUGIN);
                  this.pushBack(p, back, now);
                  this.blocked(p);
               } finally {
                  this.correcting.remove(id);
               }
            }
         }
      }
   }

   void guardCombat() {
      for (UUID id : new ArrayList<>(this.combat.keySet())) {
         Player p = Bukkit.getPlayer(id);
         if (p != null) {
            this.guard(p);
         } else {
            this.fighting(id);
         }
      }
   }

   void lockTeleport(PlayerTeleportEvent e) {
      Player p = e.getPlayer();
      UUID id = p.getUniqueId();
      if (!this.correcting.contains(id) && !this.modifying(p) && !this.core.launch.force.contains(id) && this.fighting(id) && this.pvp(e.getFrom().getWorld())) {
         if (this.boundary(p, e.getFrom(), e.getTo()) || Set.of("PLUGIN", "COMMAND", "CHORUS_FRUIT", "CONSUMABLE_EFFECT").contains(e.getCause().name())) {
            e.setCancelled(true);
            this.blocked(p);
         }
      }
   }

   @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
   public void earlyTeleport(PlayerTeleportEvent e) {
      this.lockTeleport(e);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void teleport(PlayerTeleportEvent e) {
      this.lockTeleport(e);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void consume(PlayerItemConsumeEvent e) {
      if (this.pvp(e.getPlayer().getWorld()) && e.getItem().getType() == Material.CHORUS_FRUIT && this.blocked(e.getPlayer())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void quit(PlayerQuitEvent e) {
      Player p = e.getPlayer();
      if (this.pvp(p.getWorld()) && !this.modifying(p) && this.fighting(p.getUniqueId()) && !p.isDead()) {
         p.setHealth(0.0);
      }

      this.cleanup(p);
      this.restore(p);
   }

   void cleanup(Player p) {
      UUID id = p.getUniqueId();
      this.session.remove(id);
      this.streak.remove(id);
      this.lastKill.remove(id);
      this.clearCombat(id);
      this.dialogs.remove(id);
      this.removeGlow(p);
   }

   void colorGlow(Player p, boolean enabled) {
      if (!Bukkit.getPluginManager().isPluginEnabled("TAB")) {
         for (Player viewer : Bukkit.getOnlinePlayers()) {
            Team team = viewer.getScoreboard().getEntryTeam(p.getName());
            if (team != null && team.getName().startsWith("smpnt_")) {
               team.color(enabled ? NamedTextColor.RED : NamedTextColor.WHITE);
            }
         }
      }
   }

   void removeGlow(Player p) {
      if (this.glow.remove(p.getUniqueId())) {
         p.setGlowing(false);
         this.colorGlow(p, false);
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void changed(PlayerChangedWorldEvent e) {
      Player p = e.getPlayer();
      if (!this.correcting.contains(p.getUniqueId())) {
         if (this.fighting(p.getUniqueId()) && this.pvp(e.getFrom()) && !this.core.launch.force.contains(p.getUniqueId()) && !this.modifying(p)) {
            Bukkit.getScheduler().runTask(this.core, () -> this.guard(p));
         } else {
            this.cleanup(p);
            if (!this.pvp(p.getWorld())) {
               this.restore(p);
               this.purge(p);
               Bukkit.getScheduler().runTask(this.core, () -> {
                  if (p.isOnline()) {
                     this.purge(p);
                  }
               });
            } else {
               this.updateBoard(p);
               this.scheduleReset(p);
            }

            p.updateCommands();
         }
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onJoin(PlayerJoinEvent e) {
      Bukkit.getScheduler().runTask(this.core, () -> {
         Player p = e.getPlayer();
         if (p.isOnline()) {
            this.purge(p);
            if (this.pvp(p.getWorld())) {
               this.updateBoard(p);
               this.scheduleReset(p);
            }
         }
      });
   }

   static String kd(long k, long d) {
      return String.format(Locale.GERMANY, "%.2f", (double)k / Math.max(1L, d));
   }

   static Component boardTitle(boolean pack) {
      return Style.text(pack ? "&f\ue2f2\ue2f5\ue2f4" : "&e&lT&b&lP&e&lo&b&lD");
   }

   void updateBoard(Player p) {
      SmpPvp28.Board b = this.boards.get(p.getUniqueId());
      if (b == null) {
         Scoreboard own = Bukkit.getScoreboardManager().getNewScoreboard();
         Objective o = own.registerNewObjective("smp_pvp", Criteria.DUMMY, boardTitle(this.core.javaPack(p)));
         o.setDisplaySlot(DisplaySlot.SIDEBAR);
         b = new SmpPvp28.Board(p.getScoreboard(), own, o);
         this.boards.put(p.getUniqueId(), b);
         p.setScoreboard(own);
      }

      if (p.getScoreboard() == b.own()) {
         UUID id = p.getUniqueId();
         boolean pack = this.core.javaPack(p);
         Component title = boardTitle(pack);
         if (!title.equals(b.objective().displayName())) {
            b.objective().displayName(title);
         }

         line(b, "world", 6, (pack ? "&f\ue300 " : "&7\ud83c\udf10 ") + "&7Welt: &4PvP");
         line(b, "blank", 5, " ");
         line(b, "kills", 4, (pack ? "&f\ue328 " : "&a⚔ ") + "&aKills: " + this.total(id, "kills"));
         line(b, "deaths", 3, (pack ? "&f\ue329 " : "&4☠ ") + "&4Tode: " + this.total(id, "deaths"));
         line(b, "kd", 2, (pack ? "&f\ue32a " : "&6÷ ") + "&6K/D: " + kd(this.total(id, "kills"), this.total(id, "deaths")));
      }
   }

   static void line(SmpPvp28.Board b, String key, int score, String value) {
      String entry = "§" + Integer.toHexString(score) + "§r";
      Team t = b.own().getTeam("smp_pvp_" + key);
      if (t == null) {
         t = b.own().registerNewTeam("smp_pvp_" + key);
         t.addEntry(entry);
      }

      Component prefix = Style.text(value);
      if (!prefix.equals(t.prefix())) {
         t.prefix(prefix);
      }

      Score s = b.objective().getScore(entry);
      if (!s.isScoreSet()) {
         s.setScore(score);
         s.numberFormat(NumberFormat.blank());
      }
   }

   void restore(Player p) {
      SmpPvp28.Board b = this.boards.remove(p.getUniqueId());
      if (b != null) {
         if (p.getScoreboard() == b.own()) {
            p.setScoreboard(b.previous());
         }

         if (this.core.nameTags != null) {
            this.core.nameTags.boards.remove(b.own());
         }
      }
   }

   void tick() {
      for (Player p : Bukkit.getOnlinePlayers()) {
         if (this.pvp(p.getWorld()) && !p.isDead()) {
            UUID id = p.getUniqueId();
            this.updateBoard(p);
            SmpPvp28.DialogSession m = this.dialogs.get(id);
            if (m != null && (m.expires < System.currentTimeMillis() || !this.pvp(p.getWorld())) && this.dialogs.remove(id, m)) {
               p.closeDialog();
            }

            boolean active = this.fighting(id);
            boolean red = this.streak.getOrDefault(id, 0) >= 25 && !this.core.ranks.modify.contains(id);
            if (red) {
               if (this.glow.add(id)) {
                  p.setGlowing(true);
                  this.colorGlow(p, true);
               }
            } else {
               this.removeGlow(p);
            }

            if (!this.modifying(p)) {
               p.sendActionBar(
                  Style.text(
                     "&7Kills: &b"
                        + this.session.getOrDefault(id, 0)
                        + " &8| &7Streak: &b"
                        + this.streak.getOrDefault(id, 0)
                        + " &8| &7Rekord: &b"
                        + this.total(id, "best")
                        + " &8| &7Letzter Kill: &b"
                        + this.lastKill.getOrDefault(id, "/")
                        + " &8| &7Im Kampf: "
                        + (active ? "&aJa" : "&cNein")
                  )
               );
            }
         }
      }
   }

   void updateHolograms() {
      World w = this.world();
      if (w == null) {
         this.removeHolograms();
      } else {
         long now = System.currentTimeMillis();
         if (now >= this.nextPage) {
            this.holoPage = (this.holoPage + 1) % 3;
            this.nextPage = now + 12000L;
         }

         if (this.leaderboardCache == null || now >= this.nextLeaderboardRefresh) {
            this.leaderboardCache = new Component[3][2];

            for (int page = 0; page < 3; page++) {
               this.leaderboardCache[page][0] = this.leaderboard("kills", page);
               this.leaderboardCache[page][1] = this.leaderboard("deaths", page);
            }

            this.nextLeaderboardRefresh = now + 60000L;
            this.displayedPage = -1;
         }

         for (int i = 0; i < 2; i++) {
            double z = i == 0 ? 48.56 : 43.56;
            Location at = new Location(w, -64.7, 112.25, z);
            TextDisplay display = this.holograms.get(i);
            if (display == null || !display.isValid()) {
               int cx = at.getBlockX() >> 4;
               int cz = at.getBlockZ() >> 4;
               if (!w.isChunkLoaded(cx, cz)) {
                  int index = i;
                  if (w.getPlayers().stream().anyMatch(player -> player.getLocation().distanceSquared(at) < 4096.0) && this.loadingHologramChunks.add(i)) {
                     w.getChunkAtAsync(cx, cz, false).whenComplete((chunk, error) -> Bukkit.getScheduler().runTask(this.core, () -> {
                        this.loadingHologramChunks.remove(index);
                        if (error == null && chunk != null) {
                           this.updateHolograms();
                        }
                     }));
                  }
                  continue;
               }

               display = (TextDisplay)w.spawn(at, TextDisplay.class, e -> {
                  e.setPersistent(false);
                  e.setInvulnerable(true);
                  e.setBillboard(Billboard.VERTICAL);
                  e.setShadowed(true);
                  e.setDefaultBackground(false);
                  e.setBackgroundColor(Color.fromARGB(0));
                  e.setLineWidth(1024);
                  e.setViewRange(2.0F);
               });
               this.holograms.set(i, display);
            }

            Component content = this.leaderboardCache[this.holoPage][i];
            if (!content.equals(display.text())) {
               display.text(content);
            }
         }

         this.displayedPage = this.holoPage;
      }
   }

   Component leaderboard(String stat, int page) {
      String period = switch (page) {
         case 1 -> "months." + this.month() + ".";
         case 2 -> "weeks." + this.week() + ".";
         default -> "";
      };
      String title = "&b&lMeiste " + (stat.equals("kills") ? "Kills" : "Tode") + " (" + List.of("Insgesamt", "Monatlich", "Wöchentlich").get(page) + ")";
      ConfigurationSection users = this.data.getConfigurationSection("players");
      List<UUID> ids = new ArrayList<>();
      if (users != null) {
         for (String key : users.getKeys(false)) {
            try {
               UUID id = UUID.fromString(key);
               if ((!this.core.getConfig().getBoolean("pvp.leaderboard.exclude-team", false) || this.core.ranks.rank(id) < 4)
                  && this.total(id, period + stat) > 0L) {
                  ids.add(id);
               }
            } catch (IllegalArgumentException var11) {
            }
         }
      }

      ids.sort(Comparator.<UUID>comparingLong(idx -> this.total(idx, period + stat)).reversed().thenComparing(UUID::toString));
      Component out = Style.text(title);

      for (int i = 0; i < 10; i++) {
         String value = "&a" + (i + 1) + " &6- &7— &6- &a—";
         if (i < ids.size()) {
            UUID id = ids.get(i);
            value = "&a"
               + (i + 1)
               + " &6- "
               + (
                  this.core.ranks.sharedGlyphs()
                     ? "&f" + new String(Character.toChars(Ranks.glyph(this.core.ranks.rank(id))))
                     : this.core.ranks.label(this.core.ranks.rank(id))
               )
               + " &f"
               + this.data.getString(this.path(id) + ".name", "Unbekannt")
               + " &6- &a"
               + this.total(id, period + stat);
         }

         out = out.append(Component.newline()).append(Style.text(value));
      }

      return out;
   }

   void removeHolograms() {
      for (int i = 0; i < this.holograms.size(); i++) {
         TextDisplay e = this.holograms.get(i);
         if (e != null) {
            e.remove();
         }

         this.holograms.set(i, null);
      }

      this.displayedPage = -1;
   }

   @EventHandler
   public void unload(WorldUnloadEvent e) {
      if (this.pvp(e.getWorld())) {
         this.removeHolograms();
      }
   }

   static Component regular(String text) {
      return ((TextComponent)((TextComponent)Component.empty().append(Style.text(text))).decoration(TextDecoration.BOLD, false))
         .decoration(TextDecoration.ITALIC, false);
   }

   SmpPvp28.DialogSession sessionFor(Player p) {
      return this.sessionFor(p, null, false);
   }

   SmpPvp28.DialogSession sessionFor(Player p, SmpPvp28.Kit kit, boolean preview) {
      SmpPvp28.DialogSession session = new SmpPvp28.DialogSession(kit, preview);
      this.dialogs.put(p.getUniqueId(), session);
      return session;
   }

   ClickEvent<?> callback(Player p, SmpPvp28.DialogSession session, String key, Consumer<Player> action, boolean exit) {
      UUID id = p.getUniqueId();
      return session.callbacks.computeIfAbsent(key, unused -> ClickEvent.callback(a -> {
         if (a instanceof Player who && id.equals(who.getUniqueId())) {
            Bukkit.getScheduler().runTask(this.core, () -> {
               if (who.isOnline() && session == this.dialogs.get(id)) {
                  if (exit) {
                     this.dialogs.remove(id, session);
                     who.closeDialog();
                  } else {
                     if (session.expires >= System.currentTimeMillis() && this.pvp(who.getWorld())) {
                        action.accept(who);
                     }
                  }
               }
            });
         }
      }, (Options)Options.builder().uses(-1).lifetime(Duration.ofMinutes(10L)).build()));
   }

   ActionButton action(Player p, SmpPvp28.DialogSession session, String key, String label, Component tip, int width, Consumer<Player> action) {
      return ActionButton.create(regular(label), tip, width, DialogAction.staticAction(this.callback(p, session, key, action, false)));
   }

   ActionButton exit(Player p, SmpPvp28.DialogSession session) {
      return ActionButton.create(regular("&cSchließen"), null, 150, DialogAction.staticAction(this.callback(p, session, "close", who -> {}, true)));
   }

   Dialog overview(Player p, SmpPvp28.DialogSession session) {
      List<ActionButton> buttons = new ArrayList<>();

      for (SmpPvp28.Kit k : KITS) {
         Component label = this.core.bedrock(p.getUniqueId()) ? regular("&f" + k.name()) : SmpPolish33.itemIcon(k.icon()).append(regular(" &f" + k.name()));
         buttons.add(
            ActionButton.create(
               label,
               regular("&7" + k.description()),
               112,
               DialogAction.staticAction(this.callback(p, session, "kit-" + k.id(), who -> this.details(who, k), false))
            )
         );
      }

      List<DialogBody> body = List.of(DialogBody.plainMessage(regular("&7Wähle deine Kampfausrüstung."), 330));
      return Dialog.create(
         f -> ((Builder)f.empty())
            .base(DialogBase.create(Style.text("&6&lPvP-Kits"), null, true, false, DialogAfterAction.CLOSE, body, List.of()))
            .type(DialogType.multiAction(buttons, this.exit(p, session), 3))
      );
   }

   Dialog detailDialog(Player p, SmpPvp28.Kit k, SmpPvp28.DialogSession session) {
      List<DialogBody> body = new ArrayList<>();
      List<ActionButton> buttons = new ArrayList<>();
      body.add(DialogBody.plainMessage(regular("&7" + k.description() + "\n\n&6Ausrüstung"), 285));

      for (ItemStack item : this.gear(k).all()) {
         Component text = ((TextComponent)Component.empty().append(regular("&7" + item.getAmount() + "x &f")))
            .append(((TranslatableComponent)Component.translatable(item.translationKey()).color(NamedTextColor.WHITE)).decoration(TextDecoration.BOLD, false));
         body.add(DialogBody.item(item, DialogBody.plainMessage(text, 265), true, true, 22, 22));
      }

      buttons.add(this.action(p, session, "grant", "&aKit erhalten", regular("&7Ersetzt deine bisherige Kit-Ausrüstung."), 150, who -> {
         if (this.grant(who, k)) {
            this.dialogs.remove(who.getUniqueId());
            who.closeDialog();
         } else {
            this.details(who, k);
         }
      }));
      buttons.add(this.action(p, session, "back", "&7Zurück", null, 150, this::menu));
      return Dialog.create(
         f -> ((Builder)f.empty())
            .base(DialogBase.create(Style.text("&6&l" + k.name()), null, true, false, DialogAfterAction.CLOSE, body, List.of()))
            .type(DialogType.multiAction(buttons, this.exit(p, session), 2))
      );
   }

   void render(Player p, SmpPvp28.DialogSession session) {
      if (this.dialogs.get(p.getUniqueId()) == session) {
         p.showDialog(session.kit == null ? this.overview(p, session) : this.detailDialog(p, session.kit, session));
      }
   }

   void menu(Player p) {
      if (this.pvp(p.getWorld())) {
         this.render(p, this.sessionFor(p));
      }
   }

   void details(Player p, SmpPvp28.Kit k) {
      if (this.pvp(p.getWorld())) {
         this.render(p, this.sessionFor(p, k, false));
      }
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void dialogCommand(PlayerCommandPreprocessEvent e) {
      this.dialogs.remove(e.getPlayer().getUniqueId());
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void dialogInventory(InventoryOpenEvent e) {
      this.dialogs.remove(e.getPlayer().getUniqueId());
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void dialogMove(PlayerMoveEvent e) {
      Player p = e.getPlayer();
      if (this.dialogs.containsKey(p.getUniqueId())) {
         if ((e instanceof PlayerTeleportEvent || !e.getFrom().getWorld().equals(e.getTo().getWorld()) || e.getFrom().distanceSquared(e.getTo()) > 0.0625)
            && this.dialogs.remove(p.getUniqueId()) != null) {
            p.closeDialog();
         }
      }
   }

   boolean protectedSpawn(Player p) {
      if (!Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) {
         return false;
      }

      try {
         RegionQuery q = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
         return !q.testState(BukkitAdapter.adapt(p.getLocation()), WorldGuardPlugin.inst().wrapPlayer(p), new StateFlag[]{Flags.PVP});
      } catch (Exception | LinkageError e) {
         return false;
      }
   }

   boolean separateInventory() {
      Plugin plugin = Bukkit.getPluginManager().getPlugin("Multiverse-Inventories");
      if (plugin != null && plugin.isEnabled()) {
         YamlConfiguration c = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "config.yml"));
         if (!c.getBoolean("share-handling.default-ungrouped-worlds", true) && !c.getBoolean("share-handling.enable-bypass-permissions", true)) {
            ConfigurationSection groups = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "groups.yml")).getConfigurationSection("groups");
            if (groups == null) {
               return false;
            }

            for (String g : groups.getKeys(false)) {
               List<String> ws = groups.getStringList(g + ".worlds");
               if (ws.stream().anyMatch(x -> x.equalsIgnoreCase(this.world().getName()))
                  && ws.stream().anyMatch(x -> !x.equalsIgnoreCase(this.world().getName()))) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   static ItemStack enchanted(Material m, String kit, Map<Enchantment, Integer> enchantments) {
      ItemStack i = new ItemStack(m);
      enchantments.forEach(i::addEnchantment);
      return tag(i, kit);
   }

   static ItemStack potion(String kit, PotionType type) {
      ItemStack i = new ItemStack(Material.SPLASH_POTION);
      PotionMeta m = (PotionMeta)i.getItemMeta();
      m.setBasePotionType(type);
      i.setItemMeta(m);
      return tag(i, kit);
   }

   SmpPvp28.Gear gear(SmpPvp28.Kit k) {
      String id = k.id();
      boolean nether = Set.of("mace", "nethpot").contains(id);
      String tier = nether ? "NETHERITE" : "DIAMOND";
      int protection = !nether && !id.equals("bow") ? 3 : 2;
      ItemStack[] armor = new ItemStack[4];
      int i = 0;

      for (String part : List.of("BOOTS", "LEGGINGS", "CHESTPLATE", "HELMET")) {
         HashMap<Enchantment, Integer> enchantments = new HashMap<>();
         enchantments.put(Enchantment.PROTECTION, protection);
         enchantments.put(Enchantment.UNBREAKING, 3);
         if (part.equals("BOOTS")) {
            enchantments.put(Enchantment.FEATHER_FALLING, 3);
         }

         armor[i++] = enchanted(Material.valueOf(tier + "_" + part), id, enchantments);
      }

      ItemStack chest = armor[2];
      if (id.equals("elytra")) {
         armor[2] = ench(Material.ELYTRA, id, Enchantment.UNBREAKING, 3);
      }
      ItemStack weapon = switch (id) {
         case "axe" -> ench(Material.DIAMOND_AXE, id, Enchantment.SHARPNESS, 4);
         case "bow" -> enchanted(Material.BOW, id, Map.of(Enchantment.POWER, 4, Enchantment.UNBREAKING, 3));
         case "trident" -> enchanted(Material.TRIDENT, id, Map.of(Enchantment.RIPTIDE, 3, Enchantment.UNBREAKING, 3));
         case "spear", "elytra" -> enchanted(Material.DIAMOND_SPEAR, id, Map.of(Enchantment.LUNGE, 2, Enchantment.SHARPNESS, 3));
         case "mace" -> enchanted(Material.MACE, id, Map.of(Enchantment.DENSITY, 4, Enchantment.WIND_BURST, 2, Enchantment.UNBREAKING, 3));
         case "nethpot" -> ench(Material.NETHERITE_SWORD, id, Enchantment.SHARPNESS, 4);
         default -> ench(Material.DIAMOND_SWORD, id, Enchantment.SHARPNESS, 4);
      };
      List<ItemStack> items = new ArrayList<>(
         List.of(weapon, item(Material.COOKED_BEEF, 24, id), item(Material.GOLDEN_APPLE, id.equals("nethpot") ? 3 : 4, id), item(Material.ENDER_PEARL, 4, id))
      );
      ItemStack offhand = Set.of("axe", "spear", "smp").contains(id) ? item(Material.SHIELD, 1, id) : null;
      if (Set.of("axe", "bow", "trident", "mace").contains(id)) {
         items.add(ench(Material.DIAMOND_SWORD, id, Enchantment.SHARPNESS, 2));
      }

      if (id.equals("bow")) {
         items.add(item(Material.ARROW, 48, id));
      }

      if (id.equals("trident")) {
         items.add(enchanted(Material.MACE, id, Map.of(Enchantment.WIND_BURST, 2, Enchantment.DENSITY, 2)));
      }

      if (Set.of("spear", "mace", "elytra", "trident").contains(id)) {
         items.add(item(Material.WIND_CHARGE, 16, id));
      }

      if (id.equals("elytra")) {
         ItemStack rocket = new ItemStack(Material.FIREWORK_ROCKET, 16);
         FireworkMeta meta = (FireworkMeta)rocket.getItemMeta();
         meta.setPower(1);
         rocket.setItemMeta(meta);
         items.addAll(List.of(chest, enchanted(Material.MACE, id, Map.of(Enchantment.DENSITY, 3, Enchantment.WIND_BURST, 1)), tag(rocket, id)));
      }

      if (id.equals("nethpot")) {
         offhand = item(Material.TOTEM_OF_UNDYING, 1, id);

         for (int n = 0; n < 8; n++) {
            items.add(potion(id, PotionType.STRONG_HEALING));
         }

         items.add(potion(id, PotionType.STRONG_SWIFTNESS));
         items.add(potion(id, PotionType.STRONG_STRENGTH));
      }

      if (id.equals("smp")) {
         items.addAll(
            List.of(
               enchanted(Material.CROSSBOW, id, Map.of(Enchantment.QUICK_CHARGE, 2, Enchantment.UNBREAKING, 3)),
               item(Material.ARROW, 24, id),
               item(Material.TOTEM_OF_UNDYING, 1, id)
            )
         );
      }

      return new SmpPvp28.Gear(armor, offhand, items);
   }

   static boolean empty(ItemStack i) {
      return i == null || i.getType().isAir();
   }

   boolean grant(Player p, SmpPvp28.Kit k) {
      if (this.near(p) && !this.blocked(p)) {
         if (!this.separateInventory()) {
            SmpCore.msg(p, "&cPvP-Inventare sind noch nicht getrennt eingerichtet.");
            return false;
         }

         if (!empty(p.getItemOnCursor())) {
            SmpCore.msg(p, "&cLeere zuerst den Mauszeiger.");
            return false;
         }

         this.applyPendingReset(p);
         SmpPvp28.Gear g = this.gear(k);
         PlayerInventory inv = p.getInventory();
         ItemStack[] storage = inv.getStorageContents();
         ItemStack[] armor = inv.getArmorContents();
         ItemStack off = inv.getItemInOffHand();

         for (int i = 0; i < storage.length; i++) {
            if (tagged(storage[i])) {
               storage[i] = null;
            }
         }

         List<ItemStack> add = new ArrayList<>(g.items());

         for (int n = 0; n < 4; n++) {
            if (!empty(armor[n]) && !tagged(armor[n])) {
               add.add(g.armor()[n]);
            } else {
               armor[n] = g.armor()[n];
            }
         }

         if (empty(off) || tagged(off)) {
            off = g.offhand();
         } else if (g.offhand() != null) {
            add.add(g.offhand());
         }

         for (ItemStack item : add) {
            int slot = -1;

            for (int n = 0; n < storage.length; n++) {
               if (empty(storage[n])) {
                  slot = n;
                  break;
               }
            }

            if (slot < 0) {
               SmpCore.msg(p, "&cDein Inventar hat nicht genügend Platz für dieses Kit.");
               return false;
            }

            storage[slot] = item;
         }

         inv.setStorageContents(storage);
         inv.setArmorContents(armor);
         inv.setItemInOffHand(off);
         SmpCore.msg(p, "&aDu hast das Kit &e" + k.name() + " &aerhalten!");
         return true;
      } else {
         SmpCore.msg(p, "&cKits erhältst du beim Kits-NPC außerhalb eines Kampfes.");
         return false;
      }
   }

   long resetRequired(UUID id) {
      return Math.max(this.data.getLong("kit-reset.all"), this.data.getLong(this.path(id) + ".kit-reset.requested"));
   }

   long nextReset() {
      long next = Math.max(System.currentTimeMillis(), this.data.getLong("kit-reset.sequence") + 1L);
      this.data.set("kit-reset.sequence", next);
      return next;
   }

   static int clearKit(Player p) {
      int cleared = 0;

      for (int i = 0; i < p.getInventory().getSize(); i++) {
         if (tagged(p.getInventory().getItem(i))) {
            p.getInventory().setItem(i, null);
            cleared++;
         }
      }

      if (tagged(p.getItemOnCursor())) {
         p.setItemOnCursor(null);
         cleared++;
      }

      return cleared;
   }

   void applyPendingReset(Player p) {
      if (this.pvp(p.getWorld())) {
         UUID id = p.getUniqueId();
         long wanted = this.resetRequired(id);
         if (wanted > this.data.getLong(this.path(id) + ".kit-reset.applied")) {
            clearKit(p);
            if (this.dialogs.remove(id) != null) {
               p.closeDialog();
            }

            this.data.set(this.path(id) + ".kit-reset.applied", wanted);
            this.save();
         }
      }
   }

   void scheduleReset(Player p) {
      Bukkit.getScheduler().runTaskLater(this.core, () -> {
         if (p.isOnline() && this.pvp(p.getWorld())) {
            this.applyPendingReset(p);
         }
      }, 2L);
   }

   boolean resetCommand(CommandSender sender, String[] args) {
      if (!this.core.ranks.admin(sender)) {
         return SmpCore.no(sender);
      }

      if (args.length == 2 && args[0].equalsIgnoreCase("reset")) {
         boolean all = Set.of("alle", "all", "*").contains(args[1].toLowerCase(Locale.ROOT));
         OfflinePlayer target = all ? null : this.core.known(args[1]);
         if (!all && target == null) {
            SmpCore.msg(sender, "&cUnbekannter Spieler.");
            return true;
         }

         long next = this.nextReset();
         if (all) {
            this.data.set("kit-reset.all", next);
         } else {
            this.data.set(this.path(target.getUniqueId()) + ".kit-reset.requested", next);
         }

         this.save();
         this.flushStats(true);
         if (!this.statsOK) {
            SmpCore.msg(sender, "&cKit-Reset konnte nicht sicher gespeichert werden. Bitte Konsole prüfen.");
            return true;
         }

         for (Player p : Bukkit.getOnlinePlayers()) {
            if (all || target.getUniqueId().equals(p.getUniqueId())) {
               this.applyPendingReset(p);
            }
         }

         this.flushStats(true);
         SmpCore.msg(
            sender,
            "&aPvP-Kit-Ausrüstung "
               + (all ? "aller Spieler" : "von &e" + (target.getName() == null ? args[1] : target.getName()))
               + " &azurückgesetzt. &7Offline beim nächsten PvP-Beitritt."
         );
         return true;
      } else {
         SmpCore.msg(sender, "&cNutze: &7/adminkits reset <Spieler|alle>");
         return true;
      }
   }

   List<String> resetTabs(CommandSender sender, String[] a) {
      if (!this.core.ranks.admin(sender)) {
         return List.of();
      }

      String prefix = a.length == 0 ? "" : a[a.length - 1].toLowerCase(Locale.ROOT);
      if (a.length == 1) {
         return "reset".startsWith(prefix) ? List.of("reset") : List.of();
      }

      if (a.length == 2 && a[0].equalsIgnoreCase("reset")) {
         Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
         names.add("alle");

         for (Player p : Bukkit.getOnlinePlayers()) {
            if (this.core.vanish == null || !this.core.vanish.hiddenName(sender, p.getName())) {
               names.add(p.getName());
            }
         }

         return names.stream().filter(x -> x.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
      } else {
         return List.of();
      }
   }

   void purge(Player p) {
      if (!this.pvp(p.getWorld())) {
         for (int i = 0; i < p.getInventory().getSize(); i++) {
            if (tagged(p.getInventory().getItem(i))) {
               p.getInventory().setItem(i, null);
            }
         }

         if (tagged(p.getItemOnCursor())) {
            p.setItemOnCursor(null);
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void drop(PlayerDropItemEvent e) {
      if (!this.pvp(e.getPlayer().getWorld()) && tagged(e.getItemDrop().getItemStack())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void pick(EntityPickupItemEvent e) {
      if (!this.pvp(e.getEntity().getWorld()) && tagged(e.getItem().getItemStack())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void hopper(InventoryPickupItemEvent e) {
      if (tagged(e.getItem().getItemStack())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void inventory(InventoryOpenEvent e) {
      if (e.getPlayer() instanceof Player p
         && this.pvp(p.getWorld())
         && e.getInventory().getType() != InventoryType.CRAFTING
         && e.getInventory().getType() != InventoryType.PLAYER
         && !this.core.ranks.modify.contains(p.getUniqueId())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void click(InventoryClickEvent e) {
      if (e.getWhoClicked() instanceof Player p) {
         Inventory var4 = e.getView().getTopInventory();
         if (this.pvp(p.getWorld()) && !this.modifying(p)) {
            if (var4.getType() != InventoryType.CRAFTING && var4.getType() != InventoryType.PLAYER) {
               if (e.getClickedInventory() == var4 || e.isShiftClick()) {
                  e.setCancelled(true);
               }
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void drag(InventoryDragEvent e) {
      Inventory top = e.getView().getTopInventory();
      if (e.getWhoClicked() instanceof Player p
         && this.pvp(p.getWorld())
         && !this.modifying(p)
         && top.getType() != InventoryType.CRAFTING
         && top.getType() != InventoryType.PLAYER
         && e.getRawSlots().stream().anyMatch(i -> i < top.getSize())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void craft(PrepareItemCraftEvent e) {
      if (Arrays.stream(e.getInventory().getMatrix()).anyMatch(SmpPvp28::tagged)) {
         e.getInventory().setResult(null);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void place(BlockPlaceEvent e) {
      if (tagged(e.getItemInHand())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void armorstand(PlayerArmorStandManipulateEvent e) {
      if (tagged(e.getPlayerItem()) || tagged(e.getArmorStandItem())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void sit(PlayerCommandPreprocessEvent e) {
      if (this.pvp(e.getPlayer().getWorld())) {
         String name = e.getMessage().substring(1).split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
         name = name.substring(name.lastIndexOf(58) + 1);
         if (Set.of("sit", "playsit").contains(name)) {
            e.setCancelled(true);
            SmpCore.msg(e.getPlayer(), "&cDas ist in PvP nicht verfügbar.");
         }
      }
   }

   void close() {
      this.dialogs.clear();
      this.removeHolograms();

      for (Player p : Bukkit.getOnlinePlayers()) {
         this.removeGlow(p);
         this.restore(p);
      }

      this.save();
      this.flushStats(true);
      this.statsWriter.shutdown();
   }

   record Anchor(Set<String> ids, Location location) {
   }

   record Board(Scoreboard previous, Scoreboard own, Objective objective) {
   }

   static final class DialogSession {
      final long expires = System.currentTimeMillis() + 600000L;
      final SmpPvp28.Kit kit;
      final boolean preview;
      final Map<String, ClickEvent<?>> callbacks = new HashMap<>();

      DialogSession(SmpPvp28.Kit kit, boolean preview) {
         this.kit = kit;
         this.preview = preview;
      }
   }

   record Gear(ItemStack[] armor, ItemStack offhand, List<ItemStack> items) {
      List<ItemStack> all() {
         List<ItemStack> out = new ArrayList<>(Arrays.asList(this.armor));
         if (this.offhand != null) {
            out.add(this.offhand);
         }

         out.addAll(this.items);
         return out;
      }
   }

   record Kit(String id, String name, Material icon, String symbol, String description) {
   }
}
