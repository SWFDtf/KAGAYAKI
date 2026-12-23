package de.swfdtf.parser;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SemVer-Paket-Resolver mit Backtracking und reproduzierbarem {@code vjava.lock} ({@code #1068}).
 * Kommandozeile: {@code VJavaPackageResolver <manifest.json>}; das Manifest hat die Form
 * {@code {"dependencies": {"a": "^1.0"}, "packages": {"a": {"1.2.0": {"b": "~1.4"}}}}}.
 */
public final class VJavaPackageResolver {

    /** Name der Lock-Datei. */
    public static final String LOCK_FILE = "vjava.lock";

    private static final Pattern CONSTRAINT = Pattern.compile("(\\^|~|>=|=)?\\s*(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?");

    private VJavaPackageResolver() {
    }

    /**
     * Semantische Version.
     *
     * @param major Hauptversion
     * @param minor Nebenversion
     * @param patch Patchstand
     */
    public record Version(int major, int minor, int patch) implements Comparable<Version> {

        /**
         * Liest {@code x[.y[.z]]}.
         *
         * @param text Text
         * @return Version
         * @throws IllegalArgumentException bei ungültigem Format
         */
        public static Version parse(String text) {
            Matcher m = CONSTRAINT.matcher(text.strip());
            if (!m.matches() || m.group(1) != null) {
                throw new IllegalArgumentException("Ungültige Version: " + text);
            }
            return new Version(part(m, 2), part(m, 3), part(m, 4));
        }

        @Override
        public int compareTo(Version o) {
            int c = Integer.compare(major, o.major);
            if (c == 0) {
                c = Integer.compare(minor, o.minor);
            }
            return c != 0 ? c : Integer.compare(patch, o.patch);
        }

        @Override
        public String toString() {
            return major + "." + minor + "." + patch;
        }
    }

    private static int part(Matcher m, int group) {
        return m.group(group) == null ? 0 : Integer.parseInt(m.group(group));
    }

    /**
     * Prüft, ob eine Version eine Einschränkung erfüllt ({@code *}, {@code ^}, {@code ~}, {@code >=}, exakt).
     *
     * @param version    Version
     * @param constraint Einschränkung
     * @return {@code true}, wenn erfüllt
     * @throws IllegalArgumentException bei ungültiger Einschränkung
     */
    public static boolean satisfies(Version version, String constraint) {
        String c = constraint.strip();
        if (c.equals("*")) {
            return true;
        }
        Matcher m = CONSTRAINT.matcher(c);
        if (!m.matches()) {
            throw new IllegalArgumentException("Ungültige Versionseinschränkung: " + constraint);
        }
        Version base = new Version(part(m, 2), part(m, 3), part(m, 4));
        if (version.compareTo(base) < 0) {
            return false;
        }
        String op = m.group(1) == null ? "=" : m.group(1);
        return switch (op) {
            case ">=" -> true;
            case "^" -> base.major() > 0 ? version.major() == base.major()
                    : version.major() == 0 && (base.minor() > 0 || m.group(4) == null
                            ? version.minor() == base.minor() : version.equals(base));
            case "~" -> version.major() == base.major()
                    && (m.group(3) == null || version.minor() == base.minor());
            default -> version.equals(base);
        };
    }

    /**
     * Ergebnis der Auflösung.
     *
     * @param versions gewählte Versionen (leer bei Konflikt)
     * @param conflict Konfliktkette oder {@code null}
     */
    public record Resolution(Map<String, Version> versions, String conflict) {

        /**
         * Meldet Erfolg.
         *
         * @return {@code true} ohne Konflikt
         */
        public boolean successful() {
            return conflict == null;
        }
    }

    private record Requirement(String name, String constraint, String chain) {
    }

    /**
     * Löst die Abhängigkeiten auf; neuere Versionen werden zuerst probiert.
     *
     * @param dependencies direkte Abhängigkeiten
     * @param packages     Paket → Version → Abhängigkeiten
     * @return Auflösung
     */
    public static Resolution resolve(Map<String, String> dependencies,
                                     Map<String, Map<String, Map<String, String>>> packages) {
        List<Requirement> open = new ArrayList<>();
        new TreeMap<>(dependencies).forEach((n, c) -> open.add(new Requirement(n, c, "root")));
        String[] conflict = new String[1];
        Map<String, Version> chosen = solve(open, 0, new LinkedHashMap<>(), new LinkedHashMap<>(), packages,
                conflict);
        return chosen != null ? new Resolution(new TreeMap<>(chosen), null)
                : new Resolution(Map.of(), conflict[0]);
    }

    private static Map<String, Version> solve(List<Requirement> open, int index, Map<String, Version> chosen,
                                              Map<String, String> chains,
                                              Map<String, Map<String, Map<String, String>>> packages,
                                              String[] conflict) {
        if (index == open.size()) {
            return chosen;
        }
        Requirement req = open.get(index);
        Version existing = chosen.get(req.name());
        if (existing != null) {
            if (satisfies(existing, req.constraint())) {
                return solve(open, index + 1, chosen, chains, packages, conflict);
            }
            conflict[0] = describe(req.name(), open.subList(0, index + 1)) + " (gewählt: " + req.name() + "@"
                    + existing + " über " + chains.get(req.name()) + ")";
            return null;
        }
        Map<String, Map<String, String>> available = packages.getOrDefault(req.name(), Map.of());
        List<Version> candidates = available.keySet().stream().map(Version::parse)
                .filter(v -> satisfies(v, req.constraint())).sorted(java.util.Comparator.reverseOrder()).toList();
        if (candidates.isEmpty()) {
            conflict[0] = describe(req.name(), open.subList(0, index + 1)) + " (keine passende Version; vorhanden: "
                    + available.keySet() + ")";
            return null;
        }
        for (Version v : candidates) {
            Map<String, Version> next = new LinkedHashMap<>(chosen);
            next.put(req.name(), v);
            Map<String, String> nextChains = new LinkedHashMap<>(chains);
            nextChains.put(req.name(), req.chain());
            List<Requirement> more = new ArrayList<>(open);
            Map<String, String> deps = available.entrySet().stream()
                    .filter(e -> Version.parse(e.getKey()).equals(v)).findFirst().orElseThrow().getValue();
            new TreeMap<>(deps).forEach((n, c) -> more.add(
                    new Requirement(n, c, req.chain() + " -> " + req.name() + "@" + v)));
            Map<String, Version> result = solve(more, index + 1, next, nextChains, packages, conflict);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    private static String describe(String name, List<Requirement> requirements) {
        return "Versionskonflikt für '" + name + "': " + requirements.stream().filter(r -> r.name().equals(name))
                .map(r -> r.chain() + " verlangt " + name + " " + r.constraint())
                .collect(java.util.stream.Collectors.joining("; "));
    }

    /**
     * Erzeugt den deterministischen Inhalt der Lock-Datei.
     *
     * @param versions gewählte Versionen
     * @param packages Paketindex
     * @return JSON mit Abhängigkeitsgraph
     */
    public static String lockFile(Map<String, Version> versions,
                                  Map<String, Map<String, Map<String, String>>> packages) {
        Map<String, Object> entries = new TreeMap<>();
        versions.forEach((name, version) -> {
            Map<String, String> graph = new TreeMap<>();
            packages.get(name).forEach((v, deps) -> {
                if (Version.parse(v).equals(version)) {
                    deps.keySet().forEach(d -> graph.put(d, versions.get(d).toString()));
                }
            });
            entries.put(name, Map.of("version", version.toString(), "dependencies", graph));
        });
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("lockVersion", 1);
        root.put("packages", sorted(entries));
        return new GsonBuilder().setPrettyPrinting().create().toJson(root) + "\n";
    }

    private static Map<String, Object> sorted(Map<String, Object> entries) {
        Map<String, Object> out = new TreeMap<>();
        entries.forEach((k, v) -> out.put(k, v instanceof Map<?, ?> m ? new TreeMap<>(m) : v));
        return out;
    }

    /** Eingelesenes Manifest. */
    private record Manifest(Map<String, String> dependencies,
                            Map<String, Map<String, Map<String, String>>> packages) {
    }

    /**
     * Führt die Auflösung aus und schreibt {@value #LOCK_FILE} neben das Manifest.
     *
     * @param args Pfad des Manifests
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return 0 bei Erfolg, 1 bei Konflikt, 2 bei Aufruf- oder Lesefehler
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length != 1) {
            err.println("Aufruf: VJavaPackageResolver <manifest.json>");
            return 2;
        }
        try {
            Path manifest = Path.of(args[0]).toAbsolutePath();
            JsonObject json = JsonParser.parseString(Files.readString(manifest, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            Manifest m = new Gson().fromJson(json, Manifest.class);
            Map<String, String> dependencies = m.dependencies() != null ? m.dependencies() : Map.of();
            Map<String, Map<String, Map<String, String>>> packages = m.packages() != null ? m.packages() : Map.of();
            Resolution resolution = resolve(dependencies, packages);
            if (!resolution.successful()) {
                err.println(resolution.conflict());
                return 1;
            }
            Path lock = manifest.resolveSibling(LOCK_FILE);
            Files.writeString(lock, lockFile(resolution.versions(), packages), StandardCharsets.UTF_8);
            out.println(lock);
            return 0;
        } catch (IOException | JsonParseException | IllegalStateException | IllegalArgumentException e) {
            err.println("Manifest nicht lesbar: " + e.getMessage());
            return 2;
        }
    }

    /**
     * Einstiegspunkt; beendet die JVM mit dem Code von {@link #run}.
     *
     * @param args Pfad des Manifests
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }
}
