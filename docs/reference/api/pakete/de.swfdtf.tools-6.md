# `de.swfdtf.tools`: PortabilityDashboard.Row bis ScriptFlowGraphExporter.FlowGraph

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `PortabilityDashboard.Row`

```text
static final record PortabilityDashboard.Row
```

Zustand einer Zielplattform.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `PortabilityLinter.Target` | Zielplattform |
| `build` | `PortabilityDashboard.BuildStatus` | Status des letzten Builds |
| `testsPassed` | `int` | bestandene Tests des letzten Laufs |
| `testsFailed` | `int` | fehlgeschlagene Tests des letzten Laufs |
| `issues` | `List<PortabilityDashboard.Issue>` | offene Kompatibilitätsbefunde, nach Datei und Zeile sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(PortabilityLinter.Target target, PortabilityDashboard.BuildStatus build, int testsPassed, int testsFailed, List<PortabilityDashboard.Issue> issues)` | Erzeugt die Zeile und kopiert die Befundliste. | `target`: Zielplattform<br>`build`: Status des letzten Builds<br>`testsPassed`: bestandene Tests<br>`testsFailed`: fehlgeschlagene Tests<br>`issues`: Befunde | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PortabilityLinter.Target target()` | – | – | – | – |
| `PortabilityDashboard.BuildStatus build()` | – | – | – | – |
| `int testsPassed()` | – | – | – | – |
| `int testsFailed()` | – | – | – | – |
| `List<PortabilityDashboard.Issue> issues()` | – | – | – | – |

## `PortabilityDashboard.Snapshot`

```text
static final record PortabilityDashboard.Snapshot
```

Gesamtzustand nach einem Build.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `buildCount` | `long` | Anzahl der verarbeiteten Builds |
| `rows` | `List<PortabilityDashboard.Row>` | eine Zeile je Zielplattform in Aufzählungsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(long buildCount, List<PortabilityDashboard.Row> rows)` | Erzeugt den Zustand und kopiert die Zeilen. | `buildCount`: Anzahl der verarbeiteten Builds<br>`rows`: Zeilen je Zielplattform | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long buildCount()` | – | – | – | – |
| `List<PortabilityDashboard.Row> rows()` | – | – | – | – |

## `PortabilityDashboard.SourceLink`

```text
static final record PortabilityDashboard.SourceLink
```

Verweis auf eine Quellzeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | absoluter Pfad der Datei |
| `line` | `int` | Zeile, 1-basiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SourceLink(String file, int line)` | – | `file`<br>`line` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | Darstellung im Format `datei:zeile`. | – | Verweis als Text | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `PortabilityLinter`

```text
final class PortabilityLinter
```

Portabilitäts-Linter (`#5508`) und verbotene-API-Gate (`#5509`). Scannt Java-Quelltext (Projektcode und Plugins) auf APIs, die auf einem Zielsystem nicht verfügbar sind: `java.awt`, `javax.imageio`, `java.io.File`, dynamisches Klassenladen und hartcodierte Windows-Pfadtrenner in String-Literalen. Kommentare und Literale werden vor dem Regelabgleich ausgeblendet, damit Treffer in Kommentaren nicht gemeldet werden; Pfadtrenner werden nur in Literalen geprüft. Der Scanner arbeitet rein textuell und ist daher eine Heuristik: vollständige Typprüfung findet der Compiler des jeweiligen Ziels.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PortabilityLinter.Finding> scanSource(String fileName, String source, PortabilityLinter.Target target)` | Scannt einen einzelnen Quelltext für ein Ziel. | `fileName`: Anzeigename der Datei (für die Findings)<br>`source`: vollständiger Quelltext<br>`target`: Zielplattform | Verstöße in Zeilenreihenfolge, leer wenn portabel | – |
| `static List<PortabilityLinter.Finding> scanTree(Path root, PortabilityLinter.Target target)` | Scannt alle `.java`-Dateien unterhalb einer Wurzel für ein Ziel. Versteckte Verzeichnisse und `build`-Ordner werden übersprungen. | `root`: Projekt- oder Plugin-Wurzel<br>`target`: Zielplattform | alle Verstöße, sortiert nach Datei und Zeile | `IOException`: wenn die Wurzel nicht gelesen werden kann |
| `static void requireCompatible(Path root, PortabilityLinter.Target target)` | Bricht ab, sobald der Baum für das Ziel nicht portabel ist (`#5509`). | `root`: Projekt- oder Plugin-Wurzel<br>`target`: Zielplattform | – | `IOException`: wenn die Wurzel nicht gelesen werden kann<br>`IllegalStateException`: mit allen Fundstellen als Zeilen `datei:zeile api — Grund` |

## `PortabilityLinter.Finding`

```text
static final record PortabilityLinter.Finding
```

Ein einzelner Verstoß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | Pfad relativ zur Wurzel, mit `/` als Trenner |
| `line` | `int` | 1-basierte Zeilennummer |
| `api` | `String` | Name der verbotenen API oder des Musters |
| `reason` | `String` | Begründung für Ziel-Inkompatibilität |
| `target` | `PortabilityLinter.Target` | betroffenes Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String file, int line, String api, String reason, PortabilityLinter.Target target)` | – | `file`<br>`line`<br>`api`<br>`reason`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String api()` | – | – | – | – |
| `String reason()` | – | – | – | – |
| `PortabilityLinter.Target target()` | – | – | – | – |

## `PortabilityLinter.Target`

```text
static final enum PortabilityLinter.Target
```

Zielplattform, für die ein Finding gilt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WEB` | Browser (WebAssembly / WebGL2). |
| `IOS` | iOS (AOT, kein Dynamic Class Loading). |
| `ANDROID` | Android. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortabilityLinter.Target[] values()` | – | – | – | – |
| `static PortabilityLinter.Target valueOf(String name)` | – | `name` | – | – |

## `PortableLqaPack`

```text
final class PortableLqaPack
```

Lektoratspaket als einzelne HTML-Datei (`#2763`): Zeilen, Aufnahmen und Kontextbilder sind eingebettet; die Hinweise lädt der Lektor als JSON herunter, das Studio liest sie wieder ein.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void export(LocalizationWorkspace workspace, Path project, Path target)` | Schreibt das Paket. | `workspace`: Arbeitsstand<br>`project`: Projektordner; Aufnahmen `assets/audio/vo/<id>.ogg` und Bilder `assets/lqa/<id>.png` werden eingebettet, wenn es sie gibt<br>`target`: HTML-Datei | – | `IOException`: bei Lese- oder Schreibfehlern |

## `PortCli`

```text
final class PortCli
```

Portierungs-Befehl `port` (`#5571`) ohne Studio-Oberfläche: Zielwahl, Linter und, mit `--run`, Installation und Start per ADB. Aufruf: `StudioCliRunner port <projectDir> --target android [--run] [--adb <pfad>]`. Der APK-Build ist nicht Teil dieses Befehls; das APK muss unter `[android] apk` in `kagayaki.toml` liegen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TARGETS` | `List<String>` | – | Ziele, die dieser Befehl bereitstellen kann. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int run(Path projectDir, String[] args, PrintStream out, PrintStream err)` | Führt den Befehl aus. | `projectDir`: Projektverzeichnis<br>`args`: Optionen nach dem Projektverzeichnis<br>`out`: Ausgabe<br>`err`: Fehlerausgabe | `0` bei Erfolg, `1` bei Lint- oder Geräte-Fehlern, `2` bei falscher Verwendung | `IOException`: wenn `kagayaki.toml` keine gültige `[android]`-Konfiguration hat |

## `PortingAssistant`

```text
final class PortingAssistant
```

Schrittmodell des Portierungsassistenten für eine neue Plattform (`#5569`). Die Schritte laufen in fester Reihenfolge: Zielwahl, Profil, Linterbefunde, Testbuild. Ein Schritt lässt sich nur abschließen, wenn er der nächste offene ist. Der Lint-Schritt gelingt nur ohne Fehler, der Testbuild nur bei erfolgreichem Lauf. Dieses Modell enthält keine Oberfläche und startet keinen Build; Studio-Dialog und Web-Build-Anbindung sind nicht umgesetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortingAssistant()` | Erzeugt einen Assistenten ohne abgeschlossene Schritte. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<PortingAssistant.Step> nextStep()` | Liefert den nächsten offenen Schritt. | – | nächster Schritt; leer, wenn alle Schritte abgeschlossen sind | – |
| `void complete(PortingAssistant.Step step, String detail)` | Schließt den nächsten offenen Schritt ab. | `step`: Schritt, der erwartet wird<br>`detail`: Notiz | – | `IllegalStateException`: wenn `step` nicht der nächste offene Schritt ist |
| `void reviewLint(int errorCount)` | Prüft die Linterbefunde und schließt den Lint-Schritt nur bei null Fehlern ab. | `errorCount`: Anzahl der Linterfehler | – | `IllegalStateException`: bei offenen Fehlern oder falschem Schritt |
| `void reportTestBuild(boolean success)` | Meldet das Ergebnis des Testbuilds und schließt den Schritt nur bei Erfolg ab. | `success`: `true`, wenn der Testbuild gelungen ist | – | `IllegalStateException`: bei fehlgeschlagenem Build oder falschem Schritt |
| `List<PortingAssistant.Completed> completedSteps()` | Liefert die abgeschlossenen Schritte in Reihenfolge. | – | unveränderliche Kopie der Liste | – |

## `PortingAssistant.Completed`

```text
static final record PortingAssistant.Completed
```

Ein abgeschlossener Schritt mit Notiz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `step` | `PortingAssistant.Step` | abgeschlossener Schritt |
| `detail` | `String` | kurze Notiz, z. B. gewähltes Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Completed(PortingAssistant.Step step, String detail)` | Validiert den Eintrag. | `step`: Schritt<br>`detail`: Notiz | `NullPointerException`: bei `null`-Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PortingAssistant.Step step()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `PortingAssistant.Step`

```text
static final enum PortingAssistant.Step
```

Schritte des Assistenten in ihrer festen Reihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TARGET` | Auswahl der Zielplattform. |
| `PROFILE` | Auswahl des Build-Profils. |
| `LINT_REVIEW` | Durchsicht der Linterbefunde. |
| `TEST_BUILD` | Testbuild der Zielplattform. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortingAssistant.Step[] values()` | – | – | – | – |
| `static PortingAssistant.Step valueOf(String name)` | – | `name` | – | – |

## `PortingEffortEstimator`

```text
final class PortingEffortEstimator
```

Portierungsaufwand-Schätzer (`#5599`). Prüft ein Projekt auf Java-APIs und Binärdateien, die auf einer Zielplattform nicht verfügbar sind, und zählt die blockierenden Befunde je Plattform. Der Aufwand ist eine Heuristik (`HOURS_PER_BLOCKER` je Befund), keine Messung. Java-Quelltext wird über `PortabilityLinter#scanTree` geprüft. Binärdateien im Projekt werden nach Dateiendung bewertet: native Bibliotheken (`.dll`, `.dylib`, `.exe`) blockieren alle Ziele, `.so` sowie Plugin-JARs (`.jar`) Web und iOS, weil dort kein dynamisches Laden möglich ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HOURS_PER_BLOCKER` | `double` | `2.0` | Aufwand in Stunden je blockierendem Befund (Heuristik). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortingEffortEstimator.Report estimate(Path root)` | Schätzt den Portierungsaufwand eines Projektverzeichnisses. | `root`: Projektwurzel | Bericht mit einem Ergebnis je `PortabilityLinter.Target` | `IOException`: wenn das Projekt nicht gelesen werden kann |
| `static String render(PortingEffortEstimator.Report report)` | Textdarstellung des Berichts: je Plattform Status, Aufwand und die blockierenden Befunde. | `report`: Bericht aus `estimate(Path)` | mehrzeiliger Text | – |

## `PortingEffortEstimator.Blocker`

```text
static final record PortingEffortEstimator.Blocker
```

Blockierender Befund einer Zielplattform.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `location` | `String` | Fundstelle relativ zur Projektwurzel, mit `/` als Trenner; bei Java mit Zeilennummer |
| `api` | `String` | verbotene API oder Art der Binärdatei |
| `reason` | `String` | Begründung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blocker(String location, String api, String reason)` | – | `location`<br>`api`<br>`reason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String location()` | – | – | – | – |
| `String api()` | – | – | – | – |
| `String reason()` | – | – | – | – |

## `PortingEffortEstimator.PlatformEstimate`

```text
static final record PortingEffortEstimator.PlatformEstimate
```

Ergebnis für eine Zielplattform.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `PortabilityLinter.Target` | Zielplattform |
| `blockers` | `List<PortingEffortEstimator.Blocker>` | blockierende Befunde in stabiler Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformEstimate(PortabilityLinter.Target target, List<PortingEffortEstimator.Blocker> blockers)` | Kompakter Konstruktor: kopiert die Befundliste unveränderlich. | `target`<br>`blockers` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean blocked()` | Ob mindestens ein Befund das Ziel blockiert. | – | `true`, wenn blockierende Befunde vorliegen | – |
| `double effortHours()` | Geschätzter Aufwand in Stunden. | – | Befundanzahl mal `PortingEffortEstimator#HOURS_PER_BLOCKER` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PortabilityLinter.Target target()` | – | – | – | – |
| `List<PortingEffortEstimator.Blocker> blockers()` | – | – | – | – |

## `PortingEffortEstimator.Report`

```text
static final record PortingEffortEstimator.Report
```

Gesamtbericht über alle Zielplattformen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `platforms` | `List<PortingEffortEstimator.PlatformEstimate>` | je Zielplattform ein Ergebnis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<PortingEffortEstimator.PlatformEstimate> platforms)` | Kompakter Konstruktor: kopiert die Plattformliste unveränderlich. | `platforms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<PortingEffortEstimator.PlatformEstimate> platforms()` | – | – | – | – |

## `PostFxNodeEditor`

```text
final class PostFxNodeEditor extends UiNode
```

Knoteneditor für den `PostFxComposer` (`#1552`): Ausgang eines Knotens per Ziehen auf einen Eingang verbinden. Verbindungen, die einen Zyklus schlössen, werden abgelehnt; jeder Stand wird mit dem RenderGraph des Composers geprüft, und nur ein gültiger Graph lässt sich als `.vjava`-Preset speichern. Noch nicht in das `StudioWindowController`-Layout eingehängt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NODE_WIDTH` | `float` | `140.0` | Breite eines Knotens. |
| `NODE_HEIGHT` | `float` | `56.0` | Höhe eines Knotens. |
| `PORT` | `float` | `14.0` | Kantenlänge eines Anschlusses. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PostFxNodeEditor()` | Erzeugt den Editor mit Quelle und Ausgabe. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String addNode(PostFxNodeEditor.Kind kind, float x, float y)` | Legt einen Knoten an. | `kind`: Art<br>`x`: Position im Editor<br>`y`: Position im Editor | ID (`scene`, `backbuffer` oder Art mit laufender Nummer) | – |
| `boolean connect(String from, String to, int port)` | Verbindet den Ausgang eines Knotens mit einem Eingang; eine vorhandene Verbindung wird ersetzt. | `from`: Quelle<br>`to`: Ziel<br>`port`: Eingangsnummer | `false`, wenn abgelehnt (Zyklus oder unmöglicher Anschluss); der Graph bleibt dann unverändert | – |
| `String inputOf(String id, int port)` | Liefert die Quelle eines Eingangs. | `id`: Knoten<br>`port`: Eingang | Quell-ID oder `null` | – |
| `String message()` | Liefert die letzte Meldung. | – | Meldung oder leer | – |
| `List<String> validate()` | Prüft den Graphen. | – | Probleme; leer = gültig | – |
| `String toVJava()` | Erzeugt das Preset: je Zeile der Composer-Deklaration ein `define`. | – | `.vjava`-Quelltext | `IllegalStateException`: bei ungültigem Graphen |
| `boolean save(Path file)` | Speichert einen gültigen Graphen. | `file`: Zieldatei | `false` bei ungültigem Graphen (Meldung in `message()`, nichts geschrieben) | `IOException`: bei Schreibfehlern |
| `Rect2f outputPort(String id)` | Fläche eines Ausgangsanschlusses. | `id`: Knoten | Rechteck | – |
| `Rect2f inputPort(String id, int port)` | Fläche eines Eingangsanschlusses. | `id`: Knoten<br>`port`: Eingang | Rechteck | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `PostFxNodeEditor.Kind`

```text
static final enum PostFxNodeEditor.Kind
```

Knotenarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOURCE` | Szenenbild (genau einmal). |
| `BLUR` | Weichzeichner. |
| `BLOOM` | Bloom. |
| `LUT` | Farbtabelle. |
| `BLEND` | Mischen zweier Bilder. |
| `OUTPUT` | Bildschirm (genau einmal). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PostFxNodeEditor.Kind[] values()` | – | – | – | – |
| `static PostFxNodeEditor.Kind valueOf(String name)` | – | `name` | – | – |
| `int inputs()` | Anzahl der Eingänge. | – | Eingänge | – |

## `PrefabStampTool`

```text
final class PrefabStampTool
```

Prefab-Stamp-Werkzeug des Level-Editors (`#3846`): setzt ganze Entity-Prefabs auf Terrain oder Meshes, richtet sie an der Oberflächennormale aus und wendet optional eine Zufallsdrehung um die Normale sowie Skalierungs-Jitter an. Die Normale wird aus der Oberfläche am Stempelpunkt und an acht Punkten auf dem Wurzelring des Prefabs gemittelt (robust gegen kleine Unebenheiten). Anschließend wird das Prefab senkrecht so verschoben, dass sein höchster Wurzelpunkt die Oberfläche genau berührt: nichts schwebt, die übrigen Wurzelpunkte sind höchstens eingegraben. Die Ergebnisse (`Placement`) tragen die volle Ausrichtung und Skalierung; das `WorldEditorScene.EditorEntity` der Szene speichert bisher nur Position und Gier und nimmt sie noch nicht auf. Nicht thread-sicher (Zufallsfolge).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrefabStampTool(PrefabStampTool.Settings settings)` | Erzeugt das Werkzeug. | `settings`: Einstellungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<PrefabStampTool.Placement> stamp(PrefabStampTool.Prefab prefab, PrefabStampTool.Surface surface, double x, double z)` | Stempelt ein Prefab an einen Punkt der Oberfläche. | `prefab`: Prefab<br>`surface`: Oberfläche<br>`x`: Welt X<br>`z`: Welt Z | Platzierung oder leer, wenn dort keine Oberfläche liegt | – |
| `static Vec3 ringPoint(double radius, int index, int count, double phase)` | Punkt auf dem Wurzelring in lokalen Koordinaten (XZ-Ebene). | `radius`: Ringradius<br>`index`: Punktindex<br>`count`: Punktzahl<br>`phase`: Startwinkel in Radiant | lokaler Punkt mit `y = 0` | – |
| `static PrefabStampTool.Surface terrain(TerrainSculptor terrain, double originX, double originY, double originZ)` | Terrain-Oberfläche über einer `TerrainSculptor`-Höhenkarte; Dreiecke wie im Physik-Collider und im CDLOD-Gitter (Diagonale von `(x, z)` nach `(x+1, z+1)`). | `terrain`: Höhenkarte<br>`originX`: Weltposition des Texels `(0, 0)` in X<br>`originY`: vertikaler Versatz<br>`originZ`: Weltposition des Texels `(0, 0)` in Z | Oberfläche | – |
| `static PrefabStampTool.Surface mesh(float[] vertices, int[] triangles)` | Mesh-Oberfläche: die nach oben zeigenden Dreiecke eines Dreiecksnetzes; getroffen wird das höchste Dreieck über dem Punkt (Brute Force, gedacht für Editor-Stempel einzelner Objekte). | `vertices`: Eckpunkte `x, y, z` hintereinander<br>`triangles`: Indexdreiecke (je drei Indizes, so geordnet, dass `(b − a) × (c − a)` nach +Y zeigt) | Oberfläche | `IllegalArgumentException`: bei ungültigen Feldlängen |

## `PrefabStampTool.Hit`

```text
static final record PrefabStampTool.Hit
```

Oberflächentreffer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `point` | `Vec3` | Punkt auf der Oberfläche |
| `normal` | `Vec3` | Einheitsnormale (zeigt nach oben) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(Vec3 point, Vec3 normal)` | – | `point`<br>`normal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 point()` | – | – | – | – |
| `Vec3 normal()` | – | – | – | – |

## `PrefabStampTool.Part`

```text
static final record PrefabStampTool.Part
```

Teil eines Prefabs (eine Entity des Entity-Baums).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Entity-Name |
| `offset` | `Vec3` | Position relativ zum Prefab-Ursprung (Wurzelpunkt am Boden, Y nach oben) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Part(String name, Vec3 offset)` | Prüft die Angaben. | `name`<br>`offset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Vec3 offset()` | – | – | – | – |

## `PrefabStampTool.PlacedPart`

```text
static final record PrefabStampTool.PlacedPart
```

Platzierte Entity eines Prefabs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Entity-Name |
| `position` | `Vec3` | Weltposition |
| `rotation` | `Quat` | Weltdrehung |
| `scale` | `double` | Maßstab |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlacedPart(String name, Vec3 position, Quat rotation, double scale)` | – | `name`<br>`position`<br>`rotation`<br>`scale` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Vec3 position()` | – | – | – | – |
| `Quat rotation()` | – | – | – | – |
| `double scale()` | – | – | – | – |

## `PrefabStampTool.Placement`

```text
static final record PrefabStampTool.Placement
```

Ergebnis eines Stempels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `prefab` | `String` | Prefab-Name |
| `position` | `Vec3` | Weltposition des Prefab-Ursprungs (Wurzelpunkt) |
| `rotation` | `Quat` | Weltdrehung des Prefabs |
| `scale` | `double` | Maßstab |
| `parts` | `List<PrefabStampTool.PlacedPart>` | platzierte Entities |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(String prefab, Vec3 position, Quat rotation, double scale, List<PrefabStampTool.PlacedPart> parts)` | – | `prefab`<br>`position`<br>`rotation`<br>`scale`<br>`parts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 toWorld(Vec3 local)` | Weltposition eines Punktes im lokalen Prefab-Raum. | `local`: Punkt relativ zum Prefab-Ursprung (ungeskaliert) | Weltpunkt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String prefab()` | – | – | – | – |
| `Vec3 position()` | – | – | – | – |
| `Quat rotation()` | – | – | – | – |
| `double scale()` | – | – | – | – |
| `List<PrefabStampTool.PlacedPart> parts()` | – | – | – | – |

## `PrefabStampTool.Prefab`

```text
static final record PrefabStampTool.Prefab
```

Prefab: Entity-Baum mit Wurzelring.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Prefab-Name |
| `rootRadius` | `double` | Radius des Wurzelrings (Stammfuß) in Metern; liegt in der lokalen XZ-Ebene |
| `parts` | `List<PrefabStampTool.Part>` | Entities des Prefabs (mindestens eine) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Prefab(String name, double rootRadius, List<PrefabStampTool.Part> parts)` | Prüft Radius und Teileliste. | `name`<br>`rootRadius`<br>`parts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double rootRadius()` | – | – | – | – |
| `List<PrefabStampTool.Part> parts()` | – | – | – | – |

## `PrefabStampTool.Settings`

```text
static final record PrefabStampTool.Settings
```

Stempel-Einstellungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `alignToNormal` | `boolean` | `true` = Hochachse folgt der Oberflächennormale, sonst bleibt das Prefab senkrecht |
| `randomYaw` | `boolean` | `true` = zufällige Drehung um die Hochachse des Prefabs |
| `scaleJitter` | `double` | Streuung des Maßstabs `0..0.9`: Faktor gleichverteilt in `[1−j, 1+j]` |
| `seed` | `long` | Startwert der Zufallsfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(boolean alignToNormal, boolean randomYaw, double scaleJitter, long seed)` | Prüft die Streuung. | `alignToNormal`<br>`randomYaw`<br>`scaleJitter`<br>`seed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean alignToNormal()` | – | – | – | – |
| `boolean randomYaw()` | – | – | – | – |
| `double scaleJitter()` | – | – | – | – |
| `long seed()` | – | – | – | – |

## `PrefabStampTool.Surface`

```text
static interface PrefabStampTool.Surface
```

Oberfläche, auf die gestempelt wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PrefabStampTool.Hit hitDown(double x, double z)` | Oberflächenpunkt senkrecht unter `(x, z)`: die höchste nach oben zeigende Fläche. | `x`: Welt X<br>`z`: Welt Z | Treffer oder `null`, wenn dort keine Oberfläche liegt | – |

## `ProfilerTraceExporter`

```text
final class ProfilerTraceExporter
```

Exportiert Profiler-Spannen (CPU, GPU, Script, Audio) als Chrome-Trace-Event-JSON für `chrome://tracing` oder Perfetto (`#1398`). Jede Span wird als vollständiges Ereignis mit Phase `X` geschrieben; `ts` und `dur` stehen in Mikrosekunden. `Recorder#toJson()` lehnt ungeschlossene Spannen ab. Die Prüfung umfasst die verwendeten Felder und Zeitstempel; sie ist kein Abgleich gegen ein externes JSON-Schema.

## `ProfilerTraceExporter.Category`

```text
static final enum ProfilerTraceExporter.Category
```

Kategorie einer Profiler-Span.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CPU` | Prozessor-Zeit der Simulation und Ausgabe. |
| `GPU` | Grafikkarten-Zeit. |
| `SCRIPT` | Skript-Laufzeit (vJava). |
| `AUDIO` | Audio-Verarbeitung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProfilerTraceExporter.Category[] values()` | – | – | – | – |
| `static ProfilerTraceExporter.Category valueOf(String name)` | – | `name` | – | – |

## `ProfilerTraceExporter.Recorder`

```text
static final class ProfilerTraceExporter.Recorder
```

Sammelt Spannen eines Threads. `begin(String, Category, long)` und `end(long)` bilden die Verschachtelung über einen Stapel: die zuletzt geöffnete Span wird zuerst geschlossen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Recorder()` | Erzeugt einen leeren Recorder ohne offene Spannen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin(String name, ProfilerTraceExporter.Category category, long startNanos)` | Öffnet eine Span. | `name`: Name der Span<br>`category`: Kategorie der Span<br>`startNanos`: Startzeit in Nanosekunden, nicht negativ | – | `IllegalArgumentException`: bei ungültigen Feldern |
| `void end(long endNanos)` | Schließt die zuletzt geöffnete Span. | `endNanos`: Endzeit in Nanosekunden, nicht vor dem Start | – | `IllegalStateException`: wenn keine Span offen ist<br>`IllegalArgumentException`: wenn die Endzeit vor dem Start liegt |
| `List<ProfilerTraceExporter.Span> spans()` | Liefert die abgeschlossenen Spannen in Abschlussreihenfolge. | – | unveränderliche Kopie der Spannen | – |
| `String toJson()` | Exportiert alle abgeschlossenen Spannen als Chrome-Trace-JSON. | – | JSON-Text mit dem Feld `traceEvents` | `IllegalStateException`: wenn noch Spannen offen sind |

## `ProfilerTraceExporter.Span`

```text
static final record ProfilerTraceExporter.Span
```

Abgeschlossene Profiler-Span.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name der Span, nicht leer |
| `category` | `ProfilerTraceExporter.Category` | Kategorie der Span |
| `startNanos` | `long` | Startzeit in Nanosekunden, nicht negativ |
| `durationNanos` | `long` | Dauer in Nanosekunden, nicht negativ |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Span(String name, ProfilerTraceExporter.Category category, long startNanos, long durationNanos)` | Prüft die Felder der Span. | `name`<br>`category`<br>`startNanos`<br>`durationNanos` | `IllegalArgumentException`: bei leerem Namen, fehlender Kategorie oder negativen Zeiten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ProfilerTraceExporter.Category category()` | – | – | – | – |
| `long startNanos()` | – | – | – | – |
| `long durationNanos()` | – | – | – | – |

## `ProjectRefactorService`

```text
final class ProjectRefactorService
```

Project refactoring, scaffolding, backup, version-bumping, external asset import, and batch script formatting service for KAGAYAKI Studio (`#0131`, `#0132`, `#0148`, `#0149`, `#0155`, `#0166`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectRefactorService()` | Creates a new `ProjectRefactorService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ProjectRefactorService.RenameResult renameLabel(Path projectRoot, String oldLabel, String newLabel)` | Renames a script label across `label`, `jump`, `call`, `menu`, `on_collide`, `on_overlap`, `on_interact`, `trigger_zone`, `after`, `spawn_cutscene`, screen actions, and `project.vjava.json` (`#0132`). | `projectRoot`: project root directory<br>`oldLabel`: existing label name<br>`newLabel`: replacement label name | `RenameResult` summary | `IOException`: if reading or writing project files fails |
| `ProjectRefactorService.RenameResult renameAssetTag(Path projectRoot, String oldTag, String newTag)` | Renames an image/sprite tag consistently across `image`, `show`, `hide`, `move`, `rotate`, `scale`, `wasd_init`, and `physics_init` statements (`#0132`). | `projectRoot`: project root directory<br>`oldTag`: existing sprite/image tag<br>`newTag`: replacement sprite/image tag | `RenameResult` summary | `IOException`: if reading or writing project files fails |
| `int duplicateProject(Path sourceDir, Path targetDir)` | Safely duplicates a project directory excluding `build/`, `.git/`, `.gradle/`, `out/`, and `dist/` (`#0131`). | `sourceDir`: existing source project directory<br>`targetDir`: destination backup directory | number of files copied | `IOException`: if copying fails |
| `Path archiveProjectZip(Path sourceDir, Path outputZip)` | Archives a project directory to a ZIP backup excluding `build/`, `.git/`, `.gradle/`, `out/`, and `dist/` (`#0131`). | `sourceDir`: existing source project directory<br>`outputZip`: destination ZIP archive path | normalized path to written ZIP archive | `IOException`: if archiving fails |
| `Path createNewScript(Path projectRoot, String relativeScriptPath, String initialLabel)` | Creates a new `.vjava` script file inside `projectRoot` with an initial starter label and return stub so `ProjectScanner#scan(Path)` indexes it immediately (`#0155`). | `projectRoot`: project root directory<br>`relativeScriptPath`: relative script path (e.g., `"scenes/chap2.vjava"`)<br>`initialLabel`: initial label identifier | normalized path to the newly created script file | `IOException`: if file already exists or writing fails |
| `String bumpProjectVersion(Path projectRoot, ProjectRefactorService.VersionBump bump)` | Increments the semantic version stored in `project.vjava.json` and saves it (`#0166`). | `projectRoot`: project root directory<br>`bump`: semantic version bump component | updated semantic version string | `IOException`: if loading or saving `project.vjava.json` fails |
| `Path importExternalAsset(Path projectRoot, Path externalFile)` | Imports an external PNG/JPG/WEBP/WAV/OGG file into the project's organized `assets/` subdirectory (`assets/images/` or `assets/audio/`) (`#0148`). | `projectRoot`: project root directory<br>`externalFile`: source media file | normalized path inside project `assets/` | `IOException`: if copying fails |
| `List<ProjectRefactorService.FormatFileResult> formatAllScripts(Path projectRoot, boolean dryRun)` | Batch-formats all `.vjava` scripts in `projectRoot` using `VJavaScriptFormatter` and verifies structural AST equivalence per file (`#0149`). | `projectRoot`: project root directory<br>`dryRun`: when `true`, returns diffs without overwriting files | immutable list of `FormatFileResult` entries | `IOException`: if reading or writing script files fails |

## `ProjectRefactorService.FormatFileResult`

```text
static final record ProjectRefactorService.FormatFileResult
```

Preview / result of batch formatting a single script file (`#0149`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | normalized script file path |
| `changed` | `boolean` | `true` when formatted text differs from original |
| `astPreserved` | `boolean` | `true` when parsed label/statement counts match pre-format AST |
| `formattedText` | `String` | formatted script content |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormatFileResult(Path file, boolean changed, boolean astPreserved, String formattedText)` | – | `file`<br>`changed`<br>`astPreserved`<br>`formattedText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `boolean changed()` | – | – | – | – |
| `boolean astPreserved()` | – | – | – | – |
| `String formattedText()` | – | – | – | – |

## `ProjectRefactorService.RenameResult`

```text
static final record ProjectRefactorService.RenameResult
```

Summary of a batch rename refactoring across project scripts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `filesModified` | `int` | number of `.vjava` files updated |
| `replacements` | `int` | total token occurrences rewritten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenameResult(int filesModified, int replacements)` | – | `filesModified`<br>`replacements` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int filesModified()` | – | – | – | – |
| `int replacements()` | – | – | – | – |

## `ProjectRefactorService.VersionBump`

```text
static final enum ProjectRefactorService.VersionBump
```

Semantic version bump component (`#0166`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PATCH` | Increments the patch component (`x.y.Z -> x.y.(Z+1)`). |
| `MINOR` | Increments the minor component and resets patch (`x.Y.z -> x.(Y+1).0`). |
| `MAJOR` | Increments the major component and resets minor/patch (`X.y.z -> (X+1).0.0`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectRefactorService.VersionBump[] values()` | – | – | – | – |
| `static ProjectRefactorService.VersionBump valueOf(String name)` | – | `name` | – | – |

## `ProjectSearchService`

```text
final class ProjectSearchService
```

Deterministic full-text and regex search service across KAGAYAKI project files. Skips build, VCS, and runtime directories (`.git`, `build`, `.gradle`, `saves`, `out`, `dist`) as well as binary files, returning results sorted deterministically by project-relative path, 1-based line number, and 1-based column.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SKIPPED_DIRECTORIES` | `Set<String>` | – | Directory names excluded from recursive project searches. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectSearchService()` | Creates a new `ProjectSearchService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ProjectSearchService.SearchMatch> searchPlainText(Path projectRoot, String query, boolean caseSensitive)` | Searches all text files under `projectRoot` for plain-text occurrences of `query`. | `projectRoot`: root directory of the project (must not be `null`)<br>`query`: non-empty literal search string (must not be `null`)<br>`caseSensitive`: `true` for case-sensitive matching, `false` for case-insensitive matching | unmodifiable list of `SearchMatch` sorted by file, line number, and column | `IllegalArgumentException`: if `query` is empty or `projectRoot` is not a directory<br>`UncheckedIOException`: if filesystem traversal fails |
| `List<ProjectSearchService.SearchMatch> searchRegex(Path projectRoot, Pattern pattern)` | Searches all text files under `projectRoot` using the compiled regex `pattern`. | `projectRoot`: root directory of the project (must not be `null`)<br>`pattern`: compiled regular expression pattern (must not be `null` or empty) | unmodifiable list of `SearchMatch` sorted by file, line number, and column | `IllegalArgumentException`: if `pattern` has an empty expression or `projectRoot` is invalid<br>`UncheckedIOException`: if filesystem traversal fails |
| `ProjectSearchService.ReplaceResult replacePlainText(Path projectRoot, String query, String replacement, boolean caseSensitive, boolean dryRun)` | Replaces all plain-text occurrences of `query` with `replacement` across text files under `projectRoot` (`dryRun=true` returns previews without writing files). | `projectRoot`: project root directory<br>`query`: non-empty literal search string<br>`replacement`: replacement string<br>`caseSensitive`: whether matching is case-sensitive<br>`dryRun`: when `true`, leaves disk untouched | `ReplaceResult` detailing counts and per-file previews | – |
| `ProjectSearchService.ReplaceResult replaceRegex(Path projectRoot, Pattern pattern, String replacement, boolean dryRun)` | Replaces all regex matches of `pattern` with `replacement` across text files under `projectRoot`. | `projectRoot`: project root directory<br>`pattern`: compiled regex pattern<br>`replacement`: regex replacement string<br>`dryRun`: when `true`, leaves disk untouched | `ReplaceResult` detailing counts and per-file previews | – |

## `ProjectSearchService.FileReplacePreview`

```text
static final record ProjectSearchService.FileReplacePreview
```

Preview of replacements applied to a single file.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | normalized file path |
| `replacements` | `int` | number of matches replaced inside this file |
| `updatedPreview` | `String` | resulting file content preview |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FileReplacePreview(Path file, int replacements, String updatedPreview)` | – | `file`<br>`replacements`<br>`updatedPreview` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int replacements()` | – | – | – | – |
| `String updatedPreview()` | – | – | – | – |

## `ProjectSearchService.ReplaceResult`

```text
static final record ProjectSearchService.ReplaceResult
```

Summary result of a project-wide search-and-replace or dry-run preview operation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalReplacements` | `int` | total occurrences replaced across all matched files |
| `modifiedFiles` | `int` | number of files modified |
| `previews` | `List<ProjectSearchService.FileReplacePreview>` | immutable per-file replacement previews |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplaceResult(int totalReplacements, int modifiedFiles, List<ProjectSearchService.FileReplacePreview> previews)` | Normalizes preview list. | `totalReplacements`<br>`modifiedFiles`<br>`previews` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int totalReplacements()` | – | – | – | – |
| `int modifiedFiles()` | – | – | – | – |
| `List<ProjectSearchService.FileReplacePreview> previews()` | – | – | – | – |

## `ProjectSearchService.SearchMatch`

```text
static final record ProjectSearchService.SearchMatch
```

Single text search match within a project file.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | normalized absolute path to the matched file |
| `lineNumber` | `int` | 1-based line number within `file` |
| `column` | `int` | 1-based column offset where the match begins |
| `lineText` | `String` | full line content without line terminators |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SearchMatch(Path file, int lineNumber, int column, String lineText)` | Validates match coordinates and normalizes `lineText`. | `file`<br>`lineNumber`<br>`column`<br>`lineText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `String lineText()` | – | – | – | – |

## `ProjectTemplateGenerator`

```text
final class ProjectTemplateGenerator
```

Generates complete, lint-clean KAGAYAKI starter projects with `project.vjava.json`, `.vjava` scripts (including embedded Java classes, `layeredimage` with lip-sync mouth groups, branching choices, UI screen, and English translation), plus procedural PNG and WAV assets generated without `java.awt.*` or `javax.imageio.*`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path generate(Path targetDir)` | Generates a starter KAGAYAKI project in `targetDir` using a default title, `"2D"` render mode, and `TemplateType#STARTER`. | `targetDir`: destination project root directory | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String renderMode)` | Generates a starter KAGAYAKI project in `targetDir` with the specified title and render mode, defaulting to `TemplateType#STARTER`. | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String renderMode, ProjectTemplateGenerator.TemplateType templateType)` | Generates a KAGAYAKI project in `targetDir` using the requested `TemplateType`. | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`)<br>`templateType`: scaffolding preset (`TemplateType#FULL_DEMO`, `TemplateType#STARTER`, or `TemplateType#MINIMAL`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String author, String renderMode, ProjectTemplateGenerator.TemplateType templateType)` | Generates a KAGAYAKI project in `targetDir` with custom author metadata using the requested `TemplateType`. | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`author`: project author metadata (falls back to Studio default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`)<br>`templateType`: scaffolding preset (`TemplateType#FULL_DEMO`, `TemplateType#STARTER`, or `TemplateType#MINIMAL`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String author, String renderMode, ProjectTemplateGenerator.TemplateType templateType, String starterLanguage)` | Generates a KAGAYAKI project in `targetDir` with custom author and starter language (`"deutsch"` or `"english"`) (`#0909`). | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`author`: project author metadata (falls back to Studio default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`)<br>`templateType`: scaffolding preset<br>`starterLanguage`: base script language (`"deutsch"` or `"english"`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |

## `ProjectTemplateGenerator.TemplateType`

```text
static final enum ProjectTemplateGenerator.TemplateType
```

Available project scaffolding templates offered in Studio and CLI generators.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FULL_DEMO` | Full playable demo template with Main Menu, Save/Load screens, branching story, and WASD arena. |
| `STARTER` | Classic compact visual-novel starter template (3 labels, layeredimage, HUD, EN translation). |
| `MINIMAL` | Lightweight minimal project skeleton with entry label and HUD badge. |
| `ACTION_ADVENTURE_2D` | Walkable 2D action-adventure template with platforms, NPCs, dialog zones, and key puzzle. |
| `HYBRID_3D_EXPLORATION` | Hybrid 3D exploration template with 3D hall/pillar meshes, WASD3D camera, fog, and 2D backdrop fallback. |
| `HYBRID_3D_MYSTERY` | Hybrid 3D mystery interrogation template combining 3D scene clues with ADV questioning (#0867). |
| `NVL_LITERARY` | Literary NVL narrative preset with full-screen prose, epigraphs, and glossary cards (#0868). |
| `TUTORIAL_5_MIN` | Five-minute interactive walkthrough covering say, menu, show, move, WASD, collide &amp; Java (#0869). |
| `SANDBOX_2D_LAB` | Open 2D WASD + physics playground laboratory for rapid DSL prototyping (#0900). |
| `TOP_DOWN_RPG` | Walkable top-down RPG: layered tilemap, village NPCs, quest log, inventory, dungeon portal (#3028). |
| `TURN_TACTICS` | Turn-based 12x12 tactics battle with 3 hero classes, terrain heights, AP, and enemy AI (#3030). |
| `DETECTIVE_BOARD` | Detective mystery with crime-scene hotspots, 10 clues, interrogations, and pinboard (#3032). |
| `ACTION_PLATFORMER_2D` | Side-scrolling 2D platformer with 3 enemy types, checkpoints, moving platforms, and boss (#3034). |
| `COOP_LOCAL_ONLINE` | Two-player co-op switch puzzle playable in local splitscreen or loopback online session (#3036). |
| `CARD_DECKBUILDER` | Card deckbuilder with 18 starter cards, 3 encounters, path map, card shop, and boss (#3038). |
| `FARMING_LIFE_SIM` | Farming life sim with 24 plots, 3 seed types, watering can, shipping box, and 2 NPC schedules (#3040). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectTemplateGenerator.TemplateType[] values()` | – | – | – | – |
| `static ProjectTemplateGenerator.TemplateType valueOf(String name)` | – | `name` | – | – |

## `ProjectTemplateWizard`

```text
final class ProjectTemplateWizard
```

Neues-Projekt-Assistent mit Vorlagen für Kinetic-Novel und Hybrid-Spiel (`#5379`). Der Assistent erzeugt die Projekte über `OfficialTemplateCatalog`; der Editor-Dialog in IntelliJ und VSCode fehlt noch. Dating-Sim hat im `ProjectTemplateGenerator` keine Vorlage und steht deshalb in `UNAVAILABLE`. Kinetic-Novel wird auf die Starter-Visual-Novel abgebildet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PRESETS` | `List<ProjectTemplateWizard.Preset>` | – | Vorlagen, die der Assistent anbietet. |
| `UNAVAILABLE` | `List<String>` | – | Vorlagen aus der Vorgabe ohne Generator-Unterstützung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path create(ProjectTemplateWizard.Preset preset, Path targetDir)` | Legt ein Projekt aus einer Vorlage an. | `preset`: gewählte Vorlage<br>`targetDir`: Zielverzeichnis | Projekt-Wurzel | `IOException`: wenn Dateien nicht geschrieben werden können |

## `ProjectTemplateWizard.Preset`

```text
static final record ProjectTemplateWizard.Preset
```

Auswählbare Vorlage im Assistenten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Anzeigename |
| `template` | `ProjectTemplateGenerator.TemplateType` | Generator-Vorlage |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Preset(String label, ProjectTemplateGenerator.TemplateType template)` | Prüft, dass Anzeigename und Vorlage gesetzt sind. | `label`: Anzeigename<br>`template`: Vorlage | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `ProjectTemplateGenerator.TemplateType template()` | – | – | – | – |

## `PseudoLocEngine`

```text
final class PseudoLocEngine
```

Multi-Profil-Pseudolokalisierung (`#2643`). Erzeugt aus einem Quelltext vier gezielte Test-Locales: • `de-PSEUDO`: reine ASCII-Buchstaben, Länge +35 % (Expansions-Simulation), • `acc-PSEUDO`: Diakritika auf jedem Buchstaben, Länge +20 % (Diakritika-Stress), • `ja-PSEUDO`: ASCII-Zeichen als CJK-Vollbreite (U+FF01–U+FF5E), Länge +30 %, • `ar-PSEUDO`: RTL-Simulation mit Bidi-Umschluss (RLE/PDF) und isoliertem Platzhalter (`LRI/PDI`), Länge +30 %. Platzhalter `{tags}` und `[vars]` bleiben zeichengenau und in unveränderter Reihenfolge erhalten. Die Längenerhöhung ist deterministisch: Für `v` sichtbare Codepunkte (ohne Platzhalter und Präfix) werden `ceil(v * (Prozent - 100) / 100)` Füllzeichen angehängt. Jeder Ausgabe ist ein eindeutiger Segment-Präfix `<Kürzel>:<Segment-ID>` vorangestellt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PseudoLocEngine()` | Erstellt eine `PseudoLocEngine`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String transform(String sourceText, PseudoLocEngine.Profile profile, String segmentId)` | Erzeugt die pseudolokalisierte Fassung eines Quelltexts für ein Profil. | `sourceText`: Quelltext mit optionalen `{tags}` und `[vars]`<br>`profile`: Ziel-Profil<br>`segmentId`: eindeutige Segment-ID (nur `A-Z a-z 0-9 _ . -`, max. 64 Zeichen) | pseudolokalisierter Text mit Segment-Präfix | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn die Segment-ID ungültig ist |
| `static int visibleCodePointCount(String sourceText)` | Zählt die sichtbaren Codepunkte eines Quelltexts ohne `{tags}` und `[vars]`. | `sourceText`: Quelltext | Anzahl sichtbarer Codepunkte | `NullPointerException`: wenn `sourceText` `null` ist |
| `static int expectedPadCodePoints(int visibleCodePoints, PseudoLocEngine.Profile profile)` | Berechnet die Anzahl der Füllzeichen für eine Quelllänge und ein Profil (aufgerundet, ganzzahlig). | `visibleCodePoints`: sichtbare Codepunkte des Quelltexts<br>`profile`: Ziel-Profil | Anzahl anzuhängender Füllzeichen | `NullPointerException`: wenn `profile` `null` ist |

## `PseudoLocEngine.Profile`

```text
static final enum PseudoLocEngine.Profile
```

Pseudolokalisierungs-Profil mit Locale-Kennung, Präfix-Kürzel, Längenfaktor in Prozent und Füllzeichen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DE_EXPANSION` | Expansions-Simulation: `de-PSEUDO`, +35 %. |
| `ACCENTED` | Diakritika-Stress: `acc-PSEUDO`, +20 %. |
| `CJK_FULLWIDTH` | CJK-Vollbreite: `ja-PSEUDO`, +30 %. |
| `RTL_MIRROR` | RTL-Simulation: `ar-PSEUDO`, +30 %. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PseudoLocEngine.Profile[] values()` | – | – | – | – |
| `static PseudoLocEngine.Profile valueOf(String name)` | – | `name` | – | – |
| `String localeTag()` | Liefert die Locale-Kennung des Profils. | – | z. B. `de-PSEUDO` | – |
| `String prefixCode()` | Liefert das kurze Präfix-Kürzel des Profils. | – | z. B. `DE` | – |
| `int expansionPercent()` | Liefert den Längenfaktor in Prozent (135 entspricht +35 %). | – | Längenfaktor in Prozent | – |
| `char padChar()` | Liefert das Füllzeichen, mit dem die Längenerhöhung aufgefüllt wird. | – | Füllzeichen | – |

## `PseudoLocLayoutAuditor`

```text
final class PseudoLocLayoutAuditor
```

Headless-Clipping- und Overlap-Detektor für Pseudolokalisierung (`#2644`). Prüft einen bereits gelayouteten `UiNode`-Baum auf Text, der seinen Container überläuft (`CODE_TEXT_OVERFLOW`), und auf Geschwister-Textfelder, deren Begrenzungsrechtecke sich überlappen (`CODE_TEXT_OVERLAP`). Die Textmaße berechnet `StyledTextLayout` mit einem `FontManager`, also ohne GL-Kontext. Der Aufrufer legt die Texte in der Pseudo-Locale an (z. B. über `PseudoLocEngine`) und ruft vorher `root.layout(...)` auf. Ein Befund trägt den exakten Widget-Pfad: Segmente aus der `id` des Knotens, sonst aus Klassenname und Index unter dem Elternteil, getrennt durch `/`. `run(UiNode, PrintStream)` gibt den Bericht aus und liefert den CI-Exit-Code `1` bei mindestens einem Befund, sonst `0`. Nicht abgedeckt: das automatische Rendern aller registrierten Screens (braucht den GL-Kontext des Studios). Geprüft werden die Layout-Bounds eines übergebenen Baums.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_TEXT_OVERFLOW` | `String` | `"TEXT_OVERFLOW"` | Diagnosecode: Text läuft über die Innenfläche seines Knotens hinaus. |
| `CODE_TEXT_OVERLAP` | `String` | `"TEXT_OVERLAP"` | Diagnosecode: zwei Textknoten derselben Eltern überlappen sich. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PseudoLocLayoutAuditor()` | Erstellt einen `PseudoLocLayoutAuditor`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PseudoLocLayoutAuditor.Finding> audit(UiNode root)` | Prüft den Baum und liefert alle Befunde in Traversierungsreihenfolge. | `root`: Wurzelknoten, dessen Layout bereits berechnet ist | Befunde; leer, wenn kein Text überläuft oder überlappt | `NullPointerException`: wenn `root` `null` ist |
| `static int run(UiNode root, PrintStream out)` | Gibt den Bericht aus und liefert den CI-Exit-Code. | `root`: Wurzelknoten mit berechnetem Layout<br>`out`: Ausgabe für den Bericht | `1` bei mindestens einem Befund, sonst `0` | `NullPointerException`: wenn ein Argument `null` ist |

## `PseudoLocLayoutAuditor.Finding`

```text
static final record PseudoLocLayoutAuditor.Finding
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | exakter Widget-Pfad des betroffenen Knotens |
| `code` | `String` | Diagnosecode |
| `message` | `String` | Beschreibung mit Maßen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String path, String code, String message)` | Prüft die Felder. | `path`: Widget-Pfad<br>`code`: Diagnosecode<br>`message`: Beschreibung | `NullPointerException`: wenn ein Feld `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `PseudoLocScreenCheck`

```text
final class PseudoLocScreenCheck
```

CI-Prüfung `#2644`: baut alle eingebauten Screens eines Projekts ohne Fenster auf, ersetzt ihre Texte durch Pseudotext und meldet Überläufe und Überlappungen mit Widget-Pfad. Bekannte Befunde stehen in einer Basisliste (eine Zeile `CODE<TAB>Pfad`); Exit-Code 1 nur bei neuen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Kommandozeile. | `args`: Projektverzeichnis, optional Basisliste | – | `IOException`: wenn Projekt oder Basisliste nicht lesbar sind |

## `PunctuationQaCheck`

```text
final class PunctuationQaCheck
```

Satzzeichen- und Leerzeichenregeln je Sprache samt Normalisierung (`#2686`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> check(String text, String language)` | Prüft die Zeichensetzung. | `text`: Übersetzung<br>`language`: Sprachkürzel, `fr` und `en` haben eigene Regeln | Warnungen | – |
| `static String normalize(String text, String language)` | Gleicht die Zeichensetzung an. | `text`: Übersetzung<br>`language`: Sprachkürzel | Text, auf den `check` nicht mehr anschlägt | – |

## `QaFinding`

```text
final record QaFinding
```

Befund einer Übersetzungsprüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Diagnosecode |
| `severity` | `VJavaLinter.Severity` | Schwere |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QaFinding(String code, VJavaLinter.Severity severity, String message)` | – | `code`<br>`severity`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `VJavaLinter.Severity severity()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices`

```text
final class QualityAssuranceAndReleaseServices
```

Chapter 12 quality assurance, roadmap statistics, repository link validation, compatibility notice formatting, live sprite inspection, studio collision warper, screenshot export formatters, changelog validation, and consolidated multi-template playtest runner (`#0982`, `#0986`, `#0989`, `#1005`, `#1006`, `#1010`, `#1011`, `#1016`, `#1017`).

## `QualityAssuranceAndReleaseServices.ArenaScenarioCollisionWarper`

```text
static final class QualityAssuranceAndReleaseServices.ArenaScenarioCollisionWarper
```

Studio-only instant scenario warper moving the player sprite directly to a target object to test `on_collide` outcomes rapidly (`#1006`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArenaScenarioCollisionWarper()` | Creates an `ArenaScenarioCollisionWarper`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean warpPlayerToTarget(SceneController controller, String playerTag, String targetTag, boolean studioMode)` | Warps `playerTag` onto `targetTag`'s coordinates when running inside Studio mode (`#1006`). | `controller`: target stage controller<br>`playerTag`: player sprite tag<br>`targetTag`: goal/hazard sprite tag<br>`studioMode`: must be `true`; standalone runtime strictly blocks warping | `true` if both sprites exist in Studio mode and player was warped | – |

## `QualityAssuranceAndReleaseServices.ChangelogReleaseValidator`

```text
static final class QualityAssuranceAndReleaseServices.ChangelogReleaseValidator
```

Validates that `docs/CHANGELOG_DEV.md` contains properly formatted versioned entries before cutting releases (`#1016`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChangelogReleaseValidator()` | Creates a `ChangelogReleaseValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean validate(Path changelogPath)` | Checks that `changelogPath` exists and defines at least one structured version heading (`#1016`). | `changelogPath`: path to `docs/CHANGELOG_DEV.md` | `true` if valid structured changelog entries are present | `IOException`: if file reading fails |

## `QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel`

```text
static final class QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel
```

Real-time Studio sprite inspector snapshot table capturing every stage sprite's live position, resolved hitbox, and active WASD control status (`#1005`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiveSpriteInspectorModel()` | Creates a `LiveSpriteInspectorModel`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel.SpriteRow> captureRows(SceneController controller)` | Captures immutable live sprite rows from `controller` (`#1005`). | `controller`: stage controller from Window B (must not be `null`) | immutable list of `SpriteRow` | – |

## `QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel.SpriteRow`

```text
static final record QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel.SpriteRow
```

Immutable row describing one active stage sprite (`#1005`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite semantic tag |
| `x` | `float` | logical X position |
| `y` | `float` | logical Y position |
| `hitbox` | `Rect2f` | resolved stage hitbox rectangle |
| `wasdActive` | `boolean` | `true` if WASD movement is currently attached |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpriteRow(String tag, float x, float y, Rect2f hitbox, boolean wasdActive)` | – | `tag`<br>`x`<br>`y`<br>`hitbox`<br>`wasdActive` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `Rect2f hitbox()` | – | – | – | – |
| `boolean wasdActive()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator`

```text
static final class QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator
```

Runs unified automated verification across `FULL_DEMO`, `MINIMAL`, and the Snow White demo directory, summarizing results cleanly (`#1017`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlaytestSuiteAggregator()` | Creates a `PlaytestSuiteAggregator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator.ProjectPlaytestResult> runReferencePlaytests(Path tempDir, Path demoProjectDir)` | Verifies `FULL_DEMO`, `MINIMAL`, and optionally `demoProjectDir` in one consolidated playtest suite (`#1017`). | `tempDir`: temporary workspace root for generated templates<br>`demoProjectDir`: optional Snow White demo directory (nullable) | immutable list of `ProjectPlaytestResult` | `IOException`: if template generation fails |

## `QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator.ProjectPlaytestResult`

```text
static final record QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator.ProjectPlaytestResult
```

Aggregated single-template playtest verification record (`#1017`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | project/template label |
| `lintErrors` | `int` | fatal lint error count |
| `lintWarns` | `int` | lint warning count |
| `endedClean` | `boolean` | `true` when automated playthrough completed cleanly |
| `steps` | `int` | executed steps count |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectPlaytestResult(String name, int lintErrors, int lintWarns, boolean endedClean, int steps)` | – | `name`<br>`lintErrors`<br>`lintWarns`<br>`endedClean`<br>`steps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Returns whether the reference project passed lint cleanly and ended cleanly. | – | `true` when 0 errors and clean completion | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int lintErrors()` | – | – | – | – |
| `int lintWarns()` | – | – | – | – |
| `boolean endedClean()` | – | – | – | – |
| `int steps()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.ProjectVersionCompatibilityBadge`

```text
static final class QualityAssuranceAndReleaseServices.ProjectVersionCompatibilityBadge
```

Formats non-intrusive Studio Hub compatibility notices comparing a project's authored engine version with the running Studio version (`#0989`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectVersionCompatibilityBadge()` | Creates a `ProjectVersionCompatibilityBadge`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String formatNotice(String projectVersion, String studioVersion)` | Formats compatibility comparison status label (`#0989`). | `projectVersion`: project authored engine version (nullable)<br>`studioVersion`: running Studio version (defaults to `EngineVersion#VERSION` if null) | readable compatibility string | – |

## `QualityAssuranceAndReleaseServices.RepositoryLinkChecker`

```text
static final class QualityAssuranceAndReleaseServices.RepositoryLinkChecker
```

Validates local relative hyperlinks inside Markdown and HTML documentation files (`#0986`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RepositoryLinkChecker()` | Creates a `RepositoryLinkChecker`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QualityAssuranceAndReleaseServices.RepositoryLinkChecker.BrokenLink> checkRelativeLinks(Path repoRoot, List<Path> docFiles)` | Verifies all local relative links across `docFiles` exist on disk (`#0986`). | `repoRoot`: repository root path (must not be `null`)<br>`docFiles`: list of Markdown/HTML files to audit | immutable list of unresolved local relative links (empty when healthy) | `IOException`: if reading a doc file fails |

## `QualityAssuranceAndReleaseServices.RepositoryLinkChecker.BrokenLink`

```text
static final record QualityAssuranceAndReleaseServices.RepositoryLinkChecker.BrokenLink
```

Broken link entry reported by `RepositoryLinkChecker` (`#0986`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | document containing the link |
| `target` | `String` | unresolved relative link target |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BrokenLink(String sourceFile, String target)` | – | `sourceFile`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `String target()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.RoadmapProgressReporter`

```text
static final class QualityAssuranceAndReleaseServices.RoadmapProgressReporter
```

Parses `ZIELE.md` checklist counts by priority and formats Markdown progress tables for `CHANGELOG_DEV.md` (`#0982`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoadmapProgressReporter()` | Creates a `RoadmapProgressReporter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QualityAssuranceAndReleaseServices.RoadmapProgressReporter.RoadmapSummary summarizeZieleMarkdown(Path zielePath)` | Summarizes completed vs. open checklist goals in `zielePath` (`#0982`). | `zielePath`: path to `ZIELE.md` | immutable `RoadmapSummary` | `IOException`: if file reading fails |

## `QualityAssuranceAndReleaseServices.RoadmapProgressReporter.RoadmapSummary`

```text
static final record QualityAssuranceAndReleaseServices.RoadmapProgressReporter.RoadmapSummary
```

Aggregated priority progress statistics (`#0982`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `completedByPriority` | `Map<String, Integer>` | completed count keyed by priority (`P0..P5`) |
| `openByPriority` | `Map<String, Integer>` | open count keyed by priority (`P0..P5`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoadmapSummary(Map<String, Integer> completedByPriority, Map<String, Integer> openByPriority)` | Defensively copies summary maps into immutable maps. | `completedByPriority`<br>`openByPriority` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formatMarkdownTable()` | Formats summary counts as a Markdown table (`#0982`). | – | Markdown progress table | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Integer> completedByPriority()` | – | – | – | – |
| `Map<String, Integer> openByPriority()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.ScreenshotFormatExporter`

```text
static final class QualityAssuranceAndReleaseServices.ScreenshotFormatExporter
```

Exports Window B framebuffers cleanly as either lossless PNG or compact JPEG web preview without `java.awt` (`#1011`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenshotFormatExporter()` | Creates a `ScreenshotFormatExporter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] exportLosslessPng(int width, int height, byte[] rgba)` | Encodes RGBA8 pixels losslessly as PNG via STB (`#1011`). | `width`: image width (`> 0`)<br>`height`: image height (`> 0`)<br>`rgba`: RGBA8 pixel array | PNG bytes | – |
| `static byte[] exportCompactJpegPreview(int width, int height, byte[] rgba, int quality)` | Encodes RGBA8 pixels compactly as JPEG via LWJGL `STBImageWrite` (`#1011`). | `width`: image width (`> 0`)<br>`height`: image height (`> 0`)<br>`rgba`: RGBA8 pixel array<br>`quality`: JPEG quality in `1..100` | compact JPEG bytes | – |

## `QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState`

```text
static final class QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState
```

Captures ready Studio layout state automatically saved right after creating a new project (`#1010`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioNewProjectAutoLayoutState()` | Creates a `StudioNewProjectAutoLayoutState`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState.ReadyLayout prepareNewProjectLayout(Path projectDir)` | Scans and validates `projectDir` immediately after project creation so Studio stays immediately playable in Window B without manual restart (`#1010`). | `projectDir`: newly generated project root | `ReadyLayout` status | – |

## `QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState.ReadyLayout`

```text
static final record QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState.ReadyLayout
```

Post-creation Studio readiness summary (`#1010`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `projectDir` | `Path` | created project root |
| `lintClean` | `boolean` | `true` when initial scan/lint has 0 errors |
| `explorerExpanded` | `boolean` | whether left explorer panel opened on project files |
| `activeTab` | `String` | selected Studio tab identifier |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReadyLayout(Path projectDir, boolean lintClean, boolean explorerExpanded, String activeTab)` | – | `projectDir`<br>`lintClean`<br>`explorerExpanded`<br>`activeTab` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path projectDir()` | – | – | – | – |
| `boolean lintClean()` | – | – | – | – |
| `boolean explorerExpanded()` | – | – | – | – |
| `String activeTab()` | – | – | – | – |

## `ReachableReleasePacker`

```text
final class ReachableReleasePacker
```

Release-Packer mit erreichbarkeitsbasiertem Asset-Ausschluss (`#5651`). Ermittelt mit `AssetReachability` ausgehend von den Skripten, die das Einstiegslabel des Projekts (`entryLabel` in `project.vjava.json`, Standard `start`) definieren, alle erreichbaren Assets und packt per `VpakArchiver#packExcluding` alle übrigen Assets nicht in das `.vpak`. Der Bericht listet jede ausgeschlossene Datei.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReachableReleasePacker.Result pack(Path projectDir, Path outputVpak, String encryptionKey)` | Packt ein Projekt ohne unreferenzierte Assets; Einstiegsskripte folgen dem Einstiegslabel. | `projectDir`: Projektordner<br>`outputVpak`: Zielarchiv<br>`encryptionKey`: optionale Passphrase (leer/`null` = unverschlüsselt) | Archiveinträge und Bericht | `IOException`: bei Lese-/Schreibfehlern oder wenn kein Skript das Einstiegslabel definiert |
| `static ReachableReleasePacker.Result pack(Path projectDir, Path outputVpak, String encryptionKey, Collection<String> entryScripts)` | Packt ein Projekt ohne unreferenzierte Assets, ausgehend von expliziten Einstiegsskripten. | `projectDir`: Projektordner<br>`outputVpak`: Zielarchiv<br>`encryptionKey`: optionale Passphrase (leer/`null` = unverschlüsselt)<br>`entryScripts`: projektrelative Einstiegsskripte | Archiveinträge und Bericht | `IOException`: bei Lese-/Schreibfehlern |

## `ReachableReleasePacker.Result`

```text
static final record ReachableReleasePacker.Result
```

Ergebnis eines Release-Packlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entries` | `List<VpakArchiver.VpakEntryInfo>` | gepackte Einträge des Archivs |
| `report` | `AssetReachability.Report` | Erreichbarkeitsbericht mit den ausgeschlossenen Assets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<VpakArchiver.VpakEntryInfo> entries, AssetReachability.Report report)` | – | `entries`<br>`report` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VpakArchiver.VpakEntryInfo> entries()` | – | – | – | – |
| `AssetReachability.Report report()` | – | – | – | – |

## `ReadabilityReport`

```text
final class ReadabilityReport
```

Flesch-Index je Kapitel (Label) samt den fünf schwersten Dialogzeilen (`#2792`), deutsch nach Amstad. Aufruf: `ReadabilityReport <projekt> de|en [<translate-sprache>]`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ReadabilityReport.Chapter> analyze(VJavaAst.ProjectAst project, boolean german, String language)` | Bewertet ein Projekt. | `project`: Projekt<br>`german`: deutsche Formel, sonst englische<br>`language`: Name des `translate`-Blocks oder leer für den Quelltext | Kapitel mit Text, in Skriptreihenfolge | – |
| `static void main(String[] args)` | Kommandozeile. | `args`: siehe Klassenbeschreibung | – | `IOException`: wenn das Projekt nicht lesbar ist |

## `ReadabilityReport.Chapter`

```text
static final record ReadabilityReport.Chapter
```

Ergebnis eines Kapitels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Labelname |
| `score` | `double` | Flesch-Index über alle Zeilen |
| `hardest` | `List<ReadabilityReport.Line>` | bis zu fünf Zeilen, die schwerste zuerst |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Chapter(String label, double score, List<ReadabilityReport.Line> hardest)` | – | `label`<br>`score`<br>`hardest` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `double score()` | – | – | – | – |
| `List<ReadabilityReport.Line> hardest()` | – | – | – | – |

## `ReadabilityReport.Line`

```text
static final record ReadabilityReport.Line
```

Eine bewertete Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Dialogtext ohne Tags |
| `score` | `double` | Flesch-Index, höher ist leichter |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Line(String text, double score)` | – | `text`<br>`score` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `double score()` | – | – | – | – |

## `RegisterQaCheck`

```text
final class RegisterQaCheck
```

`#2729`: meldet Anrede, die nicht zur Höflichkeitsstufe des Sprechers passt. Die Stufe steht in der Konfiguration als `register_<sprecher> = "formal"` oder `"informal"`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> check(VJavaAst.ProjectAst project, String language)` | Prüft die deutschen Übersetzungen eines Projekts. | `project`: Projekt<br>`language`: Name des `translate`-Blocks | Befunde `LQA_REGISTER_MISMATCH` | – |

## `RemoteLocSyncCli`

```text
final class RemoteLocSyncCli
```

Gleicht ein Projekt mit einer Weblate-Komponente ab (`#2680`): Quelltexte hochladen, wenn sie sich geändert haben, und nur geprüfte (`approved`) Übersetzungen nach `tl/<lang>/weblate.vjava` holen. Aufruf: `RemoteLocSyncCli push|pull <projekt> <komponenten-url> <sprachkürzel> [<sprache>] [--dry-run]`, die Komponenten-URL in der Form `https://server/api/translations/projekt/komponente`. Das Token steht in der Umgebungsvariable `WEBLATE_TOKEN` und wird nirgends gespeichert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RemoteLocSyncCli(String component, String token)` | Verbindet mit einer Komponente. | `component`: Komponenten-URL<br>`token`: API-Token | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> push(Path project, String sourceCode, boolean dryRun)` | Lädt die Quelltexte hoch, falls sie vom letzten Stand abweichen. | `project`: Projektordner<br>`sourceCode`: Sprachkürzel der Ausgangssprache auf dem Server<br>`dryRun`: nur den Unterschied melden | Unterschied als `+`/`-`-Zeilen, leer wenn nichts zu tun ist | `IOException`: bei Lese-, Netz- oder Serverfehlern<br>`InterruptedException`: bei Abbruch |
| `List<String> pull(Path project, String code, String language, boolean dryRun)` | Holt die geprüften Übersetzungen. | `project`: Projektordner<br>`code`: Sprachkürzel auf dem Server<br>`language`: Sprachordner im Projekt<br>`dryRun`: nur den Unterschied melden | Zeilen der Datei, die neu sind oder wegfallen | `IOException`: bei Lese-, Netz- oder Serverfehlern<br>`InterruptedException`: bei Abbruch |
| `static void main(String[] args)` | Kommandozeile. | `args`: siehe Klassenbeschreibung | – | `IOException`: bei Lese-, Netz- oder Serverfehlern<br>`InterruptedException`: bei Abbruch |

## `RenameLocKey`

```text
final class RenameLocKey
```

Benennt einen UI-String-Schlüssel projektweit um (`#2793`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, Integer> rename(Path project, String oldKey, String newKey)` | Ersetzt den Schlüssel in Skripten, Screens, Java-Tests, `tl/`- und Begleitdateien. Ein Treffer ist nur der ganze Schlüssel, nicht ein Teil von `menu.start_game_hint`. Schlägt ein Schreiben fehl, werden die schon geschriebenen Dateien zurückgesetzt. | `project`: Projektordner<br>`oldKey`: bisheriger Schlüssel<br>`newKey`: neuer Schlüssel, darf noch nicht vorkommen | geänderte Dateien, relativ zum Projekt, mit Zahl der Treffer | `IOException`: bei Lese- oder Schreibfehlern |
| `static void main(String[] args)` | `<projekt> <alt> <neu>`. | `args`: Argumente | – | `IOException`: bei Fehlern |

## `RenderParityReport`

```text
final class RenderParityReport
```

Render-Paritätsbericht (`#5510`): vergleicht Pixelpuffer eines Backends mit einem Referenzbild und erzeugt einen HTML-Bericht, in dem abweichende Backends rot markiert sind. Pixel werden als ARGB-`int`-Arrays verglichen, also ohne `javax.imageio`. Eine Abweichung liegt vor, wenn ein Pixel in einem Kanal um mehr als die Toleranz vom Referenzwert abweicht. Die Klasse liefert nur den Vergleich und den Bericht. Die Screenshots aller Backends in CI und ein echter GLES-Lauf sind hier nicht enthalten; das Akzeptanzkriterium braucht diese Eingaben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderParityReport.Result compare(String backend, int[] reference, int[] actual, int tolerance)` | Vergleicht den Pixelpuffer eines Backends mit der Referenz. | `backend`: Name des Backends<br>`reference`: Referenz-Pixel im ARGB-Format<br>`actual`: Pixel des Backends, gleiche Länge wie die Referenz<br>`tolerance`: größte erlaubte Kanalabweichung je Pixel (0 bis 255) | Vergleichsergebnis | `IllegalArgumentException`: wenn die Längen nicht übereinstimmen oder die Toleranz außerhalb liegt |
| `static String toHtml(List<RenderParityReport.Result> results)` | Erzeugt den HTML-Bericht. | `results`: Vergleichsergebnisse aller Backends | vollständiges HTML-Dokument; abweichende Zeilen tragen die Klasse `fail` (rot) | – |

## `RenderParityReport.Result`

```text
static final record RenderParityReport.Result
```

Vergleichsergebnis eines Backends.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `backend` | `String` | Name des Backends, z. B. `gl33` |
| `differingPixels` | `long` | Anzahl Pixel über der Toleranz |
| `maxChannelDelta` | `int` | größte Kanalabweichung über alle Pixel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String backend, long differingPixels, int maxChannelDelta)` | – | `backend`<br>`differingPixels`<br>`maxChannelDelta` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean deviating()` | Gibt an, ob das Backend vom Referenzbild abweicht. | – | `true`, wenn mindestens ein Pixel über der Toleranz liegt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String backend()` | – | – | – | – |
| `long differingPixels()` | – | – | – | – |
| `int maxChannelDelta()` | – | – | – | – |

## `RenPyImporter`

```text
final class RenPyImporter
```

Ren'Py-Konverter (`#5372`): übersetzt `.rpy`-Skripte in ein vJava-Projekt. Übernommen werden `define`/`Character`, `default`, `image`, Labels (inklusive Durchfallen ins nächste Label), Dialog, Menüs, `jump`/`call`/`return`, Bedingungen, `while`, `scene`/`show`/`hide`/`with`, Audio und einfache `$`-Zuweisungen. Python-Blöcke und nicht einfache Python-Zeilen werden Java-Blöcke, die den Quelltext als Hinweis-Kommentar tragen. Alles Übrige steht als Kommentar im Skript und in den Warnungen. Die GUI-Dateien `gui.rpy`, `screens.rpy`, `options.rpy` und `testcases.rpy` werden nicht konvertiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenPyImporter.Result convertProject(Path gameDir, Path target)` | Konvertiert ein `game`-Verzeichnis und schreibt das Projekt samt Bildern und Audio. | `gameDir`: Ren'Py-`game`-Verzeichnis<br>`target`: neues Projektverzeichnis | Ergebnis | – |

## `RenPyImporter.Result`

```text
static final record RenPyImporter.Result
```

Ergebnis einer Konvertierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | Projekttitel |
| `scripts` | `Map<String, String>` | Dateiname auf vJava-Quelltext |
| `assets` | `Map<String, Path>` | Projektpfad auf Quelldatei |
| `warnings` | `List<String>` | nicht oder nur eingeschränkt übernommene Konstrukte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String title, Map<String, String> scripts, Map<String, Path> assets, List<String> warnings)` | Kopiert die Sammlungen. | `title`<br>`scripts`<br>`assets`<br>`warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `Map<String, String> scripts()` | – | – | – | – |
| `Map<String, Path> assets()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `ReproducibleBuildVerifier`

```text
final class ReproducibleBuildVerifier
```

Reproducible-Build-Prüfung für JAR-Artefakte (`#3224`). Schreibt JARs nach denselben Regeln wie die Gradle-Konfiguration (`preserveFileTimestamps = false`, `reproducibleFileOrder = true`, feste Rechte): Manifest zuerst, danach Einträge lexikographisch sortiert, alle Zeitstempel fest auf `1980-02-01T00:00` (DOS-Zeit, zeitzonenunabhängig), keine Extra-Felder, keine Kommentare, kein Build-Datum im Manifest. Zwei unabhängige Builds lassen sich per SHA-256 vergleichen; weichen sie ab, benennt `compare(Path, Path)` die Ursache (Reihenfolge, Zeitstempel oder Inhalt je Eintrag).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONSTANT_ENTRY_TIME` | `LocalDateTime` | – | Fester Zeitstempel aller Einträge (wie Gradles `CONSTANT_TIME_FOR_ZIP_ENTRIES`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void writeReproducibleJar(Path classesDir, Path jar, String mainClass)` | Packt ein Klassenverzeichnis reproduzierbar in ein JAR. | `classesDir`: Verzeichnis mit Klassen und Ressourcen<br>`jar`: Ziel-JAR<br>`mainClass`: `Main-Class` oder `null` | – | `IOException`: bei Dateifehlern |
| `static ReproducibleBuildVerifier.Report compare(Path a, Path b)` | Vergleicht zwei Archive bitgenau und benennt bei Abweichung die Ursache. | `a`: Archiv A<br>`b`: Archiv B | Vergleichsbericht | `IOException`: bei Lesefehlern |

## `ReproducibleBuildVerifier.Report`

```text
static final record ReproducibleBuildVerifier.Report
```

Vergleichsergebnis zweier Artefakte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sha256A` | `String` | SHA-256 von A |
| `sha256B` | `String` | SHA-256 von B |
| `differences` | `List<String>` | gefundene Unterschiede (leer, wenn bit-identisch) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(String sha256A, String sha256B, List<String> differences)` | Kopiert die Liste. | `sha256A`: Hash A<br>`sha256B`: Hash B<br>`differences`: Unterschiede | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean identical()` | Ob beide Artefakte bit-identisch sind. | – | `true` bei gleichen SHA-256-Hashes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sha256A()` | – | – | – | – |
| `String sha256B()` | – | – | – | – |
| `List<String> differences()` | – | – | – | – |

## `ResourceLeakDetector`

```text
final class ResourceLeakDetector
```

Leak-Detektor für native Ressourcen (`#1338`): Texturen, OpenAL-Buffer und Listener werden beim Anlegen mit Art, Erzeugungs-Label und Szene erfasst und beim Freigeben abgemeldet. Nach einem Szenenwechsel meldet `leaksAfterSceneChange(String)` alle Handles der geschlossenen Szene, die nie freigegeben wurden. Die Erfassung ist ein expliziter Referenzzähler je Handle und kein GC-basiertes Verfahren; deshalb ist die Meldung deterministisch. Der Detektor ist nicht thread-sicher und gehört dem Studio-/Renderthread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResourceLeakDetector()` | Erzeugt einen Detektor ohne offene Handles. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ResourceLeakDetector.Handle acquire(String kind, String label, String scene)` | Legt ein Handle an und merkt sich seine Erzeugung. | `kind`: Art der Ressource<br>`label`: Erzeugungs-Label<br>`scene`: aktuelle Szene | das neue Handle, das beim Freigeben zu übergeben ist | – |
| `void release(ResourceLeakDetector.Handle handle)` | Gibt ein Handle frei. Mehrfaches Freigeben ist ein No-Op. | `handle`: zuvor angelegtes Handle | – | – |
| `int openCount()` | Liefert die Zahl der noch offenen Handles. | – | offene Handles über alle Szenen | – |
| `List<ResourceLeakDetector.Leak> leaksAfterSceneChange(String closedScene)` | Meldet alle offenen Handles der Szene, die gerade verlassen wurde. Die Handles bleiben erfasst, damit ein späterer Bericht sie erneut findet, bis sie freigegeben werden. | `closedScene`: verlassene Szene | Leaks in Anlagereihenfolge, leer wenn alles freigegeben ist | – |

## `ResourceLeakDetector.Handle`

```text
static final record ResourceLeakDetector.Handle
```

Ein offenes Ressourcen-Handle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | fortlaufende Kennung |
| `kind` | `String` | Art der Ressource (z. B. `texture`, `al-buffer`, `listener`) |
| `label` | `String` | Erzeugungs-Label (Ort der Anlage, z. B. `epilog_1`) |
| `scene` | `String` | Szene, in der das Handle angelegt wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Handle(long id, String kind, String label, String scene)` | Prüft die Pflichtfelder. | `id`<br>`kind`<br>`label`<br>`scene` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String scene()` | – | – | – | – |

## `ResourceLeakDetector.Leak`

```text
static final record ResourceLeakDetector.Leak
```

Eine Leak-Meldung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | Art der Ressource |
| `label` | `String` | Erzeugungs-Label |
| `scene` | `String` | Szene, deren Wechsel den Leak sichtbar machte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Leak(String kind, String label, String scene)` | – | `kind`<br>`label`<br>`scene` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String scene()` | – | – | – | – |

## `ReviewTaskIndex`

```text
final class ReviewTaskIndex
```

Inkrementeller Index der Kommentar-Tags `TODO`, `FIXME` und `REVIEW` für das Task-Panel (`#1292`). Format: `# TAG(@name, P1): Text`; Bearbeiter und Priorität sind optional. Ändert sich eine Datei, wird nur diese neu eingelesen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReviewTaskIndex()` | Erzeugt einen leeren Index. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void indexProject(Path root)` | Indiziert alle `.vjava`-Dateien unterhalb von `root` neu. | `root`: Projektwurzel | – | `IOException`: bei Lesefehlern |
| `void refresh(Path file)` | Liest eine geänderte, neue oder gelöschte Datei neu ein. | `file`: Datei | – | `IOException`: bei Lesefehlern |
| `void update(Path file, String content)` | Übernimmt den (ggf. ungespeicherten) Inhalt einer Datei. | `file`: Datei<br>`content`: Quelltext | – | – |
| `int count()` | Anzahl aller Aufgaben. | – | Aufgabenzahl | – |
| `List<ReviewTaskIndex.Task> filter(String assignee, String priority, String file)` | Gefilterte Aufgaben, sortiert nach Priorität, Datei und Zeile. `null` oder `""` filtert nicht. | `assignee`: Bearbeiter<br>`priority`: Priorität<br>`file`: Teil des Dateipfads | Aufgabenliste | – |

## `ReviewTaskIndex.Task`

```text
static final record ReviewTaskIndex.Task
```

Eine offene Aufgabe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Datei |
| `line` | `int` | 1-basierte Zeile |
| `tag` | `String` | `TODO`, `FIXME` oder `REVIEW` |
| `assignee` | `String` | Bearbeiter ohne `@` oder `""` |
| `priority` | `String` | `P0`..`P5` oder `""` |
| `text` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Task(Path file, int line, String tag, String assignee, String priority, String text)` | – | `file`<br>`line`<br>`tag`<br>`assignee`<br>`priority`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String tag()` | – | – | – | – |
| `String assignee()` | – | – | – | – |
| `String priority()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `RoadSplineEditor`

```text
final class RoadSplineEditor
```

Spline-Editor für Straßen und Pfade (`#3847`): Stützpunkte in der XZ-Ebene hinzufügen, einfügen, verschieben und entfernen. Im Catmull-Rom-Modus (zentripetal, `CentripetalSpline2D#catmullRom`) ergeben sich die Tangenten aus den Nachbarpunkten; im Hermite-Modus (`CentripetalSpline2D#hermite`) kann jeder Stützpunkt eine eigene Tangente erhalten, sonst gilt `(P(i+1) − P(i−1)) / 2` (an den Enden die einseitige Differenz). Die Kurve ist in beiden Modi stetig differenzierbar, die Länge kommt aus einer Gauss-Legendre-Bogenlängentabelle. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoadSplineEditor(RoadSplineEditor.Mode mode)` | Erzeugt einen leeren Editor. | `mode`: Interpolationsart | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RoadSplineEditor.Mode mode()` | Interpolationsart. | – | Modus | – |
| `int pointCount()` | Anzahl Stützpunkte. | – | Punktzahl | – |
| `double x(int index)` | X eines Stützpunkts. | `index`: Punktindex | Welt X | – |
| `double z(int index)` | Z eines Stützpunkts. | `index`: Punktindex | Welt Z | – |
| `int addPoint(double x, double z)` | Hängt einen Stützpunkt an. | `x`: Welt X<br>`z`: Welt Z | Index des neuen Punkts | – |
| `void insertPoint(int index, double x, double z)` | Fügt einen Stützpunkt vor `index` ein. | `index`: Position (`0 .. pointCount`)<br>`x`: Welt X<br>`z`: Welt Z | – | – |
| `void movePoint(int index, double x, double z)` | Verschiebt einen Stützpunkt. | `index`: Punktindex<br>`x`: neues Welt X<br>`z`: neues Welt Z | – | – |
| `void removePoint(int index)` | Entfernt einen Stützpunkt samt Tangente. | `index`: Punktindex | – | – |
| `void setTangent(int index, double tx, double tz)` | Setzt die Tangente eines Stützpunkts (nur im Hermite-Modus wirksam; Ableitung nach dem Kurvenparameter, ein Parameterschritt entspricht einem Punktabstand). | `index`: Punktindex<br>`tx`: Tangente X<br>`tz`: Tangente Z | – | `IllegalStateException`: im Catmull-Rom-Modus |
| `CentripetalSpline2D build()` | Baut den Spline. | – | Kurve über alle Stützpunkte | `IllegalArgumentException`: bei weniger als zwei oder zusammenfallenden Punkten |
| `static ArcLengthTable arcLengths(CentripetalSpline2D spline)` | Bogenlängentabelle der aktuellen Kurve. | `spline`: Kurve aus `build()` | Tabelle über alle Spannen | – |
| `double length()` | Länge der Kurve in Metern. | – | Bogenlänge | – |

## `RoadSplineEditor.Mode`

```text
static final enum RoadSplineEditor.Mode
```

Interpolationsart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CATMULL_ROM` | Zentripetaler Catmull-Rom-Spline. |
| `HERMITE` | Kubischer Hermite-Spline mit (optional) eigenen Tangenten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RoadSplineEditor.Mode[] values()` | – | – | – | – |
| `static RoadSplineEditor.Mode valueOf(String name)` | – | `name` | – | – |

## `RoomImpulseResponseDesigner`

```text
final class RoomImpulseResponseDesigner
```

Berechnet aus einem 2D-Raumgrundriss die Nachhallzeit nach Sabine und synthetisiert daraus eine mono Impulsantwort als WAV-Datei (`#1416`). RT60 = 0,161 · V / A mit Raumvolumen V = Grundfläche · Höhe und Absorptionsfläche A = α · (2 · Grundfläche + Umfang · Höhe). Die Impulsantwort ist weißes Rauschen mit exponentieller Abklingkurve (60 dB in RT60 Sekunden) nach einem Direktschallimpuls. Die Ausgabe ist 16-Bit-Mono-PCM mit 48 kHz. Eine interaktive Grundrisseingabe im Studio und die Live-Vorschau über OpenAL gehören nicht zu dieser Klasse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAMPLE_RATE` | `int` | `48000` | Abtastrate der exportierten Impulsantwort in Hertz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static short[] impulseResponse(RoomImpulseResponseDesigner.Room room, long seed)` | Synthetisiert die Impulsantwort des Raums als 16-Bit-Mono-Samples. | `room`: Raumbeschreibung<br>`seed`: Startwert des Rauschgenerators, gleicher Wert liefert identische Samples | Samples der Impulsantwort, Länge entspricht RT60 bei `SAMPLE_RATE` | – |
| `static byte[] toWav(short[] samples)` | Kodiert eine Impulsantwort als RIFF/WAVE-Datei. | `samples`: 16-Bit-Mono-Samples bei `SAMPLE_RATE` | vollständige WAV-Datei | – |

## `RoomImpulseResponseDesigner.Room`

```text
static final record RoomImpulseResponseDesigner.Room
```

Raum mit Grundriss, Deckenhöhe und mittlerem Absorptionsgrad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `floor` | `List<RoomImpulseResponseDesigner.Room.Point>` | Eckpunkte des Grundrisses in Metern, mindestens drei, Reihenfolge entlang des Umrisses |
| `ceilingHeight` | `double` | Deckenhöhe in Metern, größer als 0 |
| `absorption` | `double` | mittlerer Absorptionsgrad der Oberflächen, größer als 0 und höchstens 1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Room(List<RoomImpulseResponseDesigner.Room.Point> floor, double ceilingHeight, double absorption)` | Prüft die Raumdaten. | `floor`<br>`ceilingHeight`<br>`absorption` | `IllegalArgumentException`: bei zu wenigen Punkten, nicht positiver Höhe oder ungültigem Absorptionsgrad |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double floorArea()` | Grundfläche nach der Schuhbandformel. | – | Fläche in Quadratmetern | – |
| `double perimeter()` | Umfang des Grundrisses. | – | Umfang in Metern | – |
| `double sabineRt60()` | Nachhallzeit nach Sabine. | – | RT60 in Sekunden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<RoomImpulseResponseDesigner.Room.Point> floor()` | – | – | – | – |
| `double ceilingHeight()` | – | – | – | – |
| `double absorption()` | – | – | – | – |

## `RoomImpulseResponseDesigner.Room.Point`

```text
static final record RoomImpulseResponseDesigner.Room.Point
```

Eckpunkt des Grundrisses in Metern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | horizontale Koordinate |
| `y` | `double` | vertikale Koordinate des Grundrisses |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Point(double x, double y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `RpgBalancePreview`

```text
final class RpgBalancePreview
```

RPG-Loot-Tabellen- und Gegner-Balancer-Inspector im Studio (`#3054`, `TOP_DOWN_RPG`): berechnet erwarteten Gold-, Item- und XP-Gewinn pro Dungeon-Ebene auf Basis von `LootTable` und Gegnerdaten, prüft HP-/Schadenskurven auf unbesiegbare Begegnungen sowie 0-Schaden-Treffer und markiert unausgewogene Gegner direkt im Studio-Inspector-Panel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RpgBalancePreview()` | Erzeugt ein leeres Studio-Inspector-Panel für den RPG-Balancer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double expectedGold(LootTable lootTable)` | Berechnet den erwarteten Münzgewinn einer einzelnen `LootTable`-Auswertung. | `lootTable`: Loot-Tabelle | erwartetes Gold | – |
| `static Map<String, Double> expectedItemDrops(LootTable lootTable)` | Berechnet die erwartete Anzahl je gedropptem Item aus einer `LootTable`. | `lootTable`: Loot-Tabelle | erwartete Drop-Menge je Item-ID | – |
| `static RpgBalancePreview.BalanceReport analyze(RpgBalancePreview.HeroBaseline hero, List<RpgBalancePreview.DungeonFloorSpec> floors)` | Analysiert alle Dungeon-Ebenen rechnerisch gegen die `hero`-Baseline. | `hero`: Helden-Referenzwerte<br>`floors`: Dungeon-Ebenen (nicht leer) | vollständiger Balance-Bericht | – |
| `RpgBalancePreview.BalanceReport update(RpgBalancePreview.HeroBaseline hero, List<RpgBalancePreview.DungeonFloorSpec> floors)` | Berechnet den Bericht und aktualisiert das Studio-Inspector-Widget samt Markierungen für unausgewogene Gegner. | `hero`: Helden-Referenzwerte<br>`floors`: Dungeon-Ebenen | berechneter Balance-Bericht | – |
| `UiNode node()` | Liefert die Wurzel des Studio-Inspector-Panels. | – | UI-Knoten | – |
| `RpgBalancePreview.BalanceReport lastReport()` | Liefert den zuletzt berechneten Bericht oder `null`. | – | letzter Balance-Bericht | – |
| `Set<String> markedEnemyIds()` | Liefert alle aktuell im Inspector als unausgewogen markierten Gegner-IDs. | – | unveränderliche Menge markierter Gegner-IDs | – |
| `boolean isEnemyMarkedInInspector(String enemyId)` | Prüft, ob ein Gegner aktuell im Inspector markiert ist. | `enemyId`: Gegner-ID | `true`, wenn markiert | – |
| `TextWidget enemyRowWidget(String enemyId)` | Liefert das Inspector-Zeilen-Widget eines Gegners (oder `null`, wenn nicht vorhanden). | `enemyId`: Gegner-ID | Text-Widget der Gegnerzeile | – |
| `String summaryText()` | Liefert den aktuellen Übersichtstext des Inspectors. | – | Übersichtstext | – |

## `RpgBalancePreview.BalanceReport`

```text
static final record RpgBalancePreview.BalanceReport
```

Gesamtergebnis der Balance-Analyse über alle Dungeon-Ebenen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hero` | `RpgBalancePreview.HeroBaseline` | verwendete Helden-Baseline |
| `floors` | `List<RpgBalancePreview.FloorSummary>` | ausgewertete Ebenen |
| `totalExpectedGold` | `double` | erwarteter Gesamt-Goldgewinn über alle Ebenen |
| `totalExpectedXp` | `double` | erwarteter Gesamt-XP-Gewinn über alle Ebenen |
| `markedEnemies` | `List<RpgBalancePreview.EnemyBalanceRow>` | alle im Inspector markierten unausgewogenen Gegner |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BalanceReport(RpgBalancePreview.HeroBaseline hero, List<RpgBalancePreview.FloorSummary> floors, double totalExpectedGold, double totalExpectedXp, List<RpgBalancePreview.EnemyBalanceRow> markedEnemies)` | Kopiert alle Listen unveränderlich. | `hero`<br>`floors`<br>`totalExpectedGold`<br>`totalExpectedXp`<br>`markedEnemies` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasImbalances()` | Gibt an, ob mindestens eine Unwucht erkannt wurde. | – | `true` bei mindestens einem markierten Gegner | – |
| `boolean isEnemyMarked(String enemyId)` | Prüft, ob ein bestimmter Gegner im Bericht als unausgewogen markiert ist. | `enemyId`: Gegner-ID | `true`, wenn markiert | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `RpgBalancePreview.HeroBaseline hero()` | – | – | – | – |
| `List<RpgBalancePreview.FloorSummary> floors()` | – | – | – | – |
| `double totalExpectedGold()` | – | – | – | – |
| `double totalExpectedXp()` | – | – | – | – |
| `List<RpgBalancePreview.EnemyBalanceRow> markedEnemies()` | – | – | – | – |

## `RpgBalancePreview.DungeonFloorSpec`

```text
static final record RpgBalancePreview.DungeonFloorSpec
```

Beschreibung einer Dungeon-Ebene mit erwarteter Begegnungszahl und Gegnerpool.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `floorNumber` | `int` | Ebenennummer (`>= 1`) |
| `name` | `String` | Ebenenname |
| `expectedEncounters` | `int` | erwartete Anzahl Kämpfe pro Durchgang (`>= 1`) |
| `enemies` | `List<RpgBalancePreview.EnemySpec>` | Gegner auf dieser Ebene (nicht leer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DungeonFloorSpec(int floorNumber, String name, int expectedEncounters, List<RpgBalancePreview.EnemySpec> enemies)` | Prüft Pflichtfelder und kopiert die Gegnerliste. | `floorNumber`<br>`name`<br>`expectedEncounters`<br>`enemies` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int floorNumber()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int expectedEncounters()` | – | – | – | – |
| `List<RpgBalancePreview.EnemySpec> enemies()` | – | – | – | – |

## `RpgBalancePreview.EnemyBalanceRow`

```text
static final record RpgBalancePreview.EnemyBalanceRow
```

Auswertung eines einzelnen Gegners inklusive Inspector-Markierungsstatus.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enemyId` | `String` | Gegner-ID |
| `enemyName` | `String` | Anzeigename |
| `floorNumber` | `int` | Dungeon-Ebene |
| `heroDamagePerHit` | `int` | rechnerischer Schaden des Helden je Treffer (`>= 0`) |
| `enemyDamagePerHit` | `int` | rechnerischer Schaden des Gegners je Treffer (`>= 0`) |
| `turnsToKillEnemy` | `int` | benötigte Züge des Helden (`Integer#MAX_VALUE` bei 0 Schaden) |
| `turnsHeroSurvives` | `int` | überlebte Züge des Helden (`Integer#MAX_VALUE` bei 0 Gegnerschaden) |
| `expectedGoldPerKill` | `double` | erwarteter Gold-Gewinn je Sieg |
| `xpReward` | `int` | XP-Gewinn je Sieg |
| `imbalances` | `Set<RpgBalancePreview.ImbalanceKind>` | erkannte Unwuchtarten (leer bei ausgeglichenem Gegner) |
| `markedInInspector` | `boolean` | `true`, wenn der Gegner im Inspector als Unwucht markiert wird |
| `warningMessage` | `String` | Warnhinweis (leer, wenn ausgeglichen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EnemyBalanceRow(String enemyId, String enemyName, int floorNumber, int heroDamagePerHit, int enemyDamagePerHit, int turnsToKillEnemy, int turnsHeroSurvives, double expectedGoldPerKill, int xpReward, Set<RpgBalancePreview.ImbalanceKind> imbalances, boolean markedInInspector, String warningMessage)` | Kopiert die Unwuchtmenge unveränderlich. | `enemyId`<br>`enemyName`<br>`floorNumber`<br>`heroDamagePerHit`<br>`enemyDamagePerHit`<br>`turnsToKillEnemy`<br>`turnsHeroSurvives`<br>`expectedGoldPerKill`<br>`xpReward`<br>`imbalances`<br>`markedInInspector`<br>`warningMessage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasZeroDamageImbalance()` | Gibt an, ob ein 0-Schaden-Treffer (Held oder Gegner) erkannt wurde. | – | `true` bei 0-Schaden-Unwucht | – |
| `boolean isUnwinnable()` | Gibt an, ob der Gegner für die Helden-Baseline unbesiegbar ist. | – | `true` bei unbesiegbarer HP-/Schadenskurve | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String enemyId()` | – | – | – | – |
| `String enemyName()` | – | – | – | – |
| `int floorNumber()` | – | – | – | – |
| `int heroDamagePerHit()` | – | – | – | – |
| `int enemyDamagePerHit()` | – | – | – | – |
| `int turnsToKillEnemy()` | – | – | – | – |
| `int turnsHeroSurvives()` | – | – | – | – |
| `double expectedGoldPerKill()` | – | – | – | – |
| `int xpReward()` | – | – | – | – |
| `Set<RpgBalancePreview.ImbalanceKind> imbalances()` | – | – | – | – |
| `boolean markedInInspector()` | – | – | – | – |
| `String warningMessage()` | – | – | – | – |

## `RpgBalancePreview.EnemySpec`

```text
static final record RpgBalancePreview.EnemySpec
```

Gegner-Spezifikation samt Begegnungsgewicht, XP-Belohnung und `LootTable`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Gegner-ID |
| `name` | `String` | Anzeigename |
| `maxHp` | `int` | maximale Lebenspunkte (`>= 1`) |
| `attack` | `int` | Angriffswert (`>= 0`) |
| `defense` | `int` | Verteidigungswert (`>= 0`) |
| `physicalMultiplier` | `double` | Elementar-/Schadensfaktor gegen Standardangriffe (`>= 0`; `0` = immun) |
| `encounterWeight` | `double` | relatives Begegnungsgewicht auf der Ebene (`> 0`) |
| `xpReward` | `int` | XP-Gewinn pro Sieg (`>= 0`) |
| `lootTable` | `LootTable` | zugeordnete Loot-Tabelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EnemySpec(String id, String name, int maxHp, int attack, int defense, double physicalMultiplier, double encounterWeight, int xpReward, LootTable lootTable)` | Prüft die Gegnerwerte. | `id`<br>`name`<br>`maxHp`<br>`attack`<br>`defense`<br>`physicalMultiplier`<br>`encounterWeight`<br>`xpReward`<br>`lootTable` | – |
| `EnemySpec(String id, String name, int maxHp, int attack, int defense, double encounterWeight, int xpReward, LootTable lootTable)` | Erzeugt eine Gegner-Spezifikation mit neutralem Schadensfaktor `1.0`. | `id`: Gegner-ID<br>`name`: Anzeigename<br>`maxHp`: maximale HP<br>`attack`: Angriff<br>`defense`: Verteidigung<br>`encounterWeight`: Begegnungsgewicht<br>`xpReward`: XP-Gewinn<br>`lootTable`: Loot-Tabelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RpgBalancePreview.EnemySpec fromFighter(RpgTurnBattleSystem.Fighter fighter, DamageTypeMatrix affinities, double encounterWeight, int xpReward, LootTable lootTable)` | Erzeugt eine Gegner-Spezifikation aus einem `RpgTurnBattleSystem.Fighter` samt Affinitätsmatrix. | `fighter`: Gegner-Kämpfer<br>`affinities`: Elementar-Matrix (oder `null` für neutral)<br>`encounterWeight`: Begegnungsgewicht (`> 0`)<br>`xpReward`: XP-Gewinn (`>= 0`)<br>`lootTable`: Loot-Tabelle | Gegner-Spezifikation | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int maxHp()` | – | – | – | – |
| `int attack()` | – | – | – | – |
| `int defense()` | – | – | – | – |
| `double physicalMultiplier()` | – | – | – | – |
| `double encounterWeight()` | – | – | – | – |
| `int xpReward()` | – | – | – | – |
| `LootTable lootTable()` | – | – | – | – |

## `RpgBalancePreview.FloorSummary`

```text
static final record RpgBalancePreview.FloorSummary
```

Aggregierter Balance- und Belohnungsbericht einer Dungeon-Ebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `floorNumber` | `int` | Ebenennummer |
| `floorName` | `String` | Ebenenname |
| `expectedEncounters` | `int` | erwartete Kämpfe pro Durchgang |
| `expectedGold` | `double` | erwarteter Gold-Gewinn auf dieser Ebene |
| `expectedXp` | `double` | erwarteter XP-Gewinn auf dieser Ebene |
| `expectedItemDrops` | `Map<String, Double>` | erwartete Item-Drop-Mengen je Item-ID auf dieser Ebene |
| `enemies` | `List<RpgBalancePreview.EnemyBalanceRow>` | ausgewertete Gegnerzeilen |
| `imbalancedCount` | `int` | Anzahl markierter Gegner auf dieser Ebene |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FloorSummary(int floorNumber, String floorName, int expectedEncounters, double expectedGold, double expectedXp, Map<String, Double> expectedItemDrops, List<RpgBalancePreview.EnemyBalanceRow> enemies, int imbalancedCount)` | Kopiert alle Sammlungen unveränderlich. | `floorNumber`<br>`floorName`<br>`expectedEncounters`<br>`expectedGold`<br>`expectedXp`<br>`expectedItemDrops`<br>`enemies`<br>`imbalancedCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int floorNumber()` | – | – | – | – |
| `String floorName()` | – | – | – | – |
| `int expectedEncounters()` | – | – | – | – |
| `double expectedGold()` | – | – | – | – |
| `double expectedXp()` | – | – | – | – |
| `Map<String, Double> expectedItemDrops()` | – | – | – | – |
| `List<RpgBalancePreview.EnemyBalanceRow> enemies()` | – | – | – | – |
| `int imbalancedCount()` | – | – | – | – |

## `RpgBalancePreview.HeroBaseline`

```text
static final record RpgBalancePreview.HeroBaseline
```

Referenzwerte des Helden für die Balance-Berechnung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Anzeigename |
| `maxHp` | `int` | maximale Lebenspunkte (`>= 1`) |
| `attack` | `int` | Angriffswert (`>= 0`) |
| `defense` | `int` | Verteidigungswert (`>= 0`) |
| `magic` | `int` | Magiewert (`>= 0`) |
| `mp` | `int` | maximale Magiepunkte (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeroBaseline(String name, int maxHp, int attack, int defense, int magic, int mp)` | Prüft die Basiswerte. | `name`<br>`maxHp`<br>`attack`<br>`defense`<br>`magic`<br>`mp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RpgBalancePreview.HeroBaseline fromFighter(RpgTurnBattleSystem.Fighter fighter)` | Erzeugt eine Referenz-Baseline aus einem `RpgTurnBattleSystem.Fighter`. | `fighter`: Helden-Kämpfer | Basiswerte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int maxHp()` | – | – | – | – |
| `int attack()` | – | – | – | – |
| `int defense()` | – | – | – | – |
| `int magic()` | – | – | – | – |
| `int mp()` | – | – | – | – |

## `RpgBalancePreview.ImbalanceKind`

```text
static final enum RpgBalancePreview.ImbalanceKind
```

Art einer rechnerisch erkannten Balance-Unwucht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ZERO_DAMAGE_HERO_HIT` | Held verursacht 0 Schaden pro Treffer — Gegner ist im regulären Kampf unbesiegbar. |
| `UNWINNABLE_DAMAGE_CURVE` | Gegner besiegt den Helden schneller, als der Held den Gegner besiegen kann. |
| `ZERO_DAMAGE_ENEMY_HIT` | Gegner verursacht 0 Schaden pro Treffer — Begegnung stellt keine Bedrohung dar. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RpgBalancePreview.ImbalanceKind[] values()` | – | – | – | – |
| `static RpgBalancePreview.ImbalanceKind valueOf(String name)` | – | `name` | – | – |

## `SarifExporter`

```text
final class SarifExporter
```

Exportiert VJava-Diagnosen als SARIF 2.1.0 (für GitHub Code-Scanning und andere CI-Werkzeuge) oder als einfaches JSON-Array. Jede Diagnose wird zu einem SARIF-`result` mit physischem Ort (projektrelativer URI, 1-basierte Zeile und Spalte). Die Regeldefinitionen stammen aus dem `DiagnosticCatalog`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCHEMA` | `String` | `"https://json.schemastore.org/sarif-2.1.0.json"` | Schema-URI des SARIF-2.1.0-Formats. |
| `VERSION` | `String` | `"2.1.0"` | Versionsnummer des SARIF-Formats. |
| `TOOL_NAME` | `String` | `"vjavalint"` | Name des Werkzeugs im SARIF-Bericht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String toSarif(List<VJavaDiagnostic> diagnostics, String toolVersion)` | Erzeugt einen SARIF-2.1.0-Bericht. | `diagnostics`: Diagnosen in Ausgabereihenfolge<br>`toolVersion`: Version des Werkzeugs für `tool.driver.version` | formatiertes JSON-Dokument | – |
| `static String toJson(List<VJavaDiagnostic> diagnostics)` | Erzeugt ein einfaches JSON-Array der Diagnosen für Skripte und Editoren. | `diagnostics`: Diagnosen in Ausgabereihenfolge | kompaktes JSON-Array | – |

## `SavegameFuzzCorpus`

```text
final class SavegameFuzzCorpus
```

Deterministischer Savegame-Fuzzing-Corpus gegen korrupte Binär- (`KST2`) und GZIP-JSON-Stände (`.ksav`) (`#3263`). Erzeugt Bit-Flips, abgeschnittene Streams, extreme Zahlenwerte, zu tiefe Verschachtelung, defekte GZIP-Header, ungültiges JSON und Zufallsmutationen und verifiziert, dass `SaveLoader` jeden Fall sauber mit `SaveCorruptionException` ablehnt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<SavegameFuzzCorpus.Case> buildCorpus(long seed)` | Baut einen deterministischen Corpus aus korrupten `KST2`- und `.ksav`-Spielständen. | `seed`: Startwert für deterministische Zufallsmutationen | Liste korrupter Testfälle | – |
| `static SavegameFuzzCorpus.Report run(List<SavegameFuzzCorpus.Case> corpus)` | Führt alle Testfälle des Corpus gegen `SaveLoader` aus. | `corpus`: zu prüfende Testfälle | Prüfbericht | – |

## `SavegameFuzzCorpus.Case`

```text
static final record SavegameFuzzCorpus.Case
```

Einzelner Fuzz-Testfall.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutige Fallbeschreibung |
| `format` | `SavegameFuzzCorpus.Format` | Zielformat |
| `payload` | `byte[]` | korrupte Eingabebytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Case(String name, SavegameFuzzCorpus.Format format, byte[] payload)` | Kopiert Nutzlast defensiv. | `name`<br>`format`<br>`payload` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] payload()` | Liefert eine defensive Kopie der Nutzlast. | – | Byte-Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `SavegameFuzzCorpus.Format format()` | – | – | – | – |

## `SavegameFuzzCorpus.Format`

```text
static final enum SavegameFuzzCorpus.Format
```

Format eines Testfalls.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KSAV` | GZIP-komprimiertes JSON (`.ksav`). |
| `KSTATE_V2` | Binäres `KST2`-Containerformat. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SavegameFuzzCorpus.Format[] values()` | – | – | – | – |
| `static SavegameFuzzCorpus.Format valueOf(String name)` | – | `name` | – | – |

## `SavegameFuzzCorpus.Report`

```text
static final record SavegameFuzzCorpus.Report
```

Ergebnis eines Corpus-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalCases` | `int` | Gesamtanzahl geprüfter Fälle |
| `rejectedCleanly` | `int` | sauber mit `SaveCorruptionException` abgelehnt |
| `accepted` | `int` | fälschlich akzeptierte Fälle |
| `failures` | `List<String>` | Fehlerbeschreibungen (falscher Typ oder unerwartete Akzeptanz) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int totalCases, int rejectedCleanly, int accepted, List<String> failures)` | Kopiert Fehlerliste unveränderlich. | `totalCases`<br>`rejectedCleanly`<br>`accepted`<br>`failures` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Liefert `true`, wenn alle korrupten Fälle sauber mit `SaveCorruptionException` abgelehnt wurden. | – | `true` ohne Fehlschläge | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int totalCases()` | – | – | – | – |
| `int rejectedCleanly()` | – | – | – | – |
| `int accepted()` | – | – | – | – |
| `List<String> failures()` | – | – | – | – |

## `SaveLoader`

```text
final class SaveLoader
```

Gehärteter Spielstand-Lader (`#3263`), der korrupte Binär- (`KST2`) und GZIP-JSON-Spielstände (`.ksav`) mit Größen-, Tiefen-, Format- und Zahlenbereichsprüfungen lädt und bei jedem Defekt kontrolliert eine `SaveCorruptionException` wirft.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_RAW_BYTES` | `int` | `16777216` | Maximale Rohgröße eines `.ksav`-Spielstands in Byte. |
| `MAX_DECOMPRESSED_BYTES` | `int` | `33554432` | Maximale entpackte JSON-Größe eines `.ksav`-Spielstands in Byte (Zip-Bomb-Schutz). |
| `MAX_JSON_DEPTH` | `int` | `64` | Maximale Verschachtelungstiefe von JSON-Objekten/-Arrays. |
| `MAX_BINARY_BYTES` | `int` | `33554432` | Maximale Größe eines binären `KST2`-Containers in Byte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SaveSlotData loadKsav(byte[] rawBytes)` | Lädt einen GZIP-JSON-Spielstand (`.ksav`) aus einem Byte-Array. | `rawBytes`: komprimierte Spielstand-Bytes | dekodierter Spielstand | `SaveCorruptionException`: bei leerem, abgeschnittenem, manipuliertem oder ungültigem Spielstand |
| `static SaveSlotData loadKsav(byte[] rawBytes, ClassLoader optionalUserClassLoader)` | Lädt einen GZIP-JSON-Spielstand (`.ksav`) aus einem Byte-Array mit optionalem Benutzer-ClassLoader. | `rawBytes`: komprimierte Spielstand-Bytes<br>`optionalUserClassLoader`: optionaler ClassLoader für benutzerdefinierte Typen (darf `null` sein) | dekodierter Spielstand | `SaveCorruptionException`: bei leerem, abgeschnittenem, manipuliertem oder ungültigem Spielstand |
| `static SaveSlotData loadKsav(Path file)` | Lädt einen GZIP-JSON-Spielstand (`.ksav`) aus einer Datei. | `file`: Pfad zur `.ksav`-Datei | dekodierter Spielstand | `SaveCorruptionException`: bei fehlender, unlesbarer oder korrupter Datei |
| `static SaveSlotData loadKsav(Path file, ClassLoader optionalUserClassLoader)` | Lädt einen GZIP-JSON-Spielstand (`.ksav`) aus einer Datei mit optionalem Benutzer-ClassLoader. | `file`: Pfad zur `.ksav`-Datei<br>`optionalUserClassLoader`: optionaler ClassLoader für benutzerdefinierte Typen (darf `null` sein) | dekodierter Spielstand | `SaveCorruptionException`: bei fehlender, unlesbarer oder korrupter Datei |
| `static SaveSlotData loadSlot(SaveManager manager, String slotId, ClassLoader optionalUserClassLoader)` | Lädt einen Spielstand über `SaveManager` und prüft dabei auch eine vorhandene `.bak`-Sicherung. | `manager`: SaveManager mit Speicherverzeichnis<br>`slotId`: Slot-Kennung<br>`optionalUserClassLoader`: optionaler ClassLoader für benutzerdefinierte Typen (darf `null` sein) | dekodierter Spielstand | `SaveCorruptionException`: wenn Slot-ID ungültig oder Primär- und Sicherungsdatei korrupt sind |
| `static SaveSlotData parseKsavJson(String json, ClassLoader optionalUserClassLoader)` | Parst und validiert ein rohes `.ksav`-JSON-Dokument (z. B. aus Fuzzing-Tests). | `json`: UTF-8-JSON-String<br>`optionalUserClassLoader`: optionaler ClassLoader für benutzerdefinierte Typen (darf `null` sein) | dekodierter Spielstand | `SaveCorruptionException`: bei Syntax-, Tiefen-, Typ- oder Zahlenbereichsfehlern |
| `static KStateV2Codec.Snapshot loadBinaryKStateV2(byte[] rawBytes)` | Dekodiert einen binären `KST2`-Container über `KStateV2Codec` und wandelt jeden Header- oder Payload-Fehler in eine `SaveCorruptionException` um. | `rawBytes`: binärer `KST2`-Container | dekodierter Snapshot | `SaveCorruptionException`: bei leerem, abgeschnittenem, manipuliertem oder zu großem Container |

## `SceneHierarchyInspector`

```text
final class SceneHierarchyInspector extends UiNode
```

Laufzeit-Inspektor des Szenengraphen (`#1334`): Ebenen und Knoten mit Sichtbarkeits-Umschalter. Die Schalter wirken direkt auf den lebenden `SceneGraph`, also ab dem nächsten gerenderten Frame.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneHierarchyInspector(SceneGraph graph)` | Erzeugt den Inspektor. | `graph`: lebender Szenengraph | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> rows()` | Liefert die angezeigten Zeilen. | – | Texte in Zeichenreihenfolge | – |
| `void toggle(int row)` | Schaltet die Sichtbarkeit einer Zeile um (wie ein Klick). | `row`: Zeilenindex | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `ScenePacingDashboard`

```text
final class ScenePacingDashboard
```

Szenen-Pacing- und Wortbudget-Dashboard je `.vjava`-Skript (`#1293`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WORDS_PER_MINUTE` | `int` | `200` | Angenommenes Lesetempo in Wörtern je Minute. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScenePacingDashboard()` | Erzeugt das Dashboard. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ScenePacingDashboard.Row> analyze(Path root)` | Analysiert alle Skripte eines Projekts. | `root`: Projektwurzel | eine Zeile je Skript in Dateinamenreihenfolge | `IOException`: bei Lesefehlern |
| `static List<ScenePacingDashboard.Row> sort(List<ScenePacingDashboard.Row> rows, ScenePacingDashboard.Column column)` | Sortiert die Tabelle so, dass Problemfälle oben stehen. | `rows`: Zeilen<br>`column`: Sortierspalte | sortierte Kopie | – |
| `static String render(List<ScenePacingDashboard.Row> rows)` | Formatiert die Tabelle. | `rows`: Zeilen | Texttabelle | – |

## `ScenePacingDashboard.Column`

```text
static final enum ScenePacingDashboard.Column
```

Sortierspalte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SCRIPT` | Dateiname aufsteigend. |
| `WORDS` | Wortzahl absteigend. |
| `CHOICE_DENSITY` | Choice-Dichte aufsteigend. |
| `MINUTES` | Spieldauer absteigend. |
| `VOICE` | Voice-Abdeckung aufsteigend. |
| `ASSET_BYTES` | Asset-Größe absteigend. |
| `CHOICE_DISTANCE` | Längste Strecke ohne Menü absteigend. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScenePacingDashboard.Column[] values()` | – | – | – | – |
| `static ScenePacingDashboard.Column valueOf(String name)` | – | `name` | – | – |

## `ScenePacingDashboard.Row`

```text
static final record ScenePacingDashboard.Row
```

Kennzahlen eines Skripts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `script` | `String` | Skriptpfad relativ zur Wurzel |
| `words` | `int` | Dialogwörter |
| `choices` | `int` | Anzahl Menüs |
| `choiceDensity` | `double` | Menüs je 1000 Wörter |
| `minutes` | `double` | geschätzte Lesedauer |
| `voiceCoverage` | `double` | Anteil vertonter Dialogzeilen in `[0, 1]` |
| `assetBytes` | `long` | Größe der referenzierten Asset-Dateien |
| `choiceDistance` | `int` | längste Wortstrecke ohne Menü |
| `distanceLine` | `int` | erste Zeile dieser Strecke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(String script, int words, int choices, double choiceDensity, double minutes, double voiceCoverage, long assetBytes, int choiceDistance, int distanceLine)` | – | `script`<br>`words`<br>`choices`<br>`choiceDensity`<br>`minutes`<br>`voiceCoverage`<br>`assetBytes`<br>`choiceDistance`<br>`distanceLine` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String script()` | – | – | – | – |
| `int words()` | – | – | – | – |
| `int choices()` | – | – | – | – |
| `double choiceDensity()` | – | – | – | – |
| `double minutes()` | – | – | – | – |
| `double voiceCoverage()` | – | – | – | – |
| `long assetBytes()` | – | – | – | – |
| `int choiceDistance()` | – | – | – | – |
| `int distanceLine()` | – | – | – | – |

## `ScenePreviewPanel`

```text
final class ScenePreviewPanel
```

Engine-seitiger Teil der Szenen-Vorschau neben dem Skript (`#5293`): ordnet die Cursorzeile einem Label zu und rendert dessen erste Szene als PNG (`TemplateFrameRenderer`: echte Bilder, Pseudo-Glyphen für Text). Die VS-Code-Webview, die dieses PNG anzeigen soll, gibt es noch nicht. Nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScenePreviewPanel(Path projectRoot)` | Erzeugt die Vorschau für ein Projekt. | `projectRoot`: Projektwurzel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<ScenePreviewPanel.Preview> onCursorMoved(Path script, int line)` | Meldet eine Cursorbewegung. Gerendert wird nur, wenn der Cursor in ein anderes Label wechselt. | `script`: Skriptdatei<br>`line`: 1-basierte Cursorzeile | neues Bild oder leer, wenn sich das Label nicht geändert hat oder über der Zeile keines beginnt | `IOException`: bei Lesefehlern |
| `void invalidate()` | Verwirft das gemerkte Label, damit die nächste Cursorbewegung neu rendert (z. B. nach dem Speichern). | – | – | – |

## `ScenePreviewPanel.Preview`

```text
static final record ScenePreviewPanel.Preview
```

Neues Vorschaubild.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Label unter dem Cursor |
| `png` | `byte[]` | gerenderte Szene als PNG |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Preview(String label, byte[] png)` | – | `label`<br>`png` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `byte[] png()` | – | – | – | – |

## `ScopedSearchReplace`

```text
final class ScopedSearchReplace
```

Projektweites Suchen-und-Ersetzen mit AST-Scope-Filter und abwählbarem Vorschau-Baum (`#1307`). Im Modus `Mode#DIALOGUE_ONLY` werden ausschließlich die Texte von Dialogzeilen und Menüoptionen verändert; Interpolationen (`[name]`) und Text-Tags (`{b}`) bleiben unberührt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScopedSearchReplace()` | Erzeugt den Dienst. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ScopedSearchReplace.Preview preview(Path root, String query, String replacement, ScopedSearchReplace.Mode mode, String label)` | Sammelt alle Treffer unterhalb von `root` ohne etwas zu ändern. | `root`: Projektwurzel<br>`query`: nicht leerer Suchtext<br>`replacement`: Ersatztext<br>`mode`: Suchbereich<br>`label`: Labelname, nur für `Mode#LABEL` | Vorschau | `IOException`: bei Lesefehlern |
| `int apply(ScopedSearchReplace.Preview preview)` | Schreibt alle angewählten Treffer. | `preview`: Vorschau aus `preview` | Anzahl der Ersetzungen | `IOException`: bei Lese-/Schreibfehlern oder wenn sich eine Datei seit der Vorschau geändert hat |

## `ScopedSearchReplace.Hit`

```text
static final record ScopedSearchReplace.Hit
```

Ein Treffer im Vorschau-Baum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Skriptdatei |
| `line` | `int` | 1-basierte Zeile |
| `offset` | `int` | Zeichenposition in der Datei |
| `before` | `String` | Zeile vorher |
| `after` | `String` | Zeile nach Ersetzen nur dieses Treffers |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(Path file, int line, int offset, String before, String after)` | – | `file`<br>`line`<br>`offset`<br>`before`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `String before()` | – | – | – | – |
| `String after()` | – | – | – | – |

## `ScopedSearchReplace.Mode`

```text
static final enum ScopedSearchReplace.Mode
```

Suchbereich.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIALOGUE_ONLY` | Nur angezeigter Dialogtext. |
| `CODE_ONLY` | Nur Code außerhalb von Zeichenketten und Kommentaren. |
| `COMMENTS` | Nur Kommentare. |
| `LABEL` | Alles innerhalb eines bestimmten Labels. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScopedSearchReplace.Mode[] values()` | – | – | – | – |
| `static ScopedSearchReplace.Mode valueOf(String name)` | – | `name` | – | – |

## `ScopedSearchReplace.Preview`

```text
static final record ScopedSearchReplace.Preview
```

Vorschau mit abwählbaren Treffern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `query` | `String` | Suchtext |
| `replacement` | `String` | Ersatztext |
| `tree` | `Map<Path, List<ScopedSearchReplace.Hit>>` | Treffer je Datei |
| `excluded` | `Set<ScopedSearchReplace.Hit>` | abgewählte Treffer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Preview(String query, String replacement, Map<Path, List<ScopedSearchReplace.Hit>> tree, Set<ScopedSearchReplace.Hit> excluded)` | – | `query`<br>`replacement`<br>`tree`<br>`excluded` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSelected(ScopedSearchReplace.Hit hit, boolean selected)` | Wählt einen Treffer ab oder wieder an. | `hit`: Treffer<br>`selected`: `true` = ersetzen | – | – |
| `String render()` | Rendert den Baum als Text. | – | Datei-Knoten mit eingerückten Diff-Zeilen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String query()` | – | – | – | – |
| `String replacement()` | – | – | – | – |
| `Map<Path, List<ScopedSearchReplace.Hit>> tree()` | – | – | – | – |
| `Set<ScopedSearchReplace.Hit> excluded()` | – | – | – | – |

## `ScriptFlowGraphExporter`

```text
final class ScriptFlowGraphExporter
```

Builds and exports directed control-flow graphs across labels, conditionals, menus, and UI screen actions in a `VJavaAst.ProjectAst`. Supports reachability analysis from the project's configured entry label (plus `Jump` and `Call` actions declared inside `screen` definitions) and exports graphs in Mermaid (`flowchart TD`) and Graphviz DOT formats.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptFlowGraphExporter()` | Creates a new `ScriptFlowGraphExporter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ScriptFlowGraphExporter.FlowGraph buildGraph(VJavaAst.ProjectAst project)` | Builds a `FlowGraph` from `project` by traversing all label statements (including nested `VJavaAst.IfStatement` and `VJavaAst.MenuStatement` blocks) as well as `Jump`/`Call` actions in `VJavaAst.ScreenDef` widgets. | `project`: unified project AST (must not be `null`) | immutable `FlowGraph` | – |
| `String toMermaid(ScriptFlowGraphExporter.FlowGraph graph)` | Renders `graph` as a Mermaid `flowchart TD` diagram. | `graph`: control-flow graph to render (must not be `null`) | Mermaid flowchart text | – |
| `String toDot(ScriptFlowGraphExporter.FlowGraph graph)` | Renders `graph` as a Graphviz `digraph` document. | `graph`: control-flow graph to render (must not be `null`) | Graphviz DOT text | – |
| `String exportMermaid(VJavaAst.ProjectAst project)` | Convenience method that builds a `FlowGraph` from `project` and exports it as Mermaid text. | `project`: unified project AST (must not be `null`) | Mermaid `flowchart TD` text | – |

## `ScriptFlowGraphExporter.EdgeKind`

```text
static final enum ScriptFlowGraphExporter.EdgeKind
```

Kind of directed control-flow transition in a `FlowGraph`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Direct `jump` statement or screen `Jump(...)` action. |
| `CALL` | Subroutine `call` statement or screen `Call(...)` action. |
| `MENU` | Choice branch inside a `menu` block. |
| `MENU_TIMEOUT` | Automatic timeout branch on a `menu` block. |
| `ENTRY` | Synthetic entry edge targeting the project's entry label. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScriptFlowGraphExporter.EdgeKind[] values()` | – | – | – | – |
| `static ScriptFlowGraphExporter.EdgeKind valueOf(String name)` | – | `name` | – | – |

## `ScriptFlowGraphExporter.FlowEdge`

```text
static final record ScriptFlowGraphExporter.FlowEdge
```

Immutable directed edge in a script control-flow graph.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fromLabel` | `String` | source label or synthetic origin (e.g. `"__entry__"` or `"screen:<name>"`) |
| `toLabel` | `String` | target label name |
| `kind` | `ScriptFlowGraphExporter.EdgeKind` | transition kind |
| `conditionLabel` | `String` | optional branch/choice condition description (never `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FlowEdge(String fromLabel, String toLabel, ScriptFlowGraphExporter.EdgeKind kind, String conditionLabel)` | Validates edge endpoints and normalizes optional condition text. | `fromLabel`<br>`toLabel`<br>`kind`<br>`conditionLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String fromLabel()` | – | – | – | – |
| `String toLabel()` | – | – | – | – |
| `ScriptFlowGraphExporter.EdgeKind kind()` | – | – | – | – |
| `String conditionLabel()` | – | – | – | – |

## `ScriptFlowGraphExporter.FlowGraph`

```text
static final record ScriptFlowGraphExporter.FlowGraph
```

Immutable control-flow graph for a KAGAYAKI project.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryLabel` | `String` | configured project entry label name |
| `labels` | `Set<String>` | unmodifiable set of all defined script labels |
| `edges` | `List<ScriptFlowGraphExporter.FlowEdge>` | unmodifiable list of directed flow edges in discovery order |
| `unreachableLabels` | `Set<String>` | unmodifiable set of defined labels unreachable from `entryLabel` or screens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FlowGraph(String entryLabel, Set<String> labels, List<ScriptFlowGraphExporter.FlowEdge> edges, Set<String> unreachableLabels)` | Enforces non-null fields and defensive unmodifiable collections. | `entryLabel`<br>`labels`<br>`edges`<br>`unreachableLabels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entryLabel()` | – | – | – | – |
| `Set<String> labels()` | – | – | – | – |
| `List<ScriptFlowGraphExporter.FlowEdge> edges()` | – | – | – | – |
| `Set<String> unreachableLabels()` | – | – | – | – |
