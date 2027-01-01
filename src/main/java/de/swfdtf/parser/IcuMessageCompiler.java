package de.swfdtf.parser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Currency;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Parser und Compiler für ICU-MessageFormat-Muster mit CLDR-Pluralregeln ({@code #2623}).
 *
 * <p>Unterstützt die ICU-Syntax (wie in ICU4J {@code MessageFormat} mit {@code ApostropheMode.DOUBLE_OPTIONAL}):
 * einfache Argumente {@code {name}}, {@code {n, number[, integer|percent|currency|::skeleton|muster]}},
 * {@code {d, date|time[, short|medium|long|full|::skeleton]}}, verschachtelte {@code plural}/{@code selectordinal}
 * (inklusive {@code offset:}, exakten Treffern {@code =n} und {@code #}) und {@code select}. Das Muster wird einmalig
 * (z. B. beim {@code .vjava}-Build) in einen unveränderlichen, typgeprüften Knotenbaum ({@link Node}) übersetzt;
 * {@link CompiledMessage#argumentTypes()} liefert die abgeleitete Typsignatur, {@link CompiledMessage#format(Map)}
 * prüft die Argumenttypen. Hinweis: Es wird kein JVM-Bytecode erzeugt, sondern ein vorab validierter Baum.</p>
 *
 * <p>Number-Skeletons: {@code percent}, {@code currency/XXX}, {@code precision-integer}, {@code .00}/{@code .0#},
 * {@code group-off}, {@code sign-always}, {@code scale/N}. Date-Skeletons werden über
 * {@link DateTimeFormatter#ofLocalizedPattern(String)} (JDK-CLDR-Daten) aufgelöst.</p>
 */
public final class IcuMessageCompiler {

    /** Abgeleiteter Argumenttyp. */
    public enum ArgType {
        /** Beliebiger Wert (über {@link String#valueOf(Object)}). */
        ANY,
        /** Zahl ({@code plural}, {@code selectordinal}, {@code number}). */
        NUMBER,
        /** Datum/Zeit ({@code date}, {@code time}). */
        DATE,
        /** Auswahlschlüssel ({@code select}). */
        SELECT,
        /** Aufzählung ({@code list}). */
        LIST
    }

    /** Knoten des kompilierten Nachrichtenbaums. */
    public sealed interface Node permits Text, SimpleArg, NumberArg, DateArg, PluralArg, SelectArg, Pound, ListArg {
    }

    /**
     * Literaler Text.
     *
     * @param text Text
     */
    public record Text(String text) implements Node {
    }

    /**
     * Einfaches Argument {@code {name}}.
     *
     * @param name Argumentname
     */
    public record SimpleArg(String name) implements Node {
    }

    /**
     * Zahlenargument.
     *
     * @param name  Argumentname
     * @param style Stil ({@code null}, {@code integer}, {@code percent}, {@code currency}, {@code ::skeleton}
     *              oder Muster)
     */
    public record NumberArg(String name, String style) implements Node {
    }

    /**
     * Datums-/Zeitargument.
     *
     * @param name  Argumentname
     * @param time  {@code true} für {@code time}
     * @param style Stil ({@code null}, {@code short}, {@code medium}, {@code long}, {@code full}
     *              oder {@code ::skeleton})
     */
    public record DateArg(String name, boolean time, String style) implements Node {
    }

    /**
     * Plural- bzw. Ordinal-Auswahl.
     *
     * @param name    Argumentname
     * @param ordinal {@code true} für {@code selectordinal}
     * @param offset  Offset
     * @param exact   exakte Fälle ({@code =n})
     * @param cases   Kategorie-Fälle (Schlüsselwort → Nachricht)
     */
    public record PluralArg(String name, boolean ordinal, BigDecimal offset, Map<BigDecimal, List<Node>> exact,
                            Map<String, List<Node>> cases) implements Node {
        /**
         * Kopiert die Fälle.
         *
         * @param name    Argumentname
         * @param ordinal Ordinal
         * @param offset  Offset
         * @param exact   exakte Fälle
         * @param cases   Kategorie-Fälle
         */
        public PluralArg {
            exact = Collections.unmodifiableMap(new LinkedHashMap<>(exact));
            cases = Collections.unmodifiableMap(new LinkedHashMap<>(cases));
        }
    }

    /**
     * Auswahl nach Schlüssel.
     *
     * @param name  Argumentname
     * @param cases Fälle (Schlüssel → Nachricht, muss {@code other} enthalten)
     */
    public record SelectArg(String name, Map<String, List<Node>> cases) implements Node {
        /**
         * Kopiert die Fälle.
         *
         * @param name  Argumentname
         * @param cases Fälle
         */
        public SelectArg {
            cases = Collections.unmodifiableMap(new LinkedHashMap<>(cases));
        }
    }

    /**
     * {@code #}-Platzhalter innerhalb eines Pluralfalls.
     *
     * @param argName Name des umschließenden Pluralarguments
     * @param offset  Offset des umschließenden Pluralarguments
     */
    public record Pound(String argName, BigDecimal offset) implements Node {
    }

    /**
     * Aufzählungsargument ({@code {items, list, and}}).
     *
     * @param name Argumentname
     * @param type {@code and}, {@code or} oder {@code unit}
     */
    public record ListArg(String name, String type) implements Node {
    }

    /** Kompilierte, unveränderliche Nachricht. */
    public static final class CompiledMessage {
        private final String pattern;
        private final Locale locale;
        private final List<Node> nodes;
        private final Map<String, ArgType> argumentTypes;
        private final CldrPluralRules cardinal;
        private final CldrPluralRules ordinal;

        private CompiledMessage(String pattern, Locale locale, List<Node> nodes, Map<String, ArgType> types) {
            this.pattern = pattern;
            this.locale = locale;
            this.nodes = List.copyOf(nodes);
            this.argumentTypes = Collections.unmodifiableMap(types);
            String lang = CldrPluralRules.normalizeLanguage(locale.getLanguage());
            this.cardinal = CldrPluralRules.forLanguage(lang, false);
            this.ordinal = CldrPluralRules.forLanguage(lang, true);
        }

        /**
         * Liefert das Quellmuster.
         *
         * @return Muster
         */
        public String pattern() {
            return pattern;
        }

        /**
         * Liefert die Locale.
         *
         * @return Locale
         */
        public Locale locale() {
            return locale;
        }

        /**
         * Liefert den Wurzel-Knotenbaum.
         *
         * @return Knoten
         */
        public List<Node> nodes() {
            return nodes;
        }

        /**
         * Liefert die abgeleiteten Argumenttypen.
         *
         * @return Name → Typ
         */
        public Map<String, ArgType> argumentTypes() {
            return argumentTypes;
        }

        /**
         * Formatiert die Nachricht.
         *
         * @param args Argumente nach Name
         * @return formatierter Text
         * @throws IllegalArgumentException wenn ein Argument fehlt oder den falschen Typ hat
         */
        public String format(Map<String, ?> args) {
            Objects.requireNonNull(args, "args");
            for (Map.Entry<String, ArgType> e : argumentTypes.entrySet()) {
                Object value = args.get(e.getKey());
                if (value == null) {
                    throw new IllegalArgumentException("Argument fehlt: " + e.getKey());
                }
                if (e.getValue() == ArgType.NUMBER && !(value instanceof Number)) {
                    throw new IllegalArgumentException("Argument " + e.getKey() + " muss eine Zahl sein");
                }
                if (e.getValue() == ArgType.DATE && !(value instanceof TemporalAccessor || value instanceof Date)) {
                    throw new IllegalArgumentException("Argument " + e.getKey() + " muss ein Datum sein");
                }
            }
            StringBuilder sb = new StringBuilder();
            render(nodes, args, null, sb);
            return sb.toString();
        }

        private void render(List<Node> list, Map<String, ?> args, BigDecimal poundValue, StringBuilder sb) {
            for (Node node : list) {
                switch (node) {
                    case Text t -> sb.append(t.text());
                    case SimpleArg a -> {
                        Object v = args.get(a.name());
                        sb.append(v instanceof Number num ? numberFormat(null).format(num) : String.valueOf(v));
                    }
                    case NumberArg a -> sb.append(formatNumber((Number) args.get(a.name()), a.style()));
                    case DateArg a -> sb.append(formatDate(args.get(a.name()), a.time(), a.style()));
                    case ListArg a -> sb.append(IcuListFormat.format(listItems(args.get(a.name())), locale, a.type()));
                    case Pound p -> sb.append(poundValue == null ? "#" : numberFormat(null).format(poundValue));
                    case PluralArg p -> {
                        BigDecimal value = toDecimal((Number) args.get(p.name()));
                        List<Node> chosen = null;
                        for (Map.Entry<BigDecimal, List<Node>> exact : p.exact().entrySet()) {
                            if (exact.getKey().compareTo(value) == 0) {
                                chosen = exact.getValue();
                                break;
                            }
                        }
                        BigDecimal shifted = value.subtract(p.offset());
                        if (chosen == null) {
                            CldrPluralRules rules = p.ordinal() ? ordinal : cardinal;
                            String keyword = rules.select(CldrPluralRules.Operands.of(asShown(shifted))).keyword();
                            chosen = p.cases().getOrDefault(keyword, p.cases().get("other"));
                        }
                        render(chosen, args, shifted, sb);
                    }
                    case SelectArg s -> {
                        String key = String.valueOf(args.get(s.name()));
                        render(s.cases().getOrDefault(key, s.cases().get("other")), args, poundValue, sb);
                    }
                }
            }
        }

        /** Die Kategorie richtet sich wie in ICU4J nach der angezeigten Zahl: {@code 1.0} erscheint als {@code 1}. */
        private static BigDecimal asShown(BigDecimal value) {
            BigDecimal shown = value.setScale(Math.min(value.scale(), 3), RoundingMode.HALF_EVEN).stripTrailingZeros();
            return shown.scale() < 0 ? shown.setScale(0) : shown;
        }

        private static List<String> listItems(Object value) {
            List<String> items = new ArrayList<>();
            if (value instanceof Iterable<?> iterable) {
                iterable.forEach(item -> items.add(String.valueOf(item)));
            } else if (value instanceof Object[] array) {
                for (Object item : array) {
                    items.add(String.valueOf(item));
                }
            } else {
                items.add(String.valueOf(value));
            }
            return items;
        }

        private static BigDecimal toDecimal(Number number) {
            if (number instanceof BigDecimal bd) {
                return bd;
            }
            if (number instanceof Double || number instanceof Float) {
                BigDecimal bd = new BigDecimal(number.toString()).stripTrailingZeros();
                return bd.scale() < 0 ? bd.setScale(0) : bd;
            }
            return new BigDecimal(number.toString());
        }

        private NumberFormat numberFormat(String style) {
            NumberFormat format;
            if (style == null) {
                format = NumberFormat.getInstance(locale);
                format.setMaximumFractionDigits(3);
            } else if ("integer".equals(style)) {
                format = NumberFormat.getIntegerInstance(locale);
            } else if ("percent".equals(style)) {
                format = NumberFormat.getPercentInstance(locale);
            } else if ("currency".equals(style)) {
                format = NumberFormat.getCurrencyInstance(locale);
            } else if (style.startsWith("::")) {
                format = skeletonFormat(style.substring(2).trim());
            } else {
                format = new DecimalFormat(style, DecimalFormatSymbols.getInstance(locale));
            }
            return withCldrDigits(format);
        }

        /**
         * Wie CLDR ab Version 42 und ICU4J: {@code ar} ohne Region schreibt europäische Ziffern. Das JDK 21 hat noch
         * die alten Daten; {@code ar_EG} behält die arabisch-indischen Ziffern.
         */
        private NumberFormat withCldrDigits(NumberFormat format) {
            if ("ar".equals(locale.getLanguage()) && locale.getCountry().isEmpty()
                    && format instanceof DecimalFormat decimal) {
                DecimalFormatSymbols symbols = decimal.getDecimalFormatSymbols();
                symbols.setZeroDigit('0');
                symbols.setDecimalSeparator('.');
                symbols.setGroupingSeparator(',');
                decimal.setDecimalFormatSymbols(symbols);
                decimal.setNegativePrefix(decimal.getNegativePrefix().replace("\u061C", "\u200E"));
            }
            return format;
        }

        private NumberFormat skeletonFormat(String skeleton) {
            NumberFormat format = NumberFormat.getInstance(locale);
            format.setMaximumFractionDigits(6);
            for (String token : skeleton.split("\\s+")) {
                if (token.isEmpty()) {
                    continue;
                }
                if ("percent".equals(token) || "%".equals(token)) {
                    NumberFormat percent = NumberFormat.getPercentInstance(locale);
                    percent.setMaximumFractionDigits(format.getMaximumFractionDigits() == 6 ? 0
                            : format.getMaximumFractionDigits());
                    percent.setMinimumFractionDigits(format.getMinimumFractionDigits());
                    format = percent;
                } else if (token.startsWith("currency/")) {
                    NumberFormat currency = NumberFormat.getCurrencyInstance(locale);
                    currency.setCurrency(Currency.getInstance(token.substring(9)));
                    int decimals = currency.getCurrency().getDefaultFractionDigits();
                    currency.setMinimumFractionDigits(decimals);
                    currency.setMaximumFractionDigits(decimals);
                    format = currency;
                } else if ("precision-integer".equals(token) || ".".equals(token)) {
                    format.setMaximumFractionDigits(0);
                    format.setMinimumFractionDigits(0);
                } else if (token.startsWith(".")) {
                    String digits = token.substring(1);
                    format.setMinimumFractionDigits((int) digits.chars().filter(c -> c == '0').count());
                    format.setMaximumFractionDigits(digits.length());
                } else if ("group-off".equals(token) || ",_".equals(token)) {
                    format.setGroupingUsed(false);
                } else if ("sign-always".equals(token) || "+!".equals(token)) {
                    if (format instanceof DecimalFormat df) {
                        df.setPositivePrefix(df.getNegativePrefix().replace("-", "+")
                                .replace("−", "+"));
                    }
                } else if (token.startsWith("scale/")) {
                    if (format instanceof DecimalFormat df) {
                        df.setMultiplier(Integer.parseInt(token.substring(6)));
                    }
                } else if (token.startsWith("numbering-system/")) {
                    continue;
                } else {
                    throw new IllegalArgumentException("Nicht unterstütztes Number-Skeleton-Token: " + token);
                }
            }
            return format;
        }

        private String formatNumber(Number number, String style) {
            String text = numberFormat(style).format(number instanceof BigDecimal ? number : toDecimal(number));
            return style != null && style.startsWith("::") ? applyNumberingSystem(text, style) : text;
        }

        private static String applyNumberingSystem(String text, String skeleton) {
            String digits = null;
            for (String token : skeleton.substring(2).trim().split("\\s+")) {
                if (token.equals("numbering-system/arab")) {
                    digits = "٠١٢٣٤٥٦٧٨٩";
                } else if (token.equals("numbering-system/jpan")) {
                    digits = "〇一二三四五六七八九";
                } else if (token.startsWith("numbering-system/") && !token.equals("numbering-system/latn")) {
                    throw new IllegalArgumentException("Unbekanntes Ziffernsystem: " + token);
                }
            }
            if (digits == null) {
                return text;
            }
            StringBuilder out = new StringBuilder(text.length());
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                out.append(c >= '0' && c <= '9' ? digits.charAt(c - '0') : c);
            }
            return out.toString();
        }

        private String formatDate(Object value, boolean time, String style) {
            TemporalAccessor temporal = value instanceof Date date
                    ? IcuPlatform.temporal(date) : (TemporalAccessor) value;
            if (temporal instanceof Instant instant) {
                temporal = instant.atZone(ZoneOffset.UTC);
            }
            DateTimeFormatter formatter;
            if (style != null && style.startsWith("::")) {
                formatter = IcuPlatform.skeleton(style.substring(2).trim());
            } else {
                FormatStyle fs = style == null ? FormatStyle.MEDIUM : FormatStyle.valueOf(style.toUpperCase(
                        Locale.ROOT));
                if (time) {
                    formatter = DateTimeFormatter.ofLocalizedTime(fs == FormatStyle.FULL || fs == FormatStyle.LONG
                            ? FormatStyle.MEDIUM : fs);
                } else if (fs == FormatStyle.SHORT && "vi".equals(locale.getLanguage())) {
                    // CLDR ab Version 42, wie ICU4J; das JDK 21 liefert noch das alte Muster.
                    formatter = DateTimeFormatter.ofPattern("d/M/yy");
                } else {
                    formatter = DateTimeFormatter.ofLocalizedDate(fs);
                }
            }
            if (temporal instanceof LocalDate date && time) {
                temporal = date.atStartOfDay();
            }
            if (temporal instanceof LocalTime lt && !time) {
                temporal = lt.atDate(LocalDate.ofEpochDay(0));
            }
            return formatter.withLocale(locale).format(temporal);
        }

        @Override
        public String toString() {
            return "CompiledMessage[" + pattern + "]";
        }
    }

    private final String source;
    private final Map<String, ArgType> types = new LinkedHashMap<>();
    private int pos;

    private IcuMessageCompiler(String source) {
        this.source = source;
    }

    /**
     * Parst und kompiliert ein Muster.
     *
     * @param pattern ICU-MessageFormat-Muster
     * @param locale  Locale für Zahlen, Daten und Pluralregeln
     * @return kompilierte Nachricht
     * @throws IllegalArgumentException bei Syntax- oder Typfehlern (mit Position)
     */
    public static CompiledMessage compile(String pattern, Locale locale) {
        Objects.requireNonNull(pattern, "pattern");
        Objects.requireNonNull(locale, "locale");
        IcuMessageCompiler compiler = new IcuMessageCompiler(pattern);
        List<Node> nodes = compiler.parseMessage(null, null, 0);
        if (compiler.pos < pattern.length()) {
            throw compiler.error("Unerwartetes '}'");
        }
        return new CompiledMessage(pattern, locale, nodes, compiler.types);
    }

    /**
     * Kompiliert alle Muster einer Tabelle (z. B. aller {@code .vjava}-Übersetzungen beim Build) und sammelt Fehler.
     *
     * @param patterns Schlüssel → Muster
     * @param locale   Locale
     * @return Schlüssel → kompilierte Nachricht
     * @throws IllegalArgumentException mit allen Fehlermeldungen, falls mindestens ein Muster ungültig ist
     */
    public static Map<String, CompiledMessage> compileAll(Map<String, String> patterns, Locale locale) {
        Map<String, CompiledMessage> result = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        for (Map.Entry<String, String> e : patterns.entrySet()) {
            try {
                result.put(e.getKey(), compile(e.getValue(), locale));
            } catch (IllegalArgumentException ex) {
                errors.add(e.getKey() + ": " + ex.getMessage());
            }
        }
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }
        return Collections.unmodifiableMap(result);
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message + " an Position " + pos + " in \"" + source + "\"");
    }

    private List<Node> parseMessage(String pluralArg, BigDecimal offset, int depth) {
        List<Node> nodes = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        while (pos < source.length()) {
            char c = source.charAt(pos);
            if (c == '\'') {
                pos++;
                if (pos < source.length() && source.charAt(pos) == '\'') {
                    text.append('\'');
                    pos++;
                } else if (pos < source.length() && isQuotable(source.charAt(pos), pluralArg != null)) {
                    while (pos < source.length()) {
                        char q = source.charAt(pos);
                        if (q == '\'') {
                            if (pos + 1 < source.length() && source.charAt(pos + 1) == '\'') {
                                text.append('\'');
                                pos += 2;
                                continue;
                            }
                            pos++;
                            break;
                        }
                        text.append(q);
                        pos++;
                    }
                } else {
                    text.append('\'');
                }
            } else if (c == '{') {
                flush(text, nodes);
                nodes.add(parseArgument(depth));
            } else if (c == '}') {
                if (depth == 0) {
                    throw error("Unerwartetes '}'");
                }
                break;
            } else if (c == '#' && pluralArg != null) {
                flush(text, nodes);
                nodes.add(new Pound(pluralArg, offset));
                pos++;
            } else {
                text.append(c);
                pos++;
            }
        }
        flush(text, nodes);
        return nodes;
    }

    private static boolean isQuotable(char c, boolean inPlural) {
        return c == '{' || c == '}' || c == '|' || inPlural && c == '#';
    }

    private static void flush(StringBuilder text, List<Node> nodes) {
        if (text.length() > 0) {
            nodes.add(new Text(text.toString()));
            text.setLength(0);
        }
    }

    private void skipWhitespace() {
        while (pos < source.length() && Character.isWhitespace(source.charAt(pos))) {
            pos++;
        }
    }

    private String identifier() {
        skipWhitespace();
        int start = pos;
        while (pos < source.length()) {
            char c = source.charAt(pos);
            if (Character.isWhitespace(c) || c == ',' || c == '{' || c == '}' || c == '\'' || c == '#') {
                break;
            }
            pos++;
        }
        if (start == pos) {
            throw error("Bezeichner erwartet");
        }
        return source.substring(start, pos);
    }

    private void expect(char c) {
        skipWhitespace();
        if (pos >= source.length() || source.charAt(pos) != c) {
            throw error("'" + c + "' erwartet");
        }
        pos++;
    }

    private void declare(String name, ArgType type) {
        ArgType previous = types.get(name);
        if (previous == null || previous == ArgType.ANY) {
            types.put(name, type);
        } else if (type != ArgType.ANY && previous != type) {
            throw error("Argument " + name + " wird als " + previous + " und " + type + " verwendet");
        }
    }

    private Node parseArgument(int depth) {
        expect('{');
        String name = identifier();
        skipWhitespace();
        if (pos < source.length() && source.charAt(pos) == '}') {
            pos++;
            declare(name, ArgType.ANY);
            return new SimpleArg(name);
        }
        expect(',');
        String type = identifier();
        skipWhitespace();
        switch (type) {
            case "number" -> {
                String style = optionalStyle();
                declare(name, ArgType.NUMBER);
                return new NumberArg(name, style);
            }
            case "date", "time" -> {
                String style = optionalStyle();
                if (style != null && !style.startsWith("::")
                        && !Set.of("short", "medium", "long", "full").contains(style)) {
                    throw error("Unbekannter Datumsstil: " + style);
                }
                declare(name, ArgType.DATE);
                return new DateArg(name, "time".equals(type), style);
            }
            case "plural", "selectordinal" -> {
                expect(',');
                declare(name, ArgType.NUMBER);
                return parsePlural(name, "selectordinal".equals(type), depth);
            }
            case "select" -> {
                expect(',');
                declare(name, ArgType.SELECT);
                Map<String, List<Node>> cases = new LinkedHashMap<>();
                skipWhitespace();
                while (pos < source.length() && source.charAt(pos) != '}') {
                    String key = identifier();
                    expect('{');
                    cases.put(key, parseMessage(null, null, depth + 1));
                    expect('}');
                    skipWhitespace();
                }
                expect('}');
                if (!cases.containsKey("other")) {
                    throw error("select ohne 'other'-Fall");
                }
                return new SelectArg(name, cases);
            }
            case "list" -> {
                String style = optionalStyle();
                String kind = style == null ? "and" : style;
                if (!Set.of("and", "or", "unit").contains(kind)) {
                    throw error("Unbekannter Listentyp: " + kind);
                }
                declare(name, ArgType.LIST);
                return new ListArg(name, kind);
            }
            default -> throw error("Unbekannter Argumenttyp: " + type);
        }
    }

    private String optionalStyle() {
        skipWhitespace();
        if (pos < source.length() && source.charAt(pos) == '}') {
            pos++;
            return null;
        }
        expect(',');
        skipWhitespace();
        int start = pos;
        int nesting = 0;
        while (pos < source.length()) {
            char c = source.charAt(pos);
            if (c == '{') {
                nesting++;
            } else if (c == '}') {
                if (nesting == 0) {
                    break;
                }
                nesting--;
            }
            pos++;
        }
        String style = source.substring(start, pos).trim();
        expect('}');
        return style.isEmpty() ? null : style;
    }

    private Node parsePlural(String name, boolean ordinal, int depth) {
        BigDecimal offset = BigDecimal.ZERO;
        Map<BigDecimal, List<Node>> exact = new LinkedHashMap<>();
        Map<String, List<Node>> cases = new LinkedHashMap<>();
        skipWhitespace();
        if (source.startsWith("offset:", pos)) {
            pos += 7;
            skipWhitespace();
            int start = pos;
            while (pos < source.length() && (Character.isDigit(source.charAt(pos)) || source.charAt(pos) == '.')) {
                pos++;
            }
            offset = new BigDecimal(source.substring(start, pos));
        }
        skipWhitespace();
        while (pos < source.length() && source.charAt(pos) != '}') {
            String selector = identifier();
            expect('{');
            List<Node> body = parseMessage(name, offset, depth + 1);
            expect('}');
            if (selector.startsWith("=")) {
                exact.put(new BigDecimal(selector.substring(1)), body);
            } else {
                try {
                    CldrPluralRules.Category.fromKeyword(selector);
                } catch (IllegalArgumentException e) {
                    throw error("Unbekanntes Plural-Schlüsselwort: " + selector);
                }
                cases.put(selector, body);
            }
            skipWhitespace();
        }
        expect('}');
        if (!cases.containsKey("other")) {
            throw error("plural ohne 'other'-Fall");
        }
        return new PluralArg(name, ordinal, offset, exact, cases);
    }
}
