package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Lichtschacht-Okkluder aus einer 2D-Alpha-Maske ({@code #1773}, CPU-Modell): Spalten mit einer Alpha unter dem
 * Schwellwert lassen die Sonnenstrahlen durch, Spalten darüber (Zinnen, Mauern) blockieren sie. Jeder zusammen-
 * hängende Durchlass ergibt ein eigenes Strahlbündel.
 */
public final class LightShaftOccluder {

    private LightShaftOccluder() {
    }

    /**
     * Strahlbündel als halb-offenes Spaltenintervall {@code [startX, endX)}.
     *
     * @param startX erste durchgelassene Spalte
     * @param endX   erste nicht mehr durchgelassene Spalte
     */
    public record Bundle(int startX, int endX) {
    }

    /**
     * Ermittelt die Strahlbündel einer Alpha-Zeile. Eine Spalte lässt Licht durch, wenn ihre Alpha kleiner als der
     * Schwellwert ist; NaN gilt als blockierend.
     *
     * @param alphaRow  Alpha-Werte einer Zeile in {@code [0, 1]}
     * @param threshold Schwellwert in {@code [0, 1]}; Alpha darunter lässt Licht durch
     * @return zusammenhängende Durchlässe in Spaltenreihenfolge
     */
    public static List<Bundle> shaftBundles(float[] alphaRow, float threshold) {
        List<Bundle> bundles = new ArrayList<>();
        int start = -1;
        for (int x = 0; x < alphaRow.length; x++) {
            boolean open = alphaRow[x] < threshold;
            if (open && start < 0) {
                start = x;
            } else if (!open && start >= 0) {
                bundles.add(new Bundle(start, x));
                start = -1;
            }
        }
        if (start >= 0) {
            bundles.add(new Bundle(start, alphaRow.length));
        }
        return bundles;
    }

    /**
     * Markiert pro Spalte, ob der Sonnenstrahl blockiert wird.
     *
     * @param alphaRow  Alpha-Werte einer Zeile
     * @param threshold Schwellwert; Alpha ab diesem Wert blockiert
     * @return {@code true} je Spalte, wenn blockiert
     */
    public static boolean[] blockedColumns(float[] alphaRow, float threshold) {
        boolean[] blocked = new boolean[alphaRow.length];
        for (int x = 0; x < alphaRow.length; x++) {
            blocked[x] = !(alphaRow[x] < threshold);
        }
        return blocked;
    }
}
