package de.swfdtf.graphics;

import de.swfdtf.math.JumpFloodSDF2D;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ShaderTranspiler} und {@link ShaderValidatorCli} ({@code #1426}).
 */
class ShaderTranspilerTest {

    private static final String UNIFIED_VERTEX = """
            #version 450 core
            layout(location = 0) in vec2 aPos;
            layout(location = 0) out vec2 vUv;
            layout(location = 1) flat out int vId;
            uniform mat4 uProjection;
            void main() {
                vUv = aPos;
                vId = gl_VertexID + gl_InstanceID;
                gl_Position = uProjection * vec4(aPos, 0.0, 1.0);
            }
            """;

    private static final String UNIFIED_FRAGMENT = """
            #version 450 core
            layout(location = 0) in vec2 vUv;
            layout(location = 1) flat in int vId;
            layout(binding = 3) uniform sampler2D uAtlas;
            uniform vec4 uTint;
            uniform float uWeights[4];
            layout(location = 0) out vec4 fragColor;
            void main() {
                fragColor = texture(uAtlas, vUv) * uTint * uWeights[vId & 3];
            }
            """;

    @Test
    void allEngineCoreShadersRoundTripLosslesslyForOpenGlAndVulkan() {
        List<ShaderTranspiler.ProgramSource> programs = ShaderTranspiler.engineCoreShaders();
        assertTrue(programs.size() >= 20, "Engine-Core-Shader: " + programs.size());
        int stages = 0;
        List<String> failures = new ArrayList<>();
        for (ShaderTranspiler.ProgramSource p : programs) {
            ShaderTranspiler.RoundTripReport report = ShaderTranspiler.roundTrip(p);
            failures.addAll(report.errors());
            stages += report.outputs().size();
        }
        assertEquals(List.of(), failures);
        System.out.printf("[#1426] %d Engine-Core-Programme, %d Stufen-Übersetzungen (OpenGL Core + Vulkan) "
                + "verlustfrei und deterministisch%n", programs.size(), stages);
    }

    @Test
    void cliValidatorExitsWithZeroForAllEngineCoreShadersInSeparateJvm() throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                ShaderValidatorCli.class.getName(), "--engine-core")
                .redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(120, TimeUnit.SECONDS), "CLI-Validator hängt");
        System.out.println("[#1426] CLI: " + output.lines().reduce((a, b) -> b).orElse("") + " (Exit "
                + process.exitValue() + ", " + System.getProperty("os.name") + ")");
        assertEquals(ShaderValidatorCli.EXIT_OK, process.exitValue(), output);
        assertTrue(output.contains("0 fehlerhaft"));
    }

    @Test
    void outputIsIndependentOfLineEndingsAndPlatform() {
        for (ShaderTranspiler.ProgramSource p : ShaderTranspiler.engineCoreShaders()) {
            List<ShaderTranspiler.StageSource> windows = new ArrayList<>();
            List<ShaderTranspiler.StageSource> classicMac = new ArrayList<>();
            for (ShaderTranspiler.StageSource s : p.stages()) {
                windows.add(new ShaderTranspiler.StageSource(s.name(), s.stage(), s.glsl().replace("\n", "\r\n")));
                classicMac.add(new ShaderTranspiler.StageSource(s.name(), s.stage(), s.glsl().replace("\n", "\r")));
            }
            for (ShaderTranspiler.Target target : ShaderTranspiler.Target.values()) {
                List<ShaderTranspiler.CompiledStage> unix = ShaderTranspiler.compile(p, target);
                List<ShaderTranspiler.CompiledStage> win =
                        ShaderTranspiler.compile(new ShaderTranspiler.ProgramSource(p.name(), windows), target);
                List<ShaderTranspiler.CompiledStage> mac =
                        ShaderTranspiler.compile(new ShaderTranspiler.ProgramSource(p.name(), classicMac), target);
                for (int i = 0; i < unix.size(); i++) {
                    assertEquals(unix.get(i).sha256(), win.get(i).sha256(), p.name() + " CRLF " + target);
                    assertEquals(unix.get(i).sha256(), mac.get(i).sha256(), p.name() + " CR " + target);
                    assertFalse(unix.get(i).glsl().contains("\r"));
                }
            }
        }
    }

    @Test
    void vulkanLoweringAddsBindingsLocationsGlobalsAndInstanceBaseAndUnifiesBack() {
        ShaderTranspiler.ProgramSource program = new ShaderTranspiler.ProgramSource("demo", List.of(
                new ShaderTranspiler.StageSource("demo", ShaderTranspiler.Stage.VERTEX, UNIFIED_VERTEX),
                new ShaderTranspiler.StageSource("demo", ShaderTranspiler.Stage.FRAGMENT, UNIFIED_FRAGMENT)));
        List<ShaderTranspiler.CompiledStage> vk = ShaderTranspiler.compile(program, ShaderTranspiler.Target.VULKAN);
        String vert = vk.get(0).glsl();
        String frag = vk.get(1).glsl();
        assertTrue(vert.startsWith("#version 460\n"), vert);
        assertTrue(vert.contains("gl_VertexIndex + (gl_InstanceIndex - gl_BaseInstance)"), vert);
        assertTrue(vert.contains("uniform KagayakiGlobalsVertex {"), vert);
        assertTrue(frag.contains("layout(binding = 3, set = 0) uniform sampler2D uAtlas;"), frag);
        assertTrue(frag.contains("float uWeights[4];"), frag);
        assertTrue(frag.contains("#pragma kagayaki_global uTint"), frag);
        assertEquals(List.of(), ShaderTranspiler.validate(vk));
        assertEquals(ShaderTranspiler.unify(UNIFIED_VERTEX), ShaderTranspiler.unify(vert));
        assertEquals(ShaderTranspiler.unify(UNIFIED_FRAGMENT), ShaderTranspiler.unify(frag));

        List<ShaderTranspiler.CompiledStage> gl = ShaderTranspiler.compile(program,
                ShaderTranspiler.Target.OPENGL_CORE);
        String glFrag = gl.get(1).glsl();
        assertTrue(glFrag.startsWith("#version 330 core\n"), glFrag);
        assertTrue(glFrag.contains("#pragma kagayaki_layout uAtlas binding 3 uniform"), glFrag);
        assertTrue(glFrag.contains("#pragma kagayaki_layout vUv location 0 in"), glFrag);
        assertTrue(glFrag.contains("layout(location = 0) out vec4 fragColor;"), "Fragment-Ausgang bleibt in 330");
        assertEquals(List.of(), ShaderTranspiler.validate(gl));
        assertEquals(ShaderTranspiler.unify(UNIFIED_FRAGMENT), ShaderTranspiler.unify(glFrag));
        assertTrue(ShaderTranspiler.roundTrip(program).ok());
    }

    @Test
    void computeAndInstancedShadersPickTheRequiredGlVersion() {
        ShaderTranspiler.CompiledStage jfa = ShaderTranspiler.compile(new ShaderTranspiler.StageSource("jfa",
                ShaderTranspiler.Stage.COMPUTE, JumpFloodSDF2D.JFA_STEP_COMPUTE_GLSL),
                ShaderTranspiler.Target.OPENGL_CORE);
        assertTrue(jfa.glsl().startsWith("#version 430 core\n"));
        ShaderTranspiler.CompiledStage jfaVk = ShaderTranspiler.compile(new ShaderTranspiler.StageSource("jfa",
                ShaderTranspiler.Stage.COMPUTE, JumpFloodSDF2D.JFA_STEP_COMPUTE_GLSL),
                ShaderTranspiler.Target.VULKAN);
        assertTrue(jfaVk.glsl().contains("layout(binding = 0, rg32i, set = 0) uniform readonly iimage2D uSeedsIn;"),
                jfaVk.glsl());
        ShaderTranspiler.CompiledStage mdi = ShaderTranspiler.compile(new ShaderTranspiler.StageSource("mdi",
                ShaderTranspiler.Stage.VERTEX, MultiDrawIndirectBatcher.VERTEX_SHADER_GLSL),
                ShaderTranspiler.Target.OPENGL_CORE);
        assertTrue(mdi.glsl().startsWith("#version 460 core\n"));
    }

    @Test
    void cliHandlesFilesVJavaBlocksErrorsAndUsage(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("glow.vert"), UNIFIED_VERTEX);
        Files.writeString(dir.resolve("glow.frag"), UNIFIED_FRAGMENT.replace("\n", "\r\n"));
        Files.writeString(dir.resolve("effects.vjava"), """
                label start:
                    "Hallo"
                define shader tint fragment @->{
                    #version 450 core
                    in vec2 vUv;
                    uniform vec4 uTint;
                    out vec4 fragColor;
                    void main() { fragColor = uTint * vec4(vUv, 0.0, 1.0); }
                }<<
                define shader ripple compute @->{
                    #version 450 core
                    layout(local_size_x = 16) in;
                    layout(std430, binding = 0) buffer Data { float values[]; };
                    void main() { values[gl_GlobalInvocationID.x] *= 0.5; }
                }<<
                """);
        assertEquals(2, ShaderTranspiler.parseVJavaShaders(Files.readString(dir.resolve("effects.vjava"))).size());
        Files.writeString(dir.resolve("broken.vert"), """
                #version 330 core
                layout(location = 0) in vec2 aPos;
                void main() { vec2 p = aPos; }
                """);

        assertEquals(ShaderValidatorCli.EXIT_OK, cli(dir.resolve("glow.vert"), dir.resolve("glow.frag"),
                dir.resolve("effects.vjava")));
        assertEquals(ShaderValidatorCli.EXIT_INVALID, cli(dir.resolve("broken.vert")));
        assertEquals(ShaderValidatorCli.EXIT_USAGE, run("--bogus"));
        assertEquals(ShaderValidatorCli.EXIT_USAGE, run());
        assertEquals(ShaderValidatorCli.EXIT_USAGE, cli(dir.resolve("missing.frag")));
    }

    private static int cli(Path... files) {
        String[] args = new String[files.length];
        for (int i = 0; i < files.length; i++) {
            args[i] = files[i].toString();
        }
        return run(args);
    }

    private static int run(String... args) {
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(sink, true, StandardCharsets.UTF_8);
        return ShaderValidatorCli.run(args, ps, ps);
    }

    @Test
    void externalToolchainIsOptional() {
        // Ohne glslc/spirv-cross im PATH bleibt die Referenz-Pipeline maßgeblich; mit Werkzeugen muss der
        // Vulkan-Ausgang von glslc akzeptiert werden.
        System.out.println("[#1426] glslc/spirv-cross verfügbar: "
                + ShaderTranspiler.ExternalToolchain.detect().isPresent());
        assertEquals(ShaderValidatorCli.EXIT_OK, run("--engine-core", "--external"));
    }
}
