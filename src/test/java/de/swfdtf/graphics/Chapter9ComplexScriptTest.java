package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Thai, Lao, Khmer, Tibetisch, Mongolisch und chinesische Satzzeichen. Die Erwartungen sind die Ausgabe von
 * {@code hb-shape} (HarfBuzz 8.3.0) mit denselben Schriften: {@code glyph+advance} oder {@code glyph@x,y+advance}.
 */
class Chapter9ComplexScriptTest {

    private static final Path FONTS = Path.of("src/test/resources/fonts/intl");

    private static OpenTypeFontFile font(String name) throws IOException {
        return OpenTypeFontFile.parse(Files.readAllBytes(FONTS.resolve(name)));
    }

    private static String shape(OpenTypeShaper shaper, String text) {
        return shaper.shape(text, null, null).glyphs().stream()
                .map(g -> g.glyphId() + (g.xOffset() == 0 && g.yOffset() == 0 ? ""
                        : "@" + g.xOffset() + "," + g.yOffset()) + "+" + g.xAdvance())
                .collect(Collectors.joining("|"));
    }

    private static void assertShape(String fontName, String text, String harfBuzz) throws IOException {
        assertEquals(harfBuzz, shape(new OpenTypeShaper(font(fontName)), text), text);
    }

    @Test
    void thaiAndLaoStackToneMarksLikeHarfBuzz() throws IOException {
        assertShape("NotoSansThai.ttf", "ที่ปั้น",
                "117+609|94@-3,0+0|44@-3,0+0|80+605|46@-1,0+0|49@-188,-40+0|71+613");
        assertShape("NotoSansThai.ttf", "ก่ก้ิ", "29+600|42@-2,0+0|29+600|47@-2,0+0|92@-105,309+0");
        assertShape("NotoSansLao.ttf", "ຂ້ອຍຊື່",
                "10+615|93@-392,0+0|49+620|24+614|23+615|73@-582,0+0|92@-276,0+0");
    }

    @Test
    void khmerReordersAndStacksLikeHarfBuzz() throws IOException {
        assertShape("NotoSansKhmer.ttf", "ខ្មែរស្ត្រី",
                "132+288|50+635|216@22,-26+0|78+288|220+287|83+928|204@14,-26+0|109@-32,-29+0");
        assertShape("NotoSansKhmer.ttf", "កោះធ្វើ",
                "131+288|236+924|139+386|131+288|68+635|223@-2,-26+0|109@-46,-29+0");
    }

    @Test
    void tibetanTripleStackBecomesOneGlyphInsideTheLine() throws IOException {
        assertShape("NotoSerifTibetan.ttf", "སྒྲ", "1102+675");
        assertShape("NotoSerifTibetan.ttf", "བསྒྲུབས", "27+641|1103+675|27+641|43+675");
        OpenTypeFontFile tibetan = font("NotoSerifTibetan.ttf");
        for (String stack : List.of("སྒྲ", "སྒྲུ")) {
            for (TextShaper.ShapedGlyph g : new OpenTypeShaper(tibetan).shape(stack, null, null).glyphs()) {
                OpenTypeFontFile.GlyphOutline outline = tibetan.outline(g.glyphId());
                // Die Zeile reicht von der Oberlänge bis zur Unterlänge der Schrift.
                assertTrue(outline.yMax() + g.yOffset() <= tibetan.ascender(), stack);
                assertTrue(outline.yMin() + g.yOffset() >= tibetan.descender(), stack);
            }
        }
    }

    @Test
    void mongolianLettersJoinLikeHarfBuzz() throws IOException {
        assertShape("NotoSansMongolian.ttf", "ᠮᠣᠩᠭᠣᠯ ᠪᠢᠴᠢᠭ",
                "1653+492|1202+573|1268+614|1584+838|1660+383|3+260|1301+917|1701+530|1194+361|1541+668");
    }

    @Test
    void chinesePunctuationFollowsTheLanguageOfTheRegion() throws IOException {
        OpenTypeFontFile cjk = font("NotoSansCJKjp-Regular.otf");
        String simplified = shape(new OpenTypeShaper(cjk, "ZHS "), "你好，世界！");
        String traditional = shape(new OpenTypeShaper(cjk, "ZHT "), "你好，世界！");
        assertEquals("9987+1000|14225+1000|59058+1000|9514+1000|27105+1000|63147+1000", simplified);
        assertEquals("9987+1000|14226+1000|63148+1000|9514+1000|27105+1000|59047+1000", traditional);
        // Das Komma wandert von unten links in die Mitte des Feldes.
        float[] mainland = center("NotoSansCJKjp-Regular.otf", 59058);
        float[] taiwan = center("NotoSansCJKjp-Regular.otf", 63148);
        assertTrue(mainland[0] < 350 && mainland[1] < 200, "unten links");
        assertTrue(Math.abs(taiwan[0] - 500) < 120 && taiwan[1] > 250, "mittig");
        assertEquals("ZHT ", OpenTypeShaper.languageFor("zh_TW"));
        assertEquals("ZHS ", OpenTypeShaper.languageFor("zh-CN"));
        assertEquals("JAN ", OpenTypeShaper.languageFor("ja"));
        assertNull(OpenTypeShaper.languageFor("de"));
    }

    /** Mitte des Glyph-Kastens in Font-Einheiten; STB liest auch CFF-Umrisse. */
    private static float[] center(String fontName, int glyph) throws IOException {
        byte[] bytes = Files.readAllBytes(FONTS.resolve(fontName));
        ByteBuffer data = MemoryUtil.memAlloc(bytes.length).put(bytes).flip();
        try (STBTTFontinfo info = STBTTFontinfo.malloc(); MemoryStack stack = MemoryStack.stackPush()) {
            assertTrue(STBTruetype.stbtt_InitFont(info, data));
            IntBuffer box = stack.mallocInt(4);
            IntBuffer x0 = box.slice(0, 1);
            IntBuffer y0 = box.slice(1, 1);
            IntBuffer x1 = box.slice(2, 1);
            IntBuffer y1 = box.slice(3, 1);
            assertTrue(STBTruetype.stbtt_GetGlyphBox(info, glyph, x0, y0, x1, y1));
            return new float[] {(x0.get(0) + x1.get(0)) / 2.0f, (y0.get(0) + y1.get(0)) / 2.0f};
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    @Test
    void thaiBreaksOnlyBetweenDictionaryWords() {
        int[] text = "สวัสดีครับผมชื่อไทย".codePoints().toArray();
        boolean[] allowed = WordBreaks.inside(text);
        for (int i = 1; i < text.length; i++) {
            assertEquals(i == 6 || i == 10 || i == 12 || i == 16, allowed[i], "Position " + i);
        }
    }
}
