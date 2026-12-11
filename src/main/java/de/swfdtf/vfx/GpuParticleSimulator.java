package de.swfdtf.vfx;

import java.util.Objects;

/**
 * GPU-Partikelsystem mit Ping-Pong-Simulation und indirektem Draw ({@code #1441}), als OpenGL-4.1-Ersatzweg.
 *
 * <p>Die Simulation übernimmt {@link GpuEmitterExecutor} (Transform-Feedback statt SSBO/Compute), gezeichnet wird
 * vom {@link ParticleDevice} (OpenGL: {@code glDrawArraysIndirect}). <strong>Nicht umgesetzt:</strong>
 * SSBO/Compute, Bitonic-Sort (die Partikel werden unsortiert gezeichnet, passend für additives Blending) und
 * Vulkan. {@link #step(float)} und {@link #draw()} allokieren nichts auf dem Java-Heap.</p>
 */
public final class GpuParticleSimulator implements AutoCloseable {

    /** Standard-Partikelzahl. */
    public static final int DEFAULT_CAPACITY = 500_000;

    private final GpuEmitterExecutor executor;
    private final ParticleDevice device;

    /**
     * Erstellt das System.
     *
     * @param asset Emitter; Positionen werden direkt als Clip-Koordinaten gezeichnet
     * @param capacity Partikelplätze
     * @param device GPU-Gerät (wird mit dem System geschlossen)
     */
    public GpuParticleSimulator(EmitterAsset asset, int capacity, ParticleDevice device) {
        this.device = Objects.requireNonNull(device, "device");
        executor = new GpuEmitterExecutor(asset, capacity, device);
    }

    /**
     * Simuliert einen Schritt.
     *
     * @param dt Sekunden
     */
    public void step(float dt) {
        executor.update(dt);
    }

    /** Zeichnet alle lebenden Partikel als Punkte. */
    public void draw() {
        device.draw();
    }

    @Override
    public void close() {
        executor.close();
    }
}
