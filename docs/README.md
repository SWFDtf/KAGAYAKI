# KAGAYAKI-Dokumentation

KAGAYAKI ist eine Engine für Visual Novels und Spiele mit 2D- und 3D-Szenen. Geschichten schreibst du in **vJava** (`.vjava`), einer einfachen Skriptsprache, in die du bei Bedarf Java einbettest. Diese Dokumentation beschreibt Version 1.5.0.

## Wo fange ich an?

| Du willst | Lies |
| :--- | :--- |
| zum ersten Mal ein Spiel starten | [Tutorial 1: Erste Schritte](tutorials/01-getting-started.md) |
| eine bestimmte Aufgabe lösen | [How-to-Anleitungen](#how-to-aufgaben-lösen) |
| eine Anweisung oder ein Argument nachschlagen | [Referenz](reference/index.md) oder [Kurzreferenz](reference/vjava-cheatsheet.md) |
| verstehen, wie die Engine arbeitet | [Architektur](explanation/architecture.md) |
| eine Fehlermeldung verstehen | [Diagnosen und Lints](reference/diagnostics-and-lints.md) |

English readers: start with the [English overview](en/README.md).

## Tutorials: Lernen

1. [Erste Schritte](tutorials/01-getting-started.md): Projekt anlegen, erste Szene schreiben und starten
2. [Erste hybride Szene](tutorials/02-first-hybrid-scene.md): Dialog, Oberfläche, Java und Studio zusammen
3. [2D und 3D](tutorials/03-2d-and-3d-basics.md): Bewegung, Ton und die begehbare 3D-Bühne

## How-to: Aufgaben lösen

- [KAGAYAKI als Bibliothek nutzen](how-to/use-as-library.md)
- [Bauen und verteilen](how-to/build-and-distribute.md)
- [Verpacken und Mods](how-to/packaging-and-modding.md)
- [Java einbetten](how-to/embed-java.md)
- [Oberflächen und Themes bauen](how-to/build-ui-and-themes.md)
- [Mit dem Studio arbeiten](how-to/work-with-studio.md)
- [Gameplay-Rezepte](how-to/gameplay-recipes.md)
- [Editoren, Formatter und Linter einrichten](how-to/setup-tooling-and-linting.md)

## Referenz: Nachschlagen

- **Sprache:** [Kurzreferenz](reference/vjava-cheatsheet.md), [Spezifikation](reference/vjava-specification.md), [formale Grammatik](VJAVA_EBNF.md), [Anweisungen](reference/statements/index.md), [Funktionen und Objekte](reference/functions/index.md)
- **Oberfläche:** [UI-Elemente](reference/ui/index.md), [Styling und CSS-Unterschiede](reference/ui/styling-and-css-support.md), [Eingabe und Fokus](reference/ui/input-and-focus.md)
- **Java:** [Regeln für Java-Code](reference/api/embedded-java-scope.md), [Schnittstellen für Spiele](reference/api/engine-api.md), [Ereignisse](reference/api/events-and-hooks.md), [Typen und Enums](reference/api/types-and-enums.md), [Java-API aller Pakete](reference/api/pakete/index.md)
- **Dateien und Werkzeuge:** [Vorlagen](reference/templates.md), [Befehle und Build-Tasks](reference/cli-and-build-tasks.md), [Konfiguration und Dateiformate](reference/config-and-file-formats.md), [Assets und Konventionen](reference/assets-and-conventions.md), [Spielstand-Format](reference/save-schema.md)
- **Fehler:** [Diagnosen und Lints](reference/diagnostics-and-lints.md), [Meldungen der Parser](reference/diagnostics-parser-errors.md)

## Erklärungen: Verstehen

- [Architektur](explanation/architecture.md)
- [Sprachdesign, Umstieg von Ren'Py und Java](explanation/hybrid-dsl-design.md)
- [Grenzen der Plattformen](explanation/platform-constraints.md)
- [Speichern und Sicherheit](explanation/persistence-and-security.md)
- [Leistung](explanation/performance-guide.md)
- [Studien, ADRs und RFCs](explanation/studies-and-rfcs.md)

## Versionen und Kompatibilität

| Baustein | Version |
| :--- | :--- |
| Engine und Gradle-Plugin `io.github.swfdtf` | 1.5.0 (Vorabversion: `1.5.0-SNAPSHOT`) |
| Sprachstand | vJava 1.1 |
| Java | JDK 21 oder neuer |
| Grafik, Fenster, Ton | LWJGL 3.3.6 mit OpenGL 3.3 Core, GLFW, OpenAL und STB |
| Mathematik und JSON | JOML 1.10.8, Gson 2.11.0 |
| Desktop | Windows, macOS und Linux, jeweils x64 und arm64 |
| Web, Android, iOS | mit Einschränkungen, siehe [Plattformen](explanation/platform-constraints.md) |

Spielstände älterer Versionen: [Migration im Spielstand-Format](reference/save-schema.md). Änderungen an der Java-API: [Migrationsleitfaden](MIGRATION_V1_V2.md).

## Projekt und Pflege

- [Changelog](CHANGELOG_DEV.md), [Releases auf GitHub](https://github.com/SWFDtf/KAGAYAKI/releases)
- [Mitmachen](../CONTRIBUTING.md), [Sicherheit](../SECURITY.md), [Lizenz (MIT)](../LICENSE)
- [Lizenzen der Bibliotheken](rechtliches/lizenz.md), [Impressum](rechtliches/impressum.md), [Datenschutz und Barrierefreiheit](rechtliches/datenschutz.md)
- [Version veröffentlichen](VEROEFFENTLICHEN.md), [Checkliste für die Oberfläche](GUI_SMOKE_CHECKLIST.md), [Benchmarks](BENCHMARKS.md)
- Entscheidungen: [ADRs und RFCs](explanation/studies-and-rfcs.md), [WebAssembly-Studie](WEBASSEMBLY_FEASIBILITY.md), [Web-Build-Plan](WEB_BUILD_PLAN.md)
- Frühere Arbeitspläne: [P0](P0_WELLENPLAN.md), [P1](P1_WELLENPLAN.md), [Kapitel 1 bis 21](WELLENPLAN_KAPITEL_01_21.md), [Kapitel 22 und 23](WELLENPLAN_KAPITEL_22_23.md)

## Dokumentation pflegen

Führende Sprache ist Deutsch. Auf Englisch gibt es eine Übersicht. Die Website entsteht direkt aus diesem Ordner, siehe [website/README.md](../website/README.md).

| Befehl | Wirkung |
| :--- | :--- |
| `./gradlew generateApiReference` | erzeugt die Java-API unter `reference/api/pakete/` neu |
| `python3 scripts/docs/check_docs.py --write-index` | erzeugt die Indexseiten neu |
| `python3 scripts/docs/check_docs.py` | prüft Vollständigkeit gegen den Code, Links und Aufbau |
| `./gradlew verifyDocSnippets` | prüft alle `vjava`- und `java`-Beispiele |
