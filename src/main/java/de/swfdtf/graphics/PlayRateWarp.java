package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Kombiniert Playrate-Skalierung innerhalb fester Grenzen mit {@link StrideWarper} ({@code #4912}).
 *
 * <p>Bestimmt zunächst den geklemmten Wiedergabefaktor {@code playRate = clamp(actualSpeed / clipSpeed, min, max)}.
 * Den verbleibenden Geschwindigkeitsanteil {@code actualSpeed / playRate} gibt die Klasse an den
 * {@link StrideWarper} weiter, sodass das Produkt aus Playrate und Schrittweite exakt dem Verhältnis
 * {@code actualSpeed / clipSpeed} entspricht und Fußrutschen minimiert wird.</p>
 */
public final class PlayRateWarp {

    /**
     * Ergebnis der kombinierten Playrate- und Stride-Anpassung.
     *
     * @param playRate geklemmter Abspielgeschwindigkeitsfaktor
     * @param strideScale vom {@link StrideWarper} angewendeter Schrittweitenfaktor
     * @param residualClipSpeed effektive Zielgeschwindigkeit für den {@link StrideWarper}
     * @param combinedRatio Produkt {@code playRate * strideScale}
     */
    public record Result(float playRate, float strideScale, float residualClipSpeed, float combinedRatio) {
    }

    private final StrideWarper strideWarper;
    private final float minPlayRate;
    private final float maxPlayRate;

    /**
     * Erzeugt einen kombinierten Playrate-/Stride-Controller.
     *
     * @param strideWarper zugehöriger {@link StrideWarper}
     * @param minPlayRate minimale Abspielgeschwindigkeit (&gt; 0)
     * @param maxPlayRate maximale Abspielgeschwindigkeit (&ge; {@code minPlayRate})
     * @throws IllegalArgumentException bei ungültigen Grenzen
     */
    public PlayRateWarp(StrideWarper strideWarper, float minPlayRate, float maxPlayRate) {
        this.strideWarper = Objects.requireNonNull(strideWarper, "strideWarper");
        if (!(minPlayRate > 0f) || !(maxPlayRate >= minPlayRate)
                || !Float.isFinite(minPlayRate) || !Float.isFinite(maxPlayRate)) {
            throw new IllegalArgumentException("Ungültige Playrate-Grenzen");
        }
        this.minPlayRate = minPlayRate;
        this.maxPlayRate = maxPlayRate;
    }

    /**
     * Berechnet den geklemmten Wiedergabefaktor für das Verhältnis {@code actualSpeed / clipSpeed}.
     *
     * @param clipSpeed Geschwindigkeit des Clips in m/s
     * @param actualSpeed tatsächliche Charaktergeschwindigkeit in m/s
     * @return geklemmter Playrate-Faktor
     */
    public float computePlayRate(float clipSpeed, float actualSpeed) {
        if (!(clipSpeed > 1e-4f) || !(actualSpeed > 0f)) {
            return 1f;
        }
        float raw = actualSpeed / clipSpeed;
        return Math.max(minPlayRate, Math.min(maxPlayRate, raw));
    }

    /**
     * Berechnet Playrate und wendet den Restanteil per {@link StrideWarper} auf die Pose an.
     *
     * @param pose Pose-Puffer (wird in-place verändert)
     * @param poseIndex Index der Pose
     * @param clipSpeed Geschwindigkeit des Clips in m/s
     * @param actualSpeed tatsächliche Geschwindigkeit in m/s
     * @param clipDirX Vorwärtsrichtung X des Clips
     * @param clipDirZ Vorwärtsrichtung Z des Clips
     * @param moveDirX Bewegungsrichtung X im Modellraum
     * @param moveDirZ Bewegungsrichtung Z im Modellraum
     * @param groundY Bodenhöhe im Modellraum
     * @return Ergebnis mit Playrate, Stride-Faktor und Gesamtfaktor
     */
    public Result apply(PoseBuffer pose, int poseIndex, float clipSpeed, float actualSpeed,
                        float clipDirX, float clipDirZ, float moveDirX, float moveDirZ, float groundY) {
        Objects.requireNonNull(pose, "pose");
        float playRate = computePlayRate(clipSpeed, actualSpeed);
        float residualSpeed = actualSpeed / playRate;
        float strideScale = strideWarper.warp(pose, poseIndex, clipSpeed, residualSpeed,
                clipDirX, clipDirZ, moveDirX, moveDirZ, groundY);
        return new Result(playRate, strideScale, residualSpeed, playRate * strideScale);
    }

    /**
     * Liefert die minimale Playrate.
     *
     * @return minimale Playrate
     */
    public float minPlayRate() {
        return minPlayRate;
    }

    /**
     * Liefert die maximale Playrate.
     *
     * @return maximale Playrate
     */
    public float maxPlayRate() {
        return maxPlayRate;
    }
}
