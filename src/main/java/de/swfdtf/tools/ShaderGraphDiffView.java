package de.swfdtf.tools;

import de.swfdtf.tools.ShaderGraphDocument.Link;
import de.swfdtf.tools.ShaderGraphDocument.Node;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Visueller Diff zwischen zwei Revisionen eines {@link ShaderGraphDocument} ({@code .kagshader}) für die
 * Versionskontrolle ({@code #4770}).
 *
 * <p>Vergleicht Knoten nach ID (Typ, Ausgangstyp, Eingangsports, Konstantenwerte) sowie Verbindungen zwischen
 * Basis- und Zielrevision, ordnet jedem Element eine {@link ChangeKind} inklusive Studio-Markierungsfarbe zu
 * und exportiert eine kompakte Text- und JSON-Zusammenfassung.</p>
 */
public final class ShaderGraphDiffView {

    /** Änderungskategorie eines Knotens oder einer Verbindung mit zugehöriger Studio-Markierungsfarbe. */
    public enum ChangeKind {
        /** Unverändert zwischen Basis- und Zielrevision. */
        UNCHANGED("#7A828E"),
        /** In der Zielrevision neu hinzugefügt. */
        ADDED("#2EA043"),
        /** Gegenüber der Basisrevision entfernt. */
        REMOVED("#F85149"),
        /** Knoten-Eigenschaften (Typ, Ports oder Werte) geändert. */
        MODIFIED("#D29922");

        private final String hexColor;

        ChangeKind(String hexColor) {
            this.hexColor = hexColor;
        }

        /**
         * Liefert die zugeordnete Hex-Markierungsfarbe für die Diff-Ansicht.
         *
         * @return Hex-Farbcode (z. B. {@code "#D29922"})
         */
        public String hexColor() {
            return hexColor;
        }
    }

    /**
     * Diff-Eintrag eines einzelnen Knotens.
     *
     * @param nodeId        Knoten-ID
     * @param change        Änderungsart
     * @param before        Knoten in der Basisrevision (oder {@code null} bei {@link ChangeKind#ADDED})
     * @param after         Knoten in der Zielrevision (oder {@code null} bei {@link ChangeKind#REMOVED})
     * @param changedFields Liste geänderter Felder bei {@link ChangeKind#MODIFIED} (sonst leer)
     */
    public record NodeDiff(
            int nodeId,
            ChangeKind change,
            Node before,
            Node after,
            List<String> changedFields
    ) {
        /** Validiert Änderungsart und kopiert die Feldliste defensiv. */
        public NodeDiff {
            Objects.requireNonNull(change, "change");
            changedFields = List.copyOf(Objects.requireNonNull(changedFields, "changedFields"));
        }

        /**
         * Liefert die Markierungsfarbe dieses Knoten-Diffs.
         *
         * @return Hex-Farbcode
         */
        public String highlightColor() {
            return change.hexColor();
        }
    }

    /**
     * Diff-Eintrag einer einzelnen Verbindung.
     *
     * @param link   Verbindung
     * @param change Änderungsart ({@link ChangeKind#UNCHANGED}, {@link ChangeKind#ADDED} oder
     *               {@link ChangeKind#REMOVED})
     */
    public record LinkDiff(Link link, ChangeKind change) {
        /** Validiert Pflichtfelder. */
        public LinkDiff {
            Objects.requireNonNull(link, "link");
            Objects.requireNonNull(change, "change");
        }

        /**
         * Liefert die Markierungsfarbe dieser Kante.
         *
         * @return Hex-Farbcode
         */
        public String highlightColor() {
            return change.hexColor();
        }
    }

    private final List<NodeDiff> nodeDiffs;
    private final List<LinkDiff> linkDiffs;

    private ShaderGraphDiffView(List<NodeDiff> nodeDiffs, List<LinkDiff> linkDiffs) {
        this.nodeDiffs = List.copyOf(nodeDiffs);
        this.linkDiffs = List.copyOf(linkDiffs);
    }

    /**
     * Berechnet den strukturellen Diff zwischen zwei Revisionen eines Shader-Graphen.
     *
     * @param base    ältere Basisrevision
     * @param revised neuere Zielrevision
     * @return Diff-Ansicht mit farbig markierten Knoten und Kanten
     */
    public static ShaderGraphDiffView diff(ShaderGraphDocument base, ShaderGraphDocument revised) {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(revised, "revised");

        Map<Integer, Node> baseNodes = new LinkedHashMap<>();
        for (Node n : base.nodes()) {
            baseNodes.put(n.id(), n);
        }
        Map<Integer, Node> revisedNodes = new LinkedHashMap<>();
        for (Node n : revised.nodes()) {
            revisedNodes.put(n.id(), n);
        }

        Set<Integer> allIds = new TreeSet<>();
        allIds.addAll(baseNodes.keySet());
        allIds.addAll(revisedNodes.keySet());

        List<NodeDiff> nodes = new ArrayList<>(allIds.size());
        for (int id : allIds) {
            Node b = baseNodes.get(id);
            Node r = revisedNodes.get(id);
            if (b == null) {
                nodes.add(new NodeDiff(id, ChangeKind.ADDED, null, r, List.of()));
            } else if (r == null) {
                nodes.add(new NodeDiff(id, ChangeKind.REMOVED, b, null, List.of()));
            } else {
                List<String> fields = compareNodeFields(b, r);
                ChangeKind kind = fields.isEmpty() ? ChangeKind.UNCHANGED : ChangeKind.MODIFIED;
                nodes.add(new NodeDiff(id, kind, b, r, fields));
            }
        }

        Set<Link> baseLinks = new LinkedHashSet<>(base.links());
        Set<Link> revisedLinks = new LinkedHashSet<>(revised.links());
        List<LinkDiff> links = new ArrayList<>();
        for (Link link : baseLinks) {
            if (revisedLinks.contains(link)) {
                links.add(new LinkDiff(link, ChangeKind.UNCHANGED));
            } else {
                links.add(new LinkDiff(link, ChangeKind.REMOVED));
            }
        }
        for (Link link : revisedLinks) {
            if (!baseLinks.contains(link)) {
                links.add(new LinkDiff(link, ChangeKind.ADDED));
            }
        }

        return new ShaderGraphDiffView(nodes, links);
    }

    /**
     * Liefert alle Knoten-Diffs (inklusive unveränderter Knoten) sortiert nach ID.
     *
     * @return unveränderliche Liste
     */
    public List<NodeDiff> nodeDiffs() {
        return nodeDiffs;
    }

    /**
     * Liefert ausschließlich die markierten (hinzugefügten, entfernten oder geänderten) Knoten.
     *
     * @return geänderte Knoten-Diffs
     */
    public List<NodeDiff> changedNodes() {
        List<NodeDiff> changed = new ArrayList<>();
        for (NodeDiff nd : nodeDiffs) {
            if (nd.change() != ChangeKind.UNCHANGED) {
                changed.add(nd);
            }
        }
        return List.copyOf(changed);
    }

    /**
     * Liefert alle Kanten-Diffs.
     *
     * @return unveränderliche Liste
     */
    public List<LinkDiff> linkDiffs() {
        return linkDiffs;
    }

    /**
     * Liefert ausschließlich hinzugefügte oder entfernte Kanten.
     *
     * @return geänderte Kanten-Diffs
     */
    public List<LinkDiff> changedLinks() {
        List<LinkDiff> changed = new ArrayList<>();
        for (LinkDiff ld : linkDiffs) {
            if (ld.change() != ChangeKind.UNCHANGED) {
                changed.add(ld);
            }
        }
        return List.copyOf(changed);
    }

    /**
     * Meldet, ob zwischen den beiden Revisionen mindestens ein Knoten oder eine Kante geändert wurde.
     *
     * @return {@code true} bei Unterschieden
     */
    public boolean hasChanges() {
        return !changedNodes().isEmpty() || !changedLinks().isEmpty();
    }

    /**
     * Formatiert die Diff-Zusammenfassung lesbar mit Farbcodes und geänderten Feldern.
     *
     * @return Textzusammenfassung
     */
    public String toSummaryText() {
        StringBuilder sb = new StringBuilder(256);
        sb.append("ShaderGraphDiff (geänderte Knoten=").append(changedNodes().size())
                .append(", geänderte Kanten=").append(changedLinks().size()).append(")\n");
        for (NodeDiff nd : changedNodes()) {
            sb.append("  [").append(nd.change()).append(' ').append(nd.highlightColor())
                    .append("] node#").append(nd.nodeId());
            if (!nd.changedFields().isEmpty()) {
                sb.append(" fields=").append(nd.changedFields());
            }
            sb.append('\n');
        }
        for (LinkDiff ld : changedLinks()) {
            Link l = ld.link();
            sb.append("  [").append(ld.change()).append(' ').append(ld.highlightColor())
                    .append("] link ").append(l.from()).append(" -> ")
                    .append(l.to()).append(':').append(l.input()).append('\n');
        }
        return sb.toString();
    }

    private static List<String> compareNodeFields(Node base, Node revised) {
        List<String> fields = new ArrayList<>();
        if (!base.kind().equals(revised.kind())) {
            fields.add("kind");
        }
        if (base.output() != revised.output()) {
            fields.add("output");
        }
        if (!base.inputs().equals(revised.inputs())) {
            fields.add("inputs");
        }
        if (!base.values().equals(revised.values())) {
            fields.add("values");
        }
        return fields;
    }
}
