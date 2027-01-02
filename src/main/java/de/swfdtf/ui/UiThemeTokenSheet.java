package de.swfdtf.ui;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Design-Token- und Theme-System mit kaskadierenden Variablen und Live-Wechsel ({@code #1842}).
 *
 * <p>Themes entstehen in {@code .vjava} per {@code theme <name> [extends <parent>]:} oder per
 * {@link #defineTheme}. Widgets binden Eigenschaften mit {@code var(--token)} bzw. {@code var(--token, ersatz)};
 * eine Eigenschaft {@code --token} an einem Container überschreibt den Wert für dessen Teilbaum. Kaskade: lokale
 * Überschreibung, aktives Theme, dessen Eltern-Themes, Ersatzwert. {@link #activate} schreibt alle gebundenen
 * Styles sofort in die bestehenden Widgets (kein AST-Neubau), sodass bereits der nächste Frame sie zeigt. Nicht
 * auflösbare Token lassen die Eigenschaft unverändert. Nur aus dem UI-Thread verwenden.</p>
 *
 * <p>Live themebar: {@code background}, {@code border_color}, {@code color} (Text, Balken), {@code corner_radius},
 * {@code border_thickness}, {@code alpha}, {@code padding}, {@code xpadding}, {@code ypadding}, {@code spacing}
 * (VBox, HBox, GridBox), {@code size} (Text, Button), {@code width}/{@code xsize}, {@code height}/{@code ysize}.
 * {@code var()} an anderen Eigenschaften wird nicht gebunden.</p>
 */
public final class UiThemeTokenSheet {

    private static final Pattern VAR_PATTERN = Pattern.compile(
            "var\\(\\s*(--[A-Za-z0-9_-]+)\\s*(?:,\\s*([^()]*))?\\)");
    private static final int MAX_DEPTH = 16;
    private static final int MAX_RESOLUTIONS = 64;
    private static final int MAX_RESOLVED_LENGTH = 4096;
    private static final Set<String> THEMABLE = Set.of(
            "background", "border_color", "color", "corner_radius", "border_thickness", "alpha", "padding",
            "xpadding", "ypadding", "spacing", "size", "width", "xsize", "height", "ysize");

    private record Theme(String parent, Map<String, String> tokens) {
    }

    private final Map<String, Theme> themes = new TreeMap<>();
    private final Set<UiNode> roots = Collections.newSetFromMap(new WeakHashMap<>());
    private String activeTheme;

    /** Erzeugt ein leeres Token-Sheet. */
    public UiThemeTokenSheet() {
    }

    /**
     * Definiert oder ersetzt ein Theme. Das erste definierte Theme wird aktiv.
     *
     * @param name   Name
     * @param parent Eltern-Theme oder {@code null}
     * @param tokens Token ({@code --name}) zu Wert
     */
    public void defineTheme(String name, String parent, Map<String, String> tokens) {
        themes.put(name, new Theme(parent, Map.copyOf(tokens)));
        if (activeTheme == null) {
            activeTheme = name;
        }
        refresh();
    }

    /**
     * Lädt die aus {@code theme}-Blöcken erzeugten Einträge {@code theme.<name>.<--token|extends>}. Aktiv wird
     * {@code config: theme = "..."}, sonst {@code default}, sonst der alphabetisch erste Name.
     *
     * @param config zusammengeführte Projekt-Konfiguration
     */
    public void load(Map<String, String> config) {
        Map<String, Map<String, String>> parsed = new TreeMap<>();
        for (Map.Entry<String, String> entry : config.entrySet()) {
            String[] parts = entry.getKey().split("\\.", 3);
            if (parts.length == 3 && "theme".equals(parts[0])) {
                parsed.computeIfAbsent(parts[1], k -> new LinkedHashMap<>()).put(parts[2], entry.getValue());
            }
        }
        parsed.forEach((name, tokens) -> defineTheme(name, tokens.remove("extends"), tokens));
        if (!activate(config.getOrDefault("theme", "default")) && !themes.isEmpty()) {
            activate(themes.keySet().iterator().next());
        }
    }

    /**
     * Ändert ein Token des aktiven Themes (Live-Patch, {@code #1937}) und aktualisiert die Widget-Bäume.
     *
     * @param token Token ({@code --name})
     * @param value Wert
     */
    public void setToken(String token, String value) {
        Theme theme = activeTheme != null ? themes.get(activeTheme) : null;
        if (theme == null) {
            defineTheme("default", null, Map.of(token, value));
            return;
        }
        Map<String, String> tokens = new HashMap<>(theme.tokens());
        tokens.put(token, value);
        defineTheme(activeTheme, theme.parent(), tokens);
    }

    /**
     * Wechselt das aktive Theme und aktualisiert alle angemeldeten Widget-Bäume.
     *
     * @param name Theme-Name
     * @return {@code false}, wenn das Theme unbekannt ist
     */
    public boolean activate(String name) {
        if (!themes.containsKey(name)) {
            return false;
        }
        activeTheme = name;
        refresh();
        return true;
    }

    /**
     * Liefert das aktive Theme.
     *
     * @return Name oder {@code null}
     */
    public String getActiveTheme() {
        return activeTheme;
    }

    /**
     * Meldet einen Widget-Baum an (schwach referenziert) und wendet das aktive Theme an. Später hinzugefügte
     * Kinder werden beim nächsten Wechsel bzw. {@link #refresh()} erfasst.
     *
     * @param root Wurzel
     */
    public void attach(UiNode root) {
        roots.add(root);
        apply(root, Map.of());
    }

    /** Wendet das aktive Theme erneut auf alle angemeldeten Bäume an. */
    public void refresh() {
        for (UiNode root : roots) {
            apply(root, Map.of());
        }
    }

    /**
     * Löst einen Ausdruck mit {@code var(...)}-Verweisen gegen das aktive Theme auf.
     *
     * @param expression Ausdruck
     * @return Wert oder {@code null} bei unbekanntem Token oder Zyklus
     */
    public String resolve(String expression) {
        return resolve(expression, Map.of(), 0, new int[1]);
    }

    private String resolve(String expression, Map<String, String> local, int depth, int[] steps) {
        if (expression == null || depth > MAX_DEPTH || expression.length() > MAX_RESOLVED_LENGTH) {
            return null;
        }
        Matcher m = VAR_PATTERN.matcher(expression);
        // StringBuffer: TeaVM kennt appendReplacement/appendTail nicht mit StringBuilder.
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            if (++steps[0] > MAX_RESOLUTIONS) {
                return null;
            }
            String value = lookup(m.group(1), local);
            value = value != null ? resolve(value, local, depth + 1, steps) : null;
            if (value == null && m.group(2) != null) {
                value = m.group(2).trim();
            }
            if (value == null) {
                return null;
            }
            m.appendReplacement(out, Matcher.quoteReplacement(value));
            if (out.length() > MAX_RESOLVED_LENGTH) {
                return null;
            }
        }
        m.appendTail(out);
        return out.length() > MAX_RESOLVED_LENGTH ? null : out.toString();
    }

    private String lookup(String token, Map<String, String> local) {
        String value = local.get(token);
        String name = activeTheme;
        for (int i = 0; value == null && name != null && i < MAX_DEPTH; i++) {
            Theme theme = themes.get(name);
            if (theme == null) {
                return null;
            }
            value = theme.tokens().get(token);
            name = theme.parent();
        }
        return value;
    }

    private void apply(UiNode node, Map<String, String> inherited) {
        Map<String, String> style = node.getThemeStyle();
        Map<String, String> scope = inherited;
        for (Map.Entry<String, String> entry : style.entrySet()) {
            if (entry.getKey().startsWith("--")) {
                if (scope == inherited) {
                    scope = new HashMap<>(inherited);
                }
                scope.put(entry.getKey(), entry.getValue());
            }
        }
        for (Map.Entry<String, String> entry : style.entrySet()) {
            if (!entry.getKey().startsWith("--")) {
                String value = resolve(entry.getValue(), scope, 0, new int[1]);
                if (value != null) {
                    applyProperty(node, entry.getKey(), value.trim());
                }
            }
        }
        for (UiNode child : node.getChildren()) {
            apply(child, scope);
        }
    }

    private static void applyProperty(UiNode node, String property, String value) {
        switch (property) {
            case "background" -> node.setBackgroundColorHex(value);
            case "border_color" -> node.setBorderColorHex(value);
            case "color" -> {
                if (node instanceof TextWidget text) {
                    text.setColorHex(value);
                } else if (node instanceof Bar bar) {
                    bar.setFillColorHex(value);
                } else if (node instanceof VBar vbar) {
                    vbar.setFillColorHex(value);
                }
            }
            default -> applyNumber(node, property, value);
        }
    }

    private static void applyNumber(UiNode node, String property, String value) {
        float number;
        try {
            number = Float.parseFloat(value.endsWith("px") ? value.substring(0, value.length() - 2) : value);
        } catch (NumberFormatException ex) {
            return;
        }
        switch (property) {
            case "corner_radius" -> node.setCornerRadius(number);
            case "border_thickness" -> node.setBorderThickness(number);
            case "alpha" -> node.setAlpha(number);
            case "padding" -> node.setPadding(number);
            case "xpadding" -> node.setPadding(number, node.getPaddingTop(), number, node.getPaddingBottom());
            case "ypadding" -> node.setPadding(node.getPaddingLeft(), number, node.getPaddingRight(), number);
            case "width", "xsize" -> node.setPreferredWidth(number);
            case "height", "ysize" -> node.setPreferredHeight(number);
            case "spacing" -> {
                if (node instanceof VBox box) {
                    box.setSpacing(number);
                } else if (node instanceof HBox box) {
                    box.setSpacing(number);
                } else if (node instanceof GridBox box) {
                    box.setSpacing(number);
                }
            }
            case "size" -> {
                if (node instanceof TextWidget text) {
                    text.setFontSize(number);
                } else if (node instanceof TextButton button) {
                    button.setFontSize(number);
                }
            }
            default -> {
                // Nicht themebare Eigenschaft.
            }
        }
    }

    static Map<String, String> themedProperties(Map<String, String> properties) {
        Map<String, String> themed = new LinkedHashMap<>();
        properties.forEach((key, value) -> {
            if (key.startsWith("--") || THEMABLE.contains(key) && value.contains("var(--")) {
                themed.put(key, value);
            }
        });
        return themed;
    }

    static Map<String, String> plainProperties(Map<String, String> properties) {
        Map<String, String> plain = new LinkedHashMap<>(properties);
        plain.keySet().removeAll(themedProperties(properties).keySet());
        return plain;
    }
}
