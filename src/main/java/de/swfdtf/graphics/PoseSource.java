package de.swfdtf.graphics;

/**
 * Abtastbare Animationsquelle für die Pose-Pipeline ({@code #4823}, {@code #4824}).
 *
 * <p>Implementiert von {@link ClipAsset} (roh) und {@link CompressedClip} (komprimiert). Implementierungen müssen
 * thread-sicher lesbar sein, da {@link AnimGraphRuntime} Charaktere parallel auswertet.</p>
 */
public interface PoseSource {

    /**
     * Liefert die Dauer in Sekunden.
     *
     * @return Dauer
     */
    float duration();

    /**
     * Liefert die Bone-Anzahl der Spuren.
     *
     * @return Bones
     */
    int boneCount();

    /**
     * Tastet die Quelle zu einer Zeit ab und schreibt die lokale Pose.
     *
     * @param time Zeit in Sekunden (wird auf {@code [0, duration]} geklemmt)
     * @param out Zielpuffer
     * @param pose Zielpose
     */
    void sample(float time, PoseBuffer out, int pose);
}
