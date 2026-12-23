package de.swfdtf.graphics;

import java.util.Optional;

/**
 * Verteilt eine Panorama-Bühne über mehrere Displays mit konfigurierbarer Rahmen-Kompensation ({@code #1588}).
 *
 * <p>Die Panorama-Koordinate läuft über alle Displays hinweg. Zwischen zwei Displays liegt ein physischer Rahmen
 * (Bezel) der Breite {@code gap}. Ohne Kompensation belegt der Rahmen Panorama-Fläche: Ein Sprite, das im Rahmen
 * liegt, ist unsichtbar, und beim Übergang überspringt die Bewegung genau die Rahmenbreite. Mit Kompensation
 * ({@code compensateBezel = true}) entfällt die Lücke, und die Panorama-Koordinate läuft ohne Sprung weiter.
 */
public final class SpanDisplayProjector {

    private final int[] widths;
    private final int[] starts;
    private final int panoramaWidth;

    /**
     * Erzeugt einen Projektor für nebeneinander liegende Displays.
     *
     * @param widths Breite jedes Displays in Pixeln, alle positiv
     * @param gaps Rahmenbreite zwischen Display {@code i} und {@code i+1}, nicht negativ,
     *     Länge {@code widths.length - 1}
     * @param compensateBezel {@code true}, wenn der Rahmen aus der Panorama-Fläche herausgerechnet wird
     */
    public SpanDisplayProjector(int[] widths, int[] gaps, boolean compensateBezel) {
        if (widths.length == 0) {
            throw new IllegalArgumentException("Mindestens ein Display nötig");
        }
        if (gaps.length != widths.length - 1) {
            throw new IllegalArgumentException("gaps braucht Länge widths.length - 1");
        }
        this.widths = widths.clone();
        this.starts = new int[widths.length];
        int cursor = 0;
        for (int i = 0; i < widths.length; i++) {
            if (widths[i] <= 0) {
                throw new IllegalArgumentException("Displaybreite muss positiv sein");
            }
            starts[i] = cursor;
            cursor += widths[i];
            if (i < gaps.length) {
                if (gaps[i] < 0) {
                    throw new IllegalArgumentException("Rahmenbreite darf nicht negativ sein");
                }
                cursor += compensateBezel ? 0 : gaps[i];
            }
        }
        this.panoramaWidth = cursor;
    }

    /**
     * Gesamtbreite der Panorama-Bühne in Panorama-Pixeln.
     *
     * @return Breite
     */
    public int panoramaWidth() {
        return panoramaWidth;
    }

    /**
     * Ordnet eine Panorama-Koordinate einem Display zu.
     *
     * @param panoramaX Panorama-Koordinate, im Bereich {@code [0, panoramaWidth)}
     * @return Display-Index und lokale X-Koordinate, leer wenn die Position im Rahmen liegt
     */
    public Optional<Position> project(int panoramaX) {
        if (panoramaX < 0 || panoramaX >= panoramaWidth) {
            throw new IllegalArgumentException("Panorama-Koordinate außerhalb der Bühne: " + panoramaX);
        }
        for (int i = widths.length - 1; i >= 0; i--) {
            if (panoramaX >= starts[i]) {
                int local = panoramaX - starts[i];
                return local < widths[i] ? Optional.of(new Position(i, local)) : Optional.empty();
            }
        }
        return Optional.empty();
    }

    /**
     * Sichtbare Position auf einem Display.
     *
     * @param display Index des Displays
     * @param localX X-Koordinate innerhalb des Displays
     */
    public record Position(int display, int localX) {
    }
}
