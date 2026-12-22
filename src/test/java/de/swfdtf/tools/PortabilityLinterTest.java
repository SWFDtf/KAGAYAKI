package de.swfdtf.tools;

import de.swfdtf.tools.PortabilityLinter.Finding;
import de.swfdtf.tools.PortabilityLinter.Target;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link PortabilityLinter} für {@code #5508} (Linter) und {@code #5509} (verbotene-API-Gate). */
class PortabilityLinterTest {

    @TempDir
    Path tempDir;

    /** #5508-Akzeptanz: java.awt.Robot im Test-Plugin wird als Web- und Mobile-inkompatibel gemeldet. */
    @Test
    void awtRobotInPluginIsReportedForWebAndMobile() throws IOException {
        Path plugin = tempDir.resolve("plugin");
        Files.createDirectories(plugin);
        Files.writeString(plugin.resolve("RobotPlugin.java"), """
                package example;
                import java.awt.Robot;
                class RobotPlugin {
                    Robot robot;
                }
                """);

        for (Target target : List.of(Target.WEB, Target.IOS, Target.ANDROID)) {
            List<Finding> findings = PortabilityLinter.scanTree(tempDir, target);
            assertEquals(1, findings.size(), target.toString());
            Finding finding = findings.get(0);
            assertEquals("plugin/RobotPlugin.java", finding.file());
            assertEquals(2, finding.line());
            assertEquals("java.awt", finding.api());
            assertEquals(target, finding.target());
        }
    }

    /** #5509-Akzeptanz: Web-Build mit Class.forName scheitert mit Fundstelle. */
    @Test
    void requireCompatibleFailsForWebWithClassForNameAndLocation() throws IOException {
        Path plugin = tempDir.resolve("plugin");
        Files.createDirectories(plugin);
        Files.writeString(plugin.resolve("Dyn.java"), """
                package example;
                class Dyn {
                    Object load() throws Exception {
                        return Class.forName("example.Hidden");
                    }
                }
                """);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> PortabilityLinter.requireCompatible(tempDir, Target.WEB));
        assertTrue(error.getMessage().contains("plugin/Dyn.java:4"), error.getMessage());
        assertTrue(error.getMessage().contains("Class.forName"), error.getMessage());
    }

    @Test
    void requireCompatibleAcceptsPortableTreeAndAndroidAllowsFileAccess() throws IOException {
        Path plugin = tempDir.resolve("plugin");
        Files.createDirectories(plugin);
        Files.writeString(plugin.resolve("Ok.java"), """
                package example;
                class Ok {
                    java.io.File file = null;
                }
                """);

        PortabilityLinter.requireCompatible(tempDir, Target.ANDROID);
        assertThrows(IllegalStateException.class,
                () -> PortabilityLinter.requireCompatible(tempDir, Target.WEB));
    }

    @Test
    void commentsAndStringLiteralsAreNotReportedAsApiUsage() {
        String source = """
                package example;
                // import java.awt.Robot;
                /* Class.forName("x") */
                class Quiet {
                    String text = "java.awt.Robot and Class.forName(";
                }
                """;

        assertEquals(List.of(), PortabilityLinter.scanSource("Quiet.java", source, Target.WEB));
    }

    @Test
    void hardcodedWindowsSeparatorInLiteralIsFlaggedButRegexEscapesAreNot() {
        String source = """
                package example;
                class Paths {
                    String saves = "data\\\\sub\\\\file.txt";
                    java.util.regex.Pattern spaces = java.util.regex.Pattern.compile("\\\\s+");
                }
                """;

        List<Finding> findings = PortabilityLinter.scanSource("Paths.java", source, Target.ANDROID);
        assertEquals(1, findings.size(), findings.toString());
        assertEquals("Windows-Pfadtrenner", findings.get(0).api());
        assertEquals(3, findings.get(0).line());
    }

    @Test
    void javaIoFileIsNotPortableToWebOrIos() {
        String source = "package example;\nclass F { java.io.File f; }\n";

        assertFalse(PortabilityLinter.scanSource("F.java", source, Target.WEB).isEmpty());
        assertFalse(PortabilityLinter.scanSource("F.java", source, Target.IOS).isEmpty());
        assertTrue(PortabilityLinter.scanSource("F.java", source, Target.ANDROID).isEmpty());
    }
}
