package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ToneMappingPass} ({@code #1435}): Der Farbtonwinkel hochintensiver RGB-Primärlichter bleibt
 * bei Intensität 16,0 innerhalb ±3° erhalten. Farbtonwinkel = OKLab-Hue von linearem sRGB.
 */
class ToneMappingPassTest {

    private static final double INTENSITY = 16.0;
    private static final double TOLERANCE_DEG = 3.0;

    private static double hsvHue(double[] c) {
        double max = Math.max(c[0], Math.max(c[1], c[2]));
        double min = Math.min(c[0], Math.min(c[1], c[2]));
        double d = max - min;
        if (d < 1e-12) {
            return 0;
        }
        double h;
        if (max == c[0]) {
            h = ((c[1] - c[2]) / d) % 6;
        } else if (max == c[1]) {
            h = (c[2] - c[0]) / d + 2;
        } else {
            h = (c[0] - c[1]) / d + 4;
        }
        h *= 60;
        return h < 0 ? h + 360 : h;
    }

    @Test
    void primaryLightsKeepTheirHueAtIntensity16ForBothOperators() {
        double[][] primaries = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        String[] names = {"R", "G", "B"};
        for (ToneMappingPass.Operator op : ToneMappingPass.Operator.values()) {
            ToneMappingPass pass = new ToneMappingPass(op, true);
            for (int i = 0; i < 3; i++) {
                double[] in = {primaries[i][0] * INTENSITY, primaries[i][1] * INTENSITY, primaries[i][2] * INTENSITY};
                double[] out = pass.map(in[0], in[1], in[2]);
                double hIn = ToneMappingPass.oklabHueDegrees(in[0], in[1], in[2]);
                double hOut = ToneMappingPass.oklabHueDegrees(out[0], out[1], out[2]);
                double err = ToneMappingPass.hueDistanceDegrees(hIn, hOut);
                System.out.printf("[#1435] %-12s %s: Hue %.2f° -> %.2f° (Δ %.4f°), Chroma %.3f, sRGB(lin) "
                        + "%.3f/%.3f/%.3f, HSV-Hue %.1f°%n", op, names[i], hIn, hOut, err,
                        ToneMappingPass.oklabChroma(out[0], out[1], out[2]), out[0], out[1], out[2], hsvHue(out));
                assertTrue(err <= TOLERANCE_DEG, op + " " + names[i] + ": Δ-Hue " + err);
                assertTrue(ToneMappingPass.oklabChroma(out[0], out[1], out[2]) > 0.03,
                        "Primärlicht bleibt farbig: " + op + " " + names[i]);
            }
        }
    }

    @Test
    void hueIsPreservedForSecondariesAndEveryHueAcrossIntensities() {
        for (ToneMappingPass.Operator op : ToneMappingPass.Operator.values()) {
            ToneMappingPass pass = new ToneMappingPass(op, true);
            double worst = 0;
            for (int deg = 0; deg < 360; deg += 5) {
                double[] base = hsvToRgb(deg);
                for (double intensity : new double[]{1, 2, 4, 8, 16, 32}) {
                    double r = base[0] * intensity;
                    double g = base[1] * intensity;
                    double b = base[2] * intensity;
                    double[] out = pass.map(r, g, b);
                    if (ToneMappingPass.oklabChroma(out[0], out[1], out[2]) < 1e-4) {
                        continue;
                    }
                    double err = ToneMappingPass.hueDistanceDegrees(ToneMappingPass.oklabHueDegrees(r, g, b),
                            ToneMappingPass.oklabHueDegrees(out[0], out[1], out[2]));
                    worst = Math.max(worst, err);
                    assertTrue(err <= TOLERANCE_DEG, op + " hue " + deg + " x" + intensity + ": Δ " + err);
                }
            }
            System.out.printf("[#1435] %s: größte Farbtonabweichung über 72 Farbtöne × 6 Intensitäten: %.5f°%n",
                    op, worst);
        }
    }

    private static double[] hsvToRgb(double hueDeg) {
        double h = hueDeg / 60.0;
        double x = 1 - Math.abs(h % 2 - 1);
        return switch ((int) h) {
            case 0 -> new double[]{1, x, 0};
            case 1 -> new double[]{x, 1, 0};
            case 2 -> new double[]{0, 1, x};
            case 3 -> new double[]{0, x, 1};
            case 4 -> new double[]{x, 0, 1};
            default -> new double[]{1, 0, x};
        };
    }

    @Test
    void withoutHueRestorationRawAgxShiftsPrimariesBeyondTolerance() {
        ToneMappingPass raw = new ToneMappingPass(ToneMappingPass.Operator.AGX, false);
        double worst = 0;
        for (double[] p : new double[][]{{1, 0, 0}, {0, 1, 0}, {0, 0, 1}}) {
            double[] out = raw.map(p[0] * INTENSITY, p[1] * INTENSITY, p[2] * INTENSITY);
            worst = Math.max(worst, ToneMappingPass.hueDistanceDegrees(
                    ToneMappingPass.oklabHueDegrees(p[0], p[1], p[2]),
                    ToneMappingPass.oklabHueDegrees(out[0], out[1], out[2])));
        }
        assertTrue(worst > TOLERANCE_DEG, "Rohes AgX verschiebt den Farbton (Test ist empfindlich): " + worst);
    }

    @Test
    void outputIsBoundedMonotoneAndNeutralForGray() {
        for (ToneMappingPass.Operator op : ToneMappingPass.Operator.values()) {
            ToneMappingPass pass = new ToneMappingPass(op, true);
            double prev = -1;
            for (int i = 0; i <= 200; i++) {
                double x = 0.001 * Math.pow(1.06, i);
                double[] out = pass.map(x, x, x);
                for (double c : out) {
                    assertTrue(c >= 0 && c <= 1 && !Double.isNaN(c), "Wertebereich");
                }
                assertTrue(Math.abs(out[0] - out[1]) < 2e-3 && Math.abs(out[1] - out[2]) < 2e-3,
                        "Grau bleibt neutral: " + op + " x=" + x);
                assertTrue(out[1] >= prev - 1e-9, "monoton: " + op + " x=" + x);
                prev = out[1];
            }
            double mid = pass.map(0.18, 0.18, 0.18)[1];
            assertTrue(mid > 0.09 && mid < 0.30, op + ": Mittelgrau " + mid);
            assertEquals(0.0, pass.map(0, 0, 0)[0], 5e-3);
            assertTrue(pass.map(1e6, 1e6, 1e6)[1] > 0.9, "sehr hell → fast Weiß");
        }
    }

    @Test
    void fragmentShaderDeclaresBothOperatorsAndTheHueRestore() {
        assertTrue(ToneMappingPass.FRAGMENT_GLSL.startsWith("#version 330 core"));
        assertTrue(ToneMappingPass.FRAGMENT_GLSL.contains("agxContrast")
                && ToneMappingPass.FRAGMENT_GLSL.contains("acesApprox")
                && ToneMappingPass.FRAGMENT_GLSL.contains("restoreHue"));
        assertFalse(ToneMappingPass.FRAGMENT_GLSL.contains("ACES_SHOULDER"), "Konstante eingesetzt");
    }
}
