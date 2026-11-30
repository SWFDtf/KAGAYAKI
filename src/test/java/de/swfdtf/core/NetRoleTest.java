package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5027}: Eine Testszene, deren Gameplay-Code ausschließlich {@link NetRole} befragt
 * ({@code isServer()}, {@code hasAuthority()}, {@code shouldRun()}), läuft unverändert als Dedicated-Server,
 * Listen-Server und Peer-to-Peer und liefert auf allen Knoten und in allen Topologien dasselbe Ergebnis.
 */
class NetRoleTest {

    private static final int TICKS = 300;

    /** Nachricht zwischen Knoten: Absicht (Intent) oder replizierter Zustand. */
    private record Msg(String kind, int object, int value) {
    }

    /** Ein Knoten (Prozess) mit Rolle, Replik des Szenenzustands und Postfach. */
    private static final class Node {
        final NetRole role;
        final int[] avatarX = new int[2];
        int coins;
        int presentedFrames;
        int authoritativeWrites;
        final List<Msg> inbox = new ArrayList<>();

        Node(NetRole role) {
            this.role = role;
        }
    }

    /** Netz: liefert Nachrichten am Ende des Ticks aus (synchron, verlustfrei). */
    private static final class Net {
        final Map<Integer, Node> nodes = new LinkedHashMap<>();
        final List<Object[]> pending = new ArrayList<>();

        void send(int target, Msg msg) {
            pending.add(new Object[] {target, msg});
        }

        void broadcast(Node from, Msg msg) {
            for (Map.Entry<Integer, Node> e : nodes.entrySet()) {
                if (e.getValue() != from) {
                    send(e.getKey(), msg);
                }
            }
        }

        void deliver() {
            for (Object[] p : pending) {
                nodes.get((Integer) p[0]).inbox.add((Msg) p[1]);
            }
            pending.clear();
        }
    }

    /**
     * Die Testszene: zwei Spieler-Avatare (Besitzer = Spieler-Peer) und ein Welt-Münzzähler ({@code UNOWNED}).
     * Diese Methode kennt keine Topologie – nur die Rolle.
     */
    private static void sceneTick(Node node, Net net, int tick, int[] ownerOfAvatar, boolean produce) {
        NetRole role = node.role;
        for (Msg msg : List.copyOf(node.inbox)) {
            if (msg.kind.equals("intent") && role.hasAuthority(ownerOfAvatar[msg.object])) {
                applyMove(node, net, msg.object, msg.value);
            } else if (msg.kind.equals("pos") && !role.hasAuthority(ownerOfAvatar[msg.object])) {
                node.avatarX[msg.object] = msg.value;
            } else if (msg.kind.equals("coins") && !role.hasAuthority(NetRole.UNOWNED)) {
                node.coins = msg.value;
            }
        }
        node.inbox.clear();
        if (!produce) {
            return;
        }
        for (int avatar = 0; avatar < 2; avatar++) {
            int owner = ownerOfAvatar[avatar];
            if (role.shouldRun(NetRole.Execution.OWNER, owner)) {
                int move = (tick * (avatar + 3)) % 7 - 3;
                if (role.hasAuthority(owner)) {
                    applyMove(node, net, avatar, move);
                } else {
                    net.send(role.authorityFor(owner), new Msg("intent", avatar, move));
                }
            }
        }
        if (role.isServer() && role.shouldRun(NetRole.Execution.SERVER_ONLY, NetRole.UNOWNED) && tick % 10 == 0) {
            node.coins++;
            node.authoritativeWrites++;
            net.broadcast(node, new Msg("coins", -1, node.coins));
        }
        if (role.shouldRun(NetRole.Execution.PRESENTATION, NetRole.UNOWNED)) {
            node.presentedFrames++;
        }
    }

    private static void applyMove(Node node, Net net, int avatar, int move) {
        node.avatarX[avatar] += move;
        node.authoritativeWrites++;
        net.broadcast(node, new Msg("pos", avatar, node.avatarX[avatar]));
    }

    private static List<Node> run(Map<Integer, NetRole> roles, int[] ownerOfAvatar) {
        Net net = new Net();
        roles.forEach((peer, role) -> net.nodes.put(peer, new Node(role)));
        for (int tick = 0; tick < TICKS; tick++) {
            for (Node node : net.nodes.values()) {
                sceneTick(node, net, tick, ownerOfAvatar, true);
            }
            net.deliver();
        }
        for (int settle = 0; settle < 3; settle++) {
            for (Node node : net.nodes.values()) {
                sceneTick(node, net, TICKS, ownerOfAvatar, false);
            }
            net.deliver();
        }
        return new ArrayList<>(net.nodes.values());
    }

    private static int[] expectedPositions() {
        int[] x = new int[2];
        for (int tick = 0; tick < TICKS; tick++) {
            for (int avatar = 0; avatar < 2; avatar++) {
                x[avatar] += (tick * (avatar + 3)) % 7 - 3;
            }
        }
        return x;
    }

    @Test
    void testSceneRunsUnchangedAsDedicatedListenServerAndPeerToPeer() {
        int[] expected = expectedPositions();
        Map<Integer, NetRole> dedicated = new LinkedHashMap<>();
        dedicated.put(0, NetRole.dedicatedServer());
        dedicated.put(1, NetRole.dedicatedClient(1));
        dedicated.put(2, NetRole.dedicatedClient(2));
        Map<Integer, NetRole> listen = new LinkedHashMap<>();
        listen.put(0, NetRole.listenServerHost());
        listen.put(1, NetRole.listenServerClient(1));
        Map<Integer, NetRole> p2p = new LinkedHashMap<>();
        p2p.put(0, NetRole.peer(0));
        p2p.put(1, NetRole.peer(1));
        Map<String, List<Node>> results = new LinkedHashMap<>();
        results.put("dedicated", run(dedicated, new int[] {1, 2}));
        results.put("listen", run(listen, new int[] {0, 1}));
        results.put("p2p", run(p2p, new int[] {0, 1}));

        for (Map.Entry<String, List<Node>> e : results.entrySet()) {
            for (Node node : e.getValue()) {
                String where = e.getKey() + "/peer " + node.role.localPeerId();
                assertEquals(expected[0], node.avatarX[0], where);
                assertEquals(expected[1], node.avatarX[1], where);
                assertEquals(TICKS / 10, node.coins, where);
            }
        }
        List<Node> ded = results.get("dedicated");
        assertEquals(0, ded.get(0).presentedFrames, "Dedicated-Server ohne Präsentation");
        assertTrue(ded.get(1).presentedFrames > 0);
        assertEquals(0, ded.get(1).authoritativeWrites, "Clients schreiben nie autoritativ");
        assertEquals(0, ded.get(2).authoritativeWrites);
        assertTrue(results.get("listen").get(0).presentedFrames > 0, "Listen-Host präsentiert");
        assertEquals(0, results.get("listen").get(1).authoritativeWrites);
        List<Node> peers = results.get("p2p");
        assertEquals(TICKS + TICKS / 10, peers.get(0).authoritativeWrites, "Peer 0: eigener Avatar + Welt");
        assertEquals(TICKS, peers.get(1).authoritativeWrites, "Peer 1: nur eigener Avatar");
    }

    @Test
    void roleMatrix() {
        NetRole server = NetRole.dedicatedServer();
        assertTrue(server.isServer() && server.hasAuthority(1) && !server.hasPresentation());
        assertFalse(server.isLocallyOwned(1));
        NetRole client = NetRole.dedicatedClient(2);
        assertTrue(client.isClient() && client.isLocallyOwned(2) && !client.hasAuthority(2));
        assertEquals(0, client.authorityFor(2));
        assertTrue(client.isServerAuthoritative());
        NetRole host = NetRole.listenServerHost();
        assertTrue(host.isServer() && host.hasPresentation() && host.hasAuthority(1) && host.isLocallyOwned(0));
        NetRole p1 = NetRole.peer(1);
        assertTrue(p1.hasAuthority(1) && !p1.hasAuthority(0) && !p1.hasAuthority(NetRole.UNOWNED));
        assertFalse(p1.isServer() || p1.isServerAuthoritative());
        assertEquals(0, p1.authorityFor(NetRole.UNOWNED));
        assertEquals(0, p1.authorityFor(0));
        assertTrue(NetRole.peer(0).hasAuthority(NetRole.UNOWNED));
        NetRole offline = NetRole.standalone();
        assertTrue(offline.hasAuthority(5) && offline.shouldRun(NetRole.Execution.OWNER, 5) && offline.isServer());
        assertFalse(NetRole.peer(0).isLocallyOwned(NetRole.UNOWNED));
        assertThrows(IllegalArgumentException.class, () -> NetRole.dedicatedClient(0));
        assertThrows(IllegalArgumentException.class,
                () -> new NetRole(NetRole.Topology.DEDICATED_SERVER, 0, 0, true));
    }
}
