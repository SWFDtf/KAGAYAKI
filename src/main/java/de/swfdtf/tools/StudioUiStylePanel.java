package de.swfdtf.tools;

import de.swfdtf.ui.MathExpressionSpinBox;
import de.swfdtf.ui.Slider;
import de.swfdtf.ui.StudioThemePipetteTool;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextInput;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.UiStyleHotPatchBridge;
import de.swfdtf.ui.VBox;

import java.io.IOException;
import java.util.List;
import java.util.function.Supplier;

/**
 * Inspector-Abschnitt „Live UI Style“ ({@code #1937}): Regler und Zahlenfeld ändern Abstände, Größen und
 * Flex-Eigenschaften eines Knotens (ID) oder ein Theme-Token ({@code --name}) im laufenden Spiel über die
 * {@link UiStyleHotPatchBridge}.
 */
public final class StudioUiStylePanel {

    private record Property(String name, float max) {
    }

    private static final List<Property> PROPERTIES = List.of(new Property("padding", 64), new Property("width", 1920),
            new Property("height", 1080), new Property("alpha", 1), new Property("corner_radius", 48),
            new Property("spacing", 64), new Property("gap", 64), new Property("flex_grow", 8));

    private final Supplier<UiStyleHotPatchBridge> bridge;
    private final VBox node = new VBox();
    private final TextInput target = new TextInput("", null);
    private final TextButton propertyButton;
    private final Slider slider;
    private final MathExpressionSpinBox field;
    private final TextWidget status = new TextWidget("");
    private UiStyleHotPatchBridge.Client client;
    private int property;

    /**
     * Erzeugt den Abschnitt.
     *
     * @param bridge Brücke des laufenden Spiels, {@code null} solange keines läuft
     */
    public StudioUiStylePanel(Supplier<UiStyleHotPatchBridge> bridge) {
        this.bridge = bridge;
        node.setSpacing(6.0f).setFillWidth(true);
        TextWidget title = new TextWidget("Live UI Style (Knoten-ID oder --token)");
        title.setFontSize(14.0f).setColorHex(ThemePalette.TEXT_MUTED);
        target.setPreferredSize(560.0f, 36.0f);
        propertyButton = new TextButton(PROPERTIES.get(0).name(), this::nextProperty);
        propertyButton.setPreferredSize(240.0f, 34.0f);
        field = new MathExpressionSpinBox(0.0f, 0.0f, 100_000.0f, this::fromField);
        field.setPreferredSize(240.0f, 36.0f);
        slider = new Slider(0.0f, 0.0f, 1.0f, this::fromSlider);
        slider.setPreferredSize(560.0f, 28.0f);
        status.setFontSize(13.0f).setColorHex(ThemePalette.TEXT_MUTED);
        node.addChild(title);
        node.addChild(target);
        node.addChild(propertyButton);
        node.addChild(slider);
        node.addChild(field);
        node.addChild(status);
    }

    /**
     * Widget des Abschnitts.
     *
     * @return Wurzel
     */
    public UiNode node() {
        return node;
    }

    /**
     * Knoten-ID- bzw. Token-Feld.
     *
     * @return Eingabe
     */
    public TextInput targetInput() {
        return target;
    }

    /**
     * Wertregler (Anteil am Höchstwert der Eigenschaft).
     *
     * @return Regler
     */
    public Slider slider() {
        return slider;
    }

    /**
     * Hängt die Pipette mit Kontrastprüfung an ({@code #1973}): Textfarbe eingeben, „Pipette“, dann in der Vorschau
     * auf den Hintergrund klicken.
     *
     * @param tool Werkzeug des laufenden Spiels, sonst {@code null}
     */
    public void bindPipette(Supplier<StudioThemePipetteTool> tool) {
        TextInput color = new TextInput(ThemePalette.TEXT_PRIMARY, null);
        color.setPreferredSize(240.0f, 36.0f);
        TextWidget result = new TextWidget("");
        result.setFontSize(13.0f).setColorHex(ThemePalette.TEXT_MUTED);
        TextButton pick = new TextButton("Pipette: Kontrast zur Textfarbe", () -> {
            StudioThemePipetteTool running = tool.get();
            if (running == null) {
                result.setText("Kein laufendes Spiel.");
                return;
            }
            try {
                running.arm(color.getText().trim(), measured -> result.setText(measured.message()));
                result.setText("Jetzt in der Vorschau klicken.");
            } catch (IllegalArgumentException ex) {
                result.setText("Farbe als #rrggbb angeben.");
            }
        });
        pick.setPreferredSize(560.0f, 34.0f);
        node.addChild(color);
        node.addChild(pick);
        node.addChild(result);
    }

    private void nextProperty() {
        property = (property + 1) % PROPERTIES.size();
        propertyButton.setText(PROPERTIES.get(property).name());
    }

    private void fromSlider(float share) {
        float value = share * PROPERTIES.get(property).max();
        field.setValue(value);
        send(value);
    }

    private void fromField(float value) {
        slider.setValue(value / PROPERTIES.get(property).max());
        send(value);
    }

    private void send(float value) {
        String id = target.getText().trim();
        UiStyleHotPatchBridge running = bridge.get();
        if (id.isEmpty() || running == null) {
            status.setText(running == null ? "Kein laufendes Spiel." : "Knoten-ID fehlt.");
            return;
        }
        try {
            if (client == null) {
                client = new UiStyleHotPatchBridge.Client(running.port(), running.key());
            }
            if (id.startsWith("--")) {
                client.send("", id, Float.toString(value));
            } else {
                client.send(id, PROPERTIES.get(property).name(), Float.toString(value));
            }
            status.setText(id + " = " + value);
        } catch (IOException ex) {
            close();
            status.setText("Senden fehlgeschlagen: " + ex.getMessage());
        }
    }

    /** Trennt die Verbindung. */
    public void close() {
        if (client != null) {
            try {
                client.close();
            } catch (IOException ex) {
                status.setText(ex.getMessage());
            }
            client = null;
        }
    }
}
