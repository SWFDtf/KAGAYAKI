package de.swfdtf.tools;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Statische Endlosschleifen-Prüfung des Label-Kontrollflusses ({@code #1360}). Ein Zyklus aus {@code jump}-Kanten
 * ist verdächtig, wenn kein Label darauf einen Wartepunkt ({@code Say}, {@code menu}, {@code pause}) oder eine
 * Abbruchbedingungs-Mutation trägt und keine Kante den Zyklus verlässt. Solche Zyklen werden als
 * {@code INFINITE_SCRIPT_LOOP} gemeldet. Die Anbindung an den VJavaLinter liegt außerhalb dieser Klasse.
 */
public final class InfiniteScriptLoopDetector {

    /** Fehlerkennung für Endlosschleifen. */
    public static final String CODE = "INFINITE_SCRIPT_LOOP";

    /**
     * Ein Label mit seinen Sprungzielen.
     *
     * @param label        Labelname
     * @param jumpTargets  Ziele der {@code jump}-Anweisungen
     * @param hasYield     {@code true}, wenn das Label {@code Say}, {@code menu} oder {@code pause} enthält
     *                     oder eine Abbruchbedingung verändert
     */
    public record LabelBlock(String label, List<String> jumpTargets, boolean hasYield) {
        /** Kopiert die Sprungziele. */
        public LabelBlock {
            Objects.requireNonNull(label, "label");
            jumpTargets = List.copyOf(jumpTargets);
        }
    }

    /**
     * Ein gefundener Zyklus.
     *
     * @param labels Labels des Zyklus, sortiert
     * @param code   Fehlerkennung, immer {@link #CODE}
     */
    public record Finding(Set<String> labels, String code) {
    }

    private InfiniteScriptLoopDetector() {
    }

    /**
     * Sucht ungebremste Zyklen über die stark zusammenhängenden Komponenten des Sprunggraphen.
     *
     * @param blocks Labels mit Sprungzielen
     * @return Befunde je Zyklus, leer wenn jeder Zyklus gebremst oder verlassbar ist
     */
    public static List<Finding> analyze(List<LabelBlock> blocks) {
        Map<String, LabelBlock> byLabel = new LinkedHashMap<>();
        for (LabelBlock block : blocks) {
            byLabel.putIfAbsent(block.label(), block);
        }
        List<Finding> findings = new ArrayList<>();
        for (Set<String> component : stronglyConnected(byLabel)) {
            boolean cyclic = component.size() > 1
                    || byLabel.get(component.iterator().next()).jumpTargets().contains(component.iterator().next());
            if (!cyclic || component.stream().anyMatch(label -> byLabel.get(label).hasYield())
                    || leavesComponent(byLabel, component)) {
                continue;
            }
            findings.add(new Finding(new TreeSet<>(component), CODE));
        }
        return List.copyOf(findings);
    }

    private static boolean leavesComponent(Map<String, LabelBlock> byLabel, Set<String> component) {
        for (String label : component) {
            for (String target : byLabel.get(label).jumpTargets()) {
                if (!component.contains(target)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Kosaraju: zuerst Ausgangsfolge, dann Rückwärtsgraph. Unbekannte Ziele zählen nicht als Zyklusknoten. */
    private static List<Set<String>> stronglyConnected(Map<String, LabelBlock> byLabel) {
        Map<String, List<String>> forward = new HashMap<>();
        Map<String, List<String>> backward = new HashMap<>();
        for (LabelBlock block : byLabel.values()) {
            for (String target : block.jumpTargets()) {
                if (byLabel.containsKey(target)) {
                    forward.computeIfAbsent(block.label(), key -> new ArrayList<>()).add(target);
                    backward.computeIfAbsent(target, key -> new ArrayList<>()).add(block.label());
                }
            }
        }
        Deque<String> finishOrder = new ArrayDeque<>();
        Set<String> seen = new TreeSet<>();
        for (String label : byLabel.keySet()) {
            if (seen.add(label)) {
                orderByFinish(label, forward, seen, finishOrder);
            }
        }
        List<Set<String>> components = new ArrayList<>();
        Set<String> assigned = new TreeSet<>();
        while (!finishOrder.isEmpty()) {
            String root = finishOrder.pop();
            if (assigned.contains(root)) {
                continue;
            }
            Set<String> component = new TreeSet<>();
            Deque<String> stack = new ArrayDeque<>(List.of(root));
            assigned.add(root);
            while (!stack.isEmpty()) {
                String label = stack.pop();
                component.add(label);
                for (String prev : backward.getOrDefault(label, List.of())) {
                    if (assigned.add(prev)) {
                        stack.push(prev);
                    }
                }
            }
            components.add(component);
        }
        return components;
    }

    private static void orderByFinish(String start, Map<String, List<String>> forward, Set<String> seen,
            Deque<String> finishOrder) {
        Deque<Map.Entry<String, Integer>> stack = new ArrayDeque<>();
        stack.push(Map.entry(start, 0));
        while (!stack.isEmpty()) {
            Map.Entry<String, Integer> top = stack.pop();
            List<String> next = forward.getOrDefault(top.getKey(), List.of());
            if (top.getValue() < next.size()) {
                stack.push(Map.entry(top.getKey(), top.getValue() + 1));
                String child = next.get(top.getValue());
                if (seen.add(child)) {
                    stack.push(Map.entry(child, 0));
                }
            } else {
                finishOrder.push(top.getKey());
            }
        }
    }
}
