package de.swfdtf.graphics;

/**
 * Toon-Shading mit 1D-Rampe, MatCap und getönter Schattenfarbe ({@code #1692}).
 *
 * <p>{@code farbe = albedo · mix(schattenton, 1, rampe(N·L)) + matcap}. Die Rampe ist eine 1D-Textur (hier als
 * {@code N×1}-2D-Textur), das MatCap wird mit der View-Normale abgetastet. Ein rot-violetter Schattenton
 * verschiebt den Hautschatten warm statt ins Grau.</p>
 */
public final class ToonRampShading {

    /** GLSL-Funktion {@code toonShade(albedo, nDotL, viewNormal, shadowTint, matCapStrength)}. */
    public static final String FUNCTION_GLSL = """
            uniform sampler2D uRamp;
            uniform sampler2D uMatCap;
            vec3 toonShade(vec3 albedo, float nDotL, vec3 viewNormal, vec3 shadowTint, float matCapStrength) {
                float lit = texture(uRamp, vec2(nDotL * 0.5 + 0.5, 0.5)).r;
                vec3 matcap = texture(uMatCap, normalize(viewNormal).xy * 0.5 + 0.5).rgb;
                return albedo * mix(shadowTint, vec3(1.0), lit) + matcap * matCapStrength;
            }
            """;

    private final float[] ramp;
    private final float[] shadowTint;

    /**
     * Erzeugt das Material.
     *
     * @param ramp Helligkeitsstufen von {@code N·L = -1} bis {@code 1}, mindestens zwei
     * @param shadowTint Farbfaktor im vollen Schatten (RGB)
     */
    public ToonRampShading(float[] ramp, float[] shadowTint) {
        if (ramp.length < 2 || shadowTint.length != 3) {
            throw new IllegalArgumentException("Rampe mit 2+ Stufen und RGB-Schattenton erwartet");
        }
        this.ramp = ramp.clone();
        this.shadowTint = shadowTint.clone();
    }

    /**
     * Rampenwert mit linearer Interpolation zwischen Texelmitten (wie die GPU).
     *
     * @param nDotL Kosinus zwischen Normale und Licht
     * @return Lichtanteil
     */
    public float ramp(float nDotL) {
        float x = Math.clamp((nDotL * 0.5f + 0.5f) * ramp.length - 0.5f, 0f, ramp.length - 1f);
        int i = Math.min((int) x, ramp.length - 2);
        return ramp[i] + (ramp[i + 1] - ramp[i]) * (x - i);
    }

    /**
     * CPU-Referenz zum Shader.
     *
     * @param albedo Grundfarbe
     * @param nDotL Kosinus zwischen Normale und Licht
     * @param matCap MatCap-Farbe an der View-Normale
     * @param matCapStrength Stärke des MatCaps
     * @return Ausgabefarbe
     */
    public float[] shade(float[] albedo, float nDotL, float[] matCap, float matCapStrength) {
        float lit = ramp(nDotL);
        float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            out[i] = albedo[i] * (shadowTint[i] + (1f - shadowTint[i]) * lit) + matCap[i] * matCapStrength;
        }
        return out;
    }
}
