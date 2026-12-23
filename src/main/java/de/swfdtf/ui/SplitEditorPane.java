package de.swfdtf.ui;

import de.swfdtf.core.PieceTable;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Eine Ansicht auf ein {@link SplitEditorDocument} mit eigenem Cursor und eigener Scroll-Position
 * ({@code #1228}, {@code #1229}).
 *
 * <p>Die sichtbaren Zeilen werden bei jedem Zugriff aus dem gemeinsamen Dokument gelesen. Ändert eine andere
 * Ansicht Zeilen oberhalb des eigenen Ausschnitts, wandert der Scroll-Anker mit, der Ausschnitt bleibt stehen.</p>
 */
public final class SplitEditorPane extends UiNode {

    /** Zeilenhöhe in logischen Pixeln. */
    public static final float LINE_HEIGHT = 18.0f;
    private static final float CHAR_WIDTH = 8.0f;
    private static final float GUTTER = 44.0f;

    private final SplitEditorDocument document;
    private final SplitEditorDocument.Listener listener = this::documentChanged;
    private int cursor;
    private double scrollY;
    private double scrollX;
    private Runnable onEdit = () -> {
    };
    private Runnable onScroll = () -> {
    };

    /**
     * Erzeugt eine Ansicht.
     *
     * @param document geteiltes Dokument
     */
    public SplitEditorPane(SplitEditorDocument document) {
        this.document = Objects.requireNonNull(document, "document");
        document.addListener(listener);
        setFocusable(true);
        setBackgroundColorHex(ThemePalette.CANVAS_BG);
    }

    /**
     * Liefert das Dokument.
     *
     * @return Dokument
     */
    public SplitEditorDocument document() {
        return document;
    }

    /**
     * Liefert die Cursor-Position als Zeichen-Offset.
     *
     * @return Offset
     */
    public int cursor() {
        return cursor;
    }

    /**
     * Setzt den Cursor (auf das Dokument geklemmt).
     *
     * @param offset Zeichen-Offset
     */
    public void setCursor(int offset) {
        cursor = Math.clamp(offset, 0, document.table().length());
    }

    /**
     * Liefert den vertikalen Scroll-Versatz.
     *
     * @return Pixel
     */
    public double scrollY() {
        return scrollY;
    }

    /**
     * Liefert den horizontalen Scroll-Versatz.
     *
     * @return Pixel
     */
    public double scrollX() {
        return scrollX;
    }

    /**
     * Setzt beide Scroll-Versätze.
     *
     * @param x horizontal in Pixeln
     * @param y vertikal in Pixeln
     */
    public void scrollTo(double x, double y) {
        scrollX = Math.max(0.0, x);
        scrollY = Math.clamp(y, 0.0, Math.max(0.0, (document.table().lineCount() - 1) * (double) LINE_HEIGHT));
        onScroll.run();
    }

    void onScroll(Runnable action) {
        onScroll = action;
    }

    /**
     * Liefert die erste sichtbare Zeile.
     *
     * @return Zeilenindex
     */
    public int firstVisibleLine() {
        return (int) (scrollY / LINE_HEIGHT);
    }

    /**
     * Liefert die aktuell sichtbaren Zeilen, direkt aus dem Dokument gelesen.
     *
     * @return Zeilen ohne Zeilenumbruch
     */
    public List<String> visibleLines() {
        PieceTable table = document.table();
        int first = Math.min(firstVisibleLine(), table.lineCount() - 1);
        int last = Math.min(table.lineCount(), first + (int) Math.ceil(getBounds().height() / LINE_HEIGHT));
        List<String> lines = new ArrayList<>();
        for (int i = first; i < last; i++) {
            lines.add(table.line(i));
        }
        return lines;
    }

    void onEdit(Runnable action) {
        onEdit = action;
    }

    void dispose() {
        document.removeListener(listener);
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        PieceTable table = document.table();
        Rect2f b = getBounds();
        int line = Math.clamp((int) ((ly - b.y() + scrollY) / LINE_HEIGHT), 0, table.lineCount() - 1);
        int column = Math.clamp(Math.round((float) (lx - b.x() - GUTTER + scrollX) / CHAR_WIDTH),
                0, table.line(line).length());
        cursor = table.lineStart(line) + column;
        return true;
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double wheel) {
        scrollTo(scrollX, scrollY - wheel * 3 * LINE_HEIGHT);
        return true;
    }

    @Override
    protected boolean onCharTyped(char ch) {
        if (!isFocused()) {
            return false;
        }
        type(String.valueOf(ch));
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isFocused()) {
            return false;
        }
        boolean command = (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0;
        PieceTable table = document.table();
        switch (key) {
            case GLFW.GLFW_KEY_ENTER -> type("\n");
            case GLFW.GLFW_KEY_BACKSPACE -> remove(cursor - 1);
            case GLFW.GLFW_KEY_DELETE -> remove(cursor);
            case GLFW.GLFW_KEY_LEFT -> setCursor(cursor - 1);
            case GLFW.GLFW_KEY_RIGHT -> setCursor(cursor + 1);
            case GLFW.GLFW_KEY_UP -> moveLine(-1);
            case GLFW.GLFW_KEY_DOWN -> moveLine(1);
            case GLFW.GLFW_KEY_HOME -> cursor = table.lineStart(table.lineOfOffset(cursor));
            case GLFW.GLFW_KEY_END -> {
                int line = table.lineOfOffset(cursor);
                cursor = table.lineStart(line) + table.line(line).length();
            }
            case GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_Y -> {
                if (!command) {
                    return false;
                }
                if (key == GLFW.GLFW_KEY_Z) {
                    document.undo();
                } else {
                    document.redo();
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, b);
        int line = firstVisibleLine();
        float y = b.y() - (float) (scrollY % LINE_HEIGHT);
        int cursorLine = document.table().lineOfOffset(cursor);
        for (String text : visibleLines()) {
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, Integer.toString(line + 1),
                    b.x() + 4.0f, y, 13.0f, ThemePalette.TEXT_MUTED, false);
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, text,
                    b.x() + GUTTER - (float) scrollX, y, 14.0f, ThemePalette.TEXT_PRIMARY, false);
            if (isFocused() && line == cursorLine) {
                float x = b.x() + GUTTER - (float) scrollX
                        + (cursor - document.table().lineStart(line)) * CHAR_WIDTH;
                UiRenderSupport.drawRect(pipeline, x, y, 2.0f, LINE_HEIGHT, ThemePalette.ACCENT_HOVER, 1.0f);
            }
            y += LINE_HEIGHT;
            line++;
        }
        UiRenderSupport.popScissor(pipeline, scissor);
    }

    private void type(String text) {
        int at = cursor;
        document.replace(at, 0, text);
        cursor = at + text.length();
        onEdit.run();
    }

    private void remove(int offset) {
        if (offset >= 0 && offset < document.table().length()) {
            document.replace(offset, 1, "");
            cursor = offset;
            onEdit.run();
        }
    }

    private void moveLine(int delta) {
        PieceTable table = document.table();
        int line = table.lineOfOffset(cursor);
        int column = cursor - table.lineStart(line);
        int target = Math.clamp(line + delta, 0, table.lineCount() - 1);
        cursor = table.lineStart(target) + Math.min(column, table.line(target).length());
    }

    private void documentChanged(PieceTable before, PieceTable after, int offset, int removed, int inserted) {
        if (cursor > offset) {
            cursor = cursor >= offset + removed ? cursor + inserted - removed : offset + inserted;
        }
        cursor = Math.clamp(cursor, 0, after.length());
        if (before.lineOfOffset(offset) < firstVisibleLine()) {
            scrollY = Math.max(0.0, scrollY + (after.lineCount() - before.lineCount()) * (double) LINE_HEIGHT);
        }
    }
}
