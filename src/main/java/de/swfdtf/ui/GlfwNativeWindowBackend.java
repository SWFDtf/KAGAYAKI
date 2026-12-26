package de.swfdtf.ui;

import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.Callbacks;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWMonitorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Native Implementierung von {@link NativeWindowBackend} über GLFW und OpenGL 3.3 Core ({@code #1223}).
 *
 * <p>Jedes Fenster erhält einen eigenen Kontext, der per {@code glfwCreateWindow(..., share)} in die Share-Group
 * des Studio-Hauptfensters aufgenommen wird; Texturen, Puffer und das Shader-Programm werden geteilt, VAOs je
 * Kontext angelegt. GL-Funktionszeiger werden je Kontext über {@link GLCapabilities} verwaltet. GLFW muss
 * initialisiert sein und alle Aufrufe müssen auf dem Hauptthread erfolgen (macOS: {@code -XstartOnFirstThread}).
 * Headless nicht testbar; die Logik wird über {@link SimulatedGlWindowBackend} geprüft.</p>
 */
public final class GlfwNativeWindowBackend implements NativeWindowBackend {

    private static final String VERTEX_SHADER = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            out vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
            """;
    private static final String FRAGMENT_SHADER = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uTexture;
            out vec4 fragColor;
            void main() {
                fragColor = texture(uTexture, vUv);
            }
            """;

    private final Map<Long, GLCapabilities> capabilities = new HashMap<>();
    private int sharedProgram;
    private final Map<Long, Pending> pending = new HashMap<>();

    private static final class Pending {
        private double scroll;
        private final List<Integer> keys = new ArrayList<>();
        private final StringBuilder typed = new StringBuilder();
    }

    /** Erzeugt das Backend (GLFW muss bereits initialisiert sein). */
    public GlfwNativeWindowBackend() {
    }

    @Override
    public List<MonitorDescriptor> monitors() {
        PointerBuffer handles = GLFW.glfwGetMonitors();
        List<MonitorDescriptor> result = new ArrayList<>();
        if (handles == null) {
            return result;
        }
        for (int i = 0; i < handles.limit(); i++) {
            long m = handles.get(i);
            int[] x = new int[1];
            int[] y = new int[1];
            int[] w = new int[1];
            int[] h = new int[1];
            float[] sx = new float[1];
            float[] sy = new float[1];
            GLFW.glfwGetMonitorWorkarea(m, x, y, w, h);
            GLFW.glfwGetMonitorContentScale(m, sx, sy);
            String name = GLFW.glfwGetMonitorName(m);
            result.add(new MonitorDescriptor(i, name == null ? "Monitor " + i : name, x[0], y[0], w[0], h[0],
                    sx[0], sy[0]));
        }
        return result;
    }

    @Override
    public long createWindow(String title, int x, int y, int width, int height, long shareWith) {
        GLFW.glfwDefaultWindowHints();
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 3);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_FORWARD_COMPAT, GLFW.GLFW_TRUE);
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_SCALE_TO_MONITOR, GLFW.GLFW_TRUE);
        long window = GLFW.glfwCreateWindow(width, height, title, MemoryUtil.NULL, shareWith);
        if (window == MemoryUtil.NULL) {
            throw new IllegalStateException("glfwCreateWindow fehlgeschlagen: " + title);
        }
        GLFW.glfwSetWindowPos(window, x, y);
        GLFW.glfwShowWindow(window);
        GLFW.glfwMakeContextCurrent(window);
        capabilities.put(window, GL.createCapabilities());
        // Ohne eigenes Warten: das Hauptfenster taktet die Bildrate.
        GLFW.glfwSwapInterval(0);
        Pending events = new Pending();
        pending.put(window, events);
        GLFW.glfwSetScrollCallback(window, (handle, dx, dy) -> events.scroll += dy);
        GLFW.glfwSetCharCallback(window, (handle, code) -> events.typed.appendCodePoint(code));
        GLFW.glfwSetKeyCallback(window, (handle, key, scan, action, mods) -> {
            if (action != GLFW.GLFW_RELEASE) {
                events.keys.add(key);
            }
        });
        return window;
    }

    @Override
    public boolean closeRequested(long window) {
        return GLFW.glfwWindowShouldClose(window);
    }

    @Override
    public Input input(long window) {
        double[] x = new double[1];
        double[] y = new double[1];
        GLFW.glfwGetCursorPos(window, x, y);
        int[] size = new int[2];
        int[] frame = framebufferSize(window);
        GLFW.glfwGetWindowSize(window, size, null);
        double scale = size[0] > 0 ? frame[0] / (double) size[0] : 1.0;
        boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        Pending events = pending.get(window);
        if (events == null) {
            return new Input(x[0] * scale, y[0] * scale, down, 0.0, List.of(), "");
        }
        Input input = new Input(x[0] * scale, y[0] * scale, down, events.scroll, List.copyOf(events.keys),
                events.typed.toString());
        events.scroll = 0.0;
        events.keys.clear();
        events.typed.setLength(0);
        return input;
    }

    @Override
    public void destroyWindow(long window) {
        capabilities.remove(window);
        if (pending.remove(window) != null) {
            Callbacks.glfwFreeCallbacks(window);
        }
        GLFW.glfwDestroyWindow(window);
    }

    @Override
    public void setWindowPosition(long window, int x, int y) {
        GLFW.glfwSetWindowPos(window, x, y);
    }

    @Override
    public void setWindowSize(long window, int width, int height) {
        GLFW.glfwSetWindowSize(window, width, height);
    }

    @Override
    public void setMonitorListener(Runnable listener) {
        GLFWMonitorCallback previous = GLFW.glfwSetMonitorCallback(null);
        GLFW.glfwSetMonitorCallback((monitor, event) -> {
            if (previous != null) {
                previous.invoke(monitor, event);
            }
            listener.run();
        });
    }

    @Override
    public int[] framebufferSize(long window) {
        int[] w = new int[1];
        int[] h = new int[1];
        GLFW.glfwGetFramebufferSize(window, w, h);
        return new int[] {w[0], h[0]};
    }

    @Override
    public void makeContextCurrent(long window) {
        GLFW.glfwMakeContextCurrent(window);
        GLCapabilities caps = capabilities.get(window);
        if (caps == null && window != MemoryUtil.NULL) {
            caps = GL.createCapabilities();
            capabilities.put(window, caps);
        }
        GL.setCapabilities(caps);
    }

    @Override
    public void swapBuffers(long window) {
        GLFW.glfwSwapBuffers(window);
    }

    @Override
    public int createTexture(int width, int height) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        return tex;
    }

    @Override
    public int createBuffer(float[] data) {
        int buffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        return buffer;
    }

    @Override
    public int createVertexArray(int buffer) {
        int vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 0, 0L);
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        return vao;
    }

    @Override
    public void viewport(int x, int y, int width, int height) {
        GL11.glViewport(x, y, width, height);
    }

    @Override
    public void drawTextured(int vertexArray, int texture, int vertexCount) {
        if (sharedProgram == 0) {
            sharedProgram = linkProgram();
        }
        GL20.glUseProgram(sharedProgram);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL30.glBindVertexArray(vertexArray);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, vertexCount);
        GL30.glBindVertexArray(0);
    }

    @Override
    public int getError() {
        return GL11.glGetError();
    }

    private static int linkProgram() {
        int vs = compile(GL20.GL_VERTEX_SHADER, VERTEX_SHADER);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER);
        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vs);
        GL20.glAttachShader(program, fs);
        GL20.glLinkProgram(program);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Programm-Link fehlgeschlagen: " + GL20.glGetProgramInfoLog(program));
        }
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        return program;
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Shader-Kompilierung fehlgeschlagen: "
                    + GL20.glGetShaderInfoLog(shader));
        }
        return shader;
    }
}
