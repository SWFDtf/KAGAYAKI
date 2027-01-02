package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.List;
import java.util.Locale;

/** Chapter splits of a signed replay as LiveSplit {@code .lss} file ({@code #2364}). */
public final class SpeedrunSplitExporter {

    /**
     * End of a chapter.
     *
     * @param name chapter
     * @param tick logic tick at which it ended
     */
    public record Split(String name, long tick) {
    }

    private SpeedrunSplitExporter() {
    }

    /**
     * Signs replay and splits together.
     *
     * @param key    runner key
     * @param replay {@code .vreplay} bytes
     * @param splits splits in order
     * @return Ed25519 signature
     * @throws GeneralSecurityException if the key is unusable
     */
    public static byte[] sign(PrivateKey key, byte[] replay, List<Split> splits) throws GeneralSecurityException {
        return Ed25519.sign(key, message(replay, splits));
    }

    /**
     * Verifies and converts.
     *
     * @param replay         {@code .vreplay} bytes
     * @param splits         splits in order
     * @param signature      from {@link #sign}
     * @param key            public key of the runner
     * @param ticksPerSecond logic rate
     * @return LiveSplit XML with the split times in game time
     * @throws IOException              if the replay is damaged
     * @throws IllegalArgumentException if signature or splits do not fit the replay
     */
    public static String toLss(byte[] replay, List<Split> splits, byte[] signature, PublicKey key,
                               int ticksPerSecond) throws IOException {
        ReplayBundle bundle = ReplayBundle.read(replay);
        if (!Ed25519.verify(key, message(replay, splits), signature)) {
            throw new IllegalArgumentException("signature does not match replay and splits");
        }
        long last = 0;
        long end = bundle.checksums().isEmpty() ? 0 : bundle.checksums().lastKey();
        StringBuilder segments = new StringBuilder();
        for (Split split : splits) {
            if (split.tick() < last || split.tick() > end) {
                throw new IllegalArgumentException("split outside the replay: " + split.name());
            }
            last = split.tick();
            segments.append("<Segment><Name>").append(split.name().replace("&", "&amp;").replace("<", "&lt;"))
                    .append("</Name><SplitTimes><SplitTime name=\"Personal Best\"><RealTime>")
                    .append(time(split.tick(), ticksPerSecond))
                    .append("</RealTime></SplitTime></SplitTimes></Segment>");
        }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Run version=\"1.7.0\"><GameName/><CategoryName/>"
                + "<Segments>" + segments + "</Segments></Run>";
    }

    private static String time(long tick, int ticksPerSecond) {
        long millis = tick * 1000 / ticksPerSecond;
        return String.format(Locale.ROOT, "%02d:%02d:%02d.%03d", millis / 3_600_000, millis / 60_000 % 60,
                millis / 1000 % 60, millis % 1000);
    }

    private static byte[] message(byte[] replay, List<Split> splits) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bytes.writeBytes(ContentHash.of(replay).toBytes());
        for (Split split : splits) {
            bytes.writeBytes(split.name().getBytes(StandardCharsets.UTF_8));
            bytes.write(0);
            bytes.writeBytes(KStateV2Codec.leb128(split.tick()));
        }
        return bytes.toByteArray();
    }
}
