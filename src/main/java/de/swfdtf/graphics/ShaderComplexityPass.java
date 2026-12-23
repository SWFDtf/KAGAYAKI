package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Statische Kostenanalyse von SPIR-V-Funktionen für das Studio-Overlay ({@code #1581}).
 *
 * <p>Zählt je Funktion die ALU-Operationen und die bedingten Verzweigungen im SPIR-V-Wortstrom. Eine Funktion mit
 * mehr als {@link #ALU_BUDGET} ALU-Operationen gilt als über Budget. Die Überschreitung wird als rote Markierung
 * vorgesehen. Den Overlay-Anschluss im Studio gibt es noch nicht; {@link #overlayArgb} liefert nur die Farbe dafür.
 */
public final class ShaderComplexityPass {

    /** ALU-Operationen pro Fragment, ab denen eine Funktion als über Budget gilt. */
    public static final int ALU_BUDGET = 64;

    private static final int SPIR_V_MAGIC = 0x07230203;
    private static final int HEADER_WORDS = 5;
    private static final int OP_FUNCTION = 54;
    private static final int OP_FUNCTION_END = 56;
    private static final int OP_EXT_INST = 12;
    private static final int OP_BRANCH_CONDITIONAL = 250;
    private static final int OP_SWITCH = 251;
    private static final int ALU_FIRST = 126;
    private static final int ALU_LAST = 146;
    private static final int OP_DOT = 148;
    private static final int OP_SHIFT_RIGHT_LOGICAL = 194;
    private static final int OP_NOT = 200;

    private ShaderComplexityPass() {
    }

    /**
     * Kosten einer Funktion.
     *
     * @param functionIndex laufende Nummer der Funktion im Modul, ab 0
     * @param aluOps Anzahl der ALU-Operationen
     * @param branches Anzahl der bedingten Verzweigungen und Switches
     */
    public record FunctionCost(int functionIndex, int aluOps, int branches) {

        /**
         * Gibt an, ob die Funktion das ALU-Budget überschreitet.
         *
         * @return {@code true} bei mehr als {@link #ALU_BUDGET} ALU-Operationen
         */
        public boolean overBudget() {
            return aluOps > ALU_BUDGET;
        }
    }

    /**
     * Analysiert ein SPIR-V-Modul.
     *
     * @param spirv Wörter des Moduls, Little-Endian bereits decodiert
     * @return Kosten je Funktion in Modulreihenfolge
     */
    public static List<FunctionCost> analyze(int[] spirv) {
        if (spirv.length < HEADER_WORDS || spirv[0] != SPIR_V_MAGIC) {
            throw new IllegalArgumentException("Kein gültiges SPIR-V-Modul");
        }
        List<FunctionCost> costs = new ArrayList<>();
        int aluOps = 0;
        int branches = 0;
        boolean inFunction = false;
        int functionIndex = 0;
        int pos = HEADER_WORDS;
        while (pos < spirv.length) {
            int word = spirv[pos];
            int count = word >>> 16;
            int opcode = word & 0xFFFF;
            if (count == 0 || pos + count > spirv.length) {
                throw new IllegalArgumentException("Ungültige Instruktionslänge bei Wort " + pos);
            }
            if (opcode == OP_FUNCTION) {
                inFunction = true;
                aluOps = 0;
                branches = 0;
            } else if (opcode == OP_FUNCTION_END && inFunction) {
                costs.add(new FunctionCost(functionIndex++, aluOps, branches));
                inFunction = false;
            } else if (inFunction) {
                if (isAlu(opcode)) {
                    aluOps++;
                } else if (opcode == OP_BRANCH_CONDITIONAL || opcode == OP_SWITCH) {
                    branches++;
                }
            }
            pos += count;
        }
        return costs;
    }

    /**
     * Farbe für das Studio-Overlay einer Funktion.
     *
     * @param cost Kosten der Funktion
     * @return {@code 0xFFFF0000} (rot) bei Überschreitung, sonst {@code 0x00000000} (keine Markierung)
     */
    public static int overlayArgb(FunctionCost cost) {
        return cost.overBudget() ? 0xFFFF0000 : 0x00000000;
    }

    private static boolean isAlu(int opcode) {
        return opcode == OP_EXT_INST
                || (opcode >= ALU_FIRST && opcode <= ALU_LAST)
                || opcode == OP_DOT
                || (opcode >= OP_SHIFT_RIGHT_LOGICAL && opcode <= OP_NOT);
    }
}
