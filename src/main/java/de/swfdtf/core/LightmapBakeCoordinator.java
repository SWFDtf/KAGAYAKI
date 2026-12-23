package de.swfdtf.core;

import de.swfdtf.graphics.PathTracedLightmapBaker;

import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Steuert einen progressiven Lightmap-Bake im Hintergrund ({@code #1754}).
 *
 * <p>Die Samples laufen blockweise auf einem einzigen Hintergrund-Thread über
 * {@link PathTracedLightmapBaker#accumulate(int)}. Der Baker nutzt absolute Sample-Indizes, daher ist das Ergebnis
 * blockweise gebackener Samples bitgleich zu einem einzelnen Durchlauf. {@link #image()} ist erst nach Abschluss
 * des Jobs verfügbar; {@link #cancel()} bricht zwischen zwei Blöcken ab.</p>
 *
 * <p>Die UV2-Atlas-Packung ({@code tools.LightmapUvGenerator}) ist hier bewusst nicht verdrahtet: {@code core}
 * darf {@code tools} laut Architekturregel nicht importieren.</p>
 */
public final class LightmapBakeCoordinator implements AutoCloseable {

    private final PathTracedLightmapBaker baker;
    private final ExecutorService worker;
    private volatile int completedSamples;
    private volatile boolean cancelRequested;
    private Future<?> job;

    /**
     * Erzeugt einen Koordinator für einen Baker.
     *
     * @param baker Baker; wird ausschließlich vom Hintergrund-Thread verändert
     * @throws NullPointerException wenn {@code baker} {@code null} ist
     */
    public LightmapBakeCoordinator(PathTracedLightmapBaker baker) {
        this.baker = Objects.requireNonNull(baker, "baker");
        this.worker = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "lightmap-bake");
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * Startet den Bake von {@code totalSamples} Samples je Texel in Blöcken.
     *
     * @param totalSamples Samples je Texel insgesamt
     * @param batchSamples Samples je Block
     * @throws IllegalStateException    wenn bereits ein Job läuft
     * @throws IllegalArgumentException wenn eine Anzahl nicht positiv ist
     */
    public synchronized void start(int totalSamples, int batchSamples) {
        if (totalSamples < 1 || batchSamples < 1) {
            throw new IllegalArgumentException("sample counts must be >= 1");
        }
        if (job != null && !job.isDone()) {
            throw new IllegalStateException("bake already running");
        }
        cancelRequested = false;
        completedSamples = 0;
        job = worker.submit(() -> {
            int done = 0;
            while (done < totalSamples && !cancelRequested) {
                int block = Math.min(batchSamples, totalSamples - done);
                baker.accumulate(block);
                done += block;
                completedSamples = done;
            }
        });
    }

    /**
     * Liefert die bereits gebackenen Samples je Texel.
     *
     * @return Samples je Texel
     */
    public int completedSamples() {
        return completedSamples;
    }

    /**
     * Bricht den Job nach dem laufenden Block ab.
     */
    public void cancel() {
        cancelRequested = true;
    }

    /**
     * Wartet auf das Ende des Jobs (regulär oder durch Abbruch).
     *
     * @param timeout Wartezeit
     * @param unit    Zeiteinheit
     * @return {@code true}, wenn kein Job läuft oder er beendet ist
     * @throws InterruptedException wenn der Aufrufer unterbrochen wird
     * @throws IllegalStateException wenn der Job mit einem Fehler endete
     */
    public boolean await(long timeout, TimeUnit unit) throws InterruptedException {
        Future<?> current;
        synchronized (this) {
            current = job;
        }
        if (current == null) {
            return true;
        }
        try {
            current.get(timeout, unit);
            return true;
        } catch (TimeoutException ex) {
            return false;
        } catch (ExecutionException ex) {
            throw new IllegalStateException("lightmap bake failed", ex.getCause());
        }
    }

    /**
     * Liefert das Lightmap-Bild, sobald kein Job mehr läuft.
     *
     * @return Bild wie {@link PathTracedLightmapBaker#image()}
     * @throws IllegalStateException wenn noch ein Job läuft
     */
    public synchronized float[] image() {
        if (job != null && !job.isDone()) {
            throw new IllegalStateException("bake still running");
        }
        return baker.image();
    }

    /**
     * Bricht laufende Jobs ab und beendet den Hintergrund-Thread.
     */
    @Override
    public void close() {
        cancel();
        worker.shutdownNow();
    }
}
