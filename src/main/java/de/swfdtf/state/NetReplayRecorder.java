package de.swfdtf.state;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;
import java.util.zip.CRC32;

/**
 * Deterministische Replay-Aufzeichnung aus bestätigten Netzwerk-Eingaben ({@code #5064}): speichert den
 * Anfangs-Seed, Metadaten, den erwarteten Endzustands-Hash sowie die bestätigten Eingaben aller Spieler
 * lauflängenkodiert und CRC32-gesichert im Binärformat {@code .kagreplay} ({@code KRPL}).
 *
 * <p>Beim Abspielen erzeugt {@link ReplayData#replay(ReplaySimulation)} keine pro-Tick-Allokationen und führt
 * eine deterministische Simulation bitidentisch zum ursprünglichen Match-Ende aus. Nicht thread-sicher.</p>
 */
public final class NetReplayRecorder {

    /** Dateimagie für {@code .kagreplay} ({@code "KRPL"}). */
    public static final int MAGIC = 0x4B52504C;

    /** Aktuelle Dateiformat-Version. */
    public static final int FORMAT_VERSION = 1;

    /** Standard-Dateiendung. */
    public static final String FILE_EXTENSION = ".kagreplay";

    private static final int HEADER_BYTES = 4 + 4 + 8 + 4 + 4 + 8 + 8 + 4;

    /**
     * Kopfdaten einer {@code .kagreplay}-Aufzeichnung.
     *
     * @param seed              Start-Seed der deterministischen Simulation
     * @param playerCount       Anzahl Spieler
     * @param tickRateHz        Simulations-Tickrate in Hz
     * @param totalTicks        Gesamtanzahl aufgezeichneter Ticks
     * @param expectedFinalHash optionaler erwarteter Endzustands-Hash
     */
    public record Header(long seed, int playerCount, int tickRateHz, long totalTicks, long expectedFinalHash) {
    }

    /**
     * Ziel-Simulation für die deterministische Wiedergabe.
     */
    @FunctionalInterface
    public interface ReplaySimulation {

        /**
         * Führt einen einzelnen Simulationstick mit den bestätigten Eingaben aus. Das Eingabe-Array wird
         * wiederverwendet und ist nur während des Aufrufs gültig.
         *
         * @param tick   Simulations-Tick
         * @param inputs bestätigte Eingaben aller Spieler
         */
        void step(long tick, int[] inputs);
    }

    /**
     * Eingelesene, unveränderliche Replay-Daten zur deterministischen Wiedergabe.
     */
    public static final class ReplayData {

        private final Header header;
        private final int[] runLengths;
        private final int[] runInputs;

        private ReplayData(Header header, int[] runLengths, int[] runInputs) {
            this.header = header;
            this.runLengths = runLengths;
            this.runInputs = runInputs;
        }

        /**
         * Kopfdaten der Aufzeichnung.
         *
         * @return Kopfdaten
         */
        public Header header() {
            return header;
        }

        /**
         * Anzahl gespeicherter Lauflängen-Blöcke.
         *
         * @return Anzahl RLE-Läufe
         */
        public int runCount() {
            return runLengths.length;
        }

        /**
         * Spielt sämtliche Ticks deterministisch und allokationsfrei über {@code simulation} ab.
         *
         * @param simulation Ziel-Simulation
         */
        public void replay(ReplaySimulation simulation) {
            Objects.requireNonNull(simulation, "simulation");
            int players = header.playerCount();
            int[] scratch = new int[players];
            long tick = 0L;
            for (int r = 0; r < runLengths.length; r++) {
                System.arraycopy(runInputs, r * players, scratch, 0, players);
                int len = runLengths[r];
                for (int k = 0; k < len; k++) {
                    simulation.step(tick++, scratch);
                }
            }
        }

        /**
         * Spielt die komplette Partie ab und liefert den abschließenden Zustands-Hash der Simulation.
         *
         * @param simulation        Ziel-Simulation
         * @param stateHashSupplier Lieferant des abschließenden 64-Bit-Zustands-Hashes
         * @return endgültiger Zustands-Hash nach der Wiedergabe
         */
        public long replayAndHash(ReplaySimulation simulation, LongSupplier stateHashSupplier) {
            Objects.requireNonNull(stateHashSupplier, "stateHashSupplier");
            replay(simulation);
            return stateHashSupplier.getAsLong();
        }
    }

    private final long seed;
    private final int playerCount;
    private final int tickRateHz;
    private final List<Integer> runLengths = new ArrayList<>();
    private final List<int[]> runInputs = new ArrayList<>();
    private long totalTicks;
    private long expectedFinalHash;

    /**
     * Erzeugt einen Replay-Rekorder.
     *
     * @param seed        Start-Seed der Simulation
     * @param playerCount Anzahl Spieler ({@code 1 .. 64})
     * @param tickRateHz  Tickrate in Hz ({@code >= 1})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public NetReplayRecorder(long seed, int playerCount, int tickRateHz) {
        if (playerCount < 1 || playerCount > 64) {
            throw new IllegalArgumentException("playerCount muss in [1, 64] liegen");
        }
        if (tickRateHz < 1) {
            throw new IllegalArgumentException("tickRateHz muss >= 1 sein");
        }
        this.seed = seed;
        this.playerCount = playerCount;
        this.tickRateHz = tickRateHz;
    }

    /**
     * Zeichnet die bestätigten Eingaben des nächsten sequenziellen Ticks auf.
     *
     * @param tick   Simulations-Tick (muss gleich {@link #totalTicks()} sein)
     * @param inputs bestätigte Eingaben der Länge {@code playerCount}
     * @throws IllegalArgumentException bei nicht sequenziellem Tick oder falscher Eingabelänge
     */
    public void recordConfirmedTick(long tick, int[] inputs) {
        Objects.requireNonNull(inputs, "inputs");
        if (tick != totalTicks) {
            throw new IllegalArgumentException("Tick muss sequenziell sein: erwartet " + totalTicks
                    + ", erhalten " + tick);
        }
        if (inputs.length != playerCount) {
            throw new IllegalArgumentException("Erwartet " + playerCount + " Eingaben, erhalten: " + inputs.length);
        }
        int lastIdx = runInputs.size() - 1;
        if (lastIdx >= 0 && Arrays.equals(runInputs.get(lastIdx), inputs)
                && runLengths.get(lastIdx) < Integer.MAX_VALUE) {
            runLengths.set(lastIdx, runLengths.get(lastIdx) + 1);
        } else {
            runLengths.add(1);
            runInputs.add(inputs.clone());
        }
        totalTicks++;
    }

    /**
     * Hinterlegt den erwarteten Endzustands-Hash des ursprünglichen Matches.
     *
     * @param finalStateHash 64-Bit-Zustands-Hash
     */
    public void setExpectedFinalHash(long finalStateHash) {
        this.expectedFinalHash = finalStateHash;
    }

    /**
     * Anzahl bisher aufgezeichneter Ticks.
     *
     * @return Tick-Anzahl
     */
    public long totalTicks() {
        return totalTicks;
    }

    /**
     * Anzahl komprimierter Lauflängen-Blöcke.
     *
     * @return RLE-Anzahl
     */
    public int runCount() {
        return runLengths.size();
    }

    /**
     * Serialisiert die Aufzeichnung inklusive CRC32-Prüfsumme in das {@code .kagreplay}-Binärformat.
     *
     * @return Binärdaten
     */
    public byte[] toBytes() {
        int runs = runLengths.size();
        int bodyBytes = runs * (4 + playerCount * 4);
        int totalBytes = HEADER_BYTES + bodyBytes + 4;
        byte[] out = new byte[totalBytes];
        ByteBuffer buf = ByteBuffer.wrap(out).order(ByteOrder.BIG_ENDIAN);
        buf.putInt(MAGIC);
        buf.putInt(FORMAT_VERSION);
        buf.putLong(seed);
        buf.putInt(playerCount);
        buf.putInt(tickRateHz);
        buf.putLong(totalTicks);
        buf.putLong(expectedFinalHash);
        buf.putInt(runs);
        for (int r = 0; r < runs; r++) {
            buf.putInt(runLengths.get(r));
            int[] inputs = runInputs.get(r);
            for (int p = 0; p < playerCount; p++) {
                buf.putInt(inputs[p]);
            }
        }
        CRC32 crc = new CRC32();
        crc.update(out, 0, totalBytes - 4);
        buf.putInt((int) crc.getValue());
        return out;
    }

    /**
     * Schreibt die Aufzeichnung als {@code .kagreplay}-Datei.
     *
     * @param file Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public void writeTo(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        Files.write(file, toBytes());
    }

    /**
     * Liest und prüft eine {@code .kagreplay}-Datei aus einem Byte-Array.
     *
     * @param data Binärdaten
     * @return eingelesene {@link ReplayData}
     * @throws IllegalArgumentException bei beschädigter Magie, Version, Länge oder CRC32
     */
    public static ReplayData fromBytes(byte[] data) {
        Objects.requireNonNull(data, "data");
        if (data.length < HEADER_BYTES + 4) {
            throw new IllegalArgumentException("Replay-Daten zu kurz: " + data.length);
        }
        CRC32 crc = new CRC32();
        crc.update(data, 0, data.length - 4);
        ByteBuffer in = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN);
        int storedCrc = in.getInt(data.length - 4);
        if (storedCrc != (int) crc.getValue()) {
            throw new IllegalArgumentException("Ungültige Replay-CRC32-Prüfsumme");
        }
        int magic = in.getInt();
        if (magic != MAGIC) {
            throw new IllegalArgumentException("Ungültige Replay-Magie: " + magic);
        }
        int version = in.getInt();
        if (version != FORMAT_VERSION) {
            throw new IllegalArgumentException("Unbekannte Replay-Version: " + version);
        }
        long seed = in.getLong();
        int playerCount = in.getInt();
        int tickRateHz = in.getInt();
        long totalTicks = in.getLong();
        long expectedHash = in.getLong();
        int runs = in.getInt();
        if (playerCount < 1 || playerCount > 64 || tickRateHz < 1 || totalTicks < 0L || runs < 0) {
            throw new IllegalArgumentException("Ungültige Replay-Kopfdaten");
        }
        long expectedLen = (long) HEADER_BYTES + (long) runs * (4L + playerCount * 4L) + 4L;
        if (expectedLen != data.length) {
            throw new IllegalArgumentException("Replay-Länge passt nicht: " + data.length + " != " + expectedLen);
        }
        int[] lengths = new int[runs];
        int[] inputs = new int[runs * playerCount];
        long countedTicks = 0L;
        for (int r = 0; r < runs; r++) {
            int len = in.getInt();
            if (len <= 0) {
                throw new IllegalArgumentException("Ungültige Lauflänge: " + len);
            }
            lengths[r] = len;
            countedTicks += len;
            for (int p = 0; p < playerCount; p++) {
                inputs[r * playerCount + p] = in.getInt();
            }
        }
        if (countedTicks != totalTicks) {
            throw new IllegalArgumentException("Tick-Summe weicht ab: " + countedTicks + " != " + totalTicks);
        }
        Header header = new Header(seed, playerCount, tickRateHz, totalTicks, expectedHash);
        return new ReplayData(header, lengths, inputs);
    }

    /**
     * Liest und prüft eine {@code .kagreplay}-Datei von der Festplatte.
     *
     * @param file Quelldatei
     * @return eingelesene {@link ReplayData}
     * @throws IOException bei Lesefehlern
     */
    public static ReplayData readFrom(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        return fromBytes(Files.readAllBytes(file));
    }
}
