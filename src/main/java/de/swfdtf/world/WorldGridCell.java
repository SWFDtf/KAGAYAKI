package de.swfdtf.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Eine Zelle des WorldPartition-Rasters ({@code #3822}): ganzzahlige Rasterkoordinate, achsenparallele Weltgrenzen,
 * deklarierte Abhängigkeiten (gemeinsam genutzte Assets) und der vom {@link WorldStreamingScheduler} gepflegte
 * Streaming-Zustand.
 *
 * <p>Zustand und Abhängigkeiten werden nur vom Hauptthread verändert; der Zustand ist {@code volatile}, damit
 * Diagnosewerkzeuge ihn aus anderen Threads lesen können.</p>
 */
public final class WorldGridCell {

    /**
     * Streaming-Zustand einer Zelle.
     */
    public enum State {
        /** Nicht geladen. */
        UNLOADED,
        /** Abhängigkeiten und Zellnutzlast werden im Hintergrund geladen. */
        LOADING,
        /** Geladen, wartet auf (budgetierte) Aktivierung im Hauptthread. */
        LOADED,
        /** Aktivierung läuft schrittweise im Hauptthread. */
        ACTIVATING,
        /** Vollständig aktiv. */
        ACTIVE,
        /** Laden ist fehlgeschlagen. */
        FAILED
    }

    private final int x;
    private final int y;
    private final int z;
    private final int index;
    private final double minX;
    private final double minY;
    private final double minZ;
    private final double size;
    private final List<String> dependencies = new ArrayList<>();
    private volatile State state = State.UNLOADED;

    WorldGridCell(int x, int y, int z, int index, double size) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.index = index;
        this.size = size;
        this.minX = x * size;
        this.minY = y * size;
        this.minZ = z * size;
    }

    /**
     * Rasterkoordinate X.
     *
     * @return Zellindex entlang X
     */
    public int x() {
        return x;
    }

    /**
     * Rasterkoordinate Y (bei 2D-Rastern immer {@code 0}).
     *
     * @return Zellindex entlang Y
     */
    public int y() {
        return y;
    }

    /**
     * Rasterkoordinate Z.
     *
     * @return Zellindex entlang Z
     */
    public int z() {
        return z;
    }

    /**
     * Linearer Index im Raster.
     *
     * @return Index in {@code [0, cellCount)}
     */
    public int index() {
        return index;
    }

    /**
     * Kantenlänge der Zelle in Welteinheiten.
     *
     * @return Zellgröße
     */
    public double size() {
        return size;
    }

    /**
     * Weltmittelpunkt X.
     *
     * @return Mittelpunkt X
     */
    public double centerX() {
        return minX + size * 0.5;
    }

    /**
     * Weltmittelpunkt Y.
     *
     * @return Mittelpunkt Y
     */
    public double centerY() {
        return minY + size * 0.5;
    }

    /**
     * Weltmittelpunkt Z.
     *
     * @return Mittelpunkt Z
     */
    public double centerZ() {
        return minZ + size * 0.5;
    }

    /**
     * Quadrierter Abstand eines Punkts zur Zellbox (0 innerhalb).
     *
     * @param px      Punkt X
     * @param py      Punkt Y
     * @param pz      Punkt Z
     * @param planar  {@code true}, um Y zu ignorieren (2D-Raster)
     * @return quadrierter Abstand
     */
    public double distanceSquared(double px, double py, double pz, boolean planar) {
        double dx = axisDistance(px, minX);
        double dz = axisDistance(pz, minZ);
        double dy = planar ? 0.0 : axisDistance(py, minY);
        return dx * dx + dy * dy + dz * dz;
    }

    private double axisDistance(double p, double min) {
        if (p < min) {
            return min - p;
        }
        double max = min + size;
        return p > max ? p - max : 0.0;
    }

    /**
     * Deklarierte Abhängigkeiten (Asset-Schlüssel), in Einfügereihenfolge.
     *
     * @return unveränderliche Sicht
     */
    public List<String> dependencies() {
        return Collections.unmodifiableList(dependencies);
    }

    /**
     * Fügt eine Abhängigkeit hinzu (Duplikate werden ignoriert). Nur im Zustand {@link State#UNLOADED} erlaubt.
     *
     * @param key Asset-Schlüssel
     * @throws IllegalStateException wenn die Zelle bereits gestreamt wird
     */
    public void addDependency(String key) {
        Objects.requireNonNull(key, "key");
        if (state != State.UNLOADED) {
            throw new IllegalStateException("Abhängigkeiten nur im Zustand UNLOADED änderbar: " + this);
        }
        if (!dependencies.contains(key)) {
            dependencies.add(key);
        }
    }

    /**
     * Aktueller Streaming-Zustand.
     *
     * @return Zustand
     */
    public State state() {
        return state;
    }

    void setState(State state) {
        this.state = state;
    }

    @Override
    public String toString() {
        return "WorldGridCell[" + x + "," + y + "," + z + " " + state + "]";
    }
}
