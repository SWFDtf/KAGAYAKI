package de.swfdtf.ui;

import de.swfdtf.ui.StyledSubtitleRenderer.Frame;
import de.swfdtf.ui.StyledSubtitleRenderer.LineItem;
import de.swfdtf.ui.StyledSubtitleRenderer.RunItem;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Konformitätstest {@code #2046} gegen das Referenzskript {@code subtitles/dual_speaker.ass}: Die erwarteten
 * Rechtecke sind aus der ASS-Spezifikation von Hand abgeleitet (Metrik: {@code 0,5 em} je Zeichen, Zeilenhöhe
 * {@code 1 em}), nicht aus der Renderer-Ausgabe.
 */
class StyledSubtitleRendererTest {

    private static final int W = 1920;
    private static final int H = 1080;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final int YELLOW = 0xFFFFFF00;
    private static final int RED = 0xFFFF0000;

    private static SubtitleTrack track;
    private final StyledSubtitleRenderer renderer = new StyledSubtitleRenderer();

    @BeforeAll
    static void load() throws IOException {
        try (InputStream in = StyledSubtitleRendererTest.class.getResourceAsStream("/subtitles/dual_speaker.ass")) {
            track = AssSubtitleParser.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static LineItem line(Frame frame, String text) {
        return frame.lines().stream().filter(l -> l.text().equals(text)).findFirst()
                .orElseThrow(() -> new AssertionError("Zeile fehlt: " + text + " in " + frame.lines().stream()
                        .map(LineItem::text).toList()));
    }

    private static void assertRect(LineItem l, int x, int y, int w, int h) {
        assertEquals(List.of(x, y, w, h), List.of(l.x(), l.y(), l.width(), l.height()), l.text());
    }

    private static int px(int[] pixels, int x, int y) {
        return pixels[y * W + x];
    }

    @Test
    void parserReadsScriptInfoStylesAndTags() {
        assertEquals(1920, track.playResX());
        assertEquals(1080, track.playResY());
        assertTrue(track.scaledBorderAndShadow());
        assertEquals(9, track.cues().size());
        SubtitleTrack.Style b = track.styles().get("SpeakerB");
        assertEquals(YELLOW, b.primary());
        assertEquals(0xFF808080, b.backColor());
        assertEquals(RED, track.styles().get("Default").secondary());
        SubtitleTrack.Cue left = track.cues().get(0);
        assertEquals(1, left.alignment());
        assertEquals(100.0f, left.posX());
        assertEquals(900.0f, left.posY());
        assertEquals(1000L, left.startMs());
        assertEquals(6000L, left.endMs());
        SubtitleTrack.Cue karaoke = track.cues().get(6);
        assertEquals(3, karaoke.lines().get(0).size());
        assertEquals(SubtitleTrack.KaraokeKind.K, karaoke.lines().get(0).get(0).karaoke());
        assertEquals(SubtitleTrack.KaraokeKind.KF, karaoke.lines().get(0).get(1).karaoke());
        assertEquals(500L, karaoke.lines().get(0).get(1).karaokeStart());
        assertEquals(1000L, karaoke.lines().get(0).get(1).karaokeLength());
        assertEquals(SubtitleTrack.KaraokeKind.KO, karaoke.lines().get(0).get(2).karaoke());
    }

    @Test
    void dualSpeakerPositionsAreExactAtEveryStage() {
        assertTrue(renderer.layout(track, 500, W, H).lines().isEmpty());

        Frame one = renderer.layout(track, 1500, W, H);
        assertEquals(1, one.lines().size());
        assertRect(line(one, "Left speaker line"), 100, 850, 425, 50);

        Frame two = renderer.layout(track, 2500, W, H);
        assertEquals(2, two.lines().size());
        assertRect(line(two, "Left speaker line"), 100, 850, 425, 50);
        assertRect(line(two, "Right speaker reply"), 1345, 850, 475, 50);

        Frame overlap = renderer.layout(track, 3500, W, H);
        assertEquals(4, overlap.lines().size());
        // \pos-Ereignisse bleiben exakt stehen, auch wenn sie einander überdecken (763..1038 / 863..1138).
        assertRect(line(overlap, "Overlap one"), 763, 475, 275, 50);
        assertRect(line(overlap, "Overlap two"), 863, 475, 275, 50);

        Frame stacked = renderer.layout(track, 4500, W, H);
        assertEquals(9, stacked.lines().size());
        // Automatische Positionen: erste unten mittig, zweite weicht nach oben aus (990 - 50 = 940).
        assertRect(line(stacked, "Narrator first"), 785, 990, 350, 50);
        assertRect(line(stacked, "Second narrator"), 773, 940, 375, 50);
        assertRect(line(stacked, "Left speaker line"), 100, 850, 425, 50);
        assertRect(line(stacked, "Right speaker reply"), 1345, 850, 475, 50);
        assertRect(line(stacked, "Grad"), 1800, 200, 100, 50);
        assertRect(line(stacked, "Fade"), 100, 575, 100, 50);

        Frame late = renderer.layout(track, 6000, W, H);
        assertEquals(3, late.lines().size(), "nur Ebene 1 und 2 (Karaoke, Grad, Fade) bleiben nach 6 s");
        assertEquals("Karaoke", late.lines().get(0).text());
    }

    @Test
    void layersControlDrawOrderAndPositionedEventsKeepPixelOrder() {
        Frame stacked = renderer.layout(track, 4500, W, H);
        List<Integer> layers = stacked.lines().stream().map(LineItem::layer).toList();
        assertEquals(layers.stream().sorted().toList(), layers);

        int[] pixels = renderer.rasterize(renderer.layout(track, 3500, W, H));
        // E2 (weiß) 763..1037, E3 (gelb) 863..1137, beide y 475..524, Kontur 2 px, Schatten (2,2) schwarz/grau.
        assertEquals(WHITE, px(pixels, 860, 500));
        assertEquals(BLACK, px(pixels, 861, 500), "Kontur von E3 liegt über der Füllung von E2");
        assertEquals(BLACK, px(pixels, 862, 500));
        assertEquals(YELLOW, px(pixels, 863, 500));
        assertEquals(YELLOW, px(pixels, 900, 500), "Überlappung: später gezeichnetes Ereignis liegt oben");
        assertEquals(YELLOW, px(pixels, 1137, 500));
        assertEquals(WHITE, px(pixels, 800, 500));
        assertEquals(0, px(pixels, 760, 500), "links der Kontur von E2 (ab x = 761) bleibt leer");
    }

    @Test
    void outlineShadowAndFillRastersAreExactPixels() {
        int[] pixels = renderer.rasterize(renderer.layout(track, 2500, W, H));
        // E0: Füllung (100,850,425,50) weiß; Kontur 2 px -> (98,848,429,54) schwarz; Schatten +2,+2 schwarz.
        assertEquals(WHITE, px(pixels, 100, 850));
        assertEquals(WHITE, px(pixels, 524, 899));
        assertEquals(BLACK, px(pixels, 99, 850));
        assertEquals(BLACK, px(pixels, 98, 848));
        assertEquals(0, px(pixels, 97, 848));
        assertEquals(0, px(pixels, 98, 847));
        assertEquals(BLACK, px(pixels, 528, 870), "Schatten rechts neben der Kontur");
        assertEquals(0, px(pixels, 529, 870));
        // E1 (SpeakerB): gelb, Schatten grau (0x808080), Füllung 1345..1819.
        assertEquals(YELLOW, px(pixels, 1345, 850));
        assertEquals(YELLOW, px(pixels, 1819, 899));
        assertEquals(0xFF808080, px(pixels, 1823, 870));
        assertEquals(0xFF808080, px(pixels, 1500, 903));
        assertEquals(0, px(pixels, 1824, 870));
    }

    @Test
    void karaokeStatesFollowTheClockExactly() {
        // rel = 1000: "Ka" (\k, ab 0) voll, "ra" (\kf 500..1500) zur Hälfte, "oke" (\ko ab 1500) noch nicht.
        Frame frame = renderer.layout(track, 5000, W, H);
        LineItem karaoke = line(frame, "Karaoke");
        List<RunItem> runs = karaoke.runs();
        assertEquals(3, runs.size());
        assertEquals(List.of(100, 150, 200), runs.stream().map(RunItem::x).toList());
        assertEquals(List.of(50, 50, 75), runs.stream().map(RunItem::width).toList());
        assertEquals(List.of(50, 25, 0), runs.stream().map(RunItem::filledWidth).toList());
        assertEquals(List.of(2, 2, 0), runs.stream().map(RunItem::outlinePx).toList(), "\\ko: Kontur erst ab Beginn");
        int[] pixels = renderer.rasterize(frame);
        assertEquals(WHITE, px(pixels, 120, 120));
        assertEquals(WHITE, px(pixels, 174, 120), "gefüllt bis 175");
        assertEquals(RED, px(pixels, 175, 120), "danach Sekundärfarbe");
        assertEquals(RED, px(pixels, 199, 120));
        assertEquals(RED, px(pixels, 230, 120), "\\ko vor Beginn: Sekundärfarbe");

        // rel = 200: "Ka" gefüllt, "ra" bei 0 %, "oke" aus.
        List<RunItem> early = line(renderer.layout(track, 4200, W, H), "Karaoke").runs();
        assertEquals(List.of(50, 0, 0), early.stream().map(RunItem::filledWidth).toList());
        // rel = 2500: alles gefüllt.
        List<RunItem> done = line(renderer.layout(track, 6500, W, H), "Karaoke").runs();
        assertEquals(List.of(50, 50, 75), done.stream().map(RunItem::filledWidth).toList());
        assertEquals(List.of(2, 2, 2), done.stream().map(RunItem::outlinePx).toList());
    }

    @Test
    void colorTransitionAndFourCornerGradientAreExact() {
        // \t(0,2000,\1c&H0000FF&): weiß -> rot, bei rel = 1000 halb (G/B: 127,5 -> 128).
        RunItem fade = line(renderer.layout(track, 5000, W, H), "Fade").runs().get(0);
        assertEquals(0xFFFF8080, fade.fill());
        assertEquals(0xFFFFFFFF, line(renderer.layout(track, 4000, W, H), "Fade").runs().get(0).fill());
        assertEquals(RED, line(renderer.layout(track, 7000, W, H), "Fade").runs().get(0).fill());

        int[] pixels = renderer.rasterize(renderer.layout(track, 4500, W, H));
        assertEquals(0xFF0000FF, px(pixels, 1800, 200), "oben links = \\1vc-Ecke 1 (blau)");
        assertEquals(0xFF00FF00, px(pixels, 1899, 200), "oben rechts = Ecke 2 (grün)");
        assertEquals(0xFFFF0000, px(pixels, 1800, 249), "unten links = Ecke 3 (rot)");
        assertEquals(0xFFFFFFFF, px(pixels, 1899, 249), "unten rechts = Ecke 4 (weiß)");
    }

    @Test
    void fadeScalesAlphaAndMoveInterpolatesPosition() {
        SubtitleTrack t = AssSubtitleParser.parse("""
                [Script Info]
                PlayResX: 1920
                PlayResY: 1080
                [V4+ Styles]
                Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, \
                Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, \
                Alignment, MarginL, MarginR, MarginV, Encoding
                Style: Default,Arial,40,&H00FFFFFF,&H000000FF,&H00000000,&H00000000,0,0,0,0,100,100,0,0,1,0,0,7,0,0,0,1
                [Events]
                Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
                Dialogue: 0,0:00:00.00,0:00:04.00,Default,,0,0,0,,{\\an7\\fad(500,500)\\move(0,0,400,200)}AB
                """);
        // 40 px, 2 Zeichen -> 40 x 40. Halbe Einblendung bei 250 ms: alpha 255 * 0,5 = 127,5 -> 128.
        Frame f = renderer.layout(t, 250, W, H);
        RunItem run = f.lines().get(0).runs().get(0);
        assertEquals(0x80FFFFFF, run.fill());
        // \move über die ganze Dauer (4 s): bei 1 s ein Viertel -> (100, 50).
        LineItem l = renderer.layout(t, 1000, W, H).lines().get(0);
        assertEquals(List.of(100, 50, 40, 40), List.of(l.x(), l.y(), l.width(), l.height()));
        assertEquals(WHITE, l.runs().get(0).fill());
        assertEquals(0x80FFFFFF, renderer.layout(t, 3750, W, H).lines().get(0).runs().get(0).fill());
    }

    @Test
    void autoWrapBreaksGreedilyAtSpacesAndCentersEachLine() {
        String words = "abcdefghi ".repeat(12).trim();
        SubtitleTrack t = AssSubtitleParser.parse("""
                [Script Info]
                PlayResX: 1920
                PlayResY: 1080
                [V4+ Styles]
                Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, \
                Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, \
                Alignment, MarginL, MarginR, MarginV, Encoding
                Style: Default,Arial,50,&H00FFFFFF,&H000000FF,&H00000000,&H00000000,0,0,0,0,100,100,0,0,1,0,0,2,40,40,\
                40,1
                [Events]
                Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
                Dialogue: 0,0:00:00.00,0:00:02.00,Default,,0,0,0,,%s
                """.formatted(words));
        Frame f = renderer.layout(t, 500, W, H);
        assertEquals(2, f.lines().size());
        // 7 Wörter: 225 + 6 * 250 = 1725 px; 5 Wörter: 225 + 4 * 250 = 1225 px; Block 100 px hoch, unten bei 1040.
        assertRect(f.lines().get(0), 98, 940, 1725, 50);
        assertRect(f.lines().get(1), 348, 990, 1225, 50);
        assertEquals("abcdefghi ".repeat(6) + "abcdefghi", f.lines().get(0).text());
        assertEquals("abcdefghi ".repeat(4) + "abcdefghi", f.lines().get(1).text());
    }

    @Test
    void scalingToAnotherResolutionKeepsGeometryProportional() {
        Frame f = renderer.layout(track, 1500, 1280, 720);
        // sx = sy = 2/3: Schrift 33,33 px, Text 17 Zeichen -> 283,33 px.
        LineItem l = line(f, "Left speaker line");
        assertRect(l, 67, 567, 283, 33);
        int[] pixels = renderer.rasterize(f);
        assertEquals(1280 * 720, pixels.length);
        assertEquals(WHITE, pixels[580 * 1280 + 100]);
        // Kontur skaliert mit: 2 * 2/3 = 1,33 -> 1 px.
        assertEquals(1, l.runs().get(0).outlinePx());
    }

    @Test
    void layoutIsDeterministicAndRasterChecksumMatchesGolden() {
        int[] a = renderer.rasterize(renderer.layout(track, 4500, W, H));
        int[] b = renderer.rasterize(renderer.layout(track, 4500, W, H));
        assertArrayEquals(a, b);
        CRC32 crc = new CRC32();
        for (int p : a) {
            crc.update(p >>> 24);
            crc.update(p >>> 16);
            crc.update(p >>> 8);
            crc.update(p);
        }
        assertEquals(GOLDEN_CRC_T4500, crc.getValue(), "Golden-Checksumme des Rasters bei 4,5 s");
    }

    private static final long GOLDEN_CRC_T4500 = 2107952471L;

    @Test
    void legacySsaScriptIsConvertedToNumpadAlignment() {
        SubtitleTrack ssa = AssSubtitleParser.parse("""
                [Script Info]
                ScriptType: v4.00
                PlayResX: 640
                PlayResY: 480

                [V4 Styles]
                Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, TertiaryColour, BackColour, Bold, \
                Italic, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, AlphaLevel, Encoding
                Style: Default,Arial,20,16777215,255,0,0,0,0,1,2,1,6,10,10,10,0,0

                [Events]
                Format: Marked, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
                Dialogue: Marked=0,0:00:01.00,0:00:02.00,Default,,0000,0000,0000,,Hi\\Nthere{\\a11}!
                """);
        SubtitleTrack.Style style = ssa.styles().get("Default");
        assertEquals(8, style.alignment(), "SSA 6 = oben mittig = Ziffernblock 8");
        assertEquals(WHITE, style.primary());
        assertEquals(RED, style.secondary());
        SubtitleTrack.Cue cue = ssa.cues().get(0);
        assertEquals(2, cue.lines().size());
        assertEquals(6, cue.alignment(), "SSA a11 = Mitte rechts = Ziffernblock 6");
        Frame f = new StyledSubtitleRenderer().layout(ssa, 1500, 640, 480);
        assertEquals(2, f.lines().size());
    }

    @Test
    void ttmlRegionsPlaceTwoSpeakersAndDoctypeIsRejected() {
        String ttml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <tt xmlns="http://www.w3.org/ns/ttml" xmlns:tts="http://www.w3.org/ns/ttml#styling"
                    xmlns:xml="http://www.w3.org/XML/1998/namespace">
                  <head>
                    <styling>
                      <style xml:id="base" tts:color="white" tts:textOutline="black 2px"/>
                      <style xml:id="red" style="base" tts:color="#FF0000"/>
                    </styling>
                    <layout>
                      <region xml:id="left" tts:origin="10% 70%" tts:extent="40% 20%"
                              tts:displayAlign="after" tts:textAlign="left"/>
                      <region xml:id="right" tts:origin="50% 70%" tts:extent="40% 20%"
                              tts:displayAlign="after" tts:textAlign="right"/>
                    </layout>
                  </head>
                  <body>
                    <div>
                      <p begin="00:00:01.000" end="00:00:04.000" region="left" style="base">Hello</p>
                      <p begin="2.5s" dur="2s" region="right" style="base">Right <span style="red">speaker</span></p>
                      <p begin="300ms" end="900ms">Default region</p>
                    </div>
                  </body>
                </tt>
                """;
        SubtitleTrack t = TtmlSubtitleParser.parse(ttml);
        assertEquals(3, t.cues().size());
        assertEquals(2500L, t.cues().get(1).startMs());
        assertEquals(4500L, t.cues().get(1).endMs());
        Frame f = renderer.layout(t, 3000, W, H);
        // Schrift 5 % der Höhe = 54 px -> 27 px je Zeichen. Links: Anker (192, 972) unten links.
        LineItem left = line(f, "Hello");
        assertRect(left, 192, 918, 135, 54);
        // Rechts: Anker (1728, 972) unten rechts, "Right speaker" = 13 Zeichen = 351 px.
        LineItem right = line(f, "Right speaker");
        assertRect(right, 1377, 918, 351, 54);
        assertEquals(WHITE, right.runs().get(0).fill());
        assertEquals(RED, right.runs().get(1).fill());
        assertEquals(2, right.runs().get(0).outlinePx());
        assertThrows(IllegalArgumentException.class, () -> TtmlSubtitleParser.parse(
                "<!DOCTYPE tt [<!ENTITY x \"y\">]><tt xmlns=\"http://www.w3.org/ns/ttml\"/>"));
        assertThrows(IllegalArgumentException.class, () -> TtmlSubtitleParser.parse("<tt"));
    }
}
