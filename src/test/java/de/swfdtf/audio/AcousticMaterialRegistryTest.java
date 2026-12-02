package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die akustische Material-Registry mit Sabine-Nachhallzeit ({@code #2032}).
 */
class AcousticMaterialRegistryTest {

    /** 8 m × 6 m × 3 m Raum: Boden 48 m², Decke 48 m², Wände 84 m². */
    private static final double VOLUME = 8.0 * 6.0 * 3.0;
    private static final List<AcousticMaterialRegistry.SurfacePatch> PATCHES = List.of(
            new AcousticMaterialRegistry.SurfacePatch("floor", 48.0),
            new AcousticMaterialRegistry.SurfacePatch("ceiling", 48.0),
            new AcousticMaterialRegistry.SurfacePatch("walls", 84.0));

    private static AcousticMaterialRegistry room(String floorProfile) {
        AcousticMaterialRegistry r = new AcousticMaterialRegistry();
        r.assign("floor", floorProfile);
        r.assign("ceiling", "concrete");
        r.assign("walls", "wood");
        return r;
    }

    /**
     * Akzeptanz {@code #2032}: Der Wechsel des Raum-Materials von Teppich auf Marmor erhöht die berechnete
     * RT60 gemäß Sabine-Formel in jedem Oktavband reproduzierbar.
     */
    @Test
    void switchingFloorFromCarpetToMarbleRaisesRt60AccordingToSabine() {
        AcousticMaterialRegistry registry = room("carpet");
        double[] carpet = registry.rt60PerBand(VOLUME, PATCHES);
        registry.assign("floor", "marble");
        double[] marble = registry.rt60PerBand(VOLUME, PATCHES);
        double[] marbleAgain = registry.rt60PerBand(VOLUME, PATCHES);

        assertArrayEquals(marble, marbleAgain, 0.0, "reproduzierbar");
        for (int b = 0; b < 7; b++) {
            double absorption = 48.0 * AcousticMaterialRegistry.CARPET.absorption()[b]
                    + 48.0 * AcousticMaterialRegistry.CONCRETE.absorption()[b]
                    + 84.0 * AcousticMaterialRegistry.WOOD.absorption()[b];
            assertEquals(0.161 * VOLUME / absorption, carpet[b], 1e-12, "Sabine Teppich, Band " + b);
            double absorptionMarble = 48.0 * AcousticMaterialRegistry.MARBLE.absorption()[b]
                    + 48.0 * AcousticMaterialRegistry.CONCRETE.absorption()[b]
                    + 84.0 * AcousticMaterialRegistry.WOOD.absorption()[b];
            assertEquals(0.161 * VOLUME / absorptionMarble, marble[b], 1e-12, "Sabine Marmor, Band " + b);
            assertTrue(marble[b] > carpet[b], "Marmor hallt länger, Band " + b);
        }
        assertTrue(registry.rt60Mid(VOLUME, PATCHES) > 1.0);
    }

    @Test
    void profilesCarryOctaveBandAbsorptionScatteringAndReflection() {
        AcousticMaterialRegistry r = new AcousticMaterialRegistry();
        for (String name : List.of("concrete", "wood", "glass", "fabric", "water")) {
            AcousticMaterialRegistry.SurfaceProfile p = r.profile(name).orElseThrow();
            assertEquals(7, p.absorption().length);
            assertEquals(7, p.scattering().length);
            assertEquals(1.0 - p.absorption()[3], p.reflection(3), 1e-12);
        }
        // Stoff absorbiert Höhen deutlich stärker als Beton
        assertTrue(AcousticMaterialRegistry.FABRIC.absorption()[4]
                > 10 * AcousticMaterialRegistry.CONCRETE.absorption()[4]);
        assertThrows(IllegalArgumentException.class,
                () -> new AcousticMaterialRegistry.SurfaceProfile("bad", new double[7], new double[3]));
        assertThrows(IllegalArgumentException.class,
                () -> new AcousticMaterialRegistry.SurfaceProfile("bad", new double[] {2, 0, 0, 0, 0, 0, 0},
                        new double[7]));
    }

    @Test
    void unknownProfileOrUnassignedColliderIsRejected() {
        AcousticMaterialRegistry r = new AcousticMaterialRegistry();
        assertThrows(IllegalArgumentException.class, () -> r.assign("floor", "lava"));
        assertThrows(IllegalStateException.class, () -> r.rt60PerBand(VOLUME, PATCHES));
        r.registerProfile(new AcousticMaterialRegistry.SurfaceProfile("custom", new double[] {
            0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5}, new double[7]));
        r.assign("floor", "custom");
        assertEquals("custom", r.profileOf("floor").orElseThrow().name());
    }
}
