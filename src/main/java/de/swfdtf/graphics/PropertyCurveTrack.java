package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Animations-Kurve für beliebige skalare Eigenschaften wie Material-Parameter, Lichtintensitäten oder
 * Blendshape-Gewichte ({@code #4871}).
 *
 * <p>Unterstützt Stufen-, lineare und kubische Hermite-Interpolation mit exakter Abtastung an den
 * Keyframe-Zeitpunkten und binärer Intervallsuche.</p>
 */
public final class PropertyCurveTrack {

    /** Interpolationsmodus zwischen benachbarten Keyframes. */
    public enum Interpolation {
        /** Konstanter Wert des vorherigen Keyframes bis zum nächsten. */
        STEP,
        /** Lineare Interpolation. */
        LINEAR,
        /** Kubische Hermite-Interpolation mit Ein- und Ausgangstangenten. */
        CUBIC_HERMITE
    }

    /**
     * Ein einzelner Keyframe.
     *
     * @param time Zeit in Sekunden
     * @param value Eigenschaftswert
     * @param inTangent Eingangstangente (Steigung pro Sekunde)
     * @param outTangent Ausgangstangente (Steigung pro Sekunde)
     */
    public record Keyframe(float time, float value, float inTangent, float outTangent) {
        /**
         * Erzeugt einen Keyframe ohne Tangenten (für {@link Interpolation#STEP} oder {@link Interpolation#LINEAR}).
         *
         * @param time Zeit in Sekunden
         * @param value Wert
         */
        public Keyframe(float time, float value) {
            this(time, value, 0f, 0f);
        }
    }

    private final String propertyName;
    private final Interpolation interpolation;
    private final List<Keyframe> keyframes;

    /**
     * Erzeugt eine Eigenschafts-Kurve.
     *
     * @param propertyName eindeutiger Eigenschaftsname (z. B. {@code "material.emissive"})
     * @param interpolation Interpolationsmodus
     * @param keyframes Keyframes (werden nach Zeit sortiert, mindestens 1)
     * @throws IllegalArgumentException bei leerer Liste oder doppelten Zeitpunkten
     */
    public PropertyCurveTrack(String propertyName, Interpolation interpolation, List<Keyframe> keyframes) {
        this.propertyName = Objects.requireNonNull(propertyName, "propertyName");
        this.interpolation = Objects.requireNonNull(interpolation, "interpolation");
        Objects.requireNonNull(keyframes, "keyframes");
        if (propertyName.isBlank() || keyframes.isEmpty()) {
            throw new IllegalArgumentException("propertyName und mindestens ein Keyframe sind erforderlich");
        }
        List<Keyframe> sorted = new ArrayList<>(keyframes);
        sorted.sort(Comparator.comparingDouble(Keyframe::time));
        for (int i = 1; i < sorted.size(); i++) {
            if (!(sorted.get(i).time() > sorted.get(i - 1).time())) {
                throw new IllegalArgumentException("Keyframe-Zeiten müssen streng aufsteigend sein");
            }
        }
        this.keyframes = Collections.unmodifiableList(sorted);
    }

    /**
     * Liefert den Eigenschaftsnamen.
     *
     * @return Name
     */
    public String propertyName() {
        return propertyName;
    }

    /**
     * Liefert den Interpolationsmodus.
     *
     * @return Modus
     */
    public Interpolation interpolation() {
        return interpolation;
    }

    /**
     * Liefert die sortierten Keyframes.
     *
     * @return unveränderliche Keyframe-Liste
     */
    public List<Keyframe> keyframes() {
        return keyframes;
    }

    /**
     * Wertet die Kurve zum Zeitpunkt {@code time} aus (außerhalb des Bereichs wird auf die Randwerte geklemmt).
     *
     * @param time Abfragezeit in Sekunden
     * @return interpolierter Wert
     */
    public float evaluate(float time) {
        int n = keyframes.size();
        if (time <= keyframes.get(0).time()) {
            return keyframes.get(0).value();
        }
        if (time >= keyframes.get(n - 1).time()) {
            return keyframes.get(n - 1).value();
        }
        int lo = 0;
        int hi = n - 1;
        while (lo + 1 < hi) {
            int mid = (lo + hi) >>> 1;
            if (keyframes.get(mid).time() <= time) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        Keyframe k0 = keyframes.get(lo);
        Keyframe k1 = keyframes.get(hi);
        float dt = k1.time() - k0.time();
        float u = (time - k0.time()) / dt;
        return switch (interpolation) {
            case STEP -> k0.value();
            case LINEAR -> k0.value() + (k1.value() - k0.value()) * u;
            case CUBIC_HERMITE -> {
                float u2 = u * u;
                float u3 = u2 * u;
                float h00 = 2f * u3 - 3f * u2 + 1f;
                float h10 = u3 - 2f * u2 + u;
                float h01 = -2f * u3 + 3f * u2;
                float h11 = u3 - u2;
                yield h00 * k0.value() + h10 * dt * k0.outTangent()
                        + h01 * k1.value() + h11 * dt * k1.inTangent();
            }
        };
    }

    /**
     * Tastet die Kurve synchron zu einer Frame-Nummer und Abtastrate eines {@link ClipAsset}s ab.
     *
     * @param frame Frame-Index (&ge; 0)
     * @param frameRate Abtastrate in Hz (&gt; 0)
     * @return interpolierter Wert zum Frame-Zeitpunkt {@code frame / frameRate}
     * @throws IllegalArgumentException bei ungültiger Frame-Nummer oder Rate
     */
    public float evaluateAtFrame(int frame, float frameRate) {
        if (frame < 0 || !(frameRate > 0f)) {
            throw new IllegalArgumentException("frame >= 0 und frameRate > 0 erforderlich");
        }
        return evaluate(frame / frameRate);
    }
}
