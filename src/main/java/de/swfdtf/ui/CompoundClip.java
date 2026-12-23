package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Wiederverwendbarer {@code sequence}-Clip mit mehreren Spuren, verschachtelten Unterclips und Zeit-Kurve
 * ({@code #1336}).
 *
 * <p>Gespeichert werden die Quellzeiten; die wirksamen Zeiten werden bei {@link #flatten} daraus berechnet, also
 * driftfrei. Kürzen auf 50 % halbiert damit alle inneren Zeitpunkte, auch die der Unterclips. Die Zeit-Kurve
 * bildet den Quellfortschritt {@code [0,1]} stückweise linear auf den Wiedergabefortschritt {@code [0,1]} ab;
 * eine flache Steigung beschleunigt, eine steile verlangsamt, eine fallende Kurve spielt rückwärts.</p>
 */
public final class CompoundClip {

    private record Key(SceneTimeline.TrackKind kind, String target, String property, double time, float value) {
    }

    private record Child(CompoundClip clip, double offset) {
    }

    /**
     * Stützpunkt der Zeit-Kurve.
     *
     * @param source   Quellfortschritt
     * @param playback Wiedergabefortschritt
     */
    public record CurvePoint(double source, double playback) {
    }

    private final String name;
    private final double sourceDuration;
    private final List<Key> keys = new ArrayList<>();
    private final List<Child> children = new ArrayList<>();
    private List<CurvePoint> curve = List.of(new CurvePoint(0, 0), new CurvePoint(1, 1));
    private double duration;

    /**
     * Erzeugt einen leeren Clip.
     *
     * @param name           Name
     * @param sourceDuration Quelldauer in Sekunden ({@code > 0})
     */
    public CompoundClip(String name, double sourceDuration) {
        this.name = Objects.requireNonNull(name, "name");
        if (!(sourceDuration > 0)) {
            throw new IllegalArgumentException("Dauer muss > 0 sein");
        }
        this.sourceDuration = sourceDuration;
        this.duration = sourceDuration;
    }

    /**
     * Kapselt eine bestehende Zeitleiste.
     *
     * @param name     Name
     * @param timeline Spuren
     * @param duration Dauer in Sekunden
     * @return Clip
     */
    public static CompoundClip of(String name, SceneTimeline timeline, double duration) {
        CompoundClip clip = new CompoundClip(name, duration);
        for (SceneTimeline.Track track : timeline.tracks()) {
            track.keys().forEach(k -> clip.keys.add(
                    new Key(track.kind(), track.target(), track.property(), k.time(), k.value())));
        }
        return clip;
    }

    /**
     * Liefert den Namen.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Liefert die aktuelle Dauer.
     *
     * @return Sekunden
     */
    public double duration() {
        return duration;
    }

    /**
     * Setzt die Dauer (Kürzen oder Strecken).
     *
     * @param seconds Sekunden ({@code > 0})
     */
    public void setDuration(double seconds) {
        if (!(seconds > 0)) {
            throw new IllegalArgumentException("Dauer muss > 0 sein");
        }
        duration = seconds;
    }

    /**
     * Verschachtelt einen Unterclip.
     *
     * @param clip   Unterclip
     * @param offset Start in Quellsekunden dieses Clips
     */
    public void nest(CompoundClip clip, double offset) {
        if (clip == this || clip.contains(this)) {
            throw new IllegalArgumentException("Zyklische Verschachtelung");
        }
        children.add(new Child(clip, offset));
    }

    private boolean contains(CompoundClip other) {
        return children.stream().anyMatch(c -> c.clip() == other || c.clip().contains(other));
    }

    /**
     * Setzt die Zeit-Kurve.
     *
     * @param points Stützpunkte mit streng steigendem Quellfortschritt von 0 bis 1
     */
    public void setCurve(List<CurvePoint> points) {
        if (points.size() < 2 || points.getFirst().source() != 0 || points.getLast().source() != 1) {
            throw new IllegalArgumentException("Kurve muss von 0 bis 1 reichen");
        }
        for (int i = 1; i < points.size(); i++) {
            if (points.get(i).source() <= points.get(i - 1).source()) {
                throw new IllegalArgumentException("Quellfortschritt muss steigen");
            }
        }
        curve = List.copyOf(points);
    }

    /**
     * Entfaltet den Clip in eine neue Zeitleiste.
     *
     * @param start Startzeit auf der Zielzeitleiste
     * @return Zeitleiste mit allen wirksamen Keyframes
     */
    public SceneTimeline flatten(double start) {
        SceneTimeline out = new SceneTimeline();
        for (Key key : resolved()) {
            SceneTimeline.Track track = out.tracks().stream()
                    .filter(t -> t.kind() == key.kind() && t.target().equals(key.target())
                            && Objects.equals(t.property(), key.property()))
                    .findFirst()
                    .orElseGet(() -> out.addTrack(key.kind(), key.target(), key.property()));
            track.add(start + key.time(), key.value());
        }
        return out;
    }

    private List<Key> resolved() {
        List<Key> all = new ArrayList<>(keys);
        for (Child child : children) {
            for (Key k : child.clip().resolved()) {
                all.add(new Key(k.kind(), k.target(), k.property(), child.offset() + k.time(), k.value()));
            }
        }
        return all.stream().map(k -> new Key(k.kind(), k.target(), k.property(),
                remap(k.time() / sourceDuration) * duration, k.value())).toList();
    }

    private double remap(double progress) {
        if (progress > 1) {
            return curve.getLast().playback() + progress - 1;
        }
        for (int i = 1; i < curve.size(); i++) {
            CurvePoint a = curve.get(i - 1);
            CurvePoint b = curve.get(i);
            if (progress <= b.source()) {
                double f = (progress - a.source()) / (b.source() - a.source());
                return a.playback() + f * (b.playback() - a.playback());
            }
        }
        return curve.getLast().playback();
    }
}
