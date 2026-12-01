package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #2228}: Typische Dialog-Fortschritte belegen &lt;512 Bytes je Delta-Eintrag bei 100 %
 * verlustfreier Rekonstruktion über 64 Delta-Hops.
 */
class BinaryDeltaEncoderTest {

    private static final int HOPS = 64;
    private static final String[] LINES = {
        "Spieglein, Spieglein an der Wand, wer ist die Schönste im ganzen Land?",
        "Der Jäger führte Schneewittchen tief in den Wald hinein.",
        "Hinter den sieben Bergen stand ein kleines Häuschen.",
        "Wer hat von meinem Tellerchen gegessen?",
        "Die Königin färbte sich das Gesicht und verkleidete sich als alte Krämerin.",
    };

    /** Erzeugt 65 Zustände eines typischen Dialogverlaufs (Zeilenzähler, Backlog, Flags, Affinität). */
    private static List<Map<String, Object>> dialogueProgression() {
        Random rnd = new Random(2228);
        Map<String, Object> state = new TreeMap<>();
        for (int i = 0; i < 80; i++) {
            state.put(String.format("flag.event_%03d_seen", i), false);
        }
        for (String c : new String[] {"snow_white", "queen", "huntsman", "prince", "dwarf_doc", "dwarf_grumpy"}) {
            state.put("route." + c + ".trust", 10);
            state.put("route." + c + ".affinity", 0L);
            state.put("sprite." + c + ".expression", "NEUTRAL");
        }
        state.put("script.label", "chapter_01_castle_garden");
        state.put("script.line", 0);
        state.put("meta.playtime_seconds", 0.0);
        state.put("meta.thumbnail", new byte[512]);
        List<Map<String, Object>> states = new ArrayList<>();
        states.add(new TreeMap<>(state));
        for (int hop = 1; hop <= HOPS; hop++) {
            state.put("script.line", hop * 3);
            state.put("meta.playtime_seconds", hop * 4.25);
            state.put("history." + String.format("%04d", hop), LINES[rnd.nextInt(LINES.length)]);
            if (hop > 20) {
                state.remove("history." + String.format("%04d", hop - 20));
            }
            if (hop % 4 == 0) {
                state.put(String.format("flag.event_%03d_seen", rnd.nextInt(80)), true);
                state.put("route.snow_white.trust", 10 + hop);
            }
            if (hop % 7 == 0) {
                state.put("sprite.queen.expression", hop % 2 == 0 ? "ANGRY" : "SMUG");
            }
            if (hop % 16 == 0) {
                state.put("script.label", "chapter_0" + (hop / 16 + 1) + "_forest_escape");
            }
            states.add(new TreeMap<>(state));
        }
        return states;
    }

    @Test
    void segmentDeltasStayBelow512BytesAndReconstructLosslesslyOver64Hops() {
        KStateV2Codec codec = new KStateV2Codec();
        BinaryDeltaEncoder encoder = new BinaryDeltaEncoder();
        List<Map<String, Object>> states = dialogueProgression();
        List<byte[]> keyframes = new ArrayList<>();
        for (Map<String, Object> s : states) {
            keyframes.add(codec.encode(s));
        }
        List<byte[]> deltas = new ArrayList<>();
        int max = 0;
        for (int hop = 1; hop <= HOPS; hop++) {
            byte[] delta = encoder.encode(keyframes.get(hop - 1), keyframes.get(hop));
            max = Math.max(max, delta.length);
            assertTrue(delta.length < 512, "Hop " + hop + ": " + delta.length + " Bytes");
            deltas.add(delta);
        }
        byte[] current = keyframes.get(0);
        for (int hop = 1; hop <= HOPS; hop++) {
            current = encoder.apply(current, deltas.get(hop - 1));
            assertArrayEquals(keyframes.get(hop), current, "Hop " + hop + " bitgenau");
            assertStateEquals(states.get(hop), codec.decode(current).values());
        }
        assertTrue(keyframes.get(HOPS).length > 2048, "Keyframes sind deutlich größer als die Deltas");
        System.out.printf("#2228 Segment-Delta: max %d B je Hop, Keyframe %d B%n", max, keyframes.get(HOPS).length);
    }

    @Test
    void nodeDeltasStayBelow512BytesAndReconstructLosslesslyOver64Hops() {
        BinaryDeltaEncoder encoder = new BinaryDeltaEncoder();
        List<Map<String, Object>> states = dialogueProgression();
        Map<String, Object> current = new TreeMap<>(states.get(0));
        for (int hop = 1; hop <= HOPS; hop++) {
            byte[] delta = encoder.encodeNodes(states.get(hop - 1), states.get(hop));
            assertTrue(delta.length < 512, "Hop " + hop + ": " + delta.length + " Bytes");
            current = encoder.applyNodes(current, delta);
            assertStateEquals(states.get(hop), current);
        }
    }

    @Test
    void wrongBaseOrCorruptDeltaIsRejected() {
        KStateV2Codec codec = new KStateV2Codec();
        BinaryDeltaEncoder encoder = new BinaryDeltaEncoder();
        List<Map<String, Object>> states = dialogueProgression();
        byte[] a = codec.encode(states.get(0));
        byte[] b = codec.encode(states.get(1));
        byte[] delta = encoder.encode(a, b);
        byte[] wrongBase = codec.encode(states.get(5));
        assertThrows(IllegalArgumentException.class, () -> encoder.apply(wrongBase, delta));
        byte[] truncated = Arrays.copyOf(delta, delta.length - 3);
        assertThrows(IllegalArgumentException.class, () -> encoder.apply(a, truncated));
    }

    private static void assertStateEquals(Map<String, Object> expected, Map<String, Object> actual) {
        assertEquals(expected.keySet(), actual.keySet());
        for (Map.Entry<String, Object> e : expected.entrySet()) {
            Object v = actual.get(e.getKey());
            if (e.getValue() instanceof byte[] bytes) {
                assertArrayEquals(bytes, (byte[]) v);
            } else {
                assertEquals(e.getValue(), v, e.getKey());
            }
        }
    }
}
