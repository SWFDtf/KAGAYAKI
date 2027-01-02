# `de.swfdtf.tools`: CompilerShootout bis EffectAnalyzer.Report

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `CompilerShootout`

```text
final class CompilerShootout
```

Vergleichs-Benchmark für äquivalente Skripte in vJava, Ren'Py und Ink (`#5390`). Erzeugt deterministisch dieselbe Geschichte in allen drei Sprachen, misst für vJava Kompilier- und Laufzeit in-process (best-of-N) und startet Ren'Py (`KAGAYAKI_RENPY`: Pfad zu `renpy.sh`) bzw. inklecate (`KAGAYAKI_INKLECATE`) nur, wenn sie konfiguriert sind; gemessen wird dort die Kompilierzeit des Prozesses inklusive Programmstart. Fehlt ein Werkzeug, steht das so im Bericht. Gradle-Task: `compilerShootout`. Bis auf den Abschnitt `{@value #TIMINGS}` ist der Bericht bei gleichen Eingaben byte-gleich.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TIMINGS` | `String` | `"## Messwerte"` | Überschrift des nicht deterministischen Abschnitts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CompilerShootout.Corpus corpus(int scenes, int lines)` | Erzeugt die äquivalenten Skripte. | `scenes`: Anzahl Szenen<br>`lines`: Dialogzeilen je Szene | Skripte | – |
| `static Path run(Path out, int scenes, int lines, String renpy, String inklecate)` | Führt die Messung aus und schreibt `report.md` nach `out`. | `out`: Ausgabeverzeichnis<br>`scenes`: Anzahl Szenen<br>`lines`: Zeilen je Szene<br>`renpy`: Pfad zu `renpy.sh` oder `null`<br>`inklecate`: Pfad zu inklecate oder `null` | Berichtsdatei | `IOException`: bei Schreibfehlern |
| `static void main(String[] args)` | Einstiegspunkt des Gradle-Tasks. | `args`: Ausgabeverzeichnis | – | `IOException`: bei Schreibfehlern |

## `CompilerShootout.Corpus`

```text
static final record CompilerShootout.Corpus
```

Die erzeugte Geschichte in drei Sprachen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vjava` | `String` | vJava-Quelltext |
| `renpy` | `String` | Ren'Py-Quelltext |
| `ink` | `String` | Ink-Quelltext |
| `dialogues` | `int` | Anzahl Dialogzeilen eines Durchlaufs (immer erste Menüoption) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Corpus(String vjava, String renpy, String ink, int dialogues)` | – | `vjava`<br>`renpy`<br>`ink`<br>`dialogues` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vjava()` | – | – | – | – |
| `String renpy()` | – | – | – | – |
| `String ink()` | – | – | – | – |
| `int dialogues()` | – | – | – | – |

## `ContextualMtPipeline`

```text
final class ContextualMtPipeline
```

Übersetzt alle Dialogzeilen eines Projekts mit Charakterkontext und Glossar über einen KI-Anbieter und markiert unsichere Stellen (`#5413`). Glossarbegriffe (ganze Wörter, ohne Rücksicht auf Groß- und Kleinschreibung, keine Beugungsformen) werden vor dem Modell durch Platzhalter ersetzt und danach durch die Glossar-Übersetzung. Damit ist jede Fundstelle unabhängig vom Modell einheitlich übersetzt: verliert oder verdoppelt das Modell einen Platzhalter, gilt nach zwei Versuchen der Quelltext mit ersetzten Glossarbegriffen als Entwurf und wird markiert. Variablen (`[name]`) und Text-Tags (`{b}`) werden ebenso geschützt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContextualMtPipeline(AiProviderRegistry registry, TranslationGlossary glossary)` | Erzeugt die Pipeline. | `registry`: KI-Anbieter<br>`glossary`: Begriffe und ihre festen Übersetzungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ContextualMtPipeline.Line> translate(VJavaAst.ProjectAst project, String language)` | Übersetzt alle Dialogzeilen. | `project`: geladenes Projekt<br>`language`: Zielsprache | Zeilen in Label-Reihenfolge | `IOException`: wenn kein Anbieter antworten kann |

## `ContextualMtPipeline.Flag`

```text
static final enum ContextualMtPipeline.Flag
```

Grund einer Markierung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLACEHOLDERS_LOST` | Das Modell hat Platzhalter verändert; der Entwurf ist nicht übersetzt. |
| `UNCHANGED` | Die Ausgabe entspricht dem Quelltext. |
| `LENGTH_MISMATCH` | Die Länge weicht um mehr als den Faktor zwei ab. |
| `MODEL_UNSURE` | Das Modell hat die Stelle selbst mit `[?]` als unsicher gekennzeichnet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ContextualMtPipeline.Flag[] values()` | – | – | – | – |
| `static ContextualMtPipeline.Flag valueOf(String name)` | – | `name` | – | – |

## `ContextualMtPipeline.Line`

```text
static final record ContextualMtPipeline.Line
```

Übersetzte Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | Skriptdatei |
| `line` | `int` | Zeile |
| `speaker` | `String` | Anzeigename des Sprechers oder `null` |
| `source` | `String` | Quelltext |
| `target` | `String` | Übersetzung |
| `flags` | `List<ContextualMtPipeline.Flag>` | Markierungen; leer heißt unauffällig |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Line(String sourceFile, int line, String speaker, String source, String target, List<ContextualMtPipeline.Flag> flags)` | – | `sourceFile`<br>`line`<br>`speaker`<br>`source`<br>`target`<br>`flags` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `List<ContextualMtPipeline.Flag> flags()` | – | – | – | – |

## `ContinuityChecker`

```text
final class ContinuityChecker
```

Kontinuitätsprüfer über Label-Kanten (`#1356`): meldet Tageszeit-Brüche, die ohne Übergangsszene direkt über eine Sprungkante erfolgen, sowie Kleidungswechsel ohne Übergang. Tageszeiten bilden einen Kreis, daher ist `NIGHT` direkt zu `DAWN` benachbart.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ContinuityChecker.Violation> check(Map<String, ContinuityChecker.SceneState> scenes, List<ContinuityChecker.Edge> edges)` | Prüft alle Kanten, deren Endpunkte bekannte Szenen sind. | `scenes`: Szenen je Labelname<br>`edges`: Sprungkanten | Verstöße in Kantenreihenfolge | – |

## `ContinuityChecker.Edge`

```text
static final record ContinuityChecker.Edge
```

Gerichtete Sprungkante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Quelllabel |
| `to` | `String` | Ziellabel |
| `transition` | `boolean` | `true`, wenn die Kante eine Übergangsszene (Blende, Zeitraffer) trägt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edge(String from, String to, boolean transition)` | – | `from`<br>`to`<br>`transition` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |
| `boolean transition()` | – | – | – | – |

## `ContinuityChecker.SceneState`

```text
static final record ContinuityChecker.SceneState
```

Zustand einer Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Labelname |
| `time` | `ContinuityChecker.TimeOfDay` | Tageszeit der Szene |
| `outfit` | `String` | Kleidungs-Kennung der Hauptfigur |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneState(String label, ContinuityChecker.TimeOfDay time, String outfit)` | Prüft die Pflichtfelder. | `label`<br>`time`<br>`outfit` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `ContinuityChecker.TimeOfDay time()` | – | – | – | – |
| `String outfit()` | – | – | – | – |

## `ContinuityChecker.TimeOfDay`

```text
static final enum ContinuityChecker.TimeOfDay
```

Tageszeiten in Kreisreihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DAWN` | Morgendämmerung. |
| `MORNING` | Vormittag. |
| `NOON` | Mittag. |
| `AFTERNOON` | Nachmittag. |
| `EVENING` | Abend. |
| `NIGHT` | Nacht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ContinuityChecker.TimeOfDay[] values()` | – | – | – | – |
| `static ContinuityChecker.TimeOfDay valueOf(String name)` | – | `name` | – | – |

## `ContinuityChecker.Violation`

```text
static final record ContinuityChecker.Violation
```

Ein Kontinuitätsfehler.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Quelllabel der betroffenen Kante |
| `to` | `String` | Ziellabel der betroffenen Kante |
| `code` | `String` | Fehlerkennung (`TIME_JUMP` oder `OUTFIT_CHANGE`) |
| `message` | `String` | menschenlesbare Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String from, String to, String code, String message)` | – | `from`<br>`to`<br>`code`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `CoopGateStarter`

```text
final class CoopGateStarter
```

Spielkern und Vorlagen-Generator des Starter-Templates `COOP_LOCAL_ONLINE` (`#3036`): ein Zwei-Spieler-Koop-Level mit einem gemeinsamen Schalter- und Tor-Rätsel, wahlweise im lokalen Splitscreen über `CoopSplitScreenDirector` oder als Loopback-Netzwerk-Session über `CoopLobbySubsystem`. Im Netzwerkmodus läuft die Sitzung als Loopback-Simulation im selben Prozess: ein autoritativer `Server` erhält die Eingaben der beiden `Client`s und sendet jeden Tick einen `Snapshot` an beide zurück. Clients sehen den Zustand nur über diese Snapshots.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ARENA_WIDTH` | `int` | `1000` | Breite der Arena in Pixeln. |
| `PLATE_LEFT` | `int` | `200` | Druckplatte des ersten Spielers. |
| `PLATE_RIGHT` | `int` | `800` | Druckplatte des zweiten Spielers. |
| `STEP` | `int` | `4` | Schritt je Tick in Pixeln. |
| `MAX_TICKS` | `int` | `600` | Obergrenze für Lobby und Rätsel zusammen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoopGateStarter()` | Erzeugt den Spielkern. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CoopGateStarter.Result run()` | Startet eine Lobby mit zwei Spielern, wartet auf den Spielbeginn und löst das Rätsel. | – | Ergebnis des Laufs | – |

## `CoopGateStarter.Mode`

```text
static final enum CoopGateStarter.Mode
```

Spielmodus des Zwei-Spieler-Koop-Levels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCAL_SPLITSCREEN` | Lokaler Splitscreen mit getrennten Kameras und Eingabeprofilen. |
| `LOOPBACK_ONLINE` | Loopback-Netzwerk-Session mit Lobby und zwei virtuellen Clients. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CoopGateStarter.Mode[] values()` | – | – | – | – |
| `static CoopGateStarter.Mode valueOf(String name)` | – | `name` | – | – |

## `CoopGateStarter.Result`

```text
static final record CoopGateStarter.Result
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gateOpenTick` | `int` | Tick, an dem das Tor öffnet (`-1`, falls nie) |
| `lobbyState` | `String` | Zustand der Lobby am Ende des Laufs |
| `clientsAgree` | `boolean` | `true`, wenn beide Clients und der Server denselben letzten Snapshot haben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int gateOpenTick, String lobbyState, boolean clientsAgree)` | – | `gateOpenTick`<br>`lobbyState`<br>`clientsAgree` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int gateOpenTick()` | – | – | – | – |
| `String lobbyState()` | – | – | – | – |
| `boolean clientsAgree()` | – | – | – | – |

## `CoopGateStarter.Session`

```text
static final class CoopGateStarter.Session
```

Schrittweise spielbare Sitzung des Koop-Schalter-Levels für `@->{ ... }<<`-Skriptblöcke und reproduzierbare Save/Load-Zustände (`#3036`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Session(CoopGateStarter.Mode mode)` | Erzeugt eine neue Koop-Sitzung im gewünschten Modus. | `mode`: lokaler Splitscreen oder Loopback-Netzwerk-Session | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CoopGateStarter.Session fromState(StateStore state)` | Stellt eine Sitzung aus dem im `StateStore` gespeicherten Zustand wieder her oder startet eine neue Loopback-Sitzung, falls noch kein Zustand vorliegt. | `state`: Spielzustand | wiederhergestellte oder neue Sitzung | – |
| `CoopGateStarter.Snapshot advanceTicks(int steps)` | Führt bis zu `steps` synchrone Simulationsticks aus (höchstens bis das Tor öffnet oder `MAX_TICKS` erreicht ist). | `steps`: Anzahl Ticks (`>= 0`) | aktueller Snapshot | – |
| `void syncToStage(StateStore state, SceneController scene)` | Überträgt den Sitzungsstand in den `StateStore` und aktualisiert die Bühnen-Sprites. | `state`: Spielzustand<br>`scene`: Bühnencontroller (optional `null`) | – | – |
| `CoopGateStarter.Mode mode()` | Liefert den Spielmodus. | – | Spielmodus | – |
| `int tick()` | Liefert die verstrichenen Simulationsticks. | – | Tickzähler | – |
| `int gateOpenTick()` | Liefert den Tick, an dem das Tor geöffnet wurde, oder `-1`. | – | Öffnungstick oder `-1` | – |
| `String lobbyState()` | Liefert den aktuellen Lobby-Zustand. | – | Zustandsname | – |
| `boolean clientsAgree()` | Gibt an, ob beide Clients denselben Snapshot wie der Server sehen. | – | `true` bei Synchronität | – |
| `boolean viewportsNonOverlapping()` | Gibt an, ob beide Splitscreen-Viewports überlappungsfrei sind. | – | `true` ohne Überlappung | – |
| `CoopSplitScreenDirector splitScreen()` | Liefert den `CoopSplitScreenDirector` der Sitzung. | – | Splitscreen-Director | – |
| `CoopGateStarter.Snapshot snapshot()` | Liefert den letzten Snapshot. | – | letzter Snapshot | – |
| `CoopGateStarter.Result result()` | Liefert das Ergebnis der Sitzung im Format `Result`. | – | Laufergebnis | – |

## `CoopGateStarter.Snapshot`

```text
static final record CoopGateStarter.Snapshot
```

Zustand, den der Server je Tick an alle Clients sendet.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `int` | Tick des Snapshots |
| `leftX` | `int` | Position des ersten Spielers |
| `rightX` | `int` | Position des zweiten Spielers |
| `gateOpen` | `boolean` | `true`, sobald das Tor offen ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(int tick, int leftX, int rightX, boolean gateOpen)` | – | `tick`<br>`leftX`<br>`rightX`<br>`gateOpen` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int tick()` | – | – | – | – |
| `int leftX()` | – | – | – | – |
| `int rightX()` | – | – | – | – |
| `boolean gateOpen()` | – | – | – | – |

## `CreateProjectCli`

```text
final class CreateProjectCli
```

Kommandozeilen-Einstieg, der ein vJava-Projekt anlegt (Gradle-Task `createProject` und Maven-`exec`). Schalter: `--dir <ordner>` (Standard `project`), `--template <name>` (Standard `STARTER`), `--with-main` (kleine Java-Startklasse `game.Main`; Standard: keine) und `--java-dir <ordner>` (Standard `src/main/java`). Ein nicht leerer Zielordner und eine vorhandene Startklasse werden nie überschrieben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Programmstart; beendet die JVM bei Fehlern mit einem Exit-Code ungleich 0. | `args`: Schalter, siehe Klassenbeschreibung | – | – |

## `CrtCalibrationWidget`

```text
final class CrtCalibrationWidget extends UiNode
```

Interaktive Kalibrierung des CRT-Filters mit Testbild (`#1542`): Phosphor-Layout, Scanline-Härte, Konvergenz, Halation und Wölbung; Export als `.vjava`-Preset mit den exakten Uniform-Werten. Die Vorschau ist ein vergrößerter Ausschnitt aus der CPU-Referenz von `CrtFilterPass`. Das Widget ist noch nicht in das `StudioWindowController`-Layout eingehängt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PREVIEW_WIDTH` | `int` | `96` | Breite der Vorschau in Testbild-Ausgabepixeln. |
| `PREVIEW_HEIGHT` | `int` | `54` | Höhe der Vorschau in Testbild-Ausgabepixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CrtCalibrationWidget()` | Erzeugt das Widget mit den Standardeinstellungen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Slider> sliders()` | Liefert die Regler in der Reihenfolge der `Settings`-Komponenten ab `maskStrength`. | – | Regler | – |
| `TextButton maskButton()` | Liefert den Maskenknopf. | – | Knopf | – |
| `CrtFilterPass.Settings settings()` | Liefert die eingestellten Werte. | – | Einstellungen | – |
| `static float[] testPattern(int width, int height)` | Testbild: Graukeil, Primärfarbbalken und weißes Gitter. | `width`: Breite<br>`height`: Höhe | Bild, `3·w·h` | – |
| `float[] preview()` | Gefiltertes Testbild der Vorschau. | – | `3 ·` `PREVIEW_WIDTH` `·` `PREVIEW_HEIGHT` Werte | – |
| `String toVJava()` | Erzeugt das Preset; jeder Wert heißt wie sein Shader-Uniform. | – | `.vjava`-Quelltext | – |
| `void export(Path file)` | Schreibt das Preset. | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `CycloneDxSbomGenerator`

```text
final class CycloneDxSbomGenerator
```

Deterministischer CycloneDX-1.5-SBOM-Generator mit Lizenzprüfung und Ed25519-Signatur (`#3224`). Erfasst alle JVM-Bibliotheken und LWJGL-Natives eines Klassenpfads (Gradle-Cache-Layout `files-2.1/<group>/<artifact>/<version>/<sha1>/<datei>.jar`) inklusive Classifier (z. B. `natives-macos-arm64`) und SHA-256. Die Ausgabe ist bit-reproduzierbar: Komponenten sortiert nach Package-URL, Zeitstempel aus `SOURCE_DATE_EPOCH` (bzw. explizit übergeben), Serien-UUID aus dem Inhalts-Hash. Optional wird das Dokument per JSON-Signature-Format (JSF, `"signature"` mit `algorithm = Ed25519`) über die kanonische Serialisierung ohne Signaturfeld signiert. Eine `LicensePolicy` meldet Komponenten ohne bekannte oder mit nicht erlaubter Lizenz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SPEC_VERSION` | `String` | `"1.5"` | Unterstützte CycloneDX-Spezifikationsversion. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CycloneDxSbomGenerator.Component fromCacheJar(Path jar)` | Ermittelt eine Komponente aus einer JAR im Gradle-/Maven-Cache-Layout. | `jar`: JAR-Datei | Komponente | `IOException`: wenn die Datei nicht gelesen werden kann oder das Layout unbekannt ist |
| `static String generate(String rootName, String rootVersion, List<CycloneDxSbomGenerator.Component> components, Instant timestamp)` | Erzeugt die (unsignierte) Stückliste. | `rootName`: Name der Hauptkomponente<br>`rootVersion`: Version der Hauptkomponente<br>`components`: Abhängigkeiten<br>`timestamp`: Build-Zeitstempel (deterministisch, z. B. aus `SOURCE_DATE_EPOCH`) | CycloneDX-JSON | – |
| `static String generateSigned(String rootName, String rootVersion, List<CycloneDxSbomGenerator.Component> components, Instant timestamp, PrivateKey privateKey, PublicKey publicKey)` | Erzeugt eine mit Ed25519 signierte Stückliste (JSF-Signatur im Feld `signature`). | `rootName`: Name der Hauptkomponente<br>`rootVersion`: Version<br>`components`: Abhängigkeiten<br>`timestamp`: Build-Zeitstempel<br>`privateKey`: privater Ed25519-Schlüssel<br>`publicKey`: zugehöriger öffentlicher Schlüssel (wird eingebettet) | signiertes CycloneDX-JSON | `GeneralSecurityException`: bei Kryptofehlern |
| `static boolean verifySignature(String bomJson, PublicKey publicKey)` | Prüft die eingebettete Ed25519-Signatur einer Stückliste gegen einen erwarteten Schlüssel. | `bomJson`: signiertes CycloneDX-JSON<br>`publicKey`: erwarteter öffentlicher Schlüssel | `true`, wenn Signatur vorhanden und gültig | `GeneralSecurityException`: bei Kryptofehlern |
| `static Instant buildTimestamp(String sourceDateEpoch, Instant fallback)` | Ermittelt den Build-Zeitstempel aus `SOURCE_DATE_EPOCH` (Sekunden) oder einem Fallback. | `sourceDateEpoch`: Wert der Umgebungsvariablen oder `null`<br>`fallback`: Fallback-Zeitpunkt | Zeitstempel (Sekundengenauigkeit) | – |
| `static String sha256(Path file)` | SHA-256 einer Datei. | `file`: Datei | Hash (hex, klein) | `IOException`: bei Lesefehlern |
| `static void main(String[] args)` | Kommandozeile für `./gradlew sbom`: `<bom.json> <name> <version> [--key <pkcs8> --pub <x509>] <jar>...`. Zeitstempel aus `SOURCE_DATE_EPOCH` (sonst Epoche 0); mit Schlüsselpaar (DER-Dateien) wird signiert. Exit-Code 2 bei Lizenzverstößen. | `args`: Argumente | – | `Exception`: bei Ein-/Ausgabe- oder Kryptofehlern |

## `CycloneDxSbomGenerator.Component`

```text
static final record CycloneDxSbomGenerator.Component
```

Eine Komponente der Stückliste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `group` | `String` | Maven-Gruppe |
| `name` | `String` | Artefaktname |
| `version` | `String` | Version |
| `classifier` | `String` | Classifier (z. B. `natives-linux`) oder leer |
| `sha256` | `String` | SHA-256 der Datei (hex) |
| `license` | `String` | SPDX-Lizenz-ID oder `NOASSERTION` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Component(String group, String name, String version, String classifier, String sha256, String license)` | Validiert die Pflichtfelder. | `group`: Gruppe<br>`name`: Name<br>`version`: Version<br>`classifier`: Classifier<br>`sha256`: Hash<br>`license`: Lizenz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String purl()` | Package-URL (`pkg:maven/...`) inklusive Classifier. | – | purl | – |
| `boolean nativeLibrary()` | Ob es sich um native Bibliotheken handelt. | – | `true` bei Classifier `natives-*` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String group()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String classifier()` | – | – | – | – |
| `String sha256()` | – | – | – | – |
| `String license()` | – | – | – | – |

## `CycloneDxSbomGenerator.LicensePolicy`

```text
static final record CycloneDxSbomGenerator.LicensePolicy
```

Lizenz-Richtlinie: erlaubte SPDX-IDs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `allowed` | `Set<String>` | erlaubte Lizenzen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LicensePolicy(Set<String> allowed)` | Kopiert die Menge. | `allowed`: erlaubte Lizenzen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CycloneDxSbomGenerator.LicensePolicy permissive()` | Standardrichtlinie für Engine-Builds (permissive Lizenzen). | – | Richtlinie | – |
| `List<String> violations(List<CycloneDxSbomGenerator.Component> components)` | Liefert alle Verstöße. | `components`: Komponenten | Beschreibungen (leer = erfüllt) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> allowed()` | – | – | – | – |

## `DebugLocationTracker`

```text
final class DebugLocationTracker
```

Erhält Quellpositionen durch KIR-Transformationen (`#5343`). Der `IrPassManager` ruft `repair` nach jedem Pass auf, auch nach Plugin-Passes: Instruktionen (auch Phis) und Terminatoren ohne gültige Position erben eine, zuerst die ihres Vorgängerwerts, sonst die der Nachbarn im selben Block. Geht eine Zeile beim Optimieren ganz verloren, liefert `resolveBreakpoint` die Position, mit der sie vereinigt wurde.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isValid(KagayakiIr.Anchor anchor)` | Prüft eine Quellposition. | `anchor`: Position | `true` mit Datei, Zeile und Spalte `>= 1` | – |
| `static List<String> missing(KagayakiIr.Module module)` | Listet Instruktionen und Terminatoren ohne gültige Quellposition. | `module`: Modul | Beschreibungen, leer wenn alle Positionen gültig sind | – |
| `static KagayakiIr.Function repair(KagayakiIr.Function before, KagayakiIr.Function after)` | Ergänzt fehlende Positionen einer transformierten Funktion. | `before`: Funktion vor der Transformation<br>`after`: Ergebnis der Transformation | `after` selbst, wenn nichts fehlt, sonst eine Kopie mit geerbten Positionen | – |
| `static Optional<KagayakiIr.Anchor> resolveBreakpoint(KagayakiIr.Function original, KagayakiIr.Function optimized, int line)` | Bildet einen Breakpoint der Originalfunktion auf die optimierte Funktion ab. | `original`: Funktion vor der Optimierung<br>`optimized`: Funktion danach<br>`line`: Zeile des Breakpoints | Position in der optimierten Funktion: die Zeile selbst, sonst die im Kontrollfluss nächste überlebende; leer, wenn die Zeile im Original keine Instruktion hat oder nichts folgt | – |

## `DeflateFrameCodec`

```text
final class DeflateFrameCodec implements VpakFrameCodec
```

Frame-Codec mit rohem Deflate (RFC 1951) je Frame (`#2824`); echte Kompression in reinem Java für `.vpak`-v3-Einträge.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `int` | `2` | Codec-Kennung im Inhaltsverzeichnis. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeflateFrameCodec()` | Erzeugt den Codec mit Kompressionsstufe 6. | – | – |
| `DeflateFrameCodec(int level)` | Erzeugt den Codec. | `level`: Deflate-Stufe 0..9 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `byte[] encodeFrame(byte[] src, int off, int len)` | – | `src`<br>`off`<br>`len` | – | – |
| `int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected)` | – | `frame`<br>`off`<br>`len`<br>`dst`<br>`dstOff`<br>`expected` | – | `IOException` |

## `DependencyAuditor`

```text
final class DependencyAuditor
```

Abhängigkeits-Audit für die Pakete aus `vjava.lock` (`#5366`): bekannte Schwachstellen (mit Fix-Version), nicht erlaubte Lizenzen und veraltete Versionen. Schwachstellen kommen aus einer JSON-Datei `{"advisories":[{"id","package","affected","fixed","summary"}]}`; `affected` ist ein SemVer-Bereich.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_LICENSES` | `Set<String>` | – | Standardmäßig erlaubte SPDX-Lizenzen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DependencyAuditor.Advisory> parseAdvisories(String json)` | Liest eine Advisory-Datei. Das JSON-Feld `package` benennt das Paket. | `json`: Dateiinhalt | Schwachstellen | `IllegalArgumentException`: bei fehlenden Pflichtfeldern |
| `static List<DependencyAuditor.Finding> audit(Map<String, VJavaPackageClient.Locked> packages, List<DependencyAuditor.Advisory> advisories, Set<String> licenses, Map<String, String> latest)` | Prüft die gesperrten Pakete. | `packages`: Lockfile-Einträge<br>`advisories`: Schwachstellen<br>`licenses`: erlaubte Lizenzen<br>`latest`: neueste bekannte Version je Paket | Befunde, je Paket in der Reihenfolge Schwachstelle, Lizenz, Veraltung | – |
| `static void main(String[] args)` | Kommandozeileneinstieg: `DependencyAuditor <projekt> <advisories.json> [registry-url\|verzeichnis]`. | `args`: Argumente | – | `IOException`: bei Lesefehlern |

## `DependencyAuditor.Advisory`

```text
static final record DependencyAuditor.Advisory
```

Gemeldete Schwachstelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Kennung |
| `target` | `String` | Paketname |
| `affected` | `String` | betroffener SemVer-Bereich |
| `fixed` | `String` | erste fehlerbereinigte Version oder `null` |
| `summary` | `String` | Kurzbeschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Advisory(String id, String target, String affected, String fixed, String summary)` | – | `id`<br>`target`<br>`affected`<br>`fixed`<br>`summary` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `String affected()` | – | – | – | – |
| `String fixed()` | – | – | – | – |
| `String summary()` | – | – | – | – |

## `DependencyAuditor.Finding`

```text
static final record DependencyAuditor.Finding
```

Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `DependencyAuditor.Kind` | Art |
| `name` | `String` | Paketname |
| `version` | `String` | installierte Version |
| `message` | `String` | Anzeigetext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(DependencyAuditor.Kind kind, String name, String version, String message)` | – | `kind`<br>`name`<br>`version`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DependencyAuditor.Kind kind()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `DependencyAuditor.Kind`

```text
static final enum DependencyAuditor.Kind
```

Art eines Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VULNERABILITY` | Bekannte Schwachstelle. |
| `LICENSE` | Lizenz fehlt oder ist nicht erlaubt. |
| `OUTDATED` | Es gibt eine neuere Version. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DependencyAuditor.Kind[] values()` | – | – | – | – |
| `static DependencyAuditor.Kind valueOf(String name)` | – | `name` | – | – |

## `DependencyCveAudit`

```text
final class DependencyCveAudit
```

Dependency-CVE-Audit gegen einen Offline-Schwachstellenspiegel (`#3250`): prüft jede Komponente (JVM-Bibliothek und LWJGL-Natives aus `CycloneDxSbomGenerator.Component`) gegen die Einträge des Spiegels und schlägt deterministisch fehl, sobald eine Schwachstelle mit CVSS ab dem Schwellenwert (Standard `{@value #DEFAULT_THRESHOLD}`) ohne gültigen Suppression-Eintrag trifft. Spiegelformat (`kagayaki.cve-mirror/v1`): `{"schema": "...", "entries": [{"cve": "CVE-…", "cvss": 9.8, "affected": [{"group": "…", "name": "…", "classifier": "", "versionStartIncluding": "…", "versionStartExcluding": "…", "versionEndIncluding": "…", "versionEndExcluding": "…"}]}]}`. Ein leerer `classifier` gilt für alle Classifier. Der Spiegel muss aus den NVD-Daten erzeugt werden; dieses Repository bringt keine NVD-Daten mit. Suppressions (`kagayaki.cve-suppressions/v1`): `{"suppressions": [{"cve": "…", "coordinate": "group:name", "reason": "…", "expires": "2027-01-31"}]}`; ein Eintrag braucht eine nicht leere Begründung, ein abgelaufenes Datum macht ihn wirkungslos. Eingaben aus Dateien gelten als nicht vertrauenswürdig: Größenlimit 64 MiB, kein Nachladen weiterer Dateien.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_THRESHOLD` | `double` | `7.0` | Standard-CVSS-Schwellenwert. |
| `MIRROR_SCHEMA` | `String` | `"kagayaki.cve-mirror/v1"` | Kennung des Spiegelformats. |
| `SUPPRESSION_SCHEMA` | `String` | `"kagayaki.cve-suppressions/v1"` | Kennung des Suppression-Formats. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DependencyCveAudit.Result audit(List<CycloneDxSbomGenerator.Component> components, List<DependencyCveAudit.Vulnerability> mirror, List<DependencyCveAudit.Suppression> suppressions, double threshold, LocalDate today)` | Führt den Audit aus. Die Reihenfolge der Treffer ist nach CVE und Package-URL sortiert, das Ergebnis hängt nur von den Eingaben ab. | `components`: Komponenten<br>`mirror`: Schwachstellenspiegel<br>`suppressions`: Ausnahmen<br>`threshold`: CVSS-Schwellenwert (ab diesem Wert schlägt der Build fehl)<br>`today`: Stichtag für Suppression-Ablauf | Ergebnis | – |
| `static List<DependencyCveAudit.Vulnerability> parseMirror(String json)` | Liest den Schwachstellenspiegel. | `json`: JSON-Text im Format `MIRROR_SCHEMA` | Einträge | `IllegalArgumentException`: bei falschem Schema oder ungültigen Werten |
| `static List<DependencyCveAudit.Suppression> parseSuppressions(String json)` | Liest die Suppressions. | `json`: JSON-Text im Format `SUPPRESSION_SCHEMA` | Ausnahmen | `IllegalArgumentException`: bei falschem Schema, fehlender Begründung oder ungültigem Datum |
| `static int compareVersions(String a, String b)` | Vergleicht zwei Versionen numerisch segmentweise (`2.10 > 2.9`); nichtnumerische Segmente werden lexikographisch verglichen, fehlende Segmente zählen als `0`. | `a`: erste Version<br>`b`: zweite Version | negativ, `0` oder positiv | – |
| `static int run(String[] args, PrintStream out, LocalDate today)` | Kommandozeile: `<mirror.json> <suppressions.json\|-> <jar>...`. Exit-Code `0` = bestanden, `2` = ungedeckte Schwachstelle, `1` = Eingabefehler. | `args`: Argumente<br>`out`: Ausgabe<br>`today`: Stichtag für Suppression-Ablauf | Exit-Code | – |
| `static void main(String[] args)` | Einstieg für Gradle (`cveAudit`). | `args`: siehe `run` | – | – |

## `DependencyCveAudit.Affected`

```text
static final record DependencyCveAudit.Affected
```

Betroffene Komponente mit Versionsbereich.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `group` | `String` | Maven-Gruppe |
| `name` | `String` | Artefaktname |
| `classifier` | `String` | Classifier oder leer für alle |
| `startIncluding` | `String` | erste betroffene Version (einschließlich) oder `null` |
| `startExcluding` | `String` | Untergrenze (ausschließlich) oder `null` |
| `endIncluding` | `String` | letzte betroffene Version (einschließlich) oder `null` |
| `endExcluding` | `String` | Obergrenze (ausschließlich) oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Affected(String group, String name, String classifier, String startIncluding, String startExcluding, String endIncluding, String endExcluding)` | Normalisiert den Classifier. | `group`<br>`name`<br>`classifier`<br>`startIncluding`<br>`startExcluding`<br>`endIncluding`<br>`endExcluding` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String group()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String classifier()` | – | – | – | – |
| `String startIncluding()` | – | – | – | – |
| `String startExcluding()` | – | – | – | – |
| `String endIncluding()` | – | – | – | – |
| `String endExcluding()` | – | – | – | – |

## `DependencyCveAudit.Finding`

```text
static final record DependencyCveAudit.Finding
```

Treffer einer Schwachstelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cve` | `String` | CVE-Kennung |
| `cvss` | `double` | CVSS-Basiswert |
| `purl` | `String` | Package-URL der Komponente |
| `suppressed` | `boolean` | `true`, wenn ein gültiger Suppression-Eintrag besteht |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String cve, double cvss, String purl, boolean suppressed)` | – | `cve`<br>`cvss`<br>`purl`<br>`suppressed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String cve()` | – | – | – | – |
| `double cvss()` | – | – | – | – |
| `String purl()` | – | – | – | – |
| `boolean suppressed()` | – | – | – | – |

## `DependencyCveAudit.Result`

```text
static final record DependencyCveAudit.Result
```

Ergebnis des Audits.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `failing` | `List<DependencyCveAudit.Finding>` | Treffer über dem Schwellenwert ohne Suppression (Build schlägt fehl) |
| `suppressed` | `List<DependencyCveAudit.Finding>` | unterdrückte Treffer über dem Schwellenwert |
| `belowLimit` | `List<DependencyCveAudit.Finding>` | Treffer unter dem Schwellenwert (nur Hinweis) |
| `checked` | `int` | Zahl geprüfter Komponenten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<DependencyCveAudit.Finding> failing, List<DependencyCveAudit.Finding> suppressed, List<DependencyCveAudit.Finding> belowLimit, int checked)` | – | `failing`<br>`suppressed`<br>`belowLimit`<br>`checked` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Ob der Build bestehen darf. | – | `true` ohne ungedeckte Treffer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<DependencyCveAudit.Finding> failing()` | – | – | – | – |
| `List<DependencyCveAudit.Finding> suppressed()` | – | – | – | – |
| `List<DependencyCveAudit.Finding> belowLimit()` | – | – | – | – |
| `int checked()` | – | – | – | – |

## `DependencyCveAudit.Suppression`

```text
static final record DependencyCveAudit.Suppression
```

Dokumentierte Ausnahme.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cve` | `String` | CVE-Kennung |
| `coordinate` | `String` | `group:name` der Komponente |
| `reason` | `String` | Begründung (nicht leer) |
| `expires` | `LocalDate` | letzter Gültigkeitstag oder `null` (unbefristet) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Suppression(String cve, String coordinate, String reason, LocalDate expires)` | Prüft, dass eine Begründung vorhanden ist. | `cve`<br>`coordinate`<br>`reason`<br>`expires` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String cve()` | – | – | – | – |
| `String coordinate()` | – | – | – | – |
| `String reason()` | – | – | – | – |
| `LocalDate expires()` | – | – | – | – |

## `DependencyCveAudit.Vulnerability`

```text
static final record DependencyCveAudit.Vulnerability
```

Eintrag des Schwachstellenspiegels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cve` | `String` | CVE-Kennung |
| `cvss` | `double` | CVSS-Basiswert `0..10` |
| `affected` | `List<DependencyCveAudit.Affected>` | betroffene Komponenten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Vulnerability(String cve, double cvss, List<DependencyCveAudit.Affected> affected)` | Prüft Kennung und Wertebereich. | `cve`<br>`cvss`<br>`affected` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String cve()` | – | – | – | – |
| `double cvss()` | – | – | – | – |
| `List<DependencyCveAudit.Affected> affected()` | – | – | – | – |

## `DesyncBisector`

```text
final class DesyncBisector
```

Sucht per Binärsuche den ersten divergenten Tick zweier Replay-Logs (`#2246`). Ein `ChecksumLog` speichert je Tick eine verkettete Prüfsumme (Kette aus Vorgänger und Zustands-Hash). Damit ist „weicht ab“ monoton: Nach der ersten Abweichung unterscheiden sich alle folgenden Prüfsummen, auch wenn der Zustand selbst wieder konvergiert. Nur so ist die Binärsuche korrekt. Eine Prüfschritt ist genau ein Vergleich zweier gespeicherter Prüfsummen. Gesucht wird über `n + 1` mögliche Ergebnisse (Tick `0..n-1` oder „keine Abweichung“), also höchstens `ceil(log2(n + 1))` Schritte: bei 100.000 Ticks sind das 17, inklusive der Erkennung, ob überhaupt eine Abweichung vorliegt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_TICKS` | `int` | `16777216` | Obergrenze für Ticks in gelesenen Dateien (rund 77 Stunden bei 60 Hz). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DesyncBisector.Result bisect(DesyncBisector.ChecksumLog left, DesyncBisector.ChecksumLog right)` | Bestimmt den ersten divergenten Tick. | `left`: erstes Protokoll<br>`right`: zweites Protokoll | Tick und Zahl der Prüfschritte | – |

## `DesyncBisector.ChecksumLog`

```text
static final class DesyncBisector.ChecksumLog
```

Fortlaufendes Protokoll verketteter Tick-Prüfsummen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChecksumLog()` | Erzeugt ein leeres Protokoll. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void append(long stateHash)` | Hängt den Zustands-Hash des nächsten Ticks an. | `stateHash`: Hash des Simulationszustands nach dem Tick | – | – |
| `int size()` | Liefert die Zahl protokollierter Ticks. | – | Tick-Anzahl | – |
| `long checksum(int tick)` | Liefert die verkettete Prüfsumme eines Ticks. | `tick`: Tick ab 0 | Prüfsumme | – |
| `void writeTo(OutputStream out)` | Speichert das Protokoll binär. | `out`: Ziel | – | `IOException`: bei Schreibfehlern |
| `static DesyncBisector.ChecksumLog readFrom(InputStream in)` | Liest ein gespeichertes Protokoll. | `in`: Quelle | Protokoll | `IOException`: bei falschem Format, zu vielen Ticks oder abgeschnittener Datei |

## `DesyncBisector.Result`

```text
static final record DesyncBisector.Result
```

Ergebnis der Suche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `firstDivergentTick` | `OptionalLong` | erster abweichender Tick (ab 0), leer wenn beide Logs identisch sind; bei unterschiedlicher Länge ohne Abweichung der erste fehlende Tick |
| `steps` | `int` | Zahl der Prüfsummen-Vergleiche |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(OptionalLong firstDivergentTick, int steps)` | – | `firstDivergentTick`<br>`steps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `OptionalLong firstDivergentTick()` | – | – | – | – |
| `int steps()` | – | – | – | – |

## `DetectiveBoardStarter`

```text
final class DetectiveBoardStarter
```

Spielkern und Vorlagen-Generator für das Starter-Template `DETECTIVE_BOARD` (`#3032`): ein Kriminalfall mit Tatort-Hotspots, zehn sammelbaren Beweisstücken, drei Verhörszenen (Aussagen mit Alibi) und einer interaktiven Pinnwand zur Hypothesenprüfung über `EvidenceBoardGraph`. Genau ein Beweisstück widerlegt das Alibi des Täters. Die übrigen Beweise stützen die Alibis oder betreffen andere Merkmale. Der Bot prüft Paare aus Beweis und Aussage, deckt den Widerspruch auf und führt den Fall bis zum Überführungs-Ending.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EVIDENCE_COUNT` | `int` | `10` | Anzahl sammelbarer Beweisstücke. |
| `PENALTY` | `int` | `5` | Glaubwürdigkeitsabzug für eine fehlgeschlagene Pinnwand-Prüfung. |
| `CULPRIT` | `String` | `"butler"` | Name des Täters. |
| `ENDING_CONVICTION` | `String` | `"conviction"` | Bezeichnung des Endes bei überführtem Täter. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DetectiveBoardStarter()` | Erzeugt den Spielkern. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> evidenceIds()` | Liefert die Ids der zehn sammelbaren Beweisstücke. | – | Beweis-Ids in fester Reihenfolge | – |
| `static EvidenceBoardGraph createCaseBoard(StateStore state, Consumer<String> labelHook)` | Erzeugt den `EvidenceBoardGraph` des Falls mit allen zehn Beweisstücken und drei Alibi-Aussagen und setzt den Indizien-Zustand im `StateStore` auf den Ausgangszustand zurück. | `state`: Spielzustand<br>`labelHook`: Empfänger ausgelöster Konter-Labels | initialisierter Indizien-Graph | – |
| `static EvidenceBoardGraph openCaseBoard(StateStore state, Consumer<String> labelHook)` | Öffnet den `EvidenceBoardGraph` des Falls auf einem bestehenden `StateStore`, ohne bereits gespeicherte Glaubwürdigkeit oder widerlegte Aussagen zurückzusetzen (Save/Load-sicher). | `state`: Spielzustand<br>`labelHook`: Empfänger ausgelöster Konter-Labels | an `state` gebundener Indizien-Graph | – |
| `DetectiveBoardStarter.Result solve()` | Löst den Fall: prüft jede Aussage gegen jedes Beweisstück, das ihr widerspricht, und klagt die einzige widerlegte Person an. | – | Ergebnis der Ermittlung | – |

## `DetectiveBoardStarter.Result`

```text
static final record DetectiveBoardStarter.Result
```

Ergebnis der Ermittlung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `accused` | `String` | angeklagte Person oder `null` |
| `solved` | `boolean` | `true`, wenn der Täter überführt wurde |
| `ending` | `String` | Ending-Bezeichnung (`ENDING_CONVICTION` oder `"open"`) |
| `presented` | `int` | geprüfte Beweis-Aussage-Paare (nur echte Widersprüche) |
| `credibility` | `int` | Glaubwürdigkeit am Ende |
| `labels` | `List<String>` | ausgelöste Hinweis-Labels in Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String accused, boolean solved, String ending, int presented, int credibility, List<String> labels)` | Kopiert die Labelliste unveränderlich. | `accused`<br>`solved`<br>`ending`<br>`presented`<br>`credibility`<br>`labels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String accused()` | – | – | – | – |
| `boolean solved()` | – | – | – | – |
| `String ending()` | – | – | – | – |
| `int presented()` | – | – | – | – |
| `int credibility()` | – | – | – | – |
| `List<String> labels()` | – | – | – | – |

## `DeterministicCompileOutput`

```text
final class DeterministicCompileOutput
```

Erzeugt ein reproduzierbares Kompilat eines Skripts: die KIR-Senkung ab dem Einstiegslabel als Text, dazu die Texttabelle, mit SHA-256-Hash. Das Kompilat hängt nur vom Quellinhalt ab. Absolute Pfade werden durch `{@value #PROJECT_PLACEHOLDER}` ersetzt, Dateizeitstempel fließen nicht ein, Zeilenenden sind `\n`, und die Kodierung ist UTF-8. Zwei Builds desselben Quellstands in verschiedenen Verzeichnissen liefern damit denselben Hash.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROJECT_PLACEHOLDER` | `String` | `"<project>"` | Platzhalter, der das absolute Projektverzeichnis im Kompilat ersetzt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeterministicCompileOutput.Output compile(Path projectRoot, String entryLabel)` | Kompiliert das Skript ab dem Einstiegslabel. | `projectRoot`: Projektwurzel<br>`entryLabel`: Einstiegslabel | Kompilat und Hash | `IrLowering.UnsupportedConstructException`: bei Konstrukten, die die KIR-Senkung nicht unterstützt |
| `static String sha256Hex(String text)` | Berechnet den SHA-256 eines Textes über seine UTF-8-Bytes. | `text`: Text | Hash als Kleinbuchstaben-Hex | – |

## `DeterministicCompileOutput.Output`

```text
static final record DeterministicCompileOutput.Output
```

Ergebnis eines Kompiliervorgangs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | normalisiertes Kompilat |
| `sha256` | `String` | SHA-256 des UTF-8-kodierten Kompilats als Kleinbuchstaben-Hex |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Output(String text, String sha256)` | Prüft die Pflichtfelder. | `text`<br>`sha256` | `NullPointerException`: bei fehlenden Feldern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `String sha256()` | – | – | – | – |

## `DeterministicJarWriter`

```text
final class DeterministicJarWriter
```

Schreibt JAR-/ZIP-Dateien deterministisch: sortierte Einträge, einheitlicher Zeitstempel aus `SOURCE_DATE_EPOCH`, keine Zusatzattribute (`#2834`). Der DOS-Zeitstempel wird so gewählt, dass die lokalen Felder der Zeitzone des Hosts den UTC-Feldern des Epochenwerts entsprechen. Dadurch hängt die Ausgabe nicht von der Host-Zeitzone ab. Nicht abgedeckt: die Kompressionsbibliothek (zlib-Version des Hosts) und die `jlink`-/`jpackage`-Flags; siehe Bericht zu `#2834`. Die Datei wird atomar über eine Temp-Datei ersetzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long sourceDateEpoch(String environmentValue, long fallback)` | Liest `SOURCE_DATE_EPOCH` aus der Umgebung, sonst den übergebenen Rückfallwert. | `environmentValue`: Wert der Umgebungsvariable oder `null`<br>`fallback`: Rückfallwert in Sekunden seit der Epoche | Sekunden seit der Epoche | `IllegalArgumentException`: wenn der Wert keine nicht-negative Zahl ist |
| `static void write(Path target, Map<String, byte[]> entries, long epochSeconds)` | Schreibt die Einträge deterministisch in `target`. | `target`: Zieldatei (wird atomar ersetzt)<br>`entries`: Eintragsname zu Inhalt; Namen mit führendem `/` oder `..` werden abgelehnt<br>`epochSeconds`: Zeitstempel aller Einträge | – | `IOException`: bei Schreibfehlern |

## `DeveloperInspectors`

```text
class DeveloperInspectors extends Screen
```

Unified developer inspector suite (`Z = 1000`) providing: • Live Reload (`Shift + R`) : re-scans `.vjava` files, recompiles Java blocks, and preserves active label, statement index, and `StateStore` variables. • Style Inspector (`Shift + I`) : inspects any `UiNode` under logical cursor coordinates `(lx, ly)` across `ScreenManager`. • Coordinate Picker (`Shift + C`) : tracks logical and normalized coordinates in `1920x1080`, formats `xpos/ypos` and `xalign/yalign` snippets, and records picked coordinate history. • Live Java Console (`Shift + O`) : compiles and executes ad-hoc Java snippets via `JavaBlockCompiler` against live `StateStore`, `PersistentAccess`, `EngineAPI`, `SceneController`, and `VJavaUserTypes`. • Script Warping : jumps cleanly to any script label via `warpToLabel(ScriptSession, String)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"developer_inspectors"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeveloperInspectors(ScriptSession session)` | Creates a `DeveloperInspectors` overlay bound to `session` without a `ScreenManager`. | `session`: active script session | – |
| `DeveloperInspectors(ScriptSession session, ScreenManager screenManager)` | Creates a `DeveloperInspectors` overlay bound to `session` and `ScreenManager`. | `session`: active script session<br>`screenManager`: UI screen manager (nullable for standalone unit tests) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean triggerKeyBindings(int key, int mods)` | – | `key`<br>`mods` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |
| `ScriptSession triggerLiveReload()` | Triggers a hot live-reload on the currently bound `ScriptSession`. | – | reloaded `ScriptSession` | – |
| `ScriptSession triggerLiveReload(ScriptSession currentSession)` | Re-scans the project's `.vjava` files via `ProjectScanner#scan(Path)`, recompiles embedded Java blocks via `JavaBlockCompiler`, and creates an updated `ScriptSession` while preserving the current label, statement index, and all `StateStore` variables. | `currentSession`: active session to reload | newly compiled and restored `ScriptSession` | – |
| `boolean toggleStyleInspector()` | Toggles the Style Inspector panel (`Shift + I`). | – | new active state | – |
| `void setStyleInspectorActive(boolean active)` | Enables or disables the Style Inspector panel. | `active`: active toggle | – | – |
| `boolean isStyleInspectorActive()` | Returns whether the Style Inspector is active. | – | `true` if Style Inspector is currently active | – |
| `DeveloperInspectors.StyleInspectionResult inspectAt(float lx, float ly)` | Inspects the topmost visible `UiNode` under logical coordinates `(lx, ly)` across `ScreenManager` (excluding this inspector overlay). | `lx`: logical X coordinate<br>`ly`: logical Y coordinate | inspection snapshot, or `null` if no UI node covers `(lx, ly)` | – |
| `DeveloperInspectors.StyleInspectionResult getLastInspectedStyle()` | Returns the most recent style inspection result. | – | most recent `StyleInspectionResult`, or `null` | – |
| `boolean toggleCoordinatePicker()` | Toggles the Coordinate Picker overlay (`Shift + C`). | – | new active state | – |
| `void setCoordinatePickerActive(boolean active)` | Enables or disables the Coordinate Picker overlay. | `active`: active toggle | – | – |
| `boolean isCoordinatePickerActive()` | Returns whether the Coordinate Picker is active. | – | `true` if Coordinate Picker is currently active | – |
| `void updateCursorPosition(float lx, float ly)` | Updates the tracked logical cursor coordinates and normalized `1920x1080` position. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate | – | – |
| `DeveloperInspectors.PickedCoordinate pickCoordinate(float lx, float ly)` | Records a picked coordinate at `(lx, ly)`, formats `xpos/ypos` and `xalign/yalign` snippets, and appends it to history. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate | recorded `PickedCoordinate` | – |
| `DeveloperInspectors.PickedCoordinate pickCurrentCoordinate()` | Picks and records the current tracked cursor coordinate. | – | recorded `PickedCoordinate` | – |
| `List<DeveloperInspectors.PickedCoordinate> getPickedHistory()` | Returns the recorded coordinate pick history. | – | immutable list of picked coordinates in chronological order | – |
| `void clearPickedHistory()` | Clears the recorded coordinate pick history. | – | – | – |
| `static String formatPosSnippet(float lx, float ly)` | Formats logical pixel coordinates into a `.vjava` ATL `xpos <x> ypos <y>` snippet. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate | formatted position snippet | – |
| `static String formatAlignSnippet(float nx, float ny)` | Formats normalized coordinates into a `.vjava` ATL `xalign <nx> yalign <ny>` snippet. | `nx`: normalized X alignment<br>`ny`: normalized Y alignment | formatted alignment snippet | – |
| `boolean toggleConsole()` | Toggles the Live Java Console &amp; Script Warping panel (`Shift + O`). | – | new visibility state | – |
| `void setConsoleActive(boolean active)` | Opens or closes the Live Java Console &amp; Script Warping panel. | `active`: active toggle | – | – |
| `boolean isConsoleActive()` | Returns whether the Live Java Console is open. | – | `true` if the Live Java Console is currently open | – |
| `DeveloperInspectors.ConsoleExecutionResult executeConsoleSnippet(String code)` | Compiles and executes an ad-hoc Java snippet against the current `ScriptSession`. | `code`: Java statements to execute against `(state, persistent, engine, scene)` and `VJavaUserTypes` | structured `ConsoleExecutionResult` | – |
| `DeveloperInspectors.ConsoleExecutionResult executeConsoleSnippet(ScriptSession targetSession, String code)` | Compiles and executes an ad-hoc Java snippet via `JavaBlockCompiler` against the live `StateStore`, `PersistentAccess`, `EngineAPI`, `SceneController`, and any `VJavaUserTypes` declared in `targetSession`'s project AST. | `targetSession`: target session providing live subsystems and project AST<br>`code`: Java code snippet | structured `ConsoleExecutionResult` | – |
| `List<String> getConsoleLog()` | Returns the console log history. | – | immutable chronological list of console log lines | – |
| `void clearConsoleLog()` | Clears the Live Java Console output history. | – | – | – |
| `void warpToLabel(String labelName)` | Warps the currently bound `ScriptSession` cleanly to `labelName`. | `labelName`: target label name | – | – |
| `void warpToLabel(ScriptSession targetSession, String labelName)` | Warps `targetSession`'s runtime cleanly to `labelName`, clearing stale prompts and call stacks and stepping to the first interaction point in that label. | `targetSession`: target script session<br>`labelName`: target label name | – | – |
| `List<String> getAvailableLabels()` | Returns all declared label names in the active project AST. | – | immutable list of label names | – |
| `ScriptSession getSession()` | Returns the currently bound script session. | – | currently bound `ScriptSession` | – |
| `void setSession(ScriptSession session)` | Updates the active `ScriptSession` reference. | `session`: new script session | – | – |
| `void setLinkedDirector(LiveDirectorOverlay linkedDirector)` | Links a `LiveDirectorOverlay` so `D` toggling and Live Reload keep both tools synchronized. | `linkedDirector`: director overlay (nullable) | – | – |
| `void setOnLiveReload(Consumer<ScriptSession> onLiveReload)` | Sets a callback invoked whenever `triggerLiveReload(ScriptSession)` produces a new `ScriptSession`. | `onLiveReload`: callback receiving the reloaded session (nullable) | – | – |
| `float getCursorX()` | Returns the latest tracked logical X cursor position. | – | latest tracked logical X cursor position | – |
| `float getCursorY()` | Returns the latest tracked logical Y cursor position. | – | latest tracked logical Y cursor position | – |
| `float getNormalizedX()` | Returns the latest tracked normalized X cursor coordinate. | – | latest tracked normalized X cursor coordinate | – |
| `float getNormalizedY()` | Returns the latest tracked normalized Y cursor coordinate. | – | latest tracked normalized Y cursor coordinate | – |
| `WindowBox getStyleInspectorBox()` | Returns the Style Inspector panel window box. | – | Style Inspector panel `WindowBox` | – |
| `WindowBox getCoordinatePickerBox()` | Returns the Coordinate Picker panel window box. | – | Coordinate Picker panel `WindowBox` | – |
| `WindowBox getConsoleBox()` | Returns the Live Java Console and Warp panel window box. | – | Live Java Console &amp; Warp panel `WindowBox` | – |
| `TextInput getConsoleInput()` | Returns the Live Java Console snippet input field. | – | Live Java Console snippet `TextInput` | – |
| `TextButton getConsoleExecuteButton()` | Returns the Live Java Console execute button. | – | Live Java Console execute `TextButton` | – |
| `TextInput getWarpLabelInput()` | Returns the Script Warp target label input field. | – | Script Warp target label `TextInput` | – |
| `TextButton getWarpButton()` | Returns the Script Warp action button. | – | Script Warp `TextButton` | – |
| `TextButton getReloadButton()` | Returns the Live Reload action button. | – | Live Reload `TextButton` | – |

## `DeveloperInspectors.ConsoleExecutionResult`

```text
static final record DeveloperInspectors.ConsoleExecutionResult
```

Result of executing an ad-hoc Java snippet in the Live Java Console.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `success` | `boolean` | `true` if compilation and execution succeeded without error |
| `code` | `String` | executed Java snippet text |
| `output` | `String` | captured `EngineLogger` output lines |
| `errorMessage` | `String` | compilation or runtime error message (nullable when `success` is true) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConsoleExecutionResult(boolean success, String code, String output, String errorMessage)` | – | `success`<br>`code`<br>`output`<br>`errorMessage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean success()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String output()` | – | – | – | – |
| `String errorMessage()` | – | – | – | – |

## `DeveloperInspectors.PickedCoordinate`

```text
static final record DeveloperInspectors.PickedCoordinate
```

Captured coordinate pick in logical `1920x1080` and normalized `[0..1]` space.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | logical X coordinate |
| `y` | `float` | logical Y coordinate |
| `normalizedX` | `float` | normalized X coordinate (`x / logicalWidth`) |
| `normalizedY` | `float` | normalized Y coordinate (`y / logicalHeight`) |
| `xposYposSnippet` | `String` | formatted `xpos <x> ypos <y>` snippet |
| `alignSnippet` | `String` | formatted `xalign <nx> yalign <ny>` snippet |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PickedCoordinate(float x, float y, float normalizedX, float normalizedY, String xposYposSnippet, String alignSnippet)` | – | `x`<br>`y`<br>`normalizedX`<br>`normalizedY`<br>`xposYposSnippet`<br>`alignSnippet` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float normalizedX()` | – | – | – | – |
| `float normalizedY()` | – | – | – | – |
| `String xposYposSnippet()` | – | – | – | – |
| `String alignSnippet()` | – | – | – | – |

## `DeveloperInspectors.StyleInspectionResult`

```text
static final record DeveloperInspectors.StyleInspectionResult
```

Snapshot report describing a `UiNode` inspected at a logical canvas coordinate.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `screenName` | `String` | owning `Screen` name |
| `nodeClass` | `String` | simple Java class name of the inspected node |
| `nodeId` | `String` | node ID (empty string if unset) |
| `bounds` | `Rect2f` | resolved logical bounds `(x, y, width, height)` |
| `backgroundColorHex` | `String` | configured background hex color (nullable) |
| `borderColorHex` | `String` | configured border hex color (nullable) |
| `borderThickness` | `float` | border thickness in logical pixels |
| `cornerRadius` | `float` | corner radius in logical pixels |
| `visible` | `boolean` | whether the node is visible |
| `enabled` | `boolean` | whether the node is enabled |
| `hovered` | `boolean` | whether the node is currently hovered |
| `focused` | `boolean` | whether the node currently holds keyboard focus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StyleInspectionResult(String screenName, String nodeClass, String nodeId, Rect2f bounds, String backgroundColorHex, String borderColorHex, float borderThickness, float cornerRadius, boolean visible, boolean enabled, boolean hovered, boolean focused)` | – | `screenName`<br>`nodeClass`<br>`nodeId`<br>`bounds`<br>`backgroundColorHex`<br>`borderColorHex`<br>`borderThickness`<br>`cornerRadius`<br>`visible`<br>`enabled`<br>`hovered`<br>`focused` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formatReport()` | Formats this inspection snapshot into a concise multi-line developer report. | – | formatted style report | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String screenName()` | – | – | – | – |
| `String nodeClass()` | – | – | – | – |
| `String nodeId()` | – | – | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `String backgroundColorHex()` | – | – | – | – |
| `String borderColorHex()` | – | – | – | – |
| `float borderThickness()` | – | – | – | – |
| `float cornerRadius()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |
| `boolean hovered()` | – | – | – | – |
| `boolean focused()` | – | – | – | – |

## `DeviceLogBridge`

```text
final class DeviceLogBridge
```

Geräte-Logbrücke (`#5488`): zerlegt Log-Zeilen von Geräten und Browsern, filtert sie nach Pegel und leitet sie mit Quellkennzeichnung an eine Senke (z. B. die Studio-Konsole) weiter. Erkannte Formate: `logcat` (`MM-DD HH:MM:SS.mmm PID TID L TAG: msg`), iOS-Syslog (`Mon DD HH:MM:SS host prozess[pid] <Level>: msg`) und Browser-Konsole mit vorangestelltem Pegel (`[warn] msg`). Nicht erkannte Zeilen werden unverändert als `Level#INFO` weitergeleitet. Diese Klasse liest nur einen übergebenen `Reader`. Das Starten von `adb logcat`, dem iOS-Syslog oder der Browser-Konsole liegt außerhalb dieser Klasse.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeviceLogBridge(Consumer<String> sink, DeviceLogBridge.Level minLevel)` | Erstellt eine Brücke. | `sink`: Empfänger der formatierten Zeilen, z. B. die Studio-Konsole<br>`minLevel`: niedrigster weitergeleiteter Pegel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeviceLogBridge.Entry parse(DeviceLogBridge.Source source, String line)` | Zerlegt eine Zeile anhand des Formats der Herkunft. | `source`: Herkunft der Zeile<br>`line`: Rohzeile ohne Zeilenende | geparster Eintrag; unerkannte Zeilen werden als `raw`-INFO geliefert | – |
| `boolean accept(DeviceLogBridge.Source source, String line)` | Verarbeitet eine Zeile: parsen, nach Pegel filtern und an die Senke geben. | `source`: Herkunft<br>`line`: Rohzeile | `true`, wenn die Zeile weitergeleitet wurde | – |
| `long pump(DeviceLogBridge.Source source, Reader reader)` | Liest einen Stream zeilenweise bis zum Ende und leitet die Zeilen weiter. | `source`: Herkunft des Streams<br>`reader`: Quelle, z. B. die Ausgabe eines Prozesses; wird nach dem Lesen geschlossen | Anzahl weitergeleiteter Zeilen | `IOException`: bei Lesefehlern |

## `DeviceLogBridge.Entry`

```text
static final record DeviceLogBridge.Entry
```

Eine geparste Log-Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `DeviceLogBridge.Source` | Herkunft |
| `level` | `DeviceLogBridge.Level` | Pegel |
| `tag` | `String` | Tag bzw. Prozessname, `raw` für unerkannte Zeilen |
| `message` | `String` | Nachrichtentext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(DeviceLogBridge.Source source, DeviceLogBridge.Level level, String tag, String message)` | – | `source`<br>`level`<br>`tag`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String render()` | Formatierte Ausgabezeile mit Quellkennzeichnung, z. B. `[logcat] WARN MyTag: text`. | – | Ausgabezeile | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DeviceLogBridge.Source source()` | – | – | – | – |
| `DeviceLogBridge.Level level()` | – | – | – | – |
| `String tag()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `DeviceLogBridge.Level`

```text
static final enum DeviceLogBridge.Level
```

Log-Pegel, aufsteigend nach Schwere.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERBOSE` | Ausführlich. |
| `DEBUG` | Debug. |
| `INFO` | Information. |
| `WARN` | Warnung. |
| `ERROR` | Fehler oder Fatal. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeviceLogBridge.Level[] values()` | – | – | – | – |
| `static DeviceLogBridge.Level valueOf(String name)` | – | `name` | – | – |

## `DeviceLogBridge.Source`

```text
static final enum DeviceLogBridge.Source
```

Herkunft einer Log-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOGCAT` | Android-logcat. |
| `IOS_SYSLOG` | iOS-Syslog. |
| `BROWSER_CONSOLE` | Browser-Konsole. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeviceLogBridge.Source[] values()` | – | – | – | – |
| `static DeviceLogBridge.Source valueOf(String name)` | – | `name` | – | – |
| `String label()` | Kurzkennzeichnung für die Ausgabe. | – | Kennzeichnung wie `logcat` | – |

## `DeviceProfileLibrary`

```text
final class DeviceProfileLibrary
```

Geräteprofil-Bibliothek aus `device-profiles.json` (`#5486`), beim Laden gegen `device-profiles.schema.json` geprüft.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeviceProfileLibrary builtin()` | Lädt die mitgelieferten Profile. | – | Bibliothek | `IllegalStateException`: wenn die Ressource fehlt oder das Schema verletzt |
| `static DeviceProfileLibrary parse(JsonElement document)` | Liest eine Bibliothek aus einem JSON-Dokument. | `document`: Dokument mit `version` und `profiles` | Bibliothek | `IllegalStateException`: bei Schemaverletzung oder doppelten IDs |
| `static JsonObject schema()` | Schema der Profildatei. | – | Schema | – |
| `List<TargetProfile> profiles()` | Alle Profile in Dateireihenfolge. | – | Profile | – |
| `Optional<TargetProfile> find(String id)` | Sucht ein Profil. | `id`: Profil-ID | Profil oder leer | – |

## `DeviceScreenshotService`

```text
final class DeviceScreenshotService
```

Gerätescreenshot per Fernzugriff (`#5586`), der prüfbare Teil ohne Studio-Oberfläche. Ein Aufruf nimmt per `adb -s <serial> exec-out screencap -p` ein PNG auf und legt es unter `<Projekt>/screenshots/` ab. Der Befehlsrunner ist austauschbar, damit Tests ohne Gerät laufen. Die Klasse ist nicht über einen Klick im Studio verdrahtet; das Akzeptanzkriterium der 3-Sekunden-Grenze misst `Capture#withinBudget()` nur für den Aufruf selbst.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUDGET` | `Duration` | – | Zeitbudget für einen Screenshot. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeviceScreenshotService.Capture capture(Path projectRoot, String adb, String serial, DeviceScreenshotService.CommandRunner runner)` | Nimmt einen Screenshot auf und legt ihn im Projekt ab. | `projectRoot`: Projektwurzel; die Datei landet in `screenshots/`<br>`adb`: Pfad oder Name des `adb`-Programms<br>`serial`: Geräteseriennummer, nur `[A-Za-z0-9._:-]`<br>`runner`: Befehlsrunner, z. B. `processRunner()` | Ergebnis mit Dateipfad und Dauer | `IOException`: wenn der Befehl fehlschlägt oder keine PNG-Daten liefert<br>`IllegalArgumentException`: wenn die Seriennummer unzulässige Zeichen enthält |
| `static DeviceScreenshotService.CommandRunner processRunner()` | Befehlsrunner, der echte Prozesse startet und die Standardausgabe einliest. | – | Runner für `capture` | – |

## `DeviceScreenshotService.Capture`

```text
static final record DeviceScreenshotService.Capture
```

Ergebnis einer Aufnahme.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | abgelegte PNG-Datei |
| `elapsedMillis` | `long` | Dauer des Aufrufs in Millisekunden |
| `withinBudget` | `boolean` | ob der Aufruf das Zeitbudget von `BUDGET` eingehalten hat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Capture(Path file, long elapsedMillis, boolean withinBudget)` | – | `file`<br>`elapsedMillis`<br>`withinBudget` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `long elapsedMillis()` | – | – | – | – |
| `boolean withinBudget()` | – | – | – | – |

## `DeviceScreenshotService.CommandRunner`

```text
static interface DeviceScreenshotService.CommandRunner
```

Führt einen Befehl aus und liefert dessen Standardausgabe als Bytes.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] run(List<String> command)` | Führt den Befehl aus. | `command`: Programm und Argumente | Standardausgabe in Rohform | `IOException`: wenn der Befehl nicht ausgeführt werden kann oder fehlschlägt |

## `DiagnosticBundleExporter`

```text
final class DiagnosticBundleExporter
```

Builds and atomically exports structured JSON diagnostic bundles containing engine version, `EngineConfig` summary, recent `EngineLogger.LogEntry` lines, optional `VJavaLinter.LintReport` issues, and custom key-value metrics.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_LOG_ENTRIES` | `int` | `200` | Default maximum number of recent log lines included in exported diagnostic bundles. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiagnosticBundleExporter()` | Creates a `DiagnosticBundleExporter` retaining up to `DEFAULT_MAX_LOG_ENTRIES` log entries. | – | – |
| `DiagnosticBundleExporter(int maxLogEntries)` | Creates a `DiagnosticBundleExporter` with a configurable log entry cap. | `maxLogEntries`: maximum number of recent `EngineLogger.LogEntry` lines to include (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DiagnosticBundleExporter.DiagnosticReport buildReport(EngineAPI api, VJavaLinter.LintReport optionalLintReport, Map<String, Object> extraMetrics)` | Builds an in-memory `DiagnosticReport` from `api`, optional `optionalLintReport`, and optional `extraMetrics`. | `api`: engine API facade (must not be `null`)<br>`optionalLintReport`: optional project lint report (may be `null`)<br>`extraMetrics`: optional custom key-value metrics map (may be `null`) | immutable `DiagnosticReport` | – |
| `String toJson(DiagnosticBundleExporter.DiagnosticReport report)` | Serializes a `DiagnosticReport` into formatted JSON. | `report`: diagnostic report to serialize (must not be `null`) | pretty-printed JSON string | – |
| `Path export(Path targetFile, EngineAPI api, VJavaLinter.LintReport optionalLintReport, Map<String, Object> extraMetrics)` | Builds and atomically writes a diagnostic JSON bundle to `targetFile`, creating parent directories as needed. | `targetFile`: destination JSON file path (must not be `null`)<br>`api`: engine API facade (must not be `null`)<br>`optionalLintReport`: optional project lint report (may be `null`)<br>`extraMetrics`: optional custom key-value metrics (may be `null`) | normalized absolute path of the exported diagnostic file | `IOException`: if directory creation, serialization, or atomic file move fails |
| `Path exportZipBundle(Path outputZip, EngineAPI api, VJavaLinter.LintReport optionalLintReport, VJavaAst.ProjectAst optionalAst, Map<String, Object> extraMetrics)` | Atomically writes a multi-file bug-report ZIP bundle containing `diagnostic-report.json`, `logs.txt`, `lint-report.json`, `ast-summary.json`, and `system-info.txt`. | `outputZip`: destination ZIP archive path<br>`api`: engine API facade<br>`optionalLintReport`: optional lint report (nullable)<br>`optionalAst`: optional parsed project AST (nullable)<br>`extraMetrics`: optional extra diagnostic metrics (nullable) | normalized absolute path to written ZIP file | `IOException`: if ZIP assembly or atomic write fails |
| `int getMaxLogEntries()` | Returns the configured maximum number of recent log lines included per bundle. | – | max log entries | – |

## `DiagnosticBundleExporter.ConfigSummary`

```text
static final record DiagnosticBundleExporter.ConfigSummary
```

Immutable summary of `EngineConfig` fields included in a diagnostic report.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `engineMode` | `String` | execution mode name |
| `renderModeName` | `String` | active render backend mode (`"2D"` or `"3D"`) |
| `projectDir` | `String` | configured project directory string |
| `logicalWidth` | `int` | logical canvas width |
| `logicalHeight` | `int` | logical canvas height |
| `vsync` | `boolean` | whether VSync is enabled |
| `targetFps` | `int` | target FPS cap |
| `smokeTest` | `boolean` | whether smoke-test mode is enabled |
| `headless` | `boolean` | whether headless mode is enabled |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConfigSummary(String engineMode, String renderModeName, String projectDir, int logicalWidth, int logicalHeight, boolean vsync, int targetFps, boolean smokeTest, boolean headless)` | – | `engineMode`<br>`renderModeName`<br>`projectDir`<br>`logicalWidth`<br>`logicalHeight`<br>`vsync`<br>`targetFps`<br>`smokeTest`<br>`headless` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String engineMode()` | – | – | – | – |
| `String renderModeName()` | – | – | – | – |
| `String projectDir()` | – | – | – | – |
| `int logicalWidth()` | – | – | – | – |
| `int logicalHeight()` | – | – | – | – |
| `boolean vsync()` | – | – | – | – |
| `int targetFps()` | – | – | – | – |
| `boolean smokeTest()` | – | – | – | – |
| `boolean headless()` | – | – | – | – |

## `DiagnosticBundleExporter.DiagnosticReport`

```text
static final record DiagnosticBundleExporter.DiagnosticReport
```

Immutable structured diagnostic bundle payload serialized to JSON.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exportedAt` | `String` | UTC ISO-8601 timestamp when the bundle was generated |
| `engineVersion` | `String` | KAGAYAKI engine version string |
| `renderBackend` | `String` | active render backend identifier |
| `config` | `DiagnosticBundleExporter.ConfigSummary` | optional `EngineConfig` summary |
| `recentLogLines` | `List<String>` | immutable list of formatted recent log lines |
| `lintReport` | `DiagnosticBundleExporter.LintSummary` | optional lint issue summary (`null` if not supplied) |
| `metrics` | `Map<String, Object>` | immutable sorted map of custom diagnostic metrics |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiagnosticReport(String exportedAt, String engineVersion, String renderBackend, DiagnosticBundleExporter.ConfigSummary config, List<String> recentLogLines, DiagnosticBundleExporter.LintSummary lintReport, Map<String, Object> metrics)` | Validates required fields and defensively copies log and metric collections. | `exportedAt`<br>`engineVersion`<br>`renderBackend`<br>`config`<br>`recentLogLines`<br>`lintReport`<br>`metrics` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String exportedAt()` | – | – | – | – |
| `String engineVersion()` | – | – | – | – |
| `String renderBackend()` | – | – | – | – |
| `DiagnosticBundleExporter.ConfigSummary config()` | – | – | – | – |
| `List<String> recentLogLines()` | – | – | – | – |
| `DiagnosticBundleExporter.LintSummary lintReport()` | – | – | – | – |
| `Map<String, Object> metrics()` | – | – | – | – |

## `DiagnosticBundleExporter.LintIssueSummary`

```text
static final record DiagnosticBundleExporter.LintIssueSummary
```

Immutable summary of a single `VJavaLinter.LintIssue`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `severity` | `String` | severity name (`"ERROR"` or `"WARNING"`) |
| `code` | `String` | stable diagnostic code |
| `message` | `String` | human-readable message |
| `sourceFile` | `String` | project-relative source file path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LintIssueSummary(String severity, String code, String message, String sourceFile, int lineNumber)` | – | `severity`<br>`code`<br>`message`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String severity()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `DiagnosticBundleExporter.LintSummary`

```text
static final record DiagnosticBundleExporter.LintSummary
```

Immutable summary of an optional `VJavaLinter.LintReport`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `clean` | `boolean` | `true` when zero errors and zero warnings were reported |
| `hasErrors` | `boolean` | `true` when at least one error was reported |
| `errorCount` | `int` | total number of errors |
| `warningCount` | `int` | total number of warnings |
| `issues` | `List<DiagnosticBundleExporter.LintIssueSummary>` | immutable list of summarized lint issues |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LintSummary(boolean clean, boolean hasErrors, int errorCount, int warningCount, List<DiagnosticBundleExporter.LintIssueSummary> issues)` | Normalizes null issue lists to an empty immutable list. | `clean`<br>`hasErrors`<br>`errorCount`<br>`warningCount`<br>`issues` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean clean()` | – | – | – | – |
| `boolean hasErrors()` | – | – | – | – |
| `int errorCount()` | – | – | – | – |
| `int warningCount()` | – | – | – | – |
| `List<DiagnosticBundleExporter.LintIssueSummary> issues()` | – | – | – | – |

## `DiagnosticCatalog`

```text
final class DiagnosticCatalog
```

Katalog der stabilen Diagnosecodes `VJ0001`… des VJava-Werkzeugs. Jeder Lint-Code des `VJavaLinter` (und des Audio-Graph-Analysators) besitzt einen Eintrag mit Erklärung, Beispiel und Lösung. Codes werden nie umnummeriert; neue Lint-Codes erhalten die nächste freie Nummer. Aufruf über die Kommandozeile: `--explain VJ0042` oder `--list`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DiagnosticCatalog.Entry> entries()` | Liefert alle Einträge sortiert nach Diagnosecode. | – | unveränderliche Liste | – |
| `static Optional<DiagnosticCatalog.Entry> byCode(String code)` | Sucht einen Eintrag über den Diagnosecode, etwa `VJ0042`. | `code`: Diagnosecode (ohne Groß-/Kleinschreibung) | Eintrag oder leer | – |
| `static Optional<DiagnosticCatalog.Entry> byLintCode(String lintCode)` | Sucht einen Eintrag über den internen Lint-Code, etwa `UNUSED_CHARACTER`. | `lintCode`: interner Lint-Code | Eintrag oder leer | – |
| `static String ruleIdFor(String lintCode)` | Liefert die Regelkennung für einen Lint-Code. Alle `UNUSED_*`-Codes gehören zur Regel `unused`. | `lintCode`: interner Lint-Code | Regelkennung in Kleinschreibung mit Bindestrichen | – |
| `static String explain(DiagnosticCatalog.Entry entry)` | Formatiert die Erklärung eines Codes für die Konsole. | `entry`: Katalogeintrag | mehrzeiliger Text mit Erklärung, Beispiel und Lösung | – |
| `static int runCli(String[] args, PrintStream out, PrintStream err)` | Kommandozeile: `--explain <Code>` erklärt einen Code, `--list` listet alle Codes. | `args`: Argumente<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exitcode: 0 bei Erfolg, 1 bei unbekanntem Code, 2 bei falschem Aufruf | – |

## `DiagnosticCatalog.Entry`

```text
static final record DiagnosticCatalog.Entry
```

Ein Katalogeintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | stabiler Diagnosecode, etwa `VJ0042` |
| `lintCode` | `String` | interner Lint-Code, etwa `UNUSED_CHARACTER` |
| `ruleId` | `String` | Regelkennung für Konfiguration und Unterdrückung |
| `title` | `String` | kurzer Titel |
| `explanation` | `String` | Erklärung des Problems |
| `example` | `String` | Beispiel, das das Problem zeigt |
| `solution` | `String` | Lösung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String code, String lintCode, String ruleId, String title, String explanation, String example, String solution)` | Prüft, dass alle Felder gesetzt sind. | `code`<br>`lintCode`<br>`ruleId`<br>`title`<br>`explanation`<br>`example`<br>`solution` | `NullPointerException`: bei fehlenden Feldern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String lintCode()` | – | – | – | – |
| `String ruleId()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String explanation()` | – | – | – | – |
| `String example()` | – | – | – | – |
| `String solution()` | – | – | – | – |

## `DiagnosticRenderer`

```text
final class DiagnosticRenderer
```

Rendert `VJavaDiagnostic`s als Terminal-Text im Stil von `rustc`: Kopfzeile, Code-Ausschnitt, Unterstreichung (`^`) bei einzeiligen Spannen, Randmarkierung (`/` und `|`) bei mehrzeiligen Spannen sowie `= note:`- und `= help:`-Zeilen. Farben sind optional über ANSI-Sequenzen; ohne Farbe ist die Ausgabe reiner Text.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String render(VJavaDiagnostic diagnostic, List<String> lines, boolean color)` | Rendert eine Diagnose. | `diagnostic`: Diagnose<br>`lines`: Zeilen der Quelldatei; Zeile 1 ist der erste Eintrag, fehlende Zeilen erscheinen leer<br>`color`: `true` für ANSI-Farben | mehrzeiliger Text mit abschließendem Zeilenumbruch | – |
| `static String renderAll(List<VJavaDiagnostic> diagnostics, Function<String, List<String>> sourceLoader, boolean color)` | Rendert mehrere Diagnosen mit einer Zusammenfassung am Ende. | `diagnostics`: Diagnosen in Ausgabereihenfolge<br>`sourceLoader`: liefert die Zeilen einer Datei (projektrelativer Pfad)<br>`color`: `true` für ANSI-Farben | vollständiger Text inklusive Zusammenfassung | – |

## `DialogDraftPanel`

```text
final class DialogDraftPanel extends UiNode
```

Studio-Panel des Dialog-Entwurfsassistenten (`#6036`): zeigt einen Vorschlag als Diff; die Datei ändert sich erst durch den Knopf „Übernehmen“.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogDraftPanel()` | Erzeugt ein leeres Panel. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void show(List<DialogDraftProposal> newProposals)` | Zeigt neue Vorschläge an. | `newProposals`: Vorschläge | – | – |
| `List<String> diffRows()` | Angezeigte Diff-Zeilen. | – | Zeilen im Klartext | – |
| `TextButton acceptButton()` | Knopf „Übernehmen“. | – | Knopf | – |
| `TextButton rejectButton()` | Knopf „Verwerfen“ (zeigt den nächsten Vorschlag). | – | Knopf | – |
| `String status()` | Rückmeldung nach dem letzten Knopfdruck. | – | Text, eventuell leer | – |

## `DialogPacingLinter`

```text
final class DialogPacingLinter
```

Optional dialog mood and pacing linter analyzing uninterrupted monologue runs without player interaction (`menu`, `input`) or scene switches (`#0169`). Emits advisory `VJavaLinter.Severity#INFO` hints starting at `{@value #DEFAULT_MAX_MONOLOGUE_SENTENCES}` uninterrupted sentences.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_MONOLOGUE_SENTENCES` | `int` | `15` | Default sentence threshold before emitting an advisory pacing hint (`#0169`). |
| `ISSUE_CODE_LONG_MONOLOGUE` | `String` | `"PACING_LONG_MONOLOGUE"` | Machine-readable diagnostic code emitted for overly long uninterrupted monologues. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaLinter.LintIssue> analyze(VJavaAst.ProjectAst project)` | Analyzes `project` using `DEFAULT_MAX_MONOLOGUE_SENTENCES` (`15`). | `project`: parsed project AST (must not be `null`) | immutable list of `VJavaLinter.Severity#INFO` pacing diagnostics | – |
| `static List<VJavaLinter.LintIssue> analyze(VJavaAst.ProjectAst project, int maxMonologueSentences)` | Analyzes `project` using an explicit `maxMonologueSentences` threshold. | `project`: parsed project AST (must not be `null`)<br>`maxMonologueSentences`: sentence count at or above which an `INFO` hint appears (`>= 1`) | immutable list of `VJavaLinter.Severity#INFO` pacing diagnostics | – |
| `static DialogPacingLinter.PacingMetrics analyzeMetrics(VJavaAst.ProjectAst project)` | Computes aggregate pacing telemetry across all labels in `project`. | `project`: parsed project AST (must not be `null`) | immutable `PacingMetrics` summary | – |
| `static DialogPacingLinter.PacingMetrics analyzeMetrics(VJavaAst.ProjectAst project, int maxMonologueSentences)` | Computes aggregate pacing telemetry across all labels using an explicit threshold. | `project`: parsed project AST (must not be `null`)<br>`maxMonologueSentences`: threshold applied for flagging labels | immutable `PacingMetrics` summary | – |
| `static int countSentences(String text)` | Counts sentence units inside a single dialogue line using terminal sentence punctuation (`.`, `!`, `?`), returning at least `1` when text is non-blank. | `text`: raw dialogue text | estimated sentence count (`>= 0`) | – |

## `DialogPacingLinter.PacingMetrics`

```text
static final record DialogPacingLinter.PacingMetrics
```

Summary pacing metrics collected across a project.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `longestMonologueSentences` | `int` | maximum consecutive sentences without choice or scene change |
| `totalSayStatements` | `int` | total dialogue lines scanned |
| `totalInteractiveMenus` | `int` | total choice menus encountered |
| `flaggedLabels` | `Set<String>` | label names exceeding the pacing threshold |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PacingMetrics(int longestMonologueSentences, int totalSayStatements, int totalInteractiveMenus, Set<String> flaggedLabels)` | Enforces defensive set copy. | `longestMonologueSentences`<br>`totalSayStatements`<br>`totalInteractiveMenus`<br>`flaggedLabels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int longestMonologueSentences()` | – | – | – | – |
| `int totalSayStatements()` | – | – | – | – |
| `int totalInteractiveMenus()` | – | – | – | – |
| `Set<String> flaggedLabels()` | – | – | – | – |

## `DialogScriptGitDiffService`

```text
final class DialogScriptGitDiffService
```

Computes dialogue- and choice-focused diffs of `.vjava` story scripts against Git `HEAD` for paginated Story-Review views in Studio (`#0128`). Unchanged labels are strictly excluded from emitted diff reports.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogScriptGitDiffService()` | Creates a `DialogScriptGitDiffService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DialogScriptGitDiffService.ScriptDiffReport diffAgainstGitHead(Path projectRoot)` | Compares all working-tree `**``/*.vjava` files under `projectRoot` against Git `HEAD` and returns only labels whose dialogue lines or choices changed. | `projectRoot`: Git repository / KAGAYAKI project root (must not be `null`) | paginated `ScriptDiffReport` | `IOException`: if directory traversal fails |
| `DialogScriptGitDiffService.ScriptDiffReport diffSources(String relativePath, String headSource, String workingSource)` | Compares an older `HEAD` script source string against a newer working script source string without requiring disk or Git I/O, omitting all unchanged labels. | `relativePath`: display source file path<br>`headSource`: baseline script text from Git `HEAD` (nullable/empty if new file)<br>`workingSource`: current working-tree script text (nullable/empty if deleted file) | `ScriptDiffReport` containing exclusively changed labels | – |

## `DialogScriptGitDiffService.ChangeKind`

```text
static final enum DialogScriptGitDiffService.ChangeKind
```

Granular change classification for a label or dialogue/choice entry.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADDED` | Label or entry exists in working tree but not in Git `HEAD`. |
| `REMOVED` | Label or entry existed in Git `HEAD` but was removed. |
| `MODIFIED` | Label or dialogue entry exists in both versions with modified content. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogScriptGitDiffService.ChangeKind[] values()` | – | – | – | – |
| `static DialogScriptGitDiffService.ChangeKind valueOf(String name)` | – | `name` | – | – |

## `DialogScriptGitDiffService.LabelDiff`

```text
static final record DialogScriptGitDiffService.LabelDiff
```

Aggregated dialogue and choice delta for one modified/added/removed label.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `labelName` | `String` | script label name |
| `sourceFile` | `String` | project-relative `.vjava` path |
| `kind` | `DialogScriptGitDiffService.ChangeKind` | overall label change classification |
| `lineDiffs` | `List<DialogScriptGitDiffService.LineDiff>` | changed dialogue lines within this label |
| `addedChoices` | `List<String>` | menu choices present in working script but absent in `HEAD` |
| `removedChoices` | `List<String>` | menu choices present in `HEAD` but absent in working script |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelDiff(String labelName, String sourceFile, DialogScriptGitDiffService.ChangeKind kind, List<DialogScriptGitDiffService.LineDiff> lineDiffs, List<String> addedChoices, List<String> removedChoices)` | Normalizes null collections to immutable empty lists. | `labelName`<br>`sourceFile`<br>`kind`<br>`lineDiffs`<br>`addedChoices`<br>`removedChoices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String labelName()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `DialogScriptGitDiffService.ChangeKind kind()` | – | – | – | – |
| `List<DialogScriptGitDiffService.LineDiff> lineDiffs()` | – | – | – | – |
| `List<String> addedChoices()` | – | – | – | – |
| `List<String> removedChoices()` | – | – | – | – |

## `DialogScriptGitDiffService.LineDiff`

```text
static final record DialogScriptGitDiffService.LineDiff
```

Difference on a single dialogue line within a changed label.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineNumber` | `int` | 1-based line number in the working (or `HEAD` if removed) script |
| `kind` | `DialogScriptGitDiffService.ChangeKind` | line change kind |
| `beforeLine` | `String` | previous dialogue line text (empty when added) |
| `afterLine` | `String` | new dialogue line text (empty when removed) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LineDiff(int lineNumber, DialogScriptGitDiffService.ChangeKind kind, String beforeLine, String afterLine)` | Normalizes optional strings. | `lineNumber`<br>`kind`<br>`beforeLine`<br>`afterLine` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int lineNumber()` | – | – | – | – |
| `DialogScriptGitDiffService.ChangeKind kind()` | – | – | – | – |
| `String beforeLine()` | – | – | – | – |
| `String afterLine()` | – | – | – | – |

## `DialogScriptGitDiffService.ScriptDiffReport`

```text
static final record DialogScriptGitDiffService.ScriptDiffReport
```

Story-review diff report listing exclusively changed labels with paging helpers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `changedLabels` | `List<DialogScriptGitDiffService.LabelDiff>` | ordered list of changed, added, or removed labels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptDiffReport(List<DialogScriptGitDiffService.LabelDiff> changedLabels)` | Copies changed label list defensively. | `changedLabels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<DialogScriptGitDiffService.LabelDiff> page(int pageIndex, int pageSize)` | Returns a single page slice of changed labels for paginated Studio reviews. | `pageIndex`: zero-based page index<br>`pageSize`: maximum labels per page (`> 0`) | immutable sublist of `LabelDiff` entries for the requested page | – |
| `int totalPages(int pageSize)` | Computes total page count for `pageSize`. | `pageSize`: labels per page (`> 0`) | number of pages (`>= 0`) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<DialogScriptGitDiffService.LabelDiff> changedLabels()` | – | – | – | – |

## `DialogTreeMonteCarlo`

```text
final class DialogTreeMonteCarlo
```

Simuliert gewichtete Spieldurchläufe eines Dialogbaums und zählt die erreichten Endings (`#1378`). Ein Durchlauf wählt in jedem `Step` zufällig eine `Option` nach Gewicht, wendet deren Zustandsänderungen an und prüft danach die Endings in Reihenfolge. Das erste Ending, dessen Bedingung zutrifft, wird gezählt. Endings ohne Treffer erzeugen eine Balance-Warnung. Der Zufall ist seed-basiert und daher reproduzierbar.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_RUNS` | `int` | `10000` | Standardanzahl an Durchläufen aus `#1378`. |
| `NO_ENDING` | `String` | `"(kein Ending)"` | Schlüssel im Ergebnis für Durchläufe, die kein Ending erreichen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogTreeMonteCarlo.Report simulate(List<DialogTreeMonteCarlo.Step> steps, List<DialogTreeMonteCarlo.Ending> endings, int runs, long seed)` | Simuliert den Dialogbaum. | `steps`: Entscheidungspunkte in Reihenfolge<br>`endings`: mögliche Endings in Prioritätsreihenfolge<br>`runs`: Anzahl der Durchläufe<br>`seed`: Zufallsseed | Trefferkarte und Warnungen | – |

## `DialogTreeMonteCarlo.Ending`

```text
static final record DialogTreeMonteCarlo.Ending
```

Ende des Dialogs mit Bedingung über den Endzustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Kennung des Endings |
| `condition` | `Predicate<Map<String, Integer>>` | Bedingung über die Zustandsvariablen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ending(String id, Predicate<Map<String, Integer>> condition)` | – | `id`<br>`condition` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `Predicate<Map<String, Integer>> condition()` | – | – | – | – |

## `DialogTreeMonteCarlo.Option`

```text
static final record DialogTreeMonteCarlo.Option
```

Wahlmöglichkeit mit Gewicht und Zustandsänderungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `weight` | `double` | relatives Gewicht, muss größer als 0 sein |
| `effect` | `Map<String, Integer>` | Zustandsvariable auf Zuwachs (kann leer sein) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Option(double weight, Map<String, Integer> effect)` | Macht die Wirkung unveränderlich. | `weight`<br>`effect` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double weight()` | – | – | – | – |
| `Map<String, Integer> effect()` | – | – | – | – |

## `DialogTreeMonteCarlo.Report`

```text
static final record DialogTreeMonteCarlo.Report
```

Ergebnis einer Simulation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `runs` | `int` | Anzahl der Durchläufe |
| `hits` | `Map<String, Integer>` | Trefferzahl je Ending in der Reihenfolge der Eingabe, zuletzt `NO_ENDING` |
| `warnings` | `List<String>` | Balance-Warnungen für Endings ohne Treffer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int runs, Map<String, Integer> hits, List<String> warnings)` | Macht Trefferkarte und Warnungen unveränderlich. | `runs`<br>`hits`<br>`warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int runs()` | – | – | – | – |
| `Map<String, Integer> hits()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `DialogTreeMonteCarlo.Step`

```text
static final record DialogTreeMonteCarlo.Step
```

Entscheidungspunkt mit mindestens einer Option.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `options` | `List<DialogTreeMonteCarlo.Option>` | Optionen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(List<DialogTreeMonteCarlo.Option> options)` | Macht die Optionsliste unveränderlich und prüft, dass sie nicht leer ist. | `options` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<DialogTreeMonteCarlo.Option> options()` | – | – | – | – |

## `DocSandboxRunner`

```text
final class DocSandboxRunner
```

Doku-Sandbox-Runner für eingebettete vJava-Beispiele (`#3239`). Jeder `vjava`-Block aus den Markdown-Dateien unter `docs` wird mit `VJavaParser` übersetzt. Fragmente (mit `<!-- verify: skip -->` markiert) werden wie im Referenzgenerator in ein `label`-Gerüst gelegt, falls der Block ohne Gerüst nicht übersetzbar ist. Die Ausgabe ist der SHA-256 der kanonischen Darstellung von `de.swfdtf.parser.VJavaAst.ScriptFileAst`; sie ist deterministisch, weil der Parser keine Zufallswerte und keine Zeitstempel verwendet. Der lokale Worker `startWorker()` hört nur auf die Loopback-Adresse und nimmt Snippets als `POST /run` entgegen. Er ist keine Netzwerkdienst-Schnittstelle: Eingaben sind nicht vertrauenswürdig, es gibt ein Größenlimit von `{@value #MAX_BODY_BYTES}` Byte, und Antworten enthalten nur Digest oder Fehlermeldung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BODY_BYTES` | `int` | `1048576` | Größenlimit für einen eingehenden Snippet-Body in Byte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DocSandboxRunner.Outcome> runAll(Path docsDir)` | Führt alle `vjava`-Blöcke der Markdown-Dateien in `docsDir` und ihren Unterordnern aus. | `docsDir`: Dokumentationsordner | Ergebnisse in Dateireihenfolge und Blockreihenfolge | `IOException`: bei Lesefehlern |
| `static List<DocSandboxRunner.Block> vjavaBlocks(Path docsDir)` | Sammelt alle `vjava`-Blöcke der Markdown-Dateien in `docsDir` mit Unterordnern. Die Einrückung des Zauns wird je Zeile abgezogen, wie es CommonMark vorsieht; so stehen Blöcke in Listen korrekt am Zeilenanfang. | `docsDir`: Dokumentationsordner | Blöcke in Dateireihenfolge und Blockreihenfolge | `IOException`: bei Lesefehlern |
| `static DocSandboxRunner.Outcome run(String location, String source)` | Übersetzt ein einzelnes Snippet und liefert den Digest oder die Fehlermeldung. | `location`: Herkunft für die Ausgabe<br>`source`: vJava-Quelltext | Ergebnis, nie `null` | – |
| `static HttpServer startWorker()` | Startet den lokalen Worker auf `127.0.0.1` mit zufälligem freien Port. | – | laufender Server; Aufrufer ruft `HttpServer#stop(int)` | `IOException`: wenn der Port nicht gebunden werden kann |

## `DocSandboxRunner.Block`

```text
static final record DocSandboxRunner.Block
```

Ein vJava-Block aus der Dokumentation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `location` | `String` | Herkunft, z. B. `sprachreferenz.md:42` |
| `source` | `String` | Quelltext ohne Zaun-Einrückung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Block(String location, String source)` | – | `location`<br>`source` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String location()` | – | – | – | – |
| `String source()` | – | – | – | – |

## `DocSandboxRunner.Outcome`

```text
static final record DocSandboxRunner.Outcome
```

Ergebnis eines Snippet-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `location` | `String` | Herkunft, z. B. `sprachreferenz.md:42` |
| `digest` | `String` | SHA-256 der kanonischen Ausgabe, `null` bei Fehler |
| `error` | `String` | Fehlermeldung, `null` bei Erfolg |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Outcome(String location, String digest, String error)` | – | `location`<br>`digest`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String location()` | – | – | – | – |
| `String digest()` | – | – | – | – |
| `String error()` | – | – | – | – |

## `DocSnippetVerifier`

```text
final class DocSnippetVerifier
```

Prüft die Codeblöcke der Dokumentation gegen die aktuelle Engine-API (#3240). `` ```java ``-Blöcke werden mit dem JDK-Compiler gegen den Laufzeit-Klassenpfad übersetzt; Imports stehen oben, der restliche Inhalt wird in eine Klasse gelegt. `` ```vjava ``-Blöcke laufen durch den `VJavaLinter`. Ein Block, dem unmittelbar eine Zeile `<!-- verify: skip ... -->` vorausgeht, ist ein bewusst unvollständiges Fragment und wird nicht geprüft; die Anzahl wird ausgegeben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SKIP_MARKER` | `String` | `"<!-- verify: skip"` | Markierung, die einen Block als nicht prüfbares Fragment kennzeichnet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DocSnippetVerifier.Snippet> extract(Path markdown)` | Extrahiert alle `java`- und `vjava`-Blöcke einer Markdown-Datei. | `markdown`: Datei | Blöcke, auch übersprungene (ohne Marker-Auswertung hier, siehe `verifyAll(Path)`) | `IOException`: bei Lesefehlern |
| `static DocSnippetVerifier.Result verifyAll(Path docsDir)` | Prüft alle `.md`-Dateien in `docsDir` und seinen Unterordnern. | `docsDir`: Dokumentationsordner | Ergebnis mit Fehlschlägen | `IOException`: bei Lese- oder Schreibfehlern im Arbeitsverzeichnis |
| `static void main(String[] args)` | Einstieg für Gradle (`verifyDocSnippets`). Beendet den Prozess mit 1 bei Fehlschlägen. | `args`: optional: Dokumentationsordner (Standard: `docs`) | – | `IOException`: bei Lesefehlern |

## `DocSnippetVerifier.Failure`

```text
static final record DocSnippetVerifier.Failure
```

Ein fehlgeschlagener Block mit Diagnose.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `snippet` | `DocSnippetVerifier.Snippet` | betroffener Block |
| `message` | `String` | Fehlermeldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Failure(DocSnippetVerifier.Snippet snippet, String message)` | – | `snippet`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DocSnippetVerifier.Snippet snippet()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `DocSnippetVerifier.Result`

```text
static final record DocSnippetVerifier.Result
```

Ergebnis eines Laufs über alle Markdown-Dateien.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `checked` | `int` | Anzahl geprüfter Blöcke |
| `skipped` | `int` | Anzahl als Fragment übersprungener Blöcke |
| `failures` | `List<DocSnippetVerifier.Failure>` | fehlgeschlagene Blöcke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int checked, int skipped, List<DocSnippetVerifier.Failure> failures)` | – | `checked`<br>`skipped`<br>`failures` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int checked()` | – | – | – | – |
| `int skipped()` | – | – | – | – |
| `List<DocSnippetVerifier.Failure> failures()` | – | – | – | – |

## `DocSnippetVerifier.Snippet`

```text
static final record DocSnippetVerifier.Snippet
```

Ein extrahierter Codeblock.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Markdown-Datei |
| `line` | `int` | Zeilennummer der öffnenden Zeile |
| `lang` | `String` | Sprache (`java` oder `vjava`) |
| `code` | `String` | Blockinhalt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snippet(Path file, int line, String lang, String code)` | – | `file`<br>`line`<br>`lang`<br>`code` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String lang()` | – | – | – | – |
| `String code()` | – | – | – | – |

## `DocTestRunner`

```text
final class DocTestRunner
```

Führt die Code-Blöcke (`` ```vjava ``) in `///`-Dokumentationskommentaren als Tests aus (`#5364`). Jedes Beispiel wird mit dem echten Parser, Typprüfer und Interpreter der Kernsprache als Funktionsrumpf im Modul seiner Datei übersetzt und ausgeführt; es sieht also alle Deklarationen dieser Datei. Eine Zeile `ausdruck // => wert` prüft zusätzlich die Textdarstellung des Ergebnisses. Fehler werden mit Datei und Zeilennummer im Original gemeldet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DocTestRunner.Example> extract(Path file, String source)` | Sammelt die Beispiele eines Quelltexts. | `file`: Quelldatei<br>`source`: Quelltext | Beispiele in Dokumentreihenfolge | – |
| `static DocTestRunner.Report run(Path root)` | Führt alle Beispiele aller `.vjava`-Dateien aus. | `root`: Datei oder Verzeichnis (rekursiv) | Ergebnis | `IOException`: bei Lesefehlern |
| `static void main(String[] args)` | Kommandozeileneinstieg: `DocTestRunner <datei\|verzeichnis>`. | `args`: Argumente | – | `IOException`: bei Lesefehlern |

## `DocTestRunner.Example`

```text
static final record DocTestRunner.Example
```

Ein Beispiel aus einem Doc-Kommentar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Quelldatei |
| `fenceLine` | `int` | 1-basierte Zeile des öffnenden Zauns |
| `lines` | `List<String>` | Code-Zeilen (Zeile `i` steht in der Datei bei `fenceLine + 1 + i`) |
| `closed` | `boolean` | ob der Zaun geschlossen wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Example(Path file, int fenceLine, List<String> lines, boolean closed)` | Kopiert die Zeilen. | `file`<br>`fenceLine`<br>`lines`<br>`closed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int fenceLine()` | – | – | – | – |
| `List<String> lines()` | – | – | – | – |
| `boolean closed()` | – | – | – | – |

## `DocTestRunner.Failure`

```text
static final record DocTestRunner.Failure
```

Ein fehlgeschlagenes Beispiel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Quelldatei |
| `line` | `int` | 1-basierte Zeile des Fehlers |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Failure(Path file, int line, String message)` | – | `file`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `DocTestRunner.Report`

```text
static final record DocTestRunner.Report
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `examples` | `int` | Anzahl der gefundenen Beispiele |
| `failures` | `List<DocTestRunner.Failure>` | Fehlschläge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int examples, List<DocTestRunner.Failure> failures)` | Kopiert die Liste. | `examples`<br>`failures` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Liefert, ob alle Beispiele bestanden haben. | – | `true` ohne Fehlschlag | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int examples()` | – | – | – | – |
| `List<DocTestRunner.Failure> failures()` | – | – | – | – |

## `DrawCallInspector`

```text
final class DrawCallInspector
```

Draw-Call-Inspektor eines Einzel-Frames (`#1321`): listet die Draw-Calls mit gebundenem Ziel und Zustand und hebt den gewählten im Vorschau-Framebuffer hervor. Die Nummern beginnen bei 1. Zur Hervorhebung wird der Frame neu eingereicht, abgedunkelt und genau die Geometrie des gewählten Draws unter seinem Viewport und Scissor in Magenta darübergezeichnet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DIM` | `float` | `0.25` | Anteil, auf den der übrige Frame abgedunkelt wird. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DrawCallInspector(RenderDevice device, RenderCommandBuffer frame, RenderTarget target)` | Erzeugt den Inspektor. | `device`: Backend<br>`frame`: aufgezeichnete Befehle des Frames<br>`target`: Vorschau-Framebuffer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<DrawCallInspector.Draw> draws()` | Liefert die Draw-Calls in Reihenfolge. | – | Liste | – |
| `void renderFrame()` | Rendert den Frame unverändert in das Ziel. | – | – | – |
| `void highlight(int number)` | Hebt einen Draw-Call hervor. | `number`: Nummer ab 1 | – | `IllegalArgumentException`: bei unbekannter Nummer |

## `DrawCallInspector.Draw`

```text
static final record DrawCallInspector.Draw
```

Ein Draw-Call.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `number` | `int` | Nummer ab 1 |
| `triangles` | `int` | Anzahl Dreiecke |
| `blend` | `RenderBlendMode` | aktiver Mischmodus |
| `viewport` | `RenderCommandBuffer.Viewport` | aktiver Viewport oder `null` |
| `scissor` | `RenderCommandBuffer.Scissor` | aktiver Scissor oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Draw(int number, int triangles, RenderBlendMode blend, RenderCommandBuffer.Viewport viewport, RenderCommandBuffer.Scissor scissor)` | – | `number`<br>`triangles`<br>`blend`<br>`viewport`<br>`scissor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int number()` | – | – | – | – |
| `int triangles()` | – | – | – | – |
| `RenderBlendMode blend()` | – | – | – | – |
| `RenderCommandBuffer.Viewport viewport()` | – | – | – | – |
| `RenderCommandBuffer.Scissor scissor()` | – | – | – | – |

## `DslFuzzer`

```text
final class DslFuzzer
```

Coverage-gestütztes Fuzzing-Harness für `VJavaLexer`, `VJavaParser` und `ConditionEvaluator` (`#3223`). Arbeitet wie ein LibFuzzer-Lauf in reinem Java (ohne Jazzer): Mutatoren (Bit-Flips, Einfügen/Löschen, Wörterbuch-Token, Zeilen-Duplikate, Splicing mit anderen Korpus-Einträgen) erzeugen Eingaben; jede Ausführung liefert über eine `FeatureSink` Abdeckungsmerkmale; Eingaben mit neuen Merkmalen wandern in den Korpus. Als Abdeckungssignal dienen statt Bytecode-Kanten Verhaltensmerkmale des Zielcodes (Token-Typ-Bigramme und Längenklassen, AST-Knotenarten und deren Bigramme, Ergebnistypen sowie normalisierte Fehlerpfade — je Fehlermeldungs-Schablone ein eigener Zweig). Erwartete, dokumentierte Ausnahmen gelten als behandelt; jede andere Ausnahme, jeder `Error` (z. B. `StackOverflowError`, `OutOfMemoryError`) und jede Überschreitung des Zeitlimits je Eingabe ist ein `Finding`, dessen Eingabe per Delta-Debugging minimiert wird. Der Korpus wird am Ende auf eine minimale merkmalserhaltende Teilmenge reduziert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_INPUT_LENGTH` | `int` | `4096` | Höchstlänge einer generierten Eingabe in Zeichen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DslFuzzer.FuzzTarget> defaultTargets()` | Standardziele: Lexer, Parser (inklusive Makro-Vorverarbeitung) und Bedingungs-Auswerter. | – | Ziele | – |
| `static DslFuzzer.Report fuzz(DslFuzzer.FuzzTarget target, DslFuzzer.Options options)` | Fuzzt ein Ziel. | `target`: Ziel<br>`options`: Laufparameter | Bericht | – |
| `static List<String> minimizeCorpus(Map<String, Set<String>> featuresByInput)` | Reduziert einen Korpus auf eine merkmalserhaltende Teilmenge (wie `-merge=1` bei LibFuzzer: kürzeste Eingaben zuerst, eine Eingabe bleibt nur, wenn sie ein noch nicht abgedecktes Merkmal beiträgt). | `featuresByInput`: Eingabe → Merkmale | minimierter Korpus | – |
| `static void main(String[] args)` | Kommandozeilen-Einstieg für CI (`./gradlew fuzzDsl -PfuzzSeconds=600`): fuzzt alle Standardziele und beendet sich mit Exit-Code 1, wenn es Funde gibt. | `args`: `[Gesamtsekunden] [Saat]` | – | – |

## `DslFuzzer.FeatureSink`

```text
static interface DslFuzzer.FeatureSink
```

Empfängt Abdeckungsmerkmale einer Ausführung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void hit(String feature)` | Meldet ein Merkmal. | `feature`: Merkmal (beliebiger stabiler Text) | – | – |

## `DslFuzzer.Finding`

```text
static final record DslFuzzer.Finding
```

Ein Fund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `String` | Zielname |
| `kind` | `DslFuzzer.FindingKind` | Art |
| `signature` | `String` | Ausnahmeklasse und oberster Stack-Frame |
| `minimizedInput` | `String` | minimierte Eingabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String target, DslFuzzer.FindingKind kind, String signature, String minimizedInput)` | – | `target`<br>`kind`<br>`signature`<br>`minimizedInput` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String target()` | – | – | – | – |
| `DslFuzzer.FindingKind kind()` | – | – | – | – |
| `String signature()` | – | – | – | – |
| `String minimizedInput()` | – | – | – | – |

## `DslFuzzer.FindingKind`

```text
static final enum DslFuzzer.FindingKind
```

Art eines Fundes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CRASH` | Unbehandelte Ausnahme oder `Error`. |
| `TIMEOUT` | Zeitlimit je Eingabe überschritten. |
| `OOM` | `OutOfMemoryError`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DslFuzzer.FindingKind[] values()` | – | – | – | – |
| `static DslFuzzer.FindingKind valueOf(String name)` | – | `name` | – | – |

## `DslFuzzer.FuzzTarget`

```text
static interface DslFuzzer.FuzzTarget
```

Ein Fuzzing-Ziel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name des Ziels. | – | Name | – |
| `void execute(String input, DslFuzzer.FeatureSink sink)` | Führt das Ziel mit einer Eingabe aus. | `input`: Eingabe<br>`sink`: Abdeckungsmerkmale | – | `Exception`: wenn das Ziel eine Ausnahme wirft |
| `boolean expected(Throwable failure)` | Gibt an, ob eine Ausnahme dokumentiert und damit behandelt ist. | `failure`: aufgetretene Ausnahme | `true`, wenn erwartet | – |
| `List<String> seeds()` | Start-Korpus. | – | Saat-Eingaben | – |

## `DslFuzzer.Options`

```text
static final record DslFuzzer.Options
```

Laufparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seed` | `long` | Zufallssaat (Läufe sind bei gleicher Saat und Ausführungszahl reproduzierbar) |
| `budget` | `Duration` | Zeitbudget je Ziel |
| `maxExecutions` | `long` | Höchstzahl Ausführungen je Ziel |
| `inputTimeout` | `Duration` | Zeitlimit je Eingabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(long seed, Duration budget, long maxExecutions, Duration inputTimeout)` | Validiert die Parameter. | `seed`: Saat<br>`budget`: Zeitbudget<br>`maxExecutions`: Höchstzahl Ausführungen<br>`inputTimeout`: Zeitlimit je Eingabe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long seed()` | – | – | – | – |
| `Duration budget()` | – | – | – | – |
| `long maxExecutions()` | – | – | – | – |
| `Duration inputTimeout()` | – | – | – | – |

## `DslFuzzer.Report`

```text
static final record DslFuzzer.Report
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `String` | Zielname |
| `executions` | `long` | Anzahl Ausführungen |
| `features` | `int` | Anzahl unterschiedlicher Merkmale |
| `corpusSize` | `int` | Korpusgröße vor der Minimierung |
| `minimizedCorpus` | `List<String>` | merkmalserhaltend minimierter Korpus |
| `findings` | `List<DslFuzzer.Finding>` | Funde (leer = sauber) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(String target, long executions, int features, int corpusSize, List<String> minimizedCorpus, List<DslFuzzer.Finding> findings)` | Kopiert die Listen unveränderlich. | `target`: Zielname<br>`executions`: Ausführungen<br>`features`: Merkmale<br>`corpusSize`: Korpusgröße<br>`minimizedCorpus`: minimierter Korpus<br>`findings`: Funde | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String target()` | – | – | – | – |
| `long executions()` | – | – | – | – |
| `int features()` | – | – | – | – |
| `int corpusSize()` | – | – | – | – |
| `List<String> minimizedCorpus()` | – | – | – | – |
| `List<DslFuzzer.Finding> findings()` | – | – | – | – |

## `DubTimingRiskChecker`

```text
final class DubTimingRiskChecker
```

Zielsprachabhängige Lip-Flap- und Voice-Budget-Prüfung (`#2642`). Schätzt die Sprechdauer einer Übersetzung aus Silben pro Sekunde je Zielsprache und setzt sie ins Verhältnis zur Referenz-Audiodauer der Quellsprache. Jede Zeile erhält ein Duration-Ratio (`geschätzt / Referenz`); Zeilen mit einem Ratio über `RISK_RATIO` (1,25) werden als `CODE_RISK` markiert. Die Silbenzahl ist eine Näherung über Vokalgruppen je Wort bzw. für Japanisch über Schriftzeichen; die Silben-pro-Sekunde-Werte sind feste Richtwerte je Sprache. CLI: `run(args, out, err)` liest eine TSV-Datei mit den Spalten `id`, `lang`, `referenzSekunden`, `text` (eine Kopfzeile ist optional) und gibt einen Bericht aus. Rückgabe `0` ohne Risiko, `1` bei mindestens einem Risiko, `2` bei Nutzungs- oder Lesefehlern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RISK_RATIO` | `double` | `1.25` | Schwelle des Duration-Ratio, ab der eine Zeile riskant ist (exklusiv). |
| `CODE_RISK` | `String` | `"DUB_TIMING_RISK"` | Diagnosecode für riskante Zeilen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DubTimingRiskChecker()` | Erstellt einen `DubTimingRiskChecker`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DubTimingRiskChecker.Row evaluate(String lineId, String language, String translatedText, double referenceSeconds)` | Bewertet eine einzelne Übersetzungszeile. | `lineId`: Zeilen-ID<br>`language`: Zielsprache (z. B. `de`, `ru`; unbekannte Sprachen nutzen 4,5 Silben/s)<br>`translatedText`: übersetzter Text<br>`referenceSeconds`: Referenz-Audiodauer der Quellsprache in Sekunden (muss `> 0` sein) | bewertete Zeile | `NullPointerException`: wenn ein Textargument `null` ist<br>`IllegalArgumentException`: wenn die Referenzdauer nicht positiv ist |
| `static String formatReport(List<DubTimingRiskChecker.Row> rows)` | Formatiert Bewertungszeilen als Text-Tabelle mit Duration-Ratio je Zeile. | `rows`: bewertete Zeilen | Bericht mit einer Zeile je Eintrag und Zusammenfassung | `NullPointerException`: wenn `rows` `null` ist |
| `static int run(String[] args, PrintStream out, PrintStream err)` | CLI-Einstieg: liest eine TSV-Datei und schreibt den Bericht auf `out`. | `args`: `<datei.tsv>` mit Spalten `id`, `lang`, `referenzSekunden`, `text`<br>`out`: Ausgabe für den Bericht<br>`err`: Ausgabe für Fehlermeldungen | `0` ohne Risiko, `1` mit Risiko, `2` bei Nutzungs- oder Lesefehlern | `NullPointerException`: wenn ein Argument `null` ist |

## `DubTimingRiskChecker.Row`

```text
static final record DubTimingRiskChecker.Row
```

Ergebniszeile der Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineId` | `String` | Zeilen-ID |
| `language` | `String` | Zielsprache (Kleinbuchstaben, z. B. `de`) |
| `estimatedSeconds` | `double` | geschätzte Sprechdauer der Übersetzung in Sekunden |
| `referenceSeconds` | `double` | Referenz-Audiodauer der Quellsprache in Sekunden |
| `ratio` | `double` | Duration-Ratio (`estimatedSeconds / referenceSeconds`) |
| `risk` | `boolean` | `true`, wenn `ratio > RISK_RATIO` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(String lineId, String language, double estimatedSeconds, double referenceSeconds, double ratio, boolean risk)` | Prüft die Felder. | `lineId`: Zeilen-ID<br>`language`: Zielsprache<br>`estimatedSeconds`: geschätzte Sprechdauer<br>`referenceSeconds`: Referenzdauer<br>`ratio`: Duration-Ratio<br>`risk`: Risikoflag | `NullPointerException`: wenn ein Textfeld `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String lineId()` | – | – | – | – |
| `String language()` | – | – | – | – |
| `double estimatedSeconds()` | – | – | – | – |
| `double referenceSeconds()` | – | – | – | – |
| `double ratio()` | – | – | – | – |
| `boolean risk()` | – | – | – | – |

## `DuckCurve`

```text
final record DuckCurve
```

Ducking-Hüllkurve in dB (`#1343`): nach einem Voice-Trigger zum Zeitpunkt 0 senkt die Kurve die Lautstärke von Musik und Ambient linear in dB auf `-duckDb` (Attack), hält den Wert (Hold) und hebt ihn linear wieder auf 0 dB an (Release). Die Live-Hörprobe in OpenAL liegt außerhalb dieser Klasse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `duckDb` | `double` | Absenkung in dB als positive Zahl |
| `attackMs` | `double` | Dauer der Absenkung in Millisekunden |
| `holdMs` | `double` | Haltezeit auf der Absenkung in Millisekunden |
| `releaseMs` | `double` | Dauer der Rückkehr auf 0 dB in Millisekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DuckCurve(double duckDb, double attackMs, double holdMs, double releaseMs)` | Prüft die Parameter. | `duckDb`<br>`attackMs`<br>`holdMs`<br>`releaseMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double gainDbAt(double tMs)` | Pegeländerung zu einem Zeitpunkt nach dem Trigger. | `tMs`: Millisekunden seit dem Trigger | Pegeländerung in dB, zwischen `-duckDb` und 0; vor dem Trigger 0 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double duckDb()` | – | – | – | – |
| `double attackMs()` | – | – | – | – |
| `double holdMs()` | – | – | – | – |
| `double releaseMs()` | – | – | – | – |

## `DuplicateAssetDetector`

```text
final class DuplicateAssetDetector
```

Erkennt nahezu identische Bilder (dHash, 256 Bit) und neu kodierte WAV/OGG-Duplikate (Hüllkurven- Fingerprint) über Hamming-Distanzen (`#1313`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `THRESHOLD` | `double` | `0.95` | Mindest-Ähnlichkeit eines gemeldeten Paars. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DuplicateAssetDetector()` | Erzeugt den Detektor. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<DuplicateAssetDetector.Duplicate> find(Collection<Path> files)` | Vergleicht alle Bilder und alle Audiodateien paarweise; andere Endungen werden ignoriert. | `files`: Assets aus dem Katalog | Paare mit Ähnlichkeit ab `THRESHOLD` | `IOException`: bei Lese- oder Dekodierfehlern |

## `DuplicateAssetDetector.Duplicate`

```text
static final record DuplicateAssetDetector.Duplicate
```

Ein gemeldetes Dubletten-Paar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `first` | `Path` | erste Datei |
| `second` | `Path` | zweite Datei |
| `similarity` | `double` | Ähnlichkeit in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Duplicate(Path first, Path second, double similarity)` | – | `first`<br>`second`<br>`similarity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path first()` | – | – | – | – |
| `Path second()` | – | – | – | – |
| `double similarity()` | – | – | – | – |

## `EditorConfigsBundle`

```text
final class EditorConfigsBundle
```

Erzeugt die Editor-Konfiguration für Zed und Helix mit Anbindung an den vJava-Sprachserver und die Tree-sitter-Grammatik (`#5351`). Helix liest `languages.toml` direkt. Zed verlangt für eine neue Sprache eine Extension mit Rust-Teil, die Zed beim Installieren selbst übersetzt (Rust-Toolchain nötig).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> serverCommand(Path engineLib)` | Baut den Startbefehl des Sprachservers aus einem Engine-Build. | `engineLib`: Verzeichnis mit den Jars (`build/install/KAGAYAKI/lib`) | Befehl samt Argumenten | – |
| `static Map<String, String> files(List<String> command, Path treeSitterDir)` | Erzeugt alle Dateien. | `command`: Startbefehl des Sprachservers, mindestens das Programm<br>`treeSitterDir`: Verzeichnis der Tree-sitter-Grammatik (Git-Arbeitskopie) | Inhalte je relativem Pfad | – |
| `static void write(Path target, List<String> command, Path treeSitterDir)` | Schreibt die Dateien von `files(List, Path)` unter ein Verzeichnis. | `target`: Zielverzeichnis<br>`command`: Startbefehl des Sprachservers<br>`treeSitterDir`: Verzeichnis der Tree-sitter-Grammatik | – | `IOException`: bei Schreibfehlern |

## `EditorMacro`

```text
final class EditorMacro
```

Makro-Rekorder mit parametrisierbaren Editor-Aktionsketten und `.kagmacro`-Format (`#1332`). Format (UTF-8): je Zeile ein Schritt, Befehl und Argumente durch Tabulatoren getrennt. In Argumenten stehen `\\`, `\t` und `\n` für Backslash, Tabulator und Zeilenumbruch; `${name}` ist ein Parameter. Zeilen mit `#` sind Kommentare. Befehle: `goto <offset>`, `find <text>` (markiert den nächsten Treffer ab Cursor, sonst Fehler), `insert <text>` (ersetzt die Markierung), `delete`, `replaceAll <alt> <neu>`, `gotoStart`, `gotoEnd`, `lineStart`, `lineEnd`, `action <paletten-id>`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EditorMacro()` | Erzeugt ein leeres Makro. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<EditorMacro.Step> steps()` | Liefert die Schritte (editierbar durch Speichern und Laden). | – | unveränderliche Kopie | – |
| `void record(EditorMacro.Document document, StudioCommandPalette palette, String command, String... args)` | Führt einen Schritt aus und zeichnet ihn auf. | `document`: Dokument<br>`palette`: Command-Palette für `action`<br>`command`: Befehl<br>`args`: Argumente | – | – |
| `void play(EditorMacro.Document document, StudioCommandPalette palette, Map<String, String> parameters)` | Spielt das Makro ab. | `document`: Dokument<br>`palette`: Command-Palette<br>`parameters`: Werte für `${name}` | – | `IllegalArgumentException`: bei unbekanntem Befehl, fehlendem Parameter oder Treffer |
| `void bind(StudioCommandPalette palette, String name, Supplier<EditorMacro.Document> target, Map<String, String> parameters)` | Bindet das Makro als Befehl `macro.<name>` an die Palette. | `palette`: Palette<br>`name`: Makroname<br>`target`: liefert das aktive Dokument<br>`parameters`: Parameterwerte | – | – |
| `void save(Path file)` | Schreibt eine `.kagmacro`-Datei. | `file`: Ziel | – | `IOException`: bei Schreibfehlern |
| `static EditorMacro load(Path file)` | Lädt eine `.kagmacro`-Datei. | `file`: Quelle | Makro | `IOException`: bei Lesefehlern |

## `EditorMacro.Document`

```text
static final class EditorMacro.Document
```

Editorzustand: Text, Cursor und Markierungsende.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Document(String content)` | Erzeugt ein Dokument. | `content`: Inhalt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den Inhalt. | – | Text | – |

## `EditorMacro.Step`

```text
static final record EditorMacro.Step
```

Ein Schritt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `command` | `String` | Befehl |
| `args` | `List<String>` | Argumente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(String command, List<String> args)` | Kopiert die Argumente. | `command`<br>`args` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String command()` | – | – | – | – |
| `List<String> args()` | – | – | – | – |

## `EditorSupportMatrix`

```text
final class EditorSupportMatrix
```

Plugin-Kompatibilitätsmatrix (`#5395`): erzeugt aus JUnit-XML-Testberichten (Ausgabe der CI-Läufe) eine Tabelle, welche Features in welchen Editor-Versionen unterstützt werden. Ein Testfall gehört zur Matrix, wenn sein Name dem Muster `support[<Editor>|<Version>|<Feature>]` folgt. Ein Feature gilt als unterstützt, wenn alle Testfälle dieser Zelle bestanden haben. Übersprungene Testfälle erzeugen keinen Eintrag. Die Matrix ist eine Ableitung der Testergebnisse und wird nicht von Hand gepflegt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<EditorSupportMatrix.Entry> readJUnitReports(Path reportDir)` | Liest alle `*.xml`-Berichte eines Verzeichnisses (nicht rekursiv) und extrahiert die Matrixeinträge. | `reportDir`: Verzeichnis mit JUnit-XML-Berichten | Einträge in Dateinamen- und Dokumentreihenfolge | `IOException`: bei Lese- oder XML-Fehlern |
| `static String markdown(List<EditorSupportMatrix.Entry> entries)` | Erzeugt die Markdown-Matrix: je Editor eine Tabelle mit Features als Zeilen und Versionen als Spalten. | `entries`: Matrixeinträge | Markdown-Text; `ja` = unterstützt, `nein` = Test fehlgeschlagen, `–` = nicht geprüft | – |

## `EditorSupportMatrix.Entry`

```text
static final record EditorSupportMatrix.Entry
```

Ein Ergebnis einer Zelle aus einem Testfall.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `editor` | `String` | Editorname |
| `version` | `String` | Editor-Version |
| `feature` | `String` | Feature |
| `passed` | `boolean` | `true`, wenn der Testfall bestanden hat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String editor, String version, String feature, boolean passed)` | – | `editor`<br>`version`<br>`feature`<br>`passed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String editor()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String feature()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |

## `EffectAnalyzer`

```text
final class EffectAnalyzer
```

Escape- und Effektanalyse (`#5339`): klassifiziert Funktionen nach Seiteneffekten und meldet `@pure`-Funktionen, die nicht rein sind. State sind die veränderlichen Modulvariablen (`var`) und jede Modulvariable, deren Felder irgendwo beschrieben werden. KIR selbst kennt keine Modulvariablen; die State-Analyse läuft deshalb auf dem Kernsprachen-AST (`analyzeSource`), `analyze(KagayakiIr.Module)` erkennt in KIR nur I/O über Host-Builtins. Effekte pflanzen sich über Aufrufe und als Wert weitergereichte Funktionen fort. Ein Feldschreiben ist nur dann effektfrei, wenn das Ziel nachweislich nicht entkommen ist, also eine in der Funktion per Konstruktor erzeugte lokale Variable. Nicht auflösbare Aufrufe (Importe, Funktionsparameter) sind `Effect#UNKNOWN`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, Set<EffectAnalyzer.Effect>> analyze(KagayakiIr.Module module)` | Klassifiziert KIR-Funktionen; Host-Builtins außer den rein rechnenden gelten als I/O. | `module`: KIR-Modul | Effekte je Funktion | – |
| `static EffectAnalyzer.Report analyzeSource(String sourceFile, String source)` | Prüft Typen und analysiert eine Kernsprachen-Quelle. | `sourceFile`: Dateiname für Positionen<br>`source`: vJava-Quelltext | Effekte und Meldungen | `IllegalArgumentException`: bei Typfehlern |
| `static EffectAnalyzer.Report analyze(VJavaCoreAst.ModuleUnit unit)` | Analysiert ein geparstes Modul. | `unit`: Modul | Effekte und Meldungen | – |

## `EffectAnalyzer.Effect`

```text
static final enum EffectAnalyzer.Effect
```

Seiteneffekt; eine Funktion ohne Effekte ist rein.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READS_STATE` | Liest State. |
| `WRITES_STATE` | Schreibt State oder verändert ein von außen sichtbares Objekt. |
| `IO` | Ein-/Ausgabe, Kanäle, Tasks, Zeit. |
| `UNKNOWN` | Aufruf, dessen Ziel nicht bekannt ist. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EffectAnalyzer.Effect[] values()` | – | – | – | – |
| `static EffectAnalyzer.Effect valueOf(String name)` | – | `name` | – | – |

## `EffectAnalyzer.Report`

```text
static final record EffectAnalyzer.Report
```

Ergebnis der Analyse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `effects` | `Map<String, Set<EffectAnalyzer.Effect>>` | Effekte je Funktion (leer = rein) |
| `violations` | `List<EffectAnalyzer.Violation>` | Meldungen zu `@pure`-Funktionen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(Map<String, Set<EffectAnalyzer.Effect>> effects, List<EffectAnalyzer.Violation> violations)` | – | `effects`<br>`violations` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Set<EffectAnalyzer.Effect>> effects()` | – | – | – | – |
| `List<EffectAnalyzer.Violation> violations()` | – | – | – | – |

## `CliReportSchema`

```text
final class CliReportSchema
```

Maschinenlesbares JSON-Berichtsformat und Schema-Prüfung für die CLI-Unterkommandos (`#3265`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static JsonObject loadSchema()` | Lädt `/schemas/cli-report.schema.json` aus dem Klassenpfad. | – | Schema-Objekt | – |
| `static List<String> validate(String json)` | Prüft einen JSON-Bericht gegen `cli-report.schema.json`. | `json`: JSON-Ausgabe | Liste der Verstöße | – |
