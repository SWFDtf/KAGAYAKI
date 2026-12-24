package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.NineSliceDrawable;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * NineSlice-Rand-Editor mit ziehbaren Schnittlinien und Vorschau in zwei Zielgrößen ({@code #1899}). Gezogene
 * Ränder werden als {@code config}-Eintrag {@code nineslice.<slot> = "left top right bottom"} geschrieben; die
 * Vorschau unterschreitet nie die Summe der Ränder, Ecken behalten so ihre Texturgröße.
 */
public final class NineSliceEdgeEditorWidget extends UiNode {

    /** Schnittlinie. */
    public enum Edge {
        /** Links. */
        LEFT,
        /** Oben. */
        TOP,
        /** Rechts. */
        RIGHT,
        /** Unten. */
        BOTTOM
    }

    private static final float CANVAS = 256.0f;
    private static final float GRAB = 6.0f;
    private static final String PREFIX = "nineslice.";

    private final int textureId;
    private final int textureWidth;
    private final int textureHeight;
    private final String slot;
    private final Consumer<String> writer;
    private final int[] insets = new int[4];
    private List<Vec2f> targets = List.of(new Vec2f(200.0f, 80.0f), new Vec2f(400.0f, 200.0f));
    private Edge dragged;

    /**
     * Erzeugt den Editor.
     *
     * @param slot          Skin-Name ({@code [A-Za-z0-9_]+})
     * @param textureId     GL-Textur
     * @param textureWidth  Breite in Pixeln
     * @param textureHeight Höhe in Pixeln
     * @param writer        erhält nach jedem Ziehen den {@code .vjava}-Text
     */
    public NineSliceEdgeEditorWidget(String slot, int textureId, int textureWidth, int textureHeight,
            Consumer<String> writer) {
        if (slot == null || !slot.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("Ungültiger Skin-Name: " + slot);
        }
        this.slot = slot;
        this.textureId = textureId;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.writer = Objects.requireNonNull(writer, "writer");
    }

    /**
     * Rand in Texturpixeln.
     *
     * @param edge Linie
     * @return Rand
     */
    public int inset(Edge edge) {
        return insets[edge.ordinal()];
    }

    /**
     * Setzt einen Rand, geklemmt auf die Texturgröße abzüglich des Gegenrands.
     *
     * @param edge  Linie
     * @param value Pixel
     */
    public void setInset(Edge edge, int value) {
        boolean horizontal = edge == Edge.LEFT || edge == Edge.RIGHT;
        int size = horizontal ? textureWidth : textureHeight;
        int opposite = insets[(edge.ordinal() + 2) % 4];
        insets[edge.ordinal()] = Math.clamp(value, 0, size - opposite);
    }

    /**
     * Setzt die beiden Vorschaugrößen.
     *
     * @param first  erste Größe
     * @param second zweite Größe
     */
    public void setPreviewSizes(Vec2f first, Vec2f second) {
        targets = List.of(first, second);
    }

    /**
     * Skin-Werte als {@code .vjava}-Text.
     *
     * @return {@code config}-Block
     */
    public String toScript() {
        return "config:\n    " + PREFIX + slot + " = \"" + insets[0] + " " + insets[1] + " " + insets[2] + " "
                + insets[3] + "\"\n";
    }

    /**
     * Liest Skin-Werte aus der Projekt-Konfiguration.
     *
     * @param config        Konfiguration
     * @param slot          Skin-Name
     * @param textureId     GL-Textur
     * @param textureWidth  Breite
     * @param textureHeight Höhe
     * @return Drawable oder leer ohne Eintrag
     */
    public static Optional<NineSliceDrawable> fromConfig(Map<String, String> config, String slot, int textureId,
            int textureWidth, int textureHeight) {
        String value = config.get(PREFIX + slot);
        if (value == null) {
            return Optional.empty();
        }
        String[] p = value.trim().split("\\s+");
        if (p.length != 4) {
            throw new IllegalArgumentException("Erwartet \"left top right bottom\": " + value);
        }
        return Optional.of(new NineSliceDrawable(textureId, textureWidth, textureHeight, Float.parseFloat(p[0]),
                Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])));
    }

    private NineSliceDrawable drawable() {
        return new NineSliceDrawable(textureId, textureWidth, textureHeight, insets[0], insets[1], insets[2],
                insets[3]);
    }

    /**
     * Neun Teilflächen einer Vorschau.
     *
     * @param index {@code 0} oder {@code 1}
     * @return Teilflächen
     */
    public List<NineSliceDrawable.SliceQuad> preview(int index) {
        Rect2f r = previewBounds(index);
        return drawable().computeSlices(r.x(), r.y(), r.width(), r.height());
    }

    /**
     * Rechteck einer Vorschau.
     *
     * @param index {@code 0} oder {@code 1}
     * @return Rechteck
     */
    public Rect2f previewBounds(int index) {
        Rect2f b = getContentBounds();
        float y = b.y() + (index == 0 ? 0.0f : Math.max(targets.get(0).y(), insets[1] + insets[3]) + 16.0f);
        Vec2f t = targets.get(index);
        return new Rect2f(b.x() + CANVAS + 24.0f, y, Math.max(t.x(), insets[0] + insets[2]),
                Math.max(t.y(), insets[1] + insets[3]));
    }

    private float scale() {
        return CANVAS / Math.max(textureWidth, textureHeight);
    }

    /**
     * Bildschirmposition einer Linie ({@code x} für links/rechts, {@code y} für oben/unten).
     *
     * @param edge Linie
     * @return Koordinate
     */
    public float linePosition(Edge edge) {
        Rect2f b = getContentBounds();
        return switch (edge) {
            case LEFT -> b.x() + insets[0] * scale();
            case TOP -> b.y() + insets[1] * scale();
            case RIGHT -> b.x() + (textureWidth - insets[2]) * scale();
            case BOTTOM -> b.y() + (textureHeight - insets[3]) * scale();
        };
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        Rect2f b = getContentBounds();
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || lx > b.x() + textureWidth * scale() + GRAB
                || ly > b.y() + textureHeight * scale() + GRAB) {
            return false;
        }
        float best = GRAB;
        dragged = null;
        for (Edge edge : Edge.values()) {
            boolean horizontal = edge == Edge.LEFT || edge == Edge.RIGHT;
            float d = Math.abs((horizontal ? lx : ly) - linePosition(edge));
            if (d <= best) {
                best = d;
                dragged = edge;
            }
        }
        return dragged != null;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragged == null) {
            return;
        }
        Rect2f b = getContentBounds();
        int px = Math.round((lx - b.x()) / scale());
        int py = Math.round((ly - b.y()) / scale());
        setInset(dragged, switch (dragged) {
            case LEFT -> px;
            case TOP -> py;
            case RIGHT -> textureWidth - px;
            case BOTTOM -> textureHeight - py;
        });
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (dragged == null) {
            return false;
        }
        dragged = null;
        writer.accept(toScript());
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getContentBounds();
        float w = textureWidth * scale();
        float h = textureHeight * scale();
        pipeline.drawTexturedQuad(textureId, b.x(), b.y(), w, h, new Rect2f(0.0f, 0.0f, 1.0f, 1.0f),
                new float[] {1.0f, 1.0f, 1.0f, getAlpha()}, de.swfdtf.math.ColorMatrix4f.identity());
        for (Edge edge : Edge.values()) {
            boolean horizontal = edge == Edge.LEFT || edge == Edge.RIGHT;
            float at = linePosition(edge);
            UiRenderSupport.drawRect(pipeline, horizontal ? at - 0.5f : b.x(), horizontal ? b.y() : at - 0.5f,
                    horizontal ? 1.0f : w, horizontal ? h : 1.0f, ThemePalette.WARNING, getAlpha());
        }
        for (int i = 0; i < targets.size(); i++) {
            Rect2f r = previewBounds(i);
            drawable().render(pipeline, r.x(), r.y(), r.width(), r.height());
        }
    }
}
