package org.lwjgl.stb;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * Android-Ersatz fuer STBTruetype ueber {@link Paint}. Als Schrifteinheit dient die Groesse 1000; die
 * Vorzeichen (y nach unten, Unterlaenge negativ) entsprechen stb.
 */
public final class STBTruetype {

    private static final float UNITS = 1000f;
    private static final Map<String, Typeface> FACES = new HashMap<>();

    private STBTruetype() {
    }

    /** Siehe LWJGL. */
    public static int stbtt_GetFontOffsetForIndex(ByteBuffer data, int index) {
        return 0;
    }

    /** Siehe LWJGL. */
    public static synchronized boolean stbtt_InitFont(STBTTFontinfo info, ByteBuffer data, int offset) {
        byte[] bytes = new byte[data.remaining()];
        data.duplicate().get(bytes);
        String key = bytes.length + "-" + java.util.Arrays.hashCode(bytes);
        Typeface face = FACES.get(key);
        if (face == null) {
            try {
                File file = File.createTempFile("font", ".ttf");
                Files.write(file.toPath(), bytes);
                face = new Typeface.Builder(file).build();
                file.delete();
            } catch (IOException e) {
                return false;
            }
            if (face == null) {
                return false;
            }
            FACES.put(key, face);
        }
        info.paint.setTypeface(face);
        return true;
    }

    /** Siehe LWJGL. */
    public static float stbtt_ScaleForPixelHeight(STBTTFontinfo info, float pixels) {
        Paint.FontMetrics metrics = metrics(info);
        return pixels / (metrics.descent - metrics.ascent);
    }

    /** Siehe LWJGL. */
    public static void stbtt_GetFontVMetrics(STBTTFontinfo info, IntBuffer ascent, IntBuffer descent,
            IntBuffer lineGap) {
        Paint.FontMetrics metrics = metrics(info);
        ascent.put(ascent.position(), Math.round(-metrics.ascent));
        descent.put(descent.position(), Math.round(-metrics.descent));
        lineGap.put(lineGap.position(), Math.round(metrics.leading));
    }

    /** Siehe LWJGL. */
    public static int stbtt_FindGlyphIndex(STBTTFontinfo info, int codepoint) {
        return info.paint.hasGlyph(text(codepoint)) ? 1 : 0;
    }

    /** Siehe LWJGL. */
    public static void stbtt_GetCodepointHMetrics(STBTTFontinfo info, int codepoint, IntBuffer advance,
            IntBuffer bearing) {
        info.paint.setTextSize(UNITS);
        String glyph = text(codepoint);
        Rect box = new Rect();
        info.paint.getTextBounds(glyph, 0, glyph.length(), box);
        advance.put(advance.position(), Math.round(info.paint.measureText(glyph)));
        bearing.put(bearing.position(), box.left);
    }

    /** Siehe LWJGL. */
    public static int stbtt_GetCodepointKernAdvance(STBTTFontinfo info, int first, int second) {
        return 0;
    }

    /** Siehe LWJGL. */
    public static void stbtt_GetCodepointBitmapBox(STBTTFontinfo info, int codepoint, float scaleX, float scaleY,
            IntBuffer x0, IntBuffer y0, IntBuffer x1, IntBuffer y1) {
        info.paint.setTextSize(scaleY * UNITS);
        String glyph = text(codepoint);
        Rect box = new Rect();
        info.paint.getTextBounds(glyph, 0, glyph.length(), box);
        x0.put(x0.position(), box.left);
        y0.put(y0.position(), box.top);
        x1.put(x1.position(), box.right);
        y1.put(y1.position(), box.bottom);
    }

    /** Siehe LWJGL. */
    public static void stbtt_MakeCodepointBitmap(STBTTFontinfo info, ByteBuffer output, int width, int height,
            int stride, float scaleX, float scaleY, int codepoint) {
        if (width <= 0 || height <= 0) {
            return;
        }
        info.paint.setTextSize(scaleY * UNITS);
        String glyph = text(codepoint);
        Rect box = new Rect();
        info.paint.getTextBounds(glyph, 0, glyph.length(), box);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ALPHA_8);
        new Canvas(bitmap).drawText(glyph, -box.left, -box.top, info.paint);
        ByteBuffer pixels = ByteBuffer.allocate(bitmap.getByteCount());
        bitmap.copyPixelsToBuffer(pixels);
        int row = bitmap.getRowBytes();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                output.put(output.position() + y * stride + x, pixels.get(y * row + x));
            }
        }
        bitmap.recycle();
    }

    private static Paint.FontMetrics metrics(STBTTFontinfo info) {
        info.paint.setTextSize(UNITS);
        return info.paint.getFontMetrics();
    }

    private static String text(int codepoint) {
        return new String(Character.toChars(codepoint));
    }
}
