package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.TransitionManager;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Echtes OpenGL: {@code scene ... with <Übergang>} muss sichtbar sein; Bilder nach {@code build/transitions/}. */
class TransitionGpuTest {

    private static final int W = 1920;
    private static final int H = 1080;

    private static final List<String> KINDS = List.of("dissolve", "dissolvecurve", "fade", "flashwhite", "pixellate",
            "move", "ease", "easein", "easeout", "easeinout", "wipeleft", "wiperight", "wipeup", "wipedown",
            "slideleft", "slideright", "pushleft", "pushright", "pushup", "irisin", "irisout", "blinds", "squares",
            "shatter", "imagedissolve", "multiple");

    @Test
    void everyDocumentedTransitionIsDrawn(@TempDir Path temp) throws IOException {
        StringBuilder script = new StringBuilder("""
                image alt = "assets/images/alt.png"
                image neu = "assets/images/neu.png"

                label start:
                """);
        for (String kind : KINDS) {
            String expression = switch (kind) {
                case "imagedissolve" -> "imagedissolve(\"assets/images/maske.png\", 1.0)";
                case "multiple" -> "multiple(dissolve(0.5), wipeleft(0.5))";
                default -> kind + "(1.0)";
            };
            script.append("    scene alt\n    pause 0.3\n    scene neu with ").append(expression)
                    .append("\n    pause 1.3\n");
        }
        script.append("    \"Ende.\"\n");

        Path out = Path.of("build", "transitions");
        Files.createDirectories(out);
        try (EngineApplication app = start(temp.resolve("spiel"), script.toString())) {
            TransitionManager transitions = ((GameRuntimeCoordinator) app.getGameHost()).getTransitionManager();
            List<String> invisible = new ArrayList<>();
            for (String kind : KINDS) {
                step(app, () -> transitions.isActive() && transitions.getProgress() >= 0.4f, 600);
                byte[] mid = pixels(app);
                TextureManager.writePng(out.resolve(kind + ".png"), W, H, mid);
                step(app, () -> !transitions.isActive(), 600);
                app.stepOnce(1.0 / 60.0);
                byte[] end = pixels(app);
                if (differing(mid, end) < 50) {
                    invisible.add(kind);
                }
                // Nach dem Übergang steht wieder genau das neue Bild da.
                assertEquals("0,0,255", color(end, 100, 100), kind);
                assertEquals("255,255,0", color(end, 1500, 540), kind);
                if (kind.equals("dissolve")) {
                    String mixed = color(mid, 100, 100);
                    assertTrue(!mixed.equals("255,0,0") && !mixed.equals("0,0,255"), "keine Mischfarbe: " + mixed);
                }
                if (kind.equals("wipeup")) {
                    assertEquals("255,0,0", color(mid, 100, 50), "oben noch alt");
                    assertEquals("0,0,255", color(mid, 100, H - 50), "unten schon neu");
                }
            }
            assertEquals(List.of(), invisible, "Übergänge ohne sichtbares Zwischenbild");
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
        }
    }

    @Test
    void skippingSwitchesHardAndScriptNeverWaits(@TempDir Path temp) throws IOException {
        String script = """
                image alt = "assets/images/alt.png"
                image neu = "assets/images/neu.png"

                label start:
                    scene alt
                    pause 0.3
                    scene neu with dissolve(60.0)
                    "Sofort da."
                """;
        try (EngineApplication app = start(temp.resolve("spiel"), script)) {
            GameRuntimeCoordinator host = (GameRuntimeCoordinator) app.getGameHost();
            TransitionManager transitions = host.getTransitionManager();
            step(app, transitions::isActive, 600);
            // Das Skript steht schon beim Dialog, während der Übergang noch läuft.
            assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, host.getSession().getRuntime().getStatus());
            app.stepOnce(1.0 / 60.0);
            // Sonst hält das Überspringen an der ungelesenen Zeile sofort wieder an.
            host.getSession().getPreferencesState().setSkipUnread(true);
            host.getAdvScreen().setSkipActive(true);
            app.stepOnce(1.0 / 60.0);
            assertFalse(transitions.isActive());
            assertEquals("0,0,255", color(pixels(app), 100, 100));
        }
    }

    @Test
    void rollbackAndLoadEndTheRunningTransition(@TempDir Path temp) throws IOException {
        String script = """
                image alt = "assets/images/alt.png"
                image neu = "assets/images/neu.png"

                label start:
                    scene alt
                    "Eins."
                    scene neu with dissolve(60.0)
                    "Zwei."
                """;
        try (EngineApplication app = start(temp.resolve("spiel"), script)) {
            GameRuntimeCoordinator host = (GameRuntimeCoordinator) app.getGameHost();
            TransitionManager transitions = host.getTransitionManager();
            ScriptSession session = host.getSession();
            step(app, () -> session.getRuntime().getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE, 600);
            app.stepOnce(1.0 / 60.0);
            session.saveToSlot("vorher", "Vorher", 0, 0, null);
            for (String way : List.of("rollback", "load")) {
                session.getRuntime().advance();
                step(app, transitions::isActive, 60);
                app.stepOnce(1.0 / 60.0);
                if (way.equals("load")) {
                    session.loadFromSlot("vorher");
                } else {
                    assertTrue(session.rollback());
                }
                app.stepOnce(1.0 / 60.0);
                app.stepOnce(1.0 / 60.0);
                assertFalse(transitions.isActive(), way);
                assertEquals("255,0,0", color(pixels(app), 100, 100), way);
            }
        }
    }

    private static EngineApplication start(Path project, String script) throws IOException {
        Files.createDirectories(project.resolve("assets/images"));
        Files.writeString(project.resolve("script.vjava"), script);
        // Alt: rot mit weißem Feld links; neu: blau mit gelbem Feld rechts; Maske: Verlauf von links nach rechts.
        image(project.resolve("assets/images/alt.png"), (x, y) -> inBox(x, y, 250) ? 0xFFFFFF : 0xFF0000);
        image(project.resolve("assets/images/neu.png"), (x, y) -> inBox(x, y, 1350) ? 0xFFFF00 : 0x0000FF);
        image(project.resolve("assets/images/maske.png"), (x, y) -> (x * 255 / W) * 0x010101);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(project)
                .headless(false).smokeTest(false).build();
        EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false));
        app.initialize();
        ScriptSession session = GameplayDriver.start(app);
        session.getPreferencesState().setMasterVolume(0.0f);
        return app;
    }

    private interface Painter {
        int rgb(int x, int y);
    }

    private static boolean inBox(int x, int y, int left) {
        return x >= left && x < left + 320 && y >= 350 && y < 750;
    }

    private static void image(Path file, Painter painter) throws IOException {
        byte[] rgba = new byte[W * H * 4];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int rgb = painter.rgb(x, y);
                int at = (y * W + x) * 4;
                rgba[at] = (byte) (rgb >> 16);
                rgba[at + 1] = (byte) (rgb >> 8);
                rgba[at + 2] = (byte) rgb;
                rgba[at + 3] = (byte) 255;
            }
        }
        TextureManager.writePng(file, W, H, rgba);
    }

    private static void step(EngineApplication app, java.util.function.BooleanSupplier until, int frames) {
        for (int i = 0; i < frames && !until.getAsBoolean(); i++) {
            app.stepOnce(1.0 / 60.0);
        }
        assertTrue(until.getAsBoolean(), "Zustand nicht erreicht");
    }

    private static byte[] pixels(EngineApplication app) {
        return ((RenderPipeline2D) app.getActivePipeline()).getOffscreenFramebuffer().readPixelsRgba();
    }

    private static String color(byte[] rgba, int x, int y) {
        int at = (y * W + x) * 4;
        return String.format(Locale.ROOT, "%d,%d,%d", rgba[at] & 255, rgba[at + 1] & 255, rgba[at + 2] & 255);
    }

    /** Anzahl abweichender Stützpunkte (Raster 40 px) zwischen zwei Bildern. */
    private static int differing(byte[] first, byte[] second) {
        int count = 0;
        for (int y = 20; y < H; y += 40) {
            for (int x = 20; x < W; x += 40) {
                if (!color(first, x, y).equals(color(second, x, y))) {
                    count++;
                }
            }
        }
        return count;
    }
}
