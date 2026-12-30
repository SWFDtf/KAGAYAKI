package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Erstreflexionen 1. und 2. Ordnung eines quaderförmigen Raums nach der Spiegelquellen-Methode
 * ({@code #2056}). Die Abgriffe liegen vor dem diffusen Nachhall; Verzögerungen zählen ab dem
 * Direktschall.
 */
public final class EarlyReflections {

    /**
     * Ein Abgriff.
     *
     * @param delaySeconds Verzögerung gegenüber dem Direktschall
     * @param gain         Pegel relativ zum Direktschall
     * @param pan          Richtung von -1 (links) bis 1 (rechts)
     * @param order        Zahl der Wandberührungen
     */
    public record Tap(double delaySeconds, float gain, float pan, int order) {
    }

    private EarlyReflections() {
    }

    /**
     * Berechnet die Abgriffe. Der Raum reicht vom Ursprung bis {@code room}; der Hörer blickt in
     * Richtung -z.
     *
     * @param room       Kantenlängen in m
     * @param source     Quelle im Raum
     * @param listener   Hörer im Raum
     * @param reflection Reflexionsfaktor der Wände (0–1)
     * @return Abgriffe, nach Verzögerung sortiert
     */
    public static List<Tap> compute(Vector3fc room, Vector3fc source, Vector3fc listener, double reflection) {
        double direct = Math.max(0.1, source.distance(listener));
        List<Tap> taps = new ArrayList<>();
        Vector3f image = new Vector3f();
        for (int nx = -2; nx <= 2; nx++) {
            for (int ny = -2; ny <= 2; ny++) {
                for (int nz = -2; nz <= 2; nz++) {
                    int order = Math.abs(nx) + Math.abs(ny) + Math.abs(nz);
                    if (order < 1 || order > 2) {
                        continue;
                    }
                    image.set(mirror(nx, source.x(), room.x()), mirror(ny, source.y(), room.y()),
                            mirror(nz, source.z(), room.z()));
                    double distance = image.distance(listener);
                    double horizontal = Math.hypot(image.x - listener.x(), image.z - listener.z());
                    float pan = horizontal < 1e-6 ? 0f : (float) ((image.x - listener.x()) / horizontal);
                    taps.add(new Tap((distance - direct) / DopplerProcessor.SPEED_OF_SOUND,
                            (float) (Math.pow(reflection, order) * Math.min(1, direct / distance)), pan, order));
                }
            }
        }
        taps.sort(Comparator.comparingDouble(Tap::delaySeconds));
        return taps;
    }

    private static float mirror(int n, float position, float size) {
        return (n & 1) == 0 ? n * size + position : (n + 1) * size - position;
    }

    /**
     * Addiert die Reflexionen eines Monosignals auf einen Stereoausgang.
     *
     * @param taps       Abgriffe
     * @param mono       Eingang
     * @param sampleRate Abtastrate in Hz
     * @param left       linker Ausgang, mindestens so lang wie der Eingang
     * @param right      rechter Ausgang
     */
    public static void render(List<Tap> taps, float[] mono, float sampleRate, float[] left, float[] right) {
        for (Tap tap : taps) {
            int delay = (int) Math.round(tap.delaySeconds() * sampleRate);
            double angle = (tap.pan() + 1) * Math.PI / 4;
            float l = (float) (Math.cos(angle) * tap.gain());
            float r = (float) (Math.sin(angle) * tap.gain());
            for (int i = 0; i < mono.length && i + delay < left.length; i++) {
                left[i + delay] += mono[i] * l;
                right[i + delay] += mono[i] * r;
            }
        }
    }
}
