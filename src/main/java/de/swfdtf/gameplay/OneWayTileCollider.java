package de.swfdtf.gameplay;

import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Einweg-Plattformen und zerbrechliche Blöcke für {@code ACTION_PLATFORMER_2D} ({@code #3062}): lässt Körper
 * von unten durch Einweg-Plattformen springen, landet nur bei Abwärtsbewegung ({@code vy > 0}) und vorheriger
 * Fußposition oberhalb der Plattformkante (ohne Tunneling/Durchfallen) und unterstützt gezieltes Absteigen per
 * {@code Down + Jump}. Zerbrechliche Blöcke blockieren allseitig bis zum Zerbrechen. Nicht thread-sicher.
 */
public final class OneWayTileCollider {

    /** Standarddauer des {@code Down + Jump}-Durchfallfensters in 60-Hz-Frames. */
    public static final int DROP_THROUGH_FRAMES = 8;

    private static final double EPSILON = 1.0e-4;

    /**
     * Einweg-Plattform.
     *
     * @param id     eindeutige Kennung
     * @param bounds Rechteck der Plattform (Oberkante ist {@code bounds.y()})
     */
    public record OneWayPlatform(String id, Rect2f bounds) {
        /** Prüft die Eingaben. */
        public OneWayPlatform {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Plattform-ID darf nicht leer sein");
            }
            Objects.requireNonNull(bounds, "bounds");
            if (bounds.width() <= 0.0f || bounds.height() <= 0.0f) {
                throw new IllegalArgumentException("Ungültige Plattformgröße: " + bounds);
            }
        }
    }

    /**
     * Unveränderliche Sicht auf den Zustand eines zerbrechlichen Blocks.
     *
     * @param id            Block-Kennung
     * @param bounds        Kollisionsrechteck
     * @param durability    verbleibende Haltbarkeit ({@code 0} = zerbrochen)
     * @param maxDurability anfängliche Haltbarkeit
     * @param broken        {@code true}, wenn zerbrochen
     */
    public record BreakableBlockState(String id, Rect2f bounds, int durability, int maxDurability, boolean broken) {
    }

    /**
     * Ergebnis der vertikalen Kollisionsauflösung gegen Einweg-Plattformen und zerbrechliche Blöcke.
     *
     * @param y                aufgelöste obere Körperkante
     * @param vy               aufgelöste Vertikalgeschwindigkeit
     * @param landed           {@code true}, wenn auf einer Plattform oder einem Block gelandet
     * @param landedSurfaceId  Kennung der getroffenen Plattform/Fläche (oder leer)
     * @param brokenBlockId    Kennung eines bei diesem Schritt zerbrochenen Blocks (oder leer)
     */
    public record VerticalResolution(
            double y,
            double vy,
            boolean landed,
            String landedSurfaceId,
            String brokenBlockId
    ) {
    }

    private static final class BreakableEntry {
        private final String id;
        private final Rect2f bounds;
        private final int maxDurability;
        private int durability;

        private BreakableEntry(String id, Rect2f bounds, int maxDurability) {
            this.id = id;
            this.bounds = bounds;
            this.maxDurability = maxDurability;
            this.durability = maxDurability;
        }

        private boolean isBroken() {
            return durability <= 0;
        }

        private BreakableBlockState toState() {
            return new BreakableBlockState(id, bounds, durability, maxDurability, isBroken());
        }
    }

    private final Map<String, OneWayPlatform> platforms = new LinkedHashMap<>();
    private final Map<String, BreakableEntry> breakables = new LinkedHashMap<>();

    /** Erzeugt einen leeren Collider für Einweg-Plattformen und zerbrechliche Blöcke. */
    public OneWayTileCollider() {
    }

    /**
     * Fügt eine Einweg-Plattform hinzu.
     *
     * @param id     eindeutige Kennung
     * @param bounds Plattformrechteck
     */
    public void addOneWayPlatform(String id, Rect2f bounds) {
        OneWayPlatform platform = new OneWayPlatform(id, bounds);
        if (platforms.putIfAbsent(id, platform) != null) {
            throw new IllegalArgumentException("Doppelte Plattform-ID: " + id);
        }
    }

    /**
     * Fügt einen zerbrechlichen Block hinzu.
     *
     * @param id         eindeutige Kennung
     * @param bounds     Blockrechteck
     * @param durability Treffer bis zum Zerbrechen ({@code >= 1})
     */
    public void addBreakableBlock(String id, Rect2f bounds, int durability) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Block-ID darf nicht leer sein");
        }
        Objects.requireNonNull(bounds, "bounds");
        if (bounds.width() <= 0.0f || bounds.height() <= 0.0f) {
            throw new IllegalArgumentException("Ungültige Blockgröße: " + bounds);
        }
        if (durability < 1) {
            throw new IllegalArgumentException("durability < 1: " + durability);
        }
        if (breakables.putIfAbsent(id, new BreakableEntry(id, bounds, durability)) != null) {
            throw new IllegalArgumentException("Doppelte Block-ID: " + id);
        }
    }

    /**
     * Beschädigt einen zerbrechlichen Block um {@code amount} Punkte.
     *
     * @param id     Block-Kennung
     * @param amount Schadenspunkte ({@code >= 1})
     * @return {@code true}, wenn der Block durch diesen Treffer zerbrochen ist
     */
    public boolean damageBlock(String id, int amount) {
        if (amount < 1) {
            throw new IllegalArgumentException("amount < 1: " + amount);
        }
        BreakableEntry entry = breakables.get(id);
        if (entry == null || entry.isBroken()) {
            return false;
        }
        entry.durability = Math.max(0, entry.durability - amount);
        return entry.isBroken();
    }

    /**
     * Prüft, ob ein zerbrechlicher Block bereits zerbrochen ist.
     *
     * @param id Block-Kennung
     * @return {@code true} wenn zerbrochen
     */
    public boolean isBroken(String id) {
        BreakableEntry entry = breakables.get(id);
        if (entry == null) {
            throw new IllegalArgumentException("Unbekannter Block: " + id);
        }
        return entry.isBroken();
    }

    /**
     * Liefert die verbleibende Haltbarkeit eines zerbrechlichen Blocks.
     *
     * @param id Block-Kennung
     * @return Haltbarkeit ({@code 0} wenn zerbrochen)
     */
    public int remainingDurability(String id) {
        BreakableEntry entry = breakables.get(id);
        if (entry == null) {
            throw new IllegalArgumentException("Unbekannter Block: " + id);
        }
        return entry.durability;
    }

    /** Stellt alle zerbrechlichen Blöcke auf ihre volle Haltbarkeit zurück. */
    public void resetBreakables() {
        for (BreakableEntry entry : breakables.values()) {
            entry.durability = entry.maxDurability;
        }
    }

    /**
     * Liefert alle registrierten Einweg-Plattformen.
     *
     * @return Plattformliste
     */
    public List<OneWayPlatform> oneWayPlatforms() {
        return List.copyOf(platforms.values());
    }

    /**
     * Liefert den Zustand aller registrierten zerbrechlichen Blöcke.
     *
     * @return Blockzustände
     */
    public List<BreakableBlockState> breakableBlocks() {
        List<BreakableBlockState> out = new ArrayList<>(breakables.size());
        for (BreakableEntry entry : breakables.values()) {
            out.add(entry.toState());
        }
        return List.copyOf(out);
    }

    /**
     * Löst vertikale Bewegung gegen Einweg-Plattformen und unzerbrochene Blöcke auf.
     *
     * <p>Einweg-Plattformen blockieren ausschließlich bei {@code vy > 0}, horizontaler Überlappung,
     * nicht aktivem {@code dropThrough} und vorheriger Fußposition {@code prevY + height <= platformTop + EPSILON},
     * sofern {@code nextY + height >= platformTop - EPSILON} gilt (swept ohne Durchfallen).</p>
     *
     * @param bodyX       horizontale linke Körperkante
     * @param prevY       obere Körperkante vor dem Schritt
     * @param nextY       gewünschte obere Körperkante nach dem Schritt
     * @param width       Körperbreite
     * @param height      Körperhöhe
     * @param vy          aktuelle Vertikalgeschwindigkeit ({@code > 0} = fallend, {@code < 0} = steigend)
     * @param dropThrough {@code true} bei {@code Down + Jump} zum Durchfallen durch Einweg-Plattformen
     * @return aufgelöste Vertikalposition und Ereignisse
     */
    public VerticalResolution resolveVertical(
            double bodyX,
            double prevY,
            double nextY,
            double width,
            double height,
            double vy,
            boolean dropThrough
    ) {
        double resolvedY = nextY;
        double resolvedVy = vy;
        boolean landed = false;
        String surfaceId = "";
        String brokenId = "";
        double prevBottom = prevY + height;
        double nextBottom = nextY + height;

        // 1. Unzerbrochene Blöcke (allseitig fest; Kopfstoß von unten beschädigt sie)
        for (BreakableEntry entry : breakables.values()) {
            if (entry.isBroken()) {
                continue;
            }
            Rect2f b = entry.bounds;
            if (!overlapsHorizontal(bodyX, width, b)) {
                continue;
            }
            if (vy > 0.0 && prevBottom <= b.y() + EPSILON && nextBottom >= b.y() - EPSILON) {
                double candidateY = b.y() - height;
                if (!landed || candidateY < resolvedY) {
                    resolvedY = candidateY;
                    resolvedVy = 0.0;
                    landed = true;
                    surfaceId = entry.id;
                }
            } else if (vy < 0.0 && prevY >= b.bottom() - EPSILON && nextY < b.bottom()) {
                if (b.bottom() > resolvedY) {
                    resolvedY = b.bottom();
                    resolvedVy = 0.0;
                }
                if (damageBlock(entry.id, 1)) {
                    brokenId = entry.id;
                }
            }
        }

        // 2. Einweg-Plattformen: strikt nur bei vy > 0, ohne dropThrough und prevBottom <= Plattformkante
        if (!dropThrough && vy > 0.0) {
            for (OneWayPlatform platform : platforms.values()) {
                Rect2f p = platform.bounds();
                if (!overlapsHorizontal(bodyX, width, p)) {
                    continue;
                }
                if (prevBottom <= p.y() + EPSILON && nextBottom >= p.y() - EPSILON) {
                    double candidateY = p.y() - height;
                    if (!landed || candidateY < resolvedY) {
                        resolvedY = candidateY;
                        resolvedVy = 0.0;
                        landed = true;
                        surfaceId = platform.id();
                    }
                }
            }
        }

        return new VerticalResolution(resolvedY, resolvedVy, landed, surfaceId, brokenId);
    }

    /**
     * Löst horizontale Bewegung gegen noch unzerbrochene Blöcke auf. Optional können Treffer bei einem
     * Dash den berührten Block beschädigen.
     *
     * @param prevX      linke Kante vor dem Schritt
     * @param nextX      gewünschte linke Kante nach dem Schritt
     * @param bodyY      obere Körperkante
     * @param width      Körperbreite
     * @param height     Körperhöhe
     * @param breakOnHit {@code true} (z. B. beim Dash), um einen berührten Block zu beschädigen
     * @return aufgelöste horizontale Position
     */
    public double resolveHorizontalBreakables(
            double prevX,
            double nextX,
            double bodyY,
            double width,
            double height,
            boolean breakOnHit
    ) {
        double dx = nextX - prevX;
        double resolved = nextX;
        for (BreakableEntry entry : breakables.values()) {
            if (entry.isBroken()) {
                continue;
            }
            Rect2f b = entry.bounds;
            if (bodyY < b.bottom() - EPSILON && bodyY + height > b.y() + EPSILON) {
                if (dx > 0.0 && prevX + width <= b.x() + EPSILON && resolved + width > b.x()) {
                    if (breakOnHit && damageBlock(entry.id, 1)) {
                        continue;
                    }
                    resolved = b.x() - width;
                } else if (dx < 0.0 && prevX >= b.right() - EPSILON && resolved < b.right()) {
                    if (breakOnHit && damageBlock(entry.id, 1)) {
                        continue;
                    }
                    resolved = b.right();
                }
            }
        }
        return resolved;
    }

    /**
     * Prüft, ob der Körper aktuell auf einer Einweg-Plattform steht.
     *
     * @param bodyX       linke Körperkante
     * @param bodyY       obere Körperkante
     * @param width       Körperbreite
     * @param height      Körperhöhe
     * @param dropThrough {@code true}, wenn Durchfallen aktiv ist
     * @return {@code true} bei Kontakt mit einer Einweg-Plattform
     */
    public boolean isSupportedOnOneWay(
            double bodyX,
            double bodyY,
            double width,
            double height,
            boolean dropThrough
    ) {
        if (dropThrough) {
            return false;
        }
        double feet = bodyY + height;
        for (OneWayPlatform platform : platforms.values()) {
            Rect2f p = platform.bounds();
            if (overlapsHorizontal(bodyX, width, p) && Math.abs(feet - p.y()) <= EPSILON) {
                return true;
            }
        }
        return false;
    }

    /**
     * Prüft, ob der Körper auf einem noch unzerbrochenen Block steht.
     *
     * @param bodyX  linke Körperkante
     * @param bodyY  obere Körperkante
     * @param width  Körperbreite
     * @param height Körperhöhe
     * @return {@code true} bei Stand auf einem Block
     */
    public boolean isSupportedOnBreakable(double bodyX, double bodyY, double width, double height) {
        double feet = bodyY + height;
        for (BreakableEntry entry : breakables.values()) {
            if (!entry.isBroken() && overlapsHorizontal(bodyX, width, entry.bounds)
                    && Math.abs(feet - entry.bounds.y()) <= EPSILON) {
                return true;
            }
        }
        return false;
    }

    private static boolean overlapsHorizontal(double bodyX, double width, Rect2f rect) {
        return bodyX < rect.right() - EPSILON && bodyX + width > rect.x() + EPSILON;
    }
}
