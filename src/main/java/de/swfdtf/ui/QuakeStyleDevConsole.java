package de.swfdtf.ui;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.StateStore;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Entwickler-Konsole, die vom oberen Rand einklappt ({@code #1964}): Befehle mit Tab-Vervollständigung, Verlauf auf den
 * Pfeiltasten, farbige Log-Zeilen mit Filter (F2) und Blick in den Spielzustand. Befehle antworten sofort.
 */
public final class QuakeStyleDevConsole extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "dev_console";

    private static final List<String> COMMANDS = List.of("help", "ui.dump", "state.get", "state.list", "log.filter",
            "clear");
    private static final int MAX_LINES = 500;
    private static final float HEIGHT = 520.0f;
    private static final float LINE = 22.0f;

    /** Art einer Zeile; bestimmt Farbe und Filter. */
    public enum Level {
        /** Ausgabe eines Befehls, immer sichtbar. */
        OUTPUT(ThemePalette.TEXT_PRIMARY),
        /** Log: Hinweis. */
        INFO(ThemePalette.TEXT_MUTED),
        /** Log: Warnung. */
        WARN(ThemePalette.WARNING),
        /** Log: Fehler. */
        ERROR(ThemePalette.ERROR);

        private final String color;

        Level(String color) {
            this.color = color;
        }

        /**
         * Farbe der Zeile.
         *
         * @return Hex-Farbe
         */
        public String color() {
            return color;
        }
    }

    /**
     * Eine Zeile.
     *
     * @param level Art
     * @param text  Inhalt
     */
    public record Line(Level level, String text) {
    }

    private final ScreenManager screens;
    private final Supplier<? extends StateStore> state;
    private final Deque<Line> lines = new ArrayDeque<>();
    private final List<String> history = new ArrayList<>();
    private final TextInput input = new TextInput("", null);
    private int historyAt;
    private Level filter = Level.INFO;
    private double open;

    /**
     * Erzeugt die Konsole.
     *
     * @param screens Screen-Stapel
     * @param state   Spielzustand
     * @param logger  Engine-Log, dessen Zeilen mitlaufen
     */
    public QuakeStyleDevConsole(ScreenManager screens, Supplier<? extends StateStore> state, EngineLogger logger) {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR + 1, true);
        this.screens = Objects.requireNonNull(screens, "screens");
        this.state = Objects.requireNonNull(state, "state");
        keepUnscaled();
        logger.addListener(entry -> print(switch (entry.level()) {
            case ERROR -> Level.ERROR;
            case WARN -> Level.WARN;
            default -> Level.INFO;
        }, entry.category() + ": " + entry.message()));
        input.setOnChanged(text -> {
            // Die Taste, die die Konsole öffnet, tippt nichts.
            if (text.indexOf('`') >= 0 || text.indexOf('^') >= 0) {
                input.setText(text.replace("`", "").replace("^", ""));
            }
        });
        UiNode panel = new Panel();
        panel.addChild(input);
        setRoot(panel);
        addKeyBinding(GLFW.GLFW_KEY_ENTER, this::submit);
        addKeyBinding(GLFW.GLFW_KEY_KP_ENTER, this::submit);
        addKeyBinding(GLFW.GLFW_KEY_UP, () -> recall(-1));
        addKeyBinding(GLFW.GLFW_KEY_DOWN, () -> recall(1));
        addKeyBinding(GLFW.GLFW_KEY_TAB, this::complete);
        addKeyBinding(GLFW.GLFW_KEY_F2, () -> setFilter(filter == Level.ERROR ? Level.INFO
                : Level.values()[filter.ordinal() + 1]));
        setVisible(false);
    }

    @Override
    public void onShow() {
        open = 0.0;
        input.setText("");
    }

    @Override
    public void update(double dt) {
        open = Math.min(1.0, open + dt / 0.15);
        // Erst hier: showScreen nimmt einem modalen Screen den in onShow gesetzten Fokus wieder.
        if (screens.getFocusedNode() != input) {
            screens.requestFocus(input);
        }
        super.update(dt);
    }

    /**
     * Eingabefeld.
     *
     * @return Feld
     */
    public TextInput input() {
        return input;
    }

    /**
     * Zeilen, die der Filter durchlässt.
     *
     * @return Zeilen, älteste zuerst
     */
    public synchronized List<Line> lines() {
        return lines.stream().filter(l -> l.level() == Level.OUTPUT || l.level().ordinal() >= filter.ordinal())
                .toList();
    }

    /**
     * Zeigt Log-Zeilen erst ab dieser Stufe.
     *
     * @param level {@link Level#INFO}, {@link Level#WARN} oder {@link Level#ERROR}
     */
    public void setFilter(Level level) {
        this.filter = Objects.requireNonNull(level, "level");
    }

    private synchronized void print(Level level, String text) {
        lines.add(new Line(level, text));
        while (lines.size() > MAX_LINES) {
            lines.removeFirst();
        }
    }

    private void submit() {
        String command = input.getText().trim();
        input.setText("");
        if (!command.isEmpty()) {
            history.add(command);
            historyAt = history.size();
            execute(command);
        }
    }

    /**
     * Führt einen Befehl aus.
     *
     * @param command Befehl mit Argument
     */
    public void execute(String command) {
        String[] parts = command.trim().split("\\s+", 2);
        String argument = parts.length > 1 ? parts[1] : "";
        print(Level.OUTPUT, "> " + command);
        switch (parts[0]) {
            case "help" -> print(Level.OUTPUT, String.join(" ", COMMANDS));
            case "clear" -> {
                synchronized (this) {
                    lines.clear();
                }
            }
            case "ui.dump" -> {
                for (Screen s : screens.getVisibleScreensSorted()) {
                    if (s != this && (argument.isEmpty() || argument.equals(s.getName()))) {
                        print(Level.OUTPUT, s.getName() + (s.isModal() ? " (modal)" : ""));
                        dump(s.getRoot(), 1);
                    }
                }
            }
            case "state.get" -> {
                String name = argument.startsWith("$") ? argument.substring(1) : argument;
                print(Level.OUTPUT, state.get().has(name) ? "$" + name + " = " + state.get().get(name)
                        : "$" + name + " ist nicht gesetzt");
            }
            case "state.list" -> state.get().keys().stream().sorted()
                    .forEach(key -> print(Level.OUTPUT, "$" + key + " = " + state.get().get(key)));
            case "log.filter" -> {
                try {
                    setFilter(Level.valueOf(argument.toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ex) {
                    print(Level.OUTPUT, "log.filter info|warn|error");
                }
            }
            default -> print(Level.OUTPUT, "Unbekannter Befehl: " + parts[0] + " (help)");
        }
    }

    private void dump(UiNode node, int depth) {
        if (node == null || !node.isVisible()) {
            return;
        }
        Rect2f b = node.getBounds();
        String type = node.getClass().getSimpleName();
        print(Level.OUTPUT, "  ".repeat(depth) + (type.isEmpty() ? "UiNode" : type)
                + (node.getId() == null || node.getId().isEmpty() ? "" : " #" + node.getId())
                + " " + Math.round(b.x()) + "," + Math.round(b.y()) + " " + Math.round(b.width()) + "×"
                + Math.round(b.height()));
        for (UiNode child : node.getChildren()) {
            dump(child, depth + 1);
        }
    }

    private void recall(int step) {
        if (history.isEmpty()) {
            return;
        }
        historyAt = Math.clamp(historyAt + step, 0, history.size());
        String text = historyAt == history.size() ? "" : history.get(historyAt);
        input.setText(text);
        input.setCursorIndex(text.length());
    }

    // Tab: gemeinsamer Anfang aller Treffer unter Befehlen bzw. $-Variablen; mehrere werden aufgelistet.
    private void complete() {
        String text = input.getText();
        int cut = text.lastIndexOf(' ') + 1;
        String word = text.substring(cut);
        List<String> candidates = cut == 0 ? COMMANDS
                : state.get().keys().stream().map(key -> "$" + key).sorted().toList();
        List<String> hits = candidates.stream().filter(c -> c.startsWith(word)).toList();
        if (hits.isEmpty()) {
            return;
        }
        String common = hits.get(0);
        for (String hit : hits) {
            while (!hit.startsWith(common)) {
                common = common.substring(0, common.length() - 1);
            }
        }
        if (hits.size() > 1) {
            print(Level.OUTPUT, String.join(" ", hits));
        }
        String completed = text.substring(0, cut) + common + (hits.size() == 1 && cut == 0 ? " " : "");
        input.setText(completed);
        input.setCursorIndex(completed.length());
    }

    private final class Panel extends UiNode {
        @Override
        public void layout(Rect2f area) {
            float y = area.y() - (float) (1.0 - open) * HEIGHT;
            setBounds(new Rect2f(area.x(), y, area.width(), HEIGHT));
            input.layout(new Rect2f(area.x() + 12.0f, y + HEIGHT - 46.0f, area.width() - 24.0f, 38.0f));
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            Rect2f b = getBounds();
            OverlayPaint.fill(pipeline, b, ThemePalette.CANVAS_BG, 0.94f);
            List<Line> visible = lines();
            float y = b.bottom() - 54.0f - LINE;
            for (int i = visible.size() - 1; i >= 0 && y >= b.y(); i--, y -= LINE) {
                Line line = visible.get(i);
                HudPaint.text(pipeline, fonts, textures, elapsed,
                        line.text().replace("{", "{{").replace("[", "[["),
                        new Rect2f(b.x() + 16.0f, y, b.width() - 32.0f, LINE), 16.0f, line.level().color(), 1.0f);
            }
        }
    }
}
