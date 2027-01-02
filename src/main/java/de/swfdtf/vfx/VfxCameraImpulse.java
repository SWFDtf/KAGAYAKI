package de.swfdtf.vfx;

import java.util.Objects;

/**
 * Kopplung von VFX-Ereignissen an Kamera-Impulse und Post-Effekte (Chromatik, Vignette) mit Distanzabfall
 * ({@code #4958}).
 *
 * <p>Im Modus {@link Falloff#INVERSE_DISTANCE} halbiert sich die Impulsstärke exakt bei Verdopplung der Distanz
 * zur Effektquelle.</p>
 */
public final class VfxCameraImpulse {

    /**
     * Distanzabfall-Gesetz.
     */
    public enum Falloff {
        /** Reziprok zur Distanz ({@code ref / d}): doppelte Distanz = halbe Stärke. */
        INVERSE_DISTANCE,
        /** Quadratisch reziprok ({@code (ref / d)²}): doppelte Distanz = Viertelstärke. */
        INVERSE_SQUARE,
        /** Linear zwischen Referenzdistanz und Maximalradius. */
        LINEAR
    }

    /**
     * Berechnete Kamera- und Post-Effekt-Antwort an einer Listener-Position.
     *
     * @param impulseStrength gedämpfte Kamera-Impulsstärke
     * @param chromaticAberration gedämpfte chromatische Aberration
     * @param vignetteIntensity gedämpfte Vignetten-Stärke
     * @param distance gemessene Distanz zur Quelle
     */
    public record Sample(float impulseStrength, float chromaticAberration,
                         float vignetteIntensity, float distance) {
    }

    private final float baseImpulse;
    private final float baseChromatic;
    private final float baseVignette;
    private final float referenceDistance;
    private final float maxDistance;
    private final Falloff falloff;

    /**
     * Erzeugt eine Impuls-Definition mit reziprokem Distanzabfall ({@code 1/d}).
     *
     * @param baseImpulse Impulsstärke bei {@code referenceDistance} (&ge; 0)
     * @param baseChromatic chromatische Aberration bei {@code referenceDistance} (&ge; 0)
     * @param baseVignette Vignette bei {@code referenceDistance} (&ge; 0)
     * @param referenceDistance Referenzdistanz (&gt; 0)
     */
    public VfxCameraImpulse(float baseImpulse, float baseChromatic, float baseVignette, float referenceDistance) {
        this(baseImpulse, baseChromatic, baseVignette, referenceDistance, Float.POSITIVE_INFINITY,
                Falloff.INVERSE_DISTANCE);
    }

    /**
     * Erzeugt eine vollständig konfigurierbare Impuls-Definition.
     *
     * @param baseImpulse Impulsstärke (&ge; 0)
     * @param baseChromatic chromatische Aberration (&ge; 0)
     * @param baseVignette Vignetten-Stärke (&ge; 0)
     * @param referenceDistance Referenzdistanz (&gt; 0)
     * @param maxDistance Maximalradius (&gt; {@code referenceDistance} oder unendlich)
     * @param falloff Abfallfunktion
     */
    public VfxCameraImpulse(float baseImpulse, float baseChromatic, float baseVignette,
                            float referenceDistance, float maxDistance, Falloff falloff) {
        if (!(baseImpulse >= 0f) || !(baseChromatic >= 0f) || !(baseVignette >= 0f)
                || !(referenceDistance > 0f) || !(maxDistance > referenceDistance)) {
            throw new IllegalArgumentException("Ungültige VfxCameraImpulse-Parameter");
        }
        this.baseImpulse = baseImpulse;
        this.baseChromatic = baseChromatic;
        this.baseVignette = baseVignette;
        this.referenceDistance = referenceDistance;
        this.maxDistance = maxDistance;
        this.falloff = Objects.requireNonNull(falloff, "falloff");
    }

    /**
     * Berechnet den Dämpfungsfaktor in {@code [0, 1]} für eine gegebene Distanz.
     *
     * @param distance Distanz in Metern (&ge; 0)
     * @return Dämpfungsfaktor
     */
    public float attenuation(float distance) {
        float d = Math.max(0f, distance);
        if (d <= referenceDistance) {
            return 1f;
        }
        if (d >= maxDistance) {
            return 0f;
        }
        return switch (falloff) {
            case INVERSE_DISTANCE -> referenceDistance / d;
            case INVERSE_SQUARE -> {
                float r = referenceDistance / d;
                yield r * r;
            }
            case LINEAR -> 1f - (d - referenceDistance) / (maxDistance - referenceDistance);
        };
    }

    /**
     * Wertet Impuls und Post-Effekte zwischen Quelle und Kamera aus.
     *
     * @param srcX Quellen-X
     * @param srcY Quellen-Y
     * @param srcZ Quellen-Z
     * @param camX Kamera-X
     * @param camY Kamera-Y
     * @param camZ Kamera-Z
     * @return gedämpfte Effektstärke
     */
    public Sample evaluate(float srcX, float srcY, float srcZ, float camX, float camY, float camZ) {
        float dx = camX - srcX;
        float dy = camY - srcY;
        float dz = camZ - srcZ;
        float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float att = attenuation(dist);
        return new Sample(baseImpulse * att, baseChromatic * att, baseVignette * att, dist);
    }
}
