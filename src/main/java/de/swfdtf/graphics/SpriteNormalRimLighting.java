package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.List;
import java.util.Objects;

/**
 * 2.5D-Sprite-Normal-Map- und Depth-Aware-Rim-Lighting-Shader ({@code #1646}).
 *
 * <p>Ein handgezeichnetes Sprite-Billboard liegt in der Weltebene {@code z = 0} (Blick der Kamera entlang
 * {@code −z}, Blickrichtung zum Betrachter {@code v = (0, 0, 1)}); die Tangentenbasis ist {@code T = +x},
 * {@code B = +y}, {@code N = +z}. Die Tangent-Space-Normal-Map ist RGB-kodiert ({@code n = 2c − 1}, {@code +y} oben).
 * Jede Punktlichtquelle der 3D-Szene liefert je Pixel</p>
 * <ul>
 *   <li>Diffusanteil {@code albedo · farbe · max(n·l, 0) · atten} mit weichem Radius-Abfall
 *       {@code (1 − (d/r)²)²} – wandert das Licht seitlich, wandern die hellen Flanken der Normal-Map-Falten mit;</li>
 *   <li>Rim-Anteil {@code farbe · atten · rimIntensity · kante · seitlich · (0,4 + 0,6·(1 − n·v)^p)}: {@code kante}
 *       ist die <em>Tiefenprüfung</em> – entlang der Bildschirmrichtung zum Licht wird bis {@code rimReach} Pixel
 *       weit abgetastet; ist der Nachbar Hintergrund (Alpha {@code < 0,5}) und liegt laut Szenentiefe um mehr als
 *       {@code rimDepthRange} <em>hinter</em> dem Sprite, ist es eine freiliegende Kante ({@code 0..1}); liegt dort
 *       ein näheres Objekt, ist die Kante verdeckt und es entsteht kein Rim. {@code seitlich} blendet den Rim aus, wenn
 *       das Licht frontal steht (kein seitlicher Anteil).</li>
 * </ul>
 * <p>Emissive-Masken ({@code rgb · a}) werden unbeleuchtet addiert. {@link #render} ist die CPU-Referenz,
 * {@link #FRAGMENT_SHADER_GLSL} dieselbe Mathematik als GLSL 3.30 und {@link GlPass} der GPU-Pass.</p>
 */
public final class SpriteNormalRimLighting {

    /** Größte Zahl gleichzeitiger Lichter. */
    public static final int MAX_LIGHTS = 4;

    /** Tiefe des Hintergrunds, wenn keine Szenentiefe vorliegt. */
    public static final float FAR_DEPTH = 1000.0f;

    /** Fragment-Shader (Vertex-Shader: {@link HiZPyramid#VERTEX_SHADER_GLSL}). */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uAlbedo;
            uniform sampler2D uNormal;
            uniform sampler2D uEmissive;
            uniform sampler2D uSceneDepth;
            uniform vec2 uSize;
            uniform float uPpu;
            uniform float uSpriteDepth;
            uniform float uAmbient;
            uniform float uRimPower;
            uniform float uRimIntensity;
            uniform float uRimRange;
            uniform int uRimReach;
            uniform int uLightCount;
            uniform vec3 uLightPos[4];
            uniform vec3 uLightColor[4];
            uniform float uLightRadius[4];
            out vec4 fragColor;
            float edgeAt(ivec2 q) {
                ivec2 sz = ivec2(uSize);
                if (q.x < 0 || q.y < 0 || q.x >= sz.x || q.y >= sz.y) {
                    return 1.0;
                }
                if (texelFetch(uAlbedo, q, 0).a > 0.5) {
                    return 0.0;
                }
                float nd = texelFetch(uSceneDepth, q, 0).r;
                return clamp((nd - uSpriteDepth) / uRimRange, 0.0, 1.0);
            }
            void main() {
                ivec2 px = ivec2(gl_FragCoord.xy);
                vec4 a = texelFetch(uAlbedo, px, 0);
                if (a.a <= 0.0) {
                    fragColor = vec4(0.0);
                    return;
                }
                vec3 n = normalize(texelFetch(uNormal, px, 0).rgb * 2.0 - 1.0);
                vec4 e = texelFetch(uEmissive, px, 0);
                vec3 pos = vec3((float(px.x) + 0.5 - uSize.x * 0.5) / uPpu,
                        (uSize.y * 0.5 - (float(px.y) + 0.5)) / uPpu, 0.0);
                vec3 rgb = a.rgb * uAmbient + e.rgb * e.a;
                float rimShape = 0.4 + 0.6 * pow(1.0 - clamp(n.z, 0.0, 1.0), uRimPower);
                for (int i = 0; i < uLightCount; i++) {
                    vec3 toLight = uLightPos[i] - pos;
                    float dist = length(toLight);
                    vec3 l = toLight / max(dist, 1e-6);
                    float x = dist / uLightRadius[i];
                    float att = clamp(1.0 - x * x, 0.0, 1.0);
                    att *= att;
                    rgb += a.rgb * uLightColor[i] * (max(dot(n, l), 0.0) * att);
                    float lat = length(l.xy);
                    float wLat = smoothstep(0.05, 0.5, lat);
                    if (wLat > 0.0 && uRimIntensity > 0.0) {
                        vec2 dir = vec2(l.x, -l.y) / lat;
                        float edge = 0.0;
                        for (int k = 1; k <= uRimReach; k++) {
                            edge = max(edge, edgeAt(ivec2(floor(vec2(px) + dir * float(k) + 0.5))));
                        }
                        rgb += uLightColor[i] * (att * uRimIntensity * edge * wLat * rimShape);
                    }
                }
                fragColor = vec4(rgb, a.a);
            }
            """;

    private SpriteNormalRimLighting() {
    }

    /**
     * Beleuchtungs- und Rim-Parameter.
     *
     * @param ambient      Umgebungslicht-Faktor auf das Albedo
     * @param rimPower     Exponent des Rim-Profils {@code (1 − n·v)^p}
     * @param rimIntensity Rim-Stärke ({@code 0} = aus)
     * @param rimDepthRange Tiefendifferenz in Metern, ab der eine Kante voll als freiliegend gilt
     * @param rimReach     Abtastweite des Rims in Pixeln (= Rim-Breite)
     */
    public record Params(double ambient, double rimPower, double rimIntensity, double rimDepthRange, int rimReach) {

        /**
         * Prüft die Parameter.
         *
         * @throws IllegalArgumentException bei negativen Werten, {@code rimDepthRange ≤ 0} oder {@code rimReach < 1}
         */
        public Params {
            if (ambient < 0.0 || rimPower < 0.0 || rimIntensity < 0.0 || !(rimDepthRange > 0.0) || rimReach < 1) {
                throw new IllegalArgumentException("Ungültige Rim-Parameter");
            }
        }

        /**
         * Liefert Standardwerte.
         *
         * @return Umgebung 0,1, Exponent 3, Stärke 1,5, Tiefenbereich 0,5 m, Reichweite 3 px
         */
        public static Params defaults() {
            return new Params(0.1, 3.0, 1.5, 0.5, 3);
        }

        /**
         * Liefert eine Kopie mit anderer Rim-Stärke.
         *
         * @param intensity neue Stärke
         * @return Kopie
         */
        public Params withRimIntensity(double intensity) {
            return new Params(ambient, rimPower, intensity, rimDepthRange, rimReach);
        }
    }

    /**
     * Punktlicht der 3D-Szene (Weltraum, Sprite-Ebene bei {@code z = 0}).
     *
     * @param position Weltposition
     * @param r        Rotanteil
     * @param g        Grünanteil
     * @param b        Blauanteil
     * @param radius   Einflussradius in Metern
     */
    public record Light(Vec3 position, float r, float g, float b, double radius) {

        /**
         * Prüft den Radius.
         *
         * @throws IllegalArgumentException bei {@code radius ≤ 0}
         */
        public Light {
            Objects.requireNonNull(position, "position");
            if (!(radius > 0.0)) {
                throw new IllegalArgumentException("Radius muss positiv sein");
            }
        }
    }

    /**
     * Sprite mit Albedo-, Normal- und Emissive-Karte (Zeile 0 oben).
     *
     * @param width         Breite in Pixeln
     * @param height        Höhe in Pixeln
     * @param albedo        RGBA, {@code 4·w·h} Floats (Alpha = Silhouette)
     * @param normal        Tangent-Space-Normalen RGB-kodiert {@code 0..1}, {@code 3·w·h} Floats
     * @param emissive      RGBA ({@code rgb} Farbe, {@code a} Maske), {@code 4·w·h} Floats
     * @param pixelsPerUnit Pixel je Weltmeter
     * @param depth         lineare Tiefe des Sprites zur Kamera
     */
    public record Sprite(int width, int height, float[] albedo, float[] normal, float[] emissive,
                         double pixelsPerUnit, double depth) {

        /**
         * Prüft die Feldgrößen.
         *
         * @throws IllegalArgumentException bei unpassenden Längen oder Größen
         */
        public Sprite {
            int n = width * height;
            if (width < 1 || height < 1 || albedo.length != 4 * n || normal.length != 3 * n
                    || emissive.length != 4 * n || !(pixelsPerUnit > 0.0)) {
                throw new IllegalArgumentException("Sprite-Felder passen nicht zur Größe");
            }
        }
    }

    /**
     * Rendert das beleuchtete Sprite (CPU-Referenz).
     *
     * @param sprite     Sprite
     * @param lights     Lichter (höchstens {@value SpriteNormalRimLighting#MAX_LIGHTS})
     * @param sceneDepth Szenentiefe je Pixel ({@code w·h}) oder {@code null} (überall {@link #FAR_DEPTH})
     * @param params     Parameter
     * @return RGBA, {@code 4·w·h} Floats; Alpha ist das Sprite-Alpha, RGB linear und ungeklemmt
     */
    public static float[] render(Sprite sprite, List<Light> lights, float[] sceneDepth, Params params) {
        if (lights.size() > MAX_LIGHTS) {
            throw new IllegalArgumentException("Höchstens " + MAX_LIGHTS + " Lichter");
        }
        int w = sprite.width();
        int h = sprite.height();
        float[] out = new float[4 * w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                shade(sprite, x, y, lights, sceneDepth, params, out);
            }
        }
        return out;
    }

    private static void shade(Sprite s, int x, int y, List<Light> lights, float[] sceneDepth, Params p,
                              float[] out) {
        int w = s.width();
        int i = y * w + x;
        float alpha = s.albedo()[4 * i + 3];
        if (alpha <= 0.0f) {
            return;
        }
        double nx = s.normal()[3 * i] * 2.0 - 1.0;
        double ny = s.normal()[3 * i + 1] * 2.0 - 1.0;
        double nz = s.normal()[3 * i + 2] * 2.0 - 1.0;
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= nl;
        ny /= nl;
        nz /= nl;
        double px = (x + 0.5 - w * 0.5) / s.pixelsPerUnit();
        double py = (s.height() * 0.5 - (y + 0.5)) / s.pixelsPerUnit();
        double[] rgb = new double[3];
        for (int c = 0; c < 3; c++) {
            rgb[c] = s.albedo()[4 * i + c] * p.ambient() + s.emissive()[4 * i + c] * s.emissive()[4 * i + 3];
        }
        double rimShape = 0.4 + 0.6 * Math.pow(1.0 - Math.clamp(nz, 0.0, 1.0), p.rimPower());
        for (Light light : lights) {
            double lx = light.position().x() - px;
            double ly = light.position().y() - py;
            double lz = light.position().z();
            double dist = Math.sqrt(lx * lx + ly * ly + lz * lz);
            double inv = 1.0 / Math.max(dist, 1e-6);
            lx *= inv;
            ly *= inv;
            lz *= inv;
            double q = dist / light.radius();
            double att = Math.clamp(1.0 - q * q, 0.0, 1.0);
            att *= att;
            double ndl = Math.max(nx * lx + ny * ly + nz * lz, 0.0);
            double[] color = {light.r(), light.g(), light.b()};
            double lat = Math.hypot(lx, ly);
            double rim = 0.0;
            double wLat = smoothstep(0.05, 0.5, lat);
            if (wLat > 0.0 && p.rimIntensity() > 0.0) {
                double dx = lx / lat;
                double dy = -ly / lat;
                double edge = 0.0;
                for (int k = 1; k <= p.rimReach(); k++) {
                    int sx = (int) Math.floor(x + dx * k + 0.5);
                    int sy = (int) Math.floor(y + dy * k + 0.5);
                    edge = Math.max(edge, edgeAt(s, sx, sy, sceneDepth, p));
                }
                rim = att * p.rimIntensity() * edge * wLat * rimShape;
            }
            for (int c = 0; c < 3; c++) {
                rgb[c] += s.albedo()[4 * i + c] * color[c] * (ndl * att) + color[c] * rim;
            }
        }
        out[4 * i] = (float) rgb[0];
        out[4 * i + 1] = (float) rgb[1];
        out[4 * i + 2] = (float) rgb[2];
        out[4 * i + 3] = alpha;
    }

    private static double edgeAt(Sprite s, int x, int y, float[] sceneDepth, Params p) {
        if (x < 0 || y < 0 || x >= s.width() || y >= s.height()) {
            return 1.0;
        }
        int i = y * s.width() + x;
        if (s.albedo()[4 * i + 3] > 0.5f) {
            return 0.0;
        }
        double nd = sceneDepth == null ? FAR_DEPTH : sceneDepth[i];
        return Math.clamp((nd - s.depth()) / p.rimDepthRange(), 0.0, 1.0);
    }

    private static double smoothstep(double a, double b, double x) {
        double t = Math.clamp((x - a) / (b - a), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    /** GPU-Pass: beleuchtet ein Sprite in das aktuell gebundene FBO (RGBA32F, Größe des Sprites). */
    public static final class GlPass implements AutoCloseable {

        private final ShaderProgram program = new ShaderProgram(HiZPyramid.VERTEX_SHADER_GLSL,
                FRAGMENT_SHADER_GLSL);
        private final int vao = GL30.glGenVertexArrays();

        /** Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
            // Initialisierung erfolgt in den Feldern.
        }

        /**
         * Zeichnet das Sprite.
         *
         * @param albedoTex   Albedo (RGBA, {@code NEAREST})
         * @param normalTex   Normal-Map (RGB)
         * @param emissiveTex Emissive (RGBA)
         * @param depthTex    Szenentiefe ({@code R32F})
         * @param sprite      Sprite-Metadaten (Größe, Pixel je Meter, Tiefe)
         * @param lights      Lichter (höchstens {@value SpriteNormalRimLighting#MAX_LIGHTS})
         * @param params      Parameter
         */
        public void render(int albedoTex, int normalTex, int emissiveTex, int depthTex, Sprite sprite,
                           List<Light> lights, Params params) {
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glViewport(0, 0, sprite.width(), sprite.height());
            program.bind();
            program.setUniformInt("uAlbedo", 0);
            program.setUniformInt("uNormal", 1);
            program.setUniformInt("uEmissive", 2);
            program.setUniformInt("uSceneDepth", 3);
            program.setUniformVec2("uSize", sprite.width(), sprite.height());
            program.setUniformFloat("uPpu", (float) sprite.pixelsPerUnit());
            program.setUniformFloat("uSpriteDepth", (float) sprite.depth());
            program.setUniformFloat("uAmbient", (float) params.ambient());
            program.setUniformFloat("uRimPower", (float) params.rimPower());
            program.setUniformFloat("uRimIntensity", (float) params.rimIntensity());
            program.setUniformFloat("uRimRange", (float) params.rimDepthRange());
            program.setUniformInt("uRimReach", params.rimReach());
            program.setUniformInt("uLightCount", lights.size());
            float[] pos = new float[3 * MAX_LIGHTS];
            float[] col = new float[3 * MAX_LIGHTS];
            float[] rad = new float[MAX_LIGHTS];
            for (int i = 0; i < lights.size(); i++) {
                Light l = lights.get(i);
                pos[3 * i] = (float) l.position().x();
                pos[3 * i + 1] = (float) l.position().y();
                pos[3 * i + 2] = (float) l.position().z();
                col[3 * i] = l.r();
                col[3 * i + 1] = l.g();
                col[3 * i + 2] = l.b();
                rad[i] = (float) l.radius();
            }
            GL20.glUniform3fv(program.getUniformLocation("uLightPos"), pos);
            GL20.glUniform3fv(program.getUniformLocation("uLightColor"), col);
            GL20.glUniform1fv(program.getUniformLocation("uLightRadius"), rad);
            int[] textures = {albedoTex, normalTex, emissiveTex, depthTex};
            for (int i = 0; i < textures.length; i++) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i]);
            }
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            program.unbind();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
        }

        @Override
        public void close() {
            program.dispose();
            GL30.glDeleteVertexArrays(vao);
        }
    }
}
