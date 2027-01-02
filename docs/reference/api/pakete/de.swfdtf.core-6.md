# `de.swfdtf.core`: ResponseSpring bis TextureBudgetPolicy.Decision

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ResponseSpring`

```text
final class ResponseSpring
```

Unterbrechbare Feder nach Apple-Art mit den zwei Parametern Dämpfung und Reaktionszeit (`docs/APPLE_STIL_LEITLINIE.md`, Abschnitt Bewegung). Die Dämpfung `ζ` ist das Dämpfungsverhältnis (1,0 = kritisch gedämpft, kein Überschwingen; ca. 0,8 nur, wenn die Geste Schwung hatte). Die Reaktionszeit `T` ist die Dauer einer ungedämpften Schwingung in Sekunden; daraus folgen Eigenfrequenz `ω = 2π / T`, Steifigkeit `ω²` und Dämpfung `2ζω`. Unterbrechbarkeit: `setTarget(double)` ändert nur das Ziel; Position und Geschwindigkeit bleiben erhalten. Eine neue Bewegung startet daher immer vom aktuell angezeigten Wert und mit der aktuellen Geschwindigkeit (Geschwindigkeitsübergabe), nie vom alten Ziel. Die Integration erfolgt in festen Teilschritten von `SUBSTEP_SECONDS` und ist damit bildratenunabhängig.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SUBSTEP_SECONDS` | `double` | `0.001` | Fester Integrations-Teilschritt in Sekunden (1/1000 s). |
| `MAX_STEP_SECONDS` | `double` | `5.0` | Obergrenze für einen einzelnen `step(double)`-Aufruf in Sekunden (schützt vor Zeitsprüngen). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResponseSpring(double dampingRatio, double responseSeconds, double start)` | Erzeugt eine ruhende Feder. | `dampingRatio`: Dämpfungsverhältnis `ζ` (≥ 0; 1,0 = kein Überschwingen)<br>`responseSeconds`: Reaktionszeit `T` in Sekunden (`> 0`)<br>`start`: Startwert (zugleich Ziel) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTarget(double value)` | Setzt das Ziel, ohne Position oder Geschwindigkeit zu verändern (unterbrechbar). | `value`: neues Ziel | – | – |
| `double target()` | Liefert das aktuelle Ziel. | – | Ziel | – |
| `double value()` | Liefert den aktuell angezeigten Wert. | – | Position | – |
| `double velocity()` | Liefert die aktuelle Geschwindigkeit in Einheiten pro Sekunde. | – | Geschwindigkeit | – |
| `void setVelocity(double unitsPerSecond)` | Übergibt eine Anfangsgeschwindigkeit (z. B. Loslass-Geschwindigkeit einer Geste). | `unitsPerSecond`: Geschwindigkeit in Einheiten pro Sekunde | – | – |
| `void snapTo(double value)` | Setzt Wert und Ziel hart auf `value` und die Geschwindigkeit auf 0. | `value`: neuer Wert | – | – |
| `boolean isAtRest()` | Liefert, ob die Feder am Ziel ruht. | – | `true`, wenn Abstand und Geschwindigkeit nahezu 0 sind | – |
| `void step(double dtSeconds)` | Integriert die Feder um `dtSeconds` (semi-implizites Euler-Verfahren in festen Teilschritten). | `dtSeconds`: Zeitschritt in Sekunden (negative und nicht endliche Werte werden ignoriert) | – | – |

## `RetroAdapterPreset`

```text
final enum RetroAdapterPreset
```

Voreinstellungen für gängige USB-Retro-Adapter (`#2563`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GAMECUBE` | GameCube: analoge L/R mit End-Klick, achteckige Stick-Führung, C-Stick als rechter Stick. |
| `SNES` | SNES: nur digitale Tasten. |
| `N64` | N64: achteckige Stick-Führung, C-Tasten als rechter Stick. |
| `SATURN` | Sega Saturn mit sechs Fronttasten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RetroAdapterPreset[] values()` | – | – | – | – |
| `static RetroAdapterPreset valueOf(String name)` | – | `name` | – | – |
| `float trigger(float rawAxis, boolean click)` | Liefert: Wert in `[0, 1]`; der Klick zählt als voll gedrückt. | `rawAxis`: Trigger-Achse des Adapters, Ruhe `-1`, Anschlag `+1`<br>`click`: End-Klick oder digitale Schultertaste | Wert in `[0, 1]`; der Klick zählt als voll gedrückt | – |
| `boolean octagonGate()` | Liefert: ob der Stick in einem Achteck geführt wird. | – | ob der Stick in einem Achteck geführt wird | – |
| `boolean secondStick()` | Liefert: ob ein zweiter Stick (oder C-Tasten) die Kamera steuert. | – | ob ein zweiter Stick (oder C-Tasten) die Kamera steuert | – |
| `int faceButtons()` | Liefert: Zahl der Fronttasten. | – | Zahl der Fronttasten | – |

## `RhythmAssist`

```text
final class RhythmAssist
```

Ersetzt schnelles Hämmern durch Gedrückthalten: die Engine tippt im Takt selbst (`#2549`). Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BEAT_SECONDS` | `double` | `0.15` | Abstand der automatischen Anschläge; zugleich Takt des Metronoms. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RhythmAssist(int requiredTaps)` | Erstellt die Hilfe. | `requiredTaps`: verlangte Anschläge des Ereignisses | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int update(boolean isHeld, double dtSeconds)` | Verarbeitet das Halten. | `isHeld`: Taste gehalten; Loslassen beginnt von vorn<br>`dtSeconds`: vergangene Zeit | bisher gezählte Anschläge, höchstens die verlangten | – |
| `boolean isPassed()` | Gibt an, ob das Ereignis bestanden ist. | – | `true` ab `requiredTaps * 0,15 s` | – |

## `RollingStateHasher`

```text
final class RollingStateHasher
```

Inkrementelle 64-Bit-Prüfsumme des Simulationszustands pro Logik-Tick auf `Xxh3`-Basis (`#2245`). Der Variablenbestand (z. B. `StateStore.snapshotMap()` aus `de.swfdtf.state`) wird nicht pro Tick neu gehasht: Jede Variable trägt einen gemischten Einzelhash bei, deren Summe (mod 2 64 ) als reihenfolgeunabhängiger Digest bei `putVariable`/`removeVariable` in O(1) nachgeführt wird. `tick` kombiniert diesen Digest mit Tick-Nummer, Script-PC, RNG-State und den Minigame-Entity-Daten in einem wiederverwendeten Puffer und hasht ihn mit dem vorherigen Tick-Hash als Seed — dadurch ist der Hash rollierend (jede frühere Abweichung bleibt in allen Folgehashes sichtbar) und der Tick-Pfad allokationsfrei. Werte werden über Typname und `String#valueOf(Object)` kanonisiert; verschachtelte Collections müssen daher eine deterministische `toString`-Reihenfolge besitzen (siehe `DeterministicCollections`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RollingStateHasher()` | Erzeugt einen Hasher mit Start-Seed `0`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void putVariable(String key, Object value)` | Setzt oder ändert eine Variable (O(1) bezogen auf die Variablenzahl). | `key`: Variablenname<br>`value`: Wert; `null` entfernt die Variable | – | – |
| `void removeVariable(String key)` | Entfernt eine Variable. | `key`: Variablenname | – | – |
| `void syncVariables(Map<String, ?> snapshot)` | Ersetzt den gesamten Variablenbestand (z. B. nach Laden eines Spielstands). | `snapshot`: alle Variablen; die Iterationsreihenfolge ist für das Ergebnis unerheblich | – | – |
| `long tick(long tick, long scriptPc, long rngState, long[] entities, int entityLongs)` | Berechnet den rollierenden Hash eines Logik-Ticks. | `tick`: Tick-Nummer<br>`scriptPc`: aktiver Script-Programmzähler (z. B. Label-Hash und Statement-Index kombiniert)<br>`rngState`: interner Zustand des deterministischen PRNG<br>`entities`: Entity-Zustand der Minigame-Simulation (z. B. Fixed-Point-Positionen)<br>`entityLongs`: Anzahl gültiger Einträge in `entities` | neuer rollierender 64-Bit-Hash | – |
| `long variableDigest()` | Reihenfolgeunabhängiger Digest aller Variablen. | – | Summe der Variablenbeiträge (mod 2 64 ) | – |
| `long current()` | Zuletzt berechneter rollierender Hash. | – | Hash oder `0` vor dem ersten Tick | – |
| `int variableCount()` | Anzahl gehashter Variablen. | – | Variablenzahl | – |
| `void reset(long seed)` | Setzt den rollierenden Hash zurück (Variablen bleiben erhalten), z. B. bei Replay-Start. | `seed`: neuer Start-Seed | – | – |

## `RumbleBandGain`

```text
final record RumbleBandGain
```

Getrennte Verstärkung für tiefe und hohe Vibration (`#2574`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lowFreqGain` | `float` | Faktor des großen Motors in `[0, 1]` |
| `highFreqGain` | `float` | Faktor des kleinen Motors in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RumbleBandGain(float lowFreqGain, float highFreqGain)` | Prüft die Faktoren. | `lowFreqGain`<br>`highFreqGain` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(float[] motors)` | Wendet die Faktoren an. | `motors`: `[lowFreq, highFreq]`, wird verändert | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float lowFreqGain()` | – | – | – | – |
| `float highFreqGain()` | – | – | – | – |

## `RumbleThermalGuard`

```text
final class RumbleThermalGuard
```

Drosselt lange Volllast-Vibration über ein gleitendes Energie-Budget (`#2540`). Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `THROTTLED_GAIN` | `float` | `0.65` | Verstärkung im gedrosselten Zustand. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RumbleThermalGuard()` | Erstellt den Wächter mit leerem Budget. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float apply(float intensity, double dtSeconds)` | Begrenzt eine angeforderte Stärke. | `intensity`: gewünschte Stärke in `[0, 1]`<br>`dtSeconds`: Dauer seit dem letzten Aufruf | auszugebende Stärke | – |

## `RuntimeQualityAndDiagnosticsServices`

```text
final class RuntimeQualityAndDiagnosticsServices
```

Runtime diagnostics, smoke-test watchdog, idle loop throttling, GameClock modal-pause handling, and semantic API stability helpers (`#0962`, `#0980`, `#0990`, `#0996`, `#1013`).

## `RuntimeQualityAndDiagnosticsServices.ApiStabilityPolicy`

```text
static final class RuntimeQualityAndDiagnosticsServices.ApiStabilityPolicy
```

Enforces semantic versioning deprecation grace windows (&gt;= 1 minor version before removal) (`#0996`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ApiStabilityPolicy()` | Creates an `ApiStabilityPolicy`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isRemovalAllowed(String deprecatedSince, String currentVersion)` | Returns `true` only if `currentVersion` is strictly at least one minor or major release ahead of `deprecatedSince` (`#0996`). | `deprecatedSince`: version string where API was first `@Deprecated` (e.g. `"1.0.0"`)<br>`currentVersion`: target removal version string (e.g. `"1.1.0"`) | `true` when removal respects the minimum 1-minor-version deprecation window | – |

## `RuntimeQualityAndDiagnosticsServices.GameClockPauseHelper`

```text
static final class RuntimeQualityAndDiagnosticsServices.GameClockPauseHelper
```

Safe OS-modal / window-minimize pause wrapper ensuring accumulated real deltas do not distort animations upon resume (`#1013`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameClockPauseHelper()` | Creates a `GameClockPauseHelper`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int pauseAndDiscardDelta(GameClock clock, double modalElapsedSeconds)` | Pauses `clock` during `modalElapsedSeconds`, advances with discarded delta, and unpauses cleanly without accumulating drift (`#1013`). | `clock`: target simulation clock (must not be `null`)<br>`modalElapsedSeconds`: simulated wall time while modal/minimized (`>= 0.0`) | number of steps executed during pause (always `0`) | – |

## `RuntimeQualityAndDiagnosticsServices.IdleWaitPolicy`

```text
static final class RuntimeQualityAndDiagnosticsServices.IdleWaitPolicy
```

Computes GLFW wait timeout policy keeping CPU usage low during static pause/menu reading states (`#0990`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STATIC_MENU_WAIT_TIMEOUT_SECONDS` | `double` | `0.016` | Recommended wait timeout in seconds for static Visual Novel menus (~60 Hz wakeup ceiling). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IdleWaitPolicy()` | Creates an `IdleWaitPolicy`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double computeWaitTimeoutSeconds(boolean inStaticMenu, boolean animating)` | Selects wait timeout passed to `glfwWaitEventsTimeout` (`#0990`). | `inStaticMenu`: `true` when foreground UI sits in a pause/main menu<br>`animating`: `true` when active transitions/tweens/physics are advancing | `0.016` seconds when safely idle, otherwise `0.0` | – |

## `RuntimeQualityAndDiagnosticsServices.NativeDriverDiagnostics`

```text
static final class RuntimeQualityAndDiagnosticsServices.NativeDriverDiagnostics
```

Generates user-friendly fallback error reports when native GLFW/OpenGL/OpenAL driver initialization fails (`#0962`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NativeDriverDiagnostics()` | Creates a `NativeDriverDiagnostics` helper. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String formatGlfwFailure(String cause)` | Formats an actionable OpenGL 3.3 Core diagnostic report from a raw native init failure (`#0962`). | `cause`: low-level native error reason (nullable) | clear German/English user-facing diagnostic guidance | – |

## `RuntimeQualityAndDiagnosticsServices.SmokeTestWatchdog`

```text
static final class RuntimeQualityAndDiagnosticsServices.SmokeTestWatchdog
```

Deterministic frame &amp; wall-clock budget watchdog preventing CI `--smoke-test` runs from ever hanging indefinitely (`#0980`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SmokeTestWatchdog(int maxFrames, double maxSeconds)` | Creates a watchdog with explicit frame and wall-clock limits (`#0980`). | `maxFrames`: maximum allowed ticks (`> 0`)<br>`maxSeconds`: maximum wall-clock duration in seconds (`> 0.0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean tickAndShouldTerminate()` | Records one completed loop iteration and returns whether smoke execution should stop. | – | `true` once frame budget or timeout budget has been reached | – |
| `int getFramesRecorded()` | Returns the count of completed iterations recorded so far. | – | recorded frame count | – |

## `RuntimeWatchdog`

```text
final class RuntimeWatchdog implements AutoCloseable
```

Laufzeit-Watchdog und Deadlock-Detektor für Engine-Threads (`#3249`). Überwacht registrierte Threads (z. B. Main-, Render- und Audio-Thread) über `ThreadMXBean` sowohl auf zyklische Monitor-/Synchronizer-Deadlocks als auch auf ausgebliebene Heartbeats (Hänger über `DEFAULT_HANG_THRESHOLD_NANOS`, Standard 5 s) und schreibt bei Bedarf vollständige Thread-Dumps (ohne 8-Frame-Kürzung) als Diagnose-Bericht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_HANG_THRESHOLD_NANOS` | `long` | `5000000000` | Standard-Hänger-Schwelle: 5 Sekunden ohne Heartbeat. |
| `DEFAULT_POLL_INTERVAL_MILLIS` | `long` | `250` | Standard-Prüfintervall des Hintergrund-Threads in Millisekunden. |
| `DEFAULT_DUMP_COOLDOWN_NANOS` | `long` | `5000000000` | Standard-Sperrfrist zwischen gleichartigen Diagnose-Dumps: 5 Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RuntimeWatchdog(EngineLogger logger, Path dumpDirectory)` | Erzeugt einen Watchdog mit Standardwerten (5 s Hänger-Schwelle, 250 ms Prüfintervall, 5 s Cooldown). | `logger`: Engine-Logger für Diagnose-Meldungen<br>`dumpDirectory`: Zielverzeichnis für geschriebene Dump-Dateien (oder `null` für nur In-Memory) | – |
| `RuntimeWatchdog(EngineLogger logger, Path dumpDirectory, long hangThresholdNanos, long pollIntervalMillis, long dumpCooldownNanos, Consumer<RuntimeWatchdog.DiagnosticDump> listener)` | Erzeugt einen vollständig konfigurierbaren Watchdog. | `logger`: Engine-Logger für Diagnose-Meldungen<br>`dumpDirectory`: Zielverzeichnis für geschriebene Dump-Dateien (oder `null`)<br>`hangThresholdNanos`: erlaubte Zeit ohne Heartbeat in Nanosekunden (&gt; 0)<br>`pollIntervalMillis`: Prüfintervall des Hintergrund-Threads in Millisekunden (&gt; 0)<br>`dumpCooldownNanos`: Mindestabstand zwischen gleichartigen Dumps in Nanosekunden (&gt;= 0)<br>`listener`: optionaler Listener für neu erzeugte Dumps (kann `null` sein) | `IllegalArgumentException`: bei ungültigen Zeitparametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerThread(String role, Thread thread)` | Registriert einen Thread unter einer logischen Rolle (z. B. `"Main"`, `"Render"`, `"Audio"`) für die Hänger-Überwachung und setzt den initialen Heartbeat. | `role`: eindeutiger Rollenname<br>`thread`: zu überwachender Thread | – | – |
| `void unregisterThread(String role)` | Entfernt eine Thread-Rolle aus der Hänger-Überwachung. | `role`: Rollenname | – | – |
| `void heartbeat(String role)` | Meldet einen Lebenszeichen-Heartbeat für die angegebene Rolle. | `role`: Rollenname | – | – |
| `void heartbeatCurrentThread()` | Meldet einen Lebenszeichen-Heartbeat für alle Rollen, die an den aktuellen Thread gebunden sind. | – | – | – |
| `void start()` | Startet den Daemon-Watchdog-Thread (idempotent). | – | – | – |
| `boolean isRunning()` | Prüft, ob der Watchdog-Thread aktiv läuft. | – | `true`, wenn gestartet und noch nicht geschlossen | – |
| `List<RuntimeWatchdog.DiagnosticDump> pollOnce()` | Führt eine einzelne Deadlock- und Hänger-Prüfung synchron aus. | – | in diesem Prüfzyklus neu erzeugte Dumps (leer, wenn alles gesund oder im Cooldown) | – |
| `List<RuntimeWatchdog.DiagnosticDump> recordedDumps()` | Liefert alle bisher aufgezeichneten Diagnose-Dumps. | – | unveränderlicher Schnappschuss der Dumps | – |
| `long hangThresholdNanos()` | Liefert die konfigurierte Hänger-Schwelle in Nanosekunden. | – | Schwelle in ns | – |
| `void close()` | Beendet den Watchdog-Thread sauber und wartet auf dessen Abschluss. | – | – | – |

## `RuntimeWatchdog.DiagnosticDump`

```text
static final record RuntimeWatchdog.DiagnosticDump
```

Erzeugter Diagnose-Dump mit Metadaten, betroffenem Thread-Kreis und vollständigem Thread-Dump.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timestamp` | `Instant` | Zeitpunkt der Erfassung |
| `kind` | `RuntimeWatchdog.TriggerKind` | Auslöseursache (`TriggerKind`) |
| `summary` | `String` | Kurzzusammenfassung der Störung |
| `affectedThreadIds` | `List<Long>` | IDs der direkt betroffenen Threads |
| `fullThreadDump` | `String` | vollständiger JVM-Thread-Dump inklusive Lock-Informationen |
| `dumpFile` | `Path` | geschriebene Diagnose-Datei oder `null`, falls kein Verzeichnis konfiguriert ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiagnosticDump(Instant timestamp, RuntimeWatchdog.TriggerKind kind, String summary, List<Long> affectedThreadIds, String fullThreadDump, Path dumpFile)` | Validiert die Pflichtfelder und erstellt eine unveränderliche Kopie der Thread-ID-Liste. | `timestamp`<br>`kind`<br>`summary`<br>`affectedThreadIds`<br>`fullThreadDump`<br>`dumpFile` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Instant timestamp()` | – | – | – | – |
| `RuntimeWatchdog.TriggerKind kind()` | – | – | – | – |
| `String summary()` | – | – | – | – |
| `List<Long> affectedThreadIds()` | – | – | – | – |
| `String fullThreadDump()` | – | – | – | – |
| `Path dumpFile()` | – | – | – | – |

## `RuntimeWatchdog.TriggerKind`

```text
static final enum RuntimeWatchdog.TriggerKind
```

Auslöser eines Diagnose-Dumps.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEADLOCK` | Zyklischer Monitor- oder Ownable-Synchronizer-Deadlock. |
| `HANG` | Überwachter Thread meldet länger als die Schwelle keinen Heartbeat. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RuntimeWatchdog.TriggerKind[] values()` | – | – | – | – |
| `static RuntimeWatchdog.TriggerKind valueOf(String name)` | – | `name` | – | – |

## `SafeAreaProvider`

```text
final class SafeAreaProvider
```

Safe-Area-Anbieter (`#5444`). Beschreibt pro Geräteprofil (Querformat, physische Pixel) die System-Insets (Notch/Dynamic Island, Kamera-Loch, Home-Indikator/Gestenleiste), die Bildschirm-Eckradien und die Ausschnitt-Rechtecke. Die Engine rendert den logischen Canvas (`1920×1080`) letterboxed in den Bildschirm; `safeRectLogical()` bildet den sicheren Bereich zurück in logische Koordinaten ab, und `fit(Rect2f)` verschiebt bzw. verkleinert UI-Anker (Textbox, Menüs) so, dass sie keinen unsicheren Bereich überlappen. `AdvDialogueScreen` wendet einen als Service registrierten Anbieter automatisch an. Die Profilwerte (iPhone 15 Pro, Pixel 8) entsprechen den von iOS bzw. Android gemeldeten Insets im Querformat, in Pixel umgerechnet (iOS `@3x`, Android `2.625 dp→px`); Ausschnitte und Eckradien sind auf ganze Pixel gerundete Näherungen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DESKTOP_1080P` | `SafeAreaProvider.DeviceProfile` | – | Desktop-Monitor 1920×1080 ohne unsichere Bereiche. |
| `IPHONE_15_PRO` | `SafeAreaProvider.DeviceProfile` | – | iPhone 15 Pro quer (Dynamic Island links): 2556×1179 px, Insets 59/0/59/21 pt @3x. |
| `PIXEL_8` | `SafeAreaProvider.DeviceProfile` | – | Pixel 8 quer (Kamera-Loch links): 2400×1080 px, Cutout-Inset 132 px, Gestenleiste 63 px. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SafeAreaProvider(SafeAreaProvider.DeviceProfile profile)` | Erzeugt einen Anbieter für den Standard-Canvas `1920×1080`. | `profile`: Geräteprofil | – |
| `SafeAreaProvider(SafeAreaProvider.DeviceProfile profile, float logicalWidth, float logicalHeight)` | Erzeugt einen Anbieter. | `profile`: Geräteprofil<br>`logicalWidth`: logische Canvas-Breite<br>`logicalHeight`: logische Canvas-Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SafeAreaProvider.DeviceProfile profile()` | Liefert das Geräteprofil. | – | Profil | – |
| `Rect2f viewportPx()` | Liefert das letterboxed Canvas-Rechteck in Bildschirmpixeln. | – | Viewport | – |
| `Rect2f safeRectPx()` | Liefert den sicheren Bereich in Bildschirmpixeln: System-Insets, erweitert um alle Ausschnitte am jeweiligen Rand, geschnitten mit dem Canvas-Viewport und so weit eingerückt, dass die Ecken des Rechtecks innerhalb der abgerundeten Bildschirmecken liegen. | – | sicheres Rechteck in Pixeln | – |
| `Rect2f safeRectLogical()` | Liefert den sicheren Bereich in logischen Canvas-Koordinaten (geschnitten mit dem Canvas). | – | sicheres Rechteck in logischen Koordinaten | – |
| `Rect2f toDevicePx(Rect2f logical)` | Bildet ein logisches Rechteck in Bildschirmpixel ab. | `logical`: logisches Rechteck | Rechteck in Pixeln | – |
| `Rect2f fit(Rect2f logical)` | Verschiebt ein logisches UI-Rechteck minimal in den sicheren Bereich und verkleinert es nur, wenn es nicht hineinpasst. | `logical`: gewünschtes Rechteck | angepasstes Rechteck | – |
| `boolean overlapsUnsafe(Rect2f logical)` | Prüft, ob ein logisches Rechteck einen unsicheren Bereich überlappt: System-Insets, Ausschnitte oder die Außenseite einer abgerundeten Bildschirmecke. | `logical`: logisches Rechteck | `true` bei Überlappung | – |

## `SafeAreaProvider.DeviceProfile`

```text
static final record SafeAreaProvider.DeviceProfile
```

Geräteprofil im Querformat.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Profil-ID |
| `platform` | `SafeAreaProvider.Platform` | Plattform |
| `widthPx` | `int` | Bildschirmbreite in Pixeln |
| `heightPx` | `int` | Bildschirmhöhe in Pixeln |
| `systemInsets` | `SafeAreaProvider.Insets` | von der Plattform gemeldete Safe-Area-Insets |
| `cornerRadius` | `float` | Radius der abgerundeten Bildschirmecken in Pixeln |
| `cutouts` | `List<Rect2f>` | Ausschnitte (Notch, Dynamic Island, Kamera-Loch) in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeviceProfile(String id, SafeAreaProvider.Platform platform, int widthPx, int heightPx, SafeAreaProvider.Insets systemInsets, float cornerRadius, List<Rect2f> cutouts)` | Validiert und kopiert die Ausschnittliste. | `id`<br>`platform`<br>`widthPx`<br>`heightPx`<br>`systemInsets`<br>`cornerRadius`<br>`cutouts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `SafeAreaProvider.Platform platform()` | – | – | – | – |
| `int widthPx()` | – | – | – | – |
| `int heightPx()` | – | – | – | – |
| `SafeAreaProvider.Insets systemInsets()` | – | – | – | – |
| `float cornerRadius()` | – | – | – | – |
| `List<Rect2f> cutouts()` | – | – | – | – |

## `SafeAreaProvider.Insets`

```text
static final record SafeAreaProvider.Insets
```

Abstände vom Bildschirmrand in physischen Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `float` | links |
| `top` | `float` | oben |
| `right` | `float` | rechts |
| `bottom` | `float` | unten |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `SafeAreaProvider.Insets` | – | Keine Insets. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Insets(float left, float top, float right, float bottom)` | – | `left`<br>`top`<br>`right`<br>`bottom` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float left()` | – | – | – | – |
| `float top()` | – | – | – | – |
| `float right()` | – | – | – | – |
| `float bottom()` | – | – | – | – |

## `SafeAreaProvider.Platform`

```text
static final enum SafeAreaProvider.Platform
```

Plattformfamilie eines Profils.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DESKTOP` | Desktop ohne Ausschnitte. |
| `IOS` | Apple iOS. |
| `ANDROID` | Google Android. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SafeAreaProvider.Platform[] values()` | – | – | – | – |
| `static SafeAreaProvider.Platform valueOf(String name)` | – | `name` | – | – |

## `SaveCorruptionException`

```text
class SaveCorruptionException extends KagayakiException
```

Unchecked engine exception signaling corrupted, truncated, or schema-incompatible save slot data (`#0974`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveCorruptionException(String message)` | Creates a `SaveCorruptionException` with descriptive error details. | `message`: human-readable save corruption message | – |
| `SaveCorruptionException(String message, Throwable cause)` | Creates a `SaveCorruptionException` wrapping a lower-level parsing or I/O cause. | `message`: human-readable save corruption message<br>`cause`: underlying root cause | – |

## `SceneEnergyMeter`

```text
final class SceneEnergyMeter
```

Misst Joule pro Szene aus der Energieabrechnung des macOS-Kernels für den eigenen Prozess (`proc_pid_rusage`, `ri_energy_nj`, nur Apple Silicon) (`#5612`, Prototyp). Der Wert ist die vom Kernel modellierte CPU-Energie aller Threads des Prozesses. GPU, Display und Speicher sind nicht enthalten; ein externes Messgerät ersetzt er nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneEnergyMeter()` | Bindet die Kernel-Schnittstelle. | – | `IllegalStateException`: wenn `isSupported()` falsch ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isSupported()` | Gibt an, ob die Plattform Energiewerte liefert. | – | `true` auf macOS arm64 | – |
| `long processEnergyNanojoules()` | Bisher vom Prozess verbrauchte Energie. | – | Nanojoule | – |
| `SceneEnergyMeter.Report measure(Runnable scene, int warmup, int runs)` | Misst eine Szene mehrfach. | `scene`: deterministische Szene<br>`warmup`: Läufe ohne Messung (JIT)<br>`runs`: gemessene Läufe, mindestens 2 | Ergebnis | – |

## `SceneEnergyMeter.Report`

```text
static final record SceneEnergyMeter.Report
```

Messergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `joules` | `List<Double>` | Energie je Lauf |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<Double> joules)` | Kopiert die Werte. | `joules` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double meanJoules()` | Mittelwert. | – | Joule pro Szene | – |
| `double relativeStdDev()` | Relative Standardabweichung (Stichprobe). | – | Streuung als Anteil des Mittelwerts | – |
| `String summary()` | Kurzbericht. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<Double> joules()` | – | – | – | – |

## `SceneSeedPropagator`

```text
final class SceneSeedPropagator
```

Leitet deterministische Teil-Seeds aus einem Szenen-Seed ab und platziert prozedurale Bäume (`#1792`). Ableitung und Platzierung verwenden nur `Xxh3` und IEEE-754-Grundrechenarten. Trigonometrische Funktionen aus `Math` werden nicht genutzt, weil ihre letzte Stelle zwischen Plattformen abweichen kann. Gleicher Seed ergibt damit identische Werte bitgenau.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long derive(long sceneSeed, String label)` | Leitet einen benannten, unabhängigen Teil-Seed ab (z. B. `"forest"`, `"wind"`, `"particles"`). | `sceneSeed`: Szenen-Seed<br>`label`: Name des Teilstroms | abgeleiteter Seed; hängt nur von Szenen-Seed und Name ab | – |
| `static double[] placeTrees(long streamSeed, int count, double extent)` | Platziert Bäume auf einer quadratischen Fläche mit zufälliger Blickrichtung. | `streamSeed`: Teil-Seed, z. B. aus `derive(long, String)`<br>`count`: Anzahl der Bäume, nicht negativ<br>`extent`: Kantenlänge der Fläche in Metern, positiv | Array mit je drei Werten pro Baum: X, Z und Yaw in Radiant (`3 * count` Einträge) | `IllegalArgumentException`: bei negativer Anzahl oder nicht-positiver Fläche |

## `ScreenOrientation`

```text
final enum ScreenOrientation
```

Ausrichtung des logischen Canvas (`#5592`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LANDSCAPE` | Querformat mit dem konfigurierten Canvas. |
| `PORTRAIT` | Hochformat: Breite und Höhe getauscht, Bühne oben, Textbox unten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScreenOrientation[] values()` | – | – | – | – |
| `static ScreenOrientation valueOf(String name)` | – | `name` | – | – |

## `ScriptFlags`

```text
final class ScriptFlags
```

Quelle für benannte Feature-Flags der vJava-Funktion `flag("name")` (`#5840`). Die Quelle wird beim Start einmalig gesetzt (z. B. aus einer Ferneinstellung mit lokalem Standard). Ohne Quelle sind alle Flags ausgeschaltet. Das Modul liegt in `core`, damit `parser` nicht von `liveops` abhängt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void install(ScriptFlags.Source newSource)` | Setzt die Quelle für alle `flag(...)`-Aufrufe. | `newSource`: Quelle, nicht `null` | – | – |
| `static void reset()` | Stellt die Quelle zurück, bei der alle Flags ausgeschaltet sind. | – | – | – |
| `static boolean isEnabled(String name)` | Wert eines Flags aus der aktuell installierten Quelle. | `name`: Flag-Name | `true`, wenn das Flag eingeschaltet ist | – |

## `ScriptFlags.Source`

```text
static interface ScriptFlags.Source
```

Auflösung eines Flag-Namens zu einem Wahrheitswert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isEnabled(String name)` | Liefert den Wert eines Flags. | `name`: Flag-Name | `true`, wenn das Flag eingeschaltet ist | – |

## `ScriptTextNormalizer`

```text
final class ScriptTextNormalizer
```

Normalisiert `.vjava`-Quelltext (`#5501`): Dekodierung stets als UTF-8, ein führendes BOM wird entfernt, Zeilenenden CRLF und CR werden zu LF. Dadurch stimmen Zeilennummern in Fehlermeldungen unabhängig von der Plattform und der Speicherart überein.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String normalize(byte[] raw)` | Normalisiert Rohbytes eines Skripts. | `raw`: Dateiinhalt als Bytes | normalisierter Text mit LF-Zeilenenden ohne BOM | – |
| `static String normalize(String text)` | Normalisiert bereits dekodierten Text. | `text`: Quelltext | Text mit LF-Zeilenenden ohne führendes BOM | – |

## `ScrollStepAccumulator`

```text
final class ScrollStepAccumulator
```

Sammelt feine Rad-Deltas hochauflösender Mäuse und gibt ganze Menüschritte aus (`#2595`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScrollStepAccumulator()` | Erzeugt einen leeren Sammler. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int add(double delta)` | Nimmt ein Delta auf. | `delta`: Rasten, auch Bruchteile | Anzahl voller Schritte mit Vorzeichen; der Rest bleibt erhalten | – |
| `void reset()` | Verwirft den Rest, etwa beim Wechsel der Liste. | – | – | – |
| `double remainder()` | Liefert: noch nicht verbrauchter Anteil. | – | noch nicht verbrauchter Anteil | – |

## `SessionHandoff`

```text
final class SessionHandoff
```

Überträgt einen Szenenzustand als benannte Abschnitte per TCP von Gerät zu Gerät (`#5603`, Prototyp). Der Empfänger sendet eine Zufallszahl, der Sender antwortet mit dem Zustand und einem HMAC-SHA256 über beides mit dem gemeinsamen Kopplungsschlüssel. Ungeprüfte Daten werden nie ausgewertet. Die Übertragung ist authentifiziert, aber nicht verschlüsselt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BYTES` | `int` | `8388608` | Größte angenommene Nutzlast in Bytes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Duration send(InetSocketAddress target, byte[] pairingKey, Map<String, byte[]> sections, Duration timeout)` | Sendet den Zustand und wartet, bis das Ziel ihn angewendet hat. | `target`: Zieladresse<br>`pairingKey`: Kopplungsschlüssel<br>`sections`: Abschnitte nach Name<br>`timeout`: Zeitgrenze je Netzschritt | Dauer vom Verbindungsaufbau bis zur Bestätigung | `IOException`: wenn das Ziel nicht bestätigt |

## `SessionHandoff.Applier`

```text
static interface SessionHandoff.Applier
```

Wendet empfangene Abschnitte auf die Zielsitzung an.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(Map<String, byte[]> sections)` | Stellt den Zustand her. | `sections`: Abschnitte nach Name | – | `IOException`: wenn der Zustand nicht angewendet werden kann |

## `SessionHandoff.Receiver`

```text
static final class SessionHandoff.Receiver implements AutoCloseable
```

Wartende Empfängerseite.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Receiver(InetSocketAddress bind, byte[] pairingKey)` | Öffnet den Empfangsport. | `bind`: Adresse und Port (Port 0 = frei wählen)<br>`pairingKey`: Kopplungsschlüssel, mindestens 16 Bytes | `IOException`: wenn der Port nicht geöffnet werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Tatsächlich belegter Port. | – | Port | – |
| `void accept(Duration timeout, SessionHandoff.Applier applier)` | Nimmt genau eine Übergabe an und bestätigt sie nach erfolgreichem Anwenden. | `timeout`: Zeitgrenze je Netzschritt<br>`applier`: wendet den Zustand an | – | `IOException`: bei Netzfehlern oder zu großer Nutzlast<br>`SecurityException`: bei falschem Kopplungsschlüssel |
| `void close()` | – | – | – | `IOException` |

## `ShaderBinaryCache`

```text
final class ShaderBinaryCache
```

Persistenter Cache für Shader-Programm-Binaries (`#5561`). Die Dateien liegen unter `<root>/<SHA-256 des Treiber-Fingerprints>/<SHA-256 der Quellen>.bin`. Beim ersten Zugriff werden die Verzeichnisse anderer Fingerprints (Treiberupdate, andere GPU) gelöscht. Beschädigte oder vom Treiber abgelehnte Binaries führen zur Neuübersetzung. Treiber ohne Binärformate übersetzen stets. Schreibfehler sind nicht fatal. Nicht thread-sicher; gedacht für den Render-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderBinaryCache(Path root, ShaderBinaryCache.Backend backend)` | Erzeugt den Cache. | `root`: Cache-Wurzelverzeichnis<br>`backend`: Treiberzugriff | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int program(String vertexSrc, String fragmentSrc, IntSupplier compiler)` | Liefert ein gelinktes Programm: aus dem Cache oder über `compiler`. | `vertexSrc`: Vertex-Quelle<br>`fragmentSrc`: Fragment-Quelle<br>`compiler`: übersetzt und linkt (Programm sollte mit Retrievable-Hint gelinkt sein) | Programmname | – |
| `long compiledCount()` | Zahl der übersetzten Programme. | – | Anzahl | – |
| `long loadedCount()` | Zahl der aus dem Cache geladenen Programme. | – | Anzahl | – |

## `ShaderBinaryCache.Backend`

```text
static interface ShaderBinaryCache.Backend
```

Zugriff auf den Treiber.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String driverFingerprint()` | Kennung aus Hersteller, Renderer und Treiberversion. | – | Fingerprint | – |
| `boolean supportsBinaries()` | Meldet, ob der Treiber Programm-Binaries unterstützt. | – | `true` bei mindestens einem Binärformat | – |
| `ShaderBinaryCache.Binary retrieve(int program)` | Liest das Binary eines gelinkten Programms. | `program`: Programm | Binary oder `null`, wenn der Treiber keines liefert | – |
| `int load(ShaderBinaryCache.Binary binary)` | Erzeugt ein Programm aus einem Binary. | `binary`: Binary | Programm oder `0`, wenn der Treiber es ablehnt | – |

## `ShaderBinaryCache.Binary`

```text
static final record ShaderBinaryCache.Binary
```

Ein Programm-Binary.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `format` | `int` | Treiberformat |
| `data` | `byte[]` | Nutzdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Binary(int format, byte[] data)` | – | `format`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int format()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |

## `ShaderBinaryCache.GlBackend`

```text
static final class ShaderBinaryCache.GlBackend implements ShaderBinaryCache.Backend
```

OpenGL-Zugriff über `glGetProgramBinary` (GL 4.1 bzw. `ARB_get_program_binary`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlBackend()` | Erzeugt das Backend; ein aktueller GL-Kontext wird erst bei der Benutzung verlangt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String driverFingerprint()` | – | – | – | – |
| `boolean supportsBinaries()` | – | – | – | – |
| `ShaderBinaryCache.Binary retrieve(int program)` | – | `program` | – | – |
| `int load(ShaderBinaryCache.Binary binary)` | – | `binary` | – | – |

## `ShaderDialect`

```text
final enum ShaderDialect
```

Shader-Dialekt eines `RenderDevice`-Backends (`#5423`, `#5426`). Der Dialekt bestimmt die Präambel, die vor jeden backend-neutralen Shader-Rumpf gesetzt wird, sowie die Standard-Genauigkeit der Fragment-Stufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLSL_330_CORE` | Desktop-OpenGL 3.3 Core (`#version 330 core`), volle Float-Genauigkeit. |
| `GLSL_300_ES` | OpenGL ES 3.0 (`#version 300 es`) mit `mediump`-Fragmentgenauigkeit. |
| `GLSL_300_ES_WEBGL2` | WebGL 2 (GLSL ES 3.00) mit `mediump`-Fragmentgenauigkeit. |
| `GLSL_450_VULKAN` | Vulkan-GLSL 4.50 (`#version 450`) für SPIR-V-Erzeugung, volle Float-Genauigkeit (`#4627`). |
| `WGSL` | WGSL für WebGPU (`#5514`); ohne Vorspann. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderDialect[] values()` | – | – | – | – |
| `static ShaderDialect valueOf(String name)` | – | `name` | – | – |
| `String preamble()` | Dialektspezifische Präambel (Versionszeile und Präzisionsqualifizierer). | – | Präambel mit abschließendem Zeilenumbruch | – |
| `boolean mediumPrecision()` | Gibt an, ob Fragment-Berechnungen standardmäßig in `mediump` (FP16) erfolgen. | – | `true` für ES-/WebGL-Dialekte | – |
| `String apply(String body)` | Setzt die Präambel vor einen backend-neutralen Shader-Rumpf. | `body`: Shader-Rumpf ohne `#version`-Zeile | vollständiger Shader-Quelltext im Dialekt | `IllegalArgumentException`: wenn der Rumpf bereits eine `#version`-Zeile enthält |

## `ShaderDialectTranslator`

```text
final class ShaderDialectTranslator
```

GLSL-Dialektübersetzer (`#5481`): wandelt GLSL-330-Core-Shader in GLSL ES 300 und WebGL2-kompatible Varianten um. Schritte: `#version 330 core` → `#version 300 es`; harmlose `#extension`-Zeilen der Desktop-Welt (`GL_ARB_explicit_attrib_location` u. ä., in ES 3.00 Kernfunktion) entfallen; `layout(binding = N)` (erst ab ES 3.1) wird entfernt; anschließend ergänzt der `PrecisionQualifierInjector` Präzisionsangaben. Konstrukte, die ES 3.00 nicht kennt (z. B. `gl_ClipDistance`, `double`, `sampler2DRect`, `textureGather`, Image-/Atomic-Zugriffe), lassen die Übersetzung mit `IllegalArgumentException` scheitern, statt unübersetzbaren Code zu erzeugen (`unsupportedConstructs(String)`). GLSL ES 300 ist die Shader-Sprache von WebGL 2; `ShaderDialect#GLSL_300_ES_WEBGL2` erzeugt daher denselben Quelltext. Zusätzlich gilt für WebGL 2 die strengere Regel, dass keinerlei `#extension`-Zeile übrig bleiben darf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String translate(String glsl330, ShaderDialect target)` | Übersetzt einen GLSL-330-Core-Shader. | `glsl330`: Shader-Quelltext mit `#version 330 core`<br>`target`: Zieldialekt (`ShaderDialect#GLSL_300_ES` oder `ShaderDialect#GLSL_300_ES_WEBGL2`); `ShaderDialect#GLSL_330_CORE` liefert den Quelltext unverändert | Quelltext im Zieldialekt | `IllegalArgumentException`: bei fehlender `#version 330`-Zeile, nicht unterstütztem Zieldialekt oder nicht übersetzbaren Konstrukten |
| `static List<String> unsupportedConstructs(String glsl330)` | Listet Konstrukte, die GLSL ES 300 nicht kennt. | `glsl330`: Shader-Quelltext | Fundstellen (leer, wenn übersetzbar); ebenso nicht harmlose `#extension`-Zeilen | – |

## `ShaderPermutationCache`

```text
final class ShaderPermutationCache implements AutoCloseable
```

Shader-Permutation-Varianten-Manager mit Pre-Warming-Cache (`#1644`). Jede Variante wird durch einen 64-Bit-Bitmask-Key identifiziert (Bit `i` = `Feature` mit Ordinal `i`); der Cache setzt die passenden `#define`s direkt hinter die `#version`-Zeile der Vorlagen. `prewarm(Collection)` kompiliert, linkt und „wärmt“ (Probe-Draw gegen treiberseitig verzögertes Kompilieren) alle aktiven Varianten während des Ladens. `acquire(long)` im Renderloop liefert dann nur noch Cache-Treffer; ein Fehlgriff wird als Laufzeit-Compile gezählt und mit seiner Dauer protokolliert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderPermutationCache(String vertexTemplate, String fragmentTemplate, ShaderPermutationCache.VariantCompiler compiler)` | Erzeugt den Cache. | `vertexTemplate`: Vertex-Vorlage mit `#version`-Zeile<br>`fragmentTemplate`: Fragment-Vorlage mit `#version`-Zeile<br>`compiler`: Übersetzer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long key(ShaderPermutationCache.Feature... features)` | Bildet den Variantenschlüssel aus Merkmalen. | `features`: Merkmale | 64-Bit-Schlüssel | – |
| `static String defines(long key)` | Erzeugt die `#define`-Zeilen eines Schlüssels. | `key`: Variantenschlüssel | Define-Block (eine Zeile je Merkmal) | – |
| `static String specialize(String template, long key)` | Setzt die Defines eines Schlüssels hinter die `#version`-Zeile einer Vorlage. | `template`: Vorlage<br>`key`: Variantenschlüssel | Variantenquelltext | – |
| `int prewarm(Collection<Long> keys)` | Kompiliert und wärmt alle noch nicht vorhandenen Varianten (Ladephase). | `keys`: aktive Variantenschlüssel | Anzahl neu kompilierter Varianten | – |
| `int acquire(long key)` | Liefert das Programm einer Variante (Renderloop). Ein Cache-Fehlgriff kompiliert synchron und wird als Laufzeit-Compile gezählt. | `key`: Variantenschlüssel | Programm-Handle | – |
| `boolean contains(long key)` | Prüft, ob eine Variante im Cache liegt. | `key`: Variantenschlüssel | `true` bei Cache-Treffer | – |
| `int size()` | Anzahl gecachter Varianten. | – | Varianten | – |
| `long runtimeCompiles()` | Anzahl der Compiles, die im Renderloop (Cache-Fehlgriff) stattfanden. | – | Laufzeit-Compiles | – |
| `long maxRuntimeCompileNanos()` | Längster Laufzeit-Compile. | – | Nanosekunden | – |
| `long prewarmNanos()` | Gesamtdauer aller Pre-Warm-Phasen. | – | Nanosekunden | – |
| `static ShaderPermutationCache.VariantCompiler openGl(IntConsumer warmDraw)` | OpenGL-Übersetzer (aktueller GL-3.3-Kontext erforderlich). | `warmDraw`: Probe-Draw mit gebundenem Programm (Renderer-spezifisch: VAO/FBO wie im Spiel), oder `null` für reines Kompilieren | Übersetzer | – |
| `void close()` | – | – | – | – |

## `ShaderPermutationCache.Feature`

```text
static final enum ShaderPermutationCache.Feature
```

Schaltbare Shader-Merkmale (Bit = Ordinal).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SKINNING` | GPU-Skinning über Knochenmatrizen. |
| `INSTANCING` | Hardware-Instancing. |
| `TOON` | Toon-/Cel-Shading. |
| `FOG` | Distanznebel. |
| `ALPHA_TEST` | Alpha-Test mit `discard`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderPermutationCache.Feature[] values()` | – | – | – | – |
| `static ShaderPermutationCache.Feature valueOf(String name)` | – | `name` | – | – |
| `long bit()` | Bit dieses Merkmals im Variantenschlüssel. | – | Bitmaske | – |

## `ShaderPermutationCache.VariantCompiler`

```text
static interface ShaderPermutationCache.VariantCompiler
```

Übersetzt Quelltexte einer Variante in ein Programm.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compile(long key, String vertexSource, String fragmentSource)` | Kompiliert und linkt eine Variante. | `key`: Variantenschlüssel<br>`vertexSource`: Vertex-Shader inkl. `#define`s<br>`fragmentSource`: Fragment-Shader inkl. `#define`s | Programm-Handle | – |
| `void warm(int program)` | Erzwingt die endgültige Treiber-Übersetzung (z. B. Probe-Draw); Standard: nichts. | `program`: Programm-Handle | – | – |
| `void destroy(int program)` | Gibt ein Programm frei. | `program`: Programm-Handle | – | – |

## `ShiftTapHint`

```text
final class ShiftTapHint
```

Fünf schnelle Shift-Drücke in 1,5 s lösen einmal eine Empfehlung zur Umbelegung aus (`#2578`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShiftTapHint()` | Erzeugt den Zähler. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean press(double timeSeconds)` | Meldet einen Druck auf Shift. | `timeSeconds`: monotone Zeit | ob jetzt der Hinweis erscheinen soll | – |

## `ShotPresetRegistry`

```text
final class ShotPresetRegistry
```

Registry benannter Kamera-Schuss-Vorlagen für Regie-Skripte (`#1756`). Eine `ShotTemplate` beschreibt einen Schuss relativ zum Körper eines Akteurs: Abstand hinter und seitlich neben dem Körper-Forward, Höhe relativ zur Augenhöhe sowie Blickwinkel. `bind(String, ActorPose)` löst die Vorlage gegen eine konkrete Akteurspose auf. Wechselt der Akteur, bleibt der relative Schusswinkel identisch; `bodyFrame(ActorPose, ShotPose)` liefert die körperbezogenen Kennwerte zur Prüfung. Konvention: Forward `(sin yaw, 0, cos yaw)`, Rechts `(cos yaw, 0, -sin yaw)`, Y ist oben. Trigonometrie läuft über `DeterministicMath`, damit die Ergebnisse plattformübergreifend identisch sind.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShotPresetRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShotPresetRegistry withDefaults()` | Erzeugt eine Registry mit den drei Standard-Vorlagen `over_shoulder_left`, `low_angle_hero` und `dutch_tension`. | – | vorbelegte Registry | – |
| `void register(ShotPresetRegistry.ShotTemplate template)` | Registriert eine Vorlage. | `template`: Vorlage | – | `IllegalArgumentException`: wenn der Name bereits vergeben ist |
| `Optional<ShotPresetRegistry.ShotTemplate> find(String name)` | Sucht eine Vorlage anhand des Namens. | `name`: Vorlagenname | Vorlage, falls vorhanden | – |
| `Set<String> names()` | Liefert die Namen aller registrierten Vorlagen in Registrierungsreihenfolge. | – | unveränderliche Namensmenge | – |
| `ShotPresetRegistry.ShotPose bind(String name, ShotPresetRegistry.ActorPose actor)` | Löst eine Vorlage gegen die aktuelle Pose eines Akteurs in eine Weltpose auf. | `name`: Vorlagenname<br>`actor`: Akteurspose | Kamerapose in Weltkoordinaten | `IllegalArgumentException`: wenn die Vorlage unbekannt ist |
| `static ShotPresetRegistry.BodyFrameShot bodyFrame(ShotPresetRegistry.ActorPose actor, ShotPresetRegistry.ShotPose camera)` | Berechnet die körperbezogenen Kennwerte einer Kamerapose relativ zu einem Akteur. | `actor`: Akteurspose<br>`camera`: Kamerapose in Weltkoordinaten | körperbezogene Kennwerte | – |

## `ShotPresetRegistry.ActorPose`

```text
static final record ShotPresetRegistry.ActorPose
```

Körperbezogene Pose eines Akteurs: Fußpunkt, Blickrichtung (Yaw in Radiant) und Augenhöhe in Metern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Weltposition X des Fußpunkts |
| `y` | `double` | Weltposition Y des Fußpunkts |
| `z` | `double` | Weltposition Z des Fußpunkts |
| `yawRadians` | `double` | Blickrichtung um Y in Radiant |
| `eyeHeight` | `double` | Augenhöhe über dem Fußpunkt in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActorPose(double x, double y, double z, double yawRadians, double eyeHeight)` | Validiert, dass alle Werte endlich sind und die Augenhöhe nicht negativ ist. | `x`<br>`y`<br>`z`<br>`yawRadians`<br>`eyeHeight` | `IllegalArgumentException`: bei nicht-endlichen Werten oder negativer Augenhöhe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double yawRadians()` | – | – | – | – |
| `double eyeHeight()` | – | – | – | – |

## `ShotPresetRegistry.BodyFrameShot`

```text
static final record ShotPresetRegistry.BodyFrameShot
```

Körperbezogene Kennwerte eines Schusses, unabhängig von der Weltposition des Akteurs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `forwardMeters` | `double` | Abstand entlang der Körper-Forward-Achse (negativ = hinter dem Körper) |
| `sideMeters` | `double` | seitlicher Versatz nach rechts |
| `heightAboveEye` | `double` | Höhe der Kamera relativ zur Augenhöhe |
| `relativeYaw` | `double` | Blickwinkel relativ zur Körper-Blickrichtung, normalisiert auf `(-pi, pi]` |
| `pitch` | `double` | Neigung in Radiant |
| `roll` | `double` | Kipp-Winkel in Radiant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BodyFrameShot(double forwardMeters, double sideMeters, double heightAboveEye, double relativeYaw, double pitch, double roll)` | – | `forwardMeters`<br>`sideMeters`<br>`heightAboveEye`<br>`relativeYaw`<br>`pitch`<br>`roll` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double forwardMeters()` | – | – | – | – |
| `double sideMeters()` | – | – | – | – |
| `double heightAboveEye()` | – | – | – | – |
| `double relativeYaw()` | – | – | – | – |
| `double pitch()` | – | – | – | – |
| `double roll()` | – | – | – | – |

## `ShotPresetRegistry.ShotPose`

```text
static final record ShotPresetRegistry.ShotPose
```

Aufgelöste Kamerapose in Weltkoordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Weltposition X |
| `y` | `double` | Weltposition Y (oben) |
| `z` | `double` | Weltposition Z |
| `yaw` | `double` | Blickrichtung um Y in Radiant |
| `pitch` | `double` | Neigung in Radiant |
| `roll` | `double` | Kipp-Winkel in Radiant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShotPose(double x, double y, double z, double yaw, double pitch, double roll)` | – | `x`<br>`y`<br>`z`<br>`yaw`<br>`pitch`<br>`roll` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double yaw()` | – | – | – | – |
| `double pitch()` | – | – | – | – |
| `double roll()` | – | – | – | – |

## `ShotPresetRegistry.ShotTemplate`

```text
static final record ShotPresetRegistry.ShotTemplate
```

Schuss-Vorlage relativ zum Körper.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Vorlagenname, z. B. `over_shoulder_left` |
| `behindMeters` | `double` | Abstand hinter dem Körper entlang der Forward-Achse (positiv = dahinter) |
| `sideMeters` | `double` | seitlicher Versatz (positiv = rechts vom Körper) |
| `heightOffsetMeters` | `double` | Höhe relativ zur Augenhöhe (negativ = unterhalb der Augen) |
| `yawOffsetRadians` | `double` | Blickwinkel-Abweichung relativ zur Körper-Blickrichtung |
| `pitchRadians` | `double` | Neigung (positiv = nach oben) |
| `rollRadians` | `double` | Kipp-Winkel um die Blickachse (Dutch-Tilt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShotTemplate(String name, double behindMeters, double sideMeters, double heightOffsetMeters, double yawOffsetRadians, double pitchRadians, double rollRadians)` | Validiert Namen und Zahlenwerte. | `name`<br>`behindMeters`<br>`sideMeters`<br>`heightOffsetMeters`<br>`yawOffsetRadians`<br>`pitchRadians`<br>`rollRadians` | `IllegalArgumentException`: bei leerem Namen oder nicht-endlichen Zahlen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double behindMeters()` | – | – | – | – |
| `double sideMeters()` | – | – | – | – |
| `double heightOffsetMeters()` | – | – | – | – |
| `double yawOffsetRadians()` | – | – | – | – |
| `double pitchRadians()` | – | – | – | – |
| `double rollRadians()` | – | – | – | – |

## `SimultaneousOppositeCardinalFilter`

```text
final class SimultaneousOppositeCardinalFilter
```

SOCD-Cleaner (Simultaneous Opposite Cardinal Directions) für Tastatur-, D-Pad- und Hitbox-Eingaben (`#2434`). Bereinigt gleichzeitige entgegengesetzte Richtungseingaben (`Left+Right`, `Up+Down`) deterministisch und ohne steckende Achsen nach einem der vier umschaltbaren Modi (`Mode`). Nach dem Loslassen einer priorisierten Richtung wird eine weiterhin gehaltene Gegentaste sofort wieder aktiv.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimultaneousOppositeCardinalFilter()` | Erzeugt einen Filter mit `Mode#NEUTRAL`. | – | – |
| `SimultaneousOppositeCardinalFilter(SimultaneousOppositeCardinalFilter.Mode mode)` | Erzeugt einen Filter mit dem angegebenen Modus. | `mode`: SOCD-Modus | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SimultaneousOppositeCardinalFilter.Mode mode()` | Aktueller Bereinigungsmodus. | – | Modus | – |
| `void setMode(SimultaneousOppositeCardinalFilter.Mode mode)` | Schaltet den Bereinigungsmodus im laufenden Betrieb um und wertet den aktuellen Rohzustand sofort neu aus. | `mode`: neuer SOCD-Modus | – | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput current()` | Zuletzt bereinigter Richtungszustand. | – | aktueller `ResolvedInput` | – |
| `void reset()` | Setzt alle gehaltenen Rohzustände und Sequenznummern auf Neutral zurück. | – | – | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filter(boolean left, boolean right, boolean down, boolean up)` | Verarbeitet rohe Kardinal-Eingaben (z. B. Hitbox-Taster) und liefert den bereinigten Zustand. | `left`: Links gedrückt<br>`right`: Rechts gedrückt<br>`down`: Unten gedrückt<br>`up`: Oben gedrückt | bereinigter `ResolvedInput` | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filterKeyboard(InputManager input, int leftKey, int rightKey, int downKey, int upKey)` | Liest beliebige Tastaturcodes aus einem `InputManager` und bereinigt sie. | `input`: Input-Manager<br>`leftKey`: GLFW-Taste für Links<br>`rightKey`: GLFW-Taste für Rechts<br>`downKey`: GLFW-Taste für Unten<br>`upKey`: GLFW-Taste für Oben | bereinigter `ResolvedInput` | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filterKeyboardWasd(InputManager input)` | Liest WASD-Tasten aus einem `InputManager` und bereinigt sie. | `input`: Input-Manager | bereinigter `ResolvedInput` | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filterKeyboardArrows(InputManager input)` | Liest Pfeiltasten aus einem `InputManager` und bereinigt sie. | `input`: Input-Manager | bereinigter `ResolvedInput` | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filterDpad(InputManager input, int joystickId)` | Liest die D-Pad-Tasten eines Gamepads aus einem `InputManager` und bereinigt sie. | `input`: Input-Manager<br>`joystickId`: Gamepad-Slot | bereinigter `ResolvedInput` | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filterHitbox(boolean left, boolean right, boolean down, boolean up)` | Bereinigt direkte Hitbox-Signale (Alias für `filter(boolean, boolean, boolean, boolean)`). | `left`: Links gedrückt<br>`right`: Rechts gedrückt<br>`down`: Unten gedrückt<br>`up`: Oben gedrückt | bereinigter `ResolvedInput` | – |

## `SimultaneousOppositeCardinalFilter.DeviceKind`

```text
static final enum SimultaneousOppositeCardinalFilter.DeviceKind
```

Eingabegerätetyp zur Einordnung bzw. Simulation von Eingabequellen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYBOARD` | Tastatur-Eingabe (z. B. WASD oder Pfeiltasten). |
| `DPAD` | Gamepad-Steuerkreuz (D-Pad). |
| `HITBOX` | Leverless-/Hitbox-Controller. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SimultaneousOppositeCardinalFilter.DeviceKind[] values()` | – | – | – | – |
| `static SimultaneousOppositeCardinalFilter.DeviceKind valueOf(String name)` | – | `name` | – | – |

## `SimultaneousOppositeCardinalFilter.Mode`

```text
static final enum SimultaneousOppositeCardinalFilter.Mode
```

Bereinigungsmodus für entgegengesetzte Kardinalrichtungen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEUTRAL` | `Left+Right → Neutral`, `Up+Down → Neutral`. |
| `LAST_INPUT_PRIORITY` | Zuletzt gedrückte Richtung gewinnt; exakt gleichzeitiger Druck ergibt Neutral. |
| `UP_PRIORITY` | Vertikal gewinnt `Up` immer über `Down`; horizontal neutral. |
| `FIRST_INPUT_PRIORITY` | Zuerst gedrückte Richtung bleibt aktiv; exakt gleichzeitiger Druck ergibt Neutral. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SimultaneousOppositeCardinalFilter.Mode[] values()` | – | – | – | – |
| `static SimultaneousOppositeCardinalFilter.Mode valueOf(String name)` | – | `name` | – | – |

## `SimultaneousOppositeCardinalFilter.ResolvedInput`

```text
static final record SimultaneousOppositeCardinalFilter.ResolvedInput
```

Bereinigter Richtungszustand eines Frames ohne widersprüchliche Achsen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `boolean` | bereinigtes Links |
| `right` | `boolean` | bereinigtes Rechts |
| `down` | `boolean` | bereinigtes Unten |
| `up` | `boolean` | bereinigtes Oben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResolvedInput(boolean left, boolean right, boolean down, boolean up)` | Validiert, dass keine entgegengesetzten Richtungen gleichzeitig aktiv sind. | `left`: Links<br>`right`: Rechts<br>`down`: Unten<br>`up`: Oben | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int axisX()` | Horizontale Achse in `{-1, 0, +1}`. | – | `-1` (Links), `0` (Neutral) oder `+1` (Rechts) | – |
| `int axisY()` | Vertikale Achse in `{-1, 0, +1}`. | – | `-1` (Unten), `0` (Neutral) oder `+1` (Oben) | – |
| `int numpadDirection()` | Numpad-Richtung (`1..9`, neutral `5`). | – | Numpad-Richtung | – |
| `boolean isNeutral()` | Ob keine Richtung aktiv ist. | – | `true` bei Neutralstellung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean left()` | – | – | – | – |
| `boolean right()` | – | – | – | – |
| `boolean down()` | – | – | – | – |
| `boolean up()` | – | – | – | – |

## `SoakTestRunner`

```text
final class SoakTestRunner
```

Deterministischer Soak- und Langzeit-Stress-Test-Runner (`#3233`). Führt eine feste Anzahl virtueller Game-Ticks (Standard: `100.000`) mit periodischen Szenenwechseln und Auto-Saves aus, überwacht Tick-Latenzen sowie Live-Heap nach GC-Stabilisierung und bestimmt per linearer Regression (OLS) die Heap-Steigung in `MB/h`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SoakTestRunner.SoakReport run(SoakTestRunner.Config config, SoakTestRunner.SoakWorkload workload)` | Führt einen deterministischen Soak-Lauf aus und liefert Heap-Regression sowie Frame-Zeit-Kennzahlen. | `config`: Laufkonfiguration<br>`workload`: deterministische Simulationslast | vollständiger Soak-Bericht | – |
| `static double[] linearRegression(double[] xs, double[] ys)` | Berechnet eine gewöhnliche lineare Regression `y = slope * x + intercept`. | `xs`: X-Werte (mindestens 2 Punkte)<br>`ys`: Y-Werte (gleiche Länge wie `xs`) | zweielementiges Array `[slope, intercept]` | – |
| `static SoakTestRunner.SoakWorkload createDefaultSceneParticleWorkload(long seed)` | Erstellt eine deterministische Standard-Workload mit `SceneGraph` und `ParticleSystem`. | `seed`: Start-Seed für Partikel- und Szenenwechsel | betriebsbereite `SoakWorkload` | – |

## `SoakTestRunner.Config`

```text
static final record SoakTestRunner.Config
```

Konfiguration für einen Soak-Lauf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalTicks` | `long` | Gesamtanzahl virtueller Ticks (`> 0`) |
| `fixedDeltaSeconds` | `double` | virtuelle Tick-Dauer in Sekunden (`> 0`) |
| `warmupTicks` | `long` | Aufwärm-Ticks vor Beginn der Heap-Proben (`>= 0`) |
| `sampleIntervalTicks` | `long` | Abstand zwischen Heap-Proben in Ticks (`> 0`) |
| `sceneSwitchIntervalTicks` | `long` | Abstand zwischen Szenenwechseln (`<= 0` deaktiviert) |
| `autoSaveIntervalTicks` | `long` | Abstand zwischen Auto-Saves (`<= 0` deaktiviert) |
| `triggerGcBeforeSample` | `boolean` | ob vor jeder Heap-Probe ein GC zur Live-Set-Bereinigung ausgelöst wird |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(long totalTicks, double fixedDeltaSeconds, long warmupTicks, long sampleIntervalTicks, long sceneSwitchIntervalTicks, long autoSaveIntervalTicks, boolean triggerGcBeforeSample)` | Validiert alle Konfigurationsparameter. | `totalTicks`: Gesamtanzahl Ticks<br>`fixedDeltaSeconds`: Tick-Dauer<br>`warmupTicks`: Aufwärm-Ticks<br>`sampleIntervalTicks`: Proben-Intervall<br>`sceneSwitchIntervalTicks`: Szenenwechsel-Intervall<br>`autoSaveIntervalTicks`: Auto-Save-Intervall<br>`triggerGcBeforeSample`: GC vor Heap-Probe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SoakTestRunner.Config defaultHundredThousand()` | Standardkonfiguration für den 100.000-Tick-Soak-Test (60 Hz, 100 Szenenwechsel, 40 Auto-Saves). | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long totalTicks()` | – | – | – | – |
| `double fixedDeltaSeconds()` | – | – | – | – |
| `long warmupTicks()` | – | – | – | – |
| `long sampleIntervalTicks()` | – | – | – | – |
| `long sceneSwitchIntervalTicks()` | – | – | – | – |
| `long autoSaveIntervalTicks()` | – | – | – | – |
| `boolean triggerGcBeforeSample()` | – | – | – | – |

## `SoakTestRunner.HeapSample`

```text
static final record SoakTestRunner.HeapSample
```

Einzelne Live-Heap-Stichprobe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Tick-Index der Messung |
| `virtualHours` | `double` | verstrichene virtuelle Spielzeit in Stunden |
| `liveHeapBytes` | `long` | gemessener genutzter Java-Heap in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeapSample(long tick, double virtualHours, long liveHeapBytes)` | – | `tick`<br>`virtualHours`<br>`liveHeapBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double liveHeapMiB()` | Genutzter Heap in MiB (`1 MiB = 1.048.576 Byte`). | – | Heap in MiB | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `double virtualHours()` | – | – | – | – |
| `long liveHeapBytes()` | – | – | – | – |

## `SoakTestRunner.SoakReport`

```text
static final record SoakTestRunner.SoakReport
```

Zusammenfassung eines abgeschlossenen Soak-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalTicks` | `long` | ausgeführte Ticks |
| `virtualHours` | `double` | simulierte Spielzeit in Stunden |
| `sceneSwitches` | `int` | Anzahl durchgeführter Szenenwechsel |
| `autoSaves` | `int` | Anzahl durchgeführter Auto-Saves |
| `samples` | `List<SoakTestRunner.HeapSample>` | aufgezeichnete Heap-Stichproben nach dem Warmup |
| `heapSlopeMbPerHour` | `double` | Steigung des linearen Fits in MiB/h |
| `heapInterceptMb` | `double` | Achsenabschnitt des linearen Fits in MiB |
| `meanTickMs` | `double` | mittlere Tick-Ausführungszeit in Millisekunden |
| `p95TickMs` | `double` | 95.-Perzentil der Tick-Zeit in Millisekunden |
| `p99TickMs` | `double` | 99.-Perzentil der Tick-Zeit in Millisekunden |
| `maxTickMs` | `double` | maximale Tick-Zeit in Millisekunden |
| `finalStateHash` | `long` | abschließender Zustandshash der Workload |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoakReport(long totalTicks, double virtualHours, int sceneSwitches, int autoSaves, List<SoakTestRunner.HeapSample> samples, double heapSlopeMbPerHour, double heapInterceptMb, double meanTickMs, double p95TickMs, double p99TickMs, double maxTickMs, long finalStateHash)` | – | `totalTicks`<br>`virtualHours`<br>`sceneSwitches`<br>`autoSaves`<br>`samples`<br>`heapSlopeMbPerHour`<br>`heapInterceptMb`<br>`meanTickMs`<br>`p95TickMs`<br>`p99TickMs`<br>`maxTickMs`<br>`finalStateHash` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long totalTicks()` | – | – | – | – |
| `double virtualHours()` | – | – | – | – |
| `int sceneSwitches()` | – | – | – | – |
| `int autoSaves()` | – | – | – | – |
| `List<SoakTestRunner.HeapSample> samples()` | – | – | – | – |
| `double heapSlopeMbPerHour()` | – | – | – | – |
| `double heapInterceptMb()` | – | – | – | – |
| `double meanTickMs()` | – | – | – | – |
| `double p95TickMs()` | – | – | – | – |
| `double p99TickMs()` | – | – | – | – |
| `double maxTickMs()` | – | – | – | – |
| `long finalStateHash()` | – | – | – | – |

## `SoakTestRunner.SoakWorkload`

```text
static interface SoakTestRunner.SoakWorkload
```

Vom `SoakTestRunner` getriebene deterministische Last.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onTick(long tick, double dt)` | Führt einen einzelnen Simulations-Tick aus. | `tick`: 0-basierter Tick-Index<br>`dt`: feste Schrittweite in Sekunden | – | – |
| `void onSceneSwitch(long tick, int sceneIndex)` | Führt einen Szenenwechsel aus. | `tick`: aktueller Tick<br>`sceneIndex`: 1-basierter Zähler des Szenenwechsels | – | – |
| `void onAutoSave(long tick, int saveIndex)` | Führt einen Auto-Save aus. | `tick`: aktueller Tick<br>`saveIndex`: 1-basierter Zähler des Auto-Saves | – | – |
| `long stateHash()` | Liefert einen deterministischen Zustandshash für Reproduzierbarkeitsprüfungen. | – | 64-Bit-Zustandshash | – |

## `SoftwareRasterizer`

```text
final class SoftwareRasterizer
```

Headless Referenz-Rasterisierer, auf dem alle mitgelieferten `RenderDevice`-Backends ausführen (`#5423`). Implementiert die für KAGAYAKI relevante Teilmenge der OpenGL-Semantik: Viewport-Transformation, Pixelzentren bei `+0,5`, Top-Left-Füllregel, baryzentrische Farbinterpolation, Scissor-Test sowie Premultiplied-/Additiv-Blending. Bei `mediump`-Dialekten wird die interpolierte Fragmentfarbe wie auf ES-/WebGL-Hardware auf FP16 gerundet; dadurch entstehen dieselben kleinen Abweichungen wie zwischen echten GL- und GLES-Treibern.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoftwareRasterizer(boolean mediumPrecision)` | Erzeugt einen Rasterisierer. | `mediumPrecision`: ob Fragmentfarben auf FP16 (`mediump`) gerundet werden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean mediumPrecision()` | Gibt an, ob dieser Rasterisierer mit `mediump`-Genauigkeit arbeitet. | – | `true` bei FP16-Fragmentgenauigkeit | – |
| `void execute(RenderCommandBuffer buffer, RenderTarget target)` | Führt alle Befehle eines Puffers auf einem Target aus. Der Zustand (Viewport = ganzes Target, Scissor aus, `RenderBlendMode#REPLACE`) wird pro Aufruf zurückgesetzt. | `buffer`: Befehlspuffer<br>`target`: Ziel | – | – |

## `SpatialRumbleMixer`

```text
final class SpatialRumbleMixer
```

Verteilt die Vibration nach der Richtung eines Ereignisses auf linken und rechten Motor (`#2485`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FAR_SIDE_GAIN` | `float` | `0.15` | Anteil, den der abgewandte Motor mindestens behält. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputDeviceAndAccessibilityServices.RumbleEffect fromAzimuth(double azimuthDegrees, float intensity, double durationSec)` | Mischt nach dem Azimut. | `azimuthDegrees`: Richtung relativ zur Blickrichtung, positiv rechts<br>`intensity`: Stärke in `[0, 1]`<br>`durationSec`: Dauer in Sekunden | Effekt mit linkem (tiefem) und rechtem (hohem) Motor | – |
| `static InputDeviceAndAccessibilityServices.RumbleEffect fromOffset(double dx, double dz, float intensity, double durationSec)` | Mischt nach einer Position in der Ebene (Bildschirm: `z = 0` genügt in 2D). | `dx`: Versatz nach rechts relativ zur Kamera<br>`dz`: Versatz nach vorn relativ zur Kamera<br>`intensity`: Stärke in `[0, 1]`<br>`durationSec`: Dauer in Sekunden | Effekt | – |

## `SprintLatch`

```text
final class SprintLatch
```

Sprint bleibt nach dem Auslösen an, bis die Vorwärtstaste länger als 120 ms losgelassen ist (`#2544`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SprintLatch()` | Erzeugt den Zustand ohne Sprint. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(boolean forwardHeld, boolean sprintPressed, double dtSeconds)` | Einmal pro Tick aufrufen. | `forwardHeld`: Vorwärtstaste gehalten<br>`sprintPressed`: Sprint in diesem Tick ausgelöst<br>`dtSeconds`: Tick-Dauer | ob gesprintet wird | – |
| `boolean isSprinting()` | Liefert den Sprintzustand. | – | ob gesprintet wird | – |

## `SpscRingBuffer`

```text
final class SpscRingBuffer<E> extends SpscPad3<E> implements LockFreeRingBuffer<E>
```

Wait-free Single-Producer / Single-Consumer-Ringpuffer mit 128-Byte-Cache-Line-Padding (`#3433`). Genau ein Producer-Thread darf `offer(Object)` aufrufen und genau ein Consumer-Thread darf `poll()`, `peek()` oder `drain(Consumer, int)` aufrufen. Die Synchronisation erfolgt ausschließlich über `VarHandle` Acquire/Release-Operationen (0 `synchronized`-Blöcke) und ein Lookahead-Verfahren zur Vermeidung unnötiger Cache-Line-Misses.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_CAPACITY` | `int` | `1073741824` | Maximal unterstützte Kapazität (größte positive Zweierpotenz in 32-Bit-Arrays). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpscRingBuffer(int requestedCapacity)` | Erzeugt einen SPSC-Ringpuffer mit mindestens der gewünschten Kapazität (aufgerundet auf die nächste Zweierpotenz, mindestens 2). | `requestedCapacity`: Mindestkapazität (&gt;= 1) | `IllegalArgumentException`: wenn `requestedCapacity < 1` oder `> MAX_CAPACITY` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean offer(E element)` | `{@inheritDoc}` | `element` | – | – |
| `E poll()` | `{@inheritDoc}` | – | – | – |
| `E peek()` | `{@inheritDoc}` | – | – | – |
| `int drain(Consumer<? super E> consumer, int limit)` | `{@inheritDoc}` | `consumer`<br>`limit` | – | – |
| `int capacity()` | `{@inheritDoc}` | – | – | – |
| `int size()` | `{@inheritDoc}` | – | – | – |
| `boolean isEmpty()` | `{@inheritDoc}` | – | – | – |

## `StaminaTriggerLink`

```text
final class StaminaTriggerLink
```

Bei wenig Ausdauer wird der rechte Trigger schwerer (`#2527`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StaminaTriggerLink(AdaptiveTriggerProfile.Controller controller)` | Erzeugt die Instanz. | `controller`: Trigger-Steuerung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(float stamina)` | Setzt den Widerstand passend zur Ausdauer. | `stamina`: Anteil in `[0, 1]` | ob sich das Profil geändert hat | – |
| `static AdaptiveTriggerProfile profileFor(float stamina)` | Liefert das Profil zur Ausdauer. | `stamina`: Anteil in `[0, 1]` | Feedback mit Stärke 2, unter 20 % mit Stärke 6 | – |

## `StartupArchive`

```text
final record StartupArchive
```

Startabbild über AppCDS (`#5552`): erzeugt die JVM-Optionen, um ein dynamisches Class-Data-Sharing-Archiv beim ersten Lauf zu schreiben und bei späteren Starts zu nutzen. Die Klasse startet selbst keine JVM und misst nichts; das Archiv wirkt nur für Klassen aus JAR-Dateien (Standalone-Build), nicht für Klassenverzeichnisse. CRaC-Checkpoints sind nicht enthalten: das auf dieser Maschine verfügbare JDK 21 bietet kein CRaC.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | absolute, normalisierte Archivdatei |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"kagayaki.jsa"` | Dateiname des Archivs im Zielverzeichnis. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StartupArchive(Path file)` | Normalisiert den Pfad auf eine absolute Form. | `file` | `NullPointerException`: wenn `file` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StartupArchive in(Path directory)` | Liefert das Archiv im angegebenen Verzeichnis unter `FILE_NAME`. | `directory`: Verzeichnis, in dem das Archiv liegt | Archivbeschreibung | – |
| `List<String> dumpOptions()` | Liefert die Optionen, mit denen ein Lauf das Archiv beim Beenden schreibt. | – | JVM-Optionen für den Dump-Lauf | – |
| `List<String> useOptions()` | Liefert die Optionen, mit denen ein Lauf das vorhandene Archiv nutzt. | – | JVM-Optionen für den Nutzungslauf | – |
| `boolean isPresent()` | Prüft, ob die Archivdatei vorhanden ist. | – | `true`, wenn eine reguläre Datei am Pfad liegt | – |
| `List<String> launchOptions()` | Liefert die Nutzungsoptionen nur, wenn das Archiv existiert; sonst startet die JVM ohne Abbild. | – | `useOptions()` oder eine leere Liste | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |

## `StartupConfig`

```text
final record StartupConfig
```

Konfiguration des Startbildschirms (`#5621d`), im Standalone-Betrieb aus dem `startup:`-Block der `main.vjava` gelesen. startup: title = "Schneewittchen" subtitle = "Ein Märchen" logo = "assets/logo.png" background = "#101820" min\_duration = 2.0 progress\_bar = true skip\_key = space Die Einträge erreichen die Engine als `startup.<schlüssel>`-Konfigurationswerte (wie beim `theme`-Block). Unbekannte Schlüssel und ungültige Werte führen zu einer `IllegalArgumentException`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enabled` | `boolean` | `false` unterdrückt den Startbildschirm vollständig |
| `title` | `String` | Titel (nie `null`) |
| `subtitle` | `String` | Untertitel (leer = keiner) |
| `logo` | `String` | Logo-Pfad relativ zum Projekt (leer = kein Logo) |
| `background` | `String` | Hintergrund: Farbe `#rrggbb` bzw. `#rrggbbaa` oder Bildpfad |
| `minDurationSeconds` | `double` | Mindestdauer in Sekunden (≥ 0), gemessen ab Fenstererzeugung |
| `progressBar` | `boolean` | Ladebalken sichtbar |
| `skipKey` | `String` | Taste zum Überspringen der Mindestdauer (`space`, `enter`, `escape`, `any`, `none`) |
| `reducedMotion` | `StartupConfig.ReducedMotion` | Reduced-Motion-Auswahl |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BACKGROUND` | `String` | `"#0d0e15"` | Standard-Hintergrundfarbe (dunkles Anthrazit). |
| `DEFAULT_MIN_DURATION_SECONDS` | `double` | `1.5` | Standard-Mindestdauer in Sekunden. |
| `MAX_MIN_DURATION_SECONDS` | `double` | `30.0` | Obergrenze der Mindestdauer in Sekunden. |
| `ANY_KEY` | `int` | `-1` | Pseudo-Tastencode: jede Taste überspringt. |
| `NO_KEY` | `int` | `-2` | Pseudo-Tastencode: keine Überspringen-Taste. |
| `KEY_PREFIX` | `String` | `"startup."` | Präfix der Konfigurationsschlüssel im `config`-Namensraum. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StartupConfig(boolean enabled, String title, String subtitle, String logo, String background, double minDurationSeconds, boolean progressBar, String skipKey, StartupConfig.ReducedMotion reducedMotion)` | Validiert und normalisiert die Felder. | `enabled`<br>`title`<br>`subtitle`<br>`logo`<br>`background`<br>`minDurationSeconds`<br>`progressBar`<br>`skipKey`<br>`reducedMotion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StartupConfig defaults(String title, String subtitle)` | Liefert die Standardkonfiguration. | `title`: Titel<br>`subtitle`: Untertitel (leer = keiner) | Standardwerte mit `DEFAULT_MIN_DURATION_SECONDS` | – |
| `static StartupConfig fromConfigValues(StartupConfig base, Map<String, String> configValues)` | Überlagert `base` mit den `startup.*`-Einträgen aus `configValues`. | `base`: Ausgangswerte (Standard bzw. Projekttitel)<br>`configValues`: zusammengeführte `config`-Werte eines Skripts (andere Schlüssel werden ignoriert) | überlagerte Konfiguration; `base`, wenn kein `startup.*`-Eintrag vorkommt | `IllegalArgumentException`: bei unbekannten Schlüsseln oder ungültigen Werten |
| `boolean backgroundIsColor()` | Liefert, ob `background()` eine Farbe (und kein Bildpfad) ist. | – | `true` bei `#rrggbb` bzw. `#rrggbbaa` | – |
| `int skipKeyCode()` | Liefert den GLFW-Tastencode der Überspringen-Taste. | – | GLFW-Code, `ANY_KEY` oder `NO_KEY` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean enabled()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String subtitle()` | – | – | – | – |
| `String logo()` | – | – | – | – |
| `String background()` | – | – | – | – |
| `double minDurationSeconds()` | – | – | – | – |
| `boolean progressBar()` | – | – | – | – |
| `String skipKey()` | – | – | – | – |
| `StartupConfig.ReducedMotion reducedMotion()` | – | – | – | – |

## `StartupConfig.ReducedMotion`

```text
static final enum StartupConfig.ReducedMotion
```

Auswahl für Bewegungsreduktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUTO` | Systemeinstellung bzw. Property `kagayaki.reducedMotion` / Umgebungsvariable entscheidet. |
| `ON` | Immer nur Cross-Fade. |
| `OFF` | Immer volle Bewegung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StartupConfig.ReducedMotion[] values()` | – | – | – | – |
| `static StartupConfig.ReducedMotion valueOf(String name)` | – | `name` | – | – |

## `StartupOverlay`

```text
interface StartupOverlay
```

Entkopplungsschnittstelle für den Startbildschirm (`#5621d`): `EngineApplication` treibt ihn ab dem ersten gerenderten Frame nach der Fenstererzeugung an, ohne von der Implementierung im Paket `tools` abzuhängen. Der Startbildschirm blockiert weder Simulation noch Eingabe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dtSeconds, InputManager input)` | Schreitet Zeit und Animation voran und wertet die Überspringen-Taste aus. | `dtSeconds`: verstrichene Wanduhrzeit in Sekunden<br>`input`: Eingabe-Manager für die Überspringen-Taste (darf `null` sein) | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textures)` | Zeichnet den Startbildschirm über den aktuellen Frame in logischen Koordinaten der Pipeline. | `pipeline`: initialisierte 2D-Pipeline, deren Frame gerade offen ist<br>`fontManager`: Schrift-Manager (darf `null` sein: eingebauter Fallback)<br>`textures`: Textur-Manager für Logo und Hintergrundbild (darf `null` sein) | – | – |
| `boolean isActive()` | Liefert, ob der Startbildschirm noch sichtbar ist (inklusive Ausblendung). | – | `true`, solange gezeichnet werden muss | – |
| `void reportProgress(float fraction)` | Meldet den Ladefortschritt. | `fraction`: Fortschritt in `[0, 1]` | – | – |
| `void markLoadingComplete()` | Meldet, dass das Laden abgeschlossen ist; der Startbildschirm darf nach der Mindestdauer ausblenden. | – | – | – |

## `StateHashDivergence`

```text
final class StateHashDivergence
```

Findet den ersten divergierenden Tick zwischen zwei Referenzläufen (`#5499`). Meldet Tick und die erste abweichende Variable, damit CI-Berichte die Ursache benennen. Der Vergleich ist rein datengetrieben. Das Laden goldener Referenzdateien und das CI-Gate sind nicht Teil dieser Klasse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<StateHashDivergence.Divergence> firstDivergence(long[] expectedHashes, long[] actualHashes, List<Map<String, String>> expectedVars, List<Map<String, String>> actualVars)` | Vergleicht Hash-Sequenzen und liefert die erste Abweichung. | `expectedHashes`: Hashes der Referenz pro Tick<br>`actualHashes`: Hashes des aktuellen Laufs pro Tick<br>`expectedVars`: Variablenzustand der Referenz pro Tick (Name zu kanonischem Wert)<br>`actualVars`: Variablenzustand des aktuellen Laufs pro Tick | erste Abweichung oder leer, wenn alle Ticks übereinstimmen | `IllegalArgumentException`: bei ungleich langen Eingaben |

## `StateHashDivergence.Divergence`

```text
static final record StateHashDivergence.Divergence
```

Erster Unterschied zwischen zwei Läufen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Logik-Tick der ersten Abweichung |
| `variable` | `String` | erste abweichende Variable in alphabetischer Reihenfolge, `<hash>` wenn nur der Tick-Hash abweicht |
| `expectedHash` | `long` | Referenz-Hash |
| `actualHash` | `long` | Hash des aktuellen Laufs |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Divergence(long tick, String variable, long expectedHash, long actualHash)` | – | `tick`<br>`variable`<br>`expectedHash`<br>`actualHash` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `String variable()` | – | – | – | – |
| `long expectedHash()` | – | – | – | – |
| `long actualHash()` | – | – | – | – |

## `StaticPluginRegistry`

```text
final class StaticPluginRegistry
```

Statische Plugin-Registrierung für AOT-Ziele (`#5550`): ersetzt `java.util.ServiceLoader`-Lookups durch eine feste Liste von Fabriken. Die Klasse nutzt weder Reflexion noch `META-INF/services`, daher braucht ein natives Build keine Reflexionskonfiguration, um Plugins zu finden. Die Liste wird vom Aufrufer beim Start übergeben; eine zur Build-Zeit generierte Fassung ist noch nicht vorhanden. Doppelte oder leere Plugin-Kennungen werden abgewiesen, bevor ein Plugin registriert wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StaticPluginRegistry of(List<Supplier<? extends EnginePlugin>> factories)` | Erzeugt eine Registrierung aus festen Plugin-Fabriken in der übergebenen Reihenfolge. | `factories`: Fabriken, je eine pro Plugin; `null`-Einträge sind verboten | unveränderliche Registrierung | `NullPointerException`: wenn die Liste oder ein Eintrag `null` ist |
| `List<EnginePlugin> instantiate()` | Erzeugt alle Plugins in Reihenfolge und prüft ihre Kennungen. | – | neue Plugin-Instanzen | `IllegalStateException`: wenn eine Kennung leer oder doppelt vorkommt |
| `int registerAll(PluginRegistry registry)` | Registriert alle Plugins in der übergebenen Registry. | `registry`: Ziel-Registry | Anzahl registrierter Plugins | – |

## `StickAcceleration`

```text
final class StickAcceleration
```

Kamera-Beschleunigung (`#2583`): Kleine Auslenkungen bleiben unverändert, Vollausschlag wird nach 250 ms auf das 2,2-Fache beschleunigt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StickAcceleration()` | Erzeugt den Zustand ohne Beschleunigung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float multiplier(float magnitude, double dtSeconds)` | Berechnet den Faktor für diesen Tick. | `magnitude`: Auslenkung in `[0, 1]`<br>`dtSeconds`: Tick-Dauer | Faktor auf die Drehgeschwindigkeit | – |

## `StickCurveProfile`

```text
final class StickCurveProfile
```

Antwortkurven für Stick-Ausschläge (`#2463`). Alle Kurven sind monoton mit `f(0) = 0` und `f(1) = 1`; negative Eingaben werden punktgespiegelt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StickCurveProfile of(StickCurveProfile.Type type)` | Liefert eine feste Kurve. | `type`: Kurvenart außer `Type#SPLINE` | Kurvenprofil | – |
| `static StickCurveProfile spline(double y25, double y50, double y75)` | Baut eine eigene Kurve aus den Werten bei `x = 0,25 / 0,5 / 0,75`; die Endpunkte sind fest. | `y25`: Wert bei 0,25<br>`y50`: Wert bei 0,5<br>`y75`: Wert bei 0,75 | Kurvenprofil | `IllegalArgumentException`: wenn die Werte nicht aufsteigend in `[0, 1]` liegen |
| `StickCurveProfile.Type type()` | Liefert die Kurvenart. | – | Art | – |
| `float apply(float value)` | Wertet die Kurve aus. | `value`: Eingabe, wird auf `[-1, 1]` begrenzt | Ausgabe in `[-1, 1]` mit dem Vorzeichen der Eingabe | – |

## `StickCurveProfile.Type`

```text
static final enum StickCurveProfile.Type
```

Kurvenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | `x`. |
| `QUADRATIC` | `x^2`. |
| `CUBIC` | `x^3`. |
| `S_CURVE` | Weiche S-Kurve `3x^2 - 2x^3`. |
| `EXPONENTIAL` | Exponentiell `(e^(3x) - 1) / (e^3 - 1)`. |
| `SPLINE` | Fünf Stützpunkte, dazwischen monoton kubisch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StickCurveProfile.Type[] values()` | – | – | – | – |
| `static StickCurveProfile.Type valueOf(String name)` | – | `name` | – | – |

## `StickDeadzone`

```text
final record StickDeadzone
```

Totzonenformen für Analog-Sticks mit optionaler Anti-Deadzone (`#2462`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `shape` | `StickDeadzone.Shape` | Form der Totzone |
| `axial` | `float` | Schwelle je Achse in `[0, 1)` (für `AXIAL` und `HYBRID`) |
| `radial` | `float` | Schwelle des Betrags in `[0, 1)` (für `RADIAL` und `HYBRID`) |
| `antiDeadzone` | `float` | Mindestausschlag jenseits der Totzone in `[0, 1)`; gleicht eine Totzone des Ziels aus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StickDeadzone(StickDeadzone.Shape shape, float axial, float radial, float antiDeadzone)` | Prüft die Wertebereiche. | `shape`<br>`axial`<br>`radial`<br>`antiDeadzone` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InputDeviceAndAccessibilityServices.StickVector apply(float x, float y)` | Wendet Totzone und Anti-Deadzone an. | `x`: horizontale Rohachse<br>`y`: vertikale Rohachse | bereinigter Vektor mit Betrag höchstens 1 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StickDeadzone.Shape shape()` | – | – | – | – |
| `float axial()` | – | – | – | – |
| `float radial()` | – | – | – | – |
| `float antiDeadzone()` | – | – | – | – |

## `StickDeadzone.Shape`

```text
static final enum StickDeadzone.Shape
```

Form der Totzone.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RADIAL` | Kreisförmig: Betrag unter der Schwelle ergibt null, darüber bleibt der Wert erhalten. |
| `AXIAL` | Kreuzförmig: jede Achse wird für sich abgeschnitten. |
| `HYBRID` | Erst radial, dann je Achse. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StickDeadzone.Shape[] values()` | – | – | – | – |
| `static StickDeadzone.Shape valueOf(String name)` | – | `name` | – | – |

## `StickGateCalibration`

```text
final record StickGateCalibration
```

Getrennte Grenzen je Seite für abgenutzte Sticks und Fightsticks, auf ein rundes Gate projiziert (`#2530`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `float` | erreichter Rohwert ganz links (negativ) |
| `maxX` | `float` | erreichter Rohwert ganz rechts |
| `minY` | `float` | erreichter Rohwert auf der negativen Y-Seite |
| `maxY` | `float` | erreichter Rohwert auf der positiven Y-Seite |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StickGateCalibration(float minX, float maxX, float minY, float maxY)` | Prüft die Grenzen. | `minX`<br>`maxX`<br>`minY`<br>`maxY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InputDeviceAndAccessibilityServices.StickVector apply(float x, float y)` | Skaliert einen Rohausschlag. | `x`: Rohwert X<br>`y`: Rohwert Y | Vektor mit Betrag höchstens 1 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float minX()` | – | – | – | – |
| `float maxX()` | – | – | – | – |
| `float minY()` | – | – | – | – |
| `float maxY()` | – | – | – | – |

## `StickSwap`

```text
final class StickSwap
```

Tauscht Bewegungs- und Kamera-Stick per Kurzbefehl (`#2567`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StickSwap(long shortcutMask)` | Erzeugt die Instanz. | `shortcutMask`: Tastenbits, die gemeinsam den Tausch umschalten; `0` schaltet den Kurzbefehl ab | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setShortcutMask(long mask)` | Legt den Kurzbefehl fest. | `mask`: neue Tastenkombination | – | – |
| `void setSwapSticks(boolean swap)` | Schaltet den Tausch. | `swap`: Tausch direkt setzen | – | – |
| `boolean isSwapSticks()` | Liefert: ob getauscht ist. | – | ob getauscht ist | – |
| `StickSwap.Routed route(long buttonMask, Vector2f left, Vector2f right)` | Einmal pro Frame aufrufen. | `buttonMask`: gedrückte Tasten<br>`left`: physischer linker Stick<br>`right`: physischer rechter Stick | Bewegung und Kamera | – |

## `StickSwap.Routed`

```text
static final record StickSwap.Routed
```

Auf Spielaktionen verteilte Sticks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `move` | `Vector2f` | Bewegung |
| `look` | `Vector2f` | Kamera |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Routed(Vector2f move, Vector2f look)` | – | `move`<br>`look` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector2f move()` | – | – | – | – |
| `Vector2f look()` | – | – | – | – |

## `StickToDpad`

```text
final record StickToDpad
```

Stick als 4- oder 8-Wege-Steuerkreuz mit einstellbarer Diagonalbreite (`#2532`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `diagonalAngle` | `float` | Breite des Diagonal-Sektors in Grad, 0 für vier Wege, sonst 30 bis 60 |
| `threshold` | `float` | Mindestausschlag |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StickToDpad(float diagonalAngle, float threshold)` | Begrenzt die Diagonalbreite. | `diagonalAngle`<br>`threshold` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int toNumpad(float x, float y)` | Wandelt eine Stellung um. | `x`: rechts positiv<br>`y`: oben positiv | Numpad-Richtung, 5 für neutral | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float diagonalAngle()` | – | – | – | – |
| `float threshold()` | – | – | – | – |

## `StickyToggle`

```text
final class StickyToggle
```

Tippen schaltet um, Halten wirkt nur solange gehalten wird, ohne Einstellung (`#2491`). Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TAP_MS` | `long` | `200` | Bis zu dieser Dauer zählt ein Druck als Tippen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StickyToggle()` | Erstellt den Umschalter im ausgeschalteten Zustand. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(boolean held, long timeMs)` | Verarbeitet den Tastenzustand. | `held`: Taste ist gedrückt<br>`timeMs`: monotone Zeit in Millisekunden | `true`, solange die Aktion gilt | – |

## `StreamControlBackchannel`

```text
final class StreamControlBackchannel
```

Zuverlässiger, geordneter Rückkanal für Cloud-Streaming (`#6050`). Überträgt Bedienereignisse (`ControlEvent`: Zeiger, Tasten, Steuerbefehle) vom Browser-Client zum Streaming-Host. Die Klasse implementiert die Zuverlässigkeits- und Ordnungsschicht über einem unzuverlässigen Datagramm-Transport (`DatagramSink`), wie ihn ein WebRTC-Datenkanal im Modus `ordered=false, maxRetransmits=0` oder UDP bereitstellt: fortlaufende Sequenznummern, Sendefenster, kumulative + selektive Bestätigungen (64-Bit-Maske), Zeitüberschreitungs-Wiederholung, Duplikat- und Integritätsprüfung (CRC-32 über `PortableBinaryWriter`) sowie In-Order-Auslieferung auf Host-Seite. Die WebRTC-Anbindung selbst (ICE/DTLS/SCTP) ist nicht Teil dieser Klasse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCHEMA_TAG` | `String` | `"kag.ctl"` | Schemakennung der Datagramme. |
| `SCHEMA_VERSION` | `int` | `1` | Schemaversion der Datagramme. |

## `StreamControlBackchannel.ClientSender`

```text
static final class StreamControlBackchannel.ClientSender
```

Client-Seite: nummeriert Ereignisse, sendet im Fenster und wiederholt unbestätigte Datagramme.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClientSender(StreamControlBackchannel.DatagramSink out, int window, long retransmitNanos)` | Erzeugt den Sender. | `out`: Transport zum Host<br>`window`: maximale Anzahl unbestätigter Ereignisse (`1..64`)<br>`retransmitNanos`: Wartezeit bis zur Wiederholung (`> 0`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void offer(StreamControlBackchannel.ControlEvent event)` | Stellt ein Ereignis zum Senden ein; gesendet wird beim nächsten `poll(long)`. | `event`: Ereignis | – | – |
| `void poll(long nowNanos)` | Sendet neue Ereignisse im Fenster und wiederholt zeitüberschrittene. | `nowNanos`: aktuelle monotone Zeit | – | – |
| `void onDatagram(byte[] datagram)` | Verarbeitet eine Bestätigung des Hosts; beschädigte oder fremde Datagramme werden verworfen. | `datagram`: empfangene Bytes | – | – |
| `int outstanding()` | Liefert die Anzahl noch nicht bestätigter oder noch nicht gesendeter Ereignisse. | – | offene Ereignisse | – |
| `long retransmissions()` | Liefert die Anzahl wiederholter Datagramme. | – | Wiederholungen | – |

## `StreamControlBackchannel.ControlEvent`

```text
static final record StreamControlBackchannel.ControlEvent
```

Bedienereignis des Clients.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `StreamControlBackchannel.EventKind` | Ereignisart |
| `x` | `int` | Zeiger-X in logischen Pixeln (sonst `0`) |
| `y` | `int` | Zeiger-Y in logischen Pixeln (sonst `0`) |
| `code` | `int` | Maustaste bzw. Tastencode (sonst `0`) |
| `command` | `String` | Steuerbefehl (sonst leer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ControlEvent(StreamControlBackchannel.EventKind kind, int x, int y, int code, String command)` | Prüft die Pflichtfelder. | `kind`: Ereignisart<br>`x`: Zeiger-X<br>`y`: Zeiger-Y<br>`code`: Code<br>`command`: Befehl (`null` wird zu leer) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StreamControlBackchannel.EventKind kind()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int code()` | – | – | – | – |
| `String command()` | – | – | – | – |

## `StreamControlBackchannel.DatagramSink`

```text
static interface StreamControlBackchannel.DatagramSink
```

Unzuverlässiger Datagramm-Transport (z. B. unzuverlässiger WebRTC-Datenkanal, UDP).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(byte[] datagram)` | Sendet ein Datagramm; es darf verloren gehen, doppelt oder umgeordnet ankommen. | `datagram`: Bytes | – | – |

## `StreamControlBackchannel.EventKind`

```text
static final enum StreamControlBackchannel.EventKind
```

Art eines Bedienereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `POINTER_DOWN` | Zeigertaste gedrückt. |
| `POINTER_UP` | Zeigertaste losgelassen. |
| `POINTER_MOVE` | Zeigerbewegung. |
| `KEY_DOWN` | Taste gedrückt. |
| `KEY_UP` | Taste losgelassen. |
| `COMMAND` | Textueller Steuerbefehl (z. B. `"pause"`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StreamControlBackchannel.EventKind[] values()` | – | – | – | – |
| `static StreamControlBackchannel.EventKind valueOf(String name)` | – | `name` | – | – |

## `StreamControlBackchannel.HostReceiver`

```text
static final class StreamControlBackchannel.HostReceiver
```

Host-Seite: puffert außer der Reihe eintreffende Ereignisse, liefert lückenlos in Reihenfolge aus und bestätigt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HostReceiver(StreamControlBackchannel.DatagramSink ackOut, Consumer<StreamControlBackchannel.ControlEvent> deliver)` | Erzeugt den Empfänger. | `ackOut`: Transport zurück zum Client<br>`deliver`: Ziel der geordneten Ereignisse (z. B. Eingabe-Injektion des Spiels) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onDatagram(byte[] datagram)` | Verarbeitet ein Datagramm des Clients; beschädigte oder fremde Datagramme werden verworfen. | `datagram`: empfangene Bytes | – | – |
| `long delivered()` | Liefert die Anzahl ausgelieferter Ereignisse. | – | ausgelieferte Ereignisse | – |
| `long duplicates()` | Liefert die Anzahl verworfener Duplikate. | – | Duplikate | – |

## `StreamingSectorManager`

```text
final class StreamingSectorManager
```

Streaming-Sektor-Lifecycle-Manager mit LRU-VRAM-Budgetierung (`#1649`). Räumliche 3D-Zellen (`Sector`) durchlaufen `UNLOADED → LOADING → PENDING_UPLOAD → RESIDENT`. Das Laden der CPU-Daten läuft asynchron auf einem `Executor`; der GPU-Upload und jede Freigabe erfolgen ausschließlich in `update(float, float, float)` auf dem Render-Thread. Vor jedem Upload wird das VRAM-Budget geprüft: reicht es nicht, werden zuerst nicht mehr benötigte Sektoren in LRU-Reihenfolge und danach weiter entfernte benötigte Sektoren entladen; passt der Sektor dann immer noch nicht, wird der Upload zurückgestellt. Die belegte Summe überschreitet das Budget dadurch zu keinem Zeitpunkt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StreamingSectorManager(List<StreamingSectorManager.Sector> sectors, long budgetBytes, float loadRadius, Executor executor, StreamingSectorManager.SectorBackend backend)` | Erzeugt den Manager. | `sectors`: alle Sektoren der Welt<br>`budgetBytes`: VRAM-Budget in Bytes<br>`loadRadius`: Radius um die Kamera, innerhalb dessen Sektoren benötigt werden<br>`executor`: Executor für asynchrones CPU-Laden<br>`backend`: Lade-/Upload-Schnittstelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(float camX, float camY, float camZ)` | Ein Frame des Streamings (Render-Thread): übernimmt fertige Ladevorgänge, startet neue, lädt unter Budget-Einhaltung hoch und entlädt nach LRU. | `camX`: Kamera X<br>`camY`: Kamera Y<br>`camZ`: Kamera Z | – | – |
| `void releaseAll()` | Gibt alle residenten Sektoren frei (Render-Thread). | – | – | – |
| `StreamingSectorManager.State state(int id)` | Liefert den Zustand eines Sektors. | `id`: Sektor-ID | Zustand | – |
| `long residentBytes()` | Liefert die aktuell belegten VRAM-Bytes. | – | belegte Bytes | – |
| `long peakBytes()` | Liefert den bisherigen Höchststand der VRAM-Belegung. | – | Höchststand in Bytes | – |
| `long budgetBytes()` | Liefert das VRAM-Budget. | – | Budget in Bytes | – |
| `long evictions()` | Liefert die Anzahl bisheriger Entladungen. | – | Entladungen | – |
| `long deferredUploads()` | Liefert die Anzahl wegen Budget zurückgestellter Uploads. | – | zurückgestellte Uploads | – |

## `StreamingSectorManager.Sector`

```text
static final record StreamingSectorManager.Sector
```

Räumliche Zelle mit ihrem VRAM-Bedarf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | eindeutige Sektor-ID |
| `x` | `float` | Zentrum X |
| `y` | `float` | Zentrum Y |
| `z` | `float` | Zentrum Z |
| `vramBytes` | `long` | GPU-Speicherbedarf in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sector(int id, float x, float y, float z, long vramBytes)` | Prüft den Speicherbedarf. | `id`<br>`x`<br>`y`<br>`z`<br>`vramBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `long vramBytes()` | – | – | – | – |

## `StreamingSectorManager.SectorBackend`

```text
static interface StreamingSectorManager.SectorBackend
```

Lade-/Upload-Schnittstelle zur Ressourcenschicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object loadCpu(StreamingSectorManager.Sector sector)` | Lädt die CPU-Daten eines Sektors (läuft auf einem Worker-Thread). | `sector`: Sektor | CPU-seitige Daten | `Exception`: bei Ladefehlern |
| `void upload(StreamingSectorManager.Sector sector, Object cpuData)` | Lädt die Daten auf die GPU (Render-Thread); belegt `Sector#vramBytes()`. | `sector`: Sektor<br>`cpuData`: Ergebnis von `loadCpu(Sector)` | – | – |
| `void release(StreamingSectorManager.Sector sector)` | Gibt den VRAM eines Sektors frei (Render-Thread). | `sector`: Sektor | – | – |

## `StreamingSectorManager.State`

```text
static final enum StreamingSectorManager.State
```

Lebenszyklus-Zustand eines Sektors.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNLOADED` | Nicht geladen. |
| `LOADING` | CPU-Daten werden asynchron geladen. |
| `PENDING_UPLOAD` | CPU-Daten liegen bereit, Upload wartet auf Budget. |
| `RESIDENT` | Im VRAM. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StreamingSectorManager.State[] values()` | – | – | – | – |
| `static StreamingSectorManager.State valueOf(String name)` | – | `name` | – | – |

## `StrumFretMapper`

```text
final class StrumFretMapper
```

Rhythmus-Gitarre (`#2565`): fünf Bünde, Anschlagleiste in beide Richtungen mit Entprellung, Whammy und Neigungssensor für Star Power.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DEBOUNCE_MS` | `long` | `20` | Standard-Entprellzeit in Millisekunden. |
| `TILT_STAR_POWER` | `float` | `0.7` | Neigung, ab der Star Power auslöst. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StrumFretMapper()` | Erzeugt einen Mapper mit Standard-Entprellung. | – | – |
| `StrumFretMapper(long debounceMs)` | Erzeugt die Instanz. | `debounceMs`: Zeit, in der ein erneutes Schließen derselben Richtung als Prellen gilt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StrumFretMapper.Strum strum(boolean up, boolean down, long timeMs)` | Liefert: neuer Anschlag oder `Strum#NONE`. | `up`: Leiste oben<br>`down`: Leiste unten<br>`timeMs`: monotone Zeit | neuer Anschlag oder `Strum#NONE` | – |
| `static int frets(boolean green, boolean red, boolean yellow, boolean blue, boolean orange)` | Liefert: Bitmaske der gegriffenen Bünde, Bit 0 = Grün. | `green`: Bund 1<br>`red`: Bund 2<br>`yellow`: Bund 3<br>`blue`: Bund 4<br>`orange`: Bund 5 | Bitmaske der gegriffenen Bünde, Bit 0 = Grün | – |
| `static float whammy(float rawAxis)` | Liefert: Wert in `[0, 1]`. | `rawAxis`: Whammy-Achse, Ruhe `-1` | Wert in `[0, 1]` | – |
| `static boolean starPower(float tilt)` | Liefert: ob Star Power auslöst. | `tilt`: Neigungssensor, `1` = Hals senkrecht | ob Star Power auslöst | – |

## `StrumFretMapper.Strum`

```text
static final enum StrumFretMapper.Strum
```

Anschlagrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Kein neuer Anschlag. |
| `UP` | Aufschlag. |
| `DOWN` | Abschlag. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StrumFretMapper.Strum[] values()` | – | – | – | – |
| `static StrumFretMapper.Strum valueOf(String name)` | – | `name` | – | – |

## `StudioAssetDropHandler`

```text
final class StudioAssetDropHandler
```

Nimmt vom Betriebssystem abgelegte Dateien entgegen und reicht Pfad und Position in der Vorschau weiter (`#2499`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioAssetDropHandler(BiConsumer<Path, Vector2f> target)` | Erzeugt die Instanz. | `target`: Empfänger von Pfad und Vorschau-Koordinate | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void drop(List<String> paths, float x, float y)` | Verarbeitet den Drop-Callback. | `paths`: abgelegte Dateien<br>`x`: Zeiger X im Vorschaufenster<br>`y`: Zeiger Y im Vorschaufenster | – | – |

## `StudioBridge`

```text
interface StudioBridge
```

Decoupling bridge interface connecting `EngineApplication` in the core runtime with `StudioWindowController` in the `tools` package. Keeping this interface inside `de.swfdtf.core` allows Gradle's `packageStandalone` task to exclude `StudioWindowController*` classes cleanly without leaving unresolved runtime dependencies in standalone distributions.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void init(EngineAPI api, long studioWindowHandle, long gameWindowHandle)` | Initializes the Studio authoring window and attaches hooks to the live game window. | `api`: shared engine facade<br>`studioWindowHandle`: native GLFW handle of the Studio window (Window A)<br>`gameWindowHandle`: native GLFW handle of the live game window (Window B) | – | – |
| `void update(double dt)` | Advances Studio background tasks, asset watchers, and UI state. | `dt`: frame delta time in seconds | – | – |
| `void render(int windowWidth, int windowHeight)` | Renders the Studio window contents for the given dimensions. | `windowWidth`: Studio window width in pixels<br>`windowHeight`: Studio window height in pixels | – | – |
| `void onReload()` | Notifies the Studio controller that project scripts or assets were live-reloaded. | – | – | – |
| `void dispose()` | Releases all resources owned by the Studio window controller. | – | – | – |
| `void attachStartupOverlay(StartupOverlay overlay)` | Übergibt den Startbildschirm (`#5621d`), den das Studio-Fenster A in seinen Frames über die Studio-Oberfläche zeichnet, solange `StartupOverlay#isActive()` gilt. Standard: ignoriert. | `overlay`: Startbildschirm (nie `null`) | – | – |
| `boolean confirmQuit()` | Wird aufgerufen, wenn der Nutzer das Beenden anfordert (Cmd+Q, Fenster schließen, Menü „Beenden“) (`#5455`). Liegen ungespeicherte Änderungen vor, zeigt das Studio den Speichern-Dialog und gibt `false` zurück; die Engine verwirft die Schließanfrage dann und läuft weiter. Nach der Antwort des Nutzers beendet das Studio über `EngineAPI#requestQuit()`. Standard: sofort beenden. | – | `true`, wenn die Engine sofort beenden darf | – |

## `SweptCollision2D`

```text
final class SweptCollision2D
```

Deterministische 2D-AABB-Kollisionsauflösung mit Swept-TOI-Verfahren und Impulserhaltung (`#3230`). Kombiniert deterministische Minimum-Translation-Vektoren (MTV) für bereits überlappende Boxen mit kontinuierlicher Minkowski-Slab-Swept-Kollisionserkennung (Time of Impact, TOI), sodass schnelle Objekte dünne Wände nicht tunneln und der Gesamtimpuls `mA * vA + mB * vB` erhalten bleibt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SweptCollision2D.SeparationResult minimumTranslationVector(Rect2f a, Rect2f b)` | Berechnet den deterministischen Minimum Translation Vector (MTV) zum Trennen von `a` aus `b`. Bei exakt gleicher Eindringtiefe auf beiden Achsen wird X bevorzugt; bei identischen Mittelpunkten wird deterministisch in positive Richtung (`+1`) getrennt. | `a`: erstes Rechteck<br>`b`: zweites Rechteck | Trennungsvektor und Normale (zeigt von `b` nach `a`) | – |
| `static SweptCollision2D.SweepResult sweepAabb(Rect2f moving, float dx, float dy, Rect2f target)` | Kontinuierlicher Swept-AABB-Test eines um `(dx, dy)` verschobenen Rechtecks gegen ein ruhendes Ziel. | `moving`: bewegtes Rechteck<br>`dx`: Verschiebung in X-Richtung über das Zeitintervall<br>`dy`: Verschiebung in Y-Richtung über das Zeitintervall<br>`target`: ruhendes Zielrechteck | Trefferstatus, normierter Zeitpunkt `toi in [0, 1]` und Kollisionsnormale | – |
| `static SweptCollision2D.PairResolution resolvePair(SweptCollision2D.Body2D a, SweptCollision2D.Body2D b, float dt)` | Simuliert und löst ein Körperpaar über einen Zeitschritt `dt` (Trennung überlappender Boxen, Swept-TOI-Kollision gegen Tunneling und exakter Normalimpuls mit Impulserhaltung). | `a`: Körper A<br>`b`: Körper B<br>`dt`: Zeitschritt in Sekunden (`> 0`, endlich) | aktualisierte Körper samt Kollisionsstatus | – |

## `SweptCollision2D.Body2D`

```text
static final record SweptCollision2D.Body2D
```

Unveränderlicher 2D-Starrkörper mit achsenparalleler Hitbox, Geschwindigkeit, inverser Masse und Restitution.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bounds` | `Rect2f` | Hitbox (`width > 0`, `height > 0`, endliche Koordinaten) |
| `velocity` | `Vec2f` | Geschwindigkeit in Einheiten/Sekunde (endlich) |
| `inverseMass` | `float` | `1 / Masse` (`>= 0`, `0` für statische Körper) |
| `restitution` | `float` | Stoßzahl in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Body2D(Rect2f bounds, Vec2f velocity, float inverseMass, float restitution)` | Validiert alle Felder auf Endlichkeit und zulässige Wertebereiche. | `bounds`: Hitbox<br>`velocity`: Geschwindigkeit<br>`inverseMass`: inverse Masse (`>= 0`)<br>`restitution`: Stoßzahl (`0..1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isStatic()` | Prüft, ob der Körper statisch ist (`inverseMass == 0`). | – | `true` bei unendlicher Masse | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `Vec2f velocity()` | – | – | – | – |
| `float inverseMass()` | – | – | – | – |
| `float restitution()` | – | – | – | – |

## `SweptCollision2D.PairResolution`

```text
static final record SweptCollision2D.PairResolution
```

Ergebnis der Kollisionsauflösung eines Körperpaares über einen Zeitschritt `dt`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bodyA` | `SweptCollision2D.Body2D` | aktualisierter Körper A |
| `bodyB` | `SweptCollision2D.Body2D` | aktualisierter Körper B |
| `collided` | `boolean` | `true`, wenn eine Überlappung oder ein Swept-Kontakt aufgelöst wurde |
| `toi` | `float` | normierter Kontaktzeitpunkt (`0` bei anfänglicher Überlappung, `1` ohne Kontakt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PairResolution(SweptCollision2D.Body2D bodyA, SweptCollision2D.Body2D bodyB, boolean collided, float toi)` | – | `bodyA`<br>`bodyB`<br>`collided`<br>`toi` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SweptCollision2D.Body2D bodyA()` | – | – | – | – |
| `SweptCollision2D.Body2D bodyB()` | – | – | – | – |
| `boolean collided()` | – | – | – | – |
| `float toi()` | – | – | – | – |

## `SweptCollision2D.SeparationResult`

```text
static final record SweptCollision2D.SeparationResult
```

Ergebnis einer deterministischen Überlappungs- und MTV-Berechnung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `overlapping` | `boolean` | `true`, wenn die Innenbereiche beider Rechtecke sich schneiden |
| `mtvX` | `float` | Verschiebung von `a` in X-Richtung zur Trennung |
| `mtvY` | `float` | Verschiebung von `a` in Y-Richtung zur Trennung |
| `normalX` | `float` | Einheitsnormale von `b` nach `a` (X) |
| `normalY` | `float` | Einheitsnormale von `b` nach `a` (Y) |
| `penetration` | `float` | Eindringtiefe entlang der Trennungsachse (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SeparationResult(boolean overlapping, float mtvX, float mtvY, float normalX, float normalY, float penetration)` | – | `overlapping`<br>`mtvX`<br>`mtvY`<br>`normalX`<br>`normalY`<br>`penetration` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean overlapping()` | – | – | – | – |
| `float mtvX()` | – | – | – | – |
| `float mtvY()` | – | – | – | – |
| `float normalX()` | – | – | – | – |
| `float normalY()` | – | – | – | – |
| `float penetration()` | – | – | – | – |

## `SweptCollision2D.SweepResult`

```text
static final record SweptCollision2D.SweepResult
```

Ergebnis eines kontinuierlichen Swept-AABB-Tests.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hit` | `boolean` | `true` bei Kollision innerhalb `t in [0, 1]` |
| `toi` | `float` | normierter Kollisionszeitpunkt in `[0, 1]` (`1` bei Trefferlosigkeit) |
| `normalX` | `float` | Kollisionsnormale auf `moving` (zeigt aus `target` heraus, X) |
| `normalY` | `float` | Kollisionsnormale auf `moving` (zeigt aus `target` heraus, Y) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SweepResult(boolean hit, float toi, float normalX, float normalY)` | – | `hit`<br>`toi`<br>`normalX`<br>`normalY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean hit()` | – | – | – | – |
| `float toi()` | – | – | – | – |
| `float normalX()` | – | – | – | – |
| `float normalY()` | – | – | – | – |

## `SwitchScanEngine`

```text
final class SwitchScanEngine
```

Switch-Scanning-Steuerungsmaschine für fokussierbare UI-Graphen (`#2438`). Unterstützt sowohl Ein-Taster-Auto-Scan (`ScanMode#SINGLE_SWITCH_AUTO`) als auch Zwei-Taster-Step/Select (`ScanMode#TWO_SWITCH_STEP_SELECT`) mit linearem oder Zeilen-Spalten-Matrix-Scanning (`ScanStrategy`), konfigurierbarem Loop-Limit und Pause-Slot.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SwitchScanEngine()` | Erzeugt eine Engine mit Standardkonfiguration. | – | – |
| `SwitchScanEngine(SwitchScanEngine.Config config)` | Erzeugt eine Engine mit eigener Konfiguration. | `config`: Konfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SwitchScanEngine.Config config()` | Aktuelle Konfiguration. | – | Konfiguration | – |
| `SwitchScanEngine.State state()` | Aktueller Zustand. | – | Zustand | – |
| `int completedLoops()` | Abgeschlossene Durchläufe auf der aktuellen Scan-Ebene. | – | Durchlaufzähler | – |
| `void setGraph(SwitchScanEngine.FocusGraph graph)` | Lädt einen neuen fokussierbaren UI-Graphen (deaktivierte Ziele werden ausgefiltert) und startet den Scan. | `graph`: neuer Fokus-Graph | – | – |
| `SwitchScanEngine.ScanStepResult update(double dtSeconds, boolean primarySwitchPressed)` | Aktualisiert die Maschine im Ein-Taster-Betrieb mit genau einem binären Switch-Signal. | `dtSeconds`: vergangene Frame-Zeit in Sekunden<br>`primarySwitchPressed`: aktueller Zustand des binären Schalters | Ergebniszustand dieses Schritts | – |
| `SwitchScanEngine.ScanStepResult update(double dtSeconds, boolean stepSwitchPressed, boolean selectSwitchPressed)` | Aktualisiert die Maschine im Zwei-Taster-Betrieb (Step- und Select-Signal). | `dtSeconds`: vergangene Frame-Zeit in Sekunden<br>`stepSwitchPressed`: Zustand des Step-Tasters<br>`selectSwitchPressed`: Zustand des Select-Tasters | Ergebniszustand dieses Schritts | – |
| `SwitchScanEngine.ScanStepResult pressStep()` | Löst direkt einen Step-Impuls aus. | – | aktueller Zustand | – |
| `SwitchScanEngine.ScanStepResult pressSelect()` | Löst direkt einen Select-Impuls aus. | – | aktueller Zustand inklusive eventuell aktiviertem Ziel | – |
| `SwitchScanEngine.ScanStepResult advanceTime(double dtSeconds)` | Schreitet im Auto-Scan um `dtSeconds` ohne Tasterbetätigung voran. | `dtSeconds`: vergangene Zeit in Sekunden | aktueller Zustand | – |
| `SwitchScanEngine.ScanTarget highlightedTarget()` | Aktuell hervorgehobenes Einzelziel oder `null` (z. B. während Zeilen-Scan oder auf dem Pause-Slot). | – | hervorgehobenes Ziel oder `null` | – |
| `SwitchScanEngine.ScanRow highlightedRow()` | Aktuell hervorgehobene Zeile oder `null`. | – | hervorgehobene Zeile oder `null` | – |
| `boolean isOnPauseSlot()` | Ob der Fokus aktuell auf dem Pause-/Zurück-Slot steht. | – | `true` auf Pause-Slot | – |

## `SwitchScanEngine.Config`

```text
static final record SwitchScanEngine.Config
```

Konfiguration der `SwitchScanEngine`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `SwitchScanEngine.ScanMode` | Ein- oder Zwei-Taster-Modus |
| `strategy` | `SwitchScanEngine.ScanStrategy` | lineare oder Matrix-Strategie |
| `scanIntervalSeconds` | `double` | Verweilzeit pro Schritt im Auto-Scan (Sekunden, `> 0`) |
| `loopLimit` | `int` | maximale Durchläufe bevor Ruhezustand/Rücksprung (`0` = unbegrenzt) |
| `pauseSlotEnabled` | `boolean` | ob am Ende jedes Durchlaufs ein Pause-/Zurück-Slot eingefügt wird |
| `debounceSeconds` | `double` | Entprellzeit zwischen zwei Tasterflanken (Sekunden, `>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(SwitchScanEngine.ScanMode mode, SwitchScanEngine.ScanStrategy strategy, double scanIntervalSeconds, int loopLimit, boolean pauseSlotEnabled, double debounceSeconds)` | Validiert die Konfigurationswerte. | `mode`: Bedienmodus<br>`strategy`: Scan-Strategie<br>`scanIntervalSeconds`: Verweilzeit<br>`loopLimit`: Loop-Limit<br>`pauseSlotEnabled`: Pause-Slot aktiv<br>`debounceSeconds`: Entprellzeit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SwitchScanEngine.Config defaults()` | Standardkonfiguration: Ein-Taster-Auto-Scan, Matrix-Strategie, 0,6 s Intervall, Loop-Limit 3, Pause-Slot. | – | Standardkonfiguration | – |
| `static SwitchScanEngine.Config.Builder builder()` | Startet einen Builder mit Standardwerten. | – | Builder | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SwitchScanEngine.ScanMode mode()` | – | – | – | – |
| `SwitchScanEngine.ScanStrategy strategy()` | – | – | – | – |
| `double scanIntervalSeconds()` | – | – | – | – |
| `int loopLimit()` | – | – | – | – |
| `boolean pauseSlotEnabled()` | – | – | – | – |
| `double debounceSeconds()` | – | – | – | – |

## `SwitchScanEngine.Config.Builder`

```text
static final class SwitchScanEngine.Config.Builder
```

Fluent-Builder für `Config`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SwitchScanEngine.Config.Builder mode(SwitchScanEngine.ScanMode value)` | Setzt den Bedienmodus. | `value`: Modus | dieser Builder | – |
| `SwitchScanEngine.Config.Builder strategy(SwitchScanEngine.ScanStrategy value)` | Setzt die Scan-Strategie. | `value`: Strategie | dieser Builder | – |
| `SwitchScanEngine.Config.Builder scanIntervalSeconds(double value)` | Setzt das Auto-Scan-Intervall in Sekunden. | `value`: Intervall in Sekunden | dieser Builder | – |
| `SwitchScanEngine.Config.Builder loopLimit(int value)` | Setzt das Loop-Limit (`0` = unbegrenzt). | `value`: Durchläufe | dieser Builder | – |
| `SwitchScanEngine.Config.Builder pauseSlotEnabled(boolean value)` | Aktiviert oder deaktiviert den Pause-/Zurück-Slot am Durchlaufende. | `value`: `true` für Pause-Slot | dieser Builder | – |
| `SwitchScanEngine.Config.Builder debounceSeconds(double value)` | Setzt die Taster-Entprellzeit in Sekunden. | `value`: Entprellzeit in Sekunden | dieser Builder | – |
| `SwitchScanEngine.Config build()` | Erzeugt die Konfiguration. | – | Konfiguration | – |

## `SwitchScanEngine.FocusGraph`

```text
static final record SwitchScanEngine.FocusGraph
```

Strukturierter UI-Fokus-Graph für die Switch-Steuerung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rows` | `List<SwitchScanEngine.ScanRow>` | Zeilen des Graphen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FocusGraph(List<SwitchScanEngine.ScanRow> rows)` | Kopiert die Zeilen unveränderlich. | `rows`: Zeilen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SwitchScanEngine.FocusGraph linear(List<SwitchScanEngine.ScanTarget> items)` | Erzeugt einen einzeiligen linearen Graphen. | `items`: Ziele in Scan-Reihenfolge | Fokus-Graph | – |
| `static SwitchScanEngine.FocusGraph matrix(List<SwitchScanEngine.ScanRow> rows)` | Erzeugt einen Matrix-Graphen aus expliziten Zeilen. | `rows`: Zeilen | Fokus-Graph | – |
| `static SwitchScanEngine.FocusGraph fromPositioned(List<SwitchScanEngine.PositionedTarget> targets, float rowTolerancePx)` | Gruppiert positionierte UI-Widgets anhand ihrer Y-Koordinate in Zeilen und sortiert jede Zeile nach X. | `targets`: positionierte Ziele<br>`rowTolerancePx`: maximaler Y-Abstand derselben Zeile in logischen Pixeln | Matrix-Graph | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<SwitchScanEngine.ScanRow> rows()` | – | – | – | – |

## `SwitchScanEngine.PositionedTarget`

```text
static final record SwitchScanEngine.PositionedTarget
```

Positioniertes UI-Element zum automatischen Aufbau einer Zeilen-Spalten-Matrix.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Ziel-ID |
| `label` | `String` | Anzeigename |
| `x` | `float` | logische X-Position |
| `y` | `float` | logische Y-Position |
| `enabled` | `boolean` | ob aktivierbar |
| `onActivate` | `Runnable` | Callback bei Aktivierung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PositionedTarget(String id, String label, float x, float y, boolean enabled, Runnable onActivate)` | Validiert die ID. | `id`: Ziel-ID<br>`label`: Anzeigename<br>`x`: X-Koordinate<br>`y`: Y-Koordinate<br>`enabled`: aktiviert<br>`onActivate`: Callback | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |
| `Runnable onActivate()` | – | – | – | – |

## `SwitchScanEngine.ScanMode`

```text
static final enum SwitchScanEngine.ScanMode
```

Bedienmodus der Switch-Steuerung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SINGLE_SWITCH_AUTO` | Ein binärer Taster: automatisches Weiterwandern per Timer, Taster löst Auswahl aus. |
| `TWO_SWITCH_STEP_SELECT` | Zwei binäre Taster: Step bewegt den Fokus weiter, Select löst Auswahl aus. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SwitchScanEngine.ScanMode[] values()` | – | – | – | – |
| `static SwitchScanEngine.ScanMode valueOf(String name)` | – | `name` | – | – |

## `SwitchScanEngine.ScanRow`

```text
static final record SwitchScanEngine.ScanRow
```

Eine Zeile fokussierbarer Ziele im Matrix-Graphen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Zeilen-ID |
| `items` | `List<SwitchScanEngine.ScanTarget>` | enthaltene Ziele |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScanRow(String id, List<SwitchScanEngine.ScanTarget> items)` | Kopiert die Ziele unveränderlich. | `id`: Zeilen-ID<br>`items`: Ziele | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `List<SwitchScanEngine.ScanTarget> items()` | – | – | – | – |

## `SwitchScanEngine.ScanStepResult`

```text
static final record SwitchScanEngine.ScanStepResult
```

Momentaufnahme nach einem Update-/Steuerungsschritt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `state` | `SwitchScanEngine.State` | aktueller Zustand |
| `onPauseSlot` | `boolean` | ob der Fokus aktuell auf dem Pause-/Zurück-Slot steht |
| `highlightedRow` | `SwitchScanEngine.ScanRow` | hervorgehobene Zeile oder `null` |
| `highlightedTarget` | `SwitchScanEngine.ScanTarget` | hervorgehobenes Einzelziel oder `null` |
| `activatedTarget` | `SwitchScanEngine.ScanTarget` | in diesem Schritt aktiviertes Ziel oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScanStepResult(SwitchScanEngine.State state, boolean onPauseSlot, SwitchScanEngine.ScanRow highlightedRow, SwitchScanEngine.ScanTarget highlightedTarget, SwitchScanEngine.ScanTarget activatedTarget)` | – | `state`<br>`onPauseSlot`<br>`highlightedRow`<br>`highlightedTarget`<br>`activatedTarget` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SwitchScanEngine.State state()` | – | – | – | – |
| `boolean onPauseSlot()` | – | – | – | – |
| `SwitchScanEngine.ScanRow highlightedRow()` | – | – | – | – |
| `SwitchScanEngine.ScanTarget highlightedTarget()` | – | – | – | – |
| `SwitchScanEngine.ScanTarget activatedTarget()` | – | – | – | – |

## `SwitchScanEngine.ScanStrategy`

```text
static final enum SwitchScanEngine.ScanStrategy
```

Traversierungsstrategie über den fokussierbaren UI-Graphen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | Flaches, zeilenweises Durchlaufen aller aktivierten Ziele. |
| `ROW_COLUMN_MATRIX` | Hierarchisches Zeilen-Spalten-Matrix-Scanning. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SwitchScanEngine.ScanStrategy[] values()` | – | – | – | – |
| `static SwitchScanEngine.ScanStrategy valueOf(String name)` | – | `name` | – | – |

## `SwitchScanEngine.ScanTarget`

```text
static final record SwitchScanEngine.ScanTarget
```

Ein fokussierbares Ziel innerhalb des UI-Graphen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Ziel-ID |
| `label` | `String` | Anzeigename |
| `row` | `int` | Zeilenindex |
| `column` | `int` | Spaltenindex |
| `enabled` | `boolean` | ob das Ziel aktivierbar ist (deaktivierte Ziele werden übersprungen) |
| `onActivate` | `Runnable` | Callback bei Aktivierung (kann `null` sein) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScanTarget(String id, String label, int row, int column, boolean enabled, Runnable onActivate)` | Validiert ID und Indizes. | `id`: Ziel-ID<br>`label`: Anzeigename<br>`row`: Zeile<br>`column`: Spalte<br>`enabled`: aktiviert<br>`onActivate`: Callback | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `int row()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |
| `Runnable onActivate()` | – | – | – | – |

## `SwitchScanEngine.State`

```text
static final enum SwitchScanEngine.State
```

Aktueller Zustand der Scanning-Maschine.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Kein Graph gesetzt oder Loop-Limit auf oberster Ebene erreicht (Ruhezustand). |
| `SCANNING_ROWS` | Auto-/Step-Scan über Zeilen im Matrix-Modus. |
| `SCANNING_ITEMS` | Auto-/Step-Scan über Elemente einer ausgewählten Zeile (bzw. lineare Liste). |
| `PAUSED` | Durch den Pause-Slot pausiert; ein Tastendruck setzt den Scan fort. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SwitchScanEngine.State[] values()` | – | – | – | – |
| `static SwitchScanEngine.State valueOf(String name)` | – | `name` | – | – |

## `SystemGlyphSource`

```text
interface SystemGlyphSource
```

Liefert eine Systemschrift für Glyphen, die keine Projektschrift abdeckt (`#5503`). Die Implementierung liegt in `de.swfdtf.platform` und wird beim Start einmal per `install(SystemGlyphSource)` registriert; `graphics` fragt sie nur ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<Path> fontFor(int codepoint)` | Sucht eine Systemschrift mit sichtbarem Glyph. | `codepoint`: Unicode-Codepoint | Schriftdatei oder leer | – |
| `static void install(SystemGlyphSource source)` | Registriert die prozessweite Quelle. | `source`: Quelle oder `null` zum Entfernen | – | – |
| `static Optional<SystemGlyphSource> installed()` | Liefert die registrierte Quelle. | – | Quelle oder leer | – |

## `SystemGlyphSource.Holder`

```text
static final class SystemGlyphSource.Holder
```

Ablage der registrierten Quelle.

## `TapCadenceCheck`

```text
final class TapCadenceCheck
```

Erkennt maschinell gleichmäßige Tipp-Folgen (`#2597`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isSuspicious(double[] tapMillis)` | Prüft die Abstände zwischen Tipps. | `tapMillis`: Zeitpunkte in Millisekunden, aufsteigend | ob die Standardabweichung der Abstände unter 2 ms liegt; zu kurze Folgen gelten als unauffällig | – |

## `TaskScheduler`

```text
final class TaskScheduler implements AutoCloseable
```

Aufgabenplaner mit Single-Thread-Rückfall (`#5450`). Im Modus `Mode#WORKER_THREADS` laufen Aufgaben auf einem Pool von Worker-Threads. Steht keine echte Nebenläufigkeit zur Verfügung (Browser ohne `SharedArrayBuffer`, siehe `detectMode(boolean, int)`), arbeitet der Planer im Modus `Mode#SINGLE_THREAD_COOPERATIVE`: Aufgaben landen in einer Warteschlange und werden vom Hauptthread in `runFrameSlice()` kooperativ in Zeitscheiben abgearbeitet. Eine Scheibe beginnt einen weiteren Schritt nur, wenn er nach der laufenden Schrittdauer-Schätzung noch ins Frame-Budget passt (der erste Schritt einer Scheibe läuft immer, damit jede Aufgabe vorankommt); lange Aufgaben werden als `SlicedTask` in kleine Schritte zerlegt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SLICE_BUDGET_NANOS` | `long` | `4000000` | Standardbudget einer Zeitscheibe pro Frame (4 ms). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TaskScheduler(TaskScheduler.Mode mode, int workerCount)` | Erzeugt einen Planer mit Standardbudget und `System#nanoTime()`. | `mode`: Ausführungsmodus<br>`workerCount`: Anzahl Worker-Threads (nur `Mode#WORKER_THREADS`, mindestens 1) | – |
| `TaskScheduler(TaskScheduler.Mode mode, int workerCount, long sliceBudgetNanos, LongSupplier clock)` | Erzeugt einen Planer. | `mode`: Ausführungsmodus<br>`workerCount`: Anzahl Worker-Threads (nur `Mode#WORKER_THREADS`, mindestens 1)<br>`sliceBudgetNanos`: Zeitbudget einer kooperativen Scheibe in Nanosekunden (`> 0`)<br>`clock`: monotone Uhr in Nanosekunden | `IllegalArgumentException`: bei ungültigem Budget oder Worker-Anzahl |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TaskScheduler.Mode detectMode(boolean sharedArrayBufferAvailable, int processors)` | Wählt den Modus anhand der Laufzeitumgebung: ohne `SharedArrayBuffer` (Browser ohne Cross-Origin- Isolation) oder mit nur einem Prozessor gibt es keine echten Worker-Threads. | `sharedArrayBufferAvailable`: ob geteilter Speicher zwischen Threads verfügbar ist (Desktop: `true`)<br>`processors`: Anzahl verfügbarer Prozessoren | passender Modus | – |
| `TaskScheduler.Mode mode()` | Liefert den Ausführungsmodus. | – | Modus | – |
| `<T> CompletableFuture<T> submit(Callable<T> task)` | Reicht eine unteilbare Aufgabe ein. | `task`: Aufgabe | Zukunft des Ergebnisses | `IllegalStateException`: nach `close()` |
| `CompletableFuture<Void> submitSliced(TaskScheduler.SlicedTask task)` | Reicht eine in Schritte zerlegte Aufgabe ein. Im Worker-Modus laufen alle Schritte am Stück auf einem Worker. | `task`: Aufgabe | Zukunft, die nach dem letzten Schritt erfüllt wird | `IllegalStateException`: nach `close()` |
| `int runFrameSlice()` | Arbeitet im kooperativen Modus Aufgaben ab, bis das Budget verbraucht oder die Warteschlange leer ist. Muss einmal pro Frame vom Hauptthread aufgerufen werden; im Worker-Modus kehrt die Methode sofort zurück. | – | Anzahl in dieser Scheibe ausgeführter Schritte | – |
| `int pendingTasks()` | Liefert die Anzahl wartender kooperativer Aufgaben. | – | Warteschlangenlänge (im Worker-Modus `0`) | – |
| `long lastSliceNanos()` | Liefert die Dauer der letzten Zeitscheibe. | – | Nanosekunden | – |
| `long maxSliceNanos()` | Liefert die längste bisher gemessene Zeitscheibe. | – | Nanosekunden | – |
| `void close()` | Beendet die Worker und bricht wartende kooperative Aufgaben ab. | – | – | – |

## `TaskScheduler.Mode`

```text
static final enum TaskScheduler.Mode
```

Ausführungsmodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WORKER_THREADS` | Aufgaben laufen parallel auf Worker-Threads. |
| `SINGLE_THREAD_COOPERATIVE` | Aufgaben laufen kooperativ in Zeitscheiben auf dem Hauptthread. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TaskScheduler.Mode[] values()` | – | – | – | – |
| `static TaskScheduler.Mode valueOf(String name)` | – | `name` | – | – |

## `TaskScheduler.SlicedTask`

```text
static interface TaskScheduler.SlicedTask
```

In Schritte zerlegbare Aufgabe für kooperatives Scheduling.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean step()` | Führt den nächsten kurzen Arbeitsschritt aus. | – | `true`, wenn die Aufgabe vollständig erledigt ist | `Exception`: bei Fehlern; die Aufgabe gilt dann als gescheitert |

## `TextureBudgetPolicy`

```text
final class TextureBudgetPolicy
```

Texturbudget-Richtlinie (`#5483`): Wählt pro Textur die Mip-Stufe, damit die größere Kantenlänge das Geräte-Limit nicht überschreitet. Verkleinerungen werden protokolliert (`downscaledAssets()`). Die Richtlinie lädt keine Pixel; sie berechnet nur Zielgrößen. Der Aufrufer wendet die Mip-Stufe beim Laden an.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextureBudgetPolicy(int maxDimension)` | Erzeugt eine Richtlinie für ein Geräte-Limit. | `maxDimension`: größte zulässige Kantenlänge in Pixeln, mindestens `1` | `IllegalArgumentException`: wenn `maxDimension` kleiner als `1` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextureBudgetPolicy.Decision plan(String assetId, int width, int height)` | Berechnet die Zielgröße einer Textur und protokolliert Verkleinerungen. | `assetId`: Asset-Kennung für das Protokoll<br>`width`: Quellbreite in Pixeln, mindestens `1`<br>`height`: Quellhöhe in Pixeln, mindestens `1` | Entscheidung mit Zielgröße und Mip-Stufe | `IllegalArgumentException`: bei Größen unterhalb von `1` |
| `List<TextureBudgetPolicy.Decision> downscaledAssets()` | Liefert alle bisher verkleinerten Assets in Aufrufreihenfolge. | – | unveränderliche Protokollliste | – |

## `TextureBudgetPolicy.Decision`

```text
static final record TextureBudgetPolicy.Decision
```

Ergebnis einer Budgetprüfung für eine Textur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetId` | `String` | Asset-Kennung |
| `sourceWidth` | `int` | Quellbreite |
| `sourceHeight` | `int` | Quellhöhe |
| `targetWidth` | `int` | Zielbreite nach Mip-Auswahl |
| `targetHeight` | `int` | Zielhöhe nach Mip-Auswahl |
| `mipSkip` | `int` | Anzahl übersprungener Mip-Stufen, `0` wenn unverändert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Decision(String assetId, int sourceWidth, int sourceHeight, int targetWidth, int targetHeight, int mipSkip)` | – | `assetId`<br>`sourceWidth`<br>`sourceHeight`<br>`targetWidth`<br>`targetHeight`<br>`mipSkip` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean downscaled()` | Gibt an, ob die Textur verkleinert wurde. | – | `true` bei `mipSkip > 0` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String assetId()` | – | – | – | – |
| `int sourceWidth()` | – | – | – | – |
| `int sourceHeight()` | – | – | – | – |
| `int targetWidth()` | – | – | – | – |
| `int targetHeight()` | – | – | – | – |
| `int mipSkip()` | – | – | – | – |
