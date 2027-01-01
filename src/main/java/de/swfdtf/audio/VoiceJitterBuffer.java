package de.swfdtf.audio;

import java.util.Objects;

/**
 * Jitter-Buffer für Voice-Chat-Streams mit FEC-Rückgewinnung und PLC ({@code #2047}).
 *
 * <p>Pakete tragen eine 16-Bit-Sequenznummer (mit Überlauf) und werden in einem Ring von 64 Plätzen umsortiert.
 * Der Abspielzeiger {@link #pull(float[])} liefert je Aufruf genau einen Rahmen: das reguläre Paket, bei Verlust
 * den aus dem Folgepaket per In-Band-FEC rekonstruierten Rahmen, sonst verschleierten Ersatz (PLC). Erst wenn mehr
 * als {@code maxConcealRun} Rahmen in Folge fehlen, wird neu synchronisiert ({@link #resyncs()}); bis das Polster
 * wieder gefüllt ist, wird Stille ausgegeben. Nicht thread-sicher.</p>
 */
public final class VoiceJitterBuffer {

    private static final int SLOTS = 64;

    private final VoicePacketDecoder decoder;
    private int targetDepth;
    private final int maxConcealRun;
    private final byte[][] data = new byte[SLOTS][];
    private final int[] lengths = new int[SLOTS];
    private final int[] seqOf = new int[SLOTS];
    private final boolean[] used = new boolean[SLOTS];
    private final float[] scratch;
    private boolean started;
    private int nextSeq;
    private int minSeq;
    private int buffered;
    private int concealRun;
    private long decoded;
    private long fecRecovered;
    private long concealed;
    private long lateDropped;
    private long duplicates;
    private long resyncs;
    private long silentFrames;

    /**
     * Erzeugt den Buffer.
     *
     * @param decoder       Decoder (wird nur von {@link #pull(float[])} aufgerufen)
     * @param targetDepth   Polster in Rahmen vor dem Start der Wiedergabe ({@code >= 1})
     * @param maxConcealRun maximale Zahl aufeinanderfolgender PLC-Rahmen vor einer Neu-Synchronisation
     */
    public VoiceJitterBuffer(VoicePacketDecoder decoder, int targetDepth, int maxConcealRun) {
        this.decoder = Objects.requireNonNull(decoder, "decoder must not be null");
        if (targetDepth < 1 || targetDepth >= SLOTS / 2) {
            throw new IllegalArgumentException("targetDepth must be in [1, 31]");
        }
        if (maxConcealRun < 1) {
            throw new IllegalArgumentException("maxConcealRun must be >= 1");
        }
        this.targetDepth = targetDepth;
        this.maxConcealRun = maxConcealRun;
        this.scratch = new float[decoder.frameSamples()];
    }

    private static int diff(int a, int b) {
        return (short) ((a - b) & 0xFFFF);
    }

    /**
     * Legt ein empfangenes Paket ab; zu späte und doppelte Pakete werden verworfen.
     *
     * @param sequence Sequenznummer (16 Bit, Überlauf erlaubt)
     * @param packet   Paketdaten (werden kopiert)
     * @param length   Länge in Bytes
     */
    public void push(int sequence, byte[] packet, int length) {
        int seq = sequence & 0xFFFF;
        if (started) {
            int d = diff(seq, nextSeq);
            if (d < 0) {
                lateDropped++;
                return;
            }
            if (d >= SLOTS - 1) {
                resync();
            }
        }
        int slot = seq & (SLOTS - 1);
        if (used[slot]) {
            if (seqOf[slot] == seq) {
                duplicates++;
                return;
            }
            used[slot] = false;
            buffered--;
        }
        if (data[slot] == null || data[slot].length < length) {
            data[slot] = new byte[Math.max(length, 256)];
        }
        System.arraycopy(packet, 0, data[slot], 0, length);
        lengths[slot] = length;
        seqOf[slot] = seq;
        used[slot] = true;
        if (!started && (buffered == 0 || diff(seq, minSeq) < 0)) {
            minSeq = seq;
        }
        buffered++;
    }

    /**
     * Liefert den nächsten Wiedergaberahmen.
     *
     * @param out Ausgaberahmen der Länge {@link VoicePacketDecoder#frameSamples()}
     */
    public void pull(float[] out) {
        if (out.length != scratch.length) {
            throw new IllegalArgumentException("frame length must be " + scratch.length);
        }
        if (!started) {
            if (buffered >= targetDepth) {
                started = true;
                nextSeq = minSeq;
                concealRun = 0;
            } else {
                java.util.Arrays.fill(out, 0f);
                silentFrames++;
                return;
            }
        }
        int slot = nextSeq & (SLOTS - 1);
        int next = (nextSeq + 1) & 0xFFFF;
        int nextSlot = next & (SLOTS - 1);
        if (used[slot] && seqOf[slot] == nextSeq) {
            decoder.decode(data[slot], lengths[slot], out);
            used[slot] = false;
            buffered--;
            decoded++;
            concealRun = 0;
        } else if (decoder.supportsFec() && used[nextSlot] && seqOf[nextSlot] == next) {
            decoder.decodeFec(data[nextSlot], lengths[nextSlot], out);
            fecRecovered++;
            concealRun = 0;
        } else {
            decoder.conceal(out);
            concealed++;
            concealRun++;
        }
        nextSeq = next;
        if (concealRun > maxConcealRun) {
            resync();
        }
    }

    private void resync() {
        java.util.Arrays.fill(used, false);
        buffered = 0;
        started = false;
        concealRun = 0;
        resyncs++;
    }

    /**
     * Regulär dekodierte Rahmen.
     *
     * @return Anzahl
     */
    public long decodedFrames() {
        return decoded;
    }

    /**
     * Per FEC rückgewonnene Rahmen.
     *
     * @return Anzahl
     */
    public long fecRecoveredFrames() {
        return fecRecovered;
    }

    /**
     * Per PLC verschleierte Rahmen.
     *
     * @return Anzahl
     */
    public long concealedFrames() {
        return concealed;
    }

    /**
     * Zu spät eingetroffene (verworfene) Pakete.
     *
     * @return Anzahl
     */
    public long lateDroppedPackets() {
        return lateDropped;
    }

    /**
     * Doppelt eingetroffene Pakete.
     *
     * @return Anzahl
     */
    public long duplicatePackets() {
        return duplicates;
    }

    /**
     * Neu-Synchronisationen (Buffer-Abbrüche).
     *
     * @return Anzahl
     */
    public long resyncs() {
        return resyncs;
    }

    /**
     * Stille-Rahmen während des Vorlaufs.
     *
     * @return Anzahl
     */
    public long silentFrames() {
        return silentFrames;
    }

    /**
     * Changes the cushion aimed for.
     *
     * @param depth frames, clamped to {@code [1, 31]}
     */
    public void setTargetDepth(int depth) {
        this.targetDepth = Math.clamp(depth, 1, SLOTS / 2 - 1);
    }

    /**
     * Packets waiting to be played.
     *
     * @return count
     */
    public int bufferedFrames() {
        return buffered;
    }
}
