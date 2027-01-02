package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Fersen-, Ballen- und Zehen-Bodenanpassung für Schrägen und Treppenkanten ({@code #4930}).
 *
 * <p>Tastet die Bodenfunktion unter Ferse, Mittelfuß und Zehen ab. Auf stetigen Schrägen wird die Fußneigung
 * direkt an die Geländeneigung angepasst; an steilen Treppenkanten wird der Fuß ohne Durchdringung und ohne
 * Schweben über dem tragenden Stufenabschnitt ausgerichtet.</p>
 */
public final class FootRollPlanter {

    /**
     * Höhenabfrage für den Boden bzw. Treppenstufen.
     */
    @FunctionalInterface
    public interface HeightQuery {
        /**
         * Liefert die Bodenhöhe am Punkt {@code (x, z)} in Metern.
         *
         * @param x Welt-X
         * @param z Welt-Z
         * @return Bodenhöhe Y
         */
        float heightAt(float x, float z);
    }

    /**
     * Ergebnis der Fußausrichtung.
     *
     * @param soleCenterY Höhe des Fußankers über der Basis
     * @param pitchRad Nickwinkel in Radiant (positiv = Zehe höher als Ferse)
     * @param heelHeightY berechnete Fersenhöhe Y
     * @param toeHeightY berechnete Zehenhöhe Y
     * @param maxPenetration maximale Durchdringung über alle Sohlen-Abtastpunkte (&ge; 0)
     * @param minContactGap kleinster vertikaler Abstand zum Boden (&ge; 0)
     */
    public record Placement(float soleCenterY, float pitchRad, float heelHeightY, float toeHeightY,
                            float maxPenetration, float minContactGap) {
    }

    private static final int SAMPLES = 5;
    private static final float SLOPE_LINEAR_TOLERANCE = 0.005f;

    private final float heelOffset;
    private final float toeOffset;
    private final float maxPitchRad;

    /**
     * Erzeugt einen Planter mit Standard-Fußmaßen (Ferse {@code -0.08 m}, Zehe {@code +0.16 m}, max. 35°).
     */
    public FootRollPlanter() {
        this(0.08f, 0.16f, (float) Math.toRadians(35.0));
    }

    /**
     * Erzeugt einen Planter mit konfigurierbaren Sohlenmaßen.
     *
     * @param heelOffset Abstand vom Anker zur Ferse (&gt; 0)
     * @param toeOffset Abstand vom Anker zur Zehe (&gt; 0)
     * @param maxPitchRad maximaler Neigungswinkel in Radiant (&gt; 0)
     */
    public FootRollPlanter(float heelOffset, float toeOffset, float maxPitchRad) {
        if (!(heelOffset > 0f) || !(toeOffset > 0f) || !(maxPitchRad > 0f)) {
            throw new IllegalArgumentException("Ungültige FootRollPlanter-Maße");
        }
        this.heelOffset = heelOffset;
        this.toeOffset = toeOffset;
        this.maxPitchRad = maxPitchRad;
    }

    /**
     * Berechnet die durchdringungsfreie Fußlage auf Schrägen oder Treppenkanten.
     *
     * @param anchorX Fußanker X
     * @param anchorZ Fußanker Z
     * @param forwardX normierte Blick-/Fußrichtung X
     * @param forwardZ normierte Blick-/Fußrichtung Z
     * @param ground Höhenabfrage
     * @return berechnete Fußlage mit Kontaktkennzahlen
     */
    public Placement solve(float anchorX, float anchorZ, float forwardX, float forwardZ, HeightQuery ground) {
        Objects.requireNonNull(ground, "ground");
        float len = (float) Math.hypot(forwardX, forwardZ);
        float fx = len > 1e-6f ? forwardX / len : 0f;
        float fz = len > 1e-6f ? forwardZ / len : 1f;

        float soleLength = heelOffset + toeOffset;
        float[] s = new float[SAMPLES];
        float[] g = new float[SAMPLES];
        float maxGround = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < SAMPLES; i++) {
            float t = i / (float) (SAMPLES - 1);
            s[i] = t;
            float along = -heelOffset + t * soleLength;
            g[i] = ground.heightAt(anchorX + fx * along, anchorZ + fz * along);
            if (g[i] > maxGround) {
                maxGround = g[i];
            }
        }

        float hHeel = g[0];
        float hToe = g[SAMPLES - 1];
        float maxLineDev = 0f;
        for (int i = 0; i < SAMPLES; i++) {
            float line = hHeel + (hToe - hHeel) * s[i];
            maxLineDev = Math.max(maxLineDev, Math.abs(g[i] - line));
        }

        float heelY;
        float toeY;
        float pitchRad;
        if (maxLineDev <= SLOPE_LINEAR_TOLERANCE) {
            // Glatte Schräge: Fuß exakt an Geländeneigung ausrichten
            float rawPitch = (float) Math.atan2(hToe - hHeel, soleLength);
            pitchRad = Math.max(-maxPitchRad, Math.min(maxPitchRad, rawPitch));
            float rise = (float) Math.tan(pitchRad) * soleLength;
            float lift = 0f;
            float base = hHeel;
            for (int i = 0; i < SAMPLES; i++) {
                float soleY = base + rise * s[i];
                lift = Math.max(lift, g[i] - soleY);
            }
            heelY = base + lift;
            toeY = heelY + rise;
        } else {
            // Steile Treppenkante: eben auf der oberen tragenden Fläche absetzen (0 Penetration, 0 Schweben oben)
            pitchRad = 0f;
            heelY = maxGround;
            toeY = maxGround;
        }

        float maxPen = 0f;
        float minGap = Float.POSITIVE_INFINITY;
        for (int i = 0; i < SAMPLES; i++) {
            float soleY = heelY + (toeY - heelY) * s[i];
            float gap = soleY - g[i];
            if (gap < 0f) {
                maxPen = Math.max(maxPen, -gap);
            } else {
                minGap = Math.min(minGap, gap);
            }
        }
        if (!Float.isFinite(minGap)) {
            minGap = 0f;
        }
        float centerT = heelOffset / soleLength;
        float centerY = heelY + (toeY - heelY) * centerT;
        return new Placement(centerY, pitchRad, heelY, toeY, maxPen, minGap);
    }
}
