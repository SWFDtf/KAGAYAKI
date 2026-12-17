package de.swfdtf.xr;

import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.ChoiceMenuScreen;
import de.swfdtf.ui.TextButton;

import java.util.List;
import java.util.Objects;

/**
 * Bindet das unveränderte {@link ChoiceMenuScreen} an den Strahl ({@code #6032}).
 */
public final class XrChoiceMenuTarget implements XrMenuTarget {

    private final ChoiceMenuScreen screen;
    private final float width;
    private final float height;

    /**
     * Erzeugt den Adapter.
     *
     * @param screen Auswahlmenü
     * @param width logische Breite
     * @param height logische Höhe
     */
    public XrChoiceMenuTarget(ChoiceMenuScreen screen, float width, float height) {
        this.screen = Objects.requireNonNull(screen, "screen");
        this.width = width;
        this.height = height;
    }

    @Override
    public Rect2f surface() {
        return new Rect2f(0, 0, width, height);
    }

    @Override
    public List<Rect2f> items() {
        screen.layout(width, height);
        return screen.getOptionButtons().stream().map(TextButton::getBounds).toList();
    }

    @Override
    public void highlight(int index) {
        List<TextButton> buttons = screen.getOptionButtons();
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setHoveredDeep(i == index);
        }
    }

    @Override
    public boolean activate(int index) {
        TextButton button = screen.getOptionButtons().get(index);
        if (!button.isEnabled()) {
            return false;
        }
        button.click();
        return true;
    }
}
