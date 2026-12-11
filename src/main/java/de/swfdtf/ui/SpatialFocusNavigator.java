package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Zweidimensionaler Fokus-Router für D-Pad und Pfeiltasten ({@code #1833}). Je Richtung gewinnt der Kandidat mit
 * der kleinsten Kosten aus Abstand entlang der Richtung, Querversatz und Überlappungs-Bonus; Kandidaten im
 * 45°-Strahlkegel oder mit Querüberlappung haben Vorrang, sonst zählt die Halbebene. Ohne Kandidat springt der Fokus
 * auf die Gegenseite. Wäre dadurch ein Widget nicht erreichbar, folgen Links/Rechts stattdessen der Lesereihenfolge,
 * sodass immer alle aktiven Widgets erreichbar sind.
 */
public final class SpatialFocusNavigator {

    /** Navigationsrichtung. */
    public enum Direction {
        /** Nach oben. */
        UP,
        /** Nach unten. */
        DOWN,
        /** Nach links. */
        LEFT,
        /** Nach rechts. */
        RIGHT
    }

    private static final float OUTSIDE_CONE_PENALTY = 1.0e6f;
    private static final float LATERAL_WEIGHT = 2.0f;
    private static final float OVERLAP_BONUS = 100.0f;
    private static final float EPSILON = 0.5f;

    private final List<UiNode> nodes;
    private final Map<UiNode, UiNode[]> edges = new IdentityHashMap<>();
    private final boolean readingOrderFallback;

    private SpatialFocusNavigator(List<UiNode> nodes) {
        this.nodes = nodes;
        for (UiNode node : nodes) {
            UiNode[] out = new UiNode[Direction.values().length];
            for (Direction d : Direction.values()) {
                out[d.ordinal()] = best(node, d);
            }
            edges.put(node, out);
        }
        this.readingOrderFallback = !stronglyConnected();
        if (readingOrderFallback) {
            List<UiNode> order = new ArrayList<>(nodes);
            order.sort(Comparator.<UiNode>comparingDouble(n -> n.getBounds().centerY())
                    .thenComparingDouble(n -> n.getBounds().centerX()));
            int n = order.size();
            for (int i = 0; i < n; i++) {
                edges.get(order.get(i))[Direction.RIGHT.ordinal()] = order.get((i + 1) % n);
                edges.get(order.get(i))[Direction.LEFT.ordinal()] = order.get((i + n - 1) % n);
            }
        }
    }

    /**
     * Baut den Fokusgraphen über die gegebenen, bereits gelayouteten Widgets.
     *
     * @param focusables aktive Widgets
     * @return Router
     */
    public static SpatialFocusNavigator of(List<UiNode> focusables) {
        return new SpatialFocusNavigator(List.copyOf(focusables));
    }

    /**
     * Sammelt alle sichtbaren, aktivierten und fokussierbaren Knoten eines Teilbaums.
     *
     * @param root Wurzel
     * @return Widgets in Baumreihenfolge
     */
    public static List<UiNode> activeWidgets(UiNode root) {
        List<UiNode> out = new ArrayList<>();
        collect(root, out);
        return out;
    }

    private static void collect(UiNode node, List<UiNode> out) {
        if (node == null || !node.isVisible() || !node.isEnabled()) {
            return;
        }
        if (node.isFocusable()) {
            out.add(node);
        }
        for (UiNode child : node.getChildren()) {
            collect(child, out);
        }
    }

    /**
     * Nächstes Widget.
     *
     * @param current   fokussiertes Widget oder {@code null}
     * @param direction Richtung
     * @return Ziel; ohne bekannten Ausgangspunkt das erste Widget, bei leerer Liste {@code null}
     */
    public UiNode next(UiNode current, Direction direction) {
        UiNode[] out = current != null ? edges.get(current) : null;
        if (out == null) {
            return nodes.isEmpty() ? null : nodes.get(0);
        }
        UiNode target = out[direction.ordinal()];
        return target != null ? target : current;
    }

    /**
     * Ob Links/Rechts auf die Lesereihenfolge zurückgefallen sind.
     *
     * @return {@code true}, wenn die rein räumlichen Kanten nicht alles erreicht hätten
     */
    public boolean usesReadingOrderFallback() {
        return readingOrderFallback;
    }

    private UiNode best(UiNode from, Direction d) {
        Rect2f a = from.getBounds();
        UiNode result = null;
        UiNode wrap = null;
        float bestCost = Float.MAX_VALUE;
        float wrapCost = Float.MAX_VALUE;
        boolean vertical = d == Direction.UP || d == Direction.DOWN;
        float sign = d == Direction.UP || d == Direction.LEFT ? -1.0f : 1.0f;
        for (UiNode node : nodes) {
            if (node == from) {
                continue;
            }
            Rect2f b = node.getBounds();
            float along = sign * (vertical ? b.centerY() - a.centerY() : b.centerX() - a.centerX());
            float lateral = Math.abs(vertical ? b.centerX() - a.centerX() : b.centerY() - a.centerY());
            float overlap = vertical
                    ? Math.min(a.right(), b.right()) - Math.max(a.x(), b.x())
                    : Math.min(a.bottom(), b.bottom()) - Math.max(a.y(), b.y());
            float overlapShare = Math.max(0.0f, overlap)
                    / Math.max(1.0f, Math.min(vertical ? a.width() : a.height(), vertical ? b.width() : b.height()));
            if (along > EPSILON) {
                float cost = along + LATERAL_WEIGHT * lateral - OVERLAP_BONUS * Math.min(1.0f, overlapShare);
                if (lateral > along && overlapShare <= 0.0f) {
                    cost += OUTSIDE_CONE_PENALTY;
                }
                if (cost < bestCost) {
                    bestCost = cost;
                    result = node;
                }
            } else if (along < -EPSILON) {
                // Umlauf: weit auf der Gegenseite und quer gut ausgerichtet.
                float cost = along + LATERAL_WEIGHT * lateral;
                if (cost < wrapCost) {
                    wrapCost = cost;
                    wrap = node;
                }
            }
        }
        if (result != null) {
            return result;
        }
        return vertical ? sweepToNextColumn(from, d == Direction.DOWN) : wrap;
    }

    /** Umlauf bei Auf/Ab in die nächste Spalte (ab: rechts, auf: links), sodass eine Richtung genügt. */
    private UiNode sweepToNextColumn(UiNode from, boolean down) {
        Rect2f a = from.getBounds();
        UiNode next = null;
        UiNode extreme = null;
        for (UiNode node : nodes) {
            if (node == from) {
                continue;
            }
            Rect2f b = node.getBounds();
            float dx = (b.centerX() - a.centerX()) * (down ? 1.0f : -1.0f);
            if (dx > EPSILON && (next == null || better(dx, b, next, a, down))) {
                next = node;
            }
            if (extreme == null || (b.centerX() - extreme.getBounds().centerX()) * (down ? -1.0f : 1.0f) > EPSILON
                    || (Math.abs(b.centerX() - extreme.getBounds().centerX()) <= EPSILON
                    && (down ? b.centerY() < extreme.getBounds().centerY()
                    : b.centerY() > extreme.getBounds().centerY()))) {
                extreme = node;
            }
        }
        return next != null ? next : extreme;
    }

    private static boolean better(float dx, Rect2f b, UiNode current, Rect2f origin, boolean down) {
        Rect2f c = current.getBounds();
        float cdx = (c.centerX() - origin.centerX()) * (down ? 1.0f : -1.0f);
        if (Math.abs(dx - cdx) > EPSILON) {
            return dx < cdx;
        }
        return down ? b.centerY() < c.centerY() : b.centerY() > c.centerY();
    }

    /**
     * Ob wiederholtes Drücken einer einzigen Richtung jedes Widget erreicht (Sprach-/Ein-Tasten-Bedienung).
     *
     * @param start     Ausgangswidget
     * @param direction Richtung
     * @return {@code true}, wenn alle Widgets erreicht werden
     */
    public boolean singleDirectionReachesAll(UiNode start, Direction direction) {
        Map<UiNode, Boolean> seen = new IdentityHashMap<>();
        UiNode node = start;
        while (node != null && seen.put(node, Boolean.TRUE) == null) {
            node = next(node, direction);
        }
        return seen.size() == nodes.size();
    }

    private boolean stronglyConnected() {
        if (nodes.size() < 2) {
            return true;
        }
        Map<UiNode, List<UiNode>> reverse = new IdentityHashMap<>();
        for (UiNode node : nodes) {
            for (UiNode target : edges.get(node)) {
                if (target != null) {
                    reverse.computeIfAbsent(target, k -> new ArrayList<>()).add(node);
                }
            }
        }
        return reachable(nodes.get(0), null) == nodes.size() && reachable(nodes.get(0), reverse) == nodes.size();
    }

    private int reachable(UiNode start, Map<UiNode, List<UiNode>> reverse) {
        Map<UiNode, Boolean> seen = new IdentityHashMap<>();
        Deque<UiNode> queue = new ArrayDeque<>();
        queue.add(start);
        seen.put(start, Boolean.TRUE);
        while (!queue.isEmpty()) {
            UiNode node = queue.poll();
            Iterable<UiNode> targets = reverse == null
                    ? java.util.Arrays.asList(edges.get(node))
                    : reverse.getOrDefault(node, List.of());
            for (UiNode target : targets) {
                if (target != null && seen.put(target, Boolean.TRUE) == null) {
                    queue.add(target);
                }
            }
        }
        return seen.size();
    }
}
