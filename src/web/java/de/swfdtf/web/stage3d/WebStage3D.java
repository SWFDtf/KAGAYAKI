package de.swfdtf.web.stage3d;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.graphics.stage3d.Stage3DMeshes;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.graphics.stage3d.render.Stage3DQuality;
import de.swfdtf.graphics.stage3d.render.Stage3DRenderer;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.Stage3DMeshLoader;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Float32Array;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

/**
 * 3D-Buehne im Browser: eigene WebGL-2-Flaeche hinter der DOM-Oberflaeche, Bildschleife mit
 * {@code requestAnimationFrame}, solange die Buehne steht, und die Eingaben mit denselben Regeln wie am Desktop
 * ({@code Stage3DControls}). Die Geraeteseite liegt in {@code stage3d.js}.
 */
public final class WebStage3D {

    private static final float LOOK_DEGREES_PER_SECOND = 150;
    private static final float LOOK_DEGREES_PER_PIXEL = 0.12f;
    private static final double LONGEST_STEP = 0.1;

    // Plaetze in poll(), siehe stage3d.js.
    private static final int KEY_FORWARD = 0;
    private static final int KEY_RIGHT = 1;
    private static final int STICK_X = 2;
    private static final int STICK_Y = 3;
    private static final int DPAD_X = 4;
    private static final int DPAD_Y = 5;
    private static final int TURN_X = 6;
    private static final int TURN_Y = 7;
    private static final int MOUSE_X = 8;
    private static final int MOUSE_Y = 9;
    private static final int SPRINT = 10;
    private static final int KEY_E = 11;
    private static final int KEY_T = 12;
    private static final int SPACE = 13;
    private static final int PAD_A = 14;
    private static final int PAD_X = 15;
    private static final int PAD_B = 16;
    private static final int PAD_L3 = 17;
    private static final int CLICK = 18;
    private static final int ACTION_BUTTON = 19;
    private static final int CAMERA_BUTTON = 20;
    private static final int PAD_CONNECTED = 21;
    private static final int LOCKED = 22;
    private static final int CANCELLED = 23;

    private final ScriptRuntime runtime;
    private final WebStage3DAssets assets;
    private final DoubleConsumer step;
    private final Stage3DQuality quality = new Stage3DQuality();
    private WebGl3 gl;
    private Stage3DRenderer renderer;
    private boolean failed;
    private boolean lost;
    private boolean driving;
    private boolean menuMode;
    private boolean keysArmed;
    private boolean padArmed;
    private boolean inDialogue;
    private boolean wasPaused;
    private double last;

    private WebStage3D(ScriptRuntime runtime, WebStage3DAssets assets, DoubleConsumer step) {
        this.runtime = runtime;
        this.assets = assets;
        this.step = step;
    }

    /**
     * Laedt die 3D-Assets und haengt die Buehne an; vor {@code runtime.start()} aus {@code main} aufrufen.
     *
     * @param runtime Laufzeit
     * @param engine  Engine der Laufzeit
     * @param step    Spielschritt mit der Bildzeit in Sekunden, ersetzt den Zeitgeber, solange {@link #driving()}
     * @return Buehne oder {@code null}, wenn das Projekt ohne 3D gebaut wurde
     */
    public static WebStage3D connect(ScriptRuntime runtime, EngineAPI engine, DoubleConsumer step) {
        WebStage3DAssets assets = WebStage3DAssets.load(WebStage3D::warn);
        if (assets == null) {
            return null;
        }
        engine.registerService(Stage3DMeshes.class, new Stage3DMeshLoader(assets::bytes, WebStage3D::warn));
        WebStage3D stage = new WebStage3D(runtime, assets, step);
        script(() -> stage.start());
        return stage;
    }

    /**
     * Ob die Buehne steht und die Bildschleife das Spiel weiterrechnet.
     *
     * @return {@code true}, solange der Zeitgeber aussetzen soll
     */
    public boolean driving() {
        return driving;
    }

    /**
     * Setzt Tastenhinweise ein.
     *
     * @param text Zeile mit {@code {action:interact}}
     * @return Zeile mit {@code [E]} bzw. {@code [A]} beim Gamepad
     */
    public static String hints(String text) {
        return text.replace("{action:interact}", pad() ? "[A]" : "[E]");
    }

    private void start() {
        watch(canvas(), () -> lost = true, () -> {
            // Alle GL-Objekte sind weg: Anbindung und Renderer neu.
            lost = false;
            gl = null;
            renderer = null;
        });
        animate(this::frame);
    }

    private void frame(double millis) {
        double seconds = last == 0 ? 0 : Math.min(LONGEST_STEP, Math.max(0, millis - last) / 1000.0);
        last = millis;
        if (!runtime.getStage3d().active()) {
            if (driving) {
                driving = false;
                menuMode = false;
                update("", false, false, -1, -1, -1, -1);
            }
            return;
        }
        driving = true;
        boolean lock = input((float) seconds);
        step.accept(seconds);
        draw((float) seconds);
        overlay(lock);
    }

    /** Liest die Geraete und gibt die Eingaben an die Laufzeit; Ergebnis: Maus soll gefangen sein. */
    private boolean input(float seconds) {
        Float32Array raw = poll();
        float[] v = raw.copyToJavaArray();
        Stage3DSimulation sim = runtime.getStage3dSimulation();
        ScriptRuntime.Status status = runtime.getStatus();
        boolean menuOpen = paused();
        boolean asking = status == ScriptRuntime.Status.WAITING_MENU || status == ScriptRuntime.Status.WAITING_INPUT;
        boolean world = status != ScriptRuntime.Status.ENDED;
        boolean playable = world && !sim.debug() && !asking;
        if (!world || v[PAD_CONNECTED] == 0) {
            menuMode = false;
        } else if (!menuOpen && !wasPaused) {
            // wasPaused: B, das gerade das Spielmenue schliesst, beendet nicht zugleich den Menuemodus.
            if (v[PAD_L3] != 0 && playable) {
                menuMode = !menuMode;
            } else if (v[PAD_B] != 0) {
                menuMode = false;
            }
        }
        wasPaused = menuOpen;
        boolean walking = playable && !menuOpen && !menuMode;
        // Wem die Tasten gehoeren, gilt vom vorigen Bild: ein Druck, der gerade den Dialog weiterblaettert oder ein
        // Menue schliesst, interagiert nicht zugleich.
        final boolean keys = keysArmed;
        final boolean padKeys = padArmed;
        final boolean dialogue = inDialogue;
        boolean captures = sim.exploring()
                && (sim.settings().together() || status == ScriptRuntime.Status.EXPLORING);
        keysArmed = !menuOpen && !menuMode && captures;
        inDialogue = status == ScriptRuntime.Status.WAITING_DIALOGUE;
        padArmed = keysArmed && !asking && !inDialogue;
        Float32Array moves = takePointers();
        if (v[CANCELLED] != 0) {
            sim.releasePointers();
        }
        if (menuOpen || menuMode || !captures) {
            // Ein hier losgelassener Finger kaeme nie an: die Simulation vergisst alle.
            sim.releasePointers();
            runtime.setStage3dInput(Stage3DInput.NONE, menuOpen || menuMode);
        } else {
            runtime.setStage3dInput(read(v, moves.copyToJavaArray(), seconds, keys, padKeys), false);
            if (keys && (v[KEY_T] != 0 || v[CAMERA_BUTTON] != 0)) {
                sim.toggleCamera();
            }
        }
        // Bei flow = together bleibt die Maus im Dialog gefangen, der Klick blaettert weiter.
        if (v[CLICK] != 0 && dialogue && !menuOpen && v[LOCKED] != 0) {
            runtime.advance();
        }
        return walking && sim.exploring() && sim.settings().mouseLock();
    }

    private static Stage3DInput read(float[] v, float[] moves, float seconds, boolean keys, boolean padKeys) {
        float forward = v[KEY_FORWARD] - v[STICK_Y] + v[DPAD_Y];
        float right = v[KEY_RIGHT] + v[STICK_X] + v[DPAD_X];
        float turn = LOOK_DEGREES_PER_SECOND * seconds;
        float yaw = -v[TURN_X] * turn - v[MOUSE_X] * LOOK_DEGREES_PER_PIXEL;
        float pitch = -v[TURN_Y] * turn - v[MOUSE_Y] * LOOK_DEGREES_PER_PIXEL;
        boolean interact = keys && (v[KEY_E] != 0 || v[ACTION_BUTTON] != 0)
                || padKeys && (v[PAD_A] != 0 || v[PAD_X] != 0 || v[CLICK] != 0);
        List<Stage3DInput.Pointer> pointers = new ArrayList<>(moves.length / 4);
        Stage3DInput.Phase[] phases = Stage3DInput.Phase.values();
        for (int i = 0; i + 3 < moves.length; i += 4) {
            pointers.add(new Stage3DInput.Pointer((long) moves[i], phases[(int) moves[i + 1]], moves[i + 2],
                    moves[i + 3]));
        }
        return new Stage3DInput(clamp(forward), clamp(right), 0, yaw, pitch, interact, pointers, viewWidth(),
                viewHeight(), v[SPRINT] != 0, padKeys && v[SPACE] != 0);
    }

    private void draw(float seconds) {
        if (failed || lost) {
            return;
        }
        resize();
        try {
            if (renderer == null) {
                gl = new WebGl3(canvas());
                renderer = new Stage3DRenderer(gl, assets, WebStage3D::warn);
                mark(gl.renderer());
            }
            quality.frame(seconds);
            renderer.setQuality(quality.scale(), quality.shadowSize());
            gl.viewport(0, 0, width(), height());
            renderer.render(runtime.getStage3d());
            drawn(quality.scale());
        } catch (IllegalStateException ex) {
            // Einmal melden, das Spiel laeuft ohne 3D weiter.
            failed = true;
            warn("3D abgeschaltet: " + ex.getMessage());
        }
    }

    private void overlay(boolean lock) {
        Stage3DSimulation sim = runtime.getStage3dSimulation();
        boolean asking = runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU
                || runtime.getStatus() == ScriptRuntime.Status.WAITING_INPUT;
        String mode = menuMode ? "menu" : keysArmed && !asking ? "walk" : "stage";
        boolean crosshair = lock && (locked() || pad());
        float[] stick = sim.stick();
        boolean shown = stick.length == 4;
        update(mode, lock, crosshair, shown ? stick[0] : -1, shown ? stick[1] : -1, shown ? stick[2] : -1,
                shown ? stick[3] : -1);
    }

    private static float clamp(float value) {
        return Math.max(-1, Math.min(1, value));
    }

    @JSFunctor
    private interface Action extends JSObject {
        void run();
    }

    @JSFunctor
    private interface Frame extends JSObject {
        void frame(double millis);
    }

    // stage3d.js wird erst bei 3D-Projekten geladen.
    @JSBody(params = "ready", script = """
            const script = document.createElement('script');
            script.src = 'stage3d.js';
            script.onload = () => ready();
            document.body.appendChild(script);""")
    private static native void script(Action ready);

    @JSBody(params = "next", script = """
            const loop = (now) => { requestAnimationFrame(loop); next(now); };
            requestAnimationFrame(loop);""")
    private static native void animate(Frame next);

    @JSBody(params = {"canvas", "lost", "restored"}, script = """
            canvas.addEventListener('webglcontextlost', e => { e.preventDefault(); lost(); });
            canvas.addEventListener('webglcontextrestored', () => restored());""")
    private static native void watch(JSObject canvas, Action lost, Action restored);

    @JSBody(script = "return window.kagayakiStage3d.canvas;")
    private static native JSObject canvas();

    @JSBody(script = "window.kagayakiStage3d.resize();")
    private static native void resize();

    @JSBody(script = "return window.kagayakiStage3d.canvas.width;")
    private static native int width();

    @JSBody(script = "return window.kagayakiStage3d.canvas.height;")
    private static native int height();

    @JSBody(script = "return window.innerWidth;")
    private static native float viewWidth();

    @JSBody(script = "return window.innerHeight;")
    private static native float viewHeight();

    @JSBody(script = "return window.kagayakiStage3d.poll();")
    private static native Float32Array poll();

    @JSBody(script = "return window.kagayakiStage3d.takePointers();")
    private static native Float32Array takePointers();

    @JSBody(params = {"mode", "lock", "crosshair", "x", "y", "kx", "ky"}, script = """
            window.kagayakiStage3d.update(mode, lock, crosshair, x, y, kx, ky);""")
    private static native void update(String mode, boolean lock, boolean crosshair, float x, float y, float kx,
                                      float ky);

    // Verlauf/Menü (input.js), Start-, Pausen- und Speichermenü und modale Screens halten die Bühne an.
    @JSBody(script = """
            return document.body.dataset.paused === 'true' || !!document.querySelector('.kg-modal');""")
    private static native boolean paused();

    @JSBody(script = "return document.body.dataset.input === 'pad';")
    private static native boolean pad();

    @JSBody(script = "return document.pointerLockElement === window.kagayakiStage3d.canvas;")
    private static native boolean locked();

    // Fuer Tests und Messungen.
    @JSBody(params = "renderer", script = "window.kagayakiStage3d.renderer = renderer;")
    private static native void mark(String renderer);

    @JSBody(params = "scale", script = """
            const s = window.kagayakiStage3d; s.frames = (s.frames || 0) + 1; s.scale = scale;""")
    private static native void drawn(float scale);

    @JSBody(params = "message", script = "console.warn(message);")
    private static native void warn(String message);
}
