package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Headless Referenz-Laufzeit für {@link XrRuntime} ({@code #6023}), angelehnt an XR-Simulatoren.
 *
 * <p>Bildet den OpenXR-Sitzungszustandsautomaten nach: nach {@code createSession} meldet sie {@code IDLE} und
 * {@code READY}; nach {@code beginSession} steigt sie bei aufeinanderfolgenden {@code waitFrame}-Aufrufen über
 * {@code SYNCHRONIZED} und {@code VISIBLE} auf {@code FOCUSED}; {@code requestExitSession} führt über
 * {@code VISIBLE}/{@code SYNCHRONIZED} nach {@code STOPPING}; {@code endSession} meldet {@code IDLE} und
 * {@code EXITING}. {@link #scheduleSessionLoss(int)} simuliert {@code LOSS_PENDING}. Jede Verletzung der
 * OpenXR-Aufrufreihenfolge wird als {@link XrException} mit passendem {@code XrResult} gemeldet und in
 * {@link #errorCount()} gezählt. Ein Gerät mit 90 Hz, 64 mm Augenabstand und asymmetrischem Sichtfeld.</p>
 */
public final class SimulatedXrRuntime implements XrRuntime {

    /** Frame-Periode des simulierten HMD (90 Hz). */
    public static final long FRAME_PERIOD_NANOS = 11_111_111L;

    /** Simulierter Augenabstand in Metern. */
    public static final float IPD = 0.064f;

    private static final int SWAPCHAIN_IMAGES = 3;

    private final Deque<XrSessionState> events = new ArrayDeque<>();
    private final Map<Long, int[]> swapchains = new HashMap<>();
    private long nextHandle = 1;
    private long instance;
    private long session;
    private XrSessionState queuedState = XrSessionState.UNKNOWN;
    private XrSessionState deliveredState = XrSessionState.UNKNOWN;
    private boolean begun;
    private boolean frameWaited;
    private boolean frameBegun;
    private boolean exitRequested;
    private long frames;
    private long lastDisplayTime;
    private int lossAfterFrames = -1;
    private int errors;
    private XrPose headPose;

    /** Erzeugt eine Laufzeit ohne Instanz und Sitzung. */
    public SimulatedXrRuntime() {
    }

    @Override
    public List<String> supportedExtensions() {
        return List.of("XR_KHR_opengl_enable", "XR_KHR_composition_layer_depth", "XR_EXT_debug_utils");
    }

    @Override
    public long createInstance(String applicationName, List<String> extensions) {
        require(instance == 0, "XR_ERROR_LIMIT_REACHED", "Instanz existiert bereits");
        require(applicationName != null && !applicationName.isBlank(), "XR_ERROR_NAME_INVALID", "Anwendungsname");
        for (String ext : extensions) {
            require(supportedExtensions().contains(ext), "XR_ERROR_EXTENSION_NOT_PRESENT", ext);
        }
        instance = nextHandle++;
        return instance;
    }

    @Override
    public XrSystemInfo getSystem(long instanceHandle) {
        require(instanceHandle == instance && instance != 0, "XR_ERROR_HANDLE_INVALID", "Instanz");
        return new XrSystemInfo(1000L, "KAGAYAKI Simulated HMD", 2, 1832, 1920);
    }

    @Override
    public long createSession(long instanceHandle, long systemId) {
        require(instanceHandle == instance && instance != 0, "XR_ERROR_HANDLE_INVALID", "Instanz");
        require(systemId == 1000L, "XR_ERROR_SYSTEM_INVALID", "System");
        require(session == 0, "XR_ERROR_LIMIT_REACHED", "Sitzung existiert bereits");
        session = nextHandle++;
        queue(XrSessionState.IDLE);
        queue(XrSessionState.READY);
        return session;
    }

    @Override
    public Optional<XrSessionState> pollEvent(long sessionHandle) {
        checkSession(sessionHandle);
        XrSessionState next = events.pollFirst();
        if (next != null) {
            deliveredState = next;
        }
        return Optional.ofNullable(next);
    }

    @Override
    public void beginSession(long sessionHandle) {
        checkSession(sessionHandle);
        require(!begun, "XR_ERROR_SESSION_RUNNING", "Sitzung läuft bereits");
        require(deliveredState == XrSessionState.READY, "XR_ERROR_SESSION_NOT_READY", "Zustand " + deliveredState);
        begun = true;
    }

    @Override
    public void endSession(long sessionHandle) {
        checkSession(sessionHandle);
        require(begun, "XR_ERROR_SESSION_NOT_RUNNING", "Sitzung läuft nicht");
        require(deliveredState == XrSessionState.STOPPING, "XR_ERROR_SESSION_NOT_STOPPING",
                "Zustand " + deliveredState);
        require(!frameBegun, "XR_ERROR_CALL_ORDER_INVALID", "offener Frame");
        begun = false;
        frameWaited = false;
        queue(XrSessionState.IDLE);
        queue(XrSessionState.EXITING);
    }

    @Override
    public void requestExitSession(long sessionHandle) {
        checkSession(sessionHandle);
        require(begun, "XR_ERROR_SESSION_NOT_RUNNING", "Sitzung läuft nicht");
        exitRequested = true;
        if (queuedState == XrSessionState.FOCUSED) {
            queue(XrSessionState.VISIBLE);
        }
        if (queuedState == XrSessionState.VISIBLE) {
            queue(XrSessionState.SYNCHRONIZED);
        }
        if (queuedState == XrSessionState.SYNCHRONIZED || queuedState == XrSessionState.READY) {
            queue(XrSessionState.STOPPING);
        }
    }

    @Override
    public XrFrameState waitFrame(long sessionHandle) {
        checkSession(sessionHandle);
        require(begun, "XR_ERROR_SESSION_NOT_RUNNING", "waitFrame außerhalb der Sitzung");
        require(!frameWaited, "XR_ERROR_CALL_ORDER_INVALID", "waitFrame ohne beginFrame");
        frameWaited = true;
        frames++;
        lastDisplayTime = frames * FRAME_PERIOD_NANOS;
        if (lossAfterFrames >= 0 && frames >= lossAfterFrames && queuedState != XrSessionState.LOSS_PENDING) {
            queue(XrSessionState.LOSS_PENDING);
        } else if (!exitRequested && events.isEmpty()) {
            switch (deliveredState) {
                case READY -> queue(XrSessionState.SYNCHRONIZED);
                case SYNCHRONIZED -> queue(XrSessionState.VISIBLE);
                case VISIBLE -> queue(XrSessionState.FOCUSED);
                default -> {
                }
            }
        }
        return new XrFrameState(lastDisplayTime, deliveredState.shouldRender());
    }

    @Override
    public void beginFrame(long sessionHandle) {
        checkSession(sessionHandle);
        require(frameWaited, "XR_ERROR_CALL_ORDER_INVALID", "beginFrame ohne waitFrame");
        require(!frameBegun, "XR_ERROR_CALL_ORDER_INVALID", "beginFrame doppelt");
        frameWaited = false;
        frameBegun = true;
    }

    @Override
    public void endFrame(long sessionHandle, long displayTimeNanos, int layerCount) {
        checkSession(sessionHandle);
        require(frameBegun, "XR_ERROR_CALL_ORDER_INVALID", "endFrame ohne beginFrame");
        require(displayTimeNanos == lastDisplayTime, "XR_ERROR_TIME_INVALID", "falscher Anzeigezeitpunkt");
        require(layerCount >= 0, "XR_ERROR_VALIDATION_FAILURE", "layerCount");
        for (int[] chain : swapchains.values()) {
            require(chain[1] == 0, "XR_ERROR_CALL_ORDER_INVALID", "Swapchain-Bild nicht freigegeben");
        }
        frameBegun = false;
    }

    @Override
    public List<XrView> locateViews(long sessionHandle, long displayTimeNanos) {
        checkSession(sessionHandle);
        require(begun, "XR_ERROR_SESSION_NOT_RUNNING", "locateViews außerhalb der Sitzung");
        XrPose head = headPose != null ? headPose
                : XrPose.at(0, 1.6f + 0.01f * (float) Math.sin(displayTimeNanos / 1e9), 0);
        return List.of(
                new XrView(eyePose(head, -IPD / 2), new XrFov(-0.96f, 0.78f, 0.84f, -0.96f)),
                new XrView(eyePose(head, IPD / 2), new XrFov(-0.78f, 0.96f, 0.84f, -0.96f)));
    }

    /**
     * Setzt eine feste Kopfpose im {@code STAGE}-Raum ({@code #6028}); ohne Aufruf steht der Kopf bei 1,6 m.
     *
     * @param pose Kopfpose oder {@code null} für das Standardverhalten
     */
    public void setHeadPose(XrPose pose) {
        headPose = pose;
    }

    private static XrPose eyePose(XrPose head, float offset) {
        Vector3f p = new Quaternionf(head.qx(), head.qy(), head.qz(), head.qw())
                .transform(new Vector3f(offset, 0, 0))
                .add(head.px(), head.py(), head.pz());
        return new XrPose(p.x, p.y, p.z, head.qx(), head.qy(), head.qz(), head.qw());
    }

    @Override
    public long createSwapchain(long sessionHandle, int width, int height, int arraySize) {
        checkSession(sessionHandle);
        require(width > 0 && height > 0 && width <= 8192 && height <= 8192, "XR_ERROR_SWAPCHAIN_RECT_INVALID",
                width + "x" + height);
        require(arraySize >= 1 && arraySize <= 2, "XR_ERROR_VALIDATION_FAILURE", "arraySize " + arraySize);
        long handle = nextHandle++;
        swapchains.put(handle, new int[] {0, 0});
        return handle;
    }

    @Override
    public int acquireSwapchainImage(long swapchain) {
        int[] chain = swapchains.get(swapchain);
        require(chain != null, "XR_ERROR_HANDLE_INVALID", "Swapchain");
        require(chain[1] == 0, "XR_ERROR_CALL_ORDER_INVALID", "Bild bereits erworben");
        chain[1] = 1;
        int index = chain[0];
        chain[0] = (chain[0] + 1) % SWAPCHAIN_IMAGES;
        return index;
    }

    @Override
    public void releaseSwapchainImage(long swapchain) {
        int[] chain = swapchains.get(swapchain);
        require(chain != null, "XR_ERROR_HANDLE_INVALID", "Swapchain");
        require(chain[1] == 1, "XR_ERROR_CALL_ORDER_INVALID", "kein Bild erworben");
        chain[1] = 0;
    }

    @Override
    public void destroySwapchain(long swapchain) {
        require(swapchains.remove(swapchain) != null, "XR_ERROR_HANDLE_INVALID", "Swapchain");
    }

    @Override
    public void destroySession(long sessionHandle) {
        checkSession(sessionHandle);
        require(swapchains.isEmpty(), "XR_ERROR_VALIDATION_FAILURE", "Swapchains nicht zerstört");
        session = 0;
        begun = false;
        frameWaited = false;
        frameBegun = false;
        exitRequested = false;
        events.clear();
        queuedState = XrSessionState.UNKNOWN;
        deliveredState = XrSessionState.UNKNOWN;
    }

    @Override
    public void destroyInstance(long instanceHandle) {
        require(instanceHandle == instance && instance != 0, "XR_ERROR_HANDLE_INVALID", "Instanz");
        require(session == 0, "XR_ERROR_VALIDATION_FAILURE", "Sitzung nicht zerstört");
        instance = 0;
    }

    /**
     * Simuliert einen Sitzungsverlust ({@code LOSS_PENDING}) nach einer Anzahl Frames.
     *
     * @param afterFrames Frames bis zum Verlust
     */
    public void scheduleSessionLoss(int afterFrames) {
        lossAfterFrames = afterFrames;
    }

    /**
     * Anzahl gemeldeter OpenXR-Fehler.
     *
     * @return Fehlerzähler
     */
    public int errorCount() {
        return errors;
    }

    /**
     * Anzahl bisheriger {@code waitFrame}-Aufrufe.
     *
     * @return Frames
     */
    public long frameCount() {
        return frames;
    }

    /**
     * Gibt an, ob noch Instanz oder Sitzung existieren.
     *
     * @return {@code true} bei offenen Handles
     */
    public boolean hasLiveHandles() {
        return instance != 0 || session != 0 || !swapchains.isEmpty();
    }

    private void queue(XrSessionState state) {
        events.addLast(state);
        queuedState = state;
    }

    private void checkSession(long sessionHandle) {
        require(sessionHandle == session && session != 0, "XR_ERROR_HANDLE_INVALID", "Sitzung");
    }

    private void require(boolean condition, String result, String message) {
        if (!condition) {
            errors++;
            throw new XrException(result, message);
        }
    }
}
