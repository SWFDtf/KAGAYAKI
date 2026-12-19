package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Prüft den macOS-Selbstneustart ({@code #5429}), u. a. mit einem echten Kindprozess.
 */
class MacOsMainThreadRelauncherTest {

    private static MacOsMainThreadRelauncher.Context context(String os, List<String> jvmArgs, Map<String, String> env,
                                                             String cp, String command) {
        return new MacOsMainThreadRelauncher.Context(os, jvmArgs, env, 4711L, cp, command, "/jdk/bin/java",
                Map.of());
    }

    @Test
    void restartIsOnlyNeededOnMacWithoutFlag() {
        String[] args = {"--project", "x"};
        assertFalse(MacOsMainThreadRelauncher.needsRestart(context("Linux", List.of(), Map.of(), "a.jar", "a.jar"),
                args));
        assertTrue(MacOsMainThreadRelauncher.needsRestart(context("Mac OS X", List.of(), Map.of(), "a.jar", "a.jar"),
                args));
        assertFalse(MacOsMainThreadRelauncher.needsRestart(
                context("Mac OS X", List.of("-XstartOnFirstThread"), Map.of(), "a.jar", "a.jar"), args));
        assertFalse(MacOsMainThreadRelauncher.needsRestart(context("Mac OS X", List.of(),
                Map.of("JAVA_STARTED_ON_FIRST_THREAD_4711", "1"), "a.jar", "a.jar"), args));
        assertFalse(MacOsMainThreadRelauncher.needsRestart(context("Mac OS X", List.of(), Map.of(), "a.jar", "a.jar"),
                new String[]{"--smoke-test", "--headless"}));
        // Ein Smoke-Test mit echtem GLFW-Fenster braucht den ersten Thread und startet daher neu.
        assertTrue(MacOsMainThreadRelauncher.needsRestart(context("Mac OS X", List.of(), Map.of(), "a.jar", "a.jar"),
                new String[]{"--smoke-test"}));
    }

    @Test
    void jarLaunchIsRelaunchedWithFlagAndIdenticalArguments() {
        MacOsMainThreadRelauncher.Context ctx = context("Mac OS X", List.of("-Xmx2g", "-Dfoo=bar"), Map.of(),
                "/Apps/kagayaki.jar", "/Apps/kagayaki.jar --project /tmp/a b");
        String[] args = {"--project", "/tmp/a b"};
        List<String> captured = new ArrayList<>();
        OptionalInt code = MacOsMainThreadRelauncher.relaunchIfNeeded(ctx, args, command -> {
            captured.addAll(command);
            return 7;
        });
        assertEquals(OptionalInt.of(7), code);
        assertEquals(List.of("/jdk/bin/java", "-XstartOnFirstThread", "-Xmx2g", "-Dfoo=bar",
                "-Dkagayaki.relaunched=true", "-jar", "/Apps/kagayaki.jar", "--project", "/tmp/a b"), captured);
    }

    @Test
    void classpathLaunchKeepsMainClass() {
        MacOsMainThreadRelauncher.Context ctx = context("Mac OS X", List.of(), Map.of(), "a:b", "de.swfdtf.Main --x");
        assertEquals(List.of("/jdk/bin/java", "-XstartOnFirstThread", "-Dkagayaki.relaunched=true", "-cp", "a:b",
                "de.swfdtf.Main", "--x"), MacOsMainThreadRelauncher.buildCommand(ctx, new String[]{"--x"}));
    }

    @Test
    void childOfRelaunchIsNotRelaunchedAgain() {
        MacOsMainThreadRelauncher.Context ctx = new MacOsMainThreadRelauncher.Context("Mac OS X", List.of(),
                Map.of(), 1L, "a", "a", "java", Map.of(MacOsMainThreadRelauncher.RELAUNCHED_PROPERTY, "true"));
        assertFalse(MacOsMainThreadRelauncher.needsRestart(ctx, new String[0]));
    }

    @Test
    void realProcessRestartsItselfWithFlagAndSameArguments() throws Exception {
        assumeTrue(System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac"), "nur macOS");
        String classPath = codeSource(Probe.class) + File.pathSeparator
                + codeSource(MacOsMainThreadRelauncher.class);
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(java, "-cp", classPath, Probe.class.getName(), "alpha", "b c")
                .redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(60, TimeUnit.SECONDS));
        assertEquals(0, process.exitValue(), output);
        assertTrue(output.contains("RAN relaunched=true flag=true args=alpha|b c"), output);
        assertEquals(1, output.lines().filter(l -> l.startsWith("RAN")).count(), "genau ein Lauf: " + output);
    }

    private static String codeSource(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
    }

    /** Hauptklasse des Kindprozesses. */
    public static final class Probe {

        private Probe() {
        }

        /**
         * Startet ggf. neu und meldet sonst Flag und Argumente.
         *
         * @param args Argumente
         * @throws IOException nie
         */
        public static void main(String[] args) throws IOException {
            OptionalInt code = MacOsMainThreadRelauncher.relaunchIfNeeded(args);
            if (code.isPresent()) {
                System.exit(code.getAsInt());
            }
            // Der Launcher verbraucht -XstartOnFirstThread und meldet es über diese JVM-Variable.
            boolean flag = "1".equals(System.getenv("JAVA_STARTED_ON_FIRST_THREAD_" + ProcessHandle.current().pid()));
            System.out.println("RAN relaunched=" + System.getProperty(MacOsMainThreadRelauncher.RELAUNCHED_PROPERTY)
                    + " flag=" + flag + " args=" + String.join("|", args));
        }
    }
}
