package de.swfdtf.physics;

/**
 * Allokationsfreier GJK-Strahltest (van den Bergen) gegen die Minkowski-Differenz zweier konvexer Mengen
 * ({@code #3636}, {@code #3637}).
 *
 * <p>{@link #cast} bewegt die konvexe Menge {@code A} (Referenzpunkt {@code s}) entlang der Richtung {@code d} und
 * liefert den Zeitpunkt des ersten Kontakts mit der ruhenden Menge {@code B}: Gesucht ist das kleinste {@code λ},
 * für das
 * {@code s + λ·d} in {@code C = B ⊕ (−(A − s))} liegt. Ohne {@code A} ist es ein gewöhnlicher Strahl gegen {@code B}.
 * Der Löser pflegt ein Simplex von höchstens vier Punkten von {@code C}, reduziert es per Voronoi-Regionen auf den
 * nächsten Punkt zum aktuellen Strahlpunkt und schiebt den Strahlpunkt an die jeweilige Stützebene. Bei Polyedern
 * terminiert das Verfahren endlich, bei glatten Formen konvergiert es linear. Ergebnis: Distanz, Normale (von
 * {@code B} zu {@code A} zeigend) und Kontaktpunkt auf {@code B}. Ohne Heap-Allokation; nicht thread-sicher.</p>
 */
final class GjkRay {

    /** Relative Abbruchschwelle für {@code |v|²}. */
    private static final double TOLERANCE = 1e-24;

    /** Maximale Anzahl Simplex-Iterationen. */
    private static final int MAX_ITERATIONS = 200;

    private final double[] y = new double[12];
    private final double[] wb = new double[12];
    private final double[] lambdaWeights = new double[4];
    private final double[] supportB = new double[3];
    private final double[] supportA = new double[3];
    private final int[] keep = new int[4];
    private final double[] keepWeights = new double[4];
    private final int[] bestKeep = new int[4];
    private final double[] bestWeights = new double[4];
    private final int[] faceKeep = new int[4];
    private final double[] faceWeights = new double[4];
    private int count;
    private double cx;
    private double cy;
    private double cz;

    /** Distanz des ersten Kontakts entlang der (normierten) Richtung. */
    double distance;
    /** Normale, von {@code B} zu {@code A} zeigend (bei Start im Inneren {@code -d}). */
    double normalX;
    double normalY;
    double normalZ;
    /** Kontaktpunkt auf {@code B}. */
    double pointX;
    double pointY;
    double pointZ;
    /** {@code true}, wenn {@code A} schon zu Beginn {@code B} durchdringt oder berührt. */
    boolean startsInside;

    /**
     * Führt den Strahl-/Sweep-Test aus.
     *
     * @param b    ruhende Menge
     * @param a    bewegte Menge oder {@code null} für einen Strahl
     * @param sx   Startpunkt x (Referenzpunkt von {@code a})
     * @param sy   Startpunkt y
     * @param sz   Startpunkt z
     * @param dx   normierte Richtung x
     * @param dy   normierte Richtung y
     * @param dz   normierte Richtung z
     * @param maxT maximale Distanz (nicht negativ; 0 = reiner Überlappungstest)
     * @return {@code true} bei Treffer innerhalb {@code maxT}
     */
    boolean cast(ConvexSupport b, ConvexSupport a, double sx, double sy, double sz,
                 double dx, double dy, double dz, double maxT) {
        final double radius = b.margin() + (a == null ? 0.0 : a.margin());
        final double radiusSq = radius * radius * (1.0 + 1e-10);
        double lambda = 0.0;
        double xx = sx;
        double xy = sy;
        double xz = sz;
        double nx = 0.0;
        double ny = 0.0;
        double nz = 0.0;
        boolean hasNormal = false;
        support(b, a, sx, sy, sz, 1.0, 0.0, 0.0);
        double px = supportB[0] - (a == null ? 0.0 : supportA[0] - sx);
        double py = supportB[1] - (a == null ? 0.0 : supportA[1] - sy);
        double pz = supportB[2] - (a == null ? 0.0 : supportA[2] - sz);
        count = 1;
        store(0, px, py, pz, 1.0);
        cx = px;
        cy = py;
        cz = pz;
        double scale2 = Math.max(px * px + py * py + pz * pz, sx * sx + sy * sy + sz * sz);
        double vx = xx - cx;
        double vy = xy - cy;
        double vz = xz - cz;
        double previous = Double.MAX_VALUE;
        int stalls = 0;
        for (int iteration = 0;; iteration++) {
            double v2 = vx * vx + vy * vy + vz * vz;
            if (v2 <= (radius > 0.0 ? radiusSq : TOLERANCE * (1.0 + scale2))) {
                break;
            }
            if (iteration >= MAX_ITERATIONS) {
                if (v2 > radiusSq + 1e-14 * (1.0 + scale2)) {
                    return false;
                }
                break;
            }
            support(b, a, sx, sy, sz, vx, vy, vz);
            px = supportB[0] - (a == null ? 0.0 : supportA[0] - sx);
            py = supportB[1] - (a == null ? 0.0 : supportA[1] - sy);
            pz = supportB[2] - (a == null ? 0.0 : supportA[2] - sz);
            double vw = vx * (xx - px) + vy * (xy - py) + vz * (xz - pz);
            boolean moved = false;
            double gap = vw - radius * Math.sqrt(v2);
            if (gap > 0.0) {
                double vr = vx * dx + vy * dy + vz * dz;
                if (vr >= 0.0) {
                    return false;
                }
                double next = lambda - gap / vr;
                if (next > maxT) {
                    return false;
                }
                lambda = next;
                xx = sx + lambda * dx;
                xy = sy + lambda * dy;
                xz = sz + lambda * dz;
                double inv = 1.0 / Math.sqrt(v2);
                nx = vx * inv;
                ny = vy * inv;
                nz = vz * inv;
                hasNormal = true;
                moved = true;
            }
            if (!contains(px, py, pz)) {
                store(count, px, py, pz, 0.0);
                count++;
                scale2 = Math.max(scale2, px * px + py * py + pz * pz);
            }
            reduce(xx, xy, xz);
            vx = xx - cx;
            vy = xy - cy;
            vz = xz - cz;
            double now = vx * vx + vy * vy + vz * vz;
            if (!moved && now >= previous) {
                // Rundungsrauschen: erst nach mehreren Iterationen ohne Fortschritt aufgeben.
                if (++stalls >= 8) {
                    if (now > radiusSq + 1e-14 * (1.0 + scale2)) {
                        return false;
                    }
                    break;
                }
            } else {
                stalls = 0;
            }
            previous = Math.min(previous, now);
        }
        distance = lambda;
        startsInside = !hasNormal;
        double finalSq = vx * vx + vy * vy + vz * vz;
        if (hasNormal && radius > 0.0 && finalSq > 0.0) {
            // Gerundete Formen: Die Normale ist die Richtung vom Kern-Simplex zum Strahlpunkt.
            double inv = 1.0 / Math.sqrt(finalSq);
            nx = vx * inv;
            ny = vy * inv;
            nz = vz * inv;
        }
        if (hasNormal) {
            normalX = nx;
            normalY = ny;
            normalZ = nz;
        } else {
            normalX = -dx;
            normalY = -dy;
            normalZ = -dz;
        }
        if (a == null) {
            pointX = xx;
            pointY = xy;
            pointZ = xz;
        } else {
            double qx = 0.0;
            double qy = 0.0;
            double qz = 0.0;
            for (int i = 0; i < count; i++) {
                qx += lambdaWeights[i] * wb[3 * i];
                qy += lambdaWeights[i] * wb[3 * i + 1];
                qz += lambdaWeights[i] * wb[3 * i + 2];
            }
            double rb = b.margin();
            pointX = qx + normalX * rb;
            pointY = qy + normalY * rb;
            pointZ = qz + normalZ * rb;
        }
        return true;
    }

    private void support(ConvexSupport b, ConvexSupport a, double sx, double sy, double sz,
                         double vx, double vy, double vz) {
        b.support(vx, vy, vz, supportB);
        if (a != null) {
            a.support(-vx, -vy, -vz, supportA);
        }
    }

    /** Legt den zuletzt berechneten Stützpunkt samt B-Zeugenpunkt an Position {@code i} ab. */
    private void store(int i, double px, double py, double pz, double weight) {
        y[3 * i] = px;
        y[3 * i + 1] = py;
        y[3 * i + 2] = pz;
        wb[3 * i] = supportB[0];
        wb[3 * i + 1] = supportB[1];
        wb[3 * i + 2] = supportB[2];
        lambdaWeights[i] = weight;
    }

    private boolean contains(double px, double py, double pz) {
        for (int i = 0; i < count; i++) {
            if (y[3 * i] == px && y[3 * i + 1] == py && y[3 * i + 2] == pz) {
                return true;
            }
        }
        return false;
    }

    /** Reduziert das Simplex auf die Träger-Seite, die dem Punkt {@code q} am nächsten liegt. */
    private void reduce(double qx, double qy, double qz) {
        int k;
        switch (count) {
            case 1 -> {
                keep[0] = 0;
                keepWeights[0] = 1.0;
                k = 1;
            }
            case 2 -> k = segment(0, 1, qx, qy, qz, keep, keepWeights);
            case 3 -> k = triangle(0, 1, 2, qx, qy, qz, keep, keepWeights);
            default -> k = tetrahedron(qx, qy, qz);
        }
        // Kompaktieren: Punkte und Zeugen nach vorn schieben (aufsteigende Indizes, daher in-place sicher).
        cx = 0.0;
        cy = 0.0;
        cz = 0.0;
        for (int j = 0; j < k; j++) {
            int i = keep[j];
            y[3 * j] = y[3 * i];
            y[3 * j + 1] = y[3 * i + 1];
            y[3 * j + 2] = y[3 * i + 2];
            wb[3 * j] = wb[3 * i];
            wb[3 * j + 1] = wb[3 * i + 1];
            wb[3 * j + 2] = wb[3 * i + 2];
            lambdaWeights[j] = keepWeights[j];
            cx += keepWeights[j] * y[3 * j];
            cy += keepWeights[j] * y[3 * j + 1];
            cz += keepWeights[j] * y[3 * j + 2];
        }
        count = k;
    }

    private int segment(int i0, int i1, double qx, double qy, double qz, int[] kp, double[] wt) {
        double ax = y[3 * i0];
        double ay = y[3 * i0 + 1];
        double az = y[3 * i0 + 2];
        double abx = y[3 * i1] - ax;
        double aby = y[3 * i1 + 1] - ay;
        double abz = y[3 * i1 + 2] - az;
        double len2 = abx * abx + aby * aby + abz * abz;
        double t = len2 == 0.0 ? 0.0 : ((qx - ax) * abx + (qy - ay) * aby + (qz - az) * abz) / len2;
        if (t <= 0.0) {
            kp[0] = i0;
            wt[0] = 1.0;
            return 1;
        }
        if (t >= 1.0) {
            kp[0] = i1;
            wt[0] = 1.0;
            return 1;
        }
        kp[0] = i0;
        kp[1] = i1;
        wt[0] = 1.0 - t;
        wt[1] = t;
        return 2;
    }

    /** Nächster Punkt auf einem Dreieck (Ericson, „Real-Time Collision Detection“ 5.1.5) mit Regionen-Reduktion. */
    private int triangle(int i0, int i1, int i2, double qx, double qy, double qz, int[] kp, double[] wt) {
        double ax = y[3 * i0];
        double ay = y[3 * i0 + 1];
        double az = y[3 * i0 + 2];
        double abx = y[3 * i1] - ax;
        double aby = y[3 * i1 + 1] - ay;
        double abz = y[3 * i1 + 2] - az;
        double acx = y[3 * i2] - ax;
        double acy = y[3 * i2 + 1] - ay;
        double acz = y[3 * i2 + 2] - az;
        double apx = qx - ax;
        double apy = qy - ay;
        double apz = qz - az;
        double d1 = abx * apx + aby * apy + abz * apz;
        double d2 = acx * apx + acy * apy + acz * apz;
        if (d1 <= 0.0 && d2 <= 0.0) {
            return single(i0, kp, wt);
        }
        double bpx = qx - y[3 * i1];
        double bpy = qy - y[3 * i1 + 1];
        double bpz = qz - y[3 * i1 + 2];
        double d3 = abx * bpx + aby * bpy + abz * bpz;
        double d4 = acx * bpx + acy * bpy + acz * bpz;
        if (d3 >= 0.0 && d4 <= d3) {
            return single(i1, kp, wt);
        }
        double vc = d1 * d4 - d3 * d2;
        if (vc <= 0.0 && d1 >= 0.0 && d3 <= 0.0) {
            return pair(i0, i1, d1 / (d1 - d3), kp, wt);
        }
        double cpx = qx - y[3 * i2];
        double cpy = qy - y[3 * i2 + 1];
        double cpz = qz - y[3 * i2 + 2];
        double d5 = abx * cpx + aby * cpy + abz * cpz;
        double d6 = acx * cpx + acy * cpy + acz * cpz;
        if (d6 >= 0.0 && d5 <= d6) {
            return single(i2, kp, wt);
        }
        double vb = d5 * d2 - d1 * d6;
        if (vb <= 0.0 && d2 >= 0.0 && d6 <= 0.0) {
            return pair(i0, i2, d2 / (d2 - d6), kp, wt);
        }
        double va = d3 * d6 - d5 * d4;
        if (va <= 0.0 && d4 - d3 >= 0.0 && d5 - d6 >= 0.0) {
            return pair(i1, i2, (d4 - d3) / ((d4 - d3) + (d5 - d6)), kp, wt);
        }
        double sum = va + vb + vc;
        if (sum == 0.0) {
            return single(i0, kp, wt);
        }
        double inv = 1.0 / sum;
        double v = vb * inv;
        double w = vc * inv;
        kp[0] = i0;
        kp[1] = i1;
        kp[2] = i2;
        wt[0] = 1.0 - v - w;
        wt[1] = v;
        wt[2] = w;
        return 3;
    }

    private static int single(int i, int[] kp, double[] wt) {
        kp[0] = i;
        wt[0] = 1.0;
        return 1;
    }

    private static int pair(int i, int j, double t, int[] kp, double[] wt) {
        kp[0] = i;
        kp[1] = j;
        wt[0] = 1.0 - t;
        wt[1] = t;
        return 2;
    }

    private int tetrahedron(double qx, double qy, double qz) {
        int bestK = 0;
        double bestDist = Double.MAX_VALUE;
        for (int face = 0; face < 4; face++) {
            int i = face == 3 ? 1 : 0;
            int j;
            int k;
            int opposite;
            switch (face) {
                case 0 -> {
                    j = 1;
                    k = 2;
                    opposite = 3;
                }
                case 1 -> {
                    j = 2;
                    k = 3;
                    opposite = 1;
                }
                case 2 -> {
                    j = 3;
                    k = 1;
                    opposite = 2;
                }
                default -> {
                    j = 3;
                    k = 2;
                    opposite = 0;
                }
            }
            double ax = y[3 * i];
            double ay = y[3 * i + 1];
            double az = y[3 * i + 2];
            double ux = y[3 * j] - ax;
            double uy = y[3 * j + 1] - ay;
            double uz = y[3 * j + 2] - az;
            double wx = y[3 * k] - ax;
            double wy = y[3 * k + 1] - ay;
            double wz = y[3 * k + 2] - az;
            double nx = uy * wz - uz * wy;
            double ny = uz * wx - ux * wz;
            double nz = ux * wy - uy * wx;
            double sq = nx * (qx - ax) + ny * (qy - ay) + nz * (qz - az);
            double so = nx * (y[3 * opposite] - ax) + ny * (y[3 * opposite + 1] - ay) + nz * (y[3 * opposite + 2] - az);
            if (sq * so > 0.0) {
                continue;
            }
            int faceCount = triangle(i, j, k, qx, qy, qz, faceKeep, faceWeights);
            double px = 0.0;
            double py = 0.0;
            double pz = 0.0;
            for (int m = 0; m < faceCount; m++) {
                px += faceWeights[m] * y[3 * faceKeep[m]];
                py += faceWeights[m] * y[3 * faceKeep[m] + 1];
                pz += faceWeights[m] * y[3 * faceKeep[m] + 2];
            }
            double dist = (qx - px) * (qx - px) + (qy - py) * (qy - py) + (qz - pz) * (qz - pz);
            if (dist < bestDist) {
                bestDist = dist;
                bestK = faceCount;
                for (int m = 0; m < faceCount; m++) {
                    bestKeep[m] = faceKeep[m];
                    bestWeights[m] = faceWeights[m];
                }
            }
        }
        if (bestK > 0) {
            // Indizes aufsteigend sortieren (Voraussetzung für das In-place-Kompaktieren).
            for (int a = 1; a < bestK; a++) {
                int idx = bestKeep[a];
                double w = bestWeights[a];
                int b = a - 1;
                while (b >= 0 && bestKeep[b] > idx) {
                    bestKeep[b + 1] = bestKeep[b];
                    bestWeights[b + 1] = bestWeights[b];
                    b--;
                }
                bestKeep[b + 1] = idx;
                bestWeights[b + 1] = w;
            }
            for (int m = 0; m < bestK; m++) {
                keep[m] = bestKeep[m];
                keepWeights[m] = bestWeights[m];
            }
            return bestK;
        }
        // Punkt liegt im Inneren: baryzentrische Koordinaten über Spatprodukte.
        double ax = y[0];
        double ay = y[1];
        double az = y[2];
        double bx = y[3] - ax;
        double by = y[4] - ay;
        double bz = y[5] - az;
        double ccx = y[6] - ax;
        double ccy = y[7] - ay;
        double ccz = y[8] - az;
        double dx = y[9] - ax;
        double dy = y[10] - ay;
        double dz = y[11] - az;
        double px = qx - ax;
        double py = qy - ay;
        double pz = qz - az;
        double vol = triple(bx, by, bz, ccx, ccy, ccz, dx, dy, dz);
        for (int m = 0; m < 4; m++) {
            keep[m] = m;
        }
        if (vol == 0.0) {
            keepWeights[0] = 1.0;
            return 1;
        }
        double wB = triple(px, py, pz, ccx, ccy, ccz, dx, dy, dz) / vol;
        double wC = triple(bx, by, bz, px, py, pz, dx, dy, dz) / vol;
        double wD = triple(bx, by, bz, ccx, ccy, ccz, px, py, pz) / vol;
        keepWeights[0] = 1.0 - wB - wC - wD;
        keepWeights[1] = wB;
        keepWeights[2] = wC;
        keepWeights[3] = wD;
        return 4;
    }

    private static double triple(double ax, double ay, double az, double bx, double by, double bz,
                                 double cx, double cy, double cz) {
        return ax * (by * cz - bz * cy) + ay * (bz * cx - bx * cz) + az * (bx * cy - by * cx);
    }
}
