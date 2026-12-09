package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.function.Function;

/**
 * GL-4.1-Ausführung der beiden Beleuchtungspfade von {@link DeferredHybridPath} ({@code #1631}): Clustered Forward+
 * und Deferred-Hybrid (drei G-Buffer-Ziele {@code RGB10_A2}/{@code RGBA16F}/{@code RGBA16F} plus Tiefe, separater
 * Forward-Pass für Transparenzen). Beide Pfade nutzen {@link PbrLighting#GLSL}, dieselben Lichter
 * ({@link ClusteredForwardPlus}-Cluster, Texture-Buffer wie in {@link ClusteredForwardPlusRenderer}) und denselben
 * Transparenz- und Tonemapping-Pass; die Pass-Callbacks ({@link #executors}) werden vom Render-Graph aufgerufen.
 *
 * <p>Geometrie: View-Space-Vertices mit {@value #FLOATS_PER_VERTEX} Floats ({@code pos(3), normal(3), albedo(3),
 * roughness/metallic/ao(3), emissive(3)}), Dreiecksindizes. Projektion: perspektivisch mit klassischer Tiefe
 * ({@code [-1, 1]}, symmetrisches Frustum). Benötigt einen aktuellen GL-Kontext.</p>
 */
public final class DeferredHybridRenderer implements AutoCloseable {

    /** Floats je Vertex. */
    public static final int FLOATS_PER_VERTEX = 15;

    private static final String VERTEX = """
            #version 410 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec3 aAlbedo;
            layout(location = 3) in vec3 aMaterial;
            layout(location = 4) in vec3 aEmissive;
            uniform mat4 uProjection;
            out vec3 vViewPos;
            out vec3 vNormal;
            out vec3 vAlbedo;
            out vec3 vMaterial;
            out vec3 vEmissive;
            void main() {
                vViewPos = aPos;
                vNormal = aNormal;
                vAlbedo = aAlbedo;
                vMaterial = aMaterial;
                vEmissive = aEmissive;
                gl_Position = uProjection * vec4(aPos, 1.0);
            }
            """;

    private static final String FORWARD_FRAGMENT = "#version 410 core\n" + PbrLighting.GLSL + """
            in vec3 vViewPos;
            in vec3 vNormal;
            in vec3 vAlbedo;
            in vec3 vMaterial;
            in vec3 vEmissive;
            uniform float uAlpha;
            out vec4 fragColor;
            void main() {
                vec3 c = shadePbr(vViewPos, normalize(vNormal), vAlbedo, vMaterial.x, vMaterial.y, vMaterial.z,
                        vEmissive);
                fragColor = vec4(c, uAlpha);
            }
            """;

    private static final String GBUFFER_FRAGMENT = "#version 410 core\n" + GBufferPacking.GLSL + """
            in vec3 vViewPos;
            in vec3 vNormal;
            in vec3 vAlbedo;
            in vec3 vMaterial;
            in vec3 vEmissive;
            layout(location = 0) out vec4 outAlbedo;
            layout(location = 1) out vec4 outNormalMaterial;
            layout(location = 2) out vec4 outEmissive;
            void main() {
                outAlbedo = vec4(vAlbedo, 1.0);
                outNormalMaterial = vec4(octEncode(normalize(vNormal)), vMaterial.x, vMaterial.y);
                outEmissive = vec4(vEmissive, vMaterial.z);
            }
            """;

    private static final String FULLSCREEN_VERTEX = """
            #version 410 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String LIGHTING_FRAGMENT = "#version 410 core\n" + PbrLighting.GLSL
            + GBufferPacking.GLSL + """
            uniform sampler2D uAlbedoRt;
            uniform sampler2D uNormalMaterialRt;
            uniform sampler2D uEmissiveRt;
            uniform sampler2D uDepth;
            uniform vec4 uProj;
            out vec4 fragColor;
            void main() {
                ivec2 pix = ivec2(gl_FragCoord.xy);
                float d = texelFetch(uDepth, pix, 0).r;
                if (d >= 1.0) {
                    fragColor = vec4(0.0, 0.0, 0.0, 1.0);
                    return;
                }
                vec2 ndc = gl_FragCoord.xy / uViewport * 2.0 - 1.0;
                float z = -uProj.w / (d * 2.0 - 1.0 + uProj.z);
                vec3 p = vec3(ndc.x * (-z) / uProj.x, ndc.y * (-z) / uProj.y, z);
                vec4 rt0 = texelFetch(uAlbedoRt, pix, 0);
                vec4 rt1 = texelFetch(uNormalMaterialRt, pix, 0);
                vec4 rt2 = texelFetch(uEmissiveRt, pix, 0);
                vec3 c = shadePbr(p, octDecode(rt1.xy), rt0.rgb, rt1.z, rt1.w, rt2.w, rt2.rgb);
                fragColor = vec4(c, 1.0);
            }
            """;

    private static final String TONEMAP_FRAGMENT = """
            #version 410 core
            uniform sampler2D uHdr;
            out vec4 fragColor;
            void main() {
                vec3 c = texelFetch(uHdr, ivec2(gl_FragCoord.xy), 0).rgb;
                c = c / (1.0 + c);
                fragColor = vec4(pow(c, vec3(1.0 / 2.2)), 1.0);
            }
            """;

    private static final class Mesh {
        private final int vao = GL30.glGenVertexArrays();
        private final int vbo = GL15.glGenBuffers();
        private final int ebo = GL15.glGenBuffers();
        private int count;

        Mesh() {
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            for (int i = 0; i < 5; i++) {
                GL20.glEnableVertexAttribArray(i);
                GL20.glVertexAttribPointer(i, 3, GL11.GL_FLOAT, false, FLOATS_PER_VERTEX * 4, i * 12L);
            }
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ebo);
            GL30.glBindVertexArray(0);
        }

        void upload(float[] vertices, int[] indices) {
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STATIC_DRAW);
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indices, GL15.GL_STATIC_DRAW);
            GL30.glBindVertexArray(0);
            count = indices.length;
        }

        void draw() {
            if (count == 0) {
                return;
            }
            GL30.glBindVertexArray(vao);
            GL11.glDrawElements(GL11.GL_TRIANGLES, count, GL11.GL_UNSIGNED_INT, 0L);
            GL30.glBindVertexArray(0);
        }

        void dispose() {
            GL30.glDeleteVertexArrays(vao);
            GL15.glDeleteBuffers(new int[]{vbo, ebo});
        }
    }

    private final int width;
    private final int height;
    private final ShaderProgram forward;
    private final ShaderProgram gbuffer;
    private final ShaderProgram lighting;
    private final ShaderProgram tonemap;
    private final Mesh opaque = new Mesh();
    private final Mesh transparent = new Mesh();
    private final int emptyVao = GL30.glGenVertexArrays();
    private final int[] gbufferTextures = new int[3];
    private final int depthTexture;
    private final int hdrTexture;
    private final int gbufferFbo;
    private final int hdrFbo;
    private final int hdrDepthFbo;
    private final int[] lightBuffers = new int[3];
    private final int[] lightTextures = new int[3];
    private ClusteredForwardPlus grid;
    private float near = 1.0f;
    private float logFarOverNear = 1.0f;
    private float[] projection = new float[16];
    private float transparentAlpha = 0.35f;
    private int targetFbo;

    /**
     * Legt Ziele, Shader und Puffer an.
     *
     * @param width  Breite
     * @param height Höhe
     */
    public DeferredHybridRenderer(int width, int height) {
        this.width = width;
        this.height = height;
        forward = new ShaderProgram(VERTEX, FORWARD_FRAGMENT);
        gbuffer = new ShaderProgram(VERTEX, GBUFFER_FRAGMENT);
        lighting = new ShaderProgram(FULLSCREEN_VERTEX, LIGHTING_FRAGMENT);
        tonemap = new ShaderProgram(FULLSCREEN_VERTEX, TONEMAP_FRAGMENT);
        gbufferTextures[0] = texture(GL11.GL_RGB10_A2, GL11.GL_RGBA, GL12.GL_UNSIGNED_INT_2_10_10_10_REV);
        gbufferTextures[1] = texture(GL30.GL_RGBA16F, GL11.GL_RGBA, GL11.GL_FLOAT);
        gbufferTextures[2] = texture(GL30.GL_RGBA16F, GL11.GL_RGBA, GL11.GL_FLOAT);
        hdrTexture = texture(GL30.GL_RGBA16F, GL11.GL_RGBA, GL11.GL_FLOAT);
        depthTexture = texture(GL30.GL_DEPTH_COMPONENT32F, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT);
        gbufferFbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, gbufferFbo);
        for (int i = 0; i < 3; i++) {
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0 + i, GL11.GL_TEXTURE_2D,
                    gbufferTextures[i], 0);
        }
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depthTexture,
                0);
        int[] drawBuffers = {GL30.GL_COLOR_ATTACHMENT0, GL30.GL_COLOR_ATTACHMENT1, GL30.GL_COLOR_ATTACHMENT2};
        GL20.glDrawBuffers(drawBuffers);
        check("G-Buffer");
        hdrFbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, hdrFbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, hdrTexture,
                0);
        check("HDR");
        hdrDepthFbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, hdrDepthFbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, hdrTexture,
                0);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depthTexture,
                0);
        check("HDR+Tiefe");
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        int[] formats = {GL30.GL_RGBA32F, GL30.GL_RG32UI, GL30.GL_R32UI};
        for (int i = 0; i < 3; i++) {
            lightBuffers[i] = GL15.glGenBuffers();
            GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, lightBuffers[i]);
            GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, 16L, GL15.GL_STREAM_DRAW);
            lightTextures[i] = GL11.glGenTextures();
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, lightTextures[i]);
            GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, formats[i], lightBuffers[i]);
        }
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 0);
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, 0);
    }

    private int texture(int internalFormat, int format, int type) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, width, height, 0, format, type, (ByteBuffer) null);
        return tex;
    }

    private static void check(String what) {
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("Framebuffer unvollständig: " + what);
        }
    }

    /**
     * Setzt die opake Geometrie.
     *
     * @param vertices View-Space-Vertices ({@value #FLOATS_PER_VERTEX} Floats je Vertex)
     * @param indices  Dreiecksindizes
     */
    public void setOpaqueMesh(float[] vertices, int[] indices) {
        opaque.upload(Objects.requireNonNull(vertices, "vertices"), indices);
    }

    /**
     * Setzt die transparente Geometrie (wird im Forward-Pass über das opake Bild geblendet; Rückseiten werden
     * verworfen, die Vorderseiten haben Gegenuhrzeigersinn-Windung).
     *
     * @param vertices View-Space-Vertices ({@value #FLOATS_PER_VERTEX} Floats je Vertex)
     * @param indices  Dreiecksindizes
     * @param alpha    Deckkraft {@code 0..1}
     */
    public void setTransparentMesh(float[] vertices, int[] indices, float alpha) {
        transparent.upload(Objects.requireNonNull(vertices, "vertices"), indices);
        transparentAlpha = alpha;
    }

    /**
     * Setzt das Lichtgitter; {@code lightCulling} baut es und lädt es in die Texture-Buffer.
     *
     * @param lights Lichtgitter mit eingetragenen Lichtern
     */
    public void setLights(ClusteredForwardPlus lights) {
        this.grid = Objects.requireNonNull(lights, "lights");
    }

    /**
     * Liefert die HDR-Textur (nach {@code forwardTransparent} das fertige HDR-Bild).
     *
     * @return GL-Textur-ID ({@code RGBA16F})
     */
    public int hdrTexture() {
        return hdrTexture;
    }

    /**
     * Liefert die Texturen des G-Buffers.
     *
     * @return {@code RT0, RT1, RT2}
     */
    public int[] gbufferTextures() {
        return gbufferTextures.clone();
    }

    /**
     * Liefert die Tiefentextur.
     *
     * @return GL-Textur-ID ({@code DEPTH_COMPONENT32F})
     */
    public int depthTexture() {
        return depthTexture;
    }

    /**
     * Erzeugt die Pass-Callbacks für {@link DeferredHybridPath#plan}; sie rendern mit der angegebenen Projektion
     * und schreiben das tonemappte Bild in das Ziel-FBO.
     *
     * @param projectionMatrix Projektionsmatrix (16 Floats, spaltenweise, symmetrisches Frustum)
     * @param target           Ziel-FBO ({@code RGBA8}, gleiche Größe)
     * @return Callback-Zuordnung nach Pass-Name
     */
    public Function<String, FrameGraph2D.PassExecutor> executors(float[] projectionMatrix, int target) {
        this.projection = projectionMatrix.clone();
        this.targetFbo = target;
        return this::executor;
    }

    private FrameGraph2D.PassExecutor executor(String name) {
        return switch (name) {
            case DeferredHybridPath.PASS_LIGHT_CULLING -> ctx -> uploadLights();
            case DeferredHybridPath.PASS_FORWARD_OPAQUE -> ctx -> drawForwardOpaque();
            case DeferredHybridPath.PASS_GBUFFER -> ctx -> drawGBuffer();
            case DeferredHybridPath.PASS_DEFERRED_LIGHTING -> ctx -> drawDeferredLighting();
            case DeferredHybridPath.PASS_TRANSPARENT -> ctx -> drawTransparents();
            case DeferredHybridPath.PASS_TONEMAP -> ctx -> drawTonemap();
            default -> throw new IllegalArgumentException("Unbekannter Pass: " + name);
        };
    }

    private void uploadLights() {
        grid.build();
        near = (float) grid.near();
        logFarOverNear = (float) Math.log(grid.far() / grid.near());
        float[] lightData = new float[ClusteredForwardPlus.MAX_LIGHTS * 16];
        int[] gridData = new int[ClusteredForwardPlus.CLUSTER_COUNT * 2];
        int[] indexData = new int[Math.max(grid.indexListSize(), 4)];
        grid.packLights(lightData);
        grid.packClusterGrid(gridData);
        grid.packLightIndices(indexData);
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, lightBuffers[0]);
        GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, lightData, GL15.GL_STREAM_DRAW);
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, lightBuffers[1]);
        GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, gridData, GL15.GL_STREAM_DRAW);
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, lightBuffers[2]);
        GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, indexData, GL15.GL_STREAM_DRAW);
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 0);
    }

    private void bindLightUniforms(ShaderProgram program, int firstUnit) {
        String[] samplers = {"uLights", "uClusters", "uIndices"};
        for (int i = 0; i < 3; i++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + firstUnit + i);
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, lightTextures[i]);
            program.setUniformInt(samplers[i], firstUnit + i);
        }
        program.setUniformVec2("uViewport", width, height);
        program.setUniformFloat("uNear", near);
        program.setUniformFloat("uLogFarOverNear", logFarOverNear);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    private void drawForwardOpaque() {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, hdrDepthFbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
        GL11.glDepthMask(true);
        GL11.glClearDepth(1.0);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDisable(GL11.GL_BLEND);
        forward.bind();
        forward.setUniformMat4("uProjection", projection);
        forward.setUniformFloat("uAlpha", 1.0f);
        bindLightUniforms(forward, 0);
        opaque.draw();
        forward.unbind();
    }

    private void drawGBuffer() {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, gbufferFbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glDepthMask(true);
        GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[]{0.0f, 0.0f, 0.0f, 0.0f});
        GL30.glClearBufferfv(GL11.GL_COLOR, 1, new float[]{0.0f, 0.0f, 0.0f, 0.0f});
        GL30.glClearBufferfv(GL11.GL_COLOR, 2, new float[]{0.0f, 0.0f, 0.0f, 0.0f});
        GL30.glClearBufferfv(GL11.GL_DEPTH, 0, new float[]{1.0f});
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDisable(GL11.GL_BLEND);
        gbuffer.bind();
        gbuffer.setUniformMat4("uProjection", projection);
        opaque.draw();
        gbuffer.unbind();
    }

    private void drawDeferredLighting() {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, hdrFbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        lighting.bind();
        lighting.setUniformInt("uAlbedoRt", 3);
        lighting.setUniformInt("uNormalMaterialRt", 4);
        lighting.setUniformInt("uEmissiveRt", 5);
        lighting.setUniformInt("uDepth", 6);
        GL20.glUniform4f(lighting.getUniformLocation("uProj"), projection[0], projection[5], projection[10],
                projection[14]);
        bindLightUniforms(lighting, 0);
        int[] textures = {gbufferTextures[0], gbufferTextures[1], gbufferTextures[2], depthTexture};
        for (int i = 0; i < 4; i++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE3 + i);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i]);
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL30.glBindVertexArray(emptyVao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        lighting.unbind();
    }

    private void drawTransparents() {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, hdrDepthFbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glCullFace(GL11.GL_BACK);
        forward.bind();
        forward.setUniformMat4("uProjection", projection);
        forward.setUniformFloat("uAlpha", transparentAlpha);
        bindLightUniforms(forward, 0);
        transparent.draw();
        forward.unbind();
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
    }

    private void drawTonemap() {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        tonemap.bind();
        tonemap.setUniformInt("uHdr", 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, hdrTexture);
        GL30.glBindVertexArray(emptyVao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        tonemap.unbind();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    @Override
    public void close() {
        forward.dispose();
        gbuffer.dispose();
        lighting.dispose();
        tonemap.dispose();
        opaque.dispose();
        transparent.dispose();
        GL30.glDeleteVertexArrays(emptyVao);
        GL11.glDeleteTextures(gbufferTextures);
        GL11.glDeleteTextures(new int[]{depthTexture, hdrTexture});
        GL30.glDeleteFramebuffers(new int[]{gbufferFbo, hdrFbo, hdrDepthFbo});
        GL15.glDeleteBuffers(lightBuffers);
        GL11.glDeleteTextures(lightTextures);
    }
}
