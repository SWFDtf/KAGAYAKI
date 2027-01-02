package de.swfdtf.state;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.function.ObjLongConsumer;

/**
 * Full state keyframes inside a {@code .vreplay} file, so that seeking starts at the last keyframe instead of tick 0
 * ({@code #2292}). The keyframes sit behind the regular content; {@link ReplayBundle#read} ignores them.
 */
public final class ReplayKeyframeSeekIndex {

    private static final int MARK = 0x4B465231;
    private static final int DIGEST = 32;

    private final NavigableMap<Long, byte[]> keyframes;

    private ReplayKeyframeSeekIndex(NavigableMap<Long, byte[]> keyframes) {
        this.keyframes = keyframes;
    }

    /**
     * Writes a replay with keyframes.
     *
     * @param bundle    replay
     * @param keyframes encoded {@link KStateV2Codec} state by tick; tick 0 is the start state
     * @return {@code .vreplay} bytes
     * @throws IOException on encoding errors
     */
    public static byte[] embed(ReplayBundle bundle, Map<Long, byte[]> keyframes) throws IOException {
        byte[] plain = bundle.toBytes();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.write(plain, 0, plain.length - DIGEST);
        for (Map.Entry<Long, byte[]> keyframe : new TreeMap<>(keyframes).entrySet()) {
            out.writeLong(keyframe.getKey());
            out.writeInt(keyframe.getValue().length);
            out.write(keyframe.getValue());
        }
        out.writeInt(bytes.size() - (plain.length - DIGEST));
        out.writeInt(MARK);
        out.write(ReplayBundle.digest(bytes.toByteArray(), bytes.size()));
        return bytes.toByteArray();
    }

    /**
     * Reads the keyframes of a replay.
     *
     * @param replay {@code .vreplay} bytes
     * @return index, empty for a replay without keyframes
     * @throws IOException if the replay is damaged
     */
    public static ReplayKeyframeSeekIndex read(byte[] replay) throws IOException {
        ReplayBundle.read(replay);
        int end = replay.length - DIGEST;
        NavigableMap<Long, byte[]> keyframes = new TreeMap<>();
        DataInputStream trailer = new DataInputStream(new ByteArrayInputStream(replay, end - 8, 8));
        int length = trailer.readInt();
        if (trailer.readInt() == MARK && length >= 0 && length <= end - 8) {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(replay, end - 8 - length, length));
            while (in.available() > 0) {
                long tick = in.readLong();
                int size = in.readInt();
                if (size < 0 || size > in.available()) {
                    throw new IOException("damaged keyframe");
                }
                keyframes.put(tick, Arrays.copyOf(in.readNBytes(size), size));
            }
        }
        return new ReplayKeyframeSeekIndex(keyframes);
    }

    /**
     * State at a tick.
     *
     * @param tick target
     * @param step simulation: advances the state to the given tick
     * @return state after {@code tick}
     * @throws IllegalStateException if there is no keyframe at or before the target
     */
    public Map<String, Object> seek(long tick, ObjLongConsumer<Map<String, Object>> step) {
        Map.Entry<Long, byte[]> start = keyframes.floorEntry(tick);
        if (start == null) {
            throw new IllegalStateException("no keyframe before tick " + tick);
        }
        Map<String, Object> state = new LinkedHashMap<>(new KStateV2Codec().decode(start.getValue()).values());
        for (long next = start.getKey() + 1; next <= tick; next++) {
            step.accept(state, next);
        }
        return state;
    }
}
