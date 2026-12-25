package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code 3d-dem/} im echten Spielweg: Bilder mehrerer Gebiete in beiden Kameras nach build/stage3d/demo_*.png. */
class Demo3DScreenshotsGpuTest {

    private EngineApplication app;
    private ScriptSession session;

    @Test
    void screenshotsOfTheDemo(@TempDir Path project) throws Exception {
        copy(Path.of("3d-dem"), project);
        // Ohne Maus-Fang: sonst dreht eine echte Mausbewegung waehrend des Laufs die Kamera mit.
        Path main = project.resolve("main.vjava");
        String source = Files.readString(main);
        assertTrue(source.contains("config:\n"), "config-Block in 3d-dem/main.vjava");
        Files.writeString(main, source.replace("config:\n", "config:\n    world3d.mouselock = off\n"));
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(project)
                .headless(false)
                .smokeTest(false)
                .build();
        try (EngineApplication engine = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app = engine;
            app.initialize();
            session = GameplayDriver.start(app);
            session.getPreferencesState().setMasterVolume(0.0f);
            shot("00_gruss");
            advance();
            assertEquals(ScriptRuntime.Status.EXPLORING, session.getRuntime().getStatus());
            shot("01_dorf_start_ich");

            float start = player().position().z;
            key(GLFW.GLFW_KEY_W, GLFW.GLFW_PRESS);
            frames(75);
            key(GLFW.GLFW_KEY_W, GLFW.GLFW_RELEASE);
            frames(10);
            assertTrue(player().position().z < start - 3, "per Taste gelaufen: " + player().position().z);
            shot("02_dorf_gelaufen_ich");
            tap(GLFW.GLFW_KEY_T);
            assertEquals("third", session.getRuntime().getStage3dSimulation().cameraMode());
            shot("03_dorf_dritte");
            key(GLFW.GLFW_KEY_W, GLFW.GLFW_PRESS);
            frames(40);
            shot("04_dorf_laeuft_dritte");
            key(GLFW.GLFW_KEY_W, GLFW.GLFW_RELEASE);
            frames(5);
            tap(GLFW.GLFW_KEY_E);
            assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, session.getRuntime().getStatus());
            shot("05_bram_blase_dritte");
            advance();
            shot("06_bram_menue");
            session.getRuntime().choose(3);
            frames(2);
            advance();

            look(30, 19, 0);
            shot("10_markt_dritte");
            tap(GLFW.GLFW_KEY_T);
            shot("11_markt_ich");
            look(6, 16, -40);
            shot("12_dorf_wegweiser_kisten_ich");
            look(-22, -6, 55);
            shot("13_waldpfad_ich");
            look(-27, 24, 40);
            shot("14_flussufer_ich");
            tap(GLFW.GLFW_KEY_T);
            shot("15_flussufer_dritte");
            look(-2, -9, 0);
            shot("20_ruine_vor_schalter_dritte");
            look(-6, -14.3f, 0);
            tap(GLFW.GLFW_KEY_E);
            advance();
            look(0, -9, 0);
            shot("21_ruine_schluessel_dritte");
            tap(GLFW.GLFW_KEY_T);
            look(6, -12.4f, 0);
            shot("22_schluessel_ich");
            key(GLFW.GLFW_KEY_W, GLFW.GLFW_PRESS);
            frames(30);
            key(GLFW.GLFW_KEY_W, GLFW.GLFW_RELEASE);
            frames(5);
            assertTrue(session.getStateStore().getBoolean("hat_schluessel", false), "eingesammelt");
            advance();
            look(32, -8, 0);
            shot("30_tor_zu_ich");
            look(32, -16, 0);
            shot("31_tor_hinweis_ich");
            tap(GLFW.GLFW_KEY_E);
            // Unter Last braucht die Frage mitunter laenger als eine Zeile: bis zum Menue weiterblaettern.
            for (int i = 0; i < 5 && session.getRuntime().getStatus() != ScriptRuntime.Status.WAITING_MENU; i++) {
                advance();
            }
            session.getRuntime().choose(0);
            frames(5);
            look(32, -8, 0);
            shot("32_tor_offen_ich");
            tap(GLFW.GLFW_KEY_T);
            look(29, -6, -14);
            shot("33_tor_offen_dritte");
            tap(GLFW.GLFW_KEY_M);
            shot("40_karte");
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
        }
    }

    private Stage3D.Instance player() {
        return session.getRuntime().getStage3d().instance(Stage3DSimulation.PLAYER);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            app.stepOnce(1.0 / 60.0);
        }
    }

    private void key(int code, int action) {
        app.getApi().getInput().onKey(code, 0, action, 0);
    }

    private void tap(int code) {
        key(code, GLFW.GLFW_PRESS);
        frames(1);
        key(code, GLFW.GLFW_RELEASE);
        frames(3);
    }

    /** Erst den Tippeffekt abwarten, dann weiter. */
    private void advance() {
        frames(30);
        session.advance();
        frames(3);
    }

    /** Figur umsetzen und den Blick drehen (Maus ziehen waere derselbe Weg in ungenau). */
    private void look(float x, float z, float yaw) {
        Stage3D stage = session.getRuntime().getStage3d();
        player().position().set(x, 0, z);
        session.getRuntime().setStage3dInput(new de.swfdtf.graphics.stage3d.Stage3DInput(0, 0, 0,
                yaw - stage.cameraYaw(), -6 - stage.cameraPitch(), false, java.util.List.of(), 1, 1), false);
        session.update(Stage3DSimulation.STEP);
        frames(5);
    }

    private void shot(String name) throws IOException {
        frames(150);
        byte[] image = ((RenderPipeline2D) app.getActivePipeline()).getOffscreenFramebuffer().readPixelsRgba();
        Path out = Path.of("build", "stage3d", "demo_" + name + ".png");
        Files.createDirectories(out.getParent());
        TextureManager.writePng(out, 1920, 1080, image);
    }

    private static void copy(Path source, Path target) throws IOException {
        try (Stream<Path> files = Files.walk(source)) {
            files.filter(f -> !f.startsWith(source.resolve("saves"))).forEach(f -> {
                try {
                    Path to = target.resolve(source.relativize(f).toString());
                    if (Files.isDirectory(f)) {
                        Files.createDirectories(to);
                    } else {
                        Files.copy(f, to);
                    }
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
    }
}
