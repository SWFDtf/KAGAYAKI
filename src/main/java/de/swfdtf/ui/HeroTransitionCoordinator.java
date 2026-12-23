package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Shared-Element-Übergang zwischen Screens ({@code #1865}). Widgets werden mit einer {@code heroId} registriert.
 * {@link #begin(UiNode, UiNode)} paart gleiche IDs zweier bereits gelayouteter Bäume. Während des Flugs sind
 * Quelle und Ziel unsichtbar und dieser Knoten zeichnet genau eine deckende Kopie, die Position, Größe und
 * Eckenradius interpoliert. Am Ende wird im selben Update das Ziel wieder sichtbar und der Flug entfernt, sodass
 * weder eine Lücke noch eine Doppelung entsteht. Der Knoten gehört in ein Overlay über beiden Screens.
 */
public final class HeroTransitionCoordinator extends UiNode {

    /** Zeichnet das Hero-Element in ein beliebiges Rechteck. */
    @FunctionalInterface
    public interface HeroPainter {
        /**
         * Zeichnet das Element.
         *
         * @param pipeline       2D-Pipeline
         * @param textureManager Texturen (darf {@code null} sein)
         * @param area           aktuelles Rechteck
         * @param cornerRadius   aktueller Eckenradius
         */
        void paint(RenderPipeline2D pipeline, TextureManager textureManager, Rect2f area, float cornerRadius);
    }

    private record Hero(String id, HeroPainter painter, float radius) {
    }

    private static final class Flight {
        private Hero hero;
        private UiNode source;
        private UiNode target;
        private Rect2f from;
        private float fromRadius;
        private float sourceAlpha;
        private float targetAlpha;
        private final UiMotion.Value progress = new UiMotion.Value(0.0, 1.0, 0.35);
    }

    private final Map<UiNode, Hero> heroes = new IdentityHashMap<>();
    private final Map<String, Flight> flights = new LinkedHashMap<>();
    private boolean reduceMotion;

    /** Erzeugt das Widget ohne Inhalt. */
    public HeroTransitionCoordinator() {
    }

    /**
     * Registriert ein Widget als Hero-Element.
     *
     * @param node         Widget
     * @param heroId       gemeinsame Kennung
     * @param cornerRadius Eckenradius in diesem Screen
     * @param painter      Zeichner
     */
    public void register(UiNode node, String heroId, float cornerRadius, HeroPainter painter) {
        heroes.put(Objects.requireNonNull(node, "node"), new Hero(Objects.requireNonNull(heroId, "heroId"),
                Objects.requireNonNull(painter, "painter"), cornerRadius));
    }

    /**
     * Schaltet „Bewegung reduzieren“: kein Flug, das Ziel erscheint sofort.
     *
     * @param reduce {@code true} für keine Bewegung
     */
    public void setReduceMotion(boolean reduce) {
        this.reduceMotion = reduce;
    }

    /**
     * Startet die Übergänge für alle gemeinsamen IDs. Läuft eine ID bereits, startet sie vom angezeigten Wert.
     *
     * @param fromRoot Quellbaum
     * @param toRoot   Zielbaum
     * @return Anzahl gestarteter Flüge
     */
    public int begin(UiNode fromRoot, UiNode toRoot) {
        Map<String, UiNode> sources = new LinkedHashMap<>();
        collect(fromRoot, sources);
        Map<String, UiNode> targets = new LinkedHashMap<>();
        collect(toRoot, targets);
        int started = 0;
        for (Map.Entry<String, UiNode> entry : targets.entrySet()) {
            UiNode source = sources.get(entry.getKey());
            UiNode target = entry.getValue();
            if (source == null || source == target || reduceMotion) {
                continue;
            }
            Flight previous = flights.remove(entry.getKey());
            Flight flight = new Flight();
            flight.hero = heroes.get(target);
            flight.source = source;
            flight.target = target;
            flight.from = previous == null ? source.getBounds() : area(previous);
            flight.fromRadius = previous == null ? heroes.get(source).radius() : radius(previous);
            if (previous != null) {
                restore(previous);
            }
            flight.sourceAlpha = source.getAlpha();
            flight.targetAlpha = target.getAlpha();
            flight.progress.target(1.0);
            source.setAlpha(0.0f);
            target.setAlpha(0.0f);
            flights.put(entry.getKey(), flight);
            started++;
        }
        return started;
    }

    private void collect(UiNode node, Map<String, UiNode> out) {
        Hero hero = heroes.get(node);
        if (hero != null) {
            out.put(hero.id(), node);
        }
        for (UiNode child : node.getChildren()) {
            collect(child, out);
        }
    }

    /**
     * Aktuelles Rechteck eines Flugs.
     *
     * @param heroId Kennung
     * @return Rechteck oder {@code null}, wenn kein Flug läuft
     */
    public Rect2f flightBounds(String heroId) {
        Flight flight = flights.get(heroId);
        return flight == null ? null : area(flight);
    }

    /**
     * Läuft mindestens ein Flug?
     *
     * @return {@code true} während des Übergangs
     */
    public boolean isRunning() {
        return !flights.isEmpty();
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static Rect2f area(Flight f) {
        float t = (float) f.progress.get();
        Rect2f to = f.target.getBounds();
        return new Rect2f(lerp(f.from.x(), to.x(), t), lerp(f.from.y(), to.y(), t),
                lerp(f.from.width(), to.width(), t), lerp(f.from.height(), to.height(), t));
    }

    private float radius(Flight f) {
        return lerp(f.fromRadius, f.hero.radius(), (float) f.progress.get());
    }

    private static void restore(Flight f) {
        f.source.setAlpha(f.sourceAlpha);
        f.target.setAlpha(f.targetAlpha);
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        for (String id : new ArrayList<>(flights.keySet())) {
            Flight flight = flights.get(id);
            flight.progress.advance(dt);
            if (flight.progress.settled(0.0005)) {
                restore(flight);
                flights.remove(id);
            }
        }
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        for (Flight flight : List.copyOf(flights.values())) {
            flight.hero.painter().paint(pipeline, textureManager, area(flight), radius(flight));
        }
    }
}
