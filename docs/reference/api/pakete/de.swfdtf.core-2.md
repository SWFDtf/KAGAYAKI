# `de.swfdtf.core`: EngineKernel bis InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `EngineKernel`

```text
final class EngineKernel implements AutoCloseable
```

Engine-Kern für Version 3.0 (`#6026`): ordnet Subsysteme in einem expliziten Lebenszyklus mit deklarierten Abhängigkeiten, Konstruktor-Injektion und definierter Start- und Stoppreihenfolge. Abhängigkeiten ergeben sich aus den Parametertypen des (einzigen öffentlichen bzw. einzigen deklarierten) Konstruktors einer registrierten Implementierung, ergänzt um `dependsOn(Class, Class[])`. Beim `start()` prüft der Kern fehlende Abhängigkeiten und Zyklen (`KernelCycleException`, bevor irgendein Subsystem erzeugt wird), erzeugt die Subsysteme in topologischer Reihenfolge (Gleichstand nach Registrierungsreihenfolge, also deterministisch) und startet sie in dieser Reihenfolge; `stop()` stoppt in umgekehrter Reihenfolge. Schlägt ein Start fehl, werden die bereits gestarteten Subsysteme wieder gestoppt. Nicht thread-sicher; Aufbau und Lebenszyklus laufen auf dem Haupt-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineKernel()` | Erzeugt einen leeren, konfigurierbaren Kern. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T> EngineKernel register(Class<T> implementation)` | Registriert ein Subsystem unter seiner eigenen Klasse. | `implementation`: Implementierung | dieser Kern | – |
| `<T> EngineKernel register(Class<T> key, Class<? extends T> implementation)` | Registriert eine Implementierung unter einem Schlüsseltyp (z. B. Schnittstelle). | `key`: Schlüsseltyp, über den andere Subsysteme injiziert bekommen<br>`implementation`: konkrete Implementierung | dieser Kern | `IllegalArgumentException`: bei doppelter Registrierung oder abstrakter Implementierung |
| `<T> EngineKernel provide(Class<T> key, T instance)` | Stellt eine fertige, extern verwaltete Instanz zur Injektion bereit (ohne Lebenszyklus). | `key`: Schlüsseltyp<br>`instance`: Instanz | dieser Kern | – |
| `EngineKernel dependsOn(Class<?> key, Class<?>... dependencies)` | Deklariert zusätzliche Startabhängigkeiten, die nicht injiziert werden. | `key`: Schlüsseltyp des abhängigen Subsystems<br>`dependencies`: Schlüsseltypen, die vorher starten müssen | dieser Kern | – |
| `void start()` | Prüft den Abhängigkeitsgraphen, erzeugt alle Subsysteme per Konstruktor-Injektion und startet sie in topologischer Reihenfolge. | – | – | `KernelCycleException`: bei zyklischen Abhängigkeiten (es wird nichts erzeugt)<br>`IllegalStateException`: bei fehlenden Abhängigkeiten, mehrdeutigen Konstruktoren oder Startfehlern |
| `void stop()` | Stoppt alle Subsysteme in umgekehrter Startreihenfolge. Fehler einzelner Subsysteme halten die übrigen nicht auf und werden gesammelt geworfen. | – | – | `IllegalStateException`: wenn ein Subsystem beim Stoppen fehlschlug |
| `void close()` | – | – | – | – |
| `<T> T get(Class<T> key)` | Liefert eine Subsystem-Instanz (nach `start()`) oder eine bereitgestellte Instanz. | `key`: Schlüsseltyp | Instanz | `IllegalStateException`: wenn nicht vorhanden |
| `List<Class<?>> startOrder()` | Start-/Erzeugungsreihenfolge der registrierten Subsysteme (Stopp in umgekehrter Reihenfolge). | – | Schlüsseltypen | – |
| `EngineKernel.State state()` | Aktueller Lebenszyklus-Zustand. | – | Zustand | – |

## `EngineKernel.State`

```text
static final enum EngineKernel.State
```

Lebenszyklus des Kerns.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONFIGURING` | Subsysteme werden registriert. |
| `RUNNING` | Alle Subsysteme laufen. |
| `STOPPED` | Gestoppt (endgültig). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EngineKernel.State[] values()` | – | – | – | – |
| `static EngineKernel.State valueOf(String name)` | – | `name` | – | – |

## `EngineLogger`

```text
final class EngineLogger
```

Thread-safe structured logger backed by a bounded in-memory ring buffer and lock-free listener fan-out for Studio consoles and diagnostics.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CAPACITY` | `int` | `2000` | Default ring-buffer capacity for retained log entries. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineLogger()` | Creates a logger with `DEFAULT_CAPACITY` retained entries. | – | – |
| `EngineLogger(int capacity)` | Creates a logger with a custom bounded ring-buffer capacity. | `capacity`: maximum number of retained entries (must be `> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setMessageFilter(UnaryOperator<String> filter)` | Setzt einen Filter, der jede Nachricht vor dem Speichern, der Konsole und den Listenern umschreibt (`#1385`, z. B. `PrivacyFilter#apply`). | `filter`: Filter, nicht `null`; `UnaryOperator#identity()` schaltet ihn aus | – | – |
| `void log(EngineLogger.Level level, String category, String message)` | Emits a structured log message if `level` meets the configured minimum level. | `level`: severity level<br>`category`: subsystem category (falls back to `"Engine"` if null/blank)<br>`message`: message text (treated as empty string if null) | – | – |
| `void info(String message)` | Logs an `Level#INFO` entry under the default `"Engine"` category. | `message`: message text | – | – |
| `void info(String category, String message)` | Logs an `Level#INFO` entry under the given category. | `category`: subsystem category<br>`message`: message text | – | – |
| `void warn(String message)` | Logs a `Level#WARN` entry under the default `"Engine"` category. | `message`: message text | – | – |
| `void warn(String category, String message)` | Logs a `Level#WARN` entry under the given category. | `category`: subsystem category<br>`message`: message text | – | – |
| `void error(String message)` | Logs an `Level#ERROR` entry under the default `"Engine"` category. | `message`: message text | – | – |
| `void error(String category, String message)` | Logs an `Level#ERROR` entry under the given category. | `category`: subsystem category<br>`message`: message text | – | – |
| `void error(String category, String message, Throwable throwable)` | Logs an `Level#ERROR` entry including the formatted stack trace of `throwable`. | `category`: subsystem category<br>`message`: message text<br>`throwable`: optional exception to format | – | – |
| `void debug(String message)` | Logs a `Level#DEBUG` entry under the default `"Engine"` category. | `message`: message text | – | – |
| `void debug(String category, String message)` | Logs a `Level#DEBUG` entry under the given category. | `category`: subsystem category<br>`message`: message text | – | – |
| `void addListener(Consumer<EngineLogger.LogEntry> listener)` | Registers a listener notified synchronously on each emitted `LogEntry`. | `listener`: consumer callback (must not be null) | – | – |
| `void removeListener(Consumer<EngineLogger.LogEntry> listener)` | Unregisters a previously registered log listener. | `listener`: consumer callback to remove | – | – |
| `List<EngineLogger.LogEntry> getRecentEntries(int max)` | Returns up to `max` most recent log entries in chronological order (oldest-to-newest). | `max`: maximum number of entries to return | immutable snapshot list of recent entries | – |
| `void clear()` | Clears all buffered log entries. | – | – | – |
| `int size()` | Returns the current number of buffered entries. | – | current buffer size | – |
| `int getCapacity()` | Returns the maximum capacity of the ring buffer. | – | buffer capacity | – |
| `void setMinimumLevel(EngineLogger.Level minimumLevel)` | Sets the minimum severity level required for log entries to be recorded. | `minimumLevel`: minimum severity level | – | – |
| `EngineLogger.Level getMinimumLevel()` | Returns the current minimum severity filter. | – | active minimum log level | – |
| `void setConsoleOutputEnabled(boolean consoleOutputEnabled)` | Enables or disables writing formatted log entries to `System.out` / `System.err`. | `consoleOutputEnabled`: `true` to write to console streams | – | – |
| `boolean isConsoleOutputEnabled()` | Returns whether formatted console output is currently enabled. | – | `true` if console output is enabled | – |

## `EngineLogger.Level`

```text
static final enum EngineLogger.Level
```

Severity levels supported by `EngineLogger`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEBUG` | Diagnostic debug message. |
| `INFO` | Informational message. |
| `WARN` | Non-fatal warning message. |
| `ERROR` | Error message. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EngineLogger.Level[] values()` | – | – | – | – |
| `static EngineLogger.Level valueOf(String name)` | – | `name` | – | – |

## `EngineLogger.LogEntry`

```text
static final record EngineLogger.LogEntry
```

Immutable structured log record stored in the ring buffer and broadcast to listeners.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timestamp` | `Instant` | UTC instant when the entry was emitted |
| `level` | `EngineLogger.Level` | severity level |
| `category` | `String` | subsystem or component tag |
| `message` | `String` | human-readable log text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LogEntry(Instant timestamp, EngineLogger.Level level, String category, String message)` | Validates that all record components are non-null. | `timestamp`<br>`level`<br>`category`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String format()` | Formats this log entry into a concise single-line representation. | – | formatted log line | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Instant timestamp()` | – | – | – | – |
| `EngineLogger.Level level()` | – | – | – | – |
| `String category()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `EngineMode`

```text
final enum EngineMode
```

Execution mode of the KAGAYAKI runtime.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STUDIO_DUAL_WINDOW` | Development and authoring mode presenting both the Studio tool window (Window A) and the live game execution window (Window B). |
| `STANDALONE_GAME` | Exported or standalone runtime mode presenting only the game window (Window B) without Studio authoring overhead. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EngineMode[] values()` | – | – | – | – |
| `static EngineMode valueOf(String name)` | – | `name` | – | – |

## `EnginePlugin`

```text
interface EnginePlugin
```

Extension plugin contract managed by `PluginRegistry` against an `EngineAPI` instance.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Returns the unique, non-blank identifier of this plugin. | – | unique plugin identifier | – |
| `String displayName()` | Returns the human-readable display name of this plugin. | – | plugin display name | – |
| `String version()` | Returns the semantic version string of this plugin. | – | plugin version string | – |
| `void onEnable(EngineAPI api)` | Invoked when the plugin transitions from disabled to enabled. | `api`: active `EngineAPI` facade | – | – |
| `void onDisable(EngineAPI api)` | Invoked when the plugin transitions from enabled to disabled or is unregistered while enabled. | `api`: active `EngineAPI` facade | – | – |

## `EngineVersion`

```text
final class EngineVersion
```

Central engine, DSL specification, and build version metadata for KAGAYAKI Studio and standalone runtime titles.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ENGINE_NAME` | `String` | `"KAGAYAKI"` | Canonical engine display name. |
| `VERSION` | `String` | `"1.5.0-SNAPSHOT"` | Semantic engine version, generated by the Gradle build. |
| `VJAVA_SPEC_VERSION` | `String` | `"1.1"` | Supported `.vjava` DSL specification version. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String textVariable(String key)` | Resolves the built-in text variables `[engine.version]` and `[engine.vjava]`. | `key`: variable name (nullable) | the value, or `null` if `key` is not a built-in | – |
| `static String formatBanner()` | Formats the standard engine version banner displayed in Studio hubs and launchers. | – | formatted engine and `.vjava` specification banner | – |
| `static String formatProjectHeader(String projectTitle, String projectVersion)` | Formats a header string combining engine version and project metadata. | `projectTitle`: project title (nullable)<br>`projectVersion`: project version (nullable) | formatted project + engine header | – |
| `static String formatProjectHeader(ProjectDescriptor descriptor)` | Formats the project descriptor header using `ProjectDescriptor#getTitle()` and `ProjectDescriptor#getVersion()`. | `descriptor`: project descriptor (non-null) | formatted project + engine header | – |

## `EventSubscription`

```text
interface EventSubscription extends AutoCloseable
```

Handle representing an active listener registration on `EngineEventBus`. Implements `AutoCloseable` so subscriptions can be managed cleanly with try-with-resources blocks or deterministic lifecycle teardown.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isActive()` | Returns whether this subscription is currently active and eligible to receive events. | – | `true` if still subscribed | – |
| `void unsubscribe()` | Cancels this subscription so no further events are delivered to its listener. Calling this method multiple times is idempotent. | – | – | – |
| `void close()` | Closes this subscription by delegating to `unsubscribe()`. | – | – | – |

## `FieldProfileAdvisor`

```text
final class FieldProfileAdvisor
```

Prototyp selbstoptimierender Plattformprofile (`#5620`): leitet aus freiwillig geteilten, anonymisierten Leistungsmessungen ähnlicher Geräte ein `QualityPreset` für ein unbekanntes Gerät ab. Gespeichert werden nur grob gerundete Gerätemerkmale (GPU-Familie, Speicher und Kerne als Zweierpotenz, CPU-Durchsatz in Halbstufen), das Profil und die gemessene Frame-Zeit; keine Kennungen, Namen oder Zeitstempel. Ohne Zustimmung wird eine Messung verworfen. Die Vorhersage je Profil ist das distanzgewichtete geometrische Mittel der nächsten Nachbarn. Ein Versand oder Empfang über das Netz ist nicht Teil des Prototyps.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADROOM` | `double` | `0.7` | Anteil des Frame-Budgets, den die Vorhersage höchstens belegen darf. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldProfileAdvisor()` | Erzeugt einen Berater ohne Messdaten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean submit(FieldProfileAdvisor.Sample sample, boolean consent)` | Nimmt eine Messung auf, sofern der Nutzer zugestimmt hat. | `sample`: Messung<br>`consent`: Zustimmung zum Teilen | `true`, wenn die Messung gespeichert wurde | – |
| `int sampleCount()` | Liefert die Anzahl gespeicherter Messungen. | – | Anzahl | – |
| `Optional<FieldProfileAdvisor.Suggestion> suggest(FieldProfileAdvisor.Features device, double targetFps, List<QualityPreset> candidates)` | Schlägt das erste (hochwertigste) Profil vor, dessen Vorhersage die Zielbildrate mit Reserve erreicht. | `device`: Merkmale des unbekannten Geräts<br>`targetFps`: Zielbildrate, größer 0<br>`candidates`: Profile, absteigend nach Qualität | Vorschlag; ohne passendes Profil das mit der kleinsten Vorhersage; leer ohne Messdaten | `IllegalArgumentException`: bei nicht positiver Zielbildrate |

## `FieldProfileAdvisor.Features`

```text
static final record FieldProfileAdvisor.Features
```

Anonymisierte Gerätemerkmale.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gpuFamily` | `String` | grobe GPU-Familie |
| `memoryLog2` | `int` | Speicher in GiB als gerundeter Zweierlogarithmus |
| `coresLog2` | `int` | Kernzahl als gerundeter Zweierlogarithmus |
| `cpuScoreBin` | `double` | CPU-Durchsatz als Zweierlogarithmus in Halbstufen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Features(String gpuFamily, int memoryLog2, int coresLog2, double cpuScoreBin)` | – | `gpuFamily`<br>`memoryLog2`<br>`coresLog2`<br>`cpuScoreBin` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FieldProfileAdvisor.Features of(DeviceTierClassifier.Profile profile, double cpuScore)` | Anonymisiert die Merkmale eines Geräts. | `profile`: gemessene Merkmale<br>`cpuScore`: Ergebnis von `DeviceTierClassifier#cpuBenchmark()` | vergröberte Merkmale | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String gpuFamily()` | – | – | – | – |
| `int memoryLog2()` | – | – | – | – |
| `int coresLog2()` | – | – | – | – |
| `double cpuScoreBin()` | – | – | – | – |

## `FieldProfileAdvisor.Sample`

```text
static final record FieldProfileAdvisor.Sample
```

Eine Feldmessung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `features` | `FieldProfileAdvisor.Features` | anonymisierte Gerätemerkmale |
| `preset` | `QualityPreset` | verwendetes Qualitätsprofil |
| `p95FrameMillis` | `double` | 95. Perzentil der Frame-Zeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sample(FieldProfileAdvisor.Features features, QualityPreset preset, double p95FrameMillis)` | Prüft die Messung. | `features`<br>`preset`<br>`p95FrameMillis` | `IllegalArgumentException`: bei nicht positiver oder nicht endlicher Frame-Zeit |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FieldProfileAdvisor.Features features()` | – | – | – | – |
| `QualityPreset preset()` | – | – | – | – |
| `double p95FrameMillis()` | – | – | – | – |

## `FieldProfileAdvisor.Suggestion`

```text
static final record FieldProfileAdvisor.Suggestion
```

Vorschlag für ein Gerät.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `preset` | `QualityPreset` | vorgeschlagenes Profil |
| `predictedFrameMillis` | `double` | vorhergesagte Frame-Zeit |
| `meetsTargetPrediction` | `boolean` | `true`, wenn die Vorhersage das Ziel mit Reserve einhält |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Suggestion(QualityPreset preset, double predictedFrameMillis, boolean meetsTargetPrediction)` | – | `preset`<br>`predictedFrameMillis`<br>`meetsTargetPrediction` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `QualityPreset preset()` | – | – | – | – |
| `double predictedFrameMillis()` | – | – | – | – |
| `boolean meetsTargetPrediction()` | – | – | – | – |

## `FlickStickSolver`

```text
final class FlickStickSolver
```

Flick-Stick-Kamerasteuerung für den rechten Stick (`#2430`). Überschreitet die Auslenkung die Schwelle (Standard `0,85`), dreht die Kamera sofort in Stickrichtung (`atan2(x, y)`: oben = 0°, rechts = +90°, links = −90°, unten = 180°). Der Sprung wird über eine Glättungsrampe (Standard 100 ms) mit monotoner Ease-out-Kurve verteilt, deren Summe exakt den Flick-Winkel ergibt — ohne Überschwinger. Bleibt der Stick jenseits der Schwelle, wird jede Richtungsänderung stufenlos als Kreisrotation übernommen. Unter der Schwelle endet die Rotationsphase; eine laufende Rampe läuft zu Ende.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_THRESHOLD` | `double` | `0.85` | Standard-Aktivierungsschwelle der Stick-Auslenkung. |
| `DEFAULT_FLICK_SECONDS` | `double` | `0.1` | Standard-Dauer der Flick-Glättungsrampe in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FlickStickSolver()` | Solver mit Standardwerten (0,85 Schwelle, 100 ms Rampe). | – | – |
| `FlickStickSolver(double threshold, double flickSeconds)` | Solver mit eigenen Parametern. | `threshold`: Auslenkungsschwelle `(0, 1]`<br>`flickSeconds`: Rampendauer in Sekunden (`>= 0`; `0` = Sprung in einem Frame) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double update(double stickX, double stickY, double deltaSeconds)` | Verarbeitet einen Frame. | `stickX`: rechter Stick X (`+1` = rechts)<br>`stickY`: rechter Stick Y (`+1` = oben/vorne)<br>`deltaSeconds`: Frame-Dauer in Sekunden | Gier-Änderung der Kamera in Grad für diesen Frame (positiv = nach rechts) | – |
| `boolean flicking()` | Ob gerade eine Flick-Rampe läuft. | – | `true` während der Glättungsrampe | – |
| `boolean engaged()` | Ob der Stick jenseits der Schwelle gehalten wird (Rotationsphase). | – | `true`, wenn eingerastet | – |
| `void reset()` | Setzt den Solver zurück (z. B. bei Kamerawechsel). | – | – | – |

## `ForeignPlatformCalls`

```text
final class ForeignPlatformCalls
```

Betriebssystem-Aufrufe per Foreign Function API statt eigener JNI-Hilfsbibliothek (`#5526`): libc (`sysctlbyname`), IOKit (macOS), D-Bus (`libdbus-1`) und DWM (`dwmapi.dll`). Jede Methode liefert auf Plattformen ohne die jeweilige Bibliothek eine leere Antwort. Der erste native Aufruf meldet ohne `--enable-native-access` eine JDK-Warnung. Zustandslos und thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OptionalLong physicalMemoryBytes()` | Physischer Arbeitsspeicher laut `sysctlbyname("hw.memsize")`. | – | Bytes, leer außerhalb von macOS oder bei Fehler | – |
| `static OptionalDouble powerTimeRemainingSeconds()` | Restlaufzeit laut IOKit (`IOPSGetTimeRemainingEstimate`). | – | Sekunden; `-1` unbekannt, `-2` Netzbetrieb; leer außerhalb von macOS | – |
| `static Optional<String> dbusVersion()` | Version der installierten D-Bus-Bibliothek (`dbus_get_version`). | – | z. B. `1.16.2`, leer ohne `libdbus-1` | – |
| `static Optional<Boolean> dwmCompositionEnabled()` | Ob die Desktop-Komposition aktiv ist (`DwmIsCompositionEnabled`). | – | Ergebnis, leer außerhalb von Windows oder bei Fehler | – |

## `FrameClock`

```text
final class FrameClock
```

Deterministische Logik-Uhr, die die Simulationsschrittweite von der Render-Framerate entkoppelt (`#2227`). Der Akkumulator rechnet exakt ganzzahlig in Einheiten von `Nanosekunden × Tickrate`; dadurch gibt es keine Rundungsdrift, und die Anzahl ausgeführter Ticks hängt nur von der aufsummierten Echtzeit ab. Pro Frame werden höchstens `maxTicksPerFrame` Ticks ausgeführt (Spiral-of-Death-Schutz); überzählige Ticks werden verworfen und in `droppedTicks()` gezählt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameClock(int ticksPerSecond, int maxTicksPerFrame)` | Erzeugt eine Uhr. | `ticksPerSecond`: Logik-Tickrate (z. B. 60)<br>`maxTicksPerFrame`: maximale Ticks pro Frame (mindestens 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int advance(long frameNanos)` | Schreibt die Echtzeit eines Render-Frames gut und liefert die Anzahl auszuführender Logik-Ticks. | `frameNanos`: Frame-Dauer in Nanosekunden (negativ wird als 0 behandelt) | Anzahl fälliger Ticks (`0..maxTicksPerFrame`) | – |
| `double alpha()` | Interpolationsfaktor zwischen letztem und nächstem Tick für das Rendering. | – | Wert in `[0, 1)` | – |
| `double tickSeconds()` | Feste Logik-Schrittweite in Sekunden. | – | `1 / ticksPerSecond` | – |
| `int ticksPerSecond()` | Logik-Tickrate. | – | Ticks pro Sekunde | – |
| `long tickCount()` | Anzahl bisher freigegebener Ticks. | – | Tick-Zähler | – |
| `long droppedTicks()` | Anzahl wegen `maxTicksPerFrame` verworfener Ticks. | – | verworfene Ticks | – |
| `void reset()` | Setzt Akkumulator und Zähler zurück. | – | – | – |

## `FrameDriver`

```text
interface FrameDriver
```

Invertierte Hauptschleife (`#5427`): Nicht die Engine besitzt die `while`-Schleife, sondern ein Treiber ruft pro Frame einen `FrameCallback` auf. `BlockingLoopFrameDriver` erzeugt den Takt selbst (Desktop), `HostCallbackFrameDriver` lässt ihn vom Host vorgeben (`requestAnimationFrame`, `CADisplayLink`, `Choreographer`). Die Spiellogik steckt in einem `FrameStepper` und ist damit unabhängig vom Treiber.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(FrameDriver.FrameCallback callback)` | Startet den Treiber. Blockierende Treiber kehren erst nach dem Ende zurück, Host-Treiber sofort. | `callback`: Frame-Rückruf | – | `IllegalStateException`: wenn der Treiber bereits läuft |
| `void stop()` | Fordert das Ende an; der laufende Frame wird noch beendet. | – | – | – |
| `boolean isRunning()` | Gibt an, ob der Treiber läuft. | – | `true` zwischen `start(FrameCallback)` und Ende | – |
| `long frameCount()` | Anzahl bisher ausgelieferter Frames. | – | Frame-Zähler | – |

## `FrameDriver.FrameCallback`

```text
static interface FrameDriver.FrameCallback
```

Pro Frame aufgerufener Rückruf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean onFrame(long timestampNanos)` | Verarbeitet einen Frame. | `timestampNanos`: monotoner Zeitstempel des Frames in Nanosekunden | `true`, um weitere Frames anzufordern; `false` beendet den Treiber | – |

## `FrameLinearArena`

```text
final class FrameLinearArena implements AutoCloseable
```

Zero-GC-Bump-Allocator für frame-lokale Temporärdaten im Off-Heap-Speicher (`#3426`). Die Arena reserviert einmalig einen nativen Speicherblock (Direct-`ByteBuffer`, nativer Byte-Order, 64-Byte-aligniert). `allocate(int, int)` verschiebt nur einen Zeiger und liefert einen Byte-Offset in `memory()` zurück — es entsteht pro Allokation kein Heap-Objekt. `endFrame()` setzt den Zeiger am Tick-Ende zurück; `EngineApplication#registerFrameArena` erledigt das automatisch nach jedem Fixed-Step. Die Semantik folgt Panamas `Arena.ofConfined()`/`Arena.ofShared()`: eine `Mode#CONFINED`-Arena darf nur vom erzeugenden Thread benutzt werden, eine `Mode#SHARED`-Arena von beliebigen Threads (CAS-Bump). Hinweis: `java.lang.foreign` ist in Java 21 noch Preview-API; deshalb nutzt die Referenz-Implementierung Direct-Buffer und lässt sich unter Java 22+ ohne API-Bruch auf `MemorySegment` umstellen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BASE_ALIGNMENT` | `int` | `64` | Basis-Alignment des reservierten Speicherblocks in Bytes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FrameLinearArena ofConfined(int capacityBytes)` | Erzeugt eine thread-gebundene Arena (Gegenstück zu `Arena.ofConfined()`). | `capacityBytes`: Kapazität pro Frame in Bytes | neue Arena | `IllegalArgumentException`: wenn `capacityBytes <= 0` |
| `static FrameLinearArena ofShared(int capacityBytes)` | Erzeugt eine zwischen Threads geteilte Arena (Gegenstück zu `Arena.ofShared()`). | `capacityBytes`: Kapazität pro Frame in Bytes | neue Arena | `IllegalArgumentException`: wenn `capacityBytes <= 0` |
| `int allocate(int bytes)` | Alloziert `bytes` Bytes mit 8-Byte-Alignment. | `bytes`: Anzahl Bytes | Byte-Offset der Allokation in `memory()` | `IllegalStateException`: bei Überlauf, Fremd-Thread-Zugriff (confined) oder geschlossener Arena |
| `int allocate(int bytes, int alignment)` | Alloziert `bytes` Bytes mit dem angegebenen Alignment (Zweierpotenz, maximal `BASE_ALIGNMENT`). | `bytes`: Anzahl Bytes (nicht negativ)<br>`alignment`: Alignment in Bytes | Byte-Offset der Allokation in `memory()` | `IllegalArgumentException`: bei ungültiger Größe oder ungültigem Alignment<br>`IllegalStateException`: bei Überlauf, Fremd-Thread-Zugriff (confined) oder geschlossener Arena |
| `void endFrame()` | Setzt die Arena am Tick-Ende zurück; alle Offsets des vergangenen Frames werden ungültig. | – | – | `IllegalStateException`: bei Fremd-Thread-Zugriff (confined) oder geschlossener Arena |
| `ByteBuffer memory()` | Liefert den gemeinsamen Off-Heap-Speicher (absolute Zugriffe über die Offsets aus `allocate`). | – | nativer Speicherblock in nativer Byte-Order | – |
| `FrameLinearArena.Mode mode()` | Liefert das Thread-Modell. | – | Modus | – |
| `int usedBytes()` | Liefert die im aktuellen Frame belegten Bytes. | – | belegte Bytes | – |
| `int capacityBytes()` | Liefert die Kapazität pro Frame. | – | Kapazität in Bytes | – |
| `int highWaterMark()` | Liefert die maximale Belegung über alle bisherigen Frames (nur bis zum letzten `endFrame()` exakt für geteilte Arenen). | – | Höchststand in Bytes | – |
| `long frameIndex()` | Liefert die Anzahl abgeschlossener Frames. | – | Frame-Zähler | – |
| `boolean isClosed()` | Prüft, ob die Arena geschlossen ist. | – | `true` nach `close()` | – |
| `void close()` | Schließt die Arena; weitere Allokationen schlagen fehl. Der native Block wird mit dem Buffer freigegeben. | – | – | – |

## `FrameLinearArena.Mode`

```text
static final enum FrameLinearArena.Mode
```

Thread-Modell der Arena.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONFINED` | Nur der erzeugende Thread darf allozieren und zurücksetzen. |
| `SHARED` | Beliebige Threads dürfen allozieren (lock-freier CAS-Bump). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FrameLinearArena.Mode[] values()` | – | – | – | – |
| `static FrameLinearArena.Mode valueOf(String name)` | – | `name` | – | – |

## `FramePacer`

```text
final class FramePacer
```

Frame-Pacer mit Swap-Rückkopplung (`#5539`): plant Frame-Start und Swap aus gemessenen Präsentationszeitpunkten, damit Bildraten unterhalb der Monitorrate auf einem festen Vielfachen der Vsync-Periode laufen (40 FPS auf 120 Hz = jedes dritte Vblank). Ablauf je Frame: bis `frameStartNanos(long)` warten, rendern, `recordFrameCost(long)` melden, bis `earliestSwapNanos()` warten, swappen, `recordPresent(long)` melden. Alle Zeiten stammen aus derselben monotonen Uhr in Nanosekunden. Nicht thread-sicher (Render-Thread).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FramePacer(double refreshHz, double targetFps)` | Erzeugt den Pacer. | `refreshHz`: Monitorrate, größer 0<br>`targetFps`: Zielbildrate, größer 0; wird auf das nächstniedrigere Vsync-Vielfache abgerundet | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int vblanksPerFrame()` | Anzahl Vblanks je Frame. | – | Teiler | – |
| `double estimatedPeriodNanos()` | Geschätzte Vsync-Periode. | – | Nanosekunden | – |
| `long frameStartNanos(long nowNanos)` | Plant das nächste Frame. | `nowNanos`: aktuelle Zeit | Zeitpunkt, ab dem gerendert werden soll (nie vor `nowNanos`) | – |
| `long earliestSwapNanos()` | Frühester Swap-Zeitpunkt, damit das Frame nicht ein Vblank zu früh erscheint. | – | Zeitpunkt (kurz nach dem Vblank vor dem Ziel) | – |
| `void recordFrameCost(long nanos)` | Meldet die Renderkosten (CPU und GPU bis zur Swap-Bereitschaft); Spitzen klingen langsam ab. | `nanos`: Dauer | – | – |
| `void recordPresent(long presentNanos)` | Meldet den gemessenen Präsentationszeitpunkt und gleicht Phase und Periode an. | `presentNanos`: Zeitpunkt | – | – |

## `FrameProfiler`

```text
final class FrameProfiler implements AutoCloseable
```

Zero-Allocation-Profiler-Marker mit Ringpuffer, JFR-Export und optionalem Socket-Stream (`#3446`). Heißer Pfad: `begin(int)`/`end(int)` schreiben genau einen `long` in einen vorab allozierten Ring (44 Bit ns seit Frame-Beginn, 19 Bit Marker-Kennung, 1 End-Bit) – keine Objekte, keine Sperren. Eine Instanz gehört genau einem Thread (typisch: Haupt-/Render-Thread); weitere Threads erhalten eigene Instanzen. Zeitquelle: `System#nanoTime()` kostet auf macOS/aarch64 rund 16 ns und würde 10.000 Begin/End-Paare auf ≈ 0,34 ms treiben. Im Standardmodus `ClockMode#TICKER` schreibt daher ein prozessweiter Daemon-„Ticker“-Thread fortlaufend `nanoTime()` in ein gepolstertes statisches Array, das die Marker ohne Barriere lesen (analog zu Tracys TSC-Lesen). Auflösung ≈ 30 ns; Preis: ein Kern spinnt, solange ein Profiler offen ist – daher nur in Profiling-Sitzungen verwenden und mit `close()` beenden. `ClockMode#PRECISE` liest `nanoTime()` direkt (exakt, aber teurer). Export: `endFrame()` exportiert automatisch (abschaltbar) per `exportLastFrameToJfr()` je Scope ein JFR-Event `ScopeEvent` (`de.swfdtf.ProfilerScope`); `streamLastFrame(WritableByteChannel)` schreibt den Frame in einem kompakten Binärformat auf einen Kanal (z. B. `SocketChannel` zu einem Tracy-Bridge-Empfänger). Das Format ist nicht das native Tracy-Protokoll, sondern ein eigenes, dokumentiertes Rahmenformat: `int magic 'KTRC', long frameIndex, int eventCount`, dann je Event `int header, long nanos` (Little Endian; `header = markerId << 1 | endBit`). Beide Exporte laufen außerhalb des heißen Pfads.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STREAM_MAGIC` | `int` | `1263817283` | Magic des Stream-Rahmens (`'KTRC'`). |
| `DEFAULT_CAPACITY` | `int` | `65536` | Standardkapazität des Ringpuffers in Events (= 32.768 Begin/End-Paare). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameProfiler()` | Erzeugt einen Profiler mit `ClockMode#TICKER` und `DEFAULT_CAPACITY`. | – | – |
| `FrameProfiler(FrameProfiler.ClockMode clockMode, int capacity)` | Erzeugt einen Profiler. | `clockMode`: Zeitquelle<br>`capacity`: Kapazität in Events (wird auf eine Zweierpotenz aufgerundet, mindestens 2) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int registerMarker(String name)` | Registriert einen Marker-Namen (Setup-Phase, nicht im heißen Pfad). | `name`: Name des Markers | Marker-Kennung | – |
| `String markerName(int markerId)` | Liefert den Namen einer Marker-Kennung. | `markerId`: Kennung | Name | – |
| `void beginFrame()` | Beginnt einen neuen Frame. | – | – | – |
| `int endFrame()` | Beendet den laufenden Frame; die Events bleiben bis zum Überschreiben im Ring abrufbar. | – | Anzahl der Events des Frames | – |
| `void setAutoJfrExport(boolean enabled)` | Schaltet den automatischen JFR-Export in `endFrame()` (Standard: an). Ist keine JFR-Aufzeichnung mit `de.swfdtf.ProfilerScope` aktiv, kostet die Prüfung nur einen Flag-Lesezugriff. | `enabled`: `true` für automatischen Export | – | – |
| `void begin(int markerId)` | Öffnet einen Scope (heißer Pfad, allokationsfrei). | `markerId`: Kennung aus `registerMarker(String)` | – | – |
| `void end(int markerId)` | Schließt einen Scope (heißer Pfad, allokationsfrei). | `markerId`: Kennung des Scopes | – | – |
| `FrameProfiler.Scope scope(int markerId)` | Öffnet einen Scope und liefert das wiederverwendbare `Scope`-Objekt für try-with-resources. | `markerId`: Kennung | wiederverwendeter Scope (keine Allokation) | – |
| `int lastFrameEventCount()` | Anzahl der Events des zuletzt beendeten Frames. | – | Eventanzahl | – |
| `int lastFrameMarker(int i)` | Marker-Kennung eines Events des letzten Frames. | `i`: Index innerhalb des Frames | Marker-Kennung | – |
| `boolean lastFrameIsEnd(int i)` | Gibt an, ob ein Event des letzten Frames ein End-Event ist. | `i`: Index innerhalb des Frames | `true` für End-Events | – |
| `long lastFrameNanos(int i)` | Zeitstempel eines Events des letzten Frames. | `i`: Index innerhalb des Frames | Zeitstempel in ns (`nanoTime`-Basis) | – |
| `long frameIndex()` | Index des zuletzt begonnenen Frames. | – | Frame-Index (`-1` vor dem ersten Frame) | – |
| `long droppedEvents()` | Anzahl verworfener Events durch Ringüberlauf. | – | verworfene Events | – |
| `int exportLastFrameToJfr()` | Exportiert alle abgeschlossenen Scopes des letzten Frames als JFR-Events (`ScopeEvent`). Ist der Event-Typ in keiner Aufzeichnung aktiv, wird nichts erzeugt. | – | Anzahl committeter Events | – |
| `int streamLastFrame(WritableByteChannel channel)` | Schreibt den letzten Frame im `KTRC`-Rahmenformat auf einen Kanal (z. B. einen `SocketChannel`). | `channel`: Zielkanal | geschriebene Bytes | `IOException`: bei Schreibfehlern |
| `int streamMarkerNames(WritableByteChannel channel)` | Schreibt die Namenstabelle (`int count`, je Name `int len, UTF-8-Bytes`) auf einen Kanal. | `channel`: Zielkanal | geschriebene Bytes | `IOException`: bei Schreibfehlern |
| `void close()` | Gibt den Ticker frei (der letzte offene Profiler stoppt den Ticker-Thread); idempotent. | – | – | – |

## `FrameProfiler.ClockMode`

```text
static final enum FrameProfiler.ClockMode
```

Zeitquelle der Marker.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TICKER` | Ticker-Thread liefert Zeitstempel (≈ 30 ns Auflösung, ein spinnender Kern). |
| `PRECISE` | Direkter `System#nanoTime()`-Aufruf je Marker. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FrameProfiler.ClockMode[] values()` | – | – | – | – |
| `static FrameProfiler.ClockMode valueOf(String name)` | – | `name` | – | – |

## `FrameProfiler.Scope`

```text
final class FrameProfiler.Scope implements AutoCloseable
```

Wiederverwendbarer Scope für `try (var s = profiler.scope(id)) { … }` ohne Allokation.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | Beendet den innersten offenen Scope. | – | – | – |

## `FrameProfiler.ScopeEvent`

```text
static final class FrameProfiler.ScopeEvent extends Event
```

JFR-Event eines abgeschlossenen Scopes.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `marker` | `String` | – | Name des Markers. |
| `frame` | `long` | – | Frame-Index. |
| `startNanos` | `long` | – | Startzeit (`nanoTime`-Basis). |
| `durationNanos` | `long` | – | Dauer des Scopes. |
| `depth` | `int` | – | Schachtelungstiefe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScopeEvent()` | Erzeugt ein leeres Event. | – | – |

## `FrameStepper`

```text
final class FrameStepper implements FrameDriver.FrameCallback
```

Treiberunabhängiger Frame-Rückruf (`#5427`): wandelt Frame-Zeitstempel in Frame-Deltas um und gibt sie an eine Logik-Uhr weiter (`FrameClock` bzw. `DeterministicGameLoop`). Der erste Frame legt die Zeitbasis fest und schreibt nur einen Phasenversatz gut (standardmäßig eine halbe Tick-Dauer). Dadurch liegen die Tick-Grenzen mittig zwischen VSync-Zeitpunkten: Host-Zeitstempel, die exakt auf `k/60 s` liegen (`requestAnimationFrame`) oder um Nanosekunden gerundet sind, ergeben dieselbe Tick-Anzahl wie eine gejitterte Desktop-Schleife. Rückläufige Zeitstempel werden als Delta 0 behandelt. Nach `maxFrames` Frames fordert der Stepper keine weiteren Frames an.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameStepper(LongToIntFunction advance, long phaseNanos, long maxFrames)` | Erzeugt einen Stepper. | `advance`: bekommt das Frame-Delta in Nanosekunden und liefert die ausgeführten Ticks<br>`phaseNanos`: im ersten Frame gutgeschriebener Phasenversatz (`0` = keiner)<br>`maxFrames`: maximale Frame-Anzahl (`Long.MAX_VALUE` = unbegrenzt) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long halfTickNanos(int ticksPerSecond)` | Halbe Tick-Dauer als Standard-Phasenversatz. | `ticksPerSecond`: Logik-Tickrate | `1e9 / (2 · ticksPerSecond)` Nanosekunden | – |
| `static FrameStepper of(FrameClock clock, FrameStepper.Listener listener, long maxFrames)` | Stepper über eine `FrameClock` mit Logik- und Render-Rückruf. | `clock`: Logik-Uhr<br>`listener`: Rückrufe<br>`maxFrames`: maximale Frame-Anzahl | Stepper | – |
| `static FrameStepper of(DeterministicGameLoop loop, long maxFrames)` | Stepper über einen `DeterministicGameLoop` (Aufnahme oder Wiedergabe). | `loop`: deterministische Schleife<br>`maxFrames`: maximale Frame-Anzahl | Stepper | – |
| `boolean onFrame(long timestampNanos)` | – | `timestampNanos` | – | – |
| `long frames()` | Verarbeitete Frames. | – | Frame-Anzahl | – |
| `long ticks()` | Ausgeführte Logik-Ticks. | – | Tick-Anzahl | – |

## `FrameStepper.Listener`

```text
static interface FrameStepper.Listener
```

Logik- und Render-Rückrufe für `of(FrameClock, Listener, long)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void tick(long tickIndex, double tickSeconds)` | Führt einen festen Logik-Tick aus. | `tickIndex`: fortlaufender Tick-Index ab 0<br>`tickSeconds`: feste Schrittweite in Sekunden | – | – |
| `void render(double alpha)` | Rendert den Frame. | `alpha`: Interpolationsfaktor zwischen letztem und nächstem Tick | – | – |

## `GameClock`

```text
final class GameClock
```

Deterministic fixed-timestep simulation clock running at 60 Hz (`FIXED_TIMESTEP`). Incoming real frame deltas are clamped to `MAX_FRAME_DELTA` and stepped through a capped accumulator to avoid the spiral of death during frame hitches.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FIXED_TIMESTEP` | `double` | `0.016666666666666666` | Fixed simulation timestep in seconds (60 Hz). |
| `MAX_FRAME_DELTA` | `double` | `0.25` | Maximum accepted real frame delta in seconds before clamping. |
| `MAX_STEPS_PER_FRAME` | `int` | `15` | Maximum fixed update steps allowed within a single render frame. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameClock()` | Creates a new `GameClock` initialized to zero elapsed time. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int advanceFrame(double realDeltaSeconds)` | Advances the clock by `realDeltaSeconds` and computes how many fixed simulation steps of duration `FIXED_TIMESTEP` should execute this frame. | `realDeltaSeconds`: elapsed wall-clock time since the previous frame in seconds | number of fixed simulation steps to execute (0..`MAX_STEPS_PER_FRAME`) | – |
| `double getInterpolationAlpha()` | Returns the normalized remainder `accumulator / FIXED_TIMESTEP` in `[0.0, 1.0]` for render-state interpolation between fixed physics/animation ticks. | – | interpolation alpha in `[0.0, 1.0]` | – |
| `double getTotalTimeSeconds()` | Returns total accumulated simulation time in seconds across all executed fixed ticks. | – | total simulation seconds | – |
| `long getTickCount()` | Returns total number of fixed simulation ticks executed since start or last `reset()`. | – | fixed tick count | – |
| `int getCurrentFps()` | Returns the measured frames-per-second rate based on real frame deltas. | – | measured FPS | – |
| `boolean isPaused()` | Returns whether the simulation clock is currently paused. | – | `true` if paused | – |
| `void setPaused(boolean paused)` | Pauses or resumes simulation tick progression. | `paused`: `true` to pause fixed-timestep progression | – | – |
| `double getTimeScale()` | Returns the simulation time scale multiplier. | – | time scale (`1.0` is real-time) | – |
| `void setTimeScale(double timeScale)` | Sets the simulation time scale multiplier (must be finite and `>= 0.0`). | `timeScale`: time multiplier | – | – |
| `double getFixedTimestep()` | Returns the fixed timestep constant (`FIXED_TIMESTEP`). | – | fixed timestep in seconds | – |
| `void reset()` | Resets accumulated time, tick count, and FPS counters while preserving pause and time scale settings. | – | – | – |

## `GameHost`

```text
interface GameHost
```

Lifecycle bridge decoupling `EngineApplication` from higher-level gameplay, UI screens, audio mixing, and script execution in `de.swfdtf.ui`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void init(EngineApplication app, boolean glEnabled)` | Initializes script runtime, UI screens, and audio subsystems. | `app`: owning engine application<br>`glEnabled`: `true` when an OpenGL context is active on the game window | – | – |
| `void update(double dt, InputManager input)` | Advances game simulation, script timers, animations, audio, and UI input. | `dt`: fixed delta time in seconds<br>`input`: active input manager | – | – |
| `void renderUi(double elapsedSeconds)` | Renders active UI screens and overlays onto the logical 1920x1080 canvas. | `elapsedSeconds`: total elapsed runtime seconds | – | – |
| `void onReload()` | Reloads `.vjava` scripts and assets while preserving active variables and position. | – | – | – |
| `void setPlatformOverlayOpen(boolean open)` | Ein Plattform-Overlay (z. B. Steam) wurde geöffnet oder geschlossen (`#5497`). | `open`: `true`, solange das Overlay offen ist | – | – |
| `void onOrientationChanged(ScreenOrientation orientation, int width, int height)` | Die Ausrichtung des logischen Canvas wurde gewechselt (`#5592`). | `orientation`: neue Ausrichtung<br>`width`: neue Canvas-Breite<br>`height`: neue Canvas-Höhe | – | – |
| `void setStudioMinimized(boolean minimized)` | Meldet, ob Fenster A (Studio) minimiert ist (`#1354`). | `minimized`: `true`, solange minimiert | – | – |
| `void dispose()` | Releases audio, font, texture, and script resources cleanly. | – | – | – |

## `GamepadNavigationRouter`

```text
final class GamepadNavigationRouter
```

Translates continuous gamepad D-pad, left analog stick, and A/B face button states from `InputManager` into discrete UI `NavigationDirection` events with configurable deadzone and hold-to-repeat timing.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DEADZONE` | `float` | `0.35` | Default left-stick deflection threshold required to trigger directional navigation. |
| `DEFAULT_INITIAL_REPEAT_DELAY_SECONDS` | `double` | `0.4` | Default hold duration in seconds before the first auto-repeat directional event fires. |
| `DEFAULT_REPEAT_INTERVAL_SECONDS` | `double` | `0.12` | Default interval in seconds between subsequent auto-repeat directional events while held. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GamepadNavigationRouter()` | Creates a `GamepadNavigationRouter` with default deadzone and repeat timings. | – | – |
| `GamepadNavigationRouter(float deadzone, double initialRepeatDelaySeconds, double repeatIntervalSeconds)` | Creates a `GamepadNavigationRouter` with custom deadzone and hold-repeat timing. | `deadzone`: analog stick deadzone in `[0.0, 1.0)`<br>`initialRepeatDelaySeconds`: delay in seconds before first repeat (`> 0.0`)<br>`repeatIntervalSeconds`: interval in seconds between subsequent repeats (`> 0.0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<GamepadNavigationRouter.NavigationDirection> poll(InputManager input, double deltaSeconds)` | Polls `input` for the current frame and returns any discrete navigation events triggered. | `input`: input manager supplying gamepad button and axis states (must not be null)<br>`deltaSeconds`: elapsed frame time in seconds (must be finite and `>= 0.0`) | unmodifiable list of triggered `NavigationDirection` events in deterministic order | – |
| `void reset()` | Resets all held-direction repeat timers and face-button edge tracking states. | – | – | – |
| `float getDeadzone()` | Returns the configured analog stick deadzone threshold. | – | deadzone in `[0.0, 1.0)` | – |
| `void setDeadzone(float deadzone)` | Updates the analog stick deadzone threshold. | `deadzone`: threshold in `[0.0, 1.0)` | – | – |
| `double getInitialRepeatDelaySeconds()` | Returns the initial delay in seconds before a held direction begins repeating. | – | initial repeat delay in seconds | – |
| `void setInitialRepeatDelaySeconds(double initialRepeatDelaySeconds)` | Sets the initial delay in seconds before a held direction begins repeating. | `initialRepeatDelaySeconds`: delay in seconds (must be finite and `> 0.0`) | – | – |
| `double getRepeatIntervalSeconds()` | Returns the repeat interval in seconds after the initial hold delay expires. | – | repeat interval in seconds | – |
| `void setRepeatIntervalSeconds(double repeatIntervalSeconds)` | Sets the repeat interval in seconds after the initial hold delay expires. | `repeatIntervalSeconds`: interval in seconds (must be finite and `> 0.0`) | – | – |

## `GamepadNavigationRouter.NavigationDirection`

```text
static final enum GamepadNavigationRouter.NavigationDirection
```

Discrete UI navigation events emitted by `GamepadNavigationRouter`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UP` | Navigate upward. |
| `DOWN` | Navigate downward. |
| `LEFT` | Navigate left. |
| `RIGHT` | Navigate right. |
| `CONFIRM` | Confirm selection. |
| `CANCEL` | Cancel or go back. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GamepadNavigationRouter.NavigationDirection[] values()` | – | – | – | – |
| `static GamepadNavigationRouter.NavigationDirection valueOf(String name)` | – | `name` | – | – |

## `GcProfileSelector`

```text
final class GcProfileSelector
```

Wählt Garbage Collector und Heap-Grenzen anhand von Gerätespeicher, Kernzahl und Ziel (`#5525`). Regeln: ein Kern oder weniger als 2 GiB (bzw. Web) ergibt Serial-GC; ab 3 GiB Generational ZGC (kurze Pausen); dazwischen G1. Der Heap ist ein Viertel des Gerätespeichers, mobil höchstens 512 MiB, sonst höchstens 2 GiB. Die Flags sind für die JVM des Spielstarts gedacht; zur Laufzeit lässt sich der Collector nicht wechseln.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GcProfileSelector.Profile select(long deviceMemoryBytes, int processors, GcProfileSelector.Target target, int javaFeature)` | Wählt das Profil. | `deviceMemoryBytes`: physischer Speicher des Zielgeräts<br>`processors`: Kernzahl<br>`target`: Ziel<br>`javaFeature`: Java-Hauptversion der Ziel-JVM (z. B. 21) | Profil | – |

## `GcProfileSelector.Collector`

```text
static final enum GcProfileSelector.Collector
```

Garbage Collector.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GENERATIONAL_ZGC` | Generational ZGC. |
| `G1` | G1. |
| `SERIAL` | Serial. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GcProfileSelector.Collector[] values()` | – | – | – | – |
| `static GcProfileSelector.Collector valueOf(String name)` | – | `name` | – | – |

## `GcProfileSelector.Profile`

```text
static final record GcProfileSelector.Profile
```

Gewähltes Profil.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `collector` | `GcProfileSelector.Collector` | Collector |
| `initialHeapMb` | `long` | `-Xms` in MiB |
| `maxHeapMb` | `long` | `-Xmx` in MiB |
| `jvmFlags` | `List<String>` | vollständige JVM-Optionen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Profile(GcProfileSelector.Collector collector, long initialHeapMb, long maxHeapMb, List<String> jvmFlags)` | – | `collector`<br>`initialHeapMb`<br>`maxHeapMb`<br>`jvmFlags` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GcProfileSelector.Collector collector()` | – | – | – | – |
| `long initialHeapMb()` | – | – | – | – |
| `long maxHeapMb()` | – | – | – | – |
| `List<String> jvmFlags()` | – | – | – | – |

## `GcProfileSelector.Target`

```text
static final enum GcProfileSelector.Target
```

Zielplattform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DESKTOP` | Desktop-Betriebssysteme. |
| `MOBILE` | Mobilgeräte. |
| `WEB` | Browser. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GcProfileSelector.Target[] values()` | – | – | – | – |
| `static GcProfileSelector.Target valueOf(String name)` | – | `name` | – | – |

## `Gl33RenderDevice`

```text
final class Gl33RenderDevice implements RenderDevice
```

OpenGL-3.3-Core-Backend (Desktop). Volle Float-Genauigkeit, `RGBA16F`-Targets renderbar (`#5423`). Headless Referenz-Implementierung auf dem `SoftwareRasterizer`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Gl33RenderDevice()` | Erzeugt das Gerät. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |
| `int maxTextureSize()` | – | – | – | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | – | `format` | – | – |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | – | `commands`<br>`target` | – | – |

## `Gles3RenderDevice`

```text
final class Gles3RenderDevice implements RenderDevice
```

OpenGL-ES-3.0-Backend (Android, iOS über ANGLE). `mediump`-Fragmentgenauigkeit; `RGBA16F` ist ohne `EXT_color_buffer_half_float` nicht farbrenderbar (`#5423`). Headless Referenz-Implementierung auf dem `SoftwareRasterizer`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Gles3RenderDevice()` | Erzeugt das Gerät. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |
| `int maxTextureSize()` | – | – | – | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | – | `format` | – | – |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | – | `commands`<br>`target` | – | – |

## `GlslIncludeGraph`

```text
final class GlslIncludeGraph
```

Abhängigkeitsgraph für GLSL-`#include`-Direktiven (`#1790`). Ermittelt, welche Shader-Quelldateien neu kompiliert werden müssen, wenn eine Include-Datei sich ändert: alle Dateien, die sie direkt oder über Ketten von Includes erreichen. Zyklen werden toleriert und terminieren. Die Auflösung der Pfade übernimmt der Aufrufer; hier zählen die Namen wie sie in der Quellkarte stehen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<GlslIncludeGraph.IncludeDirective> parseIncludes(String source)` | Liest alle `#include "..."`-Direktiven einer Shader-Quelle in Reihenfolge aus. | `source`: GLSL-Quelltext | Direktiven mit Zeilennummern, leer falls keine vorhanden | – |
| `static Set<String> affectedBy(Map<String, String> sources, String changedFile)` | Ermittelt alle Quelldateien, die durch die Änderung einer Datei neu kompiliert werden müssen. | `sources`: Quelltexte je Dateiname<br>`changedFile`: geänderte Datei (Name wie in `sources`) | die geänderte Datei plus alle direkt oder transitiv abhängigen Dateien, sortiert; leer, wenn die geänderte Datei unbekannt ist | – |

## `GlslIncludeGraph.IncludeDirective`

```text
static final record GlslIncludeGraph.IncludeDirective
```

Eine `#include`-Direktive mit Zeilennummer für Fehlermeldungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `String` | Name der eingebundenen Datei |
| `line` | `int` | 1-basierte Zeilennummer der Direktive |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IncludeDirective(String target, int line)` | Validiert den Zieldateinamen. | `target`<br>`line` | `IllegalArgumentException`: bei leerem Ziel oder Zeilennummer kleiner 1 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String target()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `GpuFormatNegotiator`

```text
final class GpuFormatNegotiator
```

GPU-Formatverhandlung für komprimierte Texturen (`#5446`). Prüft zur Laufzeit die Auswahlkette `BC7 → S3TC → ASTC → ETC2 → RGBA8` gegen API, Version und Extensions des aktiven Kontexts und lädt die erste Texturvariante, die sowohl unterstützt als auch im Archiv vorhanden ist. Desktop-Familien (BCn) haben Vorrang, weil sie dort nativ dekodiert werden; ein GLES-Gerät ohne S3TC/BPTC fällt damit auf ASTC bzw. ETC2 zurück. Jeder Prüfschritt wird unter Kategorie `{@value #LOG_CATEGORY}` protokolliert (Log-Test der Auswahlkette). Variantenschema im Archiv: `<basis>.<suffix>.ktx` für komprimierte Formate (z. B. `textures/bg.astc.ktx`), `<basis>.png` als unkomprimierter Rückfall.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOG_CATEGORY` | `String` | `"GpuFormat"` | Log-Kategorie der Auswahlkette. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuFormatNegotiator(EngineLogger logger)` | Erzeugt einen Verhandler. | `logger`: Logger für die Auswahlkette (`null` = kein Logging) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String unsupportedReason(GpuFormatNegotiator.TextureFormat format, GpuFormatNegotiator.Capabilities caps)` | Liefert den Grund, warum ein Format nicht unterstützt wird, oder `null`, wenn es unterstützt ist. | `format`: Format<br>`caps`: Fähigkeiten | Ablehnungsgrund oder `null` | – |
| `static List<GpuFormatNegotiator.TextureFormat> supportedChain(GpuFormatNegotiator.Capabilities caps)` | Liefert alle unterstützten Formate in Präferenzreihenfolge. | `caps`: Fähigkeiten | unterstützte Formate (endet immer mit `TextureFormat#RGBA8`) | – |
| `GpuFormatNegotiator.Selection load(VfsSource archive, String basePath, GpuFormatNegotiator.Capabilities caps)` | Wählt das beste Format und lädt die passende Variante aus dem Archiv. | `archive`: Archiv-/Dateiquelle (z. B. `VpakVfsSource`)<br>`basePath`: Basispfad ohne Suffix, z. B. `textures/bg`<br>`caps`: Fähigkeiten | Auswahl | `IOException`: wenn keine Variante (auch nicht `.png`) vorhanden ist |

## `GpuFormatNegotiator.Api`

```text
static final enum GpuFormatNegotiator.Api
```

Grafik-API des Kontexts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPENGL` | Desktop-OpenGL (Core/Compat). |
| `OPENGL_ES` | OpenGL ES / WebGL 2. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuFormatNegotiator.Api[] values()` | – | – | – | – |
| `static GpuFormatNegotiator.Api valueOf(String name)` | – | `name` | – | – |

## `GpuFormatNegotiator.Capabilities`

```text
static final record GpuFormatNegotiator.Capabilities
```

Fähigkeiten des Grafikkontexts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `api` | `GpuFormatNegotiator.Api` | API |
| `major` | `int` | Hauptversion |
| `minor` | `int` | Nebenversion |
| `extensions` | `Set<String>` | Extension-Namen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Capabilities(GpuFormatNegotiator.Api api, int major, int minor, Set<String> extensions)` | Kopiert die Extensions unveränderlich. | `api`<br>`major`<br>`minor`<br>`extensions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean atLeast(int maj, int min)` | Prüft eine Mindestversion. | `maj`: Hauptversion<br>`min`: Nebenversion | `true`, wenn erfüllt | – |
| `static GpuFormatNegotiator.Capabilities fromCurrentGlContext()` | Liest die Fähigkeiten des aktuell gebundenen OpenGL-Kontexts (benötigt einen aktiven Kontext). | – | Fähigkeiten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GpuFormatNegotiator.Api api()` | – | – | – | – |
| `int major()` | – | – | – | – |
| `int minor()` | – | – | – | – |
| `Set<String> extensions()` | – | – | – | – |

## `GpuFormatNegotiator.Selection`

```text
static final record GpuFormatNegotiator.Selection
```

Ergebnis einer Verhandlung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `format` | `GpuFormatNegotiator.TextureFormat` | gewähltes Format |
| `path` | `String` | geladener Archivpfad |
| `data` | `byte[]` | Dateiinhalt |
| `chain` | `List<String>` | protokollierte Prüfschritte in Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Selection(GpuFormatNegotiator.TextureFormat format, String path, byte[] data, List<String> chain)` | Kopiert die Kette unveränderlich. | `format`<br>`path`<br>`data`<br>`chain` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GpuFormatNegotiator.TextureFormat format()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |
| `List<String> chain()` | – | – | – | – |

## `GpuFormatNegotiator.TextureFormat`

```text
static final enum GpuFormatNegotiator.TextureFormat
```

Texturformatfamilien in Präferenzreihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BC7` | BC7 (BPTC). |
| `S3TC` | S3TC/BC3 (DXT5). |
| `ASTC` | ASTC LDR. |
| `ETC2` | ETC2/EAC. |
| `RGBA8` | Unkomprimiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuFormatNegotiator.TextureFormat[] values()` | – | – | – | – |
| `static GpuFormatNegotiator.TextureFormat valueOf(String name)` | – | `name` | – | – |
| `String id()` | Kurz-ID des Formats. | – | ID | – |
| `String suffix()` | Dateisuffix der Variante. | – | Suffix inklusive Punkt | – |

## `GpuLifecycleController`

```text
final class GpuLifecycleController
```

Führt `GpuLifecycleMachine` an der `GpuRecipeRegistry` aus: GPU-Arbeit läuft nur, wenn der geprüfte Übergang sie freigibt (`#5607`). Nicht thread-sicher; alle Aufrufe auf dem Render-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuLifecycleController(GpuRecipeRegistry recipes)` | Erzeugt den Controller; die Ressourcen müssen im aktuellen Kontext bereits existieren. | `recipes`: Wiederherstellungsrezepte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void signal(GpuLifecycleMachine.Event event)` | Meldet ein Plattform- oder Frame-Ereignis; fällige Wiederherstellung läuft dabei sofort. | `event`: Ereignis (`GpuLifecycleMachine.Event#DRAW` über `draw(Runnable)`) | – | – |
| `boolean draw(Runnable work)` | Führt GPU-Zeichenarbeit aus, sofern ein Frame mit gültigem Kontext läuft. | `work`: GPU-Arbeit | `true`, wenn gezeichnet wurde | – |
| `GpuLifecycleMachine.State state()` | Aktueller Zustand. | – | Zustand | – |
| `GpuRecipeRegistry.Report lastRestore()` | Bericht der letzten Wiederherstellung. | – | Bericht oder `null` | – |

## `GpuLifecycleMachine`

```text
final class GpuLifecycleMachine
```

Formale Spezifikation der GPU-Lebenszyklus-Übergänge Suspend, Resume und Kontextverlust als reine Übergangsfunktion (`#5607`). Dieselbe Funktion prüft der `GpuLifecycleModelChecker` und führt der `GpuLifecycleController` aus. Annahme: Plattformereignisse werden auf dem Render-Thread zugestellt, also zwischen (nicht innerhalb) einzelner GPU-Befehlsfolgen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuLifecycleMachine.Transition next(GpuLifecycleMachine.State s, GpuLifecycleMachine.Event event)` | Totale Übergangsfunktion: jedes Ereignis ist in jedem Zustand definiert. | `s`: Zustand<br>`event`: Ereignis | Übergang | – |

## `GpuLifecycleMachine.Action`

```text
static final enum GpuLifecycleMachine.Action
```

GPU-Aktionen, die ein Übergang auslöst.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RESTORE` | Alte Handles verwerfen und alle Ressourcen neu erzeugen (braucht Kontext). |
| `DRAW` | Mit den Ressourcen zeichnen (braucht Kontext und gültige Ressourcen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuLifecycleMachine.Action[] values()` | – | – | – | – |
| `static GpuLifecycleMachine.Action valueOf(String name)` | – | `name` | – | – |

## `GpuLifecycleMachine.Event`

```text
static final enum GpuLifecycleMachine.Event
```

Plattform- und Frame-Ereignisse.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUSPEND` | App geht in den Hintergrund. |
| `RESUME` | App kommt in den Vordergrund. |
| `CONTEXT_LOST` | Der GL-Kontext ist verloren. |
| `CONTEXT_RESTORED` | Ein neuer GL-Kontext ist aktuell. |
| `FRAME_BEGIN` | Ein Frame beginnt. |
| `DRAW` | Im Frame wird gezeichnet. |
| `FRAME_END` | Der Frame endet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuLifecycleMachine.Event[] values()` | – | – | – | – |
| `static GpuLifecycleMachine.Event valueOf(String name)` | – | `name` | – | – |

## `GpuLifecycleMachine.State`

```text
static final record GpuLifecycleMachine.State
```

Zustand der Maschine.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `suspended` | `boolean` | App ist im Hintergrund |
| `contextAlive` | `boolean` | Kontext ist vorhanden |
| `resourcesValid` | `boolean` | Ressourcen gehören zum aktuellen Kontext |
| `inFrame` | `boolean` | ein Frame läuft |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INITIAL` | `GpuLifecycleMachine.State` | – | Startzustand: Vordergrund, Kontext und Ressourcen vorhanden, kein Frame. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(boolean suspended, boolean contextAlive, boolean resourcesValid, boolean inFrame)` | – | `suspended`<br>`contextAlive`<br>`resourcesValid`<br>`inFrame` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean suspended()` | – | – | – | – |
| `boolean contextAlive()` | – | – | – | – |
| `boolean resourcesValid()` | – | – | – | – |
| `boolean inFrame()` | – | – | – | – |

## `GpuLifecycleMachine.Transition`

```text
static final record GpuLifecycleMachine.Transition
```

Ergebnis eines Übergangs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `next` | `GpuLifecycleMachine.State` | Folgezustand |
| `actions` | `List<GpuLifecycleMachine.Action>` | auszuführende GPU-Aktionen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transition(GpuLifecycleMachine.State next, List<GpuLifecycleMachine.Action> actions)` | – | `next`<br>`actions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GpuLifecycleMachine.State next()` | – | – | – | – |
| `List<GpuLifecycleMachine.Action> actions()` | – | – | – | – |

## `GpuLifecycleModelChecker`

```text
final class GpuLifecycleModelChecker
```

Explizit-Zustands-Modellprüfer für `GpuLifecycleMachine` (`#5607`): Breitensuche über das Produkt aus Maschinenzustand und Umgebung. Die Umgebung führt unabhängig von der Maschine, ob wirklich ein Kontext existiert und ob die Ressourcen aus ihm stammen; Kontextverlust und -rückkehr können jederzeit eintreten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuLifecycleModelChecker.Result check(BiFunction<GpuLifecycleMachine.State, GpuLifecycleMachine.Event, GpuLifecycleMachine.Transition> step)` | Prüft die Übergangsfunktion erschöpfend. Eigenschaften: keine GPU-Aktion ohne Kontext, kein Zeichnen mit Ressourcen eines früheren Kontexts, und aus Vordergrund mit Kontext ist nie dauerhaft ohne Ressourcen. | `step`: Übergangsfunktion, im Betrieb `GpuLifecycleMachine::next` | Ergebnis | – |

## `GpuLifecycleModelChecker.Result`

```text
static final record GpuLifecycleModelChecker.Result
```

Ergebnis der Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `states` | `int` | Anzahl erreichter Zustände |
| `transitions` | `int` | Anzahl geprüfter Übergänge |
| `violation` | `Optional<GpuLifecycleModelChecker.Violation>` | erster Verstoß, leer wenn alle Zustände sicher sind |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int states, int transitions, Optional<GpuLifecycleModelChecker.Violation> violation)` | – | `states`<br>`transitions`<br>`violation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int states()` | – | – | – | – |
| `int transitions()` | – | – | – | – |
| `Optional<GpuLifecycleModelChecker.Violation> violation()` | – | – | – | – |

## `GpuLifecycleModelChecker.Violation`

```text
static final record GpuLifecycleModelChecker.Violation
```

Gefundener Verstoß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `trace` | `List<GpuLifecycleMachine.Event>` | kürzeste Ereignisfolge ab dem Startzustand |
| `reason` | `String` | verletzte Eigenschaft |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(List<GpuLifecycleMachine.Event> trace, String reason)` | – | `trace`<br>`reason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<GpuLifecycleMachine.Event> trace()` | – | – | – | – |
| `String reason()` | – | – | – | – |

## `GpuRecipeRegistry`

```text
final class GpuRecipeRegistry
```

Rezeptregister für GPU-Ressourcen (`#5560`): Zu jeder Ressource werden zwei Schritte hinterlegt, mit denen sie nach einem Kontextverlust neu entsteht. `forget` verwirft die alten Handles ohne GL-Aufrufe (der Kontext, der sie besaß, ist zerstört; ihre Namen dürfen im neuen Kontext nicht gelöscht werden), `recreate` legt die Ressource im aktuellen Kontext neu an. Die Wiederherstellung läuft deterministisch in Registrierungsreihenfolge. Nicht thread-sicher; gedacht für den Render-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuRecipeRegistry()` | Erzeugt ein leeres Register. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String name, Runnable forget, Runnable recreate)` | Hinterlegt das Rezept einer Ressource. | `name`: eindeutiger Name<br>`forget`: verwirft alte Handles ohne GL-Aufrufe<br>`recreate`: legt die Ressource im aktuellen Kontext neu an | – | `IllegalArgumentException`: wenn der Name bereits belegt ist |
| `boolean unregister(String name)` | Entfernt ein Rezept (Ressource wurde regulär freigegeben). | `name`: Name | `true`, wenn es das Rezept gab | – |
| `List<String> names()` | Namen der registrierten Ressourcen. | – | Namen in Registrierungsreihenfolge | – |
| `GpuRecipeRegistry.Report restoreAfterContextLoss()` | Stellt nach einem Kontextverlust alle Ressourcen wieder her: erst verwerfen alle Rezepte ihre Handles, dann entstehen die Ressourcen neu. Ein Fehler bei einer Ressource bricht die übrigen nicht ab. | – | Ergebnis | – |

## `GpuRecipeRegistry.Report`

```text
static final record GpuRecipeRegistry.Report
```

Ergebnis einer Wiederherstellung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `restored` | `List<String>` | Namen der neu erzeugten Ressourcen in Ausführungsreihenfolge |
| `failures` | `Map<String, String>` | fehlgeschlagene Ressourcen mit Fehlermeldung |
| `durationNanos` | `long` | Gesamtdauer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<String> restored, Map<String, String> failures, long durationNanos)` | – | `restored`<br>`failures`<br>`durationNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> restored()` | – | – | – | – |
| `Map<String, String> failures()` | – | – | – | – |
| `long durationNanos()` | – | – | – | – |

## `GpuTimestampProfiler`

```text
final class GpuTimestampProfiler implements AutoCloseable
```

GPU-Timestamp-Query-Profiler pro Render-Pass (`#1245`). Instrumentiert die Pässe `Pass` mit Hardware-Zeitstempeln (`glQueryCounter(..., GL_TIMESTAMP)`): je Frame ein umschließendes Frame-Intervall und je Pass ein Intervall (je zwei Zeitstempel). Die Query-Sätze sind mehrfach gepuffert (mindestens doppelt): Ein Satz wird erst beim Wiederverwenden bzw. per `collectAvailable()` ausgewertet und nur, wenn alle Ergebnisse als verfügbar gemeldet werden (`GL_QUERY_RESULT_AVAILABLE`). Andernfalls wird der Frame verworfen — es gibt nie einen Pipeline-Stall (`glFinish` oder blockierendes `GL_QUERY_RESULT`). Hinweis: Apple-OpenGL 4.1 (auf Metal) meldet für `GL_TIMESTAMP` 0 Zählerbits; dort wirft `openGl()`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuTimestampProfiler(GpuTimestampProfiler.IntervalQueries queries, int bufferCount)` | Erzeugt einen Profiler. | `queries`: Intervall-Query-Schnittstelle<br>`bufferCount`: Anzahl der Query-Sätze (mindestens 2 = doppelt gepuffert) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int timestampCounterBits()` | Liefert die Zählerbreite von `GL_TIMESTAMP` (`0` = nicht unterstützt). | – | Zählerbits | – |
| `static GpuTimestampProfiler.IntervalQueries openGl()` | OpenGL-Backend auf Basis von `glQueryCounter(..., GL_TIMESTAMP)` (zwei Zeitstempel je Intervall). Erfordert einen aktuellen GL-3.3-Kontext mit `timestampCounterBits()` `> 0`. | – | Query-Schnittstelle | `IllegalStateException`: wenn der Treiber keine GPU-Zeitstempel liefert |
| `void beginFrame()` | Beginnt einen Frame; wertet den wiederverwendeten Query-Satz nicht-blockierend aus. | – | – | – |
| `void beginPass(GpuTimestampProfiler.Pass pass)` | Beginnt einen Pass. | `pass`: Pass | – | – |
| `void endPass(GpuTimestampProfiler.Pass pass)` | Beendet den offenen Pass. | `pass`: Pass (muss dem offenen entsprechen) | – | – |
| `void endFrame()` | Beendet den Frame; seine Queries werden frühestens beim Wiederverwenden des Satzes ausgewertet. | – | – | – |
| `void collectAvailable()` | Wertet alle ausstehenden Sätze aus, deren Ergebnisse bereits verfügbar sind (nicht-blockierend). | – | – | – |
| `Optional<GpuTimestampProfiler.FrameTiming> poll()` | Entnimmt die älteste ausgewertete Frame-Zeit. | – | Frame-Zeit oder leer | – |
| `long droppedFrames()` | Anzahl verworfener Frames, deren Ergebnisse beim Wiederverwenden noch nicht vorlagen. | – | verworfene Frames | – |
| `void close()` | – | – | – | – |

## `GpuTimestampProfiler.FrameTiming`

```text
static final record GpuTimestampProfiler.FrameTiming
```

Ausgewertete Zeiten eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frameIndex` | `long` | Frame-Nummer |
| `frameNanos` | `long` | GPU-Zeit zwischen Frame-Start und Frame-Ende |
| `passNanos` | `long[]` | GPU-Zeit je `Pass` (Index = Ordinal; `0` wenn nicht ausgeführt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameTiming(long frameIndex, long frameNanos, long[] passNanos)` | Kopiert die Pass-Zeiten. | `frameIndex`<br>`frameNanos`<br>`passNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long[] passNanos()` | Liefert eine Kopie der Pass-Zeiten. | – | Pass-Zeiten | – |
| `long pass(GpuTimestampProfiler.Pass pass)` | Liefert die Zeit eines Passes. | `pass`: Pass | Nanosekunden | – |
| `long sumPassNanos()` | Summe aller Pass-Zeiten. | – | Nanosekunden | – |
| `double deviation()` | Relative Abweichung der Pass-Summe von der Frame-Zeit. | – | `\|Summe − Frame\| / Frame`, `NaN` ohne Frame-Zeit | – |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `long frameIndex()` | – | – | – | – |
| `long frameNanos()` | – | – | – | – |

## `GpuTimestampProfiler.IntervalQueries`

```text
static interface GpuTimestampProfiler.IntervalQueries
```

Abstraktion von GPU-Intervall-Queries (OpenGL oder Test-Double).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int create()` | Erzeugt ein Intervall-Query-Handle. | – | Handle | – |
| `void delete(int interval)` | Löscht ein Handle. | `interval`: Handle | – | – |
| `void begin(int interval)` | Markiert den Intervallbeginn im GPU-Befehlsstrom. | `interval`: Handle | – | – |
| `void end(int interval)` | Markiert das Intervallende im GPU-Befehlsstrom. | `interval`: Handle | – | – |
| `boolean available(int interval)` | Nicht-blockierende Verfügbarkeitsprüfung (`GL_QUERY_RESULT_AVAILABLE`). | `interval`: Handle | `true`, wenn das Ergebnis vorliegt | – |
| `long nanos(int interval)` | Liest ein verfügbares Ergebnis. | `interval`: Handle | Intervalldauer in Nanosekunden | – |

## `GpuTimestampProfiler.Pass`

```text
static final enum GpuTimestampProfiler.Pass
```

Instrumentierte Render-Pässe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHADOW` | Schatten-Pass. |
| `GEOMETRY` | Geometrie-Pass. |
| `POST_FX` | Post-Processing. |
| `TEXT` | Text-Rendering. |
| `STUDIO_UI` | Studio-UI. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuTimestampProfiler.Pass[] values()` | – | – | – | – |
| `static GpuTimestampProfiler.Pass valueOf(String name)` | – | `name` | – | – |

## `GyroClutchController`

```text
final class GyroClutchController
```

Gyro-Ratcheting- und Clutch-Pause-Steuerung mit sanfter 40-ms-Fade-Out-Rampe (`#2449`). Ermöglicht das ergonomische Auskuppeln von Gyro-Aiming per dedizierter Clutch-Taste, kapazitiver Touchpad-Berührung oder Trigger-Halbzug (mit Hysterese), damit beim Umsetzen der Hände kein Drift entsteht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FADE_OUT_SECONDS` | `double` | `0.04` | Standard-Fade-Out-Dauer in Sekunden (40 ms). |
| `DEFAULT_FADE_IN_SECONDS` | `double` | `0.04` | Standard-Fade-In-Dauer in Sekunden (40 ms). |
| `DEFAULT_TRIGGER_HALF_PULL` | `float` | `0.45` | Standard-Schwellwert für Trigger-Halbzug (`0..1`). |
| `DEFAULT_TRIGGER_HYSTERESIS` | `float` | `0.05` | Standard-Hysterese für Trigger-Halbzug (`0..1`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GyroClutchController()` | Erzeugt einen Controller mit 40-ms-Fade-Out/Fade-In im Modus `ActivationMode#CLUTCH_PAUSE`. | – | – |
| `GyroClutchController(double fadeOutSeconds, double fadeInSeconds)` | Erzeugt einen Controller mit konfigurierbaren Rampenzeiten. | `fadeOutSeconds`: Fade-Out-Dauer in Sekunden (`>= 0`)<br>`fadeInSeconds`: Fade-In-Dauer in Sekunden (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GyroClutchController.GyroDelta update(double rawYawDegrees, double rawPitchDegrees, double deltaSeconds, GyroClutchController.ClutchInput input)` | Wendet Clutch-Pause und sanfte Rampe auf ein vorintegriertes Gyro-Delta an. | `rawYawDegrees`: rohes Gier-Delta des Frames in Grad<br>`rawPitchDegrees`: rohes Nick-Delta des Frames in Grad<br>`deltaSeconds`: Frame-Dauer in Sekunden (`>= 0`)<br>`input`: ergonomischer Clutch-Eingabezustand | gedämpftes `GyroDelta` | – |
| `GyroClutchController.GyroDelta updateRates(double yawDegPerSec, double pitchDegPerSec, double deltaSeconds, GyroClutchController.ClutchInput input, GyroRwsScaler scaler)` | Skaliert rohe Winkelgeschwindigkeiten über `GyroRwsScaler` und wendet anschließend die Clutch-Rampe an. | `yawDegPerSec`: Gier-Winkelgeschwindigkeit in °/s<br>`pitchDegPerSec`: Nick-Winkelgeschwindigkeit in °/s<br>`deltaSeconds`: Frame-Dauer in Sekunden<br>`input`: Clutch-Eingabe<br>`scaler`: RWS-Skalierer | gedämpftes `GyroDelta` | – |
| `void reset()` | Setzt Rampe, Trigger-Hysterese und Toggle-Zustand zurück. | – | – | – |
| `double currentGain()` | Aktuelle Verstärkung in `[0, 1]`. | – | aktuelles Gain | – |
| `boolean isFullyMuted()` | Ob das Gyro-Delta vollständig auf `(0, 0)` abgeklungen ist. | – | `true` bei `gain == 0` | – |
| `GyroClutchController.ActivationMode getMode()` | Aktiver Betriebsmodus. | – | `ActivationMode` | – |
| `void setMode(GyroClutchController.ActivationMode mode)` | Setzt den Betriebsmodus und initialisiert den Startzustand passend. | `mode`: neuer Modus | – | – |
| `void setEnabledSources(Set<GyroClutchController.ClutchSource> sources)` | Konfiguriert die aktiven Auslösequellen. | `sources`: mindestens eine `ClutchSource` | – | – |
| `double getFadeOutSeconds()` | Konfigurierte Fade-Out-Dauer in Sekunden. | – | Fade-Out-Dauer | – |
| `void setFadeOutSeconds(double fadeOutSeconds)` | Setzt die Fade-Out-Dauer in Sekunden (`>= 0`). | `fadeOutSeconds`: Dauer in s | – | – |
| `double getFadeInSeconds()` | Konfigurierte Fade-In-Dauer in Sekunden. | – | Fade-In-Dauer | – |
| `void setFadeInSeconds(double fadeInSeconds)` | Setzt die Fade-In-Dauer in Sekunden (`>= 0`). | `fadeInSeconds`: Dauer in s | – | – |
| `void setTriggerHalfPull(float halfPullThreshold, float hysteresis)` | Konfiguriert Schwellwert und Hysterese für den Trigger-Halbzug. | `halfPullThreshold`: Aktivierungsschwelle in `(0, 1]`<br>`hysteresis`: Ausschalthysterese in `[0, halfPullThreshold]` | – | – |

## `GyroClutchController.ActivationMode`

```text
static final enum GyroClutchController.ActivationMode
```

Betriebsmodus der Clutch-Steuerung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLUTCH_PAUSE` | Aktive Quelle pausiert Gyro-Aiming (klassisches Ratcheting-Aussetzen). |
| `HOLD_TO_ENABLE` | Gyro-Aiming ist nur aktiv, solange eine Quelle berührt/gehalten wird (z. B. Touchpad-On). |
| `TOGGLE` | Steigende Flanke der Quelle schaltet Gyro-Pause abwechselnd ein und aus. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GyroClutchController.ActivationMode[] values()` | – | – | – | – |
| `static GyroClutchController.ActivationMode valueOf(String name)` | – | `name` | – | – |

## `GyroClutchController.ClutchInput`

```text
static final record GyroClutchController.ClutchInput
```

Rohzustand der ergonomischen Clutch-Eingaben in einem Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `clutchButtonDown` | `boolean` | ob die dedizierte Clutch-Taste gedrückt ist |
| `touchpadTouched` | `boolean` | ob das kapazitive Touchpad berührt wird |
| `triggerDeflection` | `float` | normierte Trigger-Auslenkung in `[0, 1]` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `GyroClutchController.ClutchInput` | – | Neutralzustand ohne aktive Auslöser. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClutchInput(boolean clutchButtonDown, boolean touchpadTouched, float triggerDeflection)` | – | `clutchButtonDown`<br>`touchpadTouched`<br>`triggerDeflection` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GyroClutchController.ClutchInput button(boolean down)` | Erzeugt einen Eingabezustand ausschließlich über die Clutch-Taste. | `down`: `true`, wenn Taste gedrückt | `ClutchInput` | – |
| `static GyroClutchController.ClutchInput touchpad(boolean touched)` | Erzeugt einen Eingabezustand ausschließlich über das kapazitive Touchpad. | `touched`: `true`, wenn berührt | `ClutchInput` | – |
| `static GyroClutchController.ClutchInput trigger(float deflection)` | Erzeugt einen Eingabezustand ausschließlich über den analogen Trigger. | `deflection`: Auslenkung `[0, 1]` | `ClutchInput` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean clutchButtonDown()` | – | – | – | – |
| `boolean touchpadTouched()` | – | – | – | – |
| `float triggerDeflection()` | – | – | – | – |

## `GyroClutchController.ClutchSource`

```text
static final enum GyroClutchController.ClutchSource
```

Unterstützte physische Auslösequellen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEDICATED_BUTTON` | Dedizierte Clutch-Taste auf Gamepad oder Tastatur. |
| `CAPACITIVE_TOUCHPAD` | Kapazitive Berührung auf dem DualSense-/Steam-Deck-Touchpad. |
| `TRIGGER_HALF_PULL` | Analoger Trigger-Halbzug ab Schwellwert mit Hysterese. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GyroClutchController.ClutchSource[] values()` | – | – | – | – |
| `static GyroClutchController.ClutchSource valueOf(String name)` | – | `name` | – | – |

## `GyroClutchController.GyroDelta`

```text
static final record GyroClutchController.GyroDelta
```

Gedämpftes Gyro-Kameradelta eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `yawDegrees` | `double` | gefilterte Gier-Drehung in Grad (`0.0` im vollständig pausierten Zustand) |
| `pitchDegrees` | `double` | gefilterte Nick-Drehung in Grad (`0.0` im vollständig pausierten Zustand) |
| `gain` | `double` | aktueller Rampen-Faktor in `[0, 1]` |
| `paused` | `boolean` | `true`, wenn aktuell pausiert wird oder bereits stumm ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GyroDelta(double yawDegrees, double pitchDegrees, double gain, boolean paused)` | – | `yawDegrees`<br>`pitchDegrees`<br>`gain`<br>`paused` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double yawDegrees()` | – | – | – | – |
| `double pitchDegrees()` | – | – | – | – |
| `double gain()` | – | – | – | – |
| `boolean paused()` | – | – | – | – |

## `GyroRwsScaler`

```text
final class GyroRwsScaler
```

Real-World-Sensitivity (RWS) für Gyro-Aiming (`#2431`). Die Empfindlichkeit wird in physischen Umdrehungen angegeben: `1.0x RWS` bedeutet 360° Kameradrehung pro 360° Controller-Drehung. Optional beschleunigt eine Schwellenwertkurve: Unterhalb von `slowThreshold` (°/s) gilt `slowRws`, oberhalb von `fastThreshold` `fastRws`, dazwischen linear interpoliert. Da die Empfindlichkeit nur von der Winkelgeschwindigkeit (nicht von der Frame-Dauer) abhängt und die Drehung als `Rate × Δt × RWS` integriert wird, ist das Ergebnis bei gleicher Bewegung unabhängig von der Framerate.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GyroRwsScaler(double rws)` | Konstante Empfindlichkeit ohne Beschleunigung. | `rws`: Real-World-Sensitivity (`> 0`) | – |
| `GyroRwsScaler(double slowRws, double fastRws, double slowThreshold, double fastThreshold)` | Empfindlichkeit mit Schwellenwert-Beschleunigungskurve. | `slowRws`: RWS bei langsamer Drehung<br>`fastRws`: RWS bei schneller Drehung<br>`slowThreshold`: Geschwindigkeit in °/s, bis zu der `slowRws` gilt<br>`fastThreshold`: Geschwindigkeit in °/s, ab der `fastRws` gilt (`>= slowThreshold`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double sensitivityAt(double degreesPerSecond)` | Effektive RWS bei einer Controller-Winkelgeschwindigkeit. | `degreesPerSecond`: Betrag der Winkelgeschwindigkeit in °/s | RWS-Faktor | – |
| `double cameraDegrees(double degreesPerSecond, double deltaSeconds)` | Kameradrehung eines Frames. | `degreesPerSecond`: Controller-Winkelgeschwindigkeit der Achse in °/s (vorzeichenbehaftet)<br>`deltaSeconds`: Frame-Dauer in Sekunden | Kameradrehung in Grad | – |
| `double[] cameraDegrees(double yawDegreesPerSecond, double pitchDegreesPerSecond, double deltaSeconds)` | Kameradrehung für Gier und Nick; die Beschleunigung nutzt den Betrag der Gesamtgeschwindigkeit. | `yawDegreesPerSecond`: Gier-Rate in °/s<br>`pitchDegreesPerSecond`: Nick-Rate in °/s<br>`deltaSeconds`: Frame-Dauer in Sekunden | `{yaw, pitch}` in Grad | – |

## `HapticAudioBridge`

```text
final class HapticAudioBridge
```

Latenzarme DSP-Brücke von einem Sub-Bass-/Transienten-Audiobus (60–220 Hz) zu DualSense Voice-Coil-Haptik-Frames bei 3 kHz (`#2444`). Die Pipeline verarbeitet Mono- oder Stereo-Audioblöcke ohne Allokationen auf dem Filterpfad: Biquad-Hochpass (60 Hz) → Biquad-Tiefpass (220 Hz, zugleich Anti-Aliasing für 3 kHz) → fraktionelles 3-kHz-Downsampling → schneller Peak-Limiter (`<= 0.95`) → Paketizer (Standard: 12 Stereo-Frames = 4,0 ms je Paket).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_INPUT_SAMPLE_RATE` | `int` | `48000` | Standard-Eingangsabtastrate in Hz. |
| `HAPTIC_SAMPLE_RATE` | `int` | `3000` | Zielabtastrate der DualSense-Voice-Coil-Aktuatoren in Hz. |
| `DEFAULT_HIGHPASS_HZ` | `float` | `60.0` | Untere Grenzfrequenz des Bandpasses in Hz. |
| `DEFAULT_LOWPASS_HZ` | `float` | `220.0` | Obere Grenzfrequenz des Bandpasses in Hz. |
| `DEFAULT_PEAK_LIMIT` | `float` | `0.95` | Hartes Limiter-Dach für Haptik-PCM-Samples. |
| `DEFAULT_PACKET_FRAMES` | `int` | `12` | Standard-Paketgröße in 3-kHz-Frames (12 Frames = 4,0 ms). |
| `DEFAULT_SOURCE_BUS` | `String` | `"sfx"` | Standardname des überwachten Audiobusses. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HapticAudioBridge()` | Erzeugt eine Brücke mit Standardwerten (48 kHz Eingang, 3 kHz Haptik, 12-Frame-Pakete, Peak-Limit `0.95`, Bus `"sfx"`). | – | – |
| `HapticAudioBridge(int inputSampleRate, int packetFrames, float peakLimit, String sourceBusName)` | Erzeugt eine konfigurierbare Haptik-DSP-Brücke. | `inputSampleRate`: Eingangsabtastrate in Hz (`>= 3000`)<br>`packetFrames`: Frames je Haptik-Paket bei 3 kHz (`>= 1`)<br>`peakLimit`: Limiter-Obergrenze in `(0, 0.95]`<br>`sourceBusName`: Name des verarbeiteten Audiobusses | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<HapticAudioBridge.HapticPcmFrame> feedBus(String busName, float[] monoSamples, int offset, int length, long sourceTimestampNanos)` | Speist einen benannten Audiobus ein; fremde Busnamen werden ignoriert. | `busName`: Busname (z. B. `"sfx"`)<br>`monoSamples`: Mono-Sample-Puffer<br>`offset`: Startindex im Puffer<br>`length`: Anzahl zu verarbeitender Samples<br>`sourceTimestampNanos`: Zeitstempel des Quellblocks in ns | neu erzeugte Haptik-Pakete aus diesem Block | – |
| `List<HapticAudioBridge.HapticPcmFrame> feedMono(float[] samples, int offset, int length, long sourceTimestampNanos)` | Speist einen Mono-Audioblock (wird symmetrisch auf Links/Rechts gelegt) in die Haptik-Pipeline ein. | `samples`: Mono-Sample-Puffer<br>`offset`: Startindex<br>`length`: Anzahl Samples<br>`sourceTimestampNanos`: Zeitstempel des Quellblocks in ns | neu erzeugte Haptik-Pakete | – |
| `List<HapticAudioBridge.HapticPcmFrame> feedStereoInterleaved(float[] interleaved, int offset, int frames, long sourceTimestampNanos)` | Speist einen interleavten Stereo-Audioblock (`L0, R0, L1, R1, ...`) ein. | `interleaved`: interleavter Stereo-Puffer<br>`offset`: Startindex im Float-Array<br>`frames`: Anzahl Stereo-Frames<br>`sourceTimestampNanos`: Zeitstempel des Quellblocks in ns | neu erzeugte Haptik-Pakete | – |
| `Optional<HapticAudioBridge.HapticPcmFrame> pollFrame()` | Entnimmt das älteste gepufferte Haptik-Paket. | – | nächstes Paket oder leer | – |
| `List<HapticAudioBridge.HapticPcmFrame> drainFrames()` | Entnimmt alle aktuell gepufferten Haptik-Pakete in FIFO-Reihenfolge. | – | Liste der Pakete | – |
| `void reset()` | Setzt Filterzustände, Resampler, Limiter und Paketpuffer zurück. | – | – | – |
| `void setFrameSink(Consumer<HapticAudioBridge.HapticPcmFrame> frameSink)` | Registriert einen direkten Callback für neu fertige Haptik-Pakete. | `frameSink`: Empfänger oder `null` | – | – |
| `void setClock(LongSupplier nanoClock)` | Setzt die Zeitquelle (standardmäßig `System#nanoTime()`). | `nanoClock`: Nanosekunden-Uhr | – | – |
| `void setBusGain(float busGain)` | Setzt die Bus-Verstärkung. | `busGain`: linearer Gain (`>= 0`) | – | – |
| `void setTransientGain(float transientGain)` | Setzt die Transienten-Verstärkung. | `transientGain`: linearer Gain (`>= 0`) | – | – |
| `int inputSampleRate()` | Eingangsabtastrate in Hz. | – | Abtastrate | – |
| `int hapticSampleRate()` | Ausgangsabtastrate für Haptik in Hz. | – | `{@value #HAPTIC_SAMPLE_RATE}` | – |
| `int packetFrames()` | Paketgröße in 3-kHz-Frames. | – | Frames pro Paket | – |
| `float peakLimit()` | Eingestelltes Peak-Limit. | – | Limiter-Schwellwert | – |
| `String sourceBusName()` | Name des abgehörten Audiobusses. | – | Busname | – |
| `long emittedFrameCount()` | Anzahl bisher erzeugter Haptik-Pakete. | – | Paketzähler | – |

## `HapticAudioBridge.HapticPcmFrame`

```text
static final record HapticAudioBridge.HapticPcmFrame
```

Paketierter Stereo-Haptik-Frame bei 3 kHz für DualSense Voice-Coil-Aktuatoren.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sequenceNumber` | `long` | fortlaufende Paketnummer ab 0 |
| `sampleRateHz` | `int` | Abtastrate in Hz (`HAPTIC_SAMPLE_RATE`) |
| `frameCount` | `int` | Anzahl Stereo-Frames in diesem Paket |
| `leftPcm` | `float[]` | normalisierte linke Haptik-Samples in `[-0.95, 0.95]` |
| `rightPcm` | `float[]` | normalisierte rechte Haptik-Samples in `[-0.95, 0.95]` |
| `interleavedPcm16` | `short[]` | interleavtes 16-Bit-PCM (`L0, R0, L1, R1, ...`) |
| `peakAmplitude` | `float` | maximaler Betrag aller float-Samples dieses Pakets |
| `sourceTimestampNanos` | `long` | Zeitstempel des eingespeisten Quellblocks in ns |
| `emittedTimestampNanos` | `long` | Zeitstempel bei Ausgabe dieses Pakets in ns |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HapticPcmFrame(long sequenceNumber, int sampleRateHz, int frameCount, float[] leftPcm, float[] rightPcm, short[] interleavedPcm16, float peakAmplitude, long sourceTimestampNanos, long emittedTimestampNanos)` | Validiert und kopiert alle Array-Puffer defensiv. | `sequenceNumber`<br>`sampleRateHz`<br>`frameCount`<br>`leftPcm`<br>`rightPcm`<br>`interleavedPcm16`<br>`peakAmplitude`<br>`sourceTimestampNanos`<br>`emittedTimestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long latencyNanos()` | Verstrichene Latenz zwischen Quellblock und Paketausgabe in Nanosekunden. | – | Latenz in ns (`>= 0`) | – |
| `double latencyMillis()` | Verstrichene Latenz zwischen Quellblock und Paketausgabe in Millisekunden. | – | Latenz in ms | – |
| `boolean isValid()` | Prüft Format-, Längen- und Limiter-Invarianten dieses Pakets. | – | `true`, wenn das Paket gültig ist und `peakAmplitude <= 0.95` einhält | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sequenceNumber()` | – | – | – | – |
| `int sampleRateHz()` | – | – | – | – |
| `int frameCount()` | – | – | – | – |
| `float[] leftPcm()` | – | – | – | – |
| `float[] rightPcm()` | – | – | – | – |
| `short[] interleavedPcm16()` | – | – | – | – |
| `float peakAmplitude()` | – | – | – | – |
| `long sourceTimestampNanos()` | – | – | – | – |
| `long emittedTimestampNanos()` | – | – | – | – |

## `HostCallbackFrameDriver`

```text
final class HostCallbackFrameDriver implements FrameDriver
```

Host-getriebener `FrameDriver` (`#5427`): Der Host (Browser, iOS, Android) ruft pro VSync eine der `on…`-Methoden auf; `start(FrameCallback)` kehrt sofort zurück. Zeitbasen werden auf Nanosekunden vereinheitlicht: `requestAnimationFrame` liefert Millisekunden (`DOMHighResTimeStamp`), `CADisplayLink` Sekunden (`CFTimeInterval`), `Choreographer` Nanosekunden. Der Rückgabewert der `on…`-Methoden entspricht dem erneuten Anfordern des nächsten Frames.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HostCallbackFrameDriver()` | Erzeugt einen ruhenden Treiber. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(FrameDriver.FrameCallback callback)` | – | `callback` | – | – |
| `void stop()` | – | – | – | – |
| `boolean isRunning()` | – | – | – | – |
| `long frameCount()` | – | – | – | – |
| `boolean onChoreographerFrame(long frameTimeNanos)` | Host-Frame mit Zeitstempel in Nanosekunden (Android `Choreographer.FrameCallback#doFrame`). | `frameTimeNanos`: Frame-Zeit in Nanosekunden | `true`, wenn der Host den nächsten Frame anfordern soll | – |
| `boolean onAnimationFrame(double timestampMillis)` | Browser-Frame (`requestAnimationFrame`-Rückruf). | `timestampMillis`: `DOMHighResTimeStamp` in Millisekunden | `true`, wenn `requestAnimationFrame` erneut aufgerufen werden soll | – |
| `boolean onDisplayLink(double timestampSeconds)` | iOS-Frame (`CADisplayLink.timestamp`). | `timestampSeconds`: Zeitstempel in Sekunden | `true`, wenn der Display-Link aktiv bleiben soll | – |

## `HotSwapPatchEngine`

```text
final class HotSwapPatchEngine<P>
```

Hot-Swap-Patch-Engine für `.vjava`-Statements und `@->{...}<<`-Blöcke im Live-Lauf (`#1239`). Die Engine verwaltet benannte Quell-Einheiten (z. B. Label-Statements und Java-Block-Code) als XXH3-64-Inhaltshashes. Ein beliebiger Thread (Datei-Watcher, Studio) reicht mit `submit(Map, Object)` einen neuen Stand ein; die Engine berechnet die Differenz (geändert/neu/entfernt) und hält den Patch bereit. Der Haupt-Loop ruft `applyAtStepBoundary()` unmittelbar vor dem nächsten Skript-Step auf: erst dort wird der Patch über den `PatchApplier` (z. B. `ScriptRuntime#hotSwapProject`) eingespielt. Damit bleibt der Instruktionszeiger stabil und alle Laufzeitvariablen bleiben unangetastet; ein fehlschlagender Patch (Compile-Fehler) lässt den laufenden Stand unverändert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotSwapPatchEngine(Map<String, String> initialUnits, HotSwapPatchEngine.PatchApplier<P> applier)` | Erzeugt eine Engine für den aktuell laufenden Stand. | `initialUnits`: Einheit → Quelltext des laufenden Stands<br>`applier`: spielt Patches an der Step-Grenze ein | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean submit(Map<String, String> units, P payload)` | Reicht einen neuen Quellstand ein (thread-sicher). Ein späterer Stand ersetzt einen noch nicht eingespielten früheren. | `units`: Einheit → Quelltext des neuen Stands<br>`payload`: Nutzlast für den `PatchApplier` | `true`, wenn sich mindestens eine Einheit unterscheidet und ein Patch bereitsteht | – |
| `boolean hasPending()` | Prüft, ob ein Patch auf die nächste Step-Grenze wartet. | – | `true` bei wartendem Patch | – |
| `Optional<HotSwapPatchEngine.PatchReport> applyAtStepBoundary()` | Spielt einen wartenden Patch ein; aufzurufen unmittelbar vor dem nächsten Skript-Step. | – | Bericht, oder leer, wenn kein Patch wartet | – |
| `long generation()` | Liefert die Anzahl erfolgreich eingespielter Patches. | – | Patch-Generation | – |

## `HotSwapPatchEngine.PatchApplier`

```text
static interface HotSwapPatchEngine.PatchApplier<P>
```

Spielt einen Patch atomar in die laufende Instanz ein.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(P payload, Set<String> changedUnits)` | Kompiliert und tauscht die geänderten Einheiten ein. | `payload`: Patch-Nutzlast<br>`changedUnits`: geänderte, neue und entfernte Einheiten | – | `Exception`: wenn der Patch nicht eingespielt werden kann (Stand bleibt unverändert) |

## `HotSwapPatchEngine.PatchReport`

```text
static final record HotSwapPatchEngine.PatchReport
```

Ergebnis eines Patch-Versuchs an einer Step-Grenze.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `generation` | `long` | Patch-Generation nach dem Versuch |
| `changedUnits` | `Set<String>` | Einheiten mit geändertem Inhalt |
| `addedUnits` | `Set<String>` | neu hinzugekommene Einheiten |
| `removedUnits` | `Set<String>` | entfernte Einheiten |
| `applied` | `boolean` | `true`, wenn der Patch eingespielt wurde |
| `error` | `String` | Fehlermeldung bei Misserfolg, sonst leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PatchReport(long generation, Set<String> changedUnits, Set<String> addedUnits, Set<String> removedUnits, boolean applied, String error)` | Erzwingt unveränderliche Mengen und eine nicht-leere Fehlerzeichenkette. | `generation`<br>`changedUnits`<br>`addedUnits`<br>`removedUnits`<br>`applied`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long generation()` | – | – | – | – |
| `Set<String> changedUnits()` | – | – | – | – |
| `Set<String> addedUnits()` | – | – | – | – |
| `Set<String> removedUnits()` | – | – | – | – |
| `boolean applied()` | – | – | – | – |
| `String error()` | – | – | – | – |

## `HttpVfsSource`

```text
final class HttpVfsSource implements VfsSource
```

Schreibgeschützte `VfsSource` über HTTP-Fetch (Web-Ziel: `fetch()` relativ zur Spiel-URL) (`#5424`). Der eigentliche Transport ist über `Fetcher` austauschbar (Browser-`fetch`, Mock in Tests, `urlConnectionFetcher(Duration)` auf dem Desktop). Erfolgreich geladene Dateien werden im Speicher zwischengespeichert. HTTP-Quellen sind nicht auflistbar; `list(String)` liefert nur bereits geladene Dateien.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HttpVfsSource(URI baseUri, HttpVfsSource.Fetcher fetcher)` | Erzeugt eine HTTP-Quelle. | `baseUri`: Basis-URI (wird um `/` ergänzt, falls nötig)<br>`fetcher`: Transport | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HttpVfsSource.Fetcher urlConnectionFetcher(Duration timeout)` | Transport über `HttpURLConnection` (`java.base`, keine Zusatzmodule). | `timeout`: Verbindungs- und Lese-Timeout | Fetcher | – |
| `URI baseUri()` | Basis-URI. | – | Basis-URI mit abschließendem `/` | – |
| `String describe()` | – | – | – | – |
| `boolean exists(String path)` | – | `path` | – | `IOException` |
| `byte[] read(String path)` | – | `path` | – | `IOException` |
| `List<String> list(String directory)` | – | `directory` | – | – |

## `HttpVfsSource.Fetcher`

```text
static interface HttpVfsSource.Fetcher
```

Transport-Abstraktion für einen einzelnen GET-Abruf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<byte[]> fetch(URI uri)` | Lädt eine Ressource. | `uri`: absolute URI | Inhalt oder leer bei HTTP 404 | `IOException`: bei anderen Fehlern |

## `IdleFrameThrottler`

```text
final class IdleFrameThrottler
```

Leerlauf-Bildratendrosselung (`#5479`): erkennt statische Dialogszenen ohne Animation und lässt nur bei Zustandsänderung neu rendern. Pro Frame fragt die Render-Schleife `shouldRender(long, boolean)` mit einem Hash des sichtbaren Szenenzustands (Text, Sprites, Cursor-Phase …) und einem Flag, ob irgendeine Animation, Transition, ein Video oder Partikel läuft. Antwort `false` heißt: das zuletzt gerenderte Bild ist weiterhin gültig, die Schleife überspringt das GPU-Rendering (und kann schlafen). Gerendert wird beim ersten Frame, bei Animation, bei geändertem Hash, nach `invalidate()` (z. B. Resize, Fokusgewinn, verlorener Kontext) und optional nach höchstens `maxSkippedFrames` aufeinanderfolgenden Auslassungen (Keep-Alive). Die Klasse ist nicht thread-sicher; sie gehört dem Render-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IdleFrameThrottler()` | Erzeugt eine Drossel ohne Keep-Alive. | – | – |
| `IdleFrameThrottler(int maxSkippedFrames)` | Erzeugt eine Drossel mit Keep-Alive. | `maxSkippedFrames`: höchstens so viele aufeinanderfolgende Frames werden übersprungen, danach wird zwingend gerendert; `0` = unbegrenzt | `IllegalArgumentException`: bei negativem Wert |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean shouldRender(long stateHash, boolean animating)` | Entscheidet für den aktuellen Frame, ob gerendert werden muss. | `stateHash`: Hash des sichtbaren Szenenzustands<br>`animating`: `true`, wenn Animation, Transition, Video, Partikel o. Ä. aktiv sind | `true`, wenn neu gerendert werden muss; `false`, wenn das letzte Bild weiterverwendet wird | – |
| `void invalidate()` | Erzwingt das Rendern des nächsten Frames (Resize, Fokusgewinn, Kontextverlust). | – | – | – |
| `long renderedFrames()` | Anzahl gerenderter Frames. | – | Zähler | – |
| `long skippedFrames()` | Anzahl übersprungener Frames. | – | Zähler | – |
| `double skippedRatio()` | Anteil übersprungener Frames an allen Entscheidungen. | – | Wert in `[0, 1]`; `0`, wenn noch nichts entschieden wurde | – |

## `ImuFusionEstimator`

```text
final class ImuFusionEstimator
```

6-DoF-IMU-Sensorfusion (`#2426`): Madgwick-Gradientenabstiegsfilter (IMU-Variante, Madgwick 2010) auf JOML-`Quaternionf` mit zwei Erweiterungen. • Driftkompensation: erkennt Stillstand (Beschleunigungsbetrag ≈ 1 g, kleine Drehrate über `Config#stationarySamples()` Samples) und schätzt den Gyro-Bias aller drei Achsen per exponentiellem Mittel (zunächst schnell mit `Config#biasTauFast()`, nach einer Sekunde Stillstand langsam mit `Config#biasTauSlow()`). Damit bleibt auch die per Beschleunigung nicht beobachtbare Gierachse stabil. • Adaptive Korrekturverstärkung: liegt die gemessene Schwerkraftrichtung im Stillstand mehr als `Config#fastThresholdDeg()` von der Schätzung entfernt (z. B. nach Neuinitialisierung oder Stoß), wird `beta` stetig um `Config#fastGain()` · (Fehler − Schwelle) in rad erhöht; bei Bewegung und kleinem Fehler gilt `Config#beta()`. Konventionen: Gyroskop in rad/s, Beschleunigung in g, beides im Sensorrahmen; die Orientierung `q` bildet Sensor- auf Weltkoordinaten ab (Welt-Z = oben). `playerOrientation(Quaternionf)` liefert die Orientierung relativ zur per `recenter()` festgelegten Blickrichtung (Gier-Referenz).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImuFusionEstimator()` | Erzeugt einen Schätzer mit `Config#defaults()`. | – | – |
| `ImuFusionEstimator(ImuFusionEstimator.Config config)` | Erzeugt einen Schätzer. | `config`: Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset()` | Setzt den Schätzer zurück; die erste Messung initialisiert die Neigung aus der Beschleunigung. | – | – | – |
| `void reset(Quaternionfc orientation)` | Setzt die Orientierung explizit (z. B. aus einem gespeicherten Zustand); Bias bleibt erhalten. | `orientation`: Sensor→Welt-Orientierung | – | – |
| `void update(float gx, float gy, float gz, float ax, float ay, float az, float dt)` | Verarbeitet ein Sample. | `gx`: Drehrate X (rad/s)<br>`gy`: Drehrate Y (rad/s)<br>`gz`: Drehrate Z (rad/s)<br>`ax`: Beschleunigung X (g)<br>`ay`: Beschleunigung Y (g)<br>`az`: Beschleunigung Z (g)<br>`dt`: Zeitschritt (s, `> 0`) | – | – |
| `void recenter()` | Legt die aktuelle Gier-Richtung als Player-Vorwärtsrichtung fest. | – | – | – |
| `float yawRadians()` | Gierwinkel der Welt-Orientierung (um Welt-Z). | – | Gier in rad | – |
| `Quaternionf worldOrientation(Quaternionf dest)` | Welt-Orientierung (Sensor → Welt). | `dest`: Ziel | `dest` | – |
| `Quaternionf playerOrientation(Quaternionf dest)` | Player-Space-Orientierung relativ zur `recenter()`-Referenz. | `dest`: Ziel | `dest` | – |
| `Vector3f gyroBias(Vector3f dest)` | Geschätzter Gyro-Bias. | `dest`: Ziel | `dest` in rad/s | – |
| `boolean isStationary()` | Ob aktuell Stillstand erkannt ist. | – | `true` bei Stillstand | – |
| `float gravityErrorDeg()` | Winkel zwischen gemessener und geschätzter Schwerkraftrichtung beim letzten Sample. | – | Grad | – |
| `boolean isInitialized()` | Ob die Orientierung initialisiert ist. | – | `true`, sobald eine gültige Beschleunigung verarbeitet oder `reset(Quaternionfc)` aufgerufen wurde | – |
| `static float angleBetweenDeg(Quaternionfc a, Quaternionfc b)` | Winkelabstand zweier Orientierungen. | `a`: erste Orientierung<br>`b`: zweite Orientierung | Winkel in Grad (`0..180`) | – |

## `ImuFusionEstimator.Config`

```text
static final record ImuFusionEstimator.Config
```

Filterparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `beta` | `float` | Basis-Verstärkung des Gradientenschritts |
| `fastGain` | `float` | proportionale Zusatzverstärkung oberhalb der Fehlerschwelle (pro rad) |
| `fastThresholdDeg` | `float` | Fehlerschwelle in Grad, ab der die adaptive Verstärkung greift |
| `stationaryGyro` | `float` | maximale Drehrate (rad/s) für Stillstand |
| `stationaryAccel` | `float` | maximale Abweichung des Beschleunigungsbetrags von 1 g für Stillstand |
| `stationarySamples` | `int` | aufeinanderfolgende Samples bis zur Stillstandserkennung |
| `biasTauFast` | `float` | Zeitkonstante (s) der Bias-Schätzung in der ersten Sekunde Stillstand |
| `biasTauSlow` | `float` | Zeitkonstante (s) der Bias-Schätzung danach |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(float beta, float fastGain, float fastThresholdDeg, float stationaryGyro, float stationaryAccel, int stationarySamples, float biasTauFast, float biasTauSlow)` | – | `beta`<br>`fastGain`<br>`fastThresholdDeg`<br>`stationaryGyro`<br>`stationaryAccel`<br>`stationarySamples`<br>`biasTauFast`<br>`biasTauSlow` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImuFusionEstimator.Config defaults()` | Standardwerte für Consumer-MEMS-IMUs mit 100–1000 Hz. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float beta()` | – | – | – | – |
| `float fastGain()` | – | – | – | – |
| `float fastThresholdDeg()` | – | – | – | – |
| `float stationaryGyro()` | – | – | – | – |
| `float stationaryAccel()` | – | – | – | – |
| `int stationarySamples()` | – | – | – | – |
| `float biasTauFast()` | – | – | – | – |
| `float biasTauSlow()` | – | – | – | – |

## `InMemoryVfsSource`

```text
final class InMemoryVfsSource implements VfsSource
```

Thread-sichere, beschreibbare `VfsSource` im Speicher (`#5424`). Dient als Speicher für Plattformen ohne persistenten Schreibzugriff (Web: IndexedDB-/OPFS-Ersatz) und als Fallback, wenn `PlatformCapabilities` keinen Schreibzugriff meldet (`#5425`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InMemoryVfsSource(String name)` | Erzeugt eine leere Quelle. | `name`: Name für `describe()` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String describe()` | – | – | – | – |
| `boolean exists(String path)` | – | `path` | – | – |
| `byte[] read(String path)` | – | `path` | – | `NoSuchFileException` |
| `List<String> list(String directory)` | – | `directory` | – | – |
| `boolean writable()` | – | – | – | – |
| `void write(String path, byte[] data)` | – | `path`<br>`data` | – | – |
| `boolean delete(String path)` | – | `path` | – | – |

## `InputActionContext`

```text
sealed interface InputActionContext
```

Gemeinsamer Vertrag eines Input-Kontexts im `InputActionStack` (`#2422`): entweder ein gestapeltes `InputActionSet` (Gameplay, UI, Fahrzeug, Dialog …) oder ein additiver `InputActionLayer`, der einzelne Aktionen seines Eltern-Sets überschattet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Eindeutiger Name des Kontexts. | – | Name | – |
| `int priority()` | Priorität; höhere Werte werden zuerst aufgelöst. | – | Priorität | – |
| `Map<String, List<String>> bindings()` | Aktionen in Deklarationsreihenfolge mit ihren Steuer-IDs (siehe `InputActionStack#key(int)` u. a.). | – | unveränderliche Zuordnung Aktion → Steuer-IDs | – |
| `boolean consumesInput()` | Ob ausgelöste Aktionen ihre Steuerelemente für tiefere Kontexte verbrauchen (Consume-Semantik). | – | `true`, wenn verbraucht wird | – |

## `InputActionLayer`

```text
final record InputActionLayer implements InputActionContext
```

Additiver Input-Layer (z. B. `AimingLayer`), der über einem Eltern-`InputActionSet` liegt und nur die selbst definierten Aktionen überschattet (`#2422`). Alle übrigen Aktionen des Eltern-Sets bleiben aktiv. Ein Layer wirkt nur, solange sein Eltern-Set im `InputActionStack` liegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Name |
| `parentSet` | `String` | Name des Eltern-Sets |
| `priority` | `int` | Priorität unter den Layern desselben Sets (höher = weiter oben) |
| `bindings` | `Map<String, List<String>>` | Aktion → Steuer-IDs in Deklarationsreihenfolge |
| `consumesInput` | `boolean` | ob ausgelöste Aktionen ihre Steuerelemente verbrauchen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputActionLayer(String name, String parentSet, int priority, Map<String, List<String>> bindings, boolean consumesInput)` | Validiert und kopiert die Bindungen defensiv. | `name`: eindeutiger Name<br>`parentSet`: Eltern-Set<br>`priority`: Priorität<br>`bindings`: Aktion → Steuer-IDs<br>`consumesInput`: Consume-Semantik | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputActionLayer.Builder builder(String name, String parentSet)` | Startet einen Builder (Priorität 0, verbrauchend). | `name`: Name des Layers<br>`parentSet`: Name des Eltern-Sets | Builder | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String parentSet()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `Map<String, List<String>> bindings()` | – | – | – | – |
| `boolean consumesInput()` | – | – | – | – |

## `InputActionLayer.Builder`

```text
static final class InputActionLayer.Builder
```

Fluent-Builder für `InputActionLayer`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InputActionLayer.Builder priority(int value)` | Setzt die Priorität. | `value`: Priorität | dieser Builder | – |
| `InputActionLayer.Builder consumesInput(boolean value)` | Setzt die Consume-Semantik. | `value`: `true`, wenn ausgelöste Aktionen Steuerelemente verbrauchen | dieser Builder | – |
| `InputActionLayer.Builder bind(String action, String... controls)` | Bindet eine Aktion an ein oder mehrere Steuerelemente (weitere Aufrufe ergänzen). | `action`: Aktionsname<br>`controls`: Steuer-IDs | dieser Builder | – |
| `InputActionLayer build()` | Erzeugt den Layer. | – | unveränderlicher Layer | – |

## `InputActionSet`

```text
final record InputActionSet implements InputActionContext
```

Gestapelter Input-Kontext (z. B. `Gameplay`, `UI`, `Vehicle`, `Dialogue`) für den `InputActionStack` (`#2422`). Ein Set ist entweder durchlässig (nicht definierte Aktionen werden an tiefere Sets weitergereicht) oder blockierend (tiefere Sets erhalten nichts mehr, typisch für modale Dialoge).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Name |
| `priority` | `int` | Priorität (höher = weiter oben; bei Gleichstand gewinnt das zuletzt gepushte Set) |
| `bindings` | `Map<String, List<String>>` | Aktion → Steuer-IDs in Deklarationsreihenfolge |
| `consumesInput` | `boolean` | ob ausgelöste Aktionen ihre Steuerelemente verbrauchen |
| `blocking` | `boolean` | ob tiefere Sets blockiert werden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputActionSet(String name, int priority, Map<String, List<String>> bindings, boolean consumesInput, boolean blocking)` | Validiert und kopiert die Bindungen defensiv. | `name`: eindeutiger Name<br>`priority`: Priorität<br>`bindings`: Aktion → Steuer-IDs<br>`consumesInput`: Consume-Semantik<br>`blocking`: blockierend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputActionSet.Builder builder(String name)` | Startet einen Builder (Priorität 0, verbrauchend, durchlässig). | `name`: Name des Sets | Builder | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `Map<String, List<String>> bindings()` | – | – | – | – |
| `boolean consumesInput()` | – | – | – | – |
| `boolean blocking()` | – | – | – | – |

## `InputActionSet.Builder`

```text
static final class InputActionSet.Builder
```

Fluent-Builder für `InputActionSet`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InputActionSet.Builder priority(int value)` | Setzt die Priorität. | `value`: Priorität | dieser Builder | – |
| `InputActionSet.Builder consumesInput(boolean value)` | Setzt die Consume-Semantik. | `value`: `true`, wenn ausgelöste Aktionen Steuerelemente verbrauchen | dieser Builder | – |
| `InputActionSet.Builder blocking(boolean value)` | Markiert das Set als blockierend. | `value`: `true` für blockierend | dieser Builder | – |
| `InputActionSet.Builder bind(String action, String... controls)` | Bindet eine Aktion an ein oder mehrere Steuerelemente (weitere Aufrufe ergänzen). | `action`: Aktionsname<br>`controls`: Steuer-IDs | dieser Builder | – |
| `InputActionSet build()` | Erzeugt das Set. | – | unveränderliches Set | – |

## `InputActionStack`

```text
final class InputActionStack
```

Hierarchische Action-Set- und Layer-Stack-Engine (`#2422`). Auflösung pro Frame (`resolve(ControlReader)`), deterministisch und unabhängig von Hash-Reihenfolgen: • Sets werden nach Priorität absteigend sortiert, bei Gleichstand gewinnt das später gepushte Set. • Direkt über jedem Set liegen seine aktiven `InputActionLayer` (Priorität absteigend, bei Gleichstand der später aktivierte zuerst). • Die Kontexte werden von oben nach unten durchlaufen. Die erste Definition einer Aktion besitzt sie (Überschattung); tiefere Definitionen derselben Aktion werden ignoriert, alle anderen Aktionen werden weitergereicht. • Löst eine Aktion eines verbrauchenden Kontexts aus, sind ihre betätigten Steuerelemente für alle tieferen Kontexte verbraucht (Consume-Semantik), z. B. Bestätigen im UI vs. Springen im Gameplay. • Ein blockierendes Set beendet die Auflösung nach sich selbst. Steuer-IDs sind Zeichenketten der Form `key:<glfw>`, `mouse:<glfw>`, `pad:<glfw>`, `axis:<glfw>`, `axis+:<glfw>` bzw. `axis-:<glfw>` (nur positive/negative Halbachse) oder beliebige virtuelle IDs, die ein eigener `ControlReader` beantwortet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_ACTIVATION_THRESHOLD` | `float` | `0.25` | Standard-Schwelle, ab der ein Steuerwert eine Aktion auslöst. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputActionStack()` | Erzeugt einen leeren Stack mit `DEFAULT_ACTIVATION_THRESHOLD`. | – | – |
| `InputActionStack(float activationThreshold)` | Erzeugt einen leeren Stack. | `activationThreshold`: Schwelle in `(0, 1]` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String key(int glfwKey)` | Steuer-ID einer GLFW-Taste. | `glfwKey`: GLFW-Tastencode | Steuer-ID | – |
| `static String mouseButton(int glfwButton)` | Steuer-ID einer GLFW-Maustaste. | `glfwButton`: GLFW-Maustaste | Steuer-ID | – |
| `static String gamepadButton(int glfwButton)` | Steuer-ID einer Gamepad-Taste des aktiven Gamepads. | `glfwButton`: GLFW-Gamepad-Taste | Steuer-ID | – |
| `static String gamepadAxis(int glfwAxis)` | Steuer-ID einer vollen Gamepad-Achse (`-1..1`). | `glfwAxis`: GLFW-Gamepad-Achse | Steuer-ID | – |
| `void pushSet(InputActionSet set)` | Pusht ein Set (Namen müssen im Stack eindeutig sein). | `set`: Set | – | `IllegalStateException`: wenn ein Set gleichen Namens bereits liegt |
| `InputActionSet popSet()` | Entfernt das zuletzt gepushte Set. | – | entferntes Set | `IllegalStateException`: wenn der Stack leer ist |
| `boolean removeSet(String name)` | Entfernt ein Set per Namen. | `name`: Set-Name | `true`, wenn entfernt | – |
| `void enableLayer(InputActionLayer layer)` | Aktiviert einen Layer (ein bereits aktiver Layer gleichen Namens wird ersetzt und rückt nach oben). | `layer`: Layer | – | – |
| `boolean disableLayer(String name)` | Deaktiviert einen Layer. | `name`: Layer-Name | `true`, wenn er aktiv war | – |
| `boolean isLayerEnabled(String name)` | Ob ein Layer aktiv ist. | `name`: Layer-Name | `true`, wenn aktiv | – |
| `List<InputActionContext> effectiveContexts()` | Wirksame Kontexte von oben nach unten (Layer ohne liegendes Eltern-Set entfallen; nach einem blockierenden Set wird abgeschnitten). | – | Kontexte in Auflösungsreihenfolge | – |
| `InputActionStack.Resolution resolve(InputActionStack.ControlReader reader)` | Löst alle Aktionen für den aktuellen Frame auf und aktualisiert die Flanken-Erkennung. | `reader`: Steuerwerte dieses Frames | Auflösung | – |
| `int setCount()` | Anzahl gepushter Sets. | – | Anzahl | – |

## `InputActionStack.ControlReader`

```text
static interface InputActionStack.ControlReader
```

Liefert den aktuellen Wert eines Steuerelements (`0` = unbetätigt, digital `1`, analog `-1..1`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float value(String controlId)` | Wert eines Steuerelements. | `controlId`: Steuer-ID | aktueller Wert | – |
| `static InputActionStack.ControlReader of(Map<String, Float> values)` | Reader über einer festen Zuordnung (fehlende IDs = 0). | `values`: Steuer-ID → Wert | Reader | – |
| `static InputActionStack.ControlReader of(InputManager input)` | Reader über dem `InputManager` (Tastatur, Maus, aktives Gamepad). | `input`: Input-Manager | Reader | – |

## `InputActionStack.Resolution`

```text
static final record InputActionStack.Resolution
```

Ergebnis einer Auflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `actions` | `Map<String, InputActionStack.ResolvedAction>` | Aktionen in Auflösungsreihenfolge |
| `contextOrder` | `List<String>` | durchlaufene Kontexte von oben nach unten |
| `consumedControls` | `Set<String>` | in diesem Frame verbrauchte Steuer-IDs |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Resolution(Map<String, InputActionStack.ResolvedAction> actions, List<String> contextOrder, Set<String> consumedControls)` | Kopiert die Bestandteile unveränderlich. | `actions`: Aktionen<br>`contextOrder`: Kontexte<br>`consumedControls`: verbrauchte Steuer-IDs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isActive(String action)` | Ob die Aktion aktiv ist. | `action`: Aktionsname | `true`, wenn aktiv | – |
| `boolean justPressed(String action)` | Ob die Aktion in diesem Frame aktiv wurde. | `action`: Aktionsname | `true`, wenn gerade gedrückt | – |
| `float value(String action)` | Wert der Aktion (0, wenn nicht definiert). | `action`: Aktionsname | Wert | – |
| `String owner(String action)` | Besitzender Kontext der Aktion oder `null`, wenn keine Ebene sie definiert bzw. sie blockiert ist. | `action`: Aktionsname | Kontextname oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, InputActionStack.ResolvedAction> actions()` | – | – | – | – |
| `List<String> contextOrder()` | – | – | – | – |
| `Set<String> consumedControls()` | – | – | – | – |

## `InputActionStack.ResolvedAction`

```text
static final record InputActionStack.ResolvedAction
```

Aufgelöster Zustand einer Aktion in einem Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | Aktionsname |
| `owner` | `String` | Name des besitzenden Kontexts |
| `value` | `float` | stärkster nicht verbrauchter Steuerwert (vorzeichenbehaftet) |
| `active` | `boolean` | ob die Aktivierungsschwelle überschritten ist |
| `justPressed` | `boolean` | ob die Aktion in diesem Frame aktiv wurde |
| `justReleased` | `boolean` | ob die Aktion in diesem Frame inaktiv wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResolvedAction(String action, String owner, float value, boolean active, boolean justPressed, boolean justReleased)` | – | `action`<br>`owner`<br>`value`<br>`active`<br>`justPressed`<br>`justReleased` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String owner()` | – | – | – | – |
| `float value()` | – | – | – | – |
| `boolean active()` | – | – | – | – |
| `boolean justPressed()` | – | – | – | – |
| `boolean justReleased()` | – | – | – | – |

## `InputDeviceAndAccessibilityServices`

```text
final class InputDeviceAndAccessibilityServices
```

Input device buffering, UI key-repeat timing, touch/pen gestures, one-hand accessibility profiles, physical keyboard scancode layout mapping, OS shortcut translation, gamepad hardware profiles, cursor/focus lifecycle management, and clipboard abstraction (`#0601`, `#0604`–`#0615`, `#0619`, `#0620`, `#0623`, `#0627`, `#0630`–`#0632`, `#0635`, `#0640`, `#0644`, `#0646`, `#0647`, `#0660`, `#0662`, `#0668`, `#0669`, `#0671`, `#0672`, `#0674`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputDeviceAndAccessibilityServices.StickVector scaleCameraLook(double deltaX, double deltaY, float sensitivity, boolean invertY, double dtSeconds)` | Scales pointer/look deltas in a frame-rate independent manner with Y-invert preference (`#0622`, `#0623`). | `deltaX`: horizontal movement or stick rate<br>`deltaY`: vertical movement or stick rate<br>`sensitivity`: user sensitivity multiplier clamped to `[0.2, 3.0]`<br>`invertY`: invert Y flag<br>`dtSeconds`: frame delta time in seconds | scaled `StickVector` | – |
| `static List<InputManager.TimestampedInputEvent> snapshotEvents(InputManager input)` | Returns immutable view list of recent sub-frame events from `input` safely for tooling tests. | `input`: source `InputManager` | list of `InputManager.TimestampedInputEvent` | – |

## `InputDeviceAndAccessibilityServices.AccessibilityHoldController`

```text
static final class InputDeviceAndAccessibilityServices.AccessibilityHoldController
```

Handles accessibility hold-vs-mash, toggle-vs-hold skip/sprint, 0.7 s hold-to-confirm bars, 300 ms gamepad skip delay, and hold-key paced auto-advance (`#0609`, `#0627`, `#0630`, `#0660`, `#0668`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AccessibilityHoldController()` | Creates an `AccessibilityHoldController`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double updateMashOrHold(boolean simplifyHoldInputs, boolean isHeld, boolean justPressed, double dtSeconds)` | Updates QTE/mash progress under either normal rapid tapping or accessibility hold (`#0609`). | `simplifyHoldInputs`: preference flag replacing mashing with hold<br>`isHeld`: whether action button is currently held<br>`justPressed`: whether action button transitioned to pressed this frame<br>`dtSeconds`: frame delta seconds | normalized completion progress in `[0.0, 1.0]` | – |
| `boolean updateSkipState(boolean toggleMode, boolean held, boolean justPressed)` | Evaluates hold-vs-toggle skip state (`#0603`, `#0627`). | `toggleMode`: whether toggle mode is active in preferences<br>`held`: whether skip key/bumper is held<br>`justPressed`: whether skip key/bumper was pressed this frame | `true` while skip mode is active | – |
| `boolean updateGamepadSkipWithDelay(boolean triggerHeld, double dtSeconds)` | Evaluates gamepad skip activation with a mandatory 300 ms hold threshold (`#0660`). | `triggerHeld`: whether gamepad skip trigger/bumper is held<br>`dtSeconds`: frame delta seconds | `true` only after held for `>= 0.300 s` | – |
| `boolean updateHoldToConfirm(boolean held, double dtSeconds)` | Updates destructive action confirmation hold bar (0.7 s required; cancels cleanly on early release) (`#0630`). | `held`: whether confirm button is held<br>`dtSeconds`: frame delta seconds | `true` only at the frame hold reaches 100% | – |
| `double getHoldConfirmProgress()` | Returns current normalized hold-to-confirm bar progress in `[0, 1]`. | – | progress fraction | – |
| `boolean updateHoldKeyAutoAdvance(boolean held, int wordCount, double wordsPerSec, double dtSeconds)` | Advances accessible paced auto-advance while Advance key is held, paced by word count (`#0668`). | `held`: whether Space/mouse hold auto-advance is active<br>`wordCount`: word count of visible line<br>`wordsPerSec`: configured reading pace (e.g. `4.0`)<br>`dtSeconds`: frame delta seconds | `true` when reading interval elapses and dialogue should advance once | – |

## `InputDeviceAndAccessibilityServices.ActionInputBuffer`

```text
static final class InputDeviceAndAccessibilityServices.ActionInputBuffer
```

Action buffering queue retaining recent jump/menu button presses for 120 ms so inputs pressed right before landing or screen activation trigger cleanly (`#0604`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BUFFER_WINDOW_SECONDS` | `double` | `0.12` | Default action buffer lifetime (120 ms). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActionInputBuffer()` | Creates an `ActionInputBuffer` with the default 120 ms window. | – | – |
| `ActionInputBuffer(double bufferWindowSeconds)` | Creates an `ActionInputBuffer` with custom retention duration. | `bufferWindowSeconds`: positive buffer window in seconds | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enqueue(String action)` | Enqueues `action` with full buffer lifetime. | `action`: action identifier (e.g. `"jump"`, `"confirm"`) | – | – |
| `void update(double dtSeconds)` | Advances timers by `dtSeconds` and expires elapsed actions. | `dtSeconds`: delta time in seconds | – | – |
| `boolean consume(String action)` | Consumes `action` immediately when present in the active buffer window. | `action`: action identifier | `true` if buffered action was consumed | – |

## `InputDeviceAndAccessibilityServices.ClipboardBridge`

```text
static interface InputDeviceAndAccessibilityServices.ClipboardBridge
```

Platform clipboard abstraction without `I`-prefix supporting native GLFW or headless RAM mocks (`#0669`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getClipboardString()` | Reads current clipboard UTF-8 string. | – | clipboard text (never null; empty if blank) | – |
| `void setClipboardString(String text)` | Writes UTF-8 string into clipboard. | `text`: clipboard content | – | – |

## `InputDeviceAndAccessibilityServices.ControllerGlyphStyle`

```text
static final enum InputDeviceAndAccessibilityServices.ControllerGlyphStyle
```

Controller family glyph sets auto-detected from USB VID/PID or device names (`#0672`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `XBOX` | Microsoft Xbox buttons (A/B/X/Y). |
| `PLAYSTATION` | Sony DualSense/DualShock PlayStation buttons (Cross/Circle/Square/Triangle). |
| `NINTENDO` | Nintendo Switch Pro buttons (B/A/Y/X). |
| `GENERIC_ABXY` | Generic ABXY fallback. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputDeviceAndAccessibilityServices.ControllerGlyphStyle[] values()` | – | – | – | – |
| `static InputDeviceAndAccessibilityServices.ControllerGlyphStyle valueOf(String name)` | – | `name` | – | – |

## `InputDeviceAndAccessibilityServices.CursorAndFocusPolicy`

```text
static final class InputDeviceAndAccessibilityServices.CursorAndFocusPolicy
```

Manages HiDPI retina letterbox coordinates, idle cursor auto-hide on gamepad, 3D cursor lock &amp; guaranteed shutdown unlock, mouse hover takeover suppression, window focus cleanup, fullscreen geometry restore, and dual-window focus requests (`#0613`–`#0615`, `#0631`, `#0632`, `#0635`, `#0662`, `#0674`, `#0678`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CursorAndFocusPolicy()` | Creates a `CursorAndFocusPolicy`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean updateCursorAutoHide(boolean hideCursorOnGamepad, double mouseDeltaPx, boolean gamepadUsed, double dtSeconds)` | Updates cursor visibility: hides cursor after 2 s without mouse motion when using gamepad, and reveals immediately once cursor delta exceeds 4 px (`#0614`). | `hideCursorOnGamepad`: preference toggle<br>`mouseDeltaPx`: cursor movement distance in logical px this frame<br>`gamepadUsed`: whether gamepad input occurred recently<br>`dtSeconds`: frame delta time | `true` if OS cursor should be hidden | – |
| `static boolean shouldMouseHoverTakeFocus(double mouseDeltaPx)` | Evaluates whether mouse hover may hijack keyboard focus (only when mouse intentionally moves over a widget, never when idle) (`#0635`). | `mouseDeltaPx`: mouse movement in pixels this frame | `true` if mouse cursor should take widget focus | – |
| `boolean updateRelativeMouseLock(boolean inWasd3dMode, boolean pauseOrMenuOpen)` | Configures relative 3D pointer lock, releasing immediately when menus/pause are open (`#0615`). | `inWasd3dMode`: whether 3D exploration mode is active<br>`pauseOrMenuOpen`: whether pause/escape modal is open | `true` if cursor should be disabled/locked (`GLFW_CURSOR_DISABLED`) | – |
| `void forceReleaseCursor()` | Guaranteed `finally`-safe release restoring normal visible OS cursor mode (`#0674`). | – | – | – |
| `boolean isRelativeMouseLocked()` | Returns whether relative 3D cursor lock is currently active. | – | `true` if locked | – |
| `Optional<InputDeviceAndAccessibilityServices.CursorAndFocusPolicy.WindowBounds> toggleFullscreen(InputDeviceAndAccessibilityServices.CursorAndFocusPolicy.WindowBounds currentBounds)` | Toggles fullscreen state while preserving windowed position and size for restore (`#0662`). | `currentBounds`: current window bounds when transitioning out of windowed mode | target `WindowBounds` when returning to windowed mode, or empty when entering fullscreen | – |
| `boolean isFullscreen()` | Returns whether fullscreen mode is currently active. | – | `true` if fullscreen | – |

## `InputDeviceAndAccessibilityServices.CursorAndFocusPolicy.WindowBounds`

```text
static final record InputDeviceAndAccessibilityServices.CursorAndFocusPolicy.WindowBounds
```

Saved windowed rectangle for clean F11/Alt+Enter fullscreen restoration (`#0662`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | window X position |
| `y` | `int` | window Y position |
| `width` | `int` | window width in pixels |
| `height` | `int` | window height in pixels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindowBounds(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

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

## `InputDeviceAndAccessibilityServices.GamepadDeviceProfiles`

```text
static final class InputDeviceAndAccessibilityServices.GamepadDeviceProfiles
```

SDL\_GameControllerDB mapping registry, proportional left-stick WASD vector scaling, trigger normalization `[-1..1] -> [0..1]`, D-Pad/Stick same-frame edge debouncing, controller glyph detection, disconnect auto-pause, and clamped haptics (`#0601`, `#0610`, `#0620`, `#0640`, `#0646`, `#0647`, `#0672`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GamepadDeviceProfiles()` | Creates a `GamepadDeviceProfiles` manager. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int loadSdlMappings(String dbText)` | Parses and registers SDL\_GameControllerDB lines (`#0610`). | `dbText`: text containing comma-separated SDL controller mapping lines | count of parsed controller mappings | – |
| `Optional<InputDeviceAndAccessibilityServices.GamepadDeviceProfiles.SdlControllerMapping> findByGuid(String guid)` | Looks up a loaded SDL controller mapping by GUID. | `guid`: controller GUID | matching `SdlControllerMapping` if present | – |
| `static InputDeviceAndAccessibilityServices.StickVector readProportionalLeftStick(InputManager input)` | Computes proportional WASD velocity vector from GLFW left analog stick respecting radial deadzone (`#0601`). | `input`: input manager | `StickVector` scaled linearly in `[0, 1]` magnitude (0.5 stick -&gt; 0.5 speed) | – |
| `static float normalizeTrigger(float rawTriggerAxis)` | Normalizes GLFW analog trigger axis from `[-1.0, 1.0]` into `[0.0, 1.0]` (`#0640`). | `rawTriggerAxis`: GLFW axis reading (`-1` unpressed, `+1` fully pressed) | normalized trigger travel in `[0.0, 1.0]` | – |
| `static InputDeviceAndAccessibilityServices.ControllerGlyphStyle detectGlyphStyle(int vendorId, int productId, String deviceName)` | Detects controller glyph style using standard USB Vendor/Product IDs or device name (`#0672`). | `vendorId`: USB vendor ID (e.g. `0x054C` Sony, `0x045E` Microsoft, `0x057E` Nintendo)<br>`productId`: USB product ID<br>`deviceName`: optional device name fallback | detected `ControllerGlyphStyle` | – |
| `static boolean shouldAutoPauseOnDisconnect(boolean wasGamepadActiveBefore, boolean isGamepadConnectedNow, boolean inActionOrWasdScene)` | Evaluates whether active gameplay/WASD should auto-pause upon controller disconnect (`#0646`). | `wasGamepadActiveBefore`: previous frame gamepad active status<br>`isGamepadConnectedNow`: current frame gamepad active status<br>`inActionOrWasdScene`: whether an interactive arena or timed scene is running | `true` if pause should activate immediately | – |
| `boolean pollCombinedDirectionEdge(boolean dpadDown, boolean stickActive, int dirIndex)` | Combines simultaneous D-Pad and left-stick navigation inputs with edge debouncing so pressing both in the same frame triggers at most ONE navigation step (`#0647`). | `dpadDown`: D-pad button state<br>`stickActive`: analog stick past threshold<br>`dirIndex`: 0=UP, 1=DOWN, 2=LEFT, 3=RIGHT | `true` on rising edge only | – |

## `InputDeviceAndAccessibilityServices.GamepadDeviceProfiles.SdlControllerMapping`

```text
static final record InputDeviceAndAccessibilityServices.GamepadDeviceProfiles.SdlControllerMapping
```

Parsed SDL GameControllerDB entry (`#0610`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `guid` | `String` | controller GUID string |
| `name` | `String` | device display name |
| `rawLine` | `String` | normalized SDL mapping line |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SdlControllerMapping(String guid, String name, String rawLine)` | – | `guid`<br>`name`<br>`rawLine` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String guid()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String rawLine()` | – | – | – | – |

## `InputDeviceAndAccessibilityServices.InMemoryClipboardBridge`

```text
static final class InputDeviceAndAccessibilityServices.InMemoryClipboardBridge implements InputDeviceAndAccessibilityServices.ClipboardBridge
```

Pure-RAM `ClipboardBridge` for deterministic headless tests (`#0669`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InMemoryClipboardBridge()` | Creates an empty `InMemoryClipboardBridge`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getClipboardString()` | – | – | – | – |
| `void setClipboardString(String text)` | – | `text` | – | – |

## `InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper`

```text
static final class InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper
```

Scancode-aware logical keyboard layout profiles mapping physical WASD positions across QWERTY, QWERTZ, AZERTY (`ZQSD`), and DVORAK (`,AOE`) (`#0611`) plus platform shortcuts (`#0619`, `#0644`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyboardLayoutScancodeMapper()` | Creates a `KeyboardLayoutScancodeMapper`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, Integer> resolveDirectionalKeys(InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout layout)` | Returns default movement keys (up, left, down, right) for the given keyboard layout (`#0611`). | `layout`: target keyboard layout | immutable map of `"up"`, `"left"`, `"down"`, `"right"` to GLFW key codes | – |
| `static boolean isPlatformCommandDown(InputManager input, String osName)` | Checks whether the platform Studio command modifier (`Ctrl` or macOS `Super/Cmd`) is active (`#0619`). | `input`: input manager<br>`osName`: operating system name (`System.getProperty("os.name")`) | `true` if platform command modifier is pressed | – |
| `static boolean isStickyKeyFriendly(int binding, boolean requiresSimultaneousChord)` | Verifies sticky-key friendliness: gameplay action lists stay single-key without forced chords (`#0644`). | `binding`: action key code<br>`requiresSimultaneousChord`: whether caller wants a simultaneous multi-key chord | `true` when compliant with single-key sticky-key accessibility | – |

## `InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout`

```text
static final enum InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout
```

Supported physical layout presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `QWERTY` | Standard US QWERTY layout. |
| `QWERTZ` | German QWERTZ layout. |
| `AZERTY` | French AZERTY layout (ZQSD). |
| `DVORAK` | Dvorak layout (,AOE). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout[] values()` | – | – | – | – |
| `static InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout valueOf(String name)` | – | `name` | – | – |
