package de.swfdtf.assets;

import de.swfdtf.assets.AudioLoopDetector.LoopPoints;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link AudioLoopDetector} ({@code #5668}). */
class AudioLoopDetectorTest {

    @Test
    void detectsWavSmplLoopPointsAndRoundTripsSettings() throws IOException {
        byte[] wav = buildWavWithSmpl(1000L, 4999L, 0);
        Optional<LoopPoints> found = AudioLoopDetector.detect(wav);
        assertTrue(found.isPresent());
        LoopPoints loop = found.get();
        assertEquals(1000L, loop.startFrame());
        assertEquals(4000L, loop.lengthFrames());
        assertEquals(5000L, loop.endFrameExclusive());
        assertEquals(0, loop.playCount());

        ImportSettings settings = loop.applyTo(ImportSettings.EMPTY);
        assertEquals(Optional.of(loop), LoopPoints.fromSettings(settings));
    }

    @Test
    void detectsOggVorbisAndOpusLoopTags() throws IOException {
        byte[] vorbisOgg = buildOggCommentPacket(
                new byte[] {0x03, 'v', 'o', 'r', 'b', 'i', 's'},
                List.of("TITLE=Theme", "LOOPSTART=44100", "LOOPLENGTH=88200"));
        LoopPoints v = AudioLoopDetector.detect(vorbisOgg).orElseThrow();
        assertEquals(44100L, v.startFrame());
        assertEquals(88200L, v.lengthFrames());

        byte[] opusOgg = buildOggCommentPacket(
                new byte[] {'O', 'p', 'u', 's', 'T', 'a', 'g', 's'},
                List.of("loopstart=1200", "loopend=6000"));
        LoopPoints o = AudioLoopDetector.detect(opusOgg).orElseThrow();
        assertEquals(1200L, o.startFrame());
        assertEquals(4800L, o.lengthFrames());
    }

    @Test
    void renderLoopedProducesClickFreeTransitionAcrossBoundary() {
        int sr = 4800;
        int frames = 2400;
        float[] signal = new float[frames];
        for (int i = 0; i < frames; i++) {
            signal[i] = (float) Math.sin(2.0 * Math.PI * 100.0 * i / sr);
        }
        // Bewusst nicht-phasengleiches Ende für den Loop.
        LoopPoints loop = new LoopPoints(100, 1027, 0);
        float[] looped = AudioLoopDetector.renderLooped(signal, 1, loop, 2054, 128);
        float maxStep = 0.0f;
        for (int i = 1; i < looped.length; i++) {
            maxStep = Math.max(maxStep, Math.abs(looped[i] - looped[i - 1]));
        }
        float expectedMaxStep = (float) (2.0 * Math.PI * 100.0 / sr) * 1.2f;
        assertTrue(maxStep <= expectedMaxStep, "Sprung an Schleifengrenze zu groß: " + maxStep);
    }

    private static byte[] buildWavWithSmpl(long start, long endInclusive, int playCount) throws IOException {
        ByteBuffer smpl = ByteBuffer.allocate(60).order(ByteOrder.LITTLE_ENDIAN);
        smpl.putInt(28, 1);
        smpl.putInt(44, (int) start);
        smpl.putInt(48, (int) endInclusive);
        smpl.putInt(56, playCount);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write("RIFF".getBytes(StandardCharsets.US_ASCII));
        out.write(leInt(4 + 8 + 60));
        out.write("WAVE".getBytes(StandardCharsets.US_ASCII));
        out.write("smpl".getBytes(StandardCharsets.US_ASCII));
        out.write(leInt(60));
        out.write(smpl.array());
        return out.toByteArray();
    }

    private static byte[] buildOggCommentPacket(byte[] header, List<String> comments) throws IOException {
        ByteArrayOutputStream packet = new ByteArrayOutputStream();
        packet.write(header);
        byte[] vendor = "kagayaki-test".getBytes(StandardCharsets.UTF_8);
        packet.write(leInt(vendor.length));
        packet.write(vendor);
        packet.write(leInt(comments.size()));
        for (String comment : comments) {
            byte[] c = comment.getBytes(StandardCharsets.UTF_8);
            packet.write(leInt(c.length));
            packet.write(c);
        }
        byte[] body = packet.toByteArray();
        ByteArrayOutputStream ogg = new ByteArrayOutputStream();
        ogg.write("OggS".getBytes(StandardCharsets.US_ASCII));
        ogg.write(0);
        ogg.write(0);
        ogg.write(new byte[8]);
        ogg.write(leInt(1));
        ogg.write(leInt(0));
        ogg.write(leInt(0));
        ogg.write(1);
        ogg.write(body.length);
        ogg.write(body);
        return ogg.toByteArray();
    }

    private static byte[] leInt(int value) {
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array();
    }
}
