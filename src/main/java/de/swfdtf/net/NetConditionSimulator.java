package de.swfdtf.net;

import de.swfdtf.math.SplitMix64;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Netzwerk-Simulator für Tests und Studio ({@code #5033}): ein bidirektionaler In-Memory-Pfad zwischen zwei
 * {@link DatagramLink}-Endpunkten ({@link #endpointA()}, {@link #endpointB()}), dessen Bedingungen je Richtung
 * ({@link Direction}) getrennt und jederzeit (auch aus einem anderen Thread, z. B. dem Studio) geändert werden
 * können: Latenz, Jitter, Verlust, Duplikate und Neuordnung, zusätzlich ein Engpass (Bandbreite mit
 * Drop-Tail-Warteschlange) und eine Pfad-MTU.
 *
 * <p><b>Modell je gesendetem Paket</b> (deterministisch über einen {@link SplitMix64}-Strom je Richtung):
 * (1) größer als die Pfad-MTU ({@code Länge + 28 > pathMtu}, Don't-Fragment) → verworfen und als
 * {@link Stats#mtuExceeded()} gezählt, (2) Verlust mit {@code lossRate}, (3) Engpass: Serialisierungszeit
 * {@code Bytes·8/bandwidth} hinter dem Rückstau, Überschreiten von {@code queueBytes} → Drop-Tail
 * ({@link Stats#queueDropped()}), (4) Laufzeit {@code latency + U[-jitter, +jitter]} (ganzzahlig, gleichverteilt, auf
 * 0 begrenzt; bei {@code jitter ≤ latency} exakt mittelwertstreu), (5) mit {@code reorderRate} zusätzlich
 * {@code reorderDelay} (das Paket wird von späteren überholt), (6) mit {@code duplicateRate} eine zweite Kopie mit
 * eigener Laufzeit. Zeit ist die vom Aufrufer übergebene (virtuelle) Millisekundenzeit.</p>
 *
 * <p>Die Zustellung geschieht pull-basiert in {@link DatagramLink#receive(byte[], long)}; Konfiguration und
 * Zähler sind thread-sicher, die Datenpfade je Richtung sind synchronisiert.</p>
 */
public final class NetConditionSimulator {

    /** Header-Overhead (IPv4 20 + UDP 8) zur Umrechnung zwischen Nutzdaten- und IP-Paketgröße. */
    public static final int IP_UDP_OVERHEAD = MtuProbe.IPV4_UDP_OVERHEAD;

    /** Richtung des Pfads. */
    public enum Direction {
        /** Von Endpunkt A nach Endpunkt B. */
        A_TO_B,
        /** Von Endpunkt B nach Endpunkt A. */
        B_TO_A
    }

    /**
     * Netzbedingungen einer Richtung.
     *
     * @param latencyMillis          Einweg-Grundlaufzeit
     * @param jitterMillis           Jitter-Amplitude (gleichverteilt in {@code [-jitter, +jitter]})
     * @param lossRate               Verlustwahrscheinlichkeit {@code [0, 1)}
     * @param duplicateRate          Wahrscheinlichkeit einer zusätzlichen Kopie {@code [0, 1)}
     * @param reorderRate            Wahrscheinlichkeit der Zusatzverzögerung {@code [0, 1)}
     * @param reorderDelayMillis     Zusatzverzögerung neugeordneter Pakete
     * @param bandwidthBitsPerSecond Engpassrate in Bit/s ({@code 0} = unbegrenzt)
     * @param queueBytes             Warteschlangengröße des Engpasses in Bytes
     * @param pathMtu                Pfad-MTU (IP-Größe) in Bytes ({@code 0} = unbegrenzt)
     */
    public record Conditions(long latencyMillis, long jitterMillis, double lossRate, double duplicateRate,
                             double reorderRate, long reorderDelayMillis, long bandwidthBitsPerSecond,
                             int queueBytes, int pathMtu) {

        /** Ideale Verbindung ohne Störungen. */
        public static final Conditions NONE = new Conditions(0, 0, 0, 0, 0, 0, 0, 0, 0);

        /**
         * Validiert die Bedingungen.
         *
         * @throws IllegalArgumentException bei negativen Werten, Raten außerhalb {@code [0, 1)} oder einem
         *                                  Engpass ohne Warteschlange
         */
        public Conditions {
            if (latencyMillis < 0 || jitterMillis < 0 || reorderDelayMillis < 0 || bandwidthBitsPerSecond < 0
                    || queueBytes < 0 || pathMtu < 0 || !inUnit(lossRate) || !inUnit(duplicateRate)
                    || !inUnit(reorderRate) || bandwidthBitsPerSecond > 0 && queueBytes == 0) {
                throw new IllegalArgumentException("Ungültige Netzbedingungen");
            }
        }

        private static boolean inUnit(double rate) {
            return rate >= 0 && rate < 1;
        }

        /**
         * Kopie mit anderer Latenz und anderem Jitter.
         *
         * @param latency Latenz in ms
         * @param jitter  Jitter in ms
         * @return Bedingungen
         */
        public Conditions withDelay(long latency, long jitter) {
            return new Conditions(latency, jitter, lossRate, duplicateRate, reorderRate, reorderDelayMillis,
                    bandwidthBitsPerSecond, queueBytes, pathMtu);
        }

        /**
         * Kopie mit anderer Verlustrate.
         *
         * @param loss Verlustrate
         * @return Bedingungen
         */
        public Conditions withLoss(double loss) {
            return new Conditions(latencyMillis, jitterMillis, loss, duplicateRate, reorderRate,
                    reorderDelayMillis, bandwidthBitsPerSecond, queueBytes, pathMtu);
        }

        /**
         * Kopie mit anderer Duplikatrate.
         *
         * @param duplicates Duplikatrate
         * @return Bedingungen
         */
        public Conditions withDuplicates(double duplicates) {
            return new Conditions(latencyMillis, jitterMillis, lossRate, duplicates, reorderRate,
                    reorderDelayMillis, bandwidthBitsPerSecond, queueBytes, pathMtu);
        }

        /**
         * Kopie mit anderer Neuordnung.
         *
         * @param rate        Anteil neugeordneter Pakete
         * @param delayMillis Zusatzverzögerung
         * @return Bedingungen
         */
        public Conditions withReorder(double rate, long delayMillis) {
            return new Conditions(latencyMillis, jitterMillis, lossRate, duplicateRate, rate, delayMillis,
                    bandwidthBitsPerSecond, queueBytes, pathMtu);
        }

        /**
         * Kopie mit Engpass.
         *
         * @param bitsPerSecond Rate in Bit/s ({@code 0} = unbegrenzt)
         * @param queue         Warteschlange in Bytes
         * @return Bedingungen
         */
        public Conditions withBottleneck(long bitsPerSecond, int queue) {
            return new Conditions(latencyMillis, jitterMillis, lossRate, duplicateRate, reorderRate,
                    reorderDelayMillis, bitsPerSecond, queue, pathMtu);
        }

        /**
         * Kopie mit anderer Pfad-MTU.
         *
         * @param mtu IP-MTU in Bytes ({@code 0} = unbegrenzt)
         * @return Bedingungen
         */
        public Conditions withPathMtu(int mtu) {
            return new Conditions(latencyMillis, jitterMillis, lossRate, duplicateRate, reorderRate,
                    reorderDelayMillis, bandwidthBitsPerSecond, queueBytes, mtu);
        }

        /**
         * Ändert Felder anhand einer Textangabe {@code schlüssel=wert …}. Schlüssel: {@code latency}, {@code jitter},
         * {@code loss}, {@code duplicate}, {@code reorder}, {@code reorderDelay}, {@code bandwidth} (Bit/s),
         * {@code queue}, {@code mtu}.
         *
         * @param spec Angabe, z. B. {@code "latency=50 jitter=10 loss=0.05"}
         * @return geänderte Bedingungen
         * @throws IllegalArgumentException bei unbekanntem Schlüssel, Syntax- oder Wertfehlern
         */
        public Conditions parse(String spec) {
            long latency = latencyMillis;
            long jitter = jitterMillis;
            double loss = lossRate;
            double dup = duplicateRate;
            double reorder = reorderRate;
            long reorderDelay = reorderDelayMillis;
            long bandwidth = bandwidthBitsPerSecond;
            int queue = queueBytes;
            int mtu = pathMtu;
            for (String token : spec.trim().split("\\s+")) {
                if (token.isEmpty()) {
                    continue;
                }
                int eq = token.indexOf('=');
                if (eq <= 0) {
                    throw new IllegalArgumentException("Erwartet schluessel=wert: " + token);
                }
                String key = token.substring(0, eq).toLowerCase(Locale.ROOT);
                String value = token.substring(eq + 1);
                try {
                    switch (key) {
                        case "latency" -> latency = Long.parseLong(value);
                        case "jitter" -> jitter = Long.parseLong(value);
                        case "loss" -> loss = Double.parseDouble(value);
                        case "duplicate" -> dup = Double.parseDouble(value);
                        case "reorder" -> reorder = Double.parseDouble(value);
                        case "reorderdelay" -> reorderDelay = Long.parseLong(value);
                        case "bandwidth" -> bandwidth = Long.parseLong(value);
                        case "queue" -> queue = Integer.parseInt(value);
                        case "mtu" -> mtu = Integer.parseInt(value);
                        default -> throw new IllegalArgumentException("Unbekannter Schlüssel: " + key);
                    }
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Ungültiger Wert: " + token, e);
                }
            }
            return new Conditions(latency, jitter, loss, dup, reorder, reorderDelay, bandwidth, queue, mtu);
        }
    }

    /**
     * Zähler einer Richtung.
     *
     * @param sent          zum Senden übergebene Pakete
     * @param lost          durch Zufallsverlust verworfene Pakete
     * @param queueDropped  durch volle Engpass-Warteschlange verworfene Pakete
     * @param mtuExceeded   wegen Überschreitung der Pfad-MTU verworfene Pakete (wären IP-fragmentiert worden)
     * @param duplicated    zusätzlich erzeugte Kopien
     * @param reordered     mit Zusatzverzögerung versehene Pakete
     * @param delivered     an den Empfänger zugestellte Pakete (inkl. Kopien)
     * @param bytesAccepted Summe der Bytes angenommener (nicht verworfener) Pakete
     */
    public record Stats(long sent, long lost, long queueDropped, long mtuExceeded, long duplicated, long reordered,
                        long delivered, long bytesAccepted) {
    }

    private record Pending(long deliverAt, long order, byte[] data) {
    }

    private static final class Pipe {
        private final PriorityQueue<Pending> queue = new PriorityQueue<>((a, b) -> a.deliverAt != b.deliverAt
                ? Long.compare(a.deliverAt, b.deliverAt) : Long.compare(a.order, b.order));
        private volatile Conditions conditions = Conditions.NONE;
        private long rngState;
        private long order;
        private double linkFreeAtMillis;
        private long sent;
        private long lost;
        private long queueDropped;
        private long mtuExceeded;
        private long duplicated;
        private long reordered;
        private long delivered;
        private long bytesAccepted;

        Pipe(long seed) {
            this.rngState = seed;
        }

        synchronized void send(byte[] data, int length, long now) {
            Conditions c = conditions;
            sent++;
            if (c.pathMtu() > 0 && length + IP_UDP_OVERHEAD > c.pathMtu()) {
                mtuExceeded++;
                return;
            }
            if (c.lossRate() > 0 && nextDouble() < c.lossRate()) {
                lost++;
                return;
            }
            double ready = now;
            if (c.bandwidthBitsPerSecond() > 0) {
                double start = Math.max(now, linkFreeAtMillis);
                double backlogBytes = (start - now) * c.bandwidthBitsPerSecond() / 8000.0;
                if (backlogBytes + length > c.queueBytes()) {
                    queueDropped++;
                    return;
                }
                linkFreeAtMillis = start + length * 8000.0 / c.bandwidthBitsPerSecond();
                ready = linkFreeAtMillis;
            }
            bytesAccepted += length;
            byte[] copy = Arrays.copyOf(data, length);
            long base = (long) Math.ceil(ready);
            long delay = delay(c);
            if (c.reorderRate() > 0 && nextDouble() < c.reorderRate()) {
                delay += c.reorderDelayMillis();
                reordered++;
            }
            queue.add(new Pending(base + delay, order++, copy));
            if (c.duplicateRate() > 0 && nextDouble() < c.duplicateRate()) {
                duplicated++;
                queue.add(new Pending(base + delay(c), order++, copy.clone()));
            }
        }

        synchronized int receive(byte[] dst, long now) {
            Pending head = queue.peek();
            if (head == null || head.deliverAt > now) {
                return -1;
            }
            queue.poll();
            delivered++;
            int n = Math.min(dst.length, head.data.length);
            System.arraycopy(head.data, 0, dst, 0, n);
            return n;
        }

        synchronized Stats stats() {
            return new Stats(sent, lost, queueDropped, mtuExceeded, duplicated, reordered, delivered,
                    bytesAccepted);
        }

        synchronized void clear() {
            queue.clear();
        }

        private long delay(Conditions c) {
            long jitter = 0;
            if (c.jitterMillis() > 0) {
                jitter = (long) (nextDouble() * (2 * c.jitterMillis() + 1)) - c.jitterMillis();
            }
            return Math.max(0, c.latencyMillis() + jitter);
        }

        private double nextDouble() {
            rngState += SplitMix64.GOLDEN_GAMMA;
            return (SplitMix64.mix64(rngState) >>> 11) * 0x1.0p-53;
        }
    }

    private final Pipe aToB;
    private final Pipe bToA;
    private final DatagramLink endpointA;
    private final DatagramLink endpointB;

    /**
     * Erzeugt einen Simulator ohne Störungen ({@link Conditions#NONE}).
     *
     * @param seed Seed des Zufallsstroms (je Richtung abgeleitet)
     */
    public NetConditionSimulator(long seed) {
        this.aToB = new Pipe(seed);
        this.bToA = new Pipe(SplitMix64.mix64(seed ^ SplitMix64.GOLDEN_GAMMA));
        this.endpointA = new Endpoint(aToB, bToA);
        this.endpointB = new Endpoint(bToA, aToB);
    }

    private static final class Endpoint implements DatagramLink {
        private final Pipe out;
        private final Pipe in;

        Endpoint(Pipe out, Pipe in) {
            this.out = out;
            this.in = in;
        }

        @Override
        public void send(byte[] data, int length, long nowMillis) {
            out.send(data, length, nowMillis);
        }

        @Override
        public int receive(byte[] dst, long nowMillis) {
            return in.receive(dst, nowMillis);
        }

        @Override
        public void close() {
            out.clear();
            in.clear();
        }
    }

    /**
     * Endpunkt A (sendet in Richtung {@link Direction#A_TO_B}).
     *
     * @return Link
     */
    public DatagramLink endpointA() {
        return endpointA;
    }

    /**
     * Endpunkt B (sendet in Richtung {@link Direction#B_TO_A}).
     *
     * @return Link
     */
    public DatagramLink endpointB() {
        return endpointB;
    }

    /**
     * Setzt die Bedingungen einer Richtung (wirkt auf alle danach gesendeten Pakete).
     *
     * @param direction  Richtung
     * @param conditions Bedingungen
     */
    public void setConditions(Direction direction, Conditions conditions) {
        pipe(direction).conditions = Objects.requireNonNull(conditions, "conditions");
    }

    /**
     * Setzt die Bedingungen beider Richtungen.
     *
     * @param conditions Bedingungen
     */
    public void setBoth(Conditions conditions) {
        setConditions(Direction.A_TO_B, conditions);
        setConditions(Direction.B_TO_A, conditions);
    }

    /**
     * Liefert die aktuellen Bedingungen einer Richtung.
     *
     * @param direction Richtung
     * @return Bedingungen
     */
    public Conditions conditions(Direction direction) {
        return pipe(direction).conditions;
    }

    /**
     * Steuerung per Text (Studio-Konsole): {@code "a2b|b2a|both schlüssel=wert …"}, siehe
     * {@link Conditions#parse(String)}; nicht genannte Felder bleiben unverändert.
     *
     * @param command Befehl, z. B. {@code "a2b latency=80 jitter=20 loss=0.05"}
     * @throws IllegalArgumentException bei unbekannter Richtung oder ungültigen Werten
     */
    public void apply(String command) {
        String trimmed = command.trim();
        int space = trimmed.indexOf(' ');
        String target = (space < 0 ? trimmed : trimmed.substring(0, space)).toLowerCase(Locale.ROOT);
        String spec = space < 0 ? "" : trimmed.substring(space + 1);
        switch (target) {
            case "a2b" -> setConditions(Direction.A_TO_B, conditions(Direction.A_TO_B).parse(spec));
            case "b2a" -> setConditions(Direction.B_TO_A, conditions(Direction.B_TO_A).parse(spec));
            case "both" -> {
                setConditions(Direction.A_TO_B, conditions(Direction.A_TO_B).parse(spec));
                setConditions(Direction.B_TO_A, conditions(Direction.B_TO_A).parse(spec));
            }
            default -> throw new IllegalArgumentException("Unbekannte Richtung: " + target);
        }
    }

    /**
     * Liefert die Zähler einer Richtung.
     *
     * @param direction Richtung
     * @return Zähler (Momentaufnahme)
     */
    public Stats stats(Direction direction) {
        return pipe(direction).stats();
    }

    private Pipe pipe(Direction direction) {
        return direction == Direction.A_TO_B ? aToB : bToA;
    }
}
