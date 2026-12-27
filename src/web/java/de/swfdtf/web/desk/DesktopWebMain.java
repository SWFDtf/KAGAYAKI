package de.swfdtf.web.desk;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.graphics.TransitionManager;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.math.Rect2f;
import org.teavm.jso.JSBody;
import de.swfdtf.graphics.RenderMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.ui.GameRuntimeCoordinator;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Start der Desktop-Oberfläche im Browser ({@code webBuild -PwebDesktop}). */
public final class DesktopWebMain {

    private static GameRuntimeCoordinator coordinator;
    private static EngineApplication app;
    private static RenderPipeline2D pipeline;
    private static int width;
    private static int height;
    private static DomInput dom;
    private static double last;

    private DesktopWebMain() {
    }

    /**
     * Startet das Spiel. Alles läuft in einem eigenen Faden, damit Laden und Dekodieren warten dürfen.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        new Thread(() -> {
            try {
                run();
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            } catch (RuntimeException ex) {
                ex.printStackTrace();
                throw ex;
            }
        }).start();
    }

    private static void run() throws IOException {
        Path root = Path.of("/game");
        for (String name : new String(Browser.fetch("game/all.txt"), StandardCharsets.UTF_8).split("\n")) {
            if (!name.isBlank()) {
                Path file = root.resolve(name);
                file.getParent().toFile().mkdirs();
                Files.write(file, Browser.fetch("game/" + name));
            }
        }
        // Der Browser gibt keine Systemschrift als Datei her: die Attrappe wird zur Schrift "sans-serif".
        Path font = root.resolve("system-font.ttf");
        Files.write(font, new byte[] {0, 1, 0, 0});
        if (!WebGlBridge.init("game")) {
            throw new IllegalStateException("WebGL 2 nicht verfuegbar");
        }
        ProjectDescriptor descriptor = ProjectDescriptor.load(root);
        width = descriptor.getLogicalWidth();
        height = descriptor.getLogicalHeight();
        resize("game", width, height);
        dom = new DomInput("game");
        System.setProperty("kagayaki.audio.device", "true");
        SaveSync saves = SaveSync.restore(root.resolve("saves"), "kagayaki-saves:" + descriptor.getTitle());
        coordinator = new GameRuntimeCoordinator();
        app = new EngineApplication(EngineConfig.builder().projectDir(root).headless(true)
                .logicalWidth(width).logicalHeight(height).build(), null, coordinator);
        app.switchRenderPipeline(RenderMode.MODE_2D);
        pipeline = (RenderPipeline2D) app.getActivePipeline();
        pipeline.init(width, height);
        coordinator.init(app, true);
        coordinator.getFontManager().setDefaultFontPath(font.toString());
        boolean auto = query().contains("auto");
        for (int count = 0; ; count++) {
            Browser.nextFrame();
            frame();
            if (auto && count % 20 == 19) {
                autoStep();
            }
            if (count % 30 == 0) {
                saves.sync();
            }
        }
    }

    private static void frame() {
        InputManager input = app.getApi().getInput();
        input.beginFrame();
        dom.apply(input);
        dom.pollGamepad(input);
        input.completeFrameInput();
        // Echte Bildzeit wie am Desktop; nach einer Pause (verborgener Tab) höchstens eine Zehntelsekunde.
        double time = System.nanoTime() / 1e9;
        double delta = last == 0 ? 1.0 / 60 : Math.min(0.1, time - last);
        last = time;
        app.getApi().getClock().advanceFrame(delta);
        app.getSceneGraph().update((float) delta);
        coordinator.update(delta, input);
        pipeline.beginFrame(width, height);
        pipeline.renderSceneGraph(app.getSceneGraph());
        coordinator.renderUi(app.getApi().getClock().getTotalTimeSeconds());
        pipeline.endFrame();
        TransitionManager transitions = coordinator.getTransitionManager();
        if (transitions.isActive() && transitions.isGlInitialized()) {
            transitions.renderComposite(pipeline.getOffscreenFramebuffer(), coordinator.getTextureManager(), width,
                    height);
        }
        Rect2f viewport = pipeline.getLastLetterboxViewport();
        input.setViewport(viewport.x(), viewport.y(), viewport.width(), viewport.height());
        input.endFrame();
    }

    // Für den Abgleich mit dem Desktop ({@code ?auto}): die Zeile melden und wie ein Tipp weitergehen.
    private static void autoStep() {
        ScriptSession session = coordinator.getSession();
        ScriptRuntime runtime = session.getRuntime();
        switch (runtime.getStatus()) {
            case WAITING_DIALOGUE -> {
                ScriptRuntime.DialoguePrompt line = runtime.getActiveDialogue();
                System.out.println("KGLINE " + line.speakerName() + ": " + line.interpolatedText());
                session.advance();
            }
            case WAITING_MENU -> {
                ScriptRuntime.ChoiceOption first = runtime.getActiveMenu().options().stream()
                        .filter(option -> option.visible() && option.enabled()).findFirst().orElseThrow();
                System.out.println("KGLINE [Menue] " + first.text());
                session.choose(first.index());
            }
            case WAITING_INPUT -> {
                System.out.println("KGLINE [Eingabe] " + runtime.getActiveInput().prompt());
                session.submitInput(runtime.getActiveInput().defaultValue());
            }
            case PAUSING -> session.update(60.0);
            case ENDED -> System.out.println("KGLINE [Ende]");
            default -> session.advance();
        }
    }

    @JSBody(script = "return location.search;")
    private static native String query();

    // Die Leinwand hat die logische Größe des Projekts und wird per CSS ins Fenster eingepasst.
    @JSBody(params = {"id", "w", "h"}, script = "var c = document.getElementById(id); c.width = w; c.height = h;"
            + "c.style.width = 'min(100vw, ' + (100 * w / h) + 'vh)'; c.style.height = 'auto';"
            + "c.style.margin = 'auto';")
    private static native void resize(String id, int w, int h);
}
