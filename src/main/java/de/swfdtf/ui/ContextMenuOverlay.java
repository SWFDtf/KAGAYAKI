package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Right-click contextual popup menu ({@code #0421}) clamped within the logical {@code 1920x1080}
 * viewport, closing cleanly when clicking outside or pressing {@code Escape}.
 */
public class ContextMenuOverlay extends Screen {

    /** Canonical screen registry name. */
    public static final String SCREEN_NAME = "context_menu_overlay";

    private static final float MENU_WIDTH = 240.0f;
    private static final float ENTRY_HEIGHT = 38.0f;
    private static final float LOGICAL_W = 1920.0f;
    private static final float LOGICAL_H = 1080.0f;

    /**
     * Single actionable entry shown in a {@link ContextMenuOverlay}.
     *
     * @param label   entry text (e.g., {@code "Load"}, {@code "Overwrite"}, {@code "Delete"})
     * @param enabled whether the action may be clicked
     * @param action  callback executed when clicked
     * @param children submenu entries (empty for none)
     */
    public record MenuEntry(String label, boolean enabled, Runnable action, List<MenuEntry> children) {

        /** Kopiert die Untereinträge. */
        public MenuEntry {
            children = List.copyOf(children);
        }

        /**
         * Eintrag ohne Untermenü.
         *
         * @param label   Text
         * @param enabled anklickbar
         * @param action  Rückruf
         */
        public MenuEntry(String label, boolean enabled, Runnable action) {
            this(label, enabled, action, List.of());
        }
    }

    private final Fixed rootContainer;
    private final Frame menuBox;
    private final VBox entriesBox;
    private final List<MenuEntry> entries = new ArrayList<>();
    private final List<TextButton> buttons = new ArrayList<>();

    /**
     * Creates a hidden modal context menu overlay ({@code Z = 960}).
     */
    public ContextMenuOverlay() {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR - 40, true);
        setVisible(false);

        this.rootContainer = new Fixed() {
            @Override
            public UiNode dispatchMouseMove(float lx, float ly) {
                pointerMoved(lx, ly);
                return super.dispatchMouseMove(lx, ly);
            }
        };
        addAnimator(this::tickSubmenu);
        this.menuBox = new Frame();
        this.menuBox.setBackgroundColorHex(ThemePalette.PANEL_SURFACE)
                .setBorderColorHex(ThemePalette.ACCENT_IDLE)
                .setBorderThickness(1.5f)
                .setCornerRadius(6.0f)
                .setPadding(6.0f, 6.0f);
        this.entriesBox = new VBox();
        this.entriesBox.setSpacing(4.0f);
        this.entriesBox.setFillWidth(true);
        this.menuBox.addChild(this.entriesBox);
        this.rootContainer.addChildAt(this.menuBox, 0.0f, 0.0f, MENU_WIDTH, 120.0f);
        setRoot(this.rootContainer);

        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, 0, this::close);
    }

    /**
     * Populates entries and opens the context menu near {@code (anchorX, anchorY)}.
     *
     * @param anchorX desired X position in logical pixels
     * @param anchorY desired Y position in logical pixels
     * @param items   ordered context menu actions
     */
    public void openAt(float anchorX, float anchorY, List<MenuEntry> items) {
        Objects.requireNonNull(items, "items must not be null");
        closeSubmenu();
        lastX = Float.NaN;
        this.entries.clear();
        this.entries.addAll(items);
        this.entriesBox.clearChildren();
        this.buttons.clear();

        for (MenuEntry entry : items) {
            TextButton btn = UiMediaSupport.createActionButton(
                    entry.label(), MENU_WIDTH - 12.0f, ENTRY_HEIGHT, () -> {
                        if (entry.enabled() && entry.children().isEmpty()) {
                            close();
                            if (entry.action() != null) {
                                entry.action().run();
                            }
                        }
                    });
            btn.setEnabled(entry.enabled());
            if (!entry.enabled()) {
                btn.setAlpha(0.45f);
            }
            this.buttons.add(btn);
            this.entriesBox.addChild(btn);
        }

        float totalH = Math.max(48.0f, items.size() * (ENTRY_HEIGHT + 4.0f) + 12.0f);
        float clampedX = Math.clamp(anchorX, 8.0f, LOGICAL_W - MENU_WIDTH - 8.0f);
        float clampedY = Math.clamp(anchorY, 8.0f, LOGICAL_H - totalH - 8.0f);

        this.rootContainer.clearChildren();
        this.rootContainer.addChildAt(this.menuBox, clampedX, clampedY, MENU_WIDTH, totalH);
        setVisible(true);
        layout(LOGICAL_W, LOGICAL_H);
    }

    private static final double REST_SECONDS = 0.4;

    private Frame submenu;
    private int submenuOwner = -1;
    private int hoveredIndex = -1;
    private float apexX;
    private float apexY;
    private double restSeconds;
    private float lastX = Float.NaN;
    private float lastY = Float.NaN;
    private SafeMenuHoverTriangle corridor;

    /**
     * Liefert die Grenzen des offenen Untermenüs ({@code #1948}).
     *
     * @return Rechteck oder {@code null} ohne Untermenü
     */
    public Rect2f getSubmenuBounds() {
        return submenu == null ? null : submenu.getBounds();
    }

    /**
     * Liefert den Index des Eintrags, dem das offene Untermenü gehört.
     *
     * @return Index oder {@code -1}
     */
    public int getSubmenuOwner() {
        return submenuOwner;
    }

    private void pointerMoved(float lx, float ly) {
        if (lx == lastX && ly == lastY) {
            return;
        }
        lastX = lx;
        lastY = ly;
        restSeconds = 0.0;
        hoveredIndex = -1;
        for (int i = 0; i < buttons.size(); i++) {
            if (buttons.get(i).getBounds().contains(lx, ly)) {
                hoveredIndex = i;
            }
        }
        if (submenu != null) {
            if (hoveredIndex == submenuOwner) {
                apexX = lx;
                apexY = ly;
                corridor = SafeMenuHoverTriangle.between(apexX, apexY, submenu.getBounds());
                return;
            }
            if (submenu.getBounds().contains(lx, ly) || corridor != null && corridor.contains(lx, ly)) {
                return;
            }
        }
        if (hoveredIndex >= 0) {
            openSubmenu(hoveredIndex, lx, ly);
        }
    }

    private void tickSubmenu(double dt) {
        if (submenu == null || hoveredIndex < 0 || hoveredIndex == submenuOwner) {
            return;
        }
        restSeconds += dt;
        if (restSeconds >= REST_SECONDS) {
            Rect2f b = buttons.get(hoveredIndex).getBounds();
            openSubmenu(hoveredIndex, b.centerX(), b.centerY());
        }
    }

    private void openSubmenu(int index, float lx, float ly) {
        closeSubmenu();
        MenuEntry owner = entries.get(index);
        if (!owner.enabled() || owner.children().isEmpty()) {
            return;
        }
        VBox box = new VBox();
        box.setSpacing(4.0f);
        box.setFillWidth(true);
        for (MenuEntry child : owner.children()) {
            TextButton button = UiMediaSupport.createActionButton(
                    child.label(), MENU_WIDTH - 12.0f, ENTRY_HEIGHT, () -> {
                        close();
                        if (child.action() != null) {
                            child.action().run();
                        }
                    });
            button.setEnabled(child.enabled());
            box.addChild(button);
        }
        submenu = new Frame();
        submenu.setBackgroundColorHex(ThemePalette.PANEL_SURFACE)
                .setBorderColorHex(ThemePalette.ACCENT_IDLE)
                .setBorderThickness(1.5f)
                .setCornerRadius(6.0f)
                .setPadding(6.0f, 6.0f);
        submenu.addChild(box);
        Rect2f menu = menuBox.getBounds();
        float height = Math.max(48.0f, owner.children().size() * (ENTRY_HEIGHT + 4.0f) + 12.0f);
        float x = menu.right() + MENU_WIDTH <= LOGICAL_W ? menu.right() : menu.x() - MENU_WIDTH;
        float y = Math.clamp(buttons.get(index).getBounds().y() - 6.0f, 8.0f, LOGICAL_H - height - 8.0f);
        rootContainer.addChildAt(submenu, x, y, MENU_WIDTH, height);
        submenuOwner = index;
        apexX = lx;
        apexY = ly;
        layout(LOGICAL_W, LOGICAL_H);
        corridor = SafeMenuHoverTriangle.between(apexX, apexY, submenu.getBounds());
    }

    private void closeSubmenu() {
        if (submenu != null) {
            rootContainer.removeChild(submenu);
            submenu = null;
        }
        submenuOwner = -1;
        corridor = null;
    }

    /**
     * Handles a pointer click at {@code (lx, ly)}, closing immediately with zero leak-through
     * if the click falls outside the popup frame.
     *
     * @param lx     logical click X
     * @param ly     logical click Y
     * @param button GLFW mouse button index
     * @return {@code true} if the overlay was open and consumed the click
     */
    public boolean handlePointerClick(float lx, float ly, int button) {
        if (!isVisible()) {
            return false;
        }
        Rect2f box = menuBox.getBounds();
        if (!box.contains(lx, ly) && (submenu == null || !submenu.getBounds().contains(lx, ly))) {
            close();
            return true;
        }
        return rootContainer.dispatchMouseDown(lx, ly, button);
    }

    /**
     * Hides this context menu overlay cleanly.
     */
    public void close() {
        closeSubmenu();
        setVisible(false);
    }

    /**
     * Returns active menu bounds in logical pixels.
     *
     * @return menu card {@link Rect2f}
     */
    public Rect2f getMenuBounds() {
        return menuBox.getBounds();
    }

    /**
     * Returns immutable list of rendered entry buttons.
     *
     * @return context menu buttons
     */
    public List<TextButton> getEntryButtons() {
        return Collections.unmodifiableList(buttons);
    }
}
