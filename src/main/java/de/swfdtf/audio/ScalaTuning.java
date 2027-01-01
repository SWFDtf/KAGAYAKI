package de.swfdtf.audio;

import java.util.List;

/**
 * Mikrotonale Stimmung aus Scala-Dateien ({@code #2170}): {@code .scl} liefert die Stufen, eine optionale
 * {@code .kbm} die Referenztaste und -frequenz (lineare Belegung). Synthesizer fragen {@link #frequency(int)}.
 */
public final class ScalaTuning {

    private final double[] cents;
    private int referenceNote = 69;
    private double referenceHz = 440;

    private ScalaTuning(double[] cents) {
        this.cents = cents;
    }

    private static List<String> lines(String text) {
        return text.lines().filter(l -> !l.startsWith("!")).map(String::trim).toList();
    }

    /**
     * Liest eine {@code .scl}-Datei.
     *
     * @param scl Inhalt
     * @return Stimmung mit A4 = 440 Hz auf Taste 69
     * @throws IllegalArgumentException bei fehlerhaftem Inhalt
     */
    public static ScalaTuning parse(String scl) {
        List<String> lines = lines(scl);
        if (lines.size() < 2) {
            throw new IllegalArgumentException("scl needs a description and a note count");
        }
        int count = Integer.parseInt(lines.get(1));
        if (count < 1 || lines.size() < 2 + count) {
            throw new IllegalArgumentException("scl announces " + count + " notes");
        }
        double[] cents = new double[count];
        for (int i = 0; i < count; i++) {
            String value = lines.get(2 + i).split("\\s+")[0];
            if (value.contains(".")) {
                cents[i] = Double.parseDouble(value);
            } else {
                String[] ratio = value.split("/");
                double r = Double.parseDouble(ratio[0]) / (ratio.length > 1 ? Double.parseDouble(ratio[1]) : 1);
                cents[i] = 1200 * Math.log(r) / Math.log(2);
            }
        }
        return new ScalaTuning(cents);
    }

    /**
     * Übernimmt Referenztaste und -frequenz einer {@code .kbm}-Datei.
     *
     * @param kbm Inhalt
     * @return {@code this}
     */
    public ScalaTuning keyboardMapping(String kbm) {
        List<String> lines = lines(kbm);
        if (lines.size() < 7) {
            throw new IllegalArgumentException("kbm needs seven header values");
        }
        referenceNote = Integer.parseInt(lines.get(4));
        referenceHz = Double.parseDouble(lines.get(5));
        return this;
    }

    /**
     * Frequenz einer MIDI-Taste.
     *
     * @param note Taste
     * @return Hz
     */
    public double frequency(int note) {
        int steps = note - referenceNote;
        int periods = Math.floorDiv(steps, cents.length);
        int degree = Math.floorMod(steps, cents.length);
        double total = periods * cents[cents.length - 1] + (degree == 0 ? 0 : cents[degree - 1]);
        return referenceHz * Math.pow(2, total / 1200);
    }
}
