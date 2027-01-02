package de.swfdtf.core;

import java.util.Objects;

/**
 * Bereinigt eingefügten Text ({@code #2571}): Richtungs- und Steuerzeichen entfallen, Zeilenenden werden {@code \n}.
 */
public final class PasteSanitizer {

    private PasteSanitizer() {
    }

    /**
     * Bereinigt den Text.
     *
     * @param text Inhalt der Zwischenablage
     * @return sicherer Text
     */
    public static String clean(String text) {
        String unix = Objects.requireNonNull(text, "text").replace("\r\n", "\n").replace('\r', '\n');
        StringBuilder result = new StringBuilder(unix.length());
        unix.codePoints()
                .filter(c -> c == '\n' || c == '\t' || !Character.isISOControl(c) && !isBidiControl(c))
                .forEach(result::appendCodePoint);
        return result.toString();
    }

    private static boolean isBidiControl(int c) {
        return c == 0x061C || c == 0x200E || c == 0x200F || c >= 0x202A && c <= 0x202E || c >= 0x2066 && c <= 0x2069;
    }
}
