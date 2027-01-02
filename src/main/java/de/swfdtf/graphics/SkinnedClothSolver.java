package de.swfdtf.graphics;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * XPBD-Kleidungssimulation mit Max-Distance-Skin-Constraints, Biegung, Selbstkollision und Wind ({@code #4877}).
 *
 * <p>Modelt ein zylindrisches oder flaches Stoffgitter ({@code rows × cols}), dessen oberer Saum (Zeile {@code 0})
 * an der geskinnten Pose verankert ist. Max-Distance-Constraints halten den Stoff nah an seiner animierten
 * Referenzpose, während Kapsel-Kollider (z. B. Beine beim Laufen) Durchdringungen strikt verhindern.</p>
 */
public final class SkinnedClothSolver {

    private final int rows;
    private final int cols;
    private final int count;
    private final boolean closedRing;

    private final float[] posX;
    private final float[] posY;
    private final float[] posZ;
    private final float[] prevX;
    private final float[] prevY;
    private final float[] prevZ;
    private final float[] velX;
    private final float[] velY;
    private final float[] velZ;
    private final float[] skinX;
    private final float[] skinY;
    private final float[] skinZ;
    private final float[] maxSkinDistance;

    private final int[] edgeA;
    private final int[] edgeB;
    private final float[] edgeRest;
    private final float[] edgeCompliance;
    private final float particleRadius;
    private final List<XpbdBoneChain.CapsuleCollider> capsules = new ArrayList<>();

    /**
     * Erzeugt einen zylindrischen Stoffrock um eine vertikale Mittelachse.
     *
     * @param rows Anzahl vertikaler Ringe (&ge; 2)
     * @param cols Anzahl Umfangssegmente (&ge; 3)
     * @param waistRadius Radius am Bund in Metern (&gt; 0)
     * @param hemRadius Radius am Saum in Metern (&gt; 0)
     * @param height Rocklänge in Metern (&gt; 0)
     * @param topY Höhe des Bunds
     * @param particleRadius Kollisionsradius der Stoffpartikel (&ge; 0)
     * @return initialisierter Rock-Solver
     */
    public static SkinnedClothSolver createSkirt(int rows, int cols, float waistRadius, float hemRadius,
                                                 float height, float topY, float particleRadius) {
        if (rows < 2 || cols < 3 || !(waistRadius > 0f) || !(hemRadius > 0f) || !(height > 0f)) {
            throw new IllegalArgumentException("Ungültige Rock-Parameter");
        }
        float[] initPos = new float[rows * cols * 3];
        float[] maxDist = new float[rows * cols];
        for (int r = 0; r < rows; r++) {
            float v = r / (float) (rows - 1);
            float rad = waistRadius + (hemRadius - waistRadius) * v;
            float y = topY - height * v;
            for (int c = 0; c < cols; c++) {
                float a = (float) (2.0 * Math.PI * c / cols);
                int idx = r * cols + c;
                initPos[idx * 3] = rad * (float) Math.cos(a);
                initPos[idx * 3 + 1] = y;
                initPos[idx * 3 + 2] = rad * (float) Math.sin(a);
                maxDist[idx] = r == 0 ? 0f : 0.08f + 0.35f * v;
            }
        }
        return new SkinnedClothSolver(rows, cols, true, initPos, maxDist, particleRadius);
    }

    /**
     * Erzeugt einen Stoff-Solver aus einem strukturierten Gitter.
     *
     * @param rows Zeilen (&ge; 2)
     * @param cols Spalten (&ge; 2)
     * @param closedRing {@code true}, um erste und letzte Spalte nahtlos zu schließen
     * @param initialPositions Start- und initiale Skin-Positionen ({@code rows * cols * 3})
     * @param maxSkinDistance maximaler Abstand je Partikel zur geskinnten Pose ({@code rows * cols})
     * @param particleRadius Kollisionsradius (&ge; 0)
     */
    public SkinnedClothSolver(int rows, int cols, boolean closedRing,
                              float[] initialPositions, float[] maxSkinDistance, float particleRadius) {
        Objects.requireNonNull(initialPositions, "initialPositions");
        Objects.requireNonNull(maxSkinDistance, "maxSkinDistance");
        this.rows = rows;
        this.cols = cols;
        this.closedRing = closedRing;
        this.count = rows * cols;
        this.particleRadius = Math.max(0f, particleRadius);
        if (rows < 2 || cols < 2 || initialPositions.length != count * 3 || maxSkinDistance.length != count) {
            throw new IllegalArgumentException("Inkonsistente Gitterdaten für SkinnedClothSolver");
        }
        this.posX = new float[count];
        this.posY = new float[count];
        this.posZ = new float[count];
        this.prevX = new float[count];
        this.prevY = new float[count];
        this.prevZ = new float[count];
        this.velX = new float[count];
        this.velY = new float[count];
        this.velZ = new float[count];
        this.skinX = new float[count];
        this.skinY = new float[count];
        this.skinZ = new float[count];
        this.maxSkinDistance = maxSkinDistance.clone();

        for (int i = 0; i < count; i++) {
            float x = initialPositions[i * 3];
            float y = initialPositions[i * 3 + 1];
            float z = initialPositions[i * 3 + 2];
            posX[i] = x;
            posY[i] = y;
            posZ[i] = z;
            prevX[i] = x;
            prevY[i] = y;
            prevZ[i] = z;
            skinX[i] = x;
            skinY[i] = y;
            skinZ[i] = z;
        }

        List<Integer> aList = new ArrayList<>();
        List<Integer> bList = new ArrayList<>();
        List<Float> rList = new ArrayList<>();
        List<Float> cList = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int i = r * cols + c;
                if (c + 1 < cols || closedRing) {
                    addEdge(aList, bList, rList, cList, i, r * cols + ((c + 1) % cols), 1e-4f);
                }
                if (r + 1 < rows) {
                    addEdge(aList, bList, rList, cList, i, (r + 1) * cols + c, 1e-4f);
                }
                // Biege-Constraints (Abstand 2)
                if (r + 2 < rows) {
                    addEdge(aList, bList, rList, cList, i, (r + 2) * cols + c, 0.01f);
                }
                if (c + 2 < cols || (closedRing && cols >= 4)) {
                    addEdge(aList, bList, rList, cList, i, r * cols + ((c + 2) % cols), 0.01f);
                }
            }
        }
        this.edgeA = toIntArray(aList);
        this.edgeB = toIntArray(bList);
        this.edgeRest = toFloatArray(rList);
        this.edgeCompliance = toFloatArray(cList);
    }

    private void addEdge(List<Integer> aList, List<Integer> bList, List<Float> rList, List<Float> cList,
                         int a, int b, float compliance) {
        aList.add(a);
        bList.add(b);
        float dx = posX[b] - posX[a];
        float dy = posY[b] - posY[a];
        float dz = posZ[b] - posZ[a];
        rList.add((float) Math.sqrt(dx * dx + dy * dy + dz * dz));
        cList.add(compliance);
    }

    /**
     * Aktualisiert die Ziel-Skin-Positionen (z. B. nach Skelett-Skinning).
     *
     * @param positions {@code rows * cols * 3} Floats
     */
    public void setSkinnedTargets(float[] positions) {
        if (positions.length != count * 3) {
            throw new IllegalArgumentException("positions hat falsche Länge");
        }
        for (int i = 0; i < count; i++) {
            skinX[i] = positions[i * 3];
            skinY[i] = positions[i * 3 + 1];
            skinZ[i] = positions[i * 3 + 2];
        }
    }

    /**
     * Setzt die Kollisionskapseln (z. B. Oberschenkel/Unterschenkel).
     *
     * @param newCapsules Kapselliste
     */
    public void setCapsules(List<XpbdBoneChain.CapsuleCollider> newCapsules) {
        Objects.requireNonNull(newCapsules, "newCapsules");
        capsules.clear();
        capsules.addAll(newCapsules);
    }

    /**
     * Führt einen XPBD-Simulationsschritt mit Gravitation, Wind, Selbstkollision und Kapsel-Auflösung aus.
     *
     * @param windX Windbeschleunigung X in m/s²
     * @param windY Windbeschleunigung Y in m/s²
     * @param windZ Windbeschleunigung Z in m/s²
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     */
    public void step(float windX, float windY, float windZ, float dt) {
        if (!(dt > 0f)) {
            return;
        }
        int substeps = 4;
        float h = dt / substeps;
        float h2 = h * h;
        float invH = 1f / h;

        for (int s = 0; s < substeps; s++) {
            for (int i = 0; i < count; i++) {
                prevX[i] = posX[i];
                prevY[i] = posY[i];
                prevZ[i] = posZ[i];
                if (maxSkinDistance[i] <= 0f) {
                    posX[i] = skinX[i];
                    posY[i] = skinY[i];
                    posZ[i] = skinZ[i];
                } else {
                    velX[i] = (velX[i] + windX * h) * 0.985f;
                    velY[i] = (velY[i] + (windY - 9.81f) * h) * 0.985f;
                    velZ[i] = (velZ[i] + windZ * h) * 0.985f;
                    posX[i] += velX[i] * h;
                    posY[i] += velY[i] * h;
                    posZ[i] += velZ[i] * h;
                }
            }

            for (int iter = 0; iter < 4; iter++) {
                for (int e = 0; e < edgeA.length; e++) {
                    int a = edgeA[e];
                    int b = edgeB[e];
                    float wA = maxSkinDistance[a] <= 0f ? 0f : 1f;
                    float wB = maxSkinDistance[b] <= 0f ? 0f : 1f;
                    float wSum = wA + wB;
                    if (wSum <= 0f) {
                        continue;
                    }
                    float dx = posX[b] - posX[a];
                    float dy = posY[b] - posY[a];
                    float dz = posZ[b] - posZ[a];
                    float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist < 1e-7f) {
                        continue;
                    }
                    float alpha = edgeCompliance[e] / h2;
                    float corr = (dist - edgeRest[e]) / (wSum + alpha);
                    float nx = dx / dist;
                    float ny = dy / dist;
                    float nz = dz / dist;
                    posX[a] += wA * corr * nx;
                    posY[a] += wA * corr * ny;
                    posZ[a] += wA * corr * nz;
                    posX[b] -= wB * corr * nx;
                    posY[b] -= wB * corr * ny;
                    posZ[b] -= wB * corr * nz;
                }
                applySkinMaxDistance();
                resolveSelfCollisions();
                resolveCapsules();
            }

            for (int i = 0; i < count; i++) {
                if (maxSkinDistance[i] > 0f) {
                    velX[i] = (posX[i] - prevX[i]) * invH;
                    velY[i] = (posY[i] - prevY[i]) * invH;
                    velZ[i] = (posZ[i] - prevZ[i]) * invH;
                }
            }
        }
    }

    private void applySkinMaxDistance() {
        for (int i = 0; i < count; i++) {
            float maxD = maxSkinDistance[i];
            if (maxD <= 0f) {
                posX[i] = skinX[i];
                posY[i] = skinY[i];
                posZ[i] = skinZ[i];
                continue;
            }
            float dx = posX[i] - skinX[i];
            float dy = posY[i] - skinY[i];
            float dz = posZ[i] - skinZ[i];
            float dSq = dx * dx + dy * dy + dz * dz;
            if (dSq > maxD * maxD) {
                float s = maxD / (float) Math.sqrt(dSq);
                posX[i] = skinX[i] + dx * s;
                posY[i] = skinY[i] + dy * s;
                posZ[i] = skinZ[i] + dz * s;
            }
        }
    }

    private void resolveSelfCollisions() {
        float minD = particleRadius * 2f;
        if (minD <= 1e-6f) {
            return;
        }
        float minDSq = minD * minD;
        for (int i = 0; i < count; i++) {
            if (maxSkinDistance[i] <= 0f) {
                continue;
            }
            for (int j = i + 1; j < count; j++) {
                if (maxSkinDistance[j] <= 0f) {
                    continue;
                }
                float dx = posX[j] - posX[i];
                float dy = posY[j] - posY[i];
                float dz = posZ[j] - posZ[i];
                float dSq = dx * dx + dy * dy + dz * dz;
                if (dSq > 1e-10f && dSq < minDSq) {
                    float d = (float) Math.sqrt(dSq);
                    float push = 0.5f * (minD - d) / d;
                    posX[i] -= dx * push;
                    posY[i] -= dy * push;
                    posZ[i] -= dz * push;
                    posX[j] += dx * push;
                    posY[j] += dy * push;
                    posZ[j] += dz * push;
                }
            }
        }
    }

    private void resolveCapsules() {
        for (int i = 0; i < count; i++) {
            if (maxSkinDistance[i] <= 0f) {
                continue;
            }
            for (XpbdBoneChain.CapsuleCollider cap : capsules) {
                float minDist = cap.radius() + particleRadius;
                float abx = cap.bx() - cap.ax();
                float aby = cap.by() - cap.ay();
                float abz = cap.bz() - cap.az();
                float abLenSq = abx * abx + aby * aby + abz * abz;
                float t = 0f;
                if (abLenSq > 1e-8f) {
                    float apx = posX[i] - cap.ax();
                    float apy = posY[i] - cap.ay();
                    float apz = posZ[i] - cap.az();
                    t = Math.max(0f, Math.min(1f, (apx * abx + apy * aby + apz * abz) / abLenSq));
                }
                float cx = cap.ax() + abx * t;
                float cy = cap.ay() + aby * t;
                float cz = cap.az() + abz * t;
                float dx = posX[i] - cx;
                float dy = posY[i] - cy;
                float dz = posZ[i] - cz;
                float distSq = dx * dx + dy * dy + dz * dz;
                if (distSq < minDist * minDist) {
                    float dist = (float) Math.sqrt(distSq);
                    if (dist < 1e-6f) {
                        posZ[i] = cz + minDist;
                    } else {
                        float scale = minDist / dist;
                        posX[i] = cx + dx * scale;
                        posY[i] = cy + dy * scale;
                        posZ[i] = cz + dz * scale;
                    }
                }
            }
        }
    }

    /**
     * Liefert die Position eines Partikels.
     *
     * @param index Partikelindex
     * @return Weltposition
     */
    public Vector3f position(int index) {
        return new Vector3f(posX[index], posY[index], posZ[index]);
    }

    /**
     * Liefert den signierten Abstand eines Partikels zur Kapseloberfläche.
     *
     * @param index Partikelindex
     * @param cap Kapsel
     * @return Abstand (&ge; 0 bedeutet keine Durchdringung)
     */
    public float distanceToCapsule(int index, XpbdBoneChain.CapsuleCollider cap) {
        float abx = cap.bx() - cap.ax();
        float aby = cap.by() - cap.ay();
        float abz = cap.bz() - cap.az();
        float abLenSq = abx * abx + aby * aby + abz * abz;
        float t = 0f;
        if (abLenSq > 1e-8f) {
            float apx = posX[index] - cap.ax();
            float apy = posY[index] - cap.ay();
            float apz = posZ[index] - cap.az();
            t = Math.max(0f, Math.min(1f, (apx * abx + apy * aby + apz * abz) / abLenSq));
        }
        float cx = cap.ax() + abx * t;
        float cy = cap.ay() + aby * t;
        float cz = cap.az() + abz * t;
        float dist = (float) Math.sqrt((posX[index] - cx) * (posX[index] - cx)
                + (posY[index] - cy) * (posY[index] - cy)
                + (posZ[index] - cz) * (posZ[index] - cz));
        return dist - (cap.radius() + particleRadius);
    }

    /**
     * Liefert die Gesamtzahl der Stoffpartikel.
     *
     * @return Partikelanzahl
     */
    public int particleCount() {
        return count;
    }

    private static int[] toIntArray(List<Integer> list) {
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = list.get(i);
        }
        return out;
    }

    private static float[] toFloatArray(List<Float> list) {
        float[] out = new float[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = list.get(i);
        }
        return out;
    }
}
