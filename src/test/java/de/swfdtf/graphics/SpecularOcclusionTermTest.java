package de.swfdtf.graphics;

import de.swfdtf.graphics.SpecularOcclusionTerm.MapInputs;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4706}: {@link SpecularOcclusionTerm} kombiniert gebackene Bent-Normals und AO per
 * Kegel-Kegel-Schnitt und unterdrückt helles Umgebungsreflexions-Leaking in Innenecken.
 */
class SpecularOcclusionTermTest {

    @Test
    void interiorCornerSuppressesEnvironmentReflectionLeakingWhileOpenFloorStaysBright() {
        // Innenecke aus zwei senkrechten Wänden (x = 0 und z = 0, Höhe 4 m, Länge 4 m) über Boden y = 0.
        float[] cornerWalls = {
            // Wand entlang X=0 (z in [0..4], y in [0..4])
            0f, 0f, 0f,  0f, 4f, 0f,  0f, 4f, 4f,
            0f, 0f, 0f,  0f, 4f, 4f,  0f, 0f, 4f,
            // Wand entlang Z=0 (x in [0..4], y in [0..4])
            0f, 0f, 0f,  4f, 0f, 0f,  4f, 4f, 0f,
            0f, 0f, 0f,  4f, 4f, 0f,  0f, 4f, 0f
        };

        Vector3f floorNormal = new Vector3f(0f, 1f, 0f);
        // Punkt tief in der Innenecke (0.15, 0, 0.15) vs. offener Bodenbereich (3.5, 0, 3.5).
        SpecularOcclusion.Sample cornerSample = SpecularOcclusion.bake(
                cornerWalls, new Vector3f(0.15f, 0f, 0.15f), floorNormal, 512);
        SpecularOcclusion.Sample openSample = SpecularOcclusion.bake(
                cornerWalls, new Vector3f(3.5f, 0f, 3.5f), floorNormal, 512);

        // Blick von außen Richtung Ecke -> Reflexionsstrahl zeigt flach in die verdeckten Wände (-X, +Y, -Z).
        Vector3f intoCornerRefl = new Vector3f(-0.7f, 0.25f, -0.7f).normalize();
        float envBrightness = 1.0f;
        float roughness = 0.25f;

        // Ohne Specular-Occlusion entsteht volles Reflexions-Leaking in der Innenecke.
        float leakedCornerReflection = envBrightness;
        // Mit Specular-Occlusion aus Bent-Normal + AO wird das Leaking in der Ecke unterdrückt.
        float cornerSo = SpecularOcclusionTerm.evaluate(
                cornerSample.bentNormal().x, cornerSample.bentNormal().y, cornerSample.bentNormal().z,
                cornerSample.visibility(),
                intoCornerRefl.x, intoCornerRefl.y, intoCornerRefl.z,
                roughness);
        float fixedCornerReflection = envBrightness * cornerSo;

        // Auf offenem Boden bei Reflexion ins Freie bleibt die Umgebungsreflexion hell.
        Vector3f openSkyRefl = new Vector3f(0.2f, 0.96f, 0.2f).normalize();
        float openSo = SpecularOcclusionTerm.evaluate(
                openSample.bentNormal().x, openSample.bentNormal().y, openSample.bentNormal().z,
                openSample.visibility(),
                openSkyRefl.x, openSkyRefl.y, openSkyRefl.z,
                roughness);

        assertTrue(fixedCornerReflection < 0.05f,
                "Innenecke darf kein helles Reflexions-Leaking zeigen (erwartet < 0,05, war "
                        + fixedCornerReflection + " statt " + leakedCornerReflection + ")");
        assertTrue(openSo > 0.90f,
                "Offener Bereich muss ungedämpfte Reflexion behalten (war " + openSo + ")");
    }

    @Test
    void sphericalCapIntersectionAndMapEvaluationMatchAnalyticalBounds() {
        // Disjunkte Kegel -> Schnittfläche 0.
        assertEquals(0.0, SpecularOcclusionTerm.sphericalCapIntersectionArea(0.3, 0.3, 0.8), 1e-12);
        // Vollständig enthaltener kleiner Kegel -> exakt 2*pi*(1 - cos(rSmall)).
        double expectedContained = 2.0 * Math.PI * (1.0 - Math.cos(0.25));
        assertEquals(expectedContained,
                SpecularOcclusionTerm.sphericalCapIntersectionArea(0.8, 0.25, 0.2), 1e-12);

        // Map-Auswertung über 2 Pixel: 1x verdeckt (ao=0), 1x offen ausgerichtet (ao=1).
        MapInputs inputs = new MapInputs(
                2, 1,
                new float[]{0f, 1f, 0f,  0f, 1f, 0f},
                new float[]{0.0f, 1.0f},
                new float[]{0.3f, 0.3f});
        float[] reflections = {0f, 1f, 0f,  0f, 1f, 0f};
        float[] map = SpecularOcclusionTerm.evaluateMap(inputs, reflections);

        assertEquals(0.0f, map[0], 1e-6f);
        assertEquals(1.0f, map[1], 1e-6f);
    }
}
