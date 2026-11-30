package de.swfdtf.net;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Objects;

/**
 * UDP-Transportschicht mit Reliability-Kanälen ({@code #5022}): eigenes Protokoll über einem {@link DatagramLink}
 * (produktiv {@link UdpDatagramLink} auf {@code DatagramChannel}) mit drei Kanälen – {@link Channel#UNRELIABLE},
 * {@link Channel#RELIABLE_ORDERED} und {@link Channel#RELIABLE_UNORDERED}.
 *
 * <p><b>Paketformat</b> (Big-Endian): {@code u16 protocolId 'KG' · u16 packetSeq · u8 flags · u16 ack ·
 * u32 ackBits}, danach Nachrichten {@code u8 channel · u16 messageSeq · u16 length · payload}. {@code ack} ist die
 * neueste empfangene Paketsequenz der Gegenstelle (nur gültig, wenn Flag-Bit 0 gesetzt ist), Bit {@code i} von
 * {@code ackBits} bestätigt {@code ack - 1 - i} (Selective-ACK über
 * 33 Pakete). Alle Sequenznummern sind 16 Bit breit und werden per Wraparound-Vergleich
 * ({@link #sequenceGreaterThan(int, int)}) verglichen.</p>
 *
 * <p><b>Reliability:</b> Jede Reliable-Nachricht bleibt im Sendefenster ({@link #WINDOW} Nachrichten je Kanal), bis
 * ein Paket, das sie enthielt, bestätigt wurde; unbestätigte Nachrichten werden nach Ablauf des RTO in neuen Paketen
 * wiederholt. Pakete selbst werden nie wiederholt, daher ist jede RTT-Probe eindeutig (Karn). Die RTT-Schätzung folgt
 * RFC 6298 (SRTT/RTTVAR mit α = 1/8, β = 1/4, {@code RTO = SRTT + max(G, 4·RTTVAR)}, Begrenzung auf
 * {@code [minRto, maxRto]}, exponentieller Backoff bei Timeout-Wiederholungen). Nur Pakete mit Nachrichten lösen ein
 * Bestätigungspaket aus (kein ACK-Ping-Pong). Der Empfänger dedupliziert Pakete (33-Paket-Fenster) und Nachrichten
 * (Fenster je Kanal) und puffert geordnete Nachrichten bis zur Lücke.</p>
 *
 * <p>Nicht thread-sicher; Nachrichten müssen in ein Paket passen (keine Fragmentierung).</p>
 */
public final class KagTransport implements AutoCloseable {

    /** Protokollkennung {@code 'K' 'G'}. */
    public static final int PROTOCOL_ID = 0x4B47;

    /** Paketkopf in Bytes. */
    public static final int HEADER_BYTES = 11;

    /** Nachrichtenkopf in Bytes. */
    public static final int MESSAGE_HEADER_BYTES = 5;

    /** Größe des Sende-/Empfangsfensters je Reliable-Kanal (Nachrichten). */
    public static final int WINDOW = 1024;

    /** Uhren-Granularität {@code G} nach RFC 6298 in Millisekunden. */
    public static final long CLOCK_GRANULARITY_MILLIS = 1;

    private static final int SEQ_MASK = 0xFFFF;
    private static final int SENT_TABLE = 1024;
    private static final Channel[] CHANNELS = Channel.values();

    /** Übertragungskanäle. */
    public enum Channel {
        /** Unzuverlässig, unsortiert, keine Wiederholung. */
        UNRELIABLE,
        /** Zuverlässig und in Sendereihenfolge ausgeliefert. */
        RELIABLE_ORDERED,
        /** Zuverlässig, Auslieferung sofort bei Ankunft (genau einmal). */
        RELIABLE_UNORDERED
    }

    /** Empfänger ausgelieferter Nachrichten. */
    @FunctionalInterface
    public interface MessageHandler {

        /**
         * Wird je ausgelieferter Nachricht aufgerufen.
         *
         * @param channel Kanal
         * @param payload Nutzdaten (gehört dem Empfänger)
         */
        void onMessage(Channel channel, byte[] payload);
    }

    /**
     * Konfiguration.
     *
     * @param maxPacketSize      maximale Paketgröße in Bytes (inkl. Kopf)
     * @param initialSequence    Startwert aller 16-Bit-Sequenzen (zum Testen des Wraparounds)
     * @param initialRtoMillis   RTO vor der ersten RTT-Probe (RFC 6298: 1 s)
     * @param minRtoMillis       Untergrenze des RTO
     * @param maxRtoMillis       Obergrenze des RTO
     * @param maxPacketsPerFlush maximale Pakete je {@link #flush(long)}
     */
    public record Config(int maxPacketSize, int initialSequence, long initialRtoMillis, long minRtoMillis,
                         long maxRtoMillis, int maxPacketsPerFlush) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Config {
            if (maxPacketSize < HEADER_BYTES + MESSAGE_HEADER_BYTES + 1 || maxPacketSize > 65_507
                    || initialSequence < 0 || initialSequence > SEQ_MASK || minRtoMillis < 1
                    || initialRtoMillis < minRtoMillis || maxRtoMillis < initialRtoMillis || maxPacketsPerFlush < 1) {
                throw new IllegalArgumentException("Ungültige Transport-Konfiguration");
            }
        }

        /**
         * Standardwerte: 1200-Byte-Pakete, Sequenzen ab 0, RTO 1 s initial, 100 ms … 60 s, 64 Pakete je Flush.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(1200, 0, 1000, 100, 60_000, 64);
        }

        /**
         * Kopie mit anderem Sequenz-Startwert.
         *
         * @param sequence Startwert
         * @return Konfiguration
         */
        public Config withInitialSequence(int sequence) {
            return new Config(maxPacketSize, sequence, initialRtoMillis, minRtoMillis, maxRtoMillis,
                    maxPacketsPerFlush);
        }
    }

    private static final class SentPacket {
        int seq;
        boolean valid;
        boolean acked;
        long sendTime;
        int[] refs;
        int refCount;
    }

    private static final class ReliableSender {
        final byte[][] payloads = new byte[WINDOW][];
        final int[] seqs = new int[WINDOW];
        final long[] lastSent = new long[WINDOW];
        final int[] sendCount = new int[WINDOW];
        final ArrayDeque<byte[]> backlog = new ArrayDeque<>();
        int oldest;
        int next;

        ReliableSender(int initial) {
            this.oldest = initial;
            this.next = initial;
        }

        int inFlight() {
            return (next - oldest) & SEQ_MASK;
        }
    }

    private static final class ReliableReceiver {
        final boolean[] received = new boolean[WINDOW];
        final byte[][] buffered = new byte[WINDOW][];
        int nextExpected;

        ReliableReceiver(int initial) {
            this.nextExpected = initial;
        }
    }

    private final DatagramLink link;
    private final Config config;
    private final byte[] sendBuffer;
    private final byte[] receiveBuffer;
    private final SentPacket[] sentPackets = new SentPacket[SENT_TABLE];
    private final ReliableSender[] senders = new ReliableSender[2];
    private final ReliableReceiver[] receivers = new ReliableReceiver[2];
    private final ArrayDeque<byte[]> unreliableQueue = new ArrayDeque<>();
    private final int maxPayload;
    private final int[] scratchRefs;
    private int scratchRefCount;
    private int localSequence;
    private int remoteSequence;
    private int receivedBits;
    private boolean haveRemote;
    private boolean ackPending;
    private boolean hasRtt;
    private double srtt;
    private double rttVar;
    private long rto;
    private long packetsSent;
    private long packetsReceived;
    private long duplicatePackets;
    private long retransmissions;
    private long rttSamples;

    /**
     * Erzeugt einen Transport mit Standardkonfiguration.
     *
     * @param link Datagramm-Link zur Gegenstelle
     */
    public KagTransport(DatagramLink link) {
        this(link, Config.defaults());
    }

    /**
     * Erzeugt einen Transport.
     *
     * @param link   Datagramm-Link zur Gegenstelle
     * @param config Konfiguration
     */
    public KagTransport(DatagramLink link, Config config) {
        this.link = Objects.requireNonNull(link, "link");
        this.config = Objects.requireNonNull(config, "config");
        this.sendBuffer = new byte[config.maxPacketSize()];
        this.receiveBuffer = new byte[config.maxPacketSize()];
        this.maxPayload = config.maxPacketSize() - HEADER_BYTES - MESSAGE_HEADER_BYTES;
        this.scratchRefs = new int[config.maxPacketSize() / MESSAGE_HEADER_BYTES];
        this.localSequence = config.initialSequence();
        for (int i = 0; i < 2; i++) {
            senders[i] = new ReliableSender(config.initialSequence());
            receivers[i] = new ReliableReceiver(config.initialSequence());
        }
        for (int i = 0; i < SENT_TABLE; i++) {
            sentPackets[i] = new SentPacket();
        }
        this.rto = config.initialRtoMillis();
    }

    /**
     * Prüft {@code a > b} für 16-Bit-Sequenzen mit Wraparound (RFC 1982).
     *
     * @param a Sequenz
     * @param b Sequenz
     * @return {@code true}, wenn {@code a} neuer als {@code b} ist
     */
    public static boolean sequenceGreaterThan(int a, int b) {
        int d = (a - b) & SEQ_MASK;
        return d != 0 && d < 0x8000;
    }

    /**
     * Vorzeichenbehafteter Abstand {@code a - b} zweier 16-Bit-Sequenzen im Bereich {@code [-32768, 32767]}.
     *
     * @param a Sequenz
     * @param b Sequenz
     * @return Abstand
     */
    public static int sequenceDistance(int a, int b) {
        return (short) (a - b);
    }

    /**
     * Reiht eine Nachricht zum Senden ein (Kopie der Nutzdaten).
     *
     * @param channel Kanal
     * @param payload Nutzdaten (höchstens {@link #maxPayloadBytes()} Bytes)
     * @throws IllegalArgumentException wenn die Nachricht nicht in ein Paket passt
     */
    public void send(Channel channel, byte[] payload) {
        if (payload.length > maxPayload) {
            throw new IllegalArgumentException("Nachricht zu groß: " + payload.length + " > " + maxPayload);
        }
        byte[] copy = payload.clone();
        if (channel == Channel.UNRELIABLE) {
            unreliableQueue.add(copy);
            return;
        }
        ReliableSender sender = senders[channel.ordinal() - 1];
        sender.backlog.add(copy);
        fillWindow(sender);
    }

    /**
     * Empfängt und verarbeitet alle anliegenden Pakete.
     *
     * @param nowMillis aktuelle Zeit in Millisekunden
     * @param handler   Empfänger ausgelieferter Nachrichten
     */
    public void poll(long nowMillis, MessageHandler handler) {
        int length;
        while ((length = link.receive(receiveBuffer, nowMillis)) >= 0) {
            processPacket(receiveBuffer, length, nowMillis, handler);
        }
    }

    /**
     * Sendet fällige Nachrichten (neue und wegen RTO wiederholte) sowie ausstehende Bestätigungen.
     *
     * @param nowMillis aktuelle Zeit in Millisekunden
     */
    public void flush(long nowMillis) {
        boolean timedOut = false;
        for (int packet = 0; packet < config.maxPacketsPerFlush(); packet++) {
            scratchRefCount = 0;
            int pos = HEADER_BYTES;
            boolean full = false;
            int messages = 0;
            while (!unreliableQueue.isEmpty()) {
                byte[] msg = unreliableQueue.peek();
                if (pos + MESSAGE_HEADER_BYTES + msg.length > sendBuffer.length) {
                    full = true;
                    break;
                }
                pos = writeMessage(pos, Channel.UNRELIABLE.ordinal(), 0, msg);
                unreliableQueue.poll();
                messages++;
            }
            for (int ch = 0; ch < 2 && !full; ch++) {
                ReliableSender sender = senders[ch];
                int inFlight = sender.inFlight();
                for (int i = 0; i < inFlight; i++) {
                    int seq = (sender.oldest + i) & SEQ_MASK;
                    int idx = seq & (WINDOW - 1);
                    byte[] msg = sender.payloads[idx];
                    if (msg == null || sender.sendCount[idx] > 0 && nowMillis - sender.lastSent[idx] < rto) {
                        continue;
                    }
                    if (pos + MESSAGE_HEADER_BYTES + msg.length > sendBuffer.length) {
                        full = true;
                        break;
                    }
                    pos = writeMessage(pos, ch + 1, seq, msg);
                    if (sender.sendCount[idx] > 0) {
                        retransmissions++;
                        timedOut = true;
                    }
                    sender.sendCount[idx]++;
                    sender.lastSent[idx] = nowMillis;
                    scratchRefs[scratchRefCount++] = (ch << 16) | seq;
                    messages++;
                }
            }
            if (messages == 0 && !ackPending) {
                break;
            }
            writeHeader(nowMillis);
            link.send(sendBuffer, pos, nowMillis);
            packetsSent++;
            ackPending = false;
            if (!full) {
                break;
            }
        }
        if (timedOut) {
            rto = Math.min(rto * 2, config.maxRtoMillis());
        }
    }

    /**
     * {@link #poll(long, MessageHandler)} gefolgt von {@link #flush(long)}.
     *
     * @param nowMillis aktuelle Zeit in Millisekunden
     * @param handler   Empfänger ausgelieferter Nachrichten
     */
    public void update(long nowMillis, MessageHandler handler) {
        poll(nowMillis, handler);
        flush(nowMillis);
    }

    /**
     * Anzahl noch unbestätigter oder noch nicht ins Fenster aufgenommener Reliable-Nachrichten.
     *
     * @return Anzahl
     */
    public int pendingReliable() {
        int pending = 0;
        for (ReliableSender sender : senders) {
            int inFlight = sender.inFlight();
            for (int i = 0; i < inFlight; i++) {
                if (sender.payloads[(sender.oldest + i) & (WINDOW - 1)] != null) {
                    pending++;
                }
            }
            pending += sender.backlog.size();
        }
        return pending;
    }

    /**
     * Maximale Nutzdatengröße einer Nachricht.
     *
     * @return Bytes
     */
    public int maxPayloadBytes() {
        return maxPayload;
    }

    /**
     * Geglättete RTT (SRTT) in Millisekunden; {@code 0} vor der ersten Probe.
     *
     * @return SRTT
     */
    public double srttMillis() {
        return srtt;
    }

    /**
     * RTT-Varianz (RTTVAR) in Millisekunden.
     *
     * @return RTTVAR
     */
    public double rttVarMillis() {
        return rttVar;
    }

    /**
     * Aktueller Retransmission-Timeout in Millisekunden.
     *
     * @return RTO
     */
    public long rtoMillis() {
        return rto;
    }

    /**
     * Anzahl der RTT-Proben.
     *
     * @return Anzahl
     */
    public long rttSamples() {
        return rttSamples;
    }

    /**
     * Gesendete Pakete.
     *
     * @return Anzahl
     */
    public long packetsSent() {
        return packetsSent;
    }

    /**
     * Angenommene (nicht doppelte) Pakete.
     *
     * @return Anzahl
     */
    public long packetsReceived() {
        return packetsReceived;
    }

    /**
     * Verworfene doppelte oder zu alte Pakete.
     *
     * @return Anzahl
     */
    public long duplicatePackets() {
        return duplicatePackets;
    }

    /**
     * Wiederholte Reliable-Nachrichten.
     *
     * @return Anzahl
     */
    public long retransmissions() {
        return retransmissions;
    }

    /**
     * Nächste lokale Paketsequenz.
     *
     * @return Sequenz
     */
    public int localSequence() {
        return localSequence;
    }

    @Override
    public void close() {
        link.close();
    }

    private void fillWindow(ReliableSender sender) {
        while (!sender.backlog.isEmpty() && sender.inFlight() < WINDOW) {
            int seq = sender.next;
            int idx = seq & (WINDOW - 1);
            sender.payloads[idx] = sender.backlog.poll();
            sender.seqs[idx] = seq;
            sender.sendCount[idx] = 0;
            sender.next = (seq + 1) & SEQ_MASK;
        }
    }

    private int writeMessage(int pos, int channel, int seq, byte[] msg) {
        sendBuffer[pos] = (byte) channel;
        putShort(sendBuffer, pos + 1, seq);
        putShort(sendBuffer, pos + 3, msg.length);
        System.arraycopy(msg, 0, sendBuffer, pos + MESSAGE_HEADER_BYTES, msg.length);
        return pos + MESSAGE_HEADER_BYTES + msg.length;
    }

    private void writeHeader(long nowMillis) {
        SentPacket entry = sentPackets[localSequence & (SENT_TABLE - 1)];
        if (entry.refs == null) {
            entry.refs = new int[scratchRefs.length];
        }
        System.arraycopy(scratchRefs, 0, entry.refs, 0, scratchRefCount);
        entry.refCount = scratchRefCount;
        putShort(sendBuffer, 0, PROTOCOL_ID);
        putShort(sendBuffer, 2, localSequence);
        sendBuffer[4] = (byte) (haveRemote ? 1 : 0);
        putShort(sendBuffer, 5, haveRemote ? remoteSequence : 0);
        int bits = haveRemote ? receivedBits : 0;
        sendBuffer[7] = (byte) (bits >>> 24);
        sendBuffer[8] = (byte) (bits >>> 16);
        sendBuffer[9] = (byte) (bits >>> 8);
        sendBuffer[10] = (byte) bits;
        entry.seq = localSequence;
        entry.valid = true;
        entry.acked = false;
        entry.sendTime = nowMillis;
        localSequence = (localSequence + 1) & SEQ_MASK;
    }

    private void processPacket(byte[] buf, int length, long nowMillis, MessageHandler handler) {
        if (length < HEADER_BYTES || getShort(buf, 0) != PROTOCOL_ID) {
            return;
        }
        int seq = getShort(buf, 2);
        boolean hasAck = (buf[4] & 1) != 0;
        int ack = getShort(buf, 5);
        int ackBits = ((buf[7] & 0xFF) << 24) | ((buf[8] & 0xFF) << 16) | ((buf[9] & 0xFF) << 8) | (buf[10] & 0xFF);
        if (!acceptPacketSequence(seq)) {
            duplicatePackets++;
            return;
        }
        packetsReceived++;
        if (hasAck) {
            acknowledge(ack, nowMillis);
            for (int i = 0; i < 32; i++) {
                if ((ackBits & (1 << i)) != 0) {
                    acknowledge((ack - 1 - i) & SEQ_MASK, nowMillis);
                }
            }
        }
        int pos = HEADER_BYTES;
        while (pos + MESSAGE_HEADER_BYTES <= length) {
            int channel = buf[pos] & 0xFF;
            int msgSeq = getShort(buf, pos + 1);
            int msgLength = getShort(buf, pos + 3);
            pos += MESSAGE_HEADER_BYTES;
            if (channel > 2 || pos + msgLength > length) {
                return;
            }
            byte[] payload = Arrays.copyOfRange(buf, pos, pos + msgLength);
            pos += msgLength;
            ackPending = true;
            deliver(CHANNELS[channel], msgSeq, payload, handler);
        }
    }

    private boolean acceptPacketSequence(int seq) {
        if (!haveRemote) {
            haveRemote = true;
            remoteSequence = seq;
            receivedBits = 0;
            return true;
        }
        int d = sequenceDistance(seq, remoteSequence);
        if (d > 0) {
            if (d > 32) {
                receivedBits = 0;
            } else if (d == 32) {
                receivedBits = 1 << 31;
            } else {
                receivedBits = (receivedBits << d) | (1 << (d - 1));
            }
            remoteSequence = seq;
            return true;
        }
        if (d == 0) {
            return false;
        }
        int bit = -d - 1;
        if (bit >= 32 || (receivedBits & (1 << bit)) != 0) {
            return false;
        }
        receivedBits |= 1 << bit;
        return true;
    }

    private void acknowledge(int seq, long nowMillis) {
        SentPacket entry = sentPackets[seq & (SENT_TABLE - 1)];
        if (!entry.valid || entry.acked || entry.seq != seq) {
            return;
        }
        entry.acked = true;
        updateRtt(Math.max(0, nowMillis - entry.sendTime));
        for (int i = 0; i < entry.refCount; i++) {
            int ref = entry.refs[i];
            ReliableSender sender = senders[ref >>> 16];
            int msgSeq = ref & SEQ_MASK;
            int idx = msgSeq & (WINDOW - 1);
            if (sender.payloads[idx] != null && sender.seqs[idx] == msgSeq) {
                sender.payloads[idx] = null;
            }
        }
        for (ReliableSender sender : senders) {
            while (sender.oldest != sender.next && sender.payloads[sender.oldest & (WINDOW - 1)] == null) {
                sender.oldest = (sender.oldest + 1) & SEQ_MASK;
            }
            fillWindow(sender);
        }
    }

    private void updateRtt(long sample) {
        rttSamples++;
        if (!hasRtt) {
            hasRtt = true;
            srtt = sample;
            rttVar = sample / 2.0;
        } else {
            rttVar = 0.75 * rttVar + 0.25 * Math.abs(srtt - sample);
            srtt = 0.875 * srtt + 0.125 * sample;
        }
        long computed = (long) Math.ceil(srtt + Math.max(CLOCK_GRANULARITY_MILLIS, 4 * rttVar));
        rto = Math.max(config.minRtoMillis(), Math.min(config.maxRtoMillis(), computed));
    }

    private void deliver(Channel channel, int msgSeq, byte[] payload, MessageHandler handler) {
        if (channel == Channel.UNRELIABLE) {
            handler.onMessage(channel, payload);
            return;
        }
        ReliableReceiver receiver = receivers[channel.ordinal() - 1];
        int d = sequenceDistance(msgSeq, receiver.nextExpected);
        if (d < 0 || d >= WINDOW) {
            return;
        }
        int idx = msgSeq & (WINDOW - 1);
        if (receiver.received[idx]) {
            return;
        }
        receiver.received[idx] = true;
        if (channel == Channel.RELIABLE_UNORDERED) {
            handler.onMessage(channel, payload);
        } else {
            receiver.buffered[idx] = payload;
        }
        while (receiver.received[receiver.nextExpected & (WINDOW - 1)]) {
            int head = receiver.nextExpected & (WINDOW - 1);
            receiver.received[head] = false;
            byte[] ready = receiver.buffered[head];
            receiver.buffered[head] = null;
            receiver.nextExpected = (receiver.nextExpected + 1) & SEQ_MASK;
            if (ready != null) {
                handler.onMessage(channel, ready);
            }
        }
    }

    private static void putShort(byte[] buf, int pos, int value) {
        buf[pos] = (byte) (value >>> 8);
        buf[pos + 1] = (byte) value;
    }

    private static int getShort(byte[] buf, int pos) {
        return ((buf[pos] & 0xFF) << 8) | (buf[pos + 1] & 0xFF);
    }
}
