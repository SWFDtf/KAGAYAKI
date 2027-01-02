package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Speichert und lädt eine Pose bitidentisch als Cache-Knoten ({@code #4874}).
 *
 * <p>Sichert den kompletten SoA-Block eines {@link PoseBuffer}s per Bulk-Kopie ohne Umrechnung, sodass die
 * gespeicherte Pose (inkl. {@code -0.0f} und Denormals) bitgenau wiederhergestellt und optional in eine Zielpose
 * übergeblendet werden kann (z. B. für Ragdoll-Übergänge oder Cutscene-Einstiege).</p>
 */
public final class PoseSnapshotNode {

    private final SkeletonAsset skeleton;
    private final PoseBuffer snapshot;
    private boolean valid;

    /**
     * Erzeugt einen leeren Snapshot-Knoten für das angegebene Skelett.
     *
     * @param skeleton Skelett
     */
    public PoseSnapshotNode(SkeletonAsset skeleton) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        this.snapshot = new PoseBuffer(skeleton, 1);
    }

    /**
     * Sichert eine Pose bitidentisch in diesen Knoten.
     *
     * @param source Quellpuffer (gleiche Bone-Anzahl)
     * @param poseIndex Index der zu sichernden Pose
     */
    public void capture(PoseBuffer source, int poseIndex) {
        Objects.requireNonNull(source, "source");
        snapshot.copyPose(source, poseIndex, 0);
        valid = true;
    }

    /**
     * Stellt die gespeicherte Pose bitidentisch im Zielpuffer wieder her.
     *
     * @param target Zielpuffer (gleiche Bone-Anzahl)
     * @param poseIndex Zielindex
     * @throws IllegalStateException falls noch keine Pose gespeichert wurde
     */
    public void restore(PoseBuffer target, int poseIndex) {
        requireValid();
        Objects.requireNonNull(target, "target");
        target.copyPose(snapshot, 0, poseIndex);
    }

    /**
     * Mischt die gespeicherte Pose mit einer Zielpose.
     *
     * @param targetPose Zielpose
     * @param targetIndex Pose-Index in {@code targetPose}
     * @param weight Gewicht von {@code targetPose} ({@code 0} = Snapshot, {@code 1} = Zielpose)
     * @param out Ausgabepuffer
     * @param outIndex Pose-Index in {@code out}
     * @throws IllegalStateException falls noch keine Pose gespeichert wurde
     */
    public void blendTo(PoseBuffer targetPose, int targetIndex, float weight, PoseBuffer out, int outIndex) {
        requireValid();
        Objects.requireNonNull(targetPose, "targetPose");
        Objects.requireNonNull(out, "out");
        out.blend(snapshot, 0, targetPose, targetIndex, weight, outIndex);
    }

    /**
     * Prüft, ob eine Pose gespeichert ist.
     *
     * @return {@code true}, sobald {@link #capture} aufgerufen wurde
     */
    public boolean hasSnapshot() {
        return valid;
    }

    /**
     * Verwirft den gespeicherten Snapshot.
     */
    public void clear() {
        valid = false;
    }

    /**
     * Liefert das zugehörige Skelett.
     *
     * @return Skelett
     */
    public SkeletonAsset skeleton() {
        return skeleton;
    }

    private void requireValid() {
        if (!valid) {
            throw new IllegalStateException("Kein Pose-Snapshot gespeichert");
        }
    }
}
