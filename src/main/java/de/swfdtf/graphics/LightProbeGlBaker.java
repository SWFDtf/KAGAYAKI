package de.swfdtf.graphics;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.List;

/**
 * GPU-Baker für Light-Probe-Gitter ({@code #3850}) auf OpenGL 3.3/4.1 (ohne Compute): ein Fullscreen-Draw in eine
 * {@code RGBA32F}-Textur, ein Fragment je (Probe, SH-Koeffizient). Der Shader integriert
 * {@link LightProbeBaker#DEFAULT_DIRECTIONS} Fibonacci-Strahlen gegen die analytische {@link LightProbeScene}. Die
 * Textur ist {@code 9 · countX} breit und {@code countY · countZ} hoch (Koeffizient = {@code x % 9}).
 * Ein aktueller GL-Kontext ist erforderlich.
 */
public final class LightProbeGlBaker {

    private static final String VERTEX = """
            #version 330 core
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /** Fragment-Shader: SH-Projektion der Strahldichte (gleiche Formeln wie {@link LightProbeScene}). */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            #define MAXP 8
            uniform ivec3 uCount;
            uniform vec3 uOrigin;
            uniform vec3 uSpacing;
            uniform int uDirs;
            uniform vec3 uZenith;
            uniform vec3 uHorizon;
            uniform vec3 uGround;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform int uSphereCount;
            uniform vec4 uSphere[MAXP];
            uniform vec3 uSphereAlbedo[MAXP];
            uniform vec3 uSphereEmit[MAXP];
            uniform int uBoxCount;
            uniform vec3 uBoxMin[MAXP];
            uniform vec3 uBoxMax[MAXP];
            uniform vec3 uBoxAlbedo[MAXP];
            uniform vec3 uBoxEmit[MAXP];
            out vec4 oColor;

            vec3 sky(vec3 d) {
                vec3 far = d.y >= 0.0 ? uZenith : uGround;
                float glow = 0.25 * pow(max(dot(d, uSunDir), 0.0), 8.0);
                return uHorizon + (far - uHorizon) * abs(d.y) + uSunColor * glow;
            }

            vec3 radiance(vec3 o, vec3 d) {
                float best = 1e30;
                vec3 albedo = vec3(0.0);
                vec3 emit = vec3(0.0);
                vec3 n = vec3(0.0);
                bool hit = false;
                for (int s = 0; s < uSphereCount; s++) {
                    vec3 oc = o - uSphere[s].xyz;
                    float b = dot(oc, d);
                    float c = dot(oc, oc) - uSphere[s].w * uSphere[s].w;
                    float disc = b * b - c;
                    if (disc < 0.0) {
                        continue;
                    }
                    float t = -b - sqrt(disc);
                    if (t > 1e-4 && t < best) {
                        best = t;
                        hit = true;
                        albedo = uSphereAlbedo[s];
                        emit = uSphereEmit[s];
                        n = (oc + t * d) / uSphere[s].w;
                    }
                }
                vec3 sd = vec3(abs(d.x) < 1e-8 ? (d.x < 0.0 ? -1e-8 : 1e-8) : d.x,
                          abs(d.y) < 1e-8 ? (d.y < 0.0 ? -1e-8 : 1e-8) : d.y,
                          abs(d.z) < 1e-8 ? (d.z < 0.0 ? -1e-8 : 1e-8) : d.z);
                for (int b = 0; b < uBoxCount; b++) {
                    vec3 t1 = (uBoxMin[b] - o) / sd;
                    vec3 t2 = (uBoxMax[b] - o) / sd;
                    vec3 tn3 = min(t1, t2);
                    float tn = max(max(tn3.x, tn3.y), tn3.z);
                    vec3 tf3 = max(t1, t2);
                    float tf = min(min(tf3.x, tf3.y), tf3.z);
                    if (tn <= tf && tn > 1e-4 && tn < best) {
                        best = tn;
                        hit = true;
                        albedo = uBoxAlbedo[b];
                        emit = uBoxEmit[b];
                        if (tn == tn3.x) {
                            n = vec3(-sign(sd.x), 0.0, 0.0);
                        } else if (tn == tn3.y) {
                            n = vec3(0.0, -sign(sd.y), 0.0);
                        } else {
                            n = vec3(0.0, 0.0, -sign(sd.z));
                        }
                    }
                }
                if (!hit) {
                    return sky(d);
                }
                return emit + albedo * (sky(n) + uSunColor * max(dot(n, uSunDir), 0.0));
            }

            float basis(int c, vec3 d) {
                if (c == 0) return 0.282095;
                if (c == 1) return 0.488603 * d.y;
                if (c == 2) return 0.488603 * d.z;
                if (c == 3) return 0.488603 * d.x;
                if (c == 4) return 1.092548 * d.x * d.y;
                if (c == 5) return 1.092548 * d.y * d.z;
                if (c == 6) return 0.315392 * (3.0 * d.z * d.z - 1.0);
                if (c == 7) return 1.092548 * d.x * d.z;
                return 0.546274 * (d.x * d.x - d.y * d.y);
            }

            void main() {
                ivec2 px = ivec2(gl_FragCoord.xy);
                int c = px.x % 9;
                int ix = px.x / 9;
                int iy = px.y % uCount.y;
                int iz = px.y / uCount.y;
                vec3 pos = uOrigin + vec3(ix, iy, iz) * uSpacing;
                vec3 acc = vec3(0.0);
                for (int i = 0; i < uDirs; i++) {
                    float y = 1.0 - (float(i) + 0.5) * 2.0 / float(uDirs);
                    float r = sqrt(max(0.0, 1.0 - y * y));
                    float phi = float(i) * 2.399963229728653;
                    vec3 d = vec3(cos(phi) * r, y, sin(phi) * r);
                    acc += radiance(pos, d) * basis(c, d);
                }
                oColor = vec4(acc * (4.0 * 3.14159265358979 / float(uDirs)), 1.0);
            }
            """;

    private LightProbeGlBaker() {
    }

    /**
     * Backt das Gitter auf der GPU und liest das Ergebnis zurück; Probes in Geometrie werden aufgefüllt.
     *
     * @param grid       Gitter (wird beschrieben)
     * @param scene      Szene
     * @param directions Strahlenzahl je Probe
     * @throws IllegalStateException bei Shader-/FBO-Fehlern
     */
    public static void bake(LightProbeGrid grid, LightProbeScene scene, int directions) {
        int width = grid.countX() * LightProbeGrid.COEFFS;
        int height = grid.countY() * grid.countZ();
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, width, height, 0, GL11.GL_RGBA, GL11.GL_FLOAT,
                (ByteBuffer) null);
        int fbo = GL30.glGenFramebuffers();
        int vao = GL30.glGenVertexArrays();
        int prog = 0;
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        int[] oldFbo = new int[1];
        GL11.glGetIntegerv(GL30.GL_FRAMEBUFFER_BINDING, oldFbo);
        try {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
            if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
                throw new IllegalStateException("FBO für den Probe-Baker unvollständig");
            }
            GL11.glViewport(0, 0, width, height);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            prog = program();
            GL20.glUseProgram(prog);
            upload(prog, grid, scene, directions);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            FloatBuffer out = BufferUtils.createFloatBuffer(width * height * 4);
            GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_FLOAT, out);
            copy(grid, scene, out);
        } finally {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, oldFbo[0]);
            GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            GL20.glUseProgram(0);
            if (prog != 0) {
                GL20.glDeleteProgram(prog);
            }
            GL30.glBindVertexArray(0);
            GL30.glDeleteVertexArrays(vao);
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(tex);
        }
        grid.fillInvalid();
    }

    private static void copy(LightProbeGrid grid, LightProbeScene scene, FloatBuffer out) {
        int width = grid.countX() * LightProbeGrid.COEFFS;
        for (int k = 0; k < grid.countZ(); k++) {
            for (int j = 0; j < grid.countY(); j++) {
                for (int i = 0; i < grid.countX(); i++) {
                    int idx = grid.index(i, j, k);
                    double[] p = grid.position(idx);
                    if (scene.isSolid(p[0], p[1], p[2])) {
                        grid.markInvalid(idx);
                        continue;
                    }
                    double[] sh = new double[LightProbeGrid.STRIDE];
                    int row = k * grid.countY() + j;
                    for (int c = 0; c < LightProbeGrid.COEFFS; c++) {
                        int texel = (row * width + i * LightProbeGrid.COEFFS + c) * 4;
                        sh[c * 3] = out.get(texel);
                        sh[c * 3 + 1] = out.get(texel + 1);
                        sh[c * 3 + 2] = out.get(texel + 2);
                    }
                    grid.setProbe(idx, sh);
                }
            }
        }
    }

    private static int program() {
        int vs = compile(GL20.GL_VERTEX_SHADER, VERTEX);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, FRAGMENT_GLSL);
        int prog = GL20.glCreateProgram();
        GL20.glAttachShader(prog, vs);
        GL20.glAttachShader(prog, fs);
        GL20.glLinkProgram(prog);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetProgramInfoLog(prog);
            GL20.glDeleteProgram(prog);
            throw new IllegalStateException("Probe-Baker-Link-Fehler: " + log);
        }
        return prog;
    }

    private static int compile(int type, String source) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(id);
            GL20.glDeleteShader(id);
            throw new IllegalStateException("Probe-Baker-Shader-Fehler: " + log);
        }
        return id;
    }

    private static void upload(int prog, LightProbeGrid grid, LightProbeScene scene, int directions) {
        double[] first = grid.position(0);
        double[] second = grid.position(grid.probeCount() - 1);
        double sx = grid.countX() > 1 ? (second[0] - first[0]) / (grid.countX() - 1) : 1.0;
        double sy = grid.countY() > 1 ? (second[1] - first[1]) / (grid.countY() - 1) : 1.0;
        double sz = grid.countZ() > 1 ? (second[2] - first[2]) / (grid.countZ() - 1) : 1.0;
        GL20.glUniform3i(loc(prog, "uCount"), grid.countX(), grid.countY(), grid.countZ());
        GL20.glUniform3f(loc(prog, "uOrigin"), (float) first[0], (float) first[1], (float) first[2]);
        GL20.glUniform3f(loc(prog, "uSpacing"), (float) sx, (float) sy, (float) sz);
        GL20.glUniform1i(loc(prog, "uDirs"), directions);
        rgb(prog, "uZenith", scene.zenith());
        rgb(prog, "uHorizon", scene.horizon());
        rgb(prog, "uGround", scene.ground());
        double[] sun = scene.sunDir();
        GL20.glUniform3f(loc(prog, "uSunDir"), (float) sun[0], (float) sun[1], (float) sun[2]);
        rgb(prog, "uSunColor", scene.sunColor());
        List<LightProbeScene.Sphere> spheres = scene.spheres();
        List<LightProbeScene.Box> boxes = scene.boxes();
        GL20.glUniform1i(loc(prog, "uSphereCount"), spheres.size());
        GL20.glUniform1i(loc(prog, "uBoxCount"), boxes.size());
        int max = LightProbeScene.MAX_PRIMITIVES;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer sph = stack.mallocFloat(max * 4);
            FloatBuffer sphA = stack.mallocFloat(max * 3);
            FloatBuffer sphE = stack.mallocFloat(max * 3);
            FloatBuffer bMin = stack.mallocFloat(max * 3);
            FloatBuffer bMax = stack.mallocFloat(max * 3);
            FloatBuffer bA = stack.mallocFloat(max * 3);
            FloatBuffer bE = stack.mallocFloat(max * 3);
            for (int i = 0; i < max; i++) {
                if (i < spheres.size()) {
                    LightProbeScene.Sphere s = spheres.get(i);
                    sph.put((float) s.x()).put((float) s.y()).put((float) s.z()).put((float) s.radius());
                    put(sphA, s.albedo());
                    put(sphE, s.emission());
                } else {
                    sph.put(0).put(0).put(0).put(0);
                    put(sphA, null);
                    put(sphE, null);
                }
                if (i < boxes.size()) {
                    LightProbeScene.Box b = boxes.get(i);
                    bMin.put((float) b.minX()).put((float) b.minY()).put((float) b.minZ());
                    bMax.put((float) b.maxX()).put((float) b.maxY()).put((float) b.maxZ());
                    put(bA, b.albedo());
                    put(bE, b.emission());
                } else {
                    bMin.put(0).put(0).put(0);
                    bMax.put(0).put(0).put(0);
                    put(bA, null);
                    put(bE, null);
                }
            }
            GL20.glUniform4fv(loc(prog, "uSphere"), sph.flip());
            GL20.glUniform3fv(loc(prog, "uSphereAlbedo"), sphA.flip());
            GL20.glUniform3fv(loc(prog, "uSphereEmit"), sphE.flip());
            GL20.glUniform3fv(loc(prog, "uBoxMin"), bMin.flip());
            GL20.glUniform3fv(loc(prog, "uBoxMax"), bMax.flip());
            GL20.glUniform3fv(loc(prog, "uBoxAlbedo"), bA.flip());
            GL20.glUniform3fv(loc(prog, "uBoxEmit"), bE.flip());
        }
    }

    private static void put(FloatBuffer buf, LightProbeScene.Rgb c) {
        if (c == null) {
            buf.put(0).put(0).put(0);
        } else {
            buf.put((float) c.r()).put((float) c.g()).put((float) c.b());
        }
    }

    private static void rgb(int prog, String name, LightProbeScene.Rgb c) {
        GL20.glUniform3f(loc(prog, name), (float) c.r(), (float) c.g(), (float) c.b());
    }

    private static int loc(int prog, String name) {
        return GL20.glGetUniformLocation(prog, name);
    }
}
