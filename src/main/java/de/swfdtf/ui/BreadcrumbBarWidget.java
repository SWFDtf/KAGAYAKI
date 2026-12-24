package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Pfad-Leiste für tiefe Ordner- oder Codex-Pfade ({@code #1897}). Reicht der Platz nicht, wandern mittlere
 * Segmente in ein {@code ...}-Menü; erstes und letztes Segment bleiben bis zur {@link #minimumWidth()} ungekürzt,
 * erst darunter werden sie mit Auslassungszeichen beschnitten.
 */
public final class BreadcrumbBarWidget extends UiNode {

    /** Text des Sammeleintrags. */
    public static final String OVERFLOW = "...";
    private static final float ROW = 24.0f;
    private static final float FONT_SIZE = 14.0f;
    private static final float SEPARATOR = 20.0f;
    private static final float MENU_WIDTH = 240.0f;

    /**
     * Sichtbarer Eintrag.
     *
     * @param text    angezeigter Text
     * @param segment Segmentindex, {@code -1} für das Menü
     * @param bounds  Rechteck
     */
    public record Item(String text, int segment, Rect2f bounds) {
    }

    private final IntConsumer onSelect;
    private List<String> segments = List.of();
    private boolean open;

    /**
     * Erzeugt die Leiste.
     *
     * @param onSelect erhält den gewählten Segmentindex
     */
    public BreadcrumbBarWidget(IntConsumer onSelect) {
        this.onSelect = java.util.Objects.requireNonNull(onSelect, "onSelect");
    }

    /**
     * Setzt den Pfad.
     *
     * @param path Segmente
     */
    public void setSegments(List<String> path) {
        this.segments = List.copyOf(path);
        this.open = false;
    }

    private static float width(String text) {
        return UiRenderSupport.measureText(text, FONT_SIZE, 1.1f, Float.POSITIVE_INFINITY).x();
    }

    /**
     * Kleinste Breite, bei der erstes und letztes Segment ungekürzt sind.
     *
     * @return Breite
     */
    public float minimumWidth() {
        if (segments.isEmpty()) {
            return 0.0f;
        }
        int n = segments.size();
        float total = width(segments.get(0));
        if (n > 2) {
            total += SEPARATOR + width(OVERFLOW);
        }
        if (n > 1) {
            total += SEPARATOR + width(segments.get(n - 1));
        }
        return total;
    }

    /**
     * Sichtbare Einträge für die aktuelle Breite.
     *
     * @return Einträge von links nach rechts
     */
    public List<Item> items() {
        int n = segments.size();
        List<Item> out = new ArrayList<>();
        if (n == 0) {
            return out;
        }
        float available = getContentBounds().width();
        float full = -SEPARATOR;
        for (String s : segments) {
            full += width(s) + SEPARATOR;
        }
        List<Integer> shown = new ArrayList<>();
        if (full <= available || n <= 2) {
            for (int i = 0; i < n; i++) {
                shown.add(i);
            }
        } else {
            float used = minimumWidth();
            int tail = n - 1;
            while (tail - 1 > 1 && used + SEPARATOR + width(segments.get(tail - 1)) <= available) {
                tail--;
                used += SEPARATOR + width(segments.get(tail));
            }
            shown.add(0);
            shown.add(-1);
            for (int i = tail; i < n; i++) {
                shown.add(i);
            }
        }
        float cap = Float.POSITIVE_INFINITY;
        if (available < Math.min(full, minimumWidth())) {
            float fixed = SEPARATOR * (shown.size() - 1) + (shown.contains(-1) ? width(OVERFLOW) : 0.0f);
            cap = Math.max(0.0f, (available - fixed) / (shown.contains(-1) ? 2 : shown.size()));
        }
        float x = getContentBounds().x();
        for (int i : shown) {
            String text = i < 0 ? OVERFLOW : clip(segments.get(i), cap);
            float w = width(text);
            out.add(new Item(text, i, new Rect2f(x, getContentBounds().y(), w, ROW)));
            x += w + SEPARATOR;
        }
        return out;
    }

    private static String clip(String text, float max) {
        if (width(text) <= max) {
            return text;
        }
        String cut = text;
        while (cut.length() > 1 && width(cut + OVERFLOW) > max) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + OVERFLOW;
    }

    /**
     * Im Menü verborgene Segmente.
     *
     * @return Segmentindizes
     */
    public List<Integer> hiddenSegments() {
        List<Integer> hidden = new ArrayList<>();
        List<Item> visible = items();
        for (int i = 0; i < segments.size(); i++) {
            int index = i;
            if (visible.stream().noneMatch(item -> item.segment() == index)) {
                hidden.add(i);
            }
        }
        return hidden;
    }

    /**
     * Menüzustand.
     *
     * @return {@code true}, wenn offen
     */
    public boolean isOpen() {
        return open;
    }

    /**
     * Rechteck eines Menüeintrags.
     *
     * @param row Position im Menü
     * @return Rechteck
     */
    public Rect2f menuBounds(int row) {
        float x = items().stream().filter(i -> i.segment() < 0).map(i -> i.bounds().x()).findFirst()
                .orElse(getContentBounds().x());
        return new Rect2f(x, getContentBounds().y() + ROW * (row + 1), MENU_WIDTH, ROW);
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float w = getPreferredWidth() > 0.0f ? getPreferredWidth() : Math.max(minimumWidth(), availableWidth);
        return new Vec2f(w, ROW);
    }

    @Override
    public boolean dispatchMouseDown(float lx, float ly, int button) {
        if (!isVisible() || !isEnabled() || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        if (open) {
            open = false;
            List<Integer> hidden = hiddenSegments();
            for (int row = 0; row < hidden.size(); row++) {
                if (menuBounds(row).contains(lx, ly)) {
                    onSelect.accept(hidden.get(row));
                    return true;
                }
            }
        }
        for (Item item : items()) {
            if (item.bounds().contains(lx, ly)) {
                if (item.segment() < 0) {
                    open = true;
                } else {
                    onSelect.accept(item.segment());
                }
                return true;
            }
        }
        return false;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        for (Item item : items()) {
            CodeTextPainter.draw(pipeline, fontManager, textureManager, item.text(), item.bounds().x(),
                    item.bounds().y() + 3.0f, FONT_SIZE, ThemePalette.TEXT_PRIMARY, getAlpha());
            if (item.segment() != segments.size() - 1) {
                CodeTextPainter.draw(pipeline, fontManager, textureManager, "/", item.bounds().right() + 7.0f,
                        item.bounds().y() + 3.0f, FONT_SIZE, ThemePalette.TEXT_MUTED, getAlpha());
            }
        }
        if (open) {
            List<Integer> hidden = hiddenSegments();
            for (int row = 0; row < hidden.size(); row++) {
                Rect2f r = menuBounds(row);
                UiRenderSupport.drawRect(pipeline, r.x(), r.y(), r.width(), r.height(), ThemePalette.ELEVATED,
                        getAlpha());
                CodeTextPainter.draw(pipeline, fontManager, textureManager, segments.get(hidden.get(row)),
                        r.x() + 8.0f, r.y() + 3.0f, FONT_SIZE, ThemePalette.TEXT_PRIMARY, getAlpha());
            }
        }
    }
}
