package de.swfdtf.web.sub.org.lwjgl.stb;

import de.swfdtf.web.desk.Browser;
import org.teavm.jso.JSBody;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Int8Array;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * Ersatz über den Textsatz des Browsers. Schrifteinheit ist die Größe 1000; die Vorzeichen (y nach unten,
 * Unterlänge negativ) entsprechen stb.
 */
public final class STBTruetype {

    private static final float UNITS = 1000f;
    private static final Map<String, String> FAMILIES = new HashMap<>();

    private STBTruetype() {
    }

    /** Siehe LWJGL. */
    public static int stbtt_GetFontOffsetForIndex(ByteBuffer data, int index) {
        return 0;
    }

    /** Siehe LWJGL. */
    public static boolean stbtt_InitFont(STBTTFontinfo info, ByteBuffer data, int offset) {
        byte[] bytes = new byte[data.remaining()];
        data.duplicate().get(bytes);
        String key = bytes.length + "-" + java.util.Arrays.hashCode(bytes);
        String family = FAMILIES.get(key);
        if (family == null) {
            family = "kg-font-" + FAMILIES.size();
            if (Browser.loadFont(family, Int8Array.copyFromJavaArray(bytes)) == null) {
                family = "sans-serif";
            }
            FAMILIES.put(key, family);
        }
        info.family = family;
        return true;
    }

    /** Siehe LWJGL. */
    public static float stbtt_ScaleForPixelHeight(STBTTFontinfo info, float pixels) {
        Float32Array m = vertical(info.family);
        return pixels / (m.get(0) + m.get(1));
    }

    /** Siehe LWJGL. */
    public static void stbtt_GetFontVMetrics(STBTTFontinfo info, IntBuffer ascent, IntBuffer descent,
                                             IntBuffer lineGap) {
        Float32Array m = vertical(info.family);
        ascent.put(ascent.position(), Math.round(m.get(0)));
        descent.put(descent.position(), -Math.round(m.get(1)));
        lineGap.put(lineGap.position(), 0);
    }

    /** Siehe LWJGL. */
    public static int stbtt_FindGlyphIndex(STBTTFontinfo info, int codepoint) {
        return 1;
    }

    /** Siehe LWJGL. */
    public static void stbtt_GetCodepointHMetrics(STBTTFontinfo info, int codepoint, IntBuffer advance,
                                                  IntBuffer bearing) {
        Float32Array m = glyph(info.family, text(codepoint), UNITS);
        advance.put(advance.position(), Math.round(m.get(0)));
        bearing.put(bearing.position(), -Math.round(m.get(1)));
    }

    /** Siehe LWJGL. */
    public static int stbtt_GetCodepointKernAdvance(STBTTFontinfo info, int first, int second) {
        return 0;
    }

    /** Siehe LWJGL. */
    public static void stbtt_GetCodepointBitmapBox(STBTTFontinfo info, int codepoint, float scaleX, float scaleY,
                                                   IntBuffer x0, IntBuffer y0, IntBuffer x1, IntBuffer y1) {
        Float32Array m = glyph(info.family, text(codepoint), scaleY * UNITS);
        x0.put(x0.position(), (int) Math.floor(-m.get(1)));
        y0.put(y0.position(), (int) Math.floor(-m.get(3)));
        x1.put(x1.position(), (int) Math.ceil(m.get(2)));
        y1.put(y1.position(), (int) Math.ceil(m.get(4)));
    }

    /** Siehe LWJGL. */
    public static void stbtt_MakeCodepointBitmap(STBTTFontinfo info, ByteBuffer output, int width, int height,
                                                 int stride, float scaleX, float scaleY, int codepoint) {
        if (width <= 0 || height <= 0) {
            return;
        }
        Float32Array m = glyph(info.family, text(codepoint), scaleY * UNITS);
        Int8Array alpha = draw(info.family, text(codepoint), scaleY * UNITS, width, height,
                (int) Math.floor(-m.get(1)), (int) Math.floor(-m.get(3)));
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                output.put(output.position() + y * stride + x, alpha.get(y * width + x));
            }
        }
    }

    /** Siehe LWJGL. Der Browser zeichnet keine Glyphen-Nummern; der Aufrufer prüft das vorher. */
    public static void stbtt_GetGlyphHMetrics(STBTTFontinfo info, int glyph, IntBuffer advance, IntBuffer bearing) {
    }

    /** Siehe LWJGL. */
    public static void stbtt_GetGlyphBitmapBox(STBTTFontinfo info, int glyph, float scaleX, float scaleY,
                                               IntBuffer x0, IntBuffer y0, IntBuffer x1, IntBuffer y1) {
    }

    /** Siehe LWJGL. */
    public static void stbtt_MakeGlyphBitmap(STBTTFontinfo info, ByteBuffer output, int width, int height,
                                             int stride, float scaleX, float scaleY, int glyph) {
    }

    private static String text(int codepoint) {
        return new String(Character.toChars(codepoint));
    }

    // [Oberlänge, Unterlänge] bei Größe 1000.
    @JSBody(params = "family", script = "var c = window.kgText || (window.kgText = new OffscreenCanvas(1, 1)"
            + ".getContext('2d', {willReadFrequently: true})); c.font = '1000px \"' + family + '\"';"
            + "var m = c.measureText('Hg'); return new Float32Array([m.fontBoundingBoxAscent, "
            + "m.fontBoundingBoxDescent]);")
    private static native Float32Array vertical(String family);

    // [Vorschub, links, rechts, oben, unten] bei gegebener Größe.
    @JSBody(params = {"family", "text", "size"}, script = "var c = window.kgText || (window.kgText = "
            + "new OffscreenCanvas(1, 1).getContext('2d', {willReadFrequently: true}));"
            + "c.font = size + 'px \"' + family + '\"'; var m = c.measureText(text);"
            + "return new Float32Array([m.width, m.actualBoundingBoxLeft, m.actualBoundingBoxRight, "
            + "m.actualBoundingBoxAscent, m.actualBoundingBoxDescent]);")
    private static native Float32Array glyph(String family, String text, float size);

    @JSBody(params = {"family", "text", "size", "w", "h", "x0", "y0"}, script = "var k = window.kgGlyph || "
            + "(window.kgGlyph = new OffscreenCanvas(64, 64).getContext('2d', {willReadFrequently: true}));"
            + "k.canvas.width = w; k.canvas.height = h; k.font = size + 'px \"' + family + '\"';"
            + "k.fillStyle = '#fff'; k.fillText(text, -x0, -y0); var d = k.getImageData(0, 0, w, h).data;"
            + "var a = new Int8Array(w * h); for (var i = 0; i < w * h; i++) a[i] = d[i * 4 + 3]; return a;")
    private static native Int8Array draw(String family, String text, float size, int w, int h, int x0, int y0);
}
