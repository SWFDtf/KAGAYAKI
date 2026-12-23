package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Binary;
import de.swfdtf.parser.VJavaCoreAst.BoolLit;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.CondBranch;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.ExprStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldAccess;
import de.swfdtf.parser.VJavaCoreAst.FloatLit;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.IfExpr;
import de.swfdtf.parser.VJavaCoreAst.IfStmt;
import de.swfdtf.parser.VJavaCoreAst.IntLit;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaCoreAst.WhileStmt;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * SSA-Zwischenrepräsentation für den vJava-Bytecode-Compiler ({@code #1026}).
 *
 * <p>Aufbau direkt aus dem getypten AST nach Braun et al., „Simple and Efficient Construction of Static Single
 * Assignment Form“ (2013): lokale Wertnummerierung pro Block, Phi-Knoten beim Lesen über Blockgrenzen,
 * unvollständige Phis in noch nicht versiegelten Schleifenköpfen und anschließendes Entfernen trivialer Phis.
 * Unterstützt wird die skalare Teilsprache: {@code Int}/{@code Float}/{@code Bool}-Parameter und -Locals,
 * Arithmetik, Vergleiche, Kurzschlusslogik, {@code if}-Ausdrücke und -Anweisungen, {@code while}, {@code return},
 * Aufrufe anderer übersetzbarer Funktionen desselben Moduls sowie {@code toFloat}/{@code toInt}/{@code sqrt}.</p>
 */
public final class VJavaSsaIr {

    private VJavaSsaIr() {
    }

    /** JVM-nahe Werttypen der IR. */
    public enum ValueType {
        /** vJava {@code Int} → JVM {@code long}. */
        INT("J", 2),
        /** vJava {@code Float} → JVM {@code double}. */
        FLOAT("D", 2),
        /** vJava {@code Bool} → JVM {@code boolean} (int 0/1). */
        BOOL("Z", 1),
        /** vJava {@code Unit} → JVM {@code void}. */
        VOID("V", 0);

        private final String descriptor;
        private final int width;

        ValueType(String descriptor, int width) {
            this.descriptor = descriptor;
            this.width = width;
        }

        /**
         * Liefert den JVM-Typdeskriptor.
         *
         * @return Deskriptor ({@code J}, {@code D}, {@code Z}, {@code V})
         */
        public String descriptor() {
            return descriptor;
        }

        /**
         * Liefert die Anzahl lokaler Variablen-Slots.
         *
         * @return Slot-Breite
         */
        public int width() {
            return width;
        }
    }

    /** Art eines SSA-Werts. */
    public enum ValueKind {
        /** Konstante. */
        CONST,
        /** Funktionsparameter. */
        PARAM,
        /** Arithmetik ({@code + - * / %}). */
        BINARY,
        /** Vergleich (Ergebnis {@code BOOL}). */
        COMPARE,
        /** Arithmetische Negation. */
        NEGATE,
        /** Logische Negation. */
        NOT,
        /** Eingebaute Konvertierung/Funktion ({@code toFloat}, {@code toInt}, {@code sqrt}). */
        BUILTIN,
        /** Aufruf einer anderen Funktion des Moduls. */
        CALL,
        /** Phi-Knoten. */
        PHI
    }

    /** SSA-Wert (genau eine Definition). */
    public static final class Value {
        final int id;
        final ValueKind kind;
        final ValueType type;
        final String op;
        final Object constant;
        final int paramIndex;
        final List<Value> operands = new ArrayList<>();
        Block block;
        final VJavaCoreAst.Pos pos;
        /** Quellname der ersten Variable, die diesen Wert trägt (für die LocalVariableTable, #1075). */
        String name;

        Value(int id, ValueKind kind, ValueType type, String op, Object constant, int paramIndex, Block block,
              VJavaCoreAst.Pos pos) {
            this.id = id;
            this.kind = kind;
            this.type = type;
            this.op = op;
            this.constant = constant;
            this.paramIndex = paramIndex;
            this.block = block;
            this.pos = pos;
        }

        /**
         * Liefert den Quellpositionsanker (Ausdruck bzw. Parameter, aus dem der Wert entstand).
         *
         * @return Position oder {@code null} (z. B. bei Phi-Knoten)
         */
        public VJavaCoreAst.Pos pos() {
            return pos;
        }

        /**
         * Liefert die Wertnummer.
         *
         * @return Nummer
         */
        public int id() {
            return id;
        }

        /**
         * Liefert die Art.
         *
         * @return Art
         */
        public ValueKind kind() {
            return kind;
        }

        /**
         * Liefert den Typ.
         *
         * @return Typ
         */
        public ValueType type() {
            return type;
        }

        /**
         * Liefert Operator, Builtin- oder Funktionsname.
         *
         * @return Operator oder {@code null}
         */
        public String op() {
            return op;
        }

        /**
         * Liefert den Konstantenwert ({@link Long}, {@link Double} oder {@link Integer} für Bool).
         *
         * @return Konstante oder {@code null}
         */
        public Object constant() {
            return constant;
        }

        /**
         * Liefert den Parameterindex.
         *
         * @return Index oder {@code -1}
         */
        public int paramIndex() {
            return paramIndex;
        }

        /**
         * Liefert die Operanden (bei Phis in Reihenfolge der Vorgängerblöcke).
         *
         * @return Operanden
         */
        public List<Value> operands() {
            return Collections.unmodifiableList(operands);
        }

        /**
         * Liefert den definierenden Block.
         *
         * @return Block
         */
        public Block block() {
            return block;
        }

        @Override
        public String toString() {
            return kind == ValueKind.CONST ? String.valueOf(constant) : "v" + id;
        }
    }

    /** Art des Blockabschlusses. */
    public enum TerminatorKind {
        /** Unbedingter Sprung. */
        JUMP,
        /** Bedingte Verzweigung. */
        BRANCH,
        /** Rückkehr. */
        RETURN
    }

    /** Basisblock. */
    public static final class Block {
        final int id;
        final List<Value> phis = new ArrayList<>();
        final List<Value> instructions = new ArrayList<>();
        final List<Block> preds = new ArrayList<>();
        final Map<String, Value> defs = new HashMap<>();
        final Map<String, Value> incompletePhis = new LinkedHashMap<>();
        boolean sealed;
        TerminatorKind terminator;
        Value terminatorValue;
        Block trueTarget;
        Block falseTarget;
        VJavaCoreAst.Pos terminatorPos;

        Block(int id) {
            this.id = id;
        }

        /**
         * Liefert die Blocknummer.
         *
         * @return Nummer
         */
        public int id() {
            return id;
        }

        /**
         * Liefert die Phi-Knoten.
         *
         * @return Phis
         */
        public List<Value> phis() {
            return Collections.unmodifiableList(phis);
        }

        /**
         * Liefert die Instruktionen (ohne Phis).
         *
         * @return Instruktionen
         */
        public List<Value> instructions() {
            return Collections.unmodifiableList(instructions);
        }

        /**
         * Liefert die Vorgängerblöcke.
         *
         * @return Vorgänger
         */
        public List<Block> predecessors() {
            return Collections.unmodifiableList(preds);
        }

        /**
         * Liefert die Art des Abschlusses.
         *
         * @return Abschluss oder {@code null}
         */
        public TerminatorKind terminator() {
            return terminator;
        }

        /**
         * Liefert Bedingung bzw. Rückgabewert des Abschlusses.
         *
         * @return Wert oder {@code null}
         */
        public Value terminatorValue() {
            return terminatorValue;
        }

        /**
         * Liefert das Sprungziel bzw. den Dann-Nachfolger.
         *
         * @return Block oder {@code null}
         */
        public Block trueTarget() {
            return trueTarget;
        }

        /**
         * Liefert den Sonst-Nachfolger einer Verzweigung.
         *
         * @return Block oder {@code null}
         */
        public Block falseTarget() {
            return falseTarget;
        }

        /**
         * Liefert den Quellpositionsanker des Terminators (Anweisung bzw. Ausdruck, der die Kante erzeugt).
         *
         * @return Position oder {@code null}
         */
        public VJavaCoreAst.Pos terminatorPos() {
            return terminatorPos;
        }

        /**
         * Liefert die Nachfolger.
         *
         * @return Nachfolger
         */
        public List<Block> successors() {
            if (terminator == TerminatorKind.JUMP) {
                return List.of(trueTarget);
            }
            if (terminator == TerminatorKind.BRANCH) {
                return List.of(trueTarget, falseTarget);
            }
            return List.of();
        }
    }

    /** Übersetzte Funktion in SSA-Form. */
    public static final class Function {
        final String name;
        final List<ValueType> paramTypes;
        final ValueType returnType;
        final List<Block> blocks = new ArrayList<>();
        final Map<Value, Value> replacements = new IdentityHashMap<>();
        final Set<String> callees = new LinkedHashSet<>();
        final Block entry;

        Function(String name, List<ValueType> paramTypes, ValueType returnType) {
            this.name = name;
            this.paramTypes = List.copyOf(paramTypes);
            this.returnType = returnType;
            this.entry = new Block(0);
            blocks.add(entry);
        }

        /**
         * Liefert den Funktionsnamen.
         *
         * @return Name
         */
        public String name() {
            return name;
        }

        /**
         * Liefert die Parametertypen.
         *
         * @return Typen
         */
        public List<ValueType> paramTypes() {
            return paramTypes;
        }

        /**
         * Liefert den Rückgabetyp.
         *
         * @return Typ
         */
        public ValueType returnType() {
            return returnType;
        }

        /**
         * Liefert den JVM-Methodendeskriptor.
         *
         * @return Deskriptor, z. B. {@code (JD)D}
         */
        public String descriptor() {
            StringBuilder sb = new StringBuilder("(");
            for (ValueType t : paramTypes) {
                sb.append(t.descriptor());
            }
            return sb.append(')').append(returnType.descriptor()).toString();
        }

        /**
         * Liefert den Eintrittsblock.
         *
         * @return Block
         */
        public Block entry() {
            return entry;
        }

        /**
         * Liefert die Namen aufgerufener Modulfunktionen.
         *
         * @return Aufrufziele
         */
        public Set<String> callees() {
            return Collections.unmodifiableSet(callees);
        }

        /**
         * Löst einen Wert über entfernte triviale Phis auf.
         *
         * @param v Wert
         * @return Repräsentant
         */
        public Value resolve(Value v) {
            Value cur = v;
            Value next = replacements.get(cur);
            while (next != null) {
                cur = next;
                next = replacements.get(cur);
            }
            return cur;
        }

        /**
         * Prüft, ob ein Phi als trivial entfernt wurde.
         *
         * @param v Wert
         * @return {@code true}, wenn ersetzt
         */
        public boolean isReplaced(Value v) {
            return replacements.containsKey(v);
        }

        /**
         * Liefert die vom Eintritt erreichbaren Blöcke in Reverse-Postorder.
         *
         * @return Blöcke
         */
        public List<Block> reversePostOrder() {
            List<Block> post = new ArrayList<>();
            Set<Block> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            Deque<Object[]> stack = new ArrayDeque<>();
            stack.push(new Object[]{entry, 0});
            seen.add(entry);
            while (!stack.isEmpty()) {
                Object[] top = stack.peek();
                Block b = (Block) top[0];
                int i = (Integer) top[1];
                List<Block> succ = b.successors();
                if (i < succ.size()) {
                    top[1] = i + 1;
                    Block s = succ.get(i);
                    if (seen.add(s)) {
                        stack.push(new Object[]{s, 0});
                    }
                } else {
                    stack.pop();
                    post.add(b);
                }
            }
            Collections.reverse(post);
            return post;
        }

        /**
         * Zählt die verbleibenden (nicht trivialen) Phi-Knoten in erreichbaren Blöcken.
         *
         * @return Anzahl
         */
        public int livePhiCount() {
            int n = 0;
            for (Block b : reversePostOrder()) {
                for (Value p : b.phis) {
                    if (!isReplaced(p)) {
                        n++;
                    }
                }
            }
            return n;
        }

        /**
         * Prüft die SSA-Eigenschaft: jeder Wert ist genau einmal definiert und jeder Operand ist ein definierter
         * Wert der Funktion.
         *
         * @return {@code true}, wenn erfüllt
         */
        public boolean verifySingleAssignment() {
            Set<Value> defined = Collections.newSetFromMap(new IdentityHashMap<>());
            List<Block> rpo = reversePostOrder();
            for (Block b : rpo) {
                for (Value p : b.phis) {
                    if (!isReplaced(p) && !defined.add(p)) {
                        return false;
                    }
                }
                for (Value v : b.instructions) {
                    if (!defined.add(v)) {
                        return false;
                    }
                }
            }
            for (Block b : rpo) {
                List<Value> uses = new ArrayList<>();
                for (Value p : b.phis) {
                    if (!isReplaced(p)) {
                        uses.addAll(p.operands);
                    }
                }
                for (Value v : b.instructions) {
                    uses.addAll(v.operands);
                }
                if (b.terminatorValue != null) {
                    uses.add(b.terminatorValue);
                }
                for (Value u : uses) {
                    Value r = resolve(u);
                    if (r.kind != ValueKind.CONST && r.kind != ValueKind.PARAM && !defined.contains(r)) {
                        return false;
                    }
                }
            }
            return true;
        }

        /**
         * Erzeugt eine Textdarstellung der IR.
         *
         * @return IR-Text
         */
        public String dump() {
            StringBuilder sb = new StringBuilder("fn ").append(name).append(descriptor()).append('\n');
            for (Block b : reversePostOrder()) {
                sb.append("b").append(b.id).append(':');
                for (Block p : b.preds) {
                    sb.append(" <- b").append(p.id);
                }
                sb.append('\n');
                for (Value p : b.phis) {
                    if (!isReplaced(p)) {
                        sb.append("  v").append(p.id).append(" = phi");
                        for (Value o : p.operands) {
                            sb.append(' ').append(resolve(o));
                        }
                        sb.append('\n');
                    }
                }
                for (Value v : b.instructions) {
                    sb.append("  v").append(v.id).append(" = ").append(v.kind.name().toLowerCase(Locale.ROOT));
                    if (v.op != null) {
                        sb.append(' ').append(v.op);
                    }
                    for (Value o : v.operands) {
                        sb.append(' ').append(resolve(o));
                    }
                    sb.append('\n');
                }
                if (b.terminator == null) {
                    sb.append("  <offen>\n");
                    continue;
                }
                switch (b.terminator) {
                    case JUMP -> sb.append("  jump b").append(b.trueTarget.id).append('\n');
                    case BRANCH -> sb.append("  br ").append(resolve(b.terminatorValue)).append(" b")
                            .append(b.trueTarget.id).append(" b").append(b.falseTarget.id).append('\n');
                    default -> sb.append("  ret").append(b.terminatorValue != null
                            ? " " + resolve(b.terminatorValue) : "").append('\n');
                }
            }
            return sb.toString();
        }
    }

    /** Signaturen der übersetzbaren Modulfunktionen. */
    public interface Signatures {
        /**
         * Liefert die Signatur einer Modulfunktion.
         *
         * @param name Funktionsname
         * @return Parameter- und Rückgabetypen (letzter Eintrag) oder {@code null}, wenn nicht übersetzbar
         */
        List<ValueType> signature(String name);
    }

    /** Ausnahme für Konstrukte außerhalb der übersetzbaren Teilsprache. */
    public static final class UnsupportedConstructException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        /** Position des Konstrukts (nicht serialisiert). */
        private final transient VJavaCoreAst.Pos pos;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Meldung
         * @param pos     Position
         */
        public UnsupportedConstructException(String message, VJavaCoreAst.Pos pos) {
            super(message);
            this.pos = pos;
        }

        /**
         * Liefert die Position.
         *
         * @return Position
         */
        public VJavaCoreAst.Pos pos() {
            return pos;
        }
    }

    /**
     * Baut die SSA-Form einer Funktion aus ihrem typgeprüften AST.
     *
     * @param fd         Funktionsdeklaration
     * @param checked    Typprüfergebnis (Ausdruckstypen)
     * @param signatures Signaturen übersetzbarer Modulfunktionen
     * @return SSA-Funktion
     * @throws UnsupportedConstructException bei nicht übersetzbaren Konstrukten
     */
    public static Function build(FunctionDecl fd, VJavaTypeChecker.Result checked, Signatures signatures) {
        return build(fd, checked, signatures, Map.of());
    }

    /**
     * Baut die SSA-Form einer Funktion und expandiert dabei kleine {@code @inline}-Helfer am Aufrufort
     * ({@code #1035}); endrekursive {@code @tailrec}-Funktionen werden zu einer Schleife (Rücksprung auf den
     * Funktionsanfang, Parameter als Phis).
     *
     * @param fd         Funktionsdeklaration
     * @param checked    Typprüfergebnis (Ausdruckstypen)
     * @param signatures Signaturen übersetzbarer Modulfunktionen
     * @param inlineable {@code @inline}-Helfer nach Name
     * @return SSA-Funktion
     * @throws UnsupportedConstructException bei nicht übersetzbaren Konstrukten
     */
    public static Function build(FunctionDecl fd, VJavaTypeChecker.Result checked, Signatures signatures,
                                 Map<String, FunctionDecl> inlineable) {
        List<ValueType> sig = signatures.signature(fd.name());
        if (sig == null) {
            throw new UnsupportedConstructException("Signatur nicht skalar/monomorph", fd.pos());
        }
        Builder b = new Builder(fd, checked, signatures, sig, inlineable);
        b.lower();
        b.removeTrivialPhis();
        return b.fn;
    }

    /**
     * Bildet einen vJava-Typ auf einen IR-Typ ab; Newtypes werden auf ihren Grundtyp abgebildet.
     *
     * @param type    aufgelöster Typ
     * @param checked Typprüfergebnis (Newtype-Informationen)
     * @return IR-Typ oder {@code null}, wenn nicht skalar
     */
    public static ValueType valueType(VJavaType type, VJavaTypeChecker.Result checked) {
        VJavaType t = VJavaType.resolve(type);
        while (t instanceof VJavaType.Con c && checked.isNewtype(c.id())) {
            // Newtypes haben dieselbe JVM-Darstellung wie ihr Grundtyp (#1036)
            t = VJavaType.resolve(checked.newtypeUnderlying(c.id()));
        }
        return valueType(t);
    }

    /**
     * Bildet einen vJava-Typ auf einen IR-Typ ab.
     *
     * @param type aufgelöster Typ
     * @return IR-Typ oder {@code null}, wenn nicht skalar
     */
    public static ValueType valueType(VJavaType type) {
        VJavaType t = VJavaType.resolve(type);
        if (t.equals(VJavaType.INT)) {
            return ValueType.INT;
        }
        if (t.equals(VJavaType.FLOAT)) {
            return ValueType.FLOAT;
        }
        if (t.equals(VJavaType.BOOL)) {
            return ValueType.BOOL;
        }
        if (t.equals(VJavaType.UNIT)) {
            return ValueType.VOID;
        }
        return null;
    }

    private static final class Builder {
        private final FunctionDecl decl;
        private final VJavaTypeChecker.Result checked;
        private final Signatures signatures;
        private final Function fn;
        private final Deque<Map<String, String>> scopes = new ArrayDeque<>();
        private final Map<String, ValueType> varTypes = new HashMap<>();
        private int nextValue;
        private int nextBlock = 1;
        private int nextVar;
        private Block current;
        private VJavaCoreAst.Pos anchor;
        private final Map<String, FunctionDecl> inlineable;
        private int inlineDepth;
        private final Set<Call> tailCalls;
        private final List<String> paramKeys = new ArrayList<>();
        private Block loopHeader;

        Builder(FunctionDecl decl, VJavaTypeChecker.Result checked, Signatures signatures, List<ValueType> sig,
                Map<String, FunctionDecl> inlineable) {
            this.decl = decl;
            this.checked = checked;
            this.signatures = signatures;
            this.inlineable = inlineable;
            this.tailCalls = decl.hasAnnotation("tailrec") ? VJavaTypeChecker.tailCalls(decl) : Set.of();
            this.fn = new Function(decl.name(), sig.subList(0, sig.size() - 1), sig.get(sig.size() - 1));
        }

        void lower() {
            current = fn.entry;
            current.sealed = true;
            scopes.push(new HashMap<>());
            for (int i = 0; i < decl.params().size(); i++) {
                ValueType t = fn.paramTypes.get(i);
                Value p = new Value(nextValue++, ValueKind.PARAM, t, null, null, i, fn.entry,
                        decl.params().get(i).pos());
                String key = declare(decl.params().get(i).name(), t);
                paramKeys.add(key);
                write(key, current, p);
            }
            if (decl.hasAnnotation("tailrec")) {
                // Endrekursion → Schleife: Parameter werden im (erst am Ende versiegelten) Kopf zu Phis
                loopHeader = newBlock();
                jump(current, loopHeader);
                current = loopHeader;
            }
            lowerBlock(decl.body());
            if (loopHeader != null) {
                seal(loopHeader);
            }
            if (current != null) {
                if (fn.returnType != ValueType.VOID) {
                    throw new UnsupportedConstructException("Pfad ohne 'return' in '" + decl.name() + "'",
                            decl.pos());
                }
                anchor = decl.pos();
                terminate(current, TerminatorKind.RETURN, null, null, null);
                current = null;
            }
        }

        private String declare(String name, ValueType t) {
            String key = name + "#" + nextVar++;
            scopes.peek().put(name, key);
            varTypes.put(key, t);
            return key;
        }

        private String lookup(String name) {
            for (Map<String, String> s : scopes) {
                String k = s.get(name);
                if (k != null) {
                    return k;
                }
            }
            return null;
        }

        private void lowerBlock(List<Stmt> stmts) {
            scopes.push(new HashMap<>());
            for (Stmt s : stmts) {
                if (current == null) {
                    break;
                }
                lowerStmt(s);
            }
            scopes.pop();
        }

        private void lowerStmt(Stmt s) {
            VJavaCoreAst.Pos saved = anchor;
            anchor = s.pos();
            try {
                lowerStmtAnchored(s);
            } finally {
                anchor = saved;
            }
        }

        private void lowerStmtAnchored(Stmt s) {
            switch (s) {
                case LetStmt l -> {
                    Value v = expr(l.value());
                    write(declare(l.name(), v.type), current, v);
                }
                case AssignStmt a -> {
                    String key = lookup(a.name());
                    if (key == null) {
                        throw new UnsupportedConstructException("Zuweisung an Modulvariable", a.pos());
                    }
                    Value v = expr(a.value());
                    write(key, current, v);
                }
                case ExprStmt es -> expr(es.expr());
                case ReturnStmt r -> {
                    if (loopHeader != null && r.value() != null) {
                        lowerTailReturn(r.value());
                        return;
                    }
                    Value v = r.value() == null ? null : expr(r.value());
                    if (v != null && v.type == ValueType.VOID) {
                        v = null;
                    }
                    terminate(current, TerminatorKind.RETURN, v, null, null);
                    current = null;
                }
                case IfStmt i -> lowerIf(i);
                case WhileStmt w -> {
                    Block header = newBlock();
                    jump(current, header);
                    current = header;
                    Value cond = expr(w.condition());
                    Block body = newBlock();
                    Block exit = newBlock();
                    branch(current, cond, body, exit);
                    seal(body);
                    current = body;
                    lowerBlock(w.body());
                    if (current != null) {
                        jump(current, header);
                    }
                    seal(header);
                    seal(exit);
                    current = exit;
                }
                default -> throw new UnsupportedConstructException("Anweisung nicht übersetzbar: "
                        + s.getClass().getSimpleName(), s.pos());
            }
        }

        /** {@code return e} in einer {@code @tailrec}-Funktion: Selbstaufrufe in Endposition werden zu Rücksprüngen. */
        private void lowerTailReturn(Expr e) {
            if (e instanceof Call c && tailCalls.contains(c)) {
                List<Value> args = new ArrayList<>();
                for (Expr a : c.args()) {
                    args.add(expr(a));
                }
                for (int i = 0; i < args.size(); i++) {
                    write(paramKeys.get(i), current, args.get(i));
                }
                jump(current, loopHeader);
                current = null;
            } else if (e instanceof IfExpr ie) {
                Value cond = expr(ie.condition());
                Block then = newBlock();
                Block otherwise = newBlock();
                branch(current, cond, then, otherwise);
                seal(then);
                seal(otherwise);
                current = then;
                lowerTailReturn(ie.then());
                current = otherwise;
                lowerTailReturn(ie.otherwise());
                current = null;
            } else {
                Value v = expr(e);
                terminate(current, TerminatorKind.RETURN, v.type == ValueType.VOID ? null : v, null, null);
                current = null;
            }
        }

        private void lowerIf(IfStmt i) {
            Block join = newBlock();
            for (CondBranch br : i.branches()) {
                Value cond = expr(br.condition());
                Block then = newBlock();
                Block otherwise = newBlock();
                branch(current, cond, then, otherwise);
                seal(then);
                seal(otherwise);
                current = then;
                lowerBlock(br.body());
                if (current != null) {
                    jump(current, join);
                }
                current = otherwise;
            }
            lowerBlock(i.elseBody());
            if (current != null) {
                jump(current, join);
            }
            seal(join);
            current = join.preds.isEmpty() ? null : join;
        }

        private ValueType typeOf(Expr e) {
            VJavaType t = checked.exprType(e);
            ValueType vt = t == null ? null : valueType(t, checked);
            if (vt == null) {
                throw new UnsupportedConstructException("Ausdruckstyp nicht skalar: "
                        + (t == null ? "?" : VJavaType.show(t)), e.pos());
            }
            return vt;
        }

        private Value expr(Expr e) {
            VJavaCoreAst.Pos saved = anchor;
            anchor = e.pos();
            try {
                return exprAnchored(e);
            } finally {
                anchor = saved;
            }
        }

        private Value exprAnchored(Expr e) {
            switch (e) {
                case IntLit i -> {
                    return constant(ValueType.INT, i.value());
                }
                case FloatLit f -> {
                    return constant(ValueType.FLOAT, f.value());
                }
                case BoolLit b -> {
                    return constant(ValueType.BOOL, b.value() ? 1 : 0);
                }
                case Name n -> {
                    String key = lookup(n.name());
                    if (key == null) {
                        throw new UnsupportedConstructException("Zugriff auf Nicht-Local '" + n.name() + "'",
                                n.pos());
                    }
                    return read(key, current);
                }
                case Binary b -> {
                    return binary(b);
                }
                case Unary u -> {
                    Value v = expr(u.operand());
                    if (u.op().equals("!")) {
                        return instr(ValueKind.NOT, ValueType.BOOL, null, v);
                    }
                    return instr(ValueKind.NEGATE, v.type, null, v);
                }
                case IfExpr ie -> {
                    ValueType t = typeOf(ie);
                    String tmp = declare("$if", t);
                    Value cond = expr(ie.condition());
                    Block then = newBlock();
                    Block otherwise = newBlock();
                    Block join = newBlock();
                    branch(current, cond, then, otherwise);
                    seal(then);
                    seal(otherwise);
                    current = then;
                    Value thenValue = expr(ie.then());
                    write(tmp, current, thenValue);
                    jump(current, join);
                    current = otherwise;
                    Value elseValue = expr(ie.otherwise());
                    write(tmp, current, elseValue);
                    jump(current, join);
                    seal(join);
                    current = join;
                    return read(tmp, join);
                }
                case Call c -> {
                    return call(c);
                }
                case FieldAccess fa when fa.field().equals("value")
                        && checked.exprType(fa.target()) instanceof VJavaType.Con nc && checked.isNewtype(nc.id()) -> {
                    // Newtype auspacken kostet nichts: gleiche JVM-Darstellung
                    return expr(fa.target());
                }
                default -> throw new UnsupportedConstructException("Ausdruck nicht übersetzbar: "
                        + e.getClass().getSimpleName(), e.pos());
            }
        }

        private Value binary(Binary b) {
            switch (b.op()) {
                case "&&", "||" -> {
                    boolean and = b.op().equals("&&");
                    String tmp = declare("$sc", ValueType.BOOL);
                    Value l = expr(b.left());
                    write(tmp, current, l);
                    Block rhs = newBlock();
                    Block join = newBlock();
                    if (and) {
                        branch(current, l, rhs, join);
                    } else {
                        branch(current, l, join, rhs);
                    }
                    seal(rhs);
                    current = rhs;
                    Value r = expr(b.right());
                    write(tmp, current, r);
                    jump(current, join);
                    seal(join);
                    current = join;
                    return read(tmp, join);
                }
                case "==", "!=", "<", "<=", ">", ">=" -> {
                    Value l = expr(b.left());
                    Value r = expr(b.right());
                    if (l.type == ValueType.BOOL && !(b.op().equals("==") || b.op().equals("!="))) {
                        throw new UnsupportedConstructException("Ordnungsvergleich auf Bool", b.pos());
                    }
                    return instr(ValueKind.COMPARE, ValueType.BOOL, b.op(), l, r);
                }
                default -> {
                    ValueType t = typeOf(b);
                    if (t != ValueType.INT && t != ValueType.FLOAT) {
                        throw new UnsupportedConstructException("Operator " + b.op() + " auf " + t, b.pos());
                    }
                    Value l = expr(b.left());
                    Value r = expr(b.right());
                    return instr(ValueKind.BINARY, t, b.op(), l, r);
                }
            }
        }

        private Value call(Call c) {
            if (!(c.callee() instanceof Name n)) {
                throw new UnsupportedConstructException("Nur direkte Aufrufe sind übersetzbar", c.pos());
            }
            if (lookup(n.name()) != null) {
                throw new UnsupportedConstructException("Aufruf lokaler Funktionswerte", c.pos());
            }
            if (signatures.signature(n.name()) == null && c.args().size() == 1
                    && checked.exprType(c) instanceof VJavaType.Con nc && checked.isNewtype(nc.id())) {
                // Newtype-Konstruktor ist die Identität
                return expr(c.args().get(0));
            }
            FunctionDecl helper = inlineable.get(n.name());
            if (helper != null && canInline(helper, c)) {
                return inline(helper, c);
            }
            List<Value> args = new ArrayList<>();
            for (Expr a : c.args()) {
                args.add(expr(a));
            }
            Value[] ops = args.toArray(new Value[0]);
            switch (n.name()) {
                case "toFloat" -> {
                    return instr(ValueKind.BUILTIN, ValueType.FLOAT, "toFloat", ops);
                }
                case "toInt" -> {
                    return instr(ValueKind.BUILTIN, ValueType.INT, "toInt", ops);
                }
                case "sqrt" -> {
                    return instr(ValueKind.BUILTIN, ValueType.FLOAT, "sqrt", ops);
                }
                default -> {
                    List<ValueType> sig = signatures.signature(n.name());
                    if (sig == null) {
                        throw new UnsupportedConstructException("Aufruf von '" + n.name()
                                + "' ist nicht übersetzbar", c.pos());
                    }
                    fn.callees.add(n.name());
                    return instr(ValueKind.CALL, sig.get(sig.size() - 1), n.name(), ops);
                }
            }
        }

        private boolean canInline(FunctionDecl helper, Call c) {
            return inlineDepth < 8 && helper.params().size() == c.args().size() && !helper.async()
                    && helper.body().size() == 1 && helper.body().get(0) instanceof ReturnStmt r
                    && r.value() != null && !helper.name().equals(decl.name())
                    && !callsItself(helper) && !helper.hasAnnotation("tailrec");
        }

        private static boolean callsItself(FunctionDecl h) {
            Set<String> refs = new HashSet<>();
            VJavaTypeChecker.collectNames(((ReturnStmt) h.body().get(0)).value(), refs);
            return refs.contains(h.name());
        }

        /** Expandiert einen kleinen {@code @inline}-Helfer: Argumente werden einmal ausgewertet und gebunden. */
        private Value inline(FunctionDecl helper, Call c) {
            List<Value> args = new ArrayList<>();
            for (Expr a : c.args()) {
                args.add(expr(a));
            }
            Deque<Map<String, String>> saved = new ArrayDeque<>(scopes);
            scopes.clear();
            scopes.push(new HashMap<>());
            inlineDepth++;
            try {
                for (int i = 0; i < args.size(); i++) {
                    String key = declare(helper.params().get(i).name(), args.get(i).type);
                    write(key, current, args.get(i));
                }
                return expr(((ReturnStmt) helper.body().get(0)).value());
            } finally {
                inlineDepth--;
                scopes.clear();
                for (Iterator<Map<String, String>> it = saved.descendingIterator(); it.hasNext(); ) {
                    scopes.push(it.next());
                }
            }
        }

        // ---- SSA-Konstruktion nach Braun et al. ----

        private Block newBlock() {
            Block b = new Block(nextBlock++);
            fn.blocks.add(b);
            return b;
        }

        private Value constant(ValueType t, Object v) {
            return new Value(nextValue++, ValueKind.CONST, t, null, v, -1, current, anchor);
        }

        private Value instr(ValueKind kind, ValueType t, String op, Value... operands) {
            Value v = new Value(nextValue++, kind, t, op, null, -1, current, anchor);
            Collections.addAll(v.operands, operands);
            current.instructions.add(v);
            return v;
        }

        private void terminate(Block b, TerminatorKind kind, Value value, Block t, Block f) {
            b.terminator = kind;
            b.terminatorPos = anchor;
            b.terminatorValue = value;
            b.trueTarget = t;
            b.falseTarget = f;
        }

        private void jump(Block from, Block to) {
            terminate(from, TerminatorKind.JUMP, null, to, null);
            to.preds.add(from);
        }

        private void branch(Block from, Value cond, Block t, Block f) {
            terminate(from, TerminatorKind.BRANCH, cond, t, f);
            t.preds.add(from);
            f.preds.add(from);
        }

        private void write(String var, Block b, Value v) {
            if (v.name == null && var.indexOf('#') > 0) {
                v.name = var.substring(0, var.indexOf('#'));
            }
            b.defs.put(var, v);
        }

        private Value read(String var, Block b) {
            Value v = b.defs.get(var);
            return v != null ? v : readRecursive(var, b);
        }

        private Value readRecursive(String var, Block b) {
            Value val;
            if (!b.sealed) {
                val = newPhi(var, b);
                b.incompletePhis.put(var, val);
            } else if (b.preds.size() == 1) {
                val = read(var, b.preds.get(0));
            } else if (b.preds.isEmpty()) {
                throw new UnsupportedConstructException("Variable ohne Definition: " + var, decl.pos());
            } else {
                Value phi = newPhi(var, b);
                write(var, b, phi);
                val = addPhiOperands(var, phi);
            }
            write(var, b, val);
            return val;
        }

        private Value newPhi(String var, Block b) {
            Value phi = new Value(nextValue++, ValueKind.PHI, varTypes.get(var), null, null, -1, b, null);
            b.phis.add(phi);
            return phi;
        }

        private Value addPhiOperands(String var, Value phi) {
            for (Block p : phi.block.preds) {
                phi.operands.add(read(var, p));
            }
            return phi;
        }

        private void seal(Block b) {
            for (Map.Entry<String, Value> e : b.incompletePhis.entrySet()) {
                addPhiOperands(e.getKey(), e.getValue());
            }
            b.incompletePhis.clear();
            b.sealed = true;
        }

        void removeTrivialPhis() {
            boolean changed = true;
            while (changed) {
                changed = false;
                for (Block b : fn.blocks) {
                    for (Value phi : b.phis) {
                        if (fn.isReplaced(phi)) {
                            continue;
                        }
                        Set<Value> distinct = Collections.newSetFromMap(new IdentityHashMap<>());
                        for (Value o : phi.operands) {
                            Value r = fn.resolve(o);
                            if (r != phi) {
                                distinct.add(r);
                            }
                        }
                        if (distinct.size() == 1) {
                            fn.replacements.put(phi, distinct.iterator().next());
                            changed = true;
                        }
                    }
                }
            }
        }
    }
}
