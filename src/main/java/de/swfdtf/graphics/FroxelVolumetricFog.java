package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.List;

/**
 * Froxel-basiertes Volumetric-Fog-Raymarching mit temporaler Reprojektion ({@code #1634}).
 *
 * <p>Das Sichtvolumen wird in ein {@value #GRID_X}×{@value #GRID_Y}×{@value #GRID_Z}-Froxel-Gitter zerlegt
 * (Bildschirm-x/y, exponentiell verteilte Tiefenscheiben zwischen {@code near} und {@code far}). Je Frame laufen drei
 * Schritte:</p>
 * <ol>
 *   <li><b>Inject:</b> je Froxel wird die gestreute Strahldichte {@code σs·Σ Lᵢ·HG(cosθ, g)} aus Direkt-, Punkt- und
 *       Spotlichtern berechnet (Henyey-Greenstein-Phasenfunktion, {@link #henyeyGreenstein}). Die Abtastposition wird
 *       pro Frame per Halton-Jitter verschoben; das Ergebnis wird mit dem per Kamerabewegung reprojizierten Vorframe
 *       exponentiell gemittelt (Temporal-EMA).</li>
 *   <li><b>Integrate:</b> je Bildschirmspalte wird von vorn nach hinten integriert
 *       ({@code S·(1−e^{−σt·dl})/σt}, Transmission {@code T}); Ergebnis je Scheibe = Streuung und Transmission bis
 *       zur Scheibenmitte.</li>
 *   <li><b>Composite:</b> trilineares Auslesen bei der Szenentiefe: {@code Farbe·T + Streuung}.</li>
 * </ol>
 *
 * <p>Die statischen Methoden sind die CPU-Referenz; {@link GlPass} führt dieselben Schritte in OpenGL 4.1 aus
 * (geschichtetes Rendern in 3D-Texturen per Geometry-Shader, {@code RGBA16F}).</p>
 */
public final class FroxelVolumetricFog {

    /** Froxel in Bildschirm-x-Richtung. */
    public static final int GRID_X = 160;

    /** Froxel in Bildschirm-y-Richtung. */
    public static final int GRID_Y = 90;

    /** Tiefenscheiben. */
    public static final int GRID_Z = 64;

    /** Maximale Anzahl Punktlichter. */
    public static final int MAX_POINT_LIGHTS = 4;

    /** Maximale Anzahl Spotlichter. */
    public static final int MAX_SPOT_LIGHTS = 4;

    /** Scheiben, die ein Integrations-Durchlauf berechnet (Ausgabepuffer 0..6, Puffer 7 trägt den Carry). */
    public static final int SLICES_PER_PASS = 7;

    private static final String VERTEX_GLSL = """
            #version 330 core
            flat out int vSlice;
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                vSlice = gl_InstanceID;
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String GEOMETRY_GLSL = """
            #version 330 core
            layout(triangles) in;
            layout(triangle_strip, max_vertices = 3) out;
            flat in int vSlice[];
            flat out int gSlice;
            void main() {
                for (int i = 0; i < 3; ++i) {
                    gl_Position = gl_in[i].gl_Position;
                    gl_Layer = vSlice[0];
                    gSlice = vSlice[0];
                    EmitVertex();
                }
                EndPrimitive();
            }
            """;

    private static final String FULLSCREEN_VERTEX_GLSL = """
            #version 330 core
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /** GLSL-330-Fragment-Shader des Inject-Schritts (Licht, HG-Phase, Jitter, Temporal-EMA). */
    public static final String INJECT_FRAGMENT_GLSL = """
            #version 330 core
            const vec3 GRID = vec3(160.0, 90.0, 64.0);
            const float PI = 3.14159265358979;
            uniform sampler3D uHistory;
            uniform vec3 uCamPos;
            uniform vec3 uCamFwd;
            uniform vec3 uCamRight;
            uniform vec3 uCamUp;
            uniform vec2 uTanHalf;
            uniform vec3 uPrevPos;
            uniform vec3 uPrevFwd;
            uniform vec3 uPrevRight;
            uniform vec3 uPrevUp;
            uniform vec2 uPrevTanHalf;
            uniform float uNear;
            uniform float uFar;
            uniform float uAlpha;
            uniform vec3 uJitter;
            uniform int uNoise;
            uniform float uSigmaT;
            uniform float uAlbedo;
            uniform float uG;
            uniform vec4 uDirToLight;
            uniform vec4 uDirColor;
            uniform int uPointCount;
            uniform vec4 uPointPos[4];
            uniform vec4 uPointColor[4];
            uniform int uSpotCount;
            uniform vec4 uSpotPos[4];
            uniform vec4 uSpotDir[4];
            uniform vec4 uSpotColor[4];
            uniform int uShadowSpot;
            uniform sampler2DShadow uSpotShadow;
            uniform mat4 uSpotShadowMatrix;
            uniform int uFogCount;
            uniform mat4 uFogWorldToLocal[4];
            uniform vec4 uFogHalf[4];
            uniform float uFogDensity[4];
            flat in int gSlice;
            out vec4 fragColor;
            float hg(float c, float g) {
                float d = 1.0 + g * g - 2.0 * g * c;
                return (1.0 - g * g) / (4.0 * PI * d * sqrt(d) );
            }
            float window(float d, float r) {
                float q = clamp(1.0 - pow(d / r, 4.0), 0.0, 1.0);
                return q * q / (1.0 + d * d);
            }
            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
            }
            void main() {
                vec3 base = vec3(floor(gl_FragCoord.xy), float(gSlice));
                vec3 f = base + 0.5 + uJitter;
                if (uNoise != 0) {
                    f.z += hash(gl_FragCoord.xy + vec2(float(gSlice) * 0.37, uJitter.z * 91.0)) - 0.5;
                }
                vec2 ndc = f.xy / GRID.xy * 2.0 - 1.0;
                float z = uNear * pow(uFar / uNear, f.z / GRID.z);
                vec3 dirRaw = uCamFwd + uCamRight * (ndc.x * uTanHalf.x) + uCamUp * (ndc.y * uTanHalf.y);
                vec3 p = uCamPos + dirRaw * z;
                vec3 v = normalize(dirRaw);
                vec3 radiance = vec3(0.0);
                radiance += uDirColor.rgb * hg(dot(uDirToLight.xyz, v), uG);
                for (int i = 0; i < uPointCount; ++i) {
                    vec3 l = uPointPos[i].xyz - p;
                    float d = length(l);
                    radiance += uPointColor[i].rgb * window(d, uPointPos[i].w) * hg(dot(l / d, v), uG);
                }
                for (int i = 0; i < uSpotCount; ++i) {
                    vec3 l = uSpotPos[i].xyz - p;
                    float d = length(l);
                    vec3 ln = l / d;
                    float cone = smoothstep(uSpotDir[i].w, uSpotColor[i].w, dot(-ln, uSpotDir[i].xyz));
                    if (uShadowSpot == i + 1) {
                        vec4 sc = uSpotShadowMatrix * vec4(p, 1.0);
                        if (sc.w > 0.0) {
                            cone *= textureLod(uSpotShadow, sc.xyz / sc.w * 0.5 + 0.5, 0.0);
                        }
                    }
                    radiance += uSpotColor[i].rgb * window(d, uSpotPos[i].w) * cone * hg(dot(ln, v), uG);
                }
                float sigma = uSigmaT;
                for (int i = 0; i < uFogCount; ++i) {
                    vec3 q = uFogHalf[i].xyz - abs((uFogWorldToLocal[i] * vec4(p, 1.0)).xyz);
                    float inside = min(q.x, min(q.y, q.z));
                    if (inside > 0.0) {
                        sigma += uFogDensity[i] * smoothstep(0.0, uFogHalf[i].w, inside);
                    }
                }
                vec4 cur = vec4(radiance * sigma * uAlbedo, sigma);
                float valid = 0.0;
                vec3 uvw = vec3(0.0);
                if (uAlpha > 0.0) {
                    vec3 c = base + 0.5;
                    vec2 cn = c.xy / GRID.xy * 2.0 - 1.0;
                    float cz = uNear * pow(uFar / uNear, c.z / GRID.z);
                    vec3 center = uCamPos + (uCamFwd + uCamRight * (cn.x * uTanHalf.x)
                            + uCamUp * (cn.y * uTanHalf.y)) * cz;
                    vec3 rel = center - uPrevPos;
                    float pz = dot(rel, uPrevFwd);
                    if (pz > uNear * 0.5) {
                        vec2 pn = vec2(dot(rel, uPrevRight) / (pz * uPrevTanHalf.x),
                                dot(rel, uPrevUp) / (pz * uPrevTanHalf.y));
                        uvw = vec3(pn * 0.5 + 0.5, log(pz / uNear) / log(uFar / uNear));
                        if (all(greaterThanEqual(uvw, vec3(0.0))) && all(lessThanEqual(uvw, vec3(1.0)))) {
                            valid = 1.0;
                        }
                    }
                }
                vec4 hist = valid > 0.0 ? textureLod(uHistory, uvw, 0.0) : cur;
                fragColor = mix(cur, hist, uAlpha * valid);
            }
            """;

    /**
     * GLSL-330-Fragment-Shader des Integrations-Schritts (Front-to-back je Bildschirmspalte). Ein Durchlauf bearbeitet
     * {@value #SLICES_PER_PASS} Scheiben (ein Ausgabepuffer je Scheibe) und reicht Streuung und Transmission am Ende
     * der letzten Scheibe als „Carry“ an den nächsten Durchlauf weiter.
     */
    public static final String INTEGRATE_FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler3D uInject;
            uniform sampler2D uCarry;
            uniform vec2 uTanHalf;
            uniform float uNear;
            uniform float uFar;
            uniform int uStart;
            layout(location = 0) out vec4 outSlice[7];
            layout(location = 7) out vec4 outCarry;
            void main() {
                ivec2 xy = ivec2(gl_FragCoord.xy);
                vec2 ndc = (vec2(xy) + 0.5) / vec2(160.0, 90.0) * 2.0 - 1.0;
                float rs = length(vec3(ndc * uTanHalf, 1.0));
                float stepLog = log(uFar / uNear) / 64.0;
                vec4 state = uStart == 0 ? vec4(0.0, 0.0, 0.0, 1.0) : texelFetch(uCarry, xy, 0);
                for (int i = 0; i < 7; ++i) {
                    int k = uStart + i;
                    if (k >= 64) {
                        outSlice[i] = vec4(0.0);
                        continue;
                    }
                    float z0 = uNear * exp(stepLog * float(k));
                    float zc = uNear * exp(stepLog * (float(k) + 0.5));
                    float z1 = uNear * exp(stepLog * float(k + 1));
                    vec4 s = texelFetch(uInject, ivec3(xy, k), 0);
                    float trHalf = exp(-s.a * (zc - z0) * rs);
                    float trFull = exp(-s.a * (z1 - z0) * rs);
                    float inv = s.a > 1e-6 ? 1.0 / s.a : 0.0;
                    vec3 half3 = s.a > 1e-6 ? s.rgb * (1.0 - trHalf) * inv : s.rgb * (zc - z0) * rs;
                    vec3 full3 = s.a > 1e-6 ? s.rgb * (1.0 - trFull) * inv : s.rgb * (z1 - z0) * rs;
                    outSlice[i] = vec4(state.rgb + state.a * half3, state.a * trHalf);
                    state = vec4(state.rgb + state.a * full3, state.a * trFull);
                }
                outCarry = state;
            }
            """;

    /** GLSL-330-Fragment-Shader des Composite-Schritts (trilineares Auslesen bei der Szenentiefe). */
    public static final String COMPOSITE_FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler3D uAccum;
            uniform vec2 uViewport;
            uniform float uNear;
            uniform float uFar;
            uniform float uSceneDepth;
            uniform vec3 uSceneColor;
            uniform float uDither;
            out vec4 fragColor;
            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
            }
            void main() {
                vec2 uv = gl_FragCoord.xy / uViewport;
                float w = clamp(log(uSceneDepth / uNear) / log(uFar / uNear), 0.0, 1.0);
                w += (hash(gl_FragCoord.xy) - 0.5) / 64.0 * uDither;
                vec4 a = texture(uAccum, vec3(uv, clamp(w, 0.0, 1.0)));
                fragColor = vec4(uSceneColor * a.a + a.rgb, 1.0);
            }
            """;

    private FroxelVolumetricFog() {
    }

    /**
     * Kamera des Froxel-Gitters (perspektivisch).
     *
     * @param position  Kameraposition
     * @param forward   Blickrichtung (normiert)
     * @param right     Rechtsachse (normiert)
     * @param up        Hochachse (normiert)
     * @param tanHalfX  Tangens des halben horizontalen Sichtfelds
     * @param tanHalfY  Tangens des halben vertikalen Sichtfelds
     * @param near      Near-Tiefe (erste Scheibenkante)
     * @param far       Far-Tiefe (letzte Scheibenkante)
     */
    public record Camera(Vec3 position, Vec3 forward, Vec3 right, Vec3 up, double tanHalfX, double tanHalfY,
                         double near, double far) {

        /**
         * Erzeugt eine Kamera mit Blick von {@code eye} auf {@code target}.
         *
         * @param eye     Position
         * @param target  Blickziel
         * @param fovYDeg vertikales Sichtfeld in Grad
         * @param aspect  Seitenverhältnis
         * @param near    Near-Tiefe
         * @param far     Far-Tiefe
         * @return Kamera
         */
        public static Camera lookAt(Vec3 eye, Vec3 target, double fovYDeg, double aspect, double near, double far) {
            Vec3 forward = target.sub(eye).normalize();
            Vec3 right = forward.cross(Vec3.UNIT_Y).normalize();
            Vec3 up = right.cross(forward).normalize();
            double tanY = Math.tan(Math.toRadians(fovYDeg) * 0.5);
            return new Camera(eye, forward, right, up, tanY * aspect, tanY, near, far);
        }
    }

    /**
     * Streuendes Medium.
     *
     * @param sigmaT Extinktionskoeffizient je Meter
     * @param albedo Anteil der Extinktion, der gestreut wird ({@code 0..1})
     * @param g      Henyey-Greenstein-Anisotropie ({@code -1..1}, positiv = vorwärts)
     */
    public record Medium(double sigmaT, double albedo, double g) {
    }

    /**
     * Richtungslicht.
     *
     * @param toLight Richtung zum Licht (normiert)
     * @param color   Strahldichte (RGB)
     */
    public record DirectionalLight(Vec3 toLight, Vec3 color) {
    }

    /**
     * Punktlicht.
     *
     * @param position Position
     * @param color    Intensität (RGB)
     * @param range    Reichweite (Fensterfunktion)
     */
    public record PointLight(Vec3 position, Vec3 color, double range) {
    }

    /**
     * Spotlicht.
     *
     * @param position Position
     * @param direction Zielrichtung des Kegels (normiert)
     * @param color    Intensität (RGB)
     * @param range    Reichweite
     * @param cosInner Kosinus des inneren Kegelwinkels (volle Helligkeit)
     * @param cosOuter Kosinus des äußeren Kegelwinkels (Helligkeit 0)
     */
    public record SpotLight(Vec3 position, Vec3 direction, Vec3 color, double range, double cosInner,
                            double cosOuter) {
    }

    /**
     * Alle Lichter einer Szene.
     *
     * @param directional Richtungslicht oder {@code null}
     * @param points      Punktlichter (höchstens {@value #MAX_POINT_LIGHTS})
     * @param spots       Spotlichter (höchstens {@value #MAX_SPOT_LIGHTS})
     */
    public record Lights(DirectionalLight directional, List<PointLight> points, List<SpotLight> spots) {
    }

    /**
     * Henyey-Greenstein-Phasenfunktion (über die Kugel auf 1 normiert).
     *
     * @param cosTheta Kosinus des Streuwinkels zwischen Lichtrichtung zum Licht und Blickrichtung
     * @param g        Anisotropie
     * @return Phasenwert je Steradiant
     */
    public static double henyeyGreenstein(double cosTheta, double g) {
        double d = 1.0 + g * g - 2.0 * g * cosTheta;
        return (1.0 - g * g) / (4.0 * Math.PI * d * Math.sqrt(d));
    }

    /**
     * Berechnet die View-Tiefe einer (gebrochenen) Scheibenkante: {@code near·(far/near)^(k/Z)}.
     *
     * @param cam  Kamera
     * @param slice gebrochener Scheibenindex (Zentrum der Scheibe {@code i} ist {@code i + 0.5})
     * @return View-Tiefe
     */
    public static double sliceDepth(Camera cam, double slice) {
        return cam.near() * Math.pow(cam.far() / cam.near(), slice / GRID_Z);
    }

    /**
     * Rechnet eine View-Tiefe in den gebrochenen Scheibenindex um.
     *
     * @param cam   Kamera
     * @param depth View-Tiefe
     * @return gebrochener Scheibenindex
     */
    public static double sliceOf(Camera cam, double depth) {
        return GRID_Z * Math.log(depth / cam.near()) / Math.log(cam.far() / cam.near());
    }

    /**
     * Berechnet die Weltposition eines (gebrochenen) Froxel-Koordinatentripels.
     *
     * @param cam Kamera
     * @param fx  Froxel-x (Zentrum von Froxel {@code i} ist {@code i + 0.5})
     * @param fy  Froxel-y
     * @param fz  Froxel-z
     * @return Weltposition
     */
    public static Vec3 froxelWorld(Camera cam, double fx, double fy, double fz) {
        double nx = fx / GRID_X * 2.0 - 1.0;
        double ny = fy / GRID_Y * 2.0 - 1.0;
        double z = sliceDepth(cam, fz);
        return cam.position().addScaled(cam.forward(), z).addScaled(cam.right(), nx * cam.tanHalfX() * z)
                .addScaled(cam.up(), ny * cam.tanHalfY() * z);
    }

    /**
     * Projiziert eine Weltposition auf gebrochene Froxel-Koordinaten.
     *
     * @param cam Kamera
     * @param p   Weltposition
     * @return {@code {fx, fy, fz}} oder {@code null}, wenn der Punkt hinter der halben Near-Ebene liegt
     */
    public static double[] project(Camera cam, Vec3 p) {
        Vec3 rel = p.sub(cam.position());
        double z = rel.dot(cam.forward());
        if (z <= cam.near() * 0.5) {
            return null;
        }
        double nx = rel.dot(cam.right()) / (z * cam.tanHalfX());
        double ny = rel.dot(cam.up()) / (z * cam.tanHalfY());
        return new double[]{(nx * 0.5 + 0.5) * GRID_X, (ny * 0.5 + 0.5) * GRID_Y, sliceOf(cam, z)};
    }

    /**
     * Berechnet die Jitter-Verschiebung eines Frames in Froxel-Einheiten (Halton 2, 3, 5).
     *
     * @param frame Bildzähler
     * @return {@code {jx, jy, jz}} jeweils in {@code (-0.5, 0.5)}
     */
    public static double[] jitter(int frame) {
        int i = Math.floorMod(frame, 64) + 1;
        return new double[]{TemporalAntiAliasing.halton(i, 2) - 0.5, TemporalAntiAliasing.halton(i, 3) - 0.5,
                TemporalAntiAliasing.halton(i, 5) - 0.5};
    }

    /**
     * Berechnet die gestreute Strahldichte {@code σs·Σ Lᵢ·Phase} an einem Punkt.
     *
     * @param medium Medium
     * @param lights Lichter
     * @param p      Weltposition
     * @param view   normierte Blickrichtung (von der Kamera zum Punkt)
     * @return RGB-Strahldichte je Meter
     */
    public static double[] inscatter(Medium medium, Lights lights, Vec3 p, Vec3 view) {
        double r = 0.0;
        double g = 0.0;
        double b = 0.0;
        double g0 = medium.g();
        if (lights.directional() != null) {
            double ph = henyeyGreenstein(lights.directional().toLight().dot(view), g0);
            r += lights.directional().color().x() * ph;
            g += lights.directional().color().y() * ph;
            b += lights.directional().color().z() * ph;
        }
        for (PointLight l : lights.points()) {
            Vec3 d = l.position().sub(p);
            double dist = d.length();
            double w = window(dist, l.range()) * henyeyGreenstein(d.scale(1.0 / dist).dot(view), g0);
            r += l.color().x() * w;
            g += l.color().y() * w;
            b += l.color().z() * w;
        }
        for (SpotLight l : lights.spots()) {
            Vec3 d = l.position().sub(p);
            double dist = d.length();
            Vec3 ln = d.scale(1.0 / dist);
            double cone = smoothstep(l.cosOuter(), l.cosInner(), ln.negate().dot(l.direction()));
            double w = window(dist, l.range()) * cone * henyeyGreenstein(ln.dot(view), g0);
            r += l.color().x() * w;
            g += l.color().y() * w;
            b += l.color().z() * w;
        }
        double k = medium.sigmaT() * medium.albedo();
        return new double[]{r * k, g * k, b * k};
    }

    private static double window(double d, double range) {
        double q = Math.min(Math.max(1.0 - Math.pow(d / range, 4.0), 0.0), 1.0);
        return q * q / (1.0 + d * d);
    }

    private static double smoothstep(double e0, double e1, double x) {
        double t = Math.min(Math.max((x - e0) / (e1 - e0), 0.0), 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * Inject-Schritt auf der CPU (ohne Temporal-EMA).
     *
     * @param cam    Kamera
     * @param medium Medium
     * @param lights Lichter
     * @param jitter Jitter in Froxel-Einheiten ({@code {jx, jy, jz}})
     * @return {@code GRID_Z·GRID_Y·GRID_X·4} Floats ({@code σs·L} als RGB, {@code σt} als Alpha), Scheibe-major
     */
    public static float[] inject(Camera cam, Medium medium, Lights lights, double[] jitter) {
        float[] out = new float[GRID_X * GRID_Y * GRID_Z * 4];
        for (int z = 0; z < GRID_Z; z++) {
            for (int y = 0; y < GRID_Y; y++) {
                for (int x = 0; x < GRID_X; x++) {
                    double fx = x + 0.5 + jitter[0];
                    double fy = y + 0.5 + jitter[1];
                    double fz = z + 0.5 + jitter[2];
                    Vec3 p = froxelWorld(cam, fx, fy, fz);
                    Vec3 view = p.sub(cam.position()).normalize();
                    double[] s = inscatter(medium, lights, p, view);
                    int i = ((z * GRID_Y + y) * GRID_X + x) * 4;
                    out[i] = (float) s[0];
                    out[i + 1] = (float) s[1];
                    out[i + 2] = (float) s[2];
                    out[i + 3] = (float) medium.sigmaT();
                }
            }
        }
        return out;
    }

    /**
     * Temporal-EMA auf der CPU: mischt {@code current} mit dem auf die aktuelle Kamera reprojizierten Vorframe.
     * Punkte, die im Vorframe außerhalb des Gitters lagen, behalten den aktuellen Wert.
     *
     * @param current  Inject-Ergebnis dieses Frames
     * @param history  EMA-Ergebnis des Vorframes
     * @param cam      aktuelle Kamera
     * @param prevCam  Kamera des Vorframes
     * @param alpha    Historiengewicht {@code 0..1}
     * @return gemischtes Volumen
     */
    public static float[] temporal(float[] current, float[] history, Camera cam, Camera prevCam, double alpha) {
        float[] out = current.clone();
        for (int z = 0; z < GRID_Z; z++) {
            for (int y = 0; y < GRID_Y; y++) {
                for (int x = 0; x < GRID_X; x++) {
                    Vec3 p = froxelWorld(cam, x + 0.5, y + 0.5, z + 0.5);
                    double[] f = project(prevCam, p);
                    if (f == null || f[0] < 0 || f[0] > GRID_X || f[1] < 0 || f[1] > GRID_Y || f[2] < 0
                            || f[2] > GRID_Z) {
                        continue;
                    }
                    double[] h = trilinear(history, f[0], f[1], f[2]);
                    int i = ((z * GRID_Y + y) * GRID_X + x) * 4;
                    for (int c = 0; c < 4; c++) {
                        out[i + c] = (float) (current[i + c] + (h[c] - current[i + c]) * alpha);
                    }
                }
            }
        }
        return out;
    }

    /**
     * Trilineare Abtastung wie {@code GL_LINEAR} mit Klemmung am Rand.
     *
     * @param volume Volumen (RGBA, Scheibe-major)
     * @param fx     Froxel-x (gebrochen, Zentrum = {@code i + 0.5})
     * @param fy     Froxel-y
     * @param fz     Froxel-z
     * @return RGBA
     */
    public static double[] trilinear(float[] volume, double fx, double fy, double fz) {
        double x = Math.min(Math.max(fx - 0.5, 0.0), GRID_X - 1.0);
        double y = Math.min(Math.max(fy - 0.5, 0.0), GRID_Y - 1.0);
        double z = Math.min(Math.max(fz - 0.5, 0.0), GRID_Z - 1.0);
        int x0 = (int) x;
        int y0 = (int) y;
        int z0 = (int) z;
        int x1 = Math.min(x0 + 1, GRID_X - 1);
        int y1 = Math.min(y0 + 1, GRID_Y - 1);
        int z1 = Math.min(z0 + 1, GRID_Z - 1);
        double tx = x - x0;
        double ty = y - y0;
        double tz = z - z0;
        double[] out = new double[4];
        for (int c = 0; c < 4; c++) {
            double c00 = lerp(at(volume, x0, y0, z0, c), at(volume, x1, y0, z0, c), tx);
            double c10 = lerp(at(volume, x0, y1, z0, c), at(volume, x1, y1, z0, c), tx);
            double c01 = lerp(at(volume, x0, y0, z1, c), at(volume, x1, y0, z1, c), tx);
            double c11 = lerp(at(volume, x0, y1, z1, c), at(volume, x1, y1, z1, c), tx);
            out[c] = lerp(lerp(c00, c10, ty), lerp(c01, c11, ty), tz);
        }
        return out;
    }

    private static double at(float[] v, int x, int y, int z, int c) {
        return v[((z * GRID_Y + y) * GRID_X + x) * 4 + c];
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /**
     * Integrations-Schritt auf der CPU (gleiche Formel wie der Shader).
     *
     * @param injected Inject-Volumen
     * @param cam      Kamera
     * @return {@code RGBA}-Volumen: Streuung bis zur Scheibenmitte (RGB) und Transmission (A)
     */
    public static float[] integrate(float[] injected, Camera cam) {
        float[] out = new float[injected.length];
        double stepLog = Math.log(cam.far() / cam.near()) / GRID_Z;
        for (int y = 0; y < GRID_Y; y++) {
            for (int x = 0; x < GRID_X; x++) {
                double nx = (x + 0.5) / GRID_X * 2.0 - 1.0;
                double ny = (y + 0.5) / GRID_Y * 2.0 - 1.0;
                double rs = Math.sqrt(1.0 + nx * nx * cam.tanHalfX() * cam.tanHalfX()
                        + ny * ny * cam.tanHalfY() * cam.tanHalfY());
                double r = 0.0;
                double g = 0.0;
                double b = 0.0;
                double trans = 1.0;
                for (int k = 0; k < GRID_Z; k++) {
                    double z0 = cam.near() * Math.exp(stepLog * k);
                    double z1 = cam.near() * Math.exp(stepLog * (k + 0.5));
                    double zEnd = cam.near() * Math.exp(stepLog * (k + 1.0));
                    int i = ((k * GRID_Y + y) * GRID_X + x) * 4;
                    double st = injected[i + 3];
                    // Ausgabe der Scheibe k: Integral bis zur Mitte; Akkumulator läuft bis zum Scheibenende weiter.
                    double dlHalf = (z1 - z0) * rs;
                    double trHalf = Math.exp(-st * dlHalf);
                    double scale = st > 1e-6 ? (1.0 - trHalf) / st : dlHalf;
                    int o = ((k * GRID_Y + y) * GRID_X + x) * 4;
                    out[o] = (float) (r + trans * injected[i] * scale);
                    out[o + 1] = (float) (g + trans * injected[i + 1] * scale);
                    out[o + 2] = (float) (b + trans * injected[i + 2] * scale);
                    out[o + 3] = (float) (trans * trHalf);
                    double dl = (zEnd - z0) * rs;
                    double tr = Math.exp(-st * dl);
                    double full = st > 1e-6 ? (1.0 - tr) / st : dl;
                    r += trans * injected[i] * full;
                    g += trans * injected[i + 1] * full;
                    b += trans * injected[i + 2] * full;
                    trans *= tr;
                }
            }
        }
        return out;
    }

    /**
     * Referenz-Raymarching ohne Gitter: integriert Streuung und Transmission entlang eines Bildschirmstrahls bis zu
     * einer Szenentiefe mit sehr feiner Schrittweite.
     *
     * @param cam    Kamera
     * @param medium Medium
     * @param lights Lichter
     * @param ndcX   Bildschirm-x in {@code [-1, 1]}
     * @param ndcY   Bildschirm-y in {@code [-1, 1]}
     * @param depth  Szenentiefe (View-Z)
     * @param steps  Anzahl der Schritte
     * @return {@code {r, g, b, Transmission}}
     */
    public static double[] referenceRay(Camera cam, Medium medium, Lights lights, double ndcX, double ndcY,
                                        double depth, int steps) {
        Vec3 dir = cam.forward().addScaled(cam.right(), ndcX * cam.tanHalfX())
                .addScaled(cam.up(), ndcY * cam.tanHalfY());
        double rs = dir.length();
        Vec3 view = dir.normalize();
        double r = 0.0;
        double g = 0.0;
        double b = 0.0;
        double trans = 1.0;
        double zStart = cam.near();
        double dz = (depth - zStart) / steps;
        double dl = dz * rs;
        double tr = Math.exp(-medium.sigmaT() * dl);
        double scale = (1.0 - tr) / medium.sigmaT();
        for (int i = 0; i < steps; i++) {
            Vec3 p = cam.position().addScaled(dir, zStart + (i + 0.5) * dz);
            double[] s = inscatter(medium, lights, p, view);
            r += trans * s[0] * scale;
            g += trans * s[1] * scale;
            b += trans * s[2] * scale;
            trans *= tr;
        }
        return new double[]{r, g, b, trans};
    }

    /** GPU-Ausführung (verlangt einen aktuellen OpenGL-4.1-Kontext): drei Pässe in {@code RGBA16F}-3D-Texturen. */
    public static final class GlPass implements AutoCloseable {

        private final int injectProgram;
        private final int integrateProgram;
        private final ShaderProgram compositeProgram;
        private final int[] injectTex = new int[2];
        private final int[] injectFbo = new int[2];
        private final int accumTex;
        private final int accumFbo;
        private final int[] carryTex = new int[2];
        private final int vao = GL30.glGenVertexArrays();
        private int current;
        private boolean historyValid;
        private Camera previous;
        private int shadowSpot;
        private int shadowTexture;
        private float[] shadowMatrix = new float[16];
        private List<LocalFogVolume> volumes = List.of();

        /**
         * Verbindet ein Spotlicht mit seiner Shadow-Map ({@code #1674}).
         *
         * @param spotIndex     Index in {@link Lights#spots()} oder {@code -1} zum Abschalten
         * @param depthTexture  Tiefentextur aus Sicht des Spots
         * @param worldToShadow spaltenweise View-Projection-Matrix des Spots
         */
        public void setSpotShadow(int spotIndex, int depthTexture, float[] worldToShadow) {
            shadowSpot = spotIndex + 1;
            shadowTexture = depthTexture;
            shadowMatrix = worldToShadow.clone();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTexture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_MODE, GL30.GL_COMPARE_REF_TO_TEXTURE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_FUNC, GL11.GL_LEQUAL);
        }

        /**
         * Setzt lokale Bodennebel-Volumen ({@code #1675}, höchstens 4).
         *
         * @param localVolumes Volumen
         */
        public void setLocalVolumes(List<LocalFogVolume> localVolumes) {
            if (localVolumes.size() > 4) {
                throw new IllegalArgumentException("Höchstens 4 Nebelvolumen");
            }
            this.volumes = List.copyOf(localVolumes);
        }

        /** Legt Shader, 3D-Texturen und geschichtete Framebuffer an. */
        public GlPass() {
            injectProgram = layered(INJECT_FRAGMENT_GLSL);
            integrateProgram = plain(INTEGRATE_FRAGMENT_GLSL);
            compositeProgram = new ShaderProgram(FULLSCREEN_VERTEX_GLSL, COMPOSITE_FRAGMENT_GLSL);
            for (int i = 0; i < 2; i++) {
                injectTex[i] = volume();
                injectFbo[i] = layeredFbo(injectTex[i]);
            }
            accumTex = volume();
            accumFbo = GL30.glGenFramebuffers();
            for (int i = 0; i < 2; i++) {
                carryTex[i] = GL11.glGenTextures();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, carryTex[i]);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, GRID_X, GRID_Y, 0, GL11.GL_RGBA,
                        GL11.GL_FLOAT, (FloatBuffer) null);
            }
        }

        /** Kompiliert Vertex- und Fragment-Shader mit Vollbild-Dreieck (ohne Schichtung). */
        private static int plain(String fragment) {
            int vs = stage(GL20.GL_VERTEX_SHADER, FULLSCREEN_VERTEX_GLSL);
            int fs = stage(GL20.GL_FRAGMENT_SHADER, fragment);
            int program = GL20.glCreateProgram();
            GL20.glAttachShader(program, vs);
            GL20.glAttachShader(program, fs);
            GL20.glLinkProgram(program);
            if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                throw new IllegalStateException("Froxel-Programm: " + GL20.glGetProgramInfoLog(program));
            }
            GL20.glDeleteShader(vs);
            GL20.glDeleteShader(fs);
            return program;
        }

        /** Kompiliert Vertex-, Geometry- und Fragment-Shader (geschichtetes Rendern per {@code gl_Layer}). */
        private static int layered(String fragment) {
            int vs = stage(GL20.GL_VERTEX_SHADER, VERTEX_GLSL);
            int gs = stage(GL32.GL_GEOMETRY_SHADER, GEOMETRY_GLSL);
            int fs = stage(GL20.GL_FRAGMENT_SHADER, fragment);
            int program = GL20.glCreateProgram();
            GL20.glAttachShader(program, vs);
            GL20.glAttachShader(program, gs);
            GL20.glAttachShader(program, fs);
            GL20.glLinkProgram(program);
            if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                throw new IllegalStateException("Froxel-Programm: " + GL20.glGetProgramInfoLog(program));
            }
            GL20.glDeleteShader(vs);
            GL20.glDeleteShader(gs);
            GL20.glDeleteShader(fs);
            return program;
        }

        private static int stage(int type, String source) {
            int id = GL20.glCreateShader(type);
            GL20.glShaderSource(id, source);
            GL20.glCompileShader(id);
            if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
                throw new IllegalStateException("Froxel-Shader: " + GL20.glGetShaderInfoLog(id));
            }
            return id;
        }

        private static int volume() {
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, tex);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL12.GL_TEXTURE_WRAP_R, GL12.GL_CLAMP_TO_EDGE);
            GL12.glTexImage3D(GL12.GL_TEXTURE_3D, 0, GL30.GL_RGBA16F, GRID_X, GRID_Y, GRID_Z, 0, GL11.GL_RGBA,
                    GL11.GL_FLOAT, (FloatBuffer) null);
            return tex;
        }

        private static int layeredFbo(int tex) {
            int fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL32.glFramebufferTexture(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, tex, 0);
            int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
                throw new IllegalStateException("Layered-FBO unvollständig: " + status);
            }
            return fbo;
        }

        /**
         * Inject-Pass mit Temporal-EMA. Das Historiengewicht wird nur genutzt, wenn bereits ein Vorframe existiert.
         *
         * @param cam    aktuelle Kamera
         * @param medium Medium
         * @param lights Lichter
         * @param jitter Jitter in Froxel-Einheiten
         * @param noise  {@code true} für zusätzliches Rauschen je Froxel (verteilt Bandenbildung, per EMA geglättet)
         * @param alpha  Historiengewicht {@code 0..1} (0 = keine temporale Glättung)
         */
        public void inject(Camera cam, Medium medium, Lights lights, double[] jitter, boolean noise, double alpha) {
            int history = 1 - current;
            current = history;
            int target = current;
            int source = 1 - current;
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, injectFbo[target]);
            GL11.glViewport(0, 0, GRID_X, GRID_Y);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            int prog = injectProgram;
            GL20.glUseProgram(prog);
            uniform3(prog, "uCamPos", cam.position());
            uniform3(prog, "uCamFwd", cam.forward());
            uniform3(prog, "uCamRight", cam.right());
            uniform3(prog, "uCamUp", cam.up());
            GL20.glUniform2f(loc(prog, "uTanHalf"), (float) cam.tanHalfX(), (float) cam.tanHalfY());
            Camera prev = previous == null ? cam : previous;
            uniform3(prog, "uPrevPos", prev.position());
            uniform3(prog, "uPrevFwd", prev.forward());
            uniform3(prog, "uPrevRight", prev.right());
            uniform3(prog, "uPrevUp", prev.up());
            GL20.glUniform2f(loc(prog, "uPrevTanHalf"), (float) prev.tanHalfX(), (float) prev.tanHalfY());
            GL20.glUniform1f(loc(prog, "uNear"), (float) cam.near());
            GL20.glUniform1f(loc(prog, "uFar"), (float) cam.far());
            GL20.glUniform1f(loc(prog, "uAlpha"), historyValid ? (float) alpha : 0f);
            GL20.glUniform3f(loc(prog, "uJitter"), (float) jitter[0], (float) jitter[1], (float) jitter[2]);
            GL20.glUniform1i(loc(prog, "uNoise"), noise ? 1 : 0);
            GL20.glUniform1f(loc(prog, "uSigmaT"), (float) medium.sigmaT());
            GL20.glUniform1f(loc(prog, "uAlbedo"), (float) medium.albedo());
            GL20.glUniform1f(loc(prog, "uG"), (float) medium.g());
            uploadLights(prog, lights);
            GL20.glUniform1i(loc(prog, "uShadowSpot"), shadowSpot);
            GL20.glUniform1i(loc(prog, "uSpotShadow"), 1);
            GL20.glUniformMatrix4fv(loc(prog, "uSpotShadowMatrix"), false, shadowMatrix);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, shadowTexture);
            GL20.glUniform1i(loc(prog, "uFogCount"), volumes.size());
            for (int i = 0; i < volumes.size(); i++) {
                LocalFogVolume v = volumes.get(i);
                GL20.glUniformMatrix4fv(loc(prog, "uFogWorldToLocal[" + i + "]"), false, v.worldToLocal());
                GL20.glUniform4f(loc(prog, "uFogHalf[" + i + "]"), (float) v.halfExtents().x(),
                        (float) v.halfExtents().y(), (float) v.halfExtents().z(), (float) v.falloff());
                GL20.glUniform1f(loc(prog, "uFogDensity[" + i + "]"), (float) v.density());
            }
            GL20.glUniform1i(loc(prog, "uHistory"), 0);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, injectTex[source]);
            GL30.glBindVertexArray(vao);
            GL31.glDrawArraysInstanced(GL11.GL_TRIANGLES, 0, 3, GRID_Z);
            GL30.glBindVertexArray(0);
            GL20.glUseProgram(0);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            previous = cam;
            historyValid = true;
        }

        /**
         * Integrations-Pass über das zuletzt injizierte Volumen.
         *
         * @param cam Kamera
         */
        public void integrate(Camera cam) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, accumFbo);
            GL11.glViewport(0, 0, GRID_X, GRID_Y);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            int prog = integrateProgram;
            GL20.glUseProgram(prog);
            GL20.glUniform2f(loc(prog, "uTanHalf"), (float) cam.tanHalfX(), (float) cam.tanHalfY());
            GL20.glUniform1f(loc(prog, "uNear"), (float) cam.near());
            GL20.glUniform1f(loc(prog, "uFar"), (float) cam.far());
            GL20.glUniform1i(loc(prog, "uInject"), 0);
            GL20.glUniform1i(loc(prog, "uCarry"), 1);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, injectTex[current]);
            GL30.glBindVertexArray(vao);
            int passes = (GRID_Z + SLICES_PER_PASS - 1) / SLICES_PER_PASS;
            for (int pass = 0; pass < passes; pass++) {
                int start = pass * SLICES_PER_PASS;
                int count = Math.min(SLICES_PER_PASS, GRID_Z - start);
                int[] buffers = new int[SLICES_PER_PASS + 1];
                for (int i = 0; i < SLICES_PER_PASS; i++) {
                    if (i < count) {
                        GL30.glFramebufferTextureLayer(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0 + i, accumTex, 0,
                                start + i);
                        buffers[i] = GL30.GL_COLOR_ATTACHMENT0 + i;
                    } else {
                        buffers[i] = GL11.GL_NONE;
                    }
                }
                GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0 + SLICES_PER_PASS,
                        GL11.GL_TEXTURE_2D, carryTex[pass & 1], 0);
                buffers[SLICES_PER_PASS] = GL30.GL_COLOR_ATTACHMENT0 + SLICES_PER_PASS;
                GL20.glDrawBuffers(buffers);
                GL20.glUniform1i(loc(prog, "uStart"), start);
                GL13.glActiveTexture(GL13.GL_TEXTURE1);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, carryTex[(pass + 1) & 1]);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            }
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL30.glBindVertexArray(0);
            GL20.glUseProgram(0);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        }

        /**
         * Composite-Pass: liest das integrierte Volumen bei einer konstanten Szenentiefe aus.
         *
         * @param cam        Kamera
         * @param targetFbo  Ziel-FBO (Gleitkomma-Farbe)
         * @param width      Breite des Ziels
         * @param height     Höhe des Ziels
         * @param sceneDepth Szenentiefe (View-Z), z. B. Abstand einer Rückwand
         * @param sceneColor RGB-Farbe der Szene hinter dem Nebel
         * @param dither     Stärke des Tiefen-Ditherings ({@code 0} = aus, {@code 1} = ±½ Scheibe)
         */
        public void composite(Camera cam, int targetFbo, int width, int height, double sceneDepth,
                              float[] sceneColor, double dither) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
            GL11.glViewport(0, 0, width, height);
            GL11.glDisable(GL11.GL_BLEND);
            compositeProgram.bind();
            int prog = compositeProgram.getProgramId();
            GL20.glUniform2f(loc(prog, "uViewport"), width, height);
            GL20.glUniform1f(loc(prog, "uNear"), (float) cam.near());
            GL20.glUniform1f(loc(prog, "uFar"), (float) cam.far());
            GL20.glUniform1f(loc(prog, "uSceneDepth"), (float) sceneDepth);
            GL20.glUniform3f(loc(prog, "uSceneColor"), sceneColor[0], sceneColor[1], sceneColor[2]);
            GL20.glUniform1f(loc(prog, "uDither"), (float) dither);
            GL20.glUniform1i(loc(prog, "uAccum"), 0);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, accumTex);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            compositeProgram.unbind();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        }

        /**
         * Liest das injizierte Volumen (nach dem letzten {@link #inject}) in den Host-Speicher.
         *
         * @return RGBA-Floats, Scheibe-major
         */
        public float[] readInject() {
            return readVolume(injectTex[current]);
        }

        /**
         * Liest das integrierte Volumen in den Host-Speicher.
         *
         * @return RGBA-Floats, Scheibe-major
         */
        public float[] readAccum() {
            return readVolume(accumTex);
        }

        /** Verwirft die Historie (z. B. nach Kameraschnitt). */
        public void resetHistory() {
            historyValid = false;
        }

        private static float[] readVolume(int tex) {
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, tex);
            FloatBuffer buffer = MemoryUtil.memAllocFloat(GRID_X * GRID_Y * GRID_Z * 4);
            GL11.glGetTexImage(GL12.GL_TEXTURE_3D, 0, GL11.GL_RGBA, GL11.GL_FLOAT, buffer);
            float[] out = new float[buffer.capacity()];
            buffer.get(out);
            MemoryUtil.memFree(buffer);
            return out;
        }

        private static int loc(int program, String name) {
            return GL20.glGetUniformLocation(program, name);
        }

        private static void uniform3(int program, String name, Vec3 v) {
            GL20.glUniform3f(loc(program, name), (float) v.x(), (float) v.y(), (float) v.z());
        }

        private static void uploadLights(int prog, Lights lights) {
            DirectionalLight d = lights.directional();
            Vec3 toLight = d == null ? Vec3.UNIT_Y : d.toLight();
            Vec3 color = d == null ? Vec3.ZERO : d.color();
            GL20.glUniform4f(loc(prog, "uDirToLight"), (float) toLight.x(), (float) toLight.y(), (float) toLight.z(),
                    0f);
            GL20.glUniform4f(loc(prog, "uDirColor"), (float) color.x(), (float) color.y(), (float) color.z(), 0f);
            int pc = Math.min(lights.points().size(), MAX_POINT_LIGHTS);
            float[] pos = new float[MAX_POINT_LIGHTS * 4];
            float[] col = new float[MAX_POINT_LIGHTS * 4];
            for (int i = 0; i < pc; i++) {
                PointLight l = lights.points().get(i);
                put(pos, i, l.position(), l.range());
                put(col, i, l.color(), 0.0);
            }
            GL20.glUniform1i(loc(prog, "uPointCount"), pc);
            GL20.glUniform4fv(loc(prog, "uPointPos"), pos);
            GL20.glUniform4fv(loc(prog, "uPointColor"), col);
            int sc = Math.min(lights.spots().size(), MAX_SPOT_LIGHTS);
            float[] spos = new float[MAX_SPOT_LIGHTS * 4];
            float[] sdir = new float[MAX_SPOT_LIGHTS * 4];
            float[] scol = new float[MAX_SPOT_LIGHTS * 4];
            for (int i = 0; i < sc; i++) {
                SpotLight l = lights.spots().get(i);
                put(spos, i, l.position(), l.range());
                put(sdir, i, l.direction(), l.cosOuter());
                put(scol, i, l.color(), l.cosInner());
            }
            GL20.glUniform1i(loc(prog, "uSpotCount"), sc);
            GL20.glUniform4fv(loc(prog, "uSpotPos"), spos);
            GL20.glUniform4fv(loc(prog, "uSpotDir"), sdir);
            GL20.glUniform4fv(loc(prog, "uSpotColor"), scol);
        }

        private static void put(float[] array, int index, Vec3 v, double w) {
            array[index * 4] = (float) v.x();
            array[index * 4 + 1] = (float) v.y();
            array[index * 4 + 2] = (float) v.z();
            array[index * 4 + 3] = (float) w;
        }

        @Override
        public void close() {
            GL20.glDeleteProgram(injectProgram);
            GL20.glDeleteProgram(integrateProgram);
            compositeProgram.dispose();
            GL11.glDeleteTextures(new int[]{injectTex[0], injectTex[1], accumTex, carryTex[0], carryTex[1]});
            GL30.glDeleteFramebuffers(new int[]{injectFbo[0], injectFbo[1], accumFbo});
            GL30.glDeleteVertexArrays(vao);
        }
    }
}
