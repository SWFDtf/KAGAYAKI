package de.swfdtf.tools;

import de.swfdtf.tools.ShaderGraphDocument.Link;
import de.swfdtf.tools.ShaderGraphDocument.Node;
import de.swfdtf.tools.ShaderGraphDocument.PortType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Headless-Kern der Material-Vorschau ({@code #4639}) ohne GL-Kontext.
 *
 * <p>Entscheidet bei jeder Änderung eines {@link ShaderGraphDocument}, ob nur Konstantenwerte geändert wurden
 * (dann genügt ein Uniform-Update, kein neues Programm) oder die Struktur (Knoten, Typen, Verbindungen) sich
 * geändert hat (dann wird neu übersetzt). Erzeugt den Fragment-Quelltext des Graphen.</p>
 *
 * <p>Unterstützte Knotenarten: {@code uv} (FLOAT2, Varying), {@code constant} (FLOAT1 oder FLOAT4, als Uniform),
 * {@code scale} (FLOAT4 × FLOAT1), {@code mix} (FLOAT4, FLOAT4, FLOAT1) und {@code output} (FLOAT4). Texturen
 * und Sampler gehören nicht zur Vorschau; andere Knotenarten werden mit einer Fehlermeldung abgewiesen.</p>
 */
public final class MaterialPreviewModel {

    /** Vorschauform. */
    public enum Shape {
        /** UV-Kugel. */
        SPHERE,
        /** Würfel. */
        CUBE,
        /** Quad in Bildschirmkoordinaten (ohne Projektion). */
        SPRITE_QUAD
    }

    /**
     * Prozedurale Umgebungsvorgaben. Echte HDRI-Dateien liegen im Repository nicht vor; diese Vorgaben
     * ersetzen sie als Farbtönung der Beleuchtung.
     */
    public enum Environment {
        /** Neutrale Studiobeleuchtung. */
        STUDIO(1.0f, 1.0f, 1.0f),
        /** Warmes Abendlicht. */
        DUSK(1.0f, 0.85f, 0.7f),
        /** Kühles Nachtlicht. */
        NIGHT(0.6f, 0.7f, 1.0f);

        private final float[] tint;

        Environment(float r, float g, float b) {
            this.tint = new float[] {r, g, b};
        }

        /**
         * Farbtönung der Umgebung als RGB-Werte.
         *
         * @return Kopie der Werte
         */
        public float[] tint() {
            return tint.clone();
        }
    }

    /** Ergebnis einer Aktualisierung. */
    public enum Update {
        /** Struktur geändert oder erste Übersetzung: neues Programm nötig. */
        RECOMPILED,
        /** Nur Konstantenwerte geändert: Uniform-Update genügt. */
        UNIFORMS_ONLY
    }

    private static final String VERTEX_SOURCE = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            uniform mat4 u_mvp;
            out vec3 vNormal;
            out vec2 vUv;
            void main() {
                vNormal = aNormal;
                vUv = aPos.xy * 0.5 + 0.5;
                gl_Position = u_mvp * vec4(aPos, 1.0);
            }
            """;

    private Shape shape = Shape.SPHERE;
    private Environment environment = Environment.STUDIO;
    private String structure;
    private int recompileCount;
    private int uniformUpdateCount;

    /** Startzustand: Kugel, Studioumgebung, noch kein Graph übersetzt. */
    public MaterialPreviewModel() {
    }

    /**
     * Liefert die Vorschauform.
     *
     * @return Form
     */
    public Shape shape() {
        return shape;
    }

    /**
     * Wählt die Vorschauform.
     *
     * @param shape Form
     */
    public void setShape(Shape shape) {
        this.shape = Objects.requireNonNull(shape, "shape");
    }

    /**
     * Liefert die gewählte Umgebung.
     *
     * @return Umgebung
     */
    public Environment environment() {
        return environment;
    }

    /**
     * Wählt die Umgebung.
     *
     * @param environment Umgebung
     */
    public void setEnvironment(Environment environment) {
        this.environment = Objects.requireNonNull(environment, "environment");
    }

    /**
     * Prüft den Graphen gegen den zuletzt übersetzten Stand.
     *
     * @param doc aktueller Graph
     * @return {@link Update#RECOMPILED} bei Strukturänderung oder erster Übersetzung, sonst
     *         {@link Update#UNIFORMS_ONLY}
     * @throws IllegalArgumentException wenn der Graph nicht in der Vorschau darstellbar ist
     */
    public Update update(ShaderGraphDocument doc) {
        String signature = structureSignature(doc);
        if (signature.equals(structure)) {
            uniformUpdateCount++;
            return Update.UNIFORMS_ONLY;
        }
        fragmentSource(doc);
        structure = signature;
        recompileCount++;
        return Update.RECOMPILED;
    }

    /**
     * Anzahl der Übersetzungen seit Erstellung.
     *
     * @return Zähler
     */
    public int recompileCount() {
        return recompileCount;
    }

    /**
     * Anzahl der reinen Wertaktualisierungen seit Erstellung.
     *
     * @return Zähler
     */
    public int uniformUpdateCount() {
        return uniformUpdateCount;
    }

    /**
     * Liefert die Uniform-Werte des Graphen (je konstantem Knoten {@code u_<id>}) und die Umgebungstönung
     * {@code u_env}.
     *
     * @param doc Graph
     * @return Uniform-Name auf Werte, in Knotenreihenfolge
     */
    public Map<String, float[]> uniformValues(ShaderGraphDocument doc) {
        Map<String, float[]> out = new LinkedHashMap<>();
        for (Node node : doc.nodes()) {
            if (node.kind().equals("constant")) {
                float[] values = new float[node.values().size()];
                for (int i = 0; i < values.length; i++) {
                    values[i] = node.values().get(i);
                }
                out.put("u_" + node.id(), values);
            }
        }
        out.put("u_env", environment.tint());
        return out;
    }

    /**
     * Erzeugt den Fragment-Quelltext des Graphen.
     *
     * @param doc Graph mit genau einem Ausgangsknoten {@code output}
     * @return GLSL-330-Fragment-Quelltext
     * @throws IllegalArgumentException bei nicht unterstützten Knoten, fehlendem oder unverbundenem Ausgang
     */
    public static String fragmentSource(ShaderGraphDocument doc) {
        Map<Integer, Node> byId = new HashMap<>();
        for (Node node : doc.nodes()) {
            byId.put(node.id(), node);
        }
        Map<Integer, Map<Integer, Integer>> incoming = new HashMap<>();
        for (Link link : doc.links()) {
            incoming.computeIfAbsent(link.to(), k -> new HashMap<>()).put(link.input(), link.from());
        }
        Node output = byId.values().stream().filter(n -> n.kind().equals("output")).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("kein Ausgangsknoten 'output'"));
        StringBuilder uniforms = new StringBuilder();
        StringBuilder body = new StringBuilder();
        Map<Integer, String> names = new HashMap<>();
        String result = emit(output.id(), byId, incoming, names, uniforms, body);
        return "#version 330 core\n"
                + "in vec3 vNormal;\n"
                + "in vec2 vUv;\n"
                + "uniform vec3 u_env;\n"
                + uniforms
                + "out vec4 fragColor;\n"
                + "void main() {\n"
                + body
                + "    vec4 base = " + result + ";\n"
                + "    vec3 light = normalize(vec3(0.4, 0.6, 0.8));\n"
                + "    float lambert = 0.35 + 0.65 * max(dot(normalize(vNormal), light), 0.0);\n"
                + "    fragColor = vec4(base.rgb * lambert * u_env, base.a);\n"
                + "}\n";
    }

    /** Vertex-Quelltext, identisch für alle Formen. */
    static String vertexSource() {
        return VERTEX_SOURCE;
    }

    private static String emit(int id, Map<Integer, Node> byId, Map<Integer, Map<Integer, Integer>> incoming,
                               Map<Integer, String> names, StringBuilder uniforms, StringBuilder body) {
        String done = names.get(id);
        if (done != null) {
            return done;
        }
        Node node = byId.get(id);
        if (node == null) {
            throw new IllegalArgumentException("unbekannter Knoten: " + id);
        }
        String expr;
        switch (node.kind()) {
            case "uv" -> expr = "vUv";
            case "constant" -> {
                if (node.output() == PortType.FLOAT4) {
                    requireValues(node, 4);
                    uniforms.append("uniform vec4 u_").append(id).append(";\n");
                } else if (node.output() == PortType.FLOAT1) {
                    requireValues(node, 1);
                    uniforms.append("uniform float u_").append(id).append(";\n");
                } else {
                    throw new IllegalArgumentException("Konstante mit Typ " + node.output() + " nicht darstellbar");
                }
                expr = "u_" + id;
            }
            case "scale" -> {
                String a = input(node, 0, byId, incoming, names, uniforms, body);
                String k = input(node, 1, byId, incoming, names, uniforms, body);
                expr = "(" + a + " * " + k + ")";
            }
            case "mix" -> {
                String a = input(node, 0, byId, incoming, names, uniforms, body);
                String b = input(node, 1, byId, incoming, names, uniforms, body);
                String t = input(node, 2, byId, incoming, names, uniforms, body);
                expr = "mix(" + a + ", " + b + ", " + t + ")";
            }
            case "output" -> expr = input(node, 0, byId, incoming, names, uniforms, body);
            default -> throw new IllegalArgumentException("Knotenart nicht in der Vorschau: " + node.kind());
        }
        String glslType = glslType(node.output());
        String name = "t" + id;
        if (!node.kind().equals("uv") && !node.kind().equals("constant") && !node.kind().equals("output")) {
            body.append("    ").append(glslType).append(' ').append(name).append(" = ").append(expr).append(";\n");
            expr = name;
        }
        names.put(id, expr);
        return expr;
    }

    private static String input(Node node, int index, Map<Integer, Node> byId,
                                Map<Integer, Map<Integer, Integer>> incoming, Map<Integer, String> names,
                                StringBuilder uniforms, StringBuilder body) {
        Integer from = incoming.getOrDefault(node.id(), Map.of()).get(index);
        if (from == null) {
            throw new IllegalArgumentException(
                    "Eingang " + index + " von Knoten " + node.id() + " ist nicht verbunden");
        }
        return emit(from, byId, incoming, names, uniforms, body);
    }

    private static void requireValues(Node node, int count) {
        if (node.values().size() != count) {
            throw new IllegalArgumentException("Konstante " + node.id() + " braucht " + count + " Werte");
        }
    }

    private static String glslType(PortType type) {
        return switch (type) {
            case FLOAT1 -> "float";
            case FLOAT2 -> "vec2";
            case FLOAT3 -> "vec3";
            case FLOAT4 -> "vec4";
            default -> throw new IllegalArgumentException("Typ nicht in der Vorschau: " + type);
        };
    }

    /**
     * Strukturelle Signatur: Knoten (ID, Art, Typen) und Verbindungen, ohne Konstantenwerte.
     *
     * @param doc Graph
     * @return Signatur
     */
    static String structureSignature(ShaderGraphDocument doc) {
        StringBuilder sb = new StringBuilder();
        for (Node node : doc.nodes()) {
            sb.append(node.id()).append(':').append(node.kind()).append(':').append(node.output())
                    .append(node.inputs()).append(';');
        }
        List<Link> links = new ArrayList<>(doc.links());
        for (Link link : links) {
            sb.append(link.from()).append('>').append(link.to()).append('.').append(link.input()).append(';');
        }
        return sb.toString();
    }
}
