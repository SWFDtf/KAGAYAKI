# Mit dem Studio arbeiten

Du willst ein Spiel schreiben, prüfen und testen, ohne es nach jeder Änderung neu zu starten. Diese Anleitung zeigt jedes Fenster des Studios, alle Tastenkürzel und die Grenzen der eingebauten Werkzeuge.

## Studio starten

| Weg | Befehl |
| :-- | :-- |
| Gradle-Plugin | `./gradlew runStudio -Pdir=<Ordner>` |
| Engine-Repository | `./gradlew runStudio -PkagayakiProject=<Ordner>` |
| Release-JAR | `java -jar kagayaki-<Version>-all.jar --studio --project <Ordner>` |

Es öffnen sich zwei Fenster:

- **Studio:** das Werkzeugfenster mit Startseite und Arbeitsbereich.
- **Vorschau:** dein laufendes Spiel mit zusätzlichen Entwicklertasten.

```mermaid
flowchart LR
    A["Startseite"] -->|Workspace öffnen| B["Arbeitsbereich"]
    B -->|Ctrl+S| C["Speichern und Linter"]
    C --> D["Vorschau lädt neu"]
    D -->|Meldungen| B
```

## Startseite

| Element | Wirkung |
| :-- | :-- |
| **Neues Projekt** | Öffnet einen Dialog für Titel, Ordner, Autor und Modus 2D oder 3D. Ein leerer Pfad oder ein Pfad mit `..` wird abgelehnt |
| **Vorlage:** mit Namen | Wechselt mit jedem Klick zur nächsten der zehn Vorlagen |
| **Workspace öffnen** | Wechselt in den Arbeitsbereich |
| **Demo laden** | Öffnet `demo/project`, wenn du im Engine-Repository startest |
| **Zuletzt geöffnete Projekte** | Bis zu zehn Einträge, ein Klick öffnet das Projekt |

Wähle beim Anlegen immer den Modus 2D, auch für Spiele mit 3D-Bühne. Der Modus 3D ist ein Platzhalter ohne Bild.

> [!IMPORTANT]
> **Wichtig beim Projektwechsel:** Öffnest du ein anderes Projekt, wechseln Editor, Linter und Dateiliste. Die Vorschau lädt weiter das Projekt, mit dem du das Studio gestartet hast. Starte das Studio deshalb mit dem neuen Ordner neu.

## Arbeitsbereich

### Werkzeugleiste

| Knopf | Wirkung |
| :-- | :-- |
| **Hauptmenü** | Zurück zur Startseite |
| **Neues Projekt** | Derselbe Dialog wie auf der Startseite |
| **Speichern (Ctrl+S)** | Speichert die offene Datei, prüft sie und lädt die Vorschau neu |
| **Run Lint** | Prüft das ganze Projekt |
| **Flow-Graph** | Blendet den Story-Graphen ein oder aus |
| **Step Into**, **Step Over**, **Continue** | Steuern das Skript, siehe [Debugger](#debugger) |
| **Reload** | Lädt die Vorschau neu |
| **Mode: 2D** | Schaltet auf den Platzhalter für 3D um. Danach zeigt die Vorschau kein Bild mehr, ein zweiter Klick schaltet zurück |
| **Export** | Schreibt `game.vpak` und Startskripte nach `<Projekt>/dist`, ohne Laufzeit-JAR |
| **Palette** | Öffnet die Befehlspalette |

Links in der Leiste stehen Version, Projekttitel und Bildrate.

### Spalte 1: Project Explorer, Editor & Assets

- **Editor:** ein Textfeld für die offene `.vjava`-Datei. Eine Zeile darunter zeigt den Stand.
- **Dateiknöpfe:** wechseln zwischen den Skripten des Projekts.
- **Importieren…:** kopiert eine `.vjava`-Datei ins Projekt. Gibt es den Namen schon, bekommt die Kopie die Endung `_import` und eine Nummer.
- **Asset-Knöpfe:** zeigen Bildgröße, Tonrate oder Dateigröße. Töne werden dabei abgespielt.
- **Unused Cleanup:** verschiebt unbenutzte Assets in den Ordner `.trash/`. **Undo Cleanup** holt sie zurück.

Prüfe nach dem Aufräumen die Vorschau. Pfade, die erst im Java-Code entstehen, erkennt die Suche nicht zuverlässig.

### Spalte 2: Static Analysis & Story Flow-Graph

- **Meldungen:** Ein Klick öffnet die Datei. Die Zeilennummer steht in der Statuszeile, der Editor springt nicht dorthin.
- **One-Click Auto-Fix:** behebt Meldungen, für die es eine automatische Korrektur gibt.
- **Zielprofil:** wechselt durch Geräteprofile wie Steam Deck, Pixel 8 oder Web-Browser. Danach erscheinen Warnungen, was dort nicht passt.
- **Auf Gerät ausführen:** installiert eine fertige APK per `adb` auf einem Android-Gerät. Den Pfad liest das Studio aus `kagayaki.toml`. Gebaut wird die APK dabei nicht.
- **Story-Graph:** eine Liste der Labels und ihrer Sprünge. Ein Klick auf ein Label lässt die laufende Vorschau dorthin springen. Nicht erreichbare Labels stehen unter „Unreachable“.

### Spalte 3: Live State Variables & Debugger

- **Variablen:** Du siehst alle Spielvariablen und kannst sie ändern. Enter übernimmt den Wert. Passt er nicht zum Typ, bleibt der alte.
- **Debugger-Status:** aktuelles Label und Zustand des Skripts.
- **Live Director Snippet:** Textvorschlag aus dem Live-Regisseur. Er lautet `move <tag> xpos <x> ypos <y>` und ist **kein** gültiges vJava. Schreibe stattdessen `move <tag> to <x> <y>`.

### Studio & Engine Console

Die Konsole unten zeigt die letzten zwölf Meldungen, auch die aus `engine.logInfo(...)` in deinen Java-Blöcken.

### Beenden

Hast du ungespeicherte Änderungen, fragt das Studio „Änderungen speichern?“ mit **Speichern**, **Verwerfen** und **Abbrechen**.

## Befehlspalette

`Ctrl+Shift+P` öffnet eine Suche über alle Befehle. Enter führt den obersten Treffer aus.

| Befehl | Hinweis |
| :-- | :-- |
| Run Lint | Die Palette zeigt dazu `F5`. Diese Taste ist nicht belegt |
| Live Reload | wie `Shift+R` in der Vorschau |
| Save Active Script | wie `Ctrl+S` |
| Toggle Flow Graph | |
| Unused Assets Cleanup | |
| Toggle Render Mode (2D/3D) | |
| Keyboard Shortcuts | wie `F1` |
| Run Release PreFlight | Läuft, zeigt aber kein Ergebnis an. Nutze stattdessen `preflight` auf der [Kommandozeile](../reference/cli-and-build-tasks.md) |
| Multi-Instanz-Test (Server + 3 Clients) | startet vier Instanzen, Ausgaben stehen in der Konsole |
| KIR-Explorer (Passes) | zeigt den Zwischencode der offenen Datei nach jedem Übersetzungsschritt |
| Zielprofil: `<Gerät>` | wählt ein Geräteprofil direkt |
| Zielprofil: Ohne Simulation | schaltet die Prüfung ab |
| Auf Gerät ausführen | wie der Knopf |

## Tastenkürzel

### Im Studio-Fenster

| Taste | Wirkung |
| :-- | :-- |
| `F1` | Hilfe ein und aus |
| `Esc` | Dialog schließen |
| `Ctrl+Shift+P` | Befehlspalette |
| `Ctrl+S` | Speichern, Linter, Vorschau neu laden |
| `Tab`, `Shift+Tab` | Nächster und voriger Knopf |
| `Enter` | Knopf auslösen |
| `F8` | Barrierefreiheits-Inspektor |

Auch unter macOS gilt `Ctrl`, nicht die Befehlstaste.

### In der Vorschau, nur im Studio

| Taste | Wirkung |
| :-- | :-- |
| `Shift+R` | Skripte neu laden |
| `D` | [Live-Regisseur](#live-regisseur). Nicht, solange WASD eine Figur steuert |
| `Shift+I` | Style-Inspektor für Screens |
| `Shift+C` | Koordinaten-Picker mit Verlauf |
| `Shift+O` | Java-Konsole mit Sprung zu einem Label |
| `F4` | 3D-Debugansicht mit freier Kamera. Nur, wenn eine 3D-Bühne steht. `C` kopiert die Position als vJava-Zeile |

### In jeder Spielansicht

| Taste | Wirkung |
| :-- | :-- |
| `F9` | Trefferflächen anzeigen |
| `Shift+B` | Sprechblasen verschieben |
| `Shift+F7` | Sicherheitsbereiche für Handys anzeigen |
| `V` | Texte vorlesen |

Die normalen Spieltasten wie Leertaste, `S`, `L`, `A` und `H` gelten auch in der Vorschau. Sie stehen unter [Eingabe](../reference/statements/eingabe-koerper-tilemap.md).

## Neu laden bei laufendem Spiel

Beim Neuladen liest die Engine alle Skripte ein und setzt das Spiel an derselben Stelle fort. Variablen und Position bleiben erhalten, Screens werden neu aufgebaut. Ist ein Skript fehlerhaft, läuft der alte Stand weiter, und eine Meldung „Reload Error“ erscheint.

| Änderung | Lädt von selbst? |
| :-- | :-- |
| `.vjava` im Studio gespeichert | ja, durch `Ctrl+S` |
| `.vjava` in einem anderen Editor gespeichert | nein, drücke `Shift+R` in der Vorschau |
| `.vjava` mit `object3d` oder `room3d` in einem anderen Editor | ja, nach etwa einer halben Sekunde |
| `.java`-Datei im Projekt | ja, nach etwa einer halben Sekunde |
| 3D-Modelle und ihre Texturen | ja, nach etwa einer halben Sekunde |

Ein neu gebauter 3D-Raum steht wieder wie im Skript beschrieben. Neu gestartet werden muss das Spiel, wenn du `default`-Werte änderst und den neuen Startwert sehen willst. Laufende Spiele behalten den alten Wert.

## Live-Regisseur

Mit `D` in der Vorschau öffnest du den Live-Regisseur. Er stellt Figuren per Maus und schreibt das Ergebnis ins Skript.

1. Wähle oben die Figur.
2. Ändere Attribute, oder schiebe die Regler für `xpos`, `ypos`, `zoom` und `alpha`. Du kannst die Figur auch auf der Bühne ziehen.
3. Klicke auf **Apply & Write to .vjava**.

Das Studio ändert die passende `show`-Zeile: Figur, Attribute und Position werden ersetzt, ein `with` bleibt stehen. Sichere die Datei vorher, zum Beispiel mit Git. **Refresh** liest den Stand der Bühne neu ein.

## Debugger

### Im Studio

| Knopf | Was er wirklich tut |
| :-- | :-- |
| **Step Into** | Startet das Skript oder geht bis zur nächsten Interaktion, also bis zur nächsten Textzeile, Auswahl oder Eingabe |
| **Step Over** | Wie Step Into, läuft aber durch aufgerufene Labels hindurch |
| **Continue** | Geht genau eine Interaktion weiter |

Breakpoints lassen sich im Studio nicht setzen. Dafür gibt es den Debug-Adapter.

### Mit Breakpoints: der Debug-Adapter

`de.swfdtf.lsp.VJavaDebugAdapter` spricht das Debug Adapter Protocol, das viele Editoren verstehen. Er läuft über die Standard-Ein- und -Ausgabe oder mit `--socket <Port>`:

```bash
java -cp kagayaki-<Version>-all.jar de.swfdtf.lsp.VJavaDebugAdapter --socket 4711
```

- `launch` mit `program` startet einen Projektordner oder eine `.vjava`-Datei in einer eigenen Laufzeit.
- Es gibt Breakpoints mit Bedingung und Trefferzahl, Step Into, Over und Out, Schritte zurück, Variablen, Aufrufstapel und das Auswerten von Ausdrücken.
- Breakpoints wirken auf Anweisungen direkt im Label. In `if`- oder `menu`-Blöcken rücken sie zur nächsten solchen Anweisung.
- An ein laufendes Spiel kannst du dich so nicht anhängen.

Wie du Editoren einrichtest, steht unter [Werkzeuge und Linting einrichten](setup-tooling-and-linting.md).

## Vergleichen und Zusammenführen (Diff)

Im Studio gibt es keine Diff-Ansicht. Klassen für Git-Vergleich, Konfliktlösung und Vergleich zweier Story-Graphen sind vorhanden, aber an kein Fenster angeschlossen. Vergleiche Skripte mit Git oder deinem Editor:

```bash
git diff -- project/main.vjava
```

## Node-Graph: Geschichte als Knoten

Die Klasse `VisualNodeGraphEditor` wandelt ein Skript in Knoten und Kanten um und schreibt daraus wieder vJava. Sie hat **keine Oberfläche im Studio**. Der Story-Graph in Spalte 2 ist nur eine Anzeige. Du nutzt die Klasse aus Java:

```java
import de.swfdtf.tools.VisualNodeGraphEditor;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class GraphBeispiel {
    public static void main(String[] args) throws IOException {
        Path datei = Path.of(args[0]);
        VisualNodeGraphEditor editor = new VisualNodeGraphEditor();
        var graph = editor.importFromSource(datei, Files.readString(datei));
        graph.addDialogueLine("start", "lena", "Neue Zeile aus dem Graphen.");
        System.out.println(editor.exportToVJava(graph));
    }
}
```

### Was Hin- und Rückweg überstehen

**Der Rückweg ist nicht verlustfrei.** Schreibe das Ergebnis nie ungeprüft über dein Skript.

| Bestandteil | Nach Import und Export |
| :-- | :-- |
| Text vor dem ersten Label | bleibt unverändert, auch Kommentare |
| `scene` | nur die erste je Label, ohne `with` |
| Dialogzeilen | Sprecher und Text bleiben, `with` fehlt |
| Java-Blöcke | Code bleibt, Einrückung wird vereinheitlicht, der Titel hinter `::` fehlt |
| Auswahl in `menu` | Text und Ziel bleiben, wenn die Option zu einem Label springt |
| `jump` am Ende eines Labels | der letzte Sprung bleibt |
| Reihenfolge im Label | geht verloren. Ausgegeben wird immer: Szene, Java-Blöcke, Dialoge, ein Menü, Sprung oder `return` |

Verloren gehen:

- alle übrigen Anweisungen, zum Beispiel `show`, `hide`, `play`, `$`, `if`, `pause` und `with`
- im Menü: Überschrift, Bedingungen, `timeout`, der Inhalt der Optionen und Optionen ohne Sprung
- mehrere Menüs in einem Label werden zu einem
- Kommentare in Labels
- Parameter eines Labels und die Java-Blöcke in solchen Labels
- der Wert hinter `return`
- Definitionen, die zwischen oder hinter Labels stehen
- die Lage der Knoten, denn sie wird nicht in der Datei gespeichert

Gut geeignet ist die Klasse deshalb für neue Gerüste und Auswertungen, nicht zum Bearbeiten fertiger Skripte.

### Block-Skripte

`BlockScriptBridge` übersetzt einfache Skripte in Bausteine und zurück, ebenfalls ohne Oberfläche. Erlaubt sind nur ganzzahlige `default`-Variablen, Dialog, Zuweisung und Addition, `if` mit einem Zahlenvergleich, einfache Menüs, `jump` und `return`. Alles andere lehnt die Klasse mit Angabe der Zeile ab.

## Was eingebaut ist und was nur als Klasse existiert

| Bereich | Im Studio eingebaut | Nur als Java-Methode oder Klasse |
| :-- | :-- | :-- |
| Text | Editor, Speichern, Importieren | Suchen und Ersetzen, Lesezeichen, Wortzahl, `EditorMacro`, `ScopedSearchReplace` |
| Prüfung | Linter, Auto-Fix, Zielprofile | Übersetzungsmatrix, Diagnosepaket als ZIP |
| Story | Story-Graph als Liste | Graph als Datei, `VisualNodeGraphEditor`, `BlockScriptBridge`, `StoryGraphStructuralDiff` |
| Bühne | Live-Regisseur, Koordinaten-Picker, Style-Inspektor | `TimelineScriptSync`, `AnimGraphEditor`, `PostFxNodeEditor`, `CrtCalibrationWidget` |
| 3D | Debugansicht mit `F4` | `WorldEditorViewport`, `SplineRoadTool`, `TerrainSculptor`, `PrefabStampTool`, `ModularSocketSnapper`, `MaterialPreviewViewport`, `Studio3DInspectorService` |
| Fehlersuche | Schritte, Variablen ändern | `SharedDebugSession`, `FrameCaptureInspector`, `HotSwapPatchEngine`, `HotSwapCompatibilityCheck` |
| Fenster | feste Spalten | Anordnungen, Farbvarianten, Skalierung, abgelöste Fenster (`DetachedWindowManager`, `StudioUndockedWindowManager`) |
| Git | nichts | `DialogScriptGitDiffService`, `GitDiffViewer` und die übrigen Klassen im Paket `de.swfdtf.git` |
| Einführung | Hilfe mit `F1` | `StudioTutorialOverlay` |

Die Kommandozeile bietet einen Teil davon ohne Studio, zum Beispiel den Story-Graphen als Datei:

```bash
java -cp kagayaki-<Version>-all.jar de.swfdtf.tools.StudioCliRunner flow-graph project graph.mmd
```

## Einstellungen des Studios

Das Studio merkt sich zuletzt geöffnete Projekte, Vorlage, Fenstergröße und Ansicht in `~/.kagayaki/studio.json`. Geschrieben wird beim Beenden. Einige Werte haben keinen Schalter im Fenster und lassen sich nur dort ändern, während das Studio geschlossen ist:

| Feld | Werte |
| :-- | :-- |
| `layoutPreset` | `DOCKING`, `COMPACT`, `DEBUG` |
| `uiScale` | 0.8 bis 1.5 |
| `windowWidth`, `windowHeight` | Standard 1600 und 900 |

Hilft nichts anderes, lösche die Datei. Das Studio startet dann mit Standardwerten.

## Troubleshooting

| Problem | Ursache | Lösung |
| :-- | :-- | :-- |
| Vorschau zeigt das alte Projekt | Sie bleibt beim Projekt des Starts | Starte das Studio mit dem neuen Ordner neu |
| Änderung aus dem eigenen Editor wirkt nicht | Normale `.vjava`-Dateien werden nicht überwacht | Drücke `Shift+R` in der Vorschau |
| „Reload Error“ | Ein Skript oder Java-Block ist fehlerhaft | Lies die Konsole und führe **Run Lint** aus. Der alte Stand läuft so lange weiter |
| Neuer `default`-Wert erscheint nicht | Das laufende Spiel behält seine Variablen | Beginne ein neues Spiel, oder ändere den Wert in Spalte 3 |
| Vorschau ist schwarz | Der Modus steht auf 3D | Klicke auf **Mode**, oder setze `"renderMode": "2D"` |
| `Shift+R` oder `D` reagiert nicht | Das falsche Fenster hat den Fokus, oder WASD steuert eine Figur | Klicke in die Vorschau. Nutze sonst **Reload** in der Werkzeugleiste |
| „Demo laden“ findet nichts | `demo/project` gibt es nur im Engine-Repository | Lege mit **Neues Projekt** ein eigenes an |
| Export startet nicht | Der Studio-Export enthält keine Laufzeit-JAR | Ergänze sie wie unter [Bauen und verteilen](build-and-distribute.md#die-laufzeit-jar) |
| Kein Fenster unter Linux über SSH | Es gibt keinen Bildschirm | Nutze die Kommandozeile oder `--headless --smoke-test` |
