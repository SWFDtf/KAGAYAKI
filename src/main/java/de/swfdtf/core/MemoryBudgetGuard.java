package de.swfdtf.core;

import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Memory-Budget-Wächter und Leak-Detektor für native Speicher-Arenen ({@code #3449}).
 *
 * <p>Java 21 führt {@code java.lang.foreign.Arena} nur als Preview; der Wächter verwaltet daher eigene
 * {@link TrackedArena}-Instanzen, die nativen Speicher über {@link MemoryUtil#memAlloc(int)} beziehen und beim
 * {@link TrackedArena#close()} gesammelt freigeben – dieselbe Lebensdauer-Semantik wie eine begrenzte Arena.</p>
 *
 * <ul>
 *   <li><b>Tracking:</b> Jede offene Arena ist registriert; {@link #usedBytes()} summiert alle lebenden
 *   Allokationen.</li>
 *   <li><b>Hartes Budget:</b> Eine Allokation, die das Budget überschreiten würde, wird <em>vor</em> dem
 *   {@code malloc} mit {@link BudgetExceededException} abgewiesen.</li>
 *   <li><b>Stacktrace-Capture (Debug-Build):</b> Im Debug-Modus speichert jede Arena den Stacktrace ihrer
 *   Öffnung und jeder Allokation (per {@link StackWalker}, ohne interne Frames des Wächters).</li>
 *   <li><b>Shutdown-Report:</b> {@link #shutdown()} gibt nicht geschlossene Arenen frei und liefert einen
 *   {@link LeakReport} mit den exakten Allokations-Stacktraces.</li>
 * </ul>
 */
public final class MemoryBudgetGuard {

    /** System-Property, die den Debug-Modus (Stacktrace-Capture) standardmäßig aktiviert. */
    public static final String DEBUG_PROPERTY = "kagayaki.debug";

    private static final StackWalker WALKER = StackWalker.getInstance();

    private final long budgetBytes;
    private final boolean debug;
    private final Set<TrackedArena> openArenas = new LinkedHashSet<>();
    private long usedBytes;
    private long peakBytes;

    /** Abweisung einer Allokation wegen Budgetüberschreitung. */
    public static final class BudgetExceededException extends KagayakiException {
        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Exception.
         *
         * @param message Beschreibung
         */
        public BudgetExceededException(String message) {
            super("MEMORY_BUDGET", message);
        }
    }

    /**
     * Eine Allokation innerhalb einer Arena.
     *
     * @param bytes      Größe in Bytes
     * @param stackTrace Allokations-Stacktrace (leer außerhalb des Debug-Modus)
     */
    public record Allocation(long bytes, List<StackTraceElement> stackTrace) {
        /**
         * Kanonischer Konstruktor.
         *
         * @param bytes      Größe
         * @param stackTrace Stacktrace
         */
        public Allocation {
            stackTrace = List.copyOf(stackTrace);
        }
    }

    /**
     * Eine beim Shutdown nicht geschlossene Arena.
     *
     * @param name        Name der Arena
     * @param bytes       noch belegte Bytes
     * @param openedAt    Stacktrace der Öffnung (leer außerhalb des Debug-Modus)
     * @param allocations alle noch lebenden Allokationen
     */
    public record LeakedArena(String name, long bytes, List<StackTraceElement> openedAt,
                              List<Allocation> allocations) {
        /**
         * Kanonischer Konstruktor.
         *
         * @param name        Name
         * @param bytes       Bytes
         * @param openedAt    Öffnungs-Stacktrace
         * @param allocations Allokationen
         */
        public LeakedArena {
            openedAt = List.copyOf(openedAt);
            allocations = List.copyOf(allocations);
        }
    }

    /**
     * Shutdown-Report.
     *
     * @param leaks      nicht geschlossene Arenen
     * @param peakBytes  Spitzenbelegung während der Laufzeit
     * @param budget     Budget in Bytes
     */
    public record LeakReport(List<LeakedArena> leaks, long peakBytes, long budget) {
        /**
         * Kanonischer Konstruktor.
         *
         * @param leaks     Lecks
         * @param peakBytes Spitzenbelegung
         * @param budget    Budget
         */
        public LeakReport {
            leaks = List.copyOf(leaks);
        }

        /**
         * Gibt an, ob keine Lecks vorliegen.
         *
         * @return {@code true} ohne Lecks
         */
        public boolean clean() {
            return leaks.isEmpty();
        }

        /**
         * Formatiert den Report als lesbaren Text inklusive aller Stacktraces.
         *
         * @return Report-Text
         */
        public String format() {
            StringBuilder sb = new StringBuilder();
            sb.append("Memory-Shutdown-Report: ").append(leaks.size()).append(" nicht geschlossene Arena(s), Peak ")
                    .append(peakBytes).append(" / Budget ").append(budget).append(" Bytes\n");
            for (LeakedArena leak : leaks) {
                sb.append("LEAK Arena '").append(leak.name()).append("' (").append(leak.bytes()).append(" Bytes)\n");
                appendTrace(sb, "  geöffnet bei", leak.openedAt());
                for (Allocation a : leak.allocations()) {
                    appendTrace(sb, "  Allokation " + a.bytes() + " Bytes bei", a.stackTrace());
                }
            }
            return sb.toString();
        }

        private static void appendTrace(StringBuilder sb, String title, List<StackTraceElement> trace) {
            sb.append(title).append(trace.isEmpty() ? " (kein Stacktrace, Debug-Modus aus)\n" : "\n");
            for (StackTraceElement e : trace) {
                sb.append("    at ").append(e).append('\n');
            }
        }
    }

    /** Eine nachverfolgte Arena; Speicher lebt bis {@link #close()}. Thread-sicher über den Wächter. */
    public final class TrackedArena implements AutoCloseable {
        private final String name;
        private final List<StackTraceElement> openedAt;
        private final List<ByteBuffer> buffers = new ArrayList<>();
        private final List<Allocation> allocations = new ArrayList<>();
        private long bytes;
        private boolean closed;

        private TrackedArena(String name, List<StackTraceElement> openedAt) {
            this.name = name;
            this.openedAt = openedAt;
        }

        /**
         * Name der Arena.
         *
         * @return Name
         */
        public String name() {
            return name;
        }

        /**
         * Allokiert nativen Speicher (nicht initialisiert) innerhalb dieser Arena.
         *
         * @param size Größe in Bytes (&gt; 0)
         * @return nativer Puffer, gültig bis {@link #close()}
         * @throws BudgetExceededException wenn das Budget überschritten würde
         * @throws IllegalStateException   wenn die Arena geschlossen ist
         */
        public ByteBuffer allocate(int size) {
            if (size <= 0) {
                throw new IllegalArgumentException("size <= 0: " + size);
            }
            List<StackTraceElement> trace = debug ? captureStack() : List.of();
            synchronized (MemoryBudgetGuard.this) {
                if (closed) {
                    throw new IllegalStateException("Arena '" + name + "' ist geschlossen");
                }
                if (usedBytes + size > budgetBytes) {
                    throw new BudgetExceededException("Allokation von " + size + " Bytes in Arena '" + name
                            + "' überschreitet Budget: belegt " + usedBytes + " / " + budgetBytes);
                }
                ByteBuffer buf = MemoryUtil.memAlloc(size);
                buffers.add(buf);
                allocations.add(new Allocation(size, trace));
                bytes += size;
                usedBytes += size;
                peakBytes = Math.max(peakBytes, usedBytes);
                return buf;
            }
        }

        /**
         * Belegte Bytes dieser Arena.
         *
         * @return Bytes
         */
        public long allocatedBytes() {
            synchronized (MemoryBudgetGuard.this) {
                return bytes;
            }
        }

        /**
         * Gibt an, ob die Arena geschlossen ist.
         *
         * @return {@code true} nach {@link #close()}
         */
        public boolean isClosed() {
            synchronized (MemoryBudgetGuard.this) {
                return closed;
            }
        }

        /** Gibt den gesamten Speicher der Arena frei (idempotent). */
        @Override
        public void close() {
            synchronized (MemoryBudgetGuard.this) {
                if (closed) {
                    return;
                }
                closed = true;
                for (ByteBuffer b : buffers) {
                    MemoryUtil.memFree(b);
                }
                buffers.clear();
                usedBytes -= bytes;
                bytes = 0L;
                openArenas.remove(this);
            }
        }

        private LeakedArena snapshot() {
            return new LeakedArena(name, bytes, openedAt, allocations);
        }
    }

    /**
     * Erzeugt einen Wächter; Debug-Modus gemäß {@value #DEBUG_PROPERTY} oder aktivierten Assertions.
     *
     * @param budgetBytes hartes Budget in Bytes
     */
    public MemoryBudgetGuard(long budgetBytes) {
        this(budgetBytes, Boolean.getBoolean(DEBUG_PROPERTY) || MemoryBudgetGuard.class.desiredAssertionStatus());
    }

    /**
     * Erzeugt einen Wächter.
     *
     * @param budgetBytes hartes Budget in Bytes (&gt; 0)
     * @param debug       Stacktrace-Capture aktivieren
     */
    public MemoryBudgetGuard(long budgetBytes, boolean debug) {
        if (budgetBytes <= 0L) {
            throw new IllegalArgumentException("budgetBytes <= 0: " + budgetBytes);
        }
        this.budgetBytes = budgetBytes;
        this.debug = debug;
    }

    /**
     * Öffnet eine neue, nachverfolgte Arena.
     *
     * @param name Name für Reports
     * @return Arena
     */
    public TrackedArena openArena(String name) {
        Objects.requireNonNull(name, "name");
        TrackedArena arena = new TrackedArena(name, debug ? captureStack() : List.of());
        synchronized (this) {
            openArenas.add(arena);
        }
        return arena;
    }

    /**
     * Summe aller lebenden Allokationen.
     *
     * @return Bytes
     */
    public synchronized long usedBytes() {
        return usedBytes;
    }

    /**
     * Spitzenbelegung.
     *
     * @return Bytes
     */
    public synchronized long peakBytes() {
        return peakBytes;
    }

    /**
     * Budget.
     *
     * @return Bytes
     */
    public long budgetBytes() {
        return budgetBytes;
    }

    /**
     * Gibt an, ob Stacktraces erfasst werden.
     *
     * @return Debug-Modus
     */
    public boolean debug() {
        return debug;
    }

    /**
     * Anzahl offener Arenen.
     *
     * @return Anzahl
     */
    public synchronized int openArenaCount() {
        return openArenas.size();
    }

    /**
     * Beendet den Wächter: erstellt den Report über alle nicht geschlossenen Arenen und gibt deren Speicher frei.
     *
     * @return Shutdown-Report
     */
    public synchronized LeakReport shutdown() {
        List<LeakedArena> leaks = new ArrayList<>();
        for (TrackedArena arena : List.copyOf(openArenas)) {
            leaks.add(arena.snapshot());
            arena.close();
        }
        return new LeakReport(leaks, peakBytes, budgetBytes);
    }

    private static List<StackTraceElement> captureStack() {
        String self = MemoryBudgetGuard.class.getName();
        return WALKER.walk(frames -> frames
                .dropWhile(f -> f.getClassName().equals(self) || f.getClassName().startsWith(self + "$"))
                .map(StackWalker.StackFrame::toStackTraceElement)
                .toList());
    }
}
