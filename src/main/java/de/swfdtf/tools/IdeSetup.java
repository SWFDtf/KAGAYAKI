package de.swfdtf.tools;

import de.swfdtf.core.EngineVersion;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Legt in einem bestehenden vJava-Projekt {@code build.gradle} und {@code settings.gradle} an, damit die IDE die
 * eigenen {@code .java}-Dateien versteht ({@code setupIde}). Vorhandene Dateien bleiben unberuehrt, auch ihre
 * {@code .kts}-Fassungen. {@code createProject} ruft das nie auf.
 */
public final class IdeSetup {

    private static final String BUILD = """
            // Von setupIde angelegt: Autovervollstaendigung und Tests fuer die .java-Dateien des Spiels.
            // Das Spiel selbst startet KAGAYAKI; dieses Skript baut es nicht.
            plugins {
                id 'java'
            }

            repositories {
                mavenCentral()%s
            }

            dependencies {
                implementation 'io.github.swfdtf:kagayaki:%s'
                implementation fileTree('lib') { include '*.jar' }
                testImplementation platform('org.junit:junit-bom:6.0.0')
                testImplementation 'org.junit.jupiter:junit-jupiter'
                testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
            }

            java {
                toolchain { languageVersion = JavaLanguageVersion.of(21) }
            }

            sourceSets {
                main {
                    java {
                        // Spielklassen liegen ueberall im Projekt; Ordner sind Pakete.
                        srcDirs = ['.']
                        exclude 'lib/**', 'test/**', 'tests/**', 'build/**', 'out/**', 'dist/**', 'saves/**', '.*/**'
                    }
                    resources { srcDirs = [] }
                }
                test {
                    java { srcDirs = ['test'] }
                    resources { srcDirs = [] }
                }
            }

            tasks.named('test') {
                useJUnitPlatform()
            }

            // Tests mit de.swfdtf.game.FakeGame im Ordner test/.
            tasks.register('testGame') {
                group = 'kagayaki'
                dependsOn tasks.named('test')
            }
            """;

    private static final String SNAPSHOTS = "\n    maven {\n"
            + "        url = 'https://central.sonatype.com/repository/maven-snapshots/'\n"
            + "        mavenContent { snapshotsOnly() }\n    }";

    private IdeSetup() {
    }

    /**
     * Programmstart; Exit-Code ungleich 0 bei Fehlern.
     *
     * @param args {@code [0]} Projektordner
     */
    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Aufruf: IdeSetup <Projektordner>");
            System.exit(2);
        }
        try {
            run(Path.of(args[0]), System.out);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("setupIde: " + e.getMessage());
            System.exit(1);
        }
    }

    static void run(Path project, PrintStream out) throws IOException {
        if (!Files.isDirectory(project)) {
            throw new IllegalArgumentException("Kein Ordner: " + project);
        }
        String version = EngineVersion.VERSION;
        String snapshots = version.endsWith("-SNAPSHOT") ? SNAPSHOTS : "";
        write(project, "build.gradle", String.format(Locale.ROOT, BUILD, snapshots, version), out);
        write(project, "settings.gradle", "rootProject.name = '"
                + String.valueOf(project.toAbsolutePath().normalize().getFileName())
                        .replaceAll("[^A-Za-z0-9_.-]", "-") + "'\n", out);
    }

    private static void write(Path project, String name, String content, PrintStream out) throws IOException {
        if (Files.exists(project.resolve(name)) || Files.exists(project.resolve(name + ".kts"))) {
            out.println(name + " ist schon da und bleibt unveraendert: " + project.resolve(name));
            return;
        }
        Files.writeString(project.resolve(name), content, StandardCharsets.UTF_8);
        out.println("Angelegt: " + project.resolve(name));
    }
}
