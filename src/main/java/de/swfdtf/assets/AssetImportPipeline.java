package de.swfdtf.assets;

import de.swfdtf.assets.AssetDependencyGraph.Kind;
import de.swfdtf.assets.AssetDependencyGraph.Node;
import de.swfdtf.state.ContentHash;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Inkrementelle Importpipeline aus {@link ImportDatabase}, {@link AssetDependencyGraph} und registrierten
 * {@link AssetImporter}n ({@code #5622}, {@code #5624}, {@code #5625}).
 *
 * <p>{@link #reimportChanged(Collection)} vergleicht Quell-Hash, Einstellungs-Hash und Importer-Version der
 * gemeldeten Assets mit der Datenbank, invalidiert im Graphen nur die tatsächlich geänderten Knoten und arbeitet die
 * transitive Hülle topologisch ab. Ein abhängiger Import läuft nur, wenn sich eine seiner Eingaben wirklich
 * geändert hat (Early Cutoff: liefert ein Reimport bitidentische Artefakte, bleiben Abhängige unberührt). Alle
 * Datenbankänderungen eines Laufs landen in einem einzigen atomaren {@link ImportDatabase.Batch}; der Graph wird
 * erst nach erfolgreichem Commit aktualisiert. Artefakt-Bytes des letzten Laufs liegen über
 * {@link #latestResult(AssetGuid)} im Speicher; ihre Persistierung ist Sache des Aufrufers. Nicht thread-sicher.</p>
 */
public final class AssetImportPipeline {

    private final ImportDatabase database;
    private final AssetDependencyGraph graph;
    private final Function<AssetGuid, SourceAsset> sources;
    private final Map<String, AssetImporter> importers = new TreeMap<>();
    private final Map<AssetGuid, ImportResult> latest = new HashMap<>();
    private final List<AssetGuid> history = new ArrayList<>();
    private ArtifactCache artifactCache;
    private final List<Consumer<List<String>>> importListeners = new ArrayList<>();

    /**
     * Erstellt eine Pipeline.
     *
     * @param database Import-Datenbank
     * @param graph Abhängigkeitsgraph
     * @param sources liefert die aktuelle Quelle eines Assets (z. B. aus {@link AssetGuidIndex} + Dateisystem)
     */
    public AssetImportPipeline(ImportDatabase database, AssetDependencyGraph graph,
            Function<AssetGuid, SourceAsset> sources) {
        this.database = Objects.requireNonNull(database, "database");
        this.graph = Objects.requireNonNull(graph, "graph");
        this.sources = Objects.requireNonNull(sources, "sources");
    }

    /**
     * Registriert einen Importer unter seiner ID.
     *
     * @param importer Importer
     */
    public void registerImporter(AssetImporter importer) {
        importers.put(importer.id(), importer);
    }

    /**
     * Meldet nach jedem erfolgreich festgeschriebenen Lauf die Quellpfade der importierten Assets, z. B. an
     * Auto-Tag-Regeln ({@code #1251}).
     *
     * @param listener Empfänger
     */
    public void addImportListener(Consumer<List<String>> listener) {
        importListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Aktiviert den inhaltsadressierten Artefakt-Cache ({@code #5630}): Vor jedem Importerlauf wird der Cache
     * befragt, nach jedem echten Lauf wird das Ergebnis abgelegt.
     *
     * @param cache Cache oder {@code null} zum Deaktivieren
     */
    public void useArtifactCache(ArtifactCache cache) {
        this.artifactCache = cache;
    }

    /**
     * Importiert alle übergebenen Assets, deren Datenbankeintrag fehlt oder veraltet ist, in einem Batch.
     *
     * @param guids Assets
     * @return tatsächlich importierte Assets in Ausführungsreihenfolge
     * @throws IOException bei Datenbankfehlern
     */
    public List<AssetGuid> importAll(Collection<AssetGuid> guids) throws IOException {
        return reimportChanged(guids);
    }

    /**
     * Verarbeitet geänderte Quellen bzw. Einstellungen und importiert genau die betroffenen Assets neu.
     *
     * @param changed gemeldete (möglicherweise) geänderte Assets
     * @return neu importierte Assets in topologischer Reihenfolge
     * @throws IOException bei Datenbankfehlern (dann wurde nichts übernommen)
     */
    public List<AssetGuid> reimportChanged(Collection<AssetGuid> changed) throws IOException {
        Set<Node> roots = new TreeSet<>();
        for (AssetGuid guid : new TreeSet<>(changed)) {
            SourceAsset source = sources.apply(guid);
            AssetImporter importer = importerFor(source);
            Node importNode = Node.importOf(guid);
            if (!graph.contains(importNode)) {
                graph.addEdge(Node.source(guid), importNode);
                graph.addEdge(Node.settings(guid), importNode);
            }
            Optional<ImportRecord> record = database.get(guid);
            if (record.isEmpty() || !record.get().importerId().equals(importer.id())
                    || record.get().importerVersion() != importer.version()) {
                roots.add(importNode);
                continue;
            }
            if (!record.get().sourceHash().equals(ContentHash.of(source.bytes()))) {
                roots.add(Node.source(guid));
            }
            if (!record.get().settingsHash().equals(source.settings().hash())) {
                roots.add(Node.settings(guid));
            }
        }
        if (roots.isEmpty()) {
            return List.of();
        }

        Set<Node> changedNodes = new HashSet<>(roots);
        List<AssetGuid> reimported = new ArrayList<>();
        List<ImportResult> results = new ArrayList<>();
        ImportDatabase.Batch batch = database.begin();
        for (Node node : graph.invalidate(roots)) {
            if (node.kind() != Kind.IMPORT || !needsRun(node, changedNodes)) {
                continue;
            }
            AssetGuid guid = node.guid();
            SourceAsset source = sources.apply(guid);
            ImportResult result = runOrRestore(importerFor(source), guid, source);
            SortedMap<String, ContentHash> before = database.get(guid)
                    .map(ImportRecord::artifacts).orElse(Collections.emptySortedMap());
            SortedMap<String, ContentHash> after = result.artifactHashes();
            Set<String> names = new TreeSet<>(before.keySet());
            names.addAll(after.keySet());
            boolean outputsChanged = false;
            for (String name : names) {
                if (!Objects.equals(before.get(name), after.get(name))) {
                    changedNodes.add(Node.artifact(guid, name));
                    outputsChanged = true;
                }
            }
            if (outputsChanged || !dependencyInputs(guid).equals(dependencyNodes(result))) {
                changedNodes.add(node);
            }
            batch.put(result.toRecord(source.path()));
            results.add(result);
            reimported.add(guid);
        }
        batch.commit();
        for (ImportResult result : results) {
            applyToGraph(result);
            latest.put(result.guid(), result);
            history.add(result.guid());
        }
        if (!importListeners.isEmpty() && !reimported.isEmpty()) {
            List<String> paths = reimported.stream().map(guid -> sources.apply(guid).path()).toList();
            importListeners.forEach(listener -> listener.accept(paths));
        }
        return Collections.unmodifiableList(reimported);
    }

    private ImportResult runOrRestore(AssetImporter importer, AssetGuid guid, SourceAsset source)
            throws IOException {
        if (artifactCache == null) {
            return AssetImporter.execute(importer, guid, source.bytes(), source.settings());
        }
        Optional<ImportResult> cached = artifactCache.load(guid, importer.id(), importer.version(),
                ContentHash.of(source.bytes()), source.settings().hash());
        if (cached.isPresent()) {
            return cached.get();
        }
        ImportResult result = AssetImporter.execute(importer, guid, source.bytes(), source.settings());
        artifactCache.store(result);
        return result;
    }

    private boolean needsRun(Node importNode, Set<Node> changedNodes) {
        if (changedNodes.contains(importNode)) {
            return true;
        }
        for (Node input : graph.inputsOf(importNode)) {
            if (changedNodes.contains(input)) {
                return true;
            }
        }
        return false;
    }

    private Set<Node> dependencyInputs(AssetGuid guid) {
        Set<Node> out = new TreeSet<>();
        for (Node input : graph.inputsOf(Node.importOf(guid))) {
            if (input.kind() == Kind.IMPORT) {
                out.add(input);
            }
        }
        return out;
    }

    private static Set<Node> dependencyNodes(ImportResult result) {
        Set<Node> out = new TreeSet<>();
        for (AssetGuid dependency : result.dependencies()) {
            out.add(Node.importOf(dependency));
        }
        return out;
    }

    private void applyToGraph(ImportResult result) {
        AssetGuid guid = result.guid();
        Node importNode = Node.importOf(guid);
        List<Node> newInputs = new ArrayList<>();
        newInputs.add(Node.source(guid));
        newInputs.add(Node.settings(guid));
        newInputs.addAll(dependencyNodes(result));
        graph.replaceInputs(importNode, newInputs);
        for (Node dependent : graph.dependentsOf(importNode)) {
            if (dependent.kind() == Kind.ARTIFACT && dependent.guid().equals(guid)
                    && !result.artifactHashes().containsKey(dependent.name())) {
                graph.removeNode(dependent);
            }
        }
        for (String name : result.artifactHashes().keySet()) {
            graph.addEdge(importNode, Node.artifact(guid, name));
        }
    }

    private AssetImporter importerFor(SourceAsset source) {
        AssetImporter importer = importers.get(source.importerId());
        if (importer == null) {
            throw new IllegalStateException("Kein Importer registriert für '" + source.importerId() + "'");
        }
        return importer;
    }

    /**
     * Liefert das Ergebnis des letzten Imports eines Assets in dieser Sitzung.
     *
     * @param guid Asset
     * @return Ergebnis, falls in dieser Sitzung importiert
     */
    public Optional<ImportResult> latestResult(AssetGuid guid) {
        return Optional.ofNullable(latest.get(guid));
    }

    /**
     * Liefert alle Importausführungen dieser Sitzung in Reihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<AssetGuid> importHistory() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    /**
     * Liefert den Abhängigkeitsgraphen.
     *
     * @return Graph
     */
    public AssetDependencyGraph graph() {
        return graph;
    }
}
