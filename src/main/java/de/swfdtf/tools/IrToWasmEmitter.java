package de.swfdtf.tools;

import de.swfdtf.tools.KagayakiIr.Block;
import de.swfdtf.tools.KagayakiIr.BoolConst;
import de.swfdtf.tools.KagayakiIr.Branch;
import de.swfdtf.tools.KagayakiIr.FloatConst;
import de.swfdtf.tools.KagayakiIr.Instruction;
import de.swfdtf.tools.KagayakiIr.IntConst;
import de.swfdtf.tools.KagayakiIr.Jump;
import de.swfdtf.tools.KagayakiIr.Opcode;
import de.swfdtf.tools.KagayakiIr.Operand;
import de.swfdtf.tools.KagayakiIr.PhiInput;
import de.swfdtf.tools.KagayakiIr.Return;
import de.swfdtf.tools.KagayakiIr.Type;
import de.swfdtf.tools.KagayakiIr.ValueRef;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * KIR-Backend für WebAssembly ({@code #5341}); schreibt das Binärformat direkt, ohne externe Werkzeuge.
 *
 * <p>Abbildung: {@code int} → {@code i64}, {@code float} → {@code f64}, {@code bool} → {@code i32}. Der beliebige
 * KIR-Sprunggraph wird zu einer Schleife mit {@code br_table}. Das Protokoll von {@code trace} liegt in einem
 * wachsenden WasmGC-Array; KIR selbst kennt nur Skalare, weitere GC-Typen entstehen deshalb nicht. Semantik wie
 * {@link IrInterpreter}; Ganzzahldivision durch null ist ein Trap.</p>
 *
 * <p>Exporte: jede Modulfunktion unter ihrem Namen sowie {@code __traceLength()} und {@code __traceGet(i)}.
 * Importe: {@code env.frem} (Gleitkommarest, in JavaScript {@code (a, b) => a % b}), falls benötigt, und je
 * Host-Builtin {@code host.<name>$<Signatur>} (Signatur aus {@code I}, {@code F}, {@code B}, {@code V}).
 * {@code frame} und {@code sleep} werden nicht unterstützt.</p>
 */
public final class IrToWasmEmitter {

    private static final int I32 = 0x7F;
    private static final int I64 = 0x7E;
    private static final int F64 = 0x7C;
    private static final int VOID_BLOCK = 0x40;
    private static final int END = 0x0B;
    private static final int LOCAL_GET = 0x20;
    private static final int LOCAL_SET = 0x21;
    private static final int GLOBAL_GET = 0x23;
    private static final int GLOBAL_SET = 0x24;
    private static final int GC = 0xFB;
    /** Typindex 0 ist {@code (array (mut i64))}. */
    private static final int ARRAY_TYPE = 0;

    /** Wachsender Bytepuffer mit LEB128. */
    private static final class Out {
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        Out op(int... values) {
            for (int v : values) {
                bytes.write(v);
            }
            return this;
        }

        Out u(long value) {
            long v = value;
            while ((v & ~0x7FL) != 0) {
                bytes.write((int) (v & 0x7F) | 0x80);
                v >>>= 7;
            }
            bytes.write((int) v);
            return this;
        }

        Out s(long value) {
            long v = value;
            while (true) {
                int b = (int) (v & 0x7F);
                v >>= 7;
                if ((v == 0 && (b & 0x40) == 0) || (v == -1 && (b & 0x40) != 0)) {
                    bytes.write(b);
                    return this;
                }
                bytes.write(b | 0x80);
            }
        }

        Out name(String n) {
            byte[] utf = n.getBytes(StandardCharsets.UTF_8);
            u(utf.length);
            bytes.writeBytes(utf);
            return this;
        }

        Out add(Out other) {
            bytes.writeBytes(other.bytes.toByteArray());
            return this;
        }

        /** Hängt {@code other} mit vorangestellter Länge an. */
        Out sized(Out other) {
            return u(other.bytes.size()).add(other);
        }
    }

    private record Import(String module, String name, int type) {
    }

    private final KagayakiIr.Module module;
    private final Map<String, Integer> types = new LinkedHashMap<>();
    private final Map<String, Import> imports = new LinkedHashMap<>();
    private final Map<String, Integer> functions = new HashMap<>();

    private IrToWasmEmitter(KagayakiIr.Module module) {
        this.module = module;
    }

    /**
     * Übersetzt ein Modul.
     *
     * @param module verifiziertes KIR-Modul
     * @return WebAssembly-Binärmodul
     * @throws UnsupportedOperationException bei {@code frame}/{@code sleep}
     */
    public static byte[] emit(KagayakiIr.Module module) {
        return new IrToWasmEmitter(module).binary();
    }

    private static int valueType(Type t) {
        return t == Type.INT ? I64 : t == Type.FLOAT ? F64 : I32;
    }

    private static String code(Type t) {
        return t == Type.INT ? "I" : t == Type.FLOAT ? "F" : t == Type.BOOL ? "B" : "V";
    }

    /** Typindex einer Funktionssignatur ({@code IF:B} = (i64, f64) -> i32). */
    private int type(String signature) {
        return types.computeIfAbsent(signature, k -> types.size() + 1);
    }

    private void collectImports() {
        for (KagayakiIr.Function f : module.functions()) {
            for (Block b : f.blocks()) {
                for (Instruction in : b.instructions()) {
                    if (in.opcode() == Opcode.REM && in.type() == Type.FLOAT) {
                        imports.putIfAbsent("frem", new Import("env", "frem", type("FF:F")));
                    } else if (in.opcode() == Opcode.BUILTIN) {
                        switch (in.callee()) {
                            case "toFloat", "toInt", "sqrt", "trace" -> {
                            }
                            case "frame", "sleep" -> throw new UnsupportedOperationException(
                                    "Coroutinen-Builtin '" + in.callee() + "' wird nicht unterstützt");
                            default -> {
                                String sig = signature(f, in);
                                String name = in.callee() + "$" + sig.replace(":", "");
                                imports.putIfAbsent(name, new Import("host", name, type(sig)));
                            }
                        }
                    }
                }
            }
        }
    }

    private String signature(KagayakiIr.Function f, Instruction in) {
        Map<Integer, Type> values = valueTypes(f);
        StringBuilder sb = new StringBuilder();
        for (Operand o : in.operands()) {
            sb.append(code(o instanceof ValueRef v ? values.get(v.id()) : o.constantType()));
        }
        return sb.append(':').append(code(in.type())).toString();
    }

    private static Map<Integer, Type> valueTypes(KagayakiIr.Function f) {
        Map<Integer, Type> types = new HashMap<>();
        f.params().forEach(p -> types.put(p.id(), p.type()));
        f.blocks().forEach(b -> b.instructions().forEach(in -> types.put(in.result(), in.type())));
        return types;
    }

    private byte[] binary() {
        collectImports();
        // Reihenfolge im Funktionsindexraum: Importe, Modulfunktionen, trace, __traceLength, __traceGet.
        int index = imports.size();
        List<Integer> declared = new ArrayList<>();
        for (KagayakiIr.Function f : module.functions()) {
            functions.put(f.name(), index++);
            StringBuilder sig = new StringBuilder();
            f.params().forEach(p -> sig.append(code(p.type())));
            declared.add(type(sig.append(':').append(code(f.returnType())).toString()));
        }
        int trace = index;
        declared.add(type("I:V"));
        declared.add(type(":B"));
        declared.add(type("B:I"));

        Out code = new Out().u(declared.size());
        for (KagayakiIr.Function f : module.functions()) {
            code.sized(body(f, trace));
        }
        code.sized(traceAppend()).sized(traceLength()).sized(traceGet());

        Out typeSection = new Out().u(types.size() + 1).op(0x5E, I64, 0x01);
        for (String signature : types.keySet()) {
            int colon = signature.indexOf(':');
            typeSection.op(0x60).u(colon);
            for (int i = 0; i < colon; i++) {
                typeSection.op(valueType(typeOf(signature.charAt(i))));
            }
            if (signature.endsWith("V")) {
                typeSection.u(0);
            } else {
                typeSection.u(1).op(valueType(typeOf(signature.charAt(colon + 1))));
            }
        }
        Out importSection = new Out().u(imports.size());
        for (Import i : imports.values()) {
            importSection.name(i.module()).name(i.name()).op(0x00).u(i.type());
        }
        Out functionSection = new Out().u(declared.size());
        declared.forEach(functionSection::u);
        // global 0: Protokoll-Array (ref null $array), global 1: Länge.
        Out globals = new Out().u(2).op(0x63).s(ARRAY_TYPE).op(0x01, 0xD0).s(ARRAY_TYPE).op(END)
                .op(I32, 0x01, 0x41, 0x00, END);
        Out exports = new Out().u(module.functions().size() + 2L);
        for (KagayakiIr.Function f : module.functions()) {
            exports.name(f.name()).op(0x00).u(functions.get(f.name()));
        }
        exports.name("__traceLength").op(0x00).u(trace + 1L).name("__traceGet").op(0x00).u(trace + 2L);

        Out wasm = new Out().op(0x00, 0x61, 0x73, 0x6D, 0x01, 0x00, 0x00, 0x00);
        wasm.op(1).sized(typeSection).op(2).sized(importSection).op(3).sized(functionSection).op(6).sized(globals)
                .op(7).sized(exports).op(10).sized(code);
        return wasm.bytes.toByteArray();
    }

    private static Type typeOf(char code) {
        return code == 'I' ? Type.INT : code == 'F' ? Type.FLOAT : Type.BOOL;
    }

    private static Out traceAppend() {
        // Parameter 0: Wert; lokal 1: größeres Array.
        Out o = new Out().u(1).u(1).op(0x63).s(ARRAY_TYPE);
        o.op(GLOBAL_GET, 0, 0xD1, 0x04, VOID_BLOCK);
        o.op(0x41, 16, GC, 0x07).u(ARRAY_TYPE).op(GLOBAL_SET, 0);
        o.op(0x05);
        o.op(GLOBAL_GET, 1, GLOBAL_GET, 0, GC, 0x0F, 0x46, 0x04, VOID_BLOCK);
        o.op(GLOBAL_GET, 1, 0x41, 1, 0x74, GC, 0x07).u(ARRAY_TYPE).op(LOCAL_SET, 1);
        o.op(LOCAL_GET, 1, 0x41, 0, GLOBAL_GET, 0, 0x41, 0, GLOBAL_GET, 1, GC, 0x11).u(ARRAY_TYPE).u(ARRAY_TYPE);
        o.op(LOCAL_GET, 1, GLOBAL_SET, 0);
        o.op(END, END);
        o.op(GLOBAL_GET, 0, GLOBAL_GET, 1, LOCAL_GET, 0, GC, 0x0E).u(ARRAY_TYPE);
        return o.op(GLOBAL_GET, 1, 0x41, 1, 0x6A, GLOBAL_SET, 1, END);
    }

    private static Out traceLength() {
        return new Out().u(0).op(GLOBAL_GET, 1, END);
    }

    private static Out traceGet() {
        return new Out().u(0).op(GLOBAL_GET, 0, LOCAL_GET, 0, GC, 0x0B).u(ARRAY_TYPE).op(END);
    }

    /** Kodiert einen Funktionsrumpf. */
    private Out body(KagayakiIr.Function f, int trace) {
        Map<Integer, Integer> locals = new HashMap<>();
        f.params().forEach(p -> locals.put(p.id(), locals.size()));
        List<Integer> declared = new ArrayList<>();
        for (Block b : f.blocks()) {
            for (Instruction in : b.instructions()) {
                if (in.type() != Type.VOID) {
                    locals.put(in.result(), locals.size());
                    declared.add(valueType(in.type()));
                }
            }
        }
        int bb = locals.size();
        declared.add(I32);
        Map<Integer, Integer> positions = new HashMap<>();
        for (int i = 0; i < f.blocks().size(); i++) {
            positions.put(f.blocks().get(i).id(), i);
        }
        Map<Integer, Type> valueTypes = valueTypes(f);

        Out o = new Out().u(declared.size());
        declared.forEach(t -> o.u(1).op(t));
        int n = f.blocks().size();
        // Der Eintrittsblock steht an Position 0, bb ist mit 0 vorbelegt.
        o.op(0x03, VOID_BLOCK);
        for (int i = 0; i < n; i++) {
            o.op(0x02, VOID_BLOCK);
        }
        o.op(LOCAL_GET).u(bb).op(0x0E).u(n);
        for (int i = 0; i < n; i++) {
            o.u(i);
        }
        o.u(n - 1L);
        for (int i = 0; i < n; i++) {
            Block b = f.blocks().get(i);
            o.op(END);
            for (Instruction in : b.instructions()) {
                if (in.opcode() != Opcode.PHI) {
                    instruction(o, f, in, locals, valueTypes, trace);
                }
            }
            int loop = n - 1 - i;
            switch (b.terminator()) {
                case Jump j -> edge(o, f, b.id(), j.target(), positions, locals, bb, loop);
                case Branch br -> {
                    push(o, br.condition(), locals);
                    o.op(0x04, VOID_BLOCK);
                    edge(o, f, b.id(), br.ifTrue(), positions, locals, bb, loop + 1);
                    o.op(0x05);
                    edge(o, f, b.id(), br.ifFalse(), positions, locals, bb, loop + 1);
                    o.op(END);
                }
                case Return r -> {
                    if (r.value() != null) {
                        push(o, r.value(), locals);
                    }
                    o.op(0x0F);
                }
            }
        }
        return o.op(END, 0x00, END);
    }

    /** Phi-Kopien (parallel über den Stapel), Blockwechsel und Rücksprung zur Schleife. */
    private static void edge(Out o, KagayakiIr.Function f, int from, int to, Map<Integer, Integer> positions,
            Map<Integer, Integer> locals, int bb, int depth) {
        List<Integer> targets = new ArrayList<>();
        for (Instruction in : f.blocks().get(positions.get(to)).instructions()) {
            for (PhiInput pi : in.incoming()) {
                if (pi.block() == from) {
                    push(o, pi.value(), locals);
                    targets.add(locals.get(in.result()));
                    break;
                }
            }
        }
        for (int i = targets.size() - 1; i >= 0; i--) {
            o.op(LOCAL_SET).u(targets.get(i));
        }
        o.op(0x41).s(positions.get(to)).op(LOCAL_SET).u(bb).op(0x0C).u(depth);
    }

    private static void push(Out o, Operand operand, Map<Integer, Integer> locals) {
        switch (operand) {
            case ValueRef v -> o.op(LOCAL_GET).u(locals.get(v.id()));
            case IntConst c -> o.op(0x42).s(c.value());
            case FloatConst c -> {
                o.op(0x44);
                long bits = Double.doubleToRawLongBits(c.value());
                for (int i = 0; i < 8; i++) {
                    o.op((int) (bits >>> (8 * i)) & 0xFF);
                }
            }
            case BoolConst c -> o.op(0x41, c.value() ? 1 : 0);
        }
    }

    private void instruction(Out o, KagayakiIr.Function f, Instruction in, Map<Integer, Integer> locals,
            Map<Integer, Type> valueTypes, int trace) {
        List<Operand> ops = in.operands();
        Opcode op = in.opcode();
        if (op == Opcode.NEG && in.type() == Type.INT) {
            o.op(0x42, 0x00);
            push(o, ops.get(0), locals);
            o.op(0x7D);
        } else if (op == Opcode.DIV && in.type() == Type.INT) {
            // MIN / -1 läuft in Java über, i64.div_s würde dabei trappen.
            push(o, ops.get(1), locals);
            o.op(0x42).s(-1).op(0x51, 0x04, I64, 0x42, 0x00);
            push(o, ops.get(0), locals);
            o.op(0x7D, 0x05);
            push(o, ops.get(0), locals);
            push(o, ops.get(1), locals);
            o.op(0x7F, END);
        } else {
            ops.forEach(x -> push(o, x, locals));
            switch (op) {
                case CALL -> o.op(0x10).u(functions.get(in.callee()));
                case BUILTIN -> builtin(o, f, in, trace);
                case NEG -> o.op(0x9A);
                case NOT -> o.op(0x45);
                default -> {
                    Operand first = ops.get(0);
                    Type t = first instanceof ValueRef v ? valueTypes.get(v.id()) : first.constantType();
                    binary(o, op, t);
                }
            }
        }
        if (in.type() != Type.VOID) {
            o.op(LOCAL_SET).u(locals.get(in.result()));
        }
    }

    private void builtin(Out o, KagayakiIr.Function f, Instruction in, int trace) {
        switch (in.callee()) {
            case "toFloat" -> o.op(0xB9);
            case "toInt" -> o.op(0xFC, 0x06);
            case "sqrt" -> o.op(0x9F);
            case "trace" -> o.op(0x10).u(trace);
            default -> o.op(0x10).u(importIndex(in.callee() + "$" + signature(f, in).replace(":", "")));
        }
    }

    private int importIndex(String key) {
        return new ArrayList<>(imports.keySet()).indexOf(key);
    }

    private void binary(Out o, Opcode op, Type type) {
        boolean f = type == Type.FLOAT;
        boolean b = type == Type.BOOL;
        switch (op) {
            case ADD -> o.op(f ? 0xA0 : 0x7C);
            case SUB -> o.op(f ? 0xA1 : 0x7D);
            case MUL -> o.op(f ? 0xA2 : 0x7E);
            case DIV -> o.op(0xA3);
            case REM -> {
                if (f) {
                    o.op(0x10).u(importIndex("frem"));
                } else {
                    o.op(0x81);
                }
            }
            case CMP_EQ -> o.op(f ? 0x61 : b ? 0x46 : 0x51);
            case CMP_NE -> o.op(f ? 0x62 : b ? 0x47 : 0x52);
            case CMP_LT -> o.op(f ? 0x63 : 0x53);
            case CMP_GT -> o.op(f ? 0x64 : 0x55);
            case CMP_LE -> o.op(f ? 0x65 : 0x57);
            case CMP_GE -> o.op(f ? 0x66 : 0x59);
            default -> throw new IllegalStateException("Kein Binäroperator: " + op.mnemonic());
        }
    }
}
