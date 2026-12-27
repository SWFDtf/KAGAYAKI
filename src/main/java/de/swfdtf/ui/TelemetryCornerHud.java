package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import org.lwjgl.opengl.GL11;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Kleines Telemetrie-HUD in einer Bildschirmecke ({@code #1965}): Bildrate, Frametime mit Verlaufslinie, belegter
 * Texturspeicher und Renderer. Gezeichnet wird mit Ausschnitt-Löschen und eigener 3×5-Schrift, ohne Speicher
 * anzufordern.
 */
public final class TelemetryCornerHud extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "telemetry_hud";

    private static final int SAMPLES = 60;
    private static final float WIDTH = 200.0f;
    private static final float HEIGHT = 92.0f;
    private static final float DOT = 3.0f;
    // 3×5-Zeichen, Zeile für Zeile, linkes Pixel im höchsten Bit.
    private static final String GLYPHS = "0123456789FPSMVRABGLOK.";
    private static final short[] BITS = {
        0x7B6F, 0x2C97, 0x73E7, 0x73CF, 0x5BC9, 0x79CF, 0x79EF, 0x7249, 0x7BEF, 0x7BCF,
        0x79A4, 0x7BE4, 0x79CF, 0x5FED, 0x5B6A, 0x6BAD, 0x2BED, 0x6BAE, 0x796F, 0x4927,
        0x2B6A, 0x5BAD, 0x0002};

    /** Ecke. */
    public enum Corner {
        /** Oben links. */
        TOP_LEFT,
        /** Oben rechts. */
        TOP_RIGHT,
        /** Unten links. */
        BOTTOM_LEFT,
        /** Unten rechts. */
        BOTTOM_RIGHT
    }

    private final LongSupplier textureBytes;
    private final float[] frameMillis = new float[SAMPLES];
    private final float canvasWidth;
    private final float canvasHeight;
    private Corner corner = Corner.TOP_RIGHT;
    private int next;
    private long lastNanos;

    /**
     * Erzeugt das HUD.
     *
     * @param textureBytes belegter Texturspeicher in Byte
     * @param canvasWidth  logische Breite
     * @param canvasHeight logische Höhe
     */
    public TelemetryCornerHud(LongSupplier textureBytes, float canvasWidth, float canvasHeight) {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR, false);
        this.textureBytes = Objects.requireNonNull(textureBytes, "textureBytes");
        this.canvasWidth = canvasWidth;
        this.canvasHeight = canvasHeight;
        keepUnscaled();
        setRoot(new UiNode() {
            @Override
            protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                      double elapsed) {
                draw(pipeline);
            }
        });
        setVisible(false);
    }

    /**
     * Legt die Ecke fest.
     *
     * @param value Ecke
     */
    public void setCorner(Corner value) {
        this.corner = Objects.requireNonNull(value, "corner");
    }

    /**
     * Nimmt die Dauer eines Frames auf.
     *
     * @param seconds Dauer
     */
    public void record(double seconds) {
        frameMillis[next] = (float) (seconds * 1000.0);
        next = (next + 1) % SAMPLES;
    }

    /**
     * Zeichnet das HUD in den aktuellen Framebuffer der Pipeline.
     *
     * @param pipeline Pipeline
     */
    public void draw(RenderPipeline2D pipeline) {
        RenderPipeline2D.flushPendingQuads();
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        long now = System.nanoTime();
        if (lastNanos != 0L) {
            record((now - lastNanos) * 1e-9);
        }
        lastNanos = now;
        int rows = pipeline.getOffscreenFramebuffer().getHeight();
        float scale = rows / canvasHeight;
        float x = corner == Corner.TOP_LEFT || corner == Corner.BOTTOM_LEFT ? 12.0f : canvasWidth - WIDTH - 12.0f;
        float y = corner == Corner.TOP_LEFT || corner == Corner.TOP_RIGHT ? 12.0f : canvasHeight - HEIGHT - 12.0f;
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glClearColor(0.05f, 0.06f, 0.09f, 1.0f);
        rect(rows, scale, x, y, WIDTH, HEIGHT);

        float last = frameMillis[(next + SAMPLES - 1) % SAMPLES];
        float sum = 0.0f;
        for (int i = 0; i < SAMPLES; i++) {
            sum += frameMillis[i];
        }
        GL11.glClearColor(0.94f, 0.96f, 0.98f, 1.0f);
        number(rows, scale, text(rows, scale, x + 6.0f, y + 6.0f, "FPS"), y + 6.0f,
                sum > 0.0f ? Math.round(1000.0f * SAMPLES / sum) : 0);
        number(rows, scale, text(rows, scale, x + 110.0f, y + 6.0f, "MS"), y + 6.0f, Math.round(last));
        float after = number(rows, scale, text(rows, scale, x + 6.0f, y + 28.0f, "VRAM"), y + 28.0f,
                (int) (textureBytes.getAsLong() >> 20));
        text(rows, scale, after + 4.0f, y + 28.0f, "MB");
        text(rows, scale, x + 160.0f, y + 28.0f, "GL");

        GL11.glClearColor(0.22f, 0.55f, 0.99f, 1.0f);
        for (int i = 0; i < SAMPLES; i++) {
            float h = Math.min(36.0f, frameMillis[(next + i) % SAMPLES]);
            rect(rows, scale, x + 10.0f + i * 3.0f, y + HEIGHT - 4.0f - h, 2.0f, h);
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private static void rect(int rows, float scale, float x, float y, float width, float height) {
        if (height <= 0.0f) {
            return;
        }
        // Ganze Framebuffer-Zeilen, gezählt von unten.
        GL11.glScissor(Math.round(x * scale), rows - Math.round((y + height) * scale),
                Math.max(1, Math.round(width * scale)), Math.max(1, Math.round(height * scale)));
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
    }

    private static float text(int rows, float scale, float x, float y, String value) {
        for (int i = 0; i < value.length(); i++, x += 4 * DOT) {
            glyph(rows, scale, x, y, GLYPHS.indexOf(value.charAt(i)));
        }
        return x + DOT;
    }

    private static float number(int rows, float scale, float x, float y, int value) {
        int rest = Math.max(0, value);
        int divisor = 1;
        while (rest / divisor >= 10) {
            divisor *= 10;
        }
        for (; divisor > 0; divisor /= 10, x += 4 * DOT) {
            glyph(rows, scale, x, y, rest / divisor % 10);
        }
        return x;
    }

    private static void glyph(int rows, float scale, float x, float y, int index) {
        for (int bit = 0; bit < 15; bit++) {
            if ((BITS[index] & 1 << 14 - bit) != 0) {
                rect(rows, scale, x + bit % 3 * DOT, y + bit / 3 * DOT, DOT, DOT);
            }
        }
    }
}
