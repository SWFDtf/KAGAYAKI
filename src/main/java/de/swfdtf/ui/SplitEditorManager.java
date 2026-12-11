package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Split-Editor mit verschachtelten Editor-Gruppen und Tab-Leisten ({@code #1228}, {@code #1229}).
 *
 * <p>Die Gruppen sind die {@link TabWellNode}s eines {@link DockLayoutEngine}-Baums, ein Reiter ist ein Panel
 * darin. Jeder Reiter besitzt seine {@link SplitEditorPane}; beim Verschieben zwischen Gruppen wandert dieses
 * Objekt mit, Cursor und Scroll-Position bleiben daher unverändert. Maus: Linksklick aktiviert, Ziehen sortiert
 * um oder verschiebt in eine andere Gruppe, Mittelklick schließt (außer bei angehefteten Reitern), die Schaltfläche
 * am rechten Rand öffnet die Liste der Reiter, die nicht in die Leiste passen.</p>
 */
public final class SplitEditorManager extends UiNode {

    /** Höhe der Tab-Leiste. */
    public static final float TAB_HEIGHT = 26.0f;
    /** Breite eines Reiters. */
    public static final float TAB_WIDTH = 140.0f;
    /** Breite der Überlauf-Schaltfläche. */
    public static final float OVERFLOW_WIDTH = 24.0f;
    private static final float DRAG_THRESHOLD = 4.0f;

    /** Ein Reiter samt Ansicht. */
    public static final class Tab {
        private final String id;
        private final SplitEditorPane pane;
        private boolean pinned;
        private boolean preview;

        private Tab(String id, SplitEditorPane pane) {
            this.id = id;
            this.pane = pane;
        }

        /**
         * Liefert die Reiter-ID.
         *
         * @return ID
         */
        public String id() {
            return id;
        }

        /**
         * Liefert die Ansicht.
         *
         * @return Ansicht
         */
        public SplitEditorPane pane() {
            return pane;
        }

        /**
         * Prüft, ob der Reiter angeheftet ist.
         *
         * @return {@code true}, falls angeheftet
         */
        public boolean pinned() {
            return pinned;
        }

        /**
         * Prüft, ob der Reiter im kursiven Vorschaumodus ist.
         *
         * @return {@code true} für Vorschau
         */
        public boolean preview() {
            return preview;
        }

        /**
         * Liefert den Titel (Dateiname).
         *
         * @return Titel
         */
        public String title() {
            String path = pane.document().path();
            return path.substring(path.lastIndexOf('/') + 1);
        }
    }

    private final DockLayoutEngine dock = new DockLayoutEngine(new TabWellNode("group-0", List.of(), 0));
    private final Map<String, Tab> tabs = new LinkedHashMap<>();
    private int nextTab;
    private String activeGroup = "group-0";
    private String dragTab;
    private float dragStartX;
    private float dragStartY;
    private boolean dragging;
    private String overflowGroup;

    /** Erzeugt einen leeren Editor mit einer Gruppe. */
    public SplitEditorManager() {
        setBackgroundColorHex(ThemePalette.PANEL_SURFACE);
    }

    /**
     * Liefert die Gruppen-IDs in Baumreihenfolge.
     *
     * @return IDs
     */
    public List<String> groups() {
        return List.copyOf(dock.layout(width(), height()).wells().keySet());
    }

    /**
     * Liefert die aktive Gruppe.
     *
     * @return Gruppen-ID
     */
    public String activeGroup() {
        return activeGroup;
    }

    /**
     * Liefert die Reiter einer Gruppe in Anzeigereihenfolge.
     *
     * @param group Gruppen-ID
     * @return Reiter
     */
    public List<Tab> tabs(String group) {
        return well(group).tabs().stream().map(tabs::get).toList();
    }

    /**
     * Liefert den aktiven Reiter einer Gruppe.
     *
     * @param group Gruppen-ID
     * @return Reiter oder leer
     */
    public Optional<Tab> activeTab(String group) {
        return Optional.ofNullable(tabs.get(well(group).activeTab()));
    }

    /**
     * Öffnet ein Dokument in der aktiven Gruppe. Eine Vorschau ersetzt die bisherige Vorschau der Gruppe.
     *
     * @param document Dokument
     * @param preview  {@code true} für den Vorschaumodus
     * @return Reiter
     */
    public Tab open(SplitEditorDocument document, boolean preview) {
        Objects.requireNonNull(document, "document");
        for (Tab existing : tabs(activeGroup)) {
            if (existing.pane.document() == document) {
                existing.preview &= preview;
                activate(existing.id);
                return existing;
            }
        }
        Tab replaced = preview
                ? tabs(activeGroup).stream().filter(t -> t.preview).findFirst().orElse(null)
                : null;
        Tab tab = create(new SplitEditorPane(document));
        tab.preview = preview;
        dock.dock(tab.id, activeGroup, DockLayoutEngine.DockSide.CENTER);
        if (replaced != null) {
            close(replaced.id);
        }
        activate(tab.id);
        return tab;
    }

    /**
     * Teilt die Gruppe eines Reiters und zeigt dessen Dokument in der neuen Gruppe in einer unabhängigen Ansicht.
     *
     * @param tabId       Ausgangsreiter
     * @param orientation {@code HORIZONTAL} = nebeneinander, {@code VERTICAL} = übereinander
     * @return Reiter der neuen Gruppe
     */
    public Tab split(String tabId, SplitNode.Orientation orientation) {
        Tab source = tab(tabId);
        SplitEditorPane pane = new SplitEditorPane(source.pane.document());
        pane.setCursor(source.pane.cursor());
        pane.scrollTo(source.pane.scrollX(), source.pane.scrollY());
        Tab tab = create(pane);
        dock.dock(tab.id, groupOf(tabId), orientation == SplitNode.Orientation.HORIZONTAL
                ? DockLayoutEngine.DockSide.RIGHT : DockLayoutEngine.DockSide.BOTTOM);
        activate(tab.id);
        return tab;
    }

    /**
     * Aktiviert einen Reiter und fokussiert seine Ansicht.
     *
     * @param tabId Reiter
     */
    public void activate(String tabId) {
        String group = groupOf(tabId);
        well(group).activate(well(group).tabs().indexOf(tabId));
        activeGroup = group;
        refresh();
    }

    /**
     * Heftet einen Reiter an (er rückt zu den angehefteten nach vorn) oder löst ihn.
     *
     * @param tabId  Reiter
     * @param pinned neuer Zustand
     */
    public void setPinned(String tabId, boolean pinned) {
        Tab tab = tab(tabId);
        tab.pinned = pinned;
        tab.preview = false;
        TabWellNode well = well(groupOf(tabId));
        int others = (int) well.tabs().stream().filter(id -> !id.equals(tabId) && tabs.get(id).pinned).count();
        well.moveTab(tabId, others);
        refresh();
    }

    /**
     * Schließt einen Reiter; angeheftete Reiter sind geschützt.
     *
     * @param tabId Reiter
     * @return {@code true}, falls geschlossen
     */
    public boolean close(String tabId) {
        Tab tab = tab(tabId);
        if (tab.pinned) {
            return false;
        }
        dock.removePanel(tabId);
        tabs.remove(tabId);
        removeChild(tab.pane);
        tab.pane.dispose();
        refresh();
        return true;
    }

    /**
     * Verschiebt einen Reiter an eine Position einer Gruppe (Umsortieren oder Gruppenwechsel).
     *
     * @param tabId Reiter
     * @param group Zielgruppe
     * @param index Zielposition
     */
    public void move(String tabId, String group, int index) {
        if (!groupOf(tabId).equals(group)) {
            dock.dock(tabId, group, DockLayoutEngine.DockSide.CENTER);
        }
        well(group).moveTab(tabId, index);
        activate(tabId);
    }

    /**
     * Liefert den Bereich einer Gruppe (inklusive Tab-Leiste).
     *
     * @param group Gruppen-ID
     * @return Rechteck in logischen Koordinaten
     */
    public Rect2f groupBounds(String group) {
        DockLayoutEngine.PixelRect r = dock.layout(width(), height()).wells().get(group);
        return new Rect2f(getBounds().x() + r.x(), getBounds().y() + r.y(), r.width(), r.height());
    }

    /**
     * Liefert das Rechteck eines in der Leiste sichtbaren Reiters.
     *
     * @param tabId Reiter
     * @return Rechteck oder leer, falls der Reiter im Überlauf liegt
     */
    public Optional<Rect2f> tabBounds(String tabId) {
        String group = groupOf(tabId);
        int slot = visibleTabs(group).indexOf(tab(tabId));
        Rect2f g = groupBounds(group);
        return slot < 0 ? Optional.empty()
                : Optional.of(new Rect2f(g.x() + slot * TAB_WIDTH, g.y(), TAB_WIDTH, TAB_HEIGHT));
    }

    /**
     * Liefert die in der Leiste gezeigten Reiter; der aktive ist immer darunter.
     *
     * @param group Gruppen-ID
     * @return sichtbare Reiter
     */
    public List<Tab> visibleTabs(String group) {
        List<Tab> all = tabs(group);
        int fit = Math.max(1, (int) ((groupBounds(group).width() - OVERFLOW_WIDTH) / TAB_WIDTH));
        if (all.size() <= fit) {
            return all;
        }
        int first = Math.max(0, well(group).activeIndex() - fit + 1);
        return all.subList(first, first + fit);
    }

    /**
     * Liefert die Reiter der Überlauf-Liste.
     *
     * @param group Gruppen-ID
     * @return verdeckte Reiter
     */
    public List<Tab> overflowTabs(String group) {
        List<Tab> hidden = new ArrayList<>(tabs(group));
        hidden.removeAll(visibleTabs(group));
        return hidden;
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        refresh();
    }

    @Override
    public boolean dispatchMouseDown(float lx, float ly, int button) {
        if (!isVisible() || !isEnabled()) {
            return false;
        }
        if (overflowGroup != null) {
            String group = overflowGroup;
            overflowGroup = null;
            Rect2f g = groupBounds(group);
            List<Tab> hidden = overflowTabs(group);
            int row = (int) Math.floor((ly - g.y() - TAB_HEIGHT) / TAB_HEIGHT);
            if (lx >= g.right() - TAB_WIDTH && lx < g.right() && row >= 0 && row < hidden.size()) {
                activate(hidden.get(row).id);
                return true;
            }
        }
        for (String group : groups()) {
            Rect2f g = groupBounds(group);
            if (!g.contains(lx, ly)) {
                continue;
            }
            activeGroup = group;
            if (ly >= g.y() + TAB_HEIGHT) {
                refresh();
                return activeTab(group).map(t -> t.pane.dispatchMouseDown(lx, ly, button)).orElse(false);
            }
            if (lx >= g.right() - OVERFLOW_WIDTH && !overflowTabs(group).isEmpty()) {
                overflowGroup = group;
                return true;
            }
            List<Tab> shown = visibleTabs(group);
            int slot = (int) ((lx - g.x()) / TAB_WIDTH);
            if (slot < shown.size()) {
                Tab hit = shown.get(slot);
                if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
                    close(hit.id);
                } else {
                    activate(hit.id);
                    dragTab = hit.id;
                    dragStartX = lx;
                    dragStartY = ly;
                    dragging = false;
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public UiNode dispatchMouseMove(float lx, float ly) {
        if (dragTab != null && Math.hypot(lx - dragStartX, ly - dragStartY) > DRAG_THRESHOLD) {
            dragging = true;
        }
        return super.dispatchMouseMove(lx, ly);
    }

    @Override
    public boolean dispatchMouseUp(float lx, float ly, int button) {
        String dragged = dragTab;
        dragTab = null;
        if (dragged == null || !dragging || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.dispatchMouseUp(lx, ly, button);
        }
        dragging = false;
        for (String group : groups()) {
            Rect2f g = groupBounds(group);
            if (g.contains(lx, ly)) {
                int index = tabs(group).size();
                if (ly < g.y() + TAB_HEIGHT) {
                    List<Tab> shown = visibleTabs(group);
                    int slot = (int) ((lx - g.x()) / TAB_WIDTH);
                    if (slot < shown.size()) {
                        index = tabs(group).indexOf(shown.get(slot));
                    }
                }
                move(dragged, group, index);
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean dispatchCharTyped(char ch) {
        return activeTab(activeGroup).map(t -> t.pane.dispatchCharTyped(ch)).orElse(false);
    }

    @Override
    public boolean dispatchKeyPressed(int key, int mods) {
        return activeTab(activeGroup).map(t -> t.pane.dispatchKeyPressed(key, mods)).orElse(false);
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                       double elapsedSeconds) {
        super.render(pipeline, fontManager, textureManager, elapsedSeconds);
        if (!isVisible() || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        for (String group : groups()) {
            Rect2f g = groupBounds(group);
            for (Tab tab : visibleTabs(group)) {
                Rect2f r = tabBounds(tab.id).orElseThrow();
                boolean active = tab.id.equals(well(group).activeTab());
                UiRenderSupport.drawRect(pipeline, r.x(), r.y(), r.width() - 1.0f, r.height(),
                        active ? ThemePalette.ELEVATED : ThemePalette.PANEL_SURFACE, 1.0f);
                StudioWidgetPaint.text(pipeline, fontManager, textureManager, (tab.pinned ? "* " : "") + tab.title(),
                        r.x() + 8.0f, r.y() + 5.0f, 13.0f, ThemePalette.TEXT_PRIMARY, tab.preview);
                if (tab.pane.document().isDirty()) {
                    UiRenderSupport.drawRect(pipeline, r.right() - 14.0f, r.y() + 9.0f, 8.0f, 8.0f,
                            ThemePalette.WARNING, 1.0f);
                }
            }
            if (!overflowTabs(group).isEmpty()) {
                StudioWidgetPaint.text(pipeline, fontManager, textureManager, ">>",
                        g.right() - OVERFLOW_WIDTH + 4.0f, g.y() + 5.0f, 13.0f, ThemePalette.TEXT_MUTED, false);
            }
        }
        if (overflowGroup != null) {
            Rect2f g = groupBounds(overflowGroup);
            float y = g.y() + TAB_HEIGHT;
            for (Tab tab : overflowTabs(overflowGroup)) {
                UiRenderSupport.drawRect(pipeline, g.right() - TAB_WIDTH, y, TAB_WIDTH, TAB_HEIGHT,
                        ThemePalette.ELEVATED, 1.0f);
                StudioWidgetPaint.text(pipeline, fontManager, textureManager, tab.title(),
                        g.right() - TAB_WIDTH + 8.0f, y + 5.0f, 13.0f, ThemePalette.TEXT_PRIMARY, tab.preview);
                y += TAB_HEIGHT;
            }
        }
    }

    private Tab create(SplitEditorPane pane) {
        Tab tab = new Tab("tab-" + (++nextTab), pane);
        tabs.put(tab.id, tab);
        addChild(pane);
        pane.onEdit(() -> tabs.values().stream()
                .filter(t -> t.pane.document() == pane.document()).forEach(t -> t.preview = false));
        return tab;
    }

    private void refresh() {
        if (!dock.find(activeGroup).filter(TabWellNode.class::isInstance).isPresent()) {
            activeGroup = groups().get(0);
        }
        tabs.values().forEach(t -> {
            t.pane.setVisible(false);
            t.pane.setFocused(false);
        });
        for (String group : groups()) {
            Rect2f g = groupBounds(group);
            activeTab(group).ifPresent(t -> {
                t.pane.setVisible(true);
                t.pane.setFocused(group.equals(activeGroup));
                t.pane.layout(new Rect2f(g.x(), g.y() + TAB_HEIGHT, g.width(),
                        Math.max(0.0f, g.height() - TAB_HEIGHT)));
            });
        }
    }

    private Tab tab(String tabId) {
        return Objects.requireNonNull(tabs.get(tabId), () -> "Unbekannter Reiter " + tabId);
    }

    private TabWellNode well(String group) {
        return (TabWellNode) dock.find(group).orElseThrow(
                () -> new IllegalArgumentException("Unbekannte Gruppe " + group));
    }

    /**
     * Liefert die Gruppe eines Reiters.
     *
     * @param tabId Reiter
     * @return Gruppen-ID
     */
    public String groupOf(String tabId) {
        return dock.wellOf(tabId).orElseThrow(() -> new IllegalArgumentException("Unbekannter Reiter " + tabId)).id();
    }

    private int width() {
        return Math.round(getBounds().width());
    }

    private int height() {
        return Math.round(getBounds().height());
    }
}
