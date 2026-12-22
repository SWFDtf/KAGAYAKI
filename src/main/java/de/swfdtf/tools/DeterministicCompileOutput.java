package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * Erzeugt ein reproduzierbares Kompilat eines Skripts: die KIR-Senkung ab dem Einstiegslabel als Text, dazu die
 * Texttabelle, mit SHA-256-Hash.
 *
 * <p>Das Kompilat hängt nur vom Quellinhalt ab. Absolute Pfade werden durch {@value #PROJECT_PLACEHOLDER} ersetzt,
 * Dateizeitstempel fließen nicht ein, Zeilenenden sind {@code \n}, und die Kodierung ist UTF-8. Zwei Builds desselben
 * Quellstands in verschiedenen Verzeichnissen liefern damit denselben Hash.
 */
public final class DeterministicCompileOutput {

    /** Platzhalter, der das absolute Projektverzeichnis im Kompilat ersetzt. */
    public static final String PROJECT_PLACEHOLDER = "<project>";

    /**
     * Ergebnis eines Kompiliervorgangs.
     *
     * @param text   normalisiertes Kompilat
     * @param sha256 SHA-256 des UTF-8-kodierten Kompilats als Kleinbuchstaben-Hex
     */
    public record Output(String text, String sha256) {

        /**
         * Prüft die Pflichtfelder.
         *
         * @throws NullPointerException bei fehlenden Feldern
         */
        public Output {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(sha256, "sha256");
        }
    }

    private DeterministicCompileOutput() {
    }

    /**
     * Kompiliert das Skript ab dem Einstiegslabel.
     *
     * @param projectRoot Projektwurzel
     * @param entryLabel  Einstiegslabel
     * @return Kompilat und Hash
     * @throws IrLowering.UnsupportedConstructException bei Konstrukten, die die KIR-Senkung nicht unterstützt
     */
    public static Output compile(Path projectRoot, String entryLabel) {
        Path root = projectRoot.toAbsolutePath().normalize();
        VJavaAst.ProjectAst project = ProjectScanner.scan(root);
        IrLowering.LoweredScript lowered = IrLowering.lowerScript(project, entryLabel);
        StringBuilder sb = new StringBuilder();
        sb.append(KagayakiIr.print(lowered.module())).append('\n');
        sb.append(textTable(lowered.texts()));
        String text = normalize(sb.toString(), root);
        return new Output(text, sha256Hex(text));
    }

    /**
     * Berechnet den SHA-256 eines Textes über seine UTF-8-Bytes.
     *
     * @param text Text
     * @return Hash als Kleinbuchstaben-Hex
     */
    public static String sha256Hex(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("SHA-256 ist in jeder Java-21-Laufzeit verfügbar", unavailable);
        }
    }

    private static String textTable(List<String> texts) {
        StringBuilder sb = new StringBuilder("texts ").append(texts.size()).append('\n');
        for (int i = 0; i < texts.size(); i++) {
            sb.append(i).append(' ').append(escape(texts.get(i))).append('\n');
        }
        return sb.toString();
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r");
    }

    private static String normalize(String text, Path root) {
        return text.replace(root.toString(), PROJECT_PLACEHOLDER).replace('\\', '/');
    }
}
