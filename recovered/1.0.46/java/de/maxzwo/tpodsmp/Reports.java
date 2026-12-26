package de.maxzwo.tpodsmp;

import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput.MultilineOptions;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

final class Reports implements Listener {
   static final List<String> IDS = List.of("hacking", "chat", "bugs", "betrug", "spielerfalle");
   static final List<String> LABELS = List.of("Hacking", "Unangemessenes Chatverhalten", "Bug-Ausnutzung", "Betrug", "Spielerfalle");
   static final List<String> DESCRIPTIONS = List.of(
      "Nutzt Cheats oder unerlaubte Hilfsmittel.",
      "Verstößt gegen die Chatregeln.",
      "Nutzt Spielfehler gezielt aus.",
      "Betrügt oder täuscht andere Spieler.",
      "Lockt Spieler in tödliche Fallen."
   );
   static final List<String> TIPS = List.of(
      "Der Spieler verwendet Cheats oder unerlaubte Hilfsmittel.",
      "Der Spieler beleidigt, provoziert, spammt oder verbreitet unangemessene Inhalte oder Werbung.",
      "Der Spieler nutzt einen Spielfehler gezielt zu seinem Vorteil aus.",
      "Der Spieler betrügt andere, beispielsweise bei einem Handel.",
      "Der Spieler lockt andere in eine Falle, um sie zu töten."
   );
   final SmpCore core;
   final Path file;
   final YamlConfiguration data;
   final Set<String> commands = Set.of("report", "reports");
   final ModerationDialogs109 ui;

   Reports(SmpCore var1) {
      this.core = var1;
      this.file = var1.dir().resolve("reports.yml");
      this.data = Store.load(this.file);
      this.ui = new ModerationDialogs109(var1);
   }

   static String k(long var0) {
      return "reports." + var0 + ".";
   }

   boolean staff(CommandSender var1) {
      return this.core.ranks.rank(var1) >= 5;
   }

   boolean open(long var1) {
      return Set.of("open", "claimed").contains(this.data.getString(k(var1) + "status", ""));
   }

   UUID uid(long var1, String var3) {
      return UUID.fromString(this.data.getString(k(var1) + var3));
   }

   boolean owns(Player var1, long var2) {
      return this.open(var2) && var1.getUniqueId().toString().equals(this.data.getString(k(var2) + "owner")) && this.staff(var1);
   }

   void requireOwner(Player var1, long var2) {
      if (!this.owns(var1, var2)) {
         throw new IllegalStateException("Diese Meldung wird nicht von dir bearbeitet.");
      }
   }

   int maxText() {
      return Math.max(1, Math.min(2000, this.core.getConfig().getInt("moderation.report-max-text-length", 500)));
   }

   void validate(Player var1, Player var2) {
      if (var2 != null && var2.isOnline() && var1.canSee(var2) && (this.core.vanish == null || !this.core.vanish.hidden(var1, var2))) {
         if (var1.getUniqueId().equals(var2.getUniqueId()) || this.core.ranks.rank(var2) >= 4) {
            throw new IllegalArgumentException("Diesen Spieler kannst du nicht melden!");
         }
      } else {
         throw new IllegalArgumentException("Dieser Spieler ist gerade nicht online.");
      }
   }

   boolean command(CommandSender var1, String var2, String[] var3) {
      boolean var4 = var2.equals("reports")
         || var3.length == 0
         || this.staff(var1) && Set.of("list", "archive", "view", "close", "dismiss", "claim", "release").contains(var3[0].toLowerCase(Locale.ROOT));
      if (!var4) {
         if (var1 instanceof Player var9) {
            Player var14 = Bukkit.getPlayerExact(var3[0]);
            this.validate(var9, var14);
            if (!this.core.bedrock(var9.getUniqueId())) {
               this.form(var9, var14);
               return true;
            } else if (var3.length < 2) {
               CommandMessages106.usage(var9, "/report <Spieler> <Grund>");
               return true;
            } else {
               this.submit(
                  var9, var14, List.of("sonstiges"), ModerationDialogs109.clean(String.join(" ", Arrays.copyOfRange(var3, 1, var3.length)), this.maxText())
               );
               return true;
            }
         } else {
            return true;
         }
      } else if (!this.staff(var1)) {
         if (var2.equals("report") && var3.length == 0) {
            CommandMessages106.usage(var1, "/report <Spieler>");
         } else {
            SmpCore.no(var1);
         }

         return true;
      } else {
         String var5 = var3.length == 0 ? "list" : var3[0].toLowerCase(Locale.ROOT);
         if (var5.equals("close") || var5.equals("dismiss")) {
            if (var3.length != 2) {
               throw new IllegalArgumentException("/reports dismiss <Nr>");
            }

            long var13 = Long.parseLong(var3[1]);
            if (var1 instanceof Player var8) {
               this.requireOwner(var8, var13);
            }

            this.resolve(var1, var13, var5);
            return true;
         } else if (!var5.equals("claim") && !var5.equals("release")) {
            if (var1 instanceof Player var10 && !this.core.bedrock(var10.getUniqueId())) {
               if (var5.equals("view") && var3.length >= 2) {
                  this.detail(var10, Long.parseLong(var3[1]), var3.length > 2 ? Integer.parseInt(var3[2]) - 1 : 0, var3.length > 3 && var3[3].equals("archive"));
                  return true;
               }

               if (!Set.of("list", "archive").contains(var5)) {
                  throw new IllegalArgumentException("/report list|archive|view <Nr>");
               }

               this.list(var10, var3.length > 1 ? Integer.parseInt(var3[1]) - 1 : 0, var5.equals("archive"));
               return true;
            } else {
               if (var5.equals("view") && var3.length >= 2) {
                  long var12 = Long.parseLong(var3[1]);
                  SmpCore.msg(var1, this.description(var12));
                  return true;
               }

               for (String var15 : this.ids(var5.equals("archive"))) {
                  SmpCore.msg(
                     var1,
                     "&e#"
                        + var15
                        + " &f"
                        + this.data.getString("reports." + var15 + ".target-name")
                        + " &7"
                        + this.data.getString("reports." + var15 + ".reason")
                  );
               }

               return true;
            }
         } else if (var1 instanceof Player var6 && var3.length == 2) {
            long var7 = Long.parseLong(var3[1]);
            if (var5.equals("claim")) {
               this.claim(var6, var7);
            } else {
               this.release(var6, var7);
            }

            this.detail(var6, var7, 0, false);
            return true;
         } else {
            throw new IllegalArgumentException("/reports " + var5 + " <Nr>");
         }
      }
   }

   String aligned(String var1) {
      return var1;
   }

   void form(Player var1, Player var2) {
      this.validate(var1, var2);
      this.checkAvailability(var1, var2);
      ArrayList var3 = new ArrayList();

      for (int var4 = 0; var4 < IDS.size(); var4++) {
         Component var5 = SmpReport36.label("&f" + this.aligned(LABELS.get(var4)) + "\n&7" + this.aligned(DESCRIPTIONS.get(var4)))
            .hoverEvent(HoverEvent.showText(Style.text("&6Information\n&7" + TIPS.get(var4))));
         var3.add(DialogInput.bool(IDS.get(var4), var5, false, "true", "false"));
      }

      var3.add(
         DialogInput.text(
            "details", SmpReport36.inputWidth(), Style.text("Zusätzliche Informationen (optional)"), true, "", this.maxText(), MultilineOptions.create(5, 85)
         )
      );
      UUID var6 = var2.getUniqueId();
      this.ui
         .footer(
            var1,
            "&c&lSpieler melden",
            List.of(
               DialogBody.plainMessage(Style.text("&fDu meldest " + this.ui.colored(var6, var2.getName()) + "&f.\n&7Wähle die zutreffenden Gründe aus."), 320)
            ),
            var3,
            this.ui.button(var1, "Abbruch", 120, 0, null),
            this.ui.button(var1, "&aAbsenden", 120, 0, (var2x, var3x) -> {
               Player var4x = Bukkit.getPlayer(var6);
               this.validate(var2x, var4x);
               List var5x = IDS.stream().filter(var1xx -> Boolean.TRUE.equals(var3x.getBoolean(var1xx))).toList();
               if (var5x.isEmpty()) {
                  SmpCore.msg(var2x, "&cBitte wähle mindestens einen Meldegrund aus.");
                  this.form(var2x, var4x);
               } else {
                  this.submit(var2x, var4x, var5x, ModerationDialogs109.clean(var3x.getText("details"), this.maxText()));
               }
            })
         );
   }

   void checkAvailability(Player var1, Player var2) {
      long var3 = System.currentTimeMillis();
      String var5 = var1.getUniqueId().toString();
      long var6 = Math.max(0L, this.core.getConfig().getLong("moderation.report-cooldown-seconds", 3600L)) * 1000L;
      if (this.core.ranks.rank(var1) < 4 && var3 - this.data.getLong("cooldowns." + var5, 0L) < var6) {
         throw new IllegalArgumentException("Bitte warte bis zur nächsten Meldung.");
      }

      for (String var9 : this.openIds()) {
         long var10 = Long.parseLong(var9);
         if (this.uid(var10, "reporter").equals(var1.getUniqueId()) && this.uid(var10, "target").equals(var2.getUniqueId())) {
            throw new IllegalArgumentException("Du hast diesen Spieler bereits gemeldet.");
         }
      }
   }

   long submit(Player var1, Player var2, List<String> var3, String var4) {
      this.validate(var1, var2);
      if (!var3.isEmpty() && var3.stream().allMatch(var0 -> IDS.contains(var0) || var0.equals("sonstiges")) && (!var3.contains("sonstiges") || !var4.isBlank())
         )
       {
         this.checkAvailability(var1, var2);
         long var5 = System.currentTimeMillis();
         String var7 = var1.getUniqueId().toString();
         long var8 = Store.nextId(this.data, "next", "reports");
         String var10 = k(var8);
         this.data.set(var10 + "target", var2.getUniqueId().toString());
         this.data.set(var10 + "target-name", var2.getName());
         this.data.set(var10 + "reporter", var7);
         this.data.set(var10 + "reporter-name", var1.getName());
         this.data.set(var10 + "categories", var3);
         this.data.set(var10 + "reason", reasonLabels(var3));
         this.data.set(var10 + "details", var4);
         this.data.set(var10 + "world", var1.getWorld().getName());
         this.data.set(var10 + "target-world", var2.getWorld().getName());
         this.data.set(var10 + "created", var5);
         this.data.set(var10 + "status", "open");
         this.data.set("cooldowns." + var7, var5);
         Store.save(this.data, this.file);
         SmpCore.msg(
            var1,
            "\n&8[&a✔&8] &aDanke! Deine Meldung zu "
               + this.ui.colored(var2.getUniqueId(), var2.getName())
               + " &awurde erfolgreich übermittelt. &7Unser Team prüft den Fall zeitnah.\n"
         );
         var1.sendTitle("§a✔", "§aReport abgeschickt!", 5, 60, 15);

         for (Player var12 : Bukkit.getOnlinePlayers()) {
            if (this.staff(var12)) {
               var12.sendMessage(
                  Style.text("&8► &cReport &8» &f" + var2.getName() + " &7wurde gemeldet. &eReport #" + var8)
                     .clickEvent(ClickEvent.runCommand("/report view " + var8))
               );
            }
         }

         return var8;
      } else {
         throw new IllegalArgumentException("Bitte wähle mindestens einen Meldegrund aus.");
      }
   }

   static String reasonLabels(List<String> var0) {
      return String.join(", ", var0.stream().map(var0x -> IDS.contains(var0x) ? LABELS.get(IDS.indexOf(var0x)) : "Sonstiges").toList());
   }

   List<String> ids(boolean var1) {
      ConfigurationSection var2 = this.data.getConfigurationSection("reports");
      return var2 == null
         ? List.of()
         : var2.getKeys(false)
            .stream()
            .filter(var0 -> var0.matches("[0-9]+"))
            .filter(var2x -> this.open(Long.parseLong(var2x)) != var1)
            .sorted(Comparator.comparingLong(Long::parseLong))
            .toList();
   }

   List<String> openIds() {
      return this.ids(false);
   }

   void list(Player var1, int var2, boolean var3) {
      if (this.staff(var1)) {
         List var4 = this.ids(var3);
         int var5 = Math.max(1, (var4.size() + 7) / 8);
         int var6 = Math.max(0, Math.min(var2, var5 - 1));
         ArrayList var7 = new ArrayList();
         var7.add(this.ui.body("&7Meldungen von &ealt nach neu &8• &7Insgesamt: &e" + var4.size() + "\n&7Klicke auf eine Meldung, um sie zu öffnen."));

         for (String var9 : var4.subList(var6 * 8, Math.min(var4.size(), var6 * 8 + 8))) {
            String var10 = "reports." + var9 + ".";
            var7.add(
               this.ui
                  .link(
                     "&8► &f#" + var9 + " &f" + this.data.getString(var10 + "target-name") + " &8– " + this.status(Long.parseLong(var9)),
                     "&7Gründe: &e" + this.data.getString(var10 + "reason") + "\n&aKlicke hier, um die Meldung zu öffnen.",
                     "/report view " + var9 + " " + (var6 + 1) + (var3 ? " archive" : "")
                  )
            );
         }

         if (var4.isEmpty()) {
            var7.add(this.ui.body("\n&7Es liegen keine Meldungen vor.\n"));
         }

         String var11 = var3 ? "archive" : "list";
         if (var6 > 0) {
            var7.add(this.ui.link("&e◄ Vorherige Seite", "&7Vorherige Seite öffnen.", "/report " + var11 + " " + var6));
         }

         if (var6 + 1 < var5) {
            var7.add(this.ui.link("&eNächste Seite ►", "&7Nächste Seite öffnen.", "/report " + var11 + " " + (var6 + 2)));
         }

         this.ui
            .footer(
               var1,
               (var3 ? "&cAbgeschlossene Reports" : "&cReports") + " &8<&7" + (var6 + 1) + "/" + var5 + "&8>",
               var7,
               List.of(),
               this.ui.close(var1),
               this.ui.button(var1, var3 ? "&eAktuelle Reports" : "&eAbgeschlossene Reports", 180, 5, (var2x, var3x) -> this.list(var2x, 0, !var3))
            );
      }
   }

   String status(long var1) {
      return switch (this.data.getString(k(var1) + "status", "")) {
         case "open" -> "&eOffen";
         case "claimed" -> "&6In Bearbeitung: " + this.data.getString(k(var1) + "owner-name");
         default -> "&7Abgeschlossen";
      };
   }

   String description(long var1) {
      String var3 = k(var1);
      if (!this.data.contains(var3 + "target")) {
         throw new IllegalArgumentException("Dieser Report existiert nicht mehr.");
      } else {
         return "&7Gemeldeter Spieler: "
            + this.ui.colored(this.uid(var1, "target"), this.data.getString(var3 + "target-name"))
            + "\n&7Reporter: "
            + this.ui.colored(this.uid(var1, "reporter"), this.data.getString(var3 + "reporter-name"))
            + "\n&7Gründe: &e"
            + this.data.getString(var3 + "reason")
            + "\n&7Zusätzlicher Text: &f"
            + this.data.getString(var3 + "details", "-/-")
            + "\n\n&7Welt des Spielers: &f"
            + this.data.getString(var3 + "target-world", "-/-")
            + "\n&7Welt des Reporters: &f"
            + this.data.getString(var3 + "world")
            + "\n&7Eingegangen: &e"
            + Punishments.date(this.data.getLong(var3 + "created"))
            + "\n&7Status: "
            + this.status(var1);
      }
   }

   void detail(Player var1, long var2, int var4, boolean var5) {
      if (this.staff(var1)) {
         String var6 = this.description(var2);
         if (this.core.bedrock(var1.getUniqueId())) {
            SmpCore.msg(var1, var6);
         } else {
            ArrayList var7 = new ArrayList();
            String var8 = k(var2);
            if (this.open(var2)) {
               if (this.owns(var1, var2)) {
                  var7.add(this.ui.button(var1, "&cSpieler bestrafen", 5, (var4x, var5x) -> this.types(var4x, var2, var4)));
                  var7.add(
                     this.ui
                        .button(
                           var1,
                           "&aNicht bestrafen",
                           5,
                           (var4x, var5x) -> this.ui
                              .show(
                                 var4x,
                                 "&aReport abschließen?",
                                 List.of(this.ui.body("&7Die Meldung wird ohne Bestrafung abgeschlossen.")),
                                 List.of(),
                                 List.of(this.ui.button(var4x, "&aOhne Bestrafung abschließen", 5, (var4xx, var5xx) -> {
                                    this.requireOwner(var4xx, var2);
                                    this.resolve(var4xx, var2, "dismiss");
                                    this.list(var4xx, var4, false);
                                 })),
                                 this.ui.button(var4x, "Abbrechen", 5, (var4xx, var5xx) -> this.detail(var4xx, var2, var4, false))
                              )
                        )
                  );
                  var7.add(this.ui.button(var1, "&7Bearbeitung freigeben", 5, (var4x, var5x) -> {
                     this.release(var4x, var2);
                     this.detail(var4x, var2, var4, false);
                  }));
               } else if (this.canClaim(var1, var2)) {
                  var7.add(this.ui.button(var1, this.data.contains(var8 + "owner") ? "&eBearbeitung übernehmen" : "&aJetzt bearbeiten", 5, (var4x, var5x) -> {
                     this.claim(var4x, var2);
                     this.detail(var4x, var2, var4, false);
                  }));
               }
            }

            var7.add(
               this.ui
                  .button(
                     var1,
                     "&eSpielerakte",
                     5,
                     (var4x, var5x) -> this.core.punish.history(var4x, this.uid(var2, "target"), this.data.getString(var8 + "target-name"), 0)
                  )
            );
            this.ui
               .show(
                  var1,
                  "&cMeldung #" + var2,
                  List.of(this.ui.body(var6)),
                  List.of(),
                  var7,
                  this.ui.button(var1, "Zurück zur Übersicht", 5, (var3, var4x) -> this.list(var3, var4, var5))
               );
         }
      }
   }

   boolean canClaim(Player var1, long var2) {
      if (this.staff(var1) && this.open(var2)) {
         String var4 = this.data.getString(k(var2) + "owner");
         return var4 == null || var4.equals(var1.getUniqueId().toString()) || Bukkit.getPlayer(UUID.fromString(var4)) == null || this.core.ranks.admin(var1);
      } else {
         return false;
      }
   }

   void claim(Player var1, long var2) {
      if (!this.canClaim(var1, var2)) {
         throw new IllegalStateException("Diese Meldung ist bereits in Bearbeitung.");
      }

      this.data.set(k(var2) + "owner", var1.getUniqueId().toString());
      this.data.set(k(var2) + "owner-name", var1.getName());
      this.data.set(k(var2) + "status", "claimed");
      Store.save(this.data, this.file);
   }

   void release(Player var1, long var2) {
      this.requireOwner(var1, var2);
      this.data.set(k(var2) + "owner", null);
      this.data.set(k(var2) + "owner-name", null);
      this.data.set(k(var2) + "status", "open");
      Store.save(this.data, this.file);
   }

   void types(Player var1, long var2, int var4) {
      this.requireOwner(var1, var2);
      String var5 = this.data.getString(k(var2) + "target-name");
      UUID var6 = this.uid(var2, "target");
      ArrayList var7 = new ArrayList();

      for (String var9 : List.of("ban", "mute", "warn")) {
         var7.add(this.ui.button(var1, Punishments.kind(var9), 5, (var6x, var7x) -> this.core.punish.choose(var6x, var6, var5, var9, var2)));
      }

      this.ui
         .show(
            var1,
            "&cSpieler bestrafen",
            List.of(this.ui.body("&7Spieler: " + this.ui.colored(var6, var5) + "\n&7Wähle die passende Maßnahme aus.")),
            List.of(),
            var7,
            this.ui.button(var1, "Zurück", 5, (var4x, var5x) -> this.detail(var4x, var2, var4, false))
         );
   }

   void resolve(CommandSender var1, long var2, String var4) {
      if (this.staff(var1) && this.open(var2)) {
         String var5 = k(var2);
         this.data.set(var5 + "status", var4);
         this.data.set(var5 + "resolved-by", var1.getName());
         this.data.set(var5 + "resolved-at", System.currentTimeMillis());
         if (var4.equals("punished")) {
            String var6 = "notices." + this.uid(var2, "reporter");
            ArrayList var7 = new ArrayList(this.data.getStringList(var6));
            var7.add(
               "\n&8► &7Ein kürzlich von dir gemeldeter Spieler hat gegen unsere &cRegeln &7verstoßen und wurde dafür &cbestraft&7.\n\n &8» &aDanke für die Meldung! :)\n"
            );
            this.data.set(var6, var7);
         }

         Store.save(this.data, this.file);
         Player var8 = Bukkit.getPlayer(this.uid(var2, "reporter"));
         if (var8 != null) {
            this.deliver(var8);
         }

         SmpCore.msg(var1, var4.equals("dismiss") ? "&8► &aDie Meldung wurde ohne Bestrafung abgeschlossen." : "&aReport #" + var2 + " abgeschlossen.");
      } else {
         throw new IllegalArgumentException("Meldung nicht offen.");
      }
   }

   void deliver(Player var1) {
      String var2 = "notices." + var1.getUniqueId();
      List var3 = this.data.getStringList(var2);
      if (!var3.isEmpty()) {
         var3.forEach(var1x -> SmpCore.msg(var1, var1x));
         this.data.set(var2, null);
         Store.save(this.data, this.file);
      }
   }

   @EventHandler
   public void join(PlayerJoinEvent var1) {
      this.deliver(var1.getPlayer());
   }
}
