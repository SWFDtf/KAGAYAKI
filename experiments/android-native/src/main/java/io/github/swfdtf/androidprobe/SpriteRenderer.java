package io.github.swfdtf.androidprobe;

import android.graphics.Bitmap;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.util.Log;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Zeichnet genau ein texturiertes Rechteck mit GLES 3.0. */
public final class SpriteRenderer implements GLSurfaceView.Renderer {

    private static final String VERTEX = """
            #version 300 es
            layout(location = 0) in vec2 pos;
            uniform vec2 scale;
            out vec2 uv;
            void main() {
                uv = vec2(pos.x * 0.5 + 0.5, 0.5 - pos.y * 0.5);
                gl_Position = vec4(pos * scale, 0.0, 1.0);
            }
            """;
    private static final String FRAGMENT = """
            #version 300 es
            precision mediump float;
            uniform sampler2D tex;
            in vec2 uv;
            out vec4 color;
            void main() {
                color = texture(tex, uv);
            }
            """;

    private final FloatBuffer quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer()
            .put(new float[] {-1, -1, 1, -1, -1, 1, 1, 1});
    private Bitmap bitmap;
    private boolean dirty;
    private int program;
    private int texture;
    private int width = 1;
    private int height = 1;

    /**
     * Setzt das naechste Sprite; aus jedem Thread aufrufbar.
     *
     * @param next Bild
     */
    public synchronized void setSprite(Bitmap next) {
        bitmap = next;
        dirty = true;
    }

    @Override
    public synchronized void onSurfaceCreated(GL10 gl, EGLConfig config) {
        program = GLES30.glCreateProgram();
        for (int type : new int[] {GLES30.GL_VERTEX_SHADER, GLES30.GL_FRAGMENT_SHADER}) {
            int shader = GLES30.glCreateShader(type);
            GLES30.glShaderSource(shader, type == GLES30.GL_VERTEX_SHADER ? VERTEX : FRAGMENT);
            GLES30.glCompileShader(shader);
            GLES30.glAttachShader(program, shader);
        }
        GLES30.glLinkProgram(program);
        int[] ids = new int[1];
        GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, ids, 0);
        Log.i("Probe", "GL " + GLES30.glGetString(GLES30.GL_VERSION) + " link=" + ids[0]);
        GLES30.glGenTextures(1, ids, 0);
        texture = ids[0];
        dirty = bitmap != null;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int newWidth, int newHeight) {
        width = newWidth;
        height = newHeight;
        GLES30.glViewport(0, 0, newWidth, newHeight);
    }

    @Override
    public synchronized void onDrawFrame(GL10 gl) {
        GLES30.glClearColor(0.09f, 0.10f, 0.14f, 1f);
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);
        if (bitmap == null) {
            return;
        }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture);
        if (dirty) {
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR);
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0);
            dirty = false;
        }
        GLES30.glEnable(GLES30.GL_BLEND);
        GLES30.glBlendFunc(GLES30.GL_ONE, GLES30.GL_ONE_MINUS_SRC_ALPHA);
        GLES30.glUseProgram(program);
        float h = 0.95f;
        float w = h * height / width * bitmap.getWidth() / bitmap.getHeight();
        GLES30.glUniform2f(GLES30.glGetUniformLocation(program, "scale"), w, h);
        quad.position(0);
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 0, quad);
        GLES30.glEnableVertexAttribArray(0);
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4);
    }
}
