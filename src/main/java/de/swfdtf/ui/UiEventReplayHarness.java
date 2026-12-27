package de.swfdtf.ui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Zeichnet Maus-, Tastatur-, Fokus- und Größen-Ereignisse mit Zeitstempel auf und spielt sie deterministisch ab
 * ({@code #1957}). Alle Ereignisse laufen über dieselbe Zustellung, die Zeit kommt aus dem Log und nicht aus der Uhr.
 */
public final class UiEventReplayHarness {

    /** Ereignisart. */
    public enum Type {
        /** Zeiger bewegt. */
        MOVE,
        /** Maustaste gedrückt. */
        DOWN,
        /** Maustaste losgelassen. */
        UP,
        /** Mausrad. */
        SCROLL,
        /** Taste. */
        KEY,
        /** Zeichen. */
        CHAR,
        /** Fokus weiter ({@code code = 0}) oder zurück ({@code code = 1}). */
        FOCUS,
        /** Fenstergröße geändert. */
        RESIZE
    }

    /**
     * Ein Ereignis.
     *
     * @param millis Zeit seit Aufnahmebeginn
     * @param type   Art
     * @param x      X, Breite oder Radweg
     * @param y      Y oder Höhe
     * @param code   Taste, Maustaste oder Zeichen
     * @param mods   Modifier
     */
    public record Event(long millis, Type type, float x, float y, int code, int mods) {
    }

    private static final Gson GSON = new Gson();

    private final ScreenManager screens;
    private final List<Event> log = new ArrayList<>();
    private long clock;

    /**
     * Erzeugt das Harness.
     *
     * @param screens Oberfläche
     */
    public UiEventReplayHarness(ScreenManager screens) {
        this.screens = screens;
    }

    /**
     * Stellt ein Ereignis zu und zeichnet es auf.
     *
     * @param millis Zeit seit Aufnahmebeginn, nicht fallend
     * @param type   Art
     * @param x      X
     * @param y      Y
     * @param code   Code
     * @param mods   Modifier
     */
    public void record(long millis, Type type, float x, float y, int code, int mods) {
        Event event = new Event(millis, type, x, y, code, mods);
        log.add(event);
        dispatch(event);
    }

    /**
     * Log als JSON.
     *
     * @return JSON-Liste
     */
    public String toJson() {
        return GSON.toJson(log);
    }

    /**
     * Spielt ein Log ab.
     *
     * @param json Ausgabe von {@link #toJson()}
     * @return Anzahl der Ereignisse
     */
    public int replay(String json) {
        List<Event> events = GSON.fromJson(json, new TypeToken<List<Event>>() { }.getType());
        events.forEach(this::dispatch);
        return events.size();
    }

    private void dispatch(Event e) {
        screens.update(Math.max(0L, e.millis() - clock) / 1000.0, null);
        clock = e.millis();
        switch (e.type()) {
            case MOVE -> screens.dispatchMouseMove(e.x(), e.y());
            case DOWN -> screens.dispatchMouseDown(e.x(), e.y(), e.code());
            case UP -> screens.dispatchMouseUp(e.x(), e.y(), e.code());
            case SCROLL -> screens.dispatchMouseScroll(e.x(), e.y(), e.code());
            case KEY -> screens.dispatchKeyPressed(e.code(), e.mods());
            case CHAR -> screens.dispatchCharTyped((char) e.code());
            case FOCUS -> {
                List<Screen> top = screens.getInputEligibleScreensTopDown();
                if (!top.isEmpty()) {
                    screens.cycleFocus(top.get(0), e.code() == 1);
                }
            }
            case RESIZE -> screens.setLogicalSize(e.x(), e.y());
        }
    }

    /**
     * Prüfsumme des sichtbaren Zustands: Screens, Widgetbaum, Lage, Zustände und Werte.
     *
     * @return SHA-256 als Hex-Text
     */
    public String stateHash() {
        StringBuilder state = new StringBuilder();
        for (Screen screen : screens.getVisibleScreensSorted()) {
            state.append(screen.getName()).append('{');
            describe(screen.getRoot(), state);
            state.append('}');
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(state.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void describe(UiNode node, StringBuilder out) {
        if (node == null) {
            return;
        }
        out.append(node.getClass().getName()).append(node.getBounds()).append(node.isVisible())
                .append(node.isEnabled()).append(node.isFocused()).append(node.isHovered());
        if (node instanceof Slider s) {
            out.append(Float.floatToIntBits(s.getValue()));
        } else if (node instanceof TextInput t) {
            out.append(t.getText());
        } else if (node instanceof TextButton b) {
            out.append(b.getText()).append(b.isSelected());
        } else if (node instanceof TextWidget w) {
            out.append(w.getText());
        } else if (node instanceof Viewport v) {
            out.append(Float.floatToIntBits(v.getScrollY()));
        }
        out.append('[');
        node.getChildren().forEach(child -> describe(child, out));
        out.append(']');
    }
}
