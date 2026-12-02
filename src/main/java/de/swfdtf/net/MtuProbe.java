package de.swfdtf.net;

import java.util.Objects;
import java.util.function.IntConsumer;

/**
 * Path-MTU-Discovery per Probe-Paketen ({@code #5031}): ermittelt die größte Paketgröße, die ohne IP-Fragmentierung
 * (Don't-Fragment-Semantik) durch den Pfad passt, und meldet sie als Fragmentierungsgrenze, z. B. für
 * {@link MessageFragmenter#setMaxPacketSize(int)}.
 *
 * <p><b>Verfahren:</b> Die Gegenstelle (dieselbe Klasse in der Responder-Rolle, jeder {@link #update(long)}-Aufruf
 * beantwortet eingehende Probes) schickt für jedes {@code PROBE}-Paket ({@code u8 0xF3 · u16 id}, aufgefüllt auf die
 * Probe-Größe) ein kleines {@code ECHO} ({@code u8 0xF4 · u16 id · u16 Größe}). Der Prober testet zuerst die
 * Obergrenze ({@link Config#maxMtu()}) und halbiert danach das Intervall zwischen letzter bestätigter Größe und
 * kleinster verworfener Größe bis auf die Auflösung 1 Byte. Eine Größe gilt als zu groß, wenn
 * {@link Config#attempts()} Probes hintereinander innerhalb von {@link Config#timeoutMillis()} unbeantwortet blieben;
 * zufälliger Verlust kann das Ergebnis daher nur nach unten verfälschen (sicher), nie nach oben.</p>
 *
 * <p>Der Probe-Verkehr läuft über einen eigenen {@link DatagramLink} (derselbe Pfad wie die Nutzdaten, z. B. ein
 * zweiter Port); {@link #restart(long)} startet die Suche neu, etwa nach Pfadwechsel oder Blackhole-Verdacht.
 * Nicht thread-sicher.</p>
 */
public final class MtuProbe {

    /** IPv4-Header (20) plus UDP-Header (8) in Bytes. */
    public static final int IPV4_UDP_OVERHEAD = 28;

    /** IPv6-Header (40) plus UDP-Header (8) in Bytes. */
    public static final int IPV6_UDP_OVERHEAD = 48;

    private static final int TYPE_PROBE = 0xF3;
    private static final int TYPE_ECHO = 0xF4;
    private static final int MIN_PROBE_PAYLOAD = 3;

    /**
     * Konfiguration.
     *
     * @param minMtu        als sicher angenommene Untergrenze (IP-Größe; IPv4-Minimum 576, IPv6-Minimum 1280)
     * @param maxMtu        Obergrenze der Suche (IP-Größe, z. B. 1500 für Ethernet)
     * @param timeoutMillis Wartezeit je Probe
     * @param attempts      Probes je Größe, bevor sie als zu groß gilt
     * @param ipOverhead    IP- plus UDP-Header in Bytes ({@link #IPV4_UDP_OVERHEAD} bzw. {@link #IPV6_UDP_OVERHEAD})
     */
    public record Config(int minMtu, int maxMtu, long timeoutMillis, int attempts, int ipOverhead) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Config {
            if (ipOverhead < 28 || minMtu < ipOverhead + MIN_PROBE_PAYLOAD || maxMtu < minMtu || maxMtu > 65_535
                    || timeoutMillis < 1 || attempts < 1) {
                throw new IllegalArgumentException("Ungültige MTU-Probe-Konfiguration");
            }
        }

        /**
         * Standard: IPv4, Suche in {@code [576, 1500]}, 200 ms, 3 Versuche.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(576, 1500, 200, 3, IPV4_UDP_OVERHEAD);
        }
    }

    private final DatagramLink link;
    private final Config config;
    private final IntConsumer onChange;
    private final byte[] receiveBuffer;
    private final byte[] sendBuffer;
    private boolean searching;
    private int good;
    private int bad;
    private int candidate;
    private int attempt;
    private int probeId;
    private long sentAt;
    private long probesSent;
    private long echoesSent;
    private int reported;

    /**
     * Erzeugt eine Probe; vor {@link #start(long)} arbeitet sie nur als Responder.
     *
     * @param link     Link zur Gegenstelle
     * @param config   Konfiguration
     * @param onChange Empfänger der gültigen Nutzdatengröße je Änderung ({@link #maxPacketBytes()}), darf
     *                 {@code null} sein
     */
    public MtuProbe(DatagramLink link, Config config, IntConsumer onChange) {
        this.link = Objects.requireNonNull(link, "link");
        this.config = Objects.requireNonNull(config, "config");
        this.onChange = onChange;
        this.receiveBuffer = new byte[config.maxMtu()];
        this.sendBuffer = new byte[config.maxMtu()];
        this.good = config.minMtu();
        this.reported = good;
    }

    /**
     * Startet die Suche (nur der Prober-Seite aufrufen).
     *
     * @param nowMillis aktuelle Zeit
     */
    public void start(long nowMillis) {
        good = config.minMtu();
        bad = config.maxMtu() + 1;
        candidate = config.maxMtu();
        searching = true;
        sendProbe(nowMillis, true);
    }

    /**
     * Startet die Suche neu (z. B. nach Pfadwechsel); setzt das Ergebnis zunächst auf die Untergrenze zurück.
     *
     * @param nowMillis aktuelle Zeit
     */
    public void restart(long nowMillis) {
        report(config.minMtu());
        start(nowMillis);
    }

    /**
     * Verarbeitet eingehende Pakete (Responder-Rolle und Echos) und treibt die Suche voran.
     *
     * @param nowMillis aktuelle Zeit
     */
    public void update(long nowMillis) {
        int length;
        while ((length = link.receive(receiveBuffer, nowMillis)) >= 0) {
            if (length < MIN_PROBE_PAYLOAD) {
                continue;
            }
            int type = receiveBuffer[0] & 0xFF;
            int id = ((receiveBuffer[1] & 0xFF) << 8) | (receiveBuffer[2] & 0xFF);
            if (type == TYPE_PROBE) {
                sendBuffer[0] = (byte) TYPE_ECHO;
                sendBuffer[1] = (byte) (id >>> 8);
                sendBuffer[2] = (byte) id;
                int ip = length + config.ipOverhead();
                sendBuffer[3] = (byte) (ip >>> 8);
                sendBuffer[4] = (byte) ip;
                link.send(sendBuffer, 5, nowMillis);
                echoesSent++;
            } else if (type == TYPE_ECHO && searching && length >= 5 && id == probeId) {
                onSuccess(nowMillis);
            }
        }
        if (searching && nowMillis - sentAt >= config.timeoutMillis()) {
            if (attempt + 1 >= config.attempts()) {
                onFailure(nowMillis);
            } else {
                attempt++;
                sendProbe(nowMillis, false);
            }
        }
    }

    /**
     * Ermittelte Pfad-MTU als IP-Größe (Untergrenze, solange die Suche läuft).
     *
     * @return Bytes
     */
    public int pathMtu() {
        return good;
    }

    /**
     * Größtes unfragmentiertes UDP-Nutzdatenpaket ({@link #pathMtu()} minus IP-/UDP-Header), die Grenze für
     * {@link MessageFragmenter.Config#maxPacketSize()}.
     *
     * @return Bytes
     */
    public int maxPacketBytes() {
        return good - config.ipOverhead();
    }

    /**
     * Ob die Suche abgeschlossen ist.
     *
     * @return {@code true} nach Konvergenz (oder vor {@link #start(long)})
     */
    public boolean isComplete() {
        return !searching;
    }

    /**
     * Anzahl gesendeter Probe-Pakete (inkl. Wiederholungen).
     *
     * @return Anzahl
     */
    public long probesSent() {
        return probesSent;
    }

    /**
     * Anzahl beantworteter Probes (Responder-Rolle).
     *
     * @return Anzahl
     */
    public long echoesSent() {
        return echoesSent;
    }

    private void onSuccess(long nowMillis) {
        good = candidate;
        report(good);
        next(nowMillis);
    }

    private void onFailure(long nowMillis) {
        bad = candidate;
        next(nowMillis);
    }

    private void next(long nowMillis) {
        if (bad - good <= 1) {
            searching = false;
            return;
        }
        candidate = (good + bad) / 2;
        sendProbe(nowMillis, true);
    }

    private void sendProbe(long nowMillis, boolean fresh) {
        if (fresh) {
            attempt = 0;
            probeId = (probeId + 1) & 0xFFFF;
        }
        int payload = candidate - config.ipOverhead();
        sendBuffer[0] = (byte) TYPE_PROBE;
        sendBuffer[1] = (byte) (probeId >>> 8);
        sendBuffer[2] = (byte) probeId;
        for (int i = MIN_PROBE_PAYLOAD; i < payload; i++) {
            sendBuffer[i] = 0;
        }
        link.send(sendBuffer, payload, nowMillis);
        probesSent++;
        sentAt = nowMillis;
    }

    private void report(int mtu) {
        if (mtu != reported) {
            reported = mtu;
            if (onChange != null) {
                onChange.accept(mtu - config.ipOverhead());
            }
        }
    }
}
