package de.swfdtf.gpu;

import de.swfdtf.graphics.CleanPixelRotate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GL-Akzeptanz zu {@code #1493}: 30°-Drehung eines 16x16-Sprites mit geschlossener 1-px-Kontur. */
class Ch03PixelRotateGpuTest {

    private static final int N = 16;
    private static final int W = 24;
    private static final int LINE = 0x000000FF;
    private static final int FILL = 0xFF0000FF;

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void rotatedSpritesKeepClosedSinglePixelOutlines() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, W, W, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(target, W, W);
            for (int shape = 0; shape < 4; shape++) {
                try (CleanPixelRotate rotate = new CleanPixelRotate(sprite(shape), N, N, LINE)) {
                    rotate.render(W / 2f, W / 2f, Math.toRadians(30));
                    check(GlPassSupport.read(W, W, GL11.GL_RGBA, 4), shape);
                }
            }
            gl.assertNoGlError();
        }
    }

    /** 0 = leer, 1 = Füllung, 2 = Kontur. */
    private static void check(float[] rgba, int shape) {
        int[] cell = new int[W * W];
        int lines = 0;
        int fills = 0;
        for (int i = 0; i < cell.length; i++) {
            cell[i] = rgba[i * 4 + 3] < 0.5f ? 0 : rgba[i * 4] > 0.5f ? 1 : 2;
            lines += cell[i] == 2 ? 1 : 0;
            fills += cell[i] == 1 ? 1 : 0;
        }
        assertTrue(lines > 20 && fills > 20, "Form " + shape + " sichtbar");
        boolean[] outside = new boolean[W * W];
        Deque<Integer> open = new ArrayDeque<>();
        open.push(0);
        outside[0] = true;
        while (!open.isEmpty()) {
            int p = open.pop();
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = p % W + d[0];
                int y = p / W + d[1];
                if (x >= 0 && x < W && y >= 0 && y < W && !outside[y * W + x] && cell[y * W + x] != 2) {
                    outside[y * W + x] = true;
                    open.push(y * W + x);
                }
            }
        }
        for (int y = 1; y < W - 1; y++) {
            for (int x = 1; x < W - 1; x++) {
                int p = y * W + x;
                if (cell[p] == 1) {
                    assertTrue(!outside[p], "Kontur offen, Form " + shape + " bei " + x + "," + y);
                }
                if (cell[p] == 2) {
                    int neighbours = 0;
                    for (int j = -1; j <= 1; j++) {
                        for (int i = -1; i <= 1; i++) {
                            neighbours += cell[(y + j) * W + x + i] == 2 ? 1 : 0;
                        }
                    }
                    assertTrue(neighbours >= 3, "Streupixel, Form " + shape + " bei " + x + "," + y);
                    assertEquals(false, cell[p + 1] == 2 && cell[p + W] == 2 && cell[p + W + 1] == 2,
                            "2x2-Block, Form " + shape + " bei " + x + "," + y);
                }
            }
        }
    }

    private static int[] sprite(int shape) {
        boolean[] in = new boolean[N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                in[y * N + x] = switch (shape) {
                    case 0 -> x >= 3 && x <= 12 && y >= 3 && y <= 12;
                    case 1 -> Math.abs(x - 7.5) + Math.abs(y - 7.5) <= 7;
                    case 2 -> Math.hypot(x - 7.5, y - 7.5) <= 6.3;
                    default -> x >= 2 && x <= 13 && y >= 5 && y <= 10;
                };
            }
        }
        int[] out = new int[N * N];
        for (int p = 0; p < out.length; p++) {
            if (in[p]) {
                boolean edge = p % N == 0 || p % N == N - 1 || p < N || p >= N * (N - 1)
                        || !in[p - 1] || !in[p + 1] || !in[p - N] || !in[p + N];
                out[p] = edge ? LINE : FILL;
            }
        }
        return out;
    }
}
