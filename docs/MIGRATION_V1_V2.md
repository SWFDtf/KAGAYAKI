# Migrationsleitfaden v1.x → v2.x

Dieser Leitfaden listet alle Breaking Changes auf, die beim Wechsel von der Engine-Version `1.0.0` (Paket-Root
`de.swfdtf`, vJava `1.1`) auf die v2.x-Linie nötig sind, mit Ersatz und Beispiel. Er ist nach Stand
**2026-12-18** erstellt und am **2026-12-23** um die Spracherweiterungen ergänzt; Quellen sind jeweils angegeben.

## 1. Entfernte Java-APIs (`@Deprecated(forRemoval = true)`)

Jeder Symbolpfad, der mit `@Deprecated(forRemoval = true)` markiert ist, braucht hier einen Eintrag mit Ersatz.
Die Prüfung läuft im Test `DeprecationCatalogTest`: Er sucht in allen Quellordnern (`src/`, `demo/`, `plugin/`)
nach dieser Annotation und bricht ab, sobald ein Symbol fehlt oder keinen Ersatz nennt.

**Stand 2026-12-18: 0 Symbole.** Es gibt im Repository keine Java-API, die für die Entfernung markiert ist. Die
Prüfung ist damit für den Bestand erfüllt. Die Prüfung ist zusätzlich durch einen Fixture-Test belegt, der die
Erkennung selbst prüft.

Wer eine API für die Entfernung markiert, trägt sie hier nach mit:

| Symbol | Ersatz | Entfernt ab | Begründung |
| :--- | :--- | :--- | :--- |
| *(keiner)* | — | — | — |

## 2. Breaking-Change-Katalog

| ID | Bereich | Änderung | Ersatz / Migration | Quelle |
| :--- | :--- | :--- | :--- | :--- |
| BC-01 | Save-Schema | Ein Pflichtfeld eines `@SaveRecord` darf nicht ohne Fallback entfernt werden. | Feld mit `@DeprecatedField` markieren (siehe Beispiel A). | `docs/SAVE_SCHEMA.md`, `state/AGENT_CONTEXT.md` (`#2250`) |
| BC-02 | Save-Schema | Ein neues Pflichtfeld ist bei `BACKWARD`/`FULL` unzulässig, eine Typänderung immer. | Neues Feld optional anlegen oder mit Default versehen, Typ beibehalten. | `state/SchemaEvolutionValidator.java` (`verifySaveSchema`) |
| BC-03 | Save-Migration | Schemaänderungen brauchen einen Migrationsschritt. | `SaveMigrationStep` registrieren, Ausführung über `SaveMigrationService` (siehe Beispiel B). | `state/SaveMigrationStep.java`, `state/SaveWorkflowServices.java`, `docs/CHANGELOG_DEV.md` |
| BC-04 | Schneewittchen | v1-Clear-Saves (Version 1.x, Kapitel 7 abgeschlossen) müssen in den Akt 2 übernommen werden. | Keine Aktion nötig: `SnowWhiteActTwoBootstrap` übernimmt die v1-Variablen unverändert, setzt die Position auf `akt2_start` und speichert einen neuen Slot. | `demo/src/main/java/de/swfdtf/demo/features/SnowWhiteActTwoBootstrap.java`, `docs/CHANGELOG_DEV.md` (`#3025`) |
| BC-05 | Projektvorlagen | Vorlagen mit `schema = kagayaki.template/v1` in `template.vjava.json` sind veraltet. | Gradle-Task `migrateTemplateProject` ausführen; er legt vorher ein Backup an (siehe Beispiel C). | `tools/TemplateProjectMigrator.java` (`#3051`) |
| BC-06 | Paketstruktur | Der Zyklus `core ⇄ graphics ⇄ audio ⇄ parser ⇄ state` wird aufgelöst. Klassen, die in ein Host-Paket wandern, ändern ihren vollständigen Namen. | Offen: Name und Zuschnitt des Host-Pakets sind noch nicht entschieden. Imports werden erst nach dieser Entscheidung geändert. | `docs/rfcs/0004-aufloesung-des-v1-altzyklus.md` (Status `Entwurf`) |

## 3. Vorher/Nachher-Beispiele

Die Beispiele sind Textbeispiele. Sie werden nicht ausgeführt, damit sie keine Build-Prüfung auslösen.

### Beispiel A: Save-Feld entfernen (BC-01)

```text
Vorher:   Ein Pflichtfeld "alteNotiz" eines @SaveRecord wird entfernt, ohne Fallback.
          -> verifySaveSchema meldet einen Verstoß und bricht ab.

Nachher:  Das Feld wird als @DeprecatedField(name = "alteNotiz", fallback = ...) gekennzeichnet.
          Ein @DeprecatedField für ein noch vorhandenes Feld ist ebenfalls ein Verstoß.
```

### Beispiel B: Save-Schema ändern (BC-03)

```text
Vorher:   Ein neues Schema-Feld wird ohne Schritt eingeführt. Spielstände der alten Version
          werden beim Laden nicht angepasst.

Nachher:  Ein SaveMigrationStep (fromVersion -> toVersion) transformiert den SaveSlotData-Snapshot
          deterministisch. SaveMigrationService führt die Schritte in der Versionsreihenfolge aus.
```

### Beispiel C: Projektvorlage aktualisieren (BC-05)

```text
Vorher:   template.vjava.json mit "schema": "kagayaki.template/v1", Felder engine, dsl, inputs, budget.

Nachher:  Gradle-Task migrateTemplateProject ausführen. Der Migrator legt zuerst ein Backup an und hebt
          die Vorlage auf Manifest v2 (engineMinVersion, modules, inputMaps, assetBudgets) an.
          Zusätzlich schreibt er eingebaute Skriptregeln um: `goto <label>` -> `jump <label>`
          sowie `choice:` -> `menu:` (siehe `tools/TemplateProjectMigrator.java`).
```

## 4. Neue Sprachmittel (kein Anpassungsbedarf)

Die typisierte Kernsprache und die neuen Blöcke (`theme`, `startup`, `macro`, Audio-, Eingabe-, Physik-, Tilemap- und
Behavior-Deklarationen) sind additiv: Ihre Schlüsselwörter waren auf oberster Ebene bisher ein Parserfehler. In
Label-Blöcken kommen `preload` und Host-Befehle (`vfx.*`) hinzu, in Ausdrücken Bereiche, Ausschnitte und `get?`.
Details stehen in [VJAVA_SPEZIFIKATION.md](VJAVA_SPEZIFIKATION.md), Abschnitte 11 und 12.

Beim Übernehmen dieser Mittel ist zu beachten:

| Punkt | Folge |
| :--- | :--- |
| Die Spiel-Laufzeit führt die Kernsprache nicht aus. | Spiellogik, die während der Story laufen soll, bleibt in Story-Anweisungen oder `@->{ … }<<`. |
| `vfx.*` braucht einen registrierten Empfänger, den die Engine noch nicht setzt. | Ohne eigenen Empfänger bricht das Skript mit `ScriptExecutionException` ab. |
| `@platform(…) { … }` wertet der Projektscan nicht aus. | Nur beim Parsen mit Ziel-ID über die Java-API verwendbar. |
| Die Kopfzeile `// vJava-Edition: 1.1` wird nur von `LanguageEdition.parse` geprüft. | Unbekannte Editionen lehnt nur dieser Aufruf ab, der Projektscan liest die Datei weiterhin. |

## 5. Offene Punkte

- Das Host-Paket aus BC-06 ist noch nicht benannt (RFC-0004, Abschnitt „Offene Fragen“).
- Ein vollständiger Abgleich der v1-Sprachreferenz mit der v2-DSL ist noch nicht erfolgt. Neue DSL-Änderungen werden
  bei ihrer Einführung in diesen Katalog eingetragen.

## Verwandte Dokumente

- `docs/SAVE_SCHEMA.md` (Speicherformat und Schema-Regeln)
- `docs/rfcs/0004-aufloesung-des-v1-altzyklus.md` (Paketzyklus)
- `docs/CHANGELOG_DEV.md` (Entwicklungs-Changelog)
- `docs/VJAVA_SPEZIFIKATION.md` (vJava-Spezifikation)
