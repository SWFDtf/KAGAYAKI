package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Root-Motion-Warping innerhalb eines markierten Zeitfensters ({@code #4857}).
 *
 * <p>Verzerrt die Root-Position und optional den Yaw eines Clips innerhalb {@code [startTime, endTime]} additiv so,
 * dass die Animation am Fensterende exakt am gewünschten Zielpunkt (z. B. Hinderniskante bei Sprung oder Vault)
 * ankommt. Vor dem Fenster bleibt die Bewegung unverändert, am Fensterbeginn ist der Übergang stetig (Offset 0)
 * und nach dem Fenster bleibt der Endversatz erhalten.</p>
 */
public final class MotionWarpWindow {

    /**
     * Gewarpte Root-Position und Ausrichtung zu einem Zeitpunkt.
     *
     * @param x gewarpte Welt-X-Position
     * @param y gewarpte Welt-Y-Position
     * @param z gewarpte Welt-Z-Position
     * @param yaw gewarpter Yaw in Radiant
     */
    public record WarpedPose(double x, double y, double z, double yaw) {
    }

    /**
     * Ziel-Transform für das Ende des Warp-Fensters im Weltraum.
     *
     * @param x Ziel-X
     * @param y Ziel-Y
     * @param z Ziel-Z
     * @param yaw Ziel-Yaw in Radiant
     */
    public record Target(double x, double y, double z, double yaw) {
    }

    private final float startTime;
    private final float endTime;
    private final boolean warpTranslation;
    private final boolean warpRotation;
    private final boolean smoothStep;

    /**
     * Erzeugt ein lineares Warp-Fenster für Translation und Rotation.
     *
     * @param startTime Startzeit des Fensters in Sekunden (&ge; 0)
     * @param endTime Endzeit des Fensters in Sekunden (&gt; {@code startTime})
     * @throws IllegalArgumentException bei ungültigen Grenzen
     */
    public MotionWarpWindow(float startTime, float endTime) {
        this(startTime, endTime, true, true, false);
    }

    /**
     * Erzeugt ein konfigurierbares Warp-Fenster.
     *
     * @param startTime Startzeit des Fensters in Sekunden (&ge; 0)
     * @param endTime Endzeit des Fensters in Sekunden (&gt; {@code startTime})
     * @param warpTranslation {@code true}, um die Translation zu warpen
     * @param warpRotation {@code true}, um den Yaw zu warpen
     * @param smoothStep {@code true} für Smoothstep-Verlauf statt linearer Verteilung
     * @throws IllegalArgumentException bei ungültigen Grenzen
     */
    public MotionWarpWindow(float startTime, float endTime, boolean warpTranslation, boolean warpRotation,
                            boolean smoothStep) {
        if (!(startTime >= 0f) || !(endTime > startTime)) {
            throw new IllegalArgumentException("Warp-Fenster muss 0 <= startTime < endTime erfüllen");
        }
        this.startTime = startTime;
        this.endTime = endTime;
        this.warpTranslation = warpTranslation;
        this.warpRotation = warpRotation;
        this.smoothStep = smoothStep;
    }

    /**
     * Liefert die Startzeit des Fensters.
     *
     * @return Sekunden
     */
    public float startTime() {
        return startTime;
    }

    /**
     * Liefert die Endzeit des Fensters.
     *
     * @return Sekunden
     */
    public float endTime() {
        return endTime;
    }

    /**
     * Prüft, ob die Translation gewarpt wird.
     *
     * @return {@code true}, wenn Translation aktiv
     */
    public boolean warpTranslation() {
        return warpTranslation;
    }

    /**
     * Prüft, ob der Yaw gewarpt wird.
     *
     * @return {@code true}, wenn Rotation aktiv
     */
    public boolean warpRotation() {
        return warpRotation;
    }

    /**
     * Berechnet das normierte Warp-Gewicht {@code alpha ∈ [0, 1]} zum Zeitpunkt {@code time}.
     *
     * @param time Clip-Zeit in Sekunden
     * @return Gewicht {@code 0} vor dem Fenster, steigend im Fenster, {@code 1} ab dem Fensterende
     */
    public double weightAt(double time) {
        if (time <= startTime) {
            return 0.0;
        }
        if (time >= endTime) {
            return 1.0;
        }
        double u = (time - startTime) / (endTime - startTime);
        return smoothStep ? u * u * (3.0 - 2.0 * u) : u;
    }

    /**
     * Wertet die gewarpte Welt-Root-Transform eines Clips zum Zeitpunkt {@code time} aus.
     *
     * @param skeleton zugehöriges Skelett
     * @param clip Animations-Clip mit Root-Motion
     * @param rootBone Index des Root-Bones
     * @param startOrigin Startposition des Charakters im Weltraum bei Clipzeit {@code 0}
     * @param target gewünschte Weltposition/-ausrichtung am Fensterende
     * @param time abzufragende Clip-Zeit in Sekunden
     * @return gewarpte Weltposition und Yaw
     */
    public WarpedPose evaluate(SkeletonAsset skeleton, PoseSource clip, int rootBone, Target startOrigin,
                               Target target, double time) {
        Objects.requireNonNull(skeleton, "skeleton");
        Objects.requireNonNull(clip, "clip");
        Objects.requireNonNull(startOrigin, "startOrigin");
        Objects.requireNonNull(target, "target");

        PoseBuffer scratch = new PoseBuffer(skeleton, 1);
        double[] rawEnd = readWorld(clip, scratch, rootBone, startOrigin, endTime);
        double[] rawNow = readWorld(clip, scratch, rootBone, startOrigin, time);

        double alpha = weightAt(time);
        double ox = warpTranslation ? (target.x - rawEnd[0]) * alpha : 0.0;
        double oy = warpTranslation ? (target.y - rawEnd[1]) * alpha : 0.0;
        double oz = warpTranslation ? (target.z - rawEnd[2]) * alpha : 0.0;
        double dyaw = warpRotation ? wrapAngle(target.yaw - rawEnd[3]) * alpha : 0.0;

        return new WarpedPose(rawNow[0] + ox, rawNow[1] + oy, rawNow[2] + oz, wrapAngle(rawNow[3] + dyaw));
    }

    /**
     * Berechnet den gewarpten Root-Motion-Versatz zwischen zwei Zeitpunkten.
     *
     * @param skeleton zugehöriges Skelett
     * @param clip Animations-Clip mit Root-Motion
     * @param rootBone Index des Root-Bones
     * @param startOrigin Startposition des Charakters im Weltraum bei Clipzeit {@code 0}
     * @param target gewünschte Weltposition/-ausrichtung am Fensterende
     * @param fromTime Intervallbeginn in Sekunden
     * @param toTime Intervallende in Sekunden
     * @return Welt-Differenz zwischen {@code fromTime} und {@code toTime}
     */
    public RootMotionExtractor.Delta delta(SkeletonAsset skeleton, PoseSource clip, int rootBone, Target startOrigin,
                                           Target target, double fromTime, double toTime) {
        WarpedPose a = evaluate(skeleton, clip, rootBone, startOrigin, target, fromTime);
        WarpedPose b = evaluate(skeleton, clip, rootBone, startOrigin, target, toTime);
        return new RootMotionExtractor.Delta(b.x - a.x, b.y - a.y, b.z - a.z, wrapAngle(b.yaw - a.yaw));
    }

    private static double[] readWorld(PoseSource clip, PoseBuffer scratch, int rootBone, Target origin, double time) {
        float clamped = (float) Math.max(0.0, Math.min(time, clip.duration()));
        clip.sample(0f, scratch, 0);
        double x0 = scratch.get(PoseBuffer.TX, 0, rootBone);
        double y0 = scratch.get(PoseBuffer.TY, 0, rootBone);
        double z0 = scratch.get(PoseBuffer.TZ, 0, rootBone);
        double yaw0 = yawOf(scratch.get(PoseBuffer.QY, 0, rootBone), scratch.get(PoseBuffer.QW, 0, rootBone));

        clip.sample(clamped, scratch, 0);
        double dx = scratch.get(PoseBuffer.TX, 0, rootBone) - x0;
        double dy = scratch.get(PoseBuffer.TY, 0, rootBone) - y0;
        double dz = scratch.get(PoseBuffer.TZ, 0, rootBone) - z0;
        double dyaw = wrapAngle(
                yawOf(scratch.get(PoseBuffer.QY, 0, rootBone), scratch.get(PoseBuffer.QW, 0, rootBone)) - yaw0);

        double c = Math.cos(origin.yaw);
        double s = Math.sin(origin.yaw);
        double wx = origin.x + c * dx + s * dz;
        double wy = origin.y + dy;
        double wz = origin.z - s * dx + c * dz;
        return new double[] {wx, wy, wz, wrapAngle(origin.yaw + dyaw)};
    }

    private static double yawOf(float qy, float qw) {
        return 2.0 * Math.atan2(qy, qw);
    }

    private static double wrapAngle(double angle) {
        return Math.IEEEremainder(angle, 2.0 * Math.PI);
    }
}
