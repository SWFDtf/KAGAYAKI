package de.swfdtf.web.sub.org.lwjgl.stb;

import de.swfdtf.web.desk.Browser;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int8Array;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

/** Ersatz über den Bilddekoder des Browsers; liefert RGBA ohne Vormultiplikation. */
public final class STBImage {

    private STBImage() {
    }

    /** Siehe LWJGL. */
    public static boolean stbi_info_from_memory(ByteBuffer data, IntBuffer width, IntBuffer height, IntBuffer comp) {
        JSObject image = Browser.decodeImage(bytes(data));
        if (image == null) {
            return false;
        }
        put(width, width(image));
        put(height, height(image));
        put(comp, 4);
        return true;
    }

    /** Siehe LWJGL. */
    public static ByteBuffer stbi_load_from_memory(ByteBuffer data, IntBuffer width, IntBuffer height, IntBuffer comp,
                                                   int channels) {
        JSObject image = Browser.decodeImage(bytes(data));
        if (image == null) {
            return null;
        }
        put(width, width(image));
        put(height, height(image));
        put(comp, 4);
        byte[] rgba = pixels(image).copyToJavaArray();
        ByteBuffer pixels = ByteBuffer.allocateDirect(rgba.length).order(ByteOrder.nativeOrder());
        pixels.put(rgba);
        pixels.flip();
        return pixels;
    }

    /** Ohne Wirkung. */
    public static void stbi_image_free(ByteBuffer pixels) {
    }

    /** Siehe LWJGL. */
    public static String stbi_failure_reason() {
        return "Bild nicht lesbar";
    }

    @JSBody(params = "i", script = "return i.width;")
    private static native int width(JSObject image);

    @JSBody(params = "i", script = "return i.height;")
    private static native int height(JSObject image);

    @JSBody(params = "i", script = "return i.data;")
    private static native Int8Array pixels(JSObject image);

    private static Int8Array bytes(ByteBuffer data) {
        byte[] bytes = new byte[data.remaining()];
        data.duplicate().get(bytes);
        return Int8Array.copyFromJavaArray(bytes);
    }

    private static void put(IntBuffer buffer, int value) {
        buffer.put(buffer.position(), value);
    }
}
