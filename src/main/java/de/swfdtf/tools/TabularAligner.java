package de.swfdtf.tools;

import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;

/** Richtet eine Zahlenspalte am Dezimaltrennzeichen der Sprache aus ({@code #2723}). */
public final class TabularAligner {

    private TabularAligner() {
    }

    /**
     * Berechnet die Einzüge einer Zahlenspalte.
     *
     * @param cells  Zellen der Spalte
     * @param locale Sprache, bestimmt das Dezimaltrennzeichen
     * @param width  gemessene Textbreite
     * @return Einzug je Zelle, sodass alle Trennzeichen (bzw. Zahlenenden) übereinanderstehen
     */
    public static double[] offsets(List<String> cells, Locale locale, ToDoubleFunction<String> width) {
        char separator = DecimalFormatSymbols.getInstance(locale).getDecimalSeparator();
        double[] before = cells.stream().mapToDouble(cell -> {
            int at = cell.lastIndexOf(separator);
            return width.applyAsDouble(at < 0 ? cell : cell.substring(0, at));
        }).toArray();
        double widest = 0;
        for (double value : before) {
            widest = Math.max(widest, value);
        }
        for (int i = 0; i < before.length; i++) {
            before[i] = widest - before[i];
        }
        return before;
    }
}
