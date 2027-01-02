package de.swfdtf.core;

/**
 * Macht aus bewusstem Blinzeln einen Switch-Taster ({@code #2561}).
 */
public final class BlinkSwitchAdapter implements VirtualActionSource {

    /** Ab dieser Dauer gilt ein Lidschluss als Absicht. */
    public static final long VOLUNTARY_MS = 350L;

    private int pending;

    /** Erstellt den Adapter. */
    public BlinkSwitchAdapter() {
    }

    /**
     * Meldet einen Lidschluss des Eye-Trackers oder der Kamera.
     *
     * @param durationMs Dauer
     */
    public synchronized void blink(long durationMs) {
        if (durationMs > VOLUNTARY_MS) {
            pending++;
        }
    }

    @Override
    public String id() {
        return "blink";
    }

    @Override
    public Kind kind() {
        return Kind.SWITCH;
    }

    @Override
    public synchronized void poll(long frame, Sink sink) {
        for (; pending > 0; pending--) {
            sink.emit(AccessibilityInputBus.VirtualAction.CONFIRM, AccessibilityInputBus.Phase.TAP);
        }
    }
}
