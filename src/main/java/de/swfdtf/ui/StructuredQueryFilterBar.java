package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Suchleiste mit Syntax-Einfärbung und Autocomplete-Dropdown für {@link StructuredQuery} ({@code #1926}). Feldnamen
 * und Werte der Vorschläge stammen aus dem Schema; Pfeile wählen, Tab oder Enter übernehmen, Escape schließt.
 */
public final class StructuredQueryFilterBar extends UiNode {

    private static final float ROW = 24.0f;
    private static final float SIZE = 16.0f;
    private static final int MAX_SUGGESTIONS = 6;

    /** Bedeutung eines eingefärbten Abschnitts. */
    public enum SpanKind {
        /** Freies Wort. */
        TEXT,
        /** Feldname. */
        FIELD,
        /** Operator. */
        OPERATOR,
        /** Wert. */
        VALUE,
        /** Fehlerhaftes Token. */
        ERROR
    }

    /**
     * Eingefärbter Abschnitt.
     *
     * @param start Anfang
     * @param end   Ende (exklusiv)
     * @param kind  Bedeutung
     */
    public record Span(int start, int end, SpanKind kind) {
    }

    private final Map<String, List<String>> schema;
    private final StringBuilder text = new StringBuilder();
    private StructuredQuery query = StructuredQuery.parse("");
    private Consumer<StructuredQuery> onChange = q -> {
    };
    private int selected;
    private boolean dismissed;

    /**
     * Erzeugt die Leiste.
     *
     * @param schema Feldname zu bekannten Werten (Reihenfolge bestimmt die Vorschläge)
     */
    public StructuredQueryFilterBar(Map<String, List<String>> schema) {
        this.schema = schema;
        setFocusable(true);
        setPreferredSize(480.0f, 36.0f);
    }

    /**
     * Meldet Änderungen.
     *
     * @param listener Empfänger
     */
    public void setOnChange(Consumer<StructuredQuery> listener) {
        this.onChange = listener;
    }

    /**
     * Setzt den Text.
     *
     * @param value Abfrage
     */
    public void setText(String value) {
        text.setLength(0);
        text.append(value);
        changed();
    }

    /**
     * Aktueller Text.
     *
     * @return Text
     */
    public String getText() {
        return text.toString();
    }

    /**
     * Aktuelle Abfrage.
     *
     * @return geparst
     */
    public StructuredQuery query() {
        return query;
    }

    private void changed() {
        query = StructuredQuery.parse(text.toString());
        selected = 0;
        dismissed = false;
        onChange.accept(query);
    }

    /**
     * Farbabschnitte; nur das fehlerhafte Token ist {@link SpanKind#ERROR}.
     *
     * @return Abschnitte
     */
    public List<Span> spans() {
        List<Span> out = new ArrayList<>();
        for (StructuredQuery.Token t : query.tokens()) {
            if (!t.valid()) {
                out.add(new Span(t.start(), t.end(), SpanKind.ERROR));
            } else if (t.operatorStart() < 0) {
                out.add(new Span(t.start(), t.end(), SpanKind.TEXT));
            } else {
                int valueStart = t.operatorStart() + t.operator().length();
                out.add(new Span(t.start(), t.operatorStart(), SpanKind.FIELD));
                out.add(new Span(t.operatorStart(), valueStart, SpanKind.OPERATOR));
                out.add(new Span(valueStart, t.end(), SpanKind.VALUE));
            }
        }
        return out;
    }

    private int lastTokenStart() {
        return text.lastIndexOf(" ") + 1;
    }

    /**
     * Vorschläge für das letzte Token.
     *
     * @return vollständige Token-Texte
     */
    public List<String> suggestions() {
        if (dismissed) {
            return List.of();
        }
        String token = text.substring(lastTokenStart()).toLowerCase(Locale.ROOT);
        if (token.isEmpty()) {
            return List.of();
        }
        Set<String> out = new LinkedHashSet<>();
        int colon = token.indexOf(':');
        if (colon < 0) {
            for (String field : schema.keySet()) {
                if (field.toLowerCase(Locale.ROOT).startsWith(token)) {
                    out.add(field + ":");
                }
            }
        } else {
            for (Map.Entry<String, List<String>> e : schema.entrySet()) {
                if (e.getKey().equalsIgnoreCase(token.substring(0, colon))) {
                    for (String v : e.getValue()) {
                        String candidate = e.getKey() + ":" + v;
                        if (candidate.toLowerCase(Locale.ROOT).startsWith(token)
                                && !candidate.equalsIgnoreCase(token)) {
                            out.add(candidate);
                        }
                    }
                }
            }
        }
        return out.stream().limit(MAX_SUGGESTIONS).toList();
    }

    private void accept(String suggestion) {
        text.setLength(lastTokenStart());
        text.append(suggestion);
        if (!suggestion.endsWith(":")) {
            text.append(' ');
        }
        changed();
    }

    @Override
    protected boolean onCharTyped(char ch) {
        if (!isFocused() || Character.isISOControl(ch)) {
            return false;
        }
        text.append(ch);
        changed();
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isFocused()) {
            return false;
        }
        List<String> options = suggestions();
        if (key == GLFW.GLFW_KEY_BACKSPACE && !text.isEmpty()) {
            text.setLength(text.length() - 1);
            changed();
            return true;
        }
        if (options.isEmpty()) {
            return false;
        }
        switch (key) {
            case GLFW.GLFW_KEY_DOWN -> selected = (selected + 1) % options.size();
            case GLFW.GLFW_KEY_UP -> selected = (selected + options.size() - 1) % options.size();
            case GLFW.GLFW_KEY_TAB, GLFW.GLFW_KEY_ENTER -> accept(options.get(selected));
            case GLFW.GLFW_KEY_ESCAPE -> dismissed = true;
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        Rect2f b = getBounds();
        boolean inside = b.contains(lx, ly);
        List<String> options = suggestions();
        int row = (int) Math.floor((ly - b.y() - b.height()) / ROW);
        if (lx >= b.x() && lx < b.x() + b.width() && row >= 0 && row < options.size()) {
            accept(options.get(row));
            return true;
        }
        setFocused(inside);
        return inside;
    }

    @Override
    public boolean dispatchMouseDown(float lx, float ly, int button) {
        // Das Dropdown liegt außerhalb der eigenen Grenzen.
        return isVisible() && isEnabled() && onMouseDown(lx, ly, button);
    }

    private static String color(SpanKind kind) {
        return switch (kind) {
            case FIELD -> ThemePalette.ACCENT_HOVER;
            case OPERATOR -> ThemePalette.TEXT_MUTED;
            case VALUE -> ThemePalette.SUCCESS;
            case ERROR -> ThemePalette.ERROR;
            case TEXT -> ThemePalette.TEXT_PRIMARY;
        };
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        UiRenderSupport.drawRoundedRect(pipeline, b.x(), b.y(), b.width(), b.height(), 8.0f,
                ThemePalette.PANEL_SURFACE, 1.0f, isFocused() ? ThemePalette.ACCENT_IDLE : ThemePalette.BORDER,
                getAlpha());
        float origin = b.x() + 8.0f;
        for (Span s : spans()) {
            float x = origin + UiRenderSupport.measureText(text.substring(0, s.start()), SIZE, 1.0f, 0.0f).x();
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, text.substring(s.start(), s.end()),
                    new Rect2f(x, b.y() + 8.0f, b.width(), SIZE + 4.0f), SIZE, color(s.kind()), getAlpha());
        }
        List<String> options = isFocused() ? suggestions() : List.<String>of();
        for (int i = 0; i < options.size(); i++) {
            float y = b.y() + b.height() + i * ROW;
            UiRenderSupport.drawRect(pipeline, b.x(), y, b.width(), ROW,
                    i == selected ? ThemePalette.ELEVATED : ThemePalette.PANEL_SURFACE, getAlpha());
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, options.get(i),
                    new Rect2f(origin, y + 3.0f, b.width(), SIZE + 4.0f), SIZE, ThemePalette.TEXT_PRIMARY, getAlpha());
        }
    }
}
