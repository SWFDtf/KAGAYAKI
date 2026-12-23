package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.LowMemoryProfile;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.locks.LockSupport;

/**
 * Kind-JVM des Niedrigspeicher-Laufs (#5581): echte Engine mit OpenGL-Fenster (versteckt) und Demo-VN im
 * 512-MB-Profil, 60 Hz, stumm geschaltet. Endet mit {@code FERTIG}; ein OutOfMemoryError beendet die JVM.
 */
public final class LowMemorySoakProbe {

    private LowMemorySoakProbe() {
    }

    /** Ein Spielerschritt; Menüoptionen reihum. Liefert {@code true}, wenn die Geschichte neu gestartet wurde. */
    private static boolean play(ScriptSession session, int[] menus, Set<String> lines) {
        ScriptRuntime runtime = session.getRuntime();
        switch (runtime.getStatus()) {
            case ENDED -> {
                session.start();
                return true;
            }
            case WAITING_MENU -> {
                int options = runtime.getActiveMenu().options().size();
                try {
                    session.choose(menus[0]++ % options);
                } catch (IllegalStateException | IllegalArgumentException | IndexOutOfBoundsException e) {
                    // Gesperrte Option: beim nächsten Schritt die folgende wählen.
                }
            }
            case WAITING_INPUT -> runtime.submitInput("Test");
            default -> {
                if (runtime.getActiveDialogue() != null) {
                    lines.add(runtime.getActiveDialogue().lineId());
                }
                session.advance();
            }
        }
        return false;
    }

    /**
     * Startet den Lauf.
     *
     * @param args Projektkopie und Dauer in Sekunden
     * @throws IOException wenn die stummen Einstellungen nicht geschrieben werden können
     */
    public static void main(String[] args) throws IOException {
        Path project = Path.of(args[0]);
        Files.createDirectories(project.resolve("saves"));
        Files.writeString(project.resolve("saves").resolve("preferences.json"), "{\"masterVolume\":0.0}");
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(project)
                .headless(false)
                .smokeTest(false)
                .build();
        long start = System.nanoTime();
        long end = start + Long.parseLong(args[1]) * 1_000_000_000L;
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.getApi().registerService(LowMemoryProfile.class, LowMemoryProfile.MB_512);
            app.initialize();
            GLFW.glfwHideWindow(app.getWindowManager().getGameWindow().getHandle());
            ScriptSession session = GameplayDriver.start(app);
            long frame = 0;
            int restarts = 0;
            int[] menus = new int[1];
            Set<String> lines = new HashSet<>();
            long report = start;
            long next = start;
            while (System.nanoTime() < end) {
                if (frame % 30 == 29 && play(session, menus, lines)) {
                    restarts++;
                }
                app.stepOnce(1.0 / 60.0);
                frame++;
                if (System.nanoTime() >= report) {
                    Runtime rt = Runtime.getRuntime();
                    System.out.printf(Locale.ROOT, "t=%ds frames=%d restarts=%d lines=%d status=%s heapUsed=%dMiB%n",
                            (System.nanoTime() - start) / 1_000_000_000L, frame, restarts,
                            lines.size(), session.getRuntime().getStatus(),
                            (rt.totalMemory() - rt.freeMemory()) >> 20);
                    report += 60_000_000_000L;
                }
                next += 16_666_667L;
                LockSupport.parkNanos(next - System.nanoTime());
            }
            System.out.println("FERTIG frames=" + frame + " restarts=" + restarts + " lines=" + lines.size());
        }
    }
}
