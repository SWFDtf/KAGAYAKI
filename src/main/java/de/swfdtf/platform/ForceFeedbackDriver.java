package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Force-Feedback-Treiber ({@code #2440}): spielt {@link ForceFeedbackEffect}s auf einem
 * {@link ForceFeedbackBackend} ab. Der Treiber verwaltet die Effektuhr, berechnet je Tick die Kraft jedes Effekts
 * samt Hüllkurve (Attack, Sustain, Fade), klammert die Einzelkräfte und die Summe sicher auf {@code [-1.0, 1.0]}
 * und gibt native Handles frei, sobald ein Effekt endet, gestoppt wird oder das Gerät getrennt wurde.
 * Thread-sicher (alle Methoden synchronisiert).
 */
public final class ForceFeedbackDriver implements AutoCloseable {

    private static final class Active {
        final ForceFeedbackEffect effect;
        final long nativeHandle;
        long elapsed;

        Active(ForceFeedbackEffect effect, long nativeHandle) {
            this.effect = effect;
            this.nativeHandle = nativeHandle;
        }
    }

    private final ForceFeedbackBackend backend;
    private final Map<Long, Active> active = new LinkedHashMap<>();
    private long nextId = 1;

    /**
     * Erzeugt den Treiber.
     *
     * @param backend Geräte-Backend
     */
    public ForceFeedbackDriver(ForceFeedbackBackend backend) {
        this.backend = Objects.requireNonNull(backend, "backend");
    }

    /**
     * Startet einen Effekt.
     *
     * @param effect Effekt
     * @return Treiber-Handle (stabil, wird nie wiederverwendet)
     * @throws IllegalStateException wenn das Gerät getrennt ist
     */
    public synchronized long play(ForceFeedbackEffect effect) {
        Objects.requireNonNull(effect, "effect");
        if (!backend.connected()) {
            releaseAll();
            throw new IllegalStateException("Force-Feedback-Gerät getrennt");
        }
        long nativeHandle = backend.upload(effect);
        long id = nextId++;
        active.put(id, new Active(effect, nativeHandle));
        return id;
    }

    /**
     * Stoppt einen Effekt und gibt sein Handle frei.
     *
     * @param handle Treiber-Handle
     * @return {@code true}, wenn der Effekt noch lief
     */
    public synchronized boolean stop(long handle) {
        Active entry = active.remove(handle);
        if (entry == null) {
            return false;
        }
        release(entry);
        return true;
    }

    /**
     * Ob ein Effekt noch läuft.
     *
     * @param handle Treiber-Handle
     * @return {@code true}, wenn aktiv
     */
    public synchronized boolean isActive(long handle) {
        return active.containsKey(handle);
    }

    /**
     * Liefert die Anzahl laufender Effekte.
     *
     * @return Anzahl
     */
    public synchronized int activeCount() {
        return active.size();
    }

    /**
     * Meldet den Verlust des Geräts (z. B. aus einem Hot-Plug-Callback): alle Handles werden freigegeben.
     */
    public synchronized void onDeviceDisconnected() {
        releaseAll();
    }

    /**
     * Schreitet die Effektuhr voran, berechnet alle Kräfte und überträgt sie an das Gerät. Beendete Effekte werden
     * entfernt. Ist das Gerät getrennt, werden alle Handles freigegeben.
     *
     * @param deltaMillis Zeitschritt in Millisekunden
     * @param position    Achsposition in {@code [-1, 1]}
     * @param velocity    Achsgeschwindigkeit
     * @return Gesamtkraft in {@code [-1.0, 1.0]}
     */
    public synchronized double advance(long deltaMillis, double position, double velocity) {
        if (!backend.connected()) {
            releaseAll();
            return 0.0;
        }
        double total = 0.0;
        List<Long> finished = new ArrayList<>();
        for (Map.Entry<Long, Active> e : active.entrySet()) {
            Active a = e.getValue();
            a.elapsed += Math.max(0, deltaMillis);
            long duration = a.effect.durationMillis();
            boolean over = duration != ForceFeedbackEffect.INFINITE && a.elapsed >= duration;
            long sampleAt = over ? duration : a.elapsed;
            double force = a.effect.force(sampleAt, position, velocity);
            if (over) {
                finished.add(e.getKey());
            } else {
                total += force;
                backend.setForce(a.nativeHandle, force);
            }
        }
        for (Long id : finished) {
            release(active.remove(id));
        }
        return ForceFeedbackEffect.clamp(total);
    }

    @Override
    public synchronized void close() {
        releaseAll();
        backend.close();
    }

    private void releaseAll() {
        for (Active entry : new ArrayList<>(active.values())) {
            release(entry);
        }
        active.clear();
    }

    private void release(Active entry) {
        try {
            backend.destroy(entry.nativeHandle);
        } catch (RuntimeException ex) {
            // Gerät bereits weg: das native Handle ist mit dem Gerät erloschen, der Treiber vergisst es trotzdem.
        }
    }
}
