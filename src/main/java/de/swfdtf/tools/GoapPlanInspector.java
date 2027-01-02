package de.swfdtf.tools;

import de.swfdtf.ai.GoapTrace;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import de.swfdtf.ui.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * Suchbaum einer GOAP-Planung im Studio-Overlay ({@code #4460}): je Knoten eine Zeile mit g, h und f, der gewählte
 * Minimalpfad hervorgehoben, verworfene Aktionen mit der fehlenden Vorbedingung.
 */
public final class GoapPlanInspector extends VBox {

    /**
     * Eine Zeile der Anzeige.
     *
     * @param depth    Tiefe im Suchbaum
     * @param text     Beschriftung
     * @param chosen   Teil des gewählten Pfads
     * @param rejected verworfene Aktion
     */
    public record Row(int depth, String text, boolean chosen, boolean rejected) {
    }

    private final List<Row> rows = new ArrayList<>();

    /**
     * Baut die Anzeige aus einem Suchprotokoll.
     *
     * @param trace    Protokoll einer Suche
     * @param factName Name eines Faktbits
     */
    public GoapPlanInspector(GoapTrace trace, IntFunction<String> factName) {
        if (!trace.nodes().isEmpty()) {
            collect(trace, factName, 0, 0);
        }
        setSpacing(2.0f);
        for (Row row : rows) {
            TextWidget line = new TextWidget("  ".repeat(row.depth()) + row.text());
            line.setFontSize(14.0f).setColorHex(row.chosen() ? ThemePalette.ACCENT_HOVER
                    : row.rejected() ? ThemePalette.WARNING : ThemePalette.TEXT_PRIMARY);
            addChild(line);
        }
    }

    /**
     * Zeilen in Anzeigereihenfolge (Tiefensuche).
     *
     * @return Zeilen
     */
    public List<Row> rows() {
        return List.copyOf(rows);
    }

    private void collect(GoapTrace trace, IntFunction<String> factName, int id, int depth) {
        GoapTrace.Node node = trace.nodes().get(id);
        boolean chosen = trace.path().contains(id);
        String name = node.action().isEmpty() ? "Start" : node.action();
        rows.add(new Row(depth, (chosen ? "> " : "") + name + "  g=" + node.g() + " h=" + node.h() + " f=" + node.f(),
                chosen, false));
        for (GoapTrace.Node child : trace.nodes()) {
            if (child.parent() == id) {
                collect(trace, factName, child.id(), depth + 1);
            }
        }
        for (GoapTrace.Rejection rejection : trace.rejections()) {
            if (rejection.parent() == id) {
                String why = rejection.procedural() ? "Prozedural-Check" : "fehlt: "
                        + String.join(", ", rejection.missing().stream().map(factName::apply).toList());
                rows.add(new Row(depth + 1, "x " + rejection.action() + "  (" + why + ")", false, true));
            }
        }
    }
}
