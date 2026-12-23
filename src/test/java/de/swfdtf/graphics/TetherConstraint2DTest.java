package de.swfdtf.graphics;

import de.swfdtf.graphics.TetherConstraint2D.Particle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1186}: Seilkopplung zweier Figuren mit Impulsverteilung nach Masse.
 */
class TetherConstraint2DTest {

    @Test
    @DisplayName("#1186 Abstand zweier gekoppelter Akteure überschreitet maxLength nach einem Solver-Durchlauf nicht")
    void hardTetherNeverExceedsMaxLength() {
        TetherConstraint2D tether = new TetherConstraint2D(4.0, 1.0);
        Particle a = new Particle(0.0, 0.0, 1.0);
        Particle b = new Particle(5.0, 0.0, 3.0);
        tether.solve(a, b);
        double dist = Math.hypot(b.x() - a.x(), b.y() - a.y());
        assertTrue(dist <= tether.maxLength() + 1.0e-9, "Abstand " + dist + " überschreitet maxLength");
        assertEquals(4.0, dist, 1.0e-9);
    }

    @Test
    @DisplayName("#1186 Überdehnung verteilt sich nach inverser Masse: die leichtere Figur bewegt sich mehr")
    void correctionFollowsInverseMass() {
        TetherConstraint2D tether = new TetherConstraint2D(4.0, 1.0);
        Particle light = new Particle(0.0, 0.0, 1.0);
        Particle heavy = new Particle(5.0, 0.0, 3.0);
        tether.solve(light, heavy);
        assertEquals(0.75, light.x(), 1.0e-9, "Leichte Figur trägt drei Viertel der Korrektur");
        assertEquals(4.75, heavy.x(), 1.0e-9, "Schwere Figur trägt ein Viertel der Korrektur");
    }

    @Test
    @DisplayName("#1186 elastische Kopplung korrigiert nur einen Teil der Überdehnung je Durchlauf")
    void elasticTetherCorrectsPartially() {
        TetherConstraint2D tether = new TetherConstraint2D(4.0, 0.5);
        Particle a = new Particle(0.0, 0.0, 1.0);
        Particle b = new Particle(5.0, 0.0, 1.0);
        tether.solve(a, b);
        assertEquals(4.5, b.x() - a.x(), 1.0e-9);
    }

    @Test
    @DisplayName("#1186 auseinanderlaufende Geschwindigkeit entlang der Kopplung wird entfernt")
    void outwardVelocityAlongTetherIsRemoved() {
        TetherConstraint2D tether = new TetherConstraint2D(4.0, 1.0);
        Particle a = new Particle(0.0, 0.0, 1.0);
        Particle b = new Particle(5.0, 0.0, 1.0);
        b.setVelocity(3.0, 0.0);
        tether.solve(a, b);
        assertEquals(1.5, a.vx(), 1.0e-9, "Gleiche Massen teilen die auseinanderlaufende Geschwindigkeit");
        assertEquals(1.5, b.vx(), 1.0e-9);
        assertEquals(0.0, b.vx() - a.vx(), 1.0e-9, "Relative Geschwindigkeit entlang der Kopplung muss null sein");
    }

    @Test
    @DisplayName("#1186 ungültige Parameter werden abgelehnt")
    void invalidParametersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TetherConstraint2D(-1.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new TetherConstraint2D(1.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new Particle(0.0, 0.0, 0.0));
    }
}
