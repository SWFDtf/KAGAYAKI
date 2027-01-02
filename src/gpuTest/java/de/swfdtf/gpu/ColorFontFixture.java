package de.swfdtf.gpu;

import de.swfdtf.graphics.OpenTypeFontBuilder;
import de.swfdtf.graphics.OpenTypeFontFile;
import org.lwjgl.stb.STBIWriteCallback;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryUtil;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Prozedural erzeugte Testschriften mit Farbtabellen ({@code COLR} v0/v1, {@code CPAL}, {@code CBLC}/{@code CBDT},
 * {@code sbix}) für die GPU-Tests von {@code ColorGlyphDecoder} und {@code ColorTextBatch}. Alle Schriften haben
 * 1000 Einheiten pro Em; das Emoji liegt jeweils auf einem festen Codepoint.
 */
final class ColorFontFixture {

    /** Codepoint der COLRv0-Flamme (rot mit gelbem Kern). */
    static final int FIRE = 0x1F525;
    /** Codepoint des COLRv1-Regenbogens (grüner Balken, Verlaufsbalken). */
    static final int RAINBOW = 0x1F308;
    /** Codepoint des CBDT-Smileys (PNG-Scheibe 20×20). */
    static final int CBDT_FACE = 0x1F600;
    /** Codepoint des sbix-Smileys (PNG-Scheibe 20×20). */
    static final int SBIX_FACE = 0x1F601;

    private ColorFontFixture() {
    }

    /** Minimaler Big-Endian-Schreiber. */
    static final class Bin {
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        Bin u8(int v) {
            bytes.write(v);
            return this;
        }

        Bin u16(int v) {
            bytes.write(v >>> 8);
            bytes.write(v);
            return this;
        }

        Bin u24(int v) {
            return u8(v >>> 16).u16(v & 0xFFFF);
        }

        Bin u32(long v) {
            return u16((int) (v >>> 16) & 0xFFFF).u16((int) v & 0xFFFF);
        }

        Bin raw(byte[] data) {
            bytes.write(data, 0, data.length);
            return this;
        }

        Bin zeros(int count) {
            for (int i = 0; i < count; i++) {
                bytes.write(0);
            }
            return this;
        }

        int size() {
            return bytes.size();
        }

        byte[] toBytes() {
            return bytes.toByteArray();
        }
    }

    private static OpenTypeFontFile withTables(OpenTypeFontBuilder b, Map<String, byte[]> extra) {
        OpenTypeFontFile base = OpenTypeFontFile.parse(b.build());
        Map<String, byte[]> tables = new TreeMap<>();
        for (String tag : base.tableTags()) {
            tables.put(tag, base.tableBytes(tag));
        }
        tables.putAll(extra);
        return OpenTypeFontFile.parse(OpenTypeFontBuilder.assemble(tables));
    }

    /** Normale Textschrift: Leerzeichen sowie die Glyphen H, i und ! als Blockformen. */
    static OpenTypeFontFile textFont() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("FixtureText", 1000, 800, -200);
        b.mapCodepoint(' ', b.addGlyph("space", 300, List.of()));
        b.mapCodepoint('H', b.addGlyph("H", 700, List.of(OpenTypeFontBuilder.rectangle(80, 0, 200, 700),
                OpenTypeFontBuilder.rectangle(500, 0, 620, 700), OpenTypeFontBuilder.rectangle(200, 300, 500, 400))));
        b.mapCodepoint('i', b.addGlyph("i", 300, List.of(OpenTypeFontBuilder.rectangle(90, 0, 210, 500),
                OpenTypeFontBuilder.rectangle(90, 580, 210, 700))));
        b.mapCodepoint('!', b.addGlyph("exclam", 300, List.of(OpenTypeFontBuilder.rectangle(90, 0, 210, 120),
                OpenTypeFontBuilder.rectangle(90, 250, 210, 700))));
        return OpenTypeFontFile.parse(b.build());
    }

    private static byte[] cpal(int[][] bgra) {
        Bin t = new Bin();
        t.u16(0).u16(bgra.length).u16(1).u16(bgra.length).u32(14 + 0).u16(0);
        for (int[] c : bgra) {
            t.u8(c[0]).u8(c[1]).u8(c[2]).u8(c[3]);
        }
        return t.toBytes();
    }

    /** COLRv0: Flamme aus roter Scheibe und gelbem Kern; Palette: Rot, Gelb. */
    static OpenTypeFontFile colrV0Font() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("FixtureColrV0", 1000, 800, -200);
        int fire = b.addGlyph("fire", 1000, List.of());
        int disc = b.addGlyph("fire.disc", 1000, List.of(OpenTypeFontBuilder.ellipse(500, 400, 450, 450)));
        int core = b.addGlyph("fire.core", 1000, List.of(OpenTypeFontBuilder.ellipse(500, 400, 220, 220)));
        b.mapCodepoint(FIRE, fire);
        Bin colr = new Bin();
        colr.u16(0).u16(1).u32(14).u32(20).u16(2);
        colr.u16(fire).u16(0).u16(2);
        colr.u16(disc).u16(0).u16(core).u16(1);
        return withTables(b, Map.of("COLR", colr.toBytes(),
                "CPAL", cpal(new int[][] {{0, 0, 255, 255}, {0, 255, 255, 255}})));
    }

    /** Wie {@link #colrV0Font()}, aber mit zwei Paletten: Rot/Gelb für hell, Blau/Grün für dunkel. */
    static OpenTypeFontFile themedColorFont() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("FixtureThemed", 1000, 800, -200);
        int fire = b.addGlyph("fire", 1000, List.of());
        int disc = b.addGlyph("fire.disc", 1000, List.of(OpenTypeFontBuilder.ellipse(500, 400, 450, 450)));
        int core = b.addGlyph("fire.core", 1000, List.of(OpenTypeFontBuilder.ellipse(500, 400, 220, 220)));
        b.mapCodepoint(FIRE, fire);
        Bin colr = new Bin();
        colr.u16(0).u16(1).u32(14).u32(20).u16(2);
        colr.u16(fire).u16(0).u16(2);
        colr.u16(disc).u16(0).u16(core).u16(1);
        Bin cpal = new Bin();
        cpal.u16(0).u16(2).u16(2).u16(4).u32(16).u16(0).u16(2);
        for (int[] c : new int[][] {{0, 0, 255, 255}, {0, 255, 255, 255}, {255, 0, 0, 255}, {0, 255, 0, 255}}) {
            cpal.u8(c[0]).u8(c[1]).u8(c[2]).u8(c[3]);
        }
        return withTables(b, Map.of("COLR", colr.toBytes(), "CPAL", cpal.toBytes()));
    }

    /** COLRv1: PaintColrLayers mit grünem Balken (PaintSolid) und rot→blauem Verlaufsbalken. */
    static OpenTypeFontFile colrV1Font() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("FixtureColrV1", 1000, 800, -200);
        int rainbow = b.addGlyph("rainbow", 1000, List.of());
        int bar = b.addGlyph("bar", 1000, List.of(OpenTypeFontBuilder.rectangle(0, 0, 500, 300)));
        int wide = b.addGlyph("wide", 1000, List.of(OpenTypeFontBuilder.rectangle(0, 350, 1000, 650)));
        b.mapCodepoint(RAINBOW, rainbow);
        Bin t = new Bin();
        t.u16(1).u16(0).u32(0).u32(0).u16(0).u32(34).u32(50).u32(0).u32(0).u32(0);
        // BaseGlyphList @34
        t.u32(1).u16(rainbow).u32(10);
        // PaintColrLayers @44
        t.u8(1).u8(2).u32(0);
        // LayerList @50
        t.u32(2).u32(12).u32(23);
        // Layer A @62: PaintGlyph -> PaintSolid(@68)
        t.u8(10).u24(6).u16(bar);
        t.u8(2).u16(1).u16(16384);
        // Layer B @73: PaintGlyph -> PaintLinearGradient(@79)
        t.u8(10).u24(6).u16(wide);
        t.u8(4).u24(16).u16(0).u16(0).u16(1000).u16(0).u16(0).u16(1000);
        // ColorLine @95
        t.u8(0).u16(2).u16(0).u16(0).u16(16384).u16(16384).u16(2).u16(16384);
        return withTables(b, Map.of("COLR", t.toBytes(),
                "CPAL", cpal(new int[][] {{0, 0, 255, 255}, {0, 200, 0, 255}, {255, 0, 0, 255}})));
    }

    /** Straight-Alpha-PNG: rote Scheibe mit antialiasiertem Rand auf transparent-schwarzem Grund. */
    static byte[] discPng(int size) {
        ByteBuffer pixels = MemoryUtil.memAlloc(size * size * 4);
        try {
            double r = size / 2.0 - 1.0;
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    double d = Math.hypot(x + 0.5 - size / 2.0, y + 0.5 - size / 2.0);
                    double c = Math.max(0, Math.min(1, r - d + 0.5));
                    int a = (int) Math.round(c * 255);
                    pixels.put((byte) (a > 0 ? 255 : 0)).put((byte) 0).put((byte) 0).put((byte) a);
                }
            }
            pixels.flip();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (STBIWriteCallback cb = STBIWriteCallback.create((ctx, data, len) -> {
                byte[] chunk = new byte[len];
                MemoryUtil.memByteBuffer(data, len).get(chunk);
                out.write(chunk, 0, len);
            })) {
                if (!STBImageWrite.stbi_write_png_to_func(cb, 0L, size, size, 4, pixels, size * 4)) {
                    throw new IllegalStateException("PNG-Erzeugung fehlgeschlagen");
                }
            }
            return out.toByteArray();
        } finally {
            MemoryUtil.memFree(pixels);
        }
    }

    /** CBDT/CBLC: PNG-Scheibe 20×20 bei ppem 20, Bearing (1, 18). */
    static OpenTypeFontFile cbdtFont() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("FixtureCbdt", 1000, 800, -200);
        int face = b.addGlyph("face", 1000, List.of());
        b.mapCodepoint(CBDT_FACE, face);
        byte[] png = discPng(20);
        Bin cbdt = new Bin();
        cbdt.u16(3).u16(0);
        cbdt.u8(20).u8(20).u8(1).u8(18).u8(20).u32(png.length).raw(png);
        int imageLength = 5 + 4 + png.length;
        Bin cblc = new Bin();
        cblc.u16(3).u16(0).u32(1);
        cblc.u32(56).u32(8 + 8 + 4 + 4 + 4 + 4 * 2).u32(1).u32(0).zeros(24).u16(face).u16(face).u8(20).u8(20)
                .u8(32).u8(1);
        cblc.u16(face).u16(face).u32(8);
        cblc.u16(1).u16(17).u32(4).u32(0).u32(imageLength);
        return withTables(b, Map.of("CBDT", cbdt.toBytes(), "CBLC", cblc.toBytes()));
    }

    /** sbix: PNG-Scheibe 20×20 bei ppem 20, Ursprung (1, 0). */
    static OpenTypeFontFile sbixFont() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("FixtureSbix", 1000, 800, -200);
        int face = b.addGlyph("face", 1000, List.of());
        b.mapCodepoint(SBIX_FACE, face);
        int glyphs = b.glyphCount();
        byte[] png = discPng(20);
        Bin t = new Bin();
        t.u16(1).u16(1).u32(1).u32(12);
        t.u16(20).u16(72);
        int header = 4 + 4 * (glyphs + 1);
        int record = 8 + png.length;
        for (int g = 0; g <= glyphs; g++) {
            t.u32(g <= face ? header : header + record);
        }
        t.u16(1).u16(0).u8('p').u8('n').u8('g').u8(' ').raw(png);
        return withTables(b, Map.of("sbix", t.toBytes()));
    }
}
