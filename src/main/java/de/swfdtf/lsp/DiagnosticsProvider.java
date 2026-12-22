package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.LayoutResolver;
import de.swfdtf.parser.VJavaDiagnostic;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Liefert Diagnosen für Push ({@code publishDiagnostics}) und Pull ({@code textDocument/diagnostic}). Enthalten sind
 * Syntax- und Typdiagnosen der Analysedatenbank sowie Asset-Diagnosen für Bildpfade, die im Arbeitsbereich fehlen.
 * Pull-Antworten tragen eine Result-ID aus dem Textinhalt; unveränderte Dokumente liefern {@code unchanged} ohne
 * Neuberechnung.
 */
final class DiagnosticsProvider {

    private final AnalysisDatabase db;
    private final ProjectIndex index;
    private final Predicate<String> assetExists;
    private AssetLinkProvider assetLinks;
    private WritingAssistance writing;

    /**
     * Erzeugt den Provider.
     *
     * @param db          Analysedatenbank
     * @param index       Projektindex für Asset-Deklarationen
     * @param assetExists prüft, ob ein Asset-Pfad existiert
     */
    DiagnosticsProvider(AnalysisDatabase db, ProjectIndex index, Predicate<String> assetExists) {
        this.db = db;
        this.index = index;
        this.assetExists = assetExists;
    }

    /**
     * Schaltet die Schreibhilfen für Dialoge zu ({@code #5318}–{@code #5320}).
     *
     * @param assistance Rechtschreib-, Stil- und Stimmhinweise
     */
    void writing(WritingAssistance assistance) {
        this.writing = assistance;
    }

    /**
     * Schaltet die Warnungen für fehlende, in Strings verlinkte Assets zu ({@code #5258}).
     *
     * @param provider Asset-Link-Provider
     */
    void assetLinks(AssetLinkProvider provider) {
        this.assetLinks = provider;
    }

    /**
     * Berechnet alle Diagnosen eines Dokuments.
     *
     * @param uri Dokument-URI
     * @return Diagnosen (Zeilen und Spalten 1-basiert wie in {@link AnalysisDatabase.Diagnostic})
     */
    List<AnalysisDatabase.Diagnostic> compute(String uri) {
        List<AnalysisDatabase.Diagnostic> out = new ArrayList<>(db.diagnostics(uri));
        FileTokenIndex idx = index.of(uri);
        if (idx != null) {
            for (FileTokenIndex.Decl d : idx.decls()) {
                if ("image".equals(d.kind()) && !d.detail().isEmpty() && !assetExists.test(d.detail())) {
                    out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.WARNING, "ASSET_MISSING",
                            "Asset nicht gefunden: " + d.detail(), d.line() + 1, d.column() + 1));
                }
            }
        }
        if (assetLinks != null && db.fileText(uri) != null) {
            out.addAll(assetLinks.warnings(uri));
        }
        if (db.fileText(uri) != null) {
            for (VJavaDiagnostic d : LayoutResolver.resolve(db.fileText(uri), uri).diagnostics()) {
                if (d.code() == VJavaDiagnostic.Code.MIXED_INDENTATION) {
                    out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.WARNING, d.code().name(),
                            d.message(), d.line(), d.column()));
                }
            }
        }
        out.addAll(AssetReferenceChecker.check(db, uri));
        out.addAll(LocalizationLinter.diagnostics(db, uri));
        if (writing != null) {
            out.addAll(writing.diagnostics(uri));
        }
        return out;
    }

    /**
     * Pull-Anfrage: liefert {@code unchanged}, wenn die Result-ID zum Textinhalt passt, sonst alle Diagnosen.
     *
     * @param uri              Dokument-URI
     * @param previousResultId Result-ID der letzten Antwort oder {@code null}
     * @return Antwortobjekt nach {@code DocumentDiagnosticReport}
     * @throws IllegalArgumentException wenn das Dokument nicht geöffnet ist
     */
    JsonObject pull(String uri, String previousResultId) {
        String text = db.fileText(uri);
        if (text == null) {
            throw new IllegalArgumentException("Dokument nicht geöffnet: " + uri);
        }
        String resultId = resultId(text);
        JsonObject report = new JsonObject();
        report.addProperty("resultId", resultId);
        if (resultId.equals(previousResultId)) {
            report.addProperty("kind", "unchanged");
            return report;
        }
        report.addProperty("kind", "full");
        report.add("items", toJson(text, compute(uri)));
        return report;
    }

    /**
     * Wandelt Diagnosen in LSP-Diagnosen um.
     *
     * @param text        Dokumenttext (für Zeilenlängen)
     * @param diagnostics Diagnosen
     * @return LSP-Diagnose-Array
     */
    static JsonArray toJson(String text, List<AnalysisDatabase.Diagnostic> diagnostics) {
        JsonArray arr = new JsonArray();
        for (AnalysisDatabase.Diagnostic d : diagnostics) {
            int line = Math.max(0, d.line() - 1);
            int col = Math.max(0, d.column() - 1);
            int lineLength = lineLength(text, line);
            JsonObject o = new JsonObject();
            JsonObject range = new JsonObject();
            range.add("start", position(line, Math.min(col, lineLength)));
            range.add("end", position(line, Math.max(lineLength, col)));
            o.add("range", range);
            o.addProperty("severity", switch (d.severity()) {
                case ERROR -> 1;
                case WARNING -> 2;
                case HINT -> 4;
            });
            o.addProperty("code", d.code());
            o.addProperty("source", "vjava");
            o.addProperty("message", d.message());
            arr.add(o);
        }
        return arr;
    }

    /**
     * Berechnet die Result-ID eines Textes (64-Bit-FNV-1a, hexadezimal).
     *
     * @param text Dokumenttext
     * @return Result-ID
     */
    static String resultId(String text) {
        long h = 0xcbf29ce484222325L;
        for (int i = 0; i < text.length(); i++) {
            h ^= text.charAt(i);
            h *= 0x100000001b3L;
        }
        return Long.toHexString(h);
    }

    private static int lineLength(String text, int line) {
        String[] lines = text == null ? new String[0] : text.split("\n", -1);
        return line < lines.length ? lines[line].replace("\r", "").length() : 0;
    }

    private static JsonObject position(int line, int character) {
        JsonObject p = new JsonObject();
        p.addProperty("line", line);
        p.addProperty("character", character);
        return p;
    }
}
