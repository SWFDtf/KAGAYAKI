package de.swfdtf.ecs;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Executor;

/**
 * Deterministische System-Phasen-Pipeline ({@code #3437}).
 *
 * <p>Systeme werden einer festen {@link SystemPhase} zugeordnet. {@link #run(EcsWorld, double, Executor)} führt die
 * Stufen strikt in Enum-Reihenfolge aus; innerhalb einer Stufe plant ein {@link SystemScheduler} Parallel-Batches.
 * Nach jeder Stufe folgt eine explizite Sync-Barriere: Der Scheduler-Lauf kehrt erst nach dem Join aller Systeme
 * zurück, danach werden die {@link CommandBuffer} der Stufe deterministisch (System-Registrierungsreihenfolge)
 * in die Welt geflusht. Strukturelle Änderungen einer Stufe sind damit erst in der nächsten Stufe sichtbar.</p>
 *
 * <p>Jedes System einer Stufe besitzt einen eigenen Puffer (Single-Writer) und erreicht ihn während seines
 * {@code update} über {@link #commands()}.</p>
 */
public final class PhasePipeline {

    /**
     * Beobachter der Sync-Barrieren (z. B. für Profiling oder Tests).
     */
    @FunctionalInterface
    public interface BarrierListener {

        /**
         * Wird nach Join und CommandBuffer-Flush einer Stufe aufgerufen.
         *
         * @param phase           abgeschlossene Stufe
         * @param flushedCommands Anzahl geflushter Kommandos
         * @param spawned         echte Handles der in dieser Stufe aufgezeichneten Spawns
         */
        void onBarrier(SystemPhase phase, int flushedCommands, long[] spawned);
    }

    private final Map<SystemPhase, Stage> stages = new EnumMap<>(SystemPhase.class);
    private final ThreadLocal<CommandBuffer> current = new ThreadLocal<>();
    private BarrierListener listener;

    /**
     * Erzeugt eine leere Pipeline.
     */
    public PhasePipeline() {
        for (SystemPhase phase : SystemPhase.values()) {
            stages.put(phase, new Stage());
        }
    }

    /**
     * Registriert ein System mit Zugriffen aus seinen Annotationen ({@link Read}, {@link Write} …).
     *
     * @param phase  Stufe
     * @param system System
     * @return diese Pipeline
     * @throws IllegalArgumentException bei doppeltem Systemnamen in derselben Stufe
     */
    public PhasePipeline add(SystemPhase phase, EcsSystem system) {
        Set<String>[] access = SystemScheduler.annotatedAccess(system);
        return add(phase, system, access[0], access[1]);
    }

    /**
     * Registriert ein System mit programmatisch deklarierten Zugriffen.
     *
     * @param phase  Stufe
     * @param system System
     * @param reads  gelesene Komponenten
     * @param writes geschriebene Komponenten
     * @return diese Pipeline
     * @throws IllegalArgumentException bei doppeltem Systemnamen in derselben Stufe
     */
    public PhasePipeline add(SystemPhase phase, EcsSystem system, Set<String> reads, Set<String> writes) {
        Stage stage = stages.get(Objects.requireNonNull(phase, "phase"));
        for (Registration registration : stage.systems) {
            if (registration.system.name().equals(system.name())) {
                throw new IllegalArgumentException("duplicate system name in " + phase + ": " + system.name());
            }
        }
        stage.systems.add(new Registration(system, new TreeSet<>(reads), new TreeSet<>(writes)));
        stage.schedule = null;
        return this;
    }

    /**
     * Erzwingt innerhalb einer Stufe, dass {@code system} nach {@code predecessor} läuft.
     *
     * @param phase       Stufe
     * @param system      später laufendes System
     * @param predecessor früher laufendes System
     * @return diese Pipeline
     */
    public PhasePipeline runAfter(SystemPhase phase, String system, String predecessor) {
        Stage stage = stages.get(phase);
        stage.order.add(new String[] {predecessor, system});
        stage.schedule = null;
        return this;
    }

    /**
     * Setzt den Barrieren-Beobachter.
     *
     * @param barrierListener Beobachter oder {@code null}
     * @return diese Pipeline
     */
    public PhasePipeline onBarrier(BarrierListener barrierListener) {
        this.listener = barrierListener;
        return this;
    }

    /**
     * Liefert den Kommandopuffer des gerade auf diesem Thread laufenden Systems.
     *
     * @return Puffer
     * @throws IllegalStateException außerhalb eines von der Pipeline ausgeführten {@code update}
     */
    public CommandBuffer commands() {
        CommandBuffer buffer = current.get();
        if (buffer == null) {
            throw new IllegalStateException("commands() is only available inside a pipeline system update");
        }
        return buffer;
    }

    /**
     * Liefert die Systemnamen einer Stufe in Registrierungsreihenfolge.
     *
     * @param phase Stufe
     * @return Systemnamen
     */
    public List<String> systems(SystemPhase phase) {
        List<String> names = new ArrayList<>();
        for (Registration registration : stages.get(phase).systems) {
            names.add(registration.system.name());
        }
        return names;
    }

    /**
     * Führt alle Stufen sequentiell auf dem aufrufenden Thread aus.
     *
     * @param world        Welt
     * @param deltaSeconds Zeitschritt
     */
    public void runSequential(EcsWorld world, double deltaSeconds) {
        run(world, deltaSeconds, null);
    }

    /**
     * Führt alle Stufen strikt in {@link SystemPhase}-Reihenfolge aus; nach jeder Stufe Join + Flush.
     *
     * @param world        Welt
     * @param deltaSeconds Zeitschritt
     * @param executor     Executor für Parallel-Batches oder {@code null} für sequentielle Ausführung
     * @throws java.util.concurrent.CompletionException wenn ein System fehlschlägt
     */
    public void run(EcsWorld world, double deltaSeconds, Executor executor) {
        for (SystemPhase phase : SystemPhase.values()) {
            Stage stage = stages.get(phase);
            if (!stage.systems.isEmpty()) {
                SystemScheduler.Schedule schedule = stage.schedule();
                if (executor == null) {
                    schedule.runSequential(world, deltaSeconds);
                } else {
                    schedule.run(world, deltaSeconds, executor);
                }
            }
            // Sync-Barriere: alle Systeme der Stufe sind beendet (Join im Scheduler) -> deterministischer Flush.
            int pending = stage.buffers == null ? 0 : stage.buffers.pendingCommands();
            long[] spawned = stage.buffers == null ? new long[0] : stage.buffers.flush(world);
            if (listener != null) {
                listener.onBarrier(phase, pending, spawned);
            }
        }
    }

    private final class Stage {
        private final List<Registration> systems = new ArrayList<>();
        private final List<String[]> order = new ArrayList<>();
        private SystemScheduler.Schedule schedule;
        private CommandBufferSet buffers;

        SystemScheduler.Schedule schedule() {
            if (schedule == null) {
                buffers = new CommandBufferSet(systems.size());
                SystemScheduler scheduler = new SystemScheduler();
                for (int i = 0; i < systems.size(); i++) {
                    Registration registration = systems.get(i);
                    CommandBuffer buffer = buffers.forWorker(i);
                    EcsSystem inner = registration.system;
                    scheduler.add(new BoundSystem(inner, buffer), registration.reads, registration.writes);
                }
                for (String[] edge : order) {
                    scheduler.runAfter(edge[1], edge[0]);
                }
                schedule = scheduler.build();
            }
            return schedule;
        }
    }

    private final class BoundSystem implements EcsSystem {
        private final EcsSystem inner;
        private final CommandBuffer buffer;

        BoundSystem(EcsSystem inner, CommandBuffer buffer) {
            this.inner = inner;
            this.buffer = buffer;
        }

        @Override
        public void update(EcsWorld world, double deltaSeconds) {
            CommandBuffer previous = current.get();
            current.set(buffer);
            try {
                inner.update(world, deltaSeconds);
            } finally {
                if (previous == null) {
                    current.remove();
                } else {
                    current.set(previous);
                }
            }
        }

        @Override
        public String name() {
            return inner.name();
        }
    }

    private record Registration(EcsSystem system, Set<String> reads, Set<String> writes) {
    }
}
