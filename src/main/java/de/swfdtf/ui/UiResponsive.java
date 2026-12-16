package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Responsive {@code @media}- und {@code @container}-Layout-Queries ({@code #1846}): schalten Flex-/Grid-Richtung,
 * Schriftgrößen, Sichtbarkeit und Maße von Widgets anhand von Viewport-Aspect oder Breite des Elterncontainers um.
 *
 * <p>In {@code .vjava} stehen die Regeln als Block innerhalb eines Widgets:</p>
 * <pre>
 * flexbox direction=row:
 *     &#64;media (orientation: portrait):
 *         direction column
 *     &#64;container (max-width: 700):
 *         font_size 18
 * </pre>
 *
 * <p>Bedingungen sind {@code (feature: wert)}-Gruppen, mit {@code and} verknüpft. Features: {@code orientation}
 * ({@code portrait}, {@code landscape}, {@code square}), {@code aspect}/{@code min-aspect}/{@code max-aspect}
 * (Breite durch Höhe, geschrieben {@code 9:16}, {@code 9/16} oder als Dezimalzahl) sowie {@code min-width},
 * {@code max-width}, {@code min-height}, {@code max-height} in logischen Pixeln. {@code @media} wertet den Viewport
 * aus, {@code @container} die Inhaltsfläche des Elternknotens. Überschreibbare Eigenschaften: {@code direction},
 * {@code wrap}, {@code gap} (Flexbox), {@code cols} (GridBox), {@code spacing} (VBox/HBox), {@code font_size}
 * (Text, Button), {@code visible}, {@code alpha}, {@code width}, {@code height} (Pixel oder {@code %} des
 * Elternknotens)
 * sowie {@code xalign}/{@code yalign} (Kinder von {@link Fixed} mit Ausrichtung). Greift keine Regel mehr, kehrt der
 * Knoten zu seinen ursprünglichen Werten zurück.</p>
 */
public final class UiResponsive {

    /** Maximale Anzahl Layout-Durchläufe, bis die Regeln stabil sind. */
    public static final int MAX_PASSES = 4;

    /** Eigenschaften, die Regeln überschreiben dürfen. */
    public static final Set<String> PROPERTIES = Set.of(
            "direction", "wrap", "gap", "cols", "spacing", "font_size", "visible", "alpha", "width", "height",
            "xalign", "yalign");

    private static final Pattern FEATURE = Pattern.compile("\\(\\s*([a-z-]+)\\s*:\\s*([^()]+?)\\s*\\)");
    private static final String SEPARATOR = "|";

    private UiResponsive() {
    }

    /** Art der Abfrage. */
    public enum Kind {
        /** Viewport-Abfrage. */
        MEDIA("@media"),
        /** Abfrage der Elterncontainer-Fläche. */
        CONTAINER("@container");

        private final String keyword;

        Kind(String keyword) {
            this.keyword = keyword;
        }

        /**
         * Liefert das {@code .vjava}-Schlüsselwort.
         *
         * @return {@code @media} oder {@code @container}
         */
        public String keyword() {
            return keyword;
        }
    }

    /**
     * Messgrößen, gegen die eine Bedingung geprüft wird.
     *
     * @param width  Breite in logischen Pixeln
     * @param height Höhe in logischen Pixeln
     */
    public record Size(float width, float height) {

        float aspect() {
            return height > 0.0f ? width / height : 0.0f;
        }
    }

    /**
     * Eine Abfrage samt Überschreibungen.
     *
     * @param kind       {@link Kind#MEDIA} oder {@link Kind#CONTAINER}
     * @param condition  Bedingung, z. B. {@code (orientation: portrait)}
     * @param properties Eigenschaft zu Wert
     */
    public record Rule(Kind kind, String condition, Map<String, String> properties) {

        /** Prüft Bedingung und Eigenschaften und kopiert die Zuordnung. */
        public Rule {
            Objects.requireNonNull(kind, "kind");
            condition = condition.strip();
            parseCondition(condition);
            properties = Map.copyOf(properties);
            for (String key : properties.keySet()) {
                if (!PROPERTIES.contains(key)) {
                    throw new IllegalArgumentException("Eigenschaft nicht responsiv: " + key);
                }
            }
        }

        /**
         * Erzeugt eine {@code @media}-Regel.
         *
         * @param condition  Bedingung
         * @param properties Überschreibungen
         * @return Regel
         */
        public static Rule media(String condition, Map<String, String> properties) {
            return new Rule(Kind.MEDIA, condition, properties);
        }

        /**
         * Erzeugt eine {@code @container}-Regel.
         *
         * @param condition  Bedingung
         * @param properties Überschreibungen
         * @return Regel
         */
        public static Rule container(String condition, Map<String, String> properties) {
            return new Rule(Kind.CONTAINER, condition, properties);
        }

        /**
         * Prüft die Bedingung.
         *
         * @param size Viewport bzw. Containerfläche, je nach {@link #kind()}
         * @return {@code true}, wenn alle Gruppen zutreffen
         */
        public boolean matches(Size size) {
            for (Feature feature : parseCondition(condition)) {
                if (!feature.test(size)) {
                    return false;
                }
            }
            return true;
        }
    }

    private record Feature(String name, String value) {

        boolean test(Size size) {
            float w = size.width();
            float h = size.height();
            return switch (name) {
                case "orientation" -> value.equals("portrait") ? h > w : value.equals("landscape") ? w > h : w == h;
                case "aspect" -> {
                    double target = parseRatio(value);
                    yield Math.abs(size.aspect() - target) <= target * 0.02;
                }
                case "min-aspect" -> size.aspect() >= parseRatio(value);
                case "max-aspect" -> size.aspect() <= parseRatio(value);
                case "min-width" -> w >= parseLength(value);
                case "max-width" -> w <= parseLength(value);
                case "min-height" -> h >= parseLength(value);
                default -> h <= parseLength(value);
            };
        }
    }

    private static List<Feature> parseCondition(String condition) {
        String[] groups = condition.split("(?i)\\)\\s+and\\s+\\(", -1);
        List<Feature> features = new ArrayList<>();
        for (int i = 0; i < groups.length; i++) {
            String group = (i > 0 ? "(" : "") + groups[i] + (i < groups.length - 1 ? ")" : "");
            Matcher m = FEATURE.matcher(group.strip());
            if (!m.matches()) {
                throw new IllegalArgumentException("Ungültige Bedingung: " + condition);
            }
            String name = m.group(1);
            String value = m.group(2).toLowerCase(Locale.ROOT);
            switch (name) {
                case "orientation" -> {
                    if (!Set.of("portrait", "landscape", "square").contains(value)) {
                        throw new IllegalArgumentException("orientation: portrait|landscape|square, nicht " + value);
                    }
                }
                case "aspect", "min-aspect", "max-aspect" -> parseRatio(value);
                case "min-width", "max-width", "min-height", "max-height" -> parseLength(value);
                default -> throw new IllegalArgumentException("Unbekanntes Merkmal '" + name + "' in " + condition);
            }
            features.add(new Feature(name, value));
        }
        return features;
    }

    private static double parseRatio(String value) {
        String[] parts = value.split("[:/]", -1);
        try {
            double ratio;
            if (parts.length == 2) {
                ratio = Double.parseDouble(parts[0].strip()) / Double.parseDouble(parts[1].strip());
            } else if (parts.length == 1) {
                ratio = Double.parseDouble(parts[0].strip());
            } else {
                throw new NumberFormatException(value);
            }
            if (!(ratio > 0.0) || Double.isInfinite(ratio)) {
                throw new NumberFormatException(value);
            }
            return ratio;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Ungültiges Seitenverhältnis: " + value, ex);
        }
    }

    private static double parseLength(String value) {
        String v = value.endsWith("px") ? value.substring(0, value.length() - 2).strip() : value;
        try {
            double length = Double.parseDouble(v);
            if (!(length >= 0.0) || Double.isInfinite(length)) {
                throw new NumberFormatException(value);
            }
            return length;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Ungültige Länge: " + value, ex);
        }
    }

    // ---- .vjava-Schlüsselkodierung -------------------------------------------------------------------------------

    /**
     * Kodiert eine Regel-Eigenschaft als Schlüssel der {@code ScreenItem}-Eigenschaften, z. B.
     * {@code @media (orientation: portrait)|direction}.
     *
     * @param kind      Art
     * @param condition Bedingung
     * @param property  Eigenschaft
     * @return Schlüssel
     */
    public static String encodeKey(Kind kind, String condition, String property) {
        return kind.keyword() + " " + condition.strip() + SEPARATOR + property;
    }

    /**
     * Liefert, ob der Schlüssel eine Regel kodiert.
     *
     * @param key Eigenschaftsschlüssel
     * @return {@code true} bei {@code @media}/{@code @container}
     */
    public static boolean isRuleKey(String key) {
        return key.startsWith("@media ") || key.startsWith("@container ");
    }

    /**
     * Entfernt alle Regel-Schlüssel aus einer Eigenschaftszuordnung.
     *
     * @param properties Widget-Eigenschaften
     * @return Zuordnung ohne Regeln
     */
    public static Map<String, String> plainProperties(Map<String, String> properties) {
        Map<String, String> plain = new LinkedHashMap<>(properties);
        plain.keySet().removeIf(UiResponsive::isRuleKey);
        return plain;
    }

    /**
     * Dekodiert die Regeln aus Widget-Eigenschaften.
     *
     * @param properties Widget-Eigenschaften
     * @return Regeln in Reihenfolge der Bedingungen
     * @throws IllegalArgumentException bei ungültiger Bedingung oder Eigenschaft
     */
    public static List<Rule> rulesOf(Map<String, String> properties) {
        Map<String, Map<String, String>> grouped = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : properties.entrySet()) {
            if (isRuleKey(e.getKey())) {
                int bar = e.getKey().lastIndexOf(SEPARATOR);
                if (bar < 0) {
                    throw new IllegalArgumentException("Regelschlüssel ohne Eigenschaft: " + e.getKey());
                }
                grouped.computeIfAbsent(e.getKey().substring(0, bar), k -> new LinkedHashMap<>())
                        .put(e.getKey().substring(bar + 1), e.getValue());
            }
        }
        List<Rule> rules = new ArrayList<>();
        for (Map.Entry<String, Map<String, String>> e : grouped.entrySet()) {
            Kind kind = e.getKey().startsWith(Kind.MEDIA.keyword()) ? Kind.MEDIA : Kind.CONTAINER;
            rules.add(new Rule(kind, e.getKey().substring(kind.keyword().length()), e.getValue()));
        }
        return rules;
    }

    /**
     * Prüft die Regeln eines Widgets ohne Aufbau (für den Linter).
     *
     * @param properties Widget-Eigenschaften
     * @return Fehlermeldungen; leer, wenn alles gültig ist
     */
    public static List<String> check(Map<String, String> properties) {
        try {
            rulesOf(properties);
            return List.of();
        } catch (IllegalArgumentException ex) {
            return List.of(ex.getMessage());
        }
    }

    // ---- Anwendung -------------------------------------------------------------------------------------------

    /** Zustand pro Knoten: Ausgangswerte und zuletzt geschriebene Werte. */
    static final class State {
        private final Map<String, String> baseline = new HashMap<>();
        private final Map<String, String> applied = new HashMap<>();
    }

    /**
     * Wertet die Regeln aller Knoten unterhalb von {@code root} aus und schreibt geänderte Eigenschaften.
     *
     * @param root           Wurzel
     * @param viewportWidth  Viewport-Breite
     * @param viewportHeight Viewport-Höhe
     * @return {@code true}, wenn sich mindestens eine Eigenschaft geändert hat (neues Layout nötig)
     */
    public static boolean apply(UiNode root, float viewportWidth, float viewportHeight) {
        return applyNode(root, new Size(viewportWidth, viewportHeight));
    }

    private static boolean applyNode(UiNode node, Size viewport) {
        boolean changed = false;
        List<Rule> rules = node.getResponsiveRules();
        if (!rules.isEmpty()) {
            changed = applyRules(node, rules, viewport);
        }
        for (UiNode child : List.copyOf(node.getChildren())) {
            changed |= applyNode(child, viewport);
        }
        return changed;
    }

    private static boolean applyRules(UiNode node, List<Rule> rules, Size viewport) {
        State state = node.responsiveState();
        Rect2f parentArea = node.getParent() != null ? node.getParent().getContentBounds() : null;
        Size container = parentArea != null ? new Size(parentArea.width(), parentArea.height()) : viewport;
        Map<String, String> desired = new LinkedHashMap<>();
        for (Rule rule : rules) {
            if (rule.matches(rule.kind() == Kind.MEDIA ? viewport : container)) {
                desired.putAll(rule.properties());
            }
        }
        Set<String> keys = new LinkedHashSet<>(desired.keySet());
        keys.addAll(state.applied.keySet());
        boolean changed = false;
        for (String key : keys) {
            String target = desired.get(key);
            if (target == null) {
                target = state.baseline.get(key);
                if (target == null) {
                    state.applied.remove(key);
                    continue;
                }
            } else if (!state.baseline.containsKey(key)) {
                String original = read(node, key);
                if (original == null) {
                    continue;
                }
                state.baseline.put(key, original);
            }
            String resolved = resolve(node, key, target, parentArea);
            if (!resolved.equals(state.applied.getOrDefault(key, state.baseline.get(key)))) {
                write(node, key, resolved);
                changed = true;
            }
            if (desired.containsKey(key)) {
                state.applied.put(key, resolved);
            } else {
                state.applied.remove(key);
            }
        }
        return changed;
    }

    private static String resolve(UiNode node, String key, String value, Rect2f parentArea) {
        String v = value.strip();
        if (v.endsWith("%") && (key.equals("width") || key.equals("height")) && parentArea != null) {
            double percent = Double.parseDouble(v.substring(0, v.length() - 1).strip());
            float base = key.equals("width") ? parentArea.width() : parentArea.height();
            return Float.toString((float) (base * percent / 100.0));
        }
        return v;
    }

    private static String enumName(String value) {
        return value.strip().toUpperCase(Locale.ROOT).replace('-', '_');
    }

    private static String read(UiNode node, String key) {
        return switch (key) {
            case "direction" -> node instanceof FlexBox f
                    ? f.getStyle().direction().name().toLowerCase(Locale.ROOT) : null;
            case "wrap" -> node instanceof FlexBox f ? f.getStyle().wrap().name().toLowerCase(Locale.ROOT) : null;
            case "gap" -> node instanceof FlexBox f ? Float.toString(f.getStyle().rowGap()) : null;
            case "cols" -> node instanceof GridBox g ? Integer.toString(g.getCols()) : null;
            case "spacing" -> node instanceof VBox v ? Float.toString(v.getSpacing())
                    : node instanceof HBox h ? Float.toString(h.getSpacing()) : null;
            case "font_size" -> node instanceof TextWidget t ? Float.toString(t.getFontSize())
                    : node instanceof TextButton b ? Float.toString(b.getFontSize()) : null;
            case "visible" -> Boolean.toString(node.isVisible());
            case "alpha" -> Float.toString(node.getAlpha());
            case "width" -> Float.toString(node.getPreferredWidth());
            case "height" -> Float.toString(node.getPreferredHeight());
            case "xalign", "yalign" -> {
                Fixed.AlignmentSpec spec = alignmentOf(node);
                yield spec == null ? null : Float.toString(key.equals("xalign") ? spec.xAlign() : spec.yAlign());
            }
            default -> null;
        };
    }

    private static Fixed.AlignmentSpec alignmentOf(UiNode node) {
        return node.getParent() instanceof Fixed fixed ? fixed.alignmentOf(node) : null;
    }

    private static void write(UiNode node, String key, String value) {
        switch (key) {
            case "direction" -> {
                if (node instanceof FlexBox f) {
                    f.getStyle().direction(FlexLayoutSolver.Direction.valueOf(enumName(value)));
                }
            }
            case "wrap" -> {
                if (node instanceof FlexBox f) {
                    f.getStyle().wrap(FlexLayoutSolver.Wrap.valueOf(enumName(value)));
                }
            }
            case "gap" -> {
                if (node instanceof FlexBox f) {
                    float gap = Float.parseFloat(value);
                    f.getStyle().gap(gap, gap);
                }
            }
            case "cols" -> {
                if (node instanceof GridBox g) {
                    g.setCols(Integer.parseInt(value));
                }
            }
            case "spacing" -> {
                if (node instanceof VBox v) {
                    v.setSpacing(Float.parseFloat(value));
                } else if (node instanceof HBox h) {
                    h.setSpacing(Float.parseFloat(value));
                }
            }
            case "font_size" -> {
                if (node instanceof TextWidget t) {
                    t.setFontSize(Float.parseFloat(value));
                } else if (node instanceof TextButton b) {
                    b.setFontSize(Float.parseFloat(value));
                }
            }
            case "visible" -> node.setVisible(Boolean.parseBoolean(value));
            case "alpha" -> node.setAlpha(Float.parseFloat(value));
            case "width" -> node.setPreferredWidth(Float.parseFloat(value));
            case "height" -> node.setPreferredHeight(Float.parseFloat(value));
            case "xalign", "yalign" -> {
                Fixed.AlignmentSpec spec = alignmentOf(node);
                if (spec != null) {
                    float a = Float.parseFloat(value);
                    boolean x = key.equals("xalign");
                    ((Fixed) node.getParent()).setChildAlignment(node, new Fixed.AlignmentSpec(
                            spec.xPos(), spec.yPos(), x ? a : spec.xAlign(), x ? spec.yAlign() : a,
                            spec.hasXPos(), spec.hasYPos(), x || spec.hasXAlign(), !x || spec.hasYAlign()));
                }
            }
            default -> {
            }
        }
    }
}
