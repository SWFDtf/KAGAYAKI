package de.swfdtf.ecs;

import java.io.IOException;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Isolierter, hot-reloadfähiger {@link URLClassLoader}-Verwalter für kompilierte {@code .vjava}-ECS-Systeme
 * ({@code #3454}).
 *
 * <p>Jede Generation kompilierter Systeme wird über einen eigenen, child-first-isolierten {@link URLClassLoader}
 * geladen und über {@link PhasePipeline#replace(SystemPhase, EcsSystem)} im laufenden Frame oder an einer
 * Phasen-Barriere in die laufende Pipeline eingehängt, ohne die {@link EcsWorld} oder deren Entity-Daten zu
 * berühren. Der vorherige {@link URLClassLoader} wird sofort geschlossen ({@link URLClassLoader#close()}) und alle
 * starken Referenzen auf die alte Generation werden gelöst, sodass die alten Klassen und der ClassLoader vollständig
 * vom Garbage Collector freigegeben werden können (keine Memory-Leaks).</p>
 */
public final class HotReloadableSystemLoader implements AutoCloseable {

    private final ClassLoader parentLoader;
    private final Map<String, SystemPhase> systemPhases = new LinkedHashMap<>();
    private PhasePipeline boundPipeline;
    private SystemPhase defaultPhase = SystemPhase.LOGIC;
    private IsolatedSystemClassLoader activeLoader;
    private Path ownedTempDir;
    private Map<String, DeclarativeEcsSystem> activeSystems = new LinkedHashMap<>();
    private int generation;
    private long lastReloadNanos;
    private boolean closed;

    /**
     * Erzeugt einen Loader mit dem Klassenlader der ECS-Engine als Eltern-ClassLoader.
     */
    public HotReloadableSystemLoader() {
        this(HotReloadableSystemLoader.class.getClassLoader());
    }

    /**
     * Erzeugt einen Loader mit explizitem Eltern-ClassLoader.
     *
     * @param parentLoader Eltern-ClassLoader (muss {@code de.swfdtf.ecs} auflösen können)
     */
    public HotReloadableSystemLoader(ClassLoader parentLoader) {
        this.parentLoader = Objects.requireNonNull(parentLoader, "parentLoader must not be null");
    }

    /**
     * Bindet den Loader an eine {@link PhasePipeline}, in der geladene Systeme automatisch registriert bzw. beim
     * Hot-Reload in-place ausgetauscht werden.
     *
     * @param pipeline     Ziel-Pipeline
     * @param defaultPhase Standardphase für Systeme ohne explizite Zuordnung
     * @return dieser Loader
     */
    public HotReloadableSystemLoader attach(PhasePipeline pipeline, SystemPhase defaultPhase) {
        this.boundPipeline = Objects.requireNonNull(pipeline, "pipeline must not be null");
        this.defaultPhase = Objects.requireNonNull(defaultPhase, "defaultPhase must not be null");
        return this;
    }

    /**
     * Ordnet einem Systemnamen eine explizite {@link SystemPhase} in der gebundenen Pipeline zu.
     *
     * @param systemName Systemname
     * @param phase      Zielphase
     * @return dieser Loader
     */
    public HotReloadableSystemLoader assignPhase(String systemName, SystemPhase phase) {
        systemPhases.put(Objects.requireNonNull(systemName, "systemName"),
                Objects.requireNonNull(phase, "phase"));
        return this;
    }

    /**
     * Schreibt den Bytecode eines {@link VJavaSystemCompiler.CompiledSystems} als {@code .class}-Dateien in ein
     * Zielverzeichnis (für Hintergrund-Vorbereitung vor dem Frame-Swap).
     *
     * @param compiled  Kompilat
     * @param targetDir Zielverzeichnis
     * @return das Zielverzeichnis
     * @throws IOException bei Schreibfehlern
     */
    public static Path stageClasses(VJavaSystemCompiler.CompiledSystems compiled, Path targetDir) throws IOException {
        Objects.requireNonNull(compiled, "compiled must not be null");
        Objects.requireNonNull(targetDir, "targetDir must not be null");
        Files.createDirectories(targetDir);
        for (Map.Entry<String, byte[]> entry : compiled.classBytes().entrySet()) {
            Path classFile = targetDir.resolve(entry.getKey().replace('.', '/') + ".class");
            Files.createDirectories(classFile.getParent());
            Files.write(classFile, entry.getValue());
        }
        return targetDir;
    }

    /**
     * Lädt oder tauscht Systeme aus einem {@link VJavaSystemCompiler.CompiledSystems} über einen frischen,
     * isolierten {@link URLClassLoader} aus.
     *
     * @param compiled kompiliertes {@code .vjava}-Systemmodul
     * @return aktive Systeminstanzen der neuen Generation
     * @throws IllegalStateException bei Lade- oder Schreibfehlern
     */
    public List<DeclarativeEcsSystem> reload(VJavaSystemCompiler.CompiledSystems compiled) {
        Objects.requireNonNull(compiled, "compiled must not be null");
        checkOpen();
        Path tempDir;
        try {
            tempDir = Files.createTempDirectory("kagayaki-ecs-sys-");
            stageClasses(compiled, tempDir);
        } catch (IOException e) {
            throw new IllegalStateException("failed to stage compiled ECS classes", e);
        }
        return reloadInternal(toUrl(tempDir), compiled.factoryClass(), tempDir);
    }

    /**
     * Lädt oder tauscht vorkompilierte Systeme direkt aus einem {@code .class}-Verzeichnis oder einer JAR-Datei
     * über einen frischen {@link URLClassLoader} aus (schnellster Pfad für den Austausch im laufenden Frame).
     *
     * @param classesRoot  Verzeichnis oder JAR mit den kompilierten {@code .class}-Dateien
     * @param factoryClass Binärname der generierten Factory
     *                     ({@link VJavaSystemCompiler.CompiledSystems#factoryClass()})
     * @return aktive Systeminstanzen der neuen Generation
     */
    public List<DeclarativeEcsSystem> reloadFromDirectory(Path classesRoot, String factoryClass) {
        Objects.requireNonNull(classesRoot, "classesRoot must not be null");
        Objects.requireNonNull(factoryClass, "factoryClass must not be null");
        checkOpen();
        return reloadInternal(toUrl(classesRoot), factoryClass, null);
    }

    /**
     * Lädt oder tauscht vorkompilierte Systeme direkt von einer {@link URL} über einen frischen
     * {@link URLClassLoader} aus.
     *
     * @param classesUrl   URL des Klassenverzeichnisses oder JARs
     * @param factoryClass Binärname der Factory
     * @return aktive Systeminstanzen der neuen Generation
     */
    public List<DeclarativeEcsSystem> reloadFromUrl(URL classesUrl, String factoryClass) {
        Objects.requireNonNull(classesUrl, "classesUrl must not be null");
        Objects.requireNonNull(factoryClass, "factoryClass must not be null");
        checkOpen();
        return reloadInternal(classesUrl, factoryClass, null);
    }

    /**
     * Liefert die aktuelle Generation (startet bei 0 vor dem ersten Laden).
     *
     * @return Generationszähler
     */
    public int generation() {
        return generation;
    }

    /**
     * Liefert den aktuell aktiven, isolierten {@link URLClassLoader} oder {@code null} vor dem ersten Laden bzw.
     * nach {@link #close()}.
     *
     * @return aktiver {@link URLClassLoader} oder {@code null}
     */
    public URLClassLoader currentClassLoader() {
        return activeLoader;
    }

    /**
     * Liefert die aktuell geladenen Systeme in Deklarationsreihenfolge.
     *
     * @return unveränderliche Systemliste
     */
    public List<DeclarativeEcsSystem> currentSystems() {
        return List.copyOf(activeSystems.values());
    }

    /**
     * Liefert das aktive System mit dem Namen {@code name} oder {@code null}.
     *
     * @param name Systemname
     * @return System oder {@code null}
     */
    public DeclarativeEcsSystem system(String name) {
        return activeSystems.get(name);
    }

    /**
     * Liefert die Dauer des letzten Reload-Austauschs in Nanosekunden.
     *
     * @return Dauer in Nanosekunden
     */
    public long lastReloadNanos() {
        return lastReloadNanos;
    }

    /**
     * Schließt den aktiven {@link URLClassLoader}, entfernt geladene Systeme aus der gebundenen Pipeline und räumt
     * eigene temporäre Klassenverzeichnisse auf (idempotent).
     */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (boundPipeline != null) {
            for (String name : activeSystems.keySet()) {
                boundPipeline.remove(phaseFor(name), name);
            }
        }
        activeSystems = Map.of();
        IsolatedSystemClassLoader toClose = activeLoader;
        Path dirToDelete = ownedTempDir;
        activeLoader = null;
        ownedTempDir = null;
        closeQuietly(toClose);
        deleteQuietly(dirToDelete);
    }

    @SuppressWarnings("unchecked")
    private List<DeclarativeEcsSystem> reloadInternal(URL url, String factoryClass, Path newOwnedDir) {
        long start = System.nanoTime();
        IsolatedSystemClassLoader nextLoader = new IsolatedSystemClassLoader(new URL[] {url}, parentLoader);
        List<DeclarativeEcsSystem> nextList;
        try {
            Class<?> factory = nextLoader.loadClass(factoryClass);
            MethodHandle ctor = MethodHandles.publicLookup()
                    .findConstructor(factory, MethodType.methodType(void.class));
            Supplier<List<DeclarativeEcsSystem>> supplier = (Supplier<List<DeclarativeEcsSystem>>) ctor.invoke();
            nextList = supplier.get();
        } catch (Throwable e) {
            closeQuietly(nextLoader);
            deleteQuietly(newOwnedDir);
            throw new IllegalStateException("failed to load hot-reloadable ECS systems from " + url, e);
        }

        Map<String, DeclarativeEcsSystem> nextMap = new LinkedHashMap<>();
        for (int i = 0; i < nextList.size(); i++) {
            DeclarativeEcsSystem sys = nextList.get(i);
            nextMap.put(sys.name(), sys);
        }

        if (boundPipeline != null) {
            for (String oldName : activeSystems.keySet()) {
                if (!nextMap.containsKey(oldName)) {
                    boundPipeline.remove(phaseFor(oldName), oldName);
                }
            }
            for (DeclarativeEcsSystem sys : nextList) {
                SystemPhase phase = phaseFor(sys.name());
                if (activeSystems.containsKey(sys.name())) {
                    boundPipeline.replace(phase, sys);
                } else {
                    boundPipeline.add(phase, sys);
                }
            }
        }

        IsolatedSystemClassLoader previousLoader = activeLoader;
        Path previousDir = ownedTempDir;
        activeLoader = nextLoader;
        ownedTempDir = newOwnedDir;
        activeSystems = nextMap;
        generation++;

        closeQuietly(previousLoader);
        deleteQuietly(previousDir);

        lastReloadNanos = System.nanoTime() - start;
        return List.copyOf(nextList);
    }

    private SystemPhase phaseFor(String systemName) {
        return systemPhases.getOrDefault(systemName, defaultPhase);
    }

    private void checkOpen() {
        if (closed) {
            throw new IllegalStateException("HotReloadableSystemLoader is closed");
        }
    }

    private static URL toUrl(Path path) {
        try {
            return path.toAbsolutePath().normalize().toUri().toURL();
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("invalid path for URLClassLoader: " + path, e);
        }
    }

    private static void closeQuietly(URLClassLoader loader) {
        if (loader != null) {
            try {
                loader.close();
            } catch (IOException ignored) {
                // Best-effort Cleanup
            }
        }
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Best-effort Cleanup
                }
            });
        } catch (IOException ignored) {
            // Best-effort Cleanup
        }
    }

    /** Child-first-isolierter {@link URLClassLoader} für generierte {@code de.swfdtf.ecs.gen.*}-Klassen. */
    private static final class IsolatedSystemClassLoader extends URLClassLoader {

        private static final String GENERATED_PREFIX = VJavaSystemCompiler.GENERATED_PACKAGE + ".";

        IsolatedSystemClassLoader(URL[] urls, ClassLoader parent) {
            super(urls, parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (name.startsWith(GENERATED_PREFIX)) {
                synchronized (getClassLoadingLock(name)) {
                    Class<?> loaded = findLoadedClass(name);
                    if (loaded == null) {
                        loaded = findClass(name);
                    }
                    if (resolve) {
                        resolveClass(loaded);
                    }
                    return loaded;
                }
            }
            return super.loadClass(name, resolve);
        }
    }
}
