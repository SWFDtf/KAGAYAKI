package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Zeitgesteuerte Ereignisspur (Notifies) eines zyklischen Clips ({@code #4841}), etwa für Fußschritt-Sounds,
 * VFX-Spawns oder Skript-Callbacks.
 *
 * <p>Ein Ereignis gehört zu einer Position {@code t} im Intervall {@code [0, dauer)}. Das Zeitfenster
 * {@code (von, bis]} liefert jede Position genau einmal pro Umlauf: Die Startzeit selbst zählt nicht, eine Position bei
 * {@code t = 0}
 * feuert also bei jedem Umlauf-Übertritt genau einmal. Große Zeitschritte, die mehrere Umläufe überspringen, liefern
 * alle dazwischen liegenden Ereignisse in Zeitreihenfolge.</p>
 */
public final class AnimNotifyTrack {

    private final float duration;
    private final List<Notify> notifies;

    /**
     * Ein Notify an einer Clip-Zeit.
     *
     * @param id   Ereignisname (z. B. {@code footstep_left})
     * @param time Zeit in Sekunden im Intervall {@code [0, dauer)}
     */
    public record Notify(String id, float time) {

        /**
         * Validiert die Parameter.
         *
         * @param id   Ereignisname
         * @param time Zeit in Sekunden
         * @throws IllegalArgumentException bei leerem Namen oder nicht endlicher Zeit
         */
        public Notify {
            Objects.requireNonNull(id, "id");
            if (id.isBlank()) {
                throw new IllegalArgumentException("Notify-Name leer");
            }
            if (!Float.isFinite(time)) {
                throw new IllegalArgumentException("Notify-Zeit nicht endlich: " + time);
            }
        }
    }

    /**
     * Ein tatsächlich ausgelöstes Ereignis.
     *
     * @param id   Ereignisname
     * @param time absolute Zeit in Sekunden, gezählt über alle Umläufe ab Clip-Start
     */
    public record Event(String id, double time) {
    }

    /**
     * Erzeugt die Spur. Ereignisse werden nach Zeit sortiert übernommen.
     *
     * @param duration Dauer eines Umlaufs in Sekunden (größer als null)
     * @param notifies Ereignisse (dürfen nicht außerhalb von {@code [0, dauer)} liegen)
     * @throws IllegalArgumentException bei ungültiger Dauer oder Ereigniszeit
     */
    public AnimNotifyTrack(float duration, List<Notify> notifies) {
        if (!(duration > 0f) || !Float.isFinite(duration)) {
            throw new IllegalArgumentException("Dauer muss endlich und positiv sein: " + duration);
        }
        this.duration = duration;
        List<Notify> sorted = new ArrayList<>(Objects.requireNonNull(notifies, "notifies"));
        for (Notify n : sorted) {
            if (n.time() < 0f || n.time() >= duration) {
                throw new IllegalArgumentException("Notify außerhalb des Clips: " + n.id() + "@" + n.time());
            }
        }
        sorted.sort(Comparator.comparingDouble(Notify::time).thenComparing(Notify::id));
        this.notifies = List.copyOf(sorted);
    }

    /**
     * Liefert die Dauer eines Umlaufs.
     *
     * @return Dauer in Sekunden
     */
    public float duration() {
        return duration;
    }

    /**
     * Liefert die Ereignisse in Zeitreihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<Notify> notifies() {
        return notifies;
    }

    /**
     * Liefert alle Ereignisse im Fenster {@code (from, to]}, über Umläufe hinweg gezählt.
     *
     * @param from Startzeit in Sekunden (absolut, ab Clip-Start), darf nicht größer als {@code to} sein
     * @param to   Endzeit in Sekunden (absolut)
     * @return Ereignisse in Zeitreihenfolge
     * @throws IllegalArgumentException bei {@code from > to} oder nicht endlichen Werten
     */
    public List<Event> firedBetween(double from, double to) {
        if (!Double.isFinite(from) || !Double.isFinite(to) || from > to) {
            throw new IllegalArgumentException("Ungültiges Zeitfenster: " + from + " .. " + to);
        }
        List<Event> out = new ArrayList<>();
        double d = duration;
        for (Notify n : notifies) {
            long k0 = (long) Math.floor((from - n.time()) / d) + 1;
            long k1 = (long) Math.floor((to - n.time()) / d);
            for (long k = k0; k <= k1; k++) {
                double t = k * d + n.time();
                if (t > from && t <= to) {
                    out.add(new Event(n.id(), t));
                }
            }
        }
        out.sort(Comparator.comparingDouble(Event::time).thenComparing(Event::id));
        return out;
    }
}
