package de.maxzwo.tpodsmp;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import io.papermc.paper.adventure.PaperAdventure;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.packs.ResourcePack;

final class SmpPresentation35 implements Listener {
   static final String HANDLER = "tpod_smp_display35";
   static final Map<UUID, SmpPresentation35.Names> names = new ConcurrentHashMap<>();
   final SmpCore core;
   final Map<UUID, SmpPresentation35.Filter> filters = new HashMap<>();
   final Map<UUID, Channel> channels = new HashMap<>();
   boolean glyphs;

   SmpPresentation35(SmpCore c) {
      this.core = c;
      Bukkit.getPluginManager().registerEvents(this, c);

      for (Player p : Bukkit.getOnlinePlayers()) {
         this.install(p);
      }
   }

   static String normalizeHex(String s) {
      return s.replaceAll("(?i)&x&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])", "&#$1$2$3$4$5$6");
   }

   static Component straight(Component c) {
      return c.decoration(TextDecoration.ITALIC, false).children(c.children().stream().map(SmpPresentation35::straight).toList());
   }

   static boolean stablePack(Ranks ranks) {
      SmpCore c = ranks.core;
      ResourcePack p = c.getServer().getServerResourcePack();
      if (p != null && !p.getUrl().isBlank() && "30643de23ecfd104726120e6767db0bb32d88bcd".equalsIgnoreCase(p.getHash())) {
         return true;
      }

      if (!c.getConfig().getString("resource-pack.url", "").isBlank()
         && "30643de23ecfd104726120e6767db0bb32d88bcd".equalsIgnoreCase(c.getConfig().getString("resource-pack.sha1", ""))) {
         return true;
      }

      if (c.presentation35 != null) {
         if (!c.presentation35.glyphs && Bukkit.getOnlinePlayers().stream().anyMatch(c::javaPack)) {
            c.presentation35.glyphs = true;
         }

         return c.presentation35.glyphs;
      } else {
         return Bukkit.getOnlinePlayers().stream().anyMatch(c::javaPack);
      }
   }

   static String mode(SmpCore c, Player p, boolean pack) {
      return c.vanish != null && c.vanish.active(p)
         ? (pack ? " &f\ue326" : " &8&lVANISH")
         : (c.stream != null && c.stream.active(p) ? (pack ? " &f\ue327" : " &sSTREAMING") : "");
   }

   static Component name(Ranks r, Player p, boolean pack) {
      return Component.empty().append(straight(Style.text(r.badge(p, pack) + " &f" + p.getName() + mode(r.core, p, pack))));
   }

   static void refresh(Ranks r, Player p) {
      SmpCore c = r.core;
      boolean shared = stablePack(r);
      String badge = r.badge(p, shared);
      if (c.nameTags != null) {
         c.nameTags.update(p, badge);
      }

      Component plain = name(r, p, false);
      Component packed = name(r, p, true);
      names.put(p.getUniqueId(), new SmpPresentation35.Names(PaperAdventure.asVanilla(plain), PaperAdventure.asVanilla(packed)));
      if (!Bukkit.getPluginManager().isPluginEnabled("TAB") || c.getConfig().getBoolean("tab.native", false) || !c.tab(p, badge)) {
         Component desired = shared ? packed : plain;
         if (!desired.equals(p.playerListName())) {
            p.playerListName(desired);
         }

         if (p.getPlayerListOrder() != r.rank(p) + 1) {
            p.setPlayerListOrder(r.rank(p) + 1);
         }

         p.sendPlayerListHeaderAndFooter(Style.text(Presentation105.header(c, p)), Style.text(Presentation105.footer(c, p)));
      }
   }

   static boolean advancement(net.minecraft.network.chat.Component c) {
      if (c.getContents() instanceof TranslatableContents t) {
         String key = t.getKey();
         if (key.startsWith("commands.advancement.") || key.startsWith("chat.type.advancement.")) {
            return true;
         }

         for (Object arg : t.getArgs()) {
            if (arg instanceof net.minecraft.network.chat.Component n && advancement(n)) {
               return true;
            }
         }
      }

      for (net.minecraft.network.chat.Component sibling : c.getSiblings()) {
         if (advancement(sibling)) {
            return true;
         }
      }

      return false;
   }

   void install(Player p) {
      if (p instanceof CraftPlayer cp && !this.filters.containsKey(p.getUniqueId())) {
         Channel ch = cp.getHandle().connection.connection.channel;
         if (ch != null) {
            SmpPresentation35.Filter f = new SmpPresentation35.Filter();
            f.packed = this.core.javaPack(p);
            UUID id = p.getUniqueId();
            this.filters.put(id, f);
            this.channels.put(id, ch);
            ch.eventLoop().execute(() -> {
               if (ch.isActive() && ch.pipeline().get("tpod_smp_display35") == null && ch.pipeline().get("packet_handler") != null) {
                  ch.pipeline().addBefore("packet_handler", "tpod_smp_display35", f);
               }
            });
         }
      }
   }

   void update(Player p) {
      SmpPresentation35.Filter f = this.filters.get(p.getUniqueId());
      if (f != null) {
         f.packed = this.core.javaPack(p);
      }

      for (Player member : Bukkit.getOnlinePlayers()) {
         this.core.ranks.refresh(member);
      }

      if (p instanceof CraftPlayer cp) {
         List<ServerPlayer> players = Bukkit.getOnlinePlayers()
            .stream()
            .filter(member -> p.canSee(member))
            .filter(CraftPlayer.class::isInstance)
            .map(CraftPlayer.class::cast)
            .<ServerPlayer>map(CraftPlayer::getHandle)
            .toList();
         if (!players.isEmpty()) {
            cp.getHandle().connection.send(new ClientboundPlayerInfoUpdatePacket(EnumSet.of(Action.UPDATE_DISPLAY_NAME), players));
         }
      }

      if (this.core.pvp != null) {
         this.core.pvp.nextLeaderboardRefresh = 0L;
      }
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void join(PlayerJoinEvent e) {
      this.install(e.getPlayer());
      this.core.sendPack(e.getPlayer());
      Bukkit.getScheduler().runTask(this.core, () -> {
         if (e.getPlayer().isOnline()) {
            this.update(e.getPlayer());
         }
      });
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void quit(PlayerQuitEvent e) {
      this.remove(e.getPlayer().getUniqueId());
      names.remove(e.getPlayer().getUniqueId());
   }

   void remove(UUID id) {
      this.filters.remove(id);
      Channel ch = this.channels.remove(id);
      if (ch != null) {
         ch.eventLoop().execute(() -> {
            if (ch.pipeline().get("tpod_smp_display35") != null) {
               ch.pipeline().remove("tpod_smp_display35");
            }
         });
      }
   }

   void close() {
      for (UUID id : List.copyOf(this.filters.keySet())) {
         this.remove(id);
      }

      names.clear();
   }

   static final class Filter extends ChannelDuplexHandler {
      volatile boolean packed;

      public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
         if (msg instanceof ClientboundSystemChatPacket packet) {
            if (SmpPresentation35.advancement(packet.content())) {
               promise.trySuccess();
               return;
            }

            net.minecraft.network.chat.Component content = SmpChat36.straightFeedback(packet.content());
            if (content != packet.content()) {
               msg = new ClientboundSystemChatPacket(content, packet.overlay());
            }
         }

         if (msg instanceof ClientboundPlayerInfoUpdatePacket packet && packet.actions().contains(Action.UPDATE_DISPLAY_NAME)) {
            ArrayList<Entry> entries = new ArrayList<>(packet.entries().size());
            boolean changed = false;

            for (Entry e : packet.entries()) {
               SmpPresentation35.Names n = SmpPresentation35.names.get(e.profileId());
               if (n == null) {
                  entries.add(e);
               } else {
                  net.minecraft.network.chat.Component display = this.packed ? n.packed() : n.plain();
                  entries.add(
                     new Entry(e.profileId(), e.profile(), e.listed(), e.latency(), e.gameMode(), display, e.showHat(), e.listOrder(), e.chatSession())
                  );
                  changed = true;
               }
            }

            if (changed) {
               msg = new ClientboundPlayerInfoUpdatePacket(packet.actions(), entries);
            }
         }

         super.write(ctx, msg, promise);
      }
   }

   record Names(net.minecraft.network.chat.Component plain, net.minecraft.network.chat.Component packed) {
   }
}
