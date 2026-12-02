package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Sample-genauer SMF-Event-Sequencer auf lock-freier Event-Timeline ({@code #2041}).
 *
 * <p>Beim Aufbau werden alle Tick-Zeitstempel einmalig über die Tempo-Map in absolute Sample-Frames umgerechnet. Die
 * Umrechnung ist <em>exakt ganzzahlig</em>: Je Tempo-Segment wird der Zähler {@code Σ ticks · tempo · sampleRate}
 * über dem festen Nenner {@code ticksPerQuarter · 10^6} akkumuliert und erst am Ende einmal gerundet. Dadurch gibt es
 * keinen kumulierenden Gleitkommafehler, und die Position bleibt über beliebig viele Takte an die Audio-Sample-Uhr
 * gekoppelt: der Sequencer zählt ausschließlich die gerenderten Frames.</p>
 *
 * <p>Die Timeline besteht aus unveränderlichen Struct-of-Arrays und wird nach dem Bau nie mehr verändert. Der
 * Render-Thread ruft {@link #render} allokationsfrei auf; der Steuer-Thread setzt {@link #seek}/{@link #setPlaying}
 * über {@link AtomicLong}/{@code volatile}, ohne Sperren.</p>
 */
public final class SmfSequencer {

    /**
     * Empfänger der Sequencer-Ereignisse (muss allokationsfrei arbeiten).
     */
    @FunctionalInterface
    public interface EventSink {

        /**
         * Wird je fälligem Ereignis aufgerufen.
         *
         * @param kind        Ereignisart
         * @param channel     MIDI-Kanal
         * @param d1          erster Datenwert
         * @param d2          zweiter Datenwert
         * @param frameOffset Frame-Offset innerhalb des gerade gerenderten Blocks
         */
        void onEvent(SmfParser.Kind kind, int channel, int d1, int d2, int frameOffset);
    }

    private static final long MICROS = 1_000_000L;
    private static final SmfParser.Kind[] KINDS = SmfParser.Kind.values();

    private final long[] frames;
    private final byte[] kinds;
    private final byte[] channels;
    private final int[] d1s;
    private final int[] d2s;
    private final long loopStartFrame;
    private final long loopEndFrame;
    private final boolean loop;
    private final long totalFrames;

    private final AtomicLong position = new AtomicLong();
    private final AtomicLong seekRequest = new AtomicLong(-1);
    private volatile boolean playing = true;
    private int cursor;
    private long loopCount;

    /**
     * Baut die Timeline.
     *
     * @param smf        dekodierte Datei
     * @param sampleRate Abtastrate in Hz
     */
    public SmfSequencer(SmfParser.SmfData smf, int sampleRate) {
        List<SmfParser.MidiEvent> ev = smf.events();
        long[] tempoTick = new long[ev.size() + 1];
        long[] tempoUs = new long[ev.size() + 1];
        long[] tempoBaseNum = new long[ev.size() + 1];
        int tempoCount = 1;
        tempoTick[0] = 0;
        tempoUs[0] = 500_000L;
        final long den = smf.ticksPerQuarter() > 0 ? (long) smf.ticksPerQuarter() * MICROS
                : (long) smf.ticksPerSecond() * MICROS;
        for (SmfParser.MidiEvent e : ev) {
            if (e.kind() != SmfParser.Kind.TEMPO) {
                continue;
            }
            if (e.tick() == tempoTick[tempoCount - 1]) {
                tempoUs[tempoCount - 1] = e.d1();
            } else {
                tempoBaseNum[tempoCount] = tempoBaseNum[tempoCount - 1]
                        + (e.tick() - tempoTick[tempoCount - 1]) * stepNum(tempoUs[tempoCount - 1], smf, sampleRate);
                tempoTick[tempoCount] = e.tick();
                tempoUs[tempoCount] = e.d1();
                tempoCount++;
            }
        }
        List<long[]> rows = new ArrayList<>();
        long ls = -1;
        long le = -1;
        int seg = 0;
        for (SmfParser.MidiEvent e : ev) {
            while (seg + 1 < tempoCount && tempoTick[seg + 1] <= e.tick()) {
                seg++;
            }
            long num = tempoBaseNum[seg] + (e.tick() - tempoTick[seg]) * stepNum(tempoUs[seg], smf, sampleRate);
            long frame = (num + den / 2) / den;
            if (e.kind() == SmfParser.Kind.LOOP_START && ls < 0) {
                ls = frame;
            } else if (e.kind() == SmfParser.Kind.LOOP_END && le < 0) {
                le = frame;
            }
            if (e.kind() != SmfParser.Kind.LOOP_START && e.kind() != SmfParser.Kind.LOOP_END) {
                rows.add(new long[] {frame, e.kind().ordinal(), e.channel(), e.d1(), e.d2()});
            }
        }
        int n = rows.size();
        frames = new long[n];
        kinds = new byte[n];
        channels = new byte[n];
        d1s = new int[n];
        d2s = new int[n];
        for (int i = 0; i < n; i++) {
            long[] r = rows.get(i);
            frames[i] = r[0];
            kinds[i] = (byte) r[1];
            channels[i] = (byte) r[2];
            d1s[i] = (int) r[3];
            d2s[i] = (int) r[4];
        }
        totalFrames = n == 0 ? 0 : frames[n - 1];
        loop = ls >= 0;
        loopStartFrame = Math.max(0, ls);
        loopEndFrame = le >= 0 ? le : totalFrames;
    }

    private static long stepNum(long tempoMicros, SmfParser.SmfData smf, int sampleRate) {
        return smf.ticksPerQuarter() > 0 ? tempoMicros * sampleRate : (long) sampleRate * MICROS;
    }

    /**
     * Anzahl der Ereignisse der Timeline.
     *
     * @return Ereigniszahl
     */
    public int eventCount() {
        return frames.length;
    }

    /**
     * Frame des letzten Ereignisses.
     *
     * @return Gesamtlänge in Frames
     */
    public long totalFrames() {
        return totalFrames;
    }

    /**
     * Frame des {@code i}-ten Ereignisses.
     *
     * @param index Ereignisindex
     * @return Frame
     */
    public long frameOf(int index) {
        return frames[index];
    }

    /**
     * Aktuelle Wiedergabeposition (gerenderte Frames innerhalb der Timeline).
     *
     * @return Position in Frames
     */
    public long positionFrames() {
        return position.get();
    }

    /**
     * Wie oft die Loop-Region bisher durchlaufen wurde.
     *
     * @return Loop-Durchläufe
     */
    public long loopCount() {
        return loopCount;
    }

    /**
     * Setzt Wiedergabe/Pause (thread-sicher).
     *
     * @param value {@code true} zum Abspielen
     */
    public void setPlaying(boolean value) {
        playing = value;
    }

    /**
     * Fordert einen Sprung an, der beim nächsten {@link #render} wirksam wird (thread-sicher).
     *
     * @param frame Zielposition in Frames
     */
    public void seek(long frame) {
        seekRequest.set(Math.max(0, frame));
    }

    /**
     * Rendert einen Block und liefert alle fälligen Ereignisse sample-genau; behandelt Loop-Sprünge innerhalb des
     * Blocks. Pausiert der Sequencer, wird die Position nicht verändert.
     *
     * @param blockFrames Blocklänge in Frames
     * @param sink        Ereignisempfänger
     */
    public void render(int blockFrames, EventSink sink) {
        long req = seekRequest.getAndSet(-1);
        if (req >= 0) {
            position.set(req);
            cursor = firstIndexAtOrAfter(req);
        }
        if (!playing) {
            return;
        }
        long pos = position.get();
        int done = 0;
        while (done < blockFrames) {
            long limit = loop && pos < loopEndFrame ? loopEndFrame : Long.MAX_VALUE;
            int span = (int) Math.min(blockFrames - done, limit - pos);
            if (span <= 0) {
                span = blockFrames - done;
            }
            long end = pos + span;
            while (cursor < frames.length && frames[cursor] < end) {
                if (frames[cursor] >= pos) {
                    sink.onEvent(KINDS[kinds[cursor]], channels[cursor], d1s[cursor], d2s[cursor],
                            done + (int) (frames[cursor] - pos));
                }
                cursor++;
            }
            pos = end;
            done += span;
            if (loop && pos >= loopEndFrame && loopEndFrame > loopStartFrame) {
                pos = loopStartFrame;
                cursor = firstIndexAtOrAfter(pos);
                loopCount++;
            }
        }
        position.set(pos);
    }

    private int firstIndexAtOrAfter(long frame) {
        int lo = 0;
        int hi = frames.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (frames[mid] < frame) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }
}
