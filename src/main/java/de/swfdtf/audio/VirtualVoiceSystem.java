package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    /** Welche Stimme eine volle Gruppe verliert. */
    public enum Stealing {
        /** Die am längsten läuft. */
        OLDEST,
        /** Die am leisesten beim Hörer ankommt. */
        QUIETEST,
        /** Die am weitesten entfernt ist. */
        FURTHEST
    }

    private record Group(int maxVoices, Stealing stealing) {
    }

    private final Map<String, Group> groups = new HashMap<>();
    private final Map<Integer, String> members = new HashMap<>();
    private final Vector3f lastListener = new Vector3f();
    private int nextId;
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
        int id = nextId++;
        voices.add(new Voice(id, sound, length, nowFrame, volume, position));
        return id;
    }

    /**
     * Legt eine Polyphonie-Gruppe an ({@code #2155}).
     *
     * @param name      Gruppenname
     * @param maxVoices höchstens gleichzeitige Stimmen
     * @param stealing  Verdrängungsregel
     */
    public void defineGroup(String name, int maxVoices, Stealing stealing) {
        groups.put(name, new Group(Math.max(1, maxVoices), stealing));
    }

    /**
     * Wie {@link #play(int, long, long, float, Vector3fc)}, begrenzt durch eine Gruppe.
     *
     * @param group    Gruppenname
     * @param sound    Kennung des Klangs
     * @param length   Schleifenlänge in Frames
     * @param nowFrame aktuelle Zeit
     * @param volume   Lautstärke
     * @param position Position
     * @return Nummer der Stimme
     * @throws IllegalArgumentException bei unbekannter Gruppe
     */
    public int play(String group, int sound, long length, long nowFrame, float volume, Vector3fc position) {
        Group limit = groups.get(group);
        if (limit == null) {
            throw new IllegalArgumentException("unknown polyphony group: " + group);
        }
        List<Voice> running = voices.stream().filter(v -> group.equals(members.get(v.id))).toList();
        if (running.size() >= limit.maxVoices()) {
            Comparator<Voice> victim = switch (limit.stealing()) {
                case OLDEST -> Comparator.<Voice>comparingLong(v -> v.startFrame).thenComparingInt(v -> v.id);
                case QUIETEST -> Comparator.comparingDouble(v -> v.volume * REFERENCE
                        / Math.max(REFERENCE, v.position.distance(lastListener)));
                case FURTHEST -> Comparator.<Voice>comparingDouble(v -> v.position.distance(lastListener)).reversed();
            };
            stop(running.stream().min(victim).orElseThrow().id);
        }
        int id = play(sound, length, nowFrame, volume, position);
        members.put(id, group);
        return id;
    }

    /**
     * Beendet eine Stimme.
     *
     * @param id Nummer
     */
    public void stop(int id) {
        voices.removeIf(v -> {
            if (v.id != id) {
                return false;
            }
            if (v.real) {
                backend.stop(id);
            }
            return true;
        });
        members.remove(id);
    }

    /**
     * Ob eine Stimme noch läuft.
     *
     * @param id Nummer
     * @return {@code true}, solange sie geführt wird
     */
    public boolean isPlaying(int id) {
        return voices.stream().anyMatch(v -> v.id == id);
    }

    /**
     * Verteilt die Hardware-Quellen auf die hörbarsten Stimmen.
     *
     * @param listener Hörerposition
     * @param nowFrame aktuelle Zeit in Frames
     */
    public void update(Vector3fc listener, long nowFrame) {
        lastListener.set(listener);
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
