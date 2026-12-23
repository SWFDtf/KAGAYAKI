package de.swfdtf.vjava.plugin.graph;

import com.intellij.openapi.fileEditor.OpenFileDescriptor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiFile;
import de.swfdtf.lsp.VJavaPluginSymbols;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import org.jetbrains.annotations.NotNull;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Graph of all labels with their {@code jump}/{@code call} edges ({@code #5355}). Nodes can be dragged; a double click
 * opens the file at the label.
 */
public final class StoryGraphPanel extends JPanel {

    /** A label. */
    public record Node(String name, VirtualFile file, int offset, Rectangle bounds) {
    }

    /** A {@code jump} or {@code call}. */
    public record Edge(String from, String to, String kind) {
    }

    private static final int WIDTH = 180;
    private static final int HEIGHT = 36;

    private final Project project;
    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final Set<Edge> edges = new LinkedHashSet<>();

    public StoryGraphPanel(@NotNull Project project) {
        this.project = project;
        MouseAdapter mouse = new MouseAdapter() {
            private Node dragged;
            private Point grip;

            @Override
            public void mousePressed(MouseEvent event) {
                dragged = nodeAt(event.getPoint());
                if (dragged != null) {
                    grip = new Point(event.getX() - dragged.bounds().x, event.getY() - dragged.bounds().y);
                }
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (dragged != null) {
                    dragged.bounds().setLocation(event.getX() - grip.x, event.getY() - grip.y);
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                Node node = nodeAt(event.getPoint());
                if (node != null && event.getClickCount() == 2) {
                    new OpenFileDescriptor(project, node.file(), node.offset()).navigate(true);
                }
            }

            @Override
            public void mouseEntered(MouseEvent event) {
                refresh();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        refresh();
    }

    /** @return the nodes by label name */
    public @NotNull Map<String, Node> nodes() {
        return nodes;
    }

    /** @return the edges */
    public @NotNull Set<Edge> edges() {
        return edges;
    }

    /** Reads labels and jumps again; dragged positions of remaining labels are kept. */
    public void refresh() {
        PsiDocumentManager.getInstance(project).commitAllDocuments();
        Map<String, Node> old = new LinkedHashMap<>(nodes);
        nodes.clear();
        edges.clear();
        for (PsiFile file : VJavaFiles.all(project)) {
            VJavaPluginSymbols.Symbols symbols = VJavaFiles.symbols(file);
            List<VJavaPluginSymbols.Symbol> labels = symbols.declarations().stream()
                    .filter(s -> s.type().equals("label")).toList();
            for (VJavaPluginSymbols.Symbol label : labels) {
                nodes.putIfAbsent(label.name(), new Node(label.name(), file.getVirtualFile(), label.start(),
                        old.containsKey(label.name()) ? old.get(label.name()).bounds() : null));
            }
            for (VJavaPluginSymbols.Symbol ref : symbols.references()) {
                if (ref.type().equals("jump") || ref.type().equals("call")) {
                    labels.stream().filter(l -> l.start() < ref.start()).reduce((a, b) -> b)
                            .ifPresent(from -> edges.add(new Edge(from.name(), ref.name(), ref.type())));
                }
            }
        }
        layoutNodes();
        repaint();
    }

    /** Layers by distance from the first label. */
    private void layoutNodes() {
        Map<String, Integer> depth = new LinkedHashMap<>();
        List<String> roots = new ArrayList<>(nodes.keySet());
        if (nodes.containsKey("start")) {
            roots.add(0, "start");
        }
        for (String root : roots) {
            if (depth.containsKey(root)) {
                continue;
            }
            ArrayDeque<String> queue = new ArrayDeque<>(List.of(root));
            depth.put(root, 0);
            while (!queue.isEmpty()) {
                String from = queue.remove();
                for (Edge edge : edges) {
                    if (edge.from().equals(from) && nodes.containsKey(edge.to()) && !depth.containsKey(edge.to())) {
                        depth.put(edge.to(), depth.get(from) + 1);
                        queue.add(edge.to());
                    }
                }
            }
        }
        Map<Integer, Integer> columns = new LinkedHashMap<>();
        Dimension size = new Dimension(200, 100);
        for (Map.Entry<String, Integer> entry : depth.entrySet()) {
            Node node = nodes.get(entry.getKey());
            int column = columns.merge(entry.getValue(), 1, Integer::sum) - 1;
            Rectangle bounds = node.bounds() != null ? node.bounds()
                    : new Rectangle(20 + column * (WIDTH + 30), 20 + entry.getValue() * (HEIGHT + 40), WIDTH, HEIGHT);
            nodes.put(node.name(), new Node(node.name(), node.file(), node.offset(), bounds));
            size.width = Math.max(size.width, bounds.x + WIDTH + 20);
            size.height = Math.max(size.height, bounds.y + HEIGHT + 20);
        }
        setPreferredSize(size);
        revalidate();
    }

    private Node nodeAt(Point point) {
        return nodes.values().stream().filter(n -> n.bounds().contains(point)).findFirst().orElse(null);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (Edge edge : edges) {
                Node from = nodes.get(edge.from());
                Node to = nodes.get(edge.to());
                if (from == null || to == null) {
                    continue;
                }
                int x1 = (int) from.bounds().getCenterX();
                int y1 = (int) from.bounds().getMaxY();
                int x2 = (int) to.bounds().getCenterX();
                int y2 = to.bounds().y;
                g.setColor(edge.kind().equals("call") ? new Color(0x58a6ff) : Color.GRAY);
                g.drawLine(x1, y1, x2, y2);
                g.fillOval(x2 - 4, y2 - 4, 8, 8);
            }
            FontMetrics metrics = g.getFontMetrics();
            for (Node node : nodes.values()) {
                Rectangle r = node.bounds();
                g.setColor(new Color(0x1f2232));
                g.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
                g.setColor(new Color(0xf0f6fc));
                g.drawString(node.name(), r.x + (r.width - metrics.stringWidth(node.name())) / 2,
                        r.y + (r.height + metrics.getAscent()) / 2 - 2);
            }
        } finally {
            g.dispose();
        }
    }
}
