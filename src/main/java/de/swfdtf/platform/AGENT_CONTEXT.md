# Package `de.swfdtf.platform` — AGENT_CONTEXT

## Zweck des Pakets
Plattform-Abstraktion für KAGAYAKI v2.x (P0-Welle 5, `#5422`, `#5425`): das Service-Provider-Interface
`PlatformServices` bündelt Dateisystem (`VirtualFileSystem` mit `res://`/`user://`/`cache://`), Fenster, Monotonuhr,
Threads, Zwischenablage, Render-Gerät, Fähigkeitsmatrix und Frame-Treiber. Getrennte Backends für Desktop, Web,
Android und iOS werden über `PlatformServicesRegistry` (inkl. `ServiceLoader`) registriert. `PlatformCapabilities`
wird beim Start über eine `Probe` abgefragt; `CapabilityFallbacks` leitet daraus ab, wie Engine-Systeme fehlende
Merkmale abschalten. Alle Backends sind headless Referenz-Implementierungen (reines Java, kein AWT, keine nativen
Abhängigkeiten); native Anbindungen (GLFW-Fenster, Browser-APIs, Android/iOS-SDK) implementieren dieselben
Schnittstellen. Das echte Desktop-Fenster verwaltet weiterhin `EngineApplication`/`WindowManager`.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`VirtualFileSystem`, `VfsSource`, `DirectoryVfsSource`, `InMemoryVfsSource`, `HttpVfsSource`, `VfsPlatformPaths`, `RenderDevice`, `RenderTargetFormat`, `Gl33RenderDevice`, `Gles3RenderDevice`, `WebGl2RenderDevice`, `FrameDriver`, `BlockingLoopFrameDriver`, `HostCallbackFrameDriver`, `EngineAPI`, `InputManager`)
- Externe Bibliotheken: keine (nur `java.base`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `ResumePoint` | `record` | Lesestand (Kapitel-ID, Zeilenindex, Titel, Zeitpunkt); `latest(...)`, `NEWEST_FIRST` (`#5574`–`#5577`). |
| `ResumeDeepLink` | `class` | Deep-Link `kagayaki://resume/<kapitel>?line=<n>`: `encode(point)`, `decode(uri)` (`#5574`, `#5576`, `#5577`). |
| `WindowsJumpList` | `class` | Drei neueste Spielstände als Sprungliste-Einträge; ohne Taskleisten-Anbindung (`#5574`, teilweise). |
| `HandoffActivity` | `record` | Handoff-Aktivität mit `userInfo()` aus Kapitel-ID und Zeilenindex; ohne `NSUserActivity`-Brücke (`#5575`, teilweise). |
| `ResumeWidgetModel` | `record` | Inhalt des Startbildschirm-Widgets mit Tipp-Link; ohne Android-Widget (`#5576`, teilweise). |
| `ResumeAppIntent` | `class` | Aktion „Kapitel fortsetzen“ über die SPI `Launcher`; ohne iOS-App-Intent (`#5577`, teilweise). |
| `ScreenshotShareRequest` | `class` | PNG-Anhang mit Signatur- und Namensprüfung, übergeben an `ShareSheet`; ohne natives Share-Sheet (`#5578`, teilweise). |
| `AutoModeWakeLock` | `class` | Wake-Lock im Auto-Modus über die SPI `WakeLockSink`; ohne `navigator.wakeLock` (`#5579`, teilweise). |
| `PlatformServices` | `interface` | SPI: `kind`, `fileSystem`, `window`, `clock`, `threads`, `clipboard`, `renderDevice`, `capabilities`, `newFrameDriver`, `close` (`#5422`). |
| `PlatformKind` | `enum` | Plattformfamilie (`DESKTOP`, `WEB`, `ANDROID`, `IOS`). |
| `AbstractPlatformServices` | `abstract class` | Gemeinsame Basis der Backends (hält die Dienste, `fixedProbe`, `probeWritable`, `probeMultithreading`). |
| `DesktopPlatformServices` | `final class` | Desktop-Backend: OS-Konventionsorte für `user://`/`cache://`, GL 3.3, Worker-Threads, `BlockingLoopFrameDriver` mit 60-Hz-Pacing. |
| `WebPlatformServices` | `final class` | Web-Backend: `res://` per HTTP-Fetch, `user://`/`cache://` im Speicher, WebGL 2, kooperative Threads, `requestAnimationFrame`-Treiber. |
| `AndroidPlatformServices` | `final class` | Android-Backend: APK-Assets, `files/`/`cache/`, GLES 3, kein Cursor, `Choreographer`-Treiber. |
| `IosPlatformServices` | `final class` | iOS-Backend: App-Bundle, `Library/Application Support`/`Library/Caches`, GLES 3 (ANGLE), kein Cursor, `CADisplayLink`-Treiber. |
| `PlatformServicesProvider` | `interface` | Provider eines Backends (`kind`, `create(Path sandboxRoot)`, Fabrik `of`), per `ServiceLoader` erweiterbar. |
| `PlatformServicesRegistry` | `final class` | Registry aller Provider (`withBuiltIns`, `register`, `providers`, `provider`, `create`, `detect`). |
| `PlatformWindow` | `interface` | Fenster-/Oberflächenmodell (Titel, Größe, `onResize`, Cursor-Sichtbarkeit). |
| `HeadlessPlatformWindow` | `final class` | Headless Referenz-Fenster. |
| `MonotonicClock` | `@FunctionalInterface` | Monotone Uhr in Nanosekunden (`system()`). |
| `PlatformThreads` | `interface` | Thread-Dienst (`submit`, `runPending`, `supportsBackgroundThreads`, `workerCount`). |
| `WorkerPlatformThreads` | `final class` | Fester Pool aus Daemon-Plattform-Threads. |
| `CooperativePlatformThreads` | `final class` | Thread-loser FIFO-Dienst, Ausführung in `runPending()` auf dem Haupt-Thread. |
| `PlatformClipboard` | `interface` | Text-Zwischenablage. |
| `InMemoryPlatformClipboard` | `final class` | Headless Referenz-Zwischenablage. |
| `PlatformCapabilities` | `record` | Unveränderliche Fähigkeitsmatrix (`multithreading`, `floatRenderTargets`, `writableStorage`, `cursor`, `maxTextureSize`), `probe`, `full`, `without`, `missingFeatures` (`#5425`). |
| `PlatformCapabilities.Feature` | `enum` | Einzeln abschaltbares Merkmal (`MULTITHREADING`, `FLOAT_RENDER_TARGETS`, `WRITABLE_STORAGE`, `CURSOR`, `LARGE_TEXTURES`). |
| `PlatformCapabilities.Probe` | `interface` | Beim Start einmalig beantwortete Abfrage. |
| `CapabilityFallbacks` | `final class` | Fallback-Entscheidungen: kooperative Threads, `RGBA8` statt `RGBA16F`, flüchtige Saves, Cursor aus, Mip-Skip für zu große Texturen (`#5425`). |
| `HidTransportService` | `interface` | HID-Transport-SPI (`enumerate`, `find`, `open`, `openHandleCount`, `liveNativeBytes`); vorgesehenes FFM-/hidapi-Backend, derzeit headless Referenz (`#2424`). |
| `HidDevice` | `interface` | Offenes HID-Handle: Input-/Output-/Feature-Reports, Report-Deskriptor, `close` (`#2424`). |
| `HidDeviceInfo` | `record` | Enumerierte Gerätebeschreibung (Pfad, VID/PID, Seriennummer, Usage-Page/Usage) (`#2424`). |
| `HidNativeArena` / `HidNativeArena.Segment` | `final class` | Arena-Semantik für nativen Report-Speicher (Direct-Buffer), gemeinsames Freigeben, Leck-Bilanz (`#2424`). |
| `HidReportDescriptor` / `HidReportDescriptor.Field` / `HidReportDescriptor.ReportType` | `record` / `record` / `enum` | Report-Deskriptor-Parser in reinem Java (Main/Global/Local, Push/Pop), Report-Längen, Feldextraktion (`#2424`). |
| `SimulatedHidTransportService` / `SimulatedHidTransportService.VirtualDevice` | `final class` | Headless Referenz-Transport mit simulierten Geräten, Report-Weg über `HidNativeArena` (`#2424`). |
| `PointerFrameStream` | `final class` | Unified Multi-Pointer-/Touch-Pipeline v2: Maus, bis 10 Finger, Stift, Trackpad-Gesten, eindeutige `pointerId`s, HiDPI- und Letterbox-Rückrechnung (`#2425`). |
| `PointerFrameStream.RawPointer` / `PointerFrameStream.PointerEvent` / `PointerFrameStream.GestureEvent` / `PointerFrameStream.PointerFrame` / `PointerFrameStream.Letterbox` | `record` | Roh-/Normalereignisse, Gesten, Frame, Abbildung (`#2425`). |
| `PointerFrameStream.PointerKind` / `PointerFrameStream.Phase` / `PointerFrameStream.Units` / `PointerFrameStream.GestureType` | `enum` | Geräteart, Lebenszyklus, Koordinateneinheit, Gestenart (`#2425`). |
| `GlfwPointerBridge` | `final class` | `InputManager.RawPointerListener`, der die GLFW-Mausereignisse in eine `PointerFrameStream` speist; von `EngineApplication` per Reflexion installiert (P0-Welle 9b, `#2427`). |
| `RenderBackendSelector` (+ `Backend`, `VulkanAvailability`, `VulkanProbe`, `Selection`) | `final class` / `enum` / `record` / `@FunctionalInterface` / `record` | P0-Welle 18 (`#4626`): Startflag `--renderer=gl\|vk`; `vk` prüft per `VulkanProbe` (Dateisuche nach `libvulkan.so.1`/`vulkan-1.dll`/`libvulkan.1.dylib`/`libMoltenVK.dylib` + Vulkan-1.3-Geräteprüfung) und fällt bei fehlendem Loader, fehlendem Gerät oder scheiternder Geräteerzeugung mit `EngineLogger`-Warnung (Kategorie `Renderer`) auf OpenGL 3.3 zurück; Geräte über Fabriken (keine Abhängigkeit auf `graphics`); `Selection.applyTo(PlatformCapabilities)`. |
| `StorefrontKind` | `enum` | P0-Welle 21 (`#2826`): `STEAM`, `GOG`, `EPIC`, `STANDALONE`. |
| `StorefrontService` (+ `OverlayStatus`, `WorkshopItem`) | `interface` / `enum` / `record` | P0-Welle 21 (`#2826`): plattformneutrale Store-Schnittstelle für Spiel-Code (Achievements, Cloud-Saves, User-ID, Overlay-Status, UGC-Workshop). |
| `StoreSdkBridge` | `interface` | P0-Welle 21 (`#2826`): SPI für native Store-Adapter (Steamworks, GOG Galaxy, Epic Online Services). |
| `StoreSdkException` | `final class` | P0-Welle 21 (`#2826`): Fehler eines Store-Adapters (Client nicht erreichbar) → Offline-Fallback. |
| `SdkStorefrontService` | `final class` | P0-Welle 21 (`#2826`): `StorefrontService` über `StoreSdkBridge` mit Achievement-ID-Zuordnung, automatischem Offline-Fallback und `syncPending()`. |
| `OfflineStorefrontService` | `final class` | P0-Welle 21 (`#2826`): DRM-freier Dienst (Standalone/Fallback), atomare Persistenz (`achievements.txt`, `cloud/*.sav`, `workshop/*.ugc`) oder rein im Speicher. |
| `SimulatedStoreSdkBridge` | `final class` | P0-Welle 21 (`#2826`): headless Referenz-Adapter für Steam/GOG/Epic mit Aufrufprotokoll und beendbarem Client. |
| `StorefrontServices` | `final class` | P0-Welle 21 (`#2826`): Startfabrik — erster initialisierbarer Adapter, sonst `OfflineStorefrontService`. |
| `DualSenseReportCodec` (+ `Output`, `Rumble`, `Trigger`, `Lightbar`) | `final class` | P1-Welle 14/15 (`#2428`): kodiert 48-Byte-USB-(`0x02`) und 78-Byte-Bluetooth-Output-Reports (`0x31`, CRC32-Trailer mit Seed `0xA2`) für Rumble, Trigger, Lightbar, Player-LEDs. |
| `SteamInputNative` (+ `DigitalActionData`, `AnalogActionData`, `MotionData`) | `interface` / `record` | P1-Welle 14/15 (`#2435`): Teilmenge von `ISteamInput` in Java-Typen. |
| `FfmSteamInputNative` | `final class` | P1-Welle 14/15 (`#2435`): bindet `SteamAPI_ISteamInput_*` dynamisch über FFM (`loadDefault`, `load(Function)`); leer, wenn keine Bibliothek ladbar. |
| `SteamInputBridge` (+ `Backend`) | `final class` | P1-Welle 14/15 (`#2435`): Steam-Input-Dienst mit Handle-Cache und sauberem Fallback `GLFW_HID_FALLBACK` (`fallbackHid()`). |
| `ForeignFunctions` | `final class` (paketintern) | P1-Welle 14/15: rein reflektive `java.lang.foreign`-Anbindung (Java 21, kein `--enable-preview`). |
| `GazeProvider` (+ `Kind`) / `SimulatedGazeProvider` | `interface` / `final class` | P1-Welle 14/15 (`#2439`): Blick-SPI (Tobii, OpenXR, Webcam) und headless Referenz-Provider. |
| `GazeSample` / `OneEuroFilter` / `GazeSmoother` (+ `Config`) | `record` / `final class` | P1-Welle 14/15 (`#2439`): Messpunkt, One-Euro-Filter, Glättung mit Sakkadenerkennung (Fixationsjitter, Sakkadenlatenz). |
| `GazeTrackingService` | `final class` | P1-Welle 14/15 (`#2439`): wählt den besten verfügbaren `GazeProvider`, glättet, Failover. |
| `ForceFeedbackEffect` (+ `Envelope`, `ConstantForce`, `Spring`, `Damper`, `PeriodicSine`, `Ramp`) | `sealed interface` / `record` | P1-Welle 15b/16 (`#2440`): Force-Feedback-Effekte; `force(t, pos, vel)` wendet die Hüllkurve (Attack, Sustain, Fade) an und klammert sicher auf `[-1.0, 1.0]` (NaN → 0). |
| `ForceFeedbackBackend` / `SimulatedForceFeedbackBackend` | `interface` / `final class` | P1-Welle 15b/16 (`#2440`): SPI für DirectInput/evdev/macOS-FF; headless Referenz mit `disconnect()` und Handle-Buchführung. |
| `ForceFeedbackDriver` | `final class` | P1-Welle 15b/16 (`#2440`): `play`/`stop`/`advance`/`onDeviceDisconnected`; summiert und klammert Kräfte, gibt Handles bei Effektende und Device-Disconnect frei. |
| `HidDescriptorAst` (+ `Node`, `Collection`, `Field`, `Usage`, `Axis`, `Button`, `ReportType`) | `final class` / `record` | P1-Welle 15b/16 (`#2450`): Syntaxbaum binärer HID-Report-Deskriptoren (Usage Pages `0x01`/`0x02`/`0x09`, Logical/Physical Min/Max, Unit, Push/Pop, Delimiter); `axes()`/`buttons()` mit Bit-Offsets, `readAxis`/`readButton`. |
| `FfmLibrary` | `final class` (paketintern) | P1-Welle 15b/16 (`#2835`, `#2836`): Bibliothekssuche, Symbolbindung und Speicherhilfen der FFM-Store-Adapter. |
| `SteamStorefrontProvider` (+ `CloudQuota`) | `final class` | P1-Welle 15b/16 (`#2835`): `StoreSdkBridge` über `steam_api64` (FFM): Achievements, Stats, Cloud + Quote, `pump()` = `SteamAPI_RunCallbacks()`, Overlay-Callback via `CCallbackBase`-vtable. |
| `GalaxyStorefrontProvider` | `final class` | P1-Welle 15b/16 (`#2836`): `StoreSdkBridge` über `Galaxy64.dll`/`libGalaxy64.so` (C-Flat-Schicht `GalaxyFlat_*`); ohne Bibliothek `initialize() == false` → Offline-Fallback. |
| `EosNative` / `EosStorefrontProvider` | `interface` / `final class` | P1-Welle 15b/16 (`#2837`): EOS-Adapter über Interface-Handles (`EOS_HAchievements`, `EOS_HPlayerDataStorage`) mit Cloud-Lock je Slot; Native-Layer austauschbar (Mock-Handles). |
| `ItchChannel` / `ItchManifest` / `ItchPushAdapter` (+ `ButlerClient`, `ButlerResult`) | `record` / `final class` | P1-Welle 15b/16 (`#2838`): Channel (`win-x64`, `osx-universal`, `linux-x64`, …) aus dem Build-Ziel, `.itch.toml` erzeugen/validieren, `butler validate`/`push` mit `--dry-run`. |
| `MoltenVkLoader` (+ `PortabilityReport`, `SmokeResult`, `MoltenVkException`) | `final class` / `record` / `record` / `final class` | P1-Welle 15b/16 (`#4630`): lädt `libMoltenVK.dylib` per FFM, erzeugt die Instanz mit `VK_KHR_portability_enumeration`, merkt `VK_KHR_portability_subset` vor, meldet fehlende Subset-Merkmale per `PortabilityReport` an den Renderer, `smokeRender` (Clear + Readback), `probe` für `RenderBackendSelector`. |
| `NativeLoader` (+ `Source`, `ClasspathSource`, `Entry`, `Result`, `LibraryLoader`) / `NativeIntegrityException` | `final class` / `RuntimeException` | P1-Welle 15b/16 (`#5428`): entpackt Natives in `<Cache>/<Version>/<Plattform>/`, SHA-256-Prüfung vor dem Laden, Zweitstart ohne Entpacken, `NativeIntegrityException` bei Manipulation. |
| `MacOsMainThreadRelauncher` (+ `Context`, `ProcessStarter`) | `final class` | P1-Welle 15b/16 (`#5429`): erkennt fehlendes `-XstartOnFirstThread` und startet die JVM per `ProcessBuilder` mit identischen Argumenten neu (von `Main`/`StandaloneMain` aufgerufen); `--smoke-test` startet neu (echtes GLFW-Fenster), nur `--headless`/`--benchmark-suite` nicht. |
| `DisplayScaleTracker` (+ `State`, `Listener`) | `final class` | P1-Welle 15b/16 (`#5430`): Content-Scale-Callback je Monitor, `beginFrame()` stellt Framebuffer, UI-Skalierung und Glyphen-Raster innerhalb eines Frames um. |
| `GlfwPlatformSelector` (+ `Backend`, `Selection`, `WaylandProbe`) / `WaylandRegistryProbe` | `final class` / `final class` | P1-Welle 15b/16 (`#5431`): Wayland bevorzugt, Protokollprüfung über Wire-Protokoll, Rückfall XWayland/X11, eindeutige Logzeile, GLFW-`GLFW_PLATFORM`-Hint; `configureForCurrentProcess()` setzt ihn unter Linux vor `glfwInit` (von `Main`/`StandaloneMain` aufgerufen). |
| `WindowsLongPath` | `final class` | P1-Welle 15b/16 (`#5432`): `\\?\`-Präfix ab 260 Zeichen (UNC, Normalisierung), Unicode-sicher; `Main.withLongPathSupport` wendet `forIo` auf das Projektverzeichnis an. |
| `UserDirs` | `record` | P1-Welle 16b/17 (`#5434`): `resolve(os, home, env, appId)`/`current` → `dataDir`/`configDir`/`cacheDir`/`stateDir`/`saveDir()` nach XDG (relative Werte ignoriert), `%APPDATA%`/`%LOCALAPPDATA%`, `~/Library/...`. |
| `SystemLocaleProbe` | `final class` | P1-Welle 16b/17 (`#5449`): Quellen `desktop(env, Locale)` (POSIX), `browser(navigator.languages)`, `android(LocaleList)`; `select(Set)`/`match(List, Set)` mappt `de-AT` → `de` (exakt vor Sprache vor leer). |
| `DisplayBackend` (+ `Monitor`, `VideoMode`) / `GlfwDisplayBackend` | `interface` / `final class` | P1-Welle 16b/17 (`#5451`): Fensteroperationen für Moduswechsel; GLFW-Adapter nutzt `glfwSetWindowMonitor` am selben Fenster (Kontext bleibt). |
| `DisplayModeController` (+ `Mode`) | `final class` | P1-Welle 16b/17 (`#5451`): `setWindowed`/`setBorderless`/`setExclusive` mit Monitor-/Videomodus-Validierung, Fenstergeometrie-Merker, Kontext-Verlust-Prüfung, Abstufung ohne OS-Auflösungswechsel. |
| `IndexedDbBackend` (+ `Transaction`, `StorageEstimate`) / `InMemoryIndexedDbBackend` / `QuotaExceededException` | `interface` / `final class` / `IOException` | P1-Welle 16b/17 (`#5438`): transaktionale Key-Value-SPI nach IndexedDB-Vorbild, Referenz im Speicher mit Quota. |
| `IndexedDbSaveStore` (+ `Result`) | `final class` | P1-Welle 16b/17 (`#5438`): Spielstände/Einstellungen in Stores `saves`/`settings`, eine Transaktion je Schreibvorgang, Quota-Früherkennung (`QUOTA_EXCEEDED`, `SAVED_LOW_SPACE`) mit Spielmeldung. |
| `CanvasSizeSync` (+ `BufferSize`) | `final class` | Welle K-8 (`#5464`): Canvas-Puffer = `round(css × dpr)`, Seitenverhältnis-Fehler; Browser-Adapter fehlt |
| `AudioUnlockGate` (+ `AudioContextHandle`) | `final class` | Welle K-8 (`#5465`): „Zum Starten klicken“-Schranke, wartende Audio-Starts laufen nach erster Geste |
| `ChapterStreamLoader` (+ `Source`) | `final class` / `@FunctionalInterface` | `#5520`: hält nur aktuelles und nächstes Kapitel, Prefetch Datei für Datei; Browser-Quelle in `src/web` (`web.stream`). |
| `PrecacheManifest` (+ `Entry`) | `final class` | Welle K-8 (`#5466`): Precache-Manifest (SHA-256, Kapitelgruppen) und `sw.js`-Generator |
| `WasmHeapMonitor` (+ `EvictableCache`, `Report`) | `final class` | Welle K-8 (`#5468`): Hoch-/Niedrigwasser-Räumung von Caches mit Meldung |
| `HostOs` | `enum` | Welle K-7B: Betriebssystemfamilie (`MACOS`, `WINDOWS`, `LINUX`, `OTHER`) aus `os.name` für die Desktop-Integrationen. |
| `DarkTitleBar` (+ `DwmAttributeSetter`) | `final class` | Welle K-7B (`#5456`): dunkle Titelleiste nur unter Windows mit gültigem Handle über `DWMWA_USE_IMMERSIVE_DARK_MODE` (20); native DWM-Bindung fehlt. |
| `TaskbarProgress` (+ `ProgressSink`) | `final class` | Welle K-7B (`#5457`): monotoner, geklammerter Fortschritt mit `begin`/`update`/`finish`/`fail`; native Taskleisten-/Dock-Senke fehlt. |
| `DesktopNotifier` (+ `CommandRunner`) | `final class` | Welle K-7B (`#5458`): Befehle `osascript` (macOS, Argumente statt Skripttext) und `notify-send` (Linux); Windows-Toast fehlt, keine Verdrahtung in den Build. |
| `ScreenSaverInhibitor` (+ `Hold`, `ProcessStarter`) | `final class` | Welle K-7B (`#5459`): referenzgezählter `caffeinate -d -i -w <pid>` unter macOS; Linux/Windows ohne Umsetzung, keine Verdrahtung in Auto-Modus/Video. |
| `WindowPlacement` | `record` | Welle K-7B (`#5460`): gespeicherte Position, Größe und Monitor eines Fensters. |
| `WindowPlacementStore` | `final class` | Welle K-7B (`#5460`): JSON-Speicher (Gson), `resolve` klemmt auf den Monitor bzw. zentriert auf dem Hauptmonitor; keine Verdrahtung in `WindowManager`. |
| `BrowserFullscreenBinder` | `final class` | Welle K-7B (`#5463`): Browser-Vollbild und Pointer-Lock nur mit Nutzergeste, ESC über `onFullscreenChanged` zurück in den Fenstermodus; kein Web-Build vorhanden. |
| `ScopedSaveStore` / `AndroidBackupRules` | `final class` | Welle K-8 (`#5471`): Spielstände in `files/saves`, atomar, SAF-ZIP-Export; Backup-/Extraktionsregeln-XML |
| `ImmersiveCutoutLayout` (+ `Insets`, `Rect`, `BarsHider`) | `final class` | Welle K-8 (`#5472`): Vollbild-Renderfläche, sichere Textfläche ohne Cutout/Leisten, Wieder-Ausblenden |
| `ResumableRangeDownloader` (+ `Result`) | `final class` | P1-Welle 50 B (`#2844`): HEAD + `Range`-Chunks à 256 KiB, Chunk-Hash-Log, Fortsetzung am letzten verifizierten Chunk, atomares Ziel. |
| `RangeFetcher` (+ `Part`) / `HttpRangeFetcher` / `RangeVpakSource` | `interface` / `final class` / `final class` | P1-Welle 16b/17 (`#5439`): `VfsSource` über entferntes `.vpak` (Format 1) per Range-Requests (Header + Verzeichnis, Einträge on demand, CRC-geprüft), `bytesTransferred()`/`requestCount()`. |
| `EmergencySaveHook` (+ `Encoder`, `Outcome`, `Result`) | `final class` | Welle K-8 (`#5476`): Notsicherung beim Hintergrundwechsel, synchron Temp-Datei, `force(true)`, `ATOMIC_MOVE`; Budget-Überschreitung oder Fehler lassen den alten Stand unverändert. |
| `LowMemoryResponder` (+ `Level`, `Category`, `ReclaimableCache`, `Report`) | `final class` | Welle K-8 (`#5478`): gestaffelte Räumung von Textur-, Audio- und Skript-Caches; `fromAndroidTrimLevel` mappt explizit, `fromIosMemoryWarning` liefert `LOW`. |
| `ThermalGovernor` (+ `Level`, `Decision`) | `final class` | Welle K-8 (`#5473`): Headroom/`thermalState` auf eine Stufe, Hysterese, Auflösung vor Bildrate; NaN-Headroom zählt als unbekannt. |
| `SceneFrameRatePolicy` (+ `Scene`, `FrameRateRange`) | `final class` | Welle K-8 (`#5474`, `#5477`): Bildrate je Szene; Android `androidRateHz`, iOS `iosRange` (`preferredFrameRateRange`), jeweils an Gerätefähigkeiten geklemmt. |
| `FrameRateRequester` (+ `Sink`) | `final class` | Welle K-8 (`#5474`, `#5477`): gibt Bildratenvorgaben nur bei Änderung an das Backend weiter. |
| `ArmBoardProfile` (+ `Quality`) | `final class` / `record` | Welle K-17B (`#5533`, teilweise): Qualitätswahl für `linux-arm64` aus GL-Version (GLES 3.1 → 60 Hz, sonst 30 Hz); Messung auf Raspberry Pi 5 offen. |
| `SteamDeckSelfTest` (+ `Measurements`, `CriterionResult`, `Report`) | `final class` / `record` | Welle K-23B (`#5568`, teilweise): bewertet gemessene Werte je Kriterium (Auflösung, Textgröße, Vollbild, Standardsteuerung) gegen `STEAM_DECK` und erzeugt Bestanden/Nicht-bestanden-Bericht; Messung am echten Deck offen, nicht verdrahtet. |
| `GlesLegacyPath` | `record` | Welle K-23B (`#5564`, teilweise): Notfallpfad für OpenGL ES 2.x ohne Instancing, UBOs und Effekte (`select(rendererVersion)`); Referenzszene auf GLES-2-Gerät offen. |
| `SystemTrayController` (+ `Backend`, `QuickMenuItem`) | `final class` / `interface` / `record` | Welle K-23B (`#5573`, teilweise): Tray-Zustand, Minimieren/Wiederherstellen und Schnellmenü über ein `Backend`; kein natives Backend für Windows/Linux/macOS. |
| `RiscvLaunchProfile` | `final class` | Welle K-17B (`#5534`, teilweise): `linux-riscv64` setzt `LIBGL_ALWAYS_SOFTWARE=1`; `NativeLoader.platformId` erkennt `riscv64` jetzt korrekt. QEMU-Smoke-Test offen. |
| `MacGameModeInfo` | `final class` | Welle K-17B (`#5536`, teilweise): Info.plist-Eintrag `LSApplicationCategoryType` = `public.app-category.games`, übernommen von `tools.UniversalMacBundler`; Game-Mode-Aktivierung auf macOS 14+ offen. |
| `HdrOutputPath` (+ `Mode`) | `final class` / `enum` | Welle K-17B (`#5537`, teilweise): Modus scRGB (Windows) / EDR (macOS) / SDR, Headroom = Spitzennits/SDR-Weiß, Klemmung der Ausgabewerte; Monitormessung offen. |
| `VrrFrameLimit` (+ `Sync`) | `final class` / `enum` | Welle K-17B (`#5538`, teilweise): Bildratengrenze 3 Hz unter Maximalrate bei adaptiven Displays; automatische VRR-Erkennung fehlt. |
| `AudioSessionPolicy` (+ `Category`) | `final class` | Welle K-8 (`#5475`): `audio_session` (`ambient`/`playback`, Standard `playback`) aus den wirksamen Plattformwerten; `musicAudible` mit iOS-Stummschalter-Regel. |
| `DeviceProfile` / `DeviceProfileSelector` (+ `Dmi`) / `DeviceProfileLoader` (+ `Loaded`) | `record` / `final class` / `final class` | Welle K-7 (`#5452`): Steam-Deck-Erkennung (`SteamDeck=1`, DMI `Valve`/`Jupiter`/`Galileo`, Gamescope mit Steam-Signal) und automatisches Laden des Profils `steamdeck` (1280×800, Schrift 1,25, 40-Hz-Option); Projektabschnitt überschreibt die Profilwerte, `main` gibt den Profilnamen aus. |
| `FileDialog` / `FileDialogFilter` / `FileDialogs` (+ `Sandbox`) | `interface` / `record` / `final class` | Welle K-7 (`#5453`, `#5454`): Öffnen-/Speichern-/Ordner-Dialog, Filter `*.endung` (`VJAVA`), Auswahl Portal (Flatpak/Snap) oder Betriebssystem-Dialog. |
| `NativeFileDialog` (+ `Os`, `Runner`, `ProcessResult`) | `final class` | Welle K-7 (`#5454`): native Dialoge ohne Bibliothek über `osascript` (macOS), `powershell` + Windows Forms (Windows), `zenity`/`kdialog` (Linux) mit Dateifilter. |
| `PortalFileDialog` | `final class` | Welle K-7 (`#5453`): `org.freedesktop.portal.FileChooser` (`OpenFile`/`SaveFile`, Ordner über `directory`) per D-Bus mit `Response`-Signal. |
| `DBusClient` / `DBusCodec` (+ `Variant`, `Message`) | `final class` (paketintern) | Welle K-7 (`#5453`): D-Bus in reinem Java (Unix-Socket, `EXTERNAL`-Anmeldung, `Hello`, Aufrufe, Signale; Typen `y b u s o g v a ( ) {}`). |
| `QuitCoordinator` (+ `Answer`, `UnsavedChanges`, `Prompt`) | `final class` | Welle K-7 (`#5455`): geordnetes Beenden; bei ungespeicherten Änderungen erscheint der Speichern-Dialog (Speichern, Verwerfen, Abbrechen) statt sofortigem Ende; wiederholte Anfragen bei offenem Dialog werden ignoriert. |
| `MacMenuBar` (+ `Item`) | `final class` | Welle K-7 (`#5455`): Über-, Einstellungen- (Cmd+Komma) und Beenden-Eintrag (Cmd+Q) mit Aktionen und Tastenverteilung; zusätzliche native Menüeinträge (Objective-C) sind nicht enthalten, GLFW legt Über und Beenden selbst an. |
| `ConsolePlatformBridge` | `interface` | Welle K-9 (`#5491`): NDA-freie Konsolen-Brücke für Benutzer, Speicher, Suspend und Systemdialoge. |
| `DesktopConsolePlatformBridge` | `final class` | Welle K-9 (`#5491`): Desktop-Referenz; Suspend immer erlaubt, Dialoge headless mit fester Antwort. |
| `SimulatedConsolePlatformBridge` | `final class` | Welle K-9 (`#5491`): Mock-Konsole mit Dialogprotokoll und schaltbarer Suspend-Erlaubnis. |
| `GdkBridge` (+ `SuspendableState`) | `final class` | Welle K-16 (`#5523`, teilweise): Xbox-GDK-Brücke über `ConsolePlatformBridge`; Suspend sichert den Spielzustand, `resume()` stellt ihn vollständig wieder her. Keine nativen GDK-Aufrufe; Beleg nur über Simulator. |
| `GdkServices` | `interface` | Welle K-16 (`#5523`): Dienste der GDK-Laufzeit (Nutzer-ID, Suspend-Erlaubnis, Dialog); native Anbindung unter Windows mit GDK fehlt. |
| `HandheldPerformanceProfile` | `enum` | Welle K-9 (`#5492`): Profile Akku, Ausgewogen, Leistung mit Bildrate, Renderskalierung und Effektstufe; keine Leistungsmessung. |
| `CertificationEvent` | `enum` | Welle K-9 (`#5493`): Pflichtereignisse Nutzerwechsel, Speicherhinweis, Netzwerkverlust, Systemmenü-Pause. |
| `CertificationHooks` | `final class` | Welle K-9 (`#5493`): Handler je Ereignis, `fire(event)`, `uncovered()` für die Checkliste. |
| `ConsoleShimSpecification` (+ `Hook`) | `final class` / `record` | Welle K-30 (`#5615`): Entwurf der offenen Konsolen-Shim-Schnittstelle; `draft()` ordnet jedem `CertificationEvent` einen Callback und eine Engine-Reaktion zu, `uncoveredEvents()` ist leer. Generisch, ohne proprietäre SDK-Details. |
| `PlatformModuleDescriptor` | `record` | Welle K-30 (`#5614`): Deskriptor eines Plattform-Plugins (`id`, `name`, `version`, `kinds`); `parse(text)` im Format `schlüssel=wert`. |
| `PlatformModuleRegistry` (+ `Result`) | `final class` / `record` | Welle K-30 (`#5614`): lokale Verzeichnis-Registry; `load(id)` prüft die Ed25519-Signatur der `.pmod`-Datei vor dem Parsen, `sign(content, key)` für den Herausgeber. Netz-Registry fehlt. |
| `HandheldReferenceSpecification` (+ `Soc`, `Display`, `Memory`, `GraphicsApi`) | `record` / `enum` | Welle K-30 (`#5611`): Modell der offenen Handheld-Referenz für SoC, Display und Speicher; `draft()` liefert den Vorschlag, ungültige Werte werden abgelehnt. Kein veröffentlichtes Dokument. |
| `PlatformUserService` (+ `PlatformUser`) | `final class` | Welle K-9 (`#5494`): angemeldete Konten, `switchTo(id)` lädt die Spielstandsliste neu; Speicherbereich `user://accounts/<hex>/`. |
| `AchievementRemote` | `interface` | Welle K-9 (`#5495`): SPI eines entfernten Erfolgsdienstes (Steam, Game Center, Google Play Games). |
| `SimulatedAchievementRemote` | `final class` | Welle K-9 (`#5495`): Mock-Erfolgsdienst mit Meldezähler und Erreichbarkeit. |
| `PlatformAchievementService` | `final class` | Welle K-9 (`#5495`): Offline-Warteschlange in `user://`, idempotenter Abgleich, Meldung genau einmal. |
| `SaveVersion` | `record` | Welle K-9 (`#5496`): Spielstand mit Vorschaubild und Zeitstempel; `revision()` als SHA-256. |
| `CloudSaveBackend` | `interface` | Welle K-9 (`#5496`): Cloud-Speicher-SPI (Steam Cloud, iCloud, Google Drive). |
| `SimulatedCloudSaveBackend` | `final class` | Welle K-9 (`#5496`): Mock-Cloud mit Schreibzähler. |
| `CloudSaveProvider` | `final class` | Welle K-9 (`#5496`): Abgleich pro Steckplatz; bei divergierenden Ständen Nutzerdialog mit beiden Vorschaubildern, bis dahin keine Überschreibung. |
| `PlatformOverlayWatcher` | `final class` | `attachSteam(app, steam)`, `poll()`: meldet Steam-Overlay-Wechsel an `GameHost.setPlatformOverlayOpen`; System-Overlays ohne Ereignis (`#5497`). |
| `SystemFontLocator` | `final class` | `core.SystemGlyphSource` über Systemschriften mit cmap- und Umrissprüfung (`forOs`, `install`, `fontFor`); keine Bitmap-Farb-Emojis (`#5503`). |
| `GlfwPlatformClipboard` | `final class` | Echte System-Zwischenablage über GLFW, nur Haupt-Thread (`#5504`). |
| `ClipboardService` | `final class` | `copy`/`paste` als `CompletableFuture`; kein Web-/Android-Backend (`#5504`). |
| `UrlLauncher` / `UrlLauncher.CommandStarter` | `final class` / `@FunctionalInterface` | `open(url)` mit Schema-Whitelist `https`; `open`/`xdg-open`/`rundll32` (`#5505`). `validate(url)` ist öffentlich und wird vom Web-Build (`WebUrlOpener`) genutzt. |
| `SystemThemeProbe` / `SystemThemeProbe.Appearance` | `final class` / `enum` | `read`, `start`, `refresh`, `pollChange`; das Studio folgt OS-Wechseln (`#5506`). |
| `PlatformLogDirectory` | `final class` | Log-Konventionsordner je OS (`resolve`, `current`) (`#5507`). |
| `RotatingLogFile` | `final class` | `EngineLogger`-Listener, höchstens 5 Dateien, Größenrotation (`#5507`). |
| `RemotePlayDetector` | `final class` | Welle K-18 (`#5553`): Streaming-Sitzung aus Umgebungsvariablen; Profil `DeviceProfile.REMOTE`, `apply(api, env)` registriert `DeviceTextScale`. |
| `WineRuntime` | `final class` | Welle K-18 (`#5554`): Wine/Proton-Erkennung; `DarkTitleBar`/`TaskbarProgress` rufen dann nichts Natives auf. Nicht unter Wine geprüft. |
| `GamescopeSession` | `record` | Welle K-18 (`#5555`): unter Gamescope VSync statt Software-Limit (`StandaloneMain`); HDR nur gelesen. |
| `WebHostBridge` (+ `Transport`) | `final class` | Welle K-18 (`#5556`): `postMessage`-Protokoll mit Ursprungsliste; Browser-Transport in `src/web` fehlt. |
| `IframeSandboxMode` | `record` | Welle K-18 (`#5557`): In-Memory-Spielstände und Fensterfüllung mit Hinweisen; Browser-Anbindung in `src/web` fehlt. |
| `DesktopIntegrations` | `final class` | `install(app)`: Verdrahtung von `#5497`, `#5503`, `#5507` für `Main`/`StandaloneMain`. |
| `GpuDriverBlocklist` | `final class` | Welle K-17 (`#5527`): Sperrliste fehlerhafter Treiber; erzwingt GLES statt Vulkan mit Logeintrag. Voll belegt über Mock-Erkennung. |
| `PerformanceHintReporter` | `final class` | Welle K-17 (`#5528`): meldet Ziel- und Ist-Frametime an `PerformanceHintSink`; ADPF-Sitzung und Android-Messung fehlen (teilweise). |
| `FoldPostureListener` | `final class` | Welle K-17 (`#5529`): Scharnierzustand zu Haltung (`FLAT`/`TABLETOP`/`BOOK`); Textbox im Tabletop unten. Emulator fehlt (teilweise). |
| `WindowAspectFit` | `final class` | Welle K-17 (`#5530`): verzerrungsfreie, zentrierte Einpassung für iPad-Fenster; Stage-Manager-Messung fehlt (teilweise). |
| `FramePacingJitter` | `final class` | Welle K-17 (`#5531`): Frame-Abstands-Jitter in ms ohne Metal-Anbindung; `CAMetalDisplayLink` und Messlauf fehlen (teilweise). |
| `ChromeOsWindowPolicy` | `final class` | Welle K-17 (`#5532`): ChromeOS über `CHROMEOS_RELEASE_NAME` erkennen, freies Fenster; Android-Runtime und Emulator fehlen (teilweise). |
| `SoftwareRendererNotice` | `final class` | Welle K-24 (`#5588`): erkennt llvmpipe/SwiftShader/WARP, Hinweis einmalig über Markerdatei; Dialog-Verdrahtung im Engine-Start und echter llvmpipe-Start fehlen (teilweise). |
| `QuirkRegistry` (+ `Quirk`) | `final class` | Welle K-24 (`#5594`): Geräte-Umgehungen anhand der Modellkennung mit Logeintrag der Kategorie `Quirks`. Voll belegt über Mock-Modellkennung. |
| `DriverVersionWarning` (+ `MinimumDriver`) | `final class` | Welle K-24 (`#5589`): Warnung bei Treibern unterhalb des Mindeststands mit Link; segmentweiser Versionsvergleich. Voll belegt über Mock-Treiber, Windows-Auslesen fehlt. |
| `TilingWindowManagerProfile` (+ `Profile`) | `final class` | Welle K-24 (`#5590`): erkennt Sway (`SWAYSOCK`) und i3 (`I3SOCK`), Mindestgrößen-Klemme; echte Sway-Sitzung fehlt (teilweise). |
| `MacNotchLayout` (+ `Mode`) | `final class` | Welle K-24 (`#5591`): Inhaltsfläche unter oder neben der Kamera-Aussparung ohne Überlappung; `safeAreaInsets` und Notch-Gerät fehlen (teilweise). |
| `LightweightModePolicy` (+ `Settings`) | `final class` / `record` | P4-Welle K-25 (`#5595`, teilweise): `decide(cores, averageFrameMillis)`; schwach = höchstens 2 Kerne oder Bildzeit über dem 30-FPS-Budget, dann Renderskalierung 0,75, ein Worker, Effekte aus. Die FPS-Messung auf einem gedrosselten Chrome-Profil fehlt. Beleg: `LightweightModePolicyTest`. |
| `KioskMode` | `final class` | P4-Welle K-25 (`#5596`, teilweise): `onInput()` und `poll()` über injizierbare `MonotonicClock`; Ablauf nach `DEFAULT_IDLE_TIMEOUT` (2 min) ruft `onIdleReset` einmal je Leerlauf auf. Verdrahtung zum Titelbildschirm, Sperre von Beenden/Systemmenü und Demo-Hinweis fehlen. Beleg: `KioskModeTest` mit simulierter Uhr. |
| `ReadOnlyMediaRedirect` | `final class` | P4-Welle K-25 (`#5597`, teilweise): `resolve(appFilesDir, userFilesDir)` liefert das App-Verzeichnis, wenn beschreibbar, sonst das Benutzerverzeichnis. Beleg: `ReadOnlyMediaRedirectTest` mit schreibgeschütztem Verzeichnis; ein echtes schreibgeschütztes Disk-Image ist nicht Teil der Tests. |
| `PlayerProfileStore` | `final class` | P4-Welle K-25 (`#5598`): je Profil ein Verzeichnis `<root>/<id>/saves` mit eigenem `ScopedSaveStore` (`createProfile`, `profiles`, `savesOf`); Kennungen `[A-Za-z0-9_-]{1,32}`. Anbindung des Spielstand-Menüs an die Profilwahl fehlt. Beleg: `PlayerProfileStoreTest`. |
| `DialogSpeechAnnouncement` (+ `Api`, `SpeechEvent`, `SpeechSink`) | `final class` | Welle K-31 (`#5617`, teilweise): Dialogtext als Ansage für VoiceOver (`AXAnnouncementRequested`) und NVDA (UIA-Live-Region) aufbereitet; ohne echtes Vorlesen unter den Screenreadern. |
| `CpuBilinearUpscaler` | `final class` | Welle K-31 (`#5618`, teilweise): reine Java-Bilinear-Hochskalierung als CPU-Referenz; ohne NPU und ohne die 20-ms-Messung auf einer Test-NPU. |
| `LanDiscoveryPacket` | `record` | Welle K-31 (`#5619`, teilweise): mDNS-Antwort (PTR `_kagayaki._tcp.local`, SRV mit Port), Kodierung und Dekodierung; ohne Multicast-Versand. |
| `LanSaveSync` | `final class` | Welle K-31 (`#5619`, teilweise): Spielstand-Abgleich über Loopback-TCP mit SHA-256-Prüfung, übernimmt nur neuere Versionen; ohne Abgleich zwischen zwei physischen Geräten. |
| `EInkImage` | `record` | `#5604`: Graustufenbild eines E-Ink-Panels. |
| `EInkRenderProfile` | `record` | `#5604`: RGBA nach Graustufen mit ortsfestem Bayer-Dithering. |
| `EInkPanelSimulator` | `class` | `#5604`: Panel-Modell mit ghostender schneller und löschender Wellenform. |
| `EInkRefreshController` | `class` | `#5604`: kachelweiser Teil-Refresh ohne Ghosting, periodischer Voll-Refresh. |
| `DrivingState` | `enum` | `#5605`: `PARKED`, `DRIVING`, `UNKNOWN`. |
| `VehicleStateSource` | `interface` | `#5605`: Quelle des Fahrzustands (Android-Automotive-Brücke fehlt). |
| `SimulatedVehicle` | `class` | `#5605`: simuliertes Fahrzeug. |
| `ParkModeController` | `class` | `#5605`: pausiert `GameClock` und sperrt Eingaben bei Fahrt, setzt beim Parken fort. |

## Öffentliche API-Signaturen

### `PlatformServices` & `AbstractPlatformServices`
```java
public interface PlatformServices extends AutoCloseable {
    PlatformKind kind();
    VirtualFileSystem fileSystem();
    PlatformWindow window();
    MonotonicClock clock();
    PlatformThreads threads();
    PlatformClipboard clipboard();
    RenderDevice renderDevice();
    PlatformCapabilities capabilities();
    FrameDriver newFrameDriver();
    @Override void close();
}
public abstract class AbstractPlatformServices implements PlatformServices {
    protected AbstractPlatformServices(VirtualFileSystem fileSystem, PlatformWindow window, MonotonicClock clock,
            PlatformThreads threads, PlatformClipboard clipboard, PlatformCapabilities capabilities,
            RenderDevice renderDevice)
    protected static PlatformCapabilities.Probe fixedProbe(boolean multithreading, boolean floatRenderTargets,
            boolean writableStorage, boolean cursor, int maxTextureSize)
    protected static boolean probeWritable(Path directory)
    protected static boolean probeMultithreading()
}
public enum PlatformKind { DESKTOP, WEB, ANDROID, IOS }
```

### Backend-Implementierungen
```java
public final class DesktopPlatformServices extends AbstractPlatformServices {
    public static final long FRAME_NANOS = 16_666_667L;
    public DesktopPlatformServices(VfsSource resources, VfsPlatformPaths paths)
    public static DesktopPlatformServices forCurrentUser(Path resourceDir, String appId)
    public static DesktopPlatformServices forSandbox(Path root)        // root/res, root/user, root/cache
}
public final class WebPlatformServices extends AbstractPlatformServices {
    public WebPlatformServices(VfsSource resources)
    public static WebPlatformServices forSandbox(Path root)            // simulierter Fetch aus root/res
}
public final class AndroidPlatformServices extends AbstractPlatformServices {
    public AndroidPlatformServices(VfsSource resources, VfsPlatformPaths paths)
    public static AndroidPlatformServices forSandbox(Path root)        // root/res, root/files, root/cache
}
public final class IosPlatformServices extends AbstractPlatformServices {
    public IosPlatformServices(VfsSource resources, VfsPlatformPaths paths)
    public static IosPlatformServices forSandbox(Path root)            // root/res, root/Library/...
}
```

### `PlatformServicesProvider` & `PlatformServicesRegistry`
```java
public interface PlatformServicesProvider {
    PlatformKind kind();
    PlatformServices create(Path sandboxRoot);
    static PlatformServicesProvider of(PlatformKind kind, Function<Path, PlatformServices> factory)
}
public final class PlatformServicesRegistry {
    public PlatformServicesRegistry()
    public static PlatformServicesRegistry withBuiltIns()               // 4 Backends + ServiceLoader
    public static PlatformKind detect(String osName, String vmVendor)
    public PlatformServicesRegistry register(PlatformServicesProvider provider)
    public List<PlatformServicesProvider> providers()
    public Optional<PlatformServicesProvider> provider(PlatformKind kind)
    public PlatformServices create(PlatformKind kind, Path sandboxRoot)
}
```

### Fenster, Uhr, Threads, Zwischenablage
```java
public interface PlatformWindow {
    String title(); void setTitle(String title);
    int width(); int height(); void onResize(int width, int height);
    boolean setCursorVisible(boolean visible); boolean cursorVisible();
}
public final class HeadlessPlatformWindow implements PlatformWindow {
    public HeadlessPlatformWindow(String title, int width, int height, boolean cursorSupported)
}
@FunctionalInterface public interface MonotonicClock { long nanoTime(); static MonotonicClock system() }
public interface PlatformThreads extends AutoCloseable {
    boolean supportsBackgroundThreads();
    int workerCount();
    <T> CompletableFuture<T> submit(Callable<T> task);
    int runPending();
    @Override void close();
}
public final class WorkerPlatformThreads implements PlatformThreads { public WorkerPlatformThreads(int workers, String namePrefix) }
public final class CooperativePlatformThreads implements PlatformThreads { public CooperativePlatformThreads() }
public interface PlatformClipboard { Optional<String> getText(); void setText(String text); }
public final class InMemoryPlatformClipboard implements PlatformClipboard { public InMemoryPlatformClipboard() }
```

### `PlatformCapabilities` & `CapabilityFallbacks`
```java
public record PlatformCapabilities(boolean multithreading, boolean floatRenderTargets, boolean writableStorage,
                                   boolean cursor, int maxTextureSize) {
    public static final int MIN_TEXTURE_SIZE = 2048;
    public static final int LARGE_TEXTURE_SIZE = 8192;
    public enum Feature { MULTITHREADING, FLOAT_RENDER_TARGETS, WRITABLE_STORAGE, CURSOR, LARGE_TEXTURES }
    public interface Probe { boolean multithreading(); boolean floatRenderTargets(); boolean writableStorage();
                             boolean cursor(); int maxTextureSize(); }
    public static PlatformCapabilities probe(Probe probe)
    public static PlatformCapabilities full()
    public boolean supports(Feature feature)
    public PlatformCapabilities without(Feature feature)
    public Set<Feature> missingFeatures()
}
public final class CapabilityFallbacks {
    public CapabilityFallbacks(PlatformCapabilities capabilities)
    public PlatformCapabilities capabilities()
    public Set<PlatformCapabilities.Feature> disabledFeatures()
    public PlatformThreads threads(int requestedWorkers, String namePrefix)
    public RenderTargetFormat hdrFormat(RenderDevice device)
    public VfsSource saveStorage(VfsSource persistent)
    public boolean applyCursor(PlatformWindow window, boolean visible)
    public int textureLevelsToSkip(int width, int height)
}
```

### P0-Welle 8: HID-Transport (#2424)
```java
public interface HidTransportService extends AutoCloseable {
    String backendName(); List<HidDeviceInfo> enumerate();
    default Optional<HidDeviceInfo> find(int vendorId, int productId)
    HidDevice open(String path); int openHandleCount(); long liveNativeBytes(); @Override void close();
}
public interface HidDevice extends AutoCloseable {
    HidDeviceInfo info(); byte[] reportDescriptor(); int read(byte[] buffer, int timeoutMs);
    int write(byte[] report); int getFeatureReport(byte[] buffer); int sendFeatureReport(byte[] report);
    boolean isOpen(); @Override void close();
}
public record HidDeviceInfo(String path, int vendorId, int productId, String serialNumber, String manufacturer,
                            String product, int usagePage, int usage)
public final class HidNativeArena implements AutoCloseable {
    public static long liveBytesGlobal(); public Segment allocate(int byteSize); public boolean isAlive()
    public long allocatedBytes(); public int segmentCount(); @Override public void close()
    public static final class Segment { byteSize(); isAlive(); copyFrom(byte[], int, int); copyTo(byte[], int, int);
                                        owner() }
}
public record HidReportDescriptor(List<Field> fields, boolean usesReportIds, int topLevelUsagePage,
                                  int topLevelUsage) {
    public enum ReportType { INPUT, OUTPUT, FEATURE }
    public record Field(ReportType type, int reportId, int usagePage, List<Integer> usages, int bitOffset,
                        int bitSize, int count, int logicalMin, int logicalMax, int flags) {
        boolean isConstant(); int usage(int index); long value(byte[] report, int index, boolean usesReportIds) }
    public static HidReportDescriptor parse(byte[] descriptor)
    public List<Field> fields(ReportType, int reportId); public int reportLength(ReportType, int reportId)
    public int maxReportLength(); public Field findField(ReportType, int usagePage, int usage)
    public long read(byte[] report, ReportType type, int usagePage, int usage)
}
public final class SimulatedHidTransportService implements HidTransportService {
    public static final int MIN_NATIVE_REPORT_BYTES = 65;
    public VirtualDevice addDevice(HidDeviceInfo info, byte[] descriptor)
    public static final class VirtualDevice { info(); pushInputReport(byte[]); pendingInputReports();
        outputReports(); setFeatureReport(byte[]); featureReport(int reportId) }
}
```
Hinweis: `java.lang.foreign` ist in Java 21 Preview; das Projekt baut ohne `--enable-preview`. Ein hidapi-FFM-Backend
implementiert später dieselbe SPI; bis dahin gibt es keinen echten Gerätezugriff.

### P0-Welle 8: `PointerFrameStream` (#2425)
```java
public final class PointerFrameStream {
    public static final int MAX_TOUCH_CONTACTS = 10;
    public enum PointerKind { MOUSE, TOUCH, PEN, TRACKPAD }
    public enum Phase { DOWN, MOVE, UP, CANCEL, HOVER }
    public enum Units { POINTS, PIXELS }
    public enum GestureType { PAN, PINCH, ROTATE }
    public record RawPointer(PointerKind kind, int nativeId, Phase phase, float x, float y, float pressure,
                             float tiltX, float tiltY, int buttons, long timestampNanos) { static touch(...) }
    public record PointerEvent(long pointerId, PointerKind kind, Phase phase, int nativeId, float logicalX,
                               float logicalY, boolean insideViewport, float pressure, float tiltX, float tiltY,
                               int buttons, long timestampNanos)
    public record GestureEvent(long gestureId, GestureType type, Phase phase, float logicalX, float logicalY,
                               float panX, float panY, float scale, float rotationDeg, long timestampNanos)
    public record PointerFrame(long frameIndex, List<PointerEvent> events, List<GestureEvent> gestures,
                               List<PointerEvent> active)
    public record Letterbox(int logicalWidth, int logicalHeight, float windowWidth, float windowHeight,
                            float contentScale) { framebufferWidth(); framebufferHeight(); viewport() }
    public PointerFrameStream(Units units, Letterbox letterbox)
    public void setLetterbox(Letterbox); public Letterbox letterbox(); public double[] toLogical(double x, double y)
    public boolean submit(RawPointer raw)
    public boolean submitGesture(GestureType type, Phase phase, float x, float y, float panX, float panY,
                                 float scale, float rotationDeg, long timestampNanos)
    public PointerFrame drainFrame(); public int touchCount(); public int rejectedContacts()
    public static TouchGestureRecognizer.TouchFrame toTouchFrame(PointerFrame frame)
    public List<TouchGestureRecognizer.GestureEvent> drainFrameTo(TouchGestureRecognizer recognizer)
    public void cancelAll(long timestampNanos)
}
```
Hinweis: `InputManager` (GLFW-Maus) bleibt unverändert; GLFW-Touch existiert nicht. `PointerFrameStream` wird von
Plattform-Hosts (Web/Android/iOS) bzw. künftigen Fenster-Backends gespeist.

### P0-Welle 9b: `GlfwPointerBridge` (#2427)
```java
public final class GlfwPointerBridge implements InputManager.RawPointerListener {
    public GlfwPointerBridge(int logicalWidth, int logicalHeight)
    public static GlfwPointerBridge install(EngineAPI api)       // registriert sich am InputManager und als Dienst
    public void attach(InputManager input)
    public PointerFrameStream stream()
    public PointerFrameStream.PointerFrame lastFrame()
}
```
- Speist die GLFW-Mausereignisse des `core.InputManager` (Cursor, Tasten, Fenstergröße) als Maus-Zeiger mit einer
  persistenten ID in eine `PointerFrameStream`; je Frame wird ein `PointerFrame` abgeschlossen. GLFW liefert weder
  Touch noch Stift — diese Quellen bleiben der SPI vorbehalten. Wird von `EngineApplication` per Reflexion installiert.

### P0-Welle 18: `RenderBackendSelector` (#4626)
```java
public final class RenderBackendSelector {
    public static final String FLAG = "--renderer="; public static final String LOG_CATEGORY = "Renderer";
    public enum Backend { GL, VK; static Backend parse(String value) }
    public record VulkanAvailability(boolean available, String reason) { static yes(); static no(String reason) }
    @FunctionalInterface public interface VulkanProbe { VulkanAvailability probe() }
    public record Selection(Backend requested, Backend selected, RenderDevice device, List<String> warnings) {
        boolean fellBack(); PlatformCapabilities applyTo(PlatformCapabilities capabilities) }
    public RenderBackendSelector(VulkanProbe probe, Supplier<RenderDevice> glFactory, Supplier<RenderDevice> vkFactory,
                                 EngineLogger logger)
    public static Backend requestedBackend(String[] args)          // letztes --renderer= gewinnt, Standard GL
    public Selection select(String[] args); public Selection select(Backend requested)
    public static List<String> loaderLibraryNames(String osName); public static List<Path> defaultSearchDirectories()
    public static VulkanProbe librarySearch(String osName, List<Path> searchDirectories, BooleanSupplier vulkan13DeviceCheck)
}
```
Hinweis: Der Selektor ist noch nicht in `Main`/`EngineApplication` verdrahtet (das Desktop-Fenster bleibt GL); die
Vulkan-Fabrik liefert typischerweise `graphics.VulkanRenderDevice` über `graphics.VulkanDevice`.

### P0-Welle 21: Storefront-SPI (`StorefrontService`, `StoreSdkBridge`, `SdkStorefrontService`, `OfflineStorefrontService`, `StorefrontServices`, #2826)
```java
public enum StorefrontKind { STEAM, GOG, EPIC, STANDALONE }
public interface StorefrontService {
    enum OverlayStatus { UNAVAILABLE, INACTIVE, ACTIVE }
    record WorkshopItem(String id, String title, long sizeBytes)
    StorefrontKind kind(); String userId(); boolean unlockAchievement(String achievementId)
    boolean isAchievementUnlocked(String achievementId); Set<String> unlockedAchievements()
    void writeCloudSave(String slot, byte[] data); Optional<byte[]> readCloudSave(String slot); OverlayStatus overlayStatus()
    List<WorkshopItem> workshopItems(); WorkshopItem publishWorkshopItem(String title, byte[] content)
}
public interface StoreSdkBridge {
    StorefrontKind kind(); boolean initialize(); String userId(); void setAchievement(String storeAchievementId)
    boolean achievement(String storeAchievementId); void cloudWrite(String name, byte[] data); Optional<byte[]> cloudRead(String name)
    boolean overlayActive(); List<StorefrontService.WorkshopItem> subscribedItems(); StorefrontService.WorkshopItem publishItem(String title, byte[] content)
}
public final class SdkStorefrontService implements StorefrontService {
    public SdkStorefrontService(StoreSdkBridge bridge, Map<String, String> achievementIds, OfflineStorefrontService offline)
    public boolean isOnline(); public int pendingCount(); public boolean syncPending()
}
public final class OfflineStorefrontService implements StorefrontService {
    public OfflineStorefrontService(Path root /* null = Speicher */, String userId); public List<String> cloudSlots()
}
public final class SimulatedStoreSdkBridge implements StoreSdkBridge {
    public SimulatedStoreSdkBridge(StorefrontKind kind, String userId, Set<String> knownAchievements)
    public void setClientRunning(boolean running); public void setOverlayActive(boolean active)
    public List<String> calls(); public Set<String> storeUnlocked()
}
public final class StorefrontServices {
    public static StorefrontService select(List<StoreSdkBridge> bridges, Map<StorefrontKind, Map<String, String>> achievementIds,
                                           Path offlineDir, String localUser)
}
```
- Echte Steamworks-/GOG-/EOS-Adapter (JNI/FFM) sind nicht enthalten; sie implementieren `StoreSdkBridge`.

### P1-Welle 14/15: DualSense-Codec, Steam Input, Blickverfolgung (#2428, #2435, #2439)
- `DualSenseReportCodec.encodeUsb(Output)` / `encodeBluetooth(Output, sequence)` / `bluetoothCrc(byte[])` / `verifyBluetooth(byte[])`;
  Feldbelegung nach Linux `hid-playstation` (common-Struktur 47 Byte ab Byte 1 bzw. 3).
- `SteamInputBridge.open(HidTransportService)` oder `open(Supplier<Optional<SteamInputNative>>, HidTransportService)`;
  `actionSetHandle(name)`, `activateActionSet(controller, name)`, `digital`/`analog`/`motion`/`controllers`, `runFrame`.
- `GazeTrackingService.register(GazeProvider)`, `update()` (leert den aktiven Provider, liefert den letzten geglätteten
  `GazeSample`), `process(GazeSample)`. Native Tobii-/OpenXR-/Webcam-Adapter sind nicht enthalten (Hardware).
- FFM wird bewusst per Reflexion angesprochen (Java 21: Preview-API); das JDK gibt beim ersten nativen Aufruf eine
  `--enable-native-access`-Warnung aus.

### P1-Welle 15b/16 (Agent A): Force Feedback, HID-AST, Store-Adapter, itch.io (#2440, #2450, #2835-#2838)
- `ForceFeedbackDriver(backend).play(effect)` → Handle; `advance(deltaMs, position, velocity)` liefert die geklammerte
  Gesamtkraft; native Backends (DirectInput, `evdev ff_effect`, macOS ForceFeedback) sind nicht enthalten (Hardware).
- `HidDescriptorAst.parse(bytes)` → `axes()`, `buttons()`, `findAxis(page, usage)`, `readAxis(report, axis)`; ergänzt den
  einfacheren `HidReportDescriptor` um Baumstruktur, Physical-Bereiche, Units und erweiterte Usages.
- `SteamStorefrontProvider.loadDefault()` / `load(pfad)`; `pump()` einmal pro Frame. `GalaxyStorefrontProvider.loadDefault(id, secret)`.
  `new EosStorefrontProvider(eosNative)`. Alle als `StoreSdkBridge` in `StorefrontServices.select(...)`; Offline-Fallback bei
  fehlender Bibliothek. Workshop-Upload wird von diesen drei Adaptern nicht unterstützt (`UnsupportedOperationException`).
- Galaxy-Bindungsvertrag: das SDK hat nur eine C++-Schnittstelle, der Adapter erwartet daher eine C-Flat-Schicht (`GalaxyFlat_*`).
- `new ItchPushAdapter(ItchPushAdapter.processClient("butler")).run(args, System.out)`; CLI-Argumente siehe Javadoc.

### P1-Welle 50 Agent B: `ResumableRangeDownloader` (#2844)

`new ResumableRangeDownloader(URI, Path target, Duration timeout)`; `long head()`; `Result download()` (Record `Result(totalBytes, resumedFromChunk, requests, sha256)`). Teildaten in `<ziel>.part`, Chunk-Hashes in `<ziel>.part.chunks`.

### P2-Welle K-9 Agent A: Konsole, Handheld, Zertifizierung, Nutzer, Erfolge, Cloud-Saves (#5491–#5496)

- `ConsolePlatformBridge` (Interface: `userId()`, `storage()`, `requestSuspend()`, `confirm(title, message)`), Referenzen `DesktopConsolePlatformBridge` (Dialoge headless mit fester Antwort) und `SimulatedConsolePlatformBridge` (Mock mit Dialogprotokoll); gemeinsamer Vertrag in `ConsolePlatformBridgeContractTest` (`#5491`).
- `HandheldPerformanceProfile` (Enum `BATTERY`, `BALANCED`, `PERFORMANCE`: `targetFps()`, `resolutionScale()`, `effectLevel()`, `toConfig()`); misst keine Leistungsaufnahme (`#5492`, teilweise).
- `CertificationEvent` (Enum `USER_SWITCH`, `STORAGE_NOTICE`, `NETWORK_LOSS`, `SYSTEM_MENU_PAUSE`) und `CertificationHooks` (`on(event, handler)`, `fire(event)`, `uncovered()`) (`#5493`).
- `PlatformUserService` mit Record `PlatformUser(id, displayName)`: `switchTo(id)`, `current()`, `saveSlots()`, `onSwitch(listener)`, `storageRoot(id)` unter `user://accounts/<hex>/` (`#5494`).
- `AchievementRemote` (SPI) mit `SimulatedAchievementRemote`; `PlatformAchievementService` mit persistenter Offline-Warteschlange und idempotentem Abgleich (`#5495`). Eigene SPI, da `platform` nur von `core` abhängen darf.
- `SaveVersion` (Record: Daten, Vorschaubild, Zeitstempel; `revision()` als SHA-256), `CloudSaveBackend` mit `SimulatedCloudSaveBackend`, `CloudSaveProvider` mit `sync(slot, local)`, `ConflictDialog` und `ConflictRequest` (`#5496`, Dialog-UI fehlt noch).

### P4-Welle K-24 Agent A: Fortsetzen-Oberflächen, Teilen, Wake-Lock (#5574–#5579)

- `ResumePoint` (Record `chapterId, lineIndex, title, savedAt`; `latest(...)`, `NEWEST_FIRST`) als gemeinsame Eingabe; hängt nicht von `state` ab (`#5574`–`#5577`).
- `ResumeDeepLink` (`encode(point)`, `decode(uri)` → Record `Target(chapterId, lineIndex)`; Schema `kagayaki://resume/<kapitel>?line=<n>`) (`#5574`, `#5576`, `#5577`).
- `WindowsJumpList` (`recentEntries(points)`, Record `Entry(title, link)`, drei neueste Einträge; Eintragen in die Taskleiste fehlt, braucht Windows-Host) (`#5574`, teilweise).
- `HandoffActivity` (Record `chapterId, lineIndex, title`; `of(point)`, `userInfo()` mit `chapterId` und `lineIndex`; `NSUserActivity`-Brücke fehlt) (`#5575`, teilweise).
- `ResumeWidgetModel` (Record `title, tapTarget`; `of(Optional<ResumePoint>)`; Vorschaubild und Android-Widget-Provider fehlen) (`#5576`, teilweise).
- `ResumeAppIntent` (`Launcher` SPI `open(URI)`, `perform(saves)`; iOS-App-Intent-Registrierung fehlt) (`#5577`, teilweise).
- `ScreenshotShareRequest` (`of(fileName, png)` prüft PNG-Signatur und Dateinamen; `shareVia(ShareSheet)`; natives Share-Sheet fehlt) (`#5578`, teilweise).
- `AutoModeWakeLock` (SPI `WakeLockSink.request()` → `Hold.release()`; `autoModeStarted()`, `paused()`, `isHeld()`; `navigator.wakeLock` liegt im Web-Quellset, nicht hier) (`#5579`, teilweise).

### P3-Welle K-17 Agent A: GPU-Sperrliste, ADPF, Falt-Posture, iPad-Fenster, Metal-Pacing, ChromeOS (#5527–#5532)

- `GpuDriverBlocklist` (Records `DriverInfo(vendor, renderer, version)`, `Entry(vendorContains, rendererContains, reason)`, `Decision(api, fellBack, reason)`; Enum `Api` `VULKAN`/`GLES`/`GL`): `resolve(info, requested, logger)` ersetzt Vulkan durch GLES mit Logeintrag der Kategorie `Renderer` (`#5527`, voll: Mock-Erkennung belegt).
- `PerformanceHintReporter` mit Schnittstelle `PerformanceHintSink` (`updateTarget(ns)`, `reportActual(ns)`); `frameFinished(workNanos)`, `setTargetFps(fps)` (`#5528`, teilweise: ADPF-Sitzung und Varianzmessung auf Android fehlen).
- `FoldPostureListener` (Enums `Orientation`, `Posture` FLAT/TABLETOP/BOOK; Records `Hinge`, `Bounds`, `Layout`): `update(hinge)`, `addListener(...)`, statisch `layout(posture, hinge, w, h)`; im Tabletop-Modus liegt die Textbox in der unteren Hälfte (`#5529`, teilweise: kein Tabletop-Emulator).
- `WindowAspectFit` (Record `Viewport`, `fit(ww, wh, dw, dh)`, `aspectDistortion(...)`; Entwurf 1920×1080) (`#5530`, teilweise: Stage-Manager-Messung auf dem iPad fehlt).
- `FramePacingJitter` (`frameShown(ns)`, `jitterMillis()`, `withinLimit(ms)`) als Messgröße ohne Metal-Anbindung (`#5531`, teilweise: `CAMetalDisplayLink` und Messlauf fehlen).
- `ChromeOsWindowPolicy` (Record `WindowPolicy(freeWindowed, hoverEnabled, chromeKeyboardLayout)`; `isChromeOs(lsbRelease)`, `policyFor(bool)`; Schlüssel `CHROMEOS_RELEASE_NAME`) (`#5532`, teilweise: Android-Runtime-Erkennung und Emulator fehlen).

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
