package de.swfdtf.gpu;

import de.swfdtf.graphics.MsdfFontAtlas;
import de.swfdtf.graphics.MsdfFontRenderer;
import de.swfdtf.graphics.MsdfGlyphGenerator;
import de.swfdtf.graphics.OpenTypeFontBuilder;
import de.swfdtf.graphics.OpenTypeFontFile;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1847} auf echter GPU: {@link MsdfFontRenderer} rendert Schriftvergrößerungen von {@code 0,4x} bis
 * {@code 6,0x} mit einem Kantensaum von {@code < 1 px}.
 *
 * <p>Messverfahren: Die exakte Vektorkontur wird abgetastet (Abstand {@code 0,5 px}); entlang der Kantennormale
 * wird in der gerenderten Abdeckung der {@code 50-%}-Durchgang gesucht. Der Saum ist der Abstand dieses
 * Durchgangs von der exakten Kante in Ausgabepixeln (Eckenumgebung von {@value #CORNER_EXCLUSION_PX} px bleibt
 * ausgenommen, weil MSDF dort bewusst die scharfe Ecke statt der gerundeten Distanz rekonstruiert). Zusätzlich:
 * Kontur, Glühen und Schatten wachsen em-proportional mit der Vergrößerung.</p>
 */
class MsdfFontRendererGpuTest {

    private static final double[] SCALES = {0.4, 0.5, 0.75, 1.0, 1.5, 2.0, 3.0, 4.0, 5.0, 6.0};
    private static final int ATLAS_EM_PX = 48;
    private static final double PX_RANGE = 8.0;
    private static final double CORNER_EXCLUSION_PX = 2.5;
    private static final int UNITS_PER_EM = 1000;
    private static OpenTypeFontFile font;

    @BeforeAll
    static void buildFont() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("KagayakiMsdfFontGpuTest", UNITS_PER_EM, 800, -200);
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
        b.mapCodepoint('A', a).mapCodepoint('O', o).mapCodepoint('L', l).mapCodepoint('*', s);
        font = OpenTypeFontFile.parse(b.build());
    }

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
        int n = c.x().length;
        int[] rx = new int[n];
        int[] ry = new int[n];
        boolean[] ro = new boolean[n];
        for (int i = 0; i < n; i++) {
            rx[i] = c.x()[n - 1 - i];
            ry[i] = c.y()[n - 1 - i];
            ro[i] = c.onCurve()[n - 1 - i];
        }
        return new OpenTypeFontFile.Contour(rx, ry, ro);
    }

    private static MsdfFontAtlas atlas() {
        return MsdfFontAtlas.build(font, "AOL*".codePoints().toArray(), ATLAS_EM_PX, PX_RANGE);
    }

    private static final class Target implements AutoCloseable {
        final int width;
        final int height;
        final int fbo;
        final int tex;

        Target(int width, int height) {
            this.width = width;
            this.height = height;
            tex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, width, height, 0, GL11.GL_RGBA,
                    GL11.GL_FLOAT, (ByteBuffer) null);
            fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            GL11.glViewport(0, 0, width, height);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glClearColor(0, 0, 0, 0);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        }

        /** Liest die Alpha-Abdeckung (Zeile 0 unten). */
        float[] alpha() {
            FloatBuffer px = MemoryUtil.memAllocFloat(width * height * 4);
            try {
                GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_FLOAT, px);
                float[] a = new float[width * height];
                for (int i = 0; i < a.length; i++) {
                    a[i] = px.get(i * 4 + 3);
                }
                return a;
            } finally {
                MemoryUtil.memFree(px);
            }
        }

        @Override
        public void close() {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(tex);
        }
    }

    /** Bilineares Sampling der Pixelmitten-Abdeckung an Ausgabekoordinate (x, y) mit y nach oben. */
    private static double sample(float[] cov, int w, int h, double x, double y) {
        double u = x - 0.5;
        double v = y - 0.5;
        int i0 = (int) Math.floor(u);
        int j0 = (int) Math.floor(v);
        double fu = u - i0;
        double fv = v - j0;
        double sum = 0;
        for (int dj = 0; dj <= 1; dj++) {
            for (int di = 0; di <= 1; di++) {
                int i = Math.clamp(i0 + di, 0, w - 1);
                int j = Math.clamp(j0 + dj, 0, h - 1);
                sum += cov[j * w + i] * (di == 0 ? 1 - fu : fu) * (dj == 0 ? 1 - fv : fv);
            }
        }
        return sum;
    }

    /** Flacht eine Kontur zu einem geschlossenen Polygon ab (Font-Einheiten). */
    private static List<double[]> flatten(OpenTypeFontFile.Contour c) {
        int n = c.x().length;
        List<double[]> pts = new ArrayList<>();
        int start = -1;
        for (int i = 0; i < n; i++) {
            if (c.onCurve()[i]) {
                start = i;
                break;
            }
        }
        double[] first;
        if (start < 0) {
            first = new double[] {(c.x()[0] + c.x()[n - 1]) / 2.0, (c.y()[0] + c.y()[n - 1]) / 2.0};
            start = n - 1;
        } else {
            first = new double[] {c.x()[start], c.y()[start]};
        }
        double[] cur = first;
        pts.add(first);
        double[] ctrl = null;
        for (int k = 1; k <= n; k++) {
            int i = (start + k) % n;
            double[] p = {c.x()[i], c.y()[i]};
            boolean on = c.onCurve()[i];
            if (k == n && start == n - 1 && !c.onCurve()[start]) {
                on = true;
                p = first;
            }
            if (on) {
                if (ctrl == null) {
                    pts.add(p);
                } else {
                    addQuad(pts, cur, ctrl, p);
                    ctrl = null;
                }
                cur = p;
            } else {
                if (ctrl != null) {
                    double[] mid = {(ctrl[0] + p[0]) / 2, (ctrl[1] + p[1]) / 2};
                    addQuad(pts, cur, ctrl, mid);
                    cur = mid;
                }
                ctrl = p;
            }
        }
        if (ctrl != null) {
            addQuad(pts, cur, ctrl, first);
        }
        return pts;
    }

    private static void addQuad(List<double[]> pts, double[] p0, double[] p1, double[] p2) {
        for (int s = 1; s <= 24; s++) {
            double t = s / 24.0;
            double u = 1 - t;
            pts.add(new double[] {u * u * p0[0] + 2 * u * t * p1[0] + t * t * p2[0],
                u * u * p0[1] + 2 * u * t * p1[1] + t * t * p2[1]});
        }
    }

    /** Ergebnis der Saum-Messung: {Anzahl, max |Abweichung|, RMS}. */
    private static double[] measureFringe(OpenTypeFontFile.GlyphOutline outline, float[] cov, int w, int h,
                                          double penX, double penY, double emPx) {
        double pxPerUnit = emPx / UNITS_PER_EM;
        int count = 0;
        double max = 0;
        double sumSq = 0;
        for (OpenTypeFontFile.Contour contour : outline.contours()) {
            List<double[]> poly = flatten(contour);
            int m = poly.size() - 1;
            boolean[] corner = new boolean[m + 1];
            for (int i = 0; i < m; i++) {
                double[] prev = poly.get((i + m - 1) % m);
                double[] cur = poly.get(i);
                double[] next = poly.get((i + 1) % m);
                double a1 = Math.atan2(cur[1] - prev[1], cur[0] - prev[0]);
                double a2 = Math.atan2(next[1] - cur[1], next[0] - cur[0]);
                double turn = Math.abs(Math.atan2(Math.sin(a2 - a1), Math.cos(a2 - a1)));
                corner[i] = turn > Math.toRadians(20);
            }
            List<double[]> cornersPx = new ArrayList<>();
            for (int i = 0; i < m; i++) {
                if (corner[i]) {
                    double[] p = poly.get(i);
                    cornersPx.add(new double[] {penX + p[0] * pxPerUnit, penY + p[1] * pxPerUnit});
                }
            }
            for (int i = 0; i < m; i++) {
                double[] a = poly.get(i);
                double[] b = poly.get((i + 1) % m);
                double len = Math.hypot(b[0] - a[0], b[1] - a[1]) * pxPerUnit;
                if (len < 1e-6) {
                    continue;
                }
                double nx = (b[1] - a[1]) / Math.hypot(b[0] - a[0], b[1] - a[1]);
                double ny = -(b[0] - a[0]) / Math.hypot(b[0] - a[0], b[1] - a[1]);
                double midX = (a[0] + b[0]) / 2;
                double midY = (a[1] + b[1]) / 2;
                double probe = 12.0;
                if (MsdfGlyphGenerator.referenceSignedDistance(outline, midX + nx * probe, midY + ny * probe) > 0) {
                    nx = -nx;
                    ny = -ny;
                }
                int steps = Math.max(1, (int) Math.ceil(len / 0.5));
                for (int s = 0; s < steps; s++) {
                    double t = (s + 0.5) / steps;
                    double px = penX + (a[0] + (b[0] - a[0]) * t) * pxPerUnit;
                    double py = penY + (a[1] + (b[1] - a[1]) * t) * pxPerUnit;
                    if (nearCorner(cornersPx, px, py)) {
                        continue;
                    }
                    double crossing = findCrossing(cov, w, h, px, py, nx, ny);
                    if (Double.isNaN(crossing)) {
                        continue;
                    }
                    count++;
                    max = Math.max(max, Math.abs(crossing));
                    sumSq += crossing * crossing;
                }
            }
        }
        return new double[] {count, max, count == 0 ? 0 : Math.sqrt(sumSq / count)};
    }

    private static boolean nearCorner(List<double[]> corners, double x, double y) {
        for (double[] c : corners) {
            if (Math.hypot(c[0] - x, c[1] - y) < CORNER_EXCLUSION_PX) {
                return true;
            }
        }
        return false;
    }

    /** Sucht entlang der Außennormale den 50-%-Durchgang; NaN, wenn innen/außen nicht eindeutig. */
    private static double findCrossing(float[] cov, int w, int h, double x, double y, double nx, double ny) {
        double range = 1.5;
        double step = 0.02;
        double previousT = -range;
        double previous = sample(cov, w, h, x + nx * previousT, y + ny * previousT);
        if (previous < 0.5) {
            return Double.NaN;
        }
        for (double t = -range + step; t <= range + 1e-9; t += step) {
            double c = sample(cov, w, h, x + nx * t, y + ny * t);
            if (c <= 0.5) {
                double f = (previous - 0.5) / Math.max(1e-9, previous - c);
                return previousT + f * (t - previousT);
            }
            previousT = t;
            previous = c;
        }
        return Double.NaN;
    }

    @Test
    void edgeFringeStaysBelowOnePixelFromPointFourToSixTimesMagnification() {
        MsdfFontAtlas atlas = atlas();
        double worst = 0;
        try (GlTestContext gl = GlTestContext.create(64, 64);
             MsdfFontRenderer renderer = new MsdfFontRenderer(atlas, 16)) {
            for (double scale : SCALES) {
                double emPx = ATLAS_EM_PX * scale;
                int w = (int) Math.ceil(emPx * 1.2) + 32;
                int h = (int) Math.ceil(emPx * 1.2) + 32;
                for (String glyph : new String[] {"A", "O", "L", "*"}) {
                    double penX = 9.37;
                    double penY = 11.61 + emPx * 0.2;
                    try (Target target = new Target(w, h)) {
                        int drawn = renderer.draw(glyph, (float) penX, (float) penY, (float) scale,
                                MsdfFontRenderer.Style.fill(1, 1, 1, 1), w, h);
                        assertEquals(1, drawn);
                        gl.assertNoGlError();
                        float[] cov = target.alpha();
                        OpenTypeFontFile.GlyphOutline outline = font.outline(font.glyphForCodepoint(glyph.charAt(0)));
                        double[] r = measureFringe(outline, cov, w, h, penX, penY, emPx);
                        System.out.printf("[#1847 GPU] %s %.2fx (%.1f px/em) %s: %d Kantenpunkte, max. Saum %.3f px, "
                                + "RMS %.3f px%n", gl.renderer(), scale, emPx, glyph, (int) r[0], r[1], r[2]);
                        assertTrue(r[0] >= 5, "zu wenige Messpunkte für " + glyph + " bei " + scale);
                        assertTrue(r[1] < 1.0, "Kantensaum " + r[1] + " px für " + glyph + " bei " + scale + "x");
                        worst = Math.max(worst, r[1]);
                    }
                }
            }
        }
        System.out.printf("[#1847 GPU] größter Kantensaum über 0,4x–6,0x: %.3f px%n", worst);
    }

    @Test
    void animatedScaleSweepKeepsStraightEdgesSharpAndSubpixelAccurate() {
        MsdfFontAtlas atlas = atlas();
        double worst = 0;
        try (GlTestContext gl = GlTestContext.create(64, 64);
             MsdfFontRenderer renderer = new MsdfFontRenderer(atlas, 4)) {
            for (int step = 0; step <= 40; step++) {
                double scale = 0.4 * Math.pow(6.0 / 0.4, step / 40.0);
                double emPx = ATLAS_EM_PX * scale;
                int w = (int) Math.ceil(emPx) + 40;
                int h = (int) Math.ceil(emPx) + 40;
                double penX = 7.0 + 0.173 * step;
                double penY = 9.0 + emPx * 0.2 + 0.311 * step;
                try (Target target = new Target(w, h)) {
                    renderer.draw("L", (float) penX, (float) penY, (float) scale,
                            MsdfFontRenderer.Style.fill(1, 1, 1, 1), w, h);
                    gl.assertNoGlError();
                    float[] cov = target.alpha();
                    // Linke Stammkante x = 60 Einheiten, Messzeile bei y = 400 Einheiten
                    double expected = penX + 60.0 / UNITS_PER_EM * emPx;
                    double measured = edgeCrossing(cov, w, h, penY + 400.0 / UNITS_PER_EM * emPx, expected, true);
                    double error = Math.abs(measured - expected);
                    worst = Math.max(worst, error);
                    assertTrue(error < 1.0, "Stammkante bei " + scale + "x um " + error + " px verschoben");
                }
            }
        }
        System.out.printf("[#1847 GPU] Animationssweep 0,4x–6,0x (41 Schritte): größte Kantenabweichung %.3f px%n",
                worst);
    }

    /** x des 50-%-Durchgangs auf Zeile y nahe {@code near}; {@code rising}: Abdeckung steigt nach rechts. */
    private static double edgeCrossing(float[] cov, int w, int h, double y, double near, boolean rising) {
        double previousX = near - 3.0;
        double previous = sample(cov, w, h, previousX, y);
        for (double x = near - 3.0 + 0.02; x <= near + 3.0; x += 0.02) {
            double c = sample(cov, w, h, x, y);
            boolean crossed = rising ? previous < 0.5 && c >= 0.5 : previous >= 0.5 && c < 0.5;
            if (crossed) {
                double f = (0.5 - previous) / (c - previous);
                return previousX + f * (x - previousX);
            }
            previousX = x;
            previous = c;
        }
        return Double.NaN;
    }

    @Test
    void outlineGlowAndShadowScaleProportionallyWithMagnification() {
        MsdfFontAtlas atlas = atlas();
        float[] none = {0, 0, 0, 0};
        float[] white = {1, 1, 1, 1};
        float outlineEm = 0.04f;
        float glowEm = 0.05f;
        float shadowEm = 0.03f;
        try (GlTestContext gl = GlTestContext.create(64, 64);
             MsdfFontRenderer renderer = new MsdfFontRenderer(atlas, 4)) {
            // Effekte unter ~2 px liegen unterhalb der Pixelauflösung und sind nicht sinnvoll messbar
            for (double scale : new double[] {1.0, 2.0, 4.0, 6.0}) {
                double emPx = ATLAS_EM_PX * scale;
                int w = (int) Math.ceil(emPx) + 40;
                int h = (int) Math.ceil(emPx) + 40;
                double penX = 20.0 + 0.37;
                double penY = 9.0 + emPx * 0.2 + 0.11;
                double scanY = penY + 400.0 / UNITS_PER_EM * emPx;
                double leftEdge = penX + 60.0 / UNITS_PER_EM * emPx;
                double rightEdge = penX + 200.0 / UNITS_PER_EM * emPx;

                // Kontur: Füllung und Kontur weiß, Kontur nach außen um outlineEm * emPx verbreitert
                try (Target t = new Target(w, h)) {
                    renderer.draw("L", (float) penX, (float) penY, (float) scale, new MsdfFontRenderer.Style(white,
                            white, outlineEm, none, 0, 0, 0, none, 0), w, h);
                    double measured = edgeCrossing(t.alpha(), w, h, scanY, leftEdge - outlineEm * emPx, true);
                    double expected = leftEdge - outlineEm * emPx;
                    System.out.printf("[#1847 GPU] %.1fx Kontur: erwartet %.3f, gemessen %.3f px%n", scale, expected,
                            measured);
                    assertTrue(Math.abs(measured - expected) < 1.0, "Kontur bei " + scale + "x");
                }
                // Schatten: nur der Schatten sichtbar (Füllung transparent), rechte Kante um shadowEm verschoben
                try (Target t = new Target(w, h)) {
                    renderer.draw("L", (float) penX, (float) penY, (float) scale, new MsdfFontRenderer.Style(none,
                            none, 0, white, shadowEm, 0, 0.002f, none, 0), w, h);
                    double expected = rightEdge + shadowEm * emPx;
                    double measured = edgeCrossing(t.alpha(), w, h, scanY, expected, false);
                    System.out.printf("[#1847 GPU] %.1fx Schatten: erwartet %.3f, gemessen %.3f px%n", scale, expected,
                            measured);
                    assertTrue(Math.abs(measured - expected) < 1.0, "Schatten bei " + scale + "x");
                }
                // Leuchten: Füllung transparent, Leuchtalpha fällt quadratisch auf 0 bei glowEm * emPx
                try (Target t = new Target(w, h)) {
                    renderer.draw("L", (float) penX, (float) penY, (float) scale, new MsdfFontRenderer.Style(none,
                            none, 0, none, 0, 0, 0, white, glowEm), w, h);
                    float[] cov = t.alpha();
                    double glowPx = glowEm * emPx;
                    double halfPoint = sample(cov, w, h, leftEdge - glowPx / 2, scanY);
                    double beyond = sample(cov, w, h, leftEdge - glowPx - 1.0, scanY);
                    System.out.printf("[#1847 GPU] %.1fx Leuchten: Alpha bei halber Reichweite %.3f (erw. 0,25), "
                            + "jenseits %.4f%n", scale, halfPoint, beyond);
                    assertTrue(beyond < 0.02, "Leuchthof endet bei " + scale + "x nach " + glowPx + " px");
                    // Das quadratische Profil verschiebt sich höchstens um 1 px: Alpha(x) liegt zwischen den
                    // Profilen für ±1 px Reichweite.
                    double lo = Math.pow(Math.max(0, 1 - (glowPx / 2 + 1) / glowPx), 2);
                    double hi = Math.pow(Math.min(1, 1 - (glowPx / 2 - 1) / glowPx), 2);
                    assertTrue(halfPoint >= Math.min(lo, hi) - 0.02 && halfPoint <= Math.max(lo, hi) + 0.02
                            || glowPx < 2.0, "Leuchtprofil bei " + scale + "x: " + halfPoint);
                }
            }
            gl.assertNoGlError();
        }
    }
}
