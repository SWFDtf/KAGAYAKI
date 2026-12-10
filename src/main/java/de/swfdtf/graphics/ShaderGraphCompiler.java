package de.swfdtf.graphics;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Shader-Graph-zu-GLSL/SPIR-V-Codegen ({@code #4637}): topologische Sortierung, Common-Subexpression-Elimination
 * und Ausgabe eines GLSL-450-Fragment-Shaders (vereinheitlichter Engine-Dialekt), der über {@code glslc}
 * ({@code shaderc}) zu SPIR-V kompiliert werden kann.
 *
 * <p>Ein {@link Graph} wird mit den Knoten-Fabriken aufgebaut (Konstanten, Eingaben, Uniforms, Sampler,
 * Rechenknoten, Swizzle, Vektorbau). Der Builder dedupliziert <em>nicht</em>; {@link #compile(Graph)}
 * arbeitet dann in drei Schritten; es</p>
 * <ol>
 *   <li>findet per iterativer Tiefensuche ab den Ausgaben alle erreichbaren Knoten und ordnet sie
 *       topologisch (Post-Order, deterministisch nach Ausgabe- und Argumentreihenfolge),</li>
 *   <li>fasst strukturell gleiche Knoten zusammen (CSE; kommutative Operanden werden kanonisch sortiert),</li>
 *   <li>gibt je verbleibendem Rechenknoten genau eine lokale Variable {@code n<k>} aus.</li>
 * </ol>
 * <p>Eingaben werden {@code layout(location)}-Varyings, Uniforms ein {@code std140}-Block {@code Params}
 * ({@code binding = 0}), Sampler {@code sampler2D} ({@code binding = 1 + i}), Ausgaben
 * {@code layout(location) out vec4}. Das ist der „vereinheitlichte“ Dialekt der Engine (ohne {@code set}): für
 * Vulkan landen alle Bindings in Set 0, {@link ShaderTranspiler} bildet ihn auf OpenGL und Vulkan ab.</p>
 */
public final class ShaderGraphCompiler {

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    /** Skalar- und Vektortypen des Graphen. */
    public enum Type {
        /** {@code float}. */
        FLOAT("float", 1),
        /** {@code vec2}. */
        VEC2("vec2", 2),
        /** {@code vec3}. */
        VEC3("vec3", 3),
        /** {@code vec4}. */
        VEC4("vec4", 4);

        private final String glsl;
        private final int components;

        Type(String glsl, int components) {
            this.glsl = glsl;
            this.components = components;
        }

        /**
         * GLSL-Typname.
         *
         * @return Name
         */
        public String glsl() {
            return glsl;
        }

        /**
         * Komponentenzahl.
         *
         * @return 1..4
         */
        public int components() {
            return components;
        }

        static Type ofComponents(int n) {
            return values()[n - 1];
        }
    }

    /** Knotenart. */
    enum Op {
        CONST, INPUT, UNIFORM, SAMPLER, SAMPLE, ADD, SUB, MUL, DIV, DOT, NORMALIZE, NEGATE, POW, MAX, MIN, MIX,
        SATURATE, SWIZZLE, COMPOSE
    }

    /**
     * Verweis auf einen Knoten eines {@link Graph}.
     *
     * @param id Knotennummer im Graphen
     */
    public record Node(int id) {
    }

    /** Knotendefinition im Graphen. */
    private record Def(Op op, Type type, String name, float[] values, int[] args) {
    }

    /**
     * Ergebnis der Kompilierung.
     *
     * @param glsl           GLSL-450-Fragment-Shader
     * @param order          erreichbare Knoten in topologischer Reihenfolge (vor CSE, Graph-IDs)
     * @param nodesReachable Zahl der erreichbaren Knoten vor CSE
     * @param nodesEmitted   Zahl der Knoten nach CSE (inklusive Eingaben, Uniforms, Sampler, Konstanten)
     * @param variables      Zahl der ausgegebenen Rechen-Variablen {@code n<k>}
     */
    public record Result(String glsl, List<Integer> order, int nodesReachable, int nodesEmitted, int variables) {

        /**
         * Kopiert die Ordnung.
         *
         * @param glsl           GLSL
         * @param order          Reihenfolge
         * @param nodesReachable erreichbare Knoten
         * @param nodesEmitted   Knoten nach CSE
         * @param variables      Variablenzahl
         */
        public Result {
            order = List.copyOf(order);
        }
    }

    /** Ungültiger Graph (Typfehler, fehlende Ausgabe, ungültiger Name). */
    public static final class GraphException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Beschreibung
         */
        public GraphException(String message) {
            super(message);
        }
    }

    /** Veränderlicher Shader-Graph (Builder). */
    public static final class Graph {
        private final List<Def> defs = new ArrayList<>();
        private final Map<String, Integer> outputs = new LinkedHashMap<>();

        /**
         * Erzeugt einen leeren Graphen.
         */
        public Graph() {
        }

        private Node add(Op op, Type type, String name, float[] values, int... args) {
            for (int a : args) {
                if (a < 0 || a >= defs.size()) {
                    throw new GraphException("Unbekannter Knoten " + a);
                }
            }
            defs.add(new Def(op, type, name, values, args));
            return new Node(defs.size() - 1);
        }

        private Type typeOf(Node n) {
            if (n.id() < 0 || n.id() >= defs.size()) {
                throw new GraphException("Unbekannter Knoten " + n.id());
            }
            Type t = defs.get(n.id()).type();
            if (t == null) {
                throw new GraphException("Sampler-Knoten " + n.id() + " ist kein Wert");
            }
            return t;
        }

        /**
         * Skalare Konstante.
         *
         * @param v Wert (endlich)
         * @return Knoten
         */
        public Node constant(float v) {
            return constant(new float[]{v});
        }

        /**
         * Vektorkonstante ({@code vec2..vec4}).
         *
         * @param values 2 bis 4 endliche Komponenten
         * @return Knoten
         */
        public Node constant(float... values) {
            if (values.length < 1 || values.length > 4) {
                throw new GraphException("Konstante mit " + values.length + " Komponenten");
            }
            for (float f : values) {
                if (!Float.isFinite(f)) {
                    throw new GraphException("Konstante nicht endlich");
                }
            }
            return add(Op.CONST, Type.ofComponents(values.length), "", values.clone());
        }

        /**
         * Varying-Eingabe des Fragment-Shaders.
         *
         * @param name Bezeichner
         * @param type Typ
         * @return Knoten
         */
        public Node input(String name, Type type) {
            return add(Op.INPUT, type, checkName(name), null);
        }

        /**
         * Uniform (im Block {@code Params}).
         *
         * @param name Bezeichner
         * @param type Typ
         * @return Knoten
         */
        public Node uniform(String name, Type type) {
            return add(Op.UNIFORM, type, checkName(name), null);
        }

        /**
         * 2D-Sampler.
         *
         * @param name Bezeichner
         * @return Knoten (nur für {@link #sample(Node, Node)} verwendbar)
         */
        public Node sampler(String name) {
            return add(Op.SAMPLER, null, checkName(name), null);
        }

        /**
         * Texturzugriff {@code texture(sampler, uv)}.
         *
         * @param sampler Sampler-Knoten
         * @param uv      {@code vec2}-Koordinate
         * @return {@code vec4}-Knoten
         */
        public Node sample(Node sampler, Node uv) {
            if (defs.get(sampler.id()).op() != Op.SAMPLER) {
                throw new GraphException("sample: erster Operand ist kein Sampler");
            }
            if (typeOf(uv) != Type.VEC2) {
                throw new GraphException("sample: uv muss vec2 sein");
            }
            return add(Op.SAMPLE, Type.VEC4, "", null, sampler.id(), uv.id());
        }

        /**
         * Komponentenweise Addition.
         *
         * @param a Operand
         * @param b Operand
         * @return Knoten
         */
        public Node add(Node a, Node b) {
            return arith(Op.ADD, a, b);
        }

        /**
         * Komponentenweise Subtraktion.
         *
         * @param a Operand
         * @param b Operand
         * @return Knoten
         */
        public Node sub(Node a, Node b) {
            return arith(Op.SUB, a, b);
        }

        /**
         * Komponentenweise Multiplikation.
         *
         * @param a Operand
         * @param b Operand
         * @return Knoten
         */
        public Node mul(Node a, Node b) {
            return arith(Op.MUL, a, b);
        }

        /**
         * Komponentenweise Division.
         *
         * @param a Operand
         * @param b Operand
         * @return Knoten
         */
        public Node div(Node a, Node b) {
            return arith(Op.DIV, a, b);
        }

        /**
         * Komponentenweises Maximum.
         *
         * @param a Operand
         * @param b Operand
         * @return Knoten
         */
        public Node max(Node a, Node b) {
            return arith(Op.MAX, a, b);
        }

        /**
         * Komponentenweises Minimum.
         *
         * @param a Operand
         * @param b Operand
         * @return Knoten
         */
        public Node min(Node a, Node b) {
            return arith(Op.MIN, a, b);
        }

        private Node arith(Op op, Node a, Node b) {
            Type ta = typeOf(a);
            Type tb = typeOf(b);
            Type result;
            if (ta == tb) {
                result = ta;
            } else if (tb == Type.FLOAT) {
                result = ta;
            } else if (ta == Type.FLOAT && (op == Op.ADD || op == Op.SUB || op == Op.MUL || op == Op.DIV)) {
                result = tb;
            } else {
                throw new GraphException(op + ": Typen " + ta + " und " + tb + " passen nicht zusammen");
            }
            return add(op, result, "", null, a.id(), b.id());
        }

        /**
         * Skalarprodukt.
         *
         * @param a Vektor
         * @param b Vektor gleichen Typs
         * @return {@code float}-Knoten
         */
        public Node dot(Node a, Node b) {
            Type t = typeOf(a);
            if (t == Type.FLOAT || t != typeOf(b)) {
                throw new GraphException("dot: gleiche Vektortypen erforderlich");
            }
            return add(Op.DOT, Type.FLOAT, "", null, a.id(), b.id());
        }

        /**
         * Normalisierung.
         *
         * @param a Vektor
         * @return Knoten gleichen Typs
         */
        public Node normalize(Node a) {
            if (typeOf(a) == Type.FLOAT) {
                throw new GraphException("normalize: Vektor erforderlich");
            }
            return add(Op.NORMALIZE, typeOf(a), "", null, a.id());
        }

        /**
         * Negation.
         *
         * @param a Operand
         * @return Knoten gleichen Typs
         */
        public Node negate(Node a) {
            return add(Op.NEGATE, typeOf(a), "", null, a.id());
        }

        /**
         * Begrenzung auf {@code [0, 1]}.
         *
         * @param a Operand
         * @return Knoten gleichen Typs
         */
        public Node saturate(Node a) {
            return add(Op.SATURATE, typeOf(a), "", null, a.id());
        }

        /**
         * Potenz {@code pow(a, b)}.
         *
         * @param a Basis
         * @param b Exponent gleichen Typs
         * @return Knoten
         */
        public Node pow(Node a, Node b) {
            if (typeOf(a) != typeOf(b)) {
                throw new GraphException("pow: gleiche Typen erforderlich");
            }
            return add(Op.POW, typeOf(a), "", null, a.id(), b.id());
        }

        /**
         * Lineare Interpolation {@code mix(a, b, t)}.
         *
         * @param a Start
         * @param b Ende gleichen Typs
         * @param t {@code float} oder gleicher Typ
         * @return Knoten
         */
        public Node mix(Node a, Node b, Node t) {
            if (typeOf(a) != typeOf(b) || (typeOf(t) != Type.FLOAT && typeOf(t) != typeOf(a))) {
                throw new GraphException("mix: Typen passen nicht");
            }
            return add(Op.MIX, typeOf(a), "", null, a.id(), b.id(), t.id());
        }

        /**
         * Swizzle, z. B. {@code "xyz"}.
         *
         * @param a    Vektor
         * @param mask 1 bis 4 Komponenten aus {@code xyzw}
         * @return Knoten
         */
        public Node swizzle(Node a, String mask) {
            int n = typeOf(a).components();
            if (mask.isEmpty() || mask.length() > 4 || !mask.chars().allMatch(c -> "xyzw".indexOf(c) >= 0
                    && "xyzw".indexOf(c) < n)) {
                throw new GraphException("swizzle '" + mask + "' ungültig für " + typeOf(a));
            }
            return add(Op.SWIZZLE, Type.ofComponents(mask.length()), mask, null, a.id());
        }

        /**
         * Baut einen Vektor aus Teilen, z. B. {@code vec4(rgb, 1.0)}.
         *
         * @param parts Teile mit insgesamt 2 bis 4 Komponenten
         * @return Knoten
         */
        public Node compose(Node... parts) {
            int total = 0;
            int[] args = new int[parts.length];
            for (int i = 0; i < parts.length; i++) {
                total += typeOf(parts[i]).components();
                args[i] = parts[i].id();
            }
            if (total < 2 || total > 4) {
                throw new GraphException("compose: " + total + " Komponenten");
            }
            return add(Op.COMPOSE, Type.ofComponents(total), "", null, args);
        }

        /**
         * Legt eine Fragment-Ausgabe fest.
         *
         * @param name  Bezeichner
         * @param value {@code vec4}-Knoten
         */
        public void output(String name, Node value) {
            checkName(name);
            if (typeOf(value) != Type.VEC4) {
                throw new GraphException("Ausgabe " + name + " muss vec4 sein");
            }
            if (outputs.putIfAbsent(name, value.id()) != null) {
                throw new GraphException("Ausgabe " + name + " doppelt");
            }
        }

        /**
         * Argument-Knoten eines Knotens (paketsichtbar für Tests der Ordnung).
         *
         * @param id Knotennummer
         * @return Argument-IDs in Operandenreihenfolge
         */
        int[] argsOf(int id) {
            return defs.get(id).args().clone();
        }

        /**
         * Anzahl der Knoten (inklusive nicht erreichbarer).
         *
         * @return Knotenzahl
         */
        public int nodeCount() {
            return defs.size();
        }

        private static String checkName(String name) {
            if (!IDENTIFIER.matcher(name).matches() || name.startsWith("gl_") || name.matches("n[0-9]+")) {
                throw new GraphException("Ungültiger Bezeichner: " + name);
            }
            return name;
        }
    }

    private ShaderGraphCompiler() {
    }

    /**
     * Kompiliert den Graphen zu GLSL 450.
     *
     * @param graph Graph mit mindestens einer Ausgabe
     * @return Ergebnis
     * @throws GraphException bei fehlender Ausgabe oder widersprüchlichen Deklarationen
     */
    public static Result compile(Graph graph) {
        if (graph.outputs.isEmpty()) {
            throw new GraphException("Graph ohne Ausgabe");
        }
        List<Integer> order = topologicalOrder(graph);
        Map<String, Integer> canonicalByKey = new HashMap<>();
        Map<Integer, int[]> canonArgs = new HashMap<>();
        int[] canon = new int[graph.defs.size()];
        Arrays.fill(canon, -1);
        List<Integer> kept = new ArrayList<>();
        for (int id : order) {
            Def d = graph.defs.get(id);
            int[] args = Arrays.stream(d.args()).map(a -> canon[a]).toArray();
            if ((d.op() == Op.ADD || d.op() == Op.MUL || d.op() == Op.MAX || d.op() == Op.MIN)
                    && args[0] > args[1]) {
                int t = args[0];
                args[0] = args[1];
                args[1] = t;
            }
            String key = d.op() + "|" + d.type() + "|" + d.name() + "|" + Arrays.toString(d.values()) + "|"
                    + Arrays.toString(args);
            Integer existing = canonicalByKey.putIfAbsent(key, id);
            if (existing != null) {
                canon[id] = existing;
                continue;
            }
            canon[id] = id;
            kept.add(id);
            canonArgs.put(id, args);
        }
        String glsl = emit(graph, kept, canon, canonArgs);
        long variables = kept.stream().filter(i -> isComputed(graph.defs.get(i).op())).count();
        return new Result(glsl, order, order.size(), kept.size(), (int) variables);
    }

    private static boolean isComputed(Op op) {
        return op != Op.CONST && op != Op.INPUT && op != Op.UNIFORM && op != Op.SAMPLER;
    }

    /** Iterative Tiefensuche (Post-Order) ab den Ausgaben: Argumente stehen immer vor ihrem Verbraucher. */
    private static List<Integer> topologicalOrder(Graph graph) {
        boolean[] done = new boolean[graph.defs.size()];
        boolean[] onStack = new boolean[graph.defs.size()];
        List<Integer> order = new ArrayList<>();
        for (int root : graph.outputs.values()) {
            Deque<int[]> stack = new ArrayDeque<>();
            stack.push(new int[]{root, 0});
            while (!stack.isEmpty()) {
                int[] top = stack.peek();
                int id = top[0];
                if (done[id]) {
                    stack.pop();
                    continue;
                }
                onStack[id] = true;
                int[] args = graph.defs.get(id).args();
                if (top[1] < args.length) {
                    int child = args[top[1]++];
                    if (onStack[child] && !done[child]) {
                        throw new GraphException("Zyklus im Shader-Graph bei Knoten " + child);
                    }
                    if (!done[child]) {
                        stack.push(new int[]{child, 0});
                    }
                } else {
                    done[id] = true;
                    onStack[id] = false;
                    order.add(id);
                    stack.pop();
                }
            }
        }
        return order;
    }

    private static String emit(Graph graph, List<Integer> kept, int[] canon, Map<Integer, int[]> canonArgs) {
        Map<String, Type> declared = new HashMap<>();
        Map<Integer, String> names = new HashMap<>();
        StringBuilder inputs = new StringBuilder();
        StringBuilder uniforms = new StringBuilder();
        StringBuilder samplers = new StringBuilder();
        int inputIndex = 0;
        int samplerIndex = 0;
        int variable = 0;
        for (int id : kept) {
            Def d = graph.defs.get(id);
            switch (d.op()) {
                case INPUT -> {
                    claim(declared, d.name(), d.type());
                    inputs.append("layout(location = ").append(inputIndex++).append(") in ").append(d.type().glsl())
                            .append(' ').append(d.name()).append(";\n");
                    names.put(id, d.name());
                }
                case UNIFORM -> {
                    claim(declared, d.name(), d.type());
                    uniforms.append("    ").append(d.type().glsl()).append(' ').append(d.name()).append(";\n");
                    names.put(id, d.name());
                }
                case SAMPLER -> {
                    claim(declared, d.name(), null);
                    samplers.append("layout(binding = ").append(1 + samplerIndex++)
                            .append(") uniform sampler2D ").append(d.name()).append(";\n");
                    names.put(id, d.name());
                }
                case CONST -> names.put(id, literal(d));
                default -> names.put(id, "n" + (++variable));
            }
        }
        StringBuilder outs = new StringBuilder();
        int outIndex = 0;
        for (String out : graph.outputs.keySet()) {
            claim(declared, out, Type.VEC4);
            outs.append("layout(location = ").append(outIndex++).append(") out vec4 ").append(out).append(";\n");
        }
        StringBuilder body = new StringBuilder();
        for (int id : kept) {
            Def d = graph.defs.get(id);
            if (!isComputed(d.op())) {
                continue;
            }
            int[] a = canonArgs.get(id);
            String[] x = new String[a.length];
            for (int i = 0; i < a.length; i++) {
                x[i] = names.get(a[i]);
            }
            String expr = switch (d.op()) {
                case ADD -> x[0] + " + " + x[1];
                case SUB -> x[0] + " - " + x[1];
                case MUL -> x[0] + " * " + x[1];
                case DIV -> x[0] + " / " + x[1];
                case DOT -> "dot(" + x[0] + ", " + x[1] + ")";
                case NORMALIZE -> "normalize(" + x[0] + ")";
                case NEGATE -> "-" + x[0];
                case POW -> "pow(" + x[0] + ", " + x[1] + ")";
                case MAX -> "max(" + x[0] + ", " + x[1] + ")";
                case MIN -> "min(" + x[0] + ", " + x[1] + ")";
                case MIX -> "mix(" + x[0] + ", " + x[1] + ", " + x[2] + ")";
                case SATURATE -> "clamp(" + x[0] + ", 0.0, 1.0)";
                case SWIZZLE -> x[0] + "." + d.name();
                case COMPOSE -> d.type().glsl() + "(" + String.join(", ", x) + ")";
                case SAMPLE -> "texture(" + x[0] + ", " + x[1] + ")";
                default -> throw new IllegalStateException(String.valueOf(d.op()));
            };
            body.append("    ").append(d.type().glsl()).append(' ').append(names.get(id)).append(" = ")
                    .append(expr).append(";\n");
        }
        for (Map.Entry<String, Integer> out : graph.outputs.entrySet()) {
            body.append("    ").append(out.getKey()).append(" = ").append(names.get(canon[out.getValue()]))
                    .append(";\n");
        }
        StringBuilder sb = new StringBuilder("#version 450\n// Generiert von ShaderGraphCompiler (#4637)\n");
        sb.append(inputs);
        if (uniforms.length() > 0) {
            sb.append("layout(std140, binding = 0) uniform Params {\n").append(uniforms).append("};\n");
        }
        sb.append(samplers).append(outs).append("\nvoid main() {\n").append(body).append("}\n");
        return sb.toString();
    }

    private static void claim(Map<String, Type> declared, String name, Type type) {
        if (declared.containsKey(name)) {
            throw new GraphException("Bezeichner " + name + " doppelt oder mit widersprüchlichem Typ deklariert");
        }
        declared.put(name, type);
    }

    private static String literal(Def d) {
        float[] v = d.values();
        String[] parts = new String[v.length];
        for (int i = 0; i < v.length; i++) {
            parts[i] = Float.toString(v[i]);
        }
        if (v.length == 1) {
            return v[0] < 0 || (v[0] == 0 && 1 / v[0] < 0) ? "(" + parts[0] + ")" : parts[0];
        }
        return d.type().glsl() + "(" + String.join(", ", parts) + ")";
    }

    // ---------------------------------------------------------------------------------------------------------
    // SPIR-V über shaderc (glslc)
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Sucht {@code glslc} (shaderc-Kommandozeile) im {@code PATH}.
     *
     * @return Pfad, falls vorhanden
     */
    public static Optional<Path> findGlslc() {
        String path = System.getenv("PATH");
        if (path == null) {
            return Optional.empty();
        }
        for (String dir : path.split(File.pathSeparator)) {
            for (String suffix : new String[]{"", ".exe"}) {
                Path candidate = Path.of(dir, "glslc" + suffix);
                if (Files.isExecutable(candidate)) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Kompiliert einen generierten Fragment-Shader mit {@code glslc --target-env=vulkan1.2} zu SPIR-V.
     *
     * @param glsl GLSL-450-Fragment-Shader
     * @return SPIR-V-Binärdaten (Little-Endian)
     * @throws IOException wenn {@code glslc} fehlt, nicht fehlerfrei durchläuft oder Dateifehler auftreten
     */
    public static byte[] toSpirv(String glsl) throws IOException {
        Objects.requireNonNull(glsl, "glsl");
        Path glslc = findGlslc().orElseThrow(() -> new IOException("glslc nicht im PATH"));
        Path dir = Files.createTempDirectory("kagayaki-shadergraph");
        Path src = dir.resolve("graph.frag");
        Path spv = dir.resolve("graph.spv");
        try {
            Files.writeString(src, glsl, StandardCharsets.UTF_8);
            Process process = new ProcessBuilder(glslc.toString(), "--target-env=vulkan1.2", src.toString(), "-o",
                    spv.toString()).redirectErrorStream(true).start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!process.waitFor(60, TimeUnit.SECONDS) || process.exitValue() != 0) {
                throw new IOException("glslc fehlgeschlagen: " + output);
            }
            return Files.readAllBytes(spv);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Unterbrochen: glslc", e);
        } finally {
            Files.deleteIfExists(src);
            Files.deleteIfExists(spv);
            Files.deleteIfExists(dir);
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // PBR-Standardgraph
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Baut den PBR-Standardgraphen (Cook-Torrance: GGX-NDF, Smith-Schlick-Geometrie, Schlick-Fresnel, eine
     * gerichtete Lichtquelle und Umgebungsterm). Gemeinsame Teilausdrücke (z. B. {@code N·L}) werden bewusst
     * mehrfach angelegt — die CSE des Compilers fasst sie zusammen.
     *
     * @return Graph mit der Ausgabe {@code outColor}
     */
    public static Graph pbrStandardGraph() {
        Graph g = new Graph();
        Node uv = g.input("v_uv", Type.VEC2);
        Node normal = g.input("v_normal", Type.VEC3);
        Node worldPos = g.input("v_worldPos", Type.VEC3);
        Node metallic = g.uniform("u_metallic", Type.FLOAT);
        Node roughness = g.uniform("u_roughness", Type.FLOAT);
        Node lightDir = g.uniform("u_lightDir", Type.VEC3);
        Node lightColor = g.uniform("u_lightColor", Type.VEC3);
        Node camPos = g.uniform("u_camPos", Type.VEC3);
        Node base = g.sampler("u_baseColor");

        Node albedo = g.swizzle(g.sample(base, uv), "xyz");
        Node n = g.normalize(normal);
        Node v = g.normalize(g.sub(camPos, worldPos));
        Node l = g.normalize(g.negate(lightDir));
        Node h = g.normalize(g.add(l, v));
        Node nl = g.max(g.dot(n, l), g.constant(0.0f));
        Node nv = g.max(g.dot(n, v), g.constant(0.0001f));
        Node nh = g.max(g.dot(n, h), g.constant(0.0f));
        Node hv = g.max(g.dot(h, v), g.constant(0.0f));

        Node a = g.mul(roughness, roughness);
        Node a2 = g.mul(a, a);
        Node d = g.add(g.mul(g.mul(nh, nh), g.sub(a2, g.constant(1.0f))), g.constant(1.0f));
        Node ndf = g.div(a2, g.mul(g.mul(g.constant(3.1415927f), d), d));
        Node k = g.div(g.mul(g.add(roughness, g.constant(1.0f)), g.add(roughness, g.constant(1.0f))),
                g.constant(8.0f));
        Node gl = g.div(nl, g.add(g.mul(nl, g.sub(g.constant(1.0f), k)), k));
        Node gv = g.div(g.max(g.dot(n, v), g.constant(0.0001f)),
                g.add(g.mul(g.max(g.dot(n, v), g.constant(0.0001f)), g.sub(g.constant(1.0f), k)), k));
        Node geometry = g.mul(gl, gv);
        Node f0 = g.mix(g.constant(0.04f, 0.04f, 0.04f), albedo, metallic);
        Node one3 = g.constant(1.0f, 1.0f, 1.0f);
        Node fresnel = g.add(f0, g.mul(g.sub(one3, f0), g.pow(g.sub(g.constant(1.0f), hv), g.constant(5.0f))));
        Node specular = g.div(g.mul(g.mul(ndf, geometry), fresnel),
                g.add(g.mul(g.mul(g.constant(4.0f), nv), nl), g.constant(0.0001f)));
        Node kd = g.mul(g.sub(one3, fresnel), g.sub(g.constant(1.0f), metallic));
        Node diffuse = g.div(g.mul(kd, albedo), g.constant(3.1415927f));
        Node lit = g.mul(g.mul(g.add(diffuse, specular), lightColor), g.max(g.dot(n, l), g.constant(0.0f)));
        Node color = g.add(lit, g.mul(albedo, g.constant(0.03f)));
        g.output("outColor", g.compose(color, g.constant(1.0f)));
        return g;
    }
}
