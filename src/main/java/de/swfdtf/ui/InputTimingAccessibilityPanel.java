package de.swfdtf.ui;

import de.swfdtf.core.InputTiming;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.state.PreferencesState;
import org.lwjgl.glfw.GLFW;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * Regler für Doppelklick-Fenster, Tastenwiederholung und Long-Press ({@code #1996}). Jede Änderung gilt sofort.
 */
public final class InputTimingAccessibilityPanel extends Screen {

    /** Name in der Screen-Registry. */
    public static final String SCREEN_NAME = "input_timing";

    private final PreferencesState preferences;
    private final VBox rows = new VBox();
    private final Slider doubleClick;
    private final Slider repeatDelay;
    private final Slider repeatRate;
    private final Slider longPress;

    /**
     * Erzeugt das Panel.
     *
     * @param preferences Einstellungen
     * @param screens     Screen-Stack
     */
    public InputTimingAccessibilityPanel(PreferencesState preferences, ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL + 80, true);
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        rows.setSpacing(14.0f);
        rows.addChild(UiMediaSupport.createTitleText("Eingabe-Timing", 30.0f));
        doubleClick = row("Doppelklick-Fenster", 150, 800, 400, preferences.getDoubleClickMs(), " ms",
                v -> preferences.setDoubleClickMs(v));
        repeatDelay = row("Wiederhol-Verzögerung", 150, 1000, 500, preferences.getKeyRepeatDelayMs(), " ms",
                v -> preferences.setKeyRepeatDelayMs(v));
        repeatRate = row("Wiederholungen je Sekunde", 2, 50, 30, preferences.getKeyRepeatRate(), "/s",
                v -> preferences.setKeyRepeatRate(v));
        longPress = row("Long-Press-Dauer", 200, 2000, 500, preferences.getLongPressMs(), " ms",
                v -> preferences.setLongPressMs(v));
        rows.addChild(UiMediaSupport.createActionButton("Zurück", 200.0f, 44.0f,
                () -> screens.hideScreen(SCREEN_NAME)));
        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(460.0f, 160.0f);
        Frame card = new Frame();
        UiMediaSupport.styleModalCard(card);
        card.addChild(rows);
        backdrop.addChild(card);
        setRoot(backdrop);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        setVisible(false);
    }

    private Slider row(String name, int min, int max, int standard, int stored, String unit, Consumer<Integer> set) {
        IntFunction<String> text = v -> name + ": " + v + unit;
        TextWidget label = new TextWidget(stored > 0 ? text.apply(stored) : name + ": Standard");
        label.setFontSize(20.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        label.setPreferredSize(420.0f, 34.0f);
        Slider slider = new Slider(stored > 0 ? stored : standard, min, max, v -> {
            set.accept(Math.round(v));
            label.setText(text.apply(Math.round(v)));
            apply(preferences);
        });
        slider.setStep(1.0f);
        slider.setPreferredSize(420.0f, 34.0f);
        HBox line = new HBox();
        line.setSpacing(14.0f);
        line.setAlignCenterY(true);
        line.addChild(label);
        line.addChild(slider);
        rows.addChild(line);
        return slider;
    }

    /**
     * Gibt die gespeicherten Werte an die Eingabe weiter.
     *
     * @param preferences Einstellungen
     */
    static void apply(PreferencesState preferences) {
        InputTiming.apply(preferences.getDoubleClickMs(), preferences.getKeyRepeatDelayMs(),
                preferences.getKeyRepeatRate(), preferences.getLongPressMs());
    }

    Slider doubleClickSlider() {
        return doubleClick;
    }

    Slider repeatDelaySlider() {
        return repeatDelay;
    }

    Slider repeatRateSlider() {
        return repeatRate;
    }

    Slider longPressSlider() {
        return longPress;
    }
}
