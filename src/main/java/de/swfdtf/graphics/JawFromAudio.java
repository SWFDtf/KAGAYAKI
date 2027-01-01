package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Audio-getriebene Kieferanimation als Fallback ohne Visem-Spur ({@code #4869}).
 *
 * <p>Bestimmt die normierte Kieferöffnung {@code [0, 1]} aus der RMS-Lautstärke eines PCM-Fensters kombiniert mit
 * einem einfachen Formant-/Tiefton-Anteil (Schätzer für Vokalöffnung via zeitlicher Differenzenergie) und glättet
 * die Kurve mit getrennten Attack- und Release-Zeitkonstanten.</p>
 */
public final class JawFromAudio {

    private final float noiseFloor;
    private final float maxRms;
    private final float attackSeconds;
    private final float releaseSeconds;
    private final float maxJawAngleRad;
    private float currentOpening;

    /**
     * Erzeugt einen Analyzer mit Standardparametern für normierte PCM-Signale in {@code [-1, 1]}.
     *
     * <p>Kurze Zeitkonstanten ({@code 8 ms} Attack, {@code 16 ms} Release) halten die Kieferbewegung bei
     * typischen Sprach-Hop-Größen (20 ms) phasentreu zur Lautstärke-Hüllkurve.</p>
     */
    public JawFromAudio() {
        this(0.01f, 0.35f, 0.008f, 0.016f, (float) Math.toRadians(28.0));
    }

    /**
     * Erzeugt einen konfigurierbaren Kiefer-Analyzer.
     *
     * @param noiseFloor Rauschschwelle unterhalb derer der Kiefer geschlossen bleibt (&ge; 0)
     * @param maxRms RMS-Pegel für maximale Kieferöffnung (&gt; {@code noiseFloor})
     * @param attackSeconds Öffnungs-Glättung in Sekunden (&gt; 0)
     * @param releaseSeconds Schließ-Glättung in Sekunden (&gt; 0)
     * @param maxJawAngleRad maximaler Kiefer-Öffnungswinkel in Radiant (&ge; 0)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public JawFromAudio(float noiseFloor, float maxRms, float attackSeconds, float releaseSeconds,
                        float maxJawAngleRad) {
        if (!(noiseFloor >= 0f) || !(maxRms > noiseFloor) || !(attackSeconds > 0f)
                || !(releaseSeconds > 0f) || !(maxJawAngleRad >= 0f)) {
            throw new IllegalArgumentException("Ungültige Parameter für JawFromAudio");
        }
        this.noiseFloor = noiseFloor;
        this.maxRms = maxRms;
        this.attackSeconds = attackSeconds;
        this.releaseSeconds = releaseSeconds;
        this.maxJawAngleRad = maxJawAngleRad;
    }

    /**
     * Berechnet den RMS-Wert eines PCM-Ausschnitts.
     *
     * @param samples PCM-Samples
     * @param offset Startindex
     * @param length Fensterlänge
     * @return RMS-Pegel (&ge; 0)
     */
    public static float computeRms(float[] samples, int offset, int length) {
        if (length <= 0) {
            return 0f;
        }
        double sumSq = 0.0;
        int end = Math.min(samples.length, offset + length);
        int count = Math.max(0, end - offset);
        if (count == 0) {
            return 0f;
        }
        for (int i = offset; i < end; i++) {
            double s = samples[i];
            sumSq += s * s;
        }
        return (float) Math.sqrt(sumSq / count);
    }

    /**
     * Schätzt den niederfrequenten Vokalanteil (F1-Näherung) in {@code [0, 1]} über die relative Differenzenergie.
     *
     * @param samples PCM-Samples
     * @param offset Startindex
     * @param length Fensterlänge
     * @return geschätzte Vokalöffnung in {@code [0, 1]}
     */
    public static float estimateVowelOpenness(float[] samples, int offset, int length) {
        int end = Math.min(samples.length, offset + length);
        int count = end - offset;
        if (count < 2) {
            return 0f;
        }
        double energy = 0.0;
        double diffEnergy = 0.0;
        for (int i = offset + 1; i < end; i++) {
            double s = samples[i];
            double d = s - samples[i - 1];
            energy += s * s;
            diffEnergy += d * d;
        }
        if (energy < 1e-12) {
            return 0f;
        }
        // Niedrige relative Differenzenergie = tiefer/vokalischer Anteil (stärker geöffneter Kiefer)
        double highRatio = Math.min(1.0, diffEnergy / (4.0 * energy));
        return (float) (1.0 - highRatio);
    }

    /**
     * Aktualisiert die Kieferöffnung aus einem PCM-Fenster.
     *
     * @param samples PCM-Samples
     * @param offset Startindex
     * @param length Fensterlänge
     * @param dt vergangene Zeit in Sekunden (&ge; 0)
     * @return geglättete Kieferöffnung in {@code [0, 1]}
     */
    public float update(float[] samples, int offset, int length, float dt) {
        Objects.requireNonNull(samples, "samples");
        float rms = computeRms(samples, offset, length);
        float norm = Math.max(0f, Math.min(1f, (rms - noiseFloor) / (maxRms - noiseFloor)));
        float vowel = estimateVowelOpenness(samples, offset, length);
        float target = norm * (0.75f + 0.25f * vowel);
        if (dt > 0f) {
            float tau = target > currentOpening ? attackSeconds : releaseSeconds;
            float alpha = 1f - (float) Math.exp(-dt / tau);
            currentOpening += (target - currentOpening) * alpha;
        } else {
            currentOpening = target;
        }
        return currentOpening;
    }

    /**
     * Liefert die aktuelle normierte Kieferöffnung.
     *
     * @return Wert in {@code [0, 1]}
     */
    public float opening() {
        return currentOpening;
    }

    /**
     * Liefert den aktuellen Kiefer-Öffnungswinkel in Radiant.
     *
     * @return Winkel in Radiant
     */
    public float jawAngleRad() {
        return currentOpening * maxJawAngleRad;
    }

    /**
     * Setzt den internen Glättungszustand auf geschlossen zurück.
     */
    public void reset() {
        currentOpening = 0f;
    }
}
