package de.swfdtf.graphics;

/**
 * Anisotroper GGX-Specular-Term für gebürstetes Metall, Haare und Seide ({@code #1679}).
 *
 * <p>Konvention: {@code anisotropy > 0} streckt das Glanzlicht <em>senkrecht</em> zur Tangente T (Bürststriche
 * laufen entlang T), {@code anisotropy < 0} entlang T. Mit {@code a = roughness²} gilt
 * {@code αt = a·(1 - anisotropy)} und {@code αb = a·(1 + anisotropy)}; bei {@code 0} ist der Term identisch mit dem
 * isotropen GGX aus {@link PbrLighting}.</p>
 */
public final class AnisotropicSpecular {

    /** Untere Grenze für {@code αt} und {@code αb}. */
    public static final double MIN_ALPHA = 0.002;

    /** GLSL-Baustein {@code float anisoD(float th, float bh, float nh, float roughness, float anisotropy)}. */
    public static final String GLSL = """
            float anisoD(float th, float bh, float nh, float roughness, float anisotropy) {
                float a = roughness * roughness;
                float at = max(a * (1.0 - anisotropy), 0.002);
                float ab = max(a * (1.0 + anisotropy), 0.002);
                float d = th * th / (at * at) + bh * bh / (ab * ab) + nh * nh;
                return 1.0 / (3.14159265358979 * at * ab * d * d);
            }
            """;

    private AnisotropicSpecular() {
    }

    /**
     * Normalverteilung.
     *
     * @param th         {@code dot(T, H)}
     * @param bh         {@code dot(B, H)}
     * @param nh         {@code dot(N, H)}
     * @param roughness  Rauheit {@code 0..1}
     * @param anisotropy Anisotropie {@code -1..1}
     * @return D-Wert
     * @throws IllegalArgumentException bei Anisotropie außerhalb {@code -1..1}
     */
    public static double distribution(double th, double bh, double nh, double roughness, double anisotropy) {
        if (!(anisotropy >= -1.0 && anisotropy <= 1.0)) {
            throw new IllegalArgumentException("anisotropy in -1..1 erwartet: " + anisotropy);
        }
        double a = roughness * roughness;
        double at = Math.max(a * (1.0 - anisotropy), MIN_ALPHA);
        double ab = Math.max(a * (1.0 + anisotropy), MIN_ALPHA);
        double d = th * th / (at * at) + bh * bh / (ab * ab) + nh * nh;
        return 1.0 / (Math.PI * at * ab * d * d);
    }
}
