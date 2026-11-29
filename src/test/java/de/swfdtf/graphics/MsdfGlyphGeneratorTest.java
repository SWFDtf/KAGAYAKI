package de.swfdtf.graphics;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 10, Ziel {@code #2625}: MSDF/MTSDF-Pipeline. Prüft den Kantenfehler bei 8-facher Vergrößerung gegen die
 * exakte Vektor-Referenz auf einer {@code RGBA16F}-Quantisierung des Feldes für prozedurale Glyphen mit spitzen Ecken,
 * Löchern und Kurven: RMS der Kantenverschiebung &lt; 1,2 % der Em-Größe (Akzeptanzlesart) und zusätzlich
 * Sub-Pixel-Genauigkeit (&lt; 0,25 Ausgabepixel RMS) bzw. für eckige Glyphen auch Abdeckungs-RMS &lt; 1,2 %.
 */
class MsdfGlyphGeneratorTest {

    private static final double EM_PIXELS = 32.0;
    private static final double PX_RANGE = 4.0;
    private static final int MAGNIFICATION = 8;
    private static final double MAX_EDGE_RMS = 0.012;
    private static final double MAX_EDGE_RMS_PX = 0.25;
    private static final int UNITS_PER_EM = 1000;
    private static final Map<String, OpenTypeFontFile.GlyphOutline> OUTLINES = new LinkedHashMap<>();
    private static double scale;

    @BeforeAll
    static void buildGlyphs() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("KagayakiMsdfTest", 1000, 800, -200);
        int a = b.addGlyph("A", 700, List.of(
                polygon(0, 0, 140, 0, 220, 200, 480, 200, 560, 0, 700, 0, 420, 760, 280, 760),
                reversed(polygon(260, 320, 440, 320, 350, 590))));
        int o = b.addGlyph("O", 700, List.of(OpenTypeFontBuilder.ellipse(350, 360, 320, 370),
                reversed(OpenTypeFontBuilder.ellipse(350, 360, 190, 250))));
        int l = b.addGlyph("L", 560, List.of(polygon(60, 0, 520, 0, 520, 130, 200, 130, 200, 740, 60, 740)));
        int[] star = new int[20];
        for (int i = 0; i < 10; i++) {
            double r = i % 2 == 0 ? 380 : 150;
            double angle = Math.PI / 2 + i * Math.PI / 5;
            star[2 * i] = (int) Math.round(400 + r * Math.cos(angle));
            star[2 * i + 1] = (int) Math.round(380 + r * Math.sin(angle));
        }
        int s = b.addGlyph("star", 800, List.of(polygon(star)));
        OpenTypeFontFile font = OpenTypeFontFile.parse(b.build());
        OUTLINES.put("A", font.outline(a));
        OUTLINES.put("O", font.outline(o));
        OUTLINES.put("L", font.outline(l));
        OUTLINES.put("star", font.outline(s));
        assertEquals(UNITS_PER_EM, font.unitsPerEm());
        scale = EM_PIXELS / font.unitsPerEm();
    }

    /** Erzeugt eine Außenkontur im Uhrzeigersinn aus Punktpaaren, die gegen den Uhrzeigersinn angegeben sind. */
    private static OpenTypeFontFile.Contour polygon(int... xy) {
        int n = xy.length / 2;
        int[] xs = new int[n];
        int[] ys = new int[n];
        boolean[] on = new boolean[n];
        for (int i = 0; i < n; i++) {
            xs[n - 1 - i] = xy[2 * i];
            ys[n - 1 - i] = xy[2 * i + 1];
            on[i] = true;
        }
        return new OpenTypeFontFile.Contour(xs, ys, on);
    }

    private static OpenTypeFontFile.Contour reversed(OpenTypeFontFile.Contour c) {
        int[] x = c.x();
        int[] y = c.y();
        boolean[] on = c.onCurve();
        int n = x.length;
        int[] rx = new int[n];
        int[] ry = new int[n];
        boolean[] ro = new boolean[n];
        for (int i = 0; i < n; i++) {
            rx[i] = x[n - 1 - i];
            ry[i] = y[n - 1 - i];
            ro[i] = on[n - 1 - i];
        }
        return new OpenTypeFontFile.Contour(rx, ry, ro);
    }

    @Test
    void fieldSignsMatchVectorReferenceInsideAndOutside() {
        OpenTypeFontFile.GlyphOutline outline = OUTLINES.get("O");
        assertTrue(MsdfGlyphGenerator.referenceSignedDistance(outline, 350, 650) > 0, "Ring ist innen");
        assertTrue(MsdfGlyphGenerator.referenceSignedDistance(outline, 350, 360) < 0, "Loch ist außen");
        MsdfGlyphGenerator.MsdfBitmap bitmap = MsdfGlyphGenerator.generate(outline, scale, PX_RANGE);
        double cx = (350 + bitmap.translateX()) * scale;
        assertTrue(bitmap.medianDistance(cx, (650 + bitmap.translateY()) * scale) > 0);
        assertTrue(bitmap.medianDistance(cx, (360 + bitmap.translateY()) * scale) < 0);
        assertEquals(bitmap.width() * bitmap.height() * 4, bitmap.toRgba8TopDown().length);
    }

    @Test
    void edgeRmsErrorAtEightfoldMagnificationStaysBelowThreshold() {
        for (Map.Entry<String, OpenTypeFontFile.GlyphOutline> e : OUTLINES.entrySet()) {
            MsdfGlyphGenerator.MsdfBitmap bitmap = MsdfGlyphGenerator.generate(e.getValue(), scale, PX_RANGE)
                    .quantizedToHalfFloat();
            MsdfGlyphGenerator.EdgeErrorReport report =
                    MsdfGlyphGenerator.measureEdgeError(e.getValue(), bitmap, MAGNIFICATION, UNITS_PER_EM);
            String info = e.getKey() + ": " + report;
            assertTrue(report.edgePixels() > 500, info);
            assertTrue(report.rmsEdgeErrorEm() < MAX_EDGE_RMS, info);
            assertTrue(report.rmsEdgeErrorPx() < MAX_EDGE_RMS_PX, info);
            System.out.println("[#2625] " + info);
        }
    }

    @Test
    void multiChannelBeatsSingleChannelSdfAtSharpCorners() {
        OpenTypeFontFile.GlyphOutline star = OUTLINES.get("star");
        MsdfGlyphGenerator.MsdfBitmap msdf = MsdfGlyphGenerator.generate(star, scale, PX_RANGE).quantizedToHalfFloat();
        float[] channels = msdf.channels();
        for (int i = 0; i < channels.length; i += 4) {
            channels[i] = channels[i + 3];
            channels[i + 1] = channels[i + 3];
            channels[i + 2] = channels[i + 3];
        }
        MsdfGlyphGenerator.MsdfBitmap sdfOnly = new MsdfGlyphGenerator.MsdfBitmap(msdf.width(), msdf.height(),
                channels, msdf.scale(), msdf.translateX(), msdf.translateY(), msdf.pxRange());
        double msdfError = MsdfGlyphGenerator.measureEdgeError(star, msdf, MAGNIFICATION, UNITS_PER_EM)
                .rmsCoverageError();
        double sdfError = MsdfGlyphGenerator.measureEdgeError(star, sdfOnly, MAGNIFICATION, UNITS_PER_EM)
                .rmsCoverageError();
        assertTrue(msdfError < sdfError, "MSDF " + msdfError + " vs. SDF " + sdfError);
    }

    @Test
    void shaderSourceProvidesMedianOutlineAndShadow() {
        String glsl = MsdfGlyphGenerator.FRAGMENT_SHADER_GLSL;
        assertTrue(glsl.startsWith("#version 330 core"));
        assertTrue(glsl.contains("median(s.r, s.g, s.b)"));
        assertTrue(glsl.contains("u_outlineWidth") && glsl.contains("u_shadowOffset"));
        assertEquals(0.5f, MsdfGlyphGenerator.median(0.1f, 0.5f, 0.9f));
    }
}
