package de.swfdtf.net;

import de.swfdtf.net.LobbyService.CreateResult;
import de.swfdtf.net.LobbyService.Result;
import de.swfdtf.net.LobbyService.RoomInfo;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5040}: 1000 simulierte Clients erstellen und betreten (parallel) Räume ohne
 * Inkonsistenzen im Raumzähler; dazu Passwortschutz, Kapazität, Metadaten-Filter und Host-Migration.
 */
class LobbyServiceTest {

    private static final int CLIENTS = 1000;

    @Test
    void thousandConcurrentClientsKeepRoomCounterConsistent() throws Exception {
        LobbyService lobby = new LobbyService(new LobbyService.Config(10_000, 8, 256));
        AtomicInteger createdOk = new AtomicInteger();
        AtomicInteger joinedOk = new AtomicInteger();
        AtomicInteger leftOk = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int c = 0; c < CLIENTS; c++) {
            final int client = c;
            futures.add(pool.submit(() -> {
                Random rnd = new Random(client);
                start.await();
                for (int step = 0; step < 6; step++) {
                    int action = rnd.nextInt(10);
                    if (action < 3 || lobby.roomOf(client) == null && lobby.roomCount() == 0) {
                        String pw = rnd.nextBoolean() ? "pw" + client : null;
                        CreateResult r = lobby.createRoom(client, "Raum von " + client, 2 + rnd.nextInt(7), pw,
                                Map.of("mode", rnd.nextBoolean() ? "coop" : "pvp", "owner", "c" + client));
                        if (r.result() == Result.OK) {
                            createdOk.incrementAndGet();
                        } else {
                            assertEquals(Result.ALREADY_IN_ROOM, r.result());
                        }
                    } else if (action < 8) {
                        List<RoomInfo> rooms = lobby.list();
                        if (!rooms.isEmpty()) {
                            RoomInfo target = rooms.get(rnd.nextInt(rooms.size()));
                            // der Owner-Eintrag verrät das Passwort "pw<owner>" (Simulation eines Einladungscodes)
                            String owner = target.metadata().get("owner").substring(1);
                            Result res = lobby.join(client, target.id(), target.passwordProtected() ? "pw" + owner
                                    : null);
                            if (res == Result.OK) {
                                joinedOk.incrementAndGet();
                            } else {
                                rejected.incrementAndGet();
                            }
                        }
                    } else if (lobby.leave(client) == Result.OK) {
                        leftOk.incrementAndGet();
                    }
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) {
            f.get(60, TimeUnit.SECONDS);
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        List<RoomInfo> rooms = lobby.list();
        assertEquals(rooms.size(), lobby.roomCount(), "Raumzähler = tatsächliche Räume");
        assertEquals(lobby.createdRooms() - lobby.removedRooms(), lobby.roomCount(), "erstellt − entfernt");
        assertEquals(createdOk.get(), lobby.createdRooms(), "jedes erfolgreiche Erstellen wurde gezählt");
        int members = 0;
        Set<Integer> seen = new HashSet<>();
        for (RoomInfo r : rooms) {
            assertTrue(r.players() >= 1 && r.players() <= r.maxPlayers(), "Belegung " + r.players());
            assertTrue(r.members().contains(r.host()), "Host ist Mitglied");
            for (int m : r.members()) {
                assertTrue(seen.add(m), "Client " + m + " in mehreren Räumen");
                assertEquals(r.id(), lobby.roomOf(m));
            }
            members += r.players();
        }
        assertEquals(members, lobby.playerCount());
        assertEquals(createdOk.get() + joinedOk.get() - leftOk.get(), lobby.playerCount(),
                "Spielerbilanz aus allen erfolgreichen Operationen");
        System.out.printf("Lobby: %d Räume erstellt, %d entfernt, %d aktiv, %d Spieler, %d Beitritte, %d Ablehnungen, "
                        + "%d Host-Migrationen%n", lobby.createdRooms(), lobby.removedRooms(), lobby.roomCount(),
                lobby.playerCount(), joinedOk.get(), rejected.get(), lobby.hostMigrations());

        // Alle gehen: Lobby ist wieder leer, Zähler gleichen sich aus
        for (int c = 0; c < CLIENTS; c++) {
            lobby.leave(c);
        }
        assertEquals(0, lobby.roomCount());
        assertEquals(0, lobby.playerCount());
        assertEquals(lobby.createdRooms(), lobby.removedRooms());
        assertTrue(lobby.list().isEmpty());
    }

    @Test
    void thousandClientsFillRoomsExactlyToCapacity() throws Exception {
        LobbyService lobby = new LobbyService(new LobbyService.Config(10_000, 10, 64));
        // 100 Hosts erstellen Räume für je 10 Spieler; 900 weitere Clients treten parallel zufällig bei
        List<String> ids = new ArrayList<>();
        for (int h = 0; h < 100; h++) {
            CreateResult r = lobby.createRoom(h, "R" + h, 10, null, null);
            assertEquals(Result.OK, r.result());
            ids.add(r.roomId());
        }
        assertEquals(100, lobby.roomCount());
        ExecutorService pool = Executors.newFixedThreadPool(16);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger full = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (int c = 100; c < CLIENTS; c++) {
            final int client = c;
            futures.add(pool.submit(() -> {
                Result res = lobby.join(client, ids.get(new Random(client).nextInt(ids.size())), null);
                if (res == Result.OK) {
                    ok.incrementAndGet();
                } else {
                    assertEquals(Result.ROOM_FULL, res);
                    full.incrementAndGet();
                }
                return null;
            }));
        }
        for (Future<?> f : futures) {
            f.get(60, TimeUnit.SECONDS);
        }
        pool.shutdown();
        assertEquals(900, ok.get() + full.get());
        assertEquals(100 + ok.get(), lobby.playerCount());
        for (RoomInfo r : lobby.list()) {
            assertTrue(r.players() <= 10, "nie überbelegt");
        }
        assertEquals(100, lobby.roomCount());
    }

    @Test
    void passwordCapacityAndStateErrorsAreReported() {
        LobbyService lobby = new LobbyService(new LobbyService.Config(2, 4, 40));
        CreateResult secret = lobby.createRoom(1, "Geheim", 2, "hunter2", Map.of("map", "wald"));
        assertEquals(Result.OK, secret.result());
        assertTrue(lobby.room(secret.roomId()).passwordProtected());
        assertEquals(Result.WRONG_PASSWORD, lobby.join(2, secret.roomId(), null));
        assertEquals(Result.WRONG_PASSWORD, lobby.join(2, secret.roomId(), "falsch"));
        assertEquals(Result.OK, lobby.join(2, secret.roomId(), "hunter2"));
        assertEquals(Result.ROOM_FULL, lobby.join(3, secret.roomId(), "hunter2"));
        assertEquals(Result.ALREADY_IN_ROOM, lobby.join(2, secret.roomId(), "hunter2"));
        assertEquals(Result.ROOM_NOT_FOUND, lobby.join(3, "R999", null));
        assertEquals(Result.NOT_IN_ROOM, lobby.leave(3));
        assertEquals(Result.ALREADY_IN_ROOM, lobby.createRoom(1, "Zweiter", 2, null, null).result());
        assertEquals(Result.INVALID, lobby.createRoom(4, " ", 2, null, null).result());
        assertEquals(Result.INVALID, lobby.createRoom(4, "x", 5, null, null).result(), "über Spielergrenze");
        assertEquals(Result.INVALID, lobby.createRoom(4, "x", 2, null, Map.of("k", "v".repeat(50))).result());
        assertEquals(Result.OK, lobby.createRoom(4, "Offen", 2, null, null).result());
        assertEquals(Result.LIMIT_REACHED, lobby.createRoom(5, "Dritter", 2, null, null).result());
        assertEquals(2, lobby.roomCount());
        assertNull(lobby.roomOf(5));
    }

    @Test
    void listFiltersByMetadataAndFreeSlots() {
        LobbyService lobby = new LobbyService(LobbyService.Config.defaults());
        lobby.createRoom(1, "A", 2, null, Map.of("mode", "coop"));
        lobby.createRoom(2, "B", 4, null, Map.of("mode", "pvp"));
        lobby.createRoom(3, "C", 2, "pw", Map.of("mode", "coop"));
        lobby.join(4, lobby.roomOf(1), null); // A ist voll
        assertEquals(3, lobby.list().size());
        List<RoomInfo> openCoop = lobby.list(r -> "coop".equals(r.metadata().get("mode"))
                && r.players() < r.maxPlayers());
        assertEquals(List.of("C"), openCoop.stream().map(RoomInfo::name).toList());
        assertEquals(List.of("A", "B", "C"), lobby.list().stream().map(RoomInfo::name).toList(),
                "Erstellungsreihenfolge");
        assertEquals(Result.NOT_HOST, lobby.updateMetadata(4, Map.of("mode", "x")));
        assertEquals(Result.OK, lobby.updateMetadata(1, Map.of("mode", "race")));
        assertEquals("race", lobby.room(lobby.roomOf(1)).metadata().get("mode"));
        assertEquals(Result.NOT_IN_ROOM, lobby.updateMetadata(9, Map.of()));
    }

    @Test
    void hostMigratesToLongestPresentMemberAndEmptyRoomIsRemoved() {
        LobbyService lobby = new LobbyService(LobbyService.Config.defaults());
        String room = lobby.createRoom(10, "Raum", 4, null, null).roomId();
        lobby.join(20, room, null);
        lobby.join(30, room, null);
        assertEquals(10, lobby.room(room).host());
        assertEquals(Result.OK, lobby.leave(20)); // kein Host: keine Migration
        assertEquals(10, lobby.room(room).host());
        assertEquals(0, lobby.hostMigrations());
        assertEquals(Result.OK, lobby.leave(10));
        assertEquals(30, lobby.room(room).host(), "dienstältestes verbleibendes Mitglied");
        assertEquals(1, lobby.hostMigrations());
        lobby.join(40, room, null);
        assertEquals(Result.OK, lobby.leave(30));
        assertEquals(40, lobby.room(room).host());
        assertEquals(Result.OK, lobby.leave(40));
        assertNull(lobby.room(room), "leerer Raum entfällt");
        assertEquals(0, lobby.roomCount());
        assertEquals(1, lobby.removedRooms());
        assertFalse(lobby.list().iterator().hasNext());
    }
}
