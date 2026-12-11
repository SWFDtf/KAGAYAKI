package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Inertialisierungs-Übergänge ({@code #4830}): statt zwei Quellen zu überblenden wird nur noch das Ziel
 * ausgewertet und die Differenz zur zuletzt gezeigten Pose quintisch auf null abgebaut.
 *
 * <p>Beim Übergang werden je Bone Differenz {@code x0} und Differenzgeschwindigkeit {@code v0} aus den letzten zwei
 * Ausgabeposen und zwei Zielposen bestimmt. Die Abklingkurve ist
 * {@code x(s) = x0·(1 − 10s³ + 15s⁴ − 6s⁵) + v0·T·(s − 6s³ + 8s⁴ − 3s⁵)} mit {@code s = t/T}: Startwert und
 * -geschwindigkeit entsprechen der laufenden Bewegung, am Ende sind Wert, Geschwindigkeit und Beschleunigung null.
 * Rotationen werden über den Vektoranteil der Differenzquaternion abgebaut (keine Winkelfunktionen je Bone).
 * Ein erneuter Übergang während des Abklingens ist erlaubt. Nicht thread-sicher.</p>
 *
 * <p>Ablauf je Frame: Zielpose auswerten, {@link #apply} aufrufen. Zum Wechseln vorher {@link #transition} mit der
 * Zielpose zum Zeitpunkt des letzten und des vorletzten Frames aufrufen.</p>
 */
public final class InertialBlender {

    private final int stride;
    private final int boneStride;
    private final float[] offset;
    private final float[] velocity;
    private final float[] work;
    private float[] last;
    private float[] previous;
    private float lastDt;
    private int history;
    private float duration;
    private float elapsed;
    private boolean active;

    /**
     * Erzeugt einen Blender für einen Charakter.
     *
     * @param skeleton Skelett
     */
    public InertialBlender(SkeletonAsset skeleton) {
        PoseBuffer probe = new PoseBuffer(Objects.requireNonNull(skeleton, "skeleton"), 1);
        this.stride = probe.poseStride();
        this.boneStride = probe.boneStride();
        this.offset = new float[stride];
        this.velocity = new float[stride];
        this.work = new float[stride];
        this.last = new float[stride];
        this.previous = new float[stride];
    }

    /**
     * Ob gerade eine Differenz abklingt.
     *
     * @return {@code true} während des Übergangs
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Startet einen Übergang auf ein neues Ziel.
     *
     * @param targetAtLast Zielpose zum Zeitpunkt des zuletzt ausgegebenen Frames
     * @param lastPose Pose-Index darin
     * @param targetBefore Zielpose einen Frame davor
     * @param beforePose Pose-Index darin
     * @param seconds Abklingdauer (&gt; 0)
     * @throws IllegalStateException wenn noch keine zwei Frames ausgegeben wurden
     * @throws IllegalArgumentException bei Dauer ≤ 0
     */
    public void transition(PoseBuffer targetAtLast, int lastPose, PoseBuffer targetBefore, int beforePose,
                           float seconds) {
        if (history < 2) {
            throw new IllegalStateException("Mindestens zwei Frames nötig");
        }
        if (!(seconds > 0f)) {
            throw new IllegalArgumentException("Dauer muss positiv sein");
        }
        float[] now = new float[stride];
        float[] before = new float[stride];
        targetAtLast.readBlock(lastPose, now, 0);
        targetBefore.readBlock(beforePose, before, 0);
        float scale = seconds / lastDt;
        for (int ch = 0; ch < PoseBuffer.FLOATS_PER_BONE; ch++) {
            if (ch >= PoseBuffer.QX && ch <= PoseBuffer.QW) {
                continue;
            }
            for (int i = ch * boneStride; i < (ch + 1) * boneStride; i++) {
                offset[i] = last[i] - now[i];
                velocity[i] = (offset[i] - (previous[i] - before[i])) * scale;
            }
        }
        float[] d = new float[4];
        float[] e = new float[4];
        int x = PoseBuffer.QX * boneStride;
        for (int b = 0; b < boneStride; b++) {
            difference(last, now, b, d);
            difference(previous, before, b, e);
            float sign = d[0] * e[0] + d[1] * e[1] + d[2] * e[2] + d[3] * e[3] < 0f ? -1f : 1f;
            for (int k = 0; k < 3; k++) {
                int i = x + k * boneStride + b;
                offset[i] = d[k];
                velocity[i] = (d[k] - sign * e[k]) * scale;
            }
        }
        duration = seconds;
        elapsed = 0f;
        active = true;
    }

    /**
     * Addiert die abklingende Differenz auf die Zielpose und merkt sich das Ergebnis.
     *
     * @param pose Zielpose dieses Frames (wird verändert)
     * @param index Pose-Index
     * @param dt Zeitschritt seit dem letzten Frame in Sekunden (&gt; 0)
     */
    public void apply(PoseBuffer pose, int index, float dt) {
        pose.readBlock(index, work, 0);
        if (active) {
            elapsed += dt;
            if (elapsed >= duration) {
                active = false;
            } else {
                decay(elapsed / duration);
                pose.writeBlock(index, work, 0);
            }
        }
        float[] swap = previous;
        previous = last;
        last = swap;
        System.arraycopy(work, 0, last, 0, stride);
        lastDt = dt;
        history++;
    }

    private void decay(float s) {
        float s3 = s * s * s;
        float h0 = 1f - s3 * (10f - s * (15f - 6f * s));
        float h1 = s - s3 * (6f - s * (8f - 3f * s));
        int translationEnd = PoseBuffer.QX * boneStride;
        for (int i = 0; i < translationEnd; i++) {
            work[i] += offset[i] * h0 + velocity[i] * h1;
        }
        for (int i = PoseBuffer.SX * boneStride; i < stride; i++) {
            work[i] += offset[i] * h0 + velocity[i] * h1;
        }
        int qx = translationEnd;
        int qy = qx + boneStride;
        int qz = qy + boneStride;
        int qw = qz + boneStride;
        for (int b = 0; b < boneStride; b++) {
            float x = offset[qx + b] * h0 + velocity[qx + b] * h1;
            float y = offset[qy + b] * h0 + velocity[qy + b] * h1;
            float z = offset[qz + b] * h0 + velocity[qz + b] * h1;
            float len2 = x * x + y * y + z * z;
            float w = 0f;
            if (len2 < 1f) {
                w = (float) Math.sqrt(1f - len2);
            } else {
                float inv = (float) (1.0 / Math.sqrt(len2));
                x *= inv;
                y *= inv;
                z *= inv;
            }
            float tx = work[qx + b];
            float ty = work[qy + b];
            float tz = work[qz + b];
            float tw = work[qw + b];
            work[qx + b] = w * tx + x * tw + y * tz - z * ty;
            work[qy + b] = w * ty - x * tz + y * tw + z * tx;
            work[qz + b] = w * tz + x * ty - y * tx + z * tw;
            work[qw + b] = w * tw - x * tx - y * ty - z * tz;
        }
    }

    /** Differenzrotation {@code out · target⁻¹} mit nicht negativem Realteil. */
    private void difference(float[] out, float[] target, int b, float[] result) {
        int x = PoseBuffer.QX * boneStride + b;
        int y = x + boneStride;
        int z = y + boneStride;
        int w = z + boneStride;
        PoseMath.quatMul(out[x], out[y], out[z], out[w], -target[x], -target[y], -target[z], target[w], result, 0);
        if (result[3] < 0f) {
            for (int k = 0; k < 4; k++) {
                result[k] = -result[k];
            }
        }
    }
}
