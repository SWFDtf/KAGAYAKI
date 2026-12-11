package de.swfdtf.vfx;

/**
 * GPU-Gerät hinter {@link GpuEmitterExecutor} und {@link GpuParticleSimulator} ({@code #1441}, {@code #4842}).
 * {@code vfx} ist GL-frei; die OpenGL-Fassung ist {@code de.swfdtf.graphics.GlParticleDevice}.
 */
public interface ParticleDevice extends AutoCloseable {

    /**
     * Übersetzt den Update-Shader und legt die Partikelpuffer an (alle Plätze tot).
     *
     * @param updateShader Quelltext aus {@link GpuEmitterExecutor#updateShader(EmitterAsset)}
     * @param capacity Partikelplätze
     */
    void create(String updateShader, int capacity);

    /**
     * Simuliert einen Schritt.
     *
     * @param dt Sekunden
     * @param spawnStart erster Platz des Spawn-Fensters
     * @param spawnCount Länge des Spawn-Fensters
     * @param seed Zufalls-Seed des Schritts
     */
    void dispatch(float dt, int spawnStart, int spawnCount, int seed);

    /** Zeichnet alle lebenden Partikel. */
    void draw();

    /**
     * Liest {@code xyz + Alter} je Platz zurück (Diagnose und Tests; blockiert).
     *
     * @param out Ziel mit {@code 4 · capacity} Werten
     */
    void readPositionAge(float[] out);

    @Override
    void close();
}
