package org.lwjgl.stb;

import android.graphics.Bitmap;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;

/** Android-Ersatz fuer STBImageWrite (nur RGBA ohne Zeilenfuellung). */
public final class STBImageWrite {

    private STBImageWrite() {
    }

    /** Siehe LWJGL. */
    public static boolean stbi_write_png(CharSequence path, int width, int height, int comp, ByteBuffer data,
            int stride) {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        bitmap.setPremultiplied(false);
        bitmap.copyPixelsFromBuffer(data.duplicate());
        try (OutputStream out = new FileOutputStream(path.toString())) {
            return bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (IOException e) {
            return false;
        }
    }
}
