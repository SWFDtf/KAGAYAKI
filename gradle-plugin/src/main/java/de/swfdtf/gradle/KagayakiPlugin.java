package de.swfdtf.gradle;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.dsl.DependencyHandler;
import org.gradle.api.artifacts.dsl.RepositoryHandler;
import org.gradle.api.plugins.JavaApplication;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.JavaExec;
import org.gradle.api.tasks.SourceSet;
import org.gradle.process.CommandLineArgumentProvider;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * Bindet die KAGAYAKI-Engine samt LWJGL-Natives ein und stellt die Tasks {@code createProject}, {@code run}
 * (standalone), {@code runStudio} (Studio zum Debuggen), {@code transformJava}, {@code setupIde} und
 * {@code exportGame} bereit.
 *
 * <p>Schalter: {@code -Pdir=<ordner>} (vJava-Projekt, Standard {@code project}), {@code -Ptemplate=<name>} und
 * {@code -PwithMain=true} (beide nur für {@code createProject}).</p>
 */
public final class KagayakiPlugin implements Plugin<Project> {

    private static final String GROUP = "io.github.swfdtf";
    private static final String ENGINE_MAIN = "de.swfdtf.Main";
    private static final String SNAPSHOTS = "https://central.sonatype.com/repository/maven-snapshots/";
    private static final String LWJGL_VERSION = "3.3.6";
    private static final List<String> LWJGL_MODULES =
            List.of("lwjgl", "lwjgl-glfw", "lwjgl-opengl", "lwjgl-openal", "lwjgl-stb");
    private static final List<String> PLATFORMS = List.of("linux", "linux-arm64", "macos", "macos-arm64",
            "windows", "windows-arm64");

    /** Wird von Gradle instanziiert. */
    public KagayakiPlugin() {
    }

    @Override
    public void apply(Project project) {
        project.getPluginManager().apply("application");
        String version = pluginVersion();
        addRepositories(project.getRepositories(), version);
        addDependencies(project.getDependencies(), version);

        // Die mit createProject -PwithMain=true erzeugte Startklasse hat Vorrang vor der Engine-Klasse.
        boolean mac = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("mac");
        java.io.File gameMain = project.file("src/main/java/game/Main.java");
        project.getExtensions().getByType(JavaApplication.class).getMainClass()
                .convention(project.provider(() -> gameMain.isFile() ? "game.Main" : ENGINE_MAIN));

        Provider<String> dir = project.getProviders().gradleProperty("dir");
        Provider<String> template = project.getProviders().gradleProperty("template");
        Provider<String> withMain = project.getProviders().gradleProperty("withMain");
        java.io.File root = project.getProjectDir();
        SourceSet main = project.getExtensions().getByType(JavaPluginExtension.class).getSourceSets()
                .getByName(SourceSet.MAIN_SOURCE_SET_NAME);

        // Argument-Provider statt args(...): --args="..." auf der Kommandozeile ersetzt sonst --studio.
        project.getTasks().named("run", JavaExec.class, task -> {
            task.setDescription("Startet das Spiel standalone (nur Spielfenster).");
            task.getArgumentProviders().add(projectArguments(List.of(), dir, root));
            firstThread(task, mac);
        });
        project.getTasks().register("runStudio", JavaExec.class, task -> {
            task.setGroup("kagayaki");
            task.setDescription("Startet das KAGAYAKI-Studio zum Debuggen.");
            task.setClasspath(main.getRuntimeClasspath());
            task.getMainClass().set(ENGINE_MAIN);
            task.getArgumentProviders().add(projectArguments(List.of("--studio"), dir, root));
            firstThread(task, mac);
        });
        project.getTasks().register("createProject", JavaExec.class, task -> {
            task.setGroup("kagayaki");
            task.setDescription("Legt ein vJava-Projekt an (-Ptemplate=, -Pdir=, -PwithMain=true).");
            // Nur die Abhängigkeiten: eigener, noch nicht übersetzbarer Code darf das Anlegen nicht verhindern.
            task.setClasspath(project.getConfigurations().getByName("runtimeClasspath"));
            task.getMainClass().set("de.swfdtf.tools.CreateProjectCli");
            task.getArgumentProviders().add(() -> {
                List<String> args = new ArrayList<>(List.of("--dir",
                        root.toPath().resolve(dir.getOrElse("project")).toString()));
                if (template.isPresent()) {
                    args.add("--template");
                    args.add(template.get());
                }
                if ("true".equalsIgnoreCase(withMain.getOrElse("false"))) {
                    args.add("--with-main");
                    args.add("--java-dir");
                    args.add(root.toPath().resolve("src/main/java").toString());
                }
                return args;
            });
        });
        project.getTasks().register("setupIde", JavaExec.class, task -> {
            task.setGroup("kagayaki");
            task.setDescription("Legt im vJava-Projekt (-Pdir=) build.gradle für die IDE an, überschreibt nichts.");
            task.setClasspath(project.getConfigurations().getByName("runtimeClasspath"));
            task.getMainClass().set("de.swfdtf.tools.IdeSetup");
            task.getArgumentProviders().add(() -> List.of(
                    root.toPath().resolve(dir.getOrElse("project")).toString()));
        });
        registerExportTasks(project, main, dir, root);
    }

    /** {@code transformJava} und {@code exportGame} ({@code -PkagayakiProject} oder {@code -Pdir}). */
    private static void registerExportTasks(Project project, SourceSet main, Provider<String> dir,
                                            java.io.File root) {
        Provider<String> source = project.getProviders().gradleProperty("kagayakiProject").orElse(dir)
                .orElse("project");
        Provider<String> format = project.getProviders().gradleProperty("export").orElse("vpak");
        Provider<String> out = project.getProviders().gradleProperty("outputDir").orElse("build/export");
        Provider<String> runtime = project.getProviders().gradleProperty("standaloneJar");
        boolean obfuscate = project.getProviders().gradleProperty("obfuscate").isPresent();
        boolean encrypt = project.getProviders().gradleProperty("encryptStrings").isPresent();

        project.getTasks().register("transformJava", JavaExec.class, task -> {
            task.setGroup("kagayaki");
            task.setDescription("Übersetzt jede .vjava-Datei in Java (build/generated/vjava, nur Geändertes).");
            task.setClasspath(project.getConfigurations().getByName("runtimeClasspath"));
            task.getMainClass().set("de.swfdtf.tools.VJavaToJava");
            task.getArgumentProviders().add(() -> List.of(
                    root.toPath().resolve(source.get()).toString(),
                    root.toPath().resolve("build/generated/vjava").toString()));
        });
        project.getTasks().register("exportGame", JavaExec.class, task -> {
            task.setGroup("kagayaki");
            task.setDescription("Exportiert das Spiel (-Pexport=jar, -Pobfuscate, -PencryptStrings).");
            task.setClasspath(main.getRuntimeClasspath());
            task.getMainClass().set("de.swfdtf.tools.StandaloneBuilder");
            task.getArgumentProviders().add(() -> {
                List<String> args = new ArrayList<>(List.of(
                        "--project", root.toPath().resolve(source.get()).toString(),
                        "--out", root.toPath().resolve(out.get()).toString(),
                        "--export", format.get()));
                if (runtime.isPresent()) {
                    args.add("--runtime");
                    args.add(root.toPath().resolve(runtime.get()).toString());
                }
                if (obfuscate) {
                    args.add("--obfuscate");
                }
                if (encrypt) {
                    args.add("--encrypt-strings");
                }
                return args;
            });
        });
    }

    private static CommandLineArgumentProvider projectArguments(List<String> flags, Provider<String> dir,
                                                                java.io.File root) {
        return () -> {
            List<String> args = new ArrayList<>(flags);
            if (dir.isPresent()) {
                args.add("--project");
                args.add(root.toPath().resolve(dir.get()).toString());
            }
            return args;
        };
    }

    private static void firstThread(JavaExec task, boolean mac) {
        if (mac) {
            task.jvmArgs("-XstartOnFirstThread");
        }
    }

    private static void addRepositories(RepositoryHandler repositories, String version) {
        repositories.mavenCentral();
        if (version.endsWith("-SNAPSHOT")) {
            repositories.maven(repository -> {
                repository.setName("kagayakiSnapshots");
                repository.setUrl(SNAPSHOTS);
                repository.mavenContent(content -> content.snapshotsOnly());
                repository.content(content -> content.includeGroup(GROUP));
            });
        }
    }

    private static void addDependencies(DependencyHandler dependencies, String version) {
        dependencies.add("implementation", GROUP + ":kagayaki:" + version);
        for (String module : LWJGL_MODULES) {
            for (String platform : PLATFORMS) {
                dependencies.add("runtimeOnly",
                        "org.lwjgl:" + module + ":" + LWJGL_VERSION + ":natives-" + platform);
            }
        }
    }

    private static String pluginVersion() {
        Properties properties = new Properties();
        try (InputStream in = KagayakiPlugin.class.getResourceAsStream("version.properties")) {
            if (in == null) {
                throw new IllegalStateException("version.properties fehlt im Plugin-JAR");
            }
            properties.load(in);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return properties.getProperty("version");
    }
}
