package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Gekoppeltes Scrollen zwischen Original und {@code tl/}-Übersetzung ({@code #1253}). */
class LockScrollLinkTest {

    private static SplitEditorPane pane(String path, String text) {
        SplitEditorPane pane = new SplitEditorPane(new SplitEditorDocument(path, text));
        pane.layout(new Rect2f(0, 0, 400, 90));
        return pane;
    }

    private static String original() {
        StringBuilder s = new StringBuilder("label start:\n");
        for (int i = 0; i < 30; i++) {
            s.append("    eileen \"Satz ").append(i).append("\"\n\n");
        }
        return s.toString();
    }

    private static String translation() {
        StringBuilder s = new StringBuilder("# Kopf\n\n");
        for (int i = 0; i < 30; i++) {
            s.append("translate english start_").append(i).append(":\n    # eileen \"Satz ").append(i)
                    .append("\"\n    eileen \"Line ").append(i).append("\"\n\n");
        }
        return s.toString();
    }

    @Test
    void scrollingTheOriginalShowsTheCorrespondingTranslationBlock() {
        SplitEditorPane left = pane("story.vjava", original());
        SplitEditorPane right = pane("tl/english/story.vjava", translation());
        LockScrollLink link = new LockScrollLink(left, right);
        assertEquals(true, link.toggle());
        for (int i : List.of(7, 0, 22)) {
            left.scrollTo(0, (1 + 2 * i) * SplitEditorPane.LINE_HEIGHT);
            assertEquals("translate english start_" + i + ":", right.visibleLines().get(0));
        }
        right.scrollTo(0, (2 + 4 * 11) * SplitEditorPane.LINE_HEIGHT);
        assertEquals("    eileen \"Satz 11\"", left.visibleLines().get(0), "auch rückwärts");

        link.toggle();
        left.scrollTo(0, 0);
        assertEquals("translate english start_11:", right.visibleLines().get(0), "aus: unabhängig");
    }

    @Test
    void stringsBlocksAndLineModeAreSupported() {
        SplitEditorPane left = pane("a.vjava", "label s:\n    \"Hallo\"\n    \"Welt\"\n    \"Ende\"\n\n\n");
        SplitEditorPane right = pane("b.vjava", "translate english strings:\n    old \"Hallo\"\n    new \"Hello\"\n"
                + "    old \"Welt\"\n    new \"World\"\n    old \"Ende\"\n    new \"End\"\n");
        LockScrollLink link = new LockScrollLink(left, right);
        link.toggle();
        left.scrollTo(0, 2 * SplitEditorPane.LINE_HEIGHT);
        assertEquals("    old \"Welt\"", right.visibleLines().get(0));

        link.toggle();
        link.setMode(LockScrollLink.Mode.LINE);
        left.scrollTo(0, 0);
        right.scrollTo(0, 2 * SplitEditorPane.LINE_HEIGHT);
        link.toggle();
        left.scrollTo(0, 3 * SplitEditorPane.LINE_HEIGHT);
        assertEquals(5, right.firstVisibleLine(), "relativer Abstand bleibt");
    }
}
