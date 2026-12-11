package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Root-Motion-Extraktion und -Anwendung ({@code #4831}).
 *
 * <p>Aus dem Root-Bone eines Clips werden Translation und Yaw (Twist um {@code +Y}) zwischen zwei Zeitpunkten
 * gewonnen. Die Verschiebung ist relativ zur Blickrichtung des Charakters zu Beginn des Intervalls; {@link #apply}
 * dreht sie in den Weltraum und übergibt sie an einen {@link Target} (Character-Controller, Physik …). Mit
 * {@link #strip} wird derselbe Anteil aus der Pose entfernt, damit er nicht doppelt wirkt. Schleifen werden an den
 * Clipgrenzen geteilt, Zeiten laufen daher unbeschränkt weiter. Der Root-Bone muss ein Wurzel-Bone sein
 * (Elternraum = Modellraum). Nicht thread-sicher.</p>
 */
public final class RootMotionExtractor {

    /** Längstes Teilintervall; hält die Yaw-Differenz je Teilschritt sicher unter einer halben Drehung. */
    private static final double MAX_STEP = 1.0 / 60.0;

    /**
     * Root-Bewegung eines Intervalls.
     *
     * @param dx Verschiebung X in Metern
     * @param dy Verschiebung Y in Metern ({@code 0}, wenn vertikale Bewegung in der Pose bleibt)
     * @param dz Verschiebung Z in Metern
     * @param dyaw Drehung um {@code +Y} in rad
     */
    public record Delta(double dx, double dy, double dz, double dyaw) {
    }

    /** Empfänger der Bewegung. */
    @FunctionalInterface
    public interface Target {
        /**
         * Bewegt den Charakter.
         *
         * @param dx Weltverschiebung X
         * @param dy Weltverschiebung Y
         * @param dz Weltverschiebung Z
         * @param dyaw Drehung um {@code +Y} in rad
         */
        void applyRootMotion(double dx, double dy, double dz, double dyaw);
    }

    private final PoseSource clip;
    private final int rootBone;
    private final boolean vertical;
    private final PoseBuffer scratch;
    private final double[] start = new double[4];
    private final double[] from = new double[4];
    private final double[] to = new double[4];

    /**
     * Erzeugt einen Extraktor.
     *
     * @param skeleton Skelett des Clips
     * @param clip Clip mit Root-Bewegung
     * @param rootBone Index eines Wurzel-Bones
     * @param vertical {@code true}, um auch die Y-Bewegung zu extrahieren
     * @throws IllegalArgumentException wenn Clip oder Bone nicht passen
     */
    public RootMotionExtractor(SkeletonAsset skeleton, PoseSource clip, int rootBone, boolean vertical) {
        this.clip = Objects.requireNonNull(clip, "clip");
        if (clip.boneCount() != skeleton.boneCount() || skeleton.parent(rootBone) >= 0 || !(clip.duration() > 0f)) {
            throw new IllegalArgumentException("Clip/Root-Bone passt nicht (Wurzel-Bone, Dauer > 0)");
        }
        this.rootBone = rootBone;
        this.vertical = vertical;
        this.scratch = new PoseBuffer(skeleton, 1);
        read(0.0, start);
    }

    /**
     * Extrahiert die Bewegung zwischen zwei Abspielzeiten.
     *
     * @param fromTime Startzeit in Sekunden (≥ 0, darf die Clipdauer überschreiten)
     * @param toTime Endzeit in Sekunden (≥ {@code fromTime})
     * @return Bewegung relativ zur Blickrichtung bei {@code fromTime}
     * @throws IllegalArgumentException bei negativem Intervall
     */
    public Delta extract(double fromTime, double toTime) {
        if (!(fromTime >= 0.0) || !(toTime >= fromTime)) {
            throw new IllegalArgumentException("Intervall muss 0 <= from <= to erfüllen");
        }
        double d = clip.duration();
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        double yaw = 0.0;
        long cycle = (long) Math.floor(fromTime / d);
        double t = fromTime;
        while (t < toTime) {
            double cycleEnd = (cycle + 1) * d;
            double next = Math.min(Math.min(toTime, t + MAX_STEP), cycleEnd);
            read(t - cycle * d, from);
            read(next - cycle * d, to);
            // Welt-Differenz in den Rahmen bei fromTime drehen
            double a = yaw - from[3];
            double c = Math.cos(a);
            double s = Math.sin(a);
            double wx = to[0] - from[0];
            double wz = to[2] - from[2];
            x += c * wx + s * wz;
            z += -s * wx + c * wz;
            y += to[1] - from[1];
            yaw += Math.IEEEremainder(to[3] - from[3], 2.0 * Math.PI);
            t = next;
            if (next >= cycleEnd) {
                cycle++;
            }
        }
        return new Delta(x, vertical ? y : 0.0, z, yaw);
    }

    /**
     * Dreht eine Bewegung in den Weltraum und übergibt sie dem Empfänger.
     *
     * @param delta Bewegung aus {@link #extract}
     * @param characterYaw aktuelle Blickrichtung des Charakters in rad
     * @param target Empfänger
     */
    public static void apply(Delta delta, double characterYaw, Target target) {
        double c = Math.cos(characterYaw);
        double s = Math.sin(characterYaw);
        target.applyRootMotion(c * delta.dx() + s * delta.dz(), delta.dy(), -s * delta.dx() + c * delta.dz(),
                delta.dyaw());
    }

    /**
     * Entfernt den extrahierten Anteil aus einer abgetasteten Pose: Root X/Z (und Y bei {@code vertical}) sowie der
     * Yaw werden auf den Stand des Clipanfangs zurückgesetzt, Neigung und Rollen bleiben erhalten.
     *
     * @param pose Pose-Puffer
     * @param index Pose-Index
     */
    public void strip(PoseBuffer pose, int index) {
        pose.set(PoseBuffer.TX, index, rootBone, (float) start[0]);
        pose.set(PoseBuffer.TZ, index, rootBone, (float) start[2]);
        if (vertical) {
            pose.set(PoseBuffer.TY, index, rootBone, (float) start[1]);
        }
        float qx = pose.get(PoseBuffer.QX, index, rootBone);
        float qy = pose.get(PoseBuffer.QY, index, rootBone);
        float qz = pose.get(PoseBuffer.QZ, index, rootBone);
        float qw = pose.get(PoseBuffer.QW, index, rootBone);
        double half = (start[3] - yawOf(qy, qw)) * 0.5;
        float[] q = new float[4];
        PoseMath.quatMul(0f, (float) Math.sin(half), 0f, (float) Math.cos(half), qx, qy, qz, qw, q, 0);
        PoseMath.normalize(q, 0);
        pose.set(PoseBuffer.QX, index, rootBone, q[0]);
        pose.set(PoseBuffer.QY, index, rootBone, q[1]);
        pose.set(PoseBuffer.QZ, index, rootBone, q[2]);
        pose.set(PoseBuffer.QW, index, rootBone, q[3]);
    }

    private void read(double time, double[] out) {
        clip.sample((float) time, scratch, 0);
        out[0] = scratch.get(PoseBuffer.TX, 0, rootBone);
        out[1] = scratch.get(PoseBuffer.TY, 0, rootBone);
        out[2] = scratch.get(PoseBuffer.TZ, 0, rootBone);
        out[3] = yawOf(scratch.get(PoseBuffer.QY, 0, rootBone), scratch.get(PoseBuffer.QW, 0, rootBone));
    }

    private static double yawOf(float qy, float qw) {
        return 2.0 * Math.atan2(qy, qw);
    }
}
