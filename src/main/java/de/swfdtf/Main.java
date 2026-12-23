package de.swfdtf;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.platform.DesktopIntegrations;
import de.swfdtf.platform.GlfwPlatformSelector;
import de.swfdtf.platform.MacOsMainThreadRelauncher;
import de.swfdtf.platform.WindowsLongPath;
import de.swfdtf.tools.ProjectTemplateGenerator;
import de.swfdtf.tools.ShowcaseBenchmarkSuite;
import de.swfdtf.tools.StartupConfigLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Primary entry point for KAGAYAKI.
 *
 * <p>Defaults to {@link EngineMode#STANDALONE_GAME} (game window only); the Studio (Studio Window A + Live
 * Preview Window B, used for debugging) starts only when {@code --studio} is passed. Also supports
 * {@code --create-template <dir>} to generate a complete playable starter project.</p>
 */
public final class Main {

    private Main() {
    }

    /**
     * Application entry point.
     *
     * @param args CLI flags such as {@code --studio}, {@code --standalone <dir>}, {@code --project <dir>},
     *             {@code --mode 2D|3D}, {@code --create-template <dir>}, {@code --smoke-test}, {@code --headless},
     *             {@code --benchmark-suite [--frames N] [--warmup N] [--output pfad]} (headless, ohne Fenster)
     */
    public static void main(String[] args) {
        if (ShowcaseBenchmarkSuite.isRequested(args)) {
            int code = ShowcaseBenchmarkSuite.runCli(args, Path.of("").toAbsolutePath(), System.out);
            if (code != 0) {
                System.exit(code);
            }
            return;
        }
        List<String> remainingArgs = new ArrayList<>();
        Path templateTarget = null;
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                if ("--create-template".equals(arg)) {
                    if (i + 1 >= args.length || args[i + 1] == null || args[i + 1].isBlank()) {
                        throw new IllegalArgumentException("Missing directory argument after --create-template");
                    }
                    templateTarget = Path.of(args[++i]);
                } else if (arg != null && arg.startsWith("--create-template=")) {
                    templateTarget = Path.of(arg.substring("--create-template=".length()));
                } else {
                    remainingArgs.add(arg);
                }
            }
        }

        OptionalInt relaunched = MacOsMainThreadRelauncher.relaunchIfNeeded(args);
        if (relaunched.isPresent()) {
            System.exit(relaunched.getAsInt());
            return;
        }

        if (templateTarget != null) {
            try {
                Path generated = ProjectTemplateGenerator.generate(templateTarget);
                remainingArgs.add("--project");
                remainingArgs.add(generated.toString());
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to create starter template at " + templateTarget, ex);
            }
        }

        if (!isHeadless(args)) {
            GlfwPlatformSelector.configureForCurrentProcess();
        }
        EngineConfig parsed = withLongPathSupport(buildConfig(args));

        try (EngineApplication app = new EngineApplication(parsed)) {
            StartupConfigLoader.install(app, parsed);
            try (DesktopIntegrations integrations = DesktopIntegrations.install(app)) {
                app.run();
            }
        }
    }

    /**
     * Wendet die Windows-Langpfad-Normalisierung ({@code \\?\}-Präfix ab 260 Zeichen) auf das Projektverzeichnis an;
     * auf anderen Systemen bleibt die Konfiguration unverändert ({@code #5432}).
     *
     * @param config Konfiguration
     * @return Konfiguration mit E/A-tauglichem Projektpfad
     */
    static EngineConfig withLongPathSupport(EngineConfig config) {
        if (config.projectDir() == null) {
            return config;
        }
        return config.toBuilder().projectDir(WindowsLongPath.forIo(config.projectDir())).build();
    }

    static boolean isHeadless(String[] args) {
        return args != null && java.util.Arrays.asList(args).contains("--headless");
    }

    static EngineConfig buildConfig(String[] args) {
        List<String> remainingArgs = new ArrayList<>();
        Path templateTarget = null;
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                if ("--create-template".equals(arg)) {
                    if (i + 1 >= args.length || args[i + 1] == null || args[i + 1].isBlank()) {
                        throw new IllegalArgumentException("Missing directory argument after --create-template");
                    }
                    templateTarget = Path.of(args[++i]);
                } else if (arg != null && arg.startsWith("--create-template=")) {
                    templateTarget = Path.of(arg.substring("--create-template=".length()));
                } else {
                    remainingArgs.add(arg);
                }
            }
        }

        boolean projectAssigned = hasExplicitProjectArg(remainingArgs.toArray(String[]::new));
        if (templateTarget != null) {
            try {
                Path generated = ProjectTemplateGenerator.generate(templateTarget);
                remainingArgs.add("--project");
                remainingArgs.add(generated.toString());
                projectAssigned = true;
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to create starter template at " + templateTarget, ex);
            }
        }

        if (!projectAssigned) {
            resolveDefaultProjectDir(Path.of(".")).ifPresent(dir -> {
                remainingArgs.add("--project");
                remainingArgs.add(dir.toString());
            });
        }

        String[] filtered = remainingArgs.toArray(String[]::new);
        EngineConfig parsed = EngineConfig.fromArgs(filtered);
        if (!containsExplicitModeFlag(filtered)) {
            parsed = parsed.toBuilder().engineMode(EngineMode.STANDALONE_GAME).build();
        }
        return parsed;
    }

    /**
     * Resolves a default project directory when no explicit {@code --project} argument was supplied.
     *
     * @param workingDir current working directory to probe
     * @return an {@link Optional} with the first of {@code workingDir}, {@code project} and {@code demo/project} that
     *         holds a descriptor
     */
    static Optional<Path> resolveDefaultProjectDir(Path workingDir) {
        if (workingDir == null) {
            return Optional.empty();
        }
        Path rootDescriptor = workingDir.resolve(ProjectDescriptor.FILE_NAME);
        if (Files.isRegularFile(rootDescriptor)) {
            return Optional.of(workingDir.normalize());
        }
        Path subProject = workingDir.resolve("project");
        if (Files.isRegularFile(subProject.resolve(ProjectDescriptor.FILE_NAME))) {
            return Optional.of(subProject.normalize());
        }
        Path demoProject = workingDir.resolve("demo").resolve("project");
        if (Files.isRegularFile(demoProject.resolve(ProjectDescriptor.FILE_NAME))) {
            return Optional.of(demoProject.normalize());
        }
        return Optional.empty();
    }

    static boolean hasExplicitProjectArg(String[] args) {
        if (args == null) {
            return false;
        }
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg == null || arg.isEmpty()) {
                continue;
            }
            if ("--project".equals(arg) || arg.startsWith("--project=")) {
                return true;
            }
            if ("--standalone".equals(arg) && i + 1 < args.length
                    && args[i + 1] != null && !args[i + 1].startsWith("-")) {
                return true;
            }
            if (!arg.startsWith("-") && (i == 0 || !isFlagWithValue(args[i - 1]))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isFlagWithValue(String prev) {
        return "--project".equals(prev) || "--mode".equals(prev) || "--render-mode".equals(prev)
                || "--width".equals(prev) || "--height".equals(prev) || "--fps".equals(prev)
                || "--target-fps".equals(prev) || "--start-label".equals(prev);
    }

    static boolean containsExplicitModeFlag(String[] args) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if ("--studio".equals(arg) || "--standalone".equals(arg)) {
                return true;
            }
        }
        return false;
    }
}
