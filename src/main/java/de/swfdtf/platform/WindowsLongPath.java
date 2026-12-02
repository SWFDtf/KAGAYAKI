package de.swfdtf.platform;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Normalisiert Windows-Pfade für Aufrufe, die kein automatisches Langpfad-Handling kennen ({@code #5432}).
 *
 * <p>Win32 begrenzt Pfade ohne Präfix auf {@code MAX_PATH} = 260 Zeichen inklusive abschließender NUL. Ab
 * {@value #PREFIX_THRESHOLD} Zeichen setzt {@link #toExtended(String)} das {@code \\?\}-Präfix (UNC:
 * {@code \\?\UNC\server\share}). Weil {@code \\?\} die Win32-Normalisierung abschaltet, werden vorher
 * Schrägstriche vereinheitlicht sowie {@code .}, {@code ..} und doppelte Trenner aufgelöst. Unicode (Japanisch,
 * Emoji als Surrogatpaare) bleibt Zeichen für Zeichen erhalten — es wird nur die Trennerstruktur umgeschrieben.
 * Java-NIO setzt das Präfix für eigene Dateizugriffe meist selbst; wichtig ist die Normalisierung für native
 * Verbraucher (STB, OpenAL-Loader, Kindprozesse). Zustandslos, thread-sicher.</p>
 */
public final class WindowsLongPath {

    /** Ab dieser Länge (in {@code char}) wird das Präfix gesetzt. */
    public static final int PREFIX_THRESHOLD = 260;
    /** Erweitertes Präfix. */
    public static final String EXTENDED_PREFIX = "\\\\?\\";

    private WindowsLongPath() {
    }

    /**
     * Liefert den Pfad für native/E-A-Aufrufe: unter Windows mit Präfix bei langen Pfaden, sonst unverändert.
     *
     * @param path Pfad
     * @return Pfad für E/A
     */
    public static Path forIo(Path path) {
        Objects.requireNonNull(path, "path");
        if (File.separatorChar != '\\') {
            return path;
        }
        return Path.of(toExtended(path.toAbsolutePath().toString()));
    }

    /**
     * Wandelt einen absoluten Windows-Pfad bei Länge ab {@value #PREFIX_THRESHOLD} in die
     * {@code \\?\}-Form um; kürzere, relative und bereits erweiterte Pfade bleiben unverändert.
     *
     * @param path Pfadtext ({@code C:\…}, {@code C:/…} oder {@code \\server\share\…})
     * @return Pfadtext für Win32
     */
    public static String toExtended(String path) {
        Objects.requireNonNull(path, "path");
        if (path.startsWith(EXTENDED_PREFIX) || path.startsWith("\\\\.\\") || path.length() < PREFIX_THRESHOLD) {
            return path;
        }
        String unified = path.replace('/', '\\');
        if (unified.startsWith("\\\\")) {
            String rest = unified.substring(2);
            String normalized = normalize(rest);
            return EXTENDED_PREFIX + "UNC\\" + normalized;
        }
        boolean drive = unified.length() >= 3 && Character.isLetter(unified.charAt(0)) && unified.charAt(1) == ':'
                && unified.charAt(2) == '\\';
        if (!drive) {
            return path;
        }
        return EXTENDED_PREFIX + unified.substring(0, 2) + "\\" + normalize(unified.substring(3));
    }

    private static String normalize(String relative) {
        Deque<String> parts = new ArrayDeque<>();
        for (String part : relative.split("\\\\")) {
            if (part.isEmpty() || part.equals(".")) {
                continue;
            }
            if (part.equals("..")) {
                if (!parts.isEmpty()) {
                    parts.removeLast();
                }
                continue;
            }
            parts.addLast(part);
        }
        return String.join("\\", parts);
    }
}
