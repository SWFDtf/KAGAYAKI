package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link SocketKinematicEmitter} (Ziel {@code #1192}). */
class SocketKinematicEmitterTest {

    /** Partikel am schwingenden Schwert-Socket erben die Weltgeschwindigkeit ω×r. */
    @Test
    void particlesInheritWorldVelocityOfRotatingSocket() {
        double omega = 10.0;
        double radius = 1.0;
        double dt = 1.0 / 1200.0;
        SocketKinematicEmitter emitter = new SocketKinematicEmitter(10_000);
        double worst = 0;
        for (int frame = 0; frame < 600; frame++) {
            double theta = omega * dt * frame;
            emitter.update(dt, radius * Math.cos(theta), radius * Math.sin(theta));
            if (frame == 0) {
                continue;
            }
            emitter.clear();
            emitter.emit(1, 1.0, 0.0, 0.0);
            SocketKinematicEmitter.Particle p = emitter.particles().get(0);
            double expectedX = -omega * radius * Math.sin(theta);
            double expectedY = omega * radius * Math.cos(theta);
            double error = Math.hypot(p.vx() - expectedX, p.vy() - expectedY) / (omega * radius);
            worst = Math.max(worst, error);
        }
        assertTrue(worst < 0.01, "Relativer Fehler " + worst);
    }

    /** Im ersten Frame gibt es noch keine Verschiebung; die Geschwindigkeit ist 0. */
    @Test
    void firstFrameHasZeroSocketVelocity() {
        SocketKinematicEmitter emitter = new SocketKinematicEmitter(10);
        emitter.update(1.0 / 60.0, 3.0, 4.0);
        emitter.emit(1, 1.0, 0.0, 1.0);
        SocketKinematicEmitter.Particle p = emitter.particles().get(0);
        assertEquals(0.0, p.vy(), 0.0);
        assertEquals(1.0, p.vx(), 0.0);
    }

    /** Tangentenemission verteilt die Partikel entlang der Normalen der Bahn. */
    @Test
    void tangentEmissionUsesNormalOfTrajectory() {
        SocketKinematicEmitter emitter = new SocketKinematicEmitter(10);
        emitter.update(1.0, 0.0, 0.0);
        emitter.update(1.0, 0.0, 0.0);
        emitter.emitAlongTangent(1, 1.0, 0.0, 2.0);
        SocketKinematicEmitter.Particle p = emitter.particles().get(0);
        assertEquals(0.0, p.vx(), 1e-12);
        assertEquals(2.0, p.vy(), 1e-12);
    }

    /** Die Partikelobergrenze wird eingehalten. */
    @Test
    void capacityLimitsParticleCount() {
        SocketKinematicEmitter emitter = new SocketKinematicEmitter(3);
        emitter.update(1.0, 0.0, 0.0);
        emitter.emit(10, 0.0, 1.0, 1.0);
        List<SocketKinematicEmitter.Particle> particles = emitter.particles();
        assertEquals(3, particles.size());
    }

    /** Ungültige Frame-Zeit wird abgelehnt. */
    @Test
    void nonPositiveDeltaIsRejected() {
        SocketKinematicEmitter emitter = new SocketKinematicEmitter(1);
        assertThrows(IllegalArgumentException.class, () -> emitter.update(0.0, 0.0, 0.0));
    }
}
