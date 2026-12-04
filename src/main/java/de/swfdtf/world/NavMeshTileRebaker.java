package de.swfdtf.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Asynchrones Neu-Voxelisieren einzelner NavMesh-Kacheln zur Laufzeit ({@code #4437}).
 *
 * <p>Die Welt ist in {@value #TILE_SIZE}-m-Kacheln unterteilt. Bei Zerstörung oder Bauplatzierung markiert der
 * Hauptthread den betroffenen Bereich ({@link #invalidate}); die zugehörigen Kacheln werden auf einem übergebenen
 * Worker-{@link Executor} mit {@link NavMeshBuilder} neu gebaut. Das Ergebnis entsteht im Hintergrundpuffer und wird
 * per einzelnem {@code volatile}-Schreibzugriff als Vordergrundpuffer veröffentlicht (Doppelpuffer-Swap): Leser im
 * Hauptthread sehen entweder die alte oder die neue Kachel, nie einen Zwischenzustand, und werden nie blockiert.
 * Überholte Aufträge (neuere Anforderung derselben Kachel) werden verworfen.</p>
 *
 * <p>Vereinfachung gegenüber Recast-Tiled-NavMeshes: jede Kachel wird unabhängig gebaut, ohne Rand-Padding und
 * ohne Portalverbindung zu Nachbarkacheln.</p>
 */
public final class NavMeshTileRebaker {

    /** Kantenlänge einer Kachel in Metern. */
    public static final float TILE_SIZE = 32.0f;

    /**
     * Dreiecksgeometrie einer Kachel.
     *
     * @param verts Vertices (x, y, z)
     * @param tris  Dreiecksindizes
     */
    public record TileGeometry(float[] verts, int[] tris) {
    }

    /** Liefert die Geometrie einer Kachel; wird auf dem Worker-Thread aufgerufen. */
    @FunctionalInterface
    public interface GeometrySource {

        /**
         * Liefert die Geometrie für den Bereich einer Kachel.
         *
         * @param minX Kachel-Minimum X (Meter)
         * @param minZ Kachel-Minimum Z (Meter)
         * @param maxX Kachel-Maximum X (Meter)
         * @param maxZ Kachel-Maximum Z (Meter)
         * @return Geometrie; leer, wenn die Kachel keine Fläche enthält
         */
        TileGeometry geometry(float minX, float minZ, float maxX, float maxZ);
    }

    /**
     * Ergebnis eines Rebakes.
     *
     * @param tileX       Kachelindex X
     * @param tileZ       Kachelindex Z
     * @param published   {@code true}, wenn das Ergebnis veröffentlicht wurde ({@code false}: überholt)
     * @param workerNanos Rechenzeit auf dem Worker in Nanosekunden (Geometrie + Voxelisierung + Mesh)
     */
    public record Result(int tileX, int tileZ, boolean published, long workerNanos) {
    }

    private static final class Slot {
        private volatile PolyMesh front;
        private final AtomicLong requested = new AtomicLong();
        private final AtomicLong version = new AtomicLong();
    }

    private final NavMeshConfig config;
    private final GeometrySource source;
    private final Executor executor;
    private final Map<Long, Slot> slots = new ConcurrentHashMap<>();

    /**
     * Erzeugt den Rebaker.
     *
     * @param config   NavMesh-Parameter
     * @param source   Geometriequelle
     * @param executor Worker-Executor (Eigentümer ist der Aufrufer)
     */
    public NavMeshTileRebaker(NavMeshConfig config, GeometrySource source, Executor executor) {
        this.config = config;
        this.source = source;
        this.executor = executor;
    }

    /**
     * Fordert den Neuaufbau einer Kachel an; kehrt sofort zurück (nur ein atomarer Zähler und ein Task-Submit).
     *
     * @param tileX Kachelindex X
     * @param tileZ Kachelindex Z
     * @return Future mit dem Ergebnis
     */
    public CompletableFuture<Result> rebakeTile(int tileX, int tileZ) {
        Slot slot = slots.computeIfAbsent(key(tileX, tileZ), k -> new Slot());
        long generation = slot.requested.incrementAndGet();
        CompletableFuture<Result> future = new CompletableFuture<>();
        executor.execute(() -> {
            try {
                long t0 = System.nanoTime();
                float minX = tileX * TILE_SIZE;
                float minZ = tileZ * TILE_SIZE;
                TileGeometry geo = source.geometry(minX, minZ, minX + TILE_SIZE, minZ + TILE_SIZE);
                PolyMesh back = geo.verts().length < 9 ? null
                        : NavMeshBuilder.build(geo.verts(), geo.tris(), config);
                long nanos = System.nanoTime() - t0;
                boolean publish = slot.requested.get() == generation;
                if (publish) {
                    slot.front = back;
                    slot.version.incrementAndGet();
                }
                future.complete(new Result(tileX, tileZ, publish, nanos));
            } catch (RuntimeException | Error e) {
                future.completeExceptionally(e);
            }
        });
        return future;
    }

    /**
     * Markiert einen Weltbereich als verändert und baut alle berührten Kacheln neu.
     *
     * @param minX Minimum X (Meter)
     * @param minZ Minimum Z (Meter)
     * @param maxX Maximum X (Meter)
     * @param maxZ Maximum Z (Meter)
     * @return je betroffener Kachel ein Future
     */
    public List<CompletableFuture<Result>> invalidate(float minX, float minZ, float maxX, float maxZ) {
        int x0 = (int) Math.floor(minX / TILE_SIZE);
        int x1 = (int) Math.floor(maxX / TILE_SIZE);
        int z0 = (int) Math.floor(minZ / TILE_SIZE);
        int z1 = (int) Math.floor(maxZ / TILE_SIZE);
        List<CompletableFuture<Result>> out = new ArrayList<>();
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                out.add(rebakeTile(x, z));
            }
        }
        return out;
    }

    /**
     * Aktuell veröffentlichtes Mesh einer Kachel (lock-frei, für den Hauptthread).
     *
     * @param tileX Kachelindex X
     * @param tileZ Kachelindex Z
     * @return Mesh oder {@code null}, wenn noch nichts gebaut wurde oder die Kachel leer ist
     */
    public PolyMesh mesh(int tileX, int tileZ) {
        Slot slot = slots.get(key(tileX, tileZ));
        return slot == null ? null : slot.front;
    }

    /**
     * Anzahl der Swaps einer Kachel.
     *
     * @param tileX Kachelindex X
     * @param tileZ Kachelindex Z
     * @return Version (0 = nie veröffentlicht)
     */
    public long version(int tileX, int tileZ) {
        Slot slot = slots.get(key(tileX, tileZ));
        return slot == null ? 0L : slot.version.get();
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }
}
