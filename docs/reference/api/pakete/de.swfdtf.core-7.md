# `de.swfdtf.core`: SwitchScanEngine.Config.Builder bis ZoomAnchor

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `ThreadAffinity`

```text
final class ThreadAffinity
```

Thread-Affinität und Core-Pinning-Hints für Audio- und Render-Worker (`#3444`). Java 21 stellt die FFM-API (`java.lang.foreign`) nur als Preview bereit; die native Anbindung läuft daher über LWJGLs dynamische Aufrufschicht (`JNI`, `APIUtil#apiCreateLibrary(String)`), also ohne zusätzliche Bibliothek. Je Plattform: • macOS: `pthread_set_qos_class_self_np(QOS_CLASS_USER_INTERACTIVE)` aus `libSystem`. macOS erlaubt kein hartes Pinning (Apple Silicon verwirft `THREAD_AFFINITY_POLICY`); die QoS-Klasse steuert den Thread aber bevorzugt auf Performance-Cores → `Status#APPLIED_QOS_HINT`. • Linux: `sched_setaffinity(0, …)` aus `libc.so.6` mit der Maske der Kerne höchster Maximalfrequenz (`/sys/devices/system/cpu/cpu*`/`cpufreq/cpuinfo_max_freq`) → P-Cores auf Hybrid-CPUs; ohne Frequenzangaben alle Kerne → `Status#APPLIED_AFFINITY`. • Windows: `SetThreadAffinityMask(GetCurrentThread(), mask)` aus `kernel32`. Die Maske umfasst die ersten `min(64, n)` logischen Prozessoren der Prozessorgruppe (eine Erkennung der Effizienzklasse über CPU-Sets ist nicht implementiert) → `Status#APPLIED_AFFINITY`. Fallback-Vertrag: `pinCurrentThread(WorkerRole)` wirft nie eine Exception. Ist die native Funktion nicht erreichbar oder schlägt der Aufruf fehl, liefert das `Result` einen der dokumentierten Fallback-Status `Status#NATIVE_UNAVAILABLE`, `Status#CALL_FAILED`, `Status#UNSUPPORTED_PLATFORM` oder `Status#DISABLED`; der Thread läuft dann unverändert weiter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DISABLE_PROPERTY` | `String` | `"kagayaki.affinity"` | System-Property, mit `false` lassen sich alle nativen Aufrufe abschalten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ThreadAffinity()` | Erzeugt eine Instanz für die laufende Plattform. | – | – |
| `ThreadAffinity(ThreadAffinity.OsFamily platform)` | Erzeugt eine Instanz für einen explizit gewählten Plattformpfad (Tests aller drei Zielplattformen). | `platform`: Plattformpfad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ThreadAffinity.OsFamily platform()` | Liefert den gewählten Plattformpfad. | – | Plattform | – |
| `ThreadAffinity.Result pinCurrentThread(ThreadAffinity.WorkerRole role)` | Ordnet den aufrufenden Thread den Performance-Cores zu. Wirft nie eine Exception. | `role`: Rolle des Threads | Ergebnis mit Status | – |
| `ThreadFactory threadFactory(ThreadAffinity.WorkerRole role, String namePrefix, Consumer<ThreadAffinity.Result> onPinned)` | Erzeugt eine `ThreadFactory`, deren Threads sich beim Start selbst pinnen. | `role`: Rolle der Threads<br>`namePrefix`: Präfix des Threadnamens<br>`onPinned`: Empfänger des Pinning-Ergebnisses je Thread (z. B. Logger), darf `null` sein | ThreadFactory für Daemon-Threads | – |

## `ThreadAffinity.OsFamily`

```text
static final enum ThreadAffinity.OsFamily
```

Betriebssystemfamilie, für die ein Pfad gewählt wird.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS (Darwin). |
| `LINUX` | Linux (glibc). |
| `WINDOWS` | Windows. |
| `OTHER` | Jede andere Plattform – immer `Status#UNSUPPORTED_PLATFORM`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ThreadAffinity.OsFamily[] values()` | – | – | – | – |
| `static ThreadAffinity.OsFamily valueOf(String name)` | – | `name` | – | – |
| `static ThreadAffinity.OsFamily current()` | Ermittelt die Familie der laufenden JVM. | – | erkannte Familie | – |
| `static ThreadAffinity.OsFamily fromOsName(String osName)` | Ordnet einen `os.name`-Wert einer Familie zu. | `osName`: Wert von `os.name` | Familie | – |

## `ThreadAffinity.Result`

```text
static final record ThreadAffinity.Result
```

Ergebnis eines Pinning-Versuchs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `platform` | `ThreadAffinity.OsFamily` | Plattformpfad, der verwendet wurde |
| `role` | `ThreadAffinity.WorkerRole` | Worker-Rolle |
| `status` | `ThreadAffinity.Status` | Ergebnisstatus |
| `detail` | `String` | lesbare Begründung (Symbol, Fehlercode, Kernliste) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(ThreadAffinity.OsFamily platform, ThreadAffinity.WorkerRole role, ThreadAffinity.Status status, String detail)` | Kanonischer Konstruktor mit Nullprüfung. | `platform`: Plattformpfad<br>`role`: Rolle<br>`status`: Status<br>`detail`: Begründung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean applied()` | Gibt an, ob die Zuordnung wirksam ist. | – | `true`, wenn `Status#applied()` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ThreadAffinity.OsFamily platform()` | – | – | – | – |
| `ThreadAffinity.WorkerRole role()` | – | – | – | – |
| `ThreadAffinity.Status status()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `ThreadAffinity.Status`

```text
static final enum ThreadAffinity.Status
```

Ergebnisstatus eines Pinning-Versuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `APPLIED_AFFINITY` | Harte Affinitätsmaske gesetzt (Linux, Windows). |
| `APPLIED_QOS_HINT` | QoS-Hint gesetzt, der Scheduler bevorzugt Performance-Cores (macOS). |
| `NATIVE_UNAVAILABLE` | Fallback: Bibliothek oder Symbol auf dieser Plattform nicht ladbar; Thread bleibt unverändert. |
| `CALL_FAILED` | Fallback: nativer Aufruf lieferte einen Fehlercode (z. B. Container-Beschränkung); Thread unverändert. |
| `UNSUPPORTED_PLATFORM` | Fallback: Betriebssystem ohne Implementierung; Thread unverändert. |
| `DISABLED` | Fallback: per `{@value #DISABLE_PROPERTY}``=false` abgeschaltet; Thread unverändert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ThreadAffinity.Status[] values()` | – | – | – | – |
| `static ThreadAffinity.Status valueOf(String name)` | – | `name` | – | – |
| `boolean applied()` | Gibt an, ob der Status eine wirksame Zuordnung bedeutet. | – | `true` für `APPLIED_AFFINITY` und `APPLIED_QOS_HINT` | – |

## `ThreadAffinity.WorkerRole`

```text
static final enum ThreadAffinity.WorkerRole
```

Rolle des Worker-Threads; Audio und Render werden auf Performance-Cores gelenkt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUDIO` | Audio-Mixer-/Callback-Thread. |
| `RENDER` | Render-/Command-Submit-Thread. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ThreadAffinity.WorkerRole[] values()` | – | – | – | – |
| `static ThreadAffinity.WorkerRole valueOf(String name)` | – | `name` | – | – |

## `TickClock`

```text
final class TickClock
```

Netzwerk-Tick-Synchronisation zwischen Client und Server (`#5039`). Schätzung: Jede Ping-Antwort liefert (`clientSend`, `clientReceive`, `serverTick`). Der Server-Tick zum Empfangszeitpunkt wird als `serverTick + RTT/2` geschätzt und als Offset gegenüber der lokalen Uhr (`serverTick − localNanos / tickNanos`) gespeichert. Aus einem Fenster der letzten `{@value #WINDOW}` Proben zählt die mit der kleinsten RTT (geringste Warteschlangen-/Jitter-Verfälschung, NTP-Prinzip); dieser Wert wird zusätzlich exponentiell geglättet. Regelung: Der Client-Tick soll dem geschätzten Server-Tick um `leadTicks` voraus sein (Eingabe- Puffer auf dem Server). Statt den Tick zu setzen, wird nur die lokale Simulationsrate innerhalb `±maxRateAdjust` angepasst (P-Regler, `1 %` je Tick Fehler) – es gibt also keine harten Sprünge. Nur bei der ersten Probe wird der Tick initial gesetzt und bei einem Fehler über `resyncThresholdTicks` (z. B. nach einem langen Hänger) neu synchronisiert; das zählt `resyncCount()`. Nicht thread-sicher; gehört dem Simulations-Thread des Clients.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WINDOW` | `int` | `32` | Größe des Min-RTT-Fensters. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TickClock(double tickRateHz, double leadTicks)` | Erzeugt eine Uhr mit 2 % maximaler Ratenanpassung und Resync-Schwelle 30 Ticks. | `tickRateHz`: Server-Tickrate (&gt; 0)<br>`leadTicks`: gewünschter Vorlauf vor dem Server-Tick (Eingabepuffer, ≥ 0) | – |
| `TickClock(double tickRateHz, double leadTicks, double maxRateAdjust, double resyncThresholdTicks)` | Erzeugt eine Uhr. | `tickRateHz`: Server-Tickrate (&gt; 0)<br>`leadTicks`: gewünschter Vorlauf (≥ 0)<br>`maxRateAdjust`: maximale relative Ratenänderung, z. B. `0.02` (0 &lt; x &lt; 0,5)<br>`resyncThresholdTicks`: Fehler, ab dem hart neu synchronisiert wird (&gt; 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onServerSample(long clientSendNanos, long clientReceiveNanos, double serverTickAtReply)` | Verarbeitet eine Ping-Antwort des Servers. | `clientSendNanos`: lokale Uhrzeit beim Senden des Pings<br>`clientReceiveNanos`: lokale Uhrzeit beim Empfang der Antwort<br>`serverTickAtReply`: (gebrochener) Server-Tick beim Beantworten | – | – |
| `double advance(long nowNanos)` | Schreitet die Uhr bis zur lokalen Zeit `nowNanos` fort (einmal je Frame aufrufen). | `nowNanos`: lokale monotone Uhrzeit | aktueller (gebrochener) Client-Tick | – |
| `long consumeTicks()` | Liefert die Anzahl ganzer Ticks, die seit dem letzten Aufruf zu simulieren sind. Der erste Aufruf legt nur die Basis fest und liefert `0`. | – | zu simulierende Ticks (≥ 0) | – |
| `double currentTick()` | Aktueller gebrochener Client-Tick. | – | Tick | – |
| `double estimatedServerTick(long nowNanos)` | Geschätzter Server-Tick zur lokalen Zeit `nowNanos`. | `nowNanos`: lokale Uhrzeit | geschätzter Server-Tick | – |
| `double rateScale()` | Aktueller Ratenfaktor (1 = nominal). | – | Ratenfaktor in `[1 − maxRateAdjust, 1 + maxRateAdjust]` | – |
| `double maxRateAdjust()` | Maximale relative Ratenänderung. | – | z. B. `0.02` | – |
| `double leadTicks()` | Gewünschter Vorlauf. | – | Ticks | – |
| `boolean synced()` | Gibt an, ob mindestens eine Server-Probe verarbeitet wurde. | – | synchronisiert | – |
| `int resyncCount()` | Anzahl harter Neu-Synchronisationen nach der Erstsynchronisation. | – | Anzahl | – |

## `TimelineJumpCoordinator`

```text
final class TimelineJumpCoordinator
```

Atomarer Koordinator für DAG-Astwechsel zur Laufzeit (`#2234`). Synchronisiert bei einem Sprung quer durch den Save-Baum alle Teilnehmer (Skript-Program-Counter, `SceneController`-Layer, Audio-Busse, `StateStore`) per Zwei-Phasen-Commit: • `JumpParticipant#prepare(String)` baut den Zielzustand vollständig vor, ohne sichtbaren Zustand zu verändern; scheitert ein Teilnehmer, werden alle bereits vorbereiteten per `JumpParticipant#abort()` verworfen und der alte Ast bleibt unverändert. • `JumpParticipant#commit()` setzt die vorbereiteten Zustände unter der Schreibsperre ein. Render- und Audio-Leser greifen über `readConsistent(Supplier)` unter der Lesesperre zu und sehen dadurch nie einen Mischzustand aus altem und neuem Ast (keine Alt-Sprite-Artefakte). Audio-Teilnehmer sollen Buswechsel als kurze Rampen statt harter Schnitte einsetzen (keine Knackser).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineJumpCoordinator(List<TimelineJumpCoordinator.JumpParticipant> participants, String initialNode)` | Erzeugt den Koordinator. | `participants`: Teilnehmer in Commit-Reihenfolge<br>`initialNode`: aktueller Knoten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TimelineJumpCoordinator.JumpReport jump(String targetNode)` | Springt atomar auf einen anderen Knoten des Save-Baums. | `targetNode`: Ziel-Knoten | Sprungbericht | `IllegalStateException`: wenn ein Teilnehmer die Vorbereitung ablehnt (Zustand unverändert) |
| `<R> R readConsistent(Supplier<R> reader)` | Liest einen konsistenten Zustand (z. B. Render-Frame-Aufbau) unter der Lesesperre. | `reader`: Lesefunktion | Ergebnis des Lesers | – |
| `String currentNode()` | Liefert den aktuellen Knoten. | – | Knoten-ID | – |
| `long epoch()` | Liefert die Anzahl erfolgter Sprünge. | – | Epoche | – |

## `TimelineJumpCoordinator.JumpParticipant`

```text
static interface TimelineJumpCoordinator.JumpParticipant
```

Teilnehmer eines atomaren Astwechsels.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name für Diagnose. | – | Teilnehmername | – |
| `void prepare(String targetNode)` | Bereitet den Zielzustand vor, ohne sichtbaren Zustand zu ändern. | `targetNode`: Ziel-Knoten im Save-Baum | – | `Exception`: wenn der Ziel-Knoten für diesen Teilnehmer nicht herstellbar ist |
| `void commit()` | Setzt den vorbereiteten Zustand ein; darf nicht scheitern. | – | – | – |
| `void abort()` | Verwirft einen vorbereiteten Zustand. | – | – | – |

## `TimelineJumpCoordinator.JumpReport`

```text
static final record TimelineJumpCoordinator.JumpReport
```

Ergebnis eines Sprungs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fromNode` | `String` | vorheriger Knoten |
| `toNode` | `String` | Ziel-Knoten |
| `prepareNanos` | `long` | Dauer der Vorbereitungsphase |
| `commitNanos` | `long` | Dauer der Commit-Phase (Schreibsperre gehalten) |
| `epoch` | `long` | Sprung-Epoche nach dem Commit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JumpReport(String fromNode, String toNode, long prepareNanos, long commitNanos, long epoch)` | – | `fromNode`<br>`toNode`<br>`prepareNanos`<br>`commitNanos`<br>`epoch` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long totalNanos()` | Gesamtdauer des Sprungs. | – | Nanosekunden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String fromNode()` | – | – | – | – |
| `String toNode()` | – | – | – | – |
| `long prepareNanos()` | – | – | – | – |
| `long commitNanos()` | – | – | – | – |
| `long epoch()` | – | – | – | – |

## `TimeTravelSnapshotRing`

```text
final class TimeTravelSnapshotRing
```

Kagayaki-Time-Travel-Ringpuffer (`#1225`): zeichnet pro ausgeführtem AST-Statement ein strukturelles Delta der Zustandsvariablen, des Callstacks und des Bühnen-Transformationszustands auf und erlaubt deterministisches Rückwärts- und Vorwärtsschreiten. Gespeichert wird nur der aktuelle Zustand plus ein Ring aus Deltas (Copy-on-Write: unveränderte Einträge und unveränderliche Werte werden nie kopiert). Ein Delta enthält ausschließlich tatsächlich geänderte Einträge (Schreibvorgänge mit gleichem Wert entfallen, Mehrfachschreibungen eines Schlüssels innerhalb eines Statements werden auf alten/neuen Wert reduziert) sowie die gepoppten bzw. gepushten Callstack-Frames. Rückwärts wird das inverse Delta angewendet, vorwärts das Delta selbst. Ist der Ring voll, fällt das älteste Delta heraus; ein neues Statement nach Rückwärtsschritten verwirft die „Zukunft“. Variablenwerte müssen unveränderlich sein (Strings, Boxed-Primitive, Records …). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimeTravelSnapshotRing(int capacity)` | Erzeugt einen leeren Ringpuffer. | `capacity`: maximale Zahl aufbewahrter Deltas (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long recordStep(String statementId, Consumer<TimeTravelSnapshotRing.StepMutator> mutation)` | Führt ein Statement aus und zeichnet dessen Delta auf. Liegt der Cursor nach Rückwärtsschritten nicht am Ende, werden alle späteren Deltas verworfen. | `statementId`: Kennung des Statements (z. B. Datei:Zeile)<br>`mutation`: Zustandsänderung | neue Schrittnummer | – |
| `boolean stepBack()` | Schreitet einen Schritt zurück (inverses Delta). | – | `false`, falls kein älteres Delta mehr im Ring liegt | – |
| `boolean stepForward()` | Schreitet einen Schritt vorwärts (Delta erneut anwenden). | – | `false`, falls der Cursor am Ende steht | – |
| `long position()` | Liefert die aktuelle Schrittnummer. | – | Schritt | – |
| `int retainedSteps()` | Liefert die Zahl der aufbewahrten Deltas. | – | Deltas im Ring | – |
| `int stepsBackAvailable()` | Liefert die Zahl möglicher Rückwärtsschritte ab der aktuellen Position. | – | Rückwärtsschritte | – |
| `String currentStatement()` | Liefert die Statement-Kennung des zuletzt angewendeten Deltas. | – | Kennung oder `null` am Anfang des Rings | – |
| `TimeTravelSnapshotRing.Snapshot snapshot()` | Erzeugt einen unveränderlichen Vollzustand der aktuellen Position. | – | Snapshot | – |
| `long stateHash()` | Deterministischer Hash des aktuellen Zustands (ohne Kopie). | – | Hash | – |
| `long estimatedRetainedBytes()` | Schätzt den vom Ring gehaltenen Heap (Deltas inkl. Arrays, ohne geteilte Werte) in Byte. | – | geschätzte Bytes | – |

## `TimeTravelSnapshotRing.CallFrame`

```text
static final record TimeTravelSnapshotRing.CallFrame
```

Ein Callstack-Frame (z. B. `call`-Ziel und Rücksprung-Statement).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Label bzw. Block |
| `statementIndex` | `int` | Statement-Index innerhalb des Labels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CallFrame(String label, int statementIndex)` | – | `label`<br>`statementIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `int statementIndex()` | – | – | – | – |

## `TimeTravelSnapshotRing.Snapshot`

```text
static final record TimeTravelSnapshotRing.Snapshot
```

Unveränderlicher Vollzustand an einer Zeitposition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `step` | `long` | Schrittnummer |
| `variables` | `Map<String, Object>` | Variablen (sortiert) |
| `callStack` | `List<TimeTravelSnapshotRing.CallFrame>` | Callstack (unterstes Element zuerst) |
| `stage` | `Map<String, TimeTravelSnapshotRing.StageTransform>` | Bühnentransformationen (sortiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(long step, Map<String, Object> variables, List<TimeTravelSnapshotRing.CallFrame> callStack, Map<String, TimeTravelSnapshotRing.StageTransform> stage)` | – | `step`<br>`variables`<br>`callStack`<br>`stage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long stateHash()` | Deterministischer 64-Bit-Hash des Zustands (ohne Schrittnummer). | – | Hash | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long step()` | – | – | – | – |
| `Map<String, Object> variables()` | – | – | – | – |
| `List<TimeTravelSnapshotRing.CallFrame> callStack()` | – | – | – | – |
| `Map<String, TimeTravelSnapshotRing.StageTransform> stage()` | – | – | – | – |

## `TimeTravelSnapshotRing.StageTransform`

```text
static final record TimeTravelSnapshotRing.StageTransform
```

Transformationszustand eines Bühnenknotens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Position X |
| `y` | `float` | Position Y |
| `scaleX` | `float` | Skalierung X |
| `scaleY` | `float` | Skalierung Y |
| `rotation` | `float` | Rotation in Grad |
| `alpha` | `float` | Deckkraft |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StageTransform(float x, float y, float scaleX, float scaleY, float rotation, float alpha)` | – | `x`<br>`y`<br>`scaleX`<br>`scaleY`<br>`rotation`<br>`alpha` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float scaleX()` | – | – | – | – |
| `float scaleY()` | – | – | – | – |
| `float rotation()` | – | – | – | – |
| `float alpha()` | – | – | – | – |

## `TimeTravelSnapshotRing.StepMutator`

```text
static interface TimeTravelSnapshotRing.StepMutator
```

Schnittstelle, über die ein Statement den Zustand während `recordStep` verändert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String name, Object value)` | Setzt eine Variable. | `name`: Name<br>`value`: unveränderlicher Wert (`null` entfernt) | – | – |
| `Object get(String name)` | Liest eine Variable im aktuellen Zwischenzustand. | `name`: Name | Wert oder `null` | – |
| `void pushFrame(TimeTravelSnapshotRing.CallFrame frame)` | Legt einen Frame auf den Callstack. | `frame`: Frame | – | – |
| `TimeTravelSnapshotRing.CallFrame popFrame()` | Entfernt den obersten Frame. | – | entfernter Frame | `IllegalStateException`: bei leerem Callstack |
| `void setTransform(String nodeId, TimeTravelSnapshotRing.StageTransform transform)` | Setzt die Transformation eines Bühnenknotens. | `nodeId`: Knoten-ID<br>`transform`: Transformation (`null` entfernt den Knoten) | – | – |

## `TouchGestureRecognizer`

```text
final class TouchGestureRecognizer
```

Multi-Touch-Gestenerkennung für `PointerFrameStream`-Daten mit konfigurierbaren Hysterese-Schwellen (`#2436`). Erkennt Pinch-Zoom-Faktor (`PinchEvent`), Zwei-Finger-Rotation in Radiant (`RotationEvent`), Drei-Finger-Swipe (`ThreeFingerSwipeEvent`) sowie Long-Press-Drag (`LongPressDragEvent`). Die Eingaben werden paketunabhängig über `TouchFrame` entgegengenommen; `platform.PointerFrameStream` liefert entsprechende Konvertierungs- und Drain-Methoden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TouchGestureRecognizer()` | Erzeugt einen Gestenerkenner mit Standard-Hysterese. | – | – |
| `TouchGestureRecognizer(TouchGestureRecognizer.Config config)` | Erzeugt einen Gestenerkenner mit eigener Konfiguration. | `config`: Schwellwerte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TouchGestureRecognizer.Config config()` | Aktuelle Konfiguration. | – | Konfiguration | – |
| `int activeContactCount()` | Anzahl derzeit verfolgter Touch-Kontakte. | – | Kontaktzahl | – |
| `void reset()` | Setzt sämtliche aktiven Kontakte und laufenden Gestenzustände zurück. | – | – | – |
| `List<TouchGestureRecognizer.GestureEvent> process(TouchGestureRecognizer.TouchFrame frame)` | Verarbeitet ein komplettes `TouchFrame` und liefert alle ausgelösten Gestenereignisse. | `frame`: Eingabe-Frame | Liste erkannter Gestenereignisse in chronologischer Reihenfolge | – |
| `List<TouchGestureRecognizer.GestureEvent> poll(long timestampNanos)` | Prüft zeitbasierte Gesten (Long-Press) auch ohne neue Pointer-Events. | `timestampNanos`: aktueller Zeitstempel in Nanosekunden | neu ausgelöste Gestenereignisse | – |

## `TouchGestureRecognizer.Config`

```text
static final record TouchGestureRecognizer.Config
```

Konfigurierbare Hysterese- und Erkennungsschwellen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pinchStartThresholdPx` | `float` | Abstandsänderung (px) bis zum Auslösen von Pinch |
| `pinchContinueThresholdPx` | `float` | weitere Abstandsänderung (px) für `UPDATE`-Meldungen |
| `rotationStartThresholdRad` | `float` | Winkeländerung (rad) bis zum Auslösen von Rotation |
| `rotationContinueThresholdRad` | `float` | weitere Winkeländerung (rad) für `UPDATE`-Meldungen |
| `threeFingerSwipeThresholdPx` | `float` | Schwerpunktverschiebung (px) bis zum Auslösen des 3-Finger-Swipes |
| `threeFingerCoherenceCos` | `float` | minimaler Kosinus zwischen Fingerbewegung und Schwerpunktbewegung |
| `longPressDurationNanos` | `long` | Haltedauer bis Long-Press-Beginn in Nanosekunden |
| `longPressMoveSlopPx` | `float` | maximal erlaubter Bewegungsradius vor Ablauf der Long-Press-Dauer |
| `minPinchSpanPx` | `float` | minimaler Ausgangsabstand (px) zwischen zwei Fingern für Pinch |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(float pinchStartThresholdPx, float pinchContinueThresholdPx, float rotationStartThresholdRad, float rotationContinueThresholdRad, float threeFingerSwipeThresholdPx, float threeFingerCoherenceCos, long longPressDurationNanos, float longPressMoveSlopPx, float minPinchSpanPx)` | Validiert alle Schwellwerte. | `pinchStartThresholdPx`: Pinch-Startschwelle<br>`pinchContinueThresholdPx`: Pinch-Folgeschwelle<br>`rotationStartThresholdRad`: Rotations-Startschwelle<br>`rotationContinueThresholdRad`: Rotations-Folgeschwelle<br>`threeFingerSwipeThresholdPx`: 3-Finger-Swipe-Schwelle<br>`threeFingerCoherenceCos`: Kohärenz-Kosinus in `[-1, 1]`<br>`longPressDurationNanos`: Long-Press-Dauer<br>`longPressMoveSlopPx`: Long-Press-Bewegungstoleranz<br>`minPinchSpanPx`: minimaler Ausgangsabstand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TouchGestureRecognizer.Config defaults()` | Standardkonfiguration mit ausgewogener Hysterese gegen versehentliche Quertrigger. | – | Standardkonfiguration | – |
| `static TouchGestureRecognizer.Config.Builder builder()` | Startet einen Builder mit Standardwerten. | – | Builder | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float pinchStartThresholdPx()` | – | – | – | – |
| `float pinchContinueThresholdPx()` | – | – | – | – |
| `float rotationStartThresholdRad()` | – | – | – | – |
| `float rotationContinueThresholdRad()` | – | – | – | – |
| `float threeFingerSwipeThresholdPx()` | – | – | – | – |
| `float threeFingerCoherenceCos()` | – | – | – | – |
| `long longPressDurationNanos()` | – | – | – | – |
| `float longPressMoveSlopPx()` | – | – | – | – |
| `float minPinchSpanPx()` | – | – | – | – |

## `TouchGestureRecognizer.Config.Builder`

```text
static final class TouchGestureRecognizer.Config.Builder
```

Fluent-Builder für `Config`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TouchGestureRecognizer.Config.Builder pinchStartThresholdPx(float value)` | Setzt die Pinch-Startschwelle in Pixeln. | `value`: Schwelle in px | dieser Builder | – |
| `TouchGestureRecognizer.Config.Builder pinchContinueThresholdPx(float value)` | Setzt die Pinch-Folgeschwelle in Pixeln. | `value`: Schwelle in px | dieser Builder | – |
| `TouchGestureRecognizer.Config.Builder rotationStartThresholdRad(float value)` | Setzt die Rotations-Startschwelle in Radiant. | `value`: Schwelle in rad | dieser Builder | – |
| `TouchGestureRecognizer.Config.Builder rotationContinueThresholdRad(float value)` | Setzt die Rotations-Folgeschwelle in Radiant. | `value`: Schwelle in rad | dieser Builder | – |
| `TouchGestureRecognizer.Config.Builder threeFingerSwipeThresholdPx(float value)` | Setzt die Schwelle für Drei-Finger-Swipes in Pixeln. | `value`: Schwelle in px | dieser Builder | – |
| `TouchGestureRecognizer.Config.Builder threeFingerCoherenceCos(float value)` | Setzt den minimalen Richtungskosinus für kohärente Drei-Finger-Swipes. | `value`: Kosinus in `[-1, 1]` | dieser Builder | – |
| `TouchGestureRecognizer.Config.Builder longPressDurationNanos(long value)` | Setzt die Long-Press-Haltedauer in Nanosekunden. | `value`: Dauer in ns | dieser Builder | – |
| `TouchGestureRecognizer.Config.Builder longPressMoveSlopPx(float value)` | Setzt die zulässige Bewegung während des Long-Press-Wartens. | `value`: Toleranz in px | dieser Builder | – |
| `TouchGestureRecognizer.Config.Builder minPinchSpanPx(float value)` | Setzt den minimalen Startabstand für Pinch-Gesten. | `value`: Abstand in px | dieser Builder | – |
| `TouchGestureRecognizer.Config build()` | Erzeugt die unveränderliche Konfiguration. | – | Konfiguration | – |

## `TouchGestureRecognizer.GestureEvent`

```text
static sealed interface TouchGestureRecognizer.GestureEvent
```

Gemeinsamer Vertrag aller erkannten Multi-Touch-Gesten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TouchGestureRecognizer.GesturePhase phase()` | Phase der Geste. | – | Gestenphase | – |
| `long timestampNanos()` | Zeitstempel der Erkennung in Nanosekunden. | – | Zeitstempel | – |

## `TouchGestureRecognizer.GesturePhase`

```text
static final enum TouchGestureRecognizer.GesturePhase
```

Lebenszyklusphase einer erkannten Geste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BEGIN` | Geste wurde erstmals ausgelöst. |
| `UPDATE` | Geste wird fortgeführt. |
| `END` | Geste wurde regulär beendet. |
| `CANCEL` | Geste wurde abgebrochen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TouchGestureRecognizer.GesturePhase[] values()` | – | – | – | – |
| `static TouchGestureRecognizer.GesturePhase valueOf(String name)` | – | `name` | – | – |

## `TouchGestureRecognizer.LongPressDragEvent`

```text
static final record TouchGestureRecognizer.LongPressDragEvent implements TouchGestureRecognizer.GestureEvent
```

Ein-Finger-Long-Press-Drag-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phase` | `TouchGestureRecognizer.GesturePhase` | Gestenphase |
| `pointerId` | `long` | Pointer-ID des Fingers |
| `startX` | `float` | Start-X beim Aufsetzen |
| `startY` | `float` | Start-Y beim Aufsetzen |
| `currentX` | `float` | aktuelle X-Position |
| `currentY` | `float` | aktuelle Y-Position |
| `deltaX` | `float` | Verschiebung X seit der letzten Meldung |
| `deltaY` | `float` | Verschiebung Y seit der letzten Meldung |
| `holdDurationNanos` | `long` | Haltedauer seit Aufsetzen in Nanosekunden |
| `timestampNanos` | `long` | Zeitstempel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LongPressDragEvent(TouchGestureRecognizer.GesturePhase phase, long pointerId, float startX, float startY, float currentX, float currentY, float deltaX, float deltaY, long holdDurationNanos, long timestampNanos)` | – | `phase`<br>`pointerId`<br>`startX`<br>`startY`<br>`currentX`<br>`currentY`<br>`deltaX`<br>`deltaY`<br>`holdDurationNanos`<br>`timestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TouchGestureRecognizer.GesturePhase phase()` | – | – | – | – |
| `long pointerId()` | – | – | – | – |
| `float startX()` | – | – | – | – |
| `float startY()` | – | – | – | – |
| `float currentX()` | – | – | – | – |
| `float currentY()` | – | – | – | – |
| `float deltaX()` | – | – | – | – |
| `float deltaY()` | – | – | – | – |
| `long holdDurationNanos()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `TouchGestureRecognizer.PinchEvent`

```text
static final record TouchGestureRecognizer.PinchEvent implements TouchGestureRecognizer.GestureEvent
```

Zwei-Finger-Pinch-Zoom-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phase` | `TouchGestureRecognizer.GesturePhase` | Gestenphase |
| `scale` | `float` | aktueller Zoomfaktor relativ zur Startdistanz (`distancePx / initialDistancePx`) |
| `deltaScale` | `float` | Veränderung des Zoomfaktors seit der letzten Meldung |
| `focusX` | `float` | Mittelpunkt X zwischen den beiden Fingern |
| `focusY` | `float` | Mittelpunkt Y zwischen den beiden Fingern |
| `distancePx` | `float` | aktueller Fingerabstand in Pixeln |
| `timestampNanos` | `long` | Zeitstempel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PinchEvent(TouchGestureRecognizer.GesturePhase phase, float scale, float deltaScale, float focusX, float focusY, float distancePx, long timestampNanos)` | – | `phase`<br>`scale`<br>`deltaScale`<br>`focusX`<br>`focusY`<br>`distancePx`<br>`timestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TouchGestureRecognizer.GesturePhase phase()` | – | – | – | – |
| `float scale()` | – | – | – | – |
| `float deltaScale()` | – | – | – | – |
| `float focusX()` | – | – | – | – |
| `float focusY()` | – | – | – | – |
| `float distancePx()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `TouchGestureRecognizer.PointerPhase`

```text
static final enum TouchGestureRecognizer.PointerPhase
```

Phase eines eingehenden Touch-Kontakts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DOWN` | Kontakt beginnt. |
| `MOVE` | Kontakt bewegt sich. |
| `UP` | Kontakt endet regulär. |
| `CANCEL` | Kontakt wurde abgebrochen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TouchGestureRecognizer.PointerPhase[] values()` | – | – | – | – |
| `static TouchGestureRecognizer.PointerPhase valueOf(String name)` | – | `name` | – | – |

## `TouchGestureRecognizer.RotationEvent`

```text
static final record TouchGestureRecognizer.RotationEvent implements TouchGestureRecognizer.GestureEvent
```

Zwei-Finger-Rotationsereignis in Radiant.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phase` | `TouchGestureRecognizer.GesturePhase` | Gestenphase |
| `angleRad` | `float` | kumulierter Drehwinkel in Radiant seit Gestenstart |
| `deltaAngleRad` | `float` | Winkeländerung seit der letzten Meldung in Radiant |
| `focusX` | `float` | Mittelpunkt X |
| `focusY` | `float` | Mittelpunkt Y |
| `timestampNanos` | `long` | Zeitstempel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RotationEvent(TouchGestureRecognizer.GesturePhase phase, float angleRad, float deltaAngleRad, float focusX, float focusY, long timestampNanos)` | – | `phase`<br>`angleRad`<br>`deltaAngleRad`<br>`focusX`<br>`focusY`<br>`timestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TouchGestureRecognizer.GesturePhase phase()` | – | – | – | – |
| `float angleRad()` | – | – | – | – |
| `float deltaAngleRad()` | – | – | – | – |
| `float focusX()` | – | – | – | – |
| `float focusY()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `TouchGestureRecognizer.SwipeDirection`

```text
static final enum TouchGestureRecognizer.SwipeDirection
```

Richtung eines Drei-Finger-Swipes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UP` | Nach oben. |
| `DOWN` | Nach unten. |
| `LEFT` | Nach links. |
| `RIGHT` | Nach rechts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TouchGestureRecognizer.SwipeDirection[] values()` | – | – | – | – |
| `static TouchGestureRecognizer.SwipeDirection valueOf(String name)` | – | `name` | – | – |

## `TouchGestureRecognizer.ThreeFingerSwipeEvent`

```text
static final record TouchGestureRecognizer.ThreeFingerSwipeEvent implements TouchGestureRecognizer.GestureEvent
```

Drei-Finger-Wischgeste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phase` | `TouchGestureRecognizer.GesturePhase` | Gestenphase |
| `direction` | `TouchGestureRecognizer.SwipeDirection` | dominante Wischrichtung |
| `deltaX` | `float` | Verschiebung X des Schwerpunkts seit Beginn |
| `deltaY` | `float` | Verschiebung Y des Schwerpunkts seit Beginn |
| `velocityPxPerSec` | `float` | Geschwindigkeit in Pixel pro Sekunde |
| `timestampNanos` | `long` | Zeitstempel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ThreeFingerSwipeEvent(TouchGestureRecognizer.GesturePhase phase, TouchGestureRecognizer.SwipeDirection direction, float deltaX, float deltaY, float velocityPxPerSec, long timestampNanos)` | – | `phase`<br>`direction`<br>`deltaX`<br>`deltaY`<br>`velocityPxPerSec`<br>`timestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TouchGestureRecognizer.GesturePhase phase()` | – | – | – | – |
| `TouchGestureRecognizer.SwipeDirection direction()` | – | – | – | – |
| `float deltaX()` | – | – | – | – |
| `float deltaY()` | – | – | – | – |
| `float velocityPxPerSec()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `TouchGestureRecognizer.TouchFrame`

```text
static final record TouchGestureRecognizer.TouchFrame
```

Frame-Ausschnitt aller Touch-Ereignisse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frameIndex` | `long` | fortlaufende Frame-Nummer |
| `events` | `List<TouchGestureRecognizer.TouchPoint>` | Ereignisse des Frames in Eingangsreihenfolge |
| `active` | `List<TouchGestureRecognizer.TouchPoint>` | derzeit aktive Kontakte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TouchFrame(long frameIndex, List<TouchGestureRecognizer.TouchPoint> events, List<TouchGestureRecognizer.TouchPoint> active)` | Kopiert die Listen unveränderlich. | `frameIndex`: Frame-Nummer<br>`events`: Ereignisse<br>`active`: aktive Kontakte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long frameIndex()` | – | – | – | – |
| `List<TouchGestureRecognizer.TouchPoint> events()` | – | – | – | – |
| `List<TouchGestureRecognizer.TouchPoint> active()` | – | – | – | – |

## `TouchGestureRecognizer.TouchPoint`

```text
static final record TouchGestureRecognizer.TouchPoint
```

Normalisierter Touch-Kontaktpunkt eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pointerId` | `long` | eindeutige Pointer-ID |
| `phase` | `TouchGestureRecognizer.PointerPhase` | Kontaktphase |
| `x` | `float` | logische X-Koordinate |
| `y` | `float` | logische Y-Koordinate |
| `timestampNanos` | `long` | Zeitstempel in Nanosekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TouchPoint(long pointerId, TouchGestureRecognizer.PointerPhase phase, float x, float y, long timestampNanos)` | Validiert die Kontaktphase. | `pointerId`: Pointer-ID<br>`phase`: Phase<br>`x`: X-Koordinate<br>`y`: Y-Koordinate<br>`timestampNanos`: Zeitstempel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long pointerId()` | – | – | – | – |
| `TouchGestureRecognizer.PointerPhase phase()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `TrackballEmulator`

```text
final class TrackballEmulator
```

Virtueller Trackball für Trackpads: nach dem Abheben rollt der Zeiger aus (`#2470`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrackballEmulator(float friction)` | Erstellt den Trackball. | `friction`: Anteil der Geschwindigkeit, der je Tick bleibt, in `[0, 1)` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vector2f drag(float dx, float dy)` | Bewegung bei aufliegendem Finger, einmal je Tick. | `dx`: Weg X<br>`dy`: Weg Y | Zeigerbewegung | – |
| `void lift()` | Der Finger hebt ab. | – | – | – |
| `Vector2f tick()` | Rollt einen Tick weiter. | – | Zeigerbewegung, null bei aufliegendem Finger oder Stillstand | – |
| `int drainHapticTicks()` | Liefert die seit dem letzten Aufruf fälligen Haptik-Rasten. | – | Anzahl | – |

## `TrackpadTileGrid`

```text
final record TrackpadTileGrid
```

Kacheln auf einem Trackpad (`#2521`): Die Fingerposition hebt eine Kachel hervor, der Klick bestätigt sie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `columns` | `int` | Spalten |
| `rows` | `int` | Zeilen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrackpadTileGrid(int columns, int rows)` | Prüft die Maße. | `columns`<br>`rows` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int tileAt(float x, float y)` | Liefert die Kachel unter dem Finger, zeilenweise ab 1 gezählt. | `x`: Position in `[0, 1]`, links nach rechts<br>`y`: Position in `[0, 1]`, oben nach unten | Kachelnummer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int columns()` | – | – | – | – |
| `int rows()` | – | – | – | – |

## `TremorFilter`

```text
final class TremorFilter
```

Adaptiver Gyro-Filter für zittrige Hände (`#2600`): Kleine, schnelle Schwankungen (4–12 Hz) werden stark geglättet, gewollte Drehungen gehen unverändert durch.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TremorFilter()` | Erzeugt einen Filter im Ruhezustand. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float filter(float degreesPerSecond, double dtSeconds)` | Liefert: gefilterte Drehrate. | `degreesPerSecond`: rohe Drehrate<br>`dtSeconds`: Zeit seit dem letzten Wert | gefilterte Drehrate | – |

## `TriggerBatterySaver`

```text
final class TriggerBatterySaver
```

Schaltet die adaptiven Trigger bei niedrigem Akku ab (`#2581`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TriggerBatterySaver(AdaptiveTriggerProfile.Controller controller)` | Erzeugt die Instanz. | `controller`: Trigger-Steuerung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(int batteryPercent)` | Wertet den Akkustand aus. | `batteryPercent`: Ladung in Prozent | ob gespart wird | – |

## `TriggerThreshold`

```text
final class TriggerThreshold
```

Digitaler Auslösepunkt eines analogen Triggers mit Hysterese (`#2496`). Erwartet den normierten Weg in `[0, 1]`, siehe `InputDeviceAndAccessibilityServices.GamepadDeviceProfiles#normalizeTrigger(float)`. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_THRESHOLD` | `float` | `0.05` | Kleinster einstellbarer Auslösepunkt (Hair-Trigger). |
| `MAX_THRESHOLD` | `float` | `0.9` | Größter einstellbarer Auslösepunkt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TriggerThreshold(float threshold, float hysteresis)` | Erstellt einen Auslösepunkt. | `threshold`: Auslöseschwelle, wird auf `[0.05, 0.90]` begrenzt<br>`hysteresis`: Rückstellweg; losgelassen wird erst unter `threshold - hysteresis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(float travel)` | Verarbeitet den aktuellen Trigger-Weg. | `travel`: Weg in `[0, 1]` | `true`, solange der Trigger digital gedrückt ist | – |
| `boolean isPressed()` | Liefert den digitalen Zustand. | – | `true`, wenn gedrückt | – |

## `TwoFingerTapBack`

```text
final class TwoFingerTapBack
```

Zwei Finger kurz und ohne Bewegung aufgesetzt bedeuten „Zurück" (`#2551`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TwoFingerTapBack(Runnable menuBack)` | Erzeugt die Instanz. | `menuBack`: Aktion, etwa `screens::popSubScreen` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void handle(TouchGestureRecognizer.TouchPoint point)` | Verarbeitet einen Kontakt. | `point`: Kontaktpunkt | – | – |

## `TwoStageTrigger`

```text
final class TwoStageTrigger
```

Trigger mit zwei Stufen (`#2542`): leicht gezogen fokussiert, über die Kante feuert einmal.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TwoStageTrigger()` | Erzeugt den Trigger in Ruhe. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TwoStageTrigger.Stage update(float value)` | Wertet die Stellung aus. | `value`: Trigger in `[0, 1]` | Stufe | – |

## `TwoStageTrigger.Stage`

```text
static final enum TwoStageTrigger.Stage
```

Ergebnis eines Abtastwerts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Nichts. |
| `FOCUS` | Fokussieren. |
| `SNAP_FIRE` | Auslösen, nur im Moment der Überschreitung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TwoStageTrigger.Stage[] values()` | – | – | – | – |
| `static TwoStageTrigger.Stage valueOf(String name)` | – | `name` | – | – |

## `VariantResolver`

```text
final class VariantResolver
```

Plattform-Asset-Varianten (`#5462`): löst `button.png@mobile` oder `bg.png@web` automatisch auf. Für eine VFS-Adresse wie `res://ui/button.png` wird der Reihe nach `res://ui/button.png@<tag>` für jedes Tag des Profils (spezifischstes zuerst) geprüft; die erste vorhandene Variante gewinnt, sonst gilt die Basisdatei. Adressen, deren Dateiname bereits ein `@` enthält, werden unverändert durchgereicht (explizite Variante).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VariantResolver(VirtualFileSystem vfs, List<String> profileTags)` | Erzeugt einen Resolver für ein Profil. | `vfs`: virtuelles Dateisystem, in dem Varianten gesucht werden<br>`profileTags`: Variantentags in Prioritätsreihenfolge (spezifischstes zuerst), z. B. `[android, mobile]`; leer = immer Basisdatei | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> profileFor(String targetId)` | Profil-Tags einer Ziel-ID: `android` → `[android, mobile]`, `ios` → `[ios, mobile]`, `web` → `[web]`, Desktop → leer (nur Basisdateien). | `targetId`: Ziel-ID, z. B. `android-arm64` | Tags in Prioritätsreihenfolge | – |
| `static VariantResolver forTarget(VirtualFileSystem vfs, String targetId)` | Erzeugt einen Resolver für eine Ziel-ID. | `vfs`: virtuelles Dateisystem<br>`targetId`: Ziel-ID, z. B. `android-arm64` | Resolver mit dem Profil des Ziels | – |
| `List<String> profileTags()` | Liefert die Tags dieses Profils. | – | unveränderliche Tag-Liste in Prioritätsreihenfolge | – |
| `String resolve(String uri)` | Löst eine Adresse auf die passende Variante oder die Basisdatei auf. | `uri`: VFS-Adresse der Basisdatei, z. B. `res://ui/button.png` | Adresse der Variante, falls vorhanden, sonst `uri` | `IOException`: bei Zugriffsfehlern des VFS |
| `byte[] read(String uri)` | Liest die aufgelöste Datei. | `uri`: VFS-Adresse der Basisdatei | Inhalt der Variante oder der Basisdatei | `IOException`: wenn weder Variante noch Basisdatei existiert oder das Lesen scheitert |

## `VerticalSlashDetector`

```text
final class VerticalSlashDetector
```

Erkennt einen senkrechten Schwertschlag aus der Nickrate des Gyrosensors (`#2516`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerticalSlashDetector()` | Erzeugt den Erkenner. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<VerticalSlashDetector.MotionGesture> sample(float pitchDegreesPerSecond, double dtSeconds)` | Wertet eine Probe aus. | `pitchDegreesPerSecond`: Nickrate, negativ nach unten<br>`dtSeconds`: Abstand zur letzten Probe | Geste, einmal je Schlag | – |

## `VerticalSlashDetector.MotionGesture`

```text
static final enum VerticalSlashDetector.MotionGesture
```

Erkannte Geste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTICAL_SLASH` | Schlag von oben nach unten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalSlashDetector.MotionGesture[] values()` | – | – | – | – |
| `static VerticalSlashDetector.MotionGesture valueOf(String name)` | – | `name` | – | – |

## `VfsPlatformPaths`

```text
final record VfsPlatformPaths
```

Plattformabhängige physische Orte hinter `user://` und `cache://` (`#5424`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `userDir` | `Path` | Verzeichnis für persistente Nutzerdaten |
| `cacheDir` | `Path` | Verzeichnis für verwerfbare Cache-Daten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfsPlatformPaths(Path userDir, Path cacheDir)` | – | `userDir`<br>`cacheDir` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfsPlatformPaths desktop(String osName, String userHome, Map<String, String> env, String appId)` | Konventionelle Desktop-Orte je Betriebssystem. • macOS: `~/Library/Application Support/<app>`, `~/Library/Caches/<app>` • Windows: `%APPDATA%\<app>`, `%LOCALAPPDATA%\<app>\Cache` • Linux/sonstige: `$XDG_DATA_HOME/<app>` bzw. `~/.local/share/<app>`, `$XDG_CACHE_HOME/<app>` bzw. `~/.cache/<app>` | `osName`: Wert von `os.name`<br>`userHome`: Wert von `user.home`<br>`env`: Umgebungsvariablen<br>`appId`: Anwendungskennung (Verzeichnisname) | aufgelöste Orte | – |
| `static VfsPlatformPaths currentDesktop(String appId)` | Desktop-Orte für den laufenden Prozess. | `appId`: Anwendungskennung | aufgelöste Orte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path userDir()` | – | – | – | – |
| `Path cacheDir()` | – | – | – | – |

## `VfsSource`

```text
interface VfsSource
```

Einheitliche Datenquelle des `VirtualFileSystem` (`#5424`). Pfade sind relativ, mit `/` getrennt und bereits durch `VirtualFileSystem#normalizePath(String)` normalisiert. Implementierungen: `DirectoryVfsSource`, `InMemoryVfsSource`, `HttpVfsSource` sowie `de.swfdtf.tools.VpakVfsSource` für `.vpak`-Archive.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String describe()` | Menschenlesbare Beschreibung der Quelle (für Logs und Fehlermeldungen). | – | Beschreibung | – |
| `boolean exists(String path)` | Prüft, ob eine Datei existiert. | `path`: normalisierter relativer Pfad | `true`, wenn lesbar vorhanden | `IOException`: bei Zugriffsfehlern der Quelle |
| `byte[] read(String path)` | Liest eine Datei vollständig. | `path`: normalisierter relativer Pfad | Dateiinhalt | `IOException`: bei Lesefehlern<br>`NoSuchFileException`: wenn die Datei fehlt |
| `List<String> list(String directory)` | Listet alle Dateien unterhalb eines Verzeichnisses (rekursiv, sortiert). | `directory`: normalisierter Verzeichnispfad (`""` = Wurzel) | relative Dateipfade | `IOException`: bei Zugriffsfehlern |
| `boolean writable()` | Gibt an, ob in diese Quelle geschrieben werden kann. | – | `true` bei beschreibbarer Quelle | – |
| `void write(String path, byte[] data)` | Schreibt eine Datei (atomar, soweit die Quelle es erlaubt). | `path`: normalisierter relativer Pfad<br>`data`: Inhalt | – | `IOException`: wenn die Quelle schreibgeschützt ist oder das Schreiben scheitert |
| `boolean delete(String path)` | Löscht eine Datei. | `path`: normalisierter relativer Pfad | `true`, wenn eine Datei gelöscht wurde | `IOException`: wenn die Quelle schreibgeschützt ist oder das Löschen scheitert |

## `VirtualActionSource`

```text
interface VirtualActionSource
```

Einheitliche Schnittstelle für physische Barrierefreiheits-Eingabequellen (`#2427`): Switch-Taster, Eye-Gaze, Copilot (zweite Person/zweites Gerät), Sprachbefehle oder Skript-/CI-Einspeisung. Eine Quelle kennt nur `AccessibilityInputBus.VirtualAction`s, nie den `InputManager`; der `AccessibilityInputBus` fragt sie einmal pro Frame ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Eindeutige ID der Quelle. | – | ID | – |
| `VirtualActionSource.Kind kind()` | Art der Quelle. | – | Art | – |
| `void poll(long frame, VirtualActionSource.Sink sink)` | Wird einmal pro Frame vom Bus aufgerufen. | `frame`: fortlaufende Frame-Nummer des Busses<br>`sink`: Empfänger | – | – |

## `VirtualActionSource.Kind`

```text
static final enum VirtualActionSource.Kind
```

Art der physischen Quelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SWITCH` | Ein- oder Zwei-Tasten-Switch (Scanning). |
| `EYE_GAZE` | Blicksteuerung mit Verweilzeit. |
| `COPILOT` | Copilot: zweite Person bzw. zweites Gerät steuert mit. |
| `VOICE` | Sprachbefehle. |
| `SCRIPTED` | Skript-/CI-Einspeisung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VirtualActionSource.Kind[] values()` | – | – | – | – |
| `static VirtualActionSource.Kind valueOf(String name)` | – | `name` | – | – |

## `VirtualActionSource.Sink`

```text
static interface VirtualActionSource.Sink
```

Empfänger der von einer Quelle erzeugten virtuellen Aktionen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void emit(AccessibilityInputBus.VirtualAction action, AccessibilityInputBus.Phase phase)` | Gibt eine virtuelle Aktion aus. | `action`: Aktion<br>`phase`: Phase | – | – |

## `VirtualActionSources`

```text
final class VirtualActionSources
```

Referenz-Implementierungen von `VirtualActionSource` für den `AccessibilityInputBus` (`#2427`). Die physische Anbindung (Switch-Interface, Eye-Tracker-SDK, Spracherkennung, zweites Gerät) speist ihre Rohsignale über die jeweiligen Methoden ein; die Quellen übersetzen sie deterministisch in virtuelle Aktionen.

## `VirtualActionSources.EyeGazeDwell`

```text
static final class VirtualActionSources.EyeGazeDwell implements VirtualActionSource
```

Eye-Gaze mit Verweilzeit: Blickregionen in logischen Koordinaten lösen nach `dwellFrames` Frames ununterbrochenen Verweilens aus. Tap-Regionen feuern erneut nach jeder weiteren vollen Verweilzeit, Halte-Regionen drücken nach der Verweilzeit und lassen beim Verlassen der Region (oder Blickverlust) los.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EyeGazeDwell(String id, int dwellFrames)` | Erzeugt die Quelle. | `id`: eindeutige ID<br>`dwellFrames`: Verweil-Frames bis zur Auslösung (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VirtualActionSources.EyeGazeDwell addRegion(String name, float x, float y, float w, float h, AccessibilityInputBus.VirtualAction action, boolean hold)` | Fügt eine Blickregion hinzu (frühere Regionen haben Vorrang). | `name`: Name<br>`x`: linke Kante<br>`y`: obere Kante<br>`w`: Breite<br>`h`: Höhe<br>`action`: Aktion<br>`hold`: `true` für Halte-Region (z. B. Bewegung), sonst Tap-Region | diese Quelle | – |
| `void gaze(float x, float y)` | Meldet den aktuellen Blickpunkt. | `x`: logisches X<br>`y`: logisches Y | – | – |
| `void gazeLost()` | Meldet Blickverlust (Augen geschlossen, Tracker verloren). | – | – | – |
| `String heldRegion()` | Name der Region, die gerade gehalten wird, oder `null`. | – | Regionsname | – |
| `String id()` | – | – | – | – |
| `VirtualActionSource.Kind kind()` | – | – | – | – |
| `void poll(long frame, VirtualActionSource.Sink sink)` | – | `frame`<br>`sink` | – | – |

## `VirtualActionSources.Queued`

```text
static final class VirtualActionSources.Queued implements VirtualActionSource
```

Warteschlangen-Quelle für Copilot-Geräte und Skript-/CI-Einspeisung: jede eingereihte Aktion wird beim nächsten Poll ausgegeben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Queued(String id, VirtualActionSource.Kind kind)` | Erzeugt die Quelle. | `id`: eindeutige ID<br>`kind`: Art (typisch `Kind#COPILOT` oder `Kind#SCRIPTED`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enqueue(AccessibilityInputBus.VirtualAction action, AccessibilityInputBus.Phase phase)` | Reiht eine Aktion ein. | `action`: Aktion<br>`phase`: Phase | – | – |
| `String id()` | – | – | – | – |
| `VirtualActionSource.Kind kind()` | – | – | – | – |
| `void poll(long frame, VirtualActionSource.Sink sink)` | – | `frame`<br>`sink` | – | – |

## `VirtualActionSources.SwitchScanning`

```text
static final class VirtualActionSources.SwitchScanning implements VirtualActionSource
```

Switch-Scanning: eine Hervorhebung läuft (automatisch alle `dwellFrames` Frames oder per „Weiter“-Taster) über ein Aktionsset; der „Auswahl“-Taster löst die hervorgehobene Aktion als Tap aus und setzt die Hervorhebung auf den Anfang zurück. Ein-Tasten-Betrieb: Auto-Scan + `pressSelect()`; Zwei-Tasten-Betrieb: `pressNext()` + `pressSelect()` mit `dwellFrames = 0`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SwitchScanning(String id, List<AccessibilityInputBus.VirtualAction> scanSet, int dwellFrames)` | Erzeugt die Quelle. | `id`: eindeutige ID<br>`scanSet`: Aktionen in Scan-Reihenfolge (nicht leer)<br>`dwellFrames`: Frames je Hervorhebung beim Auto-Scan (`0` = kein Auto-Scan) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void pressNext()` | Betätigt den „Weiter“-Taster (wirksam beim nächsten Poll). | – | – | – |
| `void pressSelect()` | Betätigt den „Auswahl“-Taster (wirksam beim nächsten Poll). | – | – | – |
| `AccessibilityInputBus.VirtualAction highlighted()` | Aktuell hervorgehobene Aktion. | – | Aktion | – |
| `String id()` | – | – | – | – |
| `VirtualActionSource.Kind kind()` | – | – | – | – |
| `void poll(long frame, VirtualActionSource.Sink sink)` | – | `frame`<br>`sink` | – | – |

## `VirtualActionSources.VoiceCommands`

```text
static final class VirtualActionSources.VoiceCommands implements VirtualActionSource
```

Sprachbefehle: normalisierte Phrasen (Kleinschreibung, ohne Satzzeichen, Mehrfach-Leerzeichen reduziert) werden auf Aktionen abgebildet. Stopp-Phrasen lassen alle von dieser Quelle gehaltenen Aktionen los. `withDefaults(String)` liefert deutsch-/englischsprachige Standardbefehle.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceCommands(String id)` | Erzeugt eine leere Quelle. | `id`: eindeutige ID | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VirtualActionSources.VoiceCommands withDefaults(String id)` | Quelle mit Standardbefehlen (Deutsch/Englisch). | `id`: eindeutige ID | Quelle | – |
| `VirtualActionSources.VoiceCommands register(AccessibilityInputBus.VirtualAction action, AccessibilityInputBus.Phase phase, String... phrases)` | Registriert Phrasen für eine Aktion. | `action`: Aktion<br>`phase`: Phase (`Phase#PRESS` hält bis zur Stopp-Phrase)<br>`phrases`: Phrasen | diese Quelle | – |
| `VirtualActionSources.VoiceCommands registerStop(String... phrases)` | Registriert Stopp-Phrasen. | `phrases`: Phrasen | diese Quelle | – |
| `boolean hear(String utterance)` | Verarbeitet eine erkannte Äußerung. | `utterance`: Text der Spracherkennung | `true`, wenn ein Befehl erkannt wurde | – |
| `int unrecognized()` | Anzahl nicht erkannter Äußerungen. | – | Anzahl | – |
| `String id()` | – | – | – | – |
| `VirtualActionSource.Kind kind()` | – | – | – | – |
| `void poll(long frame, VirtualActionSource.Sink sink)` | – | `frame`<br>`sink` | – | – |

## `VirtualFileSystem`

```text
final class VirtualFileSystem
```

Virtuelles Dateisystem mit Mount-Schemata (`res://`, `user://`, `cache://`) (`#5424`). Jedes Schema hat einen Stapel von `VfsSource`s; zuletzt gemountete Quellen haben Vorrang (Overlay, z. B. Mod-Verzeichnis über `.vpak`). Gelesen wird aus der ersten Quelle, die die Datei enthält; geschrieben in die erste beschreibbare Quelle. Welche physischen Orte hinter `user://` und `cache://` liegen, entscheidet die Plattform (`VfsPlatformPaths`, `de.swfdtf.platform.PlatformServices`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RES` | `String` | `"res"` | Schema für schreibgeschützte Spielressourcen. |
| `USER` | `String` | `"user"` | Schema für persistente Nutzerdaten (Saves, Einstellungen). |
| `CACHE` | `String` | `"cache"` | Schema für verwerfbare Cache-Daten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualFileSystem()` | Erzeugt ein VFS ohne Mounts. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VirtualFileSystem standard(VfsSource resources, VfsPlatformPaths paths)` | Erzeugt das Standard-Layout: `res://` auf `resources`, `user://` und `cache://` als beschreibbare Verzeichnisse der Plattform. | `resources`: Ressourcenquelle (Verzeichnis, `.vpak` oder HTTP)<br>`paths`: plattformabhängige Nutzer-/Cache-Verzeichnisse | konfiguriertes VFS | – |
| `static String normalizePath(String path)` | Normalisiert einen relativen VFS-Pfad (`\` → `/`, doppelte und `.`-Segmente entfernt). | `path`: Pfad | normalisierter Pfad (`""` für die Wurzel) | `IllegalArgumentException`: bei absoluten Pfaden, Laufwerksbuchstaben oder `..`-Segmenten |
| `VirtualFileSystem mount(String scheme, VfsSource source)` | Mountet eine Quelle oberhalb bereits gemounteter Quellen desselben Schemas. | `scheme`: Schema<br>`source`: Quelle | dieses VFS | – |
| `boolean unmount(String scheme, VfsSource source)` | Entfernt eine gemountete Quelle. | `scheme`: Schema<br>`source`: Quelle | `true`, wenn sie gemountet war | – |
| `List<VfsSource> sources(String scheme)` | Gemountete Quellen eines Schemas in Vorrangreihenfolge. | `scheme`: Schema | Quellen (höchster Vorrang zuerst) | – |
| `boolean exists(String uri)` | Prüft, ob eine Datei existiert. | `uri`: VFS-Adresse | `true`, wenn eine Quelle sie enthält | `IOException`: bei Zugriffsfehlern |
| `byte[] read(String uri)` | Liest eine Datei aus der Quelle mit höchstem Vorrang, die sie enthält. | `uri`: VFS-Adresse | Inhalt | `IOException`: bei Lesefehlern<br>`NoSuchFileException`: wenn keine Quelle die Datei enthält |
| `void write(String uri, byte[] data)` | Schreibt in die beschreibbare Quelle mit höchstem Vorrang. | `uri`: VFS-Adresse<br>`data`: Inhalt | – | `IOException`: wenn kein beschreibbarer Mount existiert oder Schreiben scheitert |
| `boolean delete(String uri)` | Löscht eine Datei in der beschreibbaren Quelle mit höchstem Vorrang. | `uri`: VFS-Adresse | `true`, wenn gelöscht | `IOException`: wenn kein beschreibbarer Mount existiert oder Löschen scheitert |
| `List<String> list(String uri)` | Listet die Vereinigung aller Dateien unterhalb eines Verzeichnisses über alle Quellen. | `uri`: VFS-Verzeichnisadresse (z. B. `res://assets`) | sortierte relative Pfade ohne Duplikate | `IOException`: bei Zugriffsfehlern |

## `VirtualFileSystem.Location`

```text
static final record VirtualFileSystem.Location
```

Zerlegte VFS-Adresse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `scheme` | `String` | Schema (z. B. `res`) |
| `path` | `String` | normalisierter relativer Pfad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Location(String scheme, String path)` | – | `scheme`<br>`path` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VirtualFileSystem.Location parse(String uri)` | Parst `scheme://pfad`. | `uri`: VFS-Adresse | zerlegte Adresse | `IllegalArgumentException`: bei fehlendem/ungültigem Schema oder Pfad |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String scheme()` | – | – | – | – |
| `String path()` | – | – | – | – |

## `VoiceActionTrigger`

```text
final class VoiceActionTrigger
```

Wählt Dialog-Optionen aus erkannten Sprach-Tokens wie `choice_2` (`#2525`). Die Spracherkennung selbst liefert der Aufrufer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceActionTrigger(IntConsumer choose)` | Erzeugt die Instanz. | `choose`: erhält die Option ab 1 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `OptionalInt recognized(String token, double confidence)` | Verarbeitet ein erkanntes Token. | `token`: Token<br>`confidence`: Sicherheit der Erkennung | gewählte Option oder leer | – |

## `VramTracker`

```text
final class VramTracker
```

Engine-seitige VRAM-Buchführung für Texturen und Puffer (`#1246`). OpenGL 4.1 (und Apple generell) bietet keine verlässliche VRAM-Abfrage, daher melden die Allokationsstellen ihre Größen hier. Gezählt wird die angeforderte Datengröße, nicht der Verschnitt des Treibers. Thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VramTracker()` | Erzeugt einen leeren Tracker. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VramTracker global()` | Liefert den engineweiten Tracker. | – | globale Instanz | – |
| `void allocate(VramTracker.Kind kind, int id, long bytes)` | Meldet eine (Neu-)Allokation; dieselbe Kennung ersetzt die bisherige Größe. | `kind`: Art<br>`id`: GL-Name<br>`bytes`: Größe in Bytes | – | – |
| `void release(VramTracker.Kind kind, int id)` | Meldet eine Freigabe; unbekannte Kennungen werden ignoriert. | `kind`: Art<br>`id`: GL-Name | – | – |
| `long bytes(VramTracker.Kind kind)` | Liefert die belegten Bytes einer Art. | `kind`: Art | Bytes | – |

## `VramTracker.Kind`

```text
static final enum VramTracker.Kind
```

Art der GPU-Ressource.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Textur inklusive Framebuffer-Farbanhang. |
| `BUFFER` | Vertex-/Index-/sonstiger Puffer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VramTracker.Kind[] values()` | – | – | – | – |
| `static VramTracker.Kind valueOf(String name)` | – | `name` | – | – |

## `W3cGamepadBridge`

```text
final class W3cGamepadBridge
```

Übersetzt einen Browser-Gamepad mit Standard-Belegung in den `InputManager` (`#2484`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void apply(InputManager input, int slot, boolean[] pressed, float[] values, float[] axes)` | Übernimmt einen Frame. | `input`: Eingabezustand<br>`slot`: Controller-Platz<br>`pressed`: `buttons[i].pressed`<br>`values`: `buttons[i].value`; Plätze 6 und 7 sind die Trigger<br>`axes`: vier Stick-Achsen | – | – |

## `WatchHistory`

```text
final class WatchHistory
```

Verlauf einer numerischen Watch-Variable über Debug-Schritte (`#1359`). Hält die letzten `capacity` numerischen Werte als Ringpuffer. Nicht numerische und nicht endliche Werte werden übersprungen. Min und Max sind exakt über das Fenster bestimmt. `sparkline(int)` liefert normierte Höhen für ein Mini-Diagramm, `stepAtColumn(int, int)` bildet einen Klick auf eine Spalte auf den aufgezeichneten Schritt ab, zu dem per Time-Travel gesprungen werden kann.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WatchHistory(int capacity)` | Erstellt einen Verlauf mit festem Fenster. | `capacity`: Anzahl der gehaltenen Werte, mindestens 1 | `IllegalArgumentException`: wenn `capacity` kleiner als 1 ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean record(long step, Object value)` | Zeichnet den Wert eines Schritts auf. | `step`: Debug-Schritt<br>`value`: aktueller Wert der Variable | `true`, wenn der Wert numerisch und endlich war und aufgenommen wurde | – |
| `List<WatchHistory.Point> points()` | Liefert die gehaltenen Werte, ältester zuerst. | – | unveränderliche Liste der Punkte | – |
| `Optional<Double> min()` | Kleinster gehaltener Wert. | – | Minimum, leer wenn noch kein Wert aufgezeichnet wurde | – |
| `Optional<Double> max()` | Größter gehaltener Wert. | – | Maximum, leer wenn noch kein Wert aufgezeichnet wurde | – |
| `double[] sparkline(int columns)` | Normierte Höhen in `[0, 1]` für ein Mini-Diagramm mit `columns` Spalten. Jede Spalte zeigt den letzten Wert, der in ihren Abschnitt fällt. Ohne Werte oder bei konstantem Verlauf sind die Höhen `0.5`. | `columns`: Anzahl der Spalten, mindestens 1 | Höhen, eine je Spalte | `IllegalArgumentException`: wenn `columns` kleiner als 1 ist |
| `Optional<Long> stepAtColumn(int column, int columns)` | Bildet einen Klick auf eine Spalte des Mini-Diagramms auf den zugehörigen Schritt ab. Derselbe Abschnitt wie in `sparkline(int)` wird verwendet. | `column`: angeklickte Spalte, `0` bis `columns - 1`<br>`columns`: Spaltenanzahl des Diagramms | Schritt des Punkts, leer wenn kein Wert aufgezeichnet wurde | `IllegalArgumentException`: wenn die Spalte außerhalb des Diagramms liegt |

## `WatchHistory.Point`

```text
static final record WatchHistory.Point
```

Ein aufgezeichneter Wert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `step` | `long` | Debug-Schritt, zu dem der Wert gehört |
| `value` | `double` | numerischer Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Point(long step, double value)` | – | `step`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long step()` | – | – | – | – |
| `double value()` | – | – | – | – |

## `WebAssemblyFeasibilityAnalyzer`

```text
final class WebAssemblyFeasibilityAnalyzer
```

Static WebAssembly / TeaVM / Browser portability auditor inspecting the headless KAGAYAKI kernel and cataloging both LWJGL native bindings and non-LWJGL JVM platform blockers (`#1018`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WebAssemblyFeasibilityAnalyzer.FeasibilityReport analyzeRepository(Path repoRoot)` | Scans all production Java files under `repoRoot/src/main/java` and computes a structured WebAssembly / TeaVM portability audit (`#1018`). | `repoRoot`: repository root directory (must not be `null`) | immutable `FeasibilityReport` | `IOException`: if traversing source files fails |

## `WebAssemblyFeasibilityAnalyzer.DependencyFinding`

```text
static final record WebAssemblyFeasibilityAnalyzer.DependencyFinding
```

Individual platform API blocker discovered outside pure JVM core classes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `relativeFile` | `String` | repository-relative source path |
| `packageName` | `String` | source Java package name |
| `apiIdentifier` | `String` | matched API import or usage token |
| `lwjglRelated` | `boolean` | `true` for LWJGL bindings, `false` for non-LWJGL JVM/OS blockers |
| `tier` | `WebAssemblyFeasibilityAnalyzer.PortabilityTier` | classified `PortabilityTier` |
| `recommendation` | `String` | concrete browser/WASM mitigation strategy |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DependencyFinding(String relativeFile, String packageName, String apiIdentifier, boolean lwjglRelated, WebAssemblyFeasibilityAnalyzer.PortabilityTier tier, String recommendation)` | – | `relativeFile`<br>`packageName`<br>`apiIdentifier`<br>`lwjglRelated`<br>`tier`<br>`recommendation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String relativeFile()` | – | – | – | – |
| `String packageName()` | – | – | – | – |
| `String apiIdentifier()` | – | – | – | – |
| `boolean lwjglRelated()` | – | – | – | – |
| `WebAssemblyFeasibilityAnalyzer.PortabilityTier tier()` | – | – | – | – |
| `String recommendation()` | – | – | – | – |

## `WebAssemblyFeasibilityAnalyzer.FeasibilityReport`

```text
static final record WebAssemblyFeasibilityAnalyzer.FeasibilityReport
```

Aggregated WebAssembly/TeaVM browser portability assessment report.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalFilesScanned` | `int` | total `.java` files inspected |
| `byPackage` | `Map<String, WebAssemblyFeasibilityAnalyzer.PackageAudit>` | ordered package portability summary map |
| `nonLwjglBlockers` | `List<WebAssemblyFeasibilityAnalyzer.DependencyFinding>` | non-LWJGL dependency findings documented beyond OpenGL/GLFW/OpenAL |
| `lwjglFindings` | `List<WebAssemblyFeasibilityAnalyzer.DependencyFinding>` | LWJGL dependency findings requiring WebGL2/WebAudio shims |
| `coreParserPortabilityPct` | `double` | percentage of `math/core/parser/state` files without OS blockers |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FeasibilityReport(int totalFilesScanned, Map<String, WebAssemblyFeasibilityAnalyzer.PackageAudit> byPackage, List<WebAssemblyFeasibilityAnalyzer.DependencyFinding> nonLwjglBlockers, List<WebAssemblyFeasibilityAnalyzer.DependencyFinding> lwjglFindings, double coreParserPortabilityPct)` | Normalizes maps and lists to immutable snapshots. | `totalFilesScanned`<br>`byPackage`<br>`nonLwjglBlockers`<br>`lwjglFindings`<br>`coreParserPortabilityPct` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int totalFilesScanned()` | – | – | – | – |
| `Map<String, WebAssemblyFeasibilityAnalyzer.PackageAudit> byPackage()` | – | – | – | – |
| `List<WebAssemblyFeasibilityAnalyzer.DependencyFinding> nonLwjglBlockers()` | – | – | – | – |
| `List<WebAssemblyFeasibilityAnalyzer.DependencyFinding> lwjglFindings()` | – | – | – | – |
| `double coreParserPortabilityPct()` | – | – | – | – |

## `WebAssemblyFeasibilityAnalyzer.PackageAudit`

```text
static final record WebAssemblyFeasibilityAnalyzer.PackageAudit
```

Package-level portability rollup.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `packageName` | `String` | Java package name |
| `fileCount` | `int` | number of scanned files in package |
| `portableFiles` | `int` | files directly portable without shims/blockers |
| `shimFiles` | `int` | files requiring browser/storage/audio/graphics shims |
| `blockedFiles` | `int` | files containing native OS/compiler/reflection blockers |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PackageAudit(String packageName, int fileCount, int portableFiles, int shimFiles, int blockedFiles)` | – | `packageName`<br>`fileCount`<br>`portableFiles`<br>`shimFiles`<br>`blockedFiles` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String packageName()` | – | – | – | – |
| `int fileCount()` | – | – | – | – |
| `int portableFiles()` | – | – | – | – |
| `int shimFiles()` | – | – | – | – |
| `int blockedFiles()` | – | – | – | – |

## `WebAssemblyFeasibilityAnalyzer.PortabilityTier`

```text
static final enum WebAssemblyFeasibilityAnalyzer.PortabilityTier
```

Portability tier for a scanned source unit or package.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIRECTLY_PORTABLE` | Pure computational Java compatible directly with TeaVM / WasmGC. |
| `SHIM_REQUIRED` | Requires browser/JS adapter shims (WebGL2, WebAudio, IndexedDB, JSON codec). |
| `NATIVE_BLOCKED` | Blocked by JVM runtime/OS APIs not available inside standard WebAssembly sandboxes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WebAssemblyFeasibilityAnalyzer.PortabilityTier[] values()` | – | – | – | – |
| `static WebAssemblyFeasibilityAnalyzer.PortabilityTier valueOf(String name)` | – | `name` | – | – |

## `WebGl2RenderDevice`

```text
final class WebGl2RenderDevice implements RenderDevice
```

WebGL-2-Backend (Browser). `mediump`-Fragmentgenauigkeit; `RGBA16F` ist ohne `EXT_color_buffer_float` nicht farbrenderbar (`#5423`). Headless Referenz-Implementierung auf dem `SoftwareRasterizer`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WebGl2RenderDevice()` | Erzeugt das Gerät. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |
| `int maxTextureSize()` | – | – | – | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | – | `format` | – | – |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | – | `commands`<br>`target` | – | – |

## `WheelMenuNavigator`

```text
final class WheelMenuNavigator
```

Menüführung mit dem Lenkrad (`#2550`): je 15° ein Schritt, die Federmitte rückt mit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WheelMenuNavigator()` | Erzeugt die Navigation mit Mitte `0`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int update(float wheelDegrees)` | Wertet den Lenkwinkel aus. | `wheelDegrees`: Winkel des Lenkrads | Menüschritte, positiv nach rechts | – |
| `float springCenterDegrees()` | Liefert die Mitte für den Federeffekt. | – | Winkel in Grad | – |

## `WheelPedalNormalizer`

```text
final class WheelPedalNormalizer
```

Normalisierung von Lenkrad, Gas-, Brems- und Kupplungspedal (`#2482`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WheelPedalNormalizer.Pedals splitCombined(float axis)` | Zerlegt eine kombinierte Pedalachse: positiv ist Gas, negativ Bremse. | `axis`: Achse in `[-1, 1]` | Gas und Bremse | – |
| `static float steeringDegrees(float axis, float rotationRange)` | Rechnet die Lenkachse in einen Winkel um. | `axis`: Achse in `[-1, 1]`<br>`rotationRange`: Drehbereich des Lenkrads in Grad, z. B. 900 | Lenkwinkel in Grad, positiv nach rechts | – |

## `WheelPedalNormalizer.Pedal`

```text
static final record WheelPedalNormalizer.Pedal
```

Kalibrierung eines Pedals oder einer Achse. Bei invertierten Pedalen ist `released > pressed`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `released` | `float` | Rohwert in Ruhestellung |
| `pressed` | `float` | Rohwert bei Vollausschlag |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pedal(float released, float pressed)` | Prüft die Kalibrierung. | `released`<br>`pressed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float normalize(float raw)` | Normiert einen Rohwert. | `raw`: Rohwert | Weg in `[0, 1]` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float released()` | – | – | – | – |
| `float pressed()` | – | – | – | – |

## `WheelPedalNormalizer.Pedals`

```text
static final record WheelPedalNormalizer.Pedals
```

Gas und Bremse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `throttle` | `float` | Gas in `[0, 1]` |
| `brake` | `float` | Bremse in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pedals(float throttle, float brake)` | – | `throttle`<br>`brake` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float throttle()` | – | – | – | – |
| `float brake()` | – | – | – | – |

## `Xxh3`

```text
final class Xxh3
```

Reine Java-Implementierung von `XXH3-64` (xxHash 0.8, Standard-Secret und Seed-Variante) für deterministische State-Hashes im `DeterministicGameLoop` (`#2227`). Die Implementierung folgt der skalaren Referenz und ist gegen die offiziellen `xsum_sanity_check`-Testvektoren geprüft. Alle Lesezugriffe erfolgen Little-Endian, daher ist das Ergebnis plattformunabhängig.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long hash64(byte[] data)` | Berechnet `XXH3_64bits` über das gesamte Array mit Seed `0`. | `data`: Eingabedaten | 64-Bit-Hash | – |
| `static long hash64(byte[] data, int offset, int length, long seed)` | Berechnet `XXH3_64bits_withSeed` über einen Ausschnitt. | `data`: Eingabedaten<br>`offset`: Startindex<br>`length`: Anzahl Bytes<br>`seed`: 64-Bit-Seed | 64-Bit-Hash | – |

## `ZoneCallTree`

```text
final class ZoneCallTree
```

Hierarchischer CPU-Call-Tree für instrumentierte Zonen (`#1284`). Jede Spanne `enter(String)` bis `exit()` wird unter ihrem Elternknoten einsortiert. Je Knoten werden Aufrufanzahl, Inklusiv- und Eigenzeit geführt sowie p95/p99 über die letzten `SAMPLE_WINDOW` Aufrufe (gleitendes Fenster, damit der Speicher begrenzt bleibt). Die Aufzeichnung ist single-threaded und gehört dem Simulations- bzw. Render-Thread, der die Zonen öffnet und schließt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAMPLE_WINDOW` | `int` | `4096` | Anzahl der Dauerwerte je Knoten, aus denen p95/p99 berechnet werden (gleitendes Fenster). |
| `MAX_DEPTH` | `int` | `256` | Maximale Verschachtelungstiefe; tiefere Zonen werden abgewiesen, der Stapel wächst nicht stillschweigend. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ZoneCallTree()` | Erstellt einen Call-Tree mit der Systemuhr (`System#nanoTime()`). | – | – |
| `ZoneCallTree(LongSupplier clock)` | Erstellt einen Call-Tree mit einer injizierbaren Uhr (Nanosekunden), etwa für deterministische Tests. | `clock`: Uhr in Nanosekunden | `NullPointerException`: wenn `clock` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enter(String zone)` | Öffnet eine Zone unter der aktuell offenen Zone. | `zone`: Name der Zone (Zeichenkette ohne `/`) | – | `IllegalStateException`: wenn die maximale Tiefe `MAX_DEPTH` überschritten würde |
| `void exit()` | Schließt die zuletzt geöffnete Zone und rechnet Inklusiv- und Eigenzeit nach. | – | – | `IllegalStateException`: wenn keine Zone offen ist |
| `List<ZoneCallTree.NodeStats> snapshot(ZoneCallTree.SortKey sortKey)` | Liefert alle Knoten, absteigend nach dem Sortierschlüssel. Zonen, die noch offen sind, zählen erst nach ihrem `exit()`. | `sortKey`: Sortierschlüssel | unveränderliche Liste der Knotenstatistiken | `NullPointerException`: wenn `sortKey` `null` ist |
| `void reset()` | Verwirft alle Aufzeichnungen. Offene Zonen werden ebenfalls geschlossen. | – | – | – |

## `ZoneCallTree.NodeStats`

```text
static final record ZoneCallTree.NodeStats
```

Statistik eines Knotens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Pfad der Zonen von der Wurzel, mit `/` getrennt |
| `depth` | `int` | Tiefe (1 für Zonen direkt unter der Wurzel) |
| `count` | `long` | Anzahl der Aufrufe |
| `inclusiveNanos` | `long` | Summe der Inklusivzeiten in Nanosekunden |
| `selfNanos` | `long` | Summe der Eigenzeiten in Nanosekunden |
| `p95Nanos` | `long` | p95 der Inklusivzeiten im Fenster in Nanosekunden |
| `p99Nanos` | `long` | p99 der Inklusivzeiten im Fenster in Nanosekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NodeStats(String path, int depth, long count, long inclusiveNanos, long selfNanos, long p95Nanos, long p99Nanos)` | – | `path`<br>`depth`<br>`count`<br>`inclusiveNanos`<br>`selfNanos`<br>`p95Nanos`<br>`p99Nanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `int depth()` | – | – | – | – |
| `long count()` | – | – | – | – |
| `long inclusiveNanos()` | – | – | – | – |
| `long selfNanos()` | – | – | – | – |
| `long p95Nanos()` | – | – | – | – |
| `long p99Nanos()` | – | – | – | – |

## `ZoneCallTree.SortKey`

```text
static final enum ZoneCallTree.SortKey
```

Sortierschlüssel für `snapshot(SortKey)`, absteigend.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INCLUSIVE` | Nach Inklusivzeit. |
| `SELF` | Nach Eigenzeit (ohne Kindzonen). |
| `COUNT` | Nach Aufrufanzahl. |
| `P99` | Nach p99-Dauer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ZoneCallTree.SortKey[] values()` | – | – | – | – |
| `static ZoneCallTree.SortKey valueOf(String name)` | – | `name` | – | – |

## `ZoomAnchor`

```text
final class ZoomAnchor
```

Zoom um den Mauszeiger (`#2553`): Die Weltkoordinate unter dem Zeiger bleibt stehen. Es gilt `welt = kamera + bildschirm / zoom`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Vector2f cameraAfterZoom(Vector2f camera, float zoom, float newZoom, float screenX, float screenY)` | Berechnet die Kameraposition nach dem Zoom. | `camera`: Welt-Position der linken oberen Ecke<br>`zoom`: alter Zoom, größer als `0`<br>`newZoom`: neuer Zoom, größer als `0`<br>`screenX`: Zeiger X<br>`screenY`: Zeiger Y | neue Kameraposition | – |
