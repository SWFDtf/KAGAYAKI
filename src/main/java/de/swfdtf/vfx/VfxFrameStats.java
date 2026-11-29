package de.swfdtf.vfx;

/**
 * Kennzahlen des letzten {@link VfxWorld#update(float)} ({@code #4826}).
 *
 * @param frame Frame-Nummer (ab 1)
 * @param updateNanos Wanduhrzeit des Updates in Nanosekunden
 * @param activeInstances aktive Effekt-Instanzen
 * @param throttledInstances Instanzen, deren Bedarf nicht voll zugeteilt wurde
 * @param cpuParticles lebende CPU-Partikel
 * @param gpuParticles lebende GPU-Partikel
 * @param grantedParticles zugeteilte Partikel insgesamt (≤ Budget)
 * @param cpuParticleBudget aktuelles (adaptives) CPU-Partikelbudget
 */
public record VfxFrameStats(long frame, long updateNanos, int activeInstances, int throttledInstances,
                            int cpuParticles, int gpuParticles, long grantedParticles, int cpuParticleBudget) {

    /**
     * Liefert alle lebenden Partikel.
     *
     * @return CPU + GPU
     */
    public int totalParticles() {
        return cpuParticles + gpuParticles;
    }
}
