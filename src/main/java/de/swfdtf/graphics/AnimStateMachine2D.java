package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Zustandsautomat mit 2D-Blend-Tree für Sprite-Animationen ({@code #1482}). Übergänge werden durch Trigger oder das
 * Clip-Ende ausgelöst und überblendet. {@code onFrame}-Callbacks feuern für jedes betretene Bild genau einmal je
 * Durchlauf, auch wenn ein großer Zeitschritt mehrere Bilder überspringt. Gerechnet wird in ganzen Nanosekunden.
 * Ein ausblendender Zustand feuert keine Callbacks mehr.
 */
public final class AnimStateMachine2D {

    /**
     * Animationsclip.
     *
     * @param name         Name
     * @param frameCount   Anzahl Bilder
     * @param frameSeconds Dauer je Bild
     * @param loop         Wiederholung
     */
    public record Clip(String name, int frameCount, double frameSeconds, boolean loop) {
        /** Prüft die Werte. */
        public Clip {
            if (frameCount < 1 || !(frameSeconds > 0.0)) {
                throw new IllegalArgumentException("frameCount >= 1 und frameSeconds > 0 erwartet");
            }
        }
    }

    /**
     * Stützpunkt eines Blend-Trees.
     *
     * @param clip Clip
     * @param x    erste Parameterkoordinate
     * @param y    zweite Parameterkoordinate
     */
    public record BlendPoint(Clip clip, double x, double y) {
    }

    /**
     * Zu zeichnende Schicht.
     *
     * @param state  Zustand
     * @param clip   Clipname
     * @param frame  Bildindex
     * @param weight Mischgewicht
     */
    public record Layer(String state, String clip, int frame, double weight) {
    }

    private record State(String paramX, String paramY, List<BlendPoint> points) {
    }

    private record Transition(String to, long fadeNanos) {
    }

    private final Map<String, State> states = new LinkedHashMap<>();
    private final Map<String, Transition> triggered = new HashMap<>();
    private final Map<String, Transition> onFinish = new HashMap<>();
    private final Map<String, List<Runnable>> callbacks = new HashMap<>();
    private final Map<String, Double> parameters = new HashMap<>();
    private final Set<String> pending = new HashSet<>();

    private String current;
    private String previous;
    private long time;
    private long previousTime;
    private long fade;
    private long fadeElapsed;
    private long nextFrame;

    /** Erzeugt einen leeren Automaten. */
    public AnimStateMachine2D() {
    }

    /**
     * Legt einen Zustand mit einem Clip an; der erste Zustand ist der Startzustand.
     *
     * @param name Zustand
     * @param clip Clip
     */
    public void addState(String name, Clip clip) {
        addBlendState(name, "", "", List.of(new BlendPoint(clip, 0.0, 0.0)));
    }

    /**
     * Legt einen Blend-Tree-Zustand an. Der erste Stützpunkt bestimmt Takt und Callbacks, die übrigen laufen
     * phasengleich mit.
     *
     * @param name   Zustand
     * @param paramX Parametername der ersten Achse
     * @param paramY Parametername der zweiten Achse
     * @param points Stützpunkte, mindestens einer
     */
    public void addBlendState(String name, String paramX, String paramY, List<BlendPoint> points) {
        if (points.isEmpty()) {
            throw new IllegalArgumentException("mindestens ein Stützpunkt erwartet");
        }
        states.put(name, new State(paramX, paramY, List.copyOf(points)));
        if (current == null) {
            current = name;
        }
    }

    /**
     * Übergang per Trigger.
     *
     * @param from         Ausgangszustand
     * @param to           Zielzustand
     * @param trigger      Ereignisname
     * @param crossfadeSec Überblendzeit in Sekunden
     */
    public void addTransition(String from, String to, String trigger, double crossfadeSec) {
        require(from);
        require(to);
        triggered.put(from + "\u0000" + trigger, new Transition(to, nanos(crossfadeSec)));
    }

    /**
     * Übergang beim Ende eines nicht wiederholenden Clips.
     *
     * @param from         Ausgangszustand
     * @param to           Zielzustand
     * @param crossfadeSec Überblendzeit in Sekunden
     */
    public void addFinishTransition(String from, String to, double crossfadeSec) {
        require(from);
        require(to);
        onFinish.put(from, new Transition(to, nanos(crossfadeSec)));
    }

    /**
     * Registriert einen Bild-Callback.
     *
     * @param state    Zustand
     * @param frame    Bildindex
     * @param callback Aktion
     */
    public void onFrame(String state, int frame, Runnable callback) {
        require(state);
        callbacks.computeIfAbsent(state + "\u0000" + frame, k -> new ArrayList<>()).add(callback);
    }

    /**
     * Setzt einen Blend-Parameter.
     *
     * @param name  Parameter
     * @param value Wert
     */
    public void setParameter(String name, double value) {
        parameters.put(name, value);
    }

    /**
     * Merkt einen Trigger für das nächste {@link #update(double)} vor.
     *
     * @param name Ereignisname
     */
    public void trigger(String name) {
        pending.add(name);
    }

    /**
     * Aktueller Zustand.
     *
     * @return Name
     */
    public String state() {
        return current;
    }

    /**
     * Schreibt die Zeit fort und feuert fällige Callbacks.
     *
     * @param dtSeconds Zeitschritt, nicht negativ
     */
    public void update(double dtSeconds) {
        if (current == null) {
            throw new IllegalStateException("kein Zustand definiert");
        }
        if (!(dtSeconds >= 0.0)) {
            throw new IllegalArgumentException("dt darf nicht negativ sein");
        }
        for (String name : List.copyOf(pending)) {
            Transition t = triggered.get(current + "\u0000" + name);
            if (t != null) {
                enter(t);
                break;
            }
        }
        pending.clear();
        long remaining = nanos(dtSeconds);
        while (true) {
            Clip clip = states.get(current).points().get(0).clip();
            long frameNanos = nanos(clip.frameSeconds());
            long end = clip.frameCount() * frameNanos;
            Transition finish = clip.loop() ? null : onFinish.get(current);
            long step = finish == null ? remaining : Math.min(remaining, Math.max(0L, end - time));
            time += step;
            fadeElapsed += step;
            previousTime += step;
            remaining -= step;
            long reached = time / frameNanos;
            if (!clip.loop()) {
                reached = Math.min(reached, clip.frameCount() - 1L);
            }
            String owner = current;
            while (nextFrame <= reached) {
                long frame = nextFrame++ % clip.frameCount();
                callbacks.getOrDefault(owner + "\u0000" + frame, List.of()).forEach(Runnable::run);
            }
            if (finish == null || time < end) {
                return;
            }
            enter(finish);
        }
    }

    /**
     * Schichten der aktuellen Pose (ausblendender Zustand zuerst); die Gewichte ergeben zusammen 1.
     *
     * @return Schichten
     */
    public List<Layer> layers() {
        double in = previous == null || fade == 0 ? 1.0 : Math.min(1.0, (double) fadeElapsed / fade);
        List<Layer> out = new ArrayList<>();
        if (in < 1.0) {
            addLayers(out, previous, previousTime, 1.0 - in);
        }
        addLayers(out, current, time, in);
        return out;
    }

    private void addLayers(List<Layer> out, String name, long at, double scale) {
        State s = states.get(name);
        double px = parameters.getOrDefault(s.paramX(), 0.0);
        double py = parameters.getOrDefault(s.paramY(), 0.0);
        double[] w = new double[s.points().size()];
        double sum = 0.0;
        int exact = -1;
        for (int i = 0; i < w.length; i++) {
            BlendPoint p = s.points().get(i);
            double d2 = (p.x() - px) * (p.x() - px) + (p.y() - py) * (p.y() - py);
            if (d2 < 1e-12) {
                exact = i;
                break;
            }
            w[i] = 1.0 / d2;
            sum += w[i];
        }
        Clip lead = s.points().get(0).clip();
        double phase = (double) at / (lead.frameCount() * nanos(lead.frameSeconds()));
        phase = lead.loop() ? phase - Math.floor(phase) : Math.min(phase, 1.0);
        for (int i = 0; i < w.length; i++) {
            double weight = exact >= 0 ? (i == exact ? 1.0 : 0.0) : w[i] / sum;
            if (weight > 0.0) {
                Clip c = s.points().get(i).clip();
                int frame = Math.min(c.frameCount() - 1, (int) (phase * c.frameCount() + 1e-9));
                out.add(new Layer(name, c.name(), frame, weight * scale));
            }
        }
    }

    private void enter(Transition t) {
        previous = current;
        previousTime = time;
        current = t.to();
        fade = t.fadeNanos();
        fadeElapsed = 0;
        time = 0;
        nextFrame = 0;
    }

    private void require(String state) {
        if (!states.containsKey(state)) {
            throw new IllegalArgumentException("unbekannter Zustand: " + state);
        }
    }

    private static long nanos(double seconds) {
        return Math.round(seconds * 1e9);
    }
}
