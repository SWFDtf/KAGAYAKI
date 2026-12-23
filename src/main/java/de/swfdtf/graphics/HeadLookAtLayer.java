package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Begrenzter LookAt-Layer für Nacken und Kopf über einer Animation ({@code #1686}).
 *
 * <p>Gewinkelt wird relativ zum Körper (Elternraum des Nackens). Der endgültige Kopf-Yaw samt Animation wird
 * auf die Grenze geklemmt; geglättet wird der geklemmte Skalar, daher dreht der Kopf beim Seitenwechsel des
 * Ziels vorne herum. Ohne Ziel blendet das Gewicht aus und die Pose entspricht wieder exakt der Animation.
 * State-Machine und Blend-Trees liefern {@link AnimGraph} und {@link BlendSpace2D}.</p>
 */
public final class HeadLookAtLayer {

    private final float yawLimit;
    private final float rate;
    private float yaw;
    private float weight;

    /**
     * Erzeugt den Layer.
     *
     * @param yawLimitDegrees größter Betrag des Kopf-Yaws
     * @param rate Annäherungsrate je Sekunde
     */
    public HeadLookAtLayer(float yawLimitDegrees, float rate) {
        if (!(yawLimitDegrees > 0f) || !(rate > 0f)) {
            throw new IllegalArgumentException("Grenze und Rate müssen positiv sein");
        }
        this.yawLimit = (float) Math.toRadians(yawLimitDegrees);
        this.rate = rate;
    }

    /**
     * Liefert: Einblendgewicht in {@code [0, 1]}.
     *
     * @return Einblendgewicht in {@code [0, 1]}
     */
    public float weight() {
        return weight;
    }

    /**
     * Wendet den Blick auf eine Pose an (Nacken erhält die halbe Korrektur).
     *
     * @param pose Posenpuffer mit der Animationspose
     * @param index Pose-Index
     * @param neck Nacken-Bone
     * @param head Kopf-Bone (Kind des Nackens)
     * @param dt Zeitschritt in Sekunden
     * @param hasTarget {@code true}, solange Sprecher oder Spieler in Reichweite ist
     * @param targetYaw Richtung zum Ziel in Radiant, {@code 0} = vorne (+Z)
     */
    public void apply(PoseBuffer pose, int index, int neck, int head, float dt, boolean hasTarget,
                      float targetYaw) {
        float step = 1f - (float) Math.exp(-rate * dt);
        Quaternionf n = read(pose, index, neck);
        Quaternionf h = read(pose, index, head);
        Quaternionf combined = new Quaternionf(n).mul(h);
        Vector3f forward = combined.transform(new Vector3f(0f, 0f, 1f));
        float animYaw = (float) Math.atan2(forward.x, forward.z);
        if (hasTarget) {
            float wrapped = (float) Math.atan2(Math.sin(targetYaw), Math.cos(targetYaw));
            float goal = Math.clamp(wrapped, -yawLimit, yawLimit);
            if (weight == 0f) {
                yaw = Math.clamp(animYaw, -yawLimit, yawLimit);
            }
            yaw += (goal - yaw) * step;
            weight += (1f - weight) * step;
        } else {
            weight += -weight * step;
            if (weight < 1e-3f) {
                weight = 0f;
            }
        }
        float result = Math.clamp(animYaw + (yaw - animYaw) * weight, -yawLimit, yawLimit);
        float delta = result - animYaw;
        if (delta == 0f) {
            return;
        }
        Quaternionf newNeck = new Quaternionf().rotationY(delta * 0.5f).mul(n);
        Quaternionf total = new Quaternionf().rotationY(delta).mul(combined);
        write(pose, index, neck, newNeck);
        write(pose, index, head, new Quaternionf(newNeck).conjugate().mul(total));
    }

    private static Quaternionf read(PoseBuffer p, int pose, int bone) {
        return new Quaternionf(p.get(3, pose, bone), p.get(4, pose, bone), p.get(5, pose, bone),
                p.get(6, pose, bone));
    }

    private static void write(PoseBuffer p, int pose, int bone, Quaternionf q) {
        p.set(3, pose, bone, q.x);
        p.set(4, pose, bone, q.y);
        p.set(5, pose, bone, q.z);
        p.set(6, pose, bone, q.w);
    }
}
