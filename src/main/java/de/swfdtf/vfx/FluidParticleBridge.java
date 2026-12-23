package de.swfdtf.vfx;

import java.util.Objects;

/**
 * Lässt Partikel mit dem Geschwindigkeitsfeld eines {@link FluidSim2D} mitgleiten ({@code #1546}).
 *
 * <p>Die Geschwindigkeit wird an der Partikelposition bilinear abgetastet ({@link FluidSim2D#velocity}) und per
 * Euler-Schritt integriert. Positionen liegen interleaviert als {@code x0, y0, x1, y1 …} in Zellen. Dies ist die
 * CPU-Referenz der Kopplung; die Abtastung im GPU-Partikel-Shader ist nicht Teil dieser Klasse.</p>
 */
public final class FluidParticleBridge {

    private final FluidSim2D fluid;
    private final float[] velocity = new float[2];

    /**
     * Erstellt die Kopplung an ein Fluid.
     *
     * @param fluid Quelle der Geschwindigkeiten
     * @throws NullPointerException bei {@code fluid == null}
     */
    public FluidParticleBridge(FluidSim2D fluid) {
        this.fluid = Objects.requireNonNull(fluid, "fluid");
    }

    /**
     * Integriert alle Partikel um einen Zeitschritt.
     *
     * @param positions interleavierte Positionen in Zellen, wird in place aktualisiert
     * @param dt Sekunden ({@code > 0})
     * @throws IllegalArgumentException bei ungerader Länge oder {@code dt <= 0}
     */
    public void advect(float[] positions, float dt) {
        if (positions.length % 2 != 0 || !(dt > 0f)) {
            throw new IllegalArgumentException("Positionen müssen Paare sein und dt > 0");
        }
        for (int i = 0; i < positions.length; i += 2) {
            fluid.velocity(positions[i], positions[i + 1], velocity);
            positions[i] += velocity[0] * dt;
            positions[i + 1] += velocity[1] * dt;
        }
    }
}
