package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * FLIP-Animator (First-Last-Invert-Play) für einen Container ({@code #1866}). {@link #reflow(Runnable)} merkt
 * sich die angezeigten Rechtecke der Kinder, führt die Änderung aus, layoutet neu und lässt jedes verbliebene
 * Kind per Feder von seiner alten auf seine neue Position gleiten. Der Versatz gilt nur beim Rendern; Layout und
 * Trefferprüfung bleiben auf dem Ziel. Eine erneute Änderung mitten im Lauf startet vom angezeigten Wert mit der
 * aktuellen Geschwindigkeit. Entfernte Kinder müssen aus dem Container entfernt werden.
 */
public final class FlipLayoutAnimator extends UiNode {

    private static final double DAMPING = 1.0;
    private static final double RESPONSE_SECONDS = 0.4;

    private static final class Track {
        private final UiMotion.Value[] values = new UiMotion.Value[4];

        Track(Rect2f start) {
            float[] v = {start.x(), start.y(), start.width(), start.height()};
            for (int i = 0; i < 4; i++) {
                values[i] = new UiMotion.Value(v[i], DAMPING, RESPONSE_SECONDS);
            }
        }

        void target(Rect2f r) {
            values[0].target(r.x());
            values[1].target(r.y());
            values[2].target(r.width());
            values[3].target(r.height());
        }

        Rect2f current() {
            return new Rect2f((float) values[0].get(), (float) values[1].get(), (float) values[2].get(),
                    (float) values[3].get());
        }

        boolean settled() {
            for (UiMotion.Value v : values) {
                if (!v.settled(0.25)) {
                    return false;
                }
            }
            return true;
        }
    }

    private final UiNode content;
    private final Map<UiNode, Track> tracks = new IdentityHashMap<>();
    private boolean reduceMotion;

    /**
     * Erzeugt den Animator um einen Layout-Container.
     *
     * @param content Container, dessen direkte Kinder animiert werden
     */
    public FlipLayoutAnimator(UiNode content) {
        this.content = Objects.requireNonNull(content, "content");
        addChild(content);
    }

    /**
     * Schaltet „Bewegung reduzieren“: Kinder springen direkt auf ihr Ziel.
     *
     * @param reduce {@code true} für keine Bewegung
     */
    public void setReduceMotion(boolean reduce) {
        this.reduceMotion = reduce;
        if (reduce) {
            tracks.clear();
        }
    }

    /**
     * Führt eine Änderung am Container aus und animiert den Reflow.
     *
     * @param mutation Filtern, Umsortieren usw.
     */
    public void reflow(Runnable mutation) {
        Map<UiNode, Rect2f> first = new IdentityHashMap<>();
        for (UiNode child : content.getChildren()) {
            if (child.isVisible()) {
                first.put(child, displayedBounds(child));
            }
        }
        mutation.run();
        content.layout(content.getBounds());
        if (reduceMotion) {
            tracks.clear();
            return;
        }
        tracks.keySet().removeIf(node -> !content.getChildren().contains(node) || !node.isVisible());
        for (UiNode child : content.getChildren()) {
            Rect2f start = first.get(child);
            if (start != null && child.isVisible()) {
                tracks.computeIfAbsent(child, key -> new Track(start)).target(child.getBounds());
            }
        }
    }

    /**
     * Angezeigtes Rechteck eines Kindes.
     *
     * @param child Kind des Containers
     * @return animiertes Rechteck, sonst das Layout-Rechteck
     */
    public Rect2f displayedBounds(UiNode child) {
        Track track = tracks.get(child);
        return track == null ? child.getBounds() : track.current();
    }

    /**
     * Läuft noch eine Bewegung?
     *
     * @return {@code true}, solange Kinder gleiten
     */
    public boolean isAnimating() {
        return !tracks.isEmpty();
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        for (Map.Entry<UiNode, Track> entry : new ArrayList<>(tracks.entrySet())) {
            Track track = entry.getValue();
            track.target(entry.getKey().getBounds());
            for (UiMotion.Value v : track.values) {
                v.advance(dt);
            }
            if (track.settled()) {
                tracks.remove(entry.getKey());
            }
        }
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                       double elapsedSeconds) {
        List<Map.Entry<UiNode, Rect2f>> restore = new ArrayList<>();
        for (Map.Entry<UiNode, Track> entry : tracks.entrySet()) {
            restore.add(Map.entry(entry.getKey(), entry.getKey().getBounds()));
            entry.getKey().layout(entry.getValue().current());
        }
        super.render(pipeline, fontManager, textureManager, elapsedSeconds);
        for (Map.Entry<UiNode, Rect2f> entry : restore) {
            entry.getKey().layout(entry.getValue());
        }
    }
}
