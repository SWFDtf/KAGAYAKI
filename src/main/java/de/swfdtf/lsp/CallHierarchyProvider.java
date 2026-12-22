package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Aufrufhierarchie ({@code #5254}) für Labels und Funktionen: {@code textDocument/prepareCallHierarchy},
 * {@code callHierarchy/incomingCalls} und {@code callHierarchy/outgoingCalls}.
 *
 * <p>Ein Aufruf ist ein {@code jump}- oder {@code call}-Verweis. Der Aufrufer ist der umschließende Block: die
 * letzte Label- oder Funktionsdeklaration vor dem Verweis in derselben Datei. Ausgehende Aufrufe sind die Verweise
 * im Körper eines Blocks, also zwischen seiner Deklaration und der nächsten Deklaration derselben Datei. Die
 * Auflösung arbeitet nur über Namen; sie ist daher nicht rekursiv und terminiert bei Zyklen von selbst.</p>
 */
final class CallHierarchyProvider {

    private static final Set<String> CALLABLE_KINDS = Set.of("label", "function");
    private static final Set<String> CALL_ROLES = Set.of("jump", "call");

    private final ProjectIndex index;
    private final NavigationService nav;

    /**
     * Erzeugt den Provider.
     *
     * @param index Projektindex
     * @param nav   Navigationsdienst zur Symbolauflösung
     */
    CallHierarchyProvider(ProjectIndex index, NavigationService nav) {
        this.index = index;
        this.nav = nav;
    }

    /**
     * Liefert die Hierarchie-Elemente am Cursor (Label oder Funktion).
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return Array mit höchstens einem Element
     */
    JsonArray prepare(String uri, int line, int character) {
        JsonArray out = new JsonArray();
        NavigationService.Symbol s = nav.symbolAt(uri, line, character);
        if (s == null) {
            return out;
        }
        List<ProjectIndex.DeclSite> sites = nav.matchingDeclarations(s.name(), s.declKinds());
        for (ProjectIndex.DeclSite site : sites) {
            if (CALLABLE_KINDS.contains(site.decl().kind())) {
                out.add(item(site.uri(), site.decl()));
                break;
            }
        }
        return out;
    }

    /**
     * Liefert alle Blöcke, die den Block des Elements aufrufen, mit den Fundstellen der Aufrufe.
     *
     * @param item Hierarchie-Element aus {@link #prepare(String, int, int)}
     * @return Array aus {@code {from, fromRanges}}-Einträgen
     */
    JsonArray incoming(JsonObject item) {
        JsonArray out = new JsonArray();
        String uri = item.get("uri").getAsString();
        String name = item.get("name").getAsString();
        if (declaration(uri, name, selectionLine(item)) == null) {
            return out;
        }
        Map<String, Caller> callers = new LinkedHashMap<>();
        for (ProjectIndex.RefSite site : index.references(name)) {
            if (!CALL_ROLES.contains(site.ref().role())) {
                continue;
            }
            FileTokenIndex.Decl caller = enclosing(site.uri(), site.ref().start());
            if (caller == null) {
                continue;
            }
            String key = site.uri() + '#' + caller.line() + '#' + caller.name();
            callers.computeIfAbsent(key, k -> new Caller(site.uri(), caller)).ranges.add(
                    range(site.ref().line(), site.ref().column(), site.ref().length()));
        }
        for (Caller c : callers.values()) {
            out.add(callEntry("from", item(c.uri, c.decl), c.ranges));
        }
        return out;
    }

    /**
     * Liefert alle Blöcke, die vom Block des Elements aufgerufen werden, mit den Fundstellen der Aufrufe.
     *
     * @param item Hierarchie-Element aus {@link #prepare(String, int, int)}
     * @return Array aus {@code {to, fromRanges}}-Einträgen
     */
    JsonArray outgoing(JsonObject item) {
        JsonArray out = new JsonArray();
        String uri = item.get("uri").getAsString();
        String name = item.get("name").getAsString();
        FileTokenIndex.Decl self = declaration(uri, name, selectionLine(item));
        FileTokenIndex idx = index.of(uri);
        if (self == null || idx == null) {
            return out;
        }
        int end = bodyEnd(idx, self.start());
        Map<String, Callee> callees = new LinkedHashMap<>();
        for (FileTokenIndex.Ref ref : idx.refs()) {
            if (!CALL_ROLES.contains(ref.role()) || ref.start() < self.start() || ref.start() >= end) {
                continue;
            }
            for (ProjectIndex.DeclSite target : nav.matchingDeclarations(ref.name(), CALLABLE_KINDS)) {
                String key = target.uri() + '#' + target.decl().line() + '#' + target.decl().name();
                callees.computeIfAbsent(key, k -> new Callee(target.uri(), target.decl())).ranges.add(
                        range(ref.line(), ref.column(), ref.length()));
            }
        }
        for (Callee c : callees.values()) {
            out.add(callEntry("to", item(c.uri, c.decl), c.ranges));
        }
        return out;
    }

    /** Aufrufer mit seinen Fundstellen. */
    private static final class Caller {
        private final String uri;
        private final FileTokenIndex.Decl decl;
        private final JsonArray ranges = new JsonArray();

        Caller(String uri, FileTokenIndex.Decl decl) {
            this.uri = uri;
            this.decl = decl;
        }
    }

    /** Aufgerufener Block mit den Fundstellen der Aufrufe. */
    private static final class Callee {
        private final String uri;
        private final FileTokenIndex.Decl decl;
        private final JsonArray ranges = new JsonArray();

        Callee(String uri, FileTokenIndex.Decl decl) {
            this.uri = uri;
            this.decl = decl;
        }
    }

    /**
     * Liefert die Deklaration eines Blocks an einer Zeile.
     *
     * @param uri  Dokument-URI
     * @param name Name des Blocks
     * @param line 0-basierte Zeile der Deklaration
     * @return Deklaration oder {@code null}
     */
    private FileTokenIndex.Decl declaration(String uri, String name, int line) {
        FileTokenIndex idx = index.of(uri);
        if (idx == null) {
            return null;
        }
        for (FileTokenIndex.Decl d : idx.decls()) {
            if (d.line() == line && d.name().equals(name) && CALLABLE_KINDS.contains(d.kind())) {
                return d;
            }
        }
        return null;
    }

    /**
     * Liefert den letzten Block vor einem Offset derselben Datei.
     *
     * @param uri   Dokument-URI
     * @param start Offset des Verweises
     * @return umschließende Deklaration oder {@code null}
     */
    private FileTokenIndex.Decl enclosing(String uri, int start) {
        FileTokenIndex idx = index.of(uri);
        if (idx == null) {
            return null;
        }
        FileTokenIndex.Decl best = null;
        for (FileTokenIndex.Decl d : idx.decls()) {
            if (CALLABLE_KINDS.contains(d.kind()) && d.start() <= start
                    && (best == null || d.start() > best.start())) {
                best = d;
            }
        }
        return best;
    }

    /**
     * Liefert das Ende des Körpers eines Blocks: die Position der nächsten Blockdeklaration oder das Textende.
     *
     * @param idx   Datei-Index
     * @param start Offset der Deklaration
     * @return Endoffset (exklusiv)
     */
    private static int bodyEnd(FileTokenIndex idx, int start) {
        int end = idx.text().length();
        for (FileTokenIndex.Decl d : idx.decls()) {
            if (CALLABLE_KINDS.contains(d.kind()) && d.start() > start && d.start() < end) {
                end = d.start();
            }
        }
        return end;
    }

    private static int selectionLine(JsonObject item) {
        return item.getAsJsonObject("selectionRange").getAsJsonObject("start").get("line").getAsInt();
    }

    private static JsonObject item(String uri, FileTokenIndex.Decl d) {
        JsonObject o = new JsonObject();
        o.addProperty("name", d.name());
        o.addProperty("kind", "function".equals(d.kind()) ? 12 : 6);
        o.addProperty("uri", uri);
        JsonObject r = range(d.line(), d.column(), d.length());
        o.add("range", r);
        o.add("selectionRange", r.deepCopy());
        return o;
    }

    private static JsonObject callEntry(String key, JsonObject item, JsonArray ranges) {
        JsonObject entry = new JsonObject();
        entry.add(key, item);
        entry.add("fromRanges", ranges);
        return entry;
    }

    private static JsonObject range(int line, int column, int length) {
        JsonObject r = new JsonObject();
        r.add("start", NavigationService.position(line, column));
        r.add("end", NavigationService.position(line, column + length));
        return r;
    }
}
