package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Entzerrt schwebende Weltmarker und hält Sperrzonen (Dialogbox, Kompass) frei ({@code #1923}). Ziele werden
 * deterministisch nach Marker-Kennung auf den nächsten freien Platz gelegt; die angezeigte Position folgt mit
 * kritisch gedämpfter Feder und ist nach 0,2 s überlappungsfrei.
 */
public final class HudMarkerOcclusionSolver {

    private static final double RESPONSE = 0.12;
    private static final float GAP = 4.0f;
    private static final float STEP = 8.0f;
    private static final int RINGS = 200;

    /**
     * Weltmarker in Bildschirmkoordinaten.
     *
     * @param id     Kennung
     * @param x      Ankerpunkt X (Mitte)
     * @param y      Ankerpunkt Y (Mitte)
     * @param width  Breite
     * @param height Höhe
     */
    public record Marker(String id, float x, float y, float width, float height) {
    }

    private static final class State {
        private UiSpring x;
        private UiSpring y;
        private float offsetX;
        private float offsetY;
    }

    private final Rect2f screen;
    private final List<Rect2f> exclusions = new ArrayList<>();
    private final Map<String, State> states = new HashMap<>();
    private boolean reducedMotion;

    /**
     * Erzeugt den Solver.
     *
     * @param screen nutzbare Bildschirmfläche
     */
    public HudMarkerOcclusionSolver(Rect2f screen) {
        this.screen = screen;
    }

    /**
     * Setzt die Sperrzonen.
     *
     * @param zones Rechtecke, die frei bleiben
     */
    public void setExclusions(List<Rect2f> zones) {
        exclusions.clear();
        exclusions.addAll(zones);
    }

    /**
     * Reduzierte Bewegung: Marker springen direkt an ihr Ziel.
     *
     * @param reduced an oder aus
     */
    public void setReducedMotion(boolean reduced) {
        this.reducedMotion = reduced;
    }

    /**
     * Rechnet Ziele neu und führt die Dämpfung fort.
     *
     * @param markers Marker dieses Frames
     * @param dt      Sekunden seit dem letzten Aufruf
     * @return Mittelpunkte je Kennung
     */
    public Map<String, Vec2f> update(List<Marker> markers, double dt) {
        List<Marker> ordered = new ArrayList<>(markers);
        ordered.sort(Comparator.comparing(Marker::id));
        states.keySet().retainAll(ordered.stream().map(Marker::id).toList());
        List<Rect2f> placed = new ArrayList<>(exclusions);
        Map<String, Vec2f> out = new LinkedHashMap<>();
        for (Marker m : ordered) {
            State s = states.get(m.id());
            Vec2f target = place(m, s, placed);
            placed.add(box(m, target.x(), target.y()));
            if (s == null) {
                s = new State();
                s.x = new UiSpring(1.0, RESPONSE, m.x());
                s.y = new UiSpring(1.0, RESPONSE, m.y());
                states.put(m.id(), s);
            }
            s.offsetX = target.x() - m.x();
            s.offsetY = target.y() - m.y();
            if (reducedMotion) {
                s.x.snap(target.x());
                s.y.snap(target.y());
            } else {
                s.x.retarget(target.x());
                s.y.retarget(target.y());
                s.x.advance(dt);
                s.y.advance(dt);
            }
            out.put(m.id(), new Vec2f((float) s.x.value(), (float) s.y.value()));
        }
        return out;
    }

    private static Rect2f box(Marker m, float cx, float cy) {
        return new Rect2f(cx - m.width() / 2.0f - GAP / 2.0f, cy - m.height() / 2.0f - GAP / 2.0f,
                m.width() + GAP, m.height() + GAP);
    }

    private boolean free(Marker m, float cx, float cy, List<Rect2f> placed) {
        Rect2f b = box(m, cx, cy);
        if (cx - m.width() / 2.0f < screen.x() || cy - m.height() / 2.0f < screen.y()
                || cx + m.width() / 2.0f > screen.x() + screen.width()
                || cy + m.height() / 2.0f > screen.y() + screen.height()) {
            return false;
        }
        for (Rect2f o : placed) {
            if (b.x() < o.x() + o.width() && o.x() < b.x() + b.width()
                    && b.y() < o.y() + o.height() && o.y() < b.y() + b.height()) {
                return false;
            }
        }
        return true;
    }

    private Vec2f place(Marker m, State previous, List<Rect2f> placed) {
        if (free(m, m.x(), m.y(), placed)) {
            return new Vec2f(m.x(), m.y());
        }
        if (previous != null && free(m, m.x() + previous.offsetX, m.y() + previous.offsetY, placed)) {
            return new Vec2f(m.x() + previous.offsetX, m.y() + previous.offsetY);
        }
        for (int ring = 1; ring <= RINGS; ring++) {
            float radius = ring * STEP;
            int samples = 8 + ring * 4;
            for (int i = 0; i < samples; i++) {
                // Start oben, abwechselnd links und rechts
                double a = -Math.PI / 2.0 + ((i + 1) / 2) * (2.0 * Math.PI / samples) * (i % 2 == 0 ? -1 : 1);
                float x = m.x() + (float) Math.cos(a) * radius;
                float y = m.y() + (float) Math.sin(a) * radius;
                if (free(m, x, y, placed)) {
                    return new Vec2f(x, y);
                }
            }
        }
        return new Vec2f(m.x(), m.y());
    }
}
