package de.swfdtf.ui;

import de.swfdtf.core.LocalWebSocketServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Spiegelt Inventar, Weltkarte und Dialoglog in den Browser eines zweiten Geräts und nimmt dessen Touch-Aktionen
 * als {@link UiEvent} entgegen ({@code #2015}). Der Browser-Client ist
 * {@code de.swfdtf.web.online.CompanionClientMain} (WebAssembly).
 *
 * <p>Protokoll (Text): Client {@code auth <token>}, danach {@code event <nr> <aktion> <ziel>}. Server
 * {@code state} gefolgt von Zeilen {@code I⇥gegenstand}, {@code M⇥id⇥name⇥0|1}, {@code L⇥text} sowie
 * {@code ack <nr>}, sobald das Spiel das Ereignis verarbeitet hat. Ohne gültiges Token wird getrennt.</p>
 *
 * <p>Ereignisse werden erst in {@link #pump(Consumer)} auf dem Spiel-Thread ausgeliefert.</p>
 */
public final class WasmRemoteUiCompanion implements AutoCloseable {

    private static final int MAX_PENDING = 256;

    /**
     * Ort auf der Weltkarte.
     *
     * @param id      Kennung für {@code travel}
     * @param name    Anzeigename
     * @param visited ob der Ort schon besucht wurde
     */
    public record Location(String id, String name, boolean visited) {
    }

    /**
     * Gespiegelter Stand.
     *
     * @param inventory Gegenstände
     * @param map       Orte
     * @param log       Dialoglog, älteste Zeile zuerst
     */
    public record Snapshot(List<String> inventory, List<Location> map, List<String> log) {
    }

    private record Pending(LocalWebSocketServer.Connection connection, String number, UiEvent event) {
    }

    private final String token;
    private final Set<LocalWebSocketServer.Connection> devices = ConcurrentHashMap.newKeySet();
    private final Queue<Pending> pending = new ConcurrentLinkedQueue<>();
    private final LocalWebSocketServer server;
    private volatile String state = "state";

    /**
     * Startet den Spiegel.
     *
     * @param bind  Adresse; für ein Tablet im lokalen Netz dessen Netzwerkadresse, sonst Loopback
     * @param port  Port; {@code 0} wählt einen freien Port
     * @param pages Dateien des Browser-Clients je Pfad oder {@code null}
     * @throws IOException wenn der Port nicht gebunden werden kann
     */
    public WasmRemoteUiCompanion(InetAddress bind, int port, Function<String, LocalWebSocketServer.Resource> pages)
            throws IOException {
        byte[] secret = new byte[16];
        new SecureRandom().nextBytes(secret);
        token = HexFormat.of().formatHex(secret);
        server = new LocalWebSocketServer(bind, port, pages, this::serve);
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
     * Kopplungs-Token; gehört in den Fragmentteil der Adresse ({@code …/index.html#<token>}).
     *
     * @return Token
     */
    public String token() {
        return token;
    }

    /**
     * Angemeldete Geräte.
     *
     * @return Anzahl
     */
    public int devices() {
        return devices.size();
    }

    /**
     * Veröffentlicht einen neuen Stand an alle Geräte.
     *
     * @param snapshot Stand
     */
    public void publish(Snapshot snapshot) {
        StringBuilder text = new StringBuilder("state");
        snapshot.inventory().forEach(item -> text.append("\nI\t").append(clean(item)));
        snapshot.map().forEach(place -> text.append("\nM\t").append(clean(place.id())).append('\t')
                .append(clean(place.name())).append('\t').append(place.visited() ? '1' : '0'));
        snapshot.log().forEach(line -> text.append("\nL\t").append(clean(line)));
        state = text.toString();
        devices.forEach(device -> send(device, state));
    }

    /**
     * Liefert wartende Ereignisse auf dem aufrufenden Thread aus und bestätigt sie.
     *
     * @param sink derselbe Empfänger wie für lokale Eingaben
     */
    public void pump(Consumer<UiEvent> sink) {
        Pending next;
        while ((next = pending.poll()) != null) {
            sink.accept(next.event());
            send(next.connection(), "ack " + next.number());
        }
    }

    private static String clean(String text) {
        return text.replace('\t', ' ').replace('\n', ' ');
    }

    private static void send(LocalWebSocketServer.Connection device, String text) {
        try {
            device.sendText(text);
        } catch (IOException gone) {
            // Die Leseschleife der Verbindung räumt auf.
        }
    }

    private void serve(LocalWebSocketServer.Connection connection) {
        try {
            LocalWebSocketServer.Message message = connection.receive();
            if (message == null || !MessageDigest.isEqual(("auth " + token).getBytes(StandardCharsets.UTF_8),
                    message.payload())) {
                return;
            }
            devices.add(connection);
            connection.sendText(state);
            while ((message = connection.receive()) != null) {
                String[] parts = message.asText().split(" ", 4);
                if (parts.length >= 3 && parts[0].equals("event") && pending.size() < MAX_PENDING) {
                    pending.add(new Pending(connection, parts[1],
                            new UiEvent(parts[2], parts.length > 3 ? parts[3] : "")));
                }
            }
        } catch (IOException gone) {
            // Gerät getrennt.
        } finally {
            devices.remove(connection);
        }
    }

    @Override
    public void close() {
        try {
            server.close();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
