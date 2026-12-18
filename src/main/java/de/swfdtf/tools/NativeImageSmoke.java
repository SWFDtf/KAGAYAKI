package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.nio.file.Path;

/**
 * Begrenzter Headless-Smoke-Lauf eines Projekts für {@link NativeImageMetadataGenerator} ({@code #2846}): parsen,
 * starten, Dialoge weiterschalten und jeweils die erste Menüoption wählen.
 */
public final class NativeImageSmoke {

    private static final int MAX_STEPS = 400;

    private NativeImageSmoke() {
    }

    /**
     * Führt den Smoke-Lauf aus.
     *
     * @param projectDir Projektwurzel
     */
    public static void run(Path projectDir) {
        VJavaAst.ProjectAst project = ProjectScanner.scan(projectDir);
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(project.projectRoot()).headless(true)
                .build());
        engine.getLogger().setConsoleOutputEnabled(false);
        ScriptRuntime runtime = new ScriptRuntime(project, engine);
        runtime.start();
        for (int i = 0; i < MAX_STEPS && runtime.getStatus() != ScriptRuntime.Status.ENDED; i++) {
            switch (runtime.getStatus()) {
                case WAITING_MENU -> runtime.getActiveMenu().options().stream()
                        .filter(o -> o.visible() && o.enabled()).findFirst()
                        .ifPresent(o -> runtime.choose(o.index()));
                case WAITING_INPUT -> runtime.submitInput("Smoke");
                case WAITING_DIALOGUE -> runtime.advance();
                default -> runtime.update(1.0);
            }
        }
    }

    /**
     * CLI-Einstieg für einen Lauf in eigener JVM.
     *
     * @param args {@code <projektverzeichnis>}
     */
    public static void main(String[] args) {
        run(Path.of(args[0]));
    }
}
