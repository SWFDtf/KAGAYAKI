package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5034} (Delta gegen bestätigten Snapshot spart &ge; 80 % Bandbreite) und {@code #5035}
 * ({@code ownerOnly}-Felder erreichen nur den Besitzer; Adapter vom Annotation-Prozessor erzeugt).
 */
class SnapshotReplicatorTest {

    private static final ReplicaAdapter<ReplicatedUnit> ADAPTER = ReplicatedUnitReplicaAdapter.INSTANCE;
    private static final long SECRET = 0x5EC12E7DEADBEEFL;

    private static ReplicatedUnit unit(float x, float y) {
        ReplicatedUnit u = new ReplicatedUnit();
        u.x = x;
        u.y = y;
        u.health = 100;
        u.alive = true;
        u.team = -3;
        u.animation = -2;
        return u;
    }

    private static boolean contains(byte[] haystack, long value) {
        for (int i = 0; i + 8 <= haystack.length; i++) {
            long v = 0;
            for (int b = 0; b < 8; b++) {
                v |= (haystack[i + b] & 0xFFL) << 8 * b;
            }
            if (v == value) {
                return true;
            }
        }
        return false;
    }

    /** #5035: Der generierte Adapter kennt Felder, Typen, {@code ownerOnly} und die Dirty-Maske ohne Reflection. */
    @Test
    void generatedAdapterDescribesFieldsAndComputesDirtyMask() {
        assertEquals(9, ADAPTER.fieldCount());
        assertEquals("x", ADAPTER.fieldName(0));
        assertEquals(ReplicaAdapter.FieldType.FLOAT, ADAPTER.fieldType(0));
        assertEquals(ReplicaAdapter.FieldType.SHORT, ADAPTER.fieldType(4));
        assertFalse(ADAPTER.ownerOnly(0));
        assertTrue(ADAPTER.ownerOnly(7));
        assertTrue(ADAPTER.ownerOnly(8));

        ReplicatedUnit a = unit(1f, 2f);
        ReplicatedUnit b = unit(1f, 2f);
        assertEquals(0L, ADAPTER.dirtyMask(a, b));
        b.y = 3f;
        b.secret = 7L;
        b.notReplicated = 99;
        assertEquals((1L << 1) | (1L << 7), ADAPTER.dirtyMask(a, b));

        long[] raw = new long[9];
        b.team = -128;
        b.animation = Short.MIN_VALUE;
        b.cooldown = -0.5;
        ADAPTER.extract(b, raw);
        ReplicatedUnit c = new ReplicatedUnit();
        ADAPTER.apply(raw, c);
        assertEquals(b.y, c.y);
        assertEquals(-128, c.team);
        assertEquals(Short.MIN_VALUE, c.animation);
        assertEquals(-0.5, c.cooldown);
        assertEquals(7L, c.secret);
        assertEquals(0, c.notReplicated);
    }

    /** #5035: Ein {@code ownerOnly}-Feld erreicht ausschließlich den besitzenden Client (Wert und Rohbytes). */
    @Test
    void ownerOnlyFieldReachesOnlyTheOwningClient() {
        SnapshotReplicator.Server<ReplicatedUnit> server = new SnapshotReplicator.Server<>(ADAPTER);
        SnapshotReplicator.Client<ReplicatedUnit> owner = new SnapshotReplicator.Client<>(ADAPTER);
        SnapshotReplicator.Client<ReplicatedUnit> other = new SnapshotReplicator.Client<>(ADAPTER);
        ReplicatedUnit hero = unit(5f, 6f);
        hero.secret = SECRET;
        hero.cooldown = 1.25;
        Map<Integer, ReplicatedUnit> world = new TreeMap<>(Map.of(1, hero));
        Map<Integer, Integer> owners = Map.of(1, 10);

        for (int round = 0; round < 3; round++) {
            hero.x += 1f;
            hero.secret += round == 0 ? 0 : 1;
            server.record(world, owners);
            byte[] forOwner = server.encode(10);
            byte[] forOther = server.encode(20);
            server.ack(10, owner.apply(forOwner));
            server.ack(20, other.apply(forOther));
            assertTrue(contains(forOwner, hero.secret));
            assertFalse(contains(forOther, hero.secret));
            assertFalse(contains(forOther, Double.doubleToRawLongBits(1.25)));
            assertTrue(round > 0 || forOther.length < forOwner.length);
        }
        ReplicatedUnit seenByOwner = new ReplicatedUnit();
        ReplicatedUnit seenByOther = new ReplicatedUnit();
        assertTrue(owner.read(1, seenByOwner));
        assertTrue(other.read(1, seenByOther));
        assertEquals(hero.secret, seenByOwner.secret);
        assertEquals(1.25, seenByOwner.cooldown);
        assertEquals(0L, seenByOther.secret);
        assertEquals(0.0, seenByOther.cooldown);
        assertEquals(hero.x, seenByOther.x);
        assertEquals(hero.x, seenByOwner.x);
        // Auch ein Vollsnapshot enthält die geheimen Felder nur für den Besitzer.
        assertTrue(contains(server.encodeFull(10), hero.secret));
        assertFalse(contains(server.encodeFull(20), hero.secret));
    }

    /**
     * #5034: 50 Entitäten, 20 Hz, 200 Ticks, 5 % Paketverlust, Bestätigung mit 2 Ticks Verzögerung. Je Tick
     * bewegen sich 6 zufällige Entitäten. Delta-Bytes vs. Vollsnapshot-Bytes; Client konvergiert auf den Server.
     */
    @Test
    void deltaAgainstAckedBaselineSavesAtLeastEightyPercentBandwidthForFiftyEntities() {
        Random random = new Random(20_201_202L);
        SnapshotReplicator.Server<ReplicatedUnit> server = new SnapshotReplicator.Server<>(ADAPTER);
        SnapshotReplicator.Client<ReplicatedUnit> client = new SnapshotReplicator.Client<>(ADAPTER);
        Map<Integer, ReplicatedUnit> world = new TreeMap<>();
        for (int id = 1; id <= 50; id++) {
            world.put(id, unit(id, -id));
        }
        long deltaBytes = 0;
        long fullBytes = 0;
        Deque<Integer> pendingAcks = new ArrayDeque<>();
        int ticks = 200;
        for (int tick = 1; tick <= ticks; tick++) {
            for (int moved = 0; moved < 6; moved++) {
                ReplicatedUnit u = world.get(1 + random.nextInt(50));
                u.x += random.nextFloat();
                u.y += random.nextFloat();
            }
            if (tick % 10 == 0) {
                world.get(1 + random.nextInt(50)).health -= 5;
            }
            server.record(world, Map.of());
            byte[] delta = server.encode(7);
            deltaBytes += delta.length;
            fullBytes += server.encodeFull(7).length;
            boolean lost = tick < ticks && random.nextDouble() < 0.05;
            if (!lost) {
                int applied = client.apply(delta);
                if (applied > 0) {
                    pendingAcks.addLast(applied);
                }
            }
            if (pendingAcks.size() > 2) {
                server.ack(7, pendingAcks.removeFirst());
            }
        }
        double saving = 1.0 - (double) deltaBytes / fullBytes;
        System.out.printf("#5034 delta=%d B, full=%d B, saving=%.1f %%%n", deltaBytes, fullBytes, saving * 100);
        assertTrue(saving >= 0.80, "saving was " + saving);

        assertEquals(ticks, client.latestTick());
        assertEquals(50, client.entityIds().size());
        for (Map.Entry<Integer, ReplicatedUnit> e : world.entrySet()) {
            ReplicatedUnit seen = new ReplicatedUnit();
            assertTrue(client.read(e.getKey(), seen));
            assertEquals(0L, ADAPTER.dirtyMask(e.getValue(), seen));
        }
    }

    /** Ohne Bestätigung oder bei unbekannter Baseline fällt der Server auf Vollsnapshots zurück. */
    @Test
    void fallsBackToFullSnapshotAndRejectsUnknownBaselineAndStalePackets() {
        SnapshotReplicator.Server<ReplicatedUnit> server = new SnapshotReplicator.Server<>(ADAPTER);
        Map<Integer, ReplicatedUnit> world = new TreeMap<>(Map.of(1, unit(1, 1), 2, unit(2, 2)));
        server.record(world, Map.of());
        byte[] first = server.encode(1);
        assertArrayEquals(server.encodeFull(1), first);

        server.record(world, Map.of());
        server.ack(1, 1);
        byte[] delta = server.encode(1);
        assertTrue(delta.length < first.length);

        SnapshotReplicator.Client<ReplicatedUnit> fresh = new SnapshotReplicator.Client<>(ADAPTER);
        assertEquals(-1, fresh.apply(delta));
        assertEquals(1, fresh.apply(first));
        assertEquals(-1, fresh.apply(first));
        assertEquals(2, fresh.apply(delta));
        assertThrows(IllegalArgumentException.class, () -> fresh.apply(new byte[] {1, 0}));
    }

    /** Entfernte Entitäten wandern über die Entfernungsliste, geänderte Besitzer schalten Felder erst dann frei. */
    @Test
    void removalsAndOwnershipChangesPropagateThroughDeltas() {
        SnapshotReplicator.Server<ReplicatedUnit> server = new SnapshotReplicator.Server<>(ADAPTER);
        SnapshotReplicator.Client<ReplicatedUnit> client = new SnapshotReplicator.Client<>(ADAPTER);
        ReplicatedUnit a = unit(1, 1);
        ReplicatedUnit b = unit(2, 2);
        a.secret = SECRET;
        Map<Integer, ReplicatedUnit> world = new TreeMap<>(Map.of(1, a, 2, b));
        server.record(world, Map.of(1, 99));
        server.ack(5, client.apply(server.encode(5)));
        ReplicatedUnit seen = new ReplicatedUnit();
        client.read(1, seen);
        assertEquals(0L, seen.secret);

        world.remove(2);
        server.record(world, Map.of(1, 5));
        byte[] delta = server.encode(5);
        assertEquals(2, client.apply(delta));
        assertFalse(client.read(2, new ReplicatedUnit()));
        assertTrue(client.read(1, seen));
        assertEquals(SECRET, seen.secret);
    }

    /** Der Adapter der Bandbreitenmessung ist ein reiner Datenvergleich: gleiche Eingabe, gleiche Bytes. */
    @Test
    void encodingIsDeterministic() {
        Map<Integer, ReplicatedUnit> world = new HashMap<>();
        world.put(3, unit(3, 3));
        world.put(1, unit(1, 1));
        SnapshotReplicator.Server<ReplicatedUnit> s1 = new SnapshotReplicator.Server<>(ADAPTER);
        SnapshotReplicator.Server<ReplicatedUnit> s2 = new SnapshotReplicator.Server<>(ADAPTER);
        s1.record(world, Map.of());
        s2.record(world, Map.of());
        assertArrayEquals(s1.encode(1), s2.encode(1));
        assertNotEquals(0, s1.encode(1).length);
    }
}
