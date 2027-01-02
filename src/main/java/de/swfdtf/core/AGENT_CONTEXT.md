# Package `de.swfdtf.core` — AGENT_CONTEXT

## Zweck des Pakets
Zentrales Laufzeit-Fundament von KAGAYAKI: Ausführungsmodi (`STUDIO_DUAL_WINDOW` vs. `STANDALONE_GAME`), unveränderliche Engine-Konfiguration inklusive CLI-Parser, JSON-Projektmetadaten (`project.vjava.json`), Thread-sicheres strukturiertes Logging, deterministische 60-Hz-Simulationsuhr, zentralisiertes GLFW-Input-Tracking mit Letterbox-Mausprojektion, öffentliche Skript-/UI-Fassade (`EngineAPI`) mit typisiertem Service-Locator, die Entkopplungsschnittstellen `StudioBridge` (für Studio-Fenster A) und `GameHost` (für Spiel-Laufzeitkoordination in `de.swfdtf.ui`) sowie der Top-Level-Laufzeitkoordinator `EngineApplication`.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.graphics` (`GlfwWindow`, `IRenderPipeline`, `RenderMode`, `RenderPipeline2D`, `RenderPipeline3DStub`, `SceneGraph`, `WindowManager`) in `EngineApplication`
- `de.swfdtf.math` (`Rect2f`) in `EngineApplication`
- `de.swfdtf.core.api` (`IsolatedPlugin`, `PluginContext`, `PluginCapability`, `PluginSecurityException`, `RequiresCapability`) in `PluginModuleLayerLoader`, `PluginBytecodeVerifier`, `CapabilityServiceProxy` (P0-Welle 21)
- Externe Bibliotheken: `org.lwjgl.glfw.*`, `org.lwjgl.opengl.GL11`, `org.lwjgl.system.*` (`InputManager`, `EngineApplication`); `com.google.gson.*` (`ProjectDescriptor`, `KeybindingRemapper`); `org.joml.*` (`ImuFusionEstimator`); `org.lwjgl.glfw.GLFW`-Konstanten auch in `AccessibilityInputBus`; `org.lwjgl.opengl.GL11`/`GL30` (Extension-Abfrage) in `GpuFormatNegotiator`.

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `InputTiming` | `final class` | Vom Spieler gesetzte Doppelklick-, Wiederhol- und Long-Press-Zeiten (0 = Standard); bei eigener Wiederholung verwirft `InputManager` die des Systems, `ScreenManager` erzeugt sie. |
| `EngineMode` | `enum` | Definiert den Laufzeitmodus (`STUDIO_DUAL_WINDOW` für Dual-Window-Entwicklung oder `STANDALONE_GAME` für exportierte Spiele). |
| `EngineConfig` | `record` | Unveränderliche Laufzeitkonfiguration inklusive Validierung, Builder-API und CLI-Argument-Parser (`fromArgs`); `--start-label <name>` startet das Spiel an einem Label statt im Hauptmenü (`#5286`). |
| `EngineConfig.Builder` | `final class` | Fluent-Builder zur Erstellung unveränderlicher `EngineConfig`-Instanzen. |
| `EngineLogger` | `final class` | Thread-sicherer, strukturierter Logger mit begrenztem Ringpuffer (`DEFAULT_CAPACITY = 2000`) und Listener-Fan-Out für Studio-Konsolen. |
| `EngineLogger.Level` | `enum` | Schweregrade für Log-Einträge (`DEBUG`, `INFO`, `WARN`, `ERROR`). |
| `EngineLogger.LogEntry` | `record` | Unveränderlicher strukturierter Log-Eintrag mit Zeitstempel, Level, Kategorie, Nachricht und Einzeilen-Formatierung. |
| `ProjectDescriptor` | `final class` | Gson-serialisierbares Projekt-Metadatenmodell für `project.vjava.json` inklusive Laden, Speichern und Standardwert-Normalisierung. |
| `ProjectDescriptorJson` | `final class` (paketintern) | Reflexionsbasiertes Einlesen für `ProjectDescriptor.parseJson`; der Web-Build ersetzt die Klasse (`#5435`). |
| `EngineVersion` | `final class` | Zentrale Versionskonstanten (`ENGINE_NAME`, `VERSION`, `VJAVA_SPEC_VERSION`) und Banner-/Header-Formatierer. |
| `GameClock` | `final class` | Deterministische 60-Hz-Fixed-Timestep-Uhr (`FIXED_TIMESTEP = 1.0 / 60.0`) mit Frame-Delta-Clamping, Zeit-Skalierung, Pause und FPS-Messung. |
| `InputManager` | `final class` | Zentraler GLFW-Eingabemanager für Tastatur, Modifier, Unicode-Texteingabe, Letterbox-gemappte logische Mauskoordinaten, Scroll-Deltas und Gamepads (inkl. Headless-Test-Hooks). |
| `EngineAPI` | `final class` | Öffentliche Engine-Fassade für `@->{ ... }<<`-Java-Blöcke (`engine`), UI-Screens und Studio-Werkzeuge inklusive Properties und typisiertem Service-Locator. |
| `ScriptFlags` | `final class` | Quelle für `flag("name")` der vJava-DSL (`#5840`): statisch installiert, ohne Quelle sind alle Flags aus; `parser` nutzt sie, ohne von `liveops` abzuhängen. |
| `StudioBridge` | `interface` | Entkopplungsschnittstelle zwischen `EngineApplication` und `StudioWindowController` (`tools`-Paket) zum sauberen Ausschluss in Standalone-Builds; `confirmQuit()` lässt das Studio ein Beenden mit ungespeicherten Änderungen abfangen (`#5455`), `playFromLabel(String)` startet die Spielvorschau an einem Label (`#5253`). |
| `GameHost` | `interface` | Lebenszyklus-Brücke, die `EngineApplication` von Spielablauf, UI-Screens, Audio-Mixing und Skript-Ausführung in `de.swfdtf.ui` (`GameRuntimeCoordinator`) entkoppelt. |
| `SystemGlyphSource` (+ `Holder`) | `@FunctionalInterface` / `final class` | Prozessweit registrierte Quelle für Systemschrift-Fallback (`install`, `installed`, `fontFor`); Implementierung `platform.SystemFontLocator`, Abnehmer `graphics.FontManager` (`#5503`). `GameHost.setPlatformOverlayOpen(boolean)` meldet Plattform-Overlays (`#5497`). |
| `EngineApplication` | `final class` | Top-Level-Laufzeitkoordinator (`AutoCloseable`) für Initialisierung, 60-Hz-Fixed-Timestep-Loop, 2D/3D-Pipeline-Umschaltung, OpenGL-Kontextwechsel zwischen Fenster A/B, Input-Routing, `GameHost`-Lebenszyklus und Dual-Window-/Standalone-Ausführung. |
| `EngineApplication.Updatable` | `@FunctionalInterface` | Funktionaler Callback für deterministische Fixed-Timestep-Subsysteme (`update(double fixedDeltaSeconds)`). |
| `EngineEvent` | `interface` | Basisvertrag für Ereignisse im `EngineEventBus` (`default long timestampNanos()`). |
| `EventSubscription` | `interface` | `AutoCloseable`-Handle zum Prüfen (`isActive()`) und Abbestellen (`unsubscribe()`) eines Listeners. |
| `EngineEventBus` | `final class` | Thread-sicherer typisierter Pub/Sub-Event-Bus mit Prioritätsreihenfolge und Fehlerisolation pro Listener. |
| `EngineCommand` | `interface` | Command-Pattern-Vertrag (`description()`, `execute()`, `undo()`) für rückgängig machbare Editor-/Engine-Aktionen. |
| `CommandStack` | `final class` | Undo-/Redo-Verlauf mit konfigurierbarer Maximaltiefe, `Optional<String>`-Vorschau und Beschreibungsverlauf. |
| `EnginePlugin` | `interface` | Lebenszyklus-Vertrag (`id()`, `displayName()`, `version()`, `onEnable`, `onDisable`) für Engine-Erweiterungen. |
| `PluginRegistry` | `final class` | Registrierungs- und Lebenszyklus-Manager für `EnginePlugin`-Instanzen mit `Optional`-Suche und unveränderlichen Listen. |
| `PluginLoader` | `final class` | Lädt Laufzeit-Plugins dynamisch aus `plugins/*.jar` per `ServiceLoader<EnginePlugin>` mit Fehlerisolation pro JAR. |
| `ResourceProvider` | `interface` | Schreibgeschützte Schnittstelle für datei- oder `.vpak`-gestützten Projektressourcenzugriff (`contains`, `readBytes`, `listPaths`, `verifyIntegrity`). |
| `ResponseSpring` | `final class` | Unterbrechbare Apple-Feder (Dämpfung `ζ`, Reaktionszeit `T`): `setTarget` behält Wert und Geschwindigkeit, `setVelocity` für Geschwindigkeitsübergabe, feste 1-ms-Teilschritte, bildratenunabhängig (`#5621d`). |
| `StartupConfig` (+ `ReducedMotion`) | `record` / `enum` | Konfiguration des Startbildschirms (Logo, Titel/Untertitel, Hintergrund, Mindestdauer, Ladebalken, Überspringen-Taste, Reduced Motion); `fromConfigValues` liest die `startup.*`-Einträge des vJava-`startup:`-Blocks (`#5621d`). |
| `StartupOverlay` | `interface` | Entkopplungsschnittstelle des Startbildschirms (`update`, `render`, `isActive`, `reportProgress`, `markLoadingComplete`); `EngineApplication.setStartupOverlay` zeichnet ihn ab dem ersten Frame nach der Fenstererzeugung, `StudioBridge.attachStartupOverlay` gibt ihn an Studio-Fenster A (`#5621d`). |
| `KeybindingRemapper` | `final class` | Konfigurierbares Action-zu-GLFW-Tastenzuordnungssystem mit Sekundär-/Maus-Belegungen, Kontext-Konflikten, Einzeltasten-Reset und lokalisierter Tastenanzeige. |
| `GamepadNavigationRouter` | `final class` | Übersetzt `InputManager`-D-Pad-/Stick-Eingaben inklusive Deadzone und Wiederholungsrate in diskrete `NavigationDirection`-Ereignisse. |
| `InputDeviceAndAccessibilityServices` | `final class` | Input-Puffering (120 ms), Key-Repeat (400/80 ms), Touch-Gesten, Ein-Hand-Profile, QWERTZ/AZERTY/DVORAK-Scancode-Maps, Gamepad-Profile/Haptik, Cursor- & Fokus-Policy sowie `ClipboardBridge`. |
| `InputWorkflowAndMacroServices` | `final class` | Input-Prioritäts-Stack, `.vinput`-Makro-Rekorder/Replay-Player, UI-/Dialog-Input-Guards, Konami-Sequenzdetektor, Radial-Wheel und `VirtualKeyboardState`. |
| `PluginAndRuntimeLifecycleServices` | `final class` | `plugin.json`-Manifest- & Berechtigungsprüfung, fehlertoleranter `PluginLifecycleDispatcher`, DSL-`PluginCommandRouter`, `PluginSerializerRegistry`, UI-Slot-Registry, rotierender Log-Writer (`5 x 5 MiB`), `ShutdownResourceCoordinator` und `ProjectExtensionsPreserver`. |
| `KagayakiException` | `class` | Gemeinsame ungeprüfte Engine-Basisklasse mit Fehlercode für UI-Crash-Grenzen und Subsystem-Ausnahmen. |
| `SaveCorruptionException` | `class` | Spezialisierte `KagayakiException` bei defekten oder schema-inkompatiblen Speicherständen. |
| `RuntimeQualityAndDiagnosticsServices` | `final class` | OpenGL-3.3-Treiber-Diagnose (`NativeDriverDiagnostics`), `--smoke-test`-Watchdog (`SmokeTestWatchdog`), statische Menü-Idle-Wait-Policy, `GameClock`-Modal-Pause-Schutz und SemVer-Deprecation-Policy. |
| `WebAssemblyFeasibilityAnalyzer` | `final class` | Statische WebAssembly-/TeaVM-Portabilitätsprüfung für den headless Kernel inklusive Erfassung aller Abhängigkeiten jenseits LWJGL (`#1018`). |
| `ChaseLevDeque` | `final class` | Lock-freie Chase-Lev-Work-Stealing-Deque (Besitzer `push`/`pop` LIFO, Diebe `steal` FIFO, wachsender Ringpuffer) für das `JobSystem` (`#3425`). |
| `JobSystem` | `final class` | Work-Stealing-Job-System (`Executor`, `AutoCloseable`) mit `ChaseLevDeque` pro Worker, Injektions-Queue, verschachtelten Kind-Jobs, Helping-Wait und Virtual-Thread-Fibers (`#3425`). |
| `JobSystem.JobHandle` | `final class` | Handle eines Jobs mit Kind-Zählung (`isDone()`, `failure()`); Eltern werden erst nach allen Kindern fertig. |
| `JobSystem.Stats` | `record` | Auslastungs-Momentaufnahme (`workerCount`, `executedJobs`, `stolenJobs`, `busyNanos`). |
| `FrameLinearArena` | `final class` | Zero-GC-Bump-Allocator auf einem nativen Off-Heap-Block (`ofConfined`/`ofShared`), Offsets statt Objekte, Reset per `endFrame()` am Tick-Ende (`#3426`). |
| `FrameLinearArena.Mode` | `enum` | Thread-Modell der Arena (`CONFINED`, `SHARED`). |
| `OffHeapBlockPool` | `final class` | Thread-sicherer Pool gleich großer, alignierter Off-Heap-Blöcke (Slab-Reservierung, Freiliste, genullte Ausgabe) — Speicher der ECS-Chunks (`#3426`, `#3423`). |
| `Xxh3` | `final class` | Reine Java-`XXH3-64`-Implementierung (xxHash 0.8, Seed-Variante), geprüft gegen die offiziellen Sanity-Vektoren (`#2227`). |
| `FrameClock` | `final class` | Deterministische Logik-Uhr mit exaktem ganzzahligem Akkumulator (`ns × Tickrate`), Max-Ticks pro Frame, `alpha()`, `droppedTicks()` (`#2227`). |
| `TextureBudgetPolicy` | `final class` | Texturbudget: Mip-Auswahl je Textur gegen ein Geräte-Limit, Protokoll verkleinerter Assets (`#5483`). |
| `TextureBudgetPolicy.Decision` | `record` | Zielgröße, Quellgröße und `mipSkip` einer Textur (`#5483`). |
| `LowMemoryProfile` | `record` | Grenzen für 512-MB-Geräte (`MB_512`): Texturkante, Textur-Cache, Audio-Vorpuffer; als Service registriert, von `ui.GameRuntimeCoordinator` angewendet (`#5581`). |
| `PlatformDefaults` | `record` | Plattformabhängige Startwerte (Textgeschwindigkeit, Schriftfaktor, Lautstärken); `resolve` nutzt Service oder `SafeAreaProvider`, Anwendung nur beim Erststart in `parser.ScriptSession` (`#5593`). |
| `ScreenOrientation` | `enum` | Quer-/Hochformat; Wechsel über `EngineApplication.setOrientation`, Meldung an `GameHost.onOrientationChanged` (`#5592`). |
| `PortraitLayout` | `record` | Hochformat-Geometrie: Bühne oben, Textbox unten (`#5592`). |
| `DeviceTierClassifier` (+ `Tier`, `Profile`) | `final class` / `enum` / `record` | Geräteklassen-Einstufung LOW/MID/HIGH aus GPU-Kennung, physischem Speicher und Kurzbenchmark (`cpuBenchmark`, Bestwert aus drei Läufen); `classify` ist rein (`#5540`). |
| `QualityPreset` | `record` | Startwerte je Geräteklasse für Auflösungsskala, Partikeldichte und Nachbearbeitung; `withOverrides` für Spieler-Überschreibungen (`#5541`). |
| `StaticPluginRegistry` | `final class` | Feste Plugin-Fabriken statt `ServiceLoader` für AOT-Ziele, ohne Reflexion; Kennungsprüfung und `registerAll` (`#5550`). |
| `DynamicCodegenPolicy` (+ `Scope`) | `final class` / `interface` | Welle K-16 (`#5522`): simulierter No-JIT-Modus. `simulateNoJit()` als try-with-resources-Bereich, `requireAllowed(operation)` verbietet dynamische Codegenerierung (In-Memory-javac in `JavaBlockCompiler`, Bytecode-Definition in `VJavaBytecodeEmitter`). Vorkompilierter Bytecode und der Interpreter bleiben erlaubt. |
| `StartupArchive` | `record` | AppCDS-Startabbild: `dumpOptions`, `useOptions`, `launchOptions` für `-XX:ArchiveClassesAtExit` / `-XX:SharedArchiveFile` (`#5552`). CRaC ist nicht enthalten. |
| `ScriptTextNormalizer` | `final class` | `.vjava`-Normalisierung: UTF-8, BOM entfernt, CRLF/CR zu LF (`#5501`). |
| `JumpSafeClock` | `final class` | Monotone Uhr über `LongSupplier`, absorbiert Rückwärtssprünge (`#5500`). |
| `PlatformConfigMerger` | `final class` | Effektivwerte je Plattform aus Basiswerten und `[platform.*]`-Abschnitten (`#5484`). |
| `StateHashDivergence` | `final class` | Erster divergierender Tick und erste abweichende Variable zweier Läufe (`#5499`). |
| `InputReplayStream` | `final class` | Tick-genaue Aufzeichnung von Inputs, Choice-Indizes und PRNG-Abrufen (`Kind`, `Event`) mit kompaktem `KIR1`-Binärformat (`#2227`). |
| `DeterministicGameLoop` | `final class` | Headless Game-Loop aus `FrameClock` + `InputReplayStream` (Aufnahme/Wiedergabe, SplitMix64-PRNG mit Desync-Erkennung, XXH3-64-State-Hash pro Tick) (`#2227`). |
| `DeterministicGameLoop.Simulation` / `LiveInput` / `TickContext` | `interface` / `@FunctionalInterface` / `final class` | Spiellogik-Vertrag (`step`, `snapshot`), Live-Input-Quelle und Tick-Kontext (`inputs`, `choice`, `nextLong`, `nextInt`). |
| `ShaderDialect` | `enum` | Shader-Dialekt eines Render-Backends (`GLSL_330_CORE`, `GLSL_300_ES`, `GLSL_300_ES_WEBGL2`, `GLSL_450_VULKAN` für `graphics.VulkanRenderDevice`, P0-Welle 18, `WGSL` für `web.gpu.WebGpuRenderDevice`, `#5514`) mit Präambel und `mediump`-Flag (`#5423`, `#5426`, `#4627`). |
| `RenderTargetFormat` | `enum` | Pixelformat eines Render-Targets (`RGBA8`, `RGBA16F`) (`#5423`, `#5425`). |
| `RenderBlendMode` | `enum` | Mischmodus (`REPLACE`, `PREMULTIPLIED_ALPHA`, `ADDITIVE`) für vormultiplizierte Farben (`#5423`). |
| `RenderTarget` | `final class` | Farbziel (Ursprung unten links) mit formatgenauer Quantisierung (8 Bit bzw. FP16) und `toRgba8()` / `upload(byte[])` für GPU-Backends (`#5423`, `#5436`). |
| `HalfPrecision` | `final class` | Paketintern: FP16-Rundung ohne `Float.floatToFloat16` (TeaVM-tauglich, bitgleich zum JDK) (`#5436`). |
| `RenderCommandBuffer` | `final class` | Backend-neutraler Befehlspuffer (`clear`, `viewport`, `scissor`, `blend`, `drawTriangles`) (`#5423`). |
| `RenderCommandBuffer.Command` / `Clear` / `Viewport` / `Scissor` / `Blend` / `DrawTriangles` | `sealed interface` / `record` | Aufgezeichnete Befehle des Puffers. |
| `RenderDevice` | `interface` | Render-Geräte-Abstraktion: Command-Buffer-Submit, Target-Erzeugung, Formatprüfung, Shader-Dialekt-Übersetzung (`#5423`). |
| `SoftwareRasterizer` | `final class` | Headless Referenz-Rasterisierer (Top-Left-Regel, baryzentrische Interpolation, Scissor, Blending, optionale FP16-`mediump`-Fragmentfarben) (`#5423`). |
| `Gl33RenderDevice` | `final class` | GL-3.3-Core-Backend (headless auf `SoftwareRasterizer`, `RGBA16F` renderbar, max. 16384) (`#5423`). |
| `NativeGlRenderDevice` | `final class` | Echtes OpenGL-Backend (`#3226`): Command-Buffer auf der GPU in Offscreen-FBO (`RGBA8`/`RGBA16F`), Rücklesen per `glReadPixels` (GPU-Frame-Capture); aktueller GL-Kontext erforderlich, Beleg `src/gpuTest/.../GpuImageRegressionTest`. |
| `Gles3RenderDevice` | `final class` | GLES-3.0-Backend (`mediump`, kein `RGBA16F`, max. 4096) (`#5423`). |
| `WebGl2RenderDevice` | `final class` | WebGL-2-Backend (`mediump`, kein `RGBA16F`, max. 4096) (`#5423`). |
| `VfsSource` | `interface` | Einheitliche VFS-Quelle (`exists`, `read`, `list`, optional `write`/`delete`) (`#5424`). |
| `DirectoryVfsSource` | `final class` | Verzeichnisquelle mit Wurzel-Ausbruchsschutz und atomarem Schreiben (`#5424`). |
| `InMemoryVfsSource` | `final class` | Thread-sichere Speicherquelle (Web-Speicher, Fallback ohne Schreibzugriff) (`#5424`, `#5425`). |
| `HttpVfsSource` | `final class` | Schreibgeschützte Web-Fetch-Quelle mit austauschbarem Transport und Cache (`#5424`). |
| `HttpVfsSource.Fetcher` | `@FunctionalInterface` | Transport eines GET-Abrufs (`Optional<byte[]> fetch(URI)`, leer bei 404). |
| `VirtualFileSystem` | `final class` | VFS mit Mount-Schemata `res://`, `user://`, `cache://`, Overlay-Vorrang, Pfadnormalisierung (`#5424`). |
| `VirtualFileSystem.Location` | `record` | Zerlegte VFS-Adresse (`scheme`, `path`). |
| `VfsPlatformPaths` | `record` | Physische Orte hinter `user://`/`cache://` inkl. Desktop-Konventionen für macOS/Windows/Linux (`#5424`). |
| `FrameDriver` | `interface` | Invertierte Hauptschleife: Treiber ruft pro Frame einen `FrameCallback` (`#5427`). |
| `FrameDriver.FrameCallback` | `@FunctionalInterface` | Frame-Rückruf (`boolean onFrame(long timestampNanos)`). |
| `BlockingLoopFrameDriver` | `final class` | Desktop-Treiber: blockierende Schleife mit Deadline-Pacing, injizierbarer Uhr/Schlaffunktion (`#5427`). |
| `HostCallbackFrameDriver` | `final class` | Host-getriebener Treiber für `requestAnimationFrame` (ms), `CADisplayLink` (s), `Choreographer` (ns) (`#5427`). |
| `FrameStepper` | `final class` | Treiberunabhängiger Frame-Rückruf: Zeitstempel → Deltas → `FrameClock`/`DeterministicGameLoop`, Halb-Tick-Phasenversatz (`#5427`). |
| `FrameStepper.Listener` | `interface` | Logik-/Render-Rückruf (`tick`, `render`). |
| `InputActionContext` | `sealed interface` | Gemeinsamer Vertrag von Action-Sets und Layern (`name`, `priority`, `bindings`, `consumesInput`) (`#2422`). |
| `InputActionSet` / `InputActionSet.Builder` | `record` / `final class` | Gestapelter Input-Kontext (Gameplay, UI, Fahrzeug, Dialog), durchlässig oder blockierend (`#2422`). |
| `InputActionLayer` / `InputActionLayer.Builder` | `record` / `final class` | Additiver Layer über einem Eltern-Set, überschattet nur eigene Aktionen (z. B. `AimingLayer`) (`#2422`). |
| `InputActionStack` | `final class` | Deterministische Auflösung (Priorität, Push-/Aktivierungsreihenfolge, Überschattung, Consume, Blockierung) inkl. Flanken; `ControlReader` (Map/`InputManager`), `ResolvedAction`, `Resolution` (`#2422`). |
| `InputFrameSnapshot` | `record` | Tickgestempelter Input-Zustand: 64-Bit-Maske, 16-Bit-quantisierte Achsen, CRC32, Binärformat (`#2423`). |
| `InputSnapshotRingBuffer` | `final class` | Allokationsfreier Ringpuffer (Standard 64 Ticks) für Rollback/Lockstep/Replay, Serialisierung `KIRB` (`#2423`). |
| `ImuFusionEstimator` / `ImuFusionEstimator.Config` | `final class` / `record` | 6-DoF-Madgwick-Filter (JOML `Quaternionf`) mit Stillstands-Bias-Schätzung, adaptiver Verstärkung, Welt-/Player-Space (`#2426`). |
| `AccessibilityInputBus` | `final class` | Barrierefreiheits-Input-SPI: übersetzt `VirtualAction`s (`TAP`/`PRESS`/`RELEASE`) aus `VirtualActionSource`s in virtuelles Gamepad + Standardtasten des `InputManager`; von `EngineApplication.stepOnce` gepumpt, wenn als Dienst registriert (`#2427`). |
| `RenderSnapshot` / `RenderSnapshot.Writer` | `final class` | P0-Welle 17 (`#1623`): unveränderlicher, off-heap (`FrameLinearArena`) gespeicherter 3D-Frame — Kamera-Matrizen und Instanzen (Entity-, Mesh-, Material-ID, Modellmatrix), allokationsfreie Getter, Prüfsumme (`verifyChecksum`) zur Data-Race-Diagnose; `Writer` nur in der Schreibphase gültig. |
| `RenderSnapshotBuffer` | `final class` | P0-Welle 17 (`#1623`): Double-Buffered Übergabe Simulation → Render-Thread über ein einziges `AtomicInteger` (zuletzt veröffentlichter + gehaltener Slot); Writer wartet, falls der Render-Thread den Zielslot hält; `acquire`/`release` allokationsfrei. |
| `NetRole` | `record` | P0-Welle 20 (`#5027`): Netzwerk-Rollenmodell (Topologie, lokaler Peer, Autoritäts-Peer, lokaler Spieler) mit `isServer`, `hasAuthority`, `isLocallyOwned`, `authorityFor`, `shouldRun`; Fabriken für Standalone, Dedicated-Server/-Client, Listen-Host/-Client, P2P-Peer. |
| `NetRole.Topology` / `NetRole.Execution` | `enum` / `enum` | `STANDALONE`, `DEDICATED_SERVER`, `LISTEN_SERVER`, `PEER_TO_PEER` / `EVERYWHERE`, `SERVER_ONLY`, `AUTHORITY`, `OWNER`, `PRESENTATION`. |
| `AccessibilityInputBus.VirtualAction` / `AccessibilityInputBus.Phase` / `AccessibilityInputBus.Event` | `enum` / `enum` / `record` | Abstrakte Aktionen, Phasen, Ereignisprotokoll (`#2427`). |
| `VirtualActionSource` / `VirtualActionSource.Kind` / `VirtualActionSource.Sink` | `interface` / `enum` / `@FunctionalInterface` | Einheitliche Quelle (Switch, Eye-Gaze, Copilot, Sprache, Skript) (`#2427`). |
| `VirtualActionSources` | `final class` | Referenzquellen `Queued` (Copilot/Skript), `SwitchScanning`, `EyeGazeDwell`, `VoiceCommands` (`#2427`). |
| `PluginModuleLayerLoader` (+ `Manifest`, `LoadedPlugin`) | `final class` / `record` / `record` | P0-Welle 21 (`#2822`): lädt jedes Plugin (`kagayaki-plugin.properties` + `modules/*.jar`) in einen eigenen `ModuleLayer` (Eltern: nur Boot-Schicht) mit eigenem Lader, dessen Eltern-Lader ausschließlich `de.swfdtf.core.api` des Hosts sichtbar macht; Kanten `addReads(plugin → Host-API)` und `addExports(Einstiegspaket → Host)`; verifiziert vorher alle Module per `PluginBytecodeVerifier`. |
| `PluginBytecodeVerifier` (+ `Violation`) | `final class` / `record` | P0-Welle 21 (`#2823`): eigener Konstantenpool-Parser (JVMS §4.4, ohne ASM) prüft Klassen-/Methoden-/Feld-/Handle-Referenzen gegen eine Regeltabelle (`Files` → `fs.read`/`fs.write`, `Socket`/HTTP → `net.http`, `TargetDataLine` → `audio.capture`, `System.loadLibrary`/`java.lang.foreign`/`Unsafe`/`ProcessBuilder` → `ffi.native`) und wirft beim Laden `PluginSecurityException`. |
| `CapabilityServiceProxy` | `final class` | P0-Welle 21 (`#2823`): dynamische `java.lang.reflect.Proxy`s für Host-Dienste, die `RequiresCapability` bei jedem Aufruf gegen die Manifest-Capabilities prüfen (ohne `SecurityManager`). |
| `ArchitectureFitness` (+ `ClassNode`, `Violation`, `Rule`, `ClassGraph`) | `final class` / `record` / `record` / `interface` / `final class` | P0-Welle 22 (`#3222`): ArchUnit-artige Fitness-Functions auf Bytecode-Ebene (eigener Konstantenpool-Parser inkl. Deskriptoren/Signaturen, ohne ArchUnit/ASM); Regeln `acyclicPackages` (Tarjan-SCC, eingefrorene Altzyklen dürfen nicht wachsen), `packagePrivacy` (interne/nicht-öffentliche Klassen eines Pakets), `layerMustNotDependOn` (z. B. Logik ohne OpenGL/GLFW). Beleg: `ArchitectureFitnessTest`. |
| `PackageSignatureVerifier` (+ `TrustStore`, `PublisherCertificate`, `VerifiedPackage`) | `final class` / `final class` / `record` / `record` | P0-Welle 22 (`#3225`): abgetrennte Ed25519-Signaturen (`<datei>.sig`, `java.security`) mit Herausgeber-Zertifikat (von Wurzelschlüssel des Trust-Stores signiert, Ablaufdatum) über SHA-256 des Kopfbereichs und der ganzen Datei; manipulierter Kopf → sofort `SecurityException` nach dem Lesen nur des Kopfes. Genutzt von `PluginModuleLayerLoader(logger, verifier)` und `tools.VpakV3Archive/VpakVfsSource.openVerified`. |
| `PieceTable` | `final class` | P0-Welle 23 (`#1224`): unveränderlicher Piece-Table-Textpuffer (Original- + Add-Puffer) als persistenter Treap mit Längen-/Zeilenumbruch-Aggregaten; `insert`/`delete` in erwartet `O(log n)` mit Strukturteilung, Zeilenstart-Index (`lineStart`, `lineOfOffset`, `line`). Beleg: `PieceTableTest`. |
| `PieceTableEditor` (+ `Transaction`) | `final class` / `record` | P0-Welle 23 (`#1224`): Editor-Dokument mit expliziten Transaktionen (`beginTransaction`/`commitTransaction`/`rollbackTransaction`), Undo-Reduktion (zusammenhängendes Tippen/Backspace verschmilzt bis Zeilenumbruch/Richtungswechsel) und `O(1)`-Undo/Redo über geteilte Versionen. |
| `TimeTravelSnapshotRing` (+ `StageTransform`, `CallFrame`, `Snapshot`, `StepMutator`) | `final class` / `record`s / `interface` | P0-Welle 23 (`#1225`): Time-Travel-Ringpuffer; pro AST-Statement ein strukturelles Delta (nur geänderte Variablen/Bühnentransformationen, Callstack-Pops/-Pushes, Mehrfachschreibungen reduziert), `stepBack`/`stepForward` deterministisch, konfigurierbare Kapazität, `stateHash`. Beleg: `TimeTravelSnapshotRingTest`. |
| `EngineKernel` (+ `State`) | `final class` / `enum` | P0-Welle 26 (`#6026`): Engine-Kern für 3.0; Subsysteme mit Konstruktor-Injektion (Parametertypen = deklarierte Abhängigkeiten, Schnittstellen als Schlüssel, `provide` für extern verwaltete Objekte, `dependsOn` für reine Startabhängigkeiten), Zyklenerkennung beim `start()` vor jeder Instanziierung, deterministische topologische Start- und umgekehrte Stoppreihenfolge, Rollback bei Startfehlern. Beleg: `EngineKernelTest` (30 Subsysteme). |
| `KernelSubsystem` | `interface` | P0-Welle 26 (`#6026`): Lebenszyklus-Vertrag (`start`, `stop`, beide `default`). |
| `KernelCycleException` | `final class` | P0-Welle 26 (`#6026`): `IllegalStateException` mit Zykluspfad (`cycle()`, `A → B → C → A`). |
| `RollingStateHasher` | `final class` | P1-Welle 2 (`#2245`): rollierender XXH3-64-Tick-Hash über Variablen-Digest (O(1)-inkrementell, reihenfolgeunabhängig, z. B. aus `StateStore.snapshotMap()`), Script-PC, RNG-State und Minigame-Entities; allokationsfreier Tick-Pfad. Beleg: `RollingStateHasherTest`. |
| `Deterministic` | `@interface` | P1-Welle 2 (`#2247`): Markierung für bitgenau reproduzierbare Klassen; Ziel des Bytecode-Checks `KDET001`. |
| `DeterministicMath` / `DeterministicCollections` | `final class` / `final class` | P1-Welle 2 (`#2247`): `StrictMath`-Delegation (`sin`, `cos`, `atan2`, `sqrt`, `pow`, `exp`, `log`, `hypot`, `wrapDegrees`) bzw. `LinkedHashMap`/`LinkedHashSet`-Fabriken und `sortedKeys`. |
| `DeterministicMathGuard` (+ `Violation`) | `final class` / `record` | P1-Welle 2 (`#2247`): eigener Klassendatei-Parser mit vereinfachtem Operandenstack; Regel `KDET001` meldet Iterationen über `HashMap`/`HashSet` in `@Deterministic`-Klassen; `requireClean` als Build-Gate (Test `DeterministicMathGuardTest` in `check`). |
| `AdaptiveTriggerProfile` (+ `Mode`, `Trigger`, `Controller`) | `final class` / `enum` / `enum` / `final class` | P1-Welle 2 (`#2429`): DualSense-Trigger-Effekte `OFF`, `FEEDBACK`, `WEAPON`, `VIBRATION`, `SLOPE_FEEDBACK`, `MULTI_POS_VIBRATION` → 11-Byte-Parameterblock; `Controller` hält L2/R2-Zustand mit Sende-Markierung. |
| `FlickStickSolver` | `final class` | P1-Welle 2 (`#2430`): Flick-Stick (Schwelle 0,85, `atan2(x, y)`, 100-ms-Ease-out-Rampe ohne Überschwinger, danach stufenlose Kreisrotation). |
| `GyroRwsScaler` | `final class` | P1-Welle 2 (`#2431`): Real-World-Sensitivity für Gyro-Aiming mit Schwellenwert-Beschleunigungskurve, framerate-unabhängig. |
| `ChordResolver` (+ `Policy`, `Kind`, `Event`) | `final class` / `enum` / `enum` / `record` | P1-Welle 2 (`#2432`): Chord-Erkennung im Slop-Fenster (32 ms inkl.), Einzelaktionen je Regel zurückgehalten (`HOLD`) oder spekulativ gefeuert und per `CANCEL` zurückgenommen (`SPECULATIVE`). |
| `HotSwapPatchEngine<P>` (+ `PatchApplier`, `PatchReport`) | `final class` / `@FunctionalInterface` / `record` | P1-Welle 2 (`#1239`): XXH3-Diff benannter Quell-Einheiten (Label-Statements, Java-Blöcke), thread-sicheres `submit` aus Watcher-Threads, Einspielen per `applyAtStepBoundary()` vor dem nächsten Skript-Step (z. B. über `ScriptRuntime#hotSwapProject`); Instruktionszeiger und Variablen bleiben erhalten, fehlgeschlagene Patches ändern nichts. |
| `GpuTimestampProfiler` (+ `Pass`, `IntervalQueries`, `FrameTiming`) | `final class` / `enum` / `interface` / `record` | P1-Welle 2 (`#1245`): `GL_TIMESTAMP`-Intervalle je Pass (Shadow, Geometry, PostFX, Text, Studio-UI) plus Frame-Intervall, doppelt gepuffert, Auswertung nur bei `GL_QUERY_RESULT_AVAILABLE` (sonst verworfen, nie `glFinish`); `openGl()` wirft bei 0 Zählerbits (Apple-OpenGL 4.1). |
| `ShaderPermutationCache` (+ `Feature`, `VariantCompiler`) | `final class` / `enum` / `interface` | P1-Welle 2 (`#1644`): 64-Bit-Bitmask-Varianten (`SKINNING`, `INSTANCING`, `TOON`, `FOG`, `ALPHA_TEST`) → `#define`s hinter `#version`; `prewarm` kompiliert + wärmt (Probe-Draw) in der Ladephase, `acquire` zählt Laufzeit-Compiles; `openGl(warmDraw)` als GL-Übersetzer. |
| `StreamingSectorManager` (+ `Sector`, `State`, `SectorBackend`) | `final class` / `record` / `enum` / `interface` | P1-Welle 2 (`#1649`): Sektor-Lebenszyklus `UNLOADED → LOADING → PENDING_UPLOAD → RESIDENT`, asynchrones CPU-Laden, Upload/Freigabe nur in `update()` auf dem Render-Thread, LRU-Entladung vor jedem Upload, Budget-Invariante (`residentBytes ≤ budgetBytes`). |
| `TimelineJumpCoordinator` (+ `JumpParticipant`, `JumpReport`) | `final class` / `interface` / `record` | P1-Welle 2 (`#2234`): Zwei-Phasen-Commit (`prepare`/`commit`/`abort`) für Skript-PC + `SceneController`-Layer, `StateStore` und Audio-Busse beim Sprung durch den Save-Baum; Leser über `readConsistent` (Lesesperre) sehen nie Mischzustände. |
| `ReplayRecorder` (+ `InputFramePacket`) | `final class` / `record` | P1-Welle 2 (`#2244`): Frame-Delta-Kodierung (Feld-Tag, XOR-/ZigZag-Varints) mit Leerlauf-RLE in wachsendem Byte-Ringpuffer (`drainTo`), Dateiformat `.vreplay` (`VRPL`, Version, Tickrate, Frame-Anzahl, End-Tag `0xFF`) inkl. verlustfreiem `readVreplay`. |
| `MotionInputMatcher` (+ `ToleranceProfile`, `MotionSpec`, `Match`) | `final class` / `record`s | P1-Welle 3 (`#2433`): Fighting-Motion-Recognizer (`236`, `623`, `41236`, `4~6` Charge) im 64-Tick-Ringpuffer mit Facing-Spiegelung und `STRICT`/`LENIENT`-Profilen. |
| `SimultaneousOppositeCardinalFilter` (+ `Mode`, `DeviceKind`, `ResolvedInput`) | `final class` / `enum`s / `record` | P1-Welle 3 (`#2434`): SOCD-Cleaner (`Neutral`, `LastInputPriority`, `UpPriority`, `FirstInputPriority`) für Tastatur, D-Pad und Hitbox ohne steckende Achsen. |
| `TouchGestureRecognizer` (+ `TouchFrame`, `Config`, `GestureEvent`-Hierarchie) | `final class` / `record`s / `sealed interface` | P1-Welle 3 (`#2436`): Multi-Touch-Erkennung für Pinch-Faktor, Zwei-Finger-Rotation (rad), Drei-Finger-Swipe und Long-Press-Drag mit Hysterese-Schwellen. |
| `SwitchScanEngine` (+ `ScanMode`, `ScanStrategy`, `State`, `FocusGraph`, `Config`, `ScanStepResult`) | `final class` / `enum`s / `record`s | P1-Welle 3 (`#2438`): Ein-/Zwei-Taster-Switch-Scanning (Linear & Zeilen-Spalten-Matrix) mit Loop-Limit und Pause-Slot für fokussierbare UI-Graphen. |
| `PlayerSlotInputRouter` (+ `PlayerId`, `DeviceSource`-Hierarchie, `InputContext`, `SlotEvent`) | `final class` / `enum`s / `sealed interface` / `final class` | P1-Welle 3 (`#2441`): Lokaler Mehrspieler-Router (`P1..P4`) für Gamepads, Tastaturzonen und Touch-Profile mit isolierten `InputContext`s und Hot-Swap-Lobby. |
| `MultiTriggerInputNode` (+ `TriggerKind`, `State`, `Binding`, `TriggerEvent`) | `final class` / `enum`s / `record`s | P1-Welle 3 (`#2443`): Deterministischer `ShortTap`/`Hold`/`DoubleTap`-Multiplexer (`> 220 ms` / `< 260 ms`) pro Input-Kontext mit sauberem Hold-Abbruch. |
| `HapticAudioBridge` (+ `HapticPcmFrame`) | `final class` / `record` | P1-Welle 3 (`#2444`): Audio-to-Haptics-DSP-Brücke (60–220 Hz Bandpass, 3-kHz-Downsampling/Packetizer, Peak-Limiter `<= 0.95`) für DualSense Voice-Coil-Aktuatoren. |
| `InputLatencyTracker` (+ `LatencySnapshot`) | `final class` / `record` | P1-Welle 3 (`#2446`): End-to-End-Input-Latenz-Profiler (Poll → Tick → Simulation → SwapBuffers) mit Rolling-Ringpuffer/Histogramm und `P50`/`P95`/`P99` in ms; von `EngineApplication` und Studio-Overlay genutzt. |
| `DwellClickController` (+ `DwellMode`, `ClickKind`, `PointerClick`) | `final class` / `enum`s / `record` | P1-Welle 3 (`#2447`): Dwell-Click- & Fixations-Aktivierungs-Engine (`0.3..2.5 s`, `12..40 px`) für Links-, Rechtsklick und Drag mit Cooldown-/Exit-Sperre. |
| `CopilotInputCombiner` (+ `SourceKind`, `KeyboardProfile`, `InputSource`, `MergedState`) | `final class` / `enum` / `record`s | P1-Welle 3 (`#2448`): Verschmilzt zwei Gamepads oder Tastatur + Gamepad zu einem logischen `Player1`-Eingabestrom (Achsen additiv + geclampt, Tasten logisch ODER). |
| `GyroClutchController` (+ `ActivationMode`, `ClutchSource`, `ClutchInput`, `GyroDelta`) | `final class` / `enum`s / `record`s | P1-Welle 3 (`#2449`): `@Deterministic` Gyro-Ratcheting-Steuerung per Clutch-Taste, Touchpad oder Trigger-Halbzug (Hysterese) mit sanfter 40-ms-Fade-Out-Rampe. |
| `WheelPedalNormalizer` / `HotasThrottleMapper` | `final class` / `record` | Kapitel 8: Lenkrad, Pedale (`#2482`), Schubregler mit Raste und Seitenruder (`#2483`). |
| `SpatialRumbleMixer` / `MicroHaptics` / `BatteryMonitor` (+ `LowBatteryWarningEvent`) | `final class` / `record` | Kapitel 8: Rumble nach Richtung (`#2485`), Menü-Klicks (`#2501`), Akku-Warnung (`#2487`). |
| `EdgePanner` / `FovSensitivity` / `InertialScroller` / `GyroPointer` / `AimAssist` | `record` / `final class` | Kapitel 8: Rand-Panning (`#2488`), FOV-Empfindlichkeit (`#2492`), Schwung-Scrollen (`#2497`), Gyro-Zeiger (`#2476`), Zielhilfe (`#2477`). |
| `QteAssist` / `StickyToggle` / `AutoSaveSafetyLock` | `enum` / `final class` | Kapitel 8: QTE-Zeitdehnung (`#2478`), Tippen-oder-Halten (`#2491`), Autosave-Sperre (`#2506`). |
| `AccessibilityMacro` / `InputFairnessGuard` / `LeftHandedMirror` / `BindingConflictDialogModel` | `final class` / `record` | Kapitel 8: Makros (`#2504`), Turnierregeln (`#2510`), Linkshänder (`#2508`), Konflikt-Dialog (`#2500`). |
| `DualSenseTouchpadMapper` / `DualSenseLightController` / `TrackballEmulator` / `GyroCalibrator` | `final class` | Kapitel 8: Touchpad (`#2455`), Lichter (`#2456`), Trackball (`#2470`), Gyro-Nullpunkt (`#2457`). |
| `InputProfile` / `PredictiveNameInput` / `PredictiveScanOrder` / `RhythmAssist` / `BlinkSwitchAdapter` | `record` / `final class` | Kapitel 8: Profil-Export (`#2479`), Namenseingabe (`#2498`), Scan-Reihenfolge (`#2546`), Halten statt Hämmern (`#2549`), Blinzeln (`#2561`). |
| `CircularMotionSolver` / `ChargeComboTracker` / `StickGateCalibration` / `StickToDpad` | `final class` / `record` | Kapitel 8: Kreisbewegung (`#2517`), Laden (`#2518`), Gate (`#2530`), Stick als Steuerkreuz (`#2532`). |
| `BounceTelemetry` / `HoldToTrigger` / `ActionLatch` / `RumbleThermalGuard` / `KioskResetCombo` (+ `KioskResetEvent`) | `final class` / `record` | Kapitel 8: Preller (`#2533`), Halte-Sperre (`#2535`), Pause-Flush (`#2537`), Rumble-Schutz (`#2540`), Kiosk-Reset (`#2560`). |
| `StickDeadzone` (+ `Shape`) / `StickCurveProfile` (+ `Type`) | `record` / `final class` | Kapitel 8: radiale, axiale und hybride Totzone mit Anti-Deadzone (`#2462`), monotone Stick-Kurven (`#2463`). |
| `ScrollStepAccumulator` / `ConnectSpikeGate` / `DancePadProfile` / `StickSwap` / `GyroRollYawMix` / `TremorFilter` | `record` / `enum` / `final class` | Kapitel 8: Rad-Bruchteile (`#2595`), Aufwach-Sperre (`#2589`), Tanzmatte (`#2564`), Stick-Tausch (`#2567`), Gyro-Mischung (`#2545`), Tremor (`#2600`). |
| `RemoteStickPredictor` / `LockstepValidator` / `ProceduralHapticSynth` / `InputJitterSimulator` / `InputFuzzer` | `record` / `enum` / `final class` | Kapitel 8: Paket-Lücken (`#2531`), Koop-Vergleich (`#2557`), Haptik-Synthese (`#2528`), Jitter (`#2555`), Fuzzer (`#2507`). |
| `RetroAdapterPreset` / `StrumFretMapper` / `GazeScrollMenu` / `TwoFingerTapBack` / `SprintLatch` / `ZoomAnchor` | `record` / `enum` / `final class` | Kapitel 8: Retro-Adapter (`#2563`), Gitarre (`#2565`), Blick-Scrollen (`#2548`), Zwei-Finger-Zurück (`#2551`), Sprint (`#2544`), Zoom (`#2553`). |
| `DriftDetector` / `CalligraphyNib` / `CoinCredit` / `GazeAwayPause` / `PasteSanitizer` / `RumbleBandGain` / `ShiftTapHint` | `record` / `enum` / `final class` | Kapitel 8: Drift (`#2552`), Feder (`#2559`), Münzen (`#2569`), Blickpause (`#2570`), Einfügen (`#2571`), Rumble (`#2574`), Shift-Hinweis (`#2578`). |
| `QuickTurn` / `StickAcceleration` / `ChoiceArcLayout` / `TapCadenceCheck` / `BinaryScanner` / `TwoStageTrigger` | `record` / `enum` / `final class` | Kapitel 8: Schnelldrehung (`#2580`), Beschleunigung (`#2583`), Auswahlbogen (`#2594`), Tipp-Takt (`#2597`), Halbieren (`#2598`), Zwei Stufen (`#2542`). |
| `WheelMenuNavigator` / `OctagonGuide` / `GazeDensityGrid` / `MidiNoteMapper` / `OscAxisInput` / `StaminaTriggerLink` | `record` / `enum` / `final class` | Kapitel 8: Lenkrad-Menü (`#2550`), Achteck-Tick (`#2534`), Blickdichte (`#2538`), MIDI (`#2522`), OSC (`#2523`), Ausdauer (`#2527`). |
| `BlenderViewportPreset` / `VerticalSlashDetector` / `TrackpadTileGrid` / `CborControlFrame` | `record` / `enum` / `final class` | Kapitel 8: Blender-Belegung (`#2495`), Schwertschlag (`#2516`), Trackpad-Kacheln (`#2521`), CBOR (`#2539`). |
| `ControllerConnectToast` / `TriggerBatterySaver` / `ControllerHeadsetChangedEvent` / `HeadsetWatcher` / `MicMuteToggle` / `InputProfileSlots` | `record` / `enum` / `final class` | Kapitel 8: Steckmeldung (`#2573`), Akku-Sparen (`#2581`), Headset (`#2584`), Stumm-Taste (`#2585`), Profilplätze (`#2587`). |
| `HapticClip` / `W3cGamepadBridge` / `InputStreamCompressor` / `StudioAssetDropHandler` / `VoiceActionTrigger` | `record` / `final class` | Kapitel 8: `.vhap` (`#2473`), W3C-Gamepad (`#2484`), Eingabe-Kompression (`#2494`), Datei-Drop (`#2499`), Sprach-Token (`#2525`). |
| `ReplayScrubber` / `InputUsageStats` / `OneStickComboNav` / `ClipRecorder` / `HybridAimRouter` | `record` / `final class` | Kapitel 8: Tick-Sprung (`#2543`), Nutzungszahlen (`#2568`), Ein-Stick (`#2572`), Clip (`#2576`), Finger und Stift (`#2590`). |
| `OuterRingAction` / `TriggerThreshold` | `final class` | Kapitel 8: Ring-Aktion am Stick (`#2465`) und digitaler Trigger-Punkt (`#2496`), beide mit Hysterese. |
| `DirectionalDoubleTapDetector` / `DpadDiagonalFilter` / `ModeShiftModifier` | `final class` | Kapitel 8: Doppeltipp-Dash (`#2460`), Diagonal-Toleranz (`#2503`), Layer bei gehaltenem Modifikator (`#2464`). |
| `GpuRecipeRegistry` (+ `Report`) | `final class` | Welle K-14 (`#5560`): Erzeugungsrezepte (`forget`/`recreate`) je GPU-Ressource, Wiederaufbau nach Kontextverlust in Registrierungsreihenfolge; Hooks `RenderPipeline2D.forgetContextResources`, `RenderTargetPool.restoreAfterContextLoss`, `Framebuffer.restoreAfterContextLoss`. |
| `ShaderBinaryCache` (+ `Backend`, `Binary`, `GlBackend`) | `final class` | Welle K-14 (`#5561`): Programm-Binaries je Treiber-Fingerprint unter `.kagcache/shaders`; alte Treiberverzeichnisse werden gelöscht; über `ShaderProgram.setBinaryCache` in `EngineApplication` installiert. Apple-GL liefert keine Binärformate (Fallback Übersetzen). |
| `DeviceTextScale` | `record` | Welle K-18 (`#5553`): gerätebedingter Schriftfaktor als Engine-Dienst, gelesen von `GameRuntimeCoordinator`. |
| `LocalWebSocketServer` | `final class` | RFC-6455-Server (Standard Loopback, `Origin`-Prüfung, optional eingebettete Seite); `Connection`, `Message`, `Resource`. |
| `WideMath` | `final class` (paketintern) | `unsignedMultiplyHigh` für `Xxh3`; im Web-Build ersetzt. |
| `Kshader` (+ `Parameter`), `KshaderException`, `KshaderCompiler` (paketintern) | `record` / `final class` | Prototyp der Shader-Sprache `kshader`: typisierte Materialparameter, Ausgabe GLSL-Rümpfe und WGSL-Modul; WGSL ist mangels Validator ungeprüft (`#5602`). |
| `SessionHandoff` (+ `Receiver`, `Applier`) | `final class` | Szenenübergabe über TCP mit Kopplungsschlüssel (HMAC, unverschlüsselt); Zustand liefern `parser.ScriptSessionHandoff` und `audio.AudioHandoff` (`#5603`). |
| `GpuLifecycleMachine`, `GpuLifecycleModelChecker`, `GpuLifecycleController` | `final class` | Übergänge für Suspend/Resume/Kontextverlust als reine Funktion, erschöpfend geprüft und über `GpuRecipeRegistry` ausgeführt; noch nicht in `EngineApplication` verdrahtet (`#5607`). |
| `MicroRuntimeBundler` (+ `Report`) | `final class` | Beschnittenes startbares JAR (erreichbare Klassen, alle Ressourcen und Natives, ohne JRE) (`#5609`). |
| `SceneEnergyMeter` (+ `Report`) | `final class` | CPU-Joule pro Szene aus `proc_pid_rusage` (macOS arm64, ohne GPU/Display) (`#5612`). |
| `RenderBackendSwitcher` | `final class` | Gerätewechsel zur Laufzeit mit Neuaufbau der Render-Targets (Software ↔ GL, kein Vulkan) (`#5613`). |
| `LongTermArchive` | `final class` | Welle K-29 (`#5616`, Prototyp): Archiv aus Projekt, Klassenpfad, `jlink`-Laufzeit, Emulationsdoku und SHA-256-Manifest; `launch` startet es in leerer Sandbox mit leerer Umgebung. `LongTermArchive.LaunchResult` (`record`) liefert Exit-Code, Ausgabe und Kommando. |
| `FieldProfileAdvisor` | `final class` | Welle K-29 (`#5620`, Prototyp): schlägt aus freiwilligen, vergröberten Messungen ähnlicher Geräte (`Features`, `Sample`, `Suggestion`) per kNN ein `QualityPreset` vor; kein Netzversand. |

| `AccessibilityTimingProfile` | `record` | P1-Welle 4 (`#2451`): globaler Barrierefreiheits-Faktor `1.0..5.0` (`global()`/`setGlobal`) skaliert Action-Buffer (120 ms → max. 500 ms), Coyote-Time (80 ms → max. 350 ms) und Skript-QTE-Fenster ganzzahlig in ns; Standardprofil liefert exakt die Basiswerte. Beleg: `AccessibilityTimingProfileTest`. |
| `JumpAssistTimer` | `final class` | P1-Welle 4 (`#2451`): deterministischer Sprung-Buffer + Coyote-Time, liest das Profil bei jedem `update(nanos, grounded)`. |
| `PluginQuotaWatchdog` (+ `Status`, `Outcome`, `TickReport`) | `final class` / `enum` / `enum` / `record` | P1-Welle 4 (`#2839`): Plugin-Ticks auf eigenem Daemon-Worker je Plugin, CPU-Zeit/Allokation per `ThreadMXBean` (`com.sun.management`), Aufrufer wartet höchstens das Budget (16 ms), dann `interrupt` + `SUSPENDED`; Allokationsbudget nach Tick-Ende. Beleg: `PluginQuotaWatchdogTest`. |
| `ModJsonPatchEngine` (+ `ModPatch`, `Conflict`, `Result`) | `final class` / `record`s | P1-Welle 4 (`#2840`): `*.vpatch.json` mit RFC-6902-Operationen (`add`/`remove`/`replace`/`move`/`copy`/`test`, RFC-6901-Pointer) oder RFC-7386-Merge-Patch auf Gson-Bäumen; Patches atomar, Konflikte nur bei überlappenden Pfaden verschiedener Mods. Beleg: `ModJsonPatchEngineTest`. |
| `PluginIpcEventBus` | `final class` | P1-Welle 4 (`#2848`): Implementierung von `api.PluginEventBus`; Ereignis-Records → neutraler Wertbaum (`Map`/`List`/Wrapper, `@type`) → Rekonstruktion im Record des Empfängers (Zuordnung über Komponentennamen), Thema = einfacher Record-Name. Beleg: `PluginIpcEventBusTest`. |
| `PluginTrustPolicy` (+ `TrustLevel`, `Decision`) | `final class` / `enum` / `record` | P1-Welle 4 (`#2850`): Stufen `UNSIGNED`/`COMMUNITY_SIGNED`/`OFFICIAL_SIGNED` aus Ed25519-Signaturen aller Modul-JARs (zwei `PackageSignatureVerifier`-Trust-Stores); `ffi.native`/`net.raw` erfordern standardmäßig `OFFICIAL_SIGNED`; `PluginModuleLayerLoader(logger, verifier, policy)` setzt sie vor dem Laden durch. Beleg: `PluginTrustPolicyTest`. |
| `PropertyCheck` (+ `Gen`, `PropertyFailure`) | `final class` / `interface` / `final class` | P1-Welle 4 (`#3228`): abhängigkeitsfreies Property-Based-Testing (Seed, wachsende Größe, reproduzierbares Gegenbeispiel) als `jqwik`-Ersatz. Beleg: `state.SaveRoundtripPropertyTest` (1 000 Spielstände über `SaveManager`). |
| `SweptCollision2D` (+ `Body2D`, `SeparationResult`, `SweepResult`, `PairResolution`) | `final class` / `record`s | P1-Welle 4 (`#3230`): `@Deterministic` 2D-AABB-Kollisionsauflösung (Minkowski-Slab-Swept-TOI gegen Tunneling, MTV für überlappende/verschachtelte Boxen, exakter Normalimpuls). Beleg: `Physics2DPropertyTest` (je 5 000 Läufe). |
| `SoakTestRunner` (+ `SoakWorkload`, `Config`, `HeapSample`, `SoakReport`) | `final class` / `interface` / `record`s | P1-Welle 4 (`#3233`): deterministischer 100 000-Tick-Stress-Runner mit Szenenwechseln, Auto-Saves, Tick-Perzentilen und OLS-Heap-Steigung (`MB/h`). Beleg: `SoakTestRunnerTest`. |
| `NativeResourceLeakDetector` (+ `ResourceKind`, `ResourceLeak`, `LeakReport`, `Scope`, `TrackingMemoryAllocator`) | `final class` / `enum` / `record`s / `final class`es | P1-Welle 4 (`#3234`): Scope-basiertes Tracking für `MemoryUtil`/Direct-`ByteBuffer` und GL-/AL-Handles (inkl. `Texture`-Instrumentierung, JUnit-Extensions, Shutdown-Logger). Beleg: `NativeResourceLeakDetectorTest`, `gpuTest/NativeResourceLeakGpuTest`. |
| `ModScriptSandbox` (+ `ModSandboxException`, `Violation`, `SandboxClassLoader`) | `final class` / `SecurityException` / `record` / `ClassLoader` | P1-Welle 4 (`#3235`): zweistufige Mod-Sandbox (JVMS-§4.4-Bytecode-Prüfung + `ClassLoader`-Allowlist ohne Eltern-Delegation). Beleg: `ModScriptSandboxSecurityTest` (25 Escape-Vektoren). |
| `DeterministicReplayHarness` (+ `CombatParticleSimulation`, `ReplayArtifact`) | `final class` / `record` | P1-Welle 4 (`#3242`): `@Deterministic` Kampf-/Partikel-Replay (`KIR1`, `Xxh3`, `RollingStateHasher`, `KagayakiMath2D`) inkl. CLI-Einstieg. Beleg: `CombatAndParticleReplayTest` (inkl. `-Xint`-Child-JVM). |
| `RuntimeWatchdog` (+ `TriggerKind`, `DiagnosticDump`) | `final class` / `enum` / `record` | P1-Welle 5 (`#3249`): Daemon-Watchdog und Deadlock-Detektor über `ThreadMXBean` für Main-, Render- und Audio-Threads (`DEFAULT_HANG_THRESHOLD_NANOS = 5 s`), schreibt vollständige Thread-Dumps ohne 8-Frame-Kürzung. Beleg: `RuntimeWatchdogTest`. |
| `LockFreeRingBuffer<E>` / `SpscRingBuffer<E>` / `MpscRingBuffer<E>` | `interface` / `final class` / `final class` | P1-Welle 5 (`#3433`): 128-Byte-Cache-Line-gepaddete lock-freie Ringpuffer (0 `synchronized`-Blöcke, `VarHandle` Acquire/Release bzw. CAS) für Audio-, Input- und Render-Events. Beleg: `LockFreeRingBufferTest`, `LockFreeRingBufferBenchmark`. |
| `AssetJobScope` (+ `AssetKind`, `ShutdownPolicy`, `SubtaskState`, `AssetTask`, `JobContext`, `Subtask`) | `final class` / `enum`s / `@FunctionalInterface` / `final class`es | P1-Welle 5 (`#3434`): `StructuredTaskScope`-Semantik auf Java-21-Virtual-Threads für parallele Textur-, Shader- und `.vjava`-Ladejobs mit rekursiver Cancel-Propagation und automatischem Schließen temporärer `FrameLinearArena`s. Beleg: `AssetJobScopeTest`. |
| `NativeSlabAllocator` (+ `Mode`) | `final class` / `enum` | P1-Welle 5 (`#3439`): 249-Größenklassen-Off-Heap-Slab-Allocator (`64 B .. 4 MiB`) auf 8-MiB-DirectBuffer-Chunks mit 4-KiB-Seitenlauf-Coalescing und primitiven `long`-Handles (0 Heap-Allokation pro `alloc`/`free`). Beleg: `NativeSlabAllocatorTest`. |
| `JobHandle` | `final class` | P1-Welle 5 (`#3440`): Wait-free Completion-Handle mit atomarem Abhängigkeitszähler (`AtomicInteger`), lock-freiem Continuation-Treiber-Stack, `submit(..., dependencies)` und `await()` ohne OS-Thread-Blockade auf Virtual-Threads. Beleg: `JobHandleTest`. |
| `ThreadAffinity` (+ `OsFamily`, `WorkerRole`, `Status`, `Result`) | `final class` / `enum` / `record` | P1-Welle 5 (`#3444`): Pinning von Audio-/Render-Workern auf Performance-Cores über LWJGLs dynamische Aufrufschicht (FFM ist in Java 21 Preview): macOS `pthread_set_qos_class_self_np` (QoS-Hint), Linux `sched_setaffinity` (Kerne max. Frequenz), Windows `SetThreadAffinityMask`; wirft nie, sondern liefert dokumentierte Fallback-Status. Beleg: `ThreadAffinityTest`. |
| `FrameProfiler` (+ `ClockMode`, `Scope`, `ScopeEvent`) | `final class` / `enum` / `final class` / JFR-`Event` | P1-Welle 5 (`#3446`): allokationsfreie Scope-Marker (ein gepackter `long` je Event im Ring), prozessweite Ticker-Zeitquelle (gepolstertes statisches Array, barrierefreier Lesezugriff), automatischer JFR-Export `de.swfdtf.ProfilerScope` in `endFrame()`, Binär-Stream `KTRC` auf `WritableByteChannel`/Socket. Beleg: `FrameProfilerTest`. |
| `MemoryBudgetGuard` (+ `TrackedArena`, `Allocation`, `LeakedArena`, `LeakReport`, `BudgetExceededException`) | `final class` / `record` / `KagayakiException` | P1-Welle 5 (`#3449`): Tracking eigener nativer Arenen (`MemoryUtil.memAlloc`; `java.lang.foreign.Arena` ist in Java 21 Preview), hartes Budget vor `malloc`, Stacktrace-Capture im Debug-Modus, Shutdown-Report mit exakten Allokations-Stacktraces. Beleg: `MemoryBudgetGuardTest`. |
| `TickClock` | `final class` | P1-Welle 5 (`#5039`): Client-Tick-Synchronisation per Min-RTT-Offset-Schätzung (Fenster 32, geglättet) und P-Ratenregelung (±2 %) auf Server-Tick + Vorlauf, ohne harte Sprünge (Resync nur über Schwelle). Beleg: `TickClockTest`. |
| `DesyncInspector` (+ `FieldDiff`, `WriteRecord`, `WriteLog`, `DesyncReport`) | `final class` / `record` / `final class` | P1-Welle 5 (`#5044`): feldweiser Tiefenvergleich zweier Zustände (Records, Arrays, Listen, Maps, Objekte; Gleitkomma bitgenau) und Zuordnung des letzten Schreibers (System + Callstack) per Pfad-Präfix. Beleg: `DesyncInspectorTest`. |
| `AuthoritativeGameLoop` (+ `Simulation`, `SnapshotSink`, `Input`, `Config`, `Stats`) | `final class` / `interface` / `record` | P1-Welle 5 (`#5045`): headless Serverloop mit festem Tick (absolute Fristen, `parkNanos`), Eingabe-Ringpuffer je Client, relevanzbasierte Snapshots (Radius + gestaffelte Fern-Updates, Quickselect). Beleg: `AuthoritativeGameLoopTest`. |
| `NetScriptBindings` (+ `ValueType`, `NetScriptException`, `Options`, `RunResult`, `Script`) | `final class` / `enum` / `RuntimeException` / `record`s / `final class` | P1-Welle 6 (`#5049`): Multiplayer-Skriptbefehle für `.vjava` (`param`, `@replicated`, `rpc`-Definition/-Aufruf, `host`, `join`, `await`, `log`, Lobby-Abfragen `lobby.*`, `rpc.sender`) mit statischer Typprüfung (Zeilennummern) und server-autoritativer TCP-Replikation; `main(...)` startet ein Skript als Prozess. Beispiel: Ressource `netscript/zwei_spieler_abstimmung.vjava`. |
| `MultiClientLauncher` (+ `LogLine`, `SharedLogView`) | `final class` / `record` / `final class` | P1-Welle 6 (`#5050`): Ein-Klick-Start (`launchLocalSession(3)`, Studio-Palette `net.multiclient`) von Server + Clients als getrennte JVM-Prozesse mit automatischem Verbinden über den gemeldeten Port und gemeinsamer, zeitlich geordneter Log-Ansicht. |
| `PathCanon` (+ `CaseCollision`) | `final class` / `record` | P1-Welle 6 (`#5433`): kanonische Pfade (Trenner, `.`/`..`, Unicode-NFC) und Erkennung von Groß-/Kleinschreibungs- bzw. NFC/NFD-Kollisionen (`CASE_COLLISION`) für Listen, `VfsSource` und Verzeichnisse; das Studio meldet sie über `VJavaLinter`. |
| `SafeAreaProvider` (+ `Platform`, `Insets`, `DeviceProfile`) | `final class` / `enum` / `record`s | P1-Welle 6 (`#5444`): Safe-Area-Insets, Ausschnitte und Eckradien je Geräteprofil (`IPHONE_15_PRO`, `PIXEL_8`, `DESKTOP_1080P`), Letterbox-Abbildung in den logischen Canvas, `fit(...)` für UI-Anker und `overlapsUnsafe(...)`; `AdvDialogueScreen` wendet einen registrierten Service automatisch an. |
| `PowerState` (+ `PowerSource`, `EffectQuality`, `Snapshot`, `Probe`) | `final class` / `enum`s / `record` / `@FunctionalInterface` | P1-Welle 6 (`#5445`): Energiezustandsmodell (Akku → 30 FPS, Netz → Monitorrate, Energiesparmodus/geringer Ladestand → niedrigere Effektqualität) mit Senken (z. B. `FramePacer::setTargetFps`) und System-Probe (`pmset`, Linux-sysfs). |
| `PlatformBlockFilter` | `final class` | Welle K-3 (`#5461`): Quelltext-Vorverarbeitung für `@platform(web, mobile) { … }` in vJava und `@->{ … }<<`-Blöcken; nicht passende Blöcke werden vor Lexer/Compiler entfernt (Zeilenzahl bleibt), passende entpackt; `tagsFor(targetId)`, `filter(source, targetId)`. `VJavaParser.parse(Path, String, String)` ruft ihn auf. |
| `VariantResolver` | `final class` | Welle K-3 (`#5462`): löst `res://ui/button.png` auf `button.png@mobile`/`@web`/`@android` auf (spezifischstes Tag zuerst), sonst Basisdatei; `forTarget(vfs, targetId)`, `resolve(uri)`, `read(uri)`. |
| `IdleFrameThrottler` | `final class` | Welle K-3 (`#5479`): `shouldRender(stateHash, animating)` rendert nur bei Zustandsänderung, Animation, `invalidate()` oder Keep-Alive; Zähler und `skippedRatio()`. |
| `DynamicResolutionScaler` | `final class` | Welle K-3 (`#5480`): Szenenauflösung 70–100 % aus gemessener GPU-Frame-Zeit (Ziel 16,6 ms, flächenproportionales Modell, schnelles Verkleinern, träges Vergrößern); `update(gpuNanos)`, `sceneWidth/Height`, `uiScale()` = 1,0 (UI nativ). |
| `AspectRatioPolicy` (+ `Layout`, `Bars`) | `final class` / `record` / `enum` | Welle K-4 (`#5511`): plattformneutrale Seitenverhältnis-Richtlinie; `fit(stage)` (Letterbox/Pillarbox), `extended(stage)` (erweitertes Sichtfeld), `extendedBetween(stage, min, max)` (Sichtfeld bis zum Grenzverhältnis, darüber Balken); `layout(w, h)` liefert Viewport, sichtbaren logischen Ausschnitt, sicheren Bühnenbereich in Pixeln und Skalierung — die Bühne bleibt für 4:3 bis 32:9 und Hochformat vollständig sichtbar. |
| Locale-Neutralität | Regel | Welle K-4 (`#5502`): in `src/main` keine Aufrufe von `String.format`/`printf`/`toLowerCase()`/`toUpperCase()` ohne explizite Locale (Standard: `Locale.ROOT`); `LocaleNeutralityTest` prüft den Quelltext und das Verhalten unter `tr`/`de`/`ar`; die ganze Testsuite läuft mit `./gradlew test -PtestLocale=tr` bzw. `-PtestLocale=de`. |
| `ShaderDialectTranslator` | `final class` | Welle K-3 (`#5481`): GLSL 330 core → GLSL ES 300 / WebGL2 (`translate(src, ShaderDialect)`); entfernt harmlose `#extension`/`binding`, meldet nicht übersetzbare Konstrukte (`unsupportedConstructs`). |
| `PrecisionQualifierInjector` (+ `Result`) | `final class` / `record` | Welle K-3 (`#5482`): ergänzt `precision float`/Sampler-Präzision und markiert Varyings per Namens-/Nutzungsheuristik `highp`/`mediump`; `inject(es300Source)`. |
| `GpuFormatNegotiator` (+ `Api`, `TextureFormat`, `Capabilities`, `Selection`) | `final class` / `enum`s / `record`s | P1-Welle 6 (`#5446`): Auswahlkette `BC7 → S3TC → ASTC → ETC2 → RGBA8` nach API/Version/Extensions, lädt die erste vorhandene Variante (`<basis>.<format>.ktx`/`.png`) aus einer `VfsSource` und protokolliert jeden Schritt unter Kategorie `GpuFormat`. |
| `PortableBinaryWriter` / `PortableBinaryReader` | `final class` | P1-Welle 6 (`#5448`): portables Binärformat (`KPB1`, u16 Format-/Schemaversion, Tag, Little-Endian-Felder fester Breite, kanonische IEEE-754-Bits, `u32`+UTF-8-Strings, CRC-32-Trailer); Writer in Java-8-Syntax ohne `ByteBuffer`/native Bytereihenfolge (x86_64/ARM64/WASM). Reader meldet Fehler als `SaveCorruptionException`. |
| `TaskScheduler` (+ `Mode`, `SlicedTask`) | `final class` / `enum` / `@FunctionalInterface` | P1-Welle 6 (`#5450`): Aufgabenplaner mit Worker-Pool oder kooperativem Single-Thread-Rückfall (`detectMode(sharedArrayBuffer, cpus)`); `runFrameSlice()` arbeitet pro Frame im Budget (Standard 4 ms, Schrittdauer-Schätzung) ab. |
| `StreamControlBackchannel` (+ `ClientSender`, `HostReceiver`, `ControlEvent`, `EventKind`, `DatagramSink`) | `final class` / `record` / `enum` / `@FunctionalInterface` | P1-Welle 6 (`#6050`): zuverlässiger, geordneter Rückkanal für Bedienereignisse über unzuverlässige Datagramme (Sequenznummern, Fenster ≤ 64, kumulative + selektive ACKs, Wiederholung, CRC über `PortableBinaryWriter`). WebRTC-Transport selbst fehlt (Bibliothek nötig). |
| `AdaptiveBitrateController` (+ `Rung`, `Feedback`, `Decision`, `Trend`) | `final class` / `record`s / `enum` | P1-Welle 6 (`#6051`): misst RTT (Echo − Haltezeit), Verlust und Empfangsrate aus Empfängerberichten; Überlast → 85 % der Empfangsrate, Unterlast → +8 %/s; Auflösungsleiter 1080p/720p/540p/360p mit 20 %-Hysterese. |
| `VramTracker` (+ `Kind`) | `final class` / `enum` | `#1246`: engineseitige Textur-/Puffer-VRAM-Buchführung; melden `Texture`, `Framebuffer` und der Quad-VBO von `RenderPipeline2D`. |
| `ArenaAllocator` | `final class` | K-13 (`#5524`, teilweise): Off-Heap-Frame-Allokator über `java.lang.foreign.Arena` (reflektiv); `allocate` liefert Offsets in einen direkten `ByteBuffer`, ohne Heap-Objekte. |
| `ForeignAccess` | `final class` (paketintern) | K-13: reflektive FFM-Anbindung für `ArenaAllocator` und `ForeignPlatformCalls`. |
| `ForeignPlatformCalls` | `final class` | K-13 (`#5526`, teilweise): `sysctlbyname`, IOKit, D-Bus und DWM per FFM ohne eigene JNI-Bibliothek; Windows/Linux ungeprüft. |
| `GcProfileSelector` (+ `Target`, `Collector`, `Profile`) | `final class` / `enum` / `record` | K-13 (`#5525`): wählt Generational ZGC, G1 oder Serial samt Heap-Grenzen. Beleg: `GcProfileSelectorTest`, `GcProfilePauseGpuTest`. |
| `FramePacer` | `final class` | K-13 (`#5539`, teilweise): plant Frame-Start und Swap aus gemessenen Präsentationszeiten; nur gegen simuliertes 120-Hz-Display belegt. |
| `PipelineStateCache` (+ `Description`) | `final class` / `record` | K-13 (`#5516`, teilweise): persistiert Pipeline-Beschreibungen je Gerät und wärmt sie beim Laden vor. |
| `PropertyShrinker` | `final class` | `#1163`: `shrinkList(failing, holds)` entfernt Elemente, solange die Eigenschaft verletzt bleibt (lokal minimales Gegenbeispiel). |
| `PrivacyFilter` | `final class` | `#1385`: maskiert Home-Pfade (`<workspace>`), Geheimwerte und `@spoiler`-Labels; wird über `EngineLogger.setMessageFilter` und `GlfwWindow.setTitleFilter` verdrahtet. Der Studio-Schalter fehlt noch. |
| `ZoneCallTree` | `final class` | `#1284` (teilweise, ohne Studio-Ansicht): hierarchischer Call-Tree je Zone mit Aufrufanzahl, Inklusiv-/Eigenzeit und p95/p99 im gleitenden Fenster; sortierbar. Beleg: `ZoneCallTreeTest` (Overhead nur auf ruhigen 8-Kern-Rechnern). |
| `JavaBlockDryRunner` | `final class` | `#1335` (teilweise): führt einen Java-Block mit Zeitlimit aus; Abbruch per Interrupt, ein nicht unterbrechbarer Block läuft nach dem Timeout weiter. Beleg: `JavaBlockDryRunnerTest`. |
| `ContentionSampler` (+ `Span`) | `final class` / `record` | `#1352` (teilweise, ohne Studio-Darstellung): liest blockierte Threads mit Lock, Besitzer und Stacktrace über `ThreadMXBean`. Beleg: `ContentionSamplerTest`. |
| `WatchHistory` (+ `Point`) | `final class` / `record` | `#1359` (teilweise, ohne Mini-Diagramm-Zeichnung und ohne Time-Travel-Sprung): Ringpuffer numerischer Watch-Werte mit exaktem Min/Max, Sparkline-Höhen und Spalte-zu-Schritt. Beleg: `WatchHistoryTest`. |
| `DirtyTransformTree` | `final class` | Kapitel 4, `#1704` (VOLL): SoA-Transform-Baum mit Dirty-Liste ohne Vollscan; `update()` rechnet nur oberste geänderte Teilbäume neu, Normalmatrix = Kofaktor der oberen 3×3. Beleg: `DirtyTransformTreeTest`. |
| `PrefabTemplate` (+ `Node`) | `record` | Kapitel 4, `#1705` (VOLL, reines Datenmodell ohne Szenen-Anbindung): Basis- oder Varianten-Template mit Knoten, Property-Deltas je Knotenname, Gson-JSON-Roundtrip. Beleg: `PrefabLibraryTest`. |
| `PrefabLibrary` | `final class` | Kapitel 4, `#1705`: Registry mit Basis-Prüfung, Zykluserkennung, Auflösung der Vererbungskette und Instanz-Overrides (`resolveInstance`). |
| `ReplayTrack` (+ `Frame`) | `final class` / `record` | Kapitel 4, `#1706` (TEILWEISE): frame-genauer Track aus Kamerapose, Blend-Gewichten und Licht-Zustand als rohe Float-Bits; Zustands-Checksummen (XXH3) und headless Pixel-Checksummen über `SoftwareRasterizer` (nur 2D-Quad-Projektion, keine echte 3D-Pipeline). Beleg: `ReplayTrackTest`. |
| `RenderSortKey` | `final class` | Kapitel 4, `#1751` (VOLL): 64-Bit-Sortierschlüssel; opak = Layer/Shader/Material/Tiefe vorn-hinten, transparent = Layer/Tiefe hinten-vorn/Shader/Material. |
| `RadixSorter` | `final class` | Kapitel 4, `#1751` (VOLL): stabiler LSD-Radix-Sort unsigniert über 8 Byte-Pässe mit Nutzlast; konstante Pässe werden übersprungen, Puffer vorallokiert. Beleg: `RadixSorterTest`. |
| `LightmapBakeCoordinator` | `final class` | Kapitel 4, `#1754` (TEILWEISE): progressiver Lightmap-Bake im Hintergrund-Thread über `PathTracedLightmapBaker.accumulate` in Blöcken, Abbruch, bitgleich zum Einzeldurchlauf. UV2-Packung (`tools.LightmapUvGenerator`, #4644) nicht verdrahtet (Architekturregel core→tools). Beleg: `LightmapBakeCoordinatorTest`. |
| `DynamicBufferRing` (+ `Backend`) | `final class` / `interface` | Kapitel 4, `#1753` (TEILWEISE): dreifacher Ring mit Fences; statt Warten wird verwaist (`orphanCount`). Kein persistent-gemappter Pfad (GL 4.1 ohne `glBufferStorage`). Belege: `DynamicBufferRingTest` (Fake-GPU) und `DynamicBufferRingGpuTest` (GL, 600 Frames, 0 `GL_WAIT_FAILED`). |
| `LodMeshSimplifier` (+ `Result`) | `final class` / `record` | Kapitel 4, `#1709` (TEILWEISE): QEM-Kantenkollaps auf vorhandene Endpunkte; Randkanten, Materialgrenzen und nicht-mannigfaltige Kanten gesperrt; Verbindungs-, Umklapp- und UV-Schwellen-Prüfung. Ohne Importer-Anbindung; bei UV-Schwelle 0,05 nur 38,7 % statt 25 %. Beleg: `LodMeshSimplifierTest`. Parallel existiert die private Variante in `world.HlodProxyBuilder`. |
| `MipStreamingController` (+ `Upload`) | `final class` / `record` | Kapitel 4, `#1708` (TEILWEISE): Basislevel ≤ 64 px, Nachladen je Schritt im Byte-Budget in `MipPriorityQueue`-Reihenfolge. VRAM nur über eigene Buchhaltung (macOS ohne VRAM-Abfrage); GL-Lauf mit 4096²: 2 Schritte, 52 ms. Belege: `MipStreamingControllerTest`, `MipStreamingGlGpuTest`. |
| `ShotPresetRegistry` (+ `ActorPose`, `ShotTemplate`, `ShotPose`, `BodyFrameShot`) | `final class` / `record` | `#1756`: benannte Kamera-Schuss-Vorlagen (`over_shoulder_left`, `low_angle_hero`, `dutch_tension`) mit Auflösung relativ zu Körper-Forward und Augenhöhe; `bodyFrame` liefert die körperbezogenen Kennwerte, bei Akteurwechsel bleiben sie gleich. |
| `ProjectResourceAudit` (+ `Report`) | `final class` / `record` | `#1789` (teilweise, ohne Binär-Parsing von `.glb`): Abhängigkeitsgraph über Skripte, JSON und Texte; verwaiste Dateien unter `assets/` werden gelistet. CLI-Exit-Codes `0` sauber, `1` verwaist, `2` Fehler. |
| `GlslIncludeGraph` (+ `IncludeDirective`) | `final class` / `record` | `#1790` (teilweise, ohne Verdrahtung in `ShaderHotReloader`): parst `#include`-Direktiven mit Zeilennummern und ermittelt die bei einer Include-Änderung neu zu kompilierenden Shader-Quellen. |
| `RenderBudgetProfile` | `enum` | `#1791` (teilweise, ohne GPU-Messung): `HANDHELD`, `LAPTOP`, `DESKTOP_ULTRA` mit Cluster-Gitter, Volumetric-Samples, Shadow-Cascades, LOD-Bias und Pass-Auflösungsfaktor. |
| `RenderBudgetSwitcher` (+ `PassTarget`, `TargetAllocator`) | `final class` | `#1791` (teilweise): wendet ein Profil gebündelt auf alle Pass-Ziele an, erzeugt nur geänderte Ziele neu und gibt bei Fehlern das alte Profil mit den Zielen frei. |
| `SceneSeedPropagator` | `final class` | `#1792` (teilweise, nur macOS geprüft): leitet Teil-Seeds per `Xxh3` ab und platziert Bäume bitgenau reproduzierbar, ohne `Math`-Trigonometrie. |
| `FrameTimePercentileTracker` (+ `Stats`) | `final class` / `record` | Kapitel 12 (`#3253`): allokationsfreier HDR-Histogramm-Tracker für Frame-Dauern (`P50`, `P95`, `P99`, `P99.9`). |
| `GcPauseBudgetRunner` (+ `Collector`, `Config`, `Report`) | `final class` / `enum` / `record`s | Kapitel 12 (`#3256`): GC-Pause- und Safepoint-Latenz-Budget-Runner für ZGC/G1GC (Gradle-Task `gcPauseBudgetTest`, nicht in `check`). |

## Öffentliche API-Signaturen

### `EngineMode`
```java
public enum EngineMode {
    STUDIO_DUAL_WINDOW,
    STANDALONE_GAME
}
```

### `EngineConfig` & `EngineConfig.Builder`
```java
public record EngineConfig(
        EngineMode engineMode,
        String renderModeName,
        Path projectDir,
        int logicalWidth,
        int logicalHeight,
        boolean vsync,
        int targetFps,
        boolean smokeTest,
        boolean headless,
        String vpakKey,
        String startLabel
)
// Kompatibilitätskonstruktoren mit 9 bzw. 10 Komponenten (ohne vpakKey/startLabel)
public static final int DEFAULT_LOGICAL_WIDTH = 1920
public static final int DEFAULT_LOGICAL_HEIGHT = 1080
public static final int DEFAULT_TARGET_FPS = 120

public static EngineConfig defaults()
public static Builder builder()
public Builder toBuilder()
public static EngineConfig fromArgs(String[] args)
public boolean isStudioMode()
public boolean isStandaloneMode()
public boolean is3DMode()

public static final class Builder {
    public Builder engineMode(EngineMode engineMode)
    public Builder renderModeName(String renderModeName)
    public Builder projectDir(Path projectDir)
    public Builder logicalWidth(int logicalWidth)
    public Builder logicalHeight(int logicalHeight)
    public Builder vsync(boolean vsync)
    public Builder targetFps(int targetFps)
    public Builder smokeTest(boolean smokeTest)
    public Builder headless(boolean headless)
    public Builder startLabel(String startLabel)
    public EngineConfig build()
}
```

### `EngineLogger`, `EngineLogger.Level` & `EngineLogger.LogEntry`
```java
public final class EngineLogger
public static final int DEFAULT_CAPACITY = 2000

public enum Level { DEBUG, INFO, WARN, ERROR }
public record LogEntry(Instant timestamp, Level level, String category, String message) {
    public String format()
}

public EngineLogger()
public EngineLogger(int capacity)
public void log(Level level, String category, String message)
public void info(String message)
public void info(String category, String message)
public void warn(String message)
public void warn(String category, String message)
public void error(String message)
public void error(String category, String message)
public void error(String category, String message, Throwable throwable)
public void debug(String message)
public void debug(String category, String message)
public void addListener(Consumer<LogEntry> listener)
public void removeListener(Consumer<LogEntry> listener)
public List<LogEntry> getRecentEntries(int max)
public void clear()
public int size()
public int getCapacity()
public void setMinimumLevel(Level minimumLevel)
public Level getMinimumLevel()
public void setConsoleOutputEnabled(boolean consoleOutputEnabled)
public boolean isConsoleOutputEnabled()
```

### `ProjectDescriptor`
```java
public final class ProjectDescriptor
public static final String FILE_NAME = "project.vjava.json"

public ProjectDescriptor()
public ProjectDescriptor(
        String title, String version, String author, String renderMode,
        int logicalWidth, int logicalHeight, String entryLabel,
        String defaultLanguage, String dialogueMode, String windowTitle, String iconPath
)
public static ProjectDescriptor createDefault(String title)
public static ProjectDescriptor load(Path projectDir) throws IOException
public static void save(Path projectDir, ProjectDescriptor descriptor) throws IOException
public void normalizeDefaults()
public String getTitle() / public void setTitle(String title)
public String getVersion() / public void setVersion(String version)
public String getAuthor() / public void setAuthor(String author)
public String getRenderMode() / public void setRenderMode(String renderMode)
public int getLogicalWidth() / public void setLogicalWidth(int logicalWidth)
public int getLogicalHeight() / public void setLogicalHeight(int logicalHeight)
public String getEntryLabel() / public void setEntryLabel(String entryLabel)
public String getDefaultLanguage() / public void setDefaultLanguage(String defaultLanguage)
public String getDialogueMode() / public void setDialogueMode(String dialogueMode)
public String getWindowTitle() / public void setWindowTitle(String windowTitle)
public String getIconPath() / public void setIconPath(String iconPath)
public String getVpakEncryptionKey() / public void setVpakEncryptionKey(String vpakEncryptionKey)
public String getAccentColorHex() / public void setAccentColorHex(String accentColorHex)
public boolean isUseCustomMainMenuScreen() / public void setUseCustomMainMenuScreen(boolean useCustomMainMenuScreen)
public String getCustomMainMenuScreenName() / public void setCustomMainMenuScreenName(String customMainMenuScreenName)
```

### `GameClock`
```java
public final class GameClock
public static final double FIXED_TIMESTEP = 1.0 / 60.0
public static final double MAX_FRAME_DELTA = 0.25
public static final int MAX_STEPS_PER_FRAME = 15

public int advanceFrame(double realDeltaSeconds)
public double getInterpolationAlpha()
public double getTotalTimeSeconds()
public long getTickCount()
public int getCurrentFps()
public boolean isPaused()
public void setPaused(boolean paused)
public double getTimeScale()
public void setTimeScale(double timeScale)
public double getFixedTimestep()
public void reset()
```

### `InputManager`
```java
public final class InputManager
public static final int KEY_COUNT = GLFW.GLFW_KEY_LAST + 1
public static final int MOUSE_BUTTON_COUNT = GLFW.GLFW_MOUSE_BUTTON_LAST + 1
public static final int MAX_JOYSTICKS = GLFW.GLFW_JOYSTICK_LAST + 1
public static final int GAMEPAD_BUTTON_COUNT = GLFW.GLFW_GAMEPAD_BUTTON_LAST + 1
public static final int GAMEPAD_AXIS_COUNT = GLFW.GLFW_GAMEPAD_AXIS_LAST + 1

public void attachToWindow(long windowHandle)
public void detachCallbacks()
public void dispose()
public void beginFrame()
public void endFrame()
public void pollGamepads()
public void updateGamepadState(int joystickId, boolean connected, boolean[] buttons, float[] axes)
public void onKey(int key, int scancode, int action, int mods)
public void onChar(int codepoint)
public void onMouseButton(int button, int action, int mods)
public void onCursorPos(double windowX, double windowY)
public void onScroll(double xOffset, double yOffset)
public void onWindowFocus(boolean focused)
public boolean isKeyDown(int key)
public boolean wasKeyJustPressed(int key)
public boolean wasKeyJustReleased(int key)
public boolean isShiftDown()
public boolean isCtrlDown()
public boolean isAltDown()
public boolean isSuperDown()
public String drainTypedChars()
public void setLogicalSize(int logicalWidth, int logicalHeight)
public void setViewport(double vpX, double vpY, double vpW, double vpH)
public void updateLetterboxViewport(int windowWidth, int windowHeight)
public double windowToLogicalX(double windowX)
public double windowToLogicalY(double windowY)
public double getWindowMouseX()
public double getWindowMouseY()
public double getLogicalMouseX()
public double getLogicalMouseY()
public double getClampedLogicalMouseX()
public double getClampedLogicalMouseY()
public double getMouseDeltaX()
public double getMouseDeltaY()
public boolean isMouseInsideViewport()
public boolean isMouseButtonDown(int button)
public boolean wasMouseButtonJustPressed(int button)
public boolean wasMouseButtonJustReleased(int button)
public double getScrollX()
public double getScrollY()
public double consumeScrollX()
public double consumeScrollY()
public boolean isGamepadConnected()
public boolean isGamepadConnected(int joystickId)
public int getActiveGamepadId()
public boolean isGamepadButtonDown(int button)
public boolean isGamepadButtonDown(int joystickId, int button)
public boolean wasGamepadButtonJustPressed(int button)
public boolean wasGamepadButtonJustReleased(int button)
public float getGamepadAxis(int axis)
public float getGamepadAxis(int joystickId, int axis)
public float getRawGamepadAxis(int joystickId, int axis)
public void setGamepadDeadzone(float gamepadDeadzone)
public float getGamepadDeadzone()
public void reset()
```

### `EngineAPI`
```java
public final class EngineAPI
public static final String ENGINE_VERSION   // "KAGAYAKI " + EngineVersion.VERSION
public static final String RENDER_BACKEND_NAME = "LWJGL 3 / OpenGL 3.3 Core"
public static final String RENDER_BACKEND_PROPERTY = "render.backend"   // setzen Android-/iOS-Host

public EngineAPI(EngineConfig config)
public EngineAPI(EngineConfig config, ProjectDescriptor projectDescriptor, EngineLogger logger, GameClock clock, InputManager input)
public void logInfo(String message)
public void logWarn(String message)
public void logError(String message)
public void logError(String message, Throwable throwable)
public void logDebug(String message)
public EngineConfig getConfig()
public ProjectDescriptor getProjectDescriptor()
public void setProjectDescriptor(ProjectDescriptor descriptor)
public GameClock getClock()
public InputManager getInput()
public EngineLogger getLogger()
public void requestQuit()
public boolean isQuitRequested()
public void requestLiveReload()
public boolean consumeLiveReloadRequested()
public String getEngineVersion()
public String getRenderBackendName()
public Object getProperty(String key)
public void setProperty(String key, Object value)
public Object removeProperty(String key)
public Map<String, Object> getPropertiesSnapshot()
public <T> void registerService(Class<T> serviceType, T instance)
public <T> T getService(Class<T> serviceType)
public <T> T requireService(Class<T> serviceType)
public boolean hasService(Class<?> serviceType)
public void unregisterService(Class<?> serviceType)
```

### `StudioBridge`
```java
public interface StudioBridge {
    void init(EngineAPI api, long studioWindowHandle, long gameWindowHandle);
    void update(double dt);
    void render(int windowWidth, int windowHeight);
    void onReload();
    void dispose();
}
```

### `GameHost`
```java
public interface GameHost {
    void init(EngineApplication app, boolean glEnabled);
    void update(double dt, InputManager input);
    void renderUi(double elapsedSeconds);
    void onReload();
    void dispose();
}
```

### `EngineApplication` & `EngineApplication.Updatable`
```java
public final class EngineApplication implements AutoCloseable {
    @FunctionalInterface
    public interface Updatable {
        void update(double fixedDeltaSeconds);
    }

    public EngineApplication(EngineConfig config)
    public EngineApplication(EngineConfig config, StudioBridge studioBridge)
    public EngineApplication(EngineConfig config, StudioBridge studioBridge, GameHost gameHost)
    public void initialize()
    public void run()
    public void stepOnce(double realDeltaSeconds)
    public void switchRenderPipeline(RenderMode mode)
    public void addUpdatable(Updatable updatable)
    public void registerFrameArena(FrameLinearArena arena)
    public void unregisterFrameArena(FrameLinearArena arena)
    public void removeUpdatable(Updatable updatable)
    public EngineAPI getApi()
    public SceneGraph getSceneGraph()
    public WindowManager getWindowManager()
    public IRenderPipeline getActivePipeline()
    public boolean isInitialized()
    public GameHost getGameHost()
    @Override public void close()
}
```


### `EngineVersion`
```java
public final class EngineVersion {
    public static final String ENGINE_NAME = "KAGAYAKI";
    public static final String VERSION;   // von Gradle erzeugt (-PkagayakiVersion), Task generateBuildInfo
    public static final String VJAVA_SPEC_VERSION = "1.1";

    public static String textVariable(String key)   // [engine.version], [engine.vjava]
    public static String formatBanner()
    public static String formatProjectHeader(String projectTitle, String projectVersion)
    public static String formatProjectHeader(ProjectDescriptor descriptor)
}
```

### `ChaseLevDeque`
```java
public final class ChaseLevDeque<T> {
    public static final int INITIAL_CAPACITY = 64;
    public ChaseLevDeque()
    public void push(T item)          // nur Besitzer-Thread
    public T pop()                    // nur Besitzer-Thread, null wenn leer
    public T steal()                  // beliebiger Thread, null wenn leer/verloren
    public int sizeEstimate()
    public boolean isEmpty()
    public int capacity()
}
```

### `JobSystem`, `JobSystem.JobHandle` & `JobSystem.Stats`
```java
public final class JobSystem implements Executor, AutoCloseable {
    public JobSystem(int workerCount)
    public static int defaultWorkerCount()
    public JobHandle submit(Runnable job)
    public JobHandle submitChild(JobHandle parent, Runnable job)
    public JobHandle spawnChild(Runnable job)          // Kind des aktuell laufenden Jobs
    public JobHandle currentJob()
    @Override public void execute(Runnable command)
    public void waitFor(JobHandle handle)              // Helping-Wait auf Workern, wirft CompletionException
    public JobHandle startFiber(Runnable body)         // Virtual-Thread-Fiber
    public static void fiberYield()
    public int workerCount()
    public Stats stats()
    @Override public void close()

    public static final class JobHandle {
        public boolean isDone()
        public Throwable failure()
    }
    public record Stats(int workerCount, long executedJobs, long stolenJobs, long busyNanos)
}
```

### `FrameLinearArena` & `FrameLinearArena.Mode`
```java
public final class FrameLinearArena implements AutoCloseable {
    public static final int BASE_ALIGNMENT = 64;
    public enum Mode { CONFINED, SHARED }
    public static FrameLinearArena ofConfined(int capacityBytes)
    public static FrameLinearArena ofShared(int capacityBytes)
    public int allocate(int bytes)                     // 8-Byte-aligniert, liefert Offset in memory()
    public int allocate(int bytes, int alignment)
    public void endFrame()                             // Tick-Ende-Reset (EngineApplication#registerFrameArena)
    public ByteBuffer memory()
    public Mode mode()
    public int usedBytes()
    public int capacityBytes()
    public int highWaterMark()
    public long frameIndex()
    public boolean isClosed()
    @Override public void close()
}
```
Hinweis: `java.lang.foreign` (`Arena`/`MemorySegment`) ist in Java 21 Preview-API; die Referenz-Implementierung nutzt
daher Direct-Buffer mit identischer Semantik (`ofConfined`/`ofShared`) und kann ab Java 22 ohne API-Bruch umgestellt werden.

### `OffHeapBlockPool`
```java
public final class OffHeapBlockPool implements AutoCloseable {
    public OffHeapBlockPool(int blockSize, int alignment, int blocksPerSlab)
    public ByteBuffer acquire()                        // genullt, aligniert, native Byte-Order
    public void release(ByteBuffer block)
    public int blockSize()
    public int alignment()
    public long reservedBytes()
    public int totalBlocks()
    public int freeBlockCount()
    @Override public void close()
}
```

### P0-Welle 3: `FrameClock`, `InputReplayStream`, `DeterministicGameLoop`, `Xxh3` (#2227)
```java
public final class Xxh3 {
    public static long hash64(byte[] data)
    public static long hash64(byte[] data, int offset, int length, long seed)
}

public final class FrameClock {
    public FrameClock(int ticksPerSecond, int maxTicksPerFrame)
    public int advance(long frameNanos)               // fällige Ticks dieses Frames
    public double alpha()
    public double tickSeconds()
    public int ticksPerSecond()
    public long tickCount()
    public long droppedTicks()
    public void reset()
}

public final class InputReplayStream {
    public enum Kind { INPUT, CHOICE, RANDOM }
    public record Event(long tick, Kind kind, long value) { public int action(); public int inputValue(); }
    public InputReplayStream(long seed)
    public void recordInput(long tick, int action, int value)
    public void recordChoice(long tick, int index)
    public void recordRandom(long tick, long value)
    public void completeTick(long tick)
    public void append(Event event)
    public long seed()
    public long tickCount()
    public List<Event> events()
    public byte[] toBytes()
    public static InputReplayStream fromBytes(byte[] data)
}

public final class DeterministicGameLoop {
    public interface Simulation { void step(TickContext context); byte[] snapshot(); }
    @FunctionalInterface public interface LiveInput { void sample(long tick, InputReplayStream stream); }
    public static DeterministicGameLoop recording(Simulation simulation, FrameClock clock, long seed,
                                                  LiveInput liveInput, long tickLimit)
    public static DeterministicGameLoop replaying(Simulation simulation, FrameClock clock, InputReplayStream stream)
    public int runFrame(long frameNanos)
    public boolean finished()
    public long tick()
    public long[] stateHashes()                        // XXH3-64 je Tick
    public InputReplayStream stream()
    public FrameClock clock()
    public final class TickContext { long tick(); double tickSeconds(); List<InputReplayStream.Event> inputs();
                                     int choice(); long nextLong(); int nextInt(int bound); }
}
```
Hinweis: `EngineApplication` nutzt weiterhin `GameClock`; `DeterministicGameLoop` ist der headless, replay-fähige
Loop-Kern (Integration in die Fenster-Laufzeit folgt mit dem `FrameDriver` aus Welle 5).

### Input-, WASD-, Physik- & Modal-Architekturvertrag (Wave P2-8)
1. **Zentraler Input-Zyklus (`InputManager`)**: `beginFrame()` pollt verbundene Gamepads -> Events (`onKey`, `onMouseButtonWithTimestampNanos`, `onCursorPos`, `onScroll`, `onGamepadHotPlug`, `onWindowFocus`) puffern in `frameInputEvents` -> Konsumenten fragen Zustände über `KeybindingRemapper` (`isActionDown`, `isActionJustPressed`) ab -> `endFrame()` setzt flüchtige Edge-Flags & Event-Log zurück.
2. **Prioritäts-Routing (`InputWorkflowAndMacroServices.InputPriorityStack`)**: Strenge Schichtung `SCREEN_MODAL > DEBUG_OVERLAY > ARENA > DIALOGUE`. Geöffnete Modals blockieren WASD-Arena (`wasd_init` / `ObjectMotionController`) und Dialog-Hotkeys vollständig. Ausgeblendetes HUD wird per `Escape`/Rechtsklick zuerst wieder eingeblendet (`RESTORE_HIDDEN_HUD`), Widget-Hitboxen konsumieren Klicks vor Canvas-Advance.
3. **Barrierefreiheit & Multi-Device (`InputDeviceAndAccessibilityServices`)**: 120-ms-Action-Puffer vor Bodenlandung/Übergängen, 400/80-ms-Repeat-Timer, 0,7-s-Hold-to-Confirm, Toggle-vs-Hold-Skip, 300-ms-Gamepad-Skip-Guard, proportionale Links-Stick-Skalierung, D-Pad/Stick-Edge-Entprellung und `.vinput`-Makro-Regressionstests.

### P0-Welle 5: `RenderDevice`, `RenderCommandBuffer`, `RenderTarget`, Backends (#5423)
```java
public enum ShaderDialect { GLSL_330_CORE, GLSL_300_ES, GLSL_300_ES_WEBGL2, GLSL_450_VULKAN, WGSL;
    public String preamble(); public boolean mediumPrecision(); public String apply(String body) }
public enum RenderTargetFormat { RGBA8, RGBA16F }
public enum RenderBlendMode { REPLACE, PREMULTIPLIED_ALPHA, ADDITIVE }

public interface RenderDevice {
    String backendName();
    ShaderDialect shaderDialect();
    int maxTextureSize();
    boolean supportsRenderTargetFormat(RenderTargetFormat format);
    default RenderTarget createRenderTarget(int width, int height, RenderTargetFormat format)
    void submit(RenderCommandBuffer commands, RenderTarget target);
    default String translateShader(String body)
}
public final class Gl33RenderDevice implements RenderDevice { public Gl33RenderDevice() }
public final class NativeGlRenderDevice implements RenderDevice { public NativeGlRenderDevice(); public void dispose() }  // echte GPU
public final class Gles3RenderDevice implements RenderDevice { public Gles3RenderDevice() }
public final class WebGl2RenderDevice implements RenderDevice { public WebGl2RenderDevice() }
public final class SoftwareRasterizer {
    public SoftwareRasterizer(boolean mediumPrecision)
    public boolean mediumPrecision()
    public void execute(RenderCommandBuffer buffer, RenderTarget target)
}

public final class RenderCommandBuffer {
    public static final int FLOATS_PER_VERTEX = 6;      // x, y (NDC), r, g, b, a (vormultipliziert)
    public sealed interface Command permits Clear, Viewport, Scissor, Blend, DrawTriangles {}
    public record Clear(float r, float g, float b, float a) implements Command
    public record Viewport(int x, int y, int width, int height) implements Command
    public record Scissor(boolean enabled, int x, int y, int width, int height) implements Command
    public record Blend(RenderBlendMode mode) implements Command
    public record DrawTriangles(float[] vertices) implements Command { public int triangleCount() }
    public RenderCommandBuffer clear(float r, float g, float b, float a)
    public RenderCommandBuffer viewport(int x, int y, int width, int height)
    public RenderCommandBuffer scissor(int x, int y, int width, int height)
    public RenderCommandBuffer disableScissor()
    public RenderCommandBuffer blend(RenderBlendMode mode)
    public RenderCommandBuffer drawTriangles(float... vertices)
    public List<Command> commands()
    public void reset()
}

public final class RenderTarget {
    public int width(); public int height(); public RenderTargetFormat format()
    public float channel(int x, int y, int channel)
    public float[] pixels()
    public byte[] toRgba8()                             // Zeile 0 = unten (glReadPixels)
}
```

### P0-Welle 5: `VirtualFileSystem`, `VfsSource`, Quellen (#5424)
```java
public interface VfsSource {
    String describe();
    boolean exists(String path) throws IOException;
    byte[] read(String path) throws IOException;        // NoSuchFileException wenn fehlend
    List<String> list(String directory) throws IOException;
    default boolean writable()
    default void write(String path, byte[] data) throws IOException
    default boolean delete(String path) throws IOException
}
public final class DirectoryVfsSource implements VfsSource { public DirectoryVfsSource(Path root, boolean writable); public Path root() }
public final class InMemoryVfsSource implements VfsSource { public InMemoryVfsSource(String name) }
public final class HttpVfsSource implements VfsSource {
    @FunctionalInterface public interface Fetcher { Optional<byte[]> fetch(URI uri) throws IOException; }
    public HttpVfsSource(URI baseUri, Fetcher fetcher)
    public static Fetcher urlConnectionFetcher(Duration timeout)
    public URI baseUri()
}
public final class VirtualFileSystem {
    public static final String RES = "res", USER = "user", CACHE = "cache";
    public record Location(String scheme, String path) { public static Location parse(String uri) }
    public VirtualFileSystem()
    public static VirtualFileSystem standard(VfsSource resources, VfsPlatformPaths paths)
    public static String normalizePath(String path)     // verbietet absolute Pfade und ".."
    public VirtualFileSystem mount(String scheme, VfsSource source)   // zuletzt gemountet = höchster Vorrang
    public boolean unmount(String scheme, VfsSource source)
    public List<VfsSource> sources(String scheme)
    public boolean exists(String uri) throws IOException
    public byte[] read(String uri) throws IOException
    public void write(String uri, byte[] data) throws IOException
    public boolean delete(String uri) throws IOException
    public List<String> list(String uri) throws IOException
}
public record VfsPlatformPaths(Path userDir, Path cacheDir) {
    public static VfsPlatformPaths desktop(String osName, String userHome, Map<String, String> env, String appId)
    public static VfsPlatformPaths currentDesktop(String appId)
}
```

### P0-Welle 5: `FrameDriver`, `BlockingLoopFrameDriver`, `HostCallbackFrameDriver`, `FrameStepper` (#5427)
```java
public interface FrameDriver {
    @FunctionalInterface interface FrameCallback { boolean onFrame(long timestampNanos); }
    void start(FrameCallback callback);                 // blockierend (Desktop) bzw. sofort zurück (Host)
    void stop();
    boolean isRunning();
    long frameCount();
}
public final class BlockingLoopFrameDriver implements FrameDriver {
    public BlockingLoopFrameDriver(long targetFrameNanos)
    public BlockingLoopFrameDriver(LongSupplier clock, LongConsumer sleeper, long targetFrameNanos)
}
public final class HostCallbackFrameDriver implements FrameDriver {
    public HostCallbackFrameDriver()
    public boolean onChoreographerFrame(long frameTimeNanos)
    public boolean onAnimationFrame(double timestampMillis)
    public boolean onDisplayLink(double timestampSeconds)
}
public final class FrameStepper implements FrameDriver.FrameCallback {
    public interface Listener { void tick(long tickIndex, double tickSeconds); default void render(double alpha) }
    public FrameStepper(LongToIntFunction advance, long phaseNanos, long maxFrames)
    public static long halfTickNanos(int ticksPerSecond)
    public static FrameStepper of(FrameClock clock, Listener listener, long maxFrames)
    public static FrameStepper of(DeterministicGameLoop loop, long maxFrames)
    public long frames()
    public long ticks()
}
```
Hinweis: `EngineApplication` behält ihre GLFW-Schleife; `FrameDriver` ist die zusätzliche, headless testbare
Abstraktion, über die Web-/Mobile-Hosts (`de.swfdtf.platform`) den Takt vorgeben.

### P0-Welle 8: Action-Sets/Layer, Input-Ringpuffer, IMU-Fusion, Barrierefreiheits-Bus (#2422, #2423, #2426, #2427)
```java
public sealed interface InputActionContext permits InputActionSet, InputActionLayer {
    String name(); int priority(); Map<String, List<String>> bindings(); boolean consumesInput();
}
public record InputActionSet(String name, int priority, Map<String, List<String>> bindings, boolean consumesInput,
                             boolean blocking) implements InputActionContext {
    public static Builder builder(String name)   // .priority .consumesInput .blocking .bind(action, controls...) .build
}
public record InputActionLayer(String name, String parentSet, int priority, Map<String, List<String>> bindings,
                               boolean consumesInput) implements InputActionContext {
    public static Builder builder(String name, String parentSet)
}
public final class InputActionStack {
    public static final float DEFAULT_ACTIVATION_THRESHOLD = 0.25f;
    @FunctionalInterface public interface ControlReader { float value(String controlId);
        static ControlReader of(Map<String, Float> values); static ControlReader of(InputManager input); }
    public record ResolvedAction(String action, String owner, float value, boolean active, boolean justPressed,
                                 boolean justReleased)
    public record Resolution(Map<String, ResolvedAction> actions, List<String> contextOrder,
                             Set<String> consumedControls) { isActive; justPressed; value; owner }
    public InputActionStack(); public InputActionStack(float activationThreshold)
    public static String key(int); mouseButton(int); gamepadButton(int); gamepadAxis(int)  // "key:..", "axis+:.." …
    public void pushSet(InputActionSet); public InputActionSet popSet(); public boolean removeSet(String)
    public void enableLayer(InputActionLayer); public boolean disableLayer(String); public boolean isLayerEnabled(String)
    public List<InputActionContext> effectiveContexts(); public Resolution resolve(ControlReader); public int setCount()
}

public record InputFrameSnapshot(long tick, long buttonMask, short[] axes, int crc32) {
    public static final int MAX_AXES = 255;
    public static InputFrameSnapshot of(long tick, long buttonMask, short[] axes)
    public static short quantize(float); public static float dequantize(short); public static int encodedSize(int)
    public boolean isDown(int bit); public float axis(int); public short rawAxis(int); public int axisCount()
    public boolean isValid(); public byte[] toBytes(); public void writeTo(ByteBuffer)
    public static InputFrameSnapshot fromBytes(byte[]); public static InputFrameSnapshot readFrom(ByteBuffer)
}
public final class InputSnapshotRingBuffer {
    public static final int DEFAULT_DEPTH = 64;
    public InputSnapshotRingBuffer(int axisCount); public InputSnapshotRingBuffer(int capacity, int axisCount)
    public void record(long tick, long buttonMask, float[] axisValues)   // allokationsfrei
    public void put(InputFrameSnapshot snapshot)
    public boolean contains(long tick); public long mask(long tick); public short rawAxis(long tick, int index)
    public InputFrameSnapshot snapshot(long tick); public long oldestTick(); public long newestTick()
    public int size(); public int capacity(); public int axisCount()
    public byte[] toBytes(); public static InputSnapshotRingBuffer fromBytes(byte[])
}

public final class ImuFusionEstimator {
    public record Config(float beta, float fastGain, float fastThresholdDeg, float stationaryGyro,
                         float stationaryAccel, int stationarySamples, float biasTauFast, float biasTauSlow) {
        public static Config defaults() }
    public ImuFusionEstimator(); public ImuFusionEstimator(Config)
    public void reset(); public void reset(Quaternionfc orientation)
    public void update(float gx, float gy, float gz, float ax, float ay, float az, float dt)  // rad/s, g, s
    public void recenter(); public float yawRadians()
    public Quaternionf worldOrientation(Quaternionf dest); public Quaternionf playerOrientation(Quaternionf dest)
    public Vector3f gyroBias(Vector3f dest); public boolean isStationary(); public float gravityErrorDeg()
    public boolean isInitialized(); public static float angleBetweenDeg(Quaternionfc a, Quaternionfc b)
}

public final class AccessibilityInputBus {
    public static final int DEFAULT_VIRTUAL_GAMEPAD_SLOT = InputManager.MAX_JOYSTICKS - 1;
    public enum VirtualAction { NAV_UP, NAV_DOWN, NAV_LEFT, NAV_RIGHT, CONFIRM, CANCEL, ADVANCE, MENU, INTERACT,
                                MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT }
    public enum Phase { PRESS, RELEASE, TAP }
    public record Event(long frame, String sourceId, VirtualAction action, Phase phase)
    public AccessibilityInputBus(); public AccessibilityInputBus(int virtualGamepadSlot)
    public AccessibilityInputBus register(VirtualActionSource); public boolean unregister(String sourceId)
    public List<VirtualActionSource> sources(); public void publish(VirtualAction, Phase)
    public void pump(InputManager input); public void releaseAll(InputManager input)
    public boolean isHeld(VirtualAction); public List<Event> history(); public long totalEvents()
    public int virtualGamepadSlot(); public long frame()
}
public interface VirtualActionSource {
    enum Kind { SWITCH, EYE_GAZE, COPILOT, VOICE, SCRIPTED }
    @FunctionalInterface interface Sink { void emit(VirtualAction action, Phase phase); }
    String id(); Kind kind(); void poll(long frame, Sink sink);
}
public final class VirtualActionSources {
    public static final class Queued implements VirtualActionSource { Queued(String id, Kind kind); enqueue(action, phase) }
    public static final class SwitchScanning implements VirtualActionSource {
        SwitchScanning(String id, List<VirtualAction> scanSet, int dwellFrames); pressNext(); pressSelect(); highlighted() }
    public static final class EyeGazeDwell implements VirtualActionSource {
        EyeGazeDwell(String id, int dwellFrames); addRegion(name, x, y, w, h, action, hold); gaze(x, y); gazeLost();
        heldRegion() }
    public static final class VoiceCommands implements VirtualActionSource {
        VoiceCommands(String id); static withDefaults(String id); register(action, phase, phrases...);
        registerStop(phrases...); hear(String utterance); unrecognized() }
}
```
Abbildung des Busses: `NAV_*` → D-Pad, `CONFIRM`/`CANCEL` → A/B, `MOVE_*` → linker Stick des virtuellen Gamepads
(Slot 15, per `InputManager.setVirtualGamepadSlot` vor dem Trennen durch `pollGamepads()` geschützt); `ADVANCE` →
Leertaste, `MENU` → Escape, `INTERACT` → `E`. `InputManager` erhielt dafür `setVirtualGamepadSlot(int, boolean)`.

### P0-Welle 9b: Roh-Zeiger-Hook im `InputManager`, Pointer-Brücke (#2427)
```java
public final class InputManager {
    public interface RawPointerListener {
        void onCursor(double windowX, double windowY, int buttonMask, long timestampNanos);
        void onButton(int button, boolean pressed, double windowX, double windowY, int buttonMask,
                      long timestampNanos);
        void onWindowSize(int windowWidth, int windowHeight);
        void onFrameInputComplete();
    }
    public void setRawPointerListener(RawPointerListener listener)   // null = abmelden
    public RawPointerListener getRawPointerListener()
    public void completeFrameInput()                                  // nach dem Event-Polling eines Frames
}
```
- `EngineApplication` installiert beim Initialisieren per Reflexion `platform.GlfwPointerBridge.install(EngineAPI)`
  (kein Compile-Zeit-Import `core → platform`) und ruft je Frame `input.completeFrameInput()`. Fehlt die Klasse,
  wird nur gewarnt; das bisherige Maus-Routing des `InputManager` bleibt unverändert.
- Ein `AccessibilityInputBus`-`ADVANCE` (Leertaste) schiebt im Spiel den Dialog vor, ohne zusätzlich das fokussierte
  Widget auszulösen; `INTERACT` (`E`) löst `on_interact` aus (siehe `ui`).

### P0-Welle 17: `RenderSnapshot`, `RenderSnapshotBuffer` (#1623)
```java
public final class RenderSnapshot {
    public static final int MATRIX_FLOATS = 16, INSTANCE_BYTES = 80, HEADER_BYTES = 128;
    public boolean verifyChecksum(); public long checksum(); public long frameIndex(); public long simulationTick()
    public int instanceCount(); public int maxInstances(); public float viewMatrix(int e); public float projectionMatrix(int e)
    public long entityId(int i); public int meshId(int i); public int materialId(int i); public float modelMatrix(int i, int e)
    public void copyModelMatrix(int i, float[] out, int offset)
    public final class Writer { void setCamera(float[] view, float[] projection); int addInstance(long entityId, int meshId, int materialId, float[] model); int instanceCount() }
}

public final class RenderSnapshotBuffer {
    public RenderSnapshotBuffer(int maxInstances)
    public RenderSnapshot.Writer beginWrite(long simulationTick)   // Simulations-Thread; wartet ggf. auf release()
    public void publish()
    public RenderSnapshot acquire()                               // Render-Thread; null vor dem ersten publish()
    public void release(RenderSnapshot snapshot)
    public long writerWaits(); public long framesWritten()
}
```
Hinweis: Genau ein Simulations- und ein Render-Thread. `EngineApplication`/`RenderPipeline3D` nutzen den Puffer noch
nicht; die Extraktion aus `Scene3DWorld` ist Aufgabe des Aufrufers.

### P0-Welle 20: `NetRole` (#5027)
```java
public record NetRole(Topology topology, int localPeerId, int authorityPeerId, boolean hasLocalPlayer) {
    public static final int SERVER_PEER = 0, UNOWNED = -1;
    public enum Topology { STANDALONE, DEDICATED_SERVER, LISTEN_SERVER, PEER_TO_PEER }
    public enum Execution { EVERYWHERE, SERVER_ONLY, AUTHORITY, OWNER, PRESENTATION }
    public static NetRole standalone(); dedicatedServer(); dedicatedClient(int peerId); listenServerHost();
    public static NetRole listenServerClient(int peerId); peer(int peerId)
    public boolean isServer(); isClient(); hasPresentation(); isServerAuthoritative()
    public boolean hasAuthority(int ownerPeerId); isLocallyOwned(int ownerPeerId); int authorityFor(int ownerPeerId)
    public boolean shouldRun(Execution execution, int ownerPeerId)
}
```
- Server-Topologien: Peer 0 hat Autorität über alles; P2P: Besitzer hat Autorität, unbesessene Objekte/Welt-Logik
  der Sitzungs-Autoritäts-Peer 0 (`isServer()` nur dort). Transport/Replikation liegen in `de.swfdtf.net`; `NetRole`
  ist bewusst transportunabhängig.

### P0-Welle 21: `PluginModuleLayerLoader`, `PluginBytecodeVerifier`, `CapabilityServiceProxy` (#2822, #2823)
```java
public final class PluginModuleLayerLoader implements AutoCloseable {
    public static final String MANIFEST_FILE = "kagayaki-plugin.properties", MODULES_DIR = "modules", API_PACKAGE = "de.swfdtf.core.api";
    public record Manifest(String id, String version, String module, String entryClass, Set<PluginCapability> capabilities) {
        static Manifest read(Path file) }                     // Properties: id, version, module, entry, capabilities=fs.read,net.http
    public record LoadedPlugin(Manifest manifest, ModuleLayer layer, Module module, IsolatedPlugin plugin, int verifiedClasses) {
        ClassLoader classLoader(); Class<?> loadVisibleClass(String className) }
    public PluginModuleLayerLoader(EngineLogger logger)
    public <T> void registerService(Class<T> type, T implementation)     // Plugins erhalten nur Capability-Proxys
    public LoadedPlugin load(Path pluginDir)                               // throws IOException, PluginSecurityException
    public List<LoadedPlugin> loadAll(Path pluginsRoot); LoadedPlugin get(String id); List<LoadedPlugin> plugins(); void close()
}

public final class PluginBytecodeVerifier {
    public record Violation(String className, String owner, String member, PluginCapability capability) { String describe() }
    public static List<Violation> scan(byte[] classBytes, Set<PluginCapability> granted)
    public static void verifyClass(String pluginId, byte[] classBytes, Set<PluginCapability> granted)
    public static int verifyModule(String pluginId, ModuleReference module, Set<PluginCapability> granted)
}

public final class CapabilityServiceProxy {
    public static <T> T wrap(Class<T> serviceType, T target, String pluginId, Set<PluginCapability> granted)
    public static Set<PluginCapability> requiredCapabilities(Class<?> serviceType, Method method)
}
```
- Isolation: Zwei Plugins können gleichnamige Module (z. B. `com.google.gson`) in verschiedenen Versionen mitbringen;
  die Gson-Version des Hosts (Klassenpfad) ist für Plugins unsichtbar.
- Einschränkung: Der Verifier analysiert den Konstantenpool; reflexive Zugriffe über Zeichenketten
  (`Class.forName("java.net.Socket")`) erkennt er nicht. Der bestehende `PluginLoader` (Klassenpfad-`EnginePlugin`s)
  bleibt unverändert; `EngineApplication` nutzt den Layer-Loader noch nicht.

### P0-Welle 22: `ArchitectureFitness` (#3222), `PackageSignatureVerifier` (#3225)
```java
public final class ArchitectureFitness {
    public record ClassNode(String name, String packageName, boolean publicClass, Set<String> dependencies) { String topLevelName() }
    public record Violation(String rule, String detail)
    public interface Rule { String name(); List<Violation> check(ClassGraph graph) }
    public static final class ClassGraph {
        public static ClassGraph of(List<ClassNode> nodes); Map<String, ClassNode> classes()
        public Map<String, Set<String>> packageDependencies(); List<Set<String>> packageCycles() }
    public static ClassNode readClass(byte[] classBytes) throws IOException
    public static ClassGraph scan(Path classesRoot) throws IOException
    public static List<Violation> evaluate(ClassGraph graph, List<Rule> rules)
    public static Rule acyclicPackages(String packagePrefix, List<Set<String>> frozenCycles)
    public static Rule packagePrivacy(String packageName, Set<String> internalClasses, Set<String> allowedPackages)
    public static Rule layerMustNotDependOn(String ruleName, Set<String> layerPackages, Set<String> forbiddenPrefixes)
}

public final class PackageSignatureVerifier {                 // SIGNATURE_SUFFIX = ".sig", DEFAULT_HEADER_LENGTH = 4096
    public PackageSignatureVerifier(TrustStore trustStore, Clock clock)
    public static final class TrustStore { TrustStore addRoot(PublicKey rootKey); PublicKey root(String keyId) }
    public record PublisherCertificate(String subject, byte[] publicKey, long notAfter, String issuerKeyId, byte[] signature) {
        static PublisherCertificate issue(String subject, PublicKey publisherKey, Instant notAfter, PublicKey rootPublic,
                                          PrivateKey rootPrivate) }
    public record VerifiedPackage(String publisher, String fileSha256, long bytesRead)
    public static String keyId(PublicKey key)
    public static Path signFile(Path file, int headerLength, PublisherCertificate cert, PrivateKey publisherKey)
    public static byte[] sign(InputStream data, int headerLength, PublisherCertificate cert, PrivateKey publisherKey)
    public static Path signatureFileFor(Path file)
    public VerifiedPackage verifyFile(Path file)                               // throws SecurityException
    public VerifiedPackage verify(InputStream data, byte[] detachedSignature)  // throws IOException, SecurityException
}
// PluginModuleLayerLoader: neuer Konstruktor PluginModuleLayerLoader(EngineLogger logger, PackageSignatureVerifier verifier)
//   → prüft vor dem Auflösen jedes modules/*.jar gegen <jar>.sig.
```
- `ArchitectureFitnessTest` friert den Altzyklus `core ⇄ graphics ⇄ audio ⇄ parser ⇄ state` ein (darf nicht wachsen);
  alle übrigen Pakete müssen azyklisch sein, ECS-Speicherinterna (`Archetype`, `ArchetypeChunk`, `EntityRegistry`,
  `CommandBuffer`) dürfen außerhalb von `ecs` nicht referenziert werden, Logik-Pakete nicht `org.lwjgl.opengl/glfw`.
- Signaturen: kein X.509/PKIX, sondern ein eigenes kompaktes Zertifikatsformat (`KCRT`) mit einer Ebene (Wurzel →
  Herausgeber); keine Sperrlisten.

### P0-Welle 23: `PieceTable`, `PieceTableEditor` (#1224), `TimeTravelSnapshotRing` (#1225)
```java
public final class PieceTable {
    public static PieceTable of(String text)
    public int length(); int lineCount(); int pieceCount()
    public PieceTable insert(int offset, String text); PieceTable delete(int offset, int length)
    public char charAt(int offset); String substring(int start, int end); String text()
    public int lineStart(int line); int lineOfOffset(int offset); String line(int line)
}
public final class PieceTableEditor {                              // MAX_COALESCED_EDITS = 256
    public record Transaction(String label, PieceTable before, PieceTable after, int edits)
    public PieceTableEditor(PieceTable initial); PieceTableEditor(PieceTable initial, int maxUndo)
    public PieceTable current(); void insert(int offset, String text); void delete(int offset, int length)
    public void replace(int offset, int length, String text)
    public void beginTransaction(String label); void commitTransaction(); void rollbackTransaction(); void seal()
    public boolean undo(); boolean redo(); int undoDepth(); int redoDepth()
}
public final class TimeTravelSnapshotRing {
    public record StageTransform(float x, float y, float scaleX, float scaleY, float rotation, float alpha)
    public record CallFrame(String label, int statementIndex)
    public record Snapshot(long step, Map<String, Object> variables, List<CallFrame> callStack,
                           Map<String, StageTransform> stage) { long stateHash() }
    public interface StepMutator { void set(String name, Object value); Object get(String name);
        void pushFrame(CallFrame frame); CallFrame popFrame(); void setTransform(String nodeId, StageTransform t) }
    public TimeTravelSnapshotRing(int capacity)
    public long recordStep(String statementId, Consumer<StepMutator> mutation)
    public boolean stepBack(); boolean stepForward(); long position(); int retainedSteps(); int stepsBackAvailable()
    public String currentStatement(); Snapshot snapshot(); long stateHash(); long estimatedRetainedBytes()
}
```
- `PieceTable`: Puffer werden zwischen allen Versionen einer Familie geteilt (nicht thread-sicher); Offsets in `char`s.
  Ein bestehender Studio-Texteditor existiert noch nicht; der Puffer ist als Baustein für ihn vorgesehen.
- `TimeTravelSnapshotRing`: Werte müssen unveränderlich sein; die Anbindung an `parser.ScriptRuntime` (Aufruf von
  `recordStep` je Statement) ist noch offen, da `core` nicht von `parser` abhängen darf.

### P0-Welle 26: `EngineKernel`, `KernelSubsystem`, `KernelCycleException` (#6026)
```java
public final class EngineKernel implements AutoCloseable {
    public enum State { CONFIGURING, RUNNING, STOPPED }
    public <T> EngineKernel register(Class<T> implementation)
    public <T> EngineKernel register(Class<T> key, Class<? extends T> implementation)
    public <T> EngineKernel provide(Class<T> key, T instance)
    public EngineKernel dependsOn(Class<?> key, Class<?>... dependencies)
    public void start()                 // KernelCycleException / IllegalStateException (fehlende Abhängigkeit)
    public void stop()                  // umgekehrte Startreihenfolge, Fehler gesammelt
    public void close()
    public <T> T get(Class<T> key)
    public List<Class<?>> startOrder()
    public State state()
}
public interface KernelSubsystem {
    default void start() throws Exception
    default void stop() throws Exception
}
public final class KernelCycleException extends IllegalStateException {
    public KernelCycleException(List<Class<?>> cycle)
    public List<String> cycle()
}
```
- Konstruktor-Injektion: genau ein öffentlicher (sonst genau ein deklarierter) Konstruktor je Implementierung;
  Parametertypen müssen registriert oder per `provide` bereitgestellt sein. Nicht-`KernelSubsystem`-Dienste werden
  erzeugt und injiziert, aber nicht gestartet/gestoppt.
- `EngineApplication` ist noch nicht auf den Kern umgestellt (siehe `docs/rfcs/0001-engine-kernel-lebenszyklus.md`).

### P1-Welle 2: Determinismus & Gamepad-Eingabe (#2245, #2247, #2429, #2430, #2431, #2432)
```java
@Deterministic public final class RollingStateHasher {
    public void putVariable(String key, Object value); public void removeVariable(String key)
    public void syncVariables(Map<String, ?> snapshot)
    public long tick(long tick, long scriptPc, long rngState, long[] entities, int entityLongs)
    public long variableDigest(); public long current(); public int variableCount(); public void reset(long seed)
}
public @interface Deterministic { }                                  // RUNTIME, TYPE
public final class DeterministicMath { sin, cos, atan2, sqrt, pow, exp, log, hypot, toRadians, toDegrees, wrapDegrees }
public final class DeterministicCollections {
    public static <K, V> Map<K, V> newMap(); public static <K, V> Map<K, V> linkedCopy(Map<? extends K, ? extends V>)
    public static <E> Set<E> newSet(); public static <E> Set<E> linkedCopy(Collection<? extends E>)
    public static <K extends Comparable<? super K>> List<K> sortedKeys(Map<K, ?>)
}
public final class DeterministicMathGuard {
    public static final String KDET001
    public record Violation(String rule, String className, String method, int bytecodeOffset, String call)
    public static List<Violation> scan(byte[] classBytes) throws IOException
    public static List<Violation> scanDirectory(Path classesRoot) throws IOException
    public static void requireClean(Path classesRoot) throws IOException   // IllegalStateException bei Verstößen
}
public final class AdaptiveTriggerProfile {
    public static AdaptiveTriggerProfile off() / feedback(int startZone, int force) / weapon(int start, int end, int force)
    public static AdaptiveTriggerProfile vibration(int startZone, int amplitude, int frequency)
    public static AdaptiveTriggerProfile slopeFeedback(int startZone, int endZone, int startForce, int endForce)
    public static AdaptiveTriggerProfile multiPosVibration(int frequency, int... amplitudes)
    public Mode mode(); public byte[] toBytes()                      // 11 Bytes, Byte 0 = Moduscode
    public static final class Controller { apply(Trigger, profile), active, parameterBytes, needsSend, markSent }
}
public final class FlickStickSolver { FlickStickSolver(); FlickStickSolver(double threshold, double flickSeconds)
    public double update(double stickX, double stickY, double deltaSeconds); flicking(); engaged(); reset() }
public final class GyroRwsScaler { GyroRwsScaler(double rws); GyroRwsScaler(slowRws, fastRws, slowThreshold, fastThreshold)
    public double sensitivityAt(double degPerSec); public double cameraDegrees(double degPerSec, double dt)
    public double[] cameraDegrees(double yawRate, double pitchRate, double dt) }
public final class ChordResolver { ChordResolver(); ChordResolver(long slopNanos)
    public ChordResolver addChord(String name, Collection<String> buttons, Policy policy)
    public List<Event> press(String button, long t); release(String button, long t); poll(long t) }
```
- `#2245`: Benchmark als best-of-N-Harness im Unit-Test; JMH-Nachweis seit P1-Welle 4 in `src/jmh/java` (`jmhBench`).
- `KDET001` ist eine Heuristik: Werte über Parameter/Methodengrenzen und Reflexion werden nicht verfolgt.

### P1-Welle 3 (Teil A): Eingabe-Pipeline (#2433, #2434, #2436, #2438, #2441, #2443)
```java
@Deterministic public final class MotionInputMatcher {
    public MotionInputMatcher(); public MotionInputMatcher(ToleranceProfile profile)
    public MotionInputMatcher register(MotionSpec spec); public void setProfile(ToleranceProfile); setFacingRight(boolean)
    public Optional<Match> record(int numpadDirection, String button, long timestampNanos)
    public Optional<Match> recordTransition(int dirA, int dirB, Collection<String> heldButtons, long timestampNanos)
    public Optional<Match> recordDirectionMask(int rawDirectionMask, Collection<String> heldButtons, long timestampNanos)
}
@Deterministic public final class SimultaneousOppositeCardinalFilter {
    public enum Mode { NEUTRAL, LAST_INPUT_PRIORITY, UP_PRIORITY, FIRST_INPUT_PRIORITY }
    public ResolvedInput filter(boolean left, boolean right, boolean down, boolean up)
    public ResolvedInput filterKeyboardWasd(InputManager); filterDpad(InputManager, int joystickId); filterHitbox(...)
}
@Deterministic public final class TouchGestureRecognizer {
    public List<GestureEvent> process(TouchFrame frame); public List<GestureEvent> poll(long timestampNanos)
}
@Deterministic public final class SwitchScanEngine {
    public void setGraph(FocusGraph graph)
    public ScanStepResult update(double dtSeconds, boolean primarySwitchPressed)
    public ScanStepResult update(double dtSeconds, boolean stepSwitchPressed, boolean selectSwitchPressed)
}
@Deterministic public final class PlayerSlotInputRouter {
    public enum PlayerId { P1, P2, P3, P4 }
    public List<PlayerId> pollLobbyJoin(InputManager input); public void update(InputManager input)
    public Optional<InputContext> context(PlayerId playerId); assign(PlayerId, DeviceSource); swapPlayers(PlayerId, PlayerId)
}
@Deterministic public final class MultiTriggerInputNode {
    public MultiTriggerInputNode bind(String context, String controlId, Binding binding); setActiveContext(String)
    public List<TriggerEvent> press(String controlId, long t); release(String controlId, long t); poll(long t)
}
```

### P1-Welle 3 (Teil B): Haptik, Latenz-Profiler, Dwell, Copilot & Gyro-Clutch (#2444, #2446, #2447, #2448, #2449)
```java
public final class HapticAudioBridge {
    public HapticAudioBridge(); HapticAudioBridge(int inputSampleRate, int packetFrames, float peakLimit, String bus)
    public synchronized List<HapticPcmFrame> feedBus(String busName, float[] mono, int off, int len, long tsNanos)
    public synchronized List<HapticPcmFrame> feedMono(...) / feedStereoInterleaved(...)
    public synchronized Optional<HapticPcmFrame> pollFrame(); public synchronized List<HapticPcmFrame> drainFrames()
}
public final class InputLatencyTracker {
    public InputLatencyTracker(); InputLatencyTracker(int windowCapacity[, LongSupplier nanoClock])
    public synchronized void beginPoll() / markTickStart() / markSimulationEnd() / markSwapBuffers()
    public synchronized void recordSample(long pollNs, long tickNs, long simEndNs, long swapNs)
    public synchronized LatencySnapshot snapshot(); public synchronized int[] histogramBuckets(double widthMs, int count)
}
public final class DwellClickController {
    public DwellClickController(); DwellClickController(double dwellSeconds, float stabilityRadiusPx, double cooldownSeconds)
    public Optional<PointerClick> update(float gazeX, float gazeY, double dtSeconds[, long tsNanos])
    public void setMode(DwellMode mode); public boolean isCooldownActive(); public void gazeLost(); public void reset()
}
public final class CopilotInputCombiner {
    public static CopilotInputCombiner twoGamepads(int slotA, int slotB) / keyboardAndGamepad(int slot)
    public MergedState combine(InputManager input); public MergedState applyToInputManager(InputManager in, InputManager out, int slot)
}
@Deterministic public final class GyroClutchController {
    public GyroClutchController(); GyroClutchController(double fadeOutSeconds, double fadeInSeconds)
    public GyroDelta update(double rawYawDeg, double rawPitchDeg, double dtSeconds, ClutchInput input)
    public GyroDelta updateRates(double yawDegPerSec, double pitchDegPerSec, double dtSeconds, ClutchInput input, GyroRwsScaler scaler)
}
```

### P1-Welle 4 (Teil A): Barrierefreiheit, Plugin-Sandbox, Mod-Patches, Property-Tests (#2451, #2839, #2840, #2848, #2850, #3228)
```java
public record AccessibilityTimingProfile(double factor) {             // 1.0..5.0
    public static final AccessibilityTimingProfile STANDARD
    public static AccessibilityTimingProfile global(); public static AccessibilityTimingProfile setGlobal(AccessibilityTimingProfile)
    public long actionBufferNanos(); public long coyoteNanos(); public long scaleQteWindowNanos(long scriptWindowNanos)
}
public final class JumpAssistTimer { JumpAssistTimer(); JumpAssistTimer(Supplier<AccessibilityTimingProfile>)
    public void pressJump(long nanos); public boolean update(long nanos, boolean grounded); public void reset() }
public final class PluginQuotaWatchdog implements AutoCloseable {     // DEFAULT_CPU_BUDGET_NANOS = 16 ms
    public PluginQuotaWatchdog(EngineLogger); PluginQuotaWatchdog(EngineLogger, long cpuBudgetNanos, long heapBudgetBytes)
    public TickReport tick(String pluginId, Runnable handler); public Status status(String pluginId)
    public boolean awaitWorkerTermination(String pluginId, long timeoutMillis); public void close()
}
public final class ModJsonPatchEngine {                               // PATCH_SUFFIX = ".vpatch.json"
    public static List<ModPatch> loadModPatches(Path modsRoot); public static Result apply(JsonElement base, String target, List<ModPatch>)
    public static JsonElement applyJsonPatch(JsonElement, JsonArray); applyMergePatch(JsonElement, JsonElement); get(JsonElement, String pointer)
}
public final class PluginIpcEventBus implements PluginEventBus {
    public PluginIpcEventBus(EngineLogger); int publish(Record); int subscribe(Object); int unsubscribe(Object); int listenerCount()
    public static Object encode(Object value); public static Object decode(Object wire, Class<?> target, Type genericType)
}
public final class PluginTrustPolicy {
    public PluginTrustPolicy(PackageSignatureVerifier official, PackageSignatureVerifier community)
    public PluginTrustPolicy require(PluginCapability, TrustLevel); public TrustLevel minimumLevel(PluginCapability)
    public Decision evaluate(Manifest, Path pluginDir); public Decision enforce(Manifest, Path pluginDir)  // PluginSecurityException
}
public final class PropertyCheck {
    public static <T> int forAll(long seed, int tries, Gen<T> gen, Predicate<? super T> property)  // PropertyFailure
    ints, longs, finiteDoubles, booleans, strings, listOf, mapOf, oneOf, nullable
}
```
- `#2839`: Java 21 kann Threads nicht hart beenden (`Thread.stop` → `UnsupportedOperationException`); eine Schleife, die
  das Unterbrechungsflag ignoriert, rechnet auf dem verwaisten Daemon-Worker weiter, blockiert aber weder Renderloop
  noch andere Plugins.
- `#2848`: Listener-Klasse und Ereignis-Record müssen öffentlich im (dem Host exportierten) Einstiegspaket liegen.
- `#3228`: eigener Generator-Kern statt `jqwik` (keine neue Abhängigkeit); kein strukturelles Shrinking.
- `#2245`/`#3649`: JMH-Benchmarks im Source-Set `src/jmh/java` (`./gradlew jmhBench`, JSON nach `build/reports/jmh/`).

### P1-Welle 4 (Teil B): 2D-Swept-Physik, Soak-Runner, Native-Leak-Detektor, Mod-Sandbox & PRNG-Replay (#3229, #3230, #3233, #3234, #3235, #3242)
```java
@Deterministic public final class SweptCollision2D {
    public static SeparationResult minimumTranslationVector(Rect2f a, Rect2f b)
    public static SweepResult sweepAabb(Rect2f moving, float dx, float dy, Rect2f target)
    public static PairResolution resolvePair(Body2D a, Body2D b, float dt)
}
public final class SoakTestRunner {
    public static SoakReport run(Config config, SoakWorkload workload)
    public static double[] linearRegression(double[] xs, double[] ys)
    public static SoakWorkload createDefaultSceneParticleWorkload(long seed)
}
public final class NativeResourceLeakDetector {
    public static NativeResourceLeakDetector global(); Scope beginScope(String); LeakReport endScope(Scope)
    public ByteBuffer allocByteBuffer(int, String); callocByteBuffer(int, int, String); free(Buffer)
    public void trackDirectBuffer(ByteBuffer, String); releaseDirectBuffer(Buffer); trackGlTexture(int, String); releaseGlTexture(int)
    public int glGenTexture(String); void glDeleteTexture(int); LeakReport snapshotAllLeaks(); LeakReport reportOnShutdown(EngineLogger)
}
public final class ModScriptSandbox {
    public List<Violation> scanBytecode(byte[] classBytes, Set<String> modInternalNames)
    public SandboxClassLoader createClassLoader(Map<String, byte[]> modClasses)
    public <T> T loadAndInstantiate(String binaryClassName, byte[] classBytes, Class<T> expectedType)
}
@Deterministic public final class DeterministicReplayHarness {
    public static ReplayArtifact recordRun(long seed, int ticks, DeterministicGameLoop.LiveInput script)
    public static ReplayArtifact replayRun(byte[] streamBytes, long[] frameNanosSchedule)
    public static boolean verifyBitIdentical(ReplayArtifact expected, ReplayArtifact actual)
}
```

### P1-Welle 5 (Teil A): Watchdog, Lock-Free-Ringpuffer, AssetJobScope, Slab-Allocator, JobHandle (#3249, #3433, #3434, #3439, #3440)
```java
public final class RuntimeWatchdog implements AutoCloseable {
    public static final long DEFAULT_HANG_THRESHOLD_NANOS = 5_000_000_000L;
    public RuntimeWatchdog(EngineLogger logger, Path dumpDirectory); RuntimeWatchdog(..., Consumer<DiagnosticDump> listener)
    public void registerThread(String role, Thread thread); void unregisterThread(String role)
    public void heartbeat(String role); void heartbeatCurrentThread()
    public void start(); boolean isRunning(); List<DiagnosticDump> pollOnce(); List<DiagnosticDump> recordedDumps(); void close()
}
public interface LockFreeRingBuffer<E> { boolean offer(E); E poll(); E peek(); int drain(Consumer<? super E>, int limit); int capacity(); int size(); boolean isEmpty() }
public final class SpscRingBuffer<E> implements LockFreeRingBuffer<E> { public SpscRingBuffer(int requestedCapacity) }
public final class MpscRingBuffer<E> implements LockFreeRingBuffer<E> { public MpscRingBuffer(int requestedCapacity); public E relaxedPoll() }
public final class AssetJobScope implements AutoCloseable {
    public static AssetJobScope open(String name[, ShutdownPolicy]); AssetJobScope openChildScope(String childName)
    public <T> Subtask<T> forkTexture/forkShader/forkScript/fork(..., AssetTask<T> task)
    public void cancel(); void shutdown(); boolean isCancelled(); AssetJobScope join(); joinUntil(Instant); void throwIfFailed(); void close()
    public int activeJobCount(); List<FrameLinearArena> trackedArenas(); int openArenaCount()
}
public final class NativeSlabAllocator implements AutoCloseable {         // 64 B .. 4 MiB, 249 Klassen
    public static NativeSlabAllocator ofConfined(); public static NativeSlabAllocator ofShared()
    public long alloc(int requestedBytes); void free(long handle); ByteBuffer slabBuffer(long); int byteOffset(long); ByteBuffer slice(long)
    public long liveRequestedBytes(); peakLiveRequestedBytes(); liveAllocatedBytes(); reservedBytes(); double internalOverheadRatio(); peakOverheadRatio(); totalOverheadRatio(); long trimEmptySlabs()
}
public final class JobHandle {
    public static JobHandle withCount(int); single(); completed(); submit(Executor, Runnable, JobHandle...); awaitAll(...)
    public void addDependency(); boolean signal(); boolean fail(Throwable); void onComplete([Executor,] Runnable); void await(); boolean await(long, TimeUnit)
    public boolean isDone(); int remainingDependencies(); Throwable failure()
}
```
- `#3434`: `StructuredTaskScope` ist in Java 21 Preview-API; `AssetJobScope` bildet die Semantik auf Virtual-Threads ab.

### P1-Welle 5 (Teil B): Affinität, Profiler, Memory-Budget, Netz-Tick, Desync, Server-Loop (#3444, #3446, #3449, #5039, #5044, #5045)
```java
public final class ThreadAffinity {                                    // DISABLE_PROPERTY = "kagayaki.affinity"
    public ThreadAffinity(); ThreadAffinity(OsFamily); public OsFamily platform()
    public Result pinCurrentThread(WorkerRole);                        // wirft nie; Status APPLIED_* oder Fallback
    public ThreadFactory threadFactory(WorkerRole, String namePrefix, Consumer<Result> onPinned)
}
public final class FrameProfiler implements AutoCloseable {            // DEFAULT_CAPACITY = 1 << 16 Events
    public FrameProfiler(); FrameProfiler(ClockMode, int capacity); public int registerMarker(String)
    public void beginFrame(); public int endFrame(); public void begin(int id); public void end(int id); Scope scope(int id)
    public int lastFrameEventCount(); lastFrameMarker(int); lastFrameIsEnd(int); lastFrameNanos(int); droppedEvents()
    public int exportLastFrameToJfr(); void setAutoJfrExport(boolean); int streamLastFrame(WritableByteChannel)
}
public final class MemoryBudgetGuard {                                 // DEBUG_PROPERTY = "kagayaki.debug"
    public MemoryBudgetGuard(long budget[, boolean debug]); public TrackedArena openArena(String name)
    public long usedBytes(); peakBytes(); int openArenaCount(); public LeakReport shutdown()
    TrackedArena: ByteBuffer allocate(int) /* BudgetExceededException */; long allocatedBytes(); void close()
}
public final class TickClock {
    public TickClock(double tickHz, double leadTicks[, double maxRateAdjust, double resyncThresholdTicks])
    public void onServerSample(long clientSendNanos, long clientReceiveNanos, double serverTickAtReply)
    public double advance(long nowNanos); public long consumeTicks(); public double estimatedServerTick(long)
    public double rateScale(); boolean synced(); int resyncCount()
}
public final class DesyncInspector {
    public static Optional<FieldDiff> firstDifference(Object local, Object remote)
    public static Optional<DesyncReport> inspect(Object local, WriteLog, Object remote, WriteLog)
    WriteLog(boolean captureStacks): record(String system, String path, long tick); Optional<WriteRecord> lastWriterOf(String)
}
public final class AuthoritativeGameLoop {
    public AuthoritativeGameLoop(Config, Simulation, SnapshotSink); public int connect(); void disconnect(int)
    public boolean submitInput(int client, long forTick, int buttons, float mx, float my)   // thread-sicher
    public void runTick(); public Stats run(long ticks); public void stop(); public long tick()
}
```
- `#3444`: macOS kennt kein hartes Pinning (Apple Silicon verwirft `THREAD_AFFINITY_POLICY`); QoS `USER_INTERACTIVE`
  lenkt auf P-Cores. Fremde Plattformpfade liefern auf dem Host `NATIVE_UNAVAILABLE` (Bibliothek nicht ladbar).
- `#3446`: Der `TICKER`-Modus lässt einen Kern spinnen, solange der Profiler offen ist; `nanoTime()` direkt kostet auf
  macOS/aarch64 ≈ 16 ns. Der Stream ist ein eigenes Rahmenformat, nicht das native Tracy-Protokoll. `FrameProfiler` ist
  im `test`-Task von der JaCoCo-Instrumentierung ausgenommen (Sonden verfälschen die Overhead-Messung).

### P1-Welle 6 (Teil A): Netz-Skripte, Multi-Instanz, Pfade, Safe Area, Energie, GPU-Formate (#5049, #5050, #5433, #5444, #5445, #5446)
```java
public final class NetScriptBindings {                                 // HOSTED_PREFIX = "HOSTED port=", DEFAULT_TIMEOUT = 20 s
    public static Script compile(String name, String source)           // NetScriptException(line) bei Syntax-/Typfehler
    public static void main(String[] args)                             // <skript.vjava> key=value… [--timeout=sek]
    Script: String name(); Map<String, ValueType> parameterTypes(); Map<String, List<ValueType>> rpcSignatures()
            RunResult run(Map<String, String> params, Options options)
    record Options(Duration timeout, Consumer<String> log, IntConsumer onHosted); static Options defaults()
    record RunResult(Map<String, Object> replicated, int playerId, boolean host, List<String> log)
}
public final class MultiClientLauncher implements AutoCloseable {     // LOBBY_RESOURCE, SERVER_SOURCE = "server"
    public MultiClientLauncher([Duration scriptTimeout]); SharedLogView logView()
    public SharedLogView launchLocalSession(int clientCount); SharedLogView launch(Path script, int clients, Map<String, String> extra)
    public List<Process> processes(); boolean awaitAll(Duration); void close()
    SharedLogView: append(String, String); addListener(Consumer<LogLine>); List<LogLine> lines(); List<String> linesFrom(String)
                   boolean await(Predicate<LogLine>, int count, Duration)
}
public final class PathCanon {                                         // CASE_COLLISION = "CASE_COLLISION"
    public static String canonical(String); String caseKey(String)
    public static List<CaseCollision> findCaseCollisions(Collection<String>); scan(VfsSource); scan(Path)
}
public final class SafeAreaProvider {                                  // IPHONE_15_PRO, PIXEL_8, DESKTOP_1080P
    public SafeAreaProvider(DeviceProfile[, float logicalW, float logicalH])
    public Rect2f viewportPx(); safeRectPx(); safeRectLogical(); toDevicePx(Rect2f); fit(Rect2f); boolean overlapsUnsafe(Rect2f)
}
public final class PowerState {                                        // BATTERY_FRAME_LIMIT = 30, LOW_CHARGE_PERCENT = 20
    public PowerState(int monitorHz, IntConsumer frameLimitSink, Consumer<EffectQuality> qualitySink)
    public void update(Snapshot); void poll(Probe); int frameLimit(); EffectQuality effectQuality(); Snapshot snapshot()
    public static Snapshot parsePmset(String batt, String settings); parseLinuxSysfs(Path); static Probe systemProbe()
}
public final class GpuFormatNegotiator {                               // LOG_CATEGORY = "GpuFormat"
    public GpuFormatNegotiator(EngineLogger logger)
    public Selection load(VfsSource archive, String basePath, Capabilities caps) throws IOException
    public static String unsupportedReason(TextureFormat, Capabilities); static List<TextureFormat> supportedChain(Capabilities)
    record Capabilities(Api, int major, int minor, Set<String> extensions); static Capabilities fromCurrentGlContext()
}
```
- `#5049`: `core` darf `parser` nicht nutzen; die Netz-Befehle haben daher einen eigenen, vJava-ähnlichen Zeilenparser
  (Einrückungsblöcke, `$`, `//`). RPCs laufen nur auf dem Host; Clients dürfen `@replicated` nicht direkt schreiben.
- `#5433`: Auf case-insensitiven Dateisystemen (macOS/Windows) können `Bg.png` und `bg.png` nicht gleichzeitig auf der
  Platte liegen; die Studio-Prüfung greift dort für Archive (`VfsSource`) und Pfadlisten, auf Linux auch für die Platte.

### P1-Welle 6 (Teil B): Portable Serialisierung, Aufgabenplaner, Streaming-Rückkanal, adaptive Bitrate (#5448, #5450, #6050, #6051)
```java
public final class PortableBinaryWriter {                              // MAGIC = "KPB1", FORMAT_VERSION = 1
    public PortableBinaryWriter(String schemaTag, int schemaVersion)
    writeU8/writeI8/writeBool/writeU16/writeI16/writeU32/writeI32/writeI64/writeF32/writeF64/writeString/writeBytes
    public int size(); byte[] toByteArray()                            // Header + Nutzlast + CRC-32
}
public final class PortableBinaryReader {                              // SaveCorruptionException bei Formatfehlern
    public PortableBinaryReader(byte[] data); int formatVersion(); int schemaVersion(); String schemaTag(); int remaining()
    readU8/readI8/readBool/readU16/readI16/readU32/readI32/readI64/readF32/readF64/readString/readBytes
}
public final class TaskScheduler implements AutoCloseable {           // DEFAULT_SLICE_BUDGET_NANOS = 4 ms
    public TaskScheduler(Mode, int workers[, long sliceBudgetNanos, LongSupplier clock]); static Mode detectMode(boolean sab, int cpus)
    public <T> CompletableFuture<T> submit(Callable<T>); CompletableFuture<Void> submitSliced(SlicedTask)
    public int runFrameSlice(); int pendingTasks(); long lastSliceNanos(); long maxSliceNanos(); void close()
}
public final class StreamControlBackchannel {                          // SCHEMA_TAG = "kag.ctl"
    ClientSender(DatagramSink out, int window, long retransmitNanos): offer(ControlEvent); poll(long now); onDatagram(byte[]); outstanding()
    HostReceiver(DatagramSink ackOut, Consumer<ControlEvent> deliver): onDatagram(byte[]); delivered(); duplicates()
}
public final class AdaptiveBitrateController {                         // DEFAULT_LADDER, LOSS_OVERUSE = 0.10
    public AdaptiveBitrateController(long initialBps, long minBps, long maxBps[, List<Rung> ladder])
    public Decision onFeedback(long nowNanos, Feedback); long bitrate(); Rung rung(); long smoothedRttNanos()
}
```
- `#5448`: Beleg x86_64 → ARM64 über eine x86_64-JVM unter Rosetta (`PortableBinaryWriterTest`, übersprungen ohne
  solche JVM); CI (Linux-x86_64) prüft das Golden-Abbild. WASM: `PortableBinaryWasmTest` (Source-Set
  `nativeIntegration`) übersetzt `PortableWasmProbe` + Writer/Reader mit TeaVM 0.17 (`WEBASSEMBLY_GC`) und lädt den
  x86_64-Spielstand unter Node.js (`--experimental-wasm-exnref`) byte-identisch.
- `#6048`/`#6049` liegen als Typen im Paket `de.swfdtf.core`, aber ausschließlich im Source-Set
  `src/nativeIntegration/java` (Task `./gradlew nativeIntegrationTest`, lokal, nicht in `check`, nicht im Fat-JAR).

**Native Integrationen** (Source-Set `nativeIntegration`, nicht im Runtime-JAR — daher keine API-Überschrift):

| Typ | Art | Zweck |
| :--- | :--- | :--- |
| `CloudStreamHost` (+ `FrameRenderer`, `AudioRenderer`, `Settings`) | `final class` / `@FunctionalInterface` / `record` | `#6048`: headless Bild- (I420) und Tonquelle (48 kHz PCM16, 10-ms-Blöcke) per `webrtc-java` (libwebrtc, `HeadlessAudioDeviceModule`) an einen Browser; Offer/Answer ohne Trickle-ICE. Beleg `CloudStreamHostTest` (Playwright/Chromium, Latenz-Balkencode). |
| `StreamClientInteropTest` | Test (`nativeIntegration`) | `#6094`: Web-Client gegen `CloudStreamHost` (Datenkanal `kag.ctl`, `onControl(Consumer<ControlEvent>)`) in Chromium, Firefox, WebKit; braucht vorher `webTest`. |
| `HardwareVideoEncoder` (+ `Backend`, `Codec`, `Config`, `EncodedPacket`) | `final class` / `enum` / `record` | `#6049`: FFmpeg (JavaCPP, LGPL-Build) `h264`/`hevc` über `videotoolbox`/`nvenc`/`vaapi`, NV12-Eingabe, Low-Delay; Beleg `HardwareVideoEncoderTest` (nur VideoToolbox real geprüft). |
| `PortableWasmProbe` | `final class` | `#5448`: TeaVM-WASM-Einstieg, lädt/schreibt den Referenz-Spielstand und gibt Hex-Abbilder aus. |

API (nur `src/nativeIntegration/java`):
- `CloudStreamHost(Settings, FrameRenderer, AudioRenderer)`: `createOffer()`, `acceptAnswer(String)`, `start()`, `close()`, `framesSent()`, `audioChunksSent()`, `connectionState()`, `settings()`.
- `HardwareVideoEncoder`: `static isAvailable(Backend, Codec)`, `static open(Config)`, `encode(byte[] nv12)`, `config()`, `close()`.

### P1-Welle 49: `VramTracker` (#1246)
```java
public final class VramTracker {                 // enum Kind { TEXTURE, BUFFER }
    public static VramTracker global(); public void allocate(Kind kind, int id, long bytes)
    public void release(Kind kind, int id); public long bytes(Kind kind)
}
```

### Kapitel 2, Paket core, Agent A11 (#1284, #1335, #1352, #1359)

```java
public final class ZoneCallTree {                // #1284: Call-Tree je Zone, Inklusiv-/Eigenzeit, p95/p99
    public ZoneCallTree(); public ZoneCallTree(LongSupplier clock)
    public void enter(String zone); public void exit(); public void reset()
    public List<NodeStats> snapshot(SortKey sortKey)   // record NodeStats(path, depth, count, inclusiveNanos, selfNanos, p95Nanos, p99Nanos)
}
public final class JavaBlockDryRunner {         // #1335: Java-Block mit Zeitlimit (Abbruch per Interrupt)
    public static Result run(Runnable block, Duration timeout) // Outcome { OK, EXCEPTION, TIMEOUT }
}
public final class ContentionSampler {          // #1352: blockierte Threads mit Lock-Besitzer und Stacktrace
    public ContentionSampler(); public ContentionSampler(ThreadMXBean bean)
    public List<Span> sample(int maxDepth)         // record Span(blockedThread, lockName, ownerThread, blockedMillis, stack)
}
public final class WatchHistory {               // #1359: Verlauf numerischer Watch-Werte, Min/Max, Sparkline
    public WatchHistory(int capacity); public boolean record(long step, Object value)
    public Optional<Double> min(); public Optional<Double> max(); public List<Point> points()
    public double[] sparkline(int columns); public Optional<Long> stepAtColumn(int column, int columns)
}
// Kapitel 8: Filter, Adapter, Prüfwerkzeuge
ScrollStepAccumulator.add(delta) -> Schritte;  ConnectSpikeGate.arm()/filter(x,y)   // 3 Frames verworfen
DancePadProfile(4|8).update(Set<Panel>);  StickSwap(mask).route(buttons,left,right) -> Routed(move,look)
GyroRollYawMix(mix).horizontal(yaw,roll);  TremorFilter.filter(degPerSec,dt)
RemoteStickPredictor.receive(tick,x,y)/predict(tick);  LockstepValidator.compare(a,b) -> Optional<Mismatch>
ProceduralHapticSynth(seed).sample(texture,t,gain,out[2]);  InputJitterSimulator.nextFrameSeconds()
RetroAdapterPreset.trigger(raw,click);  StrumFretMapper.strum(up,down,ms)/frets(..)/whammy/starPower
GazeScrollMenu.select(mode)/scrollDelta(gazeY,top,height,dt);  InputFuzzer(input,seed).run(ticks,system) -> Report
TwoFingerTapBack, SprintLatch, ZoomAnchor, DriftDetector, CalligraphyNib, CoinCredit, GazeAwayPause, PasteSanitizer,
RumbleBandGain, ShiftTapHint, QuickTurn, StickAcceleration, ChoiceArcLayout, TapCadenceCheck, BinaryScanner,
TwoStageTrigger, WheelMenuNavigator, OctagonGuide, GazeDensityGrid, MidiNoteMapper, OscAxisInput, StaminaTriggerLink
DwellClickController.setRestZone(rect)
```

### Kapitel 12 (#3253, #3256)
- `FrameTimePercentileTracker` (`#3253`): allokationsfreies HDR-Histogramm (0 ns bis ca. 34,36 s, `< 0,8 %` Fehler) für `P50`, `P95`, `P99` und `P99.9` (`Stats`, `TARGET_60FPS_FRAME_MS = 16.6`); in `EngineApplication` als Dienst registriert und in `stepOnce(...)` gemessen.
- `GcPauseBudgetRunner` (`#3256`): misst reale Stop-the-World-GC-Pausen (getrennt von nebenläufigen Zyklen) per JMX (`GarbageCollectionNotificationInfo`) und JFR (`jdk.GCPhasePause`, `jdk.SafepointBegin`) unter ZGC/G1GC (`runInChildJvm`, CLI und Gradle-Task `gcPauseBudgetTest`).
