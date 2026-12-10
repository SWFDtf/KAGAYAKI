package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SPIR-V-Reflection für Descriptor-Layouts ({@code #4640}): liest Descriptor-Bindings, Push-Constant-Ranges und
 * Specialization-Constants direkt aus dem SPIR-V-Binärformat — ohne externe Bibliothek.
 *
 * <p>Das Ergebnis ({@link Reflection}) lässt sich deterministisch als JSON ausgeben ({@link Reflection#toJson()}),
 * sortiert nach {@code (set, binding)} bzw. Spec-ID. Die Stage-Masken entsprechen {@code VkShaderStageFlagBits}.
 * Unterstützt werden Uniform-/Storage-Buffer, (kombinierte) Sampler/Images, Texel-Buffer, Input-Attachments und
 * Acceleration-Structures sowie Arrays (Länge {@code 0} = Runtime-Array/bindless).</p>
 */
public final class SpirvReflector {

    /** {@code VK_SHADER_STAGE_VERTEX_BIT}. */
    public static final int STAGE_VERTEX = 0x1;
    /** {@code VK_SHADER_STAGE_FRAGMENT_BIT}. */
    public static final int STAGE_FRAGMENT = 0x10;
    /** {@code VK_SHADER_STAGE_COMPUTE_BIT}. */
    public static final int STAGE_COMPUTE = 0x20;

    private static final int MAGIC = 0x07230203;
    private static final int OP_ENTRY_POINT = 15;
    private static final int OP_NAME = 5;
    private static final int OP_TYPE_BOOL = 20;
    private static final int OP_TYPE_INT = 21;
    private static final int OP_TYPE_FLOAT = 22;
    private static final int OP_TYPE_VECTOR = 23;
    private static final int OP_TYPE_MATRIX = 24;
    private static final int OP_TYPE_IMAGE = 25;
    private static final int OP_TYPE_SAMPLER = 26;
    private static final int OP_TYPE_SAMPLED_IMAGE = 27;
    private static final int OP_TYPE_ARRAY = 28;
    private static final int OP_TYPE_RUNTIME_ARRAY = 29;
    private static final int OP_TYPE_STRUCT = 30;
    private static final int OP_TYPE_POINTER = 32;
    private static final int OP_SPEC_CONSTANT_TRUE = 48;
    private static final int OP_SPEC_CONSTANT_FALSE = 49;
    private static final int OP_SPEC_CONSTANT = 50;
    private static final int OP_CONSTANT = 43;
    private static final int OP_VARIABLE = 59;
    private static final int OP_DECORATE = 71;
    private static final int OP_MEMBER_DECORATE = 72;
    private static final int OP_TYPE_ACCELERATION_STRUCTURE = 5341;

    private static final int DEC_SPEC_ID = 1;
    private static final int DEC_BLOCK = 2;
    private static final int DEC_BUFFER_BLOCK = 3;
    private static final int DEC_ARRAY_STRIDE = 6;
    private static final int DEC_MATRIX_STRIDE = 7;
    private static final int DEC_BINDING = 33;
    private static final int DEC_DESCRIPTOR_SET = 34;
    private static final int DEC_OFFSET = 35;

    private static final int SC_UNIFORM_CONSTANT = 0;
    private static final int SC_UNIFORM = 2;
    private static final int SC_PUSH_CONSTANT = 9;
    private static final int SC_STORAGE_BUFFER = 12;

    private static final int DIM_BUFFER = 5;
    private static final int DIM_SUBPASS_DATA = 6;

    /** Descriptor-Typ ({@code VkDescriptorType}). */
    public enum DescriptorType {
        /** {@code VK_DESCRIPTOR_TYPE_SAMPLER}. */
        SAMPLER,
        /** {@code VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER}. */
        COMBINED_IMAGE_SAMPLER,
        /** {@code VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE}. */
        SAMPLED_IMAGE,
        /** {@code VK_DESCRIPTOR_TYPE_STORAGE_IMAGE}. */
        STORAGE_IMAGE,
        /** {@code VK_DESCRIPTOR_TYPE_UNIFORM_TEXEL_BUFFER}. */
        UNIFORM_TEXEL_BUFFER,
        /** {@code VK_DESCRIPTOR_TYPE_STORAGE_TEXEL_BUFFER}. */
        STORAGE_TEXEL_BUFFER,
        /** {@code VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER}. */
        UNIFORM_BUFFER,
        /** {@code VK_DESCRIPTOR_TYPE_STORAGE_BUFFER}. */
        STORAGE_BUFFER,
        /** {@code VK_DESCRIPTOR_TYPE_INPUT_ATTACHMENT}. */
        INPUT_ATTACHMENT,
        /** {@code VK_DESCRIPTOR_TYPE_ACCELERATION_STRUCTURE_KHR}. */
        ACCELERATION_STRUCTURE
    }

    /** Skalartyp einer Specialization-Constant. */
    public enum SpecKind {
        /** {@code bool}. */
        BOOL,
        /** Vorzeichenbehaftete Ganzzahl. */
        INT,
        /** Vorzeichenlose Ganzzahl. */
        UINT,
        /** Gleitkommazahl. */
        FLOAT
    }

    /**
     * Descriptor-Binding.
     *
     * @param set     Descriptor-Set
     * @param binding Binding-Nummer
     * @param type    Descriptor-Typ
     * @param count   Array-Länge ({@code 1} = kein Array, {@code 0} = Runtime-Array)
     * @param name    Variablenname (bei anonymen Blöcken der Blockname)
     * @param stages  {@code VkShaderStageFlags}
     */
    public record Binding(int set, int binding, DescriptorType type, int count, String name, int stages) {
    }

    /**
     * Push-Constant-Range ({@code VkPushConstantRange}).
     *
     * @param offset Start in Bytes
     * @param size   Größe in Bytes (auf 4 aufgerundet)
     * @param stages {@code VkShaderStageFlags}
     * @param name   Name der Variablen bzw. des Blocks
     */
    public record PushConstantRange(int offset, int size, int stages, String name) {
    }

    /**
     * Specialization-Constant.
     *
     * @param constantId {@code SpecId}
     * @param kind       Skalartyp
     * @param bitWidth   Breite des Typs in Bits
     * @param bits       Standardwert als rohe Bits (bei {@code bool}: 0/1)
     * @param name       Name oder leer
     */
    public record SpecConstant(int constantId, SpecKind kind, int bitWidth, long bits, String name) {

        /**
         * Liefert den Standardwert als Java-Objekt.
         *
         * @return {@link Boolean}, {@link Integer}, {@link Long}, {@link Float} oder {@link Double}
         */
        public Object defaultValue() {
            return switch (kind) {
                case BOOL -> bits != 0;
                case INT, UINT -> bitWidth == 64 ? (Object) bits : (Object) (int) bits;
                case FLOAT -> bitWidth == 64 ? (Object) Double.longBitsToDouble(bits)
                        : (Object) Float.intBitsToFloat((int) bits);
            };
        }
    }

    /**
     * Ergebnis der Reflection eines Moduls.
     *
     * @param entryPoints    Namen der Entry-Points
     * @param stages         Vereinigung der Stage-Masken aller Entry-Points
     * @param bindings       Bindings sortiert nach {@code (set, binding)}
     * @param pushConstants  Push-Constant-Ranges
     * @param specConstants  Specialization-Constants sortiert nach {@code constantId}
     */
    public record Reflection(List<String> entryPoints, int stages, List<Binding> bindings,
                             List<PushConstantRange> pushConstants, List<SpecConstant> specConstants) {

        /**
         * Kopiert die Listen.
         *
         * @param entryPoints   Entry-Points
         * @param stages        Stage-Maske
         * @param bindings      Bindings
         * @param pushConstants Push-Constant-Ranges
         * @param specConstants Specialization-Constants
         */
        public Reflection {
            entryPoints = List.copyOf(entryPoints);
            bindings = List.copyOf(bindings);
            pushConstants = List.copyOf(pushConstants);
            specConstants = List.copyOf(specConstants);
        }

        /**
         * Gibt die Reflection als deterministisches JSON aus (stabile Schlüssel- und Listenreihenfolge).
         *
         * @return JSON-Text
         */
        public String toJson() {
            StringBuilder sb = new StringBuilder(256);
            sb.append("{\"entryPoints\":[");
            for (int i = 0; i < entryPoints.size(); i++) {
                sb.append(i == 0 ? "" : ",").append('"').append(escape(entryPoints.get(i))).append('"');
            }
            sb.append("],\"stages\":").append(stages).append(",\"bindings\":[");
            for (int i = 0; i < bindings.size(); i++) {
                Binding b = bindings.get(i);
                sb.append(i == 0 ? "" : ",").append("{\"set\":").append(b.set()).append(",\"binding\":")
                        .append(b.binding()).append(",\"type\":\"").append(b.type()).append("\",\"count\":")
                        .append(b.count()).append(",\"name\":\"").append(escape(b.name())).append("\",\"stages\":")
                        .append(b.stages()).append('}');
            }
            sb.append("],\"pushConstants\":[");
            for (int i = 0; i < pushConstants.size(); i++) {
                PushConstantRange p = pushConstants.get(i);
                sb.append(i == 0 ? "" : ",").append("{\"offset\":").append(p.offset()).append(",\"size\":")
                        .append(p.size()).append(",\"stages\":").append(p.stages()).append(",\"name\":\"")
                        .append(escape(p.name())).append("\"}");
            }
            sb.append("],\"specConstants\":[");
            for (int i = 0; i < specConstants.size(); i++) {
                SpecConstant s = specConstants.get(i);
                sb.append(i == 0 ? "" : ",").append("{\"id\":").append(s.constantId()).append(",\"kind\":\"")
                        .append(s.kind()).append("\",\"bitWidth\":").append(s.bitWidth()).append(",\"bits\":")
                        .append(s.bits()).append(",\"name\":\"").append(escape(s.name())).append("\"}");
            }
            return sb.append("]}").toString();
        }

        private static String escape(String s) {
            return s.replace("\\", "\\\\").replace("\"", "\\\"");
        }
    }

    /** Ungültiges oder nicht unterstütztes SPIR-V-Modul. */
    public static final class SpirvFormatException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Beschreibung
         */
        public SpirvFormatException(String message) {
            super(message);
        }
    }

    /** Typinformation eines {@code OpType*}. */
    private static final class Type {
        int op;
        int width;
        boolean signed;
        int component;
        int count;
        int lengthId;
        int pointee;
        int storageClass;
        int dim;
        int sampled;
        List<Integer> members = new ArrayList<>();
        boolean block;
        boolean bufferBlock;
    }

    private SpirvReflector() {
    }

    /**
     * Reflektiert ein Modul aus Bytes (Little-Endian, wie von {@code glslc} geschrieben).
     *
     * @param spirv SPIR-V-Binärdaten
     * @return Reflection
     * @throws SpirvFormatException bei ungültigem Modul
     */
    public static Reflection reflect(byte[] spirv) {
        if (spirv.length < 20 || spirv.length % 4 != 0) {
            throw new SpirvFormatException("SPIR-V-Länge ungültig: " + spirv.length);
        }
        int[] words = new int[spirv.length / 4];
        ByteBuffer.wrap(spirv).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(words);
        return reflect(words);
    }

    /**
     * Reflektiert ein Modul aus 32-Bit-Wörtern.
     *
     * @param words SPIR-V-Wörter inklusive Header
     * @return Reflection
     * @throws SpirvFormatException bei ungültigem Modul
     */
    public static Reflection reflect(int[] words) {
        if (words.length < 5 || words[0] != MAGIC) {
            throw new SpirvFormatException("keine SPIR-V-Magic-Number");
        }
        Module m = new Module();
        int pos = 5;
        while (pos < words.length) {
            int wordCount = words[pos] >>> 16;
            int op = words[pos] & 0xFFFF;
            if (wordCount == 0 || pos + wordCount > words.length) {
                throw new SpirvFormatException("Instruktion mit ungültiger Länge bei Wort " + pos);
            }
            m.accept(op, Arrays.copyOfRange(words, pos, pos + wordCount));
            pos += wordCount;
        }
        return m.build();
    }

    /** Zustand beim Durchlauf über das Modul. */
    private static final class Module {
        final Map<Integer, Type> types = new HashMap<>();
        final Map<Integer, Long> constants = new HashMap<>();
        final Map<Integer, String> names = new HashMap<>();
        final Map<Integer, Integer> bindings = new HashMap<>();
        final Map<Integer, Integer> sets = new HashMap<>();
        final Map<Integer, Integer> specIds = new HashMap<>();
        final Map<Integer, Integer> arrayStrides = new HashMap<>();
        final Map<Long, Integer> memberOffsets = new HashMap<>();
        final Map<Long, Integer> memberMatrixStrides = new HashMap<>();
        final List<int[]> variables = new ArrayList<>();
        final List<int[]> specConstantOps = new ArrayList<>();
        final List<String> entryPoints = new ArrayList<>();
        int stages;

        Type type(int id) {
            return types.computeIfAbsent(id, k -> new Type());
        }

        void accept(int op, int[] w) {
            switch (op) {
                case OP_ENTRY_POINT -> {
                    stages |= stageBit(w[1]);
                    entryPoints.add(literal(w, 3));
                }
                case OP_NAME -> names.put(w[1], literal(w, 2));
                case OP_TYPE_BOOL -> type(w[1]).op = op;
                case OP_TYPE_INT -> {
                    Type t = type(w[1]);
                    t.op = op;
                    t.width = w[2];
                    t.signed = w[3] != 0;
                }
                case OP_TYPE_FLOAT -> {
                    Type t = type(w[1]);
                    t.op = op;
                    t.width = w[2];
                }
                case OP_TYPE_VECTOR, OP_TYPE_MATRIX -> {
                    Type t = type(w[1]);
                    t.op = op;
                    t.component = w[2];
                    t.count = w[3];
                }
                case OP_TYPE_IMAGE -> {
                    Type t = type(w[1]);
                    t.op = op;
                    t.dim = w[3];
                    t.sampled = w[7];
                }
                case OP_TYPE_SAMPLER, OP_TYPE_ACCELERATION_STRUCTURE -> type(w[1]).op = op;
                case OP_TYPE_SAMPLED_IMAGE -> {
                    Type t = type(w[1]);
                    t.op = op;
                    t.component = w[2];
                }
                case OP_TYPE_ARRAY -> {
                    Type t = type(w[1]);
                    t.op = op;
                    t.component = w[2];
                    t.lengthId = w[3];
                }
                case OP_TYPE_RUNTIME_ARRAY -> {
                    Type t = type(w[1]);
                    t.op = op;
                    t.component = w[2];
                }
                case OP_TYPE_STRUCT -> {
                    Type t = type(w[1]);
                    t.op = op;
                    for (int i = 2; i < w.length; i++) {
                        t.members.add(w[i]);
                    }
                }
                case OP_TYPE_POINTER -> {
                    Type t = type(w[1]);
                    t.op = op;
                    t.storageClass = w[2];
                    t.pointee = w[3];
                }
                case OP_CONSTANT -> constants.put(w[2], constantBits(w));
                case OP_SPEC_CONSTANT -> {
                    constants.put(w[2], constantBits(w));
                    specConstantOps.add(w);
                }
                case OP_SPEC_CONSTANT_TRUE -> {
                    constants.put(w[2], 1L);
                    specConstantOps.add(w);
                }
                case OP_SPEC_CONSTANT_FALSE -> {
                    constants.put(w[2], 0L);
                    specConstantOps.add(w);
                }
                case OP_VARIABLE -> variables.add(new int[]{w[1], w[2], w[3]});
                case OP_DECORATE -> decorate(w);
                case OP_MEMBER_DECORATE -> {
                    long key = key(w[1], w[2]);
                    if (w[3] == DEC_OFFSET) {
                        memberOffsets.put(key, w[4]);
                    } else if (w[3] == DEC_MATRIX_STRIDE) {
                        memberMatrixStrides.put(key, w[4]);
                    }
                }
                default -> { }
            }
        }

        void decorate(int[] w) {
            int target = w[1];
            switch (w[2]) {
                case DEC_SPEC_ID -> specIds.put(target, w[3]);
                case DEC_BLOCK -> type(target).block = true;
                case DEC_BUFFER_BLOCK -> type(target).bufferBlock = true;
                case DEC_ARRAY_STRIDE -> arrayStrides.put(target, w[3]);
                case DEC_BINDING -> bindings.put(target, w[3]);
                case DEC_DESCRIPTOR_SET -> sets.put(target, w[3]);
                default -> { }
            }
        }

        Reflection build() {
            List<Binding> out = new ArrayList<>();
            List<PushConstantRange> pushes = new ArrayList<>();
            for (int[] v : variables) {
                Type pointer = types.get(v[0]);
                if (pointer == null || pointer.op != OP_TYPE_POINTER) {
                    continue;
                }
                int storageClass = v[2];
                String name = names.getOrDefault(v[1], "");
                if (storageClass == SC_PUSH_CONSTANT) {
                    pushes.add(pushRange(pointer.pointee, name.isEmpty() ? names.getOrDefault(pointer.pointee, "")
                            : name));
                    continue;
                }
                if (storageClass != SC_UNIFORM_CONSTANT && storageClass != SC_UNIFORM
                        && storageClass != SC_STORAGE_BUFFER) {
                    continue;
                }
                int count = 1;
                int elementId = pointer.pointee;
                Type element = types.get(elementId);
                if (element != null && element.op == OP_TYPE_ARRAY) {
                    count = (int) (long) constants.getOrDefault(element.lengthId, 1L);
                    elementId = element.component;
                } else if (element != null && element.op == OP_TYPE_RUNTIME_ARRAY) {
                    count = 0;
                    elementId = element.component;
                }
                DescriptorType dt = descriptorType(storageClass, types.get(elementId));
                if (dt == null || !bindings.containsKey(v[1])) {
                    continue;
                }
                if (name.isEmpty()) {
                    name = names.getOrDefault(elementId, "");
                }
                out.add(new Binding(sets.getOrDefault(v[1], 0), bindings.get(v[1]), dt, count, name, stages));
            }
            out.sort(Comparator.comparingInt(Binding::set).thenComparingInt(Binding::binding));
            List<PushConstantRange> ranges = new ArrayList<>();
            for (PushConstantRange p : pushes) {
                ranges.add(new PushConstantRange(p.offset(), p.size(), stages, p.name()));
            }
            return new Reflection(entryPoints, stages, out, ranges, specConstants());
        }

        DescriptorType descriptorType(int storageClass, Type t) {
            if (t == null) {
                return null;
            }
            if (storageClass == SC_UNIFORM) {
                return t.bufferBlock ? DescriptorType.STORAGE_BUFFER
                        : t.block ? DescriptorType.UNIFORM_BUFFER : null;
            }
            if (storageClass == SC_STORAGE_BUFFER) {
                return DescriptorType.STORAGE_BUFFER;
            }
            return switch (t.op) {
                case OP_TYPE_SAMPLER -> DescriptorType.SAMPLER;
                case OP_TYPE_SAMPLED_IMAGE -> DescriptorType.COMBINED_IMAGE_SAMPLER;
                case OP_TYPE_ACCELERATION_STRUCTURE -> DescriptorType.ACCELERATION_STRUCTURE;
                case OP_TYPE_IMAGE -> {
                    if (t.dim == DIM_SUBPASS_DATA) {
                        yield DescriptorType.INPUT_ATTACHMENT;
                    }
                    boolean storage = t.sampled == 2;
                    if (t.dim == DIM_BUFFER) {
                        yield storage ? DescriptorType.STORAGE_TEXEL_BUFFER : DescriptorType.UNIFORM_TEXEL_BUFFER;
                    }
                    yield storage ? DescriptorType.STORAGE_IMAGE : DescriptorType.SAMPLED_IMAGE;
                }
                default -> null;
            };
        }

        PushConstantRange pushRange(int structId, String name) {
            Type struct = types.get(structId);
            if (struct == null || struct.op != OP_TYPE_STRUCT || struct.members.isEmpty()) {
                throw new SpirvFormatException("Push-Constant-Variable ohne Struct-Typ");
            }
            int begin = Integer.MAX_VALUE;
            int end = 0;
            for (int i = 0; i < struct.members.size(); i++) {
                Integer offset = memberOffsets.get(key(structId, i));
                if (offset == null) {
                    throw new SpirvFormatException("Push-Constant-Member ohne Offset");
                }
                begin = Math.min(begin, offset);
                end = Math.max(end, offset + sizeOf(struct.members.get(i), key(structId, i)));
            }
            int size = (end - begin + 3) & ~3;
            return new PushConstantRange(begin, size, 0, name);
        }

        int sizeOf(int typeId, long memberKey) {
            Type t = types.get(typeId);
            if (t == null) {
                throw new SpirvFormatException("unbekannter Typ " + typeId);
            }
            switch (t.op) {
                case OP_TYPE_BOOL:
                    return 4;
                case OP_TYPE_INT:
                case OP_TYPE_FLOAT:
                    return t.width / 8;
                case OP_TYPE_VECTOR:
                    return t.count * sizeOf(t.component, 0);
                case OP_TYPE_MATRIX: {
                    int stride = memberMatrixStrides.getOrDefault(memberKey, 0);
                    return stride != 0 ? t.count * stride : t.count * sizeOf(t.component, 0);
                }
                case OP_TYPE_ARRAY: {
                    int length = (int) (long) constants.getOrDefault(t.lengthId, 1L);
                    int stride = arrayStrides.getOrDefault(typeId, sizeOf(t.component, memberKey));
                    return stride * length;
                }
                case OP_TYPE_STRUCT: {
                    int end = 0;
                    for (int i = 0; i < t.members.size(); i++) {
                        end = Math.max(end, memberOffsets.getOrDefault(key(typeId, i), 0)
                                + sizeOf(t.members.get(i), key(typeId, i)));
                    }
                    return end;
                }
                default:
                    throw new SpirvFormatException("Typ ohne Größe in Push-Constants: Op " + t.op);
            }
        }

        List<SpecConstant> specConstants() {
            List<SpecConstant> list = new ArrayList<>();
            for (int[] w : specConstantOps) {
                Integer specId = specIds.get(w[2]);
                if (specId == null) {
                    continue;
                }
                Type t = types.get(w[1]);
                SpecKind kind;
                int width = 32;
                if (t == null || t.op == OP_TYPE_BOOL) {
                    kind = SpecKind.BOOL;
                } else if (t.op == OP_TYPE_FLOAT) {
                    kind = SpecKind.FLOAT;
                    width = t.width;
                } else {
                    kind = t.signed ? SpecKind.INT : SpecKind.UINT;
                    width = t.width;
                }
                list.add(new SpecConstant(specId, kind, width, constants.getOrDefault(w[2], 0L),
                        names.getOrDefault(w[2], "")));
            }
            list.sort(Comparator.comparingInt(SpecConstant::constantId));
            return list;
        }
    }

    private static long constantBits(int[] w) {
        long low = w.length > 3 ? w[3] & 0xFFFFFFFFL : 0L;
        long high = w.length > 4 ? w[4] & 0xFFFFFFFFL : 0L;
        return low | (high << 32);
    }

    private static int stageBit(int executionModel) {
        return switch (executionModel) {
            case 0 -> STAGE_VERTEX;
            case 1 -> 0x2;
            case 2 -> 0x4;
            case 3 -> 0x8;
            case 4 -> STAGE_FRAGMENT;
            case 5 -> STAGE_COMPUTE;
            default -> 0;
        };
    }

    private static long key(int struct, int member) {
        return ((long) struct << 32) | (member & 0xFFFFFFFFL);
    }

    private static String literal(int[] w, int from) {
        StringBuilder sb = new StringBuilder();
        outer:
        for (int i = from; i < w.length; i++) {
            for (int shift = 0; shift < 32; shift += 8) {
                int c = (w[i] >>> shift) & 0xFF;
                if (c == 0) {
                    break outer;
                }
                sb.append((char) c);
            }
        }
        return sb.toString();
    }
}
