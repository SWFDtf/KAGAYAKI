package de.swfdtf.graphics;

/**
 * Instanziertes Crowd-Animations-Zustandsmodell mit zeitlichen Offsets und Hash-basierter Variantenwahl
 * ({@code #4926}).
 *
 * <p>Vermeidet synchrone Bewegungen benachbarter Statisten, indem jede Figur deterministisch per SplitMix64-Hash
 * eine Animationsvariante, eine Phasenverschiebung (mit expliziter Nachbarschafts-Entzerrung im Gitter) und eine
 * leichte Temposkalierung erhält.</p>
 */
public final class CrowdAnimInstancer {

    /**
     * Abgetasteter Animationszustand einer Crowd-Instanz.
     *
     * @param variantIndex gewählte Varianten-ID in {@code [0, variantCount)}
     * @param localTime lokale Clip-Zeit in {@code [0, clipDuration)}
     * @param normalizedPhase normierte Phase in {@code [0, 1)}
     * @param speedScale Wiedergabegeschwindigkeitsfaktor
     */
    public record InstanceState(int variantIndex, float localTime, float normalizedPhase, float speedScale) {
    }

    private static final float MIN_PHASE_GAP = 0.08f;

    private final int instanceCount;
    private final int variantCount;
    private final float clipDuration;
    private final int[] variants;
    private final float[] phaseOffsets;
    private final float[] speedScales;

    /**
     * Erzeugt ein Crowd-Setup für ein 2D-Gitter aus {@code columns * rows} Figuren.
     *
     * @param columns Spaltenanzahl (&ge; 1)
     * @param rows Zeilenanzahl (&ge; 1)
     * @param variantCount Anzahl Animationsvarianten (&ge; 1)
     * @param clipDuration Länge eines Zyklus in Sekunden (&gt; 0)
     * @param seed deterministischer Seed
     */
    public CrowdAnimInstancer(int columns, int rows, int variantCount, float clipDuration, long seed) {
        if (columns < 1 || rows < 1 || variantCount < 1 || !(clipDuration > 0f)) {
            throw new IllegalArgumentException("Ungültige CrowdAnimInstancer-Parameter");
        }
        this.instanceCount = columns * rows;
        this.variantCount = variantCount;
        this.clipDuration = clipDuration;
        this.variants = new int[instanceCount];
        this.phaseOffsets = new float[instanceCount];
        this.speedScales = new float[instanceCount];

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                int idx = row * columns + col;
                long h = mix64(seed + idx * 0x9E3779B97F4A7C15L);
                int variant = (int) Math.floorMod(h, variantCount);
                if (variantCount >= 3) {
                    int left = col > 0 ? variants[idx - 1] : -1;
                    int up = row > 0 ? variants[idx - columns] : -1;
                    while (variant == left || variant == up) {
                        variant = (variant + 1) % variantCount;
                    }
                } else if (variantCount == 2 && col > 0 && variant == variants[idx - 1]) {
                    variant = (variant + 1) % 2;
                }
                variants[idx] = variant;
                float phase = unitFloat(mix64(h ^ 0xBF58476D1CE4E5B9L));
                // Entzerre Phase gegenüber bereits belegten linken/oberen Nachbarn
                if (col > 0) {
                    phase = separatePhase(phase, phaseOffsets[idx - 1]);
                }
                if (row > 0) {
                    phase = separatePhase(phase, phaseOffsets[idx - columns]);
                }
                if (col > 0 && row > 0 && phaseDistance(phase, phaseOffsets[idx - 1]) < MIN_PHASE_GAP) {
                    phase = wrap01(phaseOffsets[idx - 1] + 0.37f);
                }
                phaseOffsets[idx] = phase;
                speedScales[idx] = 0.92f + 0.16f * unitFloat(mix64(h ^ 0x94D049BB133111EBL));
            }
        }
    }

    /**
     * Berechnet den Animationszustand einer Figur zum Zeitpunkt {@code globalTimeSeconds}.
     *
     * @param index Instanzindex in {@code [0, instanceCount())}
     * @param globalTimeSeconds globale Zeit in Sekunden
     * @return Instanzzustand
     */
    public InstanceState sample(int index, float globalTimeSeconds) {
        float phase = wrap01(phaseOffsets[index] + (globalTimeSeconds * speedScales[index]) / clipDuration);
        return new InstanceState(variants[index], phase * clipDuration, phase, speedScales[index]);
    }

    /**
     * Berechnet den kürzesten zyklischen Phasenabstand in {@code [0, 0.5]}.
     *
     * @param a Phase A in {@code [0, 1)}
     * @param b Phase B in {@code [0, 1)}
     * @return Abstand
     */
    public static float phaseDistance(float a, float b) {
        float d = Math.abs(wrap01(a) - wrap01(b));
        return Math.min(d, 1f - d);
    }

    /**
     * Liefert die Anzahl der Instanzen.
     *
     * @return Instanzanzahl
     */
    public int instanceCount() {
        return instanceCount;
    }

    /**
     * Liefert die Anzahl der Varianten.
     *
     * @return Variantenanzahl
     */
    public int variantCount() {
        return variantCount;
    }

    /**
     * Liefert die Zyklusdauer in Sekunden.
     *
     * @return Sekunden
     */
    public float clipDuration() {
        return clipDuration;
    }

    private static float separatePhase(float candidate, float neighbor) {
        if (phaseDistance(candidate, neighbor) >= MIN_PHASE_GAP) {
            return candidate;
        }
        return wrap01(neighbor + 0.31f);
    }

    private static float wrap01(float v) {
        float r = v % 1f;
        return r < 0f ? r + 1f : r;
    }

    private static float unitFloat(long h) {
        return ((h >>> 40) & 0xFFFFFFL) / (float) (1 << 24);
    }

    private static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
