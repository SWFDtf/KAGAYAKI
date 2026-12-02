package de.swfdtf.audio;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für Kamera-Listener- und Boom-Mic-Synchronisation ({@code #2033}).
 */
class AudioListenerCameraSyncTest {

    private static final float EPS = 1e-5f;

    private static float pan(AudioEngine engine, Vector3f source) {
        return engine.computeSpatialPan(source.x, source.y, source.z);
    }

    /**
     * Akzeptanz {@code #2033}: Ein 90°-Schwenk der 3D-Kamera invertiert die Stereo-Ortung einer statischen Quelle
     * (45° rechts vor der Kamera: +0,707 → -0,707).
     */
    @Test
    void ninetyDegreeYawInvertsStereoPanOfStaticSource() {
        try (AudioEngine engine = new AudioEngine(null, true)) {
            AudioListenerCameraSync sync = new AudioListenerCameraSync(engine);
            Vector3f camera = new Vector3f(0f, 1.6f, 0f);
            Vector3f source = new Vector3f(10f, 1.6f, -10f);
            sync.update(camera, new Quaternionf());
            float before = pan(engine, source);
            assertEquals((float) Math.sqrt(0.5), before, EPS);

            // Kamera schwenkt 90° nach rechts (Blick von -Z nach +X)
            sync.update(camera, new Quaternionf().rotateY((float) -Math.PI / 2));
            float after = pan(engine, source);
            assertEquals(-before, after, EPS);
            assertEquals(1.0f, sync.forward().x, EPS);

            // Schwenk zurück gibt die ursprüngliche Ortung exakt wieder
            sync.update(camera, new Quaternionf());
            assertEquals(before, pan(engine, source), EPS);
        }
    }

    /**
     * Gimbal-Lock-Fall: Kamera blickt senkrecht nach oben; ein 90°-Schwenk um die lokale Up-Achse invertiert
     * die Ortung weiterhin, und Forward/Up bleiben orthonormal.
     */
    @Test
    void yawAtStraightUpPitchStaysConsistentWithoutGimbalLock() {
        try (AudioEngine engine = new AudioEngine(null, true)) {
            AudioListenerCameraSync sync = new AudioListenerCameraSync(engine);
            Vector3f camera = new Vector3f(1f, 2f, 3f);
            Quaternionf pitchedUp = new Quaternionf().rotateX((float) Math.PI / 2);
            // Quelle 45° rechts vor der Kamera im lokalen Kameraraum
            Vector3f local = new Vector3f(10f, 0f, -10f);
            Vector3f source = pitchedUp.transform(local, new Vector3f()).add(camera);

            sync.update(camera, pitchedUp);
            assertEquals(0.0f, sync.forward().x, EPS);
            assertEquals(1.0f, sync.forward().y, EPS);
            float before = pan(engine, source);
            assertEquals((float) Math.sqrt(0.5), before, EPS);

            Quaternionf yawed = new Quaternionf(pitchedUp).rotateY((float) -Math.PI / 2);
            sync.update(camera, yawed);
            assertEquals(-before, pan(engine, source), EPS);
            assertEquals(0.0f, sync.forward().dot(sync.up()), EPS);
            assertEquals(1.0f, sync.forward().length(), EPS);
            assertEquals(1.0f, sync.up().length(), EPS);
        }
    }

    @Test
    void unnormalizedQuaternionAndBlendedBoomMicAnchor() {
        try (AudioEngine engine = new AudioEngine(null, true)) {
            AudioListenerCameraSync sync = new AudioListenerCameraSync(engine);
            Vector3f camera = new Vector3f(0f, 0f, 10f);
            Vector3f character = new Vector3f(0f, 0f, 0f);
            Vector3f source = new Vector3f(0f, 0f, -10f);
            Quaternionf scaled = new Quaternionf(0f, 0f, 0f, 3f);
            sync.update(camera, scaled, character, 0.0f);
            assertEquals(20.0, sync.attenuationDistance(source), 1e-5);
            sync.update(camera, scaled, character, 1.0f);
            assertEquals(10.0, sync.attenuationDistance(source), 1e-5);
            sync.update(camera, scaled, character, 0.5f);
            assertEquals(15.0, sync.attenuationDistance(source), 1e-5);
            assertEquals(5.0f, sync.attenuationAnchor().z, EPS);
            // Gain steigt mit dem Blend Richtung Figur (näher an der Quelle)
            sync.update(camera, scaled, character, 0.0f);
            double far = sync.attenuationGain(source, 1.0, 1.0);
            sync.update(camera, scaled, character, 1.0f);
            assertTrue(sync.attenuationGain(source, 1.0, 1.0) > far);
            // Pan-Bezug bleibt die Kamera, unabhängig vom Blend
            assertEquals(0.0f, engine.computeSpatialPan(source.x, source.y, source.z), EPS);
        }
    }
}
