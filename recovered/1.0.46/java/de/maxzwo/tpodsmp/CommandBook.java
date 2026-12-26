package de.maxzwo.tpodsmp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

final class CommandBook {
   static final Map<String, CommandBook.Help> HELP = CommandBookSupplement30.complete(
      Map.ofEntries(
         Map.entry("befehle", open("Öffnet diese Befehlsübersicht.")),
         Map.entry("rang", open("Zeigt dir deinen aktuellen Rang.")),
         Map.entry("spawn", open("Teleportiert dich zum Lobby-Spawn.")),
         Map.entry("lobby", open("Teleportiert dich zum Lobby-Spawn.")),
         Map.entry("survival", open("Teleportiert dich in die Survival-Welt.")),
         Map.entry("bau-welt", open("Teleportiert dich in die Bau-Welt.")),
         Map.entry("discord", open("Zeigt den Discord-Link.")),
         Map.entry("sit", open("Setzt dich auf den Boden.")),
         Map.entry("playsit", args("Setzt dich auf einen anderen Spieler.", "/playsit <Spieler>")),
         Map.entry("home", new CommandBook.Help("Öffnet deine Homes oder teleportiert zu einem Home.", "/home [Name]", true)),
         Map.entry("sethome", args("Erstellt ein Home; confirm überschreibt ein vorhandenes Home.", "/sethome [Name] [confirm]")),
         Map.entry("delhome", args("Öffnet die Löschbestätigung für dein Home.", "/delhome [Name]")),
         Map.entry("homerename", args("Benennt das im Home-Menü ausgewählte Home um.", "/homerename <NeuerName>")),
         Map.entry("tpa", args("Fragt einen Spieler an, ob du dich zu ihm teleportieren darfst.", "/tpa <Spieler>")),
         Map.entry("tpahere", args("Bittet einen Spieler, sich zu dir zu teleportieren.", "/tpahere <Spieler>")),
         Map.entry("tpaccept", open("Nimmt eine Teleportanfrage an.")),
         Map.entry("tpadeny", open("Lehnt eine Teleportanfrage ab.")),
         Map.entry("tpacancel", open("Bricht deine gesendete Teleportanfrage ab.")),
         Map.entry("report", args("Öffnet den Melde-Dialog. Bedrock: Grund direkt eingeben.", "/report <Spieler> [Grund]")),
         Map.entry("reports", new CommandBook.Help("Öffnet die offenen Meldungen zur Bearbeitung.", "/report [list|archive|view <Nr>]", true)),
         Map.entry("streamermode", open("Schaltet den Streamermodus um.")),
         Map.entry(
            "werbung",
            args(
               "Verwaltet deine Twitch-Werbung. Der Rundruf benötigt den Streamermodus.",
               "/werbung link [Link]\n/werbung description <Rainbow> <Text>\n/werbung broadcast"
            )
         ),
         Map.entry("vanish", open("Schaltet deine Unsichtbarkeit für Spieler unter Moderator um.")),
         Map.entry("ban", args("Öffnet die Auswahl für eine Netzwerksperre.", "/ban <Spieler>")),
         Map.entry("tempban", args("Sperrt einen Spieler für eine bestimmte Dauer.", "/tempban <Spieler> <Dauer> <Grund>")),
         Map.entry("unban", args("Hebt die Sperre eines Spielers auf.", "/unban <Spieler>")),
         Map.entry("mute", args("Öffnet die Auswahl für eine Chatsperre.", "/mute <Spieler>")),
         Map.entry("tempmute", args("Schaltet einen Spieler zeitweise stumm.", "/tempmute <Spieler> <Dauer> <Grund>")),
         Map.entry("unmute", args("Hebt die Stummschaltung auf.", "/unmute <Spieler>")),
         Map.entry("kick", args("Wirft einen Spieler vom Server.", "/kick <Spieler> <Grund>")),
         Map.entry("warn", args("Öffnet die Auswahl für eine Ermahnung.", "/warn <Spieler>")),
         Map.entry("chatclear", open("Leert den öffentlichen Chat.")),
         Map.entry("history", args("Zeigt die Strafakte eines Spielers.", "/history <Spieler>")),
         Map.entry("invsee", args("Öffnet das Inventar eines Spielers.", "/invsee <Spieler>")),
         Map.entry("ec", new CommandBook.Help("Öffnet die Enderchest.", "/ec [Spieler]", true)),
         Map.entry("gm", args("Ändert den Spielmodus.", "/gm <0|1|2|3> [Spieler]")),
         Map.entry("speed", args("Ändert deine Lauf- oder Fluggeschwindigkeit.", "/speed <0.1–10>")),
         Map.entry("enchant", args("Verzaubert das Item in deiner Hand.", "/enchant <Verzauberung> <Level>")),
         Map.entry("sun", open("Stellt sonniges Wetter ein.")),
         Map.entry("clear", open("Stellt klares Wetter ein.")),
         Map.entry("storm", open("Stellt Sturm ein.")),
         Map.entry("night", open("Stellt Nacht ein.")),
         Map.entry("day", open("Stellt Tag ein.")),
         Map.entry("modify", open("Schaltet den WorldGuard-Bearbeitungsmodus um.")),
         Map.entry("adminrang", args("Vergibt einen Rang unter deinem eigenen Rang.", "/adminrang <Spieler> [Rang]")),
         Map.entry("adminnpc", args("Verwaltet die TPoD-NPCs.", "/adminnpc list|status|create|move|name|skin|action|delete|reload|importfancy")),
         Map.entry("adminmotd", args("Ändert eine Zeile der Serverbeschreibung.", "/adminmotd")),
         Map.entry(
            "adminrest",
            args(
               "Setzt Survival-Welten, Inventare, Enderchests und Homes nach Sicherheitsbestätigung zurück.",
               "/adminrest\n/adminrest confirm <Code>\n/adminrest cancel"
            )
         ),
         Map.entry(
            "adminserverneustart",
            args("Startet den Neustart-Countdown und schließt den Zugang.", "/adminserverneustart close <1–15>\n/adminserverneustart open")
         ),
         Map.entry("wartungsarbeiten", args("Öffnet oder schließt den Serverzugang.", "/wartungsarbeiten open|close [Minuten]")),
         Map.entry("adminwhitelist", args("Verwaltet die Wartungs-Whitelist.", "/adminwhitelist add|remove|list [Spieler]")),
         Map.entry("tpod", args("Lädt die Konfigurationsdatei neu.", "/tpod reload")),
         Map.entry("smpmigration", args("Übernimmt bisherige Ränge oder Strafakten.", "/smpmigration luckperms\n/smpmigration advancedban [confirm]"))
      )
   );
   final SmpCore core;

   static CommandBook.Help open(String var0) {
      return new CommandBook.Help(var0, "", true);
   }

   static CommandBook.Help args(String var0, String var1) {
      return new CommandBook.Help(var0, var1, false);
   }

   CommandBook(SmpCore var1) {
      this.core = var1;
   }

   List<CommandBook.Entry> entries(Player var1) {
      ArrayList var2 = new ArrayList();

      for (String var4 : this.core.getDescription().getCommands().keySet()) {
         PluginCommand var5 = this.core.getCommand(var4);
         CommandBook.Help var6 = HELP.get(var4);
         if (var5 != null && var6 != null && this.core.ranks.commandAllowed(var1, var4) && var5.testPermissionSilent(var1)) {
            String var7 = String.join(", ", var5.getAliases());
            String var8 = var6.usage().isEmpty() ? "/" + var4 : var6.usage();
            var2.add(new CommandBook.Entry(var4, var7, Ranks.minimum(var4), var6.description(), var8, var6.direct()));
         }
      }

      var2.sort(Comparator.comparingInt(CommandBook.Entry::rank).thenComparing(CommandBook.Entry::command, String.CASE_INSENSITIVE_ORDER));
      return SmpWorldTools35.entries(List.copyOf(var2), this, var1);
   }

   static int pixelWidth(String var0) {
      byte var1 = 0;

      for (char var5 : var0.toCharArray()) {
         var1 += switch (var5) {
            case ' ' -> 4;
            case '!', ',', '.', ':', ';', 'i', '|' -> 2;
            case '"', '(', ')', '*', '<', '>', 'f', 'k', '{', '}' -> 5;
            case '\'', '`', 'l' -> 3;
            case '@', '~', '►' -> 7;
            case 'I', '[', ']', 't' -> 4;
            default -> 6;
         };
      }

      return var1;
   }

   static int lines(String var0) {
      return Math.max(1, (pixelWidth("► /" + var0) + 111) / 112);
   }

   Component details(CommandBook.Entry var1) {
      Component var2 = Style.text("&7" + var1.description() + "\n\n&8» &b&o" + var1.usage());
      if (!var1.aliases().isEmpty()) {
         var2 = var2.append(Style.text("\n\n&7Alias » &b&o/" + var1.aliases().replace(", ", "&7, &b&o/")));
      }

      return var2;
   }

   String invocation(String var1) {
      return "/" + (Bukkit.getPluginCommand(var1) == this.core.getCommand(var1) ? var1 : "tpod-smp-core:" + var1);
   }

   Component row(CommandBook.Entry var1) {
      String var2 = this.invocation(var1.command());
      Component var3 = Style.text(" &0&o/" + var1.command()).clickEvent(ClickEvent.runCommand(var2));
      if (!var1.aliases().isEmpty()) {
         var3 = var3.hoverEvent(HoverEvent.showText(Style.text("&7Alias » &b&o/" + var1.aliases().replace(", ", "&7, &b&o/"))));
      }

      return ((TextComponent)((TextComponent)Component.empty()
               .append(
                  Style.text(Ranks.COLORS[var1.rank()] + "►")
                     .hoverEvent(HoverEvent.showText(Style.text(this.core.ranks.label(var1.rank()))))
                     .clickEvent(ClickEvent.runCommand(var2))
               ))
            .append(var3))
         .append(Component.newline());
   }

   List<Component> pages(Player var1) {
      List var2 = this.entries(var1);
      ArrayList var3 = new ArrayList();
      Component var4 = Style.text("&9&lAlle Befehle &8<" + var2.size() + ">\n\n");
      int var5 = 2;

      for (CommandBook.Entry var7 : var2) {
         int var8 = lines(var7.command());
         if (var5 + var8 > 13) {
            var3.add(var4);
            var4 = Style.text("&0" + "˗".repeat(38) + "\n\n");
            var5 = 2;
         }

         var4 = var4.append(this.row(var7));
         var5 += var8;
      }

      var3.add(var4);
      return List.copyOf(var3);
   }

   ItemStack item(Player var1) {
      ItemStack var2 = new ItemStack(Material.WRITTEN_BOOK);
      BookMeta var3 = (BookMeta)var2.getItemMeta();
      var3.setTitle("Befehle");
      var3.setAuthor("TPoD");
      var3.pages(this.pages(var1));
      var2.setItemMeta(var3);
      return var2;
   }

   boolean command(CommandSender var1, String[] var2) {
      if (var1 instanceof Player var3) {
         if (var2.length == 2 && var2[0].equalsIgnoreCase("info")) {
            for (CommandBook.Entry var5 : this.entries(var3)) {
               if (var5.command().equalsIgnoreCase(var2[1])) {
                  var3.sendMessage(
                     Style.text("\n&9&l/" + var5.command() + "\n")
                        .append(this.details(var5))
                        .append(Style.text("\n\n&8[&bBefehl eingeben&8]").clickEvent(ClickEvent.suggestCommand(this.invocation(var5.command()) + " ")))
                        .append(Component.newline())
                  );
                  return true;
               }
            }

            return SmpCore.no(var1);
         } else if (var2.length != 0) {
            SmpCore.msg(var3, "&cNutze: &7/befehle");
            return true;
         } else {
            var3.openBook(this.item(var3));
            return true;
         }
      } else {
         SmpCore.msg(var1, "&cDieser Befehl ist nur im Spiel verfügbar.");
         return true;
      }
   }

   record Entry(String command, String aliases, int rank, String description, String usage, boolean direct) {
   }

   record Help(String description, String usage, boolean direct) {
   }
}
