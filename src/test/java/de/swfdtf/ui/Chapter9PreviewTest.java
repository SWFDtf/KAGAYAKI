package de.swfdtf.ui;

import de.swfdtf.graphics.StyledTextLayout.TypewriterController;
import de.swfdtf.graphics.StyledTextLayout.TypewriterController.RevealUnit;
import de.swfdtf.graphics.TextTagParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2752}, {@code #2800}. */
class Chapter9PreviewTest {

    @AfterEach
    void reset() {
        PseudoLocPreview.setMode(PseudoLocPreview.Mode.OFF);
        TypewriterController.setRevealUnitSource(null);
    }

    @Test
    void thePreviewExpandsTextAndRestoresItOnTheNextUpdate() {
        TextWidget widget = new TextWidget("A rather long caption");
        String plain = widget.renderedText();

        PseudoLocPreview.setMode(PseudoLocPreview.Mode.EXPANDED);
        widget.update(0.016);
        assertTrue(widget.renderedText().length() >= plain.length() * 1.4);
        assertEquals("A rather long caption", widget.getText());
        PseudoLocPreview.setMode(PseudoLocPreview.Mode.RTL);
        widget.update(0.016);
        assertTrue(widget.renderedText().startsWith("\u202E"));
        PseudoLocPreview.setMode(PseudoLocPreview.Mode.OFF);
        widget.update(0.016);
        assertEquals(plain, widget.renderedText());
    }

    @Test
    void wordRevealNeverCutsAnArabicWordApart() {
        String text = "السلام عليكم ورحمة الله";
        TypewriterController.setRevealUnitSource(() -> RevealUnit.WORD);
        TypewriterController typewriter = new TypewriterController(TextTagParser.parse(text), 10.0f);

        for (int step = 0; step < 40; step++) {
            typewriter.advance(0.1);
            int visible = typewriter.getVisibleCharCount();
            assertTrue(visible == 0 || visible == text.length() || text.charAt(visible) == ' '
                    || text.charAt(visible - 1) == ' ', "Schnitt bei " + visible);
        }
        assertEquals(text.length(), typewriter.getVisibleCharCount());
    }
}
