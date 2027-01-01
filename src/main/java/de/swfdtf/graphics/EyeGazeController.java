package de.swfdtf.graphics;

import java.util.SplittableRandom;

/**
 * Prozedurale Augenbewegung mit Sakkaden, Fixationen, Lidmitnahme und Blinzeln ({@code #4870}).
 *
 * <p>Erzeugt zufällige Blicksprünge (Sakkaden) zwischen Fixationsphasen, koppelt das obere Lid leicht an die
 * vertikale Blickrichtung (Lidmitnahme) und löst Blinzelzyklen mit konfigurierbarem Mittelwert (Standard
 * {@code 4,0 s}) aus.</p>
 */
public final class EyeGazeController {

    private final SplittableRandom random;
    private final float meanBlinkInterval;
    private final float blinkStdDev;
    private final float blinkDuration;
    private final float maxSaccadeYawRad;
    private final float maxSaccadePitchRad;
    private final float lidFollowFactor;

    private float timeToNextBlink;
    private float blinkElapsed = -1f;
    private float blinkCloseAmount;

    private float timeToNextSaccade;
    private float targetYaw;
    private float targetPitch;
    private float currentYaw;
    private float currentPitch;
    private float upperLidOffset;

    /**
     * Erzeugt einen Controller mit Standardwerten (Mittelwert Blinzelintervall {@code 4,0 s}, Streuung
     * {@code 0,8 s}).
     *
     * @param seed deterministischer RNG-Seed
     */
    public EyeGazeController(long seed) {
        this(seed, 4.0f, 0.8f, 0.18f, (float) Math.toRadians(12.0), (float) Math.toRadians(7.0), 0.35f);
    }

    /**
     * Erzeugt einen konfigurierbaren Augenbewegungs-Controller.
     *
     * @param seed deterministischer RNG-Seed
     * @param meanBlinkInterval mittleres Blinzelintervall in Sekunden (&gt; 0)
     * @param blinkStdDev Standardabweichung des Blinzelintervalls in Sekunden (&ge; 0)
     * @param blinkDuration Dauer eines vollständigen Blinzelns in Sekunden (&gt; 0)
     * @param maxSaccadeYawRad maximaler horizontaler Sakkadenwinkel in Radiant (&ge; 0)
     * @param maxSaccadePitchRad maximaler vertikaler Sakkadenwinkel in Radiant (&ge; 0)
     * @param lidFollowFactor Stärke der Lidmitnahme bei vertikaler Blickbewegung
     * @throws IllegalArgumentException bei ungültigen Zeit- oder Winkelwerten
     */
    public EyeGazeController(long seed, float meanBlinkInterval, float blinkStdDev, float blinkDuration,
                             float maxSaccadeYawRad, float maxSaccadePitchRad, float lidFollowFactor) {
        if (!(meanBlinkInterval > 0f) || !(blinkStdDev >= 0f) || !(blinkDuration > 0f)
                || !(maxSaccadeYawRad >= 0f) || !(maxSaccadePitchRad >= 0f)) {
            throw new IllegalArgumentException("Ungültige EyeGazeController-Parameter");
        }
        this.random = new SplittableRandom(seed);
        this.meanBlinkInterval = meanBlinkInterval;
        this.blinkStdDev = blinkStdDev;
        this.blinkDuration = blinkDuration;
        this.maxSaccadeYawRad = maxSaccadeYawRad;
        this.maxSaccadePitchRad = maxSaccadePitchRad;
        this.lidFollowFactor = lidFollowFactor;
        this.timeToNextBlink = sampleBlinkInterval();
        this.timeToNextSaccade = sampleFixationDuration();
    }

    /**
     * Schreitet Blinzel-, Sakkaden- und Lidmitnahme-Simulation um {@code dt} Sekunden fort.
     *
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     * @return {@code true}, falls in diesem Schritt ein neues Blinzeln gestartet wurde
     */
    public boolean update(float dt) {
        if (!(dt > 0f)) {
            return false;
        }
        boolean blinkStarted = false;

        // Blinzelzustand fortschreiben
        if (blinkElapsed >= 0f) {
            blinkElapsed += dt;
            if (blinkElapsed >= blinkDuration) {
                blinkElapsed = -1f;
                blinkCloseAmount = 0f;
            } else {
                float u = blinkElapsed / blinkDuration;
                if (u < 0.4f) {
                    blinkCloseAmount = u / 0.4f;
                } else {
                    blinkCloseAmount = 1f - (u - 0.4f) / 0.6f;
                }
            }
        } else {
            timeToNextBlink -= dt;
            if (timeToNextBlink <= 0f) {
                blinkElapsed = 0f;
                blinkCloseAmount = 0f;
                timeToNextBlink = sampleBlinkInterval();
                blinkStarted = true;
            }
        }

        // Sakkaden und Fixationen
        timeToNextSaccade -= dt;
        if (timeToNextSaccade <= 0f) {
            targetYaw = (float) ((random.nextDouble() * 2.0 - 1.0) * maxSaccadeYawRad);
            targetPitch = (float) ((random.nextDouble() * 2.0 - 1.0) * maxSaccadePitchRad);
            timeToNextSaccade = sampleFixationDuration();
        }
        float saccadeAlpha = 1f - (float) Math.exp(-dt * 28f);
        currentYaw += (targetYaw - currentYaw) * saccadeAlpha;
        currentPitch += (targetPitch - currentPitch) * saccadeAlpha;

        // Lidmitnahme proportional zur vertikalen Blickrichtung
        upperLidOffset = Math.max(-0.35f, Math.min(0.35f, currentPitch * lidFollowFactor));
        return blinkStarted;
    }

    /**
     * Liefert die aktuelle Augenschließung durch Blinzeln in {@code [0, 1]}.
     *
     * @return {@code 0} = offen, {@code 1} = geschlossen
     */
    public float blinkClose() {
        return blinkCloseAmount;
    }

    /**
     * Liefert den horizontalen Blickwinkel (Sakkade) in Radiant.
     *
     * @return Yaw in Radiant
     */
    public float gazeYawRad() {
        return currentYaw;
    }

    /**
     * Liefert den vertikalen Blickwinkel (Sakkade) in Radiant.
     *
     * @return Pitch in Radiant
     */
    public float gazePitchRad() {
        return currentPitch;
    }

    /**
     * Liefert den vertikalen Versatz des oberen Augenlids (Lidmitnahme).
     *
     * @return Lid-Versatz
     */
    public float upperLidOffset() {
        return upperLidOffset;
    }

    private float sampleBlinkInterval() {
        double interval = meanBlinkInterval + random.nextGaussian() * blinkStdDev;
        double min = Math.max(0.5, meanBlinkInterval * 0.25);
        double max = meanBlinkInterval * 1.9;
        return (float) Math.max(min, Math.min(max, interval));
    }

    private float sampleFixationDuration() {
        return (float) (0.35 + random.nextDouble() * 1.65);
    }
}
