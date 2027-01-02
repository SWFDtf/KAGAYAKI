package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * GLSL-{@code #include}-Abhängigkeitsgraph für selektive Shader-Rekompilierung ({@code #4782}).
 *
 * <p>Analysiert {@code #include "..."}- und {@code #include <...>}-Direktiven über ein Shader-Verzeichnis oder
 * eine In-Memory-Quelltextsammlung (unter Ausblendung von Zeilen- und Blockkommentaren), erkennt zyklische
 * Includes ({@link IncludeCycleException}) und ermittelt bei Dateiänderungen die transitive Abschlussmenge
 * ausschließlich der betroffenen Einstiegs-Shader (z. B. {@code .vert}, {@code .frag}, {@code .comp}).</p>
 */
public final class ShaderIncludeGraph {

    private static final Pattern INCLUDE_DIRECTIVE =
            Pattern.compile("^\\s*#\\s*include\\s+[\"<]([^\"<>]+)[\">]");
    private static final Set<String> SHADER_STAGE_EXTENSIONS = Set.of(
            ".vert", ".frag", ".comp", ".geom", ".tesc", ".tese", ".mesh", ".task");

    /**
     * Ausnahme bei zyklischen {@code #include}-Abhängigkeiten.
     */
    public static final class IncludeCycleException extends IllegalStateException {

        private static final long serialVersionUID = 1L;
        private final transient List<String> cycle;

        /**
         * Erzeugt eine Ausnahme mit dem gefundenen Zykluspfad.
         *
         * @param cycle beteiligte Dateipfade (erster und letzter Eintrag gleich)
         */
        public IncludeCycleException(List<String> cycle) {
            super("Zyklisches #include erkannt: " + String.join(" -> ", cycle));
            this.cycle = List.copyOf(cycle);
        }

        /**
         * Liefert den erkannten Zykluspfad.
         *
         * @return unveränderliche Pfadliste
         */
        public List<String> cycle() {
            return cycle;
        }
    }

    /**
     * Callback zum Neukompilieren eines betroffenen Shaders.
     */
    @FunctionalInterface
    public interface ShaderRecompiler {

        /**
         * Kompiliert den angegebenen Shader neu.
         *
         * @param shaderPath normalisierter relativer Pfad des Shaders
         * @param source     Quelltext des Shaders
         */
        void recompile(String shaderPath, String source);
    }

    /**
     * Ergebnis einer selektiven Rekompilierung.
     *
     * @param recompiledShaders neu kompilierte Shader in sortierter Reihenfolge
     * @param skippedShaders    unberührte und daher übersprungene Shader
     */
    public record RecompileResult(List<String> recompiledShaders, List<String> skippedShaders) {
        /** Kopiert Listen defensiv. */
        public RecompileResult {
            recompiledShaders = List.copyOf(Objects.requireNonNull(recompiledShaders, "recompiledShaders"));
            skippedShaders = List.copyOf(Objects.requireNonNull(skippedShaders, "skippedShaders"));
        }
    }

    private final Map<String, String> sources;
    private final Map<String, Set<String>> forwardIncludes;
    private final Map<String, Set<String>> reverseDependents;
    private final Set<String> shaderEntrypoints;
    private final Map<String, List<String>> missingIncludes;

    private ShaderIncludeGraph(
            Map<String, String> sources,
            Map<String, Set<String>> forwardIncludes,
            Map<String, Set<String>> reverseDependents,
            Set<String> shaderEntrypoints,
            Map<String, List<String>> missingIncludes
    ) {
        this.sources = sources;
        this.forwardIncludes = forwardIncludes;
        this.reverseDependents = reverseDependents;
        this.shaderEntrypoints = shaderEntrypoints;
        this.missingIncludes = missingIncludes;
    }

    /**
     * Liest alle Shader- und Include-Dateien rekursiv aus einem Verzeichnis und baut den Include-Graphen.
     *
     * @param rootDir Wurzelverzeichnis der Shader-Quellen
     * @return aufgebauter Include-Graph
     * @throws IOException           bei Lesefehlern
     * @throws IncludeCycleException bei zyklischen {@code #include}-Beziehungen
     */
    public static ShaderIncludeGraph scanDirectory(Path rootDir) throws IOException {
        Objects.requireNonNull(rootDir, "rootDir");
        Map<String, String> files = new TreeMap<>();
        try (Stream<Path> walk = Files.walk(rootDir)) {
            List<Path> paths = walk.filter(Files::isRegularFile).sorted().toList();
            for (Path p : paths) {
                String rel = normalizePath(rootDir.relativize(p).toString());
                if (isShaderOrHeader(rel)) {
                    files.put(rel, Files.readString(p, StandardCharsets.UTF_8));
                }
            }
        }
        return fromSources(files);
    }

    /**
     * Baut den Include-Graphen aus einer Map {@code relativerPfad -> GLSL-Quelltext}.
     *
     * @param rawSources Quelltext-Map
     * @return aufgebauter Include-Graph
     * @throws IncludeCycleException bei zyklischen {@code #include}-Beziehungen
     */
    public static ShaderIncludeGraph fromSources(Map<String, String> rawSources) {
        Objects.requireNonNull(rawSources, "rawSources");
        Map<String, String> normalizedSources = new TreeMap<>();
        for (Map.Entry<String, String> e : rawSources.entrySet()) {
            normalizedSources.put(normalizePath(e.getKey()), Objects.requireNonNull(e.getValue(), "source"));
        }

        Map<String, Set<String>> forward = new LinkedHashMap<>();
        Map<String, Set<String>> reverse = new LinkedHashMap<>();
        Map<String, List<String>> missing = new LinkedHashMap<>();
        Set<String> entrypoints = new TreeSet<>();

        for (String path : normalizedSources.keySet()) {
            forward.put(path, new TreeSet<>());
            reverse.put(path, new TreeSet<>());
            if (isEntrypointShader(path)) {
                entrypoints.add(path);
            }
        }

        for (Map.Entry<String, String> entry : normalizedSources.entrySet()) {
            String file = entry.getKey();
            List<String> rawIncludes = parseIncludes(entry.getValue());
            for (String inc : rawIncludes) {
                String resolved = resolveInclude(file, inc, normalizedSources.keySet());
                if (resolved == null) {
                    missing.computeIfAbsent(file, k -> new ArrayList<>()).add(inc);
                } else {
                    forward.get(file).add(resolved);
                    reverse.get(resolved).add(file);
                }
            }
        }

        detectCycles(forward);

        Map<String, Set<String>> frozenForward = new LinkedHashMap<>();
        for (Map.Entry<String, Set<String>> e : forward.entrySet()) {
            frozenForward.put(e.getKey(), Collections.unmodifiableSet(e.getValue()));
        }
        Map<String, Set<String>> frozenReverse = new LinkedHashMap<>();
        for (Map.Entry<String, Set<String>> e : reverse.entrySet()) {
            frozenReverse.put(e.getKey(), Collections.unmodifiableSet(e.getValue()));
        }
        Map<String, List<String>> frozenMissing = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : missing.entrySet()) {
            frozenMissing.put(e.getKey(), List.copyOf(e.getValue()));
        }

        return new ShaderIncludeGraph(
                Collections.unmodifiableMap(normalizedSources),
                Collections.unmodifiableMap(frozenForward),
                Collections.unmodifiableMap(frozenReverse),
                Collections.unmodifiableSet(entrypoints),
                Collections.unmodifiableMap(frozenMissing));
    }

    /**
     * Liefert alle erkannten Einstiegs-Shader (z. B. {@code .vert}, {@code .frag}, {@code .comp}).
     *
     * @return sortierte Menge der Einstiegs-Shader
     */
    public Set<String> shaderEntrypoints() {
        return shaderEntrypoints;
    }

    /**
     * Liefert alle direkten Includes einer Datei.
     *
     * @param filePath normalisierter Dateipfad
     * @return direkte Include-Ziele
     */
    public Set<String> directIncludes(String filePath) {
        return forwardIncludes.getOrDefault(normalizePath(filePath), Set.of());
    }

    /**
     * Liefert alle nicht auflösbaren {@code #include}-Verweise je Quelldatei.
     *
     * @return Map {@code datei -> fehlendeIncludes}
     */
    public Map<String, List<String>> missingIncludes() {
        return missingIncludes;
    }

    /**
     * Ermittelt alle Einstiegs-Shader, die direkt oder transitiv von der geänderten Datei abhängen.
     *
     * @param changedFile geänderte Shader- oder Include-Datei
     * @return sortierte Liste betroffener Einstiegs-Shader
     */
    public List<String> affectedShaders(String changedFile) {
        return affectedShaders(List.of(Objects.requireNonNull(changedFile, "changedFile")));
    }

    /**
     * Ermittelt alle Einstiegs-Shader, die direkt oder transitiv von mindestens einer der geänderten Dateien
     * abhängen.
     *
     * @param changedFiles Sammlung geänderter Dateipfade
     * @return sortierte Liste betroffener Einstiegs-Shader
     */
    public List<String> affectedShaders(Collection<String> changedFiles) {
        Objects.requireNonNull(changedFiles, "changedFiles");
        Set<String> visited = new LinkedHashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        for (String raw : changedFiles) {
            String norm = normalizePath(raw);
            if (sources.containsKey(norm) && visited.add(norm)) {
                queue.addLast(norm);
            }
        }
        while (!queue.isEmpty()) {
            String current = queue.removeFirst();
            for (String dep : reverseDependents.getOrDefault(current, Set.of())) {
                if (visited.add(dep)) {
                    queue.addLast(dep);
                }
            }
        }
        List<String> affected = new ArrayList<>();
        for (String shader : shaderEntrypoints) {
            if (visited.contains(shader)) {
                affected.add(shader);
            }
        }
        return List.copyOf(affected);
    }

    /**
     * Ruft den {@link ShaderRecompiler} ausschließlich für die von {@code changedFiles} betroffenen Einstiegs-Shader
     * auf und liefert die Liste neu kompilierter und übersprungener Shader.
     *
     * @param changedFiles geänderte Dateien
     * @param recompiler   Compiler-Callback
     * @return Rekompilierungsbericht
     */
    public RecompileResult recompileAffected(Collection<String> changedFiles, ShaderRecompiler recompiler) {
        Objects.requireNonNull(recompiler, "recompiler");
        List<String> affected = affectedShaders(changedFiles);
        Set<String> affectedSet = new LinkedHashSet<>(affected);
        List<String> skipped = new ArrayList<>();
        for (String shader : shaderEntrypoints) {
            if (affectedSet.contains(shader)) {
                recompiler.recompile(shader, sources.get(shader));
            } else {
                skipped.add(shader);
            }
        }
        return new RecompileResult(affected, skipped);
    }

    private static List<String> parseIncludes(String source) {
        String stripped = stripBlockComments(source);
        List<String> includes = new ArrayList<>();
        for (String line : stripped.split("\\r?\\n")) {
            int lineComment = line.indexOf("//");
            String active = lineComment >= 0 ? line.substring(0, lineComment) : line;
            Matcher m = INCLUDE_DIRECTIVE.matcher(active);
            if (m.find()) {
                includes.add(m.group(1).trim());
            }
        }
        return includes;
    }

    private static String stripBlockComments(String source) {
        StringBuilder sb = new StringBuilder(source.length());
        int i = 0;
        int len = source.length();
        boolean inBlock = false;
        while (i < len) {
            if (!inBlock && i + 1 < len && source.charAt(i) == '/' && source.charAt(i + 1) == '*') {
                inBlock = true;
                i += 2;
            } else if (inBlock && i + 1 < len && source.charAt(i) == '*' && source.charAt(i + 1) == '/') {
                inBlock = false;
                i += 2;
            } else if (inBlock) {
                if (source.charAt(i) == '\n') {
                    sb.append('\n');
                }
                i++;
            } else {
                sb.append(source.charAt(i));
                i++;
            }
        }
        return sb.toString();
    }

    private static String resolveInclude(String fromFile, String includeTarget, Set<String> knownFiles) {
        String normTarget = normalizePath(includeTarget);
        // 1) Relativ zum Verzeichnis der einbindenden Datei suchen.
        int slash = fromFile.lastIndexOf('/');
        if (slash >= 0) {
            String dir = fromFile.substring(0, slash);
            String candidate = normalizePath(dir + "/" + normTarget);
            if (knownFiles.contains(candidate)) {
                return candidate;
            }
        }
        // 2) Relativ zum Include-Wurzelverzeichnis suchen.
        if (knownFiles.contains(normTarget)) {
            return normTarget;
        }
        return null;
    }

    private static void detectCycles(Map<String, Set<String>> forward) {
        Map<String, Integer> color = new LinkedHashMap<>();
        Deque<String> stack = new ArrayDeque<>();
        for (String node : forward.keySet()) {
            if (color.getOrDefault(node, 0) == 0) {
                dfsCycle(node, forward, color, stack);
            }
        }
    }

    private static void dfsCycle(
            String node,
            Map<String, Set<String>> forward,
            Map<String, Integer> color,
            Deque<String> stack
    ) {
        color.put(node, 1);
        stack.addLast(node);
        for (String next : forward.getOrDefault(node, Set.of())) {
            int c = color.getOrDefault(next, 0);
            if (c == 1) {
                List<String> cycle = new ArrayList<>();
                boolean recording = false;
                for (String s : stack) {
                    if (s.equals(next)) {
                        recording = true;
                    }
                    if (recording) {
                        cycle.add(s);
                    }
                }
                cycle.add(next);
                throw new IncludeCycleException(cycle);
            }
            if (c == 0) {
                dfsCycle(next, forward, color, stack);
            }
        }
        stack.removeLast();
        color.put(node, 2);
    }

    private static boolean isEntrypointShader(String path) {
        for (String ext : SHADER_STAGE_EXTENSIONS) {
            if (path.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isShaderOrHeader(String path) {
        return isEntrypointShader(path) || path.endsWith(".glsl") || path.endsWith(".hlsli") || path.endsWith(".h");
    }

    private static String normalizePath(String raw) {
        String unified = raw.replace('\\', '/');
        String[] parts = unified.split("/");
        Deque<String> resolved = new ArrayDeque<>();
        for (String part : parts) {
            if (part.isEmpty() || ".".equals(part)) {
                continue;
            }
            if ("..".equals(part) && !resolved.isEmpty() && !"..".equals(resolved.peekLast())) {
                resolved.removeLast();
            } else {
                resolved.addLast(part);
            }
        }
        return String.join("/", resolved);
    }
}
