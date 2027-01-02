package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4932}: Bandbreite pro Charakter bleibt unter 200 Byte/s bei identischer Pose auf Clients.
 */
class PoseDeltaEncoderTest {

    @Test
    void deltaEncodingStaysBelowTwoHundredBytesPerSecondWithIdenticalClientState() {
        PoseDeltaEncoder.ParamRange[] schema = {
            new PoseDeltaEncoder.ParamRange(0f, 8f),    // speed
            new PoseDeltaEncoder.ParamRange(-180f, 180f), // moveYaw
            new PoseDeltaEncoder.ParamRange(-1f, 1f),   // lean
            new PoseDeltaEncoder.ParamRange(0f, 1f)     // crouch
        };
        PoseDeltaEncoder server = new PoseDeltaEncoder(schema);
        PoseDeltaEncoder client = new PoseDeltaEncoder(schema);

        int hz = 20;
        int seconds = 10;
        int totalFrames = hz * seconds;
        long totalBytes = 0L;

        for (int f = 0; f < totalFrames; f++) {
            int stateId = (f / 40) % 3;
            float speed = (float) (3.0 + 0.5 * Math.sin(f * 0.05));
            float yaw = (float) (15.0 * Math.sin(f * 0.03));
            float lean = 0f;
            float crouch = 0f;
            float[] params = {speed, yaw, lean, crouch};

            byte[] packet = server.encode(stateId, params);
            totalBytes += packet.length;

            PoseDeltaEncoder.AnimState decoded = client.decode(packet);
            PoseDeltaEncoder.AnimState expected = server.quantizeReference(stateId, params);
            assertEquals(expected.stateId(), decoded.stateId());
            for (int i = 0; i < schema.length; i++) {
                assertEquals(expected.params()[i], decoded.params()[i], 0f);
            }
        }

        double bytesPerSecond = (double) totalBytes / seconds;
        assertTrue(bytesPerSecond < 200.0, "Bandbreite: " + bytesPerSecond + " B/s");
    }
}
