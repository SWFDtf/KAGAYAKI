package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Animations-LOD für Menschenmengen ({@code #4851}): Je nach Kameraabstand wird ein Charakter nur alle
 * {@code updateInterval} Frames ausgewertet, ferne Stufen lassen zudem Blattknochen weg. In den Zwischenframes wird
 * die Skinning-Palette linear vom letzten ausgegebenen Stand zur vorausberechneten nächsten Schlüsselpose
 * interpoliert; die Schlüsselpose wird so exakt im richtigen Frame erreicht. Die Auswertungen sind über die
 * Charaktere versetzt, damit die Last je Frame gleichmäßig bleibt. Stufen mit Intervall 1 (Nahbereich) sind
 * identisch zur vollen Auswertung. Nicht threadsicher.
 */
public final class AnimUpdateLod {

    /**
     * Eine LOD-Stufe.
     *
     * @param maxDistance       größter Kameraabstand, für den die Stufe gilt
     * @param updateInterval    Auswertung nur alle so viele Frames (mindestens 1)
     * @param droppedLeafLevels Anzahl wegfallender Knochenebenen von den Blättern aus (0 = alle Knochen)
     */
    public record Tier(float maxDistance, int updateInterval, int droppedLeafLevels) {
        /**
         * Prüft die Werte.
         */
        public Tier {
            if (!(maxDistance > 0f) || updateInterval < 1 || droppedLeafLevels < 0) {
                throw new IllegalArgumentException("Ungültige LOD-Stufe");
            }
        }
    }

    private final SkeletonAsset skeleton;
    private final Tier[] tiers;
    private final int bones;
    private final int stride;
    private final int[] parents;
    private final float[] inverseBind;
    private final boolean[][] kept;
    private final List<PoseSource> sources = new ArrayList<>();
    private final float[] positions;
    private final float[] time;
    private final int[] tier;
    private final int[] segment;
    private final int[] step;
    private final float[] from;
    private final float[] to;
    private final float[] palettes;
    private final PoseBuffer scratch;
    private final float[] block;
    private final float[] model;
    private final float[] local = new float[16];
    private int evaluations;

    /**
     * Legt das System an.
     *
     * @param skeleton gemeinsames Skelett aller Charaktere
     * @param capacity maximale Charakteranzahl
     * @param tiers    Stufen mit aufsteigendem {@code maxDistance}; die letzte gilt auch für alles Fernere
     * @throws IllegalArgumentException bei leeren oder unsortierten Stufen
     */
    public AnimUpdateLod(SkeletonAsset skeleton, int capacity, List<Tier> tiers) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        this.tiers = tiers.toArray(new Tier[0]);
        if (capacity < 1 || this.tiers.length == 0) {
            throw new IllegalArgumentException("capacity und tiers dürfen nicht leer sein");
        }
        for (int i = 1; i < this.tiers.length; i++) {
            if (this.tiers[i].maxDistance() <= this.tiers[i - 1].maxDistance()) {
                throw new IllegalArgumentException("Stufen müssen nach Abstand aufsteigen");
            }
        }
        bones = skeleton.boneCount();
        stride = bones * 16;
        parents = new int[bones];
        int[] height = new int[bones];
        for (int b = bones - 1; b >= 0; b--) {
            parents[b] = skeleton.parent(b);
            if (parents[b] >= 0) {
                height[parents[b]] = Math.max(height[parents[b]], height[b] + 1);
            }
        }
        inverseBind = skeleton.inverseBindMatrices();
        kept = new boolean[this.tiers.length][bones];
        for (int t = 0; t < this.tiers.length; t++) {
            for (int b = 0; b < bones; b++) {
                kept[t][b] = parents[b] < 0 || height[b] >= this.tiers[t].droppedLeafLevels();
            }
        }
        positions = new float[capacity * 3];
        time = new float[capacity];
        tier = new int[capacity];
        segment = new int[capacity];
        step = new int[capacity];
        from = new float[capacity * stride];
        to = new float[capacity * stride];
        palettes = new float[capacity * stride];
        scratch = new PoseBuffer(skeleton, 1);
        block = new float[scratch.poseStride()];
        model = new float[stride];
    }

    /**
     * Fügt einen Charakter hinzu; seine Animation läuft in Schleife.
     *
     * @param source    Animation (gleiche Knochenanzahl wie das Skelett)
     * @param startTime Startzeit in Sekunden
     * @return Charakter-Index
     */
    public int add(PoseSource source, float startTime) {
        if (source.boneCount() != bones) {
            throw new IllegalArgumentException("Knochenanzahl der Animation passt nicht zum Skelett");
        }
        int id = sources.size();
        if (id == time.length) {
            throw new IllegalStateException("Kapazität erschöpft");
        }
        sources.add(source);
        time[id] = startTime;
        tier[id] = -1;
        return id;
    }

    /**
     * Setzt die Weltposition eines Charakters.
     *
     * @param id Charakter-Index
     * @param x  X
     * @param y  Y
     * @param z  Z
     */
    public void setPosition(int id, float x, float y, float z) {
        positions[id * 3] = x;
        positions[id * 3 + 1] = y;
        positions[id * 3 + 2] = z;
    }

    /**
     * Rechnet einen Frame für alle Charaktere.
     *
     * @param dt      Frame-Dauer in Sekunden
     * @param cameraX Kamera X
     * @param cameraY Kamera Y
     * @param cameraZ Kamera Z
     */
    public void update(float dt, float cameraX, float cameraY, float cameraZ) {
        evaluations = 0;
        for (int id = 0, n = sources.size(); id < n; id++) {
            float duration = sources.get(id).duration();
            float now = duration > 0f ? (time[id] + dt) % duration : 0f;
            time[id] = now;
            int t = tierFor(positions[id * 3] - cameraX, positions[id * 3 + 1] - cameraY,
                    positions[id * 3 + 2] - cameraZ);
            int previous = tier[id];
            tier[id] = t;
            int interval = tiers[t].updateInterval();
            int base = id * stride;
            if (previous < 0 || interval == 1) {
                evaluate(id, now, t, palettes, base);
                segment[id] = 0;
                step[id] = 0;
                continue;
            }
            if (previous != t || step[id] >= segment[id]) {
                // erstes Segment nach einem Stufenwechsel versetzt kürzen, damit die Auswertungen verteilt bleiben
                int length = previous != t || segment[id] == 0 ? 1 + id % interval : interval;
                System.arraycopy(palettes, base, from, base, stride);
                float ahead = now + (length - 1) * dt;
                evaluate(id, duration > 0f ? ahead % duration : 0f, t, to, base);
                segment[id] = length;
                step[id] = 0;
            }
            step[id]++;
            if (step[id] >= segment[id]) {
                System.arraycopy(to, base, palettes, base, stride);
            } else {
                float w = (float) step[id] / segment[id];
                for (int i = base; i < base + stride; i++) {
                    palettes[i] = from[i] + (to[i] - from[i]) * w;
                }
            }
        }
    }

    private int tierFor(float dx, float dy, float dz) {
        float d2 = dx * dx + dy * dy + dz * dz;
        int t = 0;
        while (t < tiers.length - 1 && d2 > tiers[t].maxDistance() * tiers[t].maxDistance()) {
            t++;
        }
        return t;
    }

    private void evaluate(int id, float at, int t, float[] out, int base) {
        evaluations++;
        sources.get(id).sample(at, scratch, 0);
        scratch.readBlock(0, block, 0);
        int s = scratch.boneStride();
        boolean[] keep = kept[t];
        for (int b = 0; b < bones; b++) {
            int p = parents[b];
            int o = base + b * 16;
            if (!keep[b]) {
                // weggelassener Knochen folgt starr dem Elternknochen (gleiche Skinning-Matrix)
                System.arraycopy(out, base + p * 16, out, o, 16);
                continue;
            }
            float[] target = p < 0 ? model : local;
            PoseMath.composeTrs(block[b], block[s + b], block[2 * s + b], block[3 * s + b], block[4 * s + b],
                    block[5 * s + b], block[6 * s + b], block[7 * s + b], block[8 * s + b], block[9 * s + b],
                    target, p < 0 ? b * 16 : 0);
            if (p >= 0) {
                PoseMath.mul(model, p * 16, local, 0, model, b * 16);
            }
            PoseMath.mul(model, b * 16, inverseBind, b * 16, out, o);
        }
    }

    /**
     * Liefert das Skelett.
     *
     * @return Skelett
     */
    public SkeletonAsset skeleton() {
        return skeleton;
    }

    /**
     * Liefert die Skinning-Paletten aller Charaktere (16 Floats je Knochen, spaltenweise). Das Array wird nicht
     * kopiert und darf nur gelesen werden.
     *
     * @return Paletten
     */
    public float[] palettes() {
        return palettes;
    }

    /**
     * Liefert den Beginn der Palette eines Charakters in {@link #palettes()}.
     *
     * @param id Charakter-Index
     * @return Offset in Floats
     */
    public int paletteOffset(int id) {
        return id * stride;
    }

    /**
     * Liefert die Stufe eines Charakters aus dem letzten Frame.
     *
     * @param id Charakter-Index
     * @return Stufenindex oder -1 vor dem ersten Frame
     */
    public int tierOf(int id) {
        return tier[id];
    }

    /**
     * Liefert die Anzahl voller Posen-Auswertungen im letzten Frame.
     *
     * @return Auswertungen
     */
    public int lastEvaluations() {
        return evaluations;
    }
}
