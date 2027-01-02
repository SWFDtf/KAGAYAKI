package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.LayoutResolver;
import de.swfdtf.parser.VJavaDiagnostic;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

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
    private Function<String, Path> assetPathResolver;
    private Supplier<List<Path>> saveCompatRoots;
    private AssetLinkProvider assetLinks;
    private WritingAssistance writing;
    private QueryCacheSnapshot cache;
    private long fingerprintRevision = -1;
    private byte[] fingerprint;
    private volatile Locale locale = Locale.GERMAN;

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
     * Setzt den Dateiauflöser für tiefere Asset-Prüfungen (Dateikopf-Format und Bildabmessungen, {@code #5267}).
     *
     * @param resolver löst einen Asset-Pfad zu einem Dateipfad auf oder liefert {@code null}
     */
    void assetPathResolver(Function<String, Path> resolver) {
        this.assetPathResolver = resolver;
    }

    /**
     * Setzt die Arbeitsbereichs-Wurzeln für die Speicherstand-Kompatibilitätsprüfung ({@code #5317}).
     *
     * @param roots Lieferant der Workspace-Wurzeln
     */
    void saveCompatRoots(Supplier<List<Path>> roots) {
        this.saveCompatRoots = roots;
    }

    /**
     * Setzt die Sprache der Diagnosetexte ({@code #5381}); gilt ab der nächsten Berechnung.
     *
     * @param language Sprache aus {@link LspMessageBundle#negotiate(String)}
     */
    void setLocale(Locale language) {
        this.locale = language;
    }

    /**
     * Schaltet den persistenten Abfrage-Cache zu ({@code #5330}).
     *
     * @param snapshot Cache, dessen Einträge unter dem Revisions-Fingerabdruck des Arbeitsbereichs gültig sind
     */
    void cache(QueryCacheSnapshot snapshot) {
        this.cache = snapshot;
    }

    /**
     * Schreibt den Abfrage-Cache auf Platte, sofern einer zugeschaltet ist.
     *
     * @return {@code false} bei einem Schreibfehler, sonst {@code true}
     */
    boolean saveCache() {
        return cache == null || cache.save();
    }

    /**
     * Berechnet alle Diagnosen eines Dokuments. Mit zugeschaltetem Cache wird ein gespeichertes Ergebnis übernommen,
     * solange sich der Arbeitsbereich nicht verändert hat.
     *
     * @param uri Dokument-URI
     * @return Diagnosen (Zeilen und Spalten 1-basiert wie in {@link AnalysisDatabase.Diagnostic})
     */
    List<AnalysisDatabase.Diagnostic> compute(String uri) {
        if (cache == null || db.fileText(uri) == null) {
            return computeFresh(uri);
        }
        byte[] print = fingerprint();
        Optional<List<AnalysisDatabase.Diagnostic>> hit = cache.lookup(uri, print);
        if (hit.isPresent()) {
            return hit.get();
        }
        List<AnalysisDatabase.Diagnostic> fresh = computeFresh(uri);
        cache.store(uri, print, fresh);
        return fresh;
    }

    private byte[] fingerprint() {
        long revision = db.revision();
        if (fingerprint == null || revision != fingerprintRevision) {
            fingerprint = QueryCacheSnapshot.fingerprint(db);
            fingerprintRevision = revision;
        }
        return fingerprint;
    }

    private List<AnalysisDatabase.Diagnostic> computeFresh(String uri) {
        List<AnalysisDatabase.Diagnostic> out = new ArrayList<>(db.diagnostics(uri));
        FileTokenIndex idx = index.of(uri);
        if (idx != null) {
            for (FileTokenIndex.Decl d : idx.decls()) {
                if ("image".equals(d.kind()) && !d.detail().isEmpty() && !assetExists.test(d.detail())) {
                    out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.WARNING, "ASSET_MISSING",
                            LspMessageBundle.message("ASSET_MISSING", locale, d.detail()),
                            d.line() + 1, d.column() + 1));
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
        out.addAll(AssetReferenceChecker.check(db, uri, assetPathResolver, false));
        out.addAll(LocalizationLinter.diagnostics(db, uri));
        if (writing != null) {
            out.addAll(writing.diagnostics(uri));
        }
        appendSaveCompatDiagnostics(uri, out);
        return out;
    }

    private void appendSaveCompatDiagnostics(String uri, List<AnalysisDatabase.Diagnostic> out) {
        if (saveCompatRoots == null) {
            return;
        }
        var files = db.files();
        if (files.isEmpty() || !uri.equals(files.iterator().next())) {
            return;
        }
        Map<String, String> allTexts = new LinkedHashMap<>();
        for (String fileUri : files) {
            String content = db.fileText(fileUri);
            if (content != null) {
                allTexts.put(fileUri, content);
            }
        }
        for (Path root : saveCompatRoots.get()) {
            try {
                for (SaveCompatChecker.Warning w : SaveCompatChecker.checkWorkspaceAgainstSaves(
                        allTexts, root.resolve("saves"))) {
                    out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.WARNING, w.code(),
                            w.message() + " Vorschlag: " + w.suggestion(), 1, 1));
                }
            } catch (IOException ignored) {
                // Unlesbare Speicherdateien brechen die übrigen Diagnosen nicht ab.
            }
        }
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
