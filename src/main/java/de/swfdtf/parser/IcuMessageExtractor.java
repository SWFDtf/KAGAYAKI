package de.swfdtf.parser;

import de.swfdtf.parser.IcuMessageCompiler.CompiledMessage;
import de.swfdtf.parser.IcuMessageCompiler.DateArg;
import de.swfdtf.parser.IcuMessageCompiler.Node;
import de.swfdtf.parser.IcuMessageCompiler.NumberArg;
import de.swfdtf.parser.IcuMessageCompiler.PluralArg;
import de.swfdtf.parser.IcuMessageCompiler.Pound;
import de.swfdtf.parser.IcuMessageCompiler.SelectArg;
import de.swfdtf.parser.IcuMessageCompiler.SimpleArg;
import de.swfdtf.parser.IcuMessageCompiler.Text;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Extraktor für ICU-MessageFormat-Konstrukte in Spiel- und Übersetzungstexten ({@code #2648}, {@code #2628}).
 *
 * <p>Findet verschachtelte {@code {n, plural, ...}}-, {@code selectordinal}- und {@code {g, select, ...}}-Ausdrücke
 * in einer Textzeile, zerlegt sie in einzelne Übersetzungs-{@link Slot}s und erzeugt für eine Zielsprache ein
 * leeres {@link #skeleton Gerüst}, das automatisch alle CLDR-Pluralkategorien der Zielsprache enthält (z. B.
 * {@code one few many other} für Polnisch). Exakte Selektoren ({@code =0}), {@code offset:} und alle
 * {@code select}-Schlüssel bleiben erhalten, weil sie sprachunabhängig sind.</p>
 */
public final class IcuMessageExtractor {

    private static final Pattern ICU_HEAD =
            Pattern.compile("\\s*([A-Za-z_][A-Za-z0-9_.]*)\\s*,\\s*(plural|selectordinal|select)\\s*,");

    private IcuMessageExtractor() {
    }

    /** Art eines ICU-Auswahlarguments. */
    public enum Kind {
        /** Kardinalplural. */
        PLURAL,
        /** Ordinalplural. */
        SELECTORDINAL,
        /** Schlüsselauswahl. */
        SELECT
    }

    /**
     * Ein Ausdruck auf oberster Ebene eines Textes.
     *
     * @param start Index der öffnenden Klammer
     * @param end   Index hinter der schließenden Klammer
     * @param text  Ausdruckstext inklusive äußerer Klammern
     */
    public record Expression(int start, int end, String text) {
    }

    /**
     * Von einem Ausdruck referenziertes Auswahlargument.
     *
     * @param name Argumentname
     * @param kind Art
     */
    public record Argument(String name, Kind kind) {
    }

    /**
     * Einzelne zu übersetzende Stelle eines zerlegten Ausdrucks.
     *
     * @param path           Pfad der Fallkette, z. B. {@code gender=female/count:few}
     * @param sourceText     Quelltext des Falls ohne verschachtelte Ausdrücke
     * @param addedForTarget {@code true}, wenn die Kategorie in der Quelle fehlt und für das Ziel ergänzt wurde
     */
    public record Slot(String path, String sourceText, boolean addedForTarget) {
    }

    /**
     * Prüft, ob ein Text mindestens einen ICU-Auswahlausdruck enthält.
     *
     * @param text Text
     * @return {@code true}, wenn vorhanden
     */
    public static boolean containsIcu(String text) {
        return text != null && !findExpressions(text).isEmpty();
    }

    /**
     * Findet alle Ausdrücke auf oberster Ebene; gewöhnliche Formatierungs-Tags (etwa {@code b} in geschweiften
     * Klammern) und doppelte öffnende Klammern als Escape werden übersprungen.
     *
     * @param text Text
     * @return Ausdrücke in Textreihenfolge
     */
    public static List<Expression> findExpressions(String text) {
        Objects.requireNonNull(text, "text must not be null");
        List<Expression> out = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            if (text.charAt(i) != '{') {
                i++;
                continue;
            }
            if (i + 1 < text.length() && text.charAt(i + 1) == '{') {
                i += 2;
                continue;
            }
            int close = matchingBrace(text, i);
            if (close < 0) {
                break;
            }
            if (ICU_HEAD.matcher(text.substring(i + 1, close)).lookingAt()) {
                out.add(new Expression(i, close + 1, text.substring(i, close + 1)));
                i = close + 1;
            } else {
                i++;
            }
        }
        return List.copyOf(out);
    }

    private static int matchingBrace(String text, int open) {
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * Liefert alle (auch verschachtelten) Auswahlargumente eines Ausdrucks.
     *
     * @param expression einzelner Ausdruck
     * @return eindeutige Argumente in Auftrittsreihenfolge
     * @throws IllegalArgumentException bei ungültigem ICU-Muster (z. B. fehlendem {@code other}-Fall)
     */
    public static List<Argument> arguments(String expression) {
        Set<Argument> out = new LinkedHashSet<>();
        collectArguments(IcuMessageCompiler.compile(expression, Locale.ENGLISH).nodes(), out);
        return List.copyOf(out);
    }

    private static void collectArguments(List<Node> nodes, Set<Argument> out) {
        for (Node n : nodes) {
            if (n instanceof PluralArg p) {
                out.add(new Argument(p.name(), p.ordinal() ? Kind.SELECTORDINAL : Kind.PLURAL));
                p.exact().values().forEach(b -> collectArguments(b, out));
                p.cases().values().forEach(b -> collectArguments(b, out));
            } else if (n instanceof SelectArg s) {
                out.add(new Argument(s.name(), Kind.SELECT));
                s.cases().values().forEach(b -> collectArguments(b, out));
            }
        }
    }

    /**
     * Zerlegt alle Ausdrücke eines Textes in Übersetzungs-Slots für die Zielsprache.
     *
     * @param text           Quelltext
     * @param targetLanguage Zielsprache (BCP-47-Code oder Engine-Sprachname)
     * @return Slots in Reihenfolge
     * @throws IllegalArgumentException bei ungültigem ICU-Muster
     */
    public static List<Slot> decompose(String text, String targetLanguage) {
        Objects.requireNonNull(targetLanguage, "targetLanguage must not be null");
        List<Slot> out = new ArrayList<>();
        for (Expression e : findExpressions(text)) {
            collectSlots(IcuMessageCompiler.compile(e.text(), Locale.ENGLISH).nodes(), "", targetLanguage, out);
        }
        return List.copyOf(out);
    }

    private static void collectSlots(List<Node> nodes, String prefix, String lang, List<Slot> out) {
        for (Node n : nodes) {
            if (n instanceof PluralArg p) {
                for (Map.Entry<BigDecimal, List<Node>> e : p.exact().entrySet()) {
                    addSlots(e.getValue(), join(prefix, p.name() + "=" + e.getKey().toPlainString()), false, lang, out);
                }
                for (String cat : categories(p, lang)) {
                    boolean added = !p.cases().containsKey(cat);
                    List<Node> body = added ? p.cases().get("other") : p.cases().get(cat);
                    addSlots(body, join(prefix, p.name() + ":" + cat), added, lang, out);
                }
            } else if (n instanceof SelectArg s) {
                for (Map.Entry<String, List<Node>> e : s.cases().entrySet()) {
                    addSlots(e.getValue(), join(prefix, s.name() + "=" + e.getKey()), false, lang, out);
                }
            }
        }
    }

    private static void addSlots(List<Node> body, String path, boolean added, String lang, List<Slot> out) {
        String own = renderPlain(body);
        boolean nested = body.stream().anyMatch(b -> b instanceof PluralArg || b instanceof SelectArg);
        if (!nested || !own.isBlank()) {
            out.add(new Slot(path, added ? "" : own, added));
        }
        collectSlots(body, path, lang, out);
    }

    private static String join(String prefix, String part) {
        return prefix.isEmpty() ? part : prefix + "/" + part;
    }

    /**
     * Setzt Knoten ohne verschachtelte Auswahl wieder zu Mustertext zusammen.
     *
     * @param nodes Knoten
     * @return Mustertext
     */
    public static String renderPlain(List<Node> nodes) {
        StringBuilder sb = new StringBuilder();
        for (Node n : nodes) {
            switch (n) {
                case Text t -> sb.append(t.text());
                case SimpleArg a -> sb.append('{').append(a.name()).append('}');
                case Pound p -> sb.append('#');
                case NumberArg a -> sb.append('{').append(a.name()).append(", number")
                        .append(a.style() == null ? "" : ", " + a.style()).append('}');
                case DateArg a -> sb.append('{').append(a.name()).append(a.time() ? ", time" : ", date")
                        .append(a.style() == null ? "" : ", " + a.style()).append('}');
                case IcuMessageCompiler.ListArg a -> sb.append('{').append(a.name()).append(", list, ")
                        .append(a.type()).append('}');
                default -> {
                    // verschachtelte Auswahl: eigener Slot
                }
            }
        }
        return sb.toString();
    }

    private static List<String> categories(PluralArg p, String lang) {
        List<String> out = new ArrayList<>();
        try {
            for (CldrPluralRules.Category c : CldrPluralRules.forLanguage(lang, p.ordinal()).categories()) {
                out.add(c.keyword());
            }
        } catch (IllegalArgumentException unsupported) {
            out.addAll(p.cases().keySet());
        }
        return out;
    }

    /**
     * Erzeugt das leere Übersetzungsgerüst eines Textes: jeder Ausdruck wird durch eine Kopie mit leeren Zweigen
     * ersetzt, die alle CLDR-Pluralkategorien der Zielsprache enthält; Text außerhalb der Ausdrücke entfällt.
     *
     * @param text           Quelltext
     * @param targetLanguage Zielsprache (BCP-47-Code oder Engine-Sprachname)
     * @return Gerüst (leer, wenn der Text keinen ICU-Ausdruck enthält)
     * @throws IllegalArgumentException bei ungültigem ICU-Muster
     */
    public static String skeleton(String text, String targetLanguage) {
        Objects.requireNonNull(targetLanguage, "targetLanguage must not be null");
        StringBuilder sb = new StringBuilder();
        for (Expression e : findExpressions(text)) {
            CompiledMessage m = IcuMessageCompiler.compile(e.text(), Locale.ENGLISH);
            sb.append(skeletonOf(m.nodes(), targetLanguage));
        }
        return sb.toString();
    }

    private static String skeletonOf(List<Node> nodes, String lang) {
        StringBuilder sb = new StringBuilder();
        for (Node n : nodes) {
            if (n instanceof PluralArg p) {
                sb.append('{').append(p.name()).append(", ").append(p.ordinal() ? "selectordinal" : "plural")
                        .append(',');
                if (p.offset().signum() != 0) {
                    sb.append(" offset:").append(p.offset().toPlainString());
                }
                for (Map.Entry<BigDecimal, List<Node>> e : p.exact().entrySet()) {
                    sb.append(" =").append(e.getKey().toPlainString()).append(" {")
                            .append(skeletonOf(e.getValue(), lang)).append('}');
                }
                for (String cat : categories(p, lang)) {
                    List<Node> body = p.cases().containsKey(cat) ? p.cases().get(cat) : p.cases().get("other");
                    sb.append(' ').append(cat).append(" {").append(skeletonOf(body, lang)).append('}');
                }
                sb.append('}');
            } else if (n instanceof SelectArg s) {
                sb.append('{').append(s.name()).append(", select,");
                for (Map.Entry<String, List<Node>> e : s.cases().entrySet()) {
                    sb.append(' ').append(e.getKey()).append(" {").append(skeletonOf(e.getValue(), lang))
                            .append('}');
                }
                sb.append('}');
            }
        }
        return sb.toString();
    }
}
