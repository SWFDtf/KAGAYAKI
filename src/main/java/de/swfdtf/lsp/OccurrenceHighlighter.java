package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import de.swfdtf.parser.DialogueMarkupParser;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxKind;
import de.swfdtf.parser.VJavaSyntaxTree;

import java.util.List;

/**
 * Hervorhebungen und gekoppeltes Editieren ({@code #5257}): {@code textDocument/documentHighlight} und
 * {@code textDocument/linkedEditingRange}.
 *
 * <p>Zu jedem Namen am Cursor werden alle Vorkommen derselben Datei markiert, die an dieselbe Deklaration binden
 * (gleicher Namensraum, gleicher lokaler Gültigkeitsbereich). Die Art folgt dem Zugriff: eine Zuweisung
 * ({@code x = …}, {@code $ x = …}, {@code x += …}) und die Deklaration einer Variablen, eines Parameters oder einer
 * {@code define}-Konstante sind {@code Write} (3), jede Verwendung ist {@code Read} (2); Deklarationen von
 * Funktionen, Typen und Labels sind {@code Text} (1), weil sie weder lesen noch schreiben. Eine zusammengesetzte
 * Zuweisung liest und schreibt zugleich und wird als {@code Write} gemeldet.</p>
 *
 * <p>Gekoppeltes Editieren gilt für die Dialog-Tags {@code {b}…{/b}}: steht der Cursor im Namen des öffnenden oder
 * des schließenden Tags eines geschlossenen Paars, liefert die Antwort beide Namensbereiche, damit der Editor sie
 * gleichzeitig ändert. Verschachtelte und gleichnamige Paare werden über den Tag-Baum des
 * {@link DialogueMarkupParser} richtig zugeordnet.</p>
 */
final class OccurrenceHighlighter {

    /** LSP {@code DocumentHighlightKind.Text}. */
    static final int TEXT = 1;
    /** LSP {@code DocumentHighlightKind.Read}. */
    static final int READ = 2;
    /** LSP {@code DocumentHighlightKind.Write}. */
    static final int WRITE = 3;
    /** Wortmuster für Tag-Namen beim gekoppelten Editieren. */
    static final String TAG_WORD_PATTERN = "[A-Za-z_][A-Za-z0-9_]*";

    private final AnalysisDatabase db;

    /**
     * Erzeugt den Provider.
     *
     * @param db Analysedatenbank
     */
    OccurrenceHighlighter(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Liefert die Hervorhebungen zum Namen am Cursor.
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return Array von {@code DocumentHighlight}; leer, wenn am Cursor kein Name steht
     * @throws IllegalArgumentException wenn das Dokument unbekannt ist
     */
    JsonArray highlights(String uri, int line, int character) {
        String text = textOf(uri);
        VJavaSyntaxTree tree = db.parse(uri).syntax();
        LspTextLines lines = new LspTextLines(text);
        int offset = LspPositions.offset(text, line, character);
        List<VJavaReferences.Occurrence> all = VJavaReferences.scan(tree);
        VJavaReferences.Occurrence at = null;
        for (VJavaReferences.Occurrence o : all) {
            if (offset >= o.offset() && offset <= o.end() && o.role() != VJavaReferences.Role.NAMED_ARGUMENT) {
                at = o;
                break;
            }
        }
        JsonArray out = new JsonArray();
        if (at == null) {
            return out;
        }
        for (VJavaReferences.Occurrence o : all) {
            if (o.namespace() == at.namespace() && o.name().equals(at.name()) && o.scope() == at.scope()
                    && o.role() != VJavaReferences.Role.NAMED_ARGUMENT) {
                JsonObject h = new JsonObject();
                h.add("range", lines.range(o.offset(), o.end()));
                h.addProperty("kind", kindOf(tree, o));
                out.add(h);
            }
        }
        return out;
    }

    /**
     * Liefert die gekoppelten Bereiche eines Dialog-Tag-Paars.
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return {@code LinkedEditingRanges} ({@code ranges}, {@code wordPattern}) oder JSON-{@code null}
     * @throws IllegalArgumentException wenn das Dokument unbekannt ist
     */
    JsonElement linkedEditingRanges(String uri, int line, int character) {
        String text = textOf(uri);
        VJavaSyntaxTree tree = db.parse(uri).syntax();
        int offset = LspPositions.offset(text, line, character);
        SyntaxToken token = tree.root().tokenAt(offset);
        if ((token == null || token.kind() != VJavaSyntaxKind.STRING) && offset > 0) {
            SyntaxToken before = tree.root().tokenAt(offset - 1);
            if (before != null && before.kind() == VJavaSyntaxKind.STRING) {
                token = before;
            }
        }
        if (token == null || token.kind() != VJavaSyntaxKind.STRING || token.text().length() < 2) {
            return JsonNull.INSTANCE;
        }
        int quote = token.text().startsWith("\"\"\"") && token.text().length() >= 6 ? 3 : 1;
        int base = token.offset() + quote;
        String content = text.substring(base, token.endOffset() - quote);
        int[] pair = findPair(DialogueMarkupParser.parse(content).nodes(), offset - base);
        if (pair == null) {
            return JsonNull.INSTANCE;
        }
        LspTextLines lines = new LspTextLines(text);
        JsonArray ranges = new JsonArray();
        ranges.add(lines.range(base + pair[0], base + pair[1]));
        ranges.add(lines.range(base + pair[2], base + pair[3]));
        JsonObject result = new JsonObject();
        result.add("ranges", ranges);
        result.addProperty("wordPattern", TAG_WORD_PATTERN);
        return result;
    }

    // =================================================================================================================
    // intern
    // =================================================================================================================

    /** Sucht das geschlossene Tag-Paar, in dessen Namen der Cursor steht; liefert beide Namensbereiche. */
    private static int[] findPair(List<DialogueMarkupParser.Node> nodes, int cursor) {
        for (DialogueMarkupParser.Node n : nodes) {
            if (n instanceof DialogueMarkupParser.Tag tag) {
                int openName = tag.start() + 1;
                int openEnd = openName + tag.name().length();
                if (tag.closed()) {
                    int closeName = tag.closeStart() + 2;
                    int closeEnd = closeName + tag.name().length();
                    boolean inOpen = cursor >= openName && cursor <= openEnd;
                    boolean inClose = cursor >= closeName && cursor <= closeEnd;
                    if (inOpen || inClose) {
                        return new int[]{openName, openEnd, closeName, closeEnd};
                    }
                }
                int[] inner = findPair(tag.children(), cursor);
                if (inner != null) {
                    return inner;
                }
            }
        }
        return null;
    }

    private static int kindOf(VJavaSyntaxTree tree, VJavaReferences.Occurrence o) {
        if (o.namespace() == VJavaReferences.Namespace.LABEL) {
            return o.role() == VJavaReferences.Role.DEFINITION ? TEXT : READ;
        }
        return switch (o.role()) {
            case ASSIGNMENT -> WRITE;
            case REFERENCE -> READ;
            case DEFINITION -> declaresStorage(tree, o.offset()) ? WRITE : TEXT;
            case NAMED_ARGUMENT -> READ;
        };
    }

    /** Ob die Deklaration an {@code offset} einen Wert anlegt: {@code let}/{@code var}, Parameter, {@code define}. */
    private static boolean declaresStorage(VJavaSyntaxTree tree, int offset) {
        SyntaxToken t = tree.root().tokenAt(offset);
        if (t == null) {
            return false;
        }
        for (SyntaxNode n = t.parent(); n != null; n = n.parent()) {
            switch (n.kind()) {
                case LET_STMT, PARAM, DEFINE_DECL -> {
                    return true;
                }
                case FN_DECL, RECORD_DECL, ENUM_DECL, LABEL_DECL, SOURCE_FILE -> {
                    return false;
                }
                default -> {
                }
            }
        }
        return false;
    }

    private String textOf(String uri) {
        String text = db.fileText(uri);
        if (text == null) {
            throw new IllegalArgumentException("Unbekanntes Dokument: " + uri);
        }
        return text;
    }
}
