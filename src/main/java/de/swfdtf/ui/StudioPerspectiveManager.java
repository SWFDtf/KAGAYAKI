package de.swfdtf.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Perspektiven-Umschalter des Studios mit Toolbar, Kurzbefehlen und je Perspektive gemerktem Docking-Layout
 * ({@code #1231}).
 *
 * <p>Jede Perspektive behält ihren {@link DockLayoutEngine}-Baum, ihre Seitenleisten, ihre Werkzeugpalette und
 * (falls Fenster-Zugriff gesetzt ist) ihre Fenstergeometrie. Umschalten per Toolbar-Button oder
 * {@code Ctrl/Cmd+1} bis {@code Ctrl/Cmd+4}.</p>
 */
public final class StudioPerspectiveManager extends UiNode {

    /** Höhe der Toolbar. */
    public static final float TOOLBAR_HEIGHT = 30.0f;
    private static final float BUTTON_WIDTH = 100.0f;

    /** Die vier Perspektiven; die Reihenfolge entspricht den Kurzbefehlen 1 bis 4. */
    public enum Perspective {
        /** Schreiben. */
        STORY,
        /** Inszenieren. */
        DIRECTOR,
        /** Fehlersuche. */
        DEBUGGER,
        /** Leistungsmessung. */
        PROFILER
    }

    /**
     * Position und Größe des Studio-Fensters.
     *
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite
     * @param height Höhe
     */
    public record WindowGeometry(int x, int y, int width, int height) {
    }

    private static final class State {
        private DockLayoutEngine dock;
        private List<String> sidebars;
        private List<String> tools;
        private WindowGeometry window;

        private State(DockLayoutEngine dock, List<String> sidebars, List<String> tools) {
            this.dock = dock;
            this.sidebars = List.copyOf(sidebars);
            this.tools = List.copyOf(tools);
        }
    }

    private final Map<Perspective, State> states = new EnumMap<>(Perspective.class);
    private final Map<Perspective, TextButton> buttons = new EnumMap<>(Perspective.class);
    private final DockWorkspace workspace;
    private Perspective current = Perspective.STORY;
    private Supplier<WindowGeometry> windowReader = () -> null;
    private Consumer<WindowGeometry> windowWriter = g -> {
    };

    /** Erzeugt den Umschalter mit den vier Standard-Layouts; aktiv ist {@code STORY}. */
    public StudioPerspectiveManager() {
        states.put(Perspective.STORY, new State(columns("assets", "script", "preview"),
                List.of("assets"), List.of("text", "choice", "jump")));
        states.put(Perspective.DIRECTOR, new State(columns("stage", "preview", "timeline"),
                List.of("stage"), List.of("move", "camera", "keyframe")));
        states.put(Perspective.DEBUGGER, new State(columns("variables", "script", "console"),
                List.of("variables"), List.of("step", "continue", "breakpoint")));
        states.put(Perspective.PROFILER, new State(columns("metrics", "profiler", "console"),
                List.of("metrics"), List.of("record", "snapshot")));
        workspace = new DockWorkspace(states.get(current).dock);
        addChild(workspace);
        for (Perspective p : Perspective.values()) {
            TextButton button = new TextButton(p.name().charAt(0) + p.name().substring(1).toLowerCase(Locale.ROOT),
                    () -> switchTo(p));
            buttons.put(p, button);
            addChild(button);
        }
        mark();
    }

    /**
     * Liefert die Docking-Fläche.
     *
     * @return Fläche
     */
    public DockWorkspace workspace() {
        return workspace;
    }

    /**
     * Liefert die aktive Perspektive.
     *
     * @return Perspektive
     */
    public Perspective current() {
        return current;
    }

    /**
     * Liefert die Seitenleisten der aktiven Perspektive.
     *
     * @return Panel-IDs
     */
    public List<String> activeSidebars() {
        return states.get(current).sidebars;
    }

    /**
     * Liefert die Werkzeugpalette der aktiven Perspektive.
     *
     * @return Werkzeug-IDs
     */
    public List<String> toolPalette() {
        return states.get(current).tools;
    }

    /**
     * Ändert Seitenleisten und Werkzeugpalette der aktiven Perspektive.
     *
     * @param sidebars Seitenleisten
     * @param tools    Werkzeuge
     */
    public void configure(List<String> sidebars, List<String> tools) {
        states.get(current).sidebars = List.copyOf(sidebars);
        states.get(current).tools = List.copyOf(tools);
    }

    /**
     * Setzt den Zugriff auf das Studio-Fenster.
     *
     * @param reader liest die aktuelle Geometrie
     * @param writer stellt eine Geometrie her
     */
    public void setWindowAccess(Supplier<WindowGeometry> reader, Consumer<WindowGeometry> writer) {
        windowReader = Objects.requireNonNull(reader, "reader");
        windowWriter = Objects.requireNonNull(writer, "writer");
    }

    /**
     * Liefert den Toolbar-Button einer Perspektive.
     *
     * @param perspective Perspektive
     * @return Button
     */
    public TextButton button(Perspective perspective) {
        return buttons.get(perspective);
    }

    /**
     * Wechselt die Perspektive und stellt ihre zuletzt genutzte Geometrie wieder her.
     *
     * @param perspective Ziel
     */
    public void switchTo(Perspective perspective) {
        if (perspective == current) {
            return;
        }
        states.get(current).window = windowReader.get();
        current = perspective;
        State state = states.get(current);
        if (state.window != null) {
            windowWriter.accept(state.window);
        }
        workspace.setDock(state.dock);
        mark();
    }

    /**
     * Serialisiert alle Perspektiven (über Neustarts hinweg).
     *
     * @return JSON
     */
    public String toJson() {
        states.get(current).window = windowReader.get();
        JsonObject doc = new JsonObject();
        doc.addProperty("current", current.name());
        states.forEach((p, s) -> {
            JsonObject o = new JsonObject();
            o.addProperty("dock", s.dock.toJson());
            o.add("sidebars", array(s.sidebars));
            o.add("tools", array(s.tools));
            if (s.window != null) {
                JsonArray w = new JsonArray();
                w.add(s.window.x());
                w.add(s.window.y());
                w.add(s.window.width());
                w.add(s.window.height());
                o.add("window", w);
            }
            doc.add(p.name(), o);
        });
        return doc.toString();
    }

    /**
     * Stellt den Zustand aus {@link #toJson()} wieder her.
     *
     * @param json JSON
     */
    public void restore(String json) {
        JsonObject doc = JsonParser.parseString(json).getAsJsonObject();
        for (Perspective p : Perspective.values()) {
            JsonObject o = doc.getAsJsonObject(p.name());
            State s = new State(DockLayoutEngine.fromJson(o.get("dock").getAsString()),
                    strings(o.getAsJsonArray("sidebars")), strings(o.getAsJsonArray("tools")));
            if (o.has("window")) {
                JsonArray w = o.getAsJsonArray("window");
                s.window = new WindowGeometry(w.get(0).getAsInt(), w.get(1).getAsInt(),
                        w.get(2).getAsInt(), w.get(3).getAsInt());
            }
            states.put(p, s);
        }
        current = Perspective.valueOf(doc.get("current").getAsString());
        if (states.get(current).window != null) {
            windowWriter.accept(states.get(current).window);
        }
        workspace.setDock(states.get(current).dock);
        mark();
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        float x = getBounds().x() + Perspective.values().length * (BUTTON_WIDTH + 4.0f) + 16.0f;
        StudioWidgetPaint.text(pipeline, fontManager, textureManager, String.join("  |  ", toolPalette()),
                x, getBounds().y() + 7.0f, 13.0f, ThemePalette.TEXT_MUTED, false);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        float x = resolvedBounds.x();
        for (TextButton button : buttons.values()) {
            button.layout(new Rect2f(x, resolvedBounds.y(), BUTTON_WIDTH, TOOLBAR_HEIGHT));
            x += BUTTON_WIDTH + 4.0f;
        }
        workspace.layout(new Rect2f(resolvedBounds.x(), resolvedBounds.y() + TOOLBAR_HEIGHT,
                resolvedBounds.width(), Math.max(0.0f, resolvedBounds.height() - TOOLBAR_HEIGHT)));
    }

    @Override
    public boolean dispatchKeyPressed(int key, int mods) {
        int index = key - GLFW.GLFW_KEY_1;
        if ((mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0
                && index >= 0 && index < Perspective.values().length) {
            switchTo(Perspective.values()[index]);
            return true;
        }
        return super.dispatchKeyPressed(key, mods);
    }

    private void mark() {
        buttons.forEach((p, b) -> b.setBorderColorHex(p == current ? ThemePalette.ACTIVE_SELECTED
                : ThemePalette.BORDER));
    }

    private static DockLayoutEngine columns(String left, String middle, String right) {
        return new DockLayoutEngine(new SplitNode("root", SplitNode.Orientation.HORIZONTAL, 0.2,
                new TabWellNode("left", List.of(left), 0),
                new SplitNode("inner", SplitNode.Orientation.HORIZONTAL, 0.65,
                        new TabWellNode("middle", List.of(middle), 0),
                        new TabWellNode("right", List.of(right), 0))));
    }

    private static JsonArray array(List<String> values) {
        JsonArray a = new JsonArray();
        values.forEach(a::add);
        return a;
    }

    private static List<String> strings(JsonArray a) {
        List<String> values = new ArrayList<>();
        a.forEach(e -> values.add(e.getAsString()));
        return values;
    }
}
