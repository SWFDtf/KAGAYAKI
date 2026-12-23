package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Farb- und Gradient-Dock {@code #1330}. */
class ColorPickerDockTest {

    @Test
    void stopsCopyAsHexArrayCssAndThemeTokens() {
        List<String> clipboard = new ArrayList<>();
        ColorPickerDock dock = new ColorPickerDock(clipboard::add);
        dock.setColor(OklchColor.fromHex("#388bfd"));
        dock.setHarmony(ColorPickerDock.Harmony.TRIAD);
        dock.layout(new Rect2f(0, 0, 300, 300));
        List<String> stops = dock.stops();
        assertEquals("#388bfd", stops.get(0));
        assertEquals(3, stops.size());

        for (TextButton button : dock.copyButtons()) {
            Rect2f b = button.getBounds();
            dock.dispatchMouseDown(b.x() + 5, b.y() + 5, GLFW.GLFW_MOUSE_BUTTON_LEFT);
            dock.dispatchMouseUp(b.x() + 5, b.y() + 5, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
        assertEquals("[\"" + String.join("\", \"", stops) + "\"]", clipboard.get(0));
        assertEquals("linear-gradient(90deg, " + stops.get(0) + " 0%, " + stops.get(1) + " 50%, " + stops.get(2)
                + " 100%)", clipboard.get(1));

        Map<String, String> tokens = new LinkedHashMap<>();
        for (String line : clipboard.get(2).split("\n")) {
            String[] parts = line.replace(";", "").split(": ");
            tokens.put(parts[0], parts[1]);
        }
        UiThemeTokenSheet sheet = new UiThemeTokenSheet();
        sheet.defineTheme("default", null, tokens);
        assertEquals(stops.get(2), sheet.resolve("var(--gradient-2)"));
    }

    @Test
    void harmoniesPaletteMatchAndColorSpaces() {
        for (String hex : new String[] {"#000000", "#ffffff", "#ff0000", "#3fb950"}) {
            assertEquals(hex, OklchColor.fromHex(hex).toHex());
        }
        assertEquals("#ff0000", OklchColor.fromHsb(0, 1, 1).toHex());
        ColorPickerDock dock = new ColorPickerDock(text -> { });
        dock.addPalette("Eileen", List.of("#00ff00", "#ff1010"));
        dock.setColor(OklchColor.fromHex("#ff0000"));
        dock.setHarmony(ColorPickerDock.Harmony.COMPLEMENT);
        assertEquals(2, dock.stops().size());
        assertEquals("#ff1010", dock.nearestPaletteColor().orElseThrow().hex());
        assertTrue(new OklchColor(0.7, 0.4, 150).toHex().matches("#[0-9a-f]{6}"));
    }
}
