package de.swfdtf.core;

import jdk.jfr.Category;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.Timespan;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Zero-Allocation-Profiler-Marker mit Ringpuffer, JFR-Export und optionalem Socket-Stream ({@code #3446}).
 *
 * <p><b>Heißer Pfad:</b> {@link #begin(int)}/{@link #end(int)} schreiben genau einen {@code long} in einen vorab
 * allozierten Ring (44 Bit ns seit Frame-Beginn, 19 Bit Marker-Kennung, 1 End-Bit) – keine Objekte, keine
 * Sperren. Eine Instanz gehört genau einem Thread (typisch: Haupt-/Render-Thread); weitere Threads erhalten eigene
 * Instanzen.</p>
 *
 * <p><b>Zeitquelle:</b> {@link System#nanoTime()} kostet auf macOS/aarch64 rund 16 ns und würde 10.000
 * Begin/End-Paare auf ≈ 0,34 ms treiben. Im Standardmodus {@link ClockMode#TICKER} schreibt daher ein
 * prozessweiter Daemon-„Ticker“-Thread fortlaufend {@code nanoTime()} in ein gepolstertes statisches Array, das die
 * Marker ohne Barriere lesen (analog zu Tracys TSC-Lesen). Auflösung ≈ 30 ns; Preis: ein Kern spinnt, solange ein
 * Profiler offen ist – daher nur in Profiling-Sitzungen verwenden und mit {@link #close()} beenden.
 * {@link ClockMode#PRECISE} liest {@code nanoTime()} direkt (exakt, aber teurer).</p>
 *
 * <p><b>Export:</b> {@link #endFrame()} exportiert automatisch (abschaltbar) per
 * {@link #exportLastFrameToJfr()} je Scope ein JFR-Event {@link ScopeEvent}
 * ({@code de.swfdtf.ProfilerScope}); {@link #streamLastFrame(WritableByteChannel)} schreibt den Frame in einem
 * kompakten Binärformat auf einen Kanal (z. B. {@code SocketChannel} zu einem Tracy-Bridge-Empfänger). Das
 * Format ist <em>nicht</em> das native Tracy-Protokoll, sondern ein eigenes, dokumentiertes Rahmenformat:
 * {@code int magic 'KTRC', long frameIndex, int eventCount}, dann je Event {@code int header, long nanos}
 * (Little Endian; {@code header = markerId << 1 | endBit}). Beide Exporte laufen außerhalb des heißen Pfads.</p>
 */
public final class FrameProfiler implements AutoCloseable {

    /** Magic des Stream-Rahmens ({@code 'KTRC'}). */
    public static final int STREAM_MAGIC = 0x4B545243;

    /** Standardkapazität des Ringpuffers in Events (= 32.768 Begin/End-Paare). */
    public static final int DEFAULT_CAPACITY = 1 << 16;

    private static final int MAX_DEPTH = 256;
    private static final int MAX_MARKERS = 1 << 19;
    private static final int TIME_SHIFT = 20;
    private static final long LOW_MASK = (1L << TIME_SHIFT) - 1;
    /** Wiederverwendetes Event nur für {@code isEnabled()}-Prüfungen (keine Allokation je Frame). */
    private static final ScopeEvent JFR_PROBE = new ScopeEvent();
    private static final int STREAM_HEADER_BYTES = 16;
    private static final int STREAM_EVENT_BYTES = 12;

    /** Zeitquelle der Marker. */
    public enum ClockMode {
        /** Ticker-Thread liefert Zeitstempel (≈ 30 ns Auflösung, ein spinnender Kern). */
        TICKER,
        /** Direkter {@link System#nanoTime()}-Aufruf je Marker. */
        PRECISE
    }

    /** JFR-Event eines abgeschlossenen Scopes. */
    @Name("de.swfdtf.ProfilerScope")
    @Label("KAGAYAKI Profiler Scope")
    @Category({"KAGAYAKI", "Profiler"})
    public static final class ScopeEvent extends Event {
        /** Name des Markers. */
        @Label("Marker")
        public String marker;
        /** Frame-Index. */
        @Label("Frame")
        public long frame;
        /** Startzeit ({@code nanoTime}-Basis). */
        @Label("Start")
        public long startNanos;
        /** Dauer des Scopes. */
        @Label("Duration")
        @Timespan(Timespan.NANOSECONDS)
        public long durationNanos;
        /** Schachtelungstiefe. */
        @Label("Depth")
        public int depth;

        /** Erzeugt ein leeres Event. */
        public ScopeEvent() {
        }
    }

    /** Wiederverwendbarer Scope für {@code try (var s = profiler.scope(id)) { … }} ohne Allokation. */
    public final class Scope implements AutoCloseable {
        private Scope() {
        }

        /** Beendet den innersten offenen Scope. */
        @Override
        public void close() {
            if (stackDepth > 0) {
                stackDepth--;
            }
            end(stackDepth < MAX_DEPTH ? openStack[stackDepth] : 0);
        }
    }

    private final ClockMode clockMode;
    private final boolean useTicker;
    private final int mask;
    /** Gepackte Events: Bits 63..20 = ns seit Frame-Basis, Bits 19..1 = Marker, Bit 0 = End-Bit. */
    private final long[] ring;
    private final int[] openStack = new int[MAX_DEPTH];
    private final Scope scope = new Scope();
    private final List<String> markerNames = new ArrayList<>();
    private boolean closed;
    private boolean autoJfrExport = true;
    private int stackDepth;
    private long writeIndex;
    private long frameStart;
    private long frameBase;
    private long lastFrameBase;
    private long lastFrameStart;
    private long lastFrameEnd;
    private long frameIndex = -1L;
    private long droppedEvents;
    private ByteBuffer streamBuffer;

    /** Erzeugt einen Profiler mit {@link ClockMode#TICKER} und {@link #DEFAULT_CAPACITY}. */
    public FrameProfiler() {
        this(ClockMode.TICKER, DEFAULT_CAPACITY);
    }

    /**
     * Erzeugt einen Profiler.
     *
     * @param clockMode Zeitquelle
     * @param capacity  Kapazität in Events (wird auf eine Zweierpotenz aufgerundet, mindestens 2)
     */
    public FrameProfiler(ClockMode clockMode, int capacity) {
        this.clockMode = Objects.requireNonNull(clockMode, "clockMode");
        this.useTicker = clockMode == ClockMode.TICKER;
        if (capacity < 2) {
            throw new IllegalArgumentException("capacity < 2: " + capacity);
        }
        int cap = Integer.highestOneBit(capacity - 1) << 1;
        this.mask = cap - 1;
        this.ring = new long[cap];
        if (clockMode == ClockMode.TICKER) {
            SharedTicker.acquire();
        }
    }

    /**
     * Prozessweiter Ticker (referenzgezählt): ein Daemon-Thread schreibt {@code nanoTime()} per Opaque-Zugriff
     * in ein gepolstertes statisches Array, sodass die Ringpuffer-Felder der Profiler nicht in derselben
     * Cache-Line liegen (kein False Sharing).
     */
    private static final class SharedTicker {
        /** Gepolstertes Array (je 128 Byte vor/nach dem Slot, Apple-Cache-Line); Zeitstempel in {@link #SLOT}. */
        static final long[] CLOCK = new long[2 * 16 + 1];
        static final int SLOT = 16;
        private static final VarHandle ELEMENT = MethodHandles.arrayElementVarHandle(long[].class);
        private static int users;
        private static Thread thread;
        private static volatile boolean running;

        private SharedTicker() {
        }

        /**
         * Absichtlich einfacher (nicht-volatiler) Lesezugriff: Da die Marker in ein {@code long[]} schreiben, das
         * aus Sicht des JIT mit {@link #CLOCK} aliasen kann, wird der Wert bei jedem Marker neu geladen, ohne dass
         * eine Speicherbarriere den Schreibindex aus dem Register zwingt. Der JMM garantiert hier keine Aktualität;
         * für Profiling-Zeitstempel ist das akzeptiert (gemessene Auflösung ≈ 30 ns).
         */
        static long read() {
            return CLOCK[SLOT];
        }

        static synchronized void acquire() {
            if (users++ == 0) {
                running = true;
                ELEMENT.setOpaque(CLOCK, SLOT, System.nanoTime());
                Thread t = new Thread(SharedTicker::spin, "kagayaki-profiler-ticker");
                t.setDaemon(true);
                thread = t;
                t.start();
            }
        }

        static synchronized void release() {
            if (--users == 0) {
                running = false;
                try {
                    thread.join(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                thread = null;
            }
        }

        private static void spin() {
            while (running) {
                ELEMENT.setOpaque(CLOCK, SLOT, System.nanoTime());
                Thread.onSpinWait();
            }
        }
    }

    /**
     * Registriert einen Marker-Namen (Setup-Phase, nicht im heißen Pfad).
     *
     * @param name Name des Markers
     * @return Marker-Kennung
     */
    public int registerMarker(String name) {
        Objects.requireNonNull(name, "name");
        if (markerNames.size() >= MAX_MARKERS) {
            throw new IllegalStateException("mehr als " + MAX_MARKERS + " Marker");
        }
        markerNames.add(name);
        return markerNames.size() - 1;
    }

    /**
     * Liefert den Namen einer Marker-Kennung.
     *
     * @param markerId Kennung
     * @return Name
     */
    public String markerName(int markerId) {
        return markerNames.get(markerId);
    }

    private long now() {
        return useTicker ? SharedTicker.read() : System.nanoTime();
    }

    /** Beginnt einen neuen Frame. */
    public void beginFrame() {
        frameIndex++;
        frameStart = writeIndex;
        frameBase = now();
        stackDepth = 0;
    }

    /**
     * Beendet den laufenden Frame; die Events bleiben bis zum Überschreiben im Ring abrufbar.
     *
     * @return Anzahl der Events des Frames
     */
    public int endFrame() {
        lastFrameStart = frameStart;
        lastFrameEnd = writeIndex;
        lastFrameBase = frameBase;
        long count = lastFrameEnd - lastFrameStart;
        if (count > ring.length) {
            droppedEvents += count - ring.length;
            lastFrameStart = lastFrameEnd - ring.length;
        }
        if (autoJfrExport && JFR_PROBE.isEnabled()) {
            exportLastFrameToJfr();
        }
        return (int) (lastFrameEnd - lastFrameStart);
    }

    /**
     * Schaltet den automatischen JFR-Export in {@link #endFrame()} (Standard: an). Ist keine JFR-Aufzeichnung
     * mit {@code de.swfdtf.ProfilerScope} aktiv, kostet die Prüfung nur einen Flag-Lesezugriff.
     *
     * @param enabled {@code true} für automatischen Export
     */
    public void setAutoJfrExport(boolean enabled) {
        this.autoJfrExport = enabled;
    }

    /**
     * Öffnet einen Scope (heißer Pfad, allokationsfrei).
     *
     * @param markerId Kennung aus {@link #registerMarker(String)}
     */
    public void begin(int markerId) {
        long w = writeIndex;
        ring[(int) w & mask] = ((now() - frameBase) << TIME_SHIFT) | ((long) markerId << 1);
        writeIndex = w + 1;
    }

    /**
     * Schließt einen Scope (heißer Pfad, allokationsfrei).
     *
     * @param markerId Kennung des Scopes
     */
    public void end(int markerId) {
        long w = writeIndex;
        ring[(int) w & mask] = ((now() - frameBase) << TIME_SHIFT) | ((long) markerId << 1) | 1L;
        writeIndex = w + 1;
    }

    /**
     * Öffnet einen Scope und liefert das wiederverwendbare {@link Scope}-Objekt für try-with-resources.
     *
     * @param markerId Kennung
     * @return wiederverwendeter Scope (keine Allokation)
     */
    public Scope scope(int markerId) {
        if (stackDepth < MAX_DEPTH) {
            openStack[stackDepth] = markerId;
        }
        stackDepth++;
        begin(markerId);
        return scope;
    }

    /**
     * Anzahl der Events des zuletzt beendeten Frames.
     *
     * @return Eventanzahl
     */
    public int lastFrameEventCount() {
        return (int) (lastFrameEnd - lastFrameStart);
    }

    /**
     * Marker-Kennung eines Events des letzten Frames.
     *
     * @param i Index innerhalb des Frames
     * @return Marker-Kennung
     */
    public int lastFrameMarker(int i) {
        return (int) ((ring[slot(i)] & LOW_MASK) >>> 1);
    }

    /**
     * Gibt an, ob ein Event des letzten Frames ein End-Event ist.
     *
     * @param i Index innerhalb des Frames
     * @return {@code true} für End-Events
     */
    public boolean lastFrameIsEnd(int i) {
        return (ring[slot(i)] & 1L) != 0;
    }

    /**
     * Zeitstempel eines Events des letzten Frames.
     *
     * @param i Index innerhalb des Frames
     * @return Zeitstempel in ns ({@code nanoTime}-Basis)
     */
    public long lastFrameNanos(int i) {
        return lastFrameBase + (ring[slot(i)] >>> TIME_SHIFT);
    }

    private int slot(int i) {
        if (i < 0 || i >= lastFrameEventCount()) {
            throw new IndexOutOfBoundsException(i);
        }
        return (int) (lastFrameStart + i) & mask;
    }

    /**
     * Index des zuletzt begonnenen Frames.
     *
     * @return Frame-Index ({@code -1} vor dem ersten Frame)
     */
    public long frameIndex() {
        return frameIndex;
    }

    /**
     * Anzahl verworfener Events durch Ringüberlauf.
     *
     * @return verworfene Events
     */
    public long droppedEvents() {
        return droppedEvents;
    }

    /**
     * Exportiert alle abgeschlossenen Scopes des letzten Frames als JFR-Events ({@link ScopeEvent}). Ist der
     * Event-Typ in keiner Aufzeichnung aktiv, wird nichts erzeugt.
     *
     * @return Anzahl committeter Events
     */
    public int exportLastFrameToJfr() {
        if (!JFR_PROBE.isEnabled()) {
            return 0;
        }
        int[] stackIdx = new int[MAX_DEPTH];
        int depth = 0;
        int committed = 0;
        int count = lastFrameEventCount();
        for (int i = 0; i < count; i++) {
            if (!lastFrameIsEnd(i)) {
                if (depth < MAX_DEPTH) {
                    stackIdx[depth] = i;
                }
                depth++;
            } else if (depth > 0) {
                depth--;
                if (depth < MAX_DEPTH) {
                    int b = stackIdx[depth];
                    ScopeEvent e = new ScopeEvent();
                    e.marker = markerName(lastFrameMarker(b));
                    e.frame = frameIndex;
                    e.startNanos = lastFrameNanos(b);
                    e.durationNanos = lastFrameNanos(i) - e.startNanos;
                    e.depth = depth;
                    e.commit();
                    committed++;
                }
            }
        }
        return committed;
    }

    /**
     * Schreibt den letzten Frame im {@code KTRC}-Rahmenformat auf einen Kanal (z. B. einen {@code SocketChannel}).
     *
     * @param channel Zielkanal
     * @return geschriebene Bytes
     * @throws IOException bei Schreibfehlern
     */
    public int streamLastFrame(WritableByteChannel channel) throws IOException {
        Objects.requireNonNull(channel, "channel");
        int count = lastFrameEventCount();
        int bytes = STREAM_HEADER_BYTES + count * STREAM_EVENT_BYTES;
        if (streamBuffer == null || streamBuffer.capacity() < bytes) {
            streamBuffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.LITTLE_ENDIAN);
        }
        ByteBuffer buf = streamBuffer.clear();
        buf.putInt(STREAM_MAGIC).putLong(frameIndex).putInt(count);
        for (int i = 0; i < count; i++) {
            long v = ring[(int) (lastFrameStart + i) & mask];
            buf.putInt((int) (v & LOW_MASK)).putLong(lastFrameBase + (v >>> TIME_SHIFT));
        }
        buf.flip();
        int written = 0;
        while (buf.hasRemaining()) {
            written += channel.write(buf);
        }
        return written;
    }

    /**
     * Schreibt die Namenstabelle ({@code int count}, je Name {@code int len, UTF-8-Bytes}) auf einen Kanal.
     *
     * @param channel Zielkanal
     * @return geschriebene Bytes
     * @throws IOException bei Schreibfehlern
     */
    public int streamMarkerNames(WritableByteChannel channel) throws IOException {
        Objects.requireNonNull(channel, "channel");
        List<byte[]> encoded = new ArrayList<>(markerNames.size());
        int bytes = 4;
        for (String n : markerNames) {
            byte[] b = n.getBytes(StandardCharsets.UTF_8);
            encoded.add(b);
            bytes += 4 + b.length;
        }
        ByteBuffer buf = ByteBuffer.allocate(bytes).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(encoded.size());
        for (byte[] b : encoded) {
            buf.putInt(b.length).put(b);
        }
        buf.flip();
        int written = 0;
        while (buf.hasRemaining()) {
            written += channel.write(buf);
        }
        return written;
    }

    /** Gibt den Ticker frei (der letzte offene Profiler stoppt den Ticker-Thread); idempotent. */
    @Override
    public void close() {
        if (!closed) {
            closed = true;
            if (clockMode == ClockMode.TICKER) {
                SharedTicker.release();
            }
        }
    }
}
