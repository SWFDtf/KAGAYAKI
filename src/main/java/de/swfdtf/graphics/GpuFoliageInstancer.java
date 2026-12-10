package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL33;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Objects;

/**
 * GPU-Foliage-Instancing mit GPU-Culling (Entfernung, Frustum, Hierarchical-Z) und LOD-Auswahl für hunderttausende
 * Gras- und Strauch-Instanzen ({@code #3837}).
 *
 * <p><b>Ablauf je Frame:</b> {@link #beginFrame} lädt die Per-Frame-Daten (View-Projection, Frustum-Ebenen, Kamera,
 * LOD-/Hi-Z-Parameter) in einen Uniform-Buffer; {@link #draw} setzt dann genau <em>einen</em>
 * {@code glDrawArraysInstanced}-Aufruf über die gesamte statische Instanzliste ab. Das Culling findet vollständig im
 * Vertex-Shader statt: Je Instanz werden Sichtweite, LOD-Klasse, Hüllkugel gegen die sechs Frustum-Ebenen und die
 * projizierte Hüllbox gegen die Hi-Z-Pyramide (Mip passend zur Bildschirmgröße, vier Abtastungen) geprüft; verworfene
 * Instanzen und die von der LOD-Klasse nicht benötigten Quads (LOD 0: 3, LOD 1: 2, LOD 2: 1 gekreuzte Quads)
 * erzeugen entartete Dreiecke, die vor der Rasterisierung entfallen. Die CPU kennt die sichtbare Menge nie, liest
 * nichts zurück und löst keine Synchronisation aus.</p>
 *
 * <p><b>Abweichung von der Beschreibung:</b> Compute-Shader und {@code glMultiDrawElementsIndirect} benötigen
 * OpenGL ≥ 4.3 und fehlen auf OpenGL 4.1 (macOS). Ein Geometry-Shader-/Transform-Feedback-Pfad mit
 * {@code glDrawTransformFeedback} wurde gemessen und verworfen, weil der Treiber dabei auf die GPU wartet (mehrere
 * Millisekunden CPU-Zeit). Ein 4.3-Pfad mit Compute-Culling, Kompaktierung und MDI ist nicht implementiert.
 * {@link #countVisible} bestimmt zu Diagnosezwecken per Geometry-Shader und {@code GL_PRIMITIVES_GENERATED}-Query
 * dieselbe Sichtbarkeitsentscheidung (gemeinsamer GLSL-Code) je LOD-Klasse; das ist kein Teil des Frame-Pfads.</p>
 *
 * <p>Instanzdaten: {@link #INSTANCE_FLOATS} Floats ({@code x, y, z, scale, yaw, variation, 0, 0}).</p>
 */
public final class GpuFoliageInstancer implements AutoCloseable {

    /** Floats je Instanz: {@code (x, y, z, scale)} und {@code (yaw, variation, reserviert, reserviert)}. */
    public static final int INSTANCE_FLOATS = 8;

    /** Anzahl der LOD-Klassen. */
    public static final int LODS = 3;

    /** Halbe Büschelbreite relativ zur Skalierung. */
    public static final float HALF_WIDTH = 0.35f;

    /** Büschelhöhe relativ zur Skalierung. */
    public static final float HEIGHT = 0.8f;

    private static final int UBO_BYTES = 208;

    private static final String FRAME_BLOCK = """
            layout(std140) uniform FrameData {
                mat4 uViewProj;
                vec4 uPlanes[6];
                vec4 uCamera;
                vec4 uLodInfo;
                vec4 uHizInfo;
            };
            uniform sampler2D uHiZ;
            """;

    /** Gemeinsame Sichtbarkeitsentscheidung: LOD-Klasse 0..2 oder {@code -1} (verworfen). */
    private static final String CULL_FUNCTIONS = """
            const float HALF_WIDTH = %s;
            const float TUFT_HEIGHT = %s;

            bool occluded(vec3 base, float s) {
                vec2 lo = vec2(1e9);
                vec2 hi = vec2(-1e9);
                float nearest = 1e9;
                for (int i = 0; i < 8; i++) {
                    vec3 corner = base + vec3(((i & 1) == 0 ? -1.0 : 1.0) * HALF_WIDTH * s,
                            (i & 2) == 0 ? 0.0 : TUFT_HEIGHT * s, ((i & 4) == 0 ? -1.0 : 1.0) * HALF_WIDTH * s);
                    vec4 clip = uViewProj * vec4(corner, 1.0);
                    if (clip.w <= 1e-4) {
                        return false;
                    }
                    vec3 ndc = clip.xyz / clip.w;
                    vec2 uv = ndc.xy * 0.5 + 0.5;
                    lo = min(lo, uv);
                    hi = max(hi, uv);
                    nearest = min(nearest, ndc.z * 0.5 + 0.5);
                }
                lo = clamp(lo, 0.0, 1.0);
                hi = clamp(hi, 0.0, 1.0);
                vec2 sizePx = (hi - lo) * uHizInfo.xy;
                float lod = clamp(ceil(log2(max(max(sizePx.x, sizePx.y), 1.0))), 0.0, uHizInfo.z - 1.0);
                float far = max(max(textureLod(uHiZ, lo, lod).r, textureLod(uHiZ, hi, lod).r),
                        max(textureLod(uHiZ, vec2(lo.x, hi.y), lod).r, textureLod(uHiZ, vec2(hi.x, lo.y), lod).r));
                return nearest - uLodInfo.z > far;
            }

            int foliageLod(vec3 base, float s) {
                vec3 center = base + vec3(0.0, 0.5 * TUFT_HEIGHT * s, 0.0);
                float radius = 0.7 * s;
                float dist = distance(uCamera.xyz, center);
                if (dist > uCamera.w) {
                    return -1;
                }
                for (int i = 0; i < 6; i++) {
                    if (dot(uPlanes[i].xyz, center) + uPlanes[i].w < -radius) {
                        return -1;
                    }
                }
                if (uLodInfo.w > 0.5 && occluded(base, s)) {
                    return -1;
                }
                return dist < uLodInfo.x ? 0 : (dist < uLodInfo.y ? 1 : 2);
            }
            """.formatted(Float.toString(HALF_WIDTH), Float.toString(HEIGHT));

    private static final String DRAW_VERTEX = "#version 330 core\n" + FRAME_BLOCK + CULL_FUNCTIONS + """
            layout(location = 0) in vec4 aPosScale;
            layout(location = 1) in vec4 aParams;
            out vec2 vUv;
            out float vShade;

            const vec2 CORNERS[6] = vec2[6](vec2(0.0, 0.0), vec2(1.0, 0.0), vec2(0.0, 1.0),
                    vec2(1.0, 0.0), vec2(1.0, 1.0), vec2(0.0, 1.0));

            void main() {
                int lod = foliageLod(aPosScale.xyz, aPosScale.w);
                int quad = gl_VertexID / 6;
                if (lod < 0 || quad >= 3 - lod) {
                    gl_Position = vec4(0.0, 0.0, 2.0, 1.0);
                    vUv = vec2(0.0);
                    vShade = 0.0;
                    return;
                }
                vec2 c = CORNERS[gl_VertexID % 6];
                float s = aPosScale.w;
                float a = aParams.x + float(quad) * 3.14159265 / float(3 - lod);
                vec3 right = vec3(cos(a), 0.0, sin(a)) * (HALF_WIDTH * s);
                vec3 p = aPosScale.xyz + right * (2.0 * c.x - 1.0) + vec3(0.0, TUFT_HEIGHT * s * c.y, 0.0);
                vUv = c;
                vShade = 0.7 + 0.3 * aParams.y;
                gl_Position = uViewProj * vec4(p, 1.0);
            }
            """;

    private static final String DRAW_FRAGMENT = """
            #version 330 core
            in vec2 vUv;
            in float vShade;
            out vec4 fragColor;
            void main() {
                if (abs(vUv.x - 0.5) > (1.0 - vUv.y) * 0.5 + 0.08) {
                    discard;
                }
                fragColor = vec4(mix(vec3(0.10, 0.28, 0.05), vec3(0.45, 0.75, 0.20), vUv.y) * vShade, 1.0);
            }
            """;

    private static final String COUNT_VERTEX = """
            #version 330 core
            layout(location = 0) in vec4 aPosScale;
            out vec4 vPosScale;
            void main() {
                vPosScale = aPosScale;
                gl_Position = vec4(0.0, 0.0, 0.0, 1.0);
            }
            """;

    private static final String COUNT_GEOMETRY = "#version 330 core\n" + FRAME_BLOCK + CULL_FUNCTIONS + """
            layout(points) in;
            layout(points, max_vertices = 1) out;
            in vec4 vPosScale[];
            uniform int uLodClass;
            void main() {
                if (foliageLod(vPosScale[0].xyz, vPosScale[0].w) == uLodClass) {
                    gl_Position = vec4(0.0, 0.0, 0.0, 1.0);
                    EmitVertex();
                    EndPrimitive();
                }
            }
            """;

    private final int capacity;
    private final int drawProgram;
    private final int countProgram;
    private final int frameUbo;
    private final int instanceBuffer;
    private final int drawVao;
    private final int countVao;
    private final int[] queries = new int[LODS];
    private final int countLodUniform;
    private final ByteBuffer frameData = ByteBuffer.allocateDirect(UBO_BYTES).order(ByteOrder.nativeOrder());
    private final FloatBuffer frameFloats = frameData.asFloatBuffer();
    private int count;
    private int hizTexture;
    private float lod0Distance = 40f;
    private float lod1Distance = 120f;
    private float maxDistance = 300f;
    private float hizBias = 1.0e-4f;

    /**
     * Legt Shader und Puffer an (aktueller GL-Kontext 3.3 Core oder neuer).
     *
     * @param capacity maximale Instanzzahl
     * @throws IllegalArgumentException bei {@code capacity < 1}
     */
    public GpuFoliageInstancer(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity");
        }
        this.capacity = capacity;
        drawProgram = link(DRAW_VERTEX, null, DRAW_FRAGMENT);
        countProgram = link(COUNT_VERTEX, COUNT_GEOMETRY, null);
        for (int program : new int[] {drawProgram, countProgram}) {
            GL31.glUniformBlockBinding(program, GL31.glGetUniformBlockIndex(program, "FrameData"), 0);
            GL20.glUseProgram(program);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uHiZ"), 0);
        }
        GL20.glUseProgram(0);
        countLodUniform = GL20.glGetUniformLocation(countProgram, "uLodClass");
        frameUbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, frameUbo);
        GL15.glBufferData(GL31.GL_UNIFORM_BUFFER, UBO_BYTES, GL15.GL_DYNAMIC_DRAW);
        GL30.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, 0, frameUbo);
        instanceBuffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instanceBuffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) capacity * INSTANCE_FLOATS * Float.BYTES, GL15.GL_STATIC_DRAW);
        drawVao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(drawVao);
        int stride = INSTANCE_FLOATS * Float.BYTES;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, stride, 0L);
        GL33.glVertexAttribDivisor(0, 1);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, stride, 16L);
        GL33.glVertexAttribDivisor(1, 1);
        countVao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(countVao);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, stride, 0L);
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL15.glGenQueries(queries);
    }

    private static int link(String vertex, String geometry, String fragment) {
        int program = GL20.glCreateProgram();
        int[] shaders = new int[3];
        shaders[0] = compile(GL20.GL_VERTEX_SHADER, vertex);
        if (geometry != null) {
            shaders[1] = compile(GL32.GL_GEOMETRY_SHADER, geometry);
        }
        if (fragment != null) {
            shaders[2] = compile(GL20.GL_FRAGMENT_SHADER, fragment);
        }
        for (int shader : shaders) {
            if (shader != 0) {
                GL20.glAttachShader(program, shader);
            }
        }
        GL20.glLinkProgram(program);
        for (int shader : shaders) {
            if (shader != 0) {
                GL20.glDeleteShader(shader);
            }
        }
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) != GL11.GL_TRUE) {
            throw new IllegalStateException("Foliage-Shader nicht linkbar: " + GL20.glGetProgramInfoLog(program));
        }
        return program;
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) != GL11.GL_TRUE) {
            throw new IllegalStateException("Foliage-Shader nicht kompilierbar: " + GL20.glGetShaderInfoLog(shader));
        }
        return shader;
    }

    /**
     * Setzt die LOD- und Sichtweiten.
     *
     * @param lod0 Entfernung, bis zu der LOD 0 (3 Quads) gilt
     * @param lod1 Entfernung, bis zu der LOD 1 (2 Quads) gilt; darüber LOD 2 (1 Quad)
     * @param max  Sichtweite; weiter entfernte Instanzen werden verworfen
     * @param bias Tiefen-Toleranz des Hi-Z-Tests (in Tiefenpuffereinheiten)
     * @throws IllegalArgumentException wenn {@code 0 < lod0 < lod1 < max} nicht gilt
     */
    public void setRanges(float lod0, float lod1, float max, float bias) {
        if (!(lod0 > 0f && lod0 < lod1 && lod1 < max)) {
            throw new IllegalArgumentException("0 < lod0 < lod1 < max erwartet");
        }
        lod0Distance = lod0;
        lod1Distance = lod1;
        maxDistance = max;
        hizBias = bias;
    }

    /**
     * Lädt die (statischen) Instanzen hoch.
     *
     * @param data  {@link #INSTANCE_FLOATS} Floats je Instanz
     * @param count Instanzzahl ({@code <= capacity})
     * @throws IllegalArgumentException bei zu kleinem Array oder zu vielen Instanzen
     */
    public void setInstances(float[] data, int count) {
        Objects.requireNonNull(data, "data");
        if (count < 0 || count > capacity || data.length < (long) count * INSTANCE_FLOATS) {
            throw new IllegalArgumentException("ungültige Instanzzahl");
        }
        this.count = count;
        FloatBuffer buf = ByteBuffer.allocateDirect(count * INSTANCE_FLOATS * Float.BYTES)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        buf.put(data, 0, count * INSTANCE_FLOATS).flip();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instanceBuffer);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, buf);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Anzahl der geladenen Instanzen.
     *
     * @return Instanzen
     */
    public int count() {
        return count;
    }

    /**
     * Sechs normierte Frustum-Ebenen {@code (nx, ny, nz, d)} (innen: {@code n·p + d >= 0}) aus einer
     * View-Projection-Matrix (spaltenweise, OpenGL-Clip-Raum {@code -w <= z <= w}).
     *
     * @param m View-Projection-Matrix, 16 Floats
     * @return 24 Floats (links, rechts, unten, oben, nah, fern)
     */
    public static float[] frustumPlanes(float[] m) {
        float[] out = new float[24];
        int p = 0;
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = 1; sign >= -1; sign -= 2) {
                float a = m[3] + sign * m[axis];
                float b = m[7] + sign * m[4 + axis];
                float c = m[11] + sign * m[8 + axis];
                float d = m[15] + sign * m[12 + axis];
                float len = (float) Math.sqrt(a * a + b * b + c * c);
                out[p++] = a / len;
                out[p++] = b / len;
                out[p++] = c / len;
                out[p++] = d / len;
            }
        }
        return out;
    }

    /**
     * Lädt die Per-Frame-Daten (ein Buffer-Upload, keine weiteren Uniforms).
     *
     * @param viewProjection View-Projection-Matrix (spaltenweise)
     * @param camX           Kamera X
     * @param camY           Kamera Y
     * @param camZ           Kamera Z
     * @param hizTexture     {@code R32F}-Hi-Z-Pyramide mit Mips ({@link HiZPyramid.GlBuilder#texture()}) oder
     *                       {@code 0} ohne Verdeckungstest
     * @param hizWidth       Breite von Mip 0
     * @param hizHeight      Höhe von Mip 0
     * @param hizLevels      Anzahl der Mips
     */
    public void beginFrame(float[] viewProjection, double camX, double camY, double camZ, int hizTexture,
                           int hizWidth, int hizHeight, int hizLevels) {
        float[] planes = frustumPlanes(viewProjection);
        frameFloats.clear();
        frameFloats.put(viewProjection, 0, 16).put(planes, 0, 24);
        frameFloats.put((float) camX).put((float) camY).put((float) camZ).put(maxDistance);
        frameFloats.put(lod0Distance).put(lod1Distance).put(hizBias).put(hizTexture != 0 ? 1f : 0f);
        frameFloats.put(hizWidth).put(hizHeight).put(hizLevels).put(0f);
        frameData.limit(UBO_BYTES).position(0);
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, frameUbo);
        GL15.glBufferSubData(GL31.GL_UNIFORM_BUFFER, 0L, frameData);
        this.hizTexture = hizTexture;
    }

    /**
     * Zeichnet alle Instanzen mit einem einzigen instanziierten Draw-Call; das Culling (Entfernung, Frustum,
     * Hi-Z) und die LOD-Auswahl passieren im Vertex-Shader. Nutzt die Daten des letzten {@link #beginFrame}.
     * Verändert Programm-, VAO- und Texturbindung (Einheit 0); Tiefentest und Culling steuert der Aufrufer.
     */
    public void draw() {
        GL20.glUseProgram(drawProgram);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, hizTexture);
        GL30.glBindVertexArray(drawVao);
        GL31.glDrawArraysInstanced(GL11.GL_TRIANGLES, 0, 18, count);
        GL30.glBindVertexArray(0);
    }

    /**
     * Zählt die nach Culling sichtbaren Instanzen je LOD-Klasse mit derselben Entscheidungslogik wie {@link #draw}
     * (Diagnose, wartet auf die GPU, nicht für den Frame-Pfad). Nutzt die Daten des letzten {@link #beginFrame}.
     *
     * @return Zähler für LOD 0, 1 und 2
     */
    public int[] countVisible() {
        GL20.glUseProgram(countProgram);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, hizTexture);
        GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBindVertexArray(countVao);
        int[] result = new int[LODS];
        for (int lod = 0; lod < LODS; lod++) {
            GL20.glUniform1i(countLodUniform, lod);
            GL15.glBeginQuery(GL30.GL_PRIMITIVES_GENERATED, queries[lod]);
            GL11.glDrawArrays(GL11.GL_POINTS, 0, count);
            GL15.glEndQuery(GL30.GL_PRIMITIVES_GENERATED);
        }
        GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBindVertexArray(0);
        for (int lod = 0; lod < LODS; lod++) {
            result[lod] = GL15.glGetQueryObjecti(queries[lod], GL15.GL_QUERY_RESULT);
        }
        return result;
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(drawProgram);
        GL20.glDeleteProgram(countProgram);
        GL15.glDeleteBuffers(frameUbo);
        GL15.glDeleteBuffers(instanceBuffer);
        GL30.glDeleteVertexArrays(drawVao);
        GL30.glDeleteVertexArrays(countVao);
        GL15.glDeleteQueries(queries);
    }
}
