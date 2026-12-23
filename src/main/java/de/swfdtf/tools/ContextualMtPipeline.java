package de.swfdtf.tools;

import de.swfdtf.ai.AiCapability;
import de.swfdtf.ai.AiProviderRegistry;
import de.swfdtf.ai.AiRequest;
import de.swfdtf.ai.AiResponse;
import de.swfdtf.ai.TranslationGlossary;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Übersetzt alle Dialogzeilen eines Projekts mit Charakterkontext und Glossar über einen KI-Anbieter und markiert
 * unsichere Stellen ({@code #5413}).
 *
 * <p>Glossarbegriffe (ganze Wörter, ohne Rücksicht auf Groß- und Kleinschreibung, keine Beugungsformen) werden vor
 * dem Modell durch Platzhalter ersetzt und danach durch die Glossar-Übersetzung. Damit ist jede Fundstelle
 * unabhängig vom Modell einheitlich übersetzt: verliert oder verdoppelt das Modell einen Platzhalter, gilt nach
 * zwei Versuchen der Quelltext mit ersetzten Glossarbegriffen als Entwurf und wird markiert. Variablen
 * ({@code [name]}) und Text-Tags ({@code {b}}) werden ebenso geschützt.</p>
 */
public final class ContextualMtPipeline {

    private static final Pattern MARKUP = Pattern.compile("\\[[^\\[\\]]*]|\\{[^{}]*}");
    private static final Pattern PLACEHOLDER = Pattern.compile("⟦(\\d+)⟧");
    private static final int CONTEXT_LINES = 3;

    /** Grund einer Markierung. */
    public enum Flag {
        /** Das Modell hat Platzhalter verändert; der Entwurf ist nicht übersetzt. */
        PLACEHOLDERS_LOST,
        /** Die Ausgabe entspricht dem Quelltext. */
        UNCHANGED,
        /** Die Länge weicht um mehr als den Faktor zwei ab. */
        LENGTH_MISMATCH,
        /** Das Modell hat die Stelle selbst mit {@code [?]} als unsicher gekennzeichnet. */
        MODEL_UNSURE
    }

    /**
     * Übersetzte Zeile.
     *
     * @param sourceFile Skriptdatei
     * @param line       Zeile
     * @param speaker    Anzeigename des Sprechers oder {@code null}
     * @param source     Quelltext
     * @param target     Übersetzung
     * @param flags      Markierungen; leer heißt unauffällig
     */
    public record Line(String sourceFile, int line, String speaker, String source, String target, List<Flag> flags) {
    }

    private final AiProviderRegistry registry;
    private final Pattern terms;
    private final Map<String, String> byLowerCase = new LinkedHashMap<>();

    /**
     * Erzeugt die Pipeline.
     *
     * @param registry KI-Anbieter
     * @param glossary Begriffe und ihre festen Übersetzungen
     */
    public ContextualMtPipeline(AiProviderRegistry registry, TranslationGlossary glossary) {
        this.registry = Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(glossary, "glossary");
        glossary.terms().forEach((k, v) -> byLowerCase.put(k.toLowerCase(Locale.ROOT), v));
        List<String> sources = new ArrayList<>(glossary.terms().keySet());
        sources.sort(Comparator.comparingInt(String::length).reversed().thenComparing(Comparator.naturalOrder()));
        StringBuilder alternatives = new StringBuilder();
        sources.forEach(t -> alternatives.append(alternatives.isEmpty() ? "" : "|").append(Pattern.quote(t)));
        this.terms = sources.isEmpty() ? null : Pattern.compile(
                "(?<![\\p{L}\\p{N}])(?:" + alternatives + ")(?![\\p{L}\\p{N}])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    /**
     * Übersetzt alle Dialogzeilen.
     *
     * @param project  geladenes Projekt
     * @param language Zielsprache
     * @return Zeilen in Label-Reihenfolge
     * @throws IOException wenn kein Anbieter antworten kann
     */
    public List<Line> translate(VJavaAst.ProjectAst project, String language) throws IOException {
        List<Line> out = new ArrayList<>();
        for (VJavaAst.LabelNode label : project.labels().values()) {
            Deque<String> context = new ArrayDeque<>();
            for (VJavaAst.SayStatement say : says(label.statements())) {
                VJavaAst.CharacterDef character = say.speakerId() == null
                        ? null : project.characters().get(say.speakerId());
                String speaker = character != null ? character.displayName() : say.speakerId();
                out.add(translate(say, speaker, String.join("\n", context), language));
                context.add((speaker == null ? "Erzähler" : speaker) + ": " + say.text());
                if (context.size() > CONTEXT_LINES) {
                    context.removeFirst();
                }
            }
        }
        return out;
    }

    private Line translate(VJavaAst.SayStatement say, String speaker, String context, String language)
            throws IOException {
        List<String> restored = new ArrayList<>();
        String masked = mask(say.text(), MARKUP, restored, false);
        if (terms != null) {
            masked = mask(masked, terms, restored, true);
        }
        AiRequest request = new AiRequest(AiCapability.TEXT_GENERATION, masked, Map.of(
                "task", "translate", "language", language, "speaker", speaker == null ? "" : speaker,
                "context", context, "keep", "⟦n⟧"));
        List<Flag> flags = new ArrayList<>();
        String output = null;
        for (int attempt = 0; attempt < 2 && output == null; attempt++) {
            AiResponse response = registry.generate(request);
            String candidate = response.text();
            if (placeholders(candidate).equals(placeholders(masked))) {
                output = candidate;
            }
        }
        if (output == null) {
            flags.add(Flag.PLACEHOLDERS_LOST);
            output = masked;
        } else {
            if (output.contains("[?]")) {
                flags.add(Flag.MODEL_UNSURE);
                output = output.replace("[?]", "").strip();
            }
            if (output.equals(masked)) {
                flags.add(Flag.UNCHANGED);
            }
            if (output.length() > 2 * masked.length() + 8 || 2 * output.length() + 8 < masked.length()) {
                flags.add(Flag.LENGTH_MISMATCH);
            }
        }
        Matcher m = PLACEHOLDER.matcher(output);
        StringBuilder target = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(target, Matcher.quoteReplacement(restored.get(Integer.parseInt(m.group(1)))));
        }
        m.appendTail(target);
        return new Line(say.sourceFile(), say.lineNumber(), speaker, say.text(), target.toString(),
                List.copyOf(flags));
    }

    private String mask(String text, Pattern pattern, List<String> restored, boolean term) {
        Matcher m = pattern.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            restored.add(term ? byLowerCase.get(m.group().toLowerCase(Locale.ROOT)) : m.group());
            m.appendReplacement(out, "⟦" + (restored.size() - 1) + "⟧");
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Sortierte Platzhalterfolge (Reihenfolge darf sich durch die Übersetzung ändern). */
    private static List<String> placeholders(String text) {
        return PLACEHOLDER.matcher(text).results().map(r -> r.group(1)).sorted().toList();
    }

    private static List<VJavaAst.SayStatement> says(List<VJavaAst.Statement> statements) {
        List<VJavaAst.SayStatement> out = new ArrayList<>();
        for (VJavaAst.Statement statement : statements) {
            switch (statement) {
                case VJavaAst.SayStatement s -> out.add(s);
                case VJavaAst.IfStatement s -> s.branches().forEach(b -> out.addAll(says(b.body())));
                case VJavaAst.MenuStatement s -> s.choices().forEach(c -> out.addAll(says(c.body())));
                case VJavaAst.MatchStatement s -> {
                    s.cases().forEach(c -> out.addAll(says(c.body())));
                    if (s.defaultBody() != null) {
                        out.addAll(says(s.defaultBody()));
                    }
                }
                case VJavaAst.WhileStatement s -> out.addAll(says(s.body()));
                case VJavaAst.RepeatStatement s -> out.addAll(says(s.body()));
                case VJavaAst.ParallelStatement s -> out.addAll(says(s.statements()));
                case VJavaAst.RandomStatement s -> s.branches().forEach(b -> out.addAll(says(b.body())));
                default -> {
                }
            }
        }
        return out;
    }
}
