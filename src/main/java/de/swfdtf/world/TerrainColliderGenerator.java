package de.swfdtf.world;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import de.swfdtf.physics.HeightfieldShape;
import de.swfdtf.physics.PhysicsWorld;
import de.swfdtf.physics.RigidBody;

import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Kachelbasierter Generator statischer Physik-Heightfield-Kollider aus einer {@link HeightSource} ({@code #3838}).
 *
 * <p>Die Heightmap wird in Chunks zu je {@code chunkCells × chunkCells} Zellen zerlegt; benachbarte Chunks teilen
 * ihre Randsamples, sodass keine Nähte entstehen. Der Aufbau der {@link HeightfieldShape}s läuft asynchron auf einem
 * {@link Executor}; das Anlegen der Körper in der {@link PhysicsWorld} geschieht ausschließlich im Aufrufer-Thread
 * über {@link #integrate(int)} (die Physikwelt ist nicht thread-sicher).</p>
 *
 * <p><b>Synchronisation zum visuellen Terrain:</b> Die Kollider verwenden dieselben Rasterpunkte, denselben
 * Rasterabstand ({@link HeightSource#spacing()}), dieselbe Diagonale je Zelle (von {@code (x, z)} nach
 * {@code (x+1, z+1)}, wie das CDLOD-Gittermesh) und dieselbe vertikale Skalierung wie die GPU. Nach Editor-Deltas
 * ({@link #heightsChanged}) oder einer neuen Skalierung ({@link #setVerticalScale}) werden die betroffenen Chunks
 * neu aufgebaut; veraltete Ergebnisse (Generationszähler) werden verworfen.</p>
 */
public final class TerrainColliderGenerator {

    /**
     * Höhenquelle des visuellen Terrains (Adapter z. B. für {@code graphics.TerrainHeightmap}; das Paket
     * {@code world} hängt nicht von {@code graphics} ab).
     */
    public interface HeightSource {

        /**
         * Samples in X.
         *
         * @return Anzahl (mindestens 2)
         */
        int samplesX();

        /**
         * Samples in Z.
         *
         * @return Anzahl (mindestens 2)
         */
        int samplesZ();

        /**
         * Rasterabstand.
         *
         * @return Abstand in Metern
         */
        double spacing();

        /**
         * Liest ein Rechteck zeilenweise.
         *
         * @param x0  erste Spalte
         * @param z0  erste Zeile
         * @param w   Breite
         * @param h   Höhe
         * @param out Ziel ({@code w * h})
         */
        void readRect(int x0, int z0, int w, int h, float[] out);
    }

    private record Result(int chunk, int generation, HeightfieldShape shape) {
    }

    private final PhysicsWorld world;
    private final HeightSource map;
    private final int chunkCells;
    private final double originX;
    private final double originY;
    private final double originZ;
    private final Executor executor;
    private final int chunksX;
    private final int chunksZ;
    private final HeightfieldShape[] shapes;
    private final RigidBody[] bodies;
    private final int[] generation;
    private final Queue<Result> results = new ConcurrentLinkedQueue<>();
    private final AtomicInteger pending = new AtomicInteger();
    private volatile double verticalScale = 1.0;

    /**
     * Erzeugt den Generator (ohne bereits Chunks zu bauen).
     *
     * @param world      Physikwelt, in der die statischen Körper angelegt werden
     * @param map        Höhenquelle des visuellen Terrains
     * @param chunkCells Zellen je Chunk-Seite (mindestens 1)
     * @param originX    Weltposition des Samples {@code (0, 0)} in X
     * @param originY    vertikaler Versatz des Terrains
     * @param originZ    Weltposition des Samples {@code (0, 0)} in Z
     * @param executor   Ausführung des asynchronen Chunk-Aufbaus
     */
    public TerrainColliderGenerator(PhysicsWorld world, HeightSource map, int chunkCells, double originX,
                                    double originY, double originZ, Executor executor) {
        if (chunkCells < 1) {
            throw new IllegalArgumentException("chunkCells must be >= 1");
        }
        this.world = Objects.requireNonNull(world, "world");
        this.map = Objects.requireNonNull(map, "map");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.chunkCells = chunkCells;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.chunksX = ceilDiv(map.samplesX() - 1, chunkCells);
        this.chunksZ = ceilDiv(map.samplesZ() - 1, chunkCells);
        this.shapes = new HeightfieldShape[chunksX * chunksZ];
        this.bodies = new RigidBody[chunksX * chunksZ];
        this.generation = new int[chunksX * chunksZ];
    }

    private static int ceilDiv(int a, int b) {
        return (a + b - 1) / b;
    }

    /**
     * Anzahl Chunks in X.
     *
     * @return Chunks je Zeile
     */
    public int chunksX() {
        return chunksX;
    }

    /**
     * Anzahl Chunks in Z.
     *
     * @return Chunks je Spalte
     */
    public int chunksZ() {
        return chunksZ;
    }

    /**
     * Aktuelle vertikale Skalierung.
     *
     * @return Faktor auf die Heightmap-Werte
     */
    public double verticalScale() {
        return verticalScale;
    }

    /**
     * Startet den asynchronen Aufbau aller Chunks (Aufrufer-Thread).
     */
    public void start() {
        for (int i = 0; i < shapes.length; i++) {
            submit(i);
        }
    }

    /**
     * Setzt die vertikale Skalierung des visuellen Terrains und baut alle Chunks neu.
     *
     * @param scale neuer Faktor (positiv)
     */
    public void setVerticalScale(double scale) {
        if (!(scale > 0.0)) {
            throw new IllegalArgumentException("scale must be positive");
        }
        this.verticalScale = scale;
        start();
    }

    /**
     * Meldet geänderte Rasterpunkte (Editor-Delta) und baut die betroffenen Chunks neu.
     *
     * @param x0 erster Samplespalte
     * @param z0 erste Samplezeile
     * @param w  Breite in Samples
     * @param h  Höhe in Samples
     */
    public void heightsChanged(int x0, int z0, int w, int h) {
        int cx0 = Math.max(0, (x0 - 1) / chunkCells);
        int cz0 = Math.max(0, (z0 - 1) / chunkCells);
        int cx1 = Math.min(chunksX - 1, (x0 + w) / chunkCells);
        int cz1 = Math.min(chunksZ - 1, (z0 + h) / chunkCells);
        for (int cz = cz0; cz <= cz1; cz++) {
            for (int cx = cx0; cx <= cx1; cx++) {
                submit(cz * chunksX + cx);
            }
        }
    }

    private void submit(int chunk) {
        int gen = ++generation[chunk];
        pending.incrementAndGet();
        double scale = verticalScale;
        executor.execute(() -> {
            HeightfieldShape shape = null;
            try {
                shape = buildShape(chunk, scale);
            } finally {
                results.add(new Result(chunk, gen, shape));
            }
        });
    }

    private HeightfieldShape buildShape(int chunk, double scale) {
        int cx = chunk % chunksX;
        int cz = chunk / chunksX;
        int x0 = cx * chunkCells;
        int z0 = cz * chunkCells;
        int w = Math.min(chunkCells, map.samplesX() - 1 - x0) + 1;
        int h = Math.min(chunkCells, map.samplesZ() - 1 - z0) + 1;
        float[] heights = new float[w * h];
        map.readRect(x0, z0, w, h, heights);
        for (int i = 0; i < heights.length; i++) {
            heights[i] = (float) (heights[i] * scale);
        }
        return new HeightfieldShape(w, h, map.spacing(), heights, false);
    }

    /**
     * Legt fertig gebaute Chunks als statische Körper an (Physik-Thread).
     *
     * @param maxChunks Obergrenze je Aufruf (Frame-Budget)
     * @return Anzahl in der Welt angelegter bzw. ersetzter Körper
     */
    public int integrate(int maxChunks) {
        int done = 0;
        Result r;
        while (done < maxChunks && (r = results.poll()) != null) {
            pending.decrementAndGet();
            if (r.generation() != generation[r.chunk()] || r.shape() == null) {
                continue;
            }
            if (bodies[r.chunk()] != null) {
                world.removeBody(bodies[r.chunk()]);
            }
            int cx = r.chunk() % chunksX;
            int cz = r.chunk() / chunksX;
            Vec3 pos = new Vec3(originX + cx * chunkCells * map.spacing(), originY,
                    originZ + cz * chunkCells * map.spacing());
            shapes[r.chunk()] = r.shape();
            bodies[r.chunk()] = world.createBody(r.shape(), 0.0, pos, Quat.IDENTITY);
            done++;
        }
        return done;
    }

    /**
     * Gibt an, ob alle angeforderten Chunks gebaut und integriert wurden.
     *
     * @return {@code true}, wenn nichts mehr aussteht
     */
    public boolean isComplete() {
        return pending.get() == 0;
    }

    /**
     * Körper eines Chunks.
     *
     * @param cx Chunk-Spalte
     * @param cz Chunk-Zeile
     * @return Körper oder {@code null}, solange nicht integriert
     */
    public RigidBody body(int cx, int cz) {
        return bodies[cz * chunksX + cx];
    }

    /**
     * Anzahl integrierter Chunk-Körper.
     *
     * @return Zahl nicht-{@code null} Körper
     */
    public int bodyCount() {
        int n = 0;
        for (RigidBody b : bodies) {
            if (b != null) {
                n++;
            }
        }
        return n;
    }

    /**
     * Höhe des physikalischen Heightfields an einer Weltposition.
     *
     * @param worldX Welt X
     * @param worldZ Welt Z
     * @return Höhe (Welt Y) oder {@code NaN} außerhalb oder in nicht integrierten Chunks
     */
    public double heightAt(double worldX, double worldZ) {
        double lx = worldX - originX;
        double lz = worldZ - originZ;
        double chunkSize = chunkCells * map.spacing();
        int cx = (int) Math.min(chunksX - 1, Math.max(0, Math.floor(lx / chunkSize)));
        int cz = (int) Math.min(chunksZ - 1, Math.max(0, Math.floor(lz / chunkSize)));
        HeightfieldShape shape = shapes[cz * chunksX + cx];
        if (shape == null) {
            return Double.NaN;
        }
        return originY + shape.heightAt(lx - cx * chunkSize, lz - cz * chunkSize);
    }
}
