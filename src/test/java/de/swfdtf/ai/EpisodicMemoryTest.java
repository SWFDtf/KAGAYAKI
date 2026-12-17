package de.swfdtf.ai;

import de.swfdtf.ai.EpisodicMemory.Mode;
import de.swfdtf.ai.EpisodicMemory.Pursuit;
import de.swfdtf.ai.EpisodicMemory.Trace;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt das Akzeptanzkriterium von {@code #4440}: Verfolgung bis Konfidenz unter 0,15, dann Umkehr. */
final class EpisodicMemoryTest {

    private static final int ACTOR = 7;
    private static final double DT = 0.5;
    private static final double MAX_SIM_SEC = 120.0;
    private static final double HOME_X = 0.0;
    private static final double NPC_SPEED = 3.0;

    @Test
    void npcPursuesExtrapolatedPositionThenTurnsBackWhenConfidenceDropsBelowThreshold() {
        EpisodicMemory memory = new EpisodicMemory();
        // Ziel bei x=10 mit 1 m/s in +x, zuletzt bei t=0 gesehen; danach keine Sicht mehr.
        memory.observe(ACTOR, new Trace(10.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0));

        double npcX = HOME_X;
        double firstReturnSec = -1.0;
        double firstReturnVx = 0.0;
        double lastPursueConf = 0.0;
        int pursueTicks = 0;

        for (double t = 0.0; t <= MAX_SIM_SEC; t += DT) {
            double conf = memory.confidence(ACTOR, t);
            Pursuit cmd = memory.pursuit(ACTOR, t, HOME_X, 0.0, 0.0);
            double dist = cmd.targetX() - npcX;
            double vx;
            if (cmd.mode() == Mode.PURSUE) {
                assertEquals(10.0 + t, cmd.targetX(), 1e-9, "extrapolierte Position wandert mit der Geschwindigkeit");
                assertTrue(conf >= EpisodicMemory.MIN_CONFIDENCE, "Verfolgung nur bei ausreichender Konfidenz");
                pursueTicks++;
                lastPursueConf = conf;
                vx = Math.signum(dist) * Math.min(NPC_SPEED, Math.abs(dist) / DT);
            } else {
                if (firstReturnSec < 0.0) {
                    firstReturnSec = t;
                    assertTrue(conf < EpisodicMemory.MIN_CONFIDENCE, "Umkehr erst unter Konfidenz 0,15");
                    assertTrue(lastPursueConf >= EpisodicMemory.MIN_CONFIDENCE, "vorher muss verfolgt worden sein");
                }
                double homeDist = HOME_X - npcX;
                vx = Math.signum(homeDist) * Math.min(NPC_SPEED, Math.abs(homeDist) / DT);
            }
            if (firstReturnSec >= 0.0 && t == firstReturnSec) {
                firstReturnVx = vx;
            }
            npcX += vx * DT;
        }

        assertTrue(pursueTicks > 0, "Verfolgung muss stattgefunden haben");
        assertTrue(firstReturnSec > 0.0, "Umkehr muss stattfinden");
        // Konfidenz 0,15 bei dt = 10 * ln(1/0,15) ≈ 18,97 s; der erste Umkehrtick liegt direkt danach.
        assertEquals(10.0 * Math.log(1.0 / 0.15), firstReturnSec, DT + 1e-9, "Umkehr zum ersten Tick unter 0,15");
        assertTrue(firstReturnVx < 0.0, "Geschwindigkeit muss nach Umkehr in -x zeigen (Richtung Ausgang)");
        assertEquals(HOME_X, npcX, 0.5, "NPC kehrt zum Ausgangspunkt zurück");
        assertEquals(Mode.RETURN, memory.pursuit(ACTOR, MAX_SIM_SEC, HOME_X, 0.0, 0.0).mode(),
                "abgelaufene Spur bleibt verworfen");
    }

    @Test
    void confidenceDecaysExponentiallyAndFreshSightResetsIt() {
        EpisodicMemory memory = new EpisodicMemory();
        assertEquals(0.0, memory.confidence(ACTOR, 0.0), 1e-12, "ohne Spur keine Konfidenz");

        memory.observe(ACTOR, new Trace(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0));
        assertEquals(1.0, memory.confidence(ACTOR, 0.0), 1e-12);
        assertEquals(Math.exp(-1.0), memory.confidence(ACTOR, EpisodicMemory.DECAY_SEC), 1e-12);

        memory.observe(ACTOR, new Trace(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 30.0));
        assertEquals(1.0, memory.confidence(ACTOR, 30.0), 1e-12, "neue Sichtung setzt Konfidenz zurück");
    }
}
