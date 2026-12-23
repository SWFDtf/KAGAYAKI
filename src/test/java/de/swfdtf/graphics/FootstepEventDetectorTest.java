package de.swfdtf.graphics;

import de.swfdtf.graphics.FootstepEventDetector.Foot;
import de.swfdtf.graphics.FootstepEventDetector.FootstepEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Prüft {@code #1184}: Fußtritt-Ereignisse genau am Bodenkontakt im Gehzyklus.
 */
class FootstepEventDetectorTest {

    private static final double CYCLE = 1.0;
    private static final double DT = 1.0 / 120.0;
    private static final double SPEED = 0.8;

    @Test
    @DisplayName("#1184 jeder volle Gehzyklus löst genau ein Links- und ein Rechts-Ereignis mit Weltkoordinate aus")
    void eachFullCycleEmitsOneLeftAndOneRightEvent() {
        FootstepEventDetector detector = new FootstepEventDetector(0.0);
        List<FootstepEvent> events = new ArrayList<>();
        int samples = (int) Math.round(4.0 * CYCLE / DT);
        for (int i = 0; i <= samples; i++) {
            double t = i * DT;
            double left = Math.cos(2.0 * Math.PI * t / CYCLE);
            double right = Math.cos(2.0 * Math.PI * t / CYCLE + Math.PI);
            detector.sample(t, left, SPEED * t, right, SPEED * t - 0.4, events);
        }
        List<FootstepEvent> leftEvents = events.stream().filter(e -> e.foot() == Foot.LEFT).toList();
        List<FootstepEvent> rightEvents = events.stream().filter(e -> e.foot() == Foot.RIGHT).toList();
        assertEquals(4, leftEvents.size(), "Ein Linksereignis je Zyklus");
        assertEquals(4, rightEvents.size(), "Ein Rechtsereignis je Zyklus");
        for (int k = 0; k < 4; k++) {
            assertEquals(0.25 + k, leftEvents.get(k).time(), 1.0e-3);
            assertEquals(SPEED * leftEvents.get(k).time(), leftEvents.get(k).worldX(), 1.0e-9);
            assertEquals(SPEED * rightEvents.get(k).time() - 0.4, rightEvents.get(k).worldX(), 1.0e-9);
        }
    }

    @Test
    @DisplayName("#1184 ohne Unterschreitung der Schwelle entsteht kein Ereignis")
    void noCrossingNoEvent() {
        FootstepEventDetector detector = new FootstepEventDetector(-0.5);
        List<FootstepEvent> events = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            detector.sample(i * DT, 0.0, 0.0, 0.0, 0.0, events);
        }
        assertEquals(0, events.size());
    }
}
