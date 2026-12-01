package de.swfdtf.ecs;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Isolierte ECS-Welt mit eigenem Scheduler und eigenem ID-Raum ({@code #3451}), z. B. Hauptszene, Minigame,
 * UI-Preview oder Background-Simulation.
 *
 * <p>Jede Instanz besitzt eine eigene {@link EcsWorld} (Entity-Registry, Chunk-Pool, Ressourcen) mit eigener
 * ID-Raum-Nummer und eine eigene {@link PhasePipeline}. Es gibt keinen statischen, geteilten Zustand: Welten
 * verschiedener Instanzen teilen weder Objekte noch Locks. Handles einer Welt tragen deren ID-Raum im Flag-Byte und
 * gelten in jeder anderen Welt als nicht lebendig ({@link EcsWorld#isAlive(long)}).</p>
 *
 * <p>{@link #tickParallel(double, int, IsolatedWorld...)} tickt mehrere Welten gleichzeitig auf je einem eigenen
 * Plattform-Thread; zwischen den Welten gibt es während der Ticks keinerlei Synchronisation (erst der abschließende
 * {@link Thread#join()} im aufrufenden Thread).</p>
 */
public final class IsolatedWorld implements AutoCloseable {

    private final String name;
    private final EcsWorld world;
    private final PhasePipeline pipeline = new PhasePipeline();
    private long ticks;

    /**
     * Erzeugt eine isolierte Welt.
     *
     * @param name        Name (z. B. {@code "main"}, {@code "minigame"})
     * @param idSpace     ID-Raum-Nummer ({@code 1..}{@link EcsWorld#MAX_ID_SPACE}; je Welt eindeutig)
     * @param maxEntities maximale Anzahl Entity-Slots
     * @throws IllegalArgumentException bei ungültigem ID-Raum oder Kapazität
     */
    public IsolatedWorld(String name, int idSpace, int maxEntities) {
        this.name = Objects.requireNonNull(name, "name");
        if (idSpace < 1) {
            throw new IllegalArgumentException("isolated worlds need an idSpace >= 1, got " + idSpace);
        }
        this.world = new EcsWorld(maxEntities, idSpace);
    }

    /**
     * Liefert den Namen.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Liefert die ID-Raum-Nummer.
     *
     * @return ID-Raum
     */
    public int idSpace() {
        return world.idSpace();
    }

    /**
     * Liefert die eigene ECS-Welt.
     *
     * @return Welt
     */
    public EcsWorld world() {
        return world;
    }

    /**
     * Liefert den eigenen Scheduler (Phasen-Pipeline).
     *
     * @return Pipeline
     */
    public PhasePipeline pipeline() {
        return pipeline;
    }

    /**
     * Prüft, ob ein Handle aus dem ID-Raum dieser Welt stammt.
     *
     * @param handle Handle
     * @return {@code true}, wenn das Flag-Byte dem ID-Raum entspricht
     */
    public boolean owns(long handle) {
        return EntityHandle.flags(handle) == world.idSpace();
    }

    /**
     * Liefert die Anzahl ausgeführter Ticks.
     *
     * @return Ticks
     */
    public long ticks() {
        return ticks;
    }

    /**
     * Führt einen Tick sequentiell auf dem aufrufenden Thread aus (alle Phasen der eigenen Pipeline).
     *
     * @param deltaSeconds Zeitschritt
     */
    public void tick(double deltaSeconds) {
        pipeline.runSequential(world, deltaSeconds);
        ticks++;
    }

    /**
     * Tickt mehrere isolierte Welten parallel: jede Welt läuft {@code tickCount} Ticks auf einem eigenen Thread,
     * ohne Synchronisation mit den anderen Welten.
     *
     * @param deltaSeconds Zeitschritt je Tick
     * @param tickCount    Anzahl Ticks je Welt
     * @param worlds       Welten (paarweise verschieden, eindeutige ID-Räume)
     * @throws IllegalArgumentException bei doppelter Welt oder doppeltem ID-Raum
     * @throws IllegalStateException    wenn ein Tick fehlschlägt oder der Aufrufer unterbrochen wird
     */
    public static void tickParallel(double deltaSeconds, int tickCount, IsolatedWorld... worlds) {
        Set<Integer> spaces = new HashSet<>();
        for (IsolatedWorld w : worlds) {
            if (!spaces.add(w.idSpace())) {
                throw new IllegalArgumentException("duplicate world or idSpace " + w.idSpace());
            }
        }
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread[] threads = new Thread[worlds.length];
        for (int i = 0; i < worlds.length; i++) {
            IsolatedWorld w = worlds[i];
            threads[i] = new Thread(() -> {
                try {
                    for (int t = 0; t < tickCount; t++) {
                        w.tick(deltaSeconds);
                    }
                } catch (RuntimeException | Error e) {
                    failure.compareAndSet(null, e);
                }
            }, "world-" + w.name);
            threads[i].start();
        }
        try {
            for (Thread thread : threads) {
                thread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while ticking worlds", e);
        }
        Throwable error = failure.get();
        if (error != null) {
            throw new IllegalStateException("world tick failed", error);
        }
    }

    /**
     * Schließt die eigene ECS-Welt.
     */
    @Override
    public void close() {
        world.close();
    }
}
