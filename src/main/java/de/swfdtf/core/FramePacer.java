package de.swfdtf.core;

/**
 * Frame-Pacer mit Swap-Rückkopplung ({@code #5539}): plant Frame-Start und Swap aus gemessenen
 * Präsentationszeitpunkten, damit Bildraten unterhalb der Monitorrate auf einem festen Vielfachen der Vsync-Periode
 * laufen (40 FPS auf 120 Hz = jedes dritte Vblank).
 *
 * <p>Ablauf je Frame: bis {@link #frameStartNanos(long)} warten, rendern, {@link #recordFrameCost(long)} melden,
 * bis {@link #earliestSwapNanos()} warten, swappen, {@link #recordPresent(long)} melden. Alle Zeiten stammen aus
 * derselben monotonen Uhr in Nanosekunden. Nicht thread-sicher (Render-Thread).</p>
 */
public final class FramePacer {

    private static final long SAFETY_NANOS = 2_000_000L;
    private static final double PERIOD_GAIN = 0.05;

    private final int divisor;
    private double periodNanos;
    private long lastPresentNanos;
    private boolean presented;
    private long costNanos;
    private long targetNanos;

    /**
     * Erzeugt den Pacer.
     *
     * @param refreshHz Monitorrate, größer 0
     * @param targetFps Zielbildrate, größer 0; wird auf das nächstniedrigere Vsync-Vielfache abgerundet
     */
    public FramePacer(double refreshHz, double targetFps) {
        if (!(refreshHz > 0) || !(targetFps > 0)) {
            throw new IllegalArgumentException("Raten müssen positiv sein: " + refreshHz + " Hz, " + targetFps);
        }
        this.periodNanos = 1e9 / refreshHz;
        this.divisor = Math.max(1, (int) Math.ceil(refreshHz / targetFps - 0.01));
    }

    /**
     * Anzahl Vblanks je Frame.
     *
     * @return Teiler
     */
    public int vblanksPerFrame() {
        return divisor;
    }

    /**
     * Geschätzte Vsync-Periode.
     *
     * @return Nanosekunden
     */
    public double estimatedPeriodNanos() {
        return periodNanos;
    }

    /**
     * Plant das nächste Frame.
     *
     * @param nowNanos aktuelle Zeit
     * @return Zeitpunkt, ab dem gerendert werden soll (nie vor {@code nowNanos})
     */
    public long frameStartNanos(long nowNanos) {
        if (!presented) {
            targetNanos = nowNanos;
            return nowNanos;
        }
        long target = lastPresentNanos + Math.round(divisor * periodNanos);
        while (target < nowNanos + costNanos) {
            target += Math.round(periodNanos);
        }
        targetNanos = target;
        return Math.max(nowNanos, target - costNanos - SAFETY_NANOS);
    }

    /**
     * Frühester Swap-Zeitpunkt, damit das Frame nicht ein Vblank zu früh erscheint.
     *
     * @return Zeitpunkt (kurz nach dem Vblank vor dem Ziel)
     */
    public long earliestSwapNanos() {
        return presented ? targetNanos - Math.round(periodNanos) + SAFETY_NANOS : targetNanos;
    }

    /**
     * Meldet die Renderkosten (CPU und GPU bis zur Swap-Bereitschaft); Spitzen klingen langsam ab.
     *
     * @param nanos Dauer
     */
    public void recordFrameCost(long nanos) {
        costNanos = Math.max(nanos, costNanos - costNanos / 256);
    }

    /**
     * Meldet den gemessenen Präsentationszeitpunkt und gleicht Phase und Periode an.
     *
     * @param presentNanos Zeitpunkt
     */
    public void recordPresent(long presentNanos) {
        if (presented) {
            long delta = presentNanos - lastPresentNanos;
            long vblanks = Math.round(delta / periodNanos);
            if (vblanks >= 1 && Math.abs(delta / (double) vblanks - periodNanos) < periodNanos * 0.05) {
                periodNanos += PERIOD_GAIN * (delta / (double) vblanks - periodNanos);
            }
        }
        lastPresentNanos = presentNanos;
        presented = true;
    }
}
