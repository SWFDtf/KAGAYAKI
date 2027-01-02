package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;

/**
 * Challenge code that carries seed and initial values, so that two players start from the bit identical state
 * ({@code #2374}). The code ends with a short checksum against typing errors.
 */
public final class CommunityChallengeSeedBox {

    private static final int CHECK = 4;

    private CommunityChallengeSeedBox() {
    }

    /**
     * Builds the code.
     *
     * @param seed  random seed of the run
     * @param rules initial values and rules
     * @return code in URL safe Base64
     */
    public static String code(long seed, Map<String, ?> rules) {
        Map<String, Object> values = new TreeMap<>(rules);
        values.put("seed", seed);
        byte[] state = new KStateV2Codec().encode(values);
        byte[] data = new byte[state.length + CHECK];
        System.arraycopy(state, 0, data, 0, state.length);
        System.arraycopy(ContentHash.of(state).toBytes(), 0, data, state.length, CHECK);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(data);
    }

    /**
     * Initial state of a challenge.
     *
     * @param code challenge code
     * @return values including {@code seed}
     * @throws IllegalArgumentException if the code is damaged
     */
    public static Map<String, Object> open(String code) {
        byte[] data = Base64.getUrlDecoder().decode(code.strip().getBytes(StandardCharsets.US_ASCII));
        if (data.length <= CHECK) {
            throw new IllegalArgumentException("challenge code too short");
        }
        byte[] state = Arrays.copyOf(data, data.length - CHECK);
        byte[] check = ContentHash.of(state).toBytes();
        if (!Arrays.equals(check, 0, CHECK, data, state.length, data.length)) {
            throw new IllegalArgumentException("challenge code has a typing error");
        }
        return new KStateV2Codec().decode(state).values();
    }
}
