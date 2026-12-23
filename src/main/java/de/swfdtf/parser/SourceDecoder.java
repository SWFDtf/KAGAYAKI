package de.swfdtf.parser;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Erkennt die Kodierung von Skriptquellen und liefert den Text als Java-Zeichenkette ({@code #5400}).
 *
 * <p>Erkannt werden UTF-8 mit und ohne BOM, UTF-16 mit BOM (Big- und Little-Endian) sowie Shift_JIS
 * für Skripte aus japanischen Projekten. Ohne BOM gilt UTF-8 vor Shift_JIS, weil Shift_JIS-Text
 * in der Regel keine gültige UTF-8-Sequenz ist.</p>
 */
public final class SourceDecoder {

    private static final Charset SHIFT_JIS = Charset.forName("Shift_JIS");

    private SourceDecoder() {
    }

    /**
     * Ergebnis einer Dekodierung.
     *
     * @param text    dekodierter Quelltext ohne BOM
     * @param charset erkannte Kodierung der Quelle
     */
    public record Decoded(String text, Charset charset) {
    }

    /**
     * Dekodiert die Rohbytes einer Skriptdatei.
     *
     * @param raw Rohbytes der Quelldatei (nicht {@code null})
     * @return dekodierter Text und erkannte Kodierung
     * @throws CharacterCodingException wenn weder UTF-8 noch Shift_JIS die Bytes vollständig dekodiert
     */
    public static Decoded decode(byte[] raw) throws CharacterCodingException {
        Objects.requireNonNull(raw, "raw must not be null");
        if (startsWith(raw, 0xEF, 0xBB, 0xBF)) {
            return new Decoded(new String(raw, 3, raw.length - 3, StandardCharsets.UTF_8),
                    StandardCharsets.UTF_8);
        }
        if (startsWith(raw, 0xFE, 0xFF)) {
            return new Decoded(new String(raw, 2, raw.length - 2, StandardCharsets.UTF_16BE),
                    StandardCharsets.UTF_16BE);
        }
        if (startsWith(raw, 0xFF, 0xFE)) {
            return new Decoded(new String(raw, 2, raw.length - 2, StandardCharsets.UTF_16LE),
                    StandardCharsets.UTF_16LE);
        }
        String utf8 = strict(raw, StandardCharsets.UTF_8);
        if (utf8 != null) {
            return new Decoded(utf8, StandardCharsets.UTF_8);
        }
        String sjis = strict(raw, SHIFT_JIS);
        if (sjis != null) {
            return new Decoded(sjis, SHIFT_JIS);
        }
        throw new MalformedInputException(raw.length);
    }

    private static String strict(byte[] raw, Charset charset) {
        try {
            return charset.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(raw))
                    .toString();
        } catch (CharacterCodingException ex) {
            return null;
        }
    }

    private static boolean startsWith(byte[] raw, int... prefix) {
        if (raw.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if ((raw[i] & 0xFF) != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
