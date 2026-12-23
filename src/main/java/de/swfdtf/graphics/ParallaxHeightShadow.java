package de.swfdtf.graphics;

import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * 2D-Heightmap-Self-Shadowing ({@code #1453}): Von jedem Texel wird in Richtung des Punktlichts marschiert; liegt
 * die Höhenkarte unterwegs über dem Lichtstrahl, ist der Texel verschattet.
 *
 * <p>Koordinaten sind Texel (Zeile 0 = {@code y = 0}), Höhen {@code 0..1} werden mit {@code heightScale} in Texel
 * umgerechnet. Die optionale Höhenkarte liegt als {@code name_h.png} neben dem Albedo.</p>
 */
public final class ParallaxHeightShadow {

    private static final double STEP = 0.5;
    private static final double BIAS = 1e-4;

    /** GLSL-Pendant zu {@link #visibility}: Höhenkarte als {@code R32F}-Textur, Ausgabe R = 0 oder 1. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uHeightMap;
            uniform float uScale;
            uniform vec3 uLight;
            out vec4 fragColor;
            void main() {
                ivec2 size = textureSize(uHeightMap, 0);
                ivec2 px = ivec2(gl_FragCoord.xy);
                float h0 = texelFetch(uHeightMap, px, 0).r * uScale;
                vec2 to = uLight.xy - gl_FragCoord.xy;
                float dist = length(to);
                float visible = 1.0;
                for (float t = 0.5; t < dist; t += 0.5) {
                    float ray = h0 + (uLight.z - h0) * (t / dist);
                    if (ray > uScale) {
                        break;
                    }
                    ivec2 q = ivec2(floor(gl_FragCoord.xy + to * (t / dist)));
                    if (q.x < 0 || q.y < 0 || q.x >= size.x || q.y >= size.y) {
                        break;
                    }
                    if (texelFetch(uHeightMap, q, 0).r * uScale > ray + 1e-4) {
                        visible = 0.0;
                        break;
                    }
                }
                fragColor = vec4(visible, 0.0, 0.0, 1.0);
            }
            """;

    private ParallaxHeightShadow() {
    }

    /**
     * Pfad der zugehörigen Höhenkarte ({@code stein.png} zu {@code stein_h.png}).
     *
     * @param albedo Albedo-Datei
     * @return Schwesterpfad mit Suffix {@code _h.png}
     */
    public static Path resolveHeightMapPath(Path albedo) {
        String name = albedo.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return albedo.resolveSibling((dot >= 0 ? name.substring(0, dot) : name) + "_h.png");
    }

    /**
     * Lädt die optionale Höhenkarte zu einem Albedo.
     *
     * @param albedo Albedo-Datei
     * @return Höhenkarte (Zeile 0 = oberste Bildzeile) oder leer, wenn keine {@code _h.png} existiert
     * @throws IOException wenn die vorhandene Datei nicht gelesen oder dekodiert werden kann
     */
    public static Optional<HeightGrid> load(Path albedo) throws IOException {
        Path file = resolveHeightMapPath(Objects.requireNonNull(albedo, "albedo"));
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        byte[] bytes = Files.readAllBytes(file);
        ByteBuffer raw = ByteBuffer.allocateDirect(bytes.length).put(bytes).flip();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var w = stack.mallocInt(1);
            var h = stack.mallocInt(1);
            var c = stack.mallocInt(1);
            ByteBuffer px = STBImage.stbi_load_from_memory(raw, w, h, c, 1);
            if (px == null) {
                throw new IOException("Höhenkarte nicht lesbar: " + file);
            }
            try {
                float[] out = new float[w.get(0) * h.get(0)];
                for (int i = 0; i < out.length; i++) {
                    out[i] = (px.get(i) & 0xFF) / 255.0f;
                }
                return Optional.of(new HeightGrid(w.get(0), h.get(0), out, true));
            } finally {
                STBImage.stbi_image_free(px);
            }
        }
    }

    /**
     * Berechnet die Sichtbarkeit jedes Texels zum Punktlicht.
     *
     * @param grid        Höhenkarte
     * @param heightScale Höhe in Texeln beim Wert {@code 1}
     * @param lightX      Licht x in Texeln
     * @param lightY      Licht y in Texeln
     * @param lightZ      Lichthöhe in Texeln
     * @return je Texel {@code 1} (beleuchtet) oder {@code 0} (verschattet)
     */
    public static float[] visibility(HeightGrid grid, double heightScale, double lightX, double lightY,
                                     double lightZ) {
        int w = grid.width();
        int h = grid.height();
        float[] s = grid.samples();
        float[] out = new float[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double h0 = s[y * w + x] * heightScale;
                double dx = lightX - (x + 0.5);
                double dy = lightY - (y + 0.5);
                double dist = Math.hypot(dx, dy);
                float visible = 1.0f;
                for (double t = STEP; t < dist; t += STEP) {
                    double ray = h0 + (lightZ - h0) * (t / dist);
                    int qx = (int) Math.floor(x + 0.5 + dx * (t / dist));
                    int qy = (int) Math.floor(y + 0.5 + dy * (t / dist));
                    if (ray > heightScale || qx < 0 || qy < 0 || qx >= w || qy >= h) {
                        break;
                    }
                    if (s[qy * w + qx] * heightScale > ray + BIAS) {
                        visible = 0.0f;
                        break;
                    }
                }
                out[y * w + x] = visible;
            }
        }
        return out;
    }
}
