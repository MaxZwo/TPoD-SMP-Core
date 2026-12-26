package de.maxzwo.tpodsmp;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogBase.DialogAfterAction;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry.Builder;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.time.Duration;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

final class SmpUtilities34 implements Listener {
   static final Set<String> COMMANDS = Set.of("bug", "support", "ping", "teamchat", "teamlist");
   final SmpCore core;
   final Map<UUID, BukkitTask> pings = new HashMap<>();

   SmpUtilities34(SmpCore core) {
      this.core = core;
      Bukkit.getPluginManager().registerEvents(this, core);
   }

   static boolean staff(int rank) {
      return rank >= 5;
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void join(PlayerJoinEvent e) {
      e.joinMessage(null);
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void leave(PlayerQuitEvent e) {
      e.quitMessage(null);
      this.cancel(e.getPlayer().getUniqueId());
      if (this.core.modeLabels != null) {
         this.core.modeLabels.remove(e.getPlayer().getUniqueId());
      }
   }

   void cancel(UUID id) {
      BukkitTask task = this.pings.remove(id);
      if (task != null) {
         task.cancel();
      }
   }

   void close() {
      this.pings.values().forEach(BukkitTask::cancel);
      this.pings.clear();
   }

   boolean command(CommandSender s, String n, String[] a) {
      if ((n.equals("teamchat") || n.equals("teamlist")) && !staff(this.core.ranks.rank(s))) {
         return SmpCore.no(s);
      }

      if (n.equals("teamchat")) {
         if (a.length == 0) {
            CommandMessages106.usage(s, "/teamchat <Nachricht>");
            return true;
         }

         String name = s instanceof Player p ? Ranks.COLORS[this.core.ranks.rank(p)] + p.getName() : "&cKonsole";
         Component msg = Style.text("&c&lTC &7► " + name + " &8» &r").append(Component.text(String.join(" ", a)));

         for (Player p : Bukkit.getOnlinePlayers()) {
            if (staff(this.core.ranks.rank(p))) {
               p.sendMessage(msg);
            }
         }

         if (!(s instanceof Player)) {
            s.sendMessage(msg);
         }

         return true;
      } else {
         if (a.length != 0) {
            CommandMessages106.usage(s, "/" + n);
            return true;
         }

         if (n.equals("teamlist")) {
            this.teamlist(s);
            return true;
         }

         if (s instanceof Player p) {
            if (n.equals("ping")) {
               this.ping(p);
            } else {
               p.showDialog(helpDialog(n.equals("bug")));
            }

            return true;
         } else {
            return SmpCore.no(s);
         }
      }
   }

   void teamlist(CommandSender s) {
      List<? extends Player> online = Bukkit.getOnlinePlayers()
         .stream()
         .filter(px -> staff(this.core.ranks.rank(px)) && !this.core.vanish.hidden(s, px))
         .sorted(Comparator.<Player>comparingInt(px -> this.core.ranks.rank(px)).reversed().thenComparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
         .toList();
      boolean pack = s instanceof Player p && this.core.javaPack(p);
      SmpCore.msg(s, "\n&8---- &aVerfügbare Teammitglieder &7&l[&a" + online.size() + "&7&l] &8----\n");

      for (Player p : online) {
         String mode = this.core.vanish.active(p)
            ? (pack ? "&f\ue326" : "&8&lVANISH")
            : (this.core.stream.active(p) ? (pack ? "&f\ue327" : "&sSTREAMING") : "");
         SmpCore.msg(s, "&8► " + this.core.ranks.badge(p, pack) + " &f" + p.getName() + (mode.isEmpty() ? "" : " " + mode));
      }

      SmpCore.msg(s, "\n&8-----------------------------------\n");
   }

   static String pingColor(int ms) {
      return ms < 80 ? "&a" : (ms < 150 ? "&e" : "&c");
   }

   static String pingLine(int ms, String stage) {
      return "&8► " + pingColor(ms) + ms + "ms &8(&b" + stage + "&8)";
   }

   void ping(Player p) {
      UUID id = p.getUniqueId();
      if (this.pings.containsKey(id)) {
         SmpCore.msg(p, "&cEs läuft im Moment bereits ein Pingcheck!");
      } else {
         int[] count = new int[]{0};
         int[] sum = new int[]{0};
         BukkitTask task = Bukkit.getScheduler().runTaskTimer(this.core, () -> {
            if (!p.isOnline()) {
               this.cancel(id);
            } else {
               int sample = Math.max(0, p.getPing());
               if (count[0] < 5) {
                  sum[0] += sample;
                  count[0]++;
                  pingTitle(p, pingLine(sample, count[0] + "/5"));
               } else {
                  pingTitle(p, pingLine(Math.round(sum[0] / 5.0F), "Durchschnitt"));
                  this.cancel(id);
               }
            }
         }, 0L, 20L);
         this.pings.put(id, task);
      }
   }

   static void pingTitle(Player p, String line) {
      p.showTitle(
         Title.title(Style.text("&fDein Ping"), Style.text(line), Times.times(Duration.ofMillis(100L), Duration.ofMillis(2100L), Duration.ofMillis(300L)))
      );
   }

   static DialogBody plain(String s) {
      return DialogBody.plainMessage(Style.text(s).decoration(TextDecoration.ITALIC, false), 560);
   }

   static Dialog helpDialog(boolean bug) {
      List<DialogBody> body = bug
         ? List.of(
            plain("&eDu hast einen Fehler gefunden?\n&fOder eine Funktion läuft nicht so, wie sie soll?"),
            plain(
               "&fBitte melde den Fehler in einem &eSupport-Ticket &fauf unserem &9Discord\n&foder kontaktiere ein &eTeam-Mitglied &fprivat per &e/msg &foder über &9Discord&f."
            ),
            plain("&7Wir sind stets bemüht, TPoD möglichst fehlerfrei zu halten und\n&7gemeldete Probleme schnellstmöglich zu beheben."),
            plain(
               "&fHandelt es sich um einen &cschwerwiegenden Fehler&f, melde diesen\n&fbitte &cumgehend &fund teile ihn &cnicht &föffentlich. Je schneller wir davon\n&ferfahren, desto schneller können wir reagieren."
            ),
            plain("&#2E8B3CFür die Meldung schwerwiegender Fehler zeigen wir uns\nselbstverständlich auch mit einer kleinen Belohnung erkenntlich. ◕‿◕")
         )
         : List.of(
            plain("&eDu benötigst Hilfe?"),
            plain("&fBei Fragen oder Problemen kannst du jederzeit ein &eTeam-Mitglied\n&fprivat per &e/msg &fanschreiben."),
            plain(
               "&fFür ausführlichere Anliegen empfehlen wir dir, ein &eSupport-Ticket\n&fauf unserem &9Discord &fzu erstellen. Dort kann sich unser Team in\n&fRuhe um dein Anliegen kümmern."
            ),
            plain("&7Bitte beschreibe dein Anliegen möglichst genau, damit wir dir\n&7schnellstmöglich helfen können.")
         );
      int width = bug ? 250 : 240;
      ActionButton link = ActionButton.create(
         Style.text("&f➜ &9Zum Discord"), null, width, DialogAction.staticAction(ClickEvent.openUrl("https://discord.gg/BYWewmdskT"))
      );
      ActionButton exit = ActionButton.create(Style.text("&aVerstanden"), null, width, null);
      return Dialog.create(
         f -> ((Builder)f.empty())
            .base(DialogBase.create(Component.empty(), null, true, false, DialogAfterAction.CLOSE, body, List.of()))
            .type(DialogType.multiAction(List.of(link), exit, 1))
      );
   }
}
