package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import de.swfdtf.parser.DocCommentParser;

import java.util.ArrayList;
import java.util.List;

/**
 * Hover mit Markdown: Signatur der Deklaration im vJava-Codeblock, darunter der {@code ///}-Dokumentationskommentar
 * direkt über der Deklaration, bei Bildern der Asset-Pfad und der Fundort.
 */
final class HoverProvider {

    private final ProjectIndex index;
    private final NavigationService nav;

    /**
     * Erzeugt den Hover-Provider.
     *
     * @param index Projektindex
     * @param nav   Navigationsdienst zur Symbolauflösung
     */
    HoverProvider(ProjectIndex index, NavigationService nav) {
        this.index = index;
        this.nav = nav;
    }

    /**
     * Liefert den Hover an einer Position.
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return LSP-Hover-Objekt oder {@code null}, wenn kein Symbol gefunden wurde
     */
    JsonObject hover(String uri, int line, int character) {
        NavigationService.Symbol s = nav.symbolAt(uri, line, character);
        if (s == null) {
            return null;
        }
        List<ProjectIndex.DeclSite> sites = nav.matchingDeclarations(s.name(), s.declKinds());
        if (sites.isEmpty()) {
            return null;
        }
        ProjectIndex.DeclSite site = sites.get(0);
        FileTokenIndex idx = index.of(site.uri());
        FileTokenIndex.Decl d = site.decl();
        StringBuilder md = new StringBuilder("```vjava\n").append(idx.line(d.line()).trim()).append("\n```\n");
        List<String> doc = docLines(idx, d.line());
        if (!doc.isEmpty()) {
            md.append('\n').append(DocCommentParser.parse(doc).toMarkdown(this::referenceLink)).append('\n');
        }
        if ("image".equals(d.kind()) && !d.detail().isEmpty()) {
            md.append("\n**Asset:** `").append(d.detail()).append("`\n");
        }
        md.append("\n*Definiert in* `").append(fileName(site.uri())).append(':').append(d.line() + 1).append('`');
        JsonObject contents = new JsonObject();
        contents.addProperty("kind", "markdown");
        contents.addProperty("value", md.toString());
        JsonObject hover = new JsonObject();
        hover.add("contents", contents);
        return hover;
    }

    /**
     * Sammelt die {@code ///}-Zeilen unmittelbar über einer Zeile (in Dokumentreihenfolge, ohne Präfix).
     *
     * @param idx  Datei-Index
     * @param line 0-basierte Zeile der Deklaration
     * @return Dokumentationszeilen
     */
    static List<String> docLines(FileTokenIndex idx, int line) {
        List<String> doc = new ArrayList<>();
        for (int l = line - 1; l >= 0; l--) {
            String s = idx.line(l).trim();
            if (!s.startsWith("///")) {
                break;
            }
            doc.add(0, s.substring(3).strip());
        }
        return doc;
    }

    /**
     * Liefert die Link-Adresse eines Querverweises {@code [[name]]}: die erste Deklaration im Projekt, als
     * Dateiadresse mit Zeilenanker.
     *
     * @param name Name des Ziels
     * @return {@code uri#Lzeile} oder {@code null}, wenn das Ziel unbekannt ist
     */
    private String referenceLink(String name) {
        List<ProjectIndex.DeclSite> sites = index.declarations(name);
        if (sites.isEmpty()) {
            return null;
        }
        ProjectIndex.DeclSite site = sites.get(0);
        return site.uri() + "#L" + (site.decl().line() + 1);
    }

    private static String fileName(String uri) {
        return uri.substring(uri.lastIndexOf('/') + 1);
    }
}
