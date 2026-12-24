package de.swfdtf.ui;

import de.swfdtf.math.Easing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Keyframe-Timeline ({@code #1868}) mit {@code cubic-bezier()}-Easing und Loop-Modus. In {@code .vjava} als
 * Block im Screen (ohne Parser-Erweiterung): {@code keyframes "pulse" duration=2.0 loop="pingpong":} mit
 * Unterblöcken {@code 0%:} / {@code 100%:} und Zeilen wie {@code opacity 0.5}. Die Zeit wird in ganzen
 * Nanosekunden gezählt, damit jede Frame-Zerlegung dasselbe Ergebnis liefert.
 */
public final class AnimationTrack {

    /** Animierbare Eigenschaft. */
    public enum Property {
        /** Deckkraft. */
        OPACITY,
        /** Skalierung. */
        SCALE,
        /** Verschiebung in x. */
        TRANSLATE_X,
        /** Verschiebung in y. */
        TRANSLATE_Y,
        /** Drehung in Grad. */
        ROTATE,
        /** Farbe als {@code 0xRRGGBB}. */
        COLOR
    }

    /** Wiederholungsart. */
    public enum LoopMode {
        /** Einmal; am Ende stehen bleiben. */
        NONE,
        /** Von vorn. */
        LOOP,
        /** Vor und zurück. */
        PINGPONG
    }

    /** Zeitquelle. */
    public enum Clock {
        /** Spielzeit ({@code dt} des Screens, pausiert mit dem Spiel). */
        GAME,
        /** Realzeit. */
        REAL
    }

    /**
     * Stützstelle.
     *
     * @param offset   Lage in {@code [0, 1]}
     * @param property Eigenschaft
     * @param value    Wert
     */
    public record Keyframe(double offset, Property property, double value) {
    }

    private final Map<Property, List<Keyframe>> keys = new EnumMap<>(Property.class);
    private final long durationNanos;
    private final LoopMode loop;
    private final float[] bezier;

    /**
     * Erzeugt eine Timeline.
     *
     * @param durationSeconds Dauer eines Durchlaufs ({@code > 0})
     * @param loop            Wiederholung
     * @param easing          {@code linear}, {@code ease} oder {@code cubic-bezier(x1,y1,x2,y2)}
     */
    public AnimationTrack(double durationSeconds, LoopMode loop, String easing) {
        if (!(durationSeconds > 0.0)) {
            throw new IllegalArgumentException("Dauer muss positiv sein: " + durationSeconds);
        }
        this.durationNanos = Math.round(durationSeconds * 1.0e9);
        this.loop = loop;
        this.bezier = parseEasing(easing);
    }

    private static float[] parseEasing(String easing) {
        String e = easing == null ? "linear" : easing.trim().toLowerCase(Locale.ROOT);
        if ("linear".equals(e)) {
            return null;
        }
        if ("ease".equals(e)) {
            return new float[] {0.25f, 0.1f, 0.25f, 1.0f};
        }
        if (!e.startsWith("cubic-bezier(") || !e.endsWith(")")) {
            throw new IllegalArgumentException("Unbekanntes Easing: " + easing);
        }
        String[] parts = e.substring("cubic-bezier(".length(), e.length() - 1).split(",");
        if (parts.length != 4) {
            throw new IllegalArgumentException("cubic-bezier braucht vier Werte: " + easing);
        }
        float[] out = new float[4];
        for (int i = 0; i < 4; i++) {
            out[i] = Float.parseFloat(parts[i].trim());
        }
        return out;
    }

    /**
     * Fügt eine Stützstelle hinzu.
     *
     * @param offset   Lage in {@code [0, 1]}
     * @param property Eigenschaft
     * @param value    Wert
     * @return diese Timeline
     */
    public AnimationTrack key(double offset, Property property, double value) {
        if (!(offset >= 0.0 && offset <= 1.0)) {
            throw new IllegalArgumentException("Offset außerhalb von 0..1: " + offset);
        }
        List<Keyframe> list = keys.computeIfAbsent(property, p -> new ArrayList<>());
        list.add(new Keyframe(offset, property, value));
        list.sort(Comparator.comparingDouble(Keyframe::offset));
        return this;
    }

    /**
     * Fügt eine Stützstelle aus Text hinzu: {@code opacity}, {@code scale}, {@code translate "x y"},
     * {@code rotate}, {@code color "#rrggbb"}.
     *
     * @param offset Lage
     * @param name   Eigenschaft
     * @param value  Wert
     * @return diese Timeline
     */
    public AnimationTrack key(double offset, String name, String value) {
        String v = value.trim();
        switch (name.toLowerCase(Locale.ROOT)) {
            case "translate" -> {
                String[] xy = v.split("[\\s,]+");
                key(offset, Property.TRANSLATE_X, Double.parseDouble(xy[0]));
                key(offset, Property.TRANSLATE_Y, Double.parseDouble(xy.length > 1 ? xy[1] : "0"));
            }
            case "color" -> key(offset, Property.COLOR, Integer.parseInt(v.replace("#", ""), 16));
            default -> key(offset, Property.valueOf(name.toUpperCase(Locale.ROOT)), Double.parseDouble(v));
        }
        return this;
    }

    /**
     * Wert einer Eigenschaft.
     *
     * @param property Eigenschaft
     * @param progress Fortschritt eines Durchlaufs in {@code [0, 1]}
     * @param fallback Wert ohne Stützstellen
     * @return interpolierter Wert
     */
    public double sample(Property property, double progress, double fallback) {
        List<Keyframe> list = keys.get(property);
        if (list == null) {
            return fallback;
        }
        Keyframe previous = list.get(0);
        if (progress <= previous.offset()) {
            return previous.value();
        }
        for (Keyframe next : list) {
            if (progress <= next.offset() && next.offset() > previous.offset()) {
                float t = (float) ((progress - previous.offset()) / (next.offset() - previous.offset()));
                if (bezier != null) {
                    t = Easing.cubicBezier(t, bezier[0], bezier[1], bezier[2], bezier[3]);
                }
                return property == Property.COLOR ? mix((int) previous.value(), (int) next.value(), t)
                        : previous.value() + (next.value() - previous.value()) * t;
            }
            previous = next;
        }
        return previous.value();
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int ca = (a >> shift) & 255;
            int cb = (b >> shift) & 255;
            out |= Math.clamp(Math.round(ca + (cb - ca) * t), 0, 255) << shift;
        }
        return out;
    }

    /** Abspieler mit Pause, Richtung und Tempo. */
    public static final class Player {
        private final AnimationTrack track;
        private final Clock clock;
        private final LongSupplier realNanos;
        private long lastReal;
        private long position;
        private double speed = 1.0;
        private boolean reversed;
        private boolean paused;

        /**
         * Erzeugt einen Abspieler gegen die Spielzeit oder {@link System#nanoTime()}.
         *
         * @param track Timeline
         * @param clock Zeitquelle
         */
        public Player(AnimationTrack track, Clock clock) {
            this(track, clock, System::nanoTime);
        }

        /**
         * Erzeugt einen Abspieler mit eigener Realzeitquelle.
         *
         * @param track     Timeline
         * @param clock     Zeitquelle
         * @param realNanos Realzeit in Nanosekunden
         */
        public Player(AnimationTrack track, Clock clock, LongSupplier realNanos) {
            this.track = track;
            this.clock = clock;
            this.realNanos = realNanos;
            this.lastReal = realNanos.getAsLong();
        }

        /**
         * Schreibt die Zeit fort. Bei {@link Clock#REAL} zählt nur die Realzeitquelle, {@code gameDt} wird ignoriert.
         *
         * @param gameDt Spielzeit in Sekunden
         */
        public void advance(double gameDt) {
            long delta;
            if (clock == Clock.GAME) {
                delta = Math.round(gameDt * 1.0e9);
            } else {
                long now = realNanos.getAsLong();
                delta = now - lastReal;
                lastReal = now;
            }
            if (paused) {
                return;
            }
            long step = Math.round(delta * speed);
            position += reversed ? -step : step;
            long length = track.durationNanos;
            position = switch (track.loop) {
                case NONE -> Math.clamp(position, 0L, length);
                case LOOP -> Math.floorMod(position, length);
                case PINGPONG -> Math.floorMod(position, 2 * length);
            };
        }

        /**
         * Pausiert oder setzt fort.
         *
         * @param pause {@code true} = anhalten
         */
        public void setPaused(boolean pause) {
            this.paused = pause;
        }

        /**
         * Legt die Laufrichtung fest.
         *
         * @param reverse {@code true} = rückwärts
         */
        public void setReversed(boolean reverse) {
            this.reversed = reverse;
        }

        /**
         * Setzt den Geschwindigkeits-Multiplikator.
         *
         * @param multiplier {@code >= 0}
         */
        public void setSpeed(double multiplier) {
            if (!(multiplier >= 0.0)) {
                throw new IllegalArgumentException("Tempo muss >= 0 sein (rückwärts über setReversed)");
            }
            this.speed = multiplier;
        }

        /**
         * Springt an eine Stelle.
         *
         * @param progress Fortschritt in {@code [0, 1]}
         */
        public void seek(double progress) {
            position = Math.round(Math.clamp(progress, 0.0, 1.0) * track.durationNanos);
        }

        /**
         * Fortschritt im Durchlauf (bei PINGPONG auf dem Rückweg wieder fallend).
         *
         * @return {@code [0, 1]}
         */
        public double progress() {
            long length = track.durationNanos;
            long p = position > length ? 2 * length - position : position;
            return (double) p / length;
        }

        /**
         * Aktueller Wert.
         *
         * @param property Eigenschaft
         * @param fallback Wert ohne Stützstellen
         * @return Wert
         */
        public double value(Property property, double fallback) {
            return track.sample(property, progress(), fallback);
        }
    }
}
