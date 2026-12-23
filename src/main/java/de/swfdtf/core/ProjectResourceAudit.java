package de.swfdtf.core;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Abhängigkeitsgraph und Audit verwaister Ressourcen vor Release-Builds ({@code #1789}).
 *
 * <p>Wurzeln sind alle {@code .vjava}-Skripte sowie alle übrigen Textdateien außerhalb von {@code assets/}
 * (z. B. {@code project.vjava.json}). Von dort wird rekursiv allen Zeichenketten gefolgt, die als Datei im Projekt
 * existieren: relativ zum Projektwurzelverzeichnis oder zum Verzeichnis der referenzierenden Datei. Jede Datei unter
 * {@code assets/}, die so nicht erreicht wird, gilt als verwaist.
 *
 * <p>Die CLI {@link #run(String[], PrintStream, PrintStream)} liefert Exit-Code {@code 0} bei einem sauberen Projekt,
 * {@code 1} bei verwaisten Assets (Liste der Pfade auf der Standardausgabe) und {@code 2} bei Ein-/Ausgabefehlern.
 * Binärdateien wie {@code .glb} werden nicht geparst, nur als erreichbar oder verwaist gewertet.
 */
public final class ProjectResourceAudit {

    /** Exit-Code: kein verwaistes Asset. */
    public static final int EXIT_CLEAN = 0;
    /** Exit-Code: mindestens ein verwaistes Asset gefunden. */
    public static final int EXIT_ORPHANS = 1;
    /** Exit-Code: Ein-/Ausgabe- oder Aufrufefehler. */
    public static final int EXIT_ERROR = 2;

    private static final String ASSETS_DIR = "assets";
    private static final Pattern STRING_LITERAL = Pattern.compile("\"([^\"\\\\\\r\\n]{1,260})\"");
    private static final Set<String> TEXT_EXTENSIONS =
            Set.of("vjava", "json", "gltf", "mtl", "kagshader", "glsl", "vert", "frag", "comp");

    private ProjectResourceAudit() {
    }

    /**
     * Ergebnis einer Audit-Analyse.
     *
     * @param assetCount     Anzahl der Dateien unter {@code assets/}
     * @param reachableCount Anzahl der davon erreichbaren Dateien
     * @param orphans        verwaiste Asset-Pfade relativ zur Projektwurzel, sortiert, mit {@code /} als Trenner
     */
    public record Report(int assetCount, int reachableCount, List<String> orphans) {

        /**
         * Erstellt einen unveränderlichen Bericht.
         *
         * @param assetCount     Anzahl der Assets
         * @param reachableCount Anzahl der erreichbaren Assets
         * @param orphans        verwaiste Pfade
         */
        public Report {
            orphans = List.copyOf(orphans);
        }

        /**
         * Gibt an, ob kein Asset verwaist ist.
         *
         * @return {@code true} bei leerer Orphan-Liste
         */
        public boolean isClean() {
            return orphans.isEmpty();
        }
    }

    /**
     * Analysiert ein Projektverzeichnis.
     *
     * @param projectRoot Projektwurzel
     * @return Audit-Bericht
     * @throws IOException bei Lesefehlern
     */
    public static Report analyze(Path projectRoot) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Path root = projectRoot.toAbsolutePath().normalize();
        Set<String> allFiles = listFiles(root);
        Set<String> assets = new TreeSet<>();
        for (String rel : allFiles) {
            if (rel.startsWith(ASSETS_DIR + "/")) {
                assets.add(rel);
            }
        }

        Set<String> reached = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        for (String rel : allFiles) {
            if (!rel.startsWith(ASSETS_DIR + "/") && isTextFile(rel)) {
                queue.add(rel);
                reached.add(rel);
            }
        }
        while (!queue.isEmpty()) {
            String rel = queue.poll();
            if (!isTextFile(rel)) {
                continue;
            }
            String text = Files.readString(root.resolve(rel), StandardCharsets.UTF_8);
            for (String target : referencedFiles(root, rel, text, allFiles)) {
                if (reached.add(target)) {
                    queue.add(target);
                }
            }
        }

        List<String> orphans = new ArrayList<>();
        int reachableAssets = 0;
        for (String asset : assets) {
            if (reached.contains(asset)) {
                reachableAssets++;
            } else {
                orphans.add(asset);
            }
        }
        Collections.sort(orphans);
        return new Report(assets.size(), reachableAssets, orphans);
    }

    /**
     * Führt die CLI aus.
     *
     * @param args   optional Projektverzeichnis (Standard: aktuelles Verzeichnis)
     * @param out    Standardausgabe für die Liste verwaister Pfade
     * @param err    Fehlerausgabe
     * @return Exit-Code {@link #EXIT_CLEAN}, {@link #EXIT_ORPHANS} oder {@link #EXIT_ERROR}
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length > 1) {
            err.println("Aufruf: ProjectResourceAudit [projektverzeichnis]");
            return EXIT_ERROR;
        }
        Path projectRoot = Path.of(args.length == 1 ? args[0] : ".");
        if (!Files.isDirectory(projectRoot)) {
            err.println("Kein Verzeichnis: " + projectRoot);
            return EXIT_ERROR;
        }
        try {
            Report report = analyze(projectRoot);
            for (String orphan : report.orphans()) {
                out.println(orphan);
            }
            out.println(String.format(Locale.ROOT, "Assets: %d, erreichbar: %d, verwaist: %d",
                    report.assetCount(), report.reachableCount(), report.orphans().size()));
            return report.isClean() ? EXIT_CLEAN : EXIT_ORPHANS;
        } catch (IOException ex) {
            err.println("Audit fehlgeschlagen: " + ex.getMessage());
            return EXIT_ERROR;
        }
    }

    /**
     * Einstiegspunkt der CLI; beendet die JVM mit dem Exit-Code aus {@link #run(String[], PrintStream, PrintStream)}.
     *
     * @param args Projektverzeichnis (optional)
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    private static boolean isTextFile(String rel) {
        int dot = rel.lastIndexOf('.');
        if (dot < 0) {
            return false;
        }
        return TEXT_EXTENSIONS.contains(rel.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    private static List<String> referencedFiles(Path root, String fromRel, String text, Set<String> allFiles) {
        List<String> targets = new ArrayList<>();
        Path fromDir = root.resolve(fromRel).getParent();
        Matcher matcher = STRING_LITERAL.matcher(text);
        while (matcher.find()) {
            String literal = matcher.group(1);
            if (literal.isBlank()) {
                continue;
            }
            String candidate = normalizeRel(root, root.resolve(literal).normalize());
            if (candidate == null || !allFiles.contains(candidate)) {
                candidate = normalizeRel(root, fromDir.resolve(literal).normalize());
            }
            if (candidate != null && allFiles.contains(candidate)) {
                targets.add(candidate);
            }
        }
        return targets;
    }

    private static String normalizeRel(Path root, Path candidate) {
        if (!candidate.startsWith(root)) {
            return null;
        }
        return root.relativize(candidate).toString().replace('\\', '/');
    }

    private static Set<String> listFiles(Path root) throws IOException {
        Set<String> files = new TreeSet<>();
        try (Stream<Path> walk = Files.walk(root)) {
            walk.filter(Files::isRegularFile)
                    .map(root::relativize)
                    .filter(rel -> !isHiddenOrBuild(rel))
                    .forEach(rel -> files.add(rel.toString().replace('\\', '/')));
        }
        return files;
    }

    private static boolean isHiddenOrBuild(Path rel) {
        for (Path part : rel) {
            String name = part.toString();
            if (name.startsWith(".") || "build".equals(name)) {
                return true;
            }
        }
        return false;
    }
}
