package de.swfdtf.vfx;

/**
 * Simulationsziel eines Emitters ({@code #4825}, {@code #4826}).
 */
public enum VfxSimTarget {
    /** Simulation auf der CPU in {@link VfxWorld}. */
    CPU,
    /** Simulation über ein {@link GpuParticleBackend}. */
    GPU
}
