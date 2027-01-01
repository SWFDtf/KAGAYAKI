package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4870}: Blinzelintervalle von {@link EyeGazeController} folgen einer Verteilung
 * mit Mittelwert {@code 4 s ± 1 s}, und Sakkaden samt Lidmitnahme laufen aktiv mit.
 */
class EyeGazeControllerTest {

    @Test
    void blinkIntervalsAverageAroundFourSecondsPlusMinusOneSecond() {
        EyeGazeController controller = new EyeGazeController(4870L);
        List<Float> intervals = new ArrayList<>();
        float dt = 1f / 60f;
        float lastBlinkTime = -1f;
        float time = 0f;
        float maxYawSeen = 0f;
        float maxLidSeen = 0f;
        boolean sawClosed = false;

        while (intervals.size() < 400 && time < 3000f) {
            boolean started = controller.update(dt);
            time += dt;
            if (started) {
                if (lastBlinkTime >= 0f) {
                    intervals.add(time - lastBlinkTime);
                }
                lastBlinkTime = time;
            }
            if (controller.blinkClose() > 0.7f) {
                sawClosed = true;
            }
            maxYawSeen = Math.max(maxYawSeen, Math.abs(controller.gazeYawRad()));
            maxLidSeen = Math.max(maxLidSeen, Math.abs(controller.upperLidOffset()));
        }

        double sum = 0.0;
        for (float v : intervals) {
            sum += v;
        }
        double mean = sum / intervals.size();
        System.out.printf("EyeGazeController blink mean = %.3f s (%d samples)%n", mean, intervals.size());

        assertTrue(intervals.size() >= 400, "Zu wenige Blinzelzyklen gesammelt");
        assertTrue(Math.abs(mean - 4.0) <= 1.0, "Mittelwert war " + mean + " s (erwartet 4.0 ± 1.0 s)");
        assertTrue(sawClosed, "Blinzelkurve muss die Augen schließen");
        assertTrue(maxYawSeen > 0.01f, "Sakkaden müssen den Blick bewegen");
        assertTrue(maxLidSeen > 0.005f, "Lidmitnahme muss aktiv sein");
    }
}
