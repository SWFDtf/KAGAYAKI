package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4897}: bei mehr als 500 Decals werden die ältesten verdrängt und recycelt.
 */
class DecalSpawnModuleTest {

    @Test
    void recyclesOldestDecalsAboveFiveHundredCapacity() {
        DecalSpawnModule module = new DecalSpawnModule(500, 30f, 5f);
        long firstId = -1L;
        long lastId = -1L;
        for (int i = 0; i < 650; i++) {
            long id = module.spawn(i, 0f, 0f, 0f, 1f, 0f, 0.25f);
            if (i == 0) {
                firstId = id;
            }
            lastId = id;
        }

        assertEquals(500, module.activeCount());
        assertEquals(150L, module.recycledCount());
        assertNull(module.findById(firstId), "Ältestes Decal muss recycelt sein");
        assertNotNull(module.findById(lastId), "Neuestes Decal muss aktiv bleiben");
        assertNotNull(module.findById(151L));
        assertNull(module.findById(150L));

        // Ausblendung am Lebensende prüfen
        module.update(27.5f);
        DecalSpawnModule.Decal fading = module.findById(lastId);
        assertNotNull(fading);
        assertTrue(fading.alpha() > 0f && fading.alpha() < 1f);
        module.update(3.0f);
        assertEquals(0, module.activeCount());
    }
}
