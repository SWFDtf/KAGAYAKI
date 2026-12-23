package de.swfdtf.tools;

import de.swfdtf.graphics.OpenTypeFontFile;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import de.swfdtf.ui.UiNode;

import java.util.Map;
import java.util.SortedSet;

/** Abdeckungstabelle je Sprache; fehlende Glyphen erscheinen als rote Lücken ({@code #1281}). */
public final class FontPreviewView extends UiNode {

    /** Zellgröße. */
    public static final float CELL = 24.0f;

    /**
     * Baut die Tabelle.
     *
     * @param font     Schrift
     * @param required Sprache zu Codepoints aus {@link FontCoverage#requiredByLanguage}
     */
    public FontPreviewView(OpenTypeFontFile font, Map<String, SortedSet<Integer>> required) {
        required.forEach((language, set) -> set.forEach(codePoint -> {
            boolean gap = font.glyphForCodepoint(codePoint) == 0;
            TextWidget cell = new TextWidget(gap ? "" : Character.toString(codePoint));
            cell.setId(language + ":" + codePoint);
            if (gap) {
                cell.setBackgroundColorHex(ThemePalette.ERROR);
            }
            addChild(cell);
        }));
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        int columns = Math.max(1, (int) (area.width() / CELL));
        for (int i = 0; i < getChildren().size(); i++) {
            getChildren().get(i).layout(
                    new Rect2f(area.x() + i % columns * CELL, area.y() + i / columns * CELL, CELL, CELL));
        }
    }
}
