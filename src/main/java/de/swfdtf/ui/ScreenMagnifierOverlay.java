package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/**
 * Bildschirmlupe ({@code #1880}), umschaltbar mit {@code Strg+M}, mit der Maus verschiebbar, Zoom 2x bis 4x per
 * Mausrad. Als oberster Screen kopiert sie das fertige Bild (Spielfeld und UI) in ein eigenes Ziel und zeichnet
 * erst danach vergrößert zurück; die Linse ist so nie Teil ihrer eigenen Quelle.
 */
public class ScreenMagnifierOverlay extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "screen_magnifier";
    private static final int BORDER = 3;

    private final Lens lens = new Lens();
    private int framebuffer;
    private int texture;
    private int textureW;
    private int textureH;

    /** Erzeugt die ausgeschaltete Lupe. */
    public ScreenMagnifierOverlay() {
        super(SCREEN_NAME, SceneLayer.Z_SCREENS + 1000, false);
        setRoot(new Fixed());
        lens.setVisible(false);
        lens.setBounds(new Rect2f(760.0f, 390.0f, 400.0f, 300.0f));
        getRoot().addChild(lens);
        addKeyBinding(GLFW.GLFW_KEY_M, GLFW.GLFW_MOD_CONTROL, this::toggle);
    }

    /** Schaltet die Linse um. */
    public void toggle() {
        lens.setVisible(!lens.isVisible());
    }

    /**
     * Ob die Linse sichtbar ist.
     *
     * @return Zustand
     */
    public boolean isActive() {
        return lens.isVisible();
    }

    /**
     * Linsenrechteck in logischen Koordinaten.
     *
     * @return Rechteck
     */
    public Rect2f lensBounds() {
        return lens.getBounds();
    }

    /**
     * Verschiebt die Linse.
     *
     * @param x linke Kante
     * @param y obere Kante
     */
    public void moveTo(float x, float y) {
        Rect2f b = lens.getBounds();
        lens.setBounds(new Rect2f(x, y, b.width(), b.height()));
    }

    /**
     * Vergrößerung.
     *
     * @return 2 bis 4
     */
    public float zoom() {
        return lens.zoom;
    }

    /**
     * Setzt die Vergrößerung.
     *
     * @param zoom wird auf 2 bis 4 begrenzt
     */
    public void setZoom(float zoom) {
        lens.zoom = Math.clamp(zoom, 2.0f, 4.0f);
    }

    @Override
    public void layout(float logicalWidth, float logicalHeight) {
        getRoot().setBounds(new Rect2f(0.0f, 0.0f, logicalWidth, logicalHeight));
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                       double elapsedSeconds) {
        if (isVisible() && isActive() && UiRenderSupport.isPipelineReady(pipeline)) {
            magnify(pipeline.getLogicalWidth(), pipeline.getLogicalHeight());
        }
    }

    /**
     * Vergrößert im aktuell gebundenen Framebuffer (nach allen anderen Zeichenaufrufen).
     *
     * @param logicalW logische Breite des Ziels
     * @param logicalH logische Höhe des Ziels
     */
    public void magnify(int logicalW, int logicalH) {
        RenderPipeline2D.flushPendingQuads();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer vp = stack.mallocInt(4);
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, vp);
            int target = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
            int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
            boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
            float sx = vp.get(2) / (float) logicalW;
            float sy = vp.get(3) / (float) logicalH;
            Rect2f b = lens.getBounds();
            int w = Math.max(1, Math.round(b.width() * sx));
            int h = Math.max(1, Math.round(b.height() * sy));
            int x = vp.get(0) + Math.round(b.x() * sx);
            int y = vp.get(1) + vp.get(3) - Math.round(b.y() * sy) - h;
            int sw = Math.max(1, Math.round(w / lens.zoom));
            int sh = Math.max(1, Math.round(h / lens.zoom));
            int srcX = Math.clamp(x + (w - sw) / 2, vp.get(0), vp.get(0) + Math.max(0, vp.get(2) - sw));
            int srcY = Math.clamp(y + (h - sh) / 2, vp.get(1), vp.get(1) + Math.max(0, vp.get(3) - sh));
            ensureCopyTarget(sw, sh);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebuffer);
            GL30.glBlitFramebuffer(srcX, srcY, srcX + sw, srcY + sh, 0, 0, sw, sh,
                    GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, framebuffer);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target);
            frame(x, y, w, h);
            GL30.glBlitFramebuffer(0, 0, sw, sh, x, y, x + w, y + h, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            if (scissor) {
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
            }
        }
    }

    private static void frame(int x, int y, int w, int h) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var clear = stack.mallocFloat(4);
            GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, clear);
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(x - BORDER, y - BORDER, w + 2 * BORDER, h + 2 * BORDER);
            float[] rgba = ThemePalette.premultipliedRgba(ThemePalette.ACCENT_HOVER, 1.0f);
            GL11.glClearColor(rgba[0], rgba[1], rgba[2], rgba[3]);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glClearColor(clear.get(0), clear.get(1), clear.get(2), clear.get(3));
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
    }

    private void ensureCopyTarget(int w, int h) {
        if (framebuffer != 0 && w == textureW && h == textureH) {
            return;
        }
        dispose();
        int bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                (ByteBuffer) null);
        framebuffer = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebuffer);
        GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                texture, 0);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, bound);
        textureW = w;
        textureH = h;
    }

    /** Gibt das Kopierziel frei (GL-Thread). */
    public void dispose() {
        if (framebuffer != 0) {
            GL30.glDeleteFramebuffers(framebuffer);
            GL11.glDeleteTextures(texture);
            framebuffer = 0;
        }
    }

    private static final class Lens extends UiNode {
        private float zoom = 2.0f;
        private boolean dragging;
        private float grabX;
        private float grabY;

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                return false;
            }
            dragging = true;
            grabX = lx - getBounds().x();
            grabY = ly - getBounds().y();
            return true;
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            if (dragging) {
                setBounds(new Rect2f(lx - grabX, ly - grabY, getBounds().width(), getBounds().height()));
            }
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int button) {
            boolean was = dragging;
            dragging = false;
            return was;
        }

        @Override
        protected boolean onMouseScroll(float lx, float ly, double scrollY) {
            zoom = Math.clamp(zoom + (float) Math.signum(scrollY) * 0.5f, 2.0f, 4.0f);
            return true;
        }
    }
}
