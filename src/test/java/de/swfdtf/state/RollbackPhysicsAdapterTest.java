package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5059}: Resimulation nach Snapshot-Restore von {@link RollbackPhysicsAdapter} (inklusive
 * Broadphase und Contacts) ergibt bitidentische Physikzustände.
 */
class RollbackPhysicsAdapterTest {

    private static final double DT = 1.0 / 60.0;

    private static RollbackPhysicsAdapter createScene() {
        RollbackPhysicsAdapter physics = new RollbackPhysicsAdapter(1.5, 6);
        physics.setGravity(0.0, -9.81);
        // Statischer Boden und Seitenwände
        physics.addBox(0.0, -0.5, 10.0, 0.5, 0.0, 0.3, 0.6);
        physics.addBox(-5.5, 3.0, 0.5, 4.0, 0.0, 0.4, 0.4);
        physics.addBox(5.5, 3.0, 0.5, 4.0, 0.0, 0.4, 0.4);

        // Dynamische Kreise und Quader, die kollidieren, stapeln und abprallen
        for (int i = 0; i < 6; i++) {
            physics.addCircle(-2.5 + i * 1.0, 1.0 + (i % 3) * 0.9, 0.38, 1.2 + i * 0.1, 0.45, 0.35);
        }
        for (int i = 0; i < 6; i++) {
            physics.addBox(-2.2 + i * 0.9, 3.2 + (i % 2) * 0.9, 0.35, 0.35, 1.5, 0.25, 0.5);
        }
        return physics;
    }

    private static void applyScriptedInput(RollbackPhysicsAdapter physics, int tick) {
        if (tick == 15) {
            physics.applyImpulse(3, 8.0, 5.0);
            physics.applyImpulse(8, -6.0, 4.0);
        } else if (tick == 45) {
            physics.applyImpulse(4, -9.0, 7.0);
            physics.applyImpulse(10, 7.5, 3.0);
        } else if (tick == 80) {
            physics.applyImpulse(5, 10.0, 6.0);
            physics.applyImpulse(11, -8.0, 5.0);
        } else if (tick == 120) {
            physics.applyImpulse(6, -7.0, 8.0);
            physics.applyImpulse(12, 6.5, 6.0);
        } else if (tick == 155) {
            physics.applyImpulse(7, 5.0, 9.0);
        }
    }

    @Test
    void resimulationAfterRollbackRestoreProducesBitIdenticalPhysicsState() {
        RollbackPhysicsAdapter reference = createScene();
        RollbackPhysicsAdapter rollback = createScene();
        RollbackStateRing ring = new RollbackStateRing(64, 32 * 1024);

        int maxContacts = 0;
        int maxBroadphasePairs = 0;
        int[] rollbackTriggers = {52, 88, 128, 162};
        int rollbackIdx = 0;

        for (int tick = 0; tick < 180; tick++) {
            applyScriptedInput(reference, tick);
            reference.step(DT);

            rollback.saveSnapshot(ring, tick);
            applyScriptedInput(rollback, tick);
            rollback.step(DT);

            maxContacts = Math.max(maxContacts, rollback.contactCount());
            maxBroadphasePairs = Math.max(maxBroadphasePairs, rollback.broadphasePairCount());

            if (rollbackIdx < rollbackTriggers.length && tick == rollbackTriggers[rollbackIdx]) {
                rollbackIdx++;
                int rewindTo = tick - 7;

                // Zuerst absichtlich falsche Vorhersage-Impulse injizieren, um den Zustand stark zu verfälschen
                rollback.applyImpulse(3, 25.0, 15.0);
                rollback.applyImpulse(9, -20.0, 12.0);
                for (int wrong = 0; wrong < 5; wrong++) {
                    rollback.step(DT);
                }

                // Rollback aus dem Ringpuffer und deterministische Resimulation bis zum aktuellen Tick
                assertTrue(rollback.restoreSnapshot(ring, rewindTo));
                for (int t = rewindTo; t <= tick; t++) {
                    rollback.saveSnapshot(ring, t);
                    applyScriptedInput(rollback, t);
                    rollback.step(DT);
                }

                assertArrayEquals(reference.snapshotBytes(), rollback.snapshotBytes(),
                        "Snapshot-Bytes nach Rollback bei Tick " + tick + " müssen bitidentisch sein");
                assertEquals(reference.stateHash(), rollback.stateHash());
            }
        }

        assertTrue(maxBroadphasePairs > 0, "Broadphase muss aktive Paare verarbeitet haben");
        assertTrue(maxContacts > 0, "Narrowphase muss aktive Kontakte erzeugt haben");
        assertEquals(reference.stepCount(), rollback.stepCount());
        assertEquals(reference.broadphasePairCount(), rollback.broadphasePairCount());
        assertEquals(reference.contactCount(), rollback.contactCount());
        assertArrayEquals(reference.snapshotBytes(), rollback.snapshotBytes());
        for (int i = 0; i < reference.bodyCount(); i++) {
            assertEquals(Double.doubleToRawLongBits(reference.x(i)), Double.doubleToRawLongBits(rollback.x(i)));
            assertEquals(Double.doubleToRawLongBits(reference.y(i)), Double.doubleToRawLongBits(rollback.y(i)));
            assertEquals(Double.doubleToRawLongBits(reference.vx(i)), Double.doubleToRawLongBits(rollback.vx(i)));
            assertEquals(Double.doubleToRawLongBits(reference.vy(i)), Double.doubleToRawLongBits(rollback.vy(i)));
        }
    }

    @Test
    void rejectsCorruptSnapshotAndHandlesMissingRingTick() {
        RollbackPhysicsAdapter physics = createScene();
        RollbackStateRing ring = new RollbackStateRing(8, 16 * 1024);
        assertFalse(physics.restoreSnapshot(ring, 99L));

        byte[] corrupt = physics.snapshotBytes();
        Arrays.fill(corrupt, 0, 4, (byte) 0xFF);
        assertThrows(IllegalArgumentException.class, () -> physics.restoreFrom(ByteBuffer.wrap(corrupt)));
    }
}
