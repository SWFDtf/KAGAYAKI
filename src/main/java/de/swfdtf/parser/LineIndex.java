package de.swfdtf.parser;

import java.util.Arrays;
import java.util.Objects;

/**
 * Präzise Quellpositions-Tabelle ({@code #5248}): rechnet zwischen UTF-8-Byte-Offset, UTF-16-Offset und
 * {@code (Zeile, UTF-16-Spalte)} um.
 *
 * <p><b>Konventionen:</b></p>
 * <ul>
 *   <li>Zeilen und Spalten sind 0-basiert; die Spalte zählt UTF-16-Code-Units (wie LSP und {@link String#charAt}).</li>
 *   <li>Zeilenumbrüche sind {@code \n}, {@code \r\n} (ein Umbruch) und einzelnes {@code \r}. Der Umbruch gehört zur
 *       Zeile, die er beendet; Text mit abschließendem Umbruch endet in einer leeren letzten Zeile.</li>
 *   <li>Zwischen {@code \r} und {@code \n} liegt eine gültige Position (Spalte = Inhaltslänge + 1), damit die
 *       Zuordnung über alle gültigen Byte-Offsets bijektiv bleibt.</li>
 *   <li>Byte-Offsets zählen UTF-8 wie {@link String#getBytes(java.nio.charset.Charset)}: Surrogatpaare belegen
 *       4 Byte, einzelne (unpaarige) Surrogate 1 Byte ({@code ?}-Ersatz). Gültig sind nur Offsets auf
 *       Zeichengrenzen; ein Offset oder eine Spalte mitten in einem Surrogatpaar wirft
 *       {@link IllegalArgumentException}.</li>
 * </ul>
 *
 * <p><b>Aufwand:</b> Aufbau {@code O(n)}; Zeilensuche {@code O(log Zeilen)}; reine ASCII-Zeilen werden in
 * {@code O(1)} umgerechnet, Zeilen mit Mehrbyte-Zeichen durch einen Scan nur dieser einen Zeile.</p>
 */
public final class LineIndex {

    private final String text;
    private final int[] lineStartChar;
    private final int[] lineStartByte;
    private final int totalBytes;

    /**
     * Baut den Index für einen Text.
     *
     * @param text Quelltext (nicht {@code null})
     */
    public LineIndex(String text) {
        this.text = Objects.requireNonNull(text, "text");
        int n = text.length();
        int[] chars = new int[16];
        int[] bytes = new int[16];
        int lines = 1;
        int byteCount = 0;
        for (int i = 0; i < n; i++) {
            char c = text.charAt(i);
            if (c == '\r' || c == '\n') {
                byteCount++;
                if (c == '\r' && i + 1 < n && text.charAt(i + 1) == '\n') {
                    byteCount++;
                    i++;
                }
                if (lines == chars.length) {
                    chars = Arrays.copyOf(chars, lines * 2);
                    bytes = Arrays.copyOf(bytes, lines * 2);
                }
                chars[lines] = i + 1;
                bytes[lines] = byteCount;
                lines++;
            } else if (Character.isHighSurrogate(c) && i + 1 < n && Character.isLowSurrogate(text.charAt(i + 1))) {
                byteCount += 4;
                i++;
            } else {
                byteCount += unitBytes(c);
            }
        }
        this.lineStartChar = Arrays.copyOf(chars, lines);
        this.lineStartByte = Arrays.copyOf(bytes, lines);
        this.totalBytes = byteCount;
    }

    /**
     * Zeile und UTF-16-Spalte einer Position (beide 0-basiert).
     *
     * @param line   Zeile
     * @param column UTF-16-Spalte innerhalb der Zeile
     */
    public record Position(int line, int column) {
    }

    /**
     * Liefert die Zeilenanzahl (mindestens 1).
     *
     * @return Anzahl der Zeilen
     */
    public int lineCount() {
        return lineStartChar.length;
    }

    /**
     * Liefert die Länge des Textes in UTF-16-Code-Units.
     *
     * @return Länge
     */
    public int length() {
        return text.length();
    }

    /**
     * Liefert die Länge des Textes in UTF-8-Byte.
     *
     * @return Bytezahl
     */
    public int byteLength() {
        return totalBytes;
    }

    /**
     * Liefert den UTF-16-Offset des Zeilenanfangs.
     *
     * @param line 0-basierte Zeile
     * @return Offset des ersten Zeichens der Zeile
     * @throws IllegalArgumentException wenn die Zeile nicht existiert
     */
    public int lineStart(int line) {
        checkLine(line);
        return lineStartChar[line];
    }

    /**
     * Liefert den UTF-8-Byte-Offset des Zeilenanfangs.
     *
     * @param line 0-basierte Zeile
     * @return Byte-Offset des ersten Zeichens der Zeile
     * @throws IllegalArgumentException wenn die Zeile nicht existiert
     */
    public int lineStartByte(int line) {
        checkLine(line);
        return lineStartByte[line];
    }

    /**
     * Rechnet einen UTF-8-Byte-Offset in eine Position um.
     *
     * @param byteOffset Offset {@code 0..byteLength()} auf einer Zeichengrenze
     * @return Zeile und UTF-16-Spalte
     * @throws IllegalArgumentException bei Offset außerhalb des Textes oder mitten in einem Zeichen
     */
    public Position positionAtByte(int byteOffset) {
        if (byteOffset < 0 || byteOffset > totalBytes) {
            throw new IllegalArgumentException("Byte-Offset außerhalb des Textes: " + byteOffset);
        }
        int line = floorLine(lineStartByte, byteOffset);
        int start = lineStartChar[line];
        if (isSimple(line)) {
            return new Position(line, byteOffset - lineStartByte[line]);
        }
        int bytes = lineStartByte[line];
        int i = start;
        while (bytes < byteOffset) {
            int w = unitWidth(i);
            bytes += w == 2 ? 4 : unitBytes(text.charAt(i));
            i += w;
        }
        if (bytes != byteOffset) {
            throw new IllegalArgumentException("Byte-Offset liegt mitten in einem Zeichen: " + byteOffset);
        }
        return new Position(line, i - start);
    }

    /**
     * Rechnet eine Position in einen UTF-8-Byte-Offset um.
     *
     * @param position Zeile und UTF-16-Spalte
     * @return Byte-Offset
     * @throws IllegalArgumentException bei ungültiger Zeile/Spalte oder Spalte mitten in einem Surrogatpaar
     */
    public int byteOffset(Position position) {
        Objects.requireNonNull(position, "position");
        int chars = charOffset(position);
        int line = position.line();
        if (isSimple(line)) {
            return lineStartByte[line] + position.column();
        }
        int bytes = lineStartByte[line];
        int i = lineStartChar[line];
        while (i < chars) {
            int w = unitWidth(i);
            bytes += w == 2 ? 4 : unitBytes(text.charAt(i));
            i += w;
        }
        if (i != chars) {
            throw new IllegalArgumentException("Spalte liegt mitten in einem Surrogatpaar: " + position);
        }
        return bytes;
    }

    /**
     * Rechnet einen UTF-16-Offset in eine Position um.
     *
     * @param charOffset Offset {@code 0..length()} auf einer Zeichengrenze
     * @return Zeile und UTF-16-Spalte
     * @throws IllegalArgumentException bei Offset außerhalb des Textes oder mitten in einem Surrogatpaar
     */
    public Position positionAtChar(int charOffset) {
        if (charOffset < 0 || charOffset > text.length()) {
            throw new IllegalArgumentException("Offset außerhalb des Textes: " + charOffset);
        }
        if (charOffset > 0 && charOffset < text.length() && Character.isLowSurrogate(text.charAt(charOffset))
                && Character.isHighSurrogate(text.charAt(charOffset - 1))) {
            throw new IllegalArgumentException("Offset liegt mitten in einem Surrogatpaar: " + charOffset);
        }
        int line = floorLine(lineStartChar, charOffset);
        return new Position(line, charOffset - lineStartChar[line]);
    }

    /**
     * Rechnet eine Position in einen UTF-16-Offset um.
     *
     * @param position Zeile und UTF-16-Spalte
     * @return UTF-16-Offset
     * @throws IllegalArgumentException bei ungültiger Zeile/Spalte oder Spalte mitten in einem Surrogatpaar
     */
    public int charOffset(Position position) {
        Objects.requireNonNull(position, "position");
        int line = position.line();
        checkLine(line);
        int column = position.column();
        int start = lineStartChar[line];
        int end = line + 1 < lineStartChar.length ? lineStartChar[line + 1] - 1 : text.length();
        if (column < 0 || start + column > end) {
            throw new IllegalArgumentException("Spalte außerhalb der Zeile: " + position);
        }
        int offset = start + column;
        if (offset > start && offset < text.length() && Character.isLowSurrogate(text.charAt(offset))
                && Character.isHighSurrogate(text.charAt(offset - 1))) {
            throw new IllegalArgumentException("Spalte liegt mitten in einem Surrogatpaar: " + position);
        }
        return offset;
    }

    /**
     * Rechnet einen UTF-8-Byte-Offset in einen UTF-16-Offset um.
     *
     * @param byteOffset Byte-Offset auf einer Zeichengrenze
     * @return UTF-16-Offset
     * @throws IllegalArgumentException bei ungültigem Offset
     */
    public int byteToChar(int byteOffset) {
        return charOffset(positionAtByte(byteOffset));
    }

    /**
     * Rechnet einen UTF-16-Offset in einen UTF-8-Byte-Offset um.
     *
     * @param charOffset UTF-16-Offset auf einer Zeichengrenze
     * @return Byte-Offset
     * @throws IllegalArgumentException bei ungültigem Offset
     */
    public int charToByte(int charOffset) {
        return byteOffset(positionAtChar(charOffset));
    }

    private boolean isSimple(int line) {
        int nextChar = line + 1 < lineStartChar.length ? lineStartChar[line + 1] : text.length();
        int nextByte = line + 1 < lineStartByte.length ? lineStartByte[line + 1] : totalBytes;
        return nextChar - lineStartChar[line] == nextByte - lineStartByte[line];
    }

    private int unitWidth(int i) {
        return Character.isHighSurrogate(text.charAt(i)) && i + 1 < text.length()
                && Character.isLowSurrogate(text.charAt(i + 1)) ? 2 : 1;
    }

    private static int unitBytes(char c) {
        if (c < 0x80) {
            return 1;
        }
        if (c < 0x800) {
            return 2;
        }
        return Character.isSurrogate(c) ? 1 : 3;
    }

    private static int floorLine(int[] starts, int value) {
        int idx = Arrays.binarySearch(starts, value);
        return idx >= 0 ? idx : -idx - 2;
    }

    private void checkLine(int line) {
        if (line < 0 || line >= lineStartChar.length) {
            throw new IllegalArgumentException("Zeile außerhalb des Textes: " + line);
        }
    }
}
