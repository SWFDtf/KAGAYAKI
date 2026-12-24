package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Räumliches Clustering von Kartenpins über einen einmal aufgebauten Quadtree ({@code #1930}). Je Zoomstufe wird nur
 * abgefragt: Knoten, die auf dem Bildschirm kleiner als der Clusterradius sind, ergeben ein Sammel-Badge; danach
 * verschmelzen Nachbarn über Zellgrenzen hinweg.
 */
public final class MapMarkerClusterSolver {

    private static final int LEAF_SIZE = 8;
    private static final int MAX_DEPTH = 16;

    /**
     * Kartenpin in Weltkoordinaten.
     *
     * @param id Kennung
     * @param x  Welt-X
     * @param y  Welt-Y
     */
    public record Pin(int id, float x, float y) {
    }

    /**
     * Sammel-Badge oder Einzelpin.
     *
     * @param x      Schwerpunkt X (Welt)
     * @param y      Schwerpunkt Y (Welt)
     * @param count  Anzahl enthaltener Pins
     * @param bounds Weltrechteck der enthaltenen Pins
     * @param pin    Einzelpin-Kennung bei {@code count == 1}, sonst -1
     */
    public record Cluster(float x, float y, int count, Rect2f bounds, int pin) {

        /**
         * Beschriftung des Badges.
         *
         * @return Anzahl, ab 1000 gekürzt
         */
        public String label() {
            return count < 1000 ? Integer.toString(count) : (count / 100 / 10.0) + "k";
        }
    }

    private static final class Node {
        private Node[] children;
        private final List<Pin> pins = new ArrayList<>();
        private int count;
        private double sumX;
        private double sumY;
        private float minX = Float.MAX_VALUE;
        private float minY = Float.MAX_VALUE;
        private float maxX = -Float.MAX_VALUE;
        private float maxY = -Float.MAX_VALUE;
    }

    private static final class Group {
        private double sumX;
        private double sumY;
        private int count;
        private float minX = Float.MAX_VALUE;
        private float minY = Float.MAX_VALUE;
        private float maxX = -Float.MAX_VALUE;
        private float maxY = -Float.MAX_VALUE;
        private int pin = -1;

        private void add(double sx, double sy, int n, float x0, float y0, float x1, float y1, int id) {
            sumX += sx;
            sumY += sy;
            pin = count == 0 && n == 1 ? id : -1;
            count += n;
            minX = Math.min(minX, x0);
            minY = Math.min(minY, y0);
            maxX = Math.max(maxX, x1);
            maxY = Math.max(maxY, y1);
        }
    }

    private final Node root = new Node();
    private final float originX;
    private final float originY;
    private final float extent;

    /**
     * Baut den Quadtree.
     *
     * @param pins Kartenpins
     */
    public MapMarkerClusterSolver(List<Pin> pins) {
        float x0 = Float.MAX_VALUE;
        float y0 = Float.MAX_VALUE;
        float x1 = -Float.MAX_VALUE;
        float y1 = -Float.MAX_VALUE;
        for (Pin p : pins) {
            x0 = Math.min(x0, p.x());
            y0 = Math.min(y0, p.y());
            x1 = Math.max(x1, p.x());
            y1 = Math.max(y1, p.y());
        }
        originX = pins.isEmpty() ? 0.0f : x0;
        originY = pins.isEmpty() ? 0.0f : y0;
        extent = pins.isEmpty() ? 1.0f : Math.max(1.0f, Math.max(x1 - x0, y1 - y0));
        for (Pin p : pins) {
            insert(root, p, originX, originY, extent, 0);
        }
    }

    private void insert(Node node, Pin p, float x, float y, float size, int depth) {
        node.count++;
        node.sumX += p.x();
        node.sumY += p.y();
        node.minX = Math.min(node.minX, p.x());
        node.minY = Math.min(node.minY, p.y());
        node.maxX = Math.max(node.maxX, p.x());
        node.maxY = Math.max(node.maxY, p.y());
        if (node.children == null) {
            node.pins.add(p);
            if (node.pins.size() > LEAF_SIZE && depth < MAX_DEPTH) {
                node.children = new Node[] {new Node(), new Node(), new Node(), new Node()};
                for (Pin q : node.pins) {
                    descend(node, q, x, y, size, depth);
                }
                node.pins.clear();
            }
            return;
        }
        descend(node, p, x, y, size, depth);
    }

    private void descend(Node node, Pin p, float x, float y, float size, int depth) {
        float half = size / 2.0f;
        int cx = p.x() >= x + half ? 1 : 0;
        int cy = p.y() >= y + half ? 1 : 0;
        insert(node.children[cy * 2 + cx], p, x + cx * half, y + cy * half, half, depth + 1);
    }

    /**
     * Anzahl der Pins.
     *
     * @return Anzahl
     */
    public int size() {
        return root.count;
    }

    /**
     * Clustert für eine Zoomstufe.
     *
     * @param zoom         Bildschirmpixel je Welteinheit ({@code > 0})
     * @param radiusPixels Verschmelzungsradius in Bildschirmpixeln
     * @return Badges und Einzelpins
     */
    public List<Cluster> cluster(float zoom, float radiusPixels) {
        if (!(zoom > 0.0f)) {
            throw new IllegalArgumentException("zoom muss positiv sein: " + zoom);
        }
        float cell = radiusPixels / zoom;
        List<Group> raw = new ArrayList<>();
        if (root.count > 0) {
            collect(root, extent, cell, raw);
        }
        Map<Long, List<Group>> grid = new HashMap<>();
        List<Group> merged = new ArrayList<>();
        float inverse = 1.0f / Math.max(cell, 1.0e-6f);
        for (Group g : raw) {
            double x = g.sumX / g.count;
            double y = g.sumY / g.count;
            int gx = (int) Math.floor((x - originX) * inverse);
            int gy = (int) Math.floor((y - originY) * inverse);
            Group host = null;
            for (int i = gx - 1; i <= gx + 1 && host == null; i++) {
                for (int j = gy - 1; j <= gy + 1 && host == null; j++) {
                    for (Group other : grid.getOrDefault(key(i, j), List.of())) {
                        double dx = other.sumX / other.count - x;
                        double dy = other.sumY / other.count - y;
                        if (dx * dx + dy * dy <= (double) cell * cell) {
                            host = other;
                            break;
                        }
                    }
                }
            }
            if (host == null) {
                grid.computeIfAbsent(key(gx, gy), k -> new ArrayList<>()).add(g);
                merged.add(g);
            } else {
                host.add(g.sumX, g.sumY, g.count, g.minX, g.minY, g.maxX, g.maxY, g.pin);
            }
        }
        List<Cluster> out = new ArrayList<>(merged.size());
        for (Group g : merged) {
            out.add(new Cluster((float) (g.sumX / g.count), (float) (g.sumY / g.count), g.count,
                    new Rect2f(g.minX, g.minY, g.maxX - g.minX, g.maxY - g.minY), g.pin));
        }
        return out;
    }

    private static long key(int x, int y) {
        return (long) x << 32 ^ y & 0xFFFFFFFFL;
    }

    private void collect(Node node, float size, float cell, List<Group> out) {
        if (node.count == 0) {
            return;
        }
        if (size <= cell) {
            Group g = new Group();
            g.add(node.sumX, node.sumY, node.count, node.minX, node.minY, node.maxX, node.maxY,
                    node.count == 1 && node.children == null ? node.pins.get(0).id() : -1);
            out.add(g);
        } else if (node.children == null) {
            for (Pin p : node.pins) {
                Group g = new Group();
                g.add(p.x(), p.y(), 1, p.x(), p.y(), p.x(), p.y(), p.id());
                out.add(g);
            }
        } else {
            for (Node child : node.children) {
                collect(child, size / 2.0f, cell, out);
            }
        }
    }

    /**
     * Zoomstufe, bei der sich ein Badge auflöst (Klick-Zoom).
     *
     * @param cluster      angeklicktes Badge
     * @param zoom         aktuelle Zoomstufe
     * @param radiusPixels Verschmelzungsradius
     * @return neue Zoomstufe, höchstens 2^20-fach
     */
    public float expansionZoom(Cluster cluster, float zoom, float radiusPixels) {
        float next = zoom;
        for (int i = 0; i < 20 && cluster.count() > 1; i++) {
            next *= 2.0f;
            int inside = 0;
            for (Cluster c : cluster(next, radiusPixels)) {
                Rect2f b = cluster.bounds();
                if (c.x() >= b.x() && c.x() <= b.x() + b.width() && c.y() >= b.y() && c.y() <= b.y() + b.height()) {
                    inside++;
                }
            }
            if (inside > 1) {
                break;
            }
        }
        return next;
    }
}
