package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Barrierefreiheits-Inspektor als Overlay ({@code #1342}): zeichnet Fokus-Reihenfolge samt Pfeilen und
 * Screenreader-Beschreibungen und markiert die Befunde von {@link UiAccessibilityAuditRunner} rot auf dem Canvas.
 */
public class AccessibilityInspectorScreen extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "a11y_inspector";

    /**
     * Markierung eines Befunds.
     *
     * @param bounds  Rechteck des Widgets
     * @param finding Befund
     */
    public record Marker(Rect2f bounds, UiAccessibilityAuditRunner.Finding finding) {
    }

    /**
     * Station der Tab-Reihenfolge.
     *
     * @param bounds      Rechteck
     * @param description Screenreader-Text
     */
    public record FocusStop(Rect2f bounds, String description) {
    }

    private final ScreenManager screens;
    private final List<Marker> markers = new ArrayList<>();
    private final List<FocusStop> focusOrder = new ArrayList<>();

    /**
     * Erzeugt den Inspektor.
     *
     * @param screens zu prüfende Screen-Verwaltung
     */
    public AccessibilityInspectorScreen(ScreenManager screens) {
        super(SCREEN_NAME, 20_000, false);
        this.screens = Objects.requireNonNull(screens, "screens");
        setRoot(new Canvas());
        setVisible(false);
    }

    /** Prüft alle sichtbaren Screens neu. */
    public void refresh() {
        markers.clear();
        focusOrder.clear();
        UiAccessibilityAuditRunner.Options options = new UiAccessibilityAuditRunner.Options(
                screens.getLogicalWidth(), screens.getLogicalHeight(), 1.0f);
        for (Screen screen : screens.getVisibleScreensSorted()) {
            if (screen == this || screen.getRoot() == null) {
                continue;
            }
            List<UiAccessibilityAuditRunner.Finding> findings =
                    UiAccessibilityAuditRunner.audit(screen, options).findings();
            walk(screen.getRoot(), null, screen.getName(), findings);
        }
    }

    private void walk(UiNode node, UiNode parent, String parentPath,
            List<UiAccessibilityAuditRunner.Finding> findings) {
        if (!node.isVisible()) {
            return;
        }
        String path = parentPath + "/" + UiAccessibilityAuditRunner.segment(node, parent);
        for (UiAccessibilityAuditRunner.Finding finding : findings) {
            if (finding.path().equals(path)) {
                markers.add(new Marker(node.getBounds(), finding));
            }
        }
        if (node.isFocusable() && node.isEnabled()) {
            focusOrder.add(new FocusStop(node.getBounds(), FocusSpeechNarrator.describe(node)));
        }
        for (UiNode child : node.getChildren()) {
            walk(child, node, path, findings);
        }
    }

    /**
     * Liefert die aktuellen Markierungen.
     *
     * @return Markierungen
     */
    public List<Marker> markers() {
        return List.copyOf(markers);
    }

    /**
     * Liefert die Tab-Reihenfolge.
     *
     * @return Stationen
     */
    public List<FocusStop> focusOrder() {
        return List.copyOf(focusOrder);
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        refresh();
    }

    private final class Canvas extends UiNode {
        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            for (int i = 0; i < focusOrder.size(); i++) {
                Rect2f a = focusOrder.get(i).bounds();
                if (i + 1 < focusOrder.size()) {
                    arrow(pipeline, a, focusOrder.get(i + 1).bounds());
                }
                StudioWidgetPaint.text(pipeline, fontManager, textureManager,
                        (i + 1) + " " + focusOrder.get(i).description(), a.x(), a.y(), 12.0f,
                        ThemePalette.WARNING, false);
            }
            for (Marker marker : markers) {
                Rect2f r = marker.bounds();
                String color = marker.finding().severity() == UiAccessibilityAuditRunner.Severity.CRITICAL
                        ? ThemePalette.ERROR : ThemePalette.WARNING;
                UiRenderSupport.drawRect(pipeline, r.x(), r.y(), r.width(), 3.0f, color, 1.0f);
                UiRenderSupport.drawRect(pipeline, r.x(), r.y() + r.height() - 3.0f, r.width(), 3.0f, color, 1.0f);
                UiRenderSupport.drawRect(pipeline, r.x(), r.y(), 3.0f, r.height(), color, 1.0f);
                UiRenderSupport.drawRect(pipeline, r.x() + r.width() - 3.0f, r.y(), 3.0f, r.height(), color, 1.0f);
                StudioWidgetPaint.text(pipeline, fontManager, textureManager, marker.finding().message(), r.x(),
                        r.y() + r.height(), 12.0f, color, false);
            }
        }

        /** Gepunkteter Pfeil von Mitte zu Mitte; der größere Punkt zeigt das Ziel. */
        private void arrow(RenderPipeline2D pipeline, Rect2f from, Rect2f to) {
            float x0 = from.x() + from.width() / 2.0f;
            float y0 = from.y() + from.height() / 2.0f;
            float x1 = to.x() + to.width() / 2.0f;
            float y1 = to.y() + to.height() / 2.0f;
            int dots = Math.max(1, (int) (Math.hypot(x1 - x0, y1 - y0) / 8.0));
            for (int i = 1; i <= dots; i++) {
                float t = (float) i / dots;
                float size = i == dots ? 8.0f : 2.0f;
                UiRenderSupport.drawRect(pipeline, x0 + (x1 - x0) * t - size / 2.0f,
                        y0 + (y1 - y0) * t - size / 2.0f, size, size, ThemePalette.WARNING, 0.8f);
            }
        }
    }
}
