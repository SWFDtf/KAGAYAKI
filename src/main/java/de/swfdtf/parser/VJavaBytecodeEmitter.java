package de.swfdtf.parser;

import de.swfdtf.core.DynamicCodegenPolicy;
import de.swfdtf.parser.VJavaClassWriter.Label;
import de.swfdtf.parser.VJavaClassWriter.MethodWriter;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaDiagnostic.Code;
import de.swfdtf.parser.VJavaModuleSystem.LinkedModule;
import de.swfdtf.parser.VJavaSsaIr.Block;
import de.swfdtf.parser.VJavaSsaIr.Function;
import de.swfdtf.parser.VJavaSsaIr.TerminatorKind;
import de.swfdtf.parser.VJavaSsaIr.Value;
import de.swfdtf.parser.VJavaSsaIr.ValueKind;
import de.swfdtf.parser.VJavaSsaIr.ValueType;
import de.swfdtf.parser.VJavaType.Fun;
import de.swfdtf.parser.VJavaType.Scheme;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Direkter JVM-21-Bytecode-Compiler für die skalare Teilsprache der vJava-Kernsprache ({@code #1026}).
 *
 * <p>Pipeline: typgeprüfter AST → {@link VJavaSsaIr} (SSA, Braun et al.) → JVM-Bytecode über den eigenen
 * {@link VJavaClassWriter}, ohne {@code javac}. SSA-Werte teilen sich
 * per {@code VJavaSlotCoalescer} lokale Slots ({@code #1121}); Phis werden an
 * den Kanten über den Operandenstapel als parallele Kopie aufgelöst (alle Quellen laden, dann in umgekehrter
 * Reihenfolge speichern), wodurch das Swap-Problem entfällt. Alle Slots werden im Prolog mit 0 vorbelegt, daher
 * genügt an jeder Sprungmarke ein einheitlicher {@code full_frame} der {@code StackMapTable}.</p>
 *
 * <p>Verifikation: Unter Java 21 existiert {@code ClassFile.of().verify(...)} nicht. {@link #verify(String, byte[])}
 * lädt die Klasse daher in einem eigenen {@link ClassLoader} und linkt sie, wodurch der typprüfende HotSpot-Verifier
 * (Split-Verifier mit StackMapTable, für Klassen außerhalb des Bootstrap-Loaders Standard) jede Methode prüft;
 * {@link VerifyError} und {@link ClassFormatError} werden als Fehler gemeldet.</p>
 */
public final class VJavaBytecodeEmitter {

    private static final int ILOAD = 0x15;
    private static final int LLOAD = 0x16;
    private static final int DLOAD = 0x18;
    private static final int ISTORE = 0x36;
    private static final int LSTORE = 0x37;
    private static final int DSTORE = 0x39;
    private static final int ICONST_0 = 0x03;
    private static final int ICONST_1 = 0x04;
    private static final int LCONST_0 = 0x09;
    private static final int LCONST_1 = 0x0a;
    private static final int DCONST_0 = 0x0e;
    private static final int DCONST_1 = 0x0f;
    private static final int LADD = 0x61;
    private static final int DADD = 0x63;
    private static final int LSUB = 0x65;
    private static final int DSUB = 0x67;
    private static final int LMUL = 0x69;
    private static final int DMUL = 0x6b;
    private static final int LDIV = 0x6d;
    private static final int DDIV = 0x6f;
    private static final int LREM = 0x71;
    private static final int DREM = 0x73;
    private static final int LNEG = 0x75;
    private static final int DNEG = 0x77;
    private static final int IXOR = 0x82;
    private static final int L2D = 0x8a;
    private static final int D2L = 0x8f;
    private static final int LCMP = 0x94;
    private static final int DCMPL = 0x97;
    private static final int DCMPG = 0x98;
    private static final int IFEQ = 0x99;
    private static final int IFNE = 0x9a;
    private static final int IFLT = 0x9b;
    private static final int IFGE = 0x9c;
    private static final int IFGT = 0x9d;
    private static final int IFLE = 0x9e;
    private static final int IF_ICMPEQ = 0x9f;
    private static final int IF_ICMPNE = 0xa0;
    private static final int GOTO = 0xa7;
    private static final int IRETURN = 0xac;
    private static final int LRETURN = 0xad;
    private static final int DRETURN = 0xaf;
    private static final int RETURN = 0xb1;

    private VJavaBytecodeEmitter() {
    }

    /**
     * Ergebnis der Bytecode-Erzeugung für ein Modul.
     *
     * @param className   binärer Klassenname (z. B. {@code vjava.gen.Module_bench})
     * @param bytes       Class-File-Bytes
     * @param functions   übersetzte Funktionen mit SSA-IR
     * @param diagnostics {@link Code#UNSUPPORTED_BYTECODE}-Hinweise zu übersprungenen Funktionen
     */
    public record Emitted(String className, byte[] bytes, Map<String, Function> functions,
                          List<VJavaDiagnostic> diagnostics) {
        /**
         * Kopiert die Sammlungen.
         *
         * @param className   Klassenname
         * @param bytes       Bytes
         * @param functions   Funktionen
         * @param diagnostics Diagnosen
         */
        public Emitted {
            bytes = bytes.clone();
            functions = Collections.unmodifiableMap(new LinkedHashMap<>(functions));
            diagnostics = List.copyOf(diagnostics);
        }

        /**
         * Liefert eine Kopie der Class-File-Bytes.
         *
         * @return Bytes
         */
        @Override
        public byte[] bytes() {
            return bytes.clone();
        }

        /**
         * Definiert die Klasse in einem neuen Class-Loader (dabei wird sie verifiziert und initialisiert).
         *
         * @return geladene Klasse
         * @throws LinkageError wenn die Verifikation fehlschlägt
         */
        public Class<?> define() {
            try {
                return Class.forName(className, true, new ByteClassLoader(className, bytes));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }

        /**
         * Liefert ein Methoden-Handle auf eine übersetzte Funktion einer zuvor definierten Klasse.
         *
         * @param type     definierte Klasse
         * @param function Funktionsname
         * @return statisches Methoden-Handle
         * @throws IllegalArgumentException wenn die Funktion nicht übersetzt wurde
         */
        public MethodHandle handle(Class<?> type, String function) {
            Function fn = functions.get(function);
            if (fn == null) {
                throw new IllegalArgumentException("Funktion nicht übersetzt: " + function);
            }
            MethodType mt = MethodType.fromMethodDescriptorString(fn.descriptor(), type.getClassLoader());
            try {
                return MethodHandles.publicLookup().findStatic(type, function, mt);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static final class ByteClassLoader extends ClassLoader {
        private final String name;
        private final byte[] bytes;

        ByteClassLoader(String name, byte[] bytes) {
            super(VJavaBytecodeEmitter.class.getClassLoader());
            DynamicCodegenPolicy.requireAllowed("VJavaBytecodeEmitter.define");
            this.name = name;
            this.bytes = bytes;
        }

        @Override
        protected Class<?> findClass(String className) throws ClassNotFoundException {
            if (className.equals(name)) {
                return defineClass(className, bytes, 0, bytes.length);
            }
            throw new ClassNotFoundException(className);
        }
    }

    /**
     * Verifiziert Class-File-Bytes mit dem HotSpot-Verifier (Laden + Linken in einem frischen Loader).
     *
     * @param className binärer Klassenname
     * @param bytes     Class-File-Bytes
     * @return Fehlermeldung oder leer, wenn die Klasse verifiziert wurde
     */
    public static Optional<String> verify(String className, byte[] bytes) {
        try {
            Class.forName(className, true, new ByteClassLoader(className, bytes));
            return Optional.empty();
        } catch (LinkageError e) {
            return Optional.of(e.getClass().getSimpleName() + ": " + e.getMessage());
        } catch (ClassNotFoundException e) {
            return Optional.of("ClassNotFoundException: " + e.getMessage());
        }
    }

    /**
     * Übersetzt alle Funktionen eines Moduls, deren Signatur monomorph und skalar ist ({@code Int}, {@code Float},
     * {@code Bool}, Rückgabe auch {@code Unit}) und deren Rumpf in der skalaren Teilsprache liegt. Alle anderen
     * werden mit {@link Code#UNSUPPORTED_BYTECODE} übersprungen und bleiben dem Interpreter vorbehalten.
     *
     * @param checked fehlerfreies Typprüfergebnis
     * @param module  Modulname
     * @return erzeugte Klasse
     * @throws IllegalArgumentException bei Typfehlern oder unbekanntem Modul
     */
    public static Emitted emit(VJavaTypeChecker.Result checked, String module) {
        return emit(checked, module, false);
    }

    /**
     * Wie {@link #emit(VJavaTypeChecker.Result, String)}, optimiert die SSA-IR jeder Funktion jedoch vor der
     * Code-Erzeugung mit {@link VJavaSsaOptimizer} ({@code #1034}).
     *
     * @param checked  fehlerfreies Typprüfergebnis
     * @param module   Modulname
     * @param optimize {@code true}, um Constant Folding, Copy Propagation und Dead-Code-Elimination anzuwenden
     * @return erzeugte Klasse
     * @throws IllegalArgumentException bei Typfehlern oder unbekanntem Modul
     */
    public static Emitted emit(VJavaTypeChecker.Result checked, String module, boolean optimize) {
        return emit(checked, module, optimize, false);
    }

    /**
     * Übersetzt ein Modul; {@code @trace}-Funktionen erhalten nur bei {@code traceEnabled} einen Eintrittsaufruf
     * von {@link VJavaTraceHooks#enter(String)} ({@code #1170}). Ohne Trace-Flag entfällt er vollständig.
     *
     * @param checked      geprüftes Modul
     * @param module       Modulname
     * @param optimize     SSA-Optimierung an/aus
     * @param traceEnabled Tracing beim Übersetzen einschalten
     * @return erzeugte Klasse
     */
    public static Emitted emit(VJavaTypeChecker.Result checked, String module, boolean optimize,
                               boolean traceEnabled) {
        if (checked.hasErrors()) {
            throw new IllegalArgumentException("Programm enthält Typfehler");
        }
        LinkedModule m = checked.link().module(module);
        if (m == null) {
            throw new IllegalArgumentException("Unbekanntes Modul: " + module);
        }
        List<VJavaDiagnostic> diags = new ArrayList<>();
        Map<String, FunctionDecl> candidates = new LinkedHashMap<>();
        Map<String, List<ValueType>> signatures = new LinkedHashMap<>();
        for (Decl d : m.unit().decls()) {
            if (d instanceof FunctionDecl fd) {
                // Punktnamen (unapply, checked) sind keine zulässigen Methodennamen
                List<ValueType> sig = fd.async() || fd.name().indexOf('.') >= 0 ? null
                        : signature(checked.scheme(module, fd.name()), checked);
                if (sig == null) {
                    diags.add(VJavaDiagnostic.warning(Code.UNSUPPORTED_BYTECODE, "'" + fd.name()
                            + "' hat keine monomorphe skalare Signatur", fd.pos()));
                } else {
                    candidates.put(fd.name(), fd);
                    signatures.put(fd.name(), sig);
                }
            }
        }
        Map<String, FunctionDecl> inlineable = new LinkedHashMap<>();
        for (FunctionDecl fd : candidates.values()) {
            if (fd.hasAnnotation("inline")) {
                inlineable.put(fd.name(), fd);
            }
        }
        Map<String, Function> built = new LinkedHashMap<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            built.clear();
            for (FunctionDecl fd : new ArrayList<>(candidates.values())) {
                try {
                    built.put(fd.name(), VJavaSsaIr.build(fd, checked, signatures::get, inlineable));
                } catch (VJavaSsaIr.UnsupportedConstructException ex) {
                    diags.add(VJavaDiagnostic.warning(Code.UNSUPPORTED_BYTECODE, "'" + fd.name() + "': "
                            + ex.getMessage(), ex.pos() != null ? ex.pos() : fd.pos()));
                    candidates.remove(fd.name());
                    signatures.remove(fd.name());
                    changed = true;
                }
            }
        }
        String internal = "vjava/gen/Module_" + module.replaceAll("[^A-Za-z0-9_]", "_");
        VJavaClassWriter cw = new VJavaClassWriter(internal);
        String source = m.unit().sourceFile().replace('\\', '/');
        cw.sourceFile(source.substring(source.lastIndexOf('/') + 1));
        for (Function fn : built.values()) {
            if (optimize) {
                VJavaSsaOptimizer.optimize(fn);
            }
            FunctionDecl decl = candidates.get(fn.name());
            boolean traced = traceEnabled && decl != null && decl.hasAnnotation("trace");
            new MethodEmitter(cw, fn, traced)
                    .emit(decl.params().stream().map(VJavaCoreAst.Param::name).toList());
        }
        return new Emitted(internal.replace('/', '.'), cw.toByteArray(), built, diags);
    }

    private static List<ValueType> signature(Scheme scheme, VJavaTypeChecker.Result checked) {
        if (scheme == null || !scheme.quantified().isEmpty()) {
            return null;
        }
        if (!(VJavaType.resolve(scheme.body()) instanceof Fun f)) {
            return null;
        }
        List<ValueType> sig = new ArrayList<>();
        for (VJavaType p : f.params()) {
            ValueType t = VJavaSsaIr.valueType(p, checked);
            if (t == null || t == ValueType.VOID) {
                return null;
            }
            sig.add(t);
        }
        ValueType r = VJavaSsaIr.valueType(f.result(), checked);
        if (r == null) {
            return null;
        }
        sig.add(r);
        return sig;
    }

    private static final class MethodEmitter {
        private final VJavaClassWriter cw;
        private final Function fn;
        private final Map<Value, Integer> slots = new IdentityHashMap<>();
        private final Map<Block, Label> labels = new IdentityHashMap<>();
        private final boolean traced;
        private MethodWriter mw;

        MethodEmitter(VJavaClassWriter cw, Function fn, boolean traced) {
            this.cw = cw;
            this.fn = fn;
            this.traced = traced;
        }

        void emit(List<String> paramNames) {
            mw = cw.method(VJavaClassWriter.ACC_PUBLIC | VJavaClassWriter.ACC_STATIC, fn.name(), fn.descriptor());
            if (traced) {
                mw.ldcString(fn.name());
                mw.invokeStatic("de/swfdtf/parser/VJavaTraceHooks", "enter", "(Ljava/lang/String;)V", -1);
            }
            List<Block> order = fn.reversePostOrder();
            List<Integer> verification = new ArrayList<>();
            int next = 0;
            for (ValueType t : fn.paramTypes()) {
                mw.localVariable(paramNames.get(verification.size()), t.descriptor(), next);
                verification.add(item(t));
                next += t.width();
            }
            order.forEach(b -> labels.put(b, new Label()));
            // Lebensdaueranalyse (#1121): Werte gleichen Typs mit gleicher Farbe teilen sich einen Slot.
            Map<String, Integer> shared = new HashMap<>();
            List<int[]> init = new ArrayList<>();
            Map<Value, Integer> colors = VJavaSlotCoalescer.color(fn);
            for (Map.Entry<Value, Integer> e : colors.entrySet()) {
                ValueType t = e.getKey().type();
                Integer slot = shared.get(t + ":" + e.getValue());
                if (slot == null) {
                    slot = next;
                    shared.put(t + ":" + e.getValue(), slot);
                    init.add(new int[]{slot, t.ordinal()});
                    verification.add(item(t));
                    next += t.width();
                }
                slots.put(e.getKey(), slot);
            }
            // Namen (#1075) nur, wenn alle Werte eines Slots denselben tragen: sonst zeigte der Debugger Fremdes.
            Map<Integer, Value> named = new LinkedHashMap<>();
            Set<Integer> mixed = new HashSet<>();
            colors.keySet().forEach(v -> {
                Value first = named.putIfAbsent(slots.get(v), v);
                if (first != null && !Objects.equals(first.name, v.name)) {
                    mixed.add(slots.get(v));
                }
            });
            named.forEach((slot, v) -> {
                if (v.name != null && !mixed.contains(slot)) {
                    mw.localVariable(v.name, v.type().descriptor(), slot);
                }
            });
            mw.maxLocals(next);
            mw.frameLocals(verification.stream().mapToInt(Integer::intValue).toArray());
            for (int[] slotInit : init) {
                ValueType t = ValueType.values()[slotInit[1]];
                pushZero(t);
                store(t, slotInit[0]);
            }
            for (int i = 0; i < order.size(); i++) {
                Block b = order.get(i);
                Label l = labels.get(b);
                mw.mark(l);
                if (!b.predecessors().isEmpty()) {
                    mw.frame(l);
                }
                for (Value v : b.instructions()) {
                    if (v.pos() != null) {
                        mw.line(v.pos().line());
                    }
                    instruction(v);
                }
                Block nextBlock = i + 1 < order.size() ? order.get(i + 1) : null;
                terminator(b, nextBlock);
            }
        }

        private static int item(ValueType t) {
            return switch (t) {
                case INT -> VJavaClassWriter.ITEM_LONG;
                case FLOAT -> VJavaClassWriter.ITEM_DOUBLE;
                default -> VJavaClassWriter.ITEM_INTEGER;
            };
        }

        private void pushZero(ValueType t) {
            switch (t) {
                case INT -> mw.op(LCONST_0, 2);
                case FLOAT -> mw.op(DCONST_0, 2);
                default -> mw.op(ICONST_0, 1);
            }
        }

        private void store(ValueType t, int slot) {
            switch (t) {
                case INT -> mw.var(LSTORE, slot, -2);
                case FLOAT -> mw.var(DSTORE, slot, -2);
                default -> mw.var(ISTORE, slot, -1);
            }
        }

        private void load(Value value) {
            Value v = fn.resolve(value);
            if (v.kind() == ValueKind.CONST) {
                pushConstant(v);
                return;
            }
            int slot;
            if (v.kind() == ValueKind.PARAM) {
                slot = 0;
                for (int i = 0; i < v.paramIndex(); i++) {
                    slot += fn.paramTypes().get(i).width();
                }
            } else {
                slot = slots.get(v);
            }
            switch (v.type()) {
                case INT -> mw.var(LLOAD, slot, 2);
                case FLOAT -> mw.var(DLOAD, slot, 2);
                default -> mw.var(ILOAD, slot, 1);
            }
        }

        private void pushConstant(Value v) {
            switch (v.type()) {
                case INT -> {
                    long c = (Long) v.constant();
                    if (c == 0L) {
                        mw.op(LCONST_0, 2);
                    } else if (c == 1L) {
                        mw.op(LCONST_1, 2);
                    } else {
                        mw.ldc2(c);
                    }
                }
                case FLOAT -> {
                    double c = (Double) v.constant();
                    if (Double.doubleToRawLongBits(c) == 0L) {
                        mw.op(DCONST_0, 2);
                    } else if (c == 1.0) {
                        mw.op(DCONST_1, 2);
                    } else {
                        mw.ldc2(c);
                    }
                }
                default -> mw.op((Integer) v.constant() != 0 ? ICONST_1 : ICONST_0, 1);
            }
        }

        private void storeResult(Value v) {
            store(v.type(), slots.get(v));
        }

        private void instruction(Value v) {
            switch (v.kind()) {
                case BINARY -> {
                    load(v.operands().get(0));
                    load(v.operands().get(1));
                    boolean isLong = v.type() == ValueType.INT;
                    int opcode = switch (v.op()) {
                        case "+" -> isLong ? LADD : DADD;
                        case "-" -> isLong ? LSUB : DSUB;
                        case "*" -> isLong ? LMUL : DMUL;
                        case "/" -> isLong ? LDIV : DDIV;
                        default -> isLong ? LREM : DREM;
                    };
                    mw.op(opcode, -2);
                    storeResult(v);
                }
                case NEGATE -> {
                    load(v.operands().get(0));
                    mw.op(v.type() == ValueType.INT ? LNEG : DNEG, 0);
                    storeResult(v);
                }
                case NOT -> {
                    load(v.operands().get(0));
                    mw.op(ICONST_1, 1);
                    mw.op(IXOR, -1);
                    storeResult(v);
                }
                case BUILTIN -> {
                    load(v.operands().get(0));
                    switch (v.op()) {
                        case "toFloat" -> mw.op(L2D, 0);
                        case "toInt" -> mw.op(D2L, 0);
                        default -> mw.invokeStatic("java/lang/Math", "sqrt", "(D)D", 0);
                    }
                    storeResult(v);
                }
                case CALL -> {
                    int argSlots = 0;
                    for (Value a : v.operands()) {
                        load(a);
                        argSlots += fn.resolve(a).type().width();
                    }
                    String desc = descriptorOf(v);
                    mw.invokeStatic(cw.internalName(), v.op(), desc, v.type().width() - argSlots);
                    if (v.type() != ValueType.VOID) {
                        storeResult(v);
                    }
                }
                case COMPARE -> compare(v);
                default -> throw new IllegalStateException("Unerwarteter Wert " + v.kind());
            }
        }

        private String descriptorOf(Value call) {
            StringBuilder sb = new StringBuilder("(");
            for (Value a : call.operands()) {
                sb.append(fn.resolve(a).type().descriptor());
            }
            return sb.append(')').append(call.type().descriptor()).toString();
        }

        private void compare(Value v) {
            Value left = fn.resolve(v.operands().get(0));
            load(left);
            load(v.operands().get(1));
            Label isTrue = new Label();
            Label done = new Label();
            String op = v.op();
            if (left.type() == ValueType.BOOL) {
                mw.jump(op.equals("==") ? IF_ICMPEQ : IF_ICMPNE, isTrue, -2);
            } else {
                if (left.type() == ValueType.INT) {
                    mw.op(LCMP, -3);
                } else {
                    mw.op(op.equals("<") || op.equals("<=") ? DCMPG : DCMPL, -3);
                }
                int jump = switch (op) {
                    case "==" -> IFEQ;
                    case "!=" -> IFNE;
                    case "<" -> IFLT;
                    case "<=" -> IFLE;
                    case ">" -> IFGT;
                    default -> IFGE;
                };
                mw.jump(jump, isTrue, -1);
            }
            mw.op(ICONST_0, 1);
            storeResult(v);
            mw.jump(GOTO, done, 0);
            mw.mark(isTrue);
            mw.frame(isTrue);
            mw.op(ICONST_1, 1);
            storeResult(v);
            mw.mark(done);
            mw.frame(done);
        }

        private void phiMoves(Block from, Block to) {
            int index = to.predecessors().indexOf(from);
            List<Value> live = new ArrayList<>();
            for (Value phi : to.phis()) {
                if (!fn.isReplaced(phi)) {
                    live.add(phi);
                }
            }
            for (Value phi : live) {
                load(phi.operands().get(index));
            }
            for (int i = live.size() - 1; i >= 0; i--) {
                storeResult(live.get(i));
            }
        }

        private void terminator(Block b, Block nextBlock) {
            TerminatorKind kind = b.terminator();
            if (b.terminatorPos() != null) {
                mw.line(b.terminatorPos().line());
            }
            if (kind == TerminatorKind.RETURN) {
                Value rv = b.terminatorValue();
                if (rv == null) {
                    mw.op(RETURN, 0);
                } else {
                    load(rv);
                    ValueType t = fn.resolve(rv).type();
                    mw.op(t == ValueType.INT ? LRETURN : t == ValueType.FLOAT ? DRETURN : IRETURN, 0);
                }
                return;
            }
            if (kind == TerminatorKind.JUMP) {
                phiMoves(b, b.trueTarget());
                if (b.trueTarget() != nextBlock) {
                    mw.jump(GOTO, labels.get(b.trueTarget()), 0);
                }
                return;
            }
            load(b.terminatorValue());
            Label onFalse = new Label();
            mw.jump(IFEQ, onFalse, -1);
            phiMoves(b, b.trueTarget());
            mw.jump(GOTO, labels.get(b.trueTarget()), 0);
            mw.mark(onFalse);
            mw.frame(onFalse);
            phiMoves(b, b.falseTarget());
            if (b.falseTarget() != nextBlock) {
                mw.jump(GOTO, labels.get(b.falseTarget()), 0);
            }
        }
    }
}
