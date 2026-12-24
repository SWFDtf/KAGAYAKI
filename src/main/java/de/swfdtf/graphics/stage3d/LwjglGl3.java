package de.swfdtf.graphics.stage3d;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * {@link Gl3} ueber LWJGL (Desktop, OpenGL 3.3 Core). Benutzt nur Aufrufe, die auch der Android-Ersatz unter
 * {@code experiments/android-native} anbietet. Ein Netz ist sein Vertex-Array-Objekt.
 */
public final class LwjglGl3 implements Gl3 {

    private static final int[] QUERIES = {
        GL20.GL_CURRENT_PROGRAM, GL30.GL_VERTEX_ARRAY_BINDING, GL15.GL_ARRAY_BUFFER_BINDING,
        GL30.GL_FRAMEBUFFER_BINDING, GL13.GL_ACTIVE_TEXTURE, GL14.GL_BLEND_SRC_RGB, GL14.GL_BLEND_DST_RGB,
        GL14.GL_BLEND_SRC_ALPHA, GL14.GL_BLEND_DST_ALPHA, GL11.GL_DEPTH_WRITEMASK
    };
    private static final int[] CAPABILITIES = {DEPTH_TEST, CULL_FACE, BLEND, SCISSOR_TEST};

    private final Map<Integer, int[]> meshBuffers = new HashMap<>();
    private Boolean floatTargets;

    /** Erzeugt die Anbindung; der GL-Kontext wird erst beim ersten Aufruf gebraucht. */
    public LwjglGl3() {
    }

    @Override
    public String shaderHeader() {
        return "#version 330 core\n";
    }

    @Override
    public boolean supportsFloatTargets() {
        if (floatTargets == null) {
            // GLES 3.0 garantiert RGBA16F nicht als Zeichenziel: einmal ausprobieren.
            int previous = currentFramebuffer();
            int texture = createTexture(1, 1, TextureFormat.RGBA16F, null, false, false);
            try {
                deleteFramebuffer(createFramebuffer(texture, 0));
                floatTargets = true;
            } catch (IllegalStateException e) {
                floatTargets = false;
            }
            deleteTexture(texture);
            bindFramebuffer(previous);
        }
        return floatTargets;
    }

    @Override
    public int createProgram(String vertexBody, String fragmentBody) {
        int vertex = compile(GL20.GL_VERTEX_SHADER, shaderHeader() + vertexBody);
        int fragment = compile(GL20.GL_FRAGMENT_SHADER, shaderHeader() + fragmentBody);
        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vertex);
        GL20.glAttachShader(program, fragment);
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(vertex);
        GL20.glDeleteShader(fragment);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetProgramInfoLog(program);
            GL20.glDeleteProgram(program);
            throw new IllegalStateException("Shader-Bindefehler: " + log);
        }
        return program;
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("Shader-Fehler: " + log);
        }
        return shader;
    }

    @Override
    public void deleteProgram(int program) {
        GL20.glDeleteProgram(program);
    }

    @Override
    public void useProgram(int program) {
        GL20.glUseProgram(program);
    }

    @Override
    public int uniformLocation(int program, String name) {
        return GL20.glGetUniformLocation(program, name);
    }

    @Override
    public void uniform1i(int location, int value) {
        GL20.glUniform1i(location, value);
    }

    @Override
    public void uniform1f(int location, float value) {
        GL20.glUniform1f(location, value);
    }

    @Override
    public void uniform3fv(int location, float[] values) {
        GL20.glUniform3fv(location, values);
    }

    @Override
    public void uniform4fv(int location, float[] values) {
        GL20.glUniform4fv(location, values);
    }

    @Override
    public void uniformMatrix4fv(int location, float[] values) {
        GL20.glUniformMatrix4fv(location, false, values);
    }

    @Override
    public int createMesh(float[] vertices, int[] attributeSizes, int[] indices) {
        int array = GL30.glGenVertexArrays();
        int vertexBuffer = GL15.glGenBuffers();
        int indexBuffer = GL15.glGenBuffers();
        GL30.glBindVertexArray(array);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBuffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBuffer);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indices, GL15.GL_STATIC_DRAW);
        int stride = 0;
        for (int size : attributeSizes) {
            stride += size * Float.BYTES;
        }
        long offset = 0;
        for (int i = 0; i < attributeSizes.length; i++) {
            GL20.glEnableVertexAttribArray(i);
            GL20.glVertexAttribPointer(i, attributeSizes[i], GL11.GL_FLOAT, false, stride, offset);
            offset += (long) attributeSizes[i] * Float.BYTES;
        }
        GL30.glBindVertexArray(0);
        meshBuffers.put(array, new int[] {vertexBuffer, indexBuffer});
        return array;
    }

    @Override
    public void drawMesh(int mesh, int mode, int indexCount) {
        GL30.glBindVertexArray(mesh);
        GL11.glDrawElements(mode, indexCount, GL11.GL_UNSIGNED_INT, 0L);
    }

    @Override
    public void deleteMesh(int mesh) {
        int[] buffers = meshBuffers.remove(mesh);
        if (buffers != null) {
            GL30.glDeleteVertexArrays(mesh);
            GL15.glDeleteBuffers(buffers[0]);
            GL15.glDeleteBuffers(buffers[1]);
        }
    }

    @Override
    public int createTexture(int width, int height, TextureFormat format, byte[] pixels, boolean repeat,
                             boolean smooth) {
        int texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        int internal = switch (format) {
            case RGBA8 -> GL11.GL_RGBA8;
            case RGBA16F -> GL30.GL_RGBA16F;
            case DEPTH24 -> GL14.GL_DEPTH_COMPONENT24;
        };
        int layout = format == TextureFormat.DEPTH24 ? GL11.GL_DEPTH_COMPONENT : GL11.GL_RGBA;
        int type = switch (format) {
            case RGBA8 -> GL11.GL_UNSIGNED_BYTE;
            case RGBA16F -> GL30.GL_HALF_FLOAT;
            case DEPTH24 -> GL11.GL_UNSIGNED_INT;
        };
        ByteBuffer data = null;
        if (pixels != null) {
            data = MemoryUtil.memAlloc(pixels.length);
            data.put(pixels).flip();
        }
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internal, width, height, 0, layout, type, data);
        if (data != null) {
            MemoryUtil.memFree(data);
        }
        boolean mipmaps = smooth && pixels != null;
        int filter = smooth ? GL11.GL_LINEAR : GL11.GL_NEAREST;
        int wrap = repeat ? GL11.GL_REPEAT : GL13.GL_CLAMP_TO_EDGE;
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER,
                mipmaps ? GL11.GL_LINEAR_MIPMAP_LINEAR : filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, wrap);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, wrap);
        if (mipmaps) {
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        }
        return texture;
    }

    @Override
    public void bindTexture(int unit, int texture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
    }

    @Override
    public void deleteTexture(int texture) {
        GL11.glDeleteTextures(texture);
    }

    @Override
    public int createFramebuffer(int colorTexture, int depthTexture) {
        int framebuffer = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        if (colorTexture != 0) {
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    colorTexture, 0);
        } else {
            GL20.glDrawBuffers(GL11.GL_NONE);
            GL11.glReadBuffer(GL11.GL_NONE);
        }
        if (depthTexture != 0) {
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D,
                    depthTexture, 0);
        }
        int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
            GL30.glDeleteFramebuffers(framebuffer);
            throw new IllegalStateException("Zeichenziel unvollstaendig: " + status);
        }
        return framebuffer;
    }

    @Override
    public void bindFramebuffer(int framebuffer) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
    }

    @Override
    public int currentFramebuffer() {
        return GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
    }

    @Override
    public void deleteFramebuffer(int framebuffer) {
        GL30.glDeleteFramebuffers(framebuffer);
    }

    @Override
    public void viewport(int x, int y, int width, int height) {
        GL11.glViewport(x, y, width, height);
    }

    @Override
    public int[] currentViewport() {
        int[] box = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, box);
        return box;
    }

    @Override
    public void clear(int mask, float red, float green, float blue, float alpha) {
        GL11.glClearColor(red, green, blue, alpha);
        GL11.glClear(mask);
    }

    @Override
    public void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }

    @Override
    public void blendFunc(int source, int destination) {
        GL11.glBlendFunc(source, destination);
    }

    @Override
    public void depthMask(boolean write) {
        GL11.glDepthMask(write);
    }

    @Override
    public Runnable saveState() {
        int[] values = new int[QUERIES.length];
        for (int i = 0; i < values.length; i++) {
            values[i] = GL11.glGetInteger(QUERIES[i]);
        }
        boolean[] enabled = new boolean[CAPABILITIES.length];
        for (int i = 0; i < enabled.length; i++) {
            enabled[i] = GL11.glIsEnabled(CAPABILITIES[i]);
        }
        int[] viewport = currentViewport();
        float[] clearColor = new float[4];
        GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, clearColor);
        int[] textures = new int[2];
        for (int unit = 0; unit < textures.length; unit++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            textures[unit] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        }
        GL13.glActiveTexture(values[4]);
        return () -> {
            GL20.glUseProgram(values[0]);
            GL30.glBindVertexArray(values[1]);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, values[2]);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, values[3]);
            for (int unit = 0; unit < textures.length; unit++) {
                bindTexture(unit, textures[unit]);
            }
            GL13.glActiveTexture(values[4]);
            GL14.glBlendFuncSeparate(values[5], values[6], values[7], values[8]);
            GL11.glDepthMask(values[9] != 0);
            for (int i = 0; i < CAPABILITIES.length; i++) {
                setEnabled(CAPABILITIES[i], enabled[i]);
            }
            GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            GL11.glClearColor(clearColor[0], clearColor[1], clearColor[2], clearColor[3]);
        };
    }
}
