package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

/**
 * Pegel und Panorama für 2–4 lokale Hörer ({@code #2058}): entweder ein gemeinsamer Lautsprechermix
 * (jeder Hörer gewichtet nach seiner Hörbarkeit) oder ein eigener Submix je Kopfhörer.
 */
public final class SplitscreenAudioRouter {

    /**
     * Ein Spieler.
     *
     * @param position Ohrposition
     * @param forward  Blickrichtung
     * @param up       Oben-Richtung
     */
    public record Listener(Vector3fc position, Vector3fc forward, Vector3fc up) {
    }

    /**
     * Stereopegel eines Ereignisses.
     *
     * @param left  linker Pegel
     * @param right rechter Pegel
     */
    public record Mix(float left, float right) {
    }

    private static final double REFERENCE = 2.0;

    private final List<Listener> listeners;

    /**
     * Erzeugt den Router.
     *
     * @param listeners 2 bis 4 Hörer
     */
    public SplitscreenAudioRouter(List<Listener> listeners) {
        if (listeners.size() < 2 || listeners.size() > 4) {
            throw new IllegalArgumentException("2 to 4 listeners required");
        }
        this.listeners = List.copyOf(listeners);
    }

    /**
     * Getrennte Submixe.
     *
     * @param source Ereignisposition
     * @return Pegel je Hörer in Listenreihenfolge
     */
    public List<Mix> split(Vector3fc source) {
        List<Mix> result = new ArrayList<>(listeners.size());
        for (Listener l : listeners) {
            result.add(pan(audibility(l, source), direction(l, source)));
        }
        return result;
    }

    /**
     * Gemeinsamer Mix: Pegel des nächsten Hörers, Richtung nach Energie gewichtet.
     *
     * @param source Ereignisposition
     * @return Pegel für die gemeinsamen Lautsprecher
     */
    public Mix shared(Vector3fc source) {
        double loudest = 0;
        double weighted = 0;
        double total = 0;
        for (Listener l : listeners) {
            double gain = audibility(l, source);
            loudest = Math.max(loudest, gain);
            weighted += gain * gain * gain * gain * direction(l, source);
            total += gain * gain * gain * gain;
        }
        return pan(loudest, total > 0 ? weighted / total : 0);
    }

    private static double audibility(Listener l, Vector3fc source) {
        return REFERENCE / Math.max(REFERENCE, l.position().distance(source));
    }

    private static double direction(Listener l, Vector3fc source) {
        Vector3f right = new Vector3f(l.forward()).cross(l.up()).normalize();
        Vector3f to = new Vector3f(source).sub(l.position());
        return to.lengthSquared() < 1e-8f ? 0 : to.normalize().dot(right);
    }

    private static Mix pan(double gain, double direction) {
        double angle = (Math.clamp(direction, -1, 1) + 1) * Math.PI / 4;
        return new Mix((float) (gain * Math.cos(angle)), (float) (gain * Math.sin(angle)));
    }
}
