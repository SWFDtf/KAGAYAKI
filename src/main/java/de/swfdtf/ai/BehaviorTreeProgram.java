package de.swfdtf.ai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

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

    private final int[] code;
    private final int slotCount;

    private BehaviorTreeProgram(int[] code, int slotCount) {
        this.code = code;
        this.slotCount = slotCount;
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

    int[] rawCode() {
        return code;
    }

    /**
     * Stapelbasierter Builder; {@code end()} schließt den zuletzt geöffneten Verbundknoten.
     */
    public static final class Builder {

        private final List<int[]> nodes = new ArrayList<>();
        private final Deque<Integer> open = new ArrayDeque<>();
        private final List<List<Integer>> children = new ArrayList<>();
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
            if ((op == OP_INVERTER || op == OP_SUCCEEDER) && count != 1) {
                throw new IllegalStateException("decorator needs exactly one child");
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
            return new BehaviorTreeProgram(code, slots[0]);
        }

        private int emit(int id, int[] code, int pc, int[] slots) {
            int[] node = nodes.get(id);
            code[pc] = node[0];
            code[pc + 1] = node[0] == OP_SEQUENCE || node[0] == OP_SELECTOR || node[0] == OP_PARALLEL
                    ? (node[0] == OP_PARALLEL ? node[1] : children.get(id).size()) : node[1];
            code[pc + 3] = node[0] == OP_SEQUENCE || node[0] == OP_SELECTOR ? slots[0]++ : -1;
            int next = pc + HEADER;
            for (int child : children.get(id)) {
                next = emit(child, code, next, slots);
            }
            code[pc + 2] = next - pc;
            return next;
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
