package de.swfdtf.graphics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.List;

/**
 * MixingCamera ({@code #1664}): mischt bis zu acht Sub-Kameras über Gewichte zu einer normierten Pose; Orientierungen
 * werden vorzeichenangeglichen gewichtet summiert und normalisiert.
 */
public final class MixingCamera {

    /** Höchstzahl der Sub-Kameras. */
    public static final int MAX_CAMERAS = 8;

    private final List<VirtualCamera> cameras;
    private final double[] weights;

    /**
     * Erzeugt die Kamera; anfangs zählt nur die erste Sub-Kamera.
     *
     * @param cameras ein bis acht Kameras
     */
    public MixingCamera(List<VirtualCamera> cameras) {
        this.cameras = List.copyOf(cameras);
        if (this.cameras.isEmpty() || this.cameras.size() > MAX_CAMERAS) {
            throw new IllegalArgumentException("1 bis 8 Kameras erforderlich");
        }
        this.weights = new double[this.cameras.size()];
        weights[0] = 1.0;
    }

    /**
     * Setzt ein Gewicht.
     *
     * @param index  Kameraindex
     * @param weight Gewicht {@code >= 0}
     */
    public void setWeight(int index, double weight) {
        if (!(weight >= 0.0) || Double.isInfinite(weight)) {
            throw new IllegalArgumentException("Gewicht muss endlich und >= 0 sein");
        }
        weights[index] = weight;
    }

    /**
     * Mischt die Sub-Kameras.
     *
     * @return gemischter Zustand
     * @throws IllegalStateException wenn alle Gewichte null sind
     */
    public VirtualCamera.State state() {
        double total = 0.0;
        int heaviest = 0;
        for (int i = 0; i < weights.length; i++) {
            total += weights[i];
            if (weights[i] > weights[heaviest]) {
                heaviest = i;
            }
        }
        if (!(total > 0.0)) {
            throw new IllegalStateException("Alle Gewichte sind null");
        }
        Quat reference = cameras.get(heaviest).state().rotation();
        Vec3 position = Vec3.ZERO;
        double qx = 0.0;
        double qy = 0.0;
        double qz = 0.0;
        double qw = 0.0;
        double fov = 0.0;
        double focus = 0.0;
        double aperture = 0.0;
        for (int i = 0; i < weights.length; i++) {
            double w = weights[i] / total;
            VirtualCamera.State s = cameras.get(i).state();
            Quat q = s.rotation();
            double sign = q.dot(reference) < 0.0 ? -w : w;
            position = position.addScaled(s.position(), w);
            qx += sign * q.x();
            qy += sign * q.y();
            qz += sign * q.z();
            qw += sign * q.w();
            fov += w * s.fovDegrees();
            focus += w * s.focusDistance();
            aperture += w * s.aperture();
        }
        return new VirtualCamera.State(position, new Quat(qx, qy, qz, qw).normalize(), fov, focus, aperture);
    }
}
