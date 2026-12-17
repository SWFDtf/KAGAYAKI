package de.swfdtf.ai;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Dialog-Entwurfsassistent ({@code #6036}): schlägt für eine markierte Zeile Umformulierungen oder Fortsetzungen
 * vor. Vorschläge schreiben nichts; erst {@link DialogDraftProposal#confirm()} ändert die Datei.
 *
 * <p>Die Texte liefert ein {@link AiProvider} (eine Variante je Antwortzeile).</p>
 */
public final class DialogDraftAssistant {

    /** Art des Vorschlags. */
    public enum Kind {
        /** Ersetzt die markierte Zeile. */
        ALTERNATIVE,
        /** Fügt nach der markierten Zeile eine neue Zeile derselben Figur ein. */
        CONTINUATION
    }

    private static final int MAX_PROPOSALS = 3;

    private final AiProviderRegistry registry;

    /**
     * Erzeugt den Assistenten.
     *
     * @param registry Zugang zu den Anbietern
     */
    public DialogDraftAssistant(AiProviderRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    /**
     * Holt Vorschläge für eine Zeile.
     *
     * @param file Skriptdatei
     * @param lineNumber markierte Zeile ab 1
     * @param kind Art des Vorschlags
     * @return höchstens drei Vorschläge
     * @throws IOException bei Lese- oder Anbieterfehlern
     * @throws IllegalArgumentException wenn die Zeile keine Dialogzeile ist
     */
    public List<DialogDraftProposal> propose(Path file, int lineNumber, Kind kind) throws IOException {
        String content = Files.readString(file, StandardCharsets.UTF_8);
        DialogueLine line = DialogueLine.parse(content).stream()
                .filter(l -> l.line() == lineNumber)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Keine Dialogzeile: " + lineNumber));
        AiResponse response = registry.generate(new AiRequest(AiCapability.TEXT_GENERATION, line.text(),
                Map.of("task", kind.name().toLowerCase(java.util.Locale.ROOT), "speaker", line.speaker())));
        List<DialogDraftProposal> result = new ArrayList<>();
        for (String raw : response.text().lines().map(String::strip).filter(s -> !s.isEmpty()).toList()) {
            if (result.size() == MAX_PROPOSALS) {
                break;
            }
            result.add(proposal(file, content, line, kind, escape(raw)));
        }
        return result;
    }

    private static DialogDraftProposal proposal(Path file, String content, DialogueLine line, Kind kind, String text) {
        List<String> lines = new ArrayList<>(Arrays.asList(content.split("\n", -1)));
        int index = line.line() - 1;
        String old = lines.get(index);
        String ending = old.endsWith("\r") ? "\r" : "";
        String bare = old.substring(0, old.length() - ending.length());
        String head = bare.substring(0, line.column());
        String tail = bare.substring(line.column() + line.text().length());
        String changed = head + text + tail;
        List<String> diff = new ArrayList<>();
        diff.add("@@ " + file.getFileName() + ", Zeile " + line.line() + " @@");
        if (kind == Kind.ALTERNATIVE) {
            lines.set(index, changed + ending);
            diff.add("- " + bare);
        } else {
            lines.add(index + 1, changed + ending);
            diff.add("  " + bare);
        }
        diff.add("+ " + changed);
        return new DialogDraftProposal(file, content, String.join("\n", lines), diff);
    }

    /** Macht Modelltext zu einem sicheren Zeichenkettenliteral ohne Zeilenumbruch. */
    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
