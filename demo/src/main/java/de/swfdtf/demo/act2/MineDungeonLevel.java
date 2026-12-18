package de.swfdtf.demo.act2;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Eine begehbare Stollen-Ebene des Zwergenmine-Dungeons ({@code #3042}, {@code snowwhite_mine_dungeon}).
 *
 * <p>Kachelzeichen: {@code #} Wand, {@code .} Boden, {@code =} Lore-Schiene (begehbar), {@code S} Start,
 * {@code E} Ausgang (erst nach gelöstem Kristalllicht-Rätsel offen), {@code a}/{@code b}/{@code c} Zwerg
 * ({@link Ability#PICKAXE}/{@link Ability#LANTERN}/{@link Ability#WINCH}), der sich beim Betreten anschließt,
 * {@code X} Geröll-Tor (nur passierbar, wenn alle Fähigkeiten aus {@link #gateAbilities()} gleichzeitig in der
 * Gruppe sind: kooperative Zwergen-Fähigkeiten), {@code ~} Abgrund (erst nach Lore-Brücke passierbar),
 * {@code L} Lore-Station (mit {@link Ability#WINCH} wird die Schienenbrücke über alle {@code ~} gelegt),
 * {@code K} Kristallaltar (mit {@link Ability#LANTERN} wird das Lichträtsel gelöst, sofern es lösbar ist).</p>
 *
 * @param number        Ebenen-Nummer ({@code 1..3})
 * @param id            stabile ID
 * @param label         vJava-Label der Ebene in {@code demo/akt2}
 * @param title         Anzeigename
 * @param rows          Kachelzeilen gleicher Länge
 * @param gateAbilities Fähigkeiten, die das Geröll-Tor {@code X} gemeinsam verlangt (leer = kein Tor erlaubt)
 * @param puzzle        Kristalllicht-Rätsel des Altars {@code K}
 */
public record MineDungeonLevel(
        int number,
        String id,
        String label,
        String title,
        List<String> rows,
        Set<Ability> gateAbilities,
        CrystalLightPuzzle puzzle) {

    /** Zwergen-Fähigkeit, jeweils von einem anschließbaren Zwerg getragen. */
    public enum Ability {
        /** Spitzhacke (Zwerg {@code a}): bricht Geröll. */
        PICKAXE('a'),
        /** Laterne (Zwerg {@code b}): bringt Kristalle zum Leuchten. */
        LANTERN('b'),
        /** Winde (Zwerg {@code c}): bedient die Lore-Station. */
        WINCH('c');

        private final char tile;

        Ability(char tile) {
            this.tile = tile;
        }

        /**
         * Liefert das Kachelzeichen des zugehörigen Zwergs.
         *
         * @return Zeichen
         */
        public char tile() {
            return tile;
        }
    }

    /** Validiert Zeilen und kapselt Sammlungen unveränderlich. */
    public MineDungeonLevel {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(puzzle, "puzzle");
        rows = List.copyOf(rows);
        if (rows.isEmpty() || rows.get(0).isEmpty()) {
            throw new IllegalArgumentException("Ebene ohne Kacheln");
        }
        int width = rows.get(0).length();
        for (String row : rows) {
            if (row.length() != width) {
                throw new IllegalArgumentException("Ungleiche Zeilenlängen in Ebene " + id);
            }
        }
        gateAbilities = gateAbilities.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(gateAbilities));
    }

    /**
     * Liefert die Breite in Kacheln.
     *
     * @return Breite
     */
    public int width() {
        return rows.get(0).length();
    }

    /**
     * Liefert die Höhe in Kacheln.
     *
     * @return Höhe
     */
    public int height() {
        return rows.size();
    }

    /**
     * Liefert das Kachelzeichen; außerhalb des Gitters {@code #}.
     *
     * @param x Spalte
     * @param y Zeile
     * @return Zeichen
     */
    public char tile(int x, int y) {
        if (x < 0 || y < 0 || y >= rows.size() || x >= width()) {
            return '#';
        }
        return rows.get(y).charAt(x);
    }

    /**
     * Zählt die Kacheln eines Zeichens.
     *
     * @param tile Kachelzeichen
     * @return Anzahl
     */
    public int count(char tile) {
        int n = 0;
        for (String row : rows) {
            for (int i = 0; i < row.length(); i++) {
                if (row.charAt(i) == tile) {
                    n++;
                }
            }
        }
        return n;
    }
}
