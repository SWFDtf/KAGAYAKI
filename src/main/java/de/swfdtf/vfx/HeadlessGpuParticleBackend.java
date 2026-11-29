package de.swfdtf.vfx;

import java.util.Arrays;

/**
 * Headless Referenz des {@link GpuParticleBackend} ({@code #4826}).
 *
 * <p>Simuliert keine Einzelpartikel, sondern führt je Slot die Partikelanzahl analytisch fort (exponentieller
 * Zerfall mit der mittleren Lebensdauer, plus Spawns, geklemmt auf die Zuteilung; ohne Spawns länger als die
 * doppelte mittlere Lebensdauer gilt der Slot als leer) und zählt Dispatches und eingereichte Frames.
 * Allokationsfrei nach dem Wachsen der Slot-Tabellen.</p>
 */
public final class HeadlessGpuParticleBackend implements GpuParticleBackend {

    private float[] alive = new float[64];
    private int[] capacity = new int[64];
    private float[] sinceSpawn = new float[64];
    private long dispatches;
    private long frames;

    /** Erstellt das Backend. */
    public HeadlessGpuParticleBackend() {
    }

    @Override
    public void allocate(int slot, int cap) {
        if (slot >= alive.length) {
            int n = Math.max(slot + 1, alive.length * 2);
            alive = Arrays.copyOf(alive, n);
            capacity = Arrays.copyOf(capacity, n);
            sinceSpawn = Arrays.copyOf(sinceSpawn, n);
        }
        alive[slot] = 0f;
        sinceSpawn[slot] = 0f;
        capacity[slot] = cap;
    }

    @Override
    public void dispatch(int slot, int spawnCount, int maxAlive, float dt, float meanLifetime) {
        float decay = meanLifetime > 0f ? (float) Math.exp(-dt / meanLifetime) : 0f;
        float next = alive[slot] * decay + spawnCount;
        sinceSpawn[slot] = spawnCount > 0 ? 0f : sinceSpawn[slot] + dt;
        if (sinceSpawn[slot] > 2f * meanLifetime) {
            next = 0f;
        }
        alive[slot] = Math.min(next, Math.min(maxAlive, capacity[slot]));
        dispatches++;
    }

    @Override
    public int aliveCount(int slot) {
        return (int) alive[slot];
    }

    @Override
    public void release(int slot) {
        alive[slot] = 0f;
        capacity[slot] = 0;
    }

    @Override
    public void submitFrame() {
        frames++;
    }

    /**
     * Liefert die Anzahl aufgezeichneter Dispatches.
     *
     * @return Dispatches
     */
    public long dispatchCount() {
        return dispatches;
    }

    /**
     * Liefert die Anzahl eingereichter Frames.
     *
     * @return Frames
     */
    public long submittedFrames() {
        return frames;
    }
}
