package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Objects;

/**
 * Leselineal mit optionaler Umgebungsabdunklung ({@code #1906}). Das Band folgt der Maus und springt bei jedem
 * Zeilenwechsel des verfolgten Textes (Schreibmaschine im Dialog, {@code Alt+Auf/Ab} im Codex) mittig auf die
 * Grundlinie der aktiven Zeile.
 */
public final class ReadingRulerOverlay extends Screen {

    /** Registername. */
    public static final String SCREEN_NAME = "__reading_ruler_overlay__";
    private static final float HIGHLIGHT_ALPHA = 0.16f;

    private final Band band;
    private TextWidget source;
    private int manualLine;
    private float lastBaseline = Float.NaN;
    private String lastText = "";

    /**
     * Erzeugt das Overlay.
     *
     * @param bandHeight Bandhöhe in logischen Pixeln
     */
    public ReadingRulerOverlay(float bandHeight) {
        super(SCREEN_NAME, 600, false);
        this.band = new Band(bandHeight);
        setRoot(band);
        addKeyBinding(GLFW.GLFW_KEY_DOWN, GLFW.GLFW_MOD_ALT, () -> setActiveLine(manualLine + 1));
        addKeyBinding(GLFW.GLFW_KEY_UP, GLFW.GLFW_MOD_ALT, () -> setActiveLine(manualLine - 1));
    }

    /**
     * Verfolgt einen Text; ohne Schreibmaschine gilt die per {@link #setActiveLine(int)} gewählte Zeile.
     *
     * @param widget Dialog- oder Codex-Text
     */
    public void follow(TextWidget widget) {
        this.source = Objects.requireNonNull(widget, "widget");
        this.manualLine = 0;
        this.lastBaseline = Float.NaN;
        band.lastMouseY = Float.NaN;
        sync();
    }

    /**
     * Wählt die aktive Zeile (geklemmt).
     *
     * @param line Zeilenindex
     */
    public void setActiveLine(int line) {
        int count = source == null ? 0 : source.getLayout().getLines().size();
        manualLine = Math.max(0, Math.min(line, count - 1));
        sync();
    }

    /**
     * Aktives Band.
     *
     * @return Rechteck in Canvas-Koordinaten
     */
    public Rect2f band() {
        Rect2f b = band.getBounds();
        return new Rect2f(b.x(), band.centerY - band.height * 0.5f, b.width(), band.height);
    }

    /**
     * Schaltet die Abdunklung der Umgebung.
     *
     * @param alpha Deckkraft {@code [0, 1]}, {@code 0} schaltet ab
     */
    public void setDimAlpha(float alpha) {
        band.dim = Math.clamp(alpha, 0.0f, 1.0f);
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        sync();
    }

    private void sync() {
        if (source == null) {
            return;
        }
        List<StyledTextLayout.TextLine> lines = source.getLayout().getLines();
        if (lines.isEmpty()) {
            return;
        }
        int active = Math.min(manualLine, lines.size() - 1);
        StyledTextLayout.TypewriterController writer = source.getTypewriter();
        if (writer != null) {
            int visible = writer.getVisibleCharCount();
            active = 0;
            for (int i = 1; i < lines.size(); i++) {
                if (lines.get(i).startCharIndex() < visible) {
                    active = i;
                }
            }
            manualLine = active;
        }
        float baseline = source.getContentBounds().y() + lines.get(active).baselineY();
        if (baseline != lastBaseline || !source.getText().equals(lastText)) {
            lastBaseline = baseline;
            lastText = source.getText();
            band.centerY = baseline;
        }
    }

    private static final class Band extends UiNode {

        private final float height;
        private float centerY;
        private float dim;
        private float lastMouseY = Float.NaN;

        Band(float height) {
            this.height = height;
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            // Der ScreenManager meldet die Position in jedem Frame; nur echte Bewegung verschiebt das Band.
            if (inside && ly != lastMouseY) {
                if (!Float.isNaN(lastMouseY)) {
                    centerY = ly;
                }
                lastMouseY = ly;
            }
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            Rect2f b = getBounds();
            float top = centerY - height * 0.5f;
            UiRenderSupport.drawRect(pipeline, b.x(), top, b.width(), height, ThemePalette.WARNING,
                    HIGHLIGHT_ALPHA * getAlpha());
            if (dim > 0.0f) {
                UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), top - b.y(), "#000000",
                        dim * getAlpha());
                UiRenderSupport.drawRect(pipeline, b.x(), top + height, b.width(), b.bottom() - top - height,
                        "#000000", dim * getAlpha());
            }
        }
    }
}
