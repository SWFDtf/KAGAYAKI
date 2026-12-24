package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Braille-Brücke ({@code #1902}): ein {@link AccessibilityBackend}, das sich vor das AT-SPI- bzw. UIA-Backend setzt
 * und fokussierte Elemente und Ansagen gekürzt an dieses weitergibt. Die Braillezeile selbst bedient der
 * Screenreader. Checkboxen tragen {@code [x]} bzw. {@code [ ]}, Menü-Entscheidungen ihre Position {@code (n/m)}.
 */
public final class BrailleOutputAdapter implements AccessibilityBackend {

    private final AccessibilityBackend delegate;
    private final int cells;
    private final Map<Integer, AccessibilityNode> nodes = new LinkedHashMap<>();
    private int focused = -1;

    /**
     * Erzeugt die Brücke.
     *
     * @param delegate Plattform-Backend
     * @param cells    Zeichenzahl der Braillezeile (mindestens 10)
     */
    public BrailleOutputAdapter(AccessibilityBackend delegate, int cells) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.cells = Math.max(10, cells);
    }

    /**
     * Braille-Zeile eines Knotens.
     *
     * @param node Knoten
     * @return Statuszeichen und Text, gekürzt
     */
    public String format(AccessibilityNode node) {
        String token = "";
        if (node.role() == AccessibilityRole.CHECKBOX) {
            token = "1".equals(node.value()) ? "[x] " : "[ ] ";
        } else if (node.role() == AccessibilityRole.BUTTON) {
            token = position(node);
        }
        String text = node.name();
        if (node.role() != AccessibilityRole.CHECKBOX && !node.value().isEmpty()
                && !node.value().equals(text)) {
            text = text + ": " + node.value();
        }
        return clip(token + text);
    }

    private String position(AccessibilityNode node) {
        AccessibilityNode parent = nodes.get(node.parentId());
        if (parent == null || !ChoiceMenuScreen.SCREEN_NAME.equals(parent.name())) {
            return "";
        }
        List<Integer> choices = new ArrayList<>();
        for (int id : parent.childIds()) {
            AccessibilityNode child = nodes.get(id);
            if (child != null && child.role() == AccessibilityRole.BUTTON) {
                choices.add(id);
            }
        }
        return "(" + (choices.indexOf(node.id()) + 1) + "/" + choices.size() + ") ";
    }

    private String clip(String text) {
        String line = text.replaceAll("\\s+", " ").trim();
        if (line.codePointCount(0, line.length()) <= cells) {
            return line;
        }
        return line.substring(0, line.offsetByCodePoints(0, cells - 1)) + "…";
    }

    private AccessibilityNode braille(AccessibilityNode n) {
        return new AccessibilityNode(n.id(), n.parentId(), n.role(), format(n), n.value(), n.focused(), n.enabled(),
                n.bounds(), n.liveRegion(), n.childIds());
    }

    @Override
    public String platform() {
        return delegate.platform();
    }

    @Override
    public void nodeCreated(AccessibilityNode node) {
        nodes.put(node.id(), node);
        delegate.nodeCreated(node);
    }

    @Override
    public void nodeUpdated(AccessibilityNode before, AccessibilityNode after) {
        nodes.put(after.id(), after);
        if (after.id() != focused) {
            delegate.nodeUpdated(before, after);
            return;
        }
        // Das fokussierte Element behält auch bei Aktualisierungen seine Braille-Zeile.
        delegate.nodeUpdated(braille(before), braille(after));
        if (!before.value().equals(after.value()) || !before.name().equals(after.name())) {
            delegate.focusChanged(braille(after));
        }
    }

    @Override
    public void nodeRemoved(int id) {
        nodes.remove(id);
        delegate.nodeRemoved(id);
    }

    @Override
    public void focusChanged(AccessibilityNode node) {
        focused = node.id();
        delegate.focusChanged(braille(node));
    }

    @Override
    public void announce(int sourceId, String text, PlatformAccessibilityBridge.Politeness politeness) {
        delegate.announce(sourceId, clip(text), politeness);
    }
}
