package de.swfdtf.ui;

import de.swfdtf.audio.AudioBusMatrix;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Mischpult über eine {@link AudioBusMatrix} ({@code #2146}): je Bus eine Zeile mit Solo, Mute und Spitzenpegel.
 */
public final class MixerConsolePanel extends VBox {

    private final AudioBusMatrix matrix;
    private final List<Strip> strips = new ArrayList<>();

    /**
     * Zeile eines Busses.
     *
     * @param bus   Busname
     * @param solo  Solo-Schalter
     * @param mute  Stumm-Schalter
     * @param level Name und Spitzenpegel
     */
    public record Strip(String bus, TextButton solo, TextButton mute, TextWidget level) {
    }

    /**
     * Erzeugt das Pult.
     *
     * @param matrix gesteuerte Matrix
     */
    public MixerConsolePanel(AudioBusMatrix matrix) {
        this.matrix = matrix;
        for (String bus : matrix.busNames()) {
            TextButton solo = new TextButton("S", () -> {
                matrix.setSoloed(bus, !matrix.isSoloed(bus));
                refresh();
            });
            TextButton mute = new TextButton("M", () -> {
                matrix.setMuted(bus, !matrix.isMuted(bus));
                refresh();
            });
            TextWidget level = new TextWidget(bus);
            HBox row = new HBox();
            row.addChild(solo);
            row.addChild(mute);
            row.addChild(level);
            addChild(row);
            strips.add(new Strip(bus, solo, mute, level));
        }
        refresh();
    }

    /** Übernimmt Schalter und Spitzenpegel der Matrix in die Anzeige. */
    public void refresh() {
        for (Strip strip : strips) {
            strip.solo().setSelected(matrix.isSoloed(strip.bus()));
            strip.mute().setSelected(matrix.isMuted(strip.bus()));
            double peak = matrix.peakHold(strip.bus());
            strip.level().setText(peak <= 0 ? strip.bus()
                    : String.format(Locale.GERMANY, "%s  %.1f dB", strip.bus(), 20 * Math.log10(peak)));
        }
    }

    /**
     * Zeilen in Busreihenfolge.
     *
     * @return Zeilen
     */
    public List<Strip> strips() {
        return List.copyOf(strips);
    }
}
