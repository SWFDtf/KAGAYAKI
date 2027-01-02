package de.swfdtf.net;

import de.swfdtf.math.FixedPoint;
import de.swfdtf.state.DeterministicWorld;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5071}: Ausfall des Hosts führt per deterministischer Wahl und Zustandsübertragung innerhalb
 * von 3 s zur Fortsetzung mit allen anderen Spielern auf identischem Spielstand.
 */
class HostMigratorTest {

    private static DeterministicWorld createWorld() {
        DeterministicWorld world = new DeterministicWorld(5071L, 16);
        for (int i = 0; i < 4; i++) {
            world.spawn(FixedPoint.fromInt(i * 4), 0, FixedPoint.ratio(1, 4), 0, i + 1);
        }
        world.addSystem((w, tick, input) -> {
            for (int id = 0; id < 4; id++) {
                w.setPosition(id, FixedPoint.add(w.x(id), w.vx(id)),
                        FixedPoint.add(w.y(id), (int) ((input + id) & 3) * FixedPoint.ratio(1, 8)));
                w.setData(id, w.data(id) + w.nextInt(5));
            }
        });
        return world;
    }

    @Test
    void hostFailureMigratesWithin3SecondsAndResumesAllRemainingPlayers() {
        HostMigrator migrator = new HostMigrator(1, 0L);
        List<HostMigrator.PeerCandidate> roster = List.of(
                new HostMigrator.PeerCandidate(1, 0L, 10, true),
                new HostMigrator.PeerCandidate(2, 100L, 25, true),
                new HostMigrator.PeerCandidate(3, 200L, 20, true),
                new HostMigrator.PeerCandidate(4, 200L, 35, true));
        for (HostMigrator.PeerCandidate peer : roster) {
            migrator.registerPeer(peer);
        }

        // Deterministische Wahl muss unabhängig von der Reihenfolge bei allen überlebenden Peers denselben Host wählen
        int electedForward = HostMigrator.electHost(roster, 1);
        int electedReversed = HostMigrator.electHost(
                List.of(roster.get(3), roster.get(2), roster.get(1), roster.get(0)), 1);
        assertEquals(2, electedForward);
        assertEquals(electedForward, electedReversed);

        // 60 Ticks vor dem Host-Ausfall simulieren und bestätigten Snapshot ablegen
        DeterministicWorld hostWorld = createWorld();
        for (int tick = 0; tick < 60; tick++) {
            hostWorld.step(tick);
            migrator.onHostHeartbeat(tick * 16L);
        }
        byte[] snap = new byte[hostWorld.serializedSize()];
        hostWorld.writeTo(ByteBuffer.wrap(snap));
        long confirmedHash = hostWorld.stateHash();
        migrator.recordConfirmedState(hostWorld.tick(), snap, confirmedHash);

        // Letzter Host-Heartbeat war bei t = 944 ms. Bei t = 2444 ms (1500 ms Timeout) wird Ausfall erkannt.
        long detectTime = 944L + 1_500L;
        assertTrue(migrator.isHostTimedOut(detectTime));

        Map<Integer, DeterministicWorld> resumedWorlds = new HashMap<>();
        DeterministicWorld newHostWorld = createWorld();
        newHostWorld.readFrom(ByteBuffer.wrap(snap));
        resumedWorlds.put(2, newHostWorld);

        HostMigrator.MigrationResult result = migrator.checkAndMigrate(detectTime, (newHost, targetPeer, state) -> {
            assertEquals(2, newHost);
            assertEquals(confirmedHash, state.stateHash());
            DeterministicWorld peerWorld = createWorld();
            peerWorld.readFrom(ByteBuffer.wrap(state.snapshotBytes()));
            assertEquals(confirmedHash, peerWorld.stateHash());
            resumedWorlds.put(targetPeer, peerWorld);
            return 180L; // 180 ms Zustandsübertragung
        });

        assertTrue(result.succeeded());
        assertEquals(1, result.oldHostId());
        assertEquals(2, result.newHostId());
        assertEquals(2, migrator.currentHostId());
        assertEquals(HostMigrator.Phase.MIGRATED, migrator.phase());
        assertEquals(60L, result.resumedTick());
        assertEquals(Set.of(2, 3, 4), result.activePeers());
        assertTrue(result.durationMillis() < 3_000L,
                "Host-Migration muss unter 3 s abschließen, dauerte: " + result.durationMillis() + " ms");

        // Alle drei verbleibenden Spieler setzen die Partie 60 weitere Ticks synchron fort
        for (int tick = 60; tick < 120; tick++) {
            for (DeterministicWorld w : resumedWorlds.values()) {
                w.step(tick);
            }
        }
        long expectedAfter = resumedWorlds.get(2).stateHash();
        assertEquals(expectedAfter, resumedWorlds.get(3).stateHash());
        assertEquals(expectedAfter, resumedWorlds.get(4).stateHash());
    }

    @Test
    void failsGracefullyWhenNoSurvivorsOrTransferTimesOut() {
        HostMigrator migrator = new HostMigrator(1, 0L);
        migrator.registerPeer(new HostMigrator.PeerCandidate(1, 0L, 5, true));
        migrator.recordConfirmedState(10L, new byte[] {1, 2, 3}, 42L);

        // Kein anderer verbundener Peer -> Migration schlägt sauber fehl
        HostMigrator.MigrationResult noCandidates = migrator.checkAndMigrate(2_000L, (h, t, s) -> 10L);
        assertFalse(noCandidates.succeeded());
        assertEquals(HostMigrator.Phase.FAILED, migrator.phase());

        // Übertragungs-Timeout schlägt fehl
        HostMigrator m2 = new HostMigrator(1, 0L, new HostMigrator.Config(1_000L, 500L));
        m2.registerPeer(new HostMigrator.PeerCandidate(1, 0L, 5, true));
        m2.registerPeer(new HostMigrator.PeerCandidate(2, 10L, 15, true));
        m2.registerPeer(new HostMigrator.PeerCandidate(3, 20L, 15, true));
        m2.recordConfirmedState(10L, new byte[] {1, 2}, 99L);
        HostMigrator.MigrationResult timeout = m2.checkAndMigrate(1_200L, (h, t, s) -> 800L);
        assertFalse(timeout.succeeded());
        assertEquals(HostMigrator.Phase.FAILED, m2.phase());
    }
}
