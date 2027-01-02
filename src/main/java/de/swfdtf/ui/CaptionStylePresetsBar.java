package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PreferencesState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Untertitel-Vorgaben mit Musterzeile ({@code #1987}). Die Vorschau misst nach dem Layout Zeilenhöhe und Randabstand
 * der gewählten Vorgabe und zeigt das Ergebnis an.
 */
public final class CaptionStylePresetsBar extends VBox {

    /** Kleinste lesbare Zeilenhöhe als Vielfaches der Schrift (WCAG 1.4.12 nennt 1,5 für Fließtext). */
    public static final float MIN_LINE_HEIGHT = 1.2f;

    /** Kleinster Abstand des Textes zum Kastenrand in Canvas-Pixeln. */
    public static final float MIN_PADDING = 8.0f;

    /** Kleinster Abstand des Kastens zum Bildrand als Anteil der Höhe. */
    public static final float MIN_MARGIN = 0.05f;

    /** Vorgabe. */
    public enum Preset {
        /** Weiße Schrift mit Schatten ohne Kasten. */
        CINEMA_SHADOW("Kino-Schatten", "#000000", 0.0f, "#ffffff", 1.3f),
        /** Durchscheinendes Band. */
        BAND("Halbtransparentes Band", "#000000", 0.55f, "#ffffff", 1.35f),
        /** Deckender Kasten. */
        BOX("Vollbox", "#000000", 1.0f, "#ffffff", 1.4f),
        /** Gelb auf Schwarz. */
        HIGH_CONTRAST("Hoher Kontrast Gelb-auf-Schwarz", "#000000", 1.0f, "#ffff00", 1.5f);

        private final String label;
        private final String background;
        private final float backgroundAlpha;
        private final String text;
        private final float lineHeight;

        Preset(String label, String background, float backgroundAlpha, String text, float lineHeight) {
            this.label = label;
            this.background = background;
            this.backgroundAlpha = backgroundAlpha;
            this.text = text;
            this.lineHeight = lineHeight;
        }

        /**
         * Name.
         *
         * @return Name
         */
        public String label() {
            return label;
        }

        /**
         * Schriftfarbe.
         *
         * @return Hex
         */
        public String textColor() {
            return text;
        }

        /**
         * Kastenfarbe mit Alpha.
         *
         * @return {@code #rrggbbaa}
         */
        public String boxColor() {
            return background + String.format(Locale.ROOT, "%02x", Math.round(backgroundAlpha * 255));
        }

        /**
         * Zeilenhöhe.
         *
         * @return Vielfaches der Schriftgröße
         */
        public float lineHeight() {
            return lineHeight;
        }

        /**
         * Vorgabe zu einem gespeicherten Namen.
         *
         * @param name Enum-Name
         * @return Vorgabe oder {@code null}
         */
        public static Preset byName(String name) {
            for (Preset preset : values()) {
                if (preset.name().equals(name)) {
                    return preset;
                }
            }
            return null;
        }
    }

    /**
     * Messergebnis der Vorschau.
     *
     * @param lineHeight   Zeilenhöhe als Vielfaches der Schrift
     * @param padding      kleinster Abstand Text zu Kastenrand
     * @param margin       kleinster Abstand Kasten zu Bildrand als Anteil der Bildhöhe
     * @param lineHeightOk Zeilenhöhe reicht
     * @param marginOk     Abstände reichen
     */
    public record Check(float lineHeight, float padding, float margin, boolean lineHeightOk, boolean marginOk) {
    }

    private final Consumer<Preset> apply;
    private final PreferencesState prefs;
    private final Fixed picture = new Fixed();
    private final Frame box = new Frame();
    private final TextWidget sample = new TextWidget("Lena: Hörst du das? So sehen die Untertitel aus.");
    private final TextWidget result = UiMediaSupport.createMutedText("", 18.0f);
    private final List<TextButton> buttons = new ArrayList<>();
    private final TextButton scaleButton;
    private final TextButton opacityButton;
    private final TextButton prefixButton;

    /**
     * Erzeugt die Leiste.
     *
     * @param prefs Einstellungen
     * @param apply wird mit der gewählten Vorgabe aufgerufen
     */
    public CaptionStylePresetsBar(PreferencesState prefs, Consumer<Preset> apply) {
        this.prefs = Objects.requireNonNull(prefs, "prefs");
        this.apply = Objects.requireNonNull(apply, "apply");
        setSpacing(12.0f);
        HBox row = new HBox();
        row.setSpacing(8.0f);
        for (Preset preset : Preset.values()) {
            TextButton button = UiMediaSupport.createActionButton(preset.label(), 260.0f, 40.0f, () -> select(preset));
            button.setId("caption-" + preset.name());
            buttons.add(button);
            row.addChild(button);
        }
        addChild(row);
        // #2753: Größe, Deckkraft der Box und Sprechername.
        HBox own = new HBox();
        own.setSpacing(8.0f);
        scaleButton = UiMediaSupport.createActionButton("", 260.0f, 40.0f, this::cycleScale);
        opacityButton = UiMediaSupport.createActionButton("", 260.0f, 40.0f, this::cycleOpacity);
        prefixButton = UiMediaSupport.createActionButton("", 260.0f, 40.0f, () -> {
            prefs.setCaptionSpeakerPrefix(!prefs.isCaptionSpeakerPrefix());
            labelOwn();
        });
        own.addChild(scaleButton);
        own.addChild(opacityButton);
        own.addChild(prefixButton);
        addChild(own);
        labelOwn();
        picture.setPreferredSize(1100.0f, 300.0f);
        picture.setBackgroundColorHex("#5a6b7d");
        sample.setFontSize(24.0f);
        sample.setDropShadow(true);
        box.addChild(sample);
        picture.addChildAt(box, 60.0f, 180.0f, 980.0f, 90.0f);
        addChild(picture);
        addChild(result);
        show(Preset.byName(prefs.getCaptionPreset()) == null ? Preset.BAND
                : Preset.byName(prefs.getCaptionPreset()));
    }

    /**
     * Wählt eine Vorgabe und merkt sie in den Einstellungen.
     *
     * @param preset Vorgabe
     */
    public void select(Preset preset) {
        prefs.setCaptionPreset(preset.name());
        show(preset);
        apply.accept(preset);
    }

    private void cycleScale() {
        float next = prefs.getCaptionScale() + 0.25f;
        prefs.setCaptionScale(next > 2.0f ? 0.75f : next);
        labelOwn();
    }

    // Vorgabe, 0 %, 25 %, 55 %, 85 %, 100 %
    private void cycleOpacity() {
        float now = prefs.getCaptionOpacity();
        float next = -1.0f;
        for (float step : new float[] {0.0f, 0.25f, 0.55f, 0.85f, 1.0f}) {
            if (step > now + 0.001f) {
                next = step;
                break;
            }
        }
        prefs.setCaptionOpacity(next);
        labelOwn();
    }

    private void labelOwn() {
        scaleButton.setText("Größe: " + Math.round(prefs.getCaptionScale() * 100) + " %");
        opacityButton.setText("Deckkraft: " + (prefs.getCaptionOpacity() < 0.0f
                ? "Vorgabe" : Math.round(prefs.getCaptionOpacity() * 100) + " %"));
        prefixButton.setText("Sprechername: " + (prefs.isCaptionSpeakerPrefix() ? "an" : "aus"));
    }

    private void show(Preset preset) {
        box.setBackgroundColorHex(preset.boxColor());
        box.setPadding(18.0f, 12.0f);
        sample.setColorHex(preset.textColor());
        sample.setLineSpacing(preset.lineHeight());
        for (Preset candidate : Preset.values()) {
            buttons.get(candidate.ordinal()).setSelected(candidate == preset);
        }
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Check check = check();
        result.setText(String.format(Locale.ROOT, "Zeilenhöhe %.2f %s · Randabstand %.0f px / %.0f %% %s",
                check.lineHeight(), check.lineHeightOk() ? "✓" : "✗", check.padding(), check.margin() * 100,
                check.marginOk() ? "✓" : "✗"));
    }

    /**
     * Misst die Vorschau.
     *
     * @return Ergebnis
     */
    public Check check() {
        Rect2f text = sample.getBounds();
        Rect2f frame = box.getBounds();
        Rect2f screen = picture.getBounds();
        float lineHeight = sample.getLineSpacing();
        float padding = Math.min(Math.min(text.x() - frame.x(), text.y() - frame.y()),
                Math.min(frame.right() - text.right(), frame.bottom() - text.bottom()));
        float height = sample.getLayout() == null ? 0.0f : sample.measure(text.width(), 10_000.0f).y();
        float margin = Math.min(Math.min(frame.x() - screen.x(), screen.right() - frame.right()),
                screen.bottom() - frame.bottom()) / Math.max(1.0f, screen.height());
        return new Check(lineHeight, padding, margin, lineHeight >= MIN_LINE_HEIGHT && height <= text.height(),
                padding >= MIN_PADDING && margin >= MIN_MARGIN);
    }
}
