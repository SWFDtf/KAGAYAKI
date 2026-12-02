package de.swfdtf.parser;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.lifecycle.AfterProperty;
import net.jqwik.api.lifecycle.BeforeProperty;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5248}: Property-Test mit zufälligen Unicode-Texten (ASCII, Mehrbyte-Zeichen,
 * Surrogatpaare, einzelne Surrogate, LF/CRLF/CR) bestätigt, dass die Umrechnung Byte-Offset ↔
 * {@code (Zeile, UTF-16-Spalte)} bijektiv ist und mit {@link String#getBytes(java.nio.charset.Charset)} übereinstimmt.
 */
class LineIndexJqwikPropertyTest {

    private static final int TRIES = 3_000;
    private static final Pattern BREAK = Pattern.compile("\r\n|\r|\n");

    private final AtomicInteger checks = new AtomicInteger();

    @BeforeProperty
    void resetSampleCount() {
        checks.set(0);
    }

    @AfterProperty
    void verifySampleCount() {
        assertEquals(TRIES, checks.get(), "jqwik must check exactly " + TRIES + " samples");
    }

    @Provide
    Arbitrary<String> unicodeTexts() {
        Arbitrary<String> piece = Arbitraries.oneOf(
                Arbitraries.of("\n", "\r\n", "\r", "a", "Z", " ", "é", "ß", "€", "語", "𝄞", "😀"),
                Arbitraries.strings().all().ofMaxLength(3));
        return piece.list().ofMaxSize(40).map(parts -> String.join("", parts));
    }

    /** Jede gültige Byte-Position hat genau eine Position und umgekehrt; Werte entsprechen echtem UTF-8. */
    @Property(tries = TRIES)
    void byteOffsetAndLineColumnAreBijective(@ForAll("unicodeTexts") String text) {
        checks.incrementAndGet();
        LineIndex idx = new LineIndex(text);
        assertEquals(text.getBytes(StandardCharsets.UTF_8).length, idx.byteLength());
        Matcher m = BREAK.matcher(text);
        int breaks = 0;
        while (m.find()) {
            breaks++;
        }
        assertEquals(breaks + 1, idx.lineCount(), "Zeilenanzahl");

        Set<Integer> validBytes = new HashSet<>();
        Set<LineIndex.Position> positions = new HashSet<>();
        for (int c = 0; c <= text.length(); c++) {
            if (c > 0 && c < text.length() && Character.isLowSurrogate(text.charAt(c))
                    && Character.isHighSurrogate(text.charAt(c - 1))) {
                int inside = c;
                assertThrows(IllegalArgumentException.class, () -> idx.positionAtChar(inside));
                continue;
            }
            int bytes = text.substring(0, c).getBytes(StandardCharsets.UTF_8).length;
            LineIndex.Position p = idx.positionAtByte(bytes);
            assertEquals(p, idx.positionAtChar(c), "Byte- und Char-Weg liefern dieselbe Position");
            assertEquals(bytes, idx.byteOffset(p), "Rückweg Position → Byte");
            assertEquals(c, idx.charOffset(p), "Rückweg Position → Char");
            assertEquals(c, idx.byteToChar(bytes));
            assertEquals(bytes, idx.charToByte(c));
            assertTrue(validBytes.add(bytes), "Byte-Offsets sind eindeutig");
            assertTrue(positions.add(p), "Positionen sind eindeutig (Injektivität)");
        }

        int accepted = 0;
        for (int line = 0; line < idx.lineCount(); line++) {
            int end = line + 1 < idx.lineCount() ? idx.lineStart(line + 1) : text.length();
            for (int col = 0; col <= end - idx.lineStart(line); col++) {
                try {
                    int bytes = idx.byteOffset(new LineIndex.Position(line, col));
                    accepted++;
                    assertEquals(new LineIndex.Position(line, col), idx.positionAtByte(bytes));
                } catch (IllegalArgumentException expected) {
                    // Spalte zeigt hinter den Zeilenumbruch oder mitten in ein Surrogatpaar
                }
            }
        }
        assertEquals(validBytes.size(), accepted, "Surjektivität: jede gültige Position wird erreicht");

        for (int b = 0; b <= idx.byteLength(); b++) {
            int probe = b;
            if (!validBytes.contains(b)) {
                assertThrows(IllegalArgumentException.class, () -> idx.positionAtByte(probe));
            }
        }
    }
}
