package de.swfdtf.net;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * NAT-Traversal per UDP-Hole-Punching ({@code #5041}): ermittelt den öffentlichen Endpunkt über STUN
 * (RFC 5389 Binding-Request, {@code XOR-MAPPED-ADDRESS}), meldet ihn dem Lobby-Server ({@link Coordinator}) und
 * punched nach dessen Anweisung gleichzeitig zur Gegenstelle.
 *
 * <p><b>Ablauf je Client</b> ({@link State}): {@code DISCOVERING} (STUN) → {@code REGISTERING} (Endpunkt beim
 * Koordinator anmelden) → {@code READY} → ({@link #connectTo(int, long)} oder {@code PUNCH_START} der Gegenseite)
 * {@code PUNCHING} → {@code CONNECTED} oder {@code FAILED}. Beim Punching sendet jede Seite alle
 * {@link Config#punchIntervalMillis()} ein {@code PUNCH} an den vom Koordinator genannten Endpunkt der Gegenstelle;
 * ein empfangenes {@code PUNCH} wird mit {@code PUNCH_ACK} beantwortet, ein empfangenes {@code PUNCH_ACK} (nur vom
 * Gegenstellen-Endpunkt) bestätigt den bidirektionalen Pfad. Dadurch öffnet jede Seite ihr NAT für die andere
 * (Full Cone, Address-/Port-Restricted); bei symmetrischem NAT stimmt der per STUN ermittelte Port nicht mit dem
 * zur Gegenstelle verwendeten überein, das Punching scheitert nach {@link Config#punchTimeoutMillis()} → Fallback
 * {@link RelayTransport}.</p>
 *
 * <p>Der Puncher nutzt den Socket des Clients (derselbe für STUN, Koordinator und Gegenstelle, sonst änderte sich
 * die NAT-Abbildung). Nicht thread-sicher; Zeit ist die vom Aufrufer übergebene (virtuelle) Millisekundenzeit.</p>
 */
public final class NatPuncher {

    private static final int STUN_BINDING_REQUEST = 0x0001;
    private static final int STUN_BINDING_RESPONSE = 0x0101;
    private static final int STUN_MAGIC = 0x2112A442;
    private static final int STUN_XOR_MAPPED_ADDRESS = 0x0020;
    private static final int STUN_HEADER = 20;

    static final int REGISTER = 0xE3;
    static final int REGISTER_ACK = 0xE4;
    static final int CONNECT_REQUEST = 0xE5;
    static final int PUNCH_START = 0xE6;
    static final int PUNCH = 0xE1;
    static final int PUNCH_ACK = 0xE2;

    /** Zustand des Clients. */
    public enum State {
        /** Noch nicht gestartet. */
        IDLE,
        /** STUN-Anfrage läuft. */
        DISCOVERING,
        /** Anmeldung beim Koordinator läuft. */
        REGISTERING,
        /** Angemeldet, bereit für Verbindungen. */
        READY,
        /** Verbindungsanfrage an den Koordinator gesendet. */
        REQUESTING,
        /** Hole-Punching läuft. */
        PUNCHING,
        /** Direkter Pfad steht. */
        CONNECTED,
        /** Gescheitert (siehe {@link NatPuncher#failure()}). */
        FAILED
    }

    /**
     * Zeitkonfiguration.
     *
     * @param retryMillis          Wiederholabstand für STUN, Anmeldung und Verbindungsanfrage
     * @param discoveryTimeoutMillis Abbruch von STUN/Anmeldung
     * @param punchIntervalMillis  Abstand der PUNCH-Pakete
     * @param punchTimeoutMillis   Abbruch des Punchings
     */
    public record Config(long retryMillis, long discoveryTimeoutMillis, long punchIntervalMillis,
                         long punchTimeoutMillis) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei nicht positiven Zeiten
         */
        public Config {
            if (retryMillis <= 0 || discoveryTimeoutMillis <= 0 || punchIntervalMillis <= 0
                    || punchTimeoutMillis <= 0) {
                throw new IllegalArgumentException("Ungültige Puncher-Konfiguration");
            }
        }

        /**
         * Standard: Wiederholung 200 ms, Entdeckung 3 s, PUNCH alle 50 ms, Punch-Timeout 3 s.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(200, 3_000, 50, 3_000);
        }
    }

    private final PacketSocket socket;
    private final int clientId;
    private final InetSocketAddress stunServer;
    private final InetSocketAddress coordinator;
    private final Config config;
    private final byte[] transaction = new byte[12];
    private State state = State.IDLE;
    private String failure;
    private InetSocketAddress publicEndpoint;
    private InetSocketAddress peerEndpoint;
    private InetSocketAddress confirmedPeer;
    private int peerId = -1;
    private int token;
    private long stateSince;
    private long lastSend = Long.MIN_VALUE / 2;
    private long punchesSent;

    /**
     * Erzeugt einen Puncher.
     *
     * @param socket      Socket des Clients (Besitz bleibt beim Aufrufer)
     * @param clientId    eindeutige Client-ID beim Koordinator
     * @param stunServer  STUN-Server
     * @param coordinator Lobby-/Koordinationsserver
     * @param config      Zeitkonfiguration
     */
    public NatPuncher(PacketSocket socket, int clientId, InetSocketAddress stunServer,
                      InetSocketAddress coordinator, Config config) {
        this.socket = Objects.requireNonNull(socket, "socket");
        this.clientId = clientId;
        this.stunServer = Objects.requireNonNull(stunServer, "stunServer");
        this.coordinator = Objects.requireNonNull(coordinator, "coordinator");
        this.config = Objects.requireNonNull(config, "config");
        long seed = 0x9E3779B97F4A7C15L * (clientId + 1L);
        ByteBuffer.wrap(transaction).putLong(seed).putInt((int) (seed >>> 32));
    }

    /**
     * Startet die Entdeckung des öffentlichen Endpunkts und die Anmeldung.
     *
     * @param nowMillis aktuelle Zeit
     */
    public void start(long nowMillis) {
        if (state != State.IDLE && state != State.FAILED) {
            throw new IllegalStateException("Bereits gestartet: " + state);
        }
        failure = null;
        enter(State.DISCOVERING, nowMillis);
    }

    /**
     * Fordert vom Koordinator eine Verbindung zu einem anderen Client an (nur im Zustand {@code READY}).
     *
     * @param otherClientId Ziel-Client
     * @param nowMillis     aktuelle Zeit
     */
    public void connectTo(int otherClientId, long nowMillis) {
        if (state != State.READY) {
            throw new IllegalStateException("Nicht bereit: " + state);
        }
        peerId = otherClientId;
        enter(State.REQUESTING, nowMillis);
    }

    private void enter(State next, long now) {
        state = next;
        stateSince = now;
        lastSend = Long.MIN_VALUE / 2;
    }

    /**
     * Liest den Socket und lässt Zeitgeber laufen (für Nutzer, die keinen eigenen Empfangsweg haben).
     *
     * @param nowMillis aktuelle Zeit
     */
    public void update(long nowMillis) {
        PacketSocket.Datagram d;
        while ((d = socket.receive()) != null) {
            handle(d, nowMillis);
        }
        tick(nowMillis);
    }

    /**
     * Verarbeitet ein vom Aufrufer gelesenes Datagramm.
     *
     * @param datagram  Datagramm
     * @param nowMillis aktuelle Zeit
     * @return {@code true}, wenn es ein Puncher-/STUN-Paket war und verbraucht wurde
     */
    public boolean handle(PacketSocket.Datagram datagram, long nowMillis) {
        byte[] data = datagram.data();
        if (data.length == 0) {
            return false;
        }
        int type = data[0] & 0xFF;
        ByteBuffer bb = ByteBuffer.wrap(data);
        switch (type) {
            case 0x01 -> {
                if (state == State.DISCOVERING && datagram.source().equals(stunServer)) {
                    InetSocketAddress mapped = parseStunResponse(data, transaction);
                    if (mapped != null) {
                        publicEndpoint = mapped;
                        enter(State.REGISTERING, nowMillis);
                    }
                }
                return true;
            }
            case REGISTER_ACK -> {
                if (state == State.REGISTERING) {
                    enter(State.READY, nowMillis);
                }
                return true;
            }
            case PUNCH_START -> {
                if (data.length >= 15 && datagram.source().equals(coordinator)
                        && (state == State.READY || state == State.REQUESTING)) {
                    bb.get();
                    token = bb.getInt();
                    peerId = bb.getInt();
                    peerEndpoint = readEndpoint(bb);
                    enter(State.PUNCHING, nowMillis);
                }
                return true;
            }
            case PUNCH -> {
                if (data.length >= 5 && state != State.IDLE) {
                    bb.get();
                    if (bb.getInt() == token && token != 0) {
                        byte[] ack = ByteBuffer.allocate(5).put((byte) PUNCH_ACK).putInt(token).array();
                        socket.sendTo(datagram.source(), ack, ack.length);
                    }
                }
                return true;
            }
            case PUNCH_ACK -> {
                if (data.length >= 5 && state == State.PUNCHING && datagram.source().equals(peerEndpoint)) {
                    bb.get();
                    if (bb.getInt() == token) {
                        confirmedPeer = datagram.source();
                        enter(State.CONNECTED, nowMillis);
                    }
                }
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /**
     * Lässt die Zeitgeber laufen, ohne den Socket zu lesen (für Nutzer mit eigenem Empfangsweg wie
     * {@link RelayTransport}).
     *
     * @param now aktuelle Zeit
     */
    void tick(long now) {
        switch (state) {
            case DISCOVERING -> {
                if (now - stateSince >= config.discoveryTimeoutMillis()) {
                    fail("STUN ohne Antwort", now);
                } else if (due(now, config.retryMillis())) {
                    byte[] req = stunRequest(transaction);
                    socket.sendTo(stunServer, req, req.length);
                }
            }
            case REGISTERING -> {
                if (now - stateSince >= config.discoveryTimeoutMillis()) {
                    fail("Koordinator ohne Antwort", now);
                } else if (due(now, config.retryMillis())) {
                    ByteBuffer bb = ByteBuffer.allocate(11).put((byte) REGISTER).putInt(clientId);
                    writeEndpoint(bb, publicEndpoint);
                    socket.sendTo(coordinator, bb.array(), bb.position());
                }
            }
            case REQUESTING -> {
                if (now - stateSince >= config.discoveryTimeoutMillis()) {
                    fail("Koordinator lieferte keinen Punch-Start", now);
                } else if (due(now, config.retryMillis())) {
                    byte[] req = ByteBuffer.allocate(9).put((byte) CONNECT_REQUEST).putInt(clientId).putInt(peerId)
                            .array();
                    socket.sendTo(coordinator, req, req.length);
                }
            }
            case PUNCHING -> {
                if (now - stateSince >= config.punchTimeoutMillis()) {
                    fail("Hole-Punching ohne Antwort", now);
                } else if (due(now, config.punchIntervalMillis())) {
                    punchesSent++;
                    byte[] p = ByteBuffer.allocate(5).put((byte) PUNCH).putInt(token).array();
                    socket.sendTo(peerEndpoint, p, p.length);
                }
            }
            default -> {
            }
        }
    }

    private boolean due(long now, long interval) {
        if (now - lastSend >= interval) {
            lastSend = now;
            return true;
        }
        return false;
    }

    private void fail(String why, long now) {
        failure = why;
        enter(State.FAILED, now);
    }

    // ---- STUN (RFC 5389) --------------------------------------------------------------------------------------

    private static byte[] stunRequest(byte[] txid) {
        return ByteBuffer.allocate(STUN_HEADER).putShort((short) STUN_BINDING_REQUEST).putShort((short) 0)
                .putInt(STUN_MAGIC).put(txid).array();
    }

    private static byte[] stunResponse(byte[] txid, InetSocketAddress mapped) {
        ByteBuffer bb = ByteBuffer.allocate(STUN_HEADER + 12);
        bb.putShort((short) STUN_BINDING_RESPONSE).putShort((short) 12).putInt(STUN_MAGIC).put(txid);
        bb.putShort((short) STUN_XOR_MAPPED_ADDRESS).putShort((short) 8).put((byte) 0).put((byte) 1);
        bb.putShort((short) (mapped.getPort() ^ STUN_MAGIC >>> 16));
        byte[] ip = mapped.getAddress().getAddress();
        bb.putInt(ByteBuffer.wrap(ip).getInt() ^ STUN_MAGIC);
        return bb.array();
    }

    private static InetSocketAddress parseStunResponse(byte[] data, byte[] txid) {
        if (data.length < STUN_HEADER + 12) {
            return null;
        }
        ByteBuffer bb = ByteBuffer.wrap(data);
        if ((bb.getShort() & 0xFFFF) != STUN_BINDING_RESPONSE) {
            return null;
        }
        int length = bb.getShort() & 0xFFFF;
        if (bb.getInt() != STUN_MAGIC || length > data.length - STUN_HEADER) {
            return null;
        }
        for (byte b : txid) {
            if (bb.get() != b) {
                return null;
            }
        }
        int end = STUN_HEADER + length;
        while (bb.position() + 4 <= end) {
            int attr = bb.getShort() & 0xFFFF;
            int len = bb.getShort() & 0xFFFF;
            if (attr == STUN_XOR_MAPPED_ADDRESS && len >= 8 && bb.position() + len <= end) {
                bb.get();
                if (bb.get() != 1) {
                    return null;
                }
                int port = (bb.getShort() & 0xFFFF) ^ STUN_MAGIC >>> 16;
                int ip = bb.getInt() ^ STUN_MAGIC;
                try {
                    return new InetSocketAddress(InetAddress.getByAddress(ByteBuffer.allocate(4).putInt(ip).array()),
                            port);
                } catch (UnknownHostException e) {
                    return null;
                }
            }
            bb.position(bb.position() + len + (4 - len % 4) % 4);
        }
        return null;
    }

    private static void writeEndpoint(ByteBuffer bb, InetSocketAddress a) {
        bb.put(a.getAddress().getAddress()).putShort((short) a.getPort());
    }

    private static InetSocketAddress readEndpoint(ByteBuffer bb) {
        byte[] ip = new byte[4];
        bb.get(ip);
        int port = bb.getShort() & 0xFFFF;
        try {
            return new InetSocketAddress(InetAddress.getByAddress(ip), port);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException(e);
        }
    }

    // ---- Zugriff ----------------------------------------------------------------------------------------------

    /**
     * Aktueller Zustand.
     *
     * @return Zustand
     */
    public State state() {
        return state;
    }

    /**
     * Per STUN ermittelter öffentlicher Endpunkt.
     *
     * @return Endpunkt oder {@code null}
     */
    public InetSocketAddress publicEndpoint() {
        return publicEndpoint;
    }

    /**
     * Beim Koordinator erfragter Endpunkt der Gegenstelle.
     *
     * @return Endpunkt oder {@code null}
     */
    public InetSocketAddress peerEndpoint() {
        return peerEndpoint;
    }

    /**
     * Bestätigter direkter Endpunkt der Gegenstelle (nach {@code CONNECTED}).
     *
     * @return Endpunkt oder {@code null}
     */
    public InetSocketAddress confirmedPeer() {
        return confirmedPeer;
    }

    /**
     * Client-ID der Gegenstelle.
     *
     * @return ID oder {@code -1}
     */
    public int peerId() {
        return peerId;
    }

    /**
     * Grund des Scheiterns.
     *
     * @return Text oder {@code null}
     */
    public String failure() {
        return failure;
    }

    /**
     * Zahl gesendeter PUNCH-Pakete.
     *
     * @return Anzahl
     */
    public long punchesSent() {
        return punchesSent;
    }

    // ---- Server-Seite ---------------------------------------------------------------------------------------------

    /**
     * Minimaler STUN-Server: beantwortet Binding-Requests mit der beobachteten Absenderadresse.
     */
    public static final class StunServer {
        private final PacketSocket socket;
        private long answered;

        /**
         * Erzeugt den Server.
         *
         * @param socket öffentlicher Socket
         */
        public StunServer(PacketSocket socket) {
            this.socket = Objects.requireNonNull(socket, "socket");
        }

        /**
         * Beantwortet alle anliegenden Anfragen.
         *
         * @return Zahl beantworteter Anfragen
         */
        public int pump() {
            int n = 0;
            PacketSocket.Datagram d;
            while ((d = socket.receive()) != null) {
                byte[] data = d.data();
                if (data.length == STUN_HEADER && ByteBuffer.wrap(data).getShort() == STUN_BINDING_REQUEST
                        && ByteBuffer.wrap(data, 4, 4).getInt() == STUN_MAGIC) {
                    byte[] txid = Arrays.copyOfRange(data, 8, STUN_HEADER);
                    byte[] resp = stunResponse(txid, d.source());
                    socket.sendTo(d.source(), resp, resp.length);
                    n++;
                    answered++;
                }
            }
            return n;
        }

        /**
         * Zahl beantworteter Anfragen insgesamt.
         *
         * @return Anzahl
         */
        public long answered() {
            return answered;
        }
    }

    /**
     * Koordinationsserver (Lobby-Seite): nimmt Anmeldungen mit dem per STUN ermittelten Endpunkt entgegen und
     * stößt bei einer Verbindungsanfrage das gleichzeitige Punching beider Seiten an.
     */
    public static final class Coordinator {
        private final PacketSocket socket;
        private final Map<Integer, InetSocketAddress> reported = new HashMap<>();
        private final Map<Integer, InetSocketAddress> control = new HashMap<>();
        private long pairsStarted;

        /**
         * Erzeugt den Koordinator.
         *
         * @param socket öffentlicher Socket
         */
        public Coordinator(PacketSocket socket) {
            this.socket = Objects.requireNonNull(socket, "socket");
        }

        /**
         * Verarbeitet alle anliegenden Pakete.
         */
        public void pump() {
            PacketSocket.Datagram d;
            while ((d = socket.receive()) != null) {
                ByteBuffer bb = ByteBuffer.wrap(d.data());
                if (bb.remaining() < 1) {
                    continue;
                }
                int type = bb.get() & 0xFF;
                if (type == REGISTER && bb.remaining() >= 10) {
                    int id = bb.getInt();
                    reported.put(id, readEndpoint(bb));
                    control.put(id, d.source());
                    socket.sendTo(d.source(), new byte[] {(byte) REGISTER_ACK}, 1);
                } else if (type == CONNECT_REQUEST && bb.remaining() >= 8) {
                    int from = bb.getInt();
                    int to = bb.getInt();
                    if (reported.containsKey(from) && reported.containsKey(to) && from != to) {
                        int token = 31 * Math.min(from, to) + Math.max(from, to) | 1;
                        send(control.get(from), token, to, reported.get(to));
                        send(control.get(to), token, from, reported.get(from));
                        pairsStarted++;
                    }
                }
            }
        }

        private void send(InetSocketAddress to, int token, int peer, InetSocketAddress peerEndpoint) {
            ByteBuffer bb = ByteBuffer.allocate(15).put((byte) PUNCH_START).putInt(token).putInt(peer);
            writeEndpoint(bb, peerEndpoint);
            socket.sendTo(to, bb.array(), bb.position());
        }

        /**
         * Zahl gestarteter Verbindungsvermittlungen.
         *
         * @return Anzahl
         */
        public long pairsStarted() {
            return pairsStarted;
        }
    }
}
