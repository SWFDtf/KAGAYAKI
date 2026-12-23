package de.swfdtf.ui;

import de.swfdtf.core.PieceTable;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Schwebende Mini-Toolbar über einer Code- oder Canvas-Auswahl ({@code #1295}) mit den Aktionen
 * {@code Wrap in if}, {@code Extract label} und {@code Align center}.
 */
public final class FloatingActionToolbar extends HBox {

    private static final float BUTTON_WIDTH = 150.0f;
    private static final float HEIGHT = 32.0f;
    private static final float GAP = 8.0f;

    private SplitEditorDocument document;
    private int firstLine;
    private int lastLine;
    private String pendingName = "extracted";

    /** Erzeugt eine zunächst unsichtbare Toolbar. */
    public FloatingActionToolbar() {
        setVisible(false);
    }

    /**
     * Setzt den Namen für das nächste {@code Extract label}.
     *
     * @param name Label-Name
     */
    public void setLabelName(String name) {
        pendingName = name;
    }

    /**
     * Zeigt die Code-Aktionen über der Auswahl.
     *
     * @param source Dokument
     * @param first  erste markierte Zeile (0-basiert)
     * @param last   letzte markierte Zeile (inklusive)
     * @param anchor Rechteck der Auswahl
     */
    public void showForCode(SplitEditorDocument source, int first, int last, Rect2f anchor) {
        document = source;
        firstLine = first;
        lastLine = last;
        clearChildren();
        addChild(new TextButton("Wrap in if", () -> {
            wrapInIf(document, firstLine, lastLine, "True");
            setVisible(false);
        }));
        addChild(new TextButton("Extract label", () -> {
            if (extractLabel(document, firstLine, lastLine, pendingName)) {
                setVisible(false);
            }
        }));
        place(anchor);
    }

    /**
     * Zeigt die Canvas-Aktion über dem selektierten Element.
     *
     * @param source Skript
     * @param line   1-basierte Zeile des AST-Knotens
     * @param anchor Rechteck des Elements
     */
    public void showForCanvas(SplitEditorDocument source, int line, Rect2f anchor) {
        clearChildren();
        addChild(new TextButton("Align center", () -> {
            TransformGizmo.write(source, line, "xalign", 0.5f);
            setVisible(false);
        }));
        place(anchor);
    }

    private void place(Rect2f anchor) {
        getChildren().forEach(c -> c.setPreferredSize(BUTTON_WIDTH, HEIGHT));
        float width = getChildren().size() * (BUTTON_WIDTH + GAP);
        float y = anchor.y() - HEIGHT - GAP;
        setVisible(true);
        layout(new Rect2f(Math.max(0, anchor.x() + (anchor.width() - width) / 2),
                y < 0 ? anchor.y() + anchor.height() + GAP : y, width, HEIGHT));
    }

    private static int commonIndent(List<String> lines) {
        return lines.stream().filter(l -> !l.isBlank())
                .mapToInt(l -> l.length() - l.stripLeading().length()).min().orElse(0);
    }

    private static List<String> lines(PieceTable table, int first, int last) {
        List<String> lines = new ArrayList<>();
        for (int i = first; i <= last; i++) {
            lines.add(table.line(i));
        }
        return lines;
    }

    private static void replaceLines(SplitEditorDocument document, int first, int last, String text) {
        PieceTable table = document.table();
        int start = table.lineStart(first);
        int end = table.lineStart(last) + table.line(last).length();
        document.replace(start, end - start, text);
    }

    /**
     * Umschließt Zeilen mit einem {@code if}-Block.
     *
     * @param document  Dokument
     * @param first     erste Zeile
     * @param last      letzte Zeile
     * @param condition Bedingung
     */
    static void wrapInIf(SplitEditorDocument document, int first, int last, String condition) {
        List<String> body = lines(document.table(), first, last);
        StringBuilder out = new StringBuilder(" ".repeat(commonIndent(body)) + "if " + condition + ":");
        body.forEach(l -> out.append('\n').append(l.isBlank() ? "" : "    " + l));
        replaceLines(document, first, last, out.toString());
    }

    /**
     * Lagert Zeilen in ein neues Label am Dateiende aus und ersetzt sie durch {@code call <name>}.
     *
     * @param document Dokument
     * @param first    erste Zeile
     * @param last     letzte Zeile
     * @param name     neuer Label-Name
     * @return {@code false}, falls der Name ungültig oder vergeben ist
     */
    static boolean extractLabel(SplitEditorDocument document, int first, int last, String name) {
        PieceTable table = document.table();
        if (!name.matches("[\\p{L}_][\\p{L}\\p{N}_]*")
                || Pattern.compile("(?m)^\\s*label\\s+" + name + "\\b").matcher(table.text()).find()) {
            return false;
        }
        List<String> body = lines(table, first, last);
        int indent = commonIndent(body);
        StringBuilder label = new StringBuilder("\n\nlabel " + name + ":");
        body.forEach(l -> label.append('\n').append(l.isBlank() ? "" : "    " + l.substring(indent)));
        label.append("\n    return\n");
        replaceLines(document, first, last, " ".repeat(indent) + "call " + name);
        int end = document.table().length();
        document.replace(end, 0, label.toString());
        return true;
    }
}
