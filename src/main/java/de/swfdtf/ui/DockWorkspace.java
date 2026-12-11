package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Docking-Fläche mit ziehbaren Panel-Headern und Drop-Zonen-Overlay samt Live-Vorschau ({@code #1230}).
 *
 * <p>Beim Ziehen eines Headers erscheinen über dem Tab-Container unter dem Zeiger fünf Zielzonen (Kompass).
 * Die Vorschau entsteht, indem derselbe Andock-Vorgang auf einer Kopie des Baums ausgeführt wird; sie entspricht
 * daher exakt dem Ergebnis beim Loslassen. Ein seitlich angedocktes Panel erhält 30 % der Zielausdehnung, mindestens
 * aber seine gespeicherte Mindestgröße.</p>
 */
public final class DockWorkspace extends UiNode {

    /** Höhe der Header-Leiste eines Tab-Containers. */
    public static final float HEADER_HEIGHT = 24.0f;
    /** Breite eines Header-Reiters (bei Platzmangel gleichmäßig schmaler). */
    public static final float HEADER_TAB_WIDTH = 110.0f;
    /** Anteil, den ein seitlich angedocktes Panel erhält. */
    public static final double DOCKED_SHARE = 0.3;
    private static final float ZONE = 32.0f;
    private static final float ZONE_STEP = 36.0f;
    private static final float DRAG_THRESHOLD = 4.0f;

    private static final class Panel {
        private String title;
        private UiNode content;
        private int minWidth;
        private int minHeight;

        private Panel(String title) {
            this.title = title;
        }
    }

    private record Target(String well, DockLayoutEngine.DockSide side) {
    }

    private final Map<String, Panel> panels = new LinkedHashMap<>();
    private DockLayoutEngine dock;
    private String pressed;
    private float pressX;
    private float pressY;
    private boolean dragging;
    private Target hover;
    private String hoverWell;
    private Rect2f preview;

    /**
     * Erzeugt eine Docking-Fläche.
     *
     * @param dock Docking-Baum
     */
    public DockWorkspace(DockLayoutEngine dock) {
        this.dock = Objects.requireNonNull(dock, "dock");
        setBackgroundColorHex(ThemePalette.CANVAS_BG);
    }

    /**
     * Registriert Titel und Inhalt eines Panels.
     *
     * @param panelId Panel-ID
     * @param title   Header-Titel
     * @param content Inhalt oder {@code null}
     */
    public void register(String panelId, String title, UiNode content) {
        Panel panel = panel(panelId);
        panel.title = title;
        if (panel.content != null) {
            removeChild(panel.content);
        }
        panel.content = content;
        if (content != null) {
            addChild(content);
        }
        refresh();
    }

    /**
     * Speichert die Mindestgröße eines Panels.
     *
     * @param panelId Panel-ID
     * @param width   Mindestbreite in Pixeln
     * @param height  Mindesthöhe in Pixeln
     */
    public void setMinimumSize(String panelId, int width, int height) {
        Panel panel = panel(panelId);
        panel.minWidth = width;
        panel.minHeight = height;
    }

    /**
     * Liefert den Docking-Baum.
     *
     * @return Baum
     */
    public DockLayoutEngine dock() {
        return dock;
    }

    /**
     * Tauscht den Docking-Baum aus (Perspektivwechsel) und layoutet neu.
     *
     * @param engine neuer Baum
     */
    public void setDock(DockLayoutEngine engine) {
        dock = Objects.requireNonNull(engine, "engine");
        endDrag();
        refresh();
    }

    /**
     * Liefert den Bereich eines Tab-Containers.
     *
     * @param wellId Container-ID
     * @return Rechteck in logischen Koordinaten
     */
    public Rect2f wellBounds(String wellId) {
        return toBounds(dock.layout(width(), height()).wells().get(wellId));
    }

    /**
     * Liefert das Rechteck des Header-Reiters eines Panels.
     *
     * @param panelId Panel-ID
     * @return Rechteck
     */
    public Rect2f headerBounds(String panelId) {
        TabWellNode well = dock.wellOf(panelId)
                .orElseThrow(() -> new IllegalArgumentException("Nicht angedockt: " + panelId));
        Rect2f r = wellBounds(well.id());
        float w = tabWidth(r, well);
        return new Rect2f(r.x() + well.tabs().indexOf(panelId) * w, r.y(), w, HEADER_HEIGHT);
    }

    /**
     * Liefert das Rechteck einer Zielzone über einem Tab-Container.
     *
     * @param wellId Container-ID
     * @param side   Zone
     * @return Rechteck
     */
    public Rect2f zoneBounds(String wellId, DockLayoutEngine.DockSide side) {
        Rect2f r = wellBounds(wellId);
        float x = r.x() + (r.width() - ZONE) * 0.5f;
        float y = r.y() + (r.height() - ZONE) * 0.5f;
        return switch (side) {
            case CENTER -> new Rect2f(x, y, ZONE, ZONE);
            case LEFT -> new Rect2f(x - ZONE_STEP, y, ZONE, ZONE);
            case RIGHT -> new Rect2f(x + ZONE_STEP, y, ZONE, ZONE);
            case TOP -> new Rect2f(x, y - ZONE_STEP, ZONE, ZONE);
            case BOTTOM -> new Rect2f(x, y + ZONE_STEP, ZONE, ZONE);
        };
    }

    /**
     * Liefert die berechnete Ziel-Bounding-Box, solange der Zeiger auf einer Zone steht.
     *
     * @return Vorschau oder leer
     */
    public Optional<Rect2f> previewBounds() {
        return Optional.ofNullable(preview);
    }

    /**
     * Prüft, ob das Kompass-Overlay sichtbar ist.
     *
     * @return {@code true} während eines Ziehvorgangs über einem gültigen Ziel
     */
    public boolean isOverlayVisible() {
        return hoverWell != null;
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        refresh();
    }

    @Override
    public boolean dispatchMouseDown(float lx, float ly, int button) {
        if (!isVisible() || !isEnabled() || !getBounds().contains(lx, ly)) {
            return false;
        }
        for (String wellId : dock.layout(width(), height()).wells().keySet()) {
            Rect2f r = wellBounds(wellId);
            if (r.contains(lx, ly) && ly < r.y() + HEADER_HEIGHT) {
                TabWellNode well = (TabWellNode) dock.find(wellId).orElseThrow();
                int slot = (int) ((lx - r.x()) / tabWidth(r, well));
                if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && slot < well.tabs().size()) {
                    pressed = well.tabs().get(slot);
                    pressX = lx;
                    pressY = ly;
                    well.activate(slot);
                    refresh();
                }
                return true;
            }
        }
        return super.dispatchMouseDown(lx, ly, button);
    }

    @Override
    public UiNode dispatchMouseMove(float lx, float ly) {
        if (pressed == null) {
            return super.dispatchMouseMove(lx, ly);
        }
        dragging |= Math.hypot(lx - pressX, ly - pressY) > DRAG_THRESHOLD;
        if (dragging) {
            updateHover(lx, ly);
        }
        return this;
    }

    @Override
    public boolean dispatchMouseUp(float lx, float ly, int button) {
        if (pressed == null) {
            return super.dispatchMouseUp(lx, ly, button);
        }
        if (dragging) {
            updateHover(lx, ly);
            if (hover != null) {
                apply(dock, pressed, hover);
            }
        }
        endDrag();
        refresh();
        return true;
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                       double elapsedSeconds) {
        super.render(pipeline, fontManager, textureManager, elapsedSeconds);
        if (!isVisible() || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        for (String wellId : dock.layout(width(), height()).wells().keySet()) {
            TabWellNode well = (TabWellNode) dock.find(wellId).orElseThrow();
            for (String id : well.tabs()) {
                Rect2f r = headerBounds(id);
                UiRenderSupport.drawRect(pipeline, r.x(), r.y(), r.width() - 1.0f, r.height(),
                        id.equals(well.activeTab()) ? ThemePalette.ELEVATED : ThemePalette.PANEL_SURFACE, 1.0f);
                StudioWidgetPaint.text(pipeline, fontManager, textureManager, panel(id).title,
                        r.x() + 6.0f, r.y() + 4.0f, 13.0f, ThemePalette.TEXT_PRIMARY, false);
            }
        }
        if (preview != null) {
            UiRenderSupport.drawRect(pipeline, preview.x(), preview.y(), preview.width(), preview.height(),
                    ThemePalette.ACCENT_IDLE, 0.35f);
        }
        if (hoverWell != null) {
            for (DockLayoutEngine.DockSide side : DockLayoutEngine.DockSide.values()) {
                Rect2f z = zoneBounds(hoverWell, side);
                boolean active = hover != null && hover.side() == side;
                UiRenderSupport.drawRect(pipeline, z.x(), z.y(), z.width(), z.height(),
                        active ? ThemePalette.ACTIVE_SELECTED : ThemePalette.ACCENT_HOVER, 0.6f);
            }
        }
    }

    private void updateHover(float lx, float ly) {
        Target found = null;
        hoverWell = null;
        for (String wellId : dock.layout(width(), height()).wells().keySet()) {
            TabWellNode well = (TabWellNode) dock.find(wellId).orElseThrow();
            if (!wellBounds(wellId).contains(lx, ly) || well.tabs().equals(List.of(pressed))) {
                continue;
            }
            hoverWell = wellId;
            for (DockLayoutEngine.DockSide side : DockLayoutEngine.DockSide.values()) {
                if (zoneBounds(wellId, side).contains(lx, ly)) {
                    found = new Target(wellId, side);
                }
            }
        }
        if (!Objects.equals(found, hover)) {
            hover = found;
            preview = null;
            if (found != null) {
                DockLayoutEngine copy = DockLayoutEngine.fromJson(dock.toJson());
                apply(copy, pressed, found);
                preview = toBounds(copy.layout(width(), height()).wells()
                        .get(copy.wellOf(pressed).orElseThrow().id()));
            }
        }
    }

    private void apply(DockLayoutEngine engine, String panelId, Target target) {
        DockLayoutEngine.DockSide side = target.side();
        if (side == DockLayoutEngine.DockSide.CENTER) {
            engine.dock(panelId, target.well(), side);
            return;
        }
        // Erst entfernen: dadurch kann sich die Ausdehnung des Ziels noch ändern.
        engine.removePanel(panelId);
        DockLayoutEngine.PixelRect r = engine.layout(width(), height()).wells().get(target.well());
        boolean horizontal = side == DockLayoutEngine.DockSide.LEFT || side == DockLayoutEngine.DockSide.RIGHT;
        int available = Math.max(0, (horizontal ? r.width() : r.height()) - engine.splitterThickness());
        Panel panel = panel(panelId);
        int minimum = horizontal ? panel.minWidth : panel.minHeight;
        int keep = horizontal ? TabWellNode.MIN_WIDTH : TabWellNode.MIN_HEIGHT;
        int docked = Math.max((int) Math.round(available * DOCKED_SHARE), minimum);
        docked = Math.min(docked, Math.max(0, available - keep));
        boolean dockedFirst = side == DockLayoutEngine.DockSide.LEFT || side == DockLayoutEngine.DockSide.TOP;
        double ratio = available == 0 ? 0.5 : (double) (dockedFirst ? docked : available - docked) / available;
        engine.dock(panelId, target.well(), side, ratio);
    }

    private void refresh() {
        panels.values().stream().filter(p -> p.content != null).forEach(p -> p.content.setVisible(false));
        for (String wellId : dock.layout(width(), height()).wells().keySet()) {
            String active = ((TabWellNode) dock.find(wellId).orElseThrow()).activeTab();
            if (active != null && panel(active).content != null) {
                Rect2f r = wellBounds(wellId);
                panel(active).content.setVisible(true);
                panel(active).content.layout(new Rect2f(r.x(), r.y() + HEADER_HEIGHT, r.width(),
                        Math.max(0.0f, r.height() - HEADER_HEIGHT)));
            }
        }
    }

    private void endDrag() {
        pressed = null;
        dragging = false;
        hover = null;
        hoverWell = null;
        preview = null;
    }

    private static float tabWidth(Rect2f well, TabWellNode node) {
        return Math.min(HEADER_TAB_WIDTH, well.width() / Math.max(1, node.tabs().size()));
    }

    private Panel panel(String panelId) {
        return panels.computeIfAbsent(panelId, Panel::new);
    }

    private Rect2f toBounds(DockLayoutEngine.PixelRect r) {
        return new Rect2f(getBounds().x() + r.x(), getBounds().y() + r.y(), r.width(), r.height());
    }

    private int width() {
        return Math.round(getBounds().width());
    }

    private int height() {
        return Math.round(getBounds().height());
    }
}
