package de.swfdtf;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.platform.MacOsMainThreadRelauncher;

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
        EngineConfig parsed = buildConfig(args);

        try (EngineApplication app = new EngineApplication(parsed)) {
            app.run();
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
