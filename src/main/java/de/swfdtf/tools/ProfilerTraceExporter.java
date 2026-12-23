package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Exportiert Profiler-Spannen (CPU, GPU, Script, Audio) als Chrome-Trace-Event-JSON für {@code chrome://tracing}
 * oder Perfetto ({@code #1398}).
 *
 * <p>Jede Span wird als vollständiges Ereignis mit Phase {@code X} geschrieben; {@code ts} und {@code dur} stehen
 * in Mikrosekunden. {@link Recorder#toJson()} lehnt ungeschlossene Spannen ab. Die Prüfung umfasst die verwendeten
 * Felder und Zeitstempel; sie ist kein Abgleich gegen ein externes JSON-Schema.</p>
 */
public final class ProfilerTraceExporter {

    private ProfilerTraceExporter() {
    }

    /** Kategorie einer Profiler-Span. */
    public enum Category {
        /** Prozessor-Zeit der Simulation und Ausgabe. */
        CPU,
        /** Grafikkarten-Zeit. */
        GPU,
        /** Skript-Laufzeit (vJava). */
        SCRIPT,
        /** Audio-Verarbeitung. */
        AUDIO
    }

    /**
     * Abgeschlossene Profiler-Span.
     *
     * @param name          Name der Span, nicht leer
     * @param category      Kategorie der Span
     * @param startNanos    Startzeit in Nanosekunden, nicht negativ
     * @param durationNanos Dauer in Nanosekunden, nicht negativ
     */
    public record Span(String name, Category category, long startNanos, long durationNanos) {

        /**
         * Prüft die Felder der Span.
         *
         * @throws IllegalArgumentException bei leerem Namen, fehlender Kategorie oder negativen Zeiten
         */
        public Span {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Spannenname darf nicht leer sein");
            }
            if (category == null) {
                throw new IllegalArgumentException("Kategorie fehlt");
            }
            if (startNanos < 0 || durationNanos < 0) {
                throw new IllegalArgumentException("Zeitstempel und Dauer müssen >= 0 sein");
            }
        }
    }

    /**
     * Sammelt Spannen eines Threads. {@link #begin(String, Category, long)} und {@link #end(long)} bilden die
     * Verschachtelung über einen Stapel: die zuletzt geöffnete Span wird zuerst geschlossen.
     */
    public static final class Recorder {

        private record Open(String name, Category category, long startNanos) {
        }

        private final Deque<Open> stack = new ArrayDeque<>();
        private final List<Span> spans = new ArrayList<>();

        /** Erzeugt einen leeren Recorder ohne offene Spannen. */
        public Recorder() {
        }

        /**
         * Öffnet eine Span.
         *
         * @param name       Name der Span
         * @param category   Kategorie der Span
         * @param startNanos Startzeit in Nanosekunden, nicht negativ
         * @throws IllegalArgumentException bei ungültigen Feldern
         */
        public void begin(String name, Category category, long startNanos) {
            new Span(name, category, startNanos, 0L);
            stack.push(new Open(name, category, startNanos));
        }

        /**
         * Schließt die zuletzt geöffnete Span.
         *
         * @param endNanos Endzeit in Nanosekunden, nicht vor dem Start
         * @throws IllegalStateException    wenn keine Span offen ist
         * @throws IllegalArgumentException wenn die Endzeit vor dem Start liegt
         */
        public void end(long endNanos) {
            Open open = stack.peek();
            if (open == null) {
                throw new IllegalStateException("end ohne begin");
            }
            if (endNanos < open.startNanos()) {
                throw new IllegalArgumentException("Endzeit liegt vor dem Start der Span");
            }
            stack.pop();
            spans.add(new Span(open.name(), open.category(), open.startNanos(), endNanos - open.startNanos()));
        }

        /**
         * Liefert die abgeschlossenen Spannen in Abschlussreihenfolge.
         *
         * @return unveränderliche Kopie der Spannen
         */
        public List<Span> spans() {
            return List.copyOf(spans);
        }

        /**
         * Exportiert alle abgeschlossenen Spannen als Chrome-Trace-JSON.
         *
         * @return JSON-Text mit dem Feld {@code traceEvents}
         * @throws IllegalStateException wenn noch Spannen offen sind
         */
        public String toJson() {
            if (!stack.isEmpty()) {
                throw new IllegalStateException("ungeschlossene Spannen: " + stack.size());
            }
            JsonArray events = new JsonArray();
            for (Span span : spans) {
                JsonObject event = new JsonObject();
                event.addProperty("name", span.name());
                event.addProperty("cat", span.category().name().toLowerCase(Locale.ROOT));
                event.addProperty("ph", "X");
                event.addProperty("ts", span.startNanos() / 1000L);
                event.addProperty("dur", span.durationNanos() / 1000L);
                event.addProperty("pid", 1);
                event.addProperty("tid", 1);
                events.add(event);
            }
            JsonObject root = new JsonObject();
            root.add("traceEvents", events);
            return root.toString();
        }
    }
}
