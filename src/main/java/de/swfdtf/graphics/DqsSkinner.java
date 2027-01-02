package de.swfdtf.graphics;

import de.swfdtf.math.DualQuatSkinning;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Dual-Quaternion-Skinning mit automatischem Fallback auf Linear-Blend-Skinning bei Skalierung ({@code #4866}).
 *
 * <p>Nutzt {@link DualQuatSkinning} für volumenerhaltende Verformungen starrer Knochentransformationen. Sobald
 * mindestens ein einflussgebender Bone eines Vertex eine nicht-uniforme oder von {@code 1} abweichende Skalierung
 * trägt, schaltet der Skinner für diesen Vertex automatisch auf Linear-Blend-Skinning (LBS) um.</p>
 */
public final class DqsSkinner {

    private static final float SCALE_EPS = 1e-4f;

    private final SkeletonAsset skeleton;
    private final int vertexCount;
    private final int maxInfluences;
    private final float[] restPositions;
    private final int[] boneIndices;
    private final float[] boneWeights;

    private final float[] skinMatrices;
    private final double[] boneDqs;
    private final boolean[] boneRequiresLbs;
    private final double[] localDqs;
    private final double[] localWeights;
    private final double[] blendedDq = new double[DualQuatSkinning.STRIDE];
    private final double[] tmpPoint = new double[3];
    private final Matrix4f tmpMat = new Matrix4f();
    private final Quaternionf tmpQuat = new Quaternionf();
    private final Vector3f tmpVec = new Vector3f();
    private int lastLbsFallbackCount;

    /**
     * Erzeugt einen Skinner für ein geskinntes Mesh.
     *
     * @param skeleton zugehöriges Skelett
     * @param vertexCount Anzahl der Vertices (&ge; 1)
     * @param maxInfluences maximale Bone-Einflüsse je Vertex (&ge; 1)
     * @param restPositions Ruhepositionen ({@code vertexCount * 3})
     * @param boneIndices Bone-Indizes je Einfluss ({@code vertexCount * maxInfluences})
     * @param boneWeights Gewichte je Einfluss ({@code vertexCount * maxInfluences})
     * @throws IllegalArgumentException bei inkonsistenten Array-Längen
     */
    public DqsSkinner(SkeletonAsset skeleton, int vertexCount, int maxInfluences,
                      float[] restPositions, int[] boneIndices, float[] boneWeights) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        Objects.requireNonNull(restPositions, "restPositions");
        Objects.requireNonNull(boneIndices, "boneIndices");
        Objects.requireNonNull(boneWeights, "boneWeights");
        if (vertexCount < 1 || maxInfluences < 1
                || restPositions.length != vertexCount * 3
                || boneIndices.length != vertexCount * maxInfluences
                || boneWeights.length != vertexCount * maxInfluences) {
            throw new IllegalArgumentException("Inkonsistente Mesh-Skinning-Daten");
        }
        this.vertexCount = vertexCount;
        this.maxInfluences = maxInfluences;
        this.restPositions = restPositions.clone();
        this.boneIndices = boneIndices.clone();
        this.boneWeights = boneWeights.clone();

        int bones = skeleton.boneCount();
        this.skinMatrices = new float[bones * 16];
        this.boneDqs = new double[bones * DualQuatSkinning.STRIDE];
        this.boneRequiresLbs = new boolean[bones];
        this.localDqs = new double[maxInfluences * DualQuatSkinning.STRIDE];
        this.localWeights = new double[maxInfluences];
    }

    /**
     * Skinnt alle Vertices in {@code outPositions} (Länge mindestens {@code vertexCount * 3}).
     *
     * @param pose aktuelle Pose
     * @param poseIndex Pose-Index
     * @param outPositions Ausgabepuffer für die deformierten Positionen
     * @return Anzahl der Vertices, die über den LBS-Fallback berechnet wurden
     */
    public int skin(PoseBuffer pose, int poseIndex, float[] outPositions) {
        Objects.requireNonNull(pose, "pose");
        if (outPositions.length < vertexCount * 3) {
            throw new IllegalArgumentException("outPositions ist zu klein");
        }
        skeleton.computeSkinningMatrices(pose, poseIndex, skinMatrices);

        int bones = skeleton.boneCount();
        for (int b = 0; b < bones; b++) {
            float sx = pose.get(PoseBuffer.SX, poseIndex, b);
            float sy = pose.get(PoseBuffer.SY, poseIndex, b);
            float sz = pose.get(PoseBuffer.SZ, poseIndex, b);
            boolean scaled = Math.abs(sx - sy) > SCALE_EPS
                    || Math.abs(sy - sz) > SCALE_EPS
                    || Math.abs(sx - 1f) > SCALE_EPS;
            boneRequiresLbs[b] = scaled;
            if (!scaled) {
                tmpMat.set(skinMatrices, b * 16);
                tmpMat.getUnnormalizedRotation(tmpQuat).normalize();
                tmpMat.getTranslation(tmpVec);
                DualQuatSkinning.fromRotationTranslation(
                        tmpQuat.x, tmpQuat.y, tmpQuat.z, tmpQuat.w,
                        tmpVec.x, tmpVec.y, tmpVec.z,
                        boneDqs, b * DualQuatSkinning.STRIDE);
            }
        }

        int fallbacks = 0;
        for (int v = 0; v < vertexCount; v++) {
            int pOff = v * 3;
            float rx = restPositions[pOff];
            float ry = restPositions[pOff + 1];
            float rz = restPositions[pOff + 2];
            int iOff = v * maxInfluences;

            boolean useLbs = false;
            int active = 0;
            float weightSum = 0f;
            for (int k = 0; k < maxInfluences; k++) {
                float w = boneWeights[iOff + k];
                if (w <= 0f) {
                    continue;
                }
                int b = boneIndices[iOff + k];
                if (boneRequiresLbs[b]) {
                    useLbs = true;
                }
                weightSum += w;
                active++;
            }
            if (active == 0 || weightSum <= 1e-8f) {
                outPositions[pOff] = rx;
                outPositions[pOff + 1] = ry;
                outPositions[pOff + 2] = rz;
                continue;
            }

            float invW = 1f / weightSum;
            if (useLbs) {
                fallbacks++;
                float ox = 0f;
                float oy = 0f;
                float oz = 0f;
                for (int k = 0; k < maxInfluences; k++) {
                    float w = boneWeights[iOff + k] * invW;
                    if (w <= 0f) {
                        continue;
                    }
                    int mo = boneIndices[iOff + k] * 16;
                    ox += w * (skinMatrices[mo] * rx + skinMatrices[mo + 4] * ry
                            + skinMatrices[mo + 8] * rz + skinMatrices[mo + 12]);
                    oy += w * (skinMatrices[mo + 1] * rx + skinMatrices[mo + 5] * ry
                            + skinMatrices[mo + 9] * rz + skinMatrices[mo + 13]);
                    oz += w * (skinMatrices[mo + 2] * rx + skinMatrices[mo + 6] * ry
                            + skinMatrices[mo + 10] * rz + skinMatrices[mo + 14]);
                }
                outPositions[pOff] = ox;
                outPositions[pOff + 1] = oy;
                outPositions[pOff + 2] = oz;
            } else {
                int c = 0;
                for (int k = 0; k < maxInfluences; k++) {
                    float w = boneWeights[iOff + k];
                    if (w <= 0f) {
                        continue;
                    }
                    int src = boneIndices[iOff + k] * DualQuatSkinning.STRIDE;
                    System.arraycopy(boneDqs, src, localDqs, c * DualQuatSkinning.STRIDE, DualQuatSkinning.STRIDE);
                    localWeights[c] = w * invW;
                    c++;
                }
                DualQuatSkinning.blend(localDqs, localWeights, c, blendedDq, 0);
                DualQuatSkinning.transformPoint(blendedDq, 0, rx, ry, rz, tmpPoint);
                outPositions[pOff] = (float) tmpPoint[0];
                outPositions[pOff + 1] = (float) tmpPoint[1];
                outPositions[pOff + 2] = (float) tmpPoint[2];
            }
        }
        this.lastLbsFallbackCount = fallbacks;
        return fallbacks;
    }

    /**
     * Liefert die Anzahl der Vertices im LBS-Fallback beim letzten {@link #skin}-Aufruf.
     *
     * @return Fallback-Anzahl
     */
    public int lastLbsFallbackCount() {
        return lastLbsFallbackCount;
    }

    /**
     * Liefert die Vertex-Anzahl.
     *
     * @return Vertices
     */
    public int vertexCount() {
        return vertexCount;
    }
}
