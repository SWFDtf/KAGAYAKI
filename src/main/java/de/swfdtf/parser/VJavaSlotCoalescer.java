package de.swfdtf.parser;

import de.swfdtf.parser.VJavaSsaIr.Block;
import de.swfdtf.parser.VJavaSsaIr.Value;
import de.swfdtf.parser.VJavaSsaIr.ValueKind;
import de.swfdtf.parser.VJavaSsaIr.ValueType;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lebendigkeitsanalyse und Graphfärbung der SSA-Werte ({@code #1121}): Werte, die nie gleichzeitig leben, teilen
 * sich einen JVM-Local-Slot. Gefärbt wird nur innerhalb desselben Typs, damit jede Sprungmarke denselben
 * {@code full_frame} behält.
 */
final class VJavaSlotCoalescer {

    private final VJavaSsaIr.Function fn;
    private final List<Value> values = new ArrayList<>();
    private final Map<Value, Integer> index = new IdentityHashMap<>();
    private final List<BitSet> interference = new ArrayList<>();

    private VJavaSlotCoalescer(VJavaSsaIr.Function fn) {
        this.fn = fn;
    }

    /**
     * Weist jedem Ergebniswert (auch Phis) eine Farbe zu; Farben sind je Typ ab 0 nummeriert.
     *
     * @param fn Funktion
     * @return Wert → Farbe
     */
    static Map<Value, Integer> color(VJavaSsaIr.Function fn) {
        return new VJavaSlotCoalescer(fn).run();
    }

    private void define(Value v) {
        if (v.type() != ValueType.VOID && v.kind() != ValueKind.CONST && v.kind() != ValueKind.PARAM
                && !fn.isReplaced(v)) {
            index.put(v, values.size());
            values.add(v);
            interference.add(new BitSet());
        }
    }

    private void use(Value v, BitSet live) {
        Integer i = v == null ? null : index.get(fn.resolve(v));
        if (i != null) {
            live.set(i);
        }
    }

    private void interfere(int def, BitSet live) {
        live.clear(def);
        for (int o = live.nextSetBit(0); o >= 0; o = live.nextSetBit(o + 1)) {
            interference.get(def).set(o);
            interference.get(o).set(def);
        }
    }

    /** Rückwärtsdurchlauf eines Blocks; liefert die am Blockanfang (vor den Phis) lebenden Werte. */
    private BitSet transfer(Block b, Map<Block, BitSet> liveIn, boolean record) {
        BitSet live = new BitSet();
        for (Block s : b.successors()) {
            live.or(liveIn.getOrDefault(s, new BitSet()));
        }
        for (Block s : b.successors()) {
            int edge = s.predecessors().indexOf(b);
            List<Value> phis = s.phis().stream().filter(index::containsKey).toList();
            if (record) {
                // Parallele Kopie an der Kante: alle Ziele stören sich und alles, was weiterlebt.
                BitSet targets = (BitSet) live.clone();
                phis.forEach(p -> targets.set(index.get(p)));
                for (Value p : phis) {
                    interfere(index.get(p), (BitSet) targets.clone());
                }
            }
            phis.forEach(p -> live.clear(index.get(p)));
            phis.forEach(p -> use(p.operands().get(edge), live));
        }
        use(b.terminatorValue(), live);
        List<Value> code = b.instructions();
        for (int i = code.size() - 1; i >= 0; i--) {
            Value v = code.get(i);
            Integer def = index.get(v);
            if (def != null) {
                if (record) {
                    interfere(def, (BitSet) live.clone());
                }
                live.clear(def);
            }
            v.operands().forEach(o -> use(o, live));
        }
        return live;
    }

    private Map<Value, Integer> run() {
        List<Block> order = fn.reversePostOrder();
        for (Block b : order) {
            b.phis().forEach(this::define);
            b.instructions().forEach(this::define);
        }
        Map<Block, BitSet> liveIn = new HashMap<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int i = order.size() - 1; i >= 0; i--) {
                BitSet in = transfer(order.get(i), liveIn, false);
                if (!in.equals(liveIn.put(order.get(i), in))) {
                    changed = true;
                }
            }
        }
        for (Block b : order) {
            BitSet in = transfer(b, liveIn, true);
            for (Value p : b.phis()) {
                Integer def = index.get(p);
                if (def != null) {
                    interfere(def, (BitSet) in.clone());
                }
            }
        }
        Map<Value, Integer> colors = new LinkedHashMap<>();
        for (int i = 0; i < values.size(); i++) {
            Value v = values.get(i);
            BitSet used = new BitSet();
            for (int o = interference.get(i).nextSetBit(0); o >= 0; o = interference.get(i).nextSetBit(o + 1)) {
                Integer c = colors.get(values.get(o));
                if (c != null && values.get(o).type() == v.type()) {
                    used.set(c);
                }
            }
            colors.put(v, used.nextClearBit(0));
        }
        return colors;
    }
}
