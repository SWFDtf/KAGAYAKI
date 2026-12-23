package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntFunction;

/**
 * Paralleles Aufnehmen von Render-Befehlen in Buckets (#1559) mit deterministischem Merge.
 *
 * <p>Jeder Bucket wird von genau einem Worker-Thread befüllt und liefert seine eigene Befehlsliste.
 * Der Merge hängt die Listen strikt in Bucket-Reihenfolge aneinander, unabhängig davon, welcher
 * Thread zuerst fertig wird. Dadurch ist die Befehlsreihenfolge bit-identisch zur Einzel-Thread-Aufnahme.
 * Die Aufnahme ist ein reiner CPU-Schritt; der GPU-Submit erfolgt danach durch den Aufrufer.</p>
 */
public final class SecondaryRenderQueue {

    /** Obergrenze für das Warten auf einen einzelnen Bucket, damit kein Aufruf unbegrenzt blockiert. */
    public static final long BUCKET_TIMEOUT_SECONDS = 30L;

    private SecondaryRenderQueue() {
    }

    /**
     * Nimmt {@code bucketCount} Buckets auf, verteilt auf {@code threads} Worker-Threads.
     *
     * @param <T>         Typ eines Render-Befehls
     * @param bucketCount Anzahl der Buckets; Bucket {@code i} wird von {@code recorder.apply(i)} befüllt
     * @param threads     Anzahl der Worker-Threads (mindestens 1)
     * @param recorder    liefert die Befehle eines Buckets; darf nur auf eigenen Daten arbeiten
     * @return alle Befehle in fester Bucket-Reihenfolge
     * @throws IllegalArgumentException wenn {@code bucketCount} negativ oder {@code threads} kleiner 1 ist
     * @throws IllegalStateException    wenn ein Bucket fehlschlägt oder das Zeitlimit überschritten wird
     */
    public static <T> List<T> record(int bucketCount, int threads, IntFunction<List<T>> recorder) {
        if (bucketCount < 0) {
            throw new IllegalArgumentException("bucketCount darf nicht negativ sein: " + bucketCount);
        }
        if (threads < 1) {
            throw new IllegalArgumentException("threads muss mindestens 1 sein: " + threads);
        }
        List<T> out = new ArrayList<>();
        if (threads == 1 || bucketCount <= 1) {
            for (int i = 0; i < bucketCount; i++) {
                out.addAll(recorder.apply(i));
            }
            return List.copyOf(out);
        }
        ExecutorService pool = Executors.newFixedThreadPool(Math.min(threads, bucketCount));
        try {
            List<Future<List<T>>> futures = new ArrayList<>(bucketCount);
            for (int i = 0; i < bucketCount; i++) {
                final int bucket = i;
                futures.add(pool.submit(() -> recorder.apply(bucket)));
            }
            for (Future<List<T>> future : futures) {
                out.addAll(future.get(BUCKET_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            }
            return List.copyOf(out);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Aufnahme unterbrochen", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Bucket-Aufnahme fehlgeschlagen: " + e.getMessage(), e);
        } finally {
            pool.shutdownNow();
        }
    }
}
