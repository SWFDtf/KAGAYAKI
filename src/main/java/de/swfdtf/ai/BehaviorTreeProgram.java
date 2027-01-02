package de.swfdtf.ai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Zu einem flachen {@code int}-Bytecode kompilierter Behavior-Tree ({@code #4422}). Jeder Knoten belegt vier Wörter
 * {@code [opcode, argument, size, slot]}; Kinder folgen unmittelbar ihrem Elternknoten, {@code size} ist die Länge des
 * gesamten Teilbaums. Sprünge zeigen daher nur vorwärts — der Baum ist per Konstruktion zyklenfrei.
 */
public final class BehaviorTreeProgram {

    /** Wörter pro Knotenkopf. */
    public static final int HEADER = 4;
    /** Sequenz: erstes nicht erfolgreiches Kind bestimmt das Ergebnis (mit Fortsetzungsspeicher). */
    public static final int OP_SEQUENCE = 1;
    /** Selektor: erstes nicht fehlschlagendes Kind bestimmt das Ergebnis (mit Fortsetzungsspeicher). */
    public static final int OP_SELECTOR = 2;
    /** Parallel: Argument = Mindestanzahl erfolgreicher Kinder. */
    public static final int OP_PARALLEL = 3;
    /** Inverter (genau ein Kind). */
    public static final int OP_INVERTER = 4;
    /** Succeeder (genau ein Kind, {@code FAILURE} wird zu {@code SUCCESS}). */
    public static final int OP_SUCCEEDER = 5;
    /** Bedingungsblatt (Argument = Blatt-Kennung). */
    public static final int OP_CONDITION = 6;
    /** Aktionsblatt (Argument = Blatt-Kennung). */
    public static final int OP_ACTION = 7;
    /** Reaktive Sequenz: prüft in jedem Tick ab dem ersten Kind ({@code #4429}). */
    public static final int OP_REACTIVE_SEQUENCE = 8;
    /** Reaktiver Selektor: prüft in jedem Tick ab dem ersten Kind ({@code #4429}). */
    public static final int OP_REACTIVE_SELECTOR = 9;
    /** Repeater: Argument = Anzahl erfolgreicher Durchläufe, {@code 0} = endlos ({@code #4430}). */
    public static final int OP_REPEATER = 10;
    /** Cooldown: Argument = Sperrzeit in Millisekunden ({@code #4430}). */
    public static final int OP_COOLDOWN = 11;
    /** Timeout: Argument = Höchstlaufzeit in Millisekunden ({@code #4430}). */
    public static final int OP_TIMEOUT = 12;
    /** Blackboard-Bedingung: Argument = {@code Tabellenindex * 4 + BtAbortPolicy.ordinal()} ({@code #4430}). */
    public static final int OP_BLACKBOARD_CONDITION = 13;
    /** Dynamischer Teilbaum-Platz: Argument = Index in {@link #slotNames()} ({@code #4453}). */
    public static final int OP_DYNAMIC_SLOT = 14;

    private final int[] code;
    private final int slotCount;

    private final BtBlackboardCondition<?>[] conditions;

    private final List<String> slotNames;

    private BehaviorTreeProgram(int[] code, int slotCount, BtBlackboardCondition<?>[] conditions,
                                List<String> slotNames) {
        this.slotNames = List.copyOf(slotNames);
        this.code = code;
        this.slotCount = slotCount;
        this.conditions = conditions;
    }

    /**
     * Startet einen Builder.
     *
     * @return Builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Kopie des Bytecodes.
     *
     * @return Bytecode
     */
    public int[] code() {
        return code.clone();
    }

    /**
     * Anzahl der Fortsetzungsslots (Sequenzen und Selektoren).
     *
     * @return Slotanzahl
     */
    public int slotCount() {
        return slotCount;
    }

    /**
     * Anzahl der Knoten.
     *
     * @return Knotenanzahl
     */
    public int nodeCount() {
        return code.length / HEADER;
    }

    /**
     * Namen der dynamischen Plätze.
     *
     * @return Namen in Code-Reihenfolge der Indizes
     */
    public List<String> slotNames() {
        return slotNames;
    }

    int[] rawCode() {
        return code;
    }

    BtBlackboardCondition<?>[] rawConditions() {
        return conditions;
    }

    /**
     * Stapelbasierter Builder; {@code end()} schließt den zuletzt geöffneten Verbundknoten.
     */
    public static final class Builder {

        private final List<int[]> nodes = new ArrayList<>();
        private final Deque<Integer> open = new ArrayDeque<>();
        private final List<List<Integer>> children = new ArrayList<>();
        private final List<BtBlackboardCondition<?>> conditions = new ArrayList<>();
        private final List<String> slotNames = new ArrayList<>();
        private int root = -1;

        private Builder() {
        }

        /**
         * Öffnet eine Sequenz.
         *
         * @return dieser Builder
         */
        public Builder sequence() {
            return openNode(OP_SEQUENCE, 0);
        }

        /**
         * Öffnet einen Selektor.
         *
         * @return dieser Builder
         */
        public Builder selector() {
            return openNode(OP_SELECTOR, 0);
        }

        /**
         * Öffnet einen Parallel-Knoten.
         *
         * @param successThreshold benötigte erfolgreiche Kinder
         * @return dieser Builder
         */
        public Builder parallel(int successThreshold) {
            return openNode(OP_PARALLEL, successThreshold);
        }

        /**
         * Öffnet einen Inverter.
         *
         * @return dieser Builder
         */
        public Builder inverter() {
            return openNode(OP_INVERTER, 0);
        }

        /**
         * Öffnet einen Succeeder.
         *
         * @return dieser Builder
         */
        public Builder succeeder() {
            return openNode(OP_SUCCEEDER, 0);
        }

        /**
         * Öffnet eine reaktive Sequenz.
         *
         * @return dieser Builder
         */
        public Builder reactiveSequence() {
            return openNode(OP_REACTIVE_SEQUENCE, 0);
        }

        /**
         * Öffnet einen reaktiven Selektor.
         *
         * @return dieser Builder
         */
        public Builder reactiveSelector() {
            return openNode(OP_REACTIVE_SELECTOR, 0);
        }

        /**
         * Öffnet einen Parallel-Knoten mit Policy.
         *
         * @param policy Abschlussregel
         * @return dieser Builder
         */
        public Builder parallel(BtParallelPolicy policy) {
            return openNode(OP_PARALLEL, policy == BtParallelPolicy.REQUIRE_ONE ? 1 : -1);
        }

        /**
         * Öffnet einen ForceSuccess-Dekorator (entspricht {@link #succeeder()}).
         *
         * @return dieser Builder
         */
        public Builder forceSuccess() {
            return succeeder();
        }

        /**
         * Öffnet einen Repeater.
         *
         * @param times erfolgreiche Durchläufe bis {@code SUCCESS}, {@code 0} = endlos
         * @return dieser Builder
         */
        public Builder repeater(int times) {
            if (times < 0) {
                throw new IllegalArgumentException("times must be >= 0");
            }
            return openNode(OP_REPEATER, times);
        }

        /**
         * Öffnet einen Cooldown-Dekorator.
         *
         * @param millis Sperrzeit nach Abschluss oder Abbruch des Kindes
         * @return dieser Builder
         */
        public Builder cooldown(int millis) {
            if (millis <= 0) {
                throw new IllegalArgumentException("millis must be positive");
            }
            return openNode(OP_COOLDOWN, millis);
        }

        /**
         * Öffnet einen Timeout-Dekorator.
         *
         * @param millis Höchstlaufzeit
         * @return dieser Builder
         */
        public Builder timeout(int millis) {
            if (millis <= 0) {
                throw new IllegalArgumentException("millis must be positive");
            }
            return openNode(OP_TIMEOUT, millis);
        }

        /**
         * Öffnet einen Blackboard-Bedingungs-Dekorator.
         *
         * @param condition Bedingung
         * @param policy    Abbruch-Policy
         * @return dieser Builder
         */
        public Builder blackboardCondition(BtBlackboardCondition<?> condition, BtAbortPolicy policy) {
            conditions.add(Objects.requireNonNull(condition, "condition"));
            return openNode(OP_BLACKBOARD_CONDITION, (conditions.size() - 1) * 4 + policy.ordinal());
        }

        /**
         * Fügt einen zur Laufzeit belegbaren Teilbaum-Platz ein ({@code #4453}).
         *
         * @param name eindeutiger Name
         * @return dieser Builder
         */
        public Builder dynamicSlot(String name) {
            if (slotNames.contains(Objects.requireNonNull(name, "name"))) {
                throw new IllegalArgumentException("duplicate dynamic slot " + name);
            }
            slotNames.add(name);
            addNode(OP_DYNAMIC_SLOT, slotNames.size() - 1);
            return this;
        }

        /**
         * Fügt eine Bedingung hinzu.
         *
         * @param leafId Blatt-Kennung
         * @return dieser Builder
         */
        public Builder condition(int leafId) {
            addNode(OP_CONDITION, leafId);
            return this;
        }

        /**
         * Fügt eine Aktion hinzu.
         *
         * @param leafId Blatt-Kennung
         * @return dieser Builder
         */
        public Builder action(int leafId) {
            addNode(OP_ACTION, leafId);
            return this;
        }

        /**
         * Schließt den zuletzt geöffneten Verbundknoten.
         *
         * @return dieser Builder
         */
        public Builder end() {
            if (open.isEmpty()) {
                throw new IllegalStateException("no open composite");
            }
            int id = open.pop();
            int op = nodes.get(id)[0];
            int count = children.get(id).size();
            if (count == 0) {
                throw new IllegalStateException("composite without children");
            }
            if (isDecorator(op) && count != 1) {
                throw new IllegalStateException("decorator needs exactly one child");
            }
            if (op == OP_PARALLEL && nodes.get(id)[1] == -1) {
                nodes.get(id)[1] = count;
            }
            if (op == OP_PARALLEL && (nodes.get(id)[1] < 1 || nodes.get(id)[1] > count)) {
                throw new IllegalStateException("parallel threshold out of range");
            }
            return this;
        }

        /**
         * Kompiliert den Baum.
         *
         * @return Programm
         */
        public BehaviorTreeProgram build() {
            if (root < 0 || !open.isEmpty()) {
                throw new IllegalStateException("tree incomplete");
            }
            int[] code = new int[nodes.size() * HEADER];
            int[] slots = {0};
            emit(root, code, 0, slots);
            return new BehaviorTreeProgram(code, slots[0], conditions.toArray(new BtBlackboardCondition<?>[0]),
                    slotNames);
        }

        private int emit(int id, int[] code, int pc, int[] slots) {
            int[] node = nodes.get(id);
            code[pc] = node[0];
            boolean counted = node[0] == OP_SEQUENCE || node[0] == OP_SELECTOR
                    || node[0] == OP_REACTIVE_SEQUENCE || node[0] == OP_REACTIVE_SELECTOR;
            code[pc + 1] = counted ? children.get(id).size() : node[1];
            code[pc + 3] = node[0] == OP_SEQUENCE || node[0] == OP_SELECTOR ? slots[0]++ : -1;
            int next = pc + HEADER;
            for (int child : children.get(id)) {
                next = emit(child, code, next, slots);
            }
            code[pc + 2] = next - pc;
            return next;
        }

        private static boolean isDecorator(int op) {
            return op == OP_INVERTER || op == OP_SUCCEEDER || op >= OP_REPEATER;
        }

        private Builder openNode(int op, int arg) {
            int id = addNode(op, arg);
            open.push(id);
            return this;
        }

        private int addNode(int op, int arg) {
            int id = nodes.size();
            nodes.add(new int[] {op, arg});
            children.add(new ArrayList<>());
            if (open.isEmpty()) {
                if (root >= 0) {
                    throw new IllegalStateException("tree already has a root");
                }
                root = id;
            } else {
                children.get(open.peek()).add(id);
            }
            return id;
        }
    }

    @Override
    public String toString() {
        return "BehaviorTreeProgram" + Arrays.toString(code);
    }
}
