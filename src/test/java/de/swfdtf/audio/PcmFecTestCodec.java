package de.swfdtf.audio;

/**
 * Test-Codec als Stand-in für Opus: Paket = 16-Bit-PCM des aktuellen Rahmens plus 12-Bit-Redundanz des vorigen
 * Rahmens (analog zur In-Band-FEC). PLC über {@link PitchLossConcealer}.
 */
final class PcmFecTestCodec implements VoicePacketDecoder {

    private final int sampleRate;
    private final int frame;
    private final boolean fec;
    private final PitchLossConcealer plc;

    PcmFecTestCodec(int sampleRate, int frame, boolean fec) {
        this.sampleRate = sampleRate;
        this.frame = frame;
        this.fec = fec;
        this.plc = new PitchLossConcealer(sampleRate);
    }

    static byte[] encode(float[] current, float[] previous) {
        byte[] out = new byte[current.length * 4];
        for (int i = 0; i < current.length; i++) {
            int a = Math.round(Math.max(-1f, Math.min(1f, current[i])) * 32767f);
            out[2 * i] = (byte) (a >> 8);
            out[2 * i + 1] = (byte) a;
            int b = Math.round(Math.max(-1f, Math.min(1f, previous[i])) * 2047f);
            int off = current.length * 2 + 2 * i;
            out[off] = (byte) (b >> 8);
            out[off + 1] = (byte) b;
        }
        return out;
    }

    @Override
    public int sampleRate() {
        return sampleRate;
    }

    @Override
    public int frameSamples() {
        return frame;
    }

    @Override
    public boolean supportsFec() {
        return fec;
    }

    @Override
    public void decode(byte[] packet, int length, float[] out) {
        for (int i = 0; i < frame; i++) {
            out[i] = ((short) (((packet[2 * i] & 0xFF) << 8) | (packet[2 * i + 1] & 0xFF))) / 32767f;
        }
        plc.observe(out);
    }

    @Override
    public void decodeFec(byte[] nextPacket, int length, float[] out) {
        for (int i = 0; i < frame; i++) {
            int off = frame * 2 + 2 * i;
            out[i] = ((short) (((nextPacket[off] & 0xFF) << 8) | (nextPacket[off + 1] & 0xFF))) / 2047f;
        }
        plc.observe(out);
    }

    @Override
    public void conceal(float[] out) {
        plc.conceal(out);
    }
}
