package de.swfdtf.core;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Zuverlässiger, geordneter Rückkanal für Cloud-Streaming ({@code #6050}).
 *
 * <p>Überträgt Bedienereignisse ({@link ControlEvent}: Zeiger, Tasten, Steuerbefehle) vom Browser-Client zum
 * Streaming-Host. Die Klasse implementiert die Zuverlässigkeits- und Ordnungsschicht über einem unzuverlässigen
 * Datagramm-Transport ({@link DatagramSink}), wie ihn ein WebRTC-Datenkanal im Modus
 * {@code ordered=false, maxRetransmits=0} oder UDP bereitstellt: fortlaufende Sequenznummern, Sendefenster,
 * kumulative + selektive Bestätigungen (64-Bit-Maske), Zeitüberschreitungs-Wiederholung, Duplikat- und
 * Integritätsprüfung (CRC-32 über {@link PortableBinaryWriter}) sowie In-Order-Auslieferung auf Host-Seite.
 * Die WebRTC-Anbindung selbst (ICE/DTLS/SCTP) ist nicht Teil dieser Klasse.</p>
 */
public final class StreamControlBackchannel {

    /** Schemakennung der Datagramme. */
    public static final String SCHEMA_TAG = "kag.ctl";
    /** Schemaversion der Datagramme. */
    public static final int SCHEMA_VERSION = 1;

    private static final int TYPE_DATA = 1;
    private static final int TYPE_ACK = 2;

    private StreamControlBackchannel() {
    }

    /** Art eines Bedienereignisses. */
    public enum EventKind {
        /** Zeigertaste gedrückt. */
        POINTER_DOWN,
        /** Zeigertaste losgelassen. */
        POINTER_UP,
        /** Zeigerbewegung. */
        POINTER_MOVE,
        /** Taste gedrückt. */
        KEY_DOWN,
        /** Taste losgelassen. */
        KEY_UP,
        /** Textueller Steuerbefehl (z. B. {@code "pause"}). */
        COMMAND
    }

    /**
     * Bedienereignis des Clients.
     *
     * @param kind    Ereignisart
     * @param x       Zeiger-X in logischen Pixeln (sonst {@code 0})
     * @param y       Zeiger-Y in logischen Pixeln (sonst {@code 0})
     * @param code    Maustaste bzw. Tastencode (sonst {@code 0})
     * @param command Steuerbefehl (sonst leer)
     */
    public record ControlEvent(EventKind kind, int x, int y, int code, String command) {
        /**
         * Prüft die Pflichtfelder.
         *
         * @param kind    Ereignisart
         * @param x       Zeiger-X
         * @param y       Zeiger-Y
         * @param code    Code
         * @param command Befehl ({@code null} wird zu leer)
         */
        public ControlEvent {
            Objects.requireNonNull(kind, "kind must not be null");
            command = command == null ? "" : command;
        }
    }

    /**
     * Unzuverlässiger Datagramm-Transport (z. B. unzuverlässiger WebRTC-Datenkanal, UDP).
     */
    @FunctionalInterface
    public interface DatagramSink {
        /**
         * Sendet ein Datagramm; es darf verloren gehen, doppelt oder umgeordnet ankommen.
         *
         * @param datagram Bytes
         */
        void send(byte[] datagram);
    }

    private static final class InFlight {
        private final byte[] datagram;
        private long lastSentNanos;

        private InFlight(byte[] datagram, long lastSentNanos) {
            this.datagram = datagram;
            this.lastSentNanos = lastSentNanos;
        }
    }

    /**
     * Client-Seite: nummeriert Ereignisse, sendet im Fenster und wiederholt unbestätigte Datagramme.
     */
    public static final class ClientSender {
        private final DatagramSink out;
        private final int window;
        private final long retransmitNanos;
        private final ArrayDeque<ControlEvent> backlog = new ArrayDeque<>();
        private final TreeMap<Long, InFlight> inFlight = new TreeMap<>();
        private long nextSequence;
        private long retransmissions;

        /**
         * Erzeugt den Sender.
         *
         * @param out             Transport zum Host
         * @param window          maximale Anzahl unbestätigter Ereignisse ({@code 1..64})
         * @param retransmitNanos Wartezeit bis zur Wiederholung ({@code > 0})
         * @throws IllegalArgumentException bei ungültigen Parametern
         */
        public ClientSender(DatagramSink out, int window, long retransmitNanos) {
            this.out = Objects.requireNonNull(out, "out must not be null");
            if (window < 1 || window > 64 || retransmitNanos <= 0) {
                throw new IllegalArgumentException("window must be 1..64 and retransmitNanos > 0");
            }
            this.window = window;
            this.retransmitNanos = retransmitNanos;
        }

        /**
         * Stellt ein Ereignis zum Senden ein; gesendet wird beim nächsten {@link #poll(long)}.
         *
         * @param event Ereignis
         */
        public void offer(ControlEvent event) {
            backlog.addLast(Objects.requireNonNull(event, "event must not be null"));
        }

        /**
         * Sendet neue Ereignisse im Fenster und wiederholt zeitüberschrittene.
         *
         * @param nowNanos aktuelle monotone Zeit
         */
        public void poll(long nowNanos) {
            for (InFlight pending : inFlight.values()) {
                if (nowNanos - pending.lastSentNanos >= retransmitNanos) {
                    pending.lastSentNanos = nowNanos;
                    retransmissions++;
                    out.send(pending.datagram);
                }
            }
            while (!backlog.isEmpty() && inFlight.size() < window
                    && (inFlight.isEmpty() || nextSequence - inFlight.firstKey() < window)) {
                ControlEvent event = backlog.pollFirst();
                long sequence = nextSequence++;
                byte[] datagram = encodeData(sequence, event);
                inFlight.put(sequence, new InFlight(datagram, nowNanos));
                out.send(datagram);
            }
        }

        /**
         * Verarbeitet eine Bestätigung des Hosts; beschädigte oder fremde Datagramme werden verworfen.
         *
         * @param datagram empfangene Bytes
         */
        public void onDatagram(byte[] datagram) {
            PortableBinaryReader reader = open(datagram);
            long cumulative;
            long selective;
            try {
                if (reader == null || reader.readU8() != TYPE_ACK) {
                    return;
                }
                cumulative = reader.readI64();
                selective = reader.readI64();
            } catch (SaveCorruptionException e) {
                return;
            }
            inFlight.headMap(cumulative).clear();
            for (int bit = 0; bit < 64; bit++) {
                if ((selective & (1L << bit)) != 0) {
                    inFlight.remove(cumulative + 1 + bit);
                }
            }
        }

        /**
         * Liefert die Anzahl noch nicht bestätigter oder noch nicht gesendeter Ereignisse.
         *
         * @return offene Ereignisse
         */
        public int outstanding() {
            return inFlight.size() + backlog.size();
        }

        /**
         * Liefert die Anzahl wiederholter Datagramme.
         *
         * @return Wiederholungen
         */
        public long retransmissions() {
            return retransmissions;
        }
    }

    /**
     * Host-Seite: puffert außer der Reihe eintreffende Ereignisse, liefert lückenlos in Reihenfolge aus und bestätigt.
     */
    public static final class HostReceiver {
        private final DatagramSink ackOut;
        private final Consumer<ControlEvent> deliver;
        private final TreeMap<Long, ControlEvent> reorder = new TreeMap<>();
        private long expected;
        private long duplicates;

        /**
         * Erzeugt den Empfänger.
         *
         * @param ackOut  Transport zurück zum Client
         * @param deliver Ziel der geordneten Ereignisse (z. B. Eingabe-Injektion des Spiels)
         */
        public HostReceiver(DatagramSink ackOut, Consumer<ControlEvent> deliver) {
            this.ackOut = Objects.requireNonNull(ackOut, "ackOut must not be null");
            this.deliver = Objects.requireNonNull(deliver, "deliver must not be null");
        }

        /**
         * Verarbeitet ein Datagramm des Clients; beschädigte oder fremde Datagramme werden verworfen.
         *
         * @param datagram empfangene Bytes
         */
        public void onDatagram(byte[] datagram) {
            PortableBinaryReader reader = open(datagram);
            long sequence;
            ControlEvent event;
            try {
                if (reader == null || reader.readU8() != TYPE_DATA) {
                    return;
                }
                sequence = reader.readI64();
                int kindIndex = reader.readU8();
                if (kindIndex >= EventKind.values().length) {
                    return;
                }
                event = new ControlEvent(EventKind.values()[kindIndex], reader.readI32(), reader.readI32(),
                        reader.readI32(), reader.readString());
            } catch (SaveCorruptionException e) {
                return;
            }
            if (sequence < expected || reorder.containsKey(sequence)) {
                duplicates++;
            } else if (sequence < expected + 64) {
                reorder.put(sequence, event);
                for (Iterator<Map.Entry<Long, ControlEvent>> it = reorder.entrySet().iterator(); it.hasNext();) {
                    Map.Entry<Long, ControlEvent> next = it.next();
                    if (next.getKey() != expected) {
                        break;
                    }
                    it.remove();
                    expected++;
                    deliver.accept(next.getValue());
                }
            }
            sendAck();
        }

        /**
         * Liefert die Anzahl ausgelieferter Ereignisse.
         *
         * @return ausgelieferte Ereignisse
         */
        public long delivered() {
            return expected;
        }

        /**
         * Liefert die Anzahl verworfener Duplikate.
         *
         * @return Duplikate
         */
        public long duplicates() {
            return duplicates;
        }

        private void sendAck() {
            long selective = 0;
            for (long sequence : reorder.keySet()) {
                long bit = sequence - expected - 1;
                if (bit >= 0 && bit < 64) {
                    selective |= 1L << bit;
                }
            }
            ackOut.send(new PortableBinaryWriter(SCHEMA_TAG, SCHEMA_VERSION).writeU8(TYPE_ACK).writeI64(expected)
                    .writeI64(selective).toByteArray());
        }
    }

    private static byte[] encodeData(long sequence, ControlEvent event) {
        return new PortableBinaryWriter(SCHEMA_TAG, SCHEMA_VERSION).writeU8(TYPE_DATA).writeI64(sequence)
                .writeU8(event.kind().ordinal()).writeI32(event.x()).writeI32(event.y()).writeI32(event.code())
                .writeString(event.command()).toByteArray();
    }

    private static PortableBinaryReader open(byte[] datagram) {
        if (datagram == null) {
            return null;
        }
        try {
            PortableBinaryReader reader = new PortableBinaryReader(datagram);
            if (!SCHEMA_TAG.equals(reader.schemaTag()) || reader.schemaVersion() != SCHEMA_VERSION) {
                return null;
            }
            return reader;
        } catch (SaveCorruptionException e) {
            return null;
        }
    }
}
