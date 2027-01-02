package de.swfdtf.tools;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Liest die Einbettungsrechte ({@code OS/2.fsType}) der Projektschriften ({@code #2742}). */
public final class FontLicenseAuditor {

    private static final int OS2 = 0x4F532F32;
    private static final int COLLECTION = 0x74746366;

    private FontLicenseAuditor() {
    }

    /**
     * Prüft die Einbettungsrechte einer Schrift.
     *
     * @param font Inhalt einer {@code .ttf}/{@code .otf}/{@code .ttc}
     * @return {@code true}, wenn die (erste) Schrift „Restricted License Embedding“ setzt
     */
    public static boolean isRestricted(byte[] font) {
        try {
            ByteBuffer data = ByteBuffer.wrap(font);
            int start = data.getInt(0) == COLLECTION ? data.getInt(12) : 0;
            int tables = data.getShort(start + 4) & 0xFFFF;
            for (int i = 0; i < tables; i++) {
                int record = start + 12 + i * 16;
                if (data.getInt(record) == OS2) {
                    // Bei mehreren Rechte-Bits gilt das freizügigste.
                    return (data.getShort(data.getInt(record + 8) + 8) & 0x000E) == 0x0002;
                }
            }
            return false;
        } catch (IndexOutOfBoundsException broken) {
            return false;
        }
    }

    /**
     * Sucht Schriften mit gesperrter Einbettung.
     *
     * @param project Projektordner
     * @return Schriften unter {@code assets/}, die nicht eingebettet werden dürfen
     * @throws IOException bei Lesefehlern
     */
    public static List<String> restrictedFonts(Path project) throws IOException {
        Path assets = project.resolve("assets");
        if (!Files.isDirectory(assets)) {
            return List.of();
        }
        List<Path> fonts;
        try (Stream<Path> walk = Files.walk(assets)) {
            fonts = walk.filter(file -> file.getFileName().toString().toLowerCase(Locale.ROOT)
                    .matches(".*\\.(ttf|otf|ttc)") && Files.isRegularFile(file)).sorted().toList();
        }
        List<String> restricted = new java.util.ArrayList<>();
        for (Path font : fonts) {
            if (isRestricted(Files.readAllBytes(font))) {
                restricted.add(project.relativize(font).toString().replace('\\', '/'));
            }
        }
        return restricted;
    }
}
