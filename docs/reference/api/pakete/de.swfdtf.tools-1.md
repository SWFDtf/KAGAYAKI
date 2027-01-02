# `de.swfdtf.tools`: ActionPlatformerStarter bis CompilerPluginHost.Target

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ActionPlatformerStarter`

```text
final class ActionPlatformerStarter
```

Level-Kern und Vorlagen-Generator für das Starter-Template `ACTION_PLATFORMER_2D` (`#3034`): ein Side-Scrolling-Level mit drei Gegnertypen, Checkpoints, Sammelobjekten, beweglichen Plattformen, einem Endgegner-Raum sowie deterministischem Headless-Physik-Replay über `PlatformerBody2D`. Der Lauf ist vollständig deterministisch. `recordBotRun()` erzeugt einen Bot-Lauf und liefert seine Sprungeingaben; `replay(List)` spielt genau diese Eingaben erneut ab. Damit lässt sich jede Passage reproduzierbar prüfen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BODY_WIDTH` | `double` | `24.0` | Körperbreite in Pixeln. |
| `BODY_HEIGHT` | `double` | `32.0` | Körperhöhe in Pixeln. |
| `GROUND_Y` | `double` | `400.0` | Oberkante des Bodens. |
| `DEATH_Y` | `double` | `1000.0` | Höhe, unterhalb derer der Körper als gestürzt gilt. |
| `MAX_FRAMES` | `int` | `3600` | Obergrenze der Frames je Lauf (60 Hz, 60 s). |
| `LEVEL_END` | `double` | `1400.0` | Rechte Kante des letzten Bodensegments. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActionPlatformerStarter()` | Erzeugt den Level-Kern. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Rect2f> solids()` | Liefert die festen Rechtecke des Levels (Bodensegmente). | – | Bodensegmente | – |
| `int passageCount()` | Liefert die Anzahl der Lücken, die vollständig überquert werden müssen. | – | Lückenzahl | – |
| `ActionPlatformerStarter.Run recordBotRun()` | Spielt einen Bot-Lauf, der vor jeder Lücke springt, und liefert seine Eingaben. | – | Ergebnis mit aufgezeichneten Sprungeingaben | – |
| `ActionPlatformerStarter.Run replay(List<Boolean> jumps)` | Spielt eine aufgezeichnete Sprunghalte-Folge erneut ab, ohne weitere Entscheidungen. Der Tastendruck ergibt sich aus dem Wechsel von nicht gehalten zu gehalten. | `jumps`: Sprunghaltung je Frame | Ergebnis des Replays | – |

## `ActionPlatformerStarter.EnemyType`

```text
static final enum ActionPlatformerStarter.EnemyType
```

Die drei Gegnertypen des Side-Scrolling-Levels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PATROL_SLIME` | Bodenpatrouille. |
| `FLYING_BAT` | Fliegender Luftgegner. |
| `GUARD_KNIGHT` | Gepanzerter Wächter vor dem Endgegner-Tor. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ActionPlatformerStarter.EnemyType[] values()` | – | – | – | – |
| `static ActionPlatformerStarter.EnemyType valueOf(String name)` | – | `name` | – | – |

## `ActionPlatformerStarter.Run`

```text
static final record ActionPlatformerStarter.Run
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Endposition, linke Kante |
| `y` | `double` | Endposition, obere Kante |
| `frames` | `int` | simulierte Frames |
| `fell` | `boolean` | `true`, wenn unter `DEATH_Y` gestürzt |
| `passagesCleared` | `int` | vollständig überquerte Lücken |
| `jumps` | `List<Boolean>` | Sprunghaltung je Frame (zum Replay) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Run(double x, double y, int frames, boolean fell, int passagesCleared, List<Boolean> jumps)` | Kopiert die Sprungliste unveränderlich. | `x`<br>`y`<br>`frames`<br>`fell`<br>`passagesCleared`<br>`jumps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `int frames()` | – | – | – | – |
| `boolean fell()` | – | – | – | – |
| `int passagesCleared()` | – | – | – | – |
| `List<Boolean> jumps()` | – | – | – | – |

## `AdbDeployTask`

```text
final class AdbDeployTask
```

Installiert und startet ein fertiges Debug-APK per ADB (`#5487`). Das APK selbst wird hier nicht gebaut. Konfiguration aus `kagayaki.toml`, Abschnitt `[android]`: `application_id` (Pflicht), `activity` (Standard `.MainActivity`), `apk` (Standard `dist/android/app-debug.apk`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUDGET` | `Duration` | – | Zeitbudget für Geräteabfrage, Installation und Start zusammen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdbDeployTask(String adb, Path apk, String applicationId, String activity)` | Erzeugt eine Bereitstellung. | `adb`: Pfad oder Name des `adb`-Programms<br>`apk`: Debug-APK<br>`applicationId`: Paketname<br>`activity`: Start-Activity | `IllegalArgumentException`: bei Zeichen, die die Geräte-Shell deuten würde |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdbDeployTask fromProject(Path projectRoot, String adb)` | Liest die Konfiguration eines Projekts. | `projectRoot`: Projektwurzel<br>`adb`: Pfad oder Name des `adb`-Programms | Bereitstellung | `IOException`: wenn die Konfiguration fehlt |
| `static String defaultAdb()` | `adb` aus `ANDROID_HOME`, sonst aus dem Suchpfad. | – | Programm | – |
| `AdbDeployTask.Result run()` | Installiert und startet die App; ein laufender Emulator wird bevorzugt. Blockiert höchstens `BUDGET`. | – | Ergebnis | – |

## `AdbDeployTask.Result`

```text
static final record AdbDeployTask.Result
```

Ergebnis einer Bereitstellung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `success` | `boolean` | ob das Spiel gestartet wurde |
| `serial` | `String` | Gerät oder leer |
| `message` | `String` | Meldung für die Anzeige |
| `elapsedNanos` | `long` | Gesamtdauer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(boolean success, String serial, String message, long elapsedNanos)` | – | `success`<br>`serial`<br>`message`<br>`elapsedNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean success()` | – | – | – | – |
| `String serial()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `long elapsedNanos()` | – | – | – | – |

## `AdditionalIdeClients`

```text
final class AdditionalIdeClients
```

Erzeugt das Eclipse-Plugin-Projekt, das den vJava-Language-Server über LSP4E anbindet (`#5394`). Das Projekt wird in Eclipse PDE importiert und gebaut; der Server wird als `java -cp <classpath> de.swfdtf.lsp.VJavaLanguageServer --stdio` gestartet. In Eclipse selbst ist das Projekt bisher nicht geprüft. Für JetBrains Fleet wird nichts erzeugt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SERVER_MAIN` | `String` | `"de.swfdtf.lsp.VJavaLanguageServer"` | Hauptklasse des Language-Servers. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> serverCommand(String javaExecutable, String classpath)` | Liefert die Kommandozeile, mit der das Plugin den Server startet. | `javaExecutable`: Java-21-Programm<br>`classpath`: Klassenpfad der Engine | Kommando | – |
| `static Map<String, String> eclipsePlugin(String javaExecutable, String classpath)` | Liefert die Dateien des Eclipse-Plugins. | `javaExecutable`: Java-21-Programm<br>`classpath`: Klassenpfad der Engine | relativer Pfad zu Inhalt | – |
| `static void writeEclipsePlugin(Path target, String javaExecutable, String classpath)` | Schreibt das Eclipse-Plugin. | `target`: Zielverzeichnis<br>`javaExecutable`: Java-21-Programm<br>`classpath`: Klassenpfad der Engine | – | `IOException`: bei Schreibfehlern |
| `static void main(String[] args)` | Kommandozeile: `AdditionalIdeClients <ziel> <classpath>`. | `args`: Zielverzeichnis und Klassenpfad | – | `IOException`: bei Schreibfehlern |

## `AndroidNativeGenerator`

```text
final class AndroidNativeGenerator
```

Schreibt die projektabhängigen Teile der nativen Android-App (Gradle-Task `buildAndroidNative`): Manifest, Name, Icons, Sicherungsregeln und `app.properties` (App-ID, Version). Die App selbst liegt in `experiments/android-native`. Die Einstellungen kommen wie bei der WebView-Hülle (`AndroidWrapperGenerator`) aus `kagayaki.toml` (`[android]`, `[platform.android]`) und `project.vjava.json`. Die Ausrichtung ist immer Querformat, `orientation` wird nicht gelesen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Kommandozeilenaufruf für den Gradle-Task. | `args`: `<projectDir> <outputDir>` | – | `IOException`: wenn die Erzeugung fehlschlägt |

## `AndroidWrapperGenerator`

```text
final class AndroidWrapperGenerator
```

Erzeugt ein Android-Wrapper-Projekt (`#2883`): eine Vollbild-WebView-Hülle um den Web-Build, ohne externe Bibliotheken (nur `android.*`). Die Ausgabe ist ein Gradle-Projekt mit Modul `app/`, dessen Debug-APK `AdbDeployTask` erwartet. APK und AAB baut der Gradle-Task `buildAndroid`. Die Activity stammt aus der Vorlage `android/MainActivity.java.txt`. Einstellungen aus `kagayaki.toml`, Abschnitt `[android]` und überschrieben durch `[platform.android]`: `application_id`, `name`, `version`, `orientation` (`landscape` oder `portrait`, Standard `landscape`). Fehlende Werte kommen aus `project.vjava.json`; die App-ID fällt auf `io.github.swfdtf.<projekt>` zurück. Der `versionCode` entsteht aus `version` als `major*10000 + minor*100 + patch`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_SDK` | `int` | `29` | Mindest-API der WebView-Hülle. |
| `TARGET_SDK` | `int` | `36` | Ziel-API 36 (Android 16): die Zurück-Taste läuft dort über `OnBackInvokedCallback`, siehe Activity. |
| `AGP_VERSION` | `String` | `"9.5.3"` | Android-Gradle-Plugin-Version. |
| `START_FILE` | `String` | `"index.html"` | Startdatei des Web-Builds; die Activity lädt sie beim Start. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Kommandozeilenaufruf für den Gradle-Task `buildAndroid`. | `args`: `<projectDir> <webBuildDir> <outputDir>` | – | `IOException`: wenn die Erzeugung fehlschlägt |
| `static AndroidWrapperGenerator.Result generate(Path projectDir, Path webBuildDir, Path outputDir)` | Schreibt das Wrapper-Projekt. Vorhandene Assets in `outputDir/app/src/main/assets` werden vorher gelöscht, alles andere wird überschrieben. | `projectDir`: vJava-Projekt mit `project.vjava.json` und optional `kagayaki.toml`<br>`webBuildDir`: Web-Build, dessen Inhalt nach `assets/` kommt; muss `index.html` enthalten<br>`outputDir`: Zielverzeichnis des Gradle-Projekts | Ergebnis mit App-ID und Dateiliste | `IOException`: wenn Dateien fehlen oder nicht geschrieben werden können<br>`IllegalArgumentException`: bei ungültigen Werten in der Konfiguration |

## `AndroidWrapperGenerator.Result`

```text
static final record AndroidWrapperGenerator.Result
```

Ergebnis einer Erzeugung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `applicationId` | `String` | Paket- und Namespace-Name |
| `files` | `List<Path>` | alle geschriebenen Dateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String applicationId, List<Path> files)` | – | `applicationId`<br>`files` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String applicationId()` | – | – | – | – |
| `List<Path> files()` | – | – | – | – |

## `AnimGraphDebugView`

```text
final class AnimGraphDebugView extends UiNode
```

Live-Debugger des Animations-Graph-Editors (`#4839`): zeigt für einen gewählten Charakter in Echtzeit die aktiven Zustände jedes Automaten, den Fortschritt laufender Übergänge und je Clip einen Gewichtsbalken mit dem effektiven Gewicht an der Ausgabepose. Die Werte stammen aus `AnimGraphLiveHost#debugFrame(int)` (konsistent zum letzten Tick) und werden nach derselben Auswertungsregel berechnet wie die Laufzeit (`AnimGraphDocument.Compiled#clipWeights`). Der Viewer aktualisiert sich in `update(double)`; `refresh()` erzwingt es.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimGraphDebugView(AnimGraphLiveHost host, int character)` | Erzeugt den Viewer. | `host`: laufender Graph<br>`character`: beobachteter Charakter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void selectCharacter(int newCharacter)` | Wählt den beobachteten Charakter. | `newCharacter`: Charakterindex | – | – |
| `int character()` | Liefert den beobachteten Charakter. | – | Index | – |
| `Bar clipBar(String clipNodeId)` | Liefert den Gewichtsbalken eines Clip-Knotens. | `clipNodeId`: Knoten-ID | Balken oder `null` | – |
| `List<String> clipIds()` | Liefert alle Clip-Knoten-IDs mit Balken. | – | IDs | – |
| `Bar transitionBar(String machineId)` | Liefert den Fortschrittsbalken der Überblendung eines Automaten. | `machineId`: Knoten-ID des Automaten | Balken oder `null` | – |
| `String machineText(String machineId)` | Liefert die Textzeile eines Automaten (`loco: Idle -> Move 63 %`). | `machineId`: Knoten-ID | Text oder `null` | – |
| `AnimGraphLiveHost.DebugFrame frame()` | Liefert die zuletzt angezeigte Momentaufnahme. | – | Momentaufnahme | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void refresh()` | Liest die Momentaufnahme und aktualisiert Balken und Texte; baut die Widgets bei neuem Graphen auf. | – | – | – |
| `long shownTick()` | Liefert den Tick der angezeigten Werte. | – | Tick | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `AnimGraphDocument`

```text
final class AnimGraphDocument
```

Dokument des Animations-Graph-Editors (`#4838`): Knoten für Clips, 1D-Blend-Spaces, Zwei-Gelenk-IK und Zustandsautomaten mit Übergängen und Bedingungen, als JSON speicherbar (`.kaganim`) und in einen `AnimGraph` samt Treiber (`Compiled`) übersetzbar. Übersetzung. Clips werden `AnimGraph`-Clipknoten; ein Blend-Space wird zu einer Kette aus Blend-Knoten, deren Gewichte der Treiber aus dem Eingangsparameter berechnet; ein IK-Knoten kopiert seine drei Zielparameter in aufeinanderfolgende Hilfsparameter; ein Zustandsautomat wird ein Zustandsknoten, dessen Zustandsparameter der Treiber nach den Übergangsbedingungen setzt (Reihenfolge = Priorität). Die Überblendzeit ist je Automat einheitlich (`crossfade`), nicht je Übergang. Die JSON-Datei ist nicht vertrauenswürdig: höchstens `{@value #MAX_FILE_BYTES}` Bytes, Gson in einfache Datenklassen (keine Java-Serialisierung), danach `validate(SkeletonAsset, Function)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_FILE_BYTES` | `int` | `1048576` | Größte lesbare Dokumentdatei in Bytes. |
| `version` | `int` | – | Dokumentversion. |
| `output` | `String` | – | Knoten-ID des Ausgangs. |
| `parameters` | `Map<String, Float>` | – | Parameter mit Standardwerten. |
| `nodes` | `List<AnimGraphDocument.Node>` | – | Alle Knoten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimGraphDocument()` | Erzeugt ein leeres Dokument. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AnimGraphDocument.Node node(String id)` | Sucht einen Knoten. | `id`: ID | Knoten oder `null` | – |
| `AnimGraphDocument parameter(String name, float defaultValue)` | Deklariert einen Parameter. | `name`: Name<br>`defaultValue`: Startwert | dieses Dokument | – |
| `AnimGraphDocument.Node addClip(String id, String clip, float speed, boolean loop, double x, double y)` | Fügt einen Clip-Knoten hinzu. | `id`: ID<br>`clip`: Clip-Name (wird über die Clip-Quelle aufgelöst)<br>`speed`: Geschwindigkeit<br>`loop`: Schleife<br>`x`: Editor-X<br>`y`: Editor-Y | Knoten | – |
| `AnimGraphDocument.Node addBlendSpace(String id, String parameter, double x, double y)` | Fügt einen Blend-Space hinzu. | `id`: ID<br>`parameter`: Eingangsparameter<br>`x`: Editor-X<br>`y`: Editor-Y | Knoten | – |
| `AnimGraphDocument.Node addIk(String id, String input, String rootBone, String midBone, String endBone, String targetX, String targetY, String targetZ, String weightParameter, double x, double y)` | Fügt einen IK-Knoten hinzu. | `id`: ID<br>`input`: Eingangsknoten<br>`rootBone`: erstes Gelenk<br>`midBone`: mittleres Gelenk<br>`endBone`: Endeffektor<br>`targetX`: Parameter Ziel X<br>`targetY`: Parameter Ziel Y<br>`targetZ`: Parameter Ziel Z<br>`weightParameter`: Gewichtsparameter<br>`x`: Editor-X<br>`y`: Editor-Y | Knoten | – |
| `AnimGraphDocument.Node addStateMachine(String id, float crossfade, double x, double y)` | Fügt einen Zustandsautomaten hinzu. | `id`: ID<br>`crossfade`: Überblendzeit in Sekunden<br>`x`: Editor-X<br>`y`: Editor-Y | Knoten | – |
| `boolean removeNode(String id)` | Entfernt einen Knoten; Verweise darauf (Zustände, Blend-Einträge, IK-Eingang, Ausgang) werden gelöscht. | `id`: ID | `true`, wenn er existierte | – |
| `String toJson()` | Serialisiert das Dokument. | – | JSON | – |
| `static AnimGraphDocument fromJson(String json)` | Liest ein Dokument aus JSON. | `json`: Text | Dokument | `IllegalArgumentException`: bei ungültigem JSON |
| `void save(Path file)` | Schreibt das Dokument atomar (temporäre Datei, dann Verschieben). | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern |
| `static AnimGraphDocument load(Path file)` | Lädt ein Dokument (Größenlimit `{@value #MAX_FILE_BYTES}` Bytes). | `file`: Datei | Dokument | `IOException`: bei Lesefehlern oder zu großer Datei |
| `List<String> validate(SkeletonAsset skeleton, Function<String, PoseSource> clips)` | Prüft das Dokument. | `skeleton`: Skelett (für IK-Gelenke)<br>`clips`: löst Clip-Namen auf; liefert `null` bei unbekanntem Clip | Fehlermeldungen, leer = gültig | – |
| `AnimGraphDocument.Compiled compile(SkeletonAsset skeleton, Function<String, PoseSource> clips)` | Übersetzt das Dokument. | `skeleton`: Skelett<br>`clips`: löst Clip-Namen auf | Graph mit Treibern | `IllegalArgumentException`: wenn `validate` Fehler meldet |
| `List<String> idsOf(AnimGraphDocument.Kind kind)` | Fasst die Knoten-IDs aller Knoten eines Kinds zusammen (für den Editor). | `kind`: Art | IDs in Dokumentreihenfolge | – |
| `String toString()` | – | – | – | – |

## `AnimGraphDocument.BlendEntry`

```text
static final class AnimGraphDocument.BlendEntry
```

Stützpunkt eines Blend-Spaces.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `node` | `String` | – | Knoten-ID des Eintrags. |
| `threshold` | `float` | – | Parameterwert, bei dem der Eintrag voll gilt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlendEntry(String node, float threshold)` | Erzeugt einen Eintrag. | `node`: Knoten-ID<br>`threshold`: Schwellwert | – |

## `AnimGraphDocument.Compiled`

```text
static final class AnimGraphDocument.Compiled
```

Übersetzter Graph: `AnimGraph` plus Treiber für Übergänge, Blend-Gewichte und IK-Ziele.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AnimGraph graph()` | Liefert den übersetzten Graphen. | – | Graph | – |
| `AnimGraphDocument document()` | Liefert eine eingefrorene Kopie des Quelldokuments. | – | Dokument | – |
| `int parameter(String name)` | Liefert den Index eines Parameters (auch der Hilfsparameter). | `name`: Name | Index oder `-1` | – |
| `int graphNode(String id)` | Liefert den Graph-Knotenindex eines Dokumentknotens. | `id`: Knoten-ID | Index oder `-1` | – |
| `void drive(AnimGraphRuntime runtime, int character)` | Berechnet je Charakter die gesteuerten Parameter: IK-Ziele, Blend-Space-Gewichte und Zustandsübergänge. Vor `runtime.update(dt)` aufrufen. | `runtime`: Laufzeit<br>`character`: Charakter | – | – |
| `AnimGraphDocument.MachineState machineState(AnimGraphRuntime runtime, int character, String machineId)` | Liefert den Zustand eines Automaten eines Charakters. | `runtime`: Laufzeit<br>`character`: Charakter<br>`machineId`: Knoten-ID des Automaten | Zustand zur Anzeige | – |
| `List<String> machineIds()` | Liefert die Knoten-IDs aller Automaten. | – | IDs | – |
| `Map<String, Float> clipWeights(AnimGraphRuntime runtime, int character)` | Berechnet das effektive Gewicht jedes Clip-Knotens an der Ausgabepose eines Charakters nach genau der Auswertungsregel der Laufzeit (`AnimGraphRuntime`): Blend-Knoten bei Gewicht `<= 0` nur A, `>= 1` nur B, Zustandsknoten überblenden vom Vorgänger zum aktuellen Zustand mit `Zeit / Crossfade`. | `runtime`: Laufzeit nach `update`<br>`character`: Charakter | Clip-Knoten-ID → Gewicht (Summe `1`) | – |

## `AnimGraphDocument.Condition`

```text
static final class AnimGraphDocument.Condition
```

Bedingung eines Übergangs.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `parameter` | `String` | – | Parametername. |
| `op` | `AnimGraphDocument.Op` | – | Operator. |
| `value` | `float` | – | Vergleichswert. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Condition(String parameter, AnimGraphDocument.Op op, float value)` | Erzeugt eine Bedingung. | `parameter`: Parameter<br>`op`: Operator<br>`value`: Wert | – |

## `AnimGraphDocument.Kind`

```text
static final enum AnimGraphDocument.Kind
```

Knotenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLIP` | Clip. |
| `BLEND_SPACE` | Eindimensionaler Blend-Space. |
| `IK` | Zwei-Gelenk-IK auf eine Eingangspose. |
| `STATE_MACHINE` | Zustandsautomat. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnimGraphDocument.Kind[] values()` | – | – | – | – |
| `static AnimGraphDocument.Kind valueOf(String name)` | – | `name` | – | – |

## `AnimGraphDocument.MachineState`

```text
static final record AnimGraphDocument.MachineState
```

Zustand eines Automaten zur Anzeige.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `machine` | `String` | Knoten-ID des Automaten |
| `current` | `String` | aktueller Zustandsname |
| `previous` | `String` | Vorgängerzustand während einer Überblendung, sonst `null` |
| `progress` | `float` | Fortschritt der Überblendung `0..1` (`1`, wenn keine läuft) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MachineState(String machine, String current, String previous, float progress)` | – | `machine`<br>`current`<br>`previous`<br>`progress` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String machine()` | – | – | – | – |
| `String current()` | – | – | – | – |
| `String previous()` | – | – | – | – |
| `float progress()` | – | – | – | – |

## `AnimGraphDocument.Node`

```text
static final class AnimGraphDocument.Node
```

Knoten des Graphen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `id` | `String` | – | Eindeutige ID. |
| `kind` | `AnimGraphDocument.Kind` | – | Art. |
| `x` | `double` | – | Position im Editor (X). |
| `y` | `double` | – | Position im Editor (Y). |
| `clip` | `String` | – | Clip-Name (nur `Kind#CLIP`). |
| `speed` | `float` | – | Abspielgeschwindigkeit (Clip). |
| `loop` | `boolean` | – | Schleife (Clip). |
| `parameter` | `String` | – | Eingangsparameter (Blend-Space). |
| `entries` | `List<AnimGraphDocument.BlendEntry>` | – | Stützpunkte (Blend-Space). |
| `input` | `String` | – | Eingangspose als Knoten-ID (IK). |
| `rootBone` | `String` | – | Erstes Gelenk (IK). |
| `midBone` | `String` | – | Mittleres Gelenk (IK). |
| `endBone` | `String` | – | Endeffektor (IK). |
| `targetX` | `String` | – | Parameter für Ziel X (IK). |
| `targetY` | `String` | – | Parameter für Ziel Y (IK). |
| `targetZ` | `String` | – | Parameter für Ziel Z (IK). |
| `weightParameter` | `String` | – | Parameter mit dem IK-Gewicht. |
| `crossfade` | `float` | – | Überblendzeit in Sekunden (Automat). |
| `states` | `List<AnimGraphDocument.State>` | – | Zustände (Automat). |
| `transitions` | `List<AnimGraphDocument.Transition>` | – | Übergänge (Automat). |
| `defaultState` | `String` | – | Startzustand (Automat). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node()` | Erzeugt einen leeren Knoten (Felder werden danach gesetzt). | – | – |

## `AnimGraphDocument.Op`

```text
static final enum AnimGraphDocument.Op
```

Vergleichsoperator einer Übergangsbedingung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GT` | Größer. |
| `GE` | Größer oder gleich. |
| `LT` | Kleiner. |
| `LE` | Kleiner oder gleich. |
| `EQ` | Gleich. |
| `NE` | Ungleich. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnimGraphDocument.Op[] values()` | – | – | – | – |
| `static AnimGraphDocument.Op valueOf(String name)` | – | `name` | – | – |
| `String symbol()` | Liefert das Zeichen. | – | Zeichen wie `>=` | – |
| `boolean test(float left, float right)` | Wertet den Vergleich aus. | `left`: linker Wert<br>`right`: rechter Wert | Ergebnis | – |

## `AnimGraphDocument.State`

```text
static final class AnimGraphDocument.State
```

Zustand eines Automaten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `name` | `String` | – | Zustandsname. |
| `node` | `String` | – | Knoten-ID der Pose des Zustands. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(String name, String node)` | Erzeugt einen Zustand. | `name`: Name<br>`node`: Knoten-ID | – |

## `AnimGraphDocument.Transition`

```text
static final class AnimGraphDocument.Transition
```

Übergang zwischen zwei Zuständen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `from` | `String` | – | Quellzustand oder `*` für jeden Zustand. |
| `to` | `String` | – | Zielzustand. |
| `conditions` | `List<AnimGraphDocument.Condition>` | – | Alle Bedingungen müssen zutreffen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transition(String from, String to)` | Erzeugt einen Übergang. | `from`: Quelle oder `*`<br>`to`: Ziel | – |

## `AnimGraphEditor`

```text
final class AnimGraphEditor extends UiNode
```

Visueller Knoteneditor für Animations-Graphen (`#4838`): zeigt die Knoten eines `AnimGraphDocument` als verschiebbare Kästen (Clips, Blend-Spaces, IK, Zustandsautomaten) mit Verbindungen, erlaubt das Bearbeiten (Knoten verschieben, Übergangsbedingungen, Übergänge, Blend-Stützpunkte, beliebige Änderungen über `edit(Consumer)`) und zeigt eine Live-Vorschau des gewählten Charakters aus dem laufenden `AnimGraphLiveHost`. `save()` prüft das Dokument, schreibt es atomar und lädt es im Host nach, ohne dass das Spiel neu gestartet werden muss. Der `AnimGraphDebugView` (`#4839`) hängt als Kind im Editor. Noch nicht in das `StudioWindowController`-Layout eingehängt; das Zeichnen der Verbindungen ist nur kompiliert, nicht visuell geprüft. Neue Knoten entstehen über `edit(Consumer)` mit den `add…`-Methoden des Dokuments, nicht über eine Palette.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NODE_WIDTH` | `float` | `150.0` | Breite eines Knotenkastens. |
| `NODE_HEIGHT` | `float` | `48.0` | Höhe eines Knotenkastens. |
| `DEBUG_WIDTH` | `float` | `280.0` | Breite des Debug-Bereichs rechts. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimGraphEditor(AnimGraphDocument document, Path file, AnimGraphLiveHost host)` | Erzeugt den Editor. | `document`: bearbeitetes Dokument<br>`file`: Datei, in die `save()` schreibt<br>`host`: laufender Graph des Spiels (Vorschau, Debug, Nachladen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AnimGraphDocument document()` | Liefert das Dokument. | – | Dokument | – |
| `AnimGraphDebugView debugView()` | Liefert den Live-Debugger. | – | Viewer | – |
| `boolean isDirty()` | Gibt an, ob ungespeicherte Änderungen vorliegen. | – | `true` bei Änderungen | – |
| `List<String> problems()` | Liefert die Fehler der letzten Prüfung (nach `save()`). | – | Fehlermeldungen | – |
| `void onSaved(Runnable listener)` | Registriert einen Beobachter, der nach jedem erfolgreichen Speichern und Nachladen läuft. | `listener`: Beobachter | – | – |
| `void select(String nodeId)` | Wählt einen Knoten. | `nodeId`: ID oder `null` | – | – |
| `String selectedNode()` | Liefert den gewählten Knoten. | – | ID oder `null` | – |
| `void selectCharacter(int newCharacter)` | Wählt den Charakter für Vorschau und Debug-Anzeige. | `newCharacter`: Index | – | – |
| `int selectedCharacter()` | Liefert den gewählten Charakter. | – | Index | – |
| `float[] previewJoints()` | Liefert die Gelenkpositionen des gewählten Charakters im Modellraum (Live-Vorschau). | – | `x,y,z` je Bone | – |
| `void edit(Consumer<AnimGraphDocument> change)` | Wendet eine Änderung auf das Dokument an und baut die Kästen neu auf. | `change`: Änderung | – | – |
| `void setCondition(String machine, int transition, int condition, String parameter, AnimGraphDocument.Op op, float value)` | Ändert eine Bedingung eines Übergangs. | `machine`: Knoten-ID des Automaten<br>`transition`: Index des Übergangs<br>`condition`: Index der Bedingung<br>`parameter`: Parametername<br>`op`: Operator<br>`value`: Vergleichswert | – | – |
| `void addTransition(String machine, String from, String to, AnimGraphDocument.Condition... conditions)` | Fügt einen Übergang hinzu. | `machine`: Knoten-ID des Automaten<br>`from`: Quellzustand oder `*`<br>`to`: Zielzustand<br>`conditions`: Bedingungen | – | – |
| `void moveNode(String nodeId, double x, double y)` | Verschiebt einen Knoten. | `nodeId`: ID<br>`x`: neue X-Position im Editor<br>`y`: neue Y-Position im Editor | – | – |
| `Rect2f nodeBounds(String nodeId)` | Liefert die Fläche eines Knotenkastens. | `nodeId`: ID | Rechteck oder `null` | – |
| `boolean save()` | Prüft das Dokument gegen den Host, schreibt die Datei atomar und lädt den Graphen im laufenden Spiel nach. | – | `true`, wenn gespeichert und nachgeladen wurde; sonst stehen die Fehler in `problems()` | `IOException`: bei Schreibfehlern |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `AnimGraphLiveHost`

```text
final class AnimGraphLiveHost
```

Laufender Animations-Graph des Spiels mit Austausch im Betrieb (`#4838`): hält die `AnimGraphRuntime`, setzt die Eingabeparameter je Charakter, ruft vor jedem Tick die Treiber des `AnimGraphDocument.Compiled`-Graphen auf (Übergangsbedingungen, Blend-Gewichte, IK-Ziele) und übernimmt einen neu gespeicherten Graphen ohne Neustart. `reload(Path)` liest und übersetzt die Datei auf dem aufrufenden Thread (kein Hänger im Spiel-Tick) und legt das Ergebnis ab; `update(float)` tauscht es zu Beginn des nächsten Ticks aus. Charaktere, Parameterwerte (nach Namen), Clip-Zeiten und der aktive Zustand je Automat (nach Zustandsnamen) bleiben erhalten, es gibt keine Überblendung als Nebenwirkung. Ein fehlerhaftes Dokument lässt den alten Graphen laufen (`lastError()`). Alle lesenden und schreibenden Methoden sind synchronisiert; `update` läuft auf dem Spiel-Thread, `reload` darf von jedem Thread kommen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimGraphLiveHost(SkeletonAsset skeleton, Function<String, PoseSource> clips, int capacity, AnimGraphDocument initial)` | Erzeugt den Host. | `skeleton`: Skelett der Charaktere<br>`clips`: löst Clip-Namen auf<br>`capacity`: größte Charakterzahl<br>`initial`: erster Graph | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean reload(Path file)` | Liest ein gespeichertes Dokument und legt den übersetzten Graphen für den nächsten Tick ab. | `file`: `.kaganim`-Datei | `true`, wenn der neue Graph übernommen wurde; sonst steht der Grund in `lastError()` | – |
| `void reload(AnimGraphDocument document)` | Übersetzt ein Dokument und legt es für den nächsten Tick ab. | `document`: Dokument | – | `IllegalArgumentException`: wenn das Dokument ungültig ist (alter Graph bleibt aktiv) |
| `String lastError()` | Liefert den Grund des letzten fehlgeschlagenen `reload`. | – | Meldung oder `null` | – |
| `int generation()` | Liefert die Nummer des aktiven Graphen (steigt mit jedem Austausch). | – | Generation, beginnend bei 1 | – |
| `long ticks()` | Liefert die Zahl der bisherigen Ticks. | – | Ticks | – |
| `int addCharacter()` | Fügt einen Charakter hinzu. | – | Charakterindex | – |
| `void setInput(int character, String name, float value)` | Setzt einen Eingabeparameter (bleibt über Graph-Austausche erhalten, sofern der Name noch existiert). | `character`: Charakter<br>`name`: Parametername<br>`value`: Wert | – | – |
| `void update(float deltaSeconds)` | Schreitet einen Tick fort: tauscht einen abgelegten Graphen aus, schreibt die Eingaben, ruft die Treiber auf und aktualisiert die Laufzeit. | `deltaSeconds`: Zeitschritt | – | – |
| `AnimGraphLiveHost.DebugFrame debugFrame(int character)` | Liest Zustände und Gewichte eines Charakters konsistent zum letzten Tick. | `character`: Charakter | Momentaufnahme | – |
| `List<String> validate(AnimGraphDocument document)` | Prüft ein Dokument gegen Skelett und Clip-Quelle dieses Hosts. | `document`: Dokument | Fehlermeldungen, leer = gültig | – |
| `AnimGraphDocument.Compiled compiled()` | Liefert den aktiven übersetzten Graphen. | – | Graph mit Treibern | – |
| `AnimGraphRuntime runtime()` | Liefert die aktive Laufzeit (nur auf dem Spiel-Thread verwenden). | – | Laufzeit | – |
| `SkeletonAsset skeleton()` | Liefert das Skelett. | – | Skelett | – |
| `float output(int character, int channel, int bone)` | Liest einen Wert der Ausgabepose eines Charakters (thread-sicher). | `character`: Charakter<br>`channel`: Kanal (`PoseBuffer.TX` …)<br>`bone`: Bone | Wert | – |
| `float[] jointPositions(int character)` | Liefert die Ausgabepose eines Charakters als Modellraum-Gelenkpositionen (Live-Vorschau). | `character`: Charakter | `x,y,z` je Bone | – |
| `PoseBuffer outputBuffer()` | Liefert die Ausgabeposen. | – | Puffer | – |

## `AnimGraphLiveHost.DebugFrame`

```text
static final record AnimGraphLiveHost.DebugFrame
```

Momentaufnahme der Anzeigewerte eines Charakters.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Tick, nach dem die Werte gelten |
| `generation` | `int` | Nummer des aktiven Graphen |
| `clipWeights` | `Map<String, Float>` | Clip-Knoten-ID → effektives Gewicht an der Ausgabepose |
| `machines` | `List<AnimGraphDocument.MachineState>` | Zustand je Automat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DebugFrame(long tick, int generation, Map<String, Float> clipWeights, List<AnimGraphDocument.MachineState> machines)` | – | `tick`<br>`generation`<br>`clipWeights`<br>`machines` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `int generation()` | – | – | – | – |
| `Map<String, Float> clipWeights()` | – | – | – | – |
| `List<AnimGraphDocument.MachineState> machines()` | – | – | – | – |

## `AnimNotifyBlender`

```text
final class AnimNotifyBlender
```

Notify-Auswertung für überblendete Clips (`#4841`), ohne doppelte Auslösung. Alle Clips laufen über eine gemeinsame, kontinuierliche Phase in Umläufen. Ein Notify gilt dabei als Kontakt an seiner normierten Position im Zyklus, sodass etwa ein Fußschritt bei `0.25` in Gehen und Laufen dieselbe Stelle markiert. Ausgelöst wird ausschließlich vom Clip mit dem größten Gewicht; die Phase ist durchgehend monoton, daher wird jeder Kontakt genau einmal passiert und feuert genau einmal, auch beim Wechsel des dominanten Clips und über die Schleifengrenze.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimNotifyBlender(Map<String, AnimNotifyTrack> clips)` | Erzeugt den Auswerter. | `clips`: Clips mit Notify-Spuren in Prioritätsreihenfolge (bei gleichem Gewicht gewinnt der erste) | `IllegalArgumentException`: bei leerer Clipliste |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<AnimNotifyBlender.Contact> advance(double dtSeconds, Map<String, Float> weights)` | Schaltet die Phase um `dtSeconds` weiter und liefert die dabei passierten Kontakte. Ohne Gewicht über null bleibt die Phase stehen und es werden keine Kontakte geliefert. | `dtSeconds`: Zeitschritt in Sekunden (endlich und nicht negativ)<br>`weights`: Gewicht je Clipname (fehlende Namen gelten als 0) | Kontakte in Zeitreihenfolge | `IllegalArgumentException`: bei ungültigem Zeitschritt |
| `double phase()` | Liefert die aktuelle Phase in Umläufen. | – | Phase, monoton steigend | – |

## `AnimNotifyBlender.Contact`

```text
static final record AnimNotifyBlender.Contact
```

Ein ausgelöster Kontakt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `clip` | `String` | Name des dominanten Clips, der den Kontakt ausgelöst hat |
| `id` | `String` | Ereignisname |
| `phase` | `double` | Position des Kontakts in Umläufen, gezählt über den gesamten Ablauf (monoton steigend) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Contact(String clip, String id, double phase)` | – | `clip`<br>`id`<br>`phase` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String clip()` | – | – | – | – |
| `String id()` | – | – | – | – |
| `double phase()` | – | – | – | – |

## `AnimNotifyTrack`

```text
final class AnimNotifyTrack
```

Zeitgesteuerte Ereignisspur (Notifies) eines zyklischen Clips (`#4841`), etwa für Fußschritt-Sounds, VFX-Spawns oder Skript-Callbacks. Ein Ereignis gehört zu einer Position `t` im Intervall `[0, dauer)`. Das Zeitfenster `(von, bis]` liefert jede Position genau einmal pro Umlauf: Die Startzeit selbst zählt nicht, eine Position bei `t = 0` feuert also bei jedem Umlauf-Übertritt genau einmal. Große Zeitschritte, die mehrere Umläufe überspringen, liefern alle dazwischen liegenden Ereignisse in Zeitreihenfolge.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimNotifyTrack(float duration, List<AnimNotifyTrack.Notify> notifies)` | Erzeugt die Spur. Ereignisse werden nach Zeit sortiert übernommen. | `duration`: Dauer eines Umlaufs in Sekunden (größer als null)<br>`notifies`: Ereignisse (dürfen nicht außerhalb von `[0, dauer)` liegen) | `IllegalArgumentException`: bei ungültiger Dauer oder Ereigniszeit |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float duration()` | Liefert die Dauer eines Umlaufs. | – | Dauer in Sekunden | – |
| `List<AnimNotifyTrack.Notify> notifies()` | Liefert die Ereignisse in Zeitreihenfolge. | – | unveränderliche Liste | – |
| `List<AnimNotifyTrack.Event> firedBetween(double from, double to)` | Liefert alle Ereignisse im Fenster `(from, to]`, über Umläufe hinweg gezählt. | `from`: Startzeit in Sekunden (absolut, ab Clip-Start), darf nicht größer als `to` sein<br>`to`: Endzeit in Sekunden (absolut) | Ereignisse in Zeitreihenfolge | `IllegalArgumentException`: bei `from > to` oder nicht endlichen Werten |

## `AnimNotifyTrack.Event`

```text
static final record AnimNotifyTrack.Event
```

Ein tatsächlich ausgelöstes Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Ereignisname |
| `time` | `double` | absolute Zeit in Sekunden, gezählt über alle Umläufe ab Clip-Start |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(String id, double time)` | – | `id`<br>`time` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `double time()` | – | – | – | – |

## `AnimNotifyTrack.Notify`

```text
static final record AnimNotifyTrack.Notify
```

Ein Notify an einer Clip-Zeit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Ereignisname (z. B. `footstep_left`) |
| `time` | `float` | Zeit in Sekunden im Intervall `[0, dauer)` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Notify(String id, float time)` | Validiert die Parameter. | `id`: Ereignisname<br>`time`: Zeit in Sekunden | `IllegalArgumentException`: bei leerem Namen oder nicht endlicher Zeit |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float time()` | – | – | – | – |

## `AotSafeScriptVm`

```text
final class AotSafeScriptVm
```

AOT-sichere Skript-VM (`#5548`): führt vJava-Funktionen über den KIR-Interpreter aus, ohne zur Laufzeit Klassen zu erzeugen oder zu laden. Der Pfad lautet Quelltext → `IrLowering` → `IrVerifier` → `IrInterpreter`; `de.swfdtf.parser.VJavaBytecodeEmitter` wird nicht benötigt. Damit laufen die Skripte dort, wo keine Laufzeit-Klassengenerierung erlaubt ist (iOS, Konsolen, WebAssembly). Die Klasse liegt im Paket `tools`, weil der KIR-Interpreter dort liegt; `core` darf laut Architekturtest nicht von `tools` oder `parser` abhängen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_STEP_LIMIT` | `long` | `5000000` | Standard-Instruktionslimit je Aufruf (Schutz vor Endlosschleifen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AotSafeScriptVm fromSource(String sourceFile, String source)` | Übersetzt einen vJava-Quelltext in KIR und prüft ihn. | `sourceFile`: Dateiname für Diagnosen und Anker, z. B. `"main.vjava"`<br>`source`: vJava-Quelltext mit einem Modul | betriebsbereite VM | `IrVerifier.IrVerificationException`: wenn die erzeugte KIR die Verifikation nicht besteht |
| `KagayakiIr.Module module()` | Liefert das geprüfte KIR-Modul. | – | KIR-Modul | – |
| `Object call(String function, Object... args)` | Ruft eine Funktion mit frischem Interpreterzustand auf. | `function`: Funktionsname<br>`args`: Argumente (`Long`, `Double`, `Boolean`) | Ergebnis (`Long`, `Double`, `Boolean` oder `null` bei `void`) | `IrInterpreter.IrExecutionException`: bei Laufzeitfehlern oder überschrittenem Limit |

## `AssetBatchProcessor`

```text
final class AssetBatchProcessor
```

Stapelverarbeitung von Bildern (Alpha-Trim, Verkleinern, Wandlung nach PNG) mit Sicherung in `.trash/` (`#1282`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetBatchProcessor(Path projectRoot)` | Erzeugt einen Lauf. | `projectRoot`: Projektverzeichnis | `IOException`: wenn `.trash/` nicht anlegbar ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<AssetBatchProcessor.Change> apply(List<String> paths, AssetBatchProcessor.Operation operation, Map<String, int[]> offsets)` | Verarbeitet die Auswahl. | `paths`: Pfade relativ zum Projekt<br>`operation`: Operation<br>`offsets`: Positions-Offsets je Pfad, die um den Trim-Rand nachgeführt werden, oder `null` | Änderungen mit Vorher/Nachher-Größen | `IOException`: bei Lese- oder Schreibfehlern |
| `void undo()` | Stellt alle Originale aus `.trash/` wieder her. | – | – | `IOException`: bei Schreibfehlern |

## `AssetBatchProcessor.Change`

```text
static final record AssetBatchProcessor.Change
```

Ergebnis je Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Zielpfad relativ zum Projekt |
| `bytesBefore` | `long` | Größe vorher |
| `bytesAfter` | `long` | Größe nachher |
| `offsetX` | `int` | abgeschnittener linker Rand |
| `offsetY` | `int` | abgeschnittener oberer Rand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(String path, long bytesBefore, long bytesAfter, int offsetX, int offsetY)` | – | `path`<br>`bytesBefore`<br>`bytesAfter`<br>`offsetX`<br>`offsetY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `long bytesBefore()` | – | – | – | – |
| `long bytesAfter()` | – | – | – | – |
| `int offsetX()` | – | – | – | – |
| `int offsetY()` | – | – | – | – |

## `AssetBatchProcessor.Operation`

```text
static final enum AssetBatchProcessor.Operation
```

Operation.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALPHA_TRIM` | Transparente Ränder abschneiden. |
| `HALVE` | Auf halbe Kantenlänge verkleinern. |
| `TO_PNG` | Nur als PNG neu schreiben. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetBatchProcessor.Operation[] values()` | – | – | – | – |
| `static AssetBatchProcessor.Operation valueOf(String name)` | – | `name` | – | – |

## `AssetBrowserView`

```text
final class AssetBrowserView extends UiNode
```

Virtualisiertes Treffer-Grid des Asset-Browsers (`#1243`): nur die sichtbaren Zellen existieren als Widgets, unabhängig von der Trefferzahl. Mausrad scrollt zeilenweise.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CELL_WIDTH` | `float` | `160.0` | Zellbreite. |
| `CELL_HEIGHT` | `float` | `40.0` | Zellhöhe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetBrowserView(AssetSearchIndex index)` | Erzeugt den Browser mit allen Assets. | `index`: Suchindex | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetSearchIndex.Result apply(AssetSearchIndex.Query query)` | Führt die Abfrage aus und baut das Grid neu auf. | `query`: Abfrage | Ergebnis | – |
| `boolean select(String path)` | Selektiert ein Asset und scrollt es in den sichtbaren Bereich (`#1285`). | `path`: Asset-Pfad | `false`, wenn das Asset nicht unter den Treffern ist | – |
| `String selected()` | Selektiertes Asset. | – | Pfad oder `null` | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `AssetCatalogIndex`

```text
final class AssetCatalogIndex implements AutoCloseable
```

Persistenter Asset-Katalog-Index mit inkrementellem Hash-Scanner (`#1227`). Speichert je Datei unter `assets/` Größe, Änderungszeit, SHA-256, Tags, Bildabmessungen (PNG), Audio-Dauer (WAV) und die Skript-Referenzen (`datei.vjava:zeile`) in einer lokalen binären Datenbank `.kagayaki/asset-catalog.db` (`DurableKvStore`: CRC32C-gesichertes Append-Log, atomare Transaktionen). Ein Scan durchläuft den Projektbaum parallel (Fork-Join je Verzeichnis) nur mit Datei-Attributen; gehasht und analysiert werden ausschließlich Dateien, deren Größe oder Änderungszeit sich geändert hat, und Skripte werden nur bei Änderung neu tokenisiert (`VJavaLexer`). Alle Änderungen eines Scans landen in einer Transaktion. `scanInBackground(Executor)` führt den Delta-Scan asynchron aus. Referenzen werden aus String-Literalen der `LINE`-/`JAVA_BLOCK`-Tokens gewonnen, die einen Asset-Pfad (relativ zum Projekt oder zu `assets/`) benennen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DATABASE_PATH` | `String` | `".kagayaki/asset-catalog.db"` | Relativer Pfad der Katalog-Datenbank im Projekt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetCatalogIndex open(Path projectRoot)` | Öffnet (oder erzeugt) den Katalog eines Projekts und lädt den gespeicherten Stand. | `projectRoot`: Projektwurzel | Katalog | `IOException`: bei Lese- oder Formatfehlern |
| `AssetCatalogIndex.ScanReport scan()` | Führt einen inkrementellen Delta-Scan aus. | – | Scan-Bericht | `IOException`: bei Ein-/Ausgabefehlern |
| `CompletableFuture<AssetCatalogIndex.ScanReport> scanInBackground(Executor executor)` | Führt `scan()` asynchron aus. | `executor`: Hintergrund-Executor | Future des Berichts | – |
| `Optional<AssetCatalogIndex.AssetRecord> get(String path)` | Liefert einen Eintrag. | `path`: Projektpfad, z. B. `assets/bg/park.png` | Eintrag oder leer | – |
| `List<AssetCatalogIndex.AssetRecord> all()` | Liefert alle Einträge sortiert nach Pfad. | – | Einträge | – |
| `int size()` | Liefert die Zahl der Einträge. | – | Anzahl | – |
| `void setTags(String path, Set<String> tags)` | Setzt die Tags eines Assets (persistent). | `path`: Projektpfad<br>`tags`: Tags | – | `IOException`: bei Schreibfehlern |
| `void setTags(Map<String, Set<String>> tagsByPath)` | Setzt die Tags vieler Assets in einer einzigen Transaktion (`#1243`). | `tagsByPath`: Projektpfad zu Tags; hierarchische Tags trennen Ebenen mit `/` | – | `IOException`: bei Schreibfehlern |
| `List<AssetCatalogIndex.AssetRecord> findByTag(String tag)` | Sucht Assets mit einem Tag. | `tag`: Tag | Einträge sortiert nach Pfad | – |
| `List<AssetCatalogIndex.AssetRecord> unreferenced()` | Sucht Assets ohne Skript-Referenz. | – | Einträge sortiert nach Pfad | – |
| `void close()` | – | – | – | `IOException` |

## `AssetCatalogIndex.AssetRecord`

```text
static final record AssetCatalogIndex.AssetRecord
```

Katalogeintrag eines Assets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Projektpfad mit `/`, z. B. `assets/bg/park.png` |
| `size` | `long` | Größe in Byte |
| `modifiedNanos` | `long` | Änderungszeit in Nanosekunden seit 1970 |
| `sha256` | `String` | SHA-256 (hex) |
| `mediaType` | `AssetMetadataInspector.MediaType` | Medientyp |
| `tags` | `Set<String>` | Tags (sortiert) |
| `width` | `int` | Bildbreite oder `-1` |
| `height` | `int` | Bildhöhe oder `-1` |
| `durationSeconds` | `double` | Audio-Dauer oder `-1` |
| `references` | `Set<String>` | referenzierende Skriptstellen `datei.vjava:zeile` (sortiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetRecord(String path, long size, long modifiedNanos, String sha256, AssetMetadataInspector.MediaType mediaType, Set<String> tags, int width, int height, double durationSeconds, Set<String> references)` | Kopiert die Mengen sortiert und unveränderlich. | `path`<br>`size`<br>`modifiedNanos`<br>`sha256`<br>`mediaType`<br>`tags`<br>`width`<br>`height`<br>`durationSeconds`<br>`references` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `long size()` | – | – | – | – |
| `long modifiedNanos()` | – | – | – | – |
| `String sha256()` | – | – | – | – |
| `AssetMetadataInspector.MediaType mediaType()` | – | – | – | – |
| `Set<String> tags()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `double durationSeconds()` | – | – | – | – |
| `Set<String> references()` | – | – | – | – |

## `AssetCatalogIndex.ScanReport`

```text
static final record AssetCatalogIndex.ScanReport
```

Ergebnis eines Scans.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetsScanned` | `int` | gesehene Asset-Dateien |
| `added` | `int` | neu aufgenommene Assets |
| `modified` | `int` | inhaltlich geänderte Assets |
| `removed` | `int` | entfernte Assets |
| `hashed` | `int` | tatsächlich gehashte Dateien |
| `scriptsReparsed` | `int` | neu tokenisierte Skripte |
| `changedPaths` | `List<String>` | hinzugefügte, geänderte oder entfernte Asset-Pfade (sortiert) |
| `elapsedNanos` | `long` | Laufzeit in Nanosekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScanReport(int assetsScanned, int added, int modified, int removed, int hashed, int scriptsReparsed, List<String> changedPaths, long elapsedNanos)` | Kopiert die Pfadliste unveränderlich. | `assetsScanned`<br>`added`<br>`modified`<br>`removed`<br>`hashed`<br>`scriptsReparsed`<br>`changedPaths`<br>`elapsedNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int assetsScanned()` | – | – | – | – |
| `int added()` | – | – | – | – |
| `int modified()` | – | – | – | – |
| `int removed()` | – | – | – | – |
| `int hashed()` | – | – | – | – |
| `int scriptsReparsed()` | – | – | – | – |
| `List<String> changedPaths()` | – | – | – | – |
| `long elapsedNanos()` | – | – | – | – |

## `AssetChecksumVerifier`

```text
final class AssetChecksumVerifier
```

Generates and verifies deterministic SHA-256 asset checksum manifests for all files under `<projectRoot>/assets`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_ALGORITHM` | `String` | `"SHA-256"` | Default hash algorithm used for asset manifests. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetChecksumVerifier()` | Creates a new `AssetChecksumVerifier`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetChecksumVerifier.AssetManifest generateManifest(Path projectRoot)` | Scans `<projectRoot>/assets` and computes a deterministic SHA-256 `AssetManifest`. | `projectRoot`: root directory of the KAGAYAKI project (must not be `null`) | generated `AssetManifest` | `IOException`: if `projectRoot` is not a directory or reading asset files fails |
| `AssetChecksumVerifier.VerificationReport verify(Path projectRoot, AssetChecksumVerifier.AssetManifest manifest)` | Verifies all files currently under `<projectRoot>/assets` against `manifest`. | `projectRoot`: root directory of the KAGAYAKI project (must not be `null`)<br>`manifest`: expected asset checksum manifest (must not be `null`) | `VerificationReport` detailing valid, missing, modified, and unexpected files | `IOException`: if `projectRoot` is not a directory or reading asset files fails |

## `AssetChecksumVerifier.AssetManifest`

```text
static final record AssetChecksumVerifier.AssetManifest
```

Immutable manifest mapping sorted `projectRoot`-relative forward-slash asset paths to hexadecimal digest strings.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `algorithm` | `String` | message digest algorithm name (e.g., `"SHA-256"`) |
| `checksums` | `Map<String, String>` | immutable sorted map of relative asset path to hex digest |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetManifest(String algorithm, Map<String, String> checksums)` | Validates manifest fields and enforces deterministic unmodifiable map ordering. | `algorithm`<br>`checksums` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toJson()` | Serializes this manifest to formatted JSON. | – | JSON representation of this manifest | – |
| `static AssetChecksumVerifier.AssetManifest fromJson(String json)` | Parses an `AssetManifest` from a JSON string. | `json`: JSON manifest payload (must not be `null`) | parsed immutable `AssetManifest` | `IllegalArgumentException`: if `json` is malformed or missing required fields |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String algorithm()` | – | – | – | – |
| `Map<String, String> checksums()` | – | – | – | – |

## `AssetChecksumVerifier.VerificationReport`

```text
static final record AssetChecksumVerifier.VerificationReport
```

Immutable integrity verification report comparing current files under `<projectRoot>/assets` against an expected `AssetManifest`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `validCount` | `int` | number of manifest entries matching on-disk digests |
| `missingFiles` | `List<String>` | immutable sorted list of expected asset paths missing on disk |
| `modifiedFiles` | `List<String>` | immutable sorted list of asset paths whose digest differs from the manifest |
| `unexpectedFiles` | `List<String>` | immutable sorted list of extra asset paths present on disk but absent from the manifest |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerificationReport(int validCount, List<String> missingFiles, List<String> modifiedFiles, List<String> unexpectedFiles)` | Validates report counts and wraps file lists in unmodifiable copies. | `validCount`<br>`missingFiles`<br>`modifiedFiles`<br>`unexpectedFiles` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isIntact()` | Returns `true` when all manifest entries match and no missing, modified, or unexpected asset files were found. | – | `true` if the assets directory matches the manifest completely | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int validCount()` | – | – | – | – |
| `List<String> missingFiles()` | – | – | – | – |
| `List<String> modifiedFiles()` | – | – | – | – |
| `List<String> unexpectedFiles()` | – | – | – | – |

## `AssetImportAssistant`

```text
final class AssetImportAssistant
```

Import-Assistent für gedroppte Bilddateien: `snake_case`-Namen, Tags aus Unterordnern und passende `image`-Deklaration (`#1300`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetImportAssistant()` | Erzeugt den Assistenten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String snakeCase(String name)` | Normalisiert einen Namen ohne Endung zu `snake_case`. | `name`: Rohname | Bezeichner aus `a-z`, `0-9` und `_`, nie leer und nie mit Ziffer beginnend | – |
| `AssetImportAssistant.ImportedAsset importFile(Path dropped, String subfolder, Path projectRoot)` | Kopiert eine Datei unter normalisiertem Namen ins Projekt; vorhandene Dateien werden nie überschrieben. | `dropped`: gedroppte Datei<br>`subfolder`: relativer Ursprungsordner (z. B. `"Characters/Hero"`) oder `""`<br>`projectRoot`: Projektwurzel; Ziel ist `images/...` | Ergebnis mit Deklaration | `IOException`: bei Kopierfehlern |

## `AssetImportAssistant.ImportedAsset`

```text
static final record AssetImportAssistant.ImportedAsset
```

Ergebnis eines Imports.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | angelegte Zieldatei |
| `tags` | `List<String>` | aus den Unterordnern abgeleitete Tags |
| `declaration` | `String` | `image`-Zeile für das Skript |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportedAsset(Path file, List<String> tags, String declaration)` | – | `file`<br>`tags`<br>`declaration` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `List<String> tags()` | – | – | – | – |
| `String declaration()` | – | – | – | – |

## `AssetImportCli`

```text
final class AssetImportCli
```

Headless-Import für CI-Pipelines (`#5646`): `import --all [--fail-on-warning] [--project <dir>]`. Der Lauf importiert jede Quelldatei (PNG, glTF) vollständig über `AssetImporter#execute`, ohne Studio und ohne Schreibzugriffe auf Datenbank oder Sidecars. Exitcode `0` bei Erfolg, `1` bei mindestens einem Importfehler oder (mit `--fail-on-warning`) bei einer Warnung, `2` bei Aufrufsfehlern. Fehler und Warnungen werden zeilenweise nach `err` geschrieben; jede Datei geht mit Dauer und Artefaktgröße in ein `ImportProtocolModel`. Quellen über `MAX_SOURCE_BYTES` werden abgelehnt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `USAGE` | `String` | `"Usage: import --all [--fail-on-warning] [--project <dir>]"` | Aufrufhilfe. |
| `MAX_SOURCE_BYTES` | `long` | `67108864` | Obergrenze je Quelldatei in Bytes (Schutz vor übergroßen Eingaben). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt den CLI-Befehl aus. | `args`: Argumente nach dem Befehlswort `import`<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exitcode | – |
| `static AssetImportCli.Outcome importAll(Path project, boolean failOnWarning, PrintStream out, PrintStream err)` | Importiert alle unterstützten Quelldateien eines Projekts. | `project`: Projektwurzel<br>`failOnWarning`: `true`, damit Warnungen den Lauf scheitern lassen<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Ergebnis mit Exitcode und Protokoll | `IOException`: wenn das Projektverzeichnis nicht gelesen werden kann |

## `AssetImportCli.Outcome`

```text
static final record AssetImportCli.Outcome
```

Ergebnis eines Imports über alle Quellen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exitCode` | `int` | Exitcode nach den CLI-Regeln |
| `assets` | `int` | Anzahl der Quelldateien |
| `errors` | `int` | Anzahl der Importfehler |
| `warnings` | `int` | Anzahl der Warnungen |
| `protocol` | `ImportProtocolModel` | Protokoll je Datei |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Outcome(int exitCode, int assets, int errors, int warnings, ImportProtocolModel protocol)` | Prüft Invarianten. | `exitCode`<br>`assets`<br>`errors`<br>`warnings`<br>`protocol` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int exitCode()` | – | – | – | – |
| `int assets()` | – | – | – | – |
| `int errors()` | – | – | – | – |
| `int warnings()` | – | – | – | – |
| `ImportProtocolModel protocol()` | – | – | – | – |

## `AssetLatencyHistogram`

```text
final class AssetLatencyHistogram
```

Misst Datei-I/O, STB-Dekodierung und `glTexSubImage2D`-Upload getrennt und führt je Phase ein Histogramm zur Ruckel-Diagnose (`#1287`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetLatencyHistogram()` | Erzeugt ein leeres Histogramm. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetLatencyHistogram.Uploader glSubImageUploader()` | Upload per `glTexSubImage2D` in die gebundene 2D-Textur passender Größe; wartet mit `glFinish`, damit die Messung die Übertragung enthält. | – | GL-Uploader | – |
| `CompletableFuture<AssetLatencyHistogram.Decoded> decodeAsync(Path file, Executor executor)` | Liest und dekodiert asynchron. | `file`: Bilddatei<br>`executor`: Hintergrund-Executor | Ergebnis mit getrennten Zeiten | – |
| `AssetLatencyHistogram.Load upload(AssetLatencyHistogram.Decoded decoded, AssetLatencyHistogram.Uploader uploader)` | Lädt ein dekodiertes Bild hoch und verbucht alle drei Phasen. | `decoded`: dekodiertes Bild<br>`uploader`: Upload-Funktion | Messwerte | – |
| `void record(AssetLatencyHistogram.Load load)` | Verbucht eine fertige Messung. | `load`: Messwerte | – | – |
| `long[] counts(AssetLatencyHistogram.Phase phase)` | Klassenzähler einer Phase. | `phase`: Phase | Zähler je Klasse (Obergrenzen 1, 2, 4, 8, 16, 33, 66, 133 ms, Rest) | – |
| `String render()` | Anzeige mit Einzelwerten und Histogramm. | – | Text | – |

## `AssetLatencyHistogram.Decoded`

```text
static final record AssetLatencyHistogram.Decoded
```

Dekodiertes Bild vor dem Upload.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `asset` | `String` | Assetname |
| `rgba` | `byte[]` | RGBA8-Pixel |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `ioNanos` | `long` | Lesedauer |
| `decodeNanos` | `long` | Dekodierdauer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Decoded(String asset, byte[] rgba, int width, int height, long ioNanos, long decodeNanos)` | – | `asset`<br>`rgba`<br>`width`<br>`height`<br>`ioNanos`<br>`decodeNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String asset()` | – | – | – | – |
| `byte[] rgba()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `long ioNanos()` | – | – | – | – |
| `long decodeNanos()` | – | – | – | – |

## `AssetLatencyHistogram.Load`

```text
static final record AssetLatencyHistogram.Load
```

Messwerte eines Ladevorgangs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `asset` | `String` | Assetname |
| `ioNanos` | `long` | Lesedauer |
| `decodeNanos` | `long` | Dekodierdauer |
| `uploadNanos` | `long` | Uploaddauer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Load(String asset, long ioNanos, long decodeNanos, long uploadNanos)` | – | `asset`<br>`ioNanos`<br>`decodeNanos`<br>`uploadNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String format()` | Anzeigezeile. | – | Millisekunden je Phase | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String asset()` | – | – | – | – |
| `long ioNanos()` | – | – | – | – |
| `long decodeNanos()` | – | – | – | – |
| `long uploadNanos()` | – | – | – | – |

## `AssetLatencyHistogram.Phase`

```text
static final enum AssetLatencyHistogram.Phase
```

Ladephase.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IO` | Datei lesen. |
| `DECODE` | STB-Dekodierung. |
| `UPLOAD` | Textur-Upload. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetLatencyHistogram.Phase[] values()` | – | – | – | – |
| `static AssetLatencyHistogram.Phase valueOf(String name)` | – | `name` | – | – |

## `AssetLatencyHistogram.Uploader`

```text
static interface AssetLatencyHistogram.Uploader
```

Lädt dekodierte Pixel in eine Textur (auf dem GL-Thread aufzurufen).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(ByteBuffer rgba, int width, int height)` | Führt den Upload aus. | `rgba`: direkter RGBA8-Puffer<br>`width`: Breite<br>`height`: Höhe | – | – |

## `AssetLicenseRegister`

```text
final class AssetLicenseRegister
```

Lizenz- und Provenienz-Register für Assets (`#1346`): je Asset Urheber, SPDX-Kennung, Herkunfts-URL und Fremd-Kennzeichen. Der Release-Check meldet genutzte Assets ohne vollständigen Eintrag; `creditsText()` erzeugt daraus den Inhalt von `CREDITS.txt` mit allen genutzten Fremdassets.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetLicenseRegister()` | Erzeugt ein leeres Register. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(AssetLicenseRegister.Entry entry)` | Trägt ein Asset ein oder ersetzt den Eintrag. | `entry`: Eintrag | – | – |
| `void markUsed(String assetPath)` | Markiert ein Asset als im Projekt genutzt. | `assetPath`: Projektpfad | – | – |
| `List<String> releaseViolations()` | Release-Check: genutzte Assets ohne Eintrag oder ohne SPDX-Kennung, sortiert nach Pfad. | – | Pfade der beanstandeten Assets | – |
| `String creditsText()` | Erzeugt den Inhalt von `CREDITS.txt`: alle genutzten Fremdassets, sortiert nach Pfad. | – | Textinhalt mit Zeilenumbrüchen `\n` | – |

## `AssetLicenseRegister.Entry`

```text
static final record AssetLicenseRegister.Entry
```

Ein Registereintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetPath` | `String` | Projektpfad des Assets |
| `author` | `String` | Urheber |
| `spdx` | `String` | SPDX-Lizenzkennung, z. B. `CC-BY-4.0` |
| `sourceUrl` | `String` | Herkunfts-URL |
| `foreign` | `boolean` | `true` für Fremdassets, die in `CREDITS.txt` erscheinen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String assetPath, String author, String spdx, String sourceUrl, boolean foreign)` | Prüft die Pflichtfelder. | `assetPath`<br>`author`<br>`spdx`<br>`sourceUrl`<br>`foreign` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String assetPath()` | – | – | – | – |
| `String author()` | – | – | – | – |
| `String spdx()` | – | – | – | – |
| `String sourceUrl()` | – | – | – | – |
| `boolean foreign()` | – | – | – | – |

## `AssetMetadataInspector`

```text
final class AssetMetadataInspector
```

Pure Java asset inspector for KAGAYAKI projects without `java.awt.*` or `javax.imageio.*`. Classifies files under `assets/` into `MediaType` categories and parses binary headers directly for PNG (`IHDR` dimensions) and WAV (`RIFF`/`fmt`/`data` sample rate, channel count, and duration).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetMetadataInspector()` | Creates a new `AssetMetadataInspector`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<AssetMetadataInspector.AssetMetadata> inspectAsset(Path projectRoot, String relativePath)` | Inspects a single asset file located at `relativePath` inside `projectRoot`. | `projectRoot`: root directory of the KAGAYAKI project (must not be `null`)<br>`relativePath`: project-relative asset path (must not be `null` or blank) | `Optional` containing extracted `AssetMetadata`, or empty if the file does not exist | `IOException`: if `projectRoot` is not a directory or reading fails<br>`IllegalArgumentException`: if `relativePath` is blank or escapes `projectRoot` |
| `List<AssetMetadataInspector.AssetMetadata> inspectAll(Path projectRoot)` | Recursively inspects all regular files under `<projectRoot>/assets` and returns them in a sorted, unmodifiable list ordered by `AssetMetadata#relativePath()`. | `projectRoot`: root directory of the KAGAYAKI project (must not be `null`) | sorted unmodifiable list of `AssetMetadata` (empty if `assets/` is absent) | `IOException`: if `projectRoot` is not a directory or filesystem traversal/reading fails |

## `AssetMetadataInspector.AssetMetadata`

```text
static final record AssetMetadataInspector.AssetMetadata
```

Immutable metadata descriptor extracted from a project asset file.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `relativePath` | `String` | forward-slash path relative to `projectRoot` |
| `mediaType` | `AssetMetadataInspector.MediaType` | classified `MediaType` |
| `byteSize` | `long` | file size in bytes (`>= 0`) |
| `widthPx` | `Optional<Integer>` | parsed image width in pixels, if available |
| `heightPx` | `Optional<Integer>` | parsed image height in pixels, if available |
| `sampleRateHz` | `Optional<Integer>` | parsed audio sample rate in Hz, if available |
| `channels` | `Optional<Integer>` | parsed audio channel count, if available |
| `durationSeconds` | `Optional<Double>` | parsed audio duration in seconds, if available |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetMetadata(String relativePath, AssetMetadataInspector.MediaType mediaType, long byteSize, Optional<Integer> widthPx, Optional<Integer> heightPx, Optional<Integer> sampleRateHz, Optional<Integer> channels, Optional<Double> durationSeconds)` | Validates required fields and normalizes optional containers. | `relativePath`<br>`mediaType`<br>`byteSize`<br>`widthPx`<br>`heightPx`<br>`sampleRateHz`<br>`channels`<br>`durationSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String relativePath()` | – | – | – | – |
| `AssetMetadataInspector.MediaType mediaType()` | – | – | – | – |
| `long byteSize()` | – | – | – | – |
| `Optional<Integer> widthPx()` | – | – | – | – |
| `Optional<Integer> heightPx()` | – | – | – | – |
| `Optional<Integer> sampleRateHz()` | – | – | – | – |
| `Optional<Integer> channels()` | – | – | – | – |
| `Optional<Double> durationSeconds()` | – | – | – | – |

## `AssetMetadataInspector.MediaType`

```text
static final enum AssetMetadataInspector.MediaType
```

Coarse media classification for project assets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IMAGE` | Raster image asset (e.g., `.png`, `.jpg`, `.webp`). |
| `AUDIO` | Audio asset (e.g., `.wav`, `.ogg`). |
| `FONT` | Font asset (e.g., `.ttf`, `.otf`). |
| `VIDEO` | Video asset (e.g., `.mp4`, `.webm`, `.ogv`). |
| `OTHER` | Any unrecognized asset file type. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetMetadataInspector.MediaType[] values()` | – | – | – | – |
| `static AssetMetadataInspector.MediaType valueOf(String name)` | – | `name` | – | – |

## `AssetSearchIndex`

```text
final class AssetSearchIndex
```

Speicherindex über den persistenten `AssetCatalogIndex`: hierarchische Tag-Facetten, Medientyp-, Auflösungs- und Dauerfilter sowie fehlertolerante Pfadsuche (`#1243`). Nach dem Aufbau unveränderlich.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetSearchIndex(Collection<AssetCatalogIndex.AssetRecord> records)` | Baut den Index auf. | `records`: Katalogeinträge, z. B. `AssetCatalogIndex#all()` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetSearchIndex.Result search(AssetSearchIndex.Query query)` | Führt eine Abfrage aus. | `query`: Abfrage | Treffer und Facetten | – |

## `AssetSearchIndex.Query`

```text
static final record AssetSearchIndex.Query
```

Kombinierte Abfrage. `null` bzw. leere Mengen und Texte bedeuten „keine Einschränkung“.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Suchwörter; jedes muss (mit Tippfehlertoleranz) im Pfad vorkommen |
| `tagFacets` | `Set<String>` | Tag-Facetten, alle müssen zutreffen; `char` trifft auch `char/lena` |
| `mediaTypes` | `Set<AssetMetadataInspector.MediaType>` | zulässige Medientypen |
| `minWidth` | `Integer` | Mindestbreite oder `null` |
| `maxWidth` | `Integer` | Höchstbreite oder `null` |
| `minHeight` | `Integer` | Mindesthöhe oder `null` |
| `maxHeight` | `Integer` | Höchsthöhe oder `null` |
| `minDurationSeconds` | `Double` | Mindestdauer oder `null` |
| `maxDurationSeconds` | `Double` | Höchstdauer oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Query(String text, Set<String> tagFacets, Set<AssetMetadataInspector.MediaType> mediaTypes, Integer minWidth, Integer maxWidth, Integer minHeight, Integer maxHeight, Double minDurationSeconds, Double maxDurationSeconds)` | – | `text`<br>`tagFacets`<br>`mediaTypes`<br>`minWidth`<br>`maxWidth`<br>`minHeight`<br>`maxHeight`<br>`minDurationSeconds`<br>`maxDurationSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `Set<String> tagFacets()` | – | – | – | – |
| `Set<AssetMetadataInspector.MediaType> mediaTypes()` | – | – | – | – |
| `Integer minWidth()` | – | – | – | – |
| `Integer maxWidth()` | – | – | – | – |
| `Integer minHeight()` | – | – | – | – |
| `Integer maxHeight()` | – | – | – | – |
| `Double minDurationSeconds()` | – | – | – | – |
| `Double maxDurationSeconds()` | – | – | – | – |

## `AssetSearchIndex.Result`

```text
static final record AssetSearchIndex.Result
```

Treffer mit Facetten-Zählern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hits` | `List<AssetCatalogIndex.AssetRecord>` | Treffer, beste zuerst |
| `facetCounts` | `Map<String, Integer>` | Trefferzahl je Facette |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<AssetCatalogIndex.AssetRecord> hits, Map<String, Integer> facetCounts)` | – | `hits`<br>`facetCounts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<AssetCatalogIndex.AssetRecord> hits()` | – | – | – | – |
| `Map<String, Integer> facetCounts()` | – | – | – | – |

## `AssetTagStore`

```text
final class AssetTagStore
```

Key-Value-Tags für Assets mit manueller Zuweisung, Batch-Zuweisung und Auto-Tag-Regeln, persistiert in `.kagayaki/asset-tags.json` (`#1251`). Regeln haben die Form `Glob -> key:value`; `*` und `?` überschreiten kein `/`, `**` beliebig viele Verzeichnisse, Groß-/Kleinschreibung zählt. Regeln wirken in Reihenfolge ihrer Anlage (spätere gewinnen), manuelle Tags schlagen Regel-Tags. Die Datei ist sortiert und ohne Zeitstempel, gleiche Eingaben ergeben also gleiche Bytes. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RELATIVE_PATH` | `String` | `".kagayaki/asset-tags.json"` | Projektrelativer Ablageort. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetTagStore open(Path projectRoot)` | Öffnet den Tag-Speicher eines Projekts. | `projectRoot`: Projektverzeichnis | Speicher (leer, wenn die Datei fehlt) | `IOException`: bei zu großer oder ungültiger Datei |
| `void addRule(AssetTagStore.Rule rule)` | Ergänzt eine Regel; sie wirkt ab dem nächsten Import. | `rule`: Regel | – | – |
| `List<AssetTagStore.Rule> rules()` | Liefert die Regeln. | – | unveränderliche Sicht | – |
| `int onImport(Collection<String> paths)` | Wendet die Regeln auf importierte Assets an und speichert. | `paths`: projektrelative Pfade | Zahl der Assets, die mindestens ein Regel-Tag erhielten | `IOException`: bei Schreibfehlern |
| `void attach(AssetImportPipeline pipeline)` | Lässt die Regeln bei jedem Import der Pipeline automatisch laufen. | `pipeline`: Importpipeline | – | – |
| `void assign(Collection<String> paths, String key, String value)` | Weist mehreren Assets manuell ein Tag zu (Batch). | `paths`: projektrelative Pfade<br>`key`: Schlüssel<br>`value`: Wert | – | `IOException`: bei Schreibfehlern |
| `void remove(Collection<String> paths, String key)` | Entfernt ein Tag (manuell und aus Regeln) von mehreren Assets; ein erneuter Import setzt Regel-Tags wieder. | `paths`: projektrelative Pfade<br>`key`: Schlüssel | – | `IOException`: bei Schreibfehlern |
| `SortedMap<String, String> tags(String path)` | Liefert die wirksamen Tags eines Assets. | `path`: projektrelativer Pfad | Schlüssel → Wert | – |
| `List<String> find(String key, String value)` | Sucht Assets mit einem Tag. | `key`: Schlüssel<br>`value`: Wert | sortierte Pfade | – |

## `AssetTagStore.Rule`

```text
static final record AssetTagStore.Rule
```

Eine Auto-Tag-Regel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `glob` | `String` | projektrelatives Muster |
| `key` | `String` | Tag-Schlüssel |
| `value` | `String` | Tag-Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rule(String glob, String key, String value)` | Prüft die Bestandteile. | `glob`: Muster<br>`key`: Schlüssel<br>`value`: Wert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetTagStore.Rule parse(String text)` | Liest die Textform `assets/bg/night_*.png -> time:night`. | `text`: Regeltext | Regel | `IllegalArgumentException`: bei falscher Form |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String glob()` | – | – | – | – |
| `String key()` | – | – | – | – |
| `String value()` | – | – | – | – |

## `AssetUsageIndex`

```text
final class AssetUsageIndex
```

Bidirektionale Abhängigkeiten zwischen Assets und Labels, Screens, Transforms, LayeredImages (`#1279`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetUsageIndex(VJavaAst.ProjectAst project)` | Baut den Index aus dem Projekt-AST. | `project`: Projekt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<AssetUsageIndex.Usage> usedBy(String asset)` | `Used By`: alle Verwender eines Assets. | `asset`: Asset-Pfad | Verwendungen | – |
| `List<String> dependsOn(String owner)` | `Depends On`: alle Assets einer Szene (Label, Screen, Transform, LayeredImage). | `owner`: Name | Asset-Pfade | – |

## `AssetUsageIndex.Usage`

```text
static final record AssetUsageIndex.Usage
```

Eine Verwendung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | `label`, `screen`, `transform` oder `layeredimage` |
| `owner` | `String` | Name des Verwenders |
| `asset` | `String` | Asset-Pfad |
| `file` | `String` | Skriptdatei |
| `line` | `int` | Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Usage(String kind, String owner, String asset, String file, int line)` | – | `kind`<br>`owner`<br>`asset`<br>`file`<br>`line` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ProjectSearchService.SearchMatch match(Path projectRoot)` | Sprungziel für `StudioWindowController.openSearchMatch`. | `projectRoot`: Projektverzeichnis für relative Pfade | Fundstelle | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `String owner()` | – | – | – | – |
| `String asset()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `AssetUsageView`

```text
final class AssetUsageView extends UiNode
```

Inspektor-Liste `Used By`; ein Klick meldet die Fundstelle zum Springen (`#1279`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ROW_HEIGHT` | `float` | `22.0` | Zeilenhöhe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetUsageView(Consumer<AssetUsageIndex.Usage> onJump)` | Erzeugt die Liste. | `onJump`: Sprungziel, z. B. `u -> studio.openSearchMatch(u.match(root))` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void show(List<AssetUsageIndex.Usage> list)` | Zeigt die Verwendungen. | `list`: Verwendungen | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `AssetVariantResolver`

```text
final class AssetVariantResolver
```

Bedingte Asset-Varianten (`#1351`): Override-Regeln je Zielprofil. Ein Profil (`mobile`, `4k`, `streamer`, `seasonal`) ersetzt einen Basispfad durch eine Variante, ohne Dateien zu kopieren. Die Auflösung ist deterministisch: unbekannte Profile werden abgelehnt, ohne Regel bleibt der Basispfad.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROFILES` | `Set<String>` | – | Erlaubte Zielprofile. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetVariantResolver()` | Erzeugt einen Resolver ohne Regeln. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addRule(AssetVariantResolver.Rule rule)` | Fügt eine Regel hinzu; eine spätere Regel für denselben Basispfad und dasselbe Profil ersetzt die frühere. | `rule`: Regel | – | – |
| `String resolve(String profile, String basePath)` | Wählt den Pfad für ein Asset im aktiven Profil. | `profile`: aktives Zielprofil<br>`basePath`: Basispfad des Assets | Variantenpfad oder `basePath`, wenn keine Regel greift | `IllegalArgumentException`: wenn das Profil unbekannt ist |
| `List<AssetVariantResolver.Rule> rules()` | Liefert alle Regeln in Einfügereihenfolge, zum Anzeigen in der Live-Vorschau. | – | unveränderliche Regelliste | – |

## `AssetVariantResolver.Rule`

```text
static final record AssetVariantResolver.Rule
```

Eine Override-Regel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `basePath` | `String` | Basispfad des Assets |
| `profile` | `String` | Zielprofil |
| `variantPath` | `String` | Pfad der Variante |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rule(String basePath, String profile, String variantPath)` | Prüft Pfade und Profil. | `basePath`<br>`profile`<br>`variantPath` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String basePath()` | – | – | – | – |
| `String profile()` | – | – | – | – |
| `String variantPath()` | – | – | – | – |

## `AstExplorerView`

```text
final class AstExplorerView
```

Explorer-Modell für CST, AST und KIR eines `.vjava`-Skripts (`#5388`). Jeder Knoten trägt seinen Quelltextbereich, sodass ein Klick auf einen Knoten den zugehörigen Quelltext markiert. CST-Knoten sind exakt auf Token-Bereiche abgebildet. AST-Knoten (Labels) und KIR-Funktionen sind auf ihre Quellzeile abgebildet, weil die Positionsdaten dieser Ebenen nur Zeilen liefern. Die Ansicht selbst fehlt: `java.awt` ist verboten, und das Studio hat noch kein Widget für die drei Spalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AstExplorerView(String source)` | Erzeugt einen Explorer für ein Skript. | `source`: Quelltext des `.vjava`-Skripts | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<AstExplorerView.Node> cstNodes()` | Liefert alle CST-Elemente: zuerst die Knoten in Präordnung (Wurzel zuerst), danach die Tokens in Quellreihenfolge. Schlüsselwörter wie `label` sind Tokens. | – | Elemente mit exakten Bereichen | – |
| `List<AstExplorerView.Node> astNodes(Path file)` | Liefert die AST-Knoten auf Label-Ebene. | `file`: Dateipfad, der in den Quellpositionen des AST steht | je Label ein Knoten über seine Quellzeile | – |
| `List<AstExplorerView.Node> kirNodes()` | Liefert die KIR-Funktionen des Skripts. Die KIR-Pipeline versteht die Kernsyntax (`module`, `def`), keine Dialog-Labels; bei Labels wirft sie eine `VJavaParseException`. | – | je Funktion mit Quellposition ein Knoten über ihre Quellzeile | – |
| `String highlightedText(AstExplorerView.Node node)` | Liefert den Quelltext, den ein Klick auf den Knoten markiert. | `node`: Knoten dieses Explorers | Quelltextausschnitt | – |

## `AstExplorerView.Node`

```text
static final record AstExplorerView.Node
```

Ein Knoten im Explorer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pane` | `AstExplorerView.Pane` | Ebene des Knotens |
| `label` | `String` | Anzeigetext |
| `startOffset` | `int` | inklusiver Startoffset im Quelltext |
| `endOffset` | `int` | exklusiver Endoffset im Quelltext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(AstExplorerView.Pane pane, String label, int startOffset, int endOffset)` | Prüft, dass der Bereich gültig ist. | `pane`: Ebene<br>`label`: Anzeigetext<br>`startOffset`: Startoffset<br>`endOffset`: Endoffset | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AstExplorerView.Pane pane()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `int startOffset()` | – | – | – | – |
| `int endOffset()` | – | – | – | – |

## `AstExplorerView.Pane`

```text
static final enum AstExplorerView.Pane
```

Ebenen des Explorers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CST` | Konkreter Syntaxbaum mit Token-Bereichen. |
| `AST` | Abstrakter Syntaxbaum auf Label-Ebene. |
| `KIR` | Zwischensprache des Kompilers, auf Funktionsebene. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AstExplorerView.Pane[] values()` | – | – | – | – |
| `static AstExplorerView.Pane valueOf(String name)` | – | `name` | – | – |

## `AtlasSlicer`

```text
final class AtlasSlicer
```

Raster- und JSON-Atlanten zerlegen, Frames animieren und als `.vjava` exportieren (`#1280`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<AtlasSlicer.Frame> detectGrid(PngImageCodec.Image image)` | Erkennt ein Raster an vollständig transparenten Trennspalten und -zeilen. | `image`: Atlas | Zellen mit Inhalt, zeilenweise | – |
| `static List<AtlasSlicer.Frame> parseJson(String json)` | Liest einen JSON-Atlas (`frames` als Objekt oder Liste mit `frame: {x,y,w,h}`). | `json`: Atlasbeschreibung | Frames in Dateireihenfolge | – |
| `static AtlasSlicer.Frame frameAt(List<AtlasSlicer.Frame> frames, double fps, double seconds)` | Frame der laufenden Vorschau. | `frames`: ausgewählter Bereich<br>`fps`: Bildrate<br>`seconds`: Laufzeit | aktueller Frame | – |
| `static String exportVjava(String name, List<AtlasSlicer.Frame> frames, double fps, int pivotX, int pivotY)` | Exportiert die Auswahl als `transform`: ein Frame ergibt eine `crop`-Definition, mehrere eine Endlosanimation. | `name`: Transform-Name<br>`frames`: Auswahl (nicht leer)<br>`fps`: Bildrate<br>`pivotX`: Pivot in Pixeln relativ zum Frame<br>`pivotY`: Pivot in Pixeln relativ zum Frame | `.vjava`-Quelltext | – |

## `AtlasSlicer.Frame`

```text
static final record AtlasSlicer.Frame
```

Ausschnitt in Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | links |
| `y` | `int` | oben |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `AttachmentFormat`

```text
final enum AttachmentFormat
```

Pixelformate von Render-Attachments im `FrameCapture` (`#4645`) samt Dekodierung der rohen Rücklesebytes (little endian) in `float`-Werte und in eine 8-Bit-Anzeige. `decode(byte[], int, float[])` liefert immer RGBA: fehlende Farbkanäle sind `0`, Alpha `1`; Tiefenformate liefern `(d, d, d, 1)`. sRGB-Formate werden nach linear umgerechnet.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8_UNORM` | 4 × 8 Bit normalisiert, Reihenfolge R G B A. |
| `RGBA8_SRGB` | 4 × 8 Bit, RGB sRGB-kodiert, Alpha linear. |
| `BGRA8_UNORM` | 4 × 8 Bit normalisiert, Reihenfolge B G R A. |
| `R8_UNORM` | Ein 8-Bit-Kanal. |
| `RG8_UNORM` | Zwei 8-Bit-Kanäle. |
| `RGBA16F` | 4 × 16-Bit-Gleitkomma (IEEE binary16). |
| `R16F` | Ein 16-Bit-Gleitkommakanal. |
| `RGBA32F` | 4 × 32-Bit-Gleitkomma. |
| `R32F` | Ein 32-Bit-Gleitkommakanal. |
| `DEPTH32F` | 32-Bit-Gleitkomma-Tiefe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AttachmentFormat[] values()` | – | – | – | – |
| `static AttachmentFormat valueOf(String name)` | – | `name` | – | – |
| `int bytesPerPixel()` | Liefert die Bytes je Pixel. | – | Bytes | – |
| `int channels()` | Liefert die Kanalzahl im Speicher. | – | Kanäle | – |
| `boolean isDepth()` | Gibt an, ob es ein Tiefenformat ist. | – | `true` bei Tiefe | – |
| `boolean isFloat()` | Gibt an, ob die Werte Gleitkommazahlen sind (kein Normalisierungsbereich 0..1). | – | `true` bei Gleitkomma | – |
| `void decode(byte[] data, int pixel, float[] out)` | Dekodiert ein Pixel nach linearem RGBA. | `data`: rohe Bytes (little endian)<br>`pixel`: Pixelindex<br>`out`: vier Werte (R, G, B, A) | – | – |
| `static float srgbToLinear(float v)` | Wandelt einen sRGB-kodierten Wert in linear um. | `v`: kodierter Wert `0..1` | linearer Wert | – |
| `static float linearToSrgb(float v)` | Wandelt einen linearen Wert in sRGB-kodiert um (mit Begrenzung auf `0..1`). | `v`: linearer Wert | kodierter Wert | – |

## `AudioMixdownRegression`

```text
final class AudioMixdownRegression
```

Deterministischer Audio-Regressionstest für gerenderte Mixdown-Puffer (`#3246`): vergleicht das Hann-gefensterte FFT-Betragsspektrum eines gerenderten Puffers mit einem Referenz-Puffer (z. B. aus einer Referenz-WAV) und prüft den Puffer auf Sample-Clipping. Die Spektraldifferenz ist `10·log10(Σ(|R|−|X|)² / Σ|X|²)` über alle Frames (Fenster 2048, Hop 1024) und alle Kanäle; `R` ist das Spektrum des Renderings, `X` das der Referenz. Identische Puffer liefern `FLOOR_DB`. Die Pufferlängen müssen übereinstimmen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SPECTRAL_DIFFERENCE_DB` | `double` | `-60.0` | Obergrenze der Spektraldifferenz in dB (Akzeptanzkriterium: darunter). |
| `MAX_PEAK` | `float` | `0.99` | Obergrenze des Spitzenwerts (Akzeptanzkriterium: nicht überschreiten). |
| `FLOOR_DB` | `double` | `-300.0` | Untergrenze, auf die eine verschwindende Differenz abgebildet wird. |
| `FFT_SIZE` | `int` | `2048` | FFT-Fenstergröße (Zweierpotenz). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioMixdownRegression.Result check(float[] rendered, float[] reference, int channels)` | Prüft ein Rendering gegen eine Referenz. | `rendered`: gerenderte Samples (interleaved)<br>`reference`: Referenz-Samples (interleaved, gleiche Länge)<br>`channels`: Kanalzahl beider Puffer | Prüfergebnis | `IllegalArgumentException`: bei ungleicher Länge, ungültiger Kanalzahl oder nicht-endlichen Samples |
| `static float peak(float[] samples)` | Größter Betrag aller Samples. | `samples`: Samples | Spitzenwert, `NaN`/`Infinity` gelten als `Float#POSITIVE_INFINITY` | – |
| `static int clippedSamples(float[] samples)` | Zählt Samples, deren Betrag `MAX_PEAK` überschreitet (oder nicht endlich ist). | `samples`: Samples | Anzahl geclippter Samples | – |
| `static double spectralDifferenceDb(float[] rendered, float[] reference, int channels)` | Spektraldifferenz zweier gleich langer, interleaved Puffer in dB. | `rendered`: Rendering<br>`reference`: Referenz<br>`channels`: Kanalzahl | `10·log10(Fehlerenergie / Referenzenergie)`, mindestens `FLOOR_DB` | `IllegalArgumentException`: bei ungültiger Kanalzahl, Länge oder wenn die Referenz still ist |

## `AudioMixdownRegression.Result`

```text
static final record AudioMixdownRegression.Result
```

Ergebnis einer Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `spectralDifferenceDb` | `double` | Spektraldifferenz in dB |
| `peak` | `float` | größter Betrag aller Samples des Renderings |
| `clippedSamples` | `int` | Anzahl Samples mit Betrag über `MAX_PEAK` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(double spectralDifferenceDb, float peak, int clippedSamples)` | – | `spectralDifferenceDb`<br>`peak`<br>`clippedSamples` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Ob beide Akzeptanzkriterien erfüllt sind. | – | `true` wenn Differenz unter `-60 dB` und Peak höchstens `0.99f` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double spectralDifferenceDb()` | – | – | – | – |
| `float peak()` | – | – | – | – |
| `int clippedSamples()` | – | – | – | – |

## `AudioPreviewCli`

```text
final class AudioPreviewCli
```

Wandelt eine Audiodatei des Spiels mit dem Decoder der Engine in PCM-WAV um (`#5354`). Das IntelliJ-Plugin spielt damit Ogg-Vorbis-Dateien vor, ohne selbst einen Decoder mitzubringen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Schreibt die dekodierte Eingabe als 16-Bit-WAV. | `args`: Eingabedatei (`.ogg`/`.wav`) und Ausgabedatei | – | `IOException`: wenn Lesen, Dekodieren oder Schreiben scheitert |

## `AudioUnderrunMonitor`

```text
final class AudioUnderrunMonitor
```

Monitor für Stimmenpool, Puffer-Füllstände, DSP-Latenz und Underruns (`#1286`). `monitor` legt sich vor ein `AudioOutputSink`: Jeder Block verlängert die vorgepufferte Spielzeit. Trifft der nächste Block erst nach deren Ende ein, ist das Gerät leergelaufen (Underrun).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioUnderrunMonitor(EngineLogger logger)` | Erzeugt den Monitor mit `System#nanoTime()`. | `logger`: Protokollziel | – |
| `AudioUnderrunMonitor(EngineLogger logger, LongSupplier clock)` | Erzeugt den Monitor mit eigener Uhr. | `logger`: Protokollziel<br>`clock`: Nanosekunden-Uhr | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AudioOutputSink monitor(String channel, AudioOutputSink delegate, int sampleRate)` | Umhüllt ein Ausgabeziel. | `channel`: Kanalname<br>`delegate`: eigentliches Ziel<br>`sampleRate`: Abtastrate in Hz | überwachtes Ziel | – |
| `int sampleSources(Map<String, AudioChannel> pool)` | Zählt die aktiven Quellen des Stimmenpools. | `pool`: Kanäle, z. B. aus `AudioEngine.getChannels()` | Anzahl spielender Kanäle | – |
| `Map<String, AudioUnderrunMonitor.ChannelStats> stats()` | Stand aller Kanäle. | – | Statistik je Kanalname | – |
| `String render()` | Sichtbare Anzeige des Monitors. | – | Textzeilen mit Quellenzahl, Underrun-Zählern, Füllständen und Latenzen | – |

## `AudioUnderrunMonitor.ChannelStats`

```text
static final record AudioUnderrunMonitor.ChannelStats
```

Momentaufnahme eines überwachten Kanals.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `underruns` | `long` | Anzahl Underruns |
| `bufferedNanos` | `long` | aktuell vorgepufferte Spielzeit (Ringpuffer-Füllstand) |
| `maxWriteNanos` | `long` | längste Dauer einer Blockübergabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChannelStats(long underruns, long bufferedNanos, long maxWriteNanos)` | – | `underruns`<br>`bufferedNanos`<br>`maxWriteNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long underruns()` | – | – | – | – |
| `long bufferedNanos()` | – | – | – | – |
| `long maxWriteNanos()` | – | – | – | – |

## `AuthenticodeSigner`

```text
final class AuthenticodeSigner
```

Authenticode-Signatur (SHA-256, RSA) mit RFC-3161-Zeitstempel für `.exe`/`.dll` in reinem Java, lauffähig auf Linux, macOS und Windows (`#2832`). `sign` hängt die PKCS#7-Signatur als `WIN_CERTIFICATE` an die PE-Datei; `verify` prüft sie ohne Netzzugriff (keine Sperrlisten): PE-Digest, Signatur, Zeitstempel-Token, Signaturkette zum Zeitstempelzeitpunkt und TSA-Kette zum Prüfzeitpunkt. Damit bleibt die Signatur nach Ablauf des Blattzertifikats gültig. `.msi`-Installer (OLE-Container) signiert diese Klasse nicht ; dafür liefert `externalCommand` den Aufruf von `osslsigncode` bzw. `signtool`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AuthenticodeSigner.Timestamper http(URI url)` | Zeitstempeldienst über HTTP. | `url`: Adresse der TSA | Timestamper | – |
| `static void sign(Path exe, PrivateKey key, List<X509Certificate> chain, AuthenticodeSigner.Timestamper timestamper)` | Signiert eine PE-Datei an Ort und Stelle. | `exe`: unsignierte `.exe`/`.dll`<br>`key`: RSA-Schlüssel<br>`chain`: Zertifikatskette, Blatt zuerst<br>`timestamper`: Zeitstempeldienst oder `null` (dann läuft die Signatur mit dem Zertifikat ab) | – | `IOException`: bei ungültiger PE-Datei oder TSA-Fehlern<br>`GeneralSecurityException`: bei Signaturfehlern |
| `static AuthenticodeSigner.Verification verify(Path exe, Set<X509Certificate> anchors, Instant at)` | Prüft eine signierte PE-Datei ohne Netzzugriff. | `exe`: signierte Datei<br>`anchors`: vertrauenswürdige Wurzelzertifikate (Signatur und TSA)<br>`at`: Prüfzeitpunkt | Ergebnis | `IOException`: bei beschädigter Datei oder Struktur<br>`GeneralSecurityException`: bei jeder ungültigen Signatur, Kette oder Abweichung |
| `static List<String> externalCommand(boolean windows, Path input, Path output, Path pkcs12, Path passFile, URI tsa)` | Aufruf eines externen Werkzeugs, z. B. für `.msi`-Installer. | `windows`: `true`: `signtool` mit Zertifikat aus `pkcs12`; sonst `osslsigncode`<br>`input`: Eingabedatei<br>`output`: Ausgabedatei (`osslsigncode`; `signtool` signiert `input` selbst)<br>`pkcs12`: Zertifikat samt Schlüssel<br>`passFile`: Datei mit dem Kennwort (nur `osslsigncode`; `signtool` fragt selbst)<br>`tsa`: Zeitstempeldienst | Kommandozeile | – |

## `AuthenticodeSigner.Timestamper`

```text
static interface AuthenticodeSigner.Timestamper
```

Liefert zu einer RFC-3161-Anfrage (DER) die Antwort (DER).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] timestamp(byte[] request)` | Fordert einen Zeitstempel an. | `request`: `TimeStampReq` | `TimeStampResp` | `IOException`: bei Übertragungsfehlern |

## `AuthenticodeSigner.Verification`

```text
static final record AuthenticodeSigner.Verification
```

Ergebnis einer erfolgreichen Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `signer` | `X509Certificate` | Signaturzertifikat |
| `timestamp` | `Instant` | Zeitpunkt aus dem Zeitstempel oder `null` |
| `authority` | `X509Certificate` | TSA-Zertifikat oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Verification(X509Certificate signer, Instant timestamp, X509Certificate authority)` | – | `signer`<br>`timestamp`<br>`authority` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `X509Certificate signer()` | – | – | – | – |
| `Instant timestamp()` | – | – | – | – |
| `X509Certificate authority()` | – | – | – | – |

## `AutomatedPlaythroughRunner`

```text
final class AutomatedPlaythroughRunner
```

Headless automated QA runner that executes a KAGAYAKI `.vjava` project through `ScriptRuntime` without opening a window, automatically advancing dialogue, selecting menu choices, submitting text inputs, and advancing timed pauses.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AutomatedPlaythroughRunner()` | Creates a new `AutomatedPlaythroughRunner`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AutomatedPlaythroughRunner.PlaythroughReport run(VJavaAst.ProjectAst project, AutomatedPlaythroughRunner.ChoiceStrategy strategy, int maxSteps)` | Runs an automated headless playthrough against a scanned `VJavaAst.ProjectAst`. | `project`: parsed project AST (must not be `null`)<br>`strategy`: choice selection strategy (must not be `null`)<br>`maxSteps`: maximum interaction steps before aborting (`> 0`) | immutable `PlaythroughReport` summarizing execution and label coverage | – |
| `AutomatedPlaythroughRunner.PlaythroughReport run(Path projectDir, AutomatedPlaythroughRunner.ChoiceStrategy strategy, int maxSteps)` | Scans the KAGAYAKI project at `projectDir` and runs an automated headless playthrough. | `projectDir`: root directory of the KAGAYAKI project (must not be `null`)<br>`strategy`: choice selection strategy (must not be `null`)<br>`maxSteps`: maximum interaction steps before aborting (`> 0`) | immutable `PlaythroughReport` summarizing execution and label coverage | – |

## `AutomatedPlaythroughRunner.ChoiceStrategy`

```text
static final enum AutomatedPlaythroughRunner.ChoiceStrategy
```

Strategy used to select an enabled choice when encountering `ScriptRuntime.Status#WAITING_MENU`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FIRST_CHOICE` | Always selects the first visible and enabled menu option. |
| `LAST_CHOICE` | Always selects the last visible and enabled menu option. |
| `ROUND_ROBIN` | Cycles across visible and enabled options based on cumulative choices taken. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AutomatedPlaythroughRunner.ChoiceStrategy[] values()` | – | – | – | – |
| `static AutomatedPlaythroughRunner.ChoiceStrategy valueOf(String name)` | – | `name` | – | – |

## `AutomatedPlaythroughRunner.PlaythroughReport`

```text
static final record AutomatedPlaythroughRunner.PlaythroughReport
```

Summary report produced by an automated headless playthrough.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `endedCleanly` | `boolean` | `true` if execution reached `ScriptRuntime.Status#ENDED` |
| `stepsExecuted` | `int` | number of interaction steps executed during the run |
| `dialogueCount` | `int` | total number of dialogue prompts advanced |
| `choicesTaken` | `int` | total number of menu choices selected |
| `visitedLabels` | `Set<String>` | unmodifiable set of distinct script labels visited during execution |
| `labelCoveragePercent` | `double` | percentage of project labels visited (`0.0..100.0`) |
| `terminationReason` | `Optional<String>` | optional explanation when the playthrough did not end cleanly |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlaythroughReport(boolean endedCleanly, int stepsExecuted, int dialogueCount, int choicesTaken, Set<String> visitedLabels, double labelCoveragePercent, Optional<String> terminationReason)` | Validates playthrough metrics and normalizes label set. | `endedCleanly`<br>`stepsExecuted`<br>`dialogueCount`<br>`choicesTaken`<br>`visitedLabels`<br>`labelCoveragePercent`<br>`terminationReason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean endedCleanly()` | – | – | – | – |
| `int stepsExecuted()` | – | – | – | – |
| `int dialogueCount()` | – | – | – | – |
| `int choicesTaken()` | – | – | – | – |
| `Set<String> visitedLabels()` | – | – | – | – |
| `double labelCoveragePercent()` | – | – | – | – |
| `Optional<String> terminationReason()` | – | – | – | – |

## `BlockScriptBridge`

```text
final class BlockScriptBridge
```

Blockmodell für einfache vJava-Skripte mit Konvertierung in beide Richtungen (`#5412`). Unterstützt Erzähltext und Sprechzeilen, Ganzzahlvariablen (setzen, ändern, vergleichen), Menüs, Sprünge und Ende. Jedes Label endet mit `Jump` oder `End`. `toScript` erzeugt vJava-Text, `fromScript` liest ihn (oder gleichartige Skripte) zurück und lehnt alles außerhalb der Teilsprache ab. `run` führt ein Blockprogramm direkt aus, ohne den Umweg über Text. Die grafische Block-Oberfläche ist nicht Teil dieser Klasse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String toScript(BlockScriptBridge.Program program)` | Erzeugt vJava-Text. | `program`: Blockprogramm | Skript | – |
| `static BlockScriptBridge.Program fromScript(String source)` | Liest ein Skript in Blöcke ein. | `source`: vJava-Text | Blockprogramm | `IllegalArgumentException`: bei Konstrukten außerhalb der Teilsprache |
| `static BlockScriptBridge.Trace run(BlockScriptBridge.Program program, IntUnaryOperator chooser)` | Führt ein Blockprogramm aus. | `program`: Programm<br>`chooser`: liefert zur Optionszahl den gewählten Index | Protokoll | `IllegalStateException`: nach mehr als `{@value #MAX_BLOCKS}` ausgeführten Blöcken |

## `BlockScriptBridge.Block`

```text
static sealed interface BlockScriptBridge.Block
```

Ein Block.

## `BlockScriptBridge.ChangeVar`

```text
static final record BlockScriptBridge.ChangeVar implements BlockScriptBridge.Block
```

Variable erhöhen oder verringern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Variablenname |
| `delta` | `int` | Änderung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChangeVar(String name, int delta)` | Prüft den Namen. | `name`<br>`delta` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int delta()` | – | – | – | – |

## `BlockScriptBridge.Comparison`

```text
static final enum BlockScriptBridge.Comparison
```

Vergleichsoperator.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EQ` | Gleich. |
| `NE` | Ungleich. |
| `LT` | Kleiner. |
| `LE` | Kleiner-gleich. |
| `GT` | Größer. |
| `GE` | Größer-gleich. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BlockScriptBridge.Comparison[] values()` | – | – | – | – |
| `static BlockScriptBridge.Comparison valueOf(String name)` | – | `name` | – | – |

## `BlockScriptBridge.End`

```text
static final record BlockScriptBridge.End implements BlockScriptBridge.Block
```

Ende der Story.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `End()` | – | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |

## `BlockScriptBridge.If`

```text
static final record BlockScriptBridge.If implements BlockScriptBridge.Block
```

Verzweigung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Variablenname |
| `comparison` | `BlockScriptBridge.Comparison` | Operator |
| `value` | `int` | Vergleichswert |
| `then` | `List<BlockScriptBridge.Block>` | Blöcke bei wahr |
| `otherwise` | `List<BlockScriptBridge.Block>` | Blöcke bei falsch (darf leer sein) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `If(String name, BlockScriptBridge.Comparison comparison, int value, List<BlockScriptBridge.Block> then, List<BlockScriptBridge.Block> otherwise)` | Prüft den Namen und kopiert die Listen. | `name`<br>`comparison`<br>`value`<br>`then`<br>`otherwise` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `BlockScriptBridge.Comparison comparison()` | – | – | – | – |
| `int value()` | – | – | – | – |
| `List<BlockScriptBridge.Block> then()` | – | – | – | – |
| `List<BlockScriptBridge.Block> otherwise()` | – | – | – | – |

## `BlockScriptBridge.Jump`

```text
static final record BlockScriptBridge.Jump implements BlockScriptBridge.Block
```

Sprung zu einem Label.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Jump(String label)` | Prüft den Namen. | `label` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |

## `BlockScriptBridge.Menu`

```text
static final record BlockScriptBridge.Menu implements BlockScriptBridge.Block
```

Auswahlmenü.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `options` | `List<BlockScriptBridge.Option>` | Optionen (nicht leer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Menu(List<BlockScriptBridge.Option> options)` | Kopiert die Optionen. | `options` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<BlockScriptBridge.Option> options()` | – | – | – | – |

## `BlockScriptBridge.Option`

```text
static final record BlockScriptBridge.Option
```

Menüoption.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Beschriftung |
| `body` | `List<BlockScriptBridge.Block>` | Blöcke der Option (nicht leer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Option(String text, List<BlockScriptBridge.Block> body)` | Prüft und kopiert. | `text`<br>`body` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `List<BlockScriptBridge.Block> body()` | – | – | – | – |

## `BlockScriptBridge.Program`

```text
static final record BlockScriptBridge.Program
```

Blockprogramm.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `variables` | `Map<String, Integer>` | Startwerte der Variablen in Reihenfolge |
| `labels` | `Map<String, List<BlockScriptBridge.Block>>` | Label auf Blöcke in Reihenfolge; Start ist `start` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Program(Map<String, Integer> variables, Map<String, List<BlockScriptBridge.Block>> labels)` | Prüft die Struktur. | `variables`<br>`labels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Integer> variables()` | – | – | – | – |
| `Map<String, List<BlockScriptBridge.Block>> labels()` | – | – | – | – |

## `BlockScriptBridge.Say`

```text
static final record BlockScriptBridge.Say implements BlockScriptBridge.Block
```

Dialogzeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speaker` | `String` | Sprecher-Kürzel oder `null` für Erzähltext |
| `text` | `String` | Text ohne Anführungszeichen, Backslash, Klammern und Zeilenumbrüche |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Say(String speaker, String text)` | Prüft Sprecher und Text. | `speaker`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speaker()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `BlockScriptBridge.SetVar`

```text
static final record BlockScriptBridge.SetVar implements BlockScriptBridge.Block
```

Variable setzen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Variablenname |
| `value` | `int` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SetVar(String name, int value)` | Prüft den Namen. | `name`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int value()` | – | – | – | – |

## `BlockScriptBridge.Trace`

```text
static final record BlockScriptBridge.Trace
```

Ablaufprotokoll eines Blockprogramms.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `events` | `List<String>` | Dialogzeilen (`sprecher:text`) und Menüs (`menu:[a, b]`) in Reihenfolge |
| `variables` | `Map<String, Integer>` | Endbelegung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Trace(List<String> events, Map<String, Integer> variables)` | – | `events`<br>`variables` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> events()` | – | – | – | – |
| `Map<String, Integer> variables()` | – | – | – | – |

## `BootstrappedCompiler`

```text
final class BootstrappedCompiler
```

Selbst-gehostete Stufe des vJava-Kern-Compilers mit Bootstrap (`#5415`). Umfang: In vJava geschrieben ist nur die lexikalische Stufe (Kommentare, Leerraum, Zeichenketten); Parser, Typprüfung und Ausführung bleiben Java. Stage&nbsp;1 ist der vom bestehenden Java-Compiler übersetzte Originalquelltext. Stage&nbsp;n+1 entsteht, indem Stage&nbsp;n den Originalquelltext verarbeitet und der bestehende Compiler das Ergebnis übersetzt. Stage&nbsp;2 und Stage&nbsp;3 müssen bitidentisch ausgeben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BootstrappedCompiler(String compilerSource)` | Übersetzt einen Compiler-Quelltext mit dem bestehenden Compiler. | `compilerSource`: vJava-Quelltext mit Modul `boot` und Funktion `compile` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String source()` | Liefert den ausgelieferten vJava-Quelltext der Compilerstufe. | – | Quelltext | – |
| `String compile(String input)` | Verarbeitet Quelltext mit dieser Stufe. | `input`: vJava-Quelltext | kanonischer Quelltext | – |
| `static BootstrappedCompiler.Bootstrap bootstrap(String compilerSource)` | Führt den dreistufigen Bootstrap aus. | `compilerSource`: vJava-Quelltext der Compilerstufe | Ausgaben aller Stufen | – |

## `BootstrappedCompiler.Bootstrap`

```text
static final record BootstrappedCompiler.Bootstrap
```

Ergebnis eines Bootstraps.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stage1` | `String` | Ausgabe von Stage 1 (Eingabe: Originalquelltext) |
| `stage2` | `String` | Ausgabe von Stage 2 |
| `stage3` | `String` | Ausgabe von Stage 3 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Bootstrap(String stage1, String stage2, String stage3)` | – | `stage1`<br>`stage2`<br>`stage3` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean reproducible()` | Prüft den Fixpunkt. | – | ob Stage 2 und Stage 3 bitidentisch ausgeben | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String stage1()` | – | – | – | – |
| `String stage2()` | – | – | – | – |
| `String stage3()` | – | – | – | – |

## `BsDiff`

```text
final class BsDiff
```

Binärdelta nach dem bsdiff-4-Algorithmus von Colin Percival in reinem Java (`#2827`). Suffix-Array des alten Puffers per `qsufsort` (Larsson–Sadakane), dann die bsdiff-Heuristik aus approximativen Übereinstimmungen: Steuer-Tripel `(diffLen, extraLen, oldSeek)`, ein Differenzblock (byteweise `neu − alt`, meist fast null) und ein Extrablock (neue Bytes). Abweichend vom Original-Container `BSDIFF40` werden die drei Blöcke mit Deflate statt bzip2 komprimiert: "KBSDIFF1" · u64 newSize · u32 ctrlLen · u32 diffLen · u32 extraLen · deflate(ctrl) · deflate(diff) · deflate(extra)

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] diff(byte[] oldData, byte[] newData)` | Berechnet ein Delta von `oldData` nach `newData`. | `oldData`: alter Inhalt<br>`newData`: neuer Inhalt | Delta im Format `KBSDIFF1` | – |
| `static byte[] patch(byte[] oldData, byte[] patch)` | Wendet ein Delta an. | `oldData`: alter Inhalt<br>`patch`: Delta im Format `KBSDIFF1` | neuer Inhalt | `IOException`: wenn das Delta beschädigt ist oder nicht zum alten Inhalt passt |

## `BuildModule`

```text
final enum BuildModule
```

Baustein einer Cross-Build-Distribution mit den Betriebssystemen, auf denen er lauffähig ist (`#5426`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ENGINE_CORE` | Engine-Kern (`de.swfdtf.core`, `state`, `math`, `ecs`, `physics`). |
| `SCRIPT_RUNTIME` | vJava-Lexer, -Parser und Interpreter ohne Laufzeit-`javac`. |
| `JAVA_BLOCK_COMPILER` | In-Memory-`javac` für `@->{ … }<<`-Blöcke (`javax.tools`, nur volle JDK-Laufzeit). |
| `RENDER_GL33` | `Gl33RenderDevice`. |
| `RENDER_GLES3` | `Gles3RenderDevice`. |
| `RENDER_WEBGL2` | `WebGl2RenderDevice`. |
| `LWJGL_GLFW` | LWJGL GLFW (Fenster, Input). |
| `LWJGL_OPENGL` | LWJGL OpenGL-Bindings. |
| `LWJGL_OPENAL` | LWJGL OpenAL (Audio). |
| `LWJGL_STB` | LWJGL STB (Bild-/Font-/Vorbis-Dekodierung, auch als Android-JNI). |
| `AUDIO_WEBAUDIO` | Web-Audio-Ausgabe. |
| `AUDIO_AAUDIO` | AAudio-Ausgabe (Android). |
| `VFS_HTTP` | `HttpVfsSource` als `res://`-Quelle. |
| `VFS_VPAK` | `.vpak`-Archivquelle. |
| `STUDIO_TOOLS` | Studio-IDE und Entwicklerwerkzeuge. |
| `GIT_CLI` | Git-CLI-Anbindung des Studios. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BuildModule[] values()` | – | – | – | – |
| `static BuildModule valueOf(String name)` | – | `name` | – | – |
| `Set<TargetTriple.Os> supportedOs()` | Unterstützte Betriebssysteme. | – | unveränderliche Menge | – |
| `boolean supports(TargetTriple triple)` | Prüft die Lauffähigkeit auf einem Ziel. | `triple`: Ziel | `true`, wenn das Modul auf dem Ziel lauffähig ist | – |
| `String id()` | Modul-ID im Build-Plan (z. B. `render-webgl2`). | – | ID in Kleinbuchstaben mit Bindestrichen | – |

## `CapturingRenderDevice`

```text
final class CapturingRenderDevice implements RenderDevice
```

`RenderDevice`-Dekorierer, der Einreichungen eines Frames als `FrameCapture` aufzeichnet (`#4645`): jede `submit` wird zu einem Pass mit dem Render-Target als Attachment `color`, jedes `RenderCommandBuffer.DrawTriangles` zu einem Draw. Außerhalb von `beginCapture`/`endCapture` reicht er nur an das Backend weiter.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CapturingRenderDevice(RenderDevice delegate)` | Erzeugt den Dekorierer. | `delegate`: das eigentliche Backend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginCapture(String label)` | Beginnt die Aufzeichnung eines Frames. | `label`: Name | – | – |
| `FrameCapture endCapture()` | Beendet die Aufzeichnung. | – | das Capture | – |
| `String backendName()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |
| `int maxTextureSize()` | – | – | – | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | – | `format` | – | – |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | – | `commands`<br>`target` | – | – |

## `CardDeckbuilderStarter`

```text
final class CardDeckbuilderStarter
```

Spielkern und Vorlagen-Generator des Starter-Templates `CARD_DECKBUILDER` (`#3038`): 18 Starter-Karten, ein Lauf aus drei Gegner-Begegnungen, einer Pfad-Auswahlkarte (Kartenshop oder Rastroute) und einem Bosskampf. Jeder Kampf läuft über `CardCombatEngine`; ein Zug ist nach `MAX_TURNS_PER_COMBAT` Zügen zwangsweise beendet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_TURNS_PER_COMBAT` | `int` | `50` | Obergrenze der Züge je Kampf; verhindert hängende Züge. |
| `START_HP` | `int` | `30` | Startlebenspunkte des Helden über den ganzen Lauf. |
| `START_GOLD` | `int` | `50` | Startgold für den Kartenshop. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CardDeckbuilderStarter()` | Erzeugt den Spielkern. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<CardCombatEngine.Card> starterDeck()` | Liefert die 18 Starter-Karten. | – | Startdeck | – |
| `CardDeckbuilderStarter.RunResult playRun(long seed)` | Spielt einen kompletten Lauf bis Sieg oder Niederlage. | `seed`: Seed für Mischen und Pfad-Auswahl | Ergebnis des Laufs | `IllegalStateException`: wenn ein Kampf die Zugobergrenze überschreitet |

## `CardDeckbuilderStarter.Node`

```text
static final enum CardDeckbuilderStarter.Node
```

Knoten im Laufpfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ENCOUNTER` | Gegner-Begegnung. |
| `PATH_CHOICE` | Pfad-Auswahl: Kartenshop oder direkt weiter zum nächsten Kampf. |
| `BOSS` | Bosskampf am Ende des Laufs. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CardDeckbuilderStarter.Node[] values()` | – | – | – | – |
| `static CardDeckbuilderStarter.Node valueOf(String name)` | – | `name` | – | – |

## `CardDeckbuilderStarter.RunResult`

```text
static final record CardDeckbuilderStarter.RunResult
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `outcome` | `CardCombatEngine.Outcome` | `Outcome#WON` oder `Outcome#LOST` |
| `combatsWon` | `int` | gewonnene Kämpfe |
| `turns` | `int` | gespielte Züge über alle Kämpfe |
| `heroHp` | `int` | verbleibende Lebenspunkte des Helden |
| `deckSize` | `int` | Deckgröße am Ende |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RunResult(CardCombatEngine.Outcome outcome, int combatsWon, int turns, int heroHp, int deckSize)` | – | `outcome`<br>`combatsWon`<br>`turns`<br>`heroHp`<br>`deckSize` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CardCombatEngine.Outcome outcome()` | – | – | – | – |
| `int combatsWon()` | – | – | – | – |
| `int turns()` | – | – | – | – |
| `int heroHp()` | – | – | – | – |
| `int deckSize()` | – | – | – | – |

## `CardDeckbuilderStarter.RunSession`

```text
static final class CardDeckbuilderStarter.RunSession
```

Schrittweise spielbare Run-Sitzung für `@->{ ... }<<`-Skriptblöcke mit Save/Load-sicherer Serialisierung im `StateStore` (`#3038`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RunSession(long runSeed)` | Erzeugt einen neuen Deckbuilder-Lauf mit den 18 Starter-Karten. | `runSeed`: deterministischer Seed dieses Laufs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CardDeckbuilderStarter.RunSession fromState(StateStore state)` | Stellt eine Run-Sitzung aus dem `StateStore` wieder her oder beginnt einen neuen Lauf. | `state`: Spielzustand | wiederhergestellte oder neue Sitzung | – |
| `boolean buyShopCard(String cardId, int price)` | Kauft eine Karte aus dem Kartenshop und schließt die Pfad-Auswahl ab. | `cardId`: Karten-ID (`"heavy_strike"` oder `"guard"`)<br>`price`: Goldkosten | `true`, wenn gekauft | – |
| `void leaveShop()` | Verlässt den Kartenshop ohne Kauf. | – | – | – |
| `void restAtCamp(int heal)` | Rastet auf der Alternativroute und heilt bis `START_HP`. | `heal`: Heilmenge (`>= 0`) | – | – |
| `CardCombatEngine.Outcome fightCurrentEncounter(String strategy)` | Führt die aktuelle Begegnung (Begegnung 1 bis 3 oder Bosskampf) über `CardCombatEngine` aus. | `strategy`: Spielstrategie (`"AGGRESSIVE"`, `"DEFENSIVE"` oder `"BALANCED"`) | Ausgang des Laufs nach diesem Kampf | – |
| `void syncToStage(StateStore state, SceneController scene)` | Überträgt den Laufzustand in den `StateStore` und aktualisiert Bühnen-Sprites. | `state`: Spielzustand<br>`scene`: Bühnencontroller (optional `null`) | – | – |
| `CardCombatEngine.Outcome outcome()` | Liefert den aktuellen Ausgang. | – | Ausgang | – |
| `int combatsWon()` | Liefert die Anzahl gewonnener Kämpfe. | – | Siege | – |
| `int totalTurns()` | Liefert die gespielten Züge. | – | Züge | – |
| `int heroHp()` | Liefert die aktuellen Lebenspunkte. | – | Lebenspunkte | – |
| `int gold()` | Liefert das aktuelle Gold. | – | Gold | – |
| `int deckSize()` | Liefert die aktuelle Deckgröße. | – | Karten im Deck | – |
| `String currentNode()` | Liefert den aktuellen Knoten. | – | Knotenname | – |
| `boolean conservationVerified()` | Gibt an, ob der Kartenerhaltungssatz in jedem Zug gewahrt blieb. | – | `true` bei gewahrter Invariante | – |
| `CardDeckbuilderStarter.RunResult toRunResult()` | Wandelt die Sitzung in ein `RunResult` um. | – | Ergebnis | – |

## `ChurnHeatMap`

```text
final class ChurnHeatMap
```

Färbt Dateien nach Git-Churn im gewählten Zeitfenster ein (`#1367`, Datenmodell). Eingabe ist die Ausgabe von `git log --name-only --format=@%ct`: je Commit eine Zeile `@<Unix-Sekunden>` gefolgt von den geänderten Pfaden und einer Leerzeile. Nur Dateien mit mindestens einem Commit im Fenster `[now - window, now]` erhalten eine Stufe von 1 bis `LEVELS`; alle anderen fehlen in der Karte und bleiben ungefärbt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LEVELS` | `int` | `4` | Höchste Heat-Stufe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ChurnHeatMap.Commit> parseGitLog(String output)` | Liest die Ausgabe von `git log --name-only --format=@%ct`. | `output`: Ausgabe des Git-Befehls | Commits in Eingabereihenfolge | `IllegalArgumentException`: wenn ein Pfad vor dem ersten Commit steht oder der Zeitstempel fehlt |
| `static Map<String, ChurnHeatMap.Heat> heat(List<ChurnHeatMap.Commit> commits, Instant now, Duration window)` | Berechnet die Heat-Stufen aller Dateien mit Commits im Fenster. | `commits`: Commits, beliebige Reihenfolge<br>`now`: Bezugszeitpunkt (Fensterende)<br>`window`: Fensterlänge, etwa `Duration.ofDays(7)` | Heat je Datei; ohne Treffer leer | – |

## `ChurnHeatMap.Commit`

```text
static final record ChurnHeatMap.Commit
```

Ein Commit mit Zeitpunkt und geänderten Pfaden.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `time` | `Instant` | Commit-Zeitpunkt |
| `files` | `List<String>` | geänderte Pfade |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Commit(Instant time, List<String> files)` | Macht die Dateiliste unveränderlich. | `time`<br>`files` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Instant time()` | – | – | – | – |
| `List<String> files()` | – | – | – | – |

## `ChurnHeatMap.Heat`

```text
static final record ChurnHeatMap.Heat
```

Heat-Eintrag einer Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `commits` | `int` | Commits im Fenster |
| `level` | `int` | Stufe 1 bis `LEVELS`, relativ zur aktivsten Datei im Fenster |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Heat(int commits, int level)` | – | `commits`<br>`level` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int commits()` | – | – | – | – |
| `int level()` | – | – | – | – |

## `ClassObfuscator`

```text
final class ClassObfuscator
```

Benennt eine Menge von Klassendateien um und entfernt Debug-Angaben. Kein Ersatz für ProGuard: kein Entfernen ungenutzten Codes, keine Verschleierung des Kontrollflusses. Neue Namen hängen nur vom alten Namen ab (Hash), bleiben also über Builds gleich. Namen behalten: Blocktypen (`VJavaUserTypes`, sie stehen in Spielständen), `@Keep`, `@VJava`-Methoden, `@Save`-Felder, Namen von Klassen mit Annotationen aus `de.swfdtf.game` samt Unterklassen, Enum- und Record-Zugriffe sowie alles, was eine Methode außerhalb der Menge überschreibt. Methoden- und Feldnamen werden global je Name behandelt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ClassObfuscator.Result obfuscate(Map<String, byte[]> classes, Set<String> keep, ClassLoader external)` | Benennt Klassen um und entfernt Debug-Angaben. | `classes`: Binärname zu Klassendatei; nur diese Klassen werden verändert<br>`keep`: zusätzliche Klassen (Binärnamen), die samt Mitgliedern bleiben<br>`external`: Lader für Oberklassen und Schnittstellen außerhalb der Menge | umbenannte Klassen und Zuordnung | – |
| `static ClassObfuscator.Result obfuscate(Map<String, byte[]> classes, Set<String> keep, Set<String> data, ClassLoader external)` | Wie `obfuscate(Map, Set, ClassLoader)`; fuer `data` bleiben ausserdem Klassen-, Feld- und Parameternamen (sie werden gespeichert), nur Methoden ohne Annotation werden umbenannt. | `classes`: Binärname zu Klassendatei<br>`keep`: Klassen, die samt Mitgliedern bleiben<br>`data`: Klassen, deren Daten ueber Namen gefunden werden (eigene `.java`-Klassen)<br>`external`: Lader für Oberklassen und Schnittstellen außerhalb der Menge | umbenannte Klassen und Zuordnung | – |

## `ClassObfuscator.Result`

```text
static final record ClassObfuscator.Result
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `classes` | `Map<String, byte[]>` | Binärname (mit Punkten) zu Klassendatei |
| `classMapping` | `Map<String, String>` | alter zu neuem Binärnamen (nur umbenannte) |
| `mapping` | `String` | lesbare Zuordnung für die Zuordnungsdatei |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Map<String, byte[]> classes, Map<String, String> classMapping, String mapping)` | – | `classes`<br>`classMapping`<br>`mapping` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, byte[]> classes()` | – | – | – | – |
| `Map<String, String> classMapping()` | – | – | – | – |
| `String mapping()` | – | – | – | – |

## `ClipPreviewViewport`

```text
final class ClipPreviewViewport
```

Vorschau-Zustand für Animationsclips im Studio (`#4840`): Frame-genaues Scrubbing, Abspielen mit einstellbarer Geschwindigkeit und Kurvenabfrage einzelner Bone-Kanäle. Scrubbing liest die Quelldaten über `ClipAsset#readFrame` bzw. `ClipAsset#value` aus, also ohne Interpolation zwischen Frames. Zeitwerte werden auf den nächsten Frame-Index eingerastet, sodass `t = i / fps` exakt Frame `i` ergibt. Die Phase des Abspielens bleibt als `double` erhalten, damit sich Rundungsfehler nicht über viele Schritte summieren.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_SPEED` | `float` | `0.05` | Kleinste zulässige Abspielgeschwindigkeit. |
| `MAX_SPEED` | `float` | `4.0` | Größte zulässige Abspielgeschwindigkeit. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClipPreviewViewport(ClipAsset clip)` | Erzeugt die Vorschau für einen Clip, positioniert auf Frame 0. | `clip`: Quellclip | `NullPointerException`: wenn der Clip fehlt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ClipAsset clip()` | Liefert den dargestellten Clip. | – | Quellclip | – |
| `int frame()` | Liefert den aktuellen Frame-Index. | – | Frame-Index im Bereich `[0, frameCount)` | – |
| `void scrubToFrame(int index)` | Springt auf einen Frame. Werte außerhalb des Clips werden auf den ersten bzw. letzten Frame geklemmt. | `index`: Frame-Index | – | – |
| `void scrubToTime(float seconds)` | Springt auf eine Zeit in Sekunden und rastet auf den nächsten Frame ein. | `seconds`: Zeit in Sekunden (endlich) | – | `IllegalArgumentException`: bei nicht endlicher Zeit |
| `void readCurrentFrame(float[] out)` | Liefert die Werte des aktuellen Frames exakt wie in den Quelldaten. | `out`: Zielpuffer mit mindestens `boneCount * FLOATS_PER_BONE` Elementen | – | `IllegalArgumentException`: wenn der Puffer zu klein ist |
| `float channel(int bone, int channel)` | Liefert einen Kanal eines Bones im aktuellen Frame. | `bone`: Bone-Index<br>`channel`: Kanal-Index (`0..FLOATS_PER_BONE-1`) | Wert aus den Quelldaten | – |
| `float[] boneCurve(int bone, int channel)` | Liefert die Kurve eines Bone-Kanals über alle Frames, etwa für den Kurvenanzeiger. | `bone`: Bone-Index<br>`channel`: Kanal-Index | Werte je Frame (neue Kopie) | – |
| `void setSpeed(float factor)` | Setzt die Abspielgeschwindigkeit. | `factor`: Faktor zwischen `MIN_SPEED` und `MAX_SPEED` | – | `IllegalArgumentException`: bei Werten außerhalb des Bereichs |
| `float speed()` | Liefert die Abspielgeschwindigkeit. | – | Faktor | – |
| `void advance(double dtSeconds)` | Schaltet den Abspielkopf um `dtSeconds` weiter. Der Clip läuft als Schleife über alle Frames. | `dtSeconds`: Zeitschritt in Sekunden (endlich und nicht negativ) | – | `IllegalArgumentException`: bei ungültigem Zeitschritt |

## `CompilerPluginHost`

```text
final class CompilerPluginHost
```

Compiler-Plugin-API (`#5344`): Plugins registrieren eigene KIR-Passes, Diagnosen und Codegen-Hooks. Plugins werden per `register(Plugin)` oder als `ServiceLoader`-Dienst (`META-INF/services/de.swfdtf.tools.CompilerPluginHost$Plugin`) geladen. Die Passes laufen hinter den Standard-Passes; der KIR-Explorer des Studios verwendet `passManager()` und zeigt sie deshalb an. Nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompilerPluginHost()` | Erzeugt einen Host ohne Plugins. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CompilerPluginHost discover(ClassLoader loader)` | Erzeugt einen Host mit allen per `ServiceLoader` auffindbaren Plugins. | `loader`: Klassenlader, in dem gesucht wird | Host | – |
| `void register(CompilerPluginHost.Plugin plugin)` | Registriert ein Plugin. Schlägt die Anmeldung fehl, bleibt der Host unverändert. | `plugin`: Plugin | – | `IllegalArgumentException`: bei doppelter Plugin-Kennung oder doppeltem Pass-Namen |
| `List<String> plugins()` | Liefert die Kennungen der registrierten Plugins. | – | Kennungen in Registrierreihenfolge | – |
| `IrPassManager passManager()` | Baut einen Passmanager aus Standard- und Plugin-Passes. | – | neuer, konfigurierter Passmanager | – |
| `List<CompilerPluginHost.Diagnostic> diagnose(KagayakiIr.Module module)` | Führt alle Plugin-Diagnosen aus. | `module`: KIR-Modul | Meldungen mit der Kennung des meldenden Plugins | – |
| `byte[] generate(KagayakiIr.Module module, CompilerPluginHost.Target target)` | Optimiert mit `passManager()` und erzeugt Code; Codegen-Hooks wirken vorher und nachher. | `module`: KIR-Modul<br>`target`: Ziel | JavaScript als UTF-8 bzw. das WebAssembly-Binärmodul | – |

## `CompilerPluginHost.Check`

```text
static interface CompilerPluginHost.Check
```

Prüft ein Modul.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<CompilerPluginHost.Diagnostic> check(KagayakiIr.Module module)` | Untersucht das Modul. | `module`: KIR-Modul | Meldungen | – |

## `CompilerPluginHost.CodegenHook`

```text
static interface CompilerPluginHost.CodegenHook
```

Greift in die Codeerzeugung ein.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Module beforeCodegen(KagayakiIr.Module module, CompilerPluginHost.Target target)` | Ändert das Modul unmittelbar vor der Codeerzeugung. | `module`: optimiertes Modul<br>`target`: Ziel | Modul, das übersetzt wird | – |
| `String afterJavaScript(String source)` | Ändert den erzeugten JavaScript-Text. | `source`: Quelltext | neuer Quelltext | – |

## `CompilerPluginHost.Diagnostic`

```text
static final record CompilerPluginHost.Diagnostic
```

Meldung eines Plugins.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `plugin` | `String` | Kennung des Plugins (vom Host gesetzt) |
| `anchor` | `KagayakiIr.Anchor` | Position oder `null` |
| `message` | `String` | Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(String plugin, KagayakiIr.Anchor anchor, String message)` | – | `plugin`<br>`anchor`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String plugin()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `CompilerPluginHost.Plugin`

```text
static interface CompilerPluginHost.Plugin
```

Ein Compiler-Plugin.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Liefert die eindeutige Kennung. | – | Kennung | – |
| `void register(CompilerPluginHost.Registry registry)` | Meldet die Erweiterungen an. | `registry`: Anmeldestelle | – | – |

## `CompilerPluginHost.Registry`

```text
static interface CompilerPluginHost.Registry
```

Anmeldestelle für Erweiterungen eines Plugins.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void pass(IrPass pass)` | Fügt einen Pass an die Pipeline an. | `pass`: Pass mit eindeutigem Namen | – | – |
| `void diagnostic(CompilerPluginHost.Check check)` | Meldet eine Diagnose an. | `check`: Prüfung | – | – |
| `void codegen(CompilerPluginHost.CodegenHook hook)` | Meldet einen Codegen-Hook an. | `hook`: Hook | – | – |

## `CompilerPluginHost.Target`

```text
static final enum CompilerPluginHost.Target
```

Codegen-Zielsprache.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JAVASCRIPT` | `IrToJsEmitter`. |
| `WASM` | `IrToWasmEmitter`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CompilerPluginHost.Target[] values()` | – | – | – | – |
| `static CompilerPluginHost.Target valueOf(String name)` | – | `name` | – | – |

## `AssetBudgetLinter`

```text
final class AssetBudgetLinter
```

Asset-Budget-Linter für Texturgrößen, UI-Icons und Audiobitraten (`#3264`). Emittiert Warnungen mit Code `ASSET_BUDGET_EXCEEDED`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaLinter.LintIssue> lint(Path projectDir)` | Prüft alle Assets unter `assets/` mit `DEFAULT_BUDGET`. | `projectDir`: Projektwurzel | Diagnosen | – |
| `static List<VJavaLinter.LintIssue> lint(Path projectDir, AssetBudgetLinter.Budget budget)` | Prüft alle Assets gegen das angegebene Budget. | `projectDir`: Projektwurzel<br>`budget`: Schwellenwerte | Diagnosen | – |
