package de.swfdtf.graphics;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Welle P1-29, Ziel {@code #2637}: Variable-Font-Achsen-Interpolation. Eine prozedurale Testschrift erhält echte
 * {@code fvar}-/{@code avar}-/{@code gvar}-Tabellen (Shared-/private Punkte, Shared-/eingebettete Tupel,
 * Intermediate-Region, IUP, Phantompunkte). Geprüft werden die Interpolationswerte und der Cache-Verlauf einer
 * {@code wght}-Animation 300 → 800 über 30 Frames.
 */
class WaveP1W29VariableFontTest {

    private static final int GLYPH_I = 1;
    private static final int GLYPH_L = 2;
    private static VariableFont variable;

    /** Minimaler Big-Endian-Schreiber für die Tabellen der Testschrift. */
    private static final class Bin {
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private final DataOutputStream out = new DataOutputStream(bytes);

        Bin u16(int v) {
            try {
                out.writeShort(v);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return this;
        }

        Bin u32(int v) {
            try {
                out.writeInt(v);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return this;
        }

        Bin u8(int v) {
            bytes.write(v);
            return this;
        }

        Bin raw(byte[] data) {
            bytes.write(data, 0, data.length);
            return this;
        }

        Bin tag(String t) {
            for (int i = 0; i < 4; i++) {
                bytes.write(t.charAt(i));
            }
            return this;
        }

        Bin f2dot14(double v) {
            return u16((int) Math.round(v * 16384) & 0xFFFF);
        }

        int size() {
            return bytes.size();
        }

        byte[] toBytes() {
            return bytes.toByteArray();
        }
    }

    /** Beschreibt ein Tupel einer Glyphe (Test-Encoder). */
    private record Tuple(double[] peak, int sharedIndex, double[] start, double[] end, int[] points,
                         double[] dx, double[] dy) {
    }

    @BeforeAll
    static void buildVariableFont() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("KagayakiVariableTest", 1000, 800, -200);
        int i = b.addGlyph("I", 300, List.of(OpenTypeFontBuilder.rectangle(100, 0, 200, 700)));
        OpenTypeFontFile.Contour l = new OpenTypeFontFile.Contour(new int[] {100, 100, 200, 200, 600, 600},
                new int[] {0, 700, 700, 100, 100, 0}, new boolean[] {true, true, true, true, true, true});
        int lg = b.addGlyph("L", 650, List.of(l));
        b.mapCodepoint('I', i).mapCodepoint('L', lg);
        assertEquals(GLYPH_I, i);
        assertEquals(GLYPH_L, lg);
        OpenTypeFontFile base = OpenTypeFontFile.parse(b.build());
        Map<String, byte[]> tables = new TreeMap<>();
        for (String tag : base.tableTags()) {
            tables.put(tag, base.tableBytes(tag));
        }
        tables.put("fvar", fvar());
        tables.put("avar", avar());
        tables.put("gvar", gvar(base.numGlyphs()));
        variable = VariableFont.of(OpenTypeFontFile.parse(OpenTypeFontBuilder.assemble(tables)));
    }

    private static byte[] fvar() {
        Bin t = new Bin();
        t.u16(1).u16(0).u16(16).u16(2).u16(2).u16(20).u16(0).u16(12);
        t.tag("wght").u32(100 << 16).u32(400 << 16).u32(900 << 16).u16(0).u16(256);
        t.tag("wdth").u32(75 << 16).u32(100 << 16).u32(125 << 16).u16(0).u16(257);
        return t.toBytes();
    }

    private static byte[] avar() {
        Bin t = new Bin();
        t.u16(1).u16(0).u16(0).u16(2);
        t.u16(4);
        t.f2dot14(-1).f2dot14(-1).f2dot14(0).f2dot14(0).f2dot14(0.5).f2dot14(0.8).f2dot14(1).f2dot14(1);
        t.u16(3);
        t.f2dot14(-1).f2dot14(-1).f2dot14(0).f2dot14(0).f2dot14(1).f2dot14(1);
        return t.toBytes();
    }

    private static byte[] gvar(int glyphCount) {
        byte[][] data = new byte[glyphCount][];
        double[] wghtMax = {1, 0};
        double[] wghtMin = {-1, 0};
        // I: Alle Punkte (private Nummern "alle"), embedded Peaks; 4 Konturpunkte + 4 Phantompunkte.
        data[GLYPH_I] = glyphData(false, null, List.of(
                new Tuple(wghtMax, -1, null, null, null, new double[] {-30, -30, 30, 30, 0, 60, 0, 0},
                        new double[8]),
                new Tuple(wghtMin, -1, null, null, null, new double[] {20, 20, -20, -20, 0, -40, 0, 0},
                        new double[8]),
                new Tuple(new double[] {0, 1}, -1, new double[] {0, 0.5}, new double[] {0, 1}, null,
                        new double[] {0, 0, 0, 0, 0, 100, 0, 0}, new double[8])));
        // L: gemeinsame Punktnummern {0,2,4} und gemeinsames Peak-Tupel 0 -> IUP für die Punkte 1, 3, 5.
        data[GLYPH_L] = glyphData(true, new int[] {0, 2, 4}, List.of(
                new Tuple(null, 0, null, null, new int[] {0, 2, 4}, new double[] {-10, 40, 60},
                        new double[3])));
        int offsetsLen = (glyphCount + 1) * 2;
        int sharedOffset = 20 + offsetsLen;
        int arrayOffset = sharedOffset + 4;
        Bin head = new Bin();
        head.u16(1).u16(0).u16(2).u16(1).u32(sharedOffset).u16(glyphCount).u16(0).u32(arrayOffset);
        int running = 0;
        Bin body = new Bin();
        for (int g = 0; g <= glyphCount; g++) {
            head.u16(running / 2);
            if (g < glyphCount && data[g] != null) {
                body.raw(data[g]);
                running += data[g].length;
            }
        }
        head.f2dot14(1).f2dot14(0);
        head.raw(body.toBytes());
        return head.toBytes();
    }

    private static byte[] glyphData(boolean sharedPointNumbers, int[] shared, List<Tuple> tuples) {
        Bin headers = new Bin();
        Bin serialized = new Bin();
        if (sharedPointNumbers) {
            serialized.raw(packPoints(shared));
        }
        for (Tuple t : tuples) {
            Bin tupleData = new Bin();
            boolean privatePoints = !sharedPointNumbers;
            if (privatePoints) {
                tupleData.raw(packPoints(t.points()));
            }
            tupleData.raw(packDeltas(t.dx())).raw(packDeltas(t.dy()));
            int index = t.sharedIndex() >= 0 ? t.sharedIndex() : 0x8000;
            if (t.start() != null) {
                index |= 0x4000;
            }
            if (privatePoints) {
                index |= 0x2000;
            }
            headers.u16(tupleData.size()).u16(index);
            if (t.sharedIndex() < 0) {
                for (double p : t.peak()) {
                    headers.f2dot14(p);
                }
            }
            if (t.start() != null) {
                for (double p : t.start()) {
                    headers.f2dot14(p);
                }
                for (double p : t.end()) {
                    headers.f2dot14(p);
                }
            }
            serialized.raw(tupleData.toBytes());
        }
        Bin out = new Bin();
        out.u16((sharedPointNumbers ? 0x8000 : 0) | tuples.size()).u16(4 + headers.size());
        out.raw(headers.toBytes()).raw(serialized.toBytes());
        if (out.size() % 2 != 0) {
            out.u8(0);
        }
        return out.toBytes();
    }

    private static byte[] packPoints(int[] points) {
        Bin out = new Bin();
        if (points == null) {
            return out.u8(0).toBytes();
        }
        out.u8(points.length);
        int prev = 0;
        for (int p : points) {
            int step = p - prev;
            prev = p;
            if (step > 255) {
                out.u8(0x80).u16(step);
            } else {
                out.u8(0).u8(step);
            }
        }
        return out.toBytes();
    }

    private static byte[] packDeltas(double[] deltas) {
        Bin out = new Bin();
        for (double d : deltas) {
            int v = (int) d;
            if (v == 0) {
                out.u8(0x80);
            } else if (v >= -128 && v <= 127) {
                out.u8(0).u8(v & 0xFF);
            } else {
                out.u8(0x40).u16(v & 0xFFFF);
            }
        }
        return out.toBytes();
    }

    private static int[] xs(OpenTypeFontFile.GlyphOutline outline) {
        return outline.contours().get(0).x();
    }

    @Test
    void axesAndAvarNormalization() {
        assertEquals(2, variable.axes().size());
        assertEquals("wght", variable.axes().get(0).tag());
        assertEquals(400f, variable.axes().get(0).defaultValue());
        assertArrayEquals(new float[] {0f, 0f}, variable.normalize(VariationAxisSettings.EMPTY), 1e-6f);
        assertEquals(-1f, variable.normalize(VariationAxisSettings.of("wght", 100))[0], 1e-6f);
        assertEquals(1f, variable.normalize(VariationAxisSettings.of("wght", 5000))[0], 1e-6f);
        assertEquals(0.8f, variable.normalize(VariationAxisSettings.of("wght", 650))[0], 1e-3f);
        assertEquals(0.5f, variable.normalize(VariationAxisSettings.of("wdth", 112.5f))[1], 1e-6f);
    }

    @Test
    void defaultInstanceEqualsBaseGlyphAndExtremesWidenAndThinTheStem() {
        VariableFont.GlyphInstance dflt = variable.instance(GLYPH_I, VariationAxisSettings.EMPTY);
        assertArrayEquals(new int[] {100, 100, 200, 200}, xs(dflt.outline()));
        assertEquals(300.0, dflt.advance(), 1e-9);

        VariableFont.GlyphInstance bold = variable.instance(GLYPH_I, VariationAxisSettings.parse("wght:900"));
        assertArrayEquals(new int[] {70, 70, 230, 230}, xs(bold.outline()));
        assertEquals(360.0, bold.advance(), 1e-9);

        VariableFont.GlyphInstance light = variable.instance(GLYPH_I, VariationAxisSettings.parse("wght:100"));
        assertArrayEquals(new int[] {120, 120, 180, 180}, xs(light.outline()));
        assertEquals(260.0, light.advance(), 1e-9);

        VariableFont.GlyphInstance mid = variable.instance(GLYPH_I, VariationAxisSettings.parse("wght:650"));
        assertArrayEquals(new int[] {76, 76, 224, 224}, xs(mid.outline()), "avar: 0.5 -> 0.8");
        assertEquals(348.0, mid.advance(), 0.01);
    }

    @Test
    void intermediateRegionScalesLinearlyAndOtherAxesCombine() {
        assertEquals(300.0, variable.advance(GLYPH_I, VariationAxisSettings.parse("wdth:90")), 1e-9);
        assertEquals(300.0, variable.advance(GLYPH_I, VariationAxisSettings.parse("wdth:112.5")), 1e-9);
        assertEquals(350.0, variable.advance(GLYPH_I, VariationAxisSettings.parse("wdth:118.75")), 1e-6);
        assertEquals(400.0, variable.advance(GLYPH_I, VariationAxisSettings.parse("wdth:125")), 1e-9);
        assertEquals(460.0, variable.advance(GLYPH_I, VariationAxisSettings.parse("wght:900,wdth:125")), 1e-9);
    }

    @Test
    void sharedPointsAndSharedTupleInterpolateUntouchedPointsWithIup() {
        assertArrayEquals(new int[] {100, 100, 200, 200, 600, 600},
                xs(variable.instance(GLYPH_L, VariationAxisSettings.EMPTY).outline()));
        OpenTypeFontFile.GlyphOutline max = variable.instance(GLYPH_L, VariationAxisSettings.parse("wght:900"))
                .outline();
        assertArrayEquals(new int[] {90, 90, 240, 240, 660, 660}, xs(max));
        assertArrayEquals(new int[] {0, 700, 700, 100, 100, 0}, max.contours().get(0).y());
        assertEquals(90, max.xMin());
        assertEquals(660, max.xMax());
        OpenTypeFontFile.GlyphOutline mid = variable.instance(GLYPH_L, VariationAxisSettings.parse("wght:650"))
                .outline();
        assertEquals(648, xs(mid)[4], "600 + 0,8 * 60");
    }

    @Test
    void wghtAnimationOver30FramesIsSmoothAndNeverThrashesTheCache() {
        VariableGlyphCache cache = new VariableGlyphCache(variable, 1f, 256);
        int[] glyphs = {GLYPH_I, GLYPH_L};
        int frames = 30;
        double previous = Double.NaN;
        double maxStep = 0;
        for (int f = 0; f < frames; f++) {
            VariationAxisSettings axes = VariationAxisSettings.of("wght", 300f + 500f * f / (frames - 1));
            long missesBefore = cache.misses();
            double advance = 0;
            for (int g : glyphs) {
                advance += cache.get(g, axes).advance();
            }
            assertTrue(cache.misses() - missesBefore <= glyphs.length, "höchstens eine neue Instanz je Glyphe");
            if (!Double.isNaN(previous)) {
                assertTrue(advance >= previous, "monoton: Frame " + f);
                maxStep = Math.max(maxStep, advance - previous);
            }
            previous = advance;
        }
        assertEquals(0, cache.evictions(), "kein Cache-Thrashing");
        assertEquals((long) frames * glyphs.length, cache.misses());
        assertTrue(maxStep < 8.0, "flüssig: größter Frame-Sprung " + maxStep);

        long missesAfterForward = cache.misses();
        List<Double> replay = new ArrayList<>();
        for (int f = frames - 1; f >= 0; f--) {
            VariationAxisSettings axes = VariationAxisSettings.of("wght", 300f + 500f * f / (frames - 1));
            replay.add(cache.get(GLYPH_I, axes).advance());
        }
        assertEquals(missesAfterForward, cache.misses(), "Rückwärtslauf trifft nur den Cache");
        assertEquals(0, cache.evictions());
    }
}
