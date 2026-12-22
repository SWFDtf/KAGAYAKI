package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.SyntaxExtensionRegistry;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Semantische Token für Syntaxhervorhebung. Typen: {@code label}, {@code character}, {@code asset}, {@code variable},
 * {@code function}, {@code keyword}, {@code string}, {@code number}, {@code comment}, {@code namespace}. Modifier:
 * {@code mutable} (per {@code var} deklariert) und {@code deprecated} (Deklarationszeile enthält {@code @deprecated}).
 * Delta-Antworten vergleichen die Token-Folgen und liefern nur den geänderten Mittelteil.
 */
final class SemanticTokensProvider {

    /** Token-Typen in Legenden-Reihenfolge. */
    static final List<String> TOKEN_TYPES = List.of(
            "label", "character", "asset", "variable", "function", "keyword", "string", "number", "comment",
            "namespace");
    /** Modifier in Legenden-Reihenfolge (Bit 0 und Bit 1). */
    static final List<String> TOKEN_MODIFIERS = List.of("mutable", "deprecated");

    private static final int TYPE_LABEL = 0;
    private static final int TYPE_CHARACTER = 1;
    private static final int TYPE_ASSET = 2;
    private static final int TYPE_VARIABLE = 3;
    private static final int TYPE_FUNCTION = 4;
    private static final int TYPE_KEYWORD = 5;
    private static final int TYPE_STRING = 6;
    private static final int TYPE_NUMBER = 7;
    private static final int TYPE_COMMENT = 8;
    private static final int TYPE_NAMESPACE = 9;
    private static final int MOD_MUTABLE = 1;
    private static final int MOD_DEPRECATED = 2;

    private record Last(String resultId, int[] data) {
    }

    private final ProjectIndex index;
    private final Map<String, Last> last = new HashMap<>();
    private long sequence;

    /**
     * Erzeugt den Provider.
     *
     * @param index Projektindex
     */
    SemanticTokensProvider(ProjectIndex index) {
        this.index = index;
    }

    /**
     * Vollständige Token-Liste eines Dokuments.
     *
     * @param uri Dokument-URI
     * @return {@code SemanticTokens}-Objekt mit {@code resultId} und {@code data}
     */
    synchronized JsonObject full(String uri) {
        int[] data = encode(uri);
        String id = nextId();
        last.put(uri, new Last(id, data));
        JsonObject out = new JsonObject();
        out.addProperty("resultId", id);
        out.add("data", toArray(data, 0, data.length));
        return out;
    }

    /**
     * Delta gegenüber der letzten Antwort mit der angegebenen Result-ID; ohne passende Basis wird vollständig
     * geliefert.
     *
     * @param uri              Dokument-URI
     * @param previousResultId Result-ID der letzten Antwort
     * @return {@code SemanticTokensDelta} mit {@code edits} oder vollständige Tokens
     */
    synchronized JsonObject delta(String uri, String previousResultId) {
        Last prev = last.get(uri);
        if (prev == null || !prev.resultId().equals(previousResultId)) {
            return full(uri);
        }
        int[] data = encode(uri);
        String id = nextId();
        last.put(uri, new Last(id, data));
        int oldTokens = prev.data().length / 5;
        int newTokens = data.length / 5;
        int prefix = 0;
        while (prefix < oldTokens && prefix < newTokens && sameToken(prev.data(), prefix, data, prefix)) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < oldTokens - prefix && suffix < newTokens - prefix
                && sameToken(prev.data(), oldTokens - 1 - suffix, data, newTokens - 1 - suffix)) {
            suffix++;
        }
        JsonArray edits = new JsonArray();
        if (prefix < oldTokens || prefix < newTokens) {
            JsonObject edit = new JsonObject();
            edit.addProperty("start", prefix * 5);
            edit.addProperty("deleteCount", (oldTokens - prefix - suffix) * 5);
            edit.add("data", toArray(data, prefix * 5, (newTokens - suffix) * 5));
            edits.add(edit);
        }
        JsonObject out = new JsonObject();
        out.addProperty("resultId", id);
        out.add("edits", edits);
        return out;
    }

    private String nextId() {
        return "st" + (++sequence);
    }

    private static boolean sameToken(int[] a, int ia, int[] b, int ib) {
        for (int k = 0; k < 5; k++) {
            if (a[ia * 5 + k] != b[ib * 5 + k]) {
                return false;
            }
        }
        return true;
    }

    private static JsonArray toArray(int[] data, int from, int to) {
        JsonArray arr = new JsonArray();
        for (int i = from; i < to; i++) {
            arr.add(data[i]);
        }
        return arr;
    }

    private int[] encode(String uri) {
        FileTokenIndex idx = index.of(uri);
        if (idx == null) {
            return new int[0];
        }
        List<Integer> out = new ArrayList<>();
        int prevLine = 0;
        int prevCol = 0;
        for (FileTokenIndex.Tok t : idx.tokens()) {
            int type = typeOf(idx, t);
            if (type < 0 || t.text().indexOf('\n') >= 0) {
                continue;
            }
            int modifiers = modifiersOf(idx, t);
            int deltaLine = t.line() - prevLine;
            int deltaStart = deltaLine == 0 ? t.column() - prevCol : t.column();
            out.add(deltaLine);
            out.add(deltaStart);
            out.add(t.text().length());
            out.add(type);
            out.add(modifiers);
            prevLine = t.line();
            prevCol = t.column();
        }
        int[] data = new int[out.size()];
        for (int i = 0; i < data.length; i++) {
            data[i] = out.get(i);
        }
        return data;
    }

    private static boolean isExtensionKeyword(FileTokenIndex idx, FileTokenIndex.Tok t) {
        String line = idx.line(t.line());
        String content = line.stripLeading();
        int column = t.column() - (line.length() - content.length());
        return SyntaxExtensionRegistry.global().match(content)
                .map(m -> m.keywords().contains(column))
                .orElse(false);
    }

    private int typeOf(FileTokenIndex idx, FileTokenIndex.Tok t) {
        if (isExtensionKeyword(idx, t)) {
            return TYPE_KEYWORD;
        }
        if (t.kind() == VJavaSyntaxKind.COMMENT) {
            return TYPE_COMMENT;
        }
        if (t.kind() == VJavaSyntaxKind.STRING) {
            return TYPE_STRING;
        }
        if (t.kind() == VJavaSyntaxKind.INT_NUMBER || t.kind() == VJavaSyntaxKind.FLOAT_NUMBER) {
            return TYPE_NUMBER;
        }
        if (t.kind().isKeyword()) {
            return TYPE_KEYWORD;
        }
        if (t.kind() != VJavaSyntaxKind.IDENT) {
            return -1;
        }
        FileTokenIndex.Decl d = idx.declAt(t.start());
        if (d != null) {
            return switch (d.kind()) {
                case "label" -> TYPE_LABEL;
                case "character" -> TYPE_CHARACTER;
                case "image" -> TYPE_ASSET;
                case "function" -> TYPE_FUNCTION;
                case "screen" -> TYPE_NAMESPACE;
                default -> TYPE_VARIABLE;
            };
        }
        FileTokenIndex.Ref r = idx.refAt(t.start());
        if (r == null) {
            return -1;
        }
        if (r.role().equals("jump") || r.role().equals("call")) {
            return TYPE_LABEL;
        }
        return index.declaredKinds(r.name()).contains("character") ? TYPE_CHARACTER : TYPE_ASSET;
    }

    private static int modifiersOf(FileTokenIndex idx, FileTokenIndex.Tok t) {
        FileTokenIndex.Decl d = idx.declAt(t.start());
        if (d == null) {
            return 0;
        }
        int mods = "mutable".equals(d.kind()) ? MOD_MUTABLE : 0;
        if (idx.line(d.line()).contains("@deprecated")) {
            mods |= MOD_DEPRECATED;
        }
        return mods;
    }
}
