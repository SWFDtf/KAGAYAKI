package de.swfdtf.net;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bandbreiten- und Staukontrolle je Verbindung ({@code #5032}): vergibt ein Sende-Budget mit BBR-ähnlicher
 * Schätzung (vereinfachtes BBRv1) und priorisiert Pakete nach Kanal.
 *
 * <p><b>Schätzung:</b> Aus jeder Bestätigung wird eine Auslieferungsrate nach dem BBR-Verfahren abgeleitet
 * ({@code Δ ausgelieferte Bytes / Δ Zeit} seit dem Sendezeitpunkt des bestätigten Pakets); der Engpass
 * {@code btlBw} ist das Maximum über die letzten {@value #BW_ROUNDS} Round-Trips (Proben aus
 * anwendungsbegrenzten Phasen zählen nur, wenn sie den Wert erhöhen), {@code minRtt} das Minimum über
 * {@link Config#minRttWindowMillis()}. Phasen: {@link Mode#STARTUP} (Pacing-Gain 2,885, bis die Rate drei
 * Round-Trips lang nicht mehr um 25 % wächst), {@link Mode#DRAIN} (Rückstau abbauen) und {@link Mode#PROBE_BW}
 * (Gain-Zyklus 1,25 · 0,75 · 1 × 6, je {@code minRtt}; die 0,75-Phase endet erst, wenn der Rückstau abgebaut ist;
 * alle {@link Config#minRttWindowMillis()} kurz {@link Mode#PROBE_RTT}, damit ein Standrückstau {@code minRtt}
 * nicht dauerhaft verfälscht).</p>
 *
 * <p><b>Budget:</b> {@link #poll(long)} liefert nur dann ein Paket, wenn (a) das Pacing-Guthaben
 * ({@code Rate = Gain · btlBw}, Burst höchstens zwei Pakete bzw. 4 ms) reicht und (b) die Bytes in der Luft unter
 * dem Fenster {@code max(4 Pakete, 1,25 · btlBw · minRtt + 2 Pakete)} bleiben. Dadurch wächst die Warteschlange am
 * Engpass nicht über etwa einen Bruchteil des Bandbreite-Verzögerungs-Produkts, Verlust bleibt klein und die Latenz
 * stabil. Verluste werden aus
 * Lücken der Bestätigungen (Schwelle {@value #REORDER_THRESHOLD} Pakete) und per Timeout erkannt, die Rate selbst
 * reagiert (wie BBRv1) nicht auf Verlust.</p>
 *
 * <p><b>Priorisierung:</b> Pakete werden je Kanal ({@code 0} = höchste Priorität) eingereiht; {@link #poll(long)}
 * entnimmt strikt nach Priorität. Nicht thread-sicher; die Zeit ist die vom Aufrufer übergebene
 * (virtuelle) Millisekundenzeit.</p>
 */
public final class CongestionController {

    private static final int BW_ROUNDS = 10;
    private static final int REORDER_THRESHOLD = 3;
    private static final double STARTUP_GAIN = 2.885;
    private static final long PROBE_RTT_MILLIS = 200;
    private static final double PROBE_CWND_GAIN = 1.25;
    private static final double[] PROBE_GAINS = {1.25, 0.75, 1, 1, 1, 1, 1, 1};

    /** Phase der Schätzung. */
    public enum Mode {
        /** Exponentielles Hochfahren der Rate. */
        STARTUP,
        /** Abbau des in der Startphase aufgebauten Rückstaus. */
        DRAIN,
        /** Stationäre Phase mit periodischem Sondieren. */
        PROBE_BW,
        /** Kurzes Entleeren der Leitung (4 Pakete in der Luft), um {@code minRtt} ohne Rückstau neu zu messen. */
        PROBE_RTT
    }

    /**
     * Konfiguration.
     *
     * @param channels              Anzahl der Prioritätskanäle (0 = höchste Priorität)
     * @param maxPacketBytes        größtes Paket in Bytes (Mindestfenster = 4 Pakete)
     * @param initialRateBytesPerSec Startrate vor der ersten Messung
     * @param minRttWindowMillis    Fenster der {@code minRtt}-Schätzung
     * @param minRtoMillis          Untergrenze des Timeouts für die Verlusterkennung
     */
    public record Config(int channels, int maxPacketBytes, long initialRateBytesPerSec, long minRttWindowMillis,
                         long minRtoMillis) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Config {
            if (channels < 1 || maxPacketBytes < 1 || initialRateBytesPerSec < 1 || minRttWindowMillis < 1
                    || minRtoMillis < 1) {
                throw new IllegalArgumentException("Ungültige Staukontroll-Konfiguration");
            }
        }

        /**
         * Standard: 3 Kanäle, 1200-Byte-Pakete, 16 kB/s Startrate, 10 s {@code minRtt}-Fenster, 200 ms Mindest-RTO.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(3, 1200, 16_000, 10_000, 200);
        }
    }

    /**
     * Zum Senden freigegebenes Paket.
     *
     * @param sequence Sequenznummer (für {@link #onAck(long, long)})
     * @param channel  Kanal
     * @param payload  Nutzdaten
     */
    public record Packet(long sequence, int channel, byte[] payload) {
    }

    private static final class Sent {
        int bytes;
        long sentAt;
        long deliveredAtSend;
        long deliveredTimeAtSend;
        long firstSentTimeAtSend;
        boolean appLimited;
    }

    private final Config config;
    private final ArrayDeque<byte[]>[] queues;
    private final Map<Long, Sent> outstanding = new LinkedHashMap<>();
    private final double[] bwRounds = new double[BW_ROUNDS];
    private Mode mode = Mode.STARTUP;
    private long nextSequence;
    private long inFlightBytes;
    private long delivered;
    private long deliveredTime;
    private long firstSentTime;
    private long nextRoundDelivered;
    private int roundCount;
    private double fullBw;
    private int fullBwCount;
    private boolean filledPipe;
    private long appLimitedUntil;
    private double btlBw;
    private double minRtt = Double.MAX_VALUE;
    private long minRttStamp;
    private double probeRttMin = Double.MAX_VALUE;
    private long probeRttDoneAt;
    private double srtt;
    private double latestRtt;
    private int cycleIndex;
    private long cycleStart;
    private double credit;
    private long lastCreditTime = -1;
    private long sentPackets;
    private long lostPackets;
    private long ackedPackets;

    /**
     * Erzeugt einen Controller.
     *
     * @param config Konfiguration
     */
    @SuppressWarnings("unchecked")
    public CongestionController(Config config) {
        this.config = config;
        this.queues = new ArrayDeque[config.channels()];
        for (int i = 0; i < queues.length; i++) {
            queues[i] = new ArrayDeque<>();
        }
    }

    /**
     * Reiht ein Paket in einen Kanal ein.
     *
     * @param channel Kanal {@code 0 … channels-1} (0 = höchste Priorität)
     * @param payload Nutzdaten (nicht kopiert)
     * @throws IllegalArgumentException bei ungültigem Kanal oder Paket größer als {@link Config#maxPacketBytes()}
     */
    public void submit(int channel, byte[] payload) {
        if (channel < 0 || channel >= queues.length || payload.length > config.maxPacketBytes()) {
            throw new IllegalArgumentException("Ungültiger Kanal oder zu großes Paket");
        }
        queues[channel].add(payload);
    }

    /**
     * Entnimmt das nächste Paket höchster Priorität, falls das Sende-Budget es erlaubt.
     *
     * @param nowMillis aktuelle Zeit
     * @return Paket oder {@code null}, wenn nichts eingereiht ist oder das Budget (Pacing/Fenster) erschöpft ist
     */
    public Packet poll(long nowMillis) {
        detectTimeouts(nowMillis);
        refillCredit(nowMillis);
        int channel = -1;
        for (int i = 0; i < queues.length; i++) {
            if (!queues[i].isEmpty()) {
                channel = i;
                break;
            }
        }
        if (channel < 0) {
            appLimitedUntil = delivered + inFlightBytes + 1;
            return null;
        }
        byte[] payload = queues[channel].peek();
        if (credit < payload.length || inFlightBytes + payload.length > cwndBytes()
                && inFlightBytes > 0) {
            return null;
        }
        queues[channel].poll();
        credit -= payload.length;
        if (inFlightBytes == 0) {
            deliveredTime = nowMillis;
            firstSentTime = nowMillis;
        }
        Sent sent = new Sent();
        sent.bytes = payload.length;
        sent.sentAt = nowMillis;
        sent.deliveredAtSend = delivered;
        sent.deliveredTimeAtSend = deliveredTime;
        sent.firstSentTimeAtSend = firstSentTime;
        sent.appLimited = delivered < appLimitedUntil;
        long sequence = nextSequence++;
        outstanding.put(sequence, sent);
        inFlightBytes += payload.length;
        sentPackets++;
        return new Packet(sequence, channel, payload);
    }

    /**
     * Meldet die Bestätigung eines gesendeten Pakets.
     *
     * @param sequence  Sequenznummer aus {@link Packet#sequence()}
     * @param nowMillis aktuelle Zeit
     */
    public void onAck(long sequence, long nowMillis) {
        Sent sent = outstanding.remove(sequence);
        if (sent == null) {
            return;
        }
        inFlightBytes -= sent.bytes;
        ackedPackets++;
        delivered += sent.bytes;
        deliveredTime = nowMillis;
        firstSentTime = sent.sentAt;
        latestRtt = Math.max(1, nowMillis - sent.sentAt);
        srtt = srtt == 0 ? latestRtt : 0.875 * srtt + 0.125 * latestRtt;
        if (latestRtt <= minRtt) {
            minRtt = latestRtt;
            minRttStamp = nowMillis;
        }
        probeRttMin = Math.min(probeRttMin, latestRtt);
        boolean newRound = false;
        if (sent.deliveredAtSend >= nextRoundDelivered) {
            nextRoundDelivered = delivered;
            roundCount++;
            newRound = true;
            bwRounds[roundCount % BW_ROUNDS] = 0;
        }
        long interval = Math.max(1, Math.max(nowMillis - sent.deliveredTimeAtSend,
                sent.sentAt - sent.firstSentTimeAtSend));
        double rate = (delivered - sent.deliveredAtSend) * 1000.0 / interval;
        int slot = roundCount % BW_ROUNDS;
        if (!sent.appLimited || rate > btlBw) {
            bwRounds[slot] = Math.max(bwRounds[slot], rate);
        }
        btlBw = 0;
        for (double value : bwRounds) {
            btlBw = Math.max(btlBw, value);
        }
        if (newRound) {
            checkFullPipe(sent.appLimited);
        }
        advanceMode(nowMillis);
        declareLosses(sequence);
    }

    /**
     * Aktuelle Phase.
     *
     * @return Phase
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Geschätzte Engpassrate in Bytes pro Sekunde ({@code 0} vor der ersten Messung).
     *
     * @return Rate
     */
    public double bottleneckBytesPerSecond() {
        return btlBw;
    }

    /**
     * Minimale gemessene Round-Trip-Zeit in Millisekunden ({@code 0} vor der ersten Messung).
     *
     * @return RTT
     */
    public double minRttMillis() {
        return minRtt == Double.MAX_VALUE ? 0 : minRtt;
    }

    /**
     * Geglättete Round-Trip-Zeit in Millisekunden.
     *
     * @return SRTT
     */
    public double srttMillis() {
        return srtt;
    }

    /**
     * Zuletzt gemessene Round-Trip-Zeit in Millisekunden.
     *
     * @return RTT
     */
    public double latestRttMillis() {
        return latestRtt;
    }

    /**
     * Aktuelle Pacing-Rate in Bytes pro Sekunde.
     *
     * @return Rate
     */
    public double pacingRateBytesPerSecond() {
        double base = btlBw > 0 ? btlBw : config.initialRateBytesPerSec();
        return base * pacingGain();
    }

    /**
     * Sendefenster in Bytes.
     *
     * @return Fenster
     */
    public long cwndBytes() {
        long floor = 4L * config.maxPacketBytes();
        if (btlBw <= 0 || minRtt == Double.MAX_VALUE) {
            return Math.max(floor, 10L * config.maxPacketBytes());
        }
        if (mode == Mode.PROBE_RTT) {
            return floor;
        }
        double gain = mode == Mode.STARTUP ? STARTUP_GAIN : PROBE_CWND_GAIN;
        return Math.max(floor, (long) (gain * btlBw * minRtt / 1000.0) + 2L * config.maxPacketBytes());
    }

    /**
     * Bytes in der Luft (gesendet, weder bestätigt noch als verloren erkannt).
     *
     * @return Bytes
     */
    public long inFlightBytes() {
        return inFlightBytes;
    }

    /**
     * Anzahl freigegebener Pakete.
     *
     * @return Anzahl
     */
    public long sentPackets() {
        return sentPackets;
    }

    /**
     * Anzahl bestätigter Pakete.
     *
     * @return Anzahl
     */
    public long ackedPackets() {
        return ackedPackets;
    }

    /**
     * Anzahl als verloren erkannter Pakete.
     *
     * @return Anzahl
     */
    public long lostPackets() {
        return lostPackets;
    }

    /**
     * Anzahl eingereihter, noch nicht freigegebener Pakete eines Kanals.
     *
     * @param channel Kanal
     * @return Anzahl
     */
    public int queued(int channel) {
        return queues[channel].size();
    }

    private double pacingGain() {
        return switch (mode) {
            case STARTUP -> STARTUP_GAIN;
            case DRAIN -> 1.0 / STARTUP_GAIN;
            case PROBE_BW -> PROBE_GAINS[cycleIndex];
            case PROBE_RTT -> 1.0;
        };
    }

    private void refillCredit(long now) {
        double cap = Math.max(2.0 * config.maxPacketBytes(), pacingRateBytesPerSecond() * 0.004);
        if (lastCreditTime < 0) {
            credit = cap;
        } else {
            credit = Math.min(cap, credit + pacingRateBytesPerSecond() * (now - lastCreditTime) / 1000.0);
        }
        lastCreditTime = now;
    }

    private void checkFullPipe(boolean appLimited) {
        if (filledPipe || appLimited) {
            return;
        }
        if (btlBw >= fullBw * 1.25) {
            fullBw = btlBw;
            fullBwCount = 0;
            return;
        }
        if (++fullBwCount >= 3) {
            filledPipe = true;
        }
    }

    private void advanceMode(long now) {
        if (mode == Mode.STARTUP && filledPipe) {
            mode = Mode.DRAIN;
        }
        if (mode == Mode.DRAIN && inFlightBytes <= btlBw * minRtt / 1000.0) {
            mode = Mode.PROBE_BW;
            cycleIndex = 2;
            cycleStart = now;
        }
        if (mode == Mode.PROBE_BW && now - minRttStamp > config.minRttWindowMillis()) {
            mode = Mode.PROBE_RTT;
            probeRttMin = Double.MAX_VALUE;
            probeRttDoneAt = 0;
        } else if (mode == Mode.PROBE_RTT) {
            if (probeRttDoneAt == 0 && inFlightBytes <= 4L * config.maxPacketBytes()) {
                probeRttDoneAt = now + PROBE_RTT_MILLIS;
            } else if (probeRttDoneAt != 0 && now >= probeRttDoneAt) {
                minRtt = probeRttMin;
                minRttStamp = now;
                mode = Mode.PROBE_BW;
                cycleIndex = 2;
                cycleStart = now;
            }
        }
        if (mode == Mode.PROBE_BW && now - cycleStart >= Math.max(1, minRtt)) {
            double bdp = btlBw * minRtt / 1000.0;
            boolean draining = PROBE_GAINS[cycleIndex] < 1.0;
            if (!draining || inFlightBytes <= bdp) {
                cycleIndex = (cycleIndex + 1) % PROBE_GAINS.length;
                cycleStart = now;
            }
        }
    }

    private void declareLosses(long ackedSequence) {
        Iterator<Map.Entry<Long, Sent>> it = outstanding.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, Sent> entry = it.next();
            if (entry.getKey() + REORDER_THRESHOLD > ackedSequence) {
                break;
            }
            inFlightBytes -= entry.getValue().bytes;
            lostPackets++;
            it.remove();
        }
    }

    private void detectTimeouts(long now) {
        long rto = Math.max(config.minRtoMillis(), (long) (3 * srtt));
        Iterator<Map.Entry<Long, Sent>> it = outstanding.entrySet().iterator();
        while (it.hasNext()) {
            Sent sent = it.next().getValue();
            if (now - sent.sentAt <= rto) {
                break;
            }
            inFlightBytes -= sent.bytes;
            lostPackets++;
            it.remove();
        }
    }
}
