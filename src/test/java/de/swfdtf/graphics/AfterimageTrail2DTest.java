package de.swfdtf.graphics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1182}: Pool-basierter Bewegungs-Trail ohne dauerhafte Speicherlecks.
 */
class AfterimageTrail2DTest {

    @Test
    @DisplayName("#1182 Pool-basierte Trail-Punkte hinterlassen nach dem Ausblenden keinen aktiven Eintrag")
    void poolReturnsToZeroActivePointsAfterFadeOut() {
        AfterimageTrail2D trail = new AfterimageTrail2D(64, 0.5, 2.0);
        int capacity = trail.capacity();
        for (int frame = 0; frame < 100_000; frame++) {
            trail.emitIfFast(frame * 0.01, 0.0, 5.0);
            trail.update(1.0 / 60.0);
        }
        assertTrue(trail.activeCount() > 0, "Während der Nutzung müssen Punkte aktiv sein");
        assertTrue(trail.activeCount() <= capacity, "Aktive Punkte dürfen die Poolgröße nicht überschreiten");
        trail.update(1.0);
        assertEquals(0, trail.activeCount(), "Nach dem Ausblenden darf kein Punkt mehr leben");
        assertEquals(capacity, trail.capacity(), "Der Pool wächst nicht und bleibt fest");
        for (int i = 0; i < capacity; i++) {
            assertFalse(trail.isAlive(i));
        }
    }

    @Test
    @DisplayName("#1182 unterhalb der Geschwindigkeitsschwelle entsteht kein Punkt")
    void slowMotionEmitsNothing() {
        AfterimageTrail2D trail = new AfterimageTrail2D(8, 0.5, 2.0);
        assertFalse(trail.emitIfFast(0.0, 0.0, 1.0));
        assertEquals(0, trail.activeCount());
    }

    @Test
    @DisplayName("#1182 Alpha fällt über die Lebensdauer linear ab")
    void alphaFadesOverLifetime() {
        AfterimageTrail2D trail = new AfterimageTrail2D(4, 1.0, 0.0);
        trail.emit(1.0, 2.0);
        assertEquals(1.0, trail.alpha(0), 1.0e-12);
        trail.update(0.5);
        assertEquals(0.5, trail.alpha(0), 1.0e-12);
        assertEquals(1.0, trail.x(0), 0.0);
        assertEquals(2.0, trail.y(0), 0.0);
    }
}
