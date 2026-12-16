package de.swfdtf.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.ui.UiAccessibilityAuditRunner.Finding;
import de.swfdtf.ui.UiAccessibilityAuditRunner.Report;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #1851}: JSON-Audit mit Widget-Pfaden, Exit-Code 1 bei kritischen Verstößen (auch als Prozess). */
class UiAccessibilityAuditRunnerTest {

    private static final String BAD_SCREEN = """
            label start:
                return

            screen audit_bad():
                vbox:
                    id "column"
                    textbutton "Tiny":
                        id "tiny"
                        xsize 30
                        ysize 30
                    text "Dim":
                        color "#3a3f55"
                """;
    private static final String GOOD_SCREEN = """
            label start:
                return

            screen audit_good():
                vbox:
                    textbutton "Fine":
                        xsize 200
                        ysize 48
                    text "Bright" color "#f0f6fc"
            """;

    private static void project(Path dir, String script) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), script);
        ProjectDescriptor.save(dir, new ProjectDescriptor("Audit", "1.0.0", "t", "2D", 1920, 1080, "start",
                "deutsch", "ADV", "Kagayaki", ""));
    }

    private static Finding find(Report r, String rule, String pathPart) {
        return r.findings().stream().filter(f -> f.rule().equals(rule) && f.path().contains(pathPart))
                .findFirst().orElseThrow(() -> new AssertionError(rule + "/" + pathPart + " fehlt: "
                        + r.findings()));
    }

    @Test
    void auditReportsEachRuleWithWidgetPath() {
        VBox column = new VBox();
        column.setId("column");
        TextButton tiny = new TextButton("Tiny", null);
        tiny.setId("tiny");
        tiny.setPreferredSize(30.0f, 30.0f);
        TextButton fine = new TextButton("Fine", null);
        fine.setPreferredSize(200.0f, 48.0f);
        ImageButton unnamed = new ImageButton("a.png", "b.png", null);
        unnamed.setPreferredSize(48.0f, 48.0f);
        ImageButton named = new ImageButton("a.png", "b.png", null);
        named.setPreferredSize(48.0f, 48.0f);
        named.setTooltipText("Close");
        TextWidget dim = new TextWidget("Dim").setColorHex("#3a3f55");
        TextWidget bright = new TextWidget("Bright");
        TextWidget largeMid = new TextWidget("Large").setColorHex("#5a6070").setFontSize(30.0f);
        TextWidget smallMid = new TextWidget("Small").setColorHex("#5a6070").setFontSize(16.0f);
        for (UiNode n : List.of(tiny, fine, unnamed, named, dim, bright, largeMid, smallMid)) {
            column.addChild(n);
        }
        Screen screen = new Screen("audit_demo");
        screen.setRoot(column);

        Report report = UiAccessibilityAuditRunner.audit(screen, UiAccessibilityAuditRunner.Options.DEFAULT);

        Finding size = find(report, UiAccessibilityAuditRunner.RULE_TOUCH_TARGET, "TextButton[0]#tiny");
        assertEquals("audit_demo/VBox[0]#column/TextButton[0]#tiny", size.path());
        assertEquals(30.0, size.measured(), 0.01);
        assertEquals(UiAccessibilityAuditRunner.Severity.CRITICAL, size.severity());
        find(report, UiAccessibilityAuditRunner.RULE_NAME, "ImageButton[0]");
        assertTrue(report.findings().stream().noneMatch(f -> f.path().contains("ImageButton[1]")));
        assertEquals("audit_demo/VBox[0]#column/TextWidget[0]",
                find(report, UiAccessibilityAuditRunner.RULE_CONTRAST, "TextWidget[0]").path());
        assertTrue(find(report, UiAccessibilityAuditRunner.RULE_CONTRAST, "TextWidget[0]").measured() < 2.0);
        assertTrue(report.findings().stream().noneMatch(f -> f.path().contains("TextWidget[1]")));
        assertTrue(report.findings().stream().noneMatch(f -> f.path().contains("TextWidget[2]")),
                "großer Text: 3,06:1 genügt");
        find(report, UiAccessibilityAuditRunner.RULE_CONTRAST, "TextWidget[3]");
        assertTrue(report.findings().stream().noneMatch(f -> f.path().contains("TextButton[1]")));
        assertTrue(report.criticalCount() >= 4);
        JsonObject json = JsonParser.parseString(report.toJson()).getAsJsonObject();
        assertEquals(report.criticalCount(), json.getAsJsonObject("summary").get("critical").getAsLong());
        assertTrue(json.getAsJsonArray("findings").get(0).getAsJsonObject().has("path"));
    }

    @Test
    void cliWritesJsonAndExitsWithOneOnCriticalViolations(@TempDir Path dir) throws Exception {
        project(dir, BAD_SCREEN);
        Path out = dir.resolve("build/audit.json");
        ByteArrayOutputStream log = new ByteArrayOutputStream();
        String[] args = {"--project", dir.toString(), "--out", out.toString(), "--no-builtin"};
        int code = UiAccessibilityAuditRunner.run(args, new PrintStream(log), new PrintStream(log));
        assertEquals(1, code, log.toString(StandardCharsets.UTF_8));
        JsonArray findings = JsonParser.parseString(Files.readString(out)).getAsJsonObject()
                .getAsJsonArray("findings");
        String all = findings.toString();
        assertTrue(all.contains("audit_bad/VBox[0]#column/TextButton[0]#tiny"), all);
        assertTrue(all.contains("MIN_TOUCH_TARGET") && all.contains("TEXT_CONTRAST"), all);
    }

    @Test
    void cliExitsWithZeroWhenClean(@TempDir Path dir) throws Exception {
        project(dir, GOOD_SCREEN);
        Path out = dir.resolve("audit.json");
        ByteArrayOutputStream log = new ByteArrayOutputStream();
        String[] args = {"--project", dir.toString(), "--out", out.toString(), "--no-builtin"};
        int code = UiAccessibilityAuditRunner.run(args, new PrintStream(log), new PrintStream(log));
        assertEquals(0, code, Files.readString(out));
        assertEquals(0, JsonParser.parseString(Files.readString(out)).getAsJsonObject()
                .getAsJsonObject("summary").get("critical").getAsInt());
        assertEquals(2, UiAccessibilityAuditRunner.run(new String[]{"--bogus"}, new PrintStream(log),
                new PrintStream(log)));
    }

    @Test
    void realProcessExitCodeIsOneOnCriticalViolations(@TempDir Path dir) throws Exception {
        project(dir, BAD_SCREEN);
        Path out = dir.resolve("audit.json");
        Process p = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"), UiAccessibilityAuditRunner.class.getName(),
                "--project", dir.toString(), "--out", out.toString(), "--no-builtin")
                .redirectErrorStream(true).redirectOutput(dir.resolve("proc.log").toFile()).start();
        assertTrue(p.waitFor(90, TimeUnit.SECONDS), "CLI hängt");
        assertEquals(1, p.exitValue(), Files.readString(dir.resolve("proc.log")));
        assertTrue(Files.readString(out).contains("#tiny"));
    }
}
