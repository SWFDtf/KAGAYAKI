package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der Delta-Snapshot-Diff-Engine mit Byte-Level-XOR und Chunk-Version-Diffing ({@code #3453}).
 */
class WorldDeltaEngineTest {

    private static final int ENTITIES = 20_000;

    /**
     * Akzeptanz {@code #3453} (Worst-Case verstreute 1-%-Änderungen): Bei 1 % geänderten Entities über alle Chunks
     * verteilt ist das Delta-Paket &lt; 3 % so groß wie der Vollsnapshot und rekonstruiert den Zielzustand exakt.
     */
    @Test
    void onePercentScatteredChangesProduceDeltaBelowThreePercentAndReconstructExactly() {
        SplittableRandom rng = new SplittableRandom(3453L);
        try (EcsWorld world = new EcsWorld(ENTITIES + 64)) {
            ComponentType pos = world.floatComponent("Position", 3);
            ComponentType vel = world.floatComponent("Velocity", 3);
            ComponentType hp = world.component("Health", Integer.BYTES);
            long[] handles = new long[ENTITIES];
            for (int i = 0; i < ENTITIES; i++) {
                long e = world.spawn(pos, vel, hp);
                handles[i] = e;
                world.setFloat(e, pos, 0, rng.nextFloat() * 10_000.0f);
                world.setFloat(e, pos, 1, rng.nextFloat() * 10_000.0f);
                world.setFloat(e, pos, 2, rng.nextFloat() * 10_000.0f);
                world.setFloat(e, vel, 0, rng.nextFloat() * 200.0f - 100.0f);
                world.setFloat(e, vel, 1, rng.nextFloat() * 200.0f - 100.0f);
                world.setFloat(e, vel, 2, rng.nextFloat() * 200.0f - 100.0f);
                world.setInt(e, hp, 0, rng.nextInt(1, 10_000));
            }
            WorldDeltaEngine.WorldStateSnapshot base = WorldDeltaEngine.capture(world);
            byte[] fullSnapshot = WorldBinarySerializer.serialize(world);

            // 1 % der Entities gleichmäßig verstreut über alle Chunks ändern (jedes 100. Entity).
            world.advanceChangeTick();
            for (int i = 0; i < ENTITIES; i += 100) {
                long e = handles[i];
                world.setFloat(e, pos, 0, world.getFloat(e, pos, 0) + 1.25f);
                world.setFloat(e, pos, 1, world.getFloat(e, pos, 1) - 0.75f);
                world.setFloat(e, pos, 2, world.getFloat(e, pos, 2) + 0.5f);
            }
            WorldDeltaEngine.WorldStateSnapshot target = WorldDeltaEngine.capture(world);
            WorldDeltaEngine.DeltaResult delta = WorldDeltaEngine.diffWithStats(base, target);

            double ratio = (double) delta.packet().length / fullSnapshot.length;
            System.out.printf("[#3453] scattered 1%% diff: full=%d B, delta=%d B (%.2f%%), skippedCols=%d/%d%n",
                    fullSnapshot.length, delta.packet().length, ratio * 100.0,
                    delta.stats().columnsSkippedByVersion(), delta.stats().columnsCompared());

            assertTrue(delta.stats().columnsSkippedByVersion() > 0,
                    "unchanged Velocity/Health columns must be skipped via chunk columnVersion");
            assertTrue(ratio < 0.03, "delta must be < 3% of full snapshot, was " + (ratio * 100.0) + "%");

            WorldDeltaEngine.WorldStateSnapshot reconstructed = WorldDeltaEngine.apply(base, delta.packet());
            assertEquals(target.stateChecksum(), reconstructed.stateChecksum());

            // Direkte Anwendung auf eine lebende Welt im Ausgangszustand.
            try (EcsWorld liveBase = base.toWorld()) {
                WorldDeltaEngine.applyToWorld(liveBase, delta.packet());
                assertEquals(target.stateChecksum(), WorldDeltaEngine.capture(liveBase).stateChecksum());
                ComponentType lPos = liveBase.componentType("Position");
                ComponentType lVel = liveBase.componentType("Velocity");
                ComponentType lHp = liveBase.componentType("Health");
                for (int i = 0; i < ENTITIES; i++) {
                    long e = handles[i];
                    assertEquals(Float.floatToRawIntBits(world.getFloat(e, pos, 0)),
                            Float.floatToRawIntBits(liveBase.getFloat(e, lPos, 0)));
                    assertEquals(Float.floatToRawIntBits(world.getFloat(e, vel, 1)),
                            Float.floatToRawIntBits(liveBase.getFloat(e, lVel, 1)));
                    assertEquals(world.getInt(e, hp, 0), liveBase.getInt(e, lHp, 0));
                }
            }
        }
    }

    /**
     * Akzeptanz {@code #3453} (lokalisierte 1-%-Änderungen &amp; Rewind): Unveränderte Chunks werden vollständig per
     * Chunk-Version übersprungen, das Delta bleibt &lt; 3 % und ein Rückwärts-Delta spult bitgleich auf {@code base}
     * zurück.
     */
    @Test
    void localizedOnePercentChangesSkipUnchangedChunksByVersionAndSupportRewind() {
        SplittableRandom rng = new SplittableRandom(345302L);
        try (EcsWorld world = new EcsWorld(ENTITIES + 64)) {
            ComponentType pos = world.floatComponent("Position", 3);
            ComponentType vel = world.floatComponent("Velocity", 3);
            long[] handles = new long[ENTITIES];
            for (int i = 0; i < ENTITIES; i++) {
                long e = world.spawn(pos, vel);
                handles[i] = e;
                world.setFloat(e, pos, 0, rng.nextFloat() * 5_000.0f);
                world.setFloat(e, pos, 1, rng.nextFloat() * 5_000.0f);
                world.setFloat(e, pos, 2, rng.nextFloat() * 5_000.0f);
                world.setFloat(e, vel, 0, rng.nextFloat() * 100.0f);
                world.setFloat(e, vel, 1, rng.nextFloat() * 100.0f);
                world.setFloat(e, vel, 2, rng.nextFloat() * 100.0f);
            }
            WorldDeltaEngine.WorldStateSnapshot base = WorldDeltaEngine.capture(world);
            byte[] fullSnapshot = base.toBinarySnapshot();

            world.advanceChangeTick();
            for (int i = 0; i < ENTITIES / 100; i++) {
                world.setFloat(handles[i], pos, 0, world.getFloat(handles[i], pos, 0) + 10.0f);
            }
            WorldDeltaEngine.WorldStateSnapshot target = WorldDeltaEngine.capture(world);
            WorldDeltaEngine.DeltaResult forward = WorldDeltaEngine.diffWithStats(base, target);

            double ratio = (double) forward.packet().length / fullSnapshot.length;
            assertTrue(forward.stats().chunksSkippedByVersion() >= 35,
                    "unchanged chunks must be skipped by version, skipped="
                            + forward.stats().chunksSkippedByVersion());
            assertTrue(ratio < 0.03, "localized 1% delta must be < 3%, was " + (ratio * 100.0) + "%");
            assertEquals(target.stateChecksum(), WorldDeltaEngine.apply(base, forward.packet()).stateChecksum());

            // Rewind: Rückwärts-Delta von target -> base rekonstruiert base bitgleich.
            byte[] rewind = WorldDeltaEngine.diff(target, base);
            assertEquals(base.stateChecksum(), WorldDeltaEngine.apply(target, rewind).stateChecksum());
        }
    }

    @Test
    void structuralChangesAndWrongBaseAreHandledCleanly() {
        try (EcsWorld world = new EcsWorld(1024)) {
            ComponentType pos = world.floatComponent("Position", 2);
            ComponentType tag = world.component("Shield", 4);
            long e1 = world.spawn(pos);
            long e2 = world.spawn(pos);
            world.setFloat(e1, pos, 0, 11.0f);
            world.setFloat(e2, pos, 0, 22.0f);
            world.sparseTag("Active").add(e1);

            byte[] snapA = world.toBinarySnapshot();

            world.advanceChangeTick();
            world.despawn(e2);
            world.addComponent(e1, tag);
            world.setInt(e1, tag, 0, 77);
            long e3 = world.spawn(pos);
            world.setFloat(e3, pos, 0, 33.0f);
            world.sparseTag("Active").add(e3);

            byte[] snapB = world.toBinarySnapshot();
            byte[] delta = WorldDeltaEngine.diffSnapshots(snapA, snapB);
            byte[] rebuiltSnapB = WorldDeltaEngine.applyToBinarySnapshot(snapA, delta);

            try (EcsWorld rebuilt = EcsWorld.fromBinarySnapshot(rebuiltSnapB)) {
                ComponentType rPos = rebuilt.componentType("Position");
                ComponentType rTag = rebuilt.componentType("Shield");
                assertTrue(rebuilt.isAlive(e1));
                assertFalse(rebuilt.isAlive(e2));
                assertTrue(rebuilt.isAlive(e3));
                assertEquals(11.0f, rebuilt.getFloat(e1, rPos, 0));
                assertEquals(77, rebuilt.getInt(e1, rTag, 0));
                assertEquals(33.0f, rebuilt.getFloat(e3, rPos, 0));
                assertTrue(rebuilt.sparseTag("Active").has(e1));
                assertTrue(rebuilt.sparseTag("Active").has(e3));
            }

            // Falsche Basis-Prüfsumme wird abgewiesen.
            assertThrows(IllegalArgumentException.class,
                    () -> WorldDeltaEngine.apply(WorldDeltaEngine.fromBinarySnapshot(snapB), delta));
        }
    }
}
