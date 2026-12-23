package de.swfdtf.ui;

import de.swfdtf.audio.AudioDecoder;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Berechnet virtuelle Inline-Hinweise für Bildmaße, Audiodauern und abgeleitete Variablentypen ({@code #1257}).
 * Die Hinweise sind reine Anzeigedaten; der Textpuffer wird nie verändert.
 */
public final class EditorInlayHints {

    /**
     * Ein Hinweis.
     *
     * @param line   Zeile ab {@code 0}
     * @param column Spalte hinter dem Token
     * @param label  Anzeigetext
     */
    public record Hint(int line, int column, String label) {
    }

    /** Liefert Eigenschaften von Asset-Dateien. */
    public interface AssetProbe {
        /**
         * Liefert die Bildmaße.
         *
         * @param path Pfad wie im Skript
         * @return {@code {breite, höhe}} oder leer
         */
        Optional<int[]> dimensions(String path);

        /**
         * Liefert die Audiodauer.
         *
         * @param path Pfad wie im Skript
         * @return Sekunden oder leer
         */
        Optional<Double> duration(String path);

        /**
         * Liest Asset-Dateien unterhalb der Wurzel; Ergebnisse werden gemerkt.
         *
         * @param root Projektverzeichnis
         * @return Probe
         */
        static AssetProbe files(Path root) {
            return new AssetProbe() {
                private final Map<String, Optional<int[]>> sizes = new HashMap<>();
                private final Map<String, Optional<Double>> durations = new HashMap<>();

                @Override
                public Optional<int[]> dimensions(String path) {
                    return sizes.computeIfAbsent(path, p -> {
                        Path file = root.resolve(p);
                        if (!Files.isRegularFile(file)) {
                            return Optional.empty();
                        }
                        try (MemoryStack stack = MemoryStack.stackPush()) {
                            IntBuffer w = stack.mallocInt(1);
                            IntBuffer h = stack.mallocInt(1);
                            IntBuffer comp = stack.mallocInt(1);
                            return STBImage.stbi_info(file.toString(), w, h, comp)
                                    ? Optional.of(new int[] {w.get(0), h.get(0)}) : Optional.empty();
                        }
                    });
                }

                @Override
                public Optional<Double> duration(String path) {
                    return durations.computeIfAbsent(path, p -> {
                        try {
                            return Optional.of(AudioDecoder.decode(root.resolve(p)).durationSeconds());
                        } catch (IOException | RuntimeException e) {
                            return Optional.empty();
                        }
                    });
                }
            };
        }
    }

    private static final Pattern ASSET = Pattern.compile("\"([^\"]+\\.(png|jpe?g|ogg|wav))\"",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern VARIABLE = Pattern.compile(
            "^\\s*(?:(?:define|default|mutable)\\s+(\\$?\\w+)|(\\$\\s*\\w+))\\s*=\\s*"
                    + "(-?\\d+\\.\\d+|-?\\d+|\"[^\"]*\"|true|false|True|False)\\s*$");

    private EditorInlayHints() {
    }

    /**
     * Berechnet die Hinweise eines Skripts.
     *
     * @param text  Quelltext
     * @param probe Asset-Zugriff
     * @return Hinweise in Dokumentreihenfolge
     */
    public static List<Hint> compute(String text, AssetProbe probe) {
        List<Hint> hints = new ArrayList<>();
        List<String> lines = text.lines().toList();
        for (int i = 0; i < lines.size(); i++) {
            String code = ScriptOutline.stripComment(lines.get(i));
            Matcher v = VARIABLE.matcher(code);
            if (v.matches()) {
                int group = v.group(1) != null ? 1 : 2;
                String name = v.group(group).replace("$", "").strip();
                hints.add(new Hint(i, v.end(group), "$" + name + ": " + type(v.group(3))));
            }
            Matcher a = ASSET.matcher(code);
            while (a.find()) {
                String ext = a.group(2).toLowerCase(Locale.ROOT);
                int line = i;
                int end = a.end();
                if (ext.equals("ogg") || ext.equals("wav")) {
                    probe.duration(a.group(1)).ifPresent(s -> hints.add(
                            new Hint(line, end, String.format(Locale.ROOT, "[%.1fs]", s))));
                } else {
                    probe.dimensions(a.group(1)).ifPresent(d -> hints.add(
                            new Hint(line, end, "[" + d[0] + "x" + d[1] + "]")));
                }
            }
        }
        return hints;
    }

    private static String type(String literal) {
        if (literal.startsWith("\"")) {
            return "str";
        }
        if (literal.equalsIgnoreCase("true") || literal.equalsIgnoreCase("false")) {
            return "bool";
        }
        return literal.contains(".") ? "float" : "int";
    }
}
