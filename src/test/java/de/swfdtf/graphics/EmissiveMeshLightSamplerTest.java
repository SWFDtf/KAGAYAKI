package de.swfdtf.graphics;

import de.swfdtf.graphics.EmissiveMeshLightSampler.EmissiveTriangle;
import de.swfdtf.graphics.EmissiveMeshLightSampler.LightSample;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4712}: {@link EmissiveMeshLightSampler} baut eine leistungsgewichtete
 * Vose-Alias-Tabelle über emittierende Dreiecke und beleuchtet die Umgebung einer Neonröhre im GI-Bake
 * mit der exakten Gesamtleistung auf unter 2 % genau.
 */
class EmissiveMeshLightSamplerTest {

    @Test
    void neonTubeMeshBakeMatchesExactTotalRadiantPowerWithinTwoPercent() {
        // Neonröhre: 16-segmentiger Zylinder (Radius 0,05 m, Länge 2,0 m, 32 emittierende Dreiecke).
        int segments = 16;
        float radius = 0.05f;
        float halfLen = 1.0f;
        float er = 12.0f;
        float eg = 5.0f;
        float eb = 15.0f;

        List<EmissiveTriangle> tubeTris = buildNeonTubeTriangles(segments, radius, halfLen, er, eg, eb);
        EmissiveMeshLightSampler sampler = EmissiveMeshLightSampler.build(tubeTris);

        assertEquals(segments * 2, sampler.triangleCount());
        double expectedArea = segments * (2.0 * radius * Math.sin(Math.PI / segments)) * (2.0 * halfLen);
        assertEquals(expectedArea, sampler.totalArea(), 1e-4);

        double[] expectedFlux = sampler.totalRgbFlux();
        double expectedTotalPower = sampler.totalRadiantPower();

        // GI-Bake über eine umschließende Empfangskugel (Radius 4 m, 180 Fibonacci-Empfangspunkte).
        // Nach Energieerhaltung muss das Flächenintegral der empfangenen Bestrahlungsstärke über die
        // umschließende Kugel exakt der abgestrahlten Gesamtleistung der Neonröhre entsprechen.
        double sphereRadius = 4.0;
        int receivers = 180;
        int samplesPerReceiver = 250;
        double patchArea = (4.0 * Math.PI * sphereRadius * sphereRadius) / receivers;
        double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));

        Random rng = new Random(4712L);
        double bakedFluxR = 0.0;
        double bakedFluxG = 0.0;
        double bakedFluxB = 0.0;

        for (int i = 0; i < receivers; i++) {
            double y = 1.0 - (2.0 * (i + 0.5)) / receivers;
            double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = goldenAngle * i;
            double nx = -Math.cos(theta) * r;
            double ny = -y;
            double nz = -Math.sin(theta) * r;
            double px = -nx * sphereRadius;
            double py = -ny * sphereRadius;
            double pz = -nz * sphereRadius;

            double irrR = 0.0;
            double irrG = 0.0;
            double irrB = 0.0;
            for (int s = 0; s < samplesPerReceiver; s++) {
                LightSample sample = sampler.sample(rng.nextDouble(), rng.nextDouble(), rng.nextDouble());
                double dx = sample.posX() - px;
                double dy = sample.posY() - py;
                double dz = sample.posZ() - pz;
                double distSq = dx * dx + dy * dy + dz * dz;
                double dist = Math.sqrt(distSq);
                double wx = dx / dist;
                double wy = dy / dist;
                double wz = dz / dist;

                double cosReceiver = Math.max(0.0, nx * wx + ny * wy + nz * wz);
                double cosEmitter = Math.max(0.0,
                        -(sample.normalX() * wx + sample.normalY() * wy + sample.normalZ() * wz));
                if (cosReceiver > 0.0 && cosEmitter > 0.0) {
                    double geomOverPdf = (cosReceiver * cosEmitter) / (distSq * sample.areaPdf());
                    irrR += sample.er() * geomOverPdf;
                    irrG += sample.eg() * geomOverPdf;
                    irrB += sample.eb() * geomOverPdf;
                }
            }
            bakedFluxR += (irrR / samplesPerReceiver) * patchArea;
            bakedFluxG += (irrG / samplesPerReceiver) * patchArea;
            bakedFluxB += (irrB / samplesPerReceiver) * patchArea;
        }

        double bakedPower = 0.2126 * bakedFluxR + 0.7152 * bakedFluxG + 0.0722 * bakedFluxB;
        double relError = Math.abs(bakedPower - expectedTotalPower) / expectedTotalPower;

        assertTrue(relError < 0.02,
                "Gebackene Gesamtleistung muss auf 2 % genau stimmen, Abweichung war " + (relError * 100.0) + " %");
        assertTrue(Math.abs(bakedFluxR - expectedFlux[0]) / expectedFlux[0] < 0.02);
        assertTrue(Math.abs(bakedFluxG - expectedFlux[1]) / expectedFlux[1] < 0.02);
        assertTrue(Math.abs(bakedFluxB - expectedFlux[2]) / expectedFlux[2] < 0.02);
    }

    @Test
    void aliasTableFollowsPowerWeightedProbabilities() {
        // Zwei Dreiecke mit Leistungs-Verhältnis 1 : 4.
        EmissiveTriangle dim = new EmissiveTriangle(
                0f, 0f, 0f,  1f, 0f, 0f,  0f, 1f, 0f,  1f, 1f, 1f);
        EmissiveTriangle bright = new EmissiveTriangle(
                2f, 0f, 0f,  3f, 0f, 0f,  2f, 1f, 0f,  4f, 4f, 4f);
        EmissiveMeshLightSampler sampler = EmissiveMeshLightSampler.build(List.of(dim, bright));

        assertEquals(0.2, sampler.triangleProbability(0), 1e-12);
        assertEquals(0.8, sampler.triangleProbability(1), 1e-12);

        Random rng = new Random(99L);
        int hitsBright = 0;
        int total = 50_000;
        for (int i = 0; i < total; i++) {
            if (sampler.sample(rng.nextDouble(), rng.nextDouble(), rng.nextDouble()).triangleIndex() == 1) {
                hitsBright++;
            }
        }
        assertEquals(0.8, (double) hitsBright / total, 0.01);
    }

    private static List<EmissiveTriangle> buildNeonTubeTriangles(
            int segments, float radius, float halfLen, float er, float eg, float eb
    ) {
        List<EmissiveTriangle> list = new ArrayList<>(segments * 2);
        for (int i = 0; i < segments; i++) {
            double a0 = (2.0 * Math.PI * i) / segments;
            double a1 = (2.0 * Math.PI * (i + 1)) / segments;
            float y0 = (float) (Math.cos(a0) * radius);
            float z0 = (float) (Math.sin(a0) * radius);
            float y1 = (float) (Math.cos(a1) * radius);
            float z1 = (float) (Math.sin(a1) * radius);

            // Auswärts zeigende Normalen (Kreuzprodukt zeigt radial nach außen).
            list.add(new EmissiveTriangle(
                    -halfLen, y0, z0,  halfLen, y1, z1,  halfLen, y0, z0,  er, eg, eb));
            list.add(new EmissiveTriangle(
                    -halfLen, y0, z0,  -halfLen, y1, z1,  halfLen, y1, z1,  er, eg, eb));
        }
        return list;
    }
}
