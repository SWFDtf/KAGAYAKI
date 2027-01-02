package de.swfdtf.vfx;

import java.util.Objects;

/**
 * Steuert den Morph-Übergang von Partikeln zu Oberflächenpunkten eines Ziel-Meshes ({@code #4948}).
 *
 * <p>Ordnet jedem Partikel deterministisch einen Zielpunkt auf der Oberfläche zu und interpoliert die Positionen
 * über eine stetige Smoothstep-Kurve. Nach Ablauf der Morph-Dauer befinden sich 100 % der Partikel exakt auf ihren
 * Zielpunkten.</p>
 */
public final class ParticleMorphTargets {

    private final int particleCount;
    private final float morphDurationSeconds;
    private final float[] startPositions;
    private final float[] targetPositions;
    private final float[] currentPositions;
    private double elapsedSeconds;

    /**
     * Erzeugt einen Morph-Controller für {@code startPositions} hin zu {@code surfacePoints}.
     *
     * @param startPositions Startpositionen ({@code 3 * particleCount} Floats)
     * @param surfacePoints Zielpunkte auf der Zieloberfläche ({@code 3 * surfaceCount} Floats, mind. 1 Punkt)
     * @param morphDurationSeconds Dauer des Morph-Übergangs in Sekunden (&gt; 0)
     * @throws IllegalArgumentException bei ungültigen Arraylängen oder Dauer
     */
    public ParticleMorphTargets(float[] startPositions, float[] surfacePoints, float morphDurationSeconds) {
        Objects.requireNonNull(startPositions, "startPositions");
        Objects.requireNonNull(surfacePoints, "surfacePoints");
        if (startPositions.length == 0 || startPositions.length % 3 != 0
                || surfacePoints.length == 0 || surfacePoints.length % 3 != 0
                || !(morphDurationSeconds > 0f)) {
            throw new IllegalArgumentException("Ungültige ParticleMorphTargets-Parameter");
        }
        this.particleCount = startPositions.length / 3;
        this.morphDurationSeconds = morphDurationSeconds;
        this.startPositions = startPositions.clone();
        this.currentPositions = startPositions.clone();
        this.targetPositions = new float[startPositions.length];

        int surfaceCount = surfacePoints.length / 3;
        for (int i = 0; i < particleCount; i++) {
            int s = (i % surfaceCount) * 3;
            int d = i * 3;
            this.targetPositions[d] = surfacePoints[s];
            this.targetPositions[d + 1] = surfacePoints[s + 1];
            this.targetPositions[d + 2] = surfacePoints[s + 2];
        }
    }

    /**
     * Setzt die Morph-Animation auf den Ausgangszustand zurück.
     */
    public void reset() {
        elapsedSeconds = 0.0;
        System.arraycopy(startPositions, 0, currentPositions, 0, startPositions.length);
    }

    /**
     * Schreitet die Morph-Animation um {@code dt} Sekunden fort.
     *
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     */
    public void update(float dt) {
        if (dt > 0f) {
            elapsedSeconds = Math.min(morphDurationSeconds, elapsedSeconds + dt);
        }
        float t = (float) Math.max(0.0, Math.min(1.0, elapsedSeconds / morphDurationSeconds));
        float smooth = t * t * (3f - 2f * t);
        for (int i = 0; i < currentPositions.length; i++) {
            currentPositions[i] = startPositions[i] + (targetPositions[i] - startPositions[i]) * smooth;
        }
    }

    /**
     * Berechnet den Anteil der Partikel, deren Abstand zum Zielpunkt höchstens {@code tolerance} beträgt.
     *
     * @param tolerance maximaler Abstand in Metern (&ge; 0)
     * @return Anteil in {@code [0, 1]}
     */
    public float onSurfaceFraction(float tolerance) {
        float tolSq = tolerance * tolerance;
        int hits = 0;
        for (int i = 0; i < particleCount; i++) {
            int o = i * 3;
            float dx = currentPositions[o] - targetPositions[o];
            float dy = currentPositions[o + 1] - targetPositions[o + 1];
            float dz = currentPositions[o + 2] - targetPositions[o + 2];
            if (dx * dx + dy * dy + dz * dz <= tolSq) {
                hits++;
            }
        }
        return (float) hits / particleCount;
    }

    /**
     * Liefert eine Kopie der aktuellen Partikelpositionen ({@code 3 * particleCount} Floats).
     *
     * @return Positionen
     */
    public float[] positions() {
        return currentPositions.clone();
    }

    /**
     * Liefert die Anzahl der Partikel.
     *
     * @return Partikelanzahl
     */
    public int particleCount() {
        return particleCount;
    }

    /**
     * Liefert {@code true}, sobald die Morph-Dauer vollständig abgeschlossen ist.
     *
     * @return {@code true} bei Abschluss
     */
    public boolean isComplete() {
        return elapsedSeconds >= morphDurationSeconds;
    }
}
