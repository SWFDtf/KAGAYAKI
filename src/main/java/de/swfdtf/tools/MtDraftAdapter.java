package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Vorübersetzung über ein OpenAI-kompatibles Backend ({@code #2733}). Glossarbegriffe gehen mit der Anfrage mit;
 * jede Antwort ist ein ungeprüfter Entwurf. Gesendet wird nur an die ausdrücklich angegebene Adresse.
 */
public final class MtDraftAdapter {

    private static final Pattern TAG = Pattern.compile("\\{[^{}]*}|\\[[^\\[\\]]*]");

    /**
     * Ein Entwurf.
     *
     * @param source Quelltext
     * @param translation Vorschlag des Backends
     * @param problems verlorene Tags oder Glossarbegriffe
     */
    public record Draft(String source, String translation, List<String> problems) {

        /**
         * Entwürfe sind nie geprüft.
         *
         * @return {@code unreviewed}
         */
        public String status() {
            return "unreviewed";
        }
    }

    private final URI endpoint;
    private final String model;
    private final String apiKey;
    private final TbxGlossary glossary;

    /**
     * Erzeugt den Adapter.
     *
     * @param endpoint Chat-Completions-Adresse, lokal oder beim Anbieter
     * @param model Modellname
     * @param apiKey Schlüssel oder {@code null} für lokale Backends; er erscheint in keiner Meldung
     * @param glossary Glossar oder {@code null}
     */
    public MtDraftAdapter(URI endpoint, String model, String apiKey, TbxGlossary glossary) {
        this.endpoint = java.util.Objects.requireNonNull(endpoint, "endpoint");
        this.model = java.util.Objects.requireNonNull(model, "model");
        this.apiKey = apiKey;
        this.glossary = glossary;
    }

    /** Glossarbegriffe, deren Quellbegriff im Text vorkommt. */
    static Map<String, String> terms(TbxGlossary glossary, String text, String from, String to) {
        Map<String, String> result = new LinkedHashMap<>();
        if (glossary == null) {
            return result;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (TbxGlossary.Entry entry : glossary.entries()) {
            String target = entry.languages().stream().filter(set -> set.language().startsWith(to))
                    .flatMap(set -> set.terms().stream()).filter(term -> !term.forbidden())
                    .map(TbxGlossary.Term::text).findFirst().orElse(null);
            if (target != null) {
                entry.languages().stream().filter(set -> set.language().startsWith(from))
                        .flatMap(set -> set.terms().stream())
                        .filter(term -> lower.contains(term.text().toLowerCase(Locale.ROOT)))
                        .findFirst().ifPresent(term -> result.put(term.text(), target));
            }
        }
        return result;
    }

    /**
     * Übersetzt eine Zeile als Entwurf.
     *
     * @param text Quelltext
     * @param from Quellsprache, z. B. {@code de}
     * @param to Zielsprache, z. B. {@code en}
     * @return Entwurf mit Prüfhinweisen
     * @throws IOException bei Netzfehlern oder unbrauchbarer Antwort
     */
    public Draft draft(String text, String from, String to) throws IOException {
        Map<String, String> terms = terms(glossary, text, from, to);
        StringBuilder system = new StringBuilder("Translate from " + from + " to " + to
                + ". Keep every tag in {} and [] unchanged. Answer with the translation only.");
        terms.forEach((source, target) -> system.append("\nUse \"").append(target).append("\" for \"")
                .append(source).append("\"."));
        JsonArray messages = new JsonArray();
        messages.add(message("system", system.toString()));
        messages.add(message("user", text));
        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.add("messages", messages);
        HttpRequest.Builder request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()));
        if (apiKey != null) {
            request.header("Authorization", "Bearer " + apiKey);
        }
        String translation;
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IOException("Übersetzungsdienst antwortet mit " + response.statusCode());
            }
            translation = JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonArray("choices").get(0)
                    .getAsJsonObject().getAsJsonObject("message").get("content").getAsString().strip();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Übersetzung unterbrochen", ex);
        } catch (RuntimeException ex) {
            throw new IOException("Antwort des Übersetzungsdienstes ist unbrauchbar", ex);
        }
        List<String> problems = new ArrayList<>();
        Matcher tags = TAG.matcher(text);
        while (tags.find()) {
            if (!translation.contains(tags.group())) {
                problems.add("Tag fehlt: " + tags.group());
            }
        }
        for (String target : terms.values()) {
            if (!translation.toLowerCase(Locale.ROOT).contains(target.toLowerCase(Locale.ROOT))) {
                problems.add("Glossarbegriff fehlt: " + target);
            }
        }
        return new Draft(text, translation, problems);
    }

    private static JsonObject message(String role, String content) {
        JsonObject message = new JsonObject();
        message.addProperty("role", role);
        message.addProperty("content", content);
        return message;
    }

    /**
     * Vorlage für {@code tl/}: jeder Eintrag ist als {@code # mt-draft unreviewed} markiert.
     *
     * @param language Name des {@code translate}-Blocks
     * @param drafts Entwürfe
     * @return vJava-Quelltext
     */
    public static String toVjava(String language, List<Draft> drafts) {
        StringBuilder out = new StringBuilder("translate " + language + " strings:\n");
        for (Draft draft : drafts) {
            out.append("    # mt-draft ").append(draft.status());
            if (!draft.problems().isEmpty()) {
                out.append(": ").append(String.join("; ", draft.problems()).replaceAll("\\R", " "));
            }
            out.append("\n    old ").append(LocDeltaPackager.quote(draft.source()))
                    .append("\n    new ").append(LocDeltaPackager.quote(draft.translation())).append('\n');
        }
        return out.toString();
    }
}
