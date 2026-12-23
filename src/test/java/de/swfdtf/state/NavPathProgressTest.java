package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests für Navigationspfad und Patrouillenfortschritt über Szenenwechsel ({@code #1108}).
 */
class NavPathProgressTest {

    private static final NavPath SQUARE = new NavPath(
            new float[] {0f, 100f, 100f, 0f},
            new float[] {0f, 0f, 100f, 100f});

    @Test
    void npcResumesAtExpectedPositionAfterSceneRoundTrip() {
        double speed = 1.5;
        double arc = 0;
        int pause = 0;
        for (int tick = 0; tick < 1_000; tick++) {
            if (pause > 0) {
                pause--;
            } else {
                arc += speed;
            }
            if (tick % 250 == 249) {
                pause = 30;
            }
        }
        float[] before = SQUARE.pointAt(arc);

        byte[] saved = NpcNavProgress.encodeAll(List.of(new NpcNavProgress(7L, 2, arc, pause)));
        List<NpcNavProgress> restored = NpcNavProgress.decodeAll(saved);

        NpcNavProgress npc = restored.get(0);
        assertEquals(arc, npc.arcLength(), 0.0);
        float[] after = SQUARE.pointAt(npc.arcLength());
        assertEquals(before[0], after[0], 1e-6f);
        assertEquals(before[1], after[1], 1e-6f);
    }

    @Test
    void arcLengthWrapsAroundClosedPath() {
        assertEquals(400.0, SQUARE.length(), 1e-9);
        float[] start = SQUARE.pointAt(0);
        float[] wrapped = SQUARE.pointAt(400.0 + 50.0);
        assertEquals(50f, wrapped[0], 1e-4f);
        assertEquals(0f, wrapped[1], 1e-4f);
        assertEquals(start[0], SQUARE.pointAt(-400.0)[0], 1e-6f);
    }

    @Test
    void rejectsDegeneratePathAndForeignPayload() {
        assertThrows(IllegalArgumentException.class, () -> new NavPath(new float[] {1f}, new float[] {1f}));
        assertThrows(IllegalArgumentException.class, () -> NpcNavProgress.decodeAll(new byte[8]));
    }
}
