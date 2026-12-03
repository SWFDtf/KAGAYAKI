package de.swfdtf.net;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.net.NetConditionSimulator.Conditions;
import de.swfdtf.net.NetRpc.Arg;
import de.swfdtf.net.NetRpc.Reliability;
import de.swfdtf.net.NetRpc.Side;
import de.swfdtf.net.NetRpc.Target;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5036}: Ein RPC mit ungültigen Argumenten wird serverseitig abgelehnt und protokolliert
 * (Handler läuft nicht, Zähler, {@link NetRpc.Rejection} und Warnung im {@link EngineLogger}); dazu gültige Aufrufe,
 * Zuverlässigkeitswahl, Multicast, generierte Stubs und ein Durchlauf über {@link KagTransport} mit Paketverlust.
 */
class NetRpcTest {

    /** Vom Server aus Sicht des Clients aufrufbare Methoden (Stub-Schnittstelle). */
    interface ServerApi {
        void jump(int height);

        void setName(String name, boolean ready);

        void move(float x, float y);

        void chat(byte[] blob);
    }

    /** Vom Server aus aufrufbare Client-Methoden (Stub-Schnittstelle). */
    interface ClientApi {
        void spawnEffect(int peer, int id);

        void announce(String text);
    }

    /** Aufgezeichnete Sendungen. */
    private record Sent(int peer, Reliability reliability, byte[] data) {
    }

    private final List<Sent> serverOut = new ArrayList<>();
    private final List<Sent> clientOut = new ArrayList<>();
    private final List<String> serverExecuted = new ArrayList<>();
    private final List<String> clientExecuted = new ArrayList<>();
    private EngineLogger serverLog;
    private NetRpc server;
    private NetRpc client;

    private static void define(NetRpc rpc, List<String> executed) {
        rpc.register("jump", Target.SERVER, Reliability.RELIABLE, List.of(Arg.intRange("height", 0, 10)),
                (peer, a) -> executed.add("jump " + peer + " " + a[0]));
        rpc.register("setName", Target.SERVER, Reliability.RELIABLE,
                List.of(Arg.string("name", 16), Arg.bool("ready")),
                (peer, a) -> executed.add("setName " + peer + " " + a[0] + " " + a[1]));
        rpc.register("move", Target.SERVER, Reliability.UNRELIABLE,
                List.of(Arg.floatRange("x", -100, 100), Arg.floatRange("y", -100, 100)),
                (peer, a) -> executed.add("move " + peer + " " + a[0] + " " + a[1]));
        rpc.register("chat", Target.SERVER, Reliability.RELIABLE, List.of(Arg.bytes("blob", 32)),
                (peer, a) -> executed.add("chat " + ((byte[]) a[0]).length));
        rpc.register("spawnEffect", Target.CLIENT, Reliability.RELIABLE, List.of(Arg.intRange("id", 0, 1000)),
                (peer, a) -> executed.add("spawnEffect " + peer + " " + a[0]));
        rpc.register("announce", Target.MULTICAST, Reliability.RELIABLE, List.of(Arg.string("text", 64)),
                (peer, a) -> executed.add("announce " + a[0]));
    }

    @BeforeEach
    void setUp() {
        serverLog = new EngineLogger();
        serverLog.setConsoleOutputEnabled(false);
        EngineLogger clientLog = new EngineLogger();
        clientLog.setConsoleOutputEnabled(false);
        server = new NetRpc(Side.SERVER, (p, r, d) -> serverOut.add(new Sent(p, r, d)), serverLog);
        client = new NetRpc(Side.CLIENT, (p, r, d) -> clientOut.add(new Sent(p, r, d)), clientLog);
        define(server, serverExecuted);
        define(client, clientExecuted);
        server.addPeer(1);
    }

    private static byte[] packet(int id, java.util.function.Consumer<ByteBuffer> body) {
        ByteBuffer bb = ByteBuffer.allocate(256);
        bb.putShort((short) id);
        body.accept(bb);
        return java.util.Arrays.copyOf(bb.array(), bb.position());
    }

    private static void varInt(ByteBuffer bb, long value) {
        long z = value << 1 ^ value >> 63;
        while ((z & ~0x7FL) != 0) {
            bb.put((byte) (z & 0x7F | 0x80));
            z >>>= 7;
        }
        bb.put((byte) z);
    }

    private boolean deliver(byte[] pkt) {
        return server.receive(1, pkt, pkt.length);
    }

    @Test
    void invalidArgumentsAreRejectedServerSideAndLogged() {
        // feindlicher Client umgeht die lokale Prüfung und schickt rohe Pakete
        byte[] outOfRange = packet(0, bb -> varInt(bb, 1000));
        assertFalse(deliver(outOfRange));
        assertTrue(serverExecuted.isEmpty(), "Handler darf nicht laufen");
        assertEquals(1, server.rejectedCount());
        NetRpc.Rejection rej = server.rejections().get(0);
        assertEquals(1, rej.peer());
        assertEquals("jump", rej.method());
        assertTrue(rej.reason().contains("height=1000"), rej.reason());
        EngineLogger.LogEntry entry = serverLog.getRecentEntries(10).get(0);
        assertEquals(EngineLogger.Level.WARN, entry.level());
        assertEquals("NetRpc", entry.category());
        assertTrue(entry.message().contains("jump") && entry.message().contains("abgelehnt"), entry.message());

        // weitere Fehlerklassen
        assertFalse(deliver(packet(99, bb -> { })), "unbekannte ID");
        assertFalse(deliver(new byte[] {0}), "zu kurz für die ID");
        assertFalse(deliver(packet(0, bb -> { })), "Argument fehlt");
        assertFalse(deliver(packet(0, bb -> {
            varInt(bb, 5);
            bb.put((byte) 7);
        })), "Restbytes");
        assertFalse(deliver(packet(1, bb -> {
            varInt(bb, 100);
            bb.put(new byte[100]);
            bb.put((byte) 1);
        })), "Text länger als 16 Bytes");
        assertFalse(deliver(packet(1, bb -> {
            varInt(bb, 2);
            bb.put((byte) 0xC3).put((byte) 0x28);
            bb.put((byte) 1);
        })), "ungültiges UTF-8");
        assertFalse(deliver(packet(1, bb -> {
            varInt(bb, 1);
            bb.put((byte) 'a');
            bb.put((byte) 2);
        })), "Wahrheitswert 2");
        assertFalse(deliver(packet(2, bb -> bb.putFloat(Float.NaN).putFloat(0))), "NaN");
        assertFalse(deliver(packet(2, bb -> bb.putFloat(0).putFloat(Float.POSITIVE_INFINITY))), "Unendlich");
        assertFalse(deliver(packet(2, bb -> bb.putFloat(100.5f).putFloat(0))), "Float außerhalb des Bereichs");
        assertFalse(deliver(packet(3, bb -> varInt(bb, 40))), "Länge über Grenze");
        assertFalse(deliver(packet(3, bb -> varInt(bb, 10))), "Länge über Paketende");
        assertFalse(deliver(packet(4, bb -> varInt(bb, 5))), "Client-Methode vom Client an den Server");
        assertFalse(deliver(packet(5, bb -> varInt(bb, 1))), "Multicast-Methode vom Client an den Server");
        assertTrue(serverExecuted.isEmpty());
        assertEquals(15, server.rejectedCount());
        assertEquals(15, serverLog.getRecentEntries(100).size());

        // Der Server bleibt benutzbar: ein gültiger Aufruf läuft
        assertTrue(deliver(packet(0, bb -> varInt(bb, 7))));
        assertEquals(List.of("jump 1 7"), serverExecuted);
        assertEquals(1, server.executedCount());
    }

    @Test
    void clientCallIsValidatedLocallyAndExecutesOnServerWithTypedArguments() {
        assertThrows(IllegalArgumentException.class, () -> client.call("jump", 11));
        assertThrows(IllegalArgumentException.class, () -> client.call("jump"));
        assertThrows(IllegalArgumentException.class, () -> client.call("jump", "x"));
        assertThrows(IllegalArgumentException.class, () -> client.call("setName", "x".repeat(17), true));
        assertThrows(IllegalArgumentException.class, () -> client.call("move", Float.NaN, 0f));
        assertThrows(IllegalArgumentException.class, () -> client.call("nope"));
        assertTrue(clientOut.isEmpty(), "nichts wurde gesendet");

        client.call("jump", 7);
        client.call("setName", "Schnee äöü", true);
        client.call("move", 12.5f, -3.25f);
        client.call("chat", (Object) new byte[] {1, 2, 3});
        assertEquals(4, clientOut.size());
        for (Sent s : clientOut) {
            assertEquals(NetRpc.SERVER_PEER, s.peer());
            assertTrue(deliver(s.data()));
        }
        assertEquals(List.of("jump 1 7", "setName 1 Schnee äöü true", "move 1 12.5 -3.25", "chat 3"),
                serverExecuted);
        assertEquals(0, server.rejectedCount());
    }

    @Test
    void reliabilityIsChosenPerMethod() {
        client.call("jump", 1);
        client.call("move", 1f, 2f);
        assertEquals(Reliability.RELIABLE, clientOut.get(0).reliability());
        assertEquals(Reliability.UNRELIABLE, clientOut.get(1).reliability());
        assertEquals(server.schemaHash(), client.schemaHash());
    }

    @Test
    void directionIsEnforcedOnBothSides() {
        assertThrows(IllegalArgumentException.class, () -> client.call("announce", "hi"), "Client darf nicht");
        assertThrows(IllegalArgumentException.class, () -> server.call("jump", 1), "Server ruft keine SERVER-RPC");
        assertThrows(IllegalArgumentException.class, () -> server.callTo(1, "jump", 1));
        assertThrows(IllegalArgumentException.class, () -> server.callTo(1, "announce", "hi"));
        // ein Server schickt einem Client eine SERVER-Methode: der Client lehnt ab
        byte[] bogus = packet(0, bb -> varInt(bb, 3));
        assertFalse(client.receive(NetRpc.SERVER_PEER, bogus, bogus.length));
        assertEquals(1, client.rejectedCount());
    }

    @Test
    void multicastReachesAllPeersAndTargetedCallOnlyOne() {
        server.addPeer(2);
        server.addPeer(3);
        server.call("announce", "Runde beginnt");
        assertEquals(3, serverOut.size());
        assertEquals(List.of(1, 2, 3), serverOut.stream().map(Sent::peer).toList());
        for (Sent s : serverOut) {
            assertTrue(client.receive(NetRpc.SERVER_PEER, s.data(), s.data().length));
        }
        assertEquals(List.of("announce Runde beginnt", "announce Runde beginnt", "announce Runde beginnt"),
                clientExecuted);
        serverOut.clear();
        server.callTo(2, "spawnEffect", 42);
        assertEquals(1, serverOut.size());
        assertEquals(2, serverOut.get(0).peer());
        server.removePeer(2);
        serverOut.clear();
        server.call("announce", "x");
        assertEquals(2, serverOut.size());
    }

    @Test
    void generatedStubsSerializeCallsThroughTheSender() {
        ServerApi api = client.stub(ServerApi.class);
        api.jump(4);
        api.setName("Zwerg", false);
        api.move(1.5f, 2.5f);
        api.chat(new byte[] {9});
        for (Sent s : clientOut) {
            assertTrue(deliver(s.data()));
        }
        assertEquals(List.of("jump 1 4", "setName 1 Zwerg false", "move 1 1.5 2.5", "chat 1"), serverExecuted);
        assertThrows(IllegalArgumentException.class, () -> api.jump(99), "Stub validiert vor dem Senden");

        ClientApi toClients = server.stub(ClientApi.class);
        toClients.spawnEffect(1, 17);
        toClients.announce("hallo");
        assertEquals(2, serverOut.size());
        assertTrue(client.receive(0, serverOut.get(0).data(), serverOut.get(0).data().length));
        assertTrue(client.receive(0, serverOut.get(1).data(), serverOut.get(1).data().length));
        assertEquals(List.of("spawnEffect 0 17", "announce hallo"), clientExecuted);
        assertTrue(api.toString().contains("ServerApi"));
    }

    @Test
    void stubCreationRejectsMismatchingInterfaces() {
        interface Unknown {
            void teleport();
        }

        interface WrongArity {
            void jump(int a, int b);
        }

        interface WrongType {
            void jump(String height);
        }

        interface MissingPeer {
            void spawnEffect(int id);
        }

        interface NonVoid {
            int jump(int h);
        }

        assertThrows(IllegalArgumentException.class, () -> client.stub(Unknown.class));
        assertThrows(IllegalArgumentException.class, () -> client.stub(WrongArity.class));
        assertThrows(IllegalArgumentException.class, () -> client.stub(WrongType.class));
        assertThrows(IllegalArgumentException.class, () -> server.stub(MissingPeer.class));
        assertThrows(IllegalArgumentException.class, () -> client.stub(NonVoid.class));
        assertThrows(IllegalArgumentException.class, () -> client.stub(String.class));
    }

    @Test
    void handlerExceptionIsContainedAndCounted() {
        NetRpc failing = new NetRpc(Side.SERVER, (p, r, d) -> { }, serverLog);
        failing.register("boom", Target.SERVER, Reliability.RELIABLE, List.of(), (p, a) -> {
            throw new IllegalStateException("kaputt");
        });
        byte[] pkt = packet(0, bb -> { });
        assertFalse(failing.receive(1, pkt, pkt.length));
        assertEquals(1, failing.handlerErrorCount());
        assertEquals(0, failing.rejectedCount());
        assertThrows(IllegalArgumentException.class,
                () -> failing.register("boom", Target.SERVER, Reliability.RELIABLE, List.of(), null));
    }

    @Test
    void reliableCallsArriveCompleteAndOrderedOverLossyKagTransport() {
        NetConditionSimulator sim = new NetConditionSimulator(5036);
        sim.setBoth(Conditions.NONE.withDelay(30, 10).withLoss(0.2));
        KagTransport clientNet = new KagTransport(sim.endpointA());
        KagTransport serverNet = new KagTransport(sim.endpointB());
        NetRpc srv = new NetRpc(Side.SERVER, (p, r, d) -> { }, serverLog);
        List<String> executed = new ArrayList<>();
        define(srv, executed);
        NetRpc cli = new NetRpc(Side.CLIENT, (p, r, d) -> clientNet.send(r == Reliability.RELIABLE
                ? KagTransport.Channel.RELIABLE_ORDERED : KagTransport.Channel.UNRELIABLE, d), serverLog);
        define(cli, new ArrayList<>());
        ServerApi api = cli.stub(ServerApi.class);
        for (int i = 0; i < 100; i++) {
            api.jump(i % 11);
            api.move(i, -i);
        }
        for (long t = 0; t < 30_000; t++) {
            clientNet.update(t, (ch, payload) -> { });
            serverNet.update(t, (ch, payload) -> srv.receive(1, payload, payload.length));
        }
        List<String> jumps = executed.stream().filter(s -> s.startsWith("jump")).toList();
        assertEquals(100, jumps.size(), "alle zuverlässigen Aufrufe kommen an");
        for (int i = 0; i < 100; i++) {
            assertEquals("jump 1 " + i % 11, jumps.get(i), "in Reihenfolge");
        }
        assertEquals(0, srv.rejectedCount());
        long moves = executed.stream().filter(s -> s.startsWith("move")).count();
        assertTrue(moves <= 100, "unzuverlässige Aufrufe kommen höchstens einmal an: " + moves);
    }

    @Test
    void wireFormatIsCompact() {
        client.call("jump", 5);
        assertArrayEquals(new byte[] {0, 0, 10}, clientOut.get(0).data());
        client.call("setName", "ab", true);
        assertEquals(2 + 1 + 2 + 1, clientOut.get(1).data().length);
        assertEquals("ab", new String(clientOut.get(1).data(), 3, 2, StandardCharsets.UTF_8));
    }
}
