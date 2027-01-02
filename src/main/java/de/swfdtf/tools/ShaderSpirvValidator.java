package de.swfdtf.tools;

import de.swfdtf.graphics.ShaderTranspiler;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validiert alle Engine-Shader über statische Uniform-Binding-Prüfungen sowie optional über die externen
 * Werkzeuge {@code glslangValidator} und {@code spirv-val} ({@code #3244}).
 *
 * <p>Ablauf pro Shader-Programm:</p>
 * <ol>
 *   <li>Übersetzung nach {@link ShaderTranspiler.Target#OPENGL_CORE} und {@link ShaderTranspiler.Target#VULKAN}
 *       samt {@link ShaderTranspiler#validate(List)}.</li>
 *   <li>Strenge Prüfung aller Uniform-/Buffer-Bindings und {@code set}/{@code binding}-Eindeutigkeit über alle
 *       Render-Backends (keine undefinierten oder kollidierenden Bindings).</li>
 *   <li>Falls {@code glslangValidator} und {@code spirv-val} im {@code PATH} liegen: GLSL-Lint für OpenGL Core
 *       ({@code glslangValidator -S <stufe>}), SPIR-V-Kompilierung für Vulkan 1.2
 *       ({@code glslangValidator -V --target-env vulkan1.2}) und abschließende Prüfung mit
 *       {@code spirv-val --target-env vulkan1.2}.</li>
 * </ol>
 *
 * <p>Auf Rechnern ohne {@code glslang-tools}/{@code spirv-tools} laufen die internen Prüfungen ohne Fehler weiter,
 * sofern nicht {@code --require-tools} gesetzt ist.</p>
 */
public final class ShaderSpirvValidator {

    /** Exit-Code bei bestandener Validierung. */
    public static final int EXIT_OK = 0;

    /** Exit-Code bei Shader-Kompilier- oder Binding-Fehlern. */
    public static final int EXIT_INVALID = 1;

    /** Exit-Code bei ungültigen Argumenten oder fehlenden Pflicht-Werkzeugen ({@code --require-tools}). */
    public static final int EXIT_USAGE_OR_TOOLS_MISSING = 2;

    private static final String TARGET_ENV = "vulkan1.2";
    private static final long TOOL_TIMEOUT_SECONDS = 60L;

    private static final Pattern LAYOUT_BINDING_PATTERN = Pattern.compile(
            "layout\\s*\\(([^)]*)\\)\\s*"
                    + "(?:(?:readonly|writeonly|coherent|restrict|volatile|highp|mediump|lowp)\\s+)*"
                    + "(uniform|buffer)\\s+"
                    + "(?:(?:readonly|writeonly|coherent|restrict|volatile|highp|mediump|lowp)\\s+)*"
                    + "([A-Za-z_][A-Za-z0-9_]*)(?:\\s+([A-Za-z_][A-Za-z0-9_]*))?");
    private static final Pattern PRAGMA_LAYOUT_PATTERN = Pattern.compile(
            "^\\s*#pragma\\s+kagayaki_layout\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+binding\\s+(\\d+)"
                    + "\\s+(uniform|buffer)\\s*$",
            Pattern.MULTILINE);
    private static final Pattern BARE_UNIFORM_PATTERN = Pattern.compile(
            "^\\s*(?:highp\\s+|mediump\\s+|lowp\\s+)?uniform\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+"
                    + "([A-Za-z_][A-Za-z0-9_]*)(?:\\s*\\[[^\\]]*])?\\s*;",
            Pattern.MULTILINE);
    private static final Pattern BINDING_KV_PATTERN = Pattern.compile("\\bbinding\\s*=\\s*(\\d+)");
    private static final Pattern SET_KV_PATTERN = Pattern.compile("\\bset\\s*=\\s*(\\d+)");

    private ShaderSpirvValidator() {
    }

    /**
     * Erkannte externe Shader-Werkzeuge.
     *
     * @param glslangValidator Pfad zu {@code glslangValidator}
     * @param spirvVal         Pfad zu {@code spirv-val}
     */
    public record ToolSet(Path glslangValidator, Path spirvVal) {

        /**
         * Prüft Nicht-Null-Verträge.
         *
         * @param glslangValidator Pfad zu {@code glslangValidator}
         * @param spirvVal         Pfad zu {@code spirv-val}
         */
        public ToolSet {
            Objects.requireNonNull(glslangValidator, "glslangValidator must not be null");
            Objects.requireNonNull(spirvVal, "spirvVal must not be null");
        }

        /**
         * Sucht {@code glslangValidator} und {@code spirv-val} im {@code PATH}.
         *
         * @return {@link ToolSet}, sofern beide ausführbar gefunden wurden
         */
        public static Optional<ToolSet> detect() {
            Optional<Path> glslang = findExecutable("glslangValidator");
            Optional<Path> spirv = findExecutable("spirv-val");
            if (glslang.isPresent() && spirv.isPresent()) {
                return Optional.of(new ToolSet(glslang.get(), spirv.get()));
            }
            return Optional.empty();
        }
    }

    /**
     * Zusammenfassung eines Validierungslaufs.
     *
     * @param programs          Anzahl geprüfter Programme
     * @param stagesValidated   Anzahl geprüfter Backend-Stufen
     * @param externalValidated Anzahl extern durch {@code glslangValidator}/{@code spirv-val} geprüfter Stufen
     * @param toolsAvailable    {@code true}, wenn beide externen Werkzeuge gefunden wurden
     * @param errors            gefundene Fehler (leer = bestanden)
     * @param warnings          Hinweise (z. B. fehlende optionale Werkzeuge)
     */
    public record Report(int programs, int stagesValidated, int externalValidated, boolean toolsAvailable,
                         List<String> errors, List<String> warnings) {

        /**
         * Kopiert die Listen unveränderlich.
         *
         * @param programs          Anzahl Programme
         * @param stagesValidated   Anzahl Backend-Stufen
         * @param externalValidated Anzahl extern geprüfter Stufen
         * @param toolsAvailable    Werkzeuge verfügbar
         * @param errors            Fehlerliste
         * @param warnings          Hinweisliste
         */
        public Report {
            errors = List.copyOf(Objects.requireNonNull(errors, "errors"));
            warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
        }

        /**
         * Prüft, ob keine Fehler auftraten.
         *
         * @return {@code true} bei 0 Fehlern
         */
        public boolean ok() {
            return errors.isEmpty();
        }

        /**
         * Erzeugt eine einzeilige Abschlussmeldung.
         *
         * @return Zusammenfassung
         */
        public String summary() {
            return String.format(Locale.ROOT,
                    "Shader-Validierung: %d Programme, %d Backend-Stufen, %d extern (glslang+spirv-val), %d Fehler",
                    programs, stagesValidated, externalValidated, errors.size());
        }
    }

    /**
     * Prüft ausschließlich Uniform- und Buffer-Bindings einer Liste übersetzter Stufen eines Programms.
     *
     * @param stages übersetzte Stufen desselben Ziels
     * @return Fehlermeldungen (leer = alle Bindings eindeutig und vollständig)
     */
    public static List<String> checkUniformBindings(List<ShaderTranspiler.CompiledStage> stages) {
        Objects.requireNonNull(stages, "stages must not be null");
        List<String> errors = new ArrayList<>();
        Map<String, String> bindingOwners = new LinkedHashMap<>();
        List<ShaderTranspiler.CompiledStage> ordered = new ArrayList<>(stages);
        ordered.sort(Comparator.comparingInt(c -> c.stage().ordinal()));

        for (ShaderTranspiler.CompiledStage stage : ordered) {
            String where = stage.name() + "/" + stage.stage().extension() + "/" + stage.target();
            String glsl = stage.glsl();
            Set<String> declaredBindings = new LinkedHashSet<>();

            Matcher layoutMatcher = LAYOUT_BINDING_PATTERN.matcher(glsl);
            while (layoutMatcher.find()) {
                String qualifiers = layoutMatcher.group(1);
                String storage = layoutMatcher.group(2);
                String typeOrBlock = layoutMatcher.group(3);
                String varName = layoutMatcher.group(4);
                String symbol = varName != null ? varName : typeOrBlock;

                Matcher bindingMatcher = BINDING_KV_PATTERN.matcher(qualifiers);
                Matcher setMatcher = SET_KV_PATTERN.matcher(qualifiers);
                boolean hasBinding = bindingMatcher.find();
                boolean hasSet = setMatcher.find();

                if (stage.target() == ShaderTranspiler.Target.VULKAN) {
                    if (!hasBinding || !hasSet) {
                        errors.add(where + ": undefiniertes set/binding für " + storage + " " + symbol);
                        continue;
                    }
                    String key = "set=" + setMatcher.group(1) + ",binding=" + bindingMatcher.group(1);
                    String prev = bindingOwners.putIfAbsent(key, symbol);
                    if (prev != null && !prev.equals(symbol)) {
                        errors.add(where + ": Binding-Konflikt " + key + " zwischen " + prev + " und " + symbol);
                    }
                    declaredBindings.add(symbol);
                } else {
                    if (hasSet) {
                        errors.add(where + ": layout(set) ist in OpenGL Core nicht erlaubt (" + symbol + ")");
                    }
                    if (hasBinding) {
                        String key = "binding=" + bindingMatcher.group(1);
                        String prev = bindingOwners.putIfAbsent(key, symbol);
                        if (prev != null && !prev.equals(symbol)) {
                            errors.add(where + ": Binding-Konflikt " + key + " zwischen " + prev + " und " + symbol);
                        }
                        declaredBindings.add(symbol);
                    }
                }
            }

            if (stage.target() == ShaderTranspiler.Target.OPENGL_CORE) {
                Matcher pragmaMatcher = PRAGMA_LAYOUT_PATTERN.matcher(glsl);
                while (pragmaMatcher.find()) {
                    String symbol = pragmaMatcher.group(1);
                    String binding = pragmaMatcher.group(2);
                    String key = "binding=" + binding;
                    String prev = bindingOwners.putIfAbsent(key, symbol);
                    if (prev != null && !prev.equals(symbol)) {
                        errors.add(where + ": Pragma-Binding-Konflikt " + key + " zwischen "
                                + prev + " und " + symbol);
                    }
                    declaredBindings.add(symbol);
                }
            } else {
                String withoutComments = stripLineComments(glsl);
                Matcher bareMatcher = BARE_UNIFORM_PATTERN.matcher(withoutComments);
                while (bareMatcher.find()) {
                    String symbol = bareMatcher.group(2);
                    if (!declaredBindings.contains(symbol)) {
                        errors.add(where + ": loses Uniform ohne UBO/Binding: " + symbol);
                    }
                }
            }
        }
        return errors;
    }

    /**
     * Validiert alle übergebenen Programme über OpenGL Core und Vulkan sowie optional extern mit
     * {@code glslangValidator} und {@code spirv-val}.
     *
     * @param programs    zu prüfende Shader-Programme
     * @param useExternal {@code true}, um verfügbare externe Werkzeuge aufzurufen
     * @return vollständiger Prüfbericht
     */
    public static Report validatePrograms(List<ShaderTranspiler.ProgramSource> programs, boolean useExternal) {
        return validatePrograms(programs, useExternal ? ToolSet.detect().orElse(null) : null);
    }

    /**
     * Validiert alle übergebenen Programme mit einem explizit vorgegebenen {@link ToolSet} (oder {@code null} für
     * rein statische Prüfung).
     *
     * @param programs zu prüfende Shader-Programme
     * @param tools    optionale externe Werkzeuge (kann {@code null} sein)
     * @return vollständiger Prüfbericht
     */
    public static Report validatePrograms(List<ShaderTranspiler.ProgramSource> programs, ToolSet tools) {
        Objects.requireNonNull(programs, "programs must not be null");
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        int stagesValidated = 0;
        int externalValidated = 0;

        if (tools == null) {
            warnings.add("glslangValidator/spirv-val nicht im PATH — nur statischer GLSL-/Binding-Check");
        }

        for (ShaderTranspiler.ProgramSource program : programs) {
            for (ShaderTranspiler.Target target : ShaderTranspiler.Target.values()) {
                List<ShaderTranspiler.CompiledStage> compiled;
                try {
                    compiled = ShaderTranspiler.compile(program, target);
                } catch (IllegalArgumentException e) {
                    errors.add(program.name() + "/" + target + ": " + e.getMessage());
                    continue;
                }
                stagesValidated += compiled.size();
                errors.addAll(ShaderTranspiler.validate(compiled));
                errors.addAll(checkUniformBindings(compiled));

                if (tools != null) {
                    for (ShaderTranspiler.CompiledStage stage : compiled) {
                        List<String> extErrors = runExternalTools(tools, stage);
                        if (extErrors.isEmpty()) {
                            externalValidated++;
                        } else {
                            errors.addAll(extErrors);
                        }
                    }
                }
            }
        }
        return new Report(programs.size(), stagesValidated, externalValidated, tools != null, errors, warnings);
    }

    /**
     * Validiert eine einzelne übersetzte Stufe mit {@code glslangValidator} und (für Vulkan) {@code spirv-val}.
     *
     * @param tools externe Werkzeuge
     * @param stage übersetzte Shader-Stufe
     * @return Fehlermeldungen (leer = bestanden)
     */
    public static List<String> runExternalTools(ToolSet tools, ShaderTranspiler.CompiledStage stage) {
        Objects.requireNonNull(tools, "tools must not be null");
        Objects.requireNonNull(stage, "stage must not be null");
        List<String> errors = new ArrayList<>();
        String where = stage.name() + "/" + stage.stage().extension() + "/" + stage.target();
        Path dir;
        try {
            dir = Files.createTempDirectory("kagayaki-spirv-val-");
        } catch (IOException e) {
            return List.of(where + ": Temp-Verzeichnis nicht anlegbar: " + e.getMessage());
        }
        try {
            String ext = stage.stage().extension();
            Path src = dir.resolve(stage.name() + "." + ext);
            Files.writeString(src, stage.glsl(), StandardCharsets.UTF_8);

            if (stage.target() == ShaderTranspiler.Target.VULKAN) {
                Path spv = dir.resolve(stage.name() + "." + ext + ".spv");
                String glslangError = runCommand(List.of(
                        tools.glslangValidator().toString(),
                        "-V",
                        "--target-env", TARGET_ENV,
                        "-S", ext,
                        src.toString(),
                        "-o", spv.toString()
                ));
                if (glslangError != null) {
                    errors.add(where + " (glslangValidator): " + glslangError);
                    return errors;
                }
                String spirvError = runCommand(List.of(
                        tools.spirvVal().toString(),
                        "--target-env", TARGET_ENV,
                        spv.toString()
                ));
                if (spirvError != null) {
                    errors.add(where + " (spirv-val): " + spirvError);
                }
            } else {
                String glslangError = runCommand(List.of(
                        tools.glslangValidator().toString(),
                        "-S", ext,
                        src.toString()
                ));
                if (glslangError != null) {
                    errors.add(where + " (glslangValidator GL): " + glslangError);
                }
            }
        } catch (IOException e) {
            errors.add(where + ": Dateifehler: " + e.getMessage());
        } finally {
            deleteDirectory(dir);
        }
        return errors;
    }

    /**
     * CLI-Einstieg; beendet die JVM mit dem Rückgabe-Code von {@link #run(String[], PrintStream, PrintStream)}.
     *
     * @param args Argumente ({@code [--require-tools]})
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /**
     * Führt die Validierung aller Engine-Core-Shader programmatisch aus.
     *
     * @param args {@code [--require-tools]}
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return Exit-Code
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        boolean requireTools = false;
        for (String arg : args) {
            if ("--require-tools".equals(arg)) {
                requireTools = true;
            } else {
                err.println("Unbekannte Option: " + arg);
                return EXIT_USAGE_OR_TOOLS_MISSING;
            }
        }
        Optional<ToolSet> tools = ToolSet.detect();
        if (requireTools && tools.isEmpty()) {
            err.println("Erforderliche Werkzeuge fehlen im PATH: glslangValidator und/oder spirv-val");
            return EXIT_USAGE_OR_TOOLS_MISSING;
        }
        Report report = validatePrograms(ShaderTranspiler.engineCoreShaders(), tools.orElse(null));
        for (String warning : report.warnings()) {
            out.println("WARN " + warning);
        }
        for (String error : report.errors()) {
            err.println("FAIL " + error);
        }
        out.println(report.summary());
        return report.ok() ? EXIT_OK : EXIT_INVALID;
    }

    private static String stripLineComments(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (String line : text.split("\\R", -1)) {
            int idx = line.indexOf("//");
            out.append(idx >= 0 ? line.substring(0, idx) : line).append('\n');
        }
        return out.toString();
    }

    private static String runCommand(List<String> command) {
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (!process.waitFor(TOOL_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return "Timeout nach " + TOOL_TIMEOUT_SECONDS + " s";
            }
            if (process.exitValue() != 0) {
                return output.isEmpty() ? "Exit-Code " + process.exitValue() : output;
            }
            return null;
        } catch (IOException e) {
            return e.getMessage();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "Unterbrochen";
        }
    }

    private static Optional<Path> findExecutable(String tool) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isBlank()) {
            return Optional.empty();
        }
        for (String dir : pathEnv.split(File.pathSeparator)) {
            if (dir.isBlank()) {
                continue;
            }
            for (String suffix : new String[]{"", ".exe"}) {
                Path candidate = Path.of(dir, tool + suffix);
                if (Files.isExecutable(candidate) && Files.isRegularFile(candidate)) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    private static void deleteDirectory(Path dir) {
        try (var stream = Files.list(dir)) {
            for (Path entry : stream.toList()) {
                Files.deleteIfExists(entry);
            }
            Files.deleteIfExists(dir);
        } catch (IOException ignored) {
            // Best-effort-Aufräumen des temporären Arbeitsordners
        }
    }
}
