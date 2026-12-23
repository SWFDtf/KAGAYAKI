package de.swfdtf.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5400}: Ein Shift-JIS-Skript aus einem japanischen Projekt wird ohne Zeichenfehler
 * eingelesen; UTF-8 mit und ohne BOM sowie UTF-16 mit BOM werden erkannt.
 */
class SourceDecoderTest {

    /** Japanischer Beispieltext "こんにちは世界" als Unicode-Escapes. */
    private static final String JAPANESE = "\u3053\u3093\u306b\u3061\u306f\u4e16\u754c";
    private static final Charset SHIFT_JIS = Charset.forName("Shift_JIS");
    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    @Test
    void utf8WithAndWithoutBomDecodeToTheSameText() throws Exception {
        String text = "\u00e4 \u00f6 \u00fc \u00df";
        byte[] plain = text.getBytes(StandardCharsets.UTF_8);

        SourceDecoder.Decoded withoutBom = SourceDecoder.decode(plain);
        assertEquals(text, withoutBom.text());
        assertEquals(StandardCharsets.UTF_8, withoutBom.charset());

        SourceDecoder.Decoded withBom = SourceDecoder.decode(concat(UTF8_BOM, plain));
        assertEquals(text, withBom.text(), "das UTF-8-BOM darf nicht im Text stehen");
        assertEquals(StandardCharsets.UTF_8, withBom.charset());
    }

    @Test
    void utf16WithBomIsDetectedInBothByteOrders() throws Exception {
        byte[] le = concat(new byte[]{(byte) 0xFF, (byte) 0xFE}, "label start".getBytes(StandardCharsets.UTF_16LE));
        byte[] be = concat(new byte[]{(byte) 0xFE, (byte) 0xFF}, "label start".getBytes(StandardCharsets.UTF_16BE));

        assertEquals("label start", SourceDecoder.decode(le).text());
        assertEquals(StandardCharsets.UTF_16LE, SourceDecoder.decode(le).charset());
        assertEquals("label start", SourceDecoder.decode(be).text());
        assertEquals(StandardCharsets.UTF_16BE, SourceDecoder.decode(be).charset());
    }

    @Test
    void shiftJisTextIsDecodedWithoutCharacterErrors() throws Exception {
        SourceDecoder.Decoded decoded = SourceDecoder.decode(JAPANESE.getBytes(SHIFT_JIS));

        assertEquals(JAPANESE, decoded.text());
        assertEquals(SHIFT_JIS, decoded.charset());
    }

    @Test
    void shiftJisScriptFileIsReadThroughTheLexer(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("szene.vjava");
        String script = "label start:\n    say \"" + JAPANESE + "\"\n";
        Files.write(file, script.getBytes(SHIFT_JIS));

        List<VJavaLexer.Token> tokens = VJavaLexer.tokenize(file);

        assertTrue(tokens.stream().anyMatch(t -> t.text().contains(JAPANESE)),
                "die japanische Zeile muss unverändert im Token stehen");
    }

    @Test
    void bytesThatMatchNoSupportedEncodingAreRejected() {
        assertThrows(CharacterCodingException.class,
                () -> SourceDecoder.decode(new byte[]{(byte) 0xFF, (byte) 0xFF}));
    }

    private static byte[] concat(byte[] head, byte[] tail) {
        byte[] out = new byte[head.length + tail.length];
        System.arraycopy(head, 0, out, 0, head.length);
        System.arraycopy(tail, 0, out, head.length, tail.length);
        return out;
    }
}
