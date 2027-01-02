package de.swfdtf.tools;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Headless-Clipping- und Overlap-Detektor für Pseudolokalisierung ({@code #2644}).
 *
 * <p>Prüft einen bereits gelayouteten {@link UiNode}-Baum auf Text, der seinen Container überläuft
 * ({@link #CODE_TEXT_OVERFLOW}), und auf Geschwister-Textfelder, deren Begrenzungsrechtecke sich überlappen
 * ({@link #CODE_TEXT_OVERLAP}). Die Textmaße berechnet {@link StyledTextLayout} mit einem {@link FontManager},
 * also ohne GL-Kontext. Der Aufrufer legt die Texte in der Pseudo-Locale an (z. B. über
 * {@link PseudoLocEngine}) und ruft vorher {@code root.layout(...)} auf.
 *
 * <p>Ein Befund trägt den exakten Widget-Pfad: Segmente aus der {@code id} des Knotens, sonst aus Klassenname
 * und Index unter dem Elternteil, getrennt durch {@code /}. {@link #run(UiNode, PrintStream)} gibt den Bericht
 * aus und liefert den CI-Exit-Code {@code 1} bei mindestens einem Befund, sonst {@code 0}.
 *
 * <p>Nicht abgedeckt: das automatische Rendern aller registrierten Screens (braucht den GL-Kontext des Studios).
 * Geprüft werden die Layout-Bounds eines übergebenen Baums.
 */
public final class PseudoLocLayoutAuditor {

    /** Diagnosecode: Text läuft über die Innenfläche seines Knotens hinaus. */
    public static final String CODE_TEXT_OVERFLOW = "TEXT_OVERFLOW";
    /** Diagnosecode: zwei Textknoten derselben Eltern überlappen sich. */
    public static final String CODE_TEXT_OVERLAP = "TEXT_OVERLAP";

    private static final float LINE_SPACING = 1.1f;
    private static final String TEXT_COLOR = "#f0f6fc";
    private static final float EPSILON = 0.5f;
    private static final FontManager FONTS = new FontManager();

    /**
     * Ein Befund.
     *
     * @param path exakter Widget-Pfad des betroffenen Knotens
     * @param code Diagnosecode
     * @param message Beschreibung mit Maßen
     */
    public record Finding(String path, String code, String message) {

        /**
         * Prüft die Felder.
         *
         * @param path Widget-Pfad
         * @param code Diagnosecode
         * @param message Beschreibung
         * @throws NullPointerException wenn ein Feld {@code null} ist
         */
        public Finding {
            Objects.requireNonNull(path, "path");
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(message, "message");
        }
    }

    /**
     * Erstellt einen {@code PseudoLocLayoutAuditor}; die Klasse besitzt nur statische Methoden.
     */
    public PseudoLocLayoutAuditor() {
    }

    /**
     * Prüft den Baum und liefert alle Befunde in Traversierungsreihenfolge.
     *
     * @param root Wurzelknoten, dessen Layout bereits berechnet ist
     * @return Befunde; leer, wenn kein Text überläuft oder überlappt
     * @throws NullPointerException wenn {@code root} {@code null} ist
     */
    public static List<Finding> audit(UiNode root) {
        Objects.requireNonNull(root, "root");
        List<Finding> findings = new ArrayList<>();
        walk(root, rootSegment(root), findings);
        return findings;
    }

    /**
     * Gibt den Bericht aus und liefert den CI-Exit-Code.
     *
     * @param root Wurzelknoten mit berechnetem Layout
     * @param out Ausgabe für den Bericht
     * @return {@code 1} bei mindestens einem Befund, sonst {@code 0}
     * @throws NullPointerException wenn ein Argument {@code null} ist
     */
    public static int run(UiNode root, PrintStream out) {
        Objects.requireNonNull(out, "out");
        List<Finding> findings = audit(root);
        for (Finding f : findings) {
            out.println(f.code() + "\t" + f.path() + "\t" + f.message());
        }
        out.println("Befunde: " + findings.size());
        return findings.isEmpty() ? 0 : 1;
    }

    private static void walk(UiNode node, String path, List<Finding> findings) {
        if (!node.isVisible()) {
            return;
        }
        if (isTextNode(node)) {
            checkOverflow(node, path, findings);
        }
        List<UiNode> children = node.getChildren();
        for (int i = 0; i < children.size(); i++) {
            UiNode child = children.get(i);
            walk(child, path + "/" + segment(child, i), findings);
        }
        checkOverlaps(children, path, findings);
    }

    private static void checkOverflow(UiNode node, String path, List<Finding> findings) {
        String text = textOf(node);
        if (text.isEmpty()) {
            return;
        }
        Rect2f content = node.getContentBounds();
        float width = Math.max(1.0f, content.width());
        StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse(text), FONTS, width,
                fontSizeOf(node), LINE_SPACING, TEXT_COLOR, false);
        float textW = layout.getTotalWidth();
        float textH = layout.getTotalHeight();
        float maxHeight = Math.max(content.height(), node.getBounds().height());
        if (textW > content.width() + EPSILON || textH > maxHeight + EPSILON) {
            findings.add(new Finding(path, CODE_TEXT_OVERFLOW, String.format(Locale.ROOT,
                    "Text %.1fx%.1f > Innenfläche %.1fx%.1f", textW, textH, content.width(), content.height())));
        }
    }

    private static void checkOverlaps(List<UiNode> children, String path, List<Finding> findings) {
        for (int i = 0; i < children.size(); i++) {
            UiNode a = children.get(i);
            if (!a.isVisible() || !isTextNode(a)) {
                continue;
            }
            for (int j = i + 1; j < children.size(); j++) {
                UiNode b = children.get(j);
                if (b.isVisible() && isTextNode(b) && overlaps(a.getBounds(), b.getBounds())) {
                    findings.add(new Finding(path + "/" + segment(a, i), CODE_TEXT_OVERLAP,
                            "Textknoten " + path + "/" + segment(a, i) + " und " + path + "/" + segment(b, j)
                                    + " überlappen"));
                }
            }
        }
    }

    private static boolean overlaps(Rect2f a, Rect2f b) {
        return a.x() < b.right() - EPSILON && b.x() < a.right() - EPSILON
                && a.y() < b.bottom() - EPSILON && b.y() < a.bottom() - EPSILON;
    }

    private static boolean isTextNode(UiNode node) {
        return node instanceof TextButton || node instanceof TextWidget;
    }

    private static String textOf(UiNode node) {
        if (node instanceof TextButton button) {
            return button.getText() == null ? "" : button.getText();
        }
        TextWidget widget = (TextWidget) node;
        return widget.getText() == null ? "" : widget.getText();
    }

    private static float fontSizeOf(UiNode node) {
        if (node instanceof TextButton button) {
            return button.getFontSize();
        }
        return ((TextWidget) node).getFontSize();
    }

    private static String rootSegment(UiNode root) {
        return segment(root, 0);
    }

    private static String segment(UiNode node, int index) {
        String id = node.getId();
        if (id != null && !id.isEmpty()) {
            return id;
        }
        return node.getClass().getSimpleName() + "[" + index + "]";
    }
}
