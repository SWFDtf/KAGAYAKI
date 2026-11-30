package de.swfdtf.core;

import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * GPU-Timestamp-Query-Profiler pro Render-Pass ({@code #1245}).
 *
 * <p>Instrumentiert die Pässe {@link Pass} mit Hardware-Zeitstempeln ({@code glQueryCounter(..., GL_TIMESTAMP)}):
 * je Frame ein umschließendes Frame-Intervall und je Pass ein Intervall (je zwei Zeitstempel). Die Query-Sätze sind
 * mehrfach gepuffert (mindestens doppelt): Ein Satz wird erst beim Wiederverwenden bzw. per
 * {@link #collectAvailable()} ausgewertet und nur, wenn alle Ergebnisse als verfügbar gemeldet werden
 * ({@code GL_QUERY_RESULT_AVAILABLE}). Andernfalls wird der Frame verworfen — es gibt nie einen Pipeline-Stall
 * ({@code glFinish} oder blockierendes {@code GL_QUERY_RESULT}).</p>
 *
 * <p>Hinweis: Apple-OpenGL 4.1 (auf Metal) meldet für {@code GL_TIMESTAMP} 0 Zählerbits; dort wirft
 * {@link #openGl()}.</p>
 */
public final class GpuTimestampProfiler implements AutoCloseable {

    /** Instrumentierte Render-Pässe. */
    public enum Pass {
        /** Schatten-Pass. */
        SHADOW,
        /** Geometrie-Pass. */
        GEOMETRY,
        /** Post-Processing. */
        POST_FX,
        /** Text-Rendering. */
        TEXT,
        /** Studio-UI. */
        STUDIO_UI
    }

    /** Abstraktion von GPU-Intervall-Queries (OpenGL oder Test-Double). */
    public interface IntervalQueries {
        /**
         * Erzeugt ein Intervall-Query-Handle.
         *
         * @return Handle
         */
        int create();

        /**
         * Löscht ein Handle.
         *
         * @param interval Handle
         */
        void delete(int interval);

        /**
         * Markiert den Intervallbeginn im GPU-Befehlsstrom.
         *
         * @param interval Handle
         */
        void begin(int interval);

        /**
         * Markiert das Intervallende im GPU-Befehlsstrom.
         *
         * @param interval Handle
         */
        void end(int interval);

        /**
         * Nicht-blockierende Verfügbarkeitsprüfung ({@code GL_QUERY_RESULT_AVAILABLE}).
         *
         * @param interval Handle
         * @return {@code true}, wenn das Ergebnis vorliegt
         */
        boolean available(int interval);

        /**
         * Liest ein verfügbares Ergebnis.
         *
         * @param interval Handle
         * @return Intervalldauer in Nanosekunden
         */
        long nanos(int interval);
    }

    /**
     * Ausgewertete Zeiten eines Frames.
     *
     * @param frameIndex Frame-Nummer
     * @param frameNanos GPU-Zeit zwischen Frame-Start und Frame-Ende
     * @param passNanos  GPU-Zeit je {@link Pass} (Index = Ordinal; {@code 0} wenn nicht ausgeführt)
     */
    public record FrameTiming(long frameIndex, long frameNanos, long[] passNanos) {
        /** Kopiert die Pass-Zeiten. */
        public FrameTiming {
            passNanos = passNanos.clone();
        }

        /**
         * Liefert eine Kopie der Pass-Zeiten.
         *
         * @return Pass-Zeiten
         */
        @Override
        public long[] passNanos() {
            return passNanos.clone();
        }

        /**
         * Liefert die Zeit eines Passes.
         *
         * @param pass Pass
         * @return Nanosekunden
         */
        public long pass(Pass pass) {
            return passNanos[pass.ordinal()];
        }

        /**
         * Summe aller Pass-Zeiten.
         *
         * @return Nanosekunden
         */
        public long sumPassNanos() {
            return Arrays.stream(passNanos).sum();
        }

        /**
         * Relative Abweichung der Pass-Summe von der Frame-Zeit.
         *
         * @return {@code |Summe − Frame| / Frame}, {@code NaN} ohne Frame-Zeit
         */
        public double deviation() {
            return frameNanos <= 0 ? Double.NaN : Math.abs(sumPassNanos() - frameNanos) / (double) frameNanos;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof FrameTiming f && frameIndex == f.frameIndex && frameNanos == f.frameNanos
                    && Arrays.equals(passNanos, f.passNanos);
        }

        @Override
        public int hashCode() {
            return Objects.hash(frameIndex, frameNanos, Arrays.hashCode(passNanos));
        }

        @Override
        public String toString() {
            return "FrameTiming[" + frameIndex + ", frame=" + frameNanos + ", passes=" + Arrays.toString(passNanos)
                    + "]";
        }
    }

    private static final int PASSES = Pass.values().length;

    private final class Slot {
        final int frame;
        final int[] pass = new int[PASSES];
        final boolean[] used = new boolean[PASSES];
        long frameIndex = -1;
        boolean pending;

        Slot() {
            frame = queries.create();
            for (int i = 0; i < PASSES; i++) {
                pass[i] = queries.create();
            }
        }
    }

    private final IntervalQueries queries;
    private final Slot[] slots;
    private final Deque<FrameTiming> results = new ArrayDeque<>();
    private Slot current;
    private Pass openPass;
    private long frameCounter;
    private long droppedFrames;

    /**
     * Erzeugt einen Profiler.
     *
     * @param queries     Intervall-Query-Schnittstelle
     * @param bufferCount Anzahl der Query-Sätze (mindestens 2 = doppelt gepuffert)
     */
    public GpuTimestampProfiler(IntervalQueries queries, int bufferCount) {
        this.queries = Objects.requireNonNull(queries, "queries");
        if (bufferCount < 2) {
            throw new IllegalArgumentException("bufferCount >= 2 erforderlich");
        }
        this.slots = new Slot[bufferCount];
        for (int i = 0; i < bufferCount; i++) {
            slots[i] = new Slot();
        }
    }

    /**
     * Liefert die Zählerbreite von {@code GL_TIMESTAMP} ({@code 0} = nicht unterstützt).
     *
     * @return Zählerbits
     */
    public static int timestampCounterBits() {
        return GL15.glGetQueryi(GL33.GL_TIMESTAMP, GL15.GL_QUERY_COUNTER_BITS);
    }

    /**
     * OpenGL-Backend auf Basis von {@code glQueryCounter(..., GL_TIMESTAMP)} (zwei Zeitstempel je Intervall).
     * Erfordert einen aktuellen GL-3.3-Kontext mit {@link #timestampCounterBits()} {@code > 0}.
     *
     * @return Query-Schnittstelle
     * @throws IllegalStateException wenn der Treiber keine GPU-Zeitstempel liefert
     */
    public static IntervalQueries openGl() {
        if (timestampCounterBits() <= 0) {
            throw new IllegalStateException("Treiber liefert keine GL_TIMESTAMP-Zeitstempel (0 Zählerbits)");
        }
        return new IntervalQueries() {
            private final List<int[]> pairs = new ArrayList<>();

            @Override
            public int create() {
                pairs.add(new int[]{GL15.glGenQueries(), GL15.glGenQueries()});
                return pairs.size() - 1;
            }

            @Override
            public void delete(int interval) {
                GL15.glDeleteQueries(pairs.get(interval)[0]);
                GL15.glDeleteQueries(pairs.get(interval)[1]);
            }

            @Override
            public void begin(int interval) {
                GL33.glQueryCounter(pairs.get(interval)[0], GL33.GL_TIMESTAMP);
            }

            @Override
            public void end(int interval) {
                GL33.glQueryCounter(pairs.get(interval)[1], GL33.GL_TIMESTAMP);
            }

            @Override
            public boolean available(int interval) {
                int[] p = pairs.get(interval);
                return GL15.glGetQueryObjecti(p[0], GL15.GL_QUERY_RESULT_AVAILABLE) != 0
                        && GL15.glGetQueryObjecti(p[1], GL15.GL_QUERY_RESULT_AVAILABLE) != 0;
            }

            @Override
            public long nanos(int interval) {
                int[] p = pairs.get(interval);
                return GL33.glGetQueryObjecti64(p[1], GL15.GL_QUERY_RESULT)
                        - GL33.glGetQueryObjecti64(p[0], GL15.GL_QUERY_RESULT);
            }
        };
    }

    /** Beginnt einen Frame; wertet den wiederverwendeten Query-Satz nicht-blockierend aus. */
    public void beginFrame() {
        if (current != null) {
            throw new IllegalStateException("Frame bereits offen");
        }
        Slot slot = slots[(int) (frameCounter % slots.length)];
        if (slot.pending) {
            resolve(slot);
        }
        Arrays.fill(slot.used, false);
        slot.frameIndex = frameCounter++;
        current = slot;
        queries.begin(slot.frame);
    }

    /**
     * Beginnt einen Pass.
     *
     * @param pass Pass
     */
    public void beginPass(Pass pass) {
        if (current == null || openPass != null) {
            throw new IllegalStateException("Kein Frame offen oder Pass noch offen");
        }
        openPass = Objects.requireNonNull(pass, "pass");
        if (current.used[pass.ordinal()]) {
            throw new IllegalStateException("Pass " + pass + " bereits in diesem Frame gemessen");
        }
        current.used[pass.ordinal()] = true;
        queries.begin(current.pass[pass.ordinal()]);
    }

    /**
     * Beendet den offenen Pass.
     *
     * @param pass Pass (muss dem offenen entsprechen)
     */
    public void endPass(Pass pass) {
        if (openPass == null || openPass != pass) {
            throw new IllegalStateException("Pass " + pass + " ist nicht offen");
        }
        queries.end(current.pass[pass.ordinal()]);
        openPass = null;
    }

    /** Beendet den Frame; seine Queries werden frühestens beim Wiederverwenden des Satzes ausgewertet. */
    public void endFrame() {
        if (current == null || openPass != null) {
            throw new IllegalStateException("Kein Frame offen oder Pass noch offen");
        }
        queries.end(current.frame);
        current.pending = true;
        current = null;
    }

    /**
     * Wertet alle ausstehenden Sätze aus, deren Ergebnisse bereits verfügbar sind (nicht-blockierend).
     */
    public void collectAvailable() {
        for (Slot s : slots) {
            if (s.pending && s != current && allAvailable(s)) {
                resolve(s);
            }
        }
    }

    /**
     * Entnimmt die älteste ausgewertete Frame-Zeit.
     *
     * @return Frame-Zeit oder leer
     */
    public Optional<FrameTiming> poll() {
        return Optional.ofNullable(results.pollFirst());
    }

    /**
     * Anzahl verworfener Frames, deren Ergebnisse beim Wiederverwenden noch nicht vorlagen.
     *
     * @return verworfene Frames
     */
    public long droppedFrames() {
        return droppedFrames;
    }

    private boolean allAvailable(Slot s) {
        if (!queries.available(s.frame)) {
            return false;
        }
        for (int i = 0; i < PASSES; i++) {
            if (s.used[i] && !queries.available(s.pass[i])) {
                return false;
            }
        }
        return true;
    }

    private void resolve(Slot s) {
        s.pending = false;
        if (!allAvailable(s)) {
            droppedFrames++;
            return;
        }
        long[] passes = new long[PASSES];
        for (int i = 0; i < PASSES; i++) {
            if (s.used[i]) {
                passes[i] = queries.nanos(s.pass[i]);
            }
        }
        long frame = queries.nanos(s.frame);
        results.addLast(new FrameTiming(s.frameIndex, frame, passes));
    }

    @Override
    public void close() {
        for (Slot s : slots) {
            queries.delete(s.frame);
            for (int i = 0; i < PASSES; i++) {
                queries.delete(s.pass[i]);
            }
        }
    }
}
