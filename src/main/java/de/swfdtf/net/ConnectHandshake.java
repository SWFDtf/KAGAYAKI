package de.swfdtf.net;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Drei-Wege-Verbindungs-Handshake mit zustandslosem Server-Challenge-Token ({@code #5028}).
 *
 * <p>Ablauf: {@code REQUEST} (Client, auf {@link #MIN_REQUEST_BYTES} aufgefüllt) → {@code CHALLENGE} (Server,
 * 29 Byte, enthält ein HMAC-Token über Absenderadresse, Client-Salt, Client-Schlüssel und Zeitfenster) →
 * {@code RESPONSE} (Client, wieder aufgefüllt, echot das Token) → {@code ACCEPT} (Server, enthält den
 * X25519-Schlüssel des Servers). Der Server hält vor dem gültigen Token keinen Zustand. Gegen IP-Spoofing und
 * Amplification gilt: Anfragen unter {@link #MIN_REQUEST_BYTES} werden ignoriert, und keine Antwort ist je größer
 * als das auslösende Datagramm (harte Schranke in {@link Server#onDatagram}). Eine Protokollversions-Abweichung wird
 * mit einem 3-Byte-{@code DENIED} beantwortet. Nach dem Handshake besitzen beide Seiten ein {@link PacketCrypto}.
 * Adressen sind opake Zeichenketten (z. B. {@code "10.0.0.1:4000"}). Nicht thread-sicher.</p>
 */
public final class ConnectHandshake {

    /** Aktuelle Protokollversion. */
    public static final int PROTOCOL_VERSION = 1;
    /** Mindestgröße von REQUEST und RESPONSE (Auffüllung gegen Amplification). */
    public static final int MIN_REQUEST_BYTES = 1200;

    private static final int TYPE_REQUEST = 1;
    private static final int TYPE_CHALLENGE = 2;
    private static final int TYPE_RESPONSE = 3;
    private static final int TYPE_ACCEPT = 4;
    private static final int TYPE_DENIED = 5;
    private static final int TOKEN_BYTES = 16;
    private static final int KEY = PacketCrypto.KEY_BYTES;

    private ConnectHandshake() {
    }

    private static byte[] token(byte[] master, long epoch, String address, long salt, byte[] clientPub) {
        try {
            byte[] epochKey = PacketCrypto.hmac(master, ByteBuffer.allocate(8).putLong(epoch).array());
            byte[] addr = address.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            ByteBuffer b = ByteBuffer.allocate(addr.length + 8 + KEY);
            b.put(addr).putLong(salt).put(clientPub);
            return Arrays.copyOf(PacketCrypto.hmac(epochKey, b.array()), TOKEN_BYTES);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 nicht verfügbar", e);
        }
    }

    /** Server-seitige Verbindung nach erfolgreichem Handshake. */
    public static final class Session {
        private final long connectionId;
        private final long clientSalt;
        private final PacketCrypto crypto;
        private final byte[] accept;

        private Session(long connectionId, long clientSalt, PacketCrypto crypto, byte[] accept) {
            this.connectionId = connectionId;
            this.clientSalt = clientSalt;
            this.crypto = crypto;
            this.accept = accept;
        }

        /**
         * Verbindungskennung.
         *
         * @return zufällige 64-Bit-ID
         */
        public long connectionId() {
            return connectionId;
        }

        /**
         * Kryptokontext der Verbindung.
         *
         * @return Kontext (Server sendet mit Server→Client-Schlüssel)
         */
        public PacketCrypto crypto() {
            return crypto;
        }
    }

    /** Server-Zustandsautomat. */
    public static final class Server {
        private final int version;
        private final int maxConnections;
        private final long windowMillis;
        private final SecureRandom random;
        private final byte[] master;
        private final PacketCrypto.KeyExchange keyExchange;
        private final Map<String, Session> sessions = new LinkedHashMap<>();
        private long bytesIn;
        private long bytesOut;
        private long challengesSent;
        private long accepted;
        private long denied;
        private long dropped;

        /**
         * Erzeugt einen Server.
         *
         * @param version        akzeptierte Protokollversion
         * @param maxConnections maximale Zahl gleichzeitiger Sitzungen
         * @param windowMillis   Gültigkeitsfenster der Challenge-Token (ein Token gilt im aktuellen und im
         *                       vorherigen Fenster)
         * @param random         Zufallsquelle (Geheimnis, Schlüssel, Verbindungs-IDs)
         */
        public Server(int version, int maxConnections, long windowMillis, SecureRandom random) {
            this.version = version;
            this.maxConnections = maxConnections;
            this.windowMillis = windowMillis;
            this.random = Objects.requireNonNull(random, "random must not be null");
            this.master = new byte[KEY];
            random.nextBytes(master);
            this.keyExchange = PacketCrypto.KeyExchange.generate();
        }

        /**
         * Verarbeitet ein eingehendes Datagramm.
         *
         * @param from      Absenderadresse
         * @param data      Datagramm
         * @param length    Länge in Bytes
         * @param nowMillis aktuelle Zeit in Millisekunden
         * @return Antwort (nie länger als {@code length}) oder {@code null}, wenn keine Antwort erfolgt
         */
        public byte[] onDatagram(String from, byte[] data, int length, long nowMillis) {
            bytesIn += length;
            byte[] reply = handle(from, data, length, nowMillis);
            if (reply == null || reply.length > length) {
                if (reply == null) {
                    dropped++;
                }
                return null;
            }
            bytesOut += reply.length;
            return reply;
        }

        private byte[] handle(String from, byte[] data, int length, long nowMillis) {
            if (length < MIN_REQUEST_BYTES || (data[0] != TYPE_REQUEST && data[0] != TYPE_RESPONSE)) {
                return null;
            }
            ByteBuffer in = ByteBuffer.wrap(data, 0, length);
            int type = in.get();
            int clientVersion = in.getShort() & 0xFFFF;
            long salt = in.getLong();
            if (clientVersion != version) {
                denied++;
                return ByteBuffer.allocate(3).put((byte) TYPE_DENIED).putShort((short) version).array();
            }
            long epoch = Math.floorDiv(nowMillis, windowMillis);
            if (type == TYPE_REQUEST) {
                byte[] clientPub = new byte[KEY];
                in.get(clientPub);
                challengesSent++;
                return ByteBuffer.allocate(1 + 8 + 4 + TOKEN_BYTES).put((byte) TYPE_CHALLENGE).putLong(salt)
                        .putInt((int) epoch).put(token(master, epoch, from, salt, clientPub)).array();
            }
            long tokenEpoch = Integer.toUnsignedLong(in.getInt());
            byte[] presented = new byte[TOKEN_BYTES];
            in.get(presented);
            byte[] clientPub = new byte[KEY];
            in.get(clientPub);
            long claimed = (epoch & ~0xFFFFFFFFL) | tokenEpoch;
            if (claimed > epoch || epoch - claimed > 1
                    || !MessageDigest.isEqual(presented, token(master, claimed, from, salt, clientPub))) {
                return null;
            }
            Session existing = sessions.get(from);
            if (existing != null && existing.clientSalt == salt) {
                return existing.accept;
            }
            if (existing == null && sessions.size() >= maxConnections) {
                return null;
            }
            PacketCrypto crypto;
            try {
                crypto = keyExchange.deriveServer(clientPub);
            } catch (IllegalArgumentException e) {
                return null;
            }
            long id = random.nextLong();
            byte[] accept = ByteBuffer.allocate(1 + 8 + 8 + KEY).put((byte) TYPE_ACCEPT).putLong(salt).putLong(id)
                    .put(keyExchange.publicKey()).array();
            sessions.put(from, new Session(id, salt, crypto, accept));
            accepted++;
            return accept;
        }

        /**
         * Sitzung zu einer Adresse.
         *
         * @param from Adresse
         * @return Sitzung oder {@code null}
         */
        public Session session(String from) {
            return sessions.get(from);
        }

        /**
         * Entfernt die Sitzung einer Adresse (Verbindungsende).
         *
         * @param from Adresse
         */
        public void remove(String from) {
            sessions.remove(from);
        }

        /**
         * Gesamtzahl empfangener Bytes.
         *
         * @return Bytes
         */
        public long bytesReceived() {
            return bytesIn;
        }

        /**
         * Gesamtzahl gesendeter Bytes.
         *
         * @return Bytes
         */
        public long bytesSent() {
            return bytesOut;
        }

        /**
         * Gesendete Challenges.
         *
         * @return Anzahl
         */
        public long challengesSent() {
            return challengesSent;
        }

        /**
         * Aufgebaute Sitzungen.
         *
         * @return Anzahl
         */
        public long acceptedConnections() {
            return accepted;
        }

        /**
         * Wegen Versionskonflikt abgelehnte Anfragen.
         *
         * @return Anzahl
         */
        public long deniedVersion() {
            return denied;
        }

        /**
         * Unbeantwortet verworfene Datagramme.
         *
         * @return Anzahl
         */
        public long droppedDatagrams() {
            return dropped;
        }
    }

    /** Client-Zustandsautomat. */
    public static final class Client {
        private final int version;
        private final long salt;
        private final PacketCrypto.KeyExchange keyExchange = PacketCrypto.KeyExchange.generate();
        private PacketCrypto crypto;
        private boolean denied;
        private int serverVersion;

        /**
         * Erzeugt einen Client.
         *
         * @param version Protokollversion
         * @param random  Zufallsquelle für das Salz
         */
        public Client(int version, SecureRandom random) {
            this.version = version;
            this.salt = random.nextLong();
        }

        private byte[] padded(int type, java.util.function.Consumer<ByteBuffer> body) {
            ByteBuffer b = ByteBuffer.allocate(MIN_REQUEST_BYTES);
            b.put((byte) type).putShort((short) version).putLong(salt);
            body.accept(b);
            return b.array();
        }

        /**
         * Erste Nachricht des Handshakes.
         *
         * @return aufgefülltes REQUEST-Datagramm
         */
        public byte[] connectRequest() {
            return padded(TYPE_REQUEST, b -> b.put(keyExchange.publicKey()));
        }

        /**
         * Verarbeitet eine Server-Nachricht.
         *
         * @param data   Datagramm
         * @param length Länge
         * @return nächstes zu sendendes Datagramm oder {@code null}
         */
        public byte[] onDatagram(byte[] data, int length) {
            if (length < 1) {
                return null;
            }
            ByteBuffer in = ByteBuffer.wrap(data, 0, length);
            int type = in.get();
            if (type == TYPE_DENIED && length >= 3) {
                denied = true;
                serverVersion = in.getShort() & 0xFFFF;
                return null;
            }
            if (type == TYPE_CHALLENGE && length == 1 + 8 + 4 + TOKEN_BYTES && in.getLong() == salt) {
                int epoch = in.getInt();
                byte[] tok = new byte[TOKEN_BYTES];
                in.get(tok);
                return padded(TYPE_RESPONSE, b -> b.putInt(epoch).put(tok).put(keyExchange.publicKey()));
            }
            if (type == TYPE_ACCEPT && length == 1 + 8 + 8 + KEY && in.getLong() == salt && crypto == null) {
                in.getLong();
                byte[] serverPub = new byte[KEY];
                in.get(serverPub);
                try {
                    crypto = keyExchange.deriveClient(serverPub);
                } catch (IllegalArgumentException e) {
                    denied = true;
                }
            }
            return null;
        }

        /**
         * Gibt an, ob der Handshake abgeschlossen ist.
         *
         * @return {@code true} nach gültigem ACCEPT
         */
        public boolean isConnected() {
            return crypto != null;
        }

        /**
         * Gibt an, ob der Server die Verbindung abgelehnt hat.
         *
         * @return {@code true} bei DENIED (Versionskonflikt)
         */
        public boolean isDenied() {
            return denied;
        }

        /**
         * Vom Server genannte Protokollversion bei DENIED.
         *
         * @return Version oder 0
         */
        public int serverVersion() {
            return serverVersion;
        }

        /**
         * Kryptokontext der Verbindung.
         *
         * @return Kontext oder {@code null} vor Abschluss
         */
        public PacketCrypto crypto() {
            return crypto;
        }
    }
}
