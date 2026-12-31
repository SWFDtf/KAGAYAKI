package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Beliebig viele logische Schleifen auf begrenzt vielen Hardware-Quellen ({@code #2096}). Unhörbare
 * Stimmen sind nur eine Startzeit; wird eine wieder hörbar, beginnt sie an der Phase, die sie
 * inzwischen erreicht hätte.
 */
public final class VirtualVoiceSystem {

    /** Ausgabe auf echte Quellen. */
    public interface Backend {
        /**
         * Startet eine Schleife.
         *
         * @param voice        Nummer der logischen Stimme
         * @param sound        Kennung des Klangs (bei OpenAL der Buffer)
         * @param offsetFrames Startposition in der Schleife
         * @param gain         Lautstärke
         */
        void start(int voice, int sound, long offsetFrames, float gain);

        /**
         * Ändert die Lautstärke einer laufenden Stimme.
         *
         * @param voice Nummer
         * @param gain  Lautstärke
         */
        void gain(int voice, float gain);

        /**
         * Beendet eine Stimme und gibt ihre Quelle frei.
         *
         * @param voice Nummer
         */
        void stop(int voice);
    }

    private static final float AUDIBLE = 0.001f;
    private static final double REFERENCE = 1.0;

    private static final class Voice {
        private final int id;
        private final int sound;
        private final long length;
        private final long startFrame;
        private final float volume;
        private final Vector3f position;
        private float audibility;
        private boolean real;

        private Voice(int id, int sound, long length, long startFrame, float volume, Vector3fc position) {
            this.id = id;
            this.sound = sound;
            this.length = length;
            this.startFrame = startFrame;
            this.volume = volume;
            this.position = new Vector3f(position);
        }
    }

    private final Backend backend;
    private final int maxReal;
    private final List<Voice> voices = new ArrayList<>();

    /**
     * Erzeugt das System.
     *
     * @param backend Ausgabe
     * @param maxReal Zahl der Hardware-Quellen, typisch 64
     */
    public VirtualVoiceSystem(Backend backend, int maxReal) {
        this.backend = backend;
        this.maxReal = maxReal;
    }

    /**
     * Registriert eine Schleife.
     *
     * @param sound    Kennung des Klangs
     * @param length   Schleifenlänge in Frames (größer 0)
     * @param nowFrame aktuelle Zeit in Frames
     * @param volume   Lautstärke
     * @param position Position
     * @return Nummer der Stimme
     */
    public int play(int sound, long length, long nowFrame, float volume, Vector3fc position) {
        if (length <= 0) {
            throw new IllegalArgumentException("length must be > 0");
        }
        int id = voices.size();
        voices.add(new Voice(id, sound, length, nowFrame, volume, position));
        return id;
    }

    /**
     * Verteilt die Hardware-Quellen auf die hörbarsten Stimmen.
     *
     * @param listener Hörerposition
     * @param nowFrame aktuelle Zeit in Frames
     */
    public void update(Vector3fc listener, long nowFrame) {
        for (Voice v : voices) {
            v.audibility = (float) (v.volume * REFERENCE / Math.max(REFERENCE, v.position.distance(listener)));
        }
        List<Voice> ranked = new ArrayList<>(voices);
        ranked.sort(Comparator.<Voice>comparingDouble(v -> v.audibility).reversed());
        // Erst freigeben, dann belegen, damit nie mehr als maxReal Quellen offen sind.
        for (int i = 0; i < ranked.size(); i++) {
            Voice v = ranked.get(i);
            if (v.real && (i >= maxReal || v.audibility < AUDIBLE)) {
                backend.stop(v.id);
                v.real = false;
            }
        }
        for (int i = 0; i < Math.min(maxReal, ranked.size()); i++) {
            Voice v = ranked.get(i);
            if (v.audibility < AUDIBLE) {
                break;
            }
            if (v.real) {
                backend.gain(v.id, v.audibility);
            } else {
                backend.start(v.id, v.sound, Math.floorMod(nowFrame - v.startFrame, v.length), v.audibility);
                v.real = true;
            }
        }
    }

    /**
     * Zahl der Stimmen auf echten Quellen.
     *
     * @return Anzahl
     */
    public int realVoices() {
        return (int) voices.stream().filter(v -> v.real).count();
    }

    /**
     * Zahl aller laufenden Stimmen, auch der nur virtuell geführten.
     *
     * @return Anzahl
     */
    public int totalVoices() {
        return voices.size();
    }
}
