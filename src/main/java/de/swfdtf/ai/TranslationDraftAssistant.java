package de.swfdtf.ai;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Glossargestützte Übersetzungsentwürfe ({@code #6039}).
 *
 * <p>Glossarbegriffe und Figurennamen werden vor der Anfrage durch Platzhalter ersetzt und danach durch die
 * vorgegebene Übersetzung. Geht ein Platzhalter im Modell verloren, wird einmal neu angefragt und sonst kein
 * Entwurf geliefert. Die Übersetzungsgüte selbst hängt vom angeschlossenen {@link AiProvider} ab.</p>
 */
public final class TranslationDraftAssistant {

    private final AiProviderRegistry registry;

    /**
     * Erzeugt den Assistenten.
     *
     * @param registry Zugang zu den Anbietern
     */
    public TranslationDraftAssistant(AiProviderRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    /**
     * Erzeugt einen Entwurf.
     *
     * @param source Quelltext
     * @param language Zielsprache
     * @param glossary Projektglossar
     * @return Entwurf
     * @throws IOException bei Anbieterfehlern oder wenn das Modell Glossarbegriffe verliert
     */
    public TranslationDraft draft(String source, String language, TranslationGlossary glossary) throws IOException {
        List<String> sources = new ArrayList<>(glossary.terms().keySet());
        sources.sort(Comparator.comparingInt(String::length).reversed().thenComparing(Comparator.naturalOrder()));
        List<String> targets = new ArrayList<>();
        String protectedText = source;
        if (!sources.isEmpty()) {
            StringBuilder regex = new StringBuilder();
            for (String term : sources) {
                regex.append(regex.isEmpty() ? "(" : "|(").append(Pattern.quote(term)).append(')');
            }
            Matcher m = Pattern.compile("(?<![\\p{L}\\p{N}])(?:" + regex + ")(?:es|en|s|n|e)?(?![\\p{L}\\p{N}])",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(source);
            StringBuilder out = new StringBuilder();
            while (m.find()) {
                for (int group = 1; group <= m.groupCount(); group++) {
                    if (m.group(group) != null) {
                        targets.add(glossary.terms().get(sources.get(group - 1)));
                        break;
                    }
                }
                m.appendReplacement(out, Matcher.quoteReplacement(placeholder(targets.size() - 1)));
            }
            m.appendTail(out);
            protectedText = out.toString();
        }
        AiRequest request = new AiRequest(AiCapability.TEXT_GENERATION, protectedText,
                Map.of("task", "translate", "language", language, "keep", "⟦n⟧"));
        for (int attempt = 0; attempt < 2; attempt++) {
            AiResponse response = registry.generate(request);
            String text = restore(response.text(), targets);
            if (text != null) {
                return new TranslationDraft(source, text, language, response.providerId(), response.model());
            }
        }
        throw new IOException("Modell hat Glossarbegriffe nicht erhalten: " + source);
    }

    private static String placeholder(int index) {
        return "⟦" + index + "⟧";
    }

    private static String restore(String translated, List<String> targets) {
        String result = translated;
        for (int i = 0; i < targets.size(); i++) {
            if (!result.contains(placeholder(i))) {
                return null;
            }
            result = result.replace(placeholder(i), targets.get(i));
        }
        return result;
    }
}
