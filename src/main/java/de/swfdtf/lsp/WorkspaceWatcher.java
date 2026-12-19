package de.swfdtf.lsp;

import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Dateisystem-Beobachtung eines Arbeitsbereichs ({@code #5246}). Beobachtet die Wurzel samt allen Unterordnern
 * (versteckte Ordner ausgenommen) per {@link WatchService}, sammelt Ereignisse über ein Ruhefenster und meldet die
 * geänderten, neuen oder gelöschten Pfade gebündelt auf einem eigenen Daemon-Thread. Neue Unterordner werden
 * automatisch nachregistriert; ein Überlauf der Ereigniswarteschlange wird als Änderung der Wurzel selbst gemeldet
 * (= vollständiger Abgleich nötig).
 */
final class WorkspaceWatcher implements AutoCloseable {

    private final Path root;
    private final long quietMillis;
    private final Consumer<Set<Path>> listener;
    private final WatchService service;
    private final Map<WatchKey, Path> directories = new HashMap<>();
    private final Thread thread;
    private volatile boolean closed;

    /**
     * Startet die Beobachtung.
     *
     * @param root        Wurzel des Arbeitsbereichs
     * @param quietMillis Ruhefenster in Millisekunden, nach dem gesammelte Änderungen gemeldet werden
     * @param listener    Empfänger der geänderten Pfade (läuft auf dem Beobachter-Thread)
     * @throws IOException wenn der Beobachtungsdienst nicht eingerichtet werden kann
     */
    WorkspaceWatcher(Path root, long quietMillis, Consumer<Set<Path>> listener) throws IOException {
        this.root = root.toAbsolutePath().normalize();
        this.quietMillis = quietMillis;
        this.listener = listener;
        this.service = FileSystems.getDefault().newWatchService();
        registerTree(this.root);
        this.thread = new Thread(this::loop, "vjava-lsp-watcher");
        this.thread.setDaemon(true);
        this.thread.start();
    }

    /**
     * Liefert die Wurzel der Beobachtung.
     *
     * @return Wurzel
     */
    Path root() {
        return root;
    }

    @Override
    public void close() {
        closed = true;
        try {
            service.close();
        } catch (IOException e) {
            // Beim Beenden gibt es nichts mehr zu retten.
        }
        thread.interrupt();
    }

    private void registerTree(Path start) throws IOException {
        Files.walkFileTree(start, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (!dir.equals(root) && dir.getFileName().toString().startsWith(".")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                register(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void register(Path dir) throws IOException {
        WatchKey key = dir.register(service, StandardWatchEventKinds.ENTRY_CREATE,
                StandardWatchEventKinds.ENTRY_MODIFY, StandardWatchEventKinds.ENTRY_DELETE);
        synchronized (directories) {
            directories.put(key, dir);
        }
    }

    private void loop() {
        Set<Path> pending = new LinkedHashSet<>();
        try {
            while (!closed) {
                WatchKey key = pending.isEmpty() ? service.take() : service.poll(quietMillis, TimeUnit.MILLISECONDS);
                if (key == null) {
                    Set<Path> batch = new LinkedHashSet<>(pending);
                    pending.clear();
                    listener.accept(batch);
                    continue;
                }
                collect(key, pending);
            }
        } catch (InterruptedException | ClosedWatchServiceException e) {
            // Beobachtung wurde beendet.
        }
    }

    private void collect(WatchKey key, Set<Path> pending) {
        Path dir;
        synchronized (directories) {
            dir = directories.get(key);
        }
        for (WatchEvent<?> event : key.pollEvents()) {
            if (event.kind() == StandardWatchEventKinds.OVERFLOW || dir == null) {
                pending.add(root);
                continue;
            }
            Path changed = dir.resolve((Path) event.context());
            pending.add(changed);
            if (event.kind() == StandardWatchEventKinds.ENTRY_CREATE && Files.isDirectory(changed)) {
                try {
                    registerTree(changed);
                    try (var children = Files.walk(changed)) {
                        children.filter(Files::isRegularFile).forEach(pending::add);
                    }
                } catch (IOException e) {
                    pending.add(root);
                }
            }
        }
        if (!key.reset()) {
            synchronized (directories) {
                directories.remove(key);
            }
        }
    }
}
