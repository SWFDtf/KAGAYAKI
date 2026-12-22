package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.GameRuntimeCoordinator;

import java.nio.file.Path;

/**
 * Kind-JVM des GC-Tests (#5525): echte Engine (headless, Demo-Projekt) in 60 Hz, zusätzlich 128 MiB Dauerbestand und
 * rund 60 MiB/s kurzlebiger Müll, damit sicher Collections stattfinden.
 */
public final class GcPauseProbe {

    private static volatile Object sink;

    private GcPauseProbe() {
    }

    /**
     * Startet die Messlast.
     *
     * @param args Projektverzeichnis und Dauer in Sekunden
     */
    public static void main(String[] args) {
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(Path.of(args[0]))
                .headless(true)
                .smokeTest(false)
                .build();
        long end = System.nanoTime() + Long.parseLong(args[1]) * 1_000_000_000L;
        byte[][] retained = new byte[2048][];
        for (int i = 0; i < retained.length; i++) {
            retained[i] = new byte[64 * 1024];
        }
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            ScriptSession session = GameplayDriver.start(app);
            long frame = 0;
            long next = System.nanoTime();
            while (System.nanoTime() < end) {
                GameplayDriver.step(app, session, frame++);
                for (int i = 0; i < 256; i++) {
                    sink = new byte[4096];
                }
                retained[(int) (frame % retained.length)] = new byte[64 * 1024];
                next += 16_666_667L;
                while (System.nanoTime() < next) {
                    Thread.onSpinWait();
                }
            }
        }
        System.out.println("FERTIG");
    }
}
