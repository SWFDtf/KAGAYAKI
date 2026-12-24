package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * WCAG-2.2-Kontrastprüfung der {@code theme}-Blöcke ({@code #1905}). Token mit {@code text}, {@code foreground},
 * {@code fg} oder {@code title} im Namen gelten als Vordergrund, solche mit {@code bg}, {@code background},
 * {@code surface} oder {@code panel} als Hintergrund; geprüft wird je Theme jedes Paar mit deckenden
 * {@code #rrggbb}-Werten, Vererbung und {@code var()} aufgelöst.
 */
public final class ThemeContrastChecker {

    /** Mindestkontrast für Fließtext. */
    public static final double MINIMUM_RATIO = 4.5;
    private static final Pattern FOREGROUND = Pattern.compile("(^|-)(text|foreground|fg|title)(-|$)");
    private static final Pattern BACKGROUND = Pattern.compile("(^|-)(bg|background|surface|panel)(-|$)");
    private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{6}");

    /**
     * Unterschrittenes Paar.
     *
     * @param theme      Theme
     * @param foreground Vordergrund-Token
     * @param background Hintergrund-Token
     * @param ratio      Kontrastverhältnis
     */
    public record Violation(String theme, String foreground, String background, double ratio) {
        /**
         * Meldungstext mit ungerundet abgeschnittenem Wert.
         *
         * @return Text
         */
        public String message() {
            return String.format(Locale.ROOT, "Theme '%s': %s on %s has contrast %.3f:1, below %.1f:1 (WCAG 2.2)",
                    theme, foreground, background, Math.floor(ratio * 1000.0) / 1000.0, MINIMUM_RATIO);
        }
    }

    private ThemeContrastChecker() {
    }

    /**
     * Prüft alle Themes der Konfiguration.
     *
     * @param config zusammengeführte Projekt-Konfiguration
     * @return Verstöße
     */
    public static List<Violation> check(Map<String, String> config) {
        Map<String, Set<String>> own = new TreeMap<>();
        Map<String, String> parents = new TreeMap<>();
        for (Map.Entry<String, String> entry : config.entrySet()) {
            String[] parts = entry.getKey().split("\\.", 3);
            if (parts.length == 3 && "theme".equals(parts[0])) {
                Set<String> tokens = own.computeIfAbsent(parts[1], k -> new LinkedHashSet<>());
                if ("extends".equals(parts[2])) {
                    parents.put(parts[1], entry.getValue());
                } else {
                    tokens.add(parts[2]);
                }
            }
        }
        UiThemeTokenSheet sheet = new UiThemeTokenSheet();
        sheet.load(config);
        List<Violation> out = new ArrayList<>();
        for (String theme : own.keySet()) {
            sheet.activate(theme);
            Set<String> tokens = new LinkedHashSet<>();
            String name = theme;
            for (int depth = 0; name != null && depth < 16; depth++) {
                tokens.addAll(own.getOrDefault(name, Set.of()));
                name = parents.get(name);
            }
            for (String fg : tokens) {
                for (String bg : tokens) {
                    if (!FOREGROUND.matcher(fg).find() || !BACKGROUND.matcher(bg).find()
                            || BACKGROUND.matcher(fg).find()) {
                        continue;
                    }
                    String front = sheet.resolve("var(" + fg + ")");
                    String back = sheet.resolve("var(" + bg + ")");
                    if (front != null && back != null && HEX.matcher(front).matches() && HEX.matcher(back).matches()) {
                        double ratio = ratio(front, back);
                        if (ratio < MINIMUM_RATIO) {
                            out.add(new Violation(theme, fg, bg, ratio));
                        }
                    }
                }
            }
        }
        return out;
    }

    /**
     * WCAG-Kontrastverhältnis zweier Farben.
     *
     * @param first  {@code #rrggbb}
     * @param second {@code #rrggbb}
     * @return Verhältnis {@code [1, 21]}
     */
    public static double ratio(String first, String second) {
        double a = luminance(first);
        double b = luminance(second);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double luminance(String hex) {
        return 0.2126 * channel(hex, 1) + 0.7152 * channel(hex, 3) + 0.0722 * channel(hex, 5);
    }

    private static double channel(String hex, int at) {
        double v = Integer.parseInt(hex, at, at + 2, 16) / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
