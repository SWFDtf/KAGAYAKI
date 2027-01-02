package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Meldet nach einem CI-Lauf neue unübersetzte Wörter je Sprache an einen Discord-kompatiblen Webhook
 * ({@code #2768}).
 */
public final class LocCiNotifier {

    /** Umgebungsvariable mit der Webhook-Adresse; sie steht nie in Projektdateien oder Meldungen. */
    public static final String WEBHOOK_VARIABLE = "LOC_WEBHOOK_URL";

    /**
     * Stand einer Sprache.
     *
     * @param language Sprache
     * @param newWords Quellwörter neuer oder geänderter Zeilen ohne Übersetzung
     * @param coverage übersetzter Anteil aller Quellwörter im neuen Stand, 0 bis 1
     */
    public record Delta(String language, int newWords, double coverage) {
    }

    private LocCiNotifier() {
    }

    /**
     * Vergleicht zwei Stände.
     *
     * @param before alter Stand
     * @param after neuer Stand
     * @param languages Sprachen
     * @return je Sprache die neuen unübersetzten Wörter
     */
    public static List<Delta> deltas(VJavaAst.ProjectAst before, VJavaAst.ProjectAst after, List<String> languages) {
        List<Delta> result = new ArrayList<>();
        for (String language : languages) {
            Map<String, String> translated = LocDeltaPackager.translations(after, language);
            List<String> sources = new ArrayList<>();
            after.labels().values().forEach(label -> SayStatements.walk(label.statements(), statement -> {
                if (statement instanceof VJavaAst.SayStatement say) {
                    sources.add(say.text());
                }
            }));
            int total = sources.stream().mapToInt(LocCiNotifier::words).sum();
            int done = sources.stream().filter(translated::containsKey).mapToInt(LocCiNotifier::words).sum();
            // Die Übersetzung wird unter dem Quelltext mit Tags geführt, das Delta kennt nur den Klartext.
            Set<String> covered = translated.keySet().stream()
                    .map(ScriptWordCountAnalyzer::stripRichTextTags).collect(Collectors.toSet());
            int added = LocDeltaPackager.delta(before, after, language).stream()
                    .filter(e -> !covered.contains(e.source())).mapToInt(e -> words(e.source())).sum();
            result.add(new Delta(language, added, total == 0 ? 1 : (double) done / total));
        }
        return result;
    }

    private static int words(String text) {
        return TranslationWordCounter.words(text, Locale.GERMAN);
    }

    /**
     * Webhook-Nachricht mit einem Embed und je Sprache einem Feld.
     *
     * @param deltas Stände
     * @return JSON
     */
    public static String toJson(List<Delta> deltas) {
        return "{\"embeds\": [{\"title\": \"Neue unübersetzte Wörter\", \"fields\": ["
                + deltas.stream().map(d -> "{\"name\": " + LocDeltaPackager.quote(d.language()) + ", \"value\": "
                        + LocDeltaPackager.quote(String.format(Locale.ROOT, "+%d Wörter, Abdeckung %.1f %%",
                                d.newWords(), d.coverage() * 100)) + ", \"inline\": true}")
                        .collect(Collectors.joining(", "))
                + "]}]}";
    }

    /**
     * Sendet die Meldung, wenn es neue unübersetzte Wörter gibt.
     *
     * @param webhook Adresse
     * @param deltas Stände
     * @return {@code true}, wenn gesendet wurde
     * @throws IOException bei Netzfehlern oder Ablehnung; die Meldung nennt die Adresse nicht
     */
    public static boolean send(URI webhook, List<Delta> deltas) throws IOException {
        if (deltas.stream().allMatch(d -> d.newWords() == 0)) {
            return false;
        }
        HttpRequest request = HttpRequest.newBuilder(webhook).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(toJson(deltas))).build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status / 100 != 2) {
                throw new IOException("Webhook antwortet mit " + status);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Webhook unterbrochen", ex);
        }
        return true;
    }

    /**
     * {@code <projekt> <alte-revision> <sprache>...}; die Adresse kommt aus {@value #WEBHOOK_VARIABLE}.
     *
     * @param args Argumente
     * @throws IOException bei Fehlern
     */
    public static void main(String[] args) throws IOException {
        String webhook = System.getenv(WEBHOOK_VARIABLE);
        if (args.length < 3 || webhook == null) {
            throw new IllegalArgumentException("Aufruf: <projekt> <revision> <sprache>... mit " + WEBHOOK_VARIABLE);
        }
        Path project = Path.of(args[0]);
        Path work = Files.createTempDirectory("locci");
        send(URI.create(webhook), deltas(LocDeltaPackager.scanRevision(project, args[1], work),
                ProjectScanner.scan(project), List.of(args).subList(2, args.length)));
    }
}
