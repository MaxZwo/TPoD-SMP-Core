package de.maxzwo.tpodsmp;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

final class CommandBookSupplement30 {
   static int minimum(String command, int old) {
      return command.equals("chatcolors")
         ? 0
         : (
            command.equals("playsit")
               ? 99
               : (
                  Set.of("vanish", "gm", "gm3", "gamemode").contains(command)
                     ? 6
                     : (Set.of("teamchat", "teamlist").contains(command) ? 5 : (Set.of("adminweltreset", "adminkits").contains(command) ? 8 : old))
               )
         );
   }

   static Map<String, CommandBook.Help> complete(Map<String, CommandBook.Help> old) {
      HashMap<String, CommandBook.Help> out = new HashMap<>(old);
      out.remove("playsit");
      out.put("chatcolors", CommandBook.open("Zeigt dir die Chatfarben und Formatierungen."));
      out.put("adminkits", CommandBook.args("Setzt die PvP-Kit-Ausrüstung zurück (auch offline).", "/adminkits reset <Spieler|alle>"));
      out.put("pvp", CommandBook.open("Teleportiert dich zur PvP-Arena."));
      out.put("adminworlds", CommandBook.args("Öffnet oder sperrt die Welten für Spieler.", "/adminworlds open|close|status"));
      out.put(
         "adminweltreset",
         CommandBook.args(
            "Verwaltet die gespeicherten Vorlagen von Spawn und PvP.",
            "/adminweltreset status\n/adminweltreset speichern|aktivieren|deaktivieren|abbrechen Lobby|pvp|alle"
         )
      );
      out.put("ec", CommandBook.open("Öffnet deine Enderchest in der Survival-Welt."));
      out.put("vanish", CommandBook.open("Schaltet deine Unsichtbarkeit um (ab Moderator)."));
      out.remove("gm3");
      out.remove("gamemode");
      out.put(
         "gm",
         CommandBook.args(
            "Bauwelt: alle vier Spielmodi. Sonst gelten die Rangrechte.",
            "/gm 0 | /gm survival\n/gm 1 | /gm creative\n/gm 2 | /gm adventure\n/gm 3 | /gm spectator"
         )
      );
      out.put("bug", CommandBook.open("Zeigt dir, wie du einen Fehler melden kannst."));
      out.put("support", CommandBook.open("Zeigt Hilfe und den Weg zum Support-Ticket."));
      out.put("ping", CommandBook.open("Misst deinen Ping in fünf Messungen."));
      out.put("teamchat", CommandBook.args("Sendet eine Nachricht an das Team (ab Supporter).", "/teamchat <Nachricht>"));
      out.put("teamlist", CommandBook.open("Listet verfügbare Teammitglieder auf (ab Supporter)."));
      out.put("bauhelfer", CommandBook.open("Öffnet die kostenlosen Bauwerkzeuge in der Bauwelt."));
      out.put("head", CommandBook.args("Gibt dir den Kopf eines Spielers in der Bauwelt.", "/head <Spielername>"));
      out.keySet().removeAll(SmpWorldTools35.WEATHER);
      out.put("daytime", CommandBook.args("Ändert die Tageszeit in der Bauwelt.", "/daytime [day|noon|night|midnight|0-23999]"));
      return Map.copyOf(out);
   }
}
