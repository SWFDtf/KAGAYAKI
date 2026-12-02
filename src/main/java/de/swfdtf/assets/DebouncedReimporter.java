package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;

import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Überwacht einen Asset-Ordner per {@link WatchService} und löst entprellte Reimporte aus ({@code #5629}).
 *
 * <p>Jedes Dateiereignis (auch die vielen Schreib-, Umbenennungs- und Löschereignisse, die Bildeditoren beim
 * Speichern erzeugen) verschiebt die Auslösung auf {@code window} (Standard 300 ms) nach dem letzten Ereignis. Beim
 * Auslösen wird für jede betroffene Datei der BLAKE3-Inhalts-Hash ({@link ContentHasher}) mit dem zuletzt bekannten
 * verglichen; nur tatsächlich geänderte Dateien gelangen in <em>einen</em> Aufruf des Reimport-Callbacks. Sidecars
 * ({@code .vmeta}), versteckte und temporäre Dateien ({@code .tmp}, {@code .swp}, {@code .part}, Namen mit
 * {@code ~} oder {@code .} am Anfang) werden ignoriert; verschwundene Dateien lösen keinen Reimport aus.</p>
 *
 * <p>Hinweis: Unter macOS liefert das JDK nur einen Polling-{@link WatchService}; dort wird die höchste
 * Abtastrate (2 s) angefordert.</p>
 */
public final class DebouncedReimporter implements AutoCloseable {

    /** Standard-Bündelungsfenster. */
    public static final Duration DEFAULT_WINDOW = Duration.ofMillis(300);

    private final Path root;
    private final Duration window;
    private final Consumer<List<Path>> reimport;
    private final ContentHasher hasher = new ContentHasher(2, ContentHasher.DEFAULT_LEAF_CHUNKS);
    private final Set<Path> pending = new TreeSet<>();
    private final Map<Path, ContentHash> known = new HashMap<>();
    private final AtomicInteger reimportCount = new AtomicInteger();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "asset-reimport-debounce");
        thread.setDaemon(true);
        return thread;
    });
    private ScheduledFuture<?> scheduled;
    private WatchService watchService;
    private Thread watchThread;
    private volatile Throwable lastError;
    private boolean closed;

    /**
     * Erzeugt einen Reimporter mit Standardfenster.
     *
     * @param root zu überwachender Asset-Ordner
     * @param reimport Callback, der mit den geänderten Dateien (relativ zu {@code root}, sortiert) aufgerufen wird
     */
    public DebouncedReimporter(Path root, Consumer<List<Path>> reimport) {
        this(root, DEFAULT_WINDOW, reimport);
    }

    /**
     * Erzeugt einen Reimporter.
     *
     * @param root zu überwachender Asset-Ordner
     * @param window Ruhezeit nach dem letzten Ereignis
     * @param reimport Callback für die geänderten Dateien (relativ zu {@code root}, sortiert)
     */
    public DebouncedReimporter(Path root, Duration window, Consumer<List<Path>> reimport) {
        this.root = Objects.requireNonNull(root, "root").toAbsolutePath().normalize();
        this.window = Objects.requireNonNull(window, "window");
        this.reimport = Objects.requireNonNull(reimport, "reimport");
    }

    /**
     * Erfasst die Inhalts-Hashes des Ist-Zustands als Basis und beginnt die Überwachung des Baums.
     *
     * @throws IOException bei Dateisystemfehlern
     */
    @SuppressWarnings({"deprecation", "removal"})
    public synchronized void start() throws IOException {
        if (watchService != null) {
            throw new IllegalStateException("bereits gestartet");
        }
        try (var walk = Files.walk(root)) {
            for (Path file : (Iterable<Path>) walk.filter(Files::isRegularFile)::iterator) {
                Path rel = root.relativize(file);
                if (!isIgnored(rel)) {
                    known.put(rel, hasher.hash(file));
                }
            }
        }
        watchService = root.getFileSystem().newWatchService();
        registerTree(root);
        watchThread = new Thread(this::watchLoop, "asset-watch");
        watchThread.setDaemon(true);
        watchThread.start();
    }

    /**
     * Meldet eine mögliche Änderung (wird vom Watcher-Thread genutzt; auch für künstliche Ereignisse).
     *
     * @param file absoluter oder zu {@code root} relativer Pfad
     */
    public synchronized void notifyChanged(Path file) {
        if (closed) {
            return;
        }
        Path rel = file.isAbsolute() ? root.relativize(file.normalize()) : file.normalize();
        if (isIgnored(rel)) {
            return;
        }
        pending.add(rel);
        if (scheduled != null) {
            scheduled.cancel(false);
        }
        scheduled = scheduler.schedule(this::flush, window.toNanos(), TimeUnit.NANOSECONDS);
    }

    /**
     * Liefert die Anzahl der ausgelösten Reimporte.
     *
     * @return Aufrufe des Callbacks
     */
    public int reimportCount() {
        return reimportCount.get();
    }

    /**
     * Liefert den letzten Fehler des Callbacks oder der Hash-Berechnung.
     *
     * @return Fehler oder {@code null}
     */
    public Throwable lastError() {
        return lastError;
    }

    @Override
    public void close() {
        WatchService service;
        synchronized (this) {
            closed = true;
            service = watchService;
            watchService = null;
        }
        scheduler.shutdownNow();
        hasher.close();
        if (service != null) {
            try {
                service.close();
            } catch (IOException ignored) {
                // Schließen ist best effort
            }
        }
    }

    private void flush() {
        List<Path> changed = new ArrayList<>();
        synchronized (this) {
            List<Path> batch = new ArrayList<>(pending);
            pending.clear();
            for (Path rel : batch) {
                Path file = root.resolve(rel);
                try {
                    if (!Files.isRegularFile(file)) {
                        known.remove(rel);
                        continue;
                    }
                    ContentHash hash = hasher.hash(file);
                    if (!hash.equals(known.put(rel, hash))) {
                        changed.add(rel);
                    }
                } catch (IOException | RuntimeException e) {
                    lastError = e;
                    pending.add(rel);
                }
            }
        }
        if (changed.isEmpty()) {
            return;
        }
        try {
            reimportCount.incrementAndGet();
            reimport.accept(List.copyOf(changed));
        } catch (RuntimeException e) {
            lastError = e;
        }
    }

    @SuppressWarnings({"deprecation", "removal"})
    private void registerTree(Path directory) throws IOException {
        WatchService service = watchService;
        Files.walkFileTree(directory, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (!dir.equals(root) && isIgnored(root.relativize(dir))) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                dir.register(service, new WatchEvent.Kind<?>[] {StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_MODIFY, StandardWatchEventKinds.ENTRY_DELETE},
                        com.sun.nio.file.SensitivityWatchEventModifier.HIGH);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void watchLoop() {
        try {
            while (true) {
                WatchService service;
                synchronized (this) {
                    service = watchService;
                }
                if (service == null) {
                    return;
                }
                WatchKey key = service.take();
                Path dir = (Path) key.watchable();
                for (WatchEvent<?> event : key.pollEvents()) {
                    if (event.kind() == StandardWatchEventKinds.OVERFLOW) {
                        rescan(dir);
                        continue;
                    }
                    Path child = dir.resolve((Path) event.context());
                    if (event.kind() == StandardWatchEventKinds.ENTRY_CREATE && Files.isDirectory(child)) {
                        synchronized (this) {
                            registerTree(child);
                        }
                        rescan(child);
                    } else {
                        notifyChanged(child);
                    }
                }
                key.reset();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ClosedWatchServiceException e) {
            // normales Ende durch close()
        } catch (IOException | RuntimeException e) {
            lastError = e;
        }
    }

    private void rescan(Path directory) throws IOException {
        try (var walk = Files.walk(directory)) {
            for (Path file : (Iterable<Path>) walk.filter(Files::isRegularFile)::iterator) {
                notifyChanged(file);
            }
        }
    }

    private static boolean isIgnored(Path relative) {
        for (Path part : relative) {
            String name = part.toString();
            if (name.startsWith(".") || name.startsWith("~")) {
                return true;
            }
        }
        String name = relative.getFileName() == null ? "" : relative.getFileName().toString();
        return name.endsWith(".vmeta") || name.endsWith(".tmp") || name.endsWith(".swp") || name.endsWith(".part")
                || name.endsWith("~");
    }
}
