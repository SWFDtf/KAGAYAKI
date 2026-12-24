package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Knoten- und Skill-Tree-Canvas ({@code #1915}): unendliches Pan/Zoom, Bezierkanten, leuchtender Voraussetzungspfad
 * zum gewählten Knoten, Suchsprung und Mini-Übersichtskarte. Nur sichtbare Elemente werden gezeichnet, alle Flächen in
 * einem Draw-Call.
 */
public final class SkillTreeCanvasWidget extends UiNode {

    private static final float NODE_W = 140.0f;
    private static final float NODE_H = 56.0f;
    private static final float MINI_W = 200.0f;
    private static final float MINI_H = 130.0f;
    private static final float LABEL_ZOOM = 0.7f;

    /**
     * Knoten.
     *
     * @param id       Kennung
     * @param label    Beschriftung
     * @param x        Welt-X (Mitte)
     * @param y        Welt-Y (Mitte)
     * @param unlocked freigeschaltet
     */
    public record Node(String id, String label, float x, float y, boolean unlocked) {
    }

    /**
     * Kante von der Voraussetzung zum Folgeknoten.
     *
     * @param from Voraussetzung
     * @param to   Folgeknoten
     */
    public record Edge(String from, String to) {
    }

    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final List<Edge> edges = new ArrayList<>();
    private final Map<String, List<Edge>> incoming = new LinkedHashMap<>();
    private final UiMeshBatch mesh = new UiMeshBatch();
    private final UiSpring viewX = new UiSpring(1.0, 0.4, 0.0);
    private final UiSpring viewY = new UiSpring(1.0, 0.4, 0.0);
    private float zoom = 1.0f;
    private boolean reducedMotion;
    private boolean panning;
    private float lastX;
    private float lastY;
    private String selected;
    private Set<Edge> path = Set.of();
    private int drawnNodes;
    private int drawnEdges;

    /** Erzeugt ein leeres Canvas. */
    public SkillTreeCanvasWidget() {
    }

    /**
     * Fügt einen Knoten ein oder ersetzt ihn.
     *
     * @param node Knoten
     */
    public void addNode(Node node) {
        nodes.put(node.id(), node);
    }

    /**
     * Fügt eine Kante ein.
     *
     * @param from Voraussetzung
     * @param to   Folgeknoten
     */
    public void addEdge(String from, String to) {
        if (!nodes.containsKey(from) || !nodes.containsKey(to)) {
            throw new IllegalArgumentException("Unbekannter Knoten in Kante " + from + " -> " + to);
        }
        Edge e = new Edge(from, to);
        if (incoming.getOrDefault(to, List.of()).contains(e)) {
            return;
        }
        edges.add(e);
        incoming.computeIfAbsent(to, k -> new ArrayList<>()).add(e);
    }

    /**
     * Wählt einen Knoten und bestimmt alle Kanten seiner Voraussetzungskette.
     *
     * @param id Knoten oder {@code null}
     */
    public void select(String id) {
        selected = id;
        Set<Edge> found = new HashSet<>();
        Deque<String> todo = new ArrayDeque<>();
        if (id != null) {
            todo.add(id);
        }
        while (!todo.isEmpty()) {
            for (Edge e : incoming.getOrDefault(todo.pop(), List.of())) {
                if (found.add(e)) {
                    todo.add(e.from());
                }
            }
        }
        path = found;
    }

    /**
     * Kanten des leuchtenden Pfads.
     *
     * @return Kanten
     */
    public Set<Edge> prerequisitePath() {
        return Set.copyOf(path);
    }

    /**
     * Suchsprung auf den ersten Knoten, dessen Kennung oder Beschriftung den Text enthält.
     *
     * @param query Suchtext
     * @return gefundener Knoten
     */
    public Optional<Node> search(String query) {
        String q = query.strip().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return Optional.empty();
        }
        Optional<Node> hit = nodes.values().stream()
                .filter(n -> n.label().toLowerCase(Locale.ROOT).contains(q)
                        || n.id().toLowerCase(Locale.ROOT).contains(q))
                .findFirst();
        hit.ifPresent(n -> {
            select(n.id());
            moveTo(n.x(), n.y());
        });
        return hit;
    }

    private void moveTo(float x, float y) {
        if (reducedMotion) {
            viewX.snap(x);
            viewY.snap(y);
        } else {
            viewX.retarget(x);
            viewY.retarget(y);
        }
    }

    /**
     * Reduzierte Bewegung: Sprünge ohne Feder, kein Pulsieren.
     *
     * @param reduced an oder aus
     */
    public void setReducedMotion(boolean reduced) {
        this.reducedMotion = reduced;
    }

    /**
     * Setzt den Ausschnitt.
     *
     * @param centerX Welt-X in der Mitte
     * @param centerY Welt-Y in der Mitte
     * @param scale   Zoom
     */
    public void setView(float centerX, float centerY, float scale) {
        viewX.snap(centerX);
        viewY.snap(centerY);
        zoom = Math.clamp(scale, 0.02f, 4.0f);
    }

    /**
     * Zoom.
     *
     * @return Pixel je Welteinheit
     */
    public float zoom() {
        return zoom;
    }

    /**
     * Welt-X in der Bildmitte.
     *
     * @return X
     */
    public float centerX() {
        return (float) viewX.value();
    }

    /**
     * Welt-Y in der Bildmitte.
     *
     * @return Y
     */
    public float centerY() {
        return (float) viewY.value();
    }

    /**
     * Zuletzt gezeichnete Knoten.
     *
     * @return Anzahl
     */
    public int drawnNodes() {
        return drawnNodes;
    }

    /**
     * Zuletzt gezeichnete Kanten.
     *
     * @return Anzahl
     */
    public int drawnEdges() {
        return drawnEdges;
    }

    private float sx(float worldX) {
        return getBounds().x() + getBounds().width() / 2.0f + (worldX - (float) viewX.value()) * zoom;
    }

    private float sy(float worldY) {
        return getBounds().y() + getBounds().height() / 2.0f + (worldY - (float) viewY.value()) * zoom;
    }

    private Rect2f worldExtent() {
        float x0 = Float.MAX_VALUE;
        float y0 = Float.MAX_VALUE;
        float x1 = -Float.MAX_VALUE;
        float y1 = -Float.MAX_VALUE;
        for (Node n : nodes.values()) {
            x0 = Math.min(x0, n.x() - NODE_W);
            y0 = Math.min(y0, n.y() - NODE_H);
            x1 = Math.max(x1, n.x() + NODE_W);
            y1 = Math.max(y1, n.y() + NODE_H);
        }
        return nodes.isEmpty() ? new Rect2f(0.0f, 0.0f, 1.0f, 1.0f) : new Rect2f(x0, y0, x1 - x0, y1 - y0);
    }

    /**
     * Fläche der Übersichtskarte.
     *
     * @return unten rechts
     */
    public Rect2f minimapBounds() {
        Rect2f b = getBounds();
        return new Rect2f(b.x() + b.width() - MINI_W - 12.0f, b.y() + b.height() - MINI_H - 12.0f, MINI_W, MINI_H);
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        Rect2f mini = minimapBounds();
        if (mini.contains(lx, ly)) {
            Rect2f world = worldExtent();
            float scale = Math.min(mini.width() / world.width(), mini.height() / world.height());
            moveTo(world.x() + (lx - mini.x()) / scale, world.y() + (ly - mini.y()) / scale);
            return true;
        }
        for (Node n : nodes.values()) {
            if (Math.abs(lx - sx(n.x())) <= NODE_W / 2.0f * zoom && Math.abs(ly - sy(n.y())) <= NODE_H / 2.0f * zoom) {
                select(n.id());
                return true;
            }
        }
        // Greifen stoppt eine laufende Fahrt am angezeigten Wert.
        viewX.snap(viewX.value());
        viewY.snap(viewY.value());
        panning = true;
        lastX = lx;
        lastY = ly;
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (panning) {
            viewX.snap(viewX.value() - (lx - lastX) / zoom);
            viewY.snap(viewY.value() - (ly - lastY) / zoom);
            lastX = lx;
            lastY = ly;
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean was = panning;
        panning = false;
        return was;
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        float wx = (float) viewX.value() + (lx - sx((float) viewX.value())) / zoom;
        float wy = (float) viewY.value() + (ly - sy((float) viewY.value())) / zoom;
        float next = Math.clamp(zoom * (float) Math.pow(1.15, scrollY), 0.02f, 4.0f);
        // Der Weltpunkt unter dem Zeiger bleibt stehen.
        viewX.snap(wx - (wx - viewX.value()) * zoom / next);
        viewY.snap(wy - (wy - viewY.value()) * zoom / next);
        zoom = next;
        return true;
    }

    @Override
    public void update(double dt) {
        viewX.advance(dt);
        viewY.advance(dt);
        super.update(dt);
    }

    private static float cubic(float p0, float p1, float p2, float p3, float t) {
        float u = 1.0f - t;
        return u * u * u * p0 + 3.0f * u * u * t * p1 + 3.0f * u * t * t * p2 + t * t * t * p3;
    }

    private void edge(Edge e, float[] color, float width) {
        Node a = nodes.get(e.from());
        Node c = nodes.get(e.to());
        float x0 = sx(a.x() + NODE_W / 2.0f);
        float y0 = sy(a.y());
        float x3 = sx(c.x() - NODE_W / 2.0f);
        float y3 = sy(c.y());
        float bend = Math.max(40.0f * zoom, Math.abs(x3 - x0) / 2.0f);
        float x1 = x0 + bend;
        float x2 = x3 - bend;
        Rect2f b = getBounds();
        if (Math.max(Math.max(x0, x1), Math.max(x2, x3)) < b.x()
                || Math.min(Math.min(x0, x1), Math.min(x2, x3)) > b.x() + b.width()
                || Math.max(y0, y3) < b.y() || Math.min(y0, y3) > b.y() + b.height()) {
            return;
        }
        drawnEdges++;
        int segments = Math.clamp((long) ((Math.abs(x3 - x0) + Math.abs(y3 - y0)) / 24.0f), 2, 24);
        float px = x0;
        float py = y0;
        for (int i = 1; i <= segments; i++) {
            float t = (float) i / segments;
            float x = cubic(x0, x1, x2, x3, t);
            float y = cubic(y0, y0, y3, y3, t);
            mesh.line(px, py, x, y, width, color);
            px = x;
            py = y;
        }
    }

    /** Gibt GL-Ressourcen frei. */
    public void dispose() {
        mesh.dispose();
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, b);
        drawnNodes = 0;
        drawnEdges = 0;
        float pulse = reducedMotion ? 1.0f : 0.7f + 0.3f * (float) Math.sin(elapsedSeconds * 4.0);
        float[] idle = ThemePalette.premultipliedRgba(ThemePalette.BORDER, 1.0f);
        float[] glow = ThemePalette.premultipliedRgba(ThemePalette.ACTIVE_SELECTED, 0.35f * pulse);
        float[] core = ThemePalette.premultipliedRgba(ThemePalette.ACTIVE_SELECTED, 1.0f);
        for (Edge e : edges) {
            if (!path.contains(e)) {
                edge(e, idle, Math.max(1.0f, 2.0f * zoom));
            }
        }
        for (Edge e : path) {
            int counted = drawnEdges;
            edge(e, glow, Math.max(4.0f, 9.0f * zoom));
            drawnEdges = counted;
            edge(e, core, Math.max(1.5f, 3.0f * zoom));
        }
        float[] open = ThemePalette.premultipliedRgba(ThemePalette.ELEVATED, 1.0f);
        float[] locked = ThemePalette.premultipliedRgba(ThemePalette.PANEL_SURFACE, 1.0f);
        float w = NODE_W * zoom;
        float h = NODE_H * zoom;
        List<Node> labelled = new ArrayList<>();
        for (Node n : nodes.values()) {
            float x = sx(n.x()) - w / 2.0f;
            float y = sy(n.y()) - h / 2.0f;
            if (x + w < b.x() || x > b.x() + b.width() || y + h < b.y() || y > b.y() + b.height()) {
                continue;
            }
            drawnNodes++;
            if (n.id().equals(selected)) {
                mesh.rect(x - 3.0f, y - 3.0f, w + 6.0f, h + 6.0f, core);
            }
            mesh.rect(x, y, w, h, n.unlocked() ? open : locked);
            mesh.rect(x, y, Math.max(1.0f, 4.0f * zoom), h, n.unlocked() ? core : idle);
            labelled.add(n);
        }
        mesh.flush(pipeline);
        if (zoom >= LABEL_ZOOM) {
            for (Node n : labelled) {
                HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, n.label(),
                        new Rect2f(sx(n.x()) - w / 2.0f + 8.0f, sy(n.y()) - 8.0f, w - 12.0f, 18.0f), 14.0f,
                        ThemePalette.TEXT_PRIMARY, getAlpha());
            }
        }
        minimap();
        mesh.flush(pipeline);
        UiRenderSupport.popScissor(pipeline, scissor);
    }

    private void minimap() {
        Rect2f mini = minimapBounds();
        Rect2f world = worldExtent();
        float scale = Math.min(mini.width() / world.width(), mini.height() / world.height());
        mesh.rect(mini.x(), mini.y(), mini.width(), mini.height(),
                ThemePalette.premultipliedRgba(ThemePalette.CANVAS_BG, 0.9f));
        float[] dot = ThemePalette.premultipliedRgba(ThemePalette.TEXT_MUTED, 1.0f);
        for (Node n : nodes.values()) {
            mesh.rect(mini.x() + (n.x() - world.x()) * scale - 1.5f, mini.y() + (n.y() - world.y()) * scale - 1.5f,
                    3.0f, 3.0f, dot);
        }
        Rect2f b = getBounds();
        float x0 = Math.clamp(mini.x() + ((float) viewX.value() - b.width() / 2.0f / zoom - world.x()) * scale,
                mini.x(), mini.x() + mini.width());
        float y0 = Math.clamp(mini.y() + ((float) viewY.value() - b.height() / 2.0f / zoom - world.y()) * scale,
                mini.y(), mini.y() + mini.height());
        float x1 = Math.clamp(x0 + b.width() / zoom * scale, mini.x(), mini.x() + mini.width());
        float y1 = Math.clamp(y0 + b.height() / zoom * scale, mini.y(), mini.y() + mini.height());
        float[] frame = ThemePalette.premultipliedRgba(ThemePalette.ACCENT_HOVER, 1.0f);
        mesh.line(x0, y0, x1, y0, 1.5f, frame);
        mesh.line(x1, y0, x1, y1, 1.5f, frame);
        mesh.line(x1, y1, x0, y1, 1.5f, frame);
        mesh.line(x0, y1, x0, y0, 1.5f, frame);
    }
}
