package de.swfdtf.audio;

/**
 * SPI für das Audio-Ausgabegerät des {@link AudioRenderThread} ({@code #2022}).
 *
 * <p>Ein OpenAL-/Gerätebackend implementiert diese Schnittstelle (z. B. über gestreamte
 * Puffer-Queues); {@link VirtualAudioSink} ist die headless Referenz-Implementierung.
 * {@link #write(float[], int)} wird auf dem Render-Thread aufgerufen und darf nicht allokieren.</p>
 */
public interface AudioOutputSink {

    /**
     * Übergibt einen fertig gerenderten Mono-Block.
     *
     * @param block  Blockdaten (nach der Rückkehr wiederverwendet)
     * @param frames Anzahl gültiger Frames
     */
    void write(float[] block, int frames);
}
