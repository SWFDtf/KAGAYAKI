package de.swfdtf.graphics;

/**
 * PID-Regler für die 3D-Render-Skalierung (65 % bis 100 %) anhand gemessener GPU-Zeiten ({@code #1731}).
 * Geregelt wird der Flächenanteil ({@code Skala²}), dem die Füllkosten proportional sind. Die
 * Geschwindigkeitsform mit Klemmung verhindert Integral-Windup. Die UI bleibt immer bei 100 %.
 */
public final class PidResolutionController {

    /** Kleinste Skalierung je Achse. */
    public static final double MIN_SCALE = 0.65;

    private static final double KP = 0.15;
    private static final double KI = 0.12;
    private static final double KD = 0.02;

    private final double targetNanos;
    private double area = 1.0;
    private double e1;
    private double e2;

    /**
     * Erzeugt den Regler.
     *
     * @param targetNanos GPU-Budget je Frame
     */
    public PidResolutionController(long targetNanos) {
        if (targetNanos <= 0) {
            throw new IllegalArgumentException("targetNanos must be > 0");
        }
        this.targetNanos = targetNanos;
    }

    /**
     * Verarbeitet eine Messung (darf einige Frames alt sein).
     *
     * @param gpuNanos gemessene GPU-Zeit
     * @return neue Skalierung je Achse
     */
    public double update(long gpuNanos) {
        double error = Math.max(-1.0, (targetNanos - gpuNanos) / targetNanos);
        area += area * (KP * (error - e1) + KI * error + KD * (error - 2 * e1 + e2));
        area = Math.max(MIN_SCALE * MIN_SCALE, Math.min(1.0, area));
        e2 = e1;
        e1 = error;
        return scale();
    }

    /** {@return Skalierung je Achse} */
    public double scale() {
        return Math.sqrt(area);
    }

    /**
     * Breite bzw. Höhe des 3D-Ziels.
     *
     * @param nativeSize native Kantenlänge
     * @return skalierte Kantenlänge
     */
    public int scaled(int nativeSize) {
        return Math.max(1, (int) Math.round(nativeSize * scale()));
    }
}
