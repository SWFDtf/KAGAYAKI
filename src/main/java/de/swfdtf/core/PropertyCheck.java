package de.swfdtf.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SplittableRandom;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Minimales, abhängigkeitsfreies Property-Based-Testing ({@code #3228}): seed-basierte Generatoren mit wachsender
 * Größe und {@link #forAll(long, int, Gen, Predicate)}, das bei einem Fehlschlag Seed, Versuch und Gegenbeispiel
 * meldet (reproduzierbar mit demselben Seed). Ersetzt {@code jqwik}, ohne eine Bibliothek einzubinden; Shrinking
 * erfolgt nur über die Größe (frühe Versuche sind klein).
 */
public final class PropertyCheck {

    private static final double[] SPECIAL_DOUBLES = {
        0.0, -0.0, 1.0, -1.0, Double.MIN_VALUE, -Double.MIN_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE,
        Double.MIN_NORMAL, 0.1, 1e-300, 1e300, 9007199254740993.0
    };

    private PropertyCheck() {
    }

    /**
     * Generator für Werte vom Typ {@code T}.
     *
     * @param <T> Werttyp
     */
    @FunctionalInterface
    public interface Gen<T> {

        /**
         * Erzeugt einen Wert.
         *
         * @param random Zufallsquelle (deterministisch aus dem Seed)
         * @param size   aktuelle Größe ({@code 0..maxSize}), steuert Länge und Tiefe
         * @return Wert
         */
        T generate(SplittableRandom random, int size);

        /**
         * Bildet erzeugte Werte ab.
         *
         * @param mapper Abbildung
         * @param <R>    Zieltyp
         * @return abgeleiteter Generator
         */
        default <R> Gen<R> map(Function<? super T, ? extends R> mapper) {
            return (random, size) -> mapper.apply(generate(random, size));
        }
    }

    /**
     * Gegenbeispiel einer verletzten Eigenschaft.
     */
    public static final class PropertyFailure extends AssertionError {

        private static final long serialVersionUID = 1L;

        /** Gegenbeispiel (nicht serialisiert). */
        private final transient Object counterexample;

        /** Seed des Laufs. */
        private final long seed;

        /** Fehlgeschlagener Versuch. */
        private final int attempt;

        /**
         * Erzeugt den Fehler.
         *
         * @param seed           Seed des Laufs
         * @param attempt        Versuch (0-basiert)
         * @param counterexample Gegenbeispiel
         * @param cause          Ausnahme der Eigenschaft oder {@code null}
         */
        public PropertyFailure(long seed, int attempt, Object counterexample, Throwable cause) {
            super("Eigenschaft verletzt (seed=" + seed + ", Versuch " + attempt + "): " + counterexample, cause);
            this.seed = seed;
            this.attempt = attempt;
            this.counterexample = counterexample;
        }

        /**
         * Seed zum Reproduzieren.
         *
         * @return Seed
         */
        public long seed() {
            return seed;
        }

        /**
         * Fehlgeschlagener Versuch.
         *
         * @return Versuch (0-basiert)
         */
        public int attempt() {
            return attempt;
        }

        /**
         * Gegenbeispiel.
         *
         * @return Wert
         */
        public Object counterexample() {
            return counterexample;
        }
    }

    /**
     * Prüft eine Eigenschaft für {@code tries} erzeugte Werte; die Größe wächst linear von 0 bis {@code 100}.
     *
     * @param seed     Seed
     * @param tries    Anzahl Versuche (&gt; 0)
     * @param gen      Generator
     * @param property Eigenschaft ({@code false} oder Ausnahme = verletzt)
     * @param <T>      Werttyp
     * @return Anzahl bestandener Versuche ({@code == tries})
     * @throws PropertyFailure beim ersten Gegenbeispiel
     */
    public static <T> int forAll(long seed, int tries, Gen<T> gen, Predicate<? super T> property) {
        if (tries <= 0) {
            throw new IllegalArgumentException("tries muss positiv sein");
        }
        SplittableRandom master = new SplittableRandom(seed);
        for (int i = 0; i < tries; i++) {
            int size = tries == 1 ? 100 : (int) (100L * i / (tries - 1));
            T value = gen.generate(master.split(), size);
            boolean ok;
            try {
                ok = property.test(value);
            } catch (RuntimeException | AssertionError ex) {
                throw new PropertyFailure(seed, i, value, ex);
            }
            if (!ok) {
                throw new PropertyFailure(seed, i, value, null);
            }
        }
        return tries;
    }

    /**
     * Ganzzahlen inkl. Randwerte.
     *
     * @param min Minimum (inklusive)
     * @param max Maximum (inklusive)
     * @return Generator
     */
    public static Gen<Integer> ints(int min, int max) {
        return (r, s) -> {
            return switch (r.nextInt(8)) {
                case 0 -> min;
                case 1 -> max;
                default -> (int) r.nextLong(min, (long) max + 1);
            };
        };
    }

    /**
     * Beliebige {@code long}s mit Randwerten.
     *
     * @return Generator
     */
    public static Gen<Long> longs() {
        return (r, s) -> {
            return switch (r.nextInt(8)) {
                case 0 -> Long.MIN_VALUE;
                case 1 -> Long.MAX_VALUE;
                case 2 -> 0L;
                default -> r.nextLong();
            };
        };
    }

    /**
     * Endliche {@code double}s inkl. {@code -0.0}, Subnormalen und Extremwerten.
     *
     * @return Generator
     */
    public static Gen<Double> finiteDoubles() {
        return (r, s) -> {
            return switch (r.nextInt(4)) {
                case 0 -> SPECIAL_DOUBLES[r.nextInt(SPECIAL_DOUBLES.length)];
                case 1 -> {
                    double bits = Double.longBitsToDouble(r.nextLong());
                    yield Double.isFinite(bits) ? bits : r.nextGaussian();
                }
                default -> r.nextDouble(-1e6, 1e6);
            };
        };
    }

    /**
     * Wahrheitswerte.
     *
     * @return Generator
     */
    public static Gen<Boolean> booleans() {
        return (r, s) -> r.nextBoolean();
    }

    /**
     * Unicode-Zeichenketten (ASCII, Umlaute, Steuerzeichen, CJK, Emoji als Surrogatpaare) mit Länge bis
     * {@code size}.
     *
     * @return Generator
     */
    public static Gen<String> strings() {
        return (r, s) -> {
            int length = r.nextInt(s + 1);
            StringBuilder out = new StringBuilder(length);
            for (int i = 0; i < length; i++) {
                int cp = switch (r.nextInt(6)) {
                    case 0 -> r.nextInt(0x20);
                    case 1 -> 0xC0 + r.nextInt(0x40);
                    case 2 -> 0x4E00 + r.nextInt(0x5000);
                    case 3 -> 0x1F600 + r.nextInt(0x50);
                    default -> 0x20 + r.nextInt(0x5F);
                };
                out.appendCodePoint(cp);
            }
            return out.toString();
        };
    }

    /**
     * Listen mit Länge bis {@code min(size, maxLength)}.
     *
     * @param element   Elementgenerator
     * @param maxLength Maximallänge
     * @param <T>       Elementtyp
     * @return Generator
     */
    public static <T> Gen<List<T>> listOf(Gen<? extends T> element, int maxLength) {
        return (r, s) -> {
            int length = r.nextInt(Math.min(s, maxLength) + 1);
            List<T> out = new ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                out.add(element.generate(r, s));
            }
            return out;
        };
    }

    /**
     * Maps mit eindeutigen Schlüsseln und Größe bis {@code min(size, maxEntries)}.
     *
     * @param key        Schlüsselgenerator
     * @param value      Wertgenerator
     * @param maxEntries Maximalgröße
     * @param <K>        Schlüsseltyp
     * @param <V>        Werttyp
     * @return Generator (Einfügereihenfolge bleibt erhalten)
     */
    public static <K, V> Gen<Map<K, V>> mapOf(Gen<? extends K> key, Gen<? extends V> value, int maxEntries) {
        return (r, s) -> {
            int entries = r.nextInt(Math.min(s, maxEntries) + 1);
            Map<K, V> out = new LinkedHashMap<>();
            for (int i = 0; i < entries; i++) {
                out.put(key.generate(r, s), value.generate(r, s));
            }
            return out;
        };
    }

    /**
     * Wählt gleichverteilt einen der Generatoren.
     *
     * @param gens Generatoren
     * @param <T>  Werttyp
     * @return Generator
     */
    @SafeVarargs
    public static <T> Gen<T> oneOf(Gen<? extends T>... gens) {
        Objects.requireNonNull(gens, "gens");
        return (r, s) -> gens[r.nextInt(gens.length)].generate(r, s);
    }

    /**
     * Generator, der mit Wahrscheinlichkeit 1/{@code oneIn} {@code null} liefert.
     *
     * @param gen   Generator
     * @param oneIn Kehrwert der {@code null}-Wahrscheinlichkeit
     * @param <T>   Werttyp
     * @return Generator
     */
    public static <T> Gen<T> nullable(Gen<T> gen, int oneIn) {
        return (r, s) -> r.nextInt(oneIn) == 0 ? null : gen.generate(r, s);
    }
}
