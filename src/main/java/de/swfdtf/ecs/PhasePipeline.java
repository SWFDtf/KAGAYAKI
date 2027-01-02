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
 * {@code update} über {@link #commands()}. Über {@link #replace(SystemPhase, EcsSystem)} lassen sich Systeme zur
 * Laufzeit (auch zwischen Phasen im laufenden Frame, {@code #3454}) ohne Verlust der Registrierungsreihenfolge
 * austauschen.</p>
 */
public final class PhasePipeline {

    /**
     * Beobachter der Sync-Barrieren (z. B. für Profiling, Hot-Reload oder Tests).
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
     * Registriert ein System mit Zugriffen aus seinen Annotationen ({@link Read}, {@link Write} …) bzw. statischen
     * Metadaten bei {@link DeclarativeEcsSystem}.
     *
     * @param phase  Stufe
     * @param system System
     * @return diese Pipeline
     * @throws IllegalArgumentException bei doppeltem Systemnamen in derselben Stufe
     */
    public PhasePipeline add(SystemPhase phase, EcsSystem system) {
        Objects.requireNonNull(system, "system must not be null");
        if (system instanceof DeclarativeEcsSystem declared) {
            add(phase, declared, new TreeSet<>(declared.reads()), new TreeSet<>(declared.writes()));
            Stage stage = stages.get(phase);
            for (String predecessor : declared.runsAfter()) {
                stage.declarativeOrder.add(new DeclarativeEdge(declared.name(), predecessor, declared.name()));
            }
            for (String successor : declared.runsBefore()) {
                stage.declarativeOrder.add(new DeclarativeEdge(declared.name(), declared.name(), successor));
            }
            stage.invalidate();
            return this;
        }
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
        Objects.requireNonNull(system, "system must not be null");
        for (Registration registration : stage.systems) {
            if (registration.system.name().equals(system.name())) {
                throw new IllegalArgumentException("duplicate system name in " + phase + ": " + system.name());
            }
        }
        stage.systems.add(new Registration(system, new TreeSet<>(reads), new TreeSet<>(writes)));
        stage.invalidate();
        return this;
    }

    /**
     * Ersetzt ein bestehendes System desselben Namens in-place (Hot-Reload, {@code #3454}). Bleiben Zugriffe und
     * Ordnungskanten unverändert, wird die Instanz in O(1) ohne Schedule-Neuaufbau getauscht; alle Referenzen auf
     * die vorherige Systeminstanz werden sofort gelöst.
     *
     * @param phase  Stufe
     * @param system neues System mit demselben Namen
     * @return diese Pipeline
     * @throws IllegalArgumentException wenn kein System dieses Namens in der Stufe registriert ist
     */
    public PhasePipeline replace(SystemPhase phase, EcsSystem system) {
        Objects.requireNonNull(system, "system must not be null");
        if (system instanceof DeclarativeEcsSystem declared) {
            return replaceDeclarative(phase, declared);
        }
        Set<String>[] access = SystemScheduler.annotatedAccess(system);
        return replace(phase, system, access[0], access[1]);
    }

    /**
     * Ersetzt ein bestehendes System desselben Namens mit explizit deklarierten Zugriffen ({@code #3454}).
     *
     * @param phase  Stufe
     * @param system neues System
     * @param reads  gelesene Komponenten
     * @param writes geschriebene Komponenten
     * @return diese Pipeline
     * @throws IllegalArgumentException wenn kein System dieses Namens in der Stufe registriert ist
     */
    public PhasePipeline replace(SystemPhase phase, EcsSystem system, Set<String> reads, Set<String> writes) {
        Stage stage = stages.get(Objects.requireNonNull(phase, "phase"));
        Objects.requireNonNull(system, "system must not be null");
        Set<String> nextReads = new TreeSet<>(reads);
        Set<String> nextWrites = new TreeSet<>(writes);
        int idx = indexOfSystem(stage, system.name());
        if (idx < 0) {
            throw new IllegalArgumentException("system not registered in " + phase + ": " + system.name());
        }
        Registration prev = stage.systems.get(idx);
        stage.systems.set(idx, new Registration(system, nextReads, nextWrites));
        boolean metadataUnchanged = prev.reads.equals(nextReads) && prev.writes.equals(nextWrites);
        if (metadataUnchanged && stage.boundSystems != null && idx < stage.boundSystems.size()) {
            stage.boundSystems.get(idx).setInner(system);
        } else {
            stage.invalidate();
        }
        return this;
    }

    /**
     * Entfernt ein System aus einer Stufe und gibt alle Referenzen darauf frei.
     *
     * @param phase      Stufe
     * @param systemName Systemname
     * @return {@code true}, wenn das System vorhanden war
     */
    public boolean remove(SystemPhase phase, String systemName) {
        Stage stage = stages.get(Objects.requireNonNull(phase, "phase"));
        int idx = indexOfSystem(stage, Objects.requireNonNull(systemName, "systemName"));
        if (idx < 0) {
            return false;
        }
        stage.systems.remove(idx);
        stage.declarativeOrder.removeIf(edge -> edge.owner.equals(systemName));
        stage.invalidate();
        return true;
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
        stage.invalidate();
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

    private PhasePipeline replaceDeclarative(SystemPhase phase, DeclarativeEcsSystem declared) {
        Stage stage = stages.get(Objects.requireNonNull(phase, "phase"));
        String name = declared.name();
        int idx = indexOfSystem(stage, name);
        if (idx < 0) {
            throw new IllegalArgumentException("system not registered in " + phase + ": " + name);
        }
        List<DeclarativeEdge> oldEdges = new ArrayList<>();
        for (DeclarativeEdge edge : stage.declarativeOrder) {
            if (edge.owner.equals(name)) {
                oldEdges.add(edge);
            }
        }
        List<DeclarativeEdge> newEdges = new ArrayList<>();
        for (String predecessor : declared.runsAfter()) {
            newEdges.add(new DeclarativeEdge(name, predecessor, name));
        }
        for (String successor : declared.runsBefore()) {
            newEdges.add(new DeclarativeEdge(name, name, successor));
        }
        Set<String> nextReads = new TreeSet<>(declared.reads());
        Set<String> nextWrites = new TreeSet<>(declared.writes());
        Registration prev = stage.systems.get(idx);
        stage.systems.set(idx, new Registration(declared, nextReads, nextWrites));
        boolean metadataUnchanged = prev.reads.equals(nextReads) && prev.writes.equals(nextWrites)
                && oldEdges.equals(newEdges);
        if (!oldEdges.equals(newEdges)) {
            stage.declarativeOrder.removeIf(edge -> edge.owner.equals(name));
            stage.declarativeOrder.addAll(newEdges);
        }
        if (metadataUnchanged && stage.boundSystems != null && idx < stage.boundSystems.size()) {
            stage.boundSystems.get(idx).setInner(declared);
        } else {
            stage.invalidate();
        }
        return this;
    }

    private static int indexOfSystem(Stage stage, String name) {
        for (int i = 0; i < stage.systems.size(); i++) {
            if (stage.systems.get(i).system.name().equals(name)) {
                return i;
            }
        }
        return -1;
    }

    private final class Stage {
        private final List<Registration> systems = new ArrayList<>();
        private final List<String[]> order = new ArrayList<>();
        private final List<DeclarativeEdge> declarativeOrder = new ArrayList<>();
        private SystemScheduler.Schedule schedule;
        private List<BoundSystem> boundSystems;
        private CommandBufferSet buffers;

        void invalidate() {
            schedule = null;
            boundSystems = null;
        }

        SystemScheduler.Schedule schedule() {
            if (schedule == null) {
                buffers = new CommandBufferSet(systems.size());
                boundSystems = new ArrayList<>(systems.size());
                SystemScheduler scheduler = new SystemScheduler();
                for (int i = 0; i < systems.size(); i++) {
                    Registration registration = systems.get(i);
                    CommandBuffer buffer = buffers.forWorker(i);
                    BoundSystem bound = new BoundSystem(registration.system, buffer);
                    boundSystems.add(bound);
                    scheduler.add(bound, registration.reads, registration.writes);
                }
                for (String[] edge : order) {
                    scheduler.runAfter(edge[1], edge[0]);
                }
                for (DeclarativeEdge edge : declarativeOrder) {
                    scheduler.runAfter(edge.successor, edge.predecessor);
                }
                schedule = scheduler.build();
            }
            return schedule;
        }
    }

    private final class BoundSystem implements EcsSystem {
        private volatile EcsSystem inner;
        private final CommandBuffer buffer;

        BoundSystem(EcsSystem inner, CommandBuffer buffer) {
            this.inner = inner;
            this.buffer = buffer;
        }

        void setInner(EcsSystem next) {
            this.inner = next;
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

    private record DeclarativeEdge(String owner, String predecessor, String successor) {
    }
}
