package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link AudioOcclusionRaycaster} (#1741). */
class AudioOcclusionRaycasterTest {

    private static final Vec3 LISTENER = new Vec3(0.0, 1.0, 0.0);
    private static final Vec3 SOURCE = new Vec3(5.0, 1.0, 0.0);

    /** Offene Tür: ohne Verdeckung bleiben 20 kHz. */
    @Test
    void openDoorKeepsFullBandwidth() {
        assertEquals(20_000.0, AudioOcclusionRaycaster.cutoffHz(LISTENER, SOURCE, List.of()), 1e-9);
    }

    /** Geschlossene Steintür (0,3 m) senkt die Grenzfrequenz unter 1,2 kHz. */
    @Test
    void closedStoneDoorDropsCutoffBelowOnePointTwoKhz() {
        AudioOcclusionRaycaster.Occluder door = wall(2.0, 2.3, AudioOcclusionRaycaster.Material.STONE);
        double cutoff = AudioOcclusionRaycaster.cutoffHz(LISTENER, SOURCE, List.of(door));
        assertTrue(cutoff < 1200.0, "Grenzfrequenz bei Steintür: " + cutoff);
    }

    /** Die Dicke entlang des Strahls entspricht der Wandstärke, wenn die Strahlrichtung senkrecht steht. */
    @Test
    void thicknessAlongRayEqualsWallThickness() {
        AudioOcclusionRaycaster.Occluder wall = wall(2.0, 2.3, AudioOcclusionRaycaster.Material.WOOD);
        assertEquals(0.3, AudioOcclusionRaycaster.thicknessAlong(LISTENER, SOURCE, wall), 1e-9);
    }

    /** Eine Box neben dem Strahl verdeckt nichts. */
    @Test
    void boxBesideTheRayDoesNotOccludeBeyondOpenCutoff() {
        AudioOcclusionRaycaster.Occluder aside = new AudioOcclusionRaycaster.Occluder(
                new Vec3(2.0, 3.0, -1.0), new Vec3(2.3, 4.0, 1.0), AudioOcclusionRaycaster.Material.STONE);
        assertEquals(20_000.0, AudioOcclusionRaycaster.cutoffHz(LISTENER, SOURCE, List.of(aside)), 1e-9);
    }

    /** Glas dämpft schwächer als Holz und Holz schwächer als Stein. */
    @Test
    void materialOrderIsGlassThenWoodThenStone() {
        double glass = AudioOcclusionRaycaster.materialCutoffHz(AudioOcclusionRaycaster.Material.GLASS, 0.01);
        double wood = AudioOcclusionRaycaster.materialCutoffHz(AudioOcclusionRaycaster.Material.WOOD, 0.05);
        double stone = AudioOcclusionRaycaster.materialCutoffHz(AudioOcclusionRaycaster.Material.STONE, 0.3);
        assertTrue(glass > wood && wood > stone, "Reihenfolge: " + glass + " > " + wood + " > " + stone);
    }

    /** Die Senke erhält den berechneten Wert. */
    @Test
    void sinkReceivesComputedCutoff() {
        double[] received = {0.0};
        AudioOcclusionRaycaster.update(LISTENER, SOURCE,
                List.of(wall(2.0, 2.3, AudioOcclusionRaycaster.Material.STONE)), hz -> received[0] = hz);
        assertTrue(received[0] < 1200.0);
    }

    private static AudioOcclusionRaycaster.Occluder wall(double xMin, double xMax,
            AudioOcclusionRaycaster.Material material) {
        return new AudioOcclusionRaycaster.Occluder(
                new Vec3(xMin, 0.0, -2.0), new Vec3(xMax, 3.0, 2.0), material);
    }
}
