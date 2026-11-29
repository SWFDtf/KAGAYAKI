package de.swfdtf.math;

import java.util.Arrays;

/**
 * Jump-Flooding-Generator für vorzeichenbehaftete 2D-Distanzfelder ({@code #1427}).
 *
 * <p>Eingabe ist eine Belegungsmaske (Licht-Occluder, Kollisions-Sprites): Wert {@code != 0} bedeutet „innen“.
 * Für jedes Pixel wird der Abstand (in Pixeln, zwischen Pixelmittelpunkten) zum nächsten Pixel der jeweils
 * anderen Klasse bestimmt; außen positiv, innen negativ. Der Algorithmus folgt exakt dem GPU-Verfahren
 * (Rong &amp; Tan): {@code ceil(log2(max(w, h)))} Ping-Pong-Durchläufe mit halbierter Sprungweite, umrahmt von
 * einem Vorpass mit Sprungweite 1 und zwei Korrekturpasses (2, 1) — Variante „1+JFA+2“, also {@code O(log N)}
 * Passes.
 * Beide Saatklassen (innen/außen) werden im selben Durchlauf propagiert, genau wie in
 * {@link #JFA_STEP_COMPUTE_GLSL}, dessen Logik diese CPU-Implementierung Zeile für Zeile entspricht.</p>
 *
 * <p>Instanzen halten ihre Arbeitspuffer und sind nach der Konstruktion allokationsfrei wiederverwendbar;
 * sie sind nicht threadsicher.</p>
 */
public final class JumpFloodSDF2D {

    /**
     * GLSL-4.30-Compute-Shader eines JFA-Schritts (Ping-Pong zwischen zwei {@code rg32i}-Bildern; je Pixel
     * die nächste Innen- und Außen-Saat als lineare Indizes, {@code -1} = keine).
     */
    public static final String JFA_STEP_COMPUTE_GLSL = """
            #version 430 core
            layout(local_size_x = 8, local_size_y = 8) in;
            layout(rg32i, binding = 0) uniform readonly iimage2D uSeedsIn;
            layout(rg32i, binding = 1) uniform writeonly iimage2D uSeedsOut;
            uniform int uStep;
            uniform ivec2 uSize;

            float dist2(int seed, ivec2 p) {
                ivec2 s = ivec2(seed % uSize.x, seed / uSize.x);
                vec2 d = vec2(s - p);
                return dot(d, d);
            }

            void main() {
                ivec2 p = ivec2(gl_GlobalInvocationID.xy);
                if (p.x >= uSize.x || p.y >= uSize.y) {
                    return;
                }
                ivec2 best = ivec2(-1, -1);
                vec2 bestD = vec2(3.0e38, 3.0e38);
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        ivec2 q = p + ivec2(dx, dy) * uStep;
                        if (q.x < 0 || q.y < 0 || q.x >= uSize.x || q.y >= uSize.y) {
                            continue;
                        }
                        ivec2 cand = imageLoad(uSeedsIn, q).xy;
                        if (cand.x >= 0) {
                            float d = dist2(cand.x, p);
                            if (d < bestD.x) {
                                bestD.x = d;
                                best.x = cand.x;
                            }
                        }
                        if (cand.y >= 0) {
                            float d = dist2(cand.y, p);
                            if (d < bestD.y) {
                                bestD.y = d;
                                best.y = cand.y;
                            }
                        }
                    }
                }
                imageStore(uSeedsOut, p, ivec4(best, 0, 0));
            }
            """;

    private final int width;
    private final int height;
    private final int[] insideA;
    private final int[] insideB;
    private final int[] outsideA;
    private final int[] outsideB;
    private int lastPassCount;

    /**
     * Erzeugt einen Generator für ein festes Raster und allokiert alle Arbeitspuffer.
     *
     * @param width  Breite in Pixeln (größer 0)
     * @param height Höhe in Pixeln (größer 0)
     * @throws IllegalArgumentException bei nicht positiven Abmessungen
     */
    public JumpFloodSDF2D(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Abmessungen müssen positiv sein: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        int n = width * height;
        this.insideA = new int[n];
        this.insideB = new int[n];
        this.outsideA = new int[n];
        this.outsideB = new int[n];
    }

    /**
     * Liefert die Rasterbreite.
     *
     * @return Breite in Pixeln
     */
    public int width() {
        return width;
    }

    /**
     * Liefert die Rasterhöhe.
     *
     * @return Höhe in Pixeln
     */
    public int height() {
        return height;
    }

    /**
     * Liefert die Anzahl der Flood-Durchläufe für ein Raster: ein Vorpass mit Sprungweite 1,
     * {@code ceil(log2(max(w, h)))} Sprung-Passes ({@code N/2 … 1}) und zwei Korrekturpasses mit Sprungweite
     * 2 und 1 („1+JFA+2“) — insgesamt {@code ceil(log2 N) + 3}.
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @return Anzahl der Compute-Passes
     */
    public static int passCount(int width, int height) {
        return log2Ceil(width, height) + 3;
    }

    /**
     * Liefert die Sprungweite eines Passes der Folge {@code 1, N/2, …, 2, 1, 2, 1}.
     *
     * @param pass   Pass-Index ab {@code 0}
     * @param passes Gesamtzahl laut {@link #passCount(int, int)}
     * @return Sprungweite in Pixeln
     */
    public static int stepOfPass(int pass, int passes) {
        int log = passes - 3;
        if (pass == 0) {
            return 1;
        }
        if (pass <= log) {
            return 1 << (log - pass);
        }
        return pass == passes - 2 ? 2 : 1;
    }

    private static int log2Ceil(int width, int height) {
        int n = Math.max(width, height);
        return Math.max(1, 32 - Integer.numberOfLeadingZeros(Math.max(1, n - 1)));
    }

    /**
     * Liefert die Anzahl der im letzten {@link #compute(byte[], float[])}-Aufruf ausgeführten Passes.
     *
     * @return Pass-Anzahl ({@code 0} vor dem ersten Aufruf)
     */
    public int lastPassCount() {
        return lastPassCount;
    }

    /**
     * Berechnet das vorzeichenbehaftete Distanzfeld per Jump-Flooding.
     *
     * @param mask Belegungsmaske ({@code width * height}, Zeilen von oben; {@code != 0} = innen)
     * @param out  Zielpuffer ({@code width * height}) oder {@code null} für einen neuen Puffer
     * @return Distanzen in Pixeln, außen positiv, innen negativ; ohne Gegenklasse {@code +/- (width + height)}
     * @throws IllegalArgumentException bei falscher Puffergröße
     */
    public float[] compute(byte[] mask, float[] out) {
        int n = width * height;
        if (mask.length != n) {
            throw new IllegalArgumentException("Maske hat " + mask.length + " statt " + n + " Einträge");
        }
        float[] result = out == null ? new float[n] : out;
        if (result.length != n) {
            throw new IllegalArgumentException("Zielpuffer hat " + result.length + " statt " + n + " Einträge");
        }
        for (int i = 0; i < n; i++) {
            boolean in = mask[i] != 0;
            insideA[i] = in ? i : -1;
            outsideA[i] = in ? -1 : i;
        }
        int[] inSrc = insideA;
        int[] inDst = insideB;
        int[] outSrc = outsideA;
        int[] outDst = outsideB;
        int passes = passCount(width, height);
        for (int pass = 0; pass < passes; pass++) {
            floodPass(inSrc, inDst, outSrc, outDst, stepOfPass(pass, passes));
            int[] t = inSrc;
            inSrc = inDst;
            inDst = t;
            t = outSrc;
            outSrc = outDst;
            outDst = t;
        }
        lastPassCount = passes;
        float none = width + height;
        for (int i = 0; i < n; i++) {
            int x = i % width;
            int y = i / width;
            if (mask[i] != 0) {
                int s = outSrc[i];
                result[i] = s < 0 ? -none : (float) -Math.sqrt(dist2(s, x, y));
            } else {
                int s = inSrc[i];
                result[i] = s < 0 ? none : (float) Math.sqrt(dist2(s, x, y));
            }
        }
        return result;
    }

    private void floodPass(int[] inSrc, int[] inDst, int[] outSrc, int[] outDst, int step) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int bestIn = -1;
                int bestOut = -1;
                long bestInD = Long.MAX_VALUE;
                long bestOutD = Long.MAX_VALUE;
                for (int dy = -1; dy <= 1; dy++) {
                    int qy = y + dy * step;
                    if (qy < 0 || qy >= height) {
                        continue;
                    }
                    int row = qy * width;
                    for (int dx = -1; dx <= 1; dx++) {
                        int qx = x + dx * step;
                        if (qx < 0 || qx >= width) {
                            continue;
                        }
                        int q = row + qx;
                        int ci = inSrc[q];
                        if (ci >= 0) {
                            long d = dist2(ci, x, y);
                            if (d < bestInD) {
                                bestInD = d;
                                bestIn = ci;
                            }
                        }
                        int co = outSrc[q];
                        if (co >= 0) {
                            long d = dist2(co, x, y);
                            if (d < bestOutD) {
                                bestOutD = d;
                                bestOut = co;
                            }
                        }
                    }
                }
                int p = y * width + x;
                inDst[p] = bestIn;
                outDst[p] = bestOut;
            }
        }
    }

    private long dist2(int seed, int x, int y) {
        long dx = seed % width - x;
        long dy = seed / width - y;
        return dx * dx + dy * dy;
    }

    /**
     * Exakte Referenz: vorzeichenbehaftete euklidische Distanztransformation nach Felzenszwalb/Huttenlocher in
     * {@code O(w * h)} mit identischer Distanzdefinition wie {@link #compute(byte[], float[])}.
     *
     * @param mask   Belegungsmaske ({@code != 0} = innen)
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @return exakte Distanzen, außen positiv, innen negativ
     * @throws IllegalArgumentException bei falscher Maskengröße
     */
    public static float[] exactSignedDistance(byte[] mask, int width, int height) {
        int n = width * height;
        if (mask.length != n) {
            throw new IllegalArgumentException("Maske hat " + mask.length + " statt " + n + " Einträge");
        }
        double[] toInside = squaredEdt(mask, width, height, true);
        double[] toOutside = squaredEdt(mask, width, height, false);
        float none = width + height;
        float[] result = new float[n];
        for (int i = 0; i < n; i++) {
            if (mask[i] != 0) {
                result[i] = Double.isInfinite(toOutside[i]) ? -none : (float) -Math.sqrt(toOutside[i]);
            } else {
                result[i] = Double.isInfinite(toInside[i]) ? none : (float) Math.sqrt(toInside[i]);
            }
        }
        return result;
    }

    private static double[] squaredEdt(byte[] mask, int width, int height, boolean seedsInside) {
        double inf = Double.POSITIVE_INFINITY;
        double[] grid = new double[width * height];
        for (int i = 0; i < grid.length; i++) {
            grid[i] = (mask[i] != 0) == seedsInside ? 0.0 : inf;
        }
        int m = Math.max(width, height);
        double[] f = new double[m];
        double[] d = new double[m];
        int[] v = new int[m];
        double[] z = new double[m + 1];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                f[y] = grid[y * width + x];
            }
            edt1d(f, height, d, v, z);
            for (int y = 0; y < height; y++) {
                grid[y * width + x] = d[y];
            }
        }
        for (int y = 0; y < height; y++) {
            System.arraycopy(grid, y * width, f, 0, width);
            edt1d(f, width, d, v, z);
            System.arraycopy(d, 0, grid, y * width, width);
        }
        return grid;
    }

    private static void edt1d(double[] f, int n, double[] d, int[] v, double[] z) {
        int k = -1;
        for (int q = 0; q < n; q++) {
            if (Double.isInfinite(f[q])) {
                continue;
            }
            if (k < 0) {
                k = 0;
                v[0] = q;
                z[0] = Double.NEGATIVE_INFINITY;
                z[1] = Double.POSITIVE_INFINITY;
                continue;
            }
            double s;
            while (true) {
                int p = v[k];
                s = ((f[q] + (double) q * q) - (f[p] + (double) p * p)) / (2.0 * q - 2.0 * p);
                if (s <= z[k] && k > 0) {
                    k--;
                } else {
                    break;
                }
            }
            k++;
            v[k] = q;
            z[k] = s;
            z[k + 1] = Double.POSITIVE_INFINITY;
        }
        if (k < 0) {
            Arrays.fill(d, 0, n, Double.POSITIVE_INFINITY);
            return;
        }
        int j = 0;
        for (int q = 0; q < n; q++) {
            while (z[j + 1] < q) {
                j++;
            }
            double dq = q - v[j];
            d[q] = dq * dq + f[v[j]];
        }
    }
}
