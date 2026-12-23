package de.swfdtf.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

/** Der inkrementelle Umbruch ({@code #1232}) muss dem vollständigen Umbruch entsprechen. */
class RichCodeTextAreaRewrapTest {

    @Test
    void incrementalWrapMatchesFullWrap() {
        Random random = new Random(1232);
        RichCodeTextArea editor = new RichCodeTextArea();
        editor.layout(new Rect2f(0, 0, 200, 300));
        editor.setText("eins zwei drei vier fünf sechs\n\nkurz\n" + "x".repeat(80) + "\nende");
        String[] pieces = {"a", " ", "\n", "wort ", "漢字", "\n\n", "lang".repeat(12)};
        for (int step = 0; step < 600; step++) {
            int at = random.nextInt(editor.length() + 1);
            int to = Math.min(editor.length(), at + (random.nextInt(4) == 0 ? random.nextInt(40) : 0));
            editor.setSelection(at, to);
            if (random.nextInt(8) == 0) {
                editor.undo();
            } else {
                editor.insert(pieces[random.nextInt(pieces.length)]);
            }
            RichCodeTextArea fresh = new RichCodeTextArea();
            fresh.layout(new Rect2f(0, 0, 200, 300));
            fresh.setText(editor.getText());
            assertEquals(rows(fresh), rows(editor), "Schritt " + step);
        }
    }

    private static List<String> rows(RichCodeTextArea area) {
        List<String> out = new ArrayList<>();
        for (int r = 0; r < area.rowCount(); r++) {
            out.add(area.logicalLineOfRow(r) + ":" + area.rowText(r));
        }
        return out;
    }
}
