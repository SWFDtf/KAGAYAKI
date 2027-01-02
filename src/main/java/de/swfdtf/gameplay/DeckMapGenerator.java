package de.swfdtf.gameplay;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Prozeduraler Node-Map-Generator für {@code CARD_DECKBUILDER} ({@code #3067}): erzeugt verzweigte, kreuzungsfreie
 * gerichtete Pfadkarten (DAG) mit Kampf-, Elite-, Lagerfeuer-, Ereignis- und Schatzknoten sowie garantierter
 * Erreichbarkeit des Boss-Knotens von jedem Start- und Zwischenknoten. Alle platzierten Knoten erfüllen sowohl
 * geometrische Mindestabstände als auch Pfad-Mindestabstände für Elite- und Lagerfeuerknoten.
 */
public final class DeckMapGenerator {

    /** Knotenart auf der Deckbuilder-Pfadkarte. */
    public enum NodeType {
        /** Reguläre Gegnerbegegnung. */
        COMBAT,
        /** Starke Elite-Begegnung. */
        ELITE,
        /** Lagerfeuer zum Heilen oder Karten-Upgrade. */
        CAMPFIRE,
        /** Zufalls- oder Story-Ereignis. */
        EVENT,
        /** Schatztruhe (z. B. Relikt oder Gold). */
        TREASURE,
        /** Bosskampf am Gipfel der Karte. */
        BOSS
    }

    /**
     * Konfigurationsparameter der Kartengenerierung und Validierung.
     *
     * @param floors             Anzahl Stockwerke vor dem Boss ({@code >= 5})
     * @param columns            Anzahl Spalten/Spuren je Stockwerk ({@code >= 3})
     * @param pathCount          Anzahl generierter Startpfade ({@code >= 2})
     * @param minEliteFloor      frühestes Stockwerk für {@link NodeType#ELITE} ({@code >= 1})
     * @param minEliteSpacing    Mindestabstand in Stockwerken zwischen zwei Elites auf demselben Pfad ({@code >= 2})
     * @param minCampfireSpacing Mindestabstand in Stockwerken zwischen zwei Lagerfeuern ({@code >= 2})
     * @param cellWidth          horizontaler Zellenabstand in Pixeln ({@code > 0})
     * @param cellHeight         vertikaler Zellenabstand in Pixeln ({@code > 0})
     * @param maxJitter          maximale zufällige Positionsabweichung je Achse ({@code >= 0})
     * @param minNodeDistance    garantierter euklidischer Mindestabstand zwischen beliebigen zwei Knoten
     */
    public record Config(
            int floors,
            int columns,
            int pathCount,
            int minEliteFloor,
            int minEliteSpacing,
            int minCampfireSpacing,
            double cellWidth,
            double cellHeight,
            double maxJitter,
            double minNodeDistance
    ) {
        /** Prüft die Konfigurationsgrenzen. */
        public Config {
            if (floors < 5 || columns < 3 || pathCount < 2) {
                throw new IllegalArgumentException("floors>=5, columns>=3, pathCount>=2 erforderlich");
            }
            if (minEliteFloor < 1 || minEliteFloor >= floors - 1) {
                throw new IllegalArgumentException("Ungültiges minEliteFloor: " + minEliteFloor);
            }
            if (minEliteSpacing < 2 || minCampfireSpacing < 2) {
                throw new IllegalArgumentException("Mindestabstand für Elite/Campfire muss >= 2 sein");
            }
            if (!(cellWidth > 0.0) || !(cellHeight > 0.0) || maxJitter < 0.0 || !(minNodeDistance > 0.0)) {
                throw new IllegalArgumentException("Ungültige Geometrie-Parameter");
            }
            double guaranteedGap = Math.min(cellWidth, cellHeight) - 2.0 * maxJitter;
            if (guaranteedGap < minNodeDistance) {
                throw new IllegalArgumentException("Zellabstand minus 2*maxJitter (" + guaranteedGap
                        + ") unterschreitet minNodeDistance (" + minNodeDistance + ")");
            }
        }

        /**
         * Standardkonfiguration für 8 Stockwerke, 5 Spuren, 4 Pfade und garantierten Mindestabstand von 80 px.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(8, 5, 4, 2, 2, 2, 180.0, 140.0, 20.0, 80.0);
        }
    }

    /**
     * Einzelner Knoten der generierten Pfadkarte.
     *
     * @param id      eindeutige Knoten-ID
     * @param floor   Stockwerk ({@code 0..floors}; Boss liegt auf {@code floors})
     * @param column  Spalte ({@code 0..columns-1})
     * @param type    Knotenart
     * @param x       Welt-/Karten-X-Koordinate
     * @param y       Welt-/Karten-Y-Koordinate
     * @param nextIds ausgehende Nachfolger-IDs auf {@code floor + 1}
     */
    public record MapNode(
            String id,
            int floor,
            int column,
            NodeType type,
            double x,
            double y,
            List<String> nextIds
    ) {
        /** Kopiert Nachfolgerliste unveränderlich. */
        public MapNode {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(type, "type");
            nextIds = List.copyOf(Objects.requireNonNull(nextIds, "nextIds"));
        }
    }

    /**
     * Generierte Deckbuilder-Pfadkarte.
     *
     * @param seed         verwendeter Zufalls-Seed
     * @param floors       Anzahl regulärer Stockwerke vor dem Boss
     * @param columns      Spaltenzahl
     * @param nodes        alle Knoten in stabiler Reihenfolge
     * @param startNodeIds Startknoten auf Stockwerk 0
     * @param bossNodeId   ID des Boss-Knotens
     */
    public record DeckMap(
            long seed,
            int floors,
            int columns,
            List<MapNode> nodes,
            List<String> startNodeIds,
            String bossNodeId
    ) {
        /** Kopiert alle Listen unveränderlich. */
        public DeckMap {
            nodes = List.copyOf(Objects.requireNonNull(nodes, "nodes"));
            startNodeIds = List.copyOf(Objects.requireNonNull(startNodeIds, "startNodeIds"));
            Objects.requireNonNull(bossNodeId, "bossNodeId");
        }

        /**
         * Sucht einen Knoten anhand seiner ID.
         *
         * @param id Knoten-ID
         * @return Knoten
         * @throws IllegalArgumentException bei unbekannter ID
         */
        public MapNode node(String id) {
            for (MapNode node : nodes) {
                if (node.id().equals(id)) {
                    return node;
                }
            }
            throw new IllegalArgumentException("Unbekannter Kartenknoten: " + id);
        }

        /**
         * Liefert alle Knoten eines Stockwerks.
         *
         * @param floor Stockwerk ({@code 0..floors})
         * @return Knoten dieses Stockwerks
         */
        public List<MapNode> nodesOnFloor(int floor) {
            List<MapNode> out = new ArrayList<>();
            for (MapNode node : nodes) {
                if (node.floor() == floor) {
                    out.add(node);
                }
            }
            return List.copyOf(out);
        }
    }

    /**
     * Ergebnis der Graph-Konnektivitäts- und Mindestabstands-Prüfung.
     *
     * @param valid             {@code true}, wenn alle Invarianten erfüllt sind
     * @param minObservedDist   kleinster gemessener euklidischer Abstand zweier Knoten
     * @param violations        Liste etwaiger Verstöße (leer bei Erfolg)
     */
    public record ValidationResult(boolean valid, double minObservedDist, List<String> violations) {
        /** Kopiert Verstoßliste unveränderlich. */
        public ValidationResult {
            violations = List.copyOf(violations);
        }
    }

    private final Config config;

    /** Erzeugt einen Generator mit Standardkonfiguration. */
    public DeckMapGenerator() {
        this(Config.defaults());
    }

    /**
     * Erzeugt einen Generator mit eigener Konfiguration.
     *
     * @param config Kartengenerierungs-Konfiguration
     */
    public DeckMapGenerator(Config config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Liefert die aktive Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    /**
     * Generiert eine deterministische, verzweigte Deckbuilder-Pfadkarte für den angegebenen {@code seed}.
     *
     * @param seed Zufalls-Seed
     * @return generierte Pfadkarte
     */
    public DeckMap generate(long seed) {
        SeededRandom rng = SeededRandom.derive(seed, "deck-map-gen");
        int floors = config.floors();
        int cols = config.columns();
        int treasureFloor = floors / 2;

        // 1. Verzweigte, kreuzungsfreie Pfade von Stockwerk 0 bis Stockwerk floors - 1 erzeugen
        Map<String, Set<String>> edges = new LinkedHashMap<>();
        boolean[][] occupied = new boolean[floors][cols];
        // edgeGrid[f][c] speichert Zielspalten auf f+1 zur Kreuzungsprüfung
        List<List<Set<Integer>>> edgeTargets = new ArrayList<>(floors);
        for (int f = 0; f < floors; f++) {
            List<Set<Integer>> row = new ArrayList<>(cols);
            for (int c = 0; c < cols; c++) {
                row.add(new LinkedHashSet<>());
            }
            edgeTargets.add(row);
        }

        int[] startCols = pickStartColumns(rng, cols, config.pathCount());
        for (int p = 0; p < startCols.length; p++) {
            int col = startCols[p];
            occupied[0][col] = true;
            for (int f = 0; f < floors - 1; f++) {
                int nextCol = chooseNextColumn(rng, f, col, cols, edgeTargets.get(f));
                occupied[f + 1][nextCol] = true;
                edgeTargets.get(f).get(col).add(nextCol);
                edges.computeIfAbsent(nodeId(f, col), k -> new LinkedHashSet<>()).add(nodeId(f + 1, nextCol));
                col = nextCol;
            }
        }

        // Mindestens eine Verzweigung garantieren, falls mehrere Pfade zufällig vollständig zusammenfielen
        ensureBranching(rng, floors, cols, occupied, edgeTargets, edges);

        String bossId = "boss";
        for (int c = 0; c < cols; c++) {
            if (occupied[floors - 1][c]) {
                edges.computeIfAbsent(nodeId(floors - 1, c), k -> new LinkedHashSet<>()).add(bossId);
            }
        }
        edges.put(bossId, new LinkedHashSet<>());

        // Vorgänger-Map für Pfad-Mindestabstände aufbauen
        Map<String, Set<String>> incoming = new LinkedHashMap<>();
        for (String id : edges.keySet()) {
            incoming.put(id, new LinkedHashSet<>());
        }
        for (Map.Entry<String, Set<String>> e : edges.entrySet()) {
            for (String next : e.getValue()) {
                incoming.computeIfAbsent(next, k -> new LinkedHashSet<>()).add(e.getKey());
            }
        }

        // 2. Knotentypen unter strikter Einhaltung aller Abstandsregeln vergeben
        Map<String, NodeType> types = new LinkedHashMap<>();
        for (int f = 0; f < floors; f++) {
            for (int c = 0; c < cols; c++) {
                if (!occupied[f][c]) {
                    continue;
                }
                String id = nodeId(f, c);
                NodeType type = pickNodeType(rng, f, floors, treasureFloor, id, incoming, types);
                types.put(id, type);
            }
        }
        types.put(bossId, NodeType.BOSS);

        // Garantieren, dass jeder erforderliche Knotentyp mindestens einmal vorkommt
        ensureTypePresent(NodeType.ELITE, floors, cols, treasureFloor, occupied, incoming, edges, types);
        ensureTypePresent(NodeType.EVENT, floors, cols, treasureFloor, occupied, incoming, edges, types);
        ensureTypePresent(NodeType.CAMPFIRE, floors, cols, treasureFloor, occupied, incoming, edges, types);

        // 3. Geometrische Koordinaten mit garantiertem Mindestabstand platzieren
        List<MapNode> nodes = new ArrayList<>();
        List<String> startIds = new ArrayList<>();
        for (int f = 0; f < floors; f++) {
            for (int c = 0; c < cols; c++) {
                if (!occupied[f][c]) {
                    continue;
                }
                String id = nodeId(f, c);
                double jitterX = randomJitter(rng, config.maxJitter());
                double jitterY = randomJitter(rng, config.maxJitter());
                double x = (c + 0.5) * config.cellWidth() + jitterX;
                double y = (f + 0.5) * config.cellHeight() + jitterY;
                List<String> nextList = new ArrayList<>(edges.getOrDefault(id, Set.of()));
                Collections.sort(nextList);
                nodes.add(new MapNode(id, f, c, types.get(id), x, y, nextList));
                if (f == 0) {
                    startIds.add(id);
                }
            }
        }
        double bossX = (cols * 0.5) * config.cellWidth();
        double bossY = (floors + 0.5) * config.cellHeight();
        nodes.add(new MapNode(bossId, floors, cols / 2, NodeType.BOSS, bossX, bossY, List.of()));

        return new DeckMap(seed, floors, cols, nodes, startIds, bossId);
    }

    /**
     * Prüft eine generierte Karte vollständig auf Graph-Konnektivität, Boss-Erreichbarkeit, Knotentyp-Abdeckung,
     * Pfad-Mindestabstände und euklidische Mindestabstände zwischen allen Knoten.
     *
     * @param map    zu prüfende Karte
     * @param config erwartete Konfigurationsregeln
     * @return Prüfergebnis
     */
    public static ValidationResult validate(DeckMap map, Config config) {
        Objects.requireNonNull(map, "map");
        Objects.requireNonNull(config, "config");
        List<String> violations = new ArrayList<>();

        Map<String, MapNode> byId = new LinkedHashMap<>();
        for (MapNode node : map.nodes()) {
            byId.put(node.id(), node);
        }
        if (map.startNodeIds().isEmpty()) {
            violations.add("Keine Startknoten vorhanden");
        }
        if (!byId.containsKey(map.bossNodeId())) {
            violations.add("Boss-Knoten fehlt: " + map.bossNodeId());
        }

        // Vorwärts-Erreichbarkeit ab Startknoten
        Set<String> forwardReachable = new LinkedHashSet<>();
        Deque<String> queue = new ArrayDeque<>(map.startNodeIds());
        forwardReachable.addAll(map.startNodeIds());
        while (!queue.isEmpty()) {
            String cur = queue.poll();
            MapNode node = byId.get(cur);
            if (node == null) {
                violations.add("Unbekannter Knoten in Kante: " + cur);
                continue;
            }
            for (String next : node.nextIds()) {
                MapNode target = byId.get(next);
                if (target == null) {
                    violations.add("Kante zeigt auf unbekannten Knoten: " + cur + " -> " + next);
                } else if (target.floor() != node.floor() + 1) {
                    violations.add("Kante verletzt Stockwerksfolge: " + cur + " -> " + next);
                } else if (forwardReachable.add(next)) {
                    queue.add(next);
                }
            }
        }
        for (MapNode node : map.nodes()) {
            if (!forwardReachable.contains(node.id())) {
                violations.add("Unerreichbarer Knoten: " + node.id());
            }
        }

        // Rückwärts-Erreichbarkeit zum Boss von jedem Knoten
        Map<String, List<String>> reverse = new LinkedHashMap<>();
        for (MapNode node : map.nodes()) {
            for (String next : node.nextIds()) {
                reverse.computeIfAbsent(next, k -> new ArrayList<>()).add(node.id());
            }
        }
        Set<String> canReachBoss = new LinkedHashSet<>();
        if (byId.containsKey(map.bossNodeId())) {
            Deque<String> revQ = new ArrayDeque<>();
            canReachBoss.add(map.bossNodeId());
            revQ.add(map.bossNodeId());
            while (!revQ.isEmpty()) {
                String cur = revQ.poll();
                for (String prev : reverse.getOrDefault(cur, List.of())) {
                    if (canReachBoss.add(prev)) {
                        revQ.add(prev);
                    }
                }
            }
        }
        for (MapNode node : map.nodes()) {
            if (!canReachBoss.contains(node.id())) {
                violations.add("Knoten erreicht den Boss nicht: " + node.id());
            }
        }

        // Alle Knotenarten vorhanden
        Set<NodeType> present = EnumSet.noneOf(NodeType.class);
        for (MapNode node : map.nodes()) {
            present.add(node.type());
        }
        for (NodeType required : NodeType.values()) {
            if (!present.contains(required)) {
                violations.add("Knotentyp fehlt auf der Karte: " + required);
            }
        }

        // Pfad-Mindestabstände für ELITE und CAMPFIRE
        for (MapNode node : map.nodes()) {
            if (node.type() == NodeType.ELITE && node.floor() < config.minEliteFloor()) {
                violations.add("ELITE zu früh auf Stockwerk " + node.floor() + ": " + node.id());
            }
            if (node.type() == NodeType.ELITE
                    && hasAncestorOfTypeWithin(node.id(), NodeType.ELITE, config.minEliteSpacing() - 1,
                            byId, reverse)) {
                violations.add("ELITE-Mindestabstand verletzt bei " + node.id());
            }
            if (node.type() == NodeType.CAMPFIRE
                    && hasAncestorOfTypeWithin(node.id(), NodeType.CAMPFIRE, config.minCampfireSpacing() - 1,
                            byId, reverse)) {
                violations.add("CAMPFIRE-Mindestabstand verletzt bei " + node.id());
            }
        }

        // Geometrischer Mindestabstand zwischen beliebigen zwei Knoten
        double minDist = Double.POSITIVE_INFINITY;
        List<MapNode> all = map.nodes();
        for (int i = 0; i < all.size(); i++) {
            MapNode a = all.get(i);
            for (int j = i + 1; j < all.size(); j++) {
                MapNode b = all.get(j);
                double dist = Math.hypot(b.x() - a.x(), b.y() - a.y());
                if (dist < minDist) {
                    minDist = dist;
                }
                if (dist + 1e-9 < config.minNodeDistance()) {
                    violations.add("Mindestabstand unterschritten zwischen " + a.id() + " und " + b.id()
                            + ": " + dist);
                }
            }
        }
        if (!Double.isFinite(minDist)) {
            minDist = 0.0;
        }
        return new ValidationResult(violations.isEmpty(), minDist, violations);
    }

    private static int[] pickStartColumns(SeededRandom rng, int cols, int pathCount) {
        int[] starts = new int[pathCount];
        int first = rng.nextInt(cols);
        int second = (first + 1 + rng.nextInt(cols - 1)) % cols;
        starts[0] = first;
        starts[1] = second;
        for (int i = 2; i < pathCount; i++) {
            starts[i] = rng.nextInt(cols);
        }
        return starts;
    }

    private static int chooseNextColumn(
            SeededRandom rng,
            int floor,
            int col,
            int cols,
            List<Set<Integer>> floorEdges
    ) {
        int minAllowed = Math.max(0, col - 1);
        int maxAllowed = Math.min(cols - 1, col + 1);
        // Kreuzungsfreiheit: kein linker Nachbar darf rechts von unserem Ziel landen, kein rechter links davon
        for (int c = 0; c < col; c++) {
            for (int target : floorEdges.get(c)) {
                minAllowed = Math.max(minAllowed, target);
            }
        }
        for (int c = col + 1; c < cols; c++) {
            for (int target : floorEdges.get(c)) {
                maxAllowed = Math.min(maxAllowed, target);
            }
        }
        if (minAllowed > maxAllowed) {
            return col;
        }
        return minAllowed + rng.nextInt(maxAllowed - minAllowed + 1);
    }

    private static void ensureBranching(
            SeededRandom rng,
            int floors,
            int cols,
            boolean[][] occupied,
            List<List<Set<Integer>>> edgeTargets,
            Map<String, Set<String>> edges
    ) {
        for (Set<String> next : edges.values()) {
            if (next.size() >= 2) {
                return;
            }
        }
        for (int f = 0; f < floors - 1; f++) {
            for (int c = 0; c < cols; c++) {
                if (!occupied[f][c]) {
                    continue;
                }
                int alt = c + 1 < cols ? c + 1 : c - 1;
                if (alt >= 0 && alt < cols && occupied[f + 1][alt] && !edgeTargets.get(f).get(c).contains(alt)) {
                    boolean crosses = false;
                    for (int other = 0; other < cols; other++) {
                        if (other == c) {
                            continue;
                        }
                        for (int otherTarget : edgeTargets.get(f).get(other)) {
                            if ((other < c && otherTarget > alt) || (other > c && otherTarget < alt)) {
                                crosses = true;
                                break;
                            }
                        }
                    }
                    if (!crosses) {
                        edgeTargets.get(f).get(c).add(alt);
                        edges.computeIfAbsent(nodeId(f, c), k -> new LinkedHashSet<>()).add(nodeId(f + 1, alt));
                        return;
                    }
                }
            }
        }
    }

    private NodeType pickNodeType(
            SeededRandom rng,
            int floor,
            int floors,
            int treasureFloor,
            String id,
            Map<String, Set<String>> incoming,
            Map<String, NodeType> types
    ) {
        if (floor == 0) {
            return NodeType.COMBAT;
        }
        if (floor == treasureFloor) {
            return NodeType.TREASURE;
        }
        if (floor == floors - 1) {
            return NodeType.CAMPFIRE;
        }
        boolean eliteAllowed = floor >= config.minEliteFloor()
                && !hasAncestorType(id, NodeType.ELITE, config.minEliteSpacing() - 1, incoming, types);
        boolean campfireAllowed = floor <= floors - 1 - config.minCampfireSpacing()
                && !hasAncestorType(id, NodeType.CAMPFIRE, config.minCampfireSpacing() - 1, incoming, types);

        int roll = rng.nextInt(100);
        if (roll < 22 && eliteAllowed) {
            return NodeType.ELITE;
        }
        if (roll < 42 && campfireAllowed) {
            return NodeType.CAMPFIRE;
        }
        if (roll < 68) {
            return NodeType.EVENT;
        }
        return NodeType.COMBAT;
    }

    private void ensureTypePresent(
            NodeType desired,
            int floors,
            int cols,
            int treasureFloor,
            boolean[][] occupied,
            Map<String, Set<String>> incoming,
            Map<String, Set<String>> outgoing,
            Map<String, NodeType> types
    ) {
        if (types.containsValue(desired)) {
            return;
        }
        // Pass 1: bevorzugter Austausch eines COMBAT-Knotens
        if (tryAssignMissingType(desired, floors, cols, treasureFloor, occupied, incoming, outgoing, types, true)) {
            return;
        }
        // Pass 2 (Fallback): Austausch eines mehrfach vorhandenen Knotentyps unter Erhalt aller übrigen Typen
        tryAssignMissingType(desired, floors, cols, treasureFloor, occupied, incoming, outgoing, types, false);
    }

    private boolean tryAssignMissingType(
            NodeType desired,
            int floors,
            int cols,
            int treasureFloor,
            boolean[][] occupied,
            Map<String, Set<String>> incoming,
            Map<String, Set<String>> outgoing,
            Map<String, NodeType> types,
            boolean combatOnly
    ) {
        for (int f = 1; f < floors - 1; f++) {
            if (f == treasureFloor) {
                continue;
            }
            if (desired == NodeType.ELITE && f < config.minEliteFloor()) {
                continue;
            }
            if (desired == NodeType.CAMPFIRE && f > floors - 1 - config.minCampfireSpacing()) {
                continue;
            }
            for (int c = 0; c < cols; c++) {
                if (!occupied[f][c]) {
                    continue;
                }
                String id = nodeId(f, c);
                NodeType current = types.get(id);
                if (combatOnly) {
                    if (current != NodeType.COMBAT) {
                        continue;
                    }
                } else if (current == desired || countType(types, current) < 2) {
                    continue;
                }
                int spacing = desired == NodeType.ELITE ? config.minEliteSpacing()
                        : desired == NodeType.CAMPFIRE ? config.minCampfireSpacing() : 1;
                boolean conflict = spacing > 1
                        && (hasAncestorType(id, desired, spacing - 1, incoming, types)
                        || hasDescendantType(id, desired, spacing - 1, outgoing, types));
                if (!conflict) {
                    types.put(id, desired);
                    return true;
                }
            }
        }
        return false;
    }

    private static int countType(Map<String, NodeType> types, NodeType target) {
        int count = 0;
        for (NodeType type : types.values()) {
            if (type == target) {
                count++;
            }
        }
        return count;
    }

    private static boolean hasAncestorType(
            String nodeId,
            NodeType target,
            int maxDepth,
            Map<String, Set<String>> incoming,
            Map<String, NodeType> types
    ) {
        if (maxDepth <= 0) {
            return false;
        }
        Deque<String> frontier = new ArrayDeque<>();
        frontier.add(nodeId);
        for (int depth = 0; depth < maxDepth && !frontier.isEmpty(); depth++) {
            int size = frontier.size();
            for (int i = 0; i < size; i++) {
                String cur = frontier.poll();
                for (String prev : incoming.getOrDefault(cur, Set.of())) {
                    if (types.get(prev) == target) {
                        return true;
                    }
                    frontier.add(prev);
                }
            }
        }
        return false;
    }

    private static boolean hasDescendantType(
            String nodeId,
            NodeType target,
            int maxDepth,
            Map<String, Set<String>> outgoing,
            Map<String, NodeType> types
    ) {
        if (maxDepth <= 0) {
            return false;
        }
        Deque<String> frontier = new ArrayDeque<>();
        frontier.add(nodeId);
        for (int depth = 0; depth < maxDepth && !frontier.isEmpty(); depth++) {
            int size = frontier.size();
            for (int i = 0; i < size; i++) {
                String cur = frontier.poll();
                for (String next : outgoing.getOrDefault(cur, Set.of())) {
                    if (types.get(next) == target) {
                        return true;
                    }
                    frontier.add(next);
                }
            }
        }
        return false;
    }

    private static boolean hasAncestorOfTypeWithin(
            String nodeId,
            NodeType target,
            int maxDepth,
            Map<String, MapNode> byId,
            Map<String, List<String>> reverse
    ) {
        if (maxDepth <= 0) {
            return false;
        }
        Deque<String> frontier = new ArrayDeque<>();
        frontier.add(nodeId);
        for (int depth = 0; depth < maxDepth && !frontier.isEmpty(); depth++) {
            int size = frontier.size();
            for (int i = 0; i < size; i++) {
                String cur = frontier.poll();
                for (String prev : reverse.getOrDefault(cur, List.of())) {
                    MapNode prevNode = byId.get(prev);
                    if (prevNode != null && prevNode.type() == target) {
                        return true;
                    }
                    frontier.add(prev);
                }
            }
        }
        return false;
    }

    private static double randomJitter(SeededRandom rng, double maxJitter) {
        if (maxJitter <= 0.0) {
            return 0.0;
        }
        double unit = (rng.nextInt(2001) - 1000) / 1000.0;
        return unit * maxJitter;
    }

    private static String nodeId(int floor, int col) {
        return "f" + floor + "_c" + col;
    }
}
