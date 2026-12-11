package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.Texture;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Verkleinerte Code-Übersicht rechts neben einer {@link FoldingCodeView} mit Fehler-, Breakpoint- und
 * Git-Markierungen; Klicken und Ziehen scrollt den Editor ({@code #1250}).
 *
 * <p>Code und Marker werden nur bei geändertem Dokument, Markern oder geänderter Größe in <em>eine</em> Textur
 * gerastert (eine Texturzeile je Pixelzeile). Pro Frame entstehen daher unabhängig von der Dokumentlänge genau
 * zwei Quads. Der GL-Kontext muss beim Rendern und bei {@link #dispose()} aktuell sein.</p>
 */
public final class CodeMinimap extends UiNode {

    /** Bevorzugte Breite in logischen Pixeln. */
    public static final float DEFAULT_WIDTH = 90.0f;

    private static final float MAX_PIXELS_PER_LINE = 2.0f;
    private static final int GIT_LANE = 3;
    private static final int FLAG_LANE = 6;

    /** Art einer Markierung; spätere Werte überdecken frühere in derselben Spur. */
    public enum MarkerKind {
        /** Hinzugefügte Zeile (linke Spur). */
        GIT_ADDED(ThemePalette.SUCCESS, false),
        /** Geänderte Zeile (linke Spur). */
        GIT_MODIFIED(ThemePalette.ACCENT_IDLE, false),
        /** Gelöschte Zeile (linke Spur). */
        GIT_DELETED(ThemePalette.TEXT_MUTED, false),
        /** Linter-Warnung (rechte Spur). */
        WARNING(ThemePalette.WARNING, true),
        /** Breakpoint (rechte Spur). */
        BREAKPOINT(ThemePalette.ACTIVE_SELECTED, true),
        /** Linter-Fehler (rechte Spur). */
        ERROR(ThemePalette.ERROR, true);

        private final String colorHex;
        private final boolean right;

        MarkerKind(String colorHex, boolean right) {
            this.colorHex = colorHex;
            this.right = right;
        }

        /**
         * Farbe der Markierung.
         *
         * @return Hex-Farbe
         */
        public String colorHex() {
            return colorHex;
        }
    }

    /**
     * Markierung einer Zeile.
     *
     * @param line 1-basierte Zeile
     * @param kind Art
     */
    public record Marker(int line, MarkerKind kind) {
    }

    private final FoldingCodeView editor;
    private List<Marker> markers = List.of();
    private Texture texture;
    private long bakedDocument = -1;
    private boolean markersDirty;
    private int bakes;

    /**
     * Erzeugt die Minimap zu einem Editor.
     *
     * @param editor Editor, der gescrollt wird
     */
    public CodeMinimap(FoldingCodeView editor) {
        this.editor = Objects.requireNonNull(editor, "editor");
        setPreferredWidth(DEFAULT_WIDTH);
        setFocusable(true);
    }

    /**
     * Setzt alle Markierungen.
     *
     * @param newMarkers Markierungen
     */
    public void setMarkers(Collection<Marker> newMarkers) {
        this.markers = List.copyOf(newMarkers);
        this.markersDirty = true;
    }

    /**
     * Höhe, die eine Dokumentzeile in der Minimap einnimmt.
     *
     * @return logische Pixel (höchstens 2)
     */
    public float pixelsPerLine() {
        return Math.min(MAX_PIXELS_PER_LINE, getBounds().height() / editor.lines().size());
    }

    /**
     * Dokumentzeile unter einer y-Koordinate.
     *
     * @param ly y in Canvas-Koordinaten
     * @return 1-basierte, auf das Dokument begrenzte Zeile
     */
    public int lineAt(float ly) {
        int line = (int) ((ly - getBounds().y()) / pixelsPerLine()) + 1;
        return Math.clamp(line, 1, editor.lines().size());
    }

    /**
     * Anzahl bisheriger Textur-Rasterungen (steigt nicht beim Scrollen).
     *
     * @return Zähler
     */
    public int bakeCount() {
        return bakes;
    }

    /**
     * Rastert Code und Marker in ein RGBA-Bild (oberste Zeile zuerst).
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @return {@code 4 * width * height} Bytes
     */
    byte[] bake(int width, int height) {
        bakes++;
        byte[] rgba = new byte[width * height * 4];
        fill(rgba, width, 0, width, 0, height, ThemePalette.PANEL_SURFACE);
        List<String> lines = editor.lines();
        float perLine = Math.min(MAX_PIXELS_PER_LINE, (float) height / lines.size());
        int codeLeft = GIT_LANE + 1;
        int codeRight = width - FLAG_LANE - 1;
        int[] from = new int[height];
        int[] to = new int[height];
        Arrays.fill(from, Integer.MAX_VALUE);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int indent = 0;
            while (indent < line.length() && line.charAt(indent) == ' ') {
                indent++;
            }
            if (indent == line.length()) {
                continue;
            }
            int row = Math.min(height - 1, (int) (i * perLine));
            from[row] = Math.min(from[row], indent);
            to[row] = Math.max(to[row], line.length());
        }
        for (int row = 0; row < height; row++) {
            if (to[row] > 0) {
                fill(rgba, width, Math.min(codeRight, codeLeft + from[row]), Math.min(codeRight, codeLeft + to[row]),
                        row, row + 1, ThemePalette.TEXT_MUTED);
            }
        }
        for (MarkerKind kind : MarkerKind.values()) {
            for (Marker marker : markers) {
                if (marker.kind() != kind || marker.line() < 1 || marker.line() > lines.size()) {
                    continue;
                }
                int top = Math.min(height - 2, (int) ((marker.line() - 1) * perLine));
                int x = kind.right ? width - FLAG_LANE : 0;
                fill(rgba, width, x, x + (kind.right ? FLAG_LANE : GIT_LANE), Math.max(0, top),
                        Math.min(height, top + 2), kind.colorHex);
            }
        }
        return rgba;
    }

    private static void fill(byte[] rgba, int width, int x0, int x1, int y0, int y1, String hex) {
        float[] color = ThemePalette.straightRgba(hex);
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int at = (y * width + x) * 4;
                rgba[at] = (byte) Math.round(color[0] * 255);
                rgba[at + 1] = (byte) Math.round(color[1] * 255);
                rgba[at + 2] = (byte) Math.round(color[2] * 255);
                rgba[at + 3] = (byte) 255;
            }
        }
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        editor.centerOn(lineAt(ly));
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (isPressed()) {
            editor.centerOn(lineAt(ly));
        }
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        Rect2f b = getBounds();
        int width = Math.round(b.width());
        int height = Math.round(b.height());
        if (!UiRenderSupport.isPipelineReady(pipeline) || width <= GIT_LANE + FLAG_LANE || height < 2) {
            return;
        }
        if (texture == null || markersDirty || bakedDocument != editor.documentVersion()
                || texture.getWidth() != width || texture.getHeight() != height) {
            dispose();
            texture = Texture.createFromRgba(width, height, bake(width, height), true, "code-minimap");
            bakedDocument = editor.documentVersion();
            markersDirty = false;
        }
        pipeline.drawTexturedQuad(texture.getTextureId(), b.x(), b.y(), width, height);
        float top = b.y() + (editor.firstShownLine() - 1) * pixelsPerLine();
        float size = Math.max(4.0f, (editor.lastShownLine() - editor.firstShownLine() + 1) * pixelsPerLine());
        UiRenderSupport.drawRect(pipeline, b.x(), top, width, size, ThemePalette.TEXT_PRIMARY, 0.2f * getAlpha());
    }

    /** Gibt die Textur frei. */
    public void dispose() {
        if (texture != null) {
            texture.dispose();
            texture = null;
        }
    }
}
