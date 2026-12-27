package de.swfdtf.ui;

import de.swfdtf.graphics.ColorBlindnessFilter.AccessibilityMode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Studio-Leiste für die Sehschwächen-Vorschau ({@code #1981}): ein Klick je Filter. Sie meldet nur den Modus weiter und
 * fasst keine Spieleinstellung an.
 */
public final class AccessibilitySimulatorToolbar extends VBox {

    /** Simulationsmodus. */
    public enum Mode {
        /** Ohne Filter. */
        NONE("Normal", AccessibilityMode.NONE),
        /** Rotblindheit. */
        PROTANOPIA("Protan", AccessibilityMode.PROTANOPIA),
        /** Grünblindheit. */
        DEUTERANOPIA("Deutan", AccessibilityMode.DEUTERANOPIA),
        /** Blaublindheit. */
        TRITANOPIA("Tritan", AccessibilityMode.TRITANOPIA),
        /** Unschärfe. */
        BLUR("Unschärfe", AccessibilityMode.NONE),
        /** Graustufen. */
        MONOCHROME("Mono", AccessibilityMode.GRAYSCALE),
        /** Hoher Kontrast. */
        HIGH_CONTRAST("Kontrast", AccessibilityMode.HIGH_CONTRAST);

        private final String label;
        private final AccessibilityMode colors;

        Mode(String label, AccessibilityMode colors) {
            this.label = label;
            this.colors = colors;
        }

        AccessibilityMode colors() {
            return colors;
        }
    }

    private final Consumer<Mode> sink;
    private final List<TextButton> buttons = new ArrayList<>();
    private Mode mode = Mode.NONE;

    /**
     * Erzeugt die Leiste.
     *
     * @param sink Empfänger des gewählten Modus
     */
    public AccessibilitySimulatorToolbar(Consumer<Mode> sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
        setSpacing(6.0f);
        addChild(UiMediaSupport.createTitleText("Sehschwächen-Vorschau", 16.0f));
        HBox row = null;
        for (Mode value : Mode.values()) {
            if (value.ordinal() % 4 == 0) {
                row = new HBox();
                row.setSpacing(6.0f);
                addChild(row);
            }
            TextButton button = UiMediaSupport.createActionButton(value.label, 120.0f, 32.0f, () -> select(value));
            button.setId("a11y-preview-" + value.name());
            button.setSelected(value == mode);
            buttons.add(button);
            row.addChild(button);
        }
    }

    /**
     * Wählt einen Modus.
     *
     * @param value Modus
     */
    public void select(Mode value) {
        mode = Objects.requireNonNull(value, "value");
        for (Mode candidate : Mode.values()) {
            buttons.get(candidate.ordinal()).setSelected(candidate == mode);
        }
        sink.accept(mode);
    }

    /**
     * Gewählter Modus.
     *
     * @return Modus
     */
    public Mode mode() {
        return mode;
    }
}
