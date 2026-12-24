package org.lwjgl.stb;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

/** Android-Ersatz fuer STBImage ueber {@link BitmapFactory}; liefert immer RGBA ohne Vormultiplikation. */
public final class STBImage {

    private STBImage() {
    }

    /** Siehe LWJGL. */
    public static boolean stbi_info_from_memory(ByteBuffer data, IntBuffer width, IntBuffer height, IntBuffer comp) {
        byte[] bytes = bytes(data);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        if (options.outWidth <= 0) {
            return false;
        }
        put(width, options.outWidth);
        put(height, options.outHeight);
        put(comp, 4);
        return true;
    }

    /** Siehe LWJGL. */
    public static ByteBuffer stbi_load_from_memory(ByteBuffer data, IntBuffer width, IntBuffer height, IntBuffer comp,
            int channels) {
        byte[] bytes = bytes(data);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inPremultiplied = false;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        if (bitmap == null) {
            return null;
        }
        put(width, bitmap.getWidth());
        put(height, bitmap.getHeight());
        put(comp, 4);
        ByteBuffer pixels = ByteBuffer.allocateDirect(bitmap.getWidth() * bitmap.getHeight() * 4)
                .order(ByteOrder.nativeOrder());
        bitmap.copyPixelsToBuffer(pixels);
        bitmap.recycle();
        pixels.flip();
        return pixels;
    }

    /** Siehe LWJGL. */
    public static void stbi_image_free(ByteBuffer pixels) {
    }

    /** Siehe LWJGL. */
    public static String stbi_failure_reason() {
        return "Bild nicht lesbar";
    }

    private static byte[] bytes(ByteBuffer data) {
        byte[] bytes = new byte[data.remaining()];
        data.duplicate().get(bytes);
        return bytes;
    }

    private static void put(IntBuffer buffer, int value) {
        buffer.put(buffer.position(), value);
    }
}
