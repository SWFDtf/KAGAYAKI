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
- `de.swfdtf.core` (`VirtualFileSystem`, `VfsSource`, `DirectoryVfsSource`, `InMemoryVfsSource`, `HttpVfsSource`, `VfsPlatformPaths`, `RenderDevice`, `RenderTargetFormat`, `Gl33RenderDevice`, `Gles3RenderDevice`, `WebGl2RenderDevice`, `FrameDriver`, `BlockingLoopFrameDriver`, `HostCallbackFrameDriver`)
- Externe Bibliotheken: keine (nur `java.base`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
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
