package de.swfdtf.math;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ForkJoinPool;

/**
 * SIMD-Parallel-For-Batcher ({@code #3435}): zerlegt einen Index-Bereich in feste Chunks, verteilt sie auf einen
 * {@link ForkJoinPool} und führt darin Structure-of-Arrays-Kernel aus, deren Schleifen der HotSpot-C2-Compiler per
 * SuperWord automatisch vektorisiert (NEON/SSE/AVX, je nach Plattform die bevorzugte Vektorbreite).
 *
 * <p>Bewusst reine Java-Lösung ohne {@code jdk.incubator.vector}: die Kernel sind zählergesteuerte Schleifen über
 * {@code float[]} ohne Verzweigungen, Aufrufe oder Aliasing-Mehrdeutigkeit (Ein-/Ausgabe pro Komponente getrennt) –
 * genau die Form, die C2 in Vektorbefehle übersetzt. Alle Kernel sind allokationsfrei; nur {@link #forEachChunk}
 * erzeugt pro Aufruf einen Latch und je Chunk eine Fork-Join-Aufgabe.</p>
 */
public final class SimdParallelForBatcher {

    /** Standard-Chunkgröße (Elemente pro Aufgabe, passt mit mehreren SoA-Spalten in den L2-Cache). */
    public static final int DEFAULT_CHUNK = 32_768;

    /** Kernel über einen halboffenen Index-Bereich {@code [from, to)}. */
    @FunctionalInterface
    public interface ChunkKernel {
        /**
         * Verarbeitet einen Chunk.
         *
         * @param from erster Index (inklusive)
         * @param to letzter Index (exklusiv)
         */
        void run(int from, int to);
    }

    private final ForkJoinPool pool;
    private final int chunkSize;

    /**
     * Erzeugt einen Batcher auf dem gemeinsamen Fork-Join-Pool mit {@link #DEFAULT_CHUNK}.
     */
    public SimdParallelForBatcher() {
        this(ForkJoinPool.commonPool(), DEFAULT_CHUNK);
    }

    /**
     * Erzeugt einen Batcher.
     *
     * @param pool Ausführungs-Pool
     * @param chunkSize Elemente pro Chunk (&gt; 0)
     * @throws IllegalArgumentException bei {@code chunkSize <= 0}
     */
    public SimdParallelForBatcher(ForkJoinPool pool, int chunkSize) {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("chunkSize must be > 0: " + chunkSize);
        }
        this.pool = pool;
        this.chunkSize = chunkSize;
    }

    /**
     * Chunkgröße.
     *
     * @return Elemente pro Chunk
     */
    public int chunkSize() {
        return chunkSize;
    }

    /**
     * Führt {@code kernel} über {@code [0, count)} in Chunks aus: ein Chunk läuft direkt im Aufrufer-Thread, die
     * übrigen parallel im Pool; die Methode kehrt erst zurück, wenn alle Chunks fertig sind (Latch).
     *
     * @param count Anzahl Elemente
     * @param kernel Chunk-Kernel
     * @throws IllegalArgumentException bei negativem {@code count}
     * @throws IllegalStateException wenn ein Chunk mit Ausnahme endet oder das Warten unterbrochen wird
     */
    public void forEachChunk(int count, ChunkKernel kernel) {
        if (count < 0) {
            throw new IllegalArgumentException("count must be >= 0: " + count);
        }
        int chunks = (int) (((long) count + chunkSize - 1) / chunkSize);
        if (chunks <= 1) {
            kernel.run(0, count);
            return;
        }
        CountDownLatch latch = new CountDownLatch(chunks - 1);
        Throwable[] failure = new Throwable[1];
        for (int c = 1; c < chunks; c++) {
            int from = c * chunkSize;
            int to = (int) Math.min((long) from + chunkSize, count);
            pool.execute(() -> {
                try {
                    kernel.run(from, to);
                } catch (Throwable t) {
                    synchronized (failure) {
                        failure[0] = t;
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        kernel.run(0, Math.min(chunkSize, count));
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting for chunks", e);
        }
        synchronized (failure) {
            if (failure[0] != null) {
                throw new IllegalStateException("chunk kernel failed", failure[0]);
            }
        }
    }

    /**
     * Velocity-Integration {@code v[i] += a[i] * dt} (vektorisierbar).
     *
     * @param v Geschwindigkeitskomponente (wird überschrieben)
     * @param a Beschleunigungskomponente
     * @param dt Zeitschritt
     * @param from erster Index
     * @param to Ende (exklusiv)
     */
    public static void integrateVelocity(float[] v, float[] a, float dt, int from, int to) {
        for (int i = from; i < to; i++) {
            v[i] += a[i] * dt;
        }
    }

    /**
     * Positions-Integration {@code p[i] += v[i] * dt} (vektorisierbar).
     *
     * @param p Positionskomponente (wird überschrieben)
     * @param v Geschwindigkeitskomponente
     * @param dt Zeitschritt
     * @param from erster Index
     * @param to Ende (exklusiv)
     */
    public static void integratePosition(float[] p, float[] v, float dt, int from, int to) {
        for (int i = from; i < to; i++) {
            p[i] += v[i] * dt;
        }
    }

    /**
     * Semi-impliziter Euler-Schritt einer Achse: {@code v += a·dt; p += v·dt} in einer fusionierten Schleife.
     *
     * @param p Positionskomponente
     * @param v Geschwindigkeitskomponente
     * @param a Beschleunigungskomponente
     * @param dt Zeitschritt
     * @param from erster Index
     * @param to Ende (exklusiv)
     */
    public static void integrateEuler(float[] p, float[] v, float[] a, float dt, int from, int to) {
        for (int i = from; i < to; i++) {
            float nv = v[i] + a[i] * dt;
            v[i] = nv;
            p[i] += nv * dt;
        }
    }

    /**
     * 2D-Transform-Integration (Position und Rotation) für Sprites/Körper: {@code x += vx·dt}, {@code y += vy·dt},
     * {@code rot += omega·dt}.
     *
     * @param x Position X
     * @param y Position Y
     * @param rot Rotation (Radiant)
     * @param vx Geschwindigkeit X
     * @param vy Geschwindigkeit Y
     * @param omega Winkelgeschwindigkeit
     * @param dt Zeitschritt
     * @param from erster Index
     * @param to Ende (exklusiv)
     */
    public static void integrateTransform2D(float[] x, float[] y, float[] rot, float[] vx, float[] vy,
                                            float[] omega, float dt, int from, int to) {
        for (int i = from; i < to; i++) {
            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;
            rot[i] += omega[i] * dt;
        }
    }

    /**
     * Parallel-vektorisierter 3D-Euler-Schritt für {@code count} Körper in SoA-Spalten (je Achse
     * {@link #integrateEuler} pro Chunk).
     *
     * @param count Anzahl Körper
     * @param px Position X
     * @param py Position Y
     * @param pz Position Z
     * @param vx Geschwindigkeit X
     * @param vy Geschwindigkeit Y
     * @param vz Geschwindigkeit Z
     * @param ax Beschleunigung X
     * @param ay Beschleunigung Y
     * @param az Beschleunigung Z
     * @param dt Zeitschritt
     */
    public void eulerStep3D(int count, float[] px, float[] py, float[] pz, float[] vx, float[] vy, float[] vz,
                            float[] ax, float[] ay, float[] az, float dt) {
        forEachChunk(count, (from, to) -> {
            integrateEuler(px, vx, ax, dt, from, to);
            integrateEuler(py, vy, ay, dt, from, to);
            integrateEuler(pz, vz, az, dt, from, to);
        });
    }
}
