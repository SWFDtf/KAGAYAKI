package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Virtualisierter Baum-Explorer ({@code #1862}): Die sichtbaren Knoten liegen als flache Liste vor, gezeichnet werden
 * nur die Zeilen im Ausschnitt ({@link VirtualScrollView}). Auf- und Zuklappen oberhalb des Ausschnitts gleicht den
 * Scroll-Offset aus, sodass die sichtbaren Zeilen stehen bleiben. Bedienung: Klick, Links/Rechts auf der Auswahl.
 */
public final class VirtualTreeView extends VirtualScrollView {

    /** Zeilenhöhe in logischen Pixeln. */
    public static final float ROW_HEIGHT = 28.0f;

    private static final float INDENT = 18.0f;

    /** Ein Baumknoten. */
    public static final class TreeNode {
        private final String label;
        private final List<TreeNode> nodes = new ArrayList<>();
        private boolean expanded;
        private int depth;

        /**
         * Erzeugt einen Knoten.
         *
         * @param label Beschriftung
         */
        public TreeNode(String label) {
            this.label = Objects.requireNonNull(label, "label");
        }

        /**
         * Hängt ein Kind an; danach {@link VirtualTreeView#refresh()} rufen, falls der Baum schon angezeigt wird.
         *
         * @param child Kind
         * @return {@code this}
         */
        public TreeNode add(TreeNode child) {
            nodes.add(Objects.requireNonNull(child, "child"));
            return this;
        }

        /**
         * Beschriftung.
         *
         * @return Text
         */
        public String label() {
            return label;
        }

        /**
         * Liefert, ob der Knoten aufgeklappt ist.
         *
         * @return {@code true}, wenn aufgeklappt
         */
        public boolean isExpanded() {
            return expanded;
        }
    }

    private static final class Row extends UiNode {
        private TreeNode node;
        private boolean selected;

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            if (node == null || !UiRenderSupport.isPipelineReady(pipeline)) {
                return;
            }
            Rect2f b = getBounds();
            if (selected) {
                UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), ThemePalette.ELEVATED, 1.0f);
            }
            String marker = node.nodes.isEmpty() ? "  " : node.expanded ? "- " : "+ ";
            CodeTextPainter.draw(pipeline, fontManager, textureManager, marker + node.label,
                    b.x() + 8.0f + node.depth * INDENT, b.y() + 6.0f, 14.0f, ThemePalette.TEXT_PRIMARY, getAlpha());
        }
    }

    private static final class Model implements RowAdapter {
        private final List<TreeNode> roots;
        private final List<TreeNode> flat = new ArrayList<>();
        private int selected = -1;

        Model(List<TreeNode> roots) {
            this.roots = List.copyOf(roots);
            rebuild();
        }

        void rebuild() {
            flat.clear();
            for (TreeNode root : roots) {
                root.depth = 0;
                flat.add(root);
                if (root.expanded) {
                    collect(root, flat);
                }
            }
        }

        static void collect(TreeNode parent, List<TreeNode> out) {
            for (TreeNode child : parent.nodes) {
                child.depth = parent.depth + 1;
                out.add(child);
                if (child.expanded) {
                    collect(child, out);
                }
            }
        }

        @Override
        public int rowCount() {
            return flat.size();
        }

        @Override
        public float rowHeight(int row) {
            return ROW_HEIGHT;
        }

        @Override
        public UiNode createRowWidget() {
            return new Row();
        }

        @Override
        public void bindRow(UiNode widget, int row) {
            ((Row) widget).node = flat.get(row);
            ((Row) widget).selected = row == selected;
        }
    }

    private final Model model;

    private VirtualTreeView(Model model) {
        super(model);
        this.model = model;
        setFocusable(true);
    }

    /**
     * Erzeugt die Ansicht.
     *
     * @param roots Wurzelknoten
     * @return Ansicht
     */
    public static VirtualTreeView of(List<TreeNode> roots) {
        return new VirtualTreeView(new Model(roots));
    }

    /**
     * Sichtbare (nicht zugeklappte) Zeilen.
     *
     * @return Anzahl
     */
    public int visibleRowCount() {
        return model.flat.size();
    }

    /**
     * Knoten einer Zeile.
     *
     * @param row Zeile
     * @return Knoten
     */
    public TreeNode nodeAt(int row) {
        return model.flat.get(row);
    }

    /** Baut die flache Liste nach Änderungen am Baum neu auf. */
    public void refresh() {
        model.rebuild();
        notifyDataChanged();
    }

    /**
     * Klappt den Knoten der Zeile auf oder zu.
     *
     * @param row Zeile
     */
    public void toggle(int row) {
        TreeNode node = model.flat.get(row);
        if (node.nodes.isEmpty()) {
            return;
        }
        double scroll = getScrollY();
        int firstVisible = (int) (scroll / ROW_HEIGHT);
        int delta;
        if (node.expanded) {
            int end = row + 1;
            while (end < model.flat.size() && model.flat.get(end).depth > node.depth) {
                end++;
            }
            delta = -(end - row - 1);
            model.flat.subList(row + 1, end).clear();
            node.expanded = false;
        } else {
            node.expanded = true;
            List<TreeNode> added = new ArrayList<>(node.nodes.size());
            Model.collect(node, added);
            model.flat.addAll(row + 1, added);
            delta = added.size();
        }
        if (model.selected > row) {
            model.selected = Math.max(row, model.selected + delta);
        }
        notifyDataChanged();
        if (row < firstVisible) {
            // Änderung oberhalb des Ausschnitts: dieselben Zeilen bleiben stehen.
            setScrollY(scroll + delta * (double) ROW_HEIGHT);
        } else {
            setScrollY(scroll);
        }
        layout(getBounds());
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        Rect2f inner = getContentBounds();
        int row = (int) Math.floor((ly - inner.y() + getScrollY()) / ROW_HEIGHT);
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || row < 0 || row >= model.flat.size()) {
            return false;
        }
        model.selected = row;
        setFocused(true);
        toggle(row);
        notifyDataChanged();
        layout(getBounds());
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        int row = model.selected;
        if (!isFocused() || row < 0 || row >= model.flat.size()) {
            return false;
        }
        TreeNode node = model.flat.get(row);
        if (key == GLFW.GLFW_KEY_RIGHT && !node.expanded && !node.nodes.isEmpty()
                || key == GLFW.GLFW_KEY_LEFT && node.expanded) {
            toggle(row);
            return true;
        }
        return false;
    }
}
