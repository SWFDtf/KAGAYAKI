package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Verschachtelte Codex-Tooltips ({@code #1893}): Text mit {@code {a=Begriff}...{/a}}-Verweisen; ein Klick stapelt
 * eine weitere Karte (höchstens vier). Karten bleiben offen, solange der Zeiger in der Kette ist oder {@code Alt}
 * gehalten wird; {@code Escape} und das Verlassen der Kette schließen von oben nach unten.
 */
public class NestedInspectTooltip extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "nested_tooltip";
    /** Größte Stapeltiefe. */
    public static final int MAX_DEPTH = 4;
    /** Kartenbreite. */
    public static final float WIDTH = 360.0f;
    /** Kartenhöhe. */
    public static final float HEIGHT = 120.0f;
    /** Gnadenfrist je Karte nach dem Verlassen. */
    public static final double LEAVE_SECONDS = 0.25;

    private final Map<String, String> glossary;
    private final List<Card> cards = new ArrayList<>();
    private BooleanSupplier altHeld = () -> false;
    private Rect2f anchor;
    private float pointerX;
    private float pointerY;
    private float screenW = 1920.0f;
    private float screenH = 1080.0f;
    private double outside;

    /**
     * Erzeugt das Overlay.
     *
     * @param glossary Begriff zu Markup-Text
     */
    public NestedInspectTooltip(Map<String, String> glossary) {
        super(SCREEN_NAME, SceneLayer.Z_SCREENS + 60, false);
        this.glossary = Map.copyOf(glossary);
        setRoot(new Fixed() {
            @Override
            protected void onMouseMoved(float lx, float ly, boolean inside) {
                pointerX = lx;
                pointerY = ly;
            }
        });
        setVisible(false);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, this::closeTop);
    }

    /**
     * Liest {@code Alt} aus der Eingabe.
     *
     * @param input Eingabe
     */
    public void attach(InputManager input) {
        Objects.requireNonNull(input, "input");
        setAltSupplier(() -> input.isKeyDown(GLFW.GLFW_KEY_LEFT_ALT) || input.isKeyDown(GLFW.GLFW_KEY_RIGHT_ALT));
    }

    /**
     * Quelle des Halte-Zustands.
     *
     * @param supplier {@code true}, solange {@code Alt} gedrückt ist
     */
    public void setAltSupplier(BooleanSupplier supplier) {
        this.altHeld = Objects.requireNonNull(supplier, "supplier");
    }

    /**
     * Öffnet die erste Karte zu einem Begriff.
     *
     * @param term Begriff
     * @param source Rechteck des Auslösers
     */
    public void open(String term, Rect2f source) {
        if (!glossary.containsKey(term)) {
            return;
        }
        truncate(0);
        anchor = Objects.requireNonNull(source, "source");
        pointerX = source.x() + source.width() / 2.0f;
        pointerY = source.y() + source.height() / 2.0f;
        push(term, source);
    }

    private void push(String term, Rect2f source) {
        Card card = new Card(term, glossary.get(term));
        card.place = AnchoredPopoverOverlay.place(source, WIDTH, HEIGHT, screenW, screenH).bounds();
        card.setBounds(card.place);
        cards.add(card);
        getRoot().addChild(card);
        card.layout(card.place);
        outside = 0.0;
        setVisible(true);
    }

    /** Schließt die oberste Karte. */
    public void closeTop() {
        truncate(cards.size() - 1);
    }

    private void truncate(int depth) {
        while (cards.size() > Math.max(0, depth)) {
            getRoot().removeChild(cards.remove(cards.size() - 1));
        }
        if (cards.isEmpty()) {
            setVisible(false);
        }
    }

    /**
     * Offene Begriffe von unten nach oben.
     *
     * @return Begriffe
     */
    public List<String> terms() {
        return cards.stream().map(c -> c.term).toList();
    }

    /**
     * Textknoten einer Karte.
     *
     * @param level Ebene ab 0
     * @return Text
     */
    public TextWidget textOf(int level) {
        return cards.get(level).text;
    }

    /**
     * Lage einer Karte.
     *
     * @param level Ebene ab 0
     * @return Rechteck
     */
    public Rect2f cardBounds(int level) {
        return cards.get(level).place;
    }

    @Override
    public void layout(float logicalWidth, float logicalHeight) {
        screenW = logicalWidth;
        screenH = logicalHeight;
        getRoot().setBounds(new Rect2f(0.0f, 0.0f, logicalWidth, logicalHeight));
        cards.forEach(c -> c.layout(c.place));
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        boolean inChain = anchor != null && anchor.contains(pointerX, pointerY)
                || cards.stream().anyMatch(c -> c.place.contains(pointerX, pointerY));
        if (inChain || altHeld.getAsBoolean()) {
            outside = 0.0;
            return;
        }
        outside += dt;
        if (outside >= LEAVE_SECONDS && !cards.isEmpty()) {
            outside -= LEAVE_SECONDS;
            closeTop();
        }
    }

    private final class Card extends UiNode {
        private final String term;
        private final TextWidget text;
        private Rect2f place;

        Card(String term, String body) {
            this.term = term;
            this.text = new TextWidget(body);
            text.setFontSize(18.0f);
            addChild(text);
            setPadding(12.0f);
            setBackgroundColorHex(ThemePalette.ELEVATED);
            setBorderColorHex(ThemePalette.BORDER);
            setBorderThickness(1.0f);
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            Rect2f content = text.getBounds();
            text.getLayout().hitTestHyperlink(lx, ly, content.x(), content.y())
                    .filter(glossary::containsKey)
                    .ifPresent(link -> {
                        int level = cards.indexOf(this);
                        truncate(level + 1);
                        if (cards.size() < MAX_DEPTH) {
                            push(link, new Rect2f(lx - 1.0f, ly - 1.0f, 2.0f, 2.0f));
                        }
                    });
            return true;
        }
    }
}
