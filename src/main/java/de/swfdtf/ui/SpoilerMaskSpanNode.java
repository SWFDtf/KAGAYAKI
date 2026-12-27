package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Verdeckte Text- oder Bildpassage ({@code #1989}). Bis zum Aufdecken wird der Inhalt weder gezeichnet noch an
 * Screenreader gemeldet; aufgedeckt wird erst nach einer zweiten, bestätigenden Betätigung (Klick oder Enter).
 */
public final class SpoilerMaskSpanNode extends UiNode {

    private static final Pattern SPOILER = Pattern.compile(
            "\\{spoiler}(.*?)\\{/spoiler}|\\{spoiler_image=([^}]+)}", Pattern.DOTALL);
    private static final float TILE = 12.0f;
    private static final float MIN_HEIGHT = 34.0f;

    /**
     * Abschnitt eines Textes.
     *
     * @param text    Text bzw. Bildpfad
     * @param spoiler verdeckt
     * @param image   {@code text} ist ein Bildpfad
     */
    public record Segment(String text, boolean spoiler, boolean image) {
    }

    private final UiNode content;
    private final Runnable onReveal;
    private boolean armed;
    private boolean revealed;

    /**
     * Verdeckt einen Inhalt.
     *
     * @param content  Text- oder Bildknoten
     * @param onReveal Aufruf nach dem Aufdecken, z. B. zum Neu-Anordnen
     */
    public SpoilerMaskSpanNode(UiNode content, Runnable onReveal) {
        this.content = Objects.requireNonNull(content, "content");
        this.onReveal = Objects.requireNonNull(onReveal, "onReveal");
        addChild(content);
        setFocusable(true);
    }

    /**
     * Zerlegt {@code {spoiler}…{/spoiler}} und {@code {spoiler_image=pfad}}.
     *
     * @param text Text mit Markierungen
     * @return Abschnitte in Reihenfolge, ohne leere
     */
    public static List<Segment> parse(String text) {
        List<Segment> segments = new ArrayList<>();
        String source = text == null ? "" : text;
        Matcher m = SPOILER.matcher(source);
        int from = 0;
        while (m.find()) {
            add(segments, source.substring(from, m.start()), false, false);
            add(segments, m.group(1) != null ? m.group(1) : m.group(2), true, m.group(2) != null);
            from = m.end();
        }
        add(segments, source.substring(from), false, false);
        return segments;
    }

    private static void add(List<Segment> segments, String text, boolean spoiler, boolean image) {
        if (!text.isBlank()) {
            segments.add(new Segment(text.strip(), spoiler, image));
        }
    }

    /**
     * Text, in dem jede Spoiler-Passage durch {@code [Spoiler]} ersetzt ist.
     *
     * @param text Text mit Markierungen
     * @return Text ohne verdeckten Inhalt
     */
    public static String masked(String text) {
        return text == null ? "" : SPOILER.matcher(text).replaceAll("[Spoiler]");
    }

    /**
     * Baut den Knoten zu einem Abschnitt: Text, Bild oder verdeckt davon.
     *
     * @param segment  Abschnitt
     * @param fontSize Schriftgröße
     * @param color    Textfarbe
     * @param open     schon aufgedeckt
     * @param onReveal Aufruf beim Aufdecken
     * @return Knoten
     */
    static UiNode node(Segment segment, float fontSize, String color, boolean open, Runnable onReveal) {
        UiNode content;
        if (segment.image()) {
            content = new LoadingLoreCarouselWidget.Picture(segment.text());
        } else {
            TextWidget text = new TextWidget(segment.text());
            text.setFontSize(fontSize).setColorHex(color);
            content = text;
        }
        if (!segment.spoiler()) {
            return content;
        }
        SpoilerMaskSpanNode mask = new SpoilerMaskSpanNode(content, onReveal);
        if (open) {
            mask.revealed = true;
            mask.setFocusable(false);
        }
        return mask;
    }

    /**
     * Ob der Inhalt sichtbar ist.
     *
     * @return {@code true} nach dem Aufdecken
     */
    public boolean isRevealed() {
        return revealed;
    }

    /**
     * Ansage und Aufschrift der verdeckten Kachel.
     *
     * @return Text ohne Inhalt der Passage
     */
    public String label() {
        return armed ? "Noch einmal bestätigen: Spoiler aufdecken" : "Spoiler verdeckt – aufdecken";
    }

    /** Erste Betätigung fragt nach, die zweite deckt auf. */
    public void activate() {
        if (revealed) {
            return;
        }
        if (!armed) {
            armed = true;
            return;
        }
        reveal();
    }

    /** Deckt ohne Rückfrage auf, etwa für bereits bestätigte Passagen. */
    public void reveal() {
        if (!revealed) {
            revealed = true;
            setFocusable(false);
            onReveal.run();
        }
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        Vec2f size = content.measure(availableWidth, availableHeight);
        float width = content.getPreferredWidth() > 0.0f ? size.x() : availableWidth;
        return new Vec2f(width, Math.max(MIN_HEIGHT, size.y()));
    }

    @Override
    public void setHoveredDeep(boolean hovered) {
        super.setHoveredDeep(hovered && revealed);
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        return !revealed && button == 0;
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (revealed || button != 0 || !getBounds().contains(lx, ly)) {
            return false;
        }
        activate();
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!revealed && isFocused() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_SPACE)) {
            activate();
            return true;
        }
        return false;
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (revealed) {
            super.render(pipeline, fontManager, textureManager, elapsedSeconds);
            return;
        }
        if (!isVisible() || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        // Unschärfe-Kachel: deckendes Mosaik ohne den Inhalt darunter.
        Rect2f b = getBounds();
        float[] dark = ThemePalette.premultipliedRgba(ThemePalette.PANEL_SURFACE, getAlpha());
        float[] light = ThemePalette.premultipliedRgba(ThemePalette.ELEVATED, getAlpha());
        for (int y = 0; y * TILE < b.height(); y++) {
            for (int x = 0; x * TILE < b.width(); x++) {
                pipeline.drawRect(b.x() + x * TILE, b.y() + y * TILE, Math.min(TILE, b.width() - x * TILE),
                        Math.min(TILE, b.height() - y * TILE), ((x * 7 + y * 13) % 3 == 0) ? light : dark);
            }
        }
        CodeTextPainter.draw(pipeline, fontManager, textureManager, label(), b.x() + 8.0f, b.y() + 6.0f, 18.0f,
                isFocused() ? ThemePalette.ACTIVE_SELECTED : ThemePalette.TEXT_PRIMARY, getAlpha());
    }
}
