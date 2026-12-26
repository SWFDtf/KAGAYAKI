package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.stage3d.Object3D;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Die Buehne im echten Spiel: hinter Figur und Dialog, anstelle des 2D-Hintergrunds, ohne Buehne unveraendert. */
class Stage3DGameGpuTest {

    @Test
    void drawsStageBehindSpritesAndUiInsteadOfBackground(@TempDir Path project) throws Exception {
        Files.createDirectories(project.resolve("assets/images"));
        solid(project.resolve("assets/images/zimmer.png"), 1920, 1080, 0xc00000);
        solid(project.resolve("assets/images/held.png"), 300, 600, 0xf0f000);
        Files.writeString(project.resolve("main.vjava"), """
                label start:
                    scene zimmer
                    show held at center
                    "Hallo Buehne."
                    return
                """);
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(project)
                .headless(false)
                .smokeTest(false)
                .build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            ScriptSession session = GameplayDriver.start(app);
            session.getPreferencesState().setMasterVolume(0.0f);
            byte[] baseline = settle(app);
            assertArrayEquals(new int[] {192, 0, 0}, pixel(baseline, 100, 100), "2D-Hintergrund");
            assertArrayEquals(new int[] {240, 240, 0}, pixel(baseline, 960, 700), "Figur");

            Stage3D stage = session.getRuntime().getStage3d();
            stage.setSky("#2040c0", "");
            stage.setSun(new Stage3D.Sun(0, -1, 0, "#ffffff", 1, true));
            stage.define(new Object3D("boden", Object3D.Shape.PLANE, "", 60, 0, 60, "", "#20c020", 1, 1, true, false,
                    1, "", ""));
            stage.spawn("b", "boden", 0, 0, 0);
            byte[] shown = settle(app);
            assertArrayEquals(new int[] {32, 64, 192}, pixel(shown, 100, 100), "Himmel statt 2D-Hintergrund");
            int[] floor = pixel(shown, 100, 700);
            assertEquals(true, floor[1] > 150 && floor[0] < 90, "Boden unten: " + Arrays.toString(floor));
            assertArrayEquals(new int[] {240, 240, 0}, pixel(shown, 960, 700), "Figur vor der Buehne");
            Path out = Path.of("build", "stage3d", "spiel.png");
            Files.createDirectories(out.getParent());
            TextureManager.writePng(out, 1920, 1080, shown);
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());

            stage.setActive(false);
            byte[] hidden = settle(app);
            assertArrayEquals(baseline, hidden, "ohne Buehne wieder Bild fuer Bild wie vorher");
        }
    }

    /** Dieselbe Buehne, nur aus vJava beschrieben (docs/tutorials/03-2d-and-3d-basics.md). */
    @Test
    void drawsStageDescribedInVJava(@TempDir Path project) throws Exception {
        Files.createDirectories(project.resolve("assets/images"));
        solid(project.resolve("assets/images/dielen.png"), 16, 16, 0x9a7048);
        Files.writeString(project.resolve("main.vjava"), """
                object3d sarg:
                    box 2 0.8 1
                    color "#c02020"

                object3d kugel:
                    sphere 1
                    color "#2060c0"

                room3d huette:
                    floor 12 12 texture "dielen.png"
                    light3d lampe at 1 2 0 color "#ffcc88" strength 1 range 6
                    spawn3d s1 sarg at -1 0 -1
                    spawn3d k1 kugel at 1.5 0 0
                    spawn3d c1 cylinder at 0 0 -3

                label start:
                    scene3d huette
                    set3d s1 rotation 0 30 0
                    camera3d move 0 2.5 4
                    camera3d look_at 0 0.5 -1
                    sun3d direction 0.6 -1 -0.4 strength 1 shadows on
                    sky3d "#87a8d0"
                    "Die Huette."
                    return
                """);
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(project)
                .headless(false)
                .smokeTest(false)
                .build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            GameplayDriver.start(app).getPreferencesState().setMasterVolume(0.0f);
            byte[] shown = settle(app);
            Path out = Path.of("build", "stage3d", "vjava.png");
            Files.createDirectories(out.getParent());
            TextureManager.writePng(out, 1920, 1080, shown);
            assertArrayEquals(new int[] {135, 168, 208}, pixel(shown, 100, 50), "Himmel aus sky3d");
            int[] floor = pixel(shown, 100, 700);
            assertEquals(true, floor[0] > floor[2] + 20, "Dielen aus room3d: " + Arrays.toString(floor));
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
        }
    }

    private static byte[] settle(EngineApplication app) {
        for (int frame = 0; frame < 90; frame++) {
            app.stepOnce(1.0 / 60.0);
        }
        return ((RenderPipeline2D) app.getActivePipeline()).getOffscreenFramebuffer().readPixelsRgba();
    }

    private static int[] pixel(byte[] image, int x, int y) {
        int at = (y * 1920 + x) * 4;
        return new int[] {image[at] & 0xff, image[at + 1] & 0xff, image[at + 2] & 0xff};
    }

    private static void solid(Path file, int width, int height, int rgb) throws IOException {
        byte[] rgba = new byte[width * height * 4];
        for (int i = 0; i < rgba.length; i += 4) {
            rgba[i] = (byte) (rgb >> 16);
            rgba[i + 1] = (byte) (rgb >> 8);
            rgba[i + 2] = (byte) rgb;
            rgba[i + 3] = -1;
        }
        TextureManager.writePng(file, width, height, rgba);
    }
}
