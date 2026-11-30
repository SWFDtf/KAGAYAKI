package de.swfdtf.xr;

import de.swfdtf.core.FrameDriver;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * OpenXR-Sitzungsverwaltung ({@code #6023}): verwaltet Instanz, System, Sitzung und Swapchain über die SPI
 * {@link XrRuntime} und treibt den Sitzungszustandsautomaten als {@link FrameDriver.FrameCallback}.
 *
 * <p>Pro Frame werden zuerst alle Zustandsereignisse verarbeitet ({@code READY} → {@code xrBeginSession},
 * {@code STOPPING} → {@code xrEndSession}, {@code EXITING}/{@code LOSS_PENDING} → Abbau aller Handles und Ende
 * des Treibers). Solange die Sitzung läuft, folgt {@code waitFrame} → {@code beginFrame} → (nur in
 * {@code VISIBLE}/{@code FOCUSED}: {@code locateViews}, Swapchain-Bild erwerben, {@link XrFrameRenderer},
 * freigeben) → {@code endFrame}. Die Swapchain ist eine Array-Textur mit einer Ebene je Auge, passend zum
 * Multiview-/Layered-Pfad des {@link StereoRenderer}. Nicht thread-sicher; läuft auf dem Frame-Thread.</p>
 */
public final class XrSession implements FrameDriver.FrameCallback, AutoCloseable {

    /** Pflicht-Erweiterung für den OpenGL-Renderpfad. */
    public static final String GL_EXTENSION = "XR_KHR_opengl_enable";

    private final XrRuntime runtime;
    private final String applicationName;
    private final XrFrameRenderer renderer;
    private final List<XrSessionState> history = new ArrayList<>();
    private long instance;
    private long session;
    private long swapchain;
    private XrSystemInfo system;
    private XrSessionState state = XrSessionState.UNKNOWN;
    private boolean running;
    private boolean exitRequested;
    private boolean exitSent;
    private boolean lost;
    private boolean ended;
    private long renderedFrames;
    private long submittedFrames;

    /**
     * Erzeugt die Sitzungsverwaltung (noch ohne OpenXR-Handles).
     *
     * @param runtime OpenXR-Laufzeit
     * @param applicationName Anwendungsname
     * @param renderer Frame-Renderer
     */
    public XrSession(XrRuntime runtime, String applicationName, XrFrameRenderer renderer) {
        this.runtime = Objects.requireNonNull(runtime, "runtime");
        this.applicationName = Objects.requireNonNull(applicationName, "applicationName");
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    /**
     * Legt Instanz, System, Sitzung und Stereo-Swapchain an.
     *
     * @throws XrException wenn die Laufzeit die GL-Erweiterung nicht bietet oder einen Fehler meldet
     * @throws IllegalStateException wenn bereits geöffnet
     */
    public void open() {
        if (instance != 0) {
            throw new IllegalStateException("XR-Sitzung bereits geöffnet");
        }
        if (!runtime.supportedExtensions().contains(GL_EXTENSION)) {
            throw new XrException("XR_ERROR_EXTENSION_NOT_PRESENT", GL_EXTENSION);
        }
        instance = runtime.createInstance(applicationName, List.of(GL_EXTENSION));
        system = runtime.getSystem(instance);
        session = runtime.createSession(instance, system.systemId());
        swapchain = runtime.createSwapchain(session, system.recommendedWidth(), system.recommendedHeight(),
                system.viewCount());
        ended = false;
    }

    /**
     * Öffnet die Sitzung und lässt sie vom Treiber takten, bis die Laufzeit {@code EXITING} oder
     * {@code LOSS_PENDING} meldet.
     *
     * @param driver Frame-Treiber
     */
    public void run(FrameDriver driver) {
        if (instance == 0) {
            open();
        }
        driver.start(this);
    }

    @Override
    public boolean onFrame(long timestampNanos) {
        if (ended) {
            return false;
        }
        for (Optional<XrSessionState> event = runtime.pollEvent(session); event.isPresent();
                event = ended ? Optional.empty() : runtime.pollEvent(session)) {
            handle(event.get());
        }
        if (ended) {
            return false;
        }
        if (exitRequested && running && !exitSent) {
            runtime.requestExitSession(session);
            exitSent = true;
        }
        if (running) {
            frame();
        }
        return true;
    }

    private void handle(XrSessionState next) {
        state = next;
        history.add(next);
        switch (next) {
            case READY -> {
                runtime.beginSession(session);
                running = true;
            }
            case STOPPING -> {
                runtime.endSession(session);
                running = false;
            }
            case LOSS_PENDING -> {
                lost = true;
                teardown();
            }
            case EXITING -> teardown();
            default -> {
            }
        }
    }

    private void frame() {
        XrFrameState frameState = runtime.waitFrame(session);
        runtime.beginFrame(session);
        int layers = 0;
        if (frameState.shouldRender() && state.shouldRender()) {
            List<XrView> views = runtime.locateViews(session, frameState.predictedDisplayTimeNanos());
            int image = runtime.acquireSwapchainImage(swapchain);
            try {
                renderer.render(renderedFrames, views, image);
            } finally {
                runtime.releaseSwapchainImage(swapchain);
            }
            renderedFrames++;
            layers = 1;
        }
        runtime.endFrame(session, frameState.predictedDisplayTimeNanos(), layers);
        submittedFrames++;
    }

    private void teardown() {
        running = false;
        if (swapchain != 0) {
            runtime.destroySwapchain(swapchain);
            swapchain = 0;
        }
        if (session != 0) {
            runtime.destroySession(session);
            session = 0;
        }
        if (instance != 0) {
            runtime.destroyInstance(instance);
            instance = 0;
        }
        ended = true;
    }

    /** Bittet die Laufzeit um ein geordnetes Sitzungsende ({@code xrRequestExitSession} im nächsten Frame). */
    public void requestExit() {
        exitRequested = true;
    }

    /**
     * Letzter gemeldeter Sitzungszustand.
     *
     * @return Zustand
     */
    public XrSessionState state() {
        return state;
    }

    /**
     * Alle bisher gemeldeten Zustände in Reihenfolge.
     *
     * @return Zustandsverlauf
     */
    public List<XrSessionState> stateHistory() {
        return List.copyOf(history);
    }

    /**
     * Systemeigenschaften nach {@link #open()}.
     *
     * @return System oder {@code null}
     */
    public XrSystemInfo system() {
        return system;
    }

    /**
     * Anzahl gerenderter Frames.
     *
     * @return Zähler
     */
    public long renderedFrames() {
        return renderedFrames;
    }

    /**
     * Anzahl abgegebener Frames ({@code xrEndFrame}).
     *
     * @return Zähler
     */
    public long submittedFrames() {
        return submittedFrames;
    }

    /**
     * Gibt an, ob die Sitzung durch {@code LOSS_PENDING} endete.
     *
     * @return {@code true} nach Sitzungsverlust
     */
    public boolean lost() {
        return lost;
    }

    /**
     * Gibt an, ob alle Handles abgebaut sind.
     *
     * @return {@code true} nach {@code EXITING}/{@code LOSS_PENDING} oder {@link #close()}
     */
    public boolean ended() {
        return ended;
    }

    /** Baut alle noch offenen Handles ab (ohne geordnetes Sitzungsende). */
    @Override
    public void close() {
        if (instance != 0) {
            teardown();
        }
    }
}
