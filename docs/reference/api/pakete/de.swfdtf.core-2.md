# `de.swfdtf.core`: DwellClickController.DwellMode bis HotSwapPatchEngine

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `DwellClickController.DwellMode`

```text
static final enum DwellClickController.DwellMode
```

Aktionsmodus bei Ablauf der Verweildauer.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_CLICK` | Normaler primärer Linksklick. |
| `RIGHT_CLICK` | Sekundärer Rechtsklick (Kontextmenü). |
| `DRAG` | Umschalten zwischen Drag-Start und Drag-Ende. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DwellClickController.DwellMode[] values()` | – | – | – | – |
| `static DwellClickController.DwellMode valueOf(String name)` | – | `name` | – | – |

## `DwellClickController.PointerClick`

```text
static final record DwellClickController.PointerClick
```

Ausgelöstes Pointer-Aktivierungsereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | logische X-Koordinate des Klicks |
| `y` | `float` | logische Y-Koordinate des Klicks |
| `button` | `int` | GLFW-Maustasten-Code (`0` = links, `1` = rechts) |
| `kind` | `DwellClickController.ClickKind` | konkrete Aktionsart |
| `timestampNanos` | `long` | Zeitstempel der Auslösung in ns |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointerClick(float x, float y, int button, DwellClickController.ClickKind kind, long timestampNanos)` | – | `x`<br>`y`<br>`button`<br>`kind`<br>`timestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `int button()` | – | – | – | – |
| `DwellClickController.ClickKind kind()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `DynamicBufferRing`

```text
final class DynamicBufferRing
```

Dreifach gepufferter Ring für dynamische Vertex-, Instanz- und Uniform-Daten (`#1753`). Jedes der drei Slots besitzt einen Fence, der signalisiert, sobald die GPU den letzten Frame mit diesem Slot fertig gelesen hat. `beginFrame()` wartet nie: Ist der Fence des nächsten Slots noch nicht signalisiert, wird der Speicher des Slots verwaist (`Backend#orphan(int)`), damit der Treiber frischen Speicher liefert. Die GPU liest dann weiter den alten Speicher, die CPU schreibt in den neuen. Die Anzahl der Verwaisungen (`orphanCount()`) ist die einzige Folge eines zurückliegenden GPU-Frames. Die Schnittstelle `Backend` enthält bewusst keine blockierende Wartefunktion. OpenGL-Implementierungen fragen Fences mit Timeout `0` ab. Persistent-gemappte Puffer (`glBufferStorage`) fehlen auf GL 4.1, dieser Pfad nutzt daher `glBufferSubData` und `glBufferData(null)`. Nicht thread-sicher; gedacht für den Render-Thread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SLOTS` | `int` | `3` | Anzahl der Slots (dreifach gepuffert). |
| `ALIGNMENT` | `int` | `16` | Alignment je Allokation in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DynamicBufferRing(DynamicBufferRing.Backend backend, long slotBytes)` | Erzeugt einen Ring. | `backend`: Treiberanbindung<br>`slotBytes`: Kapazität je Slot in Bytes | `NullPointerException`: wenn `backend` `null` ist<br>`IllegalArgumentException`: wenn `slotBytes` nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginFrame()` | Beginnt einen Frame und wählt das nächste Slot. Wartet nie; ist das Slot noch in Benutzung, wird es verwaist. | – | – | `IllegalStateException`: wenn der vorige Frame nicht mit `endFrame()` beendet wurde |
| `long allocate(long bytes)` | Reserviert Platz im aktuellen Slot. | `bytes`: Größe in Bytes | Byte-Offset im Slot | `IllegalStateException`: wenn kein Frame begonnen wurde oder das Slot voll ist<br>`IllegalArgumentException`: wenn `bytes` nicht positiv ist |
| `long write(ByteBuffer data)` | Reserviert Platz und schreibt die Daten (`data.remaining()` Bytes) in das aktuelle Slot. | `data`: Daten | Byte-Offset im Slot | – |
| `void endFrame()` | Beendet den Frame und setzt den Fence hinter die eingereihten GPU-Befehle. | – | – | `IllegalStateException`: wenn kein Frame begonnen wurde |
| `int currentSlot()` | Liefert das aktuelle Slot. | – | Slot-Index im Bereich `[0, SLOTS)` | – |
| `long orphanCount()` | Liefert die Anzahl der Verwaisungen seit Erzeugung. | – | Verwaisungen (jede entsteht statt einer Wartezeit) | – |

## `DynamicBufferRing.Backend`

```text
static interface DynamicBufferRing.Backend
```

Speicher- und Synchronisationsoperationen des Treibers (ohne Warten).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(int slot, long offset, ByteBuffer data)` | Schreibt Daten in den Speicher eines Slots. | `slot`: Slot-Index<br>`offset`: Byte-Offset im Slot<br>`data`: Daten (ab Position bis Limit) | – | – |
| `void orphan(int slot)` | Verwaist den Speicher eines Slots: frischer Speicher, alter Inhalt bleibt für bereits eingereihte GPU-Befehle erhalten. | `slot`: Slot-Index | – | – |
| `long fence()` | Setzt einen Fence hinter die bisher eingereihten GPU-Befehle. | – | Fence-Handle ungleich `0` | – |
| `boolean signaled(long fence)` | Fragt einen Fence nicht blockierend ab. | `fence`: Handle | `true`, wenn die GPU den Fence passiert hat | – |
| `void deleteFence(long fence)` | Gibt einen Fence frei. | `fence`: Handle | – | – |

## `DynamicCodegenPolicy`

```text
final class DynamicCodegenPolicy
```

Simuliert eine Plattform ohne Erlaubnis zur dynamischen Codegenerierung (`#5522`). Im No-JIT-Modus dürfen Parser und Bytecode-Emitter keine Klassen zur Laufzeit erzeugen oder definieren (In-Memory-`javac`, Bytecode-Emission). Vorkompilierter Skript-Bytecode und der Interpreter-Pfad bleiben erlaubt. Der Schalter gilt prozessweit; `simulateNoJit()` aktiviert ihn für die Dauer eines try-with-resources-Blocks und stellt danach den vorherigen Zustand wieder her.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DynamicCodegenPolicy.Scope simulateNoJit()` | Aktiviert den No-JIT-Modus bis zum Schließen des Bereichs. | – | Bereich, dessen `Scope#close()` den vorherigen Zustand wiederherstellt | – |
| `static boolean isNoJit()` | Gibt an, ob der No-JIT-Modus aktiv ist. | – | `true` im No-JIT-Modus | – |
| `static void requireAllowed(String operation)` | Prüft, ob ein Vorgang dynamische Codegenerierung auslösen darf. | `operation`: Name des Vorgangs für die Fehlermeldung, nicht `null` | – | `IllegalStateException`: wenn der No-JIT-Modus aktiv ist |

## `DynamicCodegenPolicy.Scope`

```text
static interface DynamicCodegenPolicy.Scope extends AutoCloseable
```

Bereich eines aktivierten No-JIT-Modus.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | Stellt den vorherigen Zustand wieder her; wirft keine Ausnahme. | – | – | – |

## `DynamicResolutionScaler`

```text
final class DynamicResolutionScaler
```

Dynamische Auflösungsskalierung (`#5480`): passt die interne Szenen-Renderauflösung anhand der gemessenen GPU-Frame-Zeit an (z. B. aus `GpuTimestampProfiler`); UI und Text bleiben nativ. Die Fragmentlast skaliert näherungsweise mit der Pixelzahl, also mit dem Quadrat des linearen Faktors. Aus der gemessenen Zeit `t` bei Faktor `s` folgt der Zielfaktor `s·√(Ziel·Reserve / t)`. Verkleinern geschieht sofort (Frame-Zeit-Überschreitungen sollen nicht anhalten), Vergrößern nur bei deutlichem Spielraum (`t < Ziel·0,85`) und in kleinen Schritten, damit die Auflösung nicht flackert. Der Faktor liegt immer in `[minScale, 1]` und wird auf Hundertstel quantisiert. UI nativ: Die Szene wird mit `sceneWidth(int)` × `sceneHeight(int)` in ein Offscreen-Ziel gerendert und auf die native Größe hochskaliert; UI, Textboxen und Text zeichnet die Pipeline danach mit `uiScale()` (`1,0`) in nativer Auflösung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TARGET_60HZ_NANOS` | `long` | `16600000` | Standard-Zielzeit für 60 Hz in Nanosekunden (16,6 ms). |
| `DEFAULT_MIN_SCALE` | `float` | `0.7` | Kleinster Auflösungsfaktor der Szene. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DynamicResolutionScaler()` | Erzeugt einen Skalierer für 60 Hz mit Untergrenze 70 %. | – | – |
| `DynamicResolutionScaler(long targetNanos, float minScale)` | Erzeugt einen Skalierer. | `targetNanos`: GPU-Frame-Zeit-Ziel in Nanosekunden (`> 0`)<br>`minScale`: Untergrenze des linearen Faktors in `(0, 1]` | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float update(long gpuFrameNanos)` | Meldet die gemessene GPU-Zeit des letzten Frames und liefert den Faktor für den nächsten. | `gpuFrameNanos`: gemessene GPU-Frame-Zeit in Nanosekunden; Werte `<= 0` (Messung nicht verfügbar) lassen den Faktor unverändert | neuer linearer Auflösungsfaktor in `[minScale, 1]` | – |
| `float scale()` | Aktueller linearer Faktor der Szenenauflösung. | – | Faktor in `[minScale, 1]` | – |
| `float uiScale()` | Faktor für UI und Text: immer nativ. | – | `1,0` | – |
| `long targetNanos()` | Zielzeit. | – | Nanosekunden | – |
| `int sceneWidth(int nativeWidth)` | Breite des Szenen-Renderziels. | `nativeWidth`: native Breite in Pixeln | skalierte Breite, mindestens 1 | – |
| `int sceneHeight(int nativeHeight)` | Höhe des Szenen-Renderziels. | `nativeHeight`: native Höhe in Pixeln | skalierte Höhe, mindestens 1 | – |

## `EdgePanner`

```text
final record EdgePanner
```

Kamerafahrt, wenn der Maus- oder Gamepad-Zeiger den Bildschirmrand berührt (`#2488`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `float` | logische Breite |
| `height` | `float` | logische Höhe |
| `margin` | `float` | Randbreite als Anteil, z. B. 0,04 |
| `maxSpeed` | `float` | Geschwindigkeit ganz am Rand in Einheiten je Sekunde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EdgePanner(float width, float height, float margin, float maxSpeed)` | – | `width`<br>`height`<br>`margin`<br>`maxSpeed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EdgePanner of(float width, float height, float maxSpeed)` | Rand von 4 % bei der gegebenen Auflösung. | `width`: logische Breite<br>`height`: logische Höhe<br>`maxSpeed`: Höchstgeschwindigkeit | Edge-Panner | – |
| `Vector2f velocity(float x, float y)` | Liefert die Kamerageschwindigkeit für eine Zeigerposition. | `x`: Zeiger X<br>`y`: Zeiger Y | Geschwindigkeit, null innerhalb des Rands | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float margin()` | – | – | – | – |
| `float maxSpeed()` | – | – | – | – |

## `EngineAPI`

```text
final class EngineAPI
```

Core public engine facade exposed to `@->{ ... }<<` Java script blocks (as `engine`), declarative UI screens, and Studio authoring tools. Provides unified access to logging, configuration, project metadata, deterministic clock, input state, lifecycle flags, dynamic engine properties, and a typed service registry so higher-level subsystems (`state`, `audio`, `scene`, `scriptRuntime`) can register themselves without introducing circular package dependencies.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ENGINE_VERSION` | `String` | `"KAGAYAKI 1.5.0-SNAPSHOT"` | Human-readable KAGAYAKI engine version string. |
| `RENDER_BACKEND_NAME` | `String` | `"LWJGL 3 / OpenGL 3.3 Core"` | Graphics backend identification string. |
| `RENDER_BACKEND_PROPERTY` | `String` | `"render.backend"` | Property key with which a non-desktop host names its own render backend. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineAPI(EngineConfig config)` | Creates an `EngineAPI` instance with default `EngineLogger`, `GameClock`, `InputManager`, and a default `ProjectDescriptor`. | `config`: immutable engine runtime configuration | – |
| `EngineAPI(EngineConfig config, ProjectDescriptor projectDescriptor, EngineLogger logger, GameClock clock, InputManager input)` | Creates an `EngineAPI` instance with explicitly provided core subsystems. | `config`: immutable engine runtime configuration<br>`projectDescriptor`: active project descriptor (defaults to `"KAGAYAKI"` if null)<br>`logger`: structured engine logger<br>`clock`: deterministic fixed-timestep clock<br>`input`: input manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void logInfo(String message)` | Logs an informational message via the engine logger. | `message`: message text | – | – |
| `void logWarn(String message)` | Logs a warning message via the engine logger. | `message`: message text | – | – |
| `void logError(String message)` | Logs an error message via the engine logger. | `message`: message text | – | – |
| `void logError(String message, Throwable throwable)` | Logs an error message and throwable stack trace via the engine logger. | `message`: message text<br>`throwable`: cause exception | – | – |
| `void logDebug(String message)` | Logs a debug message via the engine logger. | `message`: message text | – | – |
| `EngineConfig getConfig()` | Returns the active immutable engine configuration. | – | engine configuration | – |
| `ProjectDescriptor getProjectDescriptor()` | Returns the currently loaded project metadata descriptor. | – | active project descriptor | – |
| `void setProjectDescriptor(ProjectDescriptor descriptor)` | Replaces the active project metadata descriptor. | `descriptor`: new project descriptor (must not be null) | – | – |
| `GameClock getClock()` | Returns the deterministic fixed-timestep simulation clock. | – | game clock | – |
| `InputManager getInput()` | Returns the input manager tracking keyboard, mouse, and gamepad state. | – | input manager | – |
| `EngineLogger getLogger()` | Returns the structured thread-safe engine logger. | – | engine logger | – |
| `void requestQuit()` | Signals the main application loop to terminate gracefully at the end of the current frame. | – | – | – |
| `boolean isQuitRequested()` | Returns whether a graceful shutdown has been requested. | – | `true` if quit was requested | – |
| `void requestLiveReload()` | Requests a hot live-reload of `.vjava` scripts and project assets. | – | – | – |
| `boolean consumeLiveReloadRequested()` | Atomically reads and clears any pending live-reload request. | – | `true` if a live-reload was pending | – |
| `String getEngineVersion()` | Returns the KAGAYAKI engine version identifier. | – | `ENGINE_VERSION` | – |
| `String getRenderBackendName()` | Returns the active render backend identifier string. | – | value of `RENDER_BACKEND_PROPERTY`, else `RENDER_BACKEND_NAME` | – |
| `Object getProperty(String key)` | Retrieves a dynamic runtime property by key. | `key`: property key (must not be null) | stored value or `null` if absent | – |
| `void setProperty(String key, Object value)` | Stores or removes a dynamic runtime property. Passing `null` for `value` removes the property entry. | `key`: property key (must not be null)<br>`value`: property value, or `null` to remove | – | – |
| `Object removeProperty(String key)` | Removes a dynamic runtime property. | `key`: property key (must not be null) | previous value or `null` if none existed | – |
| `Map<String, Object> getPropertiesSnapshot()` | Returns an unmodifiable snapshot of all currently set dynamic properties. | – | immutable property map copy | – |
| `<T> void registerService(Class<T> serviceType, T instance)` | Registers a typed subsystem service instance in the engine service locator. | `serviceType`: interface or base class key<br>`instance`: service implementation instance | – | – |
| `<T> T getService(Class<T> serviceType)` | Retrieves a registered service instance, or `null` if no service is registered for `serviceType`. | `serviceType`: interface or base class key | registered service instance or `null` | – |
| `<T> T requireService(Class<T> serviceType)` | Retrieves a registered service instance, throwing `IllegalStateException` if absent. | `serviceType`: interface or base class key | registered service instance | – |
| `boolean hasService(Class<?> serviceType)` | Returns whether a service is currently registered for `serviceType`. | `serviceType`: interface or base class key | `true` if registered | – |
| `void unregisterService(Class<?> serviceType)` | Unregisters a previously registered service type. | `serviceType`: interface or base class key | – | – |

## `EngineApplication`

```text
final class EngineApplication implements AutoCloseable
```

Top-level KAGAYAKI runtime coordinator managing initialization, the deterministic fixed-timestep update loop, 2D/3D render pipeline switching, input routing, Dual-Window Studio coordination, and Standalone Game execution.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineApplication(EngineConfig config)` | Creates an `EngineApplication` from the given runtime configuration. | `config`: immutable engine configuration | – |
| `EngineApplication(EngineConfig config, StudioBridge studioBridge)` | Creates an `EngineApplication` with an optional explicitly supplied `StudioBridge`. | `config`: immutable engine configuration<br>`studioBridge`: optional studio bridge (if `null` in studio mode, loaded dynamically if present) | – |
| `EngineApplication(EngineConfig config, StudioBridge studioBridge, GameHost gameHost)` | Creates an `EngineApplication` with optional explicit `StudioBridge` and `GameHost`. | `config`: immutable engine configuration<br>`studioBridge`: optional studio bridge<br>`gameHost`: optional game host | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void initialize()` | Initializes windows (unless headless), input bindings, active render pipeline, and optional Studio bridge. | – | – | – |
| `void setStartupOverlay(StartupOverlay overlay)` | Installiert den Startbildschirm (`#5621d`); muss vor `initialize()` aufgerufen werden. Er wird ab dem ersten gerenderten Frame nach der Fenstererzeugung gezeichnet und blockiert weder Simulation noch Eingabe. | `overlay`: Startbildschirm oder `null` für keinen | – | – |
| `StartupOverlay getStartupOverlay()` | Liefert den installierten Startbildschirm. | – | Startbildschirm oder `null` | – |
| `void run()` | Runs the main fixed-timestep and render loop until quit or smoke-test completion. | – | – | – |
| `void stepOnce(double realDeltaSeconds)` | Executes a single frame iteration (event polling, fixed-timestep simulation, and rendering). Exposed publicly for deterministic headless tests and external drivers. | `realDeltaSeconds`: elapsed wall-clock time since the previous frame | – | – |
| `void setOrientation(ScreenOrientation target)` | Wechselt zwischen Quer- und Hochformat (`#5592`); Skript- und Dialogzustand bleiben unberührt. | `target`: neue Ausrichtung | – | – |
| `void switchRenderPipeline(RenderMode mode)` | Switches the active rendering backend between `RenderMode#MODE_2D` and `RenderMode#MODE_3D`. | `mode`: target render mode | – | – |
| `void addUpdatable(EngineApplication.Updatable updatable)` | Registers a fixed-timestep `Updatable` callback. | `updatable`: updatable component | – | – |
| `void registerFrameArena(FrameLinearArena arena)` | Registers a frame arena that is automatically reset at the end of every fixed-timestep tick (`#3426`). | `arena`: frame arena (confined arenas must be owned by the engine loop thread) | – | – |
| `void unregisterFrameArena(FrameLinearArena arena)` | Unregisters a previously registered frame arena. | `arena`: frame arena | – | – |
| `void removeUpdatable(EngineApplication.Updatable updatable)` | Removes a previously registered `Updatable`. | `updatable`: updatable component | – | – |
| `EngineAPI getApi()` | Returns the core engine API facade. | – | core engine API facade | – |
| `SceneGraph getSceneGraph()` | Returns the root scene graph. | – | root scene graph | – |
| `WindowManager getWindowManager()` | Returns the GLFW window manager. | – | GLFW window manager | – |
| `IRenderPipeline getActivePipeline()` | Returns the currently active render pipeline. | – | currently active render pipeline | – |
| `boolean isInitialized()` | Returns whether `initialize()` has completed. | – | `true` if `initialize()` has completed | – |
| `ThreadAffinity.Result getRenderThreadAffinity()` | Returns the `ThreadAffinity.Result` recorded for the render/main thread during `initialize()` (`#3444`), or `null` before initialization. | – | render thread affinity result or `null` | – |
| `GameHost getGameHost()` | Returns the active `GameHost`. | – | active `GameHost`, or `null` if no project host was loaded | – |
| `void close()` | – | – | – | – |

## `EngineApplication.Updatable`

```text
static interface EngineApplication.Updatable
```

Functional hook for fixed-timestep engine subsystems.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double fixedDeltaSeconds)` | Advances subsystem state by a deterministic fixed timestep. | `fixedDeltaSeconds`: fixed delta in seconds (`1.0 / 60.0`) | – | – |

## `EngineCommand`

```text
interface EngineCommand
```

Reversible command contract for Studio editing and engine state mutations managed by `CommandStack`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String description()` | Returns a concise human-readable description of this command for undo/redo history UI. | – | command description | – |
| `void execute()` | Applies (or re-applies) the command action. | – | – | – |
| `void undo()` | Reverts the changes previously applied by `execute()`. | – | – | – |

## `EngineConfig`

```text
final record EngineConfig
```

Immutable runtime configuration for the KAGAYAKI engine.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `engineMode` | `EngineMode` | execution mode (`EngineMode#STUDIO_DUAL_WINDOW` or `EngineMode#STANDALONE_GAME`) |
| `renderModeName` | `String` | active render backend mode (`"2D"` or `"3D"`) |
| `projectDir` | `Path` | root directory of the active `.vjava` project |
| `logicalWidth` | `int` | logical canvas width (default `1920`) |
| `logicalHeight` | `int` | logical canvas height (default `1080`) |
| `vsync` | `boolean` | whether vertical synchronization is enabled (default `true`) |
| `targetFps` | `int` | render frame cap when VSync is disabled (default `120`) |
| `smokeTest` | `boolean` | whether to run automated initialization/smoke verification and exit cleanly |
| `headless` | `boolean` | whether to skip creating native GLFW/OpenGL windows |
| `vpakKey` | `String` | optional decryption key for encrypted `.vpak` archives |
| `startLabel` | `String` | label the game starts at instead of the main menu (empty: normal start, `#5286`) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_LOGICAL_WIDTH` | `int` | `1920` | Default logical canvas width (16:9 HD). |
| `DEFAULT_LOGICAL_HEIGHT` | `int` | `1080` | Default logical canvas height (16:9 HD). |
| `DEFAULT_TARGET_FPS` | `int` | `120` | Default render frame rate target. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineConfig(EngineMode engineMode, String renderModeName, Path projectDir, int logicalWidth, int logicalHeight, boolean vsync, int targetFps, boolean smokeTest, boolean headless)` | Backwards-compatible 9-argument constructor without a decryption key. | `engineMode`: execution mode<br>`renderModeName`: active render backend mode<br>`projectDir`: project root directory<br>`logicalWidth`: logical canvas width<br>`logicalHeight`: logical canvas height<br>`vsync`: whether vertical synchronization is enabled<br>`targetFps`: render frame cap<br>`smokeTest`: whether smoke test mode is enabled<br>`headless`: whether headless mode is enabled | – |
| `EngineConfig(EngineMode engineMode, String renderModeName, Path projectDir, int logicalWidth, int logicalHeight, boolean vsync, int targetFps, boolean smokeTest, boolean headless, String vpakKey)` | Backwards-compatible 10-argument constructor without a start label. | `engineMode`: execution mode<br>`renderModeName`: active render backend mode<br>`projectDir`: project root directory<br>`logicalWidth`: logical canvas width<br>`logicalHeight`: logical canvas height<br>`vsync`: whether vertical synchronization is enabled<br>`targetFps`: render frame cap<br>`smokeTest`: whether smoke test mode is enabled<br>`headless`: whether headless mode is enabled<br>`vpakKey`: decryption key for `.vpak` archives | – |
| `EngineConfig(EngineMode engineMode, String renderModeName, Path projectDir, int logicalWidth, int logicalHeight, boolean vsync, int targetFps, boolean smokeTest, boolean headless, String vpakKey, String startLabel)` | Compact canonical constructor enforcing invariants and normalizing defaults. | `engineMode`<br>`renderModeName`<br>`projectDir`<br>`logicalWidth`<br>`logicalHeight`<br>`vsync`<br>`targetFps`<br>`smokeTest`<br>`headless`<br>`vpakKey`<br>`startLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EngineConfig defaults()` | Returns an `EngineConfig` populated with standard defaults. | – | default engine configuration | – |
| `static EngineConfig.Builder builder()` | Creates a new mutable `Builder` initialized with engine defaults. | – | new config builder | – |
| `EngineConfig.Builder toBuilder()` | Creates a `Builder` pre-populated with values from this configuration. | – | builder initialized from this config | – |
| `static EngineConfig fromArgs(String[] args)` | Parses command-line arguments into an immutable `EngineConfig`. Supported flags include: `--studio`, `--standalone [projectDir]`, `--project <dir>`, `--mode <2D\|3D>`, `--render-mode <2D\|3D>`, `--2d`, `--3d`, `--width <px>`, `--height <px>`, `--vsync`, `--no-vsync`, `--fps <n>`, `--target-fps <n>`, `--smoke-test`, `--headless`. | `args`: CLI argument array (may be `null` or empty) | parsed engine configuration | – |
| `boolean isStudioMode()` | Returns whether the engine is running in Dual-Window Studio mode. | – | `true` for `EngineMode#STUDIO_DUAL_WINDOW` | – |
| `boolean isStandaloneMode()` | Returns whether the engine is running in Standalone Game mode. | – | `true` for `EngineMode#STANDALONE_GAME` | – |
| `boolean is3DMode()` | Returns whether the configured render mode is `"3D"`. | – | `true` when `"3D"` is selected | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `EngineMode engineMode()` | – | – | – | – |
| `String renderModeName()` | – | – | – | – |
| `Path projectDir()` | – | – | – | – |
| `int logicalWidth()` | – | – | – | – |
| `int logicalHeight()` | – | – | – | – |
| `boolean vsync()` | – | – | – | – |
| `int targetFps()` | – | – | – | – |
| `boolean smokeTest()` | – | – | – | – |
| `boolean headless()` | – | – | – | – |
| `String vpakKey()` | – | – | – | – |
| `String startLabel()` | – | – | – | – |

## `EngineConfig.Builder`

```text
static final class EngineConfig.Builder
```

Fluent builder for creating immutable `EngineConfig` instances.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `EngineConfig.Builder engineMode(EngineMode engineMode)` | Sets the execution mode. | `engineMode`: studio or standalone mode | this builder | – |
| `EngineConfig.Builder renderModeName(String renderModeName)` | Sets the render mode name (`"2D"` or `"3D"`). | `renderModeName`: render mode string | this builder | – |
| `EngineConfig.Builder projectDir(Path projectDir)` | Sets the project root directory. | `projectDir`: path to the project directory | this builder | – |
| `EngineConfig.Builder logicalWidth(int logicalWidth)` | Sets the logical render width. | `logicalWidth`: width in logical pixels | this builder | – |
| `EngineConfig.Builder logicalHeight(int logicalHeight)` | Sets the logical render height. | `logicalHeight`: height in logical pixels | this builder | – |
| `EngineConfig.Builder vsync(boolean vsync)` | Sets whether vertical sync is enabled. | `vsync`: VSync toggle | this builder | – |
| `EngineConfig.Builder targetFps(int targetFps)` | Sets the target frame rate limit. | `targetFps`: target FPS | this builder | – |
| `EngineConfig.Builder smokeTest(boolean smokeTest)` | Sets whether automated smoke-test mode is enabled. | `smokeTest`: smoke test flag | this builder | – |
| `EngineConfig.Builder headless(boolean headless)` | Sets whether headless execution (no GLFW window) is enabled. | `headless`: headless flag | this builder | – |
| `EngineConfig.Builder vpakKey(String vpakKey)` | Sets the optional decryption key for encrypted `.vpak` archives. | `vpakKey`: decryption key string (empty or `null` when unused) | this builder | – |
| `EngineConfig.Builder startLabel(String startLabel)` | Sets the label the game starts at instead of showing the main menu (`#5286`). | `startLabel`: label name (empty or `null` for the normal start) | this builder | – |
| `EngineConfig build()` | Builds an immutable `EngineConfig`. | – | validated engine configuration | – |

## `EngineEvent`

```text
interface EngineEvent
```

Marker and timing contract for all events dispatched through `EngineEventBus`. Implementations should be immutable value types or records representing a single engine, UI, or gameplay occurrence.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long timestampNanos()` | Returns the monotonic timestamp in nanoseconds when this event was created. | – | event timestamp in nanoseconds from `System#nanoTime()` | – |

## `EngineEventBus`

```text
final class EngineEventBus
```

Thread-safe typed publish/subscribe event bus supporting priority-ordered dispatch and per-listener exception isolation. Listeners with higher numeric `priority` values are invoked first; listeners with equal priority preserve their registration order. Exceptions thrown by one listener are caught (and logged if an `EngineLogger` was supplied) so remaining listeners still receive the event.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineEventBus()` | Creates an `EngineEventBus` without an attached `EngineLogger`. | – | – |
| `EngineEventBus(EngineLogger logger)` | Creates an `EngineEventBus` that logs listener exceptions to the supplied logger. | `logger`: engine logger for reporting listener failures (must not be null) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<EngineLogger> getLogger()` | Returns the optional logger used to record listener exceptions during dispatch. | – | optional `EngineLogger` | – |
| `<T extends EngineEvent> EventSubscription subscribe(Class<T> eventType, Consumer<T> listener)` | Subscribes a listener for events assignable to `eventType` with default priority `0`. | `eventType`: event class or interface to observe<br>`listener`: callback invoked when matching events are published | subscription handle for cancelling registration | – |
| `<T extends EngineEvent> EventSubscription subscribe(Class<T> eventType, Consumer<T> listener, int priority)` | Subscribes a listener for events assignable to `eventType` with an explicit dispatch priority. | `eventType`: event class or interface to observe<br>`listener`: callback invoked when matching events are published<br>`priority`: dispatch priority (higher values execute first) | subscription handle for cancelling registration | – |
| `void publish(EngineEvent event)` | Publishes `event` synchronously to all matching active listeners in priority order. | `event`: event instance to dispatch (must not be null) | – | – |
| `int listenerCount(Class<? extends EngineEvent> eventType)` | Returns the number of currently active listeners registered directly for `eventType`. | `eventType`: exact event class or interface key | active listener count | – |
| `void clear()` | Removes all registered listeners and marks all outstanding `EventSubscription`s inactive. | – | – | – |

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

## `FovSensitivity`

```text
final record FovSensitivity
```

Blickempfindlichkeit getrennt nach Hüftfeuer, Zoom und freier Kamera, angepasst an das Sichtfeld (`#2492`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseFovDegrees` | `float` | Sichtfeld ohne Zoom |
| `hipFire` | `float` | Faktor ohne Zoom |
| `aimDownSights` | `float` | Faktor im Zoom |
| `freeCamera` | `float` | Faktor der freien Kamera |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FovSensitivity(float baseFovDegrees, float hipFire, float aimDownSights, float freeCamera)` | Prüft das Basis-Sichtfeld. | `baseFovDegrees`<br>`hipFire`<br>`aimDownSights`<br>`freeCamera` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float scale(float delta, FovSensitivity.Mode mode, float fovDegrees)` | Skaliert ein Maus- oder Stick-Delta. | `delta`: Rohdelta<br>`mode`: Kameramodus<br>`fovDegrees`: aktuelles Sichtfeld, wird auf `[1, 179]` begrenzt | skaliertes Delta | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float baseFovDegrees()` | – | – | – | – |
| `float hipFire()` | – | – | – | – |
| `float aimDownSights()` | – | – | – | – |
| `float freeCamera()` | – | – | – | – |

## `FovSensitivity.Mode`

```text
static final enum FovSensitivity.Mode
```

Kameramodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HIP_FIRE` | Ohne Zoom. |
| `AIM_DOWN_SIGHTS` | Gezoomt zielen. |
| `FREE_CAMERA` | Freie Kamera. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FovSensitivity.Mode[] values()` | – | – | – | – |
| `static FovSensitivity.Mode valueOf(String name)` | – | `name` | – | – |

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

## `GazeAwayPause`

```text
final class GazeAwayPause
```

Hält den Auto-Timer an, wenn der Blick länger als 1,2 s neben dem Bildschirm liegt (`#2570`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GazeAwayPause()` | Erzeugt den Zustand mit leerem Timer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(boolean offScreen, double dtSeconds)` | Einmal pro Tick aufrufen. | `offScreen`: Blick neben dem Bildschirm<br>`dtSeconds`: Tick-Dauer | – | – |
| `boolean isPaused()` | Liefert den Pausenzustand. | – | ob angehalten ist | – |
| `double autoSeconds()` | Liefert den Timerstand. | – | gezählte Sekunden | – |

## `GazeDensityGrid`

```text
final class GazeDensityGrid
```

Dichtekarte der Blickpunkte in 1920×1080 (`#2538`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WIDTH` | `int` | `1920` | Breite des Rasters. |
| `HEIGHT` | `int` | `1080` | Höhe des Rasters. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GazeDensityGrid()` | Erzeugt ein leeres Raster. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(float x, float y)` | Trägt eine Probe als weichen Fleck ein; Punkte außerhalb entfallen. | `x`: Blick X<br>`y`: Blick Y | – | – |
| `float[] export()` | Liefert eine Kopie der Zellen, zeilenweise. | – | `WIDTH * HEIGHT` Werte | – |

## `GazeScrollMenu`

```text
final class GazeScrollMenu
```

Auswahl der Dwell-Aktion über ein kleines Menü (`#2548`). Im Modus `Mode#SCROLL` verschiebt die senkrechte Blickposition die Liste, statt zu klicken.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GazeScrollMenu()` | Erzeugt das Menü mit Linksklick als Vorgabe. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void select(GazeScrollMenu.Mode selected)` | Wählt die Aktion. | `selected`: gewählte Aktion | – | – |
| `GazeScrollMenu.Mode mode()` | Liefert: gewählte Aktion. | – | gewählte Aktion | – |
| `float scrollDelta(float gazeY, float viewTop, float viewHeight, double dtSeconds)` | Liefert: Scroll-Strecke in Pixeln: negativ am oberen Rand, positiv am unteren, sonst `0`. | `gazeY`: Blickposition<br>`viewTop`: Oberkante der Liste<br>`viewHeight`: Höhe der Liste<br>`dtSeconds`: Zeit seit dem letzten Aufruf | Scroll-Strecke in Pixeln: negativ am oberen Rand, positiv am unteren, sonst `0` | – |

## `GazeScrollMenu.Mode`

```text
static final enum GazeScrollMenu.Mode
```

Wählbare Aktionen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_CLICK` | Linksklick. |
| `RIGHT_CLICK` | Rechtsklick. |
| `DOUBLE_CLICK` | Doppelklick. |
| `SCROLL` | Blickgesteuertes Scrollen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GazeScrollMenu.Mode[] values()` | – | – | – | – |
| `static GazeScrollMenu.Mode valueOf(String name)` | – | `name` | – | – |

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

## `GyroCalibrator`

```text
final class GyroCalibrator
```

Misst in Ruhephasen den Nullpunktfehler des Gyroskops und speichert ihn je Controller (`#2457`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GyroCalibrator()` | Erstellt den Kalibrator ohne gespeicherte Werte. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vector3f process(String controllerId, Vector3f rate, double dtSeconds)` | Verarbeitet eine Messung und liefert die bereinigte Drehrate. | `controllerId`: UUID des Controllers<br>`rate`: Rohwerte in rad/s<br>`dtSeconds`: Abstand zur vorigen Messung | Rohwerte abzüglich des bekannten Nullpunktfehlers | – |
| `Vector3f bias(String controllerId)` | Liefert den gespeicherten Fehler. | `controllerId`: UUID | Nullpunktfehler, null ohne Messung | – |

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

## `GyroPointer`

```text
final class GyroPointer
```

Zeigersteuerung allein durch Kippen des Controllers, mit Zentriertaste (`#2476`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GyroPointer(float width, float height, float pixelsPerRadian)` | Erstellt den Zeiger in der Bildmitte. | `width`: logische Breite<br>`height`: logische Höhe<br>`pixelsPerRadian`: Weg je Bogenmaß Drehung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vector2f move(float yawDelta, float pitchDelta)` | Bewegt den Zeiger. | `yawDelta`: Drehung seit dem letzten Aufruf in Bogenmaß, positiv nach rechts<br>`pitchDelta`: Neigung in Bogenmaß, positiv nach oben | neue Position, auf den Bildschirm begrenzt | – |
| `void recenter()` | Setzt den Zeiger in die Bildmitte. | – | – | – |
| `Vector2f position()` | Liefert die Position. | – | Kopie der Position | – |

## `GyroRollYawMix`

```text
final class GyroRollYawMix
```

Mischt Yaw (Lenkrad) und Roll (Steuerhorn) zur horizontalen Drehung (`#2545`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GyroRollYawMix(float mix)` | Erzeugt die Instanz. | `mix`: `0` = nur Yaw, `1` = nur Roll | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setMix(float mix)` | Legt die Mischung fest. | `mix`: Anteil von Roll in `[0, 1]` | – | – |
| `float mix()` | Liefert: Anteil von Roll. | – | Anteil von Roll | – |
| `float horizontal(float yawDegrees, float rollDegrees)` | Liefert: horizontale Drehung in Grad. | `yawDegrees`: Drehung um die Hochachse<br>`rollDegrees`: Kippen um die Blickachse | horizontale Drehung in Grad | – |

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

## `HapticClip`

```text
final class HapticClip
```

Haptik-Sequenz aus einer `.vhap`-Datei im JSON-Format (`#2473`): Stützpunkte für beide Motoren, zwischen denen linear interpoliert wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HapticClip parse(String json)` | Liest eine Sequenz. | `json`: Inhalt der Datei, etwa `{"keys":[{"ms":0,"low":1,"high":0}]}` | Sequenz | `IllegalArgumentException`: bei leeren, ungeordneten oder ungültigen Stützpunkten |
| `int durationMillis()` | Liefert die Dauer. | – | Zeit des letzten Stützpunkts in Millisekunden | – |
| `float[] sample(double ms)` | Liefert die Motorstärken zu einem Zeitpunkt. | `ms`: Zeit seit Beginn | `[low, high]`, nach dem Ende und davor `0` | – |

## `HapticClip.Key`

```text
static final record HapticClip.Key
```

Stützpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ms` | `int` | Zeit seit Beginn |
| `low` | `float` | großer Motor in `[0, 1]` |
| `high` | `float` | kleiner Motor in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Key(int ms, float low, float high)` | – | `ms`<br>`low`<br>`high` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int ms()` | – | – | – | – |
| `float low()` | – | – | – | – |
| `float high()` | – | – | – | – |

## `HeadsetWatcher`

```text
final class HeadsetWatcher
```

Meldet Wechsel des Headset-Bits an den `EngineEventBus` (`#2584`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeadsetWatcher(EngineEventBus bus)` | Erzeugt die Instanz. | `bus`: Ereignisbus | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(boolean headsetBit)` | Wertet das Bit eines Reports aus. | `headsetBit`: aktueller Zustand | – | – |

## `HoldToTrigger`

```text
final class HoldToTrigger
```

Kritische Kurzbefehle lösen erst nach durchgehendem Halten aus (`#2535`). Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_HOLD_MS` | `long` | `400` | Standard-Haltedauer. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HoldToTrigger()` | Erstellt die Sperre mit 400 ms. | – | – |
| `HoldToTrigger(long holdMs)` | Erstellt die Sperre. | `holdMs`: Haltedauer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(boolean held, long timeMs)` | Verarbeitet den Zustand. | `held`: Taste oder Akkord vollständig gehalten<br>`timeMs`: monotone Zeit | `true` einmal je Halten, sobald die Dauer erreicht ist | – |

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

## `HotasThrottleMapper`

```text
final record HotasThrottleMapper
```

Schubregler mit Nullpunkt-Raste, Schubumkehr und Nachbrenner sowie Dreh-Seitenruder (`#2483`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `reverseDetent` | `float` | Rohwert der Raste in `(-1, 1)` |
| `detentZone` | `float` | Totzone beiderseits der Raste |
| `afterburner` | `float` | Vorwärtsschub, ab dem der Nachbrenner zündet, in `(0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotasThrottleMapper(float reverseDetent, float detentZone, float afterburner)` | Prüft die Wertebereiche. | `reverseDetent`<br>`detentZone`<br>`afterburner` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HotasThrottleMapper.Thrust thrust(float raw)` | Wertet den Schubregler aus. | `raw`: Rohwert in `[-1, 1]` | Schub | – |
| `static float rudder(float raw, float deadzone)` | Bereinigt die Drehachse des Sticks (Seitenruder). | `raw`: Rohwert in `[-1, 1]`<br>`deadzone`: Totzone in `[0, 1)` | Seitenruder in `[-1, 1]` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float reverseDetent()` | – | – | – | – |
| `float detentZone()` | – | – | – | – |
| `float afterburner()` | – | – | – | – |

## `HotasThrottleMapper.Thrust`

```text
static final record HotasThrottleMapper.Thrust
```

Ausgewerteter Schub.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `forward` | `float` | Vorwärtsschub in `[0, 1]` |
| `reverse` | `float` | Rückwärtsschub in `[0, 1]` |
| `afterburner` | `boolean` | `true` über der Nachbrenner-Schwelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Thrust(float forward, float reverse, boolean afterburner)` | – | `forward`<br>`reverse`<br>`afterburner` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float forward()` | – | – | – | – |
| `float reverse()` | – | – | – | – |
| `boolean afterburner()` | – | – | – | – |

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
