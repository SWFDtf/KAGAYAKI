package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaTypeChecker;
import de.swfdtf.tools.KagayakiIr;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Datenflussbasierte Diagnosen über die KIR-Zwischendarstellung ({@code #5316}).
 *
 * <p>Die Analyse lowert ein typgeprüftes Modul nach KIR und findet:</p>
 * <ul>
 *   <li>{@value #CODE_CONSTANT_CONDITION}: eine Verzweigung, deren Bedingung zur Übersetzungszeit feststeht
 *       (Konstantenfaltung über Ganzzahl-, Gleitkomma- und Wahrheitsoperationen). Der andere Zweig ist
 *       unerreichbar.</li>
 *   <li>{@value #CODE_DEAD_VALUE}: ein reiner Wert, den kein Befehl, Phi-Knoten oder Terminator liest (tote
 *       Zuweisung).</li>
 * </ul>
 *
 * <p>Nicht abgedeckt: Lesen vor Schreiben. Die SSA-Konstruktion bindet jeden Wert genau einmal, daher ist dieser
 * Befund auf KIR-Ebene nicht erkennbar; er bleibt offen.</p>
 */
final class DataflowDiagnostics {

    /** Code für Verzweigungen mit fester Bedingung. */
    static final String CODE_CONSTANT_CONDITION = "DF_CONSTANT_CONDITION";
    /** Code für nie gelesene reine Werte. */
    static final String CODE_DEAD_VALUE = "DF_DEAD_VALUE";

    private static final Pattern MODULE_PATTERN = Pattern.compile("^\\s*module\\s+([A-Za-z_][A-Za-z0-9_.]*)",
            Pattern.MULTILINE);

    /**
     * Ein Befund.
     *
     * @param code    Befundcode
     * @param line    1-basierte Zeile, 0 wenn unbekannt
     * @param message Hinweis für den Nutzer
     */
    record Finding(String code, int line, String message) {
    }

    private DataflowDiagnostics() {
    }

    /**
     * Analysiert eine Quelle.
     *
     * @param sourceFile Dateiname für Fehlermeldungen und die Modulbezeichnung
     * @param source     Quelltext eines {@code module} mit {@code def}-Funktionen
     * @return Befunde in Zeilenreihenfolge
     * @throws de.swfdtf.parser.VJavaParseException bei Syntaxfehlern
     */
    static List<Finding> analyze(String sourceFile, String source) {
        Objects.requireNonNull(sourceFile, "sourceFile must not be null");
        Objects.requireNonNull(source, "source must not be null");
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource(sourceFile, source);
        KagayakiIr.Module module = KagayakiIr.lower(checked, moduleName(sourceFile, source));
        List<Finding> findings = new ArrayList<>();
        for (KagayakiIr.Function function : module.functions()) {
            analyzeFunction(function, findings);
        }
        findings.sort((a, b) -> Integer.compare(a.line(), b.line()));
        return findings;
    }

    /** Modulname aus {@code module <name>}, sonst der Dateiname ohne Endung. */
    static String moduleName(String sourceFile, String source) {
        Matcher matcher = MODULE_PATTERN.matcher(source);
        if (matcher.find()) {
            return matcher.group(1);
        }
        String name = Path.of(sourceFile).getFileName().toString();
        int dot = name.indexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static void analyzeFunction(KagayakiIr.Function function, List<Finding> findings) {
        Map<Integer, Object> constants = foldConstants(function);
        for (KagayakiIr.Block block : function.blocks()) {
            if (block.terminator() instanceof KagayakiIr.Branch branch) {
                Object condition = valueOf(branch.condition(), constants);
                if (condition instanceof Boolean value) {
                    String hint = value
                            ? "der Zweig für „falsch“ ist unerreichbar"
                            : "der Zweig für „wahr“ ist unerreichbar";
                    findings.add(new Finding(CODE_CONSTANT_CONDITION, lineOf(branch.anchor()),
                            String.format(Locale.ROOT, "Bedingung ist immer %s; %s",
                                    value ? "wahr" : "falsch", hint)));
                }
            }
        }
        Set<Integer> used = usedValues(function);
        for (KagayakiIr.Block block : function.blocks()) {
            for (KagayakiIr.Instruction instruction : block.instructions()) {
                if (isPure(instruction) && !used.contains(instruction.result())) {
                    findings.add(new Finding(CODE_DEAD_VALUE, lineOf(instruction.anchor()),
                            String.format(Locale.ROOT, "Wert %%%d wird nie gelesen (tote Zuweisung)",
                                    instruction.result())));
                }
            }
        }
    }

    /** Faltet Konstanten bis zum Fixpunkt; Phi-Knoten bleiben unbekannt. */
    private static Map<Integer, Object> foldConstants(KagayakiIr.Function function) {
        Map<Integer, Object> constants = new HashMap<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (KagayakiIr.Block block : function.blocks()) {
                for (KagayakiIr.Instruction instruction : block.instructions()) {
                    if (constants.containsKey(instruction.result()) || !isPure(instruction)) {
                        continue;
                    }
                    Object folded = fold(instruction, constants);
                    if (folded != null) {
                        constants.put(instruction.result(), folded);
                        changed = true;
                    }
                }
            }
        }
        return constants;
    }

    private static Object fold(KagayakiIr.Instruction instruction, Map<Integer, Object> constants) {
        List<Object> args = new ArrayList<>();
        for (KagayakiIr.Operand operand : instruction.operands()) {
            Object value = valueOf(operand, constants);
            if (value == null) {
                return null;
            }
            args.add(value);
        }
        String op = instruction.opcode().mnemonic();
        if (args.size() == 1) {
            return foldUnary(op, args.get(0));
        }
        if (args.size() == 2) {
            return foldBinary(op, args.get(0), args.get(1));
        }
        return null;
    }

    private static Object foldUnary(String op, Object value) {
        return switch (op) {
            case "neg" -> value instanceof Long l ? (Object) (-l) : value instanceof Double d ? (Object) (-d) : null;
            case "not" -> value instanceof Boolean b ? (Object) (!b) : null;
            default -> null;
        };
    }

    private static Object foldBinary(String op, Object left, Object right) {
        if (left instanceof Long a && right instanceof Long b) {
            return foldLongs(op, a, b);
        }
        if (left instanceof Double a && right instanceof Double b) {
            return foldDoubles(op, a, b);
        }
        if (left instanceof Boolean a && right instanceof Boolean b) {
            return switch (op) {
                case "cmp.eq" -> (Object) (a.booleanValue() == b.booleanValue());
                case "cmp.ne" -> (Object) (a.booleanValue() != b.booleanValue());
                default -> null;
            };
        }
        return null;
    }

    private static Object foldLongs(String op, long a, long b) {
        return switch (op) {
            case "add" -> (Object) (a + b);
            case "sub" -> (Object) (a - b);
            case "mul" -> (Object) (a * b);
            case "div" -> b == 0 ? null : (Object) (a / b);
            case "rem" -> b == 0 ? null : (Object) (a % b);
            case "cmp.eq" -> (Object) (a == b);
            case "cmp.ne" -> (Object) (a != b);
            case "cmp.lt" -> (Object) (a < b);
            case "cmp.le" -> (Object) (a <= b);
            case "cmp.gt" -> (Object) (a > b);
            case "cmp.ge" -> (Object) (a >= b);
            default -> null;
        };
    }

    private static Object foldDoubles(String op, double a, double b) {
        return switch (op) {
            case "add" -> (Object) (a + b);
            case "sub" -> (Object) (a - b);
            case "mul" -> (Object) (a * b);
            case "cmp.eq" -> (Object) (a == b);
            case "cmp.ne" -> (Object) (a != b);
            case "cmp.lt" -> (Object) (a < b);
            case "cmp.le" -> (Object) (a <= b);
            case "cmp.gt" -> (Object) (a > b);
            case "cmp.ge" -> (Object) (a >= b);
            default -> null;
        };
    }

    private static Object valueOf(KagayakiIr.Operand operand, Map<Integer, Object> constants) {
        return switch (operand) {
            case KagayakiIr.IntConst i -> i.value();
            case KagayakiIr.FloatConst f -> f.value();
            case KagayakiIr.BoolConst b -> b.value();
            case KagayakiIr.ValueRef r -> constants.get(r.id());
        };
    }

    /** Befehle ohne Nebenwirkung; Aufrufe und Builtins können Wirkung haben und zählen nie als tot. */
    private static boolean isPure(KagayakiIr.Instruction instruction) {
        KagayakiIr.Opcode opcode = instruction.opcode();
        return opcode != KagayakiIr.Opcode.CALL && opcode != KagayakiIr.Opcode.BUILTIN
                && opcode != KagayakiIr.Opcode.PHI;
    }

    private static Set<Integer> usedValues(KagayakiIr.Function function) {
        Set<Integer> used = new HashSet<>();
        for (KagayakiIr.Block block : function.blocks()) {
            for (KagayakiIr.Instruction instruction : block.instructions()) {
                addRefs(instruction.operands(), used);
                for (KagayakiIr.PhiInput input : instruction.incoming()) {
                    addRefs(List.of(input.value()), used);
                }
            }
            switch (block.terminator()) {
                case KagayakiIr.Branch branch -> addRefs(List.of(branch.condition()), used);
                case KagayakiIr.Return ret when ret.value() != null -> addRefs(List.of(ret.value()), used);
                default -> {
                    // Sprünge und Rückgaben ohne Wert lesen keinen Wert.
                }
            }
        }
        return used;
    }

    private static void addRefs(List<KagayakiIr.Operand> operands, Set<Integer> used) {
        for (KagayakiIr.Operand operand : operands) {
            if (operand instanceof KagayakiIr.ValueRef ref) {
                used.add(ref.id());
            }
        }
    }

    private static int lineOf(KagayakiIr.Anchor anchor) {
        return anchor == null ? 0 : anchor.line();
    }
}
