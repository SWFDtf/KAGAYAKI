package de.swfdtf.tools;

import de.swfdtf.tools.CycloneDxSbomGenerator.Component;
import de.swfdtf.tools.DependencyCveAudit.Result;
import de.swfdtf.tools.DependencyCveAudit.Suppression;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt den Mechanismus von {@code #3250} (Build scheitert deterministisch bei bekannter Schwachstelle mit CVSS
 * {@code >= 7.0} ohne dokumentierte Suppression) an einem <em>synthetischen</em> Spiegel. Echte NVD-Daten liegen im
 * Repository nicht vor; das Ziel ist deshalb nur teilweise erfüllt.
 */
class DependencyCveAuditTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);

    private static final String MIRROR = """
            {"schema": "kagayaki.cve-mirror/v1", "entries": [
              {"cve": "CVE-2099-0001", "cvss": 9.8, "affected": [
                {"group": "com.google.code.gson", "name": "gson", "versionEndExcluding": "2.12.0"}]},
              {"cve": "CVE-2099-0002", "cvss": 6.9, "affected": [
                {"group": "org.joml", "name": "joml", "versionEndIncluding": "1.10.8"}]},
              {"cve": "CVE-2099-0003", "cvss": 8.1, "affected": [
                {"group": "org.lwjgl", "name": "lwjgl-openal", "classifier": "natives-macos-arm64",
                 "versionStartIncluding": "3.3.0", "versionEndIncluding": "3.3.6"}]},
              {"cve": "CVE-2099-0004", "cvss": 9.0, "affected": [
                {"group": "com.google.code.gson", "name": "gson", "versionStartIncluding": "3.0"}]},
              {"cve": "CVE-2099-0005", "cvss": 7.0, "affected": [
                {"group": "org.joml", "name": "joml", "versionStartExcluding": "1.10.7"}]}
            ]}""";

    private static List<Component> components() {
        return List.of(
                new Component("com.google.code.gson", "gson", "2.11.0", "", "00", "Apache-2.0"),
                new Component("org.joml", "joml", "1.10.8", "", "11", "MIT"),
                new Component("org.lwjgl", "lwjgl-openal", "3.3.6", "natives-macos-arm64", "22", "BSD-3-Clause"),
                new Component("org.lwjgl", "lwjgl-openal", "3.3.6", "", "33", "BSD-3-Clause"));
    }

    private static Suppression suppress(String cve, String coordinate, LocalDate expires) {
        return new Suppression(cve, coordinate, "Begründung: nicht erreichbar", expires);
    }

    @Test
    void failsOnKnownCriticalCvesAboveTheThresholdIncludingNativeLibraries() {
        var mirror = DependencyCveAudit.parseMirror(MIRROR);
        Result r = DependencyCveAudit.audit(components(), mirror, List.of(), 7.0, TODAY);

        assertFalse(r.passed());
        assertEquals(List.of("CVE-2099-0001", "CVE-2099-0003", "CVE-2099-0005"),
                r.failing().stream().map(DependencyCveAudit.Finding::cve).toList());
        assertTrue(r.failing().get(1).purl().contains("classifier=natives-macos-arm64"),
                "Native Bibliothek wird über ihren Classifier erkannt");
        assertEquals(List.of("CVE-2099-0002"), r.belowLimit().stream().map(DependencyCveAudit.Finding::cve).toList());
        assertEquals(4, r.checked());
    }

    @Test
    void thresholdIsInclusiveAtSevenPointZero() {
        var mirror = DependencyCveAudit.parseMirror(MIRROR);
        Result r = DependencyCveAudit.audit(components(), mirror, List.of(), 7.0, TODAY);
        assertTrue(r.failing().stream().anyMatch(f -> f.cve().equals("CVE-2099-0005") && f.cvss() == 7.0));
        assertTrue(r.belowLimit().stream().anyMatch(f -> f.cve().equals("CVE-2099-0002") && f.cvss() == 6.9));
    }

    @Test
    void resultIsDeterministicRegardlessOfInputOrder() {
        var mirror = DependencyCveAudit.parseMirror(MIRROR);
        Result first = DependencyCveAudit.audit(components(), mirror, List.of(), 7.0, TODAY);
        Random rnd = new Random(3250);
        for (int i = 0; i < 50; i++) {
            List<Component> shuffled = new ArrayList<>(components());
            Collections.shuffle(shuffled, rnd);
            List<DependencyCveAudit.Vulnerability> shuffledMirror = new ArrayList<>(mirror);
            Collections.shuffle(shuffledMirror, rnd);
            assertEquals(first, DependencyCveAudit.audit(shuffled, shuffledMirror, List.of(), 7.0, TODAY));
        }
    }

    @Test
    void documentedSuppressionsPassTheBuildButExpiredOnesDoNot() {
        var mirror = DependencyCveAudit.parseMirror(MIRROR);
        List<Suppression> all = List.of(
                suppress("CVE-2099-0001", "com.google.code.gson:gson", null),
                suppress("CVE-2099-0003", "org.lwjgl:lwjgl-openal", TODAY),
                suppress("cve-2099-0005", "org.joml:joml", LocalDate.of(2027, 1, 31)));
        Result covered = DependencyCveAudit.audit(components(), mirror, all, 7.0, TODAY);
        assertTrue(covered.passed(), "alle drei gedeckt: " + covered.failing());
        assertEquals(3, covered.suppressed().size());

        Result expired = DependencyCveAudit.audit(components(), mirror, all, 7.0, TODAY.plusDays(1));
        assertEquals(List.of("CVE-2099-0003"),
                expired.failing().stream().map(DependencyCveAudit.Finding::cve).toList(),
                "am Tag nach dem Ablauf greift die Suppression nicht mehr");

        Result wrongComponent = DependencyCveAudit.audit(components(), mirror,
                List.of(suppress("CVE-2099-0001", "org.joml:joml", null)), 7.0, TODAY);
        assertTrue(wrongComponent.failing().stream().anyMatch(f -> f.cve().equals("CVE-2099-0001")));
    }

    @Test
    void suppressionsNeedAReasonAndMirrorsNeedTheRightSchema() {
        assertThrows(IllegalArgumentException.class, () -> new Suppression("CVE-1", "a:b", " ", null));
        assertThrows(IllegalArgumentException.class, () -> DependencyCveAudit.parseSuppressions(
                "{\"schema\":\"kagayaki.cve-suppressions/v1\",\"suppressions\":[{\"cve\":\"CVE-1\","
                        + "\"coordinate\":\"a:b\"}]}"));
        assertThrows(IllegalArgumentException.class, () -> DependencyCveAudit.parseMirror("{\"schema\":\"x\"}"));
        assertThrows(IllegalArgumentException.class, () -> DependencyCveAudit.parseMirror(
                "{\"schema\":\"kagayaki.cve-mirror/v1\",\"entries\":[{\"cve\":\"CVE-1\",\"cvss\":11,"
                        + "\"affected\":[]}]}"));
        assertEquals(1, DependencyCveAudit.parseSuppressions("{\"schema\":\"kagayaki.cve-suppressions/v1\","
                + "\"suppressions\":[{\"cve\":\"CVE-1\",\"coordinate\":\"a:b\",\"reason\":\"r\","
                + "\"expires\":\"2027-01-01\"}]}").size());
    }

    @Test
    void versionsAreComparedNumerically() {
        assertTrue(DependencyCveAudit.compareVersions("2.10.0", "2.9.9") > 0);
        assertEquals(0, DependencyCveAudit.compareVersions("3.3.6", "3.3.6.0"));
        assertTrue(DependencyCveAudit.compareVersions("1.10.8", "1.10.10") < 0);
    }

    private static Path jar(Path cache, String group, String name, String version) throws IOException {
        Path dir = cache.resolve("files-2.1").resolve(group).resolve(name).resolve(version).resolve("abc123");
        Files.createDirectories(dir);
        Path jar = dir.resolve(name + "-" + version + ".jar");
        Files.write(jar, new byte[] {1, 2, 3});
        return jar;
    }

    private static int run(ByteArrayOutputStream buffer, String... args) {
        return DependencyCveAudit.run(args, new PrintStream(buffer, true, StandardCharsets.UTF_8), TODAY);
    }

    @Test
    void commandLineExitsWithTwoOnUncoveredCveAndZeroOnceDocumented(@TempDir Path dir) throws IOException {
        Path mirror = dir.resolve("mirror.json");
        Files.writeString(mirror, MIRROR);
        Path gson = jar(dir, "com.google.code.gson", "gson", "2.11.0");
        Path joml = jar(dir, "org.joml", "joml", "1.10.8");
        Path suppressions = dir.resolve("suppressions.json");
        Files.writeString(suppressions, """
                {"schema": "kagayaki.cve-suppressions/v1", "suppressions": [
                  {"cve": "CVE-2099-0001", "coordinate": "com.google.code.gson:gson", "reason": "nur Test"},
                  {"cve": "CVE-2099-0005", "coordinate": "org.joml:joml", "reason": "nur Test"}]}""");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertEquals(2, run(out, mirror.toString(), "-", gson.toString(), joml.toString()));
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("FEHLER CVE-2099-0001"));
        out.reset();
        assertEquals(0, run(out, mirror.toString(), suppressions.toString(), gson.toString(), joml.toString()));
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("unterdrückt CVE-2099-0001"));
        out.reset();
        assertEquals(1, run(out, mirror.toString()), "zu wenige Argumente");
        assertEquals(1, run(out, dir.resolve("fehlt.json").toString(), "-", gson.toString()));
    }
}
