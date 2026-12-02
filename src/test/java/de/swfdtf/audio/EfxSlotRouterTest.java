package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link EfxSlotRouter} ({@code #2040}).
 */
class EfxSlotRouterTest {

    private static double totalPower(float[] gains) {
        double sum = 0.0;
        for (float g : gains) {
            sum += (double) g * g;
        }
        return sum;
    }

    /** Akzeptanz: Beim Durchschreiten einer Tür blenden Hall_Zone_A und Hall_Zone_B mit konstantem Hallpegel über. */
    @Test
    void doorCrossfadeKeepsReverbLevelConstant() {
        EfxSlotRouter router = new EfxSlotRouter()
                .registerZone("Hall_Zone_A", 0.8f)
                .registerZone("Hall_Zone_B", 0.8f);
        float[] gains = new float[EfxSlotRouter.MAX_SLOTS];
        String[] zones = new String[EfxSlotRouter.MAX_SLOTS];
        double min = Double.MAX_VALUE;
        double max = 0.0;
        float lastA = 2.0f;
        float lastB = -1.0f;
        boolean aFalling = true;
        boolean bRising = true;
        int steps = 400;
        for (int i = 0; i <= steps; i++) {
            double x = -2.0 + 4.0 * i / steps;
            router.route(EfxSlotRouter.doorBlend("Hall_Zone_A", "Hall_Zone_B", x, -1.0, 1.0), (slot, zone, g) -> {
                gains[slot] = g;
                zones[slot] = zone;
            });
            double p = totalPower(gains);
            min = Math.min(min, p);
            max = Math.max(max, p);
            float a = 0.0f;
            float b = 0.0f;
            for (int s = 0; s < gains.length; s++) {
                if ("Hall_Zone_A".equals(zones[s])) {
                    a = gains[s];
                } else if ("Hall_Zone_B".equals(zones[s])) {
                    b = gains[s];
                }
            }
            aFalling &= a <= lastA + 1.0e-6f;
            bRising &= b >= lastB - 1.0e-6f;
            lastA = a;
            lastB = b;
        }
        // Summierte Hallleistung = Pegel^2 = 0,64 über die gesamte Überblendung (Abweichung < 0,001 dB)
        assertEquals(0.64, min, 1.0e-6);
        assertEquals(0.64, max, 1.0e-6);
        assertTrue(10.0 * Math.log10(max / min) < 0.001);
        assertTrue(aFalling && bRising, "Blende muss monoton sein");
    }

    @Test
    void usesAtMostFourParallelSlotsAndKeepsSlotsStable() {
        EfxSlotRouter router = new EfxSlotRouter();
        for (int i = 0; i < 6; i++) {
            router.registerZone("z" + i, 1.0f);
        }
        Map<String, Float> w = new LinkedHashMap<>();
        for (int i = 0; i < 6; i++) {
            w.put("z" + i, 1.0f + i);
        }
        float[] gains = new float[EfxSlotRouter.MAX_SLOTS];
        List<EfxSlotRouter.SlotSend> sends = router.route(w, (slot, zone, g) -> gains[slot] = g);
        assertEquals(4, sends.size());
        assertEquals(1.0, totalPower(gains), 1.0e-6, "auch bei Überbelegung bleibt der Pegel konstant");
        int slotOfZ5 = sends.stream().filter(s -> s.zoneId().equals("z5")).findFirst().orElseThrow().slot();
        Map<String, Float> w2 = new LinkedHashMap<>();
        w2.put("z5", 1.0f);
        w2.put("z4", 0.5f);
        sends = router.route(w2, null);
        assertEquals(slotOfZ5, sends.stream().filter(s -> s.zoneId().equals("z5")).findFirst().orElseThrow().slot());
        assertEquals(2, sends.size());
    }

    @Test
    void freeSlotsReportNullZoneWithZeroGain() {
        EfxSlotRouter router = new EfxSlotRouter().registerZone("a", 1.0f);
        String[] zones = new String[EfxSlotRouter.MAX_SLOTS];
        float[] gains = new float[EfxSlotRouter.MAX_SLOTS];
        router.route(Map.of("a", 1.0f), (slot, zone, g) -> {
            zones[slot] = zone;
            gains[slot] = g;
        });
        assertEquals("a", zones[0]);
        assertEquals(1.0f, gains[0], 1.0e-6f);
        assertNull(zones[3]);
        assertEquals(0.0f, gains[3]);
        assertThrows(IllegalArgumentException.class, () -> router.route(Map.of("unknown", 1.0f), null));
    }
}
