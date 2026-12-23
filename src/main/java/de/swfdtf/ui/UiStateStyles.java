package de.swfdtf.ui;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Pseudo-Klassen-Styles eines Widgets ({@code #1861}). In {@code .vjava}:
 * <pre>
 * textbutton "Start":
 *     :hover:
 *         background "#202840"
 *     :focus-visible:
 *         border_color "#58a6ff"
 *         border_thickness 2
 * </pre>
 * Treffen mehrere Zustände zu, gewinnt der später in {@link Pseudo} genannte.
 */
public final class UiStateStyles {

    /** Hintergrundfarbe. */
    public static final String BACKGROUND = "background";
    /** Rahmenfarbe. */
    public static final String BORDER_COLOR = "border_color";
    /** Rahmenstärke in Pixeln. */
    public static final String BORDER_THICKNESS = "border_thickness";
    /** Textfarbe (Buttons). */
    public static final String COLOR = "color";

    private static final Set<String> PROPERTIES = Set.of(BACKGROUND, BORDER_COLOR, BORDER_THICKNESS, COLOR);

    /** Unterstützte Pseudo-Klassen in aufsteigender Priorität. */
    public enum Pseudo {
        /** Zeiger über dem Widget. */
        HOVER(":hover"),
        /** Widget hat den Fokus. */
        FOCUS(":focus"),
        /** Fokus per Tastatur oder Gamepad. */
        FOCUS_VISIBLE(":focus-visible"),
        /** Checkbox oder Schalter ist an. */
        CHECKED(":checked"),
        /** Als ungültig markiert. */
        INVALID(":invalid");

        private final String keyword;

        Pseudo(String keyword) {
            this.keyword = keyword;
        }

        /**
         * Prüft, ob der Zustand auf den Knoten zutrifft.
         *
         * @param node Knoten
         * @return {@code true}, wenn aktiv
         */
        public boolean matches(UiNode node) {
            return switch (this) {
                case HOVER -> node.isHovered();
                case FOCUS -> node.isFocused();
                case FOCUS_VISIBLE -> node.isFocused() && InputModality.keyboardNavigation();
                case CHECKED -> node instanceof Checkbox box && box.isChecked()
                        || node instanceof ToggleSwitch toggle && toggle.isToggled();
                case INVALID -> node.isInvalid();
            };
        }
    }

    private final Map<Pseudo, Map<String, String>> styles;

    private UiStateStyles(Map<Pseudo, Map<String, String>> styles) {
        this.styles = styles;
    }

    /**
     * Liest die Zustandsblöcke aus Widget-Eigenschaften (Schlüssel {@code :zustand|eigenschaft}).
     *
     * @param properties Widget-Eigenschaften
     * @return Styles oder {@code null}, wenn keine vorhanden sind
     * @throws IllegalArgumentException bei unbekanntem Zustand oder unbekannter Eigenschaft
     */
    public static UiStateStyles of(Map<String, String> properties) {
        Map<Pseudo, Map<String, String>> found = new EnumMap<>(Pseudo.class);
        for (Map.Entry<String, String> e : properties.entrySet()) {
            if (!isStateKey(e.getKey())) {
                continue;
            }
            int bar = e.getKey().indexOf('|');
            String keyword = e.getKey().substring(0, bar);
            String property = e.getKey().substring(bar + 1);
            Pseudo pseudo = null;
            for (Pseudo p : Pseudo.values()) {
                if (p.keyword.equals(keyword)) {
                    pseudo = p;
                }
            }
            if (pseudo == null || !PROPERTIES.contains(property)) {
                throw new IllegalArgumentException("Unbekannter Zustands-Style: " + e.getKey());
            }
            if (property.equals(BORDER_THICKNESS)) {
                // Fehler beim Aufbau statt beim Zeichnen.
                Float.parseFloat(e.getValue());
            }
            found.computeIfAbsent(pseudo, k -> new LinkedHashMap<>()).put(property, e.getValue());
        }
        return found.isEmpty() ? null : new UiStateStyles(found);
    }

    /**
     * Entfernt alle Zustands-Schlüssel.
     *
     * @param properties Widget-Eigenschaften
     * @return Zuordnung ohne Zustandsblöcke
     */
    public static Map<String, String> plainProperties(Map<String, String> properties) {
        Map<String, String> plain = new LinkedHashMap<>(properties);
        plain.keySet().removeIf(UiStateStyles::isStateKey);
        return plain;
    }

    private static boolean isStateKey(String key) {
        return key.startsWith(":") && key.indexOf('|') > 0;
    }

    /**
     * Liefert den wirksamen Wert.
     *
     * @param node     Knoten
     * @param property Eigenschaft
     * @param base     Grundwert
     * @return Wert des höchstpriorisierten aktiven Zustands oder {@code base}
     */
    public String resolve(UiNode node, String property, String base) {
        String value = base;
        for (Map.Entry<Pseudo, Map<String, String>> e : styles.entrySet()) {
            String override = e.getValue().get(property);
            if (override != null && e.getKey().matches(node)) {
                value = override;
            }
        }
        return value;
    }
}
