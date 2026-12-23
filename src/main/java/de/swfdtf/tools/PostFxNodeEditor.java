package de.swfdtf.tools;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.GpuTextureFormat;
import de.swfdtf.graphics.PostFxComposer;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Knoteneditor für den {@link PostFxComposer} ({@code #1552}): Ausgang eines Knotens per Ziehen auf einen Eingang
 * verbinden. Verbindungen, die einen Zyklus schlössen, werden abgelehnt; jeder Stand wird mit dem RenderGraph des
 * Composers geprüft, und nur ein gültiger Graph lässt sich als {@code .vjava}-Preset speichern.
 *
 * <p>Noch nicht in das {@code StudioWindowController}-Layout eingehängt.</p>
 */
public final class PostFxNodeEditor extends UiNode {

    /** Breite eines Knotens. */
    public static final float NODE_WIDTH = 140.0f;
    /** Höhe eines Knotens. */
    public static final float NODE_HEIGHT = 56.0f;
    /** Kantenlänge eines Anschlusses. */
    public static final float PORT = 14.0f;

    /** Knotenarten. */
    public enum Kind {
        /** Szenenbild (genau einmal). */
        SOURCE(0),
        /** Weichzeichner. */
        BLUR(1),
        /** Bloom. */
        BLOOM(1),
        /** Farbtabelle. */
        LUT(1),
        /** Mischen zweier Bilder. */
        BLEND(2),
        /** Bildschirm (genau einmal). */
        OUTPUT(1);

        private final int inputs;

        Kind(int inputs) {
            this.inputs = inputs;
        }

        /**
         * Anzahl der Eingänge.
         *
         * @return Eingänge
         */
        public int inputs() {
            return inputs;
        }
    }

    private static final class Node {
        private final String id;
        private final Kind kind;
        private final String[] from;
        private final TextWidget box;
        private float x;
        private float y;

        private Node(String id, Kind kind, float x, float y) {
            this.id = id;
            this.kind = kind;
            this.from = new String[kind.inputs()];
            this.x = x;
            this.y = y;
            this.box = new TextWidget(id);
        }
    }

    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final Map<Kind, Integer> counters = new LinkedHashMap<>();
    private String linkFrom;
    private Node moving;
    private float grabX;
    private float grabY;
    private float pointerX;
    private float pointerY;
    private String message = "";

    /** Erzeugt den Editor mit Quelle und Ausgabe. */
    public PostFxNodeEditor() {
        addNode(Kind.SOURCE, 20.0f, 20.0f);
        addNode(Kind.OUTPUT, 620.0f, 20.0f);
    }

    /**
     * Legt einen Knoten an.
     *
     * @param kind Art
     * @param x    Position im Editor
     * @param y    Position im Editor
     * @return ID ({@code scene}, {@code backbuffer} oder Art mit laufender Nummer)
     */
    public String addNode(Kind kind, float x, float y) {
        String id = switch (kind) {
            case SOURCE -> PostFxComposer.SCENE;
            case OUTPUT -> PostFxComposer.BACKBUFFER;
            default -> kind.name().toLowerCase(Locale.ROOT) + counters.merge(kind, 1, Integer::sum);
        };
        if (nodes.containsKey(id)) {
            throw new IllegalArgumentException("Knoten existiert bereits: " + id);
        }
        Node node = new Node(id, kind, x, y);
        node.box.setFontSize(13.0f);
        node.box.setBackgroundColorHex("#161b22");
        node.box.setBorderColorHex("#30363d");
        node.box.setBorderThickness(2.0f);
        node.box.setCornerRadius(8.0f);
        node.box.setPadding(12.0f);
        nodes.put(id, node);
        addChild(node.box);
        layout(getBounds());
        return id;
    }

    /**
     * Verbindet den Ausgang eines Knotens mit einem Eingang; eine vorhandene Verbindung wird ersetzt.
     *
     * @param from Quelle
     * @param to   Ziel
     * @param port Eingangsnummer
     * @return {@code false}, wenn abgelehnt (Zyklus oder unmöglicher Anschluss); der Graph bleibt dann unverändert
     */
    public boolean connect(String from, String to, int port) {
        Node source = nodes.get(from);
        Node target = nodes.get(to);
        if (source == null || target == null || source.kind == Kind.OUTPUT || port < 0 || port >= target.from.length) {
            message = "Anschluss nicht möglich";
            return false;
        }
        if (dependsOn(source, to)) {
            message = "Abgelehnt: Die Verbindung würde einen Zyklus schließen";
            return false;
        }
        target.from[port] = from;
        message = "";
        return true;
    }

    private boolean dependsOn(Node node, String id) {
        return node.id.equals(id)
                || Arrays.stream(node.from).anyMatch(f -> f != null && dependsOn(nodes.get(f), id));
    }

    /**
     * Liefert die Quelle eines Eingangs.
     *
     * @param id   Knoten
     * @param port Eingang
     * @return Quell-ID oder {@code null}
     */
    public String inputOf(String id, int port) {
        return nodes.get(id).from[port];
    }

    /**
     * Liefert die letzte Meldung.
     *
     * @return Meldung oder leer
     */
    public String message() {
        return message;
    }

    /**
     * Prüft den Graphen.
     *
     * @return Probleme; leer = gültig
     */
    public List<String> validate() {
        List<String> problems = new ArrayList<>();
        for (Node n : nodes.values()) {
            for (int i = 0; i < n.from.length; i++) {
                if (n.from[i] == null) {
                    problems.add(n.id + ": Eingang " + (i + 1) + " ist nicht verbunden");
                }
            }
        }
        if (problems.isEmpty()) {
            Set<GpuTextureFormat> formats = EnumSet.allOf(GpuTextureFormat.class);
            formats.removeIf(GpuTextureFormat::isDepth);
            try (PostFxComposer composer = PostFxComposer.parse(dsl(), 16, 16,
                    new PostFxComposer.CountingAllocator(), formats)) {
                composer.compiled();
            } catch (IllegalArgumentException | IllegalStateException e) {
                problems.add(e.getMessage());
            }
        }
        return problems;
    }

    private String dsl() {
        List<String> done = new ArrayList<>(List.of(PostFxComposer.SCENE));
        StringBuilder out = new StringBuilder();
        for (Node n : nodes.values()) {
            emit(n, done, out);
        }
        out.append("present ").append(nodes.get(PostFxComposer.BACKBUFFER).from[0]).append('\n');
        return out.toString();
    }

    private void emit(Node node, List<String> done, StringBuilder out) {
        if (done.contains(node.id) || node.kind == Kind.OUTPUT) {
            return;
        }
        for (String f : node.from) {
            emit(nodes.get(f), done, out);
        }
        done.add(node.id);
        out.append("pass ").append(node.id).append(" in=").append(String.join(",", node.from))
                .append(" out=").append(node.id).append(" format=RGBA16F\n");
    }

    /**
     * Erzeugt das Preset: je Zeile der Composer-Deklaration ein {@code define}.
     *
     * @return {@code .vjava}-Quelltext
     * @throws IllegalStateException bei ungültigem Graphen
     */
    public String toVJava() {
        List<String> problems = validate();
        if (!problems.isEmpty()) {
            throw new IllegalStateException(String.join("; ", problems));
        }
        StringBuilder out = new StringBuilder("# Post-FX-Preset\n");
        int i = 0;
        for (String line : dsl().split("\n")) {
            out.append("define postfx_line_").append(i++).append(" = \"").append(line).append("\"\n");
        }
        return out.toString();
    }

    /**
     * Speichert einen gültigen Graphen.
     *
     * @param file Zieldatei
     * @return {@code false} bei ungültigem Graphen (Meldung in {@link #message()}, nichts geschrieben)
     * @throws IOException bei Schreibfehlern
     */
    public boolean save(Path file) throws IOException {
        List<String> problems = validate();
        if (!problems.isEmpty()) {
            message = String.join("; ", problems);
            return false;
        }
        Files.writeString(file, toVJava(), StandardCharsets.UTF_8);
        message = "Gespeichert";
        return true;
    }

    /**
     * Fläche eines Ausgangsanschlusses.
     *
     * @param id Knoten
     * @return Rechteck
     */
    public Rect2f outputPort(String id) {
        Rect2f b = nodes.get(id).box.getBounds();
        return new Rect2f(b.right() - PORT / 2.0f, b.y() + (b.height() - PORT) / 2.0f, PORT, PORT);
    }

    /**
     * Fläche eines Eingangsanschlusses.
     *
     * @param id   Knoten
     * @param port Eingang
     * @return Rechteck
     */
    public Rect2f inputPort(String id, int port) {
        Node n = nodes.get(id);
        Rect2f b = n.box.getBounds();
        float step = b.height() / n.from.length;
        return new Rect2f(b.x() - PORT / 2.0f, b.y() + step * port + (step - PORT) / 2.0f, PORT, PORT);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        for (Node n : nodes.values()) {
            n.box.layout(new Rect2f(area.x() + n.x, area.y() + n.y, NODE_WIDTH, NODE_HEIGHT));
        }
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        pointerX = lx;
        pointerY = ly;
        for (Node n : nodes.values()) {
            if (n.kind != Kind.OUTPUT && outputPort(n.id).contains(lx, ly)) {
                linkFrom = n.id;
                return true;
            }
        }
        for (Node n : nodes.values()) {
            if (n.box.getBounds().contains(lx, ly)) {
                moving = n;
                grabX = lx - n.box.getBounds().x();
                grabY = ly - n.box.getBounds().y();
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        pointerX = lx;
        pointerY = ly;
        if (moving != null) {
            Rect2f area = getContentBounds();
            moving.x = Math.max(0.0f, lx - grabX - area.x());
            moving.y = Math.max(0.0f, ly - grabY - area.y());
            layout(getBounds());
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean handled = linkFrom != null || moving != null;
        if (linkFrom != null) {
            for (Node n : nodes.values()) {
                for (int i = 0; i < n.from.length; i++) {
                    if (inputPort(n.id, i).contains(lx, ly)) {
                        connect(linkFrom, n.id, i);
                    }
                }
            }
        }
        linkFrom = null;
        moving = null;
        return handled;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (pipeline == null || !pipeline.isInitialized()) {
            return;
        }
        for (Node n : nodes.values()) {
            for (int i = 0; i < n.from.length; i++) {
                if (n.from[i] != null) {
                    line(pipeline, outputPort(n.from[i]), inputPort(n.id, i).x() + PORT / 2.0f,
                            inputPort(n.id, i).y() + PORT / 2.0f);
                }
            }
        }
        if (linkFrom != null) {
            line(pipeline, outputPort(linkFrom), pointerX, pointerY);
        }
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                       double elapsedSeconds) {
        super.render(pipeline, fontManager, textureManager, elapsedSeconds);
        if (!isVisible() || pipeline == null || !pipeline.isInitialized()) {
            return;
        }
        for (Node n : nodes.values()) {
            if (n.kind != Kind.OUTPUT) {
                port(pipeline, outputPort(n.id), n.id.equals(linkFrom));
            }
            for (int i = 0; i < n.from.length; i++) {
                port(pipeline, inputPort(n.id, i), false);
            }
        }
    }

    private static void port(RenderPipeline2D pipeline, Rect2f p, boolean active) {
        pipeline.drawRect(p.x(), p.y(), p.width(), p.height(), active ? 0.95f : 0.35f, active ? 0.8f : 0.65f,
                active ? 0.38f : 1.0f, 1.0f);
    }

    private static void line(RenderPipeline2D pipeline, Rect2f from, float toX, float toY) {
        float x = from.x() + PORT / 2.0f;
        float y = from.y() + PORT / 2.0f;
        int steps = Math.max(1, (int) (Math.hypot(toX - x, toY - y) / 4.0));
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            pipeline.drawRect(x + (toX - x) * t - 1.0f, y + (toY - y) * t - 1.0f, 2.0f, 2.0f, 0.55f, 0.6f, 0.65f,
                    1.0f);
        }
    }
}
