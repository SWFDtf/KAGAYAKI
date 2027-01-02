package de.swfdtf.graphics;

import java.text.BreakIterator;
import java.util.Arrays;
import java.util.Locale;

/** Cluster-Grenzen des JDK. Der Web-Build ersetzt die Klasse, weil TeaVM keinen {@link BreakIterator} kennt. */
final class GraphemeBoundaries {

    private GraphemeBoundaries() {
    }

    /** Aufsteigende Grenzen, beginnend bei 0. */
    static int[] of(String s) {
        BreakIterator it = BreakIterator.getCharacterInstance(Locale.ROOT);
        it.setText(s);
        int[] bounds = new int[s.length() + 1];
        int n = 1;
        for (int e = it.next(); e != BreakIterator.DONE; e = it.next()) {
            bounds[n++] = e;
        }
        return Arrays.copyOf(bounds, n);
    }
}
