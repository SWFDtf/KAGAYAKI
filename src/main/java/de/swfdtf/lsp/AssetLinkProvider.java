package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/**
 * Dokument-Links für Asset-Pfade ({@code #5258}): {@code textDocument/documentLink}. Jeder String, der wie ein
 * Asset-Pfad aussieht (keine Leerzeichen, bekannte Asset-Endung, z. B. {@code "bg/park.png"}), wird zum klickbaren
 * Link auf die Datei im Arbeitsbereich. Fehlt die Datei, bekommt der Link kein Ziel und {@link #warnings(String)}
 * meldet eine Warnung {@value #MISSING_CODE}.
 *
 * <p>Ob und wo ein Asset liegt, entscheidet der übergebene {@link Resolution}-Auflöser (Arbeitsbereichsordner des
 * Servers). Ohne Arbeitsbereich ist nichts prüfbar: dann gibt es weder Ziel noch Warnung. Zeilen, die ein
 * {@code image}-Bild deklarieren, prüft bereits {@link DiagnosticsProvider} ({@code ASSET_MISSING}); sie bekommen
 * einen Link, aber keine zweite Warnung.</p>
 */
final class AssetLinkProvider {

    /** Diagnose-Code für ein fehlendes verlinktes Asset. */
    static final String MISSING_CODE = "ASSET_LINK_MISSING";

    private static final Set<String> EXTENSIONS = Set.of(
            "png", "jpg", "jpeg", "webp", "bmp", "tga", "gif", "ktx2",
            "ogg", "oga", "wav", "wave", "mp3", "flac", "opus",
            "mp4", "webm", "ogv",
            "obj", "mtl", "glb", "gltf",
            "ttf", "otf", "woff", "woff2", "vjava");

    /**
     * Ergebnis der Auflösung eines Asset-Pfads.
     *
     * @param verifiable {@code false}, wenn es keinen Arbeitsbereich gibt und die Existenz nicht prüfbar ist
     * @param uri        Datei-URI des gefundenen Assets, {@code null} wenn es fehlt (oder nicht prüfbar ist)
     */
    record Resolution(boolean verifiable, String uri) {

        /**
         * Liefert die Auflösung eines vorhandenen Assets.
         *
         * @param uri Datei-URI
         * @return Auflösung
         */
        static Resolution found(String uri) {
            return new Resolution(true, uri);
        }

        /**
         * Liefert die Auflösung eines fehlenden Assets.
         *
         * @return Auflösung
         */
        static Resolution missing() {
            return new Resolution(true, null);
        }

        /**
         * Liefert die Auflösung, wenn die Existenz nicht prüfbar ist.
         *
         * @return Auflösung
         */
        static Resolution unverifiable() {
            return new Resolution(false, null);
        }
    }

    /** Fundstelle eines Asset-Pfads in einem String. */
    private record Hit(int start, int end, String path, int line, int column, boolean imageDecl) {
    }

    private final AnalysisDatabase db;
    private final Function<String, Resolution> resolver;

    /**
     * Erzeugt den Provider.
     *
     * @param db       Analysedatenbank
     * @param resolver löst einen Asset-Pfad gegen den Arbeitsbereich auf
     */
    AssetLinkProvider(AnalysisDatabase db, Function<String, Resolution> resolver) {
        this.db = db;
        this.resolver = resolver;
    }

    /**
     * Liefert die Dokument-Links eines Dokuments.
     *
     * @param uri Dokument-URI
     * @return Array von {@code DocumentLink}; der Bereich liegt innerhalb der Anführungszeichen
     * @throws IllegalArgumentException wenn das Dokument unbekannt ist
     */
    JsonArray links(String uri) {
        String text = textOf(uri);
        LspTextLines lines = new LspTextLines(text);
        JsonArray out = new JsonArray();
        for (Hit hit : hits(uri, text, lines)) {
            Resolution r = resolver.apply(hit.path());
            JsonObject link = new JsonObject();
            link.add("range", lines.range(hit.start(), hit.end()));
            if (r.uri() != null) {
                link.addProperty("target", r.uri());
                link.addProperty("tooltip", "Asset öffnen: " + hit.path());
            } else if (r.verifiable()) {
                link.addProperty("tooltip", "Asset nicht gefunden: " + hit.path());
            }
            out.add(link);
        }
        return out;
    }

    /**
     * Liefert die Warnungen für Asset-Pfade, deren Datei im Arbeitsbereich fehlt.
     *
     * @param uri Dokument-URI
     * @return Warnungen (Zeile und Spalte 1-basiert, Spalte ist der Beginn des Pfads)
     */
    List<AnalysisDatabase.Diagnostic> warnings(String uri) {
        List<AnalysisDatabase.Diagnostic> out = new ArrayList<>();
        String text = db.fileText(uri);
        if (text == null) {
            return out;
        }
        for (Hit hit : hits(uri, text, new LspTextLines(text))) {
            Resolution r = resolver.apply(hit.path());
            if (r.verifiable() && r.uri() == null && !hit.imageDecl()) {
                out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.WARNING, MISSING_CODE,
                        "Asset nicht gefunden: " + hit.path(), hit.line() + 1, hit.column() + 1));
            }
        }
        return out;
    }

    /**
     * Prüft, ob ein Stringinhalt wie ein Asset-Pfad aussieht.
     *
     * @param content Inhalt ohne Anführungszeichen
     * @return {@code true} bei Pfad ohne Leerraum mit bekannter Asset-Endung
     */
    static boolean looksLikeAssetPath(String content) {
        if (content.isEmpty() || content.length() > 260) {
            return false;
        }
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (!(Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == '.' || c == '/')) {
                return false;
            }
        }
        int dot = content.lastIndexOf('.');
        if (dot <= 0 || dot == content.length() - 1 || content.endsWith("/")) {
            return false;
        }
        return EXTENSIONS.contains(content.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    private List<Hit> hits(String uri, String text, LspTextLines lines) {
        List<Hit> out = new ArrayList<>();
        for (SyntaxToken t : db.parse(uri).syntax().root().tokens()) {
            if (t.kind() != VJavaSyntaxKind.STRING || t.text().length() < 3) {
                continue;
            }
            String raw = t.text();
            char q = raw.charAt(0);
            if ((q != '"' && q != '\'') || raw.charAt(raw.length() - 1) != q) {
                continue;
            }
            String content = raw.substring(1, raw.length() - 1);
            if (!looksLikeAssetPath(content)) {
                continue;
            }
            int start = t.offset() + 1;
            int line = lines.lineOf(start);
            boolean imageDecl = lines.lineText(line).stripLeading().startsWith("image ");
            out.add(new Hit(start, start + content.length(), content, line, lines.columnOf(start) - 1, imageDecl));
        }
        return out;
    }

    private String textOf(String uri) {
        String text = db.fileText(uri);
        if (text == null) {
            throw new IllegalArgumentException("Unbekanntes Dokument: " + uri);
        }
        return text;
    }
}
