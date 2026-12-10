package de.swfdtf.graphics;

import de.swfdtf.graphics.VerticalTextLayout.Cell;
import de.swfdtf.graphics.VerticalTextLayout.CellKind;
import de.swfdtf.graphics.VerticalTextLayout.Column;
import de.swfdtf.graphics.VerticalTextLayout.Layout;
import de.swfdtf.graphics.VerticalTextLayout.Metrics;
import de.swfdtf.graphics.VerticalTextLayout.Options;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziele {@code #2632} (UAX-#50-Orientierung, {@code vmtx}/{@code VORG}) und {@code #2633} (Tatechuyoko).
 *
 * <p>Die Testschrift hat 1000 Einheiten/Em, Ascender 880, Descender -120 und trägt {@code vmtx}/{@code VORG}
 * sowie {@code vert}-Glyphen für 「」. Geprüft wird die JLREQ-gemäße Ausrichtung eines japanischen Mischtexts
 * (Kanji, Klammern, lateinisches Akronym, Ziffern) ohne Überlappung der Tinte entlang der Spalte, und dass
 * {@code {tcy}12{/tcy}} sowie das automatische 2-Ziffern-Datum exakt eine Vertikalzelle belegen.</p>
 */
class VerticalTextLayoutTest {

    private static final double EPS = 1e-9;
    private static Metrics metrics;
    private static Metrics metricsWithoutVerticalTables;

    @BeforeAll
    static void buildFonts() {
        metrics = VerticalTextLayout.fromFont(OpenTypeFontFile.parse(buildFont(true)));
        metricsWithoutVerticalTables = VerticalTextLayout.fromFont(OpenTypeFontFile.parse(buildFont(false)));
    }

    private static byte[] buildFont(boolean verticalTables) {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("KagayakiTategakiTest", 1000, 880, -120);
        int[] kanji = {0x65E5, 0x672C, 0x8A9E, 0x5E74};
        int[] kanjiGlyphs = new int[kanji.length];
        for (int i = 0; i < kanji.length; i++) {
            kanjiGlyphs[i] = b.addGlyph("kanji" + i, 1000, List.of(OpenTypeFontBuilder.rectangle(60, -60, 940, 820)));
            b.mapCodepoint(kanji[i], kanjiGlyphs[i]);
        }
        int open = b.addGlyph("kagiOpen", 1000, List.of(OpenTypeFontBuilder.rectangle(600, 300, 900, 800)));
        int close = b.addGlyph("kagiClose", 1000, List.of(OpenTypeFontBuilder.rectangle(100, -100, 400, 400)));
        int openV = b.addGlyph("kagiOpenV", 1000, List.of(OpenTypeFontBuilder.rectangle(200, 300, 800, 700)));
        int closeV = b.addGlyph("kagiCloseV", 1000, List.of(OpenTypeFontBuilder.rectangle(200, 100, 800, 500)));
        int comma = b.addGlyph("touten", 1000, List.of(OpenTypeFontBuilder.rectangle(100, -100, 300, 100)));
        b.mapCodepoint(0x300C, open).mapCodepoint(0x300D, close).mapCodepoint(0x3001, comma);
        b.addSingleSubstitution("kana", "vert", open, openV);
        b.addSingleSubstitution("kana", "vert", close, closeV);
        for (char c : new char[] {'N', 'H', 'K'}) {
            b.mapCodepoint(c, b.addGlyph("latin" + c, 700, List.of(OpenTypeFontBuilder.rectangle(60, 0, 640, 700))));
        }
        for (char c : new char[] {'1', '2', '5', '0'}) {
            b.mapCodepoint(c, b.addGlyph("digit" + c, 500, List.of(OpenTypeFontBuilder.rectangle(40, 0, 460, 700))));
        }
        if (verticalTables) {
            for (int g : kanjiGlyphs) {
                b.setVerticalMetrics(g, 1000, 60);
            }
            b.setVerticalMetrics(kanjiGlyphs[2], 1100, 60);
            b.setVertOriginY(kanjiGlyphs[2], 950);
            b.setVerticalMetrics(open, 1000, 0).setVerticalMetrics(openV, 1000, 0)
                    .setVerticalMetrics(close, 1000, 0).setVerticalMetrics(closeV, 1000, 0);
        }
        return b.build();
    }

    @Test
    void verticalOrientationMatchesUax50Samples() {
        assertEquals(VerticalOrientation.U, VerticalOrientation.of(0x65E5));
        assertEquals(VerticalOrientation.U, VerticalOrientation.of(0x3042));
        assertEquals(VerticalOrientation.R, VerticalOrientation.of('A'));
        assertEquals(VerticalOrientation.R, VerticalOrientation.of('7'));
        assertEquals(VerticalOrientation.Tr, VerticalOrientation.of(0x300C));
        assertEquals(VerticalOrientation.Tr, VerticalOrientation.of(0x300D));
        assertEquals(VerticalOrientation.Tu, VerticalOrientation.of(0x3001));
        assertEquals(VerticalOrientation.Tu, VerticalOrientation.of(0x3002));
        assertEquals(VerticalOrientation.U, VerticalOrientation.of(0x1F600));
    }

    @Test
    void parsesVmtxAndVorgWithOpenTypeDefaults() {
        OpenTypeFontFile font = OpenTypeFontFile.parse(buildFont(true));
        assertTrue(font.hasVerticalMetrics());
        int kanjiGlyph = font.glyphForCodepoint(0x8A9E);
        assertEquals(1100, font.verticalAdvance(kanjiGlyph));
        assertEquals(950, font.verticalOriginY(kanjiGlyph));
        // Ohne VORG-Eintrag gilt der VORG-Standardwert (Ascender)
        assertEquals(880, font.verticalOriginY(font.glyphForCodepoint(0x672C)));
        OpenTypeFontFile plain = OpenTypeFontFile.parse(buildFont(false));
        assertFalse(plain.hasVerticalMetrics());
        assertEquals(1000, plain.verticalAdvance(plain.glyphForCodepoint(0x672C)));
        assertEquals(880, plain.verticalOriginY(plain.glyphForCodepoint(0x672C)));
    }

    @Test
    void japaneseMixedTextAlignsPerJlreqWithoutOverlap() {
        String text = "日本「語」NHK、年";
        Layout layout = VerticalTextLayout.layout(text, metrics, Options.DEFAULT);
        List<Cell> cells = layout.cells();
        assertEquals(10, cells.size());
        assertEquals(text, layout.plainText());

        assertEquals(VerticalOrientation.U, cells.get(0).orientation());
        assertEquals(CellKind.UPRIGHT, cells.get(0).kind());
        // 「」 (Tr) mit vert-Glyphe: vertikale Form, aufrecht
        assertEquals(VerticalOrientation.Tr, cells.get(2).orientation());
        assertEquals(CellKind.VERTICAL_FORM, cells.get(2).kind());
        assertEquals(CellKind.VERTICAL_FORM, cells.get(4).kind());
        // Lateinisches Akronym: um 90 Grad gedreht, Vorschub = horizontaler Vorschub (0,7 Em)
        for (int i = 5; i <= 7; i++) {
            assertEquals(CellKind.ROTATED, cells.get(i).kind());
            assertEquals(90, cells.get(i).rotationDegrees());
            assertEquals(0.7, cells.get(i).advance(), EPS);
        }
        // 、 (Tu) ohne vert-Glyphe: aufrecht, oben rechts in der Zelle
        assertEquals(VerticalOrientation.Tu, cells.get(8).orientation());
        assertEquals(CellKind.UPRIGHT, cells.get(8).kind());
        assertTrue(cells.get(8).inkCrossLeft() > 0.0, "Satzzeichen rechts der Spaltenmitte");
        // vmtx/VORG: 語 hat 1,1 Em Vorschub und Ursprung 0,95
        assertEquals(1.1, cells.get(3).advance(), EPS);
        assertEquals(cells.get(3).y() + 0.95, cells.get(3).originY(), EPS);
        assertEquals(cells.get(1).y() + 0.88, cells.get(1).originY(), EPS);

        // Zellen lückenlos, Tinte entlang der Spalte überlappungsfrei, quer innerhalb der Spaltenbreite 1 Em
        double expectedY = 0.0;
        for (int i = 0; i < cells.size(); i++) {
            Cell c = cells.get(i);
            assertEquals(expectedY, c.y(), EPS, "Zelle " + i);
            expectedY += c.advance();
            assertTrue(c.inkAlongTop() >= c.y() - 0.5 - EPS && c.inkAlongBottom() <= c.y() + c.advance() + 0.5);
            assertTrue(c.inkCrossLeft() >= -0.5 - EPS && c.inkCrossRight() <= 0.5 + EPS, "quer, Zelle " + i);
            if (i > 0) {
                assertTrue(cells.get(i - 1).inkAlongBottom() <= c.inkAlongTop() + EPS,
                        "Überlappung zwischen Zelle " + (i - 1) + " und " + i);
            }
        }
        assertEquals(expectedY, layout.length(), EPS);
    }

    @Test
    void layoutWithoutVerticalTablesUsesAscenderMinusDescender() {
        Layout layout = VerticalTextLayout.layout("日本語", metricsWithoutVerticalTables, Options.DEFAULT);
        for (Cell c : layout.cells()) {
            assertEquals(1.0, c.advance(), EPS);
            assertEquals(c.y() + 0.88, c.originY(), EPS);
        }
    }

    @Test
    void explicitTatechuyokoOccupiesExactlyOneVerticalCell() {
        Layout layout = VerticalTextLayout.layout("日{tcy}12{/tcy}本", metrics, Options.DEFAULT);
        assertEquals("日12本", layout.plainText());
        assertEquals(3, layout.cells().size());
        Cell tcy = layout.cells().get(1);
        assertEquals(CellKind.TATECHUYOKO, tcy.kind());
        assertEquals(1.0, tcy.advance(), 0.0, "genau eine Vertikalzelle");
        assertEquals(1.0, tcy.contentWidth(), 1e-12, "Geviert gefüllt");
        assertEquals(2, tcy.tcyGlyphs().size());
        assertEquals(-0.5, tcy.tcyGlyphs().get(0).originX(), 1e-12);
        assertEquals(0.0, tcy.tcyGlyphs().get(1).originX(), 1e-12);
        assertEquals(1.0, tcy.tcyGlyphs().get(0).scaleX(), 0.0);
        assertEquals(1.0, layout.cells().get(2).y() - tcy.y(), EPS);
        assertEquals(3.0, layout.length(), EPS);
    }

    @Test
    void threeDigitTatechuyokoIsSqueezedIntoOneCell() {
        Layout layout = VerticalTextLayout.layout("{tcy}125{/tcy}", metrics, Options.DEFAULT);
        Cell tcy = layout.cells().get(0);
        assertEquals(1, layout.cells().size());
        assertEquals(1.0, tcy.advance(), 0.0);
        assertEquals(1.0, tcy.contentWidth(), 1e-12);
        assertEquals(2.0 / 3.0, tcy.tcyGlyphs().get(0).scaleX(), 1e-12);
        assertTrue(tcy.inkCrossLeft() >= -0.5 - EPS && tcy.inkCrossRight() <= 0.5 + EPS);
        assertTrue(tcy.inkAlongTop() >= tcy.y() - EPS && tcy.inkAlongBottom() <= tcy.y() + 1.0 + EPS);
    }

    @Test
    void autoTwoDigitDateBecomesTatechuyokoButOtherNumbersDoNot() {
        // "12" und "05" sind zweistellig → je eine Zelle; "2025" (vier Ziffern) und "5" (eine Ziffer) nicht
        Layout date = VerticalTextLayout.layout("12年50", metrics, Options.DEFAULT);
        assertEquals(3, date.cells().size());
        assertEquals(CellKind.TATECHUYOKO, date.cells().get(0).kind());
        assertEquals(1.0, date.cells().get(0).advance(), 0.0);
        assertEquals(CellKind.TATECHUYOKO, date.cells().get(2).kind());
        assertEquals(1.0, date.cells().get(2).advance(), 0.0);

        Layout other = VerticalTextLayout.layout("2025年5", metrics, Options.DEFAULT);
        assertTrue(other.cells().stream().noneMatch(c -> c.kind() == CellKind.TATECHUYOKO));
        assertEquals(CellKind.ROTATED, other.cells().get(0).kind());

        Layout off = VerticalTextLayout.layout("12", metrics, new Options(false));
        assertTrue(off.cells().stream().noneMatch(c -> c.kind() == CellKind.TATECHUYOKO));
        assertEquals(2, off.cells().size());
    }

    @Test
    void unclosedTagStaysLiteralAndEmptyInputProducesNoCells() {
        Layout unclosed = VerticalTextLayout.layout("日{tcy}12", metrics, Options.DEFAULT);
        assertEquals("日{tcy}12", unclosed.plainText());
        assertTrue(unclosed.cells().stream().anyMatch(c -> c.kind() == CellKind.TATECHUYOKO),
                "die automatische 2-Ziffern-Regel greift weiterhin");
        assertEquals(0, VerticalTextLayout.layout("", metrics, Options.DEFAULT).cells().size());
        assertTrue(VerticalTextLayout.layoutColumns("", 3.0, metrics, Options.DEFAULT).isEmpty());
    }

    @Test
    void columnBreaksNeverSplitTatechuyokoAndHonourKinsoku() {
        List<Column> columns = VerticalTextLayout.layoutColumns("日本語{tcy}12{/tcy}日本語", 3.0, metrics,
                new Options(true));
        long tcyCount = columns.stream().flatMap(c -> c.cells().stream())
                .filter(c -> c.kind() == CellKind.TATECHUYOKO).count();
        assertEquals(1, tcyCount);
        for (Column column : columns) {
            assertEquals(column.cells().get(0).y(), 0.0, EPS);
            assertTrue(column.length() <= 3.0 + 1.2, "Spaltenlänge " + column.length());
            for (Cell c : column.cells()) {
                if (c.kind() == CellKind.TATECHUYOKO) {
                    assertEquals(1.0, c.advance(), 0.0);
                }
            }
        }
        // JLREQ: schließende Klammer nie am Spaltenanfang, öffnende nie am Spaltenende
        List<Column> closing = VerticalTextLayout.layoutColumns("日本」", 2.0, metrics, Options.DEFAULT);
        for (Column column : closing) {
            assertNotEquals(0x300D, column.cells().get(0).codePoint());
        }
        assertEquals(2, closing.size());
        List<Column> opening = VerticalTextLayout.layoutColumns("日「本", 2.0, metrics, Options.DEFAULT);
        for (Column column : opening) {
            assertNotEquals(0x300C, column.cells().get(column.cells().size() - 1).codePoint());
        }
        assertEquals(2, opening.size());
        // Sehr schmal: jede Zelle eine Spalte, kein Endlosloop
        assertEquals(4, VerticalTextLayout.layoutColumns("日本語年", 0.5, metrics, Options.DEFAULT).size());
    }
}
