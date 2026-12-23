package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plattformhinweise für Videoformate ({@code #5572}). */
class PlatformCodecHintsTest {

    @Test
    void insertedNonWebVideoProducesInlineHintOnItsLine() {
        String source = "scene intro\n"
                + "play \"intro.webm\"\n"
                + "play \"opening.MKV\"\n";

        List<PlatformCodecHints.Hint> hints = PlatformCodecHints.scanSource("start.vjava", source);

        assertEquals(1, hints.size());
        PlatformCodecHints.Hint hint = hints.get(0);
        assertEquals("start.vjava", hint.file());
        assertEquals(3, hint.line());
        assertEquals("mkv", hint.extension());
        assertTrue(hint.message().contains("Videoformat .mkv wird im Web nicht unterstützt"), hint.message());
    }

    @Test
    void webCompatibleFormatsAndPlainTextAreNotFlagged() {
        String source = "play \"a.mp4\"\nplay \"b.webm\"\nnote mkv is discussed here\n";
        assertTrue(PlatformCodecHints.scanSource("x.vjava", source).isEmpty());
    }
}
