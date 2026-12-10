package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Headless-Referenz von {@code VK_EXT_debug_utils} ({@code #4646}): hält Objektnamen und baut aus Begin/End-Labels
 * die Pass-Hierarchie auf, wie sie ein RenderDoc-Capture anzeigen würde. Kein echtes Vulkan, kein echter Capture.
 */
public final class SimulatedDebugUtils implements DebugUtilsBackend {

    /** Knoten der Label-Hierarchie. */
    public static final class LabelNode {
        private final String name;
        private final List<LabelNode> children = new ArrayList<>();

        LabelNode(String name) {
            this.name = name;
        }

        /**
         * Liefert den Label-Namen.
         *
         * @return Name
         */
        public String name() {
            return name;
        }

        /**
         * Liefert die verschachtelten Labels.
         *
         * @return Kindknoten in Aufrufreihenfolge
         */
        public List<LabelNode> children() {
            return children;
        }

        /**
         * Liefert die Struktur als Klammerausdruck, z. B. {@code Frame(Shadow(Cascade0),GBuffer)}.
         *
         * @return Kurzschreibweise
         */
        public String shape() {
            if (children.isEmpty()) {
                return name;
            }
            StringBuilder sb = new StringBuilder(name).append('(');
            for (int i = 0; i < children.size(); i++) {
                sb.append(i > 0 ? "," : "").append(children.get(i).shape());
            }
            return sb.append(')').toString();
        }
    }

    private final Map<Long, String> names = new HashMap<>();
    private final LabelNode root = new LabelNode("<root>");
    private final List<LabelNode> stack = new ArrayList<>(List.of(root));
    private boolean underflow;

    /** Erzeugt das leere Backend. */
    public SimulatedDebugUtils() {
        // keine Initialisierung nötig
    }

    @Override
    public synchronized void setObjectName(VulkanObjectType type, long handle, String name) {
        names.put(handle, type + ":" + name);
    }

    @Override
    public synchronized void beginLabel(String name) {
        LabelNode node = new LabelNode(name);
        stack.get(stack.size() - 1).children.add(node);
        stack.add(node);
    }

    @Override
    public synchronized void endLabel() {
        if (stack.size() == 1) {
            underflow = true;
            return;
        }
        stack.remove(stack.size() - 1);
    }

    /**
     * Liefert den Namen eines Objekts ({@code TYP:Name}).
     *
     * @param handle Handle
     * @return Name oder {@code null}, wenn unbenannt
     */
    public synchronized String nameOf(long handle) {
        return names.get(handle);
    }

    /**
     * Liefert die Zahl benannter Objekte.
     *
     * @return Anzahl
     */
    public synchronized int namedObjectCount() {
        return names.size();
    }

    /**
     * Liefert die Top-Level-Labels.
     *
     * @return Wurzel-Kinder
     */
    public synchronized List<LabelNode> roots() {
        return List.copyOf(root.children);
    }

    /**
     * Prüft, ob alle Labels geschlossen wurden und nie ein {@code End} ohne {@code Begin} kam.
     *
     * @return {@code true} bei korrekter Verschachtelung
     */
    public synchronized boolean isBalanced() {
        return stack.size() == 1 && !underflow;
    }
}
