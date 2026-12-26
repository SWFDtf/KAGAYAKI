package de.swfdtf.ui;

import de.swfdtf.state.CodexGlossaryManager;
import de.swfdtf.state.HistoryLog;
import de.swfdtf.state.QuestJournal;
import de.swfdtf.state.QuoteBook;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * CommonMark-Export der freigeschalteten Codex-Einträge, Notizen, Zitate, Quests und des Dialogprotokolls
 * ({@code #2001}) für Lesegeräte und Ausdruck. Überschriften laufen ohne Lücke von Ebene 1 bis 3; Spoiler bleiben
 * verdeckt, Spieltexte werden so maskiert, dass sie kein Markdown auslösen.
 */
public final class CodexMarkdownExporter {

    private static final Pattern GAME_TAG = Pattern.compile("\\{/?[a-zA-Z_][^{}]*}");
    private static final Pattern SPECIAL = Pattern.compile("([\\\\`*_\\[\\]<>#&|~])");
    private static final Pattern LINE_START = Pattern.compile("^([-+=]|\\d{1,9}(?=[.)]))");

    /**
     * Inhalt eines Exports.
     *
     * @param codex   freigeschaltete Einträge
     * @param notes   Notizblock des Spielstands
     * @param quotes  Zitate
     * @param quests  Quest-Journal oder {@code null}
     * @param history Dialogprotokoll
     */
    public record Content(List<CodexGlossaryManager.CodexEntry> codex, String notes, List<QuoteBook.QuoteEntry> quotes,
            QuestJournal quests, List<HistoryLog.HistoryEntry> history) {
    }

    private CodexMarkdownExporter() {
    }

    /**
     * Baut das Dokument.
     *
     * @param content Inhalt
     * @return CommonMark mit Zeilenende {@code \n}
     */
    public static String export(Content content) {
        StringBuilder out = new StringBuilder("# Codex und Journal\n");
        if (!content.codex().isEmpty()) {
            out.append("\n## Codex\n");
            Map<String, StringBuilder> categories = new LinkedHashMap<>();
            for (CodexGlossaryManager.CodexEntry e : content.codex()) {
                StringBuilder part = categories.computeIfAbsent(e.category(), c -> new StringBuilder());
                part.append("\n#### ").append(line(e.title())).append('\n');
                paragraphs(part, e.summary());
                paragraphs(part, e.fullText());
            }
            categories.forEach((name, body) -> out.append("\n### ")
                    .append(line(name.isBlank() ? "Allgemein" : name)).append('\n').append(body));
        }
        if (content.notes() != null && !content.notes().isBlank()) {
            out.append("\n## Notizen\n");
            paragraphs(out, content.notes());
        }
        if (!content.quotes().isEmpty()) {
            out.append("\n## Zitate\n\n");
            content.quotes().forEach(q -> item(out, q.speaker(), q.text()));
        }
        QuestJournal quests = content.quests();
        if (quests != null && !quests.questIds().isEmpty()) {
            out.append("\n## Quests\n");
            for (String id : quests.questIds()) {
                out.append("\n### ").append(line(id)).append("\n\n- Status: ").append(quests.status(id)).append('\n');
                for (QuestJournal.JournalEntry e : quests.journal(id)) {
                    String mark = e.done() ? "erledigt" : e.failed() ? "gescheitert"
                            : e.progress() + " von " + e.target();
                    out.append("- ").append(line(e.title())).append(": ").append(mark)
                            .append(e.optional() ? " (optional)" : "").append('\n');
                }
            }
        }
        if (!content.history().isEmpty()) {
            out.append("\n## Dialogprotokoll\n\n");
            content.history().forEach(h -> item(out, h.speakerName(), h.text()));
        }
        return out.toString();
    }

    /**
     * Schreibt das Dokument.
     *
     * @param content Inhalt
     * @param file    Zieldatei
     * @return Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public static Path write(Content content, Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        return Files.writeString(file, export(content), StandardCharsets.UTF_8);
    }

    private static void item(StringBuilder out, String speaker, String text) {
        out.append("- ");
        if (speaker != null && !speaker.isBlank()) {
            out.append("**").append(line(speaker)).append(":** ");
        }
        out.append(line(text)).append('\n');
    }

    // Absätze: Leerzeilen trennen, Einzüge entfallen (sonst würde daraus ein Code-Block).
    private static void paragraphs(StringBuilder out, String text) {
        String clean = plain(text);
        for (String part : clean.split("\\R+")) {
            if (!part.isBlank()) {
                out.append('\n').append(escape(part.strip())).append('\n');
            }
        }
    }

    private static String line(String text) {
        return escape(plain(text).replaceAll("\\s+", " ").strip());
    }

    private static String plain(String text) {
        return GAME_TAG.matcher(SpoilerMaskSpanNode.masked(text).replace("[Spoiler]", "(Spoiler)")).replaceAll("");
    }

    private static String escape(String text) {
        String escaped = SPECIAL.matcher(text).replaceAll("\\\\$1");
        java.util.regex.Matcher start = LINE_START.matcher(escaped);
        if (!start.find()) {
            return escaped;
        }
        // "1." maskiert den Punkt, "- " das Zeichen selbst.
        return Character.isDigit(escaped.charAt(0))
                ? escaped.substring(0, start.end()) + "\\" + escaped.substring(start.end())
                : "\\" + escaped;
    }
}
