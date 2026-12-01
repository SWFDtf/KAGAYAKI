package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.zip.CRC32C;

/**
 * Deterministisches Input-Tape für Bewegungstests ({@code #1051}): zeichnet Eingabebitmasken samt Tick-Index auf
 * und spielt sie headless wieder ab.
 *
 * <p>Gespeichert werden nur Änderungen (Run-Length: {@code (tick, mask)}-Paare in aufsteigender Tick-Reihenfolge);
 * {@link #maskAt(long)} liefert die für einen Tick gültige Maske per Binärsuche. Zusätzlich kann das Tape
 * Bewegungs-Snapshots (Position/Velocity als rohe IEEE-754-Bits) zu ausgewählten Ticks aufnehmen
 * ({@link #recordSnapshot(long, float[])}); {@link #replay(Simulation, long)} prüft beim Abspielen jeden
 * Snapshot bitgenau und meldet die erste Abweichung.</p>
 *
 * <p>Binärformat {@code KTP1} (Little Endian): Magic, Version, Länge, Anzahl Masken-Läufe, Anzahl Snapshots,
 * Snapshot-Breite, Läufe ({@code long tick, long mask}), Snapshots ({@code long tick, int[] bits}), CRC32C.</p>
 */
public final class InputTape {

    /** Magic des Binärformats ({@code "KTP1"}). */
    public static final int MAGIC = 0x4B545031;

    /** Formatversion. */
    public static final int VERSION = 1;

    /**
     * Headless-Simulation, die vom Tape gespeist wird.
     */
    public interface Simulation {

        /**
         * Simuliert einen festen Tick.
         *
         * @param tick Tick-Index
         * @param mask Eingabebitmaske dieses Ticks
         */
        void step(long tick, long mask);

        /**
         * Schreibt den Bewegungszustand (z. B. {@code x, y, vx, vy}) in {@code out}.
         *
         * @param out Zielpuffer der Länge {@link InputTape#snapshotWidth()}
         */
        void capture(float[] out);
    }

    /**
     * Ergebnis eines Replays.
     *
     * @param ticks          abgespielte Ticks
     * @param snapshots      geprüfte Snapshots
     * @param firstMismatch  Tick des ersten abweichenden Snapshots oder {@code -1}
     * @param finalState     Bewegungszustand nach dem letzten Tick
     */
    public record ReplayResult(long ticks, int snapshots, long firstMismatch, float[] finalState) {

        /**
         * Prüft auf exakte Bit-Gleichheit aller Snapshots.
         *
         * @return {@code true}, wenn keine Abweichung auftrat
         */
        public boolean bitExact() {
            return firstMismatch < 0;
        }
    }

    private final int snapshotWidth;
    private long[] runTicks = new long[64];
    private long[] runMasks = new long[64];
    private int runs;
    private long length;
    private long[] snapshotTicks = new long[16];
    private int[] snapshotBits = new int[0];
    private int snapshots;

    /**
     * Erzeugt ein leeres Tape.
     *
     * @param snapshotWidth Floats je Bewegungs-Snapshot ({@code >= 1})
     * @throws IllegalArgumentException wenn {@code snapshotWidth < 1}
     */
    public InputTape(int snapshotWidth) {
        if (snapshotWidth < 1) {
            throw new IllegalArgumentException("snapshotWidth must be >= 1");
        }
        this.snapshotWidth = snapshotWidth;
        this.snapshotBits = new int[16 * snapshotWidth];
    }

    /**
     * Zeichnet die Eingabe des nächsten Ticks auf; Ticks müssen lückenlos ab 0 aufgezeichnet werden.
     *
     * @param tick Tick-Index ({@code == length()})
     * @param mask Eingabebitmaske
     * @throws IllegalArgumentException wenn {@code tick != length()}
     */
    public void record(long tick, long mask) {
        if (tick != length) {
            throw new IllegalArgumentException("expected tick " + length + ", got " + tick);
        }
        if (runs == 0 || runMasks[runs - 1] != mask) {
            if (runs == runTicks.length) {
                runTicks = Arrays.copyOf(runTicks, runs * 2);
                runMasks = Arrays.copyOf(runMasks, runs * 2);
            }
            runTicks[runs] = tick;
            runMasks[runs] = mask;
            runs++;
        }
        length++;
    }

    /**
     * Nimmt einen Bewegungs-Snapshot nach dem Tick {@code tick} auf (rohe Float-Bits).
     *
     * @param tick  Tick-Index (aufsteigend)
     * @param state Zustand der Länge {@link #snapshotWidth()}
     * @throws IllegalArgumentException bei falscher Länge oder nicht aufsteigendem Tick
     */
    public void recordSnapshot(long tick, float[] state) {
        if (state.length != snapshotWidth) {
            throw new IllegalArgumentException("snapshot width " + state.length + " != " + snapshotWidth);
        }
        if (snapshots > 0 && snapshotTicks[snapshots - 1] >= tick) {
            throw new IllegalArgumentException("snapshot ticks must be ascending");
        }
        if (snapshots == snapshotTicks.length) {
            snapshotTicks = Arrays.copyOf(snapshotTicks, snapshots * 2);
            snapshotBits = Arrays.copyOf(snapshotBits, snapshots * 2 * snapshotWidth);
        }
        snapshotTicks[snapshots] = tick;
        for (int i = 0; i < snapshotWidth; i++) {
            snapshotBits[snapshots * snapshotWidth + i] = Float.floatToRawIntBits(state[i]);
        }
        snapshots++;
    }

    /**
     * Liefert die für einen Tick gültige Eingabemaske.
     *
     * @param tick Tick-Index ({@code 0..length()-1})
     * @return Maske
     * @throws IndexOutOfBoundsException wenn der Tick nicht aufgezeichnet wurde
     */
    public long maskAt(long tick) {
        if (tick < 0 || tick >= length) {
            throw new IndexOutOfBoundsException("tick " + tick + " not recorded (length " + length + ")");
        }
        int at = Arrays.binarySearch(runTicks, 0, runs, tick);
        return runMasks[at >= 0 ? at : -at - 2];
    }

    /**
     * Liefert die Anzahl aufgezeichneter Ticks.
     *
     * @return Länge
     */
    public long length() {
        return length;
    }

    /**
     * Liefert die Anzahl gespeicherter Masken-Läufe (Änderungen).
     *
     * @return Läufe
     */
    public int runCount() {
        return runs;
    }

    /**
     * Liefert die Anzahl gespeicherter Snapshots.
     *
     * @return Snapshots
     */
    public int snapshotCount() {
        return snapshots;
    }

    /**
     * Liefert die Snapshot-Breite.
     *
     * @return Floats je Snapshot
     */
    public int snapshotWidth() {
        return snapshotWidth;
    }

    /**
     * Spielt die ersten {@code ticks} Ticks headless ab und prüft alle Snapshots in diesem Bereich bitgenau.
     *
     * @param simulation frisch initialisierte Simulation
     * @param ticks      abzuspielende Ticks ({@code <= length()})
     * @return Replay-Ergebnis
     * @throws IllegalArgumentException wenn {@code ticks > length()}
     */
    public ReplayResult replay(Simulation simulation, long ticks) {
        if (ticks < 0 || ticks > length) {
            throw new IllegalArgumentException("ticks out of range: " + ticks);
        }
        float[] state = new float[snapshotWidth];
        int next = 0;
        int checked = 0;
        long mismatch = -1;
        int run = 0;
        for (long tick = 0; tick < ticks; tick++) {
            while (run + 1 < runs && runTicks[run + 1] <= tick) {
                run++;
            }
            simulation.step(tick, runMasks[run]);
            if (next < snapshots && snapshotTicks[next] == tick) {
                simulation.capture(state);
                checked++;
                if (mismatch < 0 && !matches(next, state)) {
                    mismatch = tick;
                }
                next++;
            }
        }
        simulation.capture(state);
        return new ReplayResult(ticks, checked, mismatch, state);
    }

    /**
     * Serialisiert das Tape ins Binärformat {@code KTP1}.
     *
     * @return Bytes
     */
    public byte[] toBytes() {
        int size = 4 * 4 + 8 + 4 + runs * 16 + snapshots * (8 + 4 * snapshotWidth) + 4;
        ByteBuffer buffer = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(MAGIC).putInt(VERSION).putLong(length).putInt(runs).putInt(snapshots).putInt(snapshotWidth);
        for (int i = 0; i < runs; i++) {
            buffer.putLong(runTicks[i]).putLong(runMasks[i]);
        }
        for (int s = 0; s < snapshots; s++) {
            buffer.putLong(snapshotTicks[s]);
            for (int i = 0; i < snapshotWidth; i++) {
                buffer.putInt(snapshotBits[s * snapshotWidth + i]);
            }
        }
        CRC32C crc = new CRC32C();
        crc.update(buffer.array(), 0, size - 4);
        buffer.putInt((int) crc.getValue());
        return buffer.array();
    }

    /**
     * Liest ein Tape aus dem Binärformat {@code KTP1}.
     *
     * @param bytes Bytes
     * @return Tape
     * @throws IllegalArgumentException bei falschem Magic, Version, Länge oder Prüfsumme
     */
    public static InputTape fromBytes(byte[] bytes) {
        if (bytes.length < 32) {
            throw new IllegalArgumentException("tape too short");
        }
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        CRC32C crc = new CRC32C();
        crc.update(bytes, 0, bytes.length - 4);
        if ((int) crc.getValue() != buffer.getInt(bytes.length - 4)) {
            throw new IllegalArgumentException("tape checksum mismatch");
        }
        if (buffer.getInt() != MAGIC || buffer.getInt() != VERSION) {
            throw new IllegalArgumentException("not a KTP1 tape");
        }
        long length = buffer.getLong();
        int runs = buffer.getInt();
        int snapshots = buffer.getInt();
        int width = buffer.getInt();
        if (runs < 0 || snapshots < 0 || width < 1
                || 32L + runs * 16L + snapshots * (8L + 4L * width) != bytes.length) {
            throw new IllegalArgumentException("corrupt tape header");
        }
        InputTape tape = new InputTape(width);
        tape.runTicks = new long[Math.max(1, runs)];
        tape.runMasks = new long[Math.max(1, runs)];
        for (int i = 0; i < runs; i++) {
            tape.runTicks[i] = buffer.getLong();
            tape.runMasks[i] = buffer.getLong();
        }
        tape.runs = runs;
        tape.length = length;
        tape.snapshotTicks = new long[Math.max(1, snapshots)];
        tape.snapshotBits = new int[Math.max(1, snapshots) * width];
        for (int s = 0; s < snapshots; s++) {
            tape.snapshotTicks[s] = buffer.getLong();
            for (int i = 0; i < width; i++) {
                tape.snapshotBits[s * width + i] = buffer.getInt();
            }
        }
        tape.snapshots = snapshots;
        return tape;
    }

    private boolean matches(int snapshot, float[] state) {
        for (int i = 0; i < snapshotWidth; i++) {
            if (Float.floatToRawIntBits(state[i]) != snapshotBits[snapshot * snapshotWidth + i]) {
                return false;
            }
        }
        return true;
    }
}
