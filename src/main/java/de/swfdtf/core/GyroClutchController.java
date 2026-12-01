package de.swfdtf.core;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Gyro-Ratcheting- und Clutch-Pause-Steuerung mit sanfter 40-ms-Fade-Out-Rampe ({@code #2449}).
 *
 * <p>Ermöglicht das ergonomische Auskuppeln von Gyro-Aiming per dedizierter Clutch-Taste,
 * kapazitiver Touchpad-Berührung oder Trigger-Halbzug (mit Hysterese), damit beim Umsetzen der
 * Hände kein Drift entsteht.</p>
 */
@Deterministic
public final class GyroClutchController {

    /** Standard-Fade-Out-Dauer in Sekunden (40 ms). */
    public static final double DEFAULT_FADE_OUT_SECONDS = 0.040;
    /** Standard-Fade-In-Dauer in Sekunden (40 ms). */
    public static final double DEFAULT_FADE_IN_SECONDS = 0.040;
    /** Standard-Schwellwert für Trigger-Halbzug ({@code 0..1}). */
    public static final float DEFAULT_TRIGGER_HALF_PULL = 0.45f;
    /** Standard-Hysterese für Trigger-Halbzug ({@code 0..1}). */
    public static final float DEFAULT_TRIGGER_HYSTERESIS = 0.05f;

    /**
     * Betriebsmodus der Clutch-Steuerung.
     */
    public enum ActivationMode {
        /** Aktive Quelle pausiert Gyro-Aiming (klassisches Ratcheting-Aussetzen). */
        CLUTCH_PAUSE,
        /** Gyro-Aiming ist nur aktiv, solange eine Quelle berührt/gehalten wird (z. B. Touchpad-On). */
        HOLD_TO_ENABLE,
        /** Steigende Flanke der Quelle schaltet Gyro-Pause abwechselnd ein und aus. */
        TOGGLE
    }

    /**
     * Unterstützte physische Auslösequellen.
     */
    public enum ClutchSource {
        /** Dedizierte Clutch-Taste auf Gamepad oder Tastatur. */
        DEDICATED_BUTTON,
        /** Kapazitive Berührung auf dem DualSense-/Steam-Deck-Touchpad. */
        CAPACITIVE_TOUCHPAD,
        /** Analoger Trigger-Halbzug ab Schwellwert mit Hysterese. */
        TRIGGER_HALF_PULL
    }

    /**
     * Rohzustand der ergonomischen Clutch-Eingaben in einem Frame.
     *
     * @param clutchButtonDown  ob die dedizierte Clutch-Taste gedrückt ist
     * @param touchpadTouched   ob das kapazitive Touchpad berührt wird
     * @param triggerDeflection normierte Trigger-Auslenkung in {@code [0, 1]}
     */
    public record ClutchInput(boolean clutchButtonDown, boolean touchpadTouched, float triggerDeflection) {

        /** Neutralzustand ohne aktive Auslöser. */
        public static final ClutchInput NONE = new ClutchInput(false, false, 0.0f);

        /**
         * Erzeugt einen Eingabezustand ausschließlich über die Clutch-Taste.
         *
         * @param down {@code true}, wenn Taste gedrückt
         * @return {@link ClutchInput}
         */
        public static ClutchInput button(boolean down) {
            return new ClutchInput(down, false, 0.0f);
        }

        /**
         * Erzeugt einen Eingabezustand ausschließlich über das kapazitive Touchpad.
         *
         * @param touched {@code true}, wenn berührt
         * @return {@link ClutchInput}
         */
        public static ClutchInput touchpad(boolean touched) {
            return new ClutchInput(false, touched, 0.0f);
        }

        /**
         * Erzeugt einen Eingabezustand ausschließlich über den analogen Trigger.
         *
         * @param deflection Auslenkung {@code [0, 1]}
         * @return {@link ClutchInput}
         */
        public static ClutchInput trigger(float deflection) {
            return new ClutchInput(false, false, deflection);
        }
    }

    /**
     * Gedämpftes Gyro-Kameradelta eines Frames.
     *
     * @param yawDegrees   gefilterte Gier-Drehung in Grad ({@code 0.0} im vollständig pausierten Zustand)
     * @param pitchDegrees gefilterte Nick-Drehung in Grad ({@code 0.0} im vollständig pausierten Zustand)
     * @param gain         aktueller Rampen-Faktor in {@code [0, 1]}
     * @param paused       {@code true}, wenn aktuell pausiert wird oder bereits stumm ist
     */
    public record GyroDelta(double yawDegrees, double pitchDegrees, double gain, boolean paused) {
    }

    private ActivationMode mode = ActivationMode.CLUTCH_PAUSE;
    private final EnumSet<ClutchSource> enabledSources = EnumSet.allOf(ClutchSource.class);
    private double fadeOutSeconds;
    private double fadeInSeconds;
    private float triggerHalfPullThreshold = DEFAULT_TRIGGER_HALF_PULL;
    private float triggerHysteresis = DEFAULT_TRIGGER_HYSTERESIS;

    private double rampProgress = 1.0;
    private boolean triggerLatched;
    private boolean prevSourceActive;
    private boolean togglePaused;

    /** Erzeugt einen Controller mit 40-ms-Fade-Out/Fade-In im Modus {@link ActivationMode#CLUTCH_PAUSE}. */
    public GyroClutchController() {
        this(DEFAULT_FADE_OUT_SECONDS, DEFAULT_FADE_IN_SECONDS);
    }

    /**
     * Erzeugt einen Controller mit konfigurierbaren Rampenzeiten.
     *
     * @param fadeOutSeconds Fade-Out-Dauer in Sekunden ({@code >= 0})
     * @param fadeInSeconds  Fade-In-Dauer in Sekunden ({@code >= 0})
     */
    public GyroClutchController(double fadeOutSeconds, double fadeInSeconds) {
        setFadeOutSeconds(fadeOutSeconds);
        setFadeInSeconds(fadeInSeconds);
    }

    /**
     * Wendet Clutch-Pause und sanfte Rampe auf ein vorintegriertes Gyro-Delta an.
     *
     * @param rawYawDegrees   rohes Gier-Delta des Frames in Grad
     * @param rawPitchDegrees rohes Nick-Delta des Frames in Grad
     * @param deltaSeconds    Frame-Dauer in Sekunden ({@code >= 0})
     * @param input           ergonomischer Clutch-Eingabezustand
     * @return gedämpftes {@link GyroDelta}
     */
    public GyroDelta update(
            double rawYawDegrees,
            double rawPitchDegrees,
            double deltaSeconds,
            ClutchInput input
    ) {
        Objects.requireNonNull(input, "input");
        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0.0) {
            throw new IllegalArgumentException("deltaSeconds muss >= 0 sein: " + deltaSeconds);
        }
        boolean sourceActive = evaluateSourceActive(input);
        boolean shouldPause = switch (mode) {
            case CLUTCH_PAUSE -> sourceActive;
            case HOLD_TO_ENABLE -> !sourceActive;
            case TOGGLE -> {
                if (sourceActive && !prevSourceActive) {
                    togglePaused = !togglePaused;
                }
                yield togglePaused;
            }
        };
        prevSourceActive = sourceActive;

        if (shouldPause) {
            if (fadeOutSeconds <= 0.0) {
                rampProgress = 0.0;
            } else {
                rampProgress = Math.max(0.0, rampProgress - deltaSeconds / fadeOutSeconds);
                if (rampProgress <= 1e-9) {
                    rampProgress = 0.0;
                }
            }
        } else {
            if (fadeInSeconds <= 0.0) {
                rampProgress = 1.0;
            } else {
                rampProgress = Math.min(1.0, rampProgress + deltaSeconds / fadeInSeconds);
                if (rampProgress >= 1.0 - 1e-9) {
                    rampProgress = 1.0;
                }
            }
        }

        double gain = smoothstep(rampProgress);
        double outYaw = gain == 0.0 ? 0.0 : rawYawDegrees * gain;
        double outPitch = gain == 0.0 ? 0.0 : rawPitchDegrees * gain;
        return new GyroDelta(outYaw, outPitch, gain, shouldPause);
    }

    /**
     * Skaliert rohe Winkelgeschwindigkeiten über {@link GyroRwsScaler} und wendet anschließend die
     * Clutch-Rampe an.
     *
     * @param yawDegPerSec   Gier-Winkelgeschwindigkeit in °/s
     * @param pitchDegPerSec Nick-Winkelgeschwindigkeit in °/s
     * @param deltaSeconds   Frame-Dauer in Sekunden
     * @param input          Clutch-Eingabe
     * @param scaler         RWS-Skalierer
     * @return gedämpftes {@link GyroDelta}
     */
    public GyroDelta updateRates(
            double yawDegPerSec,
            double pitchDegPerSec,
            double deltaSeconds,
            ClutchInput input,
            GyroRwsScaler scaler
    ) {
        Objects.requireNonNull(scaler, "scaler");
        double[] raw = scaler.cameraDegrees(yawDegPerSec, pitchDegPerSec, deltaSeconds);
        return update(raw[0], raw[1], deltaSeconds, input);
    }

    private boolean evaluateSourceActive(ClutchInput input) {
        boolean active = false;
        if (enabledSources.contains(ClutchSource.DEDICATED_BUTTON) && input.clutchButtonDown()) {
            active = true;
        }
        if (enabledSources.contains(ClutchSource.CAPACITIVE_TOUCHPAD) && input.touchpadTouched()) {
            active = true;
        }
        if (enabledSources.contains(ClutchSource.TRIGGER_HALF_PULL)) {
            float trig = Float.isFinite(input.triggerDeflection()) ? input.triggerDeflection() : 0.0f;
            if (!triggerLatched && trig >= triggerHalfPullThreshold) {
                triggerLatched = true;
            } else if (triggerLatched && trig < (triggerHalfPullThreshold - triggerHysteresis)) {
                triggerLatched = false;
            }
            if (triggerLatched) {
                active = true;
            }
        } else {
            triggerLatched = false;
        }
        return active;
    }

    private static double smoothstep(double t) {
        if (t <= 0.0) {
            return 0.0;
        }
        if (t >= 1.0) {
            return 1.0;
        }
        return t * t * (3.0 - 2.0 * t);
    }

    /** Setzt Rampe, Trigger-Hysterese und Toggle-Zustand zurück. */
    public void reset() {
        rampProgress = mode == ActivationMode.HOLD_TO_ENABLE ? 0.0 : 1.0;
        triggerLatched = false;
        prevSourceActive = false;
        togglePaused = false;
    }

    /**
     * Aktuelle Verstärkung in {@code [0, 1]}.
     *
     * @return aktuelles Gain
     */
    public double currentGain() {
        return smoothstep(rampProgress);
    }

    /**
     * Ob das Gyro-Delta vollständig auf {@code (0, 0)} abgeklungen ist.
     *
     * @return {@code true} bei {@code gain == 0}
     */
    public boolean isFullyMuted() {
        return rampProgress <= 0.0;
    }

    /**
     * Aktiver Betriebsmodus.
     *
     * @return {@link ActivationMode}
     */
    public ActivationMode getMode() {
        return mode;
    }

    /**
     * Setzt den Betriebsmodus und initialisiert den Startzustand passend.
     *
     * @param mode neuer Modus
     */
    public void setMode(ActivationMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
        reset();
    }

    /**
     * Konfiguriert die aktiven Auslösequellen.
     *
     * @param sources mindestens eine {@link ClutchSource}
     */
    public void setEnabledSources(Set<ClutchSource> sources) {
        Objects.requireNonNull(sources, "sources");
        if (sources.isEmpty()) {
            throw new IllegalArgumentException("Mindestens eine ClutchSource erforderlich");
        }
        enabledSources.clear();
        enabledSources.addAll(sources);
    }

    /**
     * Konfigurierte Fade-Out-Dauer in Sekunden.
     *
     * @return Fade-Out-Dauer
     */
    public double getFadeOutSeconds() {
        return fadeOutSeconds;
    }

    /**
     * Setzt die Fade-Out-Dauer in Sekunden ({@code >= 0}).
     *
     * @param fadeOutSeconds Dauer in s
     */
    public void setFadeOutSeconds(double fadeOutSeconds) {
        if (!Double.isFinite(fadeOutSeconds) || fadeOutSeconds < 0.0) {
            throw new IllegalArgumentException("fadeOutSeconds muss >= 0 sein");
        }
        this.fadeOutSeconds = fadeOutSeconds;
    }

    /**
     * Konfigurierte Fade-In-Dauer in Sekunden.
     *
     * @return Fade-In-Dauer
     */
    public double getFadeInSeconds() {
        return fadeInSeconds;
    }

    /**
     * Setzt die Fade-In-Dauer in Sekunden ({@code >= 0}).
     *
     * @param fadeInSeconds Dauer in s
     */
    public void setFadeInSeconds(double fadeInSeconds) {
        if (!Double.isFinite(fadeInSeconds) || fadeInSeconds < 0.0) {
            throw new IllegalArgumentException("fadeInSeconds muss >= 0 sein");
        }
        this.fadeInSeconds = fadeInSeconds;
    }

    /**
     * Konfiguriert Schwellwert und Hysterese für den Trigger-Halbzug.
     *
     * @param halfPullThreshold Aktivierungsschwelle in {@code (0, 1]}
     * @param hysteresis        Ausschalthysterese in {@code [0, halfPullThreshold]}
     */
    public void setTriggerHalfPull(float halfPullThreshold, float hysteresis) {
        if (!Float.isFinite(halfPullThreshold) || halfPullThreshold <= 0.0f || halfPullThreshold > 1.0f
                || !Float.isFinite(hysteresis) || hysteresis < 0.0f || hysteresis > halfPullThreshold) {
            throw new IllegalArgumentException("Ungültige Trigger-Halbzug-Parameter");
        }
        this.triggerHalfPullThreshold = halfPullThreshold;
        this.triggerHysteresis = hysteresis;
    }
}
