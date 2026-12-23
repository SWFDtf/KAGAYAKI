package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Verhaltensbaum mit Status {@link Status#RUNNING}, {@link Status#SUCCESS} und {@link Status#FAILURE} (Ziel
 * {@code #1177}).
 *
 * <p>Ein {@link Leaf} führt seine Schrittfunktion bei jedem Tick fort, solange sie {@code RUNNING} meldet, und
 * verhält sich damit wie eine Coroutine mit Ein- und Austrittspunkt. {@link Selector} wertet höher priorisierte
 * Zweige bei jedem Tick neu aus und bricht einen niedriger priorisierten, laufenden Zweig sofort ab.
 * Eine Anbindung an {@code CoroutineScheduler} und an eine {@code bt}-Syntax in {@code .vjava} fehlt.
 */
final class BehaviorTree {

    private BehaviorTree() {
    }

    /** Ergebnis eines Ticks. */
    enum Status {
        /** Der Knoten braucht weitere Ticks. */
        RUNNING,
        /** Der Knoten ist erfolgreich abgeschlossen. */
        SUCCESS,
        /** Der Knoten ist fehlgeschlagen. */
        FAILURE
    }

    /** Knoten eines Verhaltensbaums. */
    interface Node {

        /**
         * Führt einen Tick aus.
         *
         * @return Status nach dem Tick
         */
        Status tick();

        /**
         * Bricht einen laufenden Knoten ab und setzt ihn zurück. Ohne laufende Arbeit ist der Aufruf wirkungslos.
         */
        void abort();
    }

    /**
     * Blatt mit Schrittfunktion; der Abbruchhook läuft, wenn das Blatt zuletzt {@code RUNNING} war.
     */
    static final class Leaf implements Node {
        private final Supplier<Status> step;
        private final Runnable onAbort;
        private Status last = Status.FAILURE;

        /**
         * Erzeugt ein Blatt.
         *
         * @param step Schrittfunktion, je Tick aufgerufen
         * @param onAbort Hook beim Abbruch eines laufenden Blatts
         */
        Leaf(Supplier<Status> step, Runnable onAbort) {
            this.step = step;
            this.onAbort = onAbort;
        }

        @Override
        public Status tick() {
            last = step.get();
            return last;
        }

        @Override
        public void abort() {
            if (last == Status.RUNNING) {
                onAbort.run();
            }
            last = Status.FAILURE;
        }
    }

    /**
     * Reaktiver Selector: Kinder werden in Priorität ausgewertet. Liefert ein Kind {@code SUCCESS} oder
     * {@code RUNNING}, wird jeder niedriger priorisierte, laufende Zweig noch im selben Tick abgebrochen.
     */
    static final class Selector implements Node {
        private final List<Node> children;
        private int running = -1;

        /**
         * Erzeugt einen Selector.
         *
         * @param children Kinder in absteigender Priorität
         */
        Selector(List<Node> children) {
            this.children = List.copyOf(children);
        }

        @Override
        public Status tick() {
            for (int i = 0; i < children.size(); i++) {
                Status status = children.get(i).tick();
                if (status == Status.FAILURE) {
                    continue;
                }
                if (running > i) {
                    children.get(running).abort();
                }
                running = status == Status.RUNNING ? i : -1;
                return status;
            }
            running = -1;
            return Status.FAILURE;
        }

        @Override
        public void abort() {
            if (running >= 0) {
                children.get(running).abort();
            }
            running = -1;
        }
    }

    /**
     * Sequenz mit Gedächtnis: ein laufendes Kind wird beim nächsten Tick fortgesetzt, nicht neu gestartet.
     */
    static final class Sequence implements Node {
        private final List<Node> children;
        private int running = -1;

        /**
         * Erzeugt eine Sequenz.
         *
         * @param children Kinder in Ausführungsreihenfolge
         */
        Sequence(List<Node> children) {
            this.children = List.copyOf(children);
        }

        @Override
        public Status tick() {
            for (int i = running >= 0 ? running : 0; i < children.size(); i++) {
                Status status = children.get(i).tick();
                if (status == Status.RUNNING) {
                    running = i;
                    return status;
                }
                if (status == Status.FAILURE) {
                    running = -1;
                    return status;
                }
            }
            running = -1;
            return Status.SUCCESS;
        }

        @Override
        public void abort() {
            if (running >= 0) {
                children.get(running).abort();
            }
            running = -1;
        }
    }

    /**
     * Parallel: jedes noch nicht beendete Kind wird je Tick fortgesetzt. Erreicht die Anzahl erfolgreicher Kinder
     * den Schwellenwert, endet der Knoten mit {@code SUCCESS}; sind mehr Kinder fehlgeschlagen, als noch
     * erfolgreich werden können, endet er mit {@code FAILURE}.
     */
    static final class Parallel implements Node {
        private final List<Node> children;
        private final int threshold;
        private Status[] done;

        /**
         * Erzeugt einen Parallel-Knoten.
         *
         * @param children Kinder
         * @param threshold Anzahl Erfolge für {@code SUCCESS}, zwischen 1 und der Kinderanzahl
         */
        Parallel(List<Node> children, int threshold) {
            if (threshold < 1 || threshold > children.size()) {
                throw new IllegalArgumentException("Schwellenwert außerhalb 1.." + children.size());
            }
            this.children = List.copyOf(children);
            this.threshold = threshold;
        }

        @Override
        public Status tick() {
            if (done == null) {
                done = new Status[children.size()];
            }
            List<Status> finished = new ArrayList<>();
            for (int i = 0; i < children.size(); i++) {
                if (done[i] == null) {
                    Status status = children.get(i).tick();
                    if (status != Status.RUNNING) {
                        done[i] = status;
                    }
                }
                if (done[i] != null) {
                    finished.add(done[i]);
                }
            }
            long successes = finished.stream().filter(s -> s == Status.SUCCESS).count();
            long failures = finished.stream().filter(s -> s == Status.FAILURE).count();
            if (successes >= threshold) {
                abort();
                return Status.SUCCESS;
            }
            if (failures > children.size() - threshold) {
                abort();
                return Status.FAILURE;
            }
            return Status.RUNNING;
        }

        @Override
        public void abort() {
            if (done != null) {
                for (int i = 0; i < children.size(); i++) {
                    if (done[i] == null) {
                        children.get(i).abort();
                    }
                }
            }
            done = null;
        }
    }
}
