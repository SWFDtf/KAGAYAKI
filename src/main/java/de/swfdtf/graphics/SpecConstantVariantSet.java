package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Specialization-Constant-Permutationen ({@code #4641}): Ersetzt Präprozessor-Varianten ({@code #ifdef}, ein
 * SPIR-V-Modul je Kombination) durch genau <b>ein</b> Modul mit {@code layout(constant_id = N) const}-Konstanten für
 * Feature-Toggles wie Normal-Map, Alpha-Test und Schattenqualität. Die Variante entsteht erst bei der
 * Pipeline-Erzeugung über {@link Specialization} ({@code VkSpecializationInfo}).
 *
 * <p>Das Kompilieren läuft über den {@link ModuleCompiler}; ohne {@code glslang}/{@code shaderc} im Build liefert
 * {@link SimulatedSpirvCompiler} eine zählende Referenz.</p>
 */
public final class SpecConstantVariantSet {

    /** Typ einer Specialization-Konstante. */
    public enum Type {
        /** {@code bool} (als {@code VkBool32}). */
        BOOL,
        /** {@code int}. */
        INT
    }

    /**
     * Ein Feature-Toggle.
     *
     * @param name GLSL-Name der Konstante (z. B. {@code NORMAL_MAP})
     * @param constantId {@code constant_id}
     * @param type Typ
     * @param valueCount Anzahl gültiger Werte (Bool: 2; Int: {@code 0..valueCount-1})
     */
    public record Toggle(String name, int constantId, Type type, int valueCount) {

        /** Prüft die Felder. */
        public Toggle {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(type, "type");
            if (valueCount < 2 || (type == Type.BOOL && valueCount != 2)) {
                throw new IllegalArgumentException("valueCount ungültig für " + name);
            }
        }
    }

    /** Übersetzt GLSL zu einem SPIR-V-Modul. */
    @FunctionalInterface
    public interface ModuleCompiler {

        /**
         * Kompiliert eine Shader-Quelle.
         *
         * @param shaderName Name (für Diagnose)
         * @param glslSource Vulkan-GLSL-Quelle
         * @return Handle des SPIR-V-Moduls
         */
        long compile(String shaderName, String glslSource);
    }

    /**
     * Eintrag einer {@code VkSpecializationMapEntry}.
     *
     * @param constantId {@code constant_id}
     * @param offset Byte-Offset in den Daten
     * @param size Größe in Bytes
     */
    public record MapEntry(int constantId, int offset, int size) {
    }

    /**
     * Pipeline-Spezialisierung ({@code VkSpecializationInfo}).
     *
     * @param module SPIR-V-Modul (immer dasselbe)
     * @param entries Map-Einträge
     * @param data Konstantenwerte (Little Endian, je 4 Bytes)
     * @param values lesbare Werte je Toggle-Name
     */
    public record Specialization(long module, List<MapEntry> entries, byte[] data, Map<String, Integer> values) {
    }

    private final String name;
    private final List<Toggle> toggles;
    private final ModuleCompiler compiler;
    private final String body;
    private long module;
    private boolean compiled;
    private final Map<Map<String, Integer>, Specialization> cache = new LinkedHashMap<>();

    /**
     * Erzeugt eine Variantenmenge.
     *
     * @param name Shader-Name
     * @param toggles Toggles (eindeutige Namen und {@code constant_id})
     * @param body GLSL-Körper (ab {@code void main()}), der die Toggles als Konstanten verwendet
     * @param compiler Modul-Compiler
     */
    public SpecConstantVariantSet(String name, List<Toggle> toggles, String body, ModuleCompiler compiler) {
        this.name = Objects.requireNonNull(name, "name");
        this.toggles = List.copyOf(toggles);
        this.body = Objects.requireNonNull(body, "body");
        this.compiler = Objects.requireNonNull(compiler, "compiler");
        long distinctIds = this.toggles.stream().map(Toggle::constantId).distinct().count();
        long distinctNames = this.toggles.stream().map(Toggle::name).distinct().count();
        if (distinctIds != this.toggles.size() || distinctNames != this.toggles.size()) {
            throw new IllegalArgumentException("Toggle-Namen und constant_id müssen eindeutig sein");
        }
    }

    /**
     * Erzeugt die Variantenmenge des Standard-Materials: Normal-Map, Alpha-Test, Schattenqualität (4 Stufen),
     * Emissive und Vertex-Farbe — 2·2·4·2·2 = 64 Präprozessor-Kombinationen.
     *
     * @param compiler Modul-Compiler
     * @return Variantenmenge
     */
    public static SpecConstantVariantSet standardMaterial(ModuleCompiler compiler) {
        return new SpecConstantVariantSet("standard_material", standardMaterialToggles(), STANDARD_BODY, compiler);
    }

    /**
     * Liefert die Toggles des Standard-Materials.
     *
     * @return Toggle-Liste
     */
    public static List<Toggle> standardMaterialToggles() {
        return List.of(
                new Toggle("NORMAL_MAP", 0, Type.BOOL, 2),
                new Toggle("ALPHA_TEST", 1, Type.BOOL, 2),
                new Toggle("SHADOW_QUALITY", 2, Type.INT, 4),
                new Toggle("EMISSIVE", 3, Type.BOOL, 2),
                new Toggle("VERTEX_COLOR", 4, Type.BOOL, 2));
    }

    private static final String STANDARD_BODY = String.join("\n",
            "layout(location = 0) in vec2 uv;",
            "layout(location = 1) in vec4 vertexColor;",
            "layout(location = 0) out vec4 outColor;",
            "layout(set = 0, binding = 0) uniform sampler2D albedoMap;",
            "layout(set = 0, binding = 1) uniform sampler2D normalMap;",
            "void main() {",
            "    vec4 c = texture(albedoMap, uv);",
            "    if (ALPHA_TEST && c.a < 0.5) { discard; }",
            "    if (VERTEX_COLOR) { c *= vertexColor; }",
            "    if (NORMAL_MAP) { c.rgb *= texture(normalMap, uv).z; }",
            "    float shadow = 1.0;",
            "    for (int i = 0; i < SHADOW_QUALITY * 4; i++) { shadow -= 0.01; }",
            "    if (EMISSIVE) { c.rgb += vec3(0.1); }",
            "    outColor = vec4(c.rgb * shadow, c.a);",
            "}");

    private String header(boolean asSpecConstants, Map<String, Integer> fixed) {
        StringBuilder sb = new StringBuilder("#version 450\n");
        for (Toggle t : toggles) {
            String glslType = t.type() == Type.BOOL ? "bool" : "int";
            if (asSpecConstants) {
                sb.append("layout(constant_id = ").append(t.constantId()).append(") const ").append(glslType)
                        .append(' ').append(t.name()).append(" = ").append(t.type() == Type.BOOL ? "false" : "0")
                        .append(";\n");
            } else {
                int v = fixed.get(t.name());
                sb.append("const ").append(glslType).append(' ').append(t.name()).append(" = ")
                        .append(t.type() == Type.BOOL ? (v != 0 ? "true" : "false") : Integer.toString(v))
                        .append(";\n");
            }
        }
        return sb.toString();
    }

    /**
     * Liefert die Quelle des einen Spezialisierungs-Moduls (ohne Präprozessor-Verzweigungen).
     *
     * @return GLSL-Quelle
     */
    public String source() {
        return header(true, Map.of()) + body + "\n";
    }

    /**
     * Liefert das (einmalig kompilierte) SPIR-V-Modul.
     *
     * @return Modul-Handle
     */
    public synchronized long module() {
        if (!compiled) {
            module = compiler.compile(name, source());
            compiled = true;
        }
        return module;
    }

    /**
     * Liefert die Zahl möglicher Toggle-Kombinationen (= Modulzahl der Präprozessor-Variante).
     *
     * @return Produkt der Wertezahlen
     */
    public int variantCount() {
        int n = 1;
        for (Toggle t : toggles) {
            n *= t.valueCount();
        }
        return n;
    }

    /**
     * Zahl der mit diesem Satz erzeugten SPIR-V-Module.
     *
     * @return 0 vor dem ersten Zugriff, danach 1
     */
    public synchronized int compiledModuleCount() {
        return compiled ? 1 : 0;
    }

    /**
     * Erzeugt (und cached) die Spezialisierung für eine Toggle-Belegung; fehlende Toggles sind 0/{@code false}.
     *
     * @param values Werte je Toggle-Name (Bool: 0/1)
     * @return Spezialisierung auf das eine Modul
     * @throws IllegalArgumentException bei unbekanntem Toggle oder Wert außerhalb des Bereichs
     */
    public synchronized Specialization specialize(Map<String, Integer> values) {
        Map<String, Integer> key = complete(values);
        Specialization cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        List<MapEntry> entries = new ArrayList<>();
        ByteBuffer data = ByteBuffer.allocate(toggles.size() * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (Toggle t : toggles) {
            entries.add(new MapEntry(t.constantId(), data.position(), 4));
            data.putInt(key.get(t.name()));
        }
        Specialization s = new Specialization(module(), List.copyOf(entries), data.array(), key);
        cache.put(key, s);
        return s;
    }

    private Map<String, Integer> complete(Map<String, Integer> values) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String k : values.keySet()) {
            if (toggles.stream().noneMatch(t -> t.name().equals(k))) {
                throw new IllegalArgumentException("Unbekannter Toggle: " + k);
            }
        }
        for (Toggle t : toggles) {
            int v = values.getOrDefault(t.name(), 0);
            if (v < 0 || v >= t.valueCount()) {
                throw new IllegalArgumentException("Wert außerhalb des Bereichs für " + t.name() + ": " + v);
            }
            out.put(t.name(), v);
        }
        return out;
    }

    /**
     * Baseline der alten Präprozessor-Strategie: kompiliert für jede Toggle-Kombination ein eigenes Modul.
     *
     * @param legacyCompiler Compiler (zählt die Module)
     * @return Handles aller Varianten-Module
     */
    public List<Long> compileAllPreprocessorVariants(ModuleCompiler legacyCompiler) {
        List<Long> modules = new ArrayList<>();
        int total = variantCount();
        for (int combo = 0; combo < total; combo++) {
            Map<String, Integer> fixed = new LinkedHashMap<>();
            int rest = combo;
            for (Toggle t : toggles) {
                fixed.put(t.name(), rest % t.valueCount());
                rest /= t.valueCount();
            }
            modules.add(legacyCompiler.compile(name + "#" + combo, header(false, fixed) + body + "\n"));
        }
        return modules;
    }

    /**
     * Liefert die Toggles.
     *
     * @return unveränderliche Liste
     */
    public List<Toggle> toggles() {
        return toggles;
    }

    /**
     * Zahl der erzeugten Spezialisierungen (Pipeline-Schlüssel).
     *
     * @return Anzahl gecachter Spezialisierungen
     */
    public synchronized int specializationCount() {
        return cache.size();
    }
}
