package org.lwjgl.opengl;

import android.opengl.GLES30;

import java.nio.FloatBuffer;

/** Android-Ersatz fuer die gleichnamige LWJGL-Klasse; nur was die Engine aufruft. */
public final class GL20 {

    /** Siehe LWJGL. */
    public static void glAttachShader(int p, int s) {
        GLES30.glAttachShader(p, s);
    }

    /** Siehe LWJGL. */
    public static void glCompileShader(int s) {
        GLES30.glCompileShader(s);
    }

    /** Siehe LWJGL. */
    public static void glDeleteProgram(int p) {
        GLES30.glDeleteProgram(p);
    }

    /** Siehe LWJGL. */
    public static void glDeleteShader(int s) {
        GLES30.glDeleteShader(s);
    }

    /** Siehe LWJGL. */
    public static void glDetachShader(int p, int s) {
        GLES30.glDetachShader(p, s);
    }

    /** Siehe LWJGL. */
    public static void glEnableVertexAttribArray(int i) {
        GLES30.glEnableVertexAttribArray(i);
    }

    /** Siehe LWJGL. */
    public static void glLinkProgram(int p) {
        GLES30.glLinkProgram(p);
    }

    /** Siehe LWJGL. */
    public static void glUniform1f(int l, float x) {
        GLES30.glUniform1f(l, x);
    }

    /** Siehe LWJGL. */
    public static void glUniform1i(int l, int x) {
        GLES30.glUniform1i(l, x);
    }

    /** Siehe LWJGL. */
    public static void glUniform2f(int l, float x, float y) {
        GLES30.glUniform2f(l, x, y);
    }

    /** Siehe LWJGL. */
    public static void glUniform4f(int l, float x, float y, float z, float w) {
        GLES30.glUniform4f(l, x, y, z, w);
    }

    /** Siehe LWJGL. */
    public static void glUseProgram(int p) {
        GLES30.glUseProgram(p);
    }

    /** Siehe LWJGL. */
    public static int glCreateProgram() {
        return GLES30.glCreateProgram();
    }

    /** Siehe LWJGL. */
    public static int glCreateShader(int type) {
        return GLES30.glCreateShader(type);
    }

    /** Siehe LWJGL. */
    public static String glGetProgramInfoLog(int id) {
        return GLES30.glGetProgramInfoLog(id);
    }

    /** Siehe LWJGL. */
    public static int glGetProgrami(int id, int name) {
        int[] value = new int[1];
        GLES30.glGetProgramiv(id, name, value, 0);
        return value[0];
    }

    /** Siehe LWJGL. */
    public static String glGetShaderInfoLog(int id) {
        return GLES30.glGetShaderInfoLog(id);
    }

    /** Siehe LWJGL. */
    public static int glGetShaderi(int id, int name) {
        int[] value = new int[1];
        GLES30.glGetShaderiv(id, name, value, 0);
        return value[0];
    }

    /** Siehe LWJGL. */
    public static int glGetUniformLocation(int program, CharSequence name) {
        return GLES30.glGetUniformLocation(program, name.toString());
    }

    /** Siehe LWJGL. */
    public static void glShaderSource(int shader, CharSequence source) {
        GLES30.glShaderSource(shader, source.toString().replace("#version 330 core",
                "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;"));
    }

    /** Siehe LWJGL. */
    public static void glUniformMatrix4fv(int location, boolean transpose, FloatBuffer value) {
        GLES30.glUniformMatrix4fv(location, value.remaining() / 16, transpose, value);
    }

    /** Siehe LWJGL. */
    public static void glUniformMatrix4fv(int location, boolean transpose, float[] value) {
        GLES30.glUniformMatrix4fv(location, value.length / 16, transpose, value, 0);
    }

    /** Siehe LWJGL. */
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long offset) {
        GLES30.glVertexAttribPointer(index, size, type, normalized, stride, (int) offset);
    }

    /** Siehe LWJGL. */
    public static void glUniform3fv(int location, float[] values) {
        GLES30.glUniform3fv(location, values.length / 3, values, 0);
    }

    /** Siehe LWJGL. */
    public static void glUniform4fv(int location, float[] values) {
        GLES30.glUniform4fv(location, values.length / 4, values, 0);
    }

    /** Siehe LWJGL. */
    public static void glDrawBuffers(int buffer) {
        GLES30.glDrawBuffers(1, new int[] {buffer}, 0);
    }
}
