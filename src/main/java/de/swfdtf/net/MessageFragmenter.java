package de.swfdtf.net;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Fragmentierung und Reassembly großer Nachrichten ({@code #5030}): zerlegt Nachrichten, die nicht in ein Paket
 * ({@link Config#maxPacketSize()}, i. d. R. die MTU) passen, in Fragmente, überträgt sie zuverlässig mit
 * Bitmasken-Bestätigung und setzt sie beim Empfänger wieder zusammen. Unvollständige Nachrichten werden nach
 * {@link Config#timeoutMillis()} ohne Fortschritt verworfen.
 *
 * <p><b>Paketformat</b> (Big-Endian): {@code DATA = u8 0xF1 · u16 msgId · u16 index · u16 count · u32 totalLength ·
 * u16 fragmentSize · payload}, {@code ACK = u8 0xF2 · u16 msgId · u16 count · Bitmaske ⌈count/8⌉ Bytes} (Bit
 * {@code i} gesetzt = Fragment {@code i} angekommen; die Maske ist kumulativ, einzelne verlorene ACKs schaden daher
 * nicht). Die Fragmentgröße steht im Kopf, sie darf sich zwischen Nachrichten ändern ({@link #setMaxPacketSize(int)}
 * nach einer Pfad-MTU-Messung durch {@link MtuProbe}).</p>
 *
 * <p><b>Zuverlässigkeit:</b> Der Sender hält höchstens {@link Config#windowFragments()} unbestätigte Fragmente in der
 * Luft und wiederholt jedes nach {@link Config#retransmitMillis()}; zusätzlich wird ein Fragment schon früher
 * wiederholt (mindestens eine halbe Wiederholungszeit nach dem letzten Senden), wenn die Bitmaske mindestens drei
 * später gesendete Fragmente als angekommen meldet (Lückenerkennung). Doppelte Pakete sind unschädlich; bereits
 * abgeschlossene Nachrichten werden beim erneuten Eintreffen nur erneut bestätigt. Die Sendegeschwindigkeit regelt
 * das Fenster; für Staukontrolle kann der Aufrufer {@link CongestionController} davorschalten.</p>
 *
 * <p>Nicht thread-sicher; beide Seiten rufen regelmäßig {@link #update(long, MessageHandler)} auf.</p>
 */
public final class MessageFragmenter implements AutoCloseable {

    /** Kopfgröße eines DATA-Pakets in Bytes. */
    public static final int DATA_HEADER_BYTES = 13;

    /** Kopfgröße eines ACK-Pakets (ohne Bitmaske) in Bytes. */
    public static final int ACK_HEADER_BYTES = 5;

    private static final int TYPE_DATA = 0xF1;
    private static final int TYPE_ACK = 0xF2;
    private static final int GAP_THRESHOLD = 3;
    private static final int COMPLETED_MEMORY = 256;

    /** Ausgang einer gesendeten Nachricht. */
    public enum SendState {
        /** Noch nicht vollständig bestätigt. */
        PENDING,
        /** Vollständig bestätigt. */
        DELIVERED,
        /** Abgebrochen (Timeout ohne Fortschritt). */
        FAILED,
        /** Unbekannte oder bereits vergessene Nachricht. */
        UNKNOWN
    }

    /** Empfänger vollständig zusammengesetzter Nachrichten. */
    @FunctionalInterface
    public interface MessageHandler {

        /**
         * Wird je vollständiger Nachricht genau einmal aufgerufen.
         *
         * @param message Nachricht (gehört dem Empfänger)
         */
        void onMessage(byte[] message);
    }

    /**
     * Konfiguration.
     *
     * @param maxPacketSize    maximale Paketgröße inkl. Kopf (bei Messung: {@link MtuProbe#maxPacketBytes()})
     * @param windowFragments  maximale Anzahl unbestätigter Fragmente in der Luft
     * @param retransmitMillis Wiederholungszeit je Fragment
     * @param timeoutMillis    Verwerfen ohne Fortschritt (Sender wie Empfänger)
     * @param maxMessageBytes  größte zulässige Nachricht
     * @param maxIncoming      gleichzeitig zusammengesetzte Nachrichten (Speicherschutz)
     */
    public record Config(int maxPacketSize, int windowFragments, long retransmitMillis, long timeoutMillis,
                         int maxMessageBytes, int maxIncoming) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Config {
            if (maxPacketSize <= DATA_HEADER_BYTES || maxPacketSize > 65_507 || windowFragments < 1
                    || retransmitMillis < 1 || timeoutMillis < retransmitMillis || maxMessageBytes < 0
                    || maxIncoming < 1) {
                throw new IllegalArgumentException("Ungültige Fragmentierungs-Konfiguration");
            }
        }

        /**
         * Standard: 1200-Byte-Pakete, 256 Fragmente Fenster, 150 ms Wiederholung, 5 s Timeout, 16 MiB, 16 Nachrichten.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(1200, 256, 150, 5000, 16 * 1024 * 1024, 16);
        }

        /**
         * Kopie mit anderer Paketgröße.
         *
         * @param packetSize Paketgröße
         * @return Konfiguration
         */
        public Config withMaxPacketSize(int packetSize) {
            return new Config(packetSize, windowFragments, retransmitMillis, timeoutMillis, maxMessageBytes,
                    maxIncoming);
        }
    }

    private static final class Outgoing {
        int id;
        byte[] data;
        int fragmentSize;
        int count;
        boolean[] acked;
        long[] lastSent;
        boolean[] sent;
        int ackedCount;
        int nextNew;
        int firstUnacked;
        int inFlight;
        long lastProgress;
    }

    private static final class Incoming {
        byte[] data;
        int fragmentSize;
        int count;
        byte[] mask;
        int received;
        long lastActivity;
        boolean dirty;
    }

    private final DatagramLink link;
    private final MessageHandler noHandler = message -> { };
    private Config config;
    private final byte[] receiveBuffer = new byte[65_535];
    private final byte[] sendBuffer = new byte[65_535];
    private final List<Outgoing> outgoing = new ArrayList<>();
    private final Map<Integer, Incoming> incoming = new HashMap<>();
    private final Map<Integer, Integer> completed = new LinkedHashMap<>(16, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, Integer> eldest) {
            return size() > COMPLETED_MEMORY;
        }
    };
    private final Map<Integer, SendState> finished = new LinkedHashMap<>(16, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, SendState> eldest) {
            return size() > COMPLETED_MEMORY;
        }
    };
    private final List<Integer> pendingCompletedAcks = new ArrayList<>();
    private int nextMessageId;
    private long packetsSent;
    private long retransmissions;
    private long messagesDelivered;
    private long messagesFailed;
    private long messagesReceived;
    private long incomingExpired;
    private long malformed;

    /**
     * Erzeugt einen Fragmentierer über einem Link.
     *
     * @param link   Datagramm-Link zur Gegenstelle
     * @param config Konfiguration
     */
    public MessageFragmenter(DatagramLink link, Config config) {
        this.link = Objects.requireNonNull(link, "link");
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Ändert die Paketgröße für ab jetzt gesendete Nachrichten (z. B. nach Pfad-MTU-Messung); bereits laufende
     * Nachrichten behalten ihre Fragmentgröße.
     *
     * @param maxPacketSize neue maximale Paketgröße inkl. Kopf
     * @throws IllegalArgumentException bei ungültigem Wert
     */
    public void setMaxPacketSize(int maxPacketSize) {
        config = config.withMaxPacketSize(maxPacketSize);
    }

    /**
     * Aktuelle maximale Paketgröße.
     *
     * @return Bytes
     */
    public int maxPacketSize() {
        return config.maxPacketSize();
    }

    /**
     * Reiht eine Nachricht beliebiger Größe zum Senden ein (Kopie).
     *
     * @param message   Nachricht
     * @param nowMillis aktuelle Zeit
     * @return Nachrichtennummer für {@link #state(int)}
     * @throws IllegalArgumentException wenn die Nachricht {@link Config#maxMessageBytes()} überschreitet oder
     *                                  mehr Fragmente benötigt, als die Bitmaske in ein Paket passt
     */
    public int send(byte[] message, long nowMillis) {
        int fragmentSize = config.maxPacketSize() - DATA_HEADER_BYTES;
        int count = Math.max(1, (message.length + fragmentSize - 1) / fragmentSize);
        int maskBytes = (count + 7) / 8;
        if (message.length > config.maxMessageBytes() || count > 0xFFFF
                || ACK_HEADER_BYTES + maskBytes > config.maxPacketSize()) {
            throw new IllegalArgumentException("Nachricht zu groß: " + message.length);
        }
        Outgoing out = new Outgoing();
        out.id = nextMessageId;
        nextMessageId = (nextMessageId + 1) & 0xFFFF;
        out.data = message.clone();
        out.fragmentSize = fragmentSize;
        out.count = count;
        out.acked = new boolean[count];
        out.sent = new boolean[count];
        out.lastSent = new long[count];
        out.lastProgress = nowMillis;
        outgoing.add(out);
        finished.remove(out.id);
        return out.id;
    }

    /**
     * Zustand einer gesendeten Nachricht.
     *
     * @param messageId Nummer aus {@link #send(byte[], long)}
     * @return Zustand
     */
    public SendState state(int messageId) {
        for (Outgoing out : outgoing) {
            if (out.id == messageId) {
                return SendState.PENDING;
            }
        }
        return finished.getOrDefault(messageId, SendState.UNKNOWN);
    }

    /**
     * Verarbeitet eingehende Pakete, sendet Bestätigungen sowie neue und wiederholte Fragmente und verwirft
     * abgelaufene Nachrichten.
     *
     * @param nowMillis aktuelle Zeit
     * @param handler   Empfänger vollständiger Nachrichten
     */
    public void update(long nowMillis, MessageHandler handler) {
        int length;
        while ((length = link.receive(receiveBuffer, nowMillis)) >= 0) {
            if (length >= ACK_HEADER_BYTES) {
                int type = receiveBuffer[0] & 0xFF;
                if (type == TYPE_DATA) {
                    onData(length, nowMillis, handler);
                } else if (type == TYPE_ACK) {
                    onAck(length, nowMillis);
                }
            }
        }
        sendAcks(nowMillis);
        sendFragments(nowMillis);
        expire(nowMillis);
    }

    /**
     * {@link #update(long, MessageHandler)} ohne Empfang vollständiger Nachrichten (reine Sendeseite).
     *
     * @param nowMillis aktuelle Zeit
     */
    public void update(long nowMillis) {
        update(nowMillis, noHandler);
    }

    /**
     * Anzahl noch laufender Sendevorgänge.
     *
     * @return Anzahl
     */
    public int pendingOutgoing() {
        return outgoing.size();
    }

    /**
     * Anzahl gerade zusammengesetzter Nachrichten.
     *
     * @return Anzahl
     */
    public int pendingIncoming() {
        return incoming.size();
    }

    /**
     * Gesendete Pakete (DATA und ACK).
     *
     * @return Anzahl
     */
    public long packetsSent() {
        return packetsSent;
    }

    /**
     * Wiederholte Fragmente.
     *
     * @return Anzahl
     */
    public long retransmissions() {
        return retransmissions;
    }

    /**
     * Vollständig bestätigte gesendete Nachrichten.
     *
     * @return Anzahl
     */
    public long messagesDelivered() {
        return messagesDelivered;
    }

    /**
     * Wegen Timeout abgebrochene gesendete Nachrichten.
     *
     * @return Anzahl
     */
    public long messagesFailed() {
        return messagesFailed;
    }

    /**
     * Vollständig empfangene Nachrichten.
     *
     * @return Anzahl
     */
    public long messagesReceived() {
        return messagesReceived;
    }

    /**
     * Wegen Timeout verworfene unvollständige Nachrichten (Empfangsseite).
     *
     * @return Anzahl
     */
    public long incomingExpired() {
        return incomingExpired;
    }

    /**
     * Wegen inkonsistenter Köpfe oder Speicherschutz verworfene Pakete.
     *
     * @return Anzahl
     */
    public long malformedPackets() {
        return malformed;
    }

    @Override
    public void close() {
        link.close();
    }

    private void onData(int length, long now, MessageHandler handler) {
        if (length < DATA_HEADER_BYTES) {
            malformed++;
            return;
        }
        int id = u16(receiveBuffer, 1);
        int index = u16(receiveBuffer, 3);
        int count = u16(receiveBuffer, 5);
        long total = ((long) u16(receiveBuffer, 7) << 16) | u16(receiveBuffer, 9);
        int fragmentSize = u16(receiveBuffer, 11);
        int payload = length - DATA_HEADER_BYTES;
        if (completed.containsKey(id) && !incoming.containsKey(id)) {
            pendingCompletedAcks.add(id);
            return;
        }
        Incoming in = incoming.get(id);
        if (in == null) {
            if (!validHeader(index, count, total, fragmentSize, payload)
                    || incoming.size() >= config.maxIncoming() || total > config.maxMessageBytes()) {
                malformed++;
                return;
            }
            in = new Incoming();
            in.data = new byte[(int) total];
            in.fragmentSize = fragmentSize;
            in.count = count;
            in.mask = new byte[(count + 7) / 8];
            incoming.put(id, in);
        } else if (count != in.count || fragmentSize != in.fragmentSize || total != in.data.length
                || !validHeader(index, count, total, fragmentSize, payload)) {
            malformed++;
            return;
        }
        in.lastActivity = now;
        in.dirty = true;
        int bit = 1 << (index & 7);
        if ((in.mask[index >> 3] & bit) == 0) {
            in.mask[index >> 3] |= (byte) bit;
            System.arraycopy(receiveBuffer, DATA_HEADER_BYTES, in.data, index * fragmentSize, payload);
            in.received++;
        }
        if (in.received == in.count) {
            sendAck(id, in, now);
            incoming.remove(id);
            completed.put(id, in.count);
            messagesReceived++;
            handler.onMessage(in.data);
        }
    }

    private static boolean validHeader(int index, int count, long total, int fragmentSize, int payload) {
        if (count < 1 || index >= count || fragmentSize < 1) {
            return false;
        }
        long expectedCount = Math.max(1, (total + fragmentSize - 1) / fragmentSize);
        if (expectedCount != count) {
            return false;
        }
        long expectedPayload = index < count - 1 ? fragmentSize : total - (long) (count - 1) * fragmentSize;
        return payload == expectedPayload;
    }

    private void onAck(int length, long now) {
        int id = u16(receiveBuffer, 1);
        int count = u16(receiveBuffer, 3);
        if (length < ACK_HEADER_BYTES + (count + 7) / 8) {
            malformed++;
            return;
        }
        Outgoing out = null;
        for (Outgoing candidate : outgoing) {
            if (candidate.id == id) {
                out = candidate;
                break;
            }
        }
        if (out == null || out.count != count) {
            return;
        }
        int highestAcked = -1;
        for (int i = 0; i < count; i++) {
            boolean set = (receiveBuffer[ACK_HEADER_BYTES + (i >> 3)] & (1 << (i & 7))) != 0;
            if (set) {
                highestAcked = i;
                if (!out.acked[i]) {
                    out.acked[i] = true;
                    out.ackedCount++;
                    if (out.sent[i]) {
                        out.inFlight--;
                    }
                    out.lastProgress = now;
                }
            }
        }
        while (out.firstUnacked < out.count && out.acked[out.firstUnacked]) {
            out.firstUnacked++;
        }
        if (out.ackedCount == out.count) {
            outgoing.remove(out);
            finished.put(out.id, SendState.DELIVERED);
            messagesDelivered++;
        } else {
            markGapLosses(out, highestAcked, now);
        }
    }

    private void markGapLosses(Outgoing out, int highestAcked, long now) {
        int ackedAbove = 0;
        for (int i = highestAcked; i >= out.firstUnacked && i >= 0; i--) {
            if (out.acked[i]) {
                ackedAbove++;
            } else if (out.sent[i] && ackedAbove >= GAP_THRESHOLD
                    && now - out.lastSent[i] >= config.retransmitMillis() / 2) {
                out.lastSent[i] = Long.MIN_VALUE / 2;
            }
        }
    }

    private void sendAcks(long now) {
        for (Integer id : pendingCompletedAcks) {
            Integer count = completed.get(id);
            if (count != null) {
                sendFullAck(id, count, now);
            }
        }
        pendingCompletedAcks.clear();
        for (Map.Entry<Integer, Incoming> entry : incoming.entrySet()) {
            Incoming in = entry.getValue();
            if (in.dirty) {
                sendAck(entry.getKey(), in, now);
            }
        }
    }

    private void sendAck(int id, Incoming in, long now) {
        in.dirty = false;
        writeAck(id, in.count, in.mask, now);
    }

    private void sendFullAck(int id, int count, long now) {
        byte[] mask = new byte[(count + 7) / 8];
        for (int i = 0; i < count; i++) {
            mask[i >> 3] |= (byte) (1 << (i & 7));
        }
        writeAck(id, count, mask, now);
    }

    private void writeAck(int id, int count, byte[] mask, long now) {
        sendBuffer[0] = (byte) TYPE_ACK;
        putU16(sendBuffer, 1, id);
        putU16(sendBuffer, 3, count);
        System.arraycopy(mask, 0, sendBuffer, ACK_HEADER_BYTES, mask.length);
        link.send(sendBuffer, ACK_HEADER_BYTES + mask.length, now);
        packetsSent++;
    }

    private void sendFragments(long now) {
        long retransmit = config.retransmitMillis();
        for (Outgoing out : outgoing) {
            for (int i = out.firstUnacked; i < out.nextNew; i++) {
                if (!out.acked[i] && now - out.lastSent[i] >= retransmit) {
                    sendFragment(out, i, now);
                    retransmissions++;
                }
            }
            while (out.nextNew < out.count && out.inFlight < config.windowFragments()) {
                int i = out.nextNew++;
                out.sent[i] = true;
                out.inFlight++;
                sendFragment(out, i, now);
            }
        }
    }

    private void sendFragment(Outgoing out, int index, long now) {
        int offset = index * out.fragmentSize;
        int payload = Math.min(out.fragmentSize, out.data.length - offset);
        sendBuffer[0] = (byte) TYPE_DATA;
        putU16(sendBuffer, 1, out.id);
        putU16(sendBuffer, 3, index);
        putU16(sendBuffer, 5, out.count);
        putU16(sendBuffer, 7, out.data.length >>> 16);
        putU16(sendBuffer, 9, out.data.length);
        putU16(sendBuffer, 11, out.fragmentSize);
        System.arraycopy(out.data, offset, sendBuffer, DATA_HEADER_BYTES, payload);
        link.send(sendBuffer, DATA_HEADER_BYTES + payload, now);
        out.lastSent[index] = now;
        packetsSent++;
    }

    private void expire(long now) {
        long timeout = config.timeoutMillis();
        for (Iterator<Outgoing> it = outgoing.iterator(); it.hasNext(); ) {
            Outgoing out = it.next();
            if (now - out.lastProgress > timeout) {
                it.remove();
                finished.put(out.id, SendState.FAILED);
                messagesFailed++;
            }
        }
        for (Iterator<Incoming> it = incoming.values().iterator(); it.hasNext(); ) {
            if (now - it.next().lastActivity > timeout) {
                it.remove();
                incomingExpired++;
            }
        }
    }

    private static int u16(byte[] buf, int pos) {
        return ((buf[pos] & 0xFF) << 8) | (buf[pos + 1] & 0xFF);
    }

    private static void putU16(byte[] buf, int pos, int value) {
        buf[pos] = (byte) (value >>> 8);
        buf[pos + 1] = (byte) value;
    }
}
