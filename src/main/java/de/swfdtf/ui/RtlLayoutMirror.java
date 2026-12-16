package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.Map;

/**
 * Spiegelt einen fertig berechneten (LTR-)Layoutbaum bei rechts-nach-links-Sprachen ({@code #2634}).
 *
 * <p>Der Durchlauf arbeitet nachgelagert auf den Layout-Rechtecken: Jedes sichtbare Kind eines Containers
 * ({@code HBox}, {@code Grid}, {@code Fixed}, {@code AnchorLayout} …) wird an der vertikalen Mittelachse seines
 * Elternknotens gespiegelt, {@code x' = links + rechts - (x + breite)}, samt aller Nachfahren; danach wird
 * rekursiv jeder Teilbaum an seiner eigenen Achse gespiegelt. Dadurch kehrt sich die Reihenfolge horizontaler
 * Container und das Raster um, und {@code LEFT}-Anker landen rechts. Beim {@link AnchorLayout} ist die Achse die
 * Mitte der Safe-Zone, weil physische Sicherheitsränder nicht mitwandern. Die logische Fokus-/Kindreihenfolge
 * bleibt unverändert. Alle Knoten erhalten {@link UiNode#isMirrored()}; Fortschrittsbalken ({@link Bar}) laufen
 * dann von rechts, die {@link Viewport}-Scrollbar sitzt links, und reine Pfeil-Beschriftungen von
 * {@link TextButton} werden gespiegelt ({@link #mirrorNavigationGlyphs(String)}).</p>
 *
 * <p>Der Durchlauf ist je Layout-Lauf genau einmal anzuwenden (macht {@link Screen#layout(float, float)}), da das
 * Layout die LTR-Rechtecke vorher neu berechnet.</p>
 */
public final class RtlLayoutMirror {

    private static final Map<Character, Character> NAVIGATION_PAIRS = Map.ofEntries(
            Map.entry('<', '>'), Map.entry('>', '<'),
            Map.entry('‹', '›'), Map.entry('›', '‹'),
            Map.entry('«', '»'), Map.entry('»', '«'),
            Map.entry('←', '→'), Map.entry('→', '←'),
            Map.entry('◀', '▶'), Map.entry('▶', '◀'),
            Map.entry('◄', '►'), Map.entry('►', '◄'));

    private RtlLayoutMirror() {
    }

    /**
     * Wendet die Layoutrichtung auf einen frisch berechneten Baum an.
     *
     * @param root      Wurzel des (LTR-)Layouts, darf {@code null} sein
     * @param direction gewünschte Richtung; bei {@link UiLayoutDirection#LTR} werden nur Spiegel-Flags gelöscht
     */
    public static void apply(UiNode root, UiLayoutDirection direction) {
        if (root == null) {
            return;
        }
        if (direction == UiLayoutDirection.RTL) {
            mirrorChildren(root);
            markMirrored(root, true);
        } else if (root.isMirrored()) {
            markMirrored(root, false);
        }
    }

    /**
     * Spiegelt eine reine Pfeil-Beschriftung ({@code <}, {@code >}, {@code ◀}, {@code ▶}, {@code ←}, {@code →},
     * {@code ‹}, {@code ›}, {@code «}, {@code »}, auch wiederholt oder mit Leerzeichen). Text mit anderen
     * Zeichen bleibt unverändert.
     *
     * @param text Beschriftung, darf {@code null} sein
     * @return gespiegelte Beschriftung oder der unveränderte Text
     */
    public static String mirrorNavigationGlyphs(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.isWhitespace(ch)) {
                out.append(ch);
                continue;
            }
            Character mirrored = NAVIGATION_PAIRS.get(ch);
            if (mirrored == null) {
                return text;
            }
            out.append(mirrored.charValue());
        }
        return out.reverse().toString();
    }

    private static void mirrorChildren(UiNode node) {
        Rect2f b = node.getBounds();
        float left = b.x();
        float right = b.right();
        if (node instanceof AnchorLayout anchors) {
            left = anchors.safeZone().x();
            right = anchors.safeZone().right();
        }
        for (UiNode child : node.getChildren()) {
            if (!child.isVisible()) {
                continue;
            }
            Rect2f cb = child.getBounds();
            float dx = (left + right - (cb.x() + cb.width())) - cb.x();
            if (dx != 0.0f) {
                translate(child, dx);
            }
            mirrorChildren(child);
        }
    }

    private static void translate(UiNode node, float dx) {
        Rect2f b = node.getBounds();
        node.setBounds(new Rect2f(b.x() + dx, b.y(), b.width(), b.height()));
        for (UiNode child : node.getChildren()) {
            translate(child, dx);
        }
    }

    private static void markMirrored(UiNode node, boolean mirrored) {
        node.setMirrored(mirrored);
        for (UiNode child : node.getChildren()) {
            markMirrored(child, mirrored);
        }
    }
}
