package io.github.swfdtf.androidprobe;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;

/** Zeichnet Textkasten und Menuezeilen mit {@link StaticLayout} (Zeilenumbruch) in ein Bild. */
public final class TextPanel {

    private static final float MIN_TEXT_PIXELS = 12f;

    private TextPanel() {
    }

    /**
     * Ein abgerundeter Kasten; die Schrift schrumpft, bis er in {@code maxHeight} passt.
     *
     * @param title      erste Zeile (Sprecher) oder {@code null}
     * @param titleColor Farbe der ersten Zeile
     * @param text       Fliesstext
     * @param textColor  Farbe des Fliesstexts
     * @param width      Breite in Pixeln
     * @param maxHeight  groesste Hoehe in Pixeln
     * @param size       Wunsch-Schriftgroesse in Pixeln
     * @param center     zentriert (Menue)
     * @return das Bild, {@code width} breit und hoechstens {@code maxHeight} hoch
     */
    public static Bitmap render(String title, int titleColor, String text, int textColor, int width, int maxHeight,
                                float size, boolean center) {
        SpannableStringBuilder content = new SpannableStringBuilder();
        if (title != null) {
            content.append(title).append('\n');
            content.setSpan(new ForegroundColorSpan(titleColor), 0, title.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            content.setSpan(new StyleSpan(Typeface.BOLD), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        content.append(text);

        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(textColor);
        float textSize = size;
        StaticLayout layout;
        int pad;
        while (true) {
            paint.setTextSize(textSize);
            pad = Math.round(textSize * 0.5f);
            layout = StaticLayout.Builder.obtain(content, 0, content.length(), paint, Math.max(1, width - 2 * pad))
                    .setAlignment(center ? Layout.Alignment.ALIGN_CENTER : Layout.Alignment.ALIGN_NORMAL)
                    .build();
            if (layout.getHeight() + 2 * pad <= maxHeight || textSize <= MIN_TEXT_PIXELS) {
                break;
            }
            textSize *= 0.92f;
        }

        int height = Math.max(1, Math.min(maxHeight, layout.getHeight() + 2 * pad));
        Bitmap bitmap = Bitmap.createBitmap(Math.max(1, width), height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint box = new Paint(Paint.ANTI_ALIAS_FLAG);
        box.setColor(0xD0101218);
        canvas.drawRoundRect(0, 0, width, height, pad, pad, box);
        canvas.translate(pad, pad);
        layout.draw(canvas);
        return bitmap;
    }
}
