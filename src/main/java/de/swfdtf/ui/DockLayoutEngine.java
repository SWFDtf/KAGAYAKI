package de.swfdtf.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Rekursive Binary-Space-Partitioning-Layout-Engine für das Studio-Docking ({@code #1222}).
 *
 * <p>Der Baum besteht aus {@link SplitNode}s (genau zwei Kinder, stufenloses Verhältnis) und {@link TabWellNode}s.
 * {@link #layout(int, int)} verteilt ganzzahlige Pixel deterministisch: Jede Teilung zieht zuerst die
 * Splitter-Dicke ab, rundet den Anteil des ersten Kindes, klemmt ihn auf die Mindestgrößen beider Teilbäume und
 * gibt dem zweiten Kind exakt den Rest. Damit überdecken Tab-Container und Splitter-Griffe die Fläche lückenlos
 * und überlappungsfrei. Verhältnisse werden als {@code double} gespeichert und verlustfrei als JSON
 * serialisiert, so dass ein wiederhergestellter Baum bei gleicher Fenstergröße pixelgenau dasselbe Layout
 * ergibt.</p>
 */
public final class DockLayoutEngine {

    /** Standarddicke der Splitter-Griffe in Pixeln. */
    public static final int DEFAULT_SPLITTER_THICKNESS = 4;
    /** Aktuelle Version des JSON-Formats. */
    public static final int FORMAT_VERSION = 1;

    /** Seite, an die ein Panel relativ zu einem Tab-Container angedockt wird. */
    public enum DockSide {
        /** Als zusätzlicher Reiter im Ziel-Container. */
        CENTER,
        /** Links neben dem Ziel. */
        LEFT,
        /** Rechts neben dem Ziel. */
        RIGHT,
        /** Über dem Ziel. */
        TOP,
        /** Unter dem Ziel. */
        BOTTOM
    }

    /**
     * Ganzzahliges Pixelrechteck (halboffen: {@code [x, x+width) × [y, y+height)}).
     *
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite
     * @param height Höhe
     */
    public record PixelRect(int x, int y, int width, int height) {

        /**
         * Prüft, ob sich zwei Rechtecke mit positiver Fläche überschneiden.
         *
         * @param o anderes Rechteck
         * @return {@code true} bei Überlappung
         */
        public boolean overlaps(PixelRect o) {
            return x < o.x + o.width && o.x < x + width && y < o.y + o.height && o.y < y + height;
        }

        /**
         * Prüft, ob ein Punkt im Rechteck liegt.
         *
         * @param px X
         * @param py Y
         * @return {@code true}, falls enthalten
         */
        public boolean contains(int px, int py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }

        /**
         * Liefert die Fläche.
         *
         * @return Fläche in Pixeln
         */
        public long area() {
            return (long) width * height;
        }
    }

    /**
     * Ergebnis eines Layout-Durchlaufs.
     *
     * @param width     Gesamtbreite
     * @param height    Gesamthöhe
     * @param wells     Rechteck je Tab-Container-ID (Baumreihenfolge)
     * @param splitters Griff-Rechteck je Split-ID
     * @param splits    Gesamtrechteck je Split-ID
     */
    public record Layout(int width, int height, Map<String, PixelRect> wells, Map<String, PixelRect> splitters,
                         Map<String, PixelRect> splits) {

        /**
         * Kopiert die Tabellen unveränderlich.
         */
        public Layout {
            wells = Collections.unmodifiableMap(new LinkedHashMap<>(wells));
            splitters = Collections.unmodifiableMap(new LinkedHashMap<>(splitters));
            splits = Collections.unmodifiableMap(new LinkedHashMap<>(splits));
        }
    }

    private DockNode root;
    private final int splitterThickness;
    private Layout lastLayout;
    private int idCounter;

    /**
     * Erzeugt eine Engine mit Standard-Splitter-Dicke.
     *
     * @param root Wurzelknoten
     */
    public DockLayoutEngine(DockNode root) {
        this(root, DEFAULT_SPLITTER_THICKNESS);
    }

    /**
     * Erzeugt eine Engine.
     *
     * @param root              Wurzelknoten
     * @param splitterThickness Splitter-Dicke ({@code >= 0})
     */
    public DockLayoutEngine(DockNode root, int splitterThickness) {
        this.root = Objects.requireNonNull(root, "root");
        if (splitterThickness < 0) {
            throw new IllegalArgumentException("splitterThickness >= 0 erwartet");
        }
        this.splitterThickness = splitterThickness;
        validateIds();
    }

    /**
     * Liefert die Wurzel.
     *
     * @return Wurzel
     */
    public DockNode root() {
        return root;
    }

    /**
     * Liefert die Splitter-Dicke.
     *
     * @return Dicke in Pixeln
     */
    public int splitterThickness() {
        return splitterThickness;
    }

    /**
     * Liefert das zuletzt berechnete Layout.
     *
     * @return Layout oder leer vor dem ersten Durchlauf
     */
    public Optional<Layout> lastLayout() {
        return Optional.ofNullable(lastLayout);
    }

    /**
     * Berechnet das Layout für eine Fenstergröße (Resize-Ereignis).
     *
     * @param width  Breite in Pixeln ({@code >= 0})
     * @param height Höhe in Pixeln ({@code >= 0})
     * @return Layout
     */
    public Layout layout(int width, int height) {
        if (width < 0 || height < 0) {
            throw new IllegalArgumentException("Negative Größe");
        }
        Map<String, PixelRect> wells = new LinkedHashMap<>();
        Map<String, PixelRect> splitters = new LinkedHashMap<>();
        Map<String, PixelRect> splits = new LinkedHashMap<>();
        place(root, new PixelRect(0, 0, width, height), wells, splitters, splits);
        lastLayout = new Layout(width, height, wells, splitters, splits);
        return lastLayout;
    }

    /**
     * Sucht den Splitter-Griff unter einem Punkt des letzten Layouts.
     *
     * @param x X
     * @param y Y
     * @return Split-ID oder leer
     */
    public Optional<String> hitTestSplitter(int x, int y) {
        if (lastLayout == null) {
            return Optional.empty();
        }
        return lastLayout.splitters().entrySet().stream()
                .filter(e -> e.getValue().contains(x, y)).map(Map.Entry::getKey).findFirst();
    }

    /**
     * Verschiebt einen Splitter-Griff stufenlos um {@code deltaPx} (bezogen auf das letzte Layout) und klemmt
     * auf die Mindestgrößen.
     *
     * @param splitId Split-ID
     * @param deltaPx Verschiebung in Pixeln (positiv = nach rechts/unten)
     * @return neues Verhältnis
     */
    public double dragSplitter(String splitId, double deltaPx) {
        if (lastLayout == null) {
            throw new IllegalStateException("Vor dem Ziehen muss layout() aufgerufen werden");
        }
        SplitNode split = (SplitNode) find(splitId).filter(SplitNode.class::isInstance)
                .orElseThrow(() -> new IllegalArgumentException("Unbekannter Split " + splitId));
        PixelRect bounds = lastLayout.splits().get(splitId);
        boolean horizontal = split.orientation() == SplitNode.Orientation.HORIZONTAL;
        int extent = horizontal ? bounds.width() : bounds.height();
        int available = Math.max(0, extent - splitterThickness);
        if (available == 0) {
            return split.ratio();
        }
        int minFirst = horizontal ? split.first().minWidth(splitterThickness)
                : split.first().minHeight(splitterThickness);
        int minSecond = horizontal ? split.second().minWidth(splitterThickness)
                : split.second().minHeight(splitterThickness);
        double firstPx = split.ratio() * available + deltaPx;
        double lo = Math.min(minFirst, available);
        double hi = Math.max(lo, available - minSecond);
        split.setRatio(Math.clamp(firstPx, lo, hi) / available);
        return split.ratio();
    }

    /**
     * Sucht einen Knoten per ID.
     *
     * @param id Knoten-ID
     * @return Knoten oder leer
     */
    public Optional<DockNode> find(String id) {
        return Optional.ofNullable(findIn(root, id));
    }

    /**
     * Sucht den Tab-Container, der ein Panel enthält.
     *
     * @param panelId Panel-ID
     * @return Container oder leer
     */
    public Optional<TabWellNode> wellOf(String panelId) {
        List<TabWellNode> wells = new ArrayList<>();
        collectWells(root, wells);
        return wells.stream().filter(w -> w.tabs().contains(panelId)).findFirst();
    }

    /**
     * Dockt ein Panel relativ zu einem Tab-Container an. Bei {@link DockSide#CENTER} wird es Reiter; sonst wird
     * der Ziel-Container durch eine neue Teilung (Verhältnis 0,5) ersetzt. Ein bereits angedocktes Panel wird
     * vorher entfernt.
     *
     * @param panelId      Panel-ID
     * @param targetWellId Ziel-Container
     * @param side         Seite
     * @return ID des Containers, der das Panel nun enthält
     */
    public String dock(String panelId, String targetWellId, DockSide side) {
        return dock(panelId, targetWellId, side, 0.5);
    }

    /**
     * Wie {@link #dock(String, String, DockSide)}, aber mit vorgegebenem Teilungsverhältnis ({@code #1230}).
     *
     * @param panelId      Panel-ID
     * @param targetWellId Ziel-Container
     * @param side         Seite
     * @param ratio        Anteil des ersten (linken bzw. oberen) Kindes einer neuen Teilung
     * @return ID des Containers, der das Panel nun enthält
     */
    public String dock(String panelId, String targetWellId, DockSide side, double ratio) {
        TabWellNode target = (TabWellNode) find(targetWellId).filter(TabWellNode.class::isInstance)
                .orElseThrow(() -> new IllegalArgumentException("Unbekannter Tab-Container " + targetWellId));
        if (wellOf(panelId).isPresent()) {
            if (side == DockSide.CENTER && target.tabs().contains(panelId)) {
                return target.id();
            }
            removePanel(panelId);
            if (findIn(root, targetWellId) == null) {
                throw new IllegalArgumentException("Ziel-Container ist durch das Verschieben entfallen");
            }
        }
        if (side == DockSide.CENTER) {
            target.addTab(panelId);
            return target.id();
        }
        TabWellNode fresh = new TabWellNode(newId("well"), List.of(panelId), 0);
        SplitNode.Orientation orientation = side == DockSide.LEFT || side == DockSide.RIGHT
                ? SplitNode.Orientation.HORIZONTAL : SplitNode.Orientation.VERTICAL;
        boolean freshFirst = side == DockSide.LEFT || side == DockSide.TOP;
        SplitNode parent = parentOf(root, target);
        SplitNode split = new SplitNode(newId("split"), orientation, ratio,
                freshFirst ? fresh : target, freshFirst ? target : fresh);
        if (parent == null) {
            root = split;
        } else {
            parent.replaceChild(target, split);
        }
        return fresh.id();
    }

    /**
     * Entfernt ein Panel; leere Tab-Container werden samt ihrer Teilung eingeklappt (das Geschwister rückt nach).
     * Der letzte verbliebene Container bleibt auch leer erhalten.
     *
     * @param panelId Panel-ID
     * @return {@code true}, falls das Panel angedockt war
     */
    public boolean removePanel(String panelId) {
        Optional<TabWellNode> well = wellOf(panelId);
        if (well.isEmpty()) {
            return false;
        }
        TabWellNode w = well.get();
        w.removeTab(panelId);
        if (w.tabs().isEmpty() && w != root) {
            SplitNode parent = parentOf(root, w);
            DockNode sibling = parent.first() == w ? parent.second() : parent.first();
            SplitNode grand = parentOf(root, parent);
            if (grand == null) {
                root = sibling;
            } else {
                grand.replaceChild(parent, sibling);
            }
        }
        return true;
    }

    /**
     * Serialisiert den Baum als JSON.
     *
     * @return JSON-Text
     */
    public String toJson() {
        JsonObject doc = new JsonObject();
        doc.addProperty("version", FORMAT_VERSION);
        doc.addProperty("splitterThickness", splitterThickness);
        doc.add("root", toJson(root));
        return doc.toString();
    }

    /**
     * Stellt eine Engine aus JSON wieder her.
     *
     * @param json JSON-Text aus {@link #toJson()}
     * @return Engine
     * @throws IllegalArgumentException bei ungültigem Format
     */
    public static DockLayoutEngine fromJson(String json) {
        JsonObject doc = JsonParser.parseString(json).getAsJsonObject();
        int version = doc.get("version").getAsInt();
        if (version != FORMAT_VERSION) {
            throw new IllegalArgumentException("Unbekannte Layout-Version " + version);
        }
        return new DockLayoutEngine(fromJson(doc.get("root")), doc.get("splitterThickness").getAsInt());
    }

    private static JsonObject toJson(DockNode node) {
        JsonObject o = new JsonObject();
        o.addProperty("id", node.id());
        if (node instanceof SplitNode s) {
            o.addProperty("type", "split");
            o.addProperty("orientation", s.orientation().name());
            o.addProperty("ratio", s.ratio());
            o.add("first", toJson(s.first()));
            o.add("second", toJson(s.second()));
        } else if (node instanceof TabWellNode w) {
            o.addProperty("type", "tabs");
            JsonArray tabs = new JsonArray();
            w.tabs().forEach(tabs::add);
            o.add("tabs", tabs);
            o.addProperty("active", w.activeIndex());
        }
        return o;
    }

    private static DockNode fromJson(JsonElement e) {
        JsonObject o = e.getAsJsonObject();
        String id = o.get("id").getAsString();
        String type = o.get("type").getAsString();
        if ("split".equals(type)) {
            return new SplitNode(id, SplitNode.Orientation.valueOf(o.get("orientation").getAsString()),
                    o.get("ratio").getAsDouble(), fromJson(o.get("first")), fromJson(o.get("second")));
        }
        if ("tabs".equals(type)) {
            List<String> tabs = new ArrayList<>();
            o.getAsJsonArray("tabs").forEach(t -> tabs.add(t.getAsString()));
            return new TabWellNode(id, tabs, o.get("active").getAsInt());
        }
        throw new IllegalArgumentException("Unbekannter Knotentyp " + type);
    }

    private void place(DockNode node, PixelRect r, Map<String, PixelRect> wells, Map<String, PixelRect> splitters,
                       Map<String, PixelRect> splits) {
        if (node instanceof TabWellNode) {
            wells.put(node.id(), r);
            return;
        }
        SplitNode s = (SplitNode) node;
        splits.put(s.id(), r);
        boolean horizontal = s.orientation() == SplitNode.Orientation.HORIZONTAL;
        int extent = horizontal ? r.width() : r.height();
        int thickness = Math.min(splitterThickness, extent);
        int available = extent - thickness;
        int minFirst = horizontal ? s.first().minWidth(splitterThickness) : s.first().minHeight(splitterThickness);
        int minSecond = horizontal ? s.second().minWidth(splitterThickness)
                : s.second().minHeight(splitterThickness);
        int firstSize = (int) Math.round(s.ratio() * available);
        if (minFirst + minSecond <= available) {
            firstSize = Math.clamp(firstSize, minFirst, available - minSecond);
        } else {
            firstSize = Math.clamp(firstSize, 0, available);
        }
        int secondSize = available - firstSize;
        PixelRect a;
        PixelRect handle;
        PixelRect b;
        if (horizontal) {
            a = new PixelRect(r.x(), r.y(), firstSize, r.height());
            handle = new PixelRect(r.x() + firstSize, r.y(), thickness, r.height());
            b = new PixelRect(r.x() + firstSize + thickness, r.y(), secondSize, r.height());
        } else {
            a = new PixelRect(r.x(), r.y(), r.width(), firstSize);
            handle = new PixelRect(r.x(), r.y() + firstSize, r.width(), thickness);
            b = new PixelRect(r.x(), r.y() + firstSize + thickness, r.width(), secondSize);
        }
        splitters.put(s.id(), handle);
        place(s.first(), a, wells, splitters, splits);
        place(s.second(), b, wells, splitters, splits);
    }

    private static DockNode findIn(DockNode node, String id) {
        if (node.id().equals(id)) {
            return node;
        }
        if (node instanceof SplitNode s) {
            DockNode hit = findIn(s.first(), id);
            return hit != null ? hit : findIn(s.second(), id);
        }
        return null;
    }

    private static SplitNode parentOf(DockNode node, DockNode child) {
        if (node instanceof SplitNode s) {
            if (s.first() == child || s.second() == child) {
                return s;
            }
            SplitNode hit = parentOf(s.first(), child);
            return hit != null ? hit : parentOf(s.second(), child);
        }
        return null;
    }

    private static void collectWells(DockNode node, List<TabWellNode> out) {
        if (node instanceof SplitNode s) {
            collectWells(s.first(), out);
            collectWells(s.second(), out);
        } else {
            out.add((TabWellNode) node);
        }
    }

    private String newId(String prefix) {
        String id;
        do {
            id = prefix + "-" + (++idCounter);
        } while (findIn(root, id) != null);
        return id;
    }

    private void validateIds() {
        Set<String> seen = new HashSet<>();
        Set<String> panels = new HashSet<>();
        List<DockNode> stack = new ArrayList<>(List.of(root));
        while (!stack.isEmpty()) {
            DockNode n = stack.remove(stack.size() - 1);
            if (!seen.add(n.id())) {
                throw new IllegalArgumentException("Doppelte Knoten-ID " + n.id());
            }
            if (n instanceof SplitNode s) {
                stack.add(s.first());
                stack.add(s.second());
            } else {
                for (String p : ((TabWellNode) n).tabs()) {
                    if (!panels.add(p)) {
                        throw new IllegalArgumentException("Panel mehrfach angedockt: " + p);
                    }
                }
            }
        }
    }
}
