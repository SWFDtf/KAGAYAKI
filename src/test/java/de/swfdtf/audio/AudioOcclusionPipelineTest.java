package de.swfdtf.audio;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die geometrie-basierte Audio-Okklusions- und Transmissions-Pipeline ({@code #2026}).
 */
class AudioOcclusionPipelineTest {

    private static final Vector3f LISTENER = new Vector3f(0f, 1.2f, -2f);
    private static final Vector3f SOURCE = new Vector3f(0f, 1.2f, 1f);

    /** 6 m × 3 m Steinwand, 30 cm dick, bei z = 0. */
    private static AudioOcclusionPipeline stoneWall() {
        AudioOcclusionPipeline p = new AudioOcclusionPipeline(64, 7L);
        p.addBox(new Vector3f(-3f, 0f, -0.15f), new Vector3f(3f, 3f, 0.15f), AcousticMaterial.STONE_WALL);
        return p;
    }

    /** Gleiche Steinwand mit 1 m × 2,1 m Türöffnung, verschlossen durch eine 4-cm-Holztür. */
    private static AudioOcclusionPipeline wallWithWoodDoor() {
        AudioOcclusionPipeline p = new AudioOcclusionPipeline(64, 7L);
        p.addBox(new Vector3f(-3f, 0f, -0.15f), new Vector3f(-0.5f, 3f, 0.15f), AcousticMaterial.STONE_WALL);
        p.addBox(new Vector3f(0.5f, 0f, -0.15f), new Vector3f(3f, 3f, 0.15f), AcousticMaterial.STONE_WALL);
        p.addBox(new Vector3f(-0.5f, 2.1f, -0.15f), new Vector3f(0.5f, 3f, 0.15f), AcousticMaterial.STONE_WALL);
        p.addBox(new Vector3f(-0.5f, 0f, -0.02f), new Vector3f(0.5f, 2.1f, 0.02f), AcousticMaterial.WOOD_DOOR);
        return p;
    }

    /**
     * Akzeptanz {@code #2026}: Eine Quelle hinter einer 30-cm-Steinwand wird bei 4 kHz um mindestens 18 dB
     * stärker gedämpft als hinter einer dünnen Holztür.
     */
    @Test
    void stoneWallAttenuatesFourKilohertzAtLeastEighteenDbMoreThanWoodDoor() {
        AudioOcclusionPipeline.OcclusionResult stone = stoneWall().evaluate(LISTENER, SOURCE);
        AudioOcclusionPipeline.OcclusionResult door = wallWithWoodDoor().evaluate(LISTENER, SOURCE);
        double stone4k = stone.attenuationDbAt(4000.0);
        double door4k = door.attenuationDbAt(4000.0);
        assertTrue(stone.directOccluded() && door.directOccluded());
        assertTrue(stone4k - door4k >= 18.0, "stone " + stone4k + " dB vs door " + door4k + " dB");
        assertTrue(door4k > 20.0, "door must still attenuate noticeably: " + door4k);
    }

    @Test
    void clearLineOfSightHasNoAttenuationAndResultsAreDeterministic() {
        AudioOcclusionPipeline p = stoneWall();
        AudioOcclusionPipeline.OcclusionResult clear = p.evaluate(new Vector3f(0f, 1f, -2f),
                new Vector3f(1f, 1f, -1f));
        assertFalse(clear.directOccluded());
        for (double a : clear.attenuationDb()) {
            assertEquals(0.0, a, 1e-9);
        }
        assertArrayEquals(p.evaluate(LISTENER, SOURCE).attenuationDb(),
                stoneWall().evaluate(LISTENER, SOURCE).attenuationDb(), 0.0);
    }

    @Test
    void lowFrequenciesDiffractAroundSmallPanelsAndMeshesOcclude() {
        AudioOcclusionPipeline panel = new AudioOcclusionPipeline(128, 3L);
        // 0,6 m × 0,6 m Beton-Panel (20 cm) als Dreiecks-Mesh (zwei Dreiecke) zwischen Hörer und Quelle.
        float[] v = {-0.3f, 0.9f, 0f, 0.3f, 0.9f, 0f, 0.3f, 1.5f, 0f, -0.3f, 1.5f, 0f};
        int[] idx = {0, 1, 2, 0, 2, 3};
        panel.addMesh(v, idx, AcousticMaterial.CONCRETE, 0.2);
        AudioOcclusionPipeline.OcclusionResult r = panel.evaluate(LISTENER, SOURCE);
        assertTrue(r.directOccluded());
        double low = r.attenuationDbAt(125.0);
        double high = r.attenuationDbAt(8000.0);
        assertTrue(high > 40.0, "high band blocked by panel: " + high);
        assertTrue(low < 10.0, "low band diffracts around small panel: " + low);
    }

    @Test
    void materialThicknessFollowsMassLaw() {
        AcousticMaterial m = AcousticMaterial.STONE_WALL;
        assertEquals(70.0, m.transmissionLossDb(5, 0.30), 1e-9);
        assertEquals(70.0 + 20.0 * Math.log10(2.0), m.transmissionLossDb(5, 0.60), 1e-9);
        assertEquals(0.0, m.transmissionLossDb(5, 0.0), 1e-9);
    }
}
