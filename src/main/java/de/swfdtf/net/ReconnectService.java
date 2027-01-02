package de.swfdtf.net;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Wiederverbindung mit Sitzungs-Token und Zustandsnachholung ({@code #5072}): stellt verbundenen Clients ein
 * kryptografisch zufälliges Sitzungs-Token aus, hält während einer Trennung den letzten autoritativen Vollsnapshot
 * sowie alle nachfolgenden Ereignisse bereit und liefert bei Wiederverbindung ein kompaktes {@link SyncBundle},
 * mit dem sich der Client rasch vollständig synchronisiert.
 *
 * <p>{@link SyncBundle#encode()} und {@link SyncBundle#decode(byte[])} erlauben die direkte Übertragung über
 * {@link MessageFragmenter} und beliebige {@link DatagramLink}-Verbindungen. Nicht thread-sicher.</p>
 */
public final class ReconnectService {

    /** Binärmagie für serialisierte {@link SyncBundle}-Pakete ({@code "KRSB"}). */
    public static final int BUNDLE_MAGIC = 0x4B525342;

    /**
     * Konfiguration des Wiederverbindungsdienstes.
     *
     * @param sessionGraceMillis Zeitfenster nach Trennung, in dem das Token gültig bleibt (Standard 60 s)
     * @param maxBufferedEvents  maximale Anzahl gepufferter Ereignisse zur Nachholung ({@code >= 1})
     */
    public record Config(long sessionGraceMillis, int maxBufferedEvents) {

        /**
         * Validiert die Konfigurationswerte.
         *
         * @throws IllegalArgumentException bei nicht positiven Werten
         */
        public Config {
            if (sessionGraceMillis < 1L || maxBufferedEvents < 1) {
                throw new IllegalArgumentException("sessionGraceMillis und maxBufferedEvents müssen positiv sein");
            }
        }

        /**
         * Standardkonfiguration: 60 s Wiederverbindungsfenster, 10 000 gepufferte Ereignisse.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(60_000L, 10_000);
        }
    }

    /**
     * Ausgestelltes Sitzungs-Token eines Clients.
     *
     * @param clientId       Client-ID
     * @param token          128-Bit-Hex-Token
     * @param issuedAtMillis Ausstellungszeitpunkt in ms
     */
    public record SessionToken(int clientId, String token, long issuedAtMillis) {
    }

    /**
     * Autoritative Spielereignis-Nachricht mit streng monotoner Sequenznummer.
     *
     * @param sequence fortlaufende Ereignis-Sequenznummer ({@code >= 1})
     * @param tick     zugehöriger Simulations-Tick
     * @param payload  Nutzdaten des Ereignisses
     */
    public record GameEvent(long sequence, long tick, byte[] payload) {

        /**
         * Erstellt eine defensive Kopie der Nutzdaten.
         */
        public GameEvent {
            Objects.requireNonNull(payload, "payload");
            payload = payload.clone();
        }
    }

    /**
     * Nachholpaket aus vollständigem Server-Snapshot und allen danach aufgetretenen Ereignissen.
     *
     * @param snapshotTick          Tick des Vollsnapshots
     * @param snapshotEventSequence höchste im Vollsnapshot enthaltene Ereignis-Sequenznummer
     * @param fullSnapshot          serialisierter Vollsnapshot
     * @param missedEvents          chronologische Liste aller Ereignisse nach dem Vollsnapshot
     */
    public record SyncBundle(
            long snapshotTick,
            long snapshotEventSequence,
            byte[] fullSnapshot,
            List<GameEvent> missedEvents) {

        /**
         * Erstellt defensive Kopien von Snapshot-Bytes und Ereignisliste.
         */
        public SyncBundle {
            Objects.requireNonNull(fullSnapshot, "fullSnapshot");
            Objects.requireNonNull(missedEvents, "missedEvents");
            fullSnapshot = fullSnapshot.clone();
            missedEvents = List.copyOf(missedEvents);
        }

        /**
         * Kodiert das Nachholpaket in ein kompaktes Binärformat zur Übertragung über {@link MessageFragmenter}.
         *
         * @return Binärdaten
         */
        public byte[] encode() {
            int size = 4 + 8 + 8 + 4 + fullSnapshot.length + 4;
            for (GameEvent ev : missedEvents) {
                size += 8 + 8 + 4 + ev.payload().length;
            }
            byte[] out = new byte[size];
            ByteBuffer buf = ByteBuffer.wrap(out).order(ByteOrder.BIG_ENDIAN);
            buf.putInt(BUNDLE_MAGIC);
            buf.putLong(snapshotTick);
            buf.putLong(snapshotEventSequence);
            buf.putInt(fullSnapshot.length);
            buf.put(fullSnapshot);
            buf.putInt(missedEvents.size());
            for (GameEvent ev : missedEvents) {
                buf.putLong(ev.sequence());
                buf.putLong(ev.tick());
                buf.putInt(ev.payload().length);
                buf.put(ev.payload());
            }
            return out;
        }

        /**
         * Dekodiert ein mit {@link #encode()} erzeugtes Nachholpaket.
         *
         * @param data Binärdaten
         * @return rekonstruiertes {@link SyncBundle}
         * @throws IllegalArgumentException bei ungültiger Magie oder beschädigten Längen
         */
        public static SyncBundle decode(byte[] data) {
            Objects.requireNonNull(data, "data");
            if (data.length < 28) {
                throw new IllegalArgumentException("SyncBundle zu kurz: " + data.length);
            }
            ByteBuffer in = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN);
            int magic = in.getInt();
            if (magic != BUNDLE_MAGIC) {
                throw new IllegalArgumentException("Ungültige SyncBundle-Magie: " + magic);
            }
            long snapTick = in.getLong();
            long snapSeq = in.getLong();
            int snapLen = in.getInt();
            if (snapLen < 0 || snapLen > in.remaining() - 4) {
                throw new IllegalArgumentException("Ungültige Snapshot-Länge: " + snapLen);
            }
            byte[] snap = new byte[snapLen];
            in.get(snap);
            int eventCount = in.getInt();
            if (eventCount < 0) {
                throw new IllegalArgumentException("Ungültige Ereignisanzahl: " + eventCount);
            }
            List<GameEvent> events = new ArrayList<>(eventCount);
            for (int i = 0; i < eventCount; i++) {
                if (in.remaining() < 20) {
                    throw new IllegalArgumentException("Unvollständiges Ereignis im SyncBundle");
                }
                long seq = in.getLong();
                long tick = in.getLong();
                int len = in.getInt();
                if (len < 0 || len > in.remaining()) {
                    throw new IllegalArgumentException("Ungültige Ereignis-Nutzlastlänge: " + len);
                }
                byte[] payload = new byte[len];
                in.get(payload);
                events.add(new GameEvent(seq, tick, payload));
            }
            return new SyncBundle(snapTick, snapSeq, snap, events);
        }
    }

    /**
     * Ergebnisstatus eines Wiederverbindungsversuchs.
     */
    public enum ReconnectStatus {
        /** Token gültig innerhalb des Fensters; {@link SyncBundle} bereitgestellt. */
        ACCEPTED,
        /** Unbekannter Client oder ungültiges Sitzungs-Token. */
        INVALID_TOKEN,
        /** Wiederverbindungsfenster abgelaufen. */
        SESSION_EXPIRED,
        /** Noch kein Vollsnapshot auf dem Server vorhanden. */
        NO_SNAPSHOT
    }

    /**
     * Rückgabewert einer Wiederverbindungsanfrage.
     *
     * @param status Ergebnisstatus
     * @param bundle Nachholpaket oder {@code null} bei Ablehnung
     */
    public record ReconnectResult(ReconnectStatus status, SyncBundle bundle) {
    }

    private static final class ClientSession {
        final String token;
        boolean disconnected;
        long disconnectedAtMillis;
        long lastEventSequence;

        ClientSession(String token) {
            this.token = token;
        }
    }

    private final Config config;
    private final SecureRandom random;
    private final Map<Integer, ClientSession> sessions = new HashMap<>();
    private final Deque<GameEvent> eventBuffer = new ArrayDeque<>();
    private long nextEventSequence = 1L;
    private long latestSnapshotTick = -1L;
    private long latestSnapshotEventSeq;
    private byte[] latestSnapshot;

    /**
     * Erzeugt einen Wiederverbindungsdienst mit Standardkonfiguration.
     */
    public ReconnectService() {
        this(Config.defaults(), new SecureRandom());
    }

    /**
     * Erzeugt einen Wiederverbindungsdienst mit eigener Konfiguration und Zufallsquelle.
     *
     * @param config Konfiguration
     * @param random Zufallsquelle für Sitzungs-Tokens
     */
    public ReconnectService(Config config, SecureRandom random) {
        this.config = Objects.requireNonNull(config, "config");
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Registriert einen verbundenen Client und stellt ein neues 128-Bit-Sitzungs-Token aus.
     *
     * @param clientId  Client-ID
     * @param nowMillis aktueller Zeitpunkt in ms
     * @return ausgestelltes {@link SessionToken}
     */
    public SessionToken registerClient(int clientId, long nowMillis) {
        byte[] raw = new byte[16];
        random.nextBytes(raw);
        String token = HexFormat.of().formatHex(raw);
        sessions.put(clientId, new ClientSession(token));
        return new SessionToken(clientId, token, nowMillis);
    }

    /**
     * Markiert einen Client als getrennt und merkt sich Trennzeitpunkt sowie letzte bestätigte Ereignis-Sequenz.
     *
     * @param clientId          Client-ID
     * @param lastEventSequence letzte vom Client verarbeitete Ereignis-Sequenznummer
     * @param nowMillis         Zeitpunkt der Trennung in ms
     */
    public void markDisconnected(int clientId, long lastEventSequence, long nowMillis) {
        ClientSession session = sessions.get(clientId);
        if (session == null) {
            throw new IllegalArgumentException("Unbekannter Client: " + clientId);
        }
        session.disconnected = true;
        session.disconnectedAtMillis = nowMillis;
        session.lastEventSequence = lastEventSequence;
    }

    /**
     * Zeichnet ein autoritatives Server-Ereignis auf und vergibt eine fortlaufende Sequenznummer.
     *
     * @param tick    Simulations-Tick
     * @param payload Ereignis-Nutzdaten
     * @return vergebene Sequenznummer
     */
    public long recordEvent(long tick, byte[] payload) {
        long seq = nextEventSequence++;
        eventBuffer.addLast(new GameEvent(seq, tick, payload));
        while (eventBuffer.size() > config.maxBufferedEvents()) {
            eventBuffer.removeFirst();
        }
        return seq;
    }

    /**
     * Hinterlegt einen aktuellen vollständigen Server-Snapshot samt zugehöriger Ereignis-Sequenznummer.
     *
     * @param tick               Simulations-Tick des Snapshots
     * @param snapshotBytes      serialisierter Vollsnapshot
     * @param upToEventSequence  höchste im Vollsnapshot bereits enthaltene Ereignis-Sequenznummer
     */
    public void recordFullSnapshot(long tick, byte[] snapshotBytes, long upToEventSequence) {
        Objects.requireNonNull(snapshotBytes, "snapshotBytes");
        this.latestSnapshotTick = tick;
        this.latestSnapshot = snapshotBytes.clone();
        this.latestSnapshotEventSeq = upToEventSequence;
    }

    /**
     * Prüft ein Wiederverbindungs-Token und erstellt bei Erfolg das vollständige {@link SyncBundle} aus Vollsnapshot
     * plus allen seit dem Snapshot angefallenen Ereignissen.
     *
     * @param clientId  Client-ID
     * @param token     vorgelegtes Sitzungs-Token
     * @param nowMillis aktueller Zeitpunkt in ms
     * @return Wiederverbindungsergebnis
     */
    public ReconnectResult reconnect(int clientId, String token, long nowMillis) {
        ClientSession session = sessions.get(clientId);
        if (session == null || token == null || !constantTimeEquals(session.token, token)) {
            return new ReconnectResult(ReconnectStatus.INVALID_TOKEN, null);
        }
        if (session.disconnected && nowMillis - session.disconnectedAtMillis > config.sessionGraceMillis()) {
            sessions.remove(clientId);
            return new ReconnectResult(ReconnectStatus.SESSION_EXPIRED, null);
        }
        if (latestSnapshot == null) {
            return new ReconnectResult(ReconnectStatus.NO_SNAPSHOT, null);
        }

        long afterSeq = Math.max(latestSnapshotEventSeq, session.lastEventSequence);
        List<GameEvent> missed = new ArrayList<>();
        for (GameEvent ev : eventBuffer) {
            if (ev.sequence() > afterSeq) {
                missed.add(ev);
            }
        }
        session.disconnected = false;
        SyncBundle bundle = new SyncBundle(latestSnapshotTick, latestSnapshotEventSeq, latestSnapshot, missed);
        return new ReconnectResult(ReconnectStatus.ACCEPTED, bundle);
    }

    /**
     * Aktuelle Anzahl gepufferter Ereignisse.
     *
     * @return Ereigniszahl
     */
    public int bufferedEventCount() {
        return eventBuffer.size();
    }

    /**
     * Aktive Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8));
    }
}
