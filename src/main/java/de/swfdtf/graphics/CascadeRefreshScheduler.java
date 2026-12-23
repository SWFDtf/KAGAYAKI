package de.swfdtf.graphics;

/**
 * Zeitplan für die Aktualisierung der Shadow-Cascades: jede Cascade wird nur in jedem {@code period}-ten Frame neu
 * gerendert ({@code #1760}).
 *
 * <p>Die nahen Cascades (C1, C2) haben Periode 1, also 60 Hz. Die entfernten (C3, C4) haben Periode 2 und 4. Alle
 * Perioden beginnen bei Frame 0, deshalb rendern im ersten Frame alle Cascades. Eine übersprungene Cascade
 * behält ihre zuletzt gerenderte Matrix; das Halten der Matrix übernimmt der Aufrufer.
 */
public final class CascadeRefreshScheduler {

    private final int[] periods;

    /**
     * Erzeugt einen Zeitplan.
     *
     * @param periods Periode je Cascade in Frames, jeder Eintrag größer oder gleich 1
     * @throws IllegalArgumentException bei leerem Array oder Periode kleiner 1
     */
    public CascadeRefreshScheduler(int... periods) {
        if (periods.length == 0) {
            throw new IllegalArgumentException("Mindestens eine Cascade");
        }
        for (int p : periods) {
            if (p < 1) {
                throw new IllegalArgumentException("Periode muss >= 1 sein: " + p);
            }
        }
        this.periods = periods.clone();
    }

    /**
     * Standardplan: C1 und C2 jeden Frame, C3 jeden zweiten, C4 jeden vierten Frame.
     *
     * @return Zeitplan mit den Perioden {@code 1, 1, 2, 4}
     */
    public static CascadeRefreshScheduler standard() {
        return new CascadeRefreshScheduler(1, 1, 2, 4);
    }

    /**
     * Ob die Cascade in diesem Frame gerendert wird.
     *
     * @param cascade Index der Cascade ab 0
     * @param frame   Frame-Nummer ab 0
     * @return {@code true}, wenn gerendert wird
     */
    public boolean renders(int cascade, long frame) {
        return frame % periods[cascade] == 0;
    }

    /**
     * Anzahl der Cascade-Renders über einen Zeitraum.
     *
     * @param frames Anzahl der Frames ab Frame 0
     * @return Summe der Renders aller Cascades
     */
    public long renderCount(long frames) {
        long total = 0;
        for (int c = 0; c < periods.length; c++) {
            for (long f = 0; f < frames; f++) {
                if (renders(c, f)) {
                    total++;
                }
            }
        }
        return total;
    }

    /**
     * Anteil der eingesparten Renders gegenüber dem Rendern jeder Cascade in jedem Frame.
     *
     * @param frames Anzahl der Frames ab Frame 0, größer 0
     * @return Einsparung im Bereich {@code 0..1}
     */
    public double savingsRatio(long frames) {
        long full = (long) periods.length * frames;
        return 1.0 - (double) renderCount(frames) / full;
    }
}
