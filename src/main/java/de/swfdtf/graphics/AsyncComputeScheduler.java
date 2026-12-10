package de.swfdtf.graphics;

import de.swfdtf.graphics.TimelineFrameScheduler.GpuQueue;
import de.swfdtf.graphics.TimelineFrameScheduler.PipelineStage;
import de.swfdtf.graphics.TimelineFrameScheduler.SemaphoreSubmitInfo;
import de.swfdtf.graphics.TimelineFrameScheduler.SubmitInfo2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Async-Compute-Queue-Überlappung ({@code #4635}): Render-Graph-Pässe lassen sich als {@code async} markieren und
 * werden auf eine separate Compute-Queue geplant; Timeline-Semaphore-Joins sichern jeden konsumierenden Pass.
 *
 * <p>Abhängigkeiten ergeben sich aus den gelesenen/geschriebenen Ressourcen der Pässe (Deklarationsreihenfolge =
 * topologische Reihenfolge): RAW, WAW und WAR. Je Queue laufen die Pässe in Deklarationsreihenfolge, die
 * Befehle werden in {@link Segment}e zerlegt: ein Segment beginnt vor jedem Pass mit Abhängigkeit zur
 * <em>anderen</em> Queue (der Submit wartet auf deren Timeline) und endet nach jedem Pass, auf den die andere
 * Queue wartet (der Submit signalisiert die eigene Timeline mit der Pass-Nummer innerhalb der Queue). Reine
 * Abhängigkeiten innerhalb einer Queue brauchen keine Semaphoren.</p>
 *
 * <p>Die Queues sind über {@link GpuQueue} ({@code vkQueueSubmit2}) angebunden; mitgeliefert ist die headless
 * {@link TimelineFrameScheduler.SimulatedQueue}. Ein echtes Vulkan-Gerät mit separater Compute-Familie ist hier
 * nicht angebunden.</p>
 */
public final class AsyncComputeScheduler {

    /** Queue, auf der ein Pass läuft. */
    public enum QueueKind {
        /** Grafik-Queue. */
        GRAPHICS,
        /** Asynchrone Compute-Queue. */
        COMPUTE
    }

    /**
     * Pass des Render-Graphen.
     *
     * @param name   Name
     * @param async  {@code true}: auf die Compute-Queue legen
     * @param reads  gelesene Ressourcen
     * @param writes geschriebene Ressourcen
     */
    public record PassDecl(String name, boolean async, Set<String> reads, Set<String> writes) {

        /**
         * Kopiert die Mengen.
         *
         * @param name   Name
         * @param async  Async-Markierung
         * @param reads  gelesene Ressourcen
         * @param writes geschriebene Ressourcen
         */
        public PassDecl {
            Objects.requireNonNull(name, "name");
            reads = Set.copyOf(reads);
            writes = Set.copyOf(writes);
        }
    }

    /**
     * Wartebedingung eines Segments.
     *
     * @param queue Queue, auf deren Timeline gewartet wird
     * @param value Timeline-Wert (Nummer des Passes innerhalb der Queue, ab 1)
     */
    public record Join(QueueKind queue, long value) {
    }

    /**
     * Folge von Pässen einer Queue, die als ein Submit abgeschickt wird.
     *
     * @param queue    Queue des Segments
     * @param passes   Namen der Pässe in Reihenfolge
     * @param waits    Joins vor dem ersten Pass
     * @param signal   Timeline-Wert, den das Segment nach dem letzten Pass signalisiert (0 = kein Signal)
     */
    public record Segment(QueueKind queue, List<String> passes, List<Join> waits, long signal) {

        /**
         * Kopiert die Listen.
         *
         * @param queue  Queue
         * @param passes Pässe
         * @param waits  Joins
         * @param signal Signalwert
         */
        public Segment {
            passes = List.copyOf(passes);
            waits = List.copyOf(waits);
        }
    }

    /**
     * Ergebnis der Planung.
     *
     * @param segments Segmente in globaler Submit-Reihenfolge
     */
    public record Schedule(List<Segment> segments) {

        /**
         * Kopiert die Segmentliste.
         *
         * @param segments Segmente
         */
        public Schedule {
            segments = List.copyOf(segments);
        }

        /**
         * Pässe einer Queue in Ausführungsreihenfolge.
         *
         * @param queue Queue
         * @return Pass-Namen
         */
        public List<String> passes(QueueKind queue) {
            List<String> out = new ArrayList<>();
            for (Segment s : segments) {
                if (s.queue() == queue) {
                    out.addAll(s.passes());
                }
            }
            return out;
        }

        /**
         * Anzahl der Joins über Queue-Grenzen.
         *
         * @return Zahl der Wartebedingungen
         */
        public int joinCount() {
            return segments.stream().mapToInt(s -> s.waits().size()).sum();
        }
    }

    private AsyncComputeScheduler() {
    }

    /**
     * Plant die Pässe auf Grafik- und Compute-Queue.
     *
     * @param passes Pässe in topologischer Reihenfolge
     * @return Zeitplan
     */
    public static Schedule plan(List<PassDecl> passes) {
        int n = passes.size();
        long[] number = new long[n];
        long[] counters = new long[QueueKind.values().length];
        for (int i = 0; i < n; i++) {
            counters[queueOf(passes.get(i)).ordinal()]++;
            number[i] = counters[queueOf(passes.get(i)).ordinal()];
        }
        // Je Pass: Joins auf die andere Queue; je Pass: wird er von der anderen Queue erwartet?
        List<Map<QueueKind, Long>> joins = new ArrayList<>();
        boolean[] awaited = new boolean[n];
        for (int i = 0; i < n; i++) {
            Map<QueueKind, Long> needed = new HashMap<>();
            PassDecl p = passes.get(i);
            for (int d = 0; d < i; d++) {
                PassDecl q = passes.get(d);
                if (queueOf(q) != queueOf(p) && dependent(q, p)) {
                    needed.merge(queueOf(q), number[d], Math::max);
                    awaited[d] = true;
                }
            }
            joins.add(needed);
        }
        List<Segment> segments = new ArrayList<>();
        Map<QueueKind, List<String>> open = new HashMap<>();
        Map<QueueKind, List<Join>> openWaits = new HashMap<>();
        for (int i = 0; i < n; i++) {
            PassDecl p = passes.get(i);
            QueueKind queue = queueOf(p);
            if (!joins.get(i).isEmpty() && open.containsKey(queue)) {
                flush(segments, queue, open, openWaits, 0);
            }
            open.computeIfAbsent(queue, k -> new ArrayList<>()).add(p.name());
            List<Join> w = openWaits.computeIfAbsent(queue, k -> new ArrayList<>());
            joins.get(i).forEach((q, v) -> w.add(new Join(q, v)));
            if (awaited[i]) {
                flush(segments, queue, open, openWaits, number[i]);
            }
        }
        for (QueueKind q : QueueKind.values()) {
            if (open.containsKey(q)) {
                flush(segments, q, open, openWaits, 0);
            }
        }
        return new Schedule(segments);
    }

    private static void flush(List<Segment> out, QueueKind queue, Map<QueueKind, List<String>> open,
                              Map<QueueKind, List<Join>> openWaits, long signal) {
        out.add(new Segment(queue, open.remove(queue), openWaits.remove(queue), signal));
    }

    private static QueueKind queueOf(PassDecl p) {
        return p.async() ? QueueKind.COMPUTE : QueueKind.GRAPHICS;
    }

    private static boolean dependent(PassDecl earlier, PassDecl later) {
        return intersects(earlier.writes(), later.reads()) || intersects(earlier.writes(), later.writes())
                || intersects(earlier.reads(), later.writes());
    }

    private static boolean intersects(Set<String> a, Set<String> b) {
        for (String s : a) {
            if (b.contains(s)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Reicht den Zeitplan bei den Queues ein; kehrt zurück, sobald alles abgeschickt ist (die Queues arbeiten
     * asynchron). Der Aufrufer wartet auf {@link Execution#awaitCompletion()}.
     *
     * @param schedule Zeitplan
     * @param work     Arbeit je Pass-Name
     * @param graphics Grafik-Queue
     * @param compute  Compute-Queue
     * @return Ausführung mit den beiden Timelines
     */
    public static Execution submit(Schedule schedule, Map<String, Runnable> work, GpuQueue graphics,
                                   GpuQueue compute) {
        Execution run = new Execution();
        for (Segment s : schedule.segments()) {
            List<SemaphoreSubmitInfo> waits = new ArrayList<>();
            for (Join j : s.waits()) {
                waits.add(new SemaphoreSubmitInfo(run.timeline(j.queue()), j.value(),
                        PipelineStage.ALL_COMMANDS.mask()));
            }
            List<SemaphoreSubmitInfo> signals = s.signal() == 0 ? List.of()
                    : List.of(new SemaphoreSubmitInfo(run.timeline(s.queue()), s.signal(),
                            PipelineStage.ALL_COMMANDS.mask()));
            List<Runnable> commands = new ArrayList<>();
            for (String pass : s.passes()) {
                commands.add(Objects.requireNonNull(work.get(pass), "Arbeit für Pass " + pass));
            }
            (s.queue() == QueueKind.GRAPHICS ? graphics : compute)
                    .submit2(new SubmitInfo2(waits, () -> commands.forEach(Runnable::run), signals));
            run.expect(s.queue(), s.signal());
        }
        return run;
    }

    /** Laufende Ausführung: je Queue eine Timeline mit der Nummer des zuletzt signalisierten Passes. */
    public static final class Execution {
        private final TimelineSemaphore graphics = new TimelineSemaphore("async-graphics", 0);
        private final TimelineSemaphore compute = new TimelineSemaphore("async-compute", 0);
        private long lastGraphics;
        private long lastCompute;

        private Execution() {
        }

        private TimelineSemaphore timeline(QueueKind queue) {
            return queue == QueueKind.GRAPHICS ? graphics : compute;
        }

        private void expect(QueueKind queue, long signal) {
            if (queue == QueueKind.GRAPHICS) {
                lastGraphics = Math.max(lastGraphics, signal);
            } else {
                lastCompute = Math.max(lastCompute, signal);
            }
        }

        /**
         * Timeline einer Queue.
         *
         * @param queue Queue
         * @return Semaphore (Wert = Nummer des zuletzt signalisierten Passes)
         */
        public TimelineSemaphore timelineOf(QueueKind queue) {
            return timeline(queue);
        }

        /** Wartet auf alle signalisierenden Segmente beider Queues. */
        public void awaitCompletion() {
            graphics.await(lastGraphics);
            compute.await(lastCompute);
        }
    }
}
