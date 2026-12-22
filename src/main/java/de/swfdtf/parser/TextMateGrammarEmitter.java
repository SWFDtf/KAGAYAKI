package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Erzeugt die TextMate-Grammatik {@code vjava.tmLanguage.json} aus der vJava-Grammatik ({@code #5298}).
 *
 * <p>Schlüsselwörter, Deklarationen, Operatoren, Zahlen und Kommentare stammen aus {@code vjava.ungram}
 * ({@link VJavaGrammarCodegen}); dieser Emitter ergänzt die eingebetteten Sprachen, die sich nicht aus der
 * Wortgrammatik ergeben:</p>
 * <ul>
 *   <li>Strings: Escape-Sequenzen, <code>[[</code>/<code>{{</code>, Interpolation <code>[ausdruck]</code> mit
 *       beliebig verschachtelten Klammern und Strings sowie Inline-Tags <code>{b}</code>,
 *       <code>{color=#f00}</code>, <code>{w=0.5}</code>;</li>
 *   <li>Java: Blöcke <code>@-&gt;{ … }&lt;&lt;</code> binden {@code source.java} ein;</li>
 *   <li>GLSL: ein String oder Textblock nach <code>/*glsl*&#47;</code> bzw. ein String, der mit
 *       {@code #version} beginnt, bindet {@code source.glsl} ein.</li>
 * </ul>
 *
 * <p>Die Muster nutzen nur Konstrukte, die Oniguruma (VS Code, TextMate, GitHub) und {@code java.util.regex}
 * gleich auswerten ({@code \b}, {@code \p{L}}, Lookahead, nicht gierige Quantoren).</p>
 */
public final class TextMateGrammarEmitter {

    /** Szenenname für eingebettetes Java. */
    public static final String JAVA_SCOPE = "source.java";

    /** Szenenname für eingebettetes GLSL. */
    public static final String GLSL_SCOPE = "source.glsl";

    private static final String GLSL_MARKER = "/\\*\\s*glsl\\s*\\*/";

    private TextMateGrammarEmitter() {
    }

    /**
     * Erzeugt {@code vjava.tmLanguage.json} aus dem Text von {@code vjava.ungram}.
     *
     * @param grammarText Inhalt von {@code vjava.ungram}
     * @return JSON-Dokument der TextMate-Grammatik
     * @throws IllegalArgumentException bei Fehlern in der Grammatik
     */
    public static String emit(String grammarText) {
        Objects.requireNonNull(grammarText, "grammarText");
        return VJavaGrammarCodegen.generate(grammarText).get(VJavaGrammarCodegen.TEXTMATE_PATH);
    }

    /**
     * Ersetzt in einem Grammatik-Repository die Regeln {@code java_block} und {@code string} durch Varianten mit
     * eingebetteten Sprachen und ergänzt die Hilfsregeln.
     *
     * @param repository {@code repository}-Abschnitt der TextMate-Grammatik (wird verändert)
     */
    static void embedLanguages(Map<String, Object> repository) {
        repository.put("java_block", javaBlock());
        repository.put("glsl_marked_text_block", glslBlock(GLSL_MARKER + "\\s*(\"\"\")", "\"\"\"", false));
        repository.put("glsl_marked_string", glslBlock(GLSL_MARKER + "\\s*(\")", "\"|$", true));
        repository.put("glsl_version_string", glslBlock("(\")(?=#version)", "\"|$", true));

        // Hex-Farbliteral als Argument: '#' nach '(', ',' oder '=' ist kein Kommentar (wie im CST-Lexer).
        repository.put("color", obj(
                "match", "([(,=])(\\s*)(#(?:[0-9A-Fa-f]{8}|[0-9A-Fa-f]{6}|[0-9A-Fa-f]{3,4})(?![\\p{L}\\p{N}_]))",
                "captures", obj(
                        "1", obj("name", "keyword.operator.vjava"),
                        "3", obj("name", "constant.numeric.color.vjava"))));

        List<Object> stringBody = List.of(
                include("#string_escape"), include("#interpolation"), include("#markup_tag"));
        repository.put("string", obj("patterns", List.of(
                quoted("string.quoted.double.vjava", "\"", stringBody),
                quoted("string.quoted.single.vjava", "'", stringBody))));
        repository.put("string_escape", obj("patterns", List.of(
                obj("name", "constant.character.escape.vjava", "match", "\\[\\[|\\{\\{|\\\\."))));

        List<Object> expression = List.of(include("#string"), include("#interpolation_index"),
                include("#number"), include("#constant"), include("#interpolation_name"), include("#operator"));
        repository.put("interpolation", obj(
                "name", "meta.interpolation.vjava",
                "begin", "\\[",
                "end", "\\]|$",
                "beginCaptures", obj("0", obj("name", "punctuation.section.interpolation.begin.vjava")),
                "endCaptures", obj("0", obj("name", "punctuation.section.interpolation.end.vjava")),
                "patterns", expression));
        repository.put("interpolation_index", obj(
                "name", "meta.index.vjava",
                "begin", "\\[",
                "end", "\\]|$",
                "patterns", expression));
        repository.put("interpolation_name", obj(
                "name", "variable.other.interpolated.vjava",
                "match", "[\\p{L}_][\\p{L}\\p{N}_]*"));
        repository.put("markup_tag", obj(
                "name", "meta.tag.markup.vjava",
                "begin", "(\\{)(/)?([A-Za-z_][A-Za-z0-9_]*)(?=[=}])",
                "end", "\\}|$",
                "beginCaptures", obj(
                        "1", obj("name", "punctuation.definition.tag.begin.vjava"),
                        "2", obj("name", "punctuation.definition.tag.closing.vjava"),
                        "3", obj("name", "entity.name.tag.vjava")),
                "endCaptures", obj("0", obj("name", "punctuation.definition.tag.end.vjava")),
                "patterns", List.of(
                        include("#interpolation"),
                        obj("match", "(=)([^}\\[]*)", "captures", obj(
                                "1", obj("name", "punctuation.separator.key-value.vjava"),
                                "2", obj("name", "string.unquoted.argument.vjava"))))));
    }

    private static Map<String, Object> javaBlock() {
        List<Object> patterns = new ArrayList<>();
        patterns.add(include("#glsl_marked_text_block"));
        patterns.add(include("#glsl_marked_string"));
        patterns.add(include("#glsl_version_string"));
        patterns.add(include(JAVA_SCOPE));
        return obj("name", "meta.embedded.block.java.vjava", "begin", "@->\\{", "end", "\\}<<", "patterns", patterns);
    }

    private static Map<String, Object> glslBlock(String begin, String end, boolean singleLine) {
        List<Object> patterns = new ArrayList<>();
        if (singleLine) {
            patterns.add(obj("name", "constant.character.escape.vjava", "match", "\\\\."));
        }
        patterns.add(include(GLSL_SCOPE));
        return obj(
                "name", "meta.embedded.glsl.vjava",
                "contentName", GLSL_SCOPE,
                "begin", begin,
                "end", end,
                "patterns", patterns);
    }

    private static Map<String, Object> quoted(String name, String quote, List<Object> body) {
        return obj("name", name, "begin", quote, "end", quote + "|$", "patterns", body);
    }

    private static Map<String, Object> include(String target) {
        return obj("include", target);
    }

    private static Map<String, Object> obj(Object... keyValues) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            m.put((String) keyValues[i], keyValues[i + 1]);
        }
        return m;
    }
}
