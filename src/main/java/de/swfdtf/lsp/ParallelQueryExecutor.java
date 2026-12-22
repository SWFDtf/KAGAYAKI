package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

/**
 * Parallele Analyse mit Work-Stealing ({@code #5329}): führt Queries mit Abhängigkeiten aus und erkennt Zyklen.
 *
 * <p>Jede Query läuft auf einem eigenen virtuellen Thread. Die virtuellen Threads der JDK werden von einem
 * Fork-Join-Pool mit Work-Stealing eingeplant; unabhängige Queries laufen daher gleichzeitig auf allen Kernen.
 * Abhängigkeiten werden über {@link CompletableFuture} abgewartet, ohne Plattform-Threads zu blockieren.</p>
 *
 * <p>Vor jedem Lauf prüft {@link #findCycle()} den Abhängigkeitsgraphen. Ein Zyklus führt zu
 * {@link CyclicQueryException}, bevor eine Query startet.</p>
 */
public final class ParallelQueryExecutor {

    /** Wird geworfen, wenn der Abhängigkeitsgraph einen Zyklus enthält. */
    public static final class CyclicQueryException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final transient List<String> cycle;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param cycle Namen der Queries entlang des Zyklus, Anfang und Ende gleich
         */
        CyclicQueryException(List<String> cycle) {
            super("Zyklische Abhängigkeit: " + String.join(" -> ", cycle));
            this.cycle = List.copyOf(cycle);
        }

        /**
         * Liefert den Zyklus.
         *
         * @return Namen entlang des Zyklus
         */
        public List<String> cycle() {
            return cycle;
        }
    }

    /**
     * Eine benannte Query.
     *
     * @param name         eindeutiger Name
     * @param dependencies Namen der Queries, deren Ergebnisse benötigt werden
     * @param body         Auswertung; erhält die Ergebnisse der Abhängigkeiten
     */
    public record Query(String name, List<String> dependencies, Function<Map<String, Object>, Object> body) {
        /**
         * Kopiert die Abhängigkeitsliste unveränderlich.
         *
         * @param name         Name
         * @param dependencies Abhängigkeiten
         * @param body         Auswertung
         */
        public Query {
            dependencies = List.copyOf(dependencies);
        }
    }

    /** Registrierte Queries in Registrierungsreihenfolge. */
    private final Map<String, Query> queries = new LinkedHashMap<>();

    /** Erzeugt einen leeren Executor ohne Queries. */
    public ParallelQueryExecutor() {
    }

    /**
     * Registriert eine Query.
     *
     * @param name Eindeutiger Name
     * @param deps Namen der Abhängigkeiten
     * @param body Auswertung mit den Ergebnissen der Abhängigkeiten
     * @return diese Instanz (für Verkettung)
     * @throws IllegalArgumentException bei doppeltem Namen
     */
    public ParallelQueryExecutor add(String name, Collection<String> deps,
                                     Function<Map<String, Object>, Object> body) {
        if (queries.containsKey(name)) {
            throw new IllegalArgumentException("Query bereits registriert: " + name);
        }
        queries.put(name, new Query(name, new ArrayList<>(deps), body));
        return this;
    }

    /**
     * Sucht einen Zyklus im Abhängigkeitsgraphen.
     *
     * @return Zyklus als Namenskette (Anfang gleich Ende), oder leer
     * @throws IllegalArgumentException wenn eine Abhängigkeit nicht registriert ist
     */
    public Optional<List<String>> findCycle() {
        for (Query q : queries.values()) {
            for (String dep : q.dependencies()) {
                if (!queries.containsKey(dep)) {
                    throw new IllegalArgumentException("Unbekannte Abhängigkeit " + dep + " in " + q.name());
                }
            }
        }
        Map<String, Integer> state = new HashMap<>();
        List<String> path = new ArrayList<>();
        for (String name : queries.keySet()) {
            if (state.getOrDefault(name, 0) == 0) {
                List<String> cycle = visit(name, state, path);
                if (cycle != null) {
                    return Optional.of(cycle);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Führt alle Queries aus; unabhängige Queries laufen parallel.
     *
     * @return Ergebnisse je Query-Name (in Registrierungsreihenfolge)
     * @throws CyclicQueryException bei zyklischen Abhängigkeiten
     * @throws java.util.concurrent.CompletionException wenn eine Query fehlschlägt
     */
    public Map<String, Object> run() {
        Optional<List<String>> cycle = findCycle();
        if (cycle.isPresent()) {
            throw new CyclicQueryException(cycle.get());
        }
        Map<String, CompletableFuture<Object>> futures = new HashMap<>();
        for (String name : queries.keySet()) {
            futures.put(name, new CompletableFuture<>());
        }
        try (ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor()) {
            for (Query q : queries.values()) {
                CompletableFuture<Object> own = futures.get(q.name());
                threads.execute(() -> {
                    try {
                        Map<String, Object> inputs = new HashMap<>();
                        for (String dep : q.dependencies()) {
                            inputs.put(dep, futures.get(dep).join());
                        }
                        own.complete(q.body().apply(inputs));
                    } catch (Throwable t) {
                        own.completeExceptionally(t);
                    }
                });
            }
        }
        Map<String, Object> results = new LinkedHashMap<>();
        for (String name : queries.keySet()) {
            results.put(name, futures.get(name).join());
        }
        return results;
    }

    private List<String> visit(String name, Map<String, Integer> state, List<String> path) {
        state.put(name, 1);
        path.add(name);
        for (String dep : queries.get(name).dependencies()) {
            int s = state.getOrDefault(dep, 0);
            if (s == 1) {
                List<String> cycle = new ArrayList<>(path.subList(path.indexOf(dep), path.size()));
                cycle.add(dep);
                return cycle;
            }
            if (s == 0) {
                List<String> cycle = visit(dep, state, path);
                if (cycle != null) {
                    return cycle;
                }
            }
        }
        path.remove(path.size() - 1);
        state.put(name, 2);
        return null;
    }
}
