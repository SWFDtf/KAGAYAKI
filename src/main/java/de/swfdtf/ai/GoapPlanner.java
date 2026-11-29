package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * Kostenoptimaler GOAP-Planer per A* über Bit-Weltzustände ({@code #4425}). {@link Direction#FORWARD} sucht vom
 * Start über anwendbare Aktionen, {@link Direction#BACKWARD} regressiert das Ziel über relevante Aktionen bis zu einer
 * vom Start erfüllten Bedingungsmenge. Die Heuristik {@code ceil(offeneBits / maxEffektBits) · minKosten} ist
 * zulässig und konsistent; Pläne sind damit kostenminimal. Gleichstände werden deterministisch über die
 * Erzeugungsreihenfolge aufgelöst.
 */
public final class GoapPlanner {

    /** Suchrichtung. */
    public enum Direction {
        /** Vorwärtssuche vom Startzustand. */
        FORWARD,
        /** Rückwärtssuche (Regression) vom Ziel. */
        BACKWARD
    }

    private record Key(long[] mask, long[] values) {
        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && Arrays.equals(mask, k.mask) && Arrays.equals(values, k.values);
        }

        @Override
        public int hashCode() {
            return 31 * Arrays.hashCode(mask) + Arrays.hashCode(values);
        }
    }

    private static final class Node {
        final Key key;
        final int g;
        final int f;
        final long seq;
        final Node parent;
        final GoapAction action;

        Node(Key key, int g, int f, long seq, Node parent, GoapAction action) {
            this.key = key;
            this.g = g;
            this.f = f;
            this.seq = seq;
            this.parent = parent;
            this.action = action;
        }
    }

    private final List<GoapAction> actions;
    private final int words;
    private final long[][] preMask;
    private final long[][] preVal;
    private final long[][] effMask;
    private final long[][] effVal;
    private final int minCost;
    private final int maxEffectBits;

    /**
     * Erzeugt einen Planer.
     *
     * @param actions verfügbare Aktionen
     */
    public GoapPlanner(List<GoapAction> actions) {
        this.actions = List.copyOf(actions);
        int w = 1;
        for (GoapAction a : this.actions) {
            w = Math.max(w, Math.max(a.preconditions().words(), a.effects().words()));
        }
        this.words = w;
        int n = this.actions.size();
        preMask = new long[n][];
        preVal = new long[n][];
        effMask = new long[n][];
        effVal = new long[n][];
        int min = Integer.MAX_VALUE;
        int maxEff = 1;
        for (int i = 0; i < n; i++) {
            GoapAction a = this.actions.get(i);
            preMask[i] = a.preconditions().mask(w);
            preVal[i] = a.preconditions().values(w);
            effMask[i] = a.effects().mask(w);
            effVal[i] = a.effects().values(w);
            min = Math.min(min, a.cost());
            int bits = 0;
            for (long m : effMask[i]) {
                bits += Long.bitCount(m);
            }
            maxEff = Math.max(maxEff, bits);
        }
        this.minCost = n == 0 ? 1 : min;
        this.maxEffectBits = maxEff;
    }

    /**
     * Plant vom Start- zum Zielzustand.
     *
     * @param start     Startzustand (unbelegte Bits gelten als {@code false})
     * @param goal      Zielbedingungen
     * @param direction Suchrichtung
     * @return kostenminimaler Plan oder leer, wenn unerreichbar
     */
    public Optional<GoapPlan> plan(GoapState start, GoapState goal, Direction direction) {
        int w = Math.max(words, Math.max(start.words(), goal.words()));
        long[] s = start.values(w);
        long[] gm = goal.mask(w);
        long[] gv = goal.values(w);
        return direction == Direction.FORWARD ? forward(s, gm, gv, w) : backward(s, gm, gv, w);
    }

    private Optional<GoapPlan> forward(long[] start, long[] goalMask, long[] goalVal, int w) {
        long[] full = new long[w];
        Arrays.fill(full, -1L);
        return search(new Key(full, start), w, k -> unsatisfied(k.values(), goalMask, goalVal), true);
    }

    private Optional<GoapPlan> backward(long[] start, long[] goalMask, long[] goalVal, int w) {
        return search(new Key(goalMask.clone(), maskValues(goalVal, goalMask)), w,
                k -> unsatisfied(start, k.mask(), k.values()), false);
    }

    private interface Heuristic {
        int unsatisfiedBits(Key key);
    }

    private Optional<GoapPlan> search(Key root, int w, Heuristic h, boolean forward) {
        PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> {
            if (a.f != b.f) {
                return Integer.compare(a.f, b.f);
            }
            if (a.g != b.g) {
                return Integer.compare(b.g, a.g);
            }
            return Long.compare(a.seq, b.seq);
        });
        Map<Key, Integer> best = new HashMap<>();
        long seq = 0;
        open.add(new Node(root, 0, estimate(h.unsatisfiedBits(root)), seq++, null, null));
        best.put(root, 0);
        int expanded = 0;
        while (!open.isEmpty()) {
            Node node = open.poll();
            if (best.getOrDefault(node.key, Integer.MAX_VALUE) < node.g) {
                continue;
            }
            int open0 = h.unsatisfiedBits(node.key);
            if (open0 == 0) {
                return Optional.of(toPlan(node, forward, expanded));
            }
            expanded++;
            for (int i = 0; i < actions.size(); i++) {
                Key next = forward ? progress(node.key, i, w) : regress(node.key, i, w);
                if (next == null) {
                    continue;
                }
                int g = node.g + actions.get(i).cost();
                Integer known = best.get(next);
                if (known != null && known <= g) {
                    continue;
                }
                best.put(next, g);
                open.add(new Node(next, g, g + estimate(h.unsatisfiedBits(next)), seq++, node, actions.get(i)));
            }
        }
        return Optional.empty();
    }

    private int estimate(int unsatisfiedBits) {
        return (unsatisfiedBits + maxEffectBits - 1) / maxEffectBits * minCost;
    }

    private Key progress(Key key, int a, int w) {
        long[] v = key.values();
        long[] pm = preMask[a];
        long[] pv = preVal[a];
        for (int i = 0; i < w; i++) {
            if (((v[i] ^ pv[i]) & pm[i]) != 0) {
                return null;
            }
        }
        long[] out = new long[w];
        boolean changed = false;
        for (int i = 0; i < w; i++) {
            out[i] = (v[i] & ~effMask[a][i]) | effVal[a][i];
            changed |= out[i] != v[i];
        }
        return changed ? new Key(key.mask(), out) : null;
    }

    private Key regress(Key key, int a, int w) {
        long[] gm = key.mask();
        long[] gv = key.values();
        long[] em = effMask[a];
        long[] ev = effVal[a];
        boolean relevant = false;
        for (int i = 0; i < w; i++) {
            long overlap = gm[i] & em[i];
            if (((gv[i] ^ ev[i]) & overlap) != 0) {
                return null;
            }
            relevant |= overlap != 0;
        }
        if (!relevant) {
            return null;
        }
        long[] nm = new long[w];
        long[] nv = new long[w];
        for (int i = 0; i < w; i++) {
            long restMask = gm[i] & ~em[i];
            long restVal = gv[i] & restMask;
            long pm = preMask[a][i];
            long pv = preVal[a][i] & pm;
            if (((restVal ^ pv) & restMask & pm) != 0) {
                return null;
            }
            nm[i] = restMask | pm;
            nv[i] = restVal | pv;
        }
        return new Key(nm, nv);
    }

    private GoapPlan toPlan(Node node, boolean forward, int expanded) {
        List<GoapAction> list = new ArrayList<>();
        for (Node n = node; n.action != null; n = n.parent) {
            list.add(n.action);
        }
        if (forward) {
            Collections.reverse(list);
        }
        return new GoapPlan(list, node.g, expanded);
    }

    private static int unsatisfied(long[] state, long[] mask, long[] values) {
        int count = 0;
        for (int i = 0; i < mask.length; i++) {
            count += Long.bitCount((state[i] ^ values[i]) & mask[i]);
        }
        return count;
    }

    private static long[] maskValues(long[] values, long[] mask) {
        long[] out = new long[values.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = values[i] & mask[i];
        }
        return out;
    }
}
