package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link PitestBudgetGate} und die PITest-Gradle-Integration ({@code #3227}).
 */
class PitestBudgetGateTest {

    @TempDir
    Path tempDir;

    @Test
    void parsesPitestXmlAndPassesWhenCoreAndStateMeet85PercentBudget() throws IOException {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <mutations partial="true">
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.core.FrameClock</mutatedClass></mutation>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.core.FrameClock</mutatedClass></mutation>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.core.FrameClock</mutatedClass></mutation>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.core.FrameClock</mutatedClass></mutation>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.core.FrameClock</mutatedClass></mutation>
                  <mutation detected="true" status="TIMED_OUT">
                    <mutatedClass>de.swfdtf.core.FrameLinearArena$1</mutatedClass></mutation>
                  <mutation detected="false" status="SURVIVED">
                    <mutatedClass>de.swfdtf.core.FrameLinearArena</mutatedClass></mutation>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.state.Hkdf</mutatedClass></mutation>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.state.Hkdf</mutatedClass></mutation>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.state.Hkdf</mutatedClass></mutation>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.state.Hkdf</mutatedClass></mutation>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.state.RevertableList</mutatedClass></mutation>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.state.RevertableList</mutatedClass></mutation>
                  <mutation detected="false" status="NO_COVERAGE">
                    <mutatedClass>de.swfdtf.state.RevertableList</mutatedClass></mutation>
                  <mutation detected="false" status="NON_VIABLE">
                    <mutatedClass>de.swfdtf.state.RevertableList</mutatedClass></mutation>
                </mutations>
                """;
        Path xmlFile = tempDir.resolve("mutations.xml");
        Files.writeString(xmlFile, xml, StandardCharsets.UTF_8);

        Map<String, PitestBudgetGate.PackageStats> stats = PitestBudgetGate.parseReport(xmlFile);
        assertEquals(6, stats.get("de.swfdtf.core").killed());
        assertEquals(1, stats.get("de.swfdtf.core").survived());
        assertEquals(0, stats.get("de.swfdtf.core").noCoverage());
        assertEquals(6, stats.get("de.swfdtf.state").killed());
        assertEquals(1, stats.get("de.swfdtf.state").noCoverage());
        assertEquals(7, stats.get("de.swfdtf.state").total());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = PitestBudgetGate.run(
                new String[]{"--xml", xmlFile.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(PitestBudgetGate.EXIT_OK, exit, out + "\n" + err);
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("BESTANDEN"));
    }

    @Test
    void blocksBuildWhenAnyPackageMissesBudgetOrIsMissing() throws IOException {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <mutations>
                  <mutation detected="true" status="KILLED">
                    <mutatedClass>de.swfdtf.core.FrameClock</mutatedClass></mutation>
                  <mutation detected="false" status="SURVIVED">
                    <mutatedClass>de.swfdtf.core.FrameClock</mutatedClass></mutation>
                </mutations>
                """;
        Path xmlFile = tempDir.resolve("mutations.xml");
        Files.writeString(xmlFile, xml, StandardCharsets.UTF_8);

        Map<String, PitestBudgetGate.PackageStats> stats = PitestBudgetGate.parseReport(xmlFile);
        PitestBudgetGate.GateResult result = PitestBudgetGate.evaluate(stats, PitestBudgetGate.DEFAULT_BUDGETS);
        assertEquals(PitestBudgetGate.EXIT_BUDGET_FAILED, result.exitCode());
        assertEquals(List.of("de.swfdtf.core", "de.swfdtf.state"), result.failingPackages());
        assertTrue(result.describe().contains("FEHLGESCHLAGEN"));
    }

    @Test
    void rejectsXxeDoctypeInMutationsXml() throws IOException {
        String xxe = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
                <mutations><mutation status="KILLED"><mutatedClass>&xxe;</mutatedClass></mutation></mutations>
                """;
        Path xmlFile = tempDir.resolve("xxe.xml");
        Files.writeString(xmlFile, xxe, StandardCharsets.UTF_8);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = PitestBudgetGate.run(
                new String[]{"--xml", xmlFile.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(PitestBudgetGate.EXIT_USAGE, exit);
    }

    @Test
    void incrementalSelectionMapsChangedSourcesAndTests() {
        List<String> configured = List.of(
                "de.swfdtf.core.FrameClock",
                "de.swfdtf.core.FrameLinearArena",
                "de.swfdtf.state.Hkdf",
                "de.swfdtf.state.RevertableList"
        );
        List<String> changed = List.of(
                "src/main/java/de/swfdtf/state/Hkdf.java",
                "src/test/java/de/swfdtf/core/FrameLinearArenaTest.java",
                "docs/README.md"
        );
        assertEquals(
                List.of("de.swfdtf.core.FrameLinearArena", "de.swfdtf.state.Hkdf"),
                PitestBudgetGate.selectChangedTargets(changed, configured));
    }

    @Test
    void buildGradleConfiguresPitestPluginWithJunit5IncrementalAndGateTask() throws IOException {
        String gradle = Files.readString(Path.of("build.gradle"), StandardCharsets.UTF_8);
        assertTrue(gradle.contains("id 'info.solidsoft.pitest'"), "PITest-Gradle-Plugin fehlt");
        assertTrue(gradle.contains("junit5PluginVersion"), "pitest-junit5-plugin fehlt");
        assertTrue(gradle.contains("enableDefaultIncrementalAnalysis = true"), "inkrementelle PITest-Analyse fehlt");
        assertTrue(gradle.contains("mutationThreshold = 85"), "Mutations-Schwellwert 85 fehlt");
        assertTrue(gradle.contains("tasks.register('pitestGate'"), "pitestGate-Task fehlt");
        assertFalse(gradle.contains("PitestBudgetGate.java"));
    }
}
