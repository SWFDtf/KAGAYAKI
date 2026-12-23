package de.swfdtf.graphics;

import java.util.List;

/**
 * Lokale 2D-Panorama-Probe für metallische und feuchte Highlights auf Sprites ({@code #1459}).
 *
 * <p>Die Probe an der Position {@code (x, y, 0)} speichert ein equirektangulares HDR-Panorama
 * ({@code u} = Azimut {@code atan2(y, x)}, {@code v} = Höhenwinkel zur Sprite-Normalen {@code +z}) der umgebenden
 * Leuchtquellen. {@link #reflect} spiegelt den Blick {@code (0,0,1)} an der Normalen und mischt die Proben
 * abstandsgewichtet, damit die Reflexion von der Position abhängt.</p>
 */
public final class EnvProbe2D {

    /** Panoramabreite in Texeln. */
    public static final int WIDTH = 64;
    /** Panoramahöhe in Texeln. */
    public static final int HEIGHT = 32;

    /**
     * Leuchtquelle (Neonröhre, Fackel) als Kugel.
     *
     * @param x      Welt x
     * @param y      Welt y
     * @param z      Höhe vor der Spielebene
     * @param radius Kugelradius
     * @param r      Rot (HDR)
     * @param g      Grün
     * @param b      Blau
     */
    public record Emitter(double x, double y, double z, double radius, float r, float g, float b) {
    }

    /** GLSL-Reflexion einer Probe: Panorama als {@code RGB32F}/{@code RGBA32F}-Textur. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uPanorama;
            uniform vec3 uNormal;
            uniform vec3 uTint;
            out vec4 fragColor;
            void main() {
                vec3 n = normalize(uNormal);
                vec3 r = 2.0 * n.z * n - vec3(0.0, 0.0, 1.0);
                ivec2 size = textureSize(uPanorama, 0);
                float x = (atan(r.y, r.x) / 6.28318530718 + 0.5) * float(size.x) - 0.5;
                float y = (asin(clamp(r.z, -1.0, 1.0)) / 3.14159265359 + 0.5) * float(size.y) - 0.5;
                int x0 = (int(floor(x)) + size.x) % size.x;
                int x1 = (x0 + 1) % size.x;
                int y0 = clamp(int(floor(y)), 0, size.y - 1);
                int y1 = clamp(int(floor(y)) + 1, 0, size.y - 1);
                vec2 f = vec2(x - floor(x), y - floor(y));
                vec3 c = mix(mix(texelFetch(uPanorama, ivec2(x0, y0), 0).rgb,
                                texelFetch(uPanorama, ivec2(x1, y0), 0).rgb, f.x),
                        mix(texelFetch(uPanorama, ivec2(x0, y1), 0).rgb,
                                texelFetch(uPanorama, ivec2(x1, y1), 0).rgb, f.x), f.y);
                fragColor = vec4(c * uTint, 1.0);
            }
            """;

    private final double x;
    private final double y;
    private final float[] panorama = new float[3 * WIDTH * HEIGHT];

    private EnvProbe2D(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Nimmt eine Probe auf.
     *
     * @param x        Position x
     * @param y        Position y
     * @param emitters Leuchtquellen
     * @return gefüllte Probe
     */
    public static EnvProbe2D capture(double x, double y, List<Emitter> emitters) {
        EnvProbe2D probe = new EnvProbe2D(x, y);
        for (int v = 0; v < HEIGHT; v++) {
            double elevation = ((v + 0.5) / HEIGHT - 0.5) * Math.PI;
            for (int u = 0; u < WIDTH; u++) {
                double azimuth = ((u + 0.5) / WIDTH - 0.5) * 2.0 * Math.PI;
                double dx = Math.cos(elevation) * Math.cos(azimuth);
                double dy = Math.cos(elevation) * Math.sin(azimuth);
                double dz = Math.sin(elevation);
                for (Emitter e : emitters) {
                    double ex = e.x() - x;
                    double ey = e.y() - y;
                    double dist = Math.max(Math.sqrt(ex * ex + ey * ey + e.z() * e.z()), 1e-9);
                    double angle = Math.acos(Math.clamp((dx * ex + dy * ey + dz * e.z()) / dist, -1.0, 1.0));
                    double core = Math.atan(e.radius() / dist);
                    double w = Math.clamp(2.0 - angle / core, 0.0, 1.0);
                    int i = 3 * (v * WIDTH + u);
                    probe.panorama[i] += (float) (e.r() * w);
                    probe.panorama[i + 1] += (float) (e.g() * w);
                    probe.panorama[i + 2] += (float) (e.b() * w);
                }
            }
        }
        return probe;
    }

    /**
     * Panorama zum Hochladen.
     *
     * @return Kopie, {@code 3 · WIDTH · HEIGHT} Floats
     */
    public float[] panorama() {
        return panorama.clone();
    }

    /**
     * Bilinear gefiltertes Panorama in einer Richtung.
     *
     * @param dx Richtung x
     * @param dy Richtung y
     * @param dz Richtung z (Einheitsvektor)
     * @return RGB
     */
    public float[] sample(double dx, double dy, double dz) {
        double fx = (Math.atan2(dy, dx) / (2.0 * Math.PI) + 0.5) * WIDTH - 0.5;
        double fy = (Math.asin(Math.clamp(dz, -1.0, 1.0)) / Math.PI + 0.5) * HEIGHT - 0.5;
        int x0 = Math.floorMod((int) Math.floor(fx), WIDTH);
        int x1 = (x0 + 1) % WIDTH;
        int y0 = Math.clamp((int) Math.floor(fy), 0, HEIGHT - 1);
        int y1 = Math.clamp((int) Math.floor(fy) + 1, 0, HEIGHT - 1);
        double ax = fx - Math.floor(fx);
        double ay = fy - Math.floor(fy);
        float[] out = new float[3];
        for (int c = 0; c < 3; c++) {
            double low = panorama[3 * (y0 * WIDTH + x0) + c] * (1 - ax) + panorama[3 * (y0 * WIDTH + x1) + c] * ax;
            double high = panorama[3 * (y1 * WIDTH + x0) + c] * (1 - ax) + panorama[3 * (y1 * WIDTH + x1) + c] * ax;
            out[c] = (float) (low * (1 - ay) + high * ay);
        }
        return out;
    }

    /**
     * Metallreflexion eines Sprite-Punkts aus mehreren Proben (Gewicht {@code 1 / Abstand⁴}).
     *
     * @param probes Proben
     * @param px     Punkt x
     * @param py     Punkt y
     * @param normal Einheitsnormale
     * @param tint   Metallfarbe (F0)
     * @return RGB
     * @throws IllegalArgumentException ohne Proben
     */
    public static float[] reflect(List<EnvProbe2D> probes, double px, double py, double[] normal, float[] tint) {
        if (probes.isEmpty()) {
            throw new IllegalArgumentException("Mindestens eine Probe nötig");
        }
        double rx = 2.0 * normal[2] * normal[0];
        double ry = 2.0 * normal[2] * normal[1];
        double rz = 2.0 * normal[2] * normal[2] - 1.0;
        double[] sum = new double[3];
        double total = 0.0;
        for (EnvProbe2D probe : probes) {
            double d2 = (px - probe.x) * (px - probe.x) + (py - probe.y) * (py - probe.y);
            double w = 1.0 / (d2 * d2 + 1e-6);
            float[] c = probe.sample(rx, ry, rz);
            for (int i = 0; i < 3; i++) {
                sum[i] += c[i] * w;
            }
            total += w;
        }
        return new float[] {(float) (sum[0] / total) * tint[0], (float) (sum[1] / total) * tint[1],
            (float) (sum[2] / total) * tint[2]};
    }
}
