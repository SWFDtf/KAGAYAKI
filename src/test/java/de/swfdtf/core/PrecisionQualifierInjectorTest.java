package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link PrecisionQualifierInjector} ({@code #5482}).
 *
 * <p>Das Akzeptanzkriterium verlangt eine Mali-Emulation; sie fehlt auf diesem Rechner. Als prüfbarer Ersatz
 * simuliert {@link #heuristicAvoidsFp16BandingOnLargeCoordinateGradient()} die {@code mediump}-Rundung (IEEE-FP16,
 * {@link Float#floatToFloat16}) auf der CPU und vergleicht mit der Desktop-Referenz (FP32). Das belegt die
 * Wirkung der Heuristik, ersetzt aber keine Messung auf Mali.</p>
 */
class PrecisionQualifierInjectorTest {

    private static final String GRADIENT_FRAGMENT = """
            #version 300 es
            in vec2 vWorldPos;
            in vec4 vColor;
            uniform float uTime;
            out vec4 fragColor;
            void main() {
                float g = smoothstep(3000.0, 3064.0, vWorldPos.x);
                fragColor = vec4(vec3(g), 1.0) * vColor;
            }
            """;

    @Test
    void addsMissingFragmentPrecisionAndMarksVaryings() {
        PrecisionQualifierInjector.Result result = PrecisionQualifierInjector.inject(GRADIENT_FRAGMENT);
        assertTrue(result.fragment());
        assertEquals("mediump", result.defaultFloatPrecision());
        assertTrue(result.source().contains("precision mediump float;"));
        assertTrue(result.source().contains("in highp vec2 vWorldPos;"));
        assertTrue(result.source().contains("in mediump vec4 vColor;"));
        assertTrue(result.source().contains("uniform highp float uTime;"));
        assertEquals(List.of("vWorldPos"), result.highpVaryings());
        assertEquals(List.of("vColor"), result.mediumpVaryings());
    }

    @Test
    void existingPrecisionAndQualifiersAreLeftAlone() {
        String src = """
                #version 300 es
                precision lowp float;
                in highp vec2 vUv;
                in mediump vec2 vOther;
                out vec4 c;
                void main() { c = vec4(vUv, vOther); }
                """;
        PrecisionQualifierInjector.Result result = PrecisionQualifierInjector.inject(src);
        assertEquals(src, result.source());
        assertEquals("", result.defaultFloatPrecision());
    }

    @Test
    void fragCoordSwitchesDefaultToHighp() {
        String src = "#version 300 es\nout vec4 c;\nvoid main() { c = vec4(gl_FragCoord.xy, 0.0, 1.0); }\n";
        assertTrue(PrecisionQualifierInjector.inject(src).source().contains("precision highp float;"));
    }

    @Test
    void varyingUsedInTextureCallGetsHighpEvenWithNeutralName() {
        String src = """
                #version 300 es
                in vec2 foo;
                uniform sampler2D s;
                out vec4 c;
                void main() { c = texture(s, foo); }
                """;
        assertTrue(PrecisionQualifierInjector.inject(src).source().contains("in highp vec2 foo;"));
    }

    @Test
    void vertexShaderOnlyQualifiesOutputsAndAddsNoFloatDefault() {
        String src = """
                #version 300 es
                layout(location = 0) in vec2 aPos;
                out vec2 vUv;
                out vec4 vTint;
                void main() { vUv = aPos; vTint = vec4(1.0); gl_Position = vec4(aPos, 0.0, 1.0); }
                """;
        PrecisionQualifierInjector.Result result = PrecisionQualifierInjector.inject(src);
        assertFalse(result.fragment());
        assertTrue(result.source().contains("out highp vec2 vUv;"));
        assertTrue(result.source().contains("out mediump vec4 vTint;"));
        assertTrue(result.source().contains("layout(location = 0) in vec2 aPos;"));
        assertFalse(result.source().contains("precision mediump float;"));
    }

    @Test
    void requiresEs300Source() {
        assertThrows(IllegalArgumentException.class,
                () -> PrecisionQualifierInjector.inject("#version 330 core\nvoid main(){}"));
    }

    @Test
    void heuristicAvoidsFp16BandingOnLargeCoordinateGradient() {
        PrecisionQualifierInjector.Result result = PrecisionQualifierInjector.inject(GRADIENT_FRAGMENT);
        boolean varyingHighp = result.highpVaryings().contains("vWorldPos");
        int reference = maxAdjacentStep(false);
        int withHeuristic = maxAdjacentStep(!varyingHighp);
        int withoutHeuristic = maxAdjacentStep(true);
        assertEquals(reference, withHeuristic, "mit Heuristik wie Desktop-Referenz");
        assertTrue(withoutHeuristic > reference, "ohne Heuristik sichtbare Stufen: " + withoutHeuristic
                + " > " + reference);
    }

    /** Größter Sprung (8-Bit-Stufen) zwischen Nachbarpixeln des Verlaufs x = 3000..3064 über 64 Pixel. */
    private static int maxAdjacentStep(boolean mediumVarying) {
        int previous = 0;
        int maxStep = 0;
        for (int px = 0; px <= 64; px++) {
            float x = 3000.0f + px;
            if (mediumVarying) {
                x = Float.float16ToFloat(Float.floatToFloat16(x));
            }
            float t = Math.max(0f, Math.min(1f, (x - 3000.0f) / 64.0f));
            float g = t * t * (3f - 2f * t);
            int level = Math.round(g * 255f);
            if (px > 0) {
                maxStep = Math.max(maxStep, Math.abs(level - previous));
            }
            previous = level;
        }
        return maxStep;
    }
}
