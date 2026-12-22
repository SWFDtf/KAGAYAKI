package de.swfdtf;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.platform.DesktopIntegrations;
import de.swfdtf.platform.GamescopeSession;
import de.swfdtf.platform.GlfwPlatformSelector;
import de.swfdtf.platform.MacOsMainThreadRelauncher;
import de.swfdtf.platform.RemotePlayDetector;
import de.swfdtf.tools.StartupConfigLoader;
import de.swfdtf.tools.VpatchTransaction;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Dedicated entry point for exported standalone builds (Window B only, without Studio tools).
 */
public final class StandaloneMain {

    private StandaloneMain() {
    }

    /**
     * Standalone runtime entry point forcing {@link EngineMode#STANDALONE_GAME}.
     *
     * @param args optional CLI flags such as {@code --project <dir>}, {@code --mode 2D|3D}, {@code --smoke-test}
     */
    public static void main(String[] args) {
        OptionalInt relaunched = MacOsMainThreadRelauncher.relaunchIfNeeded(args);
        if (relaunched.isPresent()) {
            System.exit(relaunched.getAsInt());
            return;
        }
        if (!Main.isHeadless(args)) {
            GlfwPlatformSelector.configureForCurrentProcess();
        }
        EngineConfig parsed = GamescopeSession.detect(System.getenv())
                .apply(Main.withLongPathSupport(buildConfig(args)));
        recoverInterruptedPatch(parsed.projectDir());

        try (EngineApplication app = new EngineApplication(parsed)) {
            RemotePlayDetector.apply(app.getApi(), System.getenv());
            StartupConfigLoader.install(app, parsed);
            try (DesktopIntegrations integrations = DesktopIntegrations.install(app)) {
                app.run();
            }
        }
    }

    /**
     * Rollt vor dem Start ein abgebrochenes {@code .vpatch}-Update zurück ({@code #2830}).
     *
     * @param projectDir Installationsverzeichnis oder {@code null}
     */
    public static void recoverInterruptedPatch(Path projectDir) {
        if (projectDir == null) {
            return;
        }
        try {
            VpatchTransaction.recover(projectDir);
        } catch (IOException ex) {
            throw new UncheckedIOException("Abgebrochenes Update konnte nicht zurückgerollt werden", ex);
        }
    }

    static EngineConfig buildConfig(String[] args) {
        EngineConfig.Builder builder = EngineConfig.fromArgs(args)
                .toBuilder()
                .engineMode(EngineMode.STANDALONE_GAME);
        if (!Main.hasExplicitProjectArg(args)) {
            Optional<Path> fallback = Main.resolveDefaultProjectDir(Path.of("."));
            fallback.ifPresent(builder::projectDir);
        }
        return builder.build();
    }
}
