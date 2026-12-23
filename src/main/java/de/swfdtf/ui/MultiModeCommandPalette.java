package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongSupplier;
import java.util.function.ToIntFunction;

/**
 * Tastatur-Palette mit den Modi {@code >} (Befehle), {@code @} (Symbole), {@code :} (Zeile) und {@code #}
 * (Asset-Tags) samt Frecency-Ranking ({@code #1247}).
 *
 * <p>{@code @name:n} springt zur {@code n}-ten Zeile <em>des gefundenen Symbols</em>: Die Definitionszeile
 * (z. B. {@code label shop:}) ist Zeile 1. {@code :n} allein springt zur Zeile {@code n} der aktuellen Datei.
 * Eingaben ohne Präfix gelten als Befehle. Treffer werden zuerst nach Trefferart (exakt, Präfix, Teilstring,
 * Teilfolge), innerhalb derselben Art nach Frecency und danach alphabetisch sortiert.</p>
 */
public final class MultiModeCommandPalette extends UiNode {

    /** Halbwertszeit der Frecency-Gewichtung in Millisekunden (3 Tage). */
    public static final long HALF_LIFE_MILLIS = 3L * 24 * 60 * 60 * 1000;

    /** Maximal angezeigte Treffer. */
    public static final int MAX_ROWS = 10;

    private static final float ROW_HEIGHT = 24.0f;

    /** Palettenmodus. */
    public enum Mode {
        /** Befehle. */
        COMMAND,
        /** Symbole und Labels. */
        SYMBOL,
        /** Zeilensprung. */
        LINE,
        /** Asset-Tags. */
        ASSET
    }

    /**
     * Ein wählbarer Eintrag.
     *
     * @param mode   Modus, in dem der Eintrag erscheint
     * @param name   Suchbegriff und Anzeige
     * @param file   Zieldatei oder {@code null}
     * @param line   1-basierte Zielzeile (nur mit Datei)
     * @param action Aktion für Befehle oder {@code null}
     */
    public record Entry(Mode mode, String name, Path file, int line, Runnable action) {

        /** Prüft Pflichtfelder. */
        public Entry {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(name, "name");
        }

        private String key() {
            return mode + ":" + name;
        }
    }

    /** Empfänger eines Sprungziels. */
    @FunctionalInterface
    public interface Navigator {

        /**
         * Springt zu einer Stelle.
         *
         * @param file Datei
         * @param line 1-basierte Zeile
         */
        void goTo(Path file, int line);
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final Map<String, double[]> usage = new HashMap<>();
    private final LongSupplier clock;
    private final Navigator navigator;
    private Path currentFile;
    private String query = "";
    private int selected;

    /**
     * Erzeugt eine geschlossene Palette.
     *
     * @param navigator Empfänger der Sprünge
     * @param clock     Zeitquelle in Millisekunden (für die Frecency)
     */
    public MultiModeCommandPalette(Navigator navigator, LongSupplier clock) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.clock = Objects.requireNonNull(clock, "clock");
        setFocusable(true);
        setVisible(false);
    }

    /**
     * Registriert oder ersetzt einen Eintrag (Schlüssel: Modus und Name).
     *
     * @param entry Eintrag
     */
    public void addEntry(Entry entry) {
        entries.put(entry.key(), entry);
    }

    /**
     * Übernimmt Labels, Charaktere, Screens und Transforms als {@code @}- sowie Assets als {@code #}-Einträge.
     *
     * @param index Projektindex
     */
    public void addSymbols(ProjectSymbolIndex index) {
        for (ProjectSymbolIndex.Occurrence def : index.definitions()) {
            Mode mode = def.kind() == ProjectSymbolIndex.Kind.ASSET ? Mode.ASSET : Mode.SYMBOL;
            addEntry(new Entry(mode, def.name(), def.file(), def.line(), null));
        }
    }

    /**
     * Setzt die Datei, auf die sich {@code :n} bezieht.
     *
     * @param file aktuelle Datei
     */
    public void setCurrentFile(Path file) {
        this.currentFile = file;
    }

    /**
     * Öffnet die Palette.
     *
     * @param initialQuery Vorbelegung, z. B. {@code ">"}
     */
    public void open(String initialQuery) {
        query = initialQuery != null ? initialQuery : "";
        selected = 0;
        setVisible(true);
        setFocused(true);
    }

    /** Schließt die Palette. */
    public void close() {
        setVisible(false);
        setFocused(false);
    }

    /**
     * Aktuelle Eingabe.
     *
     * @return Eingabetext
     */
    public String query() {
        return query;
    }

    /**
     * Modus der Eingabe.
     *
     * @return Modus laut Präfix
     */
    public Mode mode() {
        if (query.startsWith("@")) {
            return Mode.SYMBOL;
        }
        if (query.startsWith(":")) {
            return Mode.LINE;
        }
        return query.startsWith("#") ? Mode.ASSET : Mode.COMMAND;
    }

    private String term() {
        String body = query.startsWith(">") || query.startsWith("@") || query.startsWith("#")
                ? query.substring(1) : query;
        int colon = body.indexOf(':');
        if (mode() == Mode.SYMBOL && colon >= 0) {
            body = body.substring(0, colon);
        }
        return body.trim().toLowerCase(Locale.ROOT);
    }

    /** Zeilenangabe nach dem Doppelpunkt (bei {@code :n} und {@code @name:n}), sonst 0. */
    private int lineSuffix() {
        int colon = query.indexOf(':');
        if (colon < 0 || (mode() != Mode.LINE && mode() != Mode.SYMBOL)) {
            return 0;
        }
        String digits = query.substring(colon + 1).trim();
        return digits.matches("\\d{1,9}") ? Integer.parseInt(digits) : 0;
    }

    private ToIntFunction<Entry> priority = entry -> 0;

    /**
     * Setzt eine Rollen-Priorität ({@code #1333}): Höhere Werte stehen bei gleicher Trefferklasse weiter oben.
     *
     * @param value Priorität je Eintrag
     */
    public void setPriority(ToIntFunction<Entry> value) {
        this.priority = Objects.requireNonNull(value, "value");
    }

    /**
     * Treffer zur aktuellen Eingabe in Ranking-Reihenfolge.
     *
     * @return Einträge (im Zeilenmodus leer)
     */
    public List<Entry> results() {
        Mode mode = mode();
        if (mode == Mode.LINE) {
            return List.of();
        }
        String term = term();
        long now = clock.getAsLong();
        List<Entry> hits = new ArrayList<>();
        for (Entry entry : entries.values()) {
            if (entry.mode() == mode && matchClass(entry.name(), term) < 4) {
                hits.add(entry);
            }
        }
        hits.sort(Comparator.<Entry>comparingInt(e -> matchClass(e.name(), term))
                .thenComparingInt(e -> -priority.applyAsInt(e))
                .thenComparingDouble(e -> -frecency(e, now))
                .thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER));
        return hits;
    }

    private static int matchClass(String name, String term) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (term.isEmpty()) {
            return 0;
        }
        if (lower.equals(term)) {
            return 0;
        }
        if (lower.startsWith(term)) {
            return 1;
        }
        if (lower.contains(term)) {
            return 2;
        }
        int at = 0;
        for (int i = 0; i < lower.length() && at < term.length(); i++) {
            if (lower.charAt(i) == term.charAt(at)) {
                at++;
            }
        }
        return at == term.length() ? 3 : 4;
    }

    private double frecency(Entry entry, long now) {
        double[] state = usage.get(entry.key());
        return state == null ? 0.0 : state[0] * Math.pow(0.5, (now - state[1]) / HALF_LIFE_MILLIS);
    }

    /**
     * Führt die aktuelle Auswahl aus (wie Enter).
     *
     * @return {@code true}, wenn etwas ausgeführt oder angesprungen wurde
     */
    public boolean accept() {
        if (mode() == Mode.LINE) {
            int line = lineSuffix();
            if (line < 1 || currentFile == null) {
                return false;
            }
            close();
            navigator.goTo(currentFile, line);
            return true;
        }
        List<Entry> hits = results();
        if (selected >= hits.size()) {
            return false;
        }
        Entry entry = hits.get(selected);
        long now = clock.getAsLong();
        usage.put(entry.key(), new double[]{frecency(entry, now) + 1.0, now});
        close();
        if (entry.action() != null) {
            entry.action().run();
        }
        if (entry.file() != null) {
            int offset = lineSuffix();
            navigator.goTo(entry.file(), offset > 0 ? entry.line() + offset - 1 : entry.line());
        }
        return true;
    }

    @Override
    protected boolean onCharTyped(char ch) {
        if (Character.isISOControl(ch)) {
            return false;
        }
        query += ch;
        selected = 0;
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        switch (key) {
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> accept();
            case GLFW.GLFW_KEY_ESCAPE -> close();
            case GLFW.GLFW_KEY_UP -> selected = Math.max(0, selected - 1);
            case GLFW.GLFW_KEY_DOWN -> selected = Math.max(0, Math.min(results().size() - 1, selected + 1));
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (!query.isEmpty()) {
                    query = query.substring(0, query.length() - 1);
                    selected = 0;
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        float alpha = getAlpha();
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), ThemePalette.PANEL_SURFACE, alpha);
        CodeTextPainter.draw(pipeline, fontManager, textureManager, query, b.x() + 8.0f, b.y() + 4.0f,
                14.0f, ThemePalette.TEXT_PRIMARY, alpha);
        List<Entry> hits = results();
        int first = Math.max(0, selected - MAX_ROWS + 1);
        for (int i = first; i < Math.min(hits.size(), first + MAX_ROWS); i++) {
            float y = b.y() + ROW_HEIGHT * (i - first + 1);
            if (i == selected) {
                UiRenderSupport.drawRect(pipeline, b.x(), y, b.width(), ROW_HEIGHT, ThemePalette.ACCENT_IDLE,
                        alpha * 0.35f);
            }
            CodeTextPainter.draw(pipeline, fontManager, textureManager, hits.get(i).name(), b.x() + 8.0f,
                    y + 4.0f, 14.0f, ThemePalette.TEXT_PRIMARY, alpha);
        }
    }
}
