package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Navigationsanfragen über den Projekt-Symbolindex: {@code definition}, {@code declaration}, {@code typeDefinition},
 * {@code implementation} und {@code references}. Labels werden über {@code jump} und {@code call} referenziert,
 * Charaktere und Bilder über {@code show} und {@code hide}.
 */
final class NavigationService {

    private static final Set<String> LABEL_ROLES = Set.of("jump", "call");
    private static final Set<String> ASSET_ROLES = Set.of("show", "hide");

    /**
     * Symbol unter dem Cursor.
     *
     * @param name      Name
     * @param declKinds Deklarationsarten, auf die der Name zeigt
     * @param role      Verweisrolle oder {@code null} bei einer Deklaration
     */
    record Symbol(String name, Set<String> declKinds, String role) {
    }

    private final ProjectIndex index;

    /**
     * Erzeugt den Dienst.
     *
     * @param index Projektindex
     */
    NavigationService(ProjectIndex index) {
        this.index = index;
    }

    /**
     * Ermittelt das Symbol an einer Position.
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return Symbol oder {@code null}
     */
    Symbol symbolAt(String uri, int line, int character) {
        FileTokenIndex idx = index.of(uri);
        if (idx == null) {
            return null;
        }
        FileTokenIndex.Tok t = idx.tokenAt(LspPositions.offset(idx.text(), line, character));
        if (t == null || t.kind() != VJavaSyntaxKind.IDENT) {
            return null;
        }
        FileTokenIndex.Ref r = idx.refAt(t.start());
        if (r != null) {
            return new Symbol(r.name(), kindsForRole(r.role()), r.role());
        }
        FileTokenIndex.Decl d = idx.declAt(t.start());
        if (d != null) {
            return new Symbol(d.name(), Set.of(d.kind()), null);
        }
        // Aufrufe in Ausdrücken (z. B. addiere(1, 2)) sind keine Verweise; der Name zählt, wenn er deklariert ist.
        Set<String> kinds = index.declaredKinds(t.text());
        return kinds.isEmpty() ? null : new Symbol(t.text(), kinds, null);
    }

    /**
     * Liefert die Definition(en) eines Symbols.
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return LSP-Locations
     */
    JsonArray definition(String uri, int line, int character) {
        Symbol s = symbolAt(uri, line, character);
        return s == null ? new JsonArray() : declLocations(s.name(), s.declKinds());
    }

    /**
     * Liefert die Deklaration(en) eines Symbols (in vJava identisch mit der Definition).
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return LSP-Locations
     */
    JsonArray declaration(String uri, int line, int character) {
        return definition(uri, line, character);
    }

    /**
     * Liefert den Typ eines Symbols: für Charakter-Verweise die Charakter-Definition, sonst nichts.
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return LSP-Locations
     */
    JsonArray typeDefinition(String uri, int line, int character) {
        Symbol s = symbolAt(uri, line, character);
        if (s == null || s.role() == null || !ASSET_ROLES.contains(s.role())) {
            return new JsonArray();
        }
        return declLocations(s.name(), Set.of("character"));
    }

    /**
     * Liefert die Implementierungen eines Symbols: für Labels die Label-Körper, sonst nichts.
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return LSP-Locations
     */
    JsonArray implementation(String uri, int line, int character) {
        Symbol s = symbolAt(uri, line, character);
        if (s == null || !s.declKinds().contains("label")) {
            return new JsonArray();
        }
        return declLocations(s.name(), Set.of("label"));
    }

    /**
     * Sucht alle Verweise (und optional die Deklaration) eines Symbols im Projekt.
     *
     * @param uri                Dokument-URI
     * @param line               0-basierte Zeile
     * @param character          UTF-16-Spalte
     * @param includeDeclaration ob die Deklaration mitgeliefert wird
     * @return LSP-Locations
     */
    JsonArray references(String uri, int line, int character, boolean includeDeclaration) {
        Symbol s = symbolAt(uri, line, character);
        JsonArray out = new JsonArray();
        if (s == null) {
            return out;
        }
        Set<String> roles = roleSetFor(s.declKinds());
        for (ProjectIndex.RefSite site : index.references(s.name())) {
            if (roles.contains(site.ref().role())) {
                out.add(location(site.uri(), site.ref().line(), site.ref().column(), site.ref().length()));
            }
        }
        if (includeDeclaration) {
            for (ProjectIndex.DeclSite site : index.declarations(s.name())) {
                if (s.declKinds().contains(site.decl().kind())) {
                    out.add(location(site.uri(), site.decl().line(), site.decl().column(), site.decl().length()));
                }
            }
        }
        return out;
    }

    private JsonArray declLocations(String name, Set<String> kinds) {
        JsonArray out = new JsonArray();
        for (ProjectIndex.DeclSite site : index.declarations(name)) {
            if (kinds.contains(site.decl().kind())) {
                out.add(location(site.uri(), site.decl().line(), site.decl().column(), site.decl().length()));
            }
        }
        return out;
    }

    /**
     * Liefert die Deklarationen eines Namens mit passender Art (für Hover).
     *
     * @param name  Name
     * @param kinds erlaubte Arten
     * @return Fundorte
     */
    List<ProjectIndex.DeclSite> matchingDeclarations(String name, Set<String> kinds) {
        List<ProjectIndex.DeclSite> out = new ArrayList<>();
        for (ProjectIndex.DeclSite site : index.declarations(name)) {
            if (kinds.contains(site.decl().kind())) {
                out.add(site);
            }
        }
        return out;
    }

    private static Set<String> kindsForRole(String role) {
        return LABEL_ROLES.contains(role) ? Set.of("label") : Set.of("character", "image");
    }

    private static Set<String> roleSetFor(Set<String> declKinds) {
        if (declKinds.contains("label")) {
            return LABEL_ROLES;
        }
        if (declKinds.contains("character") || declKinds.contains("image")) {
            return ASSET_ROLES;
        }
        return Set.of();
    }

    private static JsonObject location(String uri, int line, int column, int length) {
        JsonObject range = new JsonObject();
        range.add("start", position(line, column));
        range.add("end", position(line, column + length));
        JsonObject loc = new JsonObject();
        loc.addProperty("uri", uri);
        loc.add("range", range);
        return loc;
    }

    /**
     * Baut eine LSP-Position.
     *
     * @param line      Zeile
     * @param character Spalte
     * @return Position
     */
    static JsonObject position(int line, int character) {
        JsonObject p = new JsonObject();
        p.addProperty("line", line);
        p.addProperty("character", character);
        return p;
    }
}
