package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4867}: AU12 (Lächeln) aktiviert exakt die dokumentierten Blendshapes und Gewichte.
 */
class FacsFaceRigTest {

    @Test
    void au12ActivatesExactMappedBlendshapesWithDocumentedWeights() {
        FacsFaceRig rig = FacsFaceRig.withStandardMappings();
        rig.setActivation(FacsFaceRig.ActionUnit.AU12, 1.0f);

        Map<String, Float> shapes = rig.evaluateBlendshapes();
        assertEquals(4, shapes.size());
        assertEquals(1.0f, shapes.get("mouthSmileLeft"), 1e-5f);
        assertEquals(1.0f, shapes.get("mouthSmileRight"), 1e-5f);
        assertEquals(0.35f, shapes.get("cheekSquintLeft"), 1e-5f);
        assertEquals(0.35f, shapes.get("cheekSquintRight"), 1e-5f);
        assertEquals(0f, rig.evaluateJawOpenRad(), 1e-5f);

        rig.setActivation(FacsFaceRig.ActionUnit.AU12, 0.5f);
        Map<String, Float> half = rig.evaluateBlendshapes();
        assertEquals(0.5f, half.get("mouthSmileLeft"), 1e-5f);
        assertEquals(0.175f, half.get("cheekSquintLeft"), 1e-5f);
    }

    @Test
    void au26DrivesJawBoneAngleAndBlendshapesAreClamped() {
        FacsFaceRig rig = FacsFaceRig.withStandardMappings();
        rig.setActivation(FacsFaceRig.ActionUnit.AU6, 1.0f);
        rig.setActivation(FacsFaceRig.ActionUnit.AU12, 1.0f);
        rig.setActivation(FacsFaceRig.ActionUnit.AU26, 0.8f);

        Map<String, Float> shapes = rig.evaluateBlendshapes();
        // 0.8 + 0.35 = 1.15 -> geklemmt auf 1.0
        assertEquals(1.0f, shapes.get("cheekSquintLeft"), 1e-5f);
        assertEquals(0.8f, shapes.get("jawOpen"), 1e-5f);
        assertTrue(rig.evaluateJawOpenRad() > 0.25f);
    }
}
