package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Datenmodell des Shader-Graph-Editors ({@code #4636}): Knoten mit typisierten Ports, Verbindungen, Zyklen-
 * und Typprüfung sowie kanonische JSON-Serialisierung als {@code .kagshader}.
 *
 * <p>Ports sind typisiert ({@link PortType}): {@code float1}–{@code float4}, {@code Texture2D} und
 * {@code Sampler}. Eine Verbindung {@code (from, to, input)} führt den Ausgang von {@code from} an den
 * Eingang {@code input} von {@code to}. Typ-Unverträglichkeiten, doppelte Eingänge, unbekannte Knoten und
 * Zyklen werden beim Verbinden und beim Laden abgewiesen.</p>
 *
 * <p>Die Serialisierung ist kanonisch: feste Schlüsselreihenfolge, Knoten nach ID, Verbindungen nach
 * {@code (to, input)}, Floats über {@link Float#toString(float)}, LF-Zeilenenden und abschließender Zeilenumbruch.
 * Dadurch ist {@code toBytes(fromBytes(x)) == x} für jede kanonische Datei. Das Laden akzeptiert nur Dateien bis
 * {@link #MAX_BYTES} mit höchstens {@link #MAX_NODES} Knoten und {@link #MAX_LINKS} Verbindungen.</p>
 */
public final class ShaderGraphDocument {

    /** Formatkennung im Dateikopf. */
    public static final String FORMAT = "kagshader";
    /** Formatversion. */
    public static final int VERSION = 1;
    /** Größenlimit beim Laden in Byte. */
    public static final int MAX_BYTES = 1024 * 1024;
    /** Höchstzahl der Knoten je Graph. */
    public static final int MAX_NODES = 4096;
    /** Höchstzahl der Verbindungen je Graph. */
    public static final int MAX_LINKS = 16384;
    /** Höchstzahl der Werte je Knoten. */
    public static final int MAX_VALUES = 16;

    private static final Pattern KIND = Pattern.compile("[a-z][a-z0-9_]{0,31}");

    /** Typ eines Ports. */
    public enum PortType {
        /** Skalar. */
        FLOAT1,
        /** Zweikomponentiger Vektor. */
        FLOAT2,
        /** Dreikomponentiger Vektor. */
        FLOAT3,
        /** Vierkomponentiger Vektor. */
        FLOAT4,
        /** 2D-Textur. */
        TEXTURE2D,
        /** Texturabtaster. */
        SAMPLER
    }

    /**
     * Ein Knoten.
     *
     * @param id     eindeutige ID, vergeben in Einfügereihenfolge und nie wiederverwendet
     * @param kind   Art des Knotens, z. B. {@code constant}, {@code mix}
     * @param output Ausgangstyp
     * @param inputs Eingangstypen in Portreihenfolge
     * @param values Konstantenwerte (endlich, höchstens {@link #MAX_VALUES})
     */
    public record Node(int id, String kind, PortType output, List<PortType> inputs, List<Float> values) {
        /** Prüft die Komponenten und kopiert Listen defensiv. */
        public Node {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(output, "output");
            inputs = List.copyOf(Objects.requireNonNull(inputs, "inputs"));
            values = List.copyOf(Objects.requireNonNull(values, "values"));
            if (!KIND.matcher(kind).matches()) {
                throw new IllegalArgumentException("ungültiger Knotentyp: " + kind);
            }
            if (values.size() > MAX_VALUES) {
                throw new IllegalArgumentException("zu viele Werte: " + values.size());
            }
            for (float value : values) {
                if (!Float.isFinite(value)) {
                    throw new IllegalArgumentException("nicht endlicher Wert in Knoten " + id);
                }
            }
        }
    }

    /**
     * Eine Verbindung vom Ausgang eines Knotens an einen Eingang eines anderen.
     *
     * @param from  ID des erzeugenden Knotens
     * @param to    ID des verbrauchenden Knotens
     * @param input Eingangsindex am verbrauchenden Knoten
     */
    public record Link(int from, int to, int input) {
    }

    private final Map<Integer, Node> nodes = new TreeMap<>();
    private final TreeSet<Link> links = new TreeSet<>((a, b) -> a.to() != b.to()
            ? Integer.compare(a.to(), b.to())
            : Integer.compare(a.input(), b.input()));
    private int nextId;

    /** Leerer Graph. */
    public ShaderGraphDocument() {
    }

    /**
     * Fügt einen Knoten hinzu und vergibt die nächste freie ID.
     *
     * @param kind   Knotentyp
     * @param output Ausgangstyp
     * @param inputs Eingangstypen
     * @param values Konstantenwerte
     * @return die vergebene ID
     * @throws IllegalStateException wenn {@link #MAX_NODES} erreicht ist
     */
    public int addNode(String kind, PortType output, List<PortType> inputs, List<Float> values) {
        if (nodes.size() >= MAX_NODES) {
            throw new IllegalStateException("Knotenlimit " + MAX_NODES + " erreicht");
        }
        int id = nextId;
        nodes.put(id, new Node(id, kind, output, inputs, values));
        nextId++;
        return id;
    }

    /**
     * Ersetzt die Konstantenwerte eines Knotens; Struktur, Typen und Verbindungen bleiben unverändert.
     *
     * @param id     Knoten-ID
     * @param values neue Werte (endlich, höchstens {@link #MAX_VALUES})
     * @throws IllegalArgumentException bei unbekanntem Knoten oder ungültigen Werten
     */
    public void setValues(int id, List<Float> values) {
        Node node = requireNode(id);
        nodes.put(id, new Node(id, node.kind(), node.output(), node.inputs(), values));
    }

    /**
     * Verbindet einen Ausgang mit einem freien Eingang.
     *
     * @param from  erzeugender Knoten
     * @param to    verbrauchender Knoten
     * @param input Eingangsindex
     * @throws IllegalArgumentException bei unbekannten Knoten, ungültigem Index, Typkonflikt, belegtem Eingang
     *                                  oder Zyklus
     * @throws IllegalStateException    wenn {@link #MAX_LINKS} erreicht ist
     */
    public void connect(int from, int to, int input) {
        Node source = requireNode(from);
        Node target = requireNode(to);
        if (input < 0 || input >= target.inputs().size()) {
            throw new IllegalArgumentException("Eingang " + input + " existiert nicht an Knoten " + to);
        }
        if (source.output() != target.inputs().get(input)) {
            throw new IllegalArgumentException("Typkonflikt: " + source.output() + " an "
                    + target.inputs().get(input));
        }
        for (Link link : links) {
            if (link.to() == to && link.input() == input) {
                throw new IllegalArgumentException("Eingang " + input + " von Knoten " + to + " ist belegt");
            }
        }
        if (reachesDownstream(to, from)) {
            throw new IllegalArgumentException("Verbindung " + from + " -> " + to + " würde einen Zyklus bilden");
        }
        if (links.size() >= MAX_LINKS) {
            throw new IllegalStateException("Verbindungslimit " + MAX_LINKS + " erreicht");
        }
        links.add(new Link(from, to, input));
    }

    /**
     * Trennt die Verbindung am angegebenen Eingang eines Knotens.
     *
     * @param to    verbrauchender Knoten
     * @param input Eingangsindex
     * @return die entfernte Verbindung
     * @throws IllegalArgumentException wenn der Knoten unbekannt oder der Eingang nicht verbunden ist
     */
    public Link disconnect(int to, int input) {
        requireNode(to);
        Link found = null;
        for (Link link : links) {
            if (link.to() == to && link.input() == input) {
                found = link;
                break;
            }
        }
        if (found == null) {
            throw new IllegalArgumentException("Eingang " + input + " von Knoten " + to + " ist nicht verbunden");
        }
        links.remove(found);
        return found;
    }

    /**
     * Entfernt einen Knoten sowie alle ein- und ausgehenden Verbindungen.
     *
     * @param id Knoten-ID
     * @return entfernte Verbindungen in kanonischer Reihenfolge
     * @throws IllegalArgumentException bei unbekanntem Knoten
     */
    public List<Link> removeNode(int id) {
        requireNode(id);
        List<Link> removed = new ArrayList<>();
        for (Link link : links) {
            if (link.from() == id || link.to() == id) {
                removed.add(link);
            }
        }
        for (Link link : removed) {
            links.remove(link);
        }
        nodes.remove(id);
        return List.copyOf(removed);
    }

    Node nodeOrNull(int id) {
        return nodes.get(id);
    }

    int nextId() {
        return nextId;
    }

    void setNextId(int value) {
        this.nextId = value;
    }

    void restoreNode(Node node) {
        Objects.requireNonNull(node, "node");
        nodes.put(node.id(), node);
        if (node.id() >= nextId) {
            nextId = node.id() + 1;
        }
    }

    /**
     * Liefert die Knoten nach ID.
     *
     * @return unveränderliche Liste
     */
    public List<Node> nodes() {
        return List.copyOf(nodes.values());
    }

    /**
     * Liefert die Verbindungen nach {@code (to, input)}.
     *
     * @return unveränderliche Liste
     */
    public List<Link> links() {
        return List.copyOf(links);
    }

    /**
     * Serialisiert den Graphen kanonisch als {@code .kagshader}.
     *
     * @return UTF-8-Bytes
     */
    public byte[] toBytes() {
        StringBuilder sb = new StringBuilder(256);
        sb.append("{\n");
        sb.append("  \"format\": \"").append(FORMAT).append("\",\n");
        sb.append("  \"version\": ").append(VERSION).append(",\n");
        sb.append("  \"nodes\": [");
        boolean first = true;
        for (Node node : nodes.values()) {
            sb.append(first ? "\n" : ",\n");
            first = false;
            sb.append("    {\"id\": ").append(node.id())
                    .append(", \"kind\": \"").append(node.kind())
                    .append("\", \"output\": \"").append(node.output())
                    .append("\", \"inputs\": ").append(typeArray(node.inputs()))
                    .append(", \"values\": [");
            for (int i = 0; i < node.values().size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(Float.toString(node.values().get(i)));
            }
            sb.append("]}");
        }
        sb.append(first ? "],\n" : "\n  ],\n");
        sb.append("  \"links\": [");
        first = true;
        for (Link link : links) {
            sb.append(first ? "\n" : ",\n");
            first = false;
            sb.append("    {\"from\": ").append(link.from())
                    .append(", \"to\": ").append(link.to())
                    .append(", \"input\": ").append(link.input()).append('}');
        }
        sb.append(first ? "]\n" : "\n  ]\n");
        sb.append("}\n");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Lädt einen Graphen aus {@code .kagshader}-Bytes und prüft Format, Limits, Typen, Zyklen und Verbindungen.
     *
     * @param data UTF-8-Bytes der Datei
     * @return geladener Graph
     * @throws IllegalArgumentException bei Formatfehlern, Limitverletzungen oder ungültigen Verbindungen
     */
    public static ShaderGraphDocument fromBytes(byte[] data) {
        Objects.requireNonNull(data, "data");
        if (data.length > MAX_BYTES) {
            throw new IllegalArgumentException("Datei größer als " + MAX_BYTES + " Byte");
        }
        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) {
                throw new IllegalArgumentException("Wurzel ist kein Objekt");
            }
            root = parsed.getAsJsonObject();
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("kein gültiges JSON: " + ex.getMessage(), ex);
        }
        if (!FORMAT.equals(string(root, "format")) || intValue(root, "version") != VERSION) {
            throw new IllegalArgumentException("kein " + FORMAT + " Version " + VERSION);
        }
        JsonArray nodeArray = array(root, "nodes");
        JsonArray linkArray = array(root, "links");
        if (nodeArray.size() > MAX_NODES || linkArray.size() > MAX_LINKS) {
            throw new IllegalArgumentException("Graph überschreitet die Limits");
        }
        ShaderGraphDocument doc = new ShaderGraphDocument();
        for (JsonElement element : nodeArray) {
            JsonObject obj = element.getAsJsonObject();
            int id = intValue(obj, "id");
            if (id != doc.nextId) {
                throw new IllegalArgumentException("IDs müssen fortlaufend ab 0 sein, gefunden " + id);
            }
            List<PortType> inputs = new ArrayList<>();
            for (JsonElement t : array(obj, "inputs")) {
                inputs.add(PortType.valueOf(t.getAsString()));
            }
            List<Float> values = new ArrayList<>();
            for (JsonElement v : array(obj, "values")) {
                values.add(Float.parseFloat(v.getAsString()));
            }
            doc.addNode(string(obj, "kind"), PortType.valueOf(string(obj, "output")), inputs, values);
        }
        for (JsonElement element : linkArray) {
            JsonObject obj = element.getAsJsonObject();
            doc.connect(intValue(obj, "from"), intValue(obj, "to"), intValue(obj, "input"));
        }
        return doc;
    }

    /**
     * Liefert, ob {@code target} vom Knoten {@code start} über Verbindungen (Richtung Verbraucher) erreichbar ist.
     *
     * @param start  Startknoten
     * @param target Zielknoten
     * @return {@code true}, wenn ein Pfad existiert (auch für {@code start == target})
     */
    private boolean reachesDownstream(int start, int target) {
        Set<Integer> seen = new HashSet<>();
        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            int current = queue.poll();
            if (current == target) {
                return true;
            }
            if (!seen.add(current)) {
                continue;
            }
            for (Link link : links) {
                if (link.from() == current) {
                    queue.add(link.to());
                }
            }
        }
        return false;
    }

    private Node requireNode(int id) {
        Node node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("unbekannter Knoten: " + id);
        }
        return node;
    }

    private static String typeArray(List<PortType> types) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < types.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append('"').append(types.get(i)).append('"');
        }
        return sb.append(']').toString();
    }

    private static String string(JsonObject obj, String key) {
        JsonElement value = obj.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Feld fehlt oder ist kein Text: " + key);
        }
        return value.getAsString();
    }

    private static int intValue(JsonObject obj, String key) {
        JsonElement value = obj.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Feld fehlt oder ist keine Zahl: " + key);
        }
        return Integer.parseInt(value.getAsString());
    }

    private static JsonArray array(JsonObject obj, String key) {
        JsonElement value = obj.get(key);
        if (value == null || !value.isJsonArray()) {
            throw new IllegalArgumentException("Feld fehlt oder ist kein Array: " + key);
        }
        return value.getAsJsonArray();
    }
}
