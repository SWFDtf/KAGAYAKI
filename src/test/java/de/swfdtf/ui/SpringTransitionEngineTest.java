package de.swfdtf.ui;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1826}: Federphysik-Transitions und UI-State-Machine. */
class SpringTransitionEngineTest {

    private static final double TOLERANCE_PX = 1e-4;

    /** Analytische Lösung der gedämpften Schwingung (Start in Ruhe bei {@code x0}, Ziel {@code target}). */
    private static double analytic(SpringTransitionEngine.SpringParams p, double x0, double target, double t) {
        double w0 = Math.sqrt(p.stiffness() / p.mass());
        double zeta = p.damping() / (2.0 * Math.sqrt(p.stiffness() * p.mass()));
        double a = x0 - target;
        if (zeta < 1.0) {
            double wd = w0 * Math.sqrt(1.0 - zeta * zeta);
            double b = zeta * w0 * a / wd;
            return target + Math.exp(-zeta * w0 * t) * (a * Math.cos(wd * t) + b * Math.sin(wd * t));
        }
        if (zeta == 1.0) {
            return target + (a + a * w0 * t) * Math.exp(-w0 * t);
        }
        double s = w0 * Math.sqrt(zeta * zeta - 1.0);
        double r1 = -zeta * w0 + s;
        double r2 = -zeta * w0 - s;
        double c2 = -r1 * a / (r2 - r1);
        double c1 = a - c2;
        return target + c1 * Math.exp(r1 * t) + c2 * Math.exp(r2 * t);
    }

    /** Simuliert einen Hover-Übergang {@code offset_x: 0 → 100} bei {@code hz} und tastet alle 1/30 s ab. */
    private static double[] curve(SpringTransitionEngine.SpringParams params, int hz, double seconds) {
        SpringTransitionEngine engine = new SpringTransitionEngine();
        Fixed node = new Fixed();
        engine.bind(node, new SpringTransitionEngine.TransitionSpec(params)
                .set(SpringTransitionEngine.VisualState.NORMAL, "offset_x", 0.0)
                .set(SpringTransitionEngine.VisualState.FOCUSED, "offset_x", 100.0));
        node.setFocused(true);
        int samples = (int) Math.round(seconds * 30);
        double[] out = new double[samples + 1];
        int framesPerSample = hz / 30;
        int remainder = hz % 30;
        out[0] = engine.value(node, "offset_x");
        if (remainder == 0) {
            for (int s = 1; s <= samples; s++) {
                for (int f = 0; f < framesPerSample; f++) {
                    engine.update(1.0 / hz);
                }
                out[s] = engine.value(node, "offset_x");
            }
        } else {
            // 144 Hz: Frames liegen nicht auf dem 1/30-s-Raster → Vergleich am gemeinsamen 1/6-s-Raster.
            int framesPerSixth = hz / 6;
            for (int s = 1; s <= samples; s++) {
                out[s] = Double.NaN;
            }
            for (int k = 1; k * 5 <= samples; k++) {
                for (int f = 0; f < framesPerSixth; f++) {
                    engine.update(1.0 / hz);
                }
                out[k * 5] = engine.value(node, "offset_x");
            }
        }
        return out;
    }

    @Test
    void rk4CurvesAreIdenticalAtThirtySixtyAndOneFortyFourHertz() {
        SpringTransitionEngine.SpringParams[] variants = {
            SpringTransitionEngine.SpringParams.DEFAULT,
            new SpringTransitionEngine.SpringParams(300.0, 10.0, 1.0),
            new SpringTransitionEngine.SpringParams(120.0, 2.0 * Math.sqrt(120.0 * 2.0), 2.0),
            new SpringTransitionEngine.SpringParams(80.0, 40.0, 1.5)
        };
        double maxDiff = 0.0;
        for (SpringTransitionEngine.SpringParams p : variants) {
            double[] c30 = curve(p, 30, 2.0);
            double[] c60 = curve(p, 60, 2.0);
            double[] c144 = curve(p, 144, 2.0);
            for (int s = 0; s < c30.length; s++) {
                double expected = analytic(p, 0.0, 100.0, s / 30.0);
                maxDiff = Math.max(maxDiff, Math.abs(c30[s] - c60[s]));
                maxDiff = Math.max(maxDiff, Math.abs(c30[s] - expected));
                if (!Double.isNaN(c144[s])) {
                    maxDiff = Math.max(maxDiff, Math.abs(c30[s] - c144[s]));
                    maxDiff = Math.max(maxDiff, Math.abs(c144[s] - expected));
                }
            }
        }
        System.out.printf("SpringTransitionEngine: max. Abweichung 30/60/144 Hz + analytisch = %.3e px%n", maxDiff);
        assertTrue(maxDiff < TOLERANCE_PX, "Abweichung " + maxDiff + " px");
    }

    @Test
    void arbitraryFrameRatesStayOnTheTargetCurve() {
        SpringTransitionEngine.SpringParams p = SpringTransitionEngine.SpringParams.DEFAULT;
        SpringTransitionEngine engine = new SpringTransitionEngine();
        Fixed node = new Fixed();
        engine.bind(node, new SpringTransitionEngine.TransitionSpec(p).set(
                SpringTransitionEngine.VisualState.FOCUSED, "offset_x", 100.0));
        node.setFocused(true);
        double t = 0.0;
        double maxDiff = 0.0;
        for (int f = 0; f < 97; f++) {
            engine.update(1.0 / 97.0);
            t += 1.0 / 97.0;
            maxDiff = Math.max(maxDiff, Math.abs(engine.value(node, "offset_x") - analytic(p, 0, 100, t)));
        }
        assertTrue(maxDiff < TOLERANCE_PX, "97 Hz: " + maxDiff);
    }

    @Test
    void visualStatesDriveTargetsAndAlphaIsApplied() {
        SpringTransitionEngine engine = new SpringTransitionEngine();
        Fixed node = new Fixed();
        engine.bind(node, new SpringTransitionEngine.TransitionSpec(SpringTransitionEngine.SpringParams.DEFAULT)
                .set(SpringTransitionEngine.VisualState.NORMAL, "alpha", 1.0)
                .set(SpringTransitionEngine.VisualState.DISABLED, "alpha", 0.4)
                .set(SpringTransitionEngine.VisualState.FOCUSED, "scale", 1.1));
        assertEquals(SpringTransitionEngine.VisualState.NORMAL, engine.stateOf(node));
        node.setFocused(true);
        node.setEnabled(false);
        for (int i = 0; i < 180; i++) {
            engine.update(1.0 / 60.0);
        }
        assertEquals(SpringTransitionEngine.VisualState.DISABLED, engine.stateOf(node), "disabled hat Vorrang");
        assertEquals(0.4f, node.getAlpha(), 1e-3f);
        assertEquals(1.0, engine.value(node, "scale"), 1e-3, "scale fällt auf normal-Default zurück");
        node.setEnabled(true);
        for (int i = 0; i < 180; i++) {
            engine.update(1.0 / 60.0);
        }
        assertEquals(SpringTransitionEngine.VisualState.FOCUSED, engine.stateOf(node));
        assertEquals(1.1, engine.value(node, "scale"), 1e-3);
        assertEquals(1.0f, node.getAlpha(), 1e-3f);
    }

    @Test
    void transitionBlockIsParsedFromVJavaAndDrivenByTheScreen() {
        String script = """
                screen menu():
                    vbox:
                        textbutton "Start":
                            id "start"
                            transition:
                                stiffness 200
                                damping 20
                                mass 1
                                normal:
                                    scale 1.0
                                focused:
                                    scale 1.08
                                disabled:
                                    alpha 0.5
                """;
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("menu.vjava"), script);
        Screen screen = ScreenAstBuilder.build(ast.screens().get(0), null, ignored -> {
        });
        UiNode vbox = screen.getRoot().getChildren().get(0);
        TextButton button = assertInstanceOf(TextButton.class, vbox.getChildren().get(0));
        assertEquals(0, button.getChildren().size(), "transition: erzeugt kein Kind-Widget");
        SpringTransitionEngine engine = screen.getSpringTransitions();
        SpringTransitionEngine.TransitionSpec spec = engine.specOf(button);
        assertNotNull(spec);
        assertEquals(200.0, spec.params().stiffness());
        assertEquals(20.0, spec.params().damping());
        button.setEnabled(false);
        for (int i = 0; i < 120; i++) {
            screen.update(1.0 / 60.0);
        }
        assertEquals(0.5f, button.getAlpha(), 1e-3f);
    }
}
