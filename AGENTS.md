# TPoD-SMP-Core – Absprachen und Updateablauf

## Auftrag und Zuständigkeit

Für ein Update genügen der Pluginname und die gewünschte Änderung. Diese Datei gilt für das gesamte Repository. Ein aktueller ausdrücklicher Auftrag hat Vorrang. Alte Chatverläufe, erneute JAR-Uploads oder ein lokaler Build sind für normale Updates nicht nötig.

- [TPoD-Core](https://github.com/MaxZwo/TPoD-Core) betreut den Hauptserver einschließlich der dort integrierten Funktionen.
- [TPoD-SMP-Core](https://github.com/MaxZwo/TPoD-SMP-Core) betreut den separaten SMP-Server mit Bauwelt, PvP und Infuse-Anbindung.
- [TPoD-Discord-Addon](https://github.com/MaxZwo/TPoD-Discord-Addon) betreut die gemeinsame Discord-Anbindung über DiscordSRV.

Nur das beauftragte Projekt ändern. Ein anderes Plugin als optische Vorlage zu nennen, gibt keinen Auftrag für Änderungen dort. Bei Überschneidungen zuerst die zuständige Implementierung ermitteln. Bei einer reinen Frage nur antworten. Nur nachfragen, wenn eine wesentliche Entscheidung offen bleibt.

## Ablauf bei Updates

1. Direkt auf GitHub den aktuellen `main`-Commit lesen. Diese Anleitung, [plugin.yml](src/main/resources/plugin.yml), [Änderungen](CHANGELOG.md), [Build](build.gradle.kts) und [Release-Workflow](.github/workflows/release.yml) für die Aufgabe heranziehen. Den tatsächlichen Stand aus den Dateien bestimmen. Historische Versionsnummern und Beispiele sind keine Vorgabe für den nächsten Build.
2. Credits sparen. Nur betroffene Stellen lesen, ändern und gezielt prüfen. Keine Vollreviews, zusätzlichen Tests, Nebenänderungen, Umformatierungen oder ungefragten Abhängigkeitsupdates. Bestehende Funktionen, Daten, Rechte, Konfigurationen und Menügestaltung außerhalb des Auftrags erhalten. Bei widersprüchlichen Wünschen gilt die letzte Klarstellung. Beispiele und Screenshots für Farben, Leerzeichen, Lore und Slots genau beachten.
3. Änderungen und Dokumentation über GitHub pflegen. Ausschließlich GitHub Actions kompiliert mit JDK 26, Java-Ziel 25 und Paper 26.3. Kein Build in ChatGPT oder auf einem lokalen Rechner. Keine Zugangsdaten, Bot-Tokens, privaten Chatverläufe, produktiven Konfigurationen oder Spielerdaten veröffentlichen.
4. Bei einem regulären Plugin-Update die nächste freie fortlaufende Patchversion verwenden, sofern keine Version vorgegeben ist. In `src/main/resources/plugin.yml` eintragen und in `CHANGELOG.md` ganz oben unter der exakt passenden Überschrift wie `## 1.0.123` kurze deutsche Stichpunkte ergänzen. Neue dauerhafte Absprachen hier nachführen. Reine Dokumentationsänderungen ohne Versionssprung, Build oder Release einchecken.
5. Zusammengehörige Änderungen gemeinsam auf `main` übernehmen. Fremde Änderungen bewahren und bei zwischenzeitlichen Commits den Stand neu lesen. Keine veröffentlichten Tags oder Releases ersetzen. Der Workflow erstellt nach erfolgreichem Build das öffentliche stabile Latest-Release mit Tag `v<Version>`, Titel `<Pluginname> v<Version>` und echter `<Pluginname>-<Version>.jar` als Asset. Keine Dateinamenzusätze, kein Prerelease.
6. Den GitHub-Lauf bis zum Ergebnis verfolgen. Bei Fehlern den betroffenen Schritt prüfen und innerhalb des Auftrags korrigieren. Build, Veröffentlichung und Ingame-Test getrennt beurteilen. Nur bestätigte Ergebnisse melden. Bei fehlendem Zugriff den konkreten Blocker nennen.
7. Kurz auf Deutsch antworten, wenig Zwischenmeldungen. Version, Änderungen, Release-Link und direkten JAR-Download angeben. Nötige Installationsschritte oder Einschränkungen nennen. Den Ingame-Test übernimmt der Betreiber.

## Was zusätzlich gesichert werden muss

GitHub hält den eingecheckten Projektstand und die Releases fest. Live-Daten, private Servereinstellungen, externe Dienste und nur im Chat besprochene Entwürfe sind dadurch nicht automatisch gesichert. Vor Datenmigrationen den Sicherungsbedarf benennen. Keine Welten, Konten oder produktiven Daten ungefragt zurücksetzen.

## Quellcode und Ressourcenpaket

- `src/main/java` enthält den direkt gepflegten Java-Code. `src/legacy/java` erzeugt rekonstruierte Klassen aus Java mit ASM-Anweisungen. Beide gehören zum Build. Keine alte Core-JAR als Grundlage verwenden.
- `recovered/` dient als Lesehilfe. Bei einer Übertragung in reguläres Java nur die betroffene Klasse samt zugehörigen inneren Klassen ersetzen und die entsprechenden Generatoren entfernen. Keine doppelte Klassendefinition und kein pauschaler Austausch durch dekompilierte Entwürfe.
- Bei reinen Codeänderungen das passende bisherige Ressourcenpaket weiterverwenden. Bei Packänderungen die Packversion separat erhöhen, das ZIP mit `pack.mcmeta` und `assets/` direkt im Stamm packen, SHA1 des fertigen ZIP ermitteln und die Metadaten im selben Commit aktualisieren. ZIP als zweites Release-Asset, Downloadlink und SHA1 angeben.
- SMP-Pack unter `resourcepack/TPoD-SMP-Ressourcenpaket-<Packversion>.zip` pflegen. `VERSION` und `SHA1` in [PackVersion.java](src/main/java/de/maxzwo/tpodsmp/PackVersion.java) aktualisieren. Den GitHub-Download und die Ausweichmöglichkeit bei fehlgeschlagenem eigenen Download erhalten.
- Infuse ist optional. Der Release-Workflow liefert die separate JAR aus `addons/Infuse/` und das eigene Infuse-Pack zusätzlich mit. Diese JAR ist ein separates Asset, keine Basis für die Kompilierung des SMP-Core. Bei Änderungen am Addon dessen Herkunft und Buildweg gesondert prüfen. Bei reinen SMP-Änderungen unverändert mitliefern.

## SMP-Spielregeln und Darstellung

- Spawn, Survival, Bauwelt, PvP und Infuse getrennt behandeln. Weltzugang über `/adminworld`, Rechte über LuckPerms ohne OP-Zwang. Inventare und Schutzregeln beim Weltwechsel erhalten. Inhaber dürfen über `/invsee` bearbeiten. Vanish und Streamermodus respektieren.
- In der Bauwelt ist Y500 der höchste erlaubte Block. Die technische Dimensionshöhe ist größer. Multiverse lädt `minecraft:bau-welt`. Die vom Plugin erzeugte `world/datapacks/TPoD-SMP-Hoehe44.zip` erhalten. Die alte manuelle `TPoD-Bauhoehe.zip` bleibt entfernt. Für eine erstmalige Umstellung Backup und Startfolge aus [1.0.44 bis 1.0.46](CHANGELOG.md) beachten. Keine Neuerstellung der Bauwelt.
- Kreativ-Axt mit eigener Textur und Glanz, nicht stapelbar. Ein Block im Inventar oder in einer Shulkerkiste reicht. Auswahl auch ohne Material öffnen. „Luft“ als Barriere im letzten Slot der letzten Reihe anbieten und Löschen bestätigen lassen. Markierung wie beim Maßband nach 180 Sekunden entfernen. `/fill` deaktiviert lassen.
- Bauhelfer mit passenden Itemnamen und einer Leerzeile vor der Kurzbeschreibung. Fettdruck des Namens übernehmen, Beschreibung ohne Pfeil, Fettdruck, Bedienhinweise oder Abklingzeiten. Vanilla-Items ohne Zusatz-Lore. Bodenhologramme nur bei vorgesehenen benannten Items. Graue Bestätigungsmenüs mit X und Haken ohne sichtbare Leerplätze. Beim Hologrammabbau das eigentliche Hologramm-Item zeigen.
- Bei `/chatcolors` graues „Chatcode“ und den wörtlichen Code in seiner Farbe zeigen. `&s` im Menü ausblenden. Die benutzerdefinierten Farben einschließlich `&p` im Chat erhalten. TAB und Rangicons am Hauptserver orientieren, SMP-Branding und eigenes Pack beibehalten.
- PvP-Scoreboard nur in PvP. Kill- und Todesranglisten mit einem Rangicon ohne Fettdruck und Schatten. Im Kampf keinen Regionswechsel ermöglichen. Kit-Vorschau nach identischen Items gruppieren, Trankwirkungen unterscheiden, links die zulässige Stapelgröße und im Text die Gesamtmenge zeigen. Die Vorschau darf die Ausgabe nicht verändern. Mace, Speer und Netherite Pot gemäß den vorhandenen Kitdefinitionen erhalten.
- Infuse-Spieler beginnen ohne Effekt. Rezeptlimit über Werkbank und Braustand gemeinsam beachten. Bestehende Freigaben bei Verlust und `/steinfreigabe` erhalten. Einmalige Migrationen und Resets aus alten Releases nicht erneut ausführen.
