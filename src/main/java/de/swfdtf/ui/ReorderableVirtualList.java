package de.swfdtf.ui;

import de.swfdtf.core.GamepadNavigationRouter.NavigationDirection;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.StateStore;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Virtuelle Liste mit Umsortieren ({@code #1864}), gebunden an eine Liste im {@link StateStore}. Ziehen mit der Maus
 * oder Greifmodus ({@code Enter}/Gamepad-Bestätigen, Hoch/Runter, erneut Bestätigen; {@code Escape}/Abbrechen
 * verwirft) verschiebt einen Eintrag in eine Lücke {@code 0..n}; beim Loslassen wird die neue Liste mit genau einem
 * {@link StateStore#set} geschrieben. Am Rand scrollt die Liste selbst.
 */
public final class ReorderableVirtualList extends VirtualScrollView implements GamepadNavigationCapture {

    /** Zeilenhöhe in logischen Pixeln. */
    public static final float ROW_HEIGHT = 40.0f;

    /** Randzone für das automatische Scrollen. */
    public static final float EDGE = 40.0f;

    private static final float AUTO_SCROLL_SPEED = 600.0f;

    private static final class Row extends UiNode {
        private String text = "";

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            if (UiRenderSupport.isPipelineReady(pipeline)) {
                CodeTextPainter.draw(pipeline, fontManager, textureManager, text, getBounds().x() + 12.0f,
                        getBounds().y() + 12.0f, 16.0f, ThemePalette.TEXT_PRIMARY, getAlpha());
            }
        }
    }

    private static final class Model implements RowAdapter {
        private final StateStore store;
        private final String key;
        private final Function<Object, String> label;

        Model(StateStore store, String key, Function<Object, String> label) {
            this.store = store;
            this.key = key;
            this.label = label;
        }

        List<Object> items() {
            return store.get(key) instanceof List<?> list ? new ArrayList<>(list) : new ArrayList<>();
        }

        @Override
        public int rowCount() {
            return items().size();
        }

        @Override
        public float rowHeight(int row) {
            return ROW_HEIGHT;
        }

        @Override
        public UiNode createRowWidget() {
            return new Row();
        }

        @Override
        public void bindRow(UiNode widget, int row) {
            ((Row) widget).text = label.apply(items().get(row));
        }
    }

    private final Model model;
    private int grabbed = -1;
    private int gap = -1;
    private boolean dragging;
    private float pointerY;
    private int cursor;

    private ReorderableVirtualList(Model model) {
        super(model);
        this.model = model;
        setFocusable(true);
    }

    /**
     * Erzeugt die Liste.
     *
     * @param store Zustandsspeicher
     * @param key   Schlüssel mit einer {@link List}
     * @param label Beschriftung je Eintrag
     * @return Liste
     */
    public static ReorderableVirtualList bind(StateStore store, String key, Function<Object, String> label) {
        return new ReorderableVirtualList(new Model(Objects.requireNonNull(store, "store"),
                Objects.requireNonNull(key, "key"), Objects.requireNonNull(label, "label")));
    }

    /**
     * Gegriffene Zeile.
     *
     * @return Index oder {@code -1}
     */
    public int grabbedIndex() {
        return grabbed;
    }

    /**
     * Ziel-Lücke ({@code i} = vor Eintrag {@code i}).
     *
     * @return Lücke oder {@code -1}
     */
    public int targetGap() {
        return gap;
    }

    private void grab(int row) {
        grabbed = row;
        gap = row;
    }

    /** Verwirft das Greifen ohne Änderung. */
    public void cancel() {
        grabbed = -1;
        gap = -1;
        dragging = false;
    }

    private void drop() {
        int from = grabbed;
        int to = gap > from ? gap - 1 : gap;
        cancel();
        List<Object> items = model.items();
        if (from < 0 || from >= items.size() || to == from) {
            return;
        }
        Object moved = items.remove(from);
        items.add(Math.clamp(to, 0, items.size()), moved);
        model.store.set(model.key, List.copyOf(items));
        notifyDataChanged();
        layout(getBounds());
    }

    private int gapAt(float ly) {
        Rect2f inner = getContentBounds();
        float y = Math.clamp(ly, inner.y(), inner.bottom());
        return (int) Math.clamp(Math.round((y - inner.y() + getScrollY()) / ROW_HEIGHT), 0, model.rowCount());
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        Rect2f inner = getContentBounds();
        int row = (int) Math.floor((ly - inner.y() + getScrollY()) / ROW_HEIGHT);
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !inner.contains(lx, ly) || row >= model.rowCount()) {
            return false;
        }
        grab(row);
        cursor = row;
        dragging = true;
        pointerY = ly;
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragging) {
            pointerY = ly;
            gap = gapAt(ly);
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (!dragging || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        gap = gapAt(ly);
        drop();
        return true;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (!dragging) {
            return;
        }
        Rect2f inner = getContentBounds();
        double step = 0.0;
        if (pointerY < inner.y() + EDGE) {
            step = -AUTO_SCROLL_SPEED * dt;
        } else if (pointerY > inner.bottom() - EDGE) {
            step = AUTO_SCROLL_SPEED * dt;
        }
        if (step != 0.0) {
            scrollBy(step);
            layout(getBounds());
            gap = gapAt(pointerY);
        }
    }

    @Override
    public boolean navigate(NavigationDirection direction) {
        switch (direction) {
            case UP, DOWN -> {
                int delta = direction == NavigationDirection.UP ? -1 : 1;
                // An den Listenenden ohne Griff wandert der Fokus weiter.
                if (grabbed < 0 && (cursor + delta < 0 || cursor + delta >= model.rowCount())) {
                    return false;
                }
                step(delta);
                return true;
            }
            case CANCEL -> {
                boolean active = grabbed >= 0;
                cancel();
                return active;
            }
            default -> {
                return false;
            }
        }
    }

    private void step(int delta) {
        cursor = Math.clamp(cursor + delta, 0, model.rowCount() - 1);
        if (grabbed >= 0) {
            gap = cursor > grabbed ? cursor + 1 : cursor;
        }
        double top = cursor * (double) ROW_HEIGHT;
        float height = getContentBounds().height();
        if (top < getScrollY()) {
            setScrollY(top);
        } else if (top + ROW_HEIGHT > getScrollY() + height) {
            setScrollY(top + ROW_HEIGHT - height);
        }
        layout(getBounds());
    }

    /**
     * Zeile des Tastatur-/Gamepad-Cursors.
     *
     * @return Index
     */
    public int cursorIndex() {
        return cursor;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isFocused() || model.rowCount() == 0) {
            return false;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_SPACE) {
            if (grabbed < 0) {
                grab(cursor);
            } else {
                drop();
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && grabbed >= 0) {
            cancel();
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP && cursor > 0 || key == GLFW.GLFW_KEY_DOWN && cursor < model.rowCount() - 1) {
            step(key == GLFW.GLFW_KEY_UP ? -1 : 1);
            return true;
        }
        return false;
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        super.render(pipeline, fontManager, textureManager, elapsedSeconds);
        if (grabbed >= 0 && UiRenderSupport.isPipelineReady(pipeline)) {
            Rect2f inner = getContentBounds();
            float y = (float) (inner.y() + gap * (double) ROW_HEIGHT - getScrollY());
            UiRenderSupport.drawRect(pipeline, inner.x(), y - 1.0f, inner.width(), 2.0f, ThemePalette.ACCENT_HOVER,
                    getAlpha());
        }
    }
}
