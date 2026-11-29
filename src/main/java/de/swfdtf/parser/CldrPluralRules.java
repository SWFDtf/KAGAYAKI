package de.swfdtf.parser;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * CLDR-Pluralregeln (Kardinal- und Ordinalzahlen) als kompilierter AST ({@code #2623}).
 *
 * <p>Die Regeln liegen im CLDR-Regelsyntax-Format ({@code plurals.xml}/{@code ordinals.xml}, Stand CLDR 44) vor
 * und werden beim Laden in einen unveränderlichen Ausdrucksbaum ({@link Condition}) übersetzt. Unterstützt werden
 * die Operanden {@code n i v w f t e c}, Modulo, Bereiche, Wertlisten sowie {@code and}/{@code or}.
 * Enthaltene Sprachen: {@code en de pl ru ar ja zh fr ga cy he vi} (zusätzlich {@code es it pt nl ko}).</p>
 */
public final class CldrPluralRules {

    /** CLDR-Pluralkategorien. */
    public enum Category {
        /** {@code zero}. */
        ZERO,
        /** {@code one}. */
        ONE,
        /** {@code two}. */
        TWO,
        /** {@code few}. */
        FEW,
        /** {@code many}. */
        MANY,
        /** {@code other}. */
        OTHER;

        /**
         * Liefert das CLDR-Schlüsselwort.
         *
         * @return Schlüsselwort in Kleinbuchstaben
         */
        public String keyword() {
            return name().toLowerCase(Locale.ROOT);
        }

        /**
         * Parst ein CLDR-Schlüsselwort.
         *
         * @param keyword Schlüsselwort
         * @return Kategorie
         * @throws IllegalArgumentException bei unbekanntem Schlüsselwort
         */
        public static Category fromKeyword(String keyword) {
            return valueOf(keyword.toUpperCase(Locale.ROOT));
        }
    }

    /**
     * CLDR-Operanden einer Zahl.
     *
     * @param n absoluter Wert
     * @param i ganzzahliger Anteil
     * @param v Anzahl sichtbarer Nachkommastellen (mit Nullen)
     * @param w Anzahl sichtbarer Nachkommastellen (ohne Nullen)
     * @param f sichtbare Nachkommastellen als Ganzzahl (mit Nullen)
     * @param t sichtbare Nachkommastellen als Ganzzahl (ohne Nullen)
     * @param e Exponent der Kompaktdarstellung (hier immer 0)
     */
    public record Operands(double n, long i, int v, int w, long f, long t, int e) {

        /**
         * Bestimmt die Operanden aus einer Dezimalzahl unter Erhalt sichtbarer Nachkommastellen
         * ({@code 1.0} hat {@code v = 1}).
         *
         * @param value Dezimalzahl
         * @return Operanden
         */
        public static Operands of(BigDecimal value) {
            BigDecimal abs = value.abs();
            int scale = Math.max(0, abs.scale());
            BigDecimal normalized = abs.setScale(scale);
            long integer = normalized.toBigInteger().longValue();
            String fraction = scale == 0 ? "" : normalized.toPlainString().substring(
                    normalized.toPlainString().indexOf('.') + 1);
            String trimmed = fraction.replaceAll("0+$", "");
            long f = fraction.isEmpty() ? 0 : Long.parseLong(fraction);
            long t = trimmed.isEmpty() ? 0 : Long.parseLong(trimmed);
            return new Operands(normalized.doubleValue(), integer, fraction.length(), trimmed.length(), f, t, 0);
        }

        /**
         * Bestimmt die Operanden aus einer {@link Number}; Ganzzahltypen haben {@code v = 0}, Gleitkommazahlen werden
         * über ihre kürzeste Dezimaldarstellung ohne überflüssige Nullen interpretiert.
         *
         * @param number Zahl
         * @return Operanden
         */
        public static Operands of(Number number) {
            Objects.requireNonNull(number, "number");
            if (number instanceof BigDecimal bd) {
                return of(bd);
            }
            if (number instanceof Double || number instanceof Float) {
                BigDecimal bd = new BigDecimal(number.toString()).stripTrailingZeros();
                return of(bd.scale() < 0 ? bd.setScale(0) : bd);
            }
            return of(new BigDecimal(number.toString()));
        }

        /**
         * Parst Operanden aus einer Dezimalzeichenkette (z. B. {@code "1.50"}).
         *
         * @param decimal Dezimalzeichenkette
         * @return Operanden
         */
        public static Operands of(String decimal) {
            return of(new BigDecimal(decimal));
        }

        double value(char operand) {
            return switch (operand) {
                case 'n' -> n;
                case 'i' -> i;
                case 'v' -> v;
                case 'w' -> w;
                case 'f' -> f;
                case 't' -> t;
                case 'e', 'c' -> e;
                default -> throw new IllegalArgumentException("Unbekannter Operand: " + operand);
            };
        }
    }

    /** Knoten des kompilierten Regel-AST. */
    public sealed interface Condition permits Or, And, Relation {
        /**
         * Wertet die Bedingung aus.
         *
         * @param operands Operanden
         * @return {@code true}, wenn erfüllt
         */
        boolean test(Operands operands);
    }

    /**
     * Disjunktion.
     *
     * @param terms Teilbedingungen
     */
    public record Or(List<Condition> terms) implements Condition {
        /**
         * Kopiert die Teilbedingungen.
         *
         * @param terms Teilbedingungen
         */
        public Or {
            terms = List.copyOf(terms);
        }

        @Override
        public boolean test(Operands operands) {
            for (Condition c : terms) {
                if (c.test(operands)) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * Konjunktion.
     *
     * @param terms Teilbedingungen
     */
    public record And(List<Condition> terms) implements Condition {
        /**
         * Kopiert die Teilbedingungen.
         *
         * @param terms Teilbedingungen
         */
        public And {
            terms = List.copyOf(terms);
        }

        @Override
        public boolean test(Operands operands) {
            for (Condition c : terms) {
                if (!c.test(operands)) {
                    return false;
                }
            }
            return true;
        }
    }

    /**
     * Relation {@code operand [% modulus] (=|!=) bereiche}.
     *
     * @param operand Operand ({@code n i v w f t e c})
     * @param modulus Modulus oder 0
     * @param negated {@code true} für {@code !=}
     * @param ranges  Bereiche als {@code [von, bis]}
     */
    public record Relation(char operand, long modulus, boolean negated, List<long[]> ranges) implements Condition {
        /**
         * Kopiert die Bereichsliste.
         *
         * @param operand Operand
         * @param modulus Modulus
         * @param negated Negation
         * @param ranges  Bereiche
         */
        public Relation {
            List<long[]> copy = new ArrayList<>();
            for (long[] r : ranges) {
                copy.add(r.clone());
            }
            ranges = Collections.unmodifiableList(copy);
        }

        @Override
        public boolean test(Operands operands) {
            double value = operands.value(operand);
            if (modulus != 0) {
                value = value % modulus;
            }
            boolean inRange = false;
            if (value == Math.rint(value)) {
                for (long[] r : ranges) {
                    if (value >= r[0] && value <= r[1]) {
                        inRange = true;
                        break;
                    }
                }
            }
            return negated != inRange;
        }
    }

    private static final Map<String, String[][]> CARDINAL = new LinkedHashMap<>();
    private static final Map<String, String[][]> ORDINAL = new LinkedHashMap<>();
    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("deutsch", "de"), Map.entry("german", "de"), Map.entry("english", "en"),
            Map.entry("englisch", "en"), Map.entry("polish", "pl"), Map.entry("russian", "ru"),
            Map.entry("arabic", "ar"), Map.entry("japanese", "ja"), Map.entry("chinese", "zh"),
            Map.entry("french", "fr"), Map.entry("irish", "ga"), Map.entry("welsh", "cy"),
            Map.entry("hebrew", "he"), Map.entry("iw", "he"), Map.entry("vietnamese", "vi"),
            Map.entry("spanish", "es"), Map.entry("italian", "it"), Map.entry("portuguese", "pt"),
            Map.entry("dutch", "nl"), Map.entry("korean", "ko")
    );

    static {
        String[][] oneIntegerOnly = {{"one", "i = 1 and v = 0"}};
        CARDINAL.put("en", oneIntegerOnly);
        CARDINAL.put("de", oneIntegerOnly);
        CARDINAL.put("nl", oneIntegerOnly);
        CARDINAL.put("it", new String[][] {{"one", "i = 1 and v = 0"},
            {"many", "e = 0 and i != 0 and i % 1000000 = 0 and v = 0 or e != 0..5"}});
        CARDINAL.put("es", new String[][] {{"one", "n = 1"},
            {"many", "e = 0 and i != 0 and i % 1000000 = 0 and v = 0 or e != 0..5"}});
        CARDINAL.put("pt", new String[][] {{"one", "i = 0..1"},
            {"many", "e = 0 and i != 0 and i % 1000000 = 0 and v = 0 or e != 0..5"}});
        CARDINAL.put("pl", new String[][] {
            {"one", "i = 1 and v = 0"},
            {"few", "v = 0 and i % 10 = 2..4 and i % 100 != 12..14"},
            {"many", "v = 0 and i != 1 and i % 10 = 0..1 or v = 0 and i % 10 = 5..9 or v = 0 and i % 100 = 12..14"}
        });
        CARDINAL.put("ru", new String[][] {
            {"one", "v = 0 and i % 10 = 1 and i % 100 != 11"},
            {"few", "v = 0 and i % 10 = 2..4 and i % 100 != 12..14"},
            {"many", "v = 0 and i % 10 = 0 or v = 0 and i % 10 = 5..9 or v = 0 and i % 100 = 11..14"}
        });
        CARDINAL.put("ar", new String[][] {
            {"zero", "n = 0"}, {"one", "n = 1"}, {"two", "n = 2"}, {"few", "n % 100 = 3..10"},
            {"many", "n % 100 = 11..99"}
        });
        CARDINAL.put("ja", new String[0][]);
        CARDINAL.put("zh", new String[0][]);
        CARDINAL.put("ko", new String[0][]);
        CARDINAL.put("vi", new String[0][]);
        CARDINAL.put("fr", new String[][] {
            {"one", "i = 0,1"},
            {"many", "e = 0 and i != 0 and i % 1000000 = 0 and v = 0 or e != 0..5"}
        });
        CARDINAL.put("ga", new String[][] {
            {"one", "n = 1"}, {"two", "n = 2"}, {"few", "n = 3..6"}, {"many", "n = 7..10"}
        });
        CARDINAL.put("cy", new String[][] {
            {"zero", "n = 0"}, {"one", "n = 1"}, {"two", "n = 2"}, {"few", "n = 3"}, {"many", "n = 6"}
        });
        CARDINAL.put("he", new String[][] {
            {"one", "i = 1 and v = 0 or i = 0 and v != 0"}, {"two", "i = 2 and v = 0"}
        });

        ORDINAL.put("en", new String[][] {
            {"one", "n % 10 = 1 and n % 100 != 11"},
            {"two", "n % 10 = 2 and n % 100 != 12"},
            {"few", "n % 10 = 3 and n % 100 != 13"}
        });
        for (String lang : List.of("de", "pl", "ru", "ar", "ja", "zh", "he", "es", "pt", "nl", "ko")) {
            ORDINAL.put(lang, new String[0][]);
        }
        ORDINAL.put("it", new String[][] {{"many", "n = 11,8,80,800"}});
        ORDINAL.put("fr", new String[][] {{"one", "n = 1"}});
        ORDINAL.put("ga", new String[][] {{"one", "n = 1"}});
        ORDINAL.put("vi", new String[][] {{"one", "n = 1"}});
        ORDINAL.put("cy", new String[][] {
            {"zero", "n = 0,7,8,9"}, {"one", "n = 1"}, {"two", "n = 2"}, {"few", "n = 3,4"}, {"many", "n = 5,6"}
        });
    }

    private final String language;
    private final boolean ordinal;
    private final Map<Category, Condition> rules;

    private CldrPluralRules(String language, boolean ordinal, Map<Category, Condition> rules) {
        this.language = language;
        this.ordinal = ordinal;
        this.rules = rules;
    }

    /**
     * Liefert die Regeln einer Sprache.
     *
     * @param language BCP-47-Sprachcode, {@link Locale}-Tag oder Engine-Sprachname (z. B. {@code deutsch})
     * @param ordinal  {@code true} für Ordinalregeln ({@code selectordinal})
     * @return kompilierte Regeln
     * @throws IllegalArgumentException wenn die Sprache nicht unterstützt wird
     */
    public static CldrPluralRules forLanguage(String language, boolean ordinal) {
        String key = normalizeLanguage(language);
        String[][] source = (ordinal ? ORDINAL : CARDINAL).get(key);
        if (source == null) {
            throw new IllegalArgumentException("Keine CLDR-Pluralregeln für Sprache: " + language);
        }
        Map<Category, Condition> compiled = new LinkedHashMap<>();
        for (String[] rule : source) {
            compiled.put(Category.fromKeyword(rule[0]), compile(rule[1]));
        }
        return new CldrPluralRules(key, ordinal, Collections.unmodifiableMap(compiled));
    }

    /**
     * Normalisiert einen Sprachbezeichner auf den CLDR-Sprachcode.
     *
     * @param language Bezeichner
     * @return Sprachcode
     */
    public static String normalizeLanguage(String language) {
        Objects.requireNonNull(language, "language");
        String lower = language.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        String alias = ALIASES.get(lower);
        if (alias != null) {
            return alias;
        }
        int dash = lower.indexOf('-');
        String base = dash > 0 ? lower.substring(0, dash) : lower;
        return ALIASES.getOrDefault(base, base);
    }

    /**
     * Liefert alle unterstützten Sprachcodes.
     *
     * @return sortierte Sprachcodes
     */
    public static Set<String> supportedLanguages() {
        return Collections.unmodifiableSet(new TreeSet<>(CARDINAL.keySet()));
    }

    /**
     * Kompiliert eine CLDR-Regelbedingung.
     *
     * @param rule Regeltext (z. B. {@code "v = 0 and i % 10 = 2..4"})
     * @return AST
     * @throws IllegalArgumentException bei Syntaxfehlern
     */
    public static Condition compile(String rule) {
        List<Condition> ors = new ArrayList<>();
        for (String orPart : rule.trim().split("\\s+or\\s+")) {
            List<Condition> ands = new ArrayList<>();
            for (String andPart : orPart.trim().split("\\s+and\\s+")) {
                ands.add(parseRelation(andPart.trim()));
            }
            ors.add(ands.size() == 1 ? ands.get(0) : new And(ands));
        }
        return ors.size() == 1 ? ors.get(0) : new Or(ors);
    }

    private static Relation parseRelation(String text) {
        boolean negated = text.contains("!=");
        String[] sides = text.split(negated ? "!=" : "=", 2);
        if (sides.length != 2) {
            throw new IllegalArgumentException("Ungültige Relation: " + text);
        }
        String expr = sides[0].trim();
        long modulus = 0;
        int percent = expr.indexOf('%');
        if (percent >= 0) {
            modulus = Long.parseLong(expr.substring(percent + 1).trim());
            expr = expr.substring(0, percent).trim();
        }
        if (expr.length() != 1 || "nivwftec".indexOf(expr.charAt(0)) < 0) {
            throw new IllegalArgumentException("Unbekannter Operand in Relation: " + text);
        }
        List<long[]> ranges = new ArrayList<>();
        for (String item : sides[1].split(",")) {
            String r = item.trim();
            int dots = r.indexOf("..");
            if (dots >= 0) {
                ranges.add(new long[] {Long.parseLong(r.substring(0, dots).trim()),
                    Long.parseLong(r.substring(dots + 2).trim())});
            } else {
                long v = Long.parseLong(r);
                ranges.add(new long[] {v, v});
            }
        }
        return new Relation(expr.charAt(0), modulus, negated, ranges);
    }

    /**
     * Wählt die Kategorie für Operanden (erste erfüllte Regel, sonst {@link Category#OTHER}).
     *
     * @param operands Operanden
     * @return Kategorie
     */
    public Category select(Operands operands) {
        for (Map.Entry<Category, Condition> e : rules.entrySet()) {
            if (e.getValue().test(operands)) {
                return e.getKey();
            }
        }
        return Category.OTHER;
    }

    /**
     * Wählt die Kategorie für eine Zahl.
     *
     * @param number Zahl
     * @return Kategorie
     */
    public Category select(Number number) {
        return select(Operands.of(number));
    }

    /**
     * Liefert die von dieser Sprache verwendeten Kategorien (inklusive {@link Category#OTHER}).
     *
     * @return Kategorien
     */
    public Set<Category> categories() {
        Set<Category> set = new TreeSet<>(rules.keySet());
        set.add(Category.OTHER);
        return Collections.unmodifiableSet(set);
    }

    /**
     * Liefert den normalisierten Sprachcode.
     *
     * @return Sprachcode
     */
    public String language() {
        return language;
    }

    /**
     * Gibt an, ob es sich um Ordinalregeln handelt.
     *
     * @return {@code true} für Ordinalregeln
     */
    public boolean isOrdinal() {
        return ordinal;
    }

    /**
     * Liefert den kompilierten AST je Kategorie.
     *
     * @return Regeln in Prüfreihenfolge
     */
    public Map<Category, Condition> rules() {
        return rules;
    }
}
