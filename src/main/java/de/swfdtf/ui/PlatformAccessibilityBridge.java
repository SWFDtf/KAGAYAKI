package de.swfdtf.ui;

import de.swfdtf.core.AccessibilityInputBus;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

/**
 * Brücke zwischen dem {@link UiNode}-Baum und den Screenreadern des Betriebssystems ({@code #1827}).
 *
 * <p>{@link #sync()} baut pro Frame aus den sichtbaren Screens des {@link ScreenManager} einen semantischen
 * Accessibility-Tree (Screens → {@link AccessibilityRole#WINDOW}, Widgets → Rollen, reine Layout-Container werden
 * flachgeklopft), vergleicht ihn mit dem vorigen Stand und meldet nur die Differenzen (neu, geändert, entfernt),
 * Fokuswechsel sowie Live-Region-Ansagen an ein {@link AccessibilityBackend}. Knoten-IDs sind je {@code UiNode}
 * stabil. Aktionen von Hilfstechnologien (Drücken, Erhöhen, Verringern, Fokussieren) werden auf den
 * {@link AccessibilityInputBus} aus Welle 8 abgebildet (Fallback ohne Bus: direkte Tastenereignisse), damit sie
 * denselben Weg wie Schalter-, Blick- und Sprachsteuerung nehmen.</p>
 */
public final class PlatformAccessibilityBridge {

    /** Dringlichkeit einer Ansage bzw. Live-Region. */
    public enum Politeness {
        /** Ansage nach laufender Ausgabe ({@code aria-live=polite}). */
        POLITE,
        /** Unterbricht die laufende Ausgabe ({@code aria-live=assertive}). */
        ASSERTIVE
    }

    /** Aktion einer Hilfstechnologie. */
    public enum PlatformAction {
        /** Fokus setzen. */
        FOCUS,
        /** Standardaktion ({@code AXPress}, UIA {@code Invoke}, AT-SPI {@code doAction(0)}). */
        PRESS,
        /** Wert erhöhen ({@code AXIncrement}). */
        INCREMENT,
        /** Wert verringern ({@code AXDecrement}). */
        DECREMENT
    }

    private final ScreenManager screenManager;
    private final AccessibilityBackend backend;
    private final Map<UiNode, Integer> nodeIds = new WeakHashMap<>();
    private final Map<Screen, Integer> screenIds = new WeakHashMap<>();
    private final Map<UiNode, Politeness> liveRegions = new WeakHashMap<>();
    private Map<Integer, AccessibilityNode> current = new LinkedHashMap<>();
    private final Map<DataTableWidget, int[]> cellIds = new java.util.IdentityHashMap<>();
    private final Map<Integer, UiNode> nodesById = new LinkedHashMap<>();
    private final Map<Integer, Screen> screenOfNode = new LinkedHashMap<>();
    private AccessibilityInputBus inputBus;
    private int nextId = 1;
    private int focusedId = -1;
    private long syncCount;

    /**
     * Erzeugt die Brücke.
     *
     * @param screenManager Quelle des UI-Baums
     * @param backend       Plattform-Backend
     */
    public PlatformAccessibilityBridge(ScreenManager screenManager, AccessibilityBackend backend) {
        this.screenManager = Objects.requireNonNull(screenManager, "screenManager");
        this.backend = Objects.requireNonNull(backend, "backend");
    }

    /**
     * Verbindet den Barrierefreiheits-Input-Bus für Plattform-Aktionen.
     *
     * @param bus Bus oder {@code null}
     */
    public void setInputBus(AccessibilityInputBus bus) {
        this.inputBus = bus;
    }

    /**
     * Markiert einen Knoten als Live-Region: Änderungen von Name oder Wert werden angesagt.
     *
     * @param node       Knoten
     * @param politeness Dringlichkeit oder {@code null} zum Entfernen
     */
    public void setLiveRegion(UiNode node, Politeness politeness) {
        if (politeness == null) {
            liveRegions.remove(node);
        } else {
            liveRegions.put(node, politeness);
        }
    }

    /**
     * Sagt einen Text unabhängig vom Baum an.
     *
     * @param text       Text
     * @param politeness Dringlichkeit
     */
    public void announce(String text, Politeness politeness) {
        backend.announce(-1, Objects.requireNonNull(text, "text"), Objects.requireNonNull(politeness, "politeness"));
    }

    /**
     * Liefert das Backend.
     *
     * @return Backend
     */
    public AccessibilityBackend getBackend() {
        return backend;
    }

    /**
     * Liefert den zuletzt synchronisierten Baum.
     *
     * @return ID → Knoten in Dokumentreihenfolge
     */
    public Map<Integer, AccessibilityNode> tree() {
        return Map.copyOf(current);
    }

    /**
     * Liefert die stabile ID eines {@code UiNode} (vergibt sie bei Bedarf).
     *
     * @param node Knoten
     * @return ID
     */
    public int idOf(UiNode node) {
        return nodeIds.computeIfAbsent(node, ignored -> nextId++);
    }

    /**
     * Liefert die ID des fokussierten Knotens.
     *
     * @return ID oder {@code -1}
     */
    public int focusedId() {
        return focusedId;
    }

    /**
     * Liefert die Anzahl der Synchronisationen.
     *
     * @return Anzahl
     */
    public long syncCount() {
        return syncCount;
    }

    /**
     * Synchronisiert den Plattform-Baum mit dem aktuellen UI-Zustand (einmal pro Frame aufrufen).
     */
    public void sync() {
        syncCount++;
        Map<Integer, AccessibilityNode> next = new LinkedHashMap<>();
        nodesById.clear();
        screenOfNode.clear();
        UiNode focusedNode = screenManager.getFocusedNode();
        for (Screen screen : screenManager.getVisibleScreensSorted()) {
            if (screen.getRoot() == null || screen.getName().startsWith("_")) {
                continue;
            }
            int windowId = screenIds.computeIfAbsent(screen, ignored -> nextId++);
            List<Integer> children = new ArrayList<>();
            List<AccessibilityNode> collected = new ArrayList<>();
            collect(screen, screen.getRoot(), windowId, focusedNode, children, collected);
            next.put(windowId, new AccessibilityNode(windowId, -1, AccessibilityRole.WINDOW, screen.getName(), "",
                    false, true, screen.getRoot().getBounds(), null, children));
            for (AccessibilityNode n : collected) {
                next.put(n.id(), n);
            }
        }

        List<Integer> removed = new ArrayList<>();
        for (Integer id : current.keySet()) {
            if (!next.containsKey(id)) {
                removed.add(id);
            }
        }
        for (int i = removed.size() - 1; i >= 0; i--) {
            backend.nodeRemoved(removed.get(i));
        }
        for (AccessibilityNode n : next.values()) {
            AccessibilityNode before = current.get(n.id());
            if (before == null) {
                backend.nodeCreated(n);
            } else if (!before.equals(n)) {
                backend.nodeUpdated(before, n);
                if (n.liveRegion() != null
                        && (!before.value().equals(n.value()) || !before.name().equals(n.name()))) {
                    backend.announce(n.id(), n.value().isEmpty() ? n.name() : n.value(), n.liveRegion());
                }
            }
        }
        int newFocus = focusedNode != null && nodeIds.containsKey(focusedNode) && next.containsKey(idOf(focusedNode))
                ? idOf(focusedNode) : -1;
        if (newFocus != focusedId) {
            focusedId = newFocus;
            if (newFocus >= 0) {
                backend.focusChanged(next.get(newFocus));
            }
        }
        current = next;
    }

    /**
     * Führt eine Aktion einer Hilfstechnologie auf einem Knoten aus. Der Knoten wird zuerst fokussiert; Drücken,
     * Erhöhen und Verringern laufen dann als {@code CONFIRM}, {@code NAV_RIGHT} bzw. {@code NAV_LEFT} über den
     * {@link AccessibilityInputBus} (ohne Bus: Enter/Rechts/Links an den Knoten).
     *
     * @param nodeId Knoten-ID aus dem letzten {@link #sync()}
     * @param action Aktion
     * @return {@code true}, wenn der Knoten existiert und fokussiert werden konnte
     */
    public boolean performAction(int nodeId, PlatformAction action) {
        UiNode node = nodesById.get(nodeId);
        Screen screen = screenOfNode.get(nodeId);
        if (node == null || screen == null || !focus(screen, node)) {
            return false;
        }
        switch (action) {
            case FOCUS -> {
            }
            case PRESS -> dispatch(AccessibilityInputBus.VirtualAction.CONFIRM, node, GLFW.GLFW_KEY_ENTER);
            case INCREMENT -> dispatch(AccessibilityInputBus.VirtualAction.NAV_RIGHT, node, GLFW.GLFW_KEY_RIGHT);
            case DECREMENT -> dispatch(AccessibilityInputBus.VirtualAction.NAV_LEFT, node, GLFW.GLFW_KEY_LEFT);
            default -> throw new IllegalStateException("unbekannt: " + action);
        }
        return true;
    }

    private void dispatch(AccessibilityInputBus.VirtualAction virtualAction, UiNode node, int glfwKey) {
        if (inputBus != null) {
            inputBus.publish(virtualAction, AccessibilityInputBus.Phase.TAP);
        } else {
            node.dispatchKeyPressed(glfwKey, 0);
        }
    }

    private boolean focus(Screen screen, UiNode node) {
        if (!node.isFocusable()) {
            return true;
        }
        for (int guard = 0; guard < 512; guard++) {
            if (screenManager.getFocusedNode() == node) {
                return true;
            }
            UiNode before = screenManager.getFocusedNode();
            screenManager.cycleFocus(screen, false);
            if (screenManager.getFocusedNode() == null || screenManager.getFocusedNode() == before) {
                return false;
            }
        }
        return false;
    }

    private void collect(
            Screen screen, UiNode node, int parentId, UiNode focusedNode,
            List<Integer> parentChildren, List<AccessibilityNode> out
    ) {
        if (node == null || !node.isVisible()) {
            return;
        }
        AccessibilityRole role = roleOf(node);
        if (role == null) {
            for (UiNode child : node.getChildren()) {
                collect(screen, child, parentId, focusedNode, parentChildren, out);
            }
            return;
        }
        int id = idOf(node);
        nodesById.put(id, node);
        screenOfNode.put(id, screen);
        parentChildren.add(id);
        List<Integer> children = new ArrayList<>();
        int index = out.size();
        out.add(null);
        if (node instanceof DataTableWidget table && table.getNavigator() != null) {
            collectCells(table, id, children, out);
        } else if (!(node instanceof TextButton) && !(node instanceof TextWidget)
                && !(node instanceof SpoilerMaskSpanNode)) {
            for (UiNode child : node.getChildren()) {
                collect(screen, child, id, focusedNode, children, out);
            }
        }
        out.set(index, new AccessibilityNode(id, parentId, role, nameOf(node), valueOf(node),
                node == focusedNode, node.isEnabled(), node.getBounds(), liveRegions.get(node), children));
    }

    /** Zellen als virtuelle Knoten, auch die nicht gerenderten Zeilen ({@code #1940}). */
    private void collectCells(
            DataTableWidget table, int parentId, List<Integer> parentChildren, List<AccessibilityNode> out) {
        int cells = table.rowCount() * table.columns().size();
        int[] ids = cellIds.computeIfAbsent(table, ignored -> new int[cells]);
        if (ids.length < cells) {
            ids = java.util.Arrays.copyOf(ids, cells);
            cellIds.put(table, ids);
        }
        for (int row = 0; row < table.rowCount(); row++) {
            for (int column = 0; column < table.columns().size(); column++) {
                int cell = row * table.columns().size() + column;
                if (ids[cell] == 0) {
                    ids[cell] = nextId++;
                }
                parentChildren.add(ids[cell]);
                out.add(new AccessibilityNode(ids[cell], parentId, AccessibilityRole.STATIC_TEXT,
                        table.getNavigator().describe(row, column), table.viewCellText(row, column), false, true,
                        table.getBounds(), null, List.of()));
            }
        }
    }

    static AccessibilityRole roleOf(UiNode node) {
        return switch (node) {
            case TextButton ignored -> AccessibilityRole.BUTTON;
            // Verdeckt nur der Aufdeck-Knopf, aufgedeckt zählen die Kinder (#1989).
            case SpoilerMaskSpanNode s -> s.isRevealed() ? null : AccessibilityRole.BUTTON;
            case ImageButton ignored -> AccessibilityRole.BUTTON;
            case Checkbox ignored -> AccessibilityRole.CHECKBOX;
            case ToggleSwitch ignored -> AccessibilityRole.CHECKBOX;
            case Slider ignored -> AccessibilityRole.SLIDER;
            case TextInput ignored -> AccessibilityRole.TEXT_FIELD;
            case TextWidget ignored -> AccessibilityRole.STATIC_TEXT;
            case Bar ignored -> AccessibilityRole.PROGRESS;
            case VBar ignored -> AccessibilityRole.PROGRESS;
            case SelectBox ignored -> AccessibilityRole.COMBO_BOX;
            case TabPanel ignored -> AccessibilityRole.TAB_LIST;
            case VirtualScrollView ignored -> AccessibilityRole.LIST;
            case DataTableWidget table when table.getNavigator() != null -> AccessibilityRole.GROUP;
            default -> node.getParent() instanceof VirtualScrollView ? AccessibilityRole.LIST_ITEM : null;
        };
    }

    static String nameOf(UiNode node) {
        String name = switch (node) {
            case TextButton b -> b.getText();
            case SpoilerMaskSpanNode s -> s.label();
            case Checkbox c -> c.getLabel();
            case ToggleSwitch t -> t.getLabel();
            case TextWidget t -> t.getText();
            case TextInput t -> t.getPlaceholder();
            default -> "";
        };
        if (name == null || name.isBlank()) {
            name = !node.getTooltipText().isBlank() ? node.getTooltipText() : node.getId();
        }
        return name;
    }

    private static String valueOf(UiNode node) {
        return switch (node) {
            case Slider s -> formatNumber(s.getValue());
            case Checkbox c -> c.isChecked() ? "1" : "0";
            case ToggleSwitch t -> t.isToggled() ? "1" : "0";
            case TextInput t -> t.getText();
            case Bar b -> formatNumber(b.getValue());
            case VBar b -> formatNumber(b.getValue());
            case SelectBox s -> s.getSelectedOption();
            case TabPanel t -> t.getActiveTabTitle();
            case TextWidget t -> t.getText();
            default -> "";
        };
    }

    private static String formatNumber(float v) {
        if (v == Math.rint(v)) {
            return Long.toString((long) v);
        }
        return Float.toString(v);
    }
}
