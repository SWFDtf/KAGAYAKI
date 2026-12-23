package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Interactive AST-statement script debugger supporting breakpoints, {@code Step Into},
 * {@code Step Over}, {@code Continue}, and call-stack inspection on {@link ScriptRuntime}.
 */
public final class ScriptDebugger {

    /**
     * Debugger execution state.
     */
    public enum DebugMode {
        /** Free execution until breakpoint hit or prompt pause. */
        RUNNING,
        /** Suspended at an instruction or breakpoint. */
        PAUSED
    }

    /**
     * Immutable AST breakpoint target.
     *
     * @param label          target script label name
     * @param statementIndex zero-based statement index inside {@code label}
     */
    public record Breakpoint(String label, int statementIndex) {
        /**
         * Validates breakpoint label and non-negative statement index.
         */
        public Breakpoint {
            if (label == null || label.isBlank()) {
                throw new IllegalArgumentException("Breakpoint label must not be null or blank");
            }
            if (statementIndex < 0) {
                throw new IllegalArgumentException("Breakpoint statementIndex must be >= 0, got " + statementIndex);
            }
            label = label.trim();
        }
    }

    /**
     * Trefferzähler-Filter eines bedingten Breakpoints ({@code #1240}).
     *
     * @param operator {@code ==}, {@code >=} oder {@code %}
     * @param operand  Vergleichswert bzw. Modulus
     */
    public record HitCondition(String operator, int operand) {
        private static final Pattern SYNTAX =
                Pattern.compile("\\s*(?:(==|>=)\\s*(\\d{1,9})|%\\s*(\\d{1,9})(?:\\s*==\\s*0)?)\\s*");

        /** Prüft Operator und Operand. */
        public HitCondition {
            if (!List.of("==", ">=", "%").contains(operator) || operand < 1) {
                throw new IllegalArgumentException("Ungültige Trefferbedingung " + operator + " " + operand);
            }
        }

        /**
         * Liest {@code "== 3"}, {@code ">= 3"} oder {@code "% 3 == 0"}.
         *
         * @param text Filtertext
         * @return Filter
         */
        public static HitCondition parse(String text) {
            Matcher m = SYNTAX.matcher(text);
            if (!m.matches()) {
                throw new IllegalArgumentException("Ungültige Trefferbedingung: " + text);
            }
            return m.group(1) != null ? new HitCondition(m.group(1), Integer.parseInt(m.group(2)))
                    : new HitCondition("%", Integer.parseInt(m.group(3)));
        }

        boolean matches(int hits) {
            return switch (operator) {
                case "==" -> hits == operand;
                case ">=" -> hits >= operand;
                default -> hits % operand == 0;
            };
        }
    }

    private record Condition(String predicate, HitCondition hitCondition) {
    }

    private static final int HISTORY_CAPACITY = 4096;

    private final Map<Breakpoint, Condition> conditions = new HashMap<>();
    private final Map<Breakpoint, Integer> hitCounts = new HashMap<>();
    private final List<Consumer<ScriptRuntime>> pauseListeners = new CopyOnWriteArrayList<>();
    private final List<Runnable> stopListeners = new CopyOnWriteArrayList<>();
    private ScriptRuntime attached;
    private DebugHistory history;
    private VJavaAst.Statement resumeStatement;
    private int stepDepth = -1;
    private boolean suspended;
    private String lastDiagnostic;
    private final Set<Breakpoint> breakpoints = new LinkedHashSet<>();
    private DebugMode mode = DebugMode.RUNNING;
    private Breakpoint lastHitBreakpoint;

    /**
     * Creates a {@code ScriptDebugger} in {@link DebugMode#RUNNING}.
     */
    public ScriptDebugger() {
    }

    /**
     * Registers a breakpoint at {@code (label, statementIndex)}.
     *
     * @param label          target script label
     * @param statementIndex zero-based statement index ({@code >= 0})
     * @return registered {@link Breakpoint}
     */
    public synchronized Breakpoint addBreakpoint(String label, int statementIndex) {
        Breakpoint bp = new Breakpoint(label, statementIndex);
        breakpoints.add(bp);
        return bp;
    }

    /**
     * Removes a previously registered breakpoint if present.
     *
     * @param label          target script label
     * @param statementIndex statement index
     * @return {@code true} if removed
     */
    public synchronized boolean removeBreakpoint(String label, int statementIndex) {
        if (label == null || label.isBlank() || statementIndex < 0) {
            return false;
        }
        conditions.remove(new Breakpoint(label, statementIndex));
        hitCounts.remove(new Breakpoint(label, statementIndex));
        return breakpoints.remove(new Breakpoint(label, statementIndex));
    }

    /**
     * Removes all registered breakpoints.
     */
    public synchronized void clearBreakpoints() {
        breakpoints.clear();
        conditions.clear();
        hitCounts.clear();
        lastHitBreakpoint = null;
    }

    /**
     * Setzt einen bedingten Breakpoint ({@code #1240}). Nur Durchläufe mit zutreffendem Prädikat zählen als Treffer.
     * Wirkt, sobald der Debugger mit {@link #attach(ScriptRuntime)} verbunden ist.
     *
     * @param label          Label
     * @param statementIndex Anweisungsindex im Label
     * @param predicate      boolescher vJava-Ausdruck oder {@code null}
     * @param hitCondition   Trefferfilter oder {@code null}
     * @return Breakpoint
     */
    public synchronized Breakpoint addBreakpoint(String label, int statementIndex, String predicate,
                                                 HitCondition hitCondition) {
        Breakpoint bp = addBreakpoint(label, statementIndex);
        conditions.put(bp, new Condition(predicate, hitCondition));
        hitCounts.remove(bp);
        return bp;
    }

    /**
     * Liefert die Bedingung eines Breakpoints.
     *
     * @param breakpoint Breakpoint
     * @return vJava-Ausdruck oder leer
     */
    public synchronized Optional<String> getPredicate(Breakpoint breakpoint) {
        return Optional.ofNullable(conditions.get(breakpoint)).map(Condition::predicate);
    }

    /**
     * Liefert den Trefferfilter eines Breakpoints.
     *
     * @param breakpoint Breakpoint
     * @return Filter oder leer
     */
    public synchronized Optional<HitCondition> getHitCondition(Breakpoint breakpoint) {
        return Optional.ofNullable(conditions.get(breakpoint)).map(Condition::hitCondition);
    }

    /**
     * Liefert die gezählten Treffer eines Breakpoints.
     *
     * @param breakpoint Breakpoint
     * @return Anzahl zutreffender Durchläufe
     */
    public synchronized int getHitCount(Breakpoint breakpoint) {
        return hitCounts.getOrDefault(breakpoint, 0);
    }

    /**
     * Liefert die letzte Fehlermeldung eines Breakpoint-Prädikats.
     *
     * @return Diagnose, falls ein Prädikat nicht auswertbar war
     */
    public synchronized Optional<String> getLastDiagnostic() {
        return Optional.ofNullable(lastDiagnostic);
    }

    /**
     * Registriert einen Beobachter für jedes Pause- und Step-Ereignis (z. B. Watch-Auswertung, {@code #1241}).
     *
     * @param listener Beobachter
     */
    public void addPauseListener(Consumer<ScriptRuntime> listener) {
        pauseListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Registriert einen Beobachter, der aufgerufen wird, sobald die Ausführung an einem Breakpoint oder nach einem
     * Schritt anhält ({@code #5279}). Anders als {@link #addPauseListener(Consumer)} feuert er auch dann, wenn die
     * Laufzeit von der Engine selbst vorangetrieben wird (Aufruf auf dem Laufzeit-Thread, direkt beim Anhalten).
     *
     * @param listener Beobachter
     */
    public void addStopListener(Runnable listener) {
        stopListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Verbindet den Debugger mit einem Laufzeitsystem: Breakpoints halten dann vor der Anweisung an (auch mitten in
     * Schleifen) und jeder Anweisungsschritt wird für {@link #stepBack()} aufgezeichnet.
     *
     * @param runtime Laufzeit
     */
    public synchronized void attach(ScriptRuntime runtime) {
        attached = Objects.requireNonNull(runtime, "runtime");
        history = new DebugHistory(runtime, HISTORY_CAPACITY);
        resumeStatement = null;
        suspended = false;
        stepDepth = -1;
        runtime.setStatementGate(this::pauseBefore);
    }

    private boolean pauseBefore(VJavaAst.Statement stmt) {
        if (stmt == resumeStatement) {
            resumeStatement = null;
            return false;
        }
        Breakpoint hit = null;
        for (Breakpoint bp : breakpoints) {
            if (isAt(bp, stmt) && predicateHolds(bp)) {
                Condition c = conditions.get(bp);
                int hits = hitCounts.merge(bp, 1, Integer::sum);
                if (c == null || c.hitCondition() == null || c.hitCondition().matches(hits)) {
                    hit = bp;
                }
            }
        }
        history.capture(Map.copyOf(hitCounts));
        if (hit == null && !(stepDepth >= 0 && attached.getCallStackDepth() <= stepDepth)) {
            return false;
        }
        lastHitBreakpoint = hit != null ? hit : lastHitBreakpoint;
        mode = DebugMode.PAUSED;
        suspended = true;
        resumeStatement = stmt;
        stepDepth = -1;
        stopListeners.forEach(Runnable::run);
        return true;
    }

    private boolean isAt(Breakpoint bp, VJavaAst.Statement stmt) {
        VJavaAst.LabelNode label = attached.getProjectAst().labels().get(bp.label());
        return label != null && bp.statementIndex() < label.statements().size()
                && label.statements().get(bp.statementIndex()) == stmt;
    }

    private boolean predicateHolds(Breakpoint bp) {
        Condition c = conditions.get(bp);
        if (c == null || c.predicate() == null) {
            return true;
        }
        try {
            return ConditionEvaluator.evaluateBoolean(c.predicate(), attached.getStateStore(),
                    attached.getPersistentAccess());
        } catch (RuntimeException e) {
            lastDiagnostic = bp.label() + ":" + bp.statementIndex() + ": " + e.getMessage();
            return false;
        }
    }

    private void resume(ScriptRuntime runtime, int depth) {
        stepDepth = depth;
        mode = DebugMode.RUNNING;
        lastHitBreakpoint = null;
        boolean wasSuspended = suspended;
        suspended = false;
        if (runtime.getStatus() == ScriptRuntime.Status.READY && !wasSuspended) {
            runtime.start();
        } else {
            runtime.advance();
        }
        if (depth >= 0 || suspended) {
            stepDepth = -1;
            mode = DebugMode.PAUSED;
            pauseListeners.forEach(l -> l.accept(runtime));
        }
    }

    /**
     * Macht den letzten Anweisungsschritt rückgängig: Variablen, Position und Bühne ({@code #1242}).
     *
     * @return {@code false}, wenn keine Historie vorhanden ist
     */
    public synchronized boolean stepBack() {
        if (!rewind()) {
            return false;
        }
        pauseListeners.forEach(l -> l.accept(attached));
        return true;
    }

    /**
     * Läuft rückwärts bis zum vorherigen aktiven Breakpoint bzw. bis zum Anfang der Historie ({@code #1242}).
     *
     * @return {@code true}, wenn an einem Breakpoint angehalten wurde
     */
    public synchronized boolean reverseContinue() {
        while (rewind()) {
            if (attached.getStatus() != ScriptRuntime.Status.READY) {
                continue;
            }
            VJavaAst.Statement stmt = resumeStatement;
            for (Breakpoint bp : breakpoints) {
                if (stmt != null && isAt(bp, stmt) && predicateHolds(bp)) {
                    lastHitBreakpoint = bp;
                    pauseListeners.forEach(l -> l.accept(attached));
                    return true;
                }
            }
        }
        if (attached != null) {
            pauseListeners.forEach(l -> l.accept(attached));
        }
        return false;
    }

    private boolean rewind() {
        if (history == null) {
            return false;
        }
        history.capture(Map.copyOf(hitCounts));
        if (!history.canStepBack()) {
            return false;
        }
        Object hits = history.stepBack();
        hitCounts.clear();
        ((Map<?, ?>) hits).forEach((k, v) -> hitCounts.put((Breakpoint) k, (Integer) v));
        VJavaAst.LabelNode label = attached.getProjectAst().labels().get(attached.getCurrentLabel());
        List<ScriptRuntime.StackFrame> stack = attached.snapshotExecution().callStack();
        List<VJavaAst.Statement> block = !stack.isEmpty() && !stack.get(stack.size() - 1).isCallBoundary()
                ? stack.get(stack.size() - 1).childStatements() : label != null ? label.statements() : List.of();
        int index = attached.getStatementIndex();
        suspended = attached.getStatus() == ScriptRuntime.Status.READY;
        resumeStatement = suspended && index < block.size() ? block.get(index) : null;
        mode = DebugMode.PAUSED;
        return true;
    }

    /**
     * Checks whether a breakpoint is set at {@code (label, statementIndex)}.
     *
     * @param label          script label
     * @param statementIndex statement index
     * @return {@code true} if active
     */
    public synchronized boolean hasBreakpoint(String label, int statementIndex) {
        if (label == null || label.isBlank() || statementIndex < 0) {
            return false;
        }
        return breakpoints.contains(new Breakpoint(label.trim(), statementIndex));
    }

    /**
     * Returns an unmodifiable snapshot of registered breakpoints.
     *
     * @return set of active breakpoints
     */
    public synchronized Set<Breakpoint> getBreakpoints() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(breakpoints));
    }

    /**
     * Checks whether {@code runtime} is currently positioned right on a registered breakpoint,
     * pausing execution if matched.
     *
     * @param runtime active script runtime (must not be {@code null})
     * @return {@code true} if paused at a breakpoint
     */
    public synchronized boolean checkBreakpointHit(ScriptRuntime runtime) {
        Objects.requireNonNull(runtime, "runtime must not be null");
        String label = runtime.getCurrentLabel();
        int index = runtime.getStatementIndex();
        if (label != null && hasBreakpoint(label, index)) {
            this.mode = DebugMode.PAUSED;
            this.lastHitBreakpoint = new Breakpoint(label, index);
            return true;
        }
        return false;
    }

    /**
     * Performs a single {@code Step Into} advance step and pauses at the resulting state.
     *
     * @param runtime active script runtime
     */
    public synchronized void stepInto(ScriptRuntime runtime) {
        Objects.requireNonNull(runtime, "runtime must not be null");
        if (runtime == attached) {
            resume(runtime, Integer.MAX_VALUE);
            return;
        }
        if (runtime.getStatus() == ScriptRuntime.Status.READY) {
            runtime.start();
        } else {
            runtime.advance();
        }
        this.mode = DebugMode.PAUSED;
        checkBreakpointHit(runtime);
    }

    /**
     * Advances {@code runtime} across nested calls until execution returns to the same or
     * shallower call stack depth or waits on user input/breakpoint.
     *
     * @param runtime active script runtime
     */
    public synchronized void stepOver(ScriptRuntime runtime) {
        Objects.requireNonNull(runtime, "runtime must not be null");
        int baseDepth = runtime.getCallStackDepth();
        if (runtime == attached) {
            resume(runtime, baseDepth);
            return;
        }
        stepInto(runtime);
        int guard = 0;
        while (runtime.getCallStackDepth() > baseDepth
                && runtime.getStatus() != ScriptRuntime.Status.ENDED
                && runtime.getStatus() != ScriptRuntime.Status.WAITING_MENU
                && runtime.getStatus() != ScriptRuntime.Status.WAITING_INPUT
                && guard++ < 512) {
            if (checkBreakpointHit(runtime)) {
                return;
            }
            runtime.advance();
        }
        this.mode = DebugMode.PAUSED;
    }

    /**
     * Resumes execution from {@link DebugMode#PAUSED} until the next breakpoint or end of script.
     *
     * @param runtime active script runtime
     */
    public synchronized void continueExecution(ScriptRuntime runtime) {
        Objects.requireNonNull(runtime, "runtime must not be null");
        if (runtime == attached) {
            resume(runtime, -1);
            return;
        }
        this.mode = DebugMode.RUNNING;
        this.lastHitBreakpoint = null;
        if (runtime.getStatus() == ScriptRuntime.Status.READY) {
            runtime.start();
            checkBreakpointHit(runtime);
        } else if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE
                || runtime.getStatus() == ScriptRuntime.Status.PAUSING) {
            runtime.advance();
            checkBreakpointHit(runtime);
        }
    }

    /**
     * Returns whether execution is currently paused in the debugger.
     *
     * @return {@code true} when {@link DebugMode#PAUSED}
     */
    public synchronized boolean isPaused() {
        return mode == DebugMode.PAUSED;
    }

    /**
     * Liefert die Anweisung, vor der die Ausführung gerade anhält ({@code #5279}).
     *
     * @return Anweisung oder leer, solange nicht angehalten wurde
     */
    public synchronized Optional<VJavaAst.Statement> getPausedStatement() {
        return suspended ? Optional.ofNullable(resumeStatement) : Optional.empty();
    }

    /**
     * Returns the current {@link DebugMode}.
     *
     * @return active debug mode
     */
    public synchronized DebugMode getMode() {
        return mode;
    }

    /**
     * Returns the most recently triggered breakpoint, if any.
     *
     * @return optional last hit breakpoint
     */
    public synchronized Optional<Breakpoint> getLastHitBreakpoint() {
        return Optional.ofNullable(lastHitBreakpoint);
    }

    /**
     * Captures a human-readable call stack summary for {@code runtime}.
     *
     * @param runtime active script runtime
     * @return immutable list of stack frame labels with active frame last
     */
    public List<String> captureCallStackSummary(ScriptRuntime runtime) {
        Objects.requireNonNull(runtime, "runtime must not be null");
        List<String> frames = new ArrayList<>(runtime.getCallStackLabels());
        String current = runtime.getCurrentLabel();
        if (current != null) {
            frames.add(current + ":" + runtime.getStatementIndex());
        }
        return Collections.unmodifiableList(frames);
    }
}
