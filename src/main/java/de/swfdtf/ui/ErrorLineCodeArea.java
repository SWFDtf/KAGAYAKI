package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

/** Code-Editor, der genau eine logische Zeile rot unterstreicht ({@code #1323}). */
public final class ErrorLineCodeArea extends RichCodeTextArea {

    private int errorLine;

    /** Erzeugt den Editor ohne Zeilenumbruch. */
    public ErrorLineCodeArea() {
        setWordWrap(false);
    }

    /**
     * Setzt die fehlerhafte Zeile.
     *
     * @param line Zeile ab 1 oder {@code 0} für keine
     */
    public void setErrorLine(int line) {
        errorLine = line;
    }

    /**
     * Liefert die unterstrichene Zeile.
     *
     * @return Zeile ab 1 oder {@code 0}
     */
    public int errorLine() {
        return errorLine;
    }

    /**
     * Liefert das Rechteck der Unterstreichung.
     *
     * @return Rechteck oder {@code null}, wenn keine Zeile sichtbar unterstrichen ist
     */
    public Rect2f underline() {
        int row = errorLine - 1 - topRow();
        Rect2f area = getContentBounds();
        if (errorLine <= 0 || row < 0 || (row + 1) * LINE_HEIGHT > area.height()) {
            return null;
        }
        return new Rect2f(area.x(), area.y() + (row + 1) * LINE_HEIGHT - 2.0f, area.width(), 2.0f);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        super.renderSelf(pipeline, fontManager, textureManager, elapsedSeconds);
        Rect2f line = underline();
        if (line != null) {
            UiRenderSupport.drawRect(pipeline, line.x(), line.y(), line.width(), line.height(), "#ff3b30", getAlpha());
        }
    }
}
