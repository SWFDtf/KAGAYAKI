package de.swfdtf.vfx;

import java.util.Objects;

/**
 * Bidirektionale Kopplung eines bewegten Rechtecks (Charakter, Requisite) an ein {@link FluidSim2D} ({@code #1612}).
 *
 * <p>Zellen, deren Mittelpunkt im Rechteck liegt, werden mit einem Anteil {@code min(1, Kopplung · dt)} auf die
 * Geschwindigkeit des Rechtecks gezogen. Die Änderung wird dem Fluid als Impuls zugefügt; der Gegenimpuls
 * verändert die Geschwindigkeit des Rechtecks mit {@code Δv = −Σ Δu / Masse}. Strömt das Wasser schneller als das
 * Rechteck, wird es also mitgerissen, und das Wasser in der Körperzone wird abgebremst. Die Klasse ist die
 * CPU-Referenz über das Gitter; die Wirbelbildung an einem Sprite im GPU-Pfad ist nicht enthalten.</p>
 */
public final class ImmersedBoundaryFluid {

    private final FluidSim2D fluid;
    private final int gridWidth;
    private final int gridHeight;
    private final float halfWidth;
    private final float halfHeight;
    private final float mass;
    private final float coupling;
    private final float[] scratch = new float[2];
    private float x;
    private float y;
    private float vx;
    private float vy;

    /**
     * Erstellt die Kopplung.
     *
     * @param fluid das gekoppelte Fluid
     * @param gridWidth Gitterbreite in Zellen (muss zur Fluidgröße passen)
     * @param gridHeight Gitterhöhe in Zellen (muss zur Fluidgröße passen)
     * @param x Mittelpunkt X des Rechtecks in Zellen
     * @param y Mittelpunkt Y des Rechtecks in Zellen
     * @param halfWidth halbe Breite in Zellen ({@code > 0})
     * @param halfHeight halbe Höhe in Zellen ({@code > 0})
     * @param mass Masse des Rechtecks ({@code > 0})
     * @param coupling Kopplungsrate je Sekunde ({@code > 0})
     * @throws NullPointerException bei {@code fluid == null}
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public ImmersedBoundaryFluid(FluidSim2D fluid, int gridWidth, int gridHeight, float x, float y,
                                 float halfWidth, float halfHeight, float mass, float coupling) {
        this.fluid = Objects.requireNonNull(fluid, "fluid");
        if (gridWidth < 1 || gridHeight < 1 || !(halfWidth > 0f) || !(halfHeight > 0f)
                || !(mass > 0f) || !(coupling > 0f)) {
            throw new IllegalArgumentException("ungültige Körper- oder Gitterwerte");
        }
        this.gridWidth = gridWidth;
        this.gridHeight = gridHeight;
        this.x = x;
        this.y = y;
        this.halfWidth = halfWidth;
        this.halfHeight = halfHeight;
        this.mass = mass;
        this.coupling = coupling;
    }

    /**
     * Rechnet einen Schritt: Kopplung in beide Richtungen, dann Fluid-Schritt, dann Bewegung des Rechtecks.
     *
     * @param dt Sekunden ({@code > 0})
     * @throws IllegalArgumentException bei {@code dt <= 0}
     */
    public void step(float dt) {
        if (!(dt > 0f)) {
            throw new IllegalArgumentException("dt muss > 0 sein");
        }
        float alpha = Math.min(1f, coupling * dt);
        float sumDu = 0f;
        float sumDv = 0f;
        for (int cy = 0; cy < gridHeight; cy++) {
            for (int cx = 0; cx < gridWidth; cx++) {
                float px = cx + 0.5f;
                float py = cy + 0.5f;
                if (Math.abs(px - x) > halfWidth || Math.abs(py - y) > halfHeight) {
                    continue;
                }
                fluid.velocity(px, py, scratch);
                float du = (vx - scratch[0]) * alpha;
                float dv = (vy - scratch[1]) * alpha;
                fluid.addVelocity(cx, cy, du, dv);
                sumDu += du;
                sumDv += dv;
            }
        }
        vx -= sumDu / mass;
        vy -= sumDv / mass;
        fluid.step(dt);
        x += vx * dt;
        y += vy * dt;
    }

    /**
     * Mittelpunkt des Rechtecks in X.
     *
     * @return X in Zellen
     */
    public float x() {
        return x;
    }

    /**
     * Mittelpunkt des Rechtecks in Y.
     *
     * @return Y in Zellen
     */
    public float y() {
        return y;
    }

    /**
     * Geschwindigkeit des Rechtecks in X.
     *
     * @return Zellen je Sekunde
     */
    public float vx() {
        return vx;
    }

    /**
     * Geschwindigkeit des Rechtecks in Y.
     *
     * @return Zellen je Sekunde
     */
    public float vy() {
        return vy;
    }
}
