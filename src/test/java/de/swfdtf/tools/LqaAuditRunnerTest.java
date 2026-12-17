package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LqaAuditRunnerTest {

    private static final String TBX = """
            <?xml version="1.0" encoding="UTF-8"?>
            <martif type="TBX"><text><body>
              <termEntry id="sword">
                <langSet xml:lang="en">
                  <tig><term>sword</term></tig>
                  <tig><term>blade</term><termNote type="administrativeStatus">deprecatedTerm-admn-sts</termNote></tig>
                </langSet>
              </termEntry>
            </body></text></martif>
            """;

    private static Path project(Path dir, String translation) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), """
                label start:
                    "Der Held nimmt das Schwert."
                    return
                """);
        Files.createDirectories(dir.resolve("tl"));
        Files.writeString(dir.resolve("tl/english.vjava"), "translate english strings:\n"
                + "    old \"{b}Der Held{/b} nimmt das Schwert von [name].\"\n"
                + "    new \"" + translation + "\"\n");
        Files.writeString(dir.resolve("glossary.tbx"), TBX);
        Files.writeString(dir.resolve(LqaAuditRunner.CONFIG_FILE), "{\"glossary\":\"glossary.tbx\"}");
        return dir;
    }

    @Test
    void aggregatesAllChecksIntoWeightedMqmCategories() {
        LqaAuditRunner runner = new LqaAuditRunner(98.0, 1.3, null, Map.of(LqaAuditRunner.Category.DESIGN, 2.0));
        LqaAuditRunner.Report report = runner.audit(List.of(
                new LqaAuditRunner.Segment("a", "{b}Hallo{/b} [name]", "Hello [name]", false),
                new LqaAuditRunner.Segment("b", "Kurz", "A very much longer translation than before", false),
                new LqaAuditRunner.Segment("c", "Ja", "Yes", true),
                new LqaAuditRunner.Segment("d", "Nein", "<script>no  no</script>", false)));
        // Tag-Mismatch (a) major 5, zu lang (b, d) je minor 1; Kategoriegewicht 2.
        assertEquals(14.0, report.penalties().get(LqaAuditRunner.Category.DESIGN), 1e-9);
        assertTrue(report.penalties().get(LqaAuditRunner.Category.ACCURACY) >= 5.0);
        assertTrue(report.penalties().get(LqaAuditRunner.Category.FLUENCY) > 0);
        assertFalse(report.passed());
        assertFalse(report.toHtml().contains("<script>"));
    }

    @Test
    void thresholdIsConfigurable() {
        List<LqaAuditRunner.Segment> segments = new ArrayList<>();
        // 100 Quellwörter, ein minor-Befund = 99,0; zwei major = 89,0.
        for (int i = 0; i < 99; i++) {
            segments.add(new LqaAuditRunner.Segment("s" + i, "Wort", "word", false));
        }
        segments.add(new LqaAuditRunner.Segment("x", "Wort", "word  word", false));
        assertEquals(99.0, new LqaAuditRunner(98.0, 3, null, Map.of()).audit(segments).score(), 1e-9);
        assertTrue(new LqaAuditRunner(99.0, 3, null, Map.of()).audit(segments).passed());
        assertFalse(new LqaAuditRunner(99.5, 3, null, Map.of()).audit(segments).passed());
    }

    @Test
    void releaseBuildIsBlockedBelowThresholdAndReportsAreWritten(@TempDir Path dir) throws IOException {
        Path project = project(Files.createDirectories(dir.resolve("game")), "The hero takes the blade.");
        Path out = dir.resolve("dist");

        IllegalStateException blocked = assertThrows(IllegalStateException.class,
                () -> StandaloneBuilder.build(project, out, null));

        assertTrue(blocked.getMessage().contains("LQA"), blocked.getMessage());
        assertFalse(Files.exists(out.resolve("game.vpak")), "nichts gepackt");
        JsonObject json = JsonParser.parseString(Files.readString(out.resolve("lqa-report.json"))).getAsJsonObject();
        assertFalse(json.get("passed").getAsBoolean());
        assertEquals(4, json.getAsJsonObject("penalties").size());
        assertTrue(json.getAsJsonObject("penalties").get("TERMINOLOGY").getAsDouble() > 0, json.toString());
        assertTrue(json.getAsJsonObject("penalties").get("DESIGN").getAsDouble() > 0, json.toString());
        assertTrue(Files.readString(out.resolve("lqa-report.html")).startsWith("<!DOCTYPE html>"));
    }

    @Test
    void projectThresholdFromLqaJsonDecidesTheReleaseBuild(@TempDir Path dir) throws IOException {
        Path project = project(Files.createDirectories(dir.resolve("game")),
                "{b}The hero{/b} takes the sword from [name] now  now.");
        assertThrows(IllegalStateException.class, () -> StandaloneBuilder.build(project, dir.resolve("a"), null));
        Files.writeString(project.resolve(LqaAuditRunner.CONFIG_FILE), "{\"threshold\":50}");
        StandaloneBuilder.build(project, dir.resolve("b"), null);
        assertTrue(Files.exists(dir.resolve("b").resolve("game.vpak")));
    }

    @Test
    void releaseBuildPassesAboveThresholdAndFuzzyPoEntriesCount(@TempDir Path dir) throws IOException {
        Path project = project(Files.createDirectories(dir.resolve("game")),
                "{b}The hero{/b} takes the sword from [name].");
        StandaloneBuilder.build(project, dir.resolve("dist"), null);
        assertTrue(Files.exists(dir.resolve("dist").resolve("game.vpak")));

        Files.writeString(project.resolve("tl/en.po"), "#, fuzzy\nmsgid \"{b}Der Held{/b} nimmt das Schwert \"\n"
                + "\"von [name].\"\nmsgstr \"x\"\n");
        LqaAuditRunner.Report report = LqaAuditRunner.auditProject(project);
        assertEquals("fuzzy-unreviewed", report.issues().get(0).check(), report.issues().toString());
    }
}
