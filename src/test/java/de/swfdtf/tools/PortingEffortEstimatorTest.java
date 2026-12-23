package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt das Akzeptanzkriterium von {@code #5599}: der Bericht listet für ein Testprojekt die blockierenden Befunde
 * je Zielplattform.
 */
class PortingEffortEstimatorTest {

    @TempDir
    Path project;

    @Test
    void reportListsBlockingFindingsPerPlatformForTestProject() throws IOException {
        Path source = Files.createDirectories(project.resolve("src"));
        Files.writeString(source.resolve("Main.java"), """
                package demo;
                import java.awt.Graphics;
                public class Main {
                    void load() throws Exception { Class.forName("demo.Plugin"); }
                }
                """);
        Path assets = Files.createDirectories(project.resolve("assets"));
        Files.write(assets.resolve("native.dll"), new byte[] {1});
        Files.write(assets.resolve("libcore.so"), new byte[] {1});
        Files.write(assets.resolve("cover.png"), new byte[] {1});
        Path plugins = Files.createDirectories(project.resolve("plugins"));
        Files.write(plugins.resolve("extra.jar"), new byte[] {1});

        PortingEffortEstimator.Report report = PortingEffortEstimator.estimate(project);

        PortingEffortEstimator.PlatformEstimate web = platform(report, PortabilityLinter.Target.WEB);
        PortingEffortEstimator.PlatformEstimate ios = platform(report, PortabilityLinter.Target.IOS);
        PortingEffortEstimator.PlatformEstimate android = platform(report, PortabilityLinter.Target.ANDROID);

        assertTrue(web.blocked());
        assertEquals(5, web.blockers().size(), "Web: java.awt, Class.forName, dll, so, jar");
        assertTrue(hasApi(web, "java.awt"));
        assertTrue(hasApi(web, "Class.forName"));
        assertTrue(hasLocation(web, "assets/native.dll"));
        assertTrue(hasLocation(web, "assets/libcore.so"));
        assertTrue(hasLocation(web, "plugins/extra.jar"));
        assertTrue(hasLocation(web, "src/Main.java:2"));

        assertEquals(5, ios.blockers().size(), "iOS entspricht Web bei Binärdateien und Klassenladen");
        assertTrue(hasApi(ios, "Class.forName"));

        assertEquals(2, android.blockers().size(), "Android: java.awt und dll, kein Klassenladen-Befund");
        assertTrue(hasApi(android, "java.awt"));
        assertTrue(hasLocation(android, "assets/native.dll"));
        assertFalse(hasApi(android, "Class.forName"));
        assertFalse(hasLocation(android, "assets/libcore.so"));
        assertFalse(hasLocation(android, "plugins/extra.jar"));
        assertFalse(hasLocation(android, "assets/cover.png"));

        assertEquals(10.0, web.effortHours(), 1e-9, "5 Befunde zu 2 h");
        String text = PortingEffortEstimator.render(report);
        assertTrue(text.contains("WEB: BLOCKIERT, Aufwand 10.0 h"), text);
        assertTrue(text.contains("[java.awt]"), text);
    }

    @Test
    void emptyProjectIsPortableOnEveryPlatform() throws IOException {
        PortingEffortEstimator.Report report = PortingEffortEstimator.estimate(project);

        for (PortingEffortEstimator.PlatformEstimate platform : report.platforms()) {
            assertFalse(platform.blocked(), platform.target().name());
            assertEquals(0.0, platform.effortHours(), 1e-9);
        }
        assertTrue(PortingEffortEstimator.render(report).contains("ANDROID: portabel"));
    }

    private static PortingEffortEstimator.PlatformEstimate platform(PortingEffortEstimator.Report report,
            PortabilityLinter.Target target) {
        return report.platforms().stream().filter(p -> p.target() == target).findFirst().orElseThrow();
    }

    private static boolean hasApi(PortingEffortEstimator.PlatformEstimate platform, String api) {
        return platform.blockers().stream().anyMatch(b -> b.api().equals(api));
    }

    private static boolean hasLocation(PortingEffortEstimator.PlatformEstimate platform, String location) {
        return platform.blockers().stream().anyMatch(b -> b.location().equals(location)
                || b.location().startsWith(location + ":"));
    }
}
