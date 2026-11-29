package de.swfdtf.graphics;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Kommandozeilen-Validator der Shader-Cross-Compiler-Pipeline ({@code #1426}).
 *
 * <p>Aufruf: {@code java -cp <classpath> de.swfdtf.graphics.ShaderValidatorCli [--engine-core] [--external]
 * [Dateien…]}. Dateien {@code name.vert|.frag|.comp|.glsl} mit gleichem Basisnamen bilden ein Programm;
 * {@code .vjava}-Dateien liefern {@code define shader}-Blöcke. Jedes Programm durchläuft
 * {@link ShaderTranspiler#roundTrip(ShaderTranspiler.ProgramSource)} für OpenGL Core und Vulkan; mit
 * {@code --external} werden die Vulkan-Ausgaben zusätzlich durch {@code glslc}/{@code spirv-cross} geschickt, sofern
 * verfügbar.</p>
 *
 * <p>Exit-Codes: {@code 0} alle Programme gültig und verlustfrei, {@code 1} mindestens ein Fehler,
 * {@code 2} Aufruf- oder Lesefehler.</p>
 */
public final class ShaderValidatorCli {

    /** Exit-Code: alles gültig. */
    public static final int EXIT_OK = 0;
    /** Exit-Code: Validierungs- oder Round-Trip-Fehler. */
    public static final int EXIT_INVALID = 1;
    /** Exit-Code: Aufruf- oder Lesefehler. */
    public static final int EXIT_USAGE = 2;

    private ShaderValidatorCli() {
    }

    /**
     * Einstiegspunkt; beendet die JVM mit dem Exit-Code von {@link #run(String[], PrintStream, PrintStream)}.
     *
     * @param args Argumente
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /**
     * Führt den Validator aus.
     *
     * @param args Argumente
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return Exit-Code
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        List<ShaderTranspiler.ProgramSource> programs = new ArrayList<>();
        Map<String, List<ShaderTranspiler.StageSource>> files = new LinkedHashMap<>();
        boolean external = false;
        try {
            for (String arg : args) {
                if (arg.equals("--engine-core")) {
                    programs.addAll(ShaderTranspiler.engineCoreShaders());
                } else if (arg.equals("--external")) {
                    external = true;
                } else if (arg.startsWith("--")) {
                    err.println("Unbekannte Option: " + arg);
                    return EXIT_USAGE;
                } else {
                    readFile(Path.of(arg), files, programs);
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            err.println("Fehler beim Lesen: " + e.getMessage());
            return EXIT_USAGE;
        }
        files.forEach((name, stages) -> programs.add(new ShaderTranspiler.ProgramSource(name, stages)));
        if (programs.isEmpty()) {
            err.println("Aufruf: ShaderValidatorCli [--engine-core] [--external] [Dateien...]");
            return EXIT_USAGE;
        }
        Optional<ShaderTranspiler.ExternalToolchain> toolchain =
                external ? ShaderTranspiler.ExternalToolchain.detect() : Optional.empty();
        if (external && toolchain.isEmpty()) {
            out.println("Hinweis: glslc/spirv-cross nicht im PATH — nur Referenz-Pipeline");
        }
        int failures = 0;
        int stages = 0;
        for (ShaderTranspiler.ProgramSource program : programs) {
            ShaderTranspiler.RoundTripReport report = ShaderTranspiler.roundTrip(program);
            List<String> errors = new ArrayList<>(report.errors());
            if (toolchain.isPresent() && report.ok()) {
                for (ShaderTranspiler.CompiledStage c : report.outputs()) {
                    if (c.target() == ShaderTranspiler.Target.VULKAN) {
                        try {
                            toolchain.get().crossCompile(c, 450);
                        } catch (IOException e) {
                            errors.add(c.name() + "/" + c.stage().extension() + ": " + e.getMessage());
                        }
                    }
                }
            }
            stages += report.outputs().size();
            if (errors.isEmpty()) {
                for (ShaderTranspiler.CompiledStage c : report.outputs()) {
                    out.printf(Locale.ROOT, "OK   %-22s %-4s %-11s %s%n", c.name(), c.stage().extension(),
                            c.target(), c.sha256().substring(0, 16));
                }
            } else {
                failures++;
                for (String e : errors) {
                    err.println("FAIL " + program.name() + ": " + e);
                }
            }
        }
        out.printf(Locale.ROOT, "%d Programme, %d übersetzte Stufen, %d fehlerhaft%n",
                programs.size(), stages, failures);
        return failures == 0 ? EXIT_OK : EXIT_INVALID;
    }

    private static void readFile(Path path, Map<String, List<ShaderTranspiler.StageSource>> files,
                                 List<ShaderTranspiler.ProgramSource> programs) throws IOException {
        String text = Files.readString(path, StandardCharsets.UTF_8);
        String fileName = path.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        String base = dot < 0 ? fileName : fileName.substring(0, dot);
        String ext = dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        ShaderTranspiler.Stage stage = switch (ext) {
            case "vjava" -> null;
            case "vert" -> ShaderTranspiler.Stage.VERTEX;
            case "frag" -> ShaderTranspiler.Stage.FRAGMENT;
            case "comp" -> ShaderTranspiler.Stage.COMPUTE;
            case "glsl" -> guessStage(text);
            default -> throw new IllegalArgumentException("Unbekannte Shader-Endung: " + fileName);
        };
        if (stage == null) {
            List<ShaderTranspiler.ProgramSource> found = ShaderTranspiler.parseVJavaShaders(text);
            if (found.isEmpty()) {
                throw new IllegalArgumentException("Keine 'define shader'-Blöcke in " + fileName);
            }
            programs.addAll(found);
            return;
        }
        files.computeIfAbsent(base, k -> new ArrayList<>()).add(new ShaderTranspiler.StageSource(base, stage, text));
    }

    private static ShaderTranspiler.Stage guessStage(String text) {
        if (text.contains("local_size_x")) {
            return ShaderTranspiler.Stage.COMPUTE;
        }
        return text.contains("gl_Position") ? ShaderTranspiler.Stage.VERTEX : ShaderTranspiler.Stage.FRAGMENT;
    }
}
