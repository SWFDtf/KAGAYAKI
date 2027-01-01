package de.swfdtf.tools;

import de.swfdtf.graphics.ShaderTranspiler;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ShaderSpirvValidator} über alle Engine-Core-Shader und Backends ({@code #3244}).
 */
class ShaderSpirvValidatorTest {

    @Test
    void allEngineCoreShadersPassGlslLintAndUniformBindingChecksAcrossBackends() {
        List<ShaderTranspiler.ProgramSource> programs = ShaderTranspiler.engineCoreShaders();
        assertTrue(programs.size() >= 20,
                "Erwartet mindestens 20 Engine-Core-Programme, gefunden: " + programs.size());

        ShaderSpirvValidator.Report report = ShaderSpirvValidator.validatePrograms(programs, true);
        assertTrue(report.ok(), () -> "Shader-Fehler:\n" + String.join("\n", report.errors()));
        assertTrue(report.stagesValidated() >= 40, "Erwartet GL- und Vulkan-Stufen für alle Programme");
        if (report.toolsAvailable()) {
            assertEquals(report.stagesValidated(), report.externalValidated(),
                    "Alle Stufen müssen durch glslangValidator/spirv-val laufen");
        } else {
            assertFalse(report.warnings().isEmpty(), "Hinweis auf fehlende optionale Werkzeuge erwartet");
        }
    }

    @Test
    void detectsUndefinedAndConflictingVulkanUniformBindings() {
        ShaderTranspiler.CompiledStage missingSet = new ShaderTranspiler.CompiledStage(
                "bad", ShaderTranspiler.Stage.FRAGMENT, ShaderTranspiler.Target.VULKAN,
                """
                #version 450
                layout(binding = 0) uniform sampler2D uTex;
                layout(location = 0) out vec4 fragColor;
                void main() { fragColor = vec4(1.0); }
                """,
                "0".repeat(64));
        List<String> missingErrors = ShaderSpirvValidator.checkUniformBindings(List.of(missingSet));
        assertTrue(missingErrors.stream().anyMatch(e -> e.contains("undefiniertes set/binding")),
                missingErrors.toString());

        ShaderTranspiler.CompiledStage conflictVert = new ShaderTranspiler.CompiledStage(
                "dup", ShaderTranspiler.Stage.VERTEX, ShaderTranspiler.Target.VULKAN,
                """
                #version 450
                layout(binding = 0, set = 0, std140) uniform GlobalsA { mat4 uM; };
                void main() { gl_Position = vec4(0.0); }
                """,
                "0".repeat(64));
        ShaderTranspiler.CompiledStage conflictFrag = new ShaderTranspiler.CompiledStage(
                "dup", ShaderTranspiler.Stage.FRAGMENT, ShaderTranspiler.Target.VULKAN,
                """
                #version 450
                layout(binding = 0, set = 0) uniform sampler2D uTex;
                layout(location = 0) out vec4 fragColor;
                void main() { fragColor = vec4(1.0); }
                """,
                "0".repeat(64));
        List<String> conflictErrors = ShaderSpirvValidator.checkUniformBindings(
                List.of(conflictVert, conflictFrag));
        assertTrue(conflictErrors.stream().anyMatch(e -> e.contains("Binding-Konflikt")),
                conflictErrors.toString());
    }

    @Test
    void detectsBareLooseUniformInVulkanAndSetQualifierInOpenGlCore() {
        ShaderTranspiler.CompiledStage bareUniform = new ShaderTranspiler.CompiledStage(
                "loose", ShaderTranspiler.Stage.FRAGMENT, ShaderTranspiler.Target.VULKAN,
                """
                #version 450
                uniform vec4 uColor;
                layout(location = 0) out vec4 fragColor;
                void main() { fragColor = uColor; }
                """,
                "0".repeat(64));
        List<String> looseErrors = ShaderSpirvValidator.checkUniformBindings(List.of(bareUniform));
        assertTrue(looseErrors.stream().anyMatch(e -> e.contains("loses Uniform")), looseErrors.toString());

        ShaderTranspiler.CompiledStage glSet = new ShaderTranspiler.CompiledStage(
                "glset", ShaderTranspiler.Stage.FRAGMENT, ShaderTranspiler.Target.OPENGL_CORE,
                """
                #version 330 core
                layout(set = 0, binding = 0) uniform sampler2D uTex;
                layout(location = 0) out vec4 fragColor;
                void main() { fragColor = vec4(1.0); }
                """,
                "0".repeat(64));
        List<String> glErrors = ShaderSpirvValidator.checkUniformBindings(List.of(glSet));
        assertTrue(glErrors.stream().anyMatch(e -> e.contains("layout(set)")), glErrors.toString());
    }

    @Test
    void recognizesStorageQualifierAfterUniformInComputeShaders() {
        ShaderTranspiler.CompiledStage compute = new ShaderTranspiler.CompiledStage(
                "jfa", ShaderTranspiler.Stage.COMPUTE, ShaderTranspiler.Target.VULKAN,
                """
                #version 450
                layout(local_size_x = 8, local_size_y = 8) in;
                layout(binding = 0, rg32i, set = 0) uniform readonly iimage2D uSeedsIn;
                layout(binding = 0, rg32i, set = 0) uniform writeonly iimage2D uSeedsOut;
                void main() { }
                """,
                "0".repeat(64));
        List<String> errors = ShaderSpirvValidator.checkUniformBindings(List.of(compute));
        assertTrue(errors.stream().anyMatch(e -> e.contains("uSeedsIn") && e.contains("uSeedsOut")),
                errors.toString());
    }

    @Test
    void cliExitsZeroWithoutRequireToolsAndRejectsUnknownOption() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = ShaderSpirvValidator.run(
                new String[0],
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(ShaderSpirvValidator.EXIT_OK, exit, out + "\n" + err);
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("0 Fehler"));

        int badOpt = ShaderSpirvValidator.run(
                new String[]{"--unknown"},
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8),
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        assertEquals(ShaderSpirvValidator.EXIT_USAGE_OR_TOOLS_MISSING, badOpt);
    }

    @Test
    void buildGradleRegistersValidateShadersWithoutBreakingCheck() throws IOException {
        String gradle = Files.readString(Path.of("build.gradle"), StandardCharsets.UTF_8);
        assertTrue(gradle.contains("tasks.register('validateShaders'"), "validateShaders-Task fehlt");
        assertTrue(gradle.contains("de.swfdtf.tools.ShaderSpirvValidator"));
    }
}
