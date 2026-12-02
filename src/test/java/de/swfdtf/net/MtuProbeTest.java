package de.swfdtf.net;

import de.swfdtf.net.NetConditionSimulator.Conditions;
import de.swfdtf.net.NetConditionSimulator.Direction;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5031}: Bei künstlich gesetzter Pfad-MTU von 1280 findet die Probe die Grenze, die
 * Fragmentierung passt sich an und danach wird keine IP-Fragmentierung (Paket + 28 Byte &gt; MTU) mehr beobachtet.
 */
class MtuProbeTest {

    private static final int MTU = 1280;

    private static void runProbe(NetConditionSimulator sim, MtuProbe prober, MtuProbe responder, long from) {
        long t = from;
        while (!prober.isComplete() && t < from + 60_000) {
            prober.update(t);
            responder.update(t);
            t++;
        }
    }

    @Test
    void probeFindsConfiguredPathMtuExactly() {
        NetConditionSimulator sim = new NetConditionSimulator(31);
        sim.setBoth(Conditions.NONE.withDelay(10, 0).withPathMtu(MTU));
        List<Integer> changes = new ArrayList<>();
        MtuProbe prober = new MtuProbe(sim.endpointA(), MtuProbe.Config.defaults(), changes::add);
        MtuProbe responder = new MtuProbe(sim.endpointB(), MtuProbe.Config.defaults(), null);
        prober.start(0);
        runProbe(sim, prober, responder, 0);
        assertTrue(prober.isComplete());
        assertEquals(MTU, prober.pathMtu());
        assertEquals(MTU - 28, prober.maxPacketBytes());
        assertEquals(MTU - 28, changes.get(changes.size() - 1));
        assertTrue(prober.probesSent() <= 30, "logarithmisch viele Probes: " + prober.probesSent());
    }

    @Test
    void unrestrictedPathYieldsMaximumInOneProbe() {
        NetConditionSimulator sim = new NetConditionSimulator(32);
        sim.setBoth(Conditions.NONE.withDelay(10, 0));
        MtuProbe prober = new MtuProbe(sim.endpointA(), MtuProbe.Config.defaults(), null);
        MtuProbe responder = new MtuProbe(sim.endpointB(), MtuProbe.Config.defaults(), null);
        prober.start(0);
        runProbe(sim, prober, responder, 0);
        assertEquals(1500, prober.pathMtu());
        assertEquals(1, prober.probesSent());
    }

    @Test
    void probeRemainsSafeUnderRandomLoss() {
        for (long seed = 1; seed <= 10; seed++) {
            NetConditionSimulator sim = new NetConditionSimulator(seed);
            sim.setBoth(Conditions.NONE.withDelay(10, 3).withLoss(0.1).withPathMtu(MTU));
            MtuProbe prober = new MtuProbe(sim.endpointA(), MtuProbe.Config.defaults(), null);
            MtuProbe responder = new MtuProbe(sim.endpointB(), MtuProbe.Config.defaults(), null);
            prober.start(0);
            runProbe(sim, prober, responder, 0);
            assertTrue(prober.isComplete());
            assertTrue(prober.pathMtu() <= MTU, "Verlust darf nie zu hoch schätzen: " + prober.pathMtu());
            assertTrue(prober.pathMtu() >= 576);
        }
    }

    @Test
    void fragmentationLimitAdaptsAndNoIpFragmentationIsObservedAfterwards() {
        NetConditionSimulator data = new NetConditionSimulator(5031);
        data.setBoth(Conditions.NONE.withDelay(20, 5).withPathMtu(MTU));
        NetConditionSimulator probeNet = new NetConditionSimulator(5032);
        probeNet.setBoth(Conditions.NONE.withDelay(20, 5).withPathMtu(MTU));
        byte[] message = new byte[400_000];
        new Random(1).nextBytes(message);

        // Vorher: Ethernet-Annahme 1500 → Pakete über der Pfad-MTU würden fragmentiert (hier: verworfen).
        MessageFragmenter.Config before = new MessageFragmenter.Config(1472, 256, 150, 3_000, 1 << 24, 16);
        MessageFragmenter blindSender = new MessageFragmenter(data.endpointA(), before);
        MessageFragmenter blindReceiver = new MessageFragmenter(data.endpointB(), before);
        int blindId = blindSender.send(message, 0);
        List<byte[]> blindReceived = new ArrayList<>();
        for (long t = 0; t < 4_000; t++) {
            blindSender.update(t);
            blindReceiver.update(t, blindReceived::add);
        }
        long fragmentedBefore = data.stats(Direction.A_TO_B).mtuExceeded();
        assertTrue(fragmentedBefore > 0, "ohne Messung entstehen IP-Fragmente");
        assertEquals(MessageFragmenter.SendState.FAILED, blindSender.state(blindId));

        // Messung → Fragmentierungsgrenze übernehmen → erneut senden
        MtuProbe prober = new MtuProbe(probeNet.endpointA(), MtuProbe.Config.defaults(), null);
        MtuProbe responder = new MtuProbe(probeNet.endpointB(), MtuProbe.Config.defaults(), null);
        prober.start(5_000);
        runProbe(probeNet, prober, responder, 5_000);
        assertEquals(MTU, prober.pathMtu());

        NetConditionSimulator fresh = new NetConditionSimulator(5033);
        fresh.setBoth(Conditions.NONE.withDelay(20, 5).withLoss(0.02).withPathMtu(MTU));
        MessageFragmenter sender = new MessageFragmenter(fresh.endpointA(), before);
        MessageFragmenter receiver = new MessageFragmenter(fresh.endpointB(), before);
        sender.setMaxPacketSize(prober.maxPacketBytes());
        int id = sender.send(message, 0);
        List<byte[]> received = new ArrayList<>();
        for (long t = 0; t < 4_000 && sender.state(id) == MessageFragmenter.SendState.PENDING; t++) {
            sender.update(t);
            receiver.update(t, received::add);
        }
        assertEquals(1, received.size());
        assertArrayEquals(message, received.get(0));
        assertEquals(MessageFragmenter.SendState.DELIVERED, sender.state(id));
        assertEquals(0, fresh.stats(Direction.A_TO_B).mtuExceeded(), "keine IP-Fragmentierung beobachtet");
        assertEquals(0, fresh.stats(Direction.B_TO_A).mtuExceeded());
        System.out.println("MTU 1280: vorher " + fragmentedBefore + " übergroße Pakete, nachher 0");
    }

    @Test
    void restartFollowsAPathMtuDecrease() {
        NetConditionSimulator sim = new NetConditionSimulator(33);
        sim.setBoth(Conditions.NONE.withDelay(10, 0).withPathMtu(1500));
        MtuProbe prober = new MtuProbe(sim.endpointA(), MtuProbe.Config.defaults(), null);
        MtuProbe responder = new MtuProbe(sim.endpointB(), MtuProbe.Config.defaults(), null);
        prober.start(0);
        runProbe(sim, prober, responder, 0);
        assertEquals(1500, prober.pathMtu());
        sim.setBoth(Conditions.NONE.withDelay(10, 0).withPathMtu(1400));
        prober.restart(10_000);
        runProbe(sim, prober, responder, 10_000);
        assertEquals(1400, prober.pathMtu());
    }
}
