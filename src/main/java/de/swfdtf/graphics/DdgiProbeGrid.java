package de.swfdtf.graphics;

import org.joml.Vector2f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.List;

/**
 * DDGI-Probe-Gitter ({@code #1714}): je Probe indirekte Irradianz (8×8 oktaedrisch) und radiale Distanzmomente
 * (32×32) gegen Light-Leaking.
 *
 * <p>Gewichtet wird trilinear, nach Normalenlage und mit Chebyshev-Sichtbarkeit; unterhalb eines Schwellwerts wird
 * das Gewicht hart auf {@code 0} gesetzt. Probes innerhalb von Geometrie sind abgeschaltet; sind alle Gewichte
 * {@code 0}, ist das Ergebnis schwarz. Die Probes werden auf der CPU gegen Quader verfolgt; das Abtasten läuft
 * wahlweise auf der CPU ({@link #sample}) oder mit {@link #GLSL} auf der GPU.</p>
 */
public final class DdgiProbeGrid {

    private static final int IRR = 8;
    private static final int DIST = 32;
    private static final float MARGIN = 0.1f;
    private static final float CUTOFF = 0.2f;

    /**
     * Achsparalleler Quader der Szene.
     *
     * @param min    kleinste Ecke
     * @param max    größte Ecke
     * @param albedo Albedo RGB
     */
    public record Box(Vector3f min, Vector3f max, Vector3f albedo) {
    }

    /** GLSL-Funktion {@code vec3 ddgi(vec3 p, vec3 n)}; Uniforms siehe {@link #bind}. */
    public static final String GLSL = """
            uniform sampler2D uIrr;
            uniform sampler2D uDist;
            uniform vec3 uOrigin;
            uniform float uSpacing;
            uniform ivec3 uCount;
            vec2 oct(vec3 d) {
                d /= abs(d.x) + abs(d.y) + abs(d.z);
                vec2 e = d.z >= 0.0 ? d.xy : (1.0 - abs(d.yx)) * vec2(d.x >= 0.0 ? 1.0 : -1.0, d.y >= 0.0 ? 1.0 : -1.0);
                return e * 0.5 + 0.5;
            }
            ivec2 texel(int probe, vec3 d, int size) {
                ivec2 t = min(ivec2(oct(d) * float(size)), ivec2(size - 1));
                return ivec2(probe % (uCount.x * uCount.y), probe / (uCount.x * uCount.y)) * size + t;
            }
            vec4 moments(int probe, vec3 d) {
                ivec2 tile = texel(probe, d, 32) / 32 * 32;
                ivec2 first = ivec2(floor(oct(d) * 32.0 - 0.5));
                vec4 best = vec4(1e9, 0.0, 0.0, 0.0);
                for (int k = 0; k < 4; k++) {
                    ivec2 t = clamp(first + ivec2(k & 1, k >> 1), ivec2(0), ivec2(31));
                    vec4 m = texelFetch(uDist, tile + t, 0);
                    if (m.r < best.r) best = m;
                }
                return best;
            }
            vec3 ddgi(vec3 p, vec3 n) {
                vec3 g = (p - uOrigin) / uSpacing;
                ivec3 base = clamp(ivec3(floor(g)), ivec3(0), uCount - 2);
                vec3 f = clamp(g - vec3(base), 0.0, 1.0);
                vec3 sum = vec3(0.0);
                float total = 0.0;
                for (int c = 0; c < 8; c++) {
                    ivec3 o = ivec3(c & 1, (c >> 1) & 1, c >> 2);
                    ivec3 i = base + o;
                    int probe = i.x + uCount.x * (i.y + uCount.y * i.z);
                    vec3 pp = uOrigin + vec3(i) * uSpacing;
                    vec3 d = p + n * 0.02 - pp;
                    float r = length(d);
                    vec3 w3 = mix(1.0 - f, f, vec3(o));
                    float wrap = dot(-d / r, n) * 0.5 + 0.5;
                    float w = w3.x * w3.y * w3.z * (wrap * wrap + 0.05);
                    vec4 m = moments(probe, d / r);
                    if (m.a < 0.5) continue;
                    if (r > m.r + 0.1) {
                        float var = max(m.g - m.r * m.r, 0.0);
                        float ch = var / (var + (r - m.r) * (r - m.r));
                        w *= max(ch * ch * ch - 0.2, 0.0) / 0.8;
                    }
                    sum += w * texelFetch(uIrr, texel(probe, n, 8), 0).rgb;
                    total += w;
                }
                return total > 0.0 ? sum / total : vec3(0.0);
            }
            """;

    private final Vector3f origin;
    private final float spacing;
    private final int nx;
    private final int ny;
    private final int nz;
    private final float[] irr;
    private final float[] dist;

    /**
     * Erzeugt das Gitter.
     *
     * @param origin  Position der ersten Probe
     * @param spacing Probe-Abstand
     * @param nx      Probes X
     * @param ny      Probes Y
     * @param nz      Probes Z
     */
    public DdgiProbeGrid(Vector3f origin, float spacing, int nx, int ny, int nz) {
        if (nx < 2 || ny < 2 || nz < 2 || !(spacing > 0)) {
            throw new IllegalArgumentException("Gitter braucht mindestens 2 Probes je Achse");
        }
        this.origin = new Vector3f(origin);
        this.spacing = spacing;
        this.nx = nx;
        this.ny = ny;
        this.nz = nz;
        this.irr = new float[nx * ny * IRR * nz * IRR * 4];
        this.dist = new float[nx * ny * DIST * nz * DIST * 4];
    }

    /**
     * Verfolgt alle Probes neu.
     *
     * @param boxes    Geometrie
     * @param sunDir   Richtung zur Sonne
     * @param sun      Sonnenfarbe
     * @param sky      Himmelsfarbe
     * @param rays     Strahlen je Probe
     */
    public void update(List<Box> boxes, Vector3f sunDir, Vector3f sun, Vector3f sky, int rays) {
        Vector3f toSun = new Vector3f(sunDir).normalize();
        Vector3f[] dirs = new Vector3f[rays];
        for (int i = 0; i < rays; i++) {
            double z = 1 - 2 * (i + 0.5) / rays;
            double r = Math.sqrt(1 - z * z);
            double phi = i * Math.PI * (3 - Math.sqrt(5));
            dirs[i] = new Vector3f((float) (r * Math.cos(phi)), (float) (r * Math.sin(phi)), (float) z);
        }
        for (int probe = 0; probe < nx * ny * nz; probe++) {
            Vector3f p = new Vector3f(probe % nx, probe / nx % ny, probe / (nx * ny)).mul(spacing).add(origin);
            boolean active = boxes.stream().noneMatch(b -> inside(b, p));
            float[] depth = new float[rays];
            Vector3f[] radiance = new Vector3f[rays];
            for (int i = 0; i < rays && active; i++) {
                Hit h = trace(boxes, p, dirs[i]);
                if (h == null) {
                    depth[i] = 2 * spacing;
                    radiance[i] = new Vector3f(sky);
                } else {
                    depth[i] = Math.min(h.t, 2 * spacing);
                    Vector3f at = new Vector3f(dirs[i]).mul(h.t).add(p).add(new Vector3f(h.normal).mul(1e-3f));
                    float lit = Math.max(0, h.normal.dot(toSun));
                    if (lit > 0 && trace(boxes, at, toSun) != null) {
                        lit = 0;
                    }
                    radiance[i] = new Vector3f(h.box.albedo).mul(sun).mul(lit);
                }
            }
            write(probe, dirs, depth, radiance, active);
        }
    }

    private void write(int probe, Vector3f[] dirs, float[] depth, Vector3f[] radiance, boolean active) {
        int cols = nx * ny;
        for (int ty = 0; ty < IRR; ty++) {
            for (int tx = 0; tx < IRR; tx++) {
                Vector3f n = octDir((tx + 0.5f) / IRR, (ty + 0.5f) / IRR);
                Vector3f sum = new Vector3f();
                float w = 0;
                for (int i = 0; i < dirs.length && active; i++) {
                    float c = Math.max(0, n.dot(dirs[i]));
                    sum.add(radiance[i].x * c, radiance[i].y * c, radiance[i].z * c);
                    w += c;
                }
                int at = ((probe / cols * IRR + ty) * cols * IRR + probe % cols * IRR + tx) * 4;
                irr[at] = w > 0 ? sum.x / w : 0;
                irr[at + 1] = w > 0 ? sum.y / w : 0;
                irr[at + 2] = w > 0 ? sum.z / w : 0;
                irr[at + 3] = 1;
            }
        }
        for (int ty = 0; ty < DIST; ty++) {
            for (int tx = 0; tx < DIST; tx++) {
                Vector3f n = octDir((tx + 0.5f) / DIST, (ty + 0.5f) / DIST);
                double m1 = 0;
                double m2 = 0;
                double w = 0;
                for (int i = 0; i < dirs.length && active; i++) {
                    double c = Math.pow(Math.max(0, n.dot(dirs[i])), 200);
                    m1 += c * depth[i];
                    m2 += c * depth[i] * depth[i];
                    w += c;
                }
                int at = ((probe / cols * DIST + ty) * cols * DIST + probe % cols * DIST + tx) * 4;
                dist[at] = w > 0 ? (float) (m1 / w) : 0;
                dist[at + 1] = w > 0 ? (float) (m2 / w) : 0;
                dist[at + 3] = active ? 1 : 0;
            }
        }
    }

    /**
     * Indirekte Irradianz an einem Oberflächenpunkt (CPU-Referenz zu {@link #GLSL}).
     *
     * @param p Punkt
     * @param n Normale
     * @return Irradianz RGB
     */
    public Vector3f sample(Vector3f p, Vector3f n) {
        Vector3f g = new Vector3f(p).sub(origin).div(spacing);
        int bx = Math.max(0, Math.min(nx - 2, (int) Math.floor(g.x)));
        int by = Math.max(0, Math.min(ny - 2, (int) Math.floor(g.y)));
        int bz = Math.max(0, Math.min(nz - 2, (int) Math.floor(g.z)));
        float fx = Math.max(0, Math.min(1, g.x - bx));
        float fy = Math.max(0, Math.min(1, g.y - by));
        float fz = Math.max(0, Math.min(1, g.z - bz));
        Vector3f sum = new Vector3f();
        float total = 0;
        for (int c = 0; c < 8; c++) {
            int ox = c & 1;
            int oy = c >> 1 & 1;
            int oz = c >> 2;
            int probe = bx + ox + nx * (by + oy + ny * (bz + oz));
            Vector3f d = new Vector3f(n).mul(0.02f).add(p)
                    .sub(new Vector3f(bx + ox, by + oy, bz + oz).mul(spacing).add(origin));
            float r = d.length();
            d.div(r);
            float wrap = -d.dot(n) * 0.5f + 0.5f;
            float w = (ox == 1 ? fx : 1 - fx) * (oy == 1 ? fy : 1 - fy) * (oz == 1 ? fz : 1 - fz)
                    * (wrap * wrap + 0.05f);
            int m = moments(probe, d);
            if (dist[m + 3] < 0.5f) {
                continue;
            }
            if (r > dist[m] + MARGIN) {
                float var = Math.max(dist[m + 1] - dist[m] * dist[m], 0);
                float ch = var / (var + (r - dist[m]) * (r - dist[m]));
                w *= Math.max(ch * ch * ch - CUTOFF, 0) / (1 - CUTOFF);
            }
            int i = texel(probe, n, IRR);
            sum.add(irr[i] * w, irr[i + 1] * w, irr[i + 2] * w);
            total += w;
        }
        return total > 0 ? sum.div(total) : sum.zero();
    }

    /**
     * Lädt die beiden Atlanten hoch und setzt die Uniforms von {@link #GLSL}.
     *
     * @param program aktives Programm
     * @return die beiden Textur-IDs (Aufrufer gibt sie frei)
     */
    public int[] bind(ShaderProgram program) {
        int[] tex = {upload(irr, nx * ny * IRR, nz * IRR, 0), upload(dist, nx * ny * DIST, nz * DIST, 1)};
        program.setUniformInt("uIrr", 0);
        program.setUniformInt("uDist", 1);
        PassGl.uniform(program.getProgramId(), "uOrigin", origin.x, origin.y, origin.z);
        program.setUniformFloat("uSpacing", spacing);
        org.lwjgl.opengl.GL20.glUniform3i(program.getUniformLocation("uCount"), nx, ny, nz);
        return tex;
    }

    private static int upload(float[] data, int w, int h, int unit) {
        org.lwjgl.opengl.GL13.glActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0 + unit);
        int tex = FullscreenProgram.texture(GL30.GL_RGBA32F, w, h);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, w, h, GL11.GL_RGBA, GL11.GL_FLOAT, data);
        return tex;
    }

    private int moments(int probe, Vector3f d) {
        Vector2f o = oct(d);
        int fx = (int) Math.floor(o.x * DIST - 0.5f);
        int fy = (int) Math.floor(o.y * DIST - 0.5f);
        int cols = nx * ny;
        int best = -1;
        for (int k = 0; k < 4; k++) {
            int tx = Math.max(0, Math.min(DIST - 1, fx + (k & 1)));
            int ty = Math.max(0, Math.min(DIST - 1, fy + (k >> 1)));
            int at = ((probe / cols * DIST + ty) * cols * DIST + probe % cols * DIST + tx) * 4;
            if (best < 0 || dist[at] < dist[best]) {
                best = at;
            }
        }
        return best;
    }

    private static Vector2f oct(Vector3f d) {
        float s = Math.abs(d.x) + Math.abs(d.y) + Math.abs(d.z);
        float x = d.x / s;
        float y = d.y / s;
        if (d.z < 0) {
            float ox = x;
            x = (1 - Math.abs(y)) * (ox >= 0 ? 1 : -1);
            y = (1 - Math.abs(ox)) * (y >= 0 ? 1 : -1);
        }
        return new Vector2f(x * 0.5f + 0.5f, y * 0.5f + 0.5f);
    }

    private int texel(int probe, Vector3f d, int size) {
        Vector2f o = oct(d);
        int tx = Math.min(size - 1, (int) (o.x * size));
        int ty = Math.min(size - 1, (int) (o.y * size));
        int cols = nx * ny;
        return ((probe / cols * size + ty) * cols * size + probe % cols * size + tx) * 4;
    }

    private static Vector3f octDir(float u, float v) {
        float x = u * 2 - 1;
        float y = v * 2 - 1;
        float z = 1 - Math.abs(x) - Math.abs(y);
        if (z < 0) {
            float ox = x;
            x = (1 - Math.abs(y)) * (ox >= 0 ? 1 : -1);
            y = (1 - Math.abs(ox)) * (y >= 0 ? 1 : -1);
        }
        return new Vector3f(x, y, z).normalize();
    }

    private static boolean inside(Box b, Vector3f p) {
        return p.x > b.min.x && p.x < b.max.x && p.y > b.min.y && p.y < b.max.y && p.z > b.min.z && p.z < b.max.z;
    }

    private record Hit(float t, Vector3f normal, Box box) {
    }

    private static Hit trace(List<Box> boxes, Vector3f o, Vector3f d) {
        Hit best = null;
        for (Box b : boxes) {
            float near = 0;
            float far = best == null ? Float.MAX_VALUE : best.t;
            int axis = -1;
            boolean miss = false;
            for (int a = 0; a < 3 && !miss; a++) {
                float inv = 1 / d.get(a);
                float t0 = (b.min.get(a) - o.get(a)) * inv;
                float t1 = (b.max.get(a) - o.get(a)) * inv;
                if (t0 > t1) {
                    float s = t0;
                    t0 = t1;
                    t1 = s;
                }
                if (t0 > near) {
                    near = t0;
                    axis = a;
                }
                far = Math.min(far, t1);
                miss = near > far;
            }
            if (!miss && axis >= 0) {
                Vector3f n = new Vector3f();
                n.setComponent(axis, d.get(axis) > 0 ? -1 : 1);
                best = new Hit(near, n, b);
            }
        }
        return best;
    }
}
