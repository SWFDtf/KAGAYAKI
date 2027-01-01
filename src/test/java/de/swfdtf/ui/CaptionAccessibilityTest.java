package de.swfdtf.ui;

import de.swfdtf.audio.ClosedCaptionQueue;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.math.Rect2f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptionAccessibilityTest {

    @Test
    void explosionBehindLeftShowsAtLowerLeftEdge() {
        float bearing = DirectionalAudioRadarHud.bearing(new Vector3f(-1, 0, 1), new Vector3f(0, 0, -1),
                new Vector3f(0, 1, 0));
        DirectionalAudioRadarHud hud = new DirectionalAudioRadarHud();
        hud.setEdgeMode(true);
        hud.show(List.of(new DirectionalAudioRadarHud.Blip(1, DirectionalAudioRadarHud.Category.EXPLOSION, bearing),
                new DirectionalAudioRadarHud.Blip(2, DirectionalAudioRadarHud.Category.SPEECH, 10)));
        assertEquals(1, hud.offscreenBlips().size());
        Vector2f p = DirectionalAudioRadarHud.edgePosition(new Rect2f(0, 0, 1920, 1080), bearing);
        assertEquals(1080 - 32, p.y, 0.5);
        assertTrue(p.x < 960 && p.x > 0, "x=" + p.x);
    }

    @Test
    void furiganaIsCentredAboveItsKanjiWithoutOverlap() {
        assertEquals("[name] {ruby:漢字|かんじ}", RubyAnnotationRenderer.fromBrackets("[name] [漢字|かんじ]"));
        ClosedCaptionQueue queue = new ClosedCaptionQueue();
        queue.push(ClosedCaptionQueue.CaptionCategory.values()[0], "", "[漢字|かんじ]を読む", 5.0);
        queue.push(ClosedCaptionQueue.CaptionCategory.values()[0], "", "[日本|にほん]の[夏|なつ]", 5.0);
        ClosedCaptionOverlayScreen screen = new ClosedCaptionOverlayScreen(queue);
        screen.syncFromQueue();
        for (TextWidget line : screen.getCaptionWidgets().subList(0, 2)) {
            StyledTextLayout layout = line.getLayout();
            assertTrue(line.getPreferredHeight() >= layout.getTotalHeight());
            for (StyledTextLayout.RubyLayout ruby : layout.getRubyLayouts()) {
                float base = 0;
                float end = 0;
                var glyphs = layout.getGlyphQuads().stream()
                        .filter(q -> q.charIndex() >= ruby.startCharIndex() && q.charIndex() < ruby.endCharIndex())
                        .toList();
                base = glyphs.getFirst().x();
                end = glyphs.getLast().x() + glyphs.getLast().width();
                assertEquals((base + end) / 2, ruby.x() + ruby.width() / 2, 2.0);
                assertTrue(ruby.baselineY() > 0);
            }
        }
    }

    @Test
    void contrastCheckWarnsForThinCaptionBoxes() {
        assertTrue(CaptionContrastCheck.warning("#ffffff", "#000000", 0.3).isPresent());
        assertTrue(CaptionContrastCheck.warning("#ffffff", "#000000", 0.8).isEmpty());
        assertTrue(CaptionContrastCheck.worstRatio("#ffffff", "#000000", 1.0) > 20.9);
    }
}
