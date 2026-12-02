package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link SmfParser} und {@link SmfSequencer} ({@code #2041}).
 */
class SmfSequencerTest {

    private static final int PPQ = 480;
    private static final int SAMPLE_RATE = 48_000;

    /** Rohereignis eines Test-SMF. */
    private record Raw(long tick, byte[] data) { }

    private static void vlq(ByteArrayOutputStream out, long v) {
        byte[] buf = new byte[5];
        int n = 0;
        buf[n++] = (byte) (v & 0x7F);
        while ((v >>= 7) > 0) {
            buf[n++] = (byte) ((v & 0x7F) | 0x80);
        }
        for (int i = n - 1; i >= 0; i--) {
            out.write(buf[i]);
        }
    }

    private static byte[] track(List<Raw> events) {
        events.sort(Comparator.comparingLong(Raw::tick));
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        long last = 0;
        for (Raw e : events) {
            vlq(body, e.tick() - last);
            body.writeBytes(e.data());
            last = e.tick();
        }
        body.writeBytes(new byte[] {0, (byte) 0xFF, 0x2F, 0});
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes("MTrk".getBytes(StandardCharsets.ISO_8859_1));
        int len = body.size();
        out.writeBytes(new byte[] {(byte) (len >>> 24), (byte) (len >>> 16), (byte) (len >>> 8), (byte) len});
        out.writeBytes(body.toByteArray());
        return out.toByteArray();
    }

    private static byte[] smf(int format, int ppq, List<byte[]> tracks) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes("MThd".getBytes(StandardCharsets.ISO_8859_1));
        out.writeBytes(new byte[] {0, 0, 0, 6, 0, (byte) format, (byte) (tracks.size() >> 8), (byte) tracks.size(),
            (byte) (ppq >> 8), (byte) ppq});
        for (byte[] t : tracks) {
            out.writeBytes(t);
        }
        return out.toByteArray();
    }

    private static Raw tempo(long tick, int micros) {
        return new Raw(tick, new byte[] {(byte) 0xFF, 0x51, 3, (byte) (micros >> 16), (byte) (micros >> 8),
            (byte) micros});
    }

    private static Raw marker(long tick, String text) {
        byte[] t = text.getBytes(StandardCharsets.ISO_8859_1);
        byte[] d = new byte[3 + t.length];
        d[0] = (byte) 0xFF;
        d[1] = 0x06;
        d[2] = (byte) t.length;
        System.arraycopy(t, 0, d, 3, t.length);
        return new Raw(tick, d);
    }

    private static Raw ch(long tick, int status, int a, int b) {
        return new Raw(tick, new byte[] {(byte) status, (byte) a, (byte) b});
    }

    /** Akzeptanz: 16-Kanal-SMF, 1.000 Takte, Drift gegen parallel laufendes Audio unter 1 ms. */
    @Test
    void sixteenChannelFileKeepsSampleSyncAfterThousandBars() throws IOException {
        int bars = 1000;
        int beatsPerBar = 4;
        List<byte[]> tracks = new ArrayList<>();
        List<Raw> conductor = new ArrayList<>();
        // Tempo-Wechsel mit krummen Werten, damit Rundungsfehler sichtbar würden
        long[][] tempos = {{0, 500_000}, {(long) 250 * 4 * PPQ, 486_207}, {(long) 600 * 4 * PPQ, 645_161},
            {(long) 850 * 4 * PPQ, 412_371}};
        for (long[] t : tempos) {
            conductor.add(tempo(t[0], (int) t[1]));
        }
        tracks.add(track(conductor));
        for (int c = 0; c < 16; c++) {
            List<Raw> ev = new ArrayList<>();
            for (int beat = 0; beat < bars * beatsPerBar; beat++) {
                long tick = (long) beat * PPQ;
                ev.add(ch(tick, 0x90 | c, 36 + c, 100));
                ev.add(ch(tick + PPQ / 2, 0x80 | c, 36 + c, 0));
            }
            tracks.add(track(ev));
        }
        SmfParser.SmfData data = SmfParser.parse(smf(1, PPQ, tracks));
        assertEquals(1, data.format());
        assertEquals(17, data.trackCount());
        SmfSequencer seq = new SmfSequencer(data, SAMPLE_RATE);
        assertEquals(16 * 2 * bars * beatsPerBar, seq.eventCount() - 4);

        // Paralleles Audio: beliebige Blockgröße (hier 441), Sequencer zählt nur gerenderte Frames.
        List<long[]> arrivals = new ArrayList<>();
        long[] audioClock = {0};
        int block = 441;
        long total = seq.totalFrames() + 2L * block;
        while (audioClock[0] < total) {
            final long start = audioClock[0];
            seq.render(block, (kind, channel, d1, d2, off) -> {
                if (kind != SmfParser.Kind.TEMPO) {
                    arrivals.add(new long[] {start + off});
                }
            });
            audioClock[0] += block;
        }
        assertEquals(audioClock[0], seq.positionFrames(), "Sequencer-Position == Audio-Sample-Uhr");

        // Referenz: exakte Zeit je Tick per BigDecimal
        MathContext mc = new MathContext(50);
        double maxDriftMs = 0.0;
        int a = 0;
        for (int beat = 0; beat < bars * beatsPerBar; beat += 1) {
            long tick = (long) beat * PPQ;
            BigDecimal ideal = idealFrames(tick, tempos, mc);
            long frame = arrivals.get(a)[0];
            double driftMs = Math.abs(ideal.doubleValue() - frame) / SAMPLE_RATE * 1000.0;
            maxDriftMs = Math.max(maxDriftMs, driftMs);
            a += 32;
        }
        assertEquals(bars * beatsPerBar * 32, a);
        assertTrue(maxDriftMs < 1.0, "Drift " + maxDriftMs + " ms");
        // exakt ganzzahlig: höchstens 0,5 Frame Rundungsfehler
        assertTrue(maxDriftMs <= 0.5 / SAMPLE_RATE * 1000.0 + 1.0e-9, "Rundungsfehler " + maxDriftMs + " ms");
    }

    private static BigDecimal idealFrames(long tick, long[][] tempos, MathContext mc) {
        BigDecimal frames = BigDecimal.ZERO;
        for (int i = 0; i < tempos.length; i++) {
            long from = tempos[i][0];
            long to = i + 1 < tempos.length ? Math.min(tick, tempos[i + 1][0]) : tick;
            if (to <= from) {
                break;
            }
            frames = frames.add(BigDecimal.valueOf(to - from).multiply(BigDecimal.valueOf(tempos[i][1]), mc)
                    .multiply(BigDecimal.valueOf(SAMPLE_RATE), mc)
                    .divide(BigDecimal.valueOf((long) PPQ * 1_000_000L), mc), mc);
        }
        return frames;
    }

    @Test
    void parsesType0WithPitchBendControllersRpnAndRunningStatus() throws IOException {
        List<Raw> ev = new ArrayList<>();
        ev.add(tempo(0, 500_000));
        ev.add(ch(0, 0xE3, 0x00, 0x60));       // Pitch Bend Kanal 3: 0x60<<7
        ev.add(ch(10, 0xB3, 7, 90));           // Volume
        ev.add(ch(20, 0xB3, 101, 0));          // RPN MSB 0
        ev.add(ch(20, 0xB3, 100, 0));          // RPN LSB 0 (Pitch-Bend-Range)
        ev.add(ch(30, 0xB3, 6, 12));           // Data Entry MSB = 12 Halbtöne
        // Running Status: Note-On ohne Status-Byte
        ev.add(new Raw(40, new byte[] {(byte) 0x93, 60, 100}));
        ev.add(new Raw(50, new byte[] {61, 100}));
        byte[] file = smf(0, PPQ, List.of(track(ev)));
        // Das zweite Note-On trägt kein Statusbyte (Running Status)
        SmfParser.SmfData data = SmfParser.parse(file);
        List<SmfParser.MidiEvent> events = data.events();
        assertTrue(events.stream().anyMatch(e -> e.kind() == SmfParser.Kind.PITCH_BEND && e.channel() == 3
                && e.d1() == (0x60 << 7)));
        assertTrue(events.stream().anyMatch(e -> e.kind() == SmfParser.Kind.CONTROL_CHANGE && e.d1() == 7
                && e.d2() == 90));
        assertTrue(events.stream().anyMatch(e -> e.kind() == SmfParser.Kind.RPN && e.d1() == 0
                && e.d2() == (12 << 7)));
        assertEquals(2, events.stream().filter(e -> e.kind() == SmfParser.Kind.NOTE_ON).count());
        assertTrue(events.stream().anyMatch(e -> e.kind() == SmfParser.Kind.TEMPO && e.d1() == 500_000));
        assertThrows(IOException.class, () -> SmfParser.parse("MThd".getBytes(StandardCharsets.ISO_8859_1)));
    }

    @Test
    void loopRegionRepeatsAndSeekIsSampleAccurate() throws IOException {
        List<Raw> ev = new ArrayList<>();
        ev.add(tempo(0, 500_000));
        ev.add(marker(PPQ * 4, "loopStart"));
        ev.add(ch(PPQ * 4, 0x90, 60, 100));
        ev.add(ch(PPQ * 5, 0x80, 60, 0));
        ev.add(marker(PPQ * 8, "loopEnd"));
        ev.add(ch(PPQ * 12, 0x90, 70, 100));
        SmfSequencer seq = new SmfSequencer(SmfParser.parse(smf(0, PPQ, List.of(track(ev)))), SAMPLE_RATE);
        int[] noteOns = {0};
        long[] firstFrames = new long[3];
        long clock = 0;
        int seen = 0;
        for (int b = 0; b < 400 && seq.loopCount() < 3; b++) {
            final long start = clock;
            final int[] cnt = {seen};
            seq.render(4800, (kind, c, d1, d2, off) -> {
                if (kind == SmfParser.Kind.NOTE_ON && d1 == 60 && cnt[0] < 3) {
                    firstFrames[cnt[0]++] = start + off;
                }
                if (kind == SmfParser.Kind.NOTE_ON && d1 == 70) {
                    noteOns[0]++;
                }
            });
            seen = cnt[0];
            clock += 4800;
        }
        assertTrue(seq.loopCount() >= 3);
        assertEquals(0, noteOns[0], "Ereignisse hinter Loop-Ende werden nie erreicht");
        // Loop-Länge 4 Schläge = 2 s = 96000 Frames; Wiederholungen exakt periodisch
        assertEquals(96_000L, firstFrames[0]);
        assertEquals(192_000L, firstFrames[1]);
        assertEquals(288_000L, firstFrames[2]);
        seq.seek(0);
        long[] hit = {-1};
        seq.render(200_000, (kind, c, d1, d2, off) -> {
            if (kind == SmfParser.Kind.NOTE_ON && hit[0] < 0) {
                hit[0] = off;
            }
        });
        assertEquals(96_000L, hit[0]);
    }
}
