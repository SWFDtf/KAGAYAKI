package de.swfdtf.graphics;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Sekundär-Physik für 3D-Bone-Ketten (Haare, Schwänze, Ohrringe) per XPBD mit Kapsel-Kollidern ({@code #4876}).
 *
 * <p>Simuliert eine offene Partikelkette mit fixiertem Wurzelknoten (Index {@code 0}), XPBD-Distanzbedingungen
 * und radialer Kollisionsauflösung gegen Körperkapseln. Substepping sorgt für numerische Stabilität auch bei
 * schnellen Drehungen.</p>
 */
public final class XpbdBoneChain {

    /**
     * Bewegliche Kollisionskapsel im Weltraum.
     *
     * @param ax Startpunkt X
     * @param ay Startpunkt Y
     * @param az Startpunkt Z
     * @param bx Endpunkt X
     * @param by Endpunkt Y
     * @param bz Endpunkt Z
     * @param radius Kapselradius (&gt; 0)
     */
    public record CapsuleCollider(float ax, float ay, float az, float bx, float by, float bz, float radius) {
        /**
         * Validiert den Kapselradius.
         *
         * @param ax Startpunkt X
         * @param ay Startpunkt Y
         * @param az Startpunkt Z
         * @param bx Endpunkt X
         * @param by Endpunkt Y
         * @param bz Endpunkt Z
         * @param radius Radius (&gt; 0)
         */
        public CapsuleCollider {
            if (!(radius > 0f)) {
                throw new IllegalArgumentException("Kapselradius muss > 0 sein");
            }
        }
    }

    private final int count;
    private final float[] restLengths;
    private final float[] posX;
    private final float[] posY;
    private final float[] posZ;
    private final float[] prevX;
    private final float[] prevY;
    private final float[] prevZ;
    private final float[] velX;
    private final float[] velY;
    private final float[] velZ;
    private final float[] lambdas;

    private final float particleRadius;
    private final float compliance;
    private final float damping;
    private final int substeps;
    private final List<CapsuleCollider> capsules = new ArrayList<>();

    /**
     * Erzeugt eine XPBD-Kette ab einem Startpunkt mit gegebener Segmentrichtung.
     *
     * @param nodeCount Anzahl der Knoten (&ge; 2, Knoten {@code 0} ist die Wurzel)
     * @param segmentLength Länge eines Segments in Metern (&gt; 0)
     * @param startX Wurzel-X
     * @param startY Wurzel-Y
     * @param startZ Wurzel-Z
     * @param particleRadius Kollisionsradius je Knoten (&ge; 0)
     * @param compliance XPBD-Nachgiebigkeit (&ge; 0; {@code 0} = starr)
     * @param damping Geschwindigkeitsdämpfung je Schritt in {@code [0, 1]}
     * @param substeps Anzahl Teilschritte je Update (&ge; 1)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public XpbdBoneChain(int nodeCount, float segmentLength, float startX, float startY, float startZ,
                         float particleRadius, float compliance, float damping, int substeps) {
        if (nodeCount < 2 || !(segmentLength > 0f) || !(particleRadius >= 0f)
                || !(compliance >= 0f) || !(damping >= 0f && damping <= 1f) || substeps < 1) {
            throw new IllegalArgumentException("Ungültige Parameter für XpbdBoneChain");
        }
        this.count = nodeCount;
        this.particleRadius = particleRadius;
        this.compliance = compliance;
        this.damping = damping;
        this.substeps = substeps;
        this.restLengths = new float[nodeCount - 1];
        this.posX = new float[nodeCount];
        this.posY = new float[nodeCount];
        this.posZ = new float[nodeCount];
        this.prevX = new float[nodeCount];
        this.prevY = new float[nodeCount];
        this.prevZ = new float[nodeCount];
        this.velX = new float[nodeCount];
        this.velY = new float[nodeCount];
        this.velZ = new float[nodeCount];
        this.lambdas = new float[nodeCount - 1];

        for (int i = 0; i < nodeCount; i++) {
            posX[i] = startX;
            posY[i] = startY - i * segmentLength;
            posZ[i] = startZ;
            prevX[i] = posX[i];
            prevY[i] = posY[i];
            prevZ[i] = posZ[i];
            if (i < nodeCount - 1) {
                restLengths[i] = segmentLength;
            }
        }
    }

    /**
     * Ersetzt die aktiven Kollisionskapseln.
     *
     * @param newCapsules Kapsel-Liste
     */
    public void setCapsules(List<CapsuleCollider> newCapsules) {
        Objects.requireNonNull(newCapsules, "newCapsules");
        capsules.clear();
        capsules.addAll(newCapsules);
    }

    /**
     * Schreitet die XPBD-Simulation mit neuem Wurzelanker um {@code dt} Sekunden fort.
     *
     * @param anchorX Ziel-Wurzel-X
     * @param anchorY Ziel-Wurzel-Y
     * @param anchorZ Ziel-Wurzel-Z
     * @param gravityX Gravitation X in m/s²
     * @param gravityY Gravitation Y in m/s²
     * @param gravityZ Gravitation Z in m/s²
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     */
    public void step(float anchorX, float anchorY, float anchorZ,
                     float gravityX, float gravityY, float gravityZ, float dt) {
        if (!(dt > 0f)) {
            return;
        }
        float h = dt / substeps;
        float h2 = h * h;
        float alpha = compliance / h2;
        float damp = 1f - damping;
        float startAx = posX[0];
        float startAy = posY[0];
        float startAz = posZ[0];

        for (int s = 0; s < substeps; s++) {
            float u = (s + 1f) / substeps;
            float ax = startAx + (anchorX - startAx) * u;
            float ay = startAy + (anchorY - startAy) * u;
            float az = startAz + (anchorZ - startAz) * u;

            for (int i = 0; i < count; i++) {
                prevX[i] = posX[i];
                prevY[i] = posY[i];
                prevZ[i] = posZ[i];
                if (i == 0) {
                    posX[0] = ax;
                    posY[0] = ay;
                    posZ[0] = az;
                } else {
                    velX[i] = (velX[i] + gravityX * h) * damp;
                    velY[i] = (velY[i] + gravityY * h) * damp;
                    velZ[i] = (velZ[i] + gravityZ * h) * damp;
                    posX[i] += velX[i] * h;
                    posY[i] += velY[i] * h;
                    posZ[i] += velZ[i] * h;
                }
            }

            java.util.Arrays.fill(lambdas, 0f);
            for (int iter = 0; iter < 4; iter++) {
                for (int i = 0; i < count - 1; i++) {
                    int j = i + 1;
                    float dx = posX[j] - posX[i];
                    float dy = posY[j] - posY[i];
                    float dz = posZ[j] - posZ[i];
                    float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist < 1e-7f) {
                        continue;
                    }
                    float c = dist - restLengths[i];
                    float w1 = i == 0 ? 0f : 1f;
                    float w2 = 1f;
                    float denom = w1 + w2 + alpha;
                    float dLambda = -(c + alpha * lambdas[i]) / denom;
                    lambdas[i] += dLambda;
                    float nx = dx / dist;
                    float ny = dy / dist;
                    float nz = dz / dist;
                    if (w1 > 0f) {
                        posX[i] -= w1 * dLambda * nx;
                        posY[i] -= w1 * dLambda * ny;
                        posZ[i] -= w1 * dLambda * nz;
                    }
                    posX[j] += w2 * dLambda * nx;
                    posY[j] += w2 * dLambda * ny;
                    posZ[j] += w2 * dLambda * nz;
                }
                resolveCapsules();
                posX[0] = ax;
                posY[0] = ay;
                posZ[0] = az;
            }

            float invH = 1f / h;
            for (int i = 1; i < count; i++) {
                velX[i] = (posX[i] - prevX[i]) * invH;
                velY[i] = (posY[i] - prevY[i]) * invH;
                velZ[i] = (posZ[i] - prevZ[i]) * invH;
            }
        }
    }

    private void resolveCapsules() {
        for (int i = 1; i < count; i++) {
            for (CapsuleCollider cap : capsules) {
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
     * Liefert den signierten Abstand eines Knotens zur angegebenen Kapseloberfläche.
     *
     * @param node Knotenindex
     * @param cap Kapsel
     * @return Abstand (&ge; 0 bedeutet keine Durchdringung)
     */
    public float distanceToCapsule(int node, CapsuleCollider cap) {
        float abx = cap.bx() - cap.ax();
        float aby = cap.by() - cap.ay();
        float abz = cap.bz() - cap.az();
        float abLenSq = abx * abx + aby * aby + abz * abz;
        float t = 0f;
        if (abLenSq > 1e-8f) {
            float apx = posX[node] - cap.ax();
            float apy = posY[node] - cap.ay();
            float apz = posZ[node] - cap.az();
            t = Math.max(0f, Math.min(1f, (apx * abx + apy * aby + apz * abz) / abLenSq));
        }
        float cx = cap.ax() + abx * t;
        float cy = cap.ay() + aby * t;
        float cz = cap.az() + abz * t;
        float dist = (float) Math.sqrt((posX[node] - cx) * (posX[node] - cx)
                + (posY[node] - cy) * (posY[node] - cy)
                + (posZ[node] - cz) * (posZ[node] - cz));
        return dist - (cap.radius() + particleRadius);
    }

    /**
     * Liefert die aktuelle Weltposition eines Knotens.
     *
     * @param index Knotenindex
     * @return Kopie der Position
     */
    public Vector3f position(int index) {
        return new Vector3f(posX[index], posY[index], posZ[index]);
    }

    /**
     * Liefert die Knotenzahl der Kette.
     *
     * @return Anzahl Knoten
     */
    public int nodeCount() {
        return count;
    }

    /**
     * Liefert die Ruhelänge eines Segments.
     *
     * @param segment Segmentindex ({@code 0..nodeCount-2})
     * @return Länge in Metern
     */
    public float restLength(int segment) {
        return restLengths[segment];
    }
}
