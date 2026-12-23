package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #5402}: Vorschläge halten die im Skript definierten Sprechregeln ein. */
class NarrativeCopilotTest {

    private static final List<String> SPEAKERS = List.of("koenigin_mutter", "stiefmutter", "spiegel",
            "schneewittchen", "jaeger", "zwerg_meister", "zwerge", "prinz");
    private static final int MAX_WORDS = 12;
    private static final String FORBIDDEN = "nicht,und";

    @Test
    void suggestionsRespectSpeechRulesInAtLeastNinetyPercent() throws IOException {
        Map<String, String> sources = demoWithRules();
        NarrativeCopilot copilot = new NarrativeCopilot();
        int requests = 0;
        int answered = 0;
        int total = 0;
        int compliant = 0;
        for (String speaker : SPEAKERS) {
            for (String prefix : List.of("", "Ich ", "Ach, ", "Der ", "Wir ", "O ")) {
                requests++;
                List<NarrativeCopilot.Completion> result =
                        copilot.complete(sources, "    " + speaker + " \"" + prefix, 3);
                answered += result.isEmpty() ? 0 : 1;
                for (NarrativeCopilot.Completion completion : result) {
                    total++;
                    compliant += followsRules(completion.line()) ? 1 : 0;
                    assertEquals(completion.line() + "\"", prefix + completion.insertText());
                }
            }
        }
        String report = String.format(Locale.ROOT, "#5402: %d/%d regelkonform, %d/%d Anfragen beantwortet",
                compliant, total, answered, requests);
        System.out.println(report);
        assertTrue(total >= 50, report);
        assertTrue(compliant >= 0.9 * total, report);
        assertTrue(answered >= 0.6 * requests, report);
    }

    @Test
    void configuredModelIsUsedAndRuleViolationsAreDiscarded() {
        NarrativeCopilot copilot = new NarrativeCopilot();
        copilot.register("fremd", (prefix, lines, count) -> List.of("Du kommst jetzt.", "Kommt Ihr mit uns?",
                "Ihr seid viel zu spät gekommen und das weiß hier wirklich jeder.", "Ihr dürft gehen."));
        String source = "define k = Character(\"K\", speech_model=\"fremd\", speech_max_words=\"6\", "
                + "speech_forbidden=\"du\", speech_required_any=\"Ihr\", speech_endings=\".\")\n";

        List<NarrativeCopilot.Completion> result = copilot.complete(Map.of("a", source), "    k \"", 5);

        assertEquals(List.of("Ihr dürft gehen."), result.stream().map(NarrativeCopilot.Completion::line).toList());
    }

    /** Prüft die Regeln unabhängig von der Implementierung. */
    private static boolean followsRules(String line) {
        List<String> words = Arrays.stream(line.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(word -> !word.isEmpty()).toList();
        return words.size() <= MAX_WORDS && !words.contains("nicht") && !words.contains("und")
                && (line.endsWith(".") || line.endsWith("!") || line.endsWith("?"));
    }

    private static Map<String, String> demoWithRules() throws IOException {
        Map<String, String> sources = new LinkedHashMap<>();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(Path.of("demo/project"))) {
            files = walk.filter(p -> p.toString().endsWith(".vjava") && !p.toString().contains("/tl/")).sorted()
                    .toList();
        }
        Pattern define = Pattern.compile("(?m)^(define \\w+ = Character\\(\".*)\\)\\s*$");
        String rules = ", speech_max_words=\"" + MAX_WORDS + "\", speech_forbidden=\"" + FORBIDDEN
                + "\", speech_endings=\".!?\")";
        List<String> changed = new ArrayList<>();
        for (Path file : files) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            Matcher matcher = define.matcher(source);
            sources.put(file.toUri().toString(), matcher.replaceAll(match -> {
                changed.add(match.group(1));
                return Matcher.quoteReplacement(match.group(1) + rules);
            }));
        }
        assertTrue(changed.size() >= SPEAKERS.size(), "Regeln an den Figuren hinterlegt: " + changed.size());
        return sources;
    }
}
