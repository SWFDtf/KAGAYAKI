package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaCoreAst;
import de.swfdtf.parser.VJavaCoreParser;
import de.swfdtf.parser.VJavaTypeChecker;
import de.swfdtf.tools.KagayakiIr.Anchor;
import de.swfdtf.tools.KagayakiIr.BoolConst;
import de.swfdtf.tools.KagayakiIr.FloatConst;
import de.swfdtf.tools.KagayakiIr.Instruction;
import de.swfdtf.tools.KagayakiIr.IntConst;
import de.swfdtf.tools.KagayakiIr.Opcode;
import de.swfdtf.tools.KagayakiIr.Operand;
import de.swfdtf.tools.KagayakiIr.PhiInput;
import de.swfdtf.tools.KagayakiIr.Type;
import de.swfdtf.tools.KagayakiIr.ValueRef;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AST-zu-KIR-Lowering ({@code #5249}): senkt Kontrollfluss, {@code menu}-Konstrukte, Pattern-Matching und
 * Coroutinen in KIR-Basisblöcke ({@link KagayakiIr}) ab.
 *
 * <p>Die SSA-Form entsteht direkt aus dem AST nach Braun et al. (lokale Wertnummerierung, unvollständige Phis in
 * noch nicht versiegelten Blöcken, anschließende Entfernung trivialer Phis); dadurch genügt dieselbe Maschinerie
 * für strukturierten Kontrollfluss ({@code if}/{@code while}/{@code match}) und für den beliebigen Sprunggraphen
 * von VN-Labels. Blöcke stehen im Ergebnis in Reverse-Postorder, Werte und Blöcke sind dicht neu nummeriert.</p>
 *
 * <h2>Kernsprache ({@link #lower(VJavaTypeChecker.Result, String)})</h2>
 * <ul>
 *   <li><b>Kontrollfluss:</b> {@code if}/{@code elif}/{@code else}, {@code while}, {@code return}, Kurzschluss
 *   {@code &&}/{@code ||}, {@code if}-Ausdruck, Schattierung von Variablen.</li>
 *   <li><b>Pattern-Matching:</b> {@code match} über skalare Muster (Literal, Bindung, Wildcard) mit
 *   {@code when}-Guards, Zweige in Deklarationsreihenfolge. ADT-Konstruktor-, Tupel- und Listenmuster sind nicht
 *   senkbar, weil KIR nur Skalare kennt ({@link UnsupportedConstructException}).</li>
 *   <li><b>Coroutinen:</b> {@code async def}; {@code await frame()} wird {@code builtin frame()} (Ergebnis
 *   {@code float} = dt), {@code await sleep(s)} wird {@code builtin sleep(s)}, {@code await f(..)} wird
 *   {@code call f(..)}. Der {@link IrInterpreter} hält den Aufrufstapel explizit und kann an diesen
 *   Suspensionspunkten anhalten.</li>
 *   <li><b>Builtins:</b> {@code toFloat}, {@code toInt}, {@code sqrt}, {@code trace}.</li>
 * </ul>
 *
 * <h2>VN-Skripte ({@link #lowerScript(VJavaAst.ProjectAst, String)})</h2>
 * <p>Ein Skript wird zu <em>einer</em> KIR-Funktion {@code main}; jedes erreichbare Label ist ein Basisblock,
 * {@code jump} eine Kante, VN-Variablen sind SSA-Werte. Beobachtbare Ereignisse sind Host-Builtins:
 * {@code builtin say(speakerId, textId, werte..)} und {@code builtin menu(captionId, {textId, aktiv,
 * ausgeblendetWennInaktiv}..)} (liefert den gewählten Index, danach folgt eine Vergleichskette zu den
 * Auswahlkörpern). Texte stehen in {@link LoweredScript#texts()}. Unterstützt: {@code say}, {@code $}/{@code
 * default}, {@code if}/{@code elif}/{@code else}, {@code while}, {@code menu}, {@code jump}, {@code return}.
 * Ausdrücke sind skalar (Int/Float/Bool).</p>
 */
public final class IrLowering {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\[([A-Za-z_][A-Za-z0-9_]*)]");
    private static final Pattern WORD_AND = Pattern.compile("\\band\\b");
    private static final Pattern WORD_OR = Pattern.compile("\\bor\\b");
    private static final Pattern WORD_NOT = Pattern.compile("\\bnot\\b");

    private IrLowering() {
    }

    /** Nicht senkbares Konstrukt (mit Quellposition, soweit bekannt). */
    public static final class UnsupportedConstructException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Beschreibung des Konstrukts
         * @param pos     Quellposition oder {@code null}
         */
        public UnsupportedConstructException(String message, VJavaCoreAst.Pos pos) {
            super(pos == null ? message : message + " (" + pos.sourceFile() + ":" + pos.line() + ")");
        }
    }

    /**
     * Ergebnis der Skript-Senkung.
     *
     * @param module KIR-Modul mit der Funktion {@code main}
     * @param texts  Texttabelle; die {@code textId}/{@code speakerId}/{@code captionId}-Operanden der
     *               Host-Builtins indizieren diese Liste
     */
    public record LoweredScript(KagayakiIr.Module module, List<String> texts) {

        /**
         * Kopiert die Texttabelle.
         *
         * @param module KIR-Modul
         * @param texts  Texttabelle
         */
        public LoweredScript {
            texts = List.copyOf(texts);
        }
    }

    /** Signatur einer senkbaren Funktion. */
    private record Sig(Type ret, List<Type> params, boolean async) {
    }

    /** Wert eines Ausdrucks ({@code op == null} bei {@code void}). */
    private record Val(Operand op, Type type) {
    }

    // =================================================================================================================
    // Öffentliche API
    // =================================================================================================================

    /**
     * Prüft und senkt eine Kernsprachen-Quelle.
     *
     * @param sourceFile Dateiname für Positionen
     * @param source     vJava-Quelltext (Modulkopf {@code module name})
     * @return KIR-Modul aller Funktionen mit skalarer Signatur
     * @throws IllegalArgumentException      bei Typfehlern
     * @throws UnsupportedConstructException bei nicht senkbaren Konstrukten
     */
    public static KagayakiIr.Module lowerSource(String sourceFile, String source) {
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource(sourceFile, source);
        if (checked.hasErrors()) {
            throw new IllegalArgumentException("Typfehler: " + checked.diagnostics());
        }
        return lower(checked, VJavaCoreParser.parse(sourceFile, source).name());
    }

    /**
     * Senkt alle Funktionen mit skalarer Signatur ({@code Int}/{@code Float}/{@code Bool}/{@code Unit}) eines
     * typgeprüften Moduls. Funktionen mit anderen Signaturen (Records, Strings, Generics) werden übersprungen.
     *
     * @param checked typgeprüftes Programm ohne Fehler
     * @param module  Modulname
     * @return KIR-Modul
     * @throws UnsupportedConstructException bei nicht senkbaren Konstrukten in einer skalaren Funktion
     */
    public static KagayakiIr.Module lower(VJavaTypeChecker.Result checked, String module) {
        VJavaCoreAst.ModuleUnit unit = checked.link().module(module).unit();
        String file = unit.sourceFile();
        Map<String, Sig> sigs = new LinkedHashMap<>();
        List<VJavaCoreAst.FunctionDecl> decls = new ArrayList<>();
        for (VJavaCoreAst.Decl d : unit.decls()) {
            if (d instanceof VJavaCoreAst.FunctionDecl fd && fd.typeParams().isEmpty()) {
                Sig sig = signature(fd);
                if (sig != null) {
                    sigs.put(fd.name(), sig);
                    decls.add(fd);
                }
            }
        }
        List<KagayakiIr.Function> functions = new ArrayList<>();
        for (VJavaCoreAst.FunctionDecl fd : decls) {
            functions.add(new Lowerer(file, sigs, null).function(fd));
        }
        return new KagayakiIr.Module(module, file, functions);
    }

    /**
     * Senkt ein VN-Skript ab dem Einstiegslabel (nur von dort erreichbare Labels).
     *
     * @param project    gescanntes Projekt
     * @param entryLabel Einstiegslabel
     * @return KIR-Modul {@code script} mit Funktion {@code main} und Texttabelle
     * @throws UnsupportedConstructException bei nicht senkbaren Anweisungen
     */
    public static LoweredScript lowerScript(VJavaAst.ProjectAst project, String entryLabel) {
        VJavaAst.LabelNode entry = project.labels().get(entryLabel);
        if (entry == null) {
            throw new UnsupportedConstructException("Unbekanntes Einstiegslabel '" + entryLabel + "'", null);
        }
        List<String> texts = new ArrayList<>();
        Lowerer low = new Lowerer(entry.sourceFile(), Map.of(), texts, false);
        KagayakiIr.Function main = low.script(project, entry);
        return new LoweredScript(new KagayakiIr.Module("script", entry.sourceFile(), List.of(main)), texts);
    }

    /**
     * Senkt ein vollständiges VN-Projekt ab dem Einstiegslabel in ein verifizierbares Kontrollfluss-KIR
     * ({@code #5306}): Präsentations-, Audio-, Bewegungs- und Java-Block-Anweisungen werden als opake
     * Host-Builtins mit erhaltenem Quellanker abgebildet, dynamische Bedingungen als {@code flow_cond}-Builtins
     * und Sprung-/Aufruf-/Kollisions-/Timeout-Kanten als explizite KIR-Kontrollflusskanten.
     *
     * @param project    gescanntes Projekt
     * @param entryLabel Einstiegslabel
     * @return KIR-Modul {@code script} mit Funktion {@code main} und Texttabelle
     * @throws UnsupportedConstructException wenn das Einstiegslabel unbekannt ist
     */
    public static LoweredScript lowerScriptForFlow(VJavaAst.ProjectAst project, String entryLabel) {
        VJavaAst.LabelNode entry = project.labels().get(entryLabel);
        if (entry == null) {
            throw new UnsupportedConstructException("Unbekanntes Einstiegslabel '" + entryLabel + "'", null);
        }
        List<String> texts = new ArrayList<>();
        Lowerer low = new Lowerer(entry.sourceFile(), Map.of(), texts, true);
        KagayakiIr.Function main = low.script(project, entry);
        return new LoweredScript(new KagayakiIr.Module("script", entry.sourceFile(), List.of(main)), texts);
    }

    private static Sig signature(VJavaCoreAst.FunctionDecl fd) {
        List<Type> params = new ArrayList<>();
        for (VJavaCoreAst.Param p : fd.params()) {
            Type t = scalar(p.type());
            if (t == null || t == Type.VOID) {
                return null;
            }
            params.add(t);
        }
        Type ret = fd.returnType() == null ? Type.VOID : scalar(fd.returnType());
        if (ret == null) {
            return null;
        }
        return new Sig(ret, params, fd.async());
    }

    private static Type scalar(VJavaCoreAst.TypeRef ref) {
        if (ref instanceof VJavaCoreAst.NamedTypeRef n && n.qualifier() == null && n.args().isEmpty()) {
            return switch (n.name()) {
                case "Int" -> Type.INT;
                case "Float" -> Type.FLOAT;
                case "Bool" -> Type.BOOL;
                case "Unit" -> Type.VOID;
                default -> null;
            };
        }
        return null;
    }

    // =================================================================================================================
    // SSA-Konstruktion (Braun et al.)
    // =================================================================================================================

    private static final class Blk {
        final int id;
        final List<Blk> preds = new ArrayList<>();
        final List<Ins> phis = new ArrayList<>();
        final List<Ins> body = new ArrayList<>();
        final Map<String, Operand> defs = new HashMap<>();
        final Map<String, Ins> incomplete = new LinkedHashMap<>();
        Term term;
        boolean sealed;

        Blk(int id) {
            this.id = id;
        }
    }

    private static final class Ins {
        final int result;
        final Type type;
        final Opcode op;
        final String callee;
        final List<Operand> operands = new ArrayList<>();
        final List<Operand> phiOps = new ArrayList<>();
        final Anchor anchor;

        Ins(int result, Type type, Opcode op, String callee, Anchor anchor) {
            this.result = result;
            this.type = type;
            this.op = op;
            this.callee = callee;
            this.anchor = anchor;
        }
    }

    private static final class Term {
        final Operand value;
        final Blk onTrue;
        final Blk onFalse;
        final Anchor anchor;

        Term(Operand value, Blk onTrue, Blk onFalse, Anchor anchor) {
            this.value = value;
            this.onTrue = onTrue;
            this.onFalse = onFalse;
            this.anchor = anchor;
        }

        boolean isJump() {
            return onTrue != null && onFalse == null;
        }

        boolean isBranch() {
            return onFalse != null;
        }
    }

    /** Baut genau eine KIR-Funktion. */
    private static final class Lowerer {
        private final String file;
        private final Map<String, Sig> sigs;
        private final List<String> texts;
        private final boolean flowMode;
        private final Map<String, Integer> textIds = new HashMap<>();
        private final List<Blk> blocks = new ArrayList<>();
        private final Map<Integer, Type> valueTypes = new HashMap<>();
        private final Deque<Map<String, String>> scopes = new ArrayDeque<>();
        private final Map<String, Type> keyTypes = new HashMap<>();
        private VJavaAst.ProjectAst currentProject;
        private int nextValue;
        private int nextKey;
        private Blk cur;
        private Type retType = Type.VOID;
        private VJavaCoreAst.Pos forced;

        Lowerer(String file, Map<String, Sig> sigs, List<String> texts) {
            this(file, sigs, texts, false);
        }

        Lowerer(String file, Map<String, Sig> sigs, List<String> texts, boolean flowMode) {
            this.file = file;
            this.sigs = sigs;
            this.texts = texts;
            this.flowMode = flowMode;
        }

        // ---------------------------------------------------------------------------------------------------------
        // Funktionen der Kernsprache
        // ---------------------------------------------------------------------------------------------------------

        KagayakiIr.Function function(VJavaCoreAst.FunctionDecl fd) {
            Sig sig = sigs.get(fd.name());
            retType = sig.ret();
            Blk entry = newBlock();
            entry.sealed = true;
            cur = entry;
            scopes.push(new HashMap<>());
            List<KagayakiIr.Param> params = new ArrayList<>();
            for (int i = 0; i < fd.params().size(); i++) {
                Type t = sig.params().get(i);
                int id = nextValue++;
                valueTypes.put(id, t);
                params.add(new KagayakiIr.Param(id, t));
                write(declare(fd.params().get(i).name(), t), entry, new ValueRef(id));
            }
            block(fd.body());
            if (cur != null) {
                if (retType != Type.VOID) {
                    throw new UnsupportedConstructException("Pfad ohne 'return' in '" + fd.name() + "'", fd.pos());
                }
                terminate(new Term(null, null, null, anchor(fd.pos())));
            }
            return finish(fd.name(), params, retType, anchor(fd.pos()));
        }

        // ---------------------------------------------------------------------------------------------------------
        // Blöcke, Variablen, Instruktionen
        // ---------------------------------------------------------------------------------------------------------

        private Blk newBlock() {
            Blk b = new Blk(blocks.size());
            blocks.add(b);
            return b;
        }

        private void pushScope() {
            scopes.push(new HashMap<>());
        }

        private void popScope() {
            scopes.pop();
        }

        private String declare(String name, Type type) {
            String key = name + "#" + nextKey++;
            scopes.peek().put(name, key);
            keyTypes.put(key, type);
            return key;
        }

        private String lookup(String name) {
            for (Map<String, String> s : scopes) {
                String key = s.get(name);
                if (key != null) {
                    return key;
                }
            }
            return null;
        }

        private String temp(Type type) {
            String key = "$t" + nextKey++;
            keyTypes.put(key, type);
            return key;
        }

        private void write(String key, Blk b, Operand v) {
            b.defs.put(key, v);
        }

        private Operand read(String key, Blk b) {
            Operand v = b.defs.get(key);
            if (v != null) {
                return v;
            }
            if (!b.sealed) {
                Ins phi = newPhi(b, key);
                b.incomplete.put(key, phi);
                v = new ValueRef(phi.result);
            } else if (b.preds.size() == 1) {
                v = read(key, b.preds.get(0));
            } else if (b.preds.isEmpty()) {
                throw new UnsupportedConstructException("Variable '" + key.replaceAll("#.*", "")
                        + "' ist nicht auf allen Pfaden definiert", forced);
            } else {
                Ins phi = newPhi(b, key);
                v = new ValueRef(phi.result);
                write(key, b, v);
                fillPhi(phi, key, b);
            }
            write(key, b, v);
            return v;
        }

        private Ins newPhi(Blk b, String key) {
            Ins phi = new Ins(nextValue++, keyTypes.get(key), Opcode.PHI, null, null);
            valueTypes.put(phi.result, phi.type);
            b.phis.add(phi);
            return phi;
        }

        private void fillPhi(Ins phi, String key, Blk b) {
            for (Blk p : b.preds) {
                phi.phiOps.add(read(key, p));
            }
        }

        private void seal(Blk b) {
            for (Map.Entry<String, Ins> e : new ArrayList<>(b.incomplete.entrySet())) {
                fillPhi(e.getValue(), e.getKey(), b);
            }
            b.incomplete.clear();
            b.sealed = true;
        }

        private Type typeOf(Operand o) {
            return o instanceof ValueRef v ? valueTypes.get(v.id()) : o.constantType();
        }

        private Val emit(Opcode op, Type type, String callee, List<Operand> operands, VJavaCoreAst.Pos pos) {
            Ins in = new Ins(nextValue++, type, op, callee, anchor(pos));
            in.operands.addAll(operands);
            valueTypes.put(in.result, type);
            cur.body.add(in);
            return type == Type.VOID ? new Val(null, Type.VOID) : new Val(new ValueRef(in.result), type);
        }

        private Anchor anchor(VJavaCoreAst.Pos pos) {
            VJavaCoreAst.Pos p = forced != null ? forced : pos;
            if (p == null) {
                return null;
            }
            return new Anchor(p.sourceFile() != null ? p.sourceFile() : file, p.line(), p.column());
        }

        private void terminate(Term t) {
            cur.term = t;
            if (t.isJump()) {
                t.onTrue.preds.add(cur);
            } else if (t.isBranch()) {
                t.onTrue.preds.add(cur);
                t.onFalse.preds.add(cur);
            }
            cur = null;
        }

        private void jumpTo(Blk target, VJavaCoreAst.Pos pos) {
            terminate(new Term(null, target, null, anchor(pos)));
        }

        private void branch(Operand cond, Blk onTrue, Blk onFalse, VJavaCoreAst.Pos pos) {
            terminate(new Term(cond, onTrue, onFalse, anchor(pos)));
        }

        private UnsupportedConstructException unsupported(String what, VJavaCoreAst.Pos pos) {
            return new UnsupportedConstructException(what + " ist nicht in KIR senkbar", forced != null ? forced : pos);
        }

        // ---------------------------------------------------------------------------------------------------------
        // Anweisungen
        // ---------------------------------------------------------------------------------------------------------

        private void block(List<VJavaCoreAst.Stmt> body) {
            pushScope();
            for (VJavaCoreAst.Stmt s : body) {
                if (cur == null) {
                    break;
                }
                stmt(s);
            }
            popScope();
        }

        private void stmt(VJavaCoreAst.Stmt s) {
            switch (s) {
                case VJavaCoreAst.LetStmt l -> {
                    Val v = expr(l.value());
                    requireValue(v, l.pos());
                    write(declare(l.name(), v.type()), cur, v.op());
                }
                case VJavaCoreAst.AssignStmt a -> {
                    String key = lookup(a.name());
                    if (key == null) {
                        throw unsupported("Zuweisung an Nicht-Local '" + a.name() + "'", a.pos());
                    }
                    Val v = expr(a.value());
                    requireType(v, keyTypes.get(key), a.pos());
                    write(key, cur, v.op());
                }
                case VJavaCoreAst.ExprStmt e -> expr(e.expr());
                case VJavaCoreAst.ReturnStmt r -> {
                    Val v = r.value() == null ? new Val(null, Type.VOID) : expr(r.value());
                    requireType(v, retType, r.pos());
                    terminate(new Term(v.op(), null, null, anchor(r.pos())));
                }
                case VJavaCoreAst.IfStmt i -> {
                    List<Supplier<Val>> conds = new ArrayList<>();
                    List<Runnable> bodies = new ArrayList<>();
                    for (VJavaCoreAst.CondBranch b : i.branches()) {
                        conds.add(() -> expr(b.condition()));
                        bodies.add(() -> block(b.body()));
                    }
                    ifChain(conds, bodies, i.elseBody().isEmpty() ? null : () -> block(i.elseBody()), i.pos());
                }
                case VJavaCoreAst.WhileStmt w -> whileLoop(() -> expr(w.condition()), () -> block(w.body()),
                        w.pos());
                default -> throw unsupported("Anweisung " + s.getClass().getSimpleName(), s.pos());
            }
        }

        private void ifChain(List<Supplier<Val>> conds, List<Runnable> bodies, Runnable elseBody,
                             VJavaCoreAst.Pos pos) {
            Blk join = newBlock();
            for (int i = 0; i < conds.size(); i++) {
                Val c = conds.get(i).get();
                requireType(c, Type.BOOL, pos);
                Blk thenB = newBlock();
                Blk nextB = newBlock();
                branch(c.op(), thenB, nextB, pos);
                thenB.sealed = true;
                nextB.sealed = true;
                cur = thenB;
                bodies.get(i).run();
                if (cur != null) {
                    jumpTo(join, pos);
                }
                cur = nextB;
            }
            if (elseBody != null) {
                elseBody.run();
            }
            if (cur != null) {
                jumpTo(join, pos);
            }
            join.sealed = true;
            cur = join.preds.isEmpty() ? null : join;
        }

        private void whileLoop(Supplier<Val> cond, Runnable body, VJavaCoreAst.Pos pos) {
            Blk header = newBlock();
            jumpTo(header, pos);
            cur = header;
            Val c = cond.get();
            requireType(c, Type.BOOL, pos);
            Blk bodyB = newBlock();
            if (c.op() instanceof BoolConst always && always.value()) {
                // while true: es gibt keinen Ausgang (kein break), der Code dahinter ist unerreichbar
                jumpTo(bodyB, pos);
                bodyB.sealed = true;
                cur = bodyB;
                body.run();
                if (cur != null) {
                    jumpTo(header, pos);
                }
                seal(header);
                cur = null;
                return;
            }
            Blk exit = newBlock();
            branch(c.op(), bodyB, exit, pos);
            bodyB.sealed = true;
            exit.sealed = true;
            cur = bodyB;
            body.run();
            if (cur != null) {
                jumpTo(header, pos);
            }
            seal(header);
            cur = exit;
        }

        private void requireValue(Val v, VJavaCoreAst.Pos pos) {
            if (v.type() == Type.VOID) {
                throw unsupported("Wert vom Typ Unit", pos);
            }
        }

        private void requireType(Val v, Type expected, VJavaCoreAst.Pos pos) {
            if (v.type() != expected) {
                throw unsupported("Typ " + v.type().keyword() + " statt " + expected.keyword(), pos);
            }
        }

        // ---------------------------------------------------------------------------------------------------------
        // Ausdrücke
        // ---------------------------------------------------------------------------------------------------------

        private Val expr(VJavaCoreAst.Expr e) {
            return switch (e) {
                case VJavaCoreAst.IntLit l -> new Val(new IntConst(l.value()), Type.INT);
                case VJavaCoreAst.FloatLit l -> new Val(new FloatConst(l.value()), Type.FLOAT);
                case VJavaCoreAst.BoolLit l -> new Val(new BoolConst(l.value()), Type.BOOL);
                case VJavaCoreAst.UnitLit u -> new Val(null, Type.VOID);
                case VJavaCoreAst.Name n -> name(n);
                case VJavaCoreAst.Binary b -> binary(b);
                case VJavaCoreAst.Unary u -> unary(u);
                case VJavaCoreAst.IfExpr i -> ifExpr(i);
                case VJavaCoreAst.Call c -> call(c, false);
                case VJavaCoreAst.Await a -> await(a);
                case VJavaCoreAst.Match m -> match(m);
                default -> throw unsupported("Ausdruck " + e.getClass().getSimpleName(), e.pos());
            };
        }

        private Val name(VJavaCoreAst.Name n) {
            String key = lookup(n.name());
            if (key == null) {
                throw unsupported("Zugriff auf Nicht-Local '" + n.name() + "'", n.pos());
            }
            return new Val(read(key, cur), keyTypes.get(key));
        }

        private Val unary(VJavaCoreAst.Unary u) {
            Val v = expr(u.operand());
            if (u.op().equals("-") && v.op() instanceof IntConst c) {
                return new Val(new IntConst(-c.value()), Type.INT);
            }
            if (u.op().equals("-") && v.op() instanceof FloatConst c) {
                return new Val(new FloatConst(-c.value()), Type.FLOAT);
            }
            return switch (u.op()) {
                case "-" -> {
                    if (v.type() != Type.INT && v.type() != Type.FLOAT) {
                        throw unsupported("Negation von " + v.type().keyword(), u.pos());
                    }
                    yield emit(Opcode.NEG, v.type(), null, List.of(v.op()), u.pos());
                }
                case "!" -> {
                    requireType(v, Type.BOOL, u.pos());
                    yield emit(Opcode.NOT, Type.BOOL, null, List.of(v.op()), u.pos());
                }
                default -> throw unsupported("Operator " + u.op(), u.pos());
            };
        }

        private Val binary(VJavaCoreAst.Binary b) {
            if (b.op().equals("&&") || b.op().equals("||")) {
                return shortCircuit(b);
            }
            Val l = expr(b.left());
            Val r = expr(b.right());
            Opcode oc = switch (b.op()) {
                case "+" -> Opcode.ADD;
                case "-" -> Opcode.SUB;
                case "*" -> Opcode.MUL;
                case "/" -> Opcode.DIV;
                case "%" -> Opcode.REM;
                case "==" -> Opcode.CMP_EQ;
                case "!=" -> Opcode.CMP_NE;
                case "<" -> Opcode.CMP_LT;
                case "<=" -> Opcode.CMP_LE;
                case ">" -> Opcode.CMP_GT;
                case ">=" -> Opcode.CMP_GE;
                default -> throw unsupported("Operator " + b.op(), b.pos());
            };
            requireValue(l, b.pos());
            requireType(r, l.type(), b.pos());
            boolean compare = oc.mnemonic().startsWith("cmp.");
            boolean equality = oc == Opcode.CMP_EQ || oc == Opcode.CMP_NE;
            if (l.type() == Type.BOOL && !equality) {
                throw unsupported("Operator " + b.op() + " auf bool", b.pos());
            }
            return emit(oc, compare ? Type.BOOL : l.type(), null, List.of(l.op(), r.op()), b.pos());
        }

        private Val shortCircuit(VJavaCoreAst.Binary b) {
            boolean and = b.op().equals("&&");
            Val l = expr(b.left());
            requireType(l, Type.BOOL, b.pos());
            String tmp = temp(Type.BOOL);
            Blk lhsEnd = cur;
            Blk rhs = newBlock();
            Blk join = newBlock();
            write(tmp, lhsEnd, new BoolConst(!and));
            branch(l.op(), and ? rhs : join, and ? join : rhs, b.pos());
            rhs.sealed = true;
            cur = rhs;
            Val r = expr(b.right());
            requireType(r, Type.BOOL, b.pos());
            write(tmp, cur, r.op());
            jumpTo(join, b.pos());
            join.sealed = true;
            cur = join;
            return new Val(read(tmp, join), Type.BOOL);
        }

        private Val ifExpr(VJavaCoreAst.IfExpr i) {
            Val c = expr(i.condition());
            requireType(c, Type.BOOL, i.pos());
            Blk thenB = newBlock();
            Blk elseB = newBlock();
            Blk join = newBlock();
            branch(c.op(), thenB, elseB, i.pos());
            thenB.sealed = true;
            elseB.sealed = true;
            cur = thenB;
            Val t = expr(i.then());
            String tmp = t.type() == Type.VOID ? null : temp(t.type());
            if (tmp != null) {
                write(tmp, cur, t.op());
            }
            jumpTo(join, i.pos());
            cur = elseB;
            Val e = expr(i.otherwise());
            requireType(e, t.type(), i.pos());
            if (tmp != null) {
                write(tmp, cur, e.op());
            }
            jumpTo(join, i.pos());
            join.sealed = true;
            cur = join;
            return tmp == null ? new Val(null, Type.VOID) : new Val(read(tmp, join), t.type());
        }

        private Val await(VJavaCoreAst.Await a) {
            if (a.operand() instanceof VJavaCoreAst.Call c) {
                return call(c, true);
            }
            throw unsupported("await auf Nicht-Aufruf", a.pos());
        }

        private Val call(VJavaCoreAst.Call c, boolean awaited) {
            if (!(c.callee() instanceof VJavaCoreAst.Name n)) {
                throw unsupported("Aufruf eines Funktionswerts", c.pos());
            }
            List<Val> args = new ArrayList<>();
            List<Operand> ops = new ArrayList<>();
            for (VJavaCoreAst.Expr a : c.args()) {
                Val v = expr(a);
                requireValue(v, c.pos());
                args.add(v);
                ops.add(v.op());
            }
            String f = n.name();
            Sig sig = sigs.get(f);
            if (sig != null && lookup(f) == null) {
                if (sig.async() != awaited) {
                    throw unsupported(sig.async() ? "async-Aufruf ohne await" : "await auf synchronen Aufruf",
                            c.pos());
                }
                checkArgs(f, sig.params(), args, c.pos());
                return emit(Opcode.CALL, sig.ret(), f, ops, c.pos());
            }
            return switch (f) {
                case "toFloat" -> builtin(f, Type.FLOAT, List.of(Type.INT), args, ops, c.pos(), false);
                case "toInt" -> builtin(f, Type.INT, List.of(Type.FLOAT), args, ops, c.pos(), false);
                case "sqrt" -> builtin(f, Type.FLOAT, List.of(Type.FLOAT), args, ops, c.pos(), false);
                case "trace" -> builtin(f, Type.VOID, List.of(Type.INT), args, ops, c.pos(), false);
                case "frame" -> builtin(f, Type.FLOAT, List.of(), args, ops, c.pos(), awaited);
                case "sleep" -> builtin(f, Type.VOID, List.of(Type.FLOAT), args, ops, c.pos(), awaited);
                default -> throw unsupported("Aufruf von '" + f + "'", c.pos());
            };
        }

        private Val builtin(String name, Type ret, List<Type> params, List<Val> args, List<Operand> ops,
                            VJavaCoreAst.Pos pos, boolean suspending) {
            if (suspending != (name.equals("frame") || name.equals("sleep"))) {
                throw unsupported(name + " ohne await", pos);
            }
            checkArgs(name, params, args, pos);
            return emit(Opcode.BUILTIN, ret, name, ops, pos);
        }

        private void checkArgs(String name, List<Type> params, List<Val> args, VJavaCoreAst.Pos pos) {
            if (params.size() != args.size()) {
                throw unsupported("Aufruf von '" + name + "' mit " + args.size() + " Argumenten", pos);
            }
            for (int i = 0; i < params.size(); i++) {
                requireType(args.get(i), params.get(i), pos);
            }
        }

        // ---------------------------------------------------------------------------------------------------------
        // Pattern-Matching
        // ---------------------------------------------------------------------------------------------------------

        private Val match(VJavaCoreAst.Match m) {
            Val s = expr(m.scrutinee());
            requireValue(s, m.pos());
            Blk join = newBlock();
            String tmp = null;
            Type resultType = null;
            boolean seenTrue = false;
            boolean seenFalse = false;
            for (VJavaCoreAst.MatchArm arm : m.arms()) {
                if (cur == null) {
                    break;
                }
                pushScope();
                Operand test = null;
                switch (arm.pattern()) {
                    case VJavaCoreAst.WildcardPattern w -> { }
                    case VJavaCoreAst.BindPattern b -> write(declare(b.name(), s.type()), cur, s.op());
                    case VJavaCoreAst.LiteralPattern l -> {
                        Val lit = expr(l.literal());
                        requireType(lit, s.type(), l.pos());
                        boolean complete = false;
                        if (lit.op() instanceof BoolConst bc && arm.guard() == null) {
                            // true/false ohne Guard decken Bool vollständig ab: der zweite Zweig braucht keinen Test
                            complete = bc.value() ? seenFalse : seenTrue;
                            seenTrue |= bc.value();
                            seenFalse |= !bc.value();
                        }
                        if (!complete) {
                            test = emit(Opcode.CMP_EQ, Type.BOOL, null, List.of(s.op(), lit.op()), l.pos()).op();
                        }
                    }
                    default -> throw unsupported("Muster " + arm.pattern().getClass().getSimpleName(),
                            arm.pattern().pos());
                }
                Blk fail = null;
                if (test != null) {
                    Blk ok = newBlock();
                    fail = newBlock();
                    branch(test, ok, fail, arm.pos());
                    ok.sealed = true;
                    cur = ok;
                }
                if (arm.guard() != null) {
                    Val g = expr(arm.guard());
                    requireType(g, Type.BOOL, arm.pos());
                    Blk body = newBlock();
                    if (fail == null) {
                        fail = newBlock();
                    }
                    branch(g.op(), body, fail, arm.pos());
                    body.sealed = true;
                    cur = body;
                }
                if (fail != null) {
                    fail.sealed = true;
                }
                Val v = expr(arm.body());
                if (resultType == null) {
                    resultType = v.type();
                    tmp = resultType == Type.VOID ? null : temp(resultType);
                }
                requireType(v, resultType, arm.pos());
                if (tmp != null) {
                    write(tmp, cur, v.op());
                }
                jumpTo(join, arm.pos());
                popScope();
                cur = fail;
            }
            if (cur != null) {
                throw unsupported("Nicht erschöpfendes match", m.pos());
            }
            join.sealed = true;
            cur = join;
            return tmp == null ? new Val(null, Type.VOID) : new Val(read(tmp, join), resultType);
        }

        // ---------------------------------------------------------------------------------------------------------
        // VN-Skripte
        // ---------------------------------------------------------------------------------------------------------

        KagayakiIr.Function script(VJavaAst.ProjectAst project, VJavaAst.LabelNode entryLabel) {
            this.currentProject = project;
            Blk entry = newBlock();
            entry.sealed = true;
            cur = entry;
            scopes.push(new HashMap<>());
            Map<String, Blk> labelBlocks = new LinkedHashMap<>();
            Deque<String> work = new ArrayDeque<>();
            forced = new VJavaCoreAst.Pos(entryLabel.sourceFile(), entryLabel.lineNumber(), 1);
            if (!flowMode) {
                for (VJavaAst.SetVarStatement d : project.defaultVariables()) {
                    setVar(d);
                }
            }
            Function<String, Blk> labelBlock = name -> {
                Blk b = labelBlocks.get(name);
                if (b == null) {
                    if (!project.labels().containsKey(name)) {
                        throw unsupported("Sprung zu unbekanntem Label '" + name + "'", null);
                    }
                    b = newBlock();
                    labelBlocks.put(name, b);
                    work.add(name);
                }
                return b;
            };
            this.labelResolver = labelBlock;
            jumpTo(labelBlock.apply(entryLabel.name()), forced);
            while (!work.isEmpty()) {
                String name = work.poll();
                VJavaAst.LabelNode label = project.labels().get(name);
                cur = labelBlocks.get(name);
                forced = new VJavaCoreAst.Pos(label.sourceFile(), label.lineNumber(), 1);
                vnBlock(label.statements());
                if (cur != null) {
                    terminate(new Term(null, null, null, anchor(forced)));
                }
            }
            for (Blk b : labelBlocks.values()) {
                seal(b);
            }
            return finish("main", List.of(), Type.VOID, anchor(new VJavaCoreAst.Pos(entryLabel.sourceFile(),
                    entryLabel.lineNumber(), 1)));
        }

        private Function<String, Blk> labelResolver;

        private int intern(String text) {
            Integer id = textIds.get(text);
            if (id == null) {
                id = texts.size();
                texts.add(text);
                textIds.put(text, id);
            }
            return id;
        }

        private void vnBlock(List<VJavaAst.Statement> statements) {
            for (VJavaAst.Statement s : statements) {
                if (cur == null) {
                    break;
                }
                vnStmt(s);
            }
        }

        private void setForced(String sourceFile, int line) {
            forced = new VJavaCoreAst.Pos(sourceFile, line, 1);
        }

        private void vnStmt(VJavaAst.Statement s) {
            switch (s) {
                case VJavaAst.SayStatement sy -> {
                    setForced(sy.sourceFile(), sy.lineNumber());
                    say(sy);
                }
                case VJavaAst.SetVarStatement set -> {
                    setForced(set.sourceFile(), set.lineNumber());
                    if (flowMode) {
                        emitFlowEffect(set.varName());
                    } else {
                        setVar(set);
                    }
                }
                case VJavaAst.IfStatement i -> {
                    setForced(i.sourceFile(), i.lineNumber());
                    List<Supplier<Val>> conds = new ArrayList<>();
                    List<Runnable> bodies = new ArrayList<>();
                    Runnable elseBody = null;
                    for (VJavaAst.IfBranch b : i.branches()) {
                        if (b.conditionExpr() == null) {
                            elseBody = () -> vnBlock(b.body());
                        } else {
                            conds.add(() -> vnCondExpr(b.conditionExpr(), i.sourceFile(), i.lineNumber()));
                            bodies.add(() -> vnBlock(b.body()));
                        }
                    }
                    ifChain(conds, bodies, elseBody, forced);
                }
                case VJavaAst.WhileStatement w -> {
                    setForced(w.sourceFile(), w.lineNumber());
                    whileLoop(() -> vnCondExpr(w.conditionExpr(), w.sourceFile(), w.lineNumber()),
                            () -> vnBlock(w.body()), forced);
                }
                case VJavaAst.MenuStatement m -> {
                    setForced(m.sourceFile(), m.lineNumber());
                    menu(m);
                }
                case VJavaAst.JumpStatement j -> {
                    setForced(j.sourceFile(), j.lineNumber());
                    if (j.isExpression()) {
                        if (flowMode) {
                            emitFlowEffect("jump_expr");
                            return;
                        }
                        throw unsupported("jump auf Ausdruck", forced);
                    }
                    String target = j.targetLabel().trim();
                    if (flowMode && !currentProject.labels().containsKey(target)) {
                        emitFlowEffect("jump_missing:" + target);
                        return;
                    }
                    jumpTo(labelResolver.apply(target), forced);
                }
                case VJavaAst.ReturnStatement r -> {
                    setForced(r.sourceFile(), r.lineNumber());
                    if (!flowMode && r.expression() != null && !r.expression().isBlank()) {
                        throw unsupported("return mit Wert", forced);
                    }
                    terminate(new Term(null, null, null, anchor(forced)));
                }
                default -> {
                    if (flowMode) {
                        vnFlowStmt(s);
                        return;
                    }
                    setForced(null, 1);
                    throw new UnsupportedConstructException("Anweisung " + s.getClass().getSimpleName()
                            + " ist nicht in KIR senkbar", null);
                }
            }
        }

        private void vnFlowStmt(VJavaAst.Statement s) {
            switch (s) {
                case VJavaAst.CallStatement c -> {
                    setForced(c.sourceFile(), c.lineNumber());
                    flowOptionalJump(c.targetLabel());
                }
                case VJavaAst.OnCollideStatement oc -> {
                    setForced(oc.sourceFile(), oc.lineNumber());
                    flowOptionalJump(oc.targetLabel());
                }
                case VJavaAst.OnOverlapStatement oo -> {
                    setForced(oo.sourceFile(), oo.lineNumber());
                    flowOptionalJump(oo.targetLabel());
                }
                case VJavaAst.OnInteractStatement oi -> {
                    setForced(oi.sourceFile(), oi.lineNumber());
                    flowOptionalJump(oi.targetLabel());
                }
                case VJavaAst.OnTweenEndStatement ot -> {
                    setForced(ot.sourceFile(), ot.lineNumber());
                    flowOptionalJump(ot.targetLabel());
                }
                case VJavaAst.OnEventStatement oe -> {
                    setForced(oe.sourceFile(), oe.lineNumber());
                    flowOptionalJump(oe.targetLabel());
                }
                case VJavaAst.AfterTimerStatement at -> {
                    setForced(at.sourceFile(), at.lineNumber());
                    flowOptionalJump(at.targetLabel());
                }
                case VJavaAst.TriggerZoneStatement tz -> {
                    setForced(tz.sourceFile(), tz.lineNumber());
                    flowOptionalJump(tz.targetLabel());
                }
                case VJavaAst.SpawnCutsceneStatement sc -> {
                    setForced(sc.sourceFile(), sc.lineNumber());
                    flowOptionalJump(sc.targetLabel());
                }
                case VJavaAst.MatchStatement ms -> {
                    setForced(ms.sourceFile(), ms.lineNumber());
                    List<Supplier<Val>> conds = new ArrayList<>();
                    List<Runnable> bodies = new ArrayList<>();
                    for (VJavaAst.MatchCase mc : ms.cases()) {
                        conds.add(() -> flowCond(mc.patternExpr(), mc.sourceFile(), mc.lineNumber()));
                        bodies.add(() -> vnBlock(mc.body()));
                    }
                    Runnable def = ms.defaultBody() == null ? null : () -> vnBlock(ms.defaultBody());
                    if (!conds.isEmpty()) {
                        ifChain(conds, bodies, def, forced);
                    } else if (def != null) {
                        def.run();
                    }
                }
                case VJavaAst.RandomStatement rs -> {
                    setForced(rs.sourceFile(), rs.lineNumber());
                    List<Supplier<Val>> conds = new ArrayList<>();
                    List<Runnable> bodies = new ArrayList<>();
                    for (VJavaAst.RandomBranch rb : rs.branches()) {
                        conds.add(() -> flowCond("random", rb.sourceFile(), rb.lineNumber()));
                        bodies.add(() -> vnBlock(rb.body()));
                    }
                    if (!conds.isEmpty()) {
                        ifChain(conds, bodies, null, forced);
                    }
                }
                case VJavaAst.RepeatStatement rep -> {
                    setForced(rep.sourceFile(), rep.lineNumber());
                    whileLoop(() -> flowCond(rep.countExpr(), rep.sourceFile(), rep.lineNumber()),
                            () -> vnBlock(rep.body()), forced);
                }
                case VJavaAst.ParallelStatement par -> {
                    setForced(par.sourceFile(), par.lineNumber());
                    vnBlock(par.statements());
                }
                default -> {
                    setForced(s.sourceFile(), s.lineNumber());
                    emitFlowEffect(s.getClass().getSimpleName());
                }
            }
        }

        private void flowOptionalJump(String targetLabel) {
            if (targetLabel == null || targetLabel.isBlank()) {
                return;
            }
            String target = targetLabel.trim();
            if (!currentProject.labels().containsKey(target)) {
                emitFlowEffect("missing_target:" + target);
                return;
            }
            Val cond = emit(Opcode.BUILTIN, Type.BOOL, "flow_cond", List.of(new IntConst(intern(target))), forced);
            Blk cont = newBlock();
            branch(cond.op(), labelResolver.apply(target), cont, forced);
            cont.sealed = true;
            cur = cont;
        }

        private Val vnCondExpr(String text, String sourceFile, int line) {
            if (flowMode) {
                return flowCond(text, sourceFile, line);
            }
            return vnExpr(text, sourceFile, line);
        }

        private Val flowCond(String text, String sourceFile, int line) {
            setForced(sourceFile, line);
            return emit(Opcode.BUILTIN, Type.BOOL, "flow_cond",
                    List.of(new IntConst(intern(text == null ? "" : text))), forced);
        }

        private void emitFlowEffect(String tag) {
            emit(Opcode.BUILTIN, Type.VOID, "flow_effect",
                    List.of(new IntConst(intern(tag == null ? "" : tag))), forced);
        }

        private Val vnExpr(String text, String sourceFile, int line) {
            setForced(sourceFile, line);
            String t = WORD_NOT.matcher(WORD_OR.matcher(WORD_AND.matcher(text).replaceAll("&&"))
                    .replaceAll("||")).replaceAll("!");
            VJavaCoreAst.Expr parsed;
            try {
                VJavaCoreAst.ModuleUnit u = VJavaCoreParser.parse("expr.vjava",
                        "module expr\ndef e():\n    return " + t.trim() + "\n");
                VJavaCoreAst.FunctionDecl fd = (VJavaCoreAst.FunctionDecl) u.decls().get(0);
                parsed = ((VJavaCoreAst.ReturnStmt) fd.body().get(0)).value();
            } catch (RuntimeException ex) {
                throw unsupported("Ausdruck '" + text + "'", forced);
            }
            Val v = expr(parsed);
            requireValue(v, forced);
            return v;
        }

        private void setVar(VJavaAst.SetVarStatement set) {
            Val v = vnExpr(set.expression(), set.sourceFile(), set.lineNumber());
            String key = lookup(set.varName());
            if (key == null) {
                key = declare(set.varName(), v.type());
            } else if (set.isDefaultOnly()) {
                throw unsupported("default für bereits gesetzte Variable '" + set.varName() + "'", forced);
            }
            requireType(v, keyTypes.get(key), forced);
            write(key, cur, v.op());
        }

        private void say(VJavaAst.SayStatement say) {
            List<Operand> ops = new ArrayList<>();
            ops.add(new IntConst(say.speakerId() == null ? -1 : intern(say.speakerId())));
            ops.add(new IntConst(intern(say.text())));
            if (!flowMode) {
                Matcher m = PLACEHOLDER.matcher(say.text());
                while (m.find()) {
                    String key = lookup(m.group(1));
                    if (key == null) {
                        throw unsupported("Interpolation unbekannter Variable '" + m.group(1) + "'", forced);
                    }
                    ops.add(read(key, cur));
                }
            }
            emit(Opcode.BUILTIN, Type.VOID, "say", ops, forced);
        }

        private void menu(VJavaAst.MenuStatement m) {
            if (!flowMode && (m.timeoutSeconds() != null || m.timeoutJumpLabel() != null)) {
                throw unsupported("menu mit Timeout", forced);
            }
            if (flowMode && m.timeoutJumpLabel() != null && !m.timeoutJumpLabel().isBlank()) {
                setForced(m.sourceFile(), m.lineNumber());
                flowOptionalJump(m.timeoutJumpLabel());
            }
            int n = m.choices().size();
            if (n == 0) {
                if (flowMode) {
                    return;
                }
                throw unsupported("leeres menu", forced);
            }
            List<Operand> ops = new ArrayList<>();
            ops.add(new IntConst(m.caption() == null ? -1 : intern(m.caption())));
            for (VJavaAst.MenuChoice c : m.choices()) {
                ops.add(new IntConst(intern(c.text())));
                if (c.conditionExpr() == null || c.conditionExpr().isBlank()) {
                    ops.add(new BoolConst(true));
                } else {
                    Val cond = vnCondExpr(c.conditionExpr(), c.sourceFile(), c.lineNumber());
                    requireType(cond, Type.BOOL, forced);
                    ops.add(cond.op());
                }
                ops.add(new BoolConst(!c.disabledWhenFalse()));
            }
            setForced(m.sourceFile(), m.lineNumber());
            Val sel = emit(Opcode.BUILTIN, Type.INT, "menu", ops, forced);
            Blk join = newBlock();
            Blk[] bodies = new Blk[n];
            for (int i = 0; i < n; i++) {
                bodies[i] = newBlock();
            }
            for (int i = 0; i < n - 1; i++) {
                Val eq = emit(Opcode.CMP_EQ, Type.BOOL, null, List.of(sel.op(), new IntConst(i)), forced);
                Blk next = newBlock();
                branch(eq.op(), bodies[i], next, forced);
                bodies[i].sealed = true;
                next.sealed = true;
                cur = next;
            }
            jumpTo(bodies[n - 1], forced);
            bodies[n - 1].sealed = true;
            for (int i = 0; i < n; i++) {
                VJavaAst.MenuChoice c = m.choices().get(i);
                cur = bodies[i];
                vnBlock(c.body());
                if (cur != null) {
                    setForced(c.sourceFile(), c.lineNumber());
                    String target = c.inlineJumpTarget();
                    jumpTo(target != null && !target.isBlank() ? labelResolver.apply(target.trim()) : join, forced);
                }
            }
            join.sealed = true;
            cur = join.preds.isEmpty() ? null : join;
        }

        // ---------------------------------------------------------------------------------------------------------
        // Abschluss: tote Blöcke, triviale Phis, Reverse-Postorder, Neunummerierung
        // ---------------------------------------------------------------------------------------------------------

        private KagayakiIr.Function finish(String name, List<KagayakiIr.Param> params, Type ret, Anchor declAnchor) {
            Blk entry = blocks.get(0);
            for (Blk b : blocks) {
                if (b != entry && b.preds.isEmpty() && b.term != null) {
                    throw new IllegalStateException("Unerreichbarer Block mit Terminator: b" + b.id);
                }
            }
            blocks.removeIf(b -> b != entry && b.preds.isEmpty());
            for (Blk b : blocks) {
                if (b.term == null) {
                    throw new IllegalStateException("Block b" + b.id + " ohne Terminator");
                }
            }
            Map<Integer, Operand> repl = eliminateTrivialPhis();
            List<Blk> rpo = reversePostOrder(entry);
            Map<Blk, Integer> blockIds = new HashMap<>();
            for (int i = 0; i < rpo.size(); i++) {
                blockIds.put(rpo.get(i), i);
            }
            Map<Integer, Integer> valueIds = new HashMap<>();
            int next = 0;
            for (KagayakiIr.Param p : params) {
                valueIds.put(p.id(), next++);
            }
            for (Blk b : rpo) {
                for (Ins in : b.phis) {
                    valueIds.put(in.result, next++);
                }
                for (Ins in : b.body) {
                    valueIds.put(in.result, next++);
                }
            }
            List<KagayakiIr.Param> newParams = new ArrayList<>();
            for (KagayakiIr.Param p : params) {
                newParams.add(new KagayakiIr.Param(valueIds.get(p.id()), p.type()));
            }
            List<KagayakiIr.Block> out = new ArrayList<>();
            for (Blk b : rpo) {
                // Phis übernehmen die Position des ersten Codes ihres Blocks (#5343).
                Anchor phiAnchor = b.body.isEmpty() ? b.term.anchor : b.body.get(0).anchor;
                List<Integer> preds = new ArrayList<>();
                for (Blk p : b.preds) {
                    preds.add(blockIds.get(p));
                }
                List<Instruction> instrs = new ArrayList<>();
                for (Ins in : b.phis) {
                    List<PhiInput> incoming = new ArrayList<>();
                    for (int i = 0; i < b.preds.size(); i++) {
                        incoming.add(new PhiInput(blockIds.get(b.preds.get(i)),
                                remap(in.phiOps.get(i), repl, valueIds)));
                    }
                    instrs.add(new Instruction(valueIds.get(in.result), in.type, Opcode.PHI, null, List.of(),
                            incoming, phiAnchor));
                }
                for (Ins in : b.body) {
                    List<Operand> ops = new ArrayList<>();
                    for (Operand o : in.operands) {
                        ops.add(remap(o, repl, valueIds));
                    }
                    instrs.add(new Instruction(valueIds.get(in.result), in.type, in.op, in.callee, ops, List.of(),
                            in.anchor));
                }
                Term t = b.term;
                KagayakiIr.Terminator term;
                if (t.isBranch()) {
                    term = new KagayakiIr.Branch(remap(t.value, repl, valueIds), blockIds.get(t.onTrue),
                            blockIds.get(t.onFalse), t.anchor);
                } else if (t.isJump()) {
                    term = new KagayakiIr.Jump(blockIds.get(t.onTrue), t.anchor);
                } else {
                    term = new KagayakiIr.Return(t.value == null ? null : remap(t.value, repl, valueIds), t.anchor);
                }
                out.add(new KagayakiIr.Block(blockIds.get(b), preds, instrs, term));
            }
            return new KagayakiIr.Function(name, newParams, ret, declAnchor, out);
        }

        private Map<Integer, Operand> eliminateTrivialPhis() {
            Map<Integer, Operand> repl = new HashMap<>();
            boolean changed;
            do {
                changed = false;
                for (Blk b : blocks) {
                    for (int i = 0; i < b.phis.size(); i++) {
                        Ins phi = b.phis.get(i);
                        Set<Operand> distinct = new HashSet<>();
                        for (Operand o : phi.phiOps) {
                            Operand r = resolve(o, repl);
                            if (!(r instanceof ValueRef v && v.id() == phi.result)) {
                                distinct.add(r);
                            }
                        }
                        if (distinct.size() == 1) {
                            repl.put(phi.result, distinct.iterator().next());
                            b.phis.remove(i--);
                            changed = true;
                        } else if (distinct.isEmpty()) {
                            throw new UnsupportedConstructException("Variable ohne Definition in einer Schleife",
                                    forced);
                        }
                    }
                }
            } while (changed);
            return repl;
        }

        private static Operand resolve(Operand o, Map<Integer, Operand> repl) {
            Operand cur = o;
            int guard = 0;
            while (cur instanceof ValueRef v && repl.containsKey(v.id())) {
                cur = repl.get(v.id());
                if (++guard > 100_000) {
                    throw new IllegalStateException("Zyklus in Phi-Ersetzung");
                }
            }
            return cur;
        }

        private static Operand remap(Operand o, Map<Integer, Operand> repl, Map<Integer, Integer> ids) {
            Operand r = resolve(o, repl);
            return r instanceof ValueRef v ? new ValueRef(ids.get(v.id())) : r;
        }

        private static List<Blk> reversePostOrder(Blk entry) {
            List<Blk> post = new ArrayList<>();
            Set<Blk> seen = new HashSet<>();
            Deque<Blk> stack = new ArrayDeque<>();
            Deque<Integer> childIdx = new ArrayDeque<>();
            stack.push(entry);
            childIdx.push(0);
            seen.add(entry);
            while (!stack.isEmpty()) {
                Blk b = stack.peek();
                int i = childIdx.pop();
                List<Blk> succ = new ArrayList<>();
                if (b.term.isBranch()) {
                    succ.add(b.term.onTrue);
                    succ.add(b.term.onFalse);
                } else if (b.term.isJump()) {
                    succ.add(b.term.onTrue);
                }
                if (i < succ.size()) {
                    childIdx.push(i + 1);
                    Blk s = succ.get(i);
                    if (seen.add(s)) {
                        stack.push(s);
                        childIdx.push(0);
                    }
                } else {
                    stack.pop();
                    post.add(b);
                }
            }
            Collections.reverse(post);
            return post;
        }
    }
}
