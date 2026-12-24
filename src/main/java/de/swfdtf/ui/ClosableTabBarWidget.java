package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Reiterleiste ({@code #1888}) mit Drag-Umsortieren, Schließen per Mittelklick oder Kreuz, Schmutzig-Stern,
 * horizontalem Scrollen und Überlauf-Menü. Inhalte hängen an der Tab-ID, nie am Index.
 */
public class ClosableTabBarWidget extends UiNode {

    /** Höhe der Leiste. */
    public static final float BAR_HEIGHT = 36.0f;
    private static final float TAB_WIDTH = 150.0f;
    private static final float CLOSE_WIDTH = 24.0f;
    private static final float OVERFLOW_WIDTH = 32.0f;
    private static final float DRAG_THRESHOLD = 6.0f;

    private final List<Header> headers = new ArrayList<>();
    private final Button overflow = new Button("v", () -> toggleMenu());
    private final List<Button> menu = new ArrayList<>();
    private String activeId = "";
    private float scroll;
    private Consumer<String> onClose = id -> { };

    /** Erzeugt eine leere Leiste. */
    public ClosableTabBarWidget() {
        overflow.setVisible(false);
    }

    /**
     * Fügt einen Reiter hinten an.
     *
     * @param id eindeutige ID
     * @param title Beschriftung
     * @param content Inhalt
     */
    public void addTab(String id, String title, UiNode content) {
        Objects.requireNonNull(content, "content");
        if (find(id) != null) {
            throw new IllegalArgumentException("Doppelte Tab-ID " + id);
        }
        headers.add(new Header(id, title, content));
        rebuild();
        if (activeId.isEmpty()) {
            activate(id);
        } else {
            content.setVisible(false);
        }
    }

    /**
     * Aktiviert einen Reiter.
     *
     * @param id Tab-ID
     */
    public void activate(String id) {
        if (find(id) == null) {
            return;
        }
        activeId = id;
        headers.forEach(h -> h.content.setVisible(h.tabId.equals(id)));
        reveal(find(id));
        relayout();
    }

    /**
     * Schließt einen Reiter; der Nachbar wird aktiv.
     *
     * @param id Tab-ID
     */
    public void close(String id) {
        Header header = find(id);
        if (header == null) {
            return;
        }
        int index = headers.indexOf(header);
        headers.remove(header);
        rebuild();
        if (id.equals(activeId)) {
            activeId = "";
            if (!headers.isEmpty()) {
                activate(headers.get(Math.min(index, headers.size() - 1)).tabId);
            }
        }
        relayout();
        onClose.accept(id);
    }

    /**
     * Verschiebt einen Reiter.
     *
     * @param id Tab-ID
     * @param newIndex Zielindex
     */
    public void move(String id, int newIndex) {
        Header header = find(id);
        if (header == null) {
            return;
        }
        headers.remove(header);
        headers.add(Math.clamp(newIndex, 0, headers.size()), header);
        rebuild();
        relayout();
    }

    /**
     * Setzt den Schmutzig-Stern.
     *
     * @param id Tab-ID
     * @param dirty ungespeicherte Änderungen
     */
    public void setDirty(String id, boolean dirty) {
        Header header = find(id);
        if (header != null) {
            header.dirty = dirty;
        }
    }

    /**
     * Rückruf nach dem Schließen.
     *
     * @param listener erhält die Tab-ID
     */
    public void setOnClose(Consumer<String> listener) {
        this.onClose = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Tab-IDs in Anzeigereihenfolge.
     *
     * @return IDs
     */
    public List<String> tabIds() {
        return headers.stream().map(h -> h.tabId).toList();
    }

    /**
     * Aktive Tab-ID.
     *
     * @return ID, leer ohne Reiter
     */
    public String activeId() {
        return activeId;
    }

    /**
     * Inhalt eines Reiters.
     *
     * @param id Tab-ID
     * @return Inhalt oder {@code null}
     */
    public UiNode contentOf(String id) {
        Header header = find(id);
        return header != null ? header.content : null;
    }

    /**
     * Reiterkopf (fokussierbar).
     *
     * @param id Tab-ID
     * @return Kopf oder {@code null}
     */
    public UiNode headerOf(String id) {
        return find(id);
    }

    /**
     * Beschriftung samt Schmutzig-Stern.
     *
     * @param id Tab-ID
     * @return Text
     */
    public String labelOf(String id) {
        Header header = find(id);
        return header == null ? "" : header.label();
    }

    /**
     * Ob das Überlauf-Menü angeboten wird.
     *
     * @return {@code true}, wenn nicht alle Reiter passen
     */
    public boolean hasOverflow() {
        return overflow.isVisible();
    }

    /** Öffnet oder schließt das Überlauf-Menü. */
    public void toggleMenu() {
        if (menu.isEmpty()) {
            for (Header h : headers) {
                menu.add(new Button(h.label(), () -> {
                    toggleMenu();
                    activate(h.tabId);
                }));
            }
        } else {
            menu.clear();
        }
        rebuild();
        relayout();
    }

    private Header find(String id) {
        return headers.stream().filter(h -> h.tabId.equals(id)).findFirst().orElse(null);
    }

    private void rebuild() {
        clearChildren();
        headers.forEach(this::addChild);
        headers.forEach(h -> addChild(h.content));
        addChild(overflow);
        menu.forEach(this::addChild);
    }

    private float viewWidth() {
        boolean fits = headers.size() * TAB_WIDTH <= getBounds().width();
        return fits ? getBounds().width() : getBounds().width() - OVERFLOW_WIDTH;
    }

    private void scrollBy(float delta) {
        float max = Math.max(0.0f, headers.size() * TAB_WIDTH - viewWidth());
        scroll = Math.clamp(scroll + delta, 0.0f, max);
    }

    private void reveal(Header header) {
        if (header == null || getBounds().width() <= 0.0f) {
            return;
        }
        float x = headers.indexOf(header) * TAB_WIDTH;
        scrollBy(Math.min(0.0f, x - scroll) + Math.max(0.0f, x + TAB_WIDTH - scroll - viewWidth()));
    }

    private void relayout() {
        if (getBounds().width() > 0.0f) {
            layout(getBounds());
        }
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        Rect2f b = getBounds();
        scrollBy(0.0f);
        for (int i = 0; i < headers.size(); i++) {
            headers.get(i).layout(new Rect2f(b.x() + i * TAB_WIDTH - scroll, b.y(), TAB_WIDTH, BAR_HEIGHT));
        }
        Rect2f body = new Rect2f(b.x(), b.y() + BAR_HEIGHT, b.width(), Math.max(0.0f, b.height() - BAR_HEIGHT));
        headers.stream().filter(h -> h.content.isVisible()).forEach(h -> h.content.layout(body));
        overflow.setVisible(headers.size() * TAB_WIDTH > b.width());
        overflow.layout(new Rect2f(b.x() + b.width() - OVERFLOW_WIDTH, b.y(), OVERFLOW_WIDTH, BAR_HEIGHT));
        for (int i = 0; i < menu.size(); i++) {
            menu.get(i).layout(new Rect2f(b.x() + b.width() - TAB_WIDTH, body.y() + i * BAR_HEIGHT,
                    TAB_WIDTH, BAR_HEIGHT));
        }
    }

    @Override
    public void update(double dt) {
        headers.stream().filter(Header::isFocused).findFirst().ifPresent(this::reveal);
        super.update(dt);
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        if (ly > getBounds().y() + BAR_HEIGHT) {
            return false;
        }
        scrollBy((float) -scrollY * 48.0f);
        relayout();
        return true;
    }

    private static class Button extends UiNode {
        final Runnable action;
        String text;

        Button(String text, Runnable action) {
            this.text = text;
            this.action = action;
            setFocusable(true);
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            return button == GLFW.GLFW_MOUSE_BUTTON_LEFT;
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int button) {
            if (getBounds().contains(lx, ly)) {
                action.run();
            }
            return true;
        }

        @Override
        protected boolean onKeyPressed(int key, int mods) {
            if (isFocused() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_SPACE)) {
                action.run();
                return true;
            }
            return false;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                                  double elapsedSeconds) {
            OverlayPaint.fill(pipeline, getBounds(), isFocused() || isHovered()
                    ? ThemePalette.BORDER : ThemePalette.ELEVATED, 1.0f);
            OverlayPaint.label(pipeline, fontManager, textureManager, text,
                    getBounds().x() + 8.0f, getBounds().y() + 8.0f, 16.0f);
        }
    }

    private final class Header extends Button {
        final String tabId;
        final String title;
        final UiNode content;
        boolean dirty;
        private float downX;
        private float pointerX;
        private boolean dragging;
        private int downButton;

        Header(String id, String title, UiNode content) {
            super(title, () -> activate(id));
            this.tabId = Objects.requireNonNull(id, "id");
            this.title = Objects.requireNonNull(title, "title");
            this.content = content;
        }

        String label() {
            return dirty ? title + " *" : title;
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            downButton = button;
            downX = lx;
            pointerX = lx;
            dragging = false;
            return button == GLFW.GLFW_MOUSE_BUTTON_LEFT || button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE;
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            pointerX = lx;
            if (isPressed() && downButton == GLFW.GLFW_MOUSE_BUTTON_LEFT && Math.abs(lx - downX) > DRAG_THRESHOLD) {
                dragging = true;
            }
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int button) {
            boolean inside = getBounds().contains(lx, ly);
            if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
                if (inside) {
                    close(tabId);
                }
            } else if (dragging) {
                int index = (int) headers.stream()
                        .filter(h -> h != this && h.getBounds().x() + TAB_WIDTH / 2.0f < lx).count();
                move(tabId, index);
                dragging = false;
            } else if (inside && lx >= getBounds().x() + TAB_WIDTH - CLOSE_WIDTH) {
                close(tabId);
            } else if (inside) {
                activate(tabId);
            }
            return true;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                                  double elapsedSeconds) {
            float x = dragging ? getBounds().x() + pointerX - downX : getBounds().x();
            Rect2f r = new Rect2f(x, getBounds().y(), TAB_WIDTH - 2.0f, BAR_HEIGHT);
            OverlayPaint.fill(pipeline, r, tabId.equals(activeId) || isFocused()
                    ? ThemePalette.ELEVATED : ThemePalette.PANEL_SURFACE, 1.0f);
            OverlayPaint.label(pipeline, fontManager, textureManager, label(), x + 8.0f, r.y() + 8.0f, 16.0f);
            OverlayPaint.label(pipeline, fontManager, textureManager, "×", x + TAB_WIDTH - CLOSE_WIDTH + 6.0f,
                    r.y() + 8.0f, 16.0f);
        }
    }
}
