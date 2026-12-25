package de.swfdtf.gradle;

import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Konfiguration des Plugins mit dem Gradle TestKit, ohne die Engine aufzulösen (kein Netz nötig).
 */
class KagayakiPluginTest {

    private static final String BUILD = """
            plugins { id 'io.github.swfdtf' }
            tasks.register('probe') {
                def main = application.mainClass
                def run = tasks.named('run', JavaExec)
                def studio = tasks.named('runStudio', JavaExec)
                def create = tasks.named('createProject', JavaExec)
                def transform = tasks.named('transformJava', JavaExec)
                def export = tasks.named('exportGame', JavaExec)
                def deps = configurations.implementation.dependencies + configurations.runtimeOnly.dependencies
                def repos = repositories.names
                doLast {
                    println "main=${main.get()}"
                    println "run=${run.get().argumentProviders*.asArguments().flatten()}"
                    println "studio=${studio.get().argumentProviders*.asArguments().flatten()}"
                    println "create=${create.get().argumentProviders*.asArguments().flatten()}"
                    println "transform=${transform.get().argumentProviders*.asArguments().flatten()}"
                    println "export=${export.get().argumentProviders*.asArguments().flatten()}"
                    println "deps=${deps.collect { "${it.group}:${it.name}:${it.version}" }.unique()}"
                    println "natives=${deps.findAll { it.group == 'org.lwjgl' }.sum { it.artifacts.size() }}"
                    println "repos=${repos}"
                }
            }
            """;

    private static String probe(Path dir, String... extra) throws IOException {
        Files.writeString(dir.resolve("settings.gradle"), "rootProject.name = 'spiel'\n");
        Files.writeString(dir.resolve("build.gradle"), BUILD);
        String[] args = new String[extra.length + 3];
        args[0] = "probe";
        args[1] = "-q";
        args[2] = "--offline";
        System.arraycopy(extra, 0, args, 3, extra.length);
        return GradleRunner.create().withProjectDir(dir.toFile()).withPluginClasspath()
                .withArguments(args).build().getOutput();
    }

    @Test
    void standaloneIsDefaultAndOnlyRunStudioStartsTheStudio(@TempDir Path dir) throws IOException {
        String out = probe(dir);
        assertTrue(out.contains("main=de.swfdtf.Main"), out);
        assertTrue(out.contains("run=[]"), out);
        assertTrue(out.contains("studio=[--studio]"), out);
        assertTrue(out.contains("io.github.swfdtf:kagayaki:"), out);
        assertTrue(out.contains("natives=30"), out);
        assertTrue(out.contains("MavenRepo"), out);
        assertTrue(out.contains("--dir, ") && !out.contains("--with-main"), out);
        assertTrue(out.contains("--export, vpak]") && out.contains("generated/vjava]"), out);
    }

    @Test
    void exportSwitchesReachTheExporter(@TempDir Path dir) throws IOException {
        String out = probe(dir, "-PkagayakiProject=quelle", "-Pexport=jar", "-Pobfuscate", "-PencryptStrings");
        assertTrue(out.contains("quelle, "), out);
        assertTrue(out.contains("--export, jar, --obfuscate, --encrypt-strings]"), out);
    }

    @Test
    void switchesReachTheTasksAndGeneratedMainWins(@TempDir Path dir) throws IOException {
        Path main = Files.createDirectories(dir.resolve("src/main/java/game")).resolve("Main.java");
        Files.writeString(main, "package game; public final class Main { }");
        String out = probe(dir, "-Pdir=spiel1", "-Ptemplate=minimal", "-PwithMain=true");
        assertTrue(out.contains("main=game.Main"), out);
        assertTrue(out.contains("spiel1]"), out);
        assertTrue(out.contains("studio=[--studio, --project, "), out);
        assertTrue(out.contains("--template, minimal, --with-main, --java-dir, "), out);
    }
}
