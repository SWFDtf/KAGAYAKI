package de.swfdtf.web.gpu;

import com.google.gson.Gson;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR;
import static org.lwjgl.glfw.GLFW.GLFW_FALSE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_TRUE;
import static org.lwjgl.glfw.GLFW.GLFW_VISIBLE;
import static org.lwjgl.glfw.GLFW.glfwCreateWindow;
import static org.lwjgl.glfw.GLFW.glfwDestroyWindow;
import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwMakeContextCurrent;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.glfw.GLFW.glfwWindowHint;
import static org.lwjgl.opengl.GL33C.GL_COLOR_ATTACHMENT0;
import static org.lwjgl.opengl.GL33C.GL_COMPILE_STATUS;
import static org.lwjgl.opengl.GL33C.GL_FALSE;
import static org.lwjgl.opengl.GL33C.GL_FRAGMENT_SHADER;
import static org.lwjgl.opengl.GL33C.GL_FRAMEBUFFER;
import static org.lwjgl.opengl.GL33C.GL_LINK_STATUS;
import static org.lwjgl.opengl.GL33C.GL_NEAREST;
import static org.lwjgl.opengl.GL33C.GL_RENDERER;
import static org.lwjgl.opengl.GL33C.GL_RGBA;
import static org.lwjgl.opengl.GL33C.GL_RGBA16F;
import static org.lwjgl.opengl.GL33C.GL_RGBA8;
import static org.lwjgl.opengl.GL33C.GL_TEXTURE0;
import static org.lwjgl.opengl.GL33C.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL33C.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL33C.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL33C.GL_TRIANGLES;
import static org.lwjgl.opengl.GL33C.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL33C.GL_VERSION;
import static org.lwjgl.opengl.GL33C.GL_VERTEX_SHADER;
import static org.lwjgl.opengl.GL33C.glActiveTexture;
import static org.lwjgl.opengl.GL33C.glAttachShader;
import static org.lwjgl.opengl.GL33C.glBindFramebuffer;
import static org.lwjgl.opengl.GL33C.glBindTexture;
import static org.lwjgl.opengl.GL33C.glBindVertexArray;
import static org.lwjgl.opengl.GL33C.glCompileShader;
import static org.lwjgl.opengl.GL33C.glCreateProgram;
import static org.lwjgl.opengl.GL33C.glCreateShader;
import static org.lwjgl.opengl.GL33C.glDrawArrays;
import static org.lwjgl.opengl.GL33C.glFramebufferTexture2D;
import static org.lwjgl.opengl.GL33C.glGenFramebuffers;
import static org.lwjgl.opengl.GL33C.glGenTextures;
import static org.lwjgl.opengl.GL33C.glGenVertexArrays;
import static org.lwjgl.opengl.GL33C.glGetProgramInfoLog;
import static org.lwjgl.opengl.GL33C.glGetProgrami;
import static org.lwjgl.opengl.GL33C.glGetShaderInfoLog;
import static org.lwjgl.opengl.GL33C.glGetShaderi;
import static org.lwjgl.opengl.GL33C.glGetString;
import static org.lwjgl.opengl.GL33C.glGetUniformLocation;
import static org.lwjgl.opengl.GL33C.glLinkProgram;
import static org.lwjgl.opengl.GL33C.glReadPixels;
import static org.lwjgl.opengl.GL33C.glShaderSource;
import static org.lwjgl.opengl.GL33C.glTexImage2D;
import static org.lwjgl.opengl.GL33C.glTexParameteri;
import static org.lwjgl.opengl.GL33C.glUniform1i;
import static org.lwjgl.opengl.GL33C.glUseProgram;
import static org.lwjgl.opengl.GL33C.glViewport;

/**
 * Desktop-OpenGL-Referenz zu {@link WebGpuRenderBackend} ({@code #1611}); eigener Prozess, weil GLFW unter macOS
 * den ersten Thread braucht. Argument: Bundle-Ordner; schreibt {@code reference.bin} (RGBA8).
 */
public final class GlPostFxReference {

    private static final String VERTEX = "#version 330 core\nvoid main() {\n"
            + "  gl_Position = vec4(float((gl_VertexID << 1) & 2) * 2.0 - 1.0, float(gl_VertexID & 2) * 2.0 - 1.0,"
            + " 0.0, 1.0);\n}\n";

    private GlPostFxReference() {
    }

    /**
     * Rendert den Plan aus {@code plan.json} auf {@code scene.bin}.
     *
     * @param args Bundle-Ordner
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args[0]);
        WebGpuRenderBackend.Plan plan = new Gson().fromJson(
                Files.readString(dir.resolve("plan.json"), StandardCharsets.UTF_8), WebGpuRenderBackend.Plan.class);
        if (!glfwInit()) {
            throw new IllegalStateException("GLFW");
        }
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
        long window = glfwCreateWindow(64, 64, "reference", 0, 0);
        glfwMakeContextCurrent(window);
        GL.createCapabilities();
        try {
            Files.write(dir.resolve("reference.bin"), render(plan, Files.readAllBytes(dir.resolve("scene.bin"))));
            System.out.println("GL " + glGetString(GL_VERSION) + " / " + glGetString(GL_RENDERER));
        } finally {
            glfwDestroyWindow(window);
            glfwTerminate();
        }
    }

    private static byte[] render(WebGpuRenderBackend.Plan plan, byte[] scene) {
        int width = plan.width();
        int height = plan.height();
        ByteBuffer pixels = MemoryUtil.memAlloc(scene.length);
        pixels.put(scene).flip();
        Map<String, Integer> textures = new HashMap<>();
        textures.put("scene", texture(GL_RGBA8, width, height, pixels));
        glBindVertexArray(glGenVertexArrays());
        glViewport(0, 0, width, height);
        for (WebGpuRenderBackend.Pass pass : plan.passes()) {
            textures.put(pass.output(), texture(GL_RGBA16F, width, height, null));
            draw(pass.glsl(), pass.inputs(), textures, textures.get(pass.output()));
        }
        int output = texture(GL_RGBA8, width, height, null);
        draw("#version 330 core\nuniform sampler2D t0;\nout vec4 color;\n"
                + "void main() { color = texelFetch(t0, ivec2(gl_FragCoord.xy), 0); }\n",
                List.of(plan.present()), textures, output);
        pixels.clear();
        glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        byte[] out = new byte[scene.length];
        pixels.get(out);
        MemoryUtil.memFree(pixels);
        return out;
    }

    private static int texture(int format, int width, int height, ByteBuffer data) {
        int id = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, id);
        glTexImage2D(GL_TEXTURE_2D, 0, format, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, data);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        return id;
    }

    private static void draw(String fragment, List<String> inputs, Map<String, Integer> textures, int target) {
        int program = glCreateProgram();
        glAttachShader(program, shader(GL_VERTEX_SHADER, VERTEX));
        glAttachShader(program, shader(GL_FRAGMENT_SHADER, fragment));
        glLinkProgram(program);
        if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE) {
            throw new IllegalStateException(glGetProgramInfoLog(program));
        }
        glUseProgram(program);
        for (int i = 0; i < inputs.size(); i++) {
            glActiveTexture(GL_TEXTURE0 + i);
            glBindTexture(GL_TEXTURE_2D, textures.get(inputs.get(i)));
            glUniform1i(glGetUniformLocation(program, "t" + i), i);
        }
        int framebuffer = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, target, 0);
        glDrawArrays(GL_TRIANGLES, 0, 3);
    }

    private static int shader(int type, String source) {
        int id = glCreateShader(type);
        glShaderSource(id, source);
        glCompileShader(id);
        if (glGetShaderi(id, GL_COMPILE_STATUS) == GL_FALSE) {
            throw new IllegalStateException(glGetShaderInfoLog(id) + "\n" + source);
        }
        return id;
    }
}
