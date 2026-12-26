# Änderungen

## 1.0.42

- Chatfarben korrigiert und Farbcodes im Menü weiß dargestellt.
- Kreativ-Axt mit Glanz, drei Minuten sichtbarer Markierung und bestätigtem Löschen über „Luft“.
- Baugrenze in der Bauwelt auf Y319 gesetzt und Plattformhinweis entfernt.
- Bauhelfer-Beschreibungen und graue Bestätigungsmenüs vereinheitlicht. Itemhologramme auf vorgesehene benannte Items beschränkt.
- Ressourcenpaket 1.13 mit SHA1 `644d18d5e1156547e651792cca36e3a8edcaaf1a`.

# Veröffentlichung

GitHub Actions kompiliert auf main mit JDK 26 für Java 25 und Paper 26.3. Für neue Releases die Version in plugin.yml erhöhen und oben einen Abschnitt mit der neuen Versionsnummer ergänzen. PackVersion.java muss zur ZIP in resourcepack passen. Vorhandene Releases bleiben unverändert.

Für das erste Release werden die bereits kompilierten Originaldateien aus Commit 80cb8f3 unabhängig vom Neubau verwendet. Ab der nächsten Version ist ein erfolgreicher Build erforderlich.
