package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Verzweigungs-Graph über dem Spiel (Studio bzw. Entwicklungsmodus, {@code Shift+G}, {@code #1998}): jedes Label ein
 * Knoten, besuchte grün, das aktuelle hervorgehoben. Ein Klick springt im Spiel zum Label und öffnet im Studio dessen
 * Zeile.
 */
public final class DialogueBranchGraphOverlay extends Screen {

    /** Name in der Screen-Registry. */
    public static final String SCREEN_NAME = "branch_graph";

    private static final float WIDTH = 220.0f;
    private static final float HEIGHT = 44.0f;

    /** Öffnet im Studio die Zeile eines Labels. */
    @FunctionalInterface
    public interface SourceOpener {
        /**
         * Öffnet eine Zeile.
         *
         * @param file Skriptdatei
         * @param line 1-basierte Zeile
         */
        void open(String file, int line);
    }

    /**
     * Ein Label.
     *
     * @param label Name
     * @param file  Skriptdatei oder {@code null}
     * @param line  1-basierte Zeile
     */
    public record Node(String label, String file, int line) {
    }

    /**
     * Übergang zwischen zwei Labels.
     *
     * @param from Quelle
     * @param to   Ziel
     */
    public record Link(String from, String to) {
    }

    /**
     * Labels und Übergänge.
     *
     * @param nodes Labels in Quellreihenfolge
     * @param links Übergänge
     */
    public record Graph(List<Node> nodes, List<Link> links) {
    }

    /** Liefert den Graphen; das Studio meldet ihn als Dienst an. */
    @FunctionalInterface
    public interface GraphSource {
        /**
         * Liest den Graphen neu.
         *
         * @return Graph
         */
        Graph graph();
    }

    private final GraphSource source;
    private final Predicate<String> visited;
    private final Supplier<String> current;
    private final Consumer<Node> jump;
    private final Fixed canvas = new Fixed();
    private final Map<String, TextButton> buttons = new LinkedHashMap<>();
    private List<Link> links = List.of();

    /**
     * Erzeugt das Overlay.
     *
     * @param source  liefert den Graphen beim Öffnen
     * @param visited ob ein Label schon betreten wurde
     * @param current aktuelles Label
     * @param jump    Sprung zum Label
     * @param screens Screen-Stack
     */
    public DialogueBranchGraphOverlay(GraphSource source, Predicate<String> visited,
            Supplier<String> current, Consumer<Node> jump, ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR - 1, true);
        this.source = Objects.requireNonNull(source, "source");
        this.visited = Objects.requireNonNull(visited, "visited");
        this.current = Objects.requireNonNull(current, "current");
        this.jump = Objects.requireNonNull(jump, "jump");
        Viewport viewport = new Viewport();
        viewport.addChild(canvas);
        Fixed root = new Fixed();
        root.setBackgroundColorHex(ThemePalette.PANEL_GLASS);
        root.addChildAt(new Edges(), 0.0f, 0.0f, 1920.0f, 1080.0f);
        root.addChildAt(viewport, 40.0f, 40.0f, 1840.0f, 1000.0f);
        setRoot(root);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        setVisible(false);
    }

    @Override
    public void onShow() {
        Graph graph = source.graph();
        buttons.clear();
        canvas.clearChildren();
        links = graph.links();
        Map<String, Set<String>> next = new HashMap<>();
        links.forEach(l -> next.computeIfAbsent(l.from(), k -> new TreeSet<>()).add(l.to()));
        // Spalte = kürzester Weg ab "start"; Unerreichbares rechts daneben.
        Map<String, Integer> depth = new HashMap<>(Map.of("start", 0));
        Deque<String> queue = new ArrayDeque<>(List.of("start"));
        while (!queue.isEmpty()) {
            String label = queue.poll();
            for (String to : next.getOrDefault(label, Set.of())) {
                if (depth.putIfAbsent(to, depth.get(label) + 1) == null) {
                    queue.add(to);
                }
            }
        }
        int orphan = depth.values().stream().mapToInt(Integer::intValue).max().orElse(-1) + 1;
        Map<Integer, Integer> rows = new HashMap<>();
        float maxX = 0.0f;
        float maxY = 0.0f;
        for (Node node : graph.nodes()) {
            int column = depth.getOrDefault(node.label(), orphan);
            int row = rows.merge(column, 1, Integer::sum) - 1;
            float x = column * (WIDTH + 60.0f);
            float y = row * (HEIGHT + 24.0f);
            TextButton button = UiMediaSupport.createActionButton(node.label(), WIDTH, HEIGHT, () -> jump.accept(node));
            buttons.put(node.label(), button);
            canvas.addChildAt(button, x, y, WIDTH, HEIGHT);
            maxX = Math.max(maxX, x + WIDTH);
            maxY = Math.max(maxY, y + HEIGHT);
        }
        canvas.setPreferredSize(maxX, maxY);
        restyle();
    }

    /**
     * Knopf eines Labels.
     *
     * @param label Labelname
     * @return Knopf oder {@code null}
     */
    public TextButton nodeButton(String label) {
        return buttons.get(label);
    }

    @Override
    public void update(double dt) {
        restyle();
        super.update(dt);
    }

    private void restyle() {
        String now = current.get();
        buttons.forEach((label, button) -> {
            boolean seen = visited.test(label);
            button.setText((seen ? "● " : "○ ") + label);
            button.setBorderColorHex(label.equals(now) ? ThemePalette.ACTIVE_SELECTED
                    : seen ? ThemePalette.SUCCESS : ThemePalette.BORDER);
            button.setBorderThickness(label.equals(now) ? 3.0f : 1.5f);
        });
    }

    private final class Edges extends UiNode {
        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            if (!UiRenderSupport.isPipelineReady(pipeline)) {
                return;
            }
            float[] color = ThemePalette.premultipliedRgba(ThemePalette.TEXT_MUTED, 0.8f);
            for (Link link : links) {
                if (!buttons.containsKey(link.from()) || !buttons.containsKey(link.to())) {
                    continue;
                }
                Rect2f a = buttons.get(link.from()).getBounds();
                Rect2f b = buttons.get(link.to()).getBounds();
                float x1 = a.right();
                float y1 = a.y() + a.height() / 2.0f;
                float x2 = b.x();
                float y2 = b.y() + b.height() / 2.0f;
                float mid = x1 + 30.0f;
                pipeline.drawRect(x1, y1 - 1.0f, mid - x1, 2.0f, color);
                pipeline.drawRect(mid - 1.0f, Math.min(y1, y2), 2.0f, Math.abs(y2 - y1) + 2.0f, color);
                pipeline.drawRect(Math.min(mid, x2), y2 - 1.0f, Math.abs(x2 - mid), 2.0f, color);
            }
        }
    }
}
