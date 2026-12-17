package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Objects;

/**
 * Referenzräume und Neuzentrierung ({@code #6028}).
 *
 * <p>Die Laufzeit liefert Posen im {@link XrReferenceSpace#STAGE}-Raum. Die Szene (Bühne) hat eigene, feste
 * Koordinaten mit der Bühnenmitte im Ursprung und Blickrichtung −Z. {@link #recenter(XrPose)} verschiebt nur die
 * Abbildung zwischen Szene und Tracking-Raum (Gierwinkel und Bodenposition); Szenenzustand und -koordinaten werden
 * nicht angefasst, der Horizont bleibt waagerecht.</p>
 */
public final class XrSpaces {

    private final float stageDistance;
    private final Vector3f localOrigin;
    private float yaw;

    /**
     * Erzeugt die Räume mit unverschobenem {@code LOCAL}-Ursprung.
     *
     * @param stageDistance Abstand der Bühnenmitte vor dem Spieler in Metern (&gt; 0)
     * @param eyeHeight Höhe des {@code LOCAL}-Ursprungs vor der ersten Neuzentrierung in Metern
     */
    public XrSpaces(float stageDistance, float eyeHeight) {
        if (!(stageDistance > 0) || !(eyeHeight >= 0)) {
            throw new IllegalArgumentException("Ungültiger Bühnenabstand oder Augenhöhe");
        }
        this.stageDistance = stageDistance;
        this.localOrigin = new Vector3f(0, eyeHeight, 0);
    }

    /**
     * Zentriert neu: die Bühne steht danach in Blickrichtung vor dem Spieler.
     *
     * @param headInStage aktuelle Kopfpose im {@code STAGE}-Raum
     */
    public void recenter(XrPose headInStage) {
        Objects.requireNonNull(headInStage, "headInStage");
        yaw = yawOf(headInStage);
        localOrigin.set(headInStage.px(), headInStage.py(), headInStage.pz());
    }

    /**
     * Drückt eine {@code STAGE}-Pose in einem Referenzraum aus.
     *
     * @param poseInStage Pose im {@code STAGE}-Raum
     * @param headInStage Kopfpose im {@code STAGE}-Raum (Ursprung von {@code VIEW})
     * @param space Zielraum
     * @return Pose im Zielraum
     */
    public XrPose locate(XrPose poseInStage, XrPose headInStage, XrReferenceSpace space) {
        return switch (space) {
            case STAGE -> poseInStage;
            case LOCAL -> relative(poseInStage, localOrigin, yawRotation());
            case VIEW -> relative(poseInStage,
                    new Vector3f(headInStage.px(), headInStage.py(), headInStage.pz()), rotation(headInStage));
        };
    }

    /**
     * Rechnet eine {@code STAGE}-Pose in Szenenkoordinaten um (Boden bleibt Höhe 0).
     *
     * @param poseInStage Pose im {@code STAGE}-Raum
     * @return Pose in Szenenkoordinaten
     */
    public XrPose toScene(XrPose poseInStage) {
        Vector3f sceneOrigin = yawRotation().transform(new Vector3f(0, 0, -stageDistance))
                .add(localOrigin.x, 0, localOrigin.z);
        return relative(poseInStage, sceneOrigin, yawRotation());
    }

    /**
     * Rechnet die Augen-Ansichten der Laufzeit in Szenenkoordinaten um; die Szene selbst bleibt unverändert.
     *
     * @param stageViews Ansichten aus {@code xrLocateViews}
     * @return Ansichten zum Rendern der Szene
     */
    public List<XrView> toScene(List<XrView> stageViews) {
        return stageViews.stream().map(v -> new XrView(toScene(v.pose()), v.fov())).toList();
    }

    private Quaternionf yawRotation() {
        return new Quaternionf().rotationY(yaw);
    }

    private static Quaternionf rotation(XrPose pose) {
        return new Quaternionf(pose.qx(), pose.qy(), pose.qz(), pose.qw());
    }

    private static float yawOf(XrPose head) {
        Quaternionf q = rotation(head);
        Vector3f forward = q.transform(new Vector3f(0, 0, -1));
        // Bei (fast) senkrechtem Blick liefert die Kopf-Oberseite die horizontale Richtung.
        if (forward.x * forward.x + forward.z * forward.z < 1e-4f) {
            float sign = forward.y < 0 ? 1 : -1;
            forward = q.transform(new Vector3f(0, 1, 0)).mul(sign);
        }
        return (float) Math.atan2(-forward.x, -forward.z);
    }

    private static XrPose relative(XrPose pose, Vector3f origin, Quaternionf originRotation) {
        Quaternionf inverse = originRotation.conjugate(new Quaternionf());
        Vector3f p = inverse.transform(new Vector3f(pose.px(), pose.py(), pose.pz()).sub(origin));
        Quaternionf q = inverse.mul(rotation(pose), new Quaternionf());
        return new XrPose(p.x, p.y, p.z, q.x, q.y, q.z, q.w);
    }
}
