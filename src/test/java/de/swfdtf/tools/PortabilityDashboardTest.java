package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5545}: Das Dashboard aktualisiert sich nach jedem Build aus dem Quellbaum, und jeder
 * Befund verweist auf seine Quellzeile.
 */
class PortabilityDashboardTest {

    private static final String BAD_SOURCE = "class Main {\n    java.awt.Color farbe;\n}\n";
    private static final String GOOD_SOURCE = "class Main {\n    int zahl;\n}\n";

    @TempDir
    Path root;

    @Test
    void buildRefreshesIssuesAndLinksPointToSourceLine() throws IOException {
        Path source = root.resolve("Main.java");
        Files.writeString(source, BAD_SOURCE);
        PortabilityDashboard dashboard = new PortabilityDashboard();

        PortabilityDashboard.Snapshot first = dashboard.onBuild(root, PortabilityLinter.Target.WEB,
                PortabilityDashboard.BuildStatus.PASSED, 3, 0);
        assertEquals(1, first.buildCount());
        PortabilityDashboard.Row web = row(first, PortabilityLinter.Target.WEB);
        assertEquals(PortabilityDashboard.BuildStatus.PASSED, web.build());
        assertEquals(1, web.issues().size(), "java.awt-Verwendung muss als offener Befund erscheinen");
        PortabilityDashboard.SourceLink link = web.issues().get(0).source();
        assertEquals(2, link.line(), "Verweis muss auf die Quellzeile zeigen");
        assertEquals(source.toAbsolutePath().normalize().toString(), link.file());
        assertTrue(PortabilityDashboard.render(first).stream()
                .anyMatch(line -> line.contains(source.toAbsolutePath().normalize() + ":2")));

        Files.writeString(source, GOOD_SOURCE);
        PortabilityDashboard.Snapshot second = dashboard.onBuild(root, PortabilityLinter.Target.WEB,
                PortabilityDashboard.BuildStatus.FAILED, 2, 1);
        assertEquals(2, second.buildCount());
        PortabilityDashboard.Row afterFix = row(second, PortabilityLinter.Target.WEB);
        assertEquals(PortabilityDashboard.BuildStatus.FAILED, afterFix.build());
        assertEquals(0, afterFix.issues().size(), "nach der Korrektur darf kein Befund mehr offen sein");
        assertEquals(2, afterFix.testsPassed());
        assertEquals(1, afterFix.testsFailed());
    }

    @Test
    void targetWithoutBuildStaysNotBuilt() throws IOException {
        Files.writeString(root.resolve("Main.java"), BAD_SOURCE);
        PortabilityDashboard dashboard = new PortabilityDashboard();
        dashboard.onBuild(root, PortabilityLinter.Target.WEB, PortabilityDashboard.BuildStatus.PASSED, 1, 0);

        PortabilityDashboard.Snapshot snapshot = dashboard.snapshot();
        assertEquals(PortabilityDashboard.BuildStatus.NOT_BUILT,
                row(snapshot, PortabilityLinter.Target.ANDROID).build());
        assertEquals(PortabilityLinter.Target.values().length, snapshot.rows().size());
    }

    private static PortabilityDashboard.Row row(PortabilityDashboard.Snapshot snapshot,
                                                PortabilityLinter.Target target) {
        List<PortabilityDashboard.Row> rows = snapshot.rows();
        return rows.stream().filter(r -> r.target() == target).findFirst().orElseThrow();
    }
}
