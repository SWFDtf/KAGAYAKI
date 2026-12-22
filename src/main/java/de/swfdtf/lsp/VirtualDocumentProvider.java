package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Schreibgeschützte virtuelle Dokumente mit dem Schema {@code vjava-gen://} ({@code #5322}) für Makro-Expansionen.
 * Die Dokumente liegen bewusst nicht in der {@link AnalysisDatabase}, damit ihre Deklarationen den Projektindex
 * nicht verdoppeln. Generierte Codecs gibt es in der Engine nicht, daher nur Makros.
 */
final class VirtualDocumentProvider {

    /** URI-Schema der virtuellen Dokumente. */
    static final String SCHEME = "vjava-gen://";
    /** Befehl „Makro expandieren“ für {@code workspace/executeCommand}. */
    static final String COMMAND = "kagayaki.expandMacro";
    /** Anfrage, mit der der Client den Inhalt eines virtuellen Dokuments holt. */
    static final String METHOD = "vjava/virtualDocument";

    private final AnalysisDatabase db;
    private final ProjectIndex index;
    private final Map<String, String> documents = new HashMap<>();

    /**
     * Erzeugt den Provider.
     *
     * @param db    Analyse-Datenbank
     * @param index Projektindex
     */
    VirtualDocumentProvider(AnalysisDatabase db, ProjectIndex index) {
        this.db = db;
        this.index = index;
    }

    /**
     * Expandiert den Makroaufruf einer Zeile in ein virtuelles Dokument.
     *
     * @param sourceUri Quelldokument
     * @param line      0-basierte Zeile
     * @return URI des virtuellen Dokuments
     * @throws IllegalArgumentException wenn dort kein Makroaufruf steht
     * @throws IllegalStateException    wenn das Makro nicht expandierbar ist
     */
    String expand(String sourceUri, int line) {
        String text = db.fileText(sourceUri);
        MacroExpansionHover.Call call = (text == null ? Optional.<MacroExpansionHover.Call>empty()
                : MacroExpansionHover.callAt(text, line))
                .orElseThrow(() -> new IllegalArgumentException("Kein Makroaufruf in Zeile " + (line + 1)));
        String uri = SCHEME + "macro/" + Integer.toHexString((sourceUri + "#" + line).hashCode()) + "/"
                + call.name() + ".vjava";
        List<String> stages = call.stages();
        documents.put(uri, "# Expansion von " + stages.get(0) + " aus "
                + sourceUri.substring(sourceUri.lastIndexOf('/') + 1) + ":" + (line + 1) + " (schreibgeschützt)\n"
                + stages.get(stages.size() - 1).stripTrailing() + "\n");
        return uri;
    }

    /**
     * Liefert Inhalt und Schreibschutz eines virtuellen Dokuments.
     *
     * @param uri virtuelle URI
     * @return {@code {uri, text, readOnly}}
     * @throws IllegalArgumentException bei unbekannter URI
     */
    JsonObject content(String uri) {
        JsonObject out = new JsonObject();
        out.addProperty("uri", uri);
        out.addProperty("text", text(uri));
        out.addProperty("readOnly", true);
        return out;
    }

    /**
     * Springt von einem Namen im virtuellen Dokument zu seiner Deklaration (im Dokument selbst, sonst im Projekt).
     *
     * @param uri       virtuelle URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return LSP-Locations
     */
    JsonArray definition(String uri, int line, int character) {
        FileTokenIndex idx = new FileTokenIndex(text(uri));
        FileTokenIndex.Tok t = idx.tokenAt(LspPositions.offset(idx.text(), line, character));
        JsonArray out = new JsonArray();
        if (t == null || t.kind() != VJavaSyntaxKind.IDENT) {
            return out;
        }
        idx.decls().stream().filter(d -> d.name().equals(t.text())).forEach(d -> out.add(location(uri, d)));
        if (out.isEmpty()) {
            index.declarations(t.text()).forEach(site -> out.add(location(site.uri(), site.decl())));
        }
        return out;
    }

    /**
     * Liefert die Deklarationen eines virtuellen Dokuments als Gliederung.
     *
     * @param uri virtuelle URI
     * @return {@code SymbolInformation}-Liste
     */
    JsonArray symbols(String uri) {
        JsonArray out = new JsonArray();
        for (FileTokenIndex.Decl d : new FileTokenIndex(text(uri)).decls()) {
            JsonObject symbol = new JsonObject();
            symbol.addProperty("name", d.name());
            symbol.addProperty("kind", d.kind().equals("label") ? 6 : 13);
            symbol.add("location", location(uri, d));
            out.add(symbol);
        }
        return out;
    }

    private String text(String uri) {
        String text = documents.get(uri);
        if (text == null) {
            throw new IllegalArgumentException("Unbekanntes virtuelles Dokument: " + uri);
        }
        return text;
    }

    private static JsonObject location(String uri, FileTokenIndex.Decl d) {
        JsonObject range = new JsonObject();
        range.add("start", NavigationService.position(d.line(), d.column()));
        range.add("end", NavigationService.position(d.line(), d.column() + d.length()));
        JsonObject location = new JsonObject();
        location.addProperty("uri", uri);
        location.add("range", range);
        return location;
    }
}
