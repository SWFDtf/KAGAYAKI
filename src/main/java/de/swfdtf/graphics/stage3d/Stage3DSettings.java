package de.swfdtf.graphics.stage3d;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Projektschalter der begehbaren 3D-Welt aus dem {@code config:}-Block ({@code world3d.*}).
 *
 * @param camera   {@code first} (Ich-Perspektive) oder {@code third}
 * @param mesh     Kollision genau am Dreiecksnetz statt an Kaesten
 * @param physics  Physik fuer {@code dynamic}-Objekte
 * @param together Story und Laufen gleichzeitig statt exklusiv
 * @param touch    {@code stick}, {@code tap} oder {@code both}
 * @param speed    Laufgeschwindigkeit in m/s
 * @param distance Abstand der Third-Person-Kamera in m
 * @param mouseLock Maus beim Laufen fangen und Fadenkreuz zeigen
 */
public record Stage3DSettings(String camera, boolean mesh, boolean physics, boolean together, String touch,
                              float speed, float distance, boolean mouseLock) {

    /** Praefix der Schluessel. */
    public static final String PREFIX = "world3d.";

    private static final Set<String> KEYS =
            Set.of("camera", "collision", "physics", "flow", "touch", "speed", "distance", "mouselock");

    /**
     * Werte ohne Angaben im Projekt.
     *
     * @return Ich-Perspektive, Kaesten, keine Physik, exklusiv, Stick und Antippen, 3 m/s, 3,5 m, Maus gefangen
     */
    public static Stage3DSettings defaults() {
        return new Stage3DSettings("first", false, false, false, "both", 3f, 3.5f, true);
    }

    /**
     * Liest die Schalter; andere Schluessel werden uebergangen.
     *
     * @param config {@code config:}-Eintraege des Projekts
     * @return Schalter
     * @throws IllegalArgumentException bei unbekanntem {@code world3d.}-Schluessel oder ungueltigem Wert
     */
    public static Stage3DSettings from(Map<String, String> config) {
        for (String key : config.keySet()) {
            if (key.startsWith(PREFIX) && !KEYS.contains(key.substring(PREFIX.length()))) {
                throw new IllegalArgumentException("Unknown setting '" + key + "'");
            }
        }
        Stage3DSettings d = defaults();
        return new Stage3DSettings(
                choice(config, "camera", d.camera(), "first", "third"),
                "mesh".equals(choice(config, "collision", "boxes", "boxes", "mesh")),
                truth(choice(config, "physics", "off", "on", "off", "true", "false")),
                "together".equals(choice(config, "flow", "exclusive", "exclusive", "together")),
                choice(config, "touch", d.touch(), "stick", "tap", "both"),
                positive(config, "speed", d.speed()),
                positive(config, "distance", d.distance()),
                truth(choice(config, "mouselock", "on", "on", "off", "true", "false")));
    }

    private static boolean truth(String value) {
        return "on".equals(value) || "true".equals(value);
    }

    private static String choice(Map<String, String> config, String key, String fallback, String... allowed) {
        String value = config.get(PREFIX + key);
        if (value == null) {
            return fallback;
        }
        String word = value.trim().toLowerCase(Locale.ROOT);
        for (String option : allowed) {
            if (option.equals(word)) {
                return word;
            }
        }
        throw new IllegalArgumentException("Setting '" + PREFIX + key + "' expects " + String.join("|", allowed)
                + ", got '" + value + "'");
    }

    private static float positive(Map<String, String> config, String key, float fallback) {
        String value = config.get(PREFIX + key);
        if (value == null) {
            return fallback;
        }
        try {
            float number = Float.parseFloat(value.trim());
            if (number > 0 && number <= 100) {
                return number;
            }
        } catch (NumberFormatException ignored) {
            // Meldung unten
        }
        throw new IllegalArgumentException("Setting '" + PREFIX + key + "' expects a number in (0, 100], got '"
                + value + "'");
    }
}
