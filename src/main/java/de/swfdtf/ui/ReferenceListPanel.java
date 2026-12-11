package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Ergebnisliste der Verweissuche, gruppiert nach Datei ({@code #1249}). Ein Klick auf eine Fundstelle springt hin.
 */
public final class ReferenceListPanel extends UiNode {

    /** Zeilenhöhe in logischen Pixeln. */
    public static final float ROW_HEIGHT = 18.0f;

    private record Row(String text, Path file, int line) {
    }

    private final MultiModeCommandPalette.Navigator navigator;
    private final List<Row> rows = new ArrayList<>();
    private int topRow;

    /**
     * Erzeugt eine leere Liste.
     *
     * @param navigator Empfänger der Sprünge
     */
    public ReferenceListPanel(MultiModeCommandPalette.Navigator navigator) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    /**
     * Zeigt Fundstellen an.
     *
     * @param references Verweise je Datei
     */
    public void show(Map<Path, List<ProjectSymbolIndex.Occurrence>> references) {
        rows.clear();
        topRow = 0;
        references.forEach((file, hits) -> {
            rows.add(new Row(file.getFileName() + " (" + hits.size() + ")", null, 0));
            for (ProjectSymbolIndex.Occurrence hit : hits) {
                rows.add(new Row("  " + hit.line() + ": " + hit.via(), file, hit.line()));
            }
        });
    }

    /**
     * Angezeigte Zeilen.
     *
     * @return Gruppenköpfe und Fundstellen in Reihenfolge
     */
    public List<String> rowTexts() {
        return rows.stream().map(Row::text).toList();
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        int row = topRow + (int) ((ly - getBounds().y()) / ROW_HEIGHT);
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || row >= rows.size() || rows.get(row).file() == null) {
            return false;
        }
        navigator.goTo(rows.get(row).file(), rows.get(row).line());
        return true;
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        topRow = Math.clamp(topRow - (int) Math.signum(scrollY) * 3, 0, Math.max(0, rows.size() - 1));
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        for (int i = topRow; i < rows.size() && (i - topRow + 1) * ROW_HEIGHT <= b.height(); i++) {
            CodeTextPainter.draw(pipeline, fontManager, textureManager, rows.get(i).text(), b.x() + 4.0f,
                    b.y() + (i - topRow) * ROW_HEIGHT, 13.0f,
                    rows.get(i).file() == null ? ThemePalette.ACCENT_HOVER : ThemePalette.TEXT_PRIMARY, getAlpha());
        }
    }
}
