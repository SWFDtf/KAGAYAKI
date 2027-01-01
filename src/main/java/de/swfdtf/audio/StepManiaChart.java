package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Liest StepMania-Charts ({@code .sm}, {@code #2184}) mit BPM-Wechseln und Stops in Zeitpunkte relativ zum
 * Musikbeginn.
 */
public final class StepManiaChart {

    /**
     * Eine Zeile mit Pfeilen.
     *
     * @param beat    Schlag
     * @param seconds Zeit in der Musik
     * @param arrows  Zeichen je Spalte, z. B. {@code 1000}
     */
    public record Step(double beat, double seconds, String arrows) {
    }

    private static final Pattern TAG = Pattern.compile("#([A-Z]+):([^;]*);", Pattern.DOTALL);

    private final double offset;
    private final List<double[]> bpms = new ArrayList<>();
    private final List<double[]> stops = new ArrayList<>();
    private final List<Step> steps = new ArrayList<>();

    private StepManiaChart(double offset) {
        this.offset = offset;
    }

    /**
     * Parst den ersten Chart der Datei.
     *
     * @param text Dateiinhalt
     * @return Chart
     * @throws IllegalArgumentException ohne {@code #BPMS}
     */
    public static StepManiaChart parse(String text) {
        String offset = "0";
        String bpms = "";
        String stops = "";
        String notes = "";
        Matcher tag = TAG.matcher(text.replaceAll("//[^\n]*", ""));
        while (tag.find()) {
            String value = tag.group(2).trim();
            switch (tag.group(1)) {
                case "OFFSET" -> offset = value;
                case "BPMS" -> bpms = value;
                case "STOPS" -> stops = value;
                case "NOTES" -> notes = notes.isEmpty() ? value.substring(value.lastIndexOf(':') + 1) : notes;
                default -> {
                }
            }
        }
        StepManiaChart chart = new StepManiaChart(Double.parseDouble(offset));
        pairs(bpms, chart.bpms);
        pairs(stops, chart.stops);
        if (chart.bpms.isEmpty() || chart.bpms.getFirst()[1] <= 0) {
            throw new IllegalArgumentException("missing #BPMS");
        }
        int measure = 0;
        for (String block : notes.split(",")) {
            List<String> rows = block.lines().map(String::trim).filter(l -> !l.isEmpty()).toList();
            for (int i = 0; i < rows.size(); i++) {
                if (!rows.get(i).matches("0+")) {
                    double beat = measure * 4 + 4.0 * i / rows.size();
                    chart.steps.add(new Step(beat, chart.secondsAt(beat), rows.get(i)));
                }
            }
            measure++;
        }
        return chart;
    }

    private static void pairs(String value, List<double[]> target) {
        for (String entry : value.split(",")) {
            String[] parts = entry.trim().split("=");
            if (parts.length == 2) {
                target.add(new double[] {Double.parseDouble(parts[0]), Double.parseDouble(parts[1])});
            }
        }
    }

    /**
     * Zeit eines Schlags.
     *
     * @param beat Schlag
     * @return Sekunden in der Musik
     */
    public double secondsAt(double beat) {
        double seconds = -offset;
        double at = 0;
        double bpm = bpms.getFirst()[1];
        for (int i = 1; i < bpms.size() && bpms.get(i)[0] < beat; i++) {
            seconds += (bpms.get(i)[0] - at) * 60 / bpm;
            at = bpms.get(i)[0];
            bpm = bpms.get(i)[1];
        }
        seconds += (beat - at) * 60 / bpm;
        for (double[] stop : stops) {
            // Ein Pfeil auf dem Stop-Schlag kommt vor der Pause.
            if (stop[0] < beat) {
                seconds += stop[1];
            }
        }
        return seconds;
    }

    /**
     * Alle Zeilen mit Pfeilen.
     *
     * @return in Zeitfolge
     */
    public List<Step> steps() {
        return List.copyOf(steps);
    }
}
