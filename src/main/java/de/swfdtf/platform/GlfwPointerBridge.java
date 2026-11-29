package de.swfdtf.platform;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.InputManager;

import java.util.Objects;

/**
 * Bindet die {@link PointerFrameStream}-Pipeline an die GLFW-Maus-Ereignisse des {@link InputManager}s an
 * (P0-Welle 9b, Nachtrag zu {@code #2425}/{@code #2427}).
 *
 * <p>Die Brücke ist ein reiner Zuhörer ({@link InputManager.RawPointerListener}): Die bestehende Maus-Auswertung des
 * {@code InputManager}s bleibt unverändert, zusätzlich entsteht ein normalisierter Pointer-Strom. GLFW liefert
 * Cursor-Positionen und Fenstergrößen in Fensterpunkten ({@link PointerFrameStream.Units#POINTS}); da beide in
 * derselben Einheit vorliegen, kürzt sich der HiDPI-Faktor heraus und die Brücke rechnet mit Content-Scale 1.
 * GLFW hat keine Touch-/Stift-Ereignisse, daher entsteht nur der Maus-Pointer ({@code HOVER}, {@code DOWN},
 * {@code MOVE}, {@code UP}).</p>
 *
 * <p>Pro Frame ruft {@code EngineApplication.stepOnce} nach dem Polling {@link InputManager#completeFrameInput()} auf;
 * die Brücke holt dann den Frame aus dem Strom ab ({@link #lastFrame()}), sodass sich nichts unbegrenzt
 * aufstaut.</p>
 */
public final class GlfwPointerBridge implements InputManager.RawPointerListener {

    private static final int MOUSE_NATIVE_ID = 0;

    private final PointerFrameStream stream;
    private final int logicalWidth;
    private final int logicalHeight;
    private PointerFrameStream.PointerFrame lastFrame;
    private int lastButtonMask;

    /**
     * Erzeugt eine Brücke für eine logische Auflösung; die Fenstergröße entspricht anfangs der logischen.
     *
     * @param logicalWidth  logische Breite
     * @param logicalHeight logische Höhe
     */
    public GlfwPointerBridge(int logicalWidth, int logicalHeight) {
        this.logicalWidth = logicalWidth;
        this.logicalHeight = logicalHeight;
        this.stream = new PointerFrameStream(PointerFrameStream.Units.POINTS,
                new PointerFrameStream.Letterbox(logicalWidth, logicalHeight, logicalWidth, logicalHeight, 1.0f));
        this.lastFrame = stream.drainFrame();
    }

    /**
     * Installiert eine Brücke am {@link InputManager} der Engine und registriert sie als Dienst
     * ({@code GlfwPointerBridge} und {@link PointerFrameStream}). Wird von {@code EngineApplication.initialize()} per
     * Reflexion aufgerufen.
     *
     * @param api Engine-API
     * @return installierte Brücke
     */
    public static GlfwPointerBridge install(EngineAPI api) {
        Objects.requireNonNull(api, "api");
        GlfwPointerBridge bridge = new GlfwPointerBridge(api.getConfig().logicalWidth(),
                api.getConfig().logicalHeight());
        bridge.attach(api.getInput());
        api.registerService(GlfwPointerBridge.class, bridge);
        api.registerService(PointerFrameStream.class, bridge.stream());
        return bridge;
    }

    /**
     * Hängt die Brücke als {@link InputManager.RawPointerListener} an.
     *
     * @param input Ziel
     */
    public void attach(InputManager input) {
        Objects.requireNonNull(input, "input").setRawPointerListener(this);
    }

    /**
     * Liefert den zugrunde liegenden Pointer-Strom.
     *
     * @return Strom
     */
    public PointerFrameStream stream() {
        return stream;
    }

    /**
     * Liefert den zuletzt abgeschlossenen Frame (nach {@link InputManager#completeFrameInput()}).
     *
     * @return Frame
     */
    public PointerFrameStream.PointerFrame lastFrame() {
        return lastFrame;
    }

    @Override
    public void onCursor(double windowX, double windowY, int buttonMask, long timestampNanos) {
        submit(PointerFrameStream.Phase.MOVE, windowX, windowY, buttonMask, timestampNanos);
    }

    @Override
    public void onButton(int button, boolean pressed, double windowX, double windowY, int buttonMask,
                         long timestampNanos) {
        PointerFrameStream.Phase phase;
        if (pressed) {
            phase = lastButtonMask == 0 ? PointerFrameStream.Phase.DOWN : PointerFrameStream.Phase.MOVE;
        } else {
            phase = buttonMask == 0 ? PointerFrameStream.Phase.UP : PointerFrameStream.Phase.MOVE;
        }
        submit(phase, windowX, windowY, buttonMask, timestampNanos);
    }

    @Override
    public void onWindowSize(int windowWidth, int windowHeight) {
        stream.setLetterbox(new PointerFrameStream.Letterbox(logicalWidth, logicalHeight, windowWidth, windowHeight,
                1.0f));
    }

    @Override
    public void onFrameInputComplete() {
        lastFrame = stream.drainFrame();
    }

    private void submit(PointerFrameStream.Phase phase, double x, double y, int buttonMask, long timestampNanos) {
        lastButtonMask = buttonMask;
        stream.submit(new PointerFrameStream.RawPointer(PointerFrameStream.PointerKind.MOUSE, MOUSE_NATIVE_ID, phase,
                (float) x, (float) y, buttonMask != 0 ? 1.0f : 0.0f, 0.0f, 0.0f, buttonMask, timestampNanos));
    }
}
