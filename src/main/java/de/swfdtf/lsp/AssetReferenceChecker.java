package de.swfdtf.lsp;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Existenz-, Typ-, Format- und Dimensionsprüfung für Asset-Verweise ({@code #5267}).
 *
 * <p>Jeder Verweis hat einen erwarteten Asset-Typ aus seinem Kontext: ein {@code image}-Bild ist ein Bild,
 * {@code play}/{@code voice} ist Audio, ein {@code {font=…}}-Tag ist eine Schrift. Passt die Dateiendung oder
 * der tatsächliche Dateikopf (Magic Bytes) zu einem anderen bekannten Typ, meldet {@value #TYPE_MISMATCH} einen
 * Fehler. Ist ein Asset-Auflöser gesetzt, werden zusätzlich Existenz ({@value #MISSING}), gültiger Dateikopf
 * ({@value #INVALID_FORMAT}) und Bildabmessungen ({@value #INVALID_DIMENSIONS}, inkl. optionaler
 * {@code @expect-size WxH}-Vorgabe) ohne {@code java.awt} geprüft.</p>
 */
final class AssetReferenceChecker {

    /** Diagnosecode für einen Verweis auf ein Asset des falschen Typs. */
    static final String TYPE_MISMATCH = "ASSET_TYPE_MISMATCH";

    /** Diagnosecode für ein fehlendes Asset. */
    static final String MISSING = "ASSET_MISSING";

    /** Diagnosecode für einen ungültigen oder beschädigten Dateikopf. */
    static final String INVALID_FORMAT = "ASSET_INVALID_FORMAT";

    /** Diagnosecode für ungültige oder von der Vorgabe abweichende Bildabmessungen. */
    static final String INVALID_DIMENSIONS = "ASSET_INVALID_DIMENSIONS";

    /** Maximal zulässige Bildkantenlänge in Pixeln. */
    static final int MAX_IMAGE_DIMENSION = 16_384;

    private static final int HEADER_PROBE_BYTES = 32;

    /** Bekannte Asset-Typen. */
    enum Kind { IMAGE, AUDIO, FONT }

    /**
     * Gelesene Bildabmessungen in Pixeln.
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     */
    record Dimensions(int width, int height) {
    }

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
    private static final Pattern VOICE = Pattern.compile("^\\s*voice\\s+\"([^\"]*)\"");
    private static final Pattern FONT_TAG = Pattern.compile("\\{font=([^}]*)\\}");
    private static final Pattern EXPECT_SIZE = Pattern.compile("@expect-size\\s+(\\d+)x(\\d+)",
            Pattern.CASE_INSENSITIVE);

    private AssetReferenceChecker() {
    }

    /**
     * Prüft alle Asset-Verweise eines Dokuments auf den erwarteten Typ (ohne Dateisystemzugriff).
     *
     * @param db  Analysedatenbank
     * @param uri Dokument-URI
     * @return Fehler je falschem Verweis (Zeile und Spalte 1-basiert, Spalte ist der Beginn des Pfads)
     */
    static List<AnalysisDatabase.Diagnostic> check(AnalysisDatabase db, String uri) {
        return check(db, uri, null, true);
    }

    /**
     * Prüft alle Asset-Verweise eines Dokuments auf Typ, Existenz, Dateikopf-Format und Bildabmessungen.
     *
     * @param db            Analysedatenbank
     * @param uri           Dokument-URI
     * @param assetResolver löst einen Asset-Pfad zu einem Dateipfad auf oder liefert {@code null}, wenn kein
     *                      Arbeitsbereich prüfbar ist
     * @return Diagnosen (Zeile und Spalte 1-basiert)
     */
    static List<AnalysisDatabase.Diagnostic> check(AnalysisDatabase db, String uri,
                                                   Function<String, Path> assetResolver) {
        return check(db, uri, assetResolver, true);
    }

    /**
     * Prüft alle Asset-Verweise eines Dokuments auf Typ, Existenz, Dateikopf-Format und Bildabmessungen.
     *
     * @param db                 Analysedatenbank
     * @param uri                Dokument-URI
     * @param assetResolver      löst einen Asset-Pfad zu einem Dateipfad auf oder {@code null}
     * @param reportMissingImage ob fehlende {@code image}-Dateien gemeldet werden (im {@link DiagnosticsProvider}
     *                           bereits separat lokalisiert gemeldet)
     * @return Diagnosen (Zeile und Spalte 1-basiert)
     */
    static List<AnalysisDatabase.Diagnostic> check(AnalysisDatabase db, String uri,
                                                   Function<String, Path> assetResolver,
                                                   boolean reportMissingImage) {
        List<AnalysisDatabase.Diagnostic> out = new ArrayList<>();
        String text = db.fileText(uri);
        if (text == null) {
            return out;
        }
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            Dimensions expectedSize = parseExpectedSize(i > 0 ? lines[i - 1] : "", line);
            checkLine(out, i + 1, line, IMAGE_DECL, Kind.IMAGE, assetResolver, reportMissingImage, expectedSize);
            checkLine(out, i + 1, line, PLAY, Kind.AUDIO, assetResolver, true, null);
            checkLine(out, i + 1, line, VOICE, Kind.AUDIO, assetResolver, true, null);
            checkLine(out, i + 1, line, FONT_TAG, Kind.FONT, assetResolver, true, null);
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

    /**
     * Erkennt den Asset-Typ anhand der Dateikopf-Magic-Bytes.
     *
     * @param header erste Bytes der Datei
     * @return erkannter Typ oder {@code null} bei unbekanntem Format
     */
    static Kind detectFormatKind(byte[] header) {
        if (header == null || header.length < 2) {
            return null;
        }
        // Bildformate: PNG, JPEG, GIF, WebP, BMP, KTX2
        if (startsWith(header, new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})) {
            return Kind.IMAGE;
        }
        if (header.length >= 3 && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF) {
            return Kind.IMAGE;
        }
        if (startsWithAscii(header, "GIF87a") || startsWithAscii(header, "GIF89a")) {
            return Kind.IMAGE;
        }
        if (header.length >= 12 && startsWithAscii(header, "RIFF") && matchesAsciiAt(header, 8, "WEBP")) {
            return Kind.IMAGE;
        }
        if (header[0] == 'B' && header[1] == 'M') {
            return Kind.IMAGE;
        }
        if (startsWith(header, new byte[] {(byte) 0xAB, 'K', 'T', 'X', ' ', '2', '0', (byte) 0xBB})) {
            return Kind.IMAGE;
        }
        // Audioformate: OGG, WAV, FLAC, MP3
        if (startsWithAscii(header, "OggS") || startsWithAscii(header, "fLaC") || startsWithAscii(header, "ID3")) {
            return Kind.AUDIO;
        }
        if (header.length >= 12 && startsWithAscii(header, "RIFF") && matchesAsciiAt(header, 8, "WAVE")) {
            return Kind.AUDIO;
        }
        if ((header[0] & 0xFF) == 0xFF && (header[1] & 0xE0) == 0xE0) {
            return Kind.AUDIO;
        }
        // Schriftformate: TTF, OTF, WOFF, WOFF2
        if (startsWith(header, new byte[] {0x00, 0x01, 0x00, 0x00}) || startsWithAscii(header, "true")
                || startsWithAscii(header, "OTTO") || startsWithAscii(header, "wOFF")
                || startsWithAscii(header, "wOF2")) {
            return Kind.FONT;
        }
        return null;
    }

    /**
     * Liest Bildabmessungen aus PNG-, GIF- oder BMP-Dateiköpfen ohne {@code java.awt}.
     *
     * @param header erste Bytes der Bilddatei (mindestens 26 Byte für PNG/BMP, 10 Byte für GIF)
     * @return Abmessungen oder leer bei anderen Formaten
     */
    static Optional<Dimensions> readImageDimensions(byte[] header) {
        if (header == null) {
            return Optional.empty();
        }
        // PNG IHDR: Breite an Offset 16..19 (Big-Endian), Höhe an Offset 20..23
        if (header.length >= 24 && startsWith(header, new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})
                && matchesAsciiAt(header, 12, "IHDR")) {
            int width = readIntBe(header, 16);
            int height = readIntBe(header, 20);
            return Optional.of(new Dimensions(width, height));
        }
        // GIF: Breite an Offset 6..7 (Little-Endian), Höhe an Offset 8..9
        if (header.length >= 10 && (startsWithAscii(header, "GIF87a") || startsWithAscii(header, "GIF89a"))) {
            int width = (header[6] & 0xFF) | ((header[7] & 0xFF) << 8);
            int height = (header[8] & 0xFF) | ((header[9] & 0xFF) << 8);
            return Optional.of(new Dimensions(width, height));
        }
        // BMP DIB Header: Breite an Offset 18..21 (Little-Endian), Höhe an Offset 22..25
        if (header.length >= 26 && header[0] == 'B' && header[1] == 'M') {
            int width = readIntLe(header, 18);
            int height = Math.abs(readIntLe(header, 22));
            return Optional.of(new Dimensions(width, height));
        }
        return Optional.empty();
    }

    private static void checkLine(List<AnalysisDatabase.Diagnostic> out, int lineNo, String line, Pattern pattern,
                                  Kind expected, Function<String, Path> assetResolver, boolean reportMissing,
                                  Dimensions expectedSize) {
        Matcher m = pattern.matcher(line);
        while (m.find()) {
            String path = m.group(1).trim();
            int col = m.start(1) + 1;
            Kind extKind = kindOf(path);
            if (extKind != null && extKind != expected) {
                out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.ERROR, TYPE_MISMATCH,
                        "Asset-Typ passt nicht: erwartet " + label(expected) + ", gefunden " + label(extKind)
                                + " (" + path + ")", lineNo, col));
                continue;
            }
            if (assetResolver == null || path.isEmpty()) {
                continue;
            }
            Path file = assetResolver.apply(path);
            if (file == null) {
                continue;
            }
            if (!Files.isRegularFile(file)) {
                if (reportMissing) {
                    out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.WARNING, MISSING,
                            "Asset nicht gefunden: " + path, lineNo, col));
                }
                continue;
            }
            inspectExistingFile(out, lineNo, col, path, file, expected, expectedSize, reportMissing);
        }
    }

    private static void inspectExistingFile(List<AnalysisDatabase.Diagnostic> out, int lineNo, int col, String path,
                                            Path file, Kind expected, Dimensions expectedSize, boolean strictTiny) {
        byte[] header = readHeader(file);
        if (header == null || (!strictTiny && header.length < 4)) {
            return;
        }
        Kind headerKind = detectFormatKind(header);
        if (headerKind == null) {
            out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.ERROR, INVALID_FORMAT,
                    "Ungültiges oder nicht erkanntes Asset-Format für " + label(expected) + " (" + path + ")",
                    lineNo, col));
            return;
        }
        if (headerKind != expected) {
            out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.ERROR, TYPE_MISMATCH,
                    "Asset-Typ passt nicht (Dateikopf): erwartet " + label(expected) + ", gefunden "
                            + label(headerKind) + " (" + path + ")", lineNo, col));
            return;
        }
        if (expected == Kind.IMAGE) {
            Optional<Dimensions> dims = readImageDimensions(header);
            if (dims.isPresent()) {
                Dimensions actual = dims.get();
                if (actual.width() <= 0 || actual.height() <= 0
                        || actual.width() > MAX_IMAGE_DIMENSION || actual.height() > MAX_IMAGE_DIMENSION) {
                    out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.ERROR, INVALID_DIMENSIONS,
                            "Ungültige Bildabmessungen " + actual.width() + "x" + actual.height()
                                    + " (" + path + ")", lineNo, col));
                } else if (expectedSize != null && !actual.equals(expectedSize)) {
                    out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.ERROR, INVALID_DIMENSIONS,
                            "Bildabmessungen weichen ab: erwartet " + expectedSize.width() + "x"
                                    + expectedSize.height() + ", gefunden " + actual.width() + "x"
                                    + actual.height() + " (" + path + ")", lineNo, col));
                }
            }
        }
    }

    private static Dimensions parseExpectedSize(String previousLine, String currentLine) {
        Matcher m = EXPECT_SIZE.matcher(currentLine);
        if (!m.find()) {
            String trimmed = previousLine.strip();
            if (!trimmed.startsWith("#") && !trimmed.startsWith("//")) {
                return null;
            }
            m = EXPECT_SIZE.matcher(trimmed);
            if (!m.find()) {
                return null;
            }
        }
        return new Dimensions(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
    }

    private static byte[] readHeader(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            return in.readNBytes(HEADER_PROBE_BYTES);
        } catch (IOException e) {
            return null;
        }
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean startsWithAscii(byte[] data, String prefix) {
        return matchesAsciiAt(data, 0, prefix);
    }

    private static boolean matchesAsciiAt(byte[] data, int offset, String ascii) {
        byte[] expected = ascii.getBytes(StandardCharsets.US_ASCII);
        if (data.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (data[offset + i] != expected[i]) {
                return false;
            }
        }
        return true;
    }

    private static int readIntBe(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 24)
                | ((data[offset + 1] & 0xFF) << 16)
                | ((data[offset + 2] & 0xFF) << 8)
                | (data[offset + 3] & 0xFF);
    }

    private static int readIntLe(byte[] data, int offset) {
        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8)
                | ((data[offset + 2] & 0xFF) << 16)
                | ((data[offset + 3] & 0xFF) << 24);
    }

    private static String label(Kind kind) {
        return switch (kind) {
            case IMAGE -> "Bild";
            case AUDIO -> "Audio";
            case FONT -> "Schrift";
        };
    }
}
