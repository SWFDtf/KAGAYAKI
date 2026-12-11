package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Blatt des Docking-Baums ({@code #1222}): ein Tab-Container mit geordneten Panel-IDs und aktivem Reiter.
 */
public final class TabWellNode extends DockNode {

    /** Mindestbreite eines Tab-Containers in Pixeln. */
    public static final int MIN_WIDTH = 64;
    /** Mindesthöhe eines Tab-Containers in Pixeln (Reiterleiste + Inhalt). */
    public static final int MIN_HEIGHT = 48;

    private final List<String> tabs = new ArrayList<>();
    private int activeIndex;

    /**
     * Erzeugt einen Tab-Container.
     *
     * @param id          Knoten-ID
     * @param tabs        Panel-IDs in Reiterreihenfolge
     * @param activeIndex aktiver Reiter (wird geklemmt)
     */
    public TabWellNode(String id, List<String> tabs, int activeIndex) {
        super(id);
        this.tabs.addAll(tabs);
        this.activeIndex = tabs.isEmpty() ? 0 : Math.clamp(activeIndex, 0, tabs.size() - 1);
    }

    /**
     * Liefert die Panel-IDs (unveränderliche Kopie).
     *
     * @return Reiter
     */
    public List<String> tabs() {
        return List.copyOf(tabs);
    }

    /**
     * Liefert den aktiven Reiterindex.
     *
     * @return Index
     */
    public int activeIndex() {
        return activeIndex;
    }

    /**
     * Liefert die aktive Panel-ID.
     *
     * @return Panel-ID oder {@code null} bei leerem Container
     */
    public String activeTab() {
        return tabs.isEmpty() ? null : tabs.get(activeIndex);
    }

    /**
     * Aktiviert einen Reiter.
     *
     * @param index Reiterindex
     */
    public void activate(int index) {
        activeIndex = Math.clamp(index, 0, Math.max(0, tabs.size() - 1));
    }

    /**
     * Fügt ein Panel als aktiven Reiter hinzu.
     *
     * @param panelId Panel-ID
     */
    public void addTab(String panelId) {
        tabs.add(panelId);
        activeIndex = tabs.size() - 1;
    }

    /**
     * Entfernt ein Panel.
     *
     * @param panelId Panel-ID
     * @return {@code true}, falls vorhanden
     */
    public boolean removeTab(String panelId) {
        int idx = tabs.indexOf(panelId);
        if (idx < 0) {
            return false;
        }
        tabs.remove(idx);
        if (activeIndex >= idx && activeIndex > 0) {
            activeIndex--;
        }
        return true;
    }

    /**
     * Verschiebt einen Reiter an eine neue Position; der aktive Reiter bleibt aktiv.
     *
     * @param panelId Panel-ID
     * @param index   Zielposition (wird geklemmt)
     */
    public void moveTab(String panelId, int index) {
        String active = activeTab();
        if (tabs.remove(panelId)) {
            tabs.add(Math.clamp(index, 0, tabs.size()), panelId);
            activeIndex = tabs.indexOf(active);
        }
    }

    @Override
    public int minWidth(int splitterThickness) {
        return MIN_WIDTH;
    }

    @Override
    public int minHeight(int splitterThickness) {
        return MIN_HEIGHT;
    }

    @Override
    public int depth() {
        return 0;
    }
}
