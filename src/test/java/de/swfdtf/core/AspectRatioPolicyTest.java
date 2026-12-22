package de.swfdtf.core;

import de.swfdtf.core.AspectRatioPolicy.Bars;
import de.swfdtf.core.AspectRatioPolicy.Layout;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5511}: Auf 21:9 und 9:19,5 bleibt der sichere Bühnenbereich vollständig sichtbar
 * (Layout-Snapshot-Test). Snapshot neu schreiben mit {@code -Dkagayaki.updateSnapshots=true}.
 */
class AspectRatioPolicyTest {

    private static final Path SNAPSHOT = Path.of("src/test/resources/de/swfdtf/core/aspect-ratio-layouts.snap");
    private static final float TOL = 0.01f;

    private static Map<String, int[]> windows() {
        Map<String, int[]> w = new LinkedHashMap<>();
        w.put("4:3", new int[] {1600, 1200});
        w.put("16:10", new int[] {1920, 1200});
        w.put("16:9", new int[] {1920, 1080});
        w.put("21:9", new int[] {3360, 1440});
        w.put("32:9", new int[] {5120, 1440});
        w.put("9:19.5", new int[] {1170, 2535});
        w.put("9:16", new int[] {1080, 1920});
        return w;
    }

    private static Map<String, Supplier<AspectRatioPolicy>> policies() {
        Rect2f stage = AspectRatioPolicy.DEFAULT_STAGE;
        Map<String, Supplier<AspectRatioPolicy>> p = new LinkedHashMap<>();
        p.put("fit", () -> AspectRatioPolicy.fit(stage));
        p.put("extended", () -> AspectRatioPolicy.extended(stage));
        p.put("extended-4:3..21:9", () -> AspectRatioPolicy.extendedBetween(stage, 4.0f / 3.0f, 21.0f / 9.0f));
        return p;
    }

    @Test
    void safeStageStaysFullyVisibleOnEveryWindowAndPolicy() {
        for (var policy : policies().entrySet()) {
            for (var window : windows().entrySet()) {
                int[] size = window.getValue();
                Layout l = policy.getValue().get().layout(size[0], size[1]);
                String ctx = policy.getKey() + " @ " + window.getKey() + ": " + l.snapshot();
                Rect2f s = l.safeStagePx();
                Rect2f v = l.viewportPx();
                assertTrue(s.x() >= v.x() - TOL && s.y() >= v.y() - TOL, ctx);
                assertTrue(s.right() <= v.right() + TOL && s.bottom() <= v.bottom() + TOL, ctx);
                assertTrue(v.x() >= -TOL && v.y() >= -TOL && v.right() <= size[0] + TOL
                        && v.bottom() <= size[1] + TOL, ctx);
                // Bühne in logischen Koordinaten liegt im sichtbaren Ausschnitt.
                Rect2f vis = l.visibleLogical();
                Rect2f stage = AspectRatioPolicy.DEFAULT_STAGE;
                assertTrue(vis.x() <= stage.x() + TOL && vis.y() <= stage.y() + TOL
                        && vis.right() >= stage.right() - TOL && vis.bottom() >= stage.bottom() - TOL, ctx);
            }
        }
    }

    @Test
    void ultrawideAndTallPhoneKeepStageVisibleWithExpectedBars() {
        Rect2f stage = AspectRatioPolicy.DEFAULT_STAGE;
        Layout fitWide = AspectRatioPolicy.fit(stage).layout(3360, 1440);
        assertEquals(Bars.PILLARBOX, fitWide.bars());
        Layout extWide = AspectRatioPolicy.extended(stage).layout(3360, 1440);
        assertEquals(Bars.NONE, extWide.bars());
        assertTrue(extWide.visibleLogical().width() > stage.width());
        Layout fitTall = AspectRatioPolicy.fit(stage).layout(1170, 2535);
        assertEquals(Bars.LETTERBOX, fitTall.bars());
        Layout extTall = AspectRatioPolicy.extended(stage).layout(1170, 2535);
        assertEquals(Bars.NONE, extTall.bars());
        assertTrue(extTall.visibleLogical().height() > stage.height());
        Layout capped = AspectRatioPolicy.extendedBetween(stage, 4.0f / 3.0f, 21.0f / 9.0f).layout(5120, 1440);
        assertEquals(Bars.PILLARBOX, capped.bars());
    }

    @Test
    void layoutMatchesSnapshot() throws IOException {
        StringBuilder sb = new StringBuilder();
        for (var policy : policies().entrySet()) {
            for (var window : windows().entrySet()) {
                int[] size = window.getValue();
                sb.append(policy.getKey()).append(" | ").append(window.getKey()).append(' ').append(size[0])
                        .append('x').append(size[1]).append(" | ")
                        .append(policy.getValue().get().layout(size[0], size[1]).snapshot()).append('\n');
            }
        }
        if (Boolean.getBoolean("kagayaki.updateSnapshots") || !Files.exists(SNAPSHOT)) {
            Files.writeString(SNAPSHOT, sb.toString(), StandardCharsets.UTF_8);
        }
        assertEquals(Files.readString(SNAPSHOT, StandardCharsets.UTF_8), sb.toString());
    }

    @Test
    void rejectsInvalidInput() {
        AspectRatioPolicy p = AspectRatioPolicy.fit(AspectRatioPolicy.DEFAULT_STAGE);
        assertThrows(IllegalArgumentException.class, () -> p.layout(0, 100));
        assertThrows(IllegalArgumentException.class,
                () -> AspectRatioPolicy.extendedBetween(AspectRatioPolicy.DEFAULT_STAGE, 2.0f, 1.0f));
    }
}
