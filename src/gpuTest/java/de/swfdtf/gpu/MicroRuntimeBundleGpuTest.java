package de.swfdtf.gpu;

import de.swfdtf.core.MicroRuntimeBundler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Das beschnittene Bundle startet allein mit einem JRE ein Mini-VN mit Fenster und GL ({@code #5609}). */
class MicroRuntimeBundleGpuTest {

    @Test
    void prunedBundleRunsMiniNovel(@TempDir Path dir) throws IOException, InterruptedException {
        List<Path> classpath = Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .filter(p -> p.matches(".*(classes[/\\\\]java[/\\\\]main|resources[/\\\\]main)")
                        || new File(p).getName().matches("(lwjgl|joml|gson|concentus|jhdf).*\\.jar"))
                .map(Path::of)
                .filter(p -> p.toFile().exists())
                .toList();
        Path jar = dir.resolve("mini.jar");
        MicroRuntimeBundler.Report report = MicroRuntimeBundler.build(classpath, "de.swfdtf.StandaloneMain",
                Set.of("de.swfdtf.tools.StudioWindowController"), jar);
        Path project = Files.createDirectories(dir.resolve("novel"));
        // Ohne Projektdatei lädt die Engine keinen Spiel-Host.
        Files.writeString(project.resolve("project.vjava.json"), "{\"name\": \"Mini-VN\"}");
        Files.writeString(project.resolve("main.vjava"), """
                define e = Character("Eva")
                label start:
                    scene black
                    e "Hallo aus der Mikro-Laufzeit."
                    return
                """);
        String output = run(dir, jar, project, "start");
        System.out.println("Mikro-Bundle " + report.bytes() + " Bytes, Lauf:\n" + output);
        assertTrue(output.startsWith("exit=0"), output);
        assertFalse(output.matches("(?s).*(NoClassDefFoundError|ClassNotFoundException|UnsatisfiedLinkError"
                + "|Failed to instantiate|Exception in thread).*"), output);
        // "scene black" fordert diese Textur an: Beleg, dass das Skript ausgeführt wurde.
        assertTrue(output.contains("black.png"), output);
        // Gegenprobe: ein fehlendes Label muss auffallen, also wird das Skript wirklich geladen und gestartet.
        String missing = run(dir, jar, project, "gibtsnicht");
        assertTrue(missing.contains("gibtsnicht"), missing);
    }

    private static String run(Path dir, Path jar, Path project, String label)
            throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString()));
        if (System.getProperty("os.name").startsWith("Mac")) {
            command.add("-XstartOnFirstThread");
        }
        command.addAll(List.of("-jar", jar.toString(), "--project", project.toString(), "--start-label", label,
                "--smoke-test"));
        Path log = dir.resolve(label + ".log");
        Process process = new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true)
                .redirectOutput(log.toFile()).start();
        if (!process.waitFor(60, TimeUnit.SECONDS)) {
            process.destroyForcibly().waitFor();
            return "Zeitüberschreitung\n" + Files.readString(log);
        }
        return "exit=" + process.exitValue() + "\n" + Files.readString(log);
    }
}
