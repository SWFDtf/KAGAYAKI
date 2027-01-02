package de.swfdtf.graphics;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.TextAttribute;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #2631}: arabisches Shaping auf drei Schriften. Referenz für Glyphen und Positionen ist das HarfBuzz
 * im JDK, die Golden-Bilder zeigen die eigenen Konturen.
 */
class Chapter9ArabicShapingTest {

    private static final Path FONTS = Path.of("src/test/resources/fonts/arabic");

    private static final List<String> TEXTS = List.of("لا", "لأ", "لإِ", "لآ", "بلا", "فَلَا", "سلام", "بِسْمِ",
            "مُحَمَّدٌ", "العَرَبِيَّة", "كتاب", "الله", "للَّهِ", "مرحبا بالعالم", "قُرْآنٌ",
            "الرَّحْمَٰنِ", "الرَّحِيمِ",
            "يَسْتَهْزِئُونَ", "ضَظَغ", "تجربة النصوص العربية", "هههه", "ميم", "فِي", "شَيْءٌ", "إِيَّاكَ",
            "نَسْتَعِينُ", "ـبـ", "١٢٣", "كَلَّا", "لَلْأَرْضِ");

    @ParameterizedTest
    @ValueSource(strings = {"NotoNaskhArabic", "Amiri-Regular", "Cairo"})
    void glyphsAndPositionsMatchHarfBuzz(String name) throws IOException, FontFormatException {
        Path file = FONTS.resolve(name + ".ttf");
        OpenTypeFontFile font = OpenTypeFontFile.parse(Files.readAllBytes(file));
        Font reference = Font.createFont(Font.TRUETYPE_FONT, file.toFile()).deriveFont((float) font.unitsPerEm())
                .deriveFont(Map.of(TextAttribute.KERNING, TextAttribute.KERNING_ON));
        for (String text : TEXTS) {
            char[] chars = text.toCharArray();
            GlyphVector vector = reference.layoutGlyphVector(new FontRenderContext(null, false, true), chars, 0,
                    chars.length, Font.LAYOUT_RIGHT_TO_LEFT);
            List<String> expected = new ArrayList<>();
            for (int i = 0; i < vector.getNumGlyphs(); i++) {
                if (vector.getGlyphCode(i) < 0xFFFE) {
                    expected.add(vector.getGlyphCode(i) + "@" + Math.round(vector.getGlyphPosition(i).getX()) + ","
                            + -Math.round(vector.getGlyphPosition(i).getY()));
                }
            }
            List<String> actual = new ArrayList<>();
            int pen = 0;
            for (TextShaper.ShapedGlyph glyph : new OpenTypeShaper(font).shape(text, "arab", null).glyphs()) {
                actual.add(glyph.glyphId() + "@" + (pen + glyph.xOffset()) + "," + glyph.yOffset());
                pen += glyph.xAdvance();
            }
            assertEquals(expected, actual, name + ": " + text);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"NotoNaskhArabic", "Amiri-Regular", "Cairo"})
    void lamAlefAndTashkeelMatchTheGoldenImage(String name) throws IOException {
        OpenTypeFontFile font = OpenTypeFontFile.parse(Files.readAllBytes(FONTS.resolve(name + ".ttf")));
        BufferedImage image = render(font, List.of("لا لأ لإِ لآ", "بِسْمِ اللَّهِ", "مُحَمَّدٌ العَرَبِيَّة"));
        Path golden = Path.of("src/test/resources/de/golden/arabic-" + name + ".png");
        if (Boolean.getBoolean("updateGolden") || System.getenv("UPDATE_GOLDEN") != null) {
            Files.createDirectories(golden.getParent());
            ImageIO.write(image, "png", golden.toFile());
        }
        BufferedImage expected = ImageIO.read(golden.toFile());
        int different = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                different += image.getRGB(x, y) == expected.getRGB(x, y) ? 0 : 1;
            }
        }
        assertTrue(different <= image.getWidth() * image.getHeight() / 1000, name + ": " + different);
    }

    private static BufferedImage render(OpenTypeFontFile font, List<String> lines) {
        double scale = 64.0 / font.unitsPerEm();
        BufferedImage image = new BufferedImage(560, 130 * lines.size(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.setColor(Color.BLACK);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (int line = 0; line < lines.size(); line++) {
            double pen = 20;
            double baseline = 80 + 130.0 * line;
            for (TextShaper.ShapedGlyph glyph : new OpenTypeShaper(font).shape(lines.get(line), "arab", null)
                    .glyphs()) {
                Path2D.Double path = new Path2D.Double(Path2D.WIND_NON_ZERO);
                for (OpenTypeFontFile.Contour contour : font.outline(glyph.glyphId()).contours()) {
                    append(path, contour, pen + glyph.xOffset() * scale, baseline - glyph.yOffset() * scale, scale);
                }
                g.fill(path);
                pen += glyph.xAdvance() * scale;
            }
        }
        g.dispose();
        return image;
    }

    /** TrueType-Kontur: zwischen zwei Off-Curve-Punkten liegt ein gedachter On-Curve-Punkt. */
    private static void append(Path2D path, OpenTypeFontFile.Contour c, double originX, double originY, double scale) {
        int n = c.size();
        int[] x = c.x();
        int[] y = c.y();
        boolean[] on = c.onCurve();
        int first = 0;
        while (first < n && !on[first]) {
            first++;
        }
        double startX = first < n ? x[first] : (x[0] + x[n - 1]) / 2.0;
        double startY = first < n ? y[first] : (y[0] + y[n - 1]) / 2.0;
        int offset = first < n ? first : n - 1;
        path.moveTo(originX + startX * scale, originY - startY * scale);
        for (int i = 1; i <= n; i++) {
            int at = (offset + i) % n;
            if (on[at]) {
                path.lineTo(originX + x[at] * scale, originY - y[at] * scale);
            } else {
                int after = (at + 1) % n;
                boolean closes = i == n && first == n;
                double endX = closes ? startX : on[after] ? x[after] : (x[at] + x[after]) / 2.0;
                double endY = closes ? startY : on[after] ? y[after] : (y[at] + y[after]) / 2.0;
                path.quadTo(originX + x[at] * scale, originY - y[at] * scale, originX + endX * scale,
                        originY - endY * scale);
                if (on[after]) {
                    i++;
                }
            }
        }
        path.closePath();
    }
}
