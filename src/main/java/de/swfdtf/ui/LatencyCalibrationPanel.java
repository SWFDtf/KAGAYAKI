package de.swfdtf.ui;

import de.swfdtf.state.PreferencesState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Audio/video offset test ({@code #2109}): every second a flash and a click start together; the player taps to the
 * click they hear, and the median distance of the taps from the flashes is stored as the offset.
 */
public final class LatencyCalibrationPanel extends VBox {

    /** Taps needed before the result counts. */
    public static final int TAPS_NEEDED = 8;

    private static final double PERIOD_SECONDS = 1.0;
    private static final double FLASH_SECONDS = 0.1;

    private final PreferencesState prefs;
    private final Runnable click;
    private final TextWidget flash = new TextWidget(" ");
    private final TextWidget result = new TextWidget("");
    private final List<Double> offsets = new ArrayList<>();
    private double time;
    private int beat = -1;

    /**
     * Creates the panel.
     *
     * @param prefs preferences receiving the offset
     * @param click plays the reference click
     */
    public LatencyCalibrationPanel(PreferencesState prefs, Runnable click) {
        this.prefs = Objects.requireNonNull(prefs, "prefs must not be null");
        this.click = Objects.requireNonNull(click, "click must not be null");
        setSpacing(16.0f);
        flash.setFontSize(96.0f);
        addChild(new TextWidget("Tippe im Takt des Klicks, den du hörst."));
        addChild(flash);
        addChild(result);
        addChild(UiMediaSupport.createActionButton("Tippen", 200.0f, 44.0f, this::tap));
        showResult();
    }

    /** Restarts the measurement. */
    public void reset() {
        offsets.clear();
        time = 0.0;
        beat = -1;
        showResult();
    }

    /** Records one tap at the current time and stores the median offset once enough taps are in. */
    public void tap() {
        double offset = time - Math.rint(time / PERIOD_SECONDS) * PERIOD_SECONDS;
        offsets.add(offset);
        if (offsets.size() >= TAPS_NEEDED) {
            List<Double> sorted = new ArrayList<>(offsets);
            Collections.sort(sorted);
            double median = (sorted.get((sorted.size() - 1) / 2) + sorted.get(sorted.size() / 2)) / 2.0;
            prefs.setAvOffsetMillis((int) Math.round(median * 1000.0));
        }
        showResult();
    }

    private void showResult() {
        result.setText(offsets.size() < TAPS_NEEDED
                ? "Noch " + (TAPS_NEEDED - offsets.size()) + " Mal. Gespeichert: " + prefs.getAvOffsetMillis() + " ms"
                : "Gespeichert: " + prefs.getAvOffsetMillis() + " ms");
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        time += dt;
        int current = (int) Math.floor(time / PERIOD_SECONDS);
        if (current != beat) {
            beat = current;
            click.run();
        }
        String lit = time - current * PERIOD_SECONDS < FLASH_SECONDS ? "●" : " ";
        if (!lit.equals(flash.getText())) {
            flash.setText(lit);
        }
    }
}
