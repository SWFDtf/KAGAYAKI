package de.swfdtf.net;

import java.nio.ByteBuffer;
import java.util.Objects;

/**
 * Verbindungs-Lebenszyklus ({@code #5047}): Zustandsmaschine {@link State#CONNECTING} → {@link State#CONNECTED} →
 * {@link State#DISCONNECTING} → {@link State#DISCONNECTED} mit Keepalives, Timeout-Erkennung, sauberem Trennen mit
 * Grund-Codes ({@link Reason}) und Reconnect-Fenster.
 *
 * <p>Eigenes kleines Protokoll über einen {@link DatagramLink} (Paket = {@code u8 Typ · u32 Sitzungs-ID · Nutzlast}):
 * {@code HELLO}/{@code HELLO_ACK} (Verbindungsaufbau), {@code KEEPALIVE}, {@code DISCONNECT} (mit {@code u8} Grund)
 * und {@code DISCONNECT_ACK}. Pakete mit fremder Sitzungs-ID werden verworfen. Jedes gültige Paket zählt als
 * Lebenszeichen; wer ohnehin Nutzdaten über einen anderen Pfad empfängt, meldet das mit
 * {@link #notifyActivity(long)}. Bleibt in {@code CONNECTED} länger als {@link Config#timeoutMillis()} jedes
 * Lebenszeichen
 * aus (Kabel gezogen), wechselt die Maschine nach {@code DISCONNECTED} mit Grund {@link Reason#TIMEOUT}.</p>
 *
 * <p><b>Reconnect-Fenster:</b> Nach einem {@code TIMEOUT} bleibt die Sitzung {@link Config#reconnectWindowMillis()}
 * lang wiederaufnehmbar: {@link #reconnect(long)} startet den Aufbau mit derselben Sitzungs-ID neu; die Gegenstelle
 * nimmt ein {@code HELLO} derselben Sitzung innerhalb des Fensters (auch aus {@code DISCONNECTED}) an. Danach ist die
 * Sitzung abgelaufen. Zeit ist die vom Aufrufer übergebene (virtuelle) Millisekundenzeit; nicht thread-sicher.</p>
 */
public final class ConnectionLifecycle {

    private static final int HELLO = 0xF8;
    private static final int HELLO_ACK = 0xF9;
    private static final int KEEPALIVE = 0xFA;
    private static final int DISCONNECT = 0xFB;
    private static final int DISCONNECT_ACK = 0xFC;
    private static final int PACKET_BYTES = 5;

    /** Zustand der Verbindung. */
    public enum State {
        /** Aufbau läuft (HELLO wird gesendet oder erwartet). */
        CONNECTING,
        /** Verbunden, Keepalives laufen. */
        CONNECTED,
        /** Lokales Trennen läuft, wartet auf die Bestätigung der Gegenstelle. */
        DISCONNECTING,
        /** Getrennt (siehe {@link ConnectionLifecycle#reason()}). */
        DISCONNECTED
    }

    /** Grund eines Verbindungsendes; {@link #code()} wird beim Trennen übertragen. */
    public enum Reason {
        /** Noch kein Ende. */
        NONE(0),
        /** Reguläres Trennen auf Wunsch einer Seite. */
        NORMAL(1),
        /** Keine Lebenszeichen innerhalb des Timeouts. */
        TIMEOUT(2),
        /** Verbindungsaufbau blieb unbeantwortet. */
        CONNECT_TIMEOUT(3),
        /** Von der Gegenstelle ausgeschlossen. */
        KICKED(4),
        /** Protokoll- oder Anwendungsfehler. */
        ERROR(5),
        /** Gegenstelle fährt herunter. */
        SHUTDOWN(6);

        private final int code;

        Reason(int code) {
            this.code = code;
        }

        /**
         * Numerischer Code auf der Leitung.
         *
         * @return Code
         */
        public int code() {
            return code;
        }

        /**
         * Sucht den Grund zu einem Code.
         *
         * @param code Code
         * @return Grund; {@link #ERROR} bei unbekanntem Code
         */
        public static Reason fromCode(int code) {
            for (Reason r : values()) {
                if (r.code == code) {
                    return r;
                }
            }
            return ERROR;
        }
    }

    /** Empfänger von Zustandswechseln. */
    @FunctionalInterface
    public interface Listener {
        /**
         * Wird bei jedem Zustandswechsel gerufen.
         *
         * @param from   alter Zustand
         * @param to     neuer Zustand
         * @param reason Grund (bei {@code DISCONNECTED}, sonst {@link Reason#NONE})
         */
        void onStateChanged(State from, State to, Reason reason);
    }

    /**
     * Zeitkonfiguration.
     *
     * @param helloIntervalMillis      Wiederholabstand von HELLO beim Aufbau
     * @param connectTimeoutMillis     Abbruch des Aufbaus ohne Antwort (aktive Seite)
     * @param keepaliveIntervalMillis  maximale Sendepause, bevor ein Keepalive gesendet wird
     * @param timeoutMillis            Zeit ohne Lebenszeichen bis {@link Reason#TIMEOUT}
     * @param disconnectRetryMillis    Wiederholabstand von DISCONNECT
     * @param disconnectTimeoutMillis  Wartezeit auf DISCONNECT_ACK, danach gilt die Trennung als vollzogen
     * @param reconnectWindowMillis    Dauer der Wiederaufnahme-Möglichkeit nach {@link Reason#TIMEOUT}
     */
    public record Config(long helloIntervalMillis, long connectTimeoutMillis, long keepaliveIntervalMillis,
                         long timeoutMillis, long disconnectRetryMillis, long disconnectTimeoutMillis,
                         long reconnectWindowMillis) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei nicht positiven Zeiten oder Keepalive-Intervall ≥ Timeout
         */
        public Config {
            if (helloIntervalMillis <= 0 || connectTimeoutMillis <= 0 || keepaliveIntervalMillis <= 0
                    || timeoutMillis <= keepaliveIntervalMillis || disconnectRetryMillis <= 0
                    || disconnectTimeoutMillis <= 0 || reconnectWindowMillis < 0) {
                throw new IllegalArgumentException("Ungültige Lebenszyklus-Konfiguration");
            }
        }

        /**
         * Standard: HELLO alle 250 ms, Aufbau-Timeout 5 s, Keepalive nach 1 s, Timeout 5 s, DISCONNECT alle
         * 100 ms für höchstens 1 s, Reconnect-Fenster 30 s.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(250, 5_000, 1_000, 5_000, 100, 1_000, 30_000);
        }
    }

    private final DatagramLink link;
    private final int sessionId;
    private final Config config;
    private final Listener listener;
    private final byte[] in = new byte[64];
    private final byte[] out = new byte[PACKET_BYTES + 1];
    private State state = State.DISCONNECTED;
    private Reason reason = Reason.NONE;
    private boolean remoteInitiated;
    private boolean passive;
    private long stateSinceMillis;
    private long lastReceiveMillis;
    private long lastSendMillis;
    private long lastHelloMillis;
    private long lastDisconnectMillis;
    private Reason pendingReason = Reason.NORMAL;
    private long keepalivesSent;
    private long keepalivesReceived;
    private long reconnects;

    /**
     * Erzeugt eine Maschine im Zustand {@link State#DISCONNECTED}.
     *
     * @param link      Link zur Gegenstelle (gehört der Maschine; sie liest ihn in {@link #update(long)})
     * @param sessionId gemeinsame Sitzungs-ID beider Seiten (z. B. aus dem Handshake)
     * @param config    Zeitkonfiguration
     * @param listener  Empfänger der Zustandswechsel oder {@code null}
     */
    public ConnectionLifecycle(DatagramLink link, int sessionId, Config config, Listener listener) {
        this.link = Objects.requireNonNull(link, "link");
        this.sessionId = sessionId;
        this.config = Objects.requireNonNull(config, "config");
        this.listener = listener;
    }

    /**
     * Startet den Verbindungsaufbau aktiv (HELLO wird gesendet, Abbruch nach dem Aufbau-Timeout).
     *
     * @param nowMillis aktuelle Zeit
     */
    public void connect(long nowMillis) {
        passive = false;
        begin(nowMillis);
    }

    /**
     * Wartet passiv auf das HELLO der Gegenstelle (kein Aufbau-Timeout).
     *
     * @param nowMillis aktuelle Zeit
     */
    public void listen(long nowMillis) {
        passive = true;
        begin(nowMillis);
    }

    private void begin(long now) {
        if (state != State.DISCONNECTED) {
            throw new IllegalStateException("Verbindung ist nicht getrennt: " + state);
        }
        lastReceiveMillis = now;
        lastHelloMillis = Long.MIN_VALUE / 2;
        transition(State.CONNECTING, Reason.NONE, now);
    }

    /**
     * Prüft, ob die Sitzung nach einem {@link Reason#TIMEOUT} noch wiederaufnehmbar ist.
     *
     * @param nowMillis aktuelle Zeit
     * @return {@code true} innerhalb des Reconnect-Fensters
     */
    public boolean canReconnect(long nowMillis) {
        return state == State.DISCONNECTED && reason == Reason.TIMEOUT
                && nowMillis - stateSinceMillis <= config.reconnectWindowMillis();
    }

    /**
     * Nimmt die Sitzung nach einem Timeout innerhalb des Reconnect-Fensters wieder auf (aktiver Aufbau mit
     * derselben Sitzungs-ID).
     *
     * @param nowMillis aktuelle Zeit
     * @return {@code true}, wenn der Aufbau gestartet wurde; {@code false} bei abgelaufenem Fenster
     */
    public boolean reconnect(long nowMillis) {
        if (!canReconnect(nowMillis)) {
            return false;
        }
        reconnects++;
        connect(nowMillis);
        return true;
    }

    /**
     * Trennt sauber: sendet DISCONNECT mit Grund und wartet auf die Bestätigung.
     *
     * @param why       Grund (nicht {@link Reason#NONE} und nicht {@link Reason#TIMEOUT})
     * @param nowMillis aktuelle Zeit
     */
    public void disconnect(Reason why, long nowMillis) {
        Objects.requireNonNull(why, "why");
        if (why == Reason.NONE || why == Reason.TIMEOUT || why == Reason.CONNECT_TIMEOUT) {
            throw new IllegalArgumentException("Grund nicht übertragbar: " + why);
        }
        if (state == State.DISCONNECTED || state == State.DISCONNECTING) {
            return;
        }
        pendingReason = why;
        lastDisconnectMillis = Long.MIN_VALUE / 2;
        transition(State.DISCONNECTING, Reason.NONE, nowMillis);
        update(nowMillis);
    }

    /**
     * Meldet ein Lebenszeichen der Gegenstelle, das nicht über diesen Link kam.
     *
     * @param nowMillis aktuelle Zeit
     */
    public void notifyActivity(long nowMillis) {
        lastReceiveMillis = Math.max(lastReceiveMillis, nowMillis);
    }

    /**
     * Verarbeitet eingehende Pakete und Zeitgeber (Keepalive, Timeouts, Wiederholungen).
     *
     * @param nowMillis aktuelle Zeit
     */
    public void update(long nowMillis) {
        int len;
        while ((len = link.receive(in, nowMillis)) >= 0) {
            handle(len, nowMillis);
        }
        switch (state) {
            case CONNECTING -> {
                if (!passive && nowMillis - stateSinceMillis >= config.connectTimeoutMillis()) {
                    transition(State.DISCONNECTED, Reason.CONNECT_TIMEOUT, nowMillis);
                } else if (!passive && nowMillis - lastHelloMillis >= config.helloIntervalMillis()) {
                    lastHelloMillis = nowMillis;
                    send(HELLO, -1, nowMillis);
                }
            }
            case CONNECTED -> {
                if (nowMillis - lastReceiveMillis >= config.timeoutMillis()) {
                    transition(State.DISCONNECTED, Reason.TIMEOUT, nowMillis);
                } else if (nowMillis - lastSendMillis >= config.keepaliveIntervalMillis()) {
                    keepalivesSent++;
                    send(KEEPALIVE, -1, nowMillis);
                }
            }
            case DISCONNECTING -> {
                if (nowMillis - stateSinceMillis >= config.disconnectTimeoutMillis()) {
                    transition(State.DISCONNECTED, pendingReason, nowMillis);
                } else if (nowMillis - lastDisconnectMillis >= config.disconnectRetryMillis()) {
                    lastDisconnectMillis = nowMillis;
                    send(DISCONNECT, pendingReason.code(), nowMillis);
                }
            }
            default -> {
            }
        }
    }

    private void handle(int len, long now) {
        if (len < PACKET_BYTES) {
            return;
        }
        ByteBuffer bb = ByteBuffer.wrap(in, 0, len);
        int type = bb.get() & 0xFF;
        if (bb.getInt() != sessionId) {
            return;
        }
        switch (type) {
            case HELLO -> {
                boolean resumable = state == State.DISCONNECTED && reason == Reason.TIMEOUT
                        && now - stateSinceMillis <= config.reconnectWindowMillis();
                if (state == State.CONNECTING || state == State.CONNECTED || resumable) {
                    lastReceiveMillis = now;
                    send(HELLO_ACK, -1, now);
                    if (state != State.CONNECTED) {
                        if (resumable) {
                            reconnects++;
                        }
                        transition(State.CONNECTED, Reason.NONE, now);
                    }
                }
            }
            case HELLO_ACK -> {
                lastReceiveMillis = now;
                if (state == State.CONNECTING) {
                    transition(State.CONNECTED, Reason.NONE, now);
                }
            }
            case KEEPALIVE -> {
                if (state == State.CONNECTED) {
                    keepalivesReceived++;
                    lastReceiveMillis = now;
                }
            }
            case DISCONNECT -> {
                Reason why = len > PACKET_BYTES ? Reason.fromCode(in[PACKET_BYTES] & 0xFF) : Reason.NORMAL;
                send(DISCONNECT_ACK, -1, now);
                if (state != State.DISCONNECTED) {
                    remoteInitiated = true;
                    transition(State.DISCONNECTED, why, now);
                }
            }
            case DISCONNECT_ACK -> {
                if (state == State.DISCONNECTING) {
                    transition(State.DISCONNECTED, pendingReason, now);
                }
            }
            default -> {
            }
        }
    }

    private void send(int type, int payload, long now) {
        ByteBuffer bb = ByteBuffer.wrap(out);
        bb.put((byte) type).putInt(sessionId);
        int length = PACKET_BYTES;
        if (payload >= 0) {
            bb.put((byte) payload);
            length++;
        }
        lastSendMillis = now;
        link.send(out, length, now);
    }

    private void transition(State to, Reason why, long now) {
        State from = state;
        state = to;
        reason = why;
        stateSinceMillis = now;
        if (to != State.DISCONNECTED) {
            remoteInitiated = false;
        }
        if (to == State.CONNECTED) {
            lastReceiveMillis = now;
            lastSendMillis = now;
        }
        if (listener != null) {
            listener.onStateChanged(from, to, why);
        }
    }

    /**
     * Aktueller Zustand.
     *
     * @return Zustand
     */
    public State state() {
        return state;
    }

    /**
     * Grund des letzten Verbindungsendes ({@link Reason#NONE}, solange nicht {@code DISCONNECTED}).
     *
     * @return Grund
     */
    public Reason reason() {
        return reason;
    }

    /**
     * Ob die letzte Trennung von der Gegenstelle ausging.
     *
     * @return {@code true} bei {@code DISCONNECT} der Gegenstelle
     */
    public boolean initiatedRemotely() {
        return remoteInitiated;
    }

    /**
     * Zeitpunkt des letzten Zustandswechsels.
     *
     * @return Zeit in ms
     */
    public long stateSinceMillis() {
        return stateSinceMillis;
    }

    /**
     * Zeitpunkt des letzten Lebenszeichens der Gegenstelle.
     *
     * @return Zeit in ms
     */
    public long lastReceiveMillis() {
        return lastReceiveMillis;
    }

    /**
     * Anzahl gesendeter Keepalives.
     *
     * @return Anzahl
     */
    public long keepalivesSent() {
        return keepalivesSent;
    }

    /**
     * Anzahl empfangener Keepalives.
     *
     * @return Anzahl
     */
    public long keepalivesReceived() {
        return keepalivesReceived;
    }

    /**
     * Anzahl erfolgreicher Wiederaufnahmen innerhalb des Reconnect-Fensters.
     *
     * @return Anzahl
     */
    public long reconnects() {
        return reconnects;
    }
}
