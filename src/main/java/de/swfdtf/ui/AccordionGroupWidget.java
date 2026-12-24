package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Akkordeon ({@code #1896}) mit gefederter Höhe, Einzel- oder Mehrfach-Offen-Modus und drehendem Chevron. Offene
 * Inhalte sind sofort fokussierbar, geschlossene nie.
 */
public class AccordionGroupWidget extends UiNode {

    /** Höhe einer Kopfzeile. */
    public static final float HEADER_HEIGHT = 36.0f;

    private final boolean single;
    private final List<Section> sections = new ArrayList<>();
    private boolean reduceMotion;

    /**
     * Erzeugt ein Akkordeon.
     *
     * @param single {@code true}: höchstens eine Sektion offen
     */
    public AccordionGroupWidget(boolean single) {
        this.single = single;
    }

    /**
     * Fügt eine Sektion an.
     *
     * @param title Kopfzeile
     * @param content Inhalt mit bevorzugter Höhe
     * @return Index
     */
    public int addSection(String title, UiNode content) {
        Section s = new Section(title, content);
        sections.add(s);
        addChild(s.header);
        addChild(s.pane);
        return sections.size() - 1;
    }

    /**
     * Ob eine Sektion offen ist.
     *
     * @param index Sektion
     * @return Zustand
     */
    public boolean isExpanded(int index) {
        return sections.get(index).expanded;
    }

    /**
     * Öffnet oder schließt eine Sektion; die Animation startet beim angezeigten Wert.
     *
     * @param index Sektion
     * @param expanded Zielzustand
     */
    public void setExpanded(int index, boolean expanded) {
        for (int i = 0; i < sections.size(); i++) {
            Section s = sections.get(i);
            if (i == index) {
                s.set(expanded);
            } else if (single && expanded) {
                s.set(false);
            }
        }
    }

    /**
     * Fokussierbare Kopfzeile.
     *
     * @param index Sektion
     * @return Knoten
     */
    public UiNode header(int index) {
        return sections.get(index).header;
    }

    /**
     * Sichtbarer Anteil der Sektion.
     *
     * @param index Sektion
     * @return 0..1
     */
    public float progress(int index) {
        return (float) Math.clamp(sections.get(index).spring.value(), 0.0, 1.0);
    }

    /**
     * Drehwinkel des Chevrons.
     *
     * @param index Sektion
     * @return 0 (zu) bis 90 Grad (offen)
     */
    public float chevronDegrees(int index) {
        return 90.0f * progress(index);
    }

    /**
     * Bewegung reduzieren.
     *
     * @param reduce Schalter
     */
    public void setReduceMotion(boolean reduce) {
        this.reduceMotion = reduce;
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float h = 0.0f;
        for (int i = 0; i < sections.size(); i++) {
            h += HEADER_HEIGHT + progress(i) * sections.get(i).contentHeight();
        }
        return new Vec2f(getPreferredWidth() > 0.0f ? getPreferredWidth() : availableWidth, h);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        Rect2f b = getBounds();
        float y = b.y();
        for (int i = 0; i < sections.size(); i++) {
            Section s = sections.get(i);
            s.header.setBounds(new Rect2f(b.x(), y, b.width(), HEADER_HEIGHT));
            y += HEADER_HEIGHT;
            float visible = progress(i) * s.contentHeight();
            s.pane.setVisible(s.expanded || visible > 0.0f);
            s.pane.setBounds(new Rect2f(b.x(), y, b.width(), visible));
            s.content.layout(new Rect2f(b.x(), y, b.width(), s.contentHeight()));
            y += visible;
        }
    }

    @Override
    public void update(double dt) {
        sections.forEach(s -> s.spring.advance(dt));
        super.update(dt);
    }

    private final class Section {
        private final UiNode content;
        private final Header header;
        private final Pane pane = new Pane();
        private final UiSpring spring = new UiSpring(1.0, 0.3, 0.0);
        private boolean expanded;

        Section(String title, UiNode content) {
            this.content = content;
            this.header = new Header(this, title);
            pane.addChild(content);
            pane.setVisible(false);
        }

        float contentHeight() {
            return content.getPreferredHeight();
        }

        void set(boolean open) {
            expanded = open;
            spring.retarget(open ? 1.0 : 0.0);
            if (reduceMotion) {
                spring.snap(open ? 1.0 : 0.0);
            }
            pane.setEnabled(open);
            pane.setVisible(open || spring.value() > 0.0);
        }
    }

    private static final class Pane extends UiNode {
        @Override
        public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                           double elapsedSeconds) {
            UiRenderSupport.ScissorState state = UiRenderSupport.pushScissor(pipeline, getBounds());
            super.render(pipeline, fontManager, textureManager, elapsedSeconds);
            UiRenderSupport.popScissor(pipeline, state);
        }
    }

    private final class Header extends UiNode {
        private final Section section;
        private final String title;

        Header(Section section, String title) {
            this.section = section;
            this.title = title;
            setFocusable(true);
        }

        private void toggle() {
            setExpanded(sections.indexOf(section), !section.expanded);
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                return false;
            }
            toggle();
            return true;
        }

        @Override
        protected boolean onKeyPressed(int key, int mods) {
            if (isFocused() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER
                    || key == GLFW.GLFW_KEY_SPACE)) {
                toggle();
                return true;
            }
            return false;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                                  double elapsedSeconds) {
            OverlayPaint.fill(pipeline, getBounds(), isFocused() ? ThemePalette.BORDER : ThemePalette.ELEVATED, 1.0f);
            double angle = Math.toRadians(chevronDegrees(sections.indexOf(section)));
            float cx = getBounds().x() + 16.0f;
            float cy = getBounds().y() + HEADER_HEIGHT / 2.0f;
            for (int i = -5; i <= 5; i++) {
                double px = 3.0 - Math.abs(i);
                float x = cx + (float) (px * Math.cos(angle) - i * Math.sin(angle));
                float y = cy + (float) (px * Math.sin(angle) + i * Math.cos(angle));
                OverlayPaint.fill(pipeline, new Rect2f(x - 1.0f, y - 1.0f, 2.0f, 2.0f),
                        ThemePalette.TEXT_PRIMARY, 1.0f);
            }
            OverlayPaint.label(pipeline, fontManager, textureManager, title, getBounds().x() + 32.0f,
                    getBounds().y() + 9.0f, 17.0f);
        }
    }
}
