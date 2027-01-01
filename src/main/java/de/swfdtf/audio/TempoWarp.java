package de.swfdtf.audio;

/**
 * Passt das Tempo eines laufenden Stücks an Spielereignisse an, ohne die Tonhöhe zu ändern
 * ({@code #2061}): WSOLA in Echtzeit, das neue Tempo wird über eine halbe Sekunde angefahren und auf
 * ±15 % begrenzt.
 */
public final class TempoWarp {

    private final float[] source;
    private final double baseBpm;
    private final int window;
    private final int hop;
    private final int search;
    private final float[] overlap;
    private final float[] ready;
    private final double smoothing;
    private double speed = 1;
    private double targetSpeed = 1;
    private double position;
    private int previous = -1;
    private int readyAt;

    /**
     * Erzeugt die Anpassung; das Stück läuft als Schleife.
     *
     * @param source     Monosignal
     * @param sampleRate Abtastrate in Hz
     * @param baseBpm    Tempo der Aufnahme
     */
    public TempoWarp(float[] source, int sampleRate, double baseBpm) {
        this.source = source.clone();
        this.baseBpm = baseBpm;
        this.window = sampleRate * 40 / 1000;
        this.hop = window / 2;
        this.search = sampleRate * 15 / 1000;
        if (source.length < window + search) {
            throw new IllegalArgumentException("source too short");
        }
        this.overlap = new float[hop];
        this.ready = new float[hop];
        this.readyAt = hop;
        this.smoothing = 1 - Math.exp(-(hop / (double) sampleRate) / 0.15);
    }

    /**
     * Setzt das Zieltempo.
     *
     * @param bpm Schläge je Minute
     */
    public void setTempo(double bpm) {
        targetSpeed = Math.clamp(bpm / baseBpm, 0.85, 1.15);
    }

    /**
     * Aktuelles Tempo.
     *
     * @return Schläge je Minute
     */
    public double tempo() {
        return baseBpm * speed;
    }

    /**
     * Rendert die nächsten Frames.
     *
     * @param out    Ziel
     * @param frames Anzahl
     */
    public void render(float[] out, int frames) {
        for (int i = 0; i < frames; i++) {
            if (readyAt == hop) {
                nextHop();
            }
            out[i] = ready[readyAt++];
        }
    }

    private void nextHop() {
        speed += (targetSpeed - speed) * smoothing;
        int ideal = (int) position;
        int best = ideal;
        if (previous >= 0) {
            int natural = previous + hop;
            double bestScore = Double.NEGATIVE_INFINITY;
            for (int at = ideal - search; at <= ideal + search; at++) {
                double dot = 0;
                double energy = 1e-12;
                for (int i = 0; i < hop; i++) {
                    float a = sample(at + i);
                    dot += a * sample(natural + i);
                    energy += a * a;
                }
                double score = dot / Math.sqrt(energy);
                if (score > bestScore) {
                    bestScore = score;
                    best = at;
                }
            }
        }
        for (int i = 0; i < hop; i++) {
            double w = 0.5 - 0.5 * Math.cos(Math.PI * i / hop);
            ready[i] = previous < 0 ? sample(best + i) : (float) (overlap[i] + sample(best + i) * w);
            overlap[i] = (float) (sample(best + hop + i) * (1 - w));
        }
        previous = best;
        position += hop * speed;
        if (position >= source.length) {
            position -= source.length;
            previous -= source.length;
            previous = Math.floorMod(previous, source.length);
        }
        readyAt = 0;
    }

    private float sample(int index) {
        return source[Math.floorMod(index, source.length)];
    }
}
