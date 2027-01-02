package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.tools.ShaderGraphDocument.Link;
import de.swfdtf.tools.ShaderGraphDocument.Node;
import de.swfdtf.tools.ShaderGraphDocument.PortType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Wiederverwendbare Shader-Graph-Subgraphen ({@code .kagsubgraph}) und Material-Bibliothek mit automatischer
 * Aktualisierung aller referenzierenden Materialien ({@code #4672}).
 *
 * <p>Ein {@code ShaderSubgraph} kapselt einen inneren {@link ShaderGraphDocument}-Graphen mit benannten,
 * typisierten Eingängen ({@code subgraph_in}) und einem Ausgang ({@code subgraph_out}). Materialien binden
 * einen Subgraphen über {@code subgraph_call}-Knoten in der {@link Library}; jede Änderung eines Subgraphen
 * über {@link Library#updateSubgraph(ShaderSubgraph)} expandiert und aktualisiert automatisch sämtliche
 * referenzierenden Materialien.</p>
 */
public final class ShaderSubgraph {

    /** Formatkennung in {@code .kagsubgraph}-Dateien. */
    public static final String FORMAT = "kagsubgraph";
    /** Formatversion. */
    public static final int VERSION = 1;
    /** Knotentyp für einen Subgraph-Eingangsparameter im inneren Graphen. */
    public static final String KIND_INPUT = "subgraph_in";
    /** Knotentyp für den Subgraph-Ausgang im inneren Graphen. */
    public static final String KIND_OUTPUT = "subgraph_out";
    /** Knotentyp für einen Subgraph-Aufruf in einem Material-Graphen. */
    public static final String KIND_CALL = "subgraph_call";

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z][a-z0-9_]{0,31}");

    /**
     * Typisierte Port-Beschreibung eines Subgraphen.
     *
     * @param name eindeutiger Portname
     * @param type Datentyp des Ports
     */
    public record PortSpec(String name, PortType type) {
        /** Validiert Name und Porttyp. */
        public PortSpec {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(type, "type");
            if (name.isBlank()) {
                throw new IllegalArgumentException("Portname darf nicht leer sein");
            }
        }
    }

    /**
     * Kompiliertes Material innerhalb einer {@link Library}, das einen oder mehrere Subgraphen referenziert.
     *
     * @param name             Materialname
     * @param revision         fortlaufende Material-Revision (steigt bei jeder Subgraph-Aktualisierung)
     * @param templateBytes    kanonische Bytes des Material-Quellgraphen
     * @param callBindings     Zuordnung {@code callNodeId -> subgraphId}
     * @param expandedGraph    vollständig expandierter {@link ShaderGraphDocument} ohne Subgraph-Aufrufe
     * @param subgraphRevisions Revisionen aller eingebundenen Subgraphen zum Zeitpunkt der Expansion
     */
    public record MaterialEntry(
            String name,
            int revision,
            byte[] templateBytes,
            Map<Integer, String> callBindings,
            ShaderGraphDocument expandedGraph,
            Map<String, Integer> subgraphRevisions
    ) {
        /** Kopiert Sammlungen und Byte-Array defensiv. */
        public MaterialEntry {
            Objects.requireNonNull(name, "name");
            templateBytes = Objects.requireNonNull(templateBytes, "templateBytes").clone();
            callBindings = Collections.unmodifiableMap(new LinkedHashMap<>(
                    Objects.requireNonNull(callBindings, "callBindings")));
            Objects.requireNonNull(expandedGraph, "expandedGraph");
            subgraphRevisions = Collections.unmodifiableMap(new LinkedHashMap<>(
                    Objects.requireNonNull(subgraphRevisions, "subgraphRevisions")));
        }

        /**
         * Liefert eine defensive Kopie der kanonischen Quellgraph-Bytes.
         *
         * @return Bytes des Quellgraphen
         */
        @Override
        public byte[] templateBytes() {
            return templateBytes.clone();
        }
    }

    /**
     * Projektweite Subgraph- und Material-Bibliothek: verwaltet Subgraphen und propagiert Änderungen an alle
     * referenzierenden Materialien.
     */
    public static final class Library {

        private final Map<String, ShaderSubgraph> subgraphs = new LinkedHashMap<>();
        private final Map<String, MaterialEntry> materials = new LinkedHashMap<>();
        private final List<Consumer<MaterialEntry>> updateListeners = new ArrayList<>();

        /**
         * Erzeugt eine leere Subgraph-Bibliothek.
         */
        public Library() {
        }

        /**
         * Registriert einen Listener, der bei jeder automatischen Material-Aktualisierung aufgerufen wird.
         *
         * @param listener Callback mit dem aktualisierten Materialeintrag
         */
        public void addUpdateListener(Consumer<MaterialEntry> listener) {
            updateListeners.add(Objects.requireNonNull(listener, "listener"));
        }

        /**
         * Registriert einen neuen Subgraphen in der Bibliothek.
         *
         * @param subgraph Subgraph
         * @throws IllegalArgumentException wenn die ID bereits registriert ist
         */
        public void registerSubgraph(ShaderSubgraph subgraph) {
            Objects.requireNonNull(subgraph, "subgraph");
            if (subgraphs.containsKey(subgraph.id())) {
                throw new IllegalArgumentException("Subgraph bereits registriert: " + subgraph.id());
            }
            subgraphs.put(subgraph.id(), subgraph);
        }

        /**
         * Liefert einen registrierten Subgraphen.
         *
         * @param id Subgraph-ID
         * @return Subgraph oder {@code null}
         */
        public ShaderSubgraph subgraph(String id) {
            Objects.requireNonNull(id, "id");
            return subgraphs.get(id);
        }

        /**
         * Fügt ein Material hinzu, prüft alle Subgraph-Referenzen und expandiert den Graphen sofort.
         *
         * @param materialName Materialname
         * @param template     Material-Quellgraph mit {@code subgraph_call}-Knoten
         * @param callBindings Zuordnung {@code callNodeId -> subgraphId}
         * @return erstellter Materialeintrag
         * @throws IllegalArgumentException bei doppeltem Namen, unbekanntem Subgraphen oder Port-Konflikt
         */
        public MaterialEntry addMaterial(
                String materialName,
                ShaderGraphDocument template,
                Map<Integer, String> callBindings
        ) {
            Objects.requireNonNull(materialName, "materialName");
            Objects.requireNonNull(template, "template");
            Objects.requireNonNull(callBindings, "callBindings");
            if (materialName.isBlank()) {
                throw new IllegalArgumentException("Materialname darf nicht leer sein");
            }
            if (materials.containsKey(materialName)) {
                throw new IllegalArgumentException("Material bereits vorhanden: " + materialName);
            }
            byte[] templateBytes = template.toBytes();
            Map<String, Integer> revs = collectRevisions(callBindings);
            ShaderGraphDocument expanded = expandDocument(template, callBindings);
            MaterialEntry entry = new MaterialEntry(materialName, 1, templateBytes, callBindings, expanded, revs);
            materials.put(materialName, entry);
            return entry;
        }

        /**
         * Aktualisiert einen bestehenden Subgraphen und rekompiliert automatisch alle Materialien, die ihn
         * referenzieren.
         *
         * @param updated aktualisierte Subgraph-Version (muss gleiche ID haben)
         * @return Liste der Namen aller aktualisierten Materialien
         * @throws IllegalArgumentException wenn kein Subgraph mit dieser ID registriert ist
         */
        public List<String> updateSubgraph(ShaderSubgraph updated) {
            Objects.requireNonNull(updated, "updated");
            ShaderSubgraph previous = subgraphs.get(updated.id());
            if (previous == null) {
                throw new IllegalArgumentException("Unbekannter Subgraph: " + updated.id());
            }
            ShaderSubgraph stored = updated.revision() > previous.revision()
                    ? updated
                    : new ShaderSubgraph(
                            updated.id(), previous.revision() + 1, updated.inputs(), updated.output(),
                            updated.body());
            subgraphs.put(stored.id(), stored);

            List<String> updatedMaterials = new ArrayList<>();
            for (Map.Entry<String, MaterialEntry> e : materials.entrySet()) {
                MaterialEntry current = e.getValue();
                if (!current.callBindings().containsValue(stored.id())) {
                    continue;
                }
                ShaderGraphDocument template = ShaderGraphDocument.fromBytes(current.templateBytes());
                Map<String, Integer> revs = collectRevisions(current.callBindings());
                ShaderGraphDocument expanded = expandDocument(template, current.callBindings());
                MaterialEntry refreshed = new MaterialEntry(
                        current.name(), current.revision() + 1, current.templateBytes(),
                        current.callBindings(), expanded, revs);
                e.setValue(refreshed);
                updatedMaterials.add(refreshed.name());
                for (Consumer<MaterialEntry> listener : updateListeners) {
                    listener.accept(refreshed);
                }
            }
            return List.copyOf(updatedMaterials);
        }

        /**
         * Liefert den aktuellen Zustand eines registrierten Materials.
         *
         * @param materialName Materialname
         * @return Materialeintrag oder {@code null}
         */
        public MaterialEntry material(String materialName) {
            Objects.requireNonNull(materialName, "materialName");
            return materials.get(materialName);
        }

        /**
         * Liefert alle registrierten Materialien.
         *
         * @return unveränderliche Liste
         */
        public List<MaterialEntry> materials() {
            return List.copyOf(materials.values());
        }

        private Map<String, Integer> collectRevisions(Map<Integer, String> callBindings) {
            Map<String, Integer> revs = new LinkedHashMap<>();
            for (String sgId : callBindings.values()) {
                ShaderSubgraph sg = subgraphs.get(sgId);
                if (sg == null) {
                    throw new IllegalArgumentException("Unbekannter Subgraph in Materialbindung: " + sgId);
                }
                revs.put(sgId, sg.revision());
            }
            return revs;
        }

        private ShaderGraphDocument expandDocument(
                ShaderGraphDocument template,
                Map<Integer, String> callBindings
        ) {
            Map<Integer, List<Link>> incomingByTarget = new HashMap<>();
            for (Link link : template.links()) {
                incomingByTarget.computeIfAbsent(link.to(), k -> new ArrayList<>()).add(link);
            }

            ShaderGraphDocument expanded = new ShaderGraphDocument();
            Map<Integer, Integer> mappedOutputNode = new HashMap<>();

            // 1) Alle normalen Knoten anlegen und Call-Knoten validieren.
            for (Node node : template.nodes()) {
                String sgId = callBindings.get(node.id());
                if (sgId == null) {
                    int newId = expanded.addNode(node.kind(), node.output(), node.inputs(), node.values());
                    mappedOutputNode.put(node.id(), newId);
                } else {
                    if (!KIND_CALL.equals(node.kind())) {
                        throw new IllegalArgumentException(
                                "Gebundener Knoten " + node.id() + " muss Typ " + KIND_CALL + " haben");
                    }
                    ShaderSubgraph sg = subgraphs.get(sgId);
                    if (sg == null) {
                        throw new IllegalArgumentException("Unbekannter Subgraph: " + sgId);
                    }
                    validateCallSignature(node, sg);
                }
            }

            // 2) Subgraph-Aufrufe in topologischer Reihenfolge expandieren (Template ist azyklisch).
            List<Node> pendingCalls = new ArrayList<>();
            for (Node node : template.nodes()) {
                if (callBindings.containsKey(node.id())) {
                    pendingCalls.add(node);
                }
            }
            while (!pendingCalls.isEmpty()) {
                boolean progressed = false;
                for (int i = 0; i < pendingCalls.size(); i++) {
                    Node callNode = pendingCalls.get(i);
                    List<Link> incoming = incomingByTarget.getOrDefault(callNode.id(), List.of());
                    if (!allSourcesMapped(incoming, mappedOutputNode)) {
                        continue;
                    }
                    ShaderSubgraph sg = subgraphs.get(callBindings.get(callNode.id()));
                    int outputNodeId = inlineSubgraph(expanded, sg, incoming, mappedOutputNode);
                    mappedOutputNode.put(callNode.id(), outputNodeId);
                    pendingCalls.remove(i);
                    progressed = true;
                    break;
                }
                if (!progressed) {
                    throw new IllegalStateException("Zyklus oder nicht auflösbare Subgraph-Abhängigkeit");
                }
            }

            // 3) Alle Verbindungen zu Nicht-Call-Knoten im expandierten Graphen herstellen.
            for (Link link : template.links()) {
                if (callBindings.containsKey(link.to())) {
                    continue;
                }
                int from = mappedOutputNode.get(link.from());
                int to = mappedOutputNode.get(link.to());
                expanded.connect(from, to, link.input());
            }
            return expanded;
        }

        private static boolean allSourcesMapped(List<Link> incoming, Map<Integer, Integer> mappedOutputNode) {
            for (Link link : incoming) {
                if (!mappedOutputNode.containsKey(link.from())) {
                    return false;
                }
            }
            return true;
        }

        private static int inlineSubgraph(
                ShaderGraphDocument target,
                ShaderSubgraph sg,
                List<Link> callIncoming,
                Map<Integer, Integer> outerMap
        ) {
            Map<Integer, Integer> outerSourceByInputPort = new HashMap<>();
            for (Link link : callIncoming) {
                outerSourceByInputPort.put(link.input(), outerMap.get(link.from()));
            }

            ShaderGraphDocument body = sg.body();
            Map<Integer, Integer> innerMap = new HashMap<>();
            int inputCursor = 0;
            Node outputNode = null;

            for (Node inner : body.nodes()) {
                if (KIND_INPUT.equals(inner.kind())) {
                    Integer outerSrc = outerSourceByInputPort.get(inputCursor);
                    if (outerSrc != null) {
                        innerMap.put(inner.id(), outerSrc);
                    } else {
                        int fallback = target.addNode(
                                "constant", inner.output(), List.of(), defaultValuesFor(inner.output()));
                        innerMap.put(inner.id(), fallback);
                    }
                    inputCursor++;
                } else if (KIND_OUTPUT.equals(inner.kind())) {
                    outputNode = inner;
                } else {
                    int cloned = target.addNode(inner.kind(), inner.output(), inner.inputs(), inner.values());
                    innerMap.put(inner.id(), cloned);
                }
            }

            if (outputNode == null) {
                throw new IllegalStateException("Subgraph ohne " + KIND_OUTPUT + ": " + sg.id());
            }

            int resultNodeId = -1;
            for (Link link : body.links()) {
                if (link.to() == outputNode.id()) {
                    resultNodeId = innerMap.get(link.from());
                } else {
                    target.connect(innerMap.get(link.from()), innerMap.get(link.to()), link.input());
                }
            }
            if (resultNodeId < 0) {
                resultNodeId = target.addNode(
                        "constant", outputNode.output(), List.of(),
                        outputNode.values().isEmpty() ? defaultValuesFor(outputNode.output()) : outputNode.values());
            }
            return resultNodeId;
        }

        private static void validateCallSignature(Node callNode, ShaderSubgraph sg) {
            if (callNode.output() != sg.output().type()) {
                throw new IllegalArgumentException(
                        "Ausgangstyp-Konflikt für Subgraph " + sg.id() + ": erwartet "
                                + sg.output().type() + ", erhalten " + callNode.output());
            }
            if (callNode.inputs().size() != sg.inputs().size()) {
                throw new IllegalArgumentException(
                        "Eingangsanzahl-Konflikt für Subgraph " + sg.id() + ": erwartet "
                                + sg.inputs().size() + ", erhalten " + callNode.inputs().size());
            }
            for (int i = 0; i < sg.inputs().size(); i++) {
                PortType expected = sg.inputs().get(i).type();
                PortType actual = callNode.inputs().get(i);
                if (expected != actual) {
                    throw new IllegalArgumentException(
                            "Eingangstyp-Konflikt an Port " + i + " von " + sg.id()
                                    + ": erwartet " + expected + ", erhalten " + actual);
                }
            }
        }

        private static List<Float> defaultValuesFor(PortType type) {
            return switch (type) {
                case FLOAT1 -> List.of(0.0f);
                case FLOAT2 -> List.of(0.0f, 0.0f);
                case FLOAT3 -> List.of(0.0f, 0.0f, 0.0f);
                case FLOAT4 -> List.of(0.0f, 0.0f, 0.0f, 1.0f);
                case TEXTURE2D, SAMPLER -> List.of();
            };
        }
    }

    private final String id;
    private final int revision;
    private final List<PortSpec> inputs;
    private final PortSpec output;
    private final byte[] bodyBytes;

    /**
     * Erzeugt einen neuen Subgraphen (Revision 1) und validiert die Port-Übereinstimmung mit dem inneren Graphen.
     *
     * @param id     eindeutige Subgraph-ID ({@code [a-z][a-z0-9_]{0,31}})
     * @param inputs Eingangsports
     * @param output Ausgangsport
     * @param body   innerer {@link ShaderGraphDocument} mit passenden
     *               {@code subgraph_in}- und {@code subgraph_out}-Knoten
     */
    public ShaderSubgraph(String id, List<PortSpec> inputs, PortSpec output, ShaderGraphDocument body) {
        this(id, 1, inputs, output, body);
    }

    /**
     * Erzeugt einen Subgraphen mit expliziter Revision.
     *
     * @param id       eindeutige Subgraph-ID
     * @param revision Revisionsnummer ({@code >= 1})
     * @param inputs   Eingangsports
     * @param output   Ausgangsport
     * @param body     innerer Graph
     */
    public ShaderSubgraph(
            String id,
            int revision,
            List<PortSpec> inputs,
            PortSpec output,
            ShaderGraphDocument body
    ) {
        Objects.requireNonNull(id, "id");
        if (!ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("Ungültige Subgraph-ID: " + id);
        }
        if (revision < 1) {
            throw new IllegalArgumentException("Revision muss >= 1 sein: " + revision);
        }
        this.id = id;
        this.revision = revision;
        this.inputs = List.copyOf(Objects.requireNonNull(inputs, "inputs"));
        this.output = Objects.requireNonNull(output, "output");
        Objects.requireNonNull(body, "body");
        validateBody(this.inputs, this.output, body);
        this.bodyBytes = body.toBytes();
    }

    /**
     * Liefert die eindeutige ID des Subgraphen.
     *
     * @return Subgraph-ID
     */
    public String id() {
        return id;
    }

    /**
     * Liefert die Revisionsnummer des Subgraphen.
     *
     * @return Revision ({@code >= 1})
     */
    public int revision() {
        return revision;
    }

    /**
     * Liefert die Eingangsports.
     *
     * @return unveränderliche Portliste
     */
    public List<PortSpec> inputs() {
        return inputs;
    }

    /**
     * Liefert den Ausgangsport.
     *
     * @return Ausgangsport
     */
    public PortSpec output() {
        return output;
    }

    /**
     * Liefert eine defensive Kopie des inneren {@link ShaderGraphDocument}.
     *
     * @return innerer Graph
     */
    public ShaderGraphDocument body() {
        return ShaderGraphDocument.fromBytes(bodyBytes);
    }

    /**
     * Erzeugt eine neue Revision dieses Subgraphen mit geändertem inneren Graphen.
     *
     * @param newBody aktualisierter innerer Graph
     * @return neue {@code ShaderSubgraph}-Instanz mit {@code revision + 1}
     */
    public ShaderSubgraph withBody(ShaderGraphDocument newBody) {
        return new ShaderSubgraph(id, revision + 1, inputs, output, newBody);
    }

    /**
     * Serialisiert den Subgraphen kanonisch als {@code .kagsubgraph}-UTF-8-Bytes.
     *
     * @return UTF-8-Bytes
     */
    public byte[] toBytes() {
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\n");
        sb.append("  \"format\": \"").append(FORMAT).append("\",\n");
        sb.append("  \"version\": ").append(VERSION).append(",\n");
        sb.append("  \"id\": \"").append(id).append("\",\n");
        sb.append("  \"revision\": ").append(revision).append(",\n");
        sb.append("  \"inputs\": [");
        for (int i = 0; i < inputs.size(); i++) {
            PortSpec p = inputs.get(i);
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("{\"name\": \"").append(escapeJson(p.name()))
                    .append("\", \"type\": \"").append(p.type()).append("\"}");
        }
        sb.append("],\n");
        sb.append("  \"output\": {\"name\": \"").append(escapeJson(output.name()))
                .append("\", \"type\": \"").append(output.type()).append("\"},\n");
        String bodyJson = new String(bodyBytes, StandardCharsets.UTF_8).trim();
        sb.append("  \"body\": ").append(bodyJson.replace("\n", "\n  ")).append('\n');
        sb.append("}\n");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Lädt einen Subgraphen aus {@code .kagsubgraph}-Bytes.
     *
     * @param data UTF-8-Bytes
     * @return geladener Subgraph
     * @throws IllegalArgumentException bei Format- oder Validierungsfehlern
     */
    public static ShaderSubgraph fromBytes(byte[] data) {
        Objects.requireNonNull(data, "data");
        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) {
                throw new IllegalArgumentException("Wurzel ist kein JSON-Objekt");
            }
            root = parsed.getAsJsonObject();
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Ungültiges .kagsubgraph-JSON: " + ex.getMessage(), ex);
        }
        if (!FORMAT.equals(reqString(root, "format")) || reqInt(root, "version") != VERSION) {
            throw new IllegalArgumentException("Kein " + FORMAT + " Version " + VERSION);
        }
        String id = reqString(root, "id");
        int revision = reqInt(root, "revision");
        List<PortSpec> inputs = new ArrayList<>();
        JsonArray inArr = root.getAsJsonArray("inputs");
        if (inArr == null) {
            throw new IllegalArgumentException("Feld inputs fehlt");
        }
        for (JsonElement el : inArr) {
            JsonObject obj = el.getAsJsonObject();
            inputs.add(new PortSpec(reqString(obj, "name"), PortType.valueOf(reqString(obj, "type"))));
        }
        JsonObject outObj = root.getAsJsonObject("output");
        if (outObj == null) {
            throw new IllegalArgumentException("Feld output fehlt");
        }
        PortSpec output = new PortSpec(reqString(outObj, "name"), PortType.valueOf(reqString(outObj, "type")));
        JsonObject bodyObj = root.getAsJsonObject("body");
        if (bodyObj == null) {
            throw new IllegalArgumentException("Feld body fehlt");
        }
        ShaderGraphDocument body = ShaderGraphDocument.fromBytes(
                bodyObj.toString().getBytes(StandardCharsets.UTF_8));
        return new ShaderSubgraph(id, revision, inputs, output, body);
    }

    /**
     * Schreibt den Subgraphen als {@code .kagsubgraph}-Datei.
     *
     * @param path Zielpfad
     * @throws IOException bei Schreibfehlern
     */
    public void write(Path path) throws IOException {
        Objects.requireNonNull(path, "path");
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(path, toBytes());
    }

    /**
     * Liest einen Subgraphen aus einer {@code .kagsubgraph}-Datei.
     *
     * @param path Quellpfad
     * @return geladener Subgraph
     * @throws IOException bei Lesefehlern
     */
    public static ShaderSubgraph read(Path path) throws IOException {
        Objects.requireNonNull(path, "path");
        return fromBytes(Files.readAllBytes(path));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ShaderSubgraph other)) {
            return false;
        }
        return revision == other.revision
                && id.equals(other.id)
                && inputs.equals(other.inputs)
                && output.equals(other.output)
                && Arrays.equals(bodyBytes, other.bodyBytes);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(id, revision, inputs, output);
        return 31 * result + Arrays.hashCode(bodyBytes);
    }

    private static void validateBody(List<PortSpec> inputs, PortSpec output, ShaderGraphDocument body) {
        List<Node> inNodes = new ArrayList<>();
        List<Node> outNodes = new ArrayList<>();
        for (Node node : body.nodes()) {
            if (KIND_INPUT.equals(node.kind())) {
                inNodes.add(node);
            } else if (KIND_OUTPUT.equals(node.kind())) {
                outNodes.add(node);
            }
        }
        if (inNodes.size() != inputs.size()) {
            throw new IllegalArgumentException(
                    "Anzahl der " + KIND_INPUT + "-Knoten (" + inNodes.size()
                            + ") passt nicht zu inputs (" + inputs.size() + ")");
        }
        for (int i = 0; i < inputs.size(); i++) {
            if (inNodes.get(i).output() != inputs.get(i).type()) {
                throw new IllegalArgumentException("Typkonflikt an Subgraph-Eingang " + i);
            }
        }
        if (outNodes.size() != 1) {
            throw new IllegalArgumentException("Subgraph braucht genau einen " + KIND_OUTPUT + "-Knoten");
        }
        Node outNode = outNodes.get(0);
        if (outNode.output() != output.type()) {
            throw new IllegalArgumentException("Ausgangstyp des " + KIND_OUTPUT + "-Knotens stimmt nicht überein");
        }
    }

    private static String reqString(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        if (el == null || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Textfeld fehlt: " + key);
        }
        return el.getAsString();
    }

    private static int reqInt(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        if (el == null || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Ganzzahlfeld fehlt: " + key);
        }
        return el.getAsInt();
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
