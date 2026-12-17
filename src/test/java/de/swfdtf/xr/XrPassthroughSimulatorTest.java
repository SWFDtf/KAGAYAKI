package de.swfdtf.xr;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #6034}: Figur erscheint im Passthrough-Simulator mit transparentem Hintergrund; Figuren und
 * Textbox werden über die reale Umgebung eingeblendet.
 */
class XrPassthroughSimulatorTest {

    private static final int WIDTH = 64;
    private static final int HEIGHT = 48;
    private static final int FIGURE_COLOR = 0xFFFF8040;
    private static final int TEXTBOX_COLOR = 0x80FFFFFF;
    private static final int FIG_X = 10;
    private static final int FIG_Y = 8;
    private static final int FIG_W = 12;
    private static final int FIG_H = 20;
    private static final int BOX_X = 2;
    private static final int BOX_Y = 40;
    private static final int BOX_W = 30;
    private static final int BOX_H = 6;

    /** Figur: undurchsichtiges Rechteck, dessen zwei Ecken transparent sind (Alpha 0). */
    private static XrPassthroughLayer figure() {
        int[] px = new int[FIG_W * FIG_H];
        for (int y = 0; y < FIG_H; y++) {
            for (int x = 0; x < FIG_W; x++) {
                boolean corner = (x == 0 || x == FIG_W - 1) && (y == 0 || y == FIG_H - 1);
                px[y * FIG_W + x] = corner ? 0 : FIGURE_COLOR;
            }
        }
        return new XrPassthroughLayer("figur", FIG_W, FIG_H, px, FIG_X, FIG_Y);
    }

    /** Textbox: halbtransparentes weißes Feld. */
    private static XrPassthroughLayer textbox() {
        int[] px = new int[BOX_W * BOX_H];
        Arrays.fill(px, TEXTBOX_COLOR);
        return new XrPassthroughLayer("textbox", BOX_W, BOX_H, px, BOX_X, BOX_Y);
    }

    /** Simuliertes Kamerabild: deterministisch gemusterte, vollständig undurchsichtige Umgebung. */
    private static int[] environment() {
        int[] env = new int[WIDTH * HEIGHT];
        for (int i = 0; i < env.length; i++) {
            env[i] = 0xFF000000 | ((i * 37) & 0xFFFFFF);
        }
        return env;
    }

    private static boolean inFigure(int x, int y) {
        return x >= FIG_X && x < FIG_X + FIG_W && y >= FIG_Y && y < FIG_Y + FIG_H;
    }

    private static boolean inTextbox(int x, int y) {
        return x >= BOX_X && x < BOX_X + BOX_W && y >= BOX_Y && y < BOX_Y + BOX_H;
    }

    private static boolean figureCorner(int x, int y) {
        boolean cornerX = x == FIG_X || x == FIG_X + FIG_W - 1;
        boolean cornerY = y == FIG_Y || y == FIG_Y + FIG_H - 1;
        return cornerX && cornerY;
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void figureAppearsOnTransparentBackground() {
        XrPassthroughSimulator sim = new XrPassthroughSimulator(WIDTH, HEIGHT);
        sim.addLayer(figure());
        int[] overlay = sim.renderOverlay();
        int opaque = 0;
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int p = overlay[y * WIDTH + x];
                if (inFigure(x, y) && !figureCorner(x, y)) {
                    assertEquals(FIGURE_COLOR, p, "Figurpixel " + x + "," + y);
                    opaque++;
                } else {
                    assertEquals(0, p >>> 24, "Hintergrund muss transparent sein bei " + x + "," + y);
                }
            }
        }
        assertEquals(FIG_W * FIG_H - 4, opaque, "vier Eckpixel der Figur sind transparent");
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void figureIsCompositedOverEnvironmentAndBackgroundStaysEnvironment() {
        XrPassthroughSimulator sim = new XrPassthroughSimulator(WIDTH, HEIGHT);
        sim.addLayer(figure());
        int[] env = environment();
        int[] out = sim.composite(env);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int i = y * WIDTH + x;
                if (inFigure(x, y) && !figureCorner(x, y)) {
                    assertEquals(FIGURE_COLOR, out[i], "Figur sichtbar bei " + x + "," + y);
                } else {
                    assertEquals(env[i], out[i], "Umgebung durchscheinend bei " + x + "," + y);
                }
            }
        }
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void textboxBlendsOverEnvironmentWithItsAlpha() {
        XrPassthroughSimulator sim = new XrPassthroughSimulator(WIDTH, HEIGHT);
        sim.addLayer(figure());
        sim.addLayer(textbox());
        assertEquals(List.of("figur", "textbox"), sim.layers().stream().map(XrPassthroughLayer::name).toList());
        int[] env = environment();
        int[] out = sim.composite(env);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int i = y * WIDTH + x;
                if (inTextbox(x, y)) {
                    for (int shift = 0; shift <= 16; shift += 8) {
                        int d = env[i] >>> shift & 0xFF;
                        int got = out[i] >>> shift & 0xFF;
                        double expected = 255 * (128.0 / 255) + d * (1 - 128.0 / 255);
                        assertTrue(Math.abs(got - expected) <= 1.5,
                                "Textbox-Kanal " + shift + " bei " + x + "," + y + ": " + got + " ~ " + expected);
                    }
                } else if (inFigure(x, y) && !figureCorner(x, y)) {
                    assertEquals(FIGURE_COLOR, out[i]);
                } else {
                    assertEquals(env[i], out[i], "Umgebung bei " + x + "," + y);
                }
            }
        }
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void layerOutsideSurfaceIsClippedWithoutError() {
        XrPassthroughSimulator sim = new XrPassthroughSimulator(WIDTH, HEIGHT);
        sim.addLayer(new XrPassthroughLayer("randlos", 10, 10, fill(10 * 10, FIGURE_COLOR), WIDTH - 4, -5));
        int[] overlay = sim.renderOverlay();
        int visible = 0;
        for (int p : overlay) {
            if (p != 0) {
                visible++;
            }
        }
        assertEquals(4 * 5, visible);
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void invalidInputIsRejectedAndLayerPixelsAreNotShared() {
        assertThrows(IllegalArgumentException.class,
                () -> new XrPassthroughLayer("x", 2, 2, new int[3], 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new XrPassthroughLayer("x", 0, 2, new int[0], 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new XrPassthroughSimulator(0, 4));
        assertThrows(IllegalArgumentException.class,
                () -> new XrPassthroughSimulator(XrPassthroughSimulator.MAX_SIDE + 1, 4));
        XrPassthroughSimulator sim = new XrPassthroughSimulator(WIDTH, HEIGHT);
        assertThrows(IllegalArgumentException.class, () -> sim.composite(new int[5]));

        int[] src = fill(4, FIGURE_COLOR);
        XrPassthroughLayer layer = new XrPassthroughLayer("kopie", 2, 2, src, 0, 0);
        src[0] = 0;
        assertArrayEquals(fill(4, FIGURE_COLOR), layer.argb());
    }

    private static int[] fill(int n, int value) {
        int[] a = new int[n];
        Arrays.fill(a, value);
        return a;
    }
}
