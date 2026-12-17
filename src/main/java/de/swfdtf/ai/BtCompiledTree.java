package de.swfdtf.ai;

import java.util.List;
import java.util.Map;

/**
 * Übersetzter Behavior-Tree ({@code #4428}).
 *
 * @param name    Baumname
 * @param program Bytecode für {@link BehaviorTreeRuntime}
 * @param leaves  Blätter; der Index ist die Blatt-Kennung im Bytecode
 */
public record BtCompiledTree(String name, BehaviorTreeProgram program, List<Leaf> leaves) {

    /**
     * Kopiert die Blattliste.
     *
     * @param name    Baumname
     * @param program Bytecode
     * @param leaves  Blätter
     */
    public BtCompiledTree {
        leaves = List.copyOf(leaves);
    }

    /**
     * Ein Bedingungs- oder Aktionsblatt.
     *
     * @param name       Blattname
     * @param parameters Parameter ({@code Long}, {@code Double}, {@code Boolean} oder {@code String})
     * @param action     {@code true} für Aktionen
     */
    public record Leaf(String name, Map<String, Object> parameters, boolean action) {

        /**
         * Kopiert die Parameter.
         *
         * @param name       Blattname
         * @param parameters Parameter
         * @param action     {@code true} für Aktionen
         */
        public Leaf {
            parameters = Map.copyOf(parameters);
        }
    }
}
