package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Soft-Body-Nachschwingen einzelner Vertex-Gruppen mit Flächenerhaltung ({@code #1528}). Jede Gruppe hat eine
 * Y-Skalierung als gedämpfte Feder um die Ruhelage 1; die X-Skalierung ist stets {@code 1 / sy}, sodass die Fläche
 * um den Anker erhalten bleibt.
 */
public final class JiggleMeshDeformer {

    private static final double MIN_SCALE = 0.2;
    private static final double MAX_STEP = 1.0 / 240.0;

    private static final class Group {
        private final int[] indices;
        private final float anchorX;
        private final float anchorY;
        private double scaleY = 1;
        private double velocity;

        Group(int[] indices, float anchorX, float anchorY) {
            this.indices = indices;
            this.anchorX = anchorX;
            this.anchorY = anchorY;
        }
    }

    private final float[] rest;
    private final double stiffness;
    private final double damping;
    private final List<Group> groups = new ArrayList<>();

    /**
     * Erzeugt den Deformer.
     *
     * @param restXy    Ruhe-Vertices als {@code x, y}-Paare
     * @param stiffness Federkonstante ({@code > 0})
     * @param damping   Dämpfung ({@code > 0})
     */
    public JiggleMeshDeformer(float[] restXy, double stiffness, double damping) {
        if (restXy.length % 2 != 0 || !(stiffness > 0) || !(damping > 0)) {
            throw new IllegalArgumentException("x/y-Paare, stiffness > 0 und damping > 0 verlangt");
        }
        this.rest = restXy.clone();
        this.stiffness = stiffness;
        this.damping = damping;
    }

    /**
     * Legt eine Vertex-Gruppe an.
     *
     * @param anchorX Fixpunkt x
     * @param anchorY Fixpunkt y
     * @param indices Vertex-Indizes
     * @return Gruppennummer
     */
    public int addGroup(float anchorX, float anchorY, int... indices) {
        groups.add(new Group(indices.clone(), anchorX, anchorY));
        return groups.size() - 1;
    }

    /**
     * Drückt eine Gruppe zusammen (oder streckt sie).
     *
     * @param group  Gruppennummer
     * @param factorY neue Y-Skalierung, z. B. {@code 0.5}
     */
    public void compress(int group, double factorY) {
        Group g = groups.get(group);
        g.scaleY = Math.max(MIN_SCALE, factorY);
        g.velocity = 0;
    }

    /**
     * Simuliert einen Zeitschritt.
     *
     * @param dt Sekunden
     */
    public void step(double dt) {
        int substeps = Math.max(1, (int) Math.ceil(dt / MAX_STEP));
        double h = dt / substeps;
        for (Group g : groups) {
            for (int i = 0; i < substeps; i++) {
                g.velocity += (-stiffness * (g.scaleY - 1) - damping * g.velocity) * h;
                g.scaleY = Math.max(MIN_SCALE, g.scaleY + g.velocity * h);
            }
        }
    }

    /**
     * X-Skalierung einer Gruppe.
     *
     * @param group Gruppennummer
     * @return {@code 1 / scaleY}
     */
    public double scaleX(int group) {
        return 1 / groups.get(group).scaleY;
    }

    /**
     * Y-Skalierung einer Gruppe.
     *
     * @param group Gruppennummer
     * @return Skalierung
     */
    public double scaleY(int group) {
        return groups.get(group).scaleY;
    }

    /**
     * Prüft die stabile Ruhelage.
     *
     * @return {@code true}, wenn alle Gruppen ruhen
     */
    public boolean atRest() {
        return groups.stream().allMatch(g -> Math.abs(g.scaleY - 1) < 1e-4 && Math.abs(g.velocity) < 1e-3);
    }

    /**
     * Schreibt die deformierten Vertices.
     *
     * @param out Ziel gleicher Länge wie die Ruhe-Vertices
     */
    public void vertices(float[] out) {
        System.arraycopy(rest, 0, out, 0, rest.length);
        for (Group g : groups) {
            double sx = 1 / g.scaleY;
            for (int i : g.indices) {
                out[2 * i] = (float) (g.anchorX + (rest[2 * i] - g.anchorX) * sx);
                out[2 * i + 1] = (float) (g.anchorY + (rest[2 * i + 1] - g.anchorY) * g.scaleY);
            }
        }
    }
}
