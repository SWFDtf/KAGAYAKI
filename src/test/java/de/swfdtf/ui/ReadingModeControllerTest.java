package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lesemodus für {@code .vjava}-Editoren {@code #1372}. */
class ReadingModeControllerTest {

    private static final String SOURCE = "label start:\n    if hero_ok:\n        jump ending_b\n";

    @Test
    void roundTripKeepsTextCaretAndLogicalLineUnchanged() {
        String text = SOURCE + "    say \"" + "w".repeat(120) + "\"\n";
        RichCodeTextArea area = new RichCodeTextArea();
        area.layout(new Rect2f(0.0f, 0.0f, 160.0f, 400.0f));
        area.setText(text);
        int caret = text.indexOf("www") + 60;
        area.setSelection(caret, caret);
        int line = area.logicalLineOfRow(area.rowOfOffset(area.caret()));
        boolean wrapBefore = area.isWordWrap();
        List<RichCodeTextArea.Span> spansBefore = area.spans();

        ReadingModeController reading = new ReadingModeController();
        reading.setEnabled(area, true);
        assertTrue(reading.isEnabled());
        assertTrue(area.isWordWrap());
        assertEquals(text, area.getText());
        assertEquals(caret, area.caret());
        assertEquals(line, area.logicalLineOfRow(area.rowOfOffset(area.caret())));
        assertFalse(area.spans().isEmpty(), "Kontrollfluss-Wörter sind gedämpft");

        reading.setEnabled(area, false);
        assertFalse(reading.isEnabled());
        assertEquals(wrapBefore, area.isWordWrap());
        assertEquals(text, area.getText());
        assertEquals(caret, area.caret());
        assertEquals(line, area.logicalLineOfRow(area.rowOfOffset(area.caret())));
        assertEquals(spansBefore, area.spans());
    }

    @Test
    void dimsOnlyControlFlowKeywords() {
        List<RichCodeTextArea.Span> spans = ReadingModeController.dimControlFlow(SOURCE);
        List<String> words = spans.stream().map(s -> SOURCE.substring(s.start(), s.end())).toList();
        assertEquals(List.of("label", "if", "jump"), words);
    }

    @Test
    void typefaceProfileIsSelectableWithoutChangingText() {
        ReadingModeController reading = new ReadingModeController();
        assertEquals(ReadingModeController.Typeface.SERIF, reading.typeface());
        reading.setTypeface(ReadingModeController.Typeface.DYSLEXIC);
        assertEquals(ReadingModeController.Typeface.DYSLEXIC, reading.typeface());
    }
}
