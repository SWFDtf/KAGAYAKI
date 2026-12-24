package de.swfdtf.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Dockbares Mehrfenster-Layout ({@code #1889}): Werkzeugfenster an Nord/Süd/Ost/West oder als Tab-Gruppe, gespeichert
 * als JSON. Fassade über {@link DockLayoutEngine}.
 */
public final class DockLayoutManager {

    /** Andockzone relativ zur Mittelfläche. */
    public enum Zone {
        /** Oben. */
        NORTH,
        /** Unten. */
        SOUTH,
        /** Rechts. */
        EAST,
        /** Links. */
        WEST
    }

    private final DockLayoutEngine engine;

    /**
     * Erzeugt ein Layout mit einem Mittel-Panel.
     *
     * @param centerPanelId Panel der Mittelfläche
     */
    public DockLayoutManager(String centerPanelId) {
        this(new DockLayoutEngine(new TabWellNode("center",
                List.of(Objects.requireNonNull(centerPanelId, "centerPanelId")), 0)));
    }

    private DockLayoutManager(DockLayoutEngine engine) {
        this.engine = engine;
    }

    /**
     * Dockt ein Panel an eine Seite eines anderen Panels.
     *
     * @param panelId anzudockendes Panel
     * @param anchorPanelId bereits angedocktes Bezugspanel
     * @param zone Seite
     * @param share Flächenanteil des neuen Panels (0..1)
     */
    public void dock(String panelId, String anchorPanelId, Zone zone, double share) {
        DockLayoutEngine.DockSide side = switch (zone) {
            case NORTH -> DockLayoutEngine.DockSide.TOP;
            case SOUTH -> DockLayoutEngine.DockSide.BOTTOM;
            case EAST -> DockLayoutEngine.DockSide.RIGHT;
            case WEST -> DockLayoutEngine.DockSide.LEFT;
        };
        boolean first = zone == Zone.NORTH || zone == Zone.WEST;
        engine.dock(panelId, wellId(anchorPanelId), side, first ? share : 1.0 - share);
    }

    /**
     * Legt ein Panel als Reiter in die Gruppe eines anderen.
     *
     * @param panelId Panel
     * @param anchorPanelId Bezugspanel
     */
    public void dockAsTab(String panelId, String anchorPanelId) {
        engine.dock(panelId, wellId(anchorPanelId), DockLayoutEngine.DockSide.CENTER);
    }

    private String wellId(String panelId) {
        return engine.wellOf(panelId)
                .orElseThrow(() -> new IllegalArgumentException("Panel nicht angedockt: " + panelId)).id();
    }

    /**
     * Zugrunde liegender Docking-Baum (Layout, Splitter, Entfernen).
     *
     * @return Engine
     */
    public DockLayoutEngine engine() {
        return engine;
    }

    /**
     * Speichert die Geometrie als JSON.
     *
     * @param file Zieldatei
     * @throws UncheckedIOException bei Schreibfehlern
     */
    public void save(Path file) {
        try {
            Files.writeString(file, engine.toJson(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Stellt ein gespeichertes Layout wieder her.
     *
     * @param file Quelldatei
     * @return Layout
     * @throws UncheckedIOException bei Lesefehlern
     */
    public static DockLayoutManager load(Path file) {
        try {
            return new DockLayoutManager(DockLayoutEngine.fromJson(Files.readString(file, StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
