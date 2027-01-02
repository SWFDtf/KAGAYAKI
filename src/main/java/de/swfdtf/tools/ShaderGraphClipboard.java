package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.tools.ShaderGraphDocument.Link;
import de.swfdtf.tools.ShaderGraphDocument.Node;
import de.swfdtf.tools.ShaderGraphDocument.PortType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Kommandobasiertes Undo/Redo für {@link ShaderGraphDocument} sowie projektübergreifendes JSON-Clipboard für
 * Knotenselektionen inklusive interner Verbindungen ({@code #4675}).
 *
 * <p>Alle Graph-Mutationen ({@link #addNode}, {@link #removeNode}, {@link #connect}, {@link #disconnect},
 * {@link #setValues}, {@link #paste}) werden als atomare {@link Command}-Objekte ausgeführt und auf einem
 * Undo-/Redo-Stapel protokolliert. Vollständiges Undo stellt Knoten-IDs, Zähler, Werte und Verbindungen
 * byte-identisch zum Ausgangsgraph wieder her.</p>
 */
public final class ShaderGraphClipboard {

    /** Formatkennung für Zwischenablage-JSON. */
    public static final String CLIPBOARD_FORMAT = "kagshader_clipboard";
    /** Formatversion der Zwischenablage. */
    public static final int CLIPBOARD_VERSION = 1;

    /**
     * Umkehrbare Graph-Operation.
     */
    public interface Command {

        /**
         * Liefert eine lesbare Kurzbeschreibung der Operation.
         *
         * @return Beschreibung
         */
        String description();

        /**
         * Führt die Operation auf dem Dokument aus.
         *
         * @param document Zielgraph
         */
        void execute(ShaderGraphDocument document);

        /**
         * Macht die Operation auf dem Dokument exakt rückgängig.
         *
         * @param document Zielgraph
         */
        void undo(ShaderGraphDocument document);
    }

    private static final class AddNodeCommand implements Command {
        private final String kind;
        private final PortType output;
        private final List<PortType> inputs;
        private final List<Float> values;
        private int previousNextId;
        private int createdId = -1;

        AddNodeCommand(String kind, PortType output, List<PortType> inputs, List<Float> values) {
            this.kind = kind;
            this.output = output;
            this.inputs = List.copyOf(inputs);
            this.values = List.copyOf(values);
        }

        @Override
        public String description() {
            return "addNode(" + kind + ")";
        }

        @Override
        public void execute(ShaderGraphDocument doc) {
            previousNextId = doc.nextId();
            if (createdId < 0) {
                createdId = doc.addNode(kind, output, inputs, values);
            } else {
                doc.restoreNode(new Node(createdId, kind, output, inputs, values));
            }
        }

        @Override
        public void undo(ShaderGraphDocument doc) {
            doc.removeNode(createdId);
            doc.setNextId(previousNextId);
        }

        int createdId() {
            return createdId;
        }
    }

    private static final class RemoveNodeCommand implements Command {
        private final int nodeId;
        private Node removedNode;
        private List<Link> removedLinks = List.of();

        RemoveNodeCommand(int nodeId) {
            this.nodeId = nodeId;
        }

        @Override
        public String description() {
            return "removeNode(" + nodeId + ")";
        }

        @Override
        public void execute(ShaderGraphDocument doc) {
            Node existing = doc.nodeOrNull(nodeId);
            if (existing == null) {
                throw new IllegalArgumentException("Unbekannter Knoten: " + nodeId);
            }
            removedNode = existing;
            removedLinks = doc.removeNode(nodeId);
        }

        @Override
        public void undo(ShaderGraphDocument doc) {
            doc.restoreNode(removedNode);
            for (Link link : removedLinks) {
                doc.connect(link.from(), link.to(), link.input());
            }
        }

        List<Link> removedLinks() {
            return removedLinks;
        }
    }

    private static final class ConnectCommand implements Command {
        private final int from;
        private final int to;
        private final int input;

        ConnectCommand(int from, int to, int input) {
            this.from = from;
            this.to = to;
            this.input = input;
        }

        @Override
        public String description() {
            return "connect(" + from + "->" + to + ":" + input + ")";
        }

        @Override
        public void execute(ShaderGraphDocument doc) {
            doc.connect(from, to, input);
        }

        @Override
        public void undo(ShaderGraphDocument doc) {
            doc.disconnect(to, input);
        }
    }

    private static final class DisconnectCommand implements Command {
        private final int to;
        private final int input;
        private Link removedLink;

        DisconnectCommand(int to, int input) {
            this.to = to;
            this.input = input;
        }

        @Override
        public String description() {
            return "disconnect(" + to + ":" + input + ")";
        }

        @Override
        public void execute(ShaderGraphDocument doc) {
            removedLink = doc.disconnect(to, input);
        }

        @Override
        public void undo(ShaderGraphDocument doc) {
            doc.connect(removedLink.from(), removedLink.to(), removedLink.input());
        }
    }

    private static final class SetValuesCommand implements Command {
        private final int nodeId;
        private final List<Float> newValues;
        private List<Float> oldValues;

        SetValuesCommand(int nodeId, List<Float> newValues) {
            this.nodeId = nodeId;
            this.newValues = List.copyOf(newValues);
        }

        @Override
        public String description() {
            return "setValues(" + nodeId + ")";
        }

        @Override
        public void execute(ShaderGraphDocument doc) {
            Node existing = doc.nodeOrNull(nodeId);
            if (existing == null) {
                throw new IllegalArgumentException("Unbekannter Knoten: " + nodeId);
            }
            oldValues = existing.values();
            doc.setValues(nodeId, newValues);
        }

        @Override
        public void undo(ShaderGraphDocument doc) {
            doc.setValues(nodeId, oldValues);
        }
    }

    private record ClipboardNode(int sourceId, String kind, PortType output, List<PortType> inputs,
                                 List<Float> values) {
    }

    private record ClipboardLink(int fromIndex, int toIndex, int input) {
    }

    private record ClipboardPayload(List<ClipboardNode> nodes, List<ClipboardLink> links) {
    }

    private static final class PasteCommand implements Command {
        private final ClipboardPayload payload;
        private int previousNextId;
        private final List<Integer> createdIds = new ArrayList<>();
        private final Map<Integer, Integer> idMapping = new LinkedHashMap<>();

        PasteCommand(ClipboardPayload payload) {
            this.payload = payload;
        }

        @Override
        public String description() {
            return "paste(" + payload.nodes().size() + " nodes)";
        }

        @Override
        public void execute(ShaderGraphDocument doc) {
            previousNextId = doc.nextId();
            if (createdIds.isEmpty()) {
                for (ClipboardNode cn : payload.nodes()) {
                    int id = doc.addNode(cn.kind(), cn.output(), cn.inputs(), cn.values());
                    createdIds.add(id);
                    idMapping.put(cn.sourceId(), id);
                }
            } else {
                for (int i = 0; i < payload.nodes().size(); i++) {
                    ClipboardNode cn = payload.nodes().get(i);
                    doc.restoreNode(new Node(createdIds.get(i), cn.kind(), cn.output(), cn.inputs(), cn.values()));
                }
            }
            for (ClipboardLink cl : payload.links()) {
                doc.connect(createdIds.get(cl.fromIndex()), createdIds.get(cl.toIndex()), cl.input());
            }
        }

        @Override
        public void undo(ShaderGraphDocument doc) {
            for (int i = createdIds.size() - 1; i >= 0; i--) {
                doc.removeNode(createdIds.get(i));
            }
            doc.setNextId(previousNextId);
        }

        Map<Integer, Integer> idMapping() {
            return Map.copyOf(idMapping);
        }
    }

    private final ShaderGraphDocument document;
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    /**
     * Erzeugt einen Undo-/Redo- und Clipboard-Controller für den angegebenen Shader-Graphen.
     *
     * @param document verwalteter Graph
     */
    public ShaderGraphClipboard(ShaderGraphDocument document) {
        this.document = Objects.requireNonNull(document, "document");
    }

    /**
     * Liefert den verwalteten Graphen.
     *
     * @return Shader-Graph-Dokument
     */
    public ShaderGraphDocument document() {
        return document;
    }

    /**
     * Führt ein Kommando aus, legt es auf dem Undo-Stapel ab und leert den Redo-Stapel.
     *
     * @param command auszuführendes Kommando
     */
    public void execute(Command command) {
        Objects.requireNonNull(command, "command");
        command.execute(document);
        undoStack.push(command);
        redoStack.clear();
    }

    /**
     * Fügt einen Knoten als rückgängig machbare Operation hinzu.
     *
     * @param kind   Knotentyp
     * @param output Ausgangstyp
     * @param inputs Eingangstypen
     * @param values Konstantenwerte
     * @return vergebene Knoten-ID
     */
    public int addNode(String kind, PortType output, List<PortType> inputs, List<Float> values) {
        AddNodeCommand cmd = new AddNodeCommand(kind, output, inputs, values);
        execute(cmd);
        return cmd.createdId();
    }

    /**
     * Entfernt einen Knoten samt ein- und ausgehender Verbindungen als rückgängig machbare Operation.
     *
     * @param id Knoten-ID
     * @return entfernte Verbindungen
     */
    public List<Link> removeNode(int id) {
        RemoveNodeCommand cmd = new RemoveNodeCommand(id);
        execute(cmd);
        return cmd.removedLinks();
    }

    /**
     * Stellt eine Verbindung als rückgängig machbare Operation her.
     *
     * @param from  erzeugender Knoten
     * @param to    verbrauchender Knoten
     * @param input Eingangsindex
     */
    public void connect(int from, int to, int input) {
        execute(new ConnectCommand(from, to, input));
    }

    /**
     * Trennt eine Verbindung als rückgängig machbare Operation.
     *
     * @param to    verbrauchender Knoten
     * @param input Eingangsindex
     */
    public void disconnect(int to, int input) {
        execute(new DisconnectCommand(to, input));
    }

    /**
     * Ändert die Konstantenwerte eines Knotens als rückgängig machbare Operation.
     *
     * @param id     Knoten-ID
     * @param values neue Werte
     */
    public void setValues(int id, List<Float> values) {
        execute(new SetValuesCommand(id, values));
    }

    /**
     * Macht die letzte Operation rückgängig.
     *
     * @return {@code true}, wenn eine Operation rückgängig gemacht wurde
     */
    public boolean undo() {
        if (undoStack.isEmpty()) {
            return false;
        }
        Command cmd = undoStack.pop();
        cmd.undo(document);
        redoStack.push(cmd);
        return true;
    }

    /**
     * Stellt die zuletzt rückgängig gemachte Operation wieder her.
     *
     * @return {@code true}, wenn eine Operation wiederhergestellt wurde
     */
    public boolean redo() {
        if (redoStack.isEmpty()) {
            return false;
        }
        Command cmd = redoStack.pop();
        cmd.execute(document);
        undoStack.push(cmd);
        return true;
    }

    /**
     * Meldet, ob mindestens eine Operation rückgängig gemacht werden kann.
     *
     * @return {@code true}, wenn der Undo-Stapel nicht leer ist
     */
    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /**
     * Meldet, ob mindestens eine Operation wiederhergestellt werden kann.
     *
     * @return {@code true}, wenn der Redo-Stapel nicht leer ist
     */
    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /**
     * Liefert die aktuelle Tiefe des Undo-Stapels.
     *
     * @return Anzahl der Einträge im Undo-Stapel
     */
    public int undoCount() {
        return undoStack.size();
    }

    /**
     * Liefert die aktuelle Tiefe des Redo-Stapels.
     *
     * @return Anzahl der Einträge im Redo-Stapel
     */
    public int redoCount() {
        return redoStack.size();
    }

    /**
     * Kopiert eine Auswahl von Knoten inklusive aller internen Verbindungen zwischen den ausgewählten Knoten in
     * ein projektunabhängiges JSON-Zwischenablageformat.
     *
     * @param source          Quellgraph
     * @param selectedNodeIds Menge der zu kopierenden Knoten-IDs
     * @return JSON-Zeichenkette für die Zwischenablage
     * @throws IllegalArgumentException wenn die Auswahl leer ist oder unbekannte Knoten-IDs enthält
     */
    public static String copySelection(ShaderGraphDocument source, Set<Integer> selectedNodeIds) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(selectedNodeIds, "selectedNodeIds");
        if (selectedNodeIds.isEmpty()) {
            throw new IllegalArgumentException("Knotenauswahl darf nicht leer sein");
        }
        List<Node> selected = new ArrayList<>();
        Map<Integer, Integer> localIndexById = new HashMap<>();
        for (Node node : source.nodes()) {
            if (selectedNodeIds.contains(node.id())) {
                localIndexById.put(node.id(), selected.size());
                selected.add(node);
            }
        }
        if (selected.size() != selectedNodeIds.size()) {
            throw new IllegalArgumentException("Auswahl enthält unbekannte Knoten-IDs");
        }

        List<ClipboardLink> internalLinks = new ArrayList<>();
        for (Link link : source.links()) {
            Integer fromIdx = localIndexById.get(link.from());
            Integer toIdx = localIndexById.get(link.to());
            if (fromIdx != null && toIdx != null) {
                internalLinks.add(new ClipboardLink(fromIdx, toIdx, link.input()));
            }
        }

        StringBuilder sb = new StringBuilder(256);
        sb.append("{\n");
        sb.append("  \"format\": \"").append(CLIPBOARD_FORMAT).append("\",\n");
        sb.append("  \"version\": ").append(CLIPBOARD_VERSION).append(",\n");
        sb.append("  \"nodes\": [");
        for (int i = 0; i < selected.size(); i++) {
            Node n = selected.get(i);
            sb.append(i == 0 ? "\n" : ",\n");
            sb.append("    {\"sourceId\": ").append(n.id())
                    .append(", \"kind\": \"").append(n.kind())
                    .append("\", \"output\": \"").append(n.output())
                    .append("\", \"inputs\": [");
            for (int p = 0; p < n.inputs().size(); p++) {
                if (p > 0) {
                    sb.append(", ");
                }
                sb.append('"').append(n.inputs().get(p)).append('"');
            }
            sb.append("], \"values\": [");
            for (int v = 0; v < n.values().size(); v++) {
                if (v > 0) {
                    sb.append(", ");
                }
                sb.append(Float.toString(n.values().get(v)));
            }
            sb.append("]}");
        }
        sb.append("\n  ],\n");
        sb.append("  \"links\": [");
        for (int i = 0; i < internalLinks.size(); i++) {
            ClipboardLink l = internalLinks.get(i);
            sb.append(i == 0 ? "\n" : ",\n");
            sb.append("    {\"fromIndex\": ").append(l.fromIndex())
                    .append(", \"toIndex\": ").append(l.toIndex())
                    .append(", \"input\": ").append(l.input()).append('}');
        }
        sb.append(internalLinks.isEmpty() ? "]\n" : "\n  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    /**
     * Fügt eine zuvor per {@link #copySelection(ShaderGraphDocument, Set)} kopierte Knotenselektion als einzelne,
     * atomar rückgängig machbare Operation in den verwalteten Graphen ein.
     *
     * @param clipboardJson JSON-Zwischenablage
     * @return Zuordnung {@code quellKnotenId -> neuVergebeneKnotenId}
     * @throws IllegalArgumentException bei ungültigem Zwischenablage-JSON
     */
    public Map<Integer, Integer> paste(String clipboardJson) {
        ClipboardPayload payload = parseClipboard(clipboardJson);
        PasteCommand cmd = new PasteCommand(payload);
        execute(cmd);
        return cmd.idMapping();
    }

    private static ClipboardPayload parseClipboard(String json) {
        Objects.requireNonNull(json, "json");
        JsonObject root;
        try {
            JsonElement el = JsonParser.parseString(json);
            if (!el.isJsonObject()) {
                throw new IllegalArgumentException("Zwischenablage ist kein JSON-Objekt");
            }
            root = el.getAsJsonObject();
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Ungültiges Zwischenablage-JSON: " + ex.getMessage(), ex);
        }
        if (!CLIPBOARD_FORMAT.equals(reqString(root, "format")) || reqInt(root, "version") != CLIPBOARD_VERSION) {
            throw new IllegalArgumentException("Ungültiges Zwischenablage-Format");
        }
        JsonArray nodeArr = root.getAsJsonArray("nodes");
        JsonArray linkArr = root.getAsJsonArray("links");
        if (nodeArr == null || linkArr == null || nodeArr.isEmpty()) {
            throw new IllegalArgumentException("Zwischenablage enthält keine Knoten");
        }

        List<ClipboardNode> nodes = new ArrayList<>();
        for (JsonElement el : nodeArr) {
            JsonObject obj = el.getAsJsonObject();
            int srcId = reqInt(obj, "sourceId");
            String kind = reqString(obj, "kind");
            PortType output = PortType.valueOf(reqString(obj, "output"));
            List<PortType> inputs = new ArrayList<>();
            for (JsonElement t : obj.getAsJsonArray("inputs")) {
                inputs.add(PortType.valueOf(t.getAsString()));
            }
            List<Float> values = new ArrayList<>();
            for (JsonElement v : obj.getAsJsonArray("values")) {
                values.add(Float.parseFloat(v.getAsString()));
            }
            nodes.add(new ClipboardNode(srcId, kind, output, inputs, values));
        }

        List<ClipboardLink> links = new ArrayList<>();
        for (JsonElement el : linkArr) {
            JsonObject obj = el.getAsJsonObject();
            int fromIdx = reqInt(obj, "fromIndex");
            int toIdx = reqInt(obj, "toIndex");
            int input = reqInt(obj, "input");
            if (fromIdx < 0 || fromIdx >= nodes.size() || toIdx < 0 || toIdx >= nodes.size()) {
                throw new IllegalArgumentException("Ungültiger Verbindungsindex in Zwischenablage");
            }
            links.add(new ClipboardLink(fromIdx, toIdx, input));
        }
        return new ClipboardPayload(nodes, links);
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
}
