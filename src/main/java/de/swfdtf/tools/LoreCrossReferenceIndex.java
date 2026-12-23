package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bidirektionale Querverweise zwischen Lore-Dokumenten (Story-Bible, Charakter-Steckbriefe, {@code @codex}-Einträge)
 * und Skript-Quellen ({@code #1340}). Erwähnungen sind ganze Wörter; eine Umbenennung im Skript liefert sofort die
 * Lore-Stellen, die noch den alten Namen tragen.
 */
public final class LoreCrossReferenceIndex {

    /**
     * Ein veralteter Lore-Verweis nach einer Umbenennung.
     *
     * @param docId    Dokument-Kennung (z. B. {@code bible/fraktionen.md})
     * @param line     1-basierte Zeilennummer
     * @param text     Zeileninhalt
     * @param oldName  nicht mehr gültiger Name
     */
    public record StaleReference(String docId, int line, String text, String oldName) {
    }

    private static final String WORD_CHARS = "\\p{L}\\p{N}_";

    private final Map<String, String> loreDocuments = new LinkedHashMap<>();
    private final Map<String, String> scripts = new LinkedHashMap<>();

    /** Erzeugt einen leeren Index. */
    public LoreCrossReferenceIndex() {
    }

    /**
     * Legt ein Lore-Dokument an oder ersetzt es.
     *
     * @param docId    Dokument-Kennung
     * @param markdown Inhalt
     */
    public void putLoreDocument(String docId, String markdown) {
        loreDocuments.put(Objects.requireNonNull(docId, "docId"), Objects.requireNonNull(markdown, "markdown"));
    }

    /**
     * Legt ein Skript an oder ersetzt es.
     *
     * @param scriptId Skript-Kennung
     * @param source   Quelltext
     */
    public void putScript(String scriptId, String source) {
        scripts.put(Objects.requireNonNull(scriptId, "scriptId"), Objects.requireNonNull(source, "source"));
    }

    /**
     * Liefert die Dokument-Kennungen (Lore und Skripte), in denen {@code name} als ganzes Wort vorkommt.
     *
     * @param name Name, z. B. einer Fraktion
     * @return Kennungen in Einfügereihenfolge, Lore vor Skripten
     */
    public List<String> referencingDocuments(String name) {
        Pattern word = wordPattern(name);
        List<String> ids = new ArrayList<>();
        loreDocuments.forEach((id, text) -> {
            if (word.matcher(text).find()) {
                ids.add(id);
            }
        });
        scripts.forEach((id, text) -> {
            if (word.matcher(text).find()) {
                ids.add(id);
            }
        });
        return List.copyOf(ids);
    }

    /**
     * Benennt einen Namen in allen Skripten um und liefert die Lore-Verweise, die nun veraltet sind.
     *
     * @param oldName bisheriger Name
     * @param newName neuer Name
     * @return veraltete Lore-Stellen, zeilenweise in Dokumentreihenfolge
     */
    public List<StaleReference> renameInScripts(String oldName, String newName) {
        Objects.requireNonNull(newName, "newName");
        Pattern word = wordPattern(oldName);
        String replacement = Matcher.quoteReplacement(newName);
        scripts.replaceAll((id, text) -> word.matcher(text).replaceAll(replacement));
        List<StaleReference> stale = new ArrayList<>();
        loreDocuments.forEach((id, text) -> {
            String[] lines = text.split("\n", -1);
            for (int i = 0; i < lines.length; i++) {
                if (word.matcher(lines[i]).find()) {
                    stale.add(new StaleReference(id, i + 1, lines[i], oldName));
                }
            }
        });
        return List.copyOf(stale);
    }

    private static Pattern wordPattern(String name) {
        Objects.requireNonNull(name, "name");
        return Pattern.compile("(?<![" + WORD_CHARS + "])" + Pattern.quote(name) + "(?![" + WORD_CHARS + "])");
    }
}
