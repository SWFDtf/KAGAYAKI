package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Findet unsichtbare Zeichen aus Word oder Google Docs ({@code #2738}) und bringt {@code .vjava}-Dateien auf NFC
 * mit {@code LF} ({@code #2760}).
 *
 * <p>Aufruf: {@code HiddenCharSanitizer <ordner> [--fix]}; Exit-Code 1, solange Befunde offen sind.</p>
 */
public final class HiddenCharSanitizer {

    private HiddenCharSanitizer() {
    }

    private static boolean removable(int cp) {
        return cp == 0x200B || cp == 0xFEFF || cp == 0x00AD || cp == 0x2060;
    }

    private static boolean smartSpace(int cp) {
        return cp == 0x00A0 || cp == 0x2007 || cp >= 0x2000 && cp <= 0x200A;
    }

    /**
     * Sucht versteckte Zeichen, NFD und CR.
     *
     * @param text Dateiinhalt
     * @return ein Befund je verstecktem Zeichen mit Zeile und Spalte, dazu NFD und {@code CR}
     */
    public static List<QaFinding> scan(String text) {
        List<QaFinding> findings = new ArrayList<>();
        int line = 1;
        int column = 1;
        for (int i = 0; i < text.length();) {
            int cp = text.codePointAt(i);
            if (removable(cp) || smartSpace(cp)) {
                findings.add(new QaFinding("HIDDEN_CHARACTER", VJavaLinter.Severity.WARNING,
                        String.format(Locale.ROOT, "U+%04X in Zeile %d, Spalte %d", cp, line, column)));
            }
            column = cp == '\n' ? 1 : column + 1;
            line += cp == '\n' ? 1 : 0;
            i += Character.charCount(cp);
        }
        if (!Normalizer.isNormalized(text, Normalizer.Form.NFC)) {
            findings.add(new QaFinding("NOT_NFC", VJavaLinter.Severity.WARNING, "zerlegte Zeichen (NFD)"));
        }
        if (text.indexOf('\r') >= 0) {
            findings.add(new QaFinding("CRLF_LINE_ENDINGS", VJavaLinter.Severity.WARNING, "Zeilenenden mit CR"));
        }
        return findings;
    }

    /**
     * Bereinigt einen Text.
     *
     * @param text Dateiinhalt
     * @return ohne unsichtbare Zeichen, Sonderleerzeichen als Leerzeichen, NFC und {@code LF}
     */
    public static String strip(String text) {
        StringBuilder out = new StringBuilder(text.length());
        text.replace("\r\n", "\n").replace('\r', '\n').codePoints()
                .filter(cp -> !removable(cp))
                .forEach(cp -> out.appendCodePoint(smartSpace(cp) ? ' ' : cp));
        return Normalizer.normalize(out, Normalizer.Form.NFC);
    }

    /**
     * Prüft alle {@code .vjava}-Dateien unter {@code root}.
     *
     * @param root Projektordner
     * @param fix  Dateien bereinigen
     * @return Befunde als {@code Datei: Meldung}, vor dem Bereinigen
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static List<String> run(Path root, boolean fix) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(p -> p.toString().endsWith(".vjava") && Files.isRegularFile(p)).sorted().toList();
        }
        List<String> findings = new ArrayList<>();
        for (Path file : files) {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            List<QaFinding> found = scan(text);
            found.forEach(f -> findings.add(root.relativize(file) + ": " + f.message()));
            if (fix && !found.isEmpty()) {
                Files.writeString(file, strip(text), StandardCharsets.UTF_8);
            }
        }
        return findings;
    }

    /**
     * Kommandozeile.
     *
     * @param args Ordner und wahlweise {@code --fix}
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        if (args.length < 1) {
            System.err.println("Aufruf: HiddenCharSanitizer <ordner> [--fix]");
            System.exit(2);
        }
        boolean fix = args.length > 1 && args[1].equals("--fix");
        List<String> findings = run(Path.of(args[0]), fix);
        findings.forEach(System.out::println);
        System.exit(fix || findings.isEmpty() ? 0 : 1);
    }
}
