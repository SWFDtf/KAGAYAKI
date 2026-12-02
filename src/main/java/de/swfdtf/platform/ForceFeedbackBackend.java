package de.swfdtf.platform;

/**
 * SPI eines physischen Force-Feedback-Geräts ({@code #2440}): DirectInput (Windows), {@code evdev ff_effect}
 * (Linux) oder ForceFeedback (macOS). Der {@link ForceFeedbackDriver} berechnet Kräfte und Hüllkurven; das Backend
 * überträgt nur Handles und Kraftwerte. Headless-Referenz: {@link SimulatedForceFeedbackBackend}.
 */
public interface ForceFeedbackBackend extends AutoCloseable {

    /**
     * Liefert den Namen des Backends.
     *
     * @return Name (z. B. {@code directinput}, {@code evdev}, {@code macos-ff})
     */
    String name();

    /**
     * Ob das Gerät noch angeschlossen ist.
     *
     * @return {@code false} nach Disconnect
     */
    boolean connected();

    /**
     * Legt einen Effekt im Gerät an.
     *
     * @param effect Effekt
     * @return natives Handle
     * @throws IllegalStateException wenn das Gerät getrennt ist
     */
    long upload(ForceFeedbackEffect effect);

    /**
     * Setzt die aktuelle Kraft eines Effekts.
     *
     * @param handle natives Handle
     * @param force  Kraft in {@code [-1, 1]}
     */
    void setForce(long handle, double force);

    /**
     * Gibt ein natives Handle frei. Darf bei getrenntem Gerät eine {@link RuntimeException} werfen.
     *
     * @param handle natives Handle
     */
    void destroy(long handle);

    /**
     * Schließt das Gerät.
     */
    @Override
    void close();
}
