package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.VJavaCoreAst;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Typhierarchie ({@code #5255}) für {@code trait}, {@code struct}, {@code record}, {@code enum} und
 * {@code sealed enum}:
 * {@code textDocument/prepareTypeHierarchy}, {@code typeHierarchy/supertypes} und {@code typeHierarchy/subtypes}.
 *
 * <p>Die Beziehungen kommen aus dem Kern-AST aller Projektdateien. Ein {@code impl Trait for Typ} macht den Typ zum
 * Untertyp des Traits; die Untertypen eines Traits sind daher alle Ziele seiner {@code impl}-Blöcke, die Obertypen
 * eines Typs alle Traits, die er implementiert. Ein Enum hat seine Varianten als Untertypen, die Variante hat das
 * Enum als Obertyp. Ist das Ziel eines {@code impl} im Projekt nicht deklariert (z. B. ein eingebauter Typ), erscheint
 * es trotzdem, mit der Fundstelle des {@code impl}-Kopfs.</p>
 */
final class TypeHierarchyProvider {

    /** Art einer Typdeklaration. */
    private enum Kind {
        TRAIT, STRUCT, RECORD, ENUM, SEALED_ENUM, NEWTYPE, VARIANT, EXTERNAL
    }

    /**
     * Typdeklaration mit Fundort.
     *
     * @param name       Name
     * @param kind       Art
     * @param uri        Dokument-URI
     * @param selStart   Offset des Namens
     * @param selEnd     Ende des Namens
     * @param rangeStart Beginn der Deklaration
     * @param rangeEnd   Ende der Deklaration
     * @param parent     bei Varianten das Enum, sonst {@code null}
     * @param lines      Zeilentabelle des Dokuments
     */
    private record Type(String name, Kind kind, String uri, int selStart, int selEnd, int rangeStart, int rangeEnd,
                        String parent, LspTextLines lines) {
    }

    /**
     * {@code impl Trait for Ziel}.
     *
     * @param trait       Name des Traits
     * @param target      Name des Zieltyps
     * @param uri         Dokument-URI
     * @param targetStart Offset des Zielnamens im {@code impl}-Kopf
     * @param targetEnd   Ende des Zielnamens
     * @param lines       Zeilentabelle des Dokuments
     */
    private record Impl(String trait, String target, String uri, int targetStart, int targetEnd,
                        LspTextLines lines) {
    }

    /**
     * Ergebnis einer Projektanalyse.
     *
     * @param types Typdeklarationen in Datei- und Quellreihenfolge
     * @param impls {@code impl}-Blöcke in Datei- und Quellreihenfolge
     */
    private record Model(List<Type> types, List<Impl> impls) {
    }

    private static final Pattern HEADER = Pattern.compile("\\b(?:trait|struct|record|enum|newtype)\\s+([A-Za-z_]\\w*)");
    private static final Pattern IMPL = Pattern.compile("\\bimpl\\s+([A-Za-z_][\\w.]*)\\s+for\\s+(?:[A-Za-z_]\\w*\\.)*"
            + "([A-Za-z_]\\w*)");

    private final AnalysisDatabase db;

    /**
     * Erzeugt den Provider.
     *
     * @param db Analysedatenbank mit allen Projektdateien
     */
    TypeHierarchyProvider(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Liefert das Typ-Element am Cursor.
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return Array mit höchstens einem Element (leer, wenn dort kein Typname steht)
     */
    JsonArray prepare(String uri, int line, int character) {
        JsonArray out = new JsonArray();
        String text = db.fileText(uri);
        if (text == null) {
            return out;
        }
        int offset = LspPositions.offset(text, line, character);
        int start = offset;
        int end = offset;
        while (start > 0 && isIdent(text.charAt(start - 1))) {
            start--;
        }
        while (end < text.length() && isIdent(text.charAt(end))) {
            end++;
        }
        if (start == end) {
            return out;
        }
        String word = text.substring(start, end);
        Model m = model();
        Type best = null;
        for (Type t : m.types()) {
            if (!t.name().equals(word)) {
                continue;
            }
            boolean here = t.uri().equals(uri) && t.selStart() <= offset && offset <= t.selEnd();
            if (here) {
                best = t;
                break;
            }
            if (best == null || best.kind() == Kind.VARIANT && t.kind() != Kind.VARIANT) {
                best = t;
            }
        }
        if (best != null) {
            out.add(item(best));
            return out;
        }
        for (Impl i : m.impls()) {
            if (i.target().equals(word)) {
                out.add(item(external(i)));
                break;
            }
        }
        return out;
    }

    /**
     * Liefert die Obertypen eines Elements: die implementierten Traits, bei einer Variante das Enum.
     *
     * @param item Element aus {@link #prepare(String, int, int)}
     * @return Array von Hierarchie-Elementen
     */
    JsonArray supertypes(JsonObject item) {
        Model m = model();
        Map<String, JsonObject> out = new LinkedHashMap<>();
        Type self = resolve(m, item);
        String name = item.get("name").getAsString();
        if (self != null && self.kind() == Kind.VARIANT) {
            for (Type t : m.types()) {
                if (t.name().equals(self.parent()) && (t.kind() == Kind.ENUM || t.kind() == Kind.SEALED_ENUM)
                        && t.uri().equals(self.uri())) {
                    out.putIfAbsent(key(t), item(t));
                }
            }
        } else if (self == null || self.kind() != Kind.TRAIT) {
            for (Impl i : m.impls()) {
                if (!i.target().equals(name)) {
                    continue;
                }
                for (Type t : m.types()) {
                    if (t.kind() == Kind.TRAIT && t.name().equals(i.trait())) {
                        out.putIfAbsent(key(t), item(t));
                    }
                }
            }
        }
        return array(out);
    }

    /**
     * Liefert die Untertypen eines Elements: bei einem Trait alle Implementierungen, bei einem Enum die Varianten.
     *
     * @param item Element aus {@link #prepare(String, int, int)}
     * @return Array von Hierarchie-Elementen
     */
    JsonArray subtypes(JsonObject item) {
        Model m = model();
        Map<String, JsonObject> out = new LinkedHashMap<>();
        Type self = resolve(m, item);
        String name = item.get("name").getAsString();
        if (self != null && self.kind() == Kind.TRAIT) {
            for (Impl i : m.impls()) {
                if (!i.trait().equals(name)) {
                    continue;
                }
                Type target = declared(m, i.target());
                Type shown = target != null ? target : external(i);
                out.putIfAbsent(key(shown), item(shown));
            }
        } else if (self != null && (self.kind() == Kind.ENUM || self.kind() == Kind.SEALED_ENUM)) {
            for (Type t : m.types()) {
                if (t.kind() == Kind.VARIANT && t.uri().equals(self.uri()) && self.name().equals(t.parent())
                        && t.selStart() >= self.rangeStart() && t.selEnd() <= self.rangeEnd()) {
                    out.putIfAbsent(key(t), item(t));
                }
            }
        }
        return array(out);
    }

    // =================================================================================================================
    // Modell
    // =================================================================================================================

    private Model model() {
        List<Type> types = new ArrayList<>();
        List<Impl> impls = new ArrayList<>();
        for (String uri : new TreeSet<>(db.files())) {
            VJavaCoreAst.ModuleUnit unit = db.parse(uri).unit();
            String text = db.fileText(uri);
            if (unit == null || text == null) {
                continue;
            }
            LspTextLines lines = new LspTextLines(text);
            for (VJavaCoreAst.Decl d : unit.decls()) {
                switch (d) {
                    case VJavaCoreAst.TraitDecl t -> declare(types, lines, uri, t.name(), Kind.TRAIT, t.pos());
                    case VJavaCoreAst.RecordDecl r -> declare(types, lines, uri, r.name(),
                            r.kind() == VJavaCoreAst.RecordKind.STRUCT ? Kind.STRUCT : Kind.RECORD, r.pos());
                    case VJavaCoreAst.NewtypeDecl n -> declare(types, lines, uri, n.name(), Kind.NEWTYPE, n.pos());
                    case VJavaCoreAst.EnumDecl e -> declareEnum(types, lines, uri, e);
                    case VJavaCoreAst.ImplDecl i -> declareImpl(impls, lines, uri, i);
                    default -> {
                    }
                }
            }
        }
        return new Model(types, impls);
    }

    private static Type declare(List<Type> types, LspTextLines lines, String uri, String name, Kind kind,
                                VJavaCoreAst.Pos pos) {
        int headerLine = pos.line() - 1;
        for (int l = headerLine; l < Math.min(lines.lineCount(), headerLine + 3); l++) {
            Matcher m = HEADER.matcher(lines.lineText(l));
            while (m.find()) {
                if (m.group(1).equals(name)) {
                    int selStart = lines.lineStart(l) + m.start(1);
                    Type t = new Type(name, kind, uri, selStart, selStart + name.length(),
                            lines.lineStart(l), blockEnd(lines, l), null, lines);
                    types.add(t);
                    return t;
                }
            }
        }
        return null;
    }

    private static void declareEnum(List<Type> types, LspTextLines lines, String uri, VJavaCoreAst.EnumDecl e) {
        Type en = declare(types, lines, uri, e.name(), e.sealed() ? Kind.SEALED_ENUM : Kind.ENUM, e.pos());
        if (en == null) {
            return;
        }
        int first = lines.lineOf(en.selStart());
        int last = lines.lineOf(en.rangeEnd());
        for (VJavaCoreAst.VariantDecl v : e.variants()) {
            Pattern p = Pattern.compile("(?:^\\s*|,\\s*)(" + Pattern.quote(v.name()) + ")\\b");
            int found = -1;
            Matcher m = null;
            int preferred = v.pos().line() - 1;
            if (preferred > first && preferred <= last) {
                Matcher c = p.matcher(lines.lineText(preferred));
                if (c.find()) {
                    found = preferred;
                    m = c;
                }
            }
            for (int l = first + 1; found < 0 && l <= last; l++) {
                Matcher c = p.matcher(lines.lineText(l));
                if (c.find()) {
                    found = l;
                    m = c;
                }
            }
            if (found >= 0) {
                int s = lines.lineStart(found) + m.start(1);
                types.add(new Type(v.name(), Kind.VARIANT, uri, s, s + v.name().length(), lines.lineStart(found),
                        lines.lineStart(found) + lines.lineText(found).length(), e.name(), lines));
            }
        }
    }

    private static void declareImpl(List<Impl> impls, LspTextLines lines, String uri, VJavaCoreAst.ImplDecl i) {
        if (!(i.target() instanceof VJavaCoreAst.NamedTypeRef target)) {
            return;
        }
        int headerLine = i.pos().line() - 1;
        for (int l = headerLine; l < Math.min(lines.lineCount(), headerLine + 3); l++) {
            Matcher m = IMPL.matcher(lines.lineText(l));
            if (m.find() && m.group(2).equals(target.name())) {
                int s = lines.lineStart(l) + m.start(2);
                impls.add(new Impl(i.traitName(), target.name(), uri, s, s + target.name().length(), lines));
                return;
            }
        }
    }

    /** Ende eines Deklarationsblocks: letzte nichtleere, tiefer eingerückte Zeile nach dem Kopf. */
    private static int blockEnd(LspTextLines lines, int headerLine) {
        String header = lines.lineText(headerLine);
        int indent = indentOf(header);
        int last = headerLine;
        for (int l = headerLine + 1; l < lines.lineCount(); l++) {
            String s = lines.lineText(l);
            if (s.isBlank()) {
                continue;
            }
            if (indentOf(s) <= indent) {
                break;
            }
            last = l;
        }
        return lines.lineStart(last) + lines.lineText(last).length();
    }

    private static int indentOf(String line) {
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
            i++;
        }
        return i;
    }

    private static Type declared(Model m, String name) {
        Type found = null;
        for (Type t : m.types()) {
            if (t.name().equals(name) && t.kind() != Kind.TRAIT && t.kind() != Kind.VARIANT) {
                return t;
            }
            if (t.name().equals(name) && t.kind() == Kind.VARIANT && found == null) {
                found = t;
            }
        }
        return found;
    }

    private static Type external(Impl i) {
        return new Type(i.target(), Kind.EXTERNAL, i.uri(), i.targetStart(), i.targetEnd(),
                i.targetStart(), i.targetEnd(), null, i.lines());
    }

    private static Type resolve(Model m, JsonObject item) {
        String uri = item.get("uri").getAsString();
        String name = item.get("name").getAsString();
        JsonObject start = item.getAsJsonObject("selectionRange").getAsJsonObject("start");
        int line = start.get("line").getAsInt();
        int col = start.get("character").getAsInt();
        for (Type t : m.types()) {
            if (t.uri().equals(uri) && t.name().equals(name) && t.lines().lineOf(t.selStart()) == line
                    && t.lines().columnOf(t.selStart()) == col) {
                return t;
            }
        }
        return null;
    }

    // =================================================================================================================
    // JSON
    // =================================================================================================================

    private static String key(Type t) {
        return t.uri() + '#' + t.selStart() + '#' + t.name();
    }

    private static JsonArray array(Map<String, JsonObject> items) {
        JsonArray out = new JsonArray();
        items.values().forEach(out::add);
        return out;
    }

    private static JsonObject item(Type t) {
        JsonObject o = new JsonObject();
        o.addProperty("name", t.name());
        o.addProperty("kind", symbolKind(t.kind()));
        o.addProperty("detail", detail(t));
        o.addProperty("uri", t.uri());
        o.add("range", t.lines().range(t.rangeStart(), t.rangeEnd()));
        o.add("selectionRange", t.lines().range(t.selStart(), t.selEnd()));
        JsonObject data = new JsonObject();
        data.addProperty("kind", t.kind().name());
        o.add("data", data);
        return o;
    }

    private static int symbolKind(Kind k) {
        return switch (k) {
            case TRAIT -> 11;
            case STRUCT, RECORD -> 23;
            case ENUM, SEALED_ENUM -> 10;
            case VARIANT -> 22;
            case NEWTYPE, EXTERNAL -> 5;
        };
    }

    private static String detail(Type t) {
        return switch (t.kind()) {
            case TRAIT -> "trait";
            case STRUCT -> "struct";
            case RECORD -> "record";
            case ENUM -> "enum";
            case SEALED_ENUM -> "sealed enum";
            case NEWTYPE -> "newtype";
            case VARIANT -> "variant of " + t.parent();
            case EXTERNAL -> "impl-Ziel ohne Deklaration im Projekt";
        };
    }

    private static boolean isIdent(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }
}
