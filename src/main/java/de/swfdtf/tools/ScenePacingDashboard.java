package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Szenen-Pacing- und Wortbudget-Dashboard je {@code .vjava}-Skript ({@code #1293}).
 */
public final class ScenePacingDashboard {

    /** Angenommenes Lesetempo in Wörtern je Minute. */
    public static final int WORDS_PER_MINUTE = 200;

    /** Sortierspalte. */
    public enum Column {
        /** Dateiname aufsteigend. */
        SCRIPT,
        /** Wortzahl absteigend. */
        WORDS,
        /** Choice-Dichte aufsteigend. */
        CHOICE_DENSITY,
        /** Spieldauer absteigend. */
        MINUTES,
        /** Voice-Abdeckung aufsteigend. */
        VOICE,
        /** Asset-Größe absteigend. */
        ASSET_BYTES,
        /** Längste Strecke ohne Menü absteigend. */
        CHOICE_DISTANCE
    }

    /**
     * Kennzahlen eines Skripts.
     *
     * @param script         Skriptpfad relativ zur Wurzel
     * @param words          Dialogwörter
     * @param choices        Anzahl Menüs
     * @param choiceDensity  Menüs je 1000 Wörter
     * @param minutes        geschätzte Lesedauer
     * @param voiceCoverage  Anteil vertonter Dialogzeilen in {@code [0, 1]}
     * @param assetBytes     Größe der referenzierten Asset-Dateien
     * @param choiceDistance längste Wortstrecke ohne Menü
     * @param distanceLine   erste Zeile dieser Strecke
     */
    public record Row(String script, int words, int choices, double choiceDensity, double minutes,
            double voiceCoverage, long assetBytes, int choiceDistance, int distanceLine) {
    }

    private static final class Tally {
        private int words;
        private int choices;
        private int lines;
        private int voiced;
        private boolean voicePending;
        private int run;
        private int runLine;
        private int longest;
        private int longestLine;
        private final Set<String> assets = new LinkedHashSet<>();
    }

    /** Erzeugt das Dashboard. */
    public ScenePacingDashboard() {
    }

    /**
     * Analysiert alle Skripte eines Projekts.
     *
     * @param root Projektwurzel
     * @return eine Zeile je Skript in Dateinamenreihenfolge
     * @throws IOException bei Lesefehlern
     */
    public List<Row> analyze(Path root) throws IOException {
        List<Path> scripts;
        try (Stream<Path> walk = Files.walk(root)) {
            scripts = walk.filter(p -> p.toString().endsWith(".vjava") && Files.isRegularFile(p)).sorted().toList();
        }
        Map<Path, VJavaAst.ScriptFileAst> parsed = new HashMap<>();
        Map<String, String> images = new HashMap<>();
        for (Path script : scripts) {
            VJavaAst.ScriptFileAst ast = VJavaParser.parse(script);
            parsed.put(script, ast);
            for (VJavaAst.ImageDef image : ast.images()) {
                images.put(key(image.tag(), image.attributes()), image.assetPath());
            }
        }
        List<Row> rows = new ArrayList<>();
        for (Path script : scripts) {
            Tally t = new Tally();
            for (VJavaAst.LabelNode label : parsed.get(script).labels()) {
                SayStatements.walk(label.statements(), statement -> count(statement, images, t));
            }
            long bytes = 0;
            for (String asset : t.assets) {
                Path file = root.resolve(asset).normalize();
                bytes += file.startsWith(root.normalize()) && Files.isRegularFile(file) ? Files.size(file) : 0;
            }
            rows.add(new Row(root.relativize(script).toString().replace('\\', '/'), t.words, t.choices,
                    t.words == 0 ? 0 : t.choices * 1000.0 / t.words, (double) t.words / WORDS_PER_MINUTE,
                    t.lines == 0 ? 0 : (double) t.voiced / t.lines, bytes, t.longest, t.longestLine));
        }
        return rows;
    }

    /**
     * Sortiert die Tabelle so, dass Problemfälle oben stehen.
     *
     * @param rows   Zeilen
     * @param column Sortierspalte
     * @return sortierte Kopie
     */
    public static List<Row> sort(List<Row> rows, Column column) {
        Comparator<Row> order = switch (column) {
            case SCRIPT -> Comparator.comparing(Row::script);
            case WORDS -> Comparator.comparingInt(Row::words).reversed();
            case CHOICE_DENSITY -> Comparator.comparingDouble(Row::choiceDensity);
            case MINUTES -> Comparator.comparingDouble(Row::minutes).reversed();
            case VOICE -> Comparator.comparingDouble(Row::voiceCoverage);
            case ASSET_BYTES -> Comparator.comparingLong(Row::assetBytes).reversed();
            case CHOICE_DISTANCE -> Comparator.comparingInt(Row::choiceDistance).reversed();
        };
        return rows.stream().sorted(order.thenComparing(Row::script)).toList();
    }

    /**
     * Formatiert die Tabelle.
     *
     * @param rows Zeilen
     * @return Texttabelle
     */
    public static String render(List<Row> rows) {
        StringBuilder out = new StringBuilder("Skript | Wörter | Choices | je 1000 | Minuten | Voice | "
                + "Assets (KiB) | Choice-Abstand (ab Zeile)\n");
        for (Row r : rows) {
            out.append(String.format(Locale.ROOT, "%s | %d | %d | %.1f | %.1f | %.0f%% | %d | %d (%d)%n",
                    r.script(), r.words(), r.choices(), r.choiceDensity(), r.minutes(), r.voiceCoverage() * 100,
                    r.assetBytes() / 1024, r.choiceDistance(), r.distanceLine()));
        }
        return out.toString();
    }

    private static String key(String tag, List<String> attributes) {
        return attributes.isEmpty() ? tag : tag + " " + String.join(" ", attributes);
    }

    private static void count(VJavaAst.Statement statement, Map<String, String> images, Tally t) {
        if (statement instanceof VJavaAst.SayStatement say) {
            int words = say.text().isBlank() ? 0 : say.text().strip().split("\\s+").length;
            t.words += words;
            t.lines++;
            t.voiced += t.voicePending ? 1 : 0;
            t.voicePending = false;
            if (t.run == 0) {
                t.runLine = say.lineNumber();
            }
            t.run += words;
            if (t.run > t.longest) {
                t.longest = t.run;
                t.longestLine = t.runLine;
            }
        } else if (statement instanceof VJavaAst.MenuStatement) {
            t.choices++;
            t.run = 0;
        } else if (statement instanceof VJavaAst.VoiceStatement voice) {
            t.voicePending = true;
            t.assets.add(voice.assetPath());
        } else if (statement instanceof VJavaAst.PlayStatement play) {
            t.assets.add(play.assetPath());
        } else if (statement instanceof VJavaAst.SceneStatement scene) {
            addImage(scene.bgTag(), images, t);
        } else if (statement instanceof VJavaAst.ShowStatement show) {
            addImage(key(show.tag(), show.attributes()), images, t);
        }
    }

    private static void addImage(String key, Map<String, String> images, Tally t) {
        String path = images.get(key);
        if (path != null) {
            t.assets.add(path);
        }
    }
}
