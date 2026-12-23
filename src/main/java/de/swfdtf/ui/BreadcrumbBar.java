package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Brotkrumen-Leiste {@code Datei > Label > Block > Statement} über dem Editor ({@code #1256}). Ein Klick auf das
 * Label-Segment öffnet die Liste der Geschwister-Labels; die Auswahl zentriert den Editor dort.
 */
public final class BreadcrumbBar extends UiNode {

    /** Höhe der Leiste und eines Menüeintrags. */
    public static final float ROW_HEIGHT = 22.0f;
    private static final float FONT_SIZE = 13.0f;
    private static final float CELL = 8.0f;
    private static final float SEPARATOR = 24.0f;
    private static final float MENU_WIDTH = 240.0f;

    private final SmartCodeTextArea editor;
    private final String file;
    private boolean open;

    /**
     * Erzeugt die Leiste.
     *
     * @param editor Editor
     * @param file   Dateiname für das erste Segment
     */
    public BreadcrumbBar(SmartCodeTextArea editor, String file) {
        this.editor = Objects.requireNonNull(editor, "editor");
        this.file = Objects.requireNonNull(file, "file");
        setBackgroundColorHex(ThemePalette.PANEL_SURFACE);
    }

    /**
     * Liefert die Segmente des Pfads zur Cursorzeile.
     *
     * @return Datei, Label, Blöcke, Anweisung
     */
    public List<String> segments() {
        ScriptOutline outline = ScriptOutline.of(editor.getText());
        int line = editor.caretLine();
        List<String> segments = new ArrayList<>();
        segments.add(file);
        List<ScriptOutline.Block> path = outline.path(line);
        for (ScriptOutline.Block block : path) {
            segments.add(block.name());
        }
        String statement = outline.statement(line);
        boolean header = !path.isEmpty() && path.get(path.size() - 1).line() == line;
        if (!statement.isEmpty() && !header) {
            segments.add(statement);
        }
        return segments;
    }

    /**
     * Liefert das Rechteck eines Segments.
     *
     * @param index Position in {@link #segments()}
     * @return Rechteck
     */
    public Rect2f segmentBounds(int index) {
        List<String> segments = segments();
        float x = getBounds().x() + 8.0f;
        for (int i = 0; i < index; i++) {
            x += segments.get(i).length() * CELL + SEPARATOR;
        }
        return new Rect2f(x, getBounds().y(), segments.get(index).length() * CELL, ROW_HEIGHT);
    }

    /**
     * Prüft, ob die Label-Liste offen ist.
     *
     * @return {@code true}, wenn offen
     */
    public boolean isOpen() {
        return open;
    }

    /**
     * Liefert das Rechteck eines Eintrags der offenen Label-Liste.
     *
     * @param index Position unter den Labels
     * @return Rechteck
     */
    public Rect2f entryBounds(int index) {
        float x = segments().size() > 1 ? segmentBounds(1).x() : getBounds().x();
        return new Rect2f(x, getBounds().y() + (index + 1) * ROW_HEIGHT, MENU_WIDTH, ROW_HEIGHT);
    }

    private List<ScriptOutline.Block> labels() {
        return ScriptOutline.of(editor.getText()).blocksOfKind("label");
    }

    @Override
    public boolean dispatchMouseDown(float lx, float ly, int button) {
        if (!isVisible() || !isEnabled() || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        if (open) {
            open = false;
            List<ScriptOutline.Block> labels = labels();
            for (int i = 0; i < labels.size(); i++) {
                if (entryBounds(i).contains(lx, ly)) {
                    editor.revealLine(labels.get(i).line());
                    return true;
                }
            }
        }
        if (segments().size() > 1 && segmentBounds(1).contains(lx, ly)) {
            open = true;
            return true;
        }
        return getBounds().contains(lx, ly);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        List<String> segments = segments();
        for (int i = 0; i < segments.size(); i++) {
            Rect2f r = segmentBounds(i);
            CodeTextPainter.draw(pipeline, fontManager, textureManager, segments.get(i), r.x(), r.y() + 2.0f,
                    FONT_SIZE, ThemePalette.TEXT_PRIMARY, 1.0f);
            if (i + 1 < segments.size()) {
                CodeTextPainter.draw(pipeline, fontManager, textureManager, ">", r.right() + 8.0f, r.y() + 2.0f,
                        FONT_SIZE, ThemePalette.TEXT_MUTED, 1.0f);
            }
        }
        if (open) {
            List<ScriptOutline.Block> labels = labels();
            for (int i = 0; i < labels.size(); i++) {
                Rect2f r = entryBounds(i);
                UiRenderSupport.drawRect(pipeline, r.x(), r.y(), r.width(), r.height(), ThemePalette.ELEVATED, 1.0f);
                CodeTextPainter.draw(pipeline, fontManager, textureManager, labels.get(i).name(), r.x() + 8.0f,
                        r.y() + 2.0f, FONT_SIZE, ThemePalette.TEXT_PRIMARY, 1.0f);
            }
        }
    }
}
