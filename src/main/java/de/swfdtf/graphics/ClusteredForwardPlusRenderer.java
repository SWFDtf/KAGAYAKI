package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

import java.util.Objects;

/**
 * OpenGL-Pfad des Clustered-Forward+-Lichtgitters ({@code #1624}) für OpenGL 3.3/4.1 Core.
 *
 * <p>Da Shader-Storage-Buffer erst ab OpenGL 4.3 existieren (macOS endet bei 4.1), liegen Lichtdaten,
 * Clustergitter und Light-Index-List in Texture-Buffern ({@code samplerBuffer}/{@code usamplerBuffer}) im selben
 * Layout wie die SSBOs von {@link ClusteredForwardPlus#FRAGMENT_SHADER_GLSL}. Neben dem Cluster-Shader wird ein
 * Brute-Force-Referenzshader gebaut, der alle Lichter mit identischer Beleuchtungsfunktion aufsummiert.</p>
 *
 * <p>Geometrie: View-Space-Positionen und -Normalen ({@code 6} Floats je Vertex), Dreiecksindizes. Benötigt einen
 * aktuellen GL-Kontext.</p>
 */
public final class ClusteredForwardPlusRenderer {

    /** Vertex-Shader (GLSL 4.10): View-Space-Position und -Normale. */
    public static final String VERTEX_SHADER_GLSL_410 = """
            #version 410 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            uniform mat4 uProjection;
            out vec3 vViewPos;
            out vec3 vViewNormal;
            void main() {
                vViewPos = aPos;
                vViewNormal = aNormal;
                gl_Position = uProjection * vec4(aPos, 1.0);
            }
            """;

    private static final String FRAGMENT_TEMPLATE = """
            #version 410 core
            uniform samplerBuffer uLights;
            uniform usamplerBuffer uClusters;
            uniform usamplerBuffer uIndices;
            uniform vec2 uViewport;
            uniform float uNear;
            uniform float uLogFarOverNear;
            uniform int uLightCount;
            uniform vec3 uAlbedo;
            in vec3 vViewPos;
            in vec3 vViewNormal;
            out vec4 fragColor;
            const uvec3 GRID = uvec3(16u, 9u, 24u);
            vec3 contribution(int li, vec3 n) {
                vec4 positionRadius = texelFetch(uLights, li * 4);
                vec3 toLight = positionRadius.xyz - vViewPos;
                if (dot(toLight, toLight) > positionRadius.w * positionRadius.w * 1.0001) {
                    return vec3(0.0);
                }
                float dist = length(toLight);
                if (dist >= positionRadius.w || dist == 0.0) {
                    return vec3(0.0);
                }
                vec4 colorType = texelFetch(uLights, li * 4 + 1);
                vec3 ldir = toLight / dist;
                float x = dist / positionRadius.w;
                float att = (1.0 - x * x) * (1.0 - x * x);
                if (colorType.w > 0.5) {
                    vec4 dirCosOuter = texelFetch(uLights, li * 4 + 2);
                    float cosInner = texelFetch(uLights, li * 4 + 3).x;
                    att *= smoothstep(dirCosOuter.w, cosInner, dot(-ldir, dirCosOuter.xyz));
                }
                return colorType.rgb * (att * max(dot(n, ldir), 0.0));
            }
            void main() {
                vec3 n = normalize(vViewNormal);
                vec3 sum = vec3(0.0);
            #ifdef CLUSTERED
                float depth = -vViewPos.z;
                uint slice = uint(clamp(floor(log(depth / uNear) / uLogFarOverNear * float(GRID.z)),
                        0.0, float(GRID.z - 1u)));
                uvec2 tile = uvec2(clamp(gl_FragCoord.xy / uViewport * vec2(GRID.xy), vec2(0.0),
                        vec2(GRID.xy) - 1.0));
                int cluster = int(tile.x + GRID.x * (tile.y + GRID.y * slice));
                uvec2 oc = texelFetch(uClusters, cluster).xy;
                for (uint i = 0u; i < oc.y; ++i) {
                    sum += contribution(int(texelFetch(uIndices, int(oc.x + i)).x), n);
                }
            #else
                for (int i = 0; i < uLightCount; ++i) {
                    sum += contribution(i, n);
                }
            #endif
                fragColor = vec4(uAlbedo * sum, 1.0);
            }
            """;

    /** Fragment-Shader (GLSL 4.10) mit Cluster-Lookup über die Light-Index-List. */
    public static final String FRAGMENT_SHADER_GLSL_410 = FRAGMENT_TEMPLATE.replace("#version 410 core\n",
            "#version 410 core\n#define CLUSTERED 1\n");

    /** Brute-Force-Referenz (GLSL 4.10): summiert alle Lichter mit derselben Beleuchtungsfunktion. */
    public static final String REFERENCE_FRAGMENT_SHADER_GLSL_410 = FRAGMENT_TEMPLATE;

    private final ShaderProgram clustered;
    private final ShaderProgram reference;
    private final int vao;
    private final int vertexBuffer;
    private final int indexBuffer;
    private final int[] buffers = new int[3];
    private final int[] textures = new int[3];
    private final float[] lightData = new float[ClusteredForwardPlus.MAX_LIGHTS * 16];
    private final int[] gridData = new int[ClusteredForwardPlus.CLUSTER_COUNT * 2];
    private int[] indexData = new int[ClusteredForwardPlus.CLUSTER_COUNT * 8];
    private int indexCount;
    private int lightCount;
    private float near = 1f;
    private float logFarOverNear = 1f;

    /**
     * Kompiliert beide Programme und legt Puffer an (aktueller GL-Kontext erforderlich).
     */
    public ClusteredForwardPlusRenderer() {
        clustered = new ShaderProgram(VERTEX_SHADER_GLSL_410, FRAGMENT_SHADER_GLSL_410);
        reference = new ShaderProgram(VERTEX_SHADER_GLSL_410, REFERENCE_FRAGMENT_SHADER_GLSL_410);
        vao = GL30.glGenVertexArrays();
        vertexBuffer = GL15.glGenBuffers();
        indexBuffer = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBuffer);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 24, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, 24, 12L);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBuffer);
        GL30.glBindVertexArray(0);
        int[] formats = {GL30.GL_RGBA32F, GL30.GL_RG32UI, GL30.GL_R32UI};
        for (int i = 0; i < 3; i++) {
            buffers[i] = GL15.glGenBuffers();
            GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffers[i]);
            GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, 16L, GL15.GL_STREAM_DRAW);
            textures[i] = GL11.glGenTextures();
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, textures[i]);
            GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, formats[i], buffers[i]);
        }
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 0);
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, 0);
    }

    /**
     * Lädt die Geometrie hoch.
     *
     * @param positionsNormals je Vertex {@code (x, y, z, nx, ny, nz)} im View-Space
     * @param triangleIndices  Dreiecksindizes
     */
    public void uploadMesh(float[] positionsNormals, int[] triangleIndices) {
        Objects.requireNonNull(positionsNormals, "positionsNormals");
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBuffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, positionsNormals, GL15.GL_STATIC_DRAW);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, triangleIndices, GL15.GL_STATIC_DRAW);
        GL30.glBindVertexArray(0);
        indexCount = triangleIndices.length;
    }

    /**
     * Lädt Lichter, Clustergitter und Light-Index-List eines gebauten Gitters ({@link ClusteredForwardPlus#build()})
     * in die Texture-Buffer.
     *
     * @param grid gebautes Lichtgitter
     */
    public void uploadLights(ClusteredForwardPlus grid) {
        lightCount = grid.lightCount();
        near = (float) grid.near();
        logFarOverNear = (float) Math.log(grid.far() / grid.near());
        grid.packLights(lightData);
        grid.packClusterGrid(gridData);
        if (grid.indexListSize() > indexData.length) {
            indexData = new int[Math.max(grid.indexListSize(), indexData.length * 2)];
        }
        grid.packLightIndices(indexData);
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffers[0]);
        GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, lightData, GL15.GL_STREAM_DRAW);
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffers[1]);
        GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, gridData, GL15.GL_STREAM_DRAW);
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffers[2]);
        GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, indexData, GL15.GL_STREAM_DRAW);
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 0);
    }

    /**
     * Zeichnet die Geometrie in den aktuell gebundenen Framebuffer.
     *
     * @param projection     Projektionsmatrix (16 Floats, spaltenweise)
     * @param viewportWidth  Viewport-Breite in Pixeln (muss dem gesetzten {@code glViewport} entsprechen)
     * @param viewportHeight Viewport-Höhe in Pixeln
     * @param albedo         Albedo {@code (r, g, b)}
     * @param bruteForce     {@code true}: Referenzshader über alle Lichter statt Cluster-Lookup
     */
    public void draw(float[] projection, int viewportWidth, int viewportHeight, float[] albedo, boolean bruteForce) {
        ShaderProgram program = bruteForce ? reference : clustered;
        program.bind();
        program.setUniformMat4("uProjection", projection);
        program.setUniformVec2("uViewport", viewportWidth, viewportHeight);
        program.setUniformFloat("uNear", near);
        program.setUniformFloat("uLogFarOverNear", logFarOverNear);
        program.setUniformInt("uLightCount", lightCount);
        GL20.glUniform3f(program.getUniformLocation("uAlbedo"), albedo[0], albedo[1], albedo[2]);
        String[] samplers = {"uLights", "uClusters", "uIndices"};
        for (int i = 0; i < 3; i++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, textures[i]);
            program.setUniformInt(samplers[i], i);
        }
        GL30.glBindVertexArray(vao);
        GL11.glDrawElements(GL11.GL_TRIANGLES, indexCount, GL11.GL_UNSIGNED_INT, 0L);
        GL30.glBindVertexArray(0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        program.unbind();
    }

    /**
     * Gibt alle GL-Ressourcen frei.
     */
    public void dispose() {
        clustered.dispose();
        reference.dispose();
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vertexBuffer);
        GL15.glDeleteBuffers(indexBuffer);
        GL15.glDeleteBuffers(buffers);
        GL11.glDeleteTextures(textures);
    }
}
