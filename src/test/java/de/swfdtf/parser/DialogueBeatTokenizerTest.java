package de.swfdtf.parser;

import de.swfdtf.parser.DialogueBeatTokenizer.Beat;
import de.swfdtf.parser.DialogueBeatTokenizer.Kind;
import de.swfdtf.parser.DialogueBeatTokenizer.Result;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4247}: Der bereinigte Anzeigetext enthält keine Steuer-Tags, der Beat-Track behält alle
 * Millisekunden-Offsets.
 */
class DialogueBeatTokenizerTest {

    private static final String LINE =
            "Warte[beat 400ms] ... nein.[breath] Ich[overlap +150ms] sage es[overlap -80ms] jetzt.[beat 1200ms][cut]";

    @Test
    void displayTextHasNoControlTagsAndBeatTrackKeepsAllMilliseconds() {
        Result r = DialogueBeatTokenizer.tokenize(LINE);

        assertEquals("Warte ... nein. Ich sage es jetzt.", r.displayText());
        for (String tag : List.of("[beat", "[breath", "[overlap", "[cut", "ms]")) {
            assertFalse(r.displayText().contains(tag), "Steuer-Tag im Anzeigetext: " + tag);
        }
        assertEquals(List.of(Kind.BEAT, Kind.BREATH, Kind.OVERLAP, Kind.OVERLAP, Kind.BEAT, Kind.CUT),
                r.beats().stream().map(Beat::kind).toList());
        assertEquals(List.of(400, 0, 150, -80, 1200, 0), r.beats().stream().map(Beat::valueMs).toList());
        assertEquals(1600, r.totalBeatMs());
    }

    @Test
    void beatPositionsPointIntoTheDisplayTextAndSourceSpansAreExact() {
        Result r = DialogueBeatTokenizer.tokenize(LINE);

        Beat first = r.beats().get(0);
        assertEquals("Warte", r.displayText().substring(0, first.textIndex()));
        assertEquals("[beat 400ms]", LINE.substring(first.sourceStart(), first.sourceEnd()));
        Beat last = r.beats().get(r.beats().size() - 1);
        assertEquals(r.displayText().length(), last.textIndex());
        assertEquals("[cut]", LINE.substring(last.sourceStart(), last.sourceEnd()));

        int removed = r.beats().stream().mapToInt(b -> b.sourceEnd() - b.sourceStart()).sum();
        assertEquals(LINE.length(), r.displayText().length() + removed, "verlustfreie Zerlegung");
    }

    @Test
    void unsignedOverlapIsPositiveAndWhitespaceIsFlexible() {
        Result r = DialogueBeatTokenizer.tokenize("a[overlap   150ms]b[beat\t0ms]c");
        assertEquals("abc", r.displayText());
        assertEquals(150, r.beats().get(0).valueMs());
        assertEquals(0, r.beats().get(1).valueMs());
    }

    @Test
    void otherBracketMarkupStaysText() {
        String text = "Hallo [name], [[beat 5ms]] und [beat abc] sowie [beat 5] {b}fett{/b} [[codex:x|Y]].";
        Result r = DialogueBeatTokenizer.tokenize(text);
        assertEquals(text, r.displayText());
        assertTrue(r.beats().isEmpty());
    }

    @Test
    void backslashEscapesALiteralMarker() {
        Result r = DialogueBeatTokenizer.tokenize("Tippe \\[beat 5ms] ein[cut]");
        assertEquals("Tippe [beat 5ms] ein", r.displayText());
        assertEquals(1, r.beats().size());
        assertEquals(Kind.CUT, r.beats().get(0).kind());
        assertEquals("Ende \\x", DialogueBeatTokenizer.displayText("Ende \\x"));
        assertEquals("[x", DialogueBeatTokenizer.displayText("\\[x"));
    }

    @Test
    void textWithoutMarkersIsReturnedUnchanged() {
        Result r = DialogueBeatTokenizer.tokenize("Nur Text.");
        assertEquals("Nur Text.", r.displayText());
        assertTrue(r.beats().isEmpty());
        assertEquals(0, r.totalBeatMs());
    }
}
