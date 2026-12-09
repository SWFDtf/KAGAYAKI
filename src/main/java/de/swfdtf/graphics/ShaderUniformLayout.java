package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Uniform-Buffer-Reflection und Material-Parametrisierung ({@code #1447}): liest {@code std140}-/{@code std430}-
 * Blocklayouts direkt aus SPIR-V-Metadaten (Offsets, Array- und Matrix-Strides, Namen — reiner Java-Parser ohne
 * Bibliothek) und bindet {@code .vjava}-Materialdeklarationen typgeprüft an einen GLSL-Block.
 *
 * <p>Material-Syntax in {@code .vjava}:</p>
 * <pre>
 * define material Stone block Material &#64;-&gt;{
 *     vec4 tint = vec4(1.0, 0.5, 0.0, 1.0);
 *     float roughness = 0.5;
 *     float weights[3] = {0.1, 0.2, 0.3};
 *     int mode;
 * }&lt;&lt;
 * </pre>
 *
 * <p>Beim Laden ({@link #load}) wird jeder Parameter gegen das gleichnamige Member des GLSL-Blocks geprüft: Eine
 * Typabweichung (Skalartyp, Vektor-/Matrixdimension oder Array-Länge) wirft eine {@link ShaderLayoutException} mit
 * dem Diagnosecode {@value #CODE_TYPE_MISMATCH}; ein unbekanntes Member oder ein unbekannter Block den Code
 * {@value #CODE_UNKNOWN_MEMBER}; ungültiges SPIR-V den Code {@value #CODE_INVALID_SPIRV}.</p>
 *
 * <p>Grenzen: Verschachtelte Structs, Arrays von Arrays, Doubles und Arrays von Blöcken werden nicht
 * unterstützt (Fehler {@value #CODE_INVALID_SPIRV}). SPIR-V muss Debug-Namen enthalten ({@code glslc} ohne
 * {@code -O} bzw. mit {@code -g}). Das Layout wird aus den expliziten Offsets abgelesen und gegen die eigene
 * {@code std140}-/{@code std430}-Berechnung abgeglichen.</p>
 */
public final class ShaderUniformLayout {

    /** Diagnosecode: ungültiges oder nicht unterstütztes SPIR-V. */
    public static final String CODE_INVALID_SPIRV = "KGY-SHD-101";
    /** Diagnosecode: Typabweichung zwischen {@code .vjava}-Material und GLSL-Block. */
    public static final String CODE_TYPE_MISMATCH = "KGY-SHD-104";
    /** Diagnosecode: Material verweist auf ein unbekanntes Block-Member oder einen unbekannten Block. */
    public static final String CODE_UNKNOWN_MEMBER = "KGY-SHD-105";

    private static final int SPIRV_MAGIC = 0x07230203;

    private static final int OP_NAME = 5;
    private static final int OP_MEMBER_NAME = 6;
    private static final int OP_TYPE_BOOL = 20;
    private static final int OP_TYPE_INT = 21;
    private static final int OP_TYPE_FLOAT = 22;
    private static final int OP_TYPE_VECTOR = 23;
    private static final int OP_TYPE_MATRIX = 24;
    private static final int OP_TYPE_ARRAY = 28;
    private static final int OP_TYPE_RUNTIME_ARRAY = 29;
    private static final int OP_TYPE_STRUCT = 30;
    private static final int OP_TYPE_POINTER = 32;
    private static final int OP_CONSTANT = 43;
    private static final int OP_VARIABLE = 59;
    private static final int OP_DECORATE = 71;
    private static final int OP_MEMBER_DECORATE = 72;

    private static final int DEC_BLOCK = 2;
    private static final int DEC_BUFFER_BLOCK = 3;
    private static final int DEC_ROW_MAJOR = 4;
    private static final int DEC_ARRAY_STRIDE = 6;
    private static final int DEC_MATRIX_STRIDE = 7;
    private static final int DEC_BINDING = 33;
    private static final int DEC_DESCRIPTOR_SET = 34;
    private static final int DEC_OFFSET = 35;

    private static final int SC_UNIFORM = 2;
    private static final int SC_PUSH_CONSTANT = 9;
    private static final int SC_STORAGE_BUFFER = 12;

    private ShaderUniformLayout() {
    }

    /** Speicherlayout-Regelwerk eines Blocks. */
    public enum Std {
        /** OpenGL-{@code std140}: Array- und Matrixspalten-Strides auf 16 Byte aufgerundet. */
        STD140,
        /** OpenGL-{@code std430}: kompaktere Strides (nur Basis-Alignment). */
        STD430
    }

    /** Skalartyp. */
    public enum Scalar {
        /** 32-Bit-Float. */
        FLOAT,
        /** 32-Bit-Integer mit Vorzeichen. */
        INT,
        /** 32-Bit-Integer ohne Vorzeichen. */
        UINT,
        /** Boolean (4 Byte). */
        BOOL
    }

    /**
     * Skalar, Vektor oder Matrix: {@code columns == 1} und {@code rows == 1} Skalar; {@code columns == 1} Vektor
     * mit {@code rows} Komponenten; sonst Matrix mit {@code columns} Spalten zu je {@code rows} Zeilen.
     *
     * @param scalar  Komponententyp
     * @param columns Spaltenzahl {@code 1..4}
     * @param rows    Zeilenzahl bzw. Vektorlänge {@code 1..4}
     */
    public record GlslType(Scalar scalar, int columns, int rows) {

        /**
         * Validiert den Typ.
         *
         * @param scalar  Komponententyp
         * @param columns Spaltenzahl
         * @param rows    Zeilenzahl
         */
        public GlslType {
            if (scalar == null || columns < 1 || columns > 4 || rows < 1 || rows > 4) {
                throw new IllegalArgumentException("Ungültiger GLSL-Typ " + scalar + " " + columns + "x" + rows);
            }
            if (columns > 1 && rows == 1) {
                throw new IllegalArgumentException("Matrix braucht mindestens zwei Zeilen");
            }
            if (columns > 1 && scalar != Scalar.FLOAT) {
                throw new IllegalArgumentException("Matrizen sind nur als float erlaubt");
            }
        }

        /**
         * Liefert die Komponentenzahl.
         *
         * @return {@code columns · rows}
         */
        public int components() {
            return columns * rows;
        }

        /**
         * Gibt an, ob es eine Matrix ist.
         *
         * @return {@code true} bei {@code columns > 1}
         */
        public boolean isMatrix() {
            return columns > 1;
        }

        /**
         * Liefert den GLSL-Namen ({@code float}, {@code ivec3}, {@code mat4}, {@code mat2x3} …).
         *
         * @return Typname
         */
        public String glslName() {
            if (isMatrix()) {
                return columns == rows ? "mat" + columns : "mat" + columns + "x" + rows;
            }
            String prefix = switch (scalar) {
                case FLOAT -> "";
                case INT -> "i";
                case UINT -> "u";
                case BOOL -> "b";
            };
            if (rows == 1) {
                return switch (scalar) {
                    case FLOAT -> "float";
                    case INT -> "int";
                    case UINT -> "uint";
                    case BOOL -> "bool";
                };
            }
            return prefix + "vec" + rows;
        }

        /**
         * Liest einen GLSL-Typnamen.
         *
         * @param name Name wie {@code vec3}, {@code uint}, {@code mat2x3}
         * @return Typ oder leer bei unbekanntem Namen
         */
        public static Optional<GlslType> parse(String name) {
            switch (name) {
                case "float":
                    return Optional.of(new GlslType(Scalar.FLOAT, 1, 1));
                case "int":
                    return Optional.of(new GlslType(Scalar.INT, 1, 1));
                case "uint":
                    return Optional.of(new GlslType(Scalar.UINT, 1, 1));
                case "bool":
                    return Optional.of(new GlslType(Scalar.BOOL, 1, 1));
                default:
                    break;
            }
            Matcher v = Pattern.compile("([iub]?)vec([234])").matcher(name);
            if (v.matches()) {
                Scalar s = switch (v.group(1)) {
                    case "i" -> Scalar.INT;
                    case "u" -> Scalar.UINT;
                    case "b" -> Scalar.BOOL;
                    default -> Scalar.FLOAT;
                };
                return Optional.of(new GlslType(s, 1, Integer.parseInt(v.group(2))));
            }
            Matcher m = Pattern.compile("mat([234])(?:x([234]))?").matcher(name);
            if (m.matches()) {
                int c = Integer.parseInt(m.group(1));
                int r = m.group(2) == null ? c : Integer.parseInt(m.group(2));
                return Optional.of(new GlslType(Scalar.FLOAT, c, r));
            }
            return Optional.empty();
        }
    }

    /**
     * Member eines Blocks mit explizitem Speicherlayout.
     *
     * @param name         Member-Name
     * @param type         Skalar-/Vektor-/Matrixtyp
     * @param arrayLength  Array-Länge, {@code 0} = kein Array, {@code -1} = Laufzeit-Array
     * @param offset       Byte-Offset im Block
     * @param size         belegte Bytes (bei Arrays {@code arrayLength · arrayStride}, bei Laufzeit-Array 0)
     * @param arrayStride  Abstand der Array-Elemente in Bytes ({@code 0} ohne Array)
     * @param matrixStride Abstand der Matrixspalten (bzw. -zeilen bei {@code rowMajor}), sonst {@code 0}
     * @param rowMajor     {@code true}, wenn die Matrix zeilenweise abgelegt ist
     */
    public record Member(String name, GlslType type, int arrayLength, int offset, int size, int arrayStride,
                         int matrixStride, boolean rowMajor) {
    }

    /**
     * Uniform- oder Storage-Block.
     *
     * @param name         Typname des Blocks (GLSL: Blockname)
     * @param instanceName Instanzname der Variablen (kann leer sein)
     * @param set          Descriptor-Set oder {@code -1}
     * @param binding      Binding oder {@code -1}
     * @param std          erkanntes Layout
     * @param storage      {@code true} bei Storage-Buffer ({@code buffer}), {@code false} bei {@code uniform}
     * @param members      Member in Deklarationsreihenfolge
     * @param size         Blockgröße in Bytes (aufgerundet auf das Layout-Alignment, ohne Laufzeit-Array)
     */
    public record Block(String name, String instanceName, int set, int binding, Std std, boolean storage,
                        List<Member> members, int size) {

        /**
         * Sucht ein Member.
         *
         * @param memberName Name
         * @return Member oder leer
         */
        public Optional<Member> member(String memberName) {
            return members.stream().filter(m -> m.name().equals(memberName)).findFirst();
        }
    }

    /** Fehler beim Laden von SPIR-V-Layouts oder beim Binden eines Materials; trägt einen Diagnosecode. */
    public static final class ShaderLayoutException extends RuntimeException {

        private static final long serialVersionUID = 1L;
        /** Diagnosecode, z. B. {@code KGY-SHD-104}. */
        private final String code;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param code    Diagnosecode, z. B. {@value ShaderUniformLayout#CODE_TYPE_MISMATCH}
         * @param message Beschreibung (ohne Code)
         */
        public ShaderLayoutException(String code, String message) {
            super(code + ": " + message);
            this.code = code;
        }

        /**
         * Liefert den Diagnosecode.
         *
         * @return Code, z. B. {@code KGY-SHD-104}
         */
        public String code() {
            return code;
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Layout-Berechnung (std140 / std430)
    // ---------------------------------------------------------------------------------------------------------

    private static int roundUp(int value, int alignment) {
        return (value + alignment - 1) / alignment * alignment;
    }

    /** Basis-Alignment und Größe eines Vektors aus {@code n} 4-Byte-Komponenten. */
    private static int vectorAlign(int n) {
        return n == 1 ? 4 : n == 2 ? 8 : 16;
    }

    /**
     * Berechnet {@code {offset, size, arrayStride, matrixStride, align}} der Member eines Blocks nach {@code std}.
     *
     * @param types       Typen
     * @param arrayLength Array-Längen ({@code 0} = keins, {@code -1} = Laufzeit)
     * @param rowMajor    Matrix-Ausrichtung
     * @param std         Regelwerk
     * @return je Member {@code {offset, size, arrayStride, matrixStride, align}}
     */
    static int[][] computeLayout(List<GlslType> types, List<Integer> arrayLength, List<Boolean> rowMajor, Std std) {
        int[][] out = new int[types.size()][];
        int cursor = 0;
        for (int i = 0; i < types.size(); i++) {
            GlslType t = types.get(i);
            int len = arrayLength.get(i);
            // Spaltenvektor (bzw. Zeilenvektor bei rowMajor) und seine Anzahl.
            int vecLen = t.isMatrix() ? (rowMajor.get(i) ? t.columns() : t.rows()) : t.rows();
            int count = t.isMatrix() ? (rowMajor.get(i) ? t.rows() : t.columns()) : 1;
            int vecAlign = vectorAlign(vecLen);
            int matrixStride = 0;
            int elemAlign;
            int elemSize;
            if (t.isMatrix()) {
                matrixStride = std == Std.STD140 ? roundUp(vecAlign, 16) : vecAlign;
                elemAlign = matrixStride;
                elemSize = matrixStride * count;
            } else {
                elemAlign = vecAlign;
                elemSize = vecLen == 3 ? 12 : vecLen * 4;
            }
            int align = elemAlign;
            int arrayStride = 0;
            int size = elemSize;
            if (len != 0) {
                align = std == Std.STD140 ? roundUp(elemAlign, 16) : elemAlign;
                arrayStride = roundUp(elemSize, align);
                size = len < 0 ? 0 : arrayStride * len;
            }
            int offset = roundUp(cursor, align);
            out[i] = new int[]{offset, size, arrayStride, matrixStride, align};
            cursor = offset + size;
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------------------
    // SPIR-V-Parser
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Liest alle Uniform-/Storage-Blöcke aus einem SPIR-V-Binärmodul (Little-Endian).
     *
     * @param spirv Modul als Bytes
     * @return Blöcke in Reihenfolge ihrer Variablen
     * @throws ShaderLayoutException ({@value #CODE_INVALID_SPIRV}) bei ungültigem oder nicht unterstütztem Modul
     */
    public static List<Block> fromSpirv(byte[] spirv) {
        if (spirv.length < 20 || spirv.length % 4 != 0) {
            throw new ShaderLayoutException(CODE_INVALID_SPIRV, "SPIR-V-Länge ungültig: " + spirv.length);
        }
        ByteBuffer buf = ByteBuffer.wrap(spirv).order(ByteOrder.LITTLE_ENDIAN);
        int[] words = new int[spirv.length / 4];
        buf.asIntBuffer().get(words);
        return fromSpirv(words);
    }

    private static final class TypeInfo {
        int op;
        int scalarWidth;
        boolean signed;
        int component;
        int count;
        int lengthId;
        int pointee;
        int storageClass;
        List<Integer> members = new ArrayList<>();
        int arrayStride;
        boolean block;
        boolean bufferBlock;
    }

    /**
     * Liest alle Uniform-/Storage-Blöcke aus einem SPIR-V-Modul.
     *
     * @param words Modul als 32-Bit-Wörter
     * @return Blöcke in Reihenfolge ihrer Variablen
     * @throws ShaderLayoutException ({@value #CODE_INVALID_SPIRV}) bei ungültigem oder nicht unterstütztem Modul
     */
    public static List<Block> fromSpirv(int[] words) {
        if (words.length < 5 || words[0] != SPIRV_MAGIC) {
            throw new ShaderLayoutException(CODE_INVALID_SPIRV, "keine SPIR-V-Magic-Number");
        }
        Map<Integer, TypeInfo> types = new HashMap<>();
        Map<Integer, Integer> constants = new HashMap<>();
        Map<Integer, String> names = new HashMap<>();
        Map<Long, String> memberNames = new HashMap<>();
        Map<Long, Integer> memberOffsets = new HashMap<>();
        Map<Long, Integer> memberMatrixStride = new HashMap<>();
        Map<Long, Boolean> memberRowMajor = new HashMap<>();
        Map<Integer, Integer> bindings = new HashMap<>();
        Map<Integer, Integer> sets = new HashMap<>();
        List<int[]> variables = new ArrayList<>();
        int pos = 5;
        while (pos < words.length) {
            int wordCount = words[pos] >>> 16;
            int op = words[pos] & 0xFFFF;
            if (wordCount == 0 || pos + wordCount > words.length) {
                throw new ShaderLayoutException(CODE_INVALID_SPIRV, "Instruktion mit ungültiger Länge bei Wort " + pos);
            }
            int[] w = Arrays.copyOfRange(words, pos, pos + wordCount);
            switch (op) {
                case OP_NAME -> names.put(w[1], literalString(w, 2));
                case OP_MEMBER_NAME -> memberNames.put(key(w[1], w[2]), literalString(w, 3));
                case OP_TYPE_BOOL -> types.computeIfAbsent(w[1], k -> new TypeInfo()).op = op;
                case OP_TYPE_INT -> {
                    TypeInfo t = types.computeIfAbsent(w[1], k -> new TypeInfo());
                    t.op = op;
                    t.scalarWidth = w[2];
                    t.signed = w[3] != 0;
                }
                case OP_TYPE_FLOAT -> {
                    TypeInfo t = types.computeIfAbsent(w[1], k -> new TypeInfo());
                    t.op = op;
                    t.scalarWidth = w[2];
                }
                case OP_TYPE_VECTOR, OP_TYPE_MATRIX -> {
                    TypeInfo t = types.computeIfAbsent(w[1], k -> new TypeInfo());
                    t.op = op;
                    t.component = w[2];
                    t.count = w[3];
                }
                case OP_TYPE_ARRAY -> {
                    TypeInfo t = types.computeIfAbsent(w[1], k -> new TypeInfo());
                    t.op = op;
                    t.component = w[2];
                    t.lengthId = w[3];
                }
                case OP_TYPE_RUNTIME_ARRAY -> {
                    TypeInfo t = types.computeIfAbsent(w[1], k -> new TypeInfo());
                    t.op = op;
                    t.component = w[2];
                }
                case OP_TYPE_STRUCT -> {
                    TypeInfo t = types.computeIfAbsent(w[1], k -> new TypeInfo());
                    t.op = op;
                    for (int i = 2; i < w.length; i++) {
                        t.members.add(w[i]);
                    }
                }
                case OP_TYPE_POINTER -> {
                    TypeInfo t = types.computeIfAbsent(w[1], k -> new TypeInfo());
                    t.op = op;
                    t.storageClass = w[2];
                    t.pointee = w[3];
                }
                case OP_CONSTANT -> constants.put(w[2], w[3]);
                case OP_VARIABLE -> variables.add(new int[]{w[1], w[2], w[3]});
                case OP_DECORATE -> decorate(w, types, bindings, sets);
                case OP_MEMBER_DECORATE -> {
                    long k = key(w[1], w[2]);
                    switch (w[3]) {
                        case DEC_OFFSET -> memberOffsets.put(k, w[4]);
                        case DEC_MATRIX_STRIDE -> memberMatrixStride.put(k, w[4]);
                        case DEC_ROW_MAJOR -> memberRowMajor.put(k, true);
                        default -> { }
                    }
                }
                default -> { }
            }
            pos += wordCount;
        }

        List<Block> blocks = new ArrayList<>();
        for (int[] v : variables) {
            TypeInfo pointer = types.get(v[0]);
            if (pointer == null || pointer.op != OP_TYPE_POINTER) {
                continue;
            }
            int storageClass = v[2];
            if (storageClass != SC_UNIFORM && storageClass != SC_STORAGE_BUFFER && storageClass != SC_PUSH_CONSTANT) {
                continue;
            }
            TypeInfo struct = types.get(pointer.pointee);
            if (struct == null || struct.op != OP_TYPE_STRUCT || !(struct.block || struct.bufferBlock)) {
                continue;
            }
            String blockName = names.get(pointer.pointee);
            if (blockName == null || blockName.isEmpty()) {
                throw new ShaderLayoutException(CODE_INVALID_SPIRV,
                        "Block ohne Debug-Namen (SPIR-V ohne OpName übersetzt?)");
            }
            boolean storage = storageClass == SC_STORAGE_BUFFER || struct.bufferBlock;
            blocks.add(buildBlock(blockName, names.getOrDefault(v[1], ""), sets.getOrDefault(v[1], -1),
                    bindings.getOrDefault(v[1], -1), storage, storageClass == SC_PUSH_CONSTANT, pointer.pointee,
                    struct, types, constants, memberNames, memberOffsets, memberMatrixStride, memberRowMajor));
        }
        return blocks;
    }

    private static long key(int struct, int member) {
        return ((long) struct << 32) | (member & 0xFFFFFFFFL);
    }

    private static String literalString(int[] w, int from) {
        byte[] bytes = new byte[(w.length - from) * 4];
        int n = 0;
        for (int i = from; i < w.length; i++) {
            for (int b = 0; b < 4; b++) {
                bytes[n++] = (byte) (w[i] >>> (8 * b));
            }
        }
        int len = 0;
        while (len < bytes.length && bytes[len] != 0) {
            len++;
        }
        return new String(bytes, 0, len, StandardCharsets.UTF_8);
    }

    private static void decorate(int[] w, Map<Integer, TypeInfo> types, Map<Integer, Integer> bindings,
                                 Map<Integer, Integer> sets) {
        switch (w[2]) {
            case DEC_BLOCK -> types.computeIfAbsent(w[1], k -> new TypeInfo()).block = true;
            case DEC_BUFFER_BLOCK -> types.computeIfAbsent(w[1], k -> new TypeInfo()).bufferBlock = true;
            case DEC_ARRAY_STRIDE -> types.computeIfAbsent(w[1], k -> new TypeInfo()).arrayStride = w[3];
            case DEC_BINDING -> bindings.put(w[1], w[3]);
            case DEC_DESCRIPTOR_SET -> sets.put(w[1], w[3]);
            default -> { }
        }
    }

    private static Block buildBlock(String blockName, String instanceName, int set, int binding, boolean storage,
                                    boolean pushConstant, int structId, TypeInfo struct,
                                    Map<Integer, TypeInfo> types, Map<Integer, Integer> constants,
                                    Map<Long, String> memberNames, Map<Long, Integer> memberOffsets,
                                    Map<Long, Integer> memberMatrixStride, Map<Long, Boolean> memberRowMajor) {
        int n = struct.members.size();
        List<GlslType> glslTypes = new ArrayList<>();
        List<Integer> arrayLengths = new ArrayList<>();
        List<Boolean> rowMajors = new ArrayList<>();
        List<String> names = new ArrayList<>();
        int[] explicitArrayStride = new int[n];
        for (int i = 0; i < n; i++) {
            long k = key(structId, i);
            String memberName = memberNames.get(k);
            if (memberName == null) {
                throw new ShaderLayoutException(CODE_INVALID_SPIRV,
                        "Block '" + blockName + "' Member " + i + " ohne Debug-Namen");
            }
            if (!memberOffsets.containsKey(k)) {
                throw new ShaderLayoutException(CODE_INVALID_SPIRV,
                        "Block '" + blockName + "' Member '" + memberName + "' ohne Offset-Dekoration");
            }
            TypeInfo t = types.get(struct.members.get(i));
            int arrayLength = 0;
            if (t != null && (t.op == OP_TYPE_ARRAY || t.op == OP_TYPE_RUNTIME_ARRAY)) {
                if (t.op == OP_TYPE_ARRAY) {
                    Integer len = constants.get(t.lengthId);
                    if (len == null) {
                        throw new ShaderLayoutException(CODE_INVALID_SPIRV,
                                "Array-Länge von '" + memberName + "' ist keine Konstante");
                    }
                    arrayLength = len;
                } else {
                    arrayLength = -1;
                }
                explicitArrayStride[i] = t.arrayStride;
                t = types.get(t.component);
            }
            boolean rowMajor = memberRowMajor.getOrDefault(k, false);
            glslTypes.add(resolve(blockName, memberName, t, types));
            arrayLengths.add(arrayLength);
            rowMajors.add(rowMajor);
            names.add(memberName);
        }
        Std std = classify(blockName, storage || pushConstant, glslTypes, arrayLengths, rowMajors, structId, n,
                memberOffsets, memberMatrixStride, explicitArrayStride);
        int[][] layout = computeLayout(glslTypes, arrayLengths, rowMajors, std);
        List<Member> members = new ArrayList<>();
        int end = 0;
        int maxAlign = 4;
        for (int i = 0; i < n; i++) {
            members.add(new Member(names.get(i), glslTypes.get(i), arrayLengths.get(i), layout[i][0], layout[i][1],
                    layout[i][2], layout[i][3], rowMajors.get(i)));
            end = Math.max(end, layout[i][0] + layout[i][1]);
            maxAlign = Math.max(maxAlign, layout[i][4]);
        }
        int size = roundUp(end, std == Std.STD140 ? 16 : Math.min(16, maxAlign));
        return new Block(blockName, instanceName, set, binding, std, storage, List.copyOf(members), size);
    }

    private static GlslType resolve(String block, String member, TypeInfo t, Map<Integer, TypeInfo> types) {
        if (t == null) {
            throw new ShaderLayoutException(CODE_INVALID_SPIRV, "Typ von '" + block + "." + member + "' unbekannt");
        }
        switch (t.op) {
            case OP_TYPE_BOOL:
                return new GlslType(Scalar.BOOL, 1, 1);
            case OP_TYPE_INT:
                if (t.scalarWidth != 32) {
                    throw unsupported(block, member, "Integer mit " + t.scalarWidth + " Bit");
                }
                return new GlslType(t.signed ? Scalar.INT : Scalar.UINT, 1, 1);
            case OP_TYPE_FLOAT:
                if (t.scalarWidth != 32) {
                    throw unsupported(block, member, "Float mit " + t.scalarWidth + " Bit");
                }
                return new GlslType(Scalar.FLOAT, 1, 1);
            case OP_TYPE_VECTOR: {
                GlslType base = resolve(block, member, types.get(t.component), types);
                return new GlslType(base.scalar(), 1, t.count);
            }
            case OP_TYPE_MATRIX: {
                TypeInfo column = types.get(t.component);
                if (column == null || column.op != OP_TYPE_VECTOR) {
                    throw unsupported(block, member, "Matrix ohne Vektorspalten");
                }
                GlslType col = resolve(block, member, column, types);
                return new GlslType(col.scalar(), t.count, col.rows());
            }
            case OP_TYPE_STRUCT:
                throw unsupported(block, member, "verschachteltes Struct");
            case OP_TYPE_ARRAY:
            case OP_TYPE_RUNTIME_ARRAY:
                throw unsupported(block, member, "Array von Arrays");
            default:
                throw unsupported(block, member, "Typ-Opcode " + t.op);
        }
    }

    private static ShaderLayoutException unsupported(String block, String member, String what) {
        return new ShaderLayoutException(CODE_INVALID_SPIRV,
                "Nicht unterstützt in '" + block + "." + member + "': " + what);
    }

    private static Std classify(String block, boolean preferStd430, List<GlslType> types, List<Integer> lengths,
                                List<Boolean> rowMajor, int structId, int n, Map<Long, Integer> offsets,
                                Map<Long, Integer> matrixStrides, int[] arrayStrides) {
        boolean fits140 = matches(Std.STD140, types, lengths, rowMajor, structId, n, offsets, matrixStrides,
                arrayStrides);
        boolean fits430 = matches(Std.STD430, types, lengths, rowMajor, structId, n, offsets, matrixStrides,
                arrayStrides);
        if (fits140 && fits430) {
            return preferStd430 ? Std.STD430 : Std.STD140;
        }
        if (fits140) {
            return Std.STD140;
        }
        if (fits430) {
            return Std.STD430;
        }
        throw new ShaderLayoutException(CODE_INVALID_SPIRV,
                "Block '" + block + "' entspricht weder std140 noch std430 (Offsets/Strides)");
    }

    private static boolean matches(Std std, List<GlslType> types, List<Integer> lengths, List<Boolean> rowMajor,
                                   int structId, int n, Map<Long, Integer> offsets, Map<Long, Integer> matrixStrides,
                                   int[] arrayStrides) {
        int[][] expected = computeLayout(types, lengths, rowMajor, std);
        for (int i = 0; i < n; i++) {
            long k = key(structId, i);
            if (offsets.get(k) != expected[i][0]) {
                return false;
            }
            if (lengths.get(i) != 0 && arrayStrides[i] != expected[i][2]) {
                return false;
            }
            if (types.get(i).isMatrix() && matrixStrides.getOrDefault(k, -1) != expected[i][3]) {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------------------------------------------------
    // .vjava-Materialdeklarationen
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Parameter einer Materialdeklaration.
     *
     * @param name        Parametername
     * @param type        deklarierter Typ
     * @param arrayLength Array-Länge ({@code 0} = kein Array)
     * @param defaults    Standardwerte (leer = {@code 0}); bei Arrays Elemente hintereinander
     */
    public record MaterialParam(String name, GlslType type, int arrayLength, double[] defaults) {
    }

    /**
     * {@code .vjava}-Materialdeklaration.
     *
     * @param name      Materialname
     * @param blockName Name des GLSL-Blocks, an den gebunden wird
     * @param params    Parameter in Deklarationsreihenfolge
     */
    public record MaterialDecl(String name, String blockName, List<MaterialParam> params) {
    }

    private static final Pattern VJAVA_MATERIAL = Pattern.compile(
            "define\\s+material\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+block\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*@->\\{(.*?)}<<",
            Pattern.DOTALL);
    private static final Pattern PARAM = Pattern.compile(
            "\\s*([A-Za-z][A-Za-z0-9]*)\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*(?:\\[\\s*(\\d+)\\s*])?\\s*"
                    + "(?:=\\s*(.*?))?\\s*");

    /**
     * Liest {@code define material <name> block <Block> @->{ <typ> <name> [= wert]; … }<<}-Deklarationen.
     *
     * @param vjava {@code .vjava}-Quelltext
     * @return Materialdeklarationen in Reihenfolge
     * @throws ShaderLayoutException ({@value #CODE_TYPE_MISMATCH}) bei unbekanntem Typ oder falscher
     *                               Standardwert-Anzahl
     */
    public static List<MaterialDecl> parseVJavaMaterials(String vjava) {
        List<MaterialDecl> out = new ArrayList<>();
        Matcher m = VJAVA_MATERIAL.matcher(vjava);
        while (m.find()) {
            List<MaterialParam> params = new ArrayList<>();
            for (String stmt : m.group(3).split(";")) {
                if (stmt.isBlank()) {
                    continue;
                }
                Matcher p = PARAM.matcher(stmt.replaceAll("//[^\\n]*", ""));
                if (!p.matches()) {
                    throw new ShaderLayoutException(CODE_TYPE_MISMATCH,
                            "Material '" + m.group(1) + "': ungültige Parameterdeklaration '" + stmt.strip() + "'");
                }
                GlslType type = GlslType.parse(p.group(1)).orElseThrow(() -> new ShaderLayoutException(
                        CODE_TYPE_MISMATCH, "Material '" + m.group(1) + "': unbekannter Typ '" + p.group(1) + "'"));
                int arrayLength = p.group(3) == null ? 0 : Integer.parseInt(p.group(3));
                params.add(new MaterialParam(p.group(2), type, arrayLength,
                        parseDefaults(m.group(1), p.group(2), type, arrayLength, p.group(4))));
            }
            out.add(new MaterialDecl(m.group(1), m.group(2), List.copyOf(params)));
        }
        return out;
    }

    private static double[] parseDefaults(String material, String param, GlslType type, int arrayLength,
                                         String literal) {
        if (literal == null || literal.isBlank()) {
            return new double[0];
        }
        String body = literal.strip();
        int open = body.indexOf('(');
        if (open >= 0 && body.endsWith(")")) {
            body = body.substring(open + 1, body.length() - 1);
        } else if (body.startsWith("{") && body.endsWith("}")) {
            body = body.substring(1, body.length() - 1);
        }
        String[] parts = body.split(",");
        double[] values = new double[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String s = parts[i].strip().toLowerCase(Locale.ROOT);
            if (s.equals("true") || s.equals("false")) {
                values[i] = s.equals("true") ? 1.0 : 0.0;
                continue;
            }
            try {
                values[i] = Double.parseDouble(s.endsWith("f") ? s.substring(0, s.length() - 1) : s);
            } catch (NumberFormatException e) {
                throw new ShaderLayoutException(CODE_TYPE_MISMATCH,
                        "Material '" + material + "' Parameter '" + param + "': Standardwert '" + s
                                + "' ist keine Zahl");
            }
        }
        int expected = type.components() * Math.max(1, arrayLength);
        if (values.length == 1 && expected > 1 && arrayLength == 0) {
            double[] filled = new double[expected];
            if (type.isMatrix()) {
                for (int i = 0; i < Math.min(type.columns(), type.rows()); i++) {
                    filled[i * type.rows() + i] = values[0];
                }
            } else {
                Arrays.fill(filled, values[0]);
            }
            return filled;
        }
        if (values.length != expected) {
            throw new ShaderLayoutException(CODE_TYPE_MISMATCH, "Material '" + material + "' Parameter '" + param
                    + "': " + values.length + " Standardwerte, erwartet " + expected);
        }
        return values;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Typgeprüfte Bindung
    // ---------------------------------------------------------------------------------------------------------

    /** Material, das typgeprüft an einen GLSL-Block gebunden ist und dessen Bytes im Block-Layout erzeugt. */
    public static final class MaterialBinding {

        private final MaterialDecl decl;
        private final Block block;

        private MaterialBinding(MaterialDecl decl, Block block) {
            this.decl = decl;
            this.block = block;
        }

        /**
         * Liefert die Deklaration.
         *
         * @return Materialdeklaration
         */
        public MaterialDecl decl() {
            return decl;
        }

        /**
         * Liefert den gebundenen Block.
         *
         * @return Block
         */
        public Block block() {
            return block;
        }

        /**
         * Schreibt Standardwerte und {@code values} in einen Puffer im {@code std140}-/{@code std430}-Layout des
         * Blocks. Werte: {@link Float}/{@link Double}/{@code float[]} für {@code float}-Typen,
         * {@link Integer}/{@code int[]} für {@code int}/{@code uint}, {@link Boolean} für {@code bool}; Vektor-,
         * Matrix- und Array-Parameter erwarten ein Array mit allen Komponenten (Matrizen spaltenweise).
         *
         * @param values Parameterwerte nach Name (fehlende bleiben beim Standardwert)
         * @return Puffer der Blockgröße (Little-Endian, Position 0)
         * @throws ShaderLayoutException ({@value ShaderUniformLayout#CODE_TYPE_MISMATCH}) bei falschem Werttyp
         *                               oder falscher Anzahl; ({@value ShaderUniformLayout#CODE_UNKNOWN_MEMBER})
         *                               bei unbekanntem Parameter
         */
        public ByteBuffer pack(Map<String, Object> values) {
            ByteBuffer out = ByteBuffer.allocate(block.size()).order(ByteOrder.LITTLE_ENDIAN);
            for (MaterialParam p : decl.params()) {
                if (p.defaults().length > 0) {
                    write(out, p, p.defaults());
                }
            }
            for (Map.Entry<String, Object> e : values.entrySet()) {
                MaterialParam p = decl.params().stream().filter(x -> x.name().equals(e.getKey())).findFirst()
                        .orElseThrow(() -> new ShaderLayoutException(CODE_UNKNOWN_MEMBER,
                                "Material '" + decl.name() + "' hat keinen Parameter '" + e.getKey() + "'"));
                write(out, p, toDoubles(p, e.getValue()));
            }
            out.position(0);
            return out;
        }

        private double[] toDoubles(MaterialParam p, Object value) {
            Scalar scalar = p.type().scalar();
            int expected = p.type().components() * Math.max(1, p.arrayLength());
            double[] result;
            if (value instanceof float[] f && scalar == Scalar.FLOAT) {
                result = new double[f.length];
                for (int i = 0; i < f.length; i++) {
                    result[i] = f[i];
                }
            } else if ((value instanceof Float || value instanceof Double) && scalar == Scalar.FLOAT) {
                result = new double[]{((Number) value).doubleValue()};
            } else if (value instanceof Integer && (scalar == Scalar.INT || scalar == Scalar.UINT)) {
                result = new double[]{((Number) value).doubleValue()};
            } else if (value instanceof int[] ints && (scalar == Scalar.INT || scalar == Scalar.UINT)) {
                result = new double[ints.length];
                for (int i = 0; i < ints.length; i++) {
                    result[i] = ints[i];
                }
            } else if (value instanceof Boolean b && scalar == Scalar.BOOL) {
                result = new double[]{b ? 1.0 : 0.0};
            } else {
                throw new ShaderLayoutException(CODE_TYPE_MISMATCH, "Material '" + decl.name() + "' Parameter '"
                        + p.name() + "': Wert vom Typ " + value.getClass().getSimpleName() + " passt nicht zu "
                        + p.type().glslName() + (p.arrayLength() > 0 ? "[" + p.arrayLength() + "]" : ""));
            }
            if (result.length != expected) {
                throw new ShaderLayoutException(CODE_TYPE_MISMATCH, "Material '" + decl.name() + "' Parameter '"
                        + p.name() + "': " + result.length + " Werte, erwartet " + expected);
            }
            return result;
        }

        private void write(ByteBuffer out, MaterialParam p, double[] values) {
            Member m = block.member(p.name()).orElseThrow();
            int elements = Math.max(1, p.arrayLength());
            GlslType t = m.type();
            int perElement = t.components();
            for (int e = 0; e < elements; e++) {
                int base = m.offset() + e * m.arrayStride();
                for (int c = 0; c < t.columns(); c++) {
                    for (int r = 0; r < t.rows(); r++) {
                        double v = values[e * perElement + c * t.rows() + r];
                        int at = m.rowMajor() ? base + r * m.matrixStride() + c * 4
                                : base + (t.isMatrix() ? c * m.matrixStride() : 0) + r * 4;
                        if (t.scalar() == Scalar.FLOAT) {
                            out.putFloat(at, (float) v);
                        } else {
                            out.putInt(at, (int) v);
                        }
                    }
                }
            }
        }
    }

    /**
     * Bindet ein Material typgeprüft an einen Block.
     *
     * @param decl  Materialdeklaration
     * @param block GLSL-Block
     * @return Bindung
     * @throws ShaderLayoutException ({@value #CODE_TYPE_MISMATCH}) bei abweichendem Typ oder Array-Länge;
     *                               ({@value #CODE_UNKNOWN_MEMBER}) wenn das Member im Block fehlt
     */
    public static MaterialBinding bind(MaterialDecl decl, Block block) {
        for (MaterialParam p : decl.params()) {
            Member m = block.member(p.name()).orElseThrow(() -> new ShaderLayoutException(CODE_UNKNOWN_MEMBER,
                    "Material '" + decl.name() + "' Parameter '" + p.name() + "' fehlt im GLSL-Block '"
                            + block.name() + "'"));
            if (m.arrayLength() < 0) {
                throw new ShaderLayoutException(CODE_TYPE_MISMATCH, "Material '" + decl.name() + "' Parameter '"
                        + p.name() + "': Laufzeit-Array in '" + block.name() + "' ist nicht bindbar");
            }
            if (!m.type().equals(p.type()) || m.arrayLength() != p.arrayLength()) {
                throw new ShaderLayoutException(CODE_TYPE_MISMATCH, "Material '" + decl.name() + "' Parameter '"
                        + p.name() + "': .vjava deklariert " + describe(p.type(), p.arrayLength()) + ", GLSL-Block '"
                        + block.name() + "' (set=" + block.set() + ", binding=" + block.binding() + ") hat "
                        + describe(m.type(), m.arrayLength()));
            }
        }
        return new MaterialBinding(decl, block);
    }

    private static String describe(GlslType type, int arrayLength) {
        return type.glslName() + (arrayLength > 0 ? "[" + arrayLength + "]" : "");
    }

    /**
     * Lädt SPIR-V-Layouts und bindet alle {@code .vjava}-Materialien typgeprüft.
     *
     * @param spirv SPIR-V-Modul (Little-Endian-Bytes)
     * @param vjava {@code .vjava}-Quelltext mit {@code define material}-Deklarationen
     * @return Bindungen in Deklarationsreihenfolge
     * @throws ShaderLayoutException {@value #CODE_TYPE_MISMATCH} bei Typabweichung, {@value #CODE_UNKNOWN_MEMBER}
     *                               bei unbekanntem Block oder Member, {@value #CODE_INVALID_SPIRV} bei
     *                               ungültigem Modul
     */
    public static List<MaterialBinding> load(byte[] spirv, String vjava) {
        List<Block> blocks = fromSpirv(spirv);
        List<MaterialBinding> out = new ArrayList<>();
        for (MaterialDecl decl : parseVJavaMaterials(vjava)) {
            Block block = blocks.stream().filter(b -> b.name().equals(decl.blockName())).findFirst()
                    .orElseThrow(() -> new ShaderLayoutException(CODE_UNKNOWN_MEMBER, "Material '" + decl.name()
                            + "': GLSL-Block '" + decl.blockName() + "' nicht im Shader"));
            out.add(bind(decl, block));
        }
        return out;
    }
}
