package de.swfdtf.net;

import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Verbindungsqualitäts-Metriken ({@code #5046}): RTT, Jitter, Paketverlust, Bandbreite und Paketduplikate einer
 * Verbindung als gleitende Statistik über ein Zeitfenster (Ring aus Zeit-Eimern) für HUD und Telemetrie.
 *
 * <p><b>Sendeseite:</b> {@link #onSent(long, int, long)} merkt sich ein Paket; {@link #onAck(long, long)} liefert eine
 * RTT-Probe; ein Paket ohne Bestätigung nach {@link Config#lossTimeoutMillis()} gilt als verloren
 * ({@link #update(long)} bzw. jede Abfrage löst das auf). <b>Empfangsseite:</b>
 * {@link #onReceived(long, int, long)} erkennt Duplikate über ein Sequenzfenster von 1024 Paketen und Verlust über
 * Lücken: eine Sequenznummer gilt erst als verloren, wenn die höchste gesehene Nummer mehr als
 * {@link Config#reorderWindow()} darüber liegt (Toleranz gegen Umordnung). Sequenznummern sind aufsteigende
 * 64-Bit-Zähler (ohne Überlauf); ein Sprung um mehr als 512 setzt die Empfangsverfolgung zurück.</p>
 *
 * <p><b>Definitionen:</b> RTT = Mittel der Proben im Fenster; Jitter = Standardabweichung der RTT-Proben im Fenster;
 * Verlust = verloren / (verloren + bestätigt bzw. empfangen) der im Fenster aufgelösten Pakete; Duplikatrate =
 * Duplikate / eindeutige Pakete; Bandbreite = Bytes im Fenster / tatsächlich abgedeckte Zeitspanne. Zeit ist die
 * vom Aufrufer übergebene (virtuelle) Millisekundenzeit und muss nicht fallend sein. Nicht thread-sicher.</p>
 */
public final class ConnectionStats {

    private static final int RING = 1024;
    private static final int RING_MASK = RING - 1;

    /**
     * Konfiguration.
     *
     * @param windowMillis      Länge des gleitenden Fensters
     * @param bucketMillis      Breite eines Zeit-Eimers (Auflösung des Fensters)
     * @param lossTimeoutMillis Wartezeit auf eine Bestätigung, danach gilt ein gesendetes Paket als verloren
     * @param reorderWindow     Toleranz gegen Umordnung auf der Empfangsseite in Paketen ({@code 1 … 512})
     */
    public record Config(long windowMillis, long bucketMillis, long lossTimeoutMillis, int reorderWindow) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei nicht positiven Werten oder einem Fenster unter zwei Eimern
         */
        public Config {
            if (bucketMillis <= 0 || windowMillis < 2 * bucketMillis || lossTimeoutMillis <= 0
                    || reorderWindow < 1 || reorderWindow > RING / 2) {
                throw new IllegalArgumentException("Ungültige Statistik-Konfiguration");
            }
        }

        /**
         * Standard: Fenster 10 s in 100-ms-Eimern, Verlust nach 2 s ohne ACK, Umordnungstoleranz 64.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(10_000, 100, 2_000, 64);
        }
    }

    /** Ein Zeit-Eimer des Rings. */
    private static final class Bucket {
        long epoch = Long.MIN_VALUE;
        long acked;
        long lost;
        long rttCount;
        double rttSum;
        double rttSquares;
        long recvOk;
        long recvLost;
        long unique;
        long duplicates;
        long inBytes;
        long outBytes;

        void reset(long newEpoch) {
            epoch = newEpoch;
            acked = 0;
            lost = 0;
            rttCount = 0;
            rttSum = 0;
            rttSquares = 0;
            recvOk = 0;
            recvLost = 0;
            unique = 0;
            duplicates = 0;
            inBytes = 0;
            outBytes = 0;
        }
    }

    private final Config config;
    private final Bucket[] buckets;
    private final long bucketCount;
    private final Map<Long, Long> pending = new LinkedHashMap<>();
    private final boolean[] seen = new boolean[RING];
    private boolean rxStarted;
    private long rxHigh;
    private long rxResolved;
    private long startMillis = Long.MIN_VALUE;
    private long lastNow;
    private long lastRttMillisBits = Double.doubleToLongBits(Double.NaN);
    private long totalSent;
    private long totalAcked;
    private long totalLost;
    private long totalReceived;
    private long totalDuplicates;

    /**
     * Erzeugt eine Statistik.
     *
     * @param config Konfiguration
     */
    public ConnectionStats(Config config) {
        this.config = config;
        this.bucketCount = config.windowMillis() / config.bucketMillis();
        this.buckets = new Bucket[(int) bucketCount];
        for (int i = 0; i < buckets.length; i++) {
            buckets[i] = new Bucket();
        }
    }

    private Bucket bucket(long now) {
        lastNow = Math.max(lastNow, now);
        if (startMillis == Long.MIN_VALUE) {
            startMillis = now;
        }
        long epoch = Math.floorDiv(now, config.bucketMillis());
        Bucket b = buckets[(int) Math.floorMod(epoch, bucketCount)];
        if (b.epoch != epoch) {
            b.reset(epoch);
        }
        return b;
    }

    /**
     * Meldet ein gesendetes Paket.
     *
     * @param sequence  Sequenznummer (eindeutig je Verbindung)
     * @param bytes     Größe auf der Leitung in Bytes
     * @param nowMillis aktuelle Zeit
     */
    public void onSent(long sequence, int bytes, long nowMillis) {
        resolveLost(nowMillis);
        Bucket b = bucket(nowMillis);
        b.outBytes += bytes;
        totalSent++;
        pending.put(sequence, nowMillis);
    }

    /**
     * Meldet die Bestätigung eines gesendeten Pakets (liefert eine RTT-Probe). Unbekannte oder bereits
     * bestätigte/als verloren gewertete Sequenzen werden ignoriert.
     *
     * @param sequence  bestätigte Sequenznummer
     * @param nowMillis aktuelle Zeit
     */
    public void onAck(long sequence, long nowMillis) {
        resolveLost(nowMillis);
        Long sentAt = pending.remove(sequence);
        if (sentAt == null) {
            return;
        }
        double rtt = Math.max(0, nowMillis - sentAt);
        Bucket b = bucket(nowMillis);
        b.acked++;
        b.rttCount++;
        b.rttSum += rtt;
        b.rttSquares += rtt * rtt;
        lastRttMillisBits = Double.doubleToLongBits(rtt);
        totalAcked++;
    }

    /**
     * Meldet ein empfangenes Paket (auch Duplikate zählen für die Bandbreite).
     *
     * @param sequence  Sequenznummer des Absenders
     * @param bytes     Größe auf der Leitung in Bytes
     * @param nowMillis aktuelle Zeit
     */
    public void onReceived(long sequence, int bytes, long nowMillis) {
        Bucket b = bucket(nowMillis);
        b.inBytes += bytes;
        totalReceived++;
        if (!rxStarted || Math.abs(sequence - rxHigh) > RING / 2 && sequence > rxHigh) {
            Arrays.fill(seen, false);
            rxStarted = true;
            rxHigh = sequence;
            rxResolved = sequence - 1;
            seen[(int) (sequence & RING_MASK)] = true;
            b.unique++;
            return;
        }
        if (sequence > rxHigh) {
            for (long s = rxHigh + 1; s <= sequence; s++) {
                seen[(int) (s & RING_MASK)] = false;
            }
            rxHigh = sequence;
        } else if (sequence <= rxHigh - RING) {
            return; // zu alt für die Duplikaterkennung
        }
        int slot = (int) (sequence & RING_MASK);
        if (seen[slot]) {
            b.duplicates++;
            totalDuplicates++;
        } else {
            seen[slot] = true;
            b.unique++;
        }
        while (rxResolved < rxHigh - config.reorderWindow()) {
            rxResolved++;
            if (seen[(int) (rxResolved & RING_MASK)]) {
                b.recvOk++;
            } else {
                b.recvLost++;
            }
        }
    }

    /**
     * Wertet überfällige Bestätigungen als Verlust; wird von allen Abfragen und Meldungen automatisch
     * aufgerufen, kann aber auch zyklisch gerufen werden.
     *
     * @param nowMillis aktuelle Zeit
     */
    public void update(long nowMillis) {
        resolveLost(nowMillis);
        bucket(nowMillis);
    }

    private void resolveLost(long nowMillis) {
        Iterator<Map.Entry<Long, Long>> it = pending.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, Long> e = it.next();
            if (nowMillis - e.getValue() < config.lossTimeoutMillis()) {
                break;
            }
            it.remove();
            bucket(nowMillis).lost++;
            totalLost++;
        }
    }

    private interface Pick {
        void add(Bucket b);
    }

    private void forWindow(Pick pick) {
        resolveLost(lastNow);
        long cur = Math.floorDiv(lastNow, config.bucketMillis());
        for (Bucket b : buckets) {
            if (b.epoch != Long.MIN_VALUE && b.epoch > cur - bucketCount && b.epoch <= cur) {
                pick.add(b);
            }
        }
    }

    /**
     * Mittlere Umlaufzeit im Fenster.
     *
     * @return RTT in ms oder {@code NaN} ohne Probe
     */
    public double rttMillis() {
        double[] sum = new double[2];
        forWindow(b -> {
            sum[0] += b.rttSum;
            sum[1] += b.rttCount;
        });
        return sum[1] == 0 ? Double.NaN : sum[0] / sum[1];
    }

    /**
     * Zuletzt gemessene RTT-Probe.
     *
     * @return RTT in ms oder {@code NaN}
     */
    public double lastRttMillis() {
        return Double.longBitsToDouble(lastRttMillisBits);
    }

    /**
     * Jitter als Standardabweichung der RTT-Proben im Fenster.
     *
     * @return Jitter in ms oder {@code NaN} ohne Probe
     */
    public double jitterMillis() {
        double[] s = new double[3];
        forWindow(b -> {
            s[0] += b.rttSum;
            s[1] += b.rttSquares;
            s[2] += b.rttCount;
        });
        if (s[2] == 0) {
            return Double.NaN;
        }
        double mean = s[0] / s[2];
        return Math.sqrt(Math.max(0, s[1] / s[2] - mean * mean));
    }

    /**
     * Verlustrate der gesendeten Pakete (ACK-basiert).
     *
     * @return Anteil {@code [0, 1]} oder {@code NaN} ohne aufgelöste Pakete
     */
    public double sendLossRate() {
        long[] s = new long[2];
        forWindow(b -> {
            s[0] += b.lost;
            s[1] += b.lost + b.acked;
        });
        return s[1] == 0 ? Double.NaN : (double) s[0] / s[1];
    }

    /**
     * Verlustrate der empfangenen Pakete (Lücken in der Sequenz).
     *
     * @return Anteil {@code [0, 1]} oder {@code NaN} ohne aufgelöste Pakete
     */
    public double receiveLossRate() {
        long[] s = new long[2];
        forWindow(b -> {
            s[0] += b.recvLost;
            s[1] += b.recvLost + b.recvOk;
        });
        return s[1] == 0 ? Double.NaN : (double) s[0] / s[1];
    }

    /**
     * Duplikatrate der empfangenen Pakete (Duplikate je eindeutigem Paket).
     *
     * @return Verhältnis oder {@code NaN} ohne Empfang
     */
    public double duplicateRate() {
        long[] s = new long[2];
        forWindow(b -> {
            s[0] += b.duplicates;
            s[1] += b.unique;
        });
        return s[1] == 0 ? Double.NaN : (double) s[0] / s[1];
    }

    /**
     * Eingehende Bandbreite im Fenster.
     *
     * @return Bytes pro Sekunde
     */
    public double inBytesPerSecond() {
        long[] s = new long[1];
        forWindow(b -> s[0] += b.inBytes);
        return rate(s[0]);
    }

    /**
     * Ausgehende Bandbreite im Fenster.
     *
     * @return Bytes pro Sekunde
     */
    public double outBytesPerSecond() {
        long[] s = new long[1];
        forWindow(b -> s[0] += b.outBytes);
        return rate(s[0]);
    }

    private double rate(long bytes) {
        if (startMillis == Long.MIN_VALUE) {
            return 0;
        }
        long cur = Math.floorDiv(lastNow, config.bucketMillis());
        long windowStart = (cur - bucketCount + 1) * config.bucketMillis();
        long span = lastNow - Math.max(windowStart, startMillis);
        return span <= 0 ? 0 : bytes * 1000.0 / span;
    }

    /**
     * Gesamtzahl gesendeter Pakete seit Beginn.
     *
     * @return Anzahl
     */
    public long totalSent() {
        return totalSent;
    }

    /**
     * Gesamtzahl bestätigter Pakete seit Beginn.
     *
     * @return Anzahl
     */
    public long totalAcked() {
        return totalAcked;
    }

    /**
     * Gesamtzahl als verloren gewerteter gesendeter Pakete seit Beginn.
     *
     * @return Anzahl
     */
    public long totalLost() {
        return totalLost;
    }

    /**
     * Gesamtzahl empfangener Pakete (inkl. Duplikate) seit Beginn.
     *
     * @return Anzahl
     */
    public long totalReceived() {
        return totalReceived;
    }

    /**
     * Gesamtzahl erkannter Duplikate seit Beginn.
     *
     * @return Anzahl
     */
    public long totalDuplicates() {
        return totalDuplicates;
    }

    /**
     * Konfiguration dieser Statistik.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }
}
