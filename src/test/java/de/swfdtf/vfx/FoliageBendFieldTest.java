package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1521}. */
class FoliageBendFieldTest {

    @Test
    void releasedVegetationSpringsBackExponentially() {
        FoliageBendField field = new FoliageBendField(16, 16, 1f, 0.5f);
        field.stamp(8f, 8f, 1f, 0f, 1f, 1f);
        int cx = 8;
        int cy = 8;
        float v0 = field.bendX(cx, cy);
        assertTrue(v0 > 0.5f, "Abdruck ist gesetzt: " + v0);
        field.update(0.25f);
        float v1 = field.bendX(cx, cy);
        field.update(0.25f);
        float v2 = field.bendX(cx, cy);
        assertEquals(Math.exp(-0.25 / 0.5), v1 / v0, 1e-5, "Zerfall nach 0.25 s");
        assertEquals(Math.exp(-0.5 / 0.5), v2 / v0, 1e-5, "Zerfall nach 0.5 s");
    }

    @Test
    void bendFollowsTheWorldWhenOriginMoves() {
        FoliageBendField field = new FoliageBendField(16, 16, 1f, 1f);
        field.stamp(10f, 8f, 1f, 0f, 0.5f, 1f);
        float before = field.bendX(10, 8);
        field.setOrigin(3f, 0f);
        assertEquals(before, field.bendX(7, 8), 1e-6f, "Verschiebung bleibt an der Weltposition");
        field.setOrigin(40f, 0f);
        assertEquals(0f, field.bendX(0, 8), 0f, "außerhalb des Fensters gibt es keine Werte");
    }
}
