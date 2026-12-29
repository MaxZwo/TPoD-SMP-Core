# TPoD-SMP-Core

[Absprachen und Updateablauf für neue Chats und Entwickler](AGENTS.md)

[Releases](https://github.com/MaxZwo/TPoD-SMP-Core/releases) · [Änderungen](CHANGELOG.md)

GitHub Actions kompiliert mit JDK 26 für Java 25 und Paper 26.3. Gradle baut alle Plugin-Klassen aus den Quellen dieses Commits. Eine ältere Plugin-JAR ist nicht erforderlich.

- `src/main/java` enthält direkt gepflegten Java-Code.
- `src/legacy/java` enthält 72 rekonstruierte Klassen als Java mit ASM-Anweisungen. Der einmalige [Abgleich der Anweisungen](https://github.com/MaxZwo/TPoD-SMP-Core/actions/runs/51960564933) erfolgte beim Import. Die Klassen werden bei jedem Build neu erzeugt.
- `recovered/` dient als lesbare Referenz. Die dekompilierten Entwürfe können Fehler enthalten und werden nicht kompiliert. Beim Übertragen einer Klasse nach `src/main/java` die passenden Gen-Dateien einschließlich innerer Klassen entfernen.

Die Plugin-JAR und das passende Ressourcenpaket stehen im jeweiligen Release.
