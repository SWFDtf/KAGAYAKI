package de.swfdtf.graphics;

import de.swfdtf.core.JobSystem;

import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;

/**
 * Laufzeit für {@link AnimGraph}: wertet den Graphen je Charakter in einer Pull-basierten Pose-Pipeline aus
 * ({@code #4823}).
 *
 * <p>{@link #update(float)} schreibt für jeden Charakter die Ausgabepose in {@link #output()} (Pose-Index =
 * Charakterindex). Die Auswertung beginnt am Ausgabeknoten und zieht nur benötigte Eingänge: Blend-Knoten mit
 * Gewicht 0 oder 1 werten nur einen Eingang aus, Zustandsknoten nur den aktiven (und während des Crossfades den
 * vorherigen) Zustand; Knoten mit mehreren Verbrauchern werden je Charakter nur einmal berechnet und danach aus
 * einer Cache-Pose kopiert. Zwischenposen stammen aus einem Pool gemeinsam genutzter {@link PoseBuffer}s
 * ({@link AnimGraph#scratchPoses()} Posen je Eintrag), der je laufendem Job einen Eintrag ausleiht. Mit einem
 * {@link JobSystem} werden die Charaktere in Blöcke geteilt und parallel ausgewertet; ohne Job-System läuft alles
 * auf dem aufrufenden Thread. Der Auswertungspfad ist bis auf die Job-Handles allokationsfrei.</p>
 *
 * <p>Parameter werden zwischen Updates gesetzt; {@link #update(float)} darf nicht gleichzeitig mit anderen
 * Methoden aufgerufen werden.</p>
 */
public final class AnimGraphRuntime {

    private static final float EPS = 1e-5f;

    private final AnimGraph graph;
    private final int capacity;
    private final int nodeCount;
    private final int paramCount;
    private final float[] params;
    private final float[] nodeTime;
    private final int[] stateCurrent;
    private final int[] statePrevious;
    private final PoseBuffer output;
    private final JobSystem jobs;
    private final ArrayBlockingQueue<Scratch> pool;
    private final Runnable[] chunkJobs;
    private final Runnable spawnChunks;
    private int characterCount;
    private int activeChunks;
    private float dt;
    private int poolCreated;

    /**
     * Erstellt eine Laufzeit.
     *
     * @param graph kompilierter Graph
     * @param capacity maximale Charakteranzahl
     * @param jobs Job-System für parallele Auswertung oder {@code null} für single-threaded
     */
    public AnimGraphRuntime(AnimGraph graph, int capacity, JobSystem jobs) {
        this.graph = Objects.requireNonNull(graph, "graph");
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity muss >= 1 sein");
        }
        this.capacity = capacity;
        this.nodeCount = graph.nodeCount();
        this.paramCount = graph.parameterCount();
        this.params = new float[capacity * paramCount];
        this.nodeTime = new float[capacity * nodeCount];
        this.stateCurrent = new int[capacity * nodeCount];
        this.statePrevious = new int[capacity * nodeCount];
        this.output = new PoseBuffer(graph.skeleton(), capacity);
        this.jobs = jobs;
        int workers = jobs == null ? 1 : jobs.workerCount();
        this.pool = new ArrayBlockingQueue<>(workers + 2);
        for (int i = 0; i < workers + 1; i++) {
            pool.add(newScratch());
        }
        int chunks = jobs == null ? 1 : workers * 8;
        this.chunkJobs = new Runnable[chunks];
        for (int i = 0; i < chunks; i++) {
            final int chunk = i;
            chunkJobs[i] = () -> runChunk(chunk);
        }
        this.spawnChunks = () -> {
            for (int i = 0; i < activeChunks; i++) {
                jobs.spawnChild(chunkJobs[i]);
            }
        };
    }

    private Scratch newScratch() {
        poolCreated++;
        return new Scratch(new PoseBuffer(graph.skeleton(), graph.scratchPoses()), nodeCount);
    }

    /**
     * Fügt einen Charakter mit den Parameter-Standardwerten hinzu.
     *
     * @return Charakterindex (= Pose-Index in {@link #output()})
     * @throws IllegalStateException wenn die Kapazität erschöpft ist
     */
    public int addCharacter() {
        if (characterCount == capacity) {
            throw new IllegalStateException("Kapazität erschöpft");
        }
        int c = characterCount++;
        System.arraycopy(graph.parameterDefaults, 0, params, c * paramCount, paramCount);
        for (int n = 0; n < nodeCount; n++) {
            stateCurrent[c * nodeCount + n] = 0;
            statePrevious[c * nodeCount + n] = -1;
            nodeTime[c * nodeCount + n] = 0f;
        }
        return c;
    }

    /**
     * Liefert die Charakteranzahl.
     *
     * @return Charaktere
     */
    public int characterCount() {
        return characterCount;
    }

    /**
     * Setzt einen Parameter.
     *
     * @param character Charakter
     * @param param Parameterindex
     * @param value Wert
     */
    public void setParameter(int character, int param, float value) {
        checkCharacter(character);
        params[character * paramCount + param] = value;
    }

    /**
     * Liest einen Parameter.
     *
     * @param character Charakter
     * @param param Parameterindex
     * @return Wert
     */
    public float parameter(int character, int param) {
        checkCharacter(character);
        return params[character * paramCount + param];
    }

    /**
     * Liefert die lokale Zeit eines Clip-Knotens bzw. die Crossfade-Zeit eines Zustandsknotens.
     *
     * @param character Charakter
     * @param node Knoten
     * @return Zeit in Sekunden
     */
    public float nodeTime(int character, int node) {
        checkCharacter(character);
        return nodeTime[character * nodeCount + node];
    }

    /**
     * Liefert den aktiven Zustand eines Zustandsknotens.
     *
     * @param character Charakter
     * @param node Zustandsknoten
     * @return Zustandsindex
     */
    public int activeState(int character, int node) {
        checkCharacter(character);
        return stateCurrent[character * nodeCount + node];
    }

    /**
     * Liefert den vorherigen Zustand eines Zustandsknotens (Quelle der laufenden Überblendung).
     *
     * @param character Charakter
     * @param node Zustandsknoten
     * @return Zustandsindex oder {@code -1}, wenn noch kein Wechsel stattfand
     */
    public int previousState(int character, int node) {
        checkCharacter(character);
        return statePrevious[character * nodeCount + node];
    }

    /**
     * Stellt den Laufzeitzustand eines Knotens wieder her (Austausch des Graphen im laufenden Spiel): Zeit eines
     * Clips bzw. Zustand, Vorgänger und Überblendzeit eines Zustandsknotens.
     *
     * @param character Charakter
     * @param node Knoten
     * @param current aktueller Zustand (bei Clips {@code 0})
     * @param previous vorheriger Zustand oder {@code -1}
     * @param time Clipzeit bzw. Überblendzeit in Sekunden
     */
    public void restoreNode(int character, int node, int current, int previous, float time) {
        checkCharacter(character);
        int i = character * nodeCount + node;
        stateCurrent[i] = current;
        statePrevious[i] = previous;
        nodeTime[i] = time;
    }

    /**
     * Liefert den Ausgabepuffer (eine Pose je Charakter).
     *
     * @return Ausgabeposen
     */
    public PoseBuffer output() {
        return output;
    }

    /**
     * Liefert die Anzahl bisher angelegter Pool-Einträge.
     *
     * @return Pool-Einträge
     */
    public int poolEntriesCreated() {
        return poolCreated;
    }

    /**
     * Liefert die Summe der im letzten Update berechneten Knoten über alle Charaktere (ohne Cache-Treffer).
     *
     * @return ausgewertete Knoten
     */
    public long lastEvaluatedNodes() {
        long sum = 0;
        for (Scratch s : pool) {
            sum += s.evaluated;
        }
        return sum;
    }

    /**
     * Liefert die Summe der im letzten Update aus dem Ergebnis-Cache geteilter Knoten bedienten Abfragen.
     *
     * @return Cache-Treffer
     */
    public long lastCacheHits() {
        long sum = 0;
        for (Scratch s : pool) {
            sum += s.cacheHits;
        }
        return sum;
    }

    /**
     * Schreitet alle Charaktere um {@code dt} fort und wertet ihre Graphen aus.
     *
     * @param deltaSeconds Zeitschritt in Sekunden
     */
    public void update(float deltaSeconds) {
        this.dt = deltaSeconds;
        for (Scratch s : pool) {
            s.evaluated = 0;
            s.cacheHits = 0;
        }
        if (characterCount == 0) {
            return;
        }
        if (jobs == null || characterCount < 2) {
            activeChunks = 1;
            runChunk(0);
            return;
        }
        activeChunks = Math.min(chunkJobs.length, characterCount);
        JobSystem.JobHandle root = jobs.submit(spawnChunks);
        // kurzes aktives Warten statt Park-Intervallen des externen waitFor (Latenz im Sub-Millisekunden-Budget)
        while (!root.isDone()) {
            Thread.onSpinWait();
        }
        jobs.waitFor(root);
    }

    private void runChunk(int chunk) {
        int start = (int) ((long) characterCount * chunk / activeChunks);
        int end = (int) ((long) characterCount * (chunk + 1) / activeChunks);
        Scratch scratch = pool.poll();
        if (scratch == null) {
            synchronized (this) {
                scratch = newScratch();
            }
        }
        try {
            for (int c = start; c < end; c++) {
                scratch.stamp++;
                advance(c);
                evaluate(graph.output, c, output, c, scratch, 0);
            }
        } finally {
            pool.offer(scratch);
        }
    }

    private void advance(int c) {
        int base = c * nodeCount;
        for (int n = 0; n < nodeCount; n++) {
            if (!graph.reachable[n]) {
                continue;
            }
            if (graph.types[n] == AnimGraph.NodeType.CLIP) {
                float duration = graph.sources[n].duration();
                float t = nodeTime[base + n] + dt * graph.speeds[n];
                if (duration <= 0f) {
                    t = 0f;
                } else if (graph.loops[n]) {
                    t %= duration;
                    if (t < 0f) {
                        t += duration;
                    }
                } else {
                    t = Math.max(0f, Math.min(duration, t));
                }
                nodeTime[base + n] = t;
            } else if (graph.types[n] == AnimGraph.NodeType.STATE) {
                int states = graph.stateInputs[n].length;
                int target = Math.max(0, Math.min(states - 1, (int) params[c * paramCount + graph.paramA[n]]));
                if (target != stateCurrent[base + n]) {
                    statePrevious[base + n] = stateCurrent[base + n];
                    stateCurrent[base + n] = target;
                    nodeTime[base + n] = 0f;
                } else {
                    nodeTime[base + n] += dt;
                }
            }
        }
    }

    private void evaluate(int node, int c, PoseBuffer dst, int dstPose, Scratch s, int free) {
        int slot = graph.cacheSlot[node];
        if (slot < 0) {
            compute(node, c, dst, dstPose, s, free);
            return;
        }
        int cachePose = graph.tempPoses + slot;
        if (s.cacheStamp[node] == s.stamp) {
            s.cacheHits++;
            dst.copyPose(s.poses, cachePose, dstPose);
            return;
        }
        compute(node, c, dst, dstPose, s, free);
        s.poses.copyPose(dst, dstPose, cachePose);
        s.cacheStamp[node] = s.stamp;
    }

    private void compute(int node, int c, PoseBuffer dst, int dstPose, Scratch s, int free) {
        s.evaluated++;
        switch (graph.types[node]) {
            case CLIP -> graph.sources[node].sample(nodeTime[c * nodeCount + node], dst, dstPose);
            case BLEND -> {
                float w = params[c * paramCount + graph.paramA[node]];
                if (w <= 0f) {
                    evaluate(graph.inputA[node], c, dst, dstPose, s, free);
                } else if (w >= 1f) {
                    evaluate(graph.inputB[node], c, dst, dstPose, s, free);
                } else {
                    evaluate(graph.inputA[node], c, dst, dstPose, s, free);
                    evaluate(graph.inputB[node], c, s.poses, free, s, free + 1);
                    dst.blend(dst, dstPose, s.poses, free, w, dstPose);
                }
            }
            case TWO_BONE_IK -> {
                evaluate(graph.inputA[node], c, dst, dstPose, s, free);
                float w = Math.min(1f, params[c * paramCount + graph.paramB[node]]);
                if (w > 0f) {
                    int p = c * paramCount + graph.paramA[node];
                    solveTwoBoneIk(graph.ikBones[node], params[p], params[p + 1], params[p + 2], w, dst, dstPose, s);
                }
            }
            case STATE -> {
                int base = c * nodeCount + node;
                int[] inputs = graph.stateInputs[node];
                int cur = stateCurrent[base];
                int prev = statePrevious[base];
                float fade = graph.crossfades[node];
                float elapsed = nodeTime[base];
                evaluate(inputs[cur], c, dst, dstPose, s, free);
                if (prev >= 0 && prev != cur && fade > 0f && elapsed < fade) {
                    evaluate(inputs[prev], c, s.poses, free, s, free + 1);
                    dst.blend(s.poses, free, dst, dstPose, elapsed / fade, dstPose);
                }
            }
            default -> throw new IllegalStateException();
        }
    }

    /**
     * Analytische Zwei-Gelenk-IK (Kosinussatz) in lokalen Rotationen; Kette {@code [root, mid, end, Ahnen…]}.
     */
    private static void solveTwoBoneIk(int[] chain, float tx, float ty, float tz, float weight, PoseBuffer pose,
                                       int p, Scratch s) {
        float[] blk = s.block(pose.poseStride());
        int bs = pose.boneStride();
        pose.readBlock(p, blk, 0);
        float[] g = s.global;
        g[0] = 0f;
        g[1] = 0f;
        g[2] = 0f;
        g[3] = 0f;
        g[4] = 0f;
        g[5] = 0f;
        g[6] = 1f;
        g[7] = 1f;
        g[8] = 1f;
        g[9] = 1f;
        for (int i = chain.length - 1; i >= 3; i--) {
            composeInto(g, 0, blk, bs, chain[i], g, 0, s);
        }
        int root = chain[0];
        int mid = chain[1];
        int end = chain[2];
        float[] a = s.a;
        float[] b = s.b;
        float[] e = s.e;
        composeInto(g, 0, blk, bs, root, a, 0, s);
        composeInto(a, 0, blk, bs, mid, b, 0, s);
        composeInto(b, 0, blk, bs, end, e, 0, s);

        float abx = b[0] - a[0];
        float aby = b[1] - a[1];
        float abz = b[2] - a[2];
        float cbx = b[0] - e[0];
        float cby = b[1] - e[1];
        float cbz = b[2] - e[2];
        float acx = e[0] - a[0];
        float acy = e[1] - a[1];
        float acz = e[2] - a[2];
        float atx = tx - a[0];
        float aty = ty - a[1];
        float atz = tz - a[2];
        float lab = len(abx, aby, abz);
        float lcb = len(cbx, cby, cbz);
        float lac = len(acx, acy, acz);
        float latRaw = len(atx, aty, atz);
        if (lab < EPS || lcb < EPS || lac < EPS || latRaw < EPS) {
            return;
        }
        float lat = Math.max(EPS, Math.min(latRaw, lab + lcb - EPS));
        float acAb0 = acos((acx * abx + acy * aby + acz * abz) / (lac * lab));
        float baBc0 = acos((-abx * -cbx + -aby * -cby + -abz * -cbz) / (lab * lcb));
        float acAt0 = acos((acx * atx + acy * aty + acz * atz) / (lac * latRaw));
        float acAb1 = acos((lcb * lcb - lab * lab - lat * lat) / (-2f * lab * lat));
        float baBc1 = acos((lat * lat - lab * lab - lcb * lcb) / (-2f * lab * lcb));
        // axis0 = normalize(cross(ac, ab)), Fallback bei gestreckter Kette
        float ax0 = acy * abz - acz * aby;
        float ay0 = acz * abx - acx * abz;
        float az0 = acx * aby - acy * abx;
        float l0 = len(ax0, ay0, az0);
        if (l0 < EPS * lac * lab) {
            float px = Math.abs(acx) < 0.9f * lac ? 1f : 0f;
            float py = px == 1f ? 0f : 1f;
            ax0 = acy * 0f - acz * py;
            ay0 = acz * px - acx * 0f;
            az0 = acx * py - acy * px;
            l0 = len(ax0, ay0, az0);
        }
        ax0 /= l0;
        ay0 /= l0;
        az0 /= l0;
        float ax1 = acy * atz - acz * aty;
        float ay1 = acz * atx - acx * atz;
        float az1 = acx * aty - acy * atx;
        float l1 = len(ax1, ay1, az1);
        float[] r = s.tmp;
        // lokale Achsen: G⁻¹ · Achse
        float[] q0 = s.q0;
        PoseMath.rotate(-a[3], -a[4], -a[5], a[6], ax0, ay0, az0, r, 0);
        axisAngle(r[0], r[1], r[2], acAb1 - acAb0, q0, 0);
        float[] q1 = s.q1;
        PoseMath.rotate(-b[3], -b[4], -b[5], b[6], ax0, ay0, az0, r, 0);
        axisAngle(r[0], r[1], r[2], baBc1 - baBc0, q1, 0);
        float[] q2 = s.q2;
        if (l1 > EPS * lac * latRaw) {
            PoseMath.rotate(-a[3], -a[4], -a[5], a[6], ax1 / l1, ay1 / l1, az1 / l1, r, 0);
            axisAngle(r[0], r[1], r[2], acAt0, q2, 0);
        } else {
            q2[0] = 0f;
            q2[1] = 0f;
            q2[2] = 0f;
            q2[3] = 1f;
        }
        // Welt: erst Beugung (r0 an a, r1 an b), dann Ausrichtung auf das Ziel (r2) → a_lr · r2 · r0, b_lr · r1
        PoseMath.quatMul(q2[0], q2[1], q2[2], q2[3], q0[0], q0[1], q0[2], q0[3], r, 0);
        applyLocal(pose, p, blk, bs, root, r, weight, s);
        applyLocal(pose, p, blk, bs, mid, q1, weight, s);
    }

    private static void applyLocal(PoseBuffer pose, int p, float[] blk, int bs, int bone, float[] delta, float weight,
                                   Scratch s) {
        float lx = blk[PoseBuffer.QX * bs + bone];
        float ly = blk[PoseBuffer.QY * bs + bone];
        float lz = blk[PoseBuffer.QZ * bs + bone];
        float lw = blk[PoseBuffer.QW * bs + bone];
        float[] n = s.q3;
        PoseMath.quatMul(lx, ly, lz, lw, delta[0], delta[1], delta[2], delta[3], n, 0);
        if (weight < 1f) {
            float sign = lx * n[0] + ly * n[1] + lz * n[2] + lw * n[3] < 0f ? -weight : weight;
            float iw = 1f - weight;
            n[0] = lx * iw + n[0] * sign;
            n[1] = ly * iw + n[1] * sign;
            n[2] = lz * iw + n[2] * sign;
            n[3] = lw * iw + n[3] * sign;
        }
        PoseMath.normalize(n, 0);
        pose.set(PoseBuffer.QX, p, bone, n[0]);
        pose.set(PoseBuffer.QY, p, bone, n[1]);
        pose.set(PoseBuffer.QZ, p, bone, n[2]);
        pose.set(PoseBuffer.QW, p, bone, n[3]);
    }

    /** {@code out = parent ∘ local(bone)}; Layout {@code px py pz qx qy qz qw sx sy sz}. */
    private static void composeInto(float[] parent, int po, float[] blk, int bs, int bone, float[] out, int oo,
                                    Scratch s) {
        float lx = blk[PoseBuffer.TX * bs + bone] * parent[po + 7];
        float ly = blk[PoseBuffer.TY * bs + bone] * parent[po + 8];
        float lz = blk[PoseBuffer.TZ * bs + bone] * parent[po + 9];
        float pqx = parent[po + 3];
        float pqy = parent[po + 4];
        float pqz = parent[po + 5];
        float pqw = parent[po + 6];
        float[] r = s.tmp;
        PoseMath.rotate(pqx, pqy, pqz, pqw, lx, ly, lz, r, 0);
        float px = parent[po] + r[0];
        float py = parent[po + 1] + r[1];
        float pz = parent[po + 2] + r[2];
        PoseMath.quatMul(pqx, pqy, pqz, pqw, blk[PoseBuffer.QX * bs + bone], blk[PoseBuffer.QY * bs + bone],
                blk[PoseBuffer.QZ * bs + bone], blk[PoseBuffer.QW * bs + bone], r, 0);
        out[oo] = px;
        out[oo + 1] = py;
        out[oo + 2] = pz;
        out[oo + 3] = r[0];
        out[oo + 4] = r[1];
        out[oo + 5] = r[2];
        out[oo + 6] = r[3];
        out[oo + 7] = parent[po + 7] * blk[PoseBuffer.SX * bs + bone];
        out[oo + 8] = parent[po + 8] * blk[PoseBuffer.SY * bs + bone];
        out[oo + 9] = parent[po + 9] * blk[PoseBuffer.SZ * bs + bone];
    }

    private static void axisAngle(float x, float y, float z, float angle, float[] out, int o) {
        float l = len(x, y, z);
        float h = angle * 0.5f;
        float sn = (float) Math.sin(h) / (l < EPS ? 1f : l);
        out[o] = x * sn;
        out[o + 1] = y * sn;
        out[o + 2] = z * sn;
        out[o + 3] = (float) Math.cos(h);
    }

    private static float len(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    private static float acos(float v) {
        return (float) Math.acos(Math.max(-1f, Math.min(1f, v)));
    }

    private void checkCharacter(int character) {
        if (character < 0 || character >= characterCount) {
            throw new IndexOutOfBoundsException("Unbekannter Charakter " + character);
        }
    }

    /** Pool-Eintrag: Zwischenposen und Rechenpuffer eines laufenden Jobs. */
    private static final class Scratch {
        final PoseBuffer poses;
        final float[] global = new float[10];
        final float[] a = new float[10];
        final float[] b = new float[10];
        final float[] e = new float[10];
        final float[] tmp = new float[4];
        final float[] q0 = new float[4];
        final float[] q1 = new float[4];
        final float[] q2 = new float[4];
        final float[] q3 = new float[4];
        final int[] cacheStamp;
        int stamp;
        long evaluated;
        long cacheHits;
        private float[] block = new float[0];

        Scratch(PoseBuffer poses, int nodes) {
            this.poses = poses;
            this.cacheStamp = new int[nodes];
        }

        float[] block(int floats) {
            if (block.length < floats) {
                block = new float[floats];
            }
            return block;
        }
    }
}
