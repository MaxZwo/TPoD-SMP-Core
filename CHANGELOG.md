# Änderungen

## 1.0.55

- Deutsche Steinbeschreibungen, leuchtende Drops mit Namen, Rezeptfreigabe nach Kreativ-Löschung und /steinfreigabe für ältere Verluste.

## 1.0.54

- Infuse-Steine lassen sich auch bei aktiviertem Braustand an der Werkbank herstellen. Das einmalige Herstellungslimit gilt für beide Wege zusammen.

## 1.0.53

- Builder-Storm-Skin für die Bauwelt-NPCs, Kreative Axt in der Lobby und Enderstein beim Infuse-NPC.
- Originalfarben im Rezeptraster und kompakter Status. Einmaliger Reset nur der ausgerüsteten Infuse-Effekte.

## 1.0.52

- Infuse in Helllila im TAB, Rezeptnamen in Steinfarbe und farbiger Herstellungsstatus. Geht ein Todesdrop verloren, wird das zugehörige Rezept wieder frei. Neue Spieler starten ohne Effekt.

## 1.0.51

- Infuse im TAB, /recipe mit Item-Symbolen im Werkbankraster, direkte Tastensteuerung ohne /controls.

## 1.0.50

- Infuse-Teleportanzeige, direktes /recepi, scrollbares Rezeptbuch und korrigierte Itemtexturen im Infuse-Pack 1.1.

## 1.0.49

- Einzelne Welten oder alle Spielwelten mit /adminworld öffnen, sperren und abfragen.
- Optionales Infuse-Addon mit Rezeptdialog und separatem Ressourcenpaket.

## 1.0.48

- Stapelbare Items wie Enderperlen zeigen die Stapelgröße auch links am Symbol in der Kit-Vorschau. Die Gesamtmenge im Text und die Kit-Ausgabe bleiben gleich.

## 1.0.47

- Rangicons der PvP-Toplisten ohne Fettdruck und Schatten.
- Gleiche Kit-Items in der Vorschau zusammengefasst, Wurftränke nach Wirkung getrennt.
- Mace mit Dichte und Durchbruch auf getrennten Waffen, Speer mit Ausfallschritt III und Schwert, Netherite Pot mit 16 Heiltränken und je zwei Stärke- und Schnelligkeitstränken.
- GitHub Actions baut alle Klassen aus Quellen ohne Basis-JAR.

## 1.0.46

- Bauwelt auch über den Weltschlüssel erkennen. Y500 bleibt der höchste erlaubte Block. Die zusätzlichen Prüfungen erfassen Platzierung, mehrteilige Blöcke, Kolben, Flüssigkeiten und Wachstum.
- Höhenkarten bestehender Chunks bei der Umstellung auf 576 Blöcke neu berechnen und zur Speicherung markieren. Wiederholungen der Warnung „expected: 43, got: 37“ werden in Zehn-Minuten-Intervallen zusammengefasst.
- Im Bauhelfer rechts eine Leerzeile vor dem ersten Absatz und keine zusätzlichen Bedienhinweise oder Abklingzeiten. Die ausführliche Item-Lore bleibt erhalten.
- Die Luft-Auswahl der Kreativ-Axt bleibt bei leerem Materialvorrat verfügbar. Ressourcenpaket 1.14 bleibt unverändert.

## 1.0.45

- Das SMP-Ressourcenpaket 1.14 wird bei leerer oder veralteter Plugin-Konfiguration direkt von GitHub angeboten. Bei einem fehlgeschlagenen eigenen Download gibt es einen Ersatzversuch.
- Die Namen rechts im Bauhelfer übernehmen den Fettdruck des jeweiligen Items. Die Beschreibungen bleiben ohne Pfeile und Fettdruck.
- /chatcolors zeigt „Chatcode“ in Grau und den wörtlichen Code in der jeweiligen Farbe als Itemnamen.

## 1.0.44

- Bau-Welt bis Y500 mit einem eigenen Dimensionstyp für Paper 26.3. Die JAR richtet den Typ beim ersten Start in world/datapacks/TPoD-SMP-Hoehe44.zip ein. Nach dem vollständigen zweiten Start bleibt Multiverse für das Laden von minecraft:bau-welt zuständig.
- Die alte TPoD-Bauhoehe.zip muss draußen bleiben. Vor dem Wechsel vollständiges Backup erstellen. Das Plugin sichert zusätzlich den Bauweltordner vor der Änderung. Die neue Typdatei danach nicht löschen, auch nicht bei Plugin-Updates.
- Beim Laden werden die von Minecraft neu berechneten Höhenkarten zur Speicherung vorgemerkt. Alte Chunks können beim ersten Laden noch Warnungen auslösen.
- Keine Änderung am Ressourcenpaket 1.14.

## 1.0.43

- Bauhelfer ohne Lore bei Vanilla-Items. Texte rechts neben den Items ohne Fettdruck und Pfeile.
- Die Kreativ-Axt zeigt Luft am Ende jeder Auswahlseite. Bestätigungsmenüs haben einen flachen Hintergrund.
- Plugin-Baugrenze für die Bauwelt auf Y500 angehoben. Die Dimension muss Y500 unterstützen.
- Wetterbefehle für Spieler deaktiviert und aus der Befehlsübersicht entfernt. Farbcodes in /chatcolors farbig dargestellt.
- Hologramm-Titel und Beschreibung eingerückt wie gewünscht. Die Abbaufrage zeigt das Originalitem.
- Inhaber können Online-Inventare über /invsee mit Links-, Rechts- und Umschaltklick bearbeiten.
- Ressourcenpaket 1.14 mit SHA1 `30643de23ecfd104726120e6767db0bb32d88bcd`.

## 1.0.42

- Chatfarben korrigiert und Farbcodes im Menü weiß dargestellt.
- Kreativ-Axt mit Glanz, drei Minuten sichtbarer Markierung und bestätigtem Löschen über „Luft“.
- Baugrenze in der Bauwelt auf Y319 gesetzt und Plattformhinweis entfernt.
- Bauhelfer-Beschreibungen und graue Bestätigungsmenüs vereinheitlicht. Itemhologramme auf vorgesehene benannte Items beschränkt.
- Ressourcenpaket 1.13 mit SHA1 `644d18d5e1156547e651792cca36e3a8edcaaf1a`.

# Veröffentlichung

GitHub Actions kompiliert auf main mit JDK 26 für Java 25 und Paper 26.3. Für neue Releases die Version in plugin.yml erhöhen und oben einen Abschnitt mit der neuen Versionsnummer ergänzen. PackVersion.java muss zur ZIP in resourcepack passen. Vorhandene Releases bleiben unverändert.

Für das erste Release werden die bereits kompilierten Originaldateien aus Commit 80cb8f3 unabhängig vom Neubau verwendet. Ab der nächsten Version ist ein erfolgreicher Build erforderlich.







