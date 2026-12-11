package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1250}: Minimap (Verhalten; Renderzeit siehe {@code CodeMinimapGpuTest}). */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class CodeMinimapTest {

    private static final int LINES = 100_000;

    @Test
    void clickAndDragScrollAHundredThousandLines() {
        FoldingCodeView editor = new FoldingCodeView();
        editor.layout(new Rect2f(0, 0, 600, 900));
        editor.setDocument(null, "label big:\n" + "    \"Zeile\"\n".repeat(LINES - 2));
        assertEquals(LINES, editor.lines().size());
        CodeMinimap minimap = new CodeMinimap(editor);
        minimap.layout(new Rect2f(600, 0, CodeMinimap.DEFAULT_WIDTH, 900));

        assertTrue(minimap.dispatchMouseDown(620, 450, GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertShows(editor, 50_000);
        minimap.dispatchMouseMove(620, 810);
        assertShows(editor, 90_000);
        minimap.dispatchMouseMove(20, 90);
        assertShows(editor, 10_000);
        minimap.dispatchMouseUp(20, 90, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        int first = editor.firstShownLine();
        minimap.dispatchMouseMove(620, 500);
        assertEquals(first, editor.firstShownLine(), "ohne gedrückte Taste kein Scrollen");

        minimap.dispatchMouseDown(620, 1, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        long best = Long.MAX_VALUE;
        for (int run = 0; run < 200; run++) {
            long start = System.nanoTime();
            minimap.dispatchMouseMove(620, run * 4);
            best = Math.min(best, System.nanoTime() - start);
        }
        System.out.println("Minimap-Drag-Schritt (100k Zeilen), best: " + best + " ns");
        var os = ManagementFactory.getOperatingSystemMXBean();
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && os.getSystemLoadAverage() < cores * 0.5) {
            assertTrue(best < 400_000, "Drag-Schritt " + best + " ns");
        }
    }

    private static void assertShows(FoldingCodeView editor, int line) {
        assertTrue(editor.firstShownLine() <= line + 120 && editor.lastShownLine() >= line - 120,
                editor.firstShownLine() + ".." + editor.lastShownLine() + " statt " + line);
    }

    @Test
    void markersAreBakedIntoTheirLanes() {
        FoldingCodeView editor = new FoldingCodeView();
        editor.setDocument(null, "x\n".repeat(999));
        CodeMinimap minimap = new CodeMinimap(editor);
        minimap.setMarkers(List.of(new CodeMinimap.Marker(101, CodeMinimap.MarkerKind.ERROR),
                new CodeMinimap.Marker(201, CodeMinimap.MarkerKind.BREAKPOINT),
                new CodeMinimap.Marker(301, CodeMinimap.MarkerKind.GIT_ADDED)));
        byte[] pixels = minimap.bake(90, 1000);
        assertEquals(rgb(ThemePalette.ERROR), rgb(pixels, 87, 100));
        assertEquals(rgb(ThemePalette.ACTIVE_SELECTED), rgb(pixels, 87, 200));
        assertEquals(rgb(ThemePalette.SUCCESS), rgb(pixels, 1, 300));
        assertEquals(rgb(ThemePalette.TEXT_MUTED), rgb(pixels, 4, 500));
        assertEquals(rgb(ThemePalette.PANEL_SURFACE), rgb(pixels, 40, 500));
    }

    private static int rgb(String hex) {
        return Integer.parseInt(hex.substring(1, 7), 16);
    }

    private static int rgb(byte[] pixels, int x, int y) {
        int at = (y * 90 + x) * 4;
        return (pixels[at] & 255) << 16 | (pixels[at + 1] & 255) << 8 | pixels[at + 2] & 255;
    }
}
