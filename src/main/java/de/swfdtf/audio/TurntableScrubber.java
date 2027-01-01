package de.swfdtf.audio;

/** Spielt einen Puffer mit beliebigem Tempo vor und zurück, kubisch (Hermite) interpoliert ({@code #2181}). */
public final class TurntableScrubber {

    private final float[] audio;
    private double position;

    /**
     * Erzeugt den Plattenspieler.
     *
     * @param audio Mono-Aufnahme
     */
    public TurntableScrubber(float[] audio) {
        this.audio = audio.clone();
    }

    /**
     * Setzt die Nadel.
     *
     * @param frame Position, wird auf die Aufnahme begrenzt
     */
    public void seek(double frame) {
        position = Math.clamp(frame, 0, Math.max(0, audio.length - 1));
    }

    /**
     * Position der Nadel.
     *
     * @return Frame
     */
    public double position() {
        return position;
    }

    /**
     * Rendert mit gleitendem Tempo; an den Enden bleibt die Platte stehen und ist still.
     *
     * @param out       Ausgang
     * @param frames    Anzahl
     * @param fromSpeed Tempo am Blockanfang, negativ rückwärts
     * @param toSpeed   Tempo am Blockende
     */
    public void render(float[] out, int frames, double fromSpeed, double toSpeed) {
        for (int i = 0; i < frames; i++) {
            double speed = fromSpeed + (toSpeed - fromSpeed) * i / frames;
            int k = (int) position;
            double t = position - k;
            double y0 = at(k - 1);
            double y1 = at(k);
            double y2 = at(k + 1);
            double y3 = at(k + 2);
            double c1 = 0.5 * (y2 - y0);
            double c2 = y0 - 2.5 * y1 + 2 * y2 - 0.5 * y3;
            double c3 = 0.5 * (y3 - y0) + 1.5 * (y1 - y2);
            double next = position + speed;
            boolean stuck = next < 0 || next > audio.length - 1;
            out[i] = stuck || audio.length == 0 ? 0f : (float) (((c3 * t + c2) * t + c1) * t + y1);
            seek(next);
        }
    }

    private double at(int index) {
        return audio.length == 0 ? 0 : audio[Math.clamp(index, 0, audio.length - 1)];
    }
}
