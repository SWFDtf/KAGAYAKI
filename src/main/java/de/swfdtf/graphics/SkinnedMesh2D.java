package de.swfdtf.graphics;

import de.swfdtf.math.DualQuatSkinning;
import de.swfdtf.math.KagayakiMath2D.Mat3x2;

import java.util.List;
import java.util.Objects;

/**
 * 2D-Skeletal-Mesh-Skinning ({@code #1437}): gewichtetes Dreiecksnetz mit bis zu {@value #MAX_BONES_PER_VERTEX}
 * Knochen je Vertex, wahlweise per Linear-Blend-Skinning (LBS) oder per Dual-Quaternion-Blending (DQB).
 *
 * <p>LBS mittelt die Knochenmatrizen. Bei Gelenkdrehungen um bis zu 180° schrumpft der Querschnitt dadurch bis auf
 * 0 (Candy-Wrapper-Kollaps, gewichtete Summe von {@code R(0)} und {@code R(180°)} ist {@code 0}). DQB blendet die
 * starren Bewegungen als Dual-Quaternionen ({@link DualQuatSkinning}, Rotation um die z-Achse) und erhält die
 * Querschnittsbreite exakt, weil jeder Vertex eine echte starre Bewegung erfährt. Skalierungen kann DQB nicht
 * darstellen; Knochen werden deshalb als starre Transformationen {@link Rigid2D} (Winkel + Translation)
 * übergeben.</p>
 *
 * <p>Die Skinning-Transformation je Knochen ist {@code Pose · inverse(Bind)}; in der Bindepose bleibt das Netz
 * unverändert. Die Berechnung läuft ohne GL-Kontext (Headless).</p>
 */
public final class SkinnedMesh2D {

    /** Maximale Zahl gewichteter Knochen je Vertex. */
    public static final int MAX_BONES_PER_VERTEX = 4;

    /** Skinning-Verfahren. */
    public enum Mode {
        /** Linear-Blend-Skinning (gewichtete Matrixsumme, Candy-Wrapper-anfällig). */
        LINEAR_BLEND,
        /** Dual-Quaternion-Blending (volumenerhaltend bei Verdrehung). */
        DUAL_QUATERNION
    }

    /**
     * Starre 2D-Transformation: erst Drehung um den Ursprung, dann Verschiebung.
     *
     * @param angle Drehwinkel in Radiant (gegen den Uhrzeigersinn)
     * @param tx    Verschiebung x
     * @param ty    Verschiebung y
     */
    public record Rigid2D(double angle, double tx, double ty) {

        /** Identität. */
        public static final Rigid2D IDENTITY = new Rigid2D(0.0, 0.0, 0.0);

        /**
         * Hintereinanderausführung: erst {@code inner}, dann {@code this}.
         *
         * @param inner zuerst angewandte Transformation
         * @return {@code this ∘ inner}
         */
        public Rigid2D compose(Rigid2D inner) {
            double c = Math.cos(angle);
            double s = Math.sin(angle);
            return new Rigid2D(angle + inner.angle, c * inner.tx - s * inner.ty + tx,
                    s * inner.tx + c * inner.ty + ty);
        }

        /**
         * Inverse Transformation.
         *
         * @return {@code this⁻¹}
         */
        public Rigid2D inverse() {
            double c = Math.cos(angle);
            double s = Math.sin(angle);
            return new Rigid2D(-angle, -(c * tx + s * ty), -(-s * tx + c * ty));
        }

        /**
         * Wendet die Transformation auf einen Punkt an.
         *
         * @param x     Punkt x
         * @param y     Punkt y
         * @param out   Zielarray mit mindestens zwei Einträgen
         * @return {@code out}
         */
        public double[] apply(double x, double y, double[] out) {
            double c = Math.cos(angle);
            double s = Math.sin(angle);
            out[0] = c * x - s * y + tx;
            out[1] = s * x + c * y + ty;
            return out;
        }
    }

    private final float[] rest;
    private final int[] boneIndices;
    private final float[] weights;
    private final int[] triangles;
    private final Rigid2D[] inverseBind;
    private final double[] boneDq;
    private final double[] boneCos;
    private final double[] boneSin;
    private final double[] boneTx;
    private final double[] boneTy;

    /**
     * Erzeugt das Mesh.
     *
     * @param restXy      Ruhepositionen, {@code 2 · n} Werte ({@code x, y} je Vertex)
     * @param boneIndices Knochenindizes, {@code 4 · n} Werte (Gewicht {@code 0} ignoriert den Slot)
     * @param weights     Gewichte, {@code 4 · n} Werte (werden je Vertex auf Summe {@code 1} normiert)
     * @param triangles   Dreiecksindizes (Vielfaches von 3)
     * @param bindPose    Knochentransformationen der Bindepose (Länge = Knochenzahl)
     * @throws IllegalArgumentException bei inkonsistenten Längen, ungültigen Indizes oder Vertices ohne Gewicht
     */
    public SkinnedMesh2D(float[] restXy, int[] boneIndices, float[] weights, int[] triangles, Rigid2D[] bindPose) {
        Objects.requireNonNull(restXy, "restXy");
        Objects.requireNonNull(boneIndices, "boneIndices");
        Objects.requireNonNull(weights, "weights");
        Objects.requireNonNull(triangles, "triangles");
        Objects.requireNonNull(bindPose, "bindPose");
        if (restXy.length % 2 != 0) {
            throw new IllegalArgumentException("restXy braucht gerade Länge");
        }
        int n = restXy.length / 2;
        if (boneIndices.length != n * MAX_BONES_PER_VERTEX || weights.length != n * MAX_BONES_PER_VERTEX) {
            throw new IllegalArgumentException(
                    "boneIndices/weights brauchen " + MAX_BONES_PER_VERTEX + " Werte je Vertex");
        }
        if (triangles.length % 3 != 0) {
            throw new IllegalArgumentException("triangles braucht ein Vielfaches von 3");
        }
        for (int t : triangles) {
            if (t < 0 || t >= n) {
                throw new IllegalArgumentException("Dreiecksindex außerhalb des Meshes: " + t);
            }
        }
        this.rest = restXy.clone();
        this.boneIndices = boneIndices.clone();
        this.weights = weights.clone();
        this.triangles = triangles.clone();
        this.inverseBind = new Rigid2D[bindPose.length];
        for (int b = 0; b < bindPose.length; b++) {
            inverseBind[b] = bindPose[b].inverse();
        }
        for (int v = 0; v < n; v++) {
            float sum = 0.0f;
            for (int k = 0; k < MAX_BONES_PER_VERTEX; k++) {
                int i = v * MAX_BONES_PER_VERTEX + k;
                float w = this.weights[i];
                if (w < 0.0f || Float.isNaN(w)) {
                    throw new IllegalArgumentException("Negatives Gewicht an Vertex " + v);
                }
                if (w > 0.0f && (this.boneIndices[i] < 0 || this.boneIndices[i] >= bindPose.length)) {
                    throw new IllegalArgumentException("Knochenindex außerhalb: " + this.boneIndices[i]);
                }
                sum += w;
            }
            if (!(sum > 0.0f)) {
                throw new IllegalArgumentException("Vertex " + v + " ohne Gewicht");
            }
            for (int k = 0; k < MAX_BONES_PER_VERTEX; k++) {
                this.weights[v * MAX_BONES_PER_VERTEX + k] /= sum;
            }
        }
        this.boneDq = new double[bindPose.length * DualQuatSkinning.STRIDE];
        this.boneCos = new double[bindPose.length];
        this.boneSin = new double[bindPose.length];
        this.boneTx = new double[bindPose.length];
        this.boneTy = new double[bindPose.length];
    }

    /**
     * Liefert die Vertexzahl.
     *
     * @return Anzahl Vertices
     */
    public int vertexCount() {
        return rest.length / 2;
    }

    /**
     * Liefert die Dreieckszahl.
     *
     * @return Anzahl Dreiecke
     */
    public int triangleCount() {
        return triangles.length / 3;
    }

    /**
     * Liefert die Knochenzahl der Bindepose.
     *
     * @return Anzahl Knochen
     */
    public int boneCount() {
        return inverseBind.length;
    }

    /**
     * Liefert die Dreiecksindizes (Kopie).
     *
     * @return Indizes
     */
    public int[] triangles() {
        return triangles.clone();
    }

    /**
     * Berechnet die Positionen der gehäuteten Vertices.
     *
     * @param pose Welttransformationen der Knochen in Bindepose-Reihenfolge
     * @param mode Skinning-Verfahren
     * @param out  Zielarray ({@code 2 · n} Werte) oder {@code null} für ein neues Array
     * @return {@code out}
     * @throws IllegalArgumentException wenn {@code pose} nicht zur Knochenzahl passt
     */
    public float[] skin(Rigid2D[] pose, Mode mode, float[] out) {
        if (pose.length != inverseBind.length) {
            throw new IllegalArgumentException("Pose hat " + pose.length + " Knochen, erwartet " + inverseBind.length);
        }
        float[] result = out == null ? new float[rest.length] : out;
        if (result.length < rest.length) {
            throw new IllegalArgumentException("Zielarray zu klein");
        }
        for (int b = 0; b < pose.length; b++) {
            Rigid2D skinTransform = pose[b].compose(inverseBind[b]);
            boneCos[b] = Math.cos(skinTransform.angle());
            boneSin[b] = Math.sin(skinTransform.angle());
            boneTx[b] = skinTransform.tx();
            boneTy[b] = skinTransform.ty();
            if (mode == Mode.DUAL_QUATERNION) {
                double half = skinTransform.angle() * 0.5;
                DualQuatSkinning.fromRotationTranslation(0.0, 0.0, Math.sin(half), Math.cos(half),
                        skinTransform.tx(), skinTransform.ty(), 0.0, boneDq, b * DualQuatSkinning.STRIDE);
            }
        }
        if (mode == Mode.LINEAR_BLEND) {
            skinLinear(result);
        } else {
            skinDual(result);
        }
        return result;
    }

    private void skinLinear(float[] result) {
        for (int v = 0; v < vertexCount(); v++) {
            double x = rest[2 * v];
            double y = rest[2 * v + 1];
            double ox = 0.0;
            double oy = 0.0;
            for (int k = 0; k < MAX_BONES_PER_VERTEX; k++) {
                double w = weights[v * MAX_BONES_PER_VERTEX + k];
                if (w > 0.0) {
                    int b = boneIndices[v * MAX_BONES_PER_VERTEX + k];
                    ox += w * (boneCos[b] * x - boneSin[b] * y + boneTx[b]);
                    oy += w * (boneSin[b] * x + boneCos[b] * y + boneTy[b]);
                }
            }
            result[2 * v] = (float) ox;
            result[2 * v + 1] = (float) oy;
        }
    }

    private void skinDual(float[] result) {
        double[] dqs = new double[MAX_BONES_PER_VERTEX * DualQuatSkinning.STRIDE];
        double[] w = new double[MAX_BONES_PER_VERTEX];
        double[] blended = new double[DualQuatSkinning.STRIDE];
        double[] point = new double[3];
        for (int v = 0; v < vertexCount(); v++) {
            int count = 0;
            for (int k = 0; k < MAX_BONES_PER_VERTEX; k++) {
                float wk = weights[v * MAX_BONES_PER_VERTEX + k];
                if (wk > 0.0f) {
                    int b = boneIndices[v * MAX_BONES_PER_VERTEX + k];
                    System.arraycopy(boneDq, b * DualQuatSkinning.STRIDE, dqs, count * DualQuatSkinning.STRIDE,
                            DualQuatSkinning.STRIDE);
                    w[count++] = wk;
                }
            }
            DualQuatSkinning.blend(dqs, w, count, blended, 0);
            DualQuatSkinning.transformPoint(blended, 0, rest[2 * v], rest[2 * v + 1], 0.0, point);
            result[2 * v] = (float) point[0];
            result[2 * v + 1] = (float) point[1];
        }
    }

    /**
     * Summe der Dreiecksflächen (Beträge) eines Positionsarrays dieses Meshes.
     *
     * @param positions {@code 2 · n} Positionen
     * @return Fläche
     */
    public double area(float[] positions) {
        double sum = 0.0;
        for (int t = 0; t < triangles.length; t += 3) {
            sum += Math.abs(triangleArea(positions, triangles[t], triangles[t + 1], triangles[t + 2]));
        }
        return sum;
    }

    /**
     * Summe der vorzeichenbehafteten Dreiecksflächen (kippende Dreiecke ziehen ab).
     *
     * @param positions {@code 2 · n} Positionen
     * @return vorzeichenbehaftete Fläche
     */
    public double signedArea(float[] positions) {
        double sum = 0.0;
        for (int t = 0; t < triangles.length; t += 3) {
            sum += triangleArea(positions, triangles[t], triangles[t + 1], triangles[t + 2]);
        }
        return sum;
    }

    private static double triangleArea(float[] p, int a, int b, int c) {
        double abx = (double) p[2 * b] - p[2 * a];
        double aby = (double) p[2 * b + 1] - p[2 * a + 1];
        double acx = (double) p[2 * c] - p[2 * a];
        double acy = (double) p[2 * c + 1] - p[2 * a + 1];
        return 0.5 * (abx * acy - aby * acx);
    }

    /**
     * Liest die starren Knochen-Welttransformationen eines Skeletts (Reihenfolge von {@link Skeleton2D#bones()}).
     * Skalierung der Weltmatrix wird verworfen, nur Drehung und Translation bleiben.
     *
     * @param skeleton aktualisiertes Skelett ({@link Skeleton2D#update()})
     * @return Transformationen je Knochen
     */
    public static Rigid2D[] rigidPose(Skeleton2D skeleton) {
        List<BoneNode2D> bones = skeleton.bones();
        Rigid2D[] pose = new Rigid2D[bones.size()];
        for (int i = 0; i < pose.length; i++) {
            Mat3x2 m = bones.get(i).worldMatrix();
            pose[i] = new Rigid2D(Math.atan2(m.m10, m.m00), m.tx, m.ty);
        }
        return pose;
    }
}
