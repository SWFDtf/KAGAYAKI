package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Opt-in-Telemetrie der Server-Performance ({@code #5328}): zeichnet Anfrage-Latenzen und verschachtelte
 * Query-Spans auf und exportiert sie im Chrome-Trace-Event-Format ({@code traceEvents}, Phase {@code X}).
 *
 * <p>Standardmäßig ist der Recorder aus; dann kostet {@link #begin(String)} praktisch nichts. Verschachtelung
 * entsteht über die Zeitintervalle pro Thread: ein inneres Span liegt innerhalb des äußeren, und {@code depth}
 * gibt die Tiefe an. Die Datei lässt sich in {@code chrome://tracing} oder Perfetto öffnen.</p>
 */
public final class LspTraceRecorder {

    /**
     * Ein abgeschlossenes Span.
     *
     * @param name       Name des Spans (z. B. eine LSP-Methode)
     * @param startMicros Startzeit in Mikrosekunden relativ zum Recorder
     * @param durationMicros Dauer in Mikrosekunden
     * @param threadId   Thread-Kennung
     * @param depth      Verschachtelungstiefe im Thread (0 = äußerstes Span)
     */
    public record Event(String name, long startMicros, long durationMicros, long threadId, int depth) {
    }

    /** Laufendes Span; {@link #close()} schließt es und zeichnet es auf. */
    public final class Span implements AutoCloseable {
        private final String name;
        private final long startNanos;
        private final int depth;
        private final long threadId;
        private final boolean active;

        private Span(String name, boolean active) {
            this.name = name;
            this.active = active;
            this.startNanos = active ? System.nanoTime() : 0L;
            this.threadId = active ? Thread.currentThread().threadId() : 0L;
            if (active) {
                Deque<Integer> stack = openDepths.computeIfAbsent(threadId, k -> new ArrayDeque<>());
                this.depth = stack.size();
                stack.push(depth);
            } else {
                this.depth = 0;
            }
        }

        @Override
        public void close() {
            if (!active) {
                return;
            }
            long end = System.nanoTime();
            openDepths.get(threadId).pop();
            long startMicros = (startNanos - originNanos) / 1_000L;
            long durationMicros = Math.max(0L, (end - startNanos) / 1_000L);
            synchronized (events) {
                events.add(new Event(name, startMicros, durationMicros, threadId, depth));
            }
        }
    }

    private final long originNanos = System.nanoTime();
    private final List<Event> events = new ArrayList<>();
    private final Map<Long, Deque<Integer>> openDepths = new ConcurrentHashMap<>();
    private volatile boolean enabled;

    /** Erzeugt einen ausgeschalteten Recorder. */
    public LspTraceRecorder() {
        this(false);
    }

    /**
     * Erzeugt einen Recorder.
     *
     * @param enabled {@code true}, um sofort aufzuzeichnen
     */
    public LspTraceRecorder(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Schaltet die Aufzeichnung ein oder aus.
     *
     * @param enabled {@code true}, um aufzuzeichnen
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Liefert, ob die Aufzeichnung aktiv ist.
     *
     * @return {@code true} bei aktiver Aufzeichnung
     */
    public boolean enabled() {
        return enabled;
    }

    /**
     * Startet ein Span; mit {@code try}-Ressource verwenden.
     *
     * @param name Name des Spans
     * @return Span (bei ausgeschaltetem Recorder ein wirkungsloses Span)
     */
    public Span begin(String name) {
        return new Span(name, enabled);
    }

    /**
     * Liefert eine Momentaufnahme aller abgeschlossenen Spans in Abschlussreihenfolge.
     *
     * @return Kopie der Ereignisliste
     */
    public List<Event> events() {
        synchronized (events) {
            return List.copyOf(events);
        }
    }

    /** Verwirft alle aufgezeichneten Spans. */
    public void clear() {
        synchronized (events) {
            events.clear();
        }
    }

    /**
     * Exportiert die Spans im Chrome-Trace-Event-Format.
     *
     * @return JSON-Objekt mit {@code traceEvents} und {@code displayTimeUnit}
     */
    public JsonObject toChromeTrace() {
        JsonArray arr = new JsonArray();
        for (Event e : events()) {
            JsonObject ev = new JsonObject();
            ev.addProperty("name", e.name());
            ev.addProperty("cat", "lsp");
            ev.addProperty("ph", "X");
            ev.addProperty("ts", e.startMicros());
            ev.addProperty("dur", e.durationMicros());
            ev.addProperty("pid", 1);
            ev.addProperty("tid", e.threadId());
            JsonObject args = new JsonObject();
            args.addProperty("depth", e.depth());
            ev.add("args", args);
            arr.add(ev);
        }
        JsonObject root = new JsonObject();
        root.add("traceEvents", arr);
        root.addProperty("displayTimeUnit", "ms");
        return root;
    }

    /**
     * Liefert die Trace-Datei als Text, wie sie in {@code chrome://tracing} geladen wird.
     *
     * @return JSON-Text
     */
    public String toChromeTraceJson() {
        return toChromeTrace().toString();
    }

    /**
     * Formatiert eine Zusammenfassung der Latenzen je Span-Name (Anzahl, Summe und Maximum in Mikrosekunden).
     *
     * @return eine Zeile je Name
     */
    public String summary() {
        Map<String, long[]> stats = new TreeMap<>();
        for (Event e : events()) {
            long[] s = stats.computeIfAbsent(e.name(), k -> new long[3]);
            s[0]++;
            s[1] += e.durationMicros();
            s[2] = Math.max(s[2], e.durationMicros());
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, long[]> en : stats.entrySet()) {
            long[] s = en.getValue();
            sb.append(String.format(Locale.ROOT, "%s n=%d sum=%dus max=%dus%n", en.getKey(), s[0], s[1], s[2]));
        }
        return sb.toString();
    }
}
