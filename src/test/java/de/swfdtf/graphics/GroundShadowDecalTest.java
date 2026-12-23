package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #1670}: Radius und Alpha folgen der Falloff-Kurve. */
class GroundShadowDecalTest {

    @Test
    void jumpHeightTwoMetresShrinksRadiusAndAlphaAlongTheCurve() {
        GroundShadowDecal decal = new GroundShadowDecal(0.6, 0.8, 4.0, 0.25);
        var contact = decal.at(1.5, 1.5);
        assertEquals(0.6, contact.radius(), 1e-12);
        assertEquals(0.8, contact.alpha(), 1e-12);
        var jump = decal.at(3.5, 1.5);
        assertEquals(0.6 * (0.25 + 0.75 * 0.25), jump.radius(), 1e-12);
        assertEquals(0.8 * 0.25, jump.alpha(), 1e-12);
        assertEquals(1.5, jump.y(), 0.0);
        assertEquals(0.0, decal.at(20, 1.5).alpha(), 0.0);
    }
}
