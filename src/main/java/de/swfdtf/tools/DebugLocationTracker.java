package de.swfdtf.tools;

import de.swfdtf.tools.KagayakiIr.Anchor;
import de.swfdtf.tools.KagayakiIr.Block;
import de.swfdtf.tools.KagayakiIr.Instruction;
import de.swfdtf.tools.KagayakiIr.Terminator;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Erhält Quellpositionen durch KIR-Transformationen ({@code #5343}).
 *
 * <p>Der {@link IrPassManager} ruft {@link #repair} nach jedem Pass auf, auch nach Plugin-Passes: Instruktionen
 * (auch Phis) und Terminatoren ohne gültige Position erben eine, zuerst die ihres Vorgängerwerts, sonst die der
 * Nachbarn im selben Block. Geht eine Zeile beim Optimieren ganz verloren, liefert {@link #resolveBreakpoint} die
 * Position, mit der sie vereinigt wurde.</p>
 */
public final class DebugLocationTracker {

    private DebugLocationTracker() {
    }

    /**
     * Prüft eine Quellposition.
     *
     * @param anchor Position
     * @return {@code true} mit Datei, Zeile und Spalte {@code >= 1}
     */
    public static boolean isValid(Anchor anchor) {
        return anchor != null && anchor.file() != null && anchor.line() >= 1 && anchor.column() >= 1;
    }

    /**
     * Listet Instruktionen und Terminatoren ohne gültige Quellposition.
     *
     * @param module Modul
     * @return Beschreibungen, leer wenn alle Positionen gültig sind
     */
    public static List<String> missing(KagayakiIr.Module module) {
        List<String> out = new ArrayList<>();
        for (KagayakiIr.Function f : module.functions()) {
            for (Block b : f.blocks()) {
                for (Instruction in : b.instructions()) {
                    if (!isValid(in.anchor())) {
                        out.add(f.name() + " b" + b.id() + " %" + in.result());
                    }
                }
                if (!isValid(b.terminator().anchor())) {
                    out.add(f.name() + " b" + b.id() + " Terminator");
                }
            }
        }
        return out;
    }

    /**
     * Ergänzt fehlende Positionen einer transformierten Funktion.
     *
     * @param before Funktion vor der Transformation
     * @param after  Ergebnis der Transformation
     * @return {@code after} selbst, wenn nichts fehlt, sonst eine Kopie mit geerbten Positionen
     */
    public static KagayakiIr.Function repair(KagayakiIr.Function before, KagayakiIr.Function after) {
        if (missing(new KagayakiIr.Module("m", "", List.of(after))).isEmpty()) {
            return after;
        }
        Map<Integer, Anchor> byValue = new HashMap<>();
        Map<Integer, Anchor> byBlock = new HashMap<>();
        Anchor any = isValid(after.anchor()) ? after.anchor() : before.anchor();
        for (Block b : before.blocks()) {
            for (Instruction in : b.instructions()) {
                if (isValid(in.anchor())) {
                    byValue.put(in.result(), in.anchor());
                    any = isValid(any) ? any : in.anchor();
                }
            }
            if (isValid(b.terminator().anchor())) {
                byBlock.put(b.id(), b.terminator().anchor());
                any = isValid(any) ? any : b.terminator().anchor();
            }
        }
        List<Block> blocks = new ArrayList<>();
        for (Block b : after.blocks()) {
            Anchor local = firstValid(b);
            Anchor fallback = local != null ? local : byBlock.getOrDefault(b.id(), any);
            List<Instruction> body = new ArrayList<>();
            Anchor next = fallback;
            for (int i = b.instructions().size() - 1; i >= 0; i--) {
                Instruction in = b.instructions().get(i);
                if (isValid(in.anchor())) {
                    next = in.anchor();
                    body.add(0, in);
                } else {
                    body.add(0, new Instruction(in.result(), in.type(), in.opcode(), in.callee(), in.operands(),
                            in.incoming(), byValue.getOrDefault(in.result(), next)));
                }
            }
            Terminator t = b.terminator();
            if (!isValid(t.anchor())) {
                t = withAnchor(t, byBlock.getOrDefault(b.id(), body.isEmpty() ? fallback
                        : body.get(body.size() - 1).anchor()));
            }
            blocks.add(new Block(b.id(), b.predecessors(), body, t));
        }
        return new KagayakiIr.Function(after.name(), after.params(), after.returnType(), after.anchor(), blocks);
    }

    /**
     * Bildet einen Breakpoint der Originalfunktion auf die optimierte Funktion ab.
     *
     * @param original  Funktion vor der Optimierung
     * @param optimized Funktion danach
     * @param line      Zeile des Breakpoints
     * @return Position in der optimierten Funktion: die Zeile selbst, sonst die im Kontrollfluss nächste
     *         überlebende; leer, wenn die Zeile im Original keine Instruktion hat oder nichts folgt
     */
    public static Optional<Anchor> resolveBreakpoint(KagayakiIr.Function original, KagayakiIr.Function optimized,
            int line) {
        Map<Integer, Anchor> surviving = new HashMap<>();
        for (Block b : optimized.blocks()) {
            for (Anchor a : anchors(b)) {
                surviving.putIfAbsent(a.line(), a);
            }
        }
        Map<Integer, Block> byId = new HashMap<>();
        original.blocks().forEach(b -> byId.put(b.id(), b));
        for (Block start : original.blocks()) {
            List<Anchor> items = anchors(start);
            int at = 0;
            while (at < items.size() && items.get(at).line() != line) {
                at++;
            }
            if (at == items.size()) {
                continue;
            }
            if (surviving.containsKey(line)) {
                return Optional.of(surviving.get(line));
            }
            Deque<List<Anchor>> work = new ArrayDeque<>();
            Set<Integer> seen = new HashSet<>();
            work.add(items.subList(at, items.size()));
            Deque<Block> blocks = new ArrayDeque<>(List.of(start));
            while (!work.isEmpty()) {
                for (Anchor a : work.poll()) {
                    if (surviving.containsKey(a.line())) {
                        return Optional.of(surviving.get(a.line()));
                    }
                }
                for (int successor : blocks.poll().terminator().successors()) {
                    if (seen.add(successor)) {
                        blocks.add(byId.get(successor));
                        work.add(anchors(byId.get(successor)));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static List<Anchor> anchors(Block b) {
        List<Anchor> out = new ArrayList<>();
        b.instructions().stream().map(Instruction::anchor).filter(Objects::nonNull).forEach(out::add);
        if (b.terminator().anchor() != null) {
            out.add(b.terminator().anchor());
        }
        return out;
    }

    private static Anchor firstValid(Block b) {
        return anchors(b).stream().filter(DebugLocationTracker::isValid).findFirst().orElse(null);
    }

    private static Terminator withAnchor(Terminator t, Anchor anchor) {
        return switch (t) {
            case KagayakiIr.Jump j -> new KagayakiIr.Jump(j.target(), anchor);
            case KagayakiIr.Branch b -> new KagayakiIr.Branch(b.condition(), b.ifTrue(), b.ifFalse(), anchor);
            case KagayakiIr.Return r -> new KagayakiIr.Return(r.value(), anchor);
        };
    }
}
