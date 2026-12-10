package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Reiner Java-Rasterisierer für TrueType-Umrisse ({@code #2651}): glättet quadratische Konturen und berechnet die
 * exakte Flächenabdeckung je Pixel per vorzeichenbehafteter Akkumulation (Nonzero-Näherung für überlappungsfreie
 * Konturen). Dient zum Zeichnen von {@code COLR}-Schichten und von Maskenglyphen.
 */
public final class OutlineRasterizer {

    private OutlineRasterizer() {
    }

    /**
     * Berechnet die Abdeckung (0..1) eines Umrisses.
     *
     * <p>Pixel {@code (px, py)} liegt bei {@code x = (px - tx) / scale} und {@code y = (ty - py) / scale} in
     * Font-Einheiten; die Bitmap-Y-Achse zeigt also nach unten, {@code ty} ist die Grundlinie in Pixelzeilen.</p>
     *
     * @param outline Umriss in Font-Einheiten
     * @param scale   Pixel je Font-Einheit
     * @param width   Bitmap-Breite
     * @param height  Bitmap-Höhe
     * @param tx      x-Versatz des Ursprungs in Pixeln
     * @param ty      y-Position der Grundlinie in Pixeln (von oben)
     * @return Abdeckung, zeilenweise ({@code width*height} Werte)
     */
    public static float[] coverage(OpenTypeFontFile.GlyphOutline outline, double scale, int width, int height,
                                   double tx, double ty) {
        int stride = width + 2;
        float[] acc = new float[stride * height + 2];
        for (OpenTypeFontFile.Contour contour : outline.contours()) {
            List<double[]> poly = flatten(contour, scale, tx, ty);
            for (int i = 0; i < poly.size(); i++) {
                double[] a = poly.get(i);
                double[] b = poly.get((i + 1) % poly.size());
                line(acc, stride, width, height, a[0], a[1], b[0], b[1]);
            }
        }
        float[] out = new float[width * height];
        for (int y = 0; y < height; y++) {
            float sum = 0f;
            for (int x = 0; x < width; x++) {
                sum += acc[y * stride + x];
                out[y * width + x] = Math.min(1f, Math.abs(sum));
            }
        }
        return out;
    }

    private static List<double[]> flatten(OpenTypeFontFile.Contour c, double scale, double tx, double ty) {
        int n = c.size();
        double[] x = new double[n];
        double[] y = new double[n];
        boolean[] on = c.onCurve();
        for (int i = 0; i < n; i++) {
            x[i] = c.x()[i] * scale + tx;
            y[i] = ty - c.y()[i] * scale;
        }
        int start = -1;
        for (int i = 0; i < n; i++) {
            if (on[i]) {
                start = i;
                break;
            }
        }
        double sx;
        double sy;
        int first;
        if (start >= 0) {
            sx = x[start];
            sy = y[start];
            first = start + 1;
        } else {
            sx = (x[0] + x[n - 1]) / 2;
            sy = (y[0] + y[n - 1]) / 2;
            first = 0;
            start = n - 1;
        }
        List<double[]> poly = new ArrayList<>();
        poly.add(new double[] {sx, sy});
        double cx = sx;
        double cy = sy;
        double ctrlX = 0;
        double ctrlY = 0;
        boolean haveCtrl = false;
        int count = start >= 0 && on[start] ? n - 1 : n;
        for (int k = 0; k < count; k++) {
            int i = (first + k) % n;
            if (on[i]) {
                if (haveCtrl) {
                    quad(poly, cx, cy, ctrlX, ctrlY, x[i], y[i]);
                    haveCtrl = false;
                } else {
                    poly.add(new double[] {x[i], y[i]});
                }
                cx = x[i];
                cy = y[i];
            } else {
                if (haveCtrl) {
                    double mx = (ctrlX + x[i]) / 2;
                    double my = (ctrlY + y[i]) / 2;
                    quad(poly, cx, cy, ctrlX, ctrlY, mx, my);
                    cx = mx;
                    cy = my;
                }
                ctrlX = x[i];
                ctrlY = y[i];
                haveCtrl = true;
            }
        }
        if (haveCtrl) {
            quad(poly, cx, cy, ctrlX, ctrlY, sx, sy);
        }
        return poly;
    }

    private static void quad(List<double[]> poly, double x0, double y0, double cx, double cy, double x1,
                             double y1) {
        double len = Math.hypot(cx - x0, cy - y0) + Math.hypot(x1 - cx, y1 - cy);
        int steps = (int) Math.max(2, Math.min(24, Math.ceil(Math.sqrt(len) * 0.8)));
        for (int s = 1; s <= steps; s++) {
            double t = (double) s / steps;
            double mt = 1 - t;
            double px = mt * mt * x0 + 2 * mt * t * cx + t * t * x1;
            double py = mt * mt * y0 + 2 * mt * t * cy + t * t * y1;
            poly.add(new double[] {px, py});
        }
    }

    private static void line(float[] acc, int stride, int width, int height, double x0, double y0, double x1,
                             double y1) {
        if (y0 == y1) {
            return;
        }
        double dir = 1.0;
        if (y0 > y1) {
            double tx = x0;
            x0 = x1;
            x1 = tx;
            double ty = y0;
            y0 = y1;
            y1 = ty;
            dir = -1.0;
        }
        double dxdy = (x1 - x0) / (y1 - y0);
        double x = x0;
        int yStart = Math.max(0, (int) Math.floor(y0));
        if (y0 < 0) {
            x -= y0 * dxdy;
        }
        int yEnd = Math.min(height, (int) Math.ceil(y1));
        for (int y = yStart; y < yEnd; y++) {
            double dy = Math.min(y + 1.0, y1) - Math.max((double) y, y0);
            double xnext = x + dxdy * dy;
            double d = dy * dir;
            double lo = Math.max(0, Math.min(width, Math.min(x, xnext)));
            double hi = Math.max(0, Math.min(width, Math.max(x, xnext)));
            int row = y * stride;
            double x0floor = Math.floor(lo);
            int x0i = (int) x0floor;
            double x1ceil = Math.ceil(hi);
            int x1i = (int) x1ceil;
            if (x1i <= x0i + 1) {
                double xmf = 0.5 * (lo + hi) - x0floor;
                acc[row + x0i] += (float) (d - d * xmf);
                acc[row + x0i + 1] += (float) (d * xmf);
            } else {
                double s = 1.0 / (hi - lo);
                double x0f = lo - x0floor;
                double a0 = 0.5 * s * (1.0 - x0f) * (1.0 - x0f);
                double x1f = hi - x1ceil + 1.0;
                double am = 0.5 * s * x1f * x1f;
                acc[row + x0i] += (float) (d * a0);
                if (x1i == x0i + 2) {
                    acc[row + x0i + 1] += (float) (d * (1.0 - a0 - am));
                } else {
                    double a1 = s * (1.5 - x0f);
                    acc[row + x0i + 1] += (float) (d * (a1 - a0));
                    for (int xi = x0i + 2; xi < x1i - 1; xi++) {
                        acc[row + xi] += (float) (d * s);
                    }
                    double a2 = a1 + (x1i - x0i - 3) * s;
                    acc[row + x1i - 1] += (float) (d * (1.0 - a2 - am));
                }
                acc[row + x1i] += (float) (d * am);
            }
            x = xnext;
        }
    }
}
