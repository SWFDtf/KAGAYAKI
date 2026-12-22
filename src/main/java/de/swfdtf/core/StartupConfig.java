package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Konfiguration des Startbildschirms ({@code #5621d}), im Standalone-Betrieb aus dem {@code startup:}-Block der
 * {@code main.vjava} gelesen.
 *
 * <pre>
 * startup:
 *     title = "Schneewittchen"
 *     subtitle = "Ein Märchen"
 *     logo = "assets/logo.png"
 *     background = "#101820"
 *     min_duration = 2.0
 *     progress_bar = true
 *     skip_key = space
 * </pre>
 *
 * <p>Die Einträge erreichen die Engine als {@code startup.<schlüssel>}-Konfigurationswerte (wie beim
 * {@code theme}-Block). Unbekannte Schlüssel und ungültige Werte führen zu einer
 * {@link IllegalArgumentException}.</p>
 *
 * @param enabled            {@code false} unterdrückt den Startbildschirm vollständig
 * @param title              Titel (nie {@code null})
 * @param subtitle           Untertitel (leer = keiner)
 * @param logo               Logo-Pfad relativ zum Projekt (leer = kein Logo)
 * @param background         Hintergrund: Farbe {@code #rrggbb} bzw. {@code #rrggbbaa} oder Bildpfad
 * @param minDurationSeconds Mindestdauer in Sekunden (≥ 0), gemessen ab Fenstererzeugung
 * @param progressBar        Ladebalken sichtbar
 * @param skipKey            Taste zum Überspringen der Mindestdauer ({@code space}, {@code enter}, {@code escape},
 *                           {@code any}, {@code none})
 * @param reducedMotion      Reduced-Motion-Auswahl
 */
public record StartupConfig(
        boolean enabled,
        String title,
        String subtitle,
        String logo,
        String background,
        double minDurationSeconds,
        boolean progressBar,
        String skipKey,
        ReducedMotion reducedMotion
) {

    /** Standard-Hintergrundfarbe (dunkles Anthrazit). */
    public static final String DEFAULT_BACKGROUND = "#0d0e15";

    /** Standard-Mindestdauer in Sekunden. */
    public static final double DEFAULT_MIN_DURATION_SECONDS = 1.5;

    /** Obergrenze der Mindestdauer in Sekunden. */
    public static final double MAX_MIN_DURATION_SECONDS = 30.0;

    /** Pseudo-Tastencode: jede Taste überspringt. */
    public static final int ANY_KEY = -1;

    /** Pseudo-Tastencode: keine Überspringen-Taste. */
    public static final int NO_KEY = -2;

    /** Präfix der Konfigurationsschlüssel im {@code config}-Namensraum. */
    public static final String KEY_PREFIX = "startup.";

    private static final Set<String> SKIP_KEYS = Set.of("space", "enter", "escape", "any", "none");
    private static final Pattern HEX_COLOR = Pattern.compile("#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})");

    /** Auswahl für Bewegungsreduktion. */
    public enum ReducedMotion {
        /** Systemeinstellung bzw. Property {@code kagayaki.reducedMotion} / Umgebungsvariable entscheidet. */
        AUTO,
        /** Immer nur Cross-Fade. */
        ON,
        /** Immer volle Bewegung. */
        OFF
    }

    /** Validiert und normalisiert die Felder. */
    public StartupConfig {
        title = title == null ? "" : title;
        subtitle = subtitle == null ? "" : subtitle;
        logo = logo == null ? "" : logo.trim();
        background = background == null || background.isBlank() ? DEFAULT_BACKGROUND : background.trim();
        if (!Double.isFinite(minDurationSeconds) || minDurationSeconds < 0.0
                || minDurationSeconds > MAX_MIN_DURATION_SECONDS) {
            throw new IllegalArgumentException("startup.min_duration must be in [0, "
                    + MAX_MIN_DURATION_SECONDS + "], got " + minDurationSeconds);
        }
        skipKey = skipKey == null ? "space" : skipKey.trim().toLowerCase(Locale.ROOT);
        if (!SKIP_KEYS.contains(skipKey)) {
            throw new IllegalArgumentException("startup.skip_key must be one of " + SKIP_KEYS + ", got " + skipKey);
        }
        Objects.requireNonNull(reducedMotion, "reducedMotion must not be null");
    }

    /**
     * Liefert die Standardkonfiguration.
     *
     * @param title    Titel
     * @param subtitle Untertitel (leer = keiner)
     * @return Standardwerte mit {@link #DEFAULT_MIN_DURATION_SECONDS}
     */
    public static StartupConfig defaults(String title, String subtitle) {
        return new StartupConfig(true, title, subtitle, "", DEFAULT_BACKGROUND, DEFAULT_MIN_DURATION_SECONDS,
                true, "space", ReducedMotion.AUTO);
    }

    /**
     * Überlagert {@code base} mit den {@code startup.*}-Einträgen aus {@code configValues}.
     *
     * @param base         Ausgangswerte (Standard bzw. Projekttitel)
     * @param configValues zusammengeführte {@code config}-Werte eines Skripts (andere Schlüssel werden ignoriert)
     * @return überlagerte Konfiguration; {@code base}, wenn kein {@code startup.*}-Eintrag vorkommt
     * @throws IllegalArgumentException bei unbekannten Schlüsseln oder ungültigen Werten
     */
    public static StartupConfig fromConfigValues(StartupConfig base, Map<String, String> configValues) {
        Objects.requireNonNull(base, "base must not be null");
        Objects.requireNonNull(configValues, "configValues must not be null");
        StartupConfig result = base;
        for (Map.Entry<String, String> entry : configValues.entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith(KEY_PREFIX)) {
                continue;
            }
            String value = entry.getValue() == null ? "" : entry.getValue().trim();
            result = switch (key.substring(KEY_PREFIX.length())) {
                case "enabled" -> new StartupConfig(parseBoolean(key, value), result.title, result.subtitle,
                        result.logo, result.background, result.minDurationSeconds, result.progressBar,
                        result.skipKey, result.reducedMotion);
                case "title" -> new StartupConfig(result.enabled, value, result.subtitle, result.logo,
                        result.background, result.minDurationSeconds, result.progressBar, result.skipKey,
                        result.reducedMotion);
                case "subtitle" -> new StartupConfig(result.enabled, result.title, value, result.logo,
                        result.background, result.minDurationSeconds, result.progressBar, result.skipKey,
                        result.reducedMotion);
                case "logo" -> new StartupConfig(result.enabled, result.title, result.subtitle, value,
                        result.background, result.minDurationSeconds, result.progressBar, result.skipKey,
                        result.reducedMotion);
                case "background" -> new StartupConfig(result.enabled, result.title, result.subtitle, result.logo,
                        value, result.minDurationSeconds, result.progressBar, result.skipKey,
                        result.reducedMotion);
                case "min_duration" -> new StartupConfig(result.enabled, result.title, result.subtitle,
                        result.logo, result.background, parseSeconds(key, value), result.progressBar,
                        result.skipKey, result.reducedMotion);
                case "progress_bar" -> new StartupConfig(result.enabled, result.title, result.subtitle,
                        result.logo, result.background, result.minDurationSeconds, parseBoolean(key, value),
                        result.skipKey, result.reducedMotion);
                case "skip_key" -> new StartupConfig(result.enabled, result.title, result.subtitle, result.logo,
                        result.background, result.minDurationSeconds, result.progressBar, value,
                        result.reducedMotion);
                case "reduced_motion" -> new StartupConfig(result.enabled, result.title, result.subtitle,
                        result.logo, result.background, result.minDurationSeconds, result.progressBar,
                        result.skipKey, parseReducedMotion(key, value));
                default -> throw new IllegalArgumentException("Unknown startup key: " + key);
            };
        }
        return result;
    }

    /**
     * Liefert, ob {@link #background()} eine Farbe (und kein Bildpfad) ist.
     *
     * @return {@code true} bei {@code #rrggbb} bzw. {@code #rrggbbaa}
     */
    public boolean backgroundIsColor() {
        return HEX_COLOR.matcher(background).matches();
    }

    /**
     * Liefert den GLFW-Tastencode der Überspringen-Taste.
     *
     * @return GLFW-Code, {@link #ANY_KEY} oder {@link #NO_KEY}
     */
    public int skipKeyCode() {
        return switch (skipKey) {
            case "space" -> GLFW.GLFW_KEY_SPACE;
            case "enter" -> GLFW.GLFW_KEY_ENTER;
            case "escape" -> GLFW.GLFW_KEY_ESCAPE;
            case "any" -> ANY_KEY;
            default -> NO_KEY;
        };
    }

    private static boolean parseBoolean(String key, String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "true", "on", "yes" -> true;
            case "false", "off", "no" -> false;
            default -> throw new IllegalArgumentException(key + " must be true or false, got '" + value + "'");
        };
    }

    private static double parseSeconds(String key, String value) {
        String number = value.endsWith("s") ? value.substring(0, value.length() - 1).trim() : value;
        try {
            return Double.parseDouble(number);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(key + " must be a number of seconds, got '" + value + "'", ex);
        }
    }

    private static ReducedMotion parseReducedMotion(String key, String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "auto" -> ReducedMotion.AUTO;
            case "on", "true" -> ReducedMotion.ON;
            case "off", "false" -> ReducedMotion.OFF;
            default -> throw new IllegalArgumentException(key + " must be auto, on or off, got '" + value + "'");
        };
    }
}
