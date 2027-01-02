package de.swfdtf.gameplay;

import de.swfdtf.tools.CoopGateStarter;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link CoopNetSync} ({@code #3066}, {@code COOP_LOCAL_ONLINE}):
 * Client-Side-Prediction mit sequenzierten Eingaben, autoritative Host-Reconciliation und
 * gleitende State-Snapshot-Interpolation unter simuliertem 80-ms-Paketverzug mit 2 % Packet-Loss.
 */
class CoopNetSyncTest {

    @Test
    void handles80msLatencyAnd2PercentPacketLossWithoutUnresolvablePositionJumps() {
        double speed = 240.0;
        double dt = 1.0 / 60.0;
        double nominalStep = speed * dt; // 4.0 px je Tick

        CoopNetSync.NetworkProfile profile = new CoopNetSync.NetworkProfile(80.0, 5.0, 0.02, 3066L);
        CoopNetSync sync = new CoopNetSync(speed, 0.0, 2000.0, 0.0, 1080.0, profile);
        CoopNetSync.PredictedClient client1 = sync.addClient(1, 100.0, 540.0);
        CoopNetSync.PredictedClient client2 = sync.addClient(2, 1900.0, 540.0);

        double prevRemoteX = 1900.0;
        double maxRemoteStep = 0.0;

        // 360 Ticks (6 Sekunden) aktive Bewegung unter 80 ms Latenz + 5 ms Jitter + 2 % Paketverlust
        for (int tick = 0; tick < 360; tick++) {
            double p1Dir = (tick < 180) ? 1.0 : -0.5;
            double p2Dir = (tick < 180) ? -1.0 : 0.5;
            sync.step(Map.of(1, new double[] {p1Dir, 0.0}, 2, new double[] {p2Dir, 0.0}), dt);

            if (tick > 20) {
                CoopNetSync.Position remotePos = client1.interpolateRemotePlayer(2, sync.simulationTimeSec());
                double remoteDelta = Math.abs(remotePos.x() - prevRemoteX);
                if (remoteDelta > maxRemoteStep) {
                    maxRemoteStep = remoteDelta;
                }
                prevRemoteX = remotePos.x();
            } else {
                CoopNetSync.Position remotePos = client1.interpolateRemotePlayer(2, sync.simulationTimeSec());
                if (remotePos.x() > 0.0) {
                    prevRemoteX = remotePos.x();
                }
            }
        }

        // 90 Ticks (1,5 Sekunden) Ruhephase zum vollständigen Ausklingen offener Pakete und Korrektur-Offsets
        for (int tick = 0; tick < 90; tick++) {
            sync.step(Map.of(1, new double[] {0.0, 0.0}, 2, new double[] {0.0, 0.0}), dt);
        }

        assertTrue(sync.totalPacketsSent() > 1000, "Netzwerkpakete müssen gesendet worden sein");
        assertTrue(sync.totalPacketsDropped() > 0, "2 % Packet-Loss muss im Test tatsächlich Pakete verwerfen");
        assertTrue(client1.snapshotsApplied() > 200);
        assertTrue(client2.snapshotsApplied() > 200);

        // Keine unauflösbaren Positionssprünge: jeder Frame-Versatz bleibt eng am nominalen Schritt (4 px)
        assertTrue(client1.maxFrameDelta() <= nominalStep * 2.5,
                "Client 1 hatte unzulässigen Positionssprung: " + client1.maxFrameDelta());
        assertTrue(client2.maxFrameDelta() <= nominalStep * 2.5,
                "Client 2 hatte unzulässigen Positionssprung: " + client2.maxFrameDelta());
        assertTrue(maxRemoteStep <= nominalStep * 3.0,
                "Interpolierter Mitspieler sprang zu stark: " + maxRemoteStep);

        // Nach dem Ausklingen konvergieren beide Clients präzise auf die autoritative Host-Position
        CoopNetSync.Position host1 = sync.host().position(1);
        CoopNetSync.Position host2 = sync.host().position(2);
        assertEquals(host1.x(), client1.renderedPosition().x(), 0.5,
                "Client 1 muss auf Host-Position konvergieren");
        assertEquals(host2.x(), client2.renderedPosition().x(), 0.5,
                "Client 2 muss auf Host-Position konvergieren");

        CoopNetSync.Position finalRemote = client1.interpolateRemotePlayer(2, sync.simulationTimeSec());
        assertEquals(host2.x(), finalRemote.x(), 1.0,
                "Interpolierte Position von Spieler 2 muss auf Host-Position konvergieren");
    }

    @Test
    void coopGateStarterOnlineSessionDrivesCoopNetSync() {
        CoopGateStarter.Session session = new CoopGateStarter.Session(CoopGateStarter.Mode.LOOPBACK_ONLINE);
        session.advanceTicks(120);

        assertTrue(session.netSync().totalPacketsSent() > 0);
        assertTrue(session.netSync().client(1).snapshotsApplied() > 0);
        assertTrue(session.netSync().client(1).maxFrameDelta() <= CoopGateStarter.STEP * 2.5);
    }
}
