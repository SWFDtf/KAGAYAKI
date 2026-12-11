package de.swfdtf.ui;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Ziel {@code #1247}: Command-Palette mit vier Modi und Frecency. */
class MultiModeCommandPaletteTest {

    private final List<String> jumps = new ArrayList<>();
    private final AtomicLong clock = new AtomicLong(1_000_000);
    private final MultiModeCommandPalette palette = new MultiModeCommandPalette(
            (file, line) -> jumps.add(file.getFileName() + ":" + line), clock::get);

    private void type(String text) {
        text.chars().forEach(c -> palette.dispatchCharTyped((char) c));
    }

    private void enter() {
        palette.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
    }

    private List<String> names() {
        return palette.results().stream().map(MultiModeCommandPalette.Entry::name).toList();
    }

    @Test
    void symbolWithLineSuffixJumpsToThatLineOfTheLabel() {
        ProjectSymbolIndex index = new ProjectSymbolIndex();
        index.putFile(Path.of("town.vjava"), "# Kopf\n".repeat(9) + "label shop:\n" + "    \"Zeile\"\n".repeat(60));
        index.putFile(Path.of("other.vjava"), "label shop_inventory:\n    \"x\"\nlabel workshop:\n    \"y\"\n");
        palette.addSymbols(index);

        palette.open("");
        type("@shop");
        assertEquals(List.of("shop", "shop_inventory", "workshop"), names());
        type(":42");
        enter();
        // Definitionszeile 10 ist Zeile 1 des Labels, Zeile 42 des Labels ist also Dateizeile 51.
        assertEquals(List.of("town.vjava:51"), jumps);
        assertFalse(palette.isVisible());
    }

    @Test
    void lineAndAssetModes() {
        ProjectSymbolIndex index = new ProjectSymbolIndex();
        index.putFile(Path.of("a.vjava"), "image bg forest = \"bg/forest.png\"\nlabel start:\n    scene bg forest\n");
        palette.addSymbols(index);
        palette.setCurrentFile(Path.of("current.vjava"));
        palette.open(":");
        type("42");
        enter();
        palette.open("#");
        type("forest");
        assertEquals(List.of("bg forest", "bg/forest.png"), names());
        enter();
        assertEquals(List.of("current.vjava:42", "a.vjava:1"), jumps);
    }

    @Test
    void commandsAreRankedByFrecency() {
        List<String> ran = new ArrayList<>();
        for (String name : List.of("Alpha", "Beta", "Gamma")) {
            palette.addEntry(new MultiModeCommandPalette.Entry(MultiModeCommandPalette.Mode.COMMAND, name, null, 0,
                    () -> ran.add(name)));
        }
        palette.open(">");
        assertEquals(List.of("Alpha", "Beta", "Gamma"), names());
        for (int i = 0; i < 3; i++) {
            palette.open(">Beta");
            enter();
        }
        palette.open(">");
        assertEquals("Beta", names().get(0));

        clock.addAndGet(10 * MultiModeCommandPalette.HALF_LIFE_MILLIS);
        palette.open(">Gamma");
        enter();
        palette.open(">");
        assertEquals(List.of("Gamma", "Beta", "Alpha"), names(), "frische Nutzung schlägt alte Häufigkeit");
        assertEquals(List.of("Beta", "Beta", "Beta", "Gamma"), ran);

        palette.dispatchKeyPressed(GLFW.GLFW_KEY_DOWN, 0);
        enter();
        assertEquals("Beta", ran.get(ran.size() - 1));
        palette.open(">x");
        palette.dispatchKeyPressed(GLFW.GLFW_KEY_BACKSPACE, 0);
        palette.dispatchKeyPressed(GLFW.GLFW_KEY_ESCAPE, 0);
        assertEquals(">", palette.query());
        assertFalse(palette.isVisible());
    }
}
