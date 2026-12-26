package io.github.swfdtf.androidprobe;

import android.opengl.GLSurfaceView;
import android.util.Log;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.core.SystemGlyphSource;
import de.swfdtf.graphics.RenderMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TransitionManager;
import de.swfdtf.graphics.stage3d.render.Stage3DQuality;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.InputOverlayScreen;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.TextInput;
import de.swfdtf.ui.UiNode;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Optional;
import java.util.Queue;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Das Desktop-Spiel auf Android: {@link GameRuntimeCoordinator} mit Startmenue, Speicherplaetzen, Einstellungen,
 * Verlauf, Schnellmenue und Dialog, gezeichnet von der unveraenderten {@link RenderPipeline2D} (LWJGL-Ersatz unter
 * {@code org.lwjgl}). Diese Klasse ersetzt nur Fenster und Hauptschleife von {@link EngineApplication}. Alles laeuft
 * im GL-Thread.
 */
final class DesktopHost implements GLSurfaceView.Renderer {

    private static final String TAG = "Probe";
    private static final String FONT = "/system/fonts/Roboto-Regular.ttf";
    private static final String CJK_FONT = "/system/fonts/NotoSansCJK-Regular.ttc";
    private static final int ESCAPE = 256;
    private static final int STEP_FRAMES = 30;
    private static final String RESUME_SLOT = "resume";

    /** Was der Host von der Activity braucht. */
    interface Window {
        void quit();

        void askText(String title, String value, java.util.function.Consumer<String> result);

        void restart();
    }

    private final File project;
    private final File saves;
    private final JavaBlockCompiler.CompiledBytecodePackage blocks;
    private final AndroidAudio audio;
    private final Window window;
    private final int autoplay;
    private final boolean quickLoad;
    private final boolean quickSave;
    private final Queue<Runnable> events = new ArrayDeque<>();

    private EngineApplication app;
    private GameRuntimeCoordinator coordinator;
    private RenderPipeline2D pipeline;
    private MobileLayout mobile;
    private int width = 1;
    private int height = 1;
    private long last;
    private String line = "";
    private boolean prompted;
    private int steps;
    private int frames;
    private boolean tapped;
    private float downX;
    private float downY;
    private float lastY;
    private boolean dragging;

    private final Stage3DQuality quality = new Stage3DQuality();
    private final AndroidGamepad pad = new AndroidGamepad();
    private final TouchRouter router;
    private final boolean resume;
    private volatile boolean resumeSaved;
    private long perfStart;
    private long perfWork;
    private int perfFrames;

    DesktopHost(File project, File saves, JavaBlockCompiler.CompiledBytecodePackage blocks, AndroidAudio audio,
            Window window, int autoplay, boolean quickLoad, boolean quickSave, boolean resume, float touchSlop) {
        this.project = project;
        this.saves = saves;
        this.blocks = blocks;
        this.audio = audio;
        this.window = window;
        this.autoplay = autoplay;
        this.quickLoad = quickLoad;
        this.quickSave = quickSave;
        this.resume = resume;
        this.router = new TouchRouter(touchSlop);
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        // Die Engine laedt Texturen nicht neu: nach einem verlorenen Kontext beginnt die Activity von vorn.
        if (app != null) {
            window.restart();
        }
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int newWidth, int newHeight) {
        width = newWidth;
        height = newHeight;
        if (app == null) {
            try {
                start();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    private void start() throws IOException {
        Path root = project.toPath();
        ProjectDescriptor descriptor = ProjectDescriptor.load(root);
        // Die App laeuft immer im Querformat, auch wenn das Projekt hochkant angelegt ist.
        int logicalWidth = Math.max(descriptor.getLogicalWidth(), descriptor.getLogicalHeight());
        int logicalHeight = Math.min(descriptor.getLogicalWidth(), descriptor.getLogicalHeight());
        // headless: kein GLFW-Fenster und kein OpenAL; gezeichnet wird trotzdem, weil die Pipeline hier startet.
        coordinator = new GameRuntimeCoordinator();
        app = new EngineApplication(EngineConfig.builder().projectDir(root).headless(true)
                .logicalWidth(logicalWidth).logicalHeight(logicalHeight).build(), null, coordinator);
        app.switchRenderPipeline(RenderMode.MODE_2D);
        app.getApi().setProperty(EngineAPI.RENDER_BACKEND_PROPERTY, "OpenGL ES (Android)");
        pipeline = (RenderPipeline2D) app.getActivePipeline();
        pipeline.init(logicalWidth, logicalHeight);
        coordinator.init(app, true);
        coordinator.setStageQuality(quality);
        coordinator.getFontManager().setDefaultFontPath(FONT);
        SystemGlyphSource.install(codepoint -> Optional.of(Path.of(CJK_FONT)).filter(Files::isReadable));
        mobile = new MobileLayout(coordinator.getMainMenuScreen(), coordinator.getScreenManager(), coordinator.getAdvScreen(),
                coordinator.getSession().getStateStore(), logicalWidth, logicalHeight, this::running);
        mobile.addStageControls(coordinator);
        ScriptSession session = coordinator.getSession();
        session.getRuntime().setPrecompiledBlocks(JavaBlockCompiler.loadFromBytecode(blocks));
        session.getRuntime().setAudioBridge(audio);
        ScriptDriver.installOwnClasses(session.getRuntime());
        Compat.setSlotListener(this::slot);
        Compat.setMusicListener(track -> {
            if (track == null) {
                audio.stop("music", 0.2);
            } else {
                audio.play("music", track, true, 0.25, 1.0);
            }
        });
        if (resume && coordinator.getSession().getSaveManager().slotExists(RESUME_SLOT)) {
            // Nach Kontextverlust oder Prozessende weiter, wo das Spiel war.
            coordinator.getScreenManager().hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
            session.loadFromSlot(RESUME_SLOT);
            logStage("RESUMED", session);
        } else {
            test(session);
        }
        Log.i(TAG, "STARTED " + logicalWidth + "x" + logicalHeight);
    }

    private boolean running() {
        ScriptRuntime.Status status = coordinator.getSession().getRuntime().getStatus();
        return status != ScriptRuntime.Status.READY && status != ScriptRuntime.Status.ENDED;
    }

    /** Lage von Figur und Kamera, zum Vergleich vor und nach dem Laden. */
    private void logStage(String tag, ScriptSession session) {
        if (session.getRuntime().getStage3d().active()) {
            var stage = session.getRuntime().getStage3d();
            var player = stage.instance("player");
            Log.i(TAG, tag + " STAGE player=" + (player == null ? "-" : player.position())
                    + " yaw=" + stage.cameraYaw() + " pitch=" + stage.cameraPitch() + " camera="
                    + stage.cameraPosition() + " status=" + session.getRuntime().getStatus());
        }
    }

    /** Pruefschalter des Debug-Builds. */
    private void test(ScriptSession session) throws IOException {
        if (quickLoad || autoplay > 0) {
            coordinator.getScreenManager().hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        }
        if (quickLoad) {
            session.quickLoad();
            logStage("LOADED", session);
            ScriptDriver.state(session).forEach(entry -> Log.i(TAG, "LOADED " + entry));
        } else if (autoplay > 0) {
            session.start();
            steps = autoplay;
            return;
        }
        save(session);
    }

    private void save(ScriptSession session) throws IOException {
        if (quickSave) {
            session.quickSave();
            logStage("SAVED", session);
            ScriptDriver.state(session).forEach(entry -> Log.i(TAG, "SAVED " + entry));
        }
    }

    /** Autoplay mit echter Darstellung: alle paar Bilder ein Schritt. */
    private void autoplayStep() {
        if (steps <= 0 || ++frames % STEP_FRAMES != 0) {
            return;
        }
        ScriptSession session = coordinator.getSession();
        ScriptDriver.step(session);
        steps--;
        boolean ended = session.getRuntime().getStatus() == ScriptRuntime.Status.ENDED;
        if (ended || steps == 0) {
            steps = 0;
            Log.i(TAG, "DONE ended=" + ended);
            try {
                save(session);
            } catch (IOException e) {
                Log.w(TAG, "Speichern nach Autoplay", e);
            }
        }
    }

    /** Legt zu jedem Platz den Ton ab und stellt ihn wieder her: der Spielstand der Engine kennt ihn nicht. */
    private void slot(String slotId, boolean saved) {
        Path sidecar = saves.toPath().resolve(slotId + ".audio");
        if (!RESUME_SLOT.equals(slotId)) {
            logStage(saved ? "SAVED" : "LOADED", coordinator.getSession());
        }
        try {
            if (saved) {
                Files.write(sidecar, audio.save());
            } else if (Files.exists(sidecar)) {
                audio.restore(Files.readAllBytes(sidecar));
            }
        } catch (IOException e) {
            Log.w(TAG, "Ton zum Platz " + slotId, e);
        }
        Log.i(TAG, (saved ? "SAVED slot " : "LOADED slot ") + slotId);
    }

    private void logLine(ScriptSession session) {
        String current = ScriptDriver.line(session.getRuntime());
        if (!current.equals(line)) {
            line = current;
            Log.i(TAG, "LINE " + current.replace('\n', ' '));
        }
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        if (app == null) {
            return;
        }
        long now = System.nanoTime();
        double dt = last == 0 ? 0 : Math.min(0.1, (now - last) / 1e9);
        last = now;
        frame(dt);
        measure(now);
    }

    /** Alle fuenf Sekunden: Bildrate, Rechenzeit je Bild und Stufe der Buehne. */
    private void measure(long start) {
        perfWork += System.nanoTime() - start;
        perfFrames++;
        if (perfStart == 0) {
            perfStart = start;
        } else if (start - perfStart >= 5_000_000_000L) {
            if (coordinator.getSession().getRuntime().getStage3d().active()) {
                Log.i(TAG, String.format(java.util.Locale.ROOT, "PERF fps=%.1f cpu=%.1fms scale=%.2f shadow=%d",
                        perfFrames * 1e9 / (start - perfStart), perfWork / 1e6 / perfFrames, quality.scale(),
                        quality.shadowSize()));
            }
            perfStart = start;
            perfWork = 0;
            perfFrames = 0;
        }
    }

    private void frame(double dt) {
        InputManager input = app.getApi().getInput();
        input.beginFrame();
        // Ein Ereignis je Bild: Druecken und Loslassen muessen der Engine nacheinander erscheinen.
        Runnable event = events.poll();
        if (event != null) {
            event.run();
        }
        pad.apply(input);
        if (input.isGamepadConnected()) {
            // Vor dem Spielschritt: sonst bekaeme ein Bildschirmknopf beim ersten L3 den Fokus.
            mobile.hideStageControls();
        }
        input.completeFrameInput();
        app.getApi().getClock().advanceFrame(dt);
        app.getSceneGraph().update((float) dt);
        coordinator.update(dt, input);
        mobile.update(input.isGamepadConnected());
        audio.update(dt);
        mix(coordinator.getSession().getPreferencesState());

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

        logLine(coordinator.getSession());
        autoplayStep();
        textInput(input);
        if (app.getApi().isQuitRequested()) {
            window.quit();
        }
    }

    private void mix(PreferencesState preferences) {
        float master = preferences.getMasterVolume();
        audio.setMix("music", master * preferences.getMusicVolume());
        audio.setMix("sound", master * preferences.getSoundVolume());
        audio.setMix("sfx", master * preferences.getSoundVolume());
        audio.setMix("voice", master * preferences.getVoiceVolume());
        audio.setMix("ambient", master * preferences.getAmbientVolume());
    }

    /** Oeffnet die Android-Tastatur fuer {@code input} im Skript und fuer angetippte Textfelder. */
    private void textInput(InputManager input) {
        ScriptSession session = coordinator.getSession();
        boolean asking = session.getRuntime().getStatus() == ScriptRuntime.Status.WAITING_INPUT;
        Screen overlay = coordinator.getScreenManager().getScreen(InputOverlayScreen.SCREEN_NAME);
        if (steps == 0 && asking && overlay instanceof InputOverlayScreen screen && screen.isVisible()
                && !coordinator.getMainMenuScreen().isVisible()) {
            if (!prompted || tapped && coordinator.getScreenManager().getFocusedNode() == screen.getTextInput()) {
                prompted = true;
                tapped = false;
                window.askText(screen.getPromptLabel().getText(), screen.getTextInput().getText(), value -> {
                    screen.getTextInput().setText(value);
                    screen.submitCurrentText(value);
                });
            }
            return;
        }
        prompted = false;
        UiNode focused = coordinator.getScreenManager().getFocusedNode();
        if (tapped && focused instanceof TextInput field) {
            window.askText(field.getPlaceholder(), field.getText(), field::setText);
        }
        tapped = false;
    }

    /** Alle Finger eines Ereignisses. */
    void touch(TouchRouter.Sample sample) {
        if (app != null) {
            router.handle(sample, coordinator, pipeline.getLastLetterboxViewport(), app.getApi().getConfig().logicalWidth(),
                    app.getApi().getConfig().logicalHeight(), this::touch);
        }
    }

    void padKey(int button, boolean down, int deviceId, String name) {
        pad.key(button, down, deviceId, name);
    }

    void padMotion(float[] axes, float hatX, float hatY, int deviceId, String name) {
        pad.motion(axes, hatX, hatY, deviceId, name);
    }

    void padRemoved(int deviceId) {
        if (app != null) {
            pad.removed(deviceId, app.getApi().getInput());
        }
    }

    /** Ob {@link #pause} einen Stand zum Fortsetzen geschrieben hat. */
    boolean resumeSaved() {
        return resumeSaved;
    }

    /**
     * @param action 0 = aufsetzen, 1 = loslassen, 2 = bewegen, 3 = abgebrochen
     * @param x      Pixel
     * @param y      Pixel
     */
    void touch(int action, float x, float y) {
        InputManager input = app == null ? null : app.getApi().getInput();
        if (input == null) {
            return;
        }
        if (action == 0) {
            downX = x;
            downY = y;
            lastY = y;
            dragging = false;
            events.add(() -> input.onCursorPos(x, y));
            events.add(() -> input.onMouseButton(0, 1, 0));
        } else if (action == 2) {
            dragging |= Math.abs(y - downY) > 40 || Math.abs(x - downX) > 40;
            double wheel = (y - lastY) / 60.0;
            lastY = y;
            // Ziehen ist am Desktop das Mausrad (Listen, Verlauf); Regler folgen dem Zeiger.
            events.add(() -> {
                input.onCursorPos(x, y);
                if (dragging) {
                    input.onScroll(0, wheel);
                }
            });
        } else {
            boolean cancel = action == 3 || dragging && Math.abs(y - downY) > Math.abs(x - downX);
            events.add(() -> {
                // Nach dem Wischen darf das Loslassen nichts ausloesen.
                input.onCursorPos(cancel ? -1 : x, cancel ? -1 : y);
                input.onMouseButton(0, 0, 0);
                tapped = !cancel;
            });
            // Kein Zeiger bleibt liegen: sonst sieht der zuletzt getippte Knopf gedrueckt aus.
            events.add(() -> input.onCursorPos(-1, -1));
        }
    }

    /** Zurueck-Taste wie Esc; im Startmenue beendet sie die App. */
    void back() {
        if (app == null) {
            return;
        }
        Screen top = coordinator.getScreenManager().getTopModalScreen();
        if (top != null && MainMenuScreen.SCREEN_NAME.equals(top.getName())) {
            if (mobile.resumable()) {
                coordinator.getScreenManager().hideScreen(MainMenuScreen.SCREEN_NAME);
                return;
            }
            window.quit();
            return;
        }
        InputManager input = app.getApi().getInput();
        events.add(() -> input.onKey(ESCAPE, 0, 1, 0));
        events.add(() -> input.onKey(ESCAPE, 0, 0, 0));
    }

    /** Die verstrichene Zeit nach einer Pause zaehlt nicht. */
    void resume() {
        last = 0;
    }

    /** Einstellungen und Freischaltungen sichern, bevor Android die App beenden darf. */
    void pause() {
        if (coordinator != null) {
            try {
                coordinator.getSession().saveMetaState();
                resumeSaved = running();
                if (resumeSaved) {
                    coordinator.getSession().saveToSlot(RESUME_SLOT, "Fortsetzen", 0, 0, null);
                    logStage("PAUSED", coordinator.getSession());
                }
            } catch (IOException | RuntimeException e) {
                resumeSaved = false;
                Log.w(TAG, "Stand nicht gesichert", e);
            }
        }
    }
}
