package de.swfdtf.net;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.Objects;

/**
 * Statistische Entropie-Kodierung mittels Range-/Arithmetik-Coding und adaptiven Frequenzmodellen pro Feld
 * ({@code #5054}). Jedes Feld eines Snapshots erhält ein eigenes {@link AdaptiveModel}, das seine
 * Symbolwahrscheinlichkeiten fortlaufend per Fenwick-Baum anpasst ({@code O(log |A|)} je Symbol) und bei Erreichen
 * der Gesamtfrequenzgrenze skaliert, sodass die Kodierung ohne Überlauf und ohne Vorab-Statistik nahe an der
 * Shannon-Entropie arbeitet.
 *
 * <p>Nicht thread-sicher; Sender und Empfänger müssen dieselbe Modellreihenfolge und -initialisierung nutzen.</p>
 */
public final class AdaptiveRangeCoder {

    private static final long TOP = 0xFFFFFFFFL;
    private static final long HALF = 0x80000000L;
    private static final long QUARTER = 0x40000000L;
    private static final long THREE_QUARTERS = 0xC0000000L;

    /**
     * Adaptives Frequenzmodell für ein einzelnes Feld (Alphabet {@code [0, alphabetSize)}).
     */
    public static final class AdaptiveModel {

        /** Maximale Gesamtfrequenz vor dem Halbieren (14 Bit, überlaufsicher bei 32-Bit-Intervall). */
        public static final int MAX_TOTAL = 16_384;

        private final int alphabetSize;
        private final int increment;
        private final int[] frequencies;
        private final int[] fenwick;
        private int total;

        /**
         * Erzeugt ein gleichverteilt initialisiertes Modell mit Schrittweite 1.
         *
         * @param alphabetSize Anzahl Symbole {@code [2, 8192]}
         */
        public AdaptiveModel(int alphabetSize) {
            this(alphabetSize, 4);
        }

        /**
         * Erzeugt ein gleichverteilt initialisiertes Modell mit konfigurierbarer Adaptionsgeschwindigkeit.
         *
         * @param alphabetSize Anzahl Symbole {@code [2, 8192]}
         * @param increment    Frequenz-Inkrement je beobachtetem Symbol {@code [1, 64]}
         * @throws IllegalArgumentException bei ungültigen Parametern
         */
        public AdaptiveModel(int alphabetSize, int increment) {
            if (alphabetSize < 2 || alphabetSize > 8192) {
                throw new IllegalArgumentException("alphabetSize muss in [2, 8192] liegen: " + alphabetSize);
            }
            if (increment < 1 || increment > 64) {
                throw new IllegalArgumentException("increment muss in [1, 64] liegen: " + increment);
            }
            this.alphabetSize = alphabetSize;
            this.increment = increment;
            this.frequencies = new int[alphabetSize];
            this.fenwick = new int[alphabetSize + 1];
            reset();
        }

        /**
         * Setzt alle Symbolfrequenzen auf 1 zurück.
         */
        public void reset() {
            Arrays.fill(frequencies, 1);
            rebuildFenwick();
        }

        /**
         * Größe des Alphabets.
         *
         * @return Anzahl Symbole
         */
        public int alphabetSize() {
            return alphabetSize;
        }

        /**
         * Aktuelle Summe aller Symbolfrequenzen.
         *
         * @return Gesamtfrequenz
         */
        public int total() {
            return total;
        }

        /**
         * Aktuelle Frequenz eines Symbols.
         *
         * @param symbol Symbol-Index
         * @return Frequenz
         */
        public int frequency(int symbol) {
            checkSymbol(symbol);
            return frequencies[symbol];
        }

        /**
         * Kumulative Untergrenze eines Symbols.
         *
         * @param symbol Symbol-Index
         * @return Summe der Frequenzen {@code 0 .. symbol - 1}
         */
        public int cumulativeLow(int symbol) {
            checkSymbol(symbol);
            int sum = 0;
            for (int i = symbol; i > 0; i -= i & -i) {
                sum += fenwick[i];
            }
            return sum;
        }

        /**
         * Aktualisiert das Modell nach einem beobachteten Symbol.
         *
         * @param symbol Symbol-Index
         */
        public void observe(int symbol) {
            checkSymbol(symbol);
            if (total + increment > MAX_TOTAL) {
                rescale();
            }
            frequencies[symbol] += increment;
            total += increment;
            for (int i = symbol + 1; i <= alphabetSize; i += i & -i) {
                fenwick[i] += increment;
            }
        }

        /**
         * Findet das Symbol mit {@code cumulativeLow(s) <= scaled < cumulativeLow(s) + frequency(s)}.
         *
         * @param scaled skalierter Zielwert im Bereich {@code [0, total)}
         * @return Symbol-Index
         */
        public int findSymbol(long scaled) {
            int pos = 0;
            long sum = 0L;
            for (int bit = Integer.highestOneBit(alphabetSize); bit != 0; bit >>>= 1) {
                int next = pos + bit;
                if (next <= alphabetSize && sum + fenwick[next] <= scaled) {
                    sum += fenwick[next];
                    pos = next;
                }
            }
            return pos;
        }

        private void rescale() {
            for (int i = 0; i < alphabetSize; i++) {
                frequencies[i] = (frequencies[i] + 1) >>> 1;
            }
            rebuildFenwick();
        }

        private void rebuildFenwick() {
            Arrays.fill(fenwick, 0);
            int sum = 0;
            for (int i = 0; i < alphabetSize; i++) {
                int f = frequencies[i];
                sum += f;
                int idx = i + 1;
                fenwick[idx] += f;
                int parent = idx + (idx & -idx);
                if (parent <= alphabetSize) {
                    fenwick[parent] += fenwick[idx];
                }
            }
            total = sum;
        }

        private void checkSymbol(int symbol) {
            if (symbol < 0 || symbol >= alphabetSize) {
                throw new IllegalArgumentException("Symbol außerhalb [0, " + alphabetSize + "): " + symbol);
            }
        }
    }

    /**
     * Zustandsbehafteter Range-Encoder für beliebig viele Symbole und Modelle.
     */
    public static final class Encoder {

        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream(256);
        private long low;
        private long high = TOP;
        private long pendingBits;
        private int currentByte;
        private int bitCount;
        private boolean finished;

        /**
         * Erzeugt einen neuen Encoder.
         */
        public Encoder() {
        }

        /**
         * Kodiert ein Symbol mit dem angegebenen Modell und adaptiert das Modell anschließend.
         *
         * @param model  adaptives Feldmodell
         * @param symbol Symbol-Index
         */
        public void encodeSymbol(AdaptiveModel model, int symbol) {
            Objects.requireNonNull(model, "model");
            ensureOpen();
            int total = model.total();
            int symLow = model.cumulativeLow(symbol);
            int symHigh = symLow + model.frequency(symbol);
            encodeRange(symLow, symHigh, total);
            model.observe(symbol);
        }

        /**
         * Kodiert einen gleichverteilten Wert aus {@code [0, alphabetSize)}.
         *
         * @param value        Wert
         * @param alphabetSize Alphabetgröße ({@code >= 2})
         */
        public void encodeUniform(int value, int alphabetSize) {
            ensureOpen();
            if (alphabetSize < 2 || value < 0 || value >= alphabetSize) {
                throw new IllegalArgumentException("Ungültiger Uniform-Wert: " + value + " / " + alphabetSize);
            }
            encodeRange(value, value + 1, alphabetSize);
        }

        /**
         * Schließt den Bitstrom ab und liefert die kodierten Bytes.
         *
         * @return komprimierte Bytes
         */
        public byte[] finish() {
            ensureOpen();
            finished = true;
            pendingBits++;
            if (low < QUARTER) {
                emitBitWithPending(0);
            } else {
                emitBitWithPending(1);
            }
            if (bitCount > 0) {
                bytes.write(currentByte << (8 - bitCount));
                currentByte = 0;
                bitCount = 0;
            }
            return bytes.toByteArray();
        }

        private void encodeRange(long symLow, long symHigh, long total) {
            long range = (high - low) + 1L;
            high = low + (range * symHigh) / total - 1L;
            low = low + (range * symLow) / total;
            while (true) {
                if (high < HALF) {
                    emitBitWithPending(0);
                } else if (low >= HALF) {
                    emitBitWithPending(1);
                    low -= HALF;
                    high -= HALF;
                } else if (low >= QUARTER && high < THREE_QUARTERS) {
                    pendingBits++;
                    low -= QUARTER;
                    high -= QUARTER;
                } else {
                    break;
                }
                low <<= 1;
                high = (high << 1) | 1L;
            }
        }

        private void emitBitWithPending(int bit) {
            writeBit(bit);
            int opposite = bit ^ 1;
            while (pendingBits > 0L) {
                writeBit(opposite);
                pendingBits--;
            }
        }

        private void writeBit(int bit) {
            currentByte = (currentByte << 1) | (bit & 1);
            bitCount++;
            if (bitCount == 8) {
                bytes.write(currentByte);
                currentByte = 0;
                bitCount = 0;
            }
        }

        private void ensureOpen() {
            if (finished) {
                throw new IllegalStateException("Encoder wurde bereits abgeschlossen");
            }
        }
    }

    /**
     * Zustandsbehafteter Range-Decoder als Gegenstück zu {@link Encoder}.
     */
    public static final class Decoder {

        private final byte[] data;
        private int bytePos;
        private int bitMask;
        private int currentByte;
        private long low;
        private long high = TOP;
        private long code;

        /**
         * Erzeugt einen Decoder über einem komprimierten Byte-Array.
         *
         * @param data komprimierte Bytes aus {@link Encoder#finish()}
         */
        public Decoder(byte[] data) {
            this.data = Objects.requireNonNull(data, "data").clone();
            for (int i = 0; i < 32; i++) {
                code = (code << 1) | readBit();
            }
        }

        /**
         * Dekodiert ein Symbol mithilfe desselben Feldmodells und adaptiert es identisch zum Encoder.
         *
         * @param model adaptives Feldmodell
         * @return dekodiertes Symbol
         */
        public int decodeSymbol(AdaptiveModel model) {
            Objects.requireNonNull(model, "model");
            long total = model.total();
            long range = (high - low) + 1L;
            long scaled = ((code - low + 1L) * total - 1L) / range;
            int symbol = model.findSymbol(scaled);
            int symLow = model.cumulativeLow(symbol);
            int symHigh = symLow + model.frequency(symbol);
            advanceRange(symLow, symHigh, total);
            model.observe(symbol);
            return symbol;
        }

        /**
         * Dekodiert einen mit {@link Encoder#encodeUniform(int, int)} geschriebenen Wert.
         *
         * @param alphabetSize Alphabetgröße ({@code >= 2})
         * @return dekodierter Wert
         */
        public int decodeUniform(int alphabetSize) {
            if (alphabetSize < 2) {
                throw new IllegalArgumentException("alphabetSize muss >= 2 sein");
            }
            long range = (high - low) + 1L;
            int value = (int) (((code - low + 1L) * alphabetSize - 1L) / range);
            advanceRange(value, value + 1L, alphabetSize);
            return value;
        }

        private void advanceRange(long symLow, long symHigh, long total) {
            long range = (high - low) + 1L;
            high = low + (range * symHigh) / total - 1L;
            low = low + (range * symLow) / total;
            while (true) {
                if (high < HALF) {
                    // Intervall liegt vollständig in der unteren Hälfte.
                } else if (low >= HALF) {
                    code -= HALF;
                    low -= HALF;
                    high -= HALF;
                } else if (low >= QUARTER && high < THREE_QUARTERS) {
                    code -= QUARTER;
                    low -= QUARTER;
                    high -= QUARTER;
                } else {
                    break;
                }
                low <<= 1;
                high = (high << 1) | 1L;
                code = (code << 1) | readBit();
            }
        }

        private int readBit() {
            if (bitMask == 0) {
                if (bytePos < data.length) {
                    currentByte = data[bytePos++] & 0xFF;
                } else {
                    currentByte = 0;
                }
                bitMask = 0x80;
            }
            int bit = (currentByte & bitMask) != 0 ? 1 : 0;
            bitMask >>>= 1;
            return bit;
        }
    }

    private final AdaptiveModel[] models;

    /**
     * Erzeugt einen mehrfeldigen Snapshot-Kodierer mit je einem adaptiven Modell pro Feld.
     *
     * @param fieldAlphabets Alphabetgröße je Feld
     * @throws IllegalArgumentException bei leerem Schema oder ungültiger Alphabetgröße
     */
    public AdaptiveRangeCoder(int... fieldAlphabets) {
        Objects.requireNonNull(fieldAlphabets, "fieldAlphabets");
        if (fieldAlphabets.length == 0) {
            throw new IllegalArgumentException("Mindestens ein Feld erforderlich");
        }
        this.models = new AdaptiveModel[fieldAlphabets.length];
        for (int i = 0; i < fieldAlphabets.length; i++) {
            this.models[i] = new AdaptiveModel(fieldAlphabets[i]);
        }
    }

    /**
     * Kodiert eine Liste von Datensätzen (je Datensatz ein Symbol pro Feld) und setzt die Modelle zuvor zurück.
     *
     * @param records Datensätze; jeder Datensatz hat die Länge {@link #fieldCount()}
     * @return komprimierte Bytes
     */
    public byte[] encodeRecords(int[][] records) {
        Objects.requireNonNull(records, "records");
        resetModels();
        Encoder encoder = new Encoder();
        for (int[] record : records) {
            if (record == null || record.length != models.length) {
                throw new IllegalArgumentException("Datensatzlänge muss " + models.length + " entsprechen");
            }
            for (int f = 0; f < models.length; f++) {
                encoder.encodeSymbol(models[f], record[f]);
            }
        }
        return encoder.finish();
    }

    /**
     * Dekodiert eine mit {@link #encodeRecords(int[][])} erzeugte Folge von Datensätzen.
     *
     * @param encoded     komprimierte Bytes
     * @param recordCount Anzahl zu lesender Datensätze
     * @return rekonstruierte Datensätze
     */
    public int[][] decodeRecords(byte[] encoded, int recordCount) {
        Objects.requireNonNull(encoded, "encoded");
        if (recordCount < 0) {
            throw new IllegalArgumentException("recordCount muss >= 0 sein");
        }
        resetModels();
        Decoder decoder = new Decoder(encoded);
        int[][] out = new int[recordCount][models.length];
        for (int r = 0; r < recordCount; r++) {
            for (int f = 0; f < models.length; f++) {
                out[r][f] = decoder.decodeSymbol(models[f]);
            }
        }
        return out;
    }

    /**
     * Setzt alle Feldmodelle auf ihre gleichverteilte Ausgangslage zurück.
     */
    public void resetModels() {
        for (AdaptiveModel model : models) {
            model.reset();
        }
    }

    /**
     * Anzahl der Felder dieses Kodierers.
     *
     * @return Feldanzahl
     */
    public int fieldCount() {
        return models.length;
    }

    /**
     * Liefert das adaptive Modell eines Felds.
     *
     * @param fieldIndex Feldindex
     * @return Feldmodell
     */
    public AdaptiveModel model(int fieldIndex) {
        return models[fieldIndex];
    }
}
