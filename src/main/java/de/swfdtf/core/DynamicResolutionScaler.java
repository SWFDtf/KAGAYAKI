package de.swfdtf.core;

/**
 * Dynamische Auflösungsskalierung ({@code #5480}): passt die interne Szenen-Renderauflösung anhand der gemessenen
 * GPU-Frame-Zeit an (z. B. aus {@link GpuTimestampProfiler}); UI und Text bleiben nativ.
 *
 * <p>Die Fragmentlast skaliert näherungsweise mit der Pixelzahl, also mit dem Quadrat des linearen Faktors. Aus der
 * gemessenen Zeit {@code t} bei Faktor {@code s} folgt der Zielfaktor {@code s·√(Ziel·Reserve / t)}. Verkleinern
 * geschieht sofort (Frame-Zeit-Überschreitungen sollen nicht anhalten), Vergrößern nur bei deutlichem Spielraum
 * ({@code t < Ziel·0,85}) und in kleinen Schritten, damit die Auflösung nicht flackert. Der Faktor liegt immer in
 * {@code [minScale, 1]} und wird auf Hundertstel quantisiert.</p>
 *
 * <p><b>UI nativ:</b> Die Szene wird mit {@link #sceneWidth(int)} × {@link #sceneHeight(int)} in ein Offscreen-Ziel
 * gerendert und auf die native Größe hochskaliert; UI, Textboxen und Text zeichnet die Pipeline danach mit
 * {@link #uiScale()} ({@code 1,0}) in nativer Auflösung.</p>
 */
public final class DynamicResolutionScaler {

    /** Standard-Zielzeit für 60 Hz in Nanosekunden (16,6 ms). */
    public static final long TARGET_60HZ_NANOS = 16_600_000L;

    /** Kleinster Auflösungsfaktor der Szene. */
    public static final float DEFAULT_MIN_SCALE = 0.70f;

    private static final float HEADROOM = 0.92f;
    private static final float GROW_THRESHOLD = 0.85f;
    private static final float GROW_STEP = 0.02f;

    private final long targetNanos;
    private final float minScale;
    private float scale = 1.0f;

    /** Erzeugt einen Skalierer für 60 Hz mit Untergrenze 70 %. */
    public DynamicResolutionScaler() {
        this(TARGET_60HZ_NANOS, DEFAULT_MIN_SCALE);
    }

    /**
     * Erzeugt einen Skalierer.
     *
     * @param targetNanos GPU-Frame-Zeit-Ziel in Nanosekunden ({@code > 0})
     * @param minScale    Untergrenze des linearen Faktors in {@code (0, 1]}
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public DynamicResolutionScaler(long targetNanos, float minScale) {
        if (targetNanos <= 0) {
            throw new IllegalArgumentException("targetNanos muss positiv sein");
        }
        if (!(minScale > 0f && minScale <= 1f)) {
            throw new IllegalArgumentException("minScale muss in (0, 1] liegen");
        }
        this.targetNanos = targetNanos;
        this.minScale = minScale;
    }

    /**
     * Meldet die gemessene GPU-Zeit des letzten Frames und liefert den Faktor für den nächsten.
     *
     * @param gpuFrameNanos gemessene GPU-Frame-Zeit in Nanosekunden; Werte {@code <= 0} (Messung nicht verfügbar)
     *                      lassen den Faktor unverändert
     * @return neuer linearer Auflösungsfaktor in {@code [minScale, 1]}
     */
    public float update(long gpuFrameNanos) {
        if (gpuFrameNanos <= 0) {
            return scale;
        }
        float desired = scale * (float) Math.sqrt(targetNanos * (double) HEADROOM / gpuFrameNanos);
        float next = scale;
        if (desired < scale) {
            next = desired;
        } else if (gpuFrameNanos < targetNanos * GROW_THRESHOLD) {
            next = Math.min(desired, scale + GROW_STEP);
        }
        next = Math.max(minScale, Math.min(1.0f, next));
        scale = Math.round(next * 100f) / 100f;
        return scale;
    }

    /**
     * Aktueller linearer Faktor der Szenenauflösung.
     *
     * @return Faktor in {@code [minScale, 1]}
     */
    public float scale() {
        return scale;
    }

    /**
     * Faktor für UI und Text: immer nativ.
     *
     * @return {@code 1,0}
     */
    public float uiScale() {
        return 1.0f;
    }

    /**
     * Zielzeit.
     *
     * @return Nanosekunden
     */
    public long targetNanos() {
        return targetNanos;
    }

    /**
     * Breite des Szenen-Renderziels.
     *
     * @param nativeWidth native Breite in Pixeln
     * @return skalierte Breite, mindestens 1
     */
    public int sceneWidth(int nativeWidth) {
        return Math.max(1, Math.round(nativeWidth * scale));
    }

    /**
     * Höhe des Szenen-Renderziels.
     *
     * @param nativeHeight native Höhe in Pixeln
     * @return skalierte Höhe, mindestens 1
     */
    public int sceneHeight(int nativeHeight) {
        return Math.max(1, Math.round(nativeHeight * scale));
    }
}
