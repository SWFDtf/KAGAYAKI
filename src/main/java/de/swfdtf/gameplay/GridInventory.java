package de.swfdtf.gameplay;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 2D-Grid-Inventar mit Rechteck-Packing ({@code #4028}). Gegenstände belegen rechteckige Zellbereiche; die
 * Abmessungen liegen beim Aufrufer und nicht in der {@link ItemDefinition}. Jede Zelle hält höchstens einen
 * Gegenstand. Schlägt eine Operation fehl, bleibt der Zustand unverändert. Nicht thread-sicher.
 */
public final class GridInventory {

    /**
     * Ein platzierter Gegenstand.
     *
     * @param id     Instanz-ID des Gegenstands
     * @param x      linke Spalte
     * @param y      obere Zeile
     * @param width  Breite in Zellen
     * @param height Höhe in Zellen
     */
    public record Placement(UUID id, int x, int y, int width, int height) {

        /** Prüft die Komponenten. */
        public Placement {
            if (id == null) {
                throw new IllegalArgumentException("id darf nicht null sein");
            }
            if (width < 1 || height < 1) {
                throw new IllegalArgumentException("Abmessungen müssen >= 1 sein: " + width + "x" + height);
            }
        }
    }

    /**
     * Freie Startposition für ein Rechteck.
     *
     * @param x linke Spalte
     * @param y obere Zeile
     */
    public record Cell(int x, int y) {
    }

    private final int columns;
    private final int rows;
    private final UUID[] cells;
    private final Map<UUID, Placement> placements = new LinkedHashMap<>();

    /**
     * Erzeugt ein leeres Grid.
     *
     * @param columns Spalten ({@code >= 1})
     * @param rows    Zeilen ({@code >= 1})
     */
    public GridInventory(int columns, int rows) {
        if (columns < 1 || rows < 1) {
            throw new IllegalArgumentException("Grid muss mindestens 1x1 groß sein: " + columns + "x" + rows);
        }
        this.columns = columns;
        this.rows = rows;
        this.cells = new UUID[columns * rows];
    }

    /**
     * Liefert die Spaltenanzahl.
     *
     * @return Spalten
     */
    public int columns() {
        return columns;
    }

    /**
     * Liefert die Zeilenanzahl.
     *
     * @return Zeilen
     */
    public int rows() {
        return rows;
    }

    /**
     * Platziert einen Gegenstand an einer festen Position.
     *
     * @param id     Instanz-ID (darf noch nicht platziert sein)
     * @param x      linke Spalte
     * @param y      obere Zeile
     * @param width  Breite
     * @param height Höhe
     * @return {@code true}, wenn platziert; {@code false} bei Kollision, Überlauf oder doppelter ID
     */
    public boolean place(UUID id, int x, int y, int width, int height) {
        Placement candidate = new Placement(id, x, y, width, height);
        if (placements.containsKey(id) || !fits(x, y, width, height, null)) {
            return false;
        }
        stamp(candidate, id);
        placements.put(id, candidate);
        return true;
    }

    /**
     * Sucht die erste freie Position (zeilenweise von oben links) für ein Rechteck.
     *
     * @param width  Breite
     * @param height Höhe
     * @return Position oder leer, wenn kein Platz ist
     */
    public Optional<Cell> findFirstFit(int width, int height) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Abmessungen müssen >= 1 sein: " + width + "x" + height);
        }
        for (int y = 0; y + height <= rows; y++) {
            for (int x = 0; x + width <= columns; x++) {
                if (fits(x, y, width, height, null)) {
                    return Optional.of(new Cell(x, y));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Platziert einen Gegenstand an der ersten freien Position.
     *
     * @param id     Instanz-ID
     * @param width  Breite
     * @param height Höhe
     * @return {@code true}, wenn platziert
     */
    public boolean tryAutoPlace(UUID id, int width, int height) {
        Optional<Cell> cell = findFirstFit(width, height);
        return cell.isPresent() && place(id, cell.get().x(), cell.get().y(), width, height);
    }

    /**
     * Dreht einen Gegenstand um 90° (Breite und Höhe vertauschen) und behält die obere linke Ecke bei.
     *
     * @param id Instanz-ID
     * @return {@code true}, wenn gedreht; {@code false} bei unbekannter ID, Überlauf oder Kollision
     */
    public boolean rotate(UUID id) {
        Placement current = placements.get(id);
        if (current == null) {
            return false;
        }
        Placement rotated = new Placement(id, current.x(), current.y(), current.height(), current.width());
        return relocate(current, rotated);
    }

    /**
     * Verschiebt einen Gegenstand auf eine neue obere linke Ecke.
     *
     * @param id Instanz-ID
     * @param x  neue linke Spalte
     * @param y  neue obere Zeile
     * @return {@code true}, wenn verschoben
     */
    public boolean move(UUID id, int x, int y) {
        Placement current = placements.get(id);
        if (current == null) {
            return false;
        }
        return relocate(current, new Placement(id, x, y, current.width(), current.height()));
    }

    /**
     * Entfernt einen Gegenstand.
     *
     * @param id Instanz-ID
     * @return {@code true}, wenn er vorhanden war
     */
    public boolean remove(UUID id) {
        Placement current = placements.remove(id);
        if (current == null) {
            return false;
        }
        stamp(current, null);
        return true;
    }

    /**
     * Liefert die Platzierung eines Gegenstands.
     *
     * @param id Instanz-ID
     * @return Platzierung oder leer
     */
    public Optional<Placement> placement(UUID id) {
        return Optional.ofNullable(placements.get(id));
    }

    /**
     * Liefert den Gegenstand in einer Zelle.
     *
     * @param x Spalte
     * @param y Zeile
     * @return Instanz-ID oder leer
     */
    public Optional<UUID> at(int x, int y) {
        return Optional.ofNullable(cells[index(x, y)]);
    }

    /**
     * Liefert alle Platzierungen in Einfügereihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<Placement> placements() {
        return List.copyOf(placements.values());
    }

    /**
     * Zählt die belegten Zellen.
     *
     * @return Anzahl belegter Zellen
     */
    public int occupiedCells() {
        int count = 0;
        for (UUID cell : cells) {
            if (cell != null) {
                count++;
            }
        }
        return count;
    }

    private boolean relocate(Placement current, Placement target) {
        if (!fits(target.x(), target.y(), target.width(), target.height(), current.id())) {
            return false;
        }
        stamp(current, null);
        stamp(target, target.id());
        placements.put(target.id(), target);
        return true;
    }

    /**
     * Prüft, ob ein Rechteck im Grid liegt und nur frei oder vom Gegenstand {@code ignored} belegt ist.
     */
    private boolean fits(int x, int y, int width, int height, UUID ignored) {
        if (x < 0 || y < 0 || x + width > columns || y + height > rows) {
            return false;
        }
        for (int cy = y; cy < y + height; cy++) {
            for (int cx = x; cx < x + width; cx++) {
                UUID occupant = cells[cy * columns + cx];
                if (occupant != null && !occupant.equals(ignored)) {
                    return false;
                }
            }
        }
        return true;
    }

    private void stamp(Placement p, UUID value) {
        for (int y = p.y(); y < p.y() + p.height(); y++) {
            for (int x = p.x(); x < p.x() + p.width(); x++) {
                cells[index(x, y)] = value;
            }
        }
    }

    private int index(int x, int y) {
        if (x < 0 || y < 0 || x >= columns || y >= rows) {
            throw new IllegalArgumentException("Zelle außerhalb des Grids: " + x + "," + y);
        }
        return y * columns + x;
    }
}
