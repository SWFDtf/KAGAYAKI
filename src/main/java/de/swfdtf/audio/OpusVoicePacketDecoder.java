package de.swfdtf.audio;

import io.github.jaredmdobson.concentus.OpusDecoder;
import io.github.jaredmdobson.concentus.OpusException;

import java.util.Set;

/**
 * Opus-Bitstrom-Decoder hinter dem {@link VoicePacketDecoder}-SPI ({@code #2047}), auf Basis von Concentus (reine
 * Java-Portierung von libopus 1.1, BSD-3-artige Lizenz).
 *
 * <p>Ein Aufruf entspricht {@code opus_decode}: {@link #decode(byte[], int, float[])} dekodiert ein Paket,
 * {@link #decodeFec(byte[], int, float[])} rekonstruiert den <em>vorherigen</em>, verlorenen Rahmen aus den
 * In-Band-FEC-Daten (LBRR) des Folgepakets und {@link #conceal(float[])} erzeugt per Opus-PLC einen Ersatzrahmen
 * ohne Paket. Die Rahmengröße muss der Paketdauer entsprechen (2,5 / 5 / 10 / 20 / 40 / 60 ms); der Decoder ist
 * mono. Nicht thread-sicher; der Zustand folgt dem Strom, daher pro Sender eine Instanz.</p>
 */
public final class OpusVoicePacketDecoder implements VoicePacketDecoder {

    private static final Set<Integer> RATES = Set.of(8000, 12000, 16000, 24000, 48000);
    private static final float SCALE = 1.0f / 32768.0f;

    private final OpusDecoder decoder;
    private final int sampleRate;
    private final int frameSamples;
    private final short[] pcm;

    /**
     * Erzeugt einen Mono-Decoder.
     *
     * @param sampleRate   Ausgaberate: 8000, 12000, 16000, 24000 oder 48000 Hz
     * @param frameSamples Samples je Paket (Paketdauer × Rate, z. B. 320 bei 20 ms und 16 kHz)
     * @throws IllegalArgumentException bei nicht unterstützter Rate oder Rahmengröße
     */
    public OpusVoicePacketDecoder(int sampleRate, int frameSamples) {
        if (!RATES.contains(sampleRate)) {
            throw new IllegalArgumentException("sampleRate must be 8000, 12000, 16000, 24000 or 48000");
        }
        int tenthMs = frameSamples * 10_000 / sampleRate;
        boolean valid = frameSamples * 10_000 % sampleRate == 0
                && (tenthMs == 25 || tenthMs == 50 || tenthMs == 100 || tenthMs == 200 || tenthMs == 400
                || tenthMs == 600);
        if (!valid) {
            throw new IllegalArgumentException("frameSamples must correspond to 2.5/5/10/20/40/60 ms");
        }
        try {
            this.decoder = new OpusDecoder(sampleRate, 1);
        } catch (OpusException e) {
            throw new IllegalArgumentException("Opus-Decoder nicht erzeugbar: " + e.getMessage(), e);
        }
        this.sampleRate = sampleRate;
        this.frameSamples = frameSamples;
        this.pcm = new short[frameSamples];
    }

    @Override
    public int sampleRate() {
        return sampleRate;
    }

    @Override
    public int frameSamples() {
        return frameSamples;
    }

    @Override
    public boolean supportsFec() {
        return true;
    }

    @Override
    public void decode(byte[] packet, int length, float[] out) {
        run(packet, length, false, out);
    }

    @Override
    public void decodeFec(byte[] nextPacket, int length, float[] out) {
        run(nextPacket, length, true, out);
    }

    @Override
    public void conceal(float[] out) {
        run(null, 0, false, out);
    }

    private void run(byte[] packet, int length, boolean fec, float[] out) {
        if (out.length != frameSamples) {
            throw new IllegalArgumentException("frame length must be " + frameSamples);
        }
        try {
            int n = decoder.decode(packet, 0, length, pcm, 0, frameSamples, fec);
            for (int i = 0; i < n; i++) {
                out[i] = pcm[i] * SCALE;
            }
            for (int i = n; i < frameSamples; i++) {
                out[i] = 0.0f;
            }
        } catch (OpusException e) {
            // Defektes Paket: wie Paketverlust behandeln (Opus-PLC), statt den Voice-Strom abzubrechen.
            if (packet != null) {
                run(null, 0, false, out);
            } else {
                java.util.Arrays.fill(out, 0.0f);
            }
        }
    }
}
