package de.swfdtf.web.sub.org.lwjgl.opengl;

import de.swfdtf.web.desk.WebGlBridge;
import org.teavm.jso.typedarrays.Float32Array;

import java.nio.FloatBuffer;

/** Ersatz auf WebGL 2. */
public final class GL20 {

    private GL20() {
    }

    /** Siehe LWJGL. */
    public static void glAttachShader(int p, int s) {
        WebGlBridge.shader("attachShader", p, s);
    }

    /** Siehe LWJGL. */
    public static void glDetachShader(int p, int s) {
        WebGlBridge.shader("detachShader", p, s);
    }

    /** Siehe LWJGL. */
    public static void glCompileShader(int s) {
        WebGlBridge.object("compileShader", s);
    }

    /** Siehe LWJGL. */
    public static void glLinkProgram(int p) {
        WebGlBridge.object("linkProgram", p);
    }

    /** Siehe LWJGL. */
    public static void glUseProgram(int p) {
        WebGlBridge.object("useProgram", p);
    }

    /** Siehe LWJGL. */
    public static void glDeleteProgram(int p) {
        WebGlBridge.delete("Program", p);
    }

    /** Siehe LWJGL. */
    public static void glDeleteShader(int s) {
        WebGlBridge.delete("Shader", s);
    }

    /** Siehe LWJGL. */
    public static void glEnableVertexAttribArray(int i) {
        WebGlBridge.call("enableVertexAttribArray", new int[] {i});
    }

    /** Siehe LWJGL. */
    public static void glUniform1f(int l, float x) {
        WebGlBridge.uniform("uniform1f", l, x, 0, 0, 0);
    }

    /** Siehe LWJGL. */
    public static void glUniform1i(int l, int x) {
        WebGlBridge.uniform("uniform1i", l, x, 0, 0, 0);
    }

    /** Siehe LWJGL. */
    public static void glUniform2f(int l, float x, float y) {
        WebGlBridge.uniform("uniform2f", l, x, y, 0, 0);
    }

    /** Siehe LWJGL. */
    public static void glUniform4f(int l, float x, float y, float z, float w) {
        WebGlBridge.uniform("uniform4f", l, x, y, z, w);
    }

    /** Siehe LWJGL. */
    public static void glShaderSource(int shader, CharSequence source) {
        WebGlBridge.shaderSource(shader, source.toString().replace("#version 330 core",
                "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;"));
    }

    /** Siehe LWJGL. */
    public static void glUniformMatrix4fv(int location, boolean transpose, float[] value) {
        WebGlBridge.uniformMatrix(location, transpose, Float32Array.copyFromJavaArray(value));
    }

    /** Siehe LWJGL. */
    public static void glUniformMatrix4fv(int location, boolean transpose, FloatBuffer value) {
        float[] copy = new float[value.remaining()];
        value.duplicate().get(copy);
        glUniformMatrix4fv(location, transpose, copy);
    }

    /** Siehe LWJGL. */
    public static void glUniform3fv(int location, float[] values) {
        WebGlBridge.uniformArray("uniform3fv", location, Float32Array.copyFromJavaArray(values));
    }

    /** Siehe LWJGL. */
    public static void glUniform4fv(int location, float[] values) {
        WebGlBridge.uniformArray("uniform4fv", location, Float32Array.copyFromJavaArray(values));
    }

    /** Siehe LWJGL. */
    public static void glDrawBuffers(int buffer) {
        WebGlBridge.drawBuffers(buffer);
    }

    /** Siehe LWJGL. */
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride,
            long offset) {
        WebGlBridge.attribPointer(index, size, type, normalized, stride, (int) offset);
    }

    /** Siehe LWJGL. */
    public static int glCreateProgram() {
        return WebGlBridge.createProgram();
    }

    /** Siehe LWJGL. */
    public static int glCreateShader(int type) {
        return WebGlBridge.createShader(type);
    }

    /** Siehe LWJGL. */
    public static String glGetProgramInfoLog(int id) {
        return WebGlBridge.infoLog(true, id);
    }

    /** Siehe LWJGL. */
    public static String glGetShaderInfoLog(int id) {
        return WebGlBridge.infoLog(false, id);
    }

    /** Siehe LWJGL. */
    public static int glGetProgrami(int id, int name) {
        return WebGlBridge.status(true, id, name);
    }

    /** Siehe LWJGL. */
    public static int glGetShaderi(int id, int name) {
        return WebGlBridge.status(false, id, name);
    }

    /** Siehe LWJGL. */
    public static int glGetUniformLocation(int program, CharSequence name) {
        return WebGlBridge.uniformLocation(program, name.toString());
    }
}
