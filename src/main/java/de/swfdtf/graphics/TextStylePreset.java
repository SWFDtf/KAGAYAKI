package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Textstil aus einem {@code textstyle <name>:}-Block ({@code #2671}): mehrere Schatten, Kontur in wählbarer Dicke,
 * innerer Schein und ein waagerechter Verlauf. Alles entsteht aus zusätzlichen Quads, ohne neuen Shader.
 *
 * @param shadows      Schatten, der erste liegt zuunterst
 * @param outlineWidth Kontur in Pixeln, 0 ohne
 * @param outlineColor Konturfarbe
 * @param glowWidth    Breite des inneren Scheins in Atlas-Pixeln, 0 ohne
 * @param glowColor    Farbe des Scheins
 * @param gradient     Farben links und rechts oder {@code null}
 */
public record TextStylePreset(List<Shadow> shadows, float outlineWidth, float[] outlineColor, int glowWidth,
        float[] glowColor, float[][] gradient) {

    /**
     * Ein Schatten.
     *
     * @param dx    Versatz x
     * @param dy    Versatz y
     * @param color Farbe
     */
    public record Shadow(float dx, float dy, float[] color) {
    }

    /**
     * Liest {@code textstyle.<name>.*}: {@code shadow = "2 2 #000000b0; 0 6 #0006"}, {@code outline = "3 #101020"},
     * {@code glow = "2 #ffd166"}, {@code gradient = "#ffffff #ffd166"}.
     *
     * @param config Konfiguration des Projekts
     * @param name   Stilname
     * @return Stil, leer wenn das Projekt ihn nicht definiert
     */
    public static Optional<TextStylePreset> fromConfig(Map<String, String> config, String name) {
        String prefix = "textstyle." + name + ".";
        if (config.keySet().stream().noneMatch(key -> key.startsWith(prefix))) {
            return Optional.empty();
        }
        List<Shadow> shadows = new ArrayList<>();
        for (String entry : config.getOrDefault(prefix + "shadow", "").split(";")) {
            String[] p = words(entry);
            if (p.length == 3) {
                shadows.add(new Shadow(number(p[0]), number(p[1]), SceneNode.parseHexRgba(p[2])));
            }
        }
        String[] outline = words(config.getOrDefault(prefix + "outline", ""));
        String[] glow = words(config.getOrDefault(prefix + "glow", ""));
        String[] gradient = words(config.getOrDefault(prefix + "gradient", ""));
        return Optional.of(new TextStylePreset(List.copyOf(shadows),
                outline.length == 2 ? Math.clamp(number(outline[0]), 0.0f, 8.0f) : 0.0f,
                outline.length == 2 ? SceneNode.parseHexRgba(outline[1]) : null,
                glow.length == 2 ? Math.clamp(Math.round(number(glow[0])), 0, 8) : 0,
                glow.length == 2 ? SceneNode.parseHexRgba(glow[1]) : null,
                gradient.length == 2
                        ? new float[][] {SceneNode.parseHexRgba(gradient[0]), SceneNode.parseHexRgba(gradient[1])}
                        : null));
    }

    private static String[] words(String value) {
        String trimmed = value.trim();
        return trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+");
    }

    private static float number(String value) {
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException e) {
            return 0.0f;
        }
    }
}
