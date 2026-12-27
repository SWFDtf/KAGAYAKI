package de.swfdtf.web.sub.org.lwjgl.opengl;

import de.swfdtf.web.desk.WebGlBridge;
import org.teavm.jso.JSBody;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Int32Array;
import org.teavm.jso.typedarrays.Int8Array;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/** Ersatz auf WebGL 2; nur was die Engine aufruft. */
public final class GL11 {

    private GL11() {
    }

    /** Siehe LWJGL. */
    public static void glBindTexture(int target, int texture) {
        WebGlBridge.bind("bindTexture", target, texture);
    }

    /** Siehe LWJGL. */
    public static void glBlendFunc(int s, int d) {
        WebGlBridge.call("blendFunc", new int[] {s, d});
    }

    /** Siehe LWJGL. */
    public static void glClear(int mask) {
        WebGlBridge.call("clear", new int[] {mask});
    }

    /** Siehe LWJGL. */
    public static void glDisable(int cap) {
        WebGlBridge.call("disable", new int[] {cap});
    }

    /** Siehe LWJGL. */
    public static void glEnable(int cap) {
        WebGlBridge.call("enable", new int[] {cap});
    }

    /** Siehe LWJGL. */
    public static void glDrawArrays(int mode, int first, int count) {
        WebGlBridge.call("drawArrays", new int[] {mode, first, count});
    }

    /** Siehe LWJGL. */
    public static void glPixelStorei(int name, int value) {
        WebGlBridge.call("pixelStorei", new int[] {name, value});
    }

    /** Siehe LWJGL. */
    public static void glScissor(int x, int y, int w, int h) {
        WebGlBridge.call("scissor", new int[] {x, y, w, h});
    }

    /** Siehe LWJGL. */
    public static void glViewport(int x, int y, int w, int h) {
        WebGlBridge.call("viewport", new int[] {x, y, w, h});
    }

    /** Siehe LWJGL. */
    public static void glTexParameteri(int target, int name, int value) {
        WebGlBridge.call("texParameteri", new int[] {target, name, value});
    }

    /** Siehe LWJGL. */
    public static void glReadBuffer(int mode) {
        WebGlBridge.call("readBuffer", new int[] {mode});
    }

    /** Siehe LWJGL. */
    public static void glClearColor(float r, float g, float b, float a) {
        clearColor(r, g, b, a);
    }

    /** Siehe LWJGL. */
    public static void glDepthMask(boolean write) {
        WebGlBridge.call("depthMask", new int[] {write ? 1 : 0});
    }

    /** Siehe LWJGL. */
    public static int glGenTextures() {
        return WebGlBridge.createTexture();
    }

    /** Siehe LWJGL. */
    public static void glDeleteTextures(int name) {
        WebGlBridge.delete("Texture", name);
    }

    /** Siehe LWJGL. */
    public static int glGetInteger(int name) {
        return WebGlBridge.integer(name, 0);
    }

    /** Siehe LWJGL. */
    public static void glTexImage2D(int target, int level, int internal, int w, int h, int border, int format,
            int type, ByteBuffer pixels) {
        WebGlBridge.texImage(target, level, internal, w, h, format, type, bytes(pixels));
    }

    /** Siehe LWJGL. */
    public static void glTexSubImage2D(int target, int level, int x, int y, int w, int h, int format, int type,
            ByteBuffer pixels) {
        WebGlBridge.texSubImage(target, level, x, y, w, h, format, type, bytes(pixels));
    }

    /** Siehe LWJGL. */
    public static void glReadPixels(int x, int y, int w, int h, int format, int type, ByteBuffer pixels) {
        Int8Array out = new Int8Array(pixels.remaining());
        WebGlBridge.readPixels(x, y, w, h, format, type, out);
        ByteBuffer view = pixels.duplicate();
        for (int i = 0; i < out.getLength(); i++) {
            view.put(out.get(i));
        }
    }

    /** Siehe LWJGL. */
    public static void glDrawElements(int mode, int count, int type, long offset) {
        WebGlBridge.call("drawElements", new int[] {mode, count, type, (int) offset});
    }

    /** Siehe LWJGL. */
    public static void glGetIntegerv(int name, int[] values) {
        for (int i = 0; i < values.length; i++) {
            values[i] = WebGlBridge.integer(name, i);
        }
    }

    /** Siehe LWJGL. */
    public static void glGetFloatv(int name, float[] values) {
        for (int i = 0; i < values.length; i++) {
            values[i] = WebGlBridge.decimal(name, i);
        }
    }

    /** Siehe LWJGL. */
    public static boolean glIsEnabled(int cap) {
        return WebGlBridge.isEnabled(cap);
    }

    @JSBody(params = {"r", "g", "b", "a"}, script = "kgl.gl.clearColor(r, g, b, a);")
    private static native void clearColor(float r, float g, float b, float a);

    private static Int8Array bytes(ByteBuffer pixels) {
        if (pixels == null) {
            return null;
        }
        byte[] copy = new byte[pixels.remaining()];
        pixels.duplicate().get(copy);
        return Int8Array.copyFromJavaArray(copy);
    }

    /** Siehe LWJGL. */
    public static String glGetString(int name) {
        return "WebGL 2";
    }

    /** Siehe LWJGL. */
    public static int glGetError() {
        return 0;
    }
}
