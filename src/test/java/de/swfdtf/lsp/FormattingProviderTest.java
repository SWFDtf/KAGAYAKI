package de.swfdtf.lsp;

import de.swfdtf.tools.VJavaScriptFormatter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link FormattingProvider} ({@code #5238}). */
class FormattingProviderTest {

    private static final String MESSY = "label start:   \r\n\tshow eva    \r\n\tmove   eva   100    200  \n"
            + "\n\n\n\n\n\t\"Hallo   Welt\"   \n@->{\n\tint a =   1;   \n\n\n\n}<<   \n\n\n\n    wait_move  eva \t\n"
            + "\tjump start  ";

    private final FormattingProvider provider = new FormattingProvider();

    @Test
    void fullFormattingMatchesTheEngineFormatter() {
        String expected = new VJavaScriptFormatter().format(MESSY);
        assertEquals(expected, LspWorkspaceEdit.apply(MESSY, provider.formatting(MESSY)));
        assertEquals(List.of(), provider.formatting(expected));
    }

    @Test
    void rangeFormattingNeverTouchesCharactersOutsideTheRange() {
        Random random = new Random(5238);
        int changed = 0;
        for (int run = 0; run < 3000; run++) {
            int a = random.nextInt(MESSY.length() + 1);
            int b = random.nextInt(MESSY.length() + 1);
            int start = Math.min(a, b);
            int end = Math.max(a, b);
            List<LspWorkspaceEdit.TextEdit> edits = provider.rangeFormatting(MESSY, start, end);
            for (LspWorkspaceEdit.TextEdit e : edits) {
                assertTrue(e.offset() >= start && e.offset() + e.length() <= end, start + ".." + end + " " + e);
            }
            String result = LspWorkspaceEdit.apply(MESSY, edits);
            assertTrue(result.startsWith(MESSY.substring(0, start)), start + ".." + end);
            assertTrue(result.endsWith(MESSY.substring(end)), start + ".." + end);
            changed += edits.isEmpty() ? 0 : 1;
        }
        assertTrue(changed > 1000, "Bereiche müssen auch wirklich formatiert werden: " + changed);
    }

    @Test
    void onTypeFormattingOnlyFormatsTheCompletedLine() {
        String text = "label a:   \n\tmove   eva  1   2   \n\tshow x   \n";
        int offset = text.indexOf("\tshow");
        String result = LspWorkspaceEdit.apply(text, provider.onTypeFormatting(text, offset));
        assertEquals("label a:   \n    move eva 1 2\n\tshow x   \n", result);
        assertEquals(List.of(), provider.onTypeFormatting(text, 3));
    }
}
