package de.swfdtf.vfx;

/**
 * Schnittstelle zur GPU-Partikelsimulation für {@link VfxWorld} ({@code #4826}).
 *
 * <p>{@link VfxWorld} reserviert je GPU-Instanz einen Slot, übergibt je Frame die erlaubte Partikelobergrenze
 * (Budget-Zuteilung) und die Anzahl neu zu erzeugender Partikel und reicht alle Dispatches am Frame-Ende mit
 * {@link #submitFrame()} ein. Eine echte Implementierung würde Compute-Shader auf einem Render-Backend aufzeichnen;
 * {@link HeadlessGpuParticleBackend} ist die headless Referenz.</p>
 */
public interface GpuParticleBackend {

    /**
     * Reserviert Speicher für einen Instanz-Slot.
     *
     * @param slot Slot
     * @param capacity maximale Partikel
     */
    void allocate(int slot, int capacity);

    /**
     * Zeichnet die Simulation eines Slots für einen Frame auf.
     *
     * @param slot Slot
     * @param spawnCount neu zu erzeugende Partikel
     * @param maxAlive zugeteilte Obergrenze (überzählige Partikel werden verworfen)
     * @param dt Zeitschritt in Sekunden
     * @param meanLifetime mittlere Lebensdauer in Sekunden
     */
    void dispatch(int slot, int spawnCount, int maxAlive, float dt, float meanLifetime);

    /**
     * Liefert die Partikelanzahl eines Slots nach dem letzten Dispatch.
     *
     * @param slot Slot
     * @return lebende Partikel
     */
    int aliveCount(int slot);

    /**
     * Gibt einen Slot frei.
     *
     * @param slot Slot
     */
    void release(int slot);

    /** Reicht alle Dispatches des Frames ein. */
    void submitFrame();
}
