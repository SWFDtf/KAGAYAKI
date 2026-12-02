package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5048}: Spawn von 1000 Entitäten erscheint auf allen Clients mit identischen IDs und Zuständen.
 */
class NetEntityRegistryTest {

    private static final Set<String> PREFABS = Set.of("npc", "crate", "projectile", "light", "door");
    private static final String[] PREFAB_LIST = PREFABS.stream().sorted().toArray(String[]::new);

    private static void assertSame(NetEntityRegistry expected, NetEntityRegistry actual) {
        assertEquals(expected.size(), actual.size());
        assertEquals(expected.entities().keySet(), actual.entities().keySet());
        for (Map.Entry<Long, NetEntityRegistry.NetEntity> e : expected.entities().entrySet()) {
            NetEntityRegistry.NetEntity other = actual.get(e.getKey());
            assertNotNull(other);
            assertEquals(e.getValue().prefab(), other.prefab());
            assertArrayEquals(e.getValue().initialState(), other.initialState());
        }
    }

    @Test
    void thousandSpawnsAppearOnAllClientsWithIdenticalIdsAndStates() {
        NetEntityRegistry server = new NetEntityRegistry(1, PREFABS);
        List<NetEntityRegistry> clients = List.of(
                new NetEntityRegistry(2, PREFABS), new NetEntityRegistry(3, PREFABS),
                new NetEntityRegistry(4, PREFABS));
        Random rnd = new Random(5048);
        List<byte[]> wire = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            byte[] state = new byte[16 + rnd.nextInt(32)];
            rnd.nextBytes(state);
            wire.add(NetEntityRegistry.encodeSpawn(server.spawn(PREFAB_LIST[rnd.nextInt(PREFAB_LIST.length)], state)));
        }
        assertEquals(1000, server.size());
        for (NetEntityRegistry c : clients) {
            for (byte[] message : wire) {
                c.apply(message.clone());
            }
            assertSame(server, c);
        }
        Set<Long> ids = new HashSet<>(server.entities().keySet());
        assertEquals(1000, ids.size(), "IDs müssen eindeutig sein");
    }

    @Test
    void despawnIsReplicatedAndSpawnIsIdempotent() {
        NetEntityRegistry server = new NetEntityRegistry(1, PREFABS);
        NetEntityRegistry client = new NetEntityRegistry(2, PREFABS);
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            NetEntityRegistry.NetEntity e = server.spawn("crate", new byte[] {(byte) i});
            ids.add(e.id());
            byte[] spawn = NetEntityRegistry.encodeSpawn(e);
            client.apply(spawn);
            client.apply(spawn);
        }
        for (int i = 0; i < 200; i += 3) {
            assertTrue(server.despawn(ids.get(i)));
            client.apply(NetEntityRegistry.encodeDespawn(ids.get(i)));
        }
        assertSame(server, client);
        assertEquals(200 - 67, client.size());
    }

    @Test
    void idsFromDifferentAuthoritiesNeverCollide() {
        NetEntityRegistry a = new NetEntityRegistry(1, PREFABS);
        NetEntityRegistry b = new NetEntityRegistry(2, PREFABS);
        NetEntityRegistry observer = new NetEntityRegistry(9, PREFABS);
        for (int i = 0; i < 500; i++) {
            observer.apply(NetEntityRegistry.encodeSpawn(a.spawn("npc", new byte[] {1})));
            observer.apply(NetEntityRegistry.encodeSpawn(b.spawn("door", new byte[] {2})));
        }
        assertEquals(1000, observer.size());
    }

    @Test
    void lateJoinerReceivesSnapshotAndUnknownPrefabIsRejected() {
        NetEntityRegistry server = new NetEntityRegistry(1, PREFABS);
        for (int i = 0; i < 50; i++) {
            server.spawn("light", new byte[] {(byte) i});
        }
        NetEntityRegistry late = new NetEntityRegistry(5, PREFABS);
        for (byte[] m : server.snapshotMessages()) {
            late.apply(m);
        }
        assertSame(server, late);
        assertThrows(IllegalArgumentException.class, () -> server.spawn("unbekannt", new byte[0]));
        NetEntityRegistry other = new NetEntityRegistry(6, Set.of("npc"));
        assertThrows(IllegalArgumentException.class, () -> other.apply(server.snapshotMessages().get(0)));
        byte[] state = {1, 2, 3};
        NetEntityRegistry.NetEntity e = server.spawn("door", state);
        state[0] = 99;
        assertTrue(Arrays.equals(new byte[] {1, 2, 3}, e.initialState()));
    }
}
