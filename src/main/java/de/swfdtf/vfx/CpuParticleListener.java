package de.swfdtf.vfx;

/** Empfänger der Gameplay-Ereignisse eines {@link CpuEmitterExecutor} ({@code #4843}). */
@FunctionalInterface
public interface CpuParticleListener {

    /** Art des Ereignisses. */
    enum Kind {
        /** Aufprall auf eine Kollisionsebene. */
        COLLISION,
        /** Ende der Lebensdauer. */
        DEATH
    }

    /**
     * Meldet ein Ereignis; wird nach der Simulation eines Schritts auf dem aufrufenden Thread ausgeführt.
     *
     * @param kind Art
     * @param particleId stabile Kennung des Partikels
     * @param x Position X
     * @param y Position Y
     * @param z Position Z
     * @param impactSpeed Aufprallgeschwindigkeit entlang der Normalen ({@code 0} bei {@code DEATH})
     */
    void onParticle(Kind kind, int particleId, float x, float y, float z, float impactSpeed);
}
