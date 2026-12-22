package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Inlay-Hinweise ({@code #5252}) über {@code textDocument/inlayHint} mit Lazy-Resolve der Tooltips
 * ({@code inlayHint/resolve}).
 *
 * <p>Drei Arten: Typ-Hinweise hinter {@code define}/{@code mutable}-Namen mit Literal-Wert, Asset-Hinweise hinter
 * {@code image}-Namen und Parameter-Namen vor Argumenten von Funktionsaufrufen aus {@code def}-Deklarationen. Die
 * Antwort enthält keine Tooltips; sie kommen erst beim Auflösen dazu. Die Ausgabe hängt nur von Dokument und
 * Bereich ab, nicht von Client-Fähigkeiten, und ist sortiert.</p>
 */
final class InlayHintProvider {

    private static final int KIND_TYPE = 1;
    private static final int KIND_PARAMETER = 2;

    private final ProjectIndex index;

    /**
     * Erzeugt den Provider.
     *
     * @param index Projektindex
     */
    InlayHintProvider(ProjectIndex index) {
        this.index = index;
    }

    /**
     * Liefert die Hinweise eines Dokuments innerhalb eines Bereichs.
     *
     * @param uri   Dokument-URI
     * @param range LSP-Bereich
     * @return LSP-Inlay-Hints ohne Tooltip, sortiert nach Position
     */
    JsonArray hints(String uri, JsonObject range) {
        int fromLine = range.getAsJsonObject("start").get("line").getAsInt();
        int toLine = range.getAsJsonObject("end").get("line").getAsInt();
        FileTokenIndex idx = index.of(uri);
        JsonArray out = new JsonArray();
        if (idx == null) {
            return out;
        }
        List<JsonObject> found = new ArrayList<>();
        for (FileTokenIndex.Decl d : idx.decls()) {
            JsonObject h = declarationHint(uri, d);
            if (h != null) {
                found.add(h);
            }
        }
        found.addAll(parameterHints(uri, idx));
        found.sort(Comparator.comparingInt((JsonObject h) -> position(h).get("line").getAsInt())
                .thenComparingInt(h -> position(h).get("character").getAsInt()));
        for (JsonObject h : found) {
            int line = position(h).get("line").getAsInt();
            if (line >= fromLine && line <= toLine) {
                out.add(h);
            }
        }
        return out;
    }

    /**
     * Füllt den Tooltip eines Hinweises aus seinen Daten nach.
     *
     * @param hint Hinweis aus {@link #hints(String, JsonObject)}
     * @return Hinweis mit {@code tooltip}
     */
    JsonObject resolve(JsonObject hint) {
        JsonObject data = hint.getAsJsonObject("data");
        String what = data.get("what").getAsString();
        String md = switch (what) {
            case "type" -> "**Typ** `" + data.get("type").getAsString() + "` aus dem Literal `"
                    + data.get("literal").getAsString() + "` abgeleitet";
            case "parameter" -> "Parameter `" + data.get("param").getAsString() + "` von `"
                    + data.get("function").getAsString() + "`";
            default -> "Asset-Datei `" + data.get("path").getAsString() + "`";
        };
        JsonObject tooltip = new JsonObject();
        tooltip.addProperty("kind", "markdown");
        tooltip.addProperty("value", md);
        JsonObject resolved = hint.deepCopy();
        resolved.add("tooltip", tooltip);
        return resolved;
    }

    private JsonObject declarationHint(String uri, FileTokenIndex.Decl d) {
        JsonObject data = new JsonObject();
        data.addProperty("uri", uri);
        data.addProperty("name", d.name());
        if (("define".equals(d.kind()) || "mutable".equals(d.kind())) && !d.detail().isEmpty()) {
            String type = literalType(d.detail());
            if (type == null) {
                return null;
            }
            data.addProperty("what", "type");
            data.addProperty("type", type);
            data.addProperty("literal", d.detail());
            return hint(d.line(), d.column() + d.length(), ": " + type, KIND_TYPE, data);
        }
        if ("image".equals(d.kind()) && !d.detail().isEmpty()) {
            data.addProperty("what", "asset");
            data.addProperty("path", d.detail());
            String file = d.detail().substring(d.detail().lastIndexOf('/') + 1);
            return hint(d.line(), d.column() + d.length(), "→ " + file, 0, data);
        }
        return null;
    }

    private List<JsonObject> parameterHints(String uri, FileTokenIndex idx) {
        List<JsonObject> out = new ArrayList<>();
        List<FileTokenIndex.Tok> sig = new ArrayList<>();
        for (FileTokenIndex.Tok t : idx.tokens()) {
            if (t.kind().category() != VJavaSyntaxKind.Category.TRIVIA) {
                sig.add(t);
            }
        }
        for (int i = 0; i + 1 < sig.size(); i++) {
            FileTokenIndex.Tok name = sig.get(i);
            if (name.kind() != VJavaSyntaxKind.IDENT || sig.get(i + 1).kind() != VJavaSyntaxKind.L_PAREN) {
                continue;
            }
            List<String> params = functionParams(name.text());
            if (params.isEmpty()) {
                continue;
            }
            int argIndex = 0;
            int depth = 0;
            boolean atArgStart = true;
            for (int j = i + 2; j < sig.size(); j++) {
                FileTokenIndex.Tok t = sig.get(j);
                if (depth == 0 && t.kind() == VJavaSyntaxKind.R_PAREN) {
                    break;
                }
                if (depth == 0 && t.kind() == VJavaSyntaxKind.COMMA) {
                    argIndex++;
                    atArgStart = true;
                    continue;
                }
                if (t.kind() == VJavaSyntaxKind.L_PAREN || t.kind() == VJavaSyntaxKind.L_BRACK) {
                    depth++;
                } else if (t.kind() == VJavaSyntaxKind.R_PAREN || t.kind() == VJavaSyntaxKind.R_BRACK) {
                    depth--;
                }
                if (atArgStart && argIndex < params.size() && !isNamedArgument(sig, j)) {
                    JsonObject data = new JsonObject();
                    data.addProperty("what", "parameter");
                    data.addProperty("uri", uri);
                    data.addProperty("param", params.get(argIndex));
                    data.addProperty("function", name.text());
                    out.add(hint(t.line(), t.column(), params.get(argIndex) + ":", KIND_PARAMETER, data));
                }
                atArgStart = false;
            }
        }
        return out;
    }

    private static boolean isNamedArgument(List<FileTokenIndex.Tok> sig, int j) {
        return sig.get(j).kind() == VJavaSyntaxKind.IDENT && j + 1 < sig.size()
                && sig.get(j + 1).kind() == VJavaSyntaxKind.COLON;
    }

    private List<String> functionParams(String name) {
        for (ProjectIndex.DeclSite site : index.declarations(name)) {
            if (!"function".equals(site.decl().kind())) {
                continue;
            }
            FileTokenIndex idx = index.of(site.uri());
            if (idx == null) {
                continue;
            }
            String line = idx.line(site.decl().line());
            int open = line.indexOf('(');
            int close = line.indexOf(')', open + 1);
            List<String> names = new ArrayList<>();
            if (open < 0 || close < 0) {
                return names;
            }
            for (String part : line.substring(open + 1, close).split(",")) {
                String p = part.strip();
                int colon = p.indexOf(':');
                String n = (colon < 0 ? p : p.substring(0, colon)).strip();
                if (!n.isEmpty()) {
                    names.add(n);
                }
            }
            return names;
        }
        return List.of();
    }

    private static String literalType(String literal) {
        if (literal.matches("-?\\d+")) {
            return "Int";
        }
        if (literal.matches("-?\\d+\\.\\d+")) {
            return "Float";
        }
        if (literal.startsWith("\"") && literal.endsWith("\"") && literal.length() >= 2) {
            return "String";
        }
        if ("true".equals(literal) || "false".equals(literal)) {
            return "Bool";
        }
        return null;
    }

    private static JsonObject hint(int line, int character, String label, int kind, JsonObject data) {
        JsonObject h = new JsonObject();
        h.add("position", NavigationService.position(line, character));
        h.addProperty("label", label);
        if (kind != 0) {
            h.addProperty("kind", kind);
        }
        h.addProperty("paddingLeft", kind == KIND_TYPE);
        h.addProperty("paddingRight", kind == KIND_PARAMETER);
        h.add("data", data);
        return h;
    }

    private static JsonObject position(JsonObject hint) {
        return hint.getAsJsonObject("position");
    }
}
