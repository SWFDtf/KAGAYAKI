package de.swfdtf.ecs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * DAG-System-Scheduler mit Read/Write-Konfliktanalyse ({@code #3424}).
 *
 * <p>Ablauf von {@link #build()}:</p>
 * <ol>
 *   <li>Explizite Ordnungen ({@link #runAfter(String, String)}) bilden einen Graphen; Zyklen führen zu
 *       {@link SchedulerCycleException}.</li>
 *   <li>Topologische Sortierung (Kahn) mit Registrierungsreihenfolge als stabilem Tie-Break.</li>
 *   <li>Jedes Systempaar mit Write/Write- oder Read/Write-Überschneidung erhält eine Kante in Richtung dieser
 *       Ordnung — dadurch können Konfliktkanten nie einen Zyklus erzeugen.</li>
 *   <li>Batch-Bildung per längstem Pfad: Systeme eines Batches haben paarweise keine Kante und dürfen parallel
 *       laufen.</li>
 * </ol>
 *
 * <p>Singleton-Ressourcen ({@code #3436}): {@link ReadResource}/{@link WriteResource} gehen als Schlüssel
 * {@link #resourceKey(Class)} in dieselbe Konfliktmatrix ein — mehrere Leser derselben Ressource landen im selben
 * Parallel-Batch, ein Schreiber wird gegenüber allen Lesern und Schreibern serialisiert.</p>
 */
public final class SystemScheduler {

    /** Präfix der Ressourcen-Schlüssel in der Konfliktmatrix ({@code #3436}). */
    public static final String RESOURCE_PREFIX = "resource:";

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final List<String[]> explicitOrder = new ArrayList<>();

    /**
     * Art eines Komponenten-Zugriffskonflikts.
     */
    public enum ConflictKind {
        /** Beide Systeme schreiben dieselbe Komponente. */
        WRITE_WRITE,
        /** Ein System liest, das andere schreibt dieselbe Komponente. */
        READ_WRITE
    }

    /**
     * Erkannter Konflikt zwischen zwei Systemen.
     *
     * @param first     System, das laut Plan zuerst läuft
     * @param second    System, das danach läuft
     * @param kind      Konfliktart
     * @param component betroffene Komponente
     */
    public record Conflict(String first, String second, ConflictKind kind, String component) {
    }

    /**
     * Ergebnis von {@link #build()}: Ausführungsreihenfolge, Parallel-Batches und Konflikte.
     *
     * @param order     topologische Reihenfolge aller Systeme
     * @param batches   Systemnamen je Parallel-Batch (Batches laufen nacheinander)
     * @param conflicts erkannte Konflikte
     * @param systems   Systeme in Plan-Reihenfolge
     */
    public record Schedule(List<String> order, List<List<String>> batches, List<Conflict> conflicts,
                           List<EcsSystem> systems) {

        /**
         * Erzeugt einen unveränderlichen Plan.
         *
         * @param order     Reihenfolge
         * @param batches   Batches
         * @param conflicts Konflikte
         * @param systems   Systeme
         */
        public Schedule {
            order = List.copyOf(order);
            List<List<String>> copied = new ArrayList<>();
            for (List<String> batch : batches) {
                copied.add(List.copyOf(batch));
            }
            batches = Collections.unmodifiableList(copied);
            conflicts = List.copyOf(conflicts);
            systems = List.copyOf(systems);
        }

        /**
         * Führt alle Systeme sequentiell in Plan-Reihenfolge aus.
         *
         * @param world        Welt
         * @param deltaSeconds Zeitschritt
         */
        public void runSequential(EcsWorld world, double deltaSeconds) {
            for (EcsSystem system : systems) {
                system.update(world, deltaSeconds);
            }
        }

        /**
         * Führt die Batches nacheinander aus, Systeme innerhalb eines Batches parallel auf {@code executor}.
         *
         * @param world        Welt
         * @param deltaSeconds Zeitschritt
         * @param executor     Executor (z. B. {@code de.swfdtf.core.JobSystem})
         * @throws java.util.concurrent.CompletionException wenn ein System fehlschlägt
         */
        public void run(EcsWorld world, double deltaSeconds, Executor executor) {
            Map<String, EcsSystem> byName = new LinkedHashMap<>();
            for (EcsSystem system : systems) {
                byName.put(system.name(), system);
            }
            for (List<String> batch : batches) {
                if (batch.size() == 1) {
                    byName.get(batch.get(0)).update(world, deltaSeconds);
                    continue;
                }
                CompletableFuture<?>[] futures = new CompletableFuture<?>[batch.size()];
                for (int i = 0; i < batch.size(); i++) {
                    EcsSystem system = byName.get(batch.get(i));
                    futures[i] = CompletableFuture.runAsync(() -> system.update(world, deltaSeconds), executor);
                }
                CompletableFuture.allOf(futures).join();
            }
        }
    }

    /**
     * Erzeugt einen leeren Scheduler.
     */
    public SystemScheduler() {
        // leer
    }

    /**
     * Liefert den Konfliktmatrix-Schlüssel einer Singleton-Ressource ({@code #3436}).
     *
     * @param resourceType Ressourcentyp
     * @return {@link #RESOURCE_PREFIX} + voll qualifizierter Klassenname
     */
    public static String resourceKey(Class<?> resourceType) {
        return RESOURCE_PREFIX + resourceType.getName();
    }

    /**
     * Registriert ein System mit Zugriffen aus seinen {@link Read}/{@link Write}- und
     * {@link ReadResource}/{@link WriteResource}-Annotationen.
     *
     * @param system System
     * @return dieser Scheduler
     * @throws IllegalArgumentException bei doppeltem Systemnamen
     */
    public SystemScheduler add(EcsSystem system) {
        if (system instanceof DeclarativeEcsSystem declared) {
            return add(declared);
        }
        Set<String>[] access = annotatedAccess(system);
        return add(system, access[0], access[1]);
    }

    /**
     * Registriert ein deklaratives System ({@code #3445}) ausschließlich über seine statisch eincompilierten
     * Metadaten (ohne Annotationen/Reflection): Reads/Writes gehen in die Konfliktmatrix, {@code runsAfter}/
     * {@code runsBefore} werden zu expliziten Ordnungskanten.
     *
     * @param system deklaratives System
     * @return dieser Scheduler
     * @throws IllegalArgumentException bei doppeltem Systemnamen
     */
    public SystemScheduler add(DeclarativeEcsSystem system) {
        add(system, new TreeSet<>(system.reads()), new TreeSet<>(system.writes()));
        for (String predecessor : system.runsAfter()) {
            runAfter(system.name(), predecessor);
        }
        for (String successor : system.runsBefore()) {
            runAfter(successor, system.name());
        }
        return this;
    }

    /**
     * Liest die deklarierten Zugriffe eines Systems aus seinen Annotationen ({@code [0]} = Reads,
     * {@code [1]} = Writes inkl. Ressourcen-Schlüssel).
     *
     * @param system System
     * @return Reads und Writes
     */
    @SuppressWarnings("unchecked")
    static Set<String>[] annotatedAccess(EcsSystem system) {
        Class<?> type = system.getClass();
        Read read = type.getAnnotation(Read.class);
        Write write = type.getAnnotation(Write.class);
        Set<String> reads = new TreeSet<>(read == null ? List.of() : List.of(read.value()));
        Set<String> writes = new TreeSet<>(write == null ? List.of() : List.of(write.value()));
        ReadResource readResource = type.getAnnotation(ReadResource.class);
        WriteResource writeResource = type.getAnnotation(WriteResource.class);
        if (readResource != null) {
            for (Class<?> resource : readResource.value()) {
                reads.add(resourceKey(resource));
            }
        }
        if (writeResource != null) {
            for (Class<?> resource : writeResource.value()) {
                writes.add(resourceKey(resource));
            }
        }
        return new Set[] {reads, writes};
    }

    /**
     * Registriert ein System mit programmatisch deklarierten Zugriffen.
     *
     * @param system System
     * @param reads  gelesene Komponentennamen
     * @param writes geschriebene Komponentennamen
     * @return dieser Scheduler
     * @throws IllegalArgumentException bei doppeltem Systemnamen
     */
    public SystemScheduler add(EcsSystem system, Set<String> reads, Set<String> writes) {
        Objects.requireNonNull(system, "system must not be null");
        String name = system.name();
        if (entries.containsKey(name)) {
            throw new IllegalArgumentException("duplicate system name: " + name);
        }
        entries.put(name, new Entry(system, entries.size(), new TreeSet<>(reads), new TreeSet<>(writes)));
        return this;
    }

    /**
     * Erzwingt, dass {@code system} nach {@code predecessor} läuft.
     *
     * @param system      später laufendes System
     * @param predecessor früher laufendes System
     * @return dieser Scheduler
     */
    public SystemScheduler runAfter(String system, String predecessor) {
        explicitOrder.add(new String[] {Objects.requireNonNull(predecessor), Objects.requireNonNull(system)});
        return this;
    }

    /**
     * Analysiert Konflikte, sortiert topologisch und bildet Parallel-Batches.
     *
     * @return Ausführungsplan
     * @throws SchedulerCycleException  wenn explizite Abhängigkeiten zyklisch sind
     * @throws IllegalArgumentException wenn {@link #runAfter} unbekannte Systeme referenziert
     */
    public Schedule build() {
        List<Entry> nodes = new ArrayList<>(entries.values());
        int n = nodes.size();
        boolean[][] explicit = new boolean[n][n];
        for (String[] edge : explicitOrder) {
            explicit[require(edge[0]).index][require(edge[1]).index] = true;
        }

        int[] position = topologicalPositions(nodes, explicit);

        boolean[][] edges = new boolean[n][n];
        for (int i = 0; i < n; i++) {
            edges[i] = Arrays.copyOf(explicit[i], n);
        }
        List<Conflict> conflicts = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                Entry a = position[i] < position[j] ? nodes.get(i) : nodes.get(j);
                Entry b = a == nodes.get(i) ? nodes.get(j) : nodes.get(i);
                List<Conflict> pair = conflictsBetween(a, b);
                if (!pair.isEmpty()) {
                    conflicts.addAll(pair);
                    edges[a.index][b.index] = true;
                }
            }
        }

        Integer[] byPosition = new Integer[n];
        for (int i = 0; i < n; i++) {
            byPosition[position[i]] = i;
        }
        int[] level = new int[n];
        int maxLevel = -1;
        List<String> order = new ArrayList<>();
        List<EcsSystem> systems = new ArrayList<>();
        for (int p = 0; p < n; p++) {
            int v = byPosition[p];
            for (int u = 0; u < n; u++) {
                if (edges[u][v]) {
                    level[v] = Math.max(level[v], level[u] + 1);
                }
            }
            maxLevel = Math.max(maxLevel, level[v]);
            order.add(nodes.get(v).system.name());
            systems.add(nodes.get(v).system);
        }
        List<List<String>> batches = new ArrayList<>();
        for (int l = 0; l <= maxLevel; l++) {
            batches.add(new ArrayList<>());
        }
        for (int p = 0; p < n; p++) {
            int v = byPosition[p];
            batches.get(level[v]).add(nodes.get(v).system.name());
        }
        return new Schedule(order, batches, conflicts, systems);
    }

    private Entry require(String name) {
        Entry entry = entries.get(name);
        if (entry == null) {
            throw new IllegalArgumentException("unknown system in runAfter: " + name);
        }
        return entry;
    }

    private static int[] topologicalPositions(List<Entry> nodes, boolean[][] explicit) {
        int n = nodes.size();
        int[] inDegree = new int[n];
        for (int u = 0; u < n; u++) {
            for (int v = 0; v < n; v++) {
                if (explicit[u][v]) {
                    inDegree[v]++;
                }
            }
        }
        PriorityQueue<Integer> ready = new PriorityQueue<>();
        for (int v = 0; v < n; v++) {
            if (inDegree[v] == 0) {
                ready.add(v);
            }
        }
        int[] position = new int[n];
        int placed = 0;
        while (!ready.isEmpty()) {
            int u = ready.poll();
            position[u] = placed++;
            for (int v = 0; v < n; v++) {
                if (explicit[u][v] && --inDegree[v] == 0) {
                    ready.add(v);
                }
            }
        }
        if (placed < n) {
            throw new SchedulerCycleException(findCycle(nodes, explicit, inDegree));
        }
        return position;
    }

    private static List<String> findCycle(List<Entry> nodes, boolean[][] explicit, int[] inDegree) {
        int n = nodes.size();
        int start = 0;
        while (inDegree[start] == 0) {
            start++;
        }
        // Jeder verbleibende Knoten hat einen verbleibenden Vorgänger: rückwärts laufen, bis sich ein Knoten
        // wiederholt.
        int[] seenAt = new int[n];
        Arrays.fill(seenAt, -1);
        List<Integer> walk = new ArrayList<>();
        int current = start;
        while (seenAt[current] < 0) {
            seenAt[current] = walk.size();
            walk.add(current);
            int predecessor = -1;
            for (int u = 0; u < n; u++) {
                if (explicit[u][current] && inDegree[u] > 0) {
                    predecessor = u;
                    break;
                }
            }
            current = predecessor;
        }
        List<Integer> loop = new ArrayList<>(walk.subList(seenAt[current], walk.size()));
        Collections.reverse(loop);
        List<String> cycle = new ArrayList<>();
        for (int index : loop) {
            cycle.add(nodes.get(index).system.name());
        }
        cycle.add(cycle.get(0));
        return cycle;
    }

    private static List<Conflict> conflictsBetween(Entry a, Entry b) {
        List<Conflict> result = new ArrayList<>();
        Set<String> components = new TreeSet<>();
        components.addAll(a.reads);
        components.addAll(a.writes);
        components.addAll(b.reads);
        components.addAll(b.writes);
        for (String component : components) {
            boolean aWrites = a.writes.contains(component);
            boolean bWrites = b.writes.contains(component);
            boolean aTouches = aWrites || a.reads.contains(component);
            boolean bTouches = bWrites || b.reads.contains(component);
            if (aWrites && bWrites) {
                result.add(new Conflict(a.system.name(), b.system.name(), ConflictKind.WRITE_WRITE, component));
            } else if ((aWrites && bTouches) || (bWrites && aTouches)) {
                result.add(new Conflict(a.system.name(), b.system.name(), ConflictKind.READ_WRITE, component));
            }
        }
        return result;
    }

    private record Entry(EcsSystem system, int index, Set<String> reads, Set<String> writes) {
    }
}
