package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Stinger-Overlay- und Phrase-Tail-Overlap-Mixer ({@code #2030}).
 *
 * <p>Der Mixer summiert Ebenen (Layer) sample-genau auf einer globalen Frame-Achse. Bei einem Takt-gebundenen
 * Übergang ({@link MusicTransitionScheduler.ScheduledTransition}) wird die Vorgänger-Ebene <em>nicht</em> am
 * Umschaltpunkt abgeschnitten: sie spielt unverändert (ohne Fade, ohne Gain-Änderung) weiter bis
 * {@code switchFrame + tailFrames}, sodass ihr Hall-/Ausklang-Tail über den Attack des Nachfolgers und den Stinger
 * hinweg klingt. Der Nachfolger beginnt bei {@code incomingStartFrame} (Auftakt), der Stinger exakt auf dem
 * Umschaltpunkt. Nur {@code IMMEDIATE_CROSSFADE}-Übergänge blenden den Vorgänger gleichleistungs-basiert aus.</p>
 */
public final class StingerTailMixer {

    /** Eine Mixer-Ebene. */
    private static final class Layer {
        private final String name;
        private final float[] samples;
        private final long startFrame;
        private long endFrame;
        private final float gain;
        private long fadeInFrames;
        private long fadeOutStart = -1;
        private long fadeOutFrames;

        Layer(String name, float[] samples, long startFrame, float gain) {
            this.name = name;
            this.samples = samples;
            this.startFrame = startFrame;
            this.endFrame = startFrame + samples.length;
            this.gain = gain;
        }
    }

    private final int sampleRate;
    private final List<Layer> layers = new ArrayList<>();

    /**
     * Erzeugt einen Mixer.
     *
     * @param sampleRate Abtastrate in Hz (&gt; 0)
     */
    public StingerTailMixer(int sampleRate) {
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("sampleRate must be > 0");
        }
        this.sampleRate = sampleRate;
    }

    /**
     * Abtastrate des Mixers.
     *
     * @return Hz
     */
    public int sampleRate() {
        return sampleRate;
    }

    /**
     * Fügt eine Ebene hinzu, die ab {@code startFrame} bis zum Ende ihrer Samples spielt.
     *
     * @param name       Ebenenname
     * @param samples    Mono-Samples
     * @param startFrame globaler Start-Frame
     * @param gain       linearer Gain
     * @return Ebenen-Handle
     */
    public int addLayer(String name, float[] samples, long startFrame, float gain) {
        Objects.requireNonNull(samples, "samples must not be null");
        layers.add(new Layer(name, samples, startFrame, gain));
        return layers.size() - 1;
    }

    /**
     * Fügt einen Stinger hinzu, dessen erster Sample auf {@code frame} liegt (z. B. eine Raster-Linie).
     *
     * @param name    Stinger-Name
     * @param samples Mono-Samples
     * @param frame   globaler Start-Frame
     * @param gain    linearer Gain
     * @return Ebenen-Handle
     */
    public int addStinger(String name, float[] samples, long frame, float gain) {
        return addLayer(name, samples, frame, gain);
    }

    /**
     * Begrenzt eine Ebene auf {@code switchFrame + tailFrames}. Innerhalb dieses Bereichs wird nichts verändert,
     * der Tail klingt also vollständig aus.
     *
     * @param layer       Ebenen-Handle
     * @param switchFrame Umschaltpunkt
     * @param tailFrames  Tail-Länge in Frames
     */
    public void endWithTail(int layer, long switchFrame, long tailFrames) {
        Layer l = layers.get(layer);
        l.endFrame = Math.min(l.endFrame, switchFrame + Math.max(0, tailFrames));
    }

    /**
     * Letzter (exklusiver) Frame einer Ebene.
     *
     * @param layer Ebenen-Handle
     * @return Ende-Frame
     */
    public long layerEndFrame(int layer) {
        return layers.get(layer).endFrame;
    }

    /**
     * Wendet einen geplanten Übergang an: Vorgänger läuft mit Tail weiter (oder blendet bei
     * {@code IMMEDIATE_CROSSFADE} aus), Nachfolger und optionaler Stinger werden eingefügt.
     *
     * @param outgoing   Handle der Vorgänger-Ebene
     * @param tailFrames Tail-Länge des Vorgängers in Frames (ignoriert bei {@code IMMEDIATE_CROSSFADE})
     * @param t          geplanter Übergang
     * @param incoming   Samples des Nachfolgers (ab {@code incomingStartFrame})
     * @param stinger    optionale Stinger-Samples (Start auf dem Umschaltpunkt), {@code null} für keinen
     * @return Handle der Nachfolger-Ebene
     */
    public int applyTransition(int outgoing, long tailFrames, MusicTransitionScheduler.ScheduledTransition t,
                               float[] incoming, float[] stinger) {
        Objects.requireNonNull(t, "t must not be null");
        int in = addLayer(t.toId(), incoming, t.incomingStartFrame(), 1.0f);
        if (t.quantize() == MusicTransitionScheduler.Quantize.IMMEDIATE_CROSSFADE) {
            Layer out = layers.get(outgoing);
            out.fadeOutStart = t.switchFrame();
            out.fadeOutFrames = t.crossfadeFrames();
            out.endFrame = Math.min(out.endFrame, t.switchFrame() + t.crossfadeFrames());
            layers.get(in).fadeInFrames = t.crossfadeFrames();
        } else {
            endWithTail(outgoing, t.switchFrame(), tailFrames);
        }
        if (stinger != null) {
            addStinger("stinger", stinger, t.switchFrame(), 1.0f);
        }
        return in;
    }

    /**
     * Rendert {@code frames} Frames ab {@code fromFrame} und <em>addiert</em> sie in {@code out}.
     *
     * @param fromFrame globaler Frame von {@code out[0]}
     * @param out       Zielpuffer (Summation, vom Aufrufer vorab genullt)
     * @param frames    Anzahl Frames (&lt;= {@code out.length})
     */
    public void render(long fromFrame, float[] out, int frames) {
        for (Layer l : layers) {
            long from = Math.max(fromFrame, l.startFrame);
            long to = Math.min(fromFrame + frames, Math.min(l.endFrame, l.startFrame + l.samples.length));
            for (long f = from; f < to; f++) {
                float v = l.samples[(int) (f - l.startFrame)] * l.gain;
                if (l.fadeInFrames > 0 && f - l.startFrame < l.fadeInFrames) {
                    v *= (float) Math.sin(Math.PI / 2.0 * (f - l.startFrame) / l.fadeInFrames);
                }
                if (l.fadeOutStart >= 0 && f >= l.fadeOutStart && l.fadeOutFrames > 0) {
                    v *= (float) Math.cos(Math.PI / 2.0 * (f - l.fadeOutStart) / l.fadeOutFrames);
                }
                out[(int) (f - fromFrame)] += v;
            }
        }
    }

    /**
     * Name einer Ebene.
     *
     * @param layer Ebenen-Handle
     * @return Name
     */
    public String layerName(int layer) {
        return layers.get(layer).name;
    }
}
