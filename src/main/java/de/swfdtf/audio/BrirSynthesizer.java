package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

/**
 * Raumimpulsantwort für Kopfhörer ({@code #2121}) aus Quader-Raum und HRTF: Direktschall und die sechs
 * Erstreflexionen (Spiegelquellen). Blickrichtung ist {@code -z}, {@code +x} rechts; Azimut zählt wie in SOFA nach
 * links.
 */
public final class BrirSynthesizer {

    private BrirSynthesizer() {
    }

    /** Liefert die Kopf-Impulsantwort einer Richtung, z. B. {@code SofaHrirProfile::hrir}. */
    @FunctionalInterface
    public interface Hrir {

        /**
         * Impulsantwort.
         *
         * @param azimuthDeg   Grad nach links
         * @param elevationDeg Grad nach oben
         * @return links und rechts
         */
        float[][] hrir(double azimuthDeg, double elevationDeg);
    }

    /**
     * Ein Schallweg.
     *
     * @param delaySeconds Laufzeit
     * @param gain         Pegel
     * @param azimuthDeg   Einfallsrichtung
     * @param elevationDeg Einfallshöhe
     */
    public record Path(double delaySeconds, float gain, double azimuthDeg, double elevationDeg) {
    }

    /**
     * Direktschall und erste Reflexionen.
     *
     * @param room       Kantenlängen, Ecke im Ursprung
     * @param source     Quelle
     * @param listener   Hörer
     * @param reflection Amplituden-Reflexionsfaktor der Wände
     * @return sieben Wege: direkt, dann -x, +x, Boden, Decke, -z, +z
     */
    public static List<Path> paths(Vector3fc room, Vector3fc source, Vector3fc listener, float reflection) {
        List<Path> paths = new ArrayList<>();
        paths.add(path(source, listener, 1));
        for (int axis = 0; axis < 3; axis++) {
            for (float wall : new float[] {0, room.get(axis)}) {
                Vector3f image = new Vector3f(source);
                image.setComponent(axis, 2 * wall - source.get(axis));
                paths.add(path(image, listener, reflection));
            }
        }
        return paths;
    }

    private static Path path(Vector3fc from, Vector3fc listener, float factor) {
        double x = from.x() - listener.x();
        double y = from.y() - listener.y();
        double z = from.z() - listener.z();
        double distance = Math.max(0.1, Math.sqrt(x * x + y * y + z * z));
        return new Path(distance / SoundDelayLine.SPEED_OF_SOUND, (float) (factor / Math.max(1, distance)),
                Math.toDegrees(Math.atan2(-x, -z)), Math.toDegrees(Math.asin(Math.clamp(y / distance, -1, 1))));
    }

    /**
     * Baut die Stereo-Impulsantwort.
     *
     * @param paths      Wege
     * @param hrir       Kopfantworten
     * @param sampleRate Abtastrate in Hz
     * @return links und rechts
     */
    public static float[][] synthesize(List<Path> paths, Hrir hrir, int sampleRate) {
        List<float[][]> heads = paths.stream().map(p -> hrir.hrir(p.azimuthDeg(), p.elevationDeg())).toList();
        int length = 0;
        for (int i = 0; i < paths.size(); i++) {
            length = Math.max(length,
                    (int) Math.round(paths.get(i).delaySeconds() * sampleRate) + heads.get(i)[0].length);
        }
        float[][] out = new float[2][length];
        for (int i = 0; i < paths.size(); i++) {
            int offset = (int) Math.round(paths.get(i).delaySeconds() * sampleRate);
            for (int ear = 0; ear < 2; ear++) {
                float[] head = heads.get(i)[ear];
                for (int k = 0; k < head.length; k++) {
                    out[ear][offset + k] += paths.get(i).gain() * head[k];
                }
            }
        }
        return out;
    }
}
