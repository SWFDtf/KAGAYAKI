package de.swfdtf.net;

import de.swfdtf.core.LocalWebSocketServer;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ICE-Signalisierung für WebRTC-Datenkanäle ({@code #5080}) über den {@link LobbyService}.
 *
 * <p>Textprotokoll: Der Client sendet {@code join <raum>} und erhält {@code joined host} oder {@code joined guest}.
 * Sobald der Gast beitritt, erhält der Gastgeber {@code peer}. {@code signal <daten>} (SDP oder ICE-Kandidat) wird
 * unverändert an die anderen Raummitglieder weitergereicht. Fehler: {@code error <Ergebnis>}.</p>
 */
public final class WebRtcSignalingServer implements AutoCloseable {

    private final LobbyService lobby = new LobbyService(LobbyService.Config.defaults());
    private final Map<String, String> roomIds = new HashMap<>();
    private final Map<Integer, LocalWebSocketServer.Connection> clients = new HashMap<>();
    private final AtomicInteger nextClient = new AtomicInteger();
    private final LocalWebSocketServer server;

    /**
     * Startet den Dienst auf dem Loopback-Interface.
     *
     * @param port Port; {@code 0} wählt einen freien Port
     * @throws IOException wenn der Port nicht gebunden werden kann
     */
    public WebRtcSignalingServer(int port) throws IOException {
        server = new LocalWebSocketServer(port, this::serve);
    }

    /**
     * Gebundener Port.
     *
     * @return Port
     */
    public int port() {
        return server.port();
    }

    /**
     * Raumverwaltung des Dienstes.
     *
     * @return Lobby
     */
    public LobbyService lobby() {
        return lobby;
    }

    private void serve(LocalWebSocketServer.Connection connection) {
        int id = nextClient.incrementAndGet();
        synchronized (this) {
            clients.put(id, connection);
        }
        try {
            LocalWebSocketServer.Message message;
            while ((message = connection.receive()) != null) {
                String text = message.asText();
                if (text.startsWith("join ")) {
                    join(id, text.substring(5));
                } else if (text.startsWith("signal ")) {
                    forward(id, text);
                }
            }
        } catch (IOException gone) {
            // Verbindung beendet.
        } finally {
            synchronized (this) {
                clients.remove(id);
                lobby.leave(id);
            }
        }
    }

    private synchronized void join(int id, String name) throws IOException {
        String roomId = roomIds.get(name);
        if (roomId == null || lobby.room(roomId) == null) {
            LobbyService.CreateResult created = lobby.createRoom(id, name, 2, null, Map.of());
            if (created.result() != LobbyService.Result.OK) {
                send(id, "error " + created.result());
                return;
            }
            roomIds.put(name, created.roomId());
            send(id, "joined host");
            return;
        }
        LobbyService.Result result = lobby.join(id, roomId, null);
        if (result != LobbyService.Result.OK) {
            send(id, "error " + result);
            return;
        }
        send(id, "joined guest");
        send(lobby.room(roomId).host(), "peer");
    }

    private synchronized void forward(int from, String text) throws IOException {
        String roomId = lobby.roomOf(from);
        if (roomId == null) {
            return;
        }
        for (int member : lobby.room(roomId).members()) {
            if (member != from) {
                send(member, text);
            }
        }
    }

    private void send(int client, String text) throws IOException {
        LocalWebSocketServer.Connection connection = clients.get(client);
        if (connection != null) {
            connection.sendText(text);
        }
    }

    @Override
    public void close() throws IOException {
        server.close();
    }
}
