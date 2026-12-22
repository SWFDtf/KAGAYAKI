package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Typprüfung für Asset-Verweise ({@code #5267}). Jeder Verweis hat einen erwarteten Asset-Typ aus seinem Kontext:
 * ein {@code image}-Bild ist ein Bild, ein {@code play}-Kanal ist Audio, ein {@code {font=…}}-Tag ist eine Schrift.
 * Passt die Dateiendung zu einem anderen bekannten Typ, meldet {@value #TYPE_MISMATCH} einen Fehler, auch wenn die
 * Datei fehlt. Existenz melden weiterhin {@code ASSET_MISSING} und {@code ASSET_LINK_MISSING}, damit nichts doppelt
 * erscheint. Format per Dateikopf und erwartete Abmessungen sind hier nicht geprüft.
 */
final class AssetReferenceChecker {

    /** Diagnosecode für einen Verweis auf ein Asset des falschen Typs. */
    static final String TYPE_MISMATCH = "ASSET_TYPE_MISMATCH";

    /** Bekannte Asset-Typen. */
    enum Kind { IMAGE, AUDIO, FONT }

    private static final Map<String, Kind> EXTENSIONS = Map.ofEntries(
            Map.entry("png", Kind.IMAGE), Map.entry("jpg", Kind.IMAGE), Map.entry("jpeg", Kind.IMAGE),
            Map.entry("webp", Kind.IMAGE), Map.entry("bmp", Kind.IMAGE), Map.entry("tga", Kind.IMAGE),
            Map.entry("gif", Kind.IMAGE), Map.entry("ktx2", Kind.IMAGE),
            Map.entry("ogg", Kind.AUDIO), Map.entry("oga", Kind.AUDIO), Map.entry("wav", Kind.AUDIO),
            Map.entry("wave", Kind.AUDIO), Map.entry("mp3", Kind.AUDIO), Map.entry("flac", Kind.AUDIO),
            Map.entry("opus", Kind.AUDIO),
            Map.entry("ttf", Kind.FONT), Map.entry("otf", Kind.FONT), Map.entry("woff", Kind.FONT),
            Map.entry("woff2", Kind.FONT));

    private static final Pattern IMAGE_DECL = Pattern.compile("^\\s*image\\s[^=]*=\\s*\"([^\"]*)\"");
    private static final Pattern PLAY = Pattern.compile("^\\s*play\\s+\\w+\\s+\"([^\"]*)\"");
    private static final Pattern FONT_TAG = Pattern.compile("\\{font=([^}]*)\\}");

    private AssetReferenceChecker() {
    }

    /**
     * Prüft alle Asset-Verweise eines Dokuments auf den erwarteten Typ.
     *
     * @param db  Analysedatenbank
     * @param uri Dokument-URI
     * @return Fehler je falschem Verweis (Zeile und Spalte 1-basiert, Spalte ist der Beginn des Pfads)
     */
    static List<AnalysisDatabase.Diagnostic> check(AnalysisDatabase db, String uri) {
        List<AnalysisDatabase.Diagnostic> out = new ArrayList<>();
        String text = db.fileText(uri);
        if (text == null) {
            return out;
        }
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            check(out, i + 1, line, IMAGE_DECL, Kind.IMAGE);
            check(out, i + 1, line, PLAY, Kind.AUDIO);
            check(out, i + 1, line, FONT_TAG, Kind.FONT);
        }
        return out;
    }

    /**
     * Liefert den Asset-Typ einer Datei nach ihrer Endung.
     *
     * @param path Asset-Pfad
     * @return Typ oder {@code null} bei unbekannter Endung
     */
    static Kind kindOf(String path) {
        int dot = path.lastIndexOf('.');
        if (dot < 0) {
            return null;
        }
        return EXTENSIONS.get(path.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    private static void check(List<AnalysisDatabase.Diagnostic> out, int lineNo, String line, Pattern pattern,
                              Kind expected) {
        Matcher m = pattern.matcher(line);
        while (m.find()) {
            String path = m.group(1);
            Kind actual = kindOf(path);
            if (actual != null && actual != expected) {
                out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.ERROR, TYPE_MISMATCH,
                        "Asset-Typ passt nicht: erwartet " + label(expected) + ", gefunden " + label(actual)
                                + " (" + path + ")", lineNo, m.start(1) + 1));
            }
        }
    }

    private static String label(Kind kind) {
        return switch (kind) {
            case IMAGE -> "Bild";
            case AUDIO -> "Audio";
            case FONT -> "Schrift";
        };
    }
}
