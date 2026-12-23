package de.swfdtf.tools;

import de.swfdtf.parser.HotReloadWatcher;
import de.swfdtf.parser.HotReloadWatcher.ReloadDelta;

import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Hot-Reload aus externen Editoren ({@code #5360}): pollt in einem Daemon-Thread den {@link HotReloadWatcher}
 * eines Projekts und ruft bei jeder Änderung an {@code .vjava}-Skripten oder der Projektdatei den Callback auf,
 * etwa {@code StudioBridge#onReload()}.
 *
 * <p>Die Erkennung läuft unabhängig vom Editor: Speichern in VS Code oder IntelliJ ändert nur die Datei auf
 * dem Datenträger. Ein Fehler im Callback oder beim Scan beendet den Poll-Thread nicht; der letzte Fehler
 * bleibt über {@link #lastError()} abfragbar.</p>
 */
public final class ExternalEditorHotReload implements AutoCloseable {

    private final HotReloadWatcher watcher;
    private final long pollIntervalMillis;
    private final Consumer<ReloadDelta> onChange;
    private final AtomicReference<RuntimeException> lastError = new AtomicReference<>();
    private ScheduledExecutorService executor;

    /**
     * Erstellt einen Hot-Reload-Watcher für ein Projekt. Noch nicht gestartet, siehe {@link #start()}.
     *
     * @param projectRoot        vorhandenes KAGAYAKI-Projektverzeichnis
     * @param pollIntervalMillis Abfrageintervall in Millisekunden, muss größer als 0 sein
     * @param onChange           Callback mit dem Änderungsdelta, nie {@code null}
     * @throws NullPointerException     wenn ein Argument {@code null} ist
     * @throws IllegalArgumentException wenn das Intervall nicht positiv ist oder das Verzeichnis fehlt
     */
    public ExternalEditorHotReload(Path projectRoot, long pollIntervalMillis, Consumer<ReloadDelta> onChange) {
        Objects.requireNonNull(projectRoot, "projectRoot must not be null");
        this.onChange = Objects.requireNonNull(onChange, "onChange must not be null");
        if (pollIntervalMillis <= 0) {
            throw new IllegalArgumentException("pollIntervalMillis must be positive: " + pollIntervalMillis);
        }
        this.watcher = new HotReloadWatcher(projectRoot);
        this.pollIntervalMillis = pollIntervalMillis;
    }

    /**
     * Startet den Hintergrund-Poll. Der aktuelle Dateistand dient als Ausgangsbasis, ohne Callback. Mehrfacher
     * Aufruf ist wirkungslos.
     *
     * @throws java.io.UncheckedIOException wenn das Projekt beim ersten Scan nicht gelesen werden kann
     */
    public synchronized void start() {
        if (executor != null) {
            return;
        }
        watcher.initializeSnapshot();
        executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "external-editor-hot-reload");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleAtFixedRate(this::pollOnce, pollIntervalMillis, pollIntervalMillis, TimeUnit.MILLISECONDS);
    }

    /**
     * Liefert den letzten Fehler aus Scan oder Callback, oder {@code null}, wenn seit dem Start keiner auftrat.
     *
     * @return letzter Laufzeitfehler oder {@code null}
     */
    public RuntimeException lastError() {
        return lastError.get();
    }

    /**
     * Stoppt den Hintergrund-Poll. Ein späterer Aufruf von {@link #start()} ist nicht vorgesehen.
     */
    @Override
    public synchronized void close() {
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    private void pollOnce() {
        try {
            ReloadDelta delta = watcher.pollChanges();
            if (delta.hasChanges()) {
                onChange.accept(delta);
            }
        } catch (RuntimeException e) {
            lastError.set(e);
        }
    }
}
