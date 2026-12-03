package de.swfdtf.net;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Relay-Fallback ({@code #5042}) als {@link DatagramLink}: leitet den Verkehr zweier Clients über einen
 * TURN-artigen {@link Server}, wenn Hole-Punching ({@link NatPuncher}) scheitert, und ist für die Spiellogik
 * transparent, weil der Link unverändert unter {@link KagTransport}, {@link MessageFragmenter} oder
 * {@link ConnectionLifecycle} liegt.
 *
 * <p><b>Pfadwahl ({@link Path}):</b> Solange der Puncher arbeitet ({@code PUNCHING}), laufen Nutzdaten bereits
 * über den Relay – die Sitzung wartet also nie auf das Punching. Gelingt es, wechselt der Link auf {@code DIRECT}
 * (Nutzdaten direkt, Pings alle {@link Config#pingIntervalMillis()}); scheitert es (z. B. symmetrisches NAT), bleibt
 * es beim Relay ({@code RELAYED}), ohne dass eine Nachricht verloren geht oder die Sitzung abbricht. Im Zustand
 * {@code DIRECT} wird der Pfad überwacht: kommt länger als {@link Config#directTimeoutMillis()} nichts direkt an
 * (NAT-Rebinding, Pfadausfall), schaltet der Link automatisch auf {@code RELAYED} um; ein darüberliegender
 * zuverlässiger Transport wiederholt die dabei verlorenen Pakete. Der Wechsel ist einseitig und endgültig.</p>
 *
 * <p><b>Wire-Format:</b> {@code RELAY_REGISTER = E8 · u64 Sitzung · u32 Client} (alle
 * {@link Config#registerIntervalMillis()} wiederholt, hält das NAT-Loch zum Relay offen),
 * {@code RELAY_DATA = E7 · u64 Sitzung · u32 Absender · Nutzdaten}, {@code DIRECT_DATA = D1 · Nutzdaten},
 * {@code DIRECT_PING = D2}. Der Relay sieht Nutzdaten im Klartext; Verschlüsselung gehört in die darüberliegende
 * Schicht ({@link PacketCrypto}). Nicht thread-sicher.</p>
 */
public final class RelayTransport implements DatagramLink {

    private static final int RELAY_DATA = 0xE7;
    private static final int RELAY_REGISTER = 0xE8;
    private static final int DIRECT_DATA = 0xD1;
    private static final int DIRECT_PING = 0xD2;
    private static final int RELAY_HEADER = 13;

    /** Aktueller Datenpfad. */
    public enum Path {
        /** Punching läuft, Nutzdaten gehen über den Relay. */
        PUNCHING,
        /** Direkte Verbindung zur Gegenstelle. */
        DIRECT,
        /** Dauerhaft über den Relay. */
        RELAYED
    }

    /** Empfänger von Pfadwechseln. */
    @FunctionalInterface
    public interface PathListener {
        /**
         * Wird bei jedem Pfadwechsel gerufen.
         *
         * @param from alter Pfad
         * @param to   neuer Pfad
         */
        void onPathChanged(Path from, Path to);
    }

    /**
     * Zeitkonfiguration.
     *
     * @param registerIntervalMillis Abstand der Relay-Registrierung
     * @param pingIntervalMillis     Abstand der direkten Pings
     * @param directTimeoutMillis    Stille auf dem direkten Pfad bis zum Umschalten auf den Relay
     */
    public record Config(long registerIntervalMillis, long pingIntervalMillis, long directTimeoutMillis) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei nicht positiven Zeiten oder Timeout ≤ Ping-Intervall
         */
        public Config {
            if (registerIntervalMillis <= 0 || pingIntervalMillis <= 0 || directTimeoutMillis <= pingIntervalMillis) {
                throw new IllegalArgumentException("Ungültige Relay-Konfiguration");
            }
        }

        /**
         * Standard: Registrierung alle 500 ms, Ping alle 250 ms, Umschalten nach 1,5 s Stille.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(500, 250, 1_500);
        }
    }

    private final PacketSocket socket;
    private final NatPuncher puncher;
    private final InetSocketAddress relay;
    private final long sessionId;
    private final int clientId;
    private final Config config;
    private final PathListener listener;
    private final ArrayDeque<byte[]> inbox = new ArrayDeque<>();
    private Path path;
    private long lastRegister = Long.MIN_VALUE / 2;
    private long lastPing = Long.MIN_VALUE / 2;
    private long lastDirectRx;
    private long directSent;
    private long relaySent;
    private long directReceived;
    private long relayReceived;
    private long fallbacks;
    private boolean closed;

    /**
     * Erzeugt den Link.
     *
     * @param socket    Socket des Clients (derselbe wie beim Puncher)
     * @param puncher   Puncher oder {@code null} für reinen Relay-Betrieb
     * @param relay     Adresse des Relay-Servers
     * @param sessionId Sitzungs-ID (beide Clients gleich)
     * @param clientId  eigene Client-ID (innerhalb der Sitzung eindeutig)
     * @param config    Zeitkonfiguration
     * @param listener  Empfänger der Pfadwechsel oder {@code null}
     */
    public RelayTransport(PacketSocket socket, NatPuncher puncher, InetSocketAddress relay, long sessionId,
                          int clientId, Config config, PathListener listener) {
        this.socket = Objects.requireNonNull(socket, "socket");
        this.puncher = puncher;
        this.relay = Objects.requireNonNull(relay, "relay");
        this.sessionId = sessionId;
        this.clientId = clientId;
        this.config = Objects.requireNonNull(config, "config");
        this.listener = listener;
        this.path = puncher == null ? Path.RELAYED : Path.PUNCHING;
    }

    /**
     * Aktueller Pfad.
     *
     * @return Pfad
     */
    public Path path() {
        return path;
    }

    @Override
    public void send(byte[] data, int length, long nowMillis) {
        if (closed) {
            return;
        }
        update(nowMillis);
        if (path == Path.DIRECT) {
            byte[] p = new byte[length + 1];
            p[0] = (byte) DIRECT_DATA;
            System.arraycopy(data, 0, p, 1, length);
            directSent++;
            socket.sendTo(puncher.confirmedPeer(), p, p.length);
        } else {
            ByteBuffer bb = ByteBuffer.allocate(RELAY_HEADER + length).put((byte) RELAY_DATA).putLong(sessionId)
                    .putInt(clientId).put(data, 0, length);
            relaySent++;
            socket.sendTo(relay, bb.array(), bb.position());
        }
    }

    @Override
    public int receive(byte[] dst, long nowMillis) {
        if (closed) {
            return -1;
        }
        update(nowMillis);
        byte[] next = inbox.poll();
        if (next == null) {
            return -1;
        }
        int n = Math.min(next.length, dst.length);
        System.arraycopy(next, 0, dst, 0, n);
        return n;
    }

    /**
     * Liest den Socket, treibt den Puncher an, aktualisiert Registrierung, Pings und Pfad. Wird von
     * {@link #send} und {@link #receive} automatisch gerufen, kann aber auch allein zyklisch laufen.
     *
     * @param nowMillis aktuelle Zeit
     */
    public void update(long nowMillis) {
        PacketSocket.Datagram d;
        while ((d = socket.receive()) != null) {
            handle(d, nowMillis);
        }
        if (puncher != null) {
            puncher.tick(nowMillis);
        }
        if (nowMillis - lastRegister >= config.registerIntervalMillis()) {
            lastRegister = nowMillis;
            byte[] reg = ByteBuffer.allocate(RELAY_HEADER).put((byte) RELAY_REGISTER).putLong(sessionId)
                    .putInt(clientId).array();
            socket.sendTo(relay, reg, reg.length);
        }
        if (path == Path.PUNCHING) {
            if (puncher.state() == NatPuncher.State.CONNECTED) {
                lastDirectRx = nowMillis;
                lastPing = Long.MIN_VALUE / 2;
                switchTo(Path.DIRECT);
            } else if (puncher.state() == NatPuncher.State.FAILED) {
                switchTo(Path.RELAYED);
            }
        }
        if (path == Path.DIRECT) {
            if (nowMillis - lastDirectRx > config.directTimeoutMillis()) {
                fallbacks++;
                switchTo(Path.RELAYED);
            } else if (nowMillis - lastPing >= config.pingIntervalMillis()) {
                lastPing = nowMillis;
                socket.sendTo(puncher.confirmedPeer(), new byte[] {(byte) DIRECT_PING}, 1);
            }
        }
    }

    private void handle(PacketSocket.Datagram d, long now) {
        if (puncher != null && puncher.handle(d, now)) {
            return;
        }
        byte[] data = d.data();
        if (data.length == 0) {
            return;
        }
        int type = data[0] & 0xFF;
        boolean fromPeer = puncher != null && d.source().equals(puncher.confirmedPeer());
        if ((type == DIRECT_DATA || type == DIRECT_PING) && fromPeer) {
            lastDirectRx = now;
            if (type == DIRECT_DATA) {
                directReceived++;
                inbox.add(Arrays.copyOfRange(data, 1, data.length));
            }
        } else if (type == RELAY_DATA && d.source().equals(relay) && data.length >= RELAY_HEADER
                && ByteBuffer.wrap(data, 1, 8).getLong() == sessionId) {
            relayReceived++;
            inbox.add(Arrays.copyOfRange(data, RELAY_HEADER, data.length));
        }
    }

    private void switchTo(Path next) {
        Path from = path;
        path = next;
        if (listener != null) {
            listener.onPathChanged(from, next);
        }
    }

    @Override
    public void close() {
        closed = true;
        inbox.clear();
    }

    /**
     * Nutzdatenpakete, die direkt gesendet wurden.
     *
     * @return Anzahl
     */
    public long directSent() {
        return directSent;
    }

    /**
     * Nutzdatenpakete, die über den Relay gesendet wurden.
     *
     * @return Anzahl
     */
    public long relaySent() {
        return relaySent;
    }

    /**
     * Direkt empfangene Nutzdatenpakete.
     *
     * @return Anzahl
     */
    public long directReceived() {
        return directReceived;
    }

    /**
     * Über den Relay empfangene Nutzdatenpakete.
     *
     * @return Anzahl
     */
    public long relayReceived() {
        return relayReceived;
    }

    /**
     * Zahl der Umschaltungen von {@code DIRECT} auf {@code RELAYED} wegen Pfadausfalls.
     *
     * @return Anzahl
     */
    public long fallbacks() {
        return fallbacks;
    }

    /**
     * TURN-artiger Relay-Server: ordnet je Sitzung bis zu zwei registrierten Clients ihre zuletzt beobachtete
     * Adresse zu und leitet {@code RELAY_DATA} an den jeweils anderen weiter.
     */
    public static final class Server {
        private static final int MAX_CLIENTS_PER_SESSION = 2;

        private final PacketSocket socket;
        private final Map<Long, Map<Integer, InetSocketAddress>> sessions = new HashMap<>();
        private long forwarded;
        private long dropped;

        /**
         * Erzeugt den Server.
         *
         * @param socket öffentlicher Socket
         */
        public Server(PacketSocket socket) {
            this.socket = Objects.requireNonNull(socket, "socket");
        }

        /**
         * Verarbeitet alle anliegenden Pakete.
         */
        public void pump() {
            PacketSocket.Datagram d;
            while ((d = socket.receive()) != null) {
                byte[] data = d.data();
                if (data.length < RELAY_HEADER) {
                    dropped++;
                    continue;
                }
                ByteBuffer bb = ByteBuffer.wrap(data);
                int type = bb.get() & 0xFF;
                long session = bb.getLong();
                int client = bb.getInt();
                Map<Integer, InetSocketAddress> members = type == RELAY_REGISTER
                        ? sessions.computeIfAbsent(session, k -> new HashMap<>())
                        : sessions.getOrDefault(session, Map.of());
                if (type == RELAY_REGISTER) {
                    if (members.containsKey(client) || members.size() < MAX_CLIENTS_PER_SESSION) {
                        members.put(client, d.source());
                    } else {
                        dropped++;
                    }
                } else if (type == RELAY_DATA && members.containsKey(client)) {
                    members.put(client, d.source());
                    InetSocketAddress target = null;
                    for (Map.Entry<Integer, InetSocketAddress> e : members.entrySet()) {
                        if (e.getKey() != client) {
                            target = e.getValue();
                        }
                    }
                    if (target == null) {
                        dropped++;
                    } else {
                        forwarded++;
                        socket.sendTo(target, data, data.length);
                    }
                } else {
                    dropped++;
                }
            }
        }

        /**
         * Zahl weitergeleiteter Datenpakete.
         *
         * @return Anzahl
         */
        public long forwarded() {
            return forwarded;
        }

        /**
         * Zahl verworfener Pakete (unbekannter Absender, zu kurz, dritter Client).
         *
         * @return Anzahl
         */
        public long dropped() {
            return dropped;
        }

        /**
         * Zahl aktiver Sitzungen.
         *
         * @return Anzahl
         */
        public int sessions() {
            return sessions.size();
        }
    }
}
