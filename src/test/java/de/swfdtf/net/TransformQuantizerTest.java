package de.swfdtf.net;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5053}: TransformQuantizer erreicht im Mittel unter 40 Bit pro Transformation bei maximalem
 * Positionsfehler {@code <= 1 mm} und maximalem Rotationsfehler {@code <= 0,1°}.
 */
class TransformQuantizerTest {

    @Test
    void continuousTrajectoryAveragesUnder40BitsWithMax1MmAnd0Point1DegError() {
        TransformQuantizer quantizer = new TransformQuantizer();
        int frames = 600;
        double dt = 1.0 / 60.0;

        TransformQuantizer.Transform[] actual = new TransformQuantizer.Transform[frames];
        Vec3 pos = new Vec3(12.345, 1.25, -48.765);
        Vec3 vel = new Vec3(4.5, 0.0, -2.5);
        Quat rot = Quat.fromAxisAngle(new Vec3(0.0, 1.0, 0.0), 0.35);
        Vec3 angVel = new Vec3(0.0, 0.8, 0.0);

        for (int i = 0; i < frames; i++) {
            double t = i * dt;
            if (i % 150 == 75) {
                // Gelegentliche scharfe Richtungsänderung / Beschleunigung
                vel = new Vec3(Math.cos(t) * 5.0, Math.sin(t * 0.5) * 0.4, Math.sin(t) * 5.0);
                angVel = new Vec3(0.05 * Math.sin(t), 1.1 * Math.cos(t * 0.7), 0.02);
            } else {
                // Sanfte Kurvenbeschleunigung
                Vec3 acc = new Vec3(-Math.sin(t) * 2.5, 0.1 * Math.cos(t), Math.cos(t) * 2.5);
                vel = vel.addScaled(acc, dt);
            }
            pos = pos.addScaled(vel, dt);
            rot = rot.integrate(angVel, dt);
            actual[i] = new TransformQuantizer.Transform(pos, rot);
        }

        BitWriter writer = new BitWriter(4096);
        // Erstes Frame absolut kodieren, danach Delta relativ zur Vorhersage aus rekonstruierten Frames.
        quantizer.encodeAbsolute(actual[0], writer);
        int absLen = writer.finish();
        BitReader absReader = new BitReader(writer.buffer(), absLen);
        TransformQuantizer.Transform prevRecon = quantizer.decodeAbsolute(absReader);
        TransformQuantizer.Transform curRecon = prevRecon;

        long totalDeltaBits = 0L;
        double maxPosError = TransformQuantizer.positionErrorMeters(actual[0].position(), prevRecon.position());
        double maxRotError = TransformQuantizer.angularErrorDegrees(actual[0].orientation(), prevRecon.orientation());

        writer.reset();
        for (int i = 1; i < frames; i++) {
            TransformQuantizer.Transform predicted = TransformQuantizer.predict(prevRecon, curRecon);
            long before = writer.bitsWritten();
            quantizer.encodeDelta(actual[i], predicted, writer);
            totalDeltaBits += writer.bitsWritten() - before;

            // Parallel dekodieren, damit Sender und Empfänger denselben Vorhersagezustand teilen.
            int bytes = writer.finish();
            BitReader reader = new BitReader(writer.buffer(), bytes);
            TransformQuantizer.Transform decoded = quantizer.decodeDelta(predicted, reader);
            writer.reset();

            double posErr = TransformQuantizer.positionErrorMeters(actual[i].position(), decoded.position());
            double rotErr = TransformQuantizer.angularErrorDegrees(actual[i].orientation(), decoded.orientation());
            maxPosError = Math.max(maxPosError, posErr);
            maxRotError = Math.max(maxRotError, rotErr);

            prevRecon = curRecon;
            curRecon = decoded;
        }

        double avgBits = (double) totalDeltaBits / (frames - 1);
        assertTrue(avgBits < 40.0, "Mittlere Bitbreite muss < 40 Bit liegen, war: " + avgBits);
        assertTrue(maxPosError <= 0.001, "Maximaler Positionsfehler > 1 mm: " + maxPosError);
        assertTrue(maxRotError <= 0.1, "Maximaler Rotationsfehler > 0,1°: " + maxRotError);
    }

    @Test
    void arbitraryRandomTransformsRespect1MmAnd0Point1DegBounds() {
        TransformQuantizer quantizer = new TransformQuantizer();
        Random rnd = new Random(5053);
        BitWriter writer = new BitWriter(256);

        double maxPosError = 0.0;
        double maxRotError = 0.0;
        for (int i = 0; i < 5_000; i++) {
            Vec3 pos = new Vec3((rnd.nextDouble() - 0.5) * 2000.0,
                    (rnd.nextDouble() - 0.5) * 2000.0,
                    (rnd.nextDouble() - 0.5) * 2000.0);
            Quat rot = new Quat(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian())
                    .normalize();
            TransformQuantizer.Transform t = new TransformQuantizer.Transform(pos, rot);

            writer.reset();
            quantizer.encodeAbsolute(t, writer);
            int len = writer.finish();
            TransformQuantizer.Transform decoded = quantizer.decodeAbsolute(new BitReader(writer.buffer(), len));

            maxPosError = Math.max(maxPosError, TransformQuantizer.positionErrorMeters(pos, decoded.position()));
            maxRotError = Math.max(maxRotError, TransformQuantizer.angularErrorDegrees(rot, decoded.orientation()));

            // Auch zufällige Delta-Vorhersagen testen
            Vec3 predPos = pos.add(new Vec3((rnd.nextDouble() - 0.5) * 0.3,
                    (rnd.nextDouble() - 0.5) * 0.3,
                    (rnd.nextDouble() - 0.5) * 0.3));
            Quat jitter = Quat.fromAxisAngle(new Vec3(1.0, 2.0, 3.0), (rnd.nextDouble() - 0.5) * 0.15);
            TransformQuantizer.Transform pred = new TransformQuantizer.Transform(predPos, jitter.mul(rot).normalize());

            writer.reset();
            quantizer.encodeDelta(t, pred, writer);
            int dLen = writer.finish();
            TransformQuantizer.Transform deltaDecoded = quantizer.decodeDelta(pred,
                    new BitReader(writer.buffer(), dLen));

            maxPosError = Math.max(maxPosError, TransformQuantizer.positionErrorMeters(pos, deltaDecoded.position()));
            maxRotError = Math.max(maxRotError,
                    TransformQuantizer.angularErrorDegrees(rot, deltaDecoded.orientation()));
        }

        assertTrue(maxPosError <= 0.001, "Maximaler Positionsfehler > 1 mm: " + maxPosError);
        assertTrue(maxRotError <= 0.1, "Maximaler Rotationsfehler > 0,1°: " + maxRotError);
    }

    @Test
    void rejectsInvalidStepAndNonFiniteTransforms() {
        assertThrows(IllegalArgumentException.class, () -> new TransformQuantizer(0.0));
        assertThrows(IllegalArgumentException.class, () -> new TransformQuantizer(-0.001));
        assertThrows(IllegalArgumentException.class,
                () -> new TransformQuantizer.Transform(new Vec3(Double.NaN, 0.0, 0.0), Quat.IDENTITY));
    }
}
