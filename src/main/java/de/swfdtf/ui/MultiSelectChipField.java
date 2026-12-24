package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Suchbare Mehrfachauswahl mit löschbaren Tag-Chips ({@code #1890}); Chips und Eingabe umbrechen im Rahmen.
 */
public class MultiSelectChipField extends UiNode {

    private static final float ROW = 32.0f;
    private static final float PAD = 6.0f;
    private static final float FONT = 16.0f;
    private static final float CLOSE = 18.0f;
    private static final float MIN_INPUT = 90.0f;
    private static final int MAX_SUGGESTIONS = 5;

    private final List<String> options;
    private final List<String> selected = new ArrayList<>();
    private String query = "";
    private int highlight;

    /**
     * Erzeugt das Feld.
     *
     * @param options wählbare Tags
     */
    public MultiSelectChipField(List<String> options) {
        this.options = List.copyOf(options);
        setFocusable(true);
    }

    /**
     * Gewählte Tags in Auswahlreihenfolge.
     *
     * @return Kopie
     */
    public List<String> getSelected() {
        return List.copyOf(selected);
    }

    /**
     * Aktueller Filtertext.
     *
     * @return Eingabe
     */
    public String getQuery() {
        return query;
    }

    /**
     * Gefilterte, noch nicht gewählte Tags.
     *
     * @return Vorschläge
     */
    public List<String> suggestions() {
        String needle = query.toLowerCase(Locale.ROOT);
        return options.stream()
                .filter(o -> !selected.contains(o) && o.toLowerCase(Locale.ROOT).contains(needle))
                .toList();
    }

    /**
     * Wählt ein Tag.
     *
     * @param option Tag aus den Optionen
     */
    public void select(String option) {
        if (options.contains(option) && !selected.contains(option)) {
            selected.add(option);
            query = "";
            highlight = 0;
        }
    }

    /**
     * Lage der Chips, danach das Eingaberechteck.
     *
     * @return Rechtecke in Bildkoordinaten
     */
    public List<Rect2f> chipAndInputBounds() {
        return flow(getBounds().x(), getBounds().y(), getBounds().width());
    }

    private List<Rect2f> flow(float left, float top, float width) {
        List<Rect2f> rects = new ArrayList<>();
        float x = left + PAD;
        float y = top + PAD;
        float right = left + width - PAD;
        for (String chip : selected) {
            float w = Math.min(OverlayPaint.textWidth(chip, FONT) + CLOSE + 2 * PAD, width - 2 * PAD);
            if (x + w > right && x > left + PAD) {
                x = left + PAD;
                y += ROW;
            }
            rects.add(new Rect2f(x, y, w, ROW - PAD));
            x += w + PAD;
        }
        if (right - x < MIN_INPUT && x > left + PAD) {
            x = left + PAD;
            y += ROW;
        }
        rects.add(new Rect2f(x, y, Math.max(0.0f, right - x), ROW - PAD));
        return rects;
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float width = getPreferredWidth() > 0.0f ? getPreferredWidth() : availableWidth;
        List<Rect2f> rects = flow(0.0f, 0.0f, width);
        float height = rects.get(rects.size() - 1).y() + ROW;
        if (isFocused()) {
            height += Math.min(MAX_SUGGESTIONS, suggestions().size()) * ROW;
        }
        return new Vec2f(width, height);
    }

    private float listTop() {
        List<Rect2f> rects = chipAndInputBounds();
        return rects.get(rects.size() - 1).y() + ROW;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        List<Rect2f> rects = chipAndInputBounds();
        for (int i = 0; i < selected.size(); i++) {
            Rect2f r = rects.get(i);
            if (r.contains(lx, ly)) {
                if (lx >= r.x() + r.width() - CLOSE) {
                    selected.remove(i);
                }
                return true;
            }
        }
        int row = (int) Math.floor((ly - listTop()) / ROW);
        List<String> list = suggestions();
        if (isFocused() && row >= 0 && row < Math.min(MAX_SUGGESTIONS, list.size())) {
            select(list.get(row));
        }
        setFocused(true);
        return true;
    }

    @Override
    protected boolean onCharTyped(char ch) {
        if (!isFocused() || Character.isISOControl(ch)) {
            return false;
        }
        query += ch;
        highlight = 0;
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isFocused()) {
            return false;
        }
        int count = Math.min(MAX_SUGGESTIONS, suggestions().size());
        switch (key) {
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (!query.isEmpty()) {
                    query = query.substring(0, query.length() - 1);
                    highlight = 0;
                } else if (!selected.isEmpty()) {
                    selected.remove(selected.size() - 1);
                }
            }
            case GLFW.GLFW_KEY_DOWN -> highlight = count == 0 ? 0 : (highlight + 1) % count;
            case GLFW.GLFW_KEY_UP -> highlight = count == 0 ? 0 : (highlight + count - 1) % count;
            case GLFW.GLFW_KEY_ENTER -> {
                if (count > 0) {
                    select(suggestions().get(Math.min(highlight, count - 1)));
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
        OverlayPaint.fill(pipeline, getBounds(), ThemePalette.PANEL_SURFACE, 1.0f);
        List<Rect2f> rects = chipAndInputBounds();
        for (int i = 0; i < rects.size(); i++) {
            Rect2f r = rects.get(i);
            boolean chip = i < selected.size();
            if (chip) {
                OverlayPaint.fill(pipeline, r, ThemePalette.ELEVATED, 1.0f);
            }
            OverlayPaint.label(pipeline, fontManager, textureManager, chip ? selected.get(i) + "  ×" : query,
                    r.x() + PAD, r.y() + 4.0f, FONT);
        }
        if (!isFocused()) {
            return;
        }
        List<String> list = suggestions();
        for (int i = 0; i < Math.min(MAX_SUGGESTIONS, list.size()); i++) {
            Rect2f r = new Rect2f(getBounds().x(), listTop() + i * ROW, getBounds().width(), ROW);
            OverlayPaint.fill(pipeline, r, i == highlight ? ThemePalette.BORDER : ThemePalette.ELEVATED, 1.0f);
            OverlayPaint.label(pipeline, fontManager, textureManager, list.get(i), r.x() + PAD, r.y() + 6.0f, FONT);
        }
    }
}
