package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PixelSnapMotionTest {

    @Test
    void slowDiagonalMotionStepsEveryFifthFrame() {
        for (int sign : new int[] {1, -1}) {
            PixelSnapMotion m = new PixelSnapMotion(60);
            long last = 0;
            int lastFrame = -1;
            int steps = 0;
            for (int frame = 1; frame <= 60_000; frame++) {
                m.tick(12 * sign, 12 * sign);
                assertEquals(m.pixelX(), m.pixelY());
                if (m.pixelX() != last) {
                    assertEquals(last + sign, m.pixelX());
                    if (lastFrame >= 0) {
                        assertEquals(5, frame - lastFrame);
                    }
                    lastFrame = frame;
                    last = m.pixelX();
                    steps++;
                }
            }
            assertEquals(12_000, steps);
            assertEquals(12_000.0 * sign, m.exactX(), 1e-9);
        }
    }

    @Test
    void opposingDiagonalStepsInTheSameFrame() {
        PixelSnapMotion m = new PixelSnapMotion(60);
        m.reset(0, 100);
        for (int frame = 0; frame < 600; frame++) {
            m.tick(30, -30);
            assertEquals(m.pixelX(), 100 - m.pixelY());
        }
    }
}
