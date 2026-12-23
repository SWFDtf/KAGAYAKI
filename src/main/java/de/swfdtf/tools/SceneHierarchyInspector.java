package de.swfdtf.tools;

import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.UiNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Laufzeit-Inspektor des Szenengraphen ({@code #1334}): Ebenen und Knoten mit Sichtbarkeits-Umschalter.
 *
 * <p>Die Schalter wirken direkt auf den lebenden {@link SceneGraph}, also ab dem nächsten gerenderten Frame.</p>
 */
public final class SceneHierarchyInspector extends UiNode {

    private static final float ROW = 22.0f;

    private final SceneGraph graph;
    private final List<TextButton> buttons = new ArrayList<>();

    private record Row(String text, Runnable toggle) {
    }

    /**
     * Erzeugt den Inspektor.
     *
     * @param graph lebender Szenengraph
     */
    public SceneHierarchyInspector(SceneGraph graph) {
        this.graph = Objects.requireNonNull(graph, "graph");
    }

    /**
     * Liefert die angezeigten Zeilen.
     *
     * @return Texte in Zeichenreihenfolge
     */
    public List<String> rows() {
        return collect().stream().map(Row::text).toList();
    }

    /**
     * Schaltet die Sichtbarkeit einer Zeile um (wie ein Klick).
     *
     * @param row Zeilenindex
     */
    public void toggle(int row) {
        collect().get(row).toggle().run();
        layout(getBounds());
    }

    private List<Row> collect() {
        List<Row> rows = new ArrayList<>();
        for (SceneLayer layer : graph.getLayersSorted()) {
            rows.add(new Row(mark(layer.isVisible()) + " Ebene " + layer.getName(),
                    () -> layer.setVisible(!layer.isVisible())));
            for (SceneNode node : layer.getNodes()) {
                String name = node.getTag() != null ? node.getTag() : node.getId();
                rows.add(new Row("    " + mark(node.isVisible()) + " " + node.getClass().getSimpleName() + " " + name,
                        () -> node.setVisible(!node.isVisible())));
            }
        }
        return rows;
    }

    private static String mark(boolean visible) {
        return visible ? "[x]" : "[ ]";
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        List<Row> rows = collect();
        while (buttons.size() < rows.size()) {
            int index = buttons.size();
            TextButton button = new TextButton("", () -> toggle(index));
            button.setFontSize(14.0f);
            buttons.add(button);
            addChild(button);
        }
        for (int i = 0; i < buttons.size(); i++) {
            boolean visible = i < rows.size();
            buttons.get(i).setVisible(visible);
            if (visible) {
                buttons.get(i).setText(rows.get(i).text());
                buttons.get(i).layout(new Rect2f(area.x(), area.y() + i * ROW, area.width(), ROW));
            }
        }
    }
}
