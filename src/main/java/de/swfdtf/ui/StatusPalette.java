package de.swfdtf.ui;

import de.swfdtf.graphics.ColorBlindnessFilter;

import java.util.Objects;

/**
 * Statusfarben je Farbfehlsichtigkeit ({@code #1834}). Für Protanopie, Deuteranopie und Tritanopie ersetzen
 * hochkontrastige Paletten die Standardfarben; sie halten unter LMS-Simulation paarweise einen CIEDE2000-Abstand
 * von mindestens 25 und gegen {@link ThemePalette#CANVAS_BG} einen Kontrast von mindestens 3:1. Zusätzlich trägt
 * jeder Status eine eigene Form ({@link Status#symbolRows()}), damit die Farbe nie der einzige Träger ist.
 */
public final class StatusPalette {

    /** Statusarten mit redundantem Symbol (7×7-Raster, {@code #} = gefüllt). */
    public enum Status {
        /** Erfolg: Haken. */
        SUCCESS("......#", ".....##", "#...##.", "##.##..", ".###...", "..#....", "......."),
        /** Warnung: Dreieck. */
        WARNING("...#...", "...#...", "..###..", "..###..", ".#####.", ".#####.", "#######"),
        /** Fehler: Kreuz. */
        ERROR("##...##", "###.###", ".#####.", "..###..", ".#####.", "###.###", "##...##"),
        /** Hinweis: i. */
        INFO("..###..", "..###..", ".......", ".###...", "..##...", "..##...", ".####..");

        private final String[] rows;

        Status(String... rows) {
            this.rows = rows;
        }

        /**
         * Symbolzeilen von oben nach unten.
         *
         * @return Kopie des 7×7-Rasters
         */
        public String[] symbolRows() {
            return rows.clone();
        }
    }

    private static final StatusPalette STANDARD = new StatusPalette(
            ThemePalette.SUCCESS, ThemePalette.WARNING, ThemePalette.ERROR, ThemePalette.ACCENT_HOVER);
    private static final StatusPalette PROTAN = new StatusPalette("#166d43", "#ffff3f", "#a400bc", "#ffdfff");
    private static final StatusPalette DEUTAN = new StatusPalette("#0c7634", "#ffff00", "#961cc7", "#e5eaff");
    private static final StatusPalette TRITAN = new StatusPalette("#006d76", "#ffd100", "#b3008a", "#bef7ff");

    private final String[] colors;

    private StatusPalette(String... colors) {
        this.colors = colors;
    }

    /**
     * Palette zum Barrierefreiheitsmodus.
     *
     * @param mode Modus; alle außer den drei Dichromasien liefern die Standardfarben
     * @return Palette
     */
    public static StatusPalette forMode(ColorBlindnessFilter.AccessibilityMode mode) {
        return switch (Objects.requireNonNull(mode, "mode")) {
            case PROTANOPIA -> PROTAN;
            case DEUTERANOPIA -> DEUTAN;
            case TRITANOPIA -> TRITAN;
            case NONE, HIGH_CONTRAST, GRAYSCALE -> STANDARD;
        };
    }

    /**
     * Farbe eines Status.
     *
     * @param status Status
     * @return Hex-Farbe
     */
    public String color(Status status) {
        return colors[status.ordinal()];
    }
}
