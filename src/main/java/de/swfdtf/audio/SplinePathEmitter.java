package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;

/**
 * Schallquelle auf einer Catmull-Rom-Bahn ({@code #2198}) mit Geschwindigkeit, Panorama und Doppler für einen
 * ruhenden Hörer, der nach {@code -z} blickt.
 */
public final class SplinePathEmitter {

    private final List<Vector3f> points;
    private final float duration;

    /**
     * Erzeugt die Bahn.
     *
     * @param points   mindestens zwei Stützpunkte
     * @param duration Flugzeit in Sekunden
     */
    public SplinePathEmitter(List<Vector3f> points, float duration) {
        if (points.size() < 2 || !(duration > 0)) {
            throw new IllegalArgumentException("need two points and a positive duration");
        }
        this.points = points.stream().map(Vector3f::new).toList();
        this.duration = duration;
    }

    /**
     * Zustand zu einem Zeitpunkt.
     *
     * @param position Ort
     * @param velocity Geschwindigkeit in m/s
     * @param pan      {@code -1} links bis {@code 1} rechts
     * @param doppler  Frequenzfaktor
     * @param gain     Abstandsdämpfung
     */
    public record State(Vector3f position, Vector3f velocity, float pan, float doppler, float gain) {
    }

    /**
     * Berechnet den Zustand.
     *
     * @param seconds  Zeit seit Start
     * @param listener Hörerposition
     * @return Zustand
     */
    public State at(double seconds, Vector3fc listener) {
        double u = Math.clamp(seconds / duration, 0, 1) * (points.size() - 1);
        int k = Math.min((int) u, points.size() - 2);
        float t = (float) (u - k);
        Vector3f p1 = points.get(k);
        Vector3f p2 = points.get(k + 1);
        // An den Enden gespiegelt, damit die Quelle dort nicht halb so schnell ist.
        Vector3f p0 = k > 0 ? points.get(k - 1) : new Vector3f(p1).mul(2).sub(p2);
        Vector3f p3 = k + 2 < points.size() ? points.get(k + 2) : new Vector3f(p2).mul(2).sub(p1);
        Vector3f position = new Vector3f();
        Vector3f velocity = new Vector3f();
        for (int c = 0; c < 3; c++) {
            float a = p1.get(c);
            float b = 0.5f * (p2.get(c) - p0.get(c));
            float d = p0.get(c) - 2.5f * p1.get(c) + 2 * p2.get(c) - 0.5f * p3.get(c);
            float e = 0.5f * (p3.get(c) - p0.get(c)) + 1.5f * (p1.get(c) - p2.get(c));
            position.setComponent(c, ((e * t + d) * t + b) * t + a);
            velocity.setComponent(c, ((3 * e * t + 2 * d) * t + b) * (points.size() - 1) / duration);
        }
        Vector3f toListener = new Vector3f(listener).sub(position);
        float distance = Math.max(0.1f, toListener.length());
        float approach = velocity.dot(toListener) / distance;
        float doppler = (float) (SoundDelayLine.SPEED_OF_SOUND
                / Math.max(1, SoundDelayLine.SPEED_OF_SOUND - approach));
        float horizontal = (float) Math.hypot(toListener.x, toListener.z);
        float pan = horizontal < 1e-6f ? 0 : -toListener.x / horizontal;
        return new State(position, velocity, pan, doppler, Math.min(1, 1 / (distance / 5)));
    }
}
