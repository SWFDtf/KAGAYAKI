package de.swfdtf.world;

import de.swfdtf.assets.AssetIoScheduler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

/**
 * Asynchroner Streaming-Scheduler der WorldPartition ({@code #3822}).
 *
 * <p>Ablauf je Zelle: {@code UNLOADED → LOADING → LOADED → ACTIVATING → ACTIVE}. Abhängigkeiten (gemeinsam genutzte
 * Assets) werden je Schlüssel genau einmal geladen und referenzgezählt; die Zellnutzlast wird erst geladen, wenn alle
 * Abhängigkeiten der Zelle vorliegen. Sämtliches Laden läuft auf virtuellen Threads (oder einem übergebenen
 * {@link Executor}); der Hauptthread blockiert nie. Die Aktivierung (z. B. Entities anlegen, Puffer hochladen) ist in
 * kleine {@link ActivationTask#step() Schritte} zerlegt und wird pro Frame nur so lange ausgeführt, bis das
 * Frame-Budget aufgebraucht ist.</p>
 *
 * <p>{@link #update(double, double, double)} und alle Abfragen sind nur aus dem Hauptthread aufzurufen.</p>
 *
 * @param <P> Typ der Zellnutzlast
 */
public final class WorldStreamingScheduler<P> implements AutoCloseable {

    /** Standard-Frame-Budget für die Aktivierung: 1 ms. */
    public static final long DEFAULT_FRAME_BUDGET_NANOS = 1_000_000L;

    /**
     * Lädt eine Abhängigkeit (läuft im Hintergrund).
     */
    @FunctionalInterface
    public interface DependencyLoader {
        /**
         * Lädt das Asset zum Schlüssel.
         *
         * @param key Asset-Schlüssel
         * @return geladenes Asset (nicht {@code null})
         * @throws Exception bei Ladefehlern
         */
        Object load(String key) throws Exception;
    }

    /**
     * Lädt die Nutzlast einer Zelle (läuft im Hintergrund, nachdem alle Abhängigkeiten vorliegen).
     *
     * @param <P> Typ der Zellnutzlast
     */
    @FunctionalInterface
    public interface CellLoader<P> {
        /**
         * Lädt die Zellnutzlast.
         *
         * @param cell         Zelle
         * @param dependencies geladene Abhängigkeiten in Deklarationsreihenfolge
         * @return Nutzlast (nicht {@code null})
         * @throws Exception bei Ladefehlern
         */
        P load(WorldGridCell cell, Map<String, Object> dependencies) throws Exception;
    }

    /**
     * Beginnt die Aktivierung einer geladenen Zelle im Hauptthread.
     *
     * @param <P> Typ der Zellnutzlast
     */
    @FunctionalInterface
    public interface CellActivator<P> {
        /**
         * Erzeugt die schrittweise Aktivierungsaufgabe.
         *
         * @param cell    Zelle
         * @param payload geladene Nutzlast
         * @return Aktivierungsaufgabe
         */
        ActivationTask begin(WorldGridCell cell, P payload);
    }

    /**
     * Schrittweise Aktivierung; ein Schritt sollte deutlich unter dem Frame-Budget bleiben.
     */
    @FunctionalInterface
    public interface ActivationTask {
        /**
         * Führt einen kleinen Arbeitsschritt aus.
         *
         * @return {@code true}, wenn die Aktivierung abgeschlossen ist
         */
        boolean step();
    }

    /**
     * Gibt eine (teilweise) aktivierte Zelle im Hauptthread wieder frei.
     *
     * @param <P> Typ der Zellnutzlast
     */
    @FunctionalInterface
    public interface CellUnloader<P> {
        /**
         * Entlädt die Zelle.
         *
         * @param cell    Zelle
         * @param payload Nutzlast
         */
        void unload(WorldGridCell cell, P payload);
    }

    private record Completion(int cell, int generation, Object payload, Throwable error) {
    }

    private static final class DependencyEntry {
        private final CompletableFuture<Object> future;
        private int references;

        private DependencyEntry(CompletableFuture<Object> future) {
            this.future = future;
        }
    }

    private final WorldPartitionGrid grid;
    private final DependencyLoader dependencyLoader;
    private final CellLoader<P> cellLoader;
    private final CellActivator<P> activator;
    private final CellUnloader<P> unloader;
    private final double loadRadius;
    private final double unloadRadius;
    private double lookAheadDistance;
    private double coneCosine;
    private double velX;
    private double velY;
    private double velZ;
    private long unloads;
    private final long frameBudgetNanos;
    private final Executor executor;
    private final ExecutorService ownedExecutor;

    private final int[] generation;
    private final Object[] payloads;
    private final Throwable[] errors;
    private final Map<String, DependencyEntry> dependencyEntries = new HashMap<>();
    private final ConcurrentLinkedQueue<Completion> completions = new ConcurrentLinkedQueue<>();
    private final ArrayDeque<Integer> activationQueue = new ArrayDeque<>();
    private final List<WorldGridCell> tracked = new ArrayList<>();
    private final List<WorldGridCell> scratch = new ArrayList<>();
    private final AtomicLong dependencyLoads = new AtomicLong();
    private final AtomicLong cellLoads = new AtomicLong();

    private int currentCell = -1;
    private ActivationTask currentTask;
    private long frames;
    private long lastUpdateNanos;
    private long maxUpdateNanos;
    private long activationSteps;
    private int activeCells;
    private boolean closed;

    /**
     * Erzeugt einen Scheduler mit eigenem Virtual-Thread-Executor.
     *
     * @param grid             Raster
     * @param dependencyLoader Lader für Abhängigkeiten
     * @param cellLoader       Lader für Zellnutzlasten
     * @param activator        Aktivierung im Hauptthread
     * @param unloader         Entladen im Hauptthread
     * @param loadRadius       Zellen innerhalb dieses Radius werden gestreamt
     * @param unloadRadius     Zellen außerhalb dieses Radius werden entladen ({@code >= loadRadius}, Hysterese)
     * @param frameBudgetNanos Aktivierungsbudget pro Frame in Nanosekunden
     */
    public WorldStreamingScheduler(WorldPartitionGrid grid, DependencyLoader dependencyLoader,
                                   CellLoader<P> cellLoader, CellActivator<P> activator, CellUnloader<P> unloader,
                                   double loadRadius, double unloadRadius, long frameBudgetNanos) {
        this(grid, dependencyLoader, cellLoader, activator, unloader, loadRadius, unloadRadius, frameBudgetNanos,
                null);
    }

    /**
     * Erzeugt einen Scheduler mit frei wählbarem Executor.
     *
     * @param grid             Raster
     * @param dependencyLoader Lader für Abhängigkeiten
     * @param cellLoader       Lader für Zellnutzlasten
     * @param activator        Aktivierung im Hauptthread
     * @param unloader         Entladen im Hauptthread
     * @param loadRadius       Zellen innerhalb dieses Radius werden gestreamt
     * @param unloadRadius     Zellen außerhalb dieses Radius werden entladen ({@code >= loadRadius}, Hysterese)
     * @param frameBudgetNanos Aktivierungsbudget pro Frame in Nanosekunden ({@code > 0})
     * @param executor         Executor für das Laden; {@code null} = eigener Virtual-Thread-Executor
     * @throws IllegalArgumentException bei ungültigen Radien oder Budget
     */
    public WorldStreamingScheduler(WorldPartitionGrid grid, DependencyLoader dependencyLoader,
                                   CellLoader<P> cellLoader, CellActivator<P> activator, CellUnloader<P> unloader,
                                   double loadRadius, double unloadRadius, long frameBudgetNanos, Executor executor) {
        this.grid = Objects.requireNonNull(grid, "grid");
        this.dependencyLoader = Objects.requireNonNull(dependencyLoader, "dependencyLoader");
        this.cellLoader = Objects.requireNonNull(cellLoader, "cellLoader");
        this.activator = Objects.requireNonNull(activator, "activator");
        this.unloader = Objects.requireNonNull(unloader, "unloader");
        if (!(loadRadius >= 0.0) || !(unloadRadius >= loadRadius) || frameBudgetNanos <= 0) {
            throw new IllegalArgumentException("ungültige Radien oder Budget");
        }
        this.loadRadius = loadRadius;
        this.unloadRadius = unloadRadius;
        this.frameBudgetNanos = frameBudgetNanos;
        if (executor == null) {
            this.ownedExecutor = Executors.newVirtualThreadPerTaskExecutor();
            this.executor = ownedExecutor;
        } else {
            this.ownedExecutor = null;
            this.executor = executor;
        }
        int n = grid.cellCount();
        this.generation = new int[n];
        this.payloads = new Object[n];
        this.errors = new Throwable[n];
    }

    /**
     * Adapter, der Abhängigkeiten über den Prioritäts-I/O-Planer der Asset-Pipeline liest
     * ({@link AssetIoScheduler#submitRead}); das Warten geschieht auf dem (virtuellen) Lade-Thread.
     *
     * @param io       I/O-Planer
     * @param priority Prioritätsklasse der Lesevorgänge
     * @param reads    liefert den Lesevorgang je Schlüssel
     * @return Abhängigkeitslader, der {@code byte[]} liefert
     */
    public static DependencyLoader assetIoDependencies(AssetIoScheduler io, AssetIoScheduler.Priority priority,
                                                       Function<String, AssetIoScheduler.IoRead> reads) {
        Objects.requireNonNull(io, "io");
        Objects.requireNonNull(priority, "priority");
        Objects.requireNonNull(reads, "reads");
        return key -> {
            try {
                return io.submitRead(priority, reads.apply(key)).get();
            } catch (ExecutionException e) {
                throw e.getCause() instanceof Exception ex ? ex : e;
            }
        };
    }

    /**
     * Aktualisiert das Streaming für die aktuelle Beobachterposition (einmal pro Frame im Hauptthread):
     * fordert neue Zellen an, entlädt entfernte, übernimmt fertige Ladevorgänge und aktiviert Zellen im Rahmen des
     * Frame-Budgets.
     *
     * @param px Beobachter X
     * @param py Beobachter Y
     * @param pz Beobachter Z
     * @throws IllegalStateException nach {@link #close()}
     */
    public void update(double px, double py, double pz) {
        update(px, py, pz, 0.0, 0.0, 0.0);
    }

    /**
     * Wie {@link #update(double, double, double)}, zusätzlich mit Geschwindigkeitsvektor des Beobachters für den
     * vorausschauenden Lade-Kegel ({@link #enableLookAhead}, {@code #3841}).
     *
     * @param px Beobachter X
     * @param py Beobachter Y
     * @param pz Beobachter Z
     * @param vx Geschwindigkeit X
     * @param vy Geschwindigkeit Y
     * @param vz Geschwindigkeit Z
     * @throws IllegalStateException nach {@link #close()}
     */
    public void update(double px, double py, double pz, double vx, double vy, double vz) {
        velX = vx;
        velY = vy;
        velZ = vz;
        if (closed) {
            throw new IllegalStateException("Scheduler geschlossen");
        }
        long start = System.nanoTime();
        frames++;
        requestCells(px, py, pz);
        requestConeCells(px, py, pz);
        unloadDistantCells(px, py, pz);
        drainCompletions();
        activateWithinBudget(start);
        long elapsed = System.nanoTime() - start;
        lastUpdateNanos = elapsed;
        if (elapsed > maxUpdateNanos) {
            maxUpdateNanos = elapsed;
        }
    }

    private void requestCells(double px, double py, double pz) {
        scratch.clear();
        grid.cellsWithin(px, py, pz, loadRadius, scratch);
        boolean planar = grid.isPlanar();
        scratch.removeIf(c -> c.state() != WorldGridCell.State.UNLOADED);
        if (scratch.size() > 1) {
            scratch.sort((a, b) -> Double.compare(a.distanceSquared(px, py, pz, planar),
                    b.distanceSquared(px, py, pz, planar)));
        }
        for (WorldGridCell cell : scratch) {
            requestCell(cell);
        }
    }

    /**
     * Aktiviert den vorausschauenden Lade-Kegel entlang des Geschwindigkeitsvektors: Zellen, deren Mittelpunkt im
     * Kegel mit Länge {@code distance} und halbem Öffnungswinkel {@code halfAngleRadians} liegt, werden zusätzlich zum
     * Laderadius angefordert. Entladen bleibt am (größeren) Entladeradius, daher entsteht beim Richtungswechsel
     * kein Thrashing ({@code #3841}).
     *
     * @param distance        Kegellänge ({@code 0 < distance <= unloadRadius})
     * @param halfAngleRadians halber Öffnungswinkel ({@code 0 < a <= PI/2})
     * @throws IllegalStateException    wenn {@code unloadRadius <= loadRadius} (keine Hysterese)
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public void enableLookAhead(double distance, double halfAngleRadians) {
        if (!(unloadRadius > loadRadius)) {
            throw new IllegalStateException("look-ahead requires unloadRadius > loadRadius");
        }
        if (!(distance > 0.0 && distance <= unloadRadius) || !(halfAngleRadians > 0.0
                && halfAngleRadians <= Math.PI / 2.0)) {
            throw new IllegalArgumentException("invalid cone");
        }
        this.lookAheadDistance = distance;
        this.coneCosine = Math.cos(halfAngleRadians);
    }

    private void requestConeCells(double px, double py, double pz) {
        double speed = Math.sqrt(velX * velX + velY * velY + velZ * velZ);
        if (lookAheadDistance <= 0.0 || speed < 1e-9) {
            return;
        }
        boolean planar = grid.isPlanar();
        double dirX = velX / speed;
        double dirY = planar ? 0.0 : velY / speed;
        double dirZ = velZ / speed;
        double dirLen = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        if (dirLen < 1e-9) {
            return;
        }
        dirX /= dirLen;
        dirY /= dirLen;
        dirZ /= dirLen;
        scratch.clear();
        grid.cellsWithin(px, py, pz, lookAheadDistance, scratch);
        scratch.removeIf(c -> c.state() != WorldGridCell.State.UNLOADED);
        for (WorldGridCell cell : scratch) {
            double dx = cell.centerX() - px;
            double dy = planar ? 0.0 : cell.centerY() - py;
            double dz = cell.centerZ() - pz;
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < cell.size() || (dx * dirX + dy * dirY + dz * dirZ) / len >= coneCosine) {
                requestCell(cell);
            }
        }
    }

    private void requestCell(WorldGridCell cell) {
        int idx = cell.index();
        int gen = ++generation[idx];
        errors[idx] = null;
        cell.setState(WorldGridCell.State.LOADING);
        tracked.add(cell);
        List<String> keys = cell.dependencies();
        List<CompletableFuture<Object>> futures = new ArrayList<>(keys.size());
        for (String key : keys) {
            futures.add(acquireDependency(key).future);
        }
        CompletableFuture.allOf(futures.toArray(new CompletableFuture<?>[0]))
                .thenApplyAsync(ignored -> {
                    Map<String, Object> deps = new LinkedHashMap<>();
                    for (int i = 0; i < keys.size(); i++) {
                        deps.put(keys.get(i), futures.get(i).join());
                    }
                    try {
                        cellLoads.incrementAndGet();
                        return Objects.requireNonNull(cellLoader.load(cell, deps), "Zellnutzlast");
                    } catch (RuntimeException e) {
                        throw e;
                    } catch (Exception e) {
                        throw new IllegalStateException("Zelle " + cell + " nicht ladbar", e);
                    }
                }, executor)
                .whenComplete((payload, error) -> completions.add(new Completion(idx, gen, payload, error)));
    }

    private DependencyEntry acquireDependency(String key) {
        DependencyEntry entry = dependencyEntries.get(key);
        if (entry == null) {
            CompletableFuture<Object> future = CompletableFuture.supplyAsync(() -> {
                try {
                    dependencyLoads.incrementAndGet();
                    return Objects.requireNonNull(dependencyLoader.load(key), "Abhängigkeit " + key);
                } catch (RuntimeException e) {
                    throw e;
                } catch (Exception e) {
                    throw new IllegalStateException("Abhängigkeit " + key + " nicht ladbar", e);
                }
            }, executor);
            entry = new DependencyEntry(future);
            dependencyEntries.put(key, entry);
        }
        entry.references++;
        return entry;
    }

    private void releaseDependencies(WorldGridCell cell) {
        for (String key : cell.dependencies()) {
            DependencyEntry entry = dependencyEntries.get(key);
            if (entry != null && --entry.references <= 0) {
                dependencyEntries.remove(key);
            }
        }
    }

    private void unloadDistantCells(double px, double py, double pz) {
        double r2 = unloadRadius * unloadRadius;
        boolean planar = grid.isPlanar();
        for (int i = tracked.size() - 1; i >= 0; i--) {
            WorldGridCell cell = tracked.get(i);
            if (cell.distanceSquared(px, py, pz, planar) > r2) {
                unloadCell(cell);
                int last = tracked.size() - 1;
                tracked.set(i, tracked.get(last));
                tracked.remove(last);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void unloadCell(WorldGridCell cell) {
        int idx = cell.index();
        WorldGridCell.State state = cell.state();
        unloads++;
        generation[idx]++;
        if (state == WorldGridCell.State.ACTIVE || state == WorldGridCell.State.ACTIVATING) {
            unloader.unload(cell, (P) payloads[idx]);
        }
        if (state == WorldGridCell.State.ACTIVE) {
            activeCells--;
        }
        if (idx == currentCell) {
            currentCell = -1;
            currentTask = null;
        }
        if (state == WorldGridCell.State.LOADED) {
            activationQueue.remove(idx);
        }
        payloads[idx] = null;
        releaseDependencies(cell);
        cell.setState(WorldGridCell.State.UNLOADED);
    }

    private void drainCompletions() {
        Completion c;
        while ((c = completions.poll()) != null) {
            if (c.generation() != generation[c.cell()]) {
                continue;
            }
            WorldGridCell cell = grid.cellAt(c.cell());
            if (c.error() != null) {
                Throwable cause = c.error();
                while (cause instanceof CompletionException && cause.getCause() != null) {
                    cause = cause.getCause();
                }
                errors[c.cell()] = cause;
                cell.setState(WorldGridCell.State.FAILED);
                continue;
            }
            payloads[c.cell()] = c.payload();
            cell.setState(WorldGridCell.State.LOADED);
            activationQueue.add(c.cell());
        }
    }

    @SuppressWarnings("unchecked")
    private void activateWithinBudget(long frameStart) {
        while (true) {
            if (currentTask == null) {
                Integer next = activationQueue.poll();
                if (next == null) {
                    return;
                }
                WorldGridCell cell = grid.cellAt(next);
                currentCell = next;
                cell.setState(WorldGridCell.State.ACTIVATING);
                currentTask = Objects.requireNonNull(activator.begin(cell, (P) payloads[next]), "ActivationTask");
            }
            activationSteps++;
            if (currentTask.step()) {
                grid.cellAt(currentCell).setState(WorldGridCell.State.ACTIVE);
                activeCells++;
                currentTask = null;
                currentCell = -1;
            }
            if (System.nanoTime() - frameStart >= frameBudgetNanos) {
                return;
            }
        }
    }

    /**
     * Anzahl vollständig aktiver Zellen.
     *
     * @return aktive Zellen
     */
    public int activeCellCount() {
        return activeCells;
    }

    /**
     * Anzahl der Zellen in einem Zustand.
     *
     * @param state Zustand
     * @return Anzahl
     */
    public int countInState(WorldGridCell.State state) {
        int n = 0;
        for (WorldGridCell c : grid.cells()) {
            if (c.state() == state) {
                n++;
            }
        }
        return n;
    }

    /**
     * Ob nichts mehr lädt und keine Aktivierung aussteht.
     *
     * @return {@code true} im Ruhezustand
     */
    public boolean isIdle() {
        return currentTask == null && activationQueue.isEmpty() && completions.isEmpty()
                && countInState(WorldGridCell.State.LOADING) == 0;
    }

    /**
     * Ladefehler einer Zelle im Zustand {@link WorldGridCell.State#FAILED}.
     *
     * @param cell Zelle
     * @return Fehler oder {@code null}
     */
    public Throwable error(WorldGridCell cell) {
        return errors[cell.index()];
    }

    /**
     * Anzahl tatsächlich ausgeführter Abhängigkeits-Ladevorgänge (gemeinsame Abhängigkeiten zählen einmal).
     *
     * @return Anzahl
     */
    public long dependencyLoadCount() {
        return dependencyLoads.get();
    }

    /**
     * Anzahl bisher entladener (bzw. verworfener) Zellen.
     *
     * @return Anzahl
     */
    public long unloadCount() {
        return unloads;
    }

    /**
     * Anzahl ausgeführter Zell-Ladevorgänge.
     *
     * @return Anzahl
     */
    public long cellLoadCount() {
        return cellLoads.get();
    }

    /**
     * Anzahl aktuell referenzierter Abhängigkeiten.
     *
     * @return Anzahl
     */
    public int residentDependencyCount() {
        return dependencyEntries.size();
    }

    /**
     * Anzahl bisheriger {@link #update}-Aufrufe.
     *
     * @return Frames
     */
    public long frameCount() {
        return frames;
    }

    /**
     * Hauptthread-Zeit des letzten {@link #update}-Aufrufs.
     *
     * @return Nanosekunden
     */
    public long lastUpdateNanos() {
        return lastUpdateNanos;
    }

    /**
     * Längste Hauptthread-Zeit eines {@link #update}-Aufrufs.
     *
     * @return Nanosekunden
     */
    public long maxUpdateNanos() {
        return maxUpdateNanos;
    }

    /**
     * Anzahl ausgeführter Aktivierungsschritte.
     *
     * @return Schritte
     */
    public long activationStepCount() {
        return activationSteps;
    }

    /**
     * Konfiguriertes Frame-Budget.
     *
     * @return Nanosekunden
     */
    public long frameBudgetNanos() {
        return frameBudgetNanos;
    }

    /**
     * Beendet den eigenen Executor (laufende Ladevorgänge werden unterbrochen); ein übergebener Executor bleibt
     * unberührt.
     */
    @Override
    public void close() {
        closed = true;
        if (ownedExecutor != null) {
            ownedExecutor.shutdownNow();
        }
    }
}
