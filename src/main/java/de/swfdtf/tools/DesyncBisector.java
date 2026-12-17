package de.swfdtf.tools;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.Objects;
import java.util.OptionalLong;

/**
 * Sucht per Binärsuche den ersten divergenten Tick zweier Replay-Logs ({@code #2246}).
 *
 * <p>Ein {@link ChecksumLog} speichert je Tick eine <b>verkettete</b> Prüfsumme (Kette aus Vorgänger und
 * Zustands-Hash). Damit ist „weicht ab“ monoton: Nach der ersten Abweichung unterscheiden sich alle folgenden
 * Prüfsummen, auch wenn der Zustand selbst wieder konvergiert. Nur so ist die Binärsuche korrekt.</p>
 *
 * <p>Eine <i>Prüfschritt</i> ist genau ein Vergleich zweier gespeicherter Prüfsummen. Gesucht wird über
 * {@code n + 1} mögliche Ergebnisse (Tick {@code 0..n-1} oder „keine Abweichung“), also höchstens
 * {@code ceil(log2(n + 1))} Schritte: bei 100.000 Ticks sind das 17, inklusive der Erkennung, ob überhaupt eine
 * Abweichung vorliegt.</p>
 */
public final class DesyncBisector {

    /** Datei-Magic {@code VCKL}. */
    private static final int MAGIC = 0x56434B4C;
    /** Obergrenze für Ticks in gelesenen Dateien (rund 77 Stunden bei 60 Hz). */
    public static final int MAX_TICKS = 1 << 24;

    private DesyncBisector() {
    }

    /** Fortlaufendes Protokoll verketteter Tick-Prüfsummen. Nicht thread-sicher. */
    public static final class ChecksumLog {
        private long[] chain = new long[1024];
        private int size;

        /** Erzeugt ein leeres Protokoll. */
        public ChecksumLog() {
        }

        /**
         * Hängt den Zustands-Hash des nächsten Ticks an.
         *
         * @param stateHash Hash des Simulationszustands nach dem Tick
         */
        public void append(long stateHash) {
            if (size == chain.length) {
                chain = Arrays.copyOf(chain, size * 2);
            }
            long previous = size == 0 ? 0xCBF29CE484222325L : chain[size - 1];
            chain[size++] = mix(previous * 0x100000001B3L + stateHash);
        }

        /**
         * Liefert die Zahl protokollierter Ticks.
         *
         * @return Tick-Anzahl
         */
        public int size() {
            return size;
        }

        /**
         * Liefert die verkettete Prüfsumme eines Ticks.
         *
         * @param tick Tick ab 0
         * @return Prüfsumme
         */
        public long checksum(int tick) {
            Objects.checkIndex(tick, size);
            return chain[tick];
        }

        /**
         * Speichert das Protokoll binär.
         *
         * @param out Ziel
         * @throws IOException bei Schreibfehlern
         */
        public void writeTo(OutputStream out) throws IOException {
            DataOutputStream data = new DataOutputStream(new BufferedOutputStream(out));
            data.writeInt(MAGIC);
            data.writeInt(size);
            for (int i = 0; i < size; i++) {
                data.writeLong(chain[i]);
            }
            data.flush();
        }

        /**
         * Liest ein gespeichertes Protokoll.
         *
         * @param in Quelle
         * @return Protokoll
         * @throws IOException bei falschem Format, zu vielen Ticks oder abgeschnittener Datei
         */
        public static ChecksumLog readFrom(InputStream in) throws IOException {
            DataInputStream data = new DataInputStream(new BufferedInputStream(in));
            if (data.readInt() != MAGIC) {
                throw new IOException("Keine Prüfsummen-Logdatei");
            }
            int count = data.readInt();
            if (count < 0 || count > MAX_TICKS) {
                throw new IOException("Ungültige Tick-Anzahl: " + count);
            }
            ChecksumLog log = new ChecksumLog();
            for (int i = 0; i < count; i++) {
                if (i == log.chain.length) {
                    log.chain = Arrays.copyOf(log.chain, i * 2);
                }
                log.chain[i] = data.readLong();
                log.size = i + 1;
            }
            return log;
        }

        private static long mix(long value) {
            long h = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
            h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
            return h ^ (h >>> 31);
        }
    }

    /**
     * Ergebnis der Suche.
     *
     * @param firstDivergentTick erster abweichender Tick (ab 0), leer wenn beide Logs identisch sind; bei
     *                           unterschiedlicher Länge ohne Abweichung der erste fehlende Tick
     * @param steps              Zahl der Prüfsummen-Vergleiche
     */
    public record Result(OptionalLong firstDivergentTick, int steps) {
    }

    /**
     * Bestimmt den ersten divergenten Tick.
     *
     * @param left  erstes Protokoll
     * @param right zweites Protokoll
     * @return Tick und Zahl der Prüfschritte
     */
    public static Result bisect(ChecksumLog left, ChecksumLog right) {
        Objects.requireNonNull(left, "left");
        Objects.requireNonNull(right, "right");
        int common = Math.min(left.size(), right.size());
        int low = 0;
        int high = common;
        int steps = 0;
        while (low < high) {
            int mid = (low + high) >>> 1;
            steps++;
            if (left.checksum(mid) != right.checksum(mid)) {
                high = mid;
            } else {
                low = mid + 1;
            }
        }
        boolean found = low < common || left.size() != right.size();
        return new Result(found ? OptionalLong.of(low) : OptionalLong.empty(), steps);
    }
}
