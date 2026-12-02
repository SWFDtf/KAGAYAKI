package de.swfdtf.audio;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für volumetrische Emitter ({@code #2035}).
 */
class VolumetricAudioEmitterTest {

    private static final Vector3f FORWARD = new Vector3f(1f, 0f, 0f);
    private static final Vector3f UP = new Vector3f(0f, 1f, 0f);

    private static List<Vector3f> river() {
        List<Vector3f> pts = new ArrayList<>();
        for (float x = 0f; x <= 50.001f; x += 0.5f) {
            pts.add(new Vector3f(x, 0f, 5f * (float) Math.sin(x / 8.0)));
        }
        return pts;
    }

    private static double maxPanStep(VolumetricAudioEmitter emitter, float lineZ) {
        double max = 0;
        float prev = Float.NaN;
        for (int i = 0; i <= 1000; i++) {
            Vector3f listener = new Vector3f(i * 0.05f, 0f, lineZ);
            float pan = emitter.project(listener, FORWARD, UP).pan();
            if (!Float.isNaN(prev)) {
                max = Math.max(max, Math.abs(pan - prev));
            }
            prev = pan;
        }
        return max;
    }

    /** Akzeptanz #2035: Entlanglaufen an einem 50-m-Fluss (auch quer über die Flussmitte) ohne Pan-Sprung. */
    @Test
    void walkingAlongAndAcrossA50MetreRiverNeverJumpsThePanning() {
        VolumetricAudioEmitter smooth = VolumetricAudioEmitter.line(river(), 1.0f);
        VolumetricAudioEmitter hard = VolumetricAudioEmitter.line(river(), 1e-4f);
        double smoothStep = maxPanStep(smooth, 0f);
        double hardStep = maxPanStep(hard, 0f);
        double smoothSideStep = maxPanStep(smooth, 3.5f);
        System.out.printf("#2035 max Pan-Schritt je 5 cm: weich %.4f (versetzt %.4f), hart %.4f%n",
                smoothStep, smoothSideStep, hardStep);
        assertTrue(smoothStep < 0.06, "weiches Panning springt nicht, war " + smoothStep);
        assertTrue(smoothSideStep < 0.06);
        assertTrue(hardStep > 0.5, "Kontrolle: ohne Weichzeichnung springt es an der Flussmitte, war " + hardStep);
    }

    @Test
    void panPointsTowardsTheNearestRiverPointAndSpreadGrowsNearTheSource() {
        VolumetricAudioEmitter e = VolumetricAudioEmitter.line(
                List.of(new Vector3f(0, 0, 4), new Vector3f(50, 0, 4)), 1.0f);
        VolumetricAudioEmitter.Projection p = e.project(new Vector3f(20, 0, 0), FORWARD, UP);
        assertEquals(20.0, p.point().x(), 1e-4);
        assertEquals(4.0, p.distance(), 1e-4);
        assertTrue(p.pan() > 0.9f, "Fluss rechts (+Z)");
        VolumetricAudioEmitter.Projection on = e.project(new Vector3f(20, 0, 4), FORWARD, UP);
        assertEquals(0f, on.pan(), 1e-6f);
        assertTrue(on.spread() > p.spread());
    }

    @Test
    void boxAndPolygonProjectInsideAsZeroDistanceAndOutsideOntoTheirBoundary() {
        VolumetricAudioEmitter box = VolumetricAudioEmitter.box(new Vector3f(0, 0, 0), new Vector3f(10, 5, 10), 1f);
        assertEquals(0.0, box.project(new Vector3f(5, 2, 5), FORWARD, UP).distance(), 1e-6);
        assertEquals(3.0, box.project(new Vector3f(13, 2, 5), FORWARD, UP).distance(), 1e-5);

        VolumetricAudioEmitter poly = VolumetricAudioEmitter.polygon(List.of(
                new Vector3f(0, 0, 0), new Vector3f(10, 0, 0), new Vector3f(10, 0, 10), new Vector3f(0, 0, 10)), 1f);
        assertEquals(0.0, poly.project(new Vector3f(5, 0, 5), FORWARD, UP).distance(), 1e-6);
        VolumetricAudioEmitter.Projection out = poly.project(new Vector3f(-4, 0, 5), FORWARD, UP);
        assertEquals(4.0, out.distance(), 1e-5);
        assertEquals(0.0, out.point().x(), 1e-5);
    }
}
