package de.maxzwo.tpodsmp;

import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput.MultilineOptions;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent.Result;
import org.bukkit.plugin.Plugin;

final class Punishments implements Listener {
   final SmpCore core;
   final Path path;
   final YamlConfiguration data;
   final ModerationDialogs109 ui;
   final Set<String> commands = Set.of("ban", "tempban", "unban", "mute", "tempmute", "unmute", "kick", "warn", "history", "chatclear");
   volatile List<Punishments.Penalty> cache = List.of();
   final Map<UUID, Long> muteNotice = new ConcurrentHashMap<>();

   Punishments(SmpCore var1) {
      this.core = var1;
      this.path = var1.dir().resolve("punishments.yml");
      this.data = Store.load(this.path);
      this.ui = new ModerationDialogs109(var1);
      this.refresh();
   }

   void refresh() {
      ArrayList var1 = new ArrayList();
      ConfigurationSection var2 = this.data.getConfigurationSection("cases");
      if (var2 != null) {
         for (String var4 : var2.getKeys(false)) {
            String var5 = "cases." + var4 + ".";
            if (!this.data.getBoolean(var5 + "deleted")) {
               var1.add(
                  new Punishments.Penalty(
                     Long.parseLong(var4),
                     UUID.fromString(this.data.getString(var5 + "uuid")),
                     this.data.getString(var5 + "type"),
                     this.data.getLong(var5 + "until"),
                     this.data.getString(var5 + "reason"),
                     this.data.getString(var5 + "actor"),
                     this.data.getBoolean(var5 + "revoked")
                  )
               );
            }
         }
      }

      this.cache = List.copyOf(var1);
   }

   Punishments.Penalty active(UUID var1, String var2) {
      long var3 = System.currentTimeMillis();
      return this.cache
         .stream()
         .filter(var4 -> var4.target.equals(var1) && var4.type.equals(var2) && !var4.revoked && (var4.until == -1L || var4.until > var3))
         .max(Comparator.comparingLong(Punishments.Penalty::number))
         .orElse(null);
   }

   static long duration(String var0) {
      if (!var0.matches("[1-9][0-9]{0,5}[mhdw]")) {
         throw new IllegalArgumentException("Dauer: z.B. 30m, 2h, 7d oder 1w");
      }

      long var1 = Long.parseLong(var0.substring(0, var0.length() - 1));

      return Math.multiplyExact(var1, switch (var0.charAt(var0.length() - 1)) {
         case 'd' -> 86400000L;
         case 'h' -> 3600000L;
         case 'm' -> 60000L;
         default -> 604800000L;
      });
   }

   static String kind(String var0) {
      return switch (var0) {
         case "ban" -> "Netzwerksperre";
         case "mute" -> "Chatsperre";
         case "warn" -> "Ermahnung";
         case "kick" -> "Kick";
         default -> var0;
      };
   }

   static String date(long var0) {
      return var0 < 0L
         ? "Permanent"
         : DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'", Locale.GERMANY).withZone(ZoneId.of("Europe/Berlin")).format(Instant.ofEpochMilli(var0));
   }

   static String durationText(long var0) {
      if (var0 <= 0L) {
         return "Permanent";
      }

      long[] var2 = new long[]{31536000L, 2592000L, 86400L, 3600L, 60L, 1L};
      String[] var3 = new String[]{"Jahr", "Monat", "Tag", "Stunde", "Minute", "Sekunde"};
      String[] var4 = new String[]{"Jahre", "Monate", "Tage", "Stunden", "Minuten", "Sekunden"};
      ArrayList var5 = new ArrayList();

      for (int var6 = 0; var6 < var2.length && var5.size() < 2; var6++) {
         long var7 = var0 / var2[var6];
         var0 %= var2[var6];
         if (var7 > 0L) {
            var5.add(var7 + " " + (var7 == 1L ? var3[var6] : var4[var6]));
         }
      }

      return String.join(" & ", var5);
   }

   static String remaining(Punishments.Penalty var0) {
      return var0.until < 0L
         ? "Permanent"
         : (var0.until <= System.currentTimeMillis() ? "Abgelaufen" : durationText((var0.until - System.currentTimeMillis() + 999L) / 1000L));
   }

   String screen(Punishments.Penalty var1) {
      boolean var2 = var1.type.equals("ban");
      return "&c&lTPoD Netzwerk\n\n&7Du wurdest &e"
         + (var1.until < 0L ? "permanent" : "zeitlich")
         + " &7von einem Team-Mitglied "
         + (var2 ? "gesperrt" : "im Chat stummgeschaltet")
         + ".\n\n&7"
         + (var2 ? "Gesperrt" : "Stummgeschaltet")
         + " bis: &e&o"
         + date(var1.until)
         + "\n\n&7Grund der "
         + (var2 ? "Sperre" : "Chatsperre")
         + ": &c"
         + var1.reason
         + "\n\n&7Die Sperre war ungerechtfertigt?\n&7&oSchreibe einen "
         + (var2 ? "Entbannungsantrag" : "Entstummungsantrag")
         + ":\n&chttps://discord.gg/BYWewmdskT";
   }

   List<Punishments.Reason> reasons(String var1) {
      ConfigurationSection var2 = this.core.getConfig().getConfigurationSection("moderation.reasons." + var1);
      if (var2 == null) {
         return List.of();
      }

      ArrayList var3 = new ArrayList();

      for (String var5 : var2.getKeys(false)) {
         List var6 = var2.getLongList(var5 + ".durations-seconds");
         if (!var6.isEmpty() && var6.stream().allMatch(var0 -> var0 >= 0L && var0 <= 315360000L)) {
            var3.add(new Punishments.Reason(var5, var1, var2.getString(var5 + ".label", var5), List.copyOf(var6)));
         }
      }

      return var3;
   }

   long previous(UUID var1, Punishments.Reason var2) {
      return this.cache
         .stream()
         .filter(var2x -> var2x.target.equals(var1) && var2x.type.equals(var2.type) && !var2x.revoked)
         .filter(
            var2x -> var2.id.equals(this.data.getString("cases." + var2x.number + ".reason-id"))
               || !this.data.contains("cases." + var2x.number + ".reason-id") && var2.label.equalsIgnoreCase(var2x.reason)
         )
         .count();
   }

   long tier(Punishments.Reason var1, long var2) {
      return var1.durations.get((int)Math.min(var2, var1.durations.size() - 1));
   }

   void guard(CommandSender var1, UUID var2) {
      if (this.core.ranks.rank(var1) < 5 || var1 instanceof Player && this.core.ranks.rank(var2) >= this.core.ranks.rank(var1)) {
         throw new IllegalArgumentException("Dieser Rang ist geschützt.");
      }
   }

   void reportGuard(Player var1, UUID var2, long var3) {
      if (var3 > 0L) {
         this.core.reports.requireOwner(var1, var3);
         if (!this.core.reports.uid(var3, "target").equals(var2)) {
            throw new IllegalStateException("Dieser Report gehört zu einem anderen Spieler.");
         }
      }
   }

   Punishments.Target target(String var1) {
      OfflinePlayer var2 = this.core.known(var1);
      if (var2 != null && var2.getName() != null) {
         return new Punishments.Target(var2.getUniqueId(), var2.getName());
      }

      LinkedHashMap var3 = new LinkedHashMap();
      ConfigurationSection var4 = this.data.getConfigurationSection("cases");
      if (var4 != null) {
         for (String var6 : var4.getKeys(false)) {
            String var7 = "cases." + var6 + ".";
            String var8 = this.data.getString(var7 + "name");
            String var9 = this.data.getString(var7 + "uuid");
            if (var8 != null && var9 != null) {
               try {
                  UUID var10 = UUID.fromString(var9);
                  if (var1.equalsIgnoreCase(var8) || var1.equalsIgnoreCase(var10.toString())) {
                     var3.put(var10, var8);
                  }
               } catch (IllegalArgumentException var15) {
               }
            }
         }
      }

      ConfigurationSection var16 = this.core.reports == null ? null : this.core.reports.data.getConfigurationSection("reports");
      if (var16 != null) {
         for (String var19 : var16.getKeys(false)) {
            for (String var21 : List.of("target", "reporter")) {
               String var22 = "reports." + var19 + ".";
               String var11 = this.core.reports.data.getString(var22 + var21 + "-name");
               String var12 = this.core.reports.data.getString(var22 + var21);
               if (var11 != null && var12 != null) {
                  try {
                     UUID var13 = UUID.fromString(var12);
                     if (var1.equalsIgnoreCase(var11) || var1.equalsIgnoreCase(var13.toString())) {
                        var3.put(var13, var11);
                     }
                  } catch (IllegalArgumentException var14) {
                  }
               }
            }
         }
      }

      if (var3.size() == 1) {
         Entry var18 = (Entry)var3.entrySet().iterator().next();
         return new Punishments.Target((UUID)var18.getKey(), (String)var18.getValue());
      } else {
         return var2 == null ? null : new Punishments.Target(var2.getUniqueId(), var1);
      }
   }

   void command(CommandSender var1, String var2, String[] var3) {
      if (this.core.ranks.rank(var1) < 5) {
         SmpCore.no(var1);
      } else if (var2.equals("chatclear")) {
         if (var3.length > 0) {
            throw new IllegalArgumentException("/chatclear");
         }

         for (Player var13 : Bukkit.getOnlinePlayers()) {
            SmpCore.msg(
               var13,
               "\n".repeat(Math.max(250, Math.min(1000, this.core.getConfig().getInt("moderation.chatclear-lines", 250))))
                  + (var1.equals(var13) ? "&aChat erfolgreich geleert!" : "&e&oDer Chat wurde geleert.")
            );
         }
      } else {
         if (var3.length == 0) {
            throw new IllegalArgumentException("/" + var2 + " <Spieler>");
         }

         Punishments.Target var4 = this.target(var3[0]);
         if (var4 == null) {
            throw new IllegalArgumentException("Unbekannter Spieler.");
         }

         UUID var5 = var4.id;
         String var6 = var4.name;
         boolean var7 = var1 instanceof Player var8 && !this.core.bedrock(var8.getUniqueId());
         if (var2.equals("history")) {
            if (var7) {
               Player var17 = (Player)var1;
               if (var3.length == 1) {
                  this.history(var17, var5, var6, 0);
               } else {
                  if (var3.length < 3) {
                     throw new IllegalArgumentException("/history <Spieler>");
                  }

                  switch (var3[1]) {
                     case "page":
                        this.history(var17, var5, var6, Integer.parseInt(var3[2]));
                        break;
                     case "entry":
                        this.entry(var17, var5, var6, Long.parseLong(var3[2]), var3.length > 3 ? Integer.parseInt(var3[3]) : 0);
                        break;
                     case "comments":
                        this.comments(var17, var5, var6, Integer.parseInt(var3[2]));
                        break;
                     case "comment-delete":
                        this.deleteComment(var17, var5, var6, Long.parseLong(var3[2]), var3.length > 3 ? Integer.parseInt(var3[3]) : 0);
                        break;
                     default:
                        throw new IllegalArgumentException("/history <Spieler>");
                  }
               }
            } else {
               this.historyChat(var1, var5, var6);
            }
         } else {
            this.guard(var1, var5);
            if (var2.startsWith("un")) {
               if (var3.length != 1) {
                  throw new IllegalArgumentException("/" + var2 + " <Spieler>");
               }

               Punishments.Penalty var16 = this.active(var5, var2.substring(2));
               if (var16 == null) {
                  throw new IllegalArgumentException("Für diesen Spieler besteht keine aktive " + kind(var2.substring(2)) + ".");
               }

               if (var7) {
                  this.revokeDialog((Player)var1, var5, var6, var16);
               } else {
                  this.revoke(var1, var5, var16);
               }
            } else if (Set.of("ban", "mute", "warn").contains(var2) && var3.length == 1) {
               if (var7) {
                  this.choose((Player)var1, var5, var6, var2, 0L);
               } else {
                  SmpCore.msg(var1, "&7Gründe: &e" + String.join(", ", this.reasons(var2).stream().map(Punishments.Reason::id).toList()));
                  CommandMessages106.usage(var1, "/" + var2 + " <Spieler> <Grund-ID>");
               }
            } else {
               if (Set.of("ban", "mute", "warn").contains(var2)) {
                  Punishments.Reason var14 = this.reasons(var2).stream().filter(var1x -> var1x.id.equalsIgnoreCase(var3[1])).findFirst().orElse(null);
                  if (var14 != null) {
                     if (var7) {
                        this.confirm((Player)var1, var5, var6, var14, 0L);
                        return;
                     }

                     long var18 = this.tier(var14, this.previous(var5, var14));
                     this.record(var1, var5, var6, var2, var14.id, var14.label, var18 == 0L ? -1L : System.currentTimeMillis() + var18 * 1000L);
                     return;
                  }

                  if (var1 instanceof Player) {
                     throw new IllegalArgumentException("/" + var2 + " <Spieler> (Grund auswählen)");
                  }
               }

               int var15 = var2.startsWith("temp") ? 2 : 1;
               if (var3.length <= var15) {
                  throw new IllegalArgumentException("/" + var2 + " <Spieler> " + (var15 == 2 ? "<Dauer> " : "") + "<Grund>");
               }

               long var9 = var15 == 2 ? System.currentTimeMillis() + duration(var3[1]) : -1L;
               String var11 = ModerationDialogs109.clean(String.join(" ", Arrays.copyOfRange(var3, var15, var3.length)), 160);
               if (var11.isBlank()) {
                  throw new IllegalArgumentException("Bitte gib einen Grund an.");
               }

               this.record(var1, var5, var6, var2.replaceFirst("^temp", ""), null, var11, var9);
            }
         }
      }
   }

   void choose(Player var1, UUID var2, String var3, String var4, long var5) {
      this.guard(var1, var2);
      this.reportGuard(var1, var2, var5);
      ArrayList var7 = new ArrayList();

      for (Punishments.Reason var9 : this.reasons(var4)) {
         var7.add(this.ui.button(var1, "&f" + var9.label, 5, (var6, var7x) -> this.confirm(var6, var2, var3, var9, var5)));
      }

      ModerationDialogs109 var10000 = this.ui;

      var10000.show(
         var1,
         switch (var4) {
            case "ban" -> "&cSpieler sperren";
            case "mute" -> "&6Spieler stummschalten";
            default -> "&eSpieler ermahnen";
         },
         List.of(this.ui.body("&7Spieler: " + this.ui.colored(var2, var3) + "\n&7Wähle den Grund aus. Die Dauer richtet sich nach der Spielerakte.")),
         List.of(),
         var7,
         this.ui.close(var1)
      );
   }

   void confirm(Player var1, UUID var2, String var3, Punishments.Reason var4, long var5) {
      this.guard(var1, var2);
      this.reportGuard(var1, var2, var5);
      long var7 = this.previous(var2, var4);
      long var9 = this.tier(var4, var7);
      this.ui
         .show(
            var1,
            "&cMaßnahme bestätigen",
            List.of(
               this.ui
                  .body(
                     "&7Spieler: "
                        + this.ui.colored(var2, var3)
                        + "\n&7Grund: &c"
                        + var4.label
                        + "\n&7Bisherige Strafen für diesen Grund: &e"
                        + var7
                        + "\n&7Dauer: &e"
                        + (var4.type.equals("warn") ? "Ermahnung" : durationText(var9))
                        + "\n\n&7Die Maßnahme wird in der Spielerakte gespeichert."
                  )
            ),
            List.of(DialogInput.text("reason", 300, Style.text("Grund (änderbar)"), true, var4.label, 160, null)),
            List.of(
               this.ui
                  .button(
                     var1,
                     "&cJetzt bestätigen",
                     5,
                     (var10, var11) -> {
                        this.guard(var10, var2);
                        this.reportGuard(var10, var2, var5);
                        Punishments.Reason var12 = this.reasons(var4.type)
                           .stream()
                           .filter(var1xx -> var1xx.id.equals(var4.id))
                           .findFirst()
                           .orElseThrow(() -> new IllegalStateException("Grund wurde geändert."));
                        if (this.previous(var2, var12) == var7 && this.tier(var12, var7) == var9) {
                           String var13 = ModerationDialogs109.clean(var11.getText("reason"), 160);
                           if (var13.isBlank()) {
                              SmpCore.msg(var10, "&cBitte gib einen Grund an.");
                              this.confirm(var10, var2, var3, var12, var5);
                           } else {
                              this.record(var10, var2, var3, var4.type, var4.id, var13, var9 == 0L ? -1L : System.currentTimeMillis() + var9 * 1000L);
                              if (var5 > 0L) {
                                 this.core.reports.resolve(var10, var5, "punished");
                              }
                           }
                        } else {
                           SmpCore.msg(var10, "&eDie Spielerakte hat sich geändert. Bitte prüfe die neue Strafdauer.");
                           this.confirm(var10, var2, var3, var12, var5);
                        }
                     }
                  )
            ),
            this.ui.button(var1, "Abbrechen", 5, (var6, var7x) -> this.choose(var6, var2, var3, var4.type, var5))
         );
   }

   Punishments.Penalty record(CommandSender var1, UUID var2, String var3, String var4, String var5, String var6, long var7) {
      this.guard(var1, var2);
      if (var4.equals("kick") && Bukkit.getPlayer(var2) == null) {
         throw new IllegalArgumentException("Dieser Spieler ist aktuell nicht online!");
      }

      if (!Set.of("ban", "mute", "warn", "kick").contains(var4)) {
         throw new IllegalArgumentException("Unbekannte Maßnahme.");
      }

      if ((var4.equals("ban") || var4.equals("mute")) && this.active(var2, var4) != null) {
         throw new IllegalArgumentException("Dieser Spieler hat bereits eine aktive " + kind(var4) + ".");
      }

      long var9 = Store.nextId(this.data, "next", "cases");
      String var11 = "cases." + var9 + ".";
      this.data.set(var11 + "uuid", var2.toString());
      this.data.set(var11 + "name", var3);
      this.data.set(var11 + "type", var4);
      this.data.set(var11 + "until", var7);
      this.data.set(var11 + "reason", var6);
      this.data.set(var11 + "reason-id", var5);
      this.data.set(var11 + "actor", var1.getName());
      if (var1 instanceof Player var12) {
         this.data.set(var11 + "actor-uuid", var12.getUniqueId().toString());
      }

      this.data.set(var11 + "created", System.currentTimeMillis());
      if (var4.equals("warn") || var4.equals("mute")) {
         this.data.set(var11 + "notice-pending", true);
      }

      Store.save(this.data, this.path);
      this.refresh();
      Punishments.Penalty var14 = this.cache.stream().filter(var2x -> var2x.number == var9).findFirst().orElseThrow();
      Player var13 = Bukkit.getPlayer(var2);
      if (var13 != null) {
         if (var4.equals("ban")) {
            var13.kick(Style.text(this.screen(var14)));
         } else if (var4.equals("kick")) {
            var13.kick(Style.text("&cDu wurdest vom Netzwerk gekickt!\n\n&7Grund: &c" + var6));
         } else {
            this.showPenalty(var13, var14);
            this.data.set(var11 + "notice-pending", false);
            Store.save(this.data, this.path);
         }
      }

      SmpCore.msg(var1, "&8► &aDie Maßnahme für &f" + var3 + " &awurde gespeichert.");
      return var14;
   }

   void showPenalty(Player var1, Punishments.Penalty var2) {
      boolean var3 = var2.type.equals("warn");
      var1.showTitle(
         Title.title(
            Style.text(var3 ? "&cDu wurdest ermahnt!" : "&cDu bist gestummt!"),
            Style.text("&c" + var2.reason + (var3 ? "" : " &8(&e" + remaining(var2) + "&8)")),
            Times.times(Duration.ofMillis(250L), Duration.ofMillis(5000L), Duration.ofMillis(750L))
         )
      );
      if (!var3) {
         SmpCore.msg(var1, this.screen(var2));
      }
   }

   void revokeDialog(Player var1, UUID var2, String var3, Punishments.Penalty var4) {
      this.ui
         .show(
            var1,
            "&eStrafe aufheben?",
            List.of(this.ui.body("&7Spieler: " + this.ui.colored(var2, var3) + "\n&7Grund: &c" + var4.reason + "\n&7Bis: &e" + date(var4.until))),
            List.of(),
            List.of(this.ui.button(var1, "&aAufheben", 5, (var3x, var4x) -> this.revoke(var3x, var2, var4))),
            this.ui.close(var1)
         );
   }

   void revoke(CommandSender var1, UUID var2, Punishments.Penalty var3) {
      this.guard(var1, var2);
      Punishments.Penalty var4 = this.active(var2, var3.type);
      if (var4 != null && var4.number == var3.number) {
         for (Punishments.Penalty var6 : this.cache) {
            if (var6.target.equals(var2) && var6.type.equals(var3.type) && !var6.revoked && (var6.until < 0L || var6.until > System.currentTimeMillis())) {
               this.data.set("cases." + var6.number + ".revoked", true);
               this.data.set("cases." + var6.number + ".revoked-by", var1.getName());
               this.data.set("cases." + var6.number + ".notice-pending", false);
            }
         }

         Store.save(this.data, this.path);
         this.refresh();
         this.muteNotice.remove(var2);
         SmpCore.msg(var1, "&8► &aDie Strafe wurde aufgehoben.");
         Player var7 = Bukkit.getPlayer(var2);
         if (var7 != null) {
            SmpCore.msg(var7, "&8► &aDeine " + (var3.type.equals("ban") ? "Sperre" : "Chatsperre") + " wurde aufgehoben.");
         }
      } else {
         throw new IllegalStateException("Die aktive Strafe hat sich geändert. Bitte öffne den Dialog erneut.");
      }
   }

   List<Punishments.Penalty> historyRows(UUID var1) {
      return this.cache.stream().filter(var1x -> var1x.target.equals(var1)).sorted(Comparator.comparingLong(Punishments.Penalty::number).reversed()).toList();
   }

   String status(Punishments.Penalty var1) {
      return var1.revoked
         ? "&aAufgehoben durch " + this.data.getString("cases." + var1.number + ".revoked-by", "-/-")
         : (
            var1.type.equals("warn")
               ? "&eErmahnt"
               : (var1.type.equals("kick") ? "&7Gekickt" : (var1.until >= 0L && var1.until <= System.currentTimeMillis() ? "&7Abgelaufen" : "&cAktiv"))
         );
   }

   void historyChat(CommandSender var1, UUID var2, String var3) {
      SmpCore.msg(var1, "&eSpielerakte von " + var3);

      for (Punishments.Penalty var5 : this.historyRows(var2)) {
         SmpCore.msg(var1, "&7#" + var5.number + " &f" + kind(var5.type) + " &8» &7" + var5.reason + " &8(" + this.status(var5) + "&8)");
      }
   }

   void history(Player var1, UUID var2, String var3, int var4) {
      if (this.core.ranks.rank(var1) >= 5) {
         if (this.core.bedrock(var1.getUniqueId())) {
            this.historyChat(var1, var2, var3);
         } else {
            List var5 = this.historyRows(var2);
            int var6 = Math.max(1, (var5.size() + 5) / 6);
            int var7 = Math.max(0, Math.min(var6 - 1, var4));
            ArrayList var8 = new ArrayList<>(
               List.of(
                  this.ui
                     .body(
                        "&7Spieler: "
                           + this.ui.colored(var2, var3)
                           + "\n&7Einträge: &e"
                           + var5.size()
                           + "\n\n"
                           + (var5.isEmpty() ? "&aKeine bisherigen Strafen." : "&7Wähle einen Eintrag, um die Details anzusehen.")
                     )
               )
            );

            for (int var9 = var7 * 6; var9 < Math.min(var5.size(), var7 * 6 + 6); var9++) {
               Punishments.Penalty var10 = (Punishments.Penalty)var5.get(var9);
               var8.add(
                  this.ui
                     .link(
                        "&f#" + (var9 + 1) + " &8• &e" + kind(var10.type) + " &8• " + this.status(var10),
                        "&bKlicke, um den Akteneintrag zu öffnen.",
                        "/history " + var2 + " entry " + var10.number + " " + var7
                     )
               );
            }

            if (var7 > 0) {
               var8.add(this.ui.link("&e◄ Vorherige Seite", "&7Vorherige Seite öffnen.", "/history " + var2 + " page " + (var7 - 1)));
            }

            if (var7 + 1 < var6) {
               var8.add(this.ui.link("&eNächste Seite ►", "&7Nächste Seite öffnen.", "/history " + var2 + " page " + (var7 + 1)));
            }

            this.ui
               .footer(
                  var1,
                  "&eSpielerakte &8<&7" + (var7 + 1) + "/" + var6 + "&8>",
                  var8,
                  List.of(),
                  this.ui.close(var1),
                  this.ui.button(var1, "&eKommentare", 180, 5, (var3x, var4x) -> this.comments(var3x, var2, var3, 0))
               );
         }
      }
   }

   void entry(Player var1, UUID var2, String var3, long var4, int var6) {
      if (this.core.ranks.rank(var1) >= 5) {
         List var7 = this.historyRows(var2);
         Punishments.Penalty var8 = var7.stream().filter(var2x -> var2x.number == var4).findFirst().orElse(null);
         if (var8 == null) {
            this.history(var1, var2, var3, var6);
         } else {
            String var9 = "cases." + var4 + ".";
            int var10 = var7.indexOf(var8) + 1;
            String var11 = "&7Spieler: "
               + this.ui.colored(var2, var3)
               + "\n\n&7Maßnahme: &e"
               + kind(var8.type)
               + "\n&7Grund: &f"
               + var8.reason
               + "\n&7Team-Mitglied: &f"
               + var8.actor
               + "\n&7Erstellt: &e"
               + date(this.data.getLong(var9 + "created"))
               + "\n&7Bis: &e"
               + (var8.type.equals("warn") ? "-/-" : date(var8.until))
               + "\n&7Status: "
               + this.status(var8);
            ArrayList var12 = new ArrayList();
            if (this.core.ranks.admin(var1) && this.core.ranks.rank(var2) < this.core.ranks.rank(var1)) {
               var12.add(
                  this.ui
                     .button(
                        var1,
                        "&cEintrag löschen",
                        8,
                        (var9x, var10x) -> this.ui
                           .footer(
                              var9x,
                              "&cAkteneintrag löschen?",
                              List.of(
                                 this.ui
                                    .body(
                                       "&7Spieler: "
                                          + this.ui.colored(var2, var3)
                                          + "\n&7Eintrag: &e#"
                                          + var10
                                          + "\n&7Grund: &f"
                                          + var8.reason
                                          + "\n\n&7Der Eintrag wird aus der Spielerakte und Strafstaffel entfernt.\n&7Eine zugehörige aktive Strafe wird ebenfalls aufgehoben."
                                    )
                              ),
                              List.of(),
                              this.ui.button(var9x, "Abbrechen", 8, (var6x, var7xx) -> this.entry(var6x, var2, var3, var4, var6)),
                              this.ui.button(var9x, "&cLöschen", 8, (var5x, var6x) -> {
                                 this.guard(var5x, var2);
                                 this.data.set(var9 + "deleted", true);
                                 this.data.set(var9 + "deleted-by", var5x.getName());
                                 this.data.set(var9 + "revoked", true);
                                 Store.save(this.data, this.path);
                                 this.refresh();
                                 this.muteNotice.remove(var2);
                                 SmpCore.msg(var5x, "&8► &aDer Akteneintrag wurde gelöscht.");
                                 this.history(var5x, var2, var3, var6);
                              })
                           )
                     )
               );
            }

            this.ui
               .show(
                  var1,
                  "&eAkteneintrag #" + var10,
                  List.of(this.ui.body(var11)),
                  List.of(),
                  var12,
                  this.ui.button(var1, "Zurück zur Akte", 5, (var4x, var5) -> this.history(var4x, var2, var3, var6))
               );
         }
      }
   }

   String commentKey(UUID var1) {
      return "comments." + var1;
   }

   List<String> commentIds(UUID var1) {
      ConfigurationSection var2 = this.data.getConfigurationSection(this.commentKey(var1));
      return var2 == null
         ? List.of()
         : var2.getKeys(false)
            .stream()
            .filter(var2x -> !this.data.getBoolean(this.commentKey(var1) + "." + var2x + ".deleted"))
            .sorted(Comparator.<String>comparingLong(Long::parseLong).reversed())
            .toList();
   }

   void comments(Player var1, UUID var2, String var3, int var4) {
      if (this.core.ranks.rank(var1) >= 5) {
         List var5 = this.commentIds(var2);
         int var6 = Math.max(1, (var5.size() + 4) / 5);
         int var7 = Math.max(0, Math.min(var6 - 1, var4));
         ArrayList var8 = new ArrayList<>(List.of(this.ui.body("&7Spieler: " + this.ui.colored(var2, var3) + "\n&7Kommentare: &e" + var5.size())));
         if (var5.isEmpty()) {
            var8.add(this.ui.body("\n&7Es sind noch keine Kommentare vorhanden.\n"));
         }

         for (String var10 : var5.subList(var7 * 5, Math.min(var5.size(), var7 * 5 + 5))) {
            String var11 = this.commentKey(var2) + "." + var10 + ".";
            var8.add(
               this.ui
                  .body(
                     "&8──── &e"
                        + date(this.data.getLong(var11 + "created"))
                        + " &8────\n&7Von: &f"
                        + this.data.getString(var11 + "actor")
                        + "\n&f"
                        + this.data.getString(var11 + "text")
                  )
            );
            if (this.core.ranks.admin(var1)) {
               var8.add(
                  this.ui
                     .link(
                        "&8[&cKommentar löschen&8]", "&cKlicke, um diesen Kommentar zu löschen.", "/history " + var2 + " comment-delete " + var10 + " " + var7
                     )
               );
            }
         }

         if (var7 > 0) {
            var8.add(this.ui.link("&e◄ Vorherige Seite", "&7Vorherige Seite öffnen.", "/history " + var2 + " comments " + (var7 - 1)));
         }

         if (var7 + 1 < var6) {
            var8.add(this.ui.link("&eNächste Seite ►", "&7Nächste Seite öffnen.", "/history " + var2 + " comments " + (var7 + 1)));
         }

         this.ui
            .footer(
               var1,
               "&eKommentare &8<&7" + (var7 + 1) + "/" + var6 + "&8>",
               var8,
               List.of(),
               this.ui.button(var1, "Zurück zur Akte", 5, (var3x, var4x) -> this.history(var3x, var2, var3, 0)),
               this.ui
                  .button(
                     var1,
                     "&aKommentar schreiben",
                     5,
                     (var4x, var5x) -> this.ui
                        .footer(
                           var4x,
                           "&eKommentar schreiben",
                           List.of(this.ui.body("&7Spieler: " + this.ui.colored(var2, var3))),
                           List.of(DialogInput.text("comment", 300, Style.text("Kommentar"), true, "", 500, MultilineOptions.create(5, 85))),
                           this.ui.button(var4x, "Abbrechen", 5, (var4xx, var5xx) -> this.comments(var4xx, var2, var3, var7)),
                           this.ui.button(var4x, "&aSpeichern", 5, (var3xx, var4xx) -> {
                              String var5xx = ModerationDialogs109.clean(var4xx.getText("comment"), 500);
                              if (var5xx.isBlank()) {
                                 throw new IllegalArgumentException("Bitte gib einen Kommentar an.");
                              }

                              long var6x = Store.nextId(this.data, "next-comment", this.commentKey(var2));
                              String var8x = this.commentKey(var2) + "." + var6x + ".";
                              this.data.set(var8x + "text", var5xx);
                              this.data.set(var8x + "actor", var3xx.getName());
                              this.data.set(var8x + "actor-uuid", var3xx.getUniqueId().toString());
                              this.data.set(var8x + "created", System.currentTimeMillis());
                              Store.save(this.data, this.path);
                              this.comments(var3xx, var2, var3, 0);
                           })
                        )
                  )
            );
      }
   }

   void deleteComment(Player var1, UUID var2, String var3, long var4, int var6) {
      if (!this.core.ranks.admin(var1)) {
         throw new IllegalArgumentException("Keine Berechtigung.");
      }

      String var7 = this.commentKey(var2) + "." + var4 + ".";
      if (this.data.contains(var7 + "text") && !this.data.getBoolean(var7 + "deleted")) {
         this.ui
            .footer(
               var1,
               "&cKommentar löschen?",
               List.of(
                  this.ui
                     .body(
                        "&7Spieler: "
                           + this.ui.colored(var2, var3)
                           + "\n&7Von: &f"
                           + this.data.getString(var7 + "actor")
                           + "\n&7Erstellt: &e"
                           + date(this.data.getLong(var7 + "created"))
                           + "\n\n&f"
                           + this.data.getString(var7 + "text")
                     )
               ),
               List.of(),
               this.ui.button(var1, "Abbrechen", 8, (var4x, var5) -> this.comments(var4x, var2, var3, var6)),
               this.ui.button(var1, "&cLöschen", 8, (var5, var6x) -> {
                  this.data.set(var7 + "deleted", true);
                  this.data.set(var7 + "deleted-by", var5.getName());
                  Store.save(this.data, this.path);
                  SmpCore.msg(var5, "&8► &aDer Kommentar wurde gelöscht.");
                  this.comments(var5, var2, var3, var6);
               })
            );
      } else {
         throw new IllegalArgumentException("Dieser Kommentar existiert nicht mehr.");
      }
   }

   void importAdvancedBan(CommandSender var1, boolean var2) throws Exception {
      if (!this.core.ranks.admin(var1)) {
         throw new IllegalArgumentException("Keine Berechtigung.");
      }

      Plugin var3 = Bukkit.getPluginManager().getPlugin("AdvancedBan");
      if (var3 != null && var3.isEnabled()) {
         Class var4 = Class.forName("me.leoko.advancedban.manager.PunishmentManager", true, var3.getClass().getClassLoader());
         Object var5 = var4.getMethod("get").invoke(null);
         Set var6 = (Set)Npcs.call(var5, "getLoadedPunishments", false);
         Set var7 = (Set)Npcs.call(var5, "getLoadedHistory");
         TreeMap var8 = new TreeMap();
         HashSet var9 = new HashSet();

         for (Object var11 : var7) {
            var8.put((Integer)Npcs.call(var11, "getId"), var11);
         }

         for (Object var24 : var6) {
            int var12 = (Integer)Npcs.call(var24, "getId");
            var9.add(var12);
            var8.put(var12, var24);
         }

         ArrayList var23 = new ArrayList();
         ArrayList var25 = new ArrayList();

         for (Entry var13 : var8.entrySet()) {
            Object var14 = var13.getValue();
            String var15 = Npcs.call(var14, "getType").toString().toLowerCase(Locale.ROOT);
            String var16 = Npcs.call(var14, "getUuid").toString();
            long var17 = var15.startsWith("temp_") ? (Long)Npcs.call(var14, "getEnd") : -1L;
            boolean var19 = var9.contains(var13.getKey()) && (var17 < 0L || var17 > System.currentTimeMillis());
            if (var15.contains("ip_ban") && var19) {
               var23.add("Aktiver IP-Bann #" + var13.getKey());
            } else {
               String var20 = var16.replace("-", "");
               if (var20.matches("(?i)[a-f0-9]{32}")) {
                  var16 = var20.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5");
                  LinkedHashMap var21 = new LinkedHashMap();
                  var21.put("uuid", var16);
                  var21.put("name", Npcs.call(var14, "getName"));
                  var21.put("type", var15.replaceFirst("^temp_", ""));
                  var21.put("until", var17);
                  var21.put("reason", Npcs.call(var14, "getReason"));
                  var21.put("actor", Npcs.call(var14, "getOperator"));
                  var21.put("created", Npcs.call(var14, "getStart"));
                  var21.put("revoked", !var9.contains(var13.getKey()));
                  var21.put("advancedban-id", var13.getKey());
                  var25.add(var21);
               } else {
                  var23.add("Nicht als UUID zuordenbarer Fall #" + var13.getKey());
               }
            }
         }

         SmpCore.msg(var1, "&eAdvancedBan: &f" + var8.size() + " Fälle, " + var25.size() + " zuordenbar, " + var23.size() + " ungeklärt.");

         for (String var29 : var23) {
            SmpCore.msg(var1, "&c" + var29);
         }

         if (!var23.isEmpty()) {
            SmpCore.msg(var1, "&cKeine Übernahme; AdvancedBan behalten.");
         } else if (!var2) {
            SmpCore.msg(var1, "&a/smpmigration advancedban confirm &7übernimmt die geprüften Fälle.");
         } else {
            for (Map var30 : var25) {
               int var31 = (Integer)var30.get("advancedban-id");
               ConfigurationSection var32 = this.data.getConfigurationSection("cases");
               if (var32 == null || !var32.getKeys(false).stream().anyMatch(var2x -> this.data.getInt("cases." + var2x + ".advancedban-id", -1) == var31)) {
                  long var34 = Store.nextId(this.data, "next", "cases");

                  for (Entry var35 : var30.entrySet()) {
                     this.data.set("cases." + var34 + "." + (String)var35.getKey(), var35.getValue());
                  }
               }
            }

            Store.save(this.data, this.path);
            this.refresh();
            SmpCore.msg(var1, "&aFälle gespeichert. &eAdvancedBan-Datenordner behalten und vor Entfernung die Anzahl im Original prüfen.");
         }
      } else {
         throw new IllegalArgumentException("AdvancedBan muss für die Datenübernahme noch aktiv sein.");
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void pre(AsyncPlayerPreLoginEvent var1) {
      Punishments.Penalty var2 = this.active(var1.getUniqueId(), "ban");
      if (var2 != null) {
         var1.disallow(Result.KICK_BANNED, Style.text(this.screen(var2)));
      }
   }

   boolean muted(Player var1) {
      Punishments.Penalty var2 = this.active(var1.getUniqueId(), "mute");
      if (var2 == null) {
         return false;
      }

      long var3 = System.currentTimeMillis();
      Long var5 = this.muteNotice.get(var1.getUniqueId());
      if (var5 == null || var3 - var5 >= 1500L) {
         this.muteNotice.put(var1.getUniqueId(), var3);
         Bukkit.getScheduler().runTask(this.core, () -> {
            if (var1.isOnline() && this.active(var1.getUniqueId(), "mute") != null) {
               this.showPenalty(var1, var2);
            }
         });
      }

      return true;
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void chat(AsyncPlayerChatEvent var1) {
      if (this.muted(var1.getPlayer())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void paperChat(AsyncChatEvent var1) {
      if (this.muted(var1.getPlayer())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void commands(PlayerCommandPreprocessEvent var1) {
      String var2 = var1.getMessage().substring(1).split(" ")[0].toLowerCase(Locale.ROOT);
      var2 = var2.substring(var2.lastIndexOf(58) + 1);
      if (Set.of("msg", "tell", "w", "me", "say", "r", "reply", "whisper", "tellraw").contains(var2) && this.muted(var1.getPlayer())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void join(PlayerJoinEvent var1) {
      Player var2 = var1.getPlayer();
      boolean var3 = false;

      for (Punishments.Penalty var5 : this.historyRows(var2.getUniqueId())) {
         if (this.data.getBoolean("cases." + var5.number + ".notice-pending")) {
            if (!var5.revoked && (var5.type.equals("warn") || var5.type.equals("mute") && (var5.until < 0L || var5.until > System.currentTimeMillis()))) {
               this.showPenalty(var2, var5);
            }

            this.data.set("cases." + var5.number + ".notice-pending", false);
            var3 = true;
         }
      }

      if (var3) {
         Store.save(this.data, this.path);
      }
   }

   @EventHandler
   public void quit(PlayerQuitEvent var1) {
      this.muteNotice.remove(var1.getPlayer().getUniqueId());
   }

   record Penalty(long number, UUID target, String type, long until, String reason, String actor, boolean revoked) {
   }

   record Reason(String id, String type, String label, List<Long> durations) {
   }

   record Target(UUID id, String name) {
   }
}
