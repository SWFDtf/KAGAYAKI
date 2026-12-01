package de.swfdtf.parser;

import de.swfdtf.core.AdaptiveTriggerProfile;
import de.swfdtf.core.InputActionStack;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für die {@code .vjava}-Input-Action-, Combo- und Trigger-Profil-DSL ({@code #2445}).
 */
class VJavaInputDslParserTest {

    @Test
    void parsesValidInputSetLayerComboAndTriggerProfileIntoRuntimeObjects(@TempDir Path tempDir) throws IOException {
        String script = """
                input_set Gameplay:
                    priority 10
                    consumes true
                    blocking false
                    action move_x : analog = axis:0
                    action light_punch = key:74, pad:2
                    action heavy_kick = key:75, pad:1

                input_set AimingLayer extends Gameplay:
                    priority 20
                    action zoom_fire = mouse:1, pad:5

                combo Hadouken:
                    sequence light_punch, heavy_kick
                    window_ms 220
                    triggers fire_ball

                trigger_profile BowTension:
                    trigger R2
                    mode weapon
                    start_zone 2
                    end_zone 6
                    force 7
                    action zoom_fire

                label start:
                    "Input ready."
                    return
                """;
        writeMinimalProject(tempDir, script);

        VJavaAst.ProjectAst project = ProjectScanner.scan(tempDir);
        assertEquals(4, project.inputDeclarations().size());

        VJavaLinter.LintReport report = VJavaLinter.lint(project);
        assertTrue(report.isClean(), "Erwartet 0 Fehler/Warnungen: " + report.issues());

        VJavaInputDslParser.CompiledInputConfig compiled =
                VJavaInputDslParser.compile(project.inputDeclarations());
        assertFalse(compiled.hasErrors());
        assertTrue(compiled.sets().containsKey("Gameplay"));
        assertTrue(compiled.layers().containsKey("AimingLayer"));
        assertEquals(1, compiled.combos().size());
        assertEquals(AdaptiveTriggerProfile.Mode.WEAPON, compiled.triggerProfiles().get("BowTension").mode());

        InputActionStack stack = new InputActionStack();
        stack.pushSet(compiled.sets().get("Gameplay"));
        stack.enableLayer(compiled.layers().get("AimingLayer"));
        InputActionStack.Resolution res = stack.resolve(InputActionStack.ControlReader.of(Map.of(
                "key:74", 1.0f,
                "mouse:1", 1.0f
        )));
        assertTrue(res.isActive("light_punch"));
        assertTrue(res.isActive("zoom_fire"));
    }

    @Test
    void detectsUndefinedActionNamesInComboAndTriggerProfileWithKgyInp104(@TempDir Path tempDir)
            throws IOException {
        String script = """
                input_set Base:
                    action jump = key:32

                combo BrokenCombo:
                    sequence jump, nonexistent_kick
                    window_ms 180

                trigger_profile BrokenTrigger:
                    trigger L2
                    mode feedback
                    start_zone 1
                    force 5
                    action missing_aim

                label start:
                    return
                """;
        writeMinimalProject(tempDir, script);

        VJavaLinter.LintReport report = VJavaLinter.lint(tempDir);
        assertTrue(report.hasErrors());
        List<VJavaLinter.LintIssue> inp104 = report.issues().stream()
                .filter(i -> VJavaInputDslParser.CODE_UNDEFINED_OR_CYCLE.equals(i.code()))
                .toList();
        assertEquals(2, inp104.size(), "Beide undefinierten Aktionen müssen KGY-INP-104 liefern: " + report.issues());
        assertTrue(inp104.stream().allMatch(i -> i.severity() == VJavaLinter.Severity.ERROR));
        assertTrue(inp104.stream().anyMatch(i -> i.message().contains("nonexistent_kick")));
        assertTrue(inp104.stream().anyMatch(i -> i.message().contains("missing_aim")));
    }

    @Test
    void detectsCircularActionLayerInheritanceWithKgyInp104(@TempDir Path tempDir) throws IOException {
        String script = """
                input_set LayerA extends LayerC:
                    action a = key:65

                input_set LayerB extends LayerA:
                    action b = key:66

                input_set LayerC extends LayerB:
                    action c = key:67

                input_set SelfLoop extends SelfLoop:
                    action s = key:83

                label start:
                    return
                """;
        writeMinimalProject(tempDir, script);

        VJavaLinter.LintReport report = VJavaLinter.lint(tempDir);
        assertTrue(report.hasErrors());
        List<VJavaLinter.LintIssue> cycles = report.issues().stream()
                .filter(i -> VJavaInputDslParser.CODE_UNDEFINED_OR_CYCLE.equals(i.code()))
                .toList();
        assertTrue(cycles.size() >= 2, "Erwartet Zyklusfehler für 3er-Zyklus und Selbstzyklus: " + cycles);
        assertTrue(cycles.stream().allMatch(i -> i.severity() == VJavaLinter.Severity.ERROR));
        assertNotNull(cycles.get(0).sourceFile());
        assertTrue(cycles.get(0).lineNumber() > 0);
    }

    @Test
    void validatesStaticAnalogDigitalTypesAndControlConflicts() {
        String script = """
                input_set BadTypes:
                    action aim_x : digital = axis:0
                    action trigger_btn : analog = key:32
                    action confirm = key:13
                    action attack = key:13
                """;
        List<VJavaInputDslParser.Diagnostic> diags =
                VJavaInputDslParser.validate(VJavaInputDslParser.parse("bad.vjava", script));
        assertEquals(2, diags.stream()
                .filter(d -> VJavaInputDslParser.CODE_TYPE_OR_RANGE.equals(d.code()))
                .count());
        assertEquals(1, diags.stream()
                .filter(d -> VJavaInputDslParser.CODE_CONTROL_CONFLICT.equals(d.code()))
                .count());
    }

    private static void writeMinimalProject(Path projectDir, String mainScript) throws IOException {
        ProjectDescriptor desc = ProjectDescriptor.createDefault("InputDslTest");
        ProjectDescriptor.save(projectDir, desc);
        Files.writeString(projectDir.resolve("main.vjava"), mainScript, StandardCharsets.UTF_8);
    }
}
