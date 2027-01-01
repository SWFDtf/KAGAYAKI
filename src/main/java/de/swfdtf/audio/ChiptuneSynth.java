package de.swfdtf.audio;

/**
 * Klangerzeuger nach den Registern des NES (2A03) und des GameBoy (DMG), ohne Bandbegrenzung wie die
 * Hardware ({@code #2074}). Ausgabewerte sind die 4-Bit-Stufen 0–15.
 */
public final class ChiptuneSynth {

    /** Taktfrequenz des 2A03 (NTSC). */
    public static final double NES_CLOCK = 1_789_773.0;

    private static final int[][] DUTY = {
        {0, 1, 0, 0, 0, 0, 0, 0},
        {0, 1, 1, 0, 0, 0, 0, 0},
        {0, 1, 1, 1, 1, 0, 0, 0},
        {1, 0, 0, 1, 1, 1, 1, 1}
    };

    private ChiptuneSynth() {
    }

    /**
     * Schrittfolge eines Puls-Kanals.
     *
     * @param duty 0 = 12,5 %, 1 = 25 %, 2 = 50 %, 3 = 25 % invertiert
     * @return acht Werte 0 oder 1
     */
    public static int[] dutySequence(int duty) {
        return DUTY[duty].clone();
    }

    /**
     * Frequenz eines NES-Puls-Kanals.
     *
     * @param period 11-Bit-Timerwert
     * @return Hz
     */
    public static double pulseHz(int period) {
        return NES_CLOCK / (16.0 * (period + 1));
    }

    /**
     * Ein Schritt der Hardware-Sweep-Einheit.
     *
     * @param period     aktueller Timerwert
     * @param shift      Schiebewert 0–7
     * @param negate     abwärts zählen (Tonhöhe steigt)
     * @param onesComplement Puls-Kanal 1 zieht einen mehr ab
     * @return neuer Timerwert oder -1, wenn der Kanal verstummt
     */
    public static int sweep(int period, int shift, boolean negate, boolean onesComplement) {
        int change = period >> shift;
        int target = negate ? period - change - (onesComplement ? 1 : 0) : period + change;
        return period < 8 || target > 0x7FF ? -1 : Math.max(0, target);
    }

    /**
     * Rendert einen Puls-Kanal.
     *
     * @param out        Ziel
     * @param sampleRate Abtastrate in Hz
     * @param hz         Frequenz
     * @param duty       Tastverhältnis wie bei {@link #dutySequence(int)}
     * @param volume     Lautstärke 0–15
     */
    public static void pulse(float[] out, float sampleRate, double hz, int duty, int volume) {
        for (int i = 0; i < out.length; i++) {
            out[i] = DUTY[duty][(int) (i * hz * 8 / sampleRate) & 7] * volume;
        }
    }

    /**
     * Rendert den 32-stufigen NES-Dreieck-Kanal.
     *
     * @param out        Ziel
     * @param sampleRate Abtastrate in Hz
     * @param hz         Frequenz
     */
    public static void triangle(float[] out, float sampleRate, double hz) {
        for (int i = 0; i < out.length; i++) {
            int step = (int) (i * hz * 32 / sampleRate) & 31;
            out[i] = step < 16 ? 15 - step : step - 16;
        }
    }

    /**
     * Rendert den Wave-RAM-Kanal des GameBoy.
     *
     * @param out         Ziel
     * @param sampleRate  Abtastrate in Hz
     * @param hz          Frequenz
     * @param waveRam     32 Werte 0–15
     * @param volumeShift 0 = voll, 1 = halb, 2 = Viertel
     */
    public static void wave(float[] out, float sampleRate, double hz, int[] waveRam, int volumeShift) {
        for (int i = 0; i < out.length; i++) {
            out[i] = waveRam[(int) (i * hz * 32 / sampleRate) & 31] >> volumeShift;
        }
    }

    /**
     * Bitfolge des GameBoy-Rauschkanals.
     *
     * @param length   Anzahl Schritte
     * @param sevenBit kurzes, metallisches Register
     * @return Ausgabebit je Schritt (0 oder 1)
     */
    public static int[] noiseBits(int length, boolean sevenBit) {
        int lfsr = 0x7FFF;
        int[] bits = new int[length];
        for (int i = 0; i < length; i++) {
            int x = (lfsr ^ (lfsr >> 1)) & 1;
            lfsr = (lfsr >> 1) | (x << 14);
            if (sevenBit) {
                lfsr = (lfsr & ~0x40) | (x << 6);
            }
            bits[i] = ~lfsr & 1;
        }
        return bits;
    }
}
