package de.swfdtf.tools;

import de.swfdtf.parser.IcuMessageCompiler;
import de.swfdtf.parser.IcuMessageExtractor;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.tools.PoPotBridge.PoEntry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Wandelt ein {@code .vjava}-Projekt in PO-Einträge und zurück ({@code #2645}). {@code msgctxt} ist Label plus
 * laufende Nummer, ein Text mit genau einem {@code plural}-Ausdruck wird zu {@code msgid_plural}/{@code msgstr[n]}.
 */
public final class PoProjectExchange {

    private static final String PLURAL_SOURCE = "icu-source: ";

    private record Plural(String argument, String one, String other, Map<String, String> forms) {
    }

    private PoProjectExchange() {
    }

    /**
     * Alle Dialog- und Auswahltexte als PO-Einträge, vorhandene Übersetzungen ausgefüllt.
     *
     * @param project Projekt
     * @param language Name des {@code translate}-Blocks
     * @param code Sprachkürzel für die Pluralformen ({@code de}, {@code en}, {@code pl}, {@code ru}, {@code ar})
     * @return Einträge in Skriptreihenfolge
     */
    public static List<PoEntry> export(VJavaAst.ProjectAst project, String language, String code) {
        Map<String, String> known = new LinkedHashMap<>();
        for (VJavaAst.TranslateBlock block : project.translations()) {
            if (block.language().equals(language)) {
                block.entries().forEach(e -> known.put(e.originalText(), e.translatedText()));
            }
        }
        List<PoEntry> entries = new ArrayList<>();
        for (VJavaAst.LabelNode label : project.labels().values()) {
            collect(label.name(), label.statements(), known, code, new int[1], entries);
        }
        return entries;
    }

    private static void collect(String label, List<VJavaAst.Statement> statements, Map<String, String> known,
                                String code, int[] sequence, List<PoEntry> out) {
        for (VJavaAst.Statement stmt : statements) {
            if (stmt instanceof VJavaAst.SayStatement say) {
                out.add(entry(label + "#" + ++sequence[0], say.text(), known.get(say.text()), code));
            } else if (stmt instanceof VJavaAst.MenuStatement menu) {
                for (VJavaAst.MenuChoice choice : menu.choices()) {
                    out.add(entry(label + "#" + ++sequence[0], choice.text(), known.get(choice.text()), code));
                }
            }
            for (List<VJavaAst.Statement> child : VJavaLinter.childStatementLists(stmt)) {
                collect(label, child, known, code, sequence, out);
            }
        }
    }

    private static PoEntry entry(String context, String source, String translation, String code) {
        Plural plural = plural(source);
        if (plural == null) {
            return new PoEntry(context, source, null, List.of(translation == null ? "" : translation), "");
        }
        Plural translated = translation == null ? null : plural(translation);
        List<String> forms = new ArrayList<>();
        for (String category : categories(code)) {
            forms.add(translated == null ? ""
                    : translated.forms().getOrDefault(category, translated.other()));
        }
        return new PoEntry(context, plural.one(), plural.other(), forms,
                PLURAL_SOURCE + plural.argument() + " " + source.replace("\\", "\\\\").replace("\n", "\\n"));
    }

    /** Zerlegt einen Text mit genau einem einfachen Plural-Ausdruck, sonst {@code null}. */
    private static Plural plural(String text) {
        List<IcuMessageExtractor.Expression> expressions = IcuMessageExtractor.findExpressions(text);
        if (expressions.size() != 1) {
            return null;
        }
        String expression = expressions.get(0).text();
        try {
            if (!(IcuMessageCompiler.compile(expression, Locale.ENGLISH).nodes().get(0)
                    instanceof IcuMessageCompiler.PluralArg p) || p.ordinal() || !p.exact().isEmpty()
                    || p.offset().signum() != 0 || p.cases().values().stream().flatMap(List::stream).anyMatch(
                            n -> n instanceof IcuMessageCompiler.PluralArg
                                    || n instanceof IcuMessageCompiler.SelectArg)) {
                return null;
            }
            String before = text.substring(0, expressions.get(0).start());
            String after = text.substring(expressions.get(0).end());
            // "#" neben dem Plural würde in den Zweigen zur Zahl; dann bleibt der Text als Ganzes.
            if ((before + after).replaceAll("\\{[^{}]*}", "").contains("#")) {
                return null;
            }
            Map<String, String> forms = new LinkedHashMap<>();
            p.cases().forEach((category, body) ->
                    forms.put(category, before + IcuMessageExtractor.renderPlain(body) + after));
            String other = forms.get("other");
            return new Plural(p.name(), forms.getOrDefault("one", other), other, forms);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private static List<String> categories(String code) {
        return switch (code) {
            case "pl", "ru" -> List.of("one", "few", "many");
            case "ar" -> List.of("zero", "one", "two", "few", "many", "other");
            default -> List.of("one", "other");
        };
    }

    /**
     * Baut aus ausgefüllten Einträgen eine {@code translate <language> strings:}-Datei.
     *
     * @param entries Einträge, leere Übersetzungen werden übersprungen
     * @param language Name des {@code translate}-Blocks
     * @param code Sprachkürzel
     * @return {@code .vjava}-Text
     */
    public static String toVJava(List<PoEntry> entries, String language, String code) {
        Map<String, String> pairs = new LinkedHashMap<>();
        for (PoEntry entry : entries) {
            if (entry.msgstr().stream().anyMatch(String::isEmpty)) {
                continue;
            }
            if (entry.msgidPlural() == null) {
                pairs.put(entry.msgid(), entry.msgstr().get(0));
                continue;
            }
            String comment = entry.translatorComment().lines().filter(l -> l.startsWith(PLURAL_SOURCE)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Plural ohne icu-source: " + entry.msgid()))
                    .substring(PLURAL_SOURCE.length());
            int space = comment.indexOf(' ');
            StringBuilder icu = new StringBuilder("{").append(comment, 0, space).append(", plural,");
            List<String> categories = categories(code);
            for (int i = 0; i < categories.size(); i++) {
                icu.append(' ').append(categories.get(i)).append(" {").append(entry.msgstr().get(i)).append('}');
            }
            if (!categories.contains("other")) {
                icu.append(" other {").append(entry.msgstr().get(categories.size() - 1)).append('}');
            }
            pairs.put(unescape(comment.substring(space + 1)), icu.append('}').toString());
        }
        StringBuilder out = new StringBuilder("translate ").append(language).append(" strings:\n");
        pairs.forEach((source, target) -> out.append("    old \"").append(PoPotBridge.escape(source))
                .append("\"\n    new \"").append(PoPotBridge.escape(target)).append("\"\n"));
        return out.toString();
    }

    private static String unescape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                char next = text.charAt(++i);
                out.append(next == 'n' ? '\n' : next);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
