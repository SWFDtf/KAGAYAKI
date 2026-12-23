package de.swfdtf.graphics;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Morph-Target-Controller für 2D-Gesichtsmeshes ({@code #1485}): Basis-Vertices plus dünn besetzte Posen, die
 * gewichtet additiv überlagert werden. Vertices ohne aktive Pose bleiben bitgleich zur Basis.
 */
public final class FaceMorphMesh2D {

    private static final class Target {
        private int[] vertices;
        private float[] deltas;
        private float weight;
    }

    private final float[] base;
    private final Map<String, Target> targets = new LinkedHashMap<>();

    /**
     * Erzeugt das Mesh.
     *
     * @param baseXy verschachtelte Basispositionen {@code x0, y0, x1, y1, ...}
     * @throws IllegalArgumentException bei ungerader Länge
     */
    public FaceMorphMesh2D(float[] baseXy) {
        if (baseXy.length % 2 != 0) {
            throw new IllegalArgumentException("baseXy braucht eine gerade Länge");
        }
        this.base = baseXy.clone();
    }

    /**
     * Fügt eine Pose hinzu oder ersetzt sie.
     *
     * @param name     Name der Pose, z. B. {@code "smile"}
     * @param vertices Indizes der Vertex-Gruppe
     * @param deltaXy  Verschiebungen {@code dx, dy} je Index
     * @throws IllegalArgumentException bei unpassenden Längen oder Indizes
     */
    public void addTarget(String name, int[] vertices, float[] deltaXy) {
        if (deltaXy.length != vertices.length * 2) {
            throw new IllegalArgumentException("je Vertex zwei Delta-Werte erwartet");
        }
        for (int v : vertices) {
            if (v < 0 || v >= base.length / 2) {
                throw new IllegalArgumentException("Vertex-Index außerhalb: " + v);
            }
        }
        Target t = new Target();
        t.vertices = vertices.clone();
        t.deltas = deltaXy.clone();
        targets.put(name, t);
    }

    /**
     * Setzt das Gewicht einer Pose.
     *
     * @param name   Pose
     * @param weight Gewicht, wird auf {@code [0, 1]} begrenzt
     * @throws IllegalArgumentException bei unbekannter Pose
     */
    public void setWeight(String name, float weight) {
        Target t = targets.get(name);
        if (t == null) {
            throw new IllegalArgumentException("unbekannte Pose: " + name);
        }
        t.weight = Math.max(0f, Math.min(1f, weight));
    }

    /**
     * Berechnet die überlagerte Pose.
     *
     * @return neue Vertex-Positionen
     */
    public float[] evaluate() {
        float[] out = base.clone();
        for (Target t : targets.values()) {
            if (t.weight == 0f) {
                continue;
            }
            for (int i = 0; i < t.vertices.length; i++) {
                out[2 * t.vertices[i]] += t.weight * t.deltas[2 * i];
                out[2 * t.vertices[i] + 1] += t.weight * t.deltas[2 * i + 1];
            }
        }
        return out;
    }
}
