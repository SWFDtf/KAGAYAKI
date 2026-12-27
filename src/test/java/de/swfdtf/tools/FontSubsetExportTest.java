package de.swfdtf.tools;

import de.swfdtf.graphics.FontAtlas;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Ziel {@code #1997}: Font-Subsetting beim Export, geprüft an lokal installierten echten Schriften (keine liegt im
 * Repository; fehlt eine, wird der Test übersprungen). Je benutztem Codepoint müssen Metriken, Kerning und Rasterbild
 * mit STB TrueType, dem Schriftlader der Engine, unverändert sein.
 */
class FontSubsetExportTest {

    private static final Path WQY = Path.of("/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc");
    private static final Path UNIFONT = Path.of("/usr/share/fonts/opentype/unifont/unifont.otf");
    private static final Path INTER = Path.of("/usr/share/fonts/opentype/inter/Inter-Regular.otf");

    /** Die 3.755 häufigsten chinesischen Zeichen (GB 2312, Ebene 1). */
    private static String commonHanzi() {
        Charset gb2312 = Charset.forName("GB2312");
        StringBuilder text = new StringBuilder();
        for (int row = 0xB0; row <= 0xD7; row++) {
            for (int cell = 0xA1; cell <= 0xFE; cell++) {
                if (row != 0xD7 || cell <= 0xF9) {
                    text.append(new String(new byte[] {(byte) row, (byte) cell}, gb2312));
                }
            }
        }
        return text.toString();
    }

    private static Path project(Path temp, Path font, String dialog) throws IOException {
        Path project = temp.resolve("project");
        Files.createDirectories(project.resolve("assets/fonts"));
        Files.writeString(project.resolve("main.vjava"), "label start:\n    \"" + dialog + "\"\n    return\n",
                StandardCharsets.UTF_8);
        Files.copy(font, project.resolve("assets/fonts").resolve(font.getFileName()));
        return project;
    }

    @Test
    void exportsShrinkTypicalCjkCollectionBelowTwoMegabytes(@TempDir Path temp) throws IOException {
        assumeTrue(Files.isRegularFile(WQY), "wqy-zenhei fehlt");
        String hanzi = commonHanzi();
        Path project = project(temp, WQY, hanzi);
        Files.writeString(project.resolve("strings.json"), "{\"name\":\"\\u9f98\"}", StandardCharsets.UTF_8);

        Path vpak = StandaloneBuilder.build(project, temp.resolve("out"), null).vpakFile();
        byte[] subset;
        try (VpakArchiver.VpakArchive archive = VpakArchiver.open(vpak)) {
            subset = archive.readEntry("assets/fonts/wqy-zenhei.ttc");
        }
        byte[] source = Files.readAllBytes(WQY);
        System.out.println("[#1997] wqy-zenhei " + source.length + " -> " + subset.length + " Byte");
        assertTrue(source.length > 16_000_000);
        assertTrue(subset.length < 2_000_000, "Subset hat " + subset.length + " Byte");
        SortedSet<Integer> used = new FontSubsetterService().collectProjectCodepoints(project);
        assertTrue(used.contains(0x9F98), "JSON-Escape nicht erkannt");
        assertSameRendering(source, subset, used);
        assertEquals(subset.length, StandaloneBuilder.subsetLargeFonts(project)
                .get("assets/fonts/wqy-zenhei.ttc").length);

        Path jar = StandaloneBuilder.build(project, temp.resolve("jar"), null,
                StandaloneBuilder.ExportProfile.RELEASE, 0, new StandaloneBuilder.JarOptions(false, false)).vpakFile();
        try (java.util.jar.JarFile file = new java.util.jar.JarFile(jar.toFile())) {
            assertEquals(subset.length, file.getEntry("assets/fonts/wqy-zenhei.ttc").getSize());
        }
    }

    @Test
    void subsetsCidKeyedCffFontWithIdenticalRendering() throws IOException {
        assumeTrue(Files.isRegularFile(UNIFONT), "unifont.otf fehlt");
        byte[] source = Files.readAllBytes(UNIFONT);
        Set<Integer> codepoints = new TreeSet<>();
        (commonHanzi() + FontSubsetterService.DEFAULT_UI_CHARSET).codePoints().forEach(codepoints::add);
        FontSubsetterService.SubsetFont subset = new FontSubsetterService().subset(source, codepoints);
        System.out.println("[#1997] unifont " + source.length + " -> " + subset.result().subsetBytes() + " Byte");
        assertTrue(subset.result().subsetApplied());
        assertTrue(subset.result().subsetBytes() < 2_000_000);
        assertSameRendering(source, subset.fontBytes(), subset.result().covered());
    }

    @Test
    void prunesSubroutinesOfCffFontWithIdenticalRendering() throws IOException {
        assumeTrue(Files.isRegularFile(INTER), "Inter-Regular.otf fehlt");
        byte[] source = Files.readAllBytes(INTER);
        Set<Integer> codepoints = new TreeSet<>();
        (FontSubsetterService.DEFAULT_UI_CHARSET + "AVATAR Ťĝ").codePoints().forEach(codepoints::add);
        FontSubsetterService service = new FontSubsetterService();
        FontSubsetterService.SubsetFont subset = service.subset(source, codepoints);
        System.out.println("[#1997] Inter " + source.length + " -> " + subset.result().subsetBytes() + " Byte");
        assertArrayEquals(subset.fontBytes(), service.subset(source, codepoints).fontBytes());
        assertTrue(subset.result().subsetBytes() < source.length / 2);
        assertSameRendering(source, subset.fontBytes(), subset.result().covered());
    }

    private static void assertSameRendering(byte[] source, byte[] subset, Set<Integer> codepoints) {
        try (FontAtlas atlas = FontAtlas.fromTrueTypeBytes(subset, 32f, false)) {
            assertFalse(atlas.isBuiltinFallback());
        }
        ByteBuffer a = MemoryUtil.memAlloc(source.length).put(source).flip();
        ByteBuffer b = MemoryUtil.memAlloc(subset.length).put(subset).flip();
        try (STBTTFontinfo fa = STBTTFontinfo.calloc(); STBTTFontinfo fb = STBTTFontinfo.calloc()) {
            assertTrue(STBTruetype.stbtt_InitFont(fa, a, STBTruetype.stbtt_GetFontOffsetForIndex(a, 0)));
            assertTrue(STBTruetype.stbtt_InitFont(fb, b, STBTruetype.stbtt_GetFontOffsetForIndex(b, 0)));
            float scale = STBTruetype.stbtt_ScaleForPixelHeight(fa, 32f);
            assertEquals(scale, STBTruetype.stbtt_ScaleForPixelHeight(fb, 32f));
            int compared = 0;
            int inked = 0;
            int previous = 'A';
            for (int cp : codepoints) {
                if (Character.isISOControl(cp) || STBTruetype.stbtt_FindGlyphIndex(fa, cp) == 0) {
                    continue;
                }
                assertNotEquals(0, STBTruetype.stbtt_FindGlyphIndex(fb, cp), () -> "U+" + Integer.toHexString(cp));
                byte[] expected = raster(fa, scale, previous, cp);
                assertArrayEquals(expected, raster(fb, scale, previous, cp), () -> "U+" + Integer.toHexString(cp));
                compared++;
                inked += expected.length > 40 ? 1 : 0;
                previous = cp;
            }
            assertTrue(compared > 100 && inked > compared / 2, compared + " verglichen, " + inked + " sichtbar");
        } finally {
            MemoryUtil.memFree(a);
            MemoryUtil.memFree(b);
        }
    }

    /** Vorschub, Seitenlage, Kerning zum Vorgänger, Bitmap-Rahmen und Rasterbild eines Zeichens. */
    private static byte[] raster(STBTTFontinfo font, float scale, int previous, int cp) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer v = stack.mallocInt(6);
            STBTruetype.stbtt_GetCodepointHMetrics(font, cp, v.slice(0, 1), v.slice(1, 1));
            STBTruetype.stbtt_GetCodepointBitmapBox(font, cp, scale, scale,
                    v.slice(2, 1), v.slice(3, 1), v.slice(4, 1), v.slice(5, 1));
            int width = v.get(4) - v.get(2);
            int height = v.get(5) - v.get(3);
            ByteBuffer out = ByteBuffer.allocate(28 + width * height);
            for (int i = 0; i < 6; i++) {
                out.putInt(v.get(i));
            }
            out.putInt(STBTruetype.stbtt_GetCodepointKernAdvance(font, previous, cp));
            if (width > 0 && height > 0) {
                ByteBuffer bitmap = MemoryUtil.memCalloc(width * height);
                STBTruetype.stbtt_MakeCodepointBitmap(font, bitmap, width, height, width, scale, scale, cp);
                out.put(bitmap);
                MemoryUtil.memFree(bitmap);
            }
            return out.array();
        }
    }
}
