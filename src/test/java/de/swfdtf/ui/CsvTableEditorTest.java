package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tabellen-/CSV-Editor {@code #1350}. */
class CsvTableEditorTest {

    @Test
    void invalidIntegerIsMarkedRedAndNeverPersisted(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("items.csv");
        Files.writeString(file, "name,power\nsword,5\n\"a, \"\"b\"\"\",7\n");
        CsvTableModel model = CsvTableModel.load(file,
                List.of(CsvTableModel.CellType.TEXT, CsvTableModel.CellType.INTEGER));
        List<Path> reloads = new ArrayList<>();
        model.onSaved(reloads::add);
        CsvTableEditor editor = new CsvTableEditor(model);
        editor.layout(new Rect2f(0, 0, 400, 300));
        editor.setFocused(true);
        byte[] before = Files.readAllBytes(file);

        for (String bad : new String[] {"abc", "99999999999999999999", "1.5"}) {
            // Klick auf Zeile 0, Spalte "power".
            assertTrue(editor.dispatchMouseDown(150.0f, 28.0f + 5.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT));
            bad.chars().forEach(c -> editor.dispatchCharTyped((char) c));
            editor.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
            assertEquals(bad, model.text(0, 1));
            assertEquals(ThemePalette.ERROR, editor.cellBackgroundHex(0, 1));
            assertFalse(editor.save());
            assertArrayEquals(before, Files.readAllBytes(file));
        }
        model.set(0, 1, "");
        assertFalse(editor.save(), "leerer Wert ist keine Ganzzahl");
        assertTrue(reloads.isEmpty());

        model.set(0, 1, "9");
        assertNull(editor.cellBackgroundHex(0, 1));
        assertTrue(editor.save());
        assertEquals(List.of(file), reloads);
        assertEquals("name,power\nsword,9\n\"a, \"\"b\"\"\",7\n", Files.readString(file));
    }
}
