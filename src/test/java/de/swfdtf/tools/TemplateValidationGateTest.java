package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3027}: Das Gate besteht alle offiziellen Vorlagen und schlägt bei der absichtlich
 * defekten Testvorlage mit Exit-Code {@code 2} unter Angabe der exakten Prüfstufe fehl.
 */
class TemplateValidationGateTest {

    private static final Path DEFECT = Path.of("src/test/resources/templates/defekte_vorlage");

    @ParameterizedTest
    @EnumSource(ProjectTemplateGenerator.TemplateType.class)
    void officialTemplatesPassAllSixStages(ProjectTemplateGenerator.TemplateType type, @TempDir Path dir)
            throws Exception {
        Path root = OfficialTemplateCatalog.materialize(type, dir.resolve("t"));
        TemplateValidationGate.GateResult result = new TemplateValidationGate().validate(root);
        assertTrue(result.passed(), type + ": " + result.outcomes());
        assertEquals(List.of(TemplateValidationGate.Stage.values()),
                result.outcomes().stream().map(TemplateValidationGate.StageOutcome::stage).toList());
    }

    @Test
    void defectiveFixtureFailsAtLintStageWithExitCodeTwo() {
        TemplateValidationGate.GateResult result = new TemplateValidationGate().validate(DEFECT);
        assertEquals(TemplateValidationGate.Stage.LINT, result.failedStage().orElseThrow());

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int code = TemplateValidationGate.runCli(new String[] {DEFECT.toString()},
                new PrintStream(buffer, true, StandardCharsets.UTF_8));
        String output = buffer.toString(StandardCharsets.UTF_8);
        assertEquals(2, code);
        assertTrue(output.contains("FAILED defekte_vorlage stage=LINT"), output);
        assertTrue(output.contains("label_das_es_nicht_gibt"), output);
    }

    @Test
    void cliProcessExitsWithCodeTwoAndReportsStage() throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                TemplateValidationGate.class.getName(), DEFECT.toAbsolutePath().toString())
                .redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(120, TimeUnit.SECONDS));
        assertEquals(2, process.exitValue(), output);
        assertTrue(output.contains("stage=LINT"), output);
    }

    @Test
    void eachEarlierStageIsReportedExactly(@TempDir Path dir) throws Exception {
        Path manifestBroken = OfficialTemplateCatalog.materialize(ProjectTemplateGenerator.TemplateType.MINIMAL,
                dir.resolve("manifest"));
        Files.writeString(manifestBroken.resolve(TemplateManifest.FILE_NAME), "{\"schema\":\"kagayaki.template/v2\"}");
        TemplateValidationGate.GateResult manifest = new TemplateValidationGate().validate(manifestBroken);
        assertEquals(TemplateValidationGate.Stage.MANIFEST, manifest.failedStage().orElseThrow());
        assertTrue(manifest.outcomes().get(0).message().contains("TMPL_SCHEMA_001"));

        Path budgetBroken = OfficialTemplateCatalog.materialize(ProjectTemplateGenerator.TemplateType.MINIMAL,
                dir.resolve("budget"));
        TemplateManifest base = OfficialTemplateCatalog.manifestFor(ProjectTemplateGenerator.TemplateType.MINIMAL);
        new TemplateManifest(base.schema(), base.id(), base.name(), base.engineMinVersion(), base.genre(),
                base.modules(), base.inputMaps(), new TemplateManifest.AssetBudget(10, 10, 10, 1), base.bot())
                .writeTo(budgetBroken);
        TemplateValidationGate.GateResult budget = new TemplateValidationGate().validate(budgetBroken);
        assertEquals(TemplateValidationGate.Stage.ASSET_BUDGET, budget.failedStage().orElseThrow());

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int code = TemplateValidationGate.runCli(new String[] {"--official", "--work", dir.resolve("all").toString(),
            budgetBroken.toString()}, new PrintStream(buffer, true, StandardCharsets.UTF_8));
        String output = buffer.toString(StandardCharsets.UTF_8);
        assertEquals(2, code, output);
        assertTrue(output.contains("stage=ASSET_BUDGET"), output);
        int official = ProjectTemplateGenerator.TemplateType.values().length;
        assertTrue(output.contains(official + "/" + (official + 1) + " bestanden"), output);
        assertEquals(1, TemplateValidationGate.runCli(new String[0],
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8)));
    }
}
