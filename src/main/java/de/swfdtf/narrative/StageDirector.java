package de.swfdtf.narrative;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Deterministischer Stage-Director-Sequencer ({@code #4225}): spielt eine {@link StageTimeline} mit festem
 * Zeitschritt ab und liefert Kamera-, Posen- und Lichtwerte frame-exakt.
 *
 * <p>Die Zeit wird als ganzzahlige Nanosekundensumme geführt; der aktuelle Frame ist
 * {@code floor(nanos * fps / 1e9)}. Bei gleichen Delta-Time-Folgen sind Frame-Folge und alle Ausgaben damit
 * bitidentisch, und ein Keyframe wird genau in seinem Ziel-Frame erreicht.</p>
 */
public final class StageDirector {

    private static final long NANOS_PER_SECOND = 1_000_000_000L;
    private static final Vector3f UP = new Vector3f(0f, 1f, 0f);

    private final StageTimeline timeline;
    private long elapsedNanos;
    private int frame;

    /**
     * Erzeugt einen Director für eine Timeline (Frame 0).
     *
     * @param timeline kompilierte Timeline
     */
    public StageDirector(StageTimeline timeline) {
        this.timeline = Objects.requireNonNull(timeline, "timeline");
    }

    /**
     * Rückt die Zeit um {@code dtSeconds} vor (auf Nanosekunden gerundet).
     *
     * @param dtSeconds Zeitschritt in Sekunden ({@code ≥ 0})
     * @return Anzahl der dabei überschrittenen Frames
     */
    public int advance(double dtSeconds) {
        if (!(dtSeconds >= 0) || Double.isInfinite(dtSeconds)) {
            throw new IllegalArgumentException("dtSeconds muss endlich und ≥ 0 sein: " + dtSeconds);
        }
        elapsedNanos = Math.addExact(elapsedNanos, Math.round(dtSeconds * NANOS_PER_SECOND));
        int before = frame;
        long f = Math.multiplyExact(elapsedNanos, (long) timeline.fps()) / NANOS_PER_SECOND;
        frame = (int) Math.min(f, timeline.totalFrames());
        return frame - before;
    }

    /**
     * Springt auf einen Frame.
     *
     * @param target Ziel-Frame (wird auf {@code [0, totalFrames]} begrenzt)
     */
    public void seek(int target) {
        frame = Math.max(0, Math.min(target, timeline.totalFrames()));
        elapsedNanos = ((long) frame * NANOS_PER_SECOND + timeline.fps() - 1) / timeline.fps();
    }

    /**
     * Liefert den aktuellen Frame.
     *
     * @return Frame
     */
    public int frame() {
        return frame;
    }

    /**
     * Prüft, ob das Ende der Timeline erreicht ist.
     *
     * @return {@code true} am Ende
     */
    public boolean finished() {
        return frame >= timeline.totalFrames();
    }

    /**
     * Liefert die Timeline.
     *
     * @return Timeline
     */
    public StageTimeline timeline() {
        return timeline;
    }

    /**
     * Schreibt die View-Matrix der Kamera ({@code lookAt}, Up = +Y).
     *
     * @param dest Zielmatrix
     * @return {@code dest}
     */
    public Matrix4f cameraView(Matrix4f dest) {
        float[] c = timeline.sample(StageTimeline.CAMERA, frame, new float[7]);
        return dest.setLookAt(c[0], c[1], c[2], c[3], c[4], c[5], UP.x, UP.y, UP.z);
    }

    /**
     * Schreibt die Projektionsmatrix der Kamera (Perspektive mit dem Spur-FOV in Grad).
     *
     * @param aspect Seitenverhältnis
     * @param dest   Zielmatrix
     * @return {@code dest}
     */
    public Matrix4f cameraProjection(float aspect, Matrix4f dest) {
        float[] c = timeline.sample(StageTimeline.CAMERA, frame, new float[7]);
        return dest.setPerspective((float) Math.toRadians(c[6]), aspect, 0.1f, 1000f);
    }

    /**
     * Schreibt die Modellmatrix einer Pose (Translation · Rotation XYZ in Grad · Skalierung).
     *
     * @param actor Akteurname
     * @param dest  Zielmatrix
     * @return {@code dest}
     */
    public Matrix4f poseMatrix(String actor, Matrix4f dest) {
        float[] p = timeline.sample(StageTimeline.POSE_PREFIX + actor, frame, new float[9]);
        return dest.translation(p[0], p[1], p[2])
                .rotateXYZ((float) Math.toRadians(p[3]), (float) Math.toRadians(p[4]), (float) Math.toRadians(p[5]))
                .scale(p[6], p[7], p[8]);
    }

    /**
     * Liefert den Lichtzustand {@code [r, g, b, intensity]}.
     *
     * @param light Lichtname
     * @return neue Werte
     */
    public float[] light(String light) {
        return timeline.sample(StageTimeline.LIGHT_PREFIX + light, frame, new float[4]);
    }

    /**
     * Liefert die Namen aller Akteure mit Posen-Spur.
     *
     * @return Akteure in Deklarationsreihenfolge
     */
    public List<String> actors() {
        List<String> result = new ArrayList<>();
        for (String track : timeline.tracks().keySet()) {
            if (track.startsWith(StageTimeline.POSE_PREFIX)) {
                result.add(track.substring(StageTimeline.POSE_PREFIX.length()));
            }
        }
        return result;
    }
}
