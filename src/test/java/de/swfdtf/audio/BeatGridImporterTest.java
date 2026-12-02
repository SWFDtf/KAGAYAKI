package de.swfdtf.audio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link BeatGridImporter} ({@code #2051}): Beat-Grid-JSON gegen eingebettete MIDI-Tempo- und
 * WAV-{@code cue }-Chunks.
 */
class BeatGridImporterTest {

    private static final int SR = 48_000;
    private static final int PPQ = 480;
    private static final long BAR4 = 4L * PPQ;

    // Tempo: 120 BPM ab Tick 0, 90 BPM ab Takt 2 (Tick 3840), 140 BPM + 3/4 ab Takt 4 (Tick 7680).
    private static final long T_90 = 2 * BAR4;
    private static final long T_140 = 4 * BAR4;
    private static final long END = 12_000;

    /** Rohereignis (Tick, Bytes). */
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

    private static Raw meta(long tick, int type, byte[] payload) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(0xFF);
        o.write(type);
        vlq(o, payload.length);
        o.writeBytes(payload);
        return new Raw(tick, o.toByteArray());
    }

    private static Raw tempo(long tick, int micros) {
        return meta(tick, 0x51, new byte[] {(byte) (micros >> 16), (byte) (micros >> 8), (byte) micros});
    }

    private static Raw sig(long tick, int num, int denPow) {
        return meta(tick, 0x58, new byte[] {(byte) num, (byte) denPow, 24, 8});
    }

    private static byte[] smf(List<Raw> events, int division) {
        events.sort((a, b) -> Long.compare(a.tick(), b.tick()));
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        long last = 0;
        for (Raw e : events) {
            vlq(body, e.tick() - last);
            body.writeBytes(e.data());
            last = e.tick();
        }
        vlq(body, END - last);
        body.writeBytes(new byte[] {(byte) 0xFF, 0x2F, 0});
        ByteBuffer hdr = ByteBuffer.allocate(14 + 8 + body.size());
        hdr.put("MThd".getBytes(StandardCharsets.US_ASCII)).putInt(6).putShort((short) 0).putShort((short) 1)
                .putShort((short) division);
        hdr.put("MTrk".getBytes(StandardCharsets.US_ASCII)).putInt(body.size()).put(body.toByteArray());
        return hdr.array();
    }

    private static byte[] testMidi() {
        List<Raw> ev = new ArrayList<>();
        ev.add(tempo(0, 500_000));
        ev.add(sig(0, 4, 2));
        ev.add(tempo(T_90, 666_667));
        ev.add(tempo(T_140, 428_571));
        ev.add(sig(T_140, 3, 2));
        ev.add(meta(1920, 0x06, "Verse".getBytes(StandardCharsets.UTF_8)));
        ev.add(meta(5760, 0x06, "Chorus".getBytes(StandardCharsets.UTF_8)));
        ev.add(new Raw(100, new byte[] {(byte) 0x90, 60, 100}));
        ev.add(new Raw(200, new byte[] {60, 0}));
        return smf(ev, PPQ);
    }

    /** Unabhängige Referenz: Tick → Frame über exakte BigInteger-Bruchrechnung. */
    private static long expectedFrame(long tick) {
        long[] segTick = {0, T_90, T_140};
        long[] segMicros = {500_000, 666_667, 428_571};
        BigInteger micro = BigInteger.ZERO;
        for (int i = 0; i < segTick.length; i++) {
            long from = segTick[i];
            long to = i + 1 < segTick.length ? Math.min(segTick[i + 1], tick) : tick;
            if (to > from) {
                micro = micro.add(BigInteger.valueOf(to - from).multiply(BigInteger.valueOf(segMicros[i])));
            }
        }
        BigInteger num = micro.multiply(BigInteger.valueOf(SR));
        BigInteger den = BigInteger.valueOf(PPQ).multiply(BigInteger.valueOf(1_000_000));
        return num.multiply(BigInteger.TWO).add(den).divide(den.multiply(BigInteger.TWO)).longValueExact();
    }

    /** WAV mit {@code cue }-Chunk, {@code labl}-Namen und einer {@code ltxt}-Region. */
    private static byte[] wavWithCues(long[] frames, String[] names, long regionCueId, long regionLen) {
        ByteArrayOutputStream cue = new ByteArrayOutputStream();
        ByteBuffer c = ByteBuffer.allocate(4 + frames.length * 24).order(ByteOrder.LITTLE_ENDIAN);
        c.putInt(frames.length);
        for (int i = 0; i < frames.length; i++) {
            c.putInt(i + 1).putInt((int) frames[i]).put("data".getBytes(StandardCharsets.US_ASCII)).putInt(0)
                    .putInt(0).putInt((int) frames[i]);
        }
        cue.writeBytes(c.array());
        ByteArrayOutputStream adtl = new ByteArrayOutputStream();
        adtl.writeBytes("adtl".getBytes(StandardCharsets.US_ASCII));
        for (int i = 0; i < names.length; i++) {
            byte[] t = (names[i] + "\0").getBytes(StandardCharsets.UTF_8);
            adtl.writeBytes(chunk("labl", ByteBuffer.allocate(4 + t.length).order(ByteOrder.LITTLE_ENDIAN)
                    .putInt(i + 1).put(t).array()));
        }
        ByteBuffer ltxt = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN);
        ltxt.putInt((int) regionCueId).putInt((int) regionLen).put("rgn ".getBytes(StandardCharsets.US_ASCII))
                .putInt(0).putInt(0);
        adtl.writeBytes(chunk("ltxt", ltxt.array()));
        ByteBuffer fmt = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN);
        fmt.putShort((short) 1).putShort((short) 1).putInt(SR).putInt(SR * 2).putShort((short) 2)
                .putShort((short) 16);
        ByteArrayOutputStream riff = new ByteArrayOutputStream();
        riff.writeBytes("WAVE".getBytes(StandardCharsets.US_ASCII));
        riff.writeBytes(chunk("fmt ", fmt.array()));
        riff.writeBytes(chunk("data", new byte[1000]));
        riff.writeBytes(chunk("cue ", cue.toByteArray()));
        riff.writeBytes(chunk("LIST", adtl.toByteArray()));
        byte[] body = riff.toByteArray();
        return concat("RIFF".getBytes(StandardCharsets.US_ASCII),
                ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(body.length).array(), body);
    }

    private static byte[] chunk(String id, byte[] payload) {
        ByteBuffer b = ByteBuffer.allocate(8 + payload.length + (payload.length & 1)).order(ByteOrder.LITTLE_ENDIAN);
        b.put(id.getBytes(StandardCharsets.US_ASCII)).putInt(payload.length).put(payload);
        return b.array();
    }

    private static byte[] concat(byte[]... parts) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte[] p : parts) {
            o.writeBytes(p);
        }
        return o.toByteArray();
    }

    /** Liest {@code dwSampleOffset} aller Cue-Punkte direkt aus den Rohbytes (unabhängig vom Importer). */
    private static long[] rawCueOffsets(byte[] wav) {
        ByteBuffer b = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 12; i + 8 < wav.length; i++) {
            if (wav[i] == 'c' && wav[i + 1] == 'u' && wav[i + 2] == 'e' && wav[i + 3] == ' ') {
                int count = b.getInt(i + 8);
                long[] out = new long[count];
                for (int k = 0; k < count; k++) {
                    out[k] = b.getInt(i + 12 + k * 24 + 20) & 0xFFFFFFFFL;
                }
                return out;
            }
        }
        throw new AssertionError("kein cue-Chunk");
    }

    @Test
    void beatGridJsonMatchesEmbeddedMidiTempoAndWavCueChunksSampleExactly() throws IOException {
        byte[] midi = testMidi();
        BeatGridImporter.BeatGrid midiGrid = BeatGridImporter.fromMidi(midi, SR);

        // Takt-Anfänge laut unabhängiger Referenz: 4/4 bis Tick 7680, danach 3/4.
        List<Long> barTicks = new ArrayList<>();
        for (long t = 0; t < T_140; t += BAR4) {
            barTicks.add(t);
        }
        for (long t = T_140; t < END; t += 3L * PPQ) {
            barTicks.add(t);
        }
        long[] cueFrames = barTicks.stream().mapToLong(BeatGridImporterTest::expectedFrame).toArray();
        String[] names = new String[cueFrames.length];
        for (int i = 0; i < names.length; i++) {
            names[i] = "Takt " + (i + 1);
        }
        byte[] wav = wavWithCues(cueFrames, names, 3, 24_000);
        BeatGridImporter.BeatGrid merged = midiGrid.withCues(BeatGridImporter.fromWav(wav));

        JsonObject json = JsonParser.parseString(merged.toJson()).getAsJsonObject();
        // 1) JSON-Beats = unabhängig berechnete MIDI-Schlagpositionen.
        List<Long> expectedBeatTicks = new ArrayList<>();
        for (long t = 0; t < T_140; t += PPQ) {
            expectedBeatTicks.add(t);
        }
        for (long t = T_140; t < END; t += PPQ) {
            expectedBeatTicks.add(t);
        }
        JsonArray beats = json.getAsJsonArray("beats");
        assertEquals(expectedBeatTicks.size(), beats.size());
        List<Long> barStartFrames = new ArrayList<>();
        for (int i = 0; i < beats.size(); i++) {
            JsonObject b = beats.get(i).getAsJsonObject();
            assertEquals(expectedFrame(expectedBeatTicks.get(i)), b.get("frame").getAsLong(), "Beat " + i);
            if (b.get("beatInBar").getAsInt() == 0) {
                barStartFrames.add(b.get("frame").getAsLong());
            }
        }
        // 2) JSON-Tempi stimmen mit den MIDI-Tempo-Events überein.
        JsonArray tempos = json.getAsJsonArray("tempos");
        assertEquals(3, tempos.size());
        long[] tempoTicks = {0, T_90, T_140};
        int[] micros = {500_000, 666_667, 428_571};
        for (int i = 0; i < 3; i++) {
            JsonObject t = tempos.get(i).getAsJsonObject();
            assertEquals(expectedFrame(tempoTicks[i]), t.get("frame").getAsLong());
            assertEquals(60_000_000.0 / micros[i], t.get("bpm").getAsDouble(), 1e-9);
        }
        // 3) JSON-Marker stimmen mit den dwSampleOffset-Werten des cue-Chunks überein und liegen auf Taktanfängen.
        long[] raw = rawCueOffsets(wav);
        JsonArray markers = json.getAsJsonArray("markers");
        List<Long> jsonMarkerFrames = new ArrayList<>();
        for (JsonElement e : markers) {
            jsonMarkerFrames.add(e.getAsJsonObject().get("frame").getAsLong());
        }
        // 2 Marker aus MIDI (Verse/Chorus) + WAV-Cues ohne die Region.
        for (int i = 0; i < raw.length - 0; i++) {
            if (i == 2) {
                continue;
            }
            assertTrue(jsonMarkerFrames.contains(raw[i]), "WAV-Cue " + raw[i] + " fehlt im JSON");
        }
        for (long f : raw) {
            assertTrue(barStartFrames.contains(f), "Cue " + f + " liegt nicht auf einem JSON-Taktanfang");
        }
        // 4) Marker aus MIDI und Region aus WAV.
        assertTrue(jsonMarkerFrames.contains(expectedFrame(1920)));
        assertTrue(jsonMarkerFrames.contains(expectedFrame(5760)));
        JsonObject region = json.getAsJsonArray("regions").get(0).getAsJsonObject();
        assertEquals(raw[2], region.get("startFrame").getAsLong());
        assertEquals(raw[2] + 24_000, region.get("endFrame").getAsLong());
        assertEquals("Takt 3", region.get("name").getAsString());
    }

    @Test
    void midiBeatsCarryBarAndSignatureInformation() throws IOException {
        BeatGridImporter.BeatGrid g = BeatGridImporter.fromMidi(testMidi(), SR);
        assertEquals(2, g.signatures().size());
        assertEquals(3, g.signatures().get(1).numerator());
        BeatGridImporter.Beat b16 = g.beats().get(16);
        assertEquals(4, b16.bar());
        assertEquals(0, b16.beatInBar());
        assertEquals(1, g.beats().get(17).beatInBar());
        assertEquals(0, g.beats().get(0).frame());
    }

    @Test
    void musicSegmentUsesGridTempoSignatureAndCues() throws IOException {
        BeatGridImporter.BeatGrid g = BeatGridImporter.fromMidi(testMidi(), SR);
        byte[] wav = wavWithCues(new long[] {expectedFrame(1920)}, new String[] {"A"}, 1, 24_000);
        MusicTransitionScheduler.MusicSegment seg = g.withCues(BeatGridImporter.fromWav(wav)).toMusicSegment("main");
        assertEquals("main", seg.id());
        assertEquals(1, seg.exitWindows().size());
        assertTrue(seg.markerFrames().contains(expectedFrame(1920)));
        long barFrame = seg.tempoMap().barFrame(4, SR);
        assertEquals(expectedFrame(T_140), barFrame, 2);
        assertEquals(expectedFrame(T_90), seg.tempoMap().barFrame(2, SR), 2);
    }

    @Test
    void reaperProjectYieldsTempoEnvelopeMarkersAndRegions() throws IOException {
        String rpp = String.join("\n",
                "<REAPER_PROJECT 0.1 \"7.0\" 1700000000",
                "  TEMPO 120 4 4 0",
                "  <TEMPOENVEX",
                "    ACT 1 -1",
                "    PT 0 120 1",
                "    PT 4 90 1",
                "    PT 8 100 1 262147",
                "  >",
                "  MARKER 1 2.5 \"Intro Ende\" 0 0 1 B {AAAA} 0",
                "  MARKER 2 6 \"Strophe\" 1 0 1 R {BBBB} 0",
                "  MARKER 2 10.25 \"\" 1 0 1 R {BBBB} 0",
                ">");
        BeatGridImporter.BeatGrid g = BeatGridImporter.fromReaper(rpp, SR, 12.0);
        assertEquals(3, g.tempos().size());
        assertEquals(90.0, g.tempos().get(1).bpm(), 0.0);
        assertEquals(4L * SR, g.tempos().get(1).frame());
        assertEquals(2, g.signatures().size());
        assertEquals(3, g.signatures().get(1).numerator());
        assertEquals(1, g.markers().size());
        assertEquals(Math.round(2.5 * SR), g.markers().get(0).frame());
        assertEquals("Intro Ende", g.markers().get(0).name());
        assertEquals(1, g.regions().size());
        assertEquals("Strophe", g.regions().get(0).name());
        assertEquals(6L * SR, g.regions().get(0).startFrame());
        assertEquals(Math.round(10.25 * SR), g.regions().get(0).endFrame());
        // 8 Schläge à 0,5 s bis 4 s, danach Schlaglänge 60/90 s.
        assertEquals(0.5 * SR, g.beats().get(1).frame(), 0.0);
        assertEquals(4L * SR, g.beats().get(8).frame());
        assertEquals(Math.round((4.0 + 60.0 / 90.0) * SR), g.beats().get(9).frame());
        assertTrue(g.beats().stream().noneMatch(b -> b.frame() >= 12L * SR));
    }

    @Test
    void rejectsUnsupportedOrBrokenFiles() {
        assertThrows(IOException.class, () -> BeatGridImporter.fromMidi(new byte[] {1, 2, 3}, SR));
        byte[] smpte = testMidi();
        smpte[12] = (byte) 0xE7;
        smpte[13] = 0x28;
        assertThrows(IOException.class, () -> BeatGridImporter.fromMidi(smpte, SR));
        assertThrows(IOException.class, () -> BeatGridImporter.fromWav(new byte[20]));
        assertThrows(IOException.class, () -> BeatGridImporter.fromReaper("nope", SR, 1.0));
        BeatGridImporter.BeatGrid wavOnly;
        try {
            wavOnly = BeatGridImporter.fromWav(wavWithCues(new long[] {5}, new String[] {"x"}, 1, 0));
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        assertThrows(IllegalStateException.class, () -> wavOnly.toMusicSegment("x"));
    }
}
