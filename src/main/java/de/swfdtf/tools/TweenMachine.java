package de.swfdtf.tools;

import de.swfdtf.graphics.PoseBuffer;
import org.joml.Quaternionf;

import java.util.Objects;

/**
 * Breakdown- und Tween-Werkzeug zur Erzeugung von Zwischenposen mit optionalem Overshoot ({@code #4976}).
 *
 * <p>Interpoliert (bzw. extrapoliert für Faktoren außerhalb {@code [0, 1]}) Translation, Skalierung und Rotation
 * (kürzester Bogen) zwischen zwei Nachbar-Keyframes. Bei {@code factor = 0.5} entsteht exakt der gemittelte
 * Pose-Wert.</p>
 */
public final class TweenMachine {

    /**
     * Erzeugt eine neue TweenMachine.
     */
    public TweenMachine() {
    }

    /**
     * Erzeugt eine Zwischenpose zwischen {@code prev} und {@code next} entsprechend {@code factor}.
     *
     * <p>{@code factor = 0.0} ergibt {@code prev}, {@code factor = 1.0} ergibt {@code next}, {@code factor = 0.5}
     * ergibt den exakten Mittelwert. Werte außerhalb {@code [0, 1]} erzeugen kontrolliertes Overshoot (z. B.
     * {@code 1.15f} für 15 % Überschwingen).</p>
     *
     * @param prev vorherige Keyframe-Pose
     * @param prevIndex Pose-Index in {@code prev}
     * @param next nächste Keyframe-Pose
     * @param nextIndex Pose-Index in {@code next}
     * @param factor Schieberegler-Faktor (darf außerhalb {@code [0, 1]} liegen)
     * @param out Ziel-Pose-Puffer
     * @param outIndex Ziel-Pose-Index
     */
    public void evaluate(PoseBuffer prev, int prevIndex, PoseBuffer next, int nextIndex,
                         float factor, PoseBuffer out, int outIndex) {
        Objects.requireNonNull(prev, "prev");
        Objects.requireNonNull(next, "next");
        Objects.requireNonNull(out, "out");
        int bones = prev.boneCount();
        if (next.boneCount() != bones || out.boneCount() != bones) {
            throw new IllegalArgumentException("Alle PoseBuffer müssen dieselbe Bone-Anzahl besitzen");
        }
        float inv = 1f - factor;
        Quaternionf qa = new Quaternionf();
        Quaternionf qb = new Quaternionf();
        Quaternionf qr = new Quaternionf();

        for (int b = 0; b < bones; b++) {
            out.set(PoseBuffer.TX, outIndex, b,
                    prev.get(PoseBuffer.TX, prevIndex, b) * inv + next.get(PoseBuffer.TX, nextIndex, b) * factor);
            out.set(PoseBuffer.TY, outIndex, b,
                    prev.get(PoseBuffer.TY, prevIndex, b) * inv + next.get(PoseBuffer.TY, nextIndex, b) * factor);
            out.set(PoseBuffer.TZ, outIndex, b,
                    prev.get(PoseBuffer.TZ, prevIndex, b) * inv + next.get(PoseBuffer.TZ, nextIndex, b) * factor);

            qa.set(prev.get(PoseBuffer.QX, prevIndex, b), prev.get(PoseBuffer.QY, prevIndex, b),
                    prev.get(PoseBuffer.QZ, prevIndex, b), prev.get(PoseBuffer.QW, prevIndex, b)).normalize();
            qb.set(next.get(PoseBuffer.QX, nextIndex, b), next.get(PoseBuffer.QY, nextIndex, b),
                    next.get(PoseBuffer.QZ, nextIndex, b), next.get(PoseBuffer.QW, nextIndex, b)).normalize();
            if (qa.dot(qb) < 0f) {
                qb.set(-qb.x, -qb.y, -qb.z, -qb.w);
            }
            qr.set(qa.x * inv + qb.x * factor, qa.y * inv + qb.y * factor,
                    qa.z * inv + qb.z * factor, qa.w * inv + qb.w * factor).normalize();
            out.set(PoseBuffer.QX, outIndex, b, qr.x);
            out.set(PoseBuffer.QY, outIndex, b, qr.y);
            out.set(PoseBuffer.QZ, outIndex, b, qr.z);
            out.set(PoseBuffer.QW, outIndex, b, qr.w);

            out.set(PoseBuffer.SX, outIndex, b,
                    prev.get(PoseBuffer.SX, prevIndex, b) * inv + next.get(PoseBuffer.SX, nextIndex, b) * factor);
            out.set(PoseBuffer.SY, outIndex, b,
                    prev.get(PoseBuffer.SY, prevIndex, b) * inv + next.get(PoseBuffer.SY, nextIndex, b) * factor);
            out.set(PoseBuffer.SZ, outIndex, b,
                    prev.get(PoseBuffer.SZ, prevIndex, b) * inv + next.get(PoseBuffer.SZ, nextIndex, b) * factor);
        }
    }
}
