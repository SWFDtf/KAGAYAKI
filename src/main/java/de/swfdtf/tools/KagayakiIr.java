package de.swfdtf.tools;

import de.swfdtf.parser.VJavaBytecodeEmitter;
import de.swfdtf.parser.VJavaCoreAst;
import de.swfdtf.parser.VJavaModuleSystem;
import de.swfdtf.parser.VJavaSsaIr;
import de.swfdtf.parser.VJavaTypeChecker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * KIR — die Kompilier-Zwischendarstellung von KAGAYAKI zwischen getyptem AST und JVM-Bytecode ({@code #5227}).
 *
 * <p>KIR ist die stabile, dokumentierte Werkzeug-Schnittstelle über der internen {@link VJavaSsaIr}: SSA-Form mit
 * getypten Werten, Basisblöcken, expliziten Kontrollflusskanten (Vorgängerlisten plus Sprungziele im Terminator)
 * und Quellpositionsankern an jeder Instruktion und jedem Terminator. {@link #lower(VJavaTypeChecker.Result,
 * String)} erzeugt KIR aus einem typgeprüften Modul (dieselbe SSA-Konstruktion wie der Bytecode-Compiler),
 * {@link #print(Module)} und {@link #parse(String)} bilden das textuelle Format verlustfrei aufeinander ab:
 * {@code parse(print(m)).equals(m)} und {@code print(parse(t)).equals(t)} für jeden gedruckten Text {@code t}.</p>
 *
 * <h2>Textformat (Version {@value #FORMAT_VERSION})</h2>
 * <pre>
 * module     = "kir " VERSION NL "module " MODNAME " " STRING NL { NL function }
 * function   = "fn " IDENT "(" [ param { ", " param } ] ") -&gt; " type [ anchor ] " {" NL { block } "}" NL
 * param      = VALUE ": " type
 * block      = LABEL ":" [ " preds(" LABEL { ", " LABEL } ")" ] NL { "  " instr NL } "  " term NL
 * instr      = VALUE ": " type " = " op [ anchor ]
 * op         = binop " " operand ", " operand          binop = add|sub|mul|div|rem|cmp.eq|cmp.ne|cmp.lt|cmp.le
 *            | unop " " operand                                 |cmp.gt|cmp.ge;  unop = neg|not
 *            | "call " IDENT "(" [ operands ] ")" | "builtin " IDENT "(" [ operands ] ")"
 *            | "phi " "[" LABEL ": " operand "]" { ", [" LABEL ": " operand "]" }
 * term       = ( "jump " LABEL | "br " operand ", " LABEL ", " LABEL | "ret" [ " " operand ] ) [ anchor ]
 * operand    = VALUE | "int " LONG | "float " DOUBLE | "bool " ( "true" | "false" )
 * anchor     = " @" [ STRING ":" ] LINE ":" COLUMN      (ohne Datei = Quelldatei des Moduls)
 * type       = "int" | "float" | "bool" | "void"
 * VALUE = "%" ZAHL;  LABEL = "b" ZAHL;  STRING = Java-artig mit \" und \\ maskiert;  DOUBLE = Double.toString
 * </pre>
 *
 * <p>Semantik: {@code int} = 64-Bit-Ganzzahl, {@code float} = IEEE-754-double, {@code bool} = Wahrheitswert,
 * {@code void} nur als Rückgabetyp. Jeder Wert wird genau einmal definiert (Parameter oder Instruktion); Phi-Eingänge
 * stehen in der Reihenfolge der Vorgängerliste. Die Blöcke stehen in Reverse-Postorder, der erste ist der Eintritt.
 * Konstanten sind Inline-Operanden. {@link #verify(Module)} prüft diese Invarianten.</p>
 */
public final class KagayakiIr {

    /** Version des Textformats. */
    public static final String FORMAT_VERSION = "1";

    private KagayakiIr() {
    }

    // =================================================================================================================
    // Datenmodell
    // =================================================================================================================

    /** Werttyp. */
    public enum Type {
        /** 64-Bit-Ganzzahl (vJava {@code Int}). */
        INT("int"),
        /** IEEE-754-double (vJava {@code Float}). */
        FLOAT("float"),
        /** Wahrheitswert (vJava {@code Bool}). */
        BOOL("bool"),
        /** Kein Wert (vJava {@code Unit}, nur Rückgabe). */
        VOID("void");

        private final String keyword;

        Type(String keyword) {
            this.keyword = keyword;
        }

        /**
         * Liefert das Schlüsselwort im Textformat.
         *
         * @return Schlüsselwort
         */
        public String keyword() {
            return keyword;
        }

        static Type of(String keyword) {
            for (Type t : values()) {
                if (t.keyword.equals(keyword)) {
                    return t;
                }
            }
            return null;
        }
    }

    /** Opcode einer Instruktion. */
    public enum Opcode {
        /** Addition. */
        ADD("add", 2),
        /** Subtraktion. */
        SUB("sub", 2),
        /** Multiplikation. */
        MUL("mul", 2),
        /** Division. */
        DIV("div", 2),
        /** Rest. */
        REM("rem", 2),
        /** Gleichheit. */
        CMP_EQ("cmp.eq", 2),
        /** Ungleichheit. */
        CMP_NE("cmp.ne", 2),
        /** Kleiner. */
        CMP_LT("cmp.lt", 2),
        /** Kleiner-gleich. */
        CMP_LE("cmp.le", 2),
        /** Größer. */
        CMP_GT("cmp.gt", 2),
        /** Größer-gleich. */
        CMP_GE("cmp.ge", 2),
        /** Arithmetische Negation. */
        NEG("neg", 1),
        /** Logische Negation. */
        NOT("not", 1),
        /** Aufruf einer Modulfunktion. */
        CALL("call", -1),
        /** Eingebaute Funktion ({@code toFloat}, {@code toInt}, {@code sqrt}). */
        BUILTIN("builtin", -1),
        /** Phi-Knoten. */
        PHI("phi", -1);

        private final String mnemonic;
        private final int arity;

        Opcode(String mnemonic, int arity) {
            this.mnemonic = mnemonic;
            this.arity = arity;
        }

        /**
         * Liefert das Mnemonic im Textformat.
         *
         * @return Mnemonic
         */
        public String mnemonic() {
            return mnemonic;
        }

        /**
         * Liefert die feste Operandenzahl.
         *
         * @return Operandenzahl oder {@code -1} bei variabler Zahl
         */
        public int arity() {
            return arity;
        }

        static Opcode of(String mnemonic) {
            for (Opcode o : values()) {
                if (o.mnemonic.equals(mnemonic)) {
                    return o;
                }
            }
            return null;
        }
    }

    /**
     * Quellpositionsanker.
     *
     * @param file   Quelldatei
     * @param line   1-basierte Zeile
     * @param column 1-basierte Spalte
     */
    public record Anchor(String file, int line, int column) {
    }

    /** Operand: Wertreferenz oder Konstante. */
    public sealed interface Operand permits ValueRef, IntConst, FloatConst, BoolConst {
        /**
         * Liefert den Typ des Operanden, sofern er ohne Kontext bekannt ist.
         *
         * @return Typ oder {@code null} bei Wertreferenzen
         */
        Type constantType();
    }

    /**
     * Referenz auf einen SSA-Wert.
     *
     * @param id Wertnummer
     */
    public record ValueRef(int id) implements Operand {
        @Override
        public Type constantType() {
            return null;
        }
    }

    /**
     * Ganzzahlkonstante.
     *
     * @param value Wert
     */
    public record IntConst(long value) implements Operand {
        @Override
        public Type constantType() {
            return Type.INT;
        }
    }

    /**
     * Gleitkommakonstante (Gleichheit bitgenau wie {@link Double#compare}).
     *
     * @param value Wert
     */
    public record FloatConst(double value) implements Operand {
        @Override
        public Type constantType() {
            return Type.FLOAT;
        }
    }

    /**
     * Wahrheitswertkonstante.
     *
     * @param value Wert
     */
    public record BoolConst(boolean value) implements Operand {
        @Override
        public Type constantType() {
            return Type.BOOL;
        }
    }

    /**
     * Phi-Eingang.
     *
     * @param block Vorgängerblock
     * @param value Wert auf dieser Kante
     */
    public record PhiInput(int block, Operand value) {
    }

    /**
     * Instruktion {@code %result: type = opcode ...}.
     *
     * @param result   Ergebniswertnummer
     * @param type     Ergebnistyp
     * @param opcode   Opcode
     * @param callee   Funktions-/Builtin-Name bei {@code call}/{@code builtin}, sonst {@code null}
     * @param operands Operanden (bei Phis leer)
     * @param incoming Phi-Eingänge (sonst leer)
     * @param anchor   Quellanker oder {@code null}
     */
    public record Instruction(int result, Type type, Opcode opcode, String callee, List<Operand> operands,
                              List<PhiInput> incoming, Anchor anchor) {
        /**
         * Kopiert die Listen.
         *
         * @param result   Ergebniswertnummer
         * @param type     Ergebnistyp
         * @param opcode   Opcode
         * @param callee   Funktionsname
         * @param operands Operanden
         * @param incoming Phi-Eingänge
         * @param anchor   Quellanker
         */
        public Instruction {
            operands = List.copyOf(operands);
            incoming = List.copyOf(incoming);
        }
    }

    /** Blockterminator mit expliziten Kontrollflusskanten. */
    public sealed interface Terminator permits Jump, Branch, Return {
        /**
         * Liefert den Quellanker.
         *
         * @return Anker oder {@code null}
         */
        Anchor anchor();

        /**
         * Liefert die Nachfolgerblöcke.
         *
         * @return Blocknummern
         */
        List<Integer> successors();
    }

    /**
     * Unbedingter Sprung.
     *
     * @param target Zielblock
     * @param anchor Quellanker
     */
    public record Jump(int target, Anchor anchor) implements Terminator {
        @Override
        public List<Integer> successors() {
            return List.of(target);
        }
    }

    /**
     * Bedingte Verzweigung.
     *
     * @param condition Bedingung ({@code bool})
     * @param ifTrue    Ziel bei {@code true}
     * @param ifFalse   Ziel bei {@code false}
     * @param anchor    Quellanker
     */
    public record Branch(Operand condition, int ifTrue, int ifFalse, Anchor anchor) implements Terminator {
        @Override
        public List<Integer> successors() {
            return List.of(ifTrue, ifFalse);
        }
    }

    /**
     * Rücksprung.
     *
     * @param value  Rückgabewert oder {@code null} bei {@code void}
     * @param anchor Quellanker
     */
    public record Return(Operand value, Anchor anchor) implements Terminator {
        @Override
        public List<Integer> successors() {
            return List.of();
        }
    }

    /**
     * Basisblock.
     *
     * @param id           Blocknummer
     * @param predecessors Vorgänger (Reihenfolge = Reihenfolge der Phi-Eingänge)
     * @param instructions Instruktionen (Phis zuerst)
     * @param terminator   Terminator
     */
    public record Block(int id, List<Integer> predecessors, List<Instruction> instructions, Terminator terminator) {
        /**
         * Kopiert die Listen.
         *
         * @param id           Blocknummer
         * @param predecessors Vorgänger
         * @param instructions Instruktionen
         * @param terminator   Terminator
         */
        public Block {
            predecessors = List.copyOf(predecessors);
            instructions = List.copyOf(instructions);
        }
    }

    /**
     * Funktionsparameter.
     *
     * @param id   Wertnummer
     * @param type Typ
     */
    public record Param(int id, Type type) {
    }

    /**
     * Funktion.
     *
     * @param name       Name
     * @param params     Parameter
     * @param returnType Rückgabetyp
     * @param anchor     Quellanker der Deklaration oder {@code null}
     * @param blocks     Blöcke in Reverse-Postorder (erster = Eintritt)
     */
    public record Function(String name, List<Param> params, Type returnType, Anchor anchor, List<Block> blocks) {
        /**
         * Kopiert die Listen.
         *
         * @param name       Name
         * @param params     Parameter
         * @param returnType Rückgabetyp
         * @param anchor     Quellanker
         * @param blocks     Blöcke
         */
        public Function {
            params = List.copyOf(params);
            blocks = List.copyOf(blocks);
        }
    }

    /**
     * KIR-Modul.
     *
     * @param name       Modulname
     * @param sourceFile Quelldatei (Standarddatei der Anker)
     * @param functions  Funktionen in Deklarationsreihenfolge
     */
    public record Module(String name, String sourceFile, List<Function> functions) {
        /**
         * Kopiert die Liste.
         *
         * @param name       Modulname
         * @param sourceFile Quelldatei
         * @param functions  Funktionen
         */
        public Module {
            functions = List.copyOf(functions);
        }

        /**
         * Sucht eine Funktion.
         *
         * @param functionName Name
         * @return Funktion oder {@code null}
         */
        public Function function(String functionName) {
            for (Function f : functions) {
                if (f.name().equals(functionName)) {
                    return f;
                }
            }
            return null;
        }
    }

    /** Syntaxfehler im KIR-Text. */
    public static final class KirParseException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        /** 1-basierte Zeile des Fehlers. */
        private final int line;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param line    1-basierte Zeile
         * @param message Meldung
         */
        public KirParseException(int line, String message) {
            super("KIR Zeile " + line + ": " + message);
            this.line = line;
        }

        /**
         * Liefert die Zeile.
         *
         * @return 1-basierte Zeile
         */
        public int line() {
            return line;
        }
    }

    // =================================================================================================================
    // Lowering aus VJavaSsaIr
    // =================================================================================================================

    /**
     * Übersetzt alle bytecodefähigen (skalaren) Funktionen eines typgeprüften Moduls nach KIR.
     *
     * @param checked typgeprüftes Programm ohne Fehler
     * @param module  Modulname
     * @return KIR-Modul
     * @throws IllegalArgumentException bei Typfehlern oder unbekanntem Modul
     */
    public static Module lower(VJavaTypeChecker.Result checked, String module) {
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(checked, module);
        VJavaModuleSystem.LinkedModule linked = checked.link().module(module);
        String file = linked.unit().sourceFile();
        Map<String, VJavaCoreAst.Pos> declPos = new HashMap<>();
        for (VJavaCoreAst.Decl d : linked.unit().decls()) {
            if (d instanceof VJavaCoreAst.FunctionDecl fd) {
                declPos.put(fd.name(), fd.pos());
            }
        }
        List<Function> functions = new ArrayList<>();
        for (VJavaSsaIr.Function fn : emitted.functions().values()) {
            functions.add(lower(fn, file, declPos.get(fn.name())));
        }
        return new Module(module, file, functions);
    }

    /**
     * Übersetzt eine SSA-Funktion nach KIR.
     *
     * @param fn         SSA-Funktion
     * @param sourceFile Standarddatei für Anker ohne Dateiangabe
     * @param declPos    Position der Deklaration oder {@code null}
     * @return KIR-Funktion
     */
    public static Function lower(VJavaSsaIr.Function fn, String sourceFile, VJavaCoreAst.Pos declPos) {
        // Parameter sind per Konstruktion die ersten SSA-Werte: Parameter i hat die Wertnummer i.
        List<Param> params = new ArrayList<>();
        for (int i = 0; i < fn.paramTypes().size(); i++) {
            params.add(new Param(i, type(fn.paramTypes().get(i))));
        }
        List<VJavaSsaIr.Block> rpo = fn.reversePostOrder();
        List<Block> blocks = new ArrayList<>();
        for (VJavaSsaIr.Block b : rpo) {
            List<Integer> preds = new ArrayList<>();
            for (VJavaSsaIr.Block p : b.predecessors()) {
                preds.add(p.id());
            }
            List<Instruction> instrs = new ArrayList<>();
            for (VJavaSsaIr.Value phi : b.phis()) {
                if (fn.isReplaced(phi)) {
                    continue;
                }
                List<PhiInput> incoming = new ArrayList<>();
                for (int i = 0; i < phi.operands().size(); i++) {
                    incoming.add(new PhiInput(b.predecessors().get(i).id(),
                            operand(fn, phi.operands().get(i))));
                }
                instrs.add(new Instruction(phi.id(), type(phi.type()), Opcode.PHI, null, List.of(), incoming,
                        anchor(phi.pos(), sourceFile)));
            }
            for (VJavaSsaIr.Value v : b.instructions()) {
                List<Operand> ops = new ArrayList<>();
                for (VJavaSsaIr.Value o : v.operands()) {
                    ops.add(operand(fn, o));
                }
                Opcode opcode = opcode(v);
                String callee = opcode == Opcode.CALL || opcode == Opcode.BUILTIN ? v.op() : null;
                instrs.add(new Instruction(v.id(), type(v.type()), opcode, callee, ops, List.of(),
                        anchor(v.pos(), sourceFile)));
            }
            Anchor ta = anchor(b.terminatorPos(), sourceFile);
            Terminator term = switch (b.terminator()) {
                case JUMP -> new Jump(b.trueTarget().id(), ta);
                case BRANCH -> new Branch(operand(fn, b.terminatorValue()), b.trueTarget().id(),
                        b.falseTarget().id(), ta);
                case RETURN -> new Return(b.terminatorValue() == null ? null
                        : operand(fn, b.terminatorValue()), ta);
            };
            blocks.add(new Block(b.id(), preds, instrs, term));
        }
        return new Function(fn.name(), params, type(fn.returnType()), anchor(declPos, sourceFile), blocks);
    }

    private static Operand operand(VJavaSsaIr.Function fn, VJavaSsaIr.Value v) {
        VJavaSsaIr.Value r = fn.resolve(v);
        if (r.kind() == VJavaSsaIr.ValueKind.CONST) {
            return switch (r.type()) {
                case INT -> new IntConst((Long) r.constant());
                case FLOAT -> new FloatConst((Double) r.constant());
                case BOOL -> new BoolConst(((Integer) r.constant()) != 0);
                case VOID -> throw new IllegalStateException("void-Konstante");
            };
        }
        if (r.kind() == VJavaSsaIr.ValueKind.PARAM && r.id() != r.paramIndex()) {
            throw new IllegalStateException("Parameter " + r.paramIndex() + " hat Wertnummer " + r.id());
        }
        return new ValueRef(r.id());
    }

    private static Type type(VJavaSsaIr.ValueType t) {
        return switch (t) {
            case INT -> Type.INT;
            case FLOAT -> Type.FLOAT;
            case BOOL -> Type.BOOL;
            case VOID -> Type.VOID;
        };
    }

    private static Opcode opcode(VJavaSsaIr.Value v) {
        return switch (v.kind()) {
            case BINARY -> binaryOpcode(v.op());
            case COMPARE -> compareOpcode(v.op());
            case NEGATE -> Opcode.NEG;
            case NOT -> Opcode.NOT;
            case CALL -> Opcode.CALL;
            case BUILTIN -> Opcode.BUILTIN;
            case PHI -> Opcode.PHI;
            default -> throw new IllegalStateException("Keine Instruktion: " + v.kind());
        };
    }

    private static Opcode binaryOpcode(String op) {
        return switch (op) {
            case "+" -> Opcode.ADD;
            case "-" -> Opcode.SUB;
            case "*" -> Opcode.MUL;
            case "/" -> Opcode.DIV;
            default -> Opcode.REM;
        };
    }

    private static Opcode compareOpcode(String op) {
        return switch (op) {
            case "==" -> Opcode.CMP_EQ;
            case "!=" -> Opcode.CMP_NE;
            case "<" -> Opcode.CMP_LT;
            case "<=" -> Opcode.CMP_LE;
            case ">" -> Opcode.CMP_GT;
            default -> Opcode.CMP_GE;
        };
    }

    private static Anchor anchor(VJavaCoreAst.Pos pos, String sourceFile) {
        if (pos == null) {
            return null;
        }
        return new Anchor(pos.sourceFile() != null ? pos.sourceFile() : sourceFile, pos.line(), pos.column());
    }

    // =================================================================================================================
    // Printer
    // =================================================================================================================

    /**
     * Druckt ein Modul im Textformat.
     *
     * @param module Modul
     * @return KIR-Text
     */
    public static String print(Module module) {
        StringBuilder sb = new StringBuilder();
        sb.append("kir ").append(FORMAT_VERSION).append('\n');
        sb.append("module ").append(module.name()).append(' ').append(quote(module.sourceFile())).append('\n');
        for (Function f : module.functions()) {
            sb.append('\n');
            sb.append("fn ").append(f.name()).append('(');
            for (int i = 0; i < f.params().size(); i++) {
                Param p = f.params().get(i);
                sb.append(i > 0 ? ", " : "").append('%').append(p.id()).append(": ").append(p.type().keyword());
            }
            sb.append(") -> ").append(f.returnType().keyword());
            appendAnchor(sb, f.anchor(), module.sourceFile());
            sb.append(" {\n");
            for (Block b : f.blocks()) {
                sb.append('b').append(b.id()).append(':');
                if (!b.predecessors().isEmpty()) {
                    sb.append(" preds(");
                    for (int i = 0; i < b.predecessors().size(); i++) {
                        sb.append(i > 0 ? ", " : "").append('b').append(b.predecessors().get(i));
                    }
                    sb.append(')');
                }
                sb.append('\n');
                for (Instruction in : b.instructions()) {
                    sb.append("  %").append(in.result()).append(": ").append(in.type().keyword()).append(" = ")
                            .append(in.opcode().mnemonic());
                    switch (in.opcode()) {
                        case PHI -> {
                            for (int i = 0; i < in.incoming().size(); i++) {
                                PhiInput pi = in.incoming().get(i);
                                sb.append(i > 0 ? ", [" : " [").append('b').append(pi.block()).append(": ");
                                appendOperand(sb, pi.value());
                                sb.append(']');
                            }
                        }
                        case CALL, BUILTIN -> {
                            sb.append(' ').append(in.callee()).append('(');
                            appendOperands(sb, in.operands());
                            sb.append(')');
                        }
                        default -> {
                            sb.append(' ');
                            appendOperands(sb, in.operands());
                        }
                    }
                    appendAnchor(sb, in.anchor(), module.sourceFile());
                    sb.append('\n');
                }
                sb.append("  ");
                switch (b.terminator()) {
                    case Jump j -> sb.append("jump b").append(j.target());
                    case Branch br -> {
                        sb.append("br ");
                        appendOperand(sb, br.condition());
                        sb.append(", b").append(br.ifTrue()).append(", b").append(br.ifFalse());
                    }
                    case Return r -> {
                        sb.append("ret");
                        if (r.value() != null) {
                            sb.append(' ');
                            appendOperand(sb, r.value());
                        }
                    }
                }
                appendAnchor(sb, b.terminator().anchor(), module.sourceFile());
                sb.append('\n');
            }
            sb.append("}\n");
        }
        return sb.toString();
    }

    private static void appendOperands(StringBuilder sb, List<Operand> ops) {
        for (int i = 0; i < ops.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            appendOperand(sb, ops.get(i));
        }
    }

    private static void appendOperand(StringBuilder sb, Operand op) {
        switch (op) {
            case ValueRef v -> sb.append('%').append(v.id());
            case IntConst c -> sb.append("int ").append(c.value());
            case FloatConst c -> sb.append("float ").append(Double.toString(c.value()));
            case BoolConst c -> sb.append("bool ").append(c.value());
        }
    }

    private static void appendAnchor(StringBuilder sb, Anchor a, String moduleFile) {
        if (a == null) {
            return;
        }
        sb.append(" @");
        if (!Objects.equals(a.file(), moduleFile)) {
            sb.append(quote(a.file())).append(':');
        }
        sb.append(a.line()).append(':').append(a.column());
    }

    private static String quote(String s) {
        String v = s == null ? "" : s;
        return "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    // =================================================================================================================
    // Parser
    // =================================================================================================================

    /**
     * Parst KIR-Text.
     *
     * @param text KIR-Text
     * @return Modul
     * @throws KirParseException bei Syntaxfehlern
     */
    public static Module parse(String text) {
        String[] lines = text.split("\n", -1);
        int[] idx = {0};
        Cursor header = new Cursor(next(lines, idx, true), idx[0]);
        header.expect("kir ");
        String version = header.word();
        if (!version.equals(FORMAT_VERSION)) {
            throw new KirParseException(idx[0], "Nicht unterstützte KIR-Version " + version);
        }
        header.end();
        Cursor mod = new Cursor(next(lines, idx, true), idx[0]);
        mod.expect("module ");
        String name = mod.word();
        mod.expect(" ");
        String file = mod.string();
        mod.end();
        List<Function> functions = new ArrayList<>();
        while (true) {
            String line = next(lines, idx, false);
            if (line == null) {
                break;
            }
            if (line.isEmpty()) {
                continue;
            }
            functions.add(parseFunction(line, lines, idx, file));
        }
        return new Module(name, file, functions);
    }

    private static String next(String[] lines, int[] idx, boolean required) {
        if (idx[0] >= lines.length || (idx[0] == lines.length - 1 && lines[idx[0]].isEmpty())) {
            if (required) {
                throw new KirParseException(idx[0] + 1, "Unerwartetes Textende");
            }
            return null;
        }
        return lines[idx[0]++];
    }

    private static Function parseFunction(String first, String[] lines, int[] idx, String file) {
        Cursor c = new Cursor(first, idx[0]);
        c.expect("fn ");
        String name = c.word();
        c.expect("(");
        List<Param> params = new ArrayList<>();
        if (!c.peek(")")) {
            do {
                int id = c.value();
                c.expect(": ");
                params.add(new Param(id, c.type()));
            } while (c.accept(", "));
        }
        c.expect(") -> ");
        Type ret = c.type();
        Anchor anchor = c.anchor(file);
        c.expect(" {");
        c.end();
        List<Block> blocks = new ArrayList<>();
        String line = next(lines, idx, true);
        while (!line.equals("}")) {
            Cursor bc = new Cursor(line, idx[0]);
            int id = bc.label();
            bc.expect(":");
            List<Integer> preds = new ArrayList<>();
            if (bc.accept(" preds(")) {
                do {
                    preds.add(bc.label());
                } while (bc.accept(", "));
                bc.expect(")");
            }
            bc.end();
            List<Instruction> instrs = new ArrayList<>();
            Terminator term = null;
            while (term == null) {
                Cursor ic = new Cursor(next(lines, idx, true), idx[0]);
                ic.expect("  ");
                if (ic.peek("%")) {
                    instrs.add(parseInstruction(ic, file));
                } else {
                    term = parseTerminator(ic, file);
                }
                ic.end();
            }
            blocks.add(new Block(id, preds, instrs, term));
            line = next(lines, idx, true);
        }
        return new Function(name, params, ret, anchor, blocks);
    }

    private static Instruction parseInstruction(Cursor c, String file) {
        int result = c.value();
        c.expect(": ");
        Type type = c.type();
        c.expect(" = ");
        String mnemonic = c.word();
        Opcode op = Opcode.of(mnemonic);
        if (op == null) {
            throw c.error("Unbekannter Opcode '" + mnemonic + "'");
        }
        List<Operand> ops = new ArrayList<>();
        List<PhiInput> incoming = new ArrayList<>();
        String callee = null;
        switch (op) {
            case PHI -> {
                c.expect(" [");
                do {
                    int block = c.label();
                    c.expect(": ");
                    incoming.add(new PhiInput(block, c.operand()));
                    c.expect("]");
                } while (c.accept(", ["));
            }
            case CALL, BUILTIN -> {
                c.expect(" ");
                callee = c.word();
                c.expect("(");
                if (!c.peek(")")) {
                    do {
                        ops.add(c.operand());
                    } while (c.accept(", "));
                }
                c.expect(")");
            }
            default -> {
                c.expect(" ");
                ops.add(c.operand());
                for (int i = 1; i < op.arity(); i++) {
                    c.expect(", ");
                    ops.add(c.operand());
                }
            }
        }
        return new Instruction(result, type, op, callee, ops, incoming, c.anchor(file));
    }

    private static Terminator parseTerminator(Cursor c, String file) {
        if (c.accept("jump ")) {
            int target = c.label();
            return new Jump(target, c.anchor(file));
        }
        if (c.accept("br ")) {
            Operand cond = c.operand();
            c.expect(", ");
            int t = c.label();
            c.expect(", ");
            int f = c.label();
            return new Branch(cond, t, f, c.anchor(file));
        }
        if (c.accept("ret")) {
            Operand v = null;
            if (c.peek(" ") && !c.peek(" @")) {
                c.expect(" ");
                v = c.operand();
            }
            return new Return(v, c.anchor(file));
        }
        throw c.error("Instruktion oder Terminator erwartet");
    }

    private static final class Cursor {
        private final String s;
        private final int line;
        private int i;

        Cursor(String s, int line) {
            this.s = s;
            this.line = line;
        }

        KirParseException error(String message) {
            return new KirParseException(line, message + " (Spalte " + (i + 1) + ": '" + s + "')");
        }

        boolean peek(String t) {
            return s.startsWith(t, i);
        }

        boolean accept(String t) {
            if (peek(t)) {
                i += t.length();
                return true;
            }
            return false;
        }

        void expect(String t) {
            if (!accept(t)) {
                throw error("'" + t + "' erwartet");
            }
        }

        void end() {
            if (i != s.length()) {
                throw error("Zeilenende erwartet");
            }
        }

        String word() {
            int start = i;
            while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_'
                    || s.charAt(i) == '.' || s.charAt(i) == '$')) {
                i++;
            }
            if (start == i) {
                throw error("Bezeichner erwartet");
            }
            return s.substring(start, i);
        }

        int number() {
            int start = i;
            while (i < s.length() && Character.isDigit(s.charAt(i))) {
                i++;
            }
            if (start == i) {
                throw error("Zahl erwartet");
            }
            try {
                return Integer.parseInt(s.substring(start, i));
            } catch (NumberFormatException e) {
                throw error("Zahl außerhalb des Bereichs");
            }
        }

        int value() {
            expect("%");
            return number();
        }

        int label() {
            expect("b");
            return number();
        }

        Type type() {
            String w = word();
            Type t = Type.of(w);
            if (t == null) {
                throw error("Typ erwartet, gefunden '" + w + "'");
            }
            return t;
        }

        String token() {
            int start = i;
            while (i < s.length() && s.charAt(i) != ',' && s.charAt(i) != ')' && s.charAt(i) != ']'
                    && s.charAt(i) != ' ') {
                i++;
            }
            return s.substring(start, i);
        }

        Operand operand() {
            if (peek("%")) {
                return new ValueRef(value());
            }
            String kind = word();
            expect(" ");
            String lit = token();
            try {
                return switch (kind) {
                    case "int" -> new IntConst(Long.parseLong(lit));
                    case "float" -> new FloatConst(Double.parseDouble(lit));
                    case "bool" -> {
                        if (!lit.equals("true") && !lit.equals("false")) {
                            throw error("bool-Literal erwartet");
                        }
                        yield new BoolConst(lit.equals("true"));
                    }
                    default -> throw error("Operand erwartet, gefunden '" + kind + "'");
                };
            } catch (NumberFormatException e) {
                throw error("Ungültiges Literal '" + lit + "'");
            }
        }

        String string() {
            expect("\"");
            StringBuilder sb = new StringBuilder();
            while (i < s.length() && s.charAt(i) != '"') {
                char ch = s.charAt(i++);
                if (ch == '\\' && i < s.length()) {
                    ch = s.charAt(i++);
                }
                sb.append(ch);
            }
            expect("\"");
            return sb.toString();
        }

        Anchor anchor(String moduleFile) {
            if (!accept(" @")) {
                return null;
            }
            String file = moduleFile;
            if (peek("\"")) {
                file = string();
                expect(":");
            }
            int l = number();
            expect(":");
            return new Anchor(file, l, number());
        }
    }

    // =================================================================================================================
    // Verifikation
    // =================================================================================================================

    /**
     * Prüft die strukturellen KIR-Invarianten (eindeutige Definitionen, definierte Operanden, Kanten konsistent zu
     * Vorgängerlisten, Phi-Eingänge = Vorgänger, Typen der Konstanten und Bedingungen).
     *
     * @param module Modul
     * @return gefundene Verstöße (leer = gültig)
     */
    public static List<String> verify(Module module) {
        List<String> errors = new ArrayList<>();
        for (Function f : module.functions()) {
            String fn = f.name() + ": ";
            Map<Integer, Type> defs = new HashMap<>();
            for (Param p : f.params()) {
                if (defs.put(p.id(), p.type()) != null) {
                    errors.add(fn + "Wert %" + p.id() + " mehrfach definiert");
                }
            }
            Map<Integer, Block> blocks = new LinkedHashMap<>();
            for (Block b : f.blocks()) {
                if (blocks.put(b.id(), b) != null) {
                    errors.add(fn + "Block b" + b.id() + " mehrfach definiert");
                }
                for (Instruction in : b.instructions()) {
                    if (defs.put(in.result(), in.type()) != null) {
                        errors.add(fn + "Wert %" + in.result() + " mehrfach definiert");
                    }
                }
            }
            if (f.blocks().isEmpty()) {
                errors.add(fn + "keine Blöcke");
                continue;
            }
            Map<Integer, List<Integer>> computedPreds = new HashMap<>();
            for (Block b : f.blocks()) {
                for (int s : b.terminator().successors()) {
                    if (!blocks.containsKey(s)) {
                        errors.add(fn + "b" + b.id() + " springt zu unbekanntem Block b" + s);
                    }
                    computedPreds.computeIfAbsent(s, k -> new ArrayList<>()).add(b.id());
                }
            }
            int entry = f.blocks().get(0).id();
            if (!f.blocks().get(0).predecessors().isEmpty() || computedPreds.containsKey(entry)) {
                errors.add(fn + "Eintrittsblock hat Vorgänger");
            }
            for (Block b : f.blocks()) {
                Set<Integer> declared = new HashSet<>(b.predecessors());
                Set<Integer> actual = new HashSet<>(computedPreds.getOrDefault(b.id(), List.of()));
                if (!declared.equals(actual)) {
                    errors.add(fn + "b" + b.id() + " Vorgänger " + b.predecessors() + " passen nicht zu Kanten "
                            + actual);
                }
                for (Instruction in : b.instructions()) {
                    if (in.opcode() == Opcode.PHI) {
                        List<Integer> phiBlocks = new ArrayList<>();
                        for (PhiInput pi : in.incoming()) {
                            phiBlocks.add(pi.block());
                            checkOperand(fn, pi.value(), defs, errors);
                        }
                        if (!phiBlocks.equals(b.predecessors())) {
                            errors.add(fn + "%" + in.result() + " Phi-Eingänge " + phiBlocks + " ≠ Vorgänger "
                                    + b.predecessors());
                        }
                    } else {
                        for (Operand o : in.operands()) {
                            checkOperand(fn, o, defs, errors);
                        }
                        if (in.opcode().arity() >= 0 && in.operands().size() != in.opcode().arity()) {
                            errors.add(fn + "%" + in.result() + " falsche Operandenzahl");
                        }
                    }
                }
                if (b.terminator() instanceof Branch br) {
                    checkOperand(fn, br.condition(), defs, errors);
                    Type t = br.condition() instanceof ValueRef v ? defs.get(v.id()) : br.condition().constantType();
                    if (t != Type.BOOL) {
                        errors.add(fn + "b" + b.id() + " Verzweigung auf Nicht-bool");
                    }
                } else if (b.terminator() instanceof Return r) {
                    if ((r.value() == null) != (f.returnType() == Type.VOID)) {
                        errors.add(fn + "b" + b.id() + " ret passt nicht zum Rückgabetyp " + f.returnType());
                    } else if (r.value() != null) {
                        checkOperand(fn, r.value(), defs, errors);
                    }
                }
            }
        }
        return errors;
    }

    private static void checkOperand(String fn, Operand o, Map<Integer, Type> defs, List<String> errors) {
        if (o instanceof ValueRef v && !defs.containsKey(v.id())) {
            errors.add(fn + "Operand %" + v.id() + " ist nicht definiert");
        }
    }
}
