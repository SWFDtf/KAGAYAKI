package de.swfdtf.xr;

import java.util.List;
import java.util.Optional;

/**
 * SPI auf die OpenXR-Kernfunktionen, die {@link XrSession} benötigt ({@code #6023}).
 *
 * <p>Eine native Implementierung bildet die Methoden 1:1 auf {@code xrCreateInstance}, {@code xrGetSystem},
 * {@code xrCreateSession}, {@code xrPollEvent}, {@code xrBeginSession}/{@code xrEndSession},
 * {@code xrWaitFrame}/{@code xrBeginFrame}/{@code xrEndFrame}, {@code xrLocateViews} und die Swapchain-Funktionen
 * ab (LWJGL-OpenXR-Binding). {@link SimulatedXrRuntime} ist die headless Referenz. Fehler werden als
 * {@link XrException} mit {@code XrResult}-Code gemeldet.</p>
 */
public interface XrRuntime {

    /**
     * Unterstützte Instanz-Erweiterungen.
     *
     * @return Erweiterungsnamen (z. B. {@code XR_KHR_opengl_enable})
     */
    List<String> supportedExtensions();

    /**
     * Legt eine Instanz an.
     *
     * @param applicationName Anwendungsname
     * @param extensions angeforderte Erweiterungen
     * @return Instanz-Handle
     */
    long createInstance(String applicationName, List<String> extensions);

    /**
     * Ermittelt das HMD-System.
     *
     * @param instance Instanz-Handle
     * @return Systemeigenschaften
     */
    XrSystemInfo getSystem(long instance);

    /**
     * Legt eine Sitzung an; die Laufzeit meldet danach {@code IDLE} und {@code READY}.
     *
     * @param instance Instanz-Handle
     * @param systemId System-Handle
     * @return Sitzungs-Handle
     */
    long createSession(long instance, long systemId);

    /**
     * Holt das nächste Zustandsereignis.
     *
     * @param session Sitzungs-Handle
     * @return neuer Zustand oder leer
     */
    Optional<XrSessionState> pollEvent(long session);

    /**
     * {@code xrBeginSession}.
     *
     * @param session Sitzungs-Handle
     */
    void beginSession(long session);

    /**
     * {@code xrEndSession}.
     *
     * @param session Sitzungs-Handle
     */
    void endSession(long session);

    /**
     * {@code xrRequestExitSession}.
     *
     * @param session Sitzungs-Handle
     */
    void requestExitSession(long session);

    /**
     * {@code xrWaitFrame}.
     *
     * @param session Sitzungs-Handle
     * @return Frame-Zustand
     */
    XrFrameState waitFrame(long session);

    /**
     * {@code xrBeginFrame}.
     *
     * @param session Sitzungs-Handle
     */
    void beginFrame(long session);

    /**
     * {@code xrEndFrame}.
     *
     * @param session Sitzungs-Handle
     * @param displayTimeNanos Anzeigezeitpunkt aus {@link #waitFrame(long)}
     * @param layerCount Anzahl abgegebener Kompositionsebenen
     */
    void endFrame(long session, long displayTimeNanos, int layerCount);

    /**
     * {@code xrLocateViews} für die primäre Stereo-Konfiguration.
     *
     * @param session Sitzungs-Handle
     * @param displayTimeNanos Anzeigezeitpunkt
     * @return Ansichten (links, rechts)
     */
    List<XrView> locateViews(long session, long displayTimeNanos);

    /**
     * Legt eine Swapchain an.
     *
     * @param session Sitzungs-Handle
     * @param width Breite
     * @param height Höhe
     * @param arraySize Array-Ebenen (2 für Multiview/Layered)
     * @return Swapchain-Handle
     */
    long createSwapchain(long session, int width, int height, int arraySize);

    /**
     * Erwirbt und wartet auf das nächste Swapchain-Bild.
     *
     * @param swapchain Swapchain-Handle
     * @return Bildindex
     */
    int acquireSwapchainImage(long swapchain);

    /**
     * Gibt das erworbene Swapchain-Bild frei.
     *
     * @param swapchain Swapchain-Handle
     */
    void releaseSwapchainImage(long swapchain);

    /**
     * Zerstört eine Swapchain.
     *
     * @param swapchain Swapchain-Handle
     */
    void destroySwapchain(long swapchain);

    /**
     * Zerstört eine Sitzung.
     *
     * @param session Sitzungs-Handle
     */
    void destroySession(long session);

    /**
     * Zerstört eine Instanz.
     *
     * @param instance Instanz-Handle
     */
    void destroyInstance(long instance);
}
