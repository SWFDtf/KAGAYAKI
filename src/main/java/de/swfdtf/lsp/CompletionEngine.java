package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kontextsensitive Vervollständigung. Nach {@code show } bzw. {@code hide } erscheinen nur Charakter- und
 * Bild-Assets, nach {@code jump } bzw. {@code call } nur Labels. Sonst kommen Labels, Charaktere, Assets, Screens,
 * Variablen, Funktionen und Schlüsselwörter. Das Ranking kombiniert den Kontext mit der Häufigkeit im Projekt.
 */
final class CompletionEngine {

    private static final Pattern ASSET_CONTEXT = Pattern.compile("(?:^|\\s)(show|hide)\\s+(\\w*)$");
    private static final Pattern LABEL_CONTEXT = Pattern.compile("(?:^|\\s)(jump|call)\\s+(\\w*)$");
    private static final Pattern WORD = Pattern.compile("(\\w*)$");
    private static final Set<String> NARRATIVE_WORDS = Set.of(
            "show", "hide", "scene", "say", "image", "screen", "play", "stop", "queue", "transform", "nvl", "with",
            "at", "character");
    private static final int CONTEXT_BONUS = 1_000_000;
    private static final Map<String, Integer> KIND = Map.of(
            "label", 18, "character", 7, "image", 17, "define", 21, "function", 3, "variable", 6,
            "mutable", 6, "screen", 9, "keyword", 14);

    private final AnalysisDatabase db;
    private final ProjectIndex index;
    private final List<String> keywords;

    /**
     * Erzeugt die Vervollständigung.
     *
     * @param db    Analysedatenbank
     * @param index Projektindex
     */
    CompletionEngine(AnalysisDatabase db, ProjectIndex index) {
        this.db = db;
        this.index = index;
        List<String> kw = new ArrayList<>();
        for (VJavaSyntaxKind k : VJavaSyntaxKind.values()) {
            if (k.isKeyword()) {
                kw.add(k.text());
            }
        }
        kw.addAll(NARRATIVE_WORDS);
        this.keywords = List.copyOf(kw);
    }

    /**
     * Liefert Vervollständigungsvorschläge an einer Position.
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return LSP-CompletionItem-Array
     */
    JsonArray complete(String uri, int line, int character) {
        String text = db.fileText(uri);
        if (text == null) {
            return new JsonArray();
        }
        int off = LspPositions.offset(text, line, character);
        int lineStart = text.lastIndexOf('\n', off - 1) + 1;
        String before = text.substring(lineStart, off);

        Set<String> kinds;
        String prefix;
        boolean generic = false;
        Matcher m = ASSET_CONTEXT.matcher(before);
        if (m.find()) {
            kinds = Set.of("character", "image");
            prefix = m.group(2);
        } else if ((m = LABEL_CONTEXT.matcher(before)).find()) {
            kinds = Set.of("label");
            prefix = m.group(2);
        } else {
            m = WORD.matcher(before);
            prefix = m.find() ? m.group(1) : "";
            kinds = Set.of("label", "character", "image", "screen", "variable", "mutable", "function", "define");
            generic = true;
        }
        return rank(kinds, prefix, generic);
    }

    private JsonArray rank(Set<String> kinds, String prefix, boolean generic) {
        List<Scored> scored = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ProjectIndex.DeclSite site : index.allDeclarations()) {
            String name = site.decl().name();
            String kind = site.decl().kind();
            if (kinds.contains(kind) && name.startsWith(prefix) && seen.add(name + '\u0000' + kind)) {
                scored.add(new Scored(name, kind, CONTEXT_BONUS + index.frequency(name)));
            }
        }
        if (generic) {
            for (String kw : keywords) {
                if (kw.startsWith(prefix) && seen.add(kw + '\u0000' + "keyword")) {
                    scored.add(new Scored(kw, "keyword", index.frequency(kw)));
                }
            }
        }
        scored.sort(Comparator.comparingInt(Scored::score).reversed().thenComparing(Scored::label));
        JsonArray out = new JsonArray();
        for (Scored s : scored) {
            JsonObject item = new JsonObject();
            item.addProperty("label", s.label());
            item.addProperty("kind", KIND.getOrDefault(s.kind(), 1));
            item.addProperty("detail", s.kind());
            out.add(item);
        }
        return out;
    }

    private record Scored(String label, String kind, int score) {
    }
}
