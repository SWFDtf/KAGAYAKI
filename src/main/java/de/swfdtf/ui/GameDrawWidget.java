package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import de.swfdtf.parser.GameDrawList;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Flaeche fuer {@code @Draw}-Methoden: im Screen {@code draw "name"}, ueber dem Spiel die unbenannten. Zeigt die
 * zuletzt aufgezeichnete Befehlsliste und nimmt Klicks, die dem Zeichner gehoeren.
 */
final class GameDrawWidget extends UiNode {

    private static final int MAX_LABELS = 256;

    private final String name;
    private final Map<String, TextWidget> labels = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, TextWidget> eldest) {
            return size() > MAX_LABELS;
        }
    };
    private GameDrawList frame;
    private UnaryOperator<String> images = UnaryOperator.identity();

    GameDrawWidget(String name) {
        this.name = name != null ? name : "";
    }

    String name() {
        return name;
    }

    /** Die aufgezeichnete Liste oder {@code null}. */
    GameDrawList frame() {
        return frame;
    }

    /** Datei zum Bildnamen aus {@code GameCanvas#image}. */
    String imagePath(String image) {
        return images.apply(image);
    }

    void show(GameDrawList list, UnaryOperator<String> imagePaths) {
        frame = list;
        images = imagePaths;
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        return new Vec2f(getPreferredWidth() > 0 ? getPreferredWidth() : availableWidth,
                getPreferredHeight() > 0 ? getPreferredHeight() : availableHeight);
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        return button == 0 && frame != null && frame.consumesClick(lx - getBounds().x(), ly - getBounds().y());
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (frame == null || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f area = getBounds();
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, area);
        float alpha = getAlpha();
        for (GameDrawList.Command command : frame.commands()) {
            switch (command) {
                case GameDrawList.Rect r -> UiRenderSupport.drawRect(pipeline, area.x() + (float) r.x(),
                        area.y() + (float) r.y(), (float) r.w(), (float) r.h(), r.color(), alpha);
                case GameDrawList.Line l -> HudPaint.line(pipeline, area.x() + (float) l.x1(),
                        area.y() + (float) l.y1(), area.x() + (float) l.x2(), area.y() + (float) l.y2(),
                        (float) l.width(), l.color(), alpha);
                case GameDrawList.Image i -> UiRenderSupport.drawTexture(pipeline, textureManager,
                        images.apply(i.image()), new Rect2f(area.x() + (float) i.x(), area.y() + (float) i.y(),
                                (float) i.w(), (float) i.h()), null, alpha);
                case GameDrawList.Text t -> text(pipeline, fontManager, textureManager, elapsedSeconds, t, area);
            }
        }
        UiRenderSupport.popScissor(pipeline, scissor);
    }

    private void text(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                      double elapsed, GameDrawList.Text text, Rect2f area) {
        if (text.text().isEmpty()) {
            return;
        }
        float size = (float) GameDrawList.TEXT_SIZE;
        // Weder [variable] noch {tag} auswerten.
        TextWidget label = labels.computeIfAbsent(text.color() + '|' + text.text(), key -> new TextWidget(
                text.text().replace("[", "[[").replace("{", "{{")).setFontSize(size).setColorHex(text.color()));
        float scaled = fontManager.scaleFontSize(size);
        float ascent = fontManager.getAtlas(null, scaled, true).getAscent(scaled);
        label.setAlpha(getAlpha());
        label.layout(new Rect2f(area.x() + (float) text.x(), area.y() + (float) text.y() - ascent,
                Float.MAX_VALUE / 4, scaled * 2));
        label.render(pipeline, fontManager, textureManager, elapsed);
    }
}
