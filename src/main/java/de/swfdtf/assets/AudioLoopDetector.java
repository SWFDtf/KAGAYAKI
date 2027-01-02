package de.swfdtf.assets;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Erkennt Audio-Loop-Punkte in WAV-{@code smpl}-Chunks sowie in Ogg-Vorbis-/Opus-Kommentartags
 * ({@code LOOPSTART}, {@code LOOPLENGTH}, {@code LOOPEND}), speichert sie in {@link ImportSettings} und bietet
 * ein nahtloses Sample-Looping mit optionaler Kreuzblende ({@code #5668}).
 *
 * <p>Reines Java ohne native Bibliotheken oder externe Programme.</p>
 */
public final class AudioLoopDetector {

    /** Einstellungsschlüssel für den Loop-Startframe in {@link ImportSettings}. */
    public static final String KEY_LOOP_START = "audio.loop.start";

    /** Einstellungsschlüssel für die Loop-Länge in Frames in {@link ImportSettings}. */
    public static final String KEY_LOOP_LENGTH = "audio.loop.length";

    /** Einstellungsschlüssel für die Wiederholungsanzahl (0 = endlos) in {@link ImportSettings}. */
    public static final String KEY_LOOP_COUNT = "audio.loop.count";

    private static final byte[] VORBIS_COMMENT_HEADER = {0x03, 'v', 'o', 'r', 'b', 'i', 's'};
    private static final byte[] OPUS_TAGS_HEADER = {'O', 'p', 'u', 's', 'T', 'a', 'g', 's'};

    /**
     * Erkannte Loop-Punkte eines Audiostücks in Frames (Sample-Paaren pro Kanal).
     *
     * @param startFrame inklusiver Startframe (&ge; 0)
     * @param lengthFrames Länge der Schleife in Frames (&gt; 0)
     * @param playCount Wiederholungsanzahl (0 = unendlich, gemäß WAV-{@code smpl}-Konvention)
     */
    public record LoopPoints(long startFrame, long lengthFrames, int playCount) {

        /**
         * Prüft Gültigkeit der Loop-Grenzen.
         *
         * @param startFrame Startframe
         * @param lengthFrames Länge in Frames
         * @param playCount Wiederholungsanzahl
         */
        public LoopPoints {
            if (startFrame < 0) {
                throw new IllegalArgumentException("startFrame darf nicht negativ sein: " + startFrame);
            }
            if (lengthFrames <= 0) {
                throw new IllegalArgumentException("lengthFrames muss positiv sein: " + lengthFrames);
            }
            if (playCount < 0) {
                throw new IllegalArgumentException("playCount darf nicht negativ sein: " + playCount);
            }
        }

        /**
         * Exklusiver Endframe ({@code startFrame + lengthFrames}).
         *
         * @return exklusiver Endframe
         */
        public long endFrameExclusive() {
            return startFrame + lengthFrames;
        }

        /**
         * Schreibt diese Loop-Punkte in die gegebenen {@link ImportSettings}.
         *
         * @param settings Ausgangseinstellungen
         * @return neue Einstellungen mit gesetzten Loop-Metadaten
         */
        public ImportSettings applyTo(ImportSettings settings) {
            Objects.requireNonNull(settings, "settings");
            return settings
                    .with(KEY_LOOP_START, Long.toString(startFrame))
                    .with(KEY_LOOP_LENGTH, Long.toString(lengthFrames))
                    .with(KEY_LOOP_COUNT, Integer.toString(playCount));
        }

        /**
         * Liest gespeicherte Loop-Punkte aus {@link ImportSettings}.
         *
         * @param settings Einstellungen
         * @return Loop-Punkte, falls {@value #KEY_LOOP_START} und {@value #KEY_LOOP_LENGTH} vorhanden sind
         */
        public static Optional<LoopPoints> fromSettings(ImportSettings settings) {
            Objects.requireNonNull(settings, "settings");
            String start = settings.get(KEY_LOOP_START, null);
            String length = settings.get(KEY_LOOP_LENGTH, null);
            if (start == null || length == null) {
                return Optional.empty();
            }
            int count = settings.getInt(KEY_LOOP_COUNT, 0);
            return Optional.of(new LoopPoints(Long.parseLong(start.trim()), Long.parseLong(length.trim()), count));
        }
    }

    private AudioLoopDetector() {
    }

    /**
     * Erkennt Loop-Punkte automatisch anhand des Dateikopfs (WAV {@code smpl} oder Ogg Vorbis/Opus).
     *
     * @param audioBytes Rohbytes der Audiodatei
     * @return Loop-Punkte oder leer, falls keine vorhanden oder Format unbekannt
     */
    public static Optional<LoopPoints> detect(byte[] audioBytes) {
        Objects.requireNonNull(audioBytes, "audioBytes");
        if (isWav(audioBytes)) {
            return detectWavSmpl(audioBytes);
        }
        if (isOgg(audioBytes)) {
            return detectOggTags(audioBytes);
        }
        return Optional.empty();
    }

    /**
     * Liest den ersten Sample-Loop aus dem RIFF-WAVE-{@code smpl}-Chunk.
     *
     * @param wavBytes WAV-Bytes
     * @return Loop-Punkte oder leer
     */
    public static Optional<LoopPoints> detectWavSmpl(byte[] wavBytes) {
        if (!isWav(wavBytes)) {
            return Optional.empty();
        }
        ByteBuffer buf = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN);
        int offset = 12;
        while (offset + 8 <= wavBytes.length) {
            String chunkId = new String(wavBytes, offset, 4, StandardCharsets.US_ASCII);
            long chunkSize = Integer.toUnsignedLong(buf.getInt(offset + 4));
            int payload = offset + 8;
            if (payload + chunkSize > wavBytes.length) {
                return Optional.empty();
            }
            if ("smpl".equals(chunkId) && chunkSize >= 36) {
                long numLoops = Integer.toUnsignedLong(buf.getInt(payload + 28));
                if (numLoops >= 1 && chunkSize >= 60) {
                    long start = Integer.toUnsignedLong(buf.getInt(payload + 44));
                    long endInclusive = Integer.toUnsignedLong(buf.getInt(payload + 48));
                    int playCount = buf.getInt(payload + 56);
                    if (endInclusive >= start && playCount >= 0) {
                        return Optional.of(new LoopPoints(start, endInclusive - start + 1L, playCount));
                    }
                }
                return Optional.empty();
            }
            long step = 8L + chunkSize + (chunkSize & 1L);
            if (offset + step > Integer.MAX_VALUE) {
                break;
            }
            offset += (int) step;
        }
        return Optional.empty();
    }

    /**
     * Liest {@code LOOPSTART}/{@code LOOPLENGTH} (bzw. {@code LOOPEND}) aus den Kommentarpaketen eines
     * Ogg-Vorbis- oder Ogg-Opus-Streams. {@code LOOPEND} wird ohne {@code LOOPLENGTH} als exklusiver Endframe
     * interpretiert.
     *
     * @param oggBytes Ogg-Bytes
     * @return Loop-Punkte oder leer
     */
    public static Optional<LoopPoints> detectOggTags(byte[] oggBytes) {
        if (!isOgg(oggBytes)) {
            return Optional.empty();
        }
        List<byte[]> packets = readOggPackets(oggBytes, 4);
        for (byte[] packet : packets) {
            int offset = commentPayloadOffset(packet);
            if (offset < 0) {
                continue;
            }
            Optional<LoopPoints> parsed = parseVorbisComments(packet, offset);
            if (parsed.isPresent()) {
                return parsed;
            }
        }
        return Optional.empty();
    }

    /**
     * Erzeugt einen nahtlos geloopten Ausschnitt aus interleavten Samples ab {@code loop.startFrame()}.
     * Eine optionale kurze Kreuzblende am Schleifenübergang vermeidet Klicks bei nicht nulldurchgangssynchronen
     * Wellenformen.
     *
     * @param interleaved interleavte Quellsamples
     * @param channels Kanalzahl (&ge; 1)
     * @param loop Loop-Grenzen
     * @param totalOutputFrames Anzahl zu erzeugender Frames
     * @param crossfadeFrames Länge der Kreuzblende am Schleifenübergang in Frames (0 = harter Schnitt)
     * @return geloopte interleavte Samples ({@code totalOutputFrames * channels})
     */
    public static float[] renderLooped(float[] interleaved, int channels, LoopPoints loop,
            int totalOutputFrames, int crossfadeFrames) {
        Objects.requireNonNull(interleaved, "interleaved");
        Objects.requireNonNull(loop, "loop");
        if (channels < 1 || totalOutputFrames < 0 || crossfadeFrames < 0) {
            throw new IllegalArgumentException("Ungültige Parameter für renderLooped");
        }
        int sourceFrames = interleaved.length / channels;
        int start = (int) loop.startFrame();
        int len = (int) loop.lengthFrames();
        if (start + len > sourceFrames) {
            throw new IllegalArgumentException("Loop-Bereich [" + start + ", " + (start + len)
                    + ") überschreitet Pufferlänge " + sourceFrames);
        }
        int fade = Math.min(crossfadeFrames, len / 2);
        boolean hasPostTail = start + len + fade <= sourceFrames;
        float[] out = new float[totalOutputFrames * channels];
        int pos = 0;
        for (int f = 0; f < totalOutputFrames; f++) {
            int srcFrame = start + pos;
            if (fade > 0 && f >= len && pos < fade) {
                for (int c = 0; c < channels; c++) {
                    float a;
                    float t;
                    if (hasPostTail) {
                        a = interleaved[(start + len + pos) * channels + c];
                        t = (float) pos / (float) fade;
                    } else {
                        a = interleaved[(start + len - 1) * channels + c];
                        t = (float) (pos + 1) / (float) (fade + 1);
                    }
                    float b = interleaved[srcFrame * channels + c];
                    out[f * channels + c] = a * (1.0f - t) + b * t;
                }
            } else {
                System.arraycopy(interleaved, srcFrame * channels, out, f * channels, channels);
            }
            pos++;
            if (pos >= len) {
                pos = 0;
            }
        }
        return out;
    }

    private static int commentPayloadOffset(byte[] packet) {
        if (startsWith(packet, VORBIS_COMMENT_HEADER)) {
            return VORBIS_COMMENT_HEADER.length;
        }
        if (startsWith(packet, OPUS_TAGS_HEADER)) {
            return OPUS_TAGS_HEADER.length;
        }
        return -1;
    }

    private static Optional<LoopPoints> parseVorbisComments(byte[] packet, int startOffset) {
        ByteBuffer buf = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN);
        int pos = startOffset;
        if (pos + 4 > packet.length) {
            return Optional.empty();
        }
        long vendorLen = Integer.toUnsignedLong(buf.getInt(pos));
        pos += 4;
        if (pos + vendorLen + 4 > packet.length) {
            return Optional.empty();
        }
        pos += (int) vendorLen;
        long count = Integer.toUnsignedLong(buf.getInt(pos));
        pos += 4;
        Long loopStart = null;
        Long loopLength = null;
        Long loopEnd = null;
        for (long i = 0; i < count; i++) {
            if (pos + 4 > packet.length) {
                break;
            }
            long len = Integer.toUnsignedLong(buf.getInt(pos));
            pos += 4;
            if (pos + len > packet.length) {
                break;
            }
            String entry = new String(packet, pos, (int) len, StandardCharsets.UTF_8);
            pos += (int) len;
            int eq = entry.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = entry.substring(0, eq).trim().toUpperCase(Locale.ROOT);
            String value = entry.substring(eq + 1).trim();
            switch (key) {
                case "LOOPSTART" -> loopStart = parseLongQuietly(value);
                case "LOOPLENGTH" -> loopLength = parseLongQuietly(value);
                case "LOOPEND" -> loopEnd = parseLongQuietly(value);
                default -> { }
            }
        }
        if (loopStart == null || loopStart < 0) {
            return Optional.empty();
        }
        if (loopLength != null && loopLength > 0) {
            return Optional.of(new LoopPoints(loopStart, loopLength, 0));
        }
        if (loopEnd != null && loopEnd > loopStart) {
            return Optional.of(new LoopPoints(loopStart, loopEnd - loopStart, 0));
        }
        return Optional.empty();
    }

    private static List<byte[]> readOggPackets(byte[] ogg, int maxPackets) {
        List<byte[]> packets = new ArrayList<>();
        List<byte[]> currentSegments = new ArrayList<>();
        int offset = 0;
        while (offset + 27 <= ogg.length && packets.size() < maxPackets) {
            if (ogg[offset] != 'O' || ogg[offset + 1] != 'g'
                    || ogg[offset + 2] != 'g' || ogg[offset + 3] != 'S') {
                break;
            }
            int segCount = ogg[offset + 26] & 0xFF;
            int segTablePos = offset + 27;
            if (segTablePos + segCount > ogg.length) {
                break;
            }
            int dataPos = segTablePos + segCount;
            for (int i = 0; i < segCount && packets.size() < maxPackets; i++) {
                int segLen = ogg[segTablePos + i] & 0xFF;
                if (dataPos + segLen > ogg.length) {
                    return packets;
                }
                byte[] part = new byte[segLen];
                System.arraycopy(ogg, dataPos, part, 0, segLen);
                currentSegments.add(part);
                dataPos += segLen;
                if (segLen < 255) {
                    packets.add(join(currentSegments));
                    currentSegments.clear();
                }
            }
            offset = dataPos;
        }
        return packets;
    }

    private static byte[] join(List<byte[]> parts) {
        int total = 0;
        for (byte[] p : parts) {
            total += p.length;
        }
        byte[] joined = new byte[total];
        int pos = 0;
        for (byte[] p : parts) {
            System.arraycopy(p, 0, joined, pos, p.length);
            pos += p.length;
        }
        return joined;
    }

    private static Long parseLongQuietly(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isWav(byte[] b) {
        return b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'A' && b[10] == 'V' && b[11] == 'E';
    }

    private static boolean isOgg(byte[] b) {
        return b.length >= 4 && b[0] == 'O' && b[1] == 'g' && b[2] == 'g' && b[3] == 'S';
    }
}
