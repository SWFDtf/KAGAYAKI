package de.swfdtf.platform;

import java.util.HashMap;
import java.util.Map;

/**
 * Headless-Referenz-Backend für {@link ForceFeedbackDriver} ({@code #2440}): führt Buch über angelegte Effekte,
 * zuletzt gesetzte Kräfte und freigegebene Handles; {@link #disconnect()} simuliert das Abziehen des Geräts.
 */
public final class SimulatedForceFeedbackBackend implements ForceFeedbackBackend {

    /** Erzeugt ein verbundenes Gerät ohne Effekte. */
    public SimulatedForceFeedbackBackend() {
    }

    private final Map<Long, ForceFeedbackEffect> live = new HashMap<>();
    private final Map<Long, Double> lastForce = new HashMap<>();
    private long nextHandle = 100;
    private boolean connected = true;
    private int destroyed;
    private int uploaded;

    @Override
    public String name() {
        return "simulated";
    }

    @Override
    public synchronized boolean connected() {
        return connected;
    }

    /**
     * Simuliert das Trennen des Geräts: weitere {@link #destroy(long)}-Aufrufe schlagen fehl, die Handles sind
     * jedoch erloschen (zählen nicht mehr als live).
     */
    public synchronized void disconnect() {
        connected = false;
    }

    @Override
    public synchronized long upload(ForceFeedbackEffect effect) {
        if (!connected) {
            throw new IllegalStateException("getrennt");
        }
        long handle = nextHandle++;
        live.put(handle, effect);
        uploaded++;
        return handle;
    }

    @Override
    public synchronized void setForce(long handle, double force) {
        if (!live.containsKey(handle)) {
            throw new IllegalStateException("Unbekanntes Handle " + handle);
        }
        lastForce.put(handle, force);
    }

    @Override
    public synchronized void destroy(long handle) {
        if (live.remove(handle) != null) {
            destroyed++;
        }
        lastForce.remove(handle);
        if (!connected) {
            throw new IllegalStateException("Gerät getrennt");
        }
    }

    /**
     * Liefert die Anzahl der noch nicht freigegebenen nativen Handles.
     *
     * @return Anzahl
     */
    public synchronized int liveHandles() {
        return live.size();
    }

    /**
     * Liefert die Anzahl insgesamt freigegebener Handles.
     *
     * @return Anzahl
     */
    public synchronized int destroyedHandles() {
        return destroyed;
    }

    /**
     * Liefert die Anzahl insgesamt angelegter Effekte.
     *
     * @return Anzahl
     */
    public synchronized int uploadedEffects() {
        return uploaded;
    }

    /**
     * Liefert die zuletzt gesetzte Kraft eines Handles.
     *
     * @param handle natives Handle
     * @return Kraft oder {@code 0}
     */
    public synchronized double lastForce(long handle) {
        return lastForce.getOrDefault(handle, 0.0);
    }

    @Override
    public synchronized void close() {
        live.clear();
        lastForce.clear();
        connected = false;
    }
}
