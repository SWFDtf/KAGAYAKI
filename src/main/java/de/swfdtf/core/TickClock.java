package de.swfdtf.core;

/**
 * Netzwerk-Tick-Synchronisation zwischen Client und Server ({@code #5039}).
 *
 * <p><b>Schätzung:</b> Jede Ping-Antwort liefert ({@code clientSend}, {@code clientReceive},
 * {@code serverTick}). Der Server-Tick zum Empfangszeitpunkt wird als {@code serverTick + RTT/2} geschätzt und als
 * Offset gegenüber der lokalen Uhr ({@code serverTick − localNanos / tickNanos}) gespeichert. Aus einem Fenster der
 * letzten {@value #WINDOW} Proben zählt die mit der kleinsten RTT (geringste Warteschlangen-/Jitter-Verfälschung,
 * NTP-Prinzip); dieser Wert wird zusätzlich exponentiell geglättet.</p>
 *
 * <p><b>Regelung:</b> Der Client-Tick soll dem geschätzten Server-Tick um {@code leadTicks} voraus sein (Eingabe-
 * Puffer auf dem Server). Statt den Tick zu setzen, wird nur die lokale Simulationsrate innerhalb
 * {@code ±maxRateAdjust} angepasst (P-Regler, {@code 1 %} je Tick Fehler) – es gibt also keine harten Sprünge. Nur
 * bei der ersten Probe wird der Tick initial gesetzt und bei einem Fehler über {@code resyncThresholdTicks} (z. B.
 * nach einem langen Hänger) neu synchronisiert; das zählt {@link #resyncCount()}.</p>
 *
 * <p>Nicht thread-sicher; gehört dem Simulations-Thread des Clients.</p>
 */
public final class TickClock {

    /** Größe des Min-RTT-Fensters. */
    public static final int WINDOW = 32;

    private static final double GAIN_PER_TICK_ERROR = 0.01;
    private static final double OFFSET_SMOOTHING = 0.1;

    private final double tickNanos;
    private final double leadTicks;
    private final double maxRateAdjust;
    private final double resyncThresholdTicks;
    private final double[] windowOffset = new double[WINDOW];
    private final long[] windowRtt = new long[WINDOW];
    private int windowCount;
    private int windowNext;
    private double filteredOffset;
    private boolean synced;
    private boolean started;
    private long lastNanos;
    private double tick;
    private double rateScale = 1.0;
    private long consumedTicks;
    private boolean consumeBaselineSet;
    private int resyncCount;

    /**
     * Erzeugt eine Uhr mit 2 % maximaler Ratenanpassung und Resync-Schwelle 30 Ticks.
     *
     * @param tickRateHz Server-Tickrate (&gt; 0)
     * @param leadTicks  gewünschter Vorlauf vor dem Server-Tick (Eingabepuffer, ≥ 0)
     */
    public TickClock(double tickRateHz, double leadTicks) {
        this(tickRateHz, leadTicks, 0.02, 30.0);
    }

    /**
     * Erzeugt eine Uhr.
     *
     * @param tickRateHz           Server-Tickrate (&gt; 0)
     * @param leadTicks            gewünschter Vorlauf (≥ 0)
     * @param maxRateAdjust        maximale relative Ratenänderung, z. B. {@code 0.02} (0 &lt; x &lt; 0,5)
     * @param resyncThresholdTicks Fehler, ab dem hart neu synchronisiert wird (&gt; 1)
     */
    public TickClock(double tickRateHz, double leadTicks, double maxRateAdjust, double resyncThresholdTicks) {
        if (!(tickRateHz > 0) || !(leadTicks >= 0) || !(maxRateAdjust > 0 && maxRateAdjust < 0.5)
                || !(resyncThresholdTicks > 1)) {
            throw new IllegalArgumentException("ungültige TickClock-Parameter");
        }
        this.tickNanos = 1e9 / tickRateHz;
        this.leadTicks = leadTicks;
        this.maxRateAdjust = maxRateAdjust;
        this.resyncThresholdTicks = resyncThresholdTicks;
    }

    /**
     * Verarbeitet eine Ping-Antwort des Servers.
     *
     * @param clientSendNanos    lokale Uhrzeit beim Senden des Pings
     * @param clientReceiveNanos lokale Uhrzeit beim Empfang der Antwort
     * @param serverTickAtReply  (gebrochener) Server-Tick beim Beantworten
     */
    public void onServerSample(long clientSendNanos, long clientReceiveNanos, double serverTickAtReply) {
        long rtt = clientReceiveNanos - clientSendNanos;
        if (rtt < 0) {
            return;
        }
        double serverTickAtReceive = serverTickAtReply + (rtt * 0.5) / tickNanos;
        double offset = serverTickAtReceive - clientReceiveNanos / tickNanos;
        windowOffset[windowNext] = offset;
        windowRtt[windowNext] = rtt;
        windowNext = (windowNext + 1) % WINDOW;
        windowCount = Math.min(windowCount + 1, WINDOW);
        // chronologisch von alt nach neu; bei gleicher RTT gewinnt die neuere Probe
        int best = -1;
        for (int k = 0; k < windowCount; k++) {
            int i = (windowNext - windowCount + k + WINDOW) % WINDOW;
            if (best < 0 || windowRtt[i] <= windowRtt[best]) {
                best = i;
            }
        }
        if (!synced) {
            filteredOffset = windowOffset[best];
            synced = true;
            tick = targetTick(clientReceiveNanos);
            lastNanos = clientReceiveNanos;
            started = true;
        } else {
            filteredOffset += OFFSET_SMOOTHING * (windowOffset[best] - filteredOffset);
        }
    }

    private double targetTick(long nowNanos) {
        return nowNanos / tickNanos + filteredOffset + leadTicks;
    }

    /**
     * Schreitet die Uhr bis zur lokalen Zeit {@code nowNanos} fort (einmal je Frame aufrufen).
     *
     * @param nowNanos lokale monotone Uhrzeit
     * @return aktueller (gebrochener) Client-Tick
     */
    public double advance(long nowNanos) {
        if (!started) {
            started = true;
            lastNanos = nowNanos;
            return tick;
        }
        long dt = nowNanos - lastNanos;
        lastNanos = nowNanos;
        if (dt <= 0) {
            return tick;
        }
        if (synced) {
            // Fehler gegen den nominal fortgeschriebenen Tick (sonst Ein-Frame-Vorhalt im Gleichgewicht)
            double error = targetTick(nowNanos) - (tick + dt / tickNanos);
            if (Math.abs(error) > resyncThresholdTicks) {
                tick = targetTick(nowNanos);
                rateScale = 1.0;
                resyncCount++;
                return tick;
            }
            rateScale = 1.0 + Math.max(-maxRateAdjust, Math.min(maxRateAdjust, GAIN_PER_TICK_ERROR * error));
        }
        tick += dt / tickNanos * rateScale;
        return tick;
    }

    /**
     * Liefert die Anzahl ganzer Ticks, die seit dem letzten Aufruf zu simulieren sind. Der erste Aufruf legt nur
     * die Basis fest und liefert {@code 0}.
     *
     * @return zu simulierende Ticks (≥ 0)
     */
    public long consumeTicks() {
        long whole = (long) Math.floor(tick);
        if (!consumeBaselineSet) {
            consumeBaselineSet = true;
            consumedTicks = whole;
            return 0L;
        }
        long n = Math.max(0L, whole - consumedTicks);
        consumedTicks += n;
        return n;
    }

    /**
     * Aktueller gebrochener Client-Tick.
     *
     * @return Tick
     */
    public double currentTick() {
        return tick;
    }

    /**
     * Geschätzter Server-Tick zur lokalen Zeit {@code nowNanos}.
     *
     * @param nowNanos lokale Uhrzeit
     * @return geschätzter Server-Tick
     */
    public double estimatedServerTick(long nowNanos) {
        return nowNanos / tickNanos + filteredOffset;
    }

    /**
     * Aktueller Ratenfaktor (1 = nominal).
     *
     * @return Ratenfaktor in {@code [1 − maxRateAdjust, 1 + maxRateAdjust]}
     */
    public double rateScale() {
        return rateScale;
    }

    /**
     * Maximale relative Ratenänderung.
     *
     * @return z. B. {@code 0.02}
     */
    public double maxRateAdjust() {
        return maxRateAdjust;
    }

    /**
     * Gewünschter Vorlauf.
     *
     * @return Ticks
     */
    public double leadTicks() {
        return leadTicks;
    }

    /**
     * Gibt an, ob mindestens eine Server-Probe verarbeitet wurde.
     *
     * @return synchronisiert
     */
    public boolean synced() {
        return synced;
    }

    /**
     * Anzahl harter Neu-Synchronisationen nach der Erstsynchronisation.
     *
     * @return Anzahl
     */
    public int resyncCount() {
        return resyncCount;
    }
}
