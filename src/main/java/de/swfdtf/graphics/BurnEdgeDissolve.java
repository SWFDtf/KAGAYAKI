package de.swfdtf.graphics;

/**
 * Masken-Dissolve mit glühender Brennlinie und Aschekante ({@code #1468}). Maskenwerte unterhalb der Schwelle sind
 * verbrannt, darüber folgen Glut (Breite {@code uEdgeWidth}, HDR-Farbe {@code uEmissive}) und Asche
 * ({@code uAshWidth}, {@code uAshColor}). Bei Fortschritt 0 ist nichts, bei 1 alles verbrannt, ohne Restglut.
 * Ein HDR-Ziel (z. B. {@code RGBA16F}) erhält Werte über 1.
 */
public final class BurnEdgeDissolve {

    /** Fragment-Shader für ein vormultipliziertes Sprite und eine Maske im Rotkanal. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uSprite;
            uniform sampler2D uMask;
            uniform float uProgress;
            uniform float uEdgeWidth;
            uniform float uAshWidth;
            uniform vec3 uEmissive;
            uniform vec3 uAshColor;
            out vec4 fragColor;
            void main() {
                vec4 sprite = texture(uSprite, vUv);
                float m = texture(uMask, vUv).r;
                float band = uEdgeWidth + uAshWidth;
                float threshold = uProgress * (1.001 + band) - band;
                if (m < threshold) {
                    fragColor = vec4(0.0);
                } else if (m < threshold + uEdgeWidth) {
                    fragColor = vec4(uEmissive * sprite.a, sprite.a);
                } else if (m < threshold + band) {
                    float k = (m - threshold - uEdgeWidth) / uAshWidth;
                    fragColor = vec4(mix(uAshColor * sprite.a, sprite.rgb, k), sprite.a);
                } else {
                    fragColor = sprite;
                }
            }
            """;

    /** Bereich eines Pixels. */
    public enum Zone {
        /** Verbrannt. */
        BURNED,
        /** Glutlinie. */
        EMBER,
        /** Asche. */
        ASH,
        /** Unberührt. */
        INTACT
    }

    private BurnEdgeDissolve() {
    }

    /**
     * CPU-Referenz der Zonenwahl.
     *
     * @param mask      Maskenwert in {@code [0, 1]}
     * @param progress  Fortschritt in {@code [0, 1]}
     * @param edgeWidth Glutbreite in Maskeneinheiten
     * @param ashWidth  Aschebreite in Maskeneinheiten
     * @return Zone
     */
    public static Zone zone(float mask, float progress, float edgeWidth, float ashWidth) {
        float band = edgeWidth + ashWidth;
        float threshold = progress * (1.001f + band) - band;
        if (mask < threshold) {
            return Zone.BURNED;
        }
        if (mask < threshold + edgeWidth) {
            return Zone.EMBER;
        }
        return mask < threshold + band ? Zone.ASH : Zone.INTACT;
    }
}
